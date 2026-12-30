import assert from "node:assert/strict";
import test from "node:test";
import { generateAchievements } from "../static/js/achievement-ai.js";
import { render as renderAchievements } from "../static/js/sections/achievements.js";
import { render as renderDailyPlan } from "../static/js/sections/daily-plan.js";
import { render as renderDuas } from "../static/js/sections/dua.js";
import { mergeImportedHadiths } from "../static/js/sections/hadiths.js";
import { buildThematicVerseGroups, expectedThematicVerseCount, homeShortcuts, nextHomeVerse } from "../static/js/sections/home.js";
import { render as renderProfile } from "../static/js/sections/profile.js";
import { render as renderPrivateWorship } from "../static/js/sections/private-worship.js";
import { render as renderHome } from "../static/js/sections/home.js";
import { render as renderQuranFavorites, toggleFavorite } from "../static/js/sections/quran-favorites.js";
import { render as renderUsage } from "../static/js/sections/usage.js";
import { render as renderSettings } from "../static/js/sections/settings.js";
import { render as renderAiChat, renderChatModelControl } from "../static/js/sections/ai-chat.js";
import { renderNightSession } from "../static/js/sections/night-session.js";
import { dailyPlanAchievementMetrics, emptyDailyPlan, setTaskStatus, summarizeDailyPlan, tasksForDate, taskStatusForDate } from "../static/js/sections/daily-plan-state.js";
import { recordDuaRead, setDuaImportance, summarizeDuaReadings } from "../static/js/sections/dua-tracking.js";
import { createNightSession, currentNightSegment, defaultNightSegments, incrementNightSegment, startNightSegment, updateNightSession } from "../static/js/sections/night-session-state.js";
import { evaluateReminders, scheduleNextReminder } from "../static/js/notifications.js";

test("reminders filter due items and schedule repeat intervals from now", () => {
  const now = new Date("2026-11-18T12:00:00Z");
  const reminders = [
    { id: "due", triggerAt: "2026-11-18T11:00:00Z" },
    { id: "future", triggerAt: "2026-11-18T13:00:00Z" },
    { id: "disabled", triggerAt: "2026-11-18T11:00:00Z", enabled: false },
  ];
  assert.deepEqual(evaluateReminders(reminders, now).map(item => item.id), ["due"]);
  assert.equal(scheduleNextReminder({ ...reminders[0], repeatMinutes: 30 }, now).triggerAt, "2026-11-18T12:30:00.000Z");
  assert.equal(scheduleNextReminder(reminders[0], now).enabled, false);
});

test("dua readings keep timestamps and count completed missed days", () => {
  const marked = setDuaImportance({ id: "dua-a", title: "دعاء" }, true, new Date(2026, 9, 25, 8));
  const readings = recordDuaRead([], "dua-a", new Date(2026, 9, 25, 9, 15));
  const summary = summarizeDuaReadings([marked], readings, "2026-10-27");
  assert.equal(readings[0].readAt, new Date(2026, 9, 25, 9, 15).toISOString());
  assert.equal(summary.tracked[0].presentDays, 1);
  assert.equal(summary.tracked[0].missedDays, 1);
  assert.equal(summary.tracked[0].readToday, false);
});

test("daily task status resets by date except permanent completion", () => {
  let plan = emptyDailyPlan();
  plan.tasks = [{ id: "health", category: "health" }, { id: "worship", category: "worship" }];
  plan = setTaskStatus(plan, "health", "partial", "2026-10-27");
  plan = setTaskStatus(plan, "worship", "always", "2026-10-27");
  assert.equal(taskStatusForDate(plan.tasks[1], plan, "2026-10-26"), "pending");
  assert.equal(taskStatusForDate(plan.tasks[0], plan, "2026-10-28"), "pending");
  assert.equal(taskStatusForDate(plan.tasks[1], plan, "2026-10-28"), "always");
  assert.deepEqual(summarizeDailyPlan(plan, "2026-10-27"), {
    total: 2, done: 1, partial: 1, missed: 0, pending: 0, categories: { worship: 1 },
  });
  const metrics = dailyPlanAchievementMetrics(plan, "2026-10-29");
  assert.equal(metrics.completedDays.size, 3);
  assert.equal(metrics.completedDays.has("2026-10-26"), false);
});

