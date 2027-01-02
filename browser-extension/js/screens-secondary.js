// Secondary screens: Challenges, Hadiths, Saved Verses, Ideas, Shares, Settings

import { icon } from "./icons.js";
import { ENABLED_ROUTES, SOURCE_REPO, routeLabel, trLang } from "./i18n.js";
import {
  formatNumber,
  todayKey,
  formatIsoDateShort,
  formatIsoDateTime,
  stripArabicDiacritics,
  escapeHtml,
  safeHttpUrl
} from "./formatting.js";
import {
  computeChallengeProgress,
  challengeCategoryLabel,
  challengeFrequencyLabel,
  formatScheduledDaysLabel,
  dhikrTotalSaved
} from "./domain.js";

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

// =========================================================================
// 5. CHALLENGES SCREEN (التحديات)
// =========================================================================
export function renderChallengesScreen(ctx) {
  const { appState, lang, ui } = ctx;
  const isEn = lang === "en";
  const t = (ar, en) => trLang(lang, ar, en);
  const tk = todayKey();
  const challenges = appState.challenges || [];
  const progMap = new Map(challenges.map((c) => [c.id, computeChallengeProgress(c, tk, lang)]));

  const activeList = challenges.filter((c) => !c.paused);
  const dueRemaining = activeList.filter((c) => {
    const p = progMap.get(c.id);
    return p && p.isDueToday && !p.doneToday && !p.graceToday && !p.isCompleted;
  }).length;
  const doneToday = activeList.filter((c) => progMap.get(c.id)?.doneToday).length;
  const avgConsistency = activeList.length
    ? Math.round(activeList.reduce((s, c) => s + (progMap.get(c.id)?.consistencyPercent || 0), 0) / activeList.length)
    : 0;

  const filters = [
    ["all", t("الكل", "All")],
    ["due", t("المطلوبة اليوم", "Due today")],
    ["done", t("المنجزة اليوم", "Done today")],
    ["grace", t("أيام عذر", "Rest/Excuse")],
    ["completed", t("مكتملة", "Completed")],
    ["paused", t("متوقفة", "Paused")]
  ];

  const filtered = challenges.filter((c) => {
    const p = progMap.get(c.id);
    switch (ui.challengeFilter) {
      case "due": return !c.paused && p.isDueToday && !p.doneToday && !p.graceToday && !p.isCompleted;
      case "done": return !c.paused && p.doneToday;
      case "grace": return p.graceToday || (c.graceDates || []).length > 0;
      case "completed": return p.isCompleted;
      case "paused": return c.paused;
      default: return true;
    }
  }).sort((a, b) => {
    const rank = (item) => {
      const p = progMap.get(item.id);
      if (item.paused) return 4;
      if (p.isCompleted) return 3;
      if (p.doneToday) return 2;
      if (p.graceToday || !p.isDueToday) return 1;
      return 0;
    };
    return rank(a) - rank(b);
  });

  const listHtml = filtered.length === 0
    ? emptyState(
        "flag",
        challenges.length === 0 ? t("لا توجد تحديات حالية", "No challenges yet") : t("لا توجد تحديات مطابقة", "No matching challenges"),
        challenges.length === 0
          ? t("اختر قالباً إسلامياً واقعياً أو أضف تحدياً مخصصاً لأيام أسبوعك.", "Pick a realistic template or create a custom challenge for your week.")
          : t("بدّل التصفية لعرض بقية التحديات.", "Switch filters to view your other challenges.")
      )
    : filtered.map((item) => {
        const p = progMap.get(item.id);
        const catLabel = challengeCategoryLabel(item.category, lang);
        const schedLabel = item.frequency === "daily" ? formatScheduledDaysLabel(item.scheduledDays, lang) : challengeFrequencyLabel(item.frequency, lang);
        const pct = Math.round(p.fraction * 100);
        return `
          <div class="surface-card ${p.isCompleted || p.graceToday ? "gold-border" : (p.doneToday ? "accent-border" : "")}" style="${item.paused ? "opacity:0.72" : ""}">
            <div class="row-between" style="align-items:flex-start">
              <div class="flex-1">
                <div class="bold" style="font-size:15px">${escapeHtml(item.title)}</div>
                <div class="row-wrap" style="gap:5px;margin-top:4px">
                  <span class="badge gold">${escapeHtml(catLabel)}</span>
                  <span class="badge">${escapeHtml(schedLabel)}</span>
                  ${item.paused ? `<span class="badge danger">${escapeHtml(t("متوقف", "Paused"))}</span>` : ""}
                  ${p.graceToday ? `<span class="badge gold">${escapeHtml(t("يوم عذر", "Rest day"))}</span>` : ""}
                </div>
              </div>
              <button class="icon-btn" data-action="open-menu" data-type="challenge" data-id="${escapeHtml(item.id)}" title="${escapeHtml(t("خيارات", "Options"))}">${icon("moreVert", 18)}</button>
            </div>
            ${item.note ? `<div class="tiny-text muted">${escapeHtml(item.note)}</div>` : ""}
            <div class="day-dots-row">
              ${p.lastSevenDays.map((d) => `<span class="day-dot ${d.done ? "done" : ""} ${d.isGrace ? "grace" : ""} ${!d.isScheduled ? "unscheduled" : ""} ${d.isToday ? "today" : ""}" title="${escapeHtml(d.dateKey)}">${escapeHtml(d.label)}</span>`).join("")}
            </div>
            <div class="progress-track"><div class="progress-fill ${p.isCompleted ? "gold" : ""}" style="width:${pct}%"></div></div>
            <div class="row-between small-text muted">
              <span>${escapeHtml(formatNumber(p.doneCount, lang))} / ${escapeHtml(formatNumber(p.goalCount, lang))} (${escapeHtml(formatNumber(pct, lang))}%)</span>
              <span class="row-gap" style="gap:8px">
                <span class="gold-text bold">${icon("flame", 13)} ${escapeHtml(formatNumber(p.currentStreak, lang))}</span>
                <span>${escapeHtml(formatNumber(p.consistencyPercent, lang))}%</span>
              </span>
            </div>
            ${!item.paused ? `
              <div class="row-wrap" style="gap:6px">
                <button class="btn-accent flex-1" style="min-height:36px" data-action="challenge-toggle" data-id="${escapeHtml(item.id)}">
                  ${icon(p.doneToday ? "checkCircle" : "check", 15)}
                  <span>${escapeHtml(item.frequency === "count" ? t("تسجيل +١", "Log +1") : (p.targetPerPeriod > 1 ? `${t("تسجيل", "Log")} (${formatNumber(p.todayCount, lang)}/${formatNumber(p.targetPerPeriod, lang)})` : (p.doneToday ? t("مُنجز اليوم", "Done today") : t("أنجزت اليوم", "Complete today"))))}</span>
                </button>
                <button class="btn-soft ${p.graceToday ? "gold" : ""}" style="min-height:36px" data-action="challenge-grace" data-id="${escapeHtml(item.id)}" title="${escapeHtml(t("يوم راحة / عذر يحفظ السلسلة", "Rest/excuse day preserves streak"))}">
                  ${icon("shield", 15)}<span>${escapeHtml(t("عذر", "Rest"))}</span>
                </button>
              </div>
            ` : `
              <button class="btn-soft" data-action="challenge-pause" data-id="${escapeHtml(item.id)}">${icon("play", 15)}<span>${escapeHtml(t("استئناف التحدي", "Resume challenge"))}</span></button>
            `}
          </div>
        `;
      }).join("");

  return `
    <div class="screen-container">
      ${sectionBanner({
        img: "assets/images/section_challenge_rug.jpg",
        eyebrow: t("تدرج واقعي وثبات", "Realistic Consistency"),
        title: t("التحديات اليومية", "Daily Challenges"),
        subtitle: t("جدول أيامك بواقعية، واحمِ سلسلتك بأيام الراحة أو العذر، وتابع نسبة التزامك الحقيقية.", "Schedule realistic days, protect your streak with grace days, and track genuine consistency."),
        actionsHtml: `
          <button class="btn-soft" data-action="open-templates-modal">${icon("sparkles", 15)}<span>${escapeHtml(t("قوالب", "Templates"))}</span></button>
          <button class="btn-accent" data-action="open-challenge-modal">${icon("plus", 16)}<span>${escapeHtml(t("إضافة", "Add"))}</span></button>
        `
      })}
      <div class="stats-grid-3">
        <div class="stat-tile"><span class="stat-value">${escapeHtml(formatNumber(dueRemaining, lang))}</span><span class="stat-label">${escapeHtml(t("متبقٍ اليوم", "Due today"))}</span></div>
        <div class="stat-tile"><span class="stat-value">${escapeHtml(formatNumber(doneToday, lang))}</span><span class="stat-label">${escapeHtml(t("منجزة اليوم", "Done today"))}</span></div>
        <div class="stat-tile gold"><span class="stat-value">${escapeHtml(formatNumber(avgConsistency, lang))}%</span><span class="stat-label">${escapeHtml(t("نسبة الالتزام", "Consistency"))}</span></div>
      </div>
      <div class="filter-row">
        ${filters.map(([id, label]) => `<button class="chip ${ui.challengeFilter === id ? "selected" : ""}" data-action="challenge-filter" data-val="${id}">${escapeHtml(label)}</button>`).join("")}
      </div>
      <div class="col-gap">${listHtml}</div>
    </div>
  `;
}

