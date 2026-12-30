export const reminderKinds = {
  dhikr: 'تذكير التسبيح',
  dua: 'تذكير الدعاء',
  calendar: 'تذكير التقويم',
  general: 'تذكير عام',
};

export function normalizeReminder(item = {}) {
  const triggerAt = item.triggerAt || new Date(Date.now() + 60000).toISOString();
  return {
    id: item.id || `reminder-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
    kind: item.kind || 'general',
    title: item.title || 'تذكير',
    body: item.body || 'موعد مذكّر',
    section: item.section || item.kind || 'general',
    itemId: item.itemId || '',
    enabled: item.enabled !== false,
    triggerAt,
    createdAt: item.createdAt || new Date().toISOString(),
    repeatMinutes: Number(item.repeatMinutes || 0) || 0,
    lastFiredAt: item.lastFiredAt || '',
  };
}

export function createReminder({ kind = 'general', title = '', body = '', section = kind, itemId = '', triggerAt = new Date().toISOString(), repeatMinutes = 0, enabled = true }) {
  return normalizeReminder({
    id: `reminder-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`,
    kind,
    title: title || reminderKinds[kind] || 'تذكير',
    body,
    section,
    itemId,
    triggerAt,
    repeatMinutes,
    enabled,
    createdAt: new Date().toISOString(),
  });
}

export async function requestBrowserPermission() {
  if (!('Notification' in window)) return false;
  if (Notification.permission === 'granted') return true;
  if (Notification.permission === 'default') {
    try { return await Notification.requestPermission() === 'granted'; }
    catch { return false; }
  }
  return false;
}

export async function showBrowserNotification(payload = {}) {
  if (!('Notification' in window) || Notification.permission !== 'granted') return { ok: false, mode: 'none' };
  const title = String(payload.title || 'تذكير').trim();
  const body = String(payload.body || 'لديك تذكير جديد.').trim();
  const options = {
    body,
    icon: '/static/app-icons/icon-192.png',
    badge: '/static/app-icons/icon-192.png',
    tag: payload.id || `${payload.kind || 'general'}-${Date.now()}`,
    renotify: true,
    data: { route: payload.section || payload.kind || 'home' },
  };
  try {
    if ('serviceWorker' in navigator) {
      const registration = await navigator.serviceWorker.ready;
      await registration.showNotification(title, options);
      return { ok: true, mode: 'service-worker' };
    }
  } catch {}
  try {
    new Notification(title, options);
    return { ok: true, mode: 'browser' };
  } catch {
    return { ok: false, mode: 'none' };
  }
}

export function evaluateReminders(reminders = [], now = new Date()) {
  const nowTime = new Date(now).getTime();
  if (!Number.isFinite(nowTime)) return [];
  return (Array.isArray(reminders) ? reminders : []).filter(reminder => {
    if (!reminder || reminder.enabled === false) return false;
    const triggerTime = new Date(reminder.triggerAt).getTime();
    return Number.isFinite(triggerTime) && triggerTime <= nowTime;
  });
}

export function scheduleNextReminder(reminder = {}, now = new Date()) {
  const normalized = normalizeReminder(reminder);
  const nowTime = new Date(now).getTime();
  const repeatMinutes = Math.max(0, Number(normalized.repeatMinutes) || 0);
  if (!normalized.enabled || !repeatMinutes || !Number.isFinite(nowTime)) {
    return { ...normalized, enabled: false };
  }
  return {
    ...normalized,
    triggerAt: new Date(nowTime + repeatMinutes * 60000).toISOString(),
    lastFiredAt: new Date(nowTime).toISOString(),
  };
}

export async function sendDeviceNotification(payload = {}) {
  return showBrowserNotification(payload);
}

export async function fireNotification(payload = {}, onFailure = () => {}) {
  const result = await sendDeviceNotification(payload);
  if (!result?.ok) onFailure("تعذر عرض الإشعار على هذا الجهاز.");
  return result;
}

export async function fetchPendingBrowserNotifications() {
  try {
    const response = await fetch('/api/notifications/pending', { cache: 'no-store' });
    if (!response.ok) return [];
    const items = await response.json();
    return Array.isArray(items) ? items : [];
  } catch {
    return [];
  }
}

export function reconcileRoutineReminders(settings = {}, reminders = [], now = new Date()) {
  const routinePrefix = 'notification-routine-';
  const ordinary = reminders.filter(item => !String(item?.id || '').startsWith(routinePrefix));
  const routines = Object.entries(settings.categories || {}).flatMap(([kind, category]) => {
    const intervalMinutes = Math.max(0, Number(category?.intervalMinutes) || 0);
    if (!category?.enabled || !category?.repeatEnabled || intervalMinutes < 15) return [];
    const id = `${routinePrefix}${kind}`;
    const existing = reminders.find(item => item.id === id);
    if (existing && existing.repeatMinutes === intervalMinutes && existing.title === category.title && existing.body === category.body) return [existing];
    return [{
      ...createReminder({
        kind,
        title: category.title,
        body: category.body,
        section: kind,
        itemId: id,
        triggerAt: new Date(now.getTime() + intervalMinutes * 60000).toISOString(),
        repeatMinutes: intervalMinutes,
      }),
      id,
    }];
  });
  return [...routines, ...ordinary];
}

