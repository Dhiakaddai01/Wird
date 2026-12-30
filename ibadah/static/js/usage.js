const MAX_SESSION_EVENTS = 120;
const MAX_SAVED_SESSIONS = 500;
const MAX_HISTORY_DAYS = 400;

let records = { version: 1, days: {}, sessions: [] };
let activeSession = null;
let currentRoute = "home";
let lastTick = 0;
let isVisible = true;
let persistRecords = () => {};
let timer = null;
let lifecycleHooksInstalled = false;

function recordApplicationEvent(event, keepalive = false) {
  if (typeof fetch !== "function") return;
  const body = JSON.stringify({ event });
  if (keepalive && typeof navigator !== "undefined" && typeof navigator.sendBeacon === "function") {
    navigator.sendBeacon("/api/activity/session", new Blob([body], { type: "application/json" }));
    return;
  }
  fetch("/api/activity/session", { method: "POST", headers: { "Content-Type": "application/json" }, body, keepalive }).catch(() => {});
}

function localDate(date = new Date()) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

function ensureDay(key = localDate()) {
  if (!records.days[key] || typeof records.days[key] !== "object") records.days[key] = {};
  const day = records.days[key];
  day.visits = Number(day.visits) || 0;
  day.seconds = Number(day.seconds) || 0;
  for (const keyName of ["routeSeconds", "routeVisits", "actions"]) {
    if (!day[keyName] || typeof day[keyName] !== "object") day[keyName] = {};
  }
  if (!Array.isArray(day.themes)) day.themes = [];
  return day;
}

function persist() {
  persistRecords(records);
}

function tick(force = false) {
  if (!activeSession) return;
  const now = Date.now();
  const elapsed = Math.min(90, Math.max(0, Math.floor((now - lastTick) / 1000)));
  lastTick = now;
  if (!elapsed || (!isVisible && !force)) return;

  const day = ensureDay(localDate(new Date(now)));
  day.seconds += elapsed;
  day.routeSeconds[currentRoute] = (day.routeSeconds[currentRoute] || 0) + elapsed;
  activeSession.seconds += elapsed;
  activeSession.routeSeconds[currentRoute] = (activeSession.routeSeconds[currentRoute] || 0) + elapsed;
  persist();
}

function addEvent(kind, value) {
  if (!activeSession) return;
  tick();
  const now = new Date();
  const day = ensureDay(localDate(now));
  day.actions[kind] = (day.actions[kind] || 0) + 1;
  const event = { at: now.toISOString(), route: currentRoute, kind, value: String(value || "") };
  activeSession.events.push(event);
  if (activeSession.events.length > MAX_SESSION_EVENTS) activeSession.events.splice(0, activeSession.events.length - MAX_SESSION_EVENTS);
  pruneHistory();
  persist();
}

function pruneHistory() {
  if (records.sessions.length > MAX_SAVED_SESSIONS) records.sessions.length = MAX_SAVED_SESSIONS;
  const days = Object.keys(records.days).sort();
  for (const day of days.slice(0, Math.max(0, days.length - MAX_HISTORY_DAYS))) delete records.days[day];
}

export function startUsage({ initialRecords, saveRecords, initialRoute = "home" }) {
  records = initialRecords && typeof initialRecords === "object" && Array.isArray(initialRecords.sessions)
    ? initialRecords
    : { version: 1, days: {}, sessions: [] };
  if (!records.days || typeof records.days !== "object") records.days = {};
  persistRecords = typeof saveRecords === "function" ? saveRecords : () => {};
  currentRoute = initialRoute;
  const now = new Date();
  records.sessions.forEach(session => {
    if (session && !session.endedAt) session.endedAt = now.toISOString();
  });
  const dayKey = localDate(now);
  const day = ensureDay(dayKey);
  day.visits += 1;
  day.routeVisits[initialRoute] = (day.routeVisits[initialRoute] || 0) + 1;
  activeSession = {
    startedAt: now.toISOString(),
    endedAt: "",
    seconds: 0,
    routeSeconds: {},
    routeVisits: { [initialRoute]: 1 },
    events: [],
  };
  records.sessions.unshift(activeSession);
  pruneHistory();
  lastTick = now.getTime();
  isVisible = typeof document === "undefined" || document.visibilityState === "visible";
  persist();
  recordApplicationEvent("app_opened");

  if (timer) clearInterval(timer);
  timer = setInterval(() => tick(), 15000);
  if (!lifecycleHooksInstalled && typeof document !== "undefined") {
    document.addEventListener("visibilitychange", () => {
      tick();
      isVisible = document.visibilityState === "visible";
      lastTick = Date.now();
      persist();
    });
  }
  if (!lifecycleHooksInstalled && typeof window !== "undefined") {
    window.addEventListener("pagehide", endUsageSession);
    window.addEventListener("pageshow", event => {
      if (event.persisted && !activeSession) startUsage({ initialRecords: records, saveRecords: persistRecords, initialRoute: currentRoute });
    });
    lifecycleHooksInstalled = true;
  }
}

export function endUsageSession() {
  if (!activeSession) return;
  tick(true);
  activeSession.endedAt = new Date().toISOString();
  activeSession = null;
  recordApplicationEvent("app_closed", true);
  if (timer) clearInterval(timer);
  timer = null;
  persist();
}

export function recordUsageRoute(route) {
  if (!activeSession || !route || route === currentRoute) return;
  tick();
  currentRoute = route;
  const day = ensureDay();
  day.routeVisits[route] = (day.routeVisits[route] || 0) + 1;
  activeSession.routeVisits[route] = (activeSession.routeVisits[route] || 0) + 1;
  addEvent("page", route);
}

export function recordUsageAction(action) {
  if (action) addEvent("action", action);
}

export function recordUsageTheme(theme) {
  if (!activeSession || !theme) return;
  const day = ensureDay();
  day.themes.push({ at: new Date().toISOString(), value: theme });
  if (day.themes.length > 100) day.themes.shift();
  addEvent("theme", theme);
}

export function currentUsageRecords() {
  return records;
}