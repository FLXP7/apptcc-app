const originalFinish = LudikoGame.finish.bind(LudikoGame);
LudikoGame.finish = (completed) => originalFinish(completed, estado.vidas);
function leaveGame() { LudikoGame.finish(false); LudikoGame.home(); }
document.addEventListener('click', event => {
  if (event.target.closest('#btnHome,#homeBtn,#btn-home')) {
    event.stopImmediatePropagation(); leaveGame();
  }
}, true);

/* ============================================================
   ESTADO E DADOS
   ============================================================ */
function embaralhar(array) {
  const a = array.slice();
  for (let i = a.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [a[i], a[j]] = [a[j], a[i]];
  }
  return a;
}

const POSES_DISPONIVEIS = [
  { id: 'pular', emoji: '🤸', rotulo: 'Pular' },
  { id: 'girar', emoji: '🌀', rotulo: 'Girar' },
  { id: 'abaixar', emoji: '🙇', rotulo: 'Abaixar' },
  { id: 'esticar', emoji: '🤾', rotulo: 'Esticar' }
];

const FASES = [
  {
    nome: 'Ensaio Suave', totalBatidas: 3, duracaoBatida: 850,
    cenas: [
      { partes: ['O sapo deu um pulo e caiu no', '{LACUNA}', '.'], rimaCorreta: 'lago', distratores: ['livro', 'tempo', 'caixa'], poseCorreta: 'pular' },
      { partes: ['A bailarina girou como um', '{LACUNA}', '.'], rimaCorreta: 'redemoinho', distratores: ['sapato', 'guarda-chuva', 'relógio'], poseCorreta: 'girar' },
      { partes: ['O gato se abaixou, quieto no seu', '{LACUNA}', '.'], rimaCorreta: 'cantinho', distratores: ['barulho', 'segredo', 'caminho'], poseCorreta: 'abaixar' }
    ]
  },
  {
    nome: 'Ritmo em Cena', totalBatidas: 4, duracaoBatida: 700,
    cenas: [
      { partes: ['O ator esticou os braços rumo ao', '{LACUNA}', '.'], rimaCorreta: 'céu', distratores: ['chão', 'papel', 'fogo'], poseCorreta: 'esticar' },
      { partes: ['O palhaço pulou alto e riu do seu', '{LACUNA}', '.'], rimaCorreta: 'tropeço', distratores: ['almoço', 'desenho', 'segredo'], poseCorreta: 'pular' },
      { partes: ['A marionete girou solta no', '{LACUNA}', '.'], rimaCorreta: 'ar', distratores: ['mar', 'pão', 'sol'], poseCorreta: 'girar' }
    ]
  },
  {
    nome: 'Apresentação Final', totalBatidas: 5, duracaoBatida: 600,
    cenas: [
      { partes: ['O dançarino se abaixou rente ao', '{LACUNA}', '.'], rimaCorreta: 'chão', distratores: ['vento', 'trem', 'café'], poseCorreta: 'abaixar' },
      { partes: ['A luz do palco fez o herói', '{LACUNA}', 'saltar.'], rimaCorreta: 'sem parar', distratores: ['de verdade', 'com cuidado', 'a explicar'], poseCorreta: 'pular' },
      { partes: ['A cortina esticou-se junto ao', '{LACUNA}', '.'], rimaCorreta: 'varal', distratores: ['jornal', 'sinal', 'portal'], poseCorreta: 'esticar' }
    ]
  }
];

function novoEstado() {
  return {
    ordemFases: embaralhar([0, 1, 2]),
    faseIndex: 0,
    ordemCenas: null,
    cenaIndex: 0,
    rimaEscolhida: null,
    poseEscolhida: null,
    tempoAcertado: false,
    batidaAtual: 0,
    batidaAlvo: 0,
    itemSelecionado: null,
    feedback: null,
    resolvidoNaCena: false,
    cenasResolvidasNaFase: 0,
    pontos: 0,
    vidas: 3,
    lendoTexto: false,
    jogoFinalizado: false,
    gameOver: false,
    rimasEmbaralhadas: null,
    posesEmbaralhadas: null,
    _alvoDefinido: null,
    _confeteDisparado: false
  };
}

