import { esc, number, icon, empty } from "../common.js";
import { localDateKey, summarizeDuaReadings } from "./dua-tracking.js";
import { summarizeDailyPlan } from "./daily-plan-state.js";

const routeLabels = {
  home: "الرئيسية", dhikr: "المسبحة", dua: "الأدعية", challenges: "التحديات",
  reflections: "التأملات", achievements: "الإنجازات", calendar: "التقويم",
  ideas: "الأفكار", shares: "مشاركاتي", "daily-plan": "يومي", hadiths: "الأحاديث", profile: "بطاقتي", usage: "الإحصاءات", "private-worship": "العبادات السرية",
};

function localDate(date) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

function duration(seconds) {
  const minutes = Math.floor(Math.max(0, Number(seconds) || 0) / 60);
  const hours = Math.floor(minutes / 60);
  return hours ? `${number(hours)} س ${number(minutes % 60)} د` : `${number(minutes)} د`;
}

function timeLabel(value) {
  if (!value) return "ما زالت مفتوحة";
  return new Date(value).toLocaleTimeString("ar", { hour: "numeric", minute: "2-digit" });
}

function nightSessionSummary(session) {
  if (Array.isArray(session.activities)) {
    const labels = session.activities.map(activity => {
      if (activity.type === "qiyam") return `${number(activity.shafPairsDone || 0)} أزواج شفع${activity.witrDone ? " + الوتر" : ""}`;
      if (activity.type === "quran") return `${number(Math.max(0, Number(activity.currentPage) - Number(activity.startPage)))} صفحة`;
      if (["dua", "dhikr", "other"].includes(activity.type)) return `${esc(activity.title)}: ${number(activity.count || 0)}`;
      return "";
    }).filter(Boolean);
    return {
      seconds: session.activities.reduce((sum, activity) => sum + (Number(activity.elapsedSeconds) || 0), 0),
      completed: session.activities.filter(activity => activity.type === "qiyam" ? activity.witrDone : activity.type === "quran" ? Number(activity.currentPage) > Number(activity.startPage) : Number(activity.count) >= Number(activity.targetCount)).length,
      total: session.activities.length,
      detail: labels.join(" · "),
    };
  }
  const segments = session.segments || [];
  return {
    seconds: segments.reduce((sum, segment) => sum + (Number(segment.elapsedSeconds) || 0), 0),
    completed: segments.filter(segment => segment.completedAt).length,
    total: segments.length,
    detail: segments.map(segment => `${esc(segment.title)}: ${number(segment.count || 0)} ${esc(segment.countUnit || "")}`).join(" · "),
  };
}

