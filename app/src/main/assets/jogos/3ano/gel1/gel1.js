const TOTAL_PERGUNTAS = 10;
const PONTOS_POR_ACERTO = 10;
const VIDAS_INICIAIS = 3;
let partidaEncerrada = false;
const ludikoFinishOriginal = window.LudikoGame?.finish?.bind(window.LudikoGame);
if (window.LudikoGame && ludikoFinishOriginal) {
  window.LudikoGame.finish = (concluido, vidasInformadas) => {
    const restantes = typeof vidas === "number"
      ? Math.max(0, vidas)
      : (typeof vidasInformadas === "number" ? vidasInformadas : VIDAS_INICIAIS);
    ludikoFinishOriginal(Boolean(concluido), restantes);
  };
}

function pararMusica() {
  if (musicaTimer) {
    clearInterval(musicaTimer);
    musicaTimer = null;
  }
}

function leaveGame() {
  if ("speechSynthesis" in window) speechSynthesis.cancel();
  pararMusica();
  if (typeof limparCeu === "function") limparCeu();
  const restantes = typeof vidas === "number" ? Math.max(0, vidas) : VIDAS_INICIAIS;
  window.LudikoGame?.finish(false, restantes);
  window.LudikoGame?.home();
}
window.leaveGame = leaveGame;

const COTA = { "Ciências": 5, "Geografia": 3, "História": 2 };
const CLASSE_AREA = { "Ciências": "ciencias", "Geografia": "geografia", "História": "historia" };

const mc = (area, texto, certa, erradas, expl) => ({ tipo: "mc", area, texto, certa, erradas, expl });
const vf = (area, texto, verdade, expl) => ({ tipo: "vf", area, texto, verdade, expl });

