// Wird Browser Extension — Main SPA Controller
// 100% offline MV3 compliant: zero inline handlers, zero network requests.

import { icon, glyphIcon, starMedallion } from "./icons.js";
import {
  ENABLED_ROUTES,
  PRIMARY_ROUTES,
  getRouteOrNull,
  routeLabel,
  routeDockLabel,
  trLang
} from "./i18n.js";
import {
  todayKey,
  todayHeaderLabel,
  currentAtmospherePeriod,
  safeHttpUrl,
  escapeHtml
} from "./formatting.js";
import {
  CHALLENGE_TEMPLATES,
  dhikrTotalSaved,
  pickVerse,
  findVerseByRef,
  toggleFavoriteVerse
} from "./domain.js";
import {
  getExt,
  defaultAppState,
  normalizeAppState,
  loadAppState,
  saveAppState,
  onExternalStateChange,
  notifyBackground,
  loadBundledJson,
  randomId,
  triggerFeedback
} from "./storage.js";
import {
  renderHomeScreen,
  renderDhikrScreen,
  renderDuaScreen,
  renderProfileScreen
} from "./screens-primary.js";
import {
  renderChallengesScreen,
  renderHadithsScreen,
  renderQuranFavoritesScreen,
  renderIdeasScreen,
  renderSharesScreen,
  renderSettingsScreen
} from "./screens-secondary.js";
import { renderModal } from "./dialogs.js";

// Detect extension view mode: popup | panel | full
const params = new URLSearchParams(window.location.search);
const VIEW_MODE = params.get("mode") === "panel"
  ? "panel"
  : params.get("mode") === "full"
    ? "full"
    : "popup";

const SYSTEM_DARK_MQ = window.matchMedia?.("(prefers-color-scheme: dark)") || null;

// Reactive controller state
const state = {
  appState: defaultAppState(),
  thematicGroups: [],
  hadithCatalog: { categories: [] },
  featuredVerse: pickVerse([]),
  route: "home",
  history: [],
  modal: null,
  toast: "",
  toastTimer: null,
  pulseTimer: null,
  noteSaveTimer: null,
  ui: {
    libraryExpanded: false,
    libraryQuery: "",
    expandedCategories: new Set(),
    categoryLimits: {},
    selectedCounterId: null,
    tasbihPulse: false,
    duaQuery: "",
    duaFilter: "all",
    challengeFilter: "all",
    hadithQuery: "",
    hadithOrigin: "all",
    hadithCategory: "all",
    hadithSort: "default",
    shareQuery: "",
    shareFilter: "all",
    settingsExpanded: {
      language: true,
      appearance: true,
      haptics: false,
      notifications: true,
      home: false,
      backup: true,
      version: true
    }
  }
};

function currentLang() {
  return state.appState.preferences?.language === "en" ? "en" : "ar";
}

function t(ar, en) {
  return trLang(currentLang(), ar, en);
}

function applyThemeAndAtmosphere() {
  const lang = currentLang();
  const prefs = state.appState.preferences || {};
  const prefTheme = prefs.theme || "dark";
  const isDark = prefTheme === "dark" || (prefTheme === "system" && (SYSTEM_DARK_MQ ? SYSTEM_DARK_MQ.matches : true));
  const atmo = currentAtmospherePeriod(lang);

  document.documentElement.lang = lang;
  document.documentElement.dir = lang === "en" ? "ltr" : "rtl";
  document.title = lang === "en" ? "Wird — وِرد" : "وِرد — Wird";

  const body = document.body;
  body.classList.remove("theme-dark", "theme-light", "atmo-dawn", "atmo-morning", "atmo-evening", "atmo-night", "mode-popup", "mode-panel", "mode-full");
  body.classList.add(isDark ? "theme-dark" : "theme-light");
  body.classList.add(`atmo-${atmo.key}`);
  body.classList.add(`mode-${VIEW_MODE}`);
}

function showToast(message) {
  state.toast = message;
  const root = document.getElementById("toast-root");
  if (!root) return;
  if (state.toastTimer) clearTimeout(state.toastTimer);
  root.innerHTML = `<div class="toast-pill">${starMedallion(11, "var(--gold)", true)}<span>${escapeHtml(message)}</span></div>`;
  state.toastTimer = setTimeout(() => {
    state.toast = "";
    if (root) root.innerHTML = "";
  }, 2600);
}

function feedback(pattern = "tap") {
  triggerFeedback(pattern, state.appState.preferences?.haptics !== false);
}

function persistState(updater) {
  const next = typeof updater === "function" ? updater(state.appState) : updater;
  state.appState = normalizeAppState(next);
  state.appState.dhikrArchivedTotal = Math.max(
    state.appState.dhikrArchivedTotal,
    dhikrTotalSaved(state.appState)
  );
  saveAppState(state.appState).catch(() => {});
}

function getContext() {
  return {
    appState: state.appState,
    lang: currentLang(),
    route: state.route,
    ui: state.ui,
    thematicGroups: state.thematicGroups,
    featuredVerse: state.featuredVerse,
    hadithCatalog: state.hadithCatalog,
    modal: state.modal
  };
}

function renderActiveScreen(ctx) {
  switch (ctx.route) {
    case "home": return renderHomeScreen(ctx);
    case "dhikr": return renderDhikrScreen(ctx);
    case "dua": return renderDuaScreen(ctx);
    case "challenges": return renderChallengesScreen(ctx);
    case "hadiths": return renderHadithsScreen(ctx);
    case "quran-favorites": return renderQuranFavoritesScreen(ctx);
    case "ideas": return renderIdeasScreen(ctx);
    case "shares": return renderSharesScreen(ctx);
    case "profile": return renderProfileScreen(ctx);
    case "settings": return renderSettingsScreen(ctx);
    default: return renderHomeScreen(ctx);
  }
}

function renderSidebar(ctx) {
  const { lang, route } = ctx;
  const items = ENABLED_ROUTES.filter((r) => r.id !== "settings");
  return `
    <aside class="sidebar" aria-label="${escapeHtml(t("التنقل", "Navigation"))}">
      <div class="sidebar-brand">
        <span class="brand-monogram">و</span>
        <div class="flex-1" style="min-width:0">
          <div class="brand-name">${escapeHtml(t("وِرد", "Wird"))}</div>
          <div class="tiny-text muted">${escapeHtml(t("سكينة يومية محلية", "Offline daily calm"))}</div>
        </div>
      </div>
      ${items.map((r) => `
        <button class="sidebar-nav-btn ${route === r.id ? "active" : ""}" data-action="nav" data-route="${escapeHtml(r.id)}">
          ${glyphIcon(r.glyph, route === r.id, 19)}
          <span>${escapeHtml(routeLabel(r.id, lang))}</span>
        </button>
      `).join("")}
      <div style="margin-top:auto;padding-top:10px;border-top:1px solid var(--line)">
        <button class="sidebar-nav-btn ${route === "settings" ? "active" : ""}" data-action="nav" data-route="settings">
          ${glyphIcon("settings-2", route === "settings", 19)}
          <span>${escapeHtml(t("الإعدادات", "Settings"))}</span>
        </button>
      </div>
    </aside>
  `;
}

