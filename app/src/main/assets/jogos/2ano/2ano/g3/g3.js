/* LINHA DO TEMPO
   ANTIGO VS. MODERNO */


/* Elementos da página */

const imagemAntiga =
    document.getElementById("imagemAntiga");

const nomeAntigo =
    document.getElementById("nomeAntigo");

const opcoesContainer =
    document.getElementById("opcoes");

const conexao =
    document.getElementById("conexao");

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


/* Imagens das vidas */

const vidasElementos = [

    document.getElementById("vida1"),

    document.getElementById("vida2"),

    document.getElementById("vida3")

];


/* Variáveis de controle do jogo */

let vidas = 3;

let rodadaAtual = 0;

let podeResponder = true;


/* Dados das rodadas */

const rodadas = [

    {
        /* Objeto antigo mostrado na rodada */

        antigo: "MÁQUINA DE ESCREVER",

        imagemAntiga:
            "img/maqescrever.png",

        /* Resposta correta */

        correto:
            "COMPUTADOR",

        /* Opções de resposta */

        opcoes: [

            {
                nome: "COMPUTADOR",
                imagem: "img/laptop.png"
            },

            {
                nome: "CELULAR",
                imagem: "img/celular.png"
            },

            {
                nome: "RÁDIO",
                imagem: "img/radio.png"
            }

        ]
    },


    {
        /* Objeto antigo mostrado na rodada */

        antigo: "TELEFONE ANTIGO",

        imagemAntiga:
            "img/telefone.png",

        /* Resposta correta */

        correto:
            "CELULAR",

        /* Opções de resposta */

        opcoes: [

            {
                nome: "CELULAR",
                imagem: "img/celular.png"
            },

            {
                nome: "COMPUTADOR",
                imagem: "img/laptop.png"
            },

            {
                nome: "TELEVISÃO",
                imagem: "img/tv.png"
            }

        ]
    },


    {
        /* Objeto antigo mostrado na rodada */

        antigo: "LAMPIÃO",

        imagemAntiga:
            "img/lampiao.png",

        /* Resposta correta */

        correto:
            "LÂMPADA",

        /* Opções de resposta */

        opcoes: [

            {
                nome: "LÂMPADA",
                imagem: "img/lampada.png"
            },

            {
                nome: "RÁDIO",
                imagem: "img/radio.png"
            },

            {
                nome: "CELULAR",
                imagem: "img/celular.png"
            }

        ]
    }

];


/* Fala a orientação inicial do jogo */