const BANCO = [

  mc("Ciências", "O que acontece com um objeto quando ele produz som?",
    "Ele vibra", ["Ele fica parado", "Ele esfria", "Ele brilha"],
    "O som nasce da vibração dos objetos, como a pele do tambor ou a corda do violão."),
  vf("Ciências", "Quando batemos em um tambor, a pele dele vibra e produz som.", true,
    "Isso mesmo! Sem vibração, não existe som."),
  vf("Ciências", "O som é produzido quando o objeto fica totalmente parado.", false,
    "É o contrário: o som nasce da vibração do objeto."),

  mc("Ciências", "Como se chama o material que deixa a luz passar, como o vidro de uma janela?",
    "Transparente", ["Opaco", "Pesado", "Áspero"],
    "Materiais transparentes deixam a luz passar, e por isso conseguimos ver através deles."),
  mc("Ciências", "A sombra aparece quando a luz encontra um objeto...",
    "Opaco, que não deixa a luz passar", ["Transparente, que deixa a luz passar", "Que produz som", "Que é muito pesado"],
    "Objetos opacos bloqueiam a luz, e atrás deles se forma a sombra."),
  mc("Ciências", "O que acontece com a luz quando ela bate em um espelho?",
    "Ela é refletida, ou seja, volta", ["Ela vira som", "Ela desaparece", "Ela vira água"],
    "Superfícies polidas, como o espelho, refletem a luz. Por isso nos vemos nele."),

  mc("Ciências", "Qual destes cuidados protege os nossos olhos?",
    "Não olhar diretamente para o Sol", ["Ler no escuro", "Ficar bem pertinho da tela do celular", "Esfregar os olhos com a mão suja"],
    "O Sol forte machuca os olhos. Também é bom ler com boa luz e lavar as mãos."),
  mc("Ciências", "O que pode prejudicar a nossa audição?",
    "Usar fone com o volume muito alto", ["Beber água", "Dormir cedo", "Comer frutas"],
    "Sons muito altos, por muito tempo, podem machucar os ouvidos."),
  vf("Ciências", "Colocar objetos pontudos no ouvido é bom para limpá-lo.", false,
    "Não! Isso pode machucar. Se o ouvido doer, procure um médico."),

  mc("Ciências", "Os animais que se alimentam só de plantas são chamados de...",
    "Herbívoros", ["Carnívoros", "Aquáticos", "Voadores"],
    "A vaca e o coelho são herbívoros. Já a onça, que come carne, é carnívora."),
  mc("Ciências", "Qual destes animais se desloca voando?",
    "Beija-flor", ["Peixe", "Cobra", "Cavalo"],
    "O beija-flor tem asas e voa. O peixe nada, a cobra rasteja e o cavalo corre."),
  mc("Ciências", "Como a cobra se desloca?",
    "Rastejando", ["Voando", "Pulando como o sapo", "Correndo com quatro patas"],
    "A cobra não tem patas e rasteja pelo chão."),
  vf("Ciências", "Os peixes respiram debaixo da água usando as brânquias.", true,
    "As brânquias, também chamadas de guelras, retiram o oxigênio que está na água."),

  mc("Ciências", "Qual destes animais nasce de um ovo?",
    "Galinha", ["Cachorro", "Cavalo", "Vaca"],
    "Aves como a galinha nascem de ovos. Já o cachorro, o cavalo e a vaca nascem da barriga da mãe."),
  mc("Ciências", "O que a lagarta faz antes de virar borboleta?",
    "Forma um casulo", ["Cria penas", "Vira um peixe", "Volta a ser um ovo"],
    "A lagarta se transforma dentro do casulo e depois sai como borboleta."),
  vf("Ciências", "Os seres humanos nascem, crescem e envelhecem.", true,
    "Todos os seres vivos mudam ao longo da vida, inclusive as pessoas."),
  vf("Ciências", "Todos os animais nascem de ovos.", false,
    "Alguns nascem de ovos, como as aves. Outros nascem da barriga da mãe, como o cachorro e as pessoas."),

  mc("Ciências", "Qual destes animais tem o corpo coberto de penas?",
    "Papagaio", ["Cachorro", "Peixe", "Jacaré"],
    "As aves, como o papagaio, têm penas e bico."),
  mc("Ciências", "O corpo dos peixes é coberto por...",
    "Escamas", ["Penas", "Pelos", "Folhas"],
    "As escamas protegem o corpo da maioria dos peixes."),
  mc("Ciências", "Qual destes animais tem antenas?",
    "Formiga", ["Galinha", "Cachorro", "Tartaruga"],
    "Insetos, como a formiga, a abelha e a borboleta, têm antenas."),
  vf("Ciências", "A abelha tem seis patas e antenas.", true,
    "Os insetos têm seis patas e, em geral, duas antenas."),
  vf("Ciências", "As aves, como o papagaio, têm o corpo coberto de escamas.", false,
    "As aves têm penas. As escamas cobrem os peixes e as cobras."),

  mc("Ciências", "Qual é o formato da Terra?",
    "Parecido com uma bola", ["Plano como um prato", "Quadrado como uma caixa", "Triangular"],
    "A Terra tem formato esférico, parecido com uma bola."),
  mc("Ciências", "Qual objeto representa o planeta Terra em formato de bola?",
    "Globo terrestre", ["Régua", "Relógio", "Calendário"],
    "O globo terrestre é uma representação da Terra. Os mapas também representam o planeta."),
  vf("Ciências", "Na superfície da Terra existe mais terra firme do que água.", false,
    "A maior parte da superfície do planeta é coberta por água, como oceanos e mares."),

  mc("Ciências", "Qual astro é a principal fonte de luz e calor da Terra?",
    "Sol", ["Lua", "Júpiter", "Cometa"],
    "O Sol ilumina e aquece o nosso planeta."),
  mc("Ciências", "Quando conseguimos ver melhor as estrelas no céu?",
    "À noite, quando está escuro", ["Ao meio-dia", "De tarde, com Sol forte", "Só quando chove"],
    "De dia a luz do Sol é tão forte que não conseguimos ver as estrelas."),
  vf("Ciências", "A Lua tem luz própria, como o Sol.", false,
    "A Lua não produz luz. Ela brilha porque reflete a luz do Sol."),

  mc("Ciências", "Qual tipo de solo deixa a água passar mais depressa?",
    "Arenoso, com muita areia", ["Argiloso, com muita argila", "Todos deixam igual", "Nenhum deixa a água passar"],
    "A areia tem partículas maiores, e a água escorre por ela com facilidade."),
  vf("Ciências", "Solos diferentes podem ter cores e texturas diferentes.", true,
    "Cada solo tem cor, cheiro e textura próprios. Podemos comparar amostras para ver as diferenças."),

  mc("Ciências", "Qual é a importância do solo para a vida?",
    "Nele crescem as plantas que nos dão alimento", ["Ele não serve para nada", "Serve só para pisar", "Serve só para brincar"],
    "É do solo que vêm as plantas, e muitos alimentos dependem delas."),
  vf("Ciências", "O solo é usado para plantar alimentos e também para retirar materiais, como areia e argila.", true,
    "O solo tem muitos usos: agricultura, construção e extração de materiais."),

  mc("Geografia", "Uma paisagem natural é aquela...",
    "Que quase não foi modificada pelas pessoas", ["Cheia de prédios e ruas", "Feita só por máquinas", "Que só existe nas cidades"],
    "Uma mata, uma cachoeira ou uma praia deserta são exemplos de paisagens naturais."),
  mc("Geografia", "Qual destas paisagens foi modificada pelas pessoas?",
    "Uma cidade com ruas e prédios", ["Uma cachoeira na mata", "Uma floresta fechada", "Um rio no meio da mata"],
    "As pessoas constroem casas, ruas e prédios, e assim transformam a paisagem."),
  mc("Geografia", "Qual destes alimentos é cultivado, ou seja, plantado pelas pessoas?",
    "Arroz", ["Petróleo", "Ferro", "Areia"],
    "O arroz é plantado e colhido na agricultura. Petróleo, ferro e areia são extraídos da natureza."),
  mc("Geografia", "O trabalho de plantar e colher alimentos se chama...",
    "Agricultura", ["Mineração", "Construção", "Comércio"],
    "A agricultura produz alimentos, como grãos, frutas e verduras."),
  mc("Geografia", "Qual destas atividades é mais comum no campo?",
    "Plantar e criar animais", ["Dirigir ônibus na cidade", "Trabalhar em uma loja de shopping", "Atender em um banco"],
    "No campo, o trabalho costuma estar ligado à terra: plantar, colher e criar animais."),
  mc("Geografia", "Em um mapa, para que serve a legenda?",
    "Explicar o significado dos símbolos e das cores", ["Mostrar a hora", "Desenhar o céu", "Contar as pessoas"],
    "A legenda é como um dicionário do mapa: diz o que cada símbolo representa."),
  vf("Geografia", "Povos indígenas e quilombolas são comunidades tradicionais, com modos de vida próprios.", true,
    "Existem muitos modos de viver, e cada comunidade tem sua cultura e seus costumes."),
  mc("Geografia", "Na coleta seletiva, a lixeira azul é para...",
    "Papel", ["Plástico", "Vidro", "Metal"],
    "Azul é papel, vermelho é plástico, verde é vidro e amarelo é metal."),
  mc("Geografia", "Os três erres ajudam a cuidar do planeta. Quais são eles?",
    "Reduzir, reutilizar e reciclar", ["Reduzir, retirar e reformar", "Recolher, rasgar e remover", "Rodar, remar e rever"],
    "Reduzir o consumo, reutilizar objetos e reciclar materiais diminuem o lixo."),
  mc("Geografia", "Qual destas atitudes ajuda a economizar água?",
    "Fechar a torneira enquanto escova os dentes", ["Tomar banhos bem demorados", "Deixar a mangueira ligada", "Lavar a calçada com mangueira"],
    "Pequenos cuidados do dia a dia evitam o desperdício de água."),
  vf("Geografia", "Devemos cuidar da água porque a água limpa para beber é limitada.", true,
    "A água potável pode acabar se for desperdiçada ou poluída. Todos precisam cuidar dela."),
  vf("Geografia", "Deixar a torneira aberta enquanto escovamos os dentes ajuda a economizar água.", false,
    "Isso gasta muita água. O certo é fechar a torneira e abri-la só para enxaguar."),
  vf("Geografia", "O minério de ferro é plantado e colhido, como o arroz.", false,
    "O arroz é cultivado na agricultura. O minério de ferro é extraído da terra."),

  mc("História", "O que é patrimônio histórico e cultural?",
    "Lugares, construções e tradições importantes para a memória de um povo", ["Dinheiro guardado no banco", "Roupas que não usamos mais", "Objetos recém-comprados"],
    "Museus, igrejas antigas, festas e músicas tradicionais fazem parte do patrimônio."),
  vf("História", "Igrejas antigas, museus e festas tradicionais podem ser patrimônio cultural de uma cidade.", true,
    "O patrimônio ajuda a contar a história e a cultura do lugar onde vivemos."),
  mc("História", "Os nomes de ruas, praças e monumentos servem para...",
    "Lembrar pessoas e fatos importantes do lugar", ["Marcar a hora", "Esconder informações", "Apenas enfeitar a cidade"],
    "Muitos nomes homenageiam pessoas ou acontecimentos da história da cidade."),
  mc("História", "Como podemos descobrir como era a nossa cidade no passado?",
    "Vendo fotografias antigas e conversando com pessoas mais velhas", ["Olhando só a previsão do tempo", "Lendo o cardápio de um restaurante", "Não é possível descobrir"],
    "Fotos, jornais, documentos e a memória das pessoas são fontes de história."),
  mc("História", "Qual destes é um espaço público?",
    "Praça", ["O quarto da sua casa", "A cozinha da sua casa", "O quintal de uma casa"],
    "Espaços públicos, como praças e ruas, podem ser usados por todas as pessoas."),
  vf("História", "Uma área de conservação ambiental serve para proteger a natureza.", true,
    "Nesses lugares a natureza é preservada para as pessoas de hoje e do futuro."),
  vf("História", "O quarto da sua casa é um espaço público.", false,
    "O quarto é um espaço da casa, que é privado. Espaços públicos, como praças e ruas, são de todos."),
  vf("História", "Hoje, no campo, as pessoas também usam tecnologia, como tratores e celulares.", true,
    "A tecnologia chegou ao campo e à cidade, e mudou as formas de trabalhar."),
  mc("História", "Quando pessoas de vários lugares e culturas vivem na mesma cidade, temos...",
    "Diversidade cultural", ["Poluição", "Silêncio", "Falta de história"],
    "Povos indígenas, africanos, europeus e imigrantes ajudaram a formar as cidades brasileiras."),
];

