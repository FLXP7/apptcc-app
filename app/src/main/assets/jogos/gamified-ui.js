/* Presentation only: events mirror the existing session, without awarding points. */
(() => {
  const scriptUrl = document.currentScript.src;
  const asset = name => new URL('ui/' + name, scriptUrl).href;
  function mount() {
    if (document.querySelector('.lk-adventure')) return;
    const category = /\/port\d\//.test(location.pathname) ? 'letters'
      : /\/(mat\d|missao-\d)\//.test(location.pathname) ? 'numbers' : 'explore';
    document.documentElement.classList.add('ludiko-game');
    document.documentElement.dataset.lkCategory = category;
    document.querySelectorAll('.habitat-card,.lixeira-card,.animal-card').forEach(card => {
      if (card.matches('button') || card.hasAttribute('role')) return;
      card.setAttribute('role', 'button'); card.tabIndex = 0;
      const label = card.querySelector('img')?.alt;
      if (label) card.setAttribute('aria-label', label);
      card.addEventListener('keydown', event => {
        if ((event.key === 'Enter' || event.key === ' ') && !event.repeat) { event.preventDefault(); card.click(); }
      });
    });
    const header = document.createElement('header');
    header.className = 'lk-adventure';
    const guide = document.createElement('img');
    guide.src = asset('mascote.png'); guide.alt = ''; guide.className = 'lk-guide';
    const copy = document.createElement('div'); copy.className = 'lk-adventure-copy';
    const label = document.createElement('span'); label.className = 'lk-adventure-label';
    label.textContent = 'LUDIKO · VAMOS DESCOBRIR';
    const title = document.createElement('h1'); title.textContent = document.title;
    copy.append(label, title);
    const count = document.createElement('div'); count.className = 'lk-discoveries';
    count.setAttribute('aria-label', 'Descobertas nesta partida');
    header.append(guide, copy, count);
    document.body.prepend(header);
    const feedback = document.createElement('div');
    feedback.className = 'lk-discovery-feedback'; feedback.setAttribute('role', 'status');
    document.body.append(feedback);
    let feedbackTimer;
    const render = state => { count.textContent = '★ ' + state.acertos; count.setAttribute('aria-label', state.acertos + (state.acertos === 1 ? ' descoberta' : ' descobertas') + ' nesta partida'); };
    render(window.LudikoGame?.snapshot?.() || { acertos: 0 });
    window.addEventListener('ludiko:session', event => {
      render(event.detail);
      const kind = event.detail.kind;
      if (kind === 'start') { feedback.textContent = ''; feedback.classList.remove('is-visible'); return; }
      if (!['correct', 'wrong'].includes(kind)) return;
      clearTimeout(feedbackTimer);
      feedback.textContent = kind === 'correct' ? '★ Mais uma descoberta!' : 'Vamos tentar juntos!';
      feedback.classList.add('is-visible');
      feedback.dataset.kind = kind;
      feedbackTimer = setTimeout(() => feedback.classList.remove('is-visible'), 1100);
    });
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', mount, { once: true });
  else mount();
})();
