export function localDateKey(date = new Date()) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

export function resolveFajrAt(now, fajrTime) {
  const match = /^(\d{2}):(\d{2})$/.exec(String(fajrTime || ""));
  if (!match) throw new TypeError("أدخل وقت فجر صالحًا.");
  const hours = Number(match[1]);
  const minutes = Number(match[2]);
  if (hours > 23 || minutes > 59) throw new TypeError("أدخل وقت فجر صالحًا.");
  const fajr = new Date(now.getFullYear(), now.getMonth(), now.getDate(), hours, minutes, 0, 0);
  if (fajr <= now) fajr.setDate(fajr.getDate() + 1);
  return fajr.toISOString();
}

export function defaultNightSegments(options = {}) {
  return [
    { title: "قيام الليل", mode: "timer-count", durationMinutes: options.qiyamMinutes ?? 15, countUnit: "ركعة", targetCount: options.rakaatGoal ?? 8 },
    { title: "الدعاء", mode: "timer", durationMinutes: options.duaMinutes ?? 15, countUnit: "", targetCount: 0 },
    { title: "قراءة القرآن", mode: "timer-count", durationMinutes: options.quranMinutes ?? 15, countUnit: "صفحة", targetCount: options.pagesGoal ?? 5 },
    { title: "أذكار واستغفار", mode: "timer-count", durationMinutes: options.dhikrMinutes ?? 15, countUnit: "مرة", targetCount: options.dhikrGoal ?? 33 },
  ];
}

export function createNightSession({ id, now = new Date(), fajrTime, segments = defaultNightSegments() }) {
  const start = now instanceof Date ? now : new Date(now);
  if (!Number.isFinite(start.getTime())) throw new TypeError("وقت بدء الجلسة غير صالح.");
  const fajrAt = resolveFajrAt(start, fajrTime);
  return {
    id,
    startedAt: start.toISOString(),
    fajrAt,
    endedAt: "",
    endReason: "",
    currentIndex: 0,
    status: "active",
    segments: segments.map((segment, index) => ({
      id: `${id}-segment-${index + 1}`,
      title: String(segment.title || `فقرة ${index + 1}`),
      mode: ["timer-count", "timer", "count"].includes(segment.mode) ? segment.mode : "timer",
      durationMinutes: Math.max(0, Number(segment.durationMinutes) || 0),
      countUnit: String(segment.countUnit || ""),
      targetCount: Math.max(0, Math.floor(Number(segment.targetCount) || 0)),
      count: 0,
      elapsedSeconds: 0,
      timerStartedAt: "",
      completedAt: "",
    })),
  };
}

export function currentNightSegment(session) {
  if (!session || session.status !== "active") return null;
  return session.segments?.[session.currentIndex] || null;
}

function advance(session, at, reason = "completed") {
  const segments = session.segments.map((segment, index) => index === session.currentIndex
    ? {
      ...segment,
      elapsedSeconds: Math.min(
        Number(segment.durationMinutes) > 0 ? Math.floor(Number(segment.durationMinutes) * 60) : Infinity,
        (Number(segment.elapsedSeconds) || 0) + (segment.timerStartedAt ? Math.max(0, Math.floor((at.getTime() - new Date(segment.timerStartedAt).getTime()) / 1000)) : 0),
      ),
      timerStartedAt: "",
      completedAt: at.toISOString(),
      completionReason: reason,
    }
    : segment);
  const currentIndex = session.currentIndex + 1;
  return currentIndex >= segments.length
    ? { ...session, segments, currentIndex, status: "completed", endedAt: at.toISOString(), endReason: "segments-complete" }
    : { ...session, segments, currentIndex };
}

export function updateNightSession(sessionValue, nowValue = new Date()) {
  const session = sessionValue;
  if (!session || session.status !== "active") return session;
  const now = nowValue instanceof Date ? nowValue : new Date(nowValue);
  const fajr = new Date(session.fajrAt);
  if (now >= fajr) {
    const segments = session.segments.map(segment => {
      if (!segment.timerStartedAt) return segment;
      const stoppedAt = fajr;
      const elapsedSeconds = Math.min(
        Math.floor(segment.durationMinutes * 60),
        (Number(segment.elapsedSeconds) || 0) + Math.max(0, Math.floor((stoppedAt.getTime() - new Date(segment.timerStartedAt).getTime()) / 1000)),
      );
      return { ...segment, elapsedSeconds, timerStartedAt: "" };
    });
    return { ...session, segments, status: "ended", endedAt: fajr.toISOString(), endReason: "fajr" };
  }
  const segment = currentNightSegment(session);
  if (!segment?.timerStartedAt) return session;
  const targetSeconds = Math.max(1, Math.floor(Number(segment.durationMinutes) * 60));
  const elapsedSeconds = (Number(segment.elapsedSeconds) || 0) + Math.max(0, Math.floor((now.getTime() - new Date(segment.timerStartedAt).getTime()) / 1000));
  if (elapsedSeconds >= targetSeconds) {
    const stoppedAt = new Date(new Date(segment.timerStartedAt).getTime() + Math.max(0, targetSeconds - (Number(segment.elapsedSeconds) || 0)) * 1000);
    const stopped = { ...session, segments: session.segments.map((item, index) => index === session.currentIndex ? { ...item, elapsedSeconds: targetSeconds, timerStartedAt: "" } : item) };
    return advance(stopped, stoppedAt, "timer-complete");
  }
  return session;
}

