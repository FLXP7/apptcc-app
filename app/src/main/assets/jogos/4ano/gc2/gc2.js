const originalFinish = LudikoGame.finish.bind(LudikoGame);
LudikoGame.finish = (completed) => originalFinish(completed, state.lives);
function leaveGame() { LudikoGame.finish(false); LudikoGame.home(); }
document.addEventListener('click', event => {
  if (event.target.closest('#btnHome,#homeBtn,#btn-home')) {
    event.stopImmediatePropagation(); leaveGame();
  }
}, true);

const ORG_TYPES = { PRODUCER:'produtor', PRIMARY:'consumidor primário', SECONDARY:'consumidor secundário', DECOMPOSER:'decompositor' };

const ORGANISMS_PHASE = {
  1: [
    {id:'planta', icon:'🌿', label:'Capim', type:ORG_TYPES.PRODUCER},
    {id:'gafanhoto', icon:'🦗', label:'Gafanhoto', type:ORG_TYPES.PRIMARY},
    {id:'sapo', icon:'🐸', label:'Sapo', type:ORG_TYPES.SECONDARY},
    {id:'fungo', icon:'🍄', label:'Fungo', type:ORG_TYPES.DECOMPOSER},
  ],
  /* FASE 2 SIMPLIFICADA: 5 nós em sequência natural */
  2: [
    {id:'planta', icon:'🌿', label:'Capim', type:ORG_TYPES.PRODUCER},
    {id:'gafanhoto', icon:'🦗', label:'Gafanhoto', type:ORG_TYPES.PRIMARY},
    {id:'sapo', icon:'🐸', label:'Sapo', type:ORG_TYPES.SECONDARY},
    {id:'cobra', icon:'🐍', label:'Cobra', type:ORG_TYPES.SECONDARY},
    {id:'fungo', icon:'🍄', label:'Fungo', type:ORG_TYPES.DECOMPOSER},
  ],
  3: [
    {id:'planta', icon:'🌾', label:'Milho', type:ORG_TYPES.PRODUCER},
    {id:'gado', icon:'🐄', label:'Gado', type:ORG_TYPES.PRIMARY},
    {id:'ave', icon:'🦅', label:'Gavião', type:ORG_TYPES.SECONDARY},
    {id:'rato', icon:'🐀', label:'Rato', type:ORG_TYPES.PRIMARY},
    {id:'fungo', icon:'🍄', label:'Fungo', type:ORG_TYPES.DECOMPOSER},
    {id:'bacteria', icon:'🦠', label:'Bactéria', type:ORG_TYPES.DECOMPOSER},
  ]
};

/* CONEXÕES DA FASE 2 SIMPLIFICADAS */
const VALID_LINKS = {
  1: [['planta','gafanhoto'],['gafanhoto','sapo'],['sapo','fungo']],
  2: [['planta','gafanhoto'],['gafanhoto','sapo'],['sapo','cobra'],['cobra','fungo']],
  3: [['planta','gado'],['planta','rato'],['gado','fungo'],['rato','ave'],['ave','bacteria'],['gado','bacteria']],
};

/* AMEAÇA DA FASE 2 MAIS DIRETA */
const THREATS_PHASE = {
  2: { text: '🏭 A poluição ameaça a cadeia! Conecte "Cobra" e "Fungo" para decompor os resíduos antes que o sapo sofra.', requiredLink: ['cobra','fungo'], victimId: 'sapo' },
  3: { text: '🌆 Expansão urbana desordenada ameaça o milharal! Conecte "Milho" e "Gado" para reforçar a base da cadeia antes que o gavião perca sua fonte de alimento.', requiredLink: ['planta','gado'], victimId: 'ave' }
};

function shuffle(arr){ const a = arr.slice(); for(let i=a.length-1;i>0;i--){ const j=Math.floor(Math.random()*(i+1)); [a[i],a[j]]=[a[j],a[i]]; } return a; }
function rand(min,max){ return Math.random()*(max-min)+min; }
function pick(arr){ return arr[Math.floor(Math.random()*arr.length)]; }

let state = null;
let audioCtx = null;

function stopSpeech(){
  if('speechSynthesis' in window){
    window.speechSynthesis.cancel();
  }
}

