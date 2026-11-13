const originalFinish = LudikoGame.finish.bind(LudikoGame);
LudikoGame.finish = (completed) => originalFinish(completed, lives);
function leaveGame() { LudikoGame.finish(false); LudikoGame.home(); }
document.addEventListener('click', event => {
  if (event.target.closest('#btnHome,#homeBtn,#btn-home')) {
    event.stopImmediatePropagation(); leaveGame();
  }
}, true);

        const levels = [
            {
                id: 1,
                mission: "Monte uma casa com Base de Perímetro = 28m e Teto de 15m!",
                targetRectPerimeter: 28,
                targetTriPerimeter: 15,
                pieces: [
                    { id: "p1", type: "rect", w: 8, h: 6, perimeter: 28, bg: "#ffcc80", label: "8m × 6m" },
                    { id: "p2", type: "rect", w: 5, h: 4, perimeter: 18, bg: "#ffab91", label: "5m × 4m" },
                    { id: "p3", type: "tri", sides: "5m, 5m, 5m", perimeter: 15, bg: "#fff59d", label: "Equilátero\n3× 5m" },
                    { id: "p4", type: "tri", sides: "7m, 7m, 6m", perimeter: 20, bg: "#ce93d8", label: "Isósceles\n7m, 7m, 6m" }
                ],
                hint: "Perímetro é a soma de todos os lados. No retângulo: 8 + 8 + 6 + 6 = 28m. No triângulo: 5 + 5 + 5 = 15m."
            },
            {
                id: 2,
                mission: "Encontre a Base com Perímetro = 36m e o Telhado Isósceles de 26m!",
                targetRectPerimeter: 36,
                targetTriPerimeter: 26,
                pieces: [
                    { id: "p5", type: "rect", w: 10, h: 8, perimeter: 36, bg: "#a5d6a7", label: "10m × 8m" },
                    { id: "p6", type: "rect", w: 7, h: 7, perimeter: 28, bg: "#80cbc4", label: "7m × 7m" },
                    { id: "p7", type: "tri", sides: "10m, 10m, 6m", perimeter: 26, bg: "#ffe082", label: "Isósceles\n10m, 10m, 6m" },
                    { id: "p8", type: "tri", sides: "6m, 6m, 6m", perimeter: 18, bg: "#b39ddb", label: "Equilátero\n3× 6m" }
                ],
                hint: "Para o retângulo de 36m: 2×(10 + 8) = 36m. Para o teto: 10 + 10 + 6 = 26m."
            },
            {
                id: 3,
                mission: "Desafio Final: Base Quadrada com Perímetro = 40m e Teto de 30m!",
                targetRectPerimeter: 40,
                targetTriPerimeter: 30,
                pieces: [
                    { id: "p9", type: "rect", w: 10, h: 10, perimeter: 40, bg: "#90caf9", label: "10m × 10m" },
                    { id: "p10", type: "rect", w: 12, h: 6, perimeter: 36, bg: "#ffcc80", label: "12m × 6m" },
                    { id: "p11", type: "tri", sides: "10m, 10m, 10m", perimeter: 30, bg: "#fff59d", label: "Equilátero\n3× 10m" },
                    { id: "p12", type: "tri", sides: "12m, 12m, 10m", perimeter: 34, bg: "#f48fb1", label: "Isósceles\n12m, 12m, 10m" }
                ],
                hint: "Uma base quadrada de 10m de lado tem 10 × 4 = 40m. O teto equilátero tem 3 × 10 = 30m."
            }
        ];

        let currentLevel = 0;
        let score = 0;
