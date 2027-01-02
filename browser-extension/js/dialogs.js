// All modals, bottom sheets, context menus, templates, and edit dialogs

import { icon, glyphIcon } from "./icons.js";
import { ENABLED_ROUTES, routeLabel, trLang } from "./i18n.js";
import { formatNumber, escapeHtml } from "./formatting.js";
import {
  CHALLENGE_CATEGORIES,
  CHALLENGE_FREQUENCIES,
  CHALLENGE_TEMPLATES,
  WEEKDAY_OPTIONS,
  challengeCategoryLabel,
  formatScheduledDaysLabel
} from "./domain.js";

export function renderModal(ctx) {
  const { modal, appState, lang } = ctx;
  if (!modal) return "";
  const isEn = lang === "en";
  const t = (ar, en) => trLang(lang, ar, en);

  if (modal.type === "sections") {
    const items = ENABLED_ROUTES.filter((r) => r.id !== "settings");
    return `
      <div class="modal-backdrop sheet" data-action="close-modal-bg">
        <div class="modal-panel">
          <div class="sheet-handle"></div>
          <div class="row-between">
            <h3 class="modal-title">${escapeHtml(t("كل الأقسام", "All Sections"))}</h3>
            <button class="icon-btn" data-action="close-modal">${icon("close", 19)}</button>
          </div>
          <div class="sections-grid">
            ${items.map((r) => `
              <button class="section-picker-tile ${ctx.route === r.id ? "active" : ""}" data-action="nav" data-route="${escapeHtml(r.id)}">
                ${glyphIcon(r.glyph, ctx.route === r.id, 20)}
                <span>${escapeHtml(routeLabel(r.id, lang))}</span>
              </button>
            `).join("")}
            <button class="section-picker-tile ${ctx.route === "settings" ? "active" : ""}" data-action="nav" data-route="settings">
              ${glyphIcon("settings-2", ctx.route === "settings", 20)}
              <span>${escapeHtml(t("الإعدادات", "Settings"))}</span>
            </button>
          </div>
        </div>
      </div>
    `;
  }

  if (modal.type === "menu") {
    const { itemType, itemId } = modal;
    let buttons = "";
    if (itemType === "counter") {
      buttons = `
        <button class="menu-action-btn" data-action="menu-edit-dhikr" data-id="${escapeHtml(itemId)}">${icon("qalam", 18)}<span>${escapeHtml(t("تعديل العداد", "Edit counter"))}</span></button>
        <button class="menu-action-btn" data-action="open-reminder" data-kind="dhikr" data-id="${escapeHtml(itemId)}">${icon("bell", 18)}<span>${escapeHtml(t("ضبط تذكير", "Set reminder"))}</span></button>
        <button class="menu-action-btn" data-action="dhikr-reset" data-id="${escapeHtml(itemId)}">${icon("refresh", 18)}<span>${escapeHtml(t("تصفير الدورة", "Reset round"))}</span></button>
        <button class="menu-action-btn danger" data-action="dhikr-delete" data-id="${escapeHtml(itemId)}">${icon("trash", 18)}<span>${escapeHtml(t("حذف العداد", "Delete counter"))}</span></button>
      `;
    } else if (itemType === "dua") {
      buttons = `
        <button class="menu-action-btn" data-action="menu-edit-dua" data-id="${escapeHtml(itemId)}">${icon("qalam", 18)}<span>${escapeHtml(t("تعديل الدعاء", "Edit dua"))}</span></button>
        <button class="menu-action-btn" data-action="open-reminder" data-kind="dua" data-id="${escapeHtml(itemId)}">${icon("bell", 18)}<span>${escapeHtml(t("ضبط تذكير", "Set reminder"))}</span></button>
        <button class="menu-action-btn danger" data-action="dua-delete" data-id="${escapeHtml(itemId)}">${icon("trash", 18)}<span>${escapeHtml(t("حذف الدعاء", "Delete dua"))}</span></button>
      `;
    } else if (itemType === "challenge") {
      const c = appState.challenges.find((x) => x.id === itemId);
      buttons = `
        <button class="menu-action-btn" data-action="menu-edit-challenge" data-id="${escapeHtml(itemId)}">${icon("qalam", 18)}<span>${escapeHtml(t("تعديل التحدي", "Edit challenge"))}</span></button>
        <button class="menu-action-btn" data-action="challenge-undo" data-id="${escapeHtml(itemId)}">${icon("undo", 18)}<span>${escapeHtml(t("تراجع عن تسجيل اليوم", "Undo today's log"))}</span></button>
        <button class="menu-action-btn" data-action="challenge-pause" data-id="${escapeHtml(itemId)}">${icon(c?.paused ? "play" : "pause", 18)}<span>${escapeHtml(c?.paused ? t("استئناف التحدي", "Resume challenge") : t("إيقاف مؤقت", "Pause challenge"))}</span></button>
        <button class="menu-action-btn danger" data-action="challenge-delete" data-id="${escapeHtml(itemId)}">${icon("trash", 18)}<span>${escapeHtml(t("حذف التحدي", "Delete challenge"))}</span></button>
      `;
    } else if (itemType === "note") {
      buttons = `
        <button class="menu-action-btn" data-action="note-pin" data-id="${escapeHtml(itemId)}">${icon("pin", 18)}<span>${escapeHtml(t("تثبيت / إلغاء التثبيت", "Pin / Unpin"))}</span></button>
        <button class="menu-action-btn danger" data-action="note-delete" data-id="${escapeHtml(itemId)}">${icon("trash", 18)}<span>${escapeHtml(t("حذف المسودة", "Delete note"))}</span></button>
      `;
    } else if (itemType === "hadith") {
      buttons = `
        <button class="menu-action-btn" data-action="menu-edit-hadith" data-id="${escapeHtml(itemId)}">${icon("qalam", 18)}<span>${escapeHtml(t("تعديل الحديث", "Edit hadith"))}</span></button>
        <button class="menu-action-btn danger" data-action="hadith-delete" data-id="${escapeHtml(itemId)}">${icon("trash", 18)}<span>${escapeHtml(t("حذف الحديث", "Delete hadith"))}</span></button>
      `;
    }
    return `
      <div class="modal-backdrop sheet" data-action="close-modal-bg">
        <div class="modal-panel">
          <div class="sheet-handle"></div>
          <div class="row-between">
            <h3 class="modal-title">${escapeHtml(t("خيارات", "Options"))}</h3>
            <button class="icon-btn" data-action="close-modal">${icon("close", 19)}</button>
          </div>
          <div class="col-gap">${buttons}</div>
        </div>
      </div>
    `;
  }

  if (modal.type === "dhikr-edit") {
    const item = modal.editId ? appState.dhikrCounters.find((c) => c.id === modal.editId) : null;
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <form class="modal-panel" data-form="dhikr">
          <input type="hidden" name="editId" value="${escapeHtml(item?.id || "")}" />
          <h3 class="modal-title">${escapeHtml(item ? t("تعديل الذكر", "Edit Dhikr") : t("إضافة ذكر جديد", "Add New Dhikr"))}</h3>
          <div class="field">
            <label class="field-label">${escapeHtml(t("اسم الذكر", "Dhikr phrase"))}</label>
            <input class="field-input" name="name" required value="${escapeHtml(item?.name || "")}" placeholder="${escapeHtml(t("مثال: سبحان الله وبحمده", "e.g. SubhanAllah wa bihamdihi"))}" />
          </div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("الهدف اليومي", "Daily goal"))}</label>
            <input class="field-input" name="goal" type="number" min="1" max="10000" required value="${escapeHtml(item?.goal || 33)}" />
          </div>
          <div class="filter-wrap">
            ${[33, 99, 100, 1000].map((g) => `<button type="button" class="chip" data-action="preset-goal" data-val="${g}">${formatNumber(g, lang)}</button>`).join("")}
          </div>
          <div class="row-gap">
            <button type="submit" class="btn-accent flex-1">${escapeHtml(t("حفظ", "Save"))}</button>
            <button type="button" class="btn-soft" data-action="close-modal">${escapeHtml(t("إلغاء", "Cancel"))}</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.type === "dua-edit") {
    const item = modal.editId ? appState.duaItems.find((d) => d.id === modal.editId) : null;
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <form class="modal-panel" data-form="dua">
          <input type="hidden" name="editId" value="${escapeHtml(item?.id || "")}" />
          <h3 class="modal-title">${escapeHtml(item ? t("تعديل الدعاء", "Edit Dua") : t("إضافة دعاء", "Add Dua"))}</h3>
          <div class="field">
            <label class="field-label">${escapeHtml(t("العنوان", "Title"))}</label>
            <input class="field-input" name="title" required value="${escapeHtml(item?.title || "")}" />
          </div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("التصنيف", "Category"))}</label>
            <input class="field-input" name="category" required value="${escapeHtml(item?.category || t("دعاء", "Dua"))}" />
          </div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("نص الدعاء", "Supplication text"))}</label>
            <textarea class="field-textarea" name="text" rows="3" required>${escapeHtml(item?.text || "")}</textarea>
          </div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("المصدر", "Source"))}</label>
            <input class="field-input" name="source" required value="${escapeHtml(item?.source || t("دعاء مأثور", "Authenticated dua"))}" />
          </div>
          <div class="row-gap">
            <button type="submit" class="btn-accent flex-1">${escapeHtml(t("حفظ", "Save"))}</button>
            <button type="button" class="btn-soft" data-action="close-modal">${escapeHtml(t("إلغاء", "Cancel"))}</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.type === "challenge-edit") {
    const item = modal.editId ? appState.challenges.find((c) => c.id === modal.editId) : null;
    const sched = new Set(item?.scheduledDays || [1, 2, 3, 4, 5, 6, 7]);
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <form class="modal-panel" data-form="challenge">
          <input type="hidden" name="editId" value="${escapeHtml(item?.id || "")}" />
          <h3 class="modal-title">${escapeHtml(item ? t("تعديل التحدي", "Edit Challenge") : t("تحدي جديد", "New Challenge"))}</h3>
          <div class="field">
            <label class="field-label">${escapeHtml(t("عنوان التحدي", "Challenge title"))}</label>
            <input class="field-input" name="title" required value="${escapeHtml(item?.title || "")}" />
          </div>
          <div class="stats-grid-2">
            <div class="field">
              <label class="field-label">${escapeHtml(t("التصنيف", "Category"))}</label>
              <select class="field-select" name="category">
                ${Object.entries(CHALLENGE_CATEGORIES).map(([k, v]) => `<option value="${k}" ${(item?.category || "dhikr") === k ? "selected" : ""}>${escapeHtml(isEn ? v.en : v.ar)}</option>`).join("")}
              </select>
            </div>
            <div class="field">
              <label class="field-label">${escapeHtml(t("النمط", "Frequency"))}</label>
              <select class="field-select" name="frequency">
                ${Object.entries(CHALLENGE_FREQUENCIES).map(([k, v]) => `<option value="${k}" ${(item?.frequency || "daily") === k ? "selected" : ""}>${escapeHtml(isEn ? v.en : v.ar)}</option>`).join("")}
              </select>
            </div>
          </div>
          <div class="stats-grid-2">
            <div class="field">
              <label class="field-label">${escapeHtml(t("المدة / الهدف", "Duration / Goal"))}</label>
              <input class="field-input" name="duration" type="number" min="1" max="365" required value="${escapeHtml(item?.duration || 30)}" />
            </div>
            <div class="field">
              <label class="field-label">${escapeHtml(t("مرات باليوم/الأسبوع", "Per period"))}</label>
              <input class="field-input" name="targetPerPeriod" type="number" min="1" max="50" required value="${escapeHtml(item?.targetPerPeriod || 1)}" />
            </div>
          </div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("الأيام المجدولة (للنمط اليومي)", "Scheduled days (daily)"))}</label>
            <div class="filter-wrap">
              ${WEEKDAY_OPTIONS.map((w) => `
                <label class="chip ${sched.has(w.iso) ? "selected" : ""}" style="cursor:pointer">
                  <input type="checkbox" name="days" value="${w.iso}" ${sched.has(w.iso) ? "checked" : ""} hidden />
                  <span>${escapeHtml(isEn ? w.en : w.ar)}</span>
                </label>
              `).join("")}
            </div>
          </div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("ملاحظة", "Note"))}</label>
            <input class="field-input" name="note" value="${escapeHtml(item?.note || "")}" />
          </div>
          <div class="row-gap">
            <button type="submit" class="btn-accent flex-1">${escapeHtml(t("حفظ", "Save"))}</button>
            <button type="button" class="btn-soft" data-action="close-modal">${escapeHtml(t("إلغاء", "Cancel"))}</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.type === "templates") {
    return `
      <div class="modal-backdrop sheet" data-action="close-modal-bg">
        <div class="modal-panel">
          <div class="sheet-handle"></div>
          <div class="row-between">
            <h3 class="modal-title">${escapeHtml(t("قوالب التحديات الجاهزة", "Challenge Templates"))}</h3>
            <button class="icon-btn" data-action="close-modal">${icon("close", 19)}</button>
          </div>
          <div class="col-gap">
            ${CHALLENGE_TEMPLATES.map((tpl) => {
              const title = isEn && tpl.titleEn ? tpl.titleEn : tpl.title;
              const sub = isEn && tpl.subtitleEn ? tpl.subtitleEn : tpl.subtitle;
              const daysTxt = tpl.frequency === "daily" ? formatScheduledDaysLabel(tpl.scheduledDays, lang) : `${formatNumber(tpl.duration, lang)} ${isEn ? "goal" : "هدف"}`;
              return `
                <div class="surface-card" style="padding:11px;gap:6px">
                  <div class="row-between" style="align-items:flex-start">
                    <div class="flex-1">
                      <div class="bold" style="font-size:14px">${escapeHtml(title)}</div>
                      <div class="tiny-text muted">${escapeHtml(sub)}</div>
                      <div class="row-wrap" style="gap:5px;margin-top:4px">
                        <span class="badge gold">${escapeHtml(challengeCategoryLabel(tpl.category, lang))}</span>
                        <span class="badge">${escapeHtml(daysTxt)}</span>
                      </div>
                    </div>
                    <button class="btn-accent" style="min-height:34px;padding:0 12px;font-size:12px" data-action="add-template" data-id="${escapeHtml(tpl.id)}">${escapeHtml(t("إضافة", "Add"))}</button>
                  </div>
                </div>
              `;
            }).join("")}
          </div>
        </div>
      </div>
    `;
  }

  if (modal.type === "idea-add") {
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <form class="modal-panel" data-form="idea">
          <h3 class="modal-title">${escapeHtml(t("مسودة جديدة", "New Idea"))}</h3>
          <div class="field">
            <label class="field-label">${escapeHtml(t("العنوان", "Title"))}</label>
            <input class="field-input" name="title" required />
          </div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("نص الفكرة", "Details"))}</label>
            <textarea class="field-textarea" name="body" rows="4"></textarea>
          </div>
          <div class="row-gap">
            <button type="submit" class="btn-accent flex-1">${escapeHtml(t("حفظ", "Save"))}</button>
            <button type="button" class="btn-soft" data-action="close-modal">${escapeHtml(t("إلغاء", "Cancel"))}</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.type === "hadith-edit") {
    const item = modal.editId ? appState.hadithsCustom.find((h) => h.id === modal.editId) : null;
    const sourcesStr = (item?.sources || []).map((s) => `${s.collection}${s.number ? ` · ${s.number}` : ""}`).join("\n");
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <form class="modal-panel" data-form="hadith">
          <input type="hidden" name="editId" value="${escapeHtml(item?.id || "")}" />
          <h3 class="modal-title">${escapeHtml(item ? t("تعديل الحديث", "Edit Hadith") : t("إضافة حديث", "Add Hadith"))}</h3>
          <div class="field">
            <label class="field-label">${escapeHtml(t("نص الحديث", "Hadith text"))}</label>
            <textarea class="field-textarea" name="text" rows="4" required>${escapeHtml(item?.text || "")}</textarea>
          </div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("الباب / التصنيف", "Category"))}</label>
            <input class="field-input" name="category" value="${escapeHtml(item?.category || t("الأحاديث المضافة", "Added Hadiths"))}" />
          </div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("الراوي", "Narrator"))}</label>
            <input class="field-input" name="narrator" value="${escapeHtml(item?.narrator || "")}" />
          </div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("المصادر (سطر لكل مصدر)", "Sources (one per line)"))}</label>
            <textarea class="field-textarea" name="sources" rows="2" placeholder="صحيح البخاري · 1">${escapeHtml(sourcesStr)}</textarea>
          </div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("الدرجة", "Grade"))}</label>
            <input class="field-input" name="grade" value="${escapeHtml(item?.grade || t("صحيح", "Sahih"))}" />
          </div>
          <div class="row-gap">
            <button type="submit" class="btn-accent flex-1">${escapeHtml(t("حفظ", "Save"))}</button>
            <button type="button" class="btn-soft" data-action="close-modal">${escapeHtml(t("إلغاء", "Cancel"))}</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.type === "share-add") {
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <form class="modal-panel" data-form="share">
          <h3 class="modal-title">${escapeHtml(t("إضافة مشاركة يدوياً", "Add Share Manually"))}</h3>
          <div class="field">
            <label class="field-label">${escapeHtml(t("العنوان (اختياري)", "Title (optional)"))}</label>
            <input class="field-input" name="title" />
          </div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("النص أو الرابط", "Text or link"))}</label>
            <textarea class="field-textarea" name="text" rows="4" required></textarea>
          </div>
          <div class="row-gap">
            <button type="submit" class="btn-accent flex-1">${escapeHtml(t("حفظ", "Save"))}</button>
            <button type="button" class="btn-soft" data-action="close-modal">${escapeHtml(t("إلغاء", "Cancel"))}</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.type === "profile-edit") {
    const p = appState.profile || {};
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <form class="modal-panel" data-form="profile">
          <h3 class="modal-title">${escapeHtml(t("تعديل بطاقة المسلم", "Edit Muslim Card"))}</h3>
          <div class="field"><label class="field-label">${escapeHtml(t("الاسم", "Name"))}</label><input class="field-input" name="name" value="${escapeHtml(p.name || "")}" /></div>
          <div class="field"><label class="field-label">${escapeHtml(t("الصفة", "Title"))}</label><input class="field-input" name="title" value="${escapeHtml(p.title || "")}" /></div>
          <div class="field"><label class="field-label">${escapeHtml(t("الشعار أو الآية القريبة", "Motto"))}</label><input class="field-input" name="motto" value="${escapeHtml(p.motto || "")}" /></div>
          <div class="field"><label class="field-label">${escapeHtml(t("نبذة", "About"))}</label><textarea class="field-textarea" name="about" rows="3">${escapeHtml(p.about || "")}</textarea></div>
          <div class="row-gap">
            <button type="submit" class="btn-accent flex-1">${escapeHtml(t("حفظ", "Save"))}</button>
            <button type="button" class="btn-soft" data-action="close-modal">${escapeHtml(t("إلغاء", "Cancel"))}</button>
          </div>
        </form>
      </div>
    `;
  }

  if (modal.type === "reminder") {
    const { kind, itemId, title, body } = modal;
    const existing = (appState.reminders || []).find((r) => r.kind === kind && r.itemId === itemId && r.enabled);
    return `
      <div class="modal-backdrop" data-action="close-modal-bg">
        <form class="modal-panel" data-form="reminder">
          <input type="hidden" name="kind" value="${escapeHtml(kind)}" />
          <input type="hidden" name="itemId" value="${escapeHtml(itemId)}" />
          <h3 class="modal-title">${escapeHtml(t("ضبط تذكير محلي", "Set Local Reminder"))}</h3>
          <div class="field"><label class="field-label">${escapeHtml(t("العنوان", "Title"))}</label><input class="field-input" name="title" required value="${escapeHtml(existing?.title || title)}" /></div>
          <div class="field"><label class="field-label">${escapeHtml(t("النص", "Message"))}</label><input class="field-input" name="body" required value="${escapeHtml(existing?.body || body)}" /></div>
          <div class="field">
            <label class="field-label">${escapeHtml(t("الوقت", "When"))}</label>
            <select class="field-select" name="mode">
              <option value="delay">${escapeHtml(t("بعد دقائق محددة", "After minutes"))}</option>
              <option value="custom">${escapeHtml(t("وقت محدد يومياً (HH:MM)", "Specific daily time (HH:MM)"))}</option>
              <option value="now">${escapeHtml(t("إرسال الآن (تجربة)", "Send now (test)"))}</option>
            </select>
          </div>
          <div class="stats-grid-2">
            <div class="field"><label class="field-label">${escapeHtml(t("دقائق", "Minutes"))}</label><input class="field-input" name="minutes" type="number" min="1" max="1440" value="30" /></div>
            <div class="field"><label class="field-label">${escapeHtml(t("الوقت (24h)", "Time (24h)"))}</label><input class="field-input" name="customTime" type="time" value="08:30" /></div>
          </div>
          <div class="row-gap">
            <button type="submit" class="btn-accent flex-1">${escapeHtml(t("تفعيل", "Save"))}</button>
            ${existing ? `<button type="button" class="btn-soft danger" data-action="disable-reminder" data-kind="${escapeHtml(kind)}" data-id="${escapeHtml(itemId)}">${escapeHtml(t("إيقاف", "Turn off"))}</button>` : ""}
            <button type="button" class="btn-soft" data-action="close-modal">${escapeHtml(t("إلغاء", "Cancel"))}</button>
          </div>
        </form>
      </div>
    `;
  }

  return "";
}