function speakCurrentContent(){
  if(!('speechSynthesis' in window)) return;
  if(window.speechSynthesis.speaking){
    window.speechSynthesis.cancel();
    return;
  }
  const gameArea = document.querySelector('.game-surface');
  if(!gameArea) return;

  const textToRead = gameArea.innerText.replace(/\s+/g, ' ').trim();
  const utterance = new SpeechSynthesisUtterance(textToRead);
  utterance.lang = 'pt-BR';
  utterance.rate = 0.95;
  window.speechSynthesis.speak(utterance);
}

function positionsFor(count){
  const radius = 38; const cx=50, cy=50; const angleStep = 360/count; const startOffset = rand(0,360); const pts = [];
  for(let i=0;i<count;i++){ const ang = (startOffset + i*angleStep) * Math.PI/180; pts.push({ x: cx + radius*Math.cos(ang), y: cy + radius*Math.sin(ang) }); }
  return shuffle(pts);
}

function newGameState(){ return buildPhaseState(1, [false,false,false], 0); }

function buildPhaseState(phase, seals, points){
  const orgs = ORGANISMS_PHASE[phase];
  const positions = positionsFor(orgs.length);
  const nodes = orgs.map((o,i)=>({...o, x:positions[i].x, y:positions[i].y, extinct:false}));
  return {
    phase, seals, points, lives: 3,
    nodes, selected: null, links: [], neededLinks: VALID_LINKS[phase].length,
    threat: phase >= 2 ? { ...THREATS_PHASE[phase], resolved:false, active:false } : null,
    threatTriggeredAt: phase>=2 ? Math.max(1, Math.floor(VALID_LINKS[phase].length/2)) : null,
    feedback:'', feedbackType:'',
    phaseAdvance:false, gameComplete:false, shakeNow:false, confettiNow:false, soundNow:null,
  };
}

function isValidPair(phase, idA, idB){ return VALID_LINKS[phase].some(([a,b]) => (a===idA&&b===idB) || (a===idB&&b===idA)); }
function alreadyLinked(links, idA, idB){ return links.some(([a,b]) => (a===idA&&b===idB)||(a===idB&&b===idA)); }
function matchesLink(pair, a, b){ return (pair[0]===a && pair[1]===b) || (pair[0]===b && pair[1]===a); }

let phaseTransition = false;
function dispatch(action) {
  if (action.type === 'RESTART' || action.type === 'RETRY_PHASE') { location.reload(); return; }
  const transition = ['NEXT_PHASE_STATE', 'GO_PHASE'].includes(action.type);
  if (state.lives <= 0 || state.gameComplete || (phaseTransition && !transition)) return;
  if (transition) phaseTransition = false;
  if (action.type === 'LOCK_COMPASS' && state.compassLocked) return;
  const beforePoints = state.points, beforeLives = state.lives;
  state = reduce(state, action);
  if (transition) state.lives = beforeLives;
  if (state.points > beforePoints) LudikoGame.correct();
  if (state.lives < beforeLives) LudikoGame.wrong();
  if (state.phaseAdvance) phaseTransition = true;
  if (state.lives <= 0) LudikoGame.finish(false);
  render();
}

function reduce(s, action){
  switch(action.type){
    case 'RESTART': stopSpeech(); return newGameState();
    case 'NEXT_PHASE_STATE': stopSpeech(); return buildPhaseState(action.phase, s.seals, s.points);
    case 'RETRY_PHASE': stopSpeech(); return buildPhaseState(s.phase, s.seals, s.points);
    case 'READ_SCREEN':
      speakCurrentContent();
      return s;

    case 'SELECT_NODE': {
      const node = s.nodes.find(n=>n.id===action.id);
      if(!node || node.extinct) return s;
      if(s.selected === null) return {...s, selected: action.id};
      if(s.selected === action.id) return {...s, selected:null};
      const a = s.selected, b = action.id;
      if(alreadyLinked(s.links,a,b)) return {...s, selected:null};
      if(isValidPair(s.phase, a, b)){
        const links = [...s.links, [a,b]];
        let threat = s.threat;
        let feedback = 'Conexão energética estabelecida! 🔗';
        if(threat && !threat.resolved && matchesLink(threat.requiredLink, a, b)){
          threat = {...threat, resolved:true};
          feedback = 'Ameaça neutralizada! O bioma respira aliviado. 🌱';
        }
        if(threat && !threat.active && links.length >= s.threatTriggeredAt){ threat = {...threat, active:true}; }
        const finished = links.length >= s.neededLinks && (!threat || threat.resolved);
        return { ...s, links, selected:null, threat, points: s.points+10,
          feedback, feedbackType:'good', confettiNow:true, soundNow:'good', phaseAdvance: finished };
      } else {
        const lives = s.lives - 1;
        const feedback = 'Esses organismos não se conectam na cadeia! O equilíbrio treme...';
        return {...s, selected:null, lives, feedback, feedbackType:'bad', shakeNow:true, soundNow:'bad'};
      }
    }
    default: return s;
  }
}