const $ = (id) => document.getElementById(id);
const elQuestion = $("question");
const elAnswers  = $("answers");
const elSubtit   = $("subtitulo");
const elArea     = $("area");
const elProgress = $("progress");
const elScore    = $("score-num");
const elResposta = $("resposta");
const elFeedback = $("feedback");
const elExplica  = $("explica");
const btnCont    = $("btn-continuar");
const hearts     = [...document.querySelectorAll(".heart")];
const btnSom     = $("btn-som");

let pontos, vidas, indice, acertos, perguntas, atual, opcoes, travado;

let ctx = null, master = null, musicaGain = null, musicaTimer = null;

function iniciarAudio() {
  if (ctx) return;
  ctx = new (window.AudioContext || window.webkitAudioContext)();
  master = ctx.createGain();
  master.gain.value = 0.9;
  master.connect(ctx.destination);
  musicaGain = ctx.createGain();
  musicaGain.gain.value = 0.16;
  musicaGain.connect(master);
}

function nota(freq, inicio, dur, tipo = "sine", vol = 0.3, destino = master) {
  const o = ctx.createOscillator();
  const g = ctx.createGain();
  o.type = tipo;
  o.frequency.value = freq;
  g.gain.setValueAtTime(0, inicio);
  g.gain.linearRampToValueAtTime(vol, inicio + 0.02);
  g.gain.exponentialRampToValueAtTime(0.001, inicio + dur);
  o.connect(g).connect(destino);
  o.start(inicio);
  o.stop(inicio + dur + 0.05);
}