let estado = novoEstado();
let intervalBatidaId = null;

function faseAtualDef() { return FASES[estado.ordemFases[estado.faseIndex]]; }
function cenaAtual() {
  const fase = faseAtualDef();
  const ordem = estado.ordemCenas || fase.cenas.map((_, i) => i);
  return fase.cenas[ordem[estado.cenaIndex]];
}

function garantirPreparoCena() {
  if (!estado.ordemCenas) {
    estado.ordemCenas = embaralhar(faseAtualDef().cenas.map((_, i) => i));
  }
  if (!estado.rimasEmbaralhadas) {
    const cena = cenaAtual();
    estado.rimasEmbaralhadas = embaralhar([cena.rimaCorreta, ...cena.distratores]);
  }
  if (!estado.posesEmbaralhadas) {
    estado.posesEmbaralhadas = embaralhar(POSES_DISPONIVEIS);
  }
  if (estado._alvoDefinido !== estado.cenaIndex + '-' + estado.faseIndex) {
    const fase = faseAtualDef();
    estado.batidaAlvo = Math.floor(Math.random() * fase.totalBatidas);
    estado.batidaAtual = 0;
    estado._alvoDefinido = estado.cenaIndex + '-' + estado.faseIndex;
  }
}

/* ============================================================
   ACSIBILIDADE: SÍNTESE DE VOZ (window.speechSynthesis)
   ============================================================ */
function pararLeitura() {
  if ('speechSynthesis' in window) {
    window.speechSynthesis.cancel();
  }
  estado.lendoTexto = false;
  const btnSom = document.getElementById('btnSom');
  if (btnSom) btnSom.classList.remove('falando');
}

function alternarLeitorTela() {
  if (!('speechSynthesis' in window)) {
    alert('Síntese de voz não é suportada neste navegador.');
    return;
  }

  if (window.speechSynthesis.speaking || estado.lendoTexto) {
    pararLeitura();
    return;
  }

  const fase = faseAtualDef();
  const cena = cenaAtual();
  const fraseCompleta = cena.partes.map(p => p === '{LACUNA}' ? (estado.rimaEscolhida || 'espaço em branco') : p).join(' ');
  const textoParaFalar = `Fase: ${fase.nome}. Instrução: Complete a rima, defina a pose do personagem e bata na estrela. Verso: ${fraseCompleta}.`;

  const utterance = new SpeechSynthesisUtterance(textoParaFalar);
  utterance.lang = 'pt-BR';
  utterance.rate = 0.95;

  utterance.onstart = () => {
    estado.lendoTexto = true;
    const btnSom = document.getElementById('btnSom');
    if (btnSom) btnSom.classList.add('falando');
  };

  utterance.onend = () => {
    estado.lendoTexto = false;
    const btnSom = document.getElementById('btnSom');
    if (btnSom) btnSom.classList.remove('falando');
  };

  utterance.onerror = () => {
    estado.lendoTexto = false;
    const btnSom = document.getElementById('btnSom');
    if (btnSom) btnSom.classList.remove('falando');
  };

  window.speechSynthesis.speak(utterance);
}

/* ============================================================
   REDUCER & DESPACHO
   ============================================================ */
