import { esc, icon, number } from "../common.js";
import { activityElapsedSeconds } from "./night-worship-state.js";

function duration(seconds) {
  const value = Math.max(0, Math.floor(Number(seconds) || 0));
  return [Math.floor(value / 3600), Math.floor((value % 3600) / 60), value % 60].map(part => String(part).padStart(2, "0")).join(":");
}

export function formatNightTime(value) {
  return value ? new Intl.DateTimeFormat("ar-u-nu-latn", { hour: "2-digit", minute: "2-digit", hourCycle: "h23" }).format(new Date(value)) : "--:--";
}

const localTime = formatNightTime;

function renderTimer(session, activity) {
  const elapsed = activityElapsedSeconds(activity);
  return `<div class="night-activity-clock"><strong data-night-activity-clock="${esc(activity.id)}">${duration(elapsed)}</strong><button class="settings-button secondary" type="button" data-action="night-activity-timer" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}">${icon(activity.timerStartedAt ? "pause" : "play", 15)} ${activity.timerStartedAt ? "إيقاف الوقت" : "بدء احتساب الوقت"}</button></div>`;
}

function renderQiyam(session, activity) {
  const disabled = activity.witrDone;
  return `<div class="night-qiyam-fields">
    <div class="night-metric"><strong>${number(activity.shafPairsDone)} / ${number(activity.shafPairsGoal)}</strong><span>زوج شفع · ${number(activity.shafPairsDone * 2)} ركعة</span></div>
    <button class="settings-button primary" type="button" data-action="night-shaf-pair" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}" ${disabled ? "disabled" : ""}>${icon("plus", 15)} سجّلت ركعتين شفع</button>
    <div class="night-witr-row"><span>${icon("moon-star", 15)} الوتر الأخير · ${number(activity.witrRakahs)} ركعة</span><button class="settings-button secondary" type="button" data-action="night-witr" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}" ${activity.witrDone || activity.shafPairsDone < 1 ? "disabled" : ""}>${icon(activity.witrDone ? "circle-check" : "check", 15)} ${activity.witrDone ? "تم تسجيل الوتر" : "تسجيل الوتر"}</button></div>
  </div><label class="night-field"><span>ملاحظات القيام</span><textarea rows="2" maxlength="500" data-night-field="notes" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}">${esc(activity.notes || "")}</textarea></label>`;
}

function renderDua(session, activity) {
  return `<div class="night-count-row"><span>${number(activity.count)} / ${number(activity.targetCount)} أدعية</span><button class="settings-button primary" type="button" data-action="night-activity-count" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}">${icon("plus", 15)} تسجيل دعاء</button></div><label class="night-field"><span>الدعاء أو ما تود تذكره</span><textarea rows="3" maxlength="1600" data-night-field="text" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}">${esc(activity.text || "")}</textarea></label><label class="night-inline-field"><span>الهدف</span><input type="number" min="1" max="1000" value="${Number(activity.targetCount) || 1}" data-night-field="targetCount" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}"></label>`;
}

function renderQuran(session, activity) {
  const pagesRead = Math.max(0, Number(activity.currentPage) - Number(activity.startPage));
  return `<div class="night-quran-pages"><label class="night-inline-field"><span>صفحة البداية</span><input type="number" min="1" max="604" value="${Number(activity.startPage) || 1}" data-night-field="startPage" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}"></label><label class="night-inline-field"><span>آخر صفحة</span><input type="number" min="1" max="604" value="${Number(activity.currentPage) || 1}" data-night-field="currentPage" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}"></label><label class="night-inline-field"><span>الهدف بالصفحات</span><input type="number" min="1" max="604" value="${Number(activity.targetPages) || 2}" data-night-field="targetPages" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}"></label><strong>${number(pagesRead)} صفحة مقروءة</strong></div><label class="night-field"><span>ملاحظة القراءة</span><textarea rows="2" maxlength="500" data-night-field="notes" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}">${esc(activity.notes || "")}</textarea></label>`;
}

function renderDhikr(session, activity) {
  return `<label class="night-field"><span>الذكر</span><input type="text" maxlength="100" value="${esc(activity.dhikrName || "")}" data-night-field="dhikrName" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}"></label><div class="night-count-row"><span>${number(activity.count)} / ${number(activity.targetCount)} مرة</span><button class="settings-button primary" type="button" data-action="night-activity-count" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}">${icon("plus", 15)} تسجيل مرة</button></div><label class="night-inline-field"><span>الهدف</span><input type="number" min="1" max="100000" value="${Number(activity.targetCount) || 1}" data-night-field="targetCount" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}"></label>`;
}

function renderOther(session, activity) {
  return `<div class="night-count-row"><span>${number(activity.count)} / ${number(activity.targetCount)} مرة</span><button class="settings-button primary" type="button" data-action="night-activity-count" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}">${icon("plus", 15)} تسجيل مرة</button></div><label class="night-field"><span>ملاحظات</span><textarea rows="2" maxlength="1000" data-night-field="notes" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}">${esc(activity.notes || "")}</textarea></label><button class="text-action" type="button" data-action="night-remove-activity" data-id="${esc(session.id)}" data-activity-id="${esc(activity.id)}">${icon("trash-2", 14)} إزالة النشاط</button>`;
}

function renderActivity(session, activity, index) {
  const content = activity.type === "qiyam" ? renderQiyam(session, activity)
    : activity.type === "dua" ? renderDua(session, activity)
      : activity.type === "quran" ? renderQuran(session, activity)
        : activity.type === "dhikr" ? renderDhikr(session, activity)
          : renderOther(session, activity);
  return `<article class="night-activity night-activity--${esc(activity.type)}"><header><span class="night-activity-number">${number(index + 1)}</span><div><h4>${esc(activity.title)}</h4><small>${activity.type === "qiyam" ? "الشفع ركعتان في كل مرة، والوتر خاتمة القيام" : activity.type === "quran" ? "سجّل آخر صفحة وصلت إليها" : activity.type === "dhikr" ? "عدّ الذكر والوقت الذي قضيته" : activity.type === "dua" ? "سجّل الأدعية أو اكتب ما تريد حفظه" : "نشاط عبادي إضافي"}</small></div></header>${renderTimer(session, activity)}${content}</article>`;
}

function renderArchive(session) {
  const when = new Date(`${session.nightDate || session.startedAt?.slice(0, 10)}T12:00:00`);
  const label = when.toLocaleDateString("ar", { weekday: "long", day: "numeric", month: "long" });
  if (Array.isArray(session.activities)) {
    const activities = session.activities.map(activity => {
      if (activity.type === "qiyam") return `${number(activity.shafPairsDone)} أزواج شفع · ${activity.witrDone ? "الوتر مسجل" : "الوتر غير مسجل"}`;
      if (activity.type === "quran") return `${number(Math.max(0, activity.currentPage - activity.startPage))} صفحة`;
      if (["dua", "dhikr", "other"].includes(activity.type)) return `${number(activity.count)} مرة`;
      return "";
    }).filter(Boolean).join(" · ");
    return `<article class="night-history-row"><span>${esc(label)}</span><small>${esc(activities || "جلسة محفوظة")} · ${esc(localTime(session.endedAt))}</small></article>`;
  }
  const legacy = (session.segments || []).map(segment => `${esc(segment.title)}: ${number(segment.count || 0)} ${esc(segment.countUnit || "")}`).join(" · ");
  return `<article class="night-history-row"><span>${esc(label)} · جلسة سابقة</span><small>${legacy}</small></article>`;
}

function renderWindowCard(window, loading, error, session) {
  if (loading) return `<div class="night-window-state">${icon("loader-circle", 18)} جارٍ جلب وقتي العشاء والفجر لتندوف…</div>`;
  if (error || !window) return `<div class="night-window-state is-error" role="alert">${icon("wifi-off", 18)} ${esc(error || "تعذر تحميل مواقيت الليل.")}<button class="settings-button secondary" type="button" data-action="refresh-night-times">إعادة المحاولة</button></div>`;
  const remaining = Math.max(0, Math.floor((new Date(window.fajrAt).getTime() - Date.now()) / 1000));
  const state = session?.status === "active" ? "جلسة جارية" : window.status === "open" ? "وقت العبادة متاح" : "يفتح القسم بعد العشاء";
  return `<div class="night-window-card"><span class="night-window-state-label">${icon(window.status === "open" ? "moon-star" : "clock-3", 16)} ${state}</span><div class="night-prayer-times"><div><small>العشاء</small><strong>${esc(localTime(window.startAt))}</strong></div><span>${icon("arrow-left", 15)}</span><div><small>الفجر</small><strong>${esc(localTime(window.fajrAt))}</strong></div></div>${window.status === "open" ? `<p>متبقي للفجر <strong data-night-window-countdown>${duration(remaining)}</strong></p>` : `<p>الجلسة التالية تبدأ بعد دخول وقت العشاء.</p>`}</div>`;
}

export function renderNightSession({ sessions = [], window = null, loading = false, error = "" } = {}) {
  const allSessions = Array.isArray(sessions) ? sessions : [];
  const current = window ? allSessions.find(session => session.nightDate === window.nightDate && session.status === "active") : null;
  const history = allSessions.filter(session => session.status !== "active").slice(0, 14);
  return `<section class="night-session-panel">
    <header class="night-session-header"><div><span class="eyebrow">العبادة من العشاء إلى الفجر</span><h3>${icon("moon-star", 18)} جلسة العبادة الليلية</h3></div>${current ? `<span class="night-live-status"><i></i> جارية</span>` : ""}</header>
    ${renderWindowCard(window, loading, error, current)}
    ${current ? `<div class="night-session-meta"><span>بدأ التسجيل ${esc(localTime(current.startedAt))}</span><span>تُغلق الجلسة عند الفجر تلقائيًا</span></div><div class="night-activities">${current.activities.map(renderActivity.bind(null, current)).join("")}</div><button class="settings-button secondary night-add-activity" type="button" data-action="night-add-activity" data-id="${esc(current.id)}">${icon("plus", 15)} إضافة عبادة أخرى</button>` : window?.status === "open" && !loading && !error ? `<form class="night-start-form" id="nightStartForm"><h4>تهيئة عبادتك الليلة</h4><p>تبدأ الفترة من موعد العشاء المثبت أعلاه. سجّل الشفع أولًا، ثم أتم الوتر في ختام القيام.</p><div class="night-start-fields"><label><span>أزواج الشفع</span><input name="shafPairsGoal" type="number" min="1" max="50" value="4" required></label><label><span>ركعات الوتر</span><select name="witrRakahs"><option value="1">ركعة واحدة</option><option value="3">ثلاث ركعات</option><option value="5">خمس ركعات</option></select></label></div><button class="settings-button primary" type="button" data-action="start-night-session">${icon("play", 15)} ابدأ تسجيل الجلسة</button></form>` : ""}
    ${history.length ? `<details class="night-history"><summary>${icon("history", 15)} سجل الجلسات السابقة <small>${number(history.length)}</small>${icon("chevron-down", 14)}</summary><div>${history.map(renderArchive).join("")}</div></details>` : `<p class="night-history-empty">ستظهر جلساتك السابقة هنا بعد انتهائها.</p>`}
  </section>`;
}
