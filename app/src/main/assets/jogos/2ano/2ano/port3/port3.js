/* Elementos da página */

const homeBtn =
    document.getElementById("homeBtn");

const somBtn =
    document.getElementById("somBtn");

const pontosElemento =
    document.getElementById("pontos");

const orientacaoTexto =
    document.getElementById("orientacaoTexto");

const bilhete =
    document.getElementById("bilhete");

const fraseElemento =
    document.getElementById("frase");

const lacuna =
    document.getElementById("lacuna");

const lupaBtn =
    document.getElementById("lupaBtn");

const perguntaFerramenta =
    document.getElementById("perguntaFerramenta");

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


/* Desafios usados no jogo */

const desafios = [

    {
        inicio:
            "Socorro, eu vi um fantasma",

        resposta:
            "!",

        opcoes: [
            "?",
            "!",
            "."
        ],

        fraseCompleta:
            "Socorro, eu vi um fantasma!",

        fala:
            "Socorro! Eu vi um fantasma!",

        orientacao:
            "Clique na lupa e descubra qual sinal completa a frase!"
    },


    {
        inicio:
            "Onde está a minha lupa",

        resposta:
            "?",

        opcoes: [
            ".",
            "?",
            "!"
        ],

        fraseCompleta:
            "Onde está a minha lupa?",

        fala:
            "Onde está a minha lupa?",

        orientacao:
            "Clique na lupa e descubra qual sinal completa a frase!"
    },


    {
        inicio:
            "O detetive encontrou uma pista",

        resposta:
            ".",

        opcoes: [
            "!",
            ".",
            "?"
        ],

        fraseCompleta:
            "O detetive encontrou uma pista.",

        fala:
            "O detetive encontrou uma pista.",

        orientacao:
            "Clique na lupa e descubra qual sinal completa a frase!"
    },


    {
        inicio:
            "Que surpresa incrível",

        resposta:
            "!",

        opcoes: [
            ".",
            "?",
            "!"
        ],

        fraseCompleta:
            "Que surpresa incrível!",

        fala:
            "Que surpresa incrível!",

        orientacao:
            "Clique na lupa e descubra qual sinal completa a frase!"
    },


    {
        inicio:
            "Você encontrou a pista",

        resposta:
            "?",

        opcoes: [
            "?",
            ".",
            "!"
        ],

        fraseCompleta:
            "Você encontrou a pista?",

        fala:
            "Você encontrou a pista?",

        orientacao:
            "Clique na lupa e descubra qual sinal completa a frase!"
    },


    /* Desafio com acento agudo */

    {
        inicio:
            "O detetive encontrou um cafe",

        resposta:
            "´",

        opcoes: [
            "~",
            "^",
            "´"
        ],

        fraseCompleta:
            "O detetive encontrou um café.",

        fala:
            "O detetive encontrou um café.",

        orientacao:
            "Agora descubra qual acento está faltando!"
    },


    /* Desafio com til */

    {
        inicio:
            "O suspeito comeu pao",

        resposta:
            "~",

        opcoes: [
            "´",
            "~",
            "^"
        ],

        fraseCompleta:
            "O suspeito comeu pão.",

        fala:
            "O suspeito comeu pão.",

        orientacao:
            "Agora descubra qual acento está faltando!"
    }

];


/* Variáveis de controle do jogo */

let indiceDesafio = 0;

let pontos = 0;

let vidas = 3;

let investigando = false;

let bloqueado = false;

let acertouAtual = false;

let jogoFinalizado = false;


/* Variáveis usadas pelo sistema de áudio */

let audioContext = null;

let musicaIniciada = false;

let musicaLigada = true;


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

    oscilador.type =
        "sine";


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
        0.18,
        0.10
    );


    setTimeout(
        () => {

            tocarNota(
                659,
                0.20,
                0.10
            );

        },
        120
    );


    setTimeout(
        () => {

            tocarNota(
                784,
                0.30,
                0.10
            );

        },
        240
    );

}


/* Reproduz o som de erro */

function somErro() {
  window.LudikoGame?.wrong();

    tocarNota(
        220,
        0.25,
        0.09
    );


    setTimeout(
        () => {

            tocarNota(
                165,
                0.35,
                0.09
            );

        },
        150
    );

}