// =========================================================================
// 6. HADITHS SCREEN (الأحاديث النبوية)
// =========================================================================
export function renderHadithsScreen(ctx) {
  const { appState, hadithCatalog, lang, ui } = ctx;
  const isEn = lang === "en";
  const t = (ar, en) => trLang(lang, ar, en);
  const favSet = new Set(appState.hadithFavorites || []);

  const allEntries = [];
  for (const cat of hadithCatalog.categories || []) {
    for (const h of cat.hadiths || []) {
      allEntries.push({
        item: h,
        categoryTitle: cat.title,
        categoryTitleEn: cat.titleEn || h.categoryEn || "",
        isCustom: false
      });
    }
  }
  for (const h of appState.hadithsCustom || []) {
    allEntries.push({
      item: h,
      categoryTitle: h.category || "الأحاديث المضافة",
      categoryTitleEn: h.categoryEn || "Added Hadiths",
      isCustom: true
    });
  }

  const categories = [...new Set(allEntries.map((e) => e.categoryTitle))];
  const q = stripArabicDiacritics(ui.hadithQuery || "");
  let filtered = allEntries.filter((e) => {
    const h = e.item;
    if (ui.hadithOrigin === "fav" && !favSet.has(h.id)) return false;
    if (ui.hadithOrigin === "custom" && !e.isCustom) return false;
    if (ui.hadithOrigin === "bundled" && e.isCustom) return false;
    if (ui.hadithCategory !== "all" && e.categoryTitle !== ui.hadithCategory) return false;
    if (!q) return true;
    const srcText = (h.sources || []).map((s) => `${s.collection} ${s.collectionEn || ""} ${s.number}`).join(" ");
    const hay = stripArabicDiacritics(`${h.text} ${h.textEn || ""} ${h.narrator} ${h.narratorEn || ""} ${h.grade} ${h.gradeEn || ""} ${e.categoryTitle} ${e.categoryTitleEn} ${srcText}`);
    return hay.includes(q);
  });

  if (ui.hadithSort === "shortest") filtered.sort((a, b) => a.item.text.length - b.item.text.length);
  else if (ui.hadithSort === "longest") filtered.sort((a, b) => b.item.text.length - a.item.text.length);
  else if (ui.hadithSort === "narrator") filtered.sort((a, b) => (a.item.narrator || "").localeCompare(b.item.narrator || ""));

  const cardsHtml = filtered.length === 0
    ? emptyState("mushaf", t("لا توجد أحاديث مطابقة", "No matching hadiths"), t("جرّب تغيير البحث أو إزالة الفلاتر.", "Try a different search or clear filters."))
    : filtered.map((e) => {
        const h = e.item;
        const isFav = favSet.has(h.id);
        const catDisp = isEn && e.categoryTitleEn ? e.categoryTitleEn : e.categoryTitle;
        const narrDisp = isEn && h.narratorEn ? h.narratorEn : h.narrator;
        const gradeDisp = isEn && h.gradeEn ? h.gradeEn : h.grade;
        const srcDisp = (h.sources || []).map((s) => {
          const c = isEn && s.collectionEn ? s.collectionEn : s.collection;
          return s.number ? `${c} (${formatNumber(s.number, lang)})` : c;
        }).filter(Boolean).join(" · ");
        const copyVal = isEn && h.textEn
          ? `${h.text}\n\n"${h.textEn}"\n${narrDisp ? `Narrator: ${narrDisp}\n` : ""}${srcDisp}`
          : `${h.text}\n${narrDisp ? `الراوي: ${narrDisp}\n` : ""}${srcDisp}`;

        return `
          <div class="surface-card ${isFav ? "gold-border" : ""}">
            <div class="row-between">
              <div class="row-wrap" style="gap:5px">
                <span class="badge gold">${escapeHtml(catDisp)}</span>
                ${gradeDisp ? `<span class="badge accent">${escapeHtml(gradeDisp)}</span>` : ""}
                ${e.isCustom ? `<span class="badge">${escapeHtml(t("مضاف", "Custom"))}</span>` : ""}
              </div>
              <div class="row-gap" style="gap:2px">
                <button class="icon-btn ${isFav ? "danger" : ""}" data-action="hadith-fav" data-id="${escapeHtml(h.id)}" title="${escapeHtml(t("المفضلة", "Favorite"))}">${icon(isFav ? "heartFilled" : "heart", 18)}</button>
                <button class="icon-btn" data-action="copy-text" data-label="${escapeHtml(t("حديث", "Hadith"))}" data-text="${escapeHtml(copyVal)}" title="${escapeHtml(t("نسخ", "Copy"))}">${icon("copy", 17)}</button>
                ${e.isCustom ? `<button class="icon-btn" data-action="open-menu" data-type="hadith" data-id="${escapeHtml(h.id)}" title="${escapeHtml(t("خيارات", "Options"))}">${icon("moreVert", 18)}</button>` : ""}
              </div>
            </div>
            <div class="quran-text" style="font-size:18.5px">${escapeHtml(h.text)}</div>
            ${isEn && h.textEn ? `<div class="english-sub">“${escapeHtml(h.textEn)}”</div>` : ""}
            <div class="row-between tiny-text muted" style="flex-wrap:wrap;gap:4px">
              <span>${narrDisp ? escapeHtml(isEn ? `Narrator: ${narrDisp}` : `الراوي: ${narrDisp}`) : ""}</span>
              <span class="accent-text">${escapeHtml(srcDisp)}</span>
            </div>
          </div>
        `;
      }).join("");

  return `
    <div class="screen-container">
      <div class="section-header">
        <div>
          <div class="section-header-eyebrow">${escapeHtml(t("مكتبة السنة الهادئة", "Calm Sunnah Library"))}</div>
          <h2 class="section-header-title">${escapeHtml(t("الأحاديث النبوية", "Prophetic Hadiths"))} (${escapeHtml(formatNumber(allEntries.length, lang))})</h2>
        </div>
        <button class="btn-accent" data-action="open-hadith-modal">${icon("plus", 16)}<span>${escapeHtml(t("إضافة حديث", "Add hadith"))}</span></button>
      </div>
      <div class="glass-card">
        <div class="field">
          <input class="field-input" type="search" data-input="hadith-query" value="${escapeHtml(ui.hadithQuery || "")}" placeholder="${escapeHtml(t("بحث يتجاهل التشكيل في النص أو الراوي أو المصدر...", "Search text, narrator, or source (diacritic-insensitive)..."))}"/>
        </div>
        <div class="filter-row">
          ${[
            ["all", t("الكل", "All")],
            ["fav", t("المفضلة", "Favorites")],
            ["bundled", t("المأثورة", "Bundled")],
            ["custom", t("المضافة", "Added")]
          ].map(([id, label]) => `<button class="chip ${ui.hadithOrigin === id ? "selected" : ""}" data-action="hadith-origin" data-val="${id}">${escapeHtml(label)}</button>`).join("")}
        </div>
        <div class="filter-row">
          <button class="chip gold ${ui.hadithCategory === "all" ? "selected" : ""}" data-action="hadith-cat" data-val="all">${escapeHtml(t("كل الأبواب", "All topics"))}</button>
          ${categories.map((c) => {
            const sample = allEntries.find((e) => e.categoryTitle === c);
            const disp = isEn && sample?.categoryTitleEn ? sample.categoryTitleEn : c;
            return `<button class="chip gold ${ui.hadithCategory === c ? "selected" : ""}" data-action="hadith-cat" data-val="${escapeHtml(c)}">${escapeHtml(disp)}</button>`;
          }).join("")}
        </div>
        <div class="row-between">
          <span class="tiny-text muted">${isEn ? `${formatNumber(filtered.length, lang)} results` : `${formatNumber(filtered.length, lang)} نتيجة`}</span>
          <select class="field-select" data-select="hadith-sort" style="width:auto;min-width:128px;padding:6px 10px;font-size:12px">
            <option value="default" ${ui.hadithSort === "default" ? "selected" : ""}>${escapeHtml(t("الترتيب الافتراضي", "Default order"))}</option>
            <option value="shortest" ${ui.hadithSort === "shortest" ? "selected" : ""}>${escapeHtml(t("الأقصر أولاً", "Shortest first"))}</option>
            <option value="longest" ${ui.hadithSort === "longest" ? "selected" : ""}>${escapeHtml(t("الأطول أولاً", "Longest first"))}</option>
            <option value="narrator" ${ui.hadithSort === "narrator" ? "selected" : ""}>${escapeHtml(t("حسب الراوي", "By narrator"))}</option>
          </select>
        </div>
      </div>
      <div class="col-gap">${cardsHtml}</div>
    </div>
  `;
}

