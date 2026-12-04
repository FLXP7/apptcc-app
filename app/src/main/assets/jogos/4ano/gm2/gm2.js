const AudioCtx = window.AudioContext || window.webkitAudioContext;
let audioCtx = null;

function initAudio() {
  if (!audioCtx && AudioCtx) {
    audioCtx = new AudioCtx();
  }
}

function playSound(type) {
  if (!soundEnabled) return;
  initAudio();
  if (!audioCtx) return;
  if (audioCtx.state === 'suspended') {
    audioCtx.resume();
  }
  const osc = audioCtx.createOscillator();
  const gain = audioCtx.createGain();
  osc.connect(gain);
  gain.connect(audioCtx.destination);
  const now = audioCtx.currentTime;

  if (type === 'correct') {
    osc.type = 'triangle';
    osc.frequency.setValueAtTime(523.25, now);
    osc.frequency.exponentialRampToValueAtTime(659.25, now + 0.15);
    gain.gain.setValueAtTime(0.22, now);
    gain.gain.exponentialRampToValueAtTime(0.01, now + 0.3);
    osc.start(now);
    osc.stop(now + 0.3);
  } else if (type === 'wrong') {
    osc.type = 'sawtooth';
    osc.frequency.setValueAtTime(220, now);
    osc.frequency.linearRampToValueAtTime(150, now + 0.25);
    gain.gain.setValueAtTime(0.2, now);
    gain.gain.exponentialRampToValueAtTime(0.01, now + 0.35);
    osc.start(now);
    osc.stop(now + 0.35);
  } else if (type === 'click') {
    osc.type = 'sine';
    osc.frequency.setValueAtTime(420, now);
    gain.gain.setValueAtTime(0.12, now);
    gain.gain.exponentialRampToValueAtTime(0.01, now + 0.06);
    osc.start(now);
    osc.stop(now + 0.06);
  }
}

function shuffleArray(list) {
  const copy = list.slice();
  for (let i = copy.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [copy[i], copy[j]] = [copy[j], copy[i]];
  }
  return copy;
}

let soundEnabled = true;
let score = 0;
let phase = 1;
let lives = 3;
let isTransitioning = false;
let nextPhaseTimer = null;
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

const COLS = 7;
const ROWS = 5;
let gridState = Array(ROWS).fill(null).map(() => Array(COLS).fill(false));
let selectedShape = null;

const basePhases = [
  {
    targetPerimeter: 12,
    targetShape: 'Quadrado',
    options: ['Quadrado', 'Retângulo', 'Triângulo'],
    text: "Construa um Quadrado (mesma quantidade de linhas e colunas) com perímetro de 12 metros!"
  },
  {
    targetPerimeter: 14,
    targetShape: 'Retângulo',
    options: ['Quadrado', 'Retângulo', 'Trapézio'],
    text: "Construa um Retângulo com perímetro igual a 14 metros!"
  },
  {
    targetPerimeter: 16,
    targetShape: 'Quadrado',
    options: ['Quadrado', 'Retângulo', 'Losango'],
    text: "Construa um Quadrado (mesma quantidade de linhas e colunas) com perímetro de 16 metros!"
  },
  {
    targetPerimeter: 10,
    targetShape: 'Retângulo',
    options: ['Retângulo', 'Quadrado', 'Paralelogramo'],
    text: "Desafio Final: construa um Retângulo com perímetro de 10 metros!"
  }
];

let activePhases = shuffleArray(basePhases);

function speak(text) {
  if (!soundEnabled || !('speechSynthesis' in window)) return;
  window.speechSynthesis.cancel();
  window.speechSynthesis.resume?.();
  setTimeout(() => {
    const msg = new SpeechSynthesisUtterance(text);
    msg.lang = 'pt-BR';
    msg.rate = 0.98;
    msg.pitch = 1.05;
    const voices = window.speechSynthesis.getVoices();
    const brVoice = voices.find(v => v.lang.toLowerCase().includes('pt-br') && v.name.includes('Google'))
                 || voices.find(v => v.lang.toLowerCase().includes('pt-br'));
    if (brVoice) msg.voice = brVoice;
    window.speechSynthesis.speak(msg);
  }, 50);
}

function speakClip(text) {
  const el = document.getElementById('clip-text');
  if (el) el.textContent = text;
  speak(text);
}

function updateHUD() {
  document.getElementById('score-val').textContent = score;
  document.getElementById('phase-val').textContent = phase;
  const hearts = document.querySelectorAll('.heart-icon');
  hearts.forEach((h, idx) => {
    h.classList.toggle('lost', idx >= lives);
  });
}

function calculatePerimeter() {
  let perimeter = 0;
  for (let r = 0; r < ROWS; r++) {
    for (let c = 0; c < COLS; c++) {
      if (gridState[r][c]) {
        if (r === 0 || !gridState[r - 1][c]) perimeter++;
        if (r === ROWS - 1 || !gridState[r + 1][c]) perimeter++;
        if (c === 0 || !gridState[r][c - 1]) perimeter++;
        if (c === COLS - 1 || !gridState[r][c + 1]) perimeter++;
      }
    }
  }
  return perimeter;
}

