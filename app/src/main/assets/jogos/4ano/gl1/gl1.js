document.addEventListener('DOMContentLoaded', () => {
  const gamePhases = [
    {
      rule: "Ortografia: R ou RR (som forte e som brando)",
      clipIntro: "Arraste as letras para completar a palavra! Lembre-se: RR só se usa entre vogais para som forte.",
      questions: [
        { textBefore: "O ca", textAfter: "o é muito veloz na estrada.", correct: "rr", options: ["r", "rr"] },
        { textBefore: "A ca", textAfter: "a da maçã é bem vermelhinha.", correct: "r", options: ["r", "rr"] },
        { textBefore: "O me", textAfter: "ino jogou bola no parque.", correct: "r", options: ["r", "rr"] }
      ]
    },
    {
      rule: "Ortografia: S, SS ou Z",
      clipIntro: "Cuidado com o som do S! SS fica entre vogais com som de \"S\". Já o Z tem som próprio.",
      questions: [
        { textBefore: "A pa", textAfter: "agem secreta foi descoberta.", correct: "ss", options: ["s", "ss", "z"] },
        { textBefore: "A me", textAfter: "a da sala está limpa.", correct: "s", options: ["s", "ss", "z"] },
        { textBefore: "O a", textAfter: "eite de oliva é muito saudável.", correct: "z", options: ["s", "ss", "z"] }
      ]
    },
    {
      rule: "Ortografia: L ou U no final da sílaba",
      clipIntro: "Atenção ao L e ao U! Ações no passado costumam terminar em U. Palavras como Brasil usam L.",
      questions: [
        { textBefore: "O papagai", textAfter: " voou para a árvore alta.", correct: "u", options: ["l", "u"] },
        { textBefore: "O algodão-doce de a", textAfter: "godão é bem fofinho.", correct: "l", options: ["l", "u"] },
        { textBefore: "Ele trope", textAfter: "ou e levantou rápido.", correct: "u", options: ["l", "u"] }
      ]
    },
    {
      rule: "Ortografia: ÃO ou AM (futuro e passado)",
      clipIntro: "Regra de ouro: AM indica passado (já aconteceu) e ÃO indica futuro (vai acontecer)!",
      questions: [
        { textBefore: "Ontem os alunos cant", textAfter: " na apresentação.", correct: "am", options: ["am", "ão"] },
        { textBefore: "Amanhã os atletas correr", textAfter: " na maratona.", correct: "ão", options: ["am", "ão"] },
        { textBefore: "Eles já comer", textAfter: " todo o bolo do aniversário.", correct: "am", options: ["am", "ão"] }
      ]
    }
  ];

  let currentPhaseIdx = 0;
  let currentQuestionIdx = 0;
  let score = 0;
  let lives = 3;
  let soundEnabled = true;
  let isTransitioning = false;
  let nextStepTimer = null;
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
  const ruleTitle = document.getElementById('rule-title');
  const sentenceContainer = document.getElementById('sentence-container');
  const optionsContainer = document.getElementById('options-container');
  const clipText = document.getElementById('clip-text');
  const clipMascot = document.getElementById('clip-mascot');
  const endOverlay = document.getElementById('end-overlay');
  const modalTitle = document.getElementById('modal-title');
  const modalMessage = document.getElementById('modal-message');
  const finalScore = document.getElementById('final-score');
  const btnHome = document.getElementById('btn-home');
  const btnSound = document.getElementById('btn-sound');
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
    } else if (type === 'pop') {
      osc.type = 'sine';
      osc.frequency.setValueAtTime(420, now);
      osc.frequency.exponentialRampToValueAtTime(760, now + 0.08);
      gain.gain.setValueAtTime(0.15, now);
      gain.gain.exponentialRampToValueAtTime(0.01, now + 0.08);
      osc.start(now);
      osc.stop(now + 0.08);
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

  function loadQuestion() {
    isTransitioning = false;
    const currentPhase = gamePhases[currentPhaseIdx];
    const q = currentPhase.questions[currentQuestionIdx];

    phaseIndicator.textContent = `Fase ${currentPhaseIdx + 1}/${gamePhases.length}`;
    ruleTitle.textContent = currentPhase.rule;
    sentenceContainer.innerHTML = `<span>${q.textBefore}</span><div class="drop-target" id="target-zone" data-correct="${q.correct}"></div><span>${q.textAfter}</span>`;
    optionsContainer.innerHTML = '';

    q.options.forEach(opt => {
      const bubble = document.createElement('button');
      bubble.type = 'button';
      bubble.className = 'draggable-bubble';
      bubble.textContent = opt;
      bubble.setAttribute('draggable', 'true');
      bubble.dataset.val = opt;
      setupDragAndDrop(bubble);
      optionsContainer.appendChild(bubble);
    });

    if (currentQuestionIdx === 0) updateClipSpeech(currentPhase.clipIntro);
  }

  function setupDragAndDrop(element) {
    element.addEventListener('click', () => {
      if (isTransitioning) return;
      playSound('pop');
      validateAnswer(element.dataset.val);
    });

    element.addEventListener('dragstart', (e) => {
      if (isTransitioning) {
        e.preventDefault();
        return;
      }
      e.dataTransfer.setData('text/plain', element.dataset.val);
      element.classList.add('dragging');
      playSound('pop');
    });

    element.addEventListener('dragend', () => element.classList.remove('dragging'));

    let activeTouch = false;
    let clone = null;

    element.addEventListener('pointerdown', (e) => {
      if (e.pointerType === 'mouse' || isTransitioning) return;
      activeTouch = true;
      playSound('pop');
      clone = element.cloneNode(true);
      clone.style.position = 'fixed';
      clone.style.pointerEvents = 'none';
      clone.style.opacity = '0.85';
      clone.style.zIndex = '1000';
      clone.style.left = `${e.clientX - 40}px`;
      clone.style.top = `${e.clientY - 25}px`;
      document.body.appendChild(clone);
    });

    window.addEventListener('pointermove', (e) => {
      if (!activeTouch || !clone) return;
      clone.style.left = `${e.clientX - 40}px`;
      clone.style.top = `${e.clientY - 25}px`;
      const target = document.getElementById('target-zone');
      if (!target) return;
      const rect = target.getBoundingClientRect();
      target.classList.toggle('hovered', e.clientX >= rect.left && e.clientX <= rect.right && e.clientY >= rect.top && e.clientY <= rect.bottom);
    });

    window.addEventListener('pointercancel', () => {
      activeTouch = false;
      if (clone) {
        clone.remove();
        clone = null;
      }
      const target = document.getElementById('target-zone');
      if (target) target.classList.remove('hovered');
    });

    window.addEventListener('pointerup', (e) => {
      if (!activeTouch) return;
      activeTouch = false;
      if (clone) {
        clone.remove();
        clone = null;
      }
      const target = document.getElementById('target-zone');
      if (target) {
        target.classList.remove('hovered');
        const rect = target.getBoundingClientRect();
        if (e.clientX >= rect.left && e.clientX <= rect.right && e.clientY >= rect.top && e.clientY <= rect.bottom) {
          validateAnswer(element.dataset.val);
        }
      }
    });
  }

  document.addEventListener('dragover', (e) => e.preventDefault());
  document.addEventListener('drop', (e) => {
    e.preventDefault();
    if (isTransitioning) return;
    const target = e.target.closest('#target-zone');
    if (target) validateAnswer(e.dataTransfer.getData('text/plain'));
  });

  function validateAnswer(selectedVal) {
    if (isTransitioning) return;
    const target = document.getElementById('target-zone');
    if (!target) return;
    if (selectedVal === target.dataset.correct) {
      isTransitioning = true;
      playSound('correct');
      score += 100;
      window.LudikoGame?.correct();
      scoreVal.textContent = score;
      target.classList.add('filled');
      target.textContent = selectedVal;
      updateClipSpeech("Excelente! Você acertou a grafia perfeita!");
      nextStepTimer = setTimeout(() => {
        currentQuestionIdx++;
        if (currentQuestionIdx >= gamePhases[currentPhaseIdx].questions.length) {
          currentPhaseIdx++;
          currentQuestionIdx = 0;
        }
        if (currentPhaseIdx >= gamePhases.length) endGame(true);
        else loadQuestion();
      }, 1200);
    } else {
      playSound('wrong');
      lives = Math.max(0, lives - 1);
      window.LudikoGame?.wrong();
      updateLivesDisplay();
      if (lives <= 0) {
        isTransitioning = true;
        endGame(false);
      } else {
        updateClipSpeech("Ops! Essa não é a letra certa. Tente novamente!");
      }
    }
  }

  function updateLivesDisplay() {
    const hearts = livesContainer.querySelectorAll('.heart-icon');
    hearts.forEach((h, idx) => h.classList.toggle('lost', idx >= lives));
  }

  function endGame(victory) {
    if (gameEnded) return;
    gameEnded = true;
    isTransitioning = true;
    window.LudikoGame?.finish(Boolean(victory), Math.max(0, lives));
    finalScore.textContent = score;
    if (victory) {
      modalTitle.textContent = "🎉 Você Venceu!";
      modalMessage.textContent = "Fantástico! Você domina a ortografia do 4º ano!";
      updateClipSpeech("Parabéns! Você completou toda a Oficina das Letras Gêmeas!");
    } else {
      modalTitle.textContent = "Que Pena!";
      modalMessage.textContent = "Suas vidas acabaram, mas você pode tentar de novo!";
      updateClipSpeech("Não desista! Clique em reiniciar para praticar mais.");
    }
    endOverlay.classList.remove('hidden');
  }

  function restartGame() {
    if (nextStepTimer) {
      clearTimeout(nextStepTimer);
      nextStepTimer = null;
    }
    score = 0;
    lives = 3;
    currentPhaseIdx = 0;
    currentQuestionIdx = 0;
    isTransitioning = false;
    scoreVal.textContent = '0';
    updateLivesDisplay();
    endOverlay.classList.add('hidden');
    loadQuestion();
  }

  btnSound.addEventListener('click', () => {
    soundEnabled = !soundEnabled;
    btnSound.style.opacity = soundEnabled ? '1' : '0.45';
    if (!soundEnabled && 'speechSynthesis' in window) window.speechSynthesis.cancel();
    else if (soundEnabled) speakClip(clipText.textContent);
  });

  btnHome.addEventListener('click', leaveGame);

  btnPopupHome.addEventListener('click', leaveGame);

  btnRestart.addEventListener('click', () => location.reload());
  clipMascot.addEventListener('click', () => speakClip(clipText.textContent));
  loadQuestion();
});
