let ultimoToqueResposta = -Infinity;
/* DETETIVE DAS FORMAS */


/* Elementos da página */

const areaObjetos =
    document.getElementById(
        "areaObjetos"
    );

const formaAtual =
    document.getElementById(
        "formaAtual"
    );

const pontosElemento =
    document.getElementById(
        "pontos"
    );

const somBtn =
    document.getElementById(
        "somBtn"
    );

const homeBtn =
    document.getElementById(
        "homeBtn"
    );

const mensagem =
    document.getElementById(
        "mensagem"
    );

const tituloMensagem =
    document.getElementById(
        "tituloMensagem"
    );

const textoMensagem =
    document.getElementById(
        "textoMensagem"
    );

const proximoBtn =
    document.getElementById(
        "proximoBtn"
    );


/* Imagens das vidas */

const vidasElementos = [

    document.getElementById(
        "vida1"
    ),

    document.getElementById(
        "vida2"
    ),

    document.getElementById(
        "vida3"
    )

];


/* Variáveis de controle do jogo */

let vidas = 3;

let pontos = 0;

let rodadaAtual = 0;

let acertosRodada = 0;

let jogoFinalizado = false;


/* Dados das rodadas */

const rodadas = [

    /* Rodada do círculo */

    {
        forma:
            "CÍRCULO",

        /* Objetos corretos desta rodada */

        corretos: [
            "BOLA",
            "MOEDA"
        ],

        /* Objetos mostrados na tela */

        objetos: [

            {
                nome: "BOLA",
                imagem:
                    "img/bola.png"
            },

            {
                nome: "JANELA",
                imagem:
                    "img/janela.png"
            },

            {
                nome: "MOEDA",
                imagem:
                    "img/moeda.png"
            },

            {
                nome: "PIZZA",
                imagem:
                    "img/pizza.png"
            }

        ]
    },


    /* Rodada do triângulo */

    {
        forma:
            "TRIÂNGULO",

        corretos: [
            "PIZZA",
            "PIRÂMIDE"
        ],

        objetos: [

            {
                nome: "PIZZA",
                imagem:
                    "img/pizza.png"
            },

            {
                nome: "RELÓGIO",
                imagem:
                    "img/relogio.png"
            },

            {
                nome: "PIRÂMIDE",
                imagem:
                    "img/piramede.png"
            },

            {
                nome: "PORTA",
                imagem:
                    "img/porta.png"
            }

        ]
    },


    /* Rodada do retângulo */

    {
        forma:
            "RETÂNGULO",

        corretos: [
            "PORTA",
            "JANELA"
        ],

        objetos: [

            {
                nome: "PORTA",
                imagem:
                    "img/porta.png"
            },

            {
                nome: "LUA",
                imagem:
                    "img/lua.png"
            },

            {
                nome: "JANELA",
                imagem:
                    "img/janela.png"
            },

            {
                nome: "BOLA",
                imagem:
                    "img/bola.png"
            }

        ]
    },


    /* Nova rodada do círculo com outros objetos */

    {
        forma:
            "CÍRCULO",

        corretos: [
            "RELÓGIO",
            "VENTILADOR"
        ],

        objetos: [

            {
                nome: "RELÓGIO",
                imagem:
                    "img/relogio.png"
            },

            {
                nome: "MALA",
                imagem:
                    "img/mala.png"
            },

            {
                nome: "VENTILADOR",
                imagem:
                    "img/ventilador.png"
            },

            {
                nome: "PORTA",
                imagem:
                    "img/porta.png"
            }

        ]
    }

];


/* Fala a orientação da rodada */

function falarOrientacao() {
    if (!rodadas[rodadaAtual]) return;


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


    /* Pega a rodada atual */

    const rodada =
        rodadas[rodadaAtual];


    /* Monta o texto da orientação */

    const texto =
        "Seja um detetive das formas! " +
        "Observe os objetos e encontre todos os que parecem um " +
        rodada.forma +
        ". Clique nos objetos corretos.";


    /* Cria a fala */

    const fala =
        new SpeechSynthesisUtterance(
            texto
        );


    /* Configura a voz */

    fala.lang =
        "pt-BR";


    fala.rate =
        0.95;


    fala.pitch =
        1.1;


    /* Reproduz a orientação */

    window.speechSynthesis.speak(
        fala
    );
}


