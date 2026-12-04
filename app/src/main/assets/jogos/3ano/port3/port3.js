const TOTAL_RODADAS = 4;
const CERTOS_POR_RODADA = 6;
const PONTOS_BALAO = 5;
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
const elProgress = $("progress"), elTitulo = $("titulo"), elCeu = $("ceu");
const elFeedback = $("feedback"), elScore = $("score-num");
const hearts = [...document.querySelectorAll(".heart")];
const btnSom = $("btn-som");
let pontos, vidas, indice, rodadas, travado, pegos, timer, atual;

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
const PASSO = 0.5;
const ACORDES = [
  [164.81, 196.00, 246.94], [261.63, 329.63, 392.00],
  [196.00, 246.94, 293.66], [293.66, 369.99, 440.00],
];
let compasso = 0;
function tocarCompasso(t0) {
  const acorde = ACORDES[compasso % ACORDES.length];
  acorde.forEach((f) => nota(f / 2, t0, PASSO * 8, "triangle", 0.18, musicaGain));
  [0, 2, 1, 2, 1, 2, 0, 2].forEach((n, i) => nota(acorde[n] * 2, t0 + i * PASSO, PASSO * 1.3, "sine", 0.2, musicaGain));
  if (compasso % 2 === 1) nota(acorde[1] * 4, t0 + PASSO * 5, PASSO * 2, "triangle", 0.08, musicaGain);
  compasso++;
}
function iniciarMusica() {
  if (musicaTimer || !ctx) return;
  let proximo = ctx.currentTime + 0.1;
  const agendar = () => {
    while (proximo < ctx.currentTime + 4.5) { tocarCompasso(proximo); proximo += PASSO * 8; }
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
  [523.25, 659.25, 783.99, 659.25, 783.99, 1046.5].forEach((f, i) => nota(f, t + i * 0.14, 0.4, "square", 0.12));
}
function somToque() {
  if (!ctx) return;
  nota(660, ctx.currentTime, 0.12, "square", 0.08);
}

let vozPtBr = null;
function escolherVoz() {
  const vozes = speechSynthesis.getVoices();
  vozPtBr = vozes.find((v) => v.lang === "pt-BR") || vozes.find((v) => v.lang.startsWith("pt")) || null;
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

function atualizarHUD() {
  elScore.textContent = pontos;
  hearts.forEach((h, i) => h.classList.toggle("perdido", i >= vidas));
}

function perderVida() {
  vidas = Math.max(0, vidas - 1);
  const c = hearts[Math.max(0, vidas)];
  if (c) {
    c.classList.add("bate");
    setTimeout(() => c.classList.remove("bate"), 400);
  }
  somErro();
  atualizarHUD();
  return vidas <= 0;
}
function fim(venceu, msgVenceu) {
  if (partidaEncerrada) return;
  partidaEncerrada = true;
  pararMusica();
  if (typeof limparCeu === "function") limparCeu();
  window.LudikoGame?.finish(Boolean(venceu), Math.max(0, vidas));
  const estrelas = venceu ? Math.max(1, vidas) : 0;
  $("end-title").textContent = venceu ? "Parabéns! 🏆" : "Acabaram as vidas!";
  $("end-text").textContent = venceu
    ? `${msgVenceu} Você fez ${pontos} pontos.`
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
  } else somErro();
  $("overlay-end").classList.remove("hidden");
  falar(venceu ? `Parabéns! Você fez ${pontos} pontos!` : "Acabaram as vidas. Tente de novo!");
}
$("btn-start").addEventListener("click", () => { iniciarAudio(); iniciarMusica(); iniciarJogo(); });
$("btn-restart").addEventListener("click", () => location.reload());
btnSom.addEventListener("click", () => falarInstrucao());
$("btn-home").addEventListener("click", leaveGame);

const RODADAS = [
  { titulo: "Estoure só os VERBOS", certas: ["pular", "correr", "cantar", "brincar", "escrever", "comer", "dormir"],
    erradas: ["mesa", "bonito", "gato", "feliz", "casa", "grande", "livro"] },
  { titulo: "Estoure só os SUBSTANTIVOS", certas: ["gato", "escola", "mesa", "livro", "flor", "bola", "janela"],
    erradas: ["bonito", "pular", "feliz", "correr", "grande", "cantar", "alegre"] },
  { titulo: "Estoure só os ADJETIVOS", certas: ["bonito", "grande", "feliz", "alegre", "pequeno", "forte", "doce"],
    erradas: ["gato", "pular", "mesa", "correr", "livro", "cantar", "casa"] },
  { titulo: "Estoure só o que está no PLURAL", certas: ["flores", "bolas", "gatos", "casas", "livros", "carros", "estrelas"],
    erradas: ["flor", "bola", "gato", "casa", "livro", "carro", "estrela"] },
  { titulo: "Estoure só as palavras que RIMAM com “pão”", certas: ["mão", "chão", "feijão", "leão", "balão", "limão", "irmão"],
    erradas: ["pato", "casa", "luz", "mesa", "bola", "gato", "sapo"] },
];
const CORES = ["#4a82c4", "#3f9b4f", "#c77d10", "#8a63c9", "#d6457a", "#2a9d8f"];

function falarInstrucao() { falar(atual ? atual.titulo : "Estoure só os balões certos."); }

function limparCeu() {
  clearInterval(timer);
  elCeu.querySelectorAll(".balao, .pop").forEach((e) => e.remove());
}

function mostrarRodada() {
  travado = false; pegos = 0;
  atual = rodadas[indice];
  limparCeu();
  elTitulo.textContent = atual.titulo;
  elFeedback.textContent = ""; elFeedback.className = "";
  atualizarProgresso();
  setTimeout(() => falar(atual.titulo), 300);
  timer = setInterval(soltar, 950);
  soltar();
}

function atualizarProgresso() {
  elProgress.textContent = `Rodada ${indice + 1} de ${TOTAL_RODADAS} · Certos: ${pegos}/${CERTOS_POR_RODADA}`;
}

const pick = (arr) => arr[rnd(0, arr.length - 1)];

function soltar() {
  if (travado || document.hidden || elCeu.querySelectorAll(".balao").length >= 7) return;
  const certo = Math.random() < 0.5;
  const palavra = certo ? pick(atual.certas) : pick(atual.erradas);
  const b = document.createElement("button");
  b.className = "balao";
  b.textContent = palavra;
  b.style.background = pick(CORES);
  b.style.left = rnd(1, 76) + "%";
  b.style.setProperty("--alt", -(elCeu.clientHeight + 160) + "px");
  b.style.animationDuration = rnd(65, 90) / 10 + "s";
  b.addEventListener("animationend", () => b.remove());
  b.addEventListener("click", () => estourar(b, certo, palavra));
  elCeu.appendChild(b);
}

function efeito(b, ok) {
  const cr = elCeu.getBoundingClientRect(), br = b.getBoundingClientRect();
  const p = document.createElement("span");
  p.className = "pop";
  p.textContent = ok ? "✨" : "💥";
  p.style.left = br.left - cr.left + br.width / 2 + "px";
  p.style.top = br.top - cr.top + br.height / 2 + "px";
  elCeu.appendChild(p);
  setTimeout(() => p.remove(), 450);
  b.remove();
}

function estourar(b, certo, palavra) {
  if (travado) return;
  efeito(b, certo);
  if (certo) {
    pegos++; pontos += PONTOS_BALAO; window.LudikoGame?.correct(); atualizarHUD(); somAcerto(); atualizarProgresso();
    elFeedback.textContent = "Isso mesmo!"; elFeedback.className = "ok";
    if (pegos >= CERTOS_POR_RODADA) {
      travado = true; limparCeu();
      elFeedback.textContent = "Muito bem! Rodada completa!";
      setTimeout(proxima, 1800);
    }
  } else {
    elFeedback.textContent = `Ops! “${palavra}” não combina.`; elFeedback.className = "err";
    window.LudikoGame?.wrong();
    if (perderVida()) { travado = true; limparCeu(); setTimeout(() => fim(false), 900); }
  }
}

function proxima() {
  indice++;
  if (indice >= TOTAL_RODADAS) return fim(true, "Você estourou os balões certos.");
  mostrarRodada();
}

function iniciarJogo() {
  partidaEncerrada = false;
  window.LudikoGame?.start();
  pontos = 0; vidas = VIDAS_INICIAIS; indice = 0;
  rodadas = embaralhar([...RODADAS]).slice(0, TOTAL_RODADAS);
  atualizarHUD();
  $("overlay-start").classList.add("hidden");
  $("overlay-end").classList.add("hidden");
  mostrarRodada();
}
