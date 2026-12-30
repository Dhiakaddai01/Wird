import { empty, esc, icon, uid } from "../common.js";

let selectedChatId = "";
let draftFiles = [];
let isSending = false;
let getChats = () => [];
let saveChats = () => {};
let refresh = () => {};
let toast = () => {};
let agents = [];
let resources = [];
let aiStatus = { configured: false, model: "gemini-3.1-flash-lite", models: [] };
let selectedAgentId = typeof localStorage === "undefined" ? "" : localStorage.getItem("wird:ai-agent") || "";
let editingAgent = null;
let thinkingTimer = null;
const testModels = {};

const providerLabels = { google: "Google", openrouter: "OpenRouter" };
const roleLabels = { data: "محرر البيانات", data_plus: "محرر متقدم", product: "اقتراح التطوير", audit: "الفحص البرمجي", repair: "الإصلاح المنسق", custom: "مخصص" };
const roleGoals = {
	data: "عدّل بيانات المستخدم داخل التطبيق بدقة. أضف العناصر أو صححها أو احذفها بناء على طلب واضح، ولا تغيّر بيانات أخرى.",
	data_plus: "نفّذ مهام تحرير بيانات التطبيق على نطاق أوسع، وابحث عن الترابط بين الأقسام قبل اقتراح التغيير.",
	product: "حلل بنية التطبيق وآلية عمله، ثم اقترح تحسينات عملية قابلة للتنفيذ مع شرح الأثر والملفات ذات الصلة.",
	audit: "افحص التناسق والمنطق والأنماط في الشيفرة المتاحة، واكتب نتائج مرتبة حسب الخطورة مع خطوات إعادة التحقق.",
	repair: "نسق مراجعة تدريجية: اجمع نتائج الفحص والاقتراحات، حللها، ثم جهز إصلاحات صغيرة للمراجعة. لا تطبق تغييرًا دون موافقة المستخدم.",
};

const resourceLabels = {
	dhikr: "الأذكار", dua: "الأدعية", challenges: "التحديات", notifications: "التنبيهات",
	quran: "القرآن", reflections: "التأملات", achievements: "الإنجازات", hadiths: "الأحاديث",
	calendar: "التقويم", ideas: "الأفكار", shares: "المشاركات", "daily-plan": "الخطة اليومية",
	"private-worship": "العبادات الخاصة", profile: "الملف الشخصي", usage: "الاستخدام", settings: "الإعدادات",
};

function selectedAgent() {
	return agents.find(agent => agent.id === selectedAgentId) || agents[0] || null;
}

function resourceLabel(resource) {
	if (resource === "private-worship/days") return "العبادات الخاصة · السجلات اليومية";
	const [section, detail] = resource.split("/");
	return `${resourceLabels[section] || section} · ${detail}`;
}

function renderResourceChecks(field, selected) {
	return resources.map(resource => `<label class="ai-resource-option"><input type="checkbox" name="${field}" value="${esc(resource)}" ${selected.includes(resource) ? "checked" : ""}><span>${esc(resourceLabel(resource))}</span></label>`).join("");
}

function renderAgentEditor() {
	if (!editingAgent) return "";
	const provider = editingAgent.provider || "google";
	const model = editingAgent.model || (provider === "google" ? "gemini-3.1-flash-lite" : "openai/gpt-4o-mini");
	const modelOptions = aiStatus.modelsByProvider?.[provider]?.length ? aiStatus.modelsByProvider[provider] : [{ id: model, displayName: model }];
	const providerConfigured = Boolean(aiStatus.providers?.[provider]?.configured || (provider === "google" && aiStatus.configured));
	return `<form id="aiAgentForm" class="ai-agent-form">
		<fieldset class="ai-agent-fieldset"><legend>تعريف الوكيل</legend><label><span>اسم الوكيل</span><input name="name" maxlength="60" value="${esc(editingAgent.name || "")}" required></label><label><span>المهمة</span><select name="role">${Object.entries(roleLabels).map(([id, label]) => `<option value="${id}" ${id === (editingAgent.role || "custom") ? "selected" : ""}>${label}</option>`).join("")}</select></label><label><span>تعليمات خاصة</span><textarea name="goal" rows="3" maxlength="1500" placeholder="ما الذي تريد من هذا الوكيل أن ينجزه؟">${esc(editingAgent.goal || "")}</textarea></label></fieldset>
		<fieldset class="ai-agent-fieldset"><legend>المزود والنموذج</legend><label><span>المزود</span><select name="provider"><option value="google" ${provider === "google" ? "selected" : ""}>Google</option><option value="openrouter" ${provider === "openrouter" ? "selected" : ""}>OpenRouter</option></select></label><label><span>النموذج الذي سيعمل به</span><select name="model">${modelOptions.map(item => `<option value="${esc(item.id)}" ${item.id === model ? "selected" : ""}>${esc(item.displayName || item.id)} · ${esc(item.id)}</option>`).join("")}</select></label><div class="ai-agent-model-actions"><small>${providerConfigured ? "المفتاح محفوظ" : `أضف مفتاح ${providerLabels[provider]} من الإعدادات قبل الاختبار.`}</small><button class="ai-agent-test-button" type="button" data-ai-setting="test-key" data-provider="${provider}" ${providerConfigured ? "" : "disabled"}>${icon("plug-zap", 14)} اختبار هذا النموذج</button></div></fieldset>
		<details><summary>إعدادات التوليد</summary><label><span>درجة الإبداع · ${Number(editingAgent.temperature ?? 0.2).toFixed(1)}</span><input name="temperature" type="range" min="0" max="2" step="0.1" value="${Number(editingAgent.temperature ?? 0.2)}"></label><label><span>أقصى عدد رموز للإجابة</span><input name="maxOutputTokens" type="number" min="128" max="8192" step="128" value="${Number(editingAgent.maxOutputTokens ?? 4096)}"></label></details>
		<details><summary>صلاحيات الشيفرة والاختبار</summary>${[["allowCodeRead", "قراءة وبحث ملفات المشروع"], ["allowCodeEdits", "اقتراح تعديلات شيفرة تتطلب موافقتي"], ["allowTests", "تشغيل اختبارات المشروع المحددة"], ["allowAgentConsult", "تنسيق استشارة لوكلاء آخرين"]].map(([key, label]) => `<label class="ai-capability-option"><input type="checkbox" name="${key}" ${editingAgent[key] ? "checked" : ""}><span>${label}</span></label>`).join("")}</details>
		<details><summary>صلاحية القراءة · ${editingAgent.readResources.length} قسم</summary><div class="ai-resource-grid">${renderResourceChecks("readResources", editingAgent.readResources)}</div></details>
		<details><summary>صلاحية الاقتراح والتعديل · ${editingAgent.writeResources.length} قسم</summary><div class="ai-resource-grid">${renderResourceChecks("writeResources", editingAgent.writeResources)}</div></details>
		<div class="ai-agent-form-actions"><button class="ai-confirm-button" type="submit">${icon("save", 14)} حفظ التغييرات</button><button class="ai-cancel-button" type="button" data-ai-action="close-agent-editor" aria-label="إلغاء">إلغاء</button></div>
		<p class="ai-agent-save-status" role="status" aria-live="polite"></p>
	</form>`;
}

