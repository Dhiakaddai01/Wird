// Primary swipe-deck screens: Home, Dhikr (Tasbih), Dua, Profile

import { icon, glyphIcon, starMedallion } from "./icons.js";
import { ENABLED_ROUTES, routeLabel, trLang } from "./i18n.js";
import {
  formatNumber,
  hijriTodayLabel,
  todayKey,
  formatIsoTime,
  stripArabicDiacritics,
  escapeHtml
} from "./formatting.js";
import { dhikrTotalSaved, dhikrTodaySaved, summarizeDuaReadings } from "./domain.js";

function divider() {
  return `<div class="islamic-divider">${starMedallion(12, "currentColor", true)}</div>`;
}

function sectionBanner({ img, eyebrow, title, subtitle, actionsHtml = "" }) {
  return `
    <div class="section-banner">
      <img class="section-banner-img" src="${escapeHtml(img)}" alt="${escapeHtml(title)}" loading="lazy" />
      <div class="section-banner-overlay"></div>
      <div class="section-banner-content">
        <div class="section-banner-head">
          <div class="flex-1">
            <div class="banner-eyebrow">${escapeHtml(eyebrow)}</div>
            <h2 class="banner-title">${escapeHtml(title)}</h2>
          </div>
          ${actionsHtml ? `<div class="row-gap">${actionsHtml}</div>` : ""}
        </div>
        ${subtitle ? `<p class="banner-subtitle">${escapeHtml(subtitle)}</p>` : ""}
      </div>
    </div>
  `;
}

function emptyState(iconName, title, subtitle) {
  return `
    <div class="empty-state">
      <div class="empty-state-icon">${icon(iconName, 26)}</div>
      <h3 class="empty-state-title">${escapeHtml(title)}</h3>
      <p class="empty-state-sub">${escapeHtml(subtitle)}</p>
    </div>
  `;
}

function resolveOrderedHomeRoutes(appState) {
  const prefs = appState.preferences;
  const selected = ENABLED_ROUTES.filter((r) => r.id !== "home" && r.id !== "settings" && prefs.homeSections.includes(r.id));
  if (prefs.homeSort === "manual") {
    const map = new Map(prefs.homeOrder.map((id, idx) => [id, idx]));
    return [...selected].sort((a, b) => (map.has(a.id) ? map.get(a.id) : 999) - (map.has(b.id) ? map.get(b.id) : 999));
  }
  return selected;
}

function homeRouteSummary(routeId, ctx) {
  const { appState, hadithCatalog, lang } = ctx;
  const isEn = lang === "en";
  switch (routeId) {
    case "dhikr":
      return isEn ? `${formatNumber(appState.dhikrCounters.length, lang)} dhikr counters` : `${formatNumber(appState.dhikrCounters.length, lang)} عدادات ذكر`;
    case "dua":
      return isEn ? `${formatNumber(appState.duaItems.length, lang)} saved duas` : `${formatNumber(appState.duaItems.length, lang)} دعاء مأثور`;
    case "challenges": {
      const cnt = appState.challenges.filter((c) => !c.paused).length;
      return isEn ? `${formatNumber(cnt, lang)} active challenges` : `${formatNumber(cnt, lang)} تحديات نشطة`;
    }
    case "quran-favorites":
      return isEn ? `${formatNumber(appState.quranFavorites.length, lang)} saved verses` : `${formatNumber(appState.quranFavorites.length, lang)} آيات محفوظة`;
    case "ideas":
      return isEn ? `${formatNumber(appState.ideaNotes.length, lang)} saved drafts` : `${formatNumber(appState.ideaNotes.length, lang)} مسودة محفوظة`;
    case "shares":
      return isEn ? `${formatNumber(appState.shares.length, lang)} saved shares` : `${formatNumber(appState.shares.length, lang)} مشاركات واردة`;
    case "hadiths": {
      const total = (hadithCatalog.categories || []).reduce((s, c) => s + (c.hadiths || []).length, 0) + appState.hadithsCustom.length;
      return isEn ? `${formatNumber(total, lang)} prophetic hadiths` : `${formatNumber(total, lang)} حديث نبوي`;
    }
    case "profile":
      return appState.profile.name || (isEn ? "Your profile & daily worship" : "ملفك وأورادك اليومية");
    default:
      return routeLabel(routeId, lang);
  }
}

