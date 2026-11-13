const originalFinish = LudikoGame.finish.bind(LudikoGame);
LudikoGame.finish = (completed) => originalFinish(completed, estado.vidas);
function leaveGame() { LudikoGame.finish(false); LudikoGame.home(); }
document.addEventListener('click', event => {
  if (event.target.closest('#btnHome,#homeBtn,#btn-home')) {
    event.stopImmediatePropagation(); leaveGame();
  }
}, true);

function embaralhar(array){
  const a = array.slice();
  for(let i=a.length-1; i>0; i--){
    const j = Math.floor(Math.random()*(i+1));
    [a[i], a[j]] = [a[j], a[i]];
  }
  return a;
}

/* SÍNTESE DE VOZ NATIVA */
function pararFala(){
  if('speechSynthesis' in window){
    window.speechSynthesis.cancel();
  }
}

function falarConteudoTela(){
  if(!('speechSynthesis' in window)) return;
  if(window.speechSynthesis.speaking){
    window.speechSynthesis.cancel();
    return;
  }
  const painel = document.querySelector('.painel');
  if(!painel) return;

  const textoParaLer = painel.innerText.replace(/\s+/g, ' ').trim();
  const utterance = new SpeechSynthesisUtterance(textoParaLer);
  utterance.lang = 'pt-BR';
  utterance.rate = 0.95;
  window.speechSynthesis.speak(utterance);
}

/* Áudio de efeitos */
let audioCtx = null;
function tocarSom(tipo){
  try{
    audioCtx = audioCtx || new (window.AudioContext||window.webkitAudioContext)();
    const osc = audioCtx.createOscillator();
    const gain = audioCtx.createGain();
    osc.connect(gain); gain.connect(audioCtx.destination);
    let freq = (tipo === 'ok') ? 660 : 180;
    osc.frequency.value = freq;
    gain.gain.setValueAtTime(0.14, audioCtx.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.001, audioCtx.currentTime + 0.28);
    osc.start(); osc.stop(audioCtx.currentTime + 0.28);
  }catch(e){}
}

const BANCO_FASES = [
  { nome: "Concordância Nominal", dica: "Combine artigo + adjetivo com o substantivo da fórmula. Gênero e número precisam bater!",
    receitas: [
      { partes: ["{S:1}", "menina", "{S:2}", "sorriu."], slots: { 1:{opcoes:["A","O","As","Os"], corretas:["A"]}, 2:{opcoes:["esperta","esperto","espertos","espertas"], corretas:["esperta"]} } },
      { partes: ["{S:1}", "gatos", "{S:2}", "dormiram no telhado."], slots: { 1:{opcoes:["Os","A","O","As"], corretas:["Os"]}, 2:{opcoes:["pretos","preta","preto","pretas"], corretas:["pretos"]} } },
      { partes: ["{S:1}", "flores", "{S:2}", "enfeitam o jardim."], slots: { 1:{opcoes:["As","O","Os","A"], corretas:["As"]}, 2:{opcoes:["amarelas","amarelo","amarelos","amarela"], corretas:["amarelas"]} } }
    ]
  },
  { nome: "Concordância Verbal", dica: "O verbo precisa concordar em número e pessoa com o sujeito da fórmula.",
    receitas: [
      { partes: ["Os alunos", "{S:1}", "a tarefa ontem."], slots: { 1:{opcoes:["entregaram","entregou","entrega","entrego"], corretas:["entregaram"]} } },
      { partes: ["A turma inteira", "{S:1}", "para a excursão."], slots: { 1:{opcoes:["viajou","viajaram","viajamos","viajam"], corretas:["viajou"]} } },
      { partes: ["Eu e você", "{S:1}", "o mesmo time."], slots: { 1:{opcoes:["torcemos por","torce por","torcem por","torço por"], corretas:["torcemos por"]} } }
    ]
  },
  { nome: "Acentuação & Pontuação em Diálogos", dica: "Escolha a grafia certa das paroxítonas e o sinal certo para o diálogo.",
    receitas: [
      { partes: ["O", "{S:1}", "passa por baixo da montanha."], slots: { 1:{opcoes:["túnel","tunel","tunél","tùnel"], corretas:["túnel"]} } },
      { partes: ["{S:1}", "Vamos embora agora", "{S:2}", "disse a menina."], slots: { 1:{opcoes:["—",",",";","("], corretas:["—"]}, 2:{opcoes:["—",".","!",":"], corretas:["—"]} } },
      { partes: ["A receita pedia", "{S:1}", "dois ovos, farinha e açúcar."], slots: { 1:{opcoes:[":",",",";","—"], corretas:[":"]} } }
    ]
  }
];