export function renderAgentSettings() {
	return `<div class="ai-settings-agents"><div class="ai-settings-agent-list">${agents.map(agent => `<article class="ai-settings-agent"><span class="ai-settings-agent-icon">${icon("bot", 16)}</span><div><strong>${esc(agent.name)}</strong><small>${esc(roleLabels[agent.role] || roleLabels.custom)} · ${esc(providerLabels[agent.provider || "google"])} · ${esc(agent.model)}</small></div><button type="button" class="settings-icon-button" data-ai-action="edit-agent-settings" data-id="${esc(agent.id)}" aria-label="إعدادات ${esc(agent.name)}" title="إعدادات الوكيل">${icon("settings-2", 15)}</button><button type="button" class="settings-icon-button" data-ai-action="delete-agent-settings" data-id="${esc(agent.id)}" aria-label="حذف ${esc(agent.name)}" title="حذف الوكيل" ${agents.length <= 1 ? "disabled" : ""}>${icon("trash-2", 15)}</button></article>`).join("")}</div><div class="ai-settings-agent-actions"><small>${agents.length} من 5 وكلاء</small><button type="button" class="settings-button secondary" data-ai-action="add-agent-settings" ${agents.length >= 5 ? "disabled" : ""}>${icon("plus", 15)} إنشاء وكيل</button></div>${editingAgent ? renderAgentEditor() : ""}</div>`;
}

export function renderProviderTestControls(provider, status = aiStatus) {
	const models = status.modelsByProvider?.[provider] || [];
	const selected = testModels[provider] || models[0]?.id || "";
	const configured = Boolean(status.providers?.[provider]?.configured || (provider === "google" && status.configured));
	return `<label class="settings-field ai-test-model-field"><span><strong>نموذج الاختبار</strong><small>اختر النموذج الذي سيُرسل إليه طلب تحقق قصير.</small></span><select data-ai-test-model data-provider="${provider}" aria-label="نموذج اختبار ${providerLabels[provider]}" ${!configured || !models.length ? "disabled" : ""}>${models.length ? models.map(model => `<option value="${esc(model.id)}" ${model.id === selected ? "selected" : ""}>${esc(model.displayName || model.id)} · ${esc(model.id)}</option>`).join("") : `<option value="">${configured ? "حدّث النماذج أولًا" : "احفظ المفتاح أولًا"}</option>`}</select></label><div class="ai-key-actions ai-test-actions"><button class="settings-button secondary" type="button" data-ai-setting="test-key" data-provider="${provider}" ${!configured || !models.length ? "disabled" : ""}>${icon("plug-zap", 15)} اختبار النموذج المحدد</button><button class="settings-button secondary" type="button" data-ai-setting="refresh-models" data-provider="${provider}" ${configured ? "" : "disabled"}>${icon("refresh-cw", 15)} تحديث النماذج</button></div>`;
}

export function renderChatModelControl(agent, status = aiStatus) {
	if (!agent) return `<label class="ai-chat-model-picker"><span>النموذج</span><select disabled aria-label="نموذج الوكيل"><option>اختر وكيلًا أولًا</option></select></label>`;
	const provider = agent.provider || "google";
	const models = status.modelsByProvider?.[provider] || [];
	const model = agent.model || (provider === "google" ? "gemini-3.1-flash-lite" : "");
	const configured = Boolean(status.providers?.[provider]?.configured || (provider === "google" && status.configured));
	const options = models.some(item => item.id === model) ? models : [{ id: model, displayName: model }, ...models];
	return `<label class="ai-chat-model-picker"><span>النموذج</span><select data-ai-agent-model aria-label="النموذج المستخدم لهذا الوكيل" ${!configured || !models.length ? "disabled" : ""}>${options.filter(item => item.id).map(item => `<option value="${esc(item.id)}" ${item.id === model ? "selected" : ""}>${esc(item.displayName || item.id)} · ${esc(item.id)}</option>`).join("")}</select></label><button type="button" class="ai-model-refresh" data-ai-action="refresh-agent-models" aria-label="تحديث النماذج" title="تحديث النماذج" ${configured ? "" : "disabled"}>${icon("refresh-cw", 15)}</button>`;
}

