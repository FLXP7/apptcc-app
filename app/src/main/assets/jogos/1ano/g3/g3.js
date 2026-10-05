document.addEventListener('DOMContentLoaded', () => {

  const listaAnimais = [
    { id: 'cachorro', nome: 'Cachorro', arquivo: 'cachorro.png' },
    { id: 'gato', nome: 'Gato', arquivo: 'gato.png' },
    { id: 'leao', nome: 'Leão', arquivo: 'leao.png' },
    { id: 'elefante', nome: 'Elefante', arquivo: 'elefante.png' },
    { id: 'macaco', nome: 'Macaco', arquivo: 'macaco.png' },
    { id: 'cobra', nome: 'Cobra (cascavel)', arquivo: 'cobra.png' }
  ];

  let respostaEmTransicao = false;
  let vidas = 3;
  let filaRodadas = [];
  let animalCorreto = null;

  let audioContext = null;
  const containerAnimais = document.getElementById('animais-container');
  const elementosVidas = document.querySelectorAll('.coracao');
  const btnSom = document.getElementById('btn-som');
  const btnHome = document.getElementById('btn-home');
  const modal = document.getElementById('modal-feedback');
  const modalTitulo = document.getElementById('modal-titulo');
  const modalMensagem = document.getElementById('modal-mensagem');
  const btnReiniciar = document.getElementById('btn-reiniciar');

  /* Inicializa ou ativa o contexto de audio */
  function iniciarAudio() {
    if (!audioContext) {
      audioContext = new (window.AudioContext || window.webkitAudioContext)();
    }
    if (audioContext.state === 'suspended') {
      audioContext.resume();
    }
  }

  /* Efeitos sonoros acerto e erro */
  function tocarSomSucesso() {
    window.LudikoGame.correct();
    iniciarAudio();
    const osc = audioContext.createOscillator();
    const gain = audioContext.createGain();
    osc.connect(gain);
    gain.connect(audioContext.destination);

    osc.frequency.setValueAtTime(523.25, audioContext.currentTime);
    osc.frequency.setValueAtTime(659.25, audioContext.currentTime + 0.1);
    osc.frequency.setValueAtTime(783.99, audioContext.currentTime + 0.2);

    gain.gain.setValueAtTime(0.3, audioContext.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.01, audioContext.currentTime + 0.4);

    osc.start();
    osc.stop(audioContext.currentTime + 0.4);
  }

  function tocarSomErro() {
    window.LudikoGame.wrong();
    iniciarAudio();
    const osc = audioContext.createOscillator();
    const gain = audioContext.createGain();
    osc.type = 'sawtooth';
    osc.connect(gain);
    gain.connect(audioContext.destination);

    osc.frequency.setValueAtTime(180, audioContext.currentTime);
    osc.frequency.setValueAtTime(110, audioContext.currentTime + 0.15);

    gain.gain.setValueAtTime(0.3, audioContext.currentTime);
    gain.gain.exponentialRampToValueAtTime(0.01, audioContext.currentTime + 0.3);

    osc.start();
    osc.stop(audioContext.currentTime + 0.3);
  }

  // Gravações reais locais: sem música ou narração sobre o som do animal.
  const animalAudio = new Audio();
  animalAudio.preload = 'auto';
  animalAudio.volume = 0.7;
  const ouvir = document.getElementById('ouvir-animal');
  const statusAudio = document.getElementById('status-audio');
  let audioLiberado = false;
  let limiteAudio = null;
  let reproducao = 0;
  function pararAnimal() {
    reproducao++;
    clearTimeout(limiteAudio);
    animalAudio.pause();
    animalAudio.currentTime = 0;
  }
  function reproduzirSomDoAnimal(id) {
    pararAnimal();
    window.speechSynthesis?.cancel();
    const atual = reproducao;
    animalAudio.src = `audio/${id}.ogg`;
    statusAudio.textContent = 'Carregando o som…';
    return animalAudio.play().then(() => {
      if (atual !== reproducao || window.LudikoRuntime?.paused) { animalAudio.pause(); return; }
      statusAudio.textContent = 'Escute com atenção e escolha o animal.';
      limiteAudio = setTimeout(() => { pararAnimal(); statusAudio.textContent = 'Toque para ouvir novamente.'; }, 6000);
    }).catch(() => {
      if (atual === reproducao) statusAudio.textContent = 'Não foi possível tocar. Toque em Ouvir o animal para tentar novamente.';
    });
  }
  function tocarSomERevelarOrientacao() {
    if (!animalCorreto || respostaEmTransicao || vidas <= 0) return;
    audioLiberado = true;
    reproduzirSomDoAnimal(animalCorreto.id);
  }
  window.addEventListener('ludiko:pause', () => { pararAnimal(); statusAudio.textContent = 'Toque em Ouvir o animal para escutar novamente.'; });
  ouvir.addEventListener('click', tocarSomERevelarOrientacao);

  function iniciarJogo() {
    pararAnimal();
    window.LudikoGame.start();
    respostaEmTransicao = false;
    vidas = 3;
    atualizarVidas();

    filaRodadas = [...listaAnimais].sort(() => Math.random() - 0.5);
    modal.classList.remove('ativa');

    proximaRodada();
  }

  function proximaRodada() {
    respostaEmTransicao = false;
    if (filaRodadas.length === 0) {
      exibirModal('Parabéns!', 'Você acertou todos os sons dos animais!');
      return;
    }

    animalCorreto = filaRodadas.pop();

    const incorretos = listaAnimais
      .filter(a => a.id !== animalCorreto.id)
      .sort(() => Math.random() - 0.5)
      .slice(0, 2);

    const opcoes = [animalCorreto, ...incorretos].sort(() => Math.random() - 0.5);

    containerAnimais.innerHTML = '';
    opcoes.forEach(animal => {
      const card = document.createElement('div');
      card.className = 'animal-card';
      card.setAttribute('role', 'button');
      card.setAttribute('aria-label', animal.nome);
      card.tabIndex = 0;
      card.addEventListener('keydown', e => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); card.click(); } });
      card.setAttribute('data-id', animal.id);

      const img = document.createElement('img');
      img.src = `img/${animal.arquivo}`;
      img.alt = animal.nome;

      card.appendChild(img);

      card.addEventListener('click', () => {
        verificarEscolha(animal.id);
      });

      containerAnimais.appendChild(card);
    });

    if (audioLiberado) tocarSomERevelarOrientacao();
    else statusAudio.textContent = 'Toque em Ouvir o animal para começar.';
  }

  function verificarEscolha(idEscolhido) {
    if (respostaEmTransicao || vidas <= 0) return;
    pararAnimal();
    if (idEscolhido === animalCorreto.id) {
      respostaEmTransicao = true;
      tocarSomSucesso();
      setTimeout(proximaRodada, 600);
    } else {
      respostaEmTransicao = true;
      setTimeout(() => { if (vidas > 0) respostaEmTransicao = false; }, 400);
      tocarSomErro();
      vidas--;
      atualizarVidas();

      if (vidas === 0) {
        exibirModal('Fim de jogo!', 'Suas vidas acabaram. Tente novamente!');
      }
    }
  }

  function atualizarVidas() {
    elementosVidas.forEach((coracao, index) => {
      if (index < vidas) {
        coracao.classList.remove('perdida');
      } else {
        coracao.classList.add('perdida');
      }
    });
  }

  function exibirModal(titulo, texto) {
    pararAnimal();
    respostaEmTransicao = true;
    window.LudikoGame.finish(titulo === 'Parabéns!', vidas);
    setTimeout(() => {
      modalTitulo.textContent = titulo;
      modalMensagem.textContent = texto;
      modal.classList.add('ativa');
    }, 300);
  }

  btnSom.addEventListener('click', () => {
    tocarSomERevelarOrientacao();
  });

  btnHome.addEventListener('click', () => { pararAnimal(); window.LudikoGame.home(); });
  btnReiniciar.addEventListener('click', iniciarJogo);

  iniciarJogo();
});