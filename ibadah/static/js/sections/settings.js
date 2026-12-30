import { sections, esc, icon, empty } from "../common.js";
import { renderNotificationSettings } from "../notification-settings.js";
import { defaultQuickSections, desktopSections } from "../desktop.js";
import { renderAgentSettings, renderProviderTestControls } from "./ai-chat.js";

const defaultHomeSections = ["daily-plan", "dua", "quran-favorites", "reflections", "private-worship", "calendar", "ideas"];
const aiActivityLabels = {
	data_changed: "تغيير بيانات", provider_key_saved: "حفظ مفتاح مزود", provider_key_deleted: "حذف مفتاح مزود",
	assistant_chat: "محادثة مع وكيل", assistant_change_approved: "موافقة على تغيير", assistant_change_rejected: "رفض تغيير",
	agents_updated: "تحديث إعدادات الوكلاء", agent_consulted: "استشارة وكيل", app_opened: "فتح التطبيق",
	app_closed: "إغلاق التطبيق", app_update_available: "توفر تحديث", app_update_applied: "تطبيق تحديث",
};

function selectedTheme(value) {
	if (["system", "light", "dark"].includes(value)) return value;
	if (value === "ivory") return "light";
	return "dark";
}

function backupDate(value) {
	const date = new Date(value);
	return Number.isNaN(date.getTime()) ? "" : date.toLocaleString("ar", { dateStyle: "medium", timeStyle: "short" });
}