function renderTopbar(ctx) {
  const { lang, route } = ctx;
  const atmo = currentAtmospherePeriod(lang);
  const isHome = route === "home";
  const ext = getExt();
  const canSidePanel = VIEW_MODE !== "panel" && Boolean(ext?.sidePanel?.open);

  const leftHtml = isHome
    ? `
      <button class="topbar-brand-pill" data-action="open-sections" title="${escapeHtml(t("كل الأقسام", "All Sections"))}">
        <span class="brand-monogram">و</span>
        <span class="brand-name">${escapeHtml(t("وِرد", "Wird"))}</span>
      </button>
    `
    : `
      <button class="glass-circle-btn" data-action="back" title="${escapeHtml(t("رجوع", "Back"))}">
        ${icon("chevronRight", 20)}
      </button>
    `;

  const eyebrow = `${atmo.label} · ${todayHeaderLabel(lang)}`;

  return `
    <header class="topbar">
      ${leftHtml}
      <div class="topbar-center">
        <span class="topbar-eyebrow">${starMedallion(9, "var(--gold)", true)}<span>${escapeHtml(eyebrow)}</span></span>
        <div class="topbar-title">${escapeHtml(routeLabel(route, lang))}</div>
      </div>
      <div class="topbar-actions">
        ${canSidePanel ? `<button class="glass-circle-btn sm" data-action="open-side-panel" title="${escapeHtml(t("فتح في اللوحة الجانبية", "Open in Side Panel"))}">${icon("panel", 16)}</button>` : ""}
        ${VIEW_MODE !== "full" ? `<button class="glass-circle-btn sm" data-action="open-full-tab" title="${escapeHtml(t("فتح في تبويب كامل", "Open in full tab"))}">${icon("expand", 16)}</button>` : ""}
        <button class="glass-circle-btn sm ${route === "settings" ? "active" : ""}" data-action="nav" data-route="settings" title="${escapeHtml(t("الإعدادات", "Settings"))}">
          ${icon(route === "settings" ? "settingsFilled" : "settings", 17)}
        </button>
      </div>
    </header>
  `;
}

function renderDock(ctx) {
  const { lang, route } = ctx;
  const tabHtml = (id, glyphName) => {
    const active = route === id;
    return `
      <button class="dock-tab ${active ? "active" : ""}" data-action="nav" data-route="${escapeHtml(id)}">
        ${glyphIcon(glyphName, active, 20)}
        <span>${escapeHtml(routeDockLabel(id, lang))}</span>
      </button>
    `;
  };
  return `
    <nav class="floating-dock-wrap" aria-label="${escapeHtml(t("شريط التنقل", "Primary Navigation"))}">
      <div class="floating-dock">
        ${tabHtml("home", "house")}
        ${tabHtml("dhikr", "circle-dot")}
        <div class="dock-orb-slot">
          <button class="dock-orb" data-action="open-sections" title="${escapeHtml(t("كل الأقسام", "All Sections"))}" aria-label="${escapeHtml(t("كل الأقسام", "All Sections"))}">
            ${icon("sections", 21)}
          </button>
        </div>
        ${tabHtml("dua", "heart-handshake")}
        ${tabHtml("profile", "id-card")}
      </div>
    </nav>
  `;
}

function renderModalRoot() {
  const modalRoot = document.getElementById("modal-root");
  const shell = document.getElementById("app-shell");
  if (!modalRoot) return;
  modalRoot.innerHTML = renderModal(getContext());
  if (shell) shell.classList.toggle("pushed-back", Boolean(state.modal));
}

function render(opts = {}) {
  applyThemeAndAtmosphere();
  const shell = document.getElementById("app-shell");
  if (!shell) return;

  // Preserve active search input focus/caret & scroll position when re-rendering
  const prevScrollEl = shell.querySelector(".main-scroll");
  const prevScrollTop = opts.resetScroll ? 0 : (prevScrollEl ? prevScrollEl.scrollTop : 0);
  const activeEl = document.activeElement;
  const activeDataInput = activeEl?.getAttribute?.("data-input") || null;
  const caretStart = typeof activeEl?.selectionStart === "number" ? activeEl.selectionStart : null;
  const caretEnd = typeof activeEl?.selectionEnd === "number" ? activeEl.selectionEnd : null;

  const ctx = getContext();
  shell.innerHTML = `
    ${renderSidebar(ctx)}
    <div class="main-column">
      ${renderTopbar(ctx)}
      <main class="main-scroll">
        ${renderActiveScreen(ctx)}
      </main>
    </div>
    ${renderDock(ctx)}
  `;

  const nextScrollEl = shell.querySelector(".main-scroll");
  if (nextScrollEl) nextScrollEl.scrollTop = prevScrollTop;

  if (activeDataInput) {
    const target = shell.querySelector(`[data-input="${CSS.escape(activeDataInput)}"]`);
    if (target) {
      target.focus({ preventScroll: true });
      if (caretStart !== null && typeof target.setSelectionRange === "function") {
        try {
          target.setSelectionRange(caretStart, caretEnd ?? caretStart);
        } catch (_) {}
      }
    }
  }

  renderModalRoot();
}

function navigateTo(routeId, pushHistory = true) {
  const resolved = getRouteOrNull(routeId);
  const target = resolved ? resolved.id : "home";
  state.modal = null;
  if (target !== state.route) {
    if (pushHistory && state.route) {
      if (PRIMARY_ROUTES.includes(target)) {
        state.history = [];
      } else {
        state.history.push(state.route);
        if (state.history.length > 20) state.history.shift();
      }
    }
    state.route = target;
    try {
      window.history.replaceState(null, "", `#${target}`);
    } catch (_) {}
  }
  render({ resetScroll: true });
}

function goBack() {
  state.modal = null;
  if (state.history.length > 0) {
    state.route = state.history.pop();
  } else {
    state.route = "home";
  }
  try {
    window.history.replaceState(null, "", `#${state.route}`);
  } catch (_) {}
  render({ resetScroll: true });
}

function copyToClipboard(text, label) {
  const value = String(text || "");
  if (!value) return;
  const done = () => showToast(label ? t(`تم نسخ ${label}`, `Copied ${label}`) : t("تم النسخ", "Copied"));
  if (navigator.clipboard?.writeText) {
    navigator.clipboard.writeText(value).then(done).catch(() => {
      fallbackCopy(value);
      done();
    });
  } else {
    fallbackCopy(value);
    done();
  }
}

