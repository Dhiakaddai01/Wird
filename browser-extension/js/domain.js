// Exact port of DhikrStats.kt, ChallengeLogic.kt, DuaTrackingLogic.kt, and ThematicVerses.kt

import { todayKey, parseDateKey, addDays, isoDayOfWeek } from "./formatting.js";

// ---- DhikrStats ----
export function dhikrTotalSaved(app) {
  const countersSum = (app.dhikrCounters || []).reduce((s, c) => s + Math.max(0, Number(c.total) || 0), 0);
  const dailySum = Object.values(app.dhikrDailyTotals || {}).reduce((s, v) => s + Math.max(0, Number(v) || 0), 0);
  return Math.max(Math.max(0, Number(app.dhikrArchivedTotal) || 0), countersSum, dailySum);
}

export function dhikrTodaySaved(app, key = todayKey()) {
  return Math.max(0, Number((app.dhikrDailyTotals || {})[key]) || 0);
}

// ---- ChallengeLogic ----
export const CHALLENGE_CATEGORIES = {
  quran: { ar: "قرآن", en: "Quran" },
  dhikr: { ar: "ذكر", en: "Dhikr" },
  dua: { ar: "دعاء", en: "Dua" },
  prayer: { ar: "صلاة", en: "Prayer" },
  charity: { ar: "صدقة", en: "Charity" },
  fasting: { ar: "صيام", en: "Fasting" },
  character: { ar: "أخلاق", en: "Character" }
};

export const CHALLENGE_FREQUENCIES = {
  daily: { ar: "يومي / مجدول", en: "Daily / Scheduled" },
  weekly: { ar: "أسبوعي", en: "Weekly" },
  count: { ar: "هدف بالعدد", en: "Count Goal" }
};

export const WEEKDAY_OPTIONS = [
  { iso: 6, ar: "السبت", en: "Sat", shortAr: "س", shortEn: "Sa" },
  { iso: 7, ar: "الأحد", en: "Sun", shortAr: "ح", shortEn: "Su" },
  { iso: 1, ar: "الاثنين", en: "Mon", shortAr: "ن", shortEn: "Mo" },
  { iso: 2, ar: "الثلاثاء", en: "Tue", shortAr: "ث", shortEn: "Tu" },
  { iso: 3, ar: "الأربعاء", en: "Wed", shortAr: "ر", shortEn: "We" },
  { iso: 4, ar: "الخميس", en: "Thu", shortAr: "خ", shortEn: "Th" },
  { iso: 5, ar: "الجمعة", en: "Fri", shortAr: "ج", shortEn: "Fr" }
];

