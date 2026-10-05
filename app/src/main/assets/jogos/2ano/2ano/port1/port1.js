/* CAÇA AOS SINÔNIMOS E ANTÔNIMOS */


/* Elementos da página */

const homeBtn =
    document.getElementById("homeBtn");

const somBtn =
    document.getElementById("somBtn");

const pontosElemento =
    document.getElementById("pontos");

const vidasContainer =
    document.getElementById("vidas");

const orientacao =
    document.getElementById("orientacao");

const opcoesContainer =
    document.getElementById("opcoes");

const personagem =
    document.querySelector(".personagem");

const mensagem =
    document.getElementById("mensagem");

const tituloMensagem =
    document.getElementById("tituloMensagem");

const textoMensagem =
    document.getElementById("textoMensagem");

const proximoBtn =
    document.getElementById("proximoBtn");


/* Perguntas do jogo */

const perguntas = [

    {
        tipo: "antônimo",
        palavra: "RÁPIDO",
        frase:
            "Quero comer o oposto de RÁPIDO!",

        resposta: "Devagar",

        opcoes: [
            "Devagar",
            "Alto",
            "Bonito"
        ]
    },


    {
        tipo: "sinônimo",
        palavra: "FELIZ",
        frase:
            "Quero comer uma palavra parecida com FELIZ!",

        resposta: "Alegre",

        opcoes: [
            "Triste",
            "Alegre",
            "Lento"
        ]
    },


    {
        tipo: "antônimo",
        palavra: "GRANDE",
        frase:
            "Quero comer o oposto de GRANDE!",

        resposta: "Pequeno",

        opcoes: [
            "Bonito",
            "Pequeno",
            "Forte"
        ]
    },


    {
        tipo: "sinônimo",
        palavra: "BONITO",
        frase:
            "Quero comer uma palavra parecida com BONITO!",

        resposta: "Belo",

        opcoes: [
            "Belo",
            "Fraco",
            "Curto"
        ]
    },


    {
        tipo: "antônimo",
        palavra: "ALTO",
        frase:
            "Quero comer o oposto de ALTO!",

        resposta: "Baixo",

        opcoes: [
            "Baixo",
            "Grande",
            "Feliz"
        ]
    },


    {
        tipo: "sinônimo",
        palavra: "RÁPIDO",
        frase:
            "Quero comer uma palavra parecida com RÁPIDO!",

        resposta: "Veloz",

        opcoes: [
            "Fraco",
            "Veloz",
            "Pequeno"
        ]
    },


    {
        tipo: "antônimo",
        palavra: "CLARO",
        frase:
            "Quero comer o oposto de CLARO!",

        resposta: "Escuro",

        opcoes: [
            "Escuro",
            "Bonito",
            "Forte"
        ]
    },


    {
        tipo: "sinônimo",
        palavra: "CALMO",
        frase:
            "Quero comer uma palavra parecida com CALMO!",

        resposta: "Tranquilo",

        opcoes: [
            "Rápido",
            "Bravo",
            "Tranquilo"
        ]
    }

];


/* Variáveis de controle do jogo */

let indicePergunta = 0;

let pontos = 0;

let vidas = 3;

let bloqueado = false;

let jogoFinalizado = false;


/* Controle do sistema de áudio */

let audioContext = null;

let musicaLigada = false;

let musicaIniciada = false;

let timerMusica = null;


/* Cria o sistema de áudio */

function criarAudioContext() {

    if (!audioContext) {

        audioContext =
            new (
                window.AudioContext ||
                window.webkitAudioContext
            )();

    }


    /* Retoma o áudio caso esteja pausado pelo navegador */

    if (
        audioContext.state ===
        "suspended"
    ) {

        audioContext.resume();

    }

}


/* Cria uma nota de áudio */

function tocarNota(
    frequencia,
    duracao,
    volume = 0.08
) {

    criarAudioContext();


    /* Cria o som */

    const oscilador =
        audioContext.createOscillator();


    /* Controla o volume */

    const ganho =
        audioContext.createGain();


    /* Liga o som ao controle de volume */

    oscilador.connect(ganho);


    /* Liga o volume à saída de áudio */

    ganho.connect(
        audioContext.destination
    );


    /* Define o tipo de som */

    oscilador.type = "sine";


    /* Define a frequência da nota */

    oscilador.frequency.value =
        frequencia;


    /* Define o volume inicial */

    ganho.gain.setValueAtTime(
        volume,
        audioContext.currentTime
    );


    /* Diminui o volume aos poucos */

    ganho.gain.exponentialRampToValueAtTime(
        0.001,
        audioContext.currentTime +
        duracao
    );


    /* Inicia a nota */

    oscilador.start();


    /* Finaliza a nota */

    oscilador.stop(
        audioContext.currentTime +
        duracao
    );

}


/* Reproduz o som de acerto */

function somAcerto() {
  window.LudikoGame?.correct();

    tocarNota(
        523,
        0.2,
        0.12
    );


    setTimeout(
        () =>
            tocarNota(
                659,
                0.2,
                0.12
            ),
        120
    );


    setTimeout(
        () =>
            tocarNota(
                784,
                0.3,
                0.12
            ),
        240
    );

}


