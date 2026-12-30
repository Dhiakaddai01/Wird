import { esc, icon } from "./common.js";

export const notificationCategories = {
	dhikr: {
		label: "الأذكار والتسبيح",
		title: "تذكير الأذكار",
		body: "حان وقت وردك من الذكر.",
		intervalMinutes: 240,
	},
	dua: {
		label: "الأدعية",
		title: "تذكير الدعاء",
		body: "خصص لحظة لدعاء تحبه.",
		intervalMinutes: 360,
	},
	calendar: {
		label: "مواعيد التقويم",
		title: "موعد في التقويم",
		body: "لديك موعد أو نشاط قريب.",
		intervalMinutes: 0,
	},
};

export function normalizeNotificationSettings(value = {}, reminders = []) {
	const source = value && typeof value === "object" ? value : {};
	const sourceCategories = source.categories && typeof source.categories === "object" ? source.categories : {};
	const legacyKinds = new Set((Array.isArray(reminders) ? reminders : []).map(item => item?.kind).filter(Boolean));
	const categories = Object.fromEntries(Object.entries(notificationCategories).map(([kind, defaults]) => {
		const category = sourceCategories[kind] && typeof sourceCategories[kind] === "object" ? sourceCategories[kind] : {};
		return [kind, {
			enabled: category.enabled === undefined ? legacyKinds.has(kind) : category.enabled !== false,
			repeatEnabled: category.repeatEnabled === true,
			intervalMinutes: Math.min(10080, Math.max(15, Number(category.intervalMinutes) || defaults.intervalMinutes || 15)),
			title: String(category.title || defaults.title).slice(0, 80),
			body: String(category.body || defaults.body).slice(0, 250),
		}];
	}));
	const delivery = ["auto", "termux", "browser"].includes(source.delivery) ? source.delivery : "auto";
	return { enabled: source.enabled !== false, delivery, categories };
}

export function renderNotificationSettings(preferences = {}, reminders = [], isOpen = "") {
	const settings = normalizeNotificationSettings(preferences.notificationSettings, reminders);
	const channelOptions = [
		["auto", "تلقائي: Termux ثم المتصفح"],
		["termux", "إشعار الهاتف عبر Termux فقط"],
		["browser", "إشعار المتصفح فقط"],
	];
	const categories = Object.entries(notificationCategories).map(([kind, definition]) => {
		const category = settings.categories[kind];
		const periodic = kind !== "calendar";
		return `<article class="notification-category">
			<label class="settings-switch-row notification-category-toggle"><span class="settings-switch-copy"><strong>${esc(definition.label)}</strong><small>${kind === "calendar" ? "تنبيهات المواعيد التي تضبطها بنفسك." : "تذكيرات دورية وتذكيرات العناصر التي تختارها."}</small></span><input class="settings-switch" type="checkbox" data-notification-category="${kind}" data-notification-field="enabled" role="switch" aria-label="تفعيل إشعارات ${esc(definition.label)}" ${category.enabled ? "checked" : ""}><span class="settings-switch-track" aria-hidden="true"></span></label>
			${periodic ? `<label class="settings-switch-row notification-repeat-toggle"><span class="settings-switch-copy"><strong>تذكير دوري</strong><small>إشعار متكرر لهذا القسم.</small></span><input class="settings-switch" type="checkbox" data-notification-category="${kind}" data-notification-field="repeatEnabled" role="switch" aria-label="تفعيل التذكير الدوري لـ ${esc(definition.label)}" ${category.repeatEnabled ? "checked" : ""} ${category.enabled ? "" : "disabled"}><span class="settings-switch-track" aria-hidden="true"></span></label>
			<label class="settings-field"><span><strong>الفاصل بالدقائق</strong><small>من 15 دقيقة إلى أسبوع.</small></span><input class="notification-number" type="number" min="15" max="10080" step="15" data-notification-category="${kind}" data-notification-field="intervalMinutes" value="${category.intervalMinutes}" ${category.enabled && category.repeatEnabled ? "" : "disabled"}></label>` : ""}
			<label class="settings-field"><span><strong>عنوان الإشعار</strong></span><input class="notification-text" type="text" maxlength="80" data-notification-category="${kind}" data-notification-field="title" value="${esc(category.title)}" ${category.enabled ? "" : "disabled"}></label>
			<label class="settings-field notification-body-field"><span><strong>محتوى الإشعار</strong></span><textarea rows="2" maxlength="250" data-notification-category="${kind}" data-notification-field="body" ${category.enabled ? "" : "disabled"}>${esc(category.body)}</textarea></label>
		</article>`;
	}).join("");

	return `<details class="settings-group settings-collapsible notification-settings" data-settings-section="notifications" ${isOpen}>
		<summary class="settings-group-heading"><span>${icon("bell-ring", 19)}</span><div><h3 id="settings-notifications-title">الإشعارات</h3><p>خيارات الإشعارات وطريقة الإرسال.</p></div></summary>
		<label class="settings-switch-row"><span class="settings-switch-copy"><strong>السماح بالإشعارات</strong><small>إيقافه يوقف كل الإشعارات دون حذف مواعيدها.</small></span><input class="settings-switch" type="checkbox" data-notification-setting="enabled" role="switch" aria-label="السماح بالإشعارات" ${settings.enabled ? "checked" : ""}><span class="settings-switch-track" aria-hidden="true"></span></label>
		<label class="settings-field"><span><strong>طريقة الإرسال</strong><small>التلقائي يستخدم إشعار الهاتف ثم المتصفح احتياطيًا.</small></span><select data-notification-setting="delivery" aria-label="طريقة إرسال الإشعارات">${channelOptions.map(([value, label]) => `<option value="${value}" ${settings.delivery === value ? "selected" : ""}>${label}</option>`).join("")}</select></label>
		<p class="notification-system-status" id="notificationSystemStatus" role="status">جارٍ التحقق من إشعارات النظام…</p>
		<div class="notification-browser-actions"><button class="settings-button secondary" type="button" data-action="notification-permission">${icon("bell", 15)} السماح للمتصفح</button><button class="settings-button primary" type="button" data-action="notification-test">${icon("send", 15)} اختبار الإشعار</button></div>
		<div class="notification-category-list">${categories}</div>
	</details>`;
}