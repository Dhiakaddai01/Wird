export const sections = [
  ["home", "مساحة اليوم", "house"], ["dhikr", "المسبحة", "circle-dot"], ["dua", "الأدعية", "heart-handshake"],
  ["challenges", "التحديات", "flag-triangle-right"], ["reflections", "التأملات", "sparkles"],
  ["achievements", "الإنجازات", "award"], ["calendar", "تقويم الأنشطة", "calendar-days"], ["quran-favorites", "الآيات المفضلة", "heart"], ["daily-plan", "يومي", "list-check"],
  ["ideas", "مسودة الأفكار", "notebook-pen"], ["shares", "مشاركاتي", "share-2"], ["ai-assistant", "مساعد وِرد", "bot"], ["hadiths", "الأحاديث النبوية", "book-open-check"], ["usage", "إحصاءات الاستخدام", "chart-column"], ["private-worship", "العبادات السرية", "moon-star"], ["profile", "بطاقة المسلم", "id-card"], ["settings", "الإعدادات", "settings-2"]
];
export const $ = (selector, root = document) => root.querySelector(selector);
export const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];
export const esc = value => String(value ?? "").replace(/[&<>"']/g, char => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[char]);
export const number = value => new Intl.NumberFormat("ar").format(Number(value) || 0);
export const today = () => new Date().toISOString().slice(0, 10);
export const localToday = () => { const date = new Date(); return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`; };
export const dateLabel = value => new Date(`${value}T12:00:00`).toLocaleDateString("ar", { day: "numeric", month: "long" });
export const uid = prefix => `${prefix}-${globalThis.crypto?.randomUUID?.() || `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`}`;
export const icon = (name, size = 18) => `<i data-lucide="${esc(name)}" style="width:${size}px;height:${size}px"></i>`;
export function sectionVisual(file, alt, credit, source) {
  return `<figure class="section-visual"><img src="/static/section-images/${esc(file)}" alt="${esc(alt)}" loading="lazy"><span class="section-visual-mark" aria-hidden="true">۞</span><figcaption><a href="${esc(source)}" target="_blank" rel="noopener noreferrer">${esc(credit)}</a></figcaption></figure>`;
}
export function empty(title, detail, iconName = "sparkles") { return `<div class="empty-state">${icon(iconName, 27)}<strong>${esc(title)}</strong>${esc(detail)}</div>`; }
export function detailPills(items) {
  return `<div class="page-detail-pills" aria-label="ملخص القسم">${items.map(([glyph, label, value]) => `<span class="page-detail-pill">${icon(glyph, 14)}<small>${esc(label)}</small><strong>${esc(value)}</strong></span>`).join("")}</div>`;
}
export const saveResources = {
  dhikr: "dhikr/counters", dua: "dua/items", challenges: "challenges/active", reflections: "reflections/reflections", "daily-plan": "daily-plan/plan",
  achievements: "achievements/badges", calendar: "calendar/events", "quran-favorites": "quran/favorites", ideas: "ideas/notes", profile: "profile/user_stats", settings: "settings/preferences"
};
