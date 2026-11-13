const originalFinish = LudikoGame.finish.bind(LudikoGame);
LudikoGame.finish = (completed) => originalFinish(completed, state.lives);
function leaveGame() { LudikoGame.finish(false); LudikoGame.home(); }
document.addEventListener('click', event => {
  if (event.target.closest('#btnHome,#homeBtn,#btn-home')) {
    event.stopImmediatePropagation(); leaveGame();
  }
}, true);

function shuffle(arr){ const a=arr.slice(); for(let i=a.length-1;i>0;i--){ const j=Math.floor(Math.random()*(i+1)); [a[i],a[j]]=[a[j],a[i]]; } return a; }
function rand(min,max){ return Math.random()*(max-min)+min; }
function pick(arr){ return arr[Math.floor(Math.random()*arr.length)]; }

const HERITAGE_PAIRS = [
  { people:{id:'tupinamba', icon:'🌿', label:'Povo Tupinambá', note:'povo originário, guardião das matas e rios muito antes da colonização'},
    legacy:{id:'palavras', icon:'📖', label:'Palavras como "abacaxi" e "jacaré"'} },
  { people:{id:'bantos', icon:'🥁', label:'Povos Bantos', note:'trazidos à força da África Central e escravizados; resistiram e preservaram sua cultura'},
    legacy:{id:'capoeira', icon:'🤸', label:'A capoeira e o samba de roda'} },
  { people:{id:'iorubas', icon:'🎨', label:'Povos Iorubás', note:'trazidos à força da África Ocidental e escravizados; resistiram e preservaram sua cultura'},
    legacy:{id:'acaraje', icon:'🍲', label:'O atabaque e o acarajé'} },
  { people:{id:'portugueses', icon:'⛵', label:'Portugueses', note:'colonizadores vindos da Europa'},
    legacy:{id:'lingua', icon:'🏛️', label:'A língua e a arquitetura das cidades'} },
];

const HERITAGE_SETS = {
  originarios: [
    {id:'ceramica', icon:'🏺', name:'Cerâmica marajoara'},
    {id:'rede', icon:'🛌', name:'Rede de dormir'},
    {id:'saber', icon:'🌿', name:'Plantas da mata'},
  ],
  africanas: [
    {id:'capoeira2', icon:'🤸', name:'Capoeira'},
    {id:'percussao', icon:'🥁', name:'Percussão'},
    {id:'culinaria', icon:'🍛', name:'Culinária afro'},
  ],
  cidades: [
    {id:'festa', icon:'🎉', name:'Festas populares'},
    {id:'museu', icon:'🏛️', name:'Museus e memória'},
    {id:'relato', icon:'📜', name:'Relatos orais'},
  ]
};

const ERA_ITEMS = [
  {id:'nomade', icon:'🏕️', name:'Nomadismo'},
  {id:'caca', icon:'🏹', name:'Caça e coleta'},
  {id:'agricultura', icon:'🌾', name:'Agricultura'},
  {id:'sedentario', icon:'🏘️', name:'Sedentarização'},
];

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

function newGameState(){ return buildPhaseState(1, [false,false,false], 0); }

function buildPhaseState(phase, seals, points){
  const base = { phase, seals, points, lives:3, feedback:'', feedbackType:'', phaseAdvance:false, gameComplete:false, shakeNow:false, confettiNow:false, soundNow:null };
  if(phase===1){
    const nodes = buildNavNodes();
    return {...base, navNodes: nodes, navSelected:null, navLinks:[], navNeeded: HERITAGE_PAIRS.length};
  }
  if(phase===2){
    const allItems = shuffle([...HERITAGE_SETS.originarios, ...HERITAGE_SETS.africanas, ...HERITAGE_SETS.cidades]);
    const slots = shuffle(allItems.map(it=>it.id)).map(id=>({id, filled:false}));
    return {...base, heritagePool: allItems, heritageSlots: slots, heritagePlaced:0, heritageNeeded: allItems.length, dragData:null};
  }
  const eraOrder = ERA_ITEMS.map(e=>e.id);
  const slots = eraOrder.map((id,i)=>({pos:i, id:null, correctId:id, filled:false}));
  const pool = shuffle(ERA_ITEMS);
  return {...base, eraSlots: slots, eraPool: pool, eraPlaced:0, eraNeeded: eraOrder.length, dragData:null};
}