function render(){
  const app = document.getElementById('app');
  app.innerHTML = `${renderHud()} ${renderTopbar()} ${renderProgressMap()} <div class="game-surface">${renderPhaseSurface()}</div> ${renderFeedback()}`;
  attachHandlers();
  if(state.confettiNow){ launchConfetti(); state.confettiNow=false; }
  if(state.soundNow){ if(state.soundNow==='good') playCorrect(); else playWrong(); state.soundNow=null; }
  if(state.shakeNow){
    const surface = document.querySelector('.game-surface');
    if(surface){ surface.classList.add('shake'); setTimeout(()=>surface.classList.remove('shake'),400); }
    state.shakeNow=false;
  }
  if(state.lives <= 0){ setTimeout(()=>showRetryOverlay(), 400); return; }
  if(state.phaseAdvance){
    state.phaseAdvance=false;
    state.seals = state.seals.map((v,i)=> i===state.phase-1 ? true : v);
    setTimeout(()=>{
      if(state.phase>=3){ playComplete(); showCompleteOverlay(); }
      else { dispatch({type:'NEXT_PHASE_STATE', phase: state.phase+1}); }
    }, 900);
  }
}

function renderHud(){
  const hearts = [0,1,2].map(i => `<span class="${i < state.lives ? '' : 'lost'}"><img src="images/vida.png" alt="Vida"></span>`).join('');
  return `<div class="hud-bar">
    <div class="hud-left">
      <button class="hud-icon-btn" id="homeBtn" title="Reiniciar aventura"><img src="images/home.png" alt="Início"></button>
      <button class="hud-icon-btn" id="speakBtn" title="Ouvir instruções da tela">${soundIconSvg()}</button>
      <div class="hud-score"><span class="star-icon">⭐</span> ${state.points} pts</div>
    </div>
    <div class="hud-lives">${hearts}</div>
  </div>`;
}

function soundIconSvg(){ return `<img src="images/somicone.png" alt="Ouvir Texto">`; }

function renderTopbar(){
  return `<div class="topbar">
    <div class="title-block">
      <h1>🕸️ A Teia do Equilíbrio Ecológico</h1>
      <p>Reator do Bioma Vivo</p>
    </div>
    <div class="biome-icon">🌳</div>
  </div>`;
}

function renderProgressMap(){
  return `<div class="progress-map">${state.seals.map((done,i)=>{
    const active=(state.phase-1)===i && !done;
    return `<div class="seal ${done?'done':''} ${active?'active':''}">${done?'⭐':(i+1)}</div>`;
  }).join('')}</div>`;
}

function renderPhaseSurface(){
  const lines = state.links.map(([a,b])=>{
    const na = state.nodes.find(n=>n.id===a), nb = state.nodes.find(n=>n.id===b);
    return `<line x1="${na.x}%" y1="${na.y}%" x2="${nb.x}%" y2="${nb.y}%" stroke="#2E8555" stroke-width="5" stroke-linecap="round"/>`;
  }).join('');
  const threatActive = state.threat && state.threat.active && !state.threat.resolved;
  return `
    <p class="instructions">Conecte os organismos na ordem da cadeia: <strong>produtor → consumidor primário → consumidor secundário → decompositor</strong>.</p>
    ${threatActive ? `<div class="threat-card">${state.threat.text}</div>` : ''}
    <div class="web-stage-free">
      <svg class="web-lines">${lines}</svg>
      ${state.nodes.map(n=>`<div class="org-node ${state.selected===n.id?'selected':''} ${n.extinct?'extinct':''} ${threatActive && n.id===state.threat.victimId ? 'threat':''}" data-node="${n.id}" title="${n.label} (${n.type})" style="left:${n.x}%; top:${n.y}%;">${n.icon}</div>`).join('')}
    </div>
  `;
}

