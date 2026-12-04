const missions = [
  {
    left: '“Não',
    right: 'deixei a comporta do coral aberta!”',
    goal: 'Meta da Costura: Fazer a guardiã NEGAR a culpa (ela fechou a comporta!).',
    voice: 'A correnteza rasgou a pontuação! Segure e arraste até o rasgo a bolha que faz a guardiã negar a culpa e provar que fechou a comporta.',
    bubbles: [
      {
        label: ', (vírgula)',
        correct: true,
        reply: 'Costura perfeita! Com a vírgula depois de “Não”, ela nega a acusação!'
      },
      {
        label: '· (sem vírgula)',
        correct: false,
        reply: 'Sem vírgula após o “Não”, a frase passa a ideia de que ela deixou a comporta aberta!'
      },
      {
        label: '? (interrogação)',
        correct: false,
        reply: 'Ela não estava fazendo uma pergunta, estava se defendendo!'
      }
    ]
  },
  {
    left: 'As águas do recife esquentaram,',
    right: 'as tartarugas procuraram águas mais fundas.',
    goal: 'Meta da Costura: Unir as partes com um conectivo que indique CONSEQUÊNCIA.',
    voice: 'Agora as duas partes da notícia se soltaram! Arraste para o rasgo a bolha com o conectivo que mostra a consequência do aquecimento da água.',
    bubbles: [
      {
        label: 'portanto',
        correct: true,
        reply: 'Isso! “Portanto” costura a causa e a consequência com clareza!'
      },
      {
        label: 'embora',
        correct: false,
        reply: '“Embora” indica oposição ou concessão, e não consequência!'
      },
      {
        label: 'jamais',
        correct: false,
        reply: '“Jamais” muda completamente o sentido do que aconteceu!'
      }
    ]
  },
  {
    left: 'O submarino de pesquisa',
    right: 'que havia sumido ontem — foi achado perto da ilha.',
    goal: 'Meta da Costura: Abrir a explicação intercalada com a pontuação adequada.',
    voice: 'Repare que depois do rasgo há um travessão fechando uma explicação. Qual bolha devemos arrastar para abrir essa explicação?',
    bubbles: [
      {
        label: '— (travessão)',
        correct: true,
        reply: 'Mandou muito bem! Os dois travessões delimitam a explicação no meio da frase!'
      },
      {
        label: '! (exclamação)',
        correct: false,
        reply: 'Um ponto de exclamação no meio da frase quebraria a estrutura da notícia!'
      },
      {
        label: ': (dois-pontos)',
        correct: false,
        reply: 'Como o trecho fecha com travessão, precisamos abrir com travessão também!'
      }
    ]
  },
  {
    left: 'Os golfinhos voltaram para a baía',
    right: 'o barulho dos motores diminuiu bastante.',
    goal: 'Meta da Costura: Unir as orações explicando o MOTIVO ou CAUSA.',
    voice: 'Última costura estelar! Qual bolha explica o motivo pelo qual os golfinhos voltaram para a baía?',
    bubbles: [
      {
        label: 'porque',
        correct: true,
        reply: 'Sensacional! Você costurou todas as notícias com precisão!'
      },
      {
        label: 'contudo',
        correct: false,
        reply: '“Contudo” indica oposição, e não o motivo pelo qual os golfinhos voltaram!'
      },
      {
        label: 'talvez',
        correct: false,
        reply: 'O retorno já aconteceu, então não se trata de uma dúvida!'
      }
    ]
  }
];

class StarlightStitchGame {
  constructor() {
    this.stage = 0;
    this.score = 0;
    this.lives = 3;
    this.isTransitioning = false;
    this.gameEnded = false;
    this.bubbles = [];
    this.particles = [];
    this.draggedBubble = null;
    this.selectedBubble = null;
    this.rafActive = false;
    this.pointer = { x: window.innerWidth / 2, y: window.innerHeight / 2 };
    this.audioCtx = null;
    this.bgmRunning = false;
    this.googleVoice = null;

    this.canvas = document.getElementById('fx-canvas');
    this.ctx = this.canvas ? this.canvas.getContext('2d') : null;
    this.oceanEl = document.getElementById('bubble-ocean');
    this.slotEl = document.getElementById('stitch-slot');
    this.bannerEl = document.getElementById('torn-banner');
    this.clipBody = document.getElementById('clip-body');
    this.spoolEl = document.getElementById('star-spool');
    this.clipText = document.getElementById('clip-voice-text');
    this.hearts = document.querySelectorAll('.heart-icon');

    this.initVoices();
    this.resizeCanvas();
    window.addEventListener('resize', () => this.resizeCanvas());
    this.setupControls();
    this.loadStage();
    window.addEventListener('resize', () => this.layoutBubbles());
  }

