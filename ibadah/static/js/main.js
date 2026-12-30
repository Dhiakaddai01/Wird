import { sections, $, $$, esc, icon, number, uid, today } from './common.js';
import { loadState, save, syncPending } from './api.js';
import { createReminder, evaluateReminders, fireNotification, requestBrowserPermission, scheduleNextReminder, sendDeviceNotification } from './notifications.js';
import * as home from './sections/home.js';
import * as quranFavorites from './sections/quran-favorites.js';
import * as dhikr from './sections/dhikr.js';
import * as dua from './sections/dua.js';
import * as challenges from './sections/challenges.js';
import * as reflections from './sections/reflections.js';
import * as achievements from './sections/achievements.js';
import * as calendar from './sections/calendar.js';
import * as ideas from './sections/ideas.js';
import * as shares from './sections/shares.js';
import * as dailyPlan from './sections/daily-plan.js';
import { dailyPeriods, emptyDailyPlan, localDateKey, setTaskStatus, weekdays } from './sections/daily-plan-state.js';
import { recordDuaRead as createDuaRead, setDuaImportance } from './sections/dua-tracking.js';
import * as profile from './sections/profile.js';
import * as hadiths from './sections/hadiths.js';
import * as usage from './sections/usage.js';
import * as settings from './sections/settings.js';
import * as aiChat from './sections/ai-chat.js';
import * as privateWorship from './sections/private-worship.js';
import { completeNightSegment, createNightSession, currentNightSegment, defaultNightSegments, finishNightSession, incrementNightSegment, nightSegmentElapsed, pauseNightSegment, startNightSegment, updateNightSession } from './sections/night-session-state.js';
import { vibrate } from './haptics.js';
import { connectGoogleDrive, createDriveBackup, disconnectGoogleDrive, listDriveBackups, prepareGoogleDrive, restoreDriveBackup } from './google-drive.js';
import { startUsage, recordUsageRoute, recordUsageAction, recordUsageTheme } from './usage.js';
import { generateAchievements } from './achievement-ai.js';
import { patchInnerHtml } from './dom-patch.js';

const privateData = privateWorship;

const renderers = {
  home: home.render,
  'quran-favorites': quranFavorites.render,
  dhikr: dhikr.render,
  dua: dua.render,
  challenges: challenges.render,
  reflections: reflections.render,
  achievements: achievements.render,
  calendar: calendar.render,
  ideas: ideas.render,
  shares: shares.render,
  'daily-plan': dailyPlan.render,
  hadiths: hadiths.render,
  usage: usage.render,
  profile: profile.render,
  settings: settings.render,
  'ai-assistant': aiChat.render,
  'private-worship': privateWorship.render,
};

const app = {
  route: 'home',
  selectedDate: today(),
  visibleMonth: new Date(`${today()}T12:00:00`),
  dailyPlanDate: localDateKey(),
  holdTimer: null,
};

let state = {};
const reminderTimers = new Map();
let knownAchievementIds = null;
let driveBackups = [];
let privateDaySession = {};
let privateDayRecord = null;
let privateArchives = [];
let privateLoading = false;
let privateError = '';
let privateStats = { days: 0, activities: 0, repetitions: 0, elapsedSeconds: 0 };
let lastPrivatePersist = 0;
let privateAddInFlight = false;
const wiredPrivateForms = new WeakSet();

const adders = {
  home: 'add-note',
  dhikr: 'add-counter',
  dua: 'add-dua',
  challenges: 'add-challenge',
  reflections: 'add-reflection',
  achievements: 'add-note',
  calendar: 'add-calendar',
  ideas: 'add-note',
  profile: 'edit-profile',
  'private-worship': 'add-private-entry',
  'daily-plan': 'add-daily-task',
};

function setTheme(themeName = 'system') {
  const normalized = ({ obsidian: 'dark', midnight: 'dark', ivory: 'light' })[themeName] || themeName;
  const theme = normalized === 'light' || (normalized === 'system' && window.matchMedia('(prefers-color-scheme: light)').matches) ? 'light' : 'dark';
  document.documentElement.dataset.theme = theme;
}

function syncTheme() {
  const theme = state['settings/preferences']?.theme || 'system';
  setTheme(theme);
}

function updateNav() {
  $$('.bottom-nav [data-route]').forEach(button => {
    button.classList.toggle('active', button.dataset.route === app.route);
  });
}

function updateHeader() {
  const label = document.getElementById('todayLabel');
  const pageTitle = document.getElementById('pageTitle');
  if (label) label.textContent = new Date().toLocaleDateString('ar', { weekday: 'long', day: 'numeric', month: 'long' });
  const current = sections.find(([id]) => id === app.route) || ['home', 'مساحة هادئة'];
  if (pageTitle) pageTitle.textContent = current[1];
}

function renderView() {
  const view = document.getElementById('view');
  if (!view) return;
  view.classList.toggle('page-view--chat', app.route === 'ai-assistant');
  const renderer = renderers[app.route] || home.render;
  patchInnerHtml(view, renderer({ state, selectedDate: app.route === 'daily-plan' ? app.dailyPlanDate : app.selectedDate, visibleMonth: app.visibleMonth, go: navigate, driveBackups, dayRecord: privateDayRecord, archives: privateArchives, loading: privateLoading, error: privateError, privateStats, aiStatus: aiChat.getStatus(), aiModel: aiChat.getModel() }));
  if (app.route === 'private-worship') {
    const form = view.querySelector('#privateAddForm');
    if (form && !wiredPrivateForms.has(form)) {
      form.addEventListener('submit', addPrivateEntry);
      wiredPrivateForms.add(form);
    }
  }
  syncAchievementUnlocks();
  updateHeader();
  updateNav();
  syncTheme();
  if (window.lucide && typeof window.lucide.createIcons === 'function') {
    window.lucide.createIcons({ attrs: { stroke: 'currentColor', 'stroke-width': 1.8 } });
  }
}

function syncAchievementUnlocks() {
  const completed = generateAchievements(state).catalog.filter(achievement => achievement.done);
  const completedIds = completed.map(achievement => achievement.id);
  const stored = Array.isArray(state['achievements/badges']) ? state['achievements/badges'] : [];
  const storedIds = stored.map(item => typeof item === 'string' ? item : item?.id).filter(Boolean);
  const history = [...new Set([...storedIds, ...completedIds])].sort();
  const previouslySaved = [...new Set(storedIds)].sort();

  if (knownAchievementIds === null) {
    knownAchievementIds = new Set(history);
  } else {
    const newlyEarned = completed.filter(achievement => !knownAchievementIds.has(achievement.id));
    for (const id of completedIds) knownAchievementIds.add(id);
    if (newlyEarned.length === 1) toast(`إنجاز جديد: ${newlyEarned[0].title}`);
    else if (newlyEarned.length > 1) {
      const titles = newlyEarned.slice(0, 2).map(achievement => achievement.title).join("، ");
      const more = newlyEarned.length > 2 ? ` و${newlyEarned.length - 2} أخرى` : "";
      toast(`إنجازات جديدة: ${titles}${more}`);
    }
  }

  if (JSON.stringify(history) !== JSON.stringify(previouslySaved)) {
    state['achievements/badges'] = history;
    save('achievements/badges', history).catch(() => {});
  }
}

function ensureNotificationsState() {
  if (!Array.isArray(state['notifications/reminders'])) state['notifications/reminders'] = [];
  if (typeof state['dhikr/archivedTotal'] !== 'number') state['dhikr/archivedTotal'] = 0;
}

function saveReminderList(list) {
  ensureNotificationsState();
  state['notifications/reminders'] = list;
  save('notifications/reminders', list).catch(() => {});
}

function upsertReminder(reminder) {
  ensureNotificationsState();
  const reminders = [...state['notifications/reminders']];
  const index = reminders.findIndex(item => item.id === reminder.id);
  if (index >= 0) reminders[index] = reminder;
  else reminders.unshift(reminder);
  saveReminderList(reminders);
}

function triggerReminder(reminder) {
  const title = reminder.title || 'تذكير';
  const text = reminder.body || 'لديك تذكير جديد.';
  fireNotification({ ...reminder, title, body: text }, message => toast(message));
  const nextReminder = scheduleNextReminder(reminder);
  if (nextReminder.enabled) upsertReminder(nextReminder);
  else {
    const list = (state['notifications/reminders'] || []).filter(item => item.id !== reminder.id);
    saveReminderList(list);
  }
}

function scanDueReminders() {
  ensureNotificationsState();
  const now = new Date();
  const pending = [...(state['notifications/reminders'] || [])];
  const due = evaluateReminders(pending, now);
  if (!due.length) return;
  const remaining = pending.filter(item => !due.some(d => d.id === item.id));
  for (const reminder of due) {
    triggerReminder(reminder);
  }
  saveReminderList(remaining);
}

function isReminderEnabled(kind, itemId) {
  return (state['notifications/reminders'] || []).some(item => item.kind === kind && String(item.itemId) === String(itemId));
}

function getReminderRecord(kind, itemId) {
  return (state['notifications/reminders'] || []).find(item => item.kind === kind && String(item.itemId) === String(itemId));
}

function setupReminderTimer(reminder) {
  if (!reminder || !reminder.triggerAt) return;
  const existing = reminderTimers.get(reminder.id);
  if (existing) clearTimeout(existing);

  const wait = new Date(reminder.triggerAt).getTime() - Date.now();
  const timeout = setTimeout(() => {
    sendDeviceNotification({
      title: reminder.title || 'تذكير',
      body: reminder.body || 'لديك تذكير جديد.',
      kind: reminder.kind || 'general',
      itemId: reminder.itemId || reminder.id || ''
    }).catch(() => {});
    reminderTimers.delete(reminder.id);
  }, Math.max(1000, wait));
  reminderTimers.set(reminder.id, timeout);
}

function disableReminder(kind, itemId) {
  const reminder = getReminderRecord(kind, itemId);
  if (reminder && reminderTimers.has(reminder.id)) {
    clearTimeout(reminderTimers.get(reminder.id));
    reminderTimers.delete(reminder.id);
  }
  const reminders = (state['notifications/reminders'] || []).filter(item => !(item.kind === kind && String(item.itemId) === String(itemId)));
  state['notifications/reminders'] = reminders;
  save('notifications/reminders', reminders).catch(() => {});
  closeDialog();
  toast('تم إيقاف التذكير');
  renderView();
}

