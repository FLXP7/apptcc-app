const engineBlueprints = [
  {
    goal: 'MOTOR 1: Monte a propulsão → [Substantivo] + [Verbo de Ação] + [Advérbio de Modo]',
    roles: ['SUBSTANTIVO', 'VERBO', 'ADVÉRBIO'],
    voice: 'Precisamos ligar a hélice! Encaixe primeiro quem realiza a ação, depois o verbo e, por último, o advérbio de modo. Depois, toque ou segure a válvula!',
    gears: [
      { word: 'O submarino', type: 'substantivo', slot: 0 },
      { word: 'mergulhou', type: 'verbo', slot: 1 },
      { word: 'rapidamente', type: 'advérbio', slot: 2 },
      { word: 'azul', type: 'adjetivo', slot: -1 },
      { word: 'embora', type: 'conjunção', slot: -1 }
    ],
    successSpeech: 'Vrumm! “O submarino mergulhou rapidamente.” Que potência sintática!'
  },
  {
    goal: 'MOTOR 2: Turbina dos Corais → [Substantivo] + [Adjetivo] + [Verbo]',
    roles: ['SUBSTANTIVO', 'ADJETIVO', 'VERBO'],
    voice: 'Agora queremos descrever os corais! Encaixe o substantivo no primeiro eixo, o adjetivo no segundo e o verbo no terceiro!',
    gears: [
      { word: 'Os corais', type: 'substantivo', slot: 0 },
      { word: 'luminosos', type: 'adjetivo', slot: 1 },
      { word: 'brilham', type: 'verbo', slot: 2 },
      { word: 'ontem', type: 'advérbio', slot: -1 },
      { word: 'porque', type: 'conjunção', slot: -1 }
    ],
    successSpeech: 'Uau! “Os corais luminosos brilham.” O motor está girando liso!'
  },
  {
    goal: 'MOTOR 3: Radar de Correnteza → [Pronome] + [Verbo] + [Substantivo]',
    roles: ['PRONOME', 'VERBO', 'SUBSTANTIVO'],
    voice: 'Atenção no radar! Encaixe o pronome no primeiro eixo, depois o verbo e, por fim, o substantivo!',
    gears: [
      { word: 'Nós', type: 'pronome', slot: 0 },
      { word: 'exploramos', type: 'verbo', slot: 1 },
      { word: 'o abismo', type: 'substantivo', slot: 2 },
      { word: 'profundo', type: 'adjetivo', slot: -1 },
      { word: 'muito', type: 'advérbio', slot: -1 }
    ],
    successSpeech: 'Perfeito! “Nós exploramos o abismo.” Pressão total na caldeira!'
  },
  {
    goal: 'MOTOR 4: Hélice Supersônica → [Substantivo] + [Verbo] + [Conjunção]',
    roles: ['SUBSTANTIVO', 'VERBO', 'CONJUNÇÃO'],
    voice: 'Último motor! Encaixe o substantivo, o verbo e a conjunção que prepara uma ideia de oposição na frase!',
    gears: [
      { word: 'A baleia', type: 'substantivo', slot: 0 },
      { word: 'cantou', type: 'verbo', slot: 1 },
      { word: 'porém', type: 'conjunção', slot: 2 },
      { word: 'gigante', type: 'adjetivo', slot: -1 },
      { word: 'ela', type: 'pronome', slot: -1 }
    ],
    successSpeech: 'Sensacional! Todos os 4 motores estão operando em sintonia perfeita!'
  }
];