// =========================================================================
// 7. QURAN FAVORITES SCREEN (الآيات المفضلة)
// =========================================================================
export function renderQuranFavoritesScreen(ctx) {
  const { appState, thematicGroups, lang } = ctx;
  const isEn = lang === "en";
  const t = (ar, en) => trLang(lang, ar, en);
  const favorites = appState.quranFavorites || [];
  const layout = appState.preferences.favoriteVerseLayout || "grid";

  const lookup = new Map();
  for (const g of thematicGroups || []) {
    for (const v of g.verses || []) {
      lookup.set(`${v.surah}:${v.ayah}`, v);
      if (v.surahNumber > 0) lookup.set(`${v.surahNumber}:${v.ayah}`, v);
    }
  }

  const contentHtml = favorites.length === 0
    ? emptyState("bookmark", t("لا توجد آيات محفوظة بعد", "No saved verses yet"), t("اضغط على أيقونة القلب في آية اليوم أو مكتبة الآيات لحفظها هنا.", "Tap the heart icon on the Verse of the Day or topic library to save verses here."))
    : `<div class="${layout === "grid" ? "cards-grid-2" : "col-gap"}">
        ${favorites.map((fav) => {
          const fb = lookup.get(fav.id) || (fav.surahNumber > 0 ? lookup.get(`${fav.surahNumber}:${fav.ayah}`) : null);
          const textEn = fav.textEn || fb?.textEn || "";
          const surahEn = fav.surahEn || fb?.surahEn || "";
          const catEn = fav.categoryEn || fb?.categoryEn || "";
          const surahDisp = isEn && surahEn ? surahEn : fav.surah;
          const catDisp = isEn && catEn ? catEn : fav.category;
          const refText = isEn ? `Surah ${surahDisp} · Ayah ${formatNumber(fav.ayah, lang)}` : `سورة ${surahDisp} · آية ${formatNumber(fav.ayah, lang)}`;
          const shareVal = isEn && textEn
            ? `﴿ ${fav.text} ﴾\n\n"${textEn}"\n[Surah ${surahDisp}: ${fav.ayah}]`
            : `﴿ ${fav.text} ﴾\n[سورة ${fav.surah}: ${fav.ayah}]`;
          return `
            <div class="surface-card" style="justify-content:space-between">
              <div class="col-gap" style="gap:6px">
                ${catDisp ? `<span class="tiny-text gold-text bold">${escapeHtml(catDisp)}</span>` : ""}
                <div class="quran-text" style="font-size:${layout === "grid" ? "16.5px" : "19px"}">﴿ ${escapeHtml(fav.text)} ﴾</div>
                ${isEn && textEn ? `<div class="english-sub" style="font-size:12px">“${escapeHtml(textEn)}”</div>` : ""}
              </div>
              <div class="row-between" style="padding-top:6px;border-top:1px solid var(--line)">
                <span class="tiny-text accent-text bold">${escapeHtml(refText)}</span>
                <div class="row-gap" style="gap:2px">
                  <button class="icon-btn" data-action="copy-text" data-label="${escapeHtml(t("آية", "Verse"))}" data-text="${escapeHtml(shareVal)}" title="${escapeHtml(t("نسخ", "Copy"))}">${icon("copy", 16)}</button>
                  <button class="icon-btn danger" data-action="toggle-verse-fav" data-ref="${escapeHtml(fav.id)}" title="${escapeHtml(t("إزالة", "Remove"))}">${icon("heartFilled", 16)}</button>
                </div>
              </div>
            </div>
          `;
        }).join("")}
      </div>`;

  return `
    <div class="screen-container">
      <div class="glass-card">
        <div class="row-between">
          <div class="flex-1">
            <h2 class="bold" style="font-size:18px;margin:0;color:var(--ink)">${escapeHtml(t("الآيات المفضلة", "Saved Verses"))}</h2>
            <div class="small-text muted">${isEn ? `${formatNumber(favorites.length, lang)} saved verses on this device` : `${formatNumber(favorites.length, lang)} آية محفوظة على جهازك`}</div>
          </div>
          <div class="row-gap" style="gap:6px">
            <button class="chip ${layout === "grid" ? "selected" : ""}" data-action="fav-layout" data-val="grid">${escapeHtml(t("شبكة", "Grid"))}</button>
            <button class="chip ${layout !== "grid" ? "selected" : ""}" data-action="fav-layout" data-val="list">${escapeHtml(t("قائمة", "List"))}</button>
          </div>
        </div>
      </div>
      ${contentHtml}
    </div>
  `;
}

// =========================================================================
// 8. IDEAS SCREEN (مسودة الأفكار)
// =========================================================================
export function renderIdeasScreen(ctx) {
  const { appState, lang } = ctx;
  const isEn = lang === "en";
  const t = (ar, en) => trLang(lang, ar, en);
  const notes = [...(appState.ideaNotes || [])].sort((a, b) => {
    if (Boolean(a.pinned) !== Boolean(b.pinned)) return a.pinned ? -1 : 1;
    return String(b.updatedAt || "").localeCompare(String(a.updatedAt || ""));
  });

  const listHtml = notes.length === 0
    ? emptyState("qalam", t("لا توجد مسودات بعد", "No ideas yet"), t("اضغط على زر مسودة لتدوين أول فكرة.", "Tap New note to capture your first thought."))
    : notes.map((note) => `
        <div class="surface-card ${note.pinned ? "gold-border" : ""}">
          <div class="row-between">
            <span class="tiny-text ${note.pinned ? "gold-text bold" : "muted"}">
              ${note.pinned ? `${t("مثبتة", "Pinned")} · ` : ""}${escapeHtml(formatIsoDateShort(note.updatedAt, lang))}
            </span>
            <div class="row-gap" style="gap:2px">
              <button class="icon-btn ${note.pinned ? "gold" : ""}" data-action="note-pin" data-id="${escapeHtml(note.id)}" title="${escapeHtml(note.pinned ? t("إلغاء التثبيت", "Unpin") : t("تثبيت", "Pin"))}">${icon("pin", 17)}</button>
              <button class="icon-btn" data-action="open-menu" data-type="note" data-id="${escapeHtml(note.id)}" title="${escapeHtml(t("خيارات", "Options"))}">${icon("moreVert", 17)}</button>
            </div>
          </div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("عنوان الفكرة", "Title"))}</label>
            <input class="field-input" type="text" data-note-field="title" data-id="${escapeHtml(note.id)}" value="${escapeHtml(note.title)}" />
          </div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("التفاصيل", "Details"))}</label>
            <textarea class="field-textarea" data-note-field="body" data-id="${escapeHtml(note.id)}" rows="3">${escapeHtml(note.body)}</textarea>
          </div>
        </div>
      `).join("");

  return `
    <div class="screen-container">
      ${sectionBanner({
        img: "assets/images/section_ideas_calligraphy.jpg",
        eyebrow: t("تدوين وملاحظات", "Notes & Thoughts"),
        title: t("مسودة الأفكار", "Ideas Scratchpad"),
        subtitle: t("مساحة حرة لالتقاط الأفكار والخواطر وتثبيت ما يهمك منها.", "A calm space to jot down ideas and pin what matters most."),
        actionsHtml: `<button class="btn-accent" data-action="open-idea-modal">${icon("plus", 16)}<span>${escapeHtml(t("مسودة", "New note"))}</span></button>`
      })}
      <div class="col-gap">${listHtml}</div>
    </div>
  `;
}

// =========================================================================
// 9. SHARES SCREEN (مشاركاتي)
// =========================================================================
export function renderSharesScreen(ctx) {
  const { appState, lang, ui } = ctx;
  const isEn = lang === "en";
  const t = (ar, en) => trLang(lang, ar, en);
  const shares = appState.shares || [];
  const linksCount = shares.filter((s) => Boolean(s.url)).length;
  const routedCount = shares.filter((s) => ["ideas", "dua", "dhikr"].includes(s.savedTo)).length;
  const q = stripArabicDiacritics(ui.shareQuery || "");

  const filtered = shares.filter((s) => {
    if (ui.shareFilter === "text" && (!s.text || s.url)) return false;
    if (ui.shareFilter === "links" && !s.url) return false;
    if (ui.shareFilter === "routed" && !["ideas", "dua", "dhikr"].includes(s.savedTo)) return false;
    if (!q) return true;
    return stripArabicDiacritics(`${s.title} ${s.text} ${s.url}`).includes(q);
  });

  const destLabel = (d) => {
    if (d === "ideas") return t("مسودة الأفكار", "Ideas");
    if (d === "dua") return t("الأدعية", "Duas");
    if (d === "dhikr") return t("المسبحة", "Tasbih");
    return t("مشاركاتي", "Shares");
  };

  const listHtml = filtered.length === 0
    ? emptyState(
        "share",
        shares.length === 0 ? t("لا توجد مشاركات واردة بعد", "No saved shares yet") : t("لا توجد مشاركات مطابقة", "No matching shares"),
        shares.length === 0
          ? t("انقر بزر الفأرة الأيمن على أي نص أو رابط أو صفحة واختر «حفظ في وِرد»، أو اضغط إضافة.", "Right-click any text, link, or page and choose 'Save to Wird', or click Add.")
          : t("جرّب تغيير كلمة البحث أو التصفية.", "Try changing your search or filter.")
      )
    : filtered.map((s) => {
        const cleanUrl = safeHttpUrl(s.url);
        return `
          <div class="surface-card ${s.savedTo !== "shares" ? "gold-border" : ""}">
            <div class="row-between" style="align-items:flex-start">
              <div class="flex-1">
                <div class="bold" style="font-size:14.5px">${escapeHtml(s.title || t("مشاركة محفوظة", "Saved Share"))}</div>
                <div class="row-wrap" style="gap:5px;margin-top:4px">
                  <span class="tiny-text muted">${escapeHtml(formatIsoDateTime(s.receivedAt, lang))}</span>
                  <span class="badge ${s.savedTo !== "shares" ? "gold" : ""}">${escapeHtml(destLabel(s.savedTo))}</span>
                </div>
              </div>
              <div class="row-gap" style="gap:2px">
                <button class="icon-btn" data-action="copy-text" data-label="${escapeHtml(s.title)}" data-text="${escapeHtml(s.text || s.url || s.title)}" title="${escapeHtml(t("نسخ", "Copy"))}">${icon("copy", 17)}</button>
                <button class="icon-btn danger" data-action="share-delete" data-id="${escapeHtml(s.id)}" title="${escapeHtml(t("حذف", "Delete"))}">${icon("trash", 17)}</button>
              </div>
            </div>
            ${s.text && s.text !== s.url ? `<div class="small-text" style="white-space:pre-wrap;word-break:break-word">${escapeHtml(s.text)}</div>` : ""}
            ${cleanUrl ? `<a class="url-link-box" href="${escapeHtml(cleanUrl)}" target="_blank" rel="noopener noreferrer">${icon("externalLink", 14)}<span>${escapeHtml(cleanUrl)}</span></a>` : ""}
            <div class="row-wrap" style="gap:6px;padding-top:6px;border-top:1px solid var(--line)">
              <span class="tiny-text muted">${escapeHtml(t("توجيه إلى:", "Route to:"))}</span>
              <button class="chip ${s.savedTo === "ideas" ? "gold selected" : ""}" style="min-height:28px;font-size:11px" data-action="share-route" data-id="${escapeHtml(s.id)}" data-dest="ideas">${escapeHtml(t("فكرة", "Idea"))}</button>
              <button class="chip ${s.savedTo === "dua" ? "gold selected" : ""}" style="min-height:28px;font-size:11px" data-action="share-route" data-id="${escapeHtml(s.id)}" data-dest="dua">${escapeHtml(t("دعاء", "Dua"))}</button>
              <button class="chip ${s.savedTo === "dhikr" ? "gold selected" : ""}" style="min-height:28px;font-size:11px" data-action="share-route" data-id="${escapeHtml(s.id)}" data-dest="dhikr">${escapeHtml(t("تسبيح", "Dhikr"))}</button>
            </div>
          </div>
        `;
      }).join("");

  return `
    <div class="screen-container">
      <div class="section-header">
        <div>
          <div class="section-header-eyebrow">${escapeHtml(t("استقبال فوري وحفظ منظم", "Instant capture & organization"))}</div>
          <h2 class="section-header-title">${isEn ? `My Shares (${formatNumber(shares.length, lang)})` : `مشاركاتي (${formatNumber(shares.length, lang)})`}</h2>
        </div>
        <button class="btn-accent" data-action="open-share-modal">${icon("plus", 16)}<span>${escapeHtml(t("إضافة", "Add"))}</span></button>
      </div>
      <div class="stats-grid-3">
        <div class="stat-tile gold"><span class="stat-value">${escapeHtml(formatNumber(shares.length, lang))}</span><span class="stat-label">${escapeHtml(t("الإجمالي", "Total"))}</span></div>
        <div class="stat-tile"><span class="stat-value">${escapeHtml(formatNumber(linksCount, lang))}</span><span class="stat-label">${escapeHtml(t("روابط", "Links"))}</span></div>
        <div class="stat-tile"><span class="stat-value">${escapeHtml(formatNumber(routedCount, lang))}</span><span class="stat-label">${escapeHtml(t("موجّهة", "Routed"))}</span></div>
      </div>
      <div class="glass-card">
        <div class="field">
          <input class="field-input" type="search" data-input="share-query" value="${escapeHtml(ui.shareQuery || "")}" placeholder="${escapeHtml(t("ابحث في العناوين أو النصوص أو الروابط...", "Search titles, text, or links..."))}" />
        </div>
        <div class="filter-row">
          ${[
            ["all", t("الكل", "All")],
            ["text", t("نصوص", "Text")],
            ["links", t("روابط", "Links")],
            ["routed", t("موجّهة لقسم", "Routed")]
          ].map(([id, label]) => `<button class="chip ${ui.shareFilter === id ? "selected" : ""}" data-action="share-filter" data-val="${id}">${escapeHtml(label)}</button>`).join("")}
        </div>
      </div>
      <div class="col-gap">${listHtml}</div>
    </div>
  `;
}

// =========================================================================
// 10. SETTINGS SCREEN (الإعدادات)
// =========================================================================
export function renderSettingsScreen(ctx) {
  const { appState, lang, ui } = ctx;
  const isEn = lang === "en";
  const t = (ar, en) => trLang(lang, ar, en);
  const prefs = appState.preferences;
  const notif = prefs.notificationSettings;
  const exp = ui.settingsExpanded;

  const homeEligible = ENABLED_ROUTES.filter((r) => r.id !== "home" && r.id !== "settings");
  const selectedIds = homeEligible.filter((r) => prefs.homeSections.includes(r.id)).map((r) => r.id);
  const orderedSelected = [...prefs.homeOrder.filter((id) => selectedIds.includes(id)), ...selectedIds.filter((id) => !prefs.homeOrder.includes(id))];

  const acc = (key, title, body) => `
    <section class="glass-card">
      <button class="settings-head" data-action="settings-toggle" data-key="${key}">
        <span>${escapeHtml(title)}</span>
        <span class="muted">${icon(exp[key] ? "chevronUp" : "chevronDown", 18)}</span>
      </button>
      ${exp[key] ? `<div class="col-gap" style="padding-top:4px">${body}</div>` : ""}
    </section>
  `;

  return `
    <div class="screen-container">
      <div class="section-header">
        <div>
          <div class="section-header-eyebrow">${escapeHtml(t("التخصيص والتنبيهات", "Preferences & Alerts"))}</div>
          <h2 class="section-header-title">${escapeHtml(t("الإعدادات", "Settings"))}</h2>
        </div>
        <div class="row-gap" style="gap:6px">
          <button class="btn-soft" data-action="settings-expand-all">${escapeHtml(t("فتح الكل", "Expand all"))}</button>
          <button class="btn-soft" data-action="settings-collapse-all">${escapeHtml(t("طي الكل", "Collapse all"))}</button>
        </div>
      </div>

      ${acc("language", t("اللغة · Language", "Language · اللغة"), `
        <div class="small-text muted">${escapeHtml(t(
          "اختر لغة الإضافة. تبقى النصوص القرآنية والأحاديث باللغة العربية الأصلية مع إضافة الترجمة الإنجليزية عند اختيار الإنجليزية.",
          "Choose the extension language. Original Arabic Quran verses and Hadiths stay visible alongside their English translations."
        ))}</div>
        <div class="filter-wrap">
          <button class="chip ${prefs.language !== "en" ? "selected" : ""}" data-action="set-lang" data-val="ar">العربية</button>
          <button class="chip ${prefs.language === "en" ? "selected" : ""}" data-action="set-lang" data-val="en">English</button>
        </div>
      `)}

      ${acc("appearance", t("المظهر", "Appearance"), `
        <div class="filter-wrap">
          <button class="chip ${prefs.theme === "system" ? "selected" : ""}" data-action="set-theme" data-val="system">${escapeHtml(t("تلقائي", "System"))}</button>
          <button class="chip ${prefs.theme === "light" ? "selected" : ""}" data-action="set-theme" data-val="light">${escapeHtml(t("فاتح (عاجي)", "Light (Ivory)"))}</button>
          <button class="chip ${prefs.theme === "dark" ? "selected" : ""}" data-action="set-theme" data-val="dark">${escapeHtml(t("داكن (أوبسيديان)", "Dark (Obsidian)"))}</button>
        </div>
      `)}

      ${acc("haptics", t("الاهتزاز واللمس", "Haptics & Touch"), `
        <div class="switch-row">
          <span class="small-text">${escapeHtml(t("نبضة لمسية خفيفة عند التسبيح والضغط (على الأجهزة الداعمة)", "Gentle feedback on tasbih taps (on supported devices)"))}</span>
          <button class="switch ${prefs.haptics ? "on" : ""}" role="switch" aria-checked="${prefs.haptics}" data-action="toggle-haptics"></button>
        </div>
      `)}

      ${acc("notifications", t("التذكيرات والإشعارات", "Reminders & Notifications"), `
        <div class="switch-row">
          <span class="small-text bold">${escapeHtml(t("تفعيل التذكيرات المحلية في المتصفح", "Enable local browser reminders"))}</span>
          <button class="switch ${notif.enabled ? "on" : ""}" role="switch" aria-checked="${notif.enabled}" data-action="toggle-notif-enabled"></button>
        </div>
        ${["dhikr", "dua"].map((catKey) => {
          const cfg = notif.categories[catKey] || { enabled: false, repeatEnabled: false, intervalMinutes: catKey === "dhikr" ? 240 : 360 };
          return `
            <div class="surface-card" style="padding:11px;gap:8px">
              <div class="switch-row">
                <span class="bold small-text">${escapeHtml(catKey === "dhikr" ? t("تذكيرات الأذكار الدورية", "Periodic Dhikr reminders") : t("تذكيرات الدعاء الدورية", "Periodic Dua reminders"))}</span>
                <button class="switch ${cfg.repeatEnabled ? "on" : ""}" role="switch" aria-checked="${cfg.repeatEnabled}" data-action="toggle-cat-repeat" data-cat="${catKey}"></button>
              </div>
              ${cfg.repeatEnabled ? `
                <div class="row-between">
                  <span class="tiny-text muted">${escapeHtml(t("التكرار كل", "Repeat every"))}</span>
                  <select class="field-select" data-select="cat-interval" data-cat="${catKey}" style="width:auto;padding:5px 10px;font-size:12px">
                    ${[30, 60, 120, 240, 360, 720].map((m) => `<option value="${m}" ${Number(cfg.intervalMinutes) === m ? "selected" : ""}>${isEn ? `${m >= 60 ? `${m / 60}h` : `${m}m`}` : `${m >= 60 ? `${formatNumber(m / 60, lang)} س` : `${formatNumber(m, lang)} د`}`}</option>`).join("")}
                  </select>
                </div>
              ` : ""}
            </div>
          `;
        }).join("")}
        <button class="btn-soft accent" data-action="test-notification">${icon("bell", 16)}<span>${escapeHtml(t("إرسال إشعار تجريبي", "Send test notification"))}</span></button>
      `)}

      ${acc("home", t("تخصيص الرئيسية", "Customize Home"), `
        <div class="tiny-text muted">${escapeHtml(t("اختر الأقسام الظاهرة في الشاشة الرئيسية ورتبها كما تحب.", "Choose which quick sections appear on Today and reorder them."))}</div>
        <div class="filter-wrap">
          ${homeEligible.map((r) => {
            const on = prefs.homeSections.includes(r.id);
            return `<button class="chip ${on ? "selected" : ""}" data-action="toggle-home-sec" data-id="${escapeHtml(r.id)}">${escapeHtml(routeLabel(r.id, lang))}</button>`;
          }).join("")}
        </div>
        <div class="col-gap" style="gap:6px">
          ${orderedSelected.map((id, idx) => `
            <div class="row-between surface-card" style="padding:8px 12px;flex-direction:row">
              <span class="small-text bold">${escapeHtml(routeLabel(id, lang))}</span>
              <div class="row-gap" style="gap:4px">
                <button class="icon-btn" ${idx === 0 ? "disabled" : ""} data-action="move-home-sec" data-id="${escapeHtml(id)}" data-dir="-1" title="${escapeHtml(t("أعلى", "Up"))}">${icon("arrowUp", 16)}</button>
                <button class="icon-btn" ${idx === orderedSelected.length - 1 ? "disabled" : ""} data-action="move-home-sec" data-id="${escapeHtml(id)}" data-dir="1" title="${escapeHtml(t("أسفل", "Down"))}">${icon("arrowDown", 16)}</button>
              </div>
            </div>
          `).join("")}
        </div>
      `)}

      ${acc("backup", t("النسخ الاحتياطي المحلي", "Local Backup"), `
        <div class="tiny-text muted">${escapeHtml(t("بياناتك محفوظة محلياً 100% على جهازك دون أي خوادم. يمكنك تصدير نسخة احتياطية أو استيرادها متى شئت.", "Your data stays 100% local on your device with no servers. Export or import a JSON backup anytime."))}</div>
        <div class="row-wrap">
          <button class="btn-soft accent" data-action="export-backup">${icon("download", 16)}<span>${escapeHtml(t("تصدير نسخة JSON", "Export JSON"))}</span></button>
          <label class="btn-soft" style="cursor:pointer">
            ${icon("upload", 16)}<span>${escapeHtml(t("استيراد نسخة", "Import backup"))}</span>
            <input type="file" accept=".json,application/json" data-file="import-backup" hidden />
          </label>
        </div>
      `)}

      ${acc("version", t("حول وِرد والإصدار", "About Wird & Version"), `
        <div class="stats-grid-2">
          <div class="stat-tile gold"><span class="stat-value">v1.0.0</span><span class="stat-label">${escapeHtml(t("رقم الإصدار", "Version"))}</span></div>
          <div class="stat-tile"><span class="stat-value">${escapeHtml(formatNumber(dhikrTotalSaved(appState), lang))}</span><span class="stat-label">${escapeHtml(t("إجمالي التسبيحات", "Total tasbih"))}</span></div>
        </div>
        <div class="small-text muted">${escapeHtml(t("إضافة متصفح مطابقة تماماً لتطبيق وِرد — تعمل محلياً 100% دون إنترنت ودون تتبع أو إعلانات.", "A 1:1 browser extension edition of Wird — 100% offline, zero tracking, zero ads."))}</div>
        <a class="url-link-box" href="${SOURCE_REPO}" target="_blank" rel="noopener noreferrer">${icon("externalLink", 14)}<span>${SOURCE_REPO}</span></a>
      `)}
    </div>
  `;
}
