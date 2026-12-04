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
    era: "Século XVI — Brasil Colônia",
    title: "Herança e Cultura Indígena",
    text: "Os povos originários já habitavam o Brasil muito antes da chegada dos europeus, com vasta sabedoria sobre a mandioca, plantas medicinais e nomes de rios. Qual contribuição direta preservamos deles?",
    options: [
      { text: "Uso de redes para dormir, pirão de mandioca e vocabulário como Tupi-Guarani", correct: true },
      { text: "Construção de castelos de pedra e ferrovias de Maria Fumaça", correct: false },
      { text: "Introdução do trigo e da fabricação de macarrão industrializado", correct: false }
    ]
  },
  {
    era: "Séculos XVII-XIX — Matriz Africana",
    title: "Contribuição Africana e Resistência",
    text: "Milhões de africanos foram trazidos ao Brasil, trazendo conhecimentos agrícolas, culinária ricamente temperada, ritmos musicais e lutas culturais como a capoeira. Como reconhecer essa herança?",
    options: [
      { text: "Apenas em feiras de antiguidades trazidas da Europa", correct: false },
      { text: "Na culinária (azeite de dendê, feijoada), no samba, na capoeira e palavras do cotidiano", correct: true },
      { text: "Apenas nas construções modernas de Brasília", correct: false }
    ]
  },
  {
    era: "Séculos XIX-XX — Imigração Europeia e Asiática",
    title: "Correntes Migratórias",
    text: "Imigrantes italianos, alemães, japoneses e sírio-libaneses chegaram para trabalhar nas lavouras de café e nas cidades em expansão. O que caracteriza esse processo migratório?",
    options: [
      { text: "O isolamento total sem troca de hábitos entre os grupos", correct: false },
      { text: "A mistura de saberes agrícolas, festas comunitárias e diversidade cultural nas cidades", correct: true },
      { text: "A substituição completa da língua portuguesa por outros idiomas", correct: false }
    ]
  },
  {
    era: "Hoje — Preservação Histórica",
    title: "Patrimônio Cultural Local",
    text: "Casas antigas, praças históricas, festas folclóricas e saberes tradicionais formam o Patrimônio Cultural de um município. Como os alunos podem ajudar a preservá-lo?",
    options: [
      { text: "Derrubando monumentos velhos para construir estacionamentos", correct: false },
      { text: "Esquecendo as tradições locais para focar só no mundo digital", correct: false },
      { text: "Valorizando a história local, cuidando dos monumentos e ouvindo os idosos da comunidade", correct: true }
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
  document.getElementById('era-tag').textContent = current.era;
  document.getElementById('story-title').textContent = current.title;
  document.getElementById('story-text').textContent = current.text;
  speakClip(current.text);

  const container = document.getElementById('decisions-container');
  container.innerHTML = '';

  current.options.forEach(opt => {
    const btn = document.createElement('button');
    btn.className = 'decision-btn';
    btn.textContent = opt.text;
    btn.onclick = () => checkDecision(opt.correct);
    container.appendChild(btn);
  });

  updateHUD();
}

function checkDecision(isCorrect) {
  if (isTransitioning || gameEnded) return;
  if (isCorrect) {
    isTransitioning = true;
    playSound('correct');
    score += 100;
    updateHUD();
    window.LudikoGame?.correct();
    if (phase < phases.length) {
      phase++;
      speakClip("Excelente escolha histórica! Vamos avançar no túnel da memória!");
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
      speakClip("Essa decisão não reflete os fatos históricos corretamente. Tente outra vez!");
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
  document.getElementById('modal-msg').textContent = win ? "Você concluiu toda a jornada pelo Túnel da Memória!" : "Suas vidas acabaram. Tente novamente!";
  document.getElementById('final-score').textContent = score;
  overlay.classList.remove('hidden');
  speak(win ? "Parabéns! Você honrou a história e a memória!" : "Fim de jogo. Tente novamente!");
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', loadPhase);
} else {
  loadPhase();
}
