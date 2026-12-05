const tapes = [
  {
    targetFreq: 72,
    mission: 'FITA 1: Transforme o discurso direto em discurso indireto!',
    rawText: 'Fala original: — Eu encontrei o mapa do tesouro hoje! — gritou Pedro.',
    voice: 'A fita está cheia de chiado! Deslize o sintonizador até a onda ficar verde e nítida. Depois, carimbe como o narrador conta o que Pedro disse no discurso indireto!',
    stamps: [
      {
        label: 'Pedro gritou que tinha encontrado o mapa do tesouro naquele dia.',
        correct: true,
        reply: 'Sinal cristalino! Você ajustou o tempo do verbo e mudou “hoje” para “naquele dia” direitinho!'
      },
      {
        label: 'Pedro gritou: — Eu encontrei o mapa do tesouro hoje!',
        correct: false,
        reply: 'Isso ainda é discurso direto com travessão! Precisamos do discurso indireto contado pelo narrador.'
      },
      {
        label: 'Pedro gritou que encontrará o mapa do tesouro amanhã.',
        correct: false,
        reply: 'Opa! Ele disse que já tinha encontrado o mapa, e não que vai procurar amanhã!'
      }
    ]
  },
  {
    targetFreq: 35,
    mission: 'FITA 2: Pontuação expressiva de suspense no diário de bordo!',
    rawText: 'Registro do mergulhador: “A escotilha abriu devagar e lá dentro havia [ ___ ]”',
    voice: 'Sintonize a frequência da fita! O mergulhador interrompeu a fala bem na hora do mistério. Qual pontuação expressiva indica esse suspense?',
    stamps: [
      {
        label: '... (Reticências)',
        correct: true,
        reply: 'Perfeito! As reticências deixam aquele suspense no ar de tirar o fôlego!'
      },
      {
        label: '? (Ponto de interrogação)',
        correct: false,
        reply: 'Ele estava contando o que viu, e não fazendo uma pergunta!'
      },
      {
        label: '; (Ponto e vírgula)',
        correct: false,
        reply: 'O ponto e vírgula não cria ideia de interrupção misteriosa!'
      }
    ]
  },
  {
    targetFreq: 88,
    mission: 'FITA 3: Destaque a citação exata dentro da reportagem!',
    rawText: 'O cientista explicou: [ ___ ] As baleias cantam para se comunicar a quilômetros. [ ___ ]',
    voice: 'Ajuste o sintonizador até limpar a voz! Precisamos abrir e fechar a fala exata do cientista no meio do texto. Qual carimbo faz isso?',
    stamps: [
      {
        label: '“ ” (Aspas)',
        correct: true,
        reply: 'Excelente! As aspas mostram exatamente onde começa e onde termina a citação!'
      },
      {
        label: '( ) (Parênteses)',
        correct: false,
        reply: 'Os parênteses servem para explicações extras, e não para marcar falas citadas!'
      },
      {
        label: '! ! (Pontos de exclamação)',
        correct: false,
        reply: 'O ponto de exclamação vai apenas no final de frases emotivas, nunca abrindo uma fala!'
      }
    ]
  },
  {
    targetFreq: 24,
    mission: 'FITA 4: Passe do discurso indireto para o discurso direto!',
    rawText: 'Narrador: “A capitã avisou que eles partiriam ao amanhecer.”',
    voice: 'Última fita magnética! Sintonize a onda e carimbe a fala exata da capitã no discurso direto com travessão!',
    stamps: [
      {
        label: '— Nós partiremos ao amanhecer! — avisou a capitã.',
        correct: true,
        reply: 'Incrível! Todas as 4 fitas foram restauradas com perfeição!'
      },
      {
        label: 'A capitã avisou que nós partiríamos ao amanhecer.',
        correct: false,
        reply: 'Essa frase ainda está narrada em terceira pessoa, sem a fala direta dela!'
      },
      {
        label: '— Eles partiram ontem! — avisou a capitã.',
        correct: false,
        reply: 'Cuidado com o tempo verbal! Eles ainda iriam partir ao amanhecer!'
      }
    ]
  }
];

