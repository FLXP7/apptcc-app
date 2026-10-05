let ultimoToqueResposta = -Infinity;
/* JOGO DAS PROFISSÕES E FERRAMENTAS */


/* Pega os elementos da tela */

const imagemProfissao =
    document.getElementById("imagemProfissao");

const nomeProfissao =
    document.getElementById("nomeProfissao");

const textoInstrucao =
    document.getElementById("textoInstrucao");

const areaObjetos =
    document.getElementById("areaObjetos");

const itensMaleta =
    document.getElementById("itensMaleta");

const maleta =
    document.getElementById("maleta");

const somBtn =
    document.getElementById("somBtn");

const homeBtn =
    document.getElementById("homeBtn");

const mensagem =
    document.getElementById("mensagem");

const tituloMensagem =
    document.getElementById("tituloMensagem");

const textoMensagem =
    document.getElementById("textoMensagem");

const proximoBtn =
    document.getElementById("proximoBtn");


/* Guarda as imagens das vidas */

const vidasElementos = [

    document.getElementById("vida1"),

    document.getElementById("vida2"),

    document.getElementById("vida3")

];


/* Guarda os dados atuais do jogo */

let vidas = 3;

let rodadaAtual = 0;

let acertosDaRodada = 0;

let podeResponder = true;


/* DADOS DAS RODADAS */

/* Lista das profissões, objetos e respostas corretas */

const rodadas = [

    {
        profissao: "BOMBEIRO",

        imagem:
            "img/bombeiro.png",

        corretos: [
            "CAPACETE",
            "MACHADINHA"
        ],

        objetos: [

            {
                nome: "CAPACETE",
                imagem:
                    "img/capaceteBombe.png"
            },

            {
                nome: "MACHADINHA",
                imagem:
                    "img/machadinho.png"
            },

            {
                nome: "ESTETOSCÓPIO",
                imagem:
                    "img/esteto.png"
            },

            {
                nome: "PRANCHETA",
                imagem:
                    "img/prancheta.png"
            }

        ]
    },


    {
        profissao: "MÉDICO",

        imagem:
            "img/medica.png",

        corretos: [
            "ESTETOSCÓPIO",
            "SERINGA"
        ],

        objetos: [

            {
                nome: "ESTETOSCÓPIO",
                imagem:
                    "img/esteto.png"
            },

            {
                nome: "SERINGA",
                imagem:
                    "img/seringa.png"
            },

            {
                nome: "COLHER",
                imagem:
                    "img/colheres.png"
            },

            {
                nome: "LUVAS",
                imagem:
                    "img/luvas.png"
            }

        ]
    },


    {
        profissao: "COZINHEIRO",

        imagem:
            "img/cozinheira.png",

        corretos: [
            "CHAPÉU",
            "COLHER"
        ],

        objetos: [

            {
                nome: "CHAPÉU",
                imagem:
                    "img/chapeuCozi.png"
            },

            {
                nome: "COLHER",
                imagem:
                    "img/colheres.png"
            },

            {
                nome: "SERINGA",
                imagem:
                    "img/seringa.png"
            },

            {
                nome: "CAPACETE",
                imagem:
                    "img/capaceteAstro.png"
            }

        ]
    },


    {
        profissao: "ASTRONAUTA",

        imagem:
            "img/astronauta.png",

        corretos: [
            "CAPACETE",
            "FOGUETE"
        ],

        objetos: [

            {
                nome: "CAPACETE",
                imagem:
                    "img/capaceteAstro.png"
            },

            {
                nome: "FOGUETE",
                imagem:
                    "img/foguete.png"
            },

            {
                nome: "COLHER",
                imagem:
                    "img/colheres.png"
            },

            {
                nome: "ESTETOSCÓPIO",
                imagem:
                    "img/esteto.png"
            }

        ]
    }

];


/* ORIENTAÇÃO FALADA */

/* Fala a instrução da rodada atual */

