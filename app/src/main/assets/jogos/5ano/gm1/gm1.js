const marketOrders = [
  {
    goal: 'PEDIDO 1: Equilibre a balança para obter exatamente 3/4 (três quartos) de elixir estelar!',
    targetDisplay: '3/4',
    targetValue: 0.75,
    voice: 'Um mercador pediu exatamente três quartos de elixir estelar! Toque ou arraste os frascos decimais ou fracionários até o prato direito para nivelar a balança!',
    tokens: [
      { label: '0,50', sub: 'Metade', val: 0.5 },
      { label: '0,25', sub: 'Um quarto', val: 0.25 },
      { label: '0,10', sub: 'Um décimo', val: 0.1 },
      { label: '1/2', sub: 'Fração', val: 0.5 },
      { label: '0,40', sub: 'Quatro décimos', val: 0.4 }
    ],
    successReply: 'Equilíbrio perfeito! Zero vírgula cinquenta mais zero vírgula vinte e cinco é igual a três quartos!'
  },
  {
    goal: 'PEDIDO 2: Combine frações para formar 1 inteiro (1,00) de cristal líquido!',
    targetDisplay: '1,00',
    targetValue: 1.0,
    voice: 'Agora precisamos completar um inteiro exato! Combine os frascos de frações no prato direito até a balança ficar totalmente reta!',
    tokens: [
      { label: '1/2', sub: 'Meio', val: 0.5 },
      { label: '1/4', sub: 'Quarto', val: 0.25 },
      { label: '0,25', sub: 'Decimal', val: 0.25 },
      { label: '3/5', sub: 'Três quintos', val: 0.6 },
      { label: '0,10', sub: 'Décimo', val: 0.1 }
    ],
    successReply: 'Maravilha! Meio mais dois quartos completa exatamente um inteiro!'
  },
  {
    goal: 'PEDIDO 3: Equilibre o prato com o equivalente decimal de 3/5 (três quintos)!',
    targetDisplay: '3/5',
    targetValue: 0.6,
    voice: 'Desafio de equivalência! Quanto vale três quintos em número decimal? Toque ou arraste os pesos até equilibrar a trave!',
    tokens: [
      { label: '0,30', sub: 'Três décimos', val: 0.3 },
      { label: '0,30', sub: 'Três décimos', val: 0.3 },
      { label: '0,50', sub: 'Meio', val: 0.5 },
      { label: '1/5', sub: 'Um quinto', val: 0.2 },
      { label: '0,25', sub: 'Um quarto', val: 0.25 }
    ],
    successReply: 'Brilhante! Três quintos equivalem a seis décimos, ou zero vírgula sessenta!'
  },
  {
    goal: 'PEDIDO 4: Pese exatamente 0,85 (oitenta e cinco centésimos) de pó de pérola!',
    targetDisplay: '0,85',
    targetValue: 0.85,
    voice: 'Último cliente do mercado flutuante! Combine frações e decimais no prato até marcar zero vírgula oitenta e cinco!',
    tokens: [
      { label: '3/4', sub: '0,75', val: 0.75 },
      { label: '0,10', sub: '1/10', val: 0.1 },
      { label: '1/2', sub: '0,50', val: 0.5 },
      { label: '0,35', sub: 'Decimal', val: 0.35 },
      { label: '0,20', sub: '1/5', val: 0.2 }
    ],
    successReply: 'Sensacional! Você e o Clip dominam frações equivalentes e números decimais!'
  }
];

class FloatingMarketGame {
  constructor() {
    this.stage = 0;
    this.score = 0;
    this.lives = 3;
    this.isTransitioning = false;
    this.gameEnded = false;
    this.userSum = 0;
    this.addedItems = [];
    this.floatingTokens = [];
    this.particles = [];
    this.draggedToken = null;
    this.rafActive = false;
    this.audioCtx = null;
    this.bgmStarted = false;
    this.googleVoice = null;

    this.oceanEl = document.getElementById('weights-ocean');
    this.beamEl = document.getElementById('scale-beam');
    this.rightPan = document.getElementById('right-pan');
    this.clipText = document.getElementById('clip-voice-text');
    this.hearts = document.querySelectorAll('.heart-icon');
    this.canvas = document.getElementById('scale-fx-canvas');
    this.ctx = this.canvas ? this.canvas.getContext('2d') : null;

    this.resizeCanvas();
    this.initVoice();
    window.addEventListener('resize', () => {
      this.resizeCanvas();
      this.layoutTokens();
    });
    window.addEventListener('orientationchange', () => {
      setTimeout(() => {
        this.resizeCanvas();
        this.layoutTokens();
      }, 200);
    });

    this.bindEvents();
    this.loadStage();
  }