/* Repete a orientação ao clicar no botão de som */

somBtn.addEventListener(
    "click",
    falarOrientacao
);


/* Controle do sistema de áudio */

let audioContext = null;

let musicaIniciada = false;


/* Cria o sistema de áudio */

function criarAudio() {

    if (!audioContext) {

        audioContext =
            new (
                window.AudioContext ||
                window.webkitAudioContext
            )();

    }
}


/* Reproduz o som de acerto */

function somAcerto() {
  window.LudikoGame?.correct();

    criarAudio();


    const agora =
        audioContext.currentTime;


    /* Notas usadas no som de acerto */

    const notas = [
        523,
        659,
        784
    ];


    /* Reproduz cada nota */

    notas.forEach(
        (
            frequencia,
            indice
        ) => {

            const oscilador =
                audioContext
                    .createOscillator();


            const volume =
                audioContext
                    .createGain();


            const inicio =
                agora +
                indice * 0.08;


            /* Define o tipo de som */

            oscilador.type =
                "sine";


            /* Define a frequência */

            oscilador.frequency.value =
                frequencia;


            /* Define o volume inicial */

            volume.gain
                .setValueAtTime(
                    0.14,
                    inicio
                );


            /* Diminui o volume aos poucos */

            volume.gain
                .exponentialRampToValueAtTime(
                    0.01,
                    inicio + 0.25
                );


            /* Liga o som ao sistema de áudio */

            oscilador.connect(
                volume
            );


            volume.connect(
                audioContext.destination
            );


            /* Inicia a nota */

            oscilador.start(
                inicio
            );


            /* Finaliza a nota */

            oscilador.stop(
                inicio + 0.25
            );

        }
    );
}


/* Reproduz o som de erro */

function somErro() {
  window.LudikoGame?.wrong();

    criarAudio();


    const agora =
        audioContext.currentTime;


    const oscilador =
        audioContext
            .createOscillator();


    const volume =
        audioContext
            .createGain();


    /* Define o tipo de som */

    oscilador.type =
        "sawtooth";


    /* Define a frequência inicial */

    oscilador.frequency
        .setValueAtTime(
            220,
            agora
        );


    /* Faz o som ficar mais grave */

    oscilador.frequency
        .exponentialRampToValueAtTime(
            110,
            agora + 0.3
        );


    /* Define o volume */

    volume.gain
        .setValueAtTime(
            0.12,
            agora
        );


    /* Diminui o volume até o final */

    volume.gain
        .exponentialRampToValueAtTime(
            0.01,
            agora + 0.35
        );


    /* Liga o som ao sistema de áudio */

    oscilador.connect(
        volume
    );


    volume.connect(
        audioContext.destination
    );


    /* Reproduz o som */

    oscilador.start(
        agora
    );


    oscilador.stop(
        agora + 0.35
    );
}


/* Inicia o som ambiente */

function iniciarMusica() {

    /* Impede que seja iniciado várias vezes */

    if (musicaIniciada) {
        return;
    }


    criarAudio();


    musicaIniciada = true;


    tocarSomAmbiente();
}


/* Cria pequenos sons suaves de fundo */

function tocarSomAmbiente() {

    if (!audioContext) {
        return;
    }


    const agora =
        audioContext.currentTime;


    const oscilador =
        audioContext
            .createOscillator();


    const volume =
        audioContext
            .createGain();


    /* Define um som suave */

    oscilador.type =
        "sine";


    /* Escolhe uma frequência inicial aleatória */

    oscilador.frequency
        .setValueAtTime(
            210 +
            Math.random() * 150,
            agora
        );


    /* Altera a frequência durante o som */

    oscilador.frequency
        .exponentialRampToValueAtTime(
            470 +
            Math.random() * 190,
            agora + 0.45
        );


    /* Mantém o volume baixo */

    volume.gain
        .setValueAtTime(
            0.01,
            agora
        );


    volume.gain
        .exponentialRampToValueAtTime(
            0.001,
            agora + 0.5
        );


    oscilador.connect(
        volume
    );


    volume.connect(
        audioContext.destination
    );


    oscilador.start(
        agora
    );


    oscilador.stop(
        agora + 0.5
    );


    /* Reproduz outro som depois de alguns segundos */

    setTimeout(
        tocarSomAmbiente,
        3000 +
        Math.random() * 2500
    );
}