class SyntaxEngineGame {
  constructor() {
    this.stage = 0;
    this.score = 0;
    this.lives = 3;
    this.isTransitioning = false;
    this.gameEnded = false;
    this.mountedGears = [null, null, null];
    this.floatingGears = [];
    this.particles = [];
    this.dragged = null;
    this.didDrag = false;
    this.selectedGear = null;
    this.rafActive = false;
    this.isPressurizing = false;
    this.pressure = 0;
    this.audioCtx = null;
    this.bgmStarted = false;
    this.googleVoice = null;

    this.canvas = document.getElementById('engine-canvas');
    this.ctx = this.canvas ? this.canvas.getContext('2d') : null;
    this.oceanEl = document.getElementById('gear-ocean');
    this.slots = document.querySelectorAll('.axle-slot');
    this.valveBtn = document.getElementById('valve-trigger');
    this.pressureFill = document.getElementById('pressure-fill');
    this.clipText = document.getElementById('clip-voice-text');
    this.hearts = document.querySelectorAll('.heart-icon');

    this.initVoice();
    this.resize();
    window.addEventListener('resize', () => {
      this.resize();
      this.layoutGears();
    });
    window.addEventListener('orientationchange', () => {
      setTimeout(() => {
        this.resize();
        this.layoutGears();
      }, 200);
    });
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
    if (!this.canvas) return;
    this.canvas.width = window.innerWidth;
    this.canvas.height = window.innerHeight;
  }