function openReminderDialog(kind, itemId) {
  const enabled = isReminderEnabled(kind, itemId);
  let title = 'تذكير';
  let body = 'لديك تذكير جديد.';

  if (kind === 'dhikr') {
    const item = findItemById(state['dhikr/counters'] || [], itemId) || (state['dhikr/counters'] || [])[0];
    if (item) { title = item.name || 'ذكر محفوظ'; body = `ذكر محفوظ: ${item.name}.`; }
  }
  if (kind === 'dua') {
    const item = findItemById(state['dua/items'] || [], itemId) || (state['dua/items'] || [])[0];
    if (item) { title = item.title || 'دعاء محفوظ'; body = item.text || 'دعاء محفوظ.'; }
  }
  if (kind === 'calendar') {
    const found = findCalendarAppointment(itemId);
    if (found) { title = found.appointment.title || 'موعد في التقويم'; body = found.appointment.reason || found.appointment.category || 'تذكير من التقويم.'; }
  }

  openDialog('إعداد التذكير', `
    <form class="dialog-form" id="notificationForm">
      <label><span>نوع التذكير</span>
        <select name="mode">
          <option value="now">إرسال الآن</option>
          <option value="minutes" selected>بعد دقائق</option>
          <option value="custom">وقت محدد</option>
        </select>
      </label>
      <label><span>عدد الدقائق</span><input type="number" name="minutes" min="1" step="1" value="15"></label>
      <label><span>وقت محدد</span><input type="datetime-local" name="customAt"></label>
      <button class="primary-button" type="submit">${enabled ? 'تحديث التذكير' : 'تفعيل التذكير'}</button>
      ${enabled ? `<button class="danger-button" type="button" data-action="disable-notify" data-kind="${esc(kind)}" data-id="${esc(itemId)}">إيقاف التذكير</button>` : ''}
    </form>
  `);

  const form = document.getElementById('notificationForm');
  form.addEventListener('submit', event => {
    event.preventDefault();
    if (!("Notification" in window)) {
      toast('الإشعارات غير مدعومة في هذا المتصفح.');
      return;
    }
    if (Notification.permission === 'default') {
      Notification.requestPermission().catch(() => {});
    }
    if (Notification.permission !== 'granted') {
      toast('يجب السماح بالإشعارات أولاً.');
      return;
    }

    const data = new FormData(form);
    const mode = String(data.get('mode') || 'minutes');
    const minutes = Number(data.get('minutes') || 15);
    const customAt = String(data.get('customAt') || '');
    let triggerAt = new Date();

    if (mode === 'minutes') triggerAt = new Date(Date.now() + Math.max(1, minutes) * 60000);
    if (mode === 'custom' && customAt) triggerAt = new Date(customAt);
    if (mode === 'now') triggerAt = new Date();

    const reminder = createReminder({
      kind,
      title,
      body,
      section: kind,
      itemId,
      triggerAt: triggerAt.toISOString(),
      repeatMinutes: 0,
      enabled: true,
    });

    const reminders = [...(state['notifications/reminders'] || [])].filter(item => !(item.kind === kind && String(item.itemId) === String(itemId)));
    reminders.unshift(reminder);
    state['notifications/reminders'] = reminders;
    save('notifications/reminders', reminders).catch(() => {});
    setupReminderTimer(reminder);
    closeDialog();
    if ('Notification' in window && Notification.permission === 'granted') {
      try {
        new Notification(reminder.title || 'تذكير', {
          body: reminder.body || 'لديك تذكير جديد.',
          tag: reminder.id,
          renotify: true,
        });
      } catch {}
    }
    renderView();
  });
}

function scheduleSavedReminder(kind, itemId) {
  openReminderDialog(kind, itemId);
}

function navigate(route) {
  if (!renderers[route]) return;
  recordUsageRoute(route);
  app.route = route;
  renderView();
  if (route === 'private-worship') refreshPrivateWorship();
  if (route === 'profile') refreshPrivateStats();
  document.getElementById('view')?.scrollTo(0, 0);
  window.scrollTo(0, 0);
}

function savePreferences(patch) {
  const preferences = { ...(state['settings/preferences'] || {}), ...patch };
  state['settings/preferences'] = preferences;
  save('settings/preferences', preferences).catch(() => toast('حُفظ التغيير محلياً، وتعذرت مزامنته الآن.'));
  return preferences;
}

let privateRefreshInFlight = false;

async function refreshPrivateStats() {
  try {
    const response = await fetch('/api/private-worship/stats', { cache: 'no-store' });
    if (!response.ok) return;
    const nextStats = await response.json();
    if (JSON.stringify(nextStats) === JSON.stringify(privateStats)) return;
    privateStats = nextStats;
    if (app.route === 'profile') renderView();
  } catch {}
}

async function persistPrivateDayRecord() {
  if (!privateDayRecord?.date) return false;
  try {
    await privateData.savePrivateDayRecord(privateDayRecord);
    privateError = '';
    privateArchives = await privateData.loadPrivateArchives();
    return true;
  } catch (error) {
    privateError = error.message || 'تعذر حفظ سجل اليوم على الجهاز.';
    toast(privateError);
    return false;
  }
}

async function refreshPrivateWorship() {
  if (privateRefreshInFlight) return;
  privateRefreshInFlight = true;
  privateLoading = true;
  privateError = '';
  if (app.route === 'private-worship') renderView();
  try {
    const now = new Date();
    const date = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
    const currentSession = privateData.localDaySession(date);
    privateDaySession = { date, ...currentSession };
    privateArchives = await privateData.loadPrivateArchives();
    for (const record of privateArchives) {
      const session = privateData.localDaySession(record.date);
      if (record.session?.dayBased !== true || record.session?.endAt !== session.endAt) {
        record.session = { ...record.session, ...session };
        if (record.date === date) record.archivedAt = null;
        await privateData.savePrivateDayRecord(record);
      }
      const endAt = new Date(session.endAt).getTime();
      if (!record.archivedAt && endAt <= now.getTime()) {
        for (const entry of record.entries || []) {
          if (!entry.startedAt) continue;
          entry.elapsedSeconds = privateData.getElapsedSeconds(entry, endAt, endAt);
          delete entry.startedAt;
        }
        record.archivedAt = session.endAt;
        await privateData.savePrivateDayRecord(record);
      }
    }
    privateDayRecord = await privateData.loadPrivateDayRecord(date);
    if (privateDayRecord.session?.dayBased !== true || privateDayRecord.session?.endAt !== privateDaySession.endAt) {
      privateDayRecord.session = { ...privateDayRecord.session, ...currentSession };
      privateDayRecord.archivedAt = null;
      await privateData.savePrivateDayRecord(privateDayRecord);
    }
    privateArchives = await privateData.loadPrivateArchives();
    lastPrivatePersist = Date.now();
    await refreshPrivateStats();
  } catch (error) {
    privateError = error.message || 'تعذر تحميل سجل العبادة السرية.';
  } finally {
    privateLoading = false;
    privateRefreshInFlight = false;
    if (app.route === 'private-worship') renderView();
  }
}

async function addPrivateEntry(event) {
  event.preventDefault();
  if (privateAddInFlight) return;
  if (!privateDayRecord) {
    toast('جارٍ تحميل سجل اليوم؛ أعد المحاولة بعد لحظة.');
    return;
  }
  privateAddInFlight = true;
  try {
  const form = new FormData(event.currentTarget);
  const name = String(form.get('name') || '').trim();
  const timerMode = form.get('timerMode') === 'down' ? 'down' : 'up';
  const durationMinutes = Number(form.get('durationMinutes')) || 0;
  const repetitions = Number(form.get('repetitions')) || 0;
  if (!name || !Number.isInteger(repetitions) || repetitions < 0 || repetitions > 1000000 || (timerMode === 'down' && (durationMinutes < 1 || durationMinutes > 720))) {
    toast('تحقق من العنوان والعدد والمدة.');
    return;
  }
  privateDayRecord.entries.push({
    id: uid('private'),
    name,
    timerMode,
    targetSeconds: timerMode === 'down' ? Math.round(durationMinutes * 60) : 0,
    elapsedSeconds: 0,
    repetitions,
    startedAt: null,
    createdAt: new Date().toISOString(),
  });
  if (await persistPrivateDayRecord()) {
    recordUsageAction('private-add');
    toast('تمت إضافة العمل وحفظه.');
    renderView();
  }
  } finally {
    privateAddInFlight = false;
  }
}

async function togglePrivateTimer(id) {
  if (!privateDayRecord) return;
  const entry = privateDayRecord.entries.find(item => item.id === id);
  if (!entry) return;
  const now = Date.now();
  const wasRunning = Boolean(entry.startedAt);
  for (const current of privateDayRecord.entries) {
    if (!current.startedAt) continue;
    current.elapsedSeconds = privateData.getElapsedSeconds(current, now, new Date(privateDaySession.endAt).getTime());
    current.startedAt = null;
  }
  if (!wasRunning) {
    if (entry.timerMode !== 'down' || entry.elapsedSeconds < Number(entry.targetSeconds)) entry.startedAt = new Date(now).toISOString();
  }
  if (await persistPrivateDayRecord()) renderView();
}

async function updatePrivateEntryCount(id) {
  if (!privateDayRecord) return;
  const entry = privateDayRecord.entries.find(item => item.id === id);
  if (!entry) return;
  entry.repetitions = (Number(entry.repetitions) || 0) + 1;
  if (await persistPrivateDayRecord()) renderView();
}

async function removePrivateEntry(id) {
  if (!privateDayRecord) return;
  privateDayRecord.entries = privateDayRecord.entries.filter(item => item.id !== id);
  if (await persistPrivateDayRecord()) renderView();
}

function activeNightSession() {
  return (state['private-worship/night-sessions'] || []).find(session => session.status === 'active') || null;
}

function persistNightSessions(sessions, message = '') {
  state['private-worship/night-sessions'] = sessions;
  save('private-worship/night-sessions', sessions).catch(() => toast('تعذر حفظ جلسة الليل؛ ستتم إعادة المحاولة عند عودة الاتصال.'));
  if (app.route === 'private-worship') renderView();
  if (message) toast(message);
}

function replaceNightSession(updated, message = '') {
  const sessions = [...(state['private-worship/night-sessions'] || [])];
  const index = sessions.findIndex(session => session.id === updated.id);
  if (index < 0) return;
  sessions[index] = updated;
  persistNightSessions(sessions, message);
  recordUsageAction('night-session-update');
}

function startNightSessionDialog() {
  if (activeNightSession()) return toast('هناك جلسة ليلية جارية بالفعل.');
  const preferences = state['settings/preferences'] || {};
  openDialog('تهيئة جلسة العبادة الليلية', `<form class="dialog-form" id="nightSessionForm">
    <p class="night-form-intro">اختر وقت الفجر المتوقع، ثم عدّل مدة أو هدف كل فقرة. تُحفظ الجلسة مستقلة عن سجل اليوم وتستمر عبر منتصف الليل.</p>
    <label><span>وقت الفجر المحلي</span><input type="time" name="fajrTime" value="${esc(preferences.nightFajrTime || '05:00')}" required></label>
    <fieldset class="night-form-segments"><legend>فقرات الجلسة</legend>
      <label><span>قيام الليل · الدقائق</span><input type="number" name="qiyamMinutes" min="1" max="240" value="15" required></label>
      <label><span>هدف الركعات</span><input type="number" name="rakaatGoal" min="1" max="100" value="8" required></label>
      <label><span>الدعاء · الدقائق</span><input type="number" name="duaMinutes" min="1" max="240" value="15" required></label>
      <label><span>القرآن · الدقائق</span><input type="number" name="quranMinutes" min="1" max="240" value="15" required></label>
      <label><span>هدف صفحات القرآن</span><input type="number" name="pagesGoal" min="1" max="604" value="5" required></label>
      <label><span>الأذكار · الدقائق</span><input type="number" name="dhikrMinutes" min="1" max="240" value="15" required></label>
      <label><span>هدف الأذكار والاستغفار</span><input type="number" name="dhikrGoal" min="1" max="100000" value="33" required></label>
    </fieldset>
    <button class="primary-button" type="submit">${icon('moon-star', 16)} ابدأ الجلسة</button>
  </form>`);
  const form = document.getElementById('nightSessionForm');
  form.addEventListener('submit', event => {
    event.preventDefault();
    const data = new FormData(form);
    const fajrTime = String(data.get('fajrTime') || '');
    const values = Object.fromEntries(['qiyamMinutes', 'rakaatGoal', 'duaMinutes', 'quranMinutes', 'pagesGoal', 'dhikrMinutes', 'dhikrGoal'].map(key => [key, Number(data.get(key))]));
    if (!fajrTime || Object.values(values).some(value => !Number.isInteger(value) || value < 1)) return toast('أكمل وقت الفجر وأهداف الفقرات بقيم صحيحة.');
    let session;
    try {
      session = createNightSession({ id: uid('night'), now: new Date(), fajrTime, segments: defaultNightSegments(values) });
    } catch (error) {
      return toast(error.message || 'تحقق من وقت الفجر.');
    }
    const sessions = [session, ...(state['private-worship/night-sessions'] || []).filter(item => item.status !== 'active')].slice(0, 365);
    savePreferences({ nightFajrTime: fajrTime });
    closeDialog();
    persistNightSessions(sessions, `بدأت الجلسة؛ وقت الفجر المحدد ${new Date(session.fajrAt).toLocaleTimeString('ar', { hour: 'numeric', minute: '2-digit' })}.`);
  });
}

function updateActiveNightSession(transform, message = '') {
  const session = activeNightSession();
  if (!session) return toast('لا توجد جلسة ليلية جارية.');
  const updated = transform(session, new Date());
  if (updated === session) return;
  const notice = updated.endReason === 'fajr' ? 'انتهت الجلسة عند الفجر المحدد.' : updated.status === 'completed' ? 'أكملت جميع فقرات الجلسة.' : message;
  replaceNightSession(updated, notice);
}