class CorruptedTapeGame {
  constructor() {
    this.stage = 0;
    this.score = 0;
    this.lives = 3;
    this.isTransitioning = false;
    this.gameEnded = false;
    this.isTuned = false;
    this.wavePhase = 0;
    this.waveRafId = null;
    this.audioCtx = null;
    this.bgmStarted = false;
    this.googleVoice = null;

    this.waveStage = document.getElementById('wave-stage');
    this.canvas = document.getElementById('sonar-wave-canvas');
    this.ctx = this.canvas ? this.canvas.getContext('2d') : null;
    this.slider = document.getElementById('freq-slider');
    this.freqReadout = document.getElementById('freq-readout');
    this.transcriptEl = document.getElementById('corrupted-transcript');
    this.stampRack = document.getElementById('stamp-rack');
    this.clipText = document.getElementById('clip-voice-text');
    this.hearts = document.querySelectorAll('.heart-icon');

    this.initVoice();
    this.resize();

    window.addEventListener('resize', () => this.resize());
    window.addEventListener('load', () => this.resize());
    window.addEventListener('orientationchange', () => setTimeout(() => this.resize(), 200));
    if (typeof ResizeObserver === 'function' && this.waveStage) {
      new ResizeObserver(() => this.resize()).observe(this.waveStage);
    }
    requestAnimationFrame(() => this.resize());

    this.bindEvents();
    this.loadStage();
  }

  initVoice() {
    if (!('speechSynthesis' in window)) return;
    const pickVoice = () => {
      const voices = window.speechSynthesis.getVoices();
      this.googleVoice =
        voices.find(v => v.name.includes('Google português do Brasil') || v.name.includes('Google pt-BR')) ||
        voices.find(v => v.lang === 'pt-BR' || v.lang === 'pt_BR') ||
        voices.find(v => v.lang.startsWith('pt'));
    };
    pickVoice();
    if (window.speechSynthesis.onvoiceschanged !== undefined) {
      window.speechSynthesis.onvoiceschanged = pickVoice;
    }
  }

  resize() {
    if (!this.waveStage || !this.canvas) return;
    const rect = this.waveStage.getBoundingClientRect();
    this.canvas.width = Math.max(300, Math.floor(rect.width || window.innerWidth || 360));
    this.canvas.height = Math.max(64, Math.floor(rect.height || 96));
    this.drawWave();
  }

  bindEvents() {
    document.getElementById('btn-home').addEventListener('click', leaveGame);

    const btnPopupRestart = document.getElementById('btn-popup-restart');
    if (btnPopupRestart) btnPopupRestart.addEventListener('click', () => location.reload());

    const btnPopupHome = document.getElementById('btn-popup-home');
    if (btnPopupHome) btnPopupHome.addEventListener('click', leaveGame);

    const repeat = () => {
      this.initAudio();
      const t = tapes[this.stage];
      if (t) this.speak(t.voice);
    };
    document.getElementById('btn-sound').addEventListener('click', repeat);
    document.getElementById('clip-body').addEventListener('click', repeat);

    this.slider.addEventListener('input', () => {
      this.initAudio();
      this.checkTuning();
    });
    this.slider.addEventListener('change', () => {
      this.initAudio();
      this.checkTuning();
    });
  }

  initAudio() {
    if (!this.audioCtx) {
      const AudioContext = window.AudioContext || window.webkitAudioContext;
      this.audioCtx = new AudioContext();
    }
    if (this.audioCtx.state === 'suspended') this.audioCtx.resume();
    if (!this.bgmStarted) {
      this.bgmStarted = true;
      this.startAmbientPad();
    }
  }

  startAmbientPad() {
    const pad = () => {
      if (!this.audioCtx) return;
      [130.81, 196.0, 246.94].forEach(f => {
        const osc = this.audioCtx.createOscillator();
        const gain = this.audioCtx.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(f, this.audioCtx.currentTime);
        gain.gain.setValueAtTime(0.001, this.audioCtx.currentTime);
        gain.gain.linearRampToValueAtTime(0.015, this.audioCtx.currentTime + 2);
        gain.gain.exponentialRampToValueAtTime(0.0008, this.audioCtx.currentTime + 5.8);
        osc.connect(gain);
        gain.connect(this.audioCtx.destination);
        osc.start();
        osc.stop(this.audioCtx.currentTime + 5.9);
      });
    };
    pad();
    setInterval(pad, 5800);
  }