function buildNavNodes(){
  const pairs = shuffle(HERITAGE_PAIRS);
  const peoples = pairs.map(p=>p.people);
  const legacies = pairs.map(p=>p.legacy);
  const peoplePositions = shuffle([{x:18,y:15},{x:18,y:38},{x:18,y:62},{x:18,y:85}]);
  const legacyPositions = shuffle([{x:82,y:15},{x:82,y:38},{x:82,y:62},{x:82,y:85}]);
  const nodes = [];
  peoples.forEach((p,i)=> nodes.push({...p, type:'people', x:peoplePositions[i].x, y:peoplePositions[i].y}));
  legacies.forEach((l,i)=> nodes.push({...l, type:'legacy', x:legacyPositions[i].x, y:legacyPositions[i].y}));
  return nodes;
}
function correctLegacyFor(peopleId){ const pair = HERITAGE_PAIRS.find(p=>p.people.id===peopleId); return pair ? pair.legacy.id : null; }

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

    case 'NAV_SELECT': {
      const node = s.navNodes.find(n=>n.id===action.id);
      if(!node) return s;
      if(s.navSelected===null) return {...s, navSelected: action.id};
      if(s.navSelected===action.id) return {...s, navSelected:null};
      const a = s.navNodes.find(n=>n.id===s.navSelected);
      const b = node;
      if(a.type===b.type){
        const lives = s.lives-1;
        return {...s, navSelected:null, lives, feedback:'Conecte um povo à sua herança cultural!', feedbackType:'bad', shakeNow:true, soundNow:'bad'};
      }
      const peopleId = a.type==='people'? a.id : b.id;
      const legacyId = a.type==='legacy'? a.id : b.id;
      const already = s.navLinks.some(l=>l.peopleId===peopleId && l.legacyId===legacyId);
      if(already) return {...s, navSelected:null};
      if(correctLegacyFor(peopleId) === legacyId){
        const navLinks = [...s.navLinks, {peopleId, legacyId}];
        const finished = navLinks.length >= s.navNeeded;
        return {...s, navLinks, navSelected:null, points: s.points+10, feedback:'Herança cultural reconhecida com respeito! 🌟', feedbackType:'good', confettiNow:true, soundNow:'good', phaseAdvance:finished};
      } else {
        const lives = s.lives-1;
        return {...s, navSelected:null, lives, feedback:'Essa herança pertence a outro povo. Pense com carinho na história de cada um.', feedbackType:'bad', shakeNow:true, soundNow:'bad'};
      }
    }

    case 'HERITAGE_DRAG_START': return {...s, dragData:action.item};
    case 'HERITAGE_DROP': {
      if(!s.dragData) return s;
      const slot = s.heritageSlots.find(sl=>sl.id===action.slotId);
      if(!slot || slot.filled) return s;
      if(slot.id !== s.dragData.id){
        const lives = s.lives-1;
        return {...s, dragData:null, lives, feedback:'Esse fragmento pertence a outra herança cultural.', feedbackType:'bad', shakeNow:true, soundNow:'bad'};
      }
      const heritageSlots = s.heritageSlots.map(sl=> sl.id===action.slotId ? {...sl, filled:true} : sl);
      const placed = s.heritagePlaced+1;
      const finished = placed >= s.heritageNeeded;
      return {...s, heritageSlots, heritagePlaced:placed, dragData:null, points: s.points+10, feedback:'Fragmento restaurado no acervo com respeito! 🏺', feedbackType:'good', confettiNow:true, soundNow:'good', phaseAdvance:finished};
    }

    case 'ERA_DRAG_START': return {...s, dragData:action.item};
    case 'ERA_DROP': {
      if(!s.dragData) return s;
      const slot = s.eraSlots.find(sl=>sl.pos===action.pos);
      if(!slot || slot.filled) return s;
      if(slot.correctId !== s.dragData.id){
        const lives = s.lives-1;
        return {...s, dragData:null, lives, feedback:'Essa fase da história não pertence a este momento da linha do tempo.', feedbackType:'bad', shakeNow:true, soundNow:'bad'};
      }
      const eraSlots = s.eraSlots.map(sl=> sl.pos===action.pos ? {...sl, filled:true, id:s.dragData.id} : sl);
      const placed = s.eraPlaced+1;
      const finished = placed >= s.eraNeeded;
      return {...s, eraSlots, eraPlaced:placed, dragData:null, points: s.points+10, feedback:'Era posicionada corretamente na linha do tempo! ⏳', feedbackType:'good', confettiNow:true, soundNow:'good', phaseAdvance:finished, gameComplete: finished};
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

/* LINHA 167: RENDERIZAÇÃO DO TOPO COM OS ELEMENTOS E POSIÇÕES DA REFERÊNCIA */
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
      <h1>🐫 A Caravana do Tempo</h1>
      <p>Rotas da Nossa Gente</p>
    </div>
    <div class="wagon-icon">🛖</div>
  </div>`;
}

function renderProgressMap(){
  return `<div class="progress-map">${state.seals.map((done,i)=>{
    const active=(state.phase-1)===i && !done;
    return `<div class="seal ${done?'done':''} ${active?'active':''}">${done?'⭐':(i+1)}</div>`;
  }).join('')}</div>`;
}

function renderPhaseSurface(){
  if(state.phase===1) return renderNavPhase();
  if(state.phase===2) return renderHeritagePhase();
  return renderEraPhase();
}

function renderNavPhase(){
  const lines = state.navLinks.map(l=>{
    const p = state.navNodes.find(n=>n.id===l.peopleId); const g = state.navNodes.find(n=>n.id===l.legacyId);
    return `<line x1="${p.x}%" y1="${p.y}%" x2="${g.x}%" y2="${g.y}%" stroke="#F5BD38" stroke-width="5" stroke-linecap="round"/>`;
  }).join('');
  const connectedIds = new Set(state.navLinks.flatMap(l=>[l.peopleId,l.legacyId]));
  return `
    <p class="instructions">🌟 Conecte cada <strong>povo</strong> à sua <strong>herança cultural</strong> deixada para o Brasil.</p>
    <div class="context-note">Os povos originários já viviam aqui; povos africanos foram trazidos à força e escravizados, preservando sua rica cultura; portugueses vieram como colonizadores.</div>
    <div class="nav-stage-free">
      <svg class="route-lines">${lines}</svg>
      ${state.navNodes.map(n=>`
        <div class="nav-node ${state.navSelected===n.id?'selected':''} ${connectedIds.has(n.id)?'connected':''}"
             data-node="${n.id}" title="${n.note||''}" style="left:${n.x}%; top:${n.y}%;">
          ${n.icon}<span class="txt">${n.label}</span>
        </div>
      `).join('')}
    </div>
  `;
}

function renderHeritagePhase(){
  return `
    <p class="instructions">🏺 Restaure o acervo do museu vivo: arraste cada fragmento para o espaço correspondente.</p>
    <div class="context-note">Reconheça a memória dos povos originários, africanos e a formação das cidades.</div>
    <div class="heritage-board-free">
      ${state.heritageSlots.map(sl=>`<div class="heritage-slot ${sl.filled?'filled':''}" data-slot="${sl.id}">${sl.filled ? heritageIconSpan(sl.id) : '❔'}</div>`).join('')}
    </div>
    <div class="frag-tray-free">
      ${state.heritagePool.map(item=>`<div class="frag-chip ${state.dragData?.id===item.id?'selected':''} ${state.heritageSlots.find(s=>s.id===item.id).filled?'used':''}" draggable="true" data-item="${item.id}">${item.icon}<span class="txt">${item.name}</span></div>`).join('')}
    </div>
  `;
}
function allHeritageItems(){ return [...HERITAGE_SETS.originarios, ...HERITAGE_SETS.africanas, ...HERITAGE_SETS.cidades]; }
function heritageIconSpan(id){ const it = allHeritageItems().find(x=>x.id===id); return it ? `${it.icon}<span class="txt">${it.name}</span>` : ''; }

function renderEraPhase(){
  const filledCount = state.eraSlots.filter(s=>s.filled).length;
  const pct = (filledCount / state.eraNeeded) * 100;
  return `
    <p class="instructions">⏳ Reconstrua a linha do tempo das formas de organização humana, do nomadismo à sedentarização.</p>
    <div class="context-note">Povos originários já habitavam o Brasil com modos de vida próprios muito antes da chegada europeia.</div>
    <div class="timeline-stage-free">
      <div class="timeline-track"><div class="timeline-fill" style="width:${pct}%;"></div></div>
      <div class="era-slots">
        ${state.eraSlots.map(sl=>`<div class="era-slot ${sl.filled?'filled':''}" data-pos="${sl.pos}">${sl.filled ? `<span class="icon">${eraIcon(sl.id)}</span><span class="era-name">${eraName(sl.id)}</span>` : '❔'}</div>`).join('')}
      </div>
      <div class="era-tray-free">
        ${state.eraPool.map(item=>`<div class="era-chip ${state.dragData?.id===item.id?'selected':''} ${state.eraSlots.some(s=>s.id===item.id)?'used':''}" draggable="true" data-item="${item.id}">${item.icon} ${item.name}</div>`).join('')}
      </div>
    </div>
  `;
}
function eraIcon(id){ const it = ERA_ITEMS.find(x=>x.id===id); return it?it.icon:''; }
function eraName(id){ const it = ERA_ITEMS.find(x=>x.id===id); return it?it.name:''; }

function renderFeedback(){ if(!state.feedback) return `<div class="feedback-banner"></div>`; return `<div class="feedback-banner ${state.feedbackType}">${state.feedback}</div>`; }

function attachHandlers(){
  document.querySelectorAll('.nav-node').forEach(node=>{ node.addEventListener('click', ()=> dispatch({type:'NAV_SELECT', id: node.getAttribute('data-node')})); });

  document.querySelectorAll('.frag-chip').forEach(chip=>{
    chip.addEventListener('click', () => chip.dispatchEvent(new Event('dragstart')));
    chip.addEventListener('dragstart', ()=>{ const id = chip.getAttribute('data-item'); const item = allHeritageItems().find(x=>x.id===id); dispatch({type:'HERITAGE_DRAG_START', item}); });
  });
  document.querySelectorAll('.heritage-slot').forEach(slot=>{
    slot.addEventListener('dragover', e=>e.preventDefault());
    slot.addEventListener('click', () => slot.dispatchEvent(new Event('drop')));
    slot.addEventListener('drop', e=>{ e.preventDefault(); dispatch({type:'HERITAGE_DROP', slotId: slot.getAttribute('data-slot')}); });
  });

  document.querySelectorAll('.era-chip').forEach(chip=>{
    chip.addEventListener('click', () => chip.dispatchEvent(new Event('dragstart')));
    chip.addEventListener('dragstart', ()=>{ const item = ERA_ITEMS.find(x => chip.getAttribute('data-item') === x.id); dispatch({type:'ERA_DRAG_START', item}); });
  });
  document.querySelectorAll('.era-slot').forEach(slot=>{
    slot.addEventListener('dragover', e=>e.preventDefault());
    slot.addEventListener('click', () => slot.dispatchEvent(new Event('drop')));
    slot.addEventListener('drop', e=>{ e.preventDefault(); dispatch({type:'ERA_DROP', pos: parseInt(slot.getAttribute('data-pos'))}); });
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
  const colors = ['#E8B94D','#3E9E6B','#4FA8D8','#C97B4A'];
  for(let i=0;i<26;i++){
    const p=document.createElement('div'); p.className='confetti-piece';
    const size = rand(6,12); p.style.width=size+'px'; p.style.height=size+'px';
    p.style.left=rand(0,100)+'vw'; p.style.background=pick(colors); p.style.animationDuration=rand(1.6,2.8)+'s';
    document.body.appendChild(p); setTimeout(()=>p.remove(),3000);
  }
}

function showCompleteOverlay(){
  LudikoGame.finish(true);
  const overlay=document.createElement('div'); overlay.className='overlay';
  overlay.innerHTML=`<div class="overlay-card"><h2>🏛️ Memória da Comunidade Restaurada!</h2><p>Você reconheceu as heranças culturais e reconstruiu a linha do tempo da nossa gente! Pontuação: ${state.points} pts.</p><button class="big-btn" id="playAgainBtn">Jogar Novamente</button></div>`;
  document.body.appendChild(overlay);
  document.getElementById('playAgainBtn').addEventListener('click', ()=>{ overlay.remove(); dispatch({type:'RESTART'}); });
  launchConfetti();
}
function showRetryOverlay(){
  if(document.querySelector('.overlay')) return;
  const overlay=document.createElement('div'); overlay.className='overlay';
  overlay.innerHTML=`<div class="overlay-card"><h2>🕰️ A Caravana Precisa de Ajuda</h2><p>Vamos tentar de novo com mais atenção às histórias de cada povo.</p><button class="big-btn" id="retryBtn">Tentar Novamente</button></div>`;
  document.body.appendChild(overlay);
  document.getElementById('retryBtn').addEventListener('click', ()=>{ overlay.remove(); dispatch({type:'RETRY_PHASE'}); });
}

/* INIT */
state = newGameState();
render();