function falarOrientacao() {
    if (!rodadas[rodadaAtual]) return;


    /* Verifica se o navegador aceita voz */

    if (!("speechSynthesis" in window)) {
        return;
    }


    /* Para a fala anterior */

    window.speechSynthesis?.cancel();


    /* Pega a rodada atual */

    const rodada =
        rodadas[rodadaAtual];


    /* Monta o texto da orientação */

    const texto =
        "Observe a profissão " +
        rodada.profissao +
        ". Clique nos objetos que pertencem a essa profissão. " +
        "Escolha com atenção e coloque os itens corretos na maleta.";


    /* Cria a fala */

    const fala =
        new SpeechSynthesisUtterance(texto);


    /* Configura a voz */

    fala.lang = "pt-BR";

    fala.rate = 0.95;

    fala.pitch = 1.1;


    /* Reproduz a fala */

    window.speechSynthesis.speak(fala);
}


/* Repete a orientação ao clicar no som */

somBtn.addEventListener(
    "click",
    falarOrientacao
);


/* ÁUDIO */

let audioContext = null;

let musicaIniciada = false;


/* Prepara o sistema de áudio */

function criarAudio() {

    if (!audioContext) {

        audioContext =
            new (
                window.AudioContext ||
                window.webkitAudioContext
            )();

    }
}


/* SOM DE ACERTO */

/* Toca um som quando o jogador acerta */

function somAcerto() {
  window.LudikoGame?.correct();

    criarAudio();


    const agora =
        audioContext.currentTime;


    const notas = [
        523,
        659,
        784
    ];


    /* Toca as notas uma depois da outra */

    notas.forEach(
        (frequencia, indice) => {

            const oscilador =
                audioContext.createOscillator();


            const volume =
                audioContext.createGain();


            const inicio =
                agora + indice * 0.08;


            oscilador.type =
                "sine";


            oscilador.frequency.value =
                frequencia;


            volume.gain.setValueAtTime(
                0.14,
                inicio
            );


            volume.gain.exponentialRampToValueAtTime(
                0.01,
                inicio + 0.25
            );


            oscilador.connect(volume);

            volume.connect(
                audioContext.destination
            );


            oscilador.start(inicio);

            oscilador.stop(
                inicio + 0.25
            );

        }
    );
}


/* SOM DE ERRO */

/* Toca um som quando o jogador erra */

function somErro() {
  window.LudikoGame?.wrong();

    criarAudio();


    const agora =
        audioContext.currentTime;


    const oscilador =
        audioContext.createOscillator();


    const volume =
        audioContext.createGain();


    oscilador.type =
        "sawtooth";


    oscilador.frequency.setValueAtTime(
        220,
        agora
    );


    oscilador.frequency.exponentialRampToValueAtTime(
        110,
        agora + 0.3
    );


    volume.gain.setValueAtTime(
        0.12,
        agora
    );


    volume.gain.exponentialRampToValueAtTime(
        0.01,
        agora + 0.35
    );


    oscilador.connect(volume);

    volume.connect(
        audioContext.destination
    );


    oscilador.start(agora);

    oscilador.stop(
        agora + 0.35
    );
}


/* MÚSICA AMBIENTE */

/* Inicia o som ambiente uma vez */

function iniciarMusica() {

    if (musicaIniciada) {
        return;
    }


    criarAudio();

    musicaIniciada = true;

    tocarSomAmbiente();
}


/* Cria sons leves de fundo */

function tocarSomAmbiente() {

    if (!audioContext) {
        return;
    }


    const agora =
        audioContext.currentTime;


    const oscilador =
        audioContext.createOscillator();


    const volume =
        audioContext.createGain();


    oscilador.type =
        "sine";


    /* Escolhe uma frequência aleatória */

    oscilador.frequency.setValueAtTime(
        200 + Math.random() * 150,
        agora
    );


    oscilador.frequency.exponentialRampToValueAtTime(
        480 + Math.random() * 180,
        agora + 0.45
    );


    volume.gain.setValueAtTime(
        0.01,
        agora
    );


    volume.gain.exponentialRampToValueAtTime(
        0.001,
        agora + 0.5
    );


    oscilador.connect(volume);

    volume.connect(
        audioContext.destination
    );


    oscilador.start(agora);

    oscilador.stop(
        agora + 0.5
    );


    /* Repete o som depois de alguns segundos */

    setTimeout(
        tocarSomAmbiente,
        3000 + Math.random() * 2500
    );
}


