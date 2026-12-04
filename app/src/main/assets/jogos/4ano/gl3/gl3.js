document.addEventListener('DOMContentLoaded', () => {
  const phases = [
    {
      title: "Fase 1: Tempos Verbais de Ação",
      prompt: "Selecione o tempo \"Ontem\" e encaixe a forma correta do verbo CANTAR:",
      requiresTime: true,
      requiredTime: "past",
      options: [
        { text: "cantou", time: "past", correct: true },
        { text: "canta", time: "present", correct: false },
        { text: "cantará", time: "future", correct: false }
      ],
      clipIntro: "Ajuste o botão superior para Ontem (Passado) e escolha o verbo adequado!"
    },
    {
      title: "Fase 2: Substantivos Coletivos (Aves)",
      prompt: "Qual é o substantivo coletivo de um grupo de pássaros voando juntos?",
      requiresTime: false,
      requiredTime: null,
      options: [
        { text: "Bando", correct: true },
        { text: "Enxame", correct: false },
        { text: "Alcateia", correct: false }
      ],
      clipIntro: "Substantivos coletivos não têm tempo verbal! Escolha a palavra que indica um grupo de aves."
    },
    {
      title: "Fase 3: Verbos no Futuro",
      prompt: "Selecione o tempo \"Amanhã\" e encaixe o verbo que indica o que vai acontecer:",
      requiresTime: true,
      requiredTime: "future",
      options: [
        { text: "viajaram", time: "past", correct: false },
        { text: "viajam", time: "present", correct: false },
        { text: "viajarão", time: "future", correct: true }
      ],
      clipIntro: "Coloque a máquina no Futuro! Lembre-se: futuro com \"ão\"!"
    },
    {
      title: "Fase 4: Substantivos Coletivos (Peixes)",
      prompt: "Como chamamos um grande grupo de peixes nadando juntos?",
      requiresTime: false,
      requiredTime: null,
      options: [
        { text: "Cardume", correct: true },
        { text: "Rebanho", correct: false },
        { text: "Arquipélago", correct: false }
      ],
      clipIntro: "Substantivos coletivos não têm tempo verbal! Escolha o coletivo de peixes para selar a cápsula."
    }
  ];

  let currentPhaseIdx = 0;
  let selectedTime = "present";
  let score = 0;
  let lives = 3;
  let soundEnabled = true;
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

  const scoreVal = document.getElementById('score-val');
  const phaseIndicator = document.getElementById('phase-indicator');
  const livesContainer = document.getElementById('lives-container');
  const phaseTitle = document.getElementById('phase-title');
  const challengePrompt = document.getElementById('challenge-prompt');
  const capsuleSlot = document.getElementById('capsule-slot');
  const cardsContainer = document.getElementById('cards-container');
  const timeSelector = document.querySelector('.time-selector');
  const timeTabs = document.querySelectorAll('.time-tab');
  const clipText = document.getElementById('clip-text');
  const clipMascot = document.getElementById('clip-mascot');
  const btnHome = document.getElementById('btn-home');
  const btnSound = document.getElementById('btn-sound');
  const endOverlay = document.getElementById('end-overlay');
  const modalTitle = document.getElementById('modal-title');
  const modalMessage = document.getElementById('modal-message');
  const finalScore = document.getElementById('final-score');
  const btnRestart = document.getElementById('btn-popup-restart');
  const btnPopupHome = document.getElementById('btn-popup-home');

  const AudioCtx = window.AudioContext || window.webkitAudioContext;
  let audioCtx = null;

  function initAudio() {
    if (!audioCtx && AudioCtx) audioCtx = new AudioCtx();
  }

  function playSound(type) {
    if (!soundEnabled) return;
    initAudio();
    if (!audioCtx) return;
    if (audioCtx.state === 'suspended') audioCtx.resume();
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
      osc.frequency.linearRampToValueAtTime(140, now + 0.25);
      gain.gain.setValueAtTime(0.2, now);
      gain.gain.exponentialRampToValueAtTime(0.01, now + 0.3);
      osc.start(now);
      osc.stop(now + 0.3);
    } else if (type === 'click') {
      osc.type = 'sine';
      osc.frequency.setValueAtTime(450, now);
      gain.gain.setValueAtTime(0.12, now);
      gain.gain.exponentialRampToValueAtTime(0.01, now + 0.05);
      osc.start(now);
      osc.stop(now + 0.05);
    }
  }

  function speakClip(text) {
    if (!soundEnabled || !('speechSynthesis' in window)) return;
    window.speechSynthesis.cancel();
    window.speechSynthesis.resume?.();
    setTimeout(() => {
      const utterance = new SpeechSynthesisUtterance(text);
      utterance.lang = 'pt-BR';
      utterance.rate = 0.98;
      utterance.pitch = 1.05;
      const voices = window.speechSynthesis.getVoices();
      const brVoice = voices.find(v => v.lang.toLowerCase().includes('pt-br') && v.name.includes('Google'))
                   || voices.find(v => v.lang.toLowerCase().includes('pt-br'));
      if (brVoice) utterance.voice = brVoice;
      window.speechSynthesis.speak(utterance);
    }, 50);
  }

  function updateClipSpeech(text) {
    clipText.textContent = text;
    speakClip(text);
  }

  timeTabs.forEach(tab => {
    tab.addEventListener('click', () => {
      if (isTransitioning) return;
      playSound('click');
      timeTabs.forEach(t => t.classList.remove('active'));
      tab.classList.add('active');
      selectedTime = tab.dataset.time;
    });
  });

  function syncTimeSelector(phase) {
    if (!timeSelector) return;
    const showSelector = Boolean(phase.requiresTime);
    timeSelector.classList.toggle('hidden', !showSelector);
    timeTabs.forEach(tab => {
      tab.disabled = !showSelector;
    });
  }

  function loadPhase() {
    isTransitioning = false;
    const phase = phases[currentPhaseIdx];
    phaseIndicator.textContent = `Fase ${currentPhaseIdx + 1}/${phases.length}`;
    phaseTitle.textContent = phase.title;
    challengePrompt.textContent = phase.prompt;
    syncTimeSelector(phase);

    capsuleSlot.classList.remove('filled');
    capsuleSlot.innerHTML = '<span class="slot-placeholder">Encaixe a resposta correta aqui</span>';
    cardsContainer.innerHTML = '';

    phase.options.forEach(opt => {
      const card = document.createElement('button');
      card.type = 'button';
      card.className = 'word-card';
      card.textContent = opt.text;
      card.addEventListener('click', () => validateChoice(opt));
      cardsContainer.appendChild(card);
    });

    updateClipSpeech(phase.clipIntro);
  }

  function updateLivesDisplay() {
    const hearts = livesContainer.querySelectorAll('.heart-icon');
    hearts.forEach((heart, idx) => {
      if (idx >= lives) {
        heart.classList.add('lost');
      } else {
        heart.classList.remove('lost');
      }
    });
  }

  function handleWrongAnswer(message) {
    playSound('wrong');
    lives = Math.max(0, lives - 1);
    window.LudikoGame?.wrong();
    updateLivesDisplay();

    if (lives <= 0) {
      isTransitioning = true;
      endGame(false);
    } else {
      updateClipSpeech(message || `Ops! Restam ${lives} ${lives === 1 ? 'vida' : 'vidas'}. Tente novamente!`);
    }
  }

  function validateChoice(option) {
    if (isTransitioning) return;
    const phase = phases[currentPhaseIdx];

    if (phase.requiresTime && selectedTime !== phase.requiredTime) {
      handleWrongAnswer("Ajuste primeiro a máquina do tempo no botão correto lá no topo!");
      return;
    }

    if (option.correct) {
      isTransitioning = true;
      playSound('correct');
      score += 100;
      window.LudikoGame?.correct();
      scoreVal.textContent = score;
      capsuleSlot.classList.add('filled');
      capsuleSlot.innerHTML = `<strong style="font-size:1.35rem; color:var(--mint-ok);">${option.text}</strong>`;
      updateClipSpeech("Excelente! Você encaixou o cartão correto!");

      nextPhaseTimer = setTimeout(() => {
        currentPhaseIdx++;
        if (currentPhaseIdx >= phases.length) {
          endGame(true);
        } else {
          loadPhase();
        }
      }, 1400);
    } else {
      handleWrongAnswer("Essa opção não combina com o desafio! Tente novamente.");
    }
  }

  function endGame(victory) {
    if (gameEnded) return;
    gameEnded = true;
    isTransitioning = true;
    window.LudikoGame?.finish(Boolean(victory), Math.max(0, lives));
    finalScore.textContent = score;
    if (victory) {
      modalTitle.textContent = "🚀 Viagem Completa!";
      modalMessage.textContent = "Você é um especialista em Tempos Verbais e Coletivos!";
      updateClipSpeech("Fantástico! A Cápsula do Tempo foi concluída com sucesso!");
    } else {
      modalTitle.textContent = "Cápsula Bloqueada!";
      modalMessage.textContent = "Suas vidas acabaram, mas você pode tentar novamente!";
      updateClipSpeech("Não desista! Clique em reiniciar para jogar outra vez.");
    }
    endOverlay.classList.remove('hidden');
  }

  function restartGame() {
    if (nextPhaseTimer) {
      clearTimeout(nextPhaseTimer);
      nextPhaseTimer = null;
    }
    score = 0;
    lives = 3;
    currentPhaseIdx = 0;
    selectedTime = "present";
    isTransitioning = false;
    timeTabs.forEach(t => t.classList.remove('active'));
    const presentTab = document.querySelector('[data-time="present"]');
    if (presentTab) presentTab.classList.add('active');
    scoreVal.textContent = '0';
    updateLivesDisplay();
    endOverlay.classList.add('hidden');
    loadPhase();
  }

  btnSound.addEventListener('click', () => {
    soundEnabled = !soundEnabled;
    btnSound.style.opacity = soundEnabled ? '1' : '0.45';
    if (!soundEnabled && 'speechSynthesis' in window) {
      window.speechSynthesis.cancel();
    } else if (soundEnabled) {
      speakClip(clipText.textContent);
    }
  });

  btnHome.addEventListener('click', leaveGame);

  btnPopupHome.addEventListener('click', leaveGame);

  btnRestart.addEventListener('click', () => location.reload());

  clipMascot.addEventListener('click', () => {
    speakClip(clipText.textContent);
  });

  loadPhase();
});