function renderActivity(activity = []) {
	if (!activity.length) return "";
	return `<details class="ai-activity"><summary>${icon("list-checks", 13)} خطوات التنفيذ (${activity.length})</summary><ol>${activity.map(step => `<li data-type="${esc(step.type)}"><span>${esc(step.summary)}</span>${step.resource ? `<small>${esc(resourceLabel(step.resource))}</small>` : ""}</li>`).join("")}</ol></details>`;
}

function chatLabel(chat) {
	const firstUserMessage = (chat.messages || []).find(message => message.role === "user" && message.text);
	return String(chat.title || firstUserMessage?.text || "محادثة جديدة").slice(0, 44);
}

function messageTime(value) {
	const date = new Date(value || "");
	return Number.isNaN(date.getTime()) ? "" : date.toLocaleTimeString("ar", { hour: "2-digit", minute: "2-digit" });
}

function selectedChat(chats) {
	return chats.find(chat => chat.id === selectedChatId) || chats[0] || null;
}

function renderMessage(message, chatId) {
	const files = (message.attachments || []).map(file => `<span class="ai-message-file">${icon(file.type?.startsWith("video/") ? "video" : "image", 14)}${esc(file.name)}</span>`).join("");
	const actions = (message.pendingActions || []).map(action => `<div class="ai-action-confirm ${action.status !== "pending" ? "is-resolved" : ""}"><span>${icon(action.status === "applied" ? "circle-check" : action.status === "cancelled" ? "circle-x" : "shield-check", 16)} <span><strong>${action.status === "applied" ? "تم تطبيق التغيير" : action.status === "cancelled" ? "أُلغي التغيير" : "تغيير ينتظر موافقتك"}</strong><small>${esc(action.description)} · ${esc(resourceLabel(action.resource))}</small></span></span><details class="ai-action-preview"><summary>مقارنة البيانات قبل وبعد</summary><div><section><strong>قبل</strong><pre>${esc(action.previousPreview || "لا تتوفر معاينة.")}</pre></section><section><strong>المقترح</strong><pre>${esc(action.preview || "لا تتوفر معاينة.")}</pre></section></div></details>${action.status === "pending" ? `<div><button type="button" class="ai-confirm-button" data-ai-action="approve" data-id="${esc(action.id)}" data-chat-id="${esc(chatId)}">${icon("check", 14)} موافقة</button><button type="button" class="ai-cancel-button" data-ai-action="cancel" data-id="${esc(action.id)}" data-chat-id="${esc(chatId)}" aria-label="رفض التغيير" title="رفض">${icon("x", 15)}</button></div>` : ""}</div>`).join("");
	const userActions = message.role === "user" && message.text && !files ? `<div class="ai-message-tools"><button type="button" data-ai-action="edit-message" data-chat-id="${esc(chatId)}" data-id="${esc(message.id)}">${icon("pencil", 13)} تعديل</button></div>` : "";
	const retry = message.isError && message.retryMessageId ? `<div class="ai-message-tools"><button type="button" data-ai-action="retry-message" data-chat-id="${esc(chatId)}" data-id="${esc(message.retryMessageId)}">${icon("rotate-cw", 13)} إعادة المحاولة</button></div>` : "";
	const isUser = message.role === "user";
	return `<article class="ai-message ai-message-${isUser ? "user" : "assistant"} ${message.isError ? "ai-message-error" : ""}"><header class="ai-message-meta"><span class="ai-message-label">${icon(isUser ? "user-round" : "bot", 13)}<strong>${isUser ? "أنت" : esc(message.agentName || "مساعد وِرد")}</strong></span>${messageTime(message.createdAt) ? `<time>${esc(messageTime(message.createdAt))}</time>` : ""}</header>${message.text ? `<p>${esc(message.text).replace(/\n/g, "<br>")}</p>` : ""}${files ? `<div class="ai-message-files">${files}</div>` : ""}${message.role === "assistant" ? renderActivity(message.activity) : ""}${userActions}${retry}${actions}</article>`;
}

