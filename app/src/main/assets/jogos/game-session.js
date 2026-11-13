/* Contrato comum dos jogos web e do aplicativo Android. */
(() => {
  let started = Date.now();
  let inactiveAtStart = window.LudikoRuntime?.inactiveMilliseconds || 0;
  let correct = 0;
  let errors = 0;
  let finished = false;
  const publish = (result) => {
    if (window.AndroidBridge?.finish) window.AndroidBridge.finish(JSON.stringify(result));
    else window.dispatchEvent(new CustomEvent('ludiko:resultado', { detail: result }));
  };
  window.LudikoGame = {
    start() {
      if (!finished) return;
      started = Date.now(); correct = 0; errors = 0; finished = false;
      inactiveAtStart = window.LudikoRuntime?.inactiveMilliseconds || 0;
    },
    correct() { if (!finished) correct++; },
    wrong() { if (!finished) errors++; },
    finish(concluido, vidas) {
      if (finished) return;
      finished = true;
      publish({ acertos: correct, erros: errors, concluido,
        vidas_restantes: Math.max(0, Math.min(3, vidas)),
        tempo_segundos: Math.min(86400, Math.max(0, Math.round((Date.now() - started - ((window.LudikoRuntime?.inactiveMilliseconds || 0) - inactiveAtStart)) / 1000))) });
    },
    home() {
      if (window.AndroidBridge?.goHome) window.AndroidBridge.goHome();
      else window.location.href = '../ano1.html';
    }
  };
})();
