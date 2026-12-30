import { dailyPlanAchievementMetrics } from "./sections/daily-plan-state.js";

export function generateAchievements(state = {}) {
	const counters = state["dhikr/counters"] || [];
	const challenges = state["challenges/active"] || [];
	const notes = state["ideas/notes"] || [];
	const duas = state["dua/items"] || [];
	const readings = state["dua/readings"] || [];
	const nightSessions = state["private-worship/night-sessions"] || [];
	const planMetrics = dailyPlanAchievementMetrics(state["daily-plan/plan"]);
	const total = counters.reduce((sum, item) => sum + (Number(item.total) || 0), 0);
	const readingDays = new Set(readings.map(item => item.day).filter(Boolean));
	const completedNightSessions = nightSessions.filter(session => {
		if (Array.isArray(session.activities)) return session.status === "ended" && session.endReason === "fajr" && session.activities.some(activity => activity.type === "qiyam" && activity.witrDone);
		return session.status === "completed" && Array.isArray(session.segments) && session.segments.length > 0 && session.segments.every(segment => segment.completedAt);
	});
	const nightDays = new Set(completedNightSessions.map(session => {
		if (session.nightDate) return session.nightDate;
		const date = new Date(session.startedAt);
		return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
	}));
	const activeDays = new Set([
		...counters.flatMap(item => item.activityDates || []),
		...challenges.flatMap(item => item.dates || []),
		...readingDays,
		...nightDays,
		...planMetrics.completedDays,
	]).size;
	const categoryDone = category => planMetrics.categories.has(category);
	const catalog = [
		["first", "بداية الذكر", "سجّل ٣٣ تسبيحة", total >= 33, "dhikr", "سهل"],
		["hundred", "مئة ذكر", "اجمع ١٠٠ تسبيحة", total >= 100, "dhikr", "سهل"],
		["thousand", "ألف ذكر", "اجمع ١٠٠٠ تسبيحة", total >= 1000, "dhikr", "صعب"],
		["challenge", "خطوة التزام", "أكمل يومًا في أحد التحديات", challenges.some(item => (item.dates || []).length), "app", "سهل"],
		["three-days", "ثلاثة أيام حاضرة", "نشاط في ثلاثة أيام مختلفة", activeDays >= 3, "consistency", "متوسط"],
		["week", "عادة تنمو", "نشاط في سبعة أيام مختلفة", activeDays >= 7, "consistency", "متوسط"],
		["month", "شهر من الخطوات", "نشاط في ثلاثين يومًا مختلفًا", activeDays >= 30, "consistency", "صعب"],
		["writer", "أثر مكتوب", "احفظ أول مسودة", notes.length > 0, "app", "سهل"],
		["dua-reader", "قارئ الدعاء", "سجّل قراءة دعاء", readings.length > 0, "worship", "سهل"],
		["dua-three-days", "ورد الدعاء", "اقرأ دعاءً في ثلاثة أيام", readingDays.size >= 3, "worship", "متوسط"],
		["dua-week", "مواظبة الدعاء", "اقرأ دعاءً في سبعة أيام", readingDays.size >= 7, "worship", "صعب"],
		["important-dua", "دعاء قريب", "ميّز دعاءً لمتابعته", duas.some(item => item.important), "worship", "سهل"],
		["night-session", "قيام الليل", "سجّل الوتر وأتم جلسة ليلية حتى الفجر", completedNightSessions.length >= 1, "worship", "متوسط"],
		["night-three", "ثلاث ليالٍ", "أكمل جلسات العبادة في ثلاثة أيام", nightDays.size >= 3, "worship", "متوسط"],
		["night-week", "مواظبة ليلية", "أكمل جلسات العبادة في سبعة أيام", nightDays.size >= 7, "worship", "صعب"],
		["plan-first", "أول يوم مخطط", "أكمل مهمة من خطتك اليومية", planMetrics.completedTasks >= 1, "life", "سهل"],
		["plan-three-days", "خطة تثبت", "أكمل مهامًا في ثلاثة أيام", planMetrics.completedDays.size >= 3, "life", "متوسط"],
		["plan-week", "أسبوع متوازن", "أكمل مهامًا في سبعة أيام", planMetrics.completedDays.size >= 7, "life", "صعب"],
		["health-step", "عناية بالنفس", "أكمل مهمة صحية من خطتك", categoryDone("health"), "life", "متوسط"],
		["family-step", "صلة واهتمام", "أكمل مهمة أسرية من خطتك", categoryDone("family"), "life", "متوسط"],
		["learning-step", "طالب معرفة", "أكمل مهمة تعلم من خطتك", categoryDone("learning"), "life", "متوسط"],
		["work-step", "وفاء بالعمل", "أكمل مهمة عمل من خطتك", categoryDone("work"), "life", "متوسط"],
		["worship-step", "قربة مقصودة", "أكمل مهمة عبادة من خطتك", categoryDone("worship"), "life", "متوسط"],
		["personal-step", "وعد للنفس", "أكمل مهمة شخصية من خطتك", categoryDone("personal"), "life", "متوسط"],
		["daily-plan-builder", "صانع يومه", "أضف ثلاث مهام إلى خطتك", (state["daily-plan/plan"]?.tasks || []).length >= 3, "life", "سهل"],
	].map(([id, title, description, done, category, difficulty]) => ({ id, title, description, done, category, difficulty }));

	return { catalog };
}
