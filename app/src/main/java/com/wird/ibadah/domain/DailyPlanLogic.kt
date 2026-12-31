package com.wird.ibadah.domain

import com.wird.ibadah.model.DailyDayRecord
import com.wird.ibadah.model.DailyPlan
import com.wird.ibadah.model.DailyTask
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

data class DailyPlanSummary(
    val total: Int,
    val done: Int,
    val partial: Int,
    val missed: Int,
    val pending: Int,
    val categories: Map<String, Int>
)

data class DailyPlanAchievementMetrics(
    val completedDays: Set<String>,
    val completedTasks: Int,
    val categories: Set<String>
)

object DailyPlanLogic {
    val taskStatuses = listOf("done", "partial", "missed", "always")
    val dailyPeriods = listOf("morning", "work", "after-work", "evening", "night", "end-day", "custom")

    // JS Day index: Sunday = 0 .. Saturday = 6
    val weekdays = listOf(
        0 to "الأحد",
        1 to "الإثنين",
        2 to "الثلاثاء",
        3 to "الأربعاء",
        4 to "الخميس",
        5 to "الجمعة",
        6 to "السبت"
    )

    val categoryLabels = mapOf(
        "worship" to "عبادة",
        "work" to "عمل",
        "family" to "أسرة",
        "health" to "صحة",
        "learning" to "تعلم",
        "personal" to "شخصي"
    )

    val statusLabels = mapOf(
        "pending" to "لم أحدد بعد",
        "done" to "تم",
        "partial" to "تم جزئيًا",
        "missed" to "لم يتم",
        "always" to "مكتمل دائمًا"
    )

    val periodLabels = mapOf(
        "morning" to "الصباح",
        "work" to "العمل",
        "after-work" to "بعد العمل",
        "evening" to "المساء",
        "night" to "الليل",
        "end-day" to "نهاية اليوم",
        "custom" to "مهام أخرى"
    )

    fun jsWeekday(date: LocalDate): Int = when (date.dayOfWeek) {
        DayOfWeek.SUNDAY -> 0
        DayOfWeek.MONDAY -> 1
        DayOfWeek.TUESDAY -> 2
        DayOfWeek.WEDNESDAY -> 3
        DayOfWeek.THURSDAY -> 4
        DayOfWeek.FRIDAY -> 5
        DayOfWeek.SATURDAY -> 6
    }

    fun isTaskScheduledForDate(task: DailyTask, day: String): Boolean {
        if (task.weekdays.isEmpty()) return true
        return try {
            val weekday = jsWeekday(LocalDate.parse(day))
            task.weekdays.contains(weekday)
        } catch (_: Exception) {
            true
        }
    }

    fun tasksForDate(plan: DailyPlan, day: String): List<DailyTask> {
        return plan.tasks.filter { isTaskScheduledForDate(it, day) }
    }

    fun taskStatusForDate(task: DailyTask, plan: DailyPlan, day: String): String {
        if (!isTaskScheduledForDate(task, day)) return "not-scheduled"
        if (task.alwaysDone && (task.alwaysDoneSince.isBlank() || day >= task.alwaysDoneSince)) return "always"
        return plan.days[day]?.statuses?.get(task.id) ?: "pending"
    }

    fun setTaskStatus(plan: DailyPlan, taskId: String, status: String, day: String): DailyPlan {
        require(status in taskStatuses || status == "pending") { "Unknown daily task status: $status" }
        val index = plan.tasks.indexOfFirst { it.id == taskId }
        if (index < 0) return plan

        val existing = plan.tasks[index]
        val updatedTask = existing.copy(
            alwaysDone = status == "always",
            alwaysDoneSince = if (status == "always") {
                if (existing.alwaysDone && existing.alwaysDoneSince.isNotBlank()) existing.alwaysDoneSince else day
            } else ""
        )
        val updatedTasks = plan.tasks.toMutableList().apply { this[index] = updatedTask }

        val existingDay = plan.days[day] ?: DailyDayRecord()
        val updatedStatuses = existingDay.statuses.toMutableMap()
        if (status == "always" || status == "pending") {
            updatedStatuses.remove(taskId)
        } else {
            updatedStatuses[taskId] = status
        }
        val updatedDays = plan.days.toMutableMap().apply {
            this[day] = existingDay.copy(
                statuses = updatedStatuses,
                updatedAt = Instant.now().toString()
            )
        }
        return plan.copy(tasks = updatedTasks, days = updatedDays)
    }

    fun summarizeDailyPlan(plan: DailyPlan, day: String): DailyPlanSummary {
        val tasks = tasksForDate(plan, day)
        var done = 0
        var partial = 0
        var missed = 0
        var pending = 0
        val categories = mutableMapOf<String, Int>()
        for (task in tasks) {
            when (taskStatusForDate(task, plan, day)) {
                "always", "done" -> {
                    done += 1
                    val cat = task.category.ifBlank { "personal" }
                    categories[cat] = (categories[cat] ?: 0) + 1
                }
                "partial" -> partial += 1
                "missed" -> missed += 1
                else -> pending += 1
            }
        }
        return DailyPlanSummary(tasks.size, done, partial, missed, pending, categories)
    }

    fun achievementMetrics(plan: DailyPlan, todayKey: String = ArabicFormatting.todayKey()): DailyPlanAchievementMetrics {
        val dayKeys = plan.days.keys.toMutableSet()
        val lastDate = runCatching { LocalDate.parse(todayKey) }.getOrElse { LocalDate.now() }
        for (task in plan.tasks) {
            if (!task.alwaysDone) continue
            var current = runCatching { LocalDate.parse(task.alwaysDoneSince.ifBlank { todayKey }) }.getOrDefault(lastDate)
            var guard = 0
            while (!current.isAfter(lastDate) && guard < 1000) {
                dayKeys.add(current.toString())
                current = current.plusDays(1)
                guard++
            }
        }
        val completedDays = mutableSetOf<String>()
        val categories = mutableSetOf<String>()
        var completedTasks = 0
        for (day in dayKeys) {
            val statuses = plan.days[day]?.statuses.orEmpty()
            var completed = 0
            for (task in plan.tasks) {
                if (!isTaskScheduledForDate(task, day)) continue
                val permanent = task.alwaysDone && (task.alwaysDoneSince.isBlank() || day >= task.alwaysDoneSince)
                if (permanent || statuses[task.id] == "done") {
                    completed++
                    categories.add(task.category.ifBlank { "personal" })
                }
            }
            if (completed > 0) completedDays.add(day)
            completedTasks += completed
        }
        return DailyPlanAchievementMetrics(completedDays, completedTasks, categories)
    }
}
