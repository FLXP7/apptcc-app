document.addEventListener('DOMContentLoaded', () => {
  const phases = [
    {
      title: "Cena 1: O Encontro na Floresta",
      intro: "A Tartaruga desafiou o Coelho! Pontue a introdução da fala e a pergunta.",
      template: [
        { type: "text", content: "A Tartaruga olhou para o Coelho e disse" },
        { type: "slot", answer: ":" },
        { type: "text", content: "<br>" },
        { type: "slot", answer: "—" },
        { type: "text", content: "Você quer fazer uma corrida comigo" },
        { type: "slot", answer: "?" }
      ],
      readText: "A Tartaruga olhou para o Coelho e disse: Você quer fazer uma corrida comigo?"
    },
    {
      title: "Cena 2: A Resposta Rápida",
      intro: "O Coelho achou graça! Use travessão, vírgula e ponto de exclamação.",
      template: [
        { type: "slot", answer: "—" },
        { type: "text", content: "Eu aceito" },
        { type: "slot", answer: "," },
        { type: "text", content: "sua lenta" },
        { type: "slot", answer: "!" }
      ],
      readText: "Eu aceito, sua lenta!"
    },
    {
      title: "Cena 3: A Lista de Compras da Formiga",
      intro: "A Formiga está organizando mantimentos. Pontue a enumeração!",
      template: [
        { type: "text", content: "Na lista de compras havia" },
        { type: "slot", answer: ":" },
        { type: "text", content: "folhas" },
        { type: "slot", answer: "," },
        { type: "text", content: "sementes e frutos" },
        { type: "slot", answer: "." }
      ],
      readText: "Na lista de compras havia: folhas, sementes e frutos."
    },
    {
      title: "Cena 4: A Surpresa Final",
      intro: "A Tartaruga venceu! Complete o diálogo final com entusiasmo!",
      template: [
        { type: "slot", answer: "—" },
        { type: "text", content: "Eu consegui vencer a corrida" },
        { type: "slot", answer: "!" }
      ],
      readText: "Eu consegui vencer a corrida!"
    }
  ];

  let currentPhaseIdx = 0;
  let score = 0;
  let lives = 3;
  let soundEnabled = true;
  let activeSlot = null;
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
  const sceneTitle = document.getElementById('scene-title');
  const dialogueContainer = document.getElementById('dialogue-container');
  const paletteContainer = document.getElementById('palette-container');
  const clipText = document.getElementById('clip-text');
  const clipMascot = document.getElementById('clip-mascot');
  const btnListen = document.getElementById('btn-listen');
  const btnConfirm = document.getElementById('btn-confirm');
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
    } else if (type === 'select') {
      osc.type = 'sine';
      osc.frequency.setValueAtTime(500, now);
      gain.gain.setValueAtTime(0.15, now);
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

  function loadPhase() {
    isTransitioning = false;
    const phase = phases[currentPhaseIdx];
    phaseIndicator.textContent = `Fase ${currentPhaseIdx + 1}/${phases.length}`;
    sceneTitle.textContent = phase.title;
    dialogueContainer.innerHTML = '';
    activeSlot = null;

    let firstSlot = null;
    phase.template.forEach((item, index) => {
      if (item.type === 'text') {
        const span = document.createElement('span');
        span.innerHTML = item.content;
        dialogueContainer.appendChild(span);
      } else if (item.type === 'slot') {
        const slot = document.createElement('button');
        slot.type = 'button';
        slot.className = 'punc-slot';
        slot.dataset.index = index;
        slot.dataset.answer = item.answer;
        slot.setAttribute('aria-label', 'Lacuna de pontuação');
        slot.addEventListener('click', () => selectSlot(slot));
        dialogueContainer.appendChild(slot);
        if (!firstSlot) firstSlot = slot;
      }
    });

    if (firstSlot) {
      activeSlot = firstSlot;
      firstSlot.classList.add('selected');
    }
    updateClipSpeech(phase.intro);
  }

  function selectSlot(slot) {
    if (isTransitioning) return;
    playSound('select');
    const slots = dialogueContainer.querySelectorAll('.punc-slot');
    slots.forEach(s => s.classList.remove('selected'));
    activeSlot = slot;
    slot.classList.add('selected');
  }

  paletteContainer.querySelectorAll('.punc-btn').forEach(btn => {
    btn.addEventListener('click', () => {
      if (isTransitioning) return;
      if (!activeSlot) {
        updateClipSpeech("Clique primeiro em uma caixinha pontilhada no diálogo!");
        return;
      }
      playSound('select');
      const symbol = btn.dataset.symbol;
      activeSlot.textContent = symbol;
      activeSlot.classList.add('filled');

      const slots = Array.from(dialogueContainer.querySelectorAll('.punc-slot'));
      const nextEmpty = slots.find(s => !s.textContent);
      if (nextEmpty) {
        slots.forEach(s => s.classList.remove('selected'));
        activeSlot = nextEmpty;
        nextEmpty.classList.add('selected');
      }
    });
  });

  btnListen.addEventListener('click', () => {
    const phase = phases[currentPhaseIdx];
    speakClip(phase.readText);
  });

  btnConfirm.addEventListener('click', () => {
    if (isTransitioning) return;
    const slots = dialogueContainer.querySelectorAll('.punc-slot');
    let allCorrect = true;
    let allFilled = true;

    slots.forEach(slot => {
      if (!slot.textContent) allFilled = false;
      if (slot.textContent !== slot.dataset.answer) allCorrect = false;
    });

    if (!allFilled) {
      updateClipSpeech("Preencha todas as lacunas de pontuação antes de validar!");
      return;
    }

    if (allCorrect) {
      isTransitioning = true;
      playSound('correct');
      score += 100;
      window.LudikoGame?.correct();
      scoreVal.textContent = score;
      updateClipSpeech("Perfeito! A entonação e a pontuação ficaram excelentes!");

      nextPhaseTimer = setTimeout(() => {
        currentPhaseIdx++;
        if (currentPhaseIdx >= phases.length) {
          endGame(true);
        } else {
          loadPhase();
        }
      }, 1400);
    } else {
      playSound('wrong');
      lives = Math.max(0, lives - 1);
      window.LudikoGame?.wrong();
      updateLivesDisplay();
      if (lives <= 0) {
        isTransitioning = true;
        endGame(false);
      } else {
        updateClipSpeech("Algum sinal está no lugar errado! Ouça o diálogo e tente arrumar.");
      }
    }
  });

  function updateLivesDisplay() {
    const hearts = livesContainer.querySelectorAll('.heart-icon');
    hearts.forEach((h, idx) => {
      h.classList.toggle('lost', idx >= lives);
    });
  }

  function endGame(victory) {
    if (gameEnded) return;
    gameEnded = true;
    isTransitioning = true;
    window.LudikoGame?.finish(Boolean(victory), Math.max(0, lives));
    finalScore.textContent = score;
    if (victory) {
      modalTitle.textContent = "🎉 Você é um Mestre!";
      modalMessage.textContent = "Você domina a pontuação de diálogos e narrativas!";
      updateClipSpeech("Parabéns! Histórias pontuadas com perfeição!");
    } else {
      modalTitle.textContent = "Fim de Jogo!";
      modalMessage.textContent = "Revise a regra dos sinais de pontuação e tente de novo!";
      updateClipSpeech("Não desista! Clique em reiniciar para tentar outra vez.");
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
    isTransitioning = false;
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
