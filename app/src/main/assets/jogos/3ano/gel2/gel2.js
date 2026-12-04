const TOTAL_RODADAS = 5;
const PARES_POR_RODADA = 4;
const PONTOS_POR_PAR = 5;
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
const elProgress = $("progress");
const elTitulo   = $("titulo");
const elCabA     = $("cab-a");
const elCabB     = $("cab-b");
const elColA     = $("col-a");
const elColB     = $("col-b");
const elFeedback = $("feedback");
const elScore    = $("score-num");
const hearts     = [...document.querySelectorAll(".heart")];
const btnSom     = $("btn-som");

let pontos, vidas, indice, conjuntos, rodada, travado, sel, feitos;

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
  [164.81, 196.00, 246.94],
  [261.63, 329.63, 392.00],
  [196.00, 246.94, 293.66],
  [293.66, 369.99, 440.00],
];
let compasso = 0;

function tocarCompasso(t0) {
  const acorde = ACORDES[compasso % ACORDES.length];
  const passo = PASSO;
  acorde.forEach((f) => nota(f / 2, t0, passo * 8, "triangle", 0.18, musicaGain));
  const ordem = [0, 2, 1, 2, 1, 2, 0, 2];
  ordem.forEach((n, i) => nota(acorde[n] * 2, t0 + i * passo, passo * 1.3, "sine", 0.2, musicaGain));
  if (compasso % 2 === 1) nota(acorde[1] * 4, t0 + passo * 5, passo * 2, "triangle", 0.08, musicaGain);
  compasso++;
}