function syncNightSession() {
  const session = activeNightSession();
  if (!session) return;
  const updated = updateNightSession(session, new Date());
  if (updated !== session) {
    const notice = updated.endReason === 'fajr' ? 'انتهت جلسة الليل عند وقت الفجر المحدد.' : updated.status === 'completed' ? 'أكملت جميع فقرات الجلسة.' : 'اكتملت الفقرة وانتقلت إلى التالية.';
    replaceNightSession(updated, notice);
  }
  const current = activeNightSession();
  if (current) {
    const countdown = app.route === 'private-worship' ? document.querySelector(`[data-night-fajr-countdown="${current.id}"]`) : null;
    if (countdown) countdown.textContent = `متبقي للفجر ${privateData.formatDuration(Math.max(0, Math.floor((new Date(current.fajrAt).getTime() - Date.now()) / 1000)))}`;
  }
  const segment = currentNightSegment(current);
  if (!current || !segment || !["timer", "timer-count"].includes(segment.mode)) return;
  const elapsed = nightSegmentElapsed(segment, new Date());
  const remaining = Math.max(0, Math.floor(segment.durationMinutes * 60) - elapsed);
  const display = app.route === 'private-worship' ? document.querySelector(`[data-night-timer="${current.id}"]`) : null;
  if (display) display.textContent = privateData.formatDuration(remaining);
}

function updatePrivateTimers() {
  syncNightSession();
  if (!privateDayRecord) return;
  const now = Date.now();
  const endAt = new Date(privateDaySession.endAt).getTime();
  if (now >= endAt) {
    refreshPrivateWorship();
    return;
  }
  for (const entry of privateDayRecord.entries) {
    const elapsed = privateData.getElapsedSeconds(entry, now, endAt);
    const remaining = entry.timerMode === 'down' ? Math.max(0, Number(entry.targetSeconds || 0) - elapsed) : elapsed;
    const display = app.route === 'private-worship' ? document.querySelector(`[data-private-timer="${entry.id}"]`) : null;
    if (display) display.textContent = privateData.formatDuration(remaining);
    if (entry.startedAt && entry.timerMode === 'down' && remaining === 0) {
      entry.elapsedSeconds = elapsed;
      entry.startedAt = null;
      persistPrivateDayRecord();
      if (app.route === 'private-worship') renderView();
      return;
    }
  }
  if (now - lastPrivatePersist >= 15000 && privateDayRecord.entries.some(entry => entry.startedAt)) {
    for (const entry of privateDayRecord.entries) {
      if (!entry.startedAt) continue;
      entry.elapsedSeconds = privateData.getElapsedSeconds(entry, now, endAt);
      entry.startedAt = new Date(now).toISOString();
    }
    lastPrivatePersist = now;
    persistPrivateDayRecord();
  }
}

function driveError(error) {
  toast(error?.message || 'تعذر إكمال عملية Google Drive.');
}

async function refreshDriveBackups() {
  driveBackups = await listDriveBackups();
  if (app.route === 'settings') renderView();
}

async function handleDriveAction(action, id) {
  try {
    if (action === 'drive-connect') {
      const email = await connectGoogleDrive({ selectAccount: Boolean(state['settings/preferences']?.driveEmail) });
      savePreferences({ driveEmail: email });
      await refreshDriveBackups();
      toast(`تم ربط ${email}`);
      return;
    }
    if (action === 'drive-backup') {
      const email = await connectGoogleDrive();
      if (email !== state['settings/preferences']?.driveEmail) savePreferences({ driveEmail: email });
      await syncPending();
      const pending = JSON.parse(localStorage.getItem('ibadah:pending:v1') || '{}');
      if (Object.keys(pending).length) throw new Error('هناك بيانات لم تتم مزامنتها بعد. تحقق من اتصال الجهاز ثم أعد المحاولة.');
      const currentState = await loadState();
      const result = await createDriveBackup(currentState);
      await refreshDriveBackups();
      toast(`حُفظت النسخة: ${result.name}`);
      return;
    }
    if (action === 'drive-refresh') {
      await refreshDriveBackups();
      toast(driveBackups.length ? `عُثر على ${number(driveBackups.length)} نسخة` : 'لا توجد نسخ محفوظة بعد.');
      return;
    }
    if (action === 'drive-restore') {
      if (!window.confirm('ستُستبدل بيانات هذا الجهاز بمحتوى النسخة المختارة. هل تريد المتابعة؟')) return;
      await restoreDriveBackup(id);
      const response = await fetch('/api/state', { cache: 'no-store' });
      if (!response.ok) throw new Error('تم استيراد النسخة لكن تعذر تحديث بيانات التطبيق.');
      localStorage.setItem('ibadah:cache:v1', JSON.stringify(await response.json()));
      localStorage.removeItem('ibadah:pending:v1');
      toast('تمت الاستعادة. جارٍ تحديث التطبيق.');
      window.setTimeout(() => window.location.reload(), 800);
      return;
    }
    if (action === 'drive-disconnect') {
      disconnectGoogleDrive();
      savePreferences({ driveEmail: '' });
      driveBackups = [];
      renderView();
      toast('تم فصل حساب Google من هذا الجهاز.');
    }
  } catch (error) {
    driveError(error);
  }
}

function toast(message) {
  const toastBox = document.getElementById('toast');
  if (!toastBox) return;
  toastBox.textContent = message;
  toastBox.classList.add('show');
  clearTimeout(toastBox._timer);
  toastBox._timer = setTimeout(() => toastBox.classList.remove('show'), 1800);
}

function updateConnectionLamp(status = 'checking') {
  const lamp = document.getElementById('connectionLamp');
  if (!lamp) return;
  const labels = {
    checking: 'جارٍ التحقق من اتصال الخادم',
    syncing: 'جارٍ حفظ التغييرات على الجهاز والخادم',
    online: 'الخادم متصل، والتغييرات محفوظة',
    offline: 'الخادم غير متصل، التغييرات محفوظة محلياً',
  };
  const label = labels[status] || labels.checking;
  lamp.dataset.status = status;
  lamp.setAttribute('aria-label', label);
  lamp.title = label;
}

function openDialog(title, content) {
  const dialog = document.getElementById('actionDialog');
  const titleBox = document.getElementById('dialogTitle');
  const contentBox = document.getElementById('dialogContent');
  if (!dialog || !titleBox || !contentBox) return;
  titleBox.textContent = title;
  contentBox.innerHTML = content;
  dialog.showModal();
}

function closeDialog() {
  const dialog = document.getElementById('actionDialog');
  if (dialog) dialog.close();
}

function parseSourceLines(value) {
  return String(value || '').split(/\n+/).map(line => line.trim()).filter(Boolean).map(line => {
    const parts = line.split(/\s*[|،]\s*/);
    return { collection: parts[0].trim(), number: (parts[1] || '').trim() };
  }).filter(source => source.collection);
}

function openAddHadithDialog() {
  openDialog('إضافة حديث', `<form class="dialog-form hadith-manual-form" id="manualHadithForm">
    <label><span>التصنيف</span><input name="category" value="مضاف يدوياً" maxlength="80"></label>
    <label><span>متن الحديث</span><textarea name="text" rows="6" required></textarea></label>
    <label><span>الراوي (اختياري)</span><input name="narrator" maxlength="160"></label>
    <label><span>المصادر والأرقام (اختياري، مصدر في كل سطر)</span><textarea name="sources" rows="3" placeholder="صحيح البخاري | 1"></textarea></label>
    <label><span>الدرجة (اختياري)</span><input name="grade" maxlength="80"></label>
    <button class="primary-button" type="submit">حفظ الحديث</button>
  </form>`);
  document.getElementById('manualHadithForm')?.addEventListener('submit', event => {
    event.preventDefault();
    const data = new FormData(event.currentTarget);
    const text = String(data.get('text') || '').trim();
    if (!text) return toast('اكتب متن الحديث أولاً.');

    const normalize = value => String(value || '').normalize('NFKC').replace(/[\u064B-\u065F\u0670\u0640\s\p{P}\p{S}]/gu, '');
    const duplicate = (state['hadiths/custom'] || []).some(item => normalize(item.text) === normalize(text));
    if (duplicate) return toast('هذا المتن محفوظ مسبقاً في أحاديثك المضافة.');

    const hadith = {
      id: uid('hadith'),
      category: String(data.get('category') || '').trim() || 'مضاف يدوياً',
      text,
      narrator: String(data.get('narrator') || '').trim(),
      sources: parseSourceLines(data.get('sources')),
      grade: String(data.get('grade') || '').trim(),
      addedAt: new Date().toISOString(),
    };
    const customHadiths = [...(state['hadiths/custom'] || []), hadith];
    state['hadiths/custom'] = customHadiths;
    save('hadiths/custom', customHadiths)
      .then(() => toast('تم حفظ الحديث على هذا الجهاز.'))
      .catch(() => toast('حُفظ محلياً، وستتم مزامنته مع الخادم عند عودته.'));
    closeDialog();
    renderView();
  });
}

function openSectionsPicker() {
  const html = sections.map(([id, label, iconName]) => `
    <button class="section-picker-item glass-panel" type="button" data-route="${id}" data-action="route-section">
      <span>${icon(iconName, 18)}</span>
      <strong>${esc(label)}</strong>
    </button>
  `).join('');
  openDialog('كل الأقسام', `<div class="section-picker-grid">${html}</div>`);
}

function quickAdd() {
  const action = adders[app.route] || 'add-note';
  if (action === 'add-private-entry') {
    document.querySelector('#privateAddForm [name="name"]')?.focus();
    return;
  }
  if (action === 'add-counter') return addCounterDialog();
  if (action === 'add-challenge') return addChallengeDialog();
  if (action === 'add-dua') return addDuaDialog();
  if (action === 'add-reflection') return addReflectionsDialog();
  if (action === 'add-daily-task') return addDailyTaskDialog();
  if (action === 'add-calendar') return addCalendarDialog();
  if (action === 'edit-profile') return editProfileDialog();
  return addNoteDialog();
}

function buildContextActions(type, itemId) {
  const map = {
    counter: [
      { label: 'تسبيح', action: 'count-item', icon: 'plus' },
      { label: 'تعديل', action: 'edit-counter', icon: 'square-pen' },
      { label: 'إعادة ضبط', action: 'reset-counter', icon: 'rotate-ccw' },
      { label: 'حذف', action: 'delete-counter', icon: 'trash-2', danger: true },
    ],
    challenge: [
      { label: 'إكمال اليوم', action: 'complete-challenge', icon: 'check-circle' },
      { label: 'إيقاف / متابعة', action: 'toggle-pause-challenge', icon: 'pause-circle' },
      { label: 'تحديث', action: 'edit-challenge', icon: 'square-pen' },
      { label: 'حذف', action: 'delete-challenge', icon: 'trash-2', danger: true },
    ],
    note: [
      { label: 'تثبيت', action: 'toggle-pin-note', icon: 'pin' },
      { label: 'نسخ', action: 'copy-note', icon: 'copy' },
      { label: 'حذف', action: 'delete-note', icon: 'trash-2', danger: true },
    ],
    reflection: [
      { label: 'تعديل', action: 'edit-reflection', icon: 'square-pen' },
      { label: 'عرض أولاً', action: 'feature-reflection', icon: 'bookmark' },
      { label: 'حذف', action: 'delete-reflection', icon: 'trash-2', danger: true },
    ],
    dua: [
      { label: 'نسخ', action: 'copy-dua', icon: 'copy' },
      { label: 'مفضلة', action: 'favorite-dua', icon: 'heart' },
      { label: 'تعديل', action: 'edit-dua', icon: 'square-pen' },
      { label: 'حذف', action: 'delete-dua', icon: 'trash-2', danger: true },
    ],
    badge: [
      { label: 'معلومات', action: 'show-badge', icon: 'info' },
    ],
    calendar: [
      { label: 'تشغيل اليوم', action: 'toggle-calendar-day', icon: 'calendar-check' },
      { label: 'ملاحظة', action: 'note-calendar-day', icon: 'notebook-pen' },
      { label: 'حذف', action: 'delete-calendar-day', icon: 'trash-2', danger: true },
    ],
    'calendar-event': [
      { label: 'تعديل الموعد', action: 'edit-calendar-event', icon: 'square-pen' },
      { label: 'حذف الموعد', action: 'delete-calendar-event', icon: 'trash-2', danger: true },
    ],
    profile: [
      { label: 'تعديل البيانات', action: 'edit-profile', icon: 'square-pen' },
    ],
    'daily-plan-task': [
      { label: 'تفاصيل المهمة', action: 'daily-task-info', icon: 'info' },
      { label: 'تعديل المهمة', action: 'edit-daily-task', icon: 'square-pen' },
      { label: 'حذف المهمة', action: 'delete-daily-task', icon: 'trash-2', danger: true },
    ],
  };
  const actions = map[type] || [
    { label: 'تعديل', action: 'edit-item', icon: 'square-pen' },
    { label: 'حذف', action: 'delete-item', icon: 'trash-2', danger: true },
  ];

  return `<div class="context-actions">${actions.map(({ label, action, icon: glyph, danger }) => `<button type="button" class="${danger ? 'danger-button' : 'secondary-button'}" data-context-action="${action}" data-context-type="${type}" data-context-id="${esc(itemId || '')}">${icon(glyph, 18)} ${esc(label)}</button>`).join('')}</div>`;
}