// =========================================================================
// 1. HOME SCREEN (مساحة اليوم)
// =========================================================================
export function renderHomeScreen(ctx) {
  const { appState, lang, ui, thematicGroups, featuredVerse } = ctx;
  const isEn = lang === "en";
  const t = (ar, en) => trLang(lang, ar, en);
  const v = featuredVerse;
  const vId = `${v.surah}:${v.ayah}`;
  const favSet = new Set(appState.quranFavorites.map((f) => f.id));
  const isFav = favSet.has(vId);
  const surahDisplay = isEn && v.surahEn ? v.surahEn : v.surah;
  const catDisplay = isEn && v.categoryEn ? v.categoryEn : v.category;
  const refLabel = isEn
    ? `Surah ${surahDisplay} · Ayah ${formatNumber(v.ayah, lang)}${catDisplay ? ` · ${catDisplay}` : ""}`
    : `سورة ${surahDisplay} · آية ${formatNumber(v.ayah, lang)}${catDisplay ? ` · ${catDisplay}` : ""}`;

  const totalVerses = thematicGroups.reduce((s, g) => s + (g.verses || []).length, 0);
  const totalDhikr = dhikrTotalSaved(appState);
  const todayDhikr = dhikrTodaySaved(appState);
  const activeChallenges = appState.challenges.filter((c) => !c.paused).length;
  const orderedRoutes = resolveOrderedHomeRoutes(appState);

  let libraryBody = "";
  if (ui.libraryExpanded) {
    const q = stripArabicDiacritics(ui.libraryQuery || "");
    const searchBar = `
      <div class="field">
        <input class="field-input" type="search" data-input="library-query" value="${escapeHtml(ui.libraryQuery || "")}" placeholder="${escapeHtml(t("ابحث داخل الآيات أو السور...", "Search verses or surahs..."))}" />
      </div>
    `;
    const groupsHtml = thematicGroups.map((group) => {
      const catExpanded = ui.expandedCategories.has(group.category) || q.length > 0;
      const gLabel = isEn && group.categoryEn ? group.categoryEn : group.category;
      const matchingVerses = q
        ? (group.verses || []).filter((item) => {
            const hay = stripArabicDiacritics(`${item.text} ${item.surah} ${item.surahEn || ""} ${item.textEn || ""}`);
            return hay.includes(q);
          })
        : (group.verses || []);
      if (q && matchingVerses.length === 0) return "";
      const versesHtml = catExpanded
        ? matchingVerses.slice(0, ui.categoryLimits[group.category] || 40).map((item) => {
            const ref = `${item.surah}:${item.ayah}`;
            const fav = favSet.has(ref);
            const sName = isEn && item.surahEn ? item.surahEn : item.surah;
            return `
              <div class="verse-item-card">
                <div class="flex-1">
                  <div class="verse-item-arabic">﴿ ${escapeHtml(item.text)} ﴾</div>
                  ${isEn && item.textEn ? `<div class="verse-item-en">${escapeHtml(item.textEn)}</div>` : ""}
                  <div class="tiny-text accent-text" style="margin-top:4px;font-weight:600">
                    ${isEn ? `Surah ${escapeHtml(sName)} · Ayah ${formatNumber(item.ayah, lang)}` : `سورة ${escapeHtml(sName)} · آية ${formatNumber(item.ayah, lang)}`}
                  </div>
                </div>
                <button class="icon-btn ${fav ? "danger" : ""}" data-action="toggle-verse-fav" data-ref="${escapeHtml(ref)}" title="${escapeHtml(t("تبديل المفضلة", "Toggle favorite"))}">
                  ${icon(fav ? "heartFilled" : "heart", 20)}
                </button>
              </div>
            `;
          }).join("") +
          (matchingVerses.length > (ui.categoryLimits[group.category] || 40)
            ? `<button class="btn-soft" style="margin-inline-start:8px;align-self:flex-start" data-action="expand-cat-more" data-cat="${escapeHtml(group.category)}">${escapeHtml(t("عرض المزيد", "Show more"))} (${formatNumber(matchingVerses.length - (ui.categoryLimits[group.category] || 40), lang)})</button>`
            : "")
        : "";

      return `
        <div class="col-gap" style="gap:6px">
          <button class="topic-row ${catExpanded ? "expanded" : ""}" data-action="toggle-topic" data-cat="${escapeHtml(group.category)}">
            <span class="row-gap flex-1">
              <span class="gold-text">${glyphIcon(group.glyph, false, 19)}</span>
              <span class="bold" style="font-size:13.5px">${escapeHtml(gLabel)}</span>
              <span class="tiny-text muted">(${formatNumber(matchingVerses.length, lang)})</span>
            </span>
            <span class="muted">${icon(catExpanded ? "chevronUp" : "chevronDown", 18)}</span>
          </button>
          ${versesHtml}
        </div>
      `;
    }).join("");
    libraryBody = `<div class="col-gap">${searchBar}${groupsHtml || emptyState("mushaf", t("لا توجد آيات مطابقة", "No matching verses"), t("جرّب كلمة بحث أخرى.", "Try a different search keyword."))}</div>`;
  }

  return `
    <div class="screen-container">
      <!-- Illuminated Hero Verse Card -->
      <section class="hero-verse-card">
        <img class="hero-bg-img" src="assets/images/shah_mosque.jpg" alt="${escapeHtml(t("آية اليوم", "Verse of the Day"))}" />
        <div class="hero-overlay"></div>
        <svg class="hero-watermark left" viewBox="0 0 120 120" fill="none" aria-hidden="true">
          <rect x="24" y="24" width="72" height="72" stroke="currentColor" stroke-width="1.3" />
          <rect x="24" y="24" width="72" height="72" transform="rotate(45 60 60)" stroke="currentColor" stroke-width="1.3" />
        </svg>
        <svg class="hero-watermark right" viewBox="0 0 100 100" fill="none" aria-hidden="true">
          <rect x="22" y="22" width="56" height="56" stroke="currentColor" stroke-width="1.2" />
          <rect x="22" y="22" width="56" height="56" transform="rotate(45 50 50)" stroke="currentColor" stroke-width="1.2" />
        </svg>
        <div class="hero-content">
          <div class="hero-top-row">
            <span class="hijri-pill">${starMedallion(11, "#EAC87C", true)}<span>${escapeHtml(hijriTodayLabel(lang))}</span></span>
            <div class="row-gap" style="gap:6px">
              <button class="hero-icon-btn" data-action="copy-text" data-label="${escapeHtml(t("الآية", "Verse"))}" data-text="${escapeHtml(isEn && v.textEn ? `﴿ ${v.text} ﴾\n\n"${v.textEn}"\n[Surah ${surahDisplay}: ${v.ayah}]` : `﴿ ${v.text} ﴾\n[سورة ${v.surah}: ${v.ayah}]`)}" title="${escapeHtml(t("نسخ الآية", "Copy verse"))}">
                ${icon("copy", 17)}
              </button>
              <button class="hero-icon-btn" data-action="toggle-verse-fav" data-ref="${escapeHtml(vId)}" title="${escapeHtml(isFav ? t("إزالة من المفضلة", "Remove from favorites") : t("إضافة إلى المفضلة", "Add to favorites"))}">
                <span style="color:${isFav ? "#E49D8B" : "#EEF6F7"}">${icon(isFav ? "heartFilled" : "heart", 18)}</span>
              </button>
              <button class="hero-icon-btn" data-action="next-verse" title="${escapeHtml(t("آية أخرى", "Another verse"))}">
                <span style="color:#8ED9C1">${icon("refresh", 18)}</span>
              </button>
            </div>
          </div>
          <div>
            <p class="verse-arabic">﴿ ${escapeHtml(v.text)} ﴾</p>
            ${isEn && v.textEn ? `<p class="verse-english" style="margin-top:8px">“${escapeHtml(v.textEn)}”</p>` : ""}
          </div>
          <div class="verse-ref">${escapeHtml(refLabel)}</div>
          <div class="hero-credit">${escapeHtml(t("الصورة: Shah Mosque, Isfahan — Wikimedia Commons", "Photo: Shah Mosque, Isfahan — Wikimedia Commons"))}</div>
        </div>
      </section>

      <!-- Thematic Quran Verse Library -->
      <section class="glass-card">
        <button class="library-toggle" data-action="toggle-library">
          <span class="library-icon-box">${icon("mushaf", 21)}</span>
          <span class="flex-1">
            <span class="bold" style="display:block;font-size:15px">${escapeHtml(t("آيات القرآن حسب الموضوع", "Quran Verses by Topic"))}</span>
            <span class="small-text muted">${isEn ? `${formatNumber(thematicGroups.length, lang)} topics · ${formatNumber(totalVerses, lang)} verses` : `${formatNumber(thematicGroups.length, lang)} موضوعاً · ${formatNumber(totalVerses, lang)} آية`}</span>
          </span>
          <span class="muted">${icon(ui.libraryExpanded ? "chevronUp" : "chevronDown", 20)}</span>
        </button>
        ${libraryBody}
      </section>

      <!-- 2 Core Stat Tiles -->
      <div class="stats-grid-2">
        <button class="stat-tile clickable" data-action="nav" data-route="dhikr">
          <span class="stat-value">${escapeHtml(formatNumber(totalDhikr, lang))}</span>
          <span class="stat-label">${escapeHtml(todayDhikr > 0
            ? (isEn ? `Saved tasbih · Today ${formatNumber(todayDhikr, lang)}` : `تسبيحات محفوظة · اليوم ${formatNumber(todayDhikr, lang)}`)
            : t("مجموع التسبيحات المحفوظة", "Total saved tasbih"))}</span>
        </button>
        <button class="stat-tile gold clickable" data-action="nav" data-route="challenges">
          <span class="stat-value">${escapeHtml(formatNumber(activeChallenges, lang))}</span>
          <span class="stat-label">${escapeHtml(t("تحديات نشطة الآن", "Active challenges now"))}</span>
        </button>
      </div>

      ${divider()}

      <div class="row-between">
        <div class="row-gap">${starMedallion(13, "var(--gold)", true)}<span class="bold" style="font-size:15px">${escapeHtml(t("أقسامك السريعة", "Quick Sections"))}</span></div>
        <button class="btn-soft" data-action="nav" data-route="settings">${escapeHtml(t("تخصيص", "Customize"))}</button>
      </div>

      <div class="col-gap" style="gap:10px">
        ${orderedRoutes.map((r) => `
          <button class="shortcut-card" data-action="nav" data-route="${escapeHtml(r.id)}">
            <span class="shortcut-icon-box">${glyphIcon(r.glyph, false, 21)}</span>
            <span class="shortcut-body">
              <span class="shortcut-title" style="display:block">${escapeHtml(routeLabel(r.id, lang))}</span>
              <span class="shortcut-sub" style="display:block">${escapeHtml(homeRouteSummary(r.id, ctx))}</span>
            </span>
            <span class="gold-text">${icon("chevronLeft", 19)}</span>
          </button>
        `).join("")}
      </div>
    </div>
  `;
}