export const CHALLENGE_TEMPLATES = [
  {
    id: "tpl-quran-two-pages",
    title: "قراءة صفحتين من القرآن يومياً",
    category: "quran",
    frequency: "daily",
    duration: 30,
    targetPerPeriod: 1,
    subtitle: "ورد قرآني يسير وثابت يجدد القلب كل يوم",
    scheduledDays: [1, 2, 3, 4, 5, 6, 7],
    note: "بعد صلاة الفجر أو قبل النوم مباشرة",
    titleEn: "Read 2 Quran pages daily",
    subtitleEn: "A gentle, steady daily portion that renews the heart",
    noteEn: "After Fajr prayer or right before sleep"
  },
  {
    id: "tpl-adhkar-morning-evening",
    title: "أذكار الصباح والمساء",
    category: "dhikr",
    frequency: "daily",
    duration: 30,
    targetPerPeriod: 2,
    subtitle: "حفظ للقلب والروح مرتين في اليوم",
    scheduledDays: [1, 2, 3, 4, 5, 6, 7],
    note: "مرة بعد الفجر ومرة بعد العصر",
    titleEn: "Morning & evening adhkar",
    subtitleEn: "Protection and peace for the heart twice a day",
    noteEn: "Once after Fajr and once after Asr"
  },
  {
    id: "tpl-fasting-mon-thu",
    title: "صيام الاثنين والخميس",
    category: "fasting",
    frequency: "daily",
    duration: 16,
    targetPerPeriod: 1,
    subtitle: "سنة نبوية مجدولة ليومي الاثنين والخميس فقط",
    scheduledDays: [1, 4],
    note: "أيام تُعرض فيها الأعمال على الله",
    titleEn: "Fast Mondays & Thursdays",
    subtitleEn: "Prophetic Sunnah scheduled for Mon & Thu only",
    noteEn: "Days on which deeds are presented to Allah"
  },
  {
    id: "tpl-istighfar-100",
    title: "الاستغفار ١٠٠ مرة يومياً",
    category: "dhikr",
    frequency: "daily",
    duration: 21,
    targetPerPeriod: 1,
    subtitle: "مفتاح الطمأنينة والفرج والبركة",
    scheduledDays: [1, 2, 3, 4, 5, 6, 7],
    note: "أثناء المشي أو الانتظار",
    titleEn: "Seek forgiveness (Istighfar) 100 times",
    subtitleEn: "A key to serenity, relief, and blessing",
    noteEn: "While walking or waiting"
  },
  {
    id: "tpl-duha-prayer",
    title: "صلاة الضحى ركعتين",
    category: "prayer",
    frequency: "daily",
    duration: 30,
    targetPerPeriod: 1,
    subtitle: "صدقة عن كل مفصل في بداية اليوم",
    scheduledDays: [1, 2, 3, 4, 5, 6, 7],
    note: "من بعد الشروق بربع ساعة حتى قبل الظهر",
    titleEn: "Pray 2 rak'ahs of Duha",
    subtitleEn: "Charity for every joint at the start of your day",
    noteEn: "15 min after sunrise until before Dhuhr"
  },
  {
    id: "tpl-surah-kahf",
    title: "قراءة سورة الكهف يوم الجمعة",
    category: "quran",
    frequency: "daily",
    duration: 12,
    targetPerPeriod: 1,
    subtitle: "مجدول تلقائياً ليوم الجمعة فقط",
    scheduledDays: [5],
    note: "نور بين الجمعتين",
    titleEn: "Read Surah Al-Kahf on Friday",
    subtitleEn: "Automatically scheduled for Fridays only",
    noteEn: "A light between the two Fridays"
  },
  {
    id: "tpl-qiyam-2",
    title: "قيام الليل بركعتين خفيفتين",
    category: "prayer",
    frequency: "daily",
    duration: 21,
    targetPerPeriod: 1,
    subtitle: "بداية واقعية للثبات على قيام الليل قبل الوتر",
    scheduledDays: [1, 2, 3, 4, 5, 6, 7],
    note: "لو قبل الفجر بعشر دقائق",
    titleEn: "2 light rak'ahs of night prayer",
    subtitleEn: "A realistic way to build consistency before Witr",
    noteEn: "Even 10 minutes before Fajr"
  },
  {
    id: "tpl-weekly-charity",
    title: "صدقة أو معروف أسبوعي",
    category: "charity",
    frequency: "weekly",
    duration: 8,
    targetPerPeriod: 1,
    subtitle: "عطية خفية أو كلمة طيبة أو تفريج كربة كل أسبوع",
    scheduledDays: [1, 2, 3, 4, 5, 6, 7],
    note: "المداومة أهم من الكثرة",
    titleEn: "Weekly charity or act of kindness",
    subtitleEn: "A hidden gift, kind word, or easing someone's burden",
    noteEn: "Consistency matters more than size"
  },
  {
    id: "tpl-dua-parents",
    title: "دعاء للوالدين والأهل",
    category: "dua",
    frequency: "daily",
    duration: 30,
    targetPerPeriod: 1,
    subtitle: "برٌّ مستمر وأثر لا ينقطع",
    scheduledDays: [1, 2, 3, 4, 5, 6, 7],
    note: "في السجود أو بعد الصلاة",
    titleEn: "Make dua for parents & family",
    subtitleEn: "Ongoing kindness and lasting reward",
    noteEn: "In sujud or right after prayer"
  },
  {
    id: "tpl-calm-speech",
    title: "حفظ اللسان وتجنب الغيبة",
    category: "character",
    frequency: "daily",
    duration: 14,
    targetPerPeriod: 1,
    subtitle: "تزكية للنفس وعافية في العلاقات",
    scheduledDays: [1, 2, 3, 4, 5, 6, 7],
    note: "الكلمة الطيبة صدقة",
    titleEn: "Guard the tongue & avoid backbiting",
    subtitleEn: "Self-purification and healthier relationships",
    noteEn: "A good word is charity"
  },
  {
    id: "tpl-charity-count",
    title: "إنجاز ١٠ صدقات أو أعمال خير",
    category: "charity",
    frequency: "count",
    duration: 10,
    targetPerPeriod: 1,
    subtitle: "هدف بالعدد مفتوح المدة حسب استطاعتك",
    scheduledDays: [1, 2, 3, 4, 5, 6, 7],
    note: "سجّل كل عمل خير فور إتمامه",
    titleEn: "Complete 10 acts of charity or good",
    subtitleEn: "Open-ended count goal at your own pace",
    noteEn: "Log each good deed as you finish it"
  }
];

