let AUDIO_CTX = null;

function getAudioCtx() {
  if (!AUDIO_CTX) {
    const AudioCtor = window.AudioContext || window.webkitAudioContext;
    if (AudioCtor) AUDIO_CTX = new AudioCtor();
  }
  if (AUDIO_CTX && AUDIO_CTX.state === 'suspended') {
    AUDIO_CTX.resume?.().catch?.(() => {});
  }
  return AUDIO_CTX;
}

function playSound(type) {
  if (!soundEnabled) return;
  const ctx = getAudioCtx();
  if (!ctx) return;
  const osc = ctx.createOscillator();
  const gain = ctx.createGain();
  osc.connect(gain);
  gain.connect(ctx.destination);

  if (type === 'correct') {
    osc.frequency.setValueAtTime(523.25, ctx.currentTime);
    osc.frequency.setValueAtTime(659.25, ctx.currentTime + 0.1);
    gain.gain.setValueAtTime(0.2, ctx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.01, ctx.currentTime + 0.3);
    osc.start();
    osc.stop(ctx.currentTime + 0.3);
  } else if (type === 'wrong') {
    osc.type = 'sawtooth';
    osc.frequency.setValueAtTime(220, ctx.currentTime);
    osc.frequency.setValueAtTime(164.81, ctx.currentTime + 0.15);
    gain.gain.setValueAtTime(0.3, ctx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.01, ctx.currentTime + 0.4);
    osc.start();
    osc.stop(ctx.currentTime + 0.4);
  } else if (type === 'click') {
    osc.frequency.setValueAtTime(400, ctx.currentTime);
    gain.gain.setValueAtTime(0.1, ctx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.01, ctx.currentTime + 0.05);
    osc.start();
    osc.stop(ctx.currentTime + 0.05);
  }
}

let soundEnabled = true;
let score = 0;
let phase = 1;
let lives = 3;
let isTransitioning = false;
let gameEnded = false;
const ludikoOriginalFinish = window.LudikoGame?.finish?.bind(window.LudikoGame);
if (window.LudikoGame && ludikoOriginalFinish) {
  window.LudikoGame.finish = (concluido, vidasInformadas) => {
    const remaining = typeof lives === 'number'
      ? Math.max(0, lives)
      : (typeof vidasInformadas === 'number' ? vidasInformadas : 3);
    ludikoOriginalFinish(Boolean(concluido), remaining);
  };
}
function leaveGame() {
  window.speechSynthesis?.cancel?.();
  window.LudikoGame?.finish(false, Math.max(0, lives));
  window.LudikoGame?.home();
}
window.leaveGame = leaveGame;
let selectedSample = null;
let stationState = {};

const phases = [
  {
    title: "Estação 1: Funções dos Órgãos",
    desc: "Associe cada função ao órgão vital correspondente!",
    stations: [
      { id: 'coracao', title: 'Coração 🫀' },
      { id: 'pulmoes', title: 'Pulmões 🫁' },
      { id: 'estomago', title: 'Estômago 🥣' }
    ],
    samples: [
      { id: 's1', text: 'Bombear sangue para o corpo', target: 'coracao' },
      { id: 's2', text: 'Realizar trocas gasosas (oxigênio)', target: 'pulmoes' },
      { id: 's3', text: 'Digerir e misturar os alimentos', target: 'estomago' }
    ]
  },
  {
    title: "Estação 2: Microrganismos do Bem vs. Nocivos",
    desc: "Separe os microrganismos úteis dos causadores de doenças!",
    stations: [
      { id: 'bem', title: 'Benéficos / Úteis 🧀' },
      { id: 'nocivo', title: 'Nocivos / Patógenos 🦠' }
    ],
    samples: [
      { id: 's1', text: 'Lactobacilos do iogurte', target: 'bem' },
      { id: 's2', text: 'Lêvedo do pão e queijo', target: 'bem' },
      { id: 's3', text: 'Vírus da Gripe', target: 'nocivo' },
      { id: 's4', text: 'Bactérias de cáries dentárias', target: 'nocivo' }
    ]
  },
  {
    title: "Estação 3: Cadeia Alimentar (Elos)",
    desc: "Classifique os seres vivos de acordo com seu papel ecológico!",
    stations: [
      { id: 'produtor', title: 'Produtores 🌱' },
      { id: 'consumidor', title: 'Consumidores 🐰' },
      { id: 'decompositor', title: 'Decompositores 🍄' }
    ],
    samples: [
      { id: 's1', text: 'Capim e Gramíneas', target: 'produtor' },
      { id: 's2', text: 'Coelho e Gavião', target: 'consumidor' },
      { id: 's3', text: 'Fungos e Bactérias do solo', target: 'decompositor' }
    ]
  },
  {
    title: "Estação 4: Desafio Integrado de Ciências",
    desc: "Organize as descobertas sobre saúde e ambiente!",
    stations: [
      { id: 'habito', title: 'Hábitos Saudáveis 🧼' },
      { id: 'defesa', title: 'Sistema de Defesa 💉' }
    ],
    samples: [
      { id: 's1', text: 'Lavar as mãos antes de comer', target: 'habito' },
      { id: 's2', text: 'Vacinação em dia', target: 'defesa' },
      { id: 's3', text: 'Dormir 8h e beber água', target: 'habito' },
      { id: 's4', text: 'Glóbulos brancos do sangue', target: 'defesa' }
    ]
  }
];

function speak(text) {
  if (!soundEnabled) return;
  if ('speechSynthesis' in window) {
    window.speechSynthesis.cancel();
    window.speechSynthesis.resume?.();
    setTimeout(() => {
      const msg = new SpeechSynthesisUtterance(text);
      msg.lang = 'pt-BR';
      const voices = window.speechSynthesis.getVoices();
      const brVoice = voices.find(v => v.lang.includes('pt-BR') && v.name.includes('Google'));
      if (brVoice) msg.voice = brVoice;
      window.speechSynthesis.speak(msg);
    }, 50);
  }
}

function speakClip(text) {
  document.getElementById('clip-text').textContent = text;
  speak(text);
}

function updateHUD() {
  document.getElementById('score-val').textContent = score;
  document.getElementById('phase-val').textContent = phase;
  const hearts = document.querySelectorAll('.heart-icon');
  hearts.forEach((h, idx) => {
    if (idx >= lives) h.classList.add('lost');
    else h.classList.remove('lost');
  });
}

function loadPhase() {
  isTransitioning = false;
  const current = phases[phase - 1];
  selectedSample = null;
  stationState = {};
  current.stations.forEach(s => stationState[s.id] = []);

  document.getElementById('phase-title').textContent = current.title;
  document.getElementById('phase-desc').textContent = current.desc;
  speakClip(current.desc);

  renderStations();
  renderSamples();
  updateHUD();
}

function renderStations() {
  const current = phases[phase - 1];
  const container = document.getElementById('stations-container');
  container.innerHTML = '';

  current.stations.forEach(st => {
    const box = document.createElement('div');
    box.className = 'station-box';
    box.onclick = () => {
      if (selectedSample) {
        playSound('click');
        stationState[st.id].push(selectedSample);
        selectedSample = null;
        renderStations();
        renderSamples();
      }
    };

    const title = document.createElement('div');
    title.className = 'station-title';
    title.textContent = st.title;
    box.appendChild(title);

    const slots = document.createElement('div');
    slots.className = 'station-slots';
    stationState[st.id].forEach((sample, idx) => {
      const chip = document.createElement('div');
      chip.className = 'sample-card';
      chip.style.fontSize = '12px';
      chip.style.padding = '4px 8px';
      chip.textContent = sample.text;
      chip.onclick = (e) => {
        e.stopPropagation();
        playSound('click');
        stationState[st.id].splice(idx, 1);
        renderStations();
        renderSamples();
      };
      slots.appendChild(chip);
    });
    box.appendChild(slots);
    container.appendChild(box);
  });
}

function renderSamples() {
  const current = phases[phase - 1];
  const grid = document.getElementById('samples-grid');
  grid.innerHTML = '';

  const allocatedIds = Object.values(stationState).flat().map(s => s.id);
  const available = current.samples.filter(s => !allocatedIds.includes(s.id));

  available.forEach(sample => {
    const card = document.createElement('div');
    card.className = `sample-card ${selectedSample && selectedSample.id === sample.id ? 'selected' : ''}`;
    card.textContent = sample.text;
    card.onclick = () => {
      playSound('click');
      selectedSample = sample;
      renderSamples();
    };
    grid.appendChild(card);
  });
}

document.getElementById('btn-reset').onclick = () => {
  playSound('click');
  loadPhase();
};

document.getElementById('btn-check').onclick = () => {
  if (isTransitioning || gameEnded) return;
  const current = phases[phase - 1];
  let isCorrect = true;
  let totalAllocated = 0;

  current.stations.forEach(st => {
    const items = stationState[st.id];
    totalAllocated += items.length;
    items.forEach(item => {
      if (item.target !== st.id) isCorrect = false;
    });
  });

  if (totalAllocated < current.samples.length) isCorrect = false;

  if (isCorrect) {
    isTransitioning = true;
    playSound('correct');
    score += 100;
    updateHUD();
    window.LudikoGame?.correct();
    if (phase < phases.length) {
      phase++;
      speakClip("Excelente! Todas as amostras foram classificadas corretamente!");
      setTimeout(loadPhase, 1500);
    } else {
      endGame(true);
    }
  } else {
    playSound('wrong');
    lives = Math.max(0, lives - 1);
    window.LudikoGame?.wrong();
    updateHUD();
    if (lives <= 0) {
      endGame(false);
    } else {
      speakClip("Alguma amostra está no lugar errado ou faltam itens. Tente novamente!");
    }
  }
};

document.getElementById('btn-sound').onclick = () => {
  soundEnabled = !soundEnabled;
  document.getElementById('btn-sound').style.opacity = soundEnabled ? '1' : '0.45';
  if (!soundEnabled && 'speechSynthesis' in window) window.speechSynthesis.cancel();
  else if (soundEnabled) speakClip(document.getElementById('clip-text').textContent);
};

document.getElementById('btn-home').onclick = leaveGame;

document.getElementById('btn-popup-home').onclick = leaveGame;

document.getElementById('btn-popup-restart').onclick = () => location.reload();

function endGame(win) {
  if (gameEnded) return;
  gameEnded = true;
  isTransitioning = true;
  window.LudikoGame?.finish(Boolean(win), Math.max(0, lives));
  const overlay = document.getElementById('end-overlay');
  document.getElementById('modal-title').textContent = win ? "Parabéns! 🎉" : "Fim de Jogo 💔";
  document.getElementById('modal-msg').textContent = win ? "Você organizou todo o Laboratório Vivo com maestria!" : "Suas vidas acabaram. Tente novamente!";
  document.getElementById('final-score').textContent = score;
  overlay.classList.remove('hidden');
  speak(win ? "Parabéns! Você concluiu os experimentos!" : "Fim de jogo. Tente novamente!");
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', loadPhase);
} else {
  loadPhase();
}
