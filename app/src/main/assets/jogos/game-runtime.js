/* Pausa compartilhada: preserva os temporizadores e interrompe sons ao perder foco. */
(() => {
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
  // O aplicativo sempre usa o narrador infantil nativo, mesmo com Web Speech disponível.
  if (window.AndroidBridge?.speak) {
    let utterance = null, voiceId = 0;
    if (!window.SpeechSynthesisUtterance) window.SpeechSynthesisUtterance = class {
      constructor(text) { this.text = text; this.lang = 'pt-BR'; this.rate = .88; this.pitch = 1.10; this.volume = 1; }
    };
    window.LudikoSpeech = { complete(id, failed) {
      if (String(voiceId) !== String(id) || !utterance) return;
      const current = utterance; utterance = null;
      (failed ? current.onerror : current.onend)?.();
    } };
    const narration = {
      get speaking() { return !!utterance; }, get pending() { return !!utterance; },
      get paused() { return paused || stopped; }, getVoices() { return []; },
      cancel() { const old = utterance; utterance = null; voiceId++; window.AndroidBridge.stopSpeech(); old?.onend?.(); },
      speak(value) {
        this.cancel();
        if (paused || stopped) { value.onerror?.(); return; }
        utterance = value;
        const rate = Number(value.rate);
        window.AndroidBridge.speak(String(value.text), Number.isFinite(rate) ? Math.min(.88, Math.max(.78, rate)) : .88, 1.10, String(++voiceId));
      }
    };
    Object.defineProperty(window, 'speechSynthesis', { configurable: true, value: narration });
  } else if (window.speechSynthesis) {
    // A prévia web usa a mesma direção de voz quando há uma voz local em português.
    const synthesis = window.speechSynthesis;
    const speak = synthesis.speak.bind(synthesis);
    synthesis.speak = value => {
      if (paused || stopped) { value.onerror?.(); return; }
      const voices = synthesis.getVoices().filter(v => /^pt(?:[-_]|$)/i.test(v.lang) && v.localService);
      const voice = voices.find(v => /^pt[-_]BR$/i.test(v.lang)) || voices[0];
      value.lang = 'pt-BR';
      value.rate = Math.min(.88, Math.max(.78, Number(value.rate) || .88));
      value.pitch = 1.10;
      if (voice) value.voice = voice;
      speak(value);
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