function novoEstado(){
  return {
    faseIndex: 0,
    ordemFases: embaralhar([0,1,2]),
    receitaIndex: 0,
    slotsPreenchidos: {},
    slotSelecionado: null,
    opcoesEmbaralhadasPorReceita: null,
    estrelasPorFase: [0,0,0],
    fasesCompletas: 0,
    feedback: null,
    caldeiraoTremendo: false,
    jogoFinalizado: false,
    gameOver: false,
    pontos: 0,
    vidas: 3,
    receitasResolvidasNaFase: 0,
    avancarAposAcerto: false,
    slotsErrados: [],
    ingredienteSelecionado: null
  };
}
let estado = novoEstado();

function receitaAtual(s){
  const fase = BANCO_FASES[s.ordemFases[s.faseIndex]];
  return fase.receitas[s.receitaIndex];
}

function reducer(estadoAtual, acao){
  const s = { ...estadoAtual };
  switch(acao.tipo){
    case 'PREENCHER_SLOT': {
      s.slotsPreenchidos = { ...s.slotsPreenchidos, [acao.slotId]: acao.valor };
      s.slotSelecionado = null; s.feedback = null;
      return s;
    }
    case 'SELECIONAR_SLOT': {
      s.slotSelecionado = (s.slotSelecionado === acao.slotId) ? null : acao.slotId;
      return s;
    }
    case 'LIMPAR_SLOT': {
      const copia = { ...s.slotsPreenchidos };
      delete copia[acao.slotId];
      s.slotsPreenchidos = copia;
      return s;
    }
    case 'VERIFICAR': {
      const receita = receitaAtual(s);
      const idsSlots = Object.keys(receita.slots);
      let tudoCerto = true;
      for(const id of idsSlots){
        const escolhido = s.slotsPreenchidos[id];
        if(!escolhido || !receita.slots[id].corretas.includes(escolhido)){ tudoCerto = false; }
      }
      if(tudoCerto){
        s.feedback = { tipo:'ok', texto: '✨ Poção estabilizada! Muito bem!' };
        s.caldeiraoTremendo = false;
        s.receitasResolvidasNaFase = s.receitasResolvidasNaFase + 1;
        s.avancarAposAcerto = true;
        s.pontos = s.pontos + 10;
        tocarSom('ok');
      } else {
        s.feedback = { tipo:'erro', texto: '💥 A mistura explodiu! Confira a concordância e tente de novo.' };
        s.caldeiraoTremendo = true;
        s.slotsErrados = idsSlots.filter(id => {
          const escolhido = s.slotsPreenchidos[id];
          return !escolhido || !receita.slots[id].corretas.includes(escolhido);
        });
        s.vidas = Math.max(0, s.vidas - 1);
        tocarSom('erro');
        if(s.vidas === 0){ s.gameOver = true; }
      }
      return s;
    }
    case 'LIMPAR_TREMOR': {
      s.caldeiraoTremendo = false;
      return s;
    }
    case 'PROXIMA_RECEITA': {
      pararFala();
      const fase = BANCO_FASES[s.ordemFases[s.faseIndex]];
      const proximoIndex = s.receitaIndex + 1;
      s.slotsPreenchidos = {}; s.slotSelecionado = null; s.feedback = null;
      s.opcoesEmbaralhadasPorReceita = null; s.slotsErrados = []; s.avancarAposAcerto = false;

      if(proximoIndex >= fase.receitas.length){
        const estrelas = [...s.estrelasPorFase];
        estrelas[s.ordemFases[s.faseIndex]] = 3;
        s.estrelasPorFase = estrelas;
        s.fasesCompletas = s.fasesCompletas + 1;
        s.receitaIndex = 0; s.receitasResolvidasNaFase = 0;
        if(s.faseIndex + 1 >= s.ordemFases.length){ s.jogoFinalizado = true; }
        else { s.faseIndex = s.faseIndex + 1; }
      } else {
        s.receitaIndex = proximoIndex;
      }
      return s;
    }
    case 'REINICIAR':
      pararFala();
      return novoEstado();
    default:
      return s;
  }
}

function dispatch(acao) {
  if (acao.tipo === 'REINICIAR') { location.reload(); return; }
  if (estado.gameOver || estado.jogoFinalizado) return;
  if (acao.tipo === 'VERIFICAR' && estado.avancarAposAcerto) return;
  const beforePoints = estado.pontos, beforeLives = estado.vidas;
  estado = reducer(estado, acao);
  if (estado.pontos > beforePoints) LudikoGame.correct();
  if (estado.vidas < beforeLives) LudikoGame.wrong();
  if (estado.gameOver || estado.jogoFinalizado) LudikoGame.finish(!!estado.jogoFinalizado);
  render();
}

