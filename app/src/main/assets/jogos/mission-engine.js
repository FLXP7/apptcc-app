/* Motor offline compartilhado pelas nove missões. */
(() => {
  const config = window.MissionConfig;
  const style = document.createElement('style');
  style.textContent = `*{box-sizing:border-box}body{margin:0;background:#f4f1fb;color:#292440;font-family:system-ui,sans-serif;min-height:100vh}main{max-width:760px;margin:auto;padding:22px}header{display:flex;justify-content:space-between;align-items:center;gap:12px}.badge{background:#e7ddfa;border-radius:30px;padding:8px 15px;font-weight:700}button{font:inherit;cursor:pointer;min-height:48px;border-radius:16px;border:2px solid transparent;padding:12px 20px;font-weight:650}button:focus-visible{outline:3px solid #5741b5;outline-offset:4px}.quiet{background:white;color:#4b3977;border-color:#ded5f0}.hero{text-align:center;padding:22px 0 12px}.hero span{font-size:64px}h1{font-size:clamp(25px,5vw,36px);margin:12px 0}p{line-height:1.6}.muted{color:#635b75}.panel{background:white;border-radius:26px;padding:clamp(18px,4vw,32px);box-shadow:0 10px 40px #49397a0d}progress{width:100%;height:12px;accent-color:#7855b6;margin:10px 0 22px}.stats{display:flex;justify-content:space-between;gap:8px;font-weight:650}h2{font-size:clamp(20px,4vw,26px);line-height:1.4}.choices{display:grid;gap:12px;margin:24px 0}.choice{text-align:left;background:#f7f5fc;border-color:#e4dff0;color:#292440}.choice:hover:enabled{border-color:#8e73bc}.choice:disabled{cursor:default}.choice.correct{background:#e4f5e9;border-color:#33834e}.choice.wrong{background:#ffebe8;border-color:#b74c42}.feedback{padding:16px;border-radius:16px;background:#f4f1fb;line-height:1.6}.primary{background:#7050aa;color:white;margin-top:18px;width:100%}.footer{text-align:center;font-size:14px;color:#635b75;margin-top:22px}[hidden]{display:none!important}@media(prefers-reduced-motion:no-preference){.panel{animation:appear .25s ease-out}@keyframes appear{from{opacity:.5;transform:translateY(5px)}to{opacity:1;transform:none}}}`;
  document.head.append(style);
  const root = document.getElementById('mission');
  let index = 0, lives = 3, correct = 0, locked = false, ended = false;
  function element(tag, text, className) {
    const el = document.createElement(tag); if (text) el.textContent = text;
    if (className) el.className = className; return el;
  }
  function button(text, action, className) {
    const el = element('button', text, className); el.type = 'button'; el.addEventListener('click', action); return el;
  }
  function finish(completed) {
    if (ended) return; ended = true;
    window.LudikoGame.finish(completed, lives);
    renderResult(completed);
  }
  function shell() {
    root.replaceChildren();
    const header = element('header');
    const home = button('⌂', () => {
      if (window.AndroidBridge?.goHome) { window.LudikoGame.finish(false, lives); window.AndroidBridge.goHome(); }
      else finish(false);
    }, 'quiet');
    home.setAttribute('data-game-home', 'true'); home.setAttribute('aria-label', 'Voltar aos jogos');
    header.append(element('div', `${config.year}º ano • Matemática`, 'badge'), home);
    const hero = element('section', '', 'hero');
    hero.append(element('span', config.emoji), element('h1', config.title), element('p', config.description, 'muted'));
    root.append(header, hero);
    const panel = element('section', '', 'panel'); root.append(panel);
    root.append(element('p', 'Leia com calma. Cada resposta é uma oportunidade de aprender.', 'footer'));
    return panel;
  }
  function renderResult(completed) {
    const panel = shell();
    panel.append(element('h2', completed ? 'Missão concluída! ✨' : 'Vamos continuar aprendendo!'),
      element('p', `Você acertou ${correct} de ${config.questions.length} desafios.`),
      element('p', completed ? 'Você explorou todos os desafios desta missão.' : 'Tente outra vez e use as dicas para descobrir as respostas.'));
    panel.append(button('Jogar novamente', () => {
      index = 0; lives = 3; correct = 0; locked = false; ended = false;
      window.LudikoGame.start(); render();
    }, 'primary'));
  }
  function render() {
    locked = false; window.vidas = lives;
    const question = config.questions[index], panel = shell();
    const stats = element('div', '', 'stats');
    stats.append(element('span', `Desafio ${index + 1} de ${config.questions.length}`), element('span', `♥ ${lives} vidas`));
    const progress = element('progress'); progress.max = config.questions.length; progress.value = index;
    progress.setAttribute('aria-label', 'Desafios respondidos');
    const heading = element('h2', question.prompt); heading.tabIndex = -1;
    panel.append(stats, progress, heading);
    const choices = element('div', '', 'choices');
    const feedback = element('div', '', 'feedback'); feedback.setAttribute('role', 'status'); feedback.hidden = true;
    const next = button('Próximo desafio →', () => {
      if (!locked || ended) return;
      if (lives === 0) finish(false);
      else if (++index === config.questions.length) finish(true);
      else render();
    }, 'primary'); next.hidden = true;
    question.choices.forEach((choice, answer) => {
      const option = button(choice, () => {
        if (locked || ended) return; locked = true;
        const success = answer === question.answer;
        if (success) { correct++; window.LudikoGame.correct(); }
        else { lives--; window.LudikoGame.wrong(); }
        Array.from(choices.children).forEach((node, i) => {
          node.disabled = true;
          if (i === question.answer) node.classList.add('correct');
          else if (i === answer) node.classList.add('wrong');
        });
        window.vidas = lives;
        stats.lastChild.textContent = `♥ ${lives} vidas`;
        progress.value = index + 1;
        feedback.textContent = (success ? 'Isso mesmo! ' : 'Vamos aprender: ') + question.explanation;
        feedback.hidden = false; next.hidden = false;
        if (lives === 0 || index === config.questions.length - 1) next.textContent = 'Ver resultado';
        next.focus();
      }, 'choice'); choices.append(option);
    });
    panel.append(choices, feedback, next); heading.focus();
  }
  render();
})();