let solvedLevel = false;
        let lives = 3;
        let slotted = { tri: null, rect: null };
        let selectedPieceData = null;
        let selectedPieceEl = null;

        const piecesPalette = document.getElementById('pieces-palette');
        const slotTop = document.getElementById('slot-top');
        const slotBase = document.getElementById('slot-base');
        const slots = [slotTop, slotBase];
        const missionBanner = document.getElementById('mission-banner');
        const currentRectEl = document.getElementById('current-rect');
        const currentTriEl = document.getElementById('current-tri');
        const scoreValEl = document.getElementById('score-val');
        const levelIndEl = document.getElementById('level-indicator');
        const modalOverlay = document.getElementById('modal-overlay');
        const modalTitle = document.getElementById('modal-title');
        const modalMsg = document.getElementById('modal-msg');
        const btnModalNext = document.getElementById('btn-modal-next');
        const btnSound = document.getElementById('btn-sound');
        const btnHome = document.getElementById('btn-home');

        function stopVoiceSynthesis() {
            if ('speechSynthesis' in window) {
                window.speechSynthesis.cancel();
            }
        }

        function speakCurrentMission() {
            if (!('speechSynthesis' in window)) return;

            if (window.speechSynthesis.speaking) {
                window.speechSynthesis.cancel();
                return;
            }

            const lvl = levels[currentLevel];
            const textToSpeak = `Fase ${lvl.id}: ${lvl.mission}`;

            const utterance = new SpeechSynthesisUtterance(textToSpeak);
            utterance.lang = 'pt-BR';
            utterance.rate = 1.0;
            utterance.pitch = 1.0;
            window.speechSynthesis.speak(utterance);
        }

        btnSound.addEventListener('click', speakCurrentMission);
        btnHome.addEventListener('click', resetToBeginning);

        function clearPieceSelection() {
            if (selectedPieceEl) {
                selectedPieceEl.classList.remove('selected');
                selectedPieceEl = null;
            }
            selectedPieceData = null;
            slots.forEach(s => s.classList.remove('slot-target-active'));
        }

        function loadLevel(idx) {
            solvedLevel = false;
            stopVoiceSynthesis();
            clearPieceSelection();
            slotted = { tri: null, rect: null };

            const lvl = levels[idx];
            levelIndEl.textContent = `Fase ${lvl.id}`;
            missionBanner.textContent = lvl.mission;
            currentRectEl.textContent = "0";
            currentTriEl.textContent = "0";

            slotTop.innerHTML = '<span>Encaixe o Telhado</span>';
            slotTop.style.backgroundColor = '';
            slotTop.classList.remove('filled', 'slot-target-active', 'drag-over');

            slotBase.innerHTML = '<span>Encaixe a Base</span>';
            slotBase.style.backgroundColor = '';
            slotBase.classList.remove('filled', 'slot-target-active', 'drag-over');

            piecesPalette.innerHTML = '';
            lvl.pieces.forEach(p => {
                const el = document.createElement('div');
                el.className = 'piece-token';
                el.draggable = true;

                if (p.type === 'rect') {
                    el.innerHTML = `
                        <div class="token-rect" style="background-color: ${p.bg}">
                            <span class="val-tag">${p.perimeter}m</span>
                            <span>${p.label}</span>
                        </div>
                    `;
                } else {
                    el.innerHTML = `
                        <div class="token-tri">
                            <svg viewBox="0 0 120 68">
                                <polygon points="60,4 116,64 4,64" fill="${p.bg}" stroke="#2d3436" stroke-width="2.5" stroke-linejoin="round"/>
                            </svg>
                            <div class="tri-label">${p.perimeter}m<br><span style="font-size:10px; font-weight:700;">${p.label.replace('\n', ' ')}</span></div>
                        </div>
                    `;
                }

                // Drag & Drop
                el.addEventListener('dragstart', (e) => {
                    clearPieceSelection();
                    e.dataTransfer.setData('application/json', JSON.stringify(p));
                });

                // Seleção por toque / clique
                el.addEventListener('click', (e) => {
                    e.stopPropagation();
                    if (selectedPieceEl === el) {
                        clearPieceSelection();
                    } else {
                        if (selectedPieceEl) selectedPieceEl.classList.remove('selected');
                        selectedPieceEl = el;
                        selectedPieceData = p;
                        el.classList.add('selected');

                        slots.forEach(slot => {
                            slot.classList.toggle('slot-target-active', slot.dataset.type === p.type);
                        });
                    }
                });

                piecesPalette.appendChild(el);
            });
        }

        function assignPieceToSlot(slot, pieceData) {
            const expectedType = slot.dataset.type;

            if (pieceData.type !== expectedType) {
                showModal("Encaixe Incompatível", `O espaço superior aceita apenas triângulos e a base apenas retângulos!`, false);
                return;
            }

            slotted[expectedType] = pieceData;
            slot.classList.add('filled');
            slot.style.backgroundColor = pieceData.bg;

            if (expectedType === 'rect') {
                slot.innerHTML = `<b>Base: ${pieceData.perimeter}m</b><br><small>${pieceData.label}</small>`;
                currentRectEl.textContent = pieceData.perimeter;
            } else {
                slot.innerHTML = `<div style="margin-top:20px; text-align:center;"><b>Teto: ${pieceData.perimeter}m</b></div>`;
                currentTriEl.textContent = pieceData.perimeter;
            }

            clearPieceSelection();
        }

        slots.forEach(slot => {
            slot.addEventListener('dragover', (e) => {
                e.preventDefault();
                slot.classList.add('drag-over');
            });

            slot.addEventListener('dragleave', () => {
                slot.classList.remove('drag-over');
            });

            slot.addEventListener('drop', (e) => {
                e.preventDefault();
                slot.classList.remove('drag-over');
                try {
                    const rawData = e.dataTransfer.getData('application/json') || e.dataTransfer.getData('text/plain');
                    if (rawData) {
                        const data = JSON.parse(rawData);
                        assignPieceToSlot(slot, data);
                    }
                } catch (err) {
                    console.error("Falha ao processar drop:", err);
                }
            });

            slot.addEventListener('click', () => {
                if (selectedPieceData) {
                    assignPieceToSlot(slot, selectedPieceData);
                }
            });
        });

        document.addEventListener('click', (e) => {
            if (!e.target.closest('.piece-token') && !e.target.closest('.slot')) {
                clearPieceSelection();
            }
        });

        // Validação da Solução
        document.getElementById('btn-validate').addEventListener('click', () => {
            if (solvedLevel || lives <= 0 || modalOverlay.style.display === 'flex') return;
            const lvl = levels[currentLevel];

            if (!slotted.rect || !slotted.tri) {
                showModal("Construção Incompleta", "Preencha tanto o telhado quanto a base da casa antes de medir!", false);
                return;
            }

            const rectCorrect = slotted.rect.perimeter === lvl.targetRectPerimeter;
            const triCorrect = slotted.tri.perimeter === lvl.targetTriPerimeter;

            if (rectCorrect && triCorrect) {
                solvedLevel = true;
                LudikoGame.correct();
                score += 10;
                scoreValEl.textContent = score;
                showModal("Cálculo Exato! 🌟", `Você acertou todas as medidas e garantiu 10 pontos!`, true);
            } else {
                LudikoGame.wrong();
                lives--;
                if (lives <= 0) LudikoGame.finish(false);
                updateLivesDisplay();
                if (lives <= 0) {
                    showModal("Fim de Jogo 💔", "Suas vidas acabaram. Vamos recomeçar para praticar mais perímetro!", false, true);
                } else {
                    showModal("Medidas Incorretas", "A soma dos lados de uma ou mais peças não confere com o pedido do projeto. Tente outra combinação!", false);
                }
            }
        });

        document.getElementById('btn-reset').addEventListener('click', () => { if (!solvedLevel && lives > 0) loadLevel(currentLevel); });

        document.getElementById('btn-hint').addEventListener('click', () => {
            showModal("💡 Dica de Perímetro", levels[currentLevel].hint, false);
        });

        function updateLivesDisplay() {
            const hearts = document.querySelectorAll('.life-heart');
            hearts.forEach((h, i) => {
                if (i >= lives) h.classList.add('lost');
                else h.classList.remove('lost');
            });
        }

        function showModal(title, msg, isSuccess, isGameOver = false) {
            stopVoiceSynthesis();
            modalTitle.textContent = title;
            modalMsg.textContent = msg;
            modalOverlay.style.display = 'flex';

            btnModalNext.onclick = () => {
                modalOverlay.style.display = 'none';
                if (isGameOver) {
                    location.reload(); return;
                    resetToBeginning();
                } else if (isSuccess) {
                    if (currentLevel < levels.length - 1) {
                        currentLevel++;
                        loadLevel(currentLevel);
                    } else {
                        LudikoGame.finish(true);
                        showModal("Engenheiro Matemático! 🏆", `Você concluiu todas as plantas com uma pontuação de ${score} pts!`, false, true);
                    }
                }
            };
        }

        function resetToBeginning() {
            stopVoiceSynthesis();
            lives = 3;
            score = 0;
            currentLevel = 0;
            scoreValEl.textContent = "0";
            updateLivesDisplay();
            loadLevel(0);
        }

        loadLevel(0);
    