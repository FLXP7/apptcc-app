const radarSectors = [
  {
    mission: 'SETOR 1: Gráfico de Linha — Onde a correnteza atingiu o pico máximo de 50 nós?',
    xLabels: ['8h', '10h', '12h', '14h', '16h', '18h'],
    seriesA: [15, 25, 40, 50, 30, 20],
    seriesB: null,
    targetX: 3,
    targetY: 50,
    unit: 'nós',
    voice: 'Olhe o gráfico de linha! A linha amarela mostra a velocidade da correnteza ao longo do dia. Posicione a mira no horário em que ela atingiu o pico de 50 nós e dispare o sonar!',
    winReply: 'Alvo localizado! Às 14 horas a correnteza atingiu exatamente 50 nós!'
  },
  {
    mission: 'SETOR 2: Colunas Duplas — Em qual dia os Golfinhos (Azul) superaram as Tartarugas (Dourado) em 15 unidades?',
    xLabels: ['Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb'],
    seriesA: [20, 35, 30, 45, 25, 40],
    seriesB: [25, 20, 35, 40, 25, 30],
    targetX: 1,
    targetY: 35,
    unit: 'avistamentos',
    voice: 'Agora temos colunas duplas! Compare a barra azul dos golfinhos com a dourada das tartarugas. Mire no topo da barra azul no dia em que há 15 golfinhos a mais que tartarugas!',
    winReply: 'Leitura impecável! Na terça-feira foram 35 golfinhos contra 20 tartarugas — uma diferença de 15!'
  },
  {
    mission: 'SETOR 3: Ponto de Interseção — Onde a Temperatura (Linha Azul) e a Salinidade (Linha Dourada) se cruzam?',
    xLabels: ['100m', '200m', '300m', '400m', '500m', '600m'],
    seriesA: [50, 40, 30, 20, 15, 10],
    seriesB: [10, 20, 30, 40, 45, 55],
    targetX: 2,
    targetY: 30,
    unit: 'unidades',
    voice: 'As duas linhas estão se cruzando no fundo do mar! Posicione a mira exatamente no ponto de interseção onde ambas marcam o mesmo valor!',
    winReply: 'Na mosca! A 300 metros de profundidade as duas variáveis se cruzam no valor 30!'
  },
  {
    mission: 'SETOR 4: Previsão de Tendência — Mantendo o ritmo de +10 por hora, onde estará a sonda às 20h?',
    xLabels: ['10h', '12h', '14h', '16h', '18h', '20h'],
    seriesA: [10, 20, 30, 40, 50, null],
    seriesB: null,
    targetX: 5,
    targetY: 60,
    unit: 'metros',
    voice: 'Último setor! A linha sobe 10 metros a cada intervalo de duas horas e parou em 50 às 18 horas. Calcule a tendência e mire onde ela chegará às 20 horas!',
    winReply: 'Sensacional! Seguindo a regularidade de mais 10, às 20 horas a sonda atinge 60 metros! Você e o Clip decifraram todos os gráficos!'
  }
];