/* Reproduz o som usado ao clicar na lupa */

function somLupa() {

    tocarNota(
        420,
        0.12,
        0.04
    );


    setTimeout(
        () => {

            tocarNota(
                520,
                0.15,
                0.04
            );

        },
        100
    );

}


/* Inicia a música de fundo */

function iniciarMusica() {

    /* Impede iniciar a música várias vezes */

    if (musicaIniciada) {
        return;
    }


    musicaIniciada = true;


    criarAudioContext();


    tocarMusica();

}


/* Cria a música ambiente */

function tocarMusica() {

    /*
    A música é criada pelo navegador
    e não utiliza um arquivo de áudio externo.
    */

    const notas = [
        261,
        329,
        392,
        349,
        293,
        329
    ];


    let indice = 0;


    /* Reproduz as notas em sequência */

    function proximaNota() {

        /* Para se a música estiver desligada ou o jogo acabar */

        if (
            !musicaLigada ||
            jogoFinalizado
        ) {

            return;

        }


        tocarNota(
            notas[indice],
            1.8,
            0.011
        );


        /* Passa para a próxima nota */

        indice =
            (indice + 1) %
            notas.length;


        /* Repete a música */

        setTimeout(
            proximaNota,
            1900
        );

    }


    proximaNota();

}


/* Fala a orientação e a frase do desafio atual */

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


    /* Pega os dados do desafio atual */

    const desafioAtual =
        desafios[indiceDesafio];


    /* Junta a orientação com a frase */

    const texto =
        `${desafioAtual.orientacao} ${desafioAtual.fala}`;


    /* Cria a fala */

    const fala =
        new SpeechSynthesisUtterance(
            texto
        );


    /* Configura a voz */

    fala.lang =
        "pt-BR";


    fala.rate =
        1.03;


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


/* Carrega o desafio atual na tela */

