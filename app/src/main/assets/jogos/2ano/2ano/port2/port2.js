/* Elementos da página */

const homeBtn =
    document.getElementById("homeBtn");

const somBtn =
    document.getElementById("somBtn");

const pontosElemento =
    document.getElementById("pontos");

const imagemPalavra =
    document.getElementById("imagemPalavra");

const palavraElemento =
    document.getElementById("palavra");

const orientacaoTexto =
    document.getElementById("orientacaoTexto");

const opcoesContainer =
    document.getElementById("opcoes");

const mensagem =
    document.getElementById("mensagem");

const tituloMensagem =
    document.getElementById("tituloMensagem");

const textoMensagem =
    document.getElementById("textoMensagem");

const proximoBtn =
    document.getElementById("proximoBtn");


/* Palavras usadas no jogo */

const palavras = [

    {
        palavra: "CARRO",

        inicio: "CA",

        fim: "O",

        resposta: "RR",

        opcoes: [
            "R",
            "RR"
        ],

        imagem:
            "img/carro.png",

        orientacao:
            "Observe a imagem e complete a palavra com R ou RR."
    },


    {
        palavra: "CACHORRO",

        inicio: "CACHO",

        fim: "O",

        resposta: "RR",

        opcoes: [
            "R",
            "RR"
        ],

        imagem:
            "img/cachorro.png",

        orientacao:
            "Observe a imagem e complete a palavra com R ou RR."
    },


    {
        palavra: "CORVO",

        inicio: "CO",

        fim: "VO",

        resposta: "R",

        opcoes: [
            "R",
            "RR"
        ],

        imagem:
            "img/corvo.png",

        orientacao:
            "Observe a imagem e complete a palavra com R ou RR."
    },


    {
        palavra: "CASA",

        inicio: "CA",

        fim: "A",

        resposta: "S",

        opcoes: [
            "S",
            "SS"
        ],

        imagem:
            "img/casa.png",

        orientacao:
            "Observe a imagem e complete a palavra com S ou SS."
    },


    {
        palavra: "OSSO",

        inicio: "O",

        fim: "O",

        resposta: "SS",

        opcoes: [
            "S",
            "SS"
        ],

        imagem:
            "img/osso.png",

        orientacao:
            "Observe a imagem e complete a palavra com S ou SS."
    }

];


/* Variáveis de controle do jogo */

let indicePalavra = 0;

let pontos = 0;

let vidas = 3;

let bloqueado = false;

let acertouAtual = false;

let jogoFinalizado = false;


/* Variáveis usadas pelo sistema de áudio */

let audioContext = null;

let musicaIniciada = false;

let musicaLigada = true;

let timerMusica = null;


/* Cria o sistema de áudio */

function criarAudioContext() {

    /* Cria o áudio somente se ainda não existir */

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


/* Cria uma nota sonora */

function tocarNota(
    frequencia,
    duracao,
    volume = 0.05
) {

    criarAudioContext();


    /* Cria o som */

    const oscilador =
        audioContext.createOscillator();


    /* Cria o controle de volume */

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


    /* Diminui o volume gradualmente */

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
        0.18,
        0.10
    );


    setTimeout(
        () =>
            tocarNota(
                659,
                0.2,
                0.10
            ),
        120
    );


    setTimeout(
        () =>
            tocarNota(
                784,
                0.3,
                0.10
            ),
        240
    );

}


/* Reproduz o som de erro */

function somErro() {
  window.LudikoGame?.wrong();

    tocarNota(
        230,
        0.25,
        0.09
    );


    setTimeout(
        () =>
            tocarNota(
                170,
                0.35,
                0.09
            ),
        150
    );

}


/* Inicia a música de fundo */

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


/* Cria a música ambiente */

function tocarMusica() {

    /* Para a música se estiver desligada ou o jogo tiver acabado */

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
        329,
        293,
        349
    ];


    let indice = 0;


    /* Reproduz as notas em sequência */

    function proximaNota() {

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
                proximaNota,
                1800
            );

    }


    proximaNota();

}


/* Fala a orientação da palavra atual */

