let ultimoToqueResposta = -Infinity;
/* Referências dos Elementos DOM */
const orientacaoTexto = document.getElementById("orientacaoTexto");
const num1El = document.getElementById("num1");
const operadorEl = document.getElementById("operador");
const lacunaEl = document.getElementById("lacuna");
const resultadoEl = document.getElementById("resultado");
const opcoesContainer = document.getElementById("opcoesContainer");
const vidasContainer = document.getElementById("vidas");
const somBtn = document.getElementById("somBtn");
const homeBtn = document.getElementById("homeBtn");
const mensagem = document.getElementById("mensagem");
const tituloMensagem = document.getElementById("tituloMensagem");
const textoMensagem = document.getElementById("textoMensagem");
const proximoBtn = document.getElementById("proximoBtn");

/* Lista de Desafios Matemáticos (Soma + e Subtração -) */
const desafios = [
    { num1: 10, operador: "+", resultado: 12, respostaCorreta: 2, opcoes: [1, 6, 2, 5, 8] },
    { num1: 15, operador: "-", resultado: 10, respostaCorreta: 5, opcoes: [3, 5, 2, 7, 4] },
    { num1: 8, operador: "+", resultado: 15, respostaCorreta: 7, opcoes: [6, 9, 7, 5, 4] },
    { num1: 20, operador: "-", resultado: 12, respostaCorreta: 8, opcoes: [8, 5, 10, 6, 7] },
    { num1: 12, operador: "-", resultado: 7, respostaCorreta: 5, opcoes: [4, 5, 3, 6, 2] }
];

/* Estado do Jogo */
let desafioAtual = 0;
let vidas = 3;
let audioContext = null;
let musicaTocando = false;
let intervaloMusica;
let orientacaoFalando = false;

/* Inicializar áudio */
function iniciarAudio() {
    if (!audioContext) {
        audioContext = new (window.AudioContext || window.webkitAudioContext)();
    }
}

/* Som de Acerto */
function somAcerto() {
    window.LudikoGame.correct();
    iniciarAudio();
    const agora = audioContext.currentTime;
    const oscilador = audioContext.createOscillator();
    const ganho = audioContext.createGain();

    oscilador.type = "sine";
    oscilador.frequency.setValueAtTime(523.25, agora);
    oscilador.frequency.exponentialRampToValueAtTime(880, agora + 0.2);

    ganho.gain.setValueAtTime(0.2, agora);
    ganho.gain.exponentialRampToValueAtTime(0.01, agora + 0.3);

    oscilador.connect(ganho);
    ganho.connect(audioContext.destination);

    oscilador.start(agora);
    oscilador.stop(agora + 0.3);
}

/* Som de Erro */
function somErro() {
    window.LudikoGame.wrong();
    iniciarAudio();
    const agora = audioContext.currentTime;
    const oscilador = audioContext.createOscillator();
    const ganho = audioContext.createGain();

    oscilador.type = "sawtooth";
    oscilador.frequency.setValueAtTime(220, agora);
    oscilador.frequency.exponentialRampToValueAtTime(110, agora + 0.25);

    ganho.gain.setValueAtTime(0.15, agora);
    ganho.gain.exponentialRampToValueAtTime(0.01, agora + 0.3);

    oscilador.connect(ganho);
    ganho.connect(audioContext.destination);

    oscilador.start(agora);
    oscilador.stop(agora + 0.3);
}

/* Música de Fundo Suave */
function iniciarMusica() {
    iniciarAudio();
    if (musicaTocando) return;
    musicaTocando = true;

    const notas = [261.63, 329.63, 392.00, 440.00, 523.25, 392.00];
    let indice = 0;

    intervaloMusica = setInterval(() => {
        const agora = audioContext.currentTime;
        const oscilador = audioContext.createOscillator();
        const ganho = audioContext.createGain();

        oscilador.type = "sine";
        oscilador.frequency.value = notas[indice];

        ganho.gain.setValueAtTime(0.012, agora);
        ganho.gain.exponentialRampToValueAtTime(0.001, agora + 0.8);

        oscilador.connect(ganho);
        ganho.connect(audioContext.destination);

        oscilador.start(agora);
        oscilador.stop(agora + 0.8);

        indice = (indice + 1) % notas.length;
    }, 750);
}

/* Orientação Falada */
function falarOrientacao() {
    if (!("speechSynthesis" in window)) return;

    window.speechSynthesis?.cancel();

    const desafio = desafios[desafioAtual];
    let texto = "";

    if (desafio.operador === "+") {
        texto = `Descubra qual número falta para completar a conta! ${desafio.num1} mais quanto é igual a ${desafio.resultado}?`;
    } else {
        texto = `Descubra qual número falta para completar a conta! ${desafio.num1} menos quanto é igual a ${desafio.resultado}?`;
    }

    const fala = new SpeechSynthesisUtterance(texto);
    fala.lang = "pt-BR";
    fala.rate = 0.9;
    fala.pitch = 1.1;

    orientacaoFalando = true;

    fala.onend = () => { orientacaoFalando = false; };
    fala.onerror = () => { orientacaoFalando = false; };

    window.speechSynthesis.speak(fala);
}

