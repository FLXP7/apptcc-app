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

const RODADAS_FATO_OPINIAO = [
  { cartas: [
      {id:'a1', texto:'A sonda pousou em Marte às 14h de ontem.', tipo:'fato'},
      {id:'a2', texto:'Marte é, sem dúvida, o planeta mais interessante do sistema solar!', tipo:'opiniao'},
      {id:'a3', texto:'A temperatura média em Marte é de -63°C.', tipo:'fato'},
      {id:'a4', texto:'Explorar o espaço é a coisa mais emocionante que existe.', tipo:'opiniao'}
    ] },
  { cartas: [
      {id:'b1', texto:'O foguete tem 45 metros de altura.', tipo:'fato'},
      {id:'b2', texto:'Esse foi o lançamento mais bonito que já vi.', tipo:'opiniao'},
      {id:'b3', texto:'A equipe é formada por 12 cientistas.', tipo:'fato'},
      {id:'b4', texto:'Acho que essa missão vai mudar a história.', tipo:'opiniao'}
    ] },
  { cartas: [
      {id:'c1', texto:'A estação espacial orbita a Terra a cada 90 minutos.', tipo:'fato'},
      {id:'c2', texto:'Viver no espaço deve ser assustador.', tipo:'opiniao'},
      {id:'c3', texto:'Os astronautas ficaram 6 meses em órbita.', tipo:'fato'},
      {id:'c4', texto:'Com certeza essa é a melhor missão espacial da década.', tipo:'opiniao'}
    ] }
];

const RODADAS_MANUAL = [
  { titulo:'Como montar um foguete de garrafa PET',
    passosCorretos: ['Encha a garrafa com um pouco de água.','Encaixe a rolha com a bomba de ar.','Aponte o foguete para cima, longe de pessoas.','Bombeie o ar até o foguete disparar.'] },
  { titulo:'Receita de biscoito de aveia',
    passosCorretos: ['Misture a aveia com o mel em uma tigela.','Adicione a banana amassada e mexa bem.','Modele pequenas bolinhas achatadas.','Asse por 15 minutos até dourar.'] },
  { titulo:'Manual do telescópio de brinquedo',
    passosCorretos: ['Abra o tripé e deixe-o firme no chão.','Encaixe o tubo do telescópio no suporte.','Aponte para o céu na direção desejada.','Olhe pela lente e ajuste o foco.'] }
];

const RODADAS_INTERPRETACAO = [
  { versos: [
      {id:'v1', texto:'"A lua ficou de vigia, guardando o meu sonhar."', significadoId:'m1'},
      {id:'v2', texto:'"O foguete comeu distância, com fome de outro lugar."', significadoId:'m2'}
    ], significados: [
      {id:'m1', texto:'A lua é comparada a alguém que cuida e observa durante o sono.'},
      {id:'m2', texto:'O foguete é comparado a um ser com fome, que "devora" o espaço percorrido.'}
    ] },
  { versos: [
      {id:'v3', texto:'"As estrelas riam baixinho lá no alto do salão."', significadoId:'m3'},
      {id:'v4', texto:'"O vento contou segredos ao ouvido do vulcão."', significadoId:'m4'}
    ], significados: [
      {id:'m3', texto:'As estrelas ganham um comportamento humano: rir.'},
      {id:'m4', texto:'O vento é comparado a alguém que sussurra segredos.'}
    ] },
  { versos: [
      {id:'v5', texto:'"O tempo correu de mãos dadas com o rio até o mar."', significadoId:'m5'},
      {id:'v6', texto:'"A montanha, cansada, deitou-se para descansar."', significadoId:'m6'}
    ], significados: [
      {id:'m5', texto:'O tempo é comparado a um companheiro de caminhada do rio.'},
      {id:'m6', texto:'A montanha ganha sentimentos e ações humanas, como cansaço.'}
    ] }
];

