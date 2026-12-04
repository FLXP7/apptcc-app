const domeProjects = [
  {
    title: 'DOMO 1: Estufa de Algas → Área de 6 quadradinhos e Perímetro de 10 unidades!',
    targetArea: 6,
    targetPerimeter: 10,
    voice: 'Precisamos de uma estufa retangular! Pinte 6 quadradinhos juntos na malha de modo que o contorno externo tenha perímetro 10, e depois clique em Energizar Domo!',
    winSpeech: 'Perfeito! Um retângulo 2 por 3 tem área 6 e perímetro 10! Estufa energizada!'
  },
  {
    title: 'DOMO 2: Câmara Quadrada → Área de 9 quadradinhos e Perímetro de 12 unidades!',
    targetArea: 9,
    targetPerimeter: 12,
    voice: 'Agora vamos construir uma câmara bem simétrica! Desenhe uma figura conectada com área de 9 quadradinhos e perímetro de 12 unidades!',
    winSpeech: 'Brilhante! Um quadrado 3 por 3 tem 9 quadradinhos de área e 12 lados no contorno!'
  },
  {
    title: 'DOMO 3: Corredor Estreito → Área de 5 quadradinhos e Perímetro de 12 unidades!',
    targetArea: 5,
    targetPerimeter: 12,
    voice: 'Olha que curioso: podemos ter o mesmo perímetro 12 com uma área menor! Desenhe uma figura conectada com apenas 5 quadradinhos e perímetro 12!',
    winSpeech: 'Uau! Você descobriu que figuras mais alongadas gastam mais cerca de perímetro para menos área!'
  },
  {
    title: 'DOMO 4: Grande Observatório → Área de 12 quadradinhos e Perímetro de 14 unidades!',
    targetArea: 12,
    targetPerimeter: 14,
    voice: 'Último desafio de arquitetura! Construa o Grande Observatório com área de 12 quadradinhos usando o menor perímetro possível: 14 unidades!',
    winSpeech: 'Sensacional! Um retângulo 3 por 4 maximiza o espaço interno com perímetro 14! Você e o Clip construíram toda a base submarina!'
  }
];