/* Reproduz o som de erro */

function somErro() {
  window.LudikoGame?.wrong();

    tocarNota(
        220,
        0.25,
        0.10
    );


    setTimeout(
        () =>
            tocarNota(
                170,
                0.35,
                0.10
            ),
        150
    );

}


/* Reproduz um som de satisfação da Lumi */

function somSatisfacao() {

    tocarNota(
        440,
        0.15,
        0.05
    );


    setTimeout(
        () =>
            tocarNota(
                660,
                0.25,
                0.05
            ),
        100
    );

}


/* Cria a música ambiente */

function tocarMusica() {

    /* Para a música se ela estiver desligada ou o jogo tiver acabado */

    if (
        !musicaLigada ||
        jogoFinalizado
    ) {

        return;

    }


    /* Notas usadas na música */

    const notas = [
        261,
        329,
        392,
        329
    ];


    let indice = 0;


    /* Reproduz as notas em sequência */

    function tocarProximaNota() {

        if (!musicaLigada) {
            return;
        }


        tocarNota(
            notas[indice],
            1.8,
            0.012
        );


        /* Passa para a próxima nota */

        indice =
            (indice + 1) %
            notas.length;


        /* Repete a música */

        timerMusica =
            setTimeout(
                tocarProximaNota,
                1700
            );

    }


    tocarProximaNota();

}


/* Inicia a música após uma interação */

function iniciarMusica() {

    /* Impede que a música seja iniciada várias vezes */

    if (musicaIniciada) {
        return;
    }


    musicaIniciada = true;

    musicaLigada = true;


    criarAudioContext();


    tocarMusica();

}


/* Fala a orientação da pergunta atual */

function falarOrientacao() {

    /* Verifica se o navegador possui suporte para voz */

    if (
        !("speechSynthesis" in window)
    ) {

        return;

    }


    /* Para qualquer fala anterior */

    window.speechSynthesis?.cancel();


    /* Pega os dados da pergunta atual */

    const perguntaAtual =
        perguntas[indicePergunta];


    /* Cria a fala */

    const fala =
        new SpeechSynthesisUtterance(
            perguntaAtual.frase
        );


    /* Configura a voz */

    fala.lang = "pt-BR";

    fala.rate = 1.05;

    fala.pitch = 1.15;

    fala.volume = 1;


    /* Reproduz a orientação */

    window.speechSynthesis.speak(
        fala
    );

}


/* Repete a orientação ao clicar no botão de som */

somBtn.addEventListener(
    "click",
    () => {

        iniciarMusica();

        falarOrientacao();

    }
);


/* Carrega uma pergunta na tela */

function carregarPergunta() {

    /* Libera uma nova resposta */

    bloqueado = false;


    /* Pega os dados da pergunta atual */

    const perguntaAtual =
        perguntas[indicePergunta];


    /* Mostra a frase da Lumi */

    orientacao.textContent =
        perguntaAtual.frase;


    /* Remove as opções da pergunta anterior */

    opcoesContainer.innerHTML = "";


    /* Cria os botões das opções */

    perguntaAtual.opcoes.forEach(
        opcao => {

            const botao =
                document.createElement(
                    "button"
                );


            /* Adiciona a classe de estilo */

            botao.classList.add(
                "opcao"
            );


            /* Coloca a palavra no botão */

            botao.textContent =
                opcao;


            /* Verifica a resposta quando o botão for clicado */

            botao.addEventListener(
                "click",
                () =>
                    verificarResposta(
                        opcao,
                        botao
                    )
            );


            /* Coloca o botão na tela */

            opcoesContainer.appendChild(
                botao
            );

        }
    );

}


/* Verifica a resposta escolhida */

function verificarResposta(
    respostaEscolhida,
    botao
) {

    /* Impede vários cliques na mesma pergunta */

    if (bloqueado) {
        return;
    }


    /* Inicia a música caso ainda não tenha começado */

    iniciarMusica();


    /* Bloqueia novas respostas */

    bloqueado = true;


    /* Pega os dados da pergunta atual */

    const perguntaAtual =
        perguntas[indicePergunta];


    /* Compara a resposta escolhida com a correta */

    if (
        respostaEscolhida ===
        perguntaAtual.resposta
    ) {

        respostaCorreta(
            botao
        );

    }

    else {

        respostaErrada(
            botao
        );

    }

}


/* Executa as ações de uma resposta correta */

function respostaCorreta(botao) {

    /* Marca o botão como correto */

    botao.classList.add(
        "correta"
    );


    /* Adiciona pontos */

    pontos += 10;


    /* Atualiza a pontuação na tela */

    pontosElemento.textContent =
        `${pontos} pts`;


    /* Reproduz o som de acerto */

    somAcerto();


    /* Reproduz o som da personagem */

    setTimeout(
        somSatisfacao,
        180
    );


    /* Adiciona a animação da personagem */

    personagem.classList.add(
        "feliz"
    );


    /* Remove a animação depois de um tempo */

    setTimeout(
        () => {

            personagem.classList.remove(
                "feliz"
            );

        },
        600
    );


    /* Mostra a mensagem de acerto */

    setTimeout(
        () => {

            mostrarMensagem(
                "Muito bem!",
                "A Lumi adorou! Você encontrou a palavra correta."
            );

        },
        600
    );

}