const FASES = [
  { nome:'Fato ou Opinião', tipo:'classificar', dados:RODADAS_FATO_OPINIAO,
    instrucao:'Toque ou arraste cada manchete até o tubo certo: FATO (pode ser comprovado) ou OPINIÃO (impressão pessoal).' },
  { nome:'Manuais & Receitas', tipo:'ordenar', dados:RODADAS_MANUAL,
    instrucao:'Toque ou arraste os passos para a esteira na ordem correta de execução.' },
  { nome:'Versos & Sentidos', tipo:'interpretar', dados:RODADAS_INTERPRETACAO,
    instrucao:'Toque ou arraste cada verso poético até a zona com a interpretação correspondente.' }
];

function novoEstado(){
  return {
    ordemFases: embaralhar([0,1,2]),
    faseIndex: 0,
    rodadaIndex: 0,
    ordemRodadas: null,
    itensEmbaralhados: null,
    classificacoes: {},
    ordemAtual: {},
    interpretacoes: {},
    itemSelecionado: null,
    feedback: null,
    resolvidoNaRodada: false,
    rodadasResolvidasNaFase: 0,
    pontos: 0,
    vidas: 3,
    jogoFinalizado: false,
    gameOver: false,
    _confeteDisparado: false,
    _significadosCache: null
  };
}
let estado = novoEstado();

function faseAtualDef(){ return FASES[estado.ordemFases[estado.faseIndex]]; }
function rodadaAtual(){
  const fase = faseAtualDef();
  const ordem = estado.ordemRodadas || (fase.dados.map((_,i)=>i));
  return fase.dados[ordem[estado.rodadaIndex]];
}

function garantirEmbaralhamentoRodada(){
  if(!estado.ordemRodadas){ estado.ordemRodadas = embaralhar(faseAtualDef().dados.map((_,i)=>i)); }
  if(!estado.itensEmbaralhados){
    const fase = faseAtualDef();
    const rodada = rodadaAtual();
    if(fase.tipo === 'classificar'){ estado.itensEmbaralhados = embaralhar(rodada.cartas); }
    else if(fase.tipo === 'ordenar'){ estado.itensEmbaralhados = embaralhar(rodada.passosCorretos.map((t,i)=>({texto:t, ordemCorreta:i}))); }
    else if(fase.tipo === 'interpretar'){ estado.itensEmbaralhados = embaralhar(rodada.versos); }
  }
}