test("daily routines filter fixed weekdays and keep legacy tasks daily", () => {
  const plan = { tasks: [
    { id: "daily", title: "روتين يومي" },
    { id: "workout", title: "رياضة الثلاثاء", weekdays: [2], period: "after-work", optional: true },
  ], days: {} };
  assert.deepEqual(tasksForDate(plan, "2026-10-27").map(task => task.id), ["daily", "workout"]);
  assert.deepEqual(tasksForDate(plan, "2026-10-28").map(task => task.id), ["daily"]);
  assert.equal(taskStatusForDate(plan.tasks[1], plan, "2026-10-28"), "not-scheduled");
  assert.equal(summarizeDailyPlan(plan, "2026-10-28").total, 1);
});

test("curated Quran references resolve to 389 unique verses", () => {
  const surahs = Array.from({ length: 114 }, (_, index) => ({
    number: index + 1,
    name: `سورة ${index + 1}`,
    ayahs: Array.from({ length: 300 }, (_, verse) => ({ numberInSurah: verse + 1, text: `آية ${index + 1}-${verse + 1}` })),
  }));
  const groups = buildThematicVerseGroups({ data: { surahs } });
  const verses = groups.flatMap(group => group.verses);
  const references = verses.map(verse => `${verse.surah}:${verse.ayah}`);
  assert.equal(expectedThematicVerseCount(), 389);
  assert.equal(verses.length, 389);
  assert.equal(new Set(references).size, verses.length);
});

test("Quran favorites toggle by stable surah and verse reference", () => {
  const verse = { surah: "البقرة", surahNumber: 2, ayah: 255, text: "آية الكرسي", category: "الإيمان" };
  const saved = toggleFavorite([], verse, new Date("2026-11-01T10:00:00Z"));
  assert.equal(saved[0].id, "البقرة:255");
  assert.equal(saved[0].text, verse.text);
  assert.equal(saved[0].addedAt, "2026-11-01T10:00:00.000Z");
  assert.deepEqual(toggleFavorite(saved, verse), []);
});

test("manual hadiths with different lengths share one masonry group", () => {
  const merged = mergeImportedHadiths({ categories: [{ id: "known", title: "معروفة", hadiths: [] }] }, [
    { id: "short", category: "قصير", text: "حديث قصير" },
    { id: "long", category: "طويل", text: "حديث طويل ".repeat(80) },
  ]);
  assert.equal(merged.categories.length, 2);
  assert.equal(merged.categories[1].title, "الأحاديث المضافة");
  assert.deepEqual(merged.categories[1].hadiths.map(item => item.id), ["short", "long"]);
  assert.deepEqual(merged.categories[1].hadiths.map(item => item.category), ["قصير", "طويل"]);
});

test("manual home order and settings controls follow the saved order", () => {
  const state = { "settings/preferences": {
    homeSections: ["dua", "quran-favorites", "daily-plan"],
    homeSort: "manual",
    homeOrder: ["quran-favorites", "daily-plan", "dua"],
  } };
  assert.deepEqual(homeShortcuts(state).slice(0, 3).map(([id]) => id), ["quran-favorites", "daily-plan", "dua"]);
  const settingsHtml = renderSettings({ state });
  assert.match(settingsHtml, /move-home-section/);
  assert.match(settingsHtml, /آيات المفضلة/);
  assert.match(settingsHtml, /favoriteVerseLayout/);
  assert.match(settingsHtml, /data-settings-section="ai"/);
  assert.match(settingsHtml, /data-ai-action="settings-collapse-all"/);

  const providerSettings = renderSettings({
    state,
    aiStatus: {
      providers: { google: { configured: true }, openrouter: { configured: false } },
      modelsByProvider: { google: [{ id: "gemini-3.1-flash-lite", displayName: "Gemini Flash" }] },
    },
  });
  assert.match(providerSettings, /data-ai-test-model/);
  assert.match(providerSettings, /اختبار النموذج المحدد/);
  assert.match(providerSettings, /value="gemini-3\.1-flash-lite" selected/);
});

test("AI chat exposes message navigation, editing, retry, and model status", () => {
  const chatHtml = renderAiChat({
    state: { "ai/chats": [{ id: "chat-a", messages: [
      { id: "message-a", role: "user", text: "افحص المشروع", attachments: [], createdAt: "2026-11-21T12:00:00Z" },
      { id: "message-error", role: "assistant", text: "تعذر الاتصال", isError: true, retryMessageId: "message-a" },
    ] }] },
    aiStatus: { providers: { google: { configured: true } }, modelsByProvider: {} },
  });
  assert.match(chatHtml, /data-ai-action="scroll-top"/);
  assert.match(chatHtml, /data-ai-action="scroll-bottom"/);
  assert.match(chatHtml, /data-ai-action="edit-message"/);
  assert.match(chatHtml, /data-ai-action="retry-message"/);
  assert.match(chatHtml, /class="ai-toolbar"/);
  assert.match(chatHtml, /class="ai-message-meta"/);
  assert.match(chatHtml, /2 رسالة/);
});