function openContextMenu(type, itemId) {
  openDialog('خيارات العنصر', buildContextActions(type, itemId));
}

function findItemById(list, id) {
  return (list || []).find(item => String(item.id) === String(id));
}

function persist(resource, value) {
  state[resource] = value;
  save(resource, value).catch(() => toast('تعذر الحفظ المؤقت، سيتم إعادة المحاولة لاحقاً'));
  renderView();
}

function changeDhikrCount(itemId, delta) {
  const counters = [...(state['dhikr/counters'] || [])];
  const item = findItemById(counters, itemId) || counters[0];
  if (!item) return;
  const currentCount = Math.max(0, Number(item.count) || 0);
  const goal = Math.max(1, Number(item.goal) || 1);
  if (delta > 0 && currentCount >= goal) {
    toast('اكتمل الهدف؛ أعد ضبط العداد من خياراته لبدء دورة جديدة.');
    return;
  }
  const nextCount = Math.max(0, Math.min(goal, currentCount + delta));
  const appliedDelta = nextCount - currentCount;
  if (!appliedDelta) return;
  item.count = nextCount;
  item.total = Math.max(0, (Number(item.total) || 0) + appliedDelta);
  state['dhikr/archivedTotal'] = Math.max(0, (Number(state['dhikr/archivedTotal']) || 0) + Math.max(0, appliedDelta));
  item.activityDates = item.activityDates || [];
  const dateKey = today();
  if (appliedDelta > 0 && !item.activityDates.includes(dateKey)) item.activityDates.push(dateKey);
  persist('dhikr/counters', counters);
  persist('dhikr/archivedTotal', state['dhikr/archivedTotal']);
}

function toggleChallengeDone(itemId) {
  const list = [...(state['challenges/active'] || [])];
  const item = findItemById(list, itemId);
  if (!item) return;
  const dates = new Set(item.dates || []);
  const todayKey = today();
  if (dates.has(todayKey)) dates.delete(todayKey); else dates.add(todayKey);
  item.dates = [...dates];
  persist('challenges/active', list);
}

function addCounterDialog() {
  openDialog('ذكر جديد', `<form class="dialog-form" id="counterForm"><label><span>اسم الذكر</span><input type="text" name="name" required></label><label><span>الهدف</span><input type="number" min="1" name="goal" required></label><button class="primary-button" type="submit">حفظ الذكر</button></form>`);
  const form = document.getElementById('counterForm');
  form.addEventListener('submit', event => {
    event.preventDefault();
    const data = new FormData(form);
    const name = String(data.get('name') || '').trim();
    const goal = Number(data.get('goal') || 0);
    if (!name || !goal) return toast('أدخل اسم الذكر وهدفه');
    const counters = [...(state['dhikr/counters'] || [])];
    counters.push({ id: uid('counter'), name, goal, count: 0, total: 0, activityDates: [] });
    persist('dhikr/counters', counters);
    closeDialog();
  });
}

function addChallengeDialog() {
  openDialog('تحدي جديد', `<form class="dialog-form" id="challengeForm"><label><span>عنوان التحدي</span><input type="text" name="title" required></label><label><span>المدة بالأيام</span><input type="number" min="1" name="duration" required></label><button class="primary-button" type="submit">إضافة التحدي</button></form>`);
  const form = document.getElementById('challengeForm');
  form.addEventListener('submit', event => {
    event.preventDefault();
    const data = new FormData(form);
    const title = String(data.get('title') || '').trim();
    const duration = Number(data.get('duration') || 0);
    if (!title || !duration) return toast('أدخل عنوان التحدي ومدته');
    const list = [...(state['challenges/active'] || [])];
    list.push({ id: uid('challenge'), title, duration, frequency: 'daily', dates: [], paused: false });
    persist('challenges/active', list);
    closeDialog();
  });
}

function addReflectionsDialog() {
  openDialog('تأمل جديد', `<form class="dialog-form" id="reflectionForm"><label><span>الآية أو المقطع</span><input type="text" name="verse" required></label><label><span>المصدر</span><input type="text" name="reference" required></label><label><span>خاطرتك</span><textarea name="text"></textarea></label><button class="primary-button" type="submit">حفظ التأمل</button></form>`);
  const form = document.getElementById('reflectionForm');
  form.addEventListener('submit', event => {
    event.preventDefault();
    const data = new FormData(form);
    const verse = String(data.get('verse') || '').trim();
    const reference = String(data.get('reference') || '').trim();
    const text = String(data.get('text') || '').trim();
    if (!verse || !reference) return toast('أدخل الآية ومصدرها');
    const list = [...(state['reflections/reflections'] || [])];
    list.unshift({ id: uid('reflection'), verse, reference, text });
    persist('reflections/reflections', list);
    closeDialog();
  });
}

function addNoteDialog() {
  openDialog('مسودة فكرة', `<form class="dialog-form" id="noteForm"><label><span>عنوان الفكرة</span><input type="text" name="title" required></label><label><span>النص</span><textarea name="body"></textarea></label><button class="primary-button" type="submit">حفظ المسودة</button></form>`);
  const form = document.getElementById('noteForm');
  form.addEventListener('submit', event => {
    event.preventDefault();
    const data = new FormData(form);
    const title = String(data.get('title') || '').trim();
    const body = String(data.get('body') || '').trim();
    if (!title) return toast('أدخل عنواناً للفكرة');
    const list = [...(state['ideas/notes'] || [])];
    list.unshift({ id: uid('note'), title, body, pinned: false, updatedAt: new Date().toISOString() });
    persist('ideas/notes', list);
    closeDialog();
  });
}

function addDuaDialog() {
  openDialog('دعاء جديد', `<form class="dialog-form" id="duaForm"><label><span>عنوان الدعاء</span><input type="text" name="title" required></label><label><span>الفئة</span><input type="text" name="category" required></label><label><span>النص</span><textarea name="text" required></textarea></label><label><span>المصدر</span><input type="text" name="source" required></label><button class="primary-button" type="submit">حفظ الدعاء</button></form>`);
  const form = document.getElementById('duaForm');
  form.addEventListener('submit', event => {
    event.preventDefault();
    const data = new FormData(form);
    const title = String(data.get('title') || '').trim();
    const category = String(data.get('category') || '').trim();
    const text = String(data.get('text') || '').trim();
    const source = String(data.get('source') || '').trim();
    if (!title || !category || !text || !source) return toast('أكمل جميع حقول الدعاء');
    const list = [...(state['dua/items'] || [])];
    list.unshift({ id: uid('dua'), title, category, text, source, audioUrl: '' });
    persist('dua/items', list);
    closeDialog();
  });
}

function markDuaRead(duaId) {
  const at = new Date();
  const readings = createDuaRead(state['dua/readings'] || [], duaId, at);
  state['dua/readings'] = readings;
  save('dua/readings', readings).catch(() => toast('حُفظت القراءة على الجهاز، وستتم مزامنتها لاحقًا.'));
  const items = (state['dua/items'] || []).map(item => item.id === duaId ? { ...item, readCount: (Number(item.readCount) || 0) + 1, lastReadAt: at.toISOString() } : item);
  state['dua/items'] = items;
  save('dua/items', items).catch(() => {});
  renderView();
  toast(`سُجّلت قراءة الدعاء في ${at.toLocaleTimeString('ar', { hour: 'numeric', minute: '2-digit' })}.`);
}

function toggleDuaImportance(duaId) {
  const items = (state['dua/items'] || []).map(item => item.id === duaId ? setDuaImportance(item, !item.important) : item);
  persist('dua/items', items);
  toast(items.find(item => item.id === duaId)?.important ? 'بدأ تتبع هذا الدعاء.' : 'أُلغي تتبع هذا الدعاء.');
}

function toggleQuranFavorite(reference) {
  const verse = home.getThematicVerse(reference);
  const exists = (state['quran/favorites'] || []).some(item => item.id === reference);
  if (!exists && !verse) return toast('تعذر العثور على نص الآية؛ تحقق من اتصال مكتبة القرآن.');
  const favorites = quranFavorites.toggleFavorite(state['quran/favorites'] || [], verse || { surah: reference.slice(0, reference.lastIndexOf(':')), ayah: reference.slice(reference.lastIndexOf(':') + 1) });
  toast(exists ? 'أُزيلت الآية من المفضلة.' : 'أُضيفت الآية إلى المفضلة.');
  state['quran/favorites'] = favorites;
  save('quran/favorites', favorites).catch(() => toast('حُفظت المفضلة محليًا وستتم مزامنتها لاحقًا.'));
  renderView();
}

function addDailyTaskDialog(taskId = '') {
  const plan = state['daily-plan/plan'] || emptyDailyPlan();
  const existing = (plan.tasks || []).find(task => task.id === taskId);
  const task = existing || { title: '', when: '', startTime: '', endTime: '', category: 'personal', period: 'custom', details: '', optional: false };
  const categories = [['worship', 'عبادة'], ['work', 'عمل'], ['family', 'أسرة'], ['health', 'صحة'], ['learning', 'تعلم'], ['personal', 'شخصي']];
  const periodOptions = [['morning', 'الصباح'], ['work', 'العمل'], ['after-work', 'بعد العمل'], ['evening', 'المساء'], ['night', 'الليل'], ['end-day', 'نهاية اليوم'], ['custom', 'أخرى']];
  const selectedWeekdays = Array.isArray(task.weekdays) ? task.weekdays : weekdays.map(([day]) => day);
  openDialog(existing ? 'تعديل مهمة اليوم' : 'مهمة يومية جديدة', `<form class="dialog-form" id="dailyTaskForm"><label><span>المهمة</span><input name="title" maxlength="120" value="${esc(task.title)}" required></label><label><span>الفترة</span><select name="period">${periodOptions.map(([id, label]) => `<option value="${id}" ${(task.period || 'custom') === id ? 'selected' : ''}>${label}</option>`).join('')}</select></label><div class="daily-task-time-range"><label><span>موعد البداية (اختياري)</span><input name="startTime" type="time" value="${esc(task.startTime || '')}"></label><label><span>موعد النهاية (اختياري)</span><input name="endTime" type="time" value="${esc(task.endTime || '')}"></label></div><label><span>وصف الفترة (اختياري)</span><input name="when" maxlength="80" value="${esc(task.when || '')}" placeholder="قبل الإفطار، بعد الرياضة..."></label><label><span>المجال</span><select name="category">${categories.map(([id, label]) => `<option value="${id}" ${task.category === id ? 'selected' : ''}>${label}</option>`).join('')}</select></label><fieldset class="daily-weekday-options"><legend>أيام التكرار</legend><div>${weekdays.map(([day, label]) => `<label><input type="checkbox" name="weekdays" value="${day}" ${selectedWeekdays.includes(day) ? 'checked' : ''}><span>${label}</span></label>`).join('')}</div></fieldset><label class="daily-optional-option"><input type="checkbox" name="optional" ${task.optional ? 'checked' : ''}><span>مهمة اختيارية، قد أتركها حسب ظروفي</span></label><label><span>تفاصيل أو تذكير لنفسك</span><textarea name="details" maxlength="1200">${esc(task.details || '')}</textarea></label><button class="primary-button" type="submit">${existing ? 'حفظ التعديلات' : 'إضافة إلى يومي'}</button></form>`);
  const form = document.getElementById('dailyTaskForm');
  form.addEventListener('submit', event => {
    event.preventDefault();
    const data = new FormData(form);
    const title = String(data.get('title') || '').trim();
    if (!title) return toast('اكتب عنوان المهمة.');
    const scheduledWeekdays = data.getAll('weekdays').map(Number).filter(day => Number.isInteger(day) && day >= 0 && day <= 6);
    if (!scheduledWeekdays.length) return toast('اختر يومًا واحدًا على الأقل لتكرار المهمة.');
    const tasks = [...(plan.tasks || [])];
    const nextTask = {
      ...task,
      id: existing?.id || uid('daily-task'),
      title,
      period: dailyPeriods.includes(String(data.get('period'))) ? String(data.get('period')) : 'custom',
      when: String(data.get('when') || '').trim(),
      startTime: String(data.get('startTime') || '').trim(),
      endTime: String(data.get('endTime') || '').trim(),
      category: String(data.get('category') || 'personal'),
      weekdays: scheduledWeekdays,
      optional: data.get('optional') === 'on',
      details: String(data.get('details') || '').trim(),
      createdAt: existing?.createdAt || new Date().toISOString(),
      alwaysDone: Boolean(existing?.alwaysDone),
    };
    const index = tasks.findIndex(item => item.id === nextTask.id);
    if (index >= 0) tasks[index] = nextTask;
    else tasks.push(nextTask);
    persist('daily-plan/plan', { ...plan, tasks });
    closeDialog();
  });
}