export function render({ state = {}, aiStatus: status = aiStatus, aiModel } = {}) {
	if (status) aiStatus = status;
	const chats = Array.isArray(state["ai/chats"]) ? state["ai/chats"] : [];
	const active = selectedChat(chats);
	if (active && !selectedChatId) selectedChatId = active.id;
	const messages = active?.messages || [];
	const agent = selectedAgent();
	const activeClass = chat => chat.id === active?.id ? " is-active" : "";
	return `<section class="ai-chat-page" aria-label="مساعد وِرد الشخصي">
		<aside class="ai-chat-rail"><div class="ai-rail-heading"><div><span class="eyebrow">مساحة العمل</span><h2>المحادثات</h2></div><button type="button" class="ai-new-chat" data-ai-action="new-chat" aria-label="محادثة جديدة" title="محادثة جديدة">${icon("square-pen", 17)}</button></div><div class="ai-chat-list">${chats.length ? chats.slice().sort((a, b) => String(b.updatedAt || "").localeCompare(String(a.updatedAt || ""))).map(chat => `<div class="ai-chat-row${activeClass(chat)}"><button type="button" data-ai-action="select-chat" data-id="${esc(chat.id)}" title="${esc(chatLabel(chat))}"><span>${icon("message-circle", 15)}</span><span class="ai-chat-row-copy"><strong>${esc(chatLabel(chat))}</strong><small>${(chat.messages || []).length} رسالة${messageTime(chat.updatedAt) ? ` · ${esc(messageTime(chat.updatedAt))}` : ""}</small></span></button><button type="button" data-ai-action="delete-chat" data-id="${esc(chat.id)}" aria-label="حذف ${esc(chatLabel(chat))}" title="حذف المحادثة">${icon("trash-2", 14)}</button></div>`).join("") : empty("لا توجد محادثات", "ابدأ محادثة جديدة.", "messages-square")}</div><div class="ai-rail-note">${icon("lock-keyhole", 14)} محفوظة على هذا الجهاز</div></aside>
		<div class="ai-conversation"><header class="ai-conversation-head"><span class="ai-assistant-mark">${icon("sparkles", 19)}</span><div><strong>${esc(active ? chatLabel(active) : "محادثة جديدة")}</strong><small>${agent ? `${esc(agent.name)} · ${esc(roleLabels[agent.role] || roleLabels.custom)}` : "اختر وكيلًا للبدء"}</small></div><a class="ai-manage-link" href="#" data-route="settings" title="إدارة الوكلاء">${icon("settings-2", 16)}<span>الوكلاء</span></a></header>
		<div class="ai-toolbar"><label class="ai-agent-picker"><span>الوكيل</span><select data-ai-agent-select ${agents.length ? "" : "disabled"}>${agents.map(item => `<option value="${esc(item.id)}" ${item.id === agent?.id ? "selected" : ""}>${esc(item.name)}</option>`).join("")}</select></label><span class="ai-provider-badge" data-provider="${esc(agent?.provider || "google")}">${icon("globe-2", 13)} ${esc(providerLabels[agent?.provider || "google"])}</span>${renderChatModelControl(agent, aiStatus)}${!aiStatus.providers?.[agent?.provider || "google"]?.configured ? `<a class="ai-key-link" href="#" data-route="settings">${icon("key-round", 14)} إعداد المفتاح</a>` : ""}</div>
		<div class="ai-transcript"><div class="ai-messages" id="aiMessages" aria-live="polite">${messages.length ? messages.map(message => renderMessage(message, active.id)).join("") : `<div class="ai-welcome">${icon("sparkles", 23)}<h3>ابدأ من هنا</h3><p>اختر وكيلًا، ثم اكتب ما تريد إنجازه.</p><div class="ai-prompt-list"><button type="button" data-ai-action="suggestion" data-text="راجع بياناتي واقترح ما يحتاج إلى تصحيح.">راجع بياناتي</button><button type="button" data-ai-action="suggestion" data-text="اقترح تحسينًا عمليًا للتطبيق واشرح فائدته.">اقترح تحسينًا</button><button type="button" data-ai-action="suggestion" data-text="افحص المشروع وابحث عن أخطاء قابلة للتحقق.">افحص المشروع</button></div></div>`}${isSending ? `<div class="ai-thinking" role="status">${icon("loader-circle", 16)} <span data-ai-thinking-label>جارٍ الاتصال بالنموذج · ${esc(agent?.model || "")}</span></div>` : ""}</div><div class="ai-scroll-controls" aria-label="التنقل في الرسائل"><button type="button" data-ai-action="scroll-top" aria-label="أعلى الرسائل" title="أعلى الرسائل">${icon("arrow-up", 15)}</button><button type="button" data-ai-action="scroll-bottom" aria-label="أسفل الرسائل" title="أسفل الرسائل">${icon("arrow-down", 15)}</button></div></div>
		<form id="aiChatForm" class="ai-composer"><div id="aiAttachmentTray" class="ai-attachment-tray">${draftFiles.map((file, index) => `<span class="ai-attachment-chip">${icon(file.type.startsWith("video/") ? "video" : "image", 15)}<span>${esc(file.name)}</span><button type="button" data-ai-action="remove-file" data-index="${index}" aria-label="إزالة ${esc(file.name)}">${icon("x", 13)}</button></span>`).join("")}</div><textarea id="aiMessageInput" name="message" rows="1" maxlength="6000" placeholder="اكتب رسالتك..." aria-label="رسالتك إلى الوكيل" ${isSending ? "disabled" : ""}></textarea><div class="ai-composer-actions"><label class="ai-attach-button" title="إرفاق صور أو فيديو"><input id="aiFileInput" type="file" accept="image/jpeg,image/png,image/webp,image/heic,video/mp4,video/quicktime" multiple ${isSending ? "disabled" : ""}>${icon("paperclip", 18)}<span>إرفاق ملف</span></label><small>حتى 4 ملفات</small><button type="submit" class="ai-send-button" aria-label="إرسال الرسالة" title="إرسال" ${isSending ? "disabled" : ""}>${icon(isSending ? "loader-circle" : "arrow-up", 18)}</button></div></form>
		</div>
	</section>`;
}

function updateChats(chats) {
	saveChats(chats);
	refresh();
}

