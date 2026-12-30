import { esc, number, icon, empty, sectionVisual } from "../common.js";
import { localDateKey, summarizeDuaReadings } from "./dua-tracking.js";

function readTime(value) {
  if (!value) return "";
  return new Date(value).toLocaleString("ar", { weekday: "short", day: "numeric", month: "short", hour: "numeric", minute: "2-digit", second: "2-digit" });
}

export function render({ state }) {
  const items = state["dua/items"] || [];
  const favorites = state["dua/favorites"] || [];
  const readings = state["dua/readings"] || [];
  const summary = summarizeDuaReadings(items, readings, localDateKey());
  const trackedById = new Map(summary.tracked.map(item => [item.id, item]));
  const trackedStatus = summary.tracked.length ? `${number(summary.presentDays)} يومًا حاضرًا · ${number(summary.missedDays)} غائبًا` : "لا توجد أدعية مهمة متتبعة";

  return `<div class="section-head"><div><span class="eyebrow">كلماتٌ تقرؤها وتتابع أثرها</span><h2 class="section-title">الأدعية</h2></div><div class="section-actions"><button class="icon-button" data-action="add-dua" aria-label="إضافة دعاء">${icon("plus")}</button></div></div>${sectionVisual("dua-prayer.jpg", "رجل مسلم يدعو في المسجد", "Matteo · CC BY 2.0", "https://commons.wikimedia.org/wiki/File:Muslim_man_at_prayer.jpg")}
    <section class="dua-reading-summary glass-panel"><div><strong>${number(summary.readsToday)}</strong><span>قراءة اليوم</span></div><div><strong>${number(summary.importantCount)}</strong><span>دعاء مهم</span></div><p>${trackedStatus}</p></section>
    <label class="search-wrap">${icon("search", 17)}<input id="duaSearch" type="search" aria-label="بحث في الأدعية"></label>
    <div id="duaList" class="dua-list">${items.length ? items.map(item => {
      const activeReminder = (state["notifications/reminders"] || []).some(reminder => reminder.kind === "dua" && String(reminder.itemId) === String(item.id));
      const latestRead = readings.find(reading => reading.duaId === item.id);
      const tracked = trackedById.get(item.id);
      const searchText = `${item.title || ""} ${item.text || ""} ${item.category || ""}`.toLocaleLowerCase();
      return `<article class="dua-card glass-panel ${item.important ? "dua-important" : ""} ${activeReminder ? "reminder-enabled" : ""}" data-hold-type="dua" data-hold-id="${esc(item.id)}" data-dua-search="${esc(searchText)}">
        <div class="dua-card-heading"><span>${esc(item.category || "دعاء")}</span><div class="card-inline-actions">
          <button class="icon-button small-icon ${favorites.includes(item.id) ? "is-favorite" : ""}" type="button" data-action="favorite" data-id="${esc(item.id)}" aria-label="${favorites.includes(item.id) ? "إزالة من المفضلة" : "إضافة إلى المفضلة"}">${icon("heart", 17)}</button>
          <button class="icon-button small-icon ${item.important ? "is-important" : ""}" type="button" data-action="toggle-dua-important" data-id="${esc(item.id)}" aria-pressed="${Boolean(item.important)}" aria-label="${item.important ? "إلغاء أهمية الدعاء" : "تمييز الدعاء كمهم"}" title="${item.important ? "دعاء مهم" : "تمييز كمهم"}">${icon("star", 17)}</button>
          <button class="icon-button small-icon ${activeReminder ? "reminder-on" : ""}" type="button" data-action="notify-item" data-kind="dua" data-id="${esc(item.id)}" aria-label="إشعار لهذا الدعاء">${icon("bell-ring", 16)}</button>
        </div></div>
        <h3>${esc(item.title || "دعاء")}</h3><p>${esc(item.text)}</p>
        ${tracked ? `<div class="dua-tracking ${tracked.readToday ? "is-present" : ""}"><span>${tracked.readToday ? icon("circle-check", 14) : icon("clock-3", 14)} ${tracked.readToday ? "قُرئ اليوم" : "لم يُقرأ اليوم بعد"}</span><small>${number(tracked.presentDays)} حاضر · ${number(tracked.missedDays)} غائب</small></div>` : ""}
        ${latestRead ? `<small class="dua-last-read">آخر قراءة: ${esc(readTime(latestRead.readAt))}</small>` : ""}
        <footer><span>${esc(item.source || "مصدر غير مضاف")}</span><button type="button" class="text-action" data-action="copy-dua" data-id="${esc(item.id)}">${icon("copy", 15)} نسخ</button></footer>
        <button type="button" class="primary-button dua-read-button" data-action="mark-dua-read" data-id="${esc(item.id)}">${icon("book-check", 16)} قرأت الدعاء</button>
      </article>`;
    }).join("") : empty("لا توجد أدعية محفوظة", "أضف نصًا من مصدر موثوق.", "heart-handshake")}</div>`;
}
