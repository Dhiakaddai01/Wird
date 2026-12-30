import { esc, icon, empty, number } from "../common.js";
import { dailyPeriods, localDateKey, summarizeDailyPlan, taskStatusForDate, tasksForDate, weekdays } from "./daily-plan-state.js";

const categoryLabels = {
  worship: "عبادة",
  work: "عمل",
  family: "أسرة",
  health: "صحة",
  learning: "تعلم",
  personal: "شخصي",
};
const statusLabels = {
  pending: "لم أحدد بعد",
  done: "تم",
  partial: "تم جزئيًا",
  missed: "لم يتم",
  always: "مكتمل دائمًا",
};
const periodLabels = {
  morning: "الصباح",
  work: "العمل",
  "after-work": "بعد العمل",
  evening: "المساء",
  night: "الليل",
  "end-day": "نهاية اليوم",
  custom: "مهام أخرى",
};

export function render({ state, selectedDate }) {
  const plan = state["daily-plan/plan"] || { tasks: [], days: {} };
  const day = selectedDate || localDateKey();
  const date = new Date(`${day}T12:00:00`);
  const summary = summarizeDailyPlan(plan, day);
  const tasks = tasksForDate(plan, day).sort((a, b) => dailyPeriods.indexOf(a.period || "custom") - dailyPeriods.indexOf(b.period || "custom") || String(a.startTime || a.when || "").localeCompare(String(b.startTime || b.when || "")) || String(a.createdAt || "").localeCompare(String(b.createdAt || "")));
  const completion = summary.total ? Math.round((summary.done / summary.total) * 100) : 0;
  const renderTask = task => {
    const status = taskStatusForDate(task, plan, day);
    const selectedDays = Array.isArray(task.weekdays) && task.weekdays.length < 7 ? weekdays.filter(([key]) => task.weekdays.includes(key)).map(([, label]) => label).join("، ") : "كل يوم";
    const timeLabel = task.startTime && task.endTime ? `${task.startTime} إلى ${task.endTime}` : task.startTime || task.endTime || task.when || "بلا وقت";
    return `<article class="daily-task glass-panel ${status === "done" || status === "always" ? "is-done" : status === "partial" ? "is-partial" : status === "missed" ? "is-missed" : ""}" data-hold-type="daily-plan-task" data-hold-id="${esc(task.id)}">
      <div class="daily-task-main"><span class="daily-task-check">${icon(status === "done" || status === "always" ? "circle-check" : status === "partial" ? "circle-dot" : status === "missed" ? "circle-x" : "circle", 20)}</span><div class="daily-task-copy"><span class="daily-task-meta">${esc(timeLabel)} · ${esc(categoryLabels[task.category] || "شخصي")} · ${esc(selectedDays)}${task.optional ? " · اختياري" : ""}</span><h3>${esc(task.title)}</h3>${task.details ? `<p>${esc(task.details)}</p>` : ""}</div></div>
      <label class="daily-task-status"><span>الحالة</span><select data-task-status="${esc(task.id)}" aria-label="حالة ${esc(task.title)}">${Object.entries(statusLabels).map(([key, label]) => `<option value="${key}" ${status === key ? "selected" : ""}>${label}</option>`).join("")}</select></label>
      ${task.alwaysDone ? `<small class="daily-task-permanent">${icon("pin", 13)} مثبت كمكتمل يوميًا</small>` : ""}
    </article>`;
  };
  const periodsHtml = dailyPeriods.map(period => {
    const periodTasks = tasks.filter(task => (task.period || "custom") === period);
    if (!periodTasks.length) return "";
    const glyph = period === "morning" ? "sunrise" : period === "work" ? "briefcase-business" : period === "after-work" ? "sunset" : period === "evening" ? "moon" : period === "night" ? "moon-star" : period === "end-day" ? "check-check" : "list-check";
    return `<section class="daily-period"><h3>${icon(glyph, 16)} ${periodLabels[period]} <small>${number(periodTasks.length)} مهمة</small></h3>${periodTasks.map(renderTask).join("")}</section>`;
  }).join("");
  return `<div class="section-head"><div><span class="eyebrow">خطة تتكرر، وحالات تتجدد يوميًا</span><h2 class="section-title">يومي</h2></div><button class="icon-button" type="button" data-action="add-daily-task" aria-label="إضافة مهمة يومية">${icon("plus")}</button></div>
    <section class="daily-plan-date glass-panel"><div><span>${esc(date.toLocaleDateString("ar", { weekday: "long" }))}</span><strong>${esc(date.toLocaleDateString("ar", { day: "numeric", month: "long", year: "numeric" }))}</strong></div><label><span>عرض يوم</span><input type="date" data-daily-plan-date value="${esc(day)}"></label></section>
    <div class="daily-plan-summary"><span>${number(summary.done)} من ${number(summary.total)} مكتملة</span><span>${number(summary.partial)} جزئية</span><span>${number(summary.missed)} لم تتم</span></div>
    <div class="daily-plan-progress" role="img" aria-label="اكتمل ${number(completion)} بالمئة"><span style="width:${completion}%"></span></div>
    ${tasks.length ? `<div class="daily-task-list">${periodsHtml}</div>` : empty("ابدأ ببناء يومك", "أضف ما تريد فعله؛ ستبقى مهامك، وتتجدد حالتها مع كل يوم.", "list-check")}`;
}
