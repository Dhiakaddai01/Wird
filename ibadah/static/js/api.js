const cacheKey = "ibadah:cache:v1";
const pendingKey = "ibadah:pending:v1";
const chains = new Map();
const activeSyncs = new Set();
const requestTimeout = 8000;
let lastSyncFailed = false;
let serverAvailable = false;

const defaults = {
  "dhikr/counters": [], "dhikr/archivedTotal": 0, "dhikr/dailyTotals": {}, "dua/items": [], "dua/favorites": [], "dua/memorized": [], "dua/readings": [], "quran/favorites": [],
  "challenges/active": [], "notifications/reminders": [], "reflections/reflections": [], "achievements/badges": [],
  "calendar/events": {}, "ideas/notes": [], "shares/items": [], "daily-plan/plan": { tasks: [], days: {} }, "private-worship/night-sessions": [], "profile/user_stats": {},
  "hadiths/custom": [], "hadiths/favorites": [], "usage/records": {},
  "settings/preferences": { theme: "system", haptics: true, reduceMotion: false, homeSort: "activity" }
};

function readLocal(key) {
  try { return JSON.parse(localStorage.getItem(key) || "{}"); }
  catch { return {}; }
}
function announce(status) {
  window.wirdConnectionStatus = status;
  window.dispatchEvent(new CustomEvent("wird:connection", { detail: { status, online: status === "online" } }));
}
function writeCache(value) { localStorage.setItem(cacheKey, JSON.stringify(value)); }
function updateConnectionStatus() {
  const pending = readLocal(pendingKey);
  const hasPending = Object.keys(pending).length > 0;
  if (!serverAvailable || (hasPending && lastSyncFailed)) announce("offline");
  else if (activeSyncs.size || hasPending) announce("syncing");
  else announce("online");
}
async function fetchWithTimeout(url, options = {}) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), requestTimeout);
  try {
    return await fetch(url, { ...options, signal: controller.signal });
  } finally {
    clearTimeout(timer);
  }
}

export async function loadState() {
  const local = { ...defaults, ...readLocal(cacheKey) };
  announce("checking");
  try {
    const response = await fetchWithTimeout("/api/state", { cache: "no-store" });
    if (!response.ok) throw new Error("تعذر تحميل البيانات");
    const merged = { ...local, ...await response.json(), ...readLocal(pendingKey) };
    writeCache(merged);
    lastSyncFailed = false;
    serverAvailable = true;
    updateConnectionStatus();
    syncPending();
    return merged;
  } catch {
    lastSyncFailed = true;
    serverAvailable = false;
    updateConnectionStatus();
    return local;
  }
}

export function save(resource, value) {
  const state = { ...defaults, ...readLocal(cacheKey), [resource]: value };
  writeCache(state);
  const pending = { ...readLocal(pendingKey), [resource]: value };
  localStorage.setItem(pendingKey, JSON.stringify(pending));
  updateConnectionStatus();
  const previous = chains.get(resource) || Promise.resolve();
  const next = previous.catch(() => {}).then(async () => {
    activeSyncs.add(resource);
    lastSyncFailed = false;
    updateConnectionStatus();
    try {
      const response = await fetchWithTimeout(`/api/data/${resource}`, {
        method: "PUT", headers: { "Content-Type": "application/json" }, body: JSON.stringify(value)
      });
      if (!response.ok) throw new Error("تعذر حفظ البيانات");
      serverAvailable = true;
      const latest = readLocal(pendingKey);
      if (JSON.stringify(latest[resource]) === JSON.stringify(value)) {
        delete latest[resource];
        localStorage.setItem(pendingKey, JSON.stringify(latest));
      }
    } catch (error) {
      lastSyncFailed = true;
      serverAvailable = false;
      throw error;
    } finally {
      activeSyncs.delete(resource);
      updateConnectionStatus();
    }
  });
  chains.set(resource, next);
  return next;
}

export async function syncPending() {
  for (const [resource, value] of Object.entries(readLocal(pendingKey))) {
    try { await save(resource, value); }
    catch { break; }
  }
  updateConnectionStatus();
}
window.addEventListener("online", syncPending);
window.addEventListener("focus", syncPending);
