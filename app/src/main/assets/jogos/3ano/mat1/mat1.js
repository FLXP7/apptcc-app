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

const $ = (id) => document.getElementById(id);
const elQuestion = $("question");
const elAnswers  = $("answers");
const elFeedback = $("feedback");
const elProgress = $("progress");
const elScore    = $("score-num");
const hearts     = [...document.querySelectorAll(".heart")];
const btnSom     = $("btn-som");

let pontos, vidas, indice, perguntaAtual, travado;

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
  [261.63, 329.63, 392.00],
  [220.00, 261.63, 329.63],
  [174.61, 220.00, 261.63],
  [196.00, 246.94, 293.66],
];
const MELODIA = [523.25, 587.33, 659.25, 784.0, 659.25, 587.33, 523.25, 392.0];
let compasso = 0;

function tocarCompasso(t0) {
  const acorde = ACORDES[compasso % ACORDES.length];
  const passo = 0.5;

  acorde.forEach((f) => nota(f / 2, t0, passo * 8, "triangle", 0.18, musicaGain));

  for (let i = 0; i < 8; i++) {
    nota(acorde[i % 3] * 2, t0 + i * passo, passo * 1.4, "sine", 0.22, musicaGain);
  }

  if (compasso % 2 === 1) {
    MELODIA.forEach((f, i) => {
      if (i % 2 === 0) nota(f, t0 + i * passo, passo * 1.8, "triangle", 0.12, musicaGain);
    });
  }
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

function gerarOpcoes(correta) {
  const set = new Set([correta]);
  const passos = [1, 2, 10, 5, 3, 20, 100];
  let tentativas = 0;
  while (set.size < 4 && tentativas++ < 60) {
    const d = passos[rnd(0, passos.length - 1)] * (Math.random() < 0.5 ? -1 : 1);
    const v = correta + d;
    if (v >= 0) set.add(v);
  }
  let extra = 1;
  while (set.size < 4) set.add(correta + extra++);
  return embaralhar([...set]);
}

const GERADORES = [

  () => {
    const a = rnd(120, 560), b = rnd(130, 420);
    return { texto: `${a} + ${b} = ?`, fala: `Quanto é ${a} mais ${b}?`, resp: a + b };
  },

  () => {
    const a = rnd(400, 950), b = rnd(100, a - 50);
    return { texto: `${a} − ${b} = ?`, fala: `Quanto é ${a} menos ${b}?`, resp: a - b };
  },

  () => {
    const a = [2, 3, 4, 5, 6, 10][rnd(0, 5)], b = rnd(2, 10);
    return { texto: `${a} × ${b} = ?`, fala: `Quanto é ${a} vezes ${b}?`, resp: a * b };
  },

  () => {
    const b = [2, 3, 4, 5, 10][rnd(0, 4)], r = rnd(2, 10);
    return { texto: `${b * r} ÷ ${b} = ?`, fala: `Quanto é ${b * r} dividido por ${b}?`, resp: r };
  },

  () => {
    const caixas = rnd(3, 8), por = [2, 3, 4, 5, 6][rnd(0, 4)];
    return {
      texto: `Ana tem ${caixas} caixas com ${por} lápis em cada. Quantos lápis ela tem?`,
      fala: `Ana tem ${caixas} caixas com ${por} lápis em cada caixa. Quantos lápis ela tem ao todo?`,
      resp: caixas * por,
    };
  },

  () => {
    const amigos = [2, 3, 4, 5][rnd(0, 3)], cada = rnd(3, 9);
    return {
      texto: `${amigos * cada} figurinhas serão repartidas entre ${amigos} amigos. Quantas cada um recebe?`,
      fala: `${amigos * cada} figurinhas serão repartidas igualmente entre ${amigos} amigos. Quantas figurinhas cada um recebe?`,
      resp: cada,
    };
  },

  () => {
    const tinha = rnd(50, 99), ganhou = rnd(15, 45);
    return {
      texto: `Pedro tinha ${tinha} bolinhas de gude e ganhou ${ganhou}. Com quantas ficou?`,
      fala: `Pedro tinha ${tinha} bolinhas de gude e ganhou mais ${ganhou}. Com quantas ele ficou?`,
      resp: tinha + ganhou,
    };
  },
];

function novaPergunta() {

  const g = GERADORES[(indice * 3 + rnd(0, 2)) % GERADORES.length];
  const p = g();
  p.opcoes = gerarOpcoes(p.resp);
  return p;
}

function atualizarHUD() {
  elScore.textContent = pontos;
  hearts.forEach((h, i) => h.classList.toggle("perdido", i >= vidas));
}

function mostrarPergunta() {
  travado = false;
  perguntaAtual = novaPergunta();
  elProgress.textContent = `Pergunta ${indice + 1} de ${TOTAL_PERGUNTAS}`;
  elQuestion.textContent = perguntaAtual.texto;
  elFeedback.textContent = "";
  elFeedback.className = "";
  elAnswers.innerHTML = "";
  perguntaAtual.opcoes.forEach((valor) => {
    const b = document.createElement("button");
    b.className = "ans";
    b.textContent = valor;
    b.addEventListener("click", () => responder(b, valor));
    elAnswers.appendChild(b);
  });
  setTimeout(() => falar(perguntaAtual.fala), 300);
}

function responder(botao, valor) {
  if (travado) return;
  travado = true;
  if ("speechSynthesis" in window) speechSynthesis.cancel();
  const botoes = [...elAnswers.children];
  botoes.forEach((b) => (b.disabled = true));

  if (valor === perguntaAtual.resp) {
    botao.classList.add("certa");
    pontos += PONTOS_POR_ACERTO;
    window.LudikoGame?.correct();
    elFeedback.textContent = "Muito bem!";
    elFeedback.className = "ok";
    somAcerto();
    atualizarHUD();
    setTimeout(proxima, 1400);
  } else {
    botao.classList.add("errada");
    vidas = Math.max(0, vidas - 1);
    window.LudikoGame?.wrong();
    const coracao = hearts[Math.max(0, vidas)];
    if (coracao) {
      coracao.classList.add("bate");
      setTimeout(() => coracao.classList.remove("bate"), 400);
    }
    elFeedback.textContent = `Ops! A resposta certa era ${perguntaAtual.resp}.`;
    elFeedback.className = "err";
    botoes.find((b) => Number(b.textContent) === perguntaAtual.resp)?.classList.add("certa");
    somErro();
    atualizarHUD();
    setTimeout(() => falar(`Ops! A resposta certa era ${perguntaAtual.resp}.`), 500);
    setTimeout(proxima, 2800);
  }
}

function proxima() {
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
  const total = TOTAL_PERGUNTAS * PONTOS_POR_ACERTO;
  const estrelas = venceu ? Math.max(1, Math.round((pontos / total) * 3)) : 0;
  $("end-title").textContent = venceu ? "Parabéns! 🏆" : "Acabaram as vidas!";
  $("end-text").textContent = venceu
    ? `Você fez ${pontos} pontos de ${total}.`
    : `Você fez ${pontos} pontos. Tente de novo, você consegue!`;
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
  falar(venceu ? `Parabéns! Você fez ${pontos} pontos!` : "Acabaram as vidas. Tente de novo!");
}

function iniciarJogo() {
  partidaEncerrada = false;
  window.LudikoGame?.start();
  pontos = 0;
  vidas = VIDAS_INICIAIS;
  indice = 0;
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

btnSom.addEventListener("click", () => {
  if (!perguntaAtual) return;
  falar(perguntaAtual.fala);
});

$("btn-home").addEventListener("click", leaveGame);
