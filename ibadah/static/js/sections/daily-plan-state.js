export const taskStatuses = ["done", "partial", "missed", "always"];
export const dailyPeriods = ["morning", "work", "after-work", "evening", "night", "end-day", "custom"];
export const weekdays = [
  [0, "الأحد"], [1, "الإثنين"], [2, "الثلاثاء"], [3, "الأربعاء"], [4, "الخميس"], [5, "الجمعة"], [6, "السبت"],
];

export function localDateKey(date = new Date()) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

export function emptyDailyPlan() {
  return { tasks: [], days: {} };
}

export function isTaskScheduledForDate(task, day) {
  const scheduledDays = task?.weekdays;
  if (!Array.isArray(scheduledDays) || !scheduledDays.length) return true;
  const [year, month, date] = String(day).split("-").map(Number);
  const weekday = new Date(year, month - 1, date).getDay();
  return scheduledDays.includes(weekday);
}

export function tasksForDate(planValue, day) {
  const tasks = Array.isArray(planValue?.tasks) ? planValue.tasks : [];
  return tasks.filter(task => isTaskScheduledForDate(task, day));
}

export function taskStatusForDate(task, plan, day) {
  if (!isTaskScheduledForDate(task, day)) return "not-scheduled";
  if (task?.alwaysDone && (!task.alwaysDoneSince || day >= task.alwaysDoneSince)) return "always";
  return plan?.days?.[day]?.statuses?.[task?.id] || "pending";
}

export function setTaskStatus(planValue, taskId, status, day) {
  if (![...taskStatuses, "pending"].includes(status)) throw new TypeError("Unknown daily task status");
  const plan = {
    ...(planValue && typeof planValue === "object" ? planValue : emptyDailyPlan()),
    tasks: [...(Array.isArray(planValue?.tasks) ? planValue.tasks : [])],
    days: { ...(planValue?.days && typeof planValue.days === "object" ? planValue.days : {}) },
  };
  const index = plan.tasks.findIndex(task => task.id === taskId);
  if (index < 0) return plan;

  const task = {
    ...plan.tasks[index],
    alwaysDone: status === "always",
    alwaysDoneSince: status === "always" ? (plan.tasks[index].alwaysDone ? plan.tasks[index].alwaysDoneSince || day : day) : "",
  };
  plan.tasks[index] = task;
  const dayRecord = { ...(plan.days[day] || {}), statuses: { ...(plan.days[day]?.statuses || {}) } };
  if (status === "always" || status === "pending") delete dayRecord.statuses[taskId];
  else dayRecord.statuses[taskId] = status;
  dayRecord.updatedAt = new Date().toISOString();
  plan.days[day] = dayRecord;
  return plan;
}

export function summarizeDailyPlan(planValue, day) {
  const plan = planValue && typeof planValue === "object" ? planValue : emptyDailyPlan();
  const tasks = tasksForDate(plan, day);
  const summary = { total: tasks.length, done: 0, partial: 0, missed: 0, pending: 0, categories: {} };
  for (const task of tasks) {
    const status = taskStatusForDate(task, plan, day);
    if (status === "always" || status === "done") summary.done += 1;
    else if (status === "partial") summary.partial += 1;
    else if (status === "missed") summary.missed += 1;
    else summary.pending += 1;
    if (status === "always" || status === "done") {
      const category = task.category || "personal";
      summary.categories[category] = (summary.categories[category] || 0) + 1;
    }
  }
  return summary;
}

export function dailyPlanAchievementMetrics(planValue, todayKey = localDateKey()) {
  const plan = planValue && typeof planValue === "object" ? planValue : emptyDailyPlan();
  const dayKeys = new Set(Object.keys(plan.days || {}));
  for (const task of plan.tasks || []) {
    if (!task.alwaysDone) continue;
    const [year, month, day] = (task.alwaysDoneSince || todayKey).split("-").map(Number);
    const [lastYear, lastMonth, lastDay] = todayKey.split("-").map(Number);
    const current = new Date(year, month - 1, day);
    const last = new Date(lastYear, lastMonth - 1, lastDay);
    while (current <= last) {
      dayKeys.add(localDateKey(current));
      current.setDate(current.getDate() + 1);
    }
  }
  const completedDays = new Set();
  const categories = new Set();
  let completedTasks = 0;
  for (const day of dayKeys) {
    const record = plan.days?.[day] || {};
    const statuses = record?.statuses || {};
    let completed = 0;
    for (const task of plan.tasks || []) {
      if (!isTaskScheduledForDate(task, day)) continue;
      const permanentForDay = task.alwaysDone && (!task.alwaysDoneSince || day >= task.alwaysDoneSince);
      if (permanentForDay || statuses[task.id] === "done") {
        completed += 1;
        categories.add(task.category || "personal");
      }
    }
    if (completed) completedDays.add(day);
    completedTasks += completed;
  }
  return { completedDays, completedTasks, categories };
}
