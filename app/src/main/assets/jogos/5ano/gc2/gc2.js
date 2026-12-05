const civicCards = [
  {
    era: 'BRASIL • DÉCADA DE 1930',
    character: 'Operária Têxtil & Sufragista',
    story: 'Com o crescimento das indústrias e a mobilização pelo voto feminino no Brasil, a liderança operária reivindica o direito ao voto das mulheres e a jornada regular de trabalho de 8 horas.',
    voice: 'Década de 1930! Decida se apoia a garantia do voto feminino e das 8 horas de trabalho! Arraste a carta para a direita para garantir direitos, ou para a esquerda para manter restrições.',
    leftChoice: {
      label: '⬅ Manter Restrições',
      correct: false,
      reply: 'Decisão incorreta! Negar o voto e os direitos trabalhistas enfraquece a participação cidadã e gera conflitos.'
    },
    rightChoice: {
      label: 'Garantir Direitos ➡',
      correct: true,
      reply: 'Excelente! O Código Eleitoral de 1932 e as leis trabalhistas ampliaram a cidadania e protegeram os trabalhadores.'
    }
  },
  {
    era: 'BRASIL • DÉCADA DE 1950',
    character: 'Arquiteto da Nova Capital',
    story: 'No plano de interiorização do país e construção de Brasília, trabalhadores candangos chegam de várias regiões. Surge o pedido para reconhecer a arquitetura e o trabalho como patrimônio cultural.',
    voice: 'Década de 1950! Decida se valoriza a diversidade cultural e o patrimônio dos trabalhadores que ergueram a nova capital.',
    leftChoice: {
      label: '⬅ Ignorar Patrimônio',
      correct: false,
      reply: 'Ops! Ignorar a história dos trabalhadores apaga parte importante da memória cultural do país.'
    },
    rightChoice: {
      label: 'Valorizar Patrimônio ➡',
      correct: true,
      reply: 'Perfeito! Brasília tornou-se Patrimônio Mundial, unindo planejamento urbano e memória dos trabalhadores.'
    }
  },
  {
    era: 'BRASIL • DÉCADA DE 1980',
    character: 'Líder Comunitário do Vale',
    story: 'Com a redemocratização e a elaboração da Constituição de 1988, a comunidade pede a garantia da liberdade de expressão, saúde pública universal (SUS) e proteção de direitos coletivos.',
    voice: 'Década de 1980! A Constituição Cidadã está sendo escrita! Decida se apoia a garantia da saúde pública universal e dos direitos sociais.',
    leftChoice: {
      label: '⬅ Restringir Liberdades',
      correct: false,
      reply: 'Decisão incorreta! A Constituição de 1988 fortaleceu os direitos sociais e a dignidade humana.'
    },
    rightChoice: {
      label: 'Apoiar a Constituição ➡',
      correct: true,
      reply: 'Fantástico! A Constituição de 1988 consolidou o SUS e os direitos fundamentais no Brasil.'
    }
  },
  {
    era: 'BRASIL • SÉCULO XXI',
    character: 'Estudante & Defensor Ambiental',
    story: 'Diante das mudanças climáticas e da inclusão digital, os estudantes propõem ações de proteção aos biomas e acesso à internet nas escolas públicas.',
    voice: 'Último relato! Século XXI: Decida se apoia a preservação ambiental e a inclusão digital para toda a juventude.',
    leftChoice: {
      label: '⬅ Negar Inclusão',
      correct: false,
      reply: 'Cuidado! Deixar de lado a sustentabilidade e a educação digital prejudica o futuro coletivo.'
    },
    rightChoice: {
      label: 'Garantir o Futuro ➡',
      correct: true,
      reply: 'Sensacional! Você e o Clip fortaleceram os pilares da cidadania e preservaram a memória histórica!'
    }
  }
];

