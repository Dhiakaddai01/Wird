package com.wird.ibadah.domain

import com.wird.ibadah.model.AchievementItem
import com.wird.ibadah.model.AppState
import java.time.Instant
import java.time.ZoneId

object AchievementEngine {
    val categoryOrder = listOf(
        Triple("worship", "العبادة وقراءة الدعاء", "heart-handshake"),
        Triple("life", "الحياة اليومية", "sun"),
        Triple("consistency", "المواظبة", "calendar-check"),
        Triple("dhikr", "الذكر", "circle-dot"),
        Triple("app", "خطوات في وِرد", "sparkles")
    )

    fun generateAchievements(state: AppState): List<AchievementItem> {
        val counters = state.dhikrCounters
        val challenges = state.challenges
        val notes = state.ideaNotes
        val duas = state.duaItems
        val readings = state.duaReadings
        val nightSessions = state.nightSessions
        val planMetrics = DailyPlanLogic.achievementMetrics(state.dailyPlan)

        val totalDhikr = counters.sumOf { it.total.coerceAtLeast(0) }
        val readingDays = readings.mapNotNull { it.day.ifBlank { null } }.toSet()
        val completedNightSessions = nightSessions.filter { session ->
            session.status == "ended" && session.endReason == "fajr" &&
                session.activities.any { it.type == "qiyam" && it.witrDone }
        }
        val nightDays = completedNightSessions.mapNotNull { session ->
            session.nightDate.ifBlank {
                runCatching {
                    Instant.parse(session.startedAt).atZone(ZoneId.systemDefault()).toLocalDate().toString()
                }.getOrNull()
            }
        }.toSet()

        val activeDays = (
            counters.flatMap { it.activityDates } +
                challenges.flatMap { it.dates } +
                readingDays +
                nightDays +
                planMetrics.completedDays
            ).toSet().size

        fun catDone(category: String) = category in planMetrics.categories

        return listOf(
            AchievementItem("first", "بداية الذكر", "سجّل ٣٣ تسبيحة", totalDhikr >= 33, "dhikr", "سهل"),
            AchievementItem("hundred", "مئة ذكر", "اجمع ١٠٠ تسبيحة", totalDhikr >= 100, "dhikr", "سهل"),
            AchievementItem("thousand", "ألف ذكر", "اجمع ١٠٠٠ تسبيحة", totalDhikr >= 1000, "dhikr", "صعب"),
            AchievementItem("challenge", "خطوة التزام", "أكمل يومًا في أحد التحديات", challenges.any { it.dates.isNotEmpty() }, "app", "سهل"),
            AchievementItem("three-days", "ثلاثة أيام حاضرة", "نشاط في ثلاثة أيام مختلفة", activeDays >= 3, "consistency", "متوسط"),
            AchievementItem("week", "عادة تنمو", "نشاط في سبعة أيام مختلفة", activeDays >= 7, "consistency", "متوسط"),
            AchievementItem("month", "شهر من الخطوات", "نشاط في ثلاثين يومًا مختلفًا", activeDays >= 30, "consistency", "صعب"),
            AchievementItem("writer", "أثر مكتوب", "احفظ أول مسودة", notes.isNotEmpty(), "app", "سهل"),
            AchievementItem("dua-reader", "قارئ الدعاء", "سجّل قراءة دعاء", readings.isNotEmpty(), "worship", "سهل"),
            AchievementItem("dua-three-days", "ورد الدعاء", "اقرأ دعاءً في ثلاثة أيام", readingDays.size >= 3, "worship", "متوسط"),
            AchievementItem("dua-week", "مواظبة الدعاء", "اقرأ دعاءً في سبعة أيام", readingDays.size >= 7, "worship", "صعب"),
            AchievementItem("important-dua", "دعاء قريب", "ميّز دعاءً لمتابعته", duas.any { it.important }, "worship", "سهل"),
            AchievementItem("night-session", "قيام الليل", "سجّل الوتر وأتم جلسة ليلية حتى الفجر", completedNightSessions.isNotEmpty(), "worship", "متوسط"),
            AchievementItem("night-three", "ثلاث ليالٍ", "أكمل جلسات العبادة في ثلاثة أيام", nightDays.size >= 3, "worship", "متوسط"),
            AchievementItem("night-week", "مواظبة ليلية", "أكمل جلسات العبادة في سبعة أيام", nightDays.size >= 7, "worship", "صعب"),
            AchievementItem("plan-first", "أول يوم مخطط", "أكمل مهمة من خطتك اليومية", planMetrics.completedTasks >= 1, "life", "سهل"),
            AchievementItem("plan-three-days", "خطة تثبت", "أكمل مهامًا في ثلاثة أيام", planMetrics.completedDays.size >= 3, "life", "متوسط"),
            AchievementItem("plan-week", "أسبوع متوازن", "أكمل مهامًا في سبعة أيام", planMetrics.completedDays.size >= 7, "life", "صعب"),
            AchievementItem("health-step", "عناية بالنفس", "أكمل مهمة صحية من خطتك", catDone("health"), "life", "متوسط"),
            AchievementItem("family-step", "صلة واهتمام", "أكمل مهمة أسرية من خطتك", catDone("family"), "life", "متوسط"),
            AchievementItem("learning-step", "طالب معرفة", "أكمل مهمة تعلم من خطتك", catDone("learning"), "life", "متوسط"),
            AchievementItem("work-step", "وفاء بالعمل", "أكمل مهمة عمل من خطتك", catDone("work"), "life", "متوسط"),
            AchievementItem("worship-step", "قربة مقصودة", "أكمل مهمة عبادة من خطتك", catDone("worship"), "life", "متوسط"),
            AchievementItem("personal-step", "وعد للنفس", "أكمل مهمة شخصية من خطتك", catDone("personal"), "life", "متوسط"),
            AchievementItem("daily-plan-builder", "صانع يومه", "أضف ثلاث مهام إلى خطتك", state.dailyPlan.tasks.size >= 3, "life", "سهل")
        )
    }
}