async function loadAgentConfig() {
	try {
		const [agentsResponse, statusResponse] = await Promise.all([fetch("/api/ai/agents"), fetch("/api/ai/status")]);
		const agentResult = await agentsResponse.json();
		const statusResult = await statusResponse.json();
		if (!agentsResponse.ok) throw new Error(agentResult.error || "تعذر تحميل الوكلاء.");
		if (!statusResponse.ok) throw new Error(statusResult.error || "تعذر تحميل إعدادات Gemini.");
		agents = agentResult.agents || [];
		resources = agentResult.resources || [];
		aiStatus = { ...statusResult, models: [], modelsByProvider: {} };
		if (!agents.some(agent => agent.id === selectedAgentId)) selectedAgentId = agents[0]?.id || "";
		if (selectedAgentId) localStorage.setItem("wird:ai-agent", selectedAgentId);
		for (const provider of ["google", "openrouter"]) {
			if (!aiStatus.providers?.[provider]?.configured) continue;
			const modelsResponse = await fetch(`/api/ai/models/${provider}`);
			const modelResult = await modelsResponse.json();
			if (modelsResponse.ok) aiStatus.modelsByProvider[provider] = modelResult.models || [];
			else aiStatus.modelError = modelResult.error || `تعذر تحميل نماذج ${providerLabels[provider]}.`;
		}
		aiStatus.models = aiStatus.modelsByProvider.google || [];
	} catch (error) {
		aiStatus.error = error.message;
	}
}

export function getStatus() {
	return aiStatus;
}

export function getModel() {
	return selectedAgent()?.model || aiStatus.model || "gemini-3.1-flash-lite";
}

async function saveAgents(nextAgents) {
	const response = await fetch("/api/ai/agents", {
		method: "PUT",
		headers: { "Content-Type": "application/json" },
		body: JSON.stringify({ agents: nextAgents }),
	});
	const result = await response.json().catch(() => ({}));
	if (!response.ok) throw new Error(result.error || "تعذر حفظ إعدادات الوكلاء.");
	agents = result.agents;
	resources = result.resources || resources;
	if (!agents.some(agent => agent.id === selectedAgentId)) selectedAgentId = agents[0]?.id || "";
	if (selectedAgentId) localStorage.setItem("wird:ai-agent", selectedAgentId);
	editingAgent = null;
	refresh();
}

function beginAgentEdit(agent) {
	editingAgent = structuredClone(agent);
	refresh();
}

function beginNewAgent() {
	if (agents.length >= 5) {
		toast("وصلت إلى الحد الأقصى وهو خمسة وكلاء.");
		return;
	}
	const role = ["data", "data_plus", "product", "audit", "repair"].find(item => !agents.some(agent => agent.role === item)) || "custom";
	const id = uid("agent");
	const roleNames = { data: "محرر بياناتي", data_plus: "المحرر المتقدم", product: "مقترح التطوير", audit: "الفاحص البرمجي", repair: "منسق الإصلاح" };
	const fullScope = resources.slice();
	const readScope = role === "data" ? fullScope.filter(item => !["settings/preferences", "usage/records"].includes(item)) : fullScope;
	const writeScope = ["product", "audit"].includes(role) ? [] : fullScope.filter(item => item !== "ai/activity");
	selectedAgentId = id;
	editingAgent = {
		id, name: roleNames[role] || "وكيل جديد", provider: "google", model: "gemini-3.1-flash-lite", role,
		goal: roleGoals[role] || "حدد تخصص هذا الوكيل وطريقة عمله.", temperature: 0.2, maxOutputTokens: 4096,
		allowCodeRead: ["product", "audit", "repair"].includes(role), allowCodeEdits: role === "repair",
		allowTests: ["audit", "repair"].includes(role), allowAgentConsult: role === "repair",
		readResources: readScope, writeResources: writeScope,
	};
	refresh();
}

async function submitAgentForm(event) {
	event.preventDefault();
	const form = event.target;
	if (!form || form.tagName !== "FORM" || form.id !== "aiAgentForm") return;
	const status = form.querySelector(".ai-agent-save-status");
	const submit = form.querySelector('[type="submit"]');
	if (submit) submit.disabled = true;
	if (status) status.textContent = "جارٍ حفظ إعدادات الوكيل…";
	try {
		if (!editingAgent) throw new Error("انتهت جلسة التحرير؛ افتح إعدادات الوكيل مجددًا.");
		const data = new FormData(form);
		const edited = {
			...editingAgent,
			name: String(data.get("name") || "").trim(),
			provider: String(data.get("provider") || "google"),
			goal: String(data.get("goal") || "").trim(),
			model: String(data.get("model") || (data.get("provider") === "openrouter" ? "openai/gpt-4o-mini" : "gemini-3.1-flash-lite")),
			role: String(data.get("role") || "custom"),
			temperature: Number(data.get("temperature") || 0.2),
			maxOutputTokens: Number(data.get("maxOutputTokens") || 4096),
			allowCodeRead: Boolean(form.elements.namedItem("allowCodeRead")?.checked),
			allowCodeEdits: Boolean(form.elements.namedItem("allowCodeEdits")?.checked),
			allowTests: Boolean(form.elements.namedItem("allowTests")?.checked),
			allowAgentConsult: Boolean(form.elements.namedItem("allowAgentConsult")?.checked),
			readResources: data.getAll("readResources"),
			writeResources: data.getAll("writeResources"),
		};
		const next = agents.some(agent => agent.id === edited.id) ? agents.map(agent => agent.id === edited.id ? edited : agent) : [...agents, edited];
		await saveAgents(next);
		toast("تم حفظ الوكيل وصلاحياته.");
	} catch (error) {
		if (status?.isConnected) status.textContent = `تعذر الحفظ: ${error.message}`;
		toast(error.message);
	} finally {
		if (submit?.isConnected) submit.disabled = false;
	}
}

