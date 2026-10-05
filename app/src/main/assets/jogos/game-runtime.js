/* Pausa compartilhada: preserva os temporizadores e interrompe sons ao perder foco. */
(() => {
  const visualBase = new URL('.', document.currentScript.src);
  const visualStyle = document.createElement('link');
  visualStyle.rel = 'stylesheet'; visualStyle.href = new URL('gamified.css', visualBase).href;
  document.head.appendChild(visualStyle);
  const visualScript = document.createElement('script');
  visualScript.charset = 'UTF-8';
  visualScript.src = new URL('gamified-ui.js', visualBase).href;
  document.head.appendChild(visualScript);
  const timeout = window.setTimeout.bind(window), clear = window.clearTimeout.bind(window);
  const timers = new Map(), contexts = new Set(), media = new Set();
  let sequence = 0, paused = false, stopped = false, pauseStart = 0, inactive = 0;
  const releaseFocus = () => window.AndroidBridge?.releaseAudioFocus?.();
  const interrupted = () => {
    if (paused || stopped) return;
    window.LudikoRuntime.pause();
    window.AndroidBridge?.interrupted?.();
  };
  const schedule = task => {
    task.started = Date.now();
    task.native = timeout(() => {
      if (paused || stopped) return;
      if (!task.repeat) timers.delete(task.id);
      try { task.fn(...task.args); }
      finally { if (task.repeat && timers.has(task.id)) { task.remaining = task.delay; schedule(task); } }
    }, task.remaining);
  };
  const create = (fn, delay, repeat, args) => {
    const task = { id: ++sequence, fn, args, delay: Math.max(0, Number(delay) || 0), repeat };
    task.remaining = task.delay; timers.set(task.id, task);
    if (!paused && !stopped) schedule(task);
    return task.id;
  };
  window.setTimeout = (fn, delay, ...args) => create(fn, delay, false, args);
  window.setInterval = (fn, delay, ...args) => create(fn, Math.max(10, delay || 0), true, args);
  window.clearTimeout = window.clearInterval = id => { const task = timers.get(id); if (task) { clear(task.native); timers.delete(id); } };
  for (const name of ['AudioContext', 'webkitAudioContext']) {
    const Original = window[name];
    if (Original) window[name] = class extends Original {
      constructor(...args) {
        releaseFocus(); super(...args); contexts.add(this);
        let wasRunning = this.state === 'running';
        this.addEventListener?.('statechange', () => {
          if (this.state === 'running') wasRunning = true;
          else if (this.state === 'suspended' && wasRunning) interrupted();
        });
        if (paused || stopped) this.suspend().catch(() => {});
      }
      resume() { if (paused || stopped) return Promise.resolve(); releaseFocus(); return super.resume(); }
    };
  }
  if (window.Audio) {
    const Original = window.Audio;
    window.Audio = function(...args) {
      const element = new Original(...args); media.add(element);
      const play = element.play.bind(element), pause = element.pause.bind(element);
      let intentionalPauses = 0;
      element.play = () => { releaseFocus(); return play(); };
      element.pause = () => { if (!element.paused) intentionalPauses++; pause(); };
      element.addEventListener?.('pause', () => {
        if (intentionalPauses > 0) intentionalPauses--;
        else if (!element.ended) interrupted();
      });
      return element;
    };
    window.Audio.prototype = Original.prototype;
  }
  const silence = () => {
    window.speechSynthesis?.cancel();
    document.querySelectorAll('audio,video').forEach(e => media.add(e));
    media.forEach(e => { e.pause(); });
    contexts.forEach(c => { if (c.state !== 'closed') c.suspend().catch(() => {}); });
  };
  window.LudikoRuntime = {
    get paused() { return paused; },
    get inactiveMilliseconds() { return inactive + (paused ? Date.now() - pauseStart : 0); },
    pause() {
      if (paused || stopped) return;
      paused = true; pauseStart = Date.now();
      timers.forEach(task => { clear(task.native); task.remaining = Math.max(0, task.remaining - (Date.now() - task.started)); });
      silence(); window.dispatchEvent(new CustomEvent('ludiko:pause'));
    },
    resume() {
      if (!paused || stopped) return;
      inactive += Date.now() - pauseStart; paused = false;
      timers.forEach(schedule);
      contexts.forEach(c => { if (c.state !== 'closed') c.resume().catch(() => {}); });
      window.dispatchEvent(new CustomEvent('ludiko:resume'));
    },
    stop() {
      if (stopped) return;
      this.pause(); stopped = true; timers.forEach(task => clear(task.native)); timers.clear(); silence();
    }
  };
  // A WebView Android não oferece Web Speech em todos os aparelhos.
  if (window.AndroidBridge?.speak && !window.speechSynthesis) {
    let utterance = null, voiceId = 0;
    window.SpeechSynthesisUtterance = class { constructor(text) { this.text = text; this.rate = 1; this.pitch = 1; } };
    window.LudikoSpeech = { complete(id, failed) {
      if (String(voiceId) !== String(id) || !utterance) return;
      const current = utterance; utterance = null;
      (failed ? current.onerror : current.onend)?.();
    } };
    window.speechSynthesis = {
      get speaking() { return !!utterance; }, getVoices() { return []; },
      cancel() { const old = utterance; utterance = null; voiceId++; window.AndroidBridge.stopSpeech(); old?.onend?.(); },
      speak(value) {
        this.cancel();
        if (paused || stopped) { value.onerror?.(); return; }
        utterance = value;
        window.AndroidBridge.speak(String(value.text), Number(value.rate || 1), Number(value.pitch || 1), String(++voiceId));
      }
    };
  }
  const configureHome = () => {
    if (!window.AndroidBridge?.hasNativeHome?.()) return;
    const style = document.createElement('style');
    style.textContent = '#btn-home,#homeBtn,.jogo > .home,[data-game-home]{display:none!important}';
    document.head.appendChild(style);
  };
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', configureHome);
  else configureHome();
  document.addEventListener('visibilitychange', () => {
    if (document.hidden) window.LudikoRuntime.pause();
  });
  window.addEventListener('pagehide', () => window.LudikoRuntime.stop());
})();