/* Inicia o áudio após o primeiro clique */

document.addEventListener(
    "click",
    iniciarMusica,
    {
        once: true
    }
);


/* CARREGAR RODADA */

/* Mostra os dados da rodada atual */

function carregarRodada() {

    /* Verifica se todas as rodadas terminaram */

    if (
        rodadaAtual >=
        rodadas.length
    ) {

        mostrarVitoria();

        return;
    }


    /* Pega a rodada atual */

    const rodada =
        rodadas[rodadaAtual];


    /* Reinicia os acertos da rodada */

    acertosDaRodada = 0;

    podeResponder = true;


    /* Limpa os itens da maleta */

    itensMaleta.innerHTML = "";


    /* Atualiza a imagem da profissão */

    imagemProfissao.src =
        rodada.imagem;


    imagemProfissao.alt =
        rodada.profissao;


    /* Atualiza o nome da profissão */

    nomeProfissao.textContent =
        rodada.profissao;


    /* Atualiza a instrução */

    textoInstrucao.innerHTML =
        "Clique nos objetos que pertencem ao " +
        "<span class='destaque-profissao'>" +
        rodada.profissao +
        "</span>!";


    /* Limpa os objetos anteriores */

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


            botao.setAttribute(
                "aria-label",
                objeto.nome
            );


            /* Cria a imagem do objeto */

            const imagem =
                document.createElement(
                    "img"
                );


            imagem.src =
                objeto.imagem;


            imagem.alt =
                objeto.nome;


            /* Coloca a imagem no botão */

            botao.appendChild(
                imagem
            );


            /* Verifica o objeto escolhido */

            botao.addEventListener(
                "click",
                () => {

                    verificarObjeto(
                        objeto,
                        botao
                    );

                }
            );


            /* Coloca o botão na tela */

            areaObjetos.appendChild(
                botao
            );

        }
    );
}


/* VERIFICAR OBJETO */

/* Verifica se o objeto pertence à profissão */

function verificarObjeto(
    objeto,
    botao
) {
    if (vidas <= 0 || mensagem.classList.contains("ativa") || Date.now() - ultimoToqueResposta < 500) return;
    ultimoToqueResposta = Date.now();


    /* Impede resposta quando a rodada terminou */

    if (!podeResponder) {
        return;
    }


    /* Impede novo clique em objeto usado */

    if (
        botao.classList.contains(
            "usado"
        )
    ) {
        return;
    }


    /* Pega a rodada atual */

    const rodada =
        rodadas[rodadaAtual];


    /* Confere se o objeto está na lista correta */

    const correto =
        rodada.corretos.includes(
            objeto.nome
        );


    /* Executa acerto ou erro */

    if (correto) {

        acertarObjeto(
            objeto,
            botao
        );

    }

    else {

        errarObjeto(
            botao
        );

    }
}


/* ACERTO */

/* Executa as ações de uma resposta correta */

function acertarObjeto(
    objeto,
    botao
) {

    /* Toca o som */

    somAcerto();


    /* Mostra o efeito correto */

    botao.classList.add("correto", "usado");


    /* Soma um acerto */

    acertosDaRodada++;


    /* Coloca o objeto na maleta */

    colocarNaMaleta(
        objeto
    );


    /* Faz a maleta brilhar */

    maleta.classList.add(
        "brilhar"
    );


    /* Esconde o objeto depois da animação */

    setTimeout(
        () => {

            botao.classList.add(
                "usado"
            );


            maleta.classList.remove(
                "brilhar"
            );

        },
        400
    );


    /* Pega a rodada atual */

    const rodada =
        rodadas[rodadaAtual];


    /* Verifica se todos os itens corretos foram encontrados */

    if (
        acertosDaRodada ===
        rodada.corretos.length
    ) {

        /* Bloqueia novos cliques */

        podeResponder = false;


        /* Passa para a próxima rodada */

        setTimeout(
            () => {

                rodadaAtual++;

                carregarRodada();

                falarOrientacao();

            },
            1200
        );

    }
}


/* COLOCAR ITEM NA MALETA */