/* Inicia o áudio após o primeiro clique na página */

document.addEventListener(
    "click",
    iniciarMusica,
    {
        once: true
    }
);


/* Carrega os objetos da rodada atual */

function carregarRodada() {

    /* Verifica se todas as rodadas foram concluídas */

    if (
        rodadaAtual >=
        rodadas.length
    ) {

        mostrarVitoria();

        return;
    }


    /* Pega os dados da rodada atual */

    const rodada =
        rodadas[rodadaAtual];


    /* Reinicia os acertos da rodada */

    acertosRodada = 0;


    /* Mostra o nome da forma que deve ser encontrada */

    formaAtual.textContent =
        rodada.forma;


    /* Remove os objetos da rodada anterior */

    areaObjetos.innerHTML = "";


    /* Cria os objetos da rodada */

    rodada.objetos.forEach(
        objeto => {

            /* Cria o botão do objeto */

            const botao =
                document.createElement(
                    "button"
                );


            botao.classList.add(
                "objeto"
            );


            /* Adiciona um nome acessível ao botão */

            botao.setAttribute(
                "aria-label",
                objeto.nome
            );


            /* Cria a imagem do objeto */

            const imagem =
                document.createElement(
                    "img"
                );


            /* Define a imagem */

            imagem.src =
                objeto.imagem;


            /* Define o texto alternativo */

            imagem.alt =
                objeto.nome;


            /* Coloca a imagem dentro do botão */

            botao.appendChild(
                imagem
            );


            /* Verifica o objeto quando ele é clicado */

            botao.addEventListener(
                "click",
                () => {

                    verificarObjeto(
                        objeto,
                        botao
                    );

                }
            );


            /* Coloca o objeto na tela */

            areaObjetos.appendChild(
                botao
            );

        }
    );
}


/* Verifica se o objeto escolhido pertence à forma atual */

function verificarObjeto(
    objeto,
    botao
) {
    if (vidas <= 0 || mensagem.classList.contains("ativa") || Date.now() - ultimoToqueResposta < 500) return;
    ultimoToqueResposta = Date.now();


    /* Impede respostas depois do fim do jogo */

    if (jogoFinalizado) {
        return;
    }


    /* Impede clicar novamente em um objeto já encontrado */

    if (
        botao.classList.contains(
            "encontrado"
        )
    ) {
        return;
    }


    /* Pega a rodada atual */

    const rodada =
        rodadas[rodadaAtual];


    /* Verifica se o objeto está na lista de respostas corretas */

    if (acertosRodada >= rodada.corretos.length) return;
    const correto =
        rodada.corretos.includes(
            objeto.nome
        );


    if (correto) {

        acertarObjeto(
            botao
        );

    }

    else {

        errarObjeto(
            botao
        );

    }
}


/* Executa as ações quando um objeto correto é escolhido */

function acertarObjeto(
    botao
) {

    /* Reproduz o som de acerto */

    somAcerto();


    /* Marca o objeto como correto e encontrado */

    botao.classList.add(
        "correto",
        "encontrado"
    );


    /* Aumenta os acertos da rodada */

    acertosRodada++;


    /* Adiciona pontos */

    pontos += 50;


    /* Atualiza a pontuação na tela */

    pontosElemento.textContent =
        pontos + " pts";


    /* Pega os dados da rodada */

    const rodada =
        rodadas[rodadaAtual];


    /* Verifica se todos os objetos corretos foram encontrados */

    if (
        acertosRodada ===
        rodada.corretos.length
    ) {

        setTimeout(
            () => {

                /* Passa para a próxima rodada */

                rodadaAtual++;


                /* Verifica se ainda existem rodadas */

                if (
                    rodadaAtual <
                    rodadas.length
                ) {

                    carregarRodada();

                    falarOrientacao();

                }

                else {

                    mostrarVitoria();

                }

            },
            1100
        );

    }
}


