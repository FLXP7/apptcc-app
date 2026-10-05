/* JARDIM DAS FORMAS E GEOMETRIA */


/* Elementos da página */

const sequencia =
    document.getElementById("sequencia");

const opcoesContainer =
    document.getElementById("opcoes");

const lumi =
    document.getElementById("lumi");

const pontosElemento =
    document.getElementById("pontos");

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

const passos =
    document.querySelectorAll(".passo");


/* Imagens das vidas */

const vidasElementos = [

    document.getElementById("vida1"),

    document.getElementById("vida2"),

    document.getElementById("vida3")

];


/* Variáveis de controle do jogo */

let vidas = 3;

let pontos = 0;

let rodadaAtual = 0;

let posicaoLumi = 0;

let podeResponder = true;


/* Lista dos desafios */

const desafios = [

    {
        /* Sequência mostrada na primeira rodada */

        sequencia:
            '2 - 4 - 6 - <span class="interrogacao">?</span> - 10',

        /* Resposta correta */

        resposta: 8,

        /* Opções de resposta */

        opcoes: [
            7,
            8,
            5
        ]
    },


    {
        sequencia:
            '5 - 10 - 15 - <span class="interrogacao">?</span> - 25',

        resposta: 20,

        opcoes: [
            18,
            20,
            22
        ]
    },


    {
        sequencia:
            '3 - 6 - 9 - <span class="interrogacao">?</span> - 15',

        resposta: 12,

        opcoes: [
            12,
            11,
            13
        ]
    },


    {
        sequencia:
            '10 - 20 - 30 - <span class="interrogacao">?</span> - 50',

        resposta: 40,

        opcoes: [
            35,
            45,
            40
        ]
    },


    {
        sequencia:
            '1 - 3 - 5 - <span class="interrogacao">?</span> - 9',

        resposta: 7,

        opcoes: [
            6,
            7,
            8
        ]
    }

];


/* Fala a orientação inicial do jogo */

