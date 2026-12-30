export function localDateKey(date = new Date()) {
	return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

function localDateTime(dateKey, time) {
	const match = /^(\d{2}):(\d{2})$/.exec(String(time || ""));
	if (!match) return null;
	const [year, month, day] = dateKey.split("-").map(Number);
	const value = new Date(year, month - 1, day, Number(match[1]), Number(match[2]), 0, 0);
	return value.getFullYear() === year && value.getMonth() === month - 1 && value.getDate() === day ? value : null;
}

function dateOffset(date, offset) {
	const value = new Date(date.getFullYear(), date.getMonth(), date.getDate() + offset, 12);
	return localDateKey(value);
}

export function nightWindowFor(schedules = {}, now = new Date()) {
	const todayKey = localDateKey(now);
	const today = schedules[todayKey];
	const previous = schedules[dateOffset(now, -1)];
	const next = schedules[dateOffset(now, 1)];
	if (!today || !previous || !next) throw new Error("لم تصل مواقيت العشاء والفجر للأيام المطلوبة.");

	const todayFajr = localDateTime(todayKey, today.fajr);
	const todayIsha = localDateTime(todayKey, today.isha);
	const previousIsha = localDateTime(previous.date, previous.isha);
	const nextFajr = localDateTime(next.date, next.fajr);
	if (!todayFajr || !todayIsha || !previousIsha || !nextFajr) throw new Error("وقت العشاء أو الفجر غير صالح.");

	if (now < todayFajr) {
		return { nightDate: previous.date, startAt: previousIsha.toISOString(), fajrAt: todayFajr.toISOString(), status: "open" };
	}
	if (now >= todayIsha) {
		return { nightDate: todayKey, startAt: todayIsha.toISOString(), fajrAt: nextFajr.toISOString(), status: "open" };
	}
	return { nightDate: todayKey, startAt: todayIsha.toISOString(), fajrAt: nextFajr.toISOString(), status: "upcoming" };
}

function createActivity(id, type, title, fields = {}) {
	return {
		id,
		type,
		title,
		elapsedSeconds: 0,
		timerStartedAt: "",
		notes: "",
		...fields,
	};
}

export function createNightWorshipSession(window, now = new Date(), options = {}) {
	const start = new Date(window?.startAt);
	const fajr = new Date(window?.fajrAt);
	const current = now instanceof Date ? now : new Date(now);
	if (!Number.isFinite(start.getTime()) || !Number.isFinite(fajr.getTime()) || fajr <= start) {
		throw new TypeError("نافذة العشاء والفجر غير صالحة.");
	}
	if (window.status !== "open" || current < start || current >= fajr) {
		throw new RangeError("تبدأ الجلسة بعد العشاء وتنتهي عند الفجر فقط.");
	}
	const id = `night-${window.nightDate}`;
	return {
		id,
		nightDate: window.nightDate,
		windowStartAt: start.toISOString(),
		fajrAt: fajr.toISOString(),
		startedAt: current.toISOString(),
		endedAt: "",
		endReason: "",
		status: "active",
		activities: [
			createActivity(`${id}-qiyam`, "qiyam", "قيام الليل", {
				shafPairsGoal: Math.max(1, Number(options.shafPairsGoal) || 4),
				shafPairsDone: 0,
				witrRakahs: [1, 3, 5, 7].includes(Number(options.witrRakahs)) ? Number(options.witrRakahs) : 1,
				witrDone: false,
			}),
			createActivity(`${id}-dua`, "dua", "الدعاء", { count: 0, targetCount: 3, durationMinutes: 10, text: "" }),
			createActivity(`${id}-quran`, "quran", "قراءة القرآن", { startPage: 1, currentPage: 1, targetPages: 2 }),
			createActivity(`${id}-dhikr`, "dhikr", "الأذكار", { dhikrName: "سبحان الله", count: 0, targetCount: 33, durationMinutes: 10 }),
		],
	};
}

export function updateNightWorshipSession(session, now = new Date()) {
	if (!session || session.status !== "active") return session;
	const current = now instanceof Date ? now : new Date(now);
	const fajr = new Date(session.fajrAt);
	if (current < fajr) return session;
	const stoppedAt = fajr.getTime();
	const activities = (session.activities || []).map(activity => {
		if (!activity.timerStartedAt) return activity;
		const elapsed = Math.max(0, Math.floor((stoppedAt - new Date(activity.timerStartedAt).getTime()) / 1000));
		return {
			...activity,
			elapsedSeconds: (Number(activity.elapsedSeconds) || 0) + elapsed,
			timerStartedAt: "",
		};
	});
	return { ...session, activities, status: "ended", endedAt: fajr.toISOString(), endReason: "fajr" };
}

export function updateNightActivity(session, activityId, patch) {
	if (!session || session.status !== "active") return session;
	return {
		...session,
		activities: (session.activities || []).map(activity => activity.id === activityId ? { ...activity, ...patch } : activity),
	};
}

export function recordShafPair(session, activityId) {
	const activity = session?.activities?.find(item => item.id === activityId && item.type === "qiyam");
	if (!activity || activity.witrDone) return session;
	return updateNightActivity(session, activityId, { shafPairsDone: Math.min(100, activity.shafPairsDone + 1) });
}

export function recordWitr(session, activityId) {
	const activity = session?.activities?.find(item => item.id === activityId && item.type === "qiyam");
	if (!activity || activity.witrDone || activity.shafPairsDone < 1) return session;
	return updateNightActivity(session, activityId, { witrDone: true });
}

export function incrementActivityCount(session, activityId, amount = 1) {
	const activity = session?.activities?.find(item => item.id === activityId);
	if (!activity || !["dua", "dhikr", "other"].includes(activity.type)) return session;
	return updateNightActivity(session, activityId, { count: Math.max(0, (Number(activity.count) || 0) + amount) });
}

export function setQuranPage(session, activityId, page) {
	const activity = session?.activities?.find(item => item.id === activityId && item.type === "quran");
	if (!activity) return session;
	const currentPage = Math.max(1, Math.min(604, Math.floor(Number(page) || 1)));
	return updateNightActivity(session, activityId, { currentPage });
}

export function toggleActivityTimer(session, activityId, now = new Date()) {
	const activity = session?.activities?.find(item => item.id === activityId);
	if (!activity || session.status !== "active") return session;
	const at = now instanceof Date ? now : new Date(now);
	if (!activity.timerStartedAt) return updateNightActivity(session, activityId, { timerStartedAt: at.toISOString() });
	const elapsed = Math.max(0, Math.floor((at.getTime() - new Date(activity.timerStartedAt).getTime()) / 1000));
	return updateNightActivity(session, activityId, {
		elapsedSeconds: (Number(activity.elapsedSeconds) || 0) + elapsed,
		timerStartedAt: "",
	});
}

export function addCustomNightActivity(session, title) {
	if (!session || session.status !== "active") return session;
	const cleanTitle = String(title || "").trim().slice(0, 80);
	if (!cleanTitle) return session;
	const id = `${session.id}-other-${Date.now()}`;
	return { ...session, activities: [...session.activities, createActivity(id, "other", cleanTitle, { count: 0, targetCount: 1 })] };
}

export function activityElapsedSeconds(activity, now = new Date()) {
	const running = activity?.timerStartedAt ? Math.max(0, Math.floor((new Date(now).getTime() - new Date(activity.timerStartedAt).getTime()) / 1000)) : 0;
	return Math.max(0, (Number(activity?.elapsedSeconds) || 0) + running);
}