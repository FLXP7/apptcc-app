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

const cols = ['A', 'B', 'C', 'D', 'E'];
const rows = [4, 3, 2, 1];

const phases = [
  {
    chartData: { A: 2, B: 4, C: 1, D: 3, E: 2 },
    targetCoord: 'B4',
    text: "Qual a coordenada da ilha com o maior número de baús (4 baús)?"
  },
  {
    chartData: { A: 3, B: 1, C: 4, D: 2, E: 3 },
    targetCoord: 'C4',
    text: "Encontre a coordenada da ilha que possui exatamente 4 baús!"
  },
  {
    chartData: { A: 1, B: 2, C: 3, D: 1, E: 4 },
    targetCoord: 'A1',
    text: "Qual a coordenada da Ilha A sabendo que ela possui 1 baú?"
  },
  {
    chartData: { A: 4, B: 3, C: 2, D: 4, E: 1 },
    targetCoord: 'D4',
    text: "Desafio Final: Qual a coordenada da Ilha D que tem 4 baús?"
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

function drawChart(data) {
  const canvas = document.getElementById('bar-chart');
  const ctx = canvas ? canvas.getContext('2d') : null;
  if (!ctx) return;
  ctx.clearRect(0, 0, canvas.width, canvas.height);

  const padding = 30;
  const chartWidth = canvas.width - padding * 2;
  const chartHeight = canvas.height - padding * 2;
  const barWidth = chartWidth / cols.length - 15;

  ctx.strokeStyle = '#2d264b';
  ctx.lineWidth = 2;
  ctx.beginPath();
  ctx.moveTo(padding, padding);
  ctx.lineTo(padding, canvas.height - padding);
  ctx.lineTo(canvas.width - padding, canvas.height - padding);
  ctx.stroke();

  ctx.fillStyle = '#2d264b';
  ctx.font = 'bold 12px "Baloo 2"';
  ctx.textAlign = 'right';
  for (let i = 1; i <= 4; i++) {
    const y = canvas.height - padding - (i * (chartHeight / 4));
    ctx.fillText(i.toString(), padding - 8, y + 4);
    ctx.beginPath();
    ctx.strokeStyle = '#e0e0e0';
    ctx.moveTo(padding, y);
    ctx.lineTo(canvas.width - padding, y);
    ctx.stroke();
  }

  cols.forEach((col, idx) => {
    const val = data[col];
    const h = val * (chartHeight / 4);
    const x = padding + idx * (chartWidth / cols.length) + 10;
    const y = canvas.height - padding - h;

    ctx.fillStyle = '#6c3ce9';
    ctx.fillRect(x, y, barWidth, h);
    ctx.strokeStyle = '#2d264b';
    ctx.lineWidth = 2;
    ctx.strokeRect(x, y, barWidth, h);

    ctx.fillStyle = '#2d264b';
    ctx.font = 'bold 14px "Baloo 2"';
    ctx.textAlign = 'center';
    ctx.fillText(col, x + barWidth / 2, canvas.height - padding + 18);
  });
}

function loadPhase() {
  isTransitioning = false;
  const current = phases[phase - 1];
  document.getElementById('question-text').textContent = current.text;
  speakClip(current.text);

  drawChart(current.chartData);

  const grid = document.getElementById('coords-grid');
  grid.innerHTML = '';

  rows.forEach(r => {
    cols.forEach(c => {
      const coord = `${c}${r}`;
      const btn = document.createElement('button');
      btn.className = 'coord-btn';
      btn.textContent = coord;
      btn.onclick = () => checkAnswer(coord);
      grid.appendChild(btn);
    });
  });

  updateHUD();
}

function checkAnswer(selectedCoord) {
  if (isTransitioning || gameEnded) return;
  const current = phases[phase - 1];

  if (selectedCoord === current.targetCoord) {
    isTransitioning = true;
    playSound('correct');
    score += 100;
    updateHUD();
    window.LudikoGame?.correct();
    if (phase < phases.length) {
      phase++;
      speakClip("Correto! Você localizou o tesouro!");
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
      speakClip("Ops! Essa não é a coordenada correta. Tente novamente!");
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
  document.getElementById('modal-msg').textContent = win ? "Você encontrou todos os tesouros do mapa!" : "Suas vidas acabaram. Tente novamente!";
  document.getElementById('final-score').textContent = score;
  overlay.classList.remove('hidden');
  speak(win ? "Parabéns! Você encontrou todos os tesouros!" : "Fim de jogo. Tente novamente!");
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', loadPhase);
} else {
  loadPhase();
}