export function challengeCategoryLabel(key, lang = "ar") {
  const entry = CHALLENGE_CATEGORIES[key];
  return entry ? (lang === "en" ? entry.en : entry.ar) : key;
}

export function challengeFrequencyLabel(key, lang = "ar") {
  const entry = CHALLENGE_FREQUENCIES[key];
  return entry ? (lang === "en" ? entry.en : entry.ar) : key;
}

export function formatScheduledDaysLabel(days, lang = "ar") {
  const clean = [...new Set((days || []).filter((d) => d >= 1 && d <= 7))];
  if (clean.length === 0 || clean.length === 7) return lang === "en" ? "Every day" : "كل يوم";
  const sep = lang === "en" ? ", " : "، ";
  return WEEKDAY_OPTIONS.filter((w) => clean.includes(w.iso)).map((w) => (lang === "en" ? w.en : w.ar)).join(sep);
}

function weekStartSaturday(date) {
  const d = new Date(date.getFullYear(), date.getMonth(), date.getDate());
  // Sat=6 -> diff=0; Sun=0 -> diff=1; Mon=1 -> diff=2 ... Fri=5 -> diff=6
  const diff = (d.getDay() + 1) % 7;
  d.setDate(d.getDate() - diff);
  return d;
}

function isScheduledOn(item, date) {
  if (item.frequency !== "daily") return true;
  const sched = new Set((item.scheduledDays || []).filter((d) => d >= 1 && d <= 7));
  if (sched.size === 0 || sched.size === 7) return true;
  return sched.has(isoDayOfWeek(date));
}

function currentStreak(doneSet, graceSet, schedSet, today) {
  if (doneSet.size === 0) return 0;
  const useAllDays = schedSet.size === 0 || schedSet.size === 7;
  let cursor = new Date(today.getFullYear(), today.getMonth(), today.getDate());
  const tk = todayKey(today);
  if (!doneSet.has(tk) && !graceSet.has(tk)) {
    cursor = addDays(cursor, -1);
  }
  let streak = 0;
  for (let i = 0; i < 3650; i++) {
    const key = todayKey(cursor);
    const scheduled = useAllDays || schedSet.has(isoDayOfWeek(cursor));
    if (doneSet.has(key)) {
      streak++;
      cursor = addDays(cursor, -1);
    } else if (graceSet.has(key) || !scheduled) {
      cursor = addDays(cursor, -1);
    } else {
      break;
    }
  }
  return streak;
}

function bestStreak(doneSet, graceSet, schedSet) {
  if (doneSet.size === 0) return 0;
  const keys = [...doneSet].sort();
  const first = parseDateKey(keys[0]);
  const last = parseDateKey(keys[keys.length - 1]);
  const useAllDays = schedSet.size === 0 || schedSet.size === 7;
  let cursor = first;
  let run = 0;
  let best = 0;
  let guard = 0;
  while (cursor <= last && guard < 4000) {
    const key = todayKey(cursor);
    const scheduled = useAllDays || schedSet.has(isoDayOfWeek(cursor));
    if (doneSet.has(key)) {
      run++;
      if (run > best) best = run;
    } else if (graceSet.has(key) || !scheduled) {
      // keep run
    } else {
      run = 0;
    }
    cursor = addDays(cursor, 1);
    guard++;
  }
  return best;
}