/* Adiciona a imagem do objeto dentro da maleta */

function colocarNaMaleta(
    objeto
) {

    const imagem =
        document.createElement(
            "img"
        );


    imagem.src =
        objeto.imagem;


    imagem.alt =
        objeto.nome;


    imagem.classList.add(
        "item-guardado"
    );


    itensMaleta.appendChild(
        imagem
    );
}


/* ERRO */

/* Executa as ações de uma resposta errada */

function errarObjeto(
    botao
) {

    /* Toca o som */

    somErro();


    /* Remove uma vida */

    vidas--;


    /* Mostra o efeito de erro */

    botao.classList.add(
        "errado",
        "tremer"
    );


    /* Atualiza as vidas */

    atualizarVidas();


    /* Remove o efeito de erro */

    setTimeout(
        () => {

            botao.classList.remove(
                "errado",
                "tremer"
            );

        },
        500
    );


    /* Verifica se as vidas acabaram */

    if (vidas <= 0) {

        podeResponder = false;


        setTimeout(
            mostrarDerrota,
            600
        );

    }
}


/* ATUALIZAR VIDAS */

/* Atualiza as vidas mostradas na tela */

function atualizarVidas() {

    vidasElementos.forEach(
        (vida, indice) => {

            if (indice >= vidas) {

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


/* VITÓRIA */

/* Mostra a mensagem quando todas as rodadas terminam */

function mostrarVitoria() {
  window.LudikoGame?.finish(true, vidas);

    /* Para a fala anterior */

    window.speechSynthesis?.cancel();


    /* Atualiza a mensagem */

    tituloMensagem.textContent =
        "Parabéns!";


    textoMensagem.textContent =
        "Você encontrou todas as ferramentas das profissões!";


    proximoBtn.textContent =
        "Jogar novamente";


    /* Mostra a janela */

    mensagem.classList.add(
        "ativa"
    );


    /* Fala a mensagem */

    falarTexto(
        "Parabéns! Você encontrou todas as ferramentas!"
    );
}


/* DERROTA */

/* Mostra a mensagem quando as vidas acabam */

function mostrarDerrota() {
  window.LudikoGame?.finish(false, vidas);

    /* Para a fala anterior */

    window.speechSynthesis?.cancel();


    /* Atualiza a mensagem */

    tituloMensagem.textContent =
        "Fim de jogo";


    textoMensagem.textContent =
        "Suas vidas acabaram. Observe melhor os objetos e tente novamente!";


    proximoBtn.textContent =
        "Tentar novamente";


    /* Mostra a janela */

    mensagem.classList.add(
        "ativa"
    );


    /* Fala a mensagem */

    falarTexto(
        "Suas vidas acabaram. Tente novamente!"
    );
}


/* FALAR TEXTO */

/* Fala o texto recebido pela função */

function falarTexto(texto) {

    /* Verifica se o navegador aceita voz */

    if (!("speechSynthesis" in window)) {
        return;
    }


    /* Cria a fala */

    const fala =
        new SpeechSynthesisUtterance(
            texto
        );


    /* Configura a voz */

    fala.lang = "pt-BR";

    fala.rate = 0.95;

    fala.pitch = 1.1;


    /* Reproduz a fala */

    window.speechSynthesis.speak(
        fala
    );
}


/* BOTÃO REINICIAR */

/* Reinicia o jogo */

proximoBtn.addEventListener(
    "click",
    () => {

        /* Para a fala */

        window.speechSynthesis?.cancel();


        /* Recarrega a página */

        window.location.reload();

    }
);


/* BOTÃO HOME */

/* Volta para a tela principal */

homeBtn.addEventListener(
    "click",
    () => {

        /* Para a fala */

        window.speechSynthesis?.cancel();


        /* Abre a página inicial */

        window.LudikoGame.home();

    }
);


/* INICIAR JOGO */

/* Executa quando a página termina de carregar */

window.addEventListener(
    "load",
    () => {

        /* Carrega a primeira rodada */

        carregarRodada();


        /* Fala a orientação depois de um pequeno tempo */

        setTimeout(
            falarOrientacao,
            700
        );

    }
);