export function startNightSegment(sessionValue, nowValue = new Date()) {
  const session = updateNightSession(sessionValue, nowValue);
  const segment = currentNightSegment(session);
  if (!segment || !["timer", "timer-count"].includes(segment.mode) || segment.timerStartedAt) return session;
  return { ...session, segments: session.segments.map((item, index) => index === session.currentIndex ? { ...item, timerStartedAt: new Date(nowValue).toISOString() } : item) };
}

export function pauseNightSegment(sessionValue, nowValue = new Date()) {
  const session = updateNightSession(sessionValue, nowValue);
  const segment = currentNightSegment(session);
  if (!segment?.timerStartedAt) return session;
  const stop = new Date(nowValue);
  const elapsed = Math.max(0, Math.floor((stop.getTime() - new Date(segment.timerStartedAt).getTime()) / 1000));
  const total = (Number(segment.elapsedSeconds) || 0) + elapsed;
  const target = Math.max(1, Math.floor(Number(segment.durationMinutes) * 60));
  const updated = { ...session, segments: session.segments.map((item, index) => index === session.currentIndex ? { ...item, elapsedSeconds: Math.min(total, target), timerStartedAt: "" } : item) };
  return total >= target ? advance(updated, stop, "timer-complete") : updated;
}

export function incrementNightSegment(sessionValue, nowValue = new Date()) {
  const session = updateNightSession(sessionValue, nowValue);
  const segment = currentNightSegment(session);
  if (!segment || !["timer-count", "count"].includes(segment.mode)) return session;
  const nextCount = segment.count + 1;
  const updated = { ...session, segments: session.segments.map((item, index) => index === session.currentIndex ? { ...item, count: nextCount } : item) };
  return segment.targetCount > 0 && nextCount >= segment.targetCount ? advance(updated, new Date(nowValue), "target-reached") : updated;
}

export function completeNightSegment(sessionValue, nowValue = new Date()) {
  const session = updateNightSession(sessionValue, nowValue);
  if (!currentNightSegment(session)) return session;
  const segment = currentNightSegment(session);
  const at = new Date(nowValue);
  const segments = session.segments.map((item, index) => {
    if (index !== session.currentIndex) return item;
    const runningSeconds = item.timerStartedAt ? Math.max(0, Math.floor((at.getTime() - new Date(item.timerStartedAt).getTime()) / 1000)) : 0;
    const elapsedSeconds = (Number(item.elapsedSeconds) || 0) + runningSeconds;
    const durationLimit = Number(item.durationMinutes) > 0 ? Number(item.durationMinutes) * 60 : Infinity;
    return { ...item, elapsedSeconds: Math.min(elapsedSeconds, durationLimit), timerStartedAt: "" };
  });
  const stopped = { ...session, segments };
  return advance(stopped, at, "manual");
}

export function finishNightSession(sessionValue, nowValue = new Date(), reason = "manual-fajr") {
  const session = updateNightSession(sessionValue, nowValue);
  if (!session || session.status !== "active") return session;
  const at = new Date(nowValue);
  const segments = session.segments.map(segment => {
    if (!segment.timerStartedAt) return segment;
    return { ...segment, elapsedSeconds: (Number(segment.elapsedSeconds) || 0) + Math.max(0, Math.floor((at.getTime() - new Date(segment.timerStartedAt).getTime()) / 1000)), timerStartedAt: "" };
  });
  return { ...session, segments, status: "ended", endedAt: at.toISOString(), endReason: reason };
}

export function nightSegmentElapsed(segment, now = new Date()) {
  const runningSeconds = segment?.timerStartedAt ? Math.max(0, Math.floor((new Date(now).getTime() - new Date(segment.timerStartedAt).getTime()) / 1000)) : 0;
  return Math.min(Math.floor(Number(segment?.durationMinutes || 0) * 60), (Number(segment?.elapsedSeconds) || 0) + runningSeconds);
}