function fallbackCopy(value) {
  const ta = document.createElement("textarea");
  ta.value = value;
  ta.style.position = "fixed";
  ta.style.opacity = "0";
  document.body.appendChild(ta);
  ta.select();
  try { document.execCommand("copy"); } catch (_) {}
  ta.remove();
}

function openReminderModal(kind, itemId) {
  let title = t("تذكير وِرد", "Wird Reminder");
  let body = "";
  if (kind === "dhikr") {
    const c = state.appState.dhikrCounters.find((x) => x.id === itemId);
    title = c ? `${t("تذكير:", "Reminder:")} ${c.name}` : t("تذكير ذكر", "Dhikr Reminder");
    body = c ? t(`الهدف اليومي: ${c.goal}`, `Daily goal: ${c.goal}`) : t("حان وقت الذكر.", "Time for dhikr.");
  } else if (kind === "dua") {
    const d = state.appState.duaItems.find((x) => x.id === itemId);
    title = d ? d.title : t("تذكير دعاء", "Dua Reminder");
    body = d ? d.text.slice(0, 120) : t("خصص لحظة للدعاء.", "Take a quiet moment for dua.");
  }
  state.modal = { type: "reminder", kind, itemId, title, body };
  renderModalRoot();
}

function applyDhikrDelta(id, delta) {
  const tk = todayKey();
  let completedGoal = false;
  let reachedName = "";
  persistState((app) => {
    const prevCounters = app.dhikrCounters || [];
    const dailyTotals = { ...(app.dhikrDailyTotals || {}) };
    let archived = Math.max(0, Number(app.dhikrArchivedTotal) || 0);
    const nextCounters = prevCounters.map((c) => {
      if (c.id !== id) return c;
      const goal = Math.max(1, Number(c.goal) || 1);
      if (delta > 0) {
        const nextCount = c.count + delta;
        const nextTotal = Math.max(0, Number(c.total) || 0) + delta;
        if (c.count < goal && nextCount >= goal) {
          completedGoal = true;
          reachedName = c.name;
        }
        dailyTotals[tk] = Math.max(0, Number(dailyTotals[tk]) || 0) + delta;
        archived += delta;
        return { ...c, count: nextCount, total: nextTotal, updatedAt: new Date().toISOString() };
      }
      if (c.count <= 0) return c;
      const dec = Math.min(c.count, Math.abs(delta));
      dailyTotals[tk] = Math.max(0, (Number(dailyTotals[tk]) || 0) - dec);
      return { ...c, count: c.count - dec, total: Math.max(0, (Number(c.total) || 0) - dec), updatedAt: new Date().toISOString() };
    });
    return {
      ...app,
      dhikrCounters: nextCounters,
      dhikrDailyTotals: dailyTotals,
      dhikrArchivedTotal: archived
    };
  });

  state.ui.selectedCounterId = id;
  if (delta > 0) {
    feedback(completedGoal ? "success" : "count");
    state.ui.tasbihPulse = true;
    if (state.pulseTimer) clearTimeout(state.pulseTimer);
    state.pulseTimer = setTimeout(() => {
      state.ui.tasbihPulse = false;
      const med = document.querySelector(".tasbih-medallion");
      if (med) med.classList.remove("pulse");
    }, 170);
    if (completedGoal) {
      showToast(t(`أتممت هدف «${reachedName}» — تقبل الله`, `Goal reached: ${reachedName}`));
    }
  } else {
    feedback("tap");
  }
  render();
}