class VoicesCrossroadsGame {
  constructor() {
    this.stage = 0;
    this.score = 0;
    this.lives = 3;
    this.isTransitioning = false;
    this.gameEnded = false;
    this.pillars = { cohesion: 50, labor: 50, heritage: 50, justice: 50 };
    this.dragged = false;
    this.startX = 0;
    this.currentX = 0;
    this.audioCtx = null;
    this.bgmStarted = false;
    this.googleVoice = null;

    this.cardEl = document.getElementById('story-card');
    this.hintLeft = document.getElementById('swipe-hint-left');
    this.hintRight = document.getElementById('swipe-hint-right');
    this.btnLeft = document.getElementById('btn-choice-left');
    this.btnRight = document.getElementById('btn-choice-right');
    this.clipText = document.getElementById('clip-voice-text');
    this.hearts = document.querySelectorAll('.heart-icon');

    this.initVoice();
    window.addEventListener('orientationchange', () => setTimeout(() => this.updatePillarsVisual(), 200));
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

  bindEvents() {
    document.getElementById('btn-home').addEventListener('click', leaveGame);

    const btnPopupRestart = document.getElementById('btn-popup-restart');
    if (btnPopupRestart) btnPopupRestart.addEventListener('click', () => location.reload());

    const btnPopupHome = document.getElementById('btn-popup-home');
    if (btnPopupHome) btnPopupHome.addEventListener('click', leaveGame);

    const repeat = () => {
      this.initAudio();
      const c = civicCards[this.stage];
      if (c) this.speak(c.voice);
    };

    document.getElementById('btn-sound').addEventListener('click', repeat);
    document.getElementById('clip-body').addEventListener('click', repeat);

    this.btnLeft.addEventListener('click', () => {
      this.initAudio();
      this.makeDecision('left');
    });

    this.btnRight.addEventListener('click', () => {
      this.initAudio();
      this.makeDecision('right');
    });

    this.cardEl.addEventListener('pointerdown', (e) => {
      this.initAudio();
      this.dragged = true;
      this.startX = e.clientX;
      this.currentX = e.clientX;
      this.cardEl.style.transition = 'none';
    });

    window.addEventListener('pointermove', (e) => {
      if (!this.dragged) return;
      this.currentX = e.clientX;
      const diffX = this.currentX - this.startX;
      const rot = Math.max(-18, Math.min(18, diffX * 0.08));
      this.cardEl.style.transform = `translateX(${diffX}px) rotate(${rot}deg)`;

      this.hintLeft.classList.toggle('active-hint', diffX < -45);
      this.hintRight.classList.toggle('active-hint', diffX > 45);
    });

    window.addEventListener('pointerup', () => {
      if (!this.dragged) return;
      this.dragged = false;
      const diffX = this.currentX - this.startX;
      this.hintLeft.classList.remove('active-hint');
      this.hintRight.classList.remove('active-hint');

      if (diffX < -85) {
        this.makeDecision('left');
      } else if (diffX > 85) {
        this.makeDecision('right');
      } else {
        this.cardEl.style.transition = 'transform 0.25s ease';
        this.cardEl.style.transform = 'translateX(0px) rotate(0deg)';
      }
    });

    window.addEventListener('pointercancel', () => {
      if (!this.dragged) return;
      this.dragged = false;
      this.hintLeft.classList.remove('active-hint');
      this.hintRight.classList.remove('active-hint');
      this.cardEl.style.transition = 'transform 0.25s ease';
      this.cardEl.style.transform = 'translateX(0px) rotate(0deg)';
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

    if (kind === 'ok') {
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

  loadStage() {
    this.isTransitioning = false;
    if (this.stage >= civicCards.length) {
      return this.endGame(true);
    }
    const c = civicCards[this.stage];
    document.getElementById('stage-num').textContent = this.stage + 1;
    document.getElementById('card-era').textContent = c.era;
    document.getElementById('card-character').textContent = c.character;
    document.getElementById('card-story').textContent = c.story;
    this.hintLeft.textContent = c.leftChoice.label;
    this.hintRight.textContent = c.rightChoice.label;
    this.btnLeft.textContent = c.leftChoice.label;
    this.btnRight.textContent = c.rightChoice.label;

    this.cardEl.style.transition = 'transform 0.35s ease, border-color 0.35s ease';
    this.cardEl.style.transform = 'translateX(0px) rotate(0deg)';
    this.cardEl.style.borderColor = '#f59e0b';

    setTimeout(() => this.speak(c.voice), 350);
  }

  makeDecision(dir) {
    if (this.isTransitioning || this.gameEnded) return;
    const c = civicCards[this.stage];
    if (!c) return;
    const choice = dir === 'left' ? c.leftChoice : c.rightChoice;

    if (choice.correct) {
      this.isTransitioning = true;
      this.playSfx('ok');
      this.cardEl.style.transition = 'transform 0.45s ease';
      this.cardEl.style.transform = dir === 'left' ? 'translateX(-120vw) rotate(-25deg)' : 'translateX(120vw) rotate(25deg)';
      this.score += 200;
      window.LudikoGame?.correct();
      document.getElementById('score-val').textContent = this.score;
      this.boostPillars();
      this.speak(choice.reply);

      setTimeout(() => {
        this.stage++;
        this.loadStage();
      }, 2900);
    } else {
      this.playSfx('err');
      this.lives = Math.max(0, this.lives - 1);
      window.LudikoGame?.wrong();
      if (this.hearts[this.lives]) this.hearts[this.lives].classList.add('lost');
      this.cardEl.style.transition = 'transform 0.15s ease';
      this.cardEl.style.transform = 'translateX(0px) rotate(0deg)';
      this.speak(choice.reply);

      if (this.lives <= 0) {
        this.isTransitioning = true;
        setTimeout(() => this.endGame(false), 1200);
      }
    }
  }

  boostPillars() {
    this.pillars.cohesion = Math.min(100, this.pillars.cohesion + 12.5);
    this.pillars.labor = Math.min(100, this.pillars.labor + 12.5);
    this.pillars.heritage = Math.min(100, this.pillars.heritage + 12.5);
    this.pillars.justice = Math.min(100, this.pillars.justice + 12.5);
    this.updatePillarsVisual();
  }

  updatePillarsVisual() {
    document.getElementById('bar-cohesion').style.width = `${this.pillars.cohesion}%`;
    document.getElementById('bar-labor').style.width = `${this.pillars.labor}%`;
    document.getElementById('bar-heritage').style.width = `${this.pillars.heritage}%`;
    document.getElementById('bar-justice').style.width = `${this.pillars.justice}%`;
  }

  endGame(won) {
    if (this.gameEnded) return;
    this.gameEnded = true;
    this.isTransitioning = true;
    window.LudikoGame?.finish(Boolean(won), Math.max(0, this.lives));
    document.getElementById('end-overlay').classList.remove('hidden');
    document.getElementById('modal-title').textContent = won
      ? 'Guardião da Cidadania!'
      : 'Encruzilhada Desequilibrada!';
    const msg = won
      ? `Sensacional! Você tomou decisões históricas com o Clip e fortaleceu os pilares com ${this.score} pontos!`
      : `Os direitos recuaram desta vez (${this.score} pontos). Vamos revisitar os relatos históricos?`;
    document.getElementById('modal-desc').textContent = msg;
    this.speak(msg);
  }

  restart() {
    this.stage = 0;
    this.score = 0;
    this.lives = 3;
    this.pillars = { cohesion: 50, labor: 50, heritage: 50, justice: 50 };
    document.getElementById('score-val').textContent = '0';
    this.hearts.forEach(h => h.classList.remove('lost'));
    this.updatePillarsVisual();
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
  window.__ludikoGame = new VoicesCrossroadsGame();
}
if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', bootstrapLudikoGame);
} else {
  bootstrapLudikoGame();
}