export function render({ state, driveBackups = [], aiStatus = {}, aiModel = "gemini-3.1-flash-lite" }) {
	const preferences = state["settings/preferences"] || {};
	const theme = selectedTheme(preferences.theme || "system");
	const visibleSections = Array.isArray(preferences.homeSections) ? preferences.homeSections : defaultHomeSections;
	const homeOptions = sections.filter(([id]) => !["home", "settings"].includes(id));
	const selectedHomeOptions = homeOptions.filter(([id]) => visibleSections.includes(id));
	const quickSections = Array.isArray(preferences.desktopQuickSections) ? preferences.desktopQuickSections : defaultQuickSections;
	const manualHomeOrder = Array.isArray(preferences.homeOrder) ? preferences.homeOrder : [];
	const orderedHomeOptions = [...selectedHomeOptions].sort((a, b) => {
		const aIndex = manualHomeOrder.indexOf(a[0]);
		const bIndex = manualHomeOrder.indexOf(b[0]);
		return (aIndex < 0 ? Number.MAX_SAFE_INTEGER : aIndex) - (bIndex < 0 ? Number.MAX_SAFE_INTEGER : bIndex);
	});
	const backups = Array.isArray(driveBackups) ? driveBackups : [];
	const aiActivity = Array.isArray(state["ai/activity"]) ? state["ai/activity"].slice().reverse().slice(0, 100) : [];
	let openSections = [];
	try {
		openSections = JSON.parse(typeof localStorage === "undefined" ? "[]" : localStorage.getItem("wird:settings-open") || "[]");
	} catch {}
	const isOpen = id => Array.isArray(openSections) && openSections.includes(id) ? "open" : "";

	return `<div class="settings-page">
		<header class="settings-intro"><span class="settings-intro-mark">${icon("sliders-horizontal", 22)}</span><div><p class="eyebrow">مساحتك كما تحبها</p><h2 class="section-title">الإعدادات</h2><p>تحكم في المظهر والتفاعل والنسخ الاحتياطية.</p></div><div class="settings-fold-controls"><button type="button" data-ai-action="settings-expand-all">فتح الكل</button><button type="button" data-ai-action="settings-collapse-all">طي الكل</button></div></header>

		<details class="settings-group settings-collapsible" data-settings-section="appearance" ${isOpen("appearance")}>
			<summary class="settings-group-heading"><span>${icon("sun-moon", 19)}</span><div><h3 id="settings-appearance-title">المظهر</h3><p>اختر ألوان التطبيق أو اتبع إعداد جهازك.</p></div></summary>
			<fieldset class="settings-theme-options" aria-label="نمط الألوان">
				<label class="settings-choice ${theme === "system" ? "selected" : ""}"><input type="radio" name="theme" value="system" data-pref="theme" ${theme === "system" ? "checked" : ""}><span class="settings-choice-icon">${icon("monitor", 18)}</span><strong>حسب الجهاز</strong><small>فاتح أو داكن تلقائيًا</small></label>
				<label class="settings-choice ${theme === "light" ? "selected" : ""}"><input type="radio" name="theme" value="light" data-pref="theme" ${theme === "light" ? "checked" : ""}><span class="settings-choice-icon light-swatch">${icon("sun", 18)}</span><strong>فاتح</strong><small>ألوان واضحة نهارًا</small></label>
				<label class="settings-choice ${theme === "dark" ? "selected" : ""}"><input type="radio" name="theme" value="dark" data-pref="theme" ${theme === "dark" ? "checked" : ""}><span class="settings-choice-icon dark-swatch">${icon("moon", 18)}</span><strong>داكن</strong><small>مظهر هادئ منخفض الإضاءة</small></label>
			</fieldset>
		</details>

		<details class="settings-group settings-collapsible" data-settings-section="haptics" ${isOpen("haptics")}>
			<summary class="settings-group-heading"><span>${icon("vibrate", 19)}</span><div><h3 id="settings-haptics-title">الاهتزاز</h3><p>نبضات خفيفة للضغط والتسبيح والتفاعلات.</p></div></summary>
			<label class="settings-switch-row"><span class="settings-switch-copy"><strong>الاهتزازات اللمسية</strong><small>تعمل على الأجهزة التي تدعم الاهتزاز.</small></span><input class="settings-switch" type="checkbox" data-pref="haptics" role="switch" aria-label="تفعيل الاهتزازات" ${preferences.haptics !== false ? "checked" : ""}><span class="settings-switch-track" aria-hidden="true"></span></label>
		</details>

		${renderNotificationSettings(preferences, state["notifications/reminders"], isOpen("notifications"))}

		<details class="settings-group settings-collapsible" data-settings-section="home" ${isOpen("home")}>
			<summary class="settings-group-heading"><span>${icon("panels-top-left", 19)}</span><div><h3 id="settings-home-title">الرئيسية</h3><p>اختر الأقسام التي تظهر، وكيفية ترتيبها.</p></div></summary>
			<label class="settings-field"><span><strong>ترتيب الأقسام</strong><small>يتغير الترتيب وفق سجل استخدامك.</small></span><select data-pref="homeSort" aria-label="ترتيب أقسام الرئيسية">
				<option value="activity" ${preferences.homeSort !== "frequent" && preferences.homeSort !== "priority" ? "selected" : ""}>الأكثر نشاطًا</option>
				<option value="frequent" ${preferences.homeSort === "frequent" ? "selected" : ""}>الأكثر زيارة</option>
				<option value="priority" ${preferences.homeSort === "priority" ? "selected" : ""}>ترتيب مقترح</option>
				<option value="manual" ${preferences.homeSort === "manual" ? "selected" : ""}>ترتيبي اليدوي</option>
			</select></label>
			${preferences.homeSort === "manual" ? `<div class="settings-home-order"><strong>ترتيب الأقسام الظاهرة</strong>${orderedHomeOptions.map(([id, label, glyph], index) => `<div class="settings-home-order-row"><span>${icon(glyph, 15)} ${esc(label)}</span><div><button type="button" data-action="move-home-section" data-id="${esc(id)}" data-direction="up" aria-label="تحريك ${esc(label)} للأعلى" ${index === 0 ? "disabled" : ""}>${icon("arrow-up", 15)}</button><button type="button" data-action="move-home-section" data-id="${esc(id)}" data-direction="down" aria-label="تحريك ${esc(label)} للأسفل" ${index === orderedHomeOptions.length - 1 ? "disabled" : ""}>${icon("arrow-down", 15)}</button></div></div>`).join("")}</div>` : ""}
			<fieldset class="settings-home-options"><legend>الأقسام الظاهرة</legend><div class="settings-section-grid">${homeOptions.map(([id, label, glyph]) => `<label class="settings-section-option"><input type="checkbox" data-home-section="${esc(id)}" value="${esc(id)}" ${visibleSections.includes(id) ? "checked" : ""}><span>${icon(glyph, 16)}<strong>${esc(label)}</strong></span></label>`).join("")}</div></fieldset>
			<label class="settings-field"><span><strong>عرض الآيات المفضلة</strong><small>طريقة عرض بطاقات الآيات المحفوظة.</small></span><select data-pref="favoriteVerseLayout" aria-label="طريقة عرض الآيات المفضلة"><option value="grid" ${preferences.favoriteVerseLayout !== "list" ? "selected" : ""}>شبكة</option><option value="list" ${preferences.favoriteVerseLayout === "list" ? "selected" : ""}>قائمة تفصيلية</option></select></label>
		</details>

		<details class="settings-group settings-collapsible" data-settings-section="desktop" ${isOpen("desktop")}>
			<summary class="settings-group-heading"><span>${icon("panels-top-left", 19)}</span><div><h3 id="settings-desktop-title">وضع سطح المكتب</h3><p>مساحة هادئة للتنقل والعمل على الشاشات الواسعة.</p></div></summary>
			<label class="settings-field"><span><strong>تفعيل التخطيط المكتبي</strong><small>يظهر تلقائيًا على الشاشات الأوسع، أو عند العرض المكتبي، ويمكن إيقافه.</small></span><select data-desktop-pref="desktopMode" aria-label="تفعيل وضع سطح المكتب"><option value="auto" ${(preferences.desktopMode || "auto") === "auto" ? "selected" : ""}>تلقائي من 1100 بكسل</option><option value="always" ${preferences.desktopMode === "always" ? "selected" : ""}>من 960 بكسل</option><option value="off" ${preferences.desktopMode === "off" ? "selected" : ""}>إيقاف</option></select></label>
			<label class="settings-field"><span><strong>موضع الشريط الجانبي</strong><small>اختر الجانب الأقرب لطريقة استخدامك.</small></span><select data-desktop-pref="desktopSidebarSide" aria-label="موضع الشريط الجانبي"><option value="right" ${preferences.desktopSidebarSide !== "left" ? "selected" : ""}>اليمين</option><option value="left" ${preferences.desktopSidebarSide === "left" ? "selected" : ""}>اليسار</option></select></label>
			<label class="settings-field"><span><strong>عرض عناصر التنقل</strong><small>أيقونات فقط أو أيقونات مع أسماء الأقسام.</small></span><select data-desktop-pref="desktopNavDisplay" aria-label="عرض عناصر التنقل المكتبي"><option value="labels" ${preferences.desktopNavDisplay !== "icons" ? "selected" : ""}>أيقونات وأسماء</option><option value="icons" ${preferences.desktopNavDisplay === "icons" ? "selected" : ""}>أيقونات فقط</option></select></label>
			<label class="settings-field"><span><strong>عرض مساحة المحتوى</strong><small>تحكم في أقصى عرض للصفحة على الشاشة الكبيرة.</small></span><select data-desktop-pref="desktopContentWidth" aria-label="عرض المحتوى المكتبي"><option value="wide" ${preferences.desktopContentWidth !== "medium" ? "selected" : ""}>واسع</option><option value="medium" ${preferences.desktopContentWidth === "medium" ? "selected" : ""}>متوسط</option></select></label>
			<label class="settings-field"><span><strong>أسلوب البطاقات</strong><small>بطاقات هادئة بظل خفيف أو أسلوب مسطح.</small></span><select data-desktop-pref="desktopCardStyle" aria-label="أسلوب بطاقات سطح المكتب"><option value="soft" ${preferences.desktopCardStyle !== "flat" ? "selected" : ""}>هادئ بظل خفيف</option><option value="flat" ${preferences.desktopCardStyle === "flat" ? "selected" : ""}>مسطح</option></select></label>
			<fieldset class="settings-home-options"><legend>الوصول السريع في الشريط العلوي <small>اختر حتى خمسة أقسام.</small></legend><div class="settings-section-grid">${desktopSections.map(([id, label, glyph]) => `<label class="settings-section-option"><input type="checkbox" data-desktop-section="${esc(id)}" value="${esc(id)}" ${quickSections.includes(id) ? "checked" : ""}><span>${icon(glyph, 16)}<strong>${esc(label)}</strong></span></label>`).join("")}</div></fieldset>
		</details>

		<details class="settings-group settings-collapsible" data-settings-section="ai" ${isOpen("ai")}>
			<summary class="settings-group-heading"><span>${icon("bot", 19)}</span><div><h3 id="settings-ai-title">وكلاء الذكاء الاصطناعي</h3><p>الوكلاء ومفاتيح المزودين والاختبارات.</p></div></summary>
			<div class="ai-provider-grid">${[["google", "Google", "مفتاح Google AI Studio"], ["openrouter", "OpenRouter", "مفتاح OpenRouter"]].map(([provider, label, title]) => {
				const configured = Boolean(aiStatus.providers?.[provider]?.configured || (provider === "google" && aiStatus.configured));
				return `<details class="ai-provider-card" data-ai-provider="${provider}"><summary class="ai-provider-summary"><span>${icon(configured ? "shield-check" : "key-round", 16)}<strong>${label}</strong></span><small>${configured ? "المفتاح محفوظ" : "إعداد المزود"}</small></summary><div class="ai-provider-content"><label class="settings-field ai-key-field"><span><strong>${title}</strong><small>يُحفظ على هذا الجهاز ولا يظهر مجددًا بعد الحفظ.</small></span><input data-ai-key="${provider}" type="password" autocomplete="new-password" autocapitalize="off" spellcheck="false" placeholder="ألصق المفتاح هنا" aria-label="${title}"></label><div class="ai-key-actions"><button class="settings-button primary" type="button" data-ai-setting="save-key" data-provider="${provider}">${icon("key-round", 15)} حفظ المفتاح</button>${configured ? `<button class="settings-button secondary" type="button" data-ai-setting="delete-key" data-provider="${provider}">${icon("trash-2", 15)} حذف المفتاح</button>` : ""}</div>${renderProviderTestControls(provider, aiStatus)}</div></details>`;
			}).join("")}</div>
			${renderAgentSettings()}
			<div class="ai-key-actions"><button class="settings-button secondary" type="button" data-route="ai-assistant">${icon("messages-square", 15)} فتح المحادثة</button></div>
			<details class="ai-audit-log"><summary>${icon("history", 15)} ذاكرة النشاط · ${aiActivity.length} حدثًا</summary><ol>${aiActivity.map(item => `<li><time>${esc(backupDate(item.at))}</time><span><strong>${esc(aiActivityLabels[item.event] || item.event || "نشاط")}</strong><small>${esc(item.resource || "التطبيق")} · ${item.source === "assistant" ? "وكيل الذكاء الاصطناعي" : "التطبيق"}${item.detail ? ` · ${esc(item.detail)}` : ""}</small></span></li>`).join("") || "<li>لا توجد أحداث مسجلة بعد.</li>"}</ol></details>
			<p class="ai-key-warning">المحادثات والطلبات ترسل إلى المزود والنموذج المختارين. لا تشغّل الخادم على شبكة عامة، ولا تضع معلومات لا ترغب بمشاركتها مع الخدمة السحابية. لا يمكن للتطبيق تسجيل دخول أو خروج من نظام التشغيل لأنه لا يدير حسابات مستخدمين.</p>
		</details>

		<details class="settings-group settings-collapsible drive-settings" data-settings-section="drive" ${isOpen("drive")}>
			<summary class="settings-group-heading"><span>${icon("cloud", 19)}</span><div><h3 id="settings-drive-title">نسخة Google Drive</h3><p>ارفع نسخة ZIP من بيانات وِرد أو استعد نسخة محفوظة.</p></div></summary>
			<div class="drive-account-row"><span class="drive-account-icon">${icon(preferences.driveEmail ? "circle-check" : "cloud-off", 18)}</span><span><strong>${preferences.driveEmail ? "الحساب المرتبط" : "غير مرتبط"}</strong><small>${esc(preferences.driveEmail || "لا تُرفع البيانات قبل بدء النسخ يدويًا.")}</small></span></div>
			<div class="drive-actions"><button class="settings-button secondary" type="button" data-action="drive-connect">${icon("log-in", 16)} ${preferences.driveEmail ? "تبديل الحساب" : "ربط Google"}</button><button class="settings-button primary" type="button" data-action="drive-backup">${icon("cloud-upload", 16)} حفظ نسخة الآن</button></div>
			${preferences.driveEmail ? `<button class="drive-disconnect" type="button" data-action="drive-disconnect">${icon("log-out", 14)} فصل الحساب من هذا الجهاز</button>` : ""}
			<div class="drive-backup-heading"><strong>النسخ المحفوظة</strong><button class="settings-icon-button" type="button" data-action="drive-refresh" aria-label="تحديث قائمة النسخ" title="تحديث القائمة">${icon("refresh-cw", 16)}</button></div>
			<div class="drive-backup-list">${backups.length ? backups.map(backup => `<article class="drive-backup-row"><span class="drive-zip-icon">${icon("file-archive", 18)}</span><span class="drive-backup-meta"><strong>${esc(backup.name || "نسخة وِرد.zip")}</strong><small>${esc(backupDate(backup.createdTime))}${backup.size ? ` · ${esc(Math.ceil(Number(backup.size) / 1024))} ك.ب` : ""}</small></span><button class="settings-icon-button restore-button" type="button" data-action="drive-restore" data-id="${esc(backup.id)}" aria-label="استعادة هذه النسخة" title="استعادة">${icon("cloud-download", 16)}</button></article>`).join("") : empty("لا توجد نسخ ظاهرة", "اربط حسابك ثم احفظ نسخة جديدة.", "archive")}</div>
			<details class="drive-setup"><summary>إعداد Google Cloud لأول مرة</summary><ol><li>أنشئ OAuth Client ID من نوع <strong>Web application</strong>، وفعّل Google Drive API.</li><li>أضف أصلَي JavaScript المصرح بهما: <code>http://127.0.0.1:8765</code> و<code>http://localhost:8765</code>. لا تحتاج إلى Redirect URI.</li><li>اجعل جمهور شاشة الموافقة <strong>External</strong> ووضعها Testing، ثم أضف بريدك ضمن Test users.</li><li>الصق Client ID في <code>static/js/google-drive-config.js</code> مكان النص الفارغ، ثم أعد تشغيل التطبيق.</li></ol><p>يُطلب نطاق الوصول إلى الملفات التي ينشئها التطبيق فقط. لذلك قد لا تظهر نسخ رُفعت يدويًا أو أنشأها تطبيق آخر. لا يُحفظ رمز الدخول في الجهاز، وتُنشأ النسخة عند طلبك فقط داخل مجلد «وِرد - النسخ الاحتياطية».</p></details>
		</details>
	</div>`;
}