function findCalendarAppointment(appointmentId) {
  const events = state['calendar/events'] || {};
  for (const [date, day] of Object.entries(events)) {
    const appointment = (day.appointments || []).find(item => String(item.id) === String(appointmentId));
    if (appointment) return { date, appointment };
  }
  return null;
}

function deleteCalendarAppointment(appointmentId) {
  const found = findCalendarAppointment(appointmentId);
  if (!found) return;
  const events = { ...(state['calendar/events'] || {}) };
  const day = { ...(events[found.date] || {}) };
  day.appointments = (day.appointments || []).filter(item => String(item.id) !== String(appointmentId));
  if (!day.appointments.length && !day.active && !day.note && !day.title) delete events[found.date];
  else events[found.date] = day;
  persist('calendar/events', events);
  closeDialog();
}

function addCalendarDialog({ date = app.selectedDate, appointmentId = '' } = {}) {
  const found = appointmentId ? findCalendarAppointment(appointmentId) : null;
  const appointment = found?.appointment || {};
  const initialDate = found?.date || date || today();
  const categories = ['', 'عبادة', 'عمل', 'موعد شخصي', 'أسرة', 'صحة', 'دراسة', 'أخرى'];
  const options = categories.map(category => `<option value="${esc(category)}" ${category && category === appointment.category ? 'selected' : ''}>${category || 'اختر فئة (اختياري)'}</option>`).join('');
  openDialog(appointmentId ? 'تعديل الموعد' : 'موعد جديد', `<form class="dialog-form" id="calendarForm"><label><span>العنوان (اختياري)</span><input type="text" name="title" value="${esc(appointment.title || '')}"></label><label><span>الفئة (اختيارية)</span><select name="category">${options}</select></label><label><span>التاريخ</span><input type="date" name="date" value="${esc(initialDate)}" required></label><label><span>الساعة (اختيارية)</span><input type="time" name="time" value="${esc(appointment.time || '')}"></label><label><span>السبب أو التفاصيل (اختيارية)</span><textarea name="reason">${esc(appointment.reason || '')}</textarea></label><button class="primary-button" type="submit">${appointmentId ? 'حفظ التعديلات' : 'حفظ الموعد'}</button></form>`);
  const form = document.getElementById('calendarForm');
  form.addEventListener('submit', event => {
    event.preventDefault();
    const data = new FormData(form);
    const title = String(data.get('title') || '').trim();
    const category = String(data.get('category') || '').trim();
    const date = String(data.get('date') || '').trim();
    const time = String(data.get('time') || '').trim();
    const reason = String(data.get('reason') || '').trim();
    if (!date) return toast('اختر تاريخ الموعد');
    if (!title && !category && !time && !reason) return toast('أضف معلومة واحدة على الأقل للموعد');
    const events = { ...(state['calendar/events'] || {}) };
    const current = appointmentId ? findCalendarAppointment(appointmentId) : null;
    if (current) {
      const oldDay = { ...(events[current.date] || {}) };
      oldDay.appointments = (oldDay.appointments || []).filter(item => String(item.id) !== String(appointmentId));
      if (!oldDay.appointments.length && !oldDay.active && !oldDay.note && !oldDay.title) delete events[current.date];
      else events[current.date] = oldDay;
    }
    const updatedAppointment = { id: appointmentId || uid('event'), title, category, time, reason };
    const targetDay = { ...(events[date] || {}) };
    targetDay.appointments = [...(targetDay.appointments || []), updatedAppointment];
    events[date] = targetDay;
    persist('calendar/events', events);
    closeDialog();
  });
}

function editProfileDialog() {
  const profileData = state['profile/user_stats'] || {};
  const fieldGroups = [
    ['التعريف والمكان', [
      ['name', 'الاسم الكامل', 'user-round', 'text'], ['title', 'الصفة', 'badge-check', 'text'],
      ['city', 'المدينة', 'map-pin', 'text'], ['country', 'الدولة', 'globe-2', 'text'], ['zone', 'المنطقة الزمنية', 'map', 'text'],
    ]],
    ['علاقتي بالتطبيق', [
      ['focus', 'مجال التركيز', 'target', 'text'], ['quranPlan', 'الورد القرآني', 'book-open-check', 'select'],
      ['favoriteSurah', 'السورة الأقرب', 'bookmark', 'text'], ['preferredDhikr', 'الذكر المفضل', 'heart', 'text'],
      ['favoriteSection', 'القسم الأقرب لي', 'panels-top-left', 'select'], ['appGoal', 'هدفي من وِرد', 'sparkles', 'text'],
    ]],
    ['حياتي وعاداتي', [
      ['occupation', 'العمل أو الدراسة', 'briefcase-business', 'text'], ['education', 'مجال التعلم', 'graduation-cap', 'text'],
      ['familyRole', 'دوري الأسري', 'house-heart', 'text'], ['healthFocus', 'عناية أركز عليها', 'heart-pulse', 'text'],
      ['learningFocus', 'ما أتعلمه الآن', 'book-open', 'text'], ['lifeGoal', 'هدفي الحالي', 'mountain', 'text'],
      ['strengths', 'نقاط قوة أطورها', 'sparkles', 'textarea'], ['values', 'قيم أتمسك بها', 'scale', 'textarea'],
      ['personalProject', 'مشروع شخصي', 'blocks', 'text'], ['dailyRoutine', 'عادة أريد تثبيتها', 'repeat-2', 'text'],
      ['commitment', 'التزام اليوم', 'flag', 'text'], ['silence', 'وقت السكينة', 'moon-star', 'time'], ['review', 'خطة المراجعة', 'rotate-ccw', 'text'],
    ]],
    ['التأمل والامتنان', [
      ['calm', 'مستوى الهدوء', 'wind', 'select'], ['intention', 'نية أعتز بها', 'sparkles', 'textarea'],
      ['gratitude', 'شيء أمتن له', 'hand-heart', 'textarea'], ['motto', 'الشعار الشخصي', 'quote', 'textarea'], ['about', 'نبذة عني', 'file-user', 'textarea'],
    ]],
  ];
  const fields = fieldGroups.flatMap(([, group]) => group);
  const renderField = ([name, label, glyph, type]) => {
    const value = esc(profileData[name] || '');
    const labelMarkup = `<span class="profile-input-label">${icon(glyph, 15)}<span>${label}</span></span>`;
    if (type === 'textarea') return `<label>${labelMarkup}<textarea name="${name}">${value}</textarea></label>`;
    if (type === 'select') {
      const optionSets = {
        quranPlan: ['', 'قراءة يومية', 'حفظ', 'مراجعة', 'قراءة وحفظ'],
        calm: ['', 'هادئ', 'متوازن', 'مفعم'],
        favoriteSection: ['', 'المسبحة', 'الأدعية', 'التأملات', 'يومي', 'القرآن'],
      };
      const options = optionSets[name] || [''];
      return `<label>${labelMarkup}<select name="${name}">${options.map(option => `<option value="${esc(option)}" ${option && option === profileData[name] ? 'selected' : ''}>${option || 'اختر'}</option>`).join('')}</select></label>`;
    }
    return `<label>${labelMarkup}<input type="${type}" name="${name}" value="${value}" ${name === 'name' ? 'required' : ''}></label>`;
  };
  openDialog('بطاقتي', `<form class="dialog-form profile-form" id="profileForm"><div class="profile-field-groups">${fieldGroups.map(([title, group], index) => `<details class="profile-field-group fold-section" ${index === 0 ? 'open' : ''}><summary><span>${esc(title)}</span>${icon('chevron-down', 16)}</summary><div class="profile-form-grid">${group.map(renderField).join('')}</div></details>`).join('')}</div><button class="primary-button" type="submit">${icon('save', 17)} حفظ البطاقة</button></form>`);
  const form = document.getElementById('profileForm');
  form.addEventListener('submit', event => {
    event.preventDefault();
    const data = new FormData(form);
    const profileState = { ...(state['profile/user_stats'] || {}), ...Object.fromEntries(fields.map(([field]) => [field, String(data.get(field) || '').trim()])) };
    persist('profile/user_stats', profileState);
    closeDialog();
  });
}

function handleProfilePhoto(event) {
  const input = event.target;
  const file = input.files?.[0];
  if (!file) return;
  input.value = '';
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) return toast('اختر صورة بصيغة JPG أو PNG أو WebP');
  if (file.size > 12 * 1024 * 1024) return toast('حجم الصورة يجب أن يكون أقل من 12 ميغابايت');

  const image = new Image();
  const objectUrl = URL.createObjectURL(file);
  image.onload = () => {
    const scale = Math.min(1, 640 / Math.max(image.naturalWidth, image.naturalHeight));
    const canvas = document.createElement('canvas');
    canvas.width = Math.max(1, Math.round(image.naturalWidth * scale));
    canvas.height = Math.max(1, Math.round(image.naturalHeight * scale));
    const context = canvas.getContext('2d');
    if (!context) {
      URL.revokeObjectURL(objectUrl);
      return toast('تعذرت معالجة الصورة على هذا الجهاز');
    }
    context.fillStyle = '#ffffff';
    context.fillRect(0, 0, canvas.width, canvas.height);
    context.drawImage(image, 0, 0, canvas.width, canvas.height);
    URL.revokeObjectURL(objectUrl);
    const photo = canvas.toDataURL('image/jpeg', 0.82);
    persist('profile/user_stats', { ...(state['profile/user_stats'] || {}), photo });
    toast('تم تحديث الصورة الشخصية');
  };
  image.onerror = () => {
    URL.revokeObjectURL(objectUrl);
    toast('تعذر فتح ملف الصورة');
  };
  image.src = objectUrl;
}