function renderFeedback(){ if(!state.feedback) return `<div class="feedback-banner"></div>`; return `<div class="feedback-banner ${state.feedbackType}">${state.feedback}</div>`; }

function attachHandlers(){
  document.querySelectorAll('.org-node').forEach(node=>{
    node.addEventListener('click', ()=>{ dispatch({type:'SELECT_NODE', id: node.getAttribute('data-node')}); });
  });
  const homeBtn = document.getElementById('homeBtn'); if(homeBtn) homeBtn.addEventListener('click', ()=>dispatch({type:'RESTART'}));
  const speakBtn = document.getElementById('speakBtn'); if(speakBtn) speakBtn.addEventListener('click', ()=>dispatch({type:'READ_SCREEN'}));
}

function ensureAudio(){ if(!audioCtx){ try{ audioCtx = new (window.AudioContext||window.webkitAudioContext)(); }catch(e){} } }
function beep(freq, dur, type='sine', vol=0.15){
  ensureAudio(); if(!audioCtx) return;
  const o = audioCtx.createOscillator(); const g = audioCtx.createGain();
  o.type = type; o.frequency.value = freq; g.gain.value = vol;
  o.connect(g); g.connect(audioCtx.destination);
  o.start(); g.gain.exponentialRampToValueAtTime(0.001, audioCtx.currentTime + dur);
  o.stop(audioCtx.currentTime + dur);
}
function playCorrect(){ beep(660,0.12,'sine'); setTimeout(()=>beep(880,0.15,'sine'),90); }
function playWrong(){ beep(180,0.2,'sawtooth',0.1); }
function playComplete(){ [523,659,784,1046].forEach((f,i)=>setTimeout(()=>beep(f,0.2,'sine'),i*120)); }

function launchConfetti(){
  const colors = ['#3E9E6B','#E8B94D','#4FA8D8','#8FC46A'];
  for(let i=0;i<24;i++){
    const p=document.createElement('div'); p.className='confetti-piece';
    const size=rand(6,12); p.style.width=size+'px'; p.style.height=size+'px';
    p.style.left=rand(0,100)+'vw'; p.style.background=pick(colors); p.style.animationDuration=rand(1.6,2.8)+'s';
    document.body.appendChild(p); setTimeout(()=>p.remove(),3000);
  }
}

function showCompleteOverlay(){
  LudikoGame.finish(true);
  const overlay=document.createElement('div'); overlay.className='overlay';
  overlay.innerHTML=`<div class="overlay-card"><h2>🌟 Bioma em Equilíbrio!</h2><p>Você reconstruiu as três teias ecológicas e protegeu as espécies das pressões humanas! Pontuação final: ${state.points} pts.</p><button class="big-btn" id="playAgainBtn">Jogar Novamente</button></div>`;
  document.body.appendChild(overlay);
  document.getElementById('playAgainBtn').addEventListener('click', ()=>{ overlay.remove(); dispatch({type:'RESTART'}); });
  launchConfetti();
}
function showRetryOverlay(){
  if(document.querySelector('.overlay')) return;
  const overlay=document.createElement('div'); overlay.className='overlay';
  overlay.innerHTML=`<div class="overlay-card"><h2>💔 O Bioma Precisa de Ajuda</h2><p>O equilíbrio desta fase se perdeu. Vamos reconstruir a teia com mais cuidado!</p><button class="big-btn" id="retryBtn">Tentar Novamente</button></div>`;
  document.body.appendChild(overlay);
  document.getElementById('retryBtn').addEventListener('click', ()=>{ overlay.remove(); dispatch({type:'RETRY_PHASE'}); });
}

/* INIT */
state = newGameState();
render();