/* Executa as ações quando um objeto errado é escolhido */

function errarObjeto(
    botao
) {

    /* Reproduz o som de erro */

    somErro();


    /* Remove uma vida */

    vidas--;


    /* Mostra o efeito visual de erro */

    botao.classList.add(
        "errado",
        "tremer"
    );


    /* Atualiza as vidas na tela */

    atualizarVidas();


    /* Remove o efeito depois de um tempo */

    setTimeout(
        () => {

            botao.classList.remove(
                "errado",
                "tremer"
            );

        },
        500
    );


    /* Verifica se todas as vidas acabaram */

    if (vidas <= 0) {

        jogoFinalizado = true;


        setTimeout(
            mostrarDerrota,
            600
        );

    }
}


/* Atualiza a aparência das vidas */

function atualizarVidas() {

    vidasElementos.forEach(
        (
            vida,
            indice
        ) => {

            /* Marca as vidas que foram perdidas */

            if (
                indice >= vidas
            ) {

                vida.classList.add(
                    "perdida"
                );

            }

            else {

                vida.classList.remove(
                    "perdida"
                );

            }

        }
    );
}


/* Mostra a mensagem de vitória */

function mostrarVitoria() {
  window.LudikoGame?.finish(true, vidas);

    /* Impede novas respostas */

    jogoFinalizado = true;


    /* Para qualquer fala anterior */

    window.speechSynthesis?.cancel();


    /* Define o título */

    tituloMensagem.textContent =
        "Parabéns!";


    /* Define o texto da vitória */

    textoMensagem.textContent =
        "Você identificou corretamente todas as formas geométricas!";


    /* Define o texto do botão */

    proximoBtn.textContent =
        "Jogar novamente";


    /* Mostra a janela final */

    mensagem.classList.add(
        "ativa"
    );


    /* Fala a mensagem de vitória */

    falarTexto(
        "Parabéns! Você é um ótimo detetive das formas!"
    );
}


/* Mostra a mensagem de derrota */

function mostrarDerrota() {
  window.LudikoGame?.finish(false, vidas);

    /* Para qualquer fala anterior */

    window.speechSynthesis?.cancel();


    /* Define o título */

    tituloMensagem.textContent =
        "Fim de jogo";


    /* Define o texto da derrota */

    textoMensagem.textContent =
        "Suas vidas acabaram. Observe o formato dos objetos e tente novamente!";


    /* Define o texto do botão */

    proximoBtn.textContent =
        "Tentar novamente";


    /* Mostra a janela final */

    mensagem.classList.add(
        "ativa"
    );


    /* Fala a mensagem de derrota */

    falarTexto(
        "Suas vidas acabaram. Tente novamente!"
    );
}


/* Fala uma mensagem recebida pela função */

function falarTexto(
    texto
) {

    /* Verifica se existe suporte para voz */

    if (
        !(
            "speechSynthesis"
            in window
        )
    ) {
        return;
    }


    /* Cria a fala */

    const fala =
        new SpeechSynthesisUtterance(
            texto
        );


    /* Configura a voz */

    fala.lang =
        "pt-BR";


    fala.rate =
        0.95;


    fala.pitch =
        1.1;


    /* Reproduz a fala */

    window.speechSynthesis.speak(
        fala
    );
}


/* Reinicia o jogo */

proximoBtn.addEventListener(
    "click",
    () => {

        /* Para qualquer fala */

        window.speechSynthesis?.cancel();


        /* Recarrega a página */

        window.location.reload();

    }
);


/* Volta para a página inicial */

homeBtn.addEventListener(
    "click",
    () => {

        /* Para qualquer fala */

        window.speechSynthesis?.cancel();


        /* Abre a página do primeiro ano */

        window.LudikoGame.home();

    }
);


/* Ações realizadas quando o jogo abre */

window.addEventListener(
    "load",
    () => {

        /* Carrega a primeira rodada */

        carregarRodada();


        /* Fala a orientação inicial */

        setTimeout(
            falarOrientacao,
            700
        );

    }
);