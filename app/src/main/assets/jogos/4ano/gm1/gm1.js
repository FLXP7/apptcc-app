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
    target: 1.00,
    text: "Preciso de 1 real inteiro combinando frações de 1/2 e moedas!",
    items: [
      { type: 'frac', label: '1/2 kg', val: 0.50, sub: 'Metade (0,50)' },
      { type: 'coin', label: 'R$ 0,50', val: 0.50, sub: 'Moeda' },
      { type: 'coin', label: 'R$ 0,25', val: 0.25, sub: 'Moeda' },
      { type: 'frac', label: '1/4 kg', val: 0.25, sub: 'Quarto (0,25)' }
    ]
  },
  {
    target: 1.50,
    text: "Monte R$ 1,50 usando frações de 1/2 e moedas de R$ 0,50!",
    items: [
      { type: 'frac', label: '1/2 kg', val: 0.50, sub: 'Metade (0,50)' },
      { type: 'coin', label: 'R$ 0,50', val: 0.50, sub: 'Moeda' },
      { type: 'coin', label: 'R$ 1,00', val: 1.00, sub: 'Moeda' },
      { type: 'frac', label: '1/10 kg', val: 0.10, sub: 'Décimo (0,10)' }
    ]
  },
  {
    target: 0.75,
    text: "Combine frações ou moedas para totalizar R$ 0,75!",
    items: [
      { type: 'frac', label: '1/2 kg', val: 0.50, sub: '0,50' },
      { type: 'frac', label: '1/4 kg', val: 0.25, sub: '0,25' },
      { type: 'coin', label: 'R$ 0,10', val: 0.10, sub: 'Moeda' },
      { type: 'coin', label: 'R$ 0,25', val: 0.25, sub: 'Moeda' }
    ]
  },
  {
    target: 2.00,
    text: "Desafio Final: Monte R$ 2,00 na balança!",
    items: [
      { type: 'coin', label: 'R$ 1,00', val: 1.00, sub: 'Moeda' },
      { type: 'frac', label: '1/2 kg', val: 0.50, sub: '0,50' },
      { type: 'frac', label: '1/4 kg', val: 0.25, sub: '0,25' },
      { type: 'coin', label: 'R$ 0,50', val: 0.50, sub: 'Moeda' }
    ]
  }
];

let selectedTray = [];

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

function updateHUD() {
  document.getElementById('score-val').textContent = score;
  document.getElementById('phase-val').textContent = phase;
  const hearts = document.querySelectorAll('.heart-icon');
  hearts.forEach((h, idx) => {
    if (idx >= lives) h.classList.add('lost');
    else h.classList.remove('lost');
  });
}

function speakClip(text) {
  document.getElementById('clip-text').textContent = text;
  speak(text);
}

function loadPhase() {
  isTransitioning = false;
  const current = phases[phase - 1];
  document.getElementById('target-value').textContent = `R$ ${current.target.toFixed(2).replace('.', ',')}`;
  document.getElementById('order-text').textContent = current.text;
  speakClip(current.text);

  selectedTray = [];
  updateScale();

  const grid = document.getElementById('items-grid');
  grid.innerHTML = '';
  current.items.forEach((item) => {
    const card = document.createElement('div');
    card.className = 'item-card';
    card.innerHTML = `<span class="item-val">${item.label}</span><span class="item-sub">${item.sub}</span>`;
    card.onclick = () => {
      playSound('click');
      selectedTray.push(item);
      updateScale();
    };
    grid.appendChild(card);
  });

  updateHUD();
}

function updateScale() {
  const tray = document.getElementById('scale-tray');
  tray.innerHTML = '';
  if (selectedTray.length === 0) {
    tray.innerHTML = '<span class="tray-placeholder">Arraste ou clique nos itens abaixo para colocar na balança</span>';
  } else {
    selectedTray.forEach((item, index) => {
      const chip = document.createElement('div');
      chip.className = 'item-card';
      chip.style.padding = '6px 12px';
      chip.style.margin = '0';
      chip.innerHTML = `<span class="item-val" style="font-size:14px">${item.label}</span>`;
      chip.onclick = () => {
        playSound('click');
        selectedTray.splice(index, 1);
        updateScale();
      };
      tray.appendChild(chip);
    });
  }

  const total = selectedTray.reduce((acc, cur) => acc + cur.val, 0);
  document.getElementById('current-total').textContent = `Atual: R$ ${total.toFixed(2).replace('.', ',')}`;
}

document.getElementById('btn-clear').onclick = () => {
  playSound('click');
  selectedTray = [];
  updateScale();
};

document.getElementById('btn-confirm').onclick = () => {
  if (isTransitioning || gameEnded) return;
  const total = selectedTray.reduce((acc, cur) => acc + cur.val, 0);
  const target = phases[phase - 1].target;

  if (Math.abs(total - target) < 0.01) {
    isTransitioning = true;
    playSound('correct');
    score += 100;
    updateHUD();
    window.LudikoGame?.correct();
    if (phase < phases.length) {
      phase++;
      speakClip("Muito bem! Pedido correto. Vamos para o próximo!");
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
      speakClip("Ops! O valor total na balança não está correto. Tente novamente!");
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
  document.getElementById('modal-msg').textContent = win ? "Você concluiu todos os pedidos da feira com sucesso!" : "Suas vidas acabaram. Tente novamente!";
  document.getElementById('final-score').textContent = score;
  overlay.classList.remove('hidden');
  speak(win ? "Parabéns! Você concluiu todos os pedidos!" : "Fim de jogo. Tente novamente!");
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', loadPhase);
} else {
  loadPhase();
}
