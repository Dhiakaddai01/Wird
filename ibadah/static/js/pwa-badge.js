import { localDateKey, taskStatusForDate, tasksForDate } from './sections/daily-plan-state.js';

export function countIncompleteDailyTasks(plan, day = localDateKey()) {
  return tasksForDate(plan, day).filter(task => !['done', 'always'].includes(taskStatusForDate(task, plan, day))).length;
}

export async function updatePwaBadge(plan, badgeApi = globalThis.navigator, day = localDateKey()) {
  const count = countIncompleteDailyTasks(plan, day);
  try {
    if (count > 0 && typeof badgeApi?.setAppBadge === 'function') {
      await badgeApi.setAppBadge(count);
      return count;
    }
    if (count === 0 && typeof badgeApi?.clearAppBadge === 'function') {
      await badgeApi.clearAppBadge();
    }
  } catch {}
  return count;
}