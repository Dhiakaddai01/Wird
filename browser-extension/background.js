// Wird Browser Extension — Offline Background Service Worker
// 100% local: zero network calls, zero trackers, zero host permissions.

const STORAGE_KEY = "wird_app_state_v1";
const ALARM_PREFIX = "wird_rem_";
const CAT_ALARM_PREFIX = "wird_cat_";

const MENU_IDS = {
  TEXT: "wird-save-text",
  LINK: "wird-save-link",
  IMAGE: "wird-save-image",
  PAGE: "wird-save-page"
};

function getExt() {
  return typeof browser !== "undefined" ? browser : chrome;
}

function getDefaultState() {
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
    profile: { name: "", title: "", city: "", country: "", motto: "", about: "", photo: "", quranPlan: "", favoriteSurah: "", preferredDhikr: "" },
    reminders: [],
    preferences: {
      theme: "dark",
      language: "ar",
      haptics: true,
      homeSort: "default",
      homeSections: ["dua", "quran-favorites", "hadiths", "challenges", "ideas"],
      homeOrder: [],
      favoriteVerseLayout: "grid",
      notificationSettings: {
        enabled: true,
        delivery: "auto",
        categories: {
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
        }
      }
    }
  };
}

async function readState() {
  const ext = getExt();
  try {
    const res = await ext.storage.local.get(STORAGE_KEY);
    return res && res[STORAGE_KEY] ? res[STORAGE_KEY] : getDefaultState();
  } catch (_) {
    return getDefaultState();
  }
}

async function writeState(state) {
  const ext = getExt();
  try {
    await ext.storage.local.set({ [STORAGE_KEY]: state });
  } catch (_) {
    // Ignore storage quota errors in background
  }
}

async function setupContextMenus() {
  const ext = getExt();
  if (!ext.contextMenus) return;
  const state = await readState();
  const isEn = state?.preferences?.language === "en";

  try {
    await ext.contextMenus.removeAll();
  } catch (_) {}

  ext.contextMenus.create({
    id: MENU_IDS.TEXT,
    title: isEn ? "Save selected text to Wird" : "حفظ النص المحدد في وِرد",
    contexts: ["selection"]
  });
  ext.contextMenus.create({
    id: MENU_IDS.LINK,
    title: isEn ? "Save link to Wird" : "حفظ الرابط في وِرد",
    contexts: ["link"]
  });
  ext.contextMenus.create({
    id: MENU_IDS.IMAGE,
    title: isEn ? "Save image reference to Wird" : "حفظ رابط الصورة في وِرد",
    contexts: ["image"]
  });
  ext.contextMenus.create({
    id: MENU_IDS.PAGE,
    title: isEn ? "Save this page to Wird" : "حفظ هذه الصفحة في وِرد",
    contexts: ["page"]
  });
}

function makeShareId() {
  const rand = crypto.getRandomValues(new Uint8Array(6));
  const hex = Array.from(rand, (b) => b.toString(16).padStart(2, "0")).join("");
  return `share-${hex}`;
}

async function syncAlarms() {
  const ext = getExt();
  if (!ext.alarms) return;
  const state = await readState();
  const prefs = state?.preferences || {};
  const notifSettings = prefs.notificationSettings || { enabled: true, categories: {} };
  const isEn = prefs.language === "en";

  try {
    const existing = await ext.alarms.getAll();
    for (const alarm of existing) {
      if (alarm.name.startsWith(ALARM_PREFIX) || alarm.name.startsWith(CAT_ALARM_PREFIX)) {
        await ext.alarms.clear(alarm.name);
      }
    }
  } catch (_) {}

  if (!notifSettings.enabled) return;

  // Individual item reminders
  const reminders = Array.isArray(state.reminders) ? state.reminders : [];
  for (const rem of reminders) {
    if (!rem || !rem.enabled || !rem.triggerAt) continue;
    let when = Date.parse(rem.triggerAt);
    if (Number.isNaN(when)) continue;
    const now = Date.now();
    if (when <= now) {
      // Advance daily reminders cleanly if already passed
      if (rem.repeatMinutes && rem.repeatMinutes > 0) {
        while (when <= now) when += rem.repeatMinutes * 60000;
      } else {
        continue;
      }
    }
    const opts = { when };
    if (rem.repeatMinutes && rem.repeatMinutes >= 1) {
      opts.periodInMinutes = Math.max(1, rem.repeatMinutes);
    }
    ext.alarms.create(`${ALARM_PREFIX}${rem.id}`, opts);
  }

  // Periodic category reminders
  const cats = notifSettings.categories || {};
  for (const key of ["dhikr", "dua"]) {
    const cfg = cats[key];
    if (!cfg || !cfg.enabled || !cfg.repeatEnabled) continue;
    const minutes = Math.max(15, Number(cfg.intervalMinutes) || (key === "dhikr" ? 240 : 360));
    ext.alarms.create(`${CAT_ALARM_PREFIX}${key}`, {
      delayInMinutes: minutes,
      periodInMinutes: minutes
    });
  }

  void isEn;
}

function showLocalNotification(id, title, message) {
  const ext = getExt();
  if (!ext.notifications) return;
  try {
    ext.notifications.create(id, {
      type: "basic",
      iconUrl: ext.runtime.getURL("assets/icons/icon128.png"),
      title: title || "وِرد",
      message: message || ""
    });
  } catch (_) {}
}

const ext = getExt();

ext.runtime.onInstalled.addListener(async () => {
  await setupContextMenus();
  await syncAlarms();
});

ext.runtime.onStartup?.addListener(async () => {
  await setupContextMenus();
  await syncAlarms();
});