function falarOrientacao() {

    /* Verifica se o navegador possui suporte para voz */

    if (!("speechSynthesis" in window)) {
        return;
    }


    /* Para qualquer fala anterior */

    window.speechSynthesis?.cancel();


    /* Texto da orientação */

    const texto =
        "Observe a sequência de números. " +
        "Descubra qual número está faltando " +
        "e clique na resposta correta. " +
        "A cada acerto, a Lumi avança um passo até a chegada!";


    /* Cria a fala */

    const fala =
        new SpeechSynthesisUtterance(texto);


    /* Configura a voz */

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


    /* Notas usadas no som de acerto */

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
                agora +
                indice * 0.09;


            /* Define o tipo do som */

            oscilador.type =
                "sine";


            /* Define a frequência da nota */

            oscilador.frequency.value =
                frequencia;


            /* Define o volume inicial */

            volume.gain.setValueAtTime(
                0.15,
                inicio
            );


            /* Diminui o volume aos poucos */

            volume.gain.exponentialRampToValueAtTime(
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
        audioContext.createOscillator();


    const volume =
        audioContext.createGain();


    /* Define o tipo do som */

    oscilador.type =
        "sawtooth";


    /* Começa com uma frequência mais alta */

    oscilador.frequency.setValueAtTime(
        220,
        agora
    );


    /* Faz o som ficar mais grave */

    oscilador.frequency.exponentialRampToValueAtTime(
        110,
        agora + 0.3
    );


    /* Define o volume */

    volume.gain.setValueAtTime(
        0.12,
        agora
    );


    /* Diminui o volume até o final */

    volume.gain.exponentialRampToValueAtTime(
        0.01,
        agora + 0.35
    );


    /* Liga o som ao sistema de áudio */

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


/* Inicia o som ambiente */

function iniciarMusica() {

    /* Impede que a música seja iniciada várias vezes */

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


    /* Define um som suave */

    oscilador.type =
        "sine";


    /* Escolhe uma frequência aleatória */

    oscilador.frequency.setValueAtTime(
        210 + Math.random() * 150,
        agora
    );


    /* Altera a frequência durante o som */

    oscilador.frequency.exponentialRampToValueAtTime(
        470 + Math.random() * 190,
        agora + 0.45
    );


    /* Mantém o volume baixo */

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


/* Carrega o desafio atual */

function carregarDesafio() {

    /* Verifica se todos os desafios foram concluídos */

    if (
        rodadaAtual >=
        desafios.length
    ) {

        mostrarVitoria();

        return;
    }


    /* Libera uma nova resposta */

    podeResponder = true;


    /* Pega os dados do desafio atual */

    const desafio =
        desafios[rodadaAtual];


    /* Mostra a sequência na tela */

    sequencia.innerHTML =
        desafio.sequencia;


    /* Remove as opções anteriores */

    opcoesContainer.innerHTML = "";


    /* Cria os botões das opções */

    desafio.opcoes.forEach(
        numero => {

            /* Cria um botão */

            const botao =
                document.createElement(
                    "button"
                );


            /* Adiciona a classe de estilo */

            botao.classList.add(
                "opcao"
            );


            /* Mostra o número dentro do botão */

            botao.textContent =
                numero;


            /* Verifica a resposta quando o botão é clicado */

            botao.addEventListener(
                "click",
                () => {

                    verificarResposta(
                        numero,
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


/* Verifica se a resposta escolhida está correta */

function verificarResposta(
    resposta,
    botao
) {

    /* Impede vários cliques ao mesmo tempo */

    if (!podeResponder) {
        return;
    }


    podeResponder = false;


    /* Pega o desafio atual */

    const desafio =
        desafios[rodadaAtual];


    /* Compara a resposta escolhida com a correta */

    if (
        resposta ===
        desafio.resposta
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


    /* Marca o botão como correto */

    botao.classList.add(
        "correta"
    );


    /* Adiciona pontos */

    pontos += 100;


    /* Atualiza a pontuação na tela */

    pontosElemento.textContent =
        pontos + " pts";


    /* Faz a Lumi avançar */

    avancarLumi();


    /* Passa para o próximo desafio */

    setTimeout(
        () => {

            rodadaAtual++;

            carregarDesafio();

        },
        1100
    );
}


/* Faz a Lumi avançar pela pista */

function avancarLumi() {

    /* Aumenta a posição da Lumi */

    posicaoLumi++;


    /* Marca o passo alcançado */

    if (
        passos[posicaoLumi - 1]
    ) {

        passos[
            posicaoLumi - 1
        ].classList.add(
            "ativo"
        );

    }


    /* Posições da Lumi em cada passo */

    const posicoes = [
        65,
        265,
        465,
        665,
        865
    ];


    /* Move a Lumi para a próxima posição */

    if (
        posicoes[
            posicaoLumi
        ] !== undefined
    ) {

        lumi.style.left =
            posicoes[
                posicaoLumi
            ] + "px";

    }


    /* Mostra a animação de felicidade */

    lumi.classList.add(
        "feliz"
    );


    /* Remove a animação depois de um tempo */

    setTimeout(
        () => {

            lumi.classList.remove(
                "feliz"
            );

        },
        600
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
        "tremer"
    );


    /* Atualiza as vidas na tela */

    atualizarVidas();


    /* Remove o efeito depois de um tempo */

    setTimeout(
        () => {

            botao.classList.remove(
                "errada",
                "tremer"
            );


            /* Verifica se todas as vidas acabaram */

            if (vidas <= 0) {

                mostrarDerrota();

            }

            else {

                /* Libera uma nova tentativa */

                podeResponder = true;

            }

        },
        650
    );
}


/* Atualiza a aparência das vidas */

function atualizarVidas() {

    vidasElementos.forEach(
        (vida, indice) => {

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

    /* Para qualquer fala anterior */

    window.speechSynthesis?.cancel();


    /* Define o título */

    tituloMensagem.textContent =
        "Parabéns!";


    /* Define a mensagem */

    textoMensagem.textContent =
        "A Lumi chegou ao final da pista! Você completou todas as sequências!";


    /* Define o texto do botão */

    proximoBtn.textContent =
        "Jogar novamente";


    /* Mostra a janela final */

    mensagem.classList.add(
        "ativa"
    );


    /* Fala a mensagem de vitória */

    falarTexto(
        "Parabéns! A Lumi chegou ao final da pista!"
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


    /* Define a mensagem */

    textoMensagem.textContent =
        "Suas vidas acabaram. Observe as sequências e tente novamente!";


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

function falarTexto(texto) {

    /* Verifica se existe suporte para voz */

    if (!("speechSynthesis" in window)) {
        return;
    }


    /* Cria a fala */

    const fala =
        new SpeechSynthesisUtterance(
            texto
        );


    /* Define o idioma */

    fala.lang =
        "pt-BR";


    /* Define a velocidade */

    fala.rate =
        0.95;


    /* Define o tom */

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

        /* Carrega o primeiro desafio */

        carregarDesafio();


        /* Fala a orientação inicial */

        setTimeout(
            falarOrientacao,
            700
        );

    }
);