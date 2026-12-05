const regions = [
  { id: 'norte', name: 'NORTE', biome: 'Amazônia', rx: 0.22, ry: 0.20, color: '#6ee7b7' },
  { id: 'nordeste', name: 'NORDESTE', biome: 'Caatinga', rx: 0.78, ry: 0.22, color: '#fde68a' },
  { id: 'centro', name: 'CENTRO-OESTE', biome: 'Cerrado', rx: 0.44, ry: 0.50, color: '#fed7aa' },
  { id: 'sudeste', name: 'SUDESTE', biome: 'Mata Atlântica', rx: 0.78, ry: 0.68, color: '#bae6fd' },
  { id: 'sul', name: 'SUL', biome: 'Pampa', rx: 0.36, ry: 0.82, color: '#ddd6fe' }
];

const geoMissions = [
  {
    title: 'ROTA 1: Escoamento Agrícola — Conecte o CENTRO-OESTE ao SUDESTE por via sustentável!',
    from: 'centro',
    to: 'sudeste',
    voice: 'O campo do Centro-Oeste produziu alimentos para abastecer as grandes cidades do Sudeste! Escolha o transporte sustentável, toque no Centro-Oeste e depois no Sudeste.',
    winReply: 'Conexão concluída! O campo abasteceu os centros urbanos do Sudeste sem agredir o Cerrado nem a Mata Atlântica!'
  },
  {
    title: 'ROTA 2: Integração Regional — Ligue o NORTE ao NORDESTE usando transporte limpo!',
    from: 'norte',
    to: 'nordeste',
    voice: 'Precisamos integrar a região Norte ao Nordeste preservando a Amazônia! Toque no Norte e depois no Nordeste com transporte sustentável.',
    winReply: 'Excelente! A integração regional fortaleceu o comércio mantendo a Amazônia protegida!'
  },
  {
    title: 'ROTA 3: Corredor Produtivo — Conecte o SUL ao SUDESTE com baixo impacto!',
    from: 'sul',
    to: 'sudeste',
    voice: 'Agora vamos interligar os polos produtivos e urbanos entre o Sul e o Sudeste! Toque no Sul e depois no Sudeste.',
    winReply: 'Perfeito! As redes de transporte aproximaram o campo e a cidade entre o Sul e o Sudeste!'
  },
  {
    title: 'ROTA 4: Eixo Nacional — Conecte o NORDESTE ao CENTRO-OESTE!',
    from: 'nordeste',
    to: 'centro',
    voice: 'Última missão geográfica! Integre o Nordeste ao Centro-Oeste respeitando a Caatinga, o Cerrado e o Pantanal.',
    winReply: 'Sensacional! Você e o Clip interligaram todas as regiões equilibrando desenvolvimento e conservação!'
  }
];

class TerraformBrasilGame {
  constructor() {
    this.stage = 0;
    this.score = 0;
    this.lives = 3;
    this.isTransitioning = false;
    this.gameEnded = false;
    this.selectedRegion = null;
    this.drawnRoute = null;
    this.transportMode = 'hidrovia';
    this.metrics = { rural: 50, urban: 50, eco: 80 };
    this.audioCtx = null;
    this.bgmStarted = false;
    this.googleVoice = null;

    this.canvas = document.getElementById('brasil-network-canvas');
    this.ctx = this.canvas ? this.canvas.getContext('2d') : null;
    this.clipText = document.getElementById('clip-voice-text');
    this.hearts = document.querySelectorAll('.heart-icon');

    this.initVoice();
    this.buildRegionButtons();
    this.resize();
    window.addEventListener('resize', () => this.resize());
    window.addEventListener('load', () => this.resize());
    window.addEventListener('orientationchange', () => setTimeout(() => this.resize(), 200));
    if (typeof ResizeObserver === 'function' && this.canvas?.parentElement) {
      new ResizeObserver(() => this.resize()).observe(this.canvas.parentElement);
    }
    requestAnimationFrame(() => this.resize());
    this.bindEvents();
    this.loadMission();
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
    const parent = this.canvas.parentElement;
    if (!parent) return;
    const rect = parent.getBoundingClientRect();
    this.canvas.width = Math.max(300, Math.floor(rect.width || 320));
    this.canvas.height = Math.max(190, Math.floor(rect.height || 200));
    this.drawMap();
  }