function reducer(estadoAtual, acao){
  const s = { ...estadoAtual };
  switch(acao.tipo){
    case 'CLASSIFICAR_CARTA': {
      s.classificacoes = {...s.classificacoes, [acao.cartaId]: acao.tipoEscolhido};
      s.itemSelecionado = null; s.feedback = null;
      return s;
    }
    case 'DESFAZER_CLASSIFICACAO': {
      const c = {...s.classificacoes}; delete c[acao.cartaId]; s.classificacoes = c; return s;
    }
    case 'COLOCAR_PASSO': {
      s.ordemAtual = {...s.ordemAtual, [acao.posicao]: acao.texto};
      s.itemSelecionado = null; s.feedback = null; return s;
    }
    case 'REMOVER_PASSO': {
      const o = {...s.ordemAtual}; delete o[acao.posicao]; s.ordemAtual = o; return s;
    }
    case 'INTERPRETAR': {
      s.interpretacoes = {...s.interpretacoes, [acao.versoId]: acao.significadoId};
      s.itemSelecionado = null; s.feedback = null; return s;
    }
    case 'SELECIONAR_ITEM': {
      const jaSelecionado = s.itemSelecionado && s.itemSelecionado.id === acao.item.id;
      s.itemSelecionado = jaSelecionado ? null : acao.item;
      return s;
    }
    case 'VERIFICAR': {
      const fase = faseAtualDef();
      const rodada = rodadaAtual();
      let ok = true;
      if(fase.tipo === 'classificar'){ ok = rodada.cartas.every(c => s.classificacoes[c.id] === c.tipo); }
      else if(fase.tipo === 'ordenar'){ ok = rodada.passosCorretos.every((texto, i) => s.ordemAtual[i] === texto); }
      else if(fase.tipo === 'interpretar'){ ok = rodada.versos.every(v => s.interpretacoes[v.id] === v.significadoId); }

      if(ok){
        s.feedback = {tipo:'ok', texto: '📡 Sinal decodificado com sucesso!'};
        s.resolvidoNaRodada = true;
        s.rodadasResolvidasNaFase = s.rodadasResolvidasNaFase + 1;
        s.pontos = s.pontos + 10;
        tocarSom('ok');
      } else {
        s.feedback = {tipo:'erro', texto: '🚨 Ruído na transmissão! Revise as classificações.'};
        s.vidas = Math.max(0, s.vidas - 1);
        tocarSom('erro');
        if(s.vidas === 0){ s.gameOver = true; }
      }
      return s;
    }
    case 'PROXIMA_RODADA': {
      pararFala();
      const fase = faseAtualDef();
      const proximo = s.rodadaIndex + 1;
      s.classificacoes = {}; s.ordemAtual = {}; s.interpretacoes = {};
      s.itemSelecionado = null; s.feedback = null; s.resolvidoNaRodada = false;
      s.itensEmbaralhados = null; s._significadosCache = null;

      if(proximo >= fase.dados.length){
        s.rodadaIndex = 0; s.ordemRodadas = null; s.rodadasResolvidasNaFase = 0;
        if(s.faseIndex + 1 >= s.ordemFases.length){ s.jogoFinalizado = true; }
        else { s.faseIndex = s.faseIndex + 1; }
      } else {
        s.rodadaIndex = proximo;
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
  if (acao.tipo === 'VERIFICAR' && estado.resolvidoNaRodada) return;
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
    c.style.left = Math.random()*100+'vw';
    c.style.background = cores[Math.floor(Math.random()*cores.length)];
    c.style.animationDuration = (1.6+Math.random()*1.2)+'s';
    c.style.width = (6+Math.random()*6)+'px';
    document.body.appendChild(c);
    setTimeout(()=>c.remove(), 3000);
  }
}

const app = document.getElementById('app');

function render(){
  if(estado.gameOver){ renderGameOver(); return; }
  if(estado.jogoFinalizado){ renderFinal(); return; }

  garantirEmbaralhamentoRodada();
  const fase = faseAtualDef();
  const rodada = rodadaAtual();
  const totalRodadas = fase.dados.length;
  const progresso = Math.round((estado.rodadasResolvidasNaFase/totalRodadas)*100);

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
      ${estado.ordemFases.map((_,i)=>`
        <div class="marcador-fase"><div class="preenchido" style="width:${i<estado.faseIndex?100:(i===estado.faseIndex?progresso:0)}%"></div></div>
      `).join('')}
    </div>

    <div class="painel">
      <div class="titulo-fase">Setor ${estado.faseIndex+1}/3 · ${fase.nome} · Transmissão ${estado.rodadaIndex+1}/${totalRodadas}</div>
      <div class="instrucao">${fase.instrucao}</div>
      <div class="console">
        ${fase.tipo === 'classificar' ? renderClassificar(rodada) : ''}
        ${fase.tipo === 'ordenar' ? renderOrdenar(rodada) : ''}
        ${fase.tipo === 'interpretar' ? renderInterpretar(rodada) : ''}
      </div>

      <div class="feedback ${estado.feedback?estado.feedback.tipo:''}">${estado.feedback?estado.feedback.texto:'&nbsp;'}</div>

      <div class="linha-acoes">
        ${estado.resolvidoNaRodada
          ? `<button class="acao btn-continuar" id="btnContinuar">Continuar ➜</button>`
          : `<button class="acao btn-verificar" id="btnVerificar">Escanear</button>`}
        <button class="acao btn-reiniciar" id="btnReiniciar">Reiniciar</button>
      </div>
    </div>
  `;

  ligarEventosComuns();
  if(fase.tipo === 'classificar') ligarEventosClassificar();
  if(fase.tipo === 'ordenar') ligarEventosOrdenar(rodada);
  if(fase.tipo === 'interpretar') ligarEventosInterpretar();

  if(estado.feedback && estado.feedback.tipo==='ok' && !estado._confeteDisparado){
    dispararConfete();
    estado._confeteDisparado = true;
  }
  if(!estado.feedback) estado._confeteDisparado = false;
}

function renderClassificar(rodada){
  const cartas = estado.itensEmbaralhados;
  return `
    <div class="mesa-cartas">
      ${cartas.map(c => {
        const classificado = estado.classificacoes[c.id];
        if(classificado) return '';
        const sel = estado.itemSelecionado && estado.itemSelecionado.id === c.id;
        return `<div class="cartao ${sel ? 'selecionado' : ''}" draggable="true" data-carta-id="${c.id}" data-tipo-correto="${c.tipo}">🔎 ${c.texto}</div>`;
      }).join('')}
    </div>
    <div class="zonas">
      <div class="tubo fato" data-tipo="fato">
        <div class="icone">📡</div>
        <div>FATO</div>
        <div class="contador">${Object.entries(estado.classificacoes).filter(([id,t])=>t==='fato').length} recebido(s)</div>
        ${Object.entries(estado.classificacoes).filter(([id,t])=>t==='fato').map(([id])=>{
          const carta = cartas.find(c=>c.id===id);
          return `<div class="cartao" style="cursor:pointer;font-size:0.8rem;" data-desfazer="${id}">${carta.texto}</div>`;
        }).join('')}
      </div>
      <div class="tubo opiniao" data-tipo="opiniao">
        <div class="icone">💭</div>
        <div>OPINIÃO</div>
        <div class="contador">${Object.entries(estado.classificacoes).filter(([id,t])=>t==='opiniao').length} recebido(s)</div>
        ${Object.entries(estado.classificacoes).filter(([id,t])=>t==='opiniao').map(([id])=>{
          const carta = cartas.find(c=>c.id===id);
          return `<div class="cartao" style="cursor:pointer;font-size:0.8rem;" data-desfazer="${id}">${carta.texto}</div>`;
        }).join('')}
      </div>
    </div>
  `;
}

function renderOrdenar(rodada){
  const passos = estado.itensEmbaralhados;
  const usados = new Set(Object.values(estado.ordemAtual));
  return `
    <h3 style="font-size:1rem; margin-bottom:10px; color:#b9c2f0; text-align:center;">${rodada.titulo}</h3>
    <div class="lista-ordenacao">
      ${rodada.passosCorretos.map((_, pos) => `
        <div class="linha-passo">
          <div class="num-passo">${pos+1}</div>
          <div class="slot-passo" data-posicao="${pos}">${estado.ordemAtual[pos] || 'Toque para posicionar o passo'}</div>
        </div>
      `).join('')}
    </div>
    <div class="mesa-cartas">
      ${passos.filter(p => !usados.has(p.texto)).map(p => {
        const sel = estado.itemSelecionado && estado.itemSelecionado.texto === p.texto;
        return `<div class="cartao ${sel ? 'selecionado' : ''}" draggable="true" data-passo-texto="${encodeURIComponent(p.texto)}">${p.texto}</div>`;
      }).join('')}
    </div>
  `;
}

function renderInterpretar(rodada){
  const versos = estado.itensEmbaralhados;
  const significadosEmbaralhados = estado._significadosCache || (estado._significadosCache = embaralhar(rodada.significados));
  return `
    <div class="mesa-cartas">
      ${versos.map(v => {
        if(estado.interpretacoes[v.id]) return '';
        const sel = estado.itemSelecionado && estado.itemSelecionado.versoId === v.id;
        return `<div class="cartao ${sel ? 'selecionado' : ''}" draggable="true" data-verso-id="${v.id}">${v.texto}</div>`;
      }).join('')}
    </div>
    <div class="significados">
      ${significadosEmbaralhados.map(m => {
        const versoAssociado = Object.entries(estado.interpretacoes).find(([vid,mid]) => mid===m.id);
        return `
          <div class="zona-significado" data-significado-id="${m.id}">
            <div class="rotulo">Sentido</div>
            <div>${m.texto}</div>
            ${versoAssociado ? `<div style="margin-top:6px; font-size:0.85rem; color:var(--amarelo);">↳ ${versos.find(v=>v.id===versoAssociado[0]).texto}</div>` : ''}
          </div>
        `;
      }).join('')}
    </div>
  `;
}

function renderFinal(){
  app.innerHTML = `
    <header>
      <div class="grupo-esquerda">
        <button class="botao-icone" id="btnHome" title="Início"><img src="images/home.png" alt="Início"></button>
        <div class="placar-pontos"><span class="estrela">⭐</span> ${estado.pontos} pts</div>
      </div>
    </header>
    <div class="tela-final">
      <h2>🏆 Todos os sinais decodificados!</h2>
      <p>Você dominou fato x opinião, leitura de manuais e interpretação poética!</p>
      <div class="estrelas">⭐⭐⭐</div>
      <div class="linha-acoes">
        <button class="acao btn-reiniciar" id="btnReiniciar">Jogar Novamente</button>
      </div>
    </div>
  `;
  document.getElementById('btnReiniciar').addEventListener('click', ()=>dispatch({tipo:'REINICIAR'}));
  document.getElementById('btnHome').addEventListener('click', ()=>dispatch({tipo:'REINICIAR'}));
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
      <h2>📴 Sinal perdido!</h2>
      <p>As vidas acabaram, mas a tripulação cósmica sempre tenta de novo!</p>
      <div class="linha-acoes">
        <button class="acao btn-reiniciar" id="btnReiniciar">Tentar Novamente</button>
      </div>
    </div>
  `;
  document.getElementById('btnReiniciar').addEventListener('click', ()=>dispatch({tipo:'REINICIAR'}));
  document.getElementById('btnHome').addEventListener('click', ()=>dispatch({tipo:'REINICIAR'}));
}

function ligarEventosComuns(){
  document.getElementById('btnHome').addEventListener('click', ()=>dispatch({tipo:'REINICIAR'}));
  document.getElementById('btnVoz').addEventListener('click', falarConteudoTela);
  const btnV = document.getElementById('btnVerificar');
  if(btnV) btnV.addEventListener('click', ()=>dispatch({tipo:'VERIFICAR'}));
  const btnC = document.getElementById('btnContinuar');
  if(btnC) btnC.addEventListener('click', ()=>dispatch({tipo:'PROXIMA_RODADA'}));
  document.getElementById('btnReiniciar').addEventListener('click', ()=>dispatch({tipo:'REINICIAR'}));
}

function ligarEventosClassificar(){
  document.querySelectorAll('.cartao[data-carta-id]').forEach(cartaEl=>{
    const id = cartaEl.dataset.cartaId;
    const tipoCorreto = cartaEl.dataset.tipoCorreto;
    cartaEl.addEventListener('click', ()=>{
      const jaSel = estado.itemSelecionado && estado.itemSelecionado.id===id;
      document.querySelectorAll('.cartao.selecionado').forEach(el=>el.classList.remove('selecionado'));
      if(jaSel){ estado.itemSelecionado=null; }
      else { estado.itemSelecionado={id, tipoCorreto}; cartaEl.classList.add('selecionado'); }
    });
    cartaEl.addEventListener('dragstart', e=>{
      e.dataTransfer.setData('text/cartaId', id);
      cartaEl.classList.add('arrastando');
    });
    cartaEl.addEventListener('dragend', ()=>cartaEl.classList.remove('arrastando'));
  });

  document.querySelectorAll('.tubo').forEach(tuboEl=>{
    const tipoTubo = tuboEl.dataset.tipo;
    tuboEl.addEventListener('click', (e)=>{
      if(e.target.closest('[data-desfazer]')){
        dispatch({tipo:'DESFAZER_CLASSIFICACAO', cartaId: e.target.closest('[data-desfazer]').dataset.desfazer});
        return;
      }
      if(estado.itemSelecionado){
        dispatch({tipo:'CLASSIFICAR_CARTA', cartaId: estado.itemSelecionado.id, tipoEscolhido: tipoTubo});
      }
    });
    tuboEl.addEventListener('dragover', e=>{ e.preventDefault(); tuboEl.classList.add('destaque'); });
    tuboEl.addEventListener('dragleave', ()=>tuboEl.classList.remove('destaque'));
    tuboEl.addEventListener('drop', e=>{
      e.preventDefault();
      tuboEl.classList.remove('destaque');
      const cartaId = e.dataTransfer.getData('text/cartaId');
      if(cartaId) dispatch({tipo:'CLASSIFICAR_CARTA', cartaId, tipoEscolhido: tipoTubo});
    });
  });
}

function ligarEventosOrdenar(rodada){
  document.querySelectorAll('.cartao[data-passo-texto]').forEach(cartaEl=>{
    const texto = decodeURIComponent(cartaEl.dataset.passoTexto);
    cartaEl.addEventListener('click', ()=>{
      const jaSel = estado.itemSelecionado && estado.itemSelecionado.texto===texto;
      document.querySelectorAll('.cartao.selecionado').forEach(el=>el.classList.remove('selecionado'));
      if(jaSel){ estado.itemSelecionado=null; }
      else { estado.itemSelecionado={texto}; cartaEl.classList.add('selecionado'); }
    });
    cartaEl.addEventListener('dragstart', e=>{
      e.dataTransfer.setData('text/passoTexto', texto);
      cartaEl.classList.add('arrastando');
    });
    cartaEl.addEventListener('dragend', ()=>cartaEl.classList.remove('arrastando'));
  });

  document.querySelectorAll('.slot-passo').forEach(slotEl=>{
    const posicao = slotEl.dataset.posicao;
    slotEl.addEventListener('click', ()=>{
      if(estado.ordemAtual[posicao]){ dispatch({tipo:'REMOVER_PASSO', posicao}); return; }
      if(estado.itemSelecionado && estado.itemSelecionado.texto){
        dispatch({tipo:'COLOCAR_PASSO', posicao, texto: estado.itemSelecionado.texto});
      }
    });
    slotEl.addEventListener('dragover', e=>{ e.preventDefault(); slotEl.classList.add('destaque'); });
    slotEl.addEventListener('dragleave', ()=>slotEl.classList.remove('destaque'));
    slotEl.addEventListener('drop', e=>{
      e.preventDefault();
      slotEl.classList.remove('destaque');
      const texto = e.dataTransfer.getData('text/passoTexto');
      if(texto) dispatch({tipo:'COLOCAR_PASSO', posicao, texto});
    });
  });
}

function ligarEventosInterpretar(){
  document.querySelectorAll('.cartao[data-verso-id]').forEach(cartaEl=>{
    const id = cartaEl.dataset.versoId;
    cartaEl.addEventListener('click', ()=>{
      const jaSel = estado.itemSelecionado && estado.itemSelecionado.versoId===id;
      document.querySelectorAll('.cartao.selecionado').forEach(el=>el.classList.remove('selecionado'));
      if(jaSel){ estado.itemSelecionado=null; }
      else { estado.itemSelecionado={versoId:id}; cartaEl.classList.add('selecionado'); }
    });
    cartaEl.addEventListener('dragstart', e=>{
      e.dataTransfer.setData('text/versoId', id);
      cartaEl.classList.add('arrastando');
    });
    cartaEl.addEventListener('dragend', ()=>cartaEl.classList.remove('arrastando'));
  });

  document.querySelectorAll('.zona-significado').forEach(zonaEl=>{
    const significadoId = zonaEl.dataset.significadoId;
    zonaEl.addEventListener('click', ()=>{
      if(estado.itemSelecionado && estado.itemSelecionado.versoId){
        dispatch({tipo:'INTERPRETAR', versoId: estado.itemSelecionado.versoId, significadoId});
      }
    });
    zonaEl.addEventListener('dragover', e=>{ e.preventDefault(); zonaEl.classList.add('destaque'); });
    zonaEl.addEventListener('dragleave', ()=>zonaEl.classList.remove('destaque'));
    zonaEl.addEventListener('drop', e=>{
      e.preventDefault();
      zonaEl.classList.remove('destaque');
      const versoId = e.dataTransfer.getData('text/versoId');
      if(versoId) dispatch({tipo:'INTERPRETAR', versoId, significadoId});
    });
  });
}

/* INIT */
render();
