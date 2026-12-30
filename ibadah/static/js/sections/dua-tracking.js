export function localDateKey(date = new Date()) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

export function recordDuaRead(readings, duaId, at = new Date()) {
  const entry = { duaId: String(duaId), day: localDateKey(at), readAt: at.toISOString() };
  return [entry, ...(Array.isArray(readings) ? readings : [])].slice(0, 10000);
}

export function setDuaImportance(dua, important, at = new Date()) {
  return {
    ...dua,
    important: Boolean(important),
    importantSince: important ? (dua.important ? dua.importantSince || localDateKey(at) : localDateKey(at)) : "",
  };
}

function dayDistance(startKey, endKey) {
  const [startYear, startMonth, startDay] = startKey.split("-").map(Number);
  const [endYear, endMonth, endDay] = endKey.split("-").map(Number);
  return Math.max(0, Math.round((Date.UTC(endYear, endMonth - 1, endDay) - Date.UTC(startYear, startMonth - 1, startDay)) / 86400000));
}

export function summarizeDuaReadings(duas, readings, todayKey = localDateKey()) {
  const events = Array.isArray(readings) ? readings : [];
  const important = (Array.isArray(duas) ? duas : []).filter(dua => dua.important);
  const tracked = important.map(dua => {
    const since = dua.importantSince || todayKey;
    const readDays = new Set(events.filter(event => event.duaId === dua.id).map(event => event.day || localDateKey(new Date(event.readAt))).filter(day => day >= since && day <= todayKey));
    const presentDays = [...readDays].filter(day => day < todayKey).length;
    const elapsedDays = dayDistance(since, todayKey);
    return {
      id: dua.id,
      title: dua.title || "دعاء",
      since,
      readToday: readDays.has(todayKey),
      presentDays,
      missedDays: Math.max(0, elapsedDays - presentDays),
      lastReadAt: events.find(event => event.duaId === dua.id)?.readAt || "",
    };
  });
  return {
    importantCount: important.length,
    totalReads: events.length,
    readsToday: events.filter(event => (event.day || localDateKey(new Date(event.readAt))) === todayKey).length,
    presentDays: tracked.reduce((sum, item) => sum + item.presentDays, 0),
    missedDays: tracked.reduce((sum, item) => sum + item.missedDays, 0),
    tracked,
  };
}