function iniciarMusica() {
  if (musicaTimer || !ctx) return;
  let proximo = ctx.currentTime + 0.1;
  const agendar = () => {
    while (proximo < ctx.currentTime + 4.5) {
      tocarCompasso(proximo);
      proximo += PASSO * 8;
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

function somToque() {
  if (!ctx) return;
  nota(660, ctx.currentTime, 0.12, "square", 0.08);
}

const CONJUNTOS = [
  { titulo: "Animais e como se deslocam", cols: ["Animal", "Como se desloca"], pares: [
    ["Beija-flor", "Voa"], ["Peixe", "Nada"], ["Cobra", "Rasteja"], ["Cavalo", "Galopa"], ["Sapo", "Pula"] ] },
  { titulo: "Animais e o que comem", cols: ["Animal", "O que come"], pares: [
    ["Vaca", "Capim"], ["Onça", "Carne"], ["Abelha", "Néctar das flores"], ["Coelho", "Cenoura"], ["Macaco", "Frutas"] ] },
  { titulo: "Animais e o corpo", cols: ["Animal", "Como é o corpo"], pares: [
    ["Papagaio", "Tem penas"], ["Peixe", "Tem escamas"], ["Gato", "Tem pelos"], ["Tartaruga", "Tem casco"] ] },
  { titulo: "Cuidados com o corpo", cols: ["Parte do corpo", "Cuidado"], pares: [
    ["Olhos", "Não olhar direto para o Sol"], ["Ouvidos", "Evitar som muito alto"],
    ["Mãos", "Lavar com água e sabão"], ["Dentes", "Escovar todos os dias"] ] },
  { titulo: "Materiais e a luz", cols: ["Material", "O que acontece com a luz"], pares: [
    ["Vidro da janela", "Deixa a luz passar"], ["Parede", "Faz sombra"],
    ["Espelho", "Reflete a luz"], ["Lanterna", "Produz luz"] ] },
  { titulo: "Coleta seletiva", cols: ["Lixeira", "Vai nela"], pares: [
    ["Lixeira azul", "Papel"], ["Lixeira vermelha", "Plástico"],
    ["Lixeira verde", "Vidro"], ["Lixeira amarela", "Metal"] ] },
  { titulo: "O céu e a Terra", cols: ["Astro", "Característica"], pares: [
    ["Sol", "Dá luz e calor"], ["Lua", "Reflete a luz do Sol"],
    ["Estrelas", "Vemos à noite"], ["Terra", "Planeta onde vivemos"] ] },
  { titulo: "Mapas e representações", cols: ["Representação", "Para que serve"], pares: [
    ["Globo", "Mostra a Terra em formato de bola"], ["Mapa", "Representa um lugar em desenho plano"],
    ["Legenda", "Explica os símbolos do mapa"], ["Imagem de satélite", "Foto da Terra tirada do espaço"] ] },
  { titulo: "Profissões", cols: ["Profissão", "O que faz"], pares: [
    ["Agricultor", "Planta e colhe alimentos"], ["Pescador", "Pesca peixes"],
    ["Professor", "Ensina na escola"], ["Médico", "Cuida da saúde das pessoas"] ] },
  { titulo: "Lugares da cidade", cols: ["Lugar", "Para que serve"], pares: [
    ["Museu", "Guarda objetos da história"], ["Praça", "Espaço público para todos"],
    ["Escola", "Onde aprendemos"], ["Hospital", "Cuida de quem está doente"] ] },
];

const rnd = (a, b) => Math.floor(Math.random() * (b - a + 1)) + a;

function embaralhar(arr) {
  for (let i = arr.length - 1; i > 0; i--) {
    const j = rnd(0, i);
    [arr[i], arr[j]] = [arr[j], arr[i]];
  }
  return arr;
}

function embaralharDiferente(arr, referencia) {
  let novo, tentativas = 0;
  do {
    novo = embaralhar([...arr]);
    tentativas++;
  } while (tentativas < 50 && novo.some((p, i) => p === referencia[i]));
  return novo;
}

function atualizarHUD() {
  elScore.textContent = pontos;
  hearts.forEach((h, i) => h.classList.toggle("perdido", i >= vidas));
}

function montarColuna(el, lado, lista) {
  el.innerHTML = "";
  lista.forEach((p) => {
    const b = document.createElement("button");
    b.className = "item";
    b.dataset.lado = lado;
    b.dataset.id = p.id;
    b.textContent = lado === "a" ? p.a : p.b;
    b.addEventListener("click", () => escolher(b));
    el.appendChild(b);
  });
}

function mostrarRodada() {
  travado = false;
  sel = null;
  feitos = 0;
  const c = conjuntos[indice];
  const pares = embaralhar([...c.pares]).slice(0, PARES_POR_RODADA)
    .map((p, i) => ({ id: i, a: p[0], b: p[1] }));
  rodada = { conjunto: c, pares };

  elProgress.textContent = `Rodada ${indice + 1} de ${TOTAL_RODADAS}`;
  elTitulo.textContent = c.titulo;
  elCabA.textContent = c.cols[0];
  elCabB.textContent = c.cols[1];
  elFeedback.textContent = "";
  elFeedback.className = "";

  const ordemA = embaralhar([...pares]);
  const ordemB = embaralharDiferente(pares, ordemA);
  montarColuna(elColA, "a", ordemA);
  montarColuna(elColB, "b", ordemB);

  rodada.fala = `${c.titulo}. Toque em um item e depois no que combina com ele.`;
  setTimeout(() => falar(rodada.fala), 300);
}

function escolher(btn) {
  if (travado || btn.disabled) return;
  const lado = btn.dataset.lado;
  const id = Number(btn.dataset.id);

  if (sel && sel.btn === btn) {
    btn.classList.remove("sel");
    sel = null;
    return;
  }

  if (!sel || sel.lado === lado) {
    if (sel) sel.btn.classList.remove("sel");
    sel = { lado, id, btn };
    btn.classList.add("sel");
    somToque();
    return;
  }

  const primeiro = sel;
  sel = null;
  primeiro.btn.classList.remove("sel");
  if (primeiro.id === id) acertou(primeiro.btn, btn, id);
  else errou(btn, primeiro.btn);
}

function acertou(b1, b2, id) {
  [b1, b2].forEach((b) => {
    b.classList.add("par", `par-${id}`);
    b.disabled = true;
  });
  feitos++;
  pontos += PONTOS_POR_PAR;
  window.LudikoGame?.correct();
  atualizarHUD();
  somAcerto();
  elFeedback.textContent = "Isso mesmo!";
  elFeedback.className = "ok";
  if (feitos === PARES_POR_RODADA) {
    travado = true;
    elFeedback.textContent = "Muito bem! ";
    setTimeout(proxima, 1600);
  }
}

function errou(btnNovo, btnAntigo) {
  vidas = Math.max(0, vidas - 1);
  window.LudikoGame?.wrong();
  const coracao = hearts[Math.max(0, vidas)];
  if (coracao) {
    coracao.classList.add("bate");
    setTimeout(() => coracao.classList.remove("bate"), 400);
  }
  [btnNovo, btnAntigo].forEach((b) => {
    b.classList.add("errado");
    setTimeout(() => b.classList.remove("errado"), 450);
  });
  somErro();
  atualizarHUD();
  elFeedback.textContent = "Ops! Esses não combinam. Tente de novo!";
  elFeedback.className = "err";
  if (vidas <= 0) {
    travado = true;
    setTimeout(() => fim(false), 1100);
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
    ? `Você ligou todos os pares e fez ${pontos} pontos.`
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
  conjuntos = embaralhar([...CONJUNTOS]).slice(0, TOTAL_RODADAS);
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