  initVoices() {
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

  resizeCanvas() {
    this.canvas.width = window.innerWidth;
    this.canvas.height = window.innerHeight;
  }

  setupControls() {
    document.getElementById('btn-home').addEventListener('click', leaveGame);

    const btnPopupRestart = document.getElementById('btn-popup-restart');
    if (btnPopupRestart) btnPopupRestart.addEventListener('click', () => location.reload());

    const btnPopupHome = document.getElementById('btn-popup-home');
    if (btnPopupHome) btnPopupHome.addEventListener('click', leaveGame);

    const repeatSpeech = () => {
      this.initAudio();
      const m = missions[this.stage];
      if (m) this.speak(m.voice);
    };

    document.getElementById('btn-sound').addEventListener('click', repeatSpeech);
    this.clipBody.addEventListener('click', repeatSpeech);

    this.slotEl.addEventListener('click', () => {
      if (this.isTransitioning || this.gameEnded || !this.selectedBubble) return;
      this.initAudio();
      const chosen = this.selectedBubble;
      this.clearSelectedBubble();
      this.evaluateBubble(chosen);
    });

    window.addEventListener('pointermove', (e) => {
      this.pointer.x = e.clientX;
      this.pointer.y = e.clientY;
      this.reactClipToPointer(e.clientX, e.clientY);

      if (this.draggedBubble) {
        const oceanRect = this.oceanEl.getBoundingClientRect();
        this.draggedBubble.x = e.clientX - this.draggedBubble.offsetX;
        this.draggedBubble.y = e.clientY - this.draggedBubble.offsetY;
        this.draggedBubble.el.style.left = `${this.draggedBubble.x - oceanRect.left}px`;
        this.draggedBubble.el.style.top = `${this.draggedBubble.y - oceanRect.top}px`;
        this.checkSlotProximity();
        this.startFxLoop();
      }
    });

    window.addEventListener('pointerup', () => {
      if (this.draggedBubble) {
        this.releaseBubble(this.draggedBubble);
        this.draggedBubble = null;
      }
    });
  }

  reactClipToPointer(px, py) {
    const rect = this.clipBody.getBoundingClientRect();
    const cx = rect.left + rect.width / 2;
    const cy = rect.top + rect.height / 2;
    const angle = Math.atan2(py - cy, px - cx) * (180 / Math.PI);
    const tilt = Math.max(-8, Math.min(8, angle * 0.1));
    this.clipBody.style.transform = `rotate(${tilt}deg) translateY(${Math.sin(Date.now() * 0.004) * 5}px)`;
  }

  initAudio() {
    if (!this.audioCtx) {
      const AudioContext = window.AudioContext || window.webkitAudioContext;
      this.audioCtx = new AudioContext();
    }
    if (this.audioCtx.state === 'suspended') this.audioCtx.resume();
    if (!this.bgmRunning) {
      this.bgmRunning = true;
      this.startOceanHarmonics();
    }
  }

  startOceanHarmonics() {
    const playChord = () => {
      if (!this.audioCtx) return;
      const freqs = [130.81, 196.0, 246.94, 329.63];
      freqs.forEach((f) => {
        const osc = this.audioCtx.createOscillator();
        const gain = this.audioCtx.createGain();
        osc.type = 'sine';
        osc.frequency.setValueAtTime(f, this.audioCtx.currentTime);
        gain.gain.setValueAtTime(0.001, this.audioCtx.currentTime);
        gain.gain.linearRampToValueAtTime(0.015, this.audioCtx.currentTime + 2.2);
        gain.gain.exponentialRampToValueAtTime(0.0008, this.audioCtx.currentTime + 6.0);
        osc.connect(gain);
        gain.connect(this.audioCtx.destination);
        osc.start();
        osc.stop(this.audioCtx.currentTime + 6.1);
      });
    };
    playChord();
    setInterval(playChord, 5800);
  }

  playTone(kind) {
    this.initAudio();
    const now = this.audioCtx.currentTime;
    const osc = this.audioCtx.createOscillator();
    const gain = this.audioCtx.createGain();
    osc.connect(gain);
    gain.connect(this.audioCtx.destination);

    if (kind === 'stitch') {
      osc.type = 'triangle';
      osc.frequency.setValueAtTime(523.25, now);
      osc.frequency.exponentialRampToValueAtTime(1046.5, now + 0.35);
      gain.gain.setValueAtTime(0.2, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.4);
      osc.start(now);
      osc.stop(now + 0.4);
    } else {
      osc.type = 'sawtooth';
      osc.frequency.setValueAtTime(190, now);
      osc.frequency.linearRampToValueAtTime(115, now + 0.3);
      gain.gain.setValueAtTime(0.12, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.32);
      osc.start(now);
      osc.stop(now + 0.32);
    }
  }

  speak(text) {
    this.clipText.textContent = text;
    if (!('speechSynthesis' in window)) return;
    window.speechSynthesis.cancel();
    window.speechSynthesis.resume?.();
    setTimeout(() => {
      const u = new SpeechSynthesisUtterance(text);
      u.lang = 'pt-BR';
      if (this.googleVoice) u.voice = this.googleVoice;
      u.rate = 1.03;
      u.pitch = 1.12;
      window.speechSynthesis.speak(u);
    }, 50);
  }

  clearSelectedBubble() {
    if (this.selectedBubble) this.selectedBubble.el.classList.remove('selected-touch-item');
    this.selectedBubble = null;
    this.slotEl.classList.remove('drop-target-ready');
  }

  layoutBubbles() {
    const oceanW = this.oceanEl.clientWidth || window.innerWidth || 360;
    const count = this.bubbles.length || 1;
    const step = Math.max(104, (oceanW - 24) / count);
    this.bubbles.forEach((b, idx) => {
      b.x = Math.max(8, Math.min(oceanW - 132, 12 + idx * step));
      b.y = 18 + (idx % 2) * 48;
      b.el.style.left = `${b.x}px`;
      b.el.style.top = `${b.y}px`;
    });
  }

  startFxLoop() {
    if (this.rafActive || !this.ctx) return;
    this.rafActive = true;
    requestAnimationFrame(() => this.updateLoop());
  }

  loadStage() {
    this.isTransitioning = false;
    this.clearSelectedBubble();
    if (this.stage >= missions.length) {
      return this.endGame(true);
    }
    const m = missions[this.stage];
    document.getElementById('stage-num').textContent = this.stage + 1;
    document.getElementById('text-left').textContent = m.left;
    document.getElementById('text-right').textContent = m.right;
    document.getElementById('meaning-goal').textContent = m.goal;
    this.slotEl.innerHTML = '<span class="slot-spark">✦ ARRASTE A BOLHA AQUI ✦</span>';
    this.bannerEl.classList.remove('stitched-success');

    this.oceanEl.innerHTML = '';
    this.bubbles = [];

    const shuffled = [...m.bubbles].sort(() => Math.random() - 0.5);
    shuffled.forEach((bData, idx) => {
      const el = document.createElement('div');
      el.className = 'word-bubble';
      el.textContent = bData.label;
      this.oceanEl.appendChild(el);

      const startX = window.innerWidth * 0.22 + idx * (window.innerWidth * 0.22);
      const startY = 40 + idx * 52;

      const bubbleObj = {
        el,
        data: bData,
        x: startX,
        y: startY,
        vy: -0.55 - Math.random() * 0.35,
        wobbleOffset: Math.random() * 100,
        offsetX: 0,
        offsetY: 0
      };

      el.addEventListener('pointerdown', (e) => {
        if (this.isTransitioning || this.gameEnded) return;
        this.initAudio();
        this.draggedBubble = bubbleObj;
        el.classList.add('dragging');
        const rect = el.getBoundingClientRect();
        bubbleObj.offsetX = e.clientX - rect.left;
        bubbleObj.offsetY = e.clientY - rect.top;
      });
      el.addEventListener('click', () => {
        if (this.isTransitioning || this.gameEnded) return;
        this.initAudio();
        if (this.selectedBubble === bubbleObj) {
          this.clearSelectedBubble();
          return;
        }
        this.clearSelectedBubble();
        this.selectedBubble = bubbleObj;
        el.classList.add('selected-touch-item');
        this.slotEl.classList.add('drop-target-ready');
      });

      this.bubbles.push(bubbleObj);
    });

    this.layoutBubbles();
    setTimeout(() => this.speak(m.voice), 350);
  }

  checkSlotProximity() {
    const slotRect = this.slotEl.getBoundingClientRect();
    const bRect = this.draggedBubble.el.getBoundingClientRect();
    const overlap = !(
      bRect.right < slotRect.left ||
      bRect.left > slotRect.right ||
      bRect.bottom < slotRect.top ||
      bRect.top > slotRect.bottom
    );
    this.slotEl.classList.toggle('slot-hover', overlap);
    return overlap;
  }

  releaseBubble(bubble) {
    bubble.el.classList.remove('dragging');
    const isOverSlot = this.checkSlotProximity();
    this.slotEl.classList.remove('slot-hover');
    if (!isOverSlot) {
      this.layoutBubbles();
      return;
    }
    this.evaluateBubble(bubble);
  }

  evaluateBubble(bubble) {
    if (this.isTransitioning || this.gameEnded) return;
    if (bubble.data.correct) {
      this.isTransitioning = true;
      this.playTone('stitch');
      this.slotEl.textContent = bubble.data.label;
      this.bannerEl.classList.add('stitched-success');
      this.score += 150;
      window.LudikoGame?.correct();
      document.getElementById('score-val').textContent = this.score;
      this.spawnBurst(this.pointer.x, this.pointer.y, '#10b981');
      this.speak(bubble.data.reply);

      this.bubbles.forEach(b => (b.el.style.pointerEvents = 'none'));
      setTimeout(() => {
        this.stage++;
        this.loadStage();
      }, 2500);
    } else {
      this.playTone('error');
      this.lives = Math.max(0, this.lives - 1);
      window.LudikoGame?.wrong();
      if (this.hearts[this.lives]) this.hearts[this.lives].classList.add('lost');
      this.spawnBurst(this.pointer.x, this.pointer.y, '#f43f5e');
      this.speak(bubble.data.reply);
      bubble.y = Math.max(80, this.oceanEl.clientHeight - 100);

      if (this.lives <= 0) {
        this.isTransitioning = true;
        setTimeout(() => this.endGame(false), 1200);
      }
    }
  }

  spawnBurst(x, y, color) {
    if (!this.ctx) return;
    for (let i = 0; i < 24; i++) {
      this.particles.push({
        x,
        y,
        vx: (Math.random() - 0.5) * 9,
        vy: (Math.random() - 0.5) * 9,
        life: 1,
        color
      });
    }
    this.startFxLoop();
  }

  updateLoop() {
    this.ctx.clearRect(0, 0, this.canvas.width, this.canvas.height);

    const oceanRect = this.oceanEl.getBoundingClientRect();
    const time = Date.now() * 0.0025;

    this.bubbles.forEach((b) => {
      if (b !== this.draggedBubble) {
        b.y += b.vy;
        b.x += Math.sin(time + b.wobbleOffset) * 0.65;

        if (b.y < 10) {
          b.y = Math.max(80, oceanRect.height - 90);
        }
        b.el.style.left = `${b.x}px`;
        b.el.style.top = `${b.y}px`;
      } else {
        b.el.style.left = `${b.x - oceanRect.left}px`;
        b.el.style.top = `${b.y - oceanRect.top}px`;
      }
    });

    if (this.draggedBubble) {
      const spoolRect = this.spoolEl.getBoundingClientRect();
      const startX = spoolRect.left + spoolRect.width / 2;
      const startY = spoolRect.top + spoolRect.height / 2;

      const bRect = this.draggedBubble.el.getBoundingClientRect();
      const endX = bRect.left + bRect.width / 2;
      const endY = bRect.top + bRect.height / 2;

      this.ctx.save();
      this.ctx.beginPath();
      this.ctx.moveTo(startX, startY);
      const cpX = (startX + endX) / 2;
      const cpY = Math.min(startY, endY) - 50;
      this.ctx.quadraticCurveTo(cpX, cpY, endX, endY);
      this.ctx.strokeStyle = '#f59e0b';
      this.ctx.lineWidth = 3.5;
      this.ctx.shadowColor = 'rgba(245, 158, 11, 0.5)';
      this.ctx.shadowBlur = 10;
      this.ctx.stroke();
      this.ctx.restore();
    }

    for (let i = this.particles.length - 1; i >= 0; i--) {
      const p = this.particles[i];
      p.x += p.vx;
      p.y += p.vy;
      p.life -= 0.03;
      if (p.life <= 0) {
        this.particles.splice(i, 1);
        continue;
      }
      this.ctx.fillStyle = p.color;
      this.ctx.globalAlpha = p.life;
      this.ctx.beginPath();
      this.ctx.arc(p.x, p.y, 5, 0, Math.PI * 2);
      this.ctx.fill();
      this.ctx.globalAlpha = 1;
    }

    window.addEventListener('resize', () => this.layoutBubbles());
  }

  endGame(won) {
    if (this.gameEnded) return;
    this.gameEnded = true;
    this.isTransitioning = true;
    window.LudikoGame?.finish(Boolean(won), Math.max(0, this.lives));
    document.getElementById('end-overlay').classList.remove('hidden');
    document.getElementById('modal-title').textContent = won
      ? 'Mestre da Costura Estelar!'
      : 'O Fio de Luz Embaraçou!';
    const msg = won
      ? `Incrível! Você e o Clip costuraram todas as notícias com ${this.score} pontos!`
      : `As correntes levaram as bolhas desta vez! Você fez ${this.score} pontos. Vamos costurar de novo?`;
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
  window.__ludikoGame = new StarlightStitchGame();
}
if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', bootstrapLudikoGame);
} else {
  bootstrapLudikoGame();
}