// =========================================================================
// 2. DHIKR SCREEN (المسبحة)
// =========================================================================
export function renderDhikrScreen(ctx) {
  const { appState, lang, ui } = ctx;
  const isEn = lang === "en";
  const t = (ar, en) => trLang(lang, ar, en);
  const counters = appState.dhikrCounters || [];
  const todayTotal = dhikrTodaySaved(appState);
  const allTotal = dhikrTotalSaved(appState);
  const active = counters.find((c) => c.id === ui.selectedCounterId)
    || counters.find((c) => c.count < Math.max(1, c.goal))
    || counters[0]
    || null;

  let medallionHtml = "";
  if (active) {
    const goal = Math.max(1, Number(active.goal) || 1);
    const count = Math.min(goal, Math.max(0, Number(active.count) || 0));
    const ratio = count / goal;
    const r = 84;
    const circ = 2 * Math.PI * r;
    const offset = circ * (1 - ratio);
    const done = count >= goal;
    medallionHtml = `
      <div class="tasbih-medallion-wrap">
        <button class="tasbih-medallion ${ui.tasbihPulse ? "pulse" : ""}" data-action="dhikr-tap" data-id="${escapeHtml(active.id)}" aria-label="${escapeHtml(active.name)}">
          <svg class="tasbih-ring-svg" viewBox="0 0 196 196" aria-hidden="true">
            <circle cx="98" cy="98" r="${r}" fill="none" stroke="var(--line)" stroke-width="8" />
            <circle cx="98" cy="98" r="${r}" fill="none" stroke="${done ? "var(--gold)" : "var(--accent-ink)"}" stroke-width="8" stroke-linecap="round" stroke-dasharray="${circ.toFixed(2)}" stroke-dashoffset="${offset.toFixed(2)}" style="transition:stroke-dashoffset 0.18s ease" />
            <rect x="40" y="40" width="116" height="116" transform="rotate(45 98 98)" fill="none" stroke="var(--gold)" stroke-width="0.7" opacity="0.16" />
          </svg>
          <span class="tasbih-center">
            <span class="tasbih-count">${escapeHtml(formatNumber(count, lang))}</span>
            <span class="tasbih-goal">/ ${escapeHtml(formatNumber(goal, lang))}${done ? ` ✓` : ""}</span>
            <span class="tasbih-name">${escapeHtml(active.name)}</span>
          </span>
        </button>
        <div class="row-gap">
          <button class="btn-soft" data-action="dhikr-delta" data-id="${escapeHtml(active.id)}" data-delta="-1">${icon("undo", 15)}<span>${escapeHtml(t("تراجع", "Undo"))}</span></button>
          <button class="btn-soft gold" data-action="dhikr-reset" data-id="${escapeHtml(active.id)}">${icon("refresh", 15)}<span>${escapeHtml(t("تصفير", "Reset"))}</span></button>
        </div>
      </div>
    `;
  }

  const listHtml = counters.length === 0
    ? emptyState("tasbih", t("لا توجد أذكار بعد", "No dhikr counters yet"), t("أضف أول تسبيح لمتابعة وردك اليومي.", "Add your first tasbih counter to track your daily remembrance."))
    : counters.map((c) => {
        const goal = Math.max(1, Number(c.goal) || 1);
        const pct = Math.min(100, Math.round((c.count / goal) * 100));
        const done = c.count >= goal;
        const selected = active?.id === c.id;
        const hasRem = (appState.reminders || []).some((r) => r.kind === "dhikr" && r.itemId === c.id && r.enabled);
        return `
          <div class="surface-card ${done ? "gold-border" : (selected ? "accent-border" : "")}" data-action="dhikr-card-tap" data-id="${escapeHtml(c.id)}" style="cursor:pointer">
            <div class="row-between">
              <div class="row-gap flex-1">
                ${starMedallion(13, done ? "var(--gold)" : (selected ? "var(--accent-ink)" : "var(--muted)"), done || selected)}
                <div class="flex-1">
                  <div class="bold" style="font-size:15px">${escapeHtml(c.name)}</div>
                  <div class="tiny-text muted">${isEn ? `Total: ${formatNumber(c.total, lang)} · Goal: ${formatNumber(goal, lang)}` : `الإجمالي: ${formatNumber(c.total, lang)} · الهدف: ${formatNumber(goal, lang)}`}</div>
                </div>
              </div>
              <div class="row-gap" style="gap:2px">
                <button class="icon-btn ${hasRem ? "gold" : ""}" data-action="open-reminder" data-kind="dhikr" data-id="${escapeHtml(c.id)}" title="${escapeHtml(t("تذكير", "Reminder"))}">${icon(hasRem ? "bellFilled" : "bell", 18)}</button>
                <button class="icon-btn" data-action="open-menu" data-type="counter" data-id="${escapeHtml(c.id)}" title="${escapeHtml(t("خيارات", "Options"))}">${icon("moreVert", 18)}</button>
              </div>
            </div>
            <div class="progress-track"><div class="progress-fill ${done ? "gold" : ""}" style="width:${pct}%"></div></div>
            <div class="row-between">
              <span class="badge ${done ? "gold" : "accent"}">${escapeHtml(formatNumber(c.count, lang))} / ${escapeHtml(formatNumber(goal, lang))}</span>
              <div class="row-gap" style="gap:6px">
                <button class="icon-btn" data-action="dhikr-delta" data-id="${escapeHtml(c.id)}" data-delta="-1" title="${escapeHtml(t("تراجع", "Undo"))}">${icon("minus", 17)}</button>
                <button class="btn-soft ${done ? "gold" : "accent"}" style="min-height:32px;padding:0 12px" data-action="dhikr-delta" data-id="${escapeHtml(c.id)}" data-delta="1">${icon("plus", 15)}<span>+١</span></button>
              </div>
            </div>
          </div>
        `;
      }).join("");

  return `
    <div class="screen-container">
      <div class="row-between">
        <div class="stats-grid-2 flex-1">
          <div class="stat-tile" style="padding:9px 12px">
            <span class="stat-label">${escapeHtml(t("اليوم", "Today"))}</span>
            <span class="stat-value" style="font-size:18px">${escapeHtml(formatNumber(todayTotal, lang))}</span>
          </div>
          <div class="stat-tile gold" style="padding:9px 12px">
            <span class="stat-label">${escapeHtml(t("الإجمالي", "Total"))}</span>
            <span class="stat-value" style="font-size:18px">${escapeHtml(formatNumber(allTotal, lang))}</span>
          </div>
        </div>
        <button class="btn-accent" data-action="open-dhikr-modal">${icon("plus", 16)}<span>${escapeHtml(t("إضافة", "Add"))}</span></button>
      </div>
      ${medallionHtml}
      ${divider()}
      <div class="col-gap">${listHtml}</div>
    </div>
  `;
}

// =========================================================================
// 3. DUA SCREEN (الأدعية)
// =========================================================================
export function renderDuaScreen(ctx) {
  const { appState, lang, ui } = ctx;
  const isEn = lang === "en";
  const t = (ar, en) => trLang(lang, ar, en);
  const summary = summarizeDuaReadings(appState.duaItems, appState.duaReadings, todayKey());
  const trackedMap = new Map(summary.tracked.map((x) => [x.id, x]));
  const favSet = new Set(appState.duaFavorites || []);
  const q = stripArabicDiacritics(ui.duaQuery || "");

  const filtered = (appState.duaItems || []).filter((item) => {
    const matchFilter = ui.duaFilter === "fav" ? favSet.has(item.id) : (ui.duaFilter === "important" ? item.important : true);
    const matchSearch = !q || stripArabicDiacritics(`${item.title} ${item.category} ${item.text} ${item.source}`).includes(q);
    return matchFilter && matchSearch;
  });

  const cardsHtml = filtered.length === 0
    ? emptyState("dua", t("لا توجد أدعية مطابقة", "No matching duas"), t("جرّب تغيير البحث أو أضف دعاءً جديداً.", "Try a different search or add a new dua."))
    : filtered.map((dua) => {
        const isFav = favSet.has(dua.id);
        const tracked = trackedMap.get(dua.id);
        const hasRem = (appState.reminders || []).some((r) => r.kind === "dua" && r.itemId === dua.id && r.enabled);
        return `
          <div class="surface-card ${dua.important ? "gold-border" : ""}">
            <div class="row-between" style="align-items:flex-start">
              <div class="flex-1">
                <div class="bold" style="font-size:15px">${escapeHtml(dua.title)}</div>
                <div class="tiny-text gold-text" style="font-weight:600">${escapeHtml(dua.category)} · ${escapeHtml(dua.source)}</div>
              </div>
              <div class="row-gap" style="gap:2px">
                <button class="icon-btn ${dua.important ? "gold" : ""}" data-action="dua-important" data-id="${escapeHtml(dua.id)}" title="${escapeHtml(t("تتبع الدعاء", "Track dua"))}">${icon(dua.important ? "starFilled" : "star", 18)}</button>
                <button class="icon-btn ${isFav ? "danger" : ""}" data-action="dua-fav" data-id="${escapeHtml(dua.id)}" title="${escapeHtml(t("المفضلة", "Favorite"))}">${icon(isFav ? "heartFilled" : "heart", 18)}</button>
                <button class="icon-btn" data-action="open-menu" data-type="dua" data-id="${escapeHtml(dua.id)}" title="${escapeHtml(t("خيارات", "Options"))}">${icon("moreVert", 18)}</button>
              </div>
            </div>
            <div class="quran-text">${escapeHtml(dua.text)}</div>
            ${tracked ? `
              <div class="badge ${tracked.readToday ? "accent" : "gold"}" style="align-self:flex-start;padding:5px 10px">
                ${isEn
                  ? `${tracked.readToday ? "Read today" : "Not read today"} · Present: ${formatNumber(tracked.presentDays, lang)} · Missed: ${formatNumber(tracked.missedDays, lang)}${tracked.lastReadAt ? ` · Last ${formatIsoTime(tracked.lastReadAt, lang)}` : ""}`
                  : `${tracked.readToday ? "قُرئ اليوم" : "لم يُقرأ اليوم"} · حضور: ${formatNumber(tracked.presentDays, lang)} · فوات: ${formatNumber(tracked.missedDays, lang)}${tracked.lastReadAt ? ` · آخر قراءة ${formatIsoTime(tracked.lastReadAt, lang)}` : ""}`
                }
              </div>
            ` : ""}
            <div class="row-between">
              <div class="row-gap" style="gap:6px">
                <button class="btn-accent" style="min-height:34px;padding:0 12px;font-size:12px" data-action="dua-read" data-id="${escapeHtml(dua.id)}">${icon("checkCircle", 15)}<span>${escapeHtml(t("قرأته الآن", "Mark read"))}</span></button>
                <button class="icon-btn ${hasRem ? "gold" : ""}" data-action="open-reminder" data-kind="dua" data-id="${escapeHtml(dua.id)}" title="${escapeHtml(t("تذكير", "Reminder"))}">${icon(hasRem ? "bellFilled" : "bell", 18)}</button>
                <button class="icon-btn" data-action="copy-text" data-label="${escapeHtml(dua.title)}" data-text="${escapeHtml(`${dua.title}\n${dua.text}\n[${dua.source}]`)}" title="${escapeHtml(t("نسخ", "Copy"))}">${icon("copy", 17)}</button>
              </div>
              <span class="tiny-text muted">${isEn ? `${formatNumber(dua.readCount || 0, lang)} reads` : `${formatNumber(dua.readCount || 0, lang)} قراءة`}</span>
            </div>
          </div>
        `;
      }).join("");

  return `
    <div class="screen-container">
      ${sectionBanner({
        img: "assets/images/section_dua_prayer.jpg",
        eyebrow: t("مناجاة وتضرع", "Supplication & Reflection"),
        title: t("الأدعية والأوراد", "Duas & Supplications"),
        subtitle: t("تتبع أدعيتك المهمة وسجل قراءتك اليومية وأضف تذكيرات مخصصة.", "Track your important duas, log daily readings, and set custom reminders."),
        actionsHtml: `<button class="btn-accent" data-action="open-dua-modal">${icon("plus", 16)}<span>${escapeHtml(t("إضافة", "Add"))}</span></button>`
      })}
      <div class="stats-grid-3">
        <div class="stat-tile"><span class="stat-value">${escapeHtml(formatNumber(appState.duaItems.length, lang))}</span><span class="stat-label">${escapeHtml(t("إجمالي الأدعية", "Total duas"))}</span></div>
        <div class="stat-tile gold"><span class="stat-value">${escapeHtml(formatNumber(summary.importantCount, lang))}</span><span class="stat-label">${escapeHtml(t("أدعية قريبة", "Tracked duas"))}</span></div>
        <div class="stat-tile"><span class="stat-value">${escapeHtml(formatNumber(summary.readsToday, lang))}</span><span class="stat-label">${escapeHtml(t("قراءات اليوم", "Read today"))}</span></div>
      </div>
      <div class="glass-card">
        <div class="field">
          <input class="field-input" type="search" data-input="dua-query" value="${escapeHtml(ui.duaQuery || "")}" placeholder="${escapeHtml(t("اكتب كلمة من الدعاء أو عنوانه...", "Search by title, text, or source..."))}" />
        </div>
        <div class="filter-wrap">
          <button class="chip ${ui.duaFilter === "all" ? "selected" : ""}" data-action="dua-filter" data-val="all">${escapeHtml(t("الكل", "All"))}</button>
          <button class="chip ${ui.duaFilter === "fav" ? "selected" : ""}" data-action="dua-filter" data-val="fav">${escapeHtml(t("المفضلة", "Favorites"))}</button>
          <button class="chip ${ui.duaFilter === "important" ? "selected" : ""}" data-action="dua-filter" data-val="important">${escapeHtml(t("الأدعية المتتبعة", "Tracked"))}</button>
        </div>
      </div>
      <div class="col-gap">${cardsHtml}</div>
    </div>
  `;
}