function reducer(s, acao) {
  const est = { ...s };
  switch (acao.tipo) {
    case 'ESCOLHER_RIMA':
      est.rimaEscolhida = acao.valor;
      est.itemSelecionado = null;
      est.feedback = null;
      return est;
    case 'ESCOLHER_POSE':
      est.poseEscolhida = acao.valor;
      est.itemSelecionado = null;
      est.feedback = null;
      return est;
    case 'SELECIONAR_ITEM':
      est.itemSelecionado = (est.itemSelecionado && est.itemSelecionado.chave === acao.item.chave) ? null : acao.item;
      return est;
    case 'REGISTRAR_BATIDA':
      est.tempoAcertado = (acao.batidaClicada === est.batidaAlvo);
      return est;
    case 'VERIFICAR': {
      const cena = cenaAtual();
      const rimaOk = est.rimaEscolhida === cena.rimaCorreta;
      const poseOk = est.poseEscolhida === cena.poseCorreta;
      const tempoOk = est.tempoAcertado;

      if (rimaOk && poseOk && tempoOk) {
        est.feedback = { tipo: 'ok', texto: '🌟 Perfeito! Rima, pose e ritmo em sintonia!' };
        est.resolvidoNaCena = true;
        est.cenasResolvidasNaFase += 1;
        est.pontos += 10;
      } else {
        const erros = [];
        if (!rimaOk) erros.push('a rima');
        if (!poseOk) erros.push('a pose');
        if (!tempoOk) erros.push('o ritmo');
        est.feedback = { tipo: 'erro', texto: '🎭 Ajuste ' + erros.join(', ') + ' e tente novamente!' };
        est.vidas = Math.max(0, est.vidas - 1);
        if (est.vidas === 0) est.gameOver = true;
      }
      return est;
    }
    case 'PROXIMA_CENA': {
      pararLeitura();
      const fase = faseAtualDef();
      const proximo = est.cenaIndex + 1;
      est.rimaEscolhida = null;
      est.poseEscolhida = null;
      est.tempoAcertado = false;
      est.itemSelecionado = null;
      est.feedback = null;
      est.resolvidoNaCena = false;
      est.rimasEmbaralhadas = null;
      est.posesEmbaralhadas = null;
      est._alvoDefinido = null;

      if (proximo >= fase.cenas.length) {
        est.cenaIndex = 0;
        est.ordemCenas = null;
        est.cenasResolvidasNaFase = 0;
        if (est.faseIndex + 1 >= est.ordemFases.length) {
          est.jogoFinalizado = true;
        } else {
          est.faseIndex += 1;
        }
      } else {
        est.cenaIndex = proximo;
      }
      return est;
    }
    case 'REINICIAR':
      pararLeitura();
      return novoEstado();
    default:
      return est;
  }
}

function dispatch(acao) {
  if (acao.tipo === 'REINICIAR') { location.reload(); return; }
  if (estado.gameOver || estado.jogoFinalizado) return;
  if (acao.tipo === 'VERIFICAR' && estado.resolvidoNaCena) return;
  const beforePoints = estado.pontos, beforeLives = estado.vidas;
  estado = reducer(estado, acao);
  if (estado.pontos > beforePoints) LudikoGame.correct();
  if (estado.vidas < beforeLives) LudikoGame.wrong();
  if (estado.gameOver || estado.jogoFinalizado) LudikoGame.finish(!!estado.jogoFinalizado);
  render();
}

function dispararConfete() {
  const cores = ['#ffe27a', '#ffb3ba', '#b5f5cb', '#bfe3ff', '#d9c5ff'];
  for (let i = 0; i < 35; i++) {
    const c = document.createElement('div');
    c.className = 'confete';
    c.style.left = Math.random() * 100 + 'vw';
    c.style.background = cores[Math.floor(Math.random() * cores.length)];
    c.style.animationDuration = (1.5 + Math.random() * 1.2) + 's';
    c.style.width = (6 + Math.random() * 6) + 'px';
    document.body.appendChild(c);
    setTimeout(() => c.remove(), 2800);
  }
}

/* ============================================================
   CICLO DAS BATIDAS
   ============================================================ */
function iniciarLoopBatida() {
  if (intervalBatidaId) clearInterval(intervalBatidaId);
  const fase = faseAtualDef();
  intervalBatidaId = setInterval(() => {
    if (estado.jogoFinalizado || estado.gameOver || estado.resolvidoNaCena) return;
    estado.batidaAtual = (estado.batidaAtual + 1) % fase.totalBatidas;
    document.querySelectorAll('.batida').forEach((el, i) => {
      el.classList.toggle('aceso', i === estado.batidaAtual);
    });
  }, fase.duracaoBatida);
}

/* ============================================================
   RENDERIZAÇÃO
   ============================================================ */