  bindEvents() {
    document.getElementById('btn-home').addEventListener('click', leaveGame);

    const btnPopupRestart = document.getElementById('btn-popup-restart');
    if (btnPopupRestart) btnPopupRestart.addEventListener('click', () => location.reload());

    const btnPopupHome = document.getElementById('btn-popup-home');
    if (btnPopupHome) btnPopupHome.addEventListener('click', leaveGame);

    const repeat = () => {
      this.initAudio();
      const bp = engineBlueprints[this.stage];
      if (bp) this.speak(bp.voice);
    };
    document.getElementById('btn-sound').addEventListener('click', repeat);
    document.getElementById('clip-body').addEventListener('click', repeat);

    this.slots.forEach((slotEl, idx) => {
      slotEl.addEventListener('click', () => {
        if (this.isTransitioning || this.gameEnded || !this.selectedGear) return;
        this.initAudio();
        const chosen = this.selectedGear;
        this.clearSelectedGear();
        const r = slotEl.getBoundingClientRect();
        this.tryMountGear(chosen, idx, r.left + r.width / 2, r.top + r.height / 2);
      });
    });

    window.addEventListener('pointermove', (e) => {
      if (!this.dragged) return;
      const moved = Math.hypot(e.clientX - this.dragged.startX, e.clientY - this.dragged.startY);
      if (moved > 8) this.didDrag = true;
      if (!this.didDrag) return;
      const oceanRect = this.oceanEl.getBoundingClientRect();
      this.dragged.x = e.clientX - oceanRect.left - this.dragged.offsetX;
      this.dragged.y = e.clientY - oceanRect.top - this.dragged.offsetY;
      this.dragged.el.style.left = `${this.dragged.x}px`;
      this.dragged.el.style.top = `${this.dragged.y}px`;
      this.highlightHoveredSlot(e.clientX, e.clientY);
    });

    const cancelInteraction = () => {
      if (this.dragged) {
        this.dragged = null;
        this.didDrag = false;
        this.slots.forEach(s => s.classList.remove('slot-active'));
        this.layoutGears();
      }
      this.isPressurizing = false;
    };

    window.addEventListener('pointerup', (e) => {
      if (this.dragged) {
        const current = this.dragged;
        const dragged = this.didDrag;
        this.dragged = null;
        this.slots.forEach(s => s.classList.remove('slot-active'));
        if (dragged) {
          this.dropGear(current, e.clientX, e.clientY);
        }
      }
      this.isPressurizing = false;
    });

    window.addEventListener('pointercancel', cancelInteraction);

    this.valveBtn.addEventListener('pointerdown', () => {
      if (this.valveBtn.disabled || this.isTransitioning || this.gameEnded) return;
      this.initAudio();
      this.isPressurizing = true;
      this.startAnimLoop();
    });
    this.valveBtn.addEventListener('click', () => {
      if (this.valveBtn.disabled || this.isTransitioning || this.gameEnded) return;
      this.initAudio();
      this.pressure = 100;
      this.pressureFill.style.width = '100%';
      this.isPressurizing = false;
      this.valveBtn.disabled = true;
      this.igniteEngine();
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
    const chordLoop = () => {
      if (!this.audioCtx) return;
      [130.81, 196.0, 246.94].forEach((f) => {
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
    chordLoop();
    setInterval(chordLoop, 5800);
  }

  playMechanicalSfx(type) {
    this.initAudio();
    const now = this.audioCtx.currentTime;
    const osc = this.audioCtx.createOscillator();
    const gain = this.audioCtx.createGain();
    osc.connect(gain);
    gain.connect(this.audioCtx.destination);

    if (type === 'clank') {
      osc.type = 'triangle';
      osc.frequency.setValueAtTime(320, now);
      osc.frequency.exponentialRampToValueAtTime(640, now + 0.14);
      gain.gain.setValueAtTime(0.18, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.18);
      osc.start(now);
      osc.stop(now + 0.18);
    } else if (type === 'success') {
      osc.type = 'triangle';
      osc.frequency.setValueAtTime(440, now);
      osc.frequency.exponentialRampToValueAtTime(880, now + 0.4);
      gain.gain.setValueAtTime(0.22, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.45);
      osc.start(now);
      osc.stop(now + 0.45);
    } else {
      osc.type = 'sawtooth';
      osc.frequency.setValueAtTime(160, now);
      osc.frequency.linearRampToValueAtTime(95, now + 0.35);
      gain.gain.setValueAtTime(0.15, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.38);
      osc.start(now);
      osc.stop(now + 0.38);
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
      u.rate = 1.04;
      u.pitch = 1.12;
      window.speechSynthesis.speak(u);
    }, 50);
  }

  clearSelectedGear() {
    if (this.selectedGear) this.selectedGear.el.classList.remove('selected-touch-item');
    this.selectedGear = null;
    this.slots.forEach(s => s.classList.remove('drop-target-ready'));
  }

  layoutGears() {
    const oceanW = this.oceanEl.clientWidth || window.innerWidth || 360;
    const unmounted = this.floatingGears.filter(g => !g.mounted);
    const count = unmounted.length;
    if (!count) {
      this.oceanEl.style.minHeight = '120px';
      return;
    }

    const gearSize = oceanW < 560 ? 96 : 114;
    const gapX = 12;
    const gapY = 14;
    const cols = Math.max(2, Math.min(count, Math.floor((oceanW - 16 + gapX) / (gearSize + gapX))));
    const totalRows = Math.ceil(count / cols);

    for (let row = 0; row < totalRows; row++) {
      const start = row * cols;
      const rowItems = unmounted.slice(start, start + cols);
      const rowW = rowItems.length * gearSize + (rowItems.length - 1) * gapX;
      const startX = Math.max(8, (oceanW - rowW) / 2);

      rowItems.forEach((g, colIdx) => {
        if (g === this.dragged) return;
        g.el.style.width = `${gearSize}px`;
        g.el.style.height = `${gearSize}px`;
        g.x = startX + colIdx * (gearSize + gapX);
        g.y = 10 + row * (gearSize + gapY);
        g.el.style.left = `${g.x}px`;
        g.el.style.top = `${g.y}px`;
      });
    }

    this.oceanEl.style.minHeight = `${Math.max(150, totalRows * (gearSize + gapY) + 18)}px`;
  }

  startAnimLoop() {
    if (this.rafActive || !this.ctx) return;
    this.rafActive = true;
    requestAnimationFrame(() => this.animate());
  }

  loadStage() {
    this.isTransitioning = false;
    this.clearSelectedGear();
    if (this.stage >= engineBlueprints.length) {
      return this.endGame(true);
    }

    const bp = engineBlueprints[this.stage];
    document.getElementById('stage-num').textContent = this.stage + 1;
    document.getElementById('blueprint-goal').textContent = bp.goal;
    this.mountedGears = [null, null, null];
    this.pressure = 0;
    this.pressureFill.style.width = '0%';
    this.valveBtn.disabled = true;

    this.slots.forEach((slotEl, i) => {
      slotEl.innerHTML = `<span class="axle-role">${bp.roles[i]}</span><div class="axle-pin"></div>`;
    });

    this.oceanEl.innerHTML = '';
    this.floatingGears = [];

    const shuffled = [...bp.gears].sort(() => Math.random() - 0.5);

    shuffled.forEach((gData) => {
      const el = document.createElement('div');
      el.className = 'gear-piece';
      el.setAttribute('role', 'button');
      el.setAttribute('tabindex', '0');
      el.innerHTML = `<span class="gear-word">${gData.word}</span><span class="gear-hint">⚙</span>`;
      this.oceanEl.appendChild(el);

      const gearObj = {
        el,
        data: gData,
        x: 0,
        y: 0,
        startX: 0,
        startY: 0,
        mounted: false,
        offsetX: 0,
        offsetY: 0
      };

      el.addEventListener('pointerdown', (e) => {
        if (gearObj.mounted || this.isTransitioning || this.gameEnded) return;
        this.initAudio();
        this.dragged = gearObj;
        this.didDrag = false;
        gearObj.startX = e.clientX;
        gearObj.startY = e.clientY;
        const rect = el.getBoundingClientRect();
        gearObj.offsetX = e.clientX - rect.left;
        gearObj.offsetY = e.clientY - rect.top;
      });
      el.addEventListener('click', () => {
        if (gearObj.mounted || this.isTransitioning || this.gameEnded) return;
        if (this.didDrag) {
          this.didDrag = false;
          return;
        }
        this.initAudio();
        if (this.selectedGear === gearObj) {
          this.clearSelectedGear();
          return;
        }
        this.clearSelectedGear();
        this.selectedGear = gearObj;
        el.classList.add('selected-touch-item');
        this.slots.forEach((s, i) => {
          if (!this.mountedGears[i]) s.classList.add('drop-target-ready');
        });
      });

      this.floatingGears.push(gearObj);
    });

    this.layoutGears();
    setTimeout(() => this.speak(bp.voice), 350);
  }

  highlightHoveredSlot(cx, cy) {
    this.slots.forEach((slot) => {
      const r = slot.getBoundingClientRect();
      const inside = cx >= r.left && cx <= r.right && cy >= r.top && cy <= r.bottom;
      slot.classList.toggle('slot-active', inside);
    });
  }

  dropGear(gearObj, cx, cy) {
    let targetSlotIdx = -1;
    this.slots.forEach((slot, idx) => {
      const r = slot.getBoundingClientRect();
      if (cx >= r.left && cx <= r.right && cy >= r.top && cy <= r.bottom) {
        targetSlotIdx = idx;
      }
    });
    if (targetSlotIdx === -1) {
      this.layoutGears();
      return;
    }
    this.tryMountGear(gearObj, targetSlotIdx, cx, cy);
  }

  tryMountGear(g, targetSlotIdx, cx, cy) {
    if (!g || g.mounted || this.isTransitioning || this.gameEnded) return;
    if (g.data.slot === targetSlotIdx && !this.mountedGears[targetSlotIdx]) {
      this.playMechanicalSfx('clank');
      g.mounted = true;
      g.el.classList.add('mounted');
      g.el.style.left = '';
      g.el.style.top = '';
      g.el.style.width = '';
      g.el.style.height = '';
      this.slots[targetSlotIdx].appendChild(g.el);
      this.mountedGears[targetSlotIdx] = g;
      this.spawnSteam(cx, cy, '#38bdf8');
      this.layoutGears();
      if (this.mountedGears.every(item => item !== null)) {
        this.valveBtn.disabled = false;
        this.speak('Engrenagens encaixadas! Agora toque ou segure o botão para ligar o motor!');
      }
    } else {
      this.playMechanicalSfx('jam');
      g.el.classList.add('jammed');
      this.lives = Math.max(0, this.lives - 1);
      window.LudikoGame?.wrong();
      if (this.hearts[this.lives]) this.hearts[this.lives].classList.add('lost');
      this.spawnSteam(cx, cy, '#f43f5e');
      this.speak(`Trancou! “${g.data.word}” é ${g.data.type} e não encaixa nesse eixo.`);
      setTimeout(() => g.el.classList.remove('jammed'), 500);
      this.layoutGears();
      if (this.lives <= 0) {
        this.isTransitioning = true;
        setTimeout(() => this.endGame(false), 1200);
      }
    }
  }

  spawnSteam(x, y, color) {
    if (!this.ctx) return;
    for (let i = 0; i < 16; i++) {
      this.particles.push({
        x,
        y,
        vx: (Math.random() - 0.5) * 6,
        vy: -Math.random() * 4.5 - 1,
        r: Math.random() * 5.5 + 3,
        life: 1,
        color
      });
    }
    this.startAnimLoop();
  }

  animate() {
    if (!this.ctx || !this.canvas) {
      this.rafActive = false;
      return;
    }
    this.ctx.clearRect(0, 0, this.canvas.width, this.canvas.height);

    if (this.isPressurizing && !this.valveBtn.disabled) {
      this.pressure = Math.min(100, this.pressure + 2.4);
      this.pressureFill.style.width = `${this.pressure}%`;
      const wheel = document.querySelector('.valve-wheel');
      if (wheel) wheel.style.transform = `rotate(${this.pressure * 7}deg)`;

      const vRect = this.valveBtn.getBoundingClientRect();
      this.particles.push({
        x: vRect.left + vRect.width / 2,
        y: vRect.top,
        vx: (Math.random() - 0.5) * 4,
        vy: -Math.random() * 3 - 1,
        r: 4.5,
        life: 0.85,
        color: '#f59e0b'
      });

      if (this.pressure >= 100) {
        this.isPressurizing = false;
        this.valveBtn.disabled = true;
        this.igniteEngine();
      }
    }

    for (let i = this.particles.length - 1; i >= 0; i--) {
      const p = this.particles[i];
      p.x += p.vx;
      p.y += p.vy;
      p.life -= 0.035;
      if (p.life <= 0) {
        this.particles.splice(i, 1);
        continue;
      }
      this.ctx.globalAlpha = p.life;
      this.ctx.fillStyle = p.color;
      this.ctx.beginPath();
      this.ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
      this.ctx.fill();
      this.ctx.globalAlpha = 1;
    }

    if (this.isPressurizing || this.particles.length > 0) {
      requestAnimationFrame(() => this.animate());
    } else {
      this.ctx.clearRect(0, 0, this.canvas.width, this.canvas.height);
      this.rafActive = false;
    }
  }

  igniteEngine() {
    if (this.isTransitioning || this.gameEnded) return;
    this.isTransitioning = true;
    this.playMechanicalSfx('success');
    this.mountedGears.forEach((g, idx) => {
      if (g) g.el.classList.add(idx % 2 === 0 ? 'spinning-cw' : 'spinning-ccw');
    });

    const bp = engineBlueprints[this.stage];
    this.score += 250;
    window.LudikoGame?.correct();
    document.getElementById('score-val').textContent = this.score;
    this.speak(bp.successSpeech);

    setTimeout(() => {
      this.stage++;
      this.loadStage();
    }, 3200);
  }

  endGame(won) {
    if (this.gameEnded) return;
    this.gameEnded = true;
    this.isTransitioning = true;
    window.LudikoGame?.finish(Boolean(won), Math.max(0, this.lives));
    document.getElementById('end-overlay').classList.remove('hidden');
    document.getElementById('modal-title').textContent = won
      ? 'Mestre de Máquinas do Oceano!'
      : 'Caldeira Despressurizada!';
    const msg = won
      ? `Incrível! Você montou todas as engrenagens sintáticas com o Clip e atingiu ${this.score} PSI!`
      : `As engrenagens travaram desta vez (${this.score} PSI). Vamos calibrar o motor de novo?`;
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
  window.__ludikoGame = new SyntaxEngineGame();
}
if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', bootstrapLudikoGame);
} else {
  bootstrapLudikoGame();
}