  playSfx(type) {
    this.initAudio();
    const now = this.audioCtx.currentTime;
    const osc = this.audioCtx.createOscillator();
    const gain = this.audioCtx.createGain();
    osc.connect(gain);
    gain.connect(this.audioCtx.destination);

    if (type === 'tuned') {
      osc.type = 'sine';
      osc.frequency.setValueAtTime(660, now);
      osc.frequency.exponentialRampToValueAtTime(880, now + 0.15);
      gain.gain.setValueAtTime(0.12, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.18);
      osc.start(now);
      osc.stop(now + 0.18);
    } else if (type === 'success') {
      osc.type = 'triangle';
      osc.frequency.setValueAtTime(523.25, now);
      osc.frequency.exponentialRampToValueAtTime(1046.5, now + 0.35);
      gain.gain.setValueAtTime(0.2, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.4);
      osc.start(now);
      osc.stop(now + 0.4);
    } else {
      osc.type = 'sawtooth';
      osc.frequency.setValueAtTime(180, now);
      osc.frequency.linearRampToValueAtTime(105, now + 0.3);
      gain.gain.setValueAtTime(0.14, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.35);
      osc.start(now);
      osc.stop(now + 0.35);
    }
  }

  speak(text) {
    this.clipText.textContent = text;
    if (!('speechSynthesis' in window)) return;
    window.speechSynthesis.cancel();
    const u = new SpeechSynthesisUtterance(text);
    u.lang = 'pt-BR';
    if (this.googleVoice) u.voice = this.googleVoice;
    u.rate = 1.03;
    u.pitch = 1.12;
    window.speechSynthesis.speak(u);
  }

  loadStage() {
    this.isTransitioning = false;
    if (this.stage >= tapes.length) {
      return this.endGame(true);
    }

    const t = tapes[this.stage];
    document.getElementById('stage-num').textContent = this.stage + 1;
    document.getElementById('tape-mission').textContent = t.mission;
    this.transcriptEl.textContent = t.rawText;

    this.slider.value = 50;
    this.freqReadout.textContent = '50';
    this.isTuned = false;
    this.slider.classList.remove('tuned-thumb');

    this.stampRack.innerHTML = '';
    const shuffled = [...t.stamps].sort(() => Math.random() - 0.5);
    shuffled.forEach(s => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'stamp-btn';
      btn.textContent = s.label;
      btn.disabled = true;
      btn.addEventListener('click', () => this.evaluateStamp(btn, s));
      this.stampRack.appendChild(btn);
    });

