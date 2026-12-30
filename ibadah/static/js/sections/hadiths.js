import { esc, number, icon } from "../common.js";

let content = null;
let loadStarted = false;
let layout = "grid";

export function mergeImportedHadiths(base, records) {
  const categories = base.categories.map(category => ({ ...category, hadiths: [...category.hadiths] }));
  const unmatched = [];
  for (const hadith of Array.isArray(records) ? records : []) {
    if (!hadith || !hadith.id || !hadith.text) continue;
    const reference = categories.flatMap(category => category.hadiths)
      .find(item => item.id === hadith.matchedHadithId);
    if (reference) {
      reference.importedImages = [...(reference.importedImages || []), hadith.image].filter(Boolean);
      continue;
    }
    unmatched.push(hadith);
  }
  if (unmatched.length) {
    categories.push({
      id: `imported-${categories.length}`,
      title: "الأحاديث المضافة",
      icon: "images",
      hadiths: unmatched,
    });
  }
  return { ...base, categories };
}

function loadContent() {
  if (loadStarted) return;
  loadStarted = true;
  fetch("/static/data/hadiths.json")
    .then(response => {
      if (!response.ok) throw new Error("تعذر تحميل ملف الأحاديث");
      return response.json();
    })
    .then(data => {
      if (!Array.isArray(data.categories) || !data.categories.every(category => Array.isArray(category.hadiths))) {
        throw new Error("تنسيق ملف الأحاديث غير صالح");
      }
      content = data;
      window.dispatchEvent(new Event("wird:hadiths-loaded"));
    })
    .catch(() => {
      loadStarted = false;
    });
}

function renderCard(hadith, index) {
  const sources = (hadith.sources || []).map(source => `${esc(source.collection)} · ${esc(source.number)}`).join("، ");
  const photos = [...(hadith.importedImages || []), hadith.image].filter(Boolean);
  const details = [
    ["الراوي", hadith.narrator],
    ["رواه", sources],
    ["الدرجة", hadith.grade],
  ].filter(([, value]) => String(value || "").trim());
  const treatment = ["gold", "green", "line"][index % 3];
  return `<article class="hadith-card hadith-card--${treatment}" data-category="${esc(hadith.category)}">
    ${photos.map((image, photoIndex) => `<img class="hadith-image" src="${esc(image)}" alt="صورة الحديث المرفقة ${number(photoIndex + 1)}" loading="lazy">`).join("")}
    <div class="hadith-card-top"><span>${icon("quote", 17)}</span><small>${esc(hadith.category)}</small></div>
    <p class="hadith-text">${esc(hadith.text)}</p>
    <div class="hadith-divider" aria-hidden="true"><span></span><i>۞</i><span></span></div>
    ${details.length ? `<dl class="hadith-details">${details.map(([label, value]) => `<div><dt>${label}</dt><dd>${esc(value)}</dd></div>`).join("")}</dl>` : ""}
  </article>`;
}

export function setLayout(nextLayout) {
  if (["grid", "list", "stories"].includes(nextLayout)) layout = nextLayout;
}

export function render({ state = {} } = {}) {
  if (!content) {
    loadContent();
    return `<section class="hadith-page"><header class="section-head"><div><span class="eyebrow">من جوامع الكلم</span><h2 class="section-title">الأحاديث النبوية</h2></div>${icon("book-open-check", 25)}</header><p class="hadith-loading" role="status">جارٍ تحميل الأحاديث…</p></section>`;
  }

  const pageContent = mergeImportedHadiths(content, state["hadiths/custom"]);
  const total = pageContent.categories.reduce((sum, category) => sum + category.hadiths.length, 0);
  return `<section class="hadith-page">
    <header class="section-head"><div><span class="eyebrow">من جوامع الكلم</span><h2 class="section-title">الأحاديث النبوية</h2></div><span class="hadith-total">${number(total)} حديث</span></header>
    <p class="hadith-intro">متون مختارة مع الراوي والتخريج ودرجة الحديث.</p>
    <div class="hadith-manual-tools"><button type="button" class="secondary-button" data-action="add-hadith">${icon("plus", 17)} إضافة حديث</button></div>
    <div class="hadith-view-switch" role="group" aria-label="طريقة عرض الأحاديث">
      <button type="button" data-action="hadith-layout" data-id="grid" aria-pressed="${layout === "grid"}">${icon("layout-grid", 16)} شبكة</button>
      <button type="button" data-action="hadith-layout" data-id="list" aria-pressed="${layout === "list"}">${icon("list", 16)} قائمة</button>
      <button type="button" data-action="hadith-layout" data-id="stories" aria-pressed="${layout === "stories"}">${icon("gallery-horizontal", 16)} قصصي</button>
    </div>
    ${pageContent.categories.map(category => `<section class="hadith-category"><div class="hadith-category-heading"><h3>${icon(category.icon || "book-open-check", 17)} ${esc(category.title)}</h3><span>${number(category.hadiths.length)}</span></div><div class="hadith-grid is-${layout}">${category.hadiths.map(renderCard).join("")}</div></section>`).join("")}
  </section>`;
}