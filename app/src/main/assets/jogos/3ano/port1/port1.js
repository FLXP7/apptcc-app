const TOTAL_RODADAS = 3;
const TAM = 8;
const PONTOS_PALAVRA = 5;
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
const elProgress = $("progress"), elTitulo = $("titulo"), elGrade = $("grade"), elLista = $("lista");
const elFeedback = $("feedback"), elScore = $("score-num");
const hearts = [...document.querySelectorAll(".heart")];
const btnSom = $("btn-som");
let pontos, vidas, indice, temas, travado, sel, grade, palavras, achadas;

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

const TEMAS = [
  { titulo: "Animais", palavras: ["GATO", "PATO", "COBRA", "SAPO", "VACA"] },
  { titulo: "Frutas", palavras: ["UVA", "PERA", "MANGA", "LIMÃO", "MAMÃO"] },
  { titulo: "Na escola", palavras: ["LÁPIS", "LIVRO", "RÉGUA", "CADERNO", "BORRACHA"] },
  { titulo: "O corpo humano", palavras: ["BRAÇO", "PERNA", "OLHO", "NARIZ", "DEDO"] },
  { titulo: "Céu e natureza", palavras: ["SOL", "LUA", "ESTRELA", "NUVEM", "CHUVA"] },
];
const semAcento = (s) => s.normalize("NFD").replace(/[\u0300-\u036f]/g, "");
const LETRAS = "ABCDEFGHIJLMNOPQRSTUVZ";

function falarInstrucao() { falar(`Caça-palavras: ${temas[indice].titulo}. Toque na primeira e na última letra de cada palavra.`); }

function gerarGrade(lista) {
  for (let tent = 0; tent < 200; tent++) {
    const g = Array.from({ length: TAM }, () => Array(TAM).fill(""));
    let ok = true;
    for (const w of lista) {
      let colocou = false;
      for (let k = 0; k < 100 && !colocou; k++) {
        const h = Math.random() < 0.5;
        const lin = rnd(0, h ? TAM - 1 : TAM - w.length);
        const col = rnd(0, h ? TAM - w.length : TAM - 1);
        let cabe = true;
        for (let i = 0; i < w.length; i++) {
          const v = g[lin + (h ? 0 : i)][col + (h ? i : 0)];
          if (v && v !== w[i]) { cabe = false; break; }
        }
        if (cabe) {
          for (let i = 0; i < w.length; i++) g[lin + (h ? 0 : i)][col + (h ? i : 0)] = w[i];
          colocou = true;
        }
      }
      if (!colocou) { ok = false; break; }
    }
    if (ok) {
      for (let r = 0; r < TAM; r++) for (let c = 0; c < TAM; c++)
        if (!g[r][c]) g[r][c] = LETRAS[rnd(0, LETRAS.length - 1)];
      return g;
    }
  }
}

const celula = (r, c) => elGrade.children[r * TAM + c];

function mostrarRodada() {
  travado = false; sel = null; achadas = 0;
  const t = temas[indice];
  palavras = t.palavras.map((p) => ({ show: p, g: semAcento(p), feita: false }));
  grade = gerarGrade(palavras.map((p) => p.g));
  elProgress.textContent = `Rodada ${indice + 1} de ${TOTAL_RODADAS}`;
  elTitulo.textContent = t.titulo;
  elFeedback.textContent = ""; elFeedback.className = "";
  elGrade.innerHTML = ""; elLista.innerHTML = "";
  grade.forEach((linha, r) => linha.forEach((ch, c) => {
    const b = document.createElement("button");
    b.className = "cel";
    b.textContent = ch;
    b.addEventListener("click", () => tocar(r, c));
    elGrade.appendChild(b);
  }));
  palavras.forEach((p, i) => {
    const s = document.createElement("span");
    s.className = "pal"; s.id = "pal-" + i; s.textContent = p.show;
    elLista.appendChild(s);
  });
  setTimeout(falarInstrucao, 300);
}

function tocar(r, c) {
  if (travado) return;
  const el = celula(r, c);
  if (!sel) { sel = { r, c }; el.classList.add("sel"); somToque(); return; }
  if (sel.r === r && sel.c === c) { el.classList.remove("sel"); sel = null; return; }
  if (sel.r !== r && sel.c !== c) {
    celula(sel.r, sel.c).classList.remove("sel");
    sel = { r, c }; el.classList.add("sel"); somToque(); return;
  }
  conferir(sel, { r, c });
}

function conferir(a, b) {
  celula(a.r, a.c).classList.remove("sel");
  sel = null;
  const dr = Math.sign(b.r - a.r), dc = Math.sign(b.c - a.c);
  const n = Math.max(Math.abs(b.r - a.r), Math.abs(b.c - a.c)) + 1;
  const cels = [];
  let txt = "";
  for (let i = 0; i < n; i++) {
    const r = a.r + dr * i, c = a.c + dc * i;
    cels.push(celula(r, c));
    txt += grade[r][c];
  }
  const inv = [...txt].reverse().join("");
  const idx = palavras.findIndex((p) => !p.feita && (p.g === txt || p.g === inv));
  if (idx >= 0) {
    palavras[idx].feita = true;
    cels.forEach((e) => e.classList.add("achada", "cor-" + (idx % 5)));
    $("pal-" + idx).classList.add("feita");
    achadas++;
    pontos += PONTOS_PALAVRA; window.LudikoGame?.correct(); atualizarHUD(); somAcerto();
    elFeedback.textContent = `Achou: ${palavras[idx].show}!`; elFeedback.className = "ok";
    if (achadas === palavras.length) {
      travado = true;
      elFeedback.textContent = "Muito bem! Você achou todas as palavras!";
      setTimeout(proxima, 1800);
    }
  } else {
    elFeedback.textContent = "Ops! Aí não tem uma palavra da lista."; elFeedback.className = "err";
    elGrade.classList.add("errado");
    setTimeout(() => elGrade.classList.remove("errado"), 450);
    window.LudikoGame?.wrong();
    if (perderVida()) { travado = true; setTimeout(() => fim(false), 1100); }
  }
}

function proxima() {
  indice++;
  if (indice >= TOTAL_RODADAS) return fim(true, "Você achou todas as palavras.");
  mostrarRodada();
}

function iniciarJogo() {
  partidaEncerrada = false;
  window.LudikoGame?.start();
  pontos = 0; vidas = VIDAS_INICIAIS; indice = 0;
  temas = embaralhar([...TEMAS]).slice(0, TOTAL_RODADAS);
  atualizarHUD();
  $("overlay-start").classList.add("hidden");
  $("overlay-end").classList.add("hidden");
  mostrarRodada();
}