const ACORDES = [
  [174.61, 220.00, 261.63],
  [196.00, 261.63, 329.63],
  [220.00, 293.66, 349.23],
  [233.08, 293.66, 349.23],
];
let compasso = 0;

function tocarCompasso(t0) {
  const acorde = ACORDES[compasso % ACORDES.length];
  const passo = 0.5;
  acorde.forEach((f) => nota(f / 2, t0, passo * 8, "triangle", 0.18, musicaGain));
  const ordem = [0, 1, 2, 1, 2, 1, 0, 1];
  ordem.forEach((n, i) => nota(acorde[n] * 2, t0 + i * passo, passo * 1.3, "sine", 0.2, musicaGain));
  if (compasso % 4 === 1) nota(acorde[2] * 4, t0 + passo * 4, passo * 2, "triangle", 0.08, musicaGain);
  compasso++;
}

function iniciarMusica() {
  if (musicaTimer || !ctx) return;
  let proximo = ctx.currentTime + 0.1;
  const agendar = () => {
    while (proximo < ctx.currentTime + 4.5) {
      tocarCompasso(proximo);
      proximo += 4;
    }
  };
  agendar();
  musicaTimer = setInterval(agendar, 1000);
}

function somAcerto() {
  if (!ctx) return;
  const t = ctx.currentTime;
  [523.25, 659.25, 783.99, 1046.5].forEach((f, i) => nota(f, t + i * 0.09, 0.3, "square", 0.12));
}
function somErro() {
  if (!ctx) return;
  const t = ctx.currentTime;
  nota(220, t, 0.25, "sawtooth", 0.15);
  nota(165, t + 0.2, 0.4, "sawtooth", 0.15);
}
function somVitoria() {
  if (!ctx) return;
  const t = ctx.currentTime;
  [523.25, 659.25, 783.99, 659.25, 783.99, 1046.5].forEach((f, i) =>
    nota(f, t + i * 0.14, 0.4, "square", 0.12));
}