const app = document.getElementById('app');

function render() {
  if (estado.gameOver) { renderGameOver(); return; }
  if (estado.jogoFinalizado) { renderFinal(); return; }

  garantirPreparoCena();
  const fase = faseAtualDef();
  const cena = cenaAtual();
  const totalCenas = fase.cenas.length;
  const progresso = Math.round((estado.cenasResolvidasNaFase / totalCenas) * 100);
  const classePersonagem = estado.poseEscolhida || '';

  app.innerHTML = `
    <header>
      <div class="hud-esquerda">
        <button class="btn-hud-icone" id="btnHome" title="Voltar ao início">
          <img src="images/home.png" alt="Início">
        </button>
        <button class="btn-hud-icone ${estado.lendoTexto ? 'falando' : ''}" id="btnSom" title="Ler tela em voz alta">
          <img src="images/somicone.png" alt="Leitor de tela">
        </button>
        <div class="pilula-pontos">
          <span class="estrela-icone">⭐</span>
          <span>${estado.pontos} pts</span>
        </div>
      </div>

      <div class="hud-vidas">
        ${[0, 1, 2].map(i => `
          <img src="images/vida.png" class="icone-vida ${i >= estado.vidas ? 'perdida' : ''}" alt="Vida">
        `).join('')}
      </div>
    </header>

    <div class="barra-fases">
      ${estado.ordemFases.map((_, i) => `
        <div class="marcador-fase">
          <div class="preenchido" style="width:${i < estado.faseIndex ? 100 : (i === estado.faseIndex ? progresso : 0)}%"></div>
        </div>
      `).join('')}
    </div>

    <main class="jogo-conteudo">
      <div class="cabecalho-texto">
        <div class="titulo-fase">Ato ${estado.faseIndex + 1}/3 · ${fase.nome} · Cena ${estado.cenaIndex + 1}/${totalCenas}</div>
        <div class="instrucao">Complete o verso com a rima certa, posicione o personagem e acerte a palma na estrela!</div>
      </div>

      <div class="palco">
        <div class="cortina-lateral esquerda"></div>
        <div class="cortina-lateral direita"></div>
        <div class="verso-frase">
          ${cena.partes.map(p => {
            if (p === '{LACUNA}') {
              const errado = estado.feedback && estado.feedback.tipo === 'erro' && estado.rimaEscolhida !== cena.rimaCorreta && estado.rimaEscolhida;
              return `<span class="lacuna ${estado.rimaEscolhida ? 'preenchida' : ''} ${errado ? 'errada' : ''}" id="lacunaRima">${estado.rimaEscolhida || '______'}</span>`;
            }
            return p;
          }).join(' ')}
        </div>
        <div class="personagem zona-pose" id="zonaPose" title="Toque ou solte uma pose aqui">
          <span class="${classePersonagem}" id="bonecoPersonagem">🧑‍🎤</span>
        </div>
      </div>

      <div class="secao-interativa">
        <div class="rotulo-secao">Rimas (Toque para selecionar ou arraste até a lacuna)</div>
        <div class="grupo-opcoes">
          ${estado.rimasEmbaralhadas.map(r => `
            <div class="rima ${estado.itemSelecionado && estado.itemSelecionado.chave === 'rima:' + r ? 'selecionada' : ''}" draggable="true" data-rima="${r}">${r}</div>
          `).join('')}
        </div>
      </div>

      <div class="secao-interativa">
        <div class="rotulo-secao">Poses corporais (Toque para selecionar ou arraste ao palco)</div>
        <div class="grupo-opcoes">
          ${estado.posesEmbaralhadas.map(p => `
            <div class="pose ${estado.itemSelecionado && estado.itemSelecionado.chave === 'pose:' + p.id ? 'selecionada' : ''}" draggable="true" data-pose="${p.id}" title="${p.rotulo}">${p.emoji}</div>
          `).join('')}
        </div>
      </div>

      <div class="compasso-container">
        <div class="fileira-batidas">
          ${Array.from({ length: fase.totalBatidas }).map((_, i) => `
            <div class="batida ${i === estado.batidaAtual ? 'aceso' : ''} ${i === estado.batidaAlvo ? 'alvo' : ''}"></div>
          `).join('')}
        </div>
        <button class="btn-bater" id="btnBater" ${estado.resolvidoNaCena ? 'disabled' : ''}>👏 Bater Palma!</button>
      </div>

      <div class="rodape-jogo">
        <div class="indicadores">
          <div class="indicador ${estado.rimaEscolhida === cena.rimaCorreta ? 'ativo' : ''}">✔ Rima</div>
          <div class="indicador ${estado.poseEscolhida === cena.poseCorreta ? 'ativo' : ''}">✔ Pose</div>
          <div class="indicador ${estado.tempoAcertado ? 'ativo' : ''}">✔ Ritmo</div>
        </div>

        <div class="feedback ${estado.feedback ? estado.feedback.tipo : ''}">
          ${estado.feedback ? estado.feedback.texto : '&nbsp;'}
        </div>

        <div class="linha-acoes">
          ${estado.resolvidoNaCena
            ? `<button class="acao btn-continuar" id="btnContinuar">Próxima Cena ➜</button>`
            : `<button class="acao btn-verificar" id="btnVerificar">Apresentar Cena</button>`}
          <button class="acao btn-reiniciar" id="btnReiniciar">Reiniciar</button>
        </div>
      </div>
    </main>
  `;

  ligarEventos();
  iniciarLoopBatida();

  if (estado.feedback && estado.feedback.tipo === 'ok' && !estado._confeteDisparado) {
    dispararConfete();
    estado._confeteDisparado = true;
  }
  if (!estado.feedback) estado._confeteDisparado = false;
}

