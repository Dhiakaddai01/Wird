export function hasWaitingPwaUpdate(registration, hasController) {
  return Boolean(hasController && registration?.waiting);
}

export function watchPwaUpdates() {
  if (!('serviceWorker' in navigator)) return;
  const prompt = document.getElementById('pwaUpdatePrompt');
  const applyButton = document.getElementById('pwaUpdateApply');
  const laterButton = document.getElementById('pwaUpdateLater');
  if (!prompt || !applyButton || !laterButton) return;

  let registration;
  let dismissed = false;
  let applying = false;
  let updateAvailableLogged = false;

  function recordUpdateEvent(event) {
    const body = JSON.stringify({ event });
    if (typeof navigator.sendBeacon === "function") {
      navigator.sendBeacon("/api/activity/session", new Blob([body], { type: "application/json" }));
    } else {
      fetch("/api/activity/session", { method: "POST", headers: { "Content-Type": "application/json" }, body, keepalive: true }).catch(() => {});
    }
  }

  function offerUpdate() {
    if (dismissed || !hasWaitingPwaUpdate(registration, navigator.serviceWorker.controller)) return;
    if (!updateAvailableLogged) {
      updateAvailableLogged = true;
      recordUpdateEvent("app_update_available");
    }
    prompt.hidden = false;
    if (window.lucide?.createIcons) window.lucide.createIcons({ attrs: { stroke: 'currentColor', 'stroke-width': 1.8 } });
  }

  function watchInstallingWorker() {
    const worker = registration?.installing;
    if (!worker) return;
    worker.addEventListener('statechange', () => {
      if (worker.state === 'installed') offerUpdate();
    });
  }

  laterButton.addEventListener('click', () => {
    dismissed = true;
    prompt.hidden = true;
  });

  applyButton.addEventListener('click', () => {
    const waitingWorker = registration?.waiting;
    if (!waitingWorker || applying) return;
    applying = true;
    recordUpdateEvent("app_update_applied");
    applyButton.disabled = true;
    navigator.serviceWorker.addEventListener('controllerchange', () => window.location.reload(), { once: true });
    waitingWorker.postMessage({ type: 'SKIP_WAITING' });
  });

  navigator.serviceWorker.register('/sw.js').then(result => {
    registration = result;
    registration.addEventListener('updatefound', watchInstallingWorker);
    offerUpdate();
    registration.update().catch(() => {});
  }).catch(() => {});
}