function getFormedShape() {
  let minR = ROWS;
  let maxR = -1;
  let minC = COLS;
  let maxC = -1;
  let activeCount = 0;

  for (let r = 0; r < ROWS; r++) {
    for (let c = 0; c < COLS; c++) {
      if (gridState[r][c]) {
        activeCount++;
        if (r < minR) minR = r;
        if (r > maxR) maxR = r;
        if (c < minC) minC = c;
        if (c > maxC) maxC = c;
      }
    }
  }

  if (activeCount === 0) return null;

  const heightCells = maxR - minR + 1;
  const widthCells = maxC - minC + 1;

  if (heightCells * widthCells !== activeCount) return 'Irregular';

  if (heightCells === widthCells) return 'Quadrado';
  return 'Retângulo';
}

function updateGridUI() {
  const container = document.getElementById('grid-container');
  container.innerHTML = '';
  for (let r = 0; r < ROWS; r++) {
    for (let c = 0; c < COLS; c++) {
      const cell = document.createElement('div');
      cell.className = `grid-cell ${gridState[r][c] ? 'active' : ''}`;
      cell.onclick = () => {
        if (isTransitioning) return;
        playSound('click');
        gridState[r][c] = !gridState[r][c];
        updateGridUI();
      };
      container.appendChild(cell);
    }
  }
  document.getElementById('current-perim').textContent = calculatePerimeter();
}

function loadPhase() {
  isTransitioning = false;
  const current = activePhases[phase - 1];
  gridState = Array(ROWS).fill(null).map(() => Array(COLS).fill(false));
  selectedShape = null;

  document.getElementById('target-perim').textContent = current.targetPerimeter;
  document.getElementById('target-desc').textContent = current.text;
  speakClip(current.text);

  const optionsContainer = document.getElementById('shape-options');
  optionsContainer.innerHTML = '';
  shuffleArray(current.options).forEach(opt => {
    const btn = document.createElement('button');
    btn.className = 'shape-btn';
    btn.textContent = opt;
    btn.onclick = () => {
      if (isTransitioning) return;
      playSound('click');
      document.querySelectorAll('.shape-btn').forEach(b => b.classList.remove('selected'));
      btn.classList.add('selected');
      selectedShape = opt;
    };
    optionsContainer.appendChild(btn);
  });

  updateGridUI();
  updateHUD();
}

function restartGame() {
  if (nextPhaseTimer) {
    clearTimeout(nextPhaseTimer);
    nextPhaseTimer = null;
  }
  score = 0;
  phase = 1;
  lives = 3;
  isTransitioning = false;
  activePhases = shuffleArray(basePhases);
  document.getElementById('end-overlay').classList.add('hidden');
  loadPhase();
}

document.getElementById('btn-reset-grid').onclick = () => {
  if (isTransitioning) return;
  playSound('click');
  gridState = Array(ROWS).fill(null).map(() => Array(COLS).fill(false));
  updateGridUI();
};

document.getElementById('btn-check').onclick = () => {
  if (isTransitioning) return;
  const currentPerim = calculatePerimeter();
  const formedShape = getFormedShape();
  const currentConfig = activePhases[phase - 1];

  if (!selectedShape) {
    playSound('wrong');
    speakClip("Escolha primeiro qual figura você formou na malha!");
    return;
  }

  if (
    currentPerim === currentConfig.targetPerimeter &&
    selectedShape === currentConfig.targetShape &&
    formedShape === currentConfig.targetShape
  ) {
    isTransitioning = true;
    playSound('correct');
    score += 100;
    updateHUD();
    window.LudikoGame?.correct();
    if (phase < activePhases.length) {
      phase++;
      speakClip("Excelente! Perímetro e figura corretos!");
      nextPhaseTimer = setTimeout(loadPhase, 1400);
    } else {
      endGame(true);
    }
  } else {
    playSound('wrong');
    lives = Math.max(0, lives - 1);
    window.LudikoGame?.wrong();
    updateHUD();
    if (lives <= 0) {
      isTransitioning = true;
      endGame(false);
    } else if (formedShape !== currentConfig.targetShape && currentConfig.targetShape === 'Quadrado') {
      speakClip("Para formar um Quadrado na malha, marque a mesma quantidade de linhas e colunas (como 3x3 ou 4x4)!");
    } else {
      speakClip("Ainda não está certo! Confira o perímetro calculado, o formato na malha e o nome da figura.");
    }
  }
};

document.getElementById('btn-sound').onclick = () => {
  soundEnabled = !soundEnabled;
  document.getElementById('btn-sound').style.opacity = soundEnabled ? '1' : '0.45';
  if (!soundEnabled && 'speechSynthesis' in window) {
    window.speechSynthesis.cancel();
  } else if (soundEnabled) {
    const currentText = document.getElementById('clip-text').textContent;
    speakClip(currentText);
  }
};

document.getElementById('clip-mascot').onclick = () => {
  const currentText = document.getElementById('clip-text').textContent;
  speakClip(currentText);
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
  document.getElementById('modal-msg').textContent = win
    ? "Você concluiu todas as construções com perfeição!"
    : "Suas vidas acabaram. Tente novamente!";
  document.getElementById('final-score').textContent = score;
  overlay.classList.remove('hidden');
  speakClip(win ? "Parabéns! Você concluiu todas as construções!" : "Fim de jogo. Clique em reiniciar para tentar novamente!");
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', loadPhase);
} else {
  loadPhase();
}
