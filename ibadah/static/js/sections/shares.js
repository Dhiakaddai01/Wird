import { esc, icon, empty } from "../common.js";

const destinations = [
  ["ideas", "مسودة الأفكار"],
  ["dua", "الأدعية"],
  ["dhikr", "المسبحة"],
  ["reflections", "التأملات"],
];

function safeUrl(value) {
  try {
    const parsed = new URL(value);
    return ["http:", "https:"].includes(parsed.protocol) ? parsed.href : "";
  } catch {
    return "";
  }
}

function sharedUrl(item) {
  const direct = safeUrl(item.url);
  if (direct) return direct;
  const matches = String(item.text || "").match(/https?:\/\/[^\s<>"']+/g) || [];
  for (const match of matches) {
    const candidate = safeUrl(match.replace(/[),.!?،؛]+$/u, ""));
    if (candidate) return candidate;
  }
  return "";
}

function copyText(item, url = sharedUrl(item)) {
  const text = String(item.text || "").trim();
  const withoutUrl = url ? text.replace(url, "").trim() : text;
  return [withoutUrl, url].filter(Boolean).join("\n");
}

function field(label, name, value, type = "text", required = true) {
  const requiredAttribute = required ? "required" : "";
  return `<label><span>${label}</span>${type === "textarea" ? `<textarea data-share-field="${name}" ${requiredAttribute}>${esc(value)}</textarea>` : `<input data-share-field="${name}" type="${type}" value="${esc(value)}" ${requiredAttribute} ${type === "number" ? 'min="1" max="1000000" step="1"' : ""}>`}</label>`;
}

export function renderDestinationFields(item, destination) {
  const url = sharedUrl(item);
  const body = copyText(item, url);
  const title = item.title || body.split("\n")[0] || "مشاركة واردة";
  if (destination === "ideas") {
    return `${field("عنوان المسودة", "title", title)}${field("النص", "body", body, "textarea", false)}`;
  }
  if (destination === "dua") {
    return `${field("عنوان الدعاء", "title", title)}${field("الفئة", "category", "مشاركة واردة")}${field("نص الدعاء", "text", body, "textarea")}${field("المصدر", "source", url || "مشاركة من الهاتف")}`;
  }
  if (destination === "dhikr") {
    return `${field("اسم الذكر", "name", (item.text || title).slice(0, 120))}${field("هدف التكرار", "goal", "33", "number")}`;
  }
  if (destination === "reflections") {
    return `${field("الآية أو المقطع", "verse", title)}${field("المرجع", "reference", url || "مشاركة واردة")}${field("تأملك", "text", body, "textarea", false)}`;
  }
  return "";
}

function attachmentMarkup(file) {
  const href = `/shared-media/${encodeURIComponent(file.id)}`;
  if ((file.mimeType || "").startsWith("image/")) {
    return `<a class="share-image" href="${href}" target="_blank" rel="noopener noreferrer"><img src="${href}" alt="${esc(file.name || "صورة مرفقة")}" loading="lazy"></a>`;
  }
  return `<a class="share-file" href="${href}" download="${esc(file.name || "ملف مرفق")}">${icon("paperclip", 17)}<span>${esc(file.name || "ملف مرفق")}</span><small>${esc(file.mimeType || "ملف")}</small></a>`;
}

export function render({ state }) {
  const items = state["shares/items"] || [];
  const images = items.reduce((count, item) => count + (item.attachments || []).filter(file => (file.mimeType || "").startsWith("image/")).length, 0);
  const links = items.filter(item => sharedUrl(item)).length;
  return `<div class="section-head"><div><span class="eyebrow">كل ما أرسلته إلى وِرد</span><h2 class="section-title">مشاركاتي</h2></div><div class="share-counts"><span>${items.length} مشاركة</span><span>${images} صورة</span><span>${links} رابط</span></div></div>
    <p class="page-intro">احفظ الوارد هنا، أو أضف نسخة نصية منه إلى قسم آخر.</p>
    ${items.length ? `<div class="shares-list">${items.map(item => {
      const files = Array.isArray(item.attachments) ? item.attachments : [];
      const url = sharedUrl(item);
      const text = copyText(item, url).replace(url, "").trim();
      const savedLabel = destinations.find(([id]) => id === item.savedTo)?.[1];
      return `<article class="share-card glass-panel" data-share-card="${esc(item.id)}">
        <header class="share-card-head"><span>${icon(files.length ? "paperclip" : url ? "link-2" : "share-2", 16)}${esc(item.receivedAt ? new Date(item.receivedAt).toLocaleDateString("ar", { day: "numeric", month: "short", year: "numeric" }) : "مشاركة واردة")}</span><button class="icon-button small-icon" type="button" data-action="delete-share" data-id="${esc(item.id)}" aria-label="حذف المشاركة" title="حذف المشاركة">${icon("trash-2", 15)}</button></header>
        <h3>${esc(item.title || "مشاركة جديدة")}</h3>
        ${text ? `<p class="share-text">${esc(text)}</p>` : ""}
        ${url ? `<a class="share-source-link" href="${esc(url)}" target="_blank" rel="noopener noreferrer">${icon("external-link", 15)} فتح الرابط الأصلي</a>` : ""}
        ${url && !files.length ? `<p class="share-link-note">وصل رابط المنشور فقط، وليس ملف الصورة. استخدم مشاركة الصورة نفسها من التطبيق المصدر لإرفاقها.</p>` : ""}
        ${files.length ? `<div class="share-attachments">${files.map(attachmentMarkup).join("")}</div>` : ""}
        <div class="share-save-row"><label><span>حفظ نسخة في</span><select data-share-destination="${esc(item.id)}"><option value="shares" ${!item.savedTo || item.savedTo === "shares" ? "selected" : ""}>مشاركاتي فقط</option>${destinations.map(([id, label]) => `<option value="${id}" ${item.savedTo === id ? "selected" : ""}>${label}</option>`).join("")}</select></label><button class="secondary-button" type="button" data-action="save-share-to-section" data-id="${esc(item.id)}">${icon("folder-input", 16)} حفظ نسخة</button></div>
        <div class="share-destination-fields">${renderDestinationFields(item, item.savedTo || "shares")}</div>
        ${savedLabel ? `<small class="share-saved-status">حُفظت نسخة أيضًا في ${esc(savedLabel)}</small>` : ""}
      </article>`;
    }).join("")}</div>` : empty("لا توجد مشاركات بعد", "شارك نصًا أو رابطًا أو ملفًا من هاتفك إلى وِرد.", "share-2")}`;
}