function handleAction(btn) {
  const action = btn.getAttribute("data-action");
  if (!action) return;

  switch (action) {
    case "nav":
      feedback("tap");
      navigateTo(btn.getAttribute("data-route") || "home");
      return;

    case "back":
      feedback("tap");
      goBack();
      return;

    case "open-sections":
      feedback("tap");
      state.modal = { type: "sections" };
      renderModalRoot();
      return;

    case "open-full-tab": {
      const ext = getExt();
      const targetUrl = ext?.runtime?.getURL
        ? ext.runtime.getURL(`popup.html?mode=full#${state.route}`)
        : `${window.location.pathname}?mode=full#${state.route}`;
      if (ext?.tabs?.create) {
        ext.tabs.create({ url: targetUrl });
      } else {
        window.open(targetUrl, "_blank", "noopener,noreferrer");
      }
      return;
    }

    case "open-side-panel": {
      const ext = getExt();
      if (ext?.sidePanel?.open && ext?.windows?.getCurrent) {
        ext.windows.getCurrent((win) => {
          if (win?.id != null) {
            ext.sidePanel.open({ windowId: win.id }).catch(() => {});
          }
        });
      } else if (ext?.tabs?.create) {
        ext.tabs.create({ url: ext.runtime.getURL(`popup.html?mode=panel#${state.route}`) });
      }
      return;
    }

    case "close-modal":
      state.modal = null;
      renderModalRoot();
      return;

    case "close-modal-bg":
      // handled strictly in click delegation when event.target === btn
      state.modal = null;
      renderModalRoot();
      return;

    case "copy-text":
      feedback("tap");
      copyToClipboard(btn.getAttribute("data-text") || "", btn.getAttribute("data-label") || "");
      return;

    case "next-verse": {
      feedback("tap");
      const currentRef = `${state.featuredVerse.surah}:${state.featuredVerse.ayah}`;
      state.featuredVerse = pickVerse(state.thematicGroups, currentRef);
      render();
      return;
    }

    case "toggle-verse-fav": {
      const ref = btn.getAttribute("data-ref");
      if (!ref) return;
      let verse = state.featuredVerse && `${state.featuredVerse.surah}:${state.featuredVerse.ayah}` === ref
        ? state.featuredVerse
        : findVerseByRef(state.thematicGroups, ref);
      if (!verse) {
        const existingFav = state.appState.quranFavorites.find((f) => f.id === ref);
        if (existingFav) verse = existingFav;
      }
      if (!verse) return;
      const wasFav = state.appState.quranFavorites.some((f) => f.id === ref);
      persistState((app) => ({
        ...app,
        quranFavorites: toggleFavoriteVerse(app.quranFavorites || [], verse)
      }));
      feedback("favorite");
      showToast(wasFav ? t("أُزيلت الآية من المفضلة", "Removed from saved verses") : t("حُفظت الآية في المفضلة", "Verse saved to favorites"));
      render();
      return;
    }

    case "toggle-library":
      state.ui.libraryExpanded = !state.ui.libraryExpanded;
      render();
      return;

    case "toggle-topic": {
      const cat = btn.getAttribute("data-cat");
      if (!cat) return;
      if (state.ui.expandedCategories.has(cat)) state.ui.expandedCategories.delete(cat);
      else state.ui.expandedCategories.add(cat);
      render();
      return;
    }

    case "expand-cat-more": {
      const cat = btn.getAttribute("data-cat");
      if (!cat) return;
      state.ui.categoryLimits[cat] = (state.ui.categoryLimits[cat] || 40) + 40;
      render();
      return;
    }

    // ---- Dhikr ----
    case "dhikr-tap":
      applyDhikrDelta(btn.getAttribute("data-id"), 1);
      return;

    case "dhikr-card-tap": {
      const id = btn.getAttribute("data-id");
      state.ui.selectedCounterId = id;
      render();
      return;
    }

    case "dhikr-delta":
      applyDhikrDelta(btn.getAttribute("data-id"), Number(btn.getAttribute("data-delta")) || 1);
      return;

    case "dhikr-reset": {
      const id = btn.getAttribute("data-id");
      persistState((app) => ({
        ...app,
        dhikrCounters: app.dhikrCounters.map((c) => (c.id === id ? { ...c, count: 0, updatedAt: new Date().toISOString() } : c))
      }));
      state.modal = null;
      feedback("tap");
      showToast(t("تم تصفير الدورة الحالية", "Current round reset"));
      render();
      return;
    }

    case "dhikr-delete": {
      const id = btn.getAttribute("data-id");
      persistState((app) => ({
        ...app,
        dhikrCounters: app.dhikrCounters.filter((c) => c.id !== id),
        reminders: app.reminders.filter((r) => !(r.kind === "dhikr" && r.itemId === id))
      }));
      if (state.ui.selectedCounterId === id) state.ui.selectedCounterId = null;
      state.modal = null;
      showToast(t("تم حذف العداد مع حفظ الإجمالي", "Counter deleted (total kept)"));
      render();
      return;
    }

    case "open-dhikr-modal":
      state.modal = { type: "dhikr-edit", editId: null };
      renderModalRoot();
      return;

    case "menu-edit-dhikr":
      state.modal = { type: "dhikr-edit", editId: btn.getAttribute("data-id") };
      renderModalRoot();
      return;

    case "preset-goal": {
      const input = document.querySelector('#modal-root form[data-form="dhikr"] input[name="goal"]');
      if (input) input.value = btn.getAttribute("data-val") || "33";
      return;
    }

    // ---- Duas ----
    case "dua-filter":
      state.ui.duaFilter = btn.getAttribute("data-val") || "all";
      render();
      return;

    case "dua-fav": {
      const id = btn.getAttribute("data-id");
      const exists = state.appState.duaFavorites.includes(id);
      persistState((app) => ({
        ...app,
        duaFavorites: exists ? app.duaFavorites.filter((x) => x !== id) : [id, ...app.duaFavorites]
      }));
      feedback("favorite");
      render();
      return;
    }

    case "dua-important": {
      const id = btn.getAttribute("data-id");
      const tk = todayKey();
      persistState((app) => ({
        ...app,
        duaItems: app.duaItems.map((d) => {
          if (d.id !== id) return d;
          const nextImportant = !d.important;
          return {
            ...d,
            important: nextImportant,
            importantSince: nextImportant ? (d.importantSince || tk) : ""
          };
        })
      }));
      feedback("tap");
      render();
      return;
    }

    case "dua-read": {
      const id = btn.getAttribute("data-id");
      const nowIso = new Date().toISOString();
      const tk = todayKey();
      persistState((app) => ({
        ...app,
        duaItems: app.duaItems.map((d) => (d.id === id ? { ...d, readCount: (d.readCount || 0) + 1 } : d)),
        duaReadings: [{ id: randomId("read"), duaId: id, readAt: nowIso, day: tk }, ...(app.duaReadings || [])]
      }));
      feedback("success");
      showToast(t("سُجلت قراءة الدعاء اليوم", "Dua reading logged"));
      render();
      return;
    }

    case "dua-delete": {
      const id = btn.getAttribute("data-id");
      persistState((app) => ({
        ...app,
        duaItems: app.duaItems.filter((d) => d.id !== id),
        duaFavorites: app.duaFavorites.filter((x) => x !== id),
        duaReadings: app.duaReadings.filter((r) => r.duaId !== id),
        reminders: app.reminders.filter((r) => !(r.kind === "dua" && r.itemId === id))
      }));
      state.modal = null;
      showToast(t("تم حذف الدعاء", "Dua deleted"));
      render();
      return;
    }

    case "open-dua-modal":
      state.modal = { type: "dua-edit", editId: null };
      renderModalRoot();
      return;

    case "menu-edit-dua":
      state.modal = { type: "dua-edit", editId: btn.getAttribute("data-id") };
      renderModalRoot();
      return;

    // ---- Challenges ----
    case "challenge-filter":
      state.ui.challengeFilter = btn.getAttribute("data-val") || "all";
      render();
      return;

    case "challenge-toggle": {
      const id = btn.getAttribute("data-id");
      const tk = todayKey();
      persistState((app) => ({
        ...app,
        challenges: app.challenges.map((c) => {
          if (c.id !== id) return c;
          const dates = Array.isArray(c.dates) ? [...c.dates] : [];
          const grace = (c.graceDates || []).filter((d) => d !== tk);
          const perPeriod = Math.max(1, Number(c.targetPerPeriod) || 1);
          const todayCount = dates.filter((d) => d === tk).length;
          if (c.frequency === "count" || todayCount < perPeriod) {
            dates.push(tk);
          } else {
            const idx = dates.lastIndexOf(tk);
            if (idx >= 0) dates.splice(idx, 1);
          }
          return { ...c, dates, graceDates: grace };
        })
      }));
      feedback("success");
      render();
      return;
    }

    case "challenge-grace": {
      const id = btn.getAttribute("data-id");
      const tk = todayKey();
      let added = false;
      persistState((app) => ({
        ...app,
        challenges: app.challenges.map((c) => {
          if (c.id !== id) return c;
          const grace = new Set(c.graceDates || []);
          if (grace.has(tk)) {
            grace.delete(tk);
            added = false;
          } else {
            grace.add(tk);
            added = true;
          }
          return { ...c, graceDates: [...grace] };
        })
      }));
      state.modal = null;
      feedback("tap");
      showToast(added ? t("تم تسجيل يوم عذر يحفظ السلسلة", "Rest day saved (streak protected)") : t("أُلغي يوم العذر", "Rest day removed"));
      render();
      return;
    }

    case "challenge-undo": {
      const id = btn.getAttribute("data-id");
      const tk = todayKey();
      persistState((app) => ({
        ...app,
        challenges: app.challenges.map((c) => {
          if (c.id !== id) return c;
          const dates = [...(c.dates || [])];
          const idx = dates.lastIndexOf(tk);
          if (idx >= 0) dates.splice(idx, 1);
          return { ...c, dates };
        })
      }));
      state.modal = null;
      showToast(t("تم التراجع عن آخر تسجيل اليوم", "Undid today's log"));
      render();
      return;
    }

    case "challenge-pause": {
      const id = btn.getAttribute("data-id");
      persistState((app) => ({
        ...app,
        challenges: app.challenges.map((c) => (c.id === id ? { ...c, paused: !c.paused } : c))
      }));
      state.modal = null;
      feedback("tap");
      render();
      return;
    }

    case "challenge-delete": {
      const id = btn.getAttribute("data-id");
      persistState((app) => ({
        ...app,
        challenges: app.challenges.filter((c) => c.id !== id)
      }));
      state.modal = null;
      showToast(t("تم حذف التحدي", "Challenge deleted"));
      render();
      return;
    }

    case "open-challenge-modal":
      state.modal = { type: "challenge-edit", editId: null };
      renderModalRoot();
      return;

    case "menu-edit-challenge":
      state.modal = { type: "challenge-edit", editId: btn.getAttribute("data-id") };
      renderModalRoot();
      return;

    case "open-templates-modal":
      state.modal = { type: "templates" };
      renderModalRoot();
      return;

    case "add-template": {
      const tplId = btn.getAttribute("data-id");
      const tpl = CHALLENGE_TEMPLATES.find((x) => x.id === tplId);
      if (!tpl) return;
      const isEn = currentLang() === "en";
      const item = {
        id: randomId("chl"),
        title: isEn && tpl.titleEn ? tpl.titleEn : tpl.title,
        category: tpl.category,
        frequency: tpl.frequency,
        duration: tpl.duration,
        targetPerPeriod: tpl.targetPerPeriod,
        scheduledDays: [...(tpl.scheduledDays || [1, 2, 3, 4, 5, 6, 7])],
        note: isEn && tpl.noteEn ? tpl.noteEn : (tpl.note || ""),
        startDate: todayKey(),
        dates: [],
        graceDates: [],
        paused: false
      };
      persistState((app) => ({ ...app, challenges: [item, ...(app.challenges || [])] }));
      state.modal = null;
      feedback("success");
      showToast(t("تمت إضافة التحدي بنجاح", "Challenge added"));
      render();
      return;
    }

    // ---- Hadiths ----
    case "hadith-origin":
      state.ui.hadithOrigin = btn.getAttribute("data-val") || "all";
      render();
      return;

    case "hadith-cat":
      state.ui.hadithCategory = btn.getAttribute("data-val") || "all";
      render();
      return;

    case "hadith-fav": {
      const id = btn.getAttribute("data-id");
      const exists = state.appState.hadithFavorites.includes(id);
      persistState((app) => ({
        ...app,
        hadithFavorites: exists ? app.hadithFavorites.filter((x) => x !== id) : [id, ...app.hadithFavorites]
      }));
      feedback("favorite");
      render();
      return;
    }

    case "hadith-delete": {
      const id = btn.getAttribute("data-id");
      persistState((app) => ({
        ...app,
        hadithsCustom: app.hadithsCustom.filter((h) => h.id !== id),
        hadithFavorites: app.hadithFavorites.filter((x) => x !== id)
      }));
      state.modal = null;
      showToast(t("تم حذف الحديث", "Hadith deleted"));
      render();
      return;
    }

    case "open-hadith-modal":
      state.modal = { type: "hadith-edit", editId: null };
      renderModalRoot();
      return;

    case "menu-edit-hadith":
      state.modal = { type: "hadith-edit", editId: btn.getAttribute("data-id") };
      renderModalRoot();
      return;

    // ---- Quran Favorites ----
    case "fav-layout": {
      const val = btn.getAttribute("data-val") === "list" ? "list" : "grid";
      persistState((app) => ({ ...app, preferences: { ...app.preferences, favoriteVerseLayout: val } }));
      render();
      return;
    }

    // ---- Ideas ----
    case "note-pin": {
      const id = btn.getAttribute("data-id");
      persistState((app) => ({
        ...app,
        ideaNotes: app.ideaNotes.map((n) => (n.id === id ? { ...n, pinned: !n.pinned, updatedAt: new Date().toISOString() } : n))
      }));
      state.modal = null;
      feedback("tap");
      render();
      return;
    }

    case "note-delete": {
      const id = btn.getAttribute("data-id");
      persistState((app) => ({
        ...app,
        ideaNotes: app.ideaNotes.filter((n) => n.id !== id)
      }));
      state.modal = null;
      showToast(t("تم حذف المسودة", "Note deleted"));
      render();
      return;
    }

    case "open-idea-modal":
      state.modal = { type: "idea-add" };
      renderModalRoot();
      return;

    // ---- Shares ----
    case "share-filter":
      state.ui.shareFilter = btn.getAttribute("data-val") || "all";
      render();
      return;

    case "share-delete": {
      const id = btn.getAttribute("data-id");
      persistState((app) => ({
        ...app,
        shares: app.shares.filter((s) => s.id !== id)
      }));
      showToast(t("تم حذف المشاركة", "Share deleted"));
      render();
      return;
    }

    case "share-route": {
      const id = btn.getAttribute("data-id");
      const dest = btn.getAttribute("data-dest");
      const share = state.appState.shares.find((s) => s.id === id);
      if (!share || !["ideas", "dua", "dhikr"].includes(dest)) return;
      const nowIso = new Date().toISOString();
      persistState((app) => {
        const nextShares = app.shares.map((s) => (s.id === id ? { ...s, savedTo: dest } : s));
        if (dest === "ideas") {
          return {
            ...app,
            shares: nextShares,
            ideaNotes: [{
              id: randomId("idea"),
              title: share.title || t("فكرة من مشاركة", "Shared idea"),
              body: share.text || share.url || "",
              pinned: false,
              updatedAt: nowIso
            }, ...app.ideaNotes]
          };
        }
        if (dest === "dua") {
          return {
            ...app,
            shares: nextShares,
            duaItems: [{
              id: randomId("dua"),
              title: share.title || t("دعاء من مشاركة", "Shared dua"),
              category: t("مشاركاتي", "Shares"),
              text: share.text || share.url || "",
              source: share.url || t("مشاركة محفوظة", "Saved share"),
              important: false,
              importantSince: "",
              readCount: 0
            }, ...app.duaItems]
          };
        }
        return {
          ...app,
          shares: nextShares,
          dhikrCounters: [{
            id: randomId("dhikr"),
            name: (share.text || share.title || t("ذكر جديد", "New dhikr")).slice(0, 80),
            count: 0,
            goal: 33,
            total: 0,
            updatedAt: nowIso
          }, ...app.dhikrCounters]
        };
      });
      feedback("success");
      const destName = dest === "ideas" ? t("مسودة الأفكار", "Ideas") : (dest === "dua" ? t("الأدعية", "Duas") : t("المسبحة", "Tasbih"));
      showToast(t(`تم التوجيه إلى ${destName}`, `Routed to ${destName}`));
      render();
      return;
    }

    case "open-share-modal":
      state.modal = { type: "share-add" };
      renderModalRoot();
      return;

    // ---- Profile ----
    case "open-profile-modal":
      state.modal = { type: "profile-edit" };
      renderModalRoot();
      return;

    case "remove-profile-photo":
      persistState((app) => ({ ...app, profile: { ...app.profile, photo: "" } }));
      showToast(t("تم حذف الصورة الشخصية", "Profile photo removed"));
      render();
      return;

    // ---- Menus & Reminders ----
    case "open-menu":
      state.modal = {
        type: "menu",
        itemType: btn.getAttribute("data-type"),
        itemId: btn.getAttribute("data-id")
      };
      renderModalRoot();
      return;

    case "open-reminder":
      openReminderModal(btn.getAttribute("data-kind"), btn.getAttribute("data-id"));
      return;

    case "disable-reminder": {
      const kind = btn.getAttribute("data-kind");
      const itemId = btn.getAttribute("data-id");
      persistState((app) => ({
        ...app,
        reminders: app.reminders.filter((r) => !(r.kind === kind && r.itemId === itemId))
      }));
      notifyBackground({ type: "WIRD_SYNC_ALARMS" });
      state.modal = null;
      showToast(t("تم إيقاف التذكير", "Reminder turned off"));
      render();
      return;
    }

    // ---- Settings ----
    case "settings-toggle": {
      const key = btn.getAttribute("data-key");
      if (!key) return;
      state.ui.settingsExpanded[key] = !state.ui.settingsExpanded[key];
      render();
      return;
    }

    case "settings-expand-all":
      Object.keys(state.ui.settingsExpanded).forEach((k) => { state.ui.settingsExpanded[k] = true; });
      render();
      return;

    case "settings-collapse-all":
      Object.keys(state.ui.settingsExpanded).forEach((k) => { state.ui.settingsExpanded[k] = false; });
      render();
      return;

    case "set-lang": {
      const nextLang = btn.getAttribute("data-val") === "en" ? "en" : "ar";
      persistState((app) => ({ ...app, preferences: { ...app.preferences, language: nextLang } }));
      feedback("tap");
      render();
      return;
    }

    case "set-theme": {
      const val = btn.getAttribute("data-val");
      const nextTheme = val === "light" || val === "system" ? val : "dark";
      persistState((app) => ({ ...app, preferences: { ...app.preferences, theme: nextTheme } }));
      feedback("tap");
      render();
      return;
    }

    case "toggle-haptics":
      persistState((app) => ({ ...app, preferences: { ...app.preferences, haptics: !app.preferences.haptics } }));
      feedback("tap");
      render();
      return;

    case "toggle-notif-enabled":
      persistState((app) => ({
        ...app,
        preferences: {
          ...app.preferences,
          notificationSettings: {
            ...app.preferences.notificationSettings,
            enabled: !app.preferences.notificationSettings.enabled
          }
        }
      }));
      notifyBackground({ type: "WIRD_SYNC_ALARMS" });
      render();
      return;

    case "toggle-cat-repeat": {
      const cat = btn.getAttribute("data-cat");
      if (cat !== "dhikr" && cat !== "dua") return;
      persistState((app) => {
        const cats = { ...app.preferences.notificationSettings.categories };
        cats[cat] = { ...cats[cat], repeatEnabled: !cats[cat].repeatEnabled };
        return {
          ...app,
          preferences: {
            ...app.preferences,
            notificationSettings: { ...app.preferences.notificationSettings, categories: cats }
          }
        };
      });
      notifyBackground({ type: "WIRD_SYNC_ALARMS" });
      render();
      return;
    }

    case "test-notification":
      notifyBackground({
        type: "WIRD_TEST_NOTIFICATION",
        title: t("تجربة إشعارات وِرد", "Wird Test Notification"),
        body: t("تصل التذكيرات الآن محلياً دون إنترنت.", "Local offline reminders are working.")
      });
      showToast(t("أُرسل إشعار تجريبي", "Test notification sent"));
      return;

    case "toggle-home-sec": {
      const secId = btn.getAttribute("data-id");
      if (!secId) return;
      persistState((app) => {
        const cur = new Set(app.preferences.homeSections || []);
        if (cur.has(secId)) {
          if (cur.size > 1) cur.delete(secId);
        } else {
          cur.add(secId);
        }
        return { ...app, preferences: { ...app.preferences, homeSections: [...cur] } };
      });
      render();
      return;
    }

    case "move-home-sec": {
      const secId = btn.getAttribute("data-id");
      const dir = Number(btn.getAttribute("data-dir")) || 0;
      if (!secId || !dir) return;
      persistState((app) => {
        const eligible = ENABLED_ROUTES.filter((r) => r.id !== "home" && r.id !== "settings").map((r) => r.id);
        const sel = eligible.filter((id) => app.preferences.homeSections.includes(id));
        const ordered = [
          ...app.preferences.homeOrder.filter((id) => sel.includes(id)),
          ...sel.filter((id) => !app.preferences.homeOrder.includes(id))
        ];
        const idx = ordered.indexOf(secId);
        const nextIdx = idx + dir;
        if (idx < 0 || nextIdx < 0 || nextIdx >= ordered.length) return app;
        const copy = [...ordered];
        const [moved] = copy.splice(idx, 1);
        copy.splice(nextIdx, 0, moved);
        return { ...app, preferences: { ...app.preferences, homeSort: "manual", homeOrder: copy } };
      });
      render();
      return;
    }

    case "export-backup": {
      const json = JSON.stringify(state.appState, null, 2);
      const blob = new Blob([json], { type: "application/json" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `wird-backup-${todayKey()}.json`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
      showToast(t("تم تصدير النسخة الاحتياطية", "Backup exported"));
      return;
    }

    default:
      return;
  }
}

function handleFormSubmit(form) {
  const formType = form.getAttribute("data-form");
  const fd = new FormData(form);
  const str = (k) => String(fd.get(k) || "").trim();

  if (formType === "dhikr") {
    const editId = str("editId");
    const name = str("name");
    const goal = Math.min(10000, Math.max(1, Number(fd.get("goal")) || 33));
    if (!name) return;
    persistState((app) => {
      if (editId) {
        return {
          ...app,
          dhikrCounters: app.dhikrCounters.map((c) => (c.id === editId ? { ...c, name, goal, updatedAt: new Date().toISOString() } : c))
        };
      }
      const next = { id: randomId("dhikr"), name, count: 0, goal, total: 0, updatedAt: new Date().toISOString() };
      state.ui.selectedCounterId = next.id;
      return { ...app, dhikrCounters: [next, ...app.dhikrCounters] };
    });
    state.modal = null;
    feedback("success");
    showToast(editId ? t("تم تحديث الذكر", "Dhikr updated") : t("تمت إضافة الذكر", "Dhikr added"));
    render();
    return;
  }

  if (formType === "dua") {
    const editId = str("editId");
    const title = str("title");
    const category = str("category") || t("دعاء", "Dua");
    const text = str("text");
    const source = str("source") || t("دعاء مأثور", "Authenticated dua");
    if (!title || !text) return;
    persistState((app) => {
      if (editId) {
        return {
          ...app,
          duaItems: app.duaItems.map((d) => (d.id === editId ? { ...d, title, category, text, source } : d))
        };
      }
      const next = { id: randomId("dua"), title, category, text, source, important: false, importantSince: "", readCount: 0 };
      return { ...app, duaItems: [next, ...app.duaItems] };
    });
    state.modal = null;
    feedback("success");
    showToast(editId ? t("تم تحديث الدعاء", "Dua updated") : t("تمت إضافة الدعاء", "Dua added"));
    render();
    return;
  }

  if (formType === "challenge") {
    const editId = str("editId");
    const title = str("title");
    const category = str("category") || "dhikr";
    const frequency = str("frequency") || "daily";
    const duration = Math.min(365, Math.max(1, Number(fd.get("duration")) || 30));
    const targetPerPeriod = Math.min(50, Math.max(1, Number(fd.get("targetPerPeriod")) || 1));
    const note = str("note");
    const days = [...form.querySelectorAll('input[name="days"]:checked')].map((el) => Number(el.value)).filter((n) => n >= 1 && n <= 7);
    const scheduledDays = days.length > 0 ? days : [1, 2, 3, 4, 5, 6, 7];
    if (!title) return;
    persistState((app) => {
      if (editId) {
        return {
          ...app,
          challenges: app.challenges.map((c) => (c.id === editId ? { ...c, title, category, frequency, duration, targetPerPeriod, scheduledDays, note } : c))
        };
      }
      const next = {
        id: randomId("chl"),
        title,
        category,
        frequency,
        duration,
        targetPerPeriod,
        scheduledDays,
        note,
        startDate: todayKey(),
        dates: [],
        graceDates: [],
        paused: false
      };
      return { ...app, challenges: [next, ...app.challenges] };
    });
    state.modal = null;
    feedback("success");
    showToast(editId ? t("تم تحديث التحدي", "Challenge updated") : t("تمت إضافة التحدي", "Challenge added"));
    render();
    return;
  }

  if (formType === "idea") {
    const title = str("title");
    const body = str("body");
    if (!title) return;
    persistState((app) => ({
      ...app,
      ideaNotes: [{ id: randomId("idea"), title, body, pinned: false, updatedAt: new Date().toISOString() }, ...app.ideaNotes]
    }));
    state.modal = null;
    feedback("success");
    showToast(t("تم حفظ المسودة", "Note saved"));
    render();
    return;
  }

  if (formType === "hadith") {
    const editId = str("editId");
    const text = str("text");
    const category = str("category") || t("الأحاديث المضافة", "Added Hadiths");
    const narrator = str("narrator");
    const grade = str("grade") || t("صحيح", "Sahih");
    const sourcesRaw = str("sources");
    const sources = sourcesRaw
      ? sourcesRaw.split("\n").map((line) => line.trim()).filter(Boolean).map((line) => {
          const parts = line.split(/[·\-–]/);
          return { collection: (parts[0] || "").trim(), number: (parts[1] || "").trim() };
        })
      : [];
    if (!text) return;
    persistState((app) => {
      if (editId) {
        return {
          ...app,
          hadithsCustom: app.hadithsCustom.map((h) => (h.id === editId ? { ...h, text, category, narrator, grade, sources } : h))
        };
      }
      const next = { id: randomId("hadith"), category, text, narrator, sources, grade };
      return { ...app, hadithsCustom: [next, ...app.hadithsCustom] };
    });
    state.modal = null;
    feedback("success");
    showToast(editId ? t("تم تحديث الحديث", "Hadith updated") : t("تمت إضافة الحديث", "Hadith added"));
    render();
    return;
  }

  if (formType === "share") {
    const rawText = str("text");
    const rawTitle = str("title");
    if (!rawText) return;
    const urlMatch = safeHttpUrl(rawText) || (rawText.match(/https?:\/\/\S+/i)?.[0] ? safeHttpUrl(rawText.match(/https?:\/\/\S+/i)[0]) : "");
    persistState((app) => ({
      ...app,
      shares: [{
        id: randomId("share"),
        title: rawTitle || (urlMatch ? t("رابط محفوظ", "Saved link") : rawText.slice(0, 80)),
        text: rawText,
        url: urlMatch,
        receivedAt: new Date().toISOString(),
        savedTo: "shares",
        attachments: []
      }, ...app.shares]
    }));
    state.modal = null;
    feedback("success");
    showToast(t("تم حفظ المشاركة", "Share saved"));
    render();
    return;
  }

  if (formType === "profile") {
    persistState((app) => ({
      ...app,
      profile: {
        ...app.profile,
        name: str("name"),
        title: str("title"),
        motto: str("motto"),
        about: str("about")
      }
    }));
    state.modal = null;
    feedback("success");
    showToast(t("تم حفظ بطاقة المسلم", "Profile card saved"));
    render();
    return;
  }

  if (formType === "reminder") {
    const kind = str("kind");
    const itemId = str("itemId");
    const title = str("title");
    const body = str("body");
    const mode = str("mode");
    const minutes = Math.min(1440, Math.max(1, Number(fd.get("minutes")) || 30));
    const customTime = str("customTime") || "08:30";

    if (mode === "now") {
      notifyBackground({ type: "WIRD_SEND_REMINDER_NOW", title, body });
      state.modal = null;
      showToast(t("أُرسل التذكير الآن", "Reminder sent now"));
      renderModalRoot();
      return;
    }

    let triggerDate = new Date(Date.now() + minutes * 60000);
    let repeatMinutes = 0;
    if (mode === "custom") {
      const [hh, mm] = customTime.split(":").map(Number);
      const next = new Date();
      next.setHours(Number.isFinite(hh) ? hh : 8, Number.isFinite(mm) ? mm : 30, 0, 0);
      if (next.getTime() <= Date.now()) next.setDate(next.getDate() + 1);
      triggerDate = next;
      repeatMinutes = 1440;
    }

    const rem = {
      id: randomId("rem"),
      kind,
      itemId,
      title,
      body,
      enabled: true,
      mode,
      triggerAt: triggerDate.toISOString(),
      repeatMinutes
    };

    persistState((app) => ({
      ...app,
      reminders: [rem, ...(app.reminders || []).filter((r) => !(r.kind === kind && r.itemId === itemId))]
    }));
    notifyBackground({ type: "WIRD_SYNC_ALARMS" });
    state.modal = null;
    feedback("success");
    showToast(t("تم ضبط التذكير المحلي", "Local reminder saved"));
    render();
  }
}

function handleProfilePhotoFile(file) {
  if (!file || !file.type.startsWith("image/")) return;
  const reader = new FileReader();
  reader.onload = () => {
    const img = new Image();
    img.onload = () => {
      const maxDim = 640;
      let { width, height } = img;
      if (width > maxDim || height > maxDim) {
        const scale = Math.min(maxDim / width, maxDim / height);
        width = Math.max(1, Math.round(width * scale));
        height = Math.max(1, Math.round(height * scale));
      }
      const canvas = document.createElement("canvas");
      canvas.width = width;
      canvas.height = height;
      const ctx = canvas.getContext("2d");
      if (!ctx) return;
      ctx.drawImage(img, 0, 0, width, height);
      const dataUrl = canvas.toDataURL("image/jpeg", 0.84);
      persistState((app) => ({ ...app, profile: { ...app.profile, photo: dataUrl } }));
      feedback("success");
      showToast(t("تم تحديث الصورة الشخصية", "Profile photo updated"));
      render();
    };
    img.src = String(reader.result || "");
  };
  reader.readAsDataURL(file);
}

function handleImportBackupFile(file) {
  if (!file) return;
  const reader = new FileReader();
  reader.onload = () => {
    try {
      const parsed = JSON.parse(String(reader.result || ""));
      if (!parsed || typeof parsed !== "object") throw new Error("Invalid backup");
      persistState(parsed);
      notifyBackground({ type: "WIRD_SYNC_ALARMS" });
      feedback("success");
      showToast(t("تم استيراد النسخة الاحتياطية بنجاح", "Backup imported successfully"));
      render({ resetScroll: true });
    } catch (_) {
      showToast(t("ملف النسخة غير صالح", "Invalid backup JSON file"));
    }
  };
  reader.readAsText(file);
}

function bindGlobalListeners() {
  document.addEventListener("click", (e) => {
    const target = e.target;
    if (!(target instanceof Element)) return;

    // Close modal only when clicking the backdrop itself
    if (target.getAttribute("data-action") === "close-modal-bg") {
      state.modal = null;
      renderModalRoot();
      return;
    }

    const btn = target.closest("[data-action]");
    if (!btn) return;
    if (btn.getAttribute("data-action") === "close-modal-bg") return;
    if (btn.tagName === "A") return;
    handleAction(btn);
  });

  document.addEventListener("input", (e) => {
    const target = e.target;
    if (!(target instanceof Element)) return;

    // Inline editing of Idea notes without losing focus / re-rendering DOM
    const noteField = target.getAttribute("data-note-field");
    if (noteField === "title" || noteField === "body") {
      const id = target.getAttribute("data-id");
      const val = target.value;
      const nowIso = new Date().toISOString();
      state.appState = {
        ...state.appState,
        ideaNotes: state.appState.ideaNotes.map((n) => (n.id === id ? { ...n, [noteField]: val, updatedAt: nowIso } : n))
      };
      if (state.noteSaveTimer) clearTimeout(state.noteSaveTimer);
      state.noteSaveTimer = setTimeout(() => {
        saveAppState(state.appState).catch(() => {});
      }, 280);
      return;
    }

    const inputType = target.getAttribute("data-input");
    if (!inputType) return;
    if (inputType === "library-query") {
      state.ui.libraryQuery = target.value;
      render();
    } else if (inputType === "dua-query") {
      state.ui.duaQuery = target.value;
      render();
    } else if (inputType === "hadith-query") {
      state.ui.hadithQuery = target.value;
      render();
    } else if (inputType === "share-query") {
      state.ui.shareQuery = target.value;
      render();
    }
  });

  document.addEventListener("change", (e) => {
    const target = e.target;
    if (!(target instanceof Element)) return;

    // Instant visual toggle for weekday chips in challenge modal
    if (target.matches('input[type="checkbox"][name="days"]')) {
      const label = target.closest("label.chip");
      if (label) label.classList.toggle("selected", target.checked);
      return;
    }

    const selectType = target.getAttribute("data-select");
    if (selectType === "hadith-sort") {
      state.ui.hadithSort = target.value;
      render();
      return;
    }
    if (selectType === "cat-interval") {
      const cat = target.getAttribute("data-cat");
      const minutes = Math.max(30, Number(target.value) || 240);
      if (cat === "dhikr" || cat === "dua") {
        persistState((app) => {
          const cats = { ...app.preferences.notificationSettings.categories };
          cats[cat] = { ...cats[cat], intervalMinutes: minutes };
          return {
            ...app,
            preferences: {
              ...app.preferences,
              notificationSettings: { ...app.preferences.notificationSettings, categories: cats }
            }
          };
        });
        notifyBackground({ type: "WIRD_SYNC_ALARMS" });
      }
      return;
    }

    const fileType = target.getAttribute("data-file");
    if (fileType === "profile-photo") {
      handleProfilePhotoFile(target.files?.[0]);
      target.value = "";
    } else if (fileType === "import-backup") {
      handleImportBackupFile(target.files?.[0]);
      target.value = "";
    }
  });

  document.addEventListener("submit", (e) => {
    const form = e.target;
    if (!(form instanceof HTMLFormElement)) return;
    if (!form.hasAttribute("data-form")) return;
    e.preventDefault();
    handleFormSubmit(form);
  });

  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && state.modal) {
      state.modal = null;
      renderModalRoot();
    }
  });

  if (SYSTEM_DARK_MQ?.addEventListener) {
    SYSTEM_DARK_MQ.addEventListener("change", () => {
      if (state.appState.preferences?.theme === "system") applyThemeAndAtmosphere();
    });
  }
}

async function init() {
  applyThemeAndAtmosphere();

  const initialHash = window.location.hash.replace(/^#/, "").trim();
  const matchedRoute = getRouteOrNull(initialHash);
  if (matchedRoute) state.route = matchedRoute.id;

  const [loadedState, thematicJson, hadithJson] = await Promise.all([
    loadAppState(),
    loadBundledJson("assets/data/thematic_verses.json", []),
    loadBundledJson("assets/data/hadiths.json", { categories: [] })
  ]);

  state.appState = loadedState;
  state.appState.dhikrArchivedTotal = Math.max(
    state.appState.dhikrArchivedTotal,
    dhikrTotalSaved(state.appState)
  );
  state.thematicGroups = Array.isArray(thematicJson) ? thematicJson : (thematicJson?.groups || []);
  state.hadithCatalog = hadithJson && Array.isArray(hadithJson.categories) ? hadithJson : { categories: [] };
  state.featuredVerse = pickVerse(state.thematicGroups);

  onExternalStateChange((nextState) => {
    const prevSharesLen = state.appState.shares.length;
    state.appState = nextState;
    render();
    if (nextState.shares.length > prevSharesLen) {
      showToast(t("وصلت مشاركة جديدة إلى مشاركاتي", "New item saved to My Shares"));
    }
  });

  bindGlobalListeners();
  render({ resetScroll: true });
}

init();