let vozPtBr = null;
function escolherVoz() {
  const vozes = speechSynthesis.getVoices();
  vozPtBr = vozes.find((v) => v.lang === "pt-BR") ||
            vozes.find((v) => v.lang.startsWith("pt")) || null;
}
if ("speechSynthesis" in window) {
  escolherVoz();
  speechSynthesis.onvoiceschanged = escolherVoz;
}

function falar(texto) {
  if (!("speechSynthesis" in window)) return;
  if ("speechSynthesis" in window) speechSynthesis.cancel();
  const u = new SpeechSynthesisUtterance(texto);
  u.lang = "pt-BR";
  if (vozPtBr) u.voice = vozPtBr;
  u.rate = 0.9;
  u.pitch = 1.1;
  u.onstart = () => { btnSom.classList.add("falando"); if (musicaGain) musicaGain.gain.value = 0.06; };
  u.onend = u.onerror = () => { btnSom.classList.remove("falando"); if (musicaGain) musicaGain.gain.value = 0.16; };
  speechSynthesis.speak(u);
}

const rnd = (a, b) => Math.floor(Math.random() * (b - a + 1)) + a;

function embaralhar(arr) {
  for (let i = arr.length - 1; i > 0; i--) {
    const j = rnd(0, i);
    [arr[i], arr[j]] = [arr[j], arr[i]];
  }
  return arr;
}

function escolher(pool, n) {
  return embaralhar([...pool]).slice(0, n);
}

function sortearPartida() {
  const lista = [];
  for (const [area, n] of Object.entries(COTA)) {
    lista.push(...escolher(BANCO.filter((q) => q.area === area), n));
  }
  return embaralhar(lista);
}

function montarOpcoes(q) {
  if (q.tipo === "vf") {
    return [
      { texto: "Verdadeiro", correta: q.verdade === true },
      { texto: "Falso",      correta: q.verdade === false },
    ];
  }
  return embaralhar([
    { texto: q.certa, correta: true },
    ...q.erradas.map((t) => ({ texto: t, correta: false })),
  ]);
}

function atualizarHUD() {
  elScore.textContent = pontos;
  hearts.forEach((h, i) => h.classList.toggle("perdido", i >= vidas));
}

function textoFalado(q, ops) {
  if (q.tipo === "vf") return `Verdadeiro ou falso? ${q.texto}`;
  const letras = ["A", "B", "C", "D"];
  return `${q.texto} ` + ops.map((o, i) => `Opção ${letras[i]}: ${o.texto}.`).join(" ");
}

function mostrarPergunta() {
  travado = false;
  atual = perguntas[indice];
  opcoes = montarOpcoes(atual);

  elProgress.textContent = `Pergunta ${indice + 1} de ${TOTAL_PERGUNTAS}`;
  elArea.textContent = atual.area;
  elArea.className = `chip ${CLASSE_AREA[atual.area]}`;
  elSubtit.hidden = atual.tipo !== "vf";
  elQuestion.textContent = atual.texto;
  elResposta.classList.add("hidden");
  elAnswers.innerHTML = "";
  elAnswers.className = atual.tipo === "vf" ? "vf" : "";

  const letras = ["A", "B", "C", "D"];
  opcoes.forEach((op, i) => {
    const b = document.createElement("button");
    b.className = "ans";
    b.innerHTML = atual.tipo === "vf"
      ? `<span class="txt"></span>`
      : `<span class="letra">${letras[i]}</span><span class="txt"></span>`;
    b.querySelector(".txt").textContent = op.texto;
    b.addEventListener("click", () => responder(b, op));
    elAnswers.appendChild(b);
  });

  atual.fala = textoFalado(atual, opcoes);
  setTimeout(() => falar(atual.fala), 300);
}