test("chat model picker keeps the saved provider model selected", () => {
  const control = renderChatModelControl(
    { provider: "openrouter", model: "aion-labs/aion-2.0" },
    {
      providers: { openrouter: { configured: true } },
      modelsByProvider: { openrouter: [
        { id: "openai/gpt-4o-mini", displayName: "GPT mini" },
        { id: "aion-labs/aion-2.0", displayName: "Aion 2" },
      ] },
    },
  );
  assert.match(control, /data-ai-agent-model/);
  assert.match(control, /value="aion-labs\/aion-2\.0" selected/);
  assert.match(control, /data-ai-action="refresh-agent-models"/);
});

test("life achievements require user-confirmed daily plan items", () => {
  const baseline = generateAchievements({}).catalog;
  assert.equal(baseline.find(item => item.id === "health-step").done, false);
  const plan = emptyDailyPlan();
  plan.tasks = [{ id: "health", category: "health" }];
  const completed = setTaskStatus(plan, "health", "done", "2026-10-27");
  const catalog = generateAchievements({ "daily-plan/plan": completed }).catalog;
  assert.equal(catalog.find(item => item.id === "health-step").done, true);
  assert(catalog.length >= 20);
});

test("night worship crosses midnight, advances segments, and ends at local Fajr", () => {
  const nightStart = new Date(2026, 9, 28, 21, 0);
  let session = createNightSession({
    id: "night-test",
    now: nightStart,
    fajrTime: "05:00",
    segments: defaultNightSegments({ qiyamMinutes: 15, rakaatGoal: 2, duaMinutes: 15, quranMinutes: 15, pagesGoal: 2, dhikrMinutes: 15, dhikrGoal: 1 }),
  });
  assert.equal(new Date(session.fajrAt).getDate(), 29);
  session = startNightSegment(session, nightStart);
  session = updateNightSession(session, new Date(nightStart.getTime() + 15 * 60000));
  assert.equal(currentNightSegment(session).title, "الدعاء");
  session = startNightSegment(session, new Date(nightStart.getTime() + 16 * 60000));
  session = updateNightSession(session, new Date(nightStart.getTime() + 31 * 60000));
  assert.equal(currentNightSegment(session).title, "قراءة القرآن");
  session = startNightSegment(session, new Date(nightStart.getTime() + 31 * 60000));
  session = incrementNightSegment(session, new Date(nightStart.getTime() + 32 * 60000));
  session = incrementNightSegment(session, new Date(nightStart.getTime() + 33 * 60000));
  assert.equal(currentNightSegment(session).title, "أذكار واستغفار");
  assert.equal(session.segments[2].elapsedSeconds, 120);

  let ending = createNightSession({ id: "night-fajr", now: new Date(2026, 9, 29, 4, 45), fajrTime: "05:00" });
  ending = startNightSegment(ending, new Date(2026, 9, 29, 4, 45));
  ending = updateNightSession(ending, new Date(2026, 9, 29, 5, 0));
  assert.equal(ending.status, "ended");
  assert.equal(ending.endReason, "fajr");
  assert.equal(ending.endedAt, ending.fajrAt);
  const nightHtml = renderNightSession([session, ending]);
  assert.match(nightHtml, /الفجر/);
  assert.match(nightHtml, /قراءة القرآن/);
});