export function computeChallengeProgress(item, tKey = todayKey(), lang = "ar") {
  const today = parseDateKey(tKey);
  const dates = Array.isArray(item.dates) ? item.dates : [];
  const graceDates = Array.isArray(item.graceDates) ? item.graceDates : [];
  const graceSet = new Set(graceDates);
  const schedList = (item.scheduledDays || []).filter((d) => d >= 1 && d <= 7);
  const schedSet = new Set(schedList.length ? schedList : [1, 2, 3, 4, 5, 6, 7]);
  const goal = Math.max(1, Number(item.duration) || 1);
  const perPeriod = Math.max(1, Number(item.targetPerPeriod) || 1);
  const isDueToday = !item.paused && isScheduledOn(item, today);
  const graceToday = graceSet.has(tKey);
  const todayCount = dates.filter((d) => d === tKey).length;

  const wStart = weekStartSaturday(today);
  const weekDone = dates.filter((d) => {
    const ld = parseDateKey(d);
    return ld >= wStart && ld <= today;
  }).length;

  let doneToday = false;
  if (item.frequency === "weekly") {
    doneToday = weekDone >= perPeriod;
  } else if (item.frequency === "count") {
    doneToday = todayCount > 0;
  } else {
    doneToday = todayCount >= perPeriod;
  }

  const dailyCounts = {};
  for (const d of dates) dailyCounts[d] = (dailyCounts[d] || 0) + 1;
  const completedDailySet = new Set(
    item.frequency === "daily" && perPeriod > 1
      ? Object.keys(dailyCounts).filter((k) => dailyCounts[k] >= perPeriod)
      : dates
  );

  let doneCount = 0;
  const byWeek = {};
  for (const d of dates) {
    const wk = todayKey(weekStartSaturday(parseDateKey(d)));
    byWeek[wk] = (byWeek[wk] || 0) + 1;
  }
  if (item.frequency === "count") {
    doneCount = dates.length;
  } else if (item.frequency === "weekly") {
    doneCount = Object.values(byWeek).filter((c) => c >= perPeriod).length;
  } else {
    doneCount = completedDailySet.size;
  }

  const lastSevenDays = [];
  for (let offset = 6; offset >= 0; offset--) {
    const day = addDays(today, -offset);
    const key = todayKey(day);
    const hits = dailyCounts[key] || 0;
    const isDayDone = item.frequency === "daily" && perPeriod > 1 ? hits >= perPeriod : hits > 0;
    const iso = isoDayOfWeek(day);
    const wOpt = WEEKDAY_OPTIONS.find((w) => w.iso === iso) || WEEKDAY_OPTIONS[0];
    lastSevenDays.push({
      dateKey: key,
      label: lang === "en" ? wOpt.shortEn : wOpt.shortAr,
      done: isDayDone,
      isToday: offset === 0,
      isGrace: graceSet.has(key) && !isDayDone,
      isScheduled: isScheduledOn(item, day)
    });
  }

  let streak = 0;
  let best = 0;
  if (item.frequency === "weekly") {
    const completedWeeks = new Set(Object.keys(byWeek).filter((k) => byWeek[k] >= perPeriod));
    let wCursor = new Date(wStart);
    if (!completedWeeks.has(todayKey(wCursor))) wCursor = addDays(wCursor, -7);
    while (completedWeeks.has(todayKey(wCursor)) && streak < 520) {
      streak++;
      wCursor = addDays(wCursor, -7);
    }
    const sortedWeeks = [...completedWeeks].sort();
    let run = 0;
    for (let i = 0; i < sortedWeeks.length; i++) {
      if (i === 0) run = 1;
      else {
        const prev = addDays(parseDateKey(sortedWeeks[i - 1]), 7);
        run = todayKey(prev) === sortedWeeks[i] ? run + 1 : 1;
      }
      if (run > best) best = run;
    }
  } else {
    streak = currentStreak(completedDailySet, graceSet, schedSet, today);
    best = bestStreak(completedDailySet, graceSet, schedSet);
  }

  const allCandidates = [];
  if (item.startDate) allCandidates.push(item.startDate);
  if (dates.length > 0) allCandidates.push([...dates].sort()[0]);
  const effectiveStart = allCandidates.length ? parseDateKey(allCandidates.sort()[0]) : today;

  let consistencyPercent = 0;
  if (item.frequency === "count") {
    consistencyPercent = Math.min(100, Math.max(0, Math.floor((doneCount / goal) * 100)));
  } else if (item.frequency === "weekly") {
    const sWeek = weekStartSaturday(effectiveStart);
    const elapsedWeeks = Math.max(1, Math.floor((wStart - sWeek) / (7 * 86400000)) + 1);
    consistencyPercent = Math.min(100, Math.max(0, Math.floor((doneCount / elapsedWeeks) * 100)));
  } else {
    let scheduledElapsed = 0;
    let d = new Date(effectiveStart);
    let guard = 0;
    while (d <= today && guard < 1000) {
      if (isScheduledOn(item, d) && !graceSet.has(todayKey(d))) scheduledElapsed++;
      d = addDays(d, 1);
      guard++;
    }
    consistencyPercent = scheduledElapsed <= 0
      ? (doneToday ? 100 : 0)
      : Math.min(100, Math.max(0, Math.floor((doneCount / scheduledElapsed) * 100)));
  }

  return {
    doneCount,
    goalCount: goal,
    fraction: Math.min(1, Math.max(0, doneCount / goal)),
    doneToday,
    graceToday,
    isDueToday,
    todayCount,
    targetPerPeriod: perPeriod,
    currentStreak: streak,
    bestStreak: best,
    consistencyPercent,
    graceCount: graceSet.size,
    remainingDays: item.frequency === "count" ? null : Math.max(0, goal - doneCount),
    weekDone,
    lastSevenDays,
    isCompleted: doneCount >= goal
  };
}