function renderFinal() {
  pararLeitura();
  if (intervalBatidaId) clearInterval(intervalBatidaId);
  app.innerHTML = `
    <header>
      <div class="hud-esquerda">
        <button class="btn-hud-icone" id="btnHome"><img src="images/home.png" alt="Início"></button>
        <div class="pilula-pontos"><span class="estrela-icone">⭐</span> ${estado.pontos} pts</div>
      </div>
    </header>
    <div class="tela-fim">
      <h2>🏆 Grande Apresentação!</h2>
      <p>Você dominou todas as rimas, poses teatrais e o ritmo do palco com perfeição!</p>
      <div style="font-size: 3rem; margin: 10px 0;">⭐⭐⭐</div>
      <div class="linha-acoes">
        <button class="acao btn-continuar" id="btnReiniciar">Jogar Novamente</button>
      </div>
    </div>
  `;
  document.getElementById('btnReiniciar').addEventListener('click', () => dispatch({ tipo: 'REINICIAR' }));
  document.getElementById('btnHome').addEventListener('click', () => location.reload());
  dispararConfete();
}

function renderGameOver() {
  pararLeitura();
  if (intervalBatidaId) clearInterval(intervalBatidaId);
  app.innerHTML = `
    <header>
      <div class="hud-esquerda">
        <button class="btn-hud-icone" id="btnHome"><img src="images/home.png" alt="Início"></button>
        <div class="pilula-pontos"><span class="estrela-icone">⭐</span> ${estado.pontos} pts</div>
      </div>
    </header>
    <div class="tela-fim">
      <h2>🎬 Fim de Ensaio!</h2>
      <p>Não desanime! Todo grande artista ensaia várias vezes para brilhar no palco.</p>
      <div class="linha-acoes">
        <button class="acao btn-continuar" id="btnReiniciar">Tentar de Novo</button>
      </div>
    </div>
  `;
  document.getElementById('btnReiniciar').addEventListener('click', () => dispatch({ tipo: 'REINICIAR' }));
  document.getElementById('btnHome').addEventListener('click', () => location.reload());
}

/* ============================================================
   EVENTOS (TOUCH, CLICK & DRAG/DROP)
   ============================================================ */