async function handleAiSetting(action, button) {
	button.disabled = true;
	const provider = button.dataset.provider || "google";
	try {
		if (action === "save-key") {
			const key = document.querySelector(`[data-ai-key="${provider}"]`)?.value.trim();
			if (!key) throw new Error(`أدخل مفتاح ${providerLabels[provider]} أولاً.`);
			const response = await fetch(`/api/ai/key/${provider}`, { method: "PUT", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ key }) });
			const result = await response.json().catch(() => ({}));
			if (!response.ok) throw new Error(result.error || "تعذر حفظ المفتاح.");
			await loadAgentConfig();
			toast(`حُفظ مفتاح ${providerLabels[provider]} على هذا الجهاز.`);
		} else if (action === "test-key") {
			const model = button.closest("#aiAgentForm")?.querySelector('[name="model"]')?.value || button.closest("[data-ai-provider]")?.querySelector("[data-ai-test-model]")?.value || testModels[provider];
			if (!model) throw new Error("اختر نموذجًا متاحًا للاختبار أولًا.");
			const response = await fetch(`/api/ai/test/${provider}`, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ model }) });
			const result = await response.json().catch(() => ({}));
			if (!response.ok) throw new Error(result.error || "تعذر اختبار المفتاح.");
			toast(`اتصال ${providerLabels[provider]} يعمل · ${result.model}`);
		} else if (action === "refresh-models") {
			const response = await fetch(`/api/ai/models/${provider}?refresh=1`);
			const result = await response.json().catch(() => ({}));
			if (!response.ok) throw new Error(result.error || `تعذر تحميل نماذج ${providerLabels[provider]}.`);
			aiStatus.modelsByProvider ||= {};
			aiStatus.modelsByProvider[provider] = result.models || [];
			if (!testModels[provider] || !aiStatus.modelsByProvider[provider].some(model => model.id === testModels[provider])) testModels[provider] = aiStatus.modelsByProvider[provider][0]?.id || "";
			toast(`تم تحديث نماذج ${providerLabels[provider]} · ${result.models?.length || 0} نموذج`);
		} else if (action === "delete-key") {
			if (!window.confirm(`حذف مفتاح ${providerLabels[provider]} المحفوظ على هذا الجهاز؟`)) return;
			const response = await fetch(`/api/ai/key/${provider}`, { method: "DELETE" });
			const result = await response.json().catch(() => ({}));
			if (!response.ok) throw new Error(result.error || "تعذر حذف المفتاح.");
			await loadAgentConfig();
			toast(`حُذف مفتاح ${providerLabels[provider]}.`);
		}
		refresh();
	} catch (error) {
		toast(error.message);
	} finally {
		button.disabled = false;
	}
}

async function changeAgentProvider(provider) {
	if (!editingAgent || !providerLabels[provider]) return;
	editingAgent.provider = provider;
	const models = aiStatus.modelsByProvider?.[provider] || [];
	if (!models.length && aiStatus.providers?.[provider]?.configured) {
		const response = await fetch(`/api/ai/models/${provider}`);
		const result = await response.json().catch(() => ({}));
		if (response.ok) aiStatus.modelsByProvider[provider] = result.models || [];
		else aiStatus.modelError = result.error;
	}
	editingAgent.model = aiStatus.modelsByProvider?.[provider]?.[0]?.id || (provider === "google" ? "gemini-3.1-flash-lite" : "openai/gpt-4o-mini");
	refresh();
}

async function changeAgentModel(model) {
	const agent = selectedAgent();
	if (!agent || agent.model === model) return;
	try {
		await saveAgents(agents.map(item => item.id === agent.id ? { ...item, model } : item));
		toast(`تم حفظ ${model} كنموذج للوكيل «${agent.name}».`);
	} catch (error) {
		toast(error.message);
	}
}

async function refreshAgentModels(button) {
	const agent = selectedAgent();
	if (!agent) return;
	const provider = agent.provider || "google";
	button.disabled = true;
	try {
		const response = await fetch(`/api/ai/models/${provider}?refresh=1`);
		const result = await response.json().catch(() => ({}));
		if (!response.ok) throw new Error(result.error || `تعذر تحديث نماذج ${providerLabels[provider]}.`);
		aiStatus.modelsByProvider ||= {};
		aiStatus.modelsByProvider[provider] = result.models || [];
		refresh();
		toast(`تم تحديث قائمة ${providerLabels[provider]} · ${result.models?.length || 0} نموذج`);
	} catch (error) {
		toast(error.message);
	} finally {
		if (button.isConnected) button.disabled = false;
	}
}

function createChat() {
	const chats = getChats().slice();
	const chat = { id: uid("chat"), title: "", createdAt: new Date().toISOString(), updatedAt: new Date().toISOString(), messages: [] };
	chats.unshift(chat);
	selectedChatId = chat.id;
	updateChats(chats.slice(0, 50));
}

function replaceChat(chatId, updater) {
	const chats = getChats().map(chat => chat.id === chatId ? updater(chat) : chat);
	updateChats(chats);
}

async function submitMessage(event) {
	event.preventDefault();
	if (isSending) return;
	const input = document.getElementById("aiMessageInput");
	const text = input?.value.trim() || "";
	if (!text && !draftFiles.length) return;
	let chats = getChats();
	let chat = chats.find(item => item.id === selectedChatId);
	if (!chat) {
		createChat();
		chats = getChats();
		chat = chats.find(item => item.id === selectedChatId);
	}
	const attachments = draftFiles.map(file => ({ name: file.name, type: file.type, size: file.size }));
	const userMessage = { id: uid("message"), role: "user", text, attachments, createdAt: new Date().toISOString() };
	const messages = [...chat.messages, userMessage];
	const title = chat.title || text.slice(0, 44) || attachments[0]?.name || "محادثة جديدة";
	replaceChat(chat.id, current => ({ ...current, title, messages, updatedAt: userMessage.createdAt }));
	const files = draftFiles.slice();
	draftFiles = [];
	isSending = true;
	const startedAt = Date.now();
	refresh();
	clearInterval(thinkingTimer);
	thinkingTimer = window.setInterval(() => {
		const label = document.querySelector("[data-ai-thinking-label]");
		if (label) {
			const elapsed = Math.floor((Date.now() - startedAt) / 1000);
			const agent = selectedAgent();
			label.textContent = elapsed < 5
				? `جارٍ الاتصال بـ ${providerLabels[agent?.provider || "google"]} · ${agent?.model || ""}`
				: elapsed < 18 ? `النموذج يعالج الطلب · ${elapsed} ث` : `ما زال الطلب قيد المعالجة · ${elapsed} ث`;
		}
	}, 1000);

	try {
		const agent = selectedAgent();
		if (!agent) throw new Error("لم يتم تحميل وكيل. تحقق من اتصال الخادم.");
		const body = new FormData();
		body.set("chatId", chat.id);
		body.set("agentId", agent.id);
		const history = messages.slice(-24).map(message => ({ role: message.role, text: message.text }));
		if (history[0]?.role === "assistant") history.shift();
		body.set("history", JSON.stringify(history));
		for (const file of files) body.append("attachments", file, file.name);
		const response = await fetch("/api/ai/chat", { method: "POST", body });
		const result = await response.json().catch(() => ({}));
		if (!response.ok) throw new Error(result.error || `تعذر الاتصال بالمساعد (HTTP ${response.status}).`);
		const assistantMessage = {
			id: uid("message"), role: "assistant", text: result.text,
			agentName: result.agentName || agent.name,
			activity: result.activity || [],
			pendingActions: (result.pendingActions || []).map(action => ({ ...action, status: "pending" })),
			createdAt: new Date().toISOString(),
		};
		replaceChat(chat.id, current => ({ ...current, messages: [...current.messages, assistantMessage], updatedAt: assistantMessage.createdAt }));
	} catch (error) {
		replaceChat(chat.id, current => ({ ...current, messages: [...current.messages, { id: uid("message"), role: "assistant", text: `تعذر إكمال الطلب: ${error.message}`, retryMessageId: attachments.length ? "" : userMessage.id, createdAt: new Date().toISOString(), isError: true }] }));
	} finally {
		clearInterval(thinkingTimer);
		isSending = false;
		refresh();
		document.getElementById("aiMessages")?.scrollTo(0, document.getElementById("aiMessages").scrollHeight);
	}
}

function editUserMessage(chatId, messageId) {
	const chat = getChats().find(item => item.id === chatId);
	const index = chat?.messages.findIndex(message => message.id === messageId);
	const message = index >= 0 ? chat.messages[index] : null;
	if (!chat || !message?.text || message.attachments?.length) return;
	selectedChatId = chatId;
	updateChats(getChats().map(item => item.id === chatId ? { ...item, messages: item.messages.slice(0, index), updatedAt: new Date().toISOString() } : item));
	const input = document.getElementById("aiMessageInput");
	if (input) {
		input.value = message.text;
		input.focus();
	}
}

function retryUserMessage(chatId, messageId) {
	const chat = getChats().find(item => item.id === chatId);
	const index = chat?.messages.findIndex(message => message.id === messageId);
	const message = index >= 0 ? chat.messages[index] : null;
	if (!chat || !message?.text || message.attachments?.length) return;
	selectedChatId = chatId;
	updateChats(getChats().map(item => item.id === chatId ? { ...item, messages: item.messages.slice(0, index), updatedAt: new Date().toISOString() } : item));
	const input = document.getElementById("aiMessageInput");
	if (!input) return;
	input.value = message.text;
	submitMessage({ preventDefault() {} });
}

async function resolveAction(button, approve) {
	const { id, chatId } = button.dataset;
	button.disabled = true;
	try {
		const response = await fetch("/api/ai/action", {
			method: "POST",
			headers: { "Content-Type": "application/json" },
			body: JSON.stringify({ actionId: id, chatId, approve }),
		});
		const result = await response.json().catch(() => ({}));
		if (!response.ok) throw new Error(result.error || "تعذر تطبيق التغيير.");
		replaceChat(chatId, chat => ({ ...chat, messages: chat.messages.map(message => ({
			...message,
			pendingActions: (message.pendingActions || []).map(action => action.id === id ? { ...action, status: approve ? "applied" : "cancelled" } : action),
		})) }));
		toast(approve ? "تم تطبيق التغيير." : "تم إلغاء التغيير المقترح.");
	} catch (error) {
		button.disabled = false;
		toast(error.message);
	}
}

export function initialize(options) {
	getChats = options.getChats;
	saveChats = options.saveChats;
	refresh = options.refresh;
	toast = options.toast;
	loadAgentConfig().then(refresh);
	document.addEventListener("toggle", event => {
		if (!event.target?.matches?.("[data-settings-section]")) return;
		const open = [...document.querySelectorAll("[data-settings-section][open]")].map(section => section.dataset.settingsSection);
		localStorage.setItem("wird:settings-open", JSON.stringify(open));
	}, true);
	document.addEventListener("submit", event => {
		if (event.target?.id === "aiChatForm") submitMessage(event);
		if (event.target?.id === "aiAgentForm") submitAgentForm(event);
	});
	document.addEventListener("change", event => {
		if (event.target?.matches("#aiAgentForm [name=provider]")) {
			changeAgentProvider(event.target.value).catch(error => toast(error.message));
			return;
		}
		if (event.target?.matches("[data-ai-agent-select]")) {
			selectedAgentId = event.target.value;
			localStorage.setItem("wird:ai-agent", selectedAgentId);
			refresh();
			return;
		}
		if (event.target?.matches("[data-ai-agent-model]")) {
			changeAgentModel(event.target.value);
			return;
		}
		if (event.target?.matches("[data-ai-test-model]")) {
			testModels[event.target.dataset.provider] = event.target.value;
			return;
		}
		if (event.target?.matches("[data-ai-model]")) {
			changeAgentModel(event.target.value);
			return;
		}
		if (event.target?.id !== "aiFileInput") return;
		const files = [...(event.target.files || [])];
		const combined = [...draftFiles, ...files];
		if (combined.length > 4) {
			toast("يمكن إرفاق أربعة ملفات كحد أقصى.");
			event.target.value = "";
			return;
		}
		if (combined.some(file => !["image/jpeg", "image/png", "image/webp", "image/heic", "video/mp4", "video/quicktime"].includes(file.type))) {
			toast("الأنواع المدعومة: JPEG وPNG وWebP وHEIC وMP4 وMOV.");
			event.target.value = "";
			return;
		}
		if (combined.some(file => file.size > 30 * 1024 * 1024) || combined.reduce((total, file) => total + file.size, 0) > 50 * 1024 * 1024) {
			toast("الحد الأقصى لكل ملف 30 ميغابايت، ولمجموع الملفات 50 ميغابايت.");
			event.target.value = "";
			return;
		}
		draftFiles = combined;
		event.target.value = "";
		refresh();
	});
	document.addEventListener("click", event => {
		const settingButton = event.target.closest("[data-ai-setting]");
		if (settingButton) {
			handleAiSetting(settingButton.dataset.aiSetting, settingButton);
			return;
		}
		const button = event.target.closest("[data-ai-action]");
		if (!button) return;
		const { aiAction: action, id } = button.dataset;
		if (action === "settings-expand-all" || action === "settings-collapse-all") {
			const open = action === "settings-expand-all";
			document.querySelectorAll("[data-settings-section]").forEach(section => { section.open = open; });
			localStorage.setItem("wird:settings-open", JSON.stringify(open ? [...document.querySelectorAll("[data-settings-section]")].map(section => section.dataset.settingsSection) : []));
			return;
		}
		if (action === "new-chat") createChat();
		if (action === "suggestion") {
			const input = document.getElementById("aiMessageInput");
			if (input) {
				input.value = button.dataset.text || "";
				input.focus();
			}
		}
		if (action === "scroll-top" || action === "scroll-bottom") {
			const messages = document.getElementById("aiMessages");
			messages?.scrollTo({ top: action === "scroll-top" ? 0 : messages.scrollHeight, behavior: "smooth" });
		}
		if (action === "edit-message") editUserMessage(button.dataset.chatId, id);
		if (action === "retry-message") retryUserMessage(button.dataset.chatId, id);
		if (action === "refresh-agent-models") refreshAgentModels(button);
		if (action === "add-agent" || action === "add-agent-settings") beginNewAgent();
		if (action === "edit-agent" && selectedAgent()) beginAgentEdit(selectedAgent());
		if (action === "edit-agent-settings") {
			const agent = agents.find(item => item.id === id);
			if (agent) beginAgentEdit(agent);
		}
		if (action === "delete-agent-settings") {
			const target = agents.find(agent => agent.id === id);
			if (!target || agents.length <= 1 || !window.confirm(`حذف الوكيل «${target.name}»؟`)) return;
			const remaining = agents.filter(agent => agent.id !== id);
			if (selectedAgentId === id) selectedAgentId = remaining[0]?.id || "";
			localStorage.setItem("wird:ai-agent", selectedAgentId);
			saveAgents(remaining).then(() => toast("تم حذف الوكيل.")).catch(error => toast(error.message));
		}
		if (action === "close-agent-editor") {
			event.preventDefault();
			editingAgent = null;
			refresh();
		}
		if (action === "delete-agent") {
			if (agents.length < 2 || !selectedAgent() || !window.confirm(`حذف الوكيل «${selectedAgent().name}»؟`)) return;
			const remaining = agents.filter(agent => agent.id !== selectedAgentId);
			selectedAgentId = remaining[0]?.id || "";
			localStorage.setItem("wird:ai-agent", selectedAgentId);
			saveAgents(remaining).then(() => toast("تم حذف الوكيل.")).catch(error => toast(error.message));
		}
		if (action === "select-chat") {
			selectedChatId = id;
			draftFiles = [];
			refresh();
		}
		if (action === "delete-chat") {
			if (!window.confirm("حذف هذه المحادثة من هذا الجهاز؟")) return;
			const chats = getChats().filter(chat => chat.id !== id);
			if (selectedChatId === id) selectedChatId = chats[0]?.id || "";
			updateChats(chats);
		}
		if (action === "remove-file") {
			draftFiles.splice(Number(button.dataset.index), 1);
			refresh();
		}
		if (action === "approve") resolveAction(button, true);
		if (action === "cancel") resolveAction(button, false);
	});
}