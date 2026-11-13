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
                recipeTitle: "Poção de Energia",
                instruction: "Receita: Use 3/4 da barra de cacau e exatamente 500 mL (1/2 Litro) de essência mágica.",
                denominator: 4,
                targetFractionNum: 3,
                targetLiquidML: 500,
                liquidOptions: [
                    { label: "250 mL (1/4 L)", val: 250 },
                    { label: "500 mL (1/2 L)", val: 500 },
                    { label: "750 mL (3/4 L)", val: 750 },
                    { label: "1.000 mL (1 L)", val: 1000 }
                ],
                hint: "1/2 Litro equivale a 500 mL. Para a barra, selecione 3 das 4 partes cortadas (3/4)."
            },
            {
                id: 2,
                recipeTitle: "Elixir Restaurador",
                instruction: "Receita: Use 2/6 da barra cristalina e 750 mL (3/4 de Litro) de água pura.",
                denominator: 6,
                targetFractionNum: 2,
                targetLiquidML: 750,
                liquidOptions: [
                    { label: "250 mL (1/4 L)", val: 250 },
                    { label: "500 mL (1/2 L)", val: 500 },
                    { label: "750 mL (3/4 L)", val: 750 },
                    { label: "1.000 mL (1 L)", val: 1000 }
                ],
                hint: "3/4 de um litro equivale a 750 mL. Na barra dividida em 6 partes, selecione 2 pedaços (2/6)."
            }
        ];

        let currentLevelIndex = 0;
        let score = 0;