// ---- DuaTrackingLogic ----
export function summarizeDuaReadings(duas, readings, tKey = todayKey()) {
  const important = (duas || []).filter((d) => d.important);
  const tracked = important.map((dua) => {
    const since = dua.importantSince || tKey;
    const readDays = new Set();
    let lastReadAt = "";
    for (const r of readings || []) {
      if (r.duaId !== dua.id) continue;
      if (!lastReadAt && r.readAt) lastReadAt = r.readAt;
      const day = r.day || (r.readAt ? todayKey(new Date(r.readAt)) : "");
      if (day && day >= since && day <= tKey) readDays.add(day);
    }
    let presentDays = 0;
    readDays.forEach((d) => { if (d < tKey) presentDays++; });
    const elapsedDays = Math.max(0, Math.floor((parseDateKey(tKey) - parseDateKey(since)) / 86400000));
    return {
      id: dua.id,
      title: dua.title || "دعاء",
      since,
      readToday: readDays.has(tKey),
      presentDays,
      missedDays: Math.max(0, elapsedDays - presentDays),
      lastReadAt
    };
  });
  const readsToday = (readings || []).filter((r) => {
    const day = r.day || (r.readAt ? todayKey(new Date(r.readAt)) : "");
    return day === tKey;
  }).length;
  return {
    importantCount: important.length,
    totalReads: (readings || []).length,
    readsToday,
    presentDays: tracked.reduce((s, t) => s + t.presentDays, 0),
    missedDays: tracked.reduce((s, t) => s + t.missedDays, 0),
    tracked
  };
}

// ---- ThematicVerses ----
export function pickVerse(groups, excludeRef = null) {
  const nonEmpty = (groups || []).filter((g) => Array.isArray(g.verses) && g.verses.length > 0);
  if (nonEmpty.length === 0) {
    return {
      text: "ٱلَّذِينَ ءَامَنُوا۟ وَتَطْمَئِنُّ قُلُوبُهُم بِذِكْرِ ٱللَّهِ ۗ أَلَا بِذِكْرِ ٱللَّهِ تَطْمَئِنُّ ٱلْقُلُوبُ",
      surah: "الرعد",
      surahEn: "Ar-Ra'd",
      surahNumber: 13,
      ayah: 28,
      category: "الرحمة والطمأنينة",
      categoryEn: "Mercy & Tranquility",
      textEn: "Those who have believed and whose hearts are assured by the remembrance of Allah. Unquestionably, by the remembrance of Allah hearts are assured."
    };
  }
  const totalWeight = nonEmpty.reduce((s, g) => s + Math.max(1, Number(g.weight) || 1), 0);
  let draw = Math.floor(Math.random() * totalWeight);
  let pickedGroup = nonEmpty[0];
  for (const g of nonEmpty) {
    draw -= Math.max(1, Number(g.weight) || 1);
    if (draw < 0) { pickedGroup = g; break; }
  }
  const filtered = pickedGroup.verses.filter((v) => `${v.surah}:${v.ayah}` !== excludeRef);
  const candidates = filtered.length > 0 ? filtered : pickedGroup.verses;
  const chosen = candidates[Math.floor(Math.random() * candidates.length)];
  return {
    ...chosen,
    category: chosen.category || pickedGroup.category || "",
    categoryEn: chosen.categoryEn || pickedGroup.categoryEn || ""
  };
}

export function findVerseByRef(groups, ref) {
  for (const g of groups || []) {
    const match = (g.verses || []).find((v) => `${v.surah}:${v.ayah}` === ref);
    if (match) {
      return {
        ...match,
        category: match.category || g.category || "",
        categoryEn: match.categoryEn || g.categoryEn || ""
      };
    }
  }
  return null;
}

export function toggleFavoriteVerse(favorites, verse) {
  const id = `${verse.surah}:${verse.ayah}`;
  const exists = favorites.some((f) => f.id === id);
  if (exists) return favorites.filter((f) => f.id !== id);
  return [
    {
      id,
      surah: verse.surah,
      surahNumber: verse.surahNumber || 0,
      ayah: verse.ayah,
      text: verse.text,
      category: verse.category || "",
      addedAt: new Date().toISOString(),
      textEn: verse.textEn || "",
      surahEn: verse.surahEn || "",
      categoryEn: verse.categoryEn || ""
    },
    ...favorites
  ];
}