class DataHunterRadarGame {
  constructor() {
    this.stage = 0;
    this.score = 0;
    this.lives = 3;
    this.isTransitioning = false;
    this.gameEnded = false;
    this.pulseRadius = 0;
    this.rafActive = false;
    this.audioCtx = null;
    this.bgmStarted = false;
    this.googleVoice = null;
    this.canvas = document.getElementById('chart-radar-canvas');
    this.ctx = this.canvas ? this.canvas.getContext('2d') : null;
    this.sliderX = document.getElementById('axis-x');
    this.sliderY = document.getElementById('axis-y');
    this.valXEl = document.getElementById('val-x');
    this.valYEl = document.getElementById('val-y');
    this.clipText = document.getElementById('clip-voice-text');
    this.hearts = document.querySelectorAll('.heart-icon');
    this.initVoice();
    this.resize();
    window.addEventListener('resize', () => this.resize());
    window.addEventListener('load', () => this.resize());
    window.addEventListener('orientationchange', () => setTimeout(() => this.resize(), 200));
    if (typeof ResizeObserver === 'function' && this.canvas?.parentElement) {
      new ResizeObserver(() => this.resize()).observe(this.canvas.parentElement);
    }
    requestAnimationFrame(() => this.resize());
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

  resize() {
    if (!this.canvas || !this.canvas.parentElement) return;
    const rect = this.canvas.parentElement.getBoundingClientRect();
    this.canvas.width = Math.max(300, Math.floor(rect.width || 320));
    this.canvas.height = Math.max(190, Math.floor(rect.height || 220));
    this.drawChart();
  }

  bindEvents() {
    document.getElementById('btn-home').addEventListener('click', leaveGame);
    const btnPopupRestart = document.getElementById('btn-popup-restart');
    if (btnPopupRestart) btnPopupRestart.addEventListener('click', () => location.reload());
    const btnPopupHome = document.getElementById('btn-popup-home');
    if (btnPopupHome) btnPopupHome.addEventListener('click', leaveGame);

    const repeat = () => {
      this.initAudio();
      const s = radarSectors[this.stage];
      if (s) this.speak(s.voice);
    };
    document.getElementById('btn-sound').addEventListener('click', repeat);
    document.getElementById('clip-body').addEventListener('click', repeat);

    const updateReadout = () => {
      const s = radarSectors[this.stage];
      if (!s) return;
      this.valXEl.textContent = s.xLabels[Number(this.sliderX.value)];
      this.valYEl.textContent = `${this.sliderY.value} ${s.unit}`;
      this.drawChart();
    };

    this.sliderX.addEventListener('input', () => { this.initAudio(); updateReadout(); });
    this.sliderY.addEventListener('input', () => { this.initAudio(); updateReadout(); });
    this.sliderX.addEventListener('change', () => { this.initAudio(); updateReadout(); });
    this.sliderY.addEventListener('change', () => { this.initAudio(); updateReadout(); });

    if (this.canvas) {
      this.canvas.addEventListener('pointerdown', (e) => {
        this.initAudio();
        const s = radarSectors[this.stage];
        if (!s) return;
        const rect = this.canvas.getBoundingClientRect();
        const padL = 44, padR = 24, padT = 22, padB = 34;
        const plotW = Math.max(1, this.canvas.width - padL - padR);
        const plotH = Math.max(1, this.canvas.height - padT - padB);

        const scaleX = this.canvas.width / (rect.width || 1);
        const scaleY = this.canvas.height / (rect.height || 1);
        const clickX = (e.clientX - rect.left) * scaleX;
        const clickY = (e.clientY - rect.top) * scaleY;

        const normX = Math.max(0, Math.min(1, (clickX - padL) / plotW));
        const idxX = Math.round(normX * 5);

        const normY = Math.max(0, Math.min(1, 1 - (clickY - padT) / plotH));
        const valY = Math.round((normY * 60) / 5) * 5;

        this.sliderX.value = idxX;
        this.sliderY.value = valY;
        updateReadout();
      });
    }

    document.getElementById('btn-ping-sonar').addEventListener('click', () => {
      this.initAudio();
      this.fireSonar();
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

    if (type === 'ping') {
      osc.type = 'sine';
      osc.frequency.setValueAtTime(880, now);
      osc.frequency.exponentialRampToValueAtTime(1320, now + 0.28);
      gain.gain.setValueAtTime(0.18, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.35);
      osc.start(now);
      osc.stop(now + 0.35);
    } else {
      osc.type = 'sawtooth';
      osc.frequency.setValueAtTime(175, now);
      osc.frequency.linearRampToValueAtTime(100, now + 0.3);
      gain.gain.setValueAtTime(0.14, now);
      gain.gain.exponentialRampToValueAtTime(0.001, now + 0.34);
      osc.start(now);
      osc.stop(now + 0.34);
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

  loadStage() {
    this.isTransitioning = false;
    if (this.stage >= radarSectors.length) {
      return this.endGame(true);
    }
    const s = radarSectors[this.stage];
    document.getElementById('stage-num').textContent = this.stage + 1;
    document.getElementById('radar-mission').textContent = s.mission;

    this.sliderX.value = 0;
    this.sliderY.value = 10;
    this.valXEl.textContent = s.xLabels[0];
    this.valYEl.textContent = `10 ${s.unit}`;
    this.pulseRadius = 0;
    this.drawChart();
    setTimeout(() => this.speak(s.voice), 350);
  }

  fireSonar() {
    if (this.isTransitioning || this.gameEnded) return;
    const s = radarSectors[this.stage];
    if (!s) return;
    this.pulseRadius = 1;
    this.startPulseAnimation();

    const chosenX = Number(this.sliderX.value);
    const chosenY = Number(this.sliderY.value);

    if (chosenX === s.targetX && chosenY === s.targetY) {
      this.isTransitioning = true;
      this.playSfx('ping');
      this.score += 250;
      window.LudikoGame?.correct();
      document.getElementById('score-val').textContent = this.score;
      this.speak(s.winReply);

      setTimeout(() => {
        this.stage++;
        this.loadStage();
      }, 2800);
    } else {
      this.playSfx('err');
      this.lives = Math.max(0, this.lives - 1);
      window.LudikoGame?.wrong();
      if (this.hearts[this.lives]) this.hearts[this.lives].classList.add('lost');
      this.speak(`O sonar bateu em (${s.xLabels[chosenX]}, ${chosenY} ${s.unit}), mas o alvo não está aí! Leia os eixos com atenção.`);

      if (this.lives <= 0) {
        this.isTransitioning = true;
        setTimeout(() => this.endGame(false), 1200);
      }
    }
  }

  startPulseAnimation() {
    if (!this.ctx || this.rafActive) return;
    this.rafActive = true;
    const step = () => {
      this.drawChart();
      if (this.pulseRadius > 0) {
        requestAnimationFrame(step);
      } else {
        this.rafActive = false;
      }
    };
    requestAnimationFrame(step);
  }

  drawChart() {
    if (!this.ctx || !this.canvas) return;
    const s = radarSectors[this.stage];
    const w = this.canvas.width;
    const h = this.canvas.height;
    this.ctx.clearRect(0, 0, w, h);

    if (!s) return;
    const padL = 44, padR = 24, padT = 22, padB = 34;
    const plotW = Math.max(1, w - padL - padR);
    const plotH = Math.max(1, h - padT - padB);

    this.ctx.strokeStyle = 'rgba(144, 224, 239, 0.22)';
    this.ctx.lineWidth = 1;
    this.ctx.font = 'bold 11px "Baloo 2", sans-serif';
    this.ctx.fillStyle = '#a8dadc';
    this.ctx.textAlign = 'right';

    for (let yVal = 0; yVal <= 60; yVal += 10) {
      const y = padT + plotH - (yVal / 60) * plotH;
      this.ctx.beginPath();
      this.ctx.moveTo(padL, y);
      this.ctx.lineTo(padL + plotW, y);
      this.ctx.stroke();
      this.ctx.fillText(String(yVal), padL - 8, y + 4);
    }

    this.ctx.textAlign = 'center';
    s.xLabels.forEach((lbl, idx) => {
      const x = padL + (idx / 5) * plotW;
      this.ctx.beginPath();
      this.ctx.moveTo(x, padT);
      this.ctx.lineTo(x, padT + plotH);
      this.ctx.stroke();
      this.ctx.fillText(lbl, x, padT + plotH + 20);
    });

    if (this.stage === 1) {
      const barW = Math.max(10, Math.min(16, plotW / 18));
      s.seriesA.forEach((val, idx) => {
        const cx = padL + (idx / 5) * plotW;
        const barH1 = (val / 60) * plotH;
        const barH2 = (s.seriesB[idx] / 60) * plotH;

        this.ctx.fillStyle = '#00b4d8';
        this.ctx.fillRect(cx - barW - 1, padT + plotH - barH1, barW, barH1);

        this.ctx.fillStyle = '#ffd166';
        this.ctx.fillRect(cx + 1, padT + plotH - barH2, barW, barH2);
      });
    } else {
      const drawLine = (arr, color) => {
        this.ctx.save();
        this.ctx.strokeStyle = color;
        this.ctx.lineWidth = 3.5;
        this.ctx.beginPath();
        let started = false;
        arr.forEach((val, idx) => {
          if (val === null) return;
          const x = padL + (idx / 5) * plotW;
          const y = padT + plotH - (val / 60) * plotH;
          if (!started) {
            this.ctx.moveTo(x, y);
            started = true;
          } else {
            this.ctx.lineTo(x, y);
          }
        });
        this.ctx.stroke();

        arr.forEach((val, idx) => {
          if (val === null) return;
          const x = padL + (idx / 5) * plotW;
          const y = padT + plotH - (val / 60) * plotH;
          this.ctx.fillStyle = color;
          this.ctx.beginPath();
          this.ctx.arc(x, y, 5.5, 0, Math.PI * 2);
          this.ctx.fill();
        });
        this.ctx.restore();
      };

      drawLine(s.seriesA, this.stage === 2 ? '#00b4d8' : '#ffd166');
      if (s.seriesB) drawLine(s.seriesB, '#ffd166');
    }

    const aimX = padL + (Number(this.sliderX.value) / 5) * plotW;
    const aimY = padT + plotH - (Number(this.sliderY.value) / 60) * plotH;

    this.ctx.save();
    this.ctx.strokeStyle = '#06d6a0';
    this.ctx.lineWidth = 2.5;
    this.ctx.beginPath();
    this.ctx.arc(aimX, aimY, 13, 0, Math.PI * 2);
    this.ctx.moveTo(aimX - 20, aimY);
    this.ctx.lineTo(aimX + 20, aimY);
    this.ctx.moveTo(aimX, aimY - 20);
    this.ctx.lineTo(aimX, aimY + 20);
    this.ctx.stroke();

    if (this.pulseRadius > 0) {
      this.pulseRadius += 4;
      this.ctx.globalAlpha = Math.max(0, 1 - this.pulseRadius / 84);
      this.ctx.beginPath();
      this.ctx.arc(aimX, aimY, this.pulseRadius, 0, Math.PI * 2);
      this.ctx.stroke();
      if (this.pulseRadius >= 84) this.pulseRadius = 0;
    }
    this.ctx.restore();
  }

  renderLoop() {
    this.drawChart();
  }

  endGame(won) {
    if (this.gameEnded) return;
    this.gameEnded = true;
    this.isTransitioning = true;
    window.LudikoGame?.finish(Boolean(won), Math.max(0, this.lives));
    document.getElementById('end-overlay').classList.remove('hidden');
    document.getElementById('modal-title').textContent = won
      ? 'Comandante do Radar!'
      : 'Sinal do Sonar Interrompido!';
    const msg = won
      ? `Brilhante! Você navegou por todos os gráficos com o Clip e somou ${this.score} pontos!`
      : `As coordenadas escaparam desta vez (${this.score} pontos). Vamos calibrar o radar novamente?`;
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
  window.__ludikoGame = new DataHunterRadarGame();
}
if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', bootstrapLudikoGame);
} else {
  bootstrapLudikoGame();
}