ext.storage.onChanged.addListener((changes, areaName) => {
  if (areaName !== "local" || !changes[STORAGE_KEY]) return;
  const oldLang = changes[STORAGE_KEY].oldValue?.preferences?.language;
  const newLang = changes[STORAGE_KEY].newValue?.preferences?.language;
  if (oldLang !== newLang) {
    setupContextMenus();
  }
  syncAlarms();
});

if (ext.contextMenus) {
  ext.contextMenus.onClicked.addListener(async (info, tab) => {
    const state = await readState();
    const isEn = state?.preferences?.language === "en";
    let title = "";
    let text = "";
    let url = "";

    if (info.menuItemId === MENU_IDS.TEXT && info.selectionText) {
      text = String(info.selectionText).trim();
      title = (tab?.title ? String(tab.title).trim().slice(0, 80) : "") || text.slice(0, 80);
      url = info.pageUrl && /^https?:\/\//i.test(info.pageUrl) ? info.pageUrl : "";
    } else if (info.menuItemId === MENU_IDS.LINK && info.linkUrl) {
      url = String(info.linkUrl).trim();
      title = (tab?.title ? String(tab.title).trim().slice(0, 100) : "") || url;
      text = url;
    } else if (info.menuItemId === MENU_IDS.IMAGE && info.srcUrl) {
      url = String(info.srcUrl).trim();
      title = isEn ? "Saved image link" : "رابط صورة محفوظ";
      text = url;
    } else if (info.menuItemId === MENU_IDS.PAGE) {
      url = info.pageUrl || tab?.url || "";
      title = (tab?.title ? String(tab.title).trim() : "") || (isEn ? "Saved page" : "صفحة محفوظة");
      text = url;
    } else {
      return;
    }

    const share = {
      id: makeShareId(),
      title: title || (isEn ? "Saved Share" : "مشاركة محفوظة"),
      text,
      url: /^https?:\/\//i.test(url) ? url : "",
      receivedAt: new Date().toISOString(),
      savedTo: "shares",
      attachments: []
    };

    const nextShares = [share, ...(Array.isArray(state.shares) ? state.shares : [])];
    await writeState({ ...state, shares: nextShares });

    showLocalNotification(
      `wird_share_${share.id}`,
      isEn ? "Saved to Wird" : "تم الحفظ في وِرد",
      isEn ? "Added immediately to My Shares." : "حُفظت المشاركة فوراً في مشاركاتي."
    );
  });
}

if (ext.alarms) {
  ext.alarms.onAlarm.addListener(async (alarm) => {
    const state = await readState();
    const prefs = state?.preferences || {};
    const isEn = prefs.language === "en";
    const notifSettings = prefs.notificationSettings || { enabled: true, categories: {} };
    if (!notifSettings.enabled) return;

    if (alarm.name.startsWith(ALARM_PREFIX)) {
      const remId = alarm.name.slice(ALARM_PREFIX.length);
      const rem = (state.reminders || []).find((r) => r.id === remId && r.enabled);
      if (!rem) return;
      showLocalNotification(
        `wird_fire_${remId}_${Date.now()}`,
        rem.title || (isEn ? "Wird Reminder" : "تذكير وِرد"),
        rem.body || (isEn ? "You have a scheduled reminder." : "حان وقت تذكيرك المجدول.")
      );
      const nextReminders = (state.reminders || []).map((r) =>
        r.id === remId ? { ...r, lastFiredAt: new Date().toISOString() } : r
      );
      await writeState({ ...state, reminders: nextReminders });
    } else if (alarm.name.startsWith(CAT_ALARM_PREFIX)) {
      const key = alarm.name.slice(CAT_ALARM_PREFIX.length);
      const cfg = notifSettings.categories?.[key];
      if (!cfg || !cfg.enabled) return;
      const fallbackTitle = key === "dhikr"
        ? (isEn ? "Dhikr Reminder" : "تذكير الأذكار")
        : (isEn ? "Dua Reminder" : "تذكير الدعاء");
      const fallbackBody = key === "dhikr"
        ? (isEn ? "Time for your daily remembrance." : "حان وقت وردك من الذكر.")
        : (isEn ? "Take a quiet moment for a heartfelt dua." : "خصص لحظة لدعاء تحبه.");
      showLocalNotification(
        `wird_cat_${key}_${Date.now()}`,
        isEn ? fallbackTitle : (cfg.title || fallbackTitle),
        isEn ? fallbackBody : (cfg.body || fallbackBody)
      );
    }
  });
}

if (ext.notifications) {
  ext.notifications.onClicked.addListener(async () => {
    try {
      await ext.tabs.create({ url: ext.runtime.getURL("popup.html?mode=full") });
    } catch (_) {}
  });
}

ext.runtime.onMessage.addListener((msg, _sender, sendResponse) => {
  if (!msg || typeof msg !== "object") return false;
  if (msg.type === "WIRD_TEST_NOTIFICATION") {
    showLocalNotification(
      `wird_test_${Date.now()}`,
      msg.title || "تجربة إشعارات وِرد",
      msg.body || "تصل التذكيرات الآن محلياً دون إنترنت."
    );
    sendResponse({ ok: true });
    return true;
  }
  if (msg.type === "WIRD_SEND_REMINDER_NOW") {
    showLocalNotification(
      `wird_now_${Date.now()}`,
      msg.title || "تذكير",
      msg.body || ""
    );
    sendResponse({ ok: true });
    return true;
  }
  if (msg.type === "WIRD_SYNC_ALARMS") {
    syncAlarms().then(() => sendResponse({ ok: true }));
    return true;
  }
  return false;
});