/* Repetir Orientação */
function controlarOrientacao() {
    if (!("speechSynthesis" in window)) return;

    if (orientacaoFalando || window.speechSynthesis.speaking) {
        window.speechSynthesis?.cancel();
        orientacaoFalando = false;
        return;
    }

    falarOrientacao();
}

/* Atualizar Visual dos Corações */
function atualizarVidas() {
    const imagens = vidasContainer.querySelectorAll("img");

    imagens.forEach((imagem, index) => {
        if (index < vidas) {
            imagem.classList.remove("perdida");
        } else {
            imagem.classList.add("perdida");
        }
    });

    vidasContainer.setAttribute("aria-label", `${vidas} ${vidas === 1 ? "vida" : "vidas"} restantes`);
}

/* Carregar Desafio da Rodada */
function carregarDesafio() {
    ultimoToqueResposta = -Infinity;

    const desafio = desafios[desafioAtual];

    orientacaoTexto.textContent = "Escolha o número que completa a conta corretamente:";

    num1El.textContent = desafio.num1;
    operadorEl.textContent = desafio.operador;
    resultadoEl.textContent = desafio.resultado;
    lacunaEl.textContent = "_";

    opcoesContainer.innerHTML = "";

    desafio.opcoes.forEach((opcao) => {
        const btn = document.createElement("button");
        btn.classList.add("btn-opcao");
        btn.textContent = opcao;
        btn.setAttribute("aria-label", `Opção ${opcao}`);

        btn.addEventListener("click", () => verificarResposta(opcao));

        opcoesContainer.appendChild(btn);
    });

    atualizarVidas();
    setTimeout(falarOrientacao, 500);
}

/* Checar se o botão pressionado é a resposta certa */
function verificarResposta(opcaoEscolhida) {
    if (vidas <= 0 || mensagem.classList.contains("ativa") || Date.now() - ultimoToqueResposta < 750) return;
    ultimoToqueResposta = Date.now();

    const desafio = desafios[desafioAtual];

    if (opcaoEscolhida === desafio.respostaCorreta) {
        lacunaEl.textContent = opcaoEscolhida;
        somAcerto();
            if (desafioAtual === desafios.length - 1) window.LudikoGame.finish(true, vidas);

        tituloMensagem.textContent = "Parabéns!";
        textoMensagem.textContent = `Você acertou! ${desafio.num1} ${desafio.operador} ${opcaoEscolhida} = ${desafio.resultado}`;
        proximoBtn.textContent = desafioAtual < desafios.length - 1 ? "Próximo Desafio" : "Jogar Novamente";

        mensagem.classList.add("ativa");
        proximoBtn.focus();
        proximoBtn.onclick = proximoDesafio;
    } else {
        somErro();
        perderVida();
    }
}

/* Perder Vida */
function perderVida() {
    vidas--;
    atualizarVidas();

    if (vidas <= 0) {
        gameOver();
    }
}

/* Game Over */
function gameOver() {
    window.LudikoGame.finish(false, vidas);
    if ("speechSynthesis" in window) {
        window.speechSynthesis?.cancel();
    }

    tituloMensagem.textContent = "Tente Novamente!";
    textoMensagem.textContent = "Suas vidas acabaram. Quer tentar mais uma vez?";
    proximoBtn.textContent = "Tentar Novamente";

    mensagem.classList.add("ativa");
    proximoBtn.focus();
    proximoBtn.onclick = reiniciarJogo;
}

/* Próximo Desafio */
function proximoDesafio() {
    window.LudikoGame.start();
    mensagem.classList.remove("ativa");
    desafioAtual = (desafioAtual + 1) % desafios.length;
    vidas = 3;
    carregarDesafio();
}

/* Reiniciar Jogo */
function reiniciarJogo() {
    window.LudikoGame.start();
    mensagem.classList.remove("ativa");
    desafioAtual = 0;
    vidas = 3;
    carregarDesafio();
}

/* Eventos dos Botões */
somBtn.addEventListener("click", () => {
    iniciarAudio();
    controlarOrientacao();
});

homeBtn.addEventListener("click", () => window.LudikoGame.home());

/* Primeira Interação Ativa a Música */
document.addEventListener("click", () => {
    iniciarMusica();
}, { once: true });

/* Inicialização */
carregarDesafio();

