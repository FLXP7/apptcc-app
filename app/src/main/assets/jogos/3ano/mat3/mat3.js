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

const IMG_ITEM = "assets/estrela.png";

const $ = (id) => document.getElementById(id);
const elQuestion = $("question");
const elBoard    = $("board");
const elDica     = $("dica");
const elContador = $("contador");
const elFeedback = $("feedback");
const elProgress = $("progress");
const elScore    = $("score-num");
const btnConferir = $("btn-conferir");
const hearts     = [...document.querySelectorAll(".heart")];
const btnSom     = $("btn-som");

let pontos, vidas, indice, rodada, travado, selecionados;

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
  [196.00, 246.94, 293.66],
  [164.81, 196.00, 246.94],
  [261.63, 329.63, 392.00],
  [293.66, 369.99, 440.00],
];
let compasso = 0;

function tocarCompasso(t0) {
  const acorde = ACORDES[compasso % ACORDES.length];
  const passo = 0.5;
  acorde.forEach((f) => nota(f / 2, t0, passo * 8, "triangle", 0.18, musicaGain));
  const ordem = [0, 1, 2, 1, 0, 1, 2, 1];
  ordem.forEach((n, i) => nota(acorde[n] * 2, t0 + i * passo, passo * 1.3, "sine", 0.2, musicaGain));
  if (compasso % 4 === 3) nota(acorde[1] * 4, t0 + passo * 5, passo * 2, "triangle", 0.08, musicaGain);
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

function somClique(ligou) {
  if (!ctx) return;
  const t = ctx.currentTime;
  nota(ligou ? 660 : 440, t, 0.12, "square", 0.08);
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

const PARTES = {
  2:  { nome: "a metade",         dica: "Metade: dividir em 2 grupos iguais" },
  3:  { nome: "a terça parte",    dica: "Terça parte: dividir em 3 grupos iguais" },
  4:  { nome: "a quarta parte",   dica: "Quarta parte: dividir em 4 grupos iguais" },
  5:  { nome: "a quinta parte",   dica: "Quinta parte: dividir em 5 grupos iguais" },
  10: { nome: "a décima parte",   dica: "Décima parte: dividir em 10 grupos iguais" },
};

let usados = [];

function gerarRodada(i) {
  if (i === 0) usados = [];

  const divisores = i < 2 ? [2, 5, 10] : i < 5 ? [2, 3, 4, 5, 10] : [3, 4, 5, 10, 2];
  const maxTotal = i < 2 ? 12 : i < 5 ? 20 : 30;
  const anterior = usados.length ? usados[usados.length - 1].d : null;

  let d, k, total, tentativas = 0;
  do {
    const opcoes = divisores.filter((x) => x !== anterior);
    d = opcoes[rnd(0, opcoes.length - 1)];
    const kMax = Math.floor(maxTotal / d);
    const kMin = d === 10 ? 1 : 2;
    k = rnd(kMin, Math.max(kMin, kMax));
    total = d * k;
    tentativas++;
  } while (
    tentativas < 50 &&
    (total > 30 || usados.some((u) => u.total === total))
  );
  usados.push({ d, total });
  const parte = PARTES[d];
  return {
    d, total, alvo: k,
    texto: `Separe ${parte.nome} das ${total} estrelas`,
    dica: parte.dica,
    fala: `Separe ${parte.nome} das ${total} estrelas. Toque nas estrelas e depois em conferir.`,
  };
}

function atualizarHUD() {
  elScore.textContent = pontos;
  hearts.forEach((h, i) => h.classList.toggle("perdido", i >= vidas));
}

function atualizarContador() {
  elContador.textContent = `Separadas: ${selecionados.size}`;
  btnConferir.disabled = selecionados.size === 0;
}

function mostrarRodada() {
  travado = false;
  selecionados = new Set();
  rodada = gerarRodada(indice);
  elProgress.textContent = `Rodada ${indice + 1} de ${TOTAL_RODADAS}`;
  elQuestion.textContent = rodada.texto;
  elDica.textContent = rodada.dica;
  elFeedback.textContent = "";
  elFeedback.className = "";
  elBoard.innerHTML = "";

  for (let n = 0; n < rodada.total; n++) {
    const b = document.createElement("button");
    b.className = "item";
    b.setAttribute("aria-label", `Estrela ${n + 1}`);
    b.innerHTML = `<img src="${IMG_ITEM}" alt="">`;
    b.addEventListener("click", () => alternar(b, n));
    elBoard.appendChild(b);
  }
  atualizarContador();
  setTimeout(() => falar(rodada.fala), 300);
}

function alternar(botao, n) {
  if (travado) return;
  if ("speechSynthesis" in window) speechSynthesis.cancel();
  const ligou = !selecionados.has(n);
  if (ligou) selecionados.add(n); else selecionados.delete(n);
  botao.classList.toggle("sel", ligou);
  somClique(ligou);
  atualizarContador();
}

function conferir() {
  if (travado || selecionados.size === 0) return;
  travado = true;
  if ("speechSynthesis" in window) speechSynthesis.cancel();
  const itens = [...elBoard.children];
  itens.forEach((b) => (b.disabled = true));
  btnConferir.disabled = true;

  if (selecionados.size === rodada.alvo) {
    itens.forEach((b) => { if (b.classList.contains("sel")) b.classList.add("certo"); });
    pontos += PONTOS_POR_RODADA;
    window.LudikoGame?.correct();
    atualizarHUD();
    elFeedback.textContent = `Muito bem! ${rodada.total} ÷ ${rodada.d} = ${rodada.alvo}`;
    elFeedback.className = "ok";
    somAcerto();
    setTimeout(proxima, 2200);
  } else {
    vidas = Math.max(0, vidas - 1);
    window.LudikoGame?.wrong();
    const coracao = hearts[Math.max(0, vidas)];
    if (coracao) {
      coracao.classList.add("bate");
      setTimeout(() => coracao.classList.remove("bate"), 400);
    }
    itens.forEach((b) => { if (b.classList.contains("sel")) b.classList.add("errado"); });
    atualizarHUD();
    elFeedback.textContent =
      `Ops! ${rodada.total} ÷ ${rodada.d} = ${rodada.alvo}. Eram ${rodada.alvo} estrelas.`;
    elFeedback.className = "err";
    somErro();
    setTimeout(() => falar(`Ops! Eram ${rodada.alvo} estrelas.`), 500);
    setTimeout(proxima, 3200);
  }
}

function proxima() {
  indice++;
  if (vidas <= 0) return fim(false);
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
  $("end-title").textContent = venceu ? "Parabéns!" : "Acabaram as vidas!";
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
btnConferir.addEventListener("click", conferir);

btnSom.addEventListener("click", () => {
  if (!rodada) return;
  falar(rodada.fala);
});

$("btn-home").addEventListener("click", leaveGame);
