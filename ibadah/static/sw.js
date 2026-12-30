const CACHE_NAME = "wird-shell-v36";
const SHELL = ["/", "/static/index.html", "/static/manifest.json", "/static/icons/lucide.min.js", "/static/css/global.css", "/static/css/home.css", "/static/css/quran-favorites.css", "/static/css/dhikr.css", "/static/css/dua.css", "/static/css/challenges.css", "/static/css/reflections.css", "/static/css/achievements.css", "/static/css/calendar.css", "/static/css/ideas.css", "/static/css/shares.css", "/static/css/daily-plan.css", "/static/css/profile.css", "/static/css/settings.css", "/static/css/hadiths.css", "/static/css/usage.css", "/static/css/private-worship.css", "/static/js/api.js", "/static/js/common.js", "/static/js/main.js", "/static/js/google-drive.js", "/static/js/google-drive-config.js", "/static/js/achievement-ai.js", "/static/js/haptics.js", "/static/js/usage.js", "/static/js/version.js", "/static/js/notifications.js", "/static/js/sections/home.js", "/static/js/sections/quran-favorites.js", "/static/js/sections/dhikr.js", "/static/js/sections/dua.js", "/static/js/sections/dua-tracking.js", "/static/js/sections/challenges.js", "/static/js/sections/reflections.js", "/static/js/sections/achievements.js", "/static/js/sections/calendar.js", "/static/js/sections/ideas.js", "/static/js/sections/shares.js", "/static/js/sections/daily-plan.js", "/static/js/sections/daily-plan-state.js", "/static/js/sections/night-session.js", "/static/js/sections/night-session-state.js", "/static/js/sections/profile.js", "/static/js/sections/hadiths.js", "/static/js/sections/usage.js", "/static/js/sections/settings.js", "/static/js/sections/private-worship.js", "/static/data/hadiths.json"];
SHELL.push("/static/js/dom-patch.js", "/static/js/vendor/morphdom-esm.js", "/static/js/notification-settings.js", "/static/css/notifications.css", "/static/js/desktop.js", "/static/js/pwa-launch.js", "/static/js/pwa-badge.js", "/static/js/pwa-updates.js", "/static/css/desktop.css", "/static/css/pwa.css", "/static/css/ai-chat.css", "/static/js/sections/ai-chat.js", "/static/app-icons/wird-orb.svg", "/static/app-icons/icon-192.png", "/static/app-icons/icon-512.png", "/static/app-icons/apple-touch-icon.png", "/static/app-icons/favicon-32.png", "/static/screenshots/phone-home.png", "/static/screenshots/desktop-home.png");

self.addEventListener("install", event => {
  event.waitUntil(caches.open(CACHE_NAME).then(cache => cache.addAll(SHELL)));
});

self.addEventListener("message", event => {
  if (event.data?.type === "SKIP_WAITING") self.skipWaiting();
});

self.addEventListener("activate", event => {
  event.waitUntil(caches.keys().then(keys => Promise.all(keys.filter(key => key !== CACHE_NAME).map(key => caches.delete(key)))));
  self.clients.claim();
});

self.addEventListener("fetch", event => {
  const request = event.request;
  const url = new URL(request.url);
  if (request.method !== "GET" || url.origin !== self.location.origin || url.pathname.startsWith("/api/")) return;
  event.respondWith((async () => {
    try {
      const response = await fetch(request);
      if (response.ok) {
        const cache = await caches.open(CACHE_NAME);
        cache.put(request, response.clone());
      }
      return response;
    } catch {
      const cached = await caches.match(request);
      if (cached) return cached;
      if (request.mode === "navigate") return caches.match("/");
      return Response.error();
    }
  })());
});

self.addEventListener("notificationclick", event => {
  const route = event.notification.data?.route || "home";
  event.notification.close();
  event.waitUntil(self.clients.matchAll({ type: "window", includeUncontrolled: true }).then(windowClients => {
    const appClient = windowClients.find(client => new URL(client.url).origin === self.location.origin);
    if (appClient) {
      appClient.postMessage({ type: "notification-click", route });
      return appClient.focus();
    }
    return self.clients.openWindow("/");
  }));
});