/* Executa as ações de uma resposta errada */

function respostaErrada(botao) {

    /* Marca o botão como errado */

    botao.classList.add(
        "errada"
    );


    /* Remove uma vida */

    vidas--;


    /* Atualiza os corações */

    atualizarVidas();


    /* Reproduz o som de erro */

    somErro();


    /* Verifica se todas as vidas acabaram */

    if (vidas <= 0) {

        setTimeout(
            finalizarPorDerrota,
            500
        );

        return;

    }


    /* Mostra a mensagem de erro */

    setTimeout(
        () => {

            mostrarMensagem(
                "Ops!",
                "Essa não é a palavra certa. Tente novamente!"
            );

        },
        500
    );

}


/* Atualiza a aparência das vidas */

function atualizarVidas() {

    const coracoes =
        document.querySelectorAll(
            ".coracao"
        );


    /* Verifica cada coração */

    coracoes.forEach(
        (coracao, indice) => {

            /* Marca os corações que foram perdidos */

            if (indice >= vidas) {

                coracao.classList.add(
                    "perdida"
                );

            }

            else {

                coracao.classList.remove(
                    "perdida"
                );

            }

        }
    );

}


/* Mostra uma mensagem na tela */

function mostrarMensagem(
    titulo,
    texto
) {

    /* Altera o título */

    tituloMensagem.textContent =
        titulo;


    /* Altera o texto */

    textoMensagem.textContent =
        texto;


    /* Mostra a janela */

    mensagem.classList.add(
        "ativa"
    );

}


/* Ação do botão continuar */

proximoBtn.addEventListener(
    "click",
    () => {
        if (jogoFinalizado) { reiniciarJogo(); return; }


        /* Esconde a mensagem */

        mensagem.classList.remove(
            "ativa"
        );


        /* Reinicia o jogo se as vidas acabaram */

        if (vidas <= 0) {

            reiniciarJogo();

            return;

        }


        /* Verifica se a pergunta foi respondida corretamente */

        const respostaCorreta =
            [...opcoesContainer.children]
                .some(
                    botao =>
                        botao.classList.contains(
                            "correta"
                        )
                );


        /* Passa para a próxima pergunta após um acerto */

        if (respostaCorreta) {

            indicePergunta++;

        }


        /* Verifica se todas as perguntas terminaram */

        if (
            indicePergunta >=
            perguntas.length
        ) {

            finalizarJogo();

            return;

        }


        /* Carrega a próxima pergunta ou tenta a mesma novamente */

        carregarPergunta();


        /* Fala a orientação */

        setTimeout(
            falarOrientacao,
            300
        );

    }
);


/* Mostra a vitória no final do jogo */

function finalizarJogo() {
  window.LudikoGame?.finish(true, vidas);

    /* Marca o jogo como finalizado */

    jogoFinalizado = true;


    /* Define o título */

    tituloMensagem.textContent =
        "Parabéns!";


    /* Mostra a pontuação final */

    textoMensagem.textContent =
        `Você terminou o jogo com ${pontos} pontos!`;


    /* Altera o botão */

    proximoBtn.textContent =
        "Jogar novamente";


    /* Mostra a mensagem final */

    mensagem.classList.add(
        "ativa"
    );


    /* Mantém o índice dentro da lista de perguntas */

    indicePergunta =
        perguntas.length - 1;


    /* Faz o botão reiniciar o jogo */

    

}


/* Mostra a derrota quando as vidas acabam */

function finalizarPorDerrota() {
  window.LudikoGame?.finish(false, vidas);

    /* Marca o jogo como finalizado */

    jogoFinalizado = true;


    /* Define o título */

    tituloMensagem.textContent =
        "Fim de jogo!";


    /* Mostra a pontuação feita */

    textoMensagem.textContent =
        `Você fez ${pontos} pontos. Vamos tentar novamente?`;


    /* Altera o botão */

    proximoBtn.textContent =
        "Tentar novamente";


    /* Mostra a mensagem */

    mensagem.classList.add(
        "ativa"
    );

}


/* Reinicia o jogo */

function reiniciarJogo() {
  window.LudikoGame?.start();

    location.reload();

}


/* Volta para a página inicial */

homeBtn.addEventListener(
    "click",
    () => {

        /* Para a fala antes de sair */

        if (
            "speechSynthesis"
            in window
        ) {

            window.speechSynthesis?.cancel();

        }


        /* Abre a página do primeiro ano */

        window.LudikoGame.home();

    }
);


/* Carrega a primeira pergunta */

carregarPergunta();


/* Fala a orientação somente no início */

setTimeout(
    falarOrientacao,
    700
);


/*
A música começa depois do primeiro clique,
pois alguns navegadores bloqueiam áudio automático.
*/

document.addEventListener(
    "click",
    iniciarMusica,
    {
        once: true
    }
);