function falarOrientacao() {

    /* Verifica se o navegador possui suporte para voz */

    if (
        !(
            "speechSynthesis"
            in window
        )
    ) {

        return;

    }


    /* Para qualquer fala anterior */

    window.speechSynthesis?.cancel();


    /* Pega os dados da palavra atual */

    const palavraAtual =
        palavras[indicePalavra];


    /* Cria a fala */

    const fala =
        new SpeechSynthesisUtterance(
            palavraAtual.orientacao
        );


    /* Configura a voz */

    fala.lang =
        "pt-BR";


    fala.rate =
        1.08;


    fala.pitch =
        1.1;


    fala.volume =
        1;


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


/* Carrega a palavra atual na tela */

function carregarPalavra() {

    /* Libera uma nova resposta */

    bloqueado = false;


    /* Informa que a palavra ainda não foi acertada */

    acertouAtual = false;


    /* Pega os dados da palavra atual */

    const palavraAtual =
        palavras[indicePalavra];


    /* Altera a imagem */

    imagemPalavra.src =
        palavraAtual.imagem;


    imagemPalavra.alt =
        palavraAtual.palavra;


    /* Mostra a orientação */

    orientacaoTexto.textContent =
        palavraAtual.orientacao;


    /* Mostra a palavra com a parte faltando */

    palavraElemento.innerHTML =
        `${palavraAtual.inicio}<span class="espaco">__</span>${palavraAtual.fim}`;


    /* Remove as opções anteriores */

    opcoesContainer.innerHTML =
        "";


    /* Cria os botões das opções */

    palavraAtual.opcoes.forEach(
        opcao => {

            const botao =
                document.createElement(
                    "button"
                );


            /* Adiciona a classe de estilo */

            botao.classList.add(
                "opcao"
            );


            /* Coloca a opção no botão */

            botao.textContent =
                opcao;


            /* Verifica a resposta ao clicar */

            botao.addEventListener(
                "click",
                () => {

                    verificarResposta(
                        opcao,
                        botao
                    );

                }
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

    /* Impede vários cliques na mesma tentativa */

    if (bloqueado) {
        return;
    }


    /* Inicia a música caso ainda não tenha começado */

    iniciarMusica();


    /* Pega os dados da palavra atual */

    const palavraAtual =
        palavras[indicePalavra];


    /* Compara a resposta escolhida com a correta */

    if (
        respostaEscolhida ===
        palavraAtual.resposta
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

    /* Bloqueia novos cliques */

    bloqueado = true;


    /* Informa que a palavra foi acertada */

    acertouAtual = true;


    /* Pega os dados da palavra atual */

    const palavraAtual =
        palavras[indicePalavra];


    /* Marca o botão como correto */

    botao.classList.add(
        "correta"
    );


    /* Completa a palavra na tela */

    palavraElemento.innerHTML =
        `${palavraAtual.inicio}<span class="resposta-destaque">${palavraAtual.resposta}</span>${palavraAtual.fim}`;


    /* Adiciona pontos */

    pontos += 10;


    /* Atualiza a pontuação */

    pontosElemento.textContent =
        `${pontos} pts`;


    /* Reproduz o som de acerto */

    somAcerto();


    /* Adiciona a animação na imagem */

    imagemPalavra.classList.add(
        "feliz"
    );


    /* Remove a animação depois de um tempo */

    setTimeout(
        () => {

            imagemPalavra.classList.remove(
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
                `A palavra é ${palavraAtual.palavra}!`
            );

        },
        650
    );

}


/* Executa as ações de uma resposta errada */

function respostaErrada(botao) {

    /* Bloqueia novos cliques */

    bloqueado = true;


    /* Informa que a palavra ainda não foi acertada */

    acertouAtual = false;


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


    /* Espera a animação antes de mostrar a mensagem */

    setTimeout(
        () => {

            /* Finaliza se todas as vidas acabaram */

            if (vidas <= 0) {

                finalizarDerrota();

                return;

            }


            /* Mostra a mensagem de erro */

            mostrarMensagem(
                "Ops!",
                "Essa opção não completa a palavra. Tente novamente!"
            );

        },
        500
    );

}


/* Atualiza a aparência das vidas */

function atualizarVidas() {

    /* Busca todos os corações */

    const coracoes =
        document.querySelectorAll(
            ".coracao"
        );


    /* Verifica cada coração */

    coracoes.forEach(
        (coracao, indice) => {

            /* Marca as vidas que foram perdidas */

            if (
                indice >= vidas
            ) {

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


    /* Define o texto padrão do botão */

    proximoBtn.textContent =
        "Continuar";


    /* Mostra a janela */

    mensagem.classList.add(
        "ativa"
    );

}


/* Ação do botão continuar */

proximoBtn.addEventListener(
    "click",
    () => {

        /* Esconde a mensagem */

        mensagem.classList.remove(
            "ativa"
        );


        /* Reinicia se o jogo já terminou */

        if (jogoFinalizado) {

            reiniciarJogo();

            return;

        }


        /* Passa para a próxima palavra após um acerto */

        if (acertouAtual) {

            indicePalavra++;


            /* Verifica se todas as palavras terminaram */

            if (
                indicePalavra >=
                palavras.length
            ) {

                finalizarJogo();

                return;

            }


            /* Carrega a próxima palavra */

            carregarPalavra();


            /* Fala a próxima orientação */

            setTimeout(
                falarOrientacao,
                400
            );

        }


        /* Permite outra tentativa após um erro */

        else {

            bloqueado = false;


            /* Busca os botões das opções */

            const botoes =
                document.querySelectorAll(
                    ".opcao"
                );


            /* Remove a aparência de erro */

            botoes.forEach(
                botao => {

                    botao.classList.remove(
                        "errada"
                    );

                }
            );

        }

    }
);


/* Mostra a vitória no final do jogo */

function finalizarJogo() {
  window.LudikoGame?.finish(true, vidas);

    /* Marca o jogo como finalizado */

    jogoFinalizado = true;


    /* Altera o título */

    tituloMensagem.textContent =
        "Parabéns!";


    /* Mostra a pontuação final */

    textoMensagem.textContent =
        `Você completou todas as palavras e fez ${pontos} pontos!`;


    /* Altera o botão */

    proximoBtn.textContent =
        "Jogar novamente";


    /* Mostra a mensagem */

    mensagem.classList.add(
        "ativa"
    );

}


/* Mostra a derrota quando as vidas acabam */

function finalizarDerrota() {
  window.LudikoGame?.finish(false, vidas);

    /* Marca o jogo como finalizado */

    jogoFinalizado = true;


    /* Altera o título */

    tituloMensagem.textContent =
        "Fim de jogo!";


    /* Mostra a pontuação alcançada */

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


/* Volta para a página do primeiro ano */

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


        /* Abre a página anterior */

        window.LudikoGame.home();

    }
);


/* Carrega a primeira palavra */

carregarPalavra();


/* Fala a orientação no início do jogo */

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