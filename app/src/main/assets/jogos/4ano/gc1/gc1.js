const originalFinish = LudikoGame.finish.bind(LudikoGame);
LudikoGame.finish = (completed) => originalFinish(completed, state.lives);
function leaveGame() { LudikoGame.finish(false); LudikoGame.home(); }
document.addEventListener('click', event => {
  if (event.target.closest('#btnHome,#homeBtn,#btn-home')) {
    event.stopImmediatePropagation(); leaveGame();
  }
}, true);

const CARDINALS = [
  {dir:'N', label:'Norte', angle:0},
  {dir:'S', label:'Sul', angle:180},
  {dir:'L', label:'Leste', angle:90},
  {dir:'O', label:'Oeste', angle:270},
];

const LEGEND_ITEMS = [
  {id:'plantacao', icon:'🌾', name:'Plantação', zone:'rural', desc:'Campo'},
  {id:'rio', icon:'💧', name:'Rio', zone:'rural', desc:'Campo'},
  {id:'fazenda', icon:'🐄', name:'Fazenda', zone:'rural', desc:'Campo'},
  {id:'industria', icon:'🏭', name:'Indústria', zone:'urban', desc:'Cidade'},
  {id:'comercio', icon:'🏬', name:'Comércio', zone:'urban', desc:'Cidade'},
  {id:'residencia', icon:'🏘️', name:'Casas', zone:'urban', desc:'Cidade'},
];

function shuffle(arr){ const a = arr.slice(); for(let i=a.length-1;i>0;i--){ const j = Math.floor(Math.random()*(i+1)); [a[i],a[j]]=[a[j],a[i]]; } return a; }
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

function newGameState(){
  return {
    phase: 1,
    seals: [false,false,false],
    points: 0,
    lives: 3,
    compassAngle: 0,
    compassTarget: null,
    compassRoundsDone: 0,
    compassRoundsNeeded: 4,
    compassLocked: false,
    compassOrder: shuffle(CARDINALS),
    mapView: 'vertical',
    slots: buildSlots(),
    legendPool: shuffle(LEGEND_ITEMS),
    legendSelected: null,
    legendUsed: {},
    legendPlacedCount: 0,
    legendNeeded: 6,
    routeNodes: buildRouteNodes(),
    routeSelected: null,
    routeConnections: [],
    routeConnectionsNeeded: 3,
    feedback: '', feedbackType: '',
    gameComplete: false,
  };
}

/* POSICIONAMENTO COERENTE: Campo à esquerda (15-38%) e Cidade à direita (62-85%) */
function buildSlots(){
  return [
    { id: 'plantacao', name:'Plantação', zone: 'rural', x: 20, y: 30, filled: false },
    { id: 'fazenda',   name:'Fazenda',   zone: 'rural', x: 22, y: 75, filled: false },
    { id: 'rio',       name:'Rio',       zone: 'rural', x: 38, y: 52, filled: false },
    { id: 'industria', name:'Indústria', zone: 'urban', x: 65, y: 28, filled: false },
    { id: 'comercio',  name:'Comércio',  zone: 'urban', x: 82, y: 48, filled: false },
    { id: 'residencia',name:'Casas',     zone: 'urban', x: 70, y: 76, filled: false },
  ];
}

