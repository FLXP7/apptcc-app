/* CAÇA AO TESOURO COM COORDENADAS */


/* Elementos da página */

const grade =
    document.getElementById("grade");

const textoInstrucao =
    document.getElementById(
        "textoInstrucao"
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

    document.getElementById("vida1"),

    document.getElementById("vida2"),

    document.getElementById("vida3")

];


/* Variáveis de controle do jogo */

let vidas = 3;

let pontos = 0;

let rodadaAtual = 0;

let podeResponder = true;


/* Lista de coordenadas dos desafios */

const desafios = [

    {
        letra: "B",
        numero: 3
    },

    {
        letra: "D",
        numero: 2
    },

    {
        letra: "A",
        numero: 4
    },

    {
        letra: "C",
        numero: 1
    }

];


/* Letras usadas na grade */

const letras = [
    "A",
    "B",
    "C",
    "D"
];


/* Cria todas as células da grade */

function criarGrade() {

    /* Limpa a grade antes de criar as células */

    grade.innerHTML = "";


    /* Passa por todas as letras */

    letras.forEach(letra => {

        /* Cria quatro números para cada letra */

        for (
            let numero = 1;
            numero <= 4;
            numero++
        ) {

            /* Cria uma célula clicável */

            const celula =
                document.createElement(
                    "button"
                );


            /* Adiciona a classe de estilo */

            celula.classList.add(
                "celula"
            );


            /* Guarda a letra da célula */

            celula.dataset.letra =
                letra;


            /* Guarda o número da célula */

            celula.dataset.numero =
                numero;


            /* Adiciona uma descrição para acessibilidade */

            celula.setAttribute(
                "aria-label",
                "Linha " +
                letra +
                ", coluna " +
                numero
            );


            /* Verifica a célula quando ela for clicada */

            celula.addEventListener(
                "click",
                () => {

                    verificarCelula(
                        celula
                    );

                }
            );


            /* Coloca a célula dentro da grade */

            grade.appendChild(
                celula
            );

        }

    });
}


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


    /* Mostra a coordenada na tela */

    textoInstrucao.textContent =
        "Vá para a linha " +
        desafio.letra +
        ", coluna " +
        desafio.numero +
        "!";


    /* Fala a orientação da rodada */

    falarOrientacao();
}


/* Verifica se a célula escolhida está correta */

function verificarCelula(
    celula
) {

    /* Impede vários cliques durante a troca de rodada */

    if (!podeResponder) {
        return;
    }


    /* Pega os dados do desafio atual */

    const desafio =
        desafios[rodadaAtual];


    /* Pega a letra da célula escolhida */

    const letra =
        celula.dataset.letra;


    /* Pega o número da célula escolhida */

    const numero =
        Number(
            celula.dataset.numero
        );


    /* Compara a célula com a coordenada correta */

    if (
        letra === desafio.letra &&
        numero === desafio.numero
    ) {

        acertarCelula(
            celula
        );

    }

    else {

        errarCelula(
            celula
        );

    }
}


/* Executa as ações de uma resposta correta */

function acertarCelula(
    celula
) {

    /* Bloqueia novas respostas enquanto troca de rodada */

    podeResponder = false;


    /* Reproduz o som de acerto */

    somAcerto();


    /* Marca a célula como correta */

    celula.classList.add(
        "correta"
    );


    /* Adiciona pontos */

    pontos += 100;


    /* Atualiza a pontuação na tela */

    pontosElemento.textContent =
        pontos + " pts";


    /* Cria uma imagem para mostrar dentro da célula */

    const imagem =
        document.createElement(
            "img"
        );


    /* Nas primeiras rodadas mostra um buraco */

    if (
        rodadaAtual <
        desafios.length - 1
    ) {

        imagem.src =
            "img/buraco.png";


        imagem.alt =
            "Buraco";

    }

    /* Na última rodada mostra o tesouro */

    else {

        imagem.src =
            "img/bau.png";


        imagem.alt =
            "Tesouro";


        /* Adiciona uma classe especial ao baú */

        imagem.classList.add(
            "tesouro"
        );

    }


    /* Coloca a imagem dentro da célula */

    celula.appendChild(
        imagem
    );


    /* Passa para a próxima rodada */

    setTimeout(
        () => {

            rodadaAtual++;


            /* Verifica se ainda existem desafios */

            if (
                rodadaAtual <
                desafios.length
            ) {

                carregarDesafio();

            }

            else {

                mostrarVitoria();

            }

        },
        1000
    );
}


/* Executa as ações de uma resposta errada */

function errarCelula(
    celula
) {
    podeResponder = false;
    setTimeout(() => { if (vidas > 0) podeResponder = true; }, 500);


    /* Reproduz o som de erro */

    somErro();


    /* Remove uma vida */

    vidas--;


    /* Mostra o efeito visual de erro */

    celula.classList.add(
        "errada",
        "tremer"
    );


    /* Atualiza as vidas na tela */

    atualizarVidas();


    /* Remove o efeito depois de um tempo */

    setTimeout(
        () => {

            celula.classList.remove(
                "errada",
                "tremer"
            );

        },
        500
    );


    /* Verifica se todas as vidas acabaram */

    if (vidas <= 0) {

        podeResponder = false;


        setTimeout(
            mostrarDerrota,
            600
        );

    }
}


/* Fala a orientação da rodada */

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

    const desafio =
        desafios[rodadaAtual];


    /* Monta o texto da orientação */

    const texto =
        "Encontre a coordenada correta. " +
        "Vá para a linha " +
        desafio.letra +
        ", coluna " +
        desafio.numero +
        ". Clique no quadrado correspondente para cavar.";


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
                audioContext.createOscillator();


            const volume =
                audioContext.createGain();


            const inicio =
                agora + indice * 0.08;


            /* Define um som suave */

            oscilador.type =
                "sine";


            /* Define a frequência */

            oscilador.frequency.value =
                frequencia;


            /* Define o volume inicial */

            volume.gain.setValueAtTime(
                0.14,
                inicio
            );


            /* Diminui o volume até o fim */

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


    /* Define o tipo de som */

    oscilador.type =
        "sawtooth";


    /* Define a frequência inicial */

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

    /* Impede que o áudio seja iniciado várias vezes */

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


    /* Escolhe uma frequência inicial aleatória */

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
        3000 + Math.random() * 2500
    );
}


/* Inicia o áudio depois do primeiro clique */

document.addEventListener(
    "click",
    iniciarMusica,
    {
        once: true
    }
);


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

    podeResponder = false;


    /* Para qualquer fala anterior */

    window.speechSynthesis?.cancel();


    /* Define o título */

    tituloMensagem.textContent =
        "Tesouro encontrado!";


    /* Define a mensagem */

    textoMensagem.textContent =
        "Parabéns! Você seguiu todas as coordenadas e encontrou o tesouro!";


    /* Define o texto do botão */

    proximoBtn.textContent =
        "Jogar novamente";


    /* Mostra a janela final */

    mensagem.classList.add(
        "ativa"
    );


    /* Fala a mensagem de vitória */

    falarTexto(
        "Parabéns! Você encontrou o tesouro!"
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
        "Suas vidas acabaram. Observe as letras e os números e tente novamente!";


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

        /* Cria a grade do mapa */

        criarGrade();


        /* Carrega o primeiro desafio */

        setTimeout(
            carregarDesafio,
            700
        );

    }
);
