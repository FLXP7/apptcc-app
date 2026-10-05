let ultimoToqueResposta = -Infinity;
/* GUARDIÃO DO CLIMA E BIOMAS */


/* Elementos da página */

const itens =
    document.querySelectorAll(".item");

const biomas =
    document.querySelectorAll(".bioma");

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

let acertos = 0;

let itemArrastado = null;

let jogoFinalizado = false;

let soltouEmBioma = false;


/* Quantidade total de itens */

const totalItens =
    itens.length;


/* Fala a orientação inicial do jogo */

function falarOrientacao() {


    /* Verifica se o navegador possui sistema de voz */

    if (!("speechSynthesis" in window)) {

        return;

    }


    /* Para qualquer fala anterior */

    window.speechSynthesis?.cancel();


    /* Texto da orientação */

    const texto =
        "Olá, Guardião! " +
        "Toque em cada animal ou planta " +
        "e depois no bioma brasileiro correto. " +
        "Observe os cenários com atenção. " +
        "Você possui três vidas. " +
        "Boa sorte!";


    /* Cria a fala */

    const fala =
        new SpeechSynthesisUtterance(texto);


    /* Define idioma, velocidade e tom */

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

let musicaAtiva = true;


/* Cria ou ativa o sistema de áudio */

function criarAudio() {


    if (!audioContext) {


        audioContext =
            new (
                window.AudioContext ||
                window.webkitAudioContext
            )();

    }


    /* Continua o áudio caso esteja pausado */

    if (
        audioContext.state ===
        "suspended"
    ) {

        audioContext.resume();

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


            /* Configura o som */

            oscilador.type =
                "sine";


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

            oscilador.connect(
                volume
            );


            volume.connect(
                audioContext.destination
            );


            /* Inicia e termina a nota */

            oscilador.start(
                inicio
            );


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

    oscilador.type =
        "sawtooth";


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


/* Cria pequenos sons para o ambiente */

function tocarSomAmbiente() {


    /* Para caso o áudio não esteja disponível */

    if (
        !audioContext ||
        !musicaAtiva
    ) {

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

        220 +
        Math.random() * 180,

        agora

    );


    /* Modifica a frequência durante o som */

    oscilador.frequency.exponentialRampToValueAtTime(

        500 +
        Math.random() * 250,

        agora + 0.45

    );


    /* Mantém o som ambiente baixo */

    volume.gain.setValueAtTime(
        0.012,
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

        3000 +
        Math.random() * 2500

    );

}


/* Inicia a música após o primeiro clique */

document.addEventListener(

    "click",

    iniciarMusica,

    {
        once: true
    }

);


/* Configura os itens que podem ser arrastados */

itens.forEach(item => {


    /* Quando começa a arrastar o item */

    item.addEventListener(

        "dragstart",

        evento => {


            /* Impede arrastar depois do fim do jogo
               ou depois que o item já foi usado */

            if (
                jogoFinalizado ||
                item.classList.contains("usado")
            ) {


                evento.preventDefault();

                return;

            }


            /* Guarda o item que está sendo arrastado */

            itemArrastado =
                item;


            /* Indica que ainda não foi solto em um bioma */

            soltouEmBioma =
                false;


            /* Adiciona efeito visual */

            item.classList.add(
                "arrastando"
            );


            evento.dataTransfer.effectAllowed =
                "move";

        }

    );


    /* Quando termina de arrastar */

    item.addEventListener(

        "dragend",

        () => {


            /* Remove o efeito do item */

            item.classList.remove(
                "arrastando"
            );


            /* Remove o destaque de todos os biomas */

            biomas.forEach(

                bioma => {


                    bioma.classList.remove(
                        "sobre"
                    );

                }

            );


            /* Se não soltou em nenhum bioma,
               apenas cancela o arrasto */

            if (!soltouEmBioma) {

                itemArrastado =
                    null;

            }


            /* Prepara para o próximo arrasto */

            soltouEmBioma =
                false;

        }

    );


});


/* Configura as áreas dos biomas */

biomas.forEach(bioma => {


    /* Permite que o bioma receba um item */

    bioma.addEventListener(

        "dragover",

        evento => {


            if (jogoFinalizado) {

                return;

            }


            evento.preventDefault();


            evento.dataTransfer.dropEffect =
                "move";


            /* Destaca o bioma */

            bioma.classList.add(
                "sobre"
            );

        }

    );


    /* Quando o item sai da área do bioma */

    bioma.addEventListener(

        "dragleave",

        () => {


            /* Remove o destaque */

            bioma.classList.remove(
                "sobre"
            );

        }

    );


    /* Quando o item é solto no bioma */

    bioma.addEventListener(

        "drop",

        evento => {


            evento.preventDefault();


            /* Remove o destaque */

            bioma.classList.remove(
                "sobre"
            );


            /* Impede continuar se o jogo terminou
               ou se nenhum item está sendo arrastado */

            if (
                jogoFinalizado ||
                !itemArrastado
            ) {

                return;

            }


            /* Marca que o item foi solto em um bioma */

            soltouEmBioma =
                true;


            /* Verifica se o bioma está correto */

            verificarResposta(
                bioma
            );

        }

    );


});


/* Verifica se o item pertence ao bioma escolhido */

function verificarResposta(bioma) {
    if (jogoFinalizado || Date.now() - ultimoToqueResposta < 500) return;
    ultimoToqueResposta = Date.now();



    if (!itemArrastado) {

        return;

    }


    /* Pega o bioma correto do item */

    const respostaCorreta =
        itemArrastado.dataset.bioma;


    /* Pega o bioma onde o item foi colocado */

    const biomaEscolhido =
        bioma.dataset.bioma;


    /* Compara as respostas */

    if (
        respostaCorreta ===
        biomaEscolhido
    ) {


        acertar(
            bioma
        );


    } else {


        errar(
            itemArrastado
        );

    }

}


/* Executa as ações de uma resposta correta */

function acertar(bioma) {
    itens.forEach(item => { item.classList.remove('selecionado'); item.setAttribute('aria-pressed', 'false'); });



    if (!itemArrastado) {

        return;

    }


    /* Reproduz som */

    somAcerto();


    /* Aumenta o número de acertos */

    acertos++;


    /* Mostra efeito de acerto */

    bioma.classList.add(
        "acertou"
    );


    /* Localiza a área interna do bioma */

    const areaSoltar =
        bioma.querySelector(
            ".area-soltar"
        );


    /* Localiza o texto da área */

    const texto =
        areaSoltar.querySelector(
            ":scope > span"
        );


    /* Remove o texto Arraste aqui */

    if (texto) {

        texto.remove();

    }


    /* Procura a área que guarda os itens corretos */

    let itensColocados =
        areaSoltar.querySelector(
            ".itens-colocados"
        );


    /* Cria a área caso ainda não exista */

    if (!itensColocados) {


        itensColocados =
            document.createElement(
                "div"
            );


        itensColocados.classList.add(
            "itens-colocados"
        );


        areaSoltar.appendChild(
            itensColocados
        );

    }


    /* Cria o elemento que aparecerá dentro do bioma */

    const novoItem =
        document.createElement(
            "div"
        );


    novoItem.classList.add(
        "item-colocado"
    );


    /* Pega a imagem do item original */

    const imagemOriginal =
        itemArrastado.querySelector(
            "img"
        );


    /* Faz uma cópia da imagem */

    const imagem =
        imagemOriginal.cloneNode(
            true
        );


    /* Coloca a imagem no novo item */

    novoItem.appendChild(
        imagem
    );


    /* Cria o texto com o nome do item */

    const nome =
        document.createElement(
            "span"
        );


    nome.textContent =
        itemArrastado.dataset.nome;


    novoItem.appendChild(
        nome
    );


    /* Coloca o novo item dentro do bioma */

    itensColocados.appendChild(
        novoItem
    );


    /* Marca o item original como usado */

    itemArrastado.classList.add(
        "usado"
    );


    /* Impede que ele seja arrastado novamente */

    itemArrastado.setAttribute(
        "draggable",
        "false"
    );


    /* Remove o efeito de acerto depois de um tempo */

    setTimeout(

        () => {


            bioma.classList.remove(
                "acertou"
            );


        },

        500

    );


    /* Limpa o item que estava sendo arrastado */

    itemArrastado =
        null;


    /* Verifica se todos os itens foram acertados */

    verificarFinal();

}


/* Executa as ações de uma resposta errada */

function errar(item) {
    itens.forEach(item => { item.classList.remove('selecionado'); item.setAttribute('aria-pressed', 'false'); });



    if (
        jogoFinalizado ||
        !item
    ) {

        return;

    }


    /* Reproduz som de erro */

    somErro();


    /* Remove uma vida */

    vidas--;


    /* Mostra efeito de erro */

    item.classList.add(
        "erro"
    );


    /* Atualiza as vidas na tela */

    atualizarVidas();


    /* Remove o efeito de erro */

    setTimeout(

        () => {


            item.classList.remove(
                "erro"
            );


        },

        400

    );


    /* Limpa o item arrastado */

    itemArrastado =
        null;


    /* Verifica se acabaram as vidas */

    if (vidas <= 0) {


        jogoFinalizado =
            true;


        setTimeout(

            mostrarDerrota,

            500

        );

    }

}


/* Atualiza a aparência das vidas */

function atualizarVidas() {


    vidasElementos.forEach(

        (vida, indice) => {


            /* Marca como perdida quando necessário */

            if (indice >= vidas) {


                vida.classList.add(
                    "perdida"
                );


            } else {


                vida.classList.remove(
                    "perdida"
                );

            }

        }

    );

}


/* Verifica se todos os itens foram acertados */

function verificarFinal() {


    if (
        acertos ===
        totalItens
    ) {


        jogoFinalizado =
            true;


        setTimeout(

            mostrarVitoria,

            600

        );

    }

}


/* Mostra a mensagem de vitória */

function mostrarVitoria() {
  window.LudikoGame?.finish(true, vidas);


    /* Para qualquer fala anterior */

    window.speechSynthesis?.cancel();


    /* Altera o conteúdo da mensagem */

    tituloMensagem.textContent =
        "Parabéns!";


    textoMensagem.textContent =
        "Você encontrou o bioma correto para todos os animais e plantas!";


    proximoBtn.textContent =
        "Jogar novamente";


    /* Mostra a mensagem na tela */

    mensagem.classList.add(
        "ativa"
    );


    /* Fala a mensagem de vitória */

    falarTexto(

        "Parabéns! Você protegeu todos os biomas!"

    );

}


/* Mostra a mensagem de derrota */

function mostrarDerrota() {
  window.LudikoGame?.finish(false, vidas);


    /* Para qualquer fala anterior */

    window.speechSynthesis?.cancel();


    /* Altera o conteúdo da mensagem */

    tituloMensagem.textContent =
        "Fim de jogo";


    textoMensagem.textContent =
        "Suas vidas acabaram. Observe os biomas e tente novamente!";


    proximoBtn.textContent =
        "Tentar novamente";


    /* Mostra a mensagem */

    mensagem.classList.add(
        "ativa"
    );


    /* Fala a mensagem de derrota */

    falarTexto(

        "Suas vidas acabaram. Tente novamente!"

    );

}


/* Fala um texto recebido pela função */

function falarTexto(texto) {


    /* Verifica se existe suporte para voz */

    if (
        !("speechSynthesis" in window)
    ) {

        return;

    }


    /* Para a fala anterior */

    window.speechSynthesis?.cancel();


    /* Cria a nova fala */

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


        /* Para a voz */

        window.speechSynthesis?.cancel();


        /* Recarrega a página */

        window.location.reload();

    }

);


/* Volta para a página inicial */

homeBtn.addEventListener(

    "click",

    () => {


        /* Para a voz */

        window.speechSynthesis?.cancel();


        /* Abre a página do primeiro ano */

        window.LudikoGame.home();

    }

);


/* Ações realizadas quando o jogo abre */

window.addEventListener(

    "load",

    () => {


        /* Mostra as vidas iniciais */

        atualizarVidas();


        /* Fala a orientação depois de um pequeno tempo */

        setTimeout(

            falarOrientacao,

            700

        );

    }

);
// Touch and keyboard alternative to dragging: select an item, then its biome.
itens.forEach(item => {
    item.tabIndex = 0;
    item.setAttribute('role', 'button');
    item.setAttribute('aria-pressed', 'false');
    const select = () => {
        if (jogoFinalizado || item.classList.contains('usado')) return;
        itens.forEach(other => { other.classList.remove('selecionado'); other.setAttribute('aria-pressed', 'false'); });
        itemArrastado = item;
        item.classList.add('selecionado');
        item.setAttribute('aria-pressed', 'true');
    };
    item.addEventListener('click', select);
    item.addEventListener('keydown', e => { if(e.key === 'Enter' || e.key === ' ') { e.preventDefault(); select(); } });
});
biomas.forEach(bioma => {
    bioma.tabIndex = 0;
    bioma.setAttribute('role', 'button');
    bioma.addEventListener('click', () => verificarResposta(bioma));
    bioma.addEventListener('keydown', e => { if(e.key === 'Enter' || e.key === ' ') { e.preventDefault(); verificarResposta(bioma); } });
});