function buildRouteNodes(){
  return [
    {id:'plantacao', icon:'🌱', label:'Plantação', type:'rural', x: 20, y: 24},
    {id:'pasto',     icon:'🐄', label:'Pasto',     type:'rural', x: 22, y: 76},
    {id:'silo',      icon:'🌽', label:'Silo Grãos',type:'rural', x: 40, y: 50},
    {id:'fabrica',   icon:'🏭', label:'Fábrica',   type:'urban', x: 62, y: 24},
    {id:'mercado',   icon:'🛒', label:'Mercado',   type:'urban', x: 80, y: 76},
    {id:'porto',     icon:'⚓', label:'Porto',     type:'urban', x: 64, y: 50},
  ];
}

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
    case 'ROTATE_COMPASS': { if(s.compassLocked) return s; return {...s, compassAngle: action.angle}; }
    case 'SET_COMPASS_TARGET': { const t = s.compassOrder[s.compassRoundsDone % s.compassOrder.length]; return {...s, compassTarget: t}; }
    case 'READ_SCREEN': speakCurrentContent(); return s;
    case 'LOCK_COMPASS': {
      if(!s.compassTarget) return s;
      const diff = angleDiff(s.compassAngle, s.compassTarget.angle);
      if(diff <= 14){
        const done = s.compassRoundsDone + 1;
        const finished = done >= s.compassRoundsNeeded;
        return { ...s, compassRoundsDone: done, compassLocked: true, points: s.points+10,
          feedback: `Direção ${s.compassTarget.label} calibrada com sucesso! ✨`, feedbackType: 'good',
          seals: finished ? setSeal(s.seals,0) : s.seals, phaseAdvance: finished, confettiNow:true, soundNow:'good' };
      } else {
        const lives = s.lives - 1;
        return {...s, lives, feedback: 'A agulha precisa apontar com precisão para o ponto indicado.', feedbackType:'bad', shakeNow:true, soundNow:'bad'};
      }
    }
    case 'NEXT_COMPASS_ROUND': return {...s, compassLocked:false, feedback:'', feedbackType:'', compassTarget: s.compassOrder[s.compassRoundsDone % s.compassOrder.length]};
    case 'GO_PHASE': stopSpeech(); return {...s, phase: action.phase, feedback:'', feedbackType:''};
    case 'TOGGLE_VIEW': return {...s, mapView: s.mapView === 'vertical' ? 'oblique' : 'vertical'};

    /* FASE 2: SELEÇÃO E ENCAIXE TOTALMENTE FUNCIONAIS */
    case 'SELECT_LEGEND_CHIP': {
      if(s.legendUsed[action.id]) return s;
      return {...s, legendSelected: s.legendSelected === action.id ? null : action.id};
    }
    case 'PLACE_LEGEND_ON_SLOT': {
      if(!s.legendSelected) {
        return {...s, feedback: 'Primeiro selecione um elemento da legenda abaixo, depois clique no espaço!', feedbackType:'bad'};
      }
      const slot = s.slots.find(sl => sl.id === action.slotId);
      if(!slot || slot.filled) return s;

      if(slot.id !== s.legendSelected){
        const lives = s.lives - 1;
        return {
          ...s, lives,
          feedback: `Local incorreto! Este espaço pertence a: ${slot.name} (${slot.zone === 'rural' ? 'Campo' : 'Cidade'}).`,
          feedbackType: 'bad',
          shakeNow: true,
          soundNow: 'bad'
        };
      }

      const slots = s.slots.map(sl => sl.id === action.slotId ? {...sl, filled:true} : sl);
      const legendUsed = {...s.legendUsed, [action.slotId]: true};
      const placedCount = s.legendPlacedCount + 1;
      const finished = placedCount >= s.legendNeeded;

      return {
        ...s, slots, legendUsed, legendSelected: null, legendPlacedCount: placedCount, points: s.points+10,
        feedback: `Correto! ${slot.name} posicionado no mapa! 🗺️`, feedbackType:'good',
        seals: finished ? setSeal(s.seals,1) : s.seals, phaseAdvance: finished, confettiNow: true, soundNow:'good'
      };
    }

    /* FASE 3: ROTAS */
    case 'ROUTE_SELECT': {
      if(s.routeSelected === null) return {...s, routeSelected: action.nodeId};
      if(s.routeSelected === action.nodeId) return {...s, routeSelected:null};
      const a = s.routeNodes.find(n=>n.id===s.routeSelected);
      const b = s.routeNodes.find(n=>n.id===action.nodeId);
      const alreadyConnected = s.routeConnections.some(c => (c[0]===a.id && c[1]===b.id) || (c[0]===b.id && c[1]===a.id));
      if(alreadyConnected) return {...s, routeSelected:null};
      if(a.type !== b.type){
        const conns = [...s.routeConnections, [a.id,b.id]];
        const finished = conns.length >= s.routeConnectionsNeeded;
        return { ...s, routeConnections: conns, routeSelected: null, points: s.points+10,
          feedback: 'Conexão campo-cidade estabelecida! 🚜➡️🏙️', feedbackType:'good',
          seals: finished ? setSeal(s.seals,2) : s.seals, gameComplete: finished, phaseAdvance: finished, confettiNow: true, soundNow:'good' };
      } else {
        const lives = s.lives - 1;
        return {...s, lives, routeSelected:null, feedback:'Conecte sempre um local do campo com um local da cidade!', feedbackType:'bad', shakeNow:true, soundNow:'bad'};
      }
    }
    default: return s;
  }
}