  buildRegionButtons() {
    const deck = document.getElementById('geo-command-deck');
    if (!deck || document.getElementById('region-quick-bar')) return;
    const bar = document.createElement('div');
    bar.id = 'region-quick-bar';
    bar.className = 'region-quick-bar';
    regions.forEach((reg) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'region-quick-btn';
      btn.dataset.region = reg.id;
      btn.textContent = reg.name;
      btn.addEventListener('click', () => {
        this.initAudio();
        this.handleRegionTap(reg);
      });
      bar.appendChild(btn);
    });
    const toolbar = document.getElementById('transport-toolbar');
    deck.insertBefore(bar, toolbar || null);
  }

  syncRegionButtons() {
    document.querySelectorAll('.region-quick-btn').forEach((btn) => {
      const active = (this.selectedRegion && this.selectedRegion.id === btn.dataset.region) ||
        (this.drawnRoute && (this.drawnRoute.from.id === btn.dataset.region || this.drawnRoute.to.id === btn.dataset.region));
      btn.classList.toggle('active-region', Boolean(active));
    });
  }

  handleRegionTap(clickedRegion) {
    if (this.isTransitioning || this.gameEnded || !clickedRegion) return;
    if (!this.selectedRegion) {
      this.selectedRegion = clickedRegion;
      this.drawnRoute = null;
      this.speak(`Origem selecionada: ${clickedRegion.name}. Agora toque na região de destino!`);
    } else if (this.selectedRegion.id !== clickedRegion.id) {
      this.drawnRoute = {
        from: this.selectedRegion,
        to: clickedRegion,
        mode: this.transportMode
      };
      this.speak(`Rota traçada de ${this.selectedRegion.name} até ${clickedRegion.name}. Toque em Validar Rede!`);
      this.selectedRegion = null;
    } else {
      this.selectedRegion = null;
    }
    this.syncRegionButtons();
    this.drawMap();
  }

  bindEvents() {
    document.getElementById('btn-home').addEventListener('click', leaveGame);

    const btnPopupRestart = document.getElementById('btn-popup-restart') || document.getElementById('btn-replay');
    if (btnPopupRestart) btnPopupRestart.addEventListener('click', () => location.reload());

    const btnPopupHome = document.getElementById('btn-popup-home');
    if (btnPopupHome) btnPopupHome.addEventListener('click', leaveGame);

    const repeat = () => {
      this.initAudio();
      const m = geoMissions[this.stage];
      if (m) this.speak(m.voice);
    };

    document.getElementById('btn-sound').addEventListener('click', repeat);
    document.getElementById('clip-body').addEventListener('click', repeat);

    document.querySelectorAll('.mode-btn').forEach((btn) => {
      btn.addEventListener('click', () => {
        this.initAudio();
        document.querySelectorAll('.mode-btn').forEach(b => b.classList.remove('active-mode'));
        btn.classList.add('active-mode');
        this.transportMode = btn.dataset.mode;
        if (this.drawnRoute) {
          this.drawnRoute.mode = this.transportMode;
          this.drawMap();
        }
      });
    });

    document.getElementById('btn-clear-routes').addEventListener('click', () => {
      this.initAudio();
      this.selectedRegion = null;
      this.drawnRoute = null;
      this.syncRegionButtons();
      this.drawMap();
      this.speak('Mapa limpo! Toque na região de origem e depois na região de destino.');
    });

    document.getElementById('btn-validate-network').addEventListener('click', () => {
      this.initAudio();
      this.validateRoute();
    });

    if (this.canvas) {
      this.canvas.addEventListener('pointerdown', (e) => {
        this.initAudio();
        const rect = this.canvas.getBoundingClientRect();
        if (rect.width > 0 && rect.height > 0 &&
            (Math.abs(this.canvas.width - Math.floor(rect.width)) > 2 ||
             Math.abs(this.canvas.height - Math.floor(rect.height)) > 2)) {
          this.canvas.width = Math.max(300, Math.floor(rect.width));
          this.canvas.height = Math.max(190, Math.floor(rect.height));
        }
        const scaleX = this.canvas.width / (rect.width || 1);
        const scaleY = this.canvas.height / (rect.height || 1);
        const px = (e.clientX - rect.left) * scaleX;
        const py = (e.clientY - rect.top) * scaleY;

        let clickedRegion = null;
        let bestDist = 56;
        for (const reg of regions) {
          const cx = reg.rx * this.canvas.width;
          const cy = reg.ry * this.canvas.height;
          const d = Math.hypot(px - cx, py - cy);
          if (d <= bestDist) {
            bestDist = d;
            clickedRegion = reg;
          }
        }

        if (!clickedRegion) return;
        this.handleRegionTap(clickedRegion);
      });
    }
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

  playSfx(type) {
    this.initAudio();
    const now = this.audioCtx.currentTime;
    const osc = this.audioCtx.createOscillator();
    const gain = this.audioCtx.createGain();
    osc.connect(gain);
    gain.connect(this.audioCtx.destination);

    if (type === 'ok') {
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
      osc.frequency.linearRampToValueAtTime(105, now + 0.3);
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
    const u = new SpeechSynthesisUtterance(text);
    u.lang = 'pt-BR';
    if (this.googleVoice) u.voice = this.googleVoice;
    u.rate = 1.03;
    u.pitch = 1.12;
    window.speechSynthesis.speak(u);
  }

  updateMetrics() {
    document.getElementById('bar-rural').style.width = `${this.metrics.rural}%`;
    document.getElementById('bar-urban').style.width = `${this.metrics.urban}%`;
    document.getElementById('bar-eco').style.width = `${this.metrics.eco}%`;
  }

  loadMission() {
    this.isTransitioning = false;
    if (this.stage >= geoMissions.length) {
      return this.endGame(true);
    }
    const m = geoMissions[this.stage];
    document.getElementById('stage-num').textContent = this.stage + 1;
    document.getElementById('geo-mission').textContent = m.title;
    this.selectedRegion = null;
    this.drawnRoute = null;
    this.syncRegionButtons();
    this.drawMap();

    setTimeout(() => this.speak(m.voice), 350);
  }

  validateRoute() {
    if (this.isTransitioning || this.gameEnded) return;
    const m = geoMissions[this.stage];
    if (!m) return;

    if (!this.drawnRoute) {
      this.speak('Toque primeiro na região de origem e depois na região de destino no mapa ou nos botões!');
      return;
    }

    const pairOk =
      (this.drawnRoute.from.id === m.from && this.drawnRoute.to.id === m.to) ||
      (this.drawnRoute.from.id === m.to && this.drawnRoute.to.id === m.from);

    if (!pairOk) {
      this.playSfx('err');
      this.lives = Math.max(0, this.lives - 1);
      window.LudikoGame?.wrong();
      if (this.hearts[this.lives]) this.hearts[this.lives].classList.add('lost');
      this.speak('Essa rota ligou regiões diferentes das pedidas na missão! Toque em Refazer Rota e tente novamente.');
      if (this.lives <= 0) {
        this.isTransitioning = true;
        setTimeout(() => this.endGame(false), 1200);
      }
      return;
    }

    if (this.drawnRoute.mode !== 'hidrovia') {
      this.playSfx('err');
      this.lives = Math.max(0, this.lives - 1);
      window.LudikoGame?.wrong();
      if (this.hearts[this.lives]) this.hearts[this.lives].classList.add('lost');
      this.metrics.eco = Math.max(15, this.metrics.eco - 25);
      this.updateMetrics();
      this.speak('Alerta ambiental! Rodovias pesadas cortando biomas causam impacto. Selecione a Hidrovia ou Ferrovia Verde!');
      if (this.lives <= 0) {
        this.isTransitioning = true;
        setTimeout(() => this.endGame(false), 1200);
      }
      return;
    }

    this.isTransitioning = true;
    this.playSfx('ok');
    this.metrics.rural = Math.min(100, this.metrics.rural + 12);
    this.metrics.urban = Math.min(100, this.metrics.urban + 12);
    this.metrics.eco = Math.min(100, this.metrics.eco + 5);
    this.updateMetrics();

    this.score += 250;
    window.LudikoGame?.correct();
    document.getElementById('score-val').textContent = this.score;
    this.speak(m.winReply);

    setTimeout(() => {
      this.stage++;
      this.loadMission();
    }, 2900);
  }

  drawMap() {
    if (!this.ctx || !this.canvas) return;
    const w = this.canvas.width;
    const h = this.canvas.height;
    this.ctx.clearRect(0, 0, w, h);

    this.ctx.save();
    this.ctx.strokeStyle = 'rgba(100, 116, 139, 0.28)';
    this.ctx.setLineDash([6, 6]);
    this.ctx.lineWidth = 1.5;
    this.ctx.beginPath();
    regions.forEach((r, idx) => {
      const x = r.rx * w;
      const y = r.ry * h;
      if (idx === 0) this.ctx.moveTo(x, y);
      else this.ctx.lineTo(x, y);
    });
    this.ctx.closePath();
    this.ctx.stroke();
    this.ctx.restore();

    if (this.drawnRoute) {
      const x1 = this.drawnRoute.from.rx * w;
      const y1 = this.drawnRoute.from.ry * h;
      const x2 = this.drawnRoute.to.rx * w;
      const y2 = this.drawnRoute.to.ry * h;

      this.ctx.save();
      this.ctx.strokeStyle = this.drawnRoute.mode === 'hidrovia' ? '#10b981' : '#f43f5e';
      this.ctx.lineWidth = 5;
      this.ctx.beginPath();
      this.ctx.moveTo(x1, y1);
      this.ctx.lineTo(x2, y2);
      this.ctx.stroke();
      this.ctx.restore();
    }

    regions.forEach((reg) => {
      const cx = reg.rx * w;
      const cy = reg.ry * h;
      const isSelected = this.selectedRegion && this.selectedRegion.id === reg.id;
      const isEndpoint = this.drawnRoute && (this.drawnRoute.from.id === reg.id || this.drawnRoute.to.id === reg.id);

      this.ctx.save();
      this.ctx.beginPath();
      this.ctx.arc(cx, cy, isSelected || isEndpoint ? 20 : 16, 0, Math.PI * 2);
      this.ctx.fillStyle = reg.color;
      this.ctx.fill();
      this.ctx.lineWidth = isSelected || isEndpoint ? 3.5 : 2.5;
      this.ctx.strokeStyle = isSelected || isEndpoint ? '#6c3ce9' : '#2d264b';
      this.ctx.stroke();

      this.ctx.font = '800 11px "Baloo 2", sans-serif';
      this.ctx.fillStyle = '#1e1836';
      this.ctx.textAlign = 'center';
      this.ctx.fillText(reg.name, cx, Math.max(14, cy - 22));

      this.ctx.font = '700 9.5px "Baloo 2", sans-serif';
      this.ctx.fillStyle = '#334155';
      this.ctx.fillText(reg.biome, cx, Math.min(h - 6, cy + 29));
      this.ctx.restore();
    });
  }

  endGame(won) {
    if (this.gameEnded) return;
    this.gameEnded = true;
    this.isTransitioning = true;
    window.LudikoGame?.finish(Boolean(won), Math.max(0, this.lives));
    document.getElementById('end-overlay').classList.remove('hidden');
    document.getElementById('modal-title').textContent = won
      ? 'Guardião do Território!'
      : 'Biomas em Alerta!';
    const msg = won
      ? `Parabéns! Você e o Clip conectaram as regiões com sustentabilidade e somaram ${this.score} pontos!`
      : `O equilíbrio socioambiental foi afetado desta vez (${this.score} pontos). Vamos planejar as rotas novamente?`;
    document.getElementById('modal-desc').textContent = msg;
    this.speak(msg);
  }

  restart() {
    this.stage = 0;
    this.score = 0;
    this.lives = 3;
    this.metrics = { rural: 50, urban: 50, eco: 80 };
    this.updateMetrics();
    document.getElementById('score-val').textContent = '0';
    this.hearts.forEach(h => h.classList.remove('lost'));
    document.getElementById('end-overlay').classList.add('hidden');
    this.loadMission();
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
  window.__ludikoGame = new TerraformBrasilGame();
}
if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', bootstrapLudikoGame);
} else {
  bootstrapLudikoGame();
}