function dispararConfete(){
  const cores = ['#ffe27a','#ffb3ba','#b5f5cb','#bfe3ff','#d9c5ff'];
  for(let i=0; i<36; i++){
    const c = document.createElement('div');
    c.className = 'confete';
    c.style.left = Math.random()*100 + 'vw';
    c.style.background = cores[Math.floor(Math.random()*cores.length)];
    c.style.animationDuration = (1.6 + Math.random()*1.2) + 's';
    c.style.width = (6 + Math.random()*6) + 'px';
    document.body.appendChild(c);
    setTimeout(()=>c.remove(), 3000);
  }
}

function obterOpcoesEmbaralhadas(s){
  if(s.opcoesEmbaralhadasPorReceita) return s.opcoesEmbaralhadasPorReceita;
  const receita = receitaAtual(s);
  const mapa = {};
  for(const id of Object.keys(receita.slots)){
    mapa[id] = embaralhar(receita.slots[id].opcoes);
  }
  estado.opcoesEmbaralhadasPorReceita = mapa;
  return mapa;
}

const app = document.getElementById('app');

function render(){
  if(estado.gameOver){ renderGameOver(); return; }
  if(estado.jogoFinalizado){ renderTelaFinal(); return; }

  const fase = BANCO_FASES[estado.ordemFases[estado.faseIndex]];
  const receita = receitaAtual(estado);
  const opcoesPorSlot = obterOpcoesEmbaralhadas(estado);
  const totalReceitas = fase.receitas.length;
  const progressoFase = Math.round((estado.receitasResolvidasNaFase / totalReceitas) * 100);

  app.innerHTML = `
    <header>
      <div class="grupo-esquerda">
        <button class="botao-icone" id="btnHome" title="Início">
          <img src="images/home.png" alt="Início">
        </button>
        <button class="botao-icone" id="btnVoz" title="Ouvir instruções da tela">
          <img src="images/somicone.png" alt="Ouvir Texto">
        </button>
        <div class="placar-pontos"><span class="estrela">⭐</span> ${estado.pontos} pts</div>
      </div>
      <div class="vidas">
        ${[0,1,2].map(i => `<span class="coracao ${i >= estado.vidas ? 'perdido' : ''}"><img src="images/vida.png" alt="Vida"></span>`).join('')}
      </div>
    </header>

    <div class="barra-fases">
      ${estado.ordemFases.map((_, i) => `
        <div class="marcador-fase">
          <div class="preenchido" style="width:${i < estado.faseIndex ? 100 : (i === estado.faseIndex ? progressoFase : 0)}%"></div>
        </div>
      `).join('')}
    </div>

    <div class="painel">
      <div class="titulo-fase">Fórmula ${estado.faseIndex+1}/3 · ${fase.nome} · Poção ${estado.receitaIndex+1}/${totalReceitas}</div>
      <div class="receita">${fase.dica}</div>

      <div class="caldeirao ${estado.caldeiraoTremendo ? 'tremendo' : ''}" id="caldeirao">
        ${receita.partes.map(parte => {
          const m = parte.match(/^\{S:(\d+)\}$/);
          if(m){
            const slotId = m[1];
            const valor = estado.slotsPreenchidos[slotId];
            const errado = (estado.slotsErrados || []).includes(slotId);
            const selecionado = estado.slotSelecionado === slotId;
            return `<div class="slot ${valor ? 'preenchido' : ''} ${errado ? 'errado' : ''} ${selecionado ? 'destaque' : ''}"
                         data-slot="${slotId}">
                       ${valor ? `<span class="ficha ficha-no-slot">${valor}</span>` : '?'}
                     </div>`;
          }
          return `<span class="palavra-fixa">${parte}</span>`;
        }).join('')}
      </div>

      <div class="bandeja-titulo">Toque em um ingrediente e depois no espaço correspondente da fórmula:</div>
      <div class="bandeja">
        ${Object.keys(receita.slots).flatMap(slotId => {
          return opcoesPorSlot[slotId].map(opcao => {
            const jaUsado = Object.values(estado.slotsPreenchidos).includes(opcao);
            const isSel = estado.ingredienteSelecionado && estado.ingredienteSelecionado.valor === opcao;
            return `<div class="ingrediente ${jaUsado ? 'usado' : ''} ${isSel ? 'selecionado' : ''}" 
                         data-slot-alvo="${slotId}" data-valor="${opcao}">${opcao}</div>`;
          });
        }).join('')}
      </div>

      <div class="feedback ${estado.feedback ? estado.feedback.tipo : ''}">${estado.feedback ? estado.feedback.texto : '&nbsp;'}</div>

      <div class="linha-acoes">
        ${estado.avancarAposAcerto
          ? `<button class="acao btn-continuar" id="btnContinuar">Continuar ➜</button>`
          : `<button class="acao btn-verificar" id="btnVerificar">Verificar Poção</button>`
        }
        <button class="acao btn-reiniciar" id="btnReiniciar">Reiniciar</button>
      </div>
    </div>
  `;

  ligarEventos();

  if(estado.feedback && estado.feedback.tipo === 'ok' && !estado._confeteDisparado){
    dispararConfete();
    estado._confeteDisparado = true;
  }
  if(!estado.feedback){ estado._confeteDisparado = false; }
}

