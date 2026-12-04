const TOTAL_RODADAS = 6;
const PONTOS_FRASE = 10;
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
const elProgress = $("progress"), elMontagem = $("montagem"), elBanco = $("banco");
const elFeedback = $("feedback"), elScore = $("score-num");
const btnConferir = $("btn-conferir"), btnLimpar = $("btn-limpar");
const hearts = [...document.querySelectorAll(".heart")];
const btnSom = $("btn-som");
let pontos, vidas, indice, frases, travado, palavras, montadas, alvo;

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

const FRASES = [
  "O gato dorme no sofá da sala.",
  "Eu gosto de brincar na praça.",
  "A professora leu uma história.",
  "Minha família passeia no parque aos domingos.",
  "Os pássaros cantam de manhã.",
  "A Lua aparece no céu à noite.",
  "O agricultor colhe frutas na fazenda.",
  "Nós lavamos as mãos antes de comer.",
  "Você quer brincar comigo?",
  "Onde fica a biblioteca da escola?",
  "Que bolo gostoso a vovó fez!",
  "Eu escovo os dentes todos os dias.",
];

function atualizarHUD() {
  elScore.textContent = pontos;
  hearts.forEach((h, i) => h.classList.toggle("perdido", i >= vidas));
}

function mostrarRodada() {
  travado = false;
  alvo = frases[indice];
  const tokens = alvo.split(" ").map((t, i) => ({ id: i, t }));
  let novo, tent = 0;
  do { novo = embaralhar([...tokens]); tent++; }
  while (tent < 50 && novo.map((w) => w.t).join(" ") === alvo);
  palavras = novo;
  montadas = [];
  elProgress.textContent = `Rodada ${indice + 1} de ${TOTAL_RODADAS}`;
  elFeedback.textContent = "";
  elFeedback.className = "";
  elMontagem.className = "";
  render();
  setTimeout(() => falar("Monte a frase. Toque nas palavras na ordem certa."), 300);
}

function criarBotao(w) {
  const b = document.createElement("button");
  b.className = "palavra";
  b.textContent = w.t;
  return b;
}

function render() {
  elMontagem.innerHTML = "";
  elBanco.innerHTML = "";
  montadas.forEach((w) => {
    const b = criarBotao(w);
    b.addEventListener("click", () => devolver(w));
    elMontagem.appendChild(b);
  });
  palavras.forEach((w) => {
    const b = criarBotao(w);
    if (montadas.includes(w)) { b.classList.add("usada"); b.disabled = true; }
    else b.addEventListener("click", () => pegar(w));
    elBanco.appendChild(b);
  });
  btnConferir.disabled = travado || montadas.length !== palavras.length;
}

function pegar(w) {
  if (travado) return;
  montadas.push(w);
  somToque();
  render();
}
function devolver(w) {
  if (travado) return;
  montadas = montadas.filter((m) => m !== w);
  render();
}

function conferir() {
  if (travado || montadas.length !== palavras.length) return;
  const resposta = montadas.map((w) => w.t).join(" ");
  if (resposta === alvo) {
    travado = true;
    pontos += PONTOS_FRASE;
    window.LudikoGame?.correct();
    atualizarHUD();
    somAcerto();
    elMontagem.classList.add("certo");
    elFeedback.textContent = "Muito bem! A frase ficou certa!";
    elFeedback.className = "ok";
    btnConferir.disabled = true;
    falar(alvo);
    setTimeout(proxima, 2600);
  } else {
    vidas = Math.max(0, vidas - 1);
    window.LudikoGame?.wrong();
    const c = hearts[Math.max(0, vidas)];
    if (c) {
      c.classList.add("bate");
      setTimeout(() => c.classList.remove("bate"), 400);
    }
    somErro();
    atualizarHUD();
    elMontagem.classList.add("errado");
    elFeedback.textContent = "Ops! A frase não ficou certa. Tente de novo!";
    elFeedback.className = "err";
    if (vidas <= 0) { travado = true; btnConferir.disabled = true; setTimeout(() => fim(false), 1200); return; }
    setTimeout(() => { elMontagem.classList.remove("errado"); montadas = []; render(); }, 700);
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
  const estrelas = venceu ? Math.max(1, vidas) : 0;
  $("end-title").textContent = venceu ? "Parabéns! 🏆" : "Acabaram as vidas!";
  $("end-text").textContent = venceu
    ? `Você montou todas as frases e fez ${pontos} pontos.`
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

function iniciarJogo() {
  partidaEncerrada = false;
  window.LudikoGame?.start();
  pontos = 0;
  vidas = VIDAS_INICIAIS;
  indice = 0;
  frases = embaralhar([...FRASES]).slice(0, TOTAL_RODADAS);
  atualizarHUD();
  $("overlay-start").classList.add("hidden");
  $("overlay-end").classList.add("hidden");
  mostrarRodada();
}

$("btn-start").addEventListener("click", () => { iniciarAudio(); iniciarMusica(); iniciarJogo(); });
$("btn-restart").addEventListener("click", () => location.reload());
btnConferir.addEventListener("click", conferir);
btnLimpar.addEventListener("click", () => { if (!travado) { montadas = []; render(); } });
btnSom.addEventListener("click", () => falar(travado && alvo ? alvo : "Monte a frase. Toque nas palavras na ordem certa."));
$("btn-home").addEventListener("click", leaveGame);