let solvedLevel = false;
        let lives = 3;
        let currentSelection = { fractionNum: 0, denominator: 0, liquidML: 0 };
        let selectedFlaskData = null;
        let selectedFlaskEl = null;

        const fractionBarSource = document.getElementById('fraction-bar-source');
        const flaskSource = document.getElementById('flask-source');
        const recipeBanner = document.getElementById('recipe-banner');
        const slotFraction = document.getElementById('slot-fraction');
        const slotLiquid = document.getElementById('slot-liquid');
        const slots = [slotFraction, slotLiquid];
        const monitorFraction = document.getElementById('monitor-fraction');
        const monitorLiquid = document.getElementById('monitor-liquid');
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

        function speakCurrentRecipe() {
            if (!('speechSynthesis' in window)) return;

            if (window.speechSynthesis.speaking) {
                window.speechSynthesis.cancel();
                return;
            }

            const currentLvl = levels[currentLevelIndex];
            const textToSpeak = `Fase ${currentLvl.id}: ${currentLvl.recipeTitle}. ${currentLvl.instruction}`;

            const utterance = new SpeechSynthesisUtterance(textToSpeak);
            utterance.lang = 'pt-BR';
            utterance.rate = 1.0;
            utterance.pitch = 1.0;
            window.speechSynthesis.speak(utterance);
        }

        btnSound.addEventListener('click', speakCurrentRecipe);
        btnHome.addEventListener('click', restartGame);

        function clearFlaskSelection() {
            if (selectedFlaskEl) {
                selectedFlaskEl.classList.remove('selected');
                selectedFlaskEl = null;
            }
            selectedFlaskData = null;
            slotLiquid.classList.remove('slot-target-active');
        }

        function updateFractionSelectionUI() {
            const count = fractionBarSource.querySelectorAll('.fraction-slice.selected').length;
            currentSelection.fractionNum = count;
            monitorFraction.textContent = `${count}/${currentSelection.denominator}`;

            if (count > 0) {
                slotFraction.classList.add('filled');
                slotFraction.style.background = '#ffeaa7';
                slotFraction.innerHTML = `<b>Barra Fracionada</b><br>${count}/${currentSelection.denominator}`;
            } else {
                slotFraction.classList.remove('filled');
                slotFraction.style.background = '';
                slotFraction.innerHTML = '<span>Toque na barra ou arraste para dosar</span>';
            }
        }

        function loadLevel(idx) {
            solvedLevel = false;
            stopVoiceSynthesis();
            clearFlaskSelection();
            const lvl = levels[idx];
            currentSelection = { fractionNum: 0, denominator: lvl.denominator, liquidML: 0 };

            levelIndEl.textContent = `Fase ${lvl.id}`;
            recipeBanner.textContent = lvl.instruction;
            monitorFraction.textContent = `0/${lvl.denominator}`;
            monitorLiquid.textContent = `0 mL`;

            [slotFraction, slotLiquid].forEach(slot => {
                slot.classList.remove('filled', 'slot-target-active', 'drag-over');
                slot.style.background = '';
            });
            slotFraction.innerHTML = '<span>Toque na barra ou arraste para dosar</span>';
            slotLiquid.innerHTML = '<span>Selecione ou arraste o frasco</span>';

            // Cria fatias da barra interativa
            fractionBarSource.innerHTML = '';
            for (let i = 1; i <= lvl.denominator; i++) {
                const slice = document.createElement('div');
                slice.className = 'fraction-slice';
                slice.textContent = `1/${lvl.denominator}`;

                // Toque / clique direto para compor a fração
                slice.addEventListener('click', () => {
                    slice.classList.toggle('selected');
                    updateFractionSelectionUI();
                });

                fractionBarSource.appendChild(slice);
            }

            // Drag na barra completa
            fractionBarSource.addEventListener('dragstart', (e) => {
                const totalSelected = fractionBarSource.querySelectorAll('.fraction-slice.selected').length;
                e.dataTransfer.setData('application/json', JSON.stringify({
                    type: 'fraction',
                    num: totalSelected,
                    den: lvl.denominator
                }));
            });

            // Frascos de capacidade
            flaskSource.innerHTML = '';
            lvl.liquidOptions.forEach(opt => {
                const card = document.createElement('div');
                card.className = 'flask-card';
                card.textContent = opt.label;
                card.draggable = true;

                // Drag and drop do frasco
                card.addEventListener('dragstart', (e) => {
                    clearFlaskSelection();
                    e.dataTransfer.setData('application/json', JSON.stringify({
                        type: 'liquid',
                        val: opt.val,
                        label: opt.label
                    }));
                });

                // Seleção por clique / toque
                card.addEventListener('click', (e) => {
                    e.stopPropagation();
                    if (selectedFlaskEl === card) {
                        clearFlaskSelection();
                    } else {
                        if (selectedFlaskEl) selectedFlaskEl.classList.remove('selected');
                        selectedFlaskEl = card;
                        selectedFlaskData = opt;
                        card.classList.add('selected');
                        slotLiquid.classList.add('slot-target-active');
                    }
                });

                flaskSource.appendChild(card);
            });
        }

        function assignIngredient(type, data) {
            if (type === 'fraction') {
                currentSelection.fractionNum = data.num;
                slotFraction.classList.add('filled');
                slotFraction.style.background = '#ffeaa7';
                slotFraction.innerHTML = `<b>Barra Fracionada</b><br>${data.num}/${data.den}`;
                monitorFraction.textContent = `${data.num}/${data.den}`;
            } else if (type === 'liquid') {
                currentSelection.liquidML = data.val;
                slotLiquid.classList.add('filled');
                slotLiquid.style.background = '#81ecec';
                slotLiquid.innerHTML = `<b>Líquido Dosado</b><br>${data.label}`;
                monitorLiquid.textContent = `${data.val} mL`;
                clearFlaskSelection();
            }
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
                        if (data.type !== slot.dataset.type) {
                            showModal("Encaixe Incorreto", "Arraste o ingrediente correspondente a este compartimento!", false);
                            return;
                        }
                        assignIngredient(data.type, data);
                    }
                } catch (err) {
                    console.error("Erro no drop:", err);
                }
            });

            // Clique no slot após selecionar o item
            slot.addEventListener('click', () => {
                if (slot.dataset.type === 'liquid' && selectedFlaskData) {
                    assignIngredient('liquid', selectedFlaskData);
                }
            });
        });

        document.addEventListener('click', (e) => {
            if (!e.target.closest('.flask-card') && !e.target.closest('#slot-liquid')) {
                clearFlaskSelection();
            }
        });

        // Validação da Mistura
        document.getElementById('btn-validate').addEventListener('click', () => {
            if (solvedLevel || lives <= 0 || modalOverlay.style.display === 'flex') return;
            const lvl = levels[currentLevelIndex];

            if (currentSelection.fractionNum === 0 || currentSelection.liquidML === 0) {
                showModal("Receita Incompleta", "Insira a fração da barra e a medida de líquido antes de misturar!", false);
                return;
            }

            const fractionCorrect = currentSelection.fractionNum === lvl.targetFractionNum;
            const liquidCorrect = currentSelection.liquidML === lvl.targetLiquidML;

            if (fractionCorrect && liquidCorrect) {
                solvedLevel = true;
                LudikoGame.correct();
                score += 10;
                scoreValEl.textContent = score;
                showModal("Poção Perfeita! 🧪✨", `Você dosou exatamente ${lvl.targetFractionNum}/${lvl.denominator} da barra e ${lvl.targetLiquidML} mL de líquido! Ganhou 10 pts.`, true);
            } else {
                LudikoGame.wrong();
                lives--;
                if (lives <= 0) LudikoGame.finish(false);
                updateLivesUI();
                if (lives <= 0) {
                    showModal("Fim de Jogo 💔", "Suas vidas acabaram. Vamos reiniciar para praticar mais frações e medidas!", false, true);
                } else {
                    showModal("Mistura Desbalanceada", "As proporções da barra ou a quantidade em mL não batem com o pedido da receita.", false);
                }
            }
        });

        document.getElementById('btn-reset').addEventListener('click', () => { if (!solvedLevel && lives > 0) loadLevel(currentLevelIndex); });

        document.getElementById('btn-hint').addEventListener('click', () => {
            showModal("💡 Dica de Medidas", levels[currentLevelIndex].hint, false);
        });

        function updateLivesUI() {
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
                    restartGame();
                } else if (isSuccess) {
                    if (currentLevelIndex < levels.length - 1) {
                        currentLevelIndex++;
                        loadLevel(currentLevelIndex);
                    } else {
                        LudikoGame.finish(true);
                        showModal("Mestre da Alquimia! 🏆", `Parabéns! Você finalizou todas as receitas com ${score} pontos!`, false, true);
                    }
                }
            };
        }

        function restartGame() {
            stopVoiceSynthesis();
            lives = 3;
            score = 0;
            currentLevelIndex = 0;
            scoreValEl.textContent = "0";
            updateLivesUI();
            loadLevel(0);
        }

        loadLevel(0);
    