class LivingGridArchitectGame {
  constructor() {
    this.cols = 8;
    this.rows = 5;
    this.stage = 0;
    this.score = 0;
    this.lives = 3;
    this.isTransitioning = false;
    this.gameEnded = false;
    this.gridState = [];
    this.isDrawing = false;
    this.drawMode = true;
    this.audioCtx = null;
    this.bgmStarted = false;
    this.googleVoice = null;

    this.matrixEl = document.getElementById('grid-matrix');
    this.areaNowEl = document.getElementById('area-now');
    this.perimNowEl = document.getElementById('perim-now');
    this.clipText = document.getElementById('clip-voice-text');
    this.hearts = document.querySelectorAll('.heart-icon');

    this.initVoice();
    this.buildGrid();
    this.bindEvents();
    this.loadStage();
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

  buildGrid() {
    this.matrixEl.innerHTML = '';
    this.gridState = Array.from({ length: this.rows }, () => Array(this.cols).fill(false));

    for (let r = 0; r < this.rows; r++) {
      for (let c = 0; c < this.cols; c++) {
        const cell = document.createElement('div');
        cell.className = 'grid-tile';
        cell.dataset.r = r;
        cell.dataset.c = c;

        cell.addEventListener('pointerdown', (e) => {
          e.preventDefault();
          this.initAudio();
          this.isDrawing = true;
          this.drawMode = !this.gridState[r][c];
          this.toggleCell(r, c, this.drawMode);
        });

        cell.addEventListener('pointerenter', () => {
          if (this.isDrawing) {
            this.toggleCell(r, c, this.drawMode);
          }
        });

        this.matrixEl.appendChild(cell);
      }
    }

    this.matrixEl.addEventListener('pointermove', (e) => {
      if (!this.isDrawing || this.isTransitioning || this.gameEnded) return;
      if (typeof document.elementFromPoint !== 'function') return;
      const target = document.elementFromPoint(e.clientX, e.clientY);
      if (target && target.classList && target.classList.contains('grid-tile')) {
        this.toggleCell(Number(target.dataset.r), Number(target.dataset.c), this.drawMode);
      }
    });
    window.addEventListener('pointerup', () => { this.isDrawing = false; });
    window.addEventListener('pointercancel', () => { this.isDrawing = false; });
  }

  bindEvents() {
    document.getElementById('btn-home').addEventListener('click', leaveGame);
    const btnPopupRestart = document.getElementById('btn-popup-restart') || document.getElementById('btn-replay');
    if (btnPopupRestart) btnPopupRestart.addEventListener('click', () => location.reload());
    const btnPopupHome = document.getElementById('btn-popup-home');
    if (btnPopupHome) btnPopupHome.addEventListener('click', leaveGame);

    const repeat = () => {
      this.initAudio();
      const p = domeProjects[this.stage];
      if (p) this.speak(p.voice);
    };
    document.getElementById('btn-sound').addEventListener('click', repeat);
    document.getElementById('clip-body').addEventListener('click', repeat);

    document.getElementById('btn-reset-grid').addEventListener('click', () => {
      this.initAudio();
      this.clearGrid();
      this.speak('Malha limpa! Pode desenhar o novo polígono.');
    });

    document.getElementById('btn-energize-dome').addEventListener('click', () => {
      this.initAudio();
      this.checkBlueprint();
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
        gain.gain.linearRampToValueAtTime(0.018, this.audioCtx.currentTime + 2);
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

    if (type === 'tile') {
      osc.type = 'sine';
      osc.frequency.setValueAtTime(520, now);
      gain.gain.setValueAtTime(0.08, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.08);
      osc.start(now);
      osc.stop(now + 0.08);
    } else if (type === 'win') {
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
    window.speechSynthesis.resume?.();
    setTimeout(() => {
      const u = new SpeechSynthesisUtterance(text);
      u.lang = 'pt-BR';
      if (this.googleVoice) u.voice = this.googleVoice;
      u.rate = 1.03;
      u.pitch = 1.15;
      window.speechSynthesis.speak(u);
    }, 50);
  }

  toggleCell(r, c, state) {
    if (this.isTransitioning || this.gameEnded || this.gridState[r][c] === state) return;
    this.gridState[r][c] = state;
    const tile = this.matrixEl.children[r * this.cols + c];
    tile.classList.toggle('active-tile', state);
    this.playSfx('tile');
    this.recalculateGeometry();
  }

  clearGrid() {
    for (let r = 0; r < this.rows; r++) {
      for (let c = 0; c < this.cols; c++) {
        this.gridState[r][c] = false;
        const tile = this.matrixEl.children[r * this.cols + c];
        tile.classList.remove('active-tile', 'dome-powered');
      }
    }
    this.recalculateGeometry();
  }

  recalculateGeometry() {
    let area = 0;
    let perimeter = 0;

    for (let r = 0; r < this.rows; r++) {
      for (let c = 0; c < this.cols; c++) {
        if (!this.gridState[r][c]) continue;
        area++;
        if (r === 0 || !this.gridState[r - 1][c]) perimeter++;
        if (r === this.rows - 1 || !this.gridState[r + 1][c]) perimeter++;
        if (c === 0 || !this.gridState[r][c - 1]) perimeter++;
        if (c === this.cols - 1 || !this.gridState[r][c + 1]) perimeter++;
      }
    }

    this.areaNowEl.textContent = area;
    this.perimNowEl.textContent = perimeter;

    const proj = domeProjects[this.stage];
    if (proj) {
      this.areaNowEl.parentElement.classList.toggle('match-ok', area === proj.targetArea);
      this.perimNowEl.parentElement.classList.toggle('match-ok', perimeter === proj.targetPerimeter);
    }

    return { area, perimeter };
  }

  isSingleConnectedShape(expectedArea) {
    if (expectedArea === 0) return false;
    let start = null;
    for (let r = 0; r < this.rows; r++) {
      for (let c = 0; c < this.cols; c++) {
        if (this.gridState[r][c]) {
          start = [r, c];
          break;
        }
      }
      if (start) break;
    }

    const visited = Array.from({ length: this.rows }, () => Array(this.cols).fill(false));
    const queue = [start];
    visited[start[0]][start[1]] = true;
    let count = 0;

    while (queue.length > 0) {
      const [r, c] = queue.shift();
      count++;
      const dirs = [[-1, 0], [1, 0], [0, -1], [0, 1]];
      for (const [dr, dc] of dirs) {
        const nr = r + dr;
        const nc = c + dc;
        if (nr >= 0 && nr < this.rows && nc >= 0 && nc < this.cols && this.gridState[nr][nc] && !visited[nr][nc]) {
          visited[nr][nc] = true;
          queue.push([nr, nc]);
        }
      }
    }
    return count === expectedArea;
  }

  loadStage() {
    this.isTransitioning = false;
    if (this.stage >= domeProjects.length) {
      return this.endGame(true);
    }
    const proj = domeProjects[this.stage];
    document.getElementById('stage-num').textContent = this.stage + 1;
    document.getElementById('geo-mission').textContent = proj.title;
    document.getElementById('area-goal').textContent = proj.targetArea;
    document.getElementById('perim-goal').textContent = proj.targetPerimeter;

    this.clearGrid();
    setTimeout(() => this.speak(proj.voice), 350);
  }

  checkBlueprint() {
    if (this.isTransitioning || this.gameEnded) return;
    const proj = domeProjects[this.stage];
    if (!proj) return;
    const { area, perimeter } = this.recalculateGeometry();
    const connected = this.isSingleConnectedShape(area);

    if (area === proj.targetArea && perimeter === proj.targetPerimeter && connected) {
      this.isTransitioning = true;
      this.playSfx('win');
      document.querySelectorAll('.active-tile').forEach(t => t.classList.add('dome-powered'));
      this.score += 250;
      window.LudikoGame?.correct();
      document.getElementById('score-val').textContent = this.score;
      this.speak(proj.winSpeech);

      setTimeout(() => {
        this.stage++;
        this.loadStage();
      }, 2900);
    } else {
      this.playSfx('err');
      this.lives = Math.max(0, this.lives - 1);
      window.LudikoGame?.wrong();
      if (this.hearts[this.lives]) this.hearts[this.lives].classList.add('lost');

      let msg = 'Quase! Ajuste a forma na malha e confira a área e o perímetro lá em cima!';
      if (!connected && area > 0) {
        msg = 'Os quadradinhos precisam estar todos grudados formando um único domo!';
      } else if (area !== proj.targetArea) {
        msg = `Você pintou ${area} quadradinhos, mas o projeto pede ${proj.targetArea} de área!`;
      } else if (perimeter !== proj.targetPerimeter) {
        msg = `A área está certa, mas o contorno deu perímetro ${perimeter}! Tente rearranjar os quadrados para dar ${proj.targetPerimeter}.`;
      }
      this.speak(msg);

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
    document.getElementById('modal-title').textContent = won
      ? 'Arquiteto Mestre do Oceano!'
      : 'Energia do Domo Esgotada!';
    const msg = won
      ? `Incrível! Você projetou todos os domos geométricos com o Clip e conquistou ${this.score} cristais!`
      : `A malha desestabilizou desta vez (${this.score} cristais). Vamos projetar novamente?`;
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
  window.__ludikoGame = new LivingGridArchitectGame();
}
if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', bootstrapLudikoGame);
} else {
  bootstrapLudikoGame();
}