function falarOrientacao() {

    /* Verifica se existe suporte para voz */

    if (!("speechSynthesis" in window)) {
        return;
    }


    /* Para qualquer fala anterior */

    window.speechSynthesis?.cancel();


    /* Texto da orientação */

    const texto =
        "Observe o objeto do passado. " +
        "Depois escolha qual objeto moderno " +
        "faz a mesma função ou é seu parente moderno. " +
        "Clique na resposta correta!";


    /* Cria a fala */

    const fala =
        new SpeechSynthesisUtterance(texto);


    /* Configura idioma, velocidade e tom */

    fala.lang = "pt-BR";

    fala.rate = 0.95;

    fala.pitch = 1.1;


    /* Reproduz a orientação */

    window.speechSynthesis.speak(fala);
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


    /* Notas usadas no som */

    const notas = [
        523,
        659,
        784
    ];


    /* Reproduz cada nota */

    notas.forEach(
        (frequencia, indice) => {

            const oscilador =
                audioContext.createOscillator();


            const volume =
                audioContext.createGain();


            const inicio =
                agora + indice * 0.09;


            /* Configura o tipo e a frequência */

            oscilador.type = "sine";

            oscilador.frequency.value =
                frequencia;


            /* Configura o volume */

            volume.gain.setValueAtTime(
                0.15,
                inicio
            );


            volume.gain.exponentialRampToValueAtTime(
                0.01,
                inicio + 0.25
            );


            /* Liga o som ao sistema de áudio */

            oscilador.connect(volume);

            volume.connect(
                audioContext.destination
            );


            /* Inicia e termina a nota */

            oscilador.start(inicio);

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
        audioContext.createOscillator();


    const volume =
        audioContext.createGain();


    /* Configura o tipo do som */

    oscilador.type = "sawtooth";


    /* Faz o som ficar mais grave */

    oscilador.frequency.setValueAtTime(
        220,
        agora
    );


    oscilador.frequency.exponentialRampToValueAtTime(
        110,
        agora + 0.3
    );


    /* Configura o volume */

    volume.gain.setValueAtTime(
        0.12,
        agora
    );


    volume.gain.exponentialRampToValueAtTime(
        0.01,
        agora + 0.35
    );


    /* Liga o som */

    oscilador.connect(volume);

    volume.connect(
        audioContext.destination
    );


    /* Reproduz o som */

    oscilador.start(agora);

    oscilador.stop(
        agora + 0.35
    );
}


/* Inicia a música ambiente */

function iniciarMusica() {

    /* Impede iniciar mais de uma vez */

    if (musicaIniciada) {
        return;
    }


    criarAudio();

    musicaIniciada = true;

    tocarSomAmbiente();
}


/* Cria pequenos sons de fundo */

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


    oscilador.type = "sine";


    /* Escolhe uma frequência aleatória */

    oscilador.frequency.setValueAtTime(
        220 + Math.random() * 140,
        agora
    );


    /* Muda a frequência durante o som */

    oscilador.frequency.exponentialRampToValueAtTime(
        450 + Math.random() * 180,
        agora + 0.45
    );


    /* Mantém o som ambiente baixo */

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


    /* Reproduz outro som depois de alguns segundos */

    setTimeout(
        tocarSomAmbiente,
        3200 + Math.random() * 2200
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


/* Carrega os dados da rodada atual */

function carregarRodada() {

    /* Verifica se todas as rodadas terminaram */

    if (
        rodadaAtual >=
        rodadas.length
    ) {

        mostrarVitoria();

        return;
    }


    /* Libera uma nova resposta */

    podeResponder = true;


    /* Remove o efeito de conexão */

    conexao.classList.remove(
        "ativa"
    );


    /* Pega os dados da rodada atual */

    const rodada =
        rodadas[rodadaAtual];


    /* Mostra a imagem do objeto antigo */

    imagemAntiga.src =
        rodada.imagemAntiga;


    imagemAntiga.alt =
        rodada.antigo;


    /* Mostra o nome do objeto antigo */

    nomeAntigo.textContent =
        rodada.antigo;


    /* Limpa as opções da rodada anterior */

    opcoesContainer.innerHTML = "";


    /* Cria os botões das opções */

    rodada.opcoes.forEach(
        opcao => {

            /* Cria o botão */

            const botao =
                document.createElement(
                    "button"
                );


            botao.classList.add(
                "opcao"
            );


            /* Cria a imagem da opção */

            const imagem =
                document.createElement(
                    "img"
                );


            imagem.src =
                opcao.imagem;


            imagem.alt =
                opcao.nome;


            /* Cria o nome da opção */

            const nome =
                document.createElement(
                    "span"
                );


            nome.textContent =
                opcao.nome;


            /* Coloca imagem e nome dentro do botão */

            botao.appendChild(
                imagem
            );


            botao.appendChild(
                nome
            );


            /* Verifica a resposta quando o botão é clicado */

            botao.addEventListener(
                "click",
                () => {

                    verificarResposta(
                        opcao.nome,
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


/* Verifica se a opção escolhida está correta */

function verificarResposta(
    resposta,
    botao
) {

    /* Impede vários cliques na mesma rodada */

    if (!podeResponder) {
        return;
    }


    podeResponder = false;


    /* Pega os dados da rodada atual */

    const rodada =
        rodadas[rodadaAtual];


    /* Compara a resposta escolhida com a correta */

    if (
        resposta ===
        rodada.correto
    ) {

        acertar(botao);

    }

    else {

        errar(botao);

    }
}


/* Executa as ações de uma resposta correta */

function acertar(botao) {

    /* Reproduz o som de acerto */

    somAcerto();


    /* Destaca a resposta correta */

    botao.classList.add(
        "correta"
    );


    /* Mostra o efeito de conexão entre os objetos */

    conexao.classList.add(
        "ativa"
    );


    /* Passa para a próxima rodada */

    setTimeout(
        () => {

            rodadaAtual++;

            carregarRodada();

        },
        1400
    );
}


/* Executa as ações de uma resposta errada */

function errar(botao) {

    /* Reproduz o som de erro */

    somErro();


    /* Remove uma vida */

    vidas--;


    /* Mostra o efeito de erro */

    botao.classList.add(
        "errada",
        "erro-animacao"
    );


    /* Atualiza as vidas na tela */

    atualizarVidas();


    /* Remove o efeito depois de um tempo */

    setTimeout(
        () => {

            botao.classList.remove(
                "errada",
                "erro-animacao"
            );


            /* Verifica se acabaram as vidas */

            if (vidas <= 0) {

                mostrarDerrota();

            }

            else {

                /* Libera uma nova tentativa */

                podeResponder = true;

            }

        },
        700
    );
}


/* Atualiza a aparência das vidas */

function atualizarVidas() {

    vidasElementos.forEach(
        (vida, indice) => {

            /* Marca as vidas perdidas */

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


/* Mostra a mensagem de vitória */

function mostrarVitoria() {
  window.LudikoGame?.finish(true, vidas);

    /* Define o título da mensagem */

    tituloMensagem.textContent =
        "Parabéns!";


    /* Define o texto da mensagem */

    textoMensagem.textContent =
        "Você encontrou todos os pares entre o passado e o presente!";


    /* Define o texto do botão */

    proximoBtn.textContent =
        "Jogar novamente";


    /* Mostra a janela de mensagem */

    mensagem.classList.add(
        "ativa"
    );
}


/* Mostra a mensagem de derrota */

function mostrarDerrota() {
  window.LudikoGame?.finish(false, vidas);

    /* Define o título da mensagem */

    tituloMensagem.textContent =
        "Fim de jogo";


    /* Define o texto da mensagem */

    textoMensagem.textContent =
        "Suas vidas acabaram. Observe os objetos e tente novamente!";


    /* Define o texto do botão */

    proximoBtn.textContent =
        "Tentar novamente";


    /* Mostra a janela de mensagem */

    mensagem.classList.add(
        "ativa"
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


        /* Fala a orientação depois de um pequeno tempo */

        setTimeout(
            falarOrientacao,
            700
        );

    }
);