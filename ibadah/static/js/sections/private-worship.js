import { esc, icon, number } from "../common.js";
import { renderNightSession } from "./night-session.js";

export function localDaySession(dateKey) {
	const [year, month, day] = String(dateKey).split("-").map(Number);
	const start = new Date(year, month - 1, day);
	if (!Number.isFinite(start.getTime()) || start.getFullYear() !== year || start.getMonth() !== month - 1 || start.getDate() !== day) {
		throw new Error("تاريخ اليوم غير صالح.");
	}
	const end = new Date(year, month - 1, day + 1);
	return {
		startAt: start.toISOString(),
		endAt: end.toISOString(),
		dayBased: true,
		timezoneOffsetMinutes: start.getTimezoneOffset(),
	};
}

export function formatDuration(totalSeconds) {
	const seconds = Math.max(0, Math.floor(Number(totalSeconds) || 0));
	const hours = Math.floor(seconds / 3600);
	const minutes = Math.floor((seconds % 3600) / 60);
	const remainder = seconds % 60;
	return [hours, minutes, remainder].map(value => String(value).padStart(2, "0")).join(":");
}

export function getElapsedSeconds(entry, now = Date.now(), endAt = Infinity) {
	const saved = Math.max(0, Number(entry.elapsedSeconds) || 0);
	if (!entry.startedAt) return saved;
	const stopAt = Math.min(now, Number.isFinite(endAt) ? endAt : now);
	return saved + Math.max(0, Math.floor((stopAt - new Date(entry.startedAt).getTime()) / 1000));
}

async function request(path, options = {}) {
	const response = await fetch(path, {
		...options,
		headers: { ...(options.body ? { "Content-Type": "application/json" } : {}), ...options.headers },
	});
	const result = await response.json().catch(() => ({}));
	if (!response.ok) throw new Error(result.error || "تعذر حفظ بيانات العبادة السرية على الجهاز.");
	return result;
}

export async function loadPrivateDayRecord(date) {
	return request(`/api/private-worship/day/${encodeURIComponent(date)}`);
}

export async function savePrivateDayRecord(record) {
	return request(`/api/private-worship/day/${encodeURIComponent(record.date)}`, { method: "PUT", body: JSON.stringify(record) });
}

export async function loadPrivateArchives() {
	return request("/api/private-worship/archives");
}

function renderEntry(entry, window) {
	const endAt = new Date(window.endAt).getTime();
	const elapsed = getElapsedSeconds(entry, Date.now(), endAt);
	const remaining = entry.timerMode === "down" ? Math.max(0, Number(entry.targetSeconds || 0) - elapsed) : elapsed;
	const complete = entry.timerMode === "down" && remaining === 0 && Number(entry.targetSeconds) > 0;
	return `<article class="private-entry" data-private-entry="${esc(entry.id)}">
		<div class="private-entry-heading"><span class="private-entry-mark">${icon(entry.timerMode === "down" ? "timer" : "hourglass", 18)}</span><div><h3>${esc(entry.name)}</h3><small>${number(entry.repetitions || 0)} مرة ${complete ? "· اكتمل المؤقت" : ""}</small></div><button class="private-icon-button" type="button" data-action="private-remove" data-id="${esc(entry.id)}" aria-label="حذف هذا العمل">${icon("trash-2", 16)}</button></div>
		<div class="private-entry-timer" data-private-timer="${esc(entry.id)}">${formatDuration(remaining)}</div>
		<div class="private-entry-actions"><button class="settings-button secondary" type="button" data-action="private-timer" data-id="${esc(entry.id)}" ${complete ? "disabled" : ""}>${icon(entry.startedAt ? "pause" : "play", 15)} ${entry.startedAt ? "إيقاف الوقت" : "بدء الوقت"}</button><button class="settings-button primary" type="button" data-action="private-count" data-id="${esc(entry.id)}">${icon("plus", 15)} تسجيل مرة</button></div>
	</article>`;
}

function renderArchive(record) {
	const date = new Date(`${record.date}T12:00:00`);
	const title = date.toLocaleDateString("ar", { weekday: "long", day: "numeric", month: "long", year: "numeric" });
	return `<details class="private-archive"><summary><span>${icon("archive", 16)} ${esc(title)}</span><small>${number(record.entries?.length || 0)} أعمال · ${number((record.entries || []).reduce((sum, entry) => sum + (Number(entry.repetitions) || 0), 0))} مرة</small></summary><div class="private-archive-entries">${(record.entries || []).map(entry => `<div><strong>${esc(entry.name)}</strong><span>${number(entry.repetitions || 0)} مرة</span><small>${formatDuration(entry.elapsedSeconds || 0)}</small></div>`).join("") || "<p>لم تسجّل أعمالًا في هذا اليوم.</p>"}</div></details>`;
}

export function render({ state = {}, nightWindow = null, loading = false, error = "" } = {}) {
	const today = new Date().toLocaleDateString("ar", { weekday: "long", day: "numeric", month: "long", year: "numeric" });
	const nightSessions = state["private-worship/night-sessions"] || [];
	return `<section class="private-page">
		<header class="private-hero"><span class="private-hero-mark">${icon("moon-star", 23)}</span><div><p class="eyebrow">${esc(today)} · تندوف</p><h2 class="section-title">العبادات السرية</h2><p>جلسة ليلية واحدة من العشاء حتى الفجر، تُحفظ محليًا.</p></div><button class="private-icon-button private-blackout-button" type="button" data-action="private-blackout" aria-label="إظهار شاشة سوداء" title="إظهار شاشة سوداء">${icon("moon", 17)}</button></header>
		${renderNightSession({ sessions: nightSessions, window: nightWindow, loading, error })}
	</section>`;
}