// =========================================================================
// 4. PROFILE SCREEN (بطاقة المسلم)
// =========================================================================
export function renderProfileScreen(ctx) {
  const { appState, lang } = ctx;
  const t = (ar, en) => trLang(lang, ar, en);
  const p = appState.profile || {};
  const totalDhikr = dhikrTotalSaved(appState);
  const activeChallenges = (appState.challenges || []).filter((c) => !c.paused).length;
  const letter = (p.name || "").trim().charAt(0) || t("م", "M");

  return `
    <div class="screen-container">
      ${sectionBanner({
        img: "assets/images/section_profile_courtyard.jpg",
        eyebrow: t("الهوية والمسيرة", "Identity & Journey"),
        title: t("بطاقة المسلم", "Muslim Card"),
        subtitle: t("بطاقتك الشخصية وأورادك اليومية في مكان واحد.", "Your personal card and daily worship summary in one place."),
        actionsHtml: `<button class="btn-soft" data-action="nav" data-route="settings">${icon("settings", 16)}<span>${escapeHtml(t("الإعدادات", "Settings"))}</span></button>`
      })}
      <section class="glass-card gold-border">
        <div class="row-gap" style="gap:14px">
          <div class="profile-avatar">
            ${p.photo && p.photo.startsWith("data:image/") ? `<img src="${escapeHtml(p.photo)}" alt="${escapeHtml(t("الصورة الشخصية", "Profile photo"))}" />` : escapeHtml(letter)}
          </div>
          <div class="flex-1">
            <div class="bold" style="font-size:18px">${escapeHtml(p.name || t("مسلم يطلب السكينة", "Seeking serenity"))}</div>
            ${p.title ? `<div class="tiny-text gold-text bold">${escapeHtml(p.title)}</div>` : ""}
            ${p.motto ? `<div class="accent-text" style="font-family:var(--font-quran);font-size:16px;margin-top:2px">«${escapeHtml(p.motto)}»</div>` : ""}
          </div>
        </div>
        ${p.about ? `<div class="small-text" style="color:var(--ink)">${escapeHtml(p.about)}</div>` : ""}
        <div class="row-wrap">
          <button class="btn-accent flex-1" data-action="open-profile-modal">${icon("qalam", 16)}<span>${escapeHtml(t("تعديل البطاقة", "Edit card"))}</span></button>
          <label class="btn-soft" style="cursor:pointer">
            ${icon("camera", 16)}<span>${escapeHtml(t("الصورة", "Photo"))}</span>
            <input type="file" accept="image/*" data-file="profile-photo" hidden />
          </label>
          ${p.photo ? `<button class="btn-soft danger" data-action="remove-profile-photo">${escapeHtml(t("حذف", "Remove"))}</button>` : ""}
        </div>
      </section>
      <div class="stats-grid-2">
        <div class="stat-tile"><span class="stat-value">${escapeHtml(formatNumber(totalDhikr, lang))}</span><span class="stat-label">${escapeHtml(t("التسبيحات", "Tasbih"))}</span></div>
        <div class="stat-tile gold"><span class="stat-value">${escapeHtml(formatNumber((appState.duaReadings || []).length, lang))}</span><span class="stat-label">${escapeHtml(t("قراءات الأدعية", "Dua reads"))}</span></div>
        <div class="stat-tile"><span class="stat-value">${escapeHtml(formatNumber((appState.quranFavorites || []).length, lang))}</span><span class="stat-label">${escapeHtml(t("الآيات المفضلة", "Saved verses"))}</span></div>
        <div class="stat-tile"><span class="stat-value">${escapeHtml(formatNumber(activeChallenges, lang))}</span><span class="stat-label">${escapeHtml(t("التحديات النشطة", "Active challenges"))}</span></div>
      </div>
    </div>
  `;
}