    this.checkTuning();
    setTimeout(() => this.speak(t.voice), 350);
  }

  checkTuning() {
    const t = tapes[this.stage];
    if (!t) return;
    const val = Number(this.slider.value);
    this.freqReadout.textContent = val;
    const diff = Math.abs(val - t.targetFreq);

    const wasTuned = this.isTuned;
    this.isTuned = diff <= 4;

    if (this.isTuned) {
      this.transcriptEl.classList.remove('static-blur');
      this.transcriptEl.classList.add('clear-signal');
      this.slider.classList.add('tuned-thumb');
      document.querySelectorAll('.stamp-btn').forEach(b => (b.disabled = false));

      if (!wasTuned) {
        this.playSfx('tuned');
        this.speak('Sinal limpo! Agora carimbe a opção correta!');
      }
    } else {
      this.transcriptEl.classList.add('static-blur');
      this.transcriptEl.classList.remove('clear-signal');
      this.slider.classList.remove('tuned-thumb');
      document.querySelectorAll('.stamp-btn').forEach(b => (b.disabled = true));
    }
    this.wavePhase += 0.35;
    this.drawWave();
  }

  evaluateStamp(btn, stampData) {
    if (this.isTransitioning || this.gameEnded || !this.isTuned || btn.dataset.locked) return;
    btn.dataset.locked = 'true';

    if (stampData.correct) {
      this.isTransitioning = true;
      btn.classList.add('stamped-ok');
      this.playSfx('success');
      this.score += 200;
      window.LudikoGame?.correct();
      document.getElementById('score-val').textContent = this.score;
      this.speak(stampData.reply);

      document.querySelectorAll('.stamp-btn').forEach(b => (b.disabled = true));
      setTimeout(() => {
        this.stage++;
        this.loadStage();
      }, 2800);
    } else {
      btn.classList.add('stamped-err');
      this.playSfx('error');
      this.lives = Math.max(0, this.lives - 1);
      window.LudikoGame?.wrong();
      if (this.hearts[this.lives]) this.hearts[this.lives].classList.add('lost');
      this.speak(stampData.reply);

      if (this.lives <= 0) {
        this.isTransitioning = true;
        setTimeout(() => this.endGame(false), 1200);
      } else {
        setTimeout(() => {
          btn.classList.remove('stamped-err');
          delete btn.dataset.locked;
        }, 900);
      }
    }
  }

  drawWave() {
    if (!this.ctx || !this.canvas) return;
    this.ctx.clearRect(0, 0, this.canvas.width, this.canvas.height);
    const t = tapes[this.stage];
    const diff = t ? Math.abs(Number(this.slider.value) - t.targetFreq) : 0;
    const noise = Math.min(26, diff * 0.65);
    const time = this.wavePhase + Date.now() * 0.004;

    this.ctx.save();
    this.ctx.beginPath();
    const baseY = this.canvas.height * 0.5;

    for (let x = 0; x <= this.canvas.width; x += 6) {
      const cleanWave = Math.sin(x * 0.016 + time) * 16;
      const staticJitter = this.isTuned ? 0 : Math.sin(x * 0.19 + time * 3.1) * noise * 0.55;
      const y = baseY + cleanWave + staticJitter;
      if (x === 0) this.ctx.moveTo(x, y);
      else this.ctx.lineTo(x, y);
    }

    this.ctx.strokeStyle = this.isTuned ? '#10b981' : '#f59e0b';
    this.ctx.lineWidth = this.isTuned ? 4.5 : 3;
    this.ctx.lineCap = 'round';
    this.ctx.lineJoin = 'round';
    this.ctx.shadowColor = this.isTuned ? 'rgba(16, 185, 129, 0.45)' : 'rgba(245, 158, 11, 0.45)';
    this.ctx.shadowBlur = 10;
    this.ctx.stroke();
    this.ctx.restore();
  }

  endGame(won) {
    if (this.gameEnded) return;
    this.gameEnded = true;
    this.isTransitioning = true;
    window.LudikoGame?.finish(Boolean(won), Math.max(0, this.lives));
    document.getElementById('end-overlay').classList.remove('hidden');
    document.getElementById('modal-title').textContent = won
      ? 'Técnico de Som Estelar!'
      : 'Sinal Perdido!';
    const msg = won
      ? `Excelente! Você sintonizou e restaurou todas as fitas com o Clip, atingindo ${this.score} Hz!`
      : `A estática tomou conta desta vez (${this.score} Hz). Vamos sintonizar novamente?`;
    document.getElementById('modal-desc').textContent = msg;
    this.speak(msg);
  }

  restart() {
    this.stage = 0;
    this.score = 0;
    this.lives = 3;
    document.getElementById('score-val').textContent = '0';
    this.hearts.forEach(h => h.classList.remove('lost'));
    document.getElementById('end-overlay').classList.add('hidden');
    this.loadStage();
  }
}

const ludikoOriginalFinish = window.LudikoGame?.finish?.bind(window.LudikoGame);
if (window.LudikoGame && ludikoOriginalFinish) {
  window.LudikoGame.finish = (concluido, vidasInformadas) => {
    const inst = window.__ludikoGame;
    const remaining = inst && typeof inst.lives === 'number'
      ? Math.max(0, inst.lives)
      : (typeof vidasInformadas === 'number' ? vidasInformadas : 3);
    ludikoOriginalFinish(Boolean(concluido), remaining);
  };
}

function leaveGame() {
  window.speechSynthesis?.cancel?.();
  const inst = window.__ludikoGame;
  const remaining = inst && typeof inst.lives === 'number' ? Math.max(0, inst.lives) : 3;
  window.LudikoGame?.finish(false, remaining);
  window.LudikoGame?.home();
}
window.leaveGame = leaveGame;

function bootstrapLudikoGame() {
  if (window.__ludikoGame) return;
  window.__ludikoGame = new CorruptedTapeGame();
}
if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', bootstrapLudikoGame);
} else {
  bootstrapLudikoGame();
}
