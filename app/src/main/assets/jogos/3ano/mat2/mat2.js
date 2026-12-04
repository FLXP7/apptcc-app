const TOTAL_RODADAS = 8;
const PONTOS_POR_RODADA = 10;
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
const elCards    = $("cards");
const elSlots    = $("slots");
const elFeedback = $("feedback");
const elProgress = $("progress");
const elScore    = $("score-num");
const hearts     = [...document.querySelectorAll(".heart")];
const btnSom     = $("btn-som");

let pontos, vidas, indice, rodada, travado, proximoPasso;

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
  [293.66, 369.99, 440.00],
  [246.94, 293.66, 369.99],
  [196.00, 246.94, 293.66],
  [220.00, 277.18, 329.63],
];
let compasso = 0;

function tocarCompasso(t0) {
  const acorde = ACORDES[compasso % ACORDES.length];
  const passo = 0.5;
  acorde.forEach((f) => nota(f / 2, t0, passo * 8, "triangle", 0.18, musicaGain));
  const ordem = [0, 2, 1, 2, 0, 2, 1, 2];
  ordem.forEach((n, i) => nota(acorde[n] * 2, t0 + i * passo, passo * 1.3, "sine", 0.2, musicaGain));
  if (compasso % 2 === 0) nota(acorde[2] * 4, t0 + passo * 3, passo * 2, "triangle", 0.08, musicaGain);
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
function somToque(n) {
  if (!ctx) return;
  const t = ctx.currentTime;
  nota(440 * Math.pow(1.122, n), t, 0.25, "square", 0.1);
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

function gerarRodada(i) {

  const qtd = i < 2 ? 3 : i < 5 ? 4 : 5;
  const max = i < 2 ? 99 : i < 4 ? 999 : 9999;
  const min = i < 2 ? 10 : i < 4 ? 100 : 1000;
  const crescente = i % 2 === 0 ? true : Math.random() < 0.5;

  const valores = new Set();
  while (valores.size < qtd) valores.add(rnd(min, max));
  const lista = [...valores];

  const certa = [...lista].sort((a, b) => (crescente ? a - b : b - a));
  let mistura;
  do {
    mistura = [...lista].sort(() => Math.random() - 0.5);
  } while (mistura.every((v, k) => v === certa[k]));

  const instrucao = crescente
    ? "Toque nos números do menor para o maior."
    : "Toque nos números do maior para o menor.";
  return {
    crescente, certa, mistura,
    texto: crescente ? "Do MENOR para o MAIOR" : "Do MAIOR para o MENOR",
    fala: `${instrucao} Os números são: ${mistura.join(", ")}.`,
  };
}

function atualizarHUD() {
  elScore.textContent = pontos;
  hearts.forEach((h, i) => h.classList.toggle("perdido", i >= vidas));
}

function mostrarRodada() {
  travado = false;
  proximoPasso = 0;
  rodada = gerarRodada(indice);
  elProgress.textContent = `Rodada ${indice + 1} de ${TOTAL_RODADAS}`;
  elQuestion.textContent = rodada.texto;
  elFeedback.textContent = "";
  elFeedback.className = "";
  elCards.innerHTML = "";
  elSlots.innerHTML = "";

  rodada.mistura.forEach((valor) => {
    const b = document.createElement("button");
    b.className = "num";
    b.textContent = valor;
    b.addEventListener("click", () => tocar(b, valor));
    elCards.appendChild(b);
  });
  rodada.certa.forEach(() => {
    const s = document.createElement("div");
    s.className = "slot";
    s.textContent = "?";
    elSlots.appendChild(s);
  });
  setTimeout(() => falar(rodada.fala), 300);
}

function tocar(botao, valor) {
  if (travado) return;

  if (valor === rodada.certa[proximoPasso]) {
    if ("speechSynthesis" in window) speechSynthesis.cancel();
    botao.disabled = true;
    botao.classList.add("usado");
    const slot = elSlots.children[proximoPasso];
    slot.textContent = valor;
    slot.classList.add("cheio");
    somToque(proximoPasso);
    proximoPasso++;

    if (proximoPasso === rodada.certa.length) {
      travado = true;
      pontos += PONTOS_POR_RODADA;
      window.LudikoGame?.correct();
      atualizarHUD();
      elFeedback.textContent = "Muito bem!";
      elFeedback.className = "ok";
      setTimeout(somAcerto, 250);
      setTimeout(proxima, 1700);
    }
  } else {

    vidas = Math.max(0, vidas - 1);
    window.LudikoGame?.wrong();
    const coracao = hearts[Math.max(0, vidas)];
    if (coracao) {
      coracao.classList.add("bate");
      setTimeout(() => coracao.classList.remove("bate"), 400);
    }
    botao.classList.add("errado");
    setTimeout(() => botao.classList.remove("errado"), 450);
    somErro();
    atualizarHUD();
    elFeedback.textContent = "Ops! Esse não é o próximo. Tente de novo!";
    elFeedback.className = "err";
    if (vidas <= 0) {
      travado = true;
      setTimeout(() => fim(false), 1200);
    } else {
      setTimeout(() => falar("Ops! Tente de novo."), 400);
    }
  }
}

function proxima() {
  indice++;
  if (indice >= TOTAL_RODADAS) return fim(true);
  mostrarRodada();
}

function fim(venceu) {
  if (partidaEncerrada) return;
  partidaEncerrada = true;
  pararMusica();
  if (typeof limparCeu === "function") limparCeu();
  window.LudikoGame?.finish(Boolean(venceu), Math.max(0, vidas));
  const total = TOTAL_RODADAS * PONTOS_POR_RODADA;
  const estrelas = venceu ? Math.max(1, Math.round((pontos / total) * 3)) : 0;
  $("end-title").textContent = venceu ? "Parabéns! " : "Acabaram as vidas!";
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
  mostrarRodada();
}

$("btn-start").addEventListener("click", () => {
  iniciarAudio();
  iniciarMusica();
  iniciarJogo();
});
$("btn-restart").addEventListener("click", () => location.reload());

btnSom.addEventListener("click", () => {
  if (!rodada) return;
  falar(rodada.fala);
});

$("btn-home").addEventListener("click", leaveGame);
