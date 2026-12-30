import { esc, number, icon, sectionVisual } from "../common.js";
import { generateAchievements } from "../achievement-ai.js";

const groups = [
  ["worship", "العبادة وقراءة الدعاء", "heart-handshake"],
  ["life", "الحياة اليومية", "sun"],
  ["consistency", "المواظبة", "calendar-check"],
  ["dhikr", "الذكر", "circle-dot"],
  ["app", "خطوات في وِرد", "sparkles"],
];
const difficultyNames = { "سهل": "سهل", "متوسط": "متوسط", "صعب": "صعب" };
const difficultyClasses = { "سهل": "easy", "متوسط": "medium", "صعب": "hard" };

export function render({ state }) {
  const badges = generateAchievements(state).catalog;
  const earned = badges.filter(item => item.done).length;
  const stored = state["achievements/badges"] || [];
  return `<div class="section-head"><div><span class="eyebrow">أثر خطواتك الصغيرة</span><h2 class="section-title">الإنجازات</h2></div>${icon("award", 23)}</div>${sectionVisual("achievement-tile.jpg", "فسيفساء هندسية إسلامية", "MarcCooperUK · CC BY 2.0", "https://commons.wikimedia.org/wiki/File:Mosaic_-_Mosqu%C3%A9e_de_Paris_(cropped).jpg")}<section class="achievement-summary glass-panel"><div class="achievement-orbit"><strong>${number(earned)}</strong><small>من ${number(badges.length)}</small></div><div><b>خطواتك الموثقة</b><p>${number(stored.length)} إنجازًا محفوظًا · مستويات متدرجة</p></div></section>
  <div class="achievement-groups">${groups.map(([category, label, glyph], index) => {
    const items = badges.filter(item => item.category === category);
    if (!items.length) return "";
    const groupEarned = items.filter(item => item.done).length;
    return `<details class="achievement-group fold-section" ${index === 0 ? "open" : ""}><summary><span>${icon(glyph, 17)}<strong>${label}</strong><small>${number(groupEarned)} / ${number(items.length)}</small></span>${icon("chevron-down", 16)}</summary><div class="badge-list">${items.map(item => { const difficulty = difficultyClasses[item.difficulty] || "medium"; const difficultyLabel = difficultyNames[item.difficulty] || "متوسط"; return `<article class="badge-item glass-panel ${item.done ? "earned" : "locked"}" data-hold-type="badge" data-hold-id="${esc(item.id)}"><span class="badge-glyph">${icon(item.done ? "badge-check" : "lock-keyhole", 21)}</span><span><strong>${esc(item.title)}</strong><small>${esc(item.description)}</small></span><span class="badge-difficulty badge-difficulty--${difficulty}" title="الصعوبة: ${difficultyLabel}" aria-label="الصعوبة: ${difficultyLabel}"><i></i></span></article>`; }).join("")}</div></details>`;
  }).join("")}</div>`;
}