function setSeal(seals, idx){ const copy = seals.slice(); copy[idx] = true; return copy; }
function angleDiff(a,b){ let d = Math.abs(a-b) % 360; return d > 180 ? 360-d : d; }

function render(){
  const app = document.getElementById('app');
  app.innerHTML = `
    ${renderHud()}
    ${renderTopbar()}
    ${renderProgressMap()}
    <div class="game-surface">${renderPhaseContent()}</div>
    ${renderFeedback()}
  `;
  attachHandlers();
  if(state.confettiNow){ launchConfetti(); state.confettiNow=false; }
  if(state.soundNow){ if(state.soundNow==='good') playCorrect(); else playWrong(); state.soundNow=null; }
  if(state.shakeNow){
    const surface = document.querySelector('.game-surface');
    if(surface){ surface.classList.add('shake'); setTimeout(()=>surface.classList.remove('shake'), 400); }
    state.shakeNow = false;
  }
  if(state.lives <= 0){
    setTimeout(()=>showGameOverOverlay(), 400);
    return;
  }
  if(state.phaseAdvance){
    state.phaseAdvance = false;
    setTimeout(()=>{
      if(state.gameComplete){ playComplete(); showCompleteOverlay(); }
      else if(state.phase < 3){ dispatch({type:'GO_PHASE', phase: state.phase+1}); }
    }, 900);
  }
}

function renderHud(){
  const hearts = [0,1,2].map(i => `<span class="${i < state.lives ? '' : 'lost'}"><img src="images/vida.png" alt="Vida"></span>`).join('');
  return `
  <div class="hud-bar">
    <div class="hud-left">
      <button class="hud-icon-btn" id="homeBtn" title="Reiniciar aventura">
        <img src="images/home.png" alt="Início">
      </button>
      <button class="hud-icon-btn" id="speakBtn" title="Ouvir instruções da tela">
        ${soundIconSvg()}
      </button>
      <div class="hud-score"><span class="star-icon">⭐</span> ${state.points} pts</div>
    </div>
    <div class="hud-lives">${hearts}</div>
  </div>`;
}

function soundIconSvg(){ return `<img src="images/somicone.png" alt="Ouvir Texto">`; }

function renderTopbar(){
  return `
  <div class="topbar">
    <div class="title-block">
      <h1>🎈 A Bússola do Explorador Solar</h1>
      <p>Expedição Campo ↔ Cidade</p>
    </div>
    <div class="balloon-emoji">🎈</div>
  </div>`;
}

function renderProgressMap(){
  return `<div class="progress-map">
    ${state.seals.map((done,i)=>{ const active = (state.phase-1)===i && !done; return `<div class="seal ${done?'done':''} ${active?'active':''}">${done?'⭐':(i+1)}</div>`; }).join('')}
  </div>`;
}

function renderPhaseContent(){
  if(state.phase===1) return renderCompassPhase();
  if(state.phase===2) return renderLegendPhase();
  return renderRoutePhase();
}

function renderCompassPhase(){
  if(!state.compassTarget){ setTimeout(()=>dispatch({type:'SET_COMPASS_TARGET'}), 0); }
  const target = state.compassTarget;
  const ticks = []; for(let a=0; a<360; a+=15){ ticks.push(`<div class="compass-tick" style="transform: rotate(${a}deg) translateY(0);"></div>`); }
  const labelPos = { N: {top:'9%', left:'50%'}, S:{top:'91%', left:'50%'}, L:{top:'50%', left:'91%'}, O:{top:'50%', left:'9%'} };
  const labels = CARDINALS.map(c=>`<div class="cardinal-label" style="top:${labelPos[c.dir].top}; left:${labelPos[c.dir].left};">${c.dir}</div>`).join('');
  return `
    <p class="instructions">🧭 Gire a bússola até apontar para <strong>${target ? target.label : ''}</strong>. Quando estiver alinhada, toque em <strong>Travar Rota</strong>. (${state.compassRoundsDone}/${state.compassRoundsNeeded})</p>
    <div class="compass-zone">
      <div class="compass-outer" id="compassDial">
        ${ticks.join('')}${labels}
        <div class="needle" id="needle" style="transform: translate(-50%,-50%) rotate(${state.compassAngle}deg);"></div>
        <div class="needle-hub"></div>
      </div>
      <div class="target-readout ${state.compassLocked?'locked':''}">Alvo: ${target ? target.label : '...'}</div>
      <button class="lock-btn" id="lockBtn" ${state.compassLocked?'disabled':''}>Travar Rota 🔒</button>
    </div>
  `;
}

/* FASE 2: TOTALMENTE REFORMULADA E CLARA */
function renderLegendPhase(){
  const isOblique = state.mapView === 'oblique';
  return `
    <p class="instructions">🗺️ <strong>Passo 1:</strong> Toque em um item da legenda abaixo.<br><strong>Passo 2:</strong> Toque no círculo correspondente no mapa (lado esquerdo: <strong>Campo</strong> | lado direito: <strong>Cidade</strong>).</p>
    <div class="view-toggle">
      <button class="toggle-btn ${!isOblique?'active':''}" id="viewVertical">Visão Vertical</button>
      <button class="toggle-btn ${isOblique?'active':''}" id="viewOblique">Visão Oblíqua</button>
    </div>
    <div class="map-stage ${isOblique?'oblique':''}">
      <span class="map-zone-tag campo">🌱 Campo (Zona Rural)</span>
      <span class="map-zone-tag cidade">🏙️ Cidade (Zona Urbana)</span>
      <div class="river"></div>
      ${state.slots.map(sl=>`
        <div class="drop-slot ${sl.filled?'filled':''}" data-slot="${sl.id}" style="left:${sl.x}%; top:${sl.y}%; transform: translate(-50%,-50%);">
          ${sl.filled ? legendIcon(sl.id) : `<span>❔</span><span class="slot-hint">${sl.name}</span>`}
        </div>
      `).join('')}
    </div>
    <div class="legend-tray">
      ${state.legendPool.map(item=>`
        <div class="legend-chip ${state.legendSelected === item.id ? 'selected' : ''} ${state.legendUsed[item.id]?'used':''}" data-item="${item.id}">
          <span>${item.icon}</span>
          <span class="txt">${item.name} (${item.desc})</span>
        </div>
      `).join('')}
    </div>
  `;
}
function legendIcon(id){ const it = LEGEND_ITEMS.find(x=>x.id===id); return it ? it.icon : ''; }

function renderRoutePhase(){
  const lines = state.routeConnections.map(([a,b])=>{
    const na = state.routeNodes.find(n=>n.id===a); const nb = state.routeNodes.find(n=>n.id===b);
    return `<line x1="${na.x}%" y1="${na.y}%" x2="${nb.x}%" y2="${nb.y}%" stroke="#2E8555" stroke-width="5" stroke-linecap="round"/>`;
  }).join('');
  const connectedIds = new Set(state.routeConnections.flat());
  return `
    <p class="instructions">🚚 Conecte a produção ao consumo: toque em um ponto do <strong>campo</strong> e em um ponto da <strong>cidade</strong>.</p>
    <div class="route-stage-free">
      <svg class="route-lines">${lines}</svg>
      ${state.routeNodes.map(n=>`
        <div class="node-point ${state.routeSelected===n.id?'selected':''} ${connectedIds.has(n.id)?'connected':''}" data-node="${n.id}" style="left:${n.x}%; top:${n.y}%;">
          ${n.icon}
          <span class="node-label">${n.label}</span>
        </div>
      `).join('')}
    </div>
  `;
}

function renderFeedback(){ if(!state.feedback) return `<div class="feedback-banner"></div>`; return `<div class="feedback-banner ${state.feedbackType}">${state.feedback}</div>`; }

function attachHandlers(){
  const dial = document.getElementById('compassDial');
  if(dial){
    let dragging = false;
    const getAngle = (clientX, clientY) => {
      const rect = dial.getBoundingClientRect();
      const cx = rect.left + rect.width/2, cy = rect.top + rect.height/2;
      const dx = clientX - cx, dy = clientY - cy;
      let ang = Math.atan2(dx, -dy) * (180/Math.PI); if(ang<0) ang += 360; return ang;
    };
    const start = (e)=>{ if(state.compassLocked) return; dragging=true; move(e); };
    const move = (e)=>{ if(!dragging) return; const point = e.touches ? e.touches[0] : e; dispatch({type:'ROTATE_COMPASS', angle: getAngle(point.clientX, point.clientY)}); };
    const end = ()=>{ dragging=false; };
    dial.addEventListener('mousedown', start); window.addEventListener('mousemove', move); window.addEventListener('mouseup', end);
    dial.addEventListener('touchstart', start, {passive:true}); window.addEventListener('touchmove', move, {passive:true}); window.addEventListener('touchend', end);
  }
  const lockBtn = document.getElementById('lockBtn');
  if(lockBtn){ lockBtn.addEventListener('click', ()=>{ dispatch({type:'LOCK_COMPASS'}); setTimeout(()=>{ if(state.compassLocked && state.compassRoundsDone < state.compassRoundsNeeded){ dispatch({type:'NEXT_COMPASS_ROUND'}); } }, 1000); }); }

  const vv = document.getElementById('viewVertical'); const vo = document.getElementById('viewOblique');
  if(vv) vv.addEventListener('click', ()=>{ if(state.mapView!=='vertical') dispatch({type:'TOGGLE_VIEW'}); });
  if(vo) vo.addEventListener('click', ()=>{ if(state.mapView!=='oblique') dispatch({type:'TOGGLE_VIEW'}); });

  /* CLIQUES DIRETOS E CONFIÁVEIS PARA A FASE 2 */
  document.querySelectorAll('.legend-chip').forEach(chip => {
    chip.addEventListener('click', () => {
      dispatch({ type: 'SELECT_LEGEND_CHIP', id: chip.getAttribute('data-item') });
    });
  });

  document.querySelectorAll('.drop-slot').forEach(slot => {
    slot.addEventListener('click', () => {
      dispatch({ type: 'PLACE_LEGEND_ON_SLOT', slotId: slot.getAttribute('data-slot') });
    });
  });

  document.querySelectorAll('.node-point').forEach(node=>{ node.addEventListener('click', ()=>{ dispatch({type:'ROUTE_SELECT', nodeId: node.getAttribute('data-node')}); }); });

  const homeBtn = document.getElementById('homeBtn');
  if(homeBtn) homeBtn.addEventListener('click', ()=>{ dispatch({type:'RESTART'}); });
  const speakBtn = document.getElementById('speakBtn');
  if(speakBtn) speakBtn.addEventListener('click', ()=>{ dispatch({type:'READ_SCREEN'}); });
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
  for(let i=0;i<28;i++){
    const piece = document.createElement('div'); piece.className='confetti-piece';
    const size = rand(6,12); piece.style.width = size+'px'; piece.style.height = size+'px';
    piece.style.left = rand(0,100)+'vw'; piece.style.background = pick(colors);
    piece.style.animationDuration = rand(1.6,2.8)+'s';
    document.body.appendChild(piece); setTimeout(()=>piece.remove(), 3000);
  }
}

function showCompleteOverlay(){
  LudikoGame.finish(true);
  const overlay = document.createElement('div'); overlay.className='overlay';
  overlay.innerHTML = `<div class="overlay-card"><h2>🏆 Expedição Concluída!</h2><p>Você calibrou a bússola, mapeou a legenda e traçou as rotas entre o campo e a cidade! Pontuação final: ${state.points} pts.</p><button class="big-btn" id="playAgainBtn">Jogar Novamente</button></div>`;
  document.body.appendChild(overlay);
  document.getElementById('playAgainBtn').addEventListener('click', ()=>{ overlay.remove(); dispatch({type:'RESTART'}); });
  launchConfetti();
}
function showGameOverOverlay(){
  if(document.querySelector('.overlay')) return;
  const overlay = document.createElement('div'); overlay.className='overlay';
  overlay.innerHTML = `<div class="overlay-card"><h2>💧 Suas vidas acabaram!</h2><p>Sem problemas, exploradores aprendem tentando de novo. Vamos recomeçar a expedição?</p><button class="big-btn" id="retryBtn">Recomeçar</button></div>`;
  document.body.appendChild(overlay);
  document.getElementById('retryBtn').addEventListener('click', ()=>{ overlay.remove(); dispatch({type:'RESTART'}); });
}

/* INIT */
state = newGameState();
render();