  resizeCanvas() {
    if (!this.canvas) return;
    this.canvas.width = window.innerWidth;
    this.canvas.height = window.innerHeight;
  }

  spawnParticles(x, y, count = 14) {
    if (!this.ctx) return;
    const pastelColors = ['#c4b5fd', '#9ae6c4', '#fde08d', '#9ad5f5', '#fbcfe8'];
    for (let i = 0; i < count; i++) {
      const angle = (Math.PI * 2 * i) / count + (Math.random() - 0.5) * 0.4;
      const speed = 1.6 + Math.random() * 3.2;
      this.particles.push({
        x,
        y,
        vx: Math.cos(angle) * speed,
        vy: Math.sin(angle) * speed - 1.2,
        r: 4 + Math.random() * 5,
        color: pastelColors[i % pastelColors.length],
        alpha: 1
      });
    }
    this.startFxLoop();
  }

  updateAndDrawParticles() {
    if (!this.ctx || !this.canvas) return;
    this.ctx.clearRect(0, 0, this.canvas.width, this.canvas.height);

    for (let i = this.particles.length - 1; i >= 0; i--) {
      const p = this.particles[i];
      p.x += p.vx;
      p.y += p.vy;
      p.vy += 0.05;
      p.alpha -= 0.032;

      if (p.alpha <= 0) {
        this.particles.splice(i, 1);
        continue;
      }

      this.ctx.save();
      this.ctx.globalAlpha = Math.max(0, p.alpha);
      this.ctx.beginPath();
      this.ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
      this.ctx.fillStyle = p.color;
      this.ctx.fill();
      this.ctx.lineWidth = 1.5;
      this.ctx.strokeStyle = '#2d264b';
      this.ctx.stroke();
      this.ctx.restore();
    }
  }

  initVoice() {
    if (!('speechSynthesis' in window)) return;
    const pickVoice = () => {
      const voices = window.speechSynthesis.getVoices();
      this.googleVoice = voices.find(v => v.name.includes('Google português do Brasil') || v.name.includes('Google pt-BR'))
        || voices.find(v => v.lang === 'pt-BR' || v.lang === 'pt_BR')
        || voices.find(v => v.lang.startsWith('pt'));
    };
    pickVoice();
    if (window.speechSynthesis.onvoiceschanged !== undefined) {
      window.speechSynthesis.onvoiceschanged = pickVoice;
    }
  }