function ligarEventos() {
  document.getElementById('btnHome').addEventListener('click', () => location.reload());
  document.getElementById('btnSom').addEventListener('click', alternarLeitorTela);

  const btnV = document.getElementById('btnVerificar');
  if (btnV) btnV.addEventListener('click', () => dispatch({ tipo: 'VERIFICAR' }));
  const btnC = document.getElementById('btnContinuar');
  if (btnC) btnC.addEventListener('click', () => dispatch({ tipo: 'PROXIMA_CENA' }));
  const btnR = document.getElementById('btnReiniciar');
  if (btnR) btnR.addEventListener('click', () => dispatch({ tipo: 'REINICIAR' }));

  const btnBater = document.getElementById('btnBater');
  if (btnBater) {
    btnBater.addEventListener('click', () => {
      dispatch({ tipo: 'REGISTRAR_BATIDA', batidaClicada: estado.batidaAtual });
      btnBater.classList.remove('acertou-pulso');
      void btnBater.offsetWidth;
      if (estado.tempoAcertado) btnBater.classList.add('acertou-pulso');
    });
  }

  /* Rimas */
  document.querySelectorAll('.rima').forEach(el => {
    const valor = el.dataset.rima;
    el.addEventListener('click', () => {
      const chave = 'rima:' + valor;
      dispatch({ tipo: 'SELECIONAR_ITEM', item: { chave, tipo: 'rima', valor } });
    });
    el.addEventListener('dragstart', e => {
      e.dataTransfer.setData('text/tipo', 'rima');
      e.dataTransfer.setData('text/valor', valor);
      el.classList.add('arrastando');
    });
    el.addEventListener('dragend', () => el.classList.remove('arrastando'));
  });

  /* Poses */
  document.querySelectorAll('.pose').forEach(el => {
    const valor = el.dataset.pose;
    el.addEventListener('click', () => {
      const chave = 'pose:' + valor;
      dispatch({ tipo: 'SELECIONAR_ITEM', item: { chave, tipo: 'pose', valor } });
    });
    el.addEventListener('dragstart', e => {
      e.dataTransfer.setData('text/tipo', 'pose');
      e.dataTransfer.setData('text/valor', valor);
      el.classList.add('arrastando');
    });
    el.addEventListener('dragend', () => el.classList.remove('arrastando'));
  });

  /* Zona Alvo Rima (Lacuna) */
  const lacunaEl = document.getElementById('lacunaRima');
  if (lacunaEl) {
    lacunaEl.addEventListener('click', () => {
      if (estado.itemSelecionado && estado.itemSelecionado.tipo === 'rima') {
        dispatch({ tipo: 'ESCOLHER_RIMA', valor: estado.itemSelecionado.valor });
      }
    });
    lacunaEl.addEventListener('dragover', e => e.preventDefault());
    lacunaEl.addEventListener('drop', e => {
      e.preventDefault();
      const tipo = e.dataTransfer.getData('text/tipo');
      const valor = e.dataTransfer.getData('text/valor');
      if (tipo === 'rima') dispatch({ tipo: 'ESCOLHER_RIMA', valor });
    });
  }

  /* Zona Alvo Pose (Personagem) */
  const zonaPoseEl = document.getElementById('zonaPose');
  if (zonaPoseEl) {
    zonaPoseEl.addEventListener('click', () => {
      if (estado.itemSelecionado && estado.itemSelecionado.tipo === 'pose') {
        dispatch({ tipo: 'ESCOLHER_POSE', valor: estado.itemSelecionado.valor });
      }
    });
    zonaPoseEl.addEventListener('dragover', e => {
      e.preventDefault();
      zonaPoseEl.classList.add('destaque');
    });
    zonaPoseEl.addEventListener('dragleave', () => zonaPoseEl.classList.remove('destaque'));
    zonaPoseEl.addEventListener('drop', e => {
      e.preventDefault();
      zonaPoseEl.classList.remove('destaque');
      const tipo = e.dataTransfer.getData('text/tipo');
      const valor = e.dataTransfer.getData('text/valor');
      if (tipo === 'pose') dispatch({ tipo: 'ESCOLHER_POSE', valor });
    });
  }
}

// Inicia a aplicação
render();