function responder(botao, op) {
  if (travado) return;
  travado = true;
  if ("speechSynthesis" in window) speechSynthesis.cancel();

  const botoes = [...elAnswers.children];
  botoes.forEach((b) => (b.disabled = true));
  botoes.forEach((b, i) => { if (opcoes[i].correta) b.classList.add("certa"); else if (b !== botao) b.classList.add("apagada"); });

  let msg;
  if (op.correta) {
    acertos++;
    pontos += PONTOS_POR_ACERTO;
    window.LudikoGame?.correct();
    msg = "Muito bem!";
    elFeedback.className = "ok";
    somAcerto();
  } else {
    botao.classList.add("errada");
    vidas = Math.max(0, vidas - 1);
    window.LudikoGame?.wrong();
    const coracao = hearts[Math.max(0, vidas)];
    if (coracao) {
      coracao.classList.add("bate");
      setTimeout(() => coracao.classList.remove("bate"), 400);
    }
    const certa = opcoes.find((o) => o.correta).texto;
    msg = atual.tipo === "vf"
      ? `Ops! Essa afirmação é ${atual.verdade ? "verdadeira" : "falsa"}.`
      : `Ops! A resposta certa é: ${certa}.`;
    elFeedback.className = "err";
    somErro();
  }
  atualizarHUD();

  elFeedback.textContent = msg;
  elExplica.textContent = atual.expl;
  btnCont.textContent = indice === TOTAL_PERGUNTAS - 1 || vidas <= 0 ? "Ver resultado" : "Continuar";
  elResposta.classList.remove("hidden");
  btnCont.focus({ preventScroll: false });

  setTimeout(() => falar(`${msg.replace("", "")} ${atual.expl}`), 600);
}

function proxima() {
  if ("speechSynthesis" in window) speechSynthesis.cancel();
  indice++;
  if (vidas <= 0) return fim(false);
  if (indice >= TOTAL_PERGUNTAS) return fim(true);
  mostrarPergunta();
}

function fim(venceu) {
  if (partidaEncerrada) return;
  partidaEncerrada = true;
  pararMusica();
  if (typeof limparCeu === "function") limparCeu();
  window.LudikoGame?.finish(Boolean(venceu), Math.max(0, vidas));
  const estrelas = venceu ? Math.max(1, Math.round((acertos / TOTAL_PERGUNTAS) * 3)) : 0;
  $("end-title").textContent = venceu ? "Parabéns!" : "Acabaram as vidas!";
  $("end-text").textContent = venceu
    ? `Você acertou ${acertos} de ${TOTAL_PERGUNTAS} perguntas e fez ${pontos} pontos.`
    : `Você acertou ${acertos} perguntas e fez ${pontos} pontos. Tente de novo, você consegue!`;
  const caixa = $("end-stars");
  caixa.innerHTML = "";
  if (venceu) {
    for (let i = 0; i < 3; i++) {
      const img = document.createElement("img");
      img.src = "assets/estrela.png";
      img.alt = "Estrela";
      if (i >= estrelas) img.classList.add("apagada");
      caixa.appendChild(img);
    }
    somVitoria();
  } else {
    somErro();
  }
  $("overlay-end").classList.remove("hidden");
  falar(venceu
    ? `Parabéns! Você acertou ${acertos} de ${TOTAL_PERGUNTAS} perguntas!`
    : "Acabaram as vidas. Tente de novo!");
}

function iniciarJogo() {
  partidaEncerrada = false;
  window.LudikoGame?.start();
  pontos = 0;
  acertos = 0;
  vidas = VIDAS_INICIAIS;
  indice = 0;
  perguntas = sortearPartida();
  atualizarHUD();
  $("overlay-start").classList.add("hidden");
  $("overlay-end").classList.add("hidden");
  mostrarPergunta();
}

$("btn-start").addEventListener("click", () => {
  iniciarAudio();
  iniciarMusica();
  iniciarJogo();
});
$("btn-restart").addEventListener("click", () => location.reload());
btnCont.addEventListener("click", proxima);

btnSom.addEventListener("click", () => {
  if (!atual) return;
  falar(atual.fala);
});

$("btn-home").addEventListener("click", leaveGame);