function carregarDesafio() {

    /* Informa que a investigação ainda não começou */

    investigando = false;


    /* Libera as ações da rodada */

    bloqueado = false;


    /* Informa que o desafio ainda não foi acertado */

    acertouAtual = false;


    /* Pega os dados do desafio atual */

    const desafioAtual =
        desafios[indiceDesafio];


    /* Mostra a orientação */

    orientacaoTexto.textContent =
        desafioAtual.orientacao;


    /* Mostra a frase com o espaço do sinal */

    fraseElemento.innerHTML =
        `${desafioAtual.inicio} <span id="lacuna" class="lacuna">__</span>`;


    /* Remove o efeito de brilho do bilhete */

    bilhete.classList.remove(
        "iluminado"
    );


    /* Mostra a orientação para clicar na lupa */

    perguntaFerramenta.textContent =
        "Clique na lupa para investigar!";


    /* Remove as opções anteriores */

    opcoesContainer.innerHTML =
        "";


    /* Mantém as opções bloqueadas */

    opcoesContainer.classList.add(
        "bloqueadas"
    );


    /* Cria os botões das opções */

    desafioAtual.opcoes.forEach(
        opcao => {

            const botao =
                document.createElement(
                    "button"
                );


            /* Adiciona a classe de estilo */

            botao.classList.add(
                "opcao"
            );


            /* Mostra o sinal no botão */

            botao.textContent =
                opcao;


            /* Deixa a opção bloqueada inicialmente */

            botao.disabled =
                true;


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


/* Ação ao clicar na lupa */

lupaBtn.addEventListener(
    "click",
    () => {

        /* Impede a ação se estiver bloqueado ou finalizado */

        if (
            bloqueado ||
            jogoFinalizado
        ) {

            return;

        }


        /* Inicia a música caso ainda não tenha começado */

        iniciarMusica();


        /* Marca que a criança iniciou a investigação */

        investigando = true;


        /* Reproduz o som da lupa */

        somLupa();


        /* Adiciona a animação da lupa */

        lupaBtn.classList.add(
            "investigando"
        );


        /* Remove a animação após um tempo */

        setTimeout(
            () => {

                lupaBtn.classList.remove(
                    "investigando"
                );

            },
            500
        );


        /* Libera visualmente as opções */

        opcoesContainer.classList.remove(
            "bloqueadas"
        );


        /* Busca todos os botões das opções */

        const botoes =
            document.querySelectorAll(
                ".opcao"
            );


        /* Libera os botões */

        botoes.forEach(
            botao => {

                botao.disabled =
                    false;

            }
        );


        /* Altera a orientação abaixo do bilhete */

        perguntaFerramenta.textContent =
            "Qual é a ferramenta correta?";

    }
);


/* Verifica a resposta escolhida */

function verificarResposta(
    respostaEscolhida,
    botao
) {

    /* Só permite responder depois de clicar na lupa */

    if (
        !investigando ||
        bloqueado
    ) {

        return;

    }


    /* Pega os dados do desafio atual */

    const desafioAtual =
        desafios[indiceDesafio];


    /* Compara a resposta escolhida com a correta */

    if (
        respostaEscolhida ===
        desafioAtual.resposta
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

    /* Bloqueia novas respostas */

    bloqueado = true;


    /* Informa que o desafio foi acertado */

    acertouAtual = true;


    /* Pega os dados do desafio atual */

    const desafioAtual =
        desafios[indiceDesafio];


    /* Marca o botão como correto */

    botao.classList.add(
        "correta"
    );


    /* Mostra o sinal correto na frase */

    fraseElemento.innerHTML =
        `${desafioAtual.inicio} <span class="lacuna revelada">${desafioAtual.resposta}</span>`;


    /*
    Nos desafios de acento,
    mostra diretamente a frase completa.
    */

    if (
        desafioAtual.resposta ===
        "´" ||
        desafioAtual.resposta ===
        "~" ||
        desafioAtual.resposta ===
        "^"
    ) {

        fraseElemento.textContent =
            desafioAtual.fraseCompleta;

    }


    /* Adiciona o efeito de brilho no bilhete */

    bilhete.classList.add(
        "iluminado"
    );


    /* Adiciona pontos */

    pontos += 10;


    /* Atualiza a pontuação na tela */

    pontosElemento.textContent =
        `${pontos} pts`;


    /* Reproduz o som de acerto */

    somAcerto();


    /* Mostra a mensagem de acerto */

    setTimeout(
        () => {

            mostrarMensagem(
                "Muito bem!",
                `A frase correta é: ${desafioAtual.fraseCompleta}`
            );

        },
        700
    );

}


/* Executa as ações de uma resposta errada */

function respostaErrada(botao) {

    /* Bloqueia novos cliques */

    bloqueado = true;


    /* Informa que o desafio ainda não foi acertado */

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

            /* Finaliza se as vidas acabaram */

            if (vidas <= 0) {

                finalizarDerrota();

                return;

            }


            /* Mostra a mensagem de erro */

            mostrarMensagem(
                "Ops!",
                "Essa não é a ferramenta correta. Tente novamente!"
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


    /* Verifica cada vida */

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


        /* Reinicia caso o jogo já tenha terminado */

        if (jogoFinalizado) {

            reiniciarJogo();

            return;

        }


        /* Passa para o próximo desafio após um acerto */

        if (acertouAtual) {

            indiceDesafio++;


            /* Verifica se todos os desafios terminaram */

            if (
                indiceDesafio >=
                desafios.length
            ) {

                finalizarJogo();

                return;

            }


            /* Carrega o próximo desafio */

            carregarDesafio();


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


            /* Libera as opções novamente */

            botoes.forEach(
                botao => {

                    botao.disabled =
                        false;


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
        "Parabéns, detetive!";


    /* Mostra a pontuação final */

    textoMensagem.textContent =
        `Você encontrou todos os sinais misteriosos e fez ${pontos} pontos!`;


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
        "Fim da investigação!";


    /* Mostra a pontuação alcançada */

    textoMensagem.textContent =
        `Você fez ${pontos} pontos. Vamos investigar novamente?`;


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

        /* Para qualquer fala antes de sair */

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


/* Carrega o primeiro desafio */

carregarDesafio();


/* Fala a orientação no início */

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