test("feature sections expose the new controls and fold long details", () => {
  const state = {
    "dua/items": [{ id: "dua-a", title: "دعاء اليوم", text: "نص", important: true, importantSince: "2026-10-27" }],
    "dua/readings": [],
    "quran/favorites": [{ id: "الفاتحة:6", surah: "الفاتحة", ayah: 6, text: "اهدنا الصراط المستقيم", category: "حق" }],
    "daily-plan/plan": { tasks: [{ id: "task-a", title: "مهمة", category: "health", period: "morning", startTime: "12:00", endTime: "15:00", optional: true, alwaysDone: true }], days: {} },
    "profile/user_stats": { lifeGoal: "هدف أعمل عليه" },
  };
  const duaHtml = renderDuas({ state });
  const planHtml = renderDailyPlan({ state, selectedDate: "2026-10-27" });
  assert.match(duaHtml, /data-action="mark-dua-read"/);
  assert.match(duaHtml, /data-action="toggle-dua-important"/);
  assert.match(duaHtml, /لم يُقرأ اليوم بعد/);
  assert.match(planHtml, /مكتمل دائمًا/);
  assert.match(planHtml, /الصباح/);
  assert.match(planHtml, /اختياري/);
  assert.match(planHtml, /12:00 إلى 15:00/);
  const privateHtml = renderPrivateWorship({
    state: { "private-worship/night-sessions": [{ id: "night-a", status: "active", startedAt: "2026-10-27T21:00:00Z", fajrAt: "2026-10-28T05:00:00Z", currentIndex: 0, segments: [{ id: "night-a-segment-1", title: "قيام الليل", mode: "timer-count", durationMinutes: 15, countUnit: "ركعة", targetCount: 8, count: 0, elapsedSeconds: 0, timerStartedAt: "", completedAt: "" }] }] },
    dayRecord: { date: "2026-10-27", entries: [], session: { endAt: "2026-10-28T00:00:00Z" } },
  });
  assert.match(privateHtml, /جلسة العبادة الليلية/);
  assert.match(privateHtml, /data-night-fajr-countdown/);
  const homeHtml = renderHome({ state });
  assert.match(homeHtml, /class="verse-favorite-button verse-favorite-button--hero/);
  assert.match(homeHtml, /data-action="next-home-verse"/);
  assert.match(homeHtml, /data-action="toggle-verse-favorite"/);
  assert.equal(renderHome({ state }).match(/<h2 class="home-verse">([^<]+)<\/h2>/)[1], homeHtml.match(/<h2 class="home-verse">([^<]+)<\/h2>/)[1]);
  const favoriteHtml = renderQuranFavorites({ state });
  assert.match(favoriteHtml, /الآيات المفضلة/);
  assert.match(favoriteHtml, /href|الفاتحة/);
  assert.match(favoriteHtml, /data-action="favorite-verse-layout"/);
  assert.match(renderProfile({ state }), /تفاصيل بطاقتي/);
  assert.match(renderUsage({ state }), /متابعة الأدعية المهمة/);
  assert.match(renderAchievements({ state }), /الحياة اليومية/);
});

test("home verse rotation returns a different verse without requiring a page render", async () => {
  const { render } = await import("../static/js/sections/home.js");
  const markup = render({ state: {} });
  const current = markup.match(/data-home-verse-reference="([^"]+)"/);
  const next = nextHomeVerse();
  assert.ok(current);
  assert.notEqual(`${next.surah}:${next.ayah}`, current[1]);
  assert.ok(next.text);
});

test("local server saves do not depend on internet connectivity", async () => {
  const originalWindow = globalThis.window;
  const originalStorage = globalThis.localStorage;
  const originalFetch = globalThis.fetch;
  const originalCustomEvent = globalThis.CustomEvent;
  const values = new Map();
  const requests = [];

  globalThis.window = {
    navigator: { onLine: false },
    addEventListener() {},
    dispatchEvent(event) { this.wirdConnectionStatus = event.detail.status; },
  };
  globalThis.localStorage = {
    getItem(key) { return values.get(key) ?? null; },
    setItem(key, value) { values.set(key, String(value)); },
  };
  globalThis.CustomEvent = class {
    constructor(type, options) { this.type = type; this.detail = options.detail; }
  };
  globalThis.fetch = async (url, options) => {
    requests.push({ url, options });
    return { ok: true };
  };

  try {
    const { save } = await import("../static/js/api.js?offline-test");
    await save("dhikr/counters", [{ id: "local", total: 1 }]);
    assert.equal(requests.length, 1);
    assert.equal(requests[0].url, "/api/data/dhikr/counters");
    assert.deepEqual(JSON.parse(values.get("ibadah:pending:v1")), {});
    assert.equal(window.wirdConnectionStatus, "online");
  } finally {
    if (originalWindow === undefined) delete globalThis.window;
    else globalThis.window = originalWindow;
    if (originalStorage === undefined) delete globalThis.localStorage;
    else globalThis.localStorage = originalStorage;
    if (originalFetch === undefined) delete globalThis.fetch;
    else globalThis.fetch = originalFetch;
    if (originalCustomEvent === undefined) delete globalThis.CustomEvent;
    else globalThis.CustomEvent = originalCustomEvent;
  }
});
