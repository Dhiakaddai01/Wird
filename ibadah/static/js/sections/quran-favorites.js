import { esc, number, icon, empty } from "../common.js";

export function toggleFavorite(itemsValue, verse, at = new Date()) {
  const items = Array.isArray(itemsValue) ? [...itemsValue] : [];
  const id = `${verse.surah}:${verse.ayah}`;
  const index = items.findIndex(item => item.id === id);
  if (index >= 0) {
    items.splice(index, 1);
    return items;
  }
  items.unshift({
    id,
    surah: verse.surah,
    surahNumber: Number(verse.surahNumber) || 0,
    ayah: Number(verse.ayah),
    text: String(verse.text || ""),
    category: String(verse.category || ""),
    addedAt: at.toISOString(),
  });
  return items;
}

export function render({ state }) {
  const favorites = state["quran/favorites"] || [];
  const preferences = state["settings/preferences"] || {};
  const layout = preferences.favoriteVerseLayout === "list" ? "list" : "grid";
  return `<section class="quran-favorites-page"><header class="section-head"><div><span class="eyebrow">آيات اخترتها للرجوع إليها</span><h2 class="section-title">الآيات المفضلة</h2></div><span class="quran-favorite-total">${number(favorites.length)} آية</span></header>
    <div class="quran-favorite-view-switch" role="group" aria-label="طريقة عرض الآيات المفضلة"><button type="button" data-action="favorite-verse-layout" data-id="grid" aria-pressed="${layout === "grid"}">${icon("layout-grid", 16)} شبكة</button><button type="button" data-action="favorite-verse-layout" data-id="list" aria-pressed="${layout === "list"}">${icon("list", 16)} قائمة تفصيلية</button></div>
    ${favorites.length ? `<div class="quran-favorite-grid is-${layout}">${favorites.map(verse => `<article class="quran-favorite-card glass-panel"><header><span>${icon("book-open-check", 15)} ${esc(verse.category || "آية مفضلة")}</span><button class="icon-button small-icon is-favorite" type="button" data-action="toggle-verse-favorite" data-id="${esc(verse.id)}" aria-label="إزالة الآية من المفضلة" title="إزالة من المفضلة">${icon("heart", 16)}</button></header><p>${esc(verse.text)}</p><footer><span>سورة ${esc(verse.surah)} · الآية ${number(verse.ayah)}</span><button class="text-action" type="button" data-action="copy-favorite-verse" data-id="${esc(verse.id)}">${icon("copy", 14)} نسخ</button></footer></article>`).join("")}</div>` : empty("لم تحفظ آيات بعد", "اضغط القلب بجانب أي آية في مكتبة الصفحة الرئيسية لتظهر هنا.", "heart")}
  </section>`;
}