function eventLabel(event) {
  if (event.kind === "page") return `انتقل إلى ${routeLabels[event.value] || event.value}`;
  if (event.kind === "theme") return `غيّر الثيم إلى ${event.value}`;
  if (event.value && event.value.startsWith("save:")) {
    const resources = {
      "dhikr/counters": "عدادات الذكر", "dhikr/dailyTotals": "ملخص الذكر اليومي",
      "dua/items": "الأدعية", "dua/favorites": "مفضلة الأدعية",
      "dua/readings": "سجل قراءات الأدعية",
      "challenges/active": "التحديات", "calendar/events": "التقويم",
      "ideas/notes": "المسودات", "reflections/reflections": "التأملات",
      "daily-plan/plan": "الخطة اليومية",
      "profile/user_stats": "البطاقة الشخصية", "settings/preferences": "الإعدادات",
    };
    return `حفظ ${resources[event.value.slice(5)] || "تغيير"}`;
  }
  const actions = {
    count: "سجّل تسبيحة", "undo-count": "تراجع عن تسبيحة", favorite: "غيّر المفضلة",
    "challenge-check": "سجّل إنجاز تحدٍ", "toggle-activity": "سجّل نشاطاً",
    "hadith-layout": "غيّر عرض الأحاديث", "toggle-haptics": "غيّر إعداد الاهتزاز",
    "go-back": "عاد للصفحة السابقة", "cycle-theme": "بدّل الثيم", theme: "اختار ثيماً",
    "open-sections": "فتح قائمة الأقسام", "quick-add": "فتح الإضافة السريعة",
    "add-counter": "أضاف عداد ذكر", "add-challenge": "أضاف تحدياً", "add-reflection": "أضاف تأملاً",
    "add-note": "أضاف مسودة", "add-dua": "أضاف دعاء", "add-calendar": "أضاف موعداً",
    "notify-item": "فتح إعداد تذكير", "disable-notify": "أوقف تذكيراً",
    "copy-dua": "نسخ دعاء", "pin-note": "غيّر تثبيت مسودة",
    "mark-dua-read": "سجّل قراءة دعاء", "toggle-dua-important": "غيّر أهمية دعاء",
    "add-daily-task": "أضاف مهمة يومية", "daily-plan-status": "حدّث حالة مهمة يومية",
    "edit-daily-task": "عدّل مهمة يومية", "delete-daily-task": "حذف مهمة يومية",
    "start-night-session": "بدأ جلسة عبادة ليلية", "night-timer": "بدّل مؤقت فقرة ليلية",
    "night-count": "سجّل ركعة أو صفحة أو ذكرًا", "night-complete-segment": "انتقل إلى الفقرة الليلية التالية",
    "night-finish": "أنهى جلسة العبادة الليلية عند الفجر", "night-session-update": "حفظ تقدم جلسة الليل",
    "private-count": "سجّل تكرارًا لعبادة", "private-timer": "غيّر مؤقت عبادة", "private-remove": "حذف عمل عبادة",
    "private-add": "أضاف عملاً في العبادات السرية",
    "edit-note": "حرر مسودة", "edit-reflection": "حرر تأملاً", "edit-calendar-note": "حرر ملاحظة التقويم",
    "complete-challenge": "أكمل تحدياً", "favorite-dua": "غيّر مفضلة دعاء",
    "toggle-pause-challenge": "غيّر حالة تحدٍ", "select-date": "اختار يوماً في التقويم",
    "month-prev": "عرض الشهر السابق", "month-next": "عرض الشهر التالي",
  };
  return actions[event.value] || `إجراء: ${event.value}`;
}

