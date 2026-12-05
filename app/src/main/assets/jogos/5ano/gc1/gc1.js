const bioMissions = [
  {
    title: 'ALERTA 1: Oxigenação Celular — Direcione o Oxigênio para os Pulmões!',
    voice: 'O corpo precisa de oxigênio! Arraste ou toque na molécula de O₂ e depois nos pulmões para favorecer a troca gasosa.',
    molecules: [
      { name: 'Oxigênio (O₂)', organ: 'pulmoes', isToxin: false },
      { name: 'Glicose', organ: 'intestino', isToxin: false },
      { name: 'Ureia', organ: 'rins', isToxin: true }
    ],
    winReply: 'Excelente! Os pulmões participaram da troca gasosa e equilibraram a oxigenação!'
  },
  {
    title: 'ALERTA 2: Nutrição e Absorção — Envie a Glicose para o Intestino Delgado!',
    voice: 'Hora de nutrir as células! Leve a glicose até o intestino delgado para absorção.',
    molecules: [
      { name: 'Glicose', organ: 'intestino', isToxin: false },
      { name: 'Dióxido de Carbono', organ: 'pulmoes', isToxin: true },
      { name: 'Glóbulos Vermelhos', organ: 'coracao', isToxin: false }
    ],
    winReply: 'Perfeito! O intestino delgado absorveu a glicose para gerar energia!'
  },
  {
    title: 'ALERTA 3: Filtragem de Toxinas — Arraste a Ureia para os Rins!',
    voice: 'Atenção aos resíduos no sangue! Encaminhe a ureia para filtragem nos rins.',
    molecules: [
      { name: 'Ureia', organ: 'rins', isToxin: true },
      { name: 'Plasma Sanguíneo', organ: 'coracao', isToxin: false },
      { name: 'Oxigênio (O₂)', organ: 'pulmoes', isToxin: false }
    ],
    winReply: 'Muito bem! Os rins filtraram a ureia e ajudaram a limpar o sangue!'
  },
  {
    title: 'ALERTA 4: Propulsão Sanguínea — Conecte o Plasma ao Coração!',
    voice: 'Último ciclo vital! Guie o plasma sanguíneo até o coração para manter a circulação ativa.',
    molecules: [
      { name: 'Plasma Sanguíneo', organ: 'coracao', isToxin: false },
      { name: 'Aminoácidos', organ: 'intestino', isToxin: false },
      { name: 'Ácido Úrico', organ: 'rins', isToxin: true }
    ],
    winReply: 'Sensacional! Todos os 4 sistemas entraram em sincronia e equilíbrio!'
  }
];

class BioControlGame {
  constructor() {
    this.stage = 0;
    this.score = 0;
    this.lives = 3;
    this.isTransitioning = false;
    this.gameEnded = false;
    this.molecules = [];
    this.dragged = null;
    this.didDrag = false;
    this.selectedMol = null;
    this.audioCtx = null;
    this.bgmStarted = false;
    this.googleVoice = null;

    this.arenaEl = document.getElementById('bloodstream-arena');
    this.clipText = document.getElementById('clip-voice-text');
    this.hearts = document.querySelectorAll('.heart-icon');
    this.stations = document.querySelectorAll('.organ-station');

    this.initVoice();
    this.bindEvents();
    this.loadStage();
    window.addEventListener('resize', () => this.positionMolecules());
    window.addEventListener('orientationchange', () => setTimeout(() => this.positionMolecules(), 200));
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

  bindEvents() {
    document.getElementById('btn-home').addEventListener('click', leaveGame);

    const btnPopupRestart = document.getElementById('btn-popup-restart') || document.getElementById('btn-replay');
    if (btnPopupRestart) btnPopupRestart.addEventListener('click', () => location.reload());

    const btnPopupHome = document.getElementById('btn-popup-home');
    if (btnPopupHome) btnPopupHome.addEventListener('click', leaveGame);

    const repeat = () => {
      this.initAudio();
      const m = bioMissions[this.stage];
      if (m) this.speak(m.voice);
    };

    document.getElementById('btn-sound').addEventListener('click', repeat);
    document.getElementById('clip-body').addEventListener('click', repeat);

    this.stations.forEach((st) => {
      st.addEventListener('click', () => {
        if (this.isTransitioning || this.gameEnded || !this.selectedMol) return;
        this.initAudio();
        const chosen = this.selectedMol;
        this.clearSelectedMol();
        this.checkDrop(chosen, st.dataset.organ);
      });
    });

    window.addEventListener('pointermove', (e) => {
      if (!this.dragged) return;
      const moved = Math.hypot(e.clientX - this.dragged.startX, e.clientY - this.dragged.startY);
      if (moved > 8) this.didDrag = true;
      if (!this.didDrag) return;
      const rArena = this.arenaEl.getBoundingClientRect();
      this.dragged.x = e.clientX - rArena.left - this.dragged.offX;
      this.dragged.y = e.clientY - rArena.top - this.dragged.offY;
      this.dragged.el.style.left = `${this.dragged.x}px`;
      this.dragged.el.style.top = `${this.dragged.y}px`;

      this.stations.forEach((st) => {
        const r = st.getBoundingClientRect();
        const over = e.clientX >= r.left && e.clientX <= r.right && e.clientY >= r.top && e.clientY <= r.bottom;
        st.classList.toggle('organ-hover', over);
      });
    });

    window.addEventListener('pointerup', (e) => {
      if (!this.dragged) return;
      const current = this.dragged;
      const dragged = this.didDrag;
      this.dragged = null;
      let droppedOrgan = null;
      this.stations.forEach((st) => {
        const r = st.getBoundingClientRect();
        if (e.clientX >= r.left && e.clientX <= r.right && e.clientY >= r.top && e.clientY <= r.bottom) {
          droppedOrgan = st.dataset.organ;
        }
        st.classList.remove('organ-hover');
      });
      if (dragged) {
        if (droppedOrgan) {
          this.checkDrop(current, droppedOrgan);
          this.clearSelectedMol();
        }
        this.positionMolecules();
      }
    });

    window.addEventListener('pointercancel', () => {
      if (!this.dragged) return;
      this.stations.forEach(st => st.classList.remove('organ-hover'));
      this.dragged = null;
      this.didDrag = false;
      this.positionMolecules();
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
      this.startHeartbeatPad();
    }
  }

  startHeartbeatPad() {
    const pad = () => {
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

    if (kind === 'win') {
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

  clearSelectedMol() {
    if (this.selectedMol) this.selectedMol.el.classList.remove('selected-touch-item');
    this.selectedMol = null;
    this.stations.forEach(st => st.classList.remove('drop-target-ready'));
  }

  positionMolecules() {
    const arenaW = this.arenaEl.clientWidth || window.innerWidth || 360;
    const count = this.molecules.length;
    if (!count) return;
    const padX = 10;
    const gapX = 12;
    const gapY = 14;
    const rows = [];
    let currentRow = [];
    let currentW = 0;

    this.molecules.forEach((mol) => {
      const mw = Math.min(arenaW - padX * 2, Math.max(122, mol.el.offsetWidth || 136));
      const mh = Math.max(50, mol.el.offsetHeight || 54);
      if (currentRow.length > 0 && currentW + gapX + mw > arenaW - padX * 2) {
        rows.push(currentRow);
        currentRow = [{ mol, mw, mh }];
        currentW = mw;
      } else {
        currentRow.push({ mol, mw, mh });
        currentW += (currentRow.length > 1 ? gapX : 0) + mw;
      }
    });
    if (currentRow.length) rows.push(currentRow);

    let y = 12;
    rows.forEach((row) => {
      const totalW = row.reduce((sum, item) => sum + item.mw, 0) + gapX * (row.length - 1);
      let x = Math.max(padX, (arenaW - totalW) / 2);
      let rowH = 0;
      row.forEach(({ mol, mw, mh }) => {
        if (mol !== this.dragged) {
          mol.x = x;
          mol.y = y;
          mol.el.style.left = `${x}px`;
          mol.el.style.top = `${y}px`;
        }
        x += mw + gapX;
        rowH = Math.max(rowH, mh);
      });
      y += rowH + gapY;
    });

    this.arenaEl.style.minHeight = `${Math.max(136, y + 10)}px`;
  }

  loadStage() {
    this.isTransitioning = false;
    this.clearSelectedMol();
    if (this.stage >= bioMissions.length) return this.endGame(true);

    const m = bioMissions[this.stage];
    document.getElementById('stage-num').textContent = this.stage + 1;
    document.getElementById('bio-mission').textContent = m.title;
    this.stations.forEach(st => st.classList.remove('organ-stabilized'));

    this.arenaEl.innerHTML = '';
    this.molecules = [];

    m.molecules.forEach((mData) => {
      const el = document.createElement('div');
      el.className = `bio-molecule ${mData.isToxin ? 'toxin-type' : ''}`;
      el.setAttribute('role', 'button');
      el.setAttribute('tabindex', '0');
      el.textContent = mData.name;
      this.arenaEl.appendChild(el);

      const molObj = { el, data: mData, x: 0, y: 0, startX: 0, startY: 0, offX: 0, offY: 0 };

      el.addEventListener('pointerdown', (e) => {
        if (this.isTransitioning || this.gameEnded) return;
        this.initAudio();
        this.dragged = molObj;
        this.didDrag = false;
        molObj.startX = e.clientX;
        molObj.startY = e.clientY;
        const r = el.getBoundingClientRect();
        molObj.offX = e.clientX - r.left;
        molObj.offY = e.clientY - r.top;
      });
      el.addEventListener('click', () => {
        if (this.isTransitioning || this.gameEnded) return;
        if (this.didDrag) {
          this.didDrag = false;
          return;
        }
        this.initAudio();
        if (this.selectedMol === molObj) {
          this.clearSelectedMol();
          return;
        }
        this.clearSelectedMol();
        this.selectedMol = molObj;
        el.classList.add('selected-touch-item');
        this.stations.forEach(st => st.classList.add('drop-target-ready'));
      });

      this.molecules.push(molObj);
    });

    this.positionMolecules();
    setTimeout(() => this.speak(m.voice), 350);
  }

  checkDrop(mol, organKey) {
    if (this.isTransitioning || this.gameEnded) return;
    const m = bioMissions[this.stage];
    if (!m) return;
    const targetMol = m.molecules[0];
    if (mol.data.name === targetMol.name && organKey === targetMol.organ) {
      this.isTransitioning = true;
      this.playSfx('win');
      this.score += 250;
      window.LudikoGame?.correct();
      document.getElementById('score-val').textContent = this.score;

      const targetStation = document.querySelector(`.organ-station[data-organ="${organKey}"]`);
      if (targetStation) {
        targetStation.classList.add('organ-stabilized');
        const fill = targetStation.querySelector('.vital-fill');
        if (fill) fill.style.width = '100%';
      }

      this.speak(m.winReply);
      setTimeout(() => {
        this.stage++;
        this.loadStage();
      }, 2800);
    } else if (mol.data.organ === organKey) {
      this.playSfx('win');
      this.speak(`Boa observação sobre ${mol.data.name}! Mas agora o alerta pede para levar ${targetMol.name} ao órgão certo.`);
    } else {
      this.playSfx('err');
      this.lives = Math.max(0, this.lives - 1);
      window.LudikoGame?.wrong();
      if (this.hearts[this.lives]) this.hearts[this.lives].classList.add('lost');
      this.speak(`Ops! “${mol.data.name}” não é processado por esse órgão. Tente outro sistema!`);
      if (this.lives <= 0) {
        this.isTransitioning = true;
        setTimeout(() => this.endGame(false), 1200);
      }
    }
  }

  endGame(won) {
    if (this.gameEnded) return;
    this.gameEnded = true;
    this.isTransitioning = true;
    window.LudikoGame?.finish(Boolean(won), Math.max(0, this.lives));
    document.getElementById('end-overlay').classList.remove('hidden');
    document.getElementById('modal-title').textContent = won ? 'Mestre da Bioquímica!' : 'Homeostase Interrompida!';
    const msg = won
      ? `Incrível! Você equilibrou todos os sistemas do corpo com o Clip e atingiu ${this.score} pontos!`
      : `Os sistemas perderam o equilíbrio desta vez (${this.score} pontos). Vamos tentar novamente?`;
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
  window.__ludikoGame = new BioControlGame();
}
if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', bootstrapLudikoGame);
} else {
  bootstrapLudikoGame();
}