function handleContextAction(action, type, id) {
  const itemId = String(id || '');
  if (action === 'daily-task-info') {
    const task = findItemById(state['daily-plan/plan']?.tasks || [], itemId);
    if (!task) return closeDialog();
    const categoryNames = { worship: 'عبادة', work: 'عمل', family: 'أسرة', health: 'صحة', learning: 'تعلم', personal: 'شخصي' };
    const periodNames = { morning: 'الصباح', work: 'العمل', 'after-work': 'بعد العمل', evening: 'المساء', night: 'الليل', 'end-day': 'نهاية اليوم', custom: 'أخرى' };
    const statusNames = { done: 'تم', partial: 'تم جزئيًا', missed: 'لم يتم', always: 'مكتمل دائمًا', pending: 'لم أحدد بعد' };
    const plan = state['daily-plan/plan'] || emptyDailyPlan();
    const status = task.alwaysDone ? 'always' : plan.days?.[app.dailyPlanDate]?.statuses?.[task.id] || 'pending';
    const repeatDays = Array.isArray(task.weekdays) ? task.weekdays.map(day => weekdays.find(([key]) => key === day)?.[1]).filter(Boolean).join('، ') : 'كل يوم';
    const timeRange = task.startTime && task.endTime ? `${task.startTime} إلى ${task.endTime}` : task.startTime || task.endTime || task.when || 'غير محدد';
    closeDialog();
    openDialog('تفاصيل المهمة', `<div class="daily-task-details"><strong>${esc(task.title)}</strong><dl><div><dt>اليوم</dt><dd>${esc(app.dailyPlanDate)}</dd></div><div><dt>الفترة</dt><dd>${esc(periodNames[task.period] || 'أخرى')}</dd></div><div><dt>الوقت</dt><dd>${esc(timeRange)}</dd></div><div><dt>التكرار</dt><dd>${esc(repeatDays)}</dd></div><div><dt>النوع</dt><dd>${task.optional ? 'اختيارية' : 'مهمة أساسية'}</dd></div><div><dt>المجال</dt><dd>${esc(categoryNames[task.category] || 'شخصي')}</dd></div><div><dt>الحالة</dt><dd>${statusNames[status]}</dd></div>${task.details ? `<div><dt>التفاصيل</dt><dd>${esc(task.details)}</dd></div>` : ''}</dl></div>`);
    return;
  }
  if (action === 'edit-daily-task') { closeDialog(); addDailyTaskDialog(itemId); return; }
  if (action === 'delete-daily-task') {
    const plan = state['daily-plan/plan'] || emptyDailyPlan();
    const tasks = (plan.tasks || []).filter(task => task.id !== itemId);
    const days = Object.fromEntries(Object.entries(plan.days || {}).map(([day, record]) => {
      const statuses = { ...(record.statuses || {}) };
      delete statuses[itemId];
      return [day, { ...record, statuses }];
    }));
    persist('daily-plan/plan', { ...plan, tasks, days });
    closeDialog();
    return;
  }
  if (action === 'count-item') { changeDhikrCount(itemId, 1); closeDialog(); return; }
  if (action === 'edit-counter') { const item = findItemById(state['dhikr/counters'] || [], itemId); if (!item) return; openDialog('تعديل الذكر', `<form class="dialog-form" id="editCounterForm"><label><span>الاسم</span><input type="text" name="name" value="${esc(item.name || '')}" required></label><label><span>الهدف</span><input type="number" min="1" name="goal" value="${esc(Number(item.goal || 0))}" required></label><button class="primary-button" type="submit">حفظ التعديل</button></form>`); const form = document.getElementById('editCounterForm'); form.addEventListener('submit', evt => { evt.preventDefault(); const data = new FormData(form); const nextGoal = Math.max(1, Number(data.get('goal') || 1)); const list = [...(state['dhikr/counters'] || [])].map(counter => counter.id === itemId ? { ...counter, name: String(data.get('name') || '').trim(), goal: nextGoal, count: Math.min(Math.max(0, Number(counter.count) || 0), nextGoal) } : counter); persist('dhikr/counters', list); closeDialog(); }); return; }
  if (action === 'reset-counter') { const list = [...(state['dhikr/counters'] || [])].map(item => item.id === itemId ? { ...item, count: 0 } : item); persist('dhikr/counters', list); closeDialog(); return; }
  if (action === 'delete-counter') { const list = [...(state['dhikr/counters'] || [])].filter(item => String(item.id) !== itemId); persist('dhikr/counters', list); closeDialog(); return; }
  if (action === 'notify-item') { scheduleSavedReminder(type || 'dhikr', itemId); closeDialog(); return; }
  if (action === 'complete-challenge') { toggleChallengeDone(itemId); closeDialog(); return; }
  if (action === 'toggle-pause-challenge') { const list = [...(state['challenges/active'] || [])].map(item => item.id === itemId ? { ...item, paused: !item.paused } : item); persist('challenges/active', list); closeDialog(); return; }
  if (action === 'edit-challenge') { const item = findItemById(state['challenges/active'] || [], itemId); if (!item) return; openDialog('تعديل التحدي', `<form class="dialog-form" id="editChallengeForm"><label><span>العنوان</span><input type="text" name="title" value="${esc(item.title || '')}" required></label><label><span>المدة بالأيام</span><input type="number" min="1" name="duration" value="${esc(Number(item.duration || 1))}" required></label><button class="primary-button" type="submit">حفظ التعديل</button></form>`); const form = document.getElementById('editChallengeForm'); form.addEventListener('submit', evt => { evt.preventDefault(); const data = new FormData(form); const list = [...(state['challenges/active'] || [])].map(challenge => challenge.id === itemId ? { ...challenge, title: String(data.get('title') || '').trim(), duration: Number(data.get('duration') || 1) } : challenge); persist('challenges/active', list); closeDialog(); }); return; }
  if (action === 'delete-challenge') { const list = [...(state['challenges/active'] || [])].filter(item => String(item.id) !== itemId); persist('challenges/active', list); closeDialog(); return; }
  if (action === 'toggle-pin-note') { const list = [...(state['ideas/notes'] || [])].map(item => item.id === itemId ? { ...item, pinned: !item.pinned, updatedAt: new Date().toISOString() } : item); persist('ideas/notes', list); closeDialog(); return; }
  if (action === 'copy-note') { const item = findItemById(state['ideas/notes'] || [], itemId); if (item && navigator.clipboard) navigator.clipboard.writeText(`${item.title}\n${item.body || ''}`).then(() => toast('تم نسخ المسودة')).catch(() => toast('تمت النسخة')); closeDialog(); return; }
  if (action === 'delete-note') { const list = [...(state['ideas/notes'] || [])].filter(item => String(item.id) !== itemId); persist('ideas/notes', list); closeDialog(); return; }
  if (action === 'edit-reflection') { const item = findItemById(state['reflections/reflections'] || [], itemId); if (!item) return; openDialog('تعديل التأمل', `<form class="dialog-form" id="editReflectionForm"><label><span>الآية أو المقطع</span><input type="text" name="verse" value="${esc(item.verse || '')}" required></label><label><span>المصدر</span><input type="text" name="reference" value="${esc(item.reference || '')}" required></label><label><span>الخاطرة</span><textarea name="text">${esc(item.text || '')}</textarea></label><button class="primary-button" type="submit">حفظ التعديل</button></form>`); const form = document.getElementById('editReflectionForm'); form.addEventListener('submit', evt => { evt.preventDefault(); const data = new FormData(form); const list = [...(state['reflections/reflections'] || [])].map(reflection => reflection.id === itemId ? { ...reflection, verse: String(data.get('verse') || '').trim(), reference: String(data.get('reference') || '').trim(), text: String(data.get('text') || '').trim() } : reflection); persist('reflections/reflections', list); closeDialog(); }); return; }
  if (action === 'feature-reflection') { const list = [...(state['reflections/reflections'] || [])]; const index = list.findIndex(item => String(item.id) === itemId); if (index > -1) { list.unshift(list.splice(index, 1)[0]); persist('reflections/reflections', list); } closeDialog(); return; }
  if (action === 'delete-reflection') { const list = [...(state['reflections/reflections'] || [])].filter(item => String(item.id) !== itemId); persist('reflections/reflections', list); closeDialog(); return; }
  if (action === 'favorite-dua') { const list = new Set(state['dua/favorites'] || []); if (list.has(itemId)) list.delete(itemId); else list.add(itemId); persist('dua/favorites', [...list]); closeDialog(); return; }
  if (action === 'copy-dua') { const item = findItemById(state['dua/items'] || [], itemId); if (item && navigator.clipboard) navigator.clipboard.writeText(`${item.title}\n${item.text}`).then(() => toast('تم نسخ الدعاء')).catch(() => toast('تمت النسخة')); closeDialog(); return; }
  if (action === 'delete-dua') { const list = [...(state['dua/items'] || [])].filter(item => String(item.id) !== itemId); const favorites = (state['dua/favorites'] || []).filter(favoriteId => String(favoriteId) !== itemId); state['dua/favorites'] = favorites; save('dua/favorites', favorites).catch(() => {}); persist('dua/items', list); closeDialog(); return; }
  if (action === 'edit-dua') { const item = findItemById(state['dua/items'] || [], itemId); if (!item) return; openDialog('تعديل الدعاء', `<form class="dialog-form" id="editDuaForm"><label><span>العنوان</span><input type="text" name="title" value="${esc(item.title || '')}" required></label><label><span>الفئة</span><input type="text" name="category" value="${esc(item.category || '')}" required></label><label><span>النص</span><textarea name="text" required>${esc(item.text || '')}</textarea></label><label><span>المصدر</span><input type="text" name="source" value="${esc(item.source || '')}" required></label><button class="primary-button" type="submit">حفظ التعديل</button></form>`); const form = document.getElementById('editDuaForm'); form.addEventListener('submit', evt => { evt.preventDefault(); const data = new FormData(form); const list = [...(state['dua/items'] || [])].map(duaItem => duaItem.id === itemId ? { ...duaItem, title: String(data.get('title') || '').trim(), category: String(data.get('category') || '').trim(), text: String(data.get('text') || '').trim(), source: String(data.get('source') || '').trim() } : duaItem); persist('dua/items', list); closeDialog(); }); return; }
  if (action === 'show-badge') { const achievement = generateAchievements(state).catalog.find(item => item.id === itemId); toast(achievement ? `${achievement.description} · الصعوبة: ${achievement.difficulty}` : 'إنجاز محفوظ ضمن سجل خطواتك.'); closeDialog(); return; }
  if (action === 'toggle-calendar-day') { const events = { ...(state['calendar/events'] || {}) }; const current = events[app.selectedDate] || { active: false, note: '' }; current.active = !current.active; events[app.selectedDate] = current; persist('calendar/events', events); closeDialog(); return; }
  if (action === 'edit-calendar-event') { const found = findCalendarAppointment(itemId); if (found) addCalendarDialog({ date: found.date, appointmentId: itemId }); return; }
  if (action === 'delete-calendar-event') { deleteCalendarAppointment(itemId); return; }
  if (action === 'note-calendar-day') { const current = state['calendar/events']?.[app.selectedDate] || {}; openDialog('ملاحظة اليوم', `<form class="dialog-form" id="dayNoteForm"><label><span>ملاحظات اليوم</span><textarea name="note">${esc(current.note || '')}</textarea></label><button class="primary-button" type="submit">حفظ الملاحظة</button></form>`); const form = document.getElementById('dayNoteForm'); form.addEventListener('submit', evt => { evt.preventDefault(); const next = { ...(state['calendar/events'] || {}) }; next[app.selectedDate] = { ...(next[app.selectedDate] || {}), note: String(new FormData(form).get('note') || '').trim(), active: !!(next[app.selectedDate]?.active) }; persist('calendar/events', next); closeDialog(); }); return; }
  if (action === 'delete-calendar-day') { const events = { ...(state['calendar/events'] || {}) }; delete events[app.selectedDate]; persist('calendar/events', events); closeDialog(); return; }
  if (action === 'edit-profile') { editProfileDialog(); return; }
  toast('تعذر تنفيذ هذا الإجراء');
  closeDialog();
}