function renderTelaFinal(){
  app.innerHTML = `
    <header>
      <div class="grupo-esquerda">
        <button class="botao-icone" id="btnHome" title="Início"><img src="images/home.png" alt="Início"></button>
        <div class="placar-pontos"><span class="estrela">⭐</span> ${estado.pontos} pts</div>
      </div>
    </header>
    <div class="tela-final">
      <h2>🏆 Todas as poções estabilizadas!</h2>
      <p>Você dominou concordância nominal, verbal e pontuação com maestria!</p>
      <div class="estrelas">⭐⭐⭐</div>
      <div class="linha-acoes">
        <button class="acao btn-reiniciar" id="btnReiniciar">Jogar Novamente</button>
      </div>
    </div>
  `;
  document.getElementById('btnReiniciar').addEventListener('click', () => dispatch({tipo:'REINICIAR'}));
  document.getElementById('btnHome').addEventListener('click', () => dispatch({tipo:'REINICIAR'}));
  dispararConfete();
}

function renderGameOver(){
  app.innerHTML = `
    <header>
      <div class="grupo-esquerda">
        <button class="botao-icone" id="btnHome" title="Início"><img src="images/home.png" alt="Início"></button>
        <div class="placar-pontos"><span class="estrela">⭐</span> ${estado.pontos} pts</div>
      </div>
    </header>
    <div class="tela-gameover">
      <h2>💥 O caldeirão esfriou!</h2>
      <p>As vidas acabaram, mas todo alquimista aprende tentando de novo!</p>
      <div class="linha-acoes">
        <button class="acao btn-reiniciar" id="btnReiniciar">Tentar Novamente</button>
      </div>
    </div>
  `;
  document.getElementById('btnReiniciar').addEventListener('click', () => dispatch({tipo:'REINICIAR'}));
  document.getElementById('btnHome').addEventListener('click', () => dispatch({tipo:'REINICIAR'}));
}

function ligarEventos(){
  document.getElementById('btnHome').addEventListener('click', () => dispatch({tipo:'REINICIAR'}));
  document.getElementById('btnVoz').addEventListener('click', falarConteudoTela);

  const btnVerificar = document.getElementById('btnVerificar');
  if(btnVerificar){ btnVerificar.addEventListener('click', () => dispatch({tipo:'VERIFICAR'})); }
  const btnContinuar = document.getElementById('btnContinuar');
  if(btnContinuar){ btnContinuar.addEventListener('click', () => dispatch({tipo:'PROXIMA_RECEITA'})); }
  document.getElementById('btnReiniciar').addEventListener('click', () => dispatch({tipo:'REINICIAR'}));

  document.querySelectorAll('.slot').forEach(slotEl => {
    slotEl.addEventListener('click', () => {
      const slotId = slotEl.dataset.slot;
      if(estado.slotsPreenchidos[slotId]){ dispatch({tipo:'LIMPAR_SLOT', slotId}); return; }
      if(estado.ingredienteSelecionado){ aplicarIngrediente(estado.ingredienteSelecionado, slotId); return; }
      dispatch({tipo:'SELECIONAR_SLOT', slotId});
    });
  });

  document.querySelectorAll('.ingrediente').forEach(ingEl => {
    const valor = ingEl.dataset.valor;
    const slotAlvo = ingEl.dataset.slotAlvo;

    ingEl.addEventListener('click', () => {
      if(estado.slotSelecionado){ aplicarIngrediente({valor, slotAlvo}, estado.slotSelecionado); return; }
      const jaSelecionado = estado.ingredienteSelecionado &&
        estado.ingredienteSelecionado.valor === valor && estado.ingredienteSelecionado.slotAlvo === slotAlvo;
      if(jaSelecionado){ estado.ingredienteSelecionado = null; }
      else { estado.ingredienteSelecionado = {valor, slotAlvo}; }
      render();
    });
  });
}

function aplicarIngrediente(ingrediente, slotId){
  if(ingrediente.slotAlvo !== slotId){
    estado.feedback = { tipo:'erro', texto:'Esse ingrediente não combina com esse espaço da fórmula.' };
    estado.caldeiraoTremendo = true;
    render();
    setTimeout(()=>{ estado.caldeiraoTremendo=false; dispatch({tipo:'LIMPAR_TREMOR'}); }, 350);
    return;
  }
  estado.ingredienteSelecionado = null;
  dispatch({tipo:'PREENCHER_SLOT', slotId, valor: ingrediente.valor});
}

/* INIT */
render();