  bindEvents() {
    document.getElementById('btn-home').addEventListener('click', leaveGame);
    const btnPopupRestart = document.getElementById('btn-popup-restart');
    if (btnPopupRestart) btnPopupRestart.addEventListener('click', () => location.reload());
    const btnPopupHome = document.getElementById('btn-popup-home');
    if (btnPopupHome) btnPopupHome.addEventListener('click', leaveGame);

    const repeat = () => {
      this.initAudio();
      const o = marketOrders[this.stage];
      if (o) this.speak(o.voice);
    };
    document.getElementById('btn-sound').addEventListener('click', repeat);
    document.getElementById('clip-body').addEventListener('click', repeat);

    document.getElementById('btn-clear-pan').addEventListener('click', () => {
      this.initAudio();
      this.clearPan();
      this.speak('Prato esvaziado! Pode medir novamente.');
    });

    document.getElementById('btn-weigh-check').addEventListener('click', () => {
      this.initAudio();
      this.verifyBalance();
    });

    window.addEventListener('pointermove', (e) => {
      if (!this.draggedToken) return;
      const rOcean = this.oceanEl.getBoundingClientRect();
      this.draggedToken.x = e.clientX - rOcean.left - this.draggedToken.offX;
      this.draggedToken.y = e.clientY - rOcean.top - this.draggedToken.offY;
      this.draggedToken.el.style.left = `${this.draggedToken.x}px`;
      this.draggedToken.el.style.top = `${this.draggedToken.y}px`;

      const rPan = this.rightPan.getBoundingClientRect();
      const over = e.clientX >= rPan.left && e.clientX <= rPan.right && e.clientY >= rPan.top && e.clientY <= rPan.bottom;
      this.rightPan.classList.toggle('pan-hover', over);
    });

    window.addEventListener('pointerup', (e) => {
      if (!this.draggedToken) return;
      const rPan = this.rightPan.getBoundingClientRect();
      const over = e.clientX >= rPan.left && e.clientX <= rPan.right && e.clientY >= rPan.top && e.clientY <= rPan.bottom;
      this.rightPan.classList.remove('pan-hover');

      const moved = Math.hypot(e.clientX - this.draggedToken.startX, e.clientY - this.draggedToken.startY);
      if (over || moved < 14) {
        this.addWeightToPan(this.draggedToken.data, e.clientX, e.clientY);
      }
      this.draggedToken = null;
      this.layoutTokens();
    });

    window.addEventListener('pointercancel', () => {
      if (!this.draggedToken) return;
      this.rightPan.classList.remove('pan-hover');
      this.draggedToken = null;
      this.layoutTokens();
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
      this.startOceanPad();
    }
  }

  startOceanPad() {
    const pad = () => {
      if (!this.audioCtx) return;
      [130.81, 196.00, 246.94].forEach((f) => {
        const osc = this.audioCtx.createOscillator();
        const gain = this.audioCtx.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(f, this.audioCtx.currentTime);
        gain.gain.setValueAtTime(0.001, this.audioCtx.currentTime);
        gain.gain.linearRampToValueAtTime(0.015, this.audioCtx.currentTime + 2);
        gain.gain.exponentialRampToValueAtTime(0.0006, this.audioCtx.currentTime + 5.8);
        osc.connect(gain);
        gain.connect(this.audioCtx.destination);
        osc.start();
        osc.stop(this.audioCtx.currentTime + 5.9);
      });
    };
    pad();
    setInterval(pad, 5800);
  }

  playSfx(kind) {
    this.initAudio();
    const now = this.audioCtx.currentTime;
    const osc = this.audioCtx.createOscillator();
    const gain = this.audioCtx.createGain();
    osc.connect(gain);
    gain.connect(this.audioCtx.destination);

    if (kind === 'drop') {
      osc.type = 'sine';
      osc.frequency.setValueAtTime(440, now);
      osc.frequency.exponentialRampToValueAtTime(587.33, now + 0.12);
      gain.gain.setValueAtTime(0.14, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.15);
      osc.start(now);
      osc.stop(now + 0.15);
    } else if (kind === 'win') {
      osc.type = 'triangle';
      osc.frequency.setValueAtTime(523.25, now);
      osc.frequency.exponentialRampToValueAtTime(1046.5, now + 0.35);
      gain.gain.setValueAtTime(0.2, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.4);
      osc.start(now);
      osc.stop(now + 0.4);
    } else {
      osc.type = 'sawtooth';
      osc.frequency.setValueAtTime(175, now);
      osc.frequency.linearRampToValueAtTime(105, now + 0.32);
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
    u.pitch = 1.15;
    window.speechSynthesis.speak(u);
  }

  startFxLoop() {
    if (this.rafActive || !this.ctx) return;
    this.rafActive = true;
    requestAnimationFrame(() => this.loop());
  }

  layoutTokens() {
    const count = this.floatingTokens.length;
    if (!count) return;
    const w = this.oceanEl.clientWidth || window.innerWidth || 360;
    const cols = w < 560 ? 3 : count;
    const gapX = 12;
    const gapY = 14;
    const tokenSize = Math.min(108, Math.max(84, Math.floor((w - 24 - gapX * (cols - 1)) / cols)));
    const totalRows = Math.ceil(count / cols);

    for (let row = 0; row < totalRows; row++) {
      const start = row * cols;
      const rowItems = this.floatingTokens.slice(start, start + cols);
      const rowW = rowItems.length * tokenSize + (rowItems.length - 1) * gapX;
      const startX = Math.max(8, (w - rowW) / 2);

      rowItems.forEach((tok, colIdx) => {
        if (tok === this.draggedToken) return;
        tok.el.style.width = `${tokenSize}px`;
        tok.el.style.height = `${tokenSize}px`;
        tok.x = startX + colIdx * (tokenSize + gapX);
        tok.y = 10 + row * (tokenSize + gapY);
        tok.el.style.left = `${tok.x}px`;
        tok.el.style.top = `${tok.y}px`;
      });
    }

    this.oceanEl.style.minHeight = `${Math.max(150, totalRows * (tokenSize + gapY) + 18)}px`;
  }

  loadStage() {
    this.isTransitioning = false;
    if (this.stage >= marketOrders.length) {
      return this.endGame(true);
    }

    const order = marketOrders[this.stage];
    document.getElementById('stage-num').textContent = this.stage + 1;
    document.getElementById('order-goal').textContent = order.goal;
    document.getElementById('target-display').textContent = order.targetDisplay;
    document.getElementById('target-liquid').style.width = `${Math.min(100, order.targetValue * 100)}%`;

    this.clearPan();
    this.oceanEl.innerHTML = '';
    this.floatingTokens = [];

    order.tokens.forEach((tData) => {
      const el = document.createElement('div');
      el.className = 'weight-token';
      el.setAttribute('role', 'button');
      el.setAttribute('tabindex', '0');
      el.innerHTML = `<span class="token-main">${tData.label}</span><span class="token-sub">${tData.sub}</span>`;
      this.oceanEl.appendChild(el);

      const tok = {
        el,
        data: tData,
        x: 0,
        y: 0,
        startX: 0,
        startY: 0,
        offX: 0,
        offY: 0
      };

      el.addEventListener('pointerdown', (e) => {
        if (this.isTransitioning || this.gameEnded) return;
        this.initAudio();
        this.draggedToken = tok;
        tok.startX = e.clientX;
        tok.startY = e.clientY;
        const r = el.getBoundingClientRect();
        tok.offX = e.clientX - r.left;
        tok.offY = e.clientY - r.top;
      });

      this.floatingTokens.push(tok);
    });

    this.layoutTokens();
    setTimeout(() => this.speak(order.voice), 350);
  }

  addWeightToPan(tData, clientX, clientY) {
    this.playSfx('drop');
    this.userSum = Math.round((this.userSum + tData.val) * 100) / 100;
    this.addedItems.push(tData.label);
    this.updateScaleVisuals();

    const rPan = this.rightPan.getBoundingClientRect();
    const px = clientX || (rPan.left + rPan.width / 2);
    const py = clientY || (rPan.top + rPan.height / 2);
    this.spawnParticles(px, py, 12);
  }

  clearPan() {
    this.userSum = 0;
    this.addedItems = [];
    this.updateScaleVisuals();
  }

  updateScaleVisuals() {
    const order = marketOrders[this.stage];
    if (!order) return;

    document.getElementById('current-decimal').textContent = this.userSum.toFixed(2).replace('.', ',');
    document.getElementById('current-fraction').textContent = this.addedItems.length ? this.addedItems.join(' + ') : '0';
    document.getElementById('user-liquid').style.width = `${Math.min(100, this.userSum * 100)}%`;

    const diff = this.userSum - order.targetValue;
    const angle = Math.max(-12, Math.min(12, diff * 22));
    this.beamEl.style.setProperty('--beam-angle', `${angle}deg`);
  }

  verifyBalance() {
    if (this.isTransitioning || this.gameEnded) return;
    const order = marketOrders[this.stage];
    if (!order) return;

    if (Math.abs(this.userSum - order.targetValue) < 0.001) {
      this.isTransitioning = true;
      this.playSfx('win');
      this.score += 200;
      window.LudikoGame?.correct();
      document.getElementById('score-val').textContent = this.score;
      this.speak(order.successReply);

      const rBeam = this.beamEl.getBoundingClientRect();
      this.spawnParticles(rBeam.left + rBeam.width / 2, rBeam.top, 24);

      setTimeout(() => {
        this.stage++;
        this.loadStage();
      }, 2800);
    } else {
      this.playSfx('err');
      this.lives = Math.max(0, this.lives - 1);
      window.LudikoGame?.wrong();
      if (this.hearts[this.lives]) this.hearts[this.lives].classList.add('lost');
      const hint = this.userSum < order.targetValue
        ? 'O prato direito ainda está mais leve! Falta quantidade para equilibrar.'
        : 'Passou do peso! O prato direito afundou demais. Esvazie e tente de novo!';
      this.speak(hint);

      if (this.lives <= 0) {
        this.isTransitioning = true;
        setTimeout(() => this.endGame(false), 1200);
      }
    }
  }

  loop() {
    this.updateAndDrawParticles();
    if (this.particles.length > 0) {
      requestAnimationFrame(() => this.loop());
    } else {
      if (this.ctx && this.canvas) {
        this.ctx.clearRect(0, 0, this.canvas.width, this.canvas.height);
      }
      this.rafActive = false;
    }
  }

  endGame(won) {
    if (this.gameEnded) return;
    this.gameEnded = true;
    this.isTransitioning = true;
    window.LudikoGame?.finish(Boolean(won), Math.max(0, this.lives));
    document.getElementById('end-overlay').classList.remove('hidden');
    document.getElementById('modal-title').textContent = won
      ? 'Mestre das Medidas!'
      : 'Balança Descalibrada!';
    const msg = won
      ? `Incrível! Você equilibrou todos os pedidos de frações e decimais com o Clip e ganhou ${this.score} pérolas!`
      : `Os pratos desequilibraram desta vez (${this.score} pérolas). Vamos pesar novamente?`;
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
  window.__ludikoGame = new FloatingMarketGame();
}
if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', bootstrapLudikoGame);
} else {
  bootstrapLudikoGame();
}