function handleInput(event) {
  const target = event.target;
  if (!target) return;
  if (target.id === 'duaSearch') {
    const query = (target.value || '').trim().toLowerCase();
    const listEl = document.getElementById('duaList');
    if (!listEl) return;
    $$('.dua-card', listEl).forEach(card => {
      card.hidden = !card.dataset.duaSearch.includes(query);
    });
    return;
  }
  if (target.matches('[data-note-field]')) {
    const noteId = target.dataset.id;
    const notes = [...(state['ideas/notes'] || [])].map(note => note.id === noteId ? { ...note, [target.dataset.noteField]: target.value, updatedAt: new Date().toISOString() } : note);
    state['ideas/notes'] = notes;
    save('ideas/notes', notes).catch(() => {});
    return;
  }
  if (target.matches('[data-reflection-text]')) {
    const reflectionId = target.dataset.reflectionText;
    const list = [...(state['reflections/reflections'] || [])].map(item => item.id === reflectionId ? { ...item, text: target.value } : item);
    state['reflections/reflections'] = list;
    save('reflections/reflections', list).catch(() => {});
    return;
  }
  if (target.id === 'calendarNote') {
    const events = { ...(state['calendar/events'] || {}) };
    const event = { ...(events[app.selectedDate] || { active: false, note: '' }), note: target.value };
    events[app.selectedDate] = event;
    state['calendar/events'] = events;
    save('calendar/events', events).catch(() => {});
  }
}

function handleClick(event) {
  const routeButton = event.target.closest('[data-route]');
  if (routeButton) {
    vibrate('tap', state['settings/preferences']?.haptics !== false);
    if (routeButton.dataset.action === 'route-section') closeDialog();
    navigate(routeButton.dataset.route);
    return;
  }

  const dialogAction = event.target.closest('[data-context-action]');
  if (dialogAction) {
    vibrate('tap', state['settings/preferences']?.haptics !== false);
    const { contextAction, contextType, contextId } = dialogAction.dataset;
    handleContextAction(contextAction, contextType, contextId);
    return;
  }

  const actionButton = event.target.closest('[data-action]');
  if (!actionButton) return;

  const action = actionButton.dataset.action;
  const id = actionButton.dataset.id;
  const item = actionButton.closest('[data-hold-type]');
  recordUsageAction(action);
  vibrate(action === 'count' ? 'count' : action === 'favorite' ? 'favorite' : 'tap', state['settings/preferences']?.haptics !== false);

  switch (action) {
    case 'cycle-theme': {
      const themes = ['system', 'light', 'dark'];
      const current = state['settings/preferences']?.theme || 'system';
      const next = themes[(themes.indexOf(current) + 1) % themes.length];
      savePreferences({ theme: next });
      recordUsageTheme(next);
      setTheme(next);
      renderView();
      break;
    }
    case 'hadith-layout':
      hadiths.setLayout(id);
      renderView();
      break;
    case 'add-hadith':
      openAddHadithDialog();
      break;
    case 'open-sections':
      openSectionsPicker();
      break;
    case 'move-home-section': {
      const preferences = state['settings/preferences'] || {};
      const defaultVisible = ['daily-plan', 'dua', 'quran-favorites', 'reflections', 'private-worship', 'calendar', 'ideas'];
      const visibleIds = Array.isArray(preferences.homeSections) ? preferences.homeSections : defaultVisible;
      const selected = sections.filter(([sectionId]) => !['home', 'settings'].includes(sectionId) && visibleIds.includes(sectionId)).map(([sectionId]) => sectionId);
      const order = [...(preferences.homeOrder || []).filter(sectionId => selected.includes(sectionId)), ...selected.filter(sectionId => !(preferences.homeOrder || []).includes(sectionId))];
      const index = order.indexOf(id);
      const nextIndex = index + (actionButton.dataset.direction === 'up' ? -1 : 1);
      if (index >= 0 && nextIndex >= 0 && nextIndex < order.length) {
        [order[index], order[nextIndex]] = [order[nextIndex], order[index]];
        savePreferences({ homeSort: 'manual', homeOrder: order });
        renderView();
      }
      break;
    }
    case 'quick-add':
      quickAdd();
      break;
    case 'count':
      changeDhikrCount(id, 1);
      break;
    case 'undo-count':
      changeDhikrCount(id, -1);
      break;
    case 'add-counter':
      addCounterDialog();
      break;
    case 'add-challenge':
      addChallengeDialog();
      break;
    case 'add-reflection':
      addReflectionsDialog();
      break;
    case 'add-note':
      addNoteDialog();
      break;
    case 'add-daily-task':
      addDailyTaskDialog();
      break;
    case 'save-share-to-section': {
      const card = actionButton.closest('[data-share-card]');
      const destination = card?.querySelector('[data-share-destination]')?.value || '';
      const fields = Object.fromEntries([...(card?.querySelectorAll('[data-share-field]') || [])].map(input => [input.dataset.shareField, input.value]));
      saveShareToSection(id, destination, fields);
      break;
    }
    case 'delete-share':
      deleteShare(id).catch(() => toast('تعذر حذف المشاركة.'));
      break;
    case 'add-dua':
      addDuaDialog();
      break;
    case 'add-calendar':
      addCalendarDialog();
      break;
    case 'notify-item':
      scheduleSavedReminder(actionButton.dataset.kind || 'dhikr', actionButton.dataset.id || '');
      break;
    case 'disable-notify':
      disableReminder(actionButton.dataset.kind || 'dhikr', actionButton.dataset.id || '');
      break;
    case 'edit-calendar-event': {
      const appointment = findCalendarAppointment(id);
      if (appointment) addCalendarDialog({ date: appointment.date, appointmentId: id });
      break;
    }
    case 'delete-calendar-event':
      deleteCalendarAppointment(id);
      break;
    case 'edit-profile':
      editProfileDialog();
      break;
    case 'profile-photo':
      document.getElementById('profilePhotoInput')?.click();
      break;
    case 'remove-profile-photo': {
      const { photo, ...profileData } = state['profile/user_stats'] || {};
      persist('profile/user_stats', profileData);
      toast('تمت إزالة الصورة الشخصية');
      break;
    }
    case 'theme':
      if (actionButton.dataset.id) {
        savePreferences({ theme: actionButton.dataset.id });
        recordUsageTheme(actionButton.dataset.id);
        setTheme(actionButton.dataset.id);
        renderView();
      }
      break;
    case 'drive-connect':
    case 'drive-backup':
    case 'drive-refresh':
    case 'drive-restore':
    case 'drive-disconnect':
      handleDriveAction(action, id);
      break;
    case 'private-timer':
      togglePrivateTimer(id);
      break;
    case 'private-count':
      updatePrivateEntryCount(id);
      break;
    case 'private-remove':
      if (window.confirm('حذف هذا العمل من سجل اليوم؟')) removePrivateEntry(id);
      break;
    case 'start-night-session':
      startNightSessionDialog();
      break;
    case 'night-timer':
      updateActiveNightSession((session, now) => currentNightSegment(session)?.timerStartedAt ? pauseNightSegment(session, now) : startNightSegment(session, now));
      break;
    case 'night-count':
      updateActiveNightSession((session, now) => incrementNightSegment(session, now), 'تم تسجيل التكرار.');
      break;
    case 'night-complete-segment':
      updateActiveNightSession((session, now) => completeNightSegment(session, now), 'انتقلت إلى الفقرة التالية.');
      break;
    case 'night-finish':
      if (window.confirm('هل وصلت صلاة الفجر؟ ستنتهي الجلسة الآن ويُحفظ سجلها.')) {
        updateActiveNightSession((session, now) => finishNightSession(session, now), 'انتهت جلسة العبادة الليلية.');
      }
      break;
    case 'favorite': {
      const favorites = new Set(state['dua/favorites'] || []);
      if (favorites.has(id)) favorites.delete(id); else favorites.add(id);
      state['dua/favorites'] = [...favorites];
      save('dua/favorites', [...favorites]).catch(() => {});
      renderView();
      break;
    }
    case 'mark-dua-read':
      markDuaRead(id);
      break;
    case 'toggle-dua-important':
      toggleDuaImportance(id);
      break;
    case 'toggle-verse-favorite':
      toggleQuranFavorite(id);
      break;
    case 'next-home-verse': {
      const verse = home.nextHomeVerse();
      const reference = `${verse.surah}:${verse.ayah}`;
      const favorite = (state['quran/favorites'] || []).some(item => item.id === reference);
      document.querySelector('[data-home-verse-category]').textContent = verse.category;
      document.querySelector('.home-verse').textContent = verse.text;
      const verseReference = document.querySelector('[data-home-verse-reference]');
      verseReference.dataset.homeVerseReference = reference;
      verseReference.textContent = `سورة ${verse.surah} · الآية ${number(verse.ayah)}`;
      const favoriteButton = document.querySelector('.verse-favorite-button--hero');
      favoriteButton.dataset.id = reference;
      favoriteButton.classList.toggle('is-favorite', favorite);
      favoriteButton.setAttribute('aria-pressed', String(favorite));
      favoriteButton.setAttribute('aria-label', favorite ? 'إزالة الآية من المفضلة' : 'إضافة الآية إلى المفضلة');
      favoriteButton.title = favorite ? 'إزالة من المفضلة' : 'إضافة إلى المفضلة';
      break;
    }
    case 'favorite-verse-layout':
      savePreferences({ favoriteVerseLayout: id === 'list' ? 'list' : 'grid' });
      renderView();
      break;
    case 'copy-favorite-verse': {
      const verse = findItemById(state['quran/favorites'] || [], id);
      if (verse && navigator.clipboard) navigator.clipboard.writeText(`${verse.text}\nسورة ${verse.surah} · الآية ${verse.ayah}`).then(() => toast('تم نسخ الآية.')).catch(() => toast('تعذر نسخ الآية.'));
      break;
    }
    case 'copy-dua': {
      const target = (state['dua/items'] || []).find(itemEntry => String(itemEntry.id) === String(id));
      if (target && navigator.clipboard) navigator.clipboard.writeText(`${target.title}\n${target.text}`).then(() => toast('تم نسخ الدعاء')).catch(() => toast('تمت النسخة'));
      break;
    }
    case 'notify-dhikr':
      scheduleSavedReminder('dhikr', id);
      break;
    case 'notify-dua':
      scheduleSavedReminder('dua', id);
      break;
    case 'notify-calendar':
      scheduleSavedReminder('calendar', id);
      break;
    case 'challenge-check':
      toggleChallengeDone(id);
      break;
    case 'select-date':
      app.selectedDate = actionButton.dataset.id || today();
      renderView();
      break;
    case 'month-prev':
      app.visibleMonth = new Date(app.visibleMonth.getFullYear(), app.visibleMonth.getMonth() - 1, 1);
      renderView();
      break;
    case 'month-next':
      app.visibleMonth = new Date(app.visibleMonth.getFullYear(), app.visibleMonth.getMonth() + 1, 1);
      renderView();
      break;
    case 'toggle-activity': {
      const events = { ...(state['calendar/events'] || {}) };
      const event = events[app.selectedDate] || { active: false, note: '' };
      event.active = !event.active;
      events[app.selectedDate] = event;
      state['calendar/events'] = events;
      save('calendar/events', events).catch(() => {});
      renderView();
      break;
    }
    case 'pin-note': {
      const notes = [...(state['ideas/notes'] || [])].map(note => note.id === id ? { ...note, pinned: !note.pinned, updatedAt: new Date().toISOString() } : note);
      state['ideas/notes'] = notes;
      save('ideas/notes', notes).catch(() => {});
      renderView();
      break;
    }
    case 'select-reflection': {
      const entry = (state['reflections/reflections'] || []).find(item => String(item.id) === String(id));
      if (!entry) break;
      const list = [...(state['reflections/reflections'] || [])];
      const selectedIndex = list.findIndex(item => String(item.id) === String(id));
      if (selectedIndex > -1) {
        const selected = list.splice(selectedIndex, 1)[0];
        list.unshift(selected);
        state['reflections/reflections'] = list;
        save('reflections/reflections', list).catch(() => {});
        renderView();
      }
      break;
    }
    default:
      if (item && item.dataset.holdType) openContextMenu(item.dataset.holdType, item.dataset.holdId || id);
      break;
  }
}

function handlePointerDown(event) {
  const holder = event.target.closest('[data-hold-type]');
  if (!holder || event.target.closest('button, input, textarea, select')) return;
  clearTimeout(app.holdTimer);
  app.holdTimer = setTimeout(() => openContextMenu(holder.dataset.holdType, holder.dataset.holdId), 600);
}