export function render({ state }) {
  const usage = state["usage/records"] || { days: {}, sessions: [] };
  const days = usage.days || {};
  const sessions = Array.isArray(usage.sessions) ? usage.sessions : [];
  const todayKey = localDateKey();
  const todayUsage = days[todayKey] || { visits: 0, seconds: 0, routeVisits: {}, actions: {}, themes: [] };
  const dailyDhikr = state["dhikr/dailyTotals"] || {};
  const duaStats = summarizeDuaReadings(state["dua/items"] || [], state["dua/readings"] || [], todayKey);
  const dailyPlan = state["daily-plan/plan"] || { tasks: [], days: {} };
  const planStats = summarizeDailyPlan(dailyPlan, todayKey);
  const planCategoryLabels = { worship: "عبادة", work: "عمل", family: "أسرة", health: "صحة", learning: "تعلم", personal: "شخصي" };
  const nightSessions = state["private-worship/night-sessions"] || [];
  const endedNightSessions = nightSessions.filter(session => session.status !== "active");
  const nightSummaries = nightSessions.map(session => ({ session, summary: nightSessionSummary(session) }));
  const nightActivitiesCompleted = nightSummaries.reduce((sum, item) => sum + item.summary.completed, 0);
  const nightSeconds = nightSummaries.reduce((sum, item) => sum + item.summary.seconds, 0);
  const totals = Object.values(days);
  const allSeconds = totals.reduce((sum, day) => sum + (Number(day.seconds) || 0), 0);
  const visitCount = totals.reduce((sum, day) => sum + (Number(day.visits) || 0), 0);
  const activeDays = totals.filter(day => (day.visits || 0) > 0 || (day.seconds || 0) > 0).length;
  const actionTotals = {};
  for (const day of totals) for (const [key, value] of Object.entries(day.actions || {})) actionTotals[key] = (actionTotals[key] || 0) + (Number(value) || 0);
  const busiestAction = Object.entries(actionTotals).sort((a, b) => b[1] - a[1])[0];
  const now = new Date();
  const chartDays = Array.from({ length: 14 }, (_, index) => {
    const date = new Date(now);
    date.setDate(date.getDate() - (13 - index));
    const key = localDate(date);
    return { key, date, ...(days[key] || {}) };
  });
  const maxSeconds = Math.max(1, ...chartDays.map(day => Number(day.seconds) || 0));
  const recentSessions = sessions.slice(0, 20);
  const routes = Object.entries(todayUsage.routeVisits || {}).sort((a, b) => b[1] - a[1]);

  return `<section class="usage-page">
    <header class="section-head"><div><span class="eyebrow">وقتك وعاداتك على وِرد</span><h2 class="section-title">إحصاءات الاستخدام</h2></div>${icon("chart-column", 24)}</header>
    <div class="usage-overview">
      <article><small>وقت الاستخدام الكلي</small><strong>${duration(allSeconds)}</strong></article>
      <article><small>عدد مرات الدخول</small><strong>${number(visitCount)}</strong></article>
      <article><small>أيام النشاط</small><strong>${number(activeDays)}</strong></article>
      <article><small>تسبيح اليوم</small><strong>${number(dailyDhikr[todayKey] || 0)}</strong></article>
      <article><small>قراءة الأدعية اليوم</small><strong>${number(duaStats.readsToday)}</strong></article>
      <article><small>أيام أدعية حاضرة</small><strong>${number(duaStats.presentDays)}</strong></article>
      <article><small>أيام أدعية غائبة</small><strong>${number(duaStats.missedDays)}</strong></article>
      <article><small>مهام اليوم المكتملة</small><strong>${number(planStats.done)} / ${number(planStats.total)}</strong></article>
      <article><small>جلسات ليلية مسجلة</small><strong>${number(endedNightSessions.length)}</strong></article>
      <article><small>عبادات ليلية مكتملة</small><strong>${number(nightActivitiesCompleted)}</strong></article>
    </div>
    <details class="usage-block fold-section" open><summary><span><h3>متابعة الأدعية المهمة</h3><small>${number(duaStats.importantCount)} دعاء مهم · ${number(duaStats.totalReads)} قراءة مسجلة</small></span>${icon("chevron-down", 16)}</summary>${duaStats.tracked.length ? `<div class="usage-route-list">${duaStats.tracked.map(item => `<div><span>${icon(item.readToday ? "circle-check" : "clock-3", 15)} ${esc(item.title)}</span><strong>${item.readToday ? "قُرئ اليوم" : "لم يُقرأ اليوم"} · ${number(item.presentDays)} حاضر · ${number(item.missedDays)} غائب</strong></div>`).join("")}</div>` : empty("لا توجد أدعية مهمة", "ميّز دعاءً من صفحة الأدعية لبدء متابعة أيامه.", "star")}</details>
    <details class="usage-block fold-section"><summary><span><h3>خطة يومي</h3><small>${number(planStats.done)} مكتملة · ${number(planStats.partial)} جزئية · ${number(planStats.missed)} لم تتم · ${number(planStats.pending)} بانتظار التحديد</small></span>${icon("chevron-down", 16)}</summary>${planStats.total ? `<div class="usage-route-list">${Object.entries(planStats.categories).map(([category, count]) => `<div><span>${icon("check", 15)} ${esc(planCategoryLabels[category] || category)}</span><strong>${number(count)} مهام مؤكدة</strong></div>`).join("")}</div>` : empty("لا توجد مهام يومية", "أضف مهامك من قسم يومي لتظهر هنا.", "list-check")}</details>
    <details class="usage-block fold-section"><summary><span><h3>جلسات العبادة الليلية</h3><small>${number(endedNightSessions.length)} جلسة محفوظة · ${duration(nightSeconds)} إجمالي الوقت</small></span>${icon("chevron-down", 16)}</summary>${nightSessions.length ? `<div class="usage-route-list">${nightSummaries.sort((a, b) => String(b.session.nightDate || b.session.startedAt).localeCompare(String(a.session.nightDate || a.session.startedAt))).slice(0, 10).map(({ session, summary }) => { const date = new Date(`${session.nightDate || session.startedAt.slice(0, 10)}T12:00:00`); return `<div><span>${icon(session.status === "active" ? "moon-star" : session.endReason === "fajr" ? "sunrise" : "moon", 15)} ${esc(date.toLocaleDateString("ar", { weekday: "short", day: "numeric", month: "short" }))} · ${esc(timeLabel(session.startedAt))}${session.status === "active" ? " · جارية" : session.endReason === "fajr" ? " · انتهت عند الفجر" : " · انتهت"}</span><strong>${number(summary.completed)} / ${number(summary.total)} عبادات · ${duration(summary.seconds)}${summary.detail ? `<small class="night-usage-detail">${summary.detail}</small>` : ""}</strong></div>`; }).join("")}</div>` : empty("لا توجد جلسات ليلية", "ابدأ جلسة من قسم العبادات السرية لتظهر هنا.", "moon-star")}</details>
    <details class="usage-block fold-section"><summary><span><h3>آخر 14 يوماً</h3><small>المدة والتسبيح اليومي</small></span>${icon("chevron-down", 16)}</summary><div class="usage-chart">${chartDays.map(day => {
      const seconds = Number(day.seconds) || 0;
      const height = seconds ? Math.max(8, Math.round(seconds / maxSeconds * 100)) : 3;
      return `<article class="usage-day ${day.key === todayKey ? "is-today" : ""}" title="${esc(day.date.toLocaleDateString("ar", { dateStyle: "full" }))}"><strong>${number(dailyDhikr[day.key] || 0)}</strong><span class="usage-bar-track"><i style="height:${height}%"></i></span><small>${number(day.date.getDate())}</small></article>`;
    }).join("")}</div><div class="usage-chart-legend"><span>عدد التسبيحات</span><span>ارتفاع العمود: وقت الاستخدام</span></div></details>
    <details class="usage-block fold-section"><summary><span><h3>زيارات اليوم</h3><small>${number(todayUsage.visits || 0)} دخول</small></span>${icon("chevron-down", 16)}</summary>${routes.length ? `<div class="usage-route-list">${routes.map(([route, count]) => `<div><span>${icon("corner-up-left", 15)} ${esc(routeLabels[route] || route)}</span><strong>${number(count)} زيارة · ${duration(todayUsage.routeSeconds?.[route] || 0)}</strong></div>`).join("")}</div>` : empty("لا توجد تنقلات بعد", "ستظهر الصفحات التي تزورها هنا.", "route")}</details>
    <details class="usage-block fold-section"><summary><span><h3>سجل الجلسات</h3><small>${number(sessions.length)} جلسة</small></span>${icon("chevron-down", 16)}</summary>${recentSessions.length ? `<ol class="usage-session-list">${recentSessions.map(session => {
      const entered = new Date(session.startedAt);
      const sessionRoutes = Object.keys(session.routeVisits || {}).map(route => routeLabels[route] || route).join("، ");
      const sessionDurations = Object.entries(session.routeSeconds || {}).map(([route, seconds]) => `${routeLabels[route] || route}: ${duration(seconds)}`).join(" · ");
      const events = (session.events || []).slice(-4).reverse();
      return `<li><div class="usage-session-heading"><strong>${esc(entered.toLocaleDateString("ar", { day: "numeric", month: "short", year: "numeric" }))}</strong><span>${timeLabel(session.startedAt)} – ${timeLabel(session.endedAt)}</span></div><div class="usage-session-meta"><span>${icon("clock-3", 14)} ${duration(session.seconds)}</span><span>${icon("panels-top-left", 14)} ${esc(sessionRoutes || "الرئيسية")}</span></div>${sessionDurations ? `<p class="usage-session-durations">${esc(sessionDurations)}</p>` : ""}${events.length ? `<ul>${events.map(event => `<li>${esc(eventLabel(event))} · ${timeLabel(event.at)}</li>`).join("")}</ul>` : ""}</li>`;
    }).join("")}</ol>` : empty("لا يوجد سجل سابق", "سيبدأ التسجيل من هذه الزيارة.", "history")}</details>
    <details class="usage-block fold-section"><summary><span><h3>أكثر ما استخدمته</h3><small>${number(Object.values(actionTotals).reduce((sum, value) => sum + value, 0))} إجراء</small></span>${icon("chevron-down", 16)}</summary>${busiestAction ? `<div class="usage-most-used"><span>${icon("activity", 18)} ${esc(eventLabel({ kind: "action", value: busiestAction[0] }))}</span><strong>${number(busiestAction[1])}</strong></div>` : empty("لا توجد إجراءات مسجلة", "ابدأ باستخدام الأقسام لتكوين ملخصك.", "sparkles")}</details>
  </section>`;
}