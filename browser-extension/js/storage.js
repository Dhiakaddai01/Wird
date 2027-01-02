// Offline-only local storage layer using chrome.storage.local (with localStorage fallback)

import { ENABLED_ROUTES } from "./i18n.js";

export const STORAGE_KEY = "wird_app_state_v1";

export function getExt() {
  if (typeof browser !== "undefined" && browser?.storage?.local) return browser;
  if (typeof chrome !== "undefined" && chrome?.storage?.local) return chrome;
  return null;
}

export function defaultNotificationCategories() {
  return {
    dhikr: {
      enabled: true,
      repeatEnabled: false,
      intervalMinutes: 240,
      title: "تذكير الأذكار",
      body: "حان وقت وردك من الذكر."
    },
    dua: {
      enabled: true,
      repeatEnabled: false,
      intervalMinutes: 360,
      title: "تذكير الدعاء",
      body: "خصص لحظة لدعاء تحبه."
    }
  };
}

export function defaultPreferences() {
  return {
    theme: "dark", // "system" | "light" | "dark"
    language: "ar", // strictly "ar" | "en"
    haptics: true,
    homeSort: "default",
    homeSections: ["dua", "quran-favorites", "hadiths", "challenges", "ideas"],
    homeOrder: [],
    favoriteVerseLayout: "grid",
    notificationSettings: {
      enabled: true,
      delivery: "auto",
      categories: defaultNotificationCategories()
    }
  };
}

export function defaultAppState() {
  return {
    dhikrCounters: [],
    dhikrArchivedTotal: 0,
    dhikrDailyTotals: {},
    duaItems: [],
    duaFavorites: [],
    duaReadings: [],
    challenges: [],
    achievementBadges: [],
    hadithsCustom: [],
    hadithFavorites: [],
    ideaNotes: [],
    shares: [],
    quranFavorites: [],
    dailyPlan: { tasks: [], days: {} },
    profile: {
      name: "",
      title: "",
      city: "",
      country: "",
      motto: "",
      about: "",
      photo: "",
      quranPlan: "",
      favoriteSurah: "",
      preferredDhikr: ""
    },
    reminders: [],
    preferences: defaultPreferences()
  };
}

export function sanitizePreferences(raw) {
  const base = defaultPreferences();
  const src = raw && typeof raw === "object" ? raw : {};
  const validIds = new Set(ENABLED_ROUTES.filter((r) => r.id !== "home" && r.id !== "settings").map((r) => r.id));
  const cleanSections = [...new Set((Array.isArray(src.homeSections) ? src.homeSections : []).filter((id) => validIds.has(id)))];
  const cleanOrder = [...new Set((Array.isArray(src.homeOrder) ? src.homeOrder : []).filter((id) => validIds.has(id)))];

  const rawNotif = src.notificationSettings && typeof src.notificationSettings === "object" ? src.notificationSettings : {};
  const rawCats = rawNotif.categories && typeof rawNotif.categories === "object" ? rawNotif.categories : {};
  const defCats = defaultNotificationCategories();
  const cleanCats = {
    dhikr: { ...defCats.dhikr, ...(rawCats.dhikr || {}) },
    dua: { ...defCats.dua, ...(rawCats.dua || {}) }
  };

  return {
    theme: src.theme === "light" || src.theme === "system" ? src.theme : "dark",
    language: src.language === "en" ? "en" : "ar",
    haptics: src.haptics !== false,
    homeSort: src.homeSort === "manual" ? "manual" : "default",
    homeSections: cleanSections.length > 0 ? cleanSections : base.homeSections,
    homeOrder: cleanOrder,
    favoriteVerseLayout: src.favoriteVerseLayout === "list" ? "list" : "grid",
    notificationSettings: {
      enabled: rawNotif.enabled !== false,
      delivery: "auto",
      categories: cleanCats
    }
  };
}

export function normalizeAppState(raw) {
  const base = defaultAppState();
  const src = raw && typeof raw === "object" ? raw : {};
  return {
    dhikrCounters: Array.isArray(src.dhikrCounters) ? src.dhikrCounters : base.dhikrCounters,
    dhikrArchivedTotal: Math.max(0, Number(src.dhikrArchivedTotal) || 0),
    dhikrDailyTotals: src.dhikrDailyTotals && typeof src.dhikrDailyTotals === "object" ? src.dhikrDailyTotals : {},
    duaItems: Array.isArray(src.duaItems) ? src.duaItems : [],
    duaFavorites: Array.isArray(src.duaFavorites) ? src.duaFavorites : [],
    duaReadings: Array.isArray(src.duaReadings) ? src.duaReadings : [],
    challenges: Array.isArray(src.challenges) ? src.challenges : [],
    achievementBadges: Array.isArray(src.achievementBadges) ? src.achievementBadges : [],
    hadithsCustom: Array.isArray(src.hadithsCustom) ? src.hadithsCustom : [],
    hadithFavorites: Array.isArray(src.hadithFavorites) ? src.hadithFavorites : [],
    ideaNotes: Array.isArray(src.ideaNotes) ? src.ideaNotes : [],
    shares: Array.isArray(src.shares) ? src.shares : [],
    quranFavorites: Array.isArray(src.quranFavorites) ? src.quranFavorites : [],
    dailyPlan: src.dailyPlan && typeof src.dailyPlan === "object" ? src.dailyPlan : base.dailyPlan,
    profile: { ...base.profile, ...(src.profile && typeof src.profile === "object" ? src.profile : {}) },
    reminders: (Array.isArray(src.reminders) ? src.reminders : []).filter((r) => r && r.kind !== "calendar" && r.section !== "calendar"),
    preferences: sanitizePreferences(src.preferences)
  };
}

export async function loadAppState() {
  const ext = getExt();
  if (ext) {
    try {
      const res = await ext.storage.local.get(STORAGE_KEY);
      return normalizeAppState(res?.[STORAGE_KEY]);
    } catch (_) {
      return defaultAppState();
    }
  }
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    return normalizeAppState(raw ? JSON.parse(raw) : null);
  } catch (_) {
    return defaultAppState();
  }
}

export async function saveAppState(state) {
  const clean = normalizeAppState(state);
  const ext = getExt();
  if (ext) {
    await ext.storage.local.set({ [STORAGE_KEY]: clean });
    return clean;
  }
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(clean));
  } catch (_) {}
  return clean;
}

export function onExternalStateChange(callback) {
  const ext = getExt();
  if (ext?.storage?.onChanged) {
    ext.storage.onChanged.addListener((changes, areaName) => {
      if (areaName !== "local" || !changes[STORAGE_KEY]) return;
      callback(normalizeAppState(changes[STORAGE_KEY].newValue));
    });
  } else {
    window.addEventListener("storage", (e) => {
      if (e.key !== STORAGE_KEY || !e.newValue) return;
      try {
        callback(normalizeAppState(JSON.parse(e.newValue)));
      } catch (_) {}
    });
  }
}

export function notifyBackground(msg) {
  const ext = getExt();
  if (ext?.runtime?.sendMessage) {
    try {
      return ext.runtime.sendMessage(msg).catch(() => ({ ok: false }));
    } catch (_) {
      return Promise.resolve({ ok: false });
    }
  }
  return Promise.resolve({ ok: false });
}

export async function loadBundledJson(path, fallback) {
  try {
    const ext = getExt();
    const url = ext?.runtime?.getURL ? ext.runtime.getURL(path) : path;
    const res = await fetch(url);
    if (!res.ok) return fallback;
    return await res.json();
  } catch (_) {
    return fallback;
  }
}

export function randomId(prefix) {
  const bytes = new Uint8Array(4);
  crypto.getRandomValues(bytes);
  const hex = Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("");
  return `${prefix}-${hex}`;
}

// Gentle tactile/feedback pulse in browser when haptics setting is enabled
export function triggerFeedback(pattern = "tap", enabled = true) {
  if (!enabled) return;
  try {
    if (navigator.vibrate) {
      if (pattern === "success") navigator.vibrate([12, 40, 18]);
      else if (pattern === "count") navigator.vibrate(10);
      else if (pattern === "favorite") navigator.vibrate(14);
      else navigator.vibrate(7);
    }
  } catch (_) {}
}