function handlePointerUp() {
  clearTimeout(app.holdTimer);
}

async function saveShareToSection(shareId, destination, fields = {}) {
  const share = findItemById(state['shares/items'] || [], shareId);
  if (!share) return toast('تعذر العثور على المشاركة.');
  const destinationLabels = { ideas: 'مسودة الأفكار', dua: 'الأدعية', dhikr: 'المسبحة', reflections: 'التأملات' };
  const resources = {
    ideas: 'ideas/notes',
    dua: 'dua/items',
    dhikr: 'dhikr/counters',
    reflections: 'reflections/reflections',
  };
  if (destination !== 'shares' && !destinationLabels[destination]) return toast('اختر قسمًا صالحًا للحفظ.');
  if (destination === 'shares') {
    if (share.savedTo && resources[share.savedTo]) {
      const previousResource = resources[share.savedTo];
      const previousItems = (state[previousResource] || []).filter(item => item.sourceShareId !== share.id);
      state[previousResource] = previousItems;
      save(previousResource, previousItems).catch(() => toast('تعذر إزالة النسخة السابقة من القسم.'));
    }
    const sharesList = (state['shares/items'] || []).map(item => item.id === share.id ? { ...item, savedTo: 'shares' } : item);
    state['shares/items'] = sharesList;
    save('shares/items', sharesList).catch(() => {});
    renderView();
    toast('ستبقى المشاركة في قسم مشاركاتي فقط.');
    return;
  }

  const timestamp = new Date().toISOString();
  const resource = resources[destination];
  const existing = (state[resource] || []).find(item => item.sourceShareId === share.id);
  let entry;

  if (destination === 'ideas') {
    const title = String(fields.title || '').trim();
    if (!title) return toast('أدخل عنوان المسودة.');
    entry = { ...existing, id: existing?.id || uid('note'), title, body: String(fields.body || ''), pinned: false, updatedAt: timestamp, attachments: share.attachments || [], sourceShareId: share.id };
  } else if (destination === 'dua') {
    const title = String(fields.title || '').trim();
    const category = String(fields.category || '').trim();
    const text = String(fields.text || '').trim();
    const source = String(fields.source || '').trim();
    if (!title || !category || !text || !source) return toast('أكمل حقول الدعاء قبل الحفظ.');
    entry = { ...existing, id: existing?.id || uid('dua'), title, category, text, source, sourceShareId: share.id };
  } else if (destination === 'dhikr') {
    const name = String(fields.name || '').trim();
    const goal = Number(fields.goal);
    if (!name || !Number.isInteger(goal) || goal < 1 || goal > 1000000) return toast('أدخل اسم الذكر وهدفًا صحيحًا.');
    entry = { ...existing, id: existing?.id || uid('counter'), name: name.slice(0, 120), goal, count: existing?.count || 0, total: existing?.total || 0, activityDates: existing?.activityDates || [], day: today(), createdAt: existing?.createdAt || timestamp, sourceShareId: share.id };
  } else {
    const verse = String(fields.verse || '').trim();
    const reference = String(fields.reference || '').trim();
    const text = String(fields.text || '').trim();
    if (!verse || !reference) return toast('أدخل المقطع ومرجعه قبل الحفظ.');
    entry = { ...existing, id: existing?.id || uid('reflection'), verse, reference, text, ayah: '', sourceShareId: share.id };
  }

  if (share.savedTo && share.savedTo !== destination && resources[share.savedTo]) {
    const previousResource = resources[share.savedTo];
    const previousItems = (state[previousResource] || []).filter(item => item.sourceShareId !== share.id);
    state[previousResource] = previousItems;
    save(previousResource, previousItems).catch(() => toast('تعذر إزالة النسخة السابقة من القسم.'));
  }

  const items = [...(state[resource] || [])];
  const existingIndex = items.findIndex(item => item.sourceShareId === share.id);
  if (existingIndex >= 0) items[existingIndex] = entry;
  else items.unshift(entry);
  state[resource] = items;
  save(resource, items).catch(() => toast('حُفظت النسخة على الجهاز، وستتم مزامنتها لاحقًا.'));

  const sharesList = (state['shares/items'] || []).map(item => item.id === share.id ? { ...item, savedTo: destination } : item);
  state['shares/items'] = sharesList;
  save('shares/items', sharesList).catch(() => toast('حُفظت الوجهة محليًا، وستتم مزامنتها لاحقًا.'));
  renderView();
  toast(`حُفظت نسخة في ${destinationLabels[destination]}.`);
}

async function deleteShare(shareId) {
  const response = await fetch(`/api/shares/${encodeURIComponent(shareId)}`, { method: 'DELETE' });
  if (!response.ok) return toast('تعذر حذف المشاركة.');
  const items = (state['shares/items'] || []).filter(item => item.id !== shareId);
  state['shares/items'] = items;
  save('shares/items', items).catch(() => {});
  renderView();
  toast('حُذفت المشاركة ومرفقاتها.');
}

function consumeShareResult() {
  const url = new URL(window.location.href);
  const shared = url.searchParams.has('shared');
  const error = url.searchParams.get('shareError');
  if (!shared && !error) return '';
  url.searchParams.delete('shared');
  url.searchParams.delete('shareError');
  history.replaceState(null, '', `${url.pathname}${url.search}${url.hash}`);
  if (shared) {
    app.route = 'shares';
    return 'تم حفظ المشاركة في مشاركاتي. اختر قسمًا لنسخة إضافية إن رغبت.';
  }
  const messages = {
    tooLarge: 'المشاركة أكبر من الحد المسموح.',
    tooManyFiles: 'يمكن مشاركة أربع مرفقات كحد أقصى في المرة الواحدة.',
    unsupported: 'تعذر حفظ نوع الملف المرسل.',
    empty: 'لم يصل محتوى قابل للحفظ.',
    saveFailed: 'تعذر حفظ المشاركة؛ تحقق من مساحة التخزين ثم أعد المحاولة.',
    storageFull: 'مساحة مرفقات وِرد ممتلئة؛ احذف بعض المشاركات أو صدّر نسخة احتياطية.',
  };
  return messages[error] || 'تعذر استلام المشاركة.';
}

async function init() {
  prepareGoogleDrive();
  window.addEventListener('wird:connection', event => updateConnectionLamp(event.detail?.status));
  window.addEventListener('wird:hadiths-loaded', () => {
    if (app.route === 'hadiths') renderView();
  });
  updateConnectionLamp(window.wirdConnectionStatus || 'checking');
  const data = await loadState();
  state = data || {};
  const shareMessage = consumeShareResult();
  const preferences = state['settings/preferences'] || {};
  const migration = {};
  if (!preferences.privateWorshipHomeMigrated) {
    migration.privateWorshipHomeMigrated = true;
    if (Array.isArray(preferences.homeSections) && !preferences.homeSections.includes('private-worship')) {
      migration.homeSections = [...preferences.homeSections, 'private-worship'];
    }
  }
  if (!preferences.dailyPlanHomeMigrated) {
    migration.dailyPlanHomeMigrated = true;
    if (Array.isArray(preferences.homeSections) && !preferences.homeSections.includes('daily-plan')) {
      migration.homeSections = [...(migration.homeSections || preferences.homeSections), 'daily-plan'];
    }
  }
  if (!preferences.quranFavoritesHomeMigrated) {
    migration.quranFavoritesHomeMigrated = true;
    if (Array.isArray(preferences.homeSections) && !preferences.homeSections.includes('quran-favorites')) {
      migration.homeSections = [...(migration.homeSections || preferences.homeSections), 'quran-favorites'];
    }
  }
  if (Object.keys(migration).length) savePreferences(migration);
  window.matchMedia('(prefers-color-scheme: light)').addEventListener?.('change', () => {
    if ((state['settings/preferences']?.theme || 'system') === 'system') setTheme('system');
  });
  startUsage({
    initialRecords: state['usage/records'],
    saveRecords: records => {
      state['usage/records'] = records;
      save('usage/records', records).catch(() => {});
    },
    initialRoute: app.route,
  });
  refreshPrivateStats();
  syncTheme();
  aiChat.initialize({
    getChats: () => Array.isArray(state['ai/chats']) ? state['ai/chats'] : [],
    saveChats: chats => {
      state['ai/chats'] = chats;
      save('ai/chats', chats).catch(() => toast('تعذر حفظ المحادثات على الخادم.'));
    },
    refresh: () => { if (['ai-assistant', 'settings'].includes(app.route)) renderView(); },
    toast,
  });
  renderView();
  home.loadThematicVerses().then(() => {
    if (app.route === 'home') renderView();
  });
  if (shareMessage) toast(shareMessage);

  document.addEventListener('click', handleClick);
  document.addEventListener('input', handleInput);
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'visible') {
      scanDueReminders();
      if (app.route === 'private-worship' || (privateDayRecord && Date.now() >= new Date(privateDaySession.endAt).getTime())) refreshPrivateWorship();
    }
  });
  (state['notifications/reminders'] || []).forEach(reminder => setupReminderTimer(reminder));
  document.addEventListener('change', event => {
    if (event.target?.matches('[data-daily-plan-date]')) {
      app.dailyPlanDate = event.target.value || localDateKey();
      renderView();
      return;
    }
    if (event.target?.matches('[data-task-status]')) {
      const plan = state['daily-plan/plan'] || emptyDailyPlan();
      persist('daily-plan/plan', setTaskStatus(plan, event.target.dataset.taskStatus, event.target.value, app.dailyPlanDate));
      recordUsageAction('daily-plan-status');
      return;
    }
    if (event.target?.matches('[data-share-destination]')) {
      const card = event.target.closest('[data-share-card]');
      const share = findItemById(state['shares/items'] || [], event.target.dataset.shareDestination);
      const editor = card?.querySelector('.share-destination-fields');
      if (share && editor) editor.innerHTML = shares.renderDestinationFields(share, event.target.value);
    }
    if (event.target?.id === 'profilePhotoInput') handleProfilePhoto(event);
    if (event.target?.matches('[data-pref="haptics"]')) {
      savePreferences({ haptics: event.target.checked });
      toast(event.target.checked ? 'تم تفعيل الاهتزازات' : 'تم إيقاف الاهتزازات');
    }
    if (event.target?.matches('[data-pref="theme"]')) {
      const theme = event.target.value;
      savePreferences({ theme });
      recordUsageTheme(theme);
      setTheme(theme);
    }
    if (event.target?.matches('[data-pref="homeSort"]')) {
      savePreferences({ homeSort: event.target.value });
      if (app.route === 'home') renderView();
      if (app.route === 'settings') renderView();
    }
    if (event.target?.matches('[data-pref="favoriteVerseLayout"]')) {
      savePreferences({ favoriteVerseLayout: event.target.value === 'list' ? 'list' : 'grid' });
      if (app.route === 'quran-favorites') renderView();
    }
    if (event.target?.matches('[data-home-section]')) {
      const selected = $$('[data-home-section]:checked').map(input => input.dataset.homeSection);
      savePreferences({ homeSections: selected });
      if (app.route === 'home') renderView();
    }
  });
  document.addEventListener('pointerdown', handlePointerDown);
  document.addEventListener('pointerup', handlePointerUp);
  document.addEventListener('pointercancel', handlePointerUp);
  document.addEventListener('contextmenu', event => {
    const holder = event.target.closest('[data-hold-type]');
    if (holder) {
      event.preventDefault();
      openContextMenu(holder.dataset.holdType, holder.dataset.holdId);
    }
  });
  scanDueReminders();
  setInterval(scanDueReminders, 30000);
  setInterval(updatePrivateTimers, 1000);
  setInterval(() => {
    if (privateDayRecord && Date.now() >= new Date(privateDaySession.endAt).getTime()) refreshPrivateWorship();
  }, 30000);
  document.addEventListener('click', event => {
    const closeButton = event.target.closest('[data-close-dialog]');
    if (closeButton) closeDialog();
  });
  document.addEventListener('click', event => {
    const dialog = document.getElementById('actionDialog');
    if (dialog && event.target === dialog) closeDialog();
  });
}

document.addEventListener('DOMContentLoaded', init);
