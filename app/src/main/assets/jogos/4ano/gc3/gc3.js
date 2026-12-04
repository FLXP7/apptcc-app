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

const phases = [
  {
    title: "Rota 1: Da Fazenda para a Fábrica",
    desc: "Para qual direção fica a Usina de Leite situada ao NORTE do Campo de Pastagem?",
    targetDir: 'N',
    map: { N: 'Usina de Leite 🥛', S: 'Mata 🌲', L: 'Feira 🛒', O: 'Pomar 🍎', C: 'Campo 🐄' }
  },
  {
    title: "Rota 2: Maquinário da Cidade ao Campo",
    desc: "A fábrica de tratores da Cidade envia máquinas para as lavouras situadas ao LESTE. Qual a direção?",
    targetDir: 'L',
    map: { N: 'Escola 🏫', S: 'Rio 🌊', L: 'Lavouras 🚜', O: 'Parque 🌳', C: 'Cidade 🏙️' }
  },
  {
    title: "Rota 3: Preservação dos Rios e Nascentes",
    desc: "A nascente de água limpa que abastece a cidade fica ao SUL. Para onde a bússola deve apontar?",
    targetDir: 'S',
    map: { N: 'Indústria 🏭', S: 'Nascente 💧', L: 'Bairro 🏡', O: 'Estrada 🛣️', C: 'Centro 📍' }
  },
  {
    title: "Rota 4: Alimentos Frescos para a Feira",
    desc: "Desafio Final: O caminhão de hortaliças precisa ir para a Feira Central ao OESTE da região!",
    targetDir: 'O',
    map: { N: 'Silo 🌾', S: 'Bosque 🍃', L: 'Aeroporto ✈️', O: 'Feira Central 🧺', C: 'Horta 🥕' }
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
  document.getElementById('route-title').textContent = current.title;
  document.getElementById('route-desc').textContent = current.desc;
  speakClip(current.desc);

  document.getElementById('loc-n').textContent = current.map.N;
  document.getElementById('loc-s').textContent = current.map.S;
  document.getElementById('loc-l').textContent = current.map.L;
  document.getElementById('loc-o').textContent = current.map.O;
  document.getElementById('loc-c').textContent = current.map.C;

  updateHUD();
}

function selectDirection(dir) {
  if (isTransitioning || gameEnded) return;
  const current = phases[phase - 1];
  playSound('click');

  if (dir === current.targetDir) {
    isTransitioning = true;
    playSound('correct');
    score += 100;
    updateHUD();
    window.LudikoGame?.correct();
    if (phase < phases.length) {
      phase++;
      speakClip("Direção correta! O transporte chegou com segurança!");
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
      speakClip("Ops! Essa direção da bússola levou ao lugar errado. Tente novamente!");
    }
  }
}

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
  document.getElementById('modal-msg').textContent = win ? "Você guiou todas as rotas entre o campo e a cidade com sucesso!" : "Suas vidas acabaram. Tente novamente!";
  document.getElementById('final-score').textContent = score;
  overlay.classList.remove('hidden');
  speak(win ? "Parabéns! Você dominou o mapa e a bússola!" : "Fim de jogo. Tente novamente!");
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', loadPhase);
} else {
  loadPhase();
}
