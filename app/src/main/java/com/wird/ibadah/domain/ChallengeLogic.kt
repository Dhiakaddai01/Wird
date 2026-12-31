package com.wird.ibadah.domain

import com.wird.ibadah.model.ChallengeItem
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class ChallengeTemplate(
    val id: String,
    val title: String,
    val category: String,
    val frequency: String,
    val duration: Int,
    val targetPerPeriod: Int,
    val subtitle: String
)

data class ChallengeDayDot(
    val dateKey: String,
    val label: String,
    val done: Boolean,
    val isToday: Boolean
)

data class ChallengeProgress(
    val doneCount: Int,
    val goalCount: Int,
    val fraction: Float,
    val doneToday: Boolean,
    val todayCount: Int,
    val targetPerPeriod: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val weekDone: Int,
    val lastSevenDays: List<ChallengeDayDot>,
    val isCompleted: Boolean
)

object ChallengeLogic {
    val categoryLabels: Map<String, String> = linkedMapOf(
        "quran" to "قرآن",
        "dhikr" to "ذكر",
        "dua" to "دعاء",
        "prayer" to "صلاة",
        "charity" to "صدقة",
        "character" to "أخلاق"
    )

    val frequencyLabels: Map<String, String> = linkedMapOf(
        "daily" to "يومي",
        "weekly" to "أسبوعي",
        "count" to "هدف بالعدد"
    )

    val templates: List<ChallengeTemplate> = listOf(
        ChallengeTemplate(
            id = "tpl-quran-two-pages",
            title = "قراءة صفحتين من القرآن يومياً",
            category = "quran",
            frequency = "daily",
            duration = 30,
            targetPerPeriod = 1,
            subtitle = "ورد قرآني يسير وثابت يجدد القلب كل يوم"
        ),
        ChallengeTemplate(
            id = "tpl-adhkar-morning-evening",
            title = "أذكار الصباح والمساء",
            category = "dhikr",
            frequency = "daily",
            duration = 30,
            targetPerPeriod = 2,
            subtitle = "حفظ للقلب والروح مرتين في اليوم"
        ),
        ChallengeTemplate(
            id = "tpl-istighfar-100",
            title = "الاستغفار ١٠٠ مرة يومياً",
            category = "dhikr",
            frequency = "daily",
            duration = 21,
            targetPerPeriod = 1,
            subtitle = "مفتاح الطمأنينة والفرج والبركة"
        ),
        ChallengeTemplate(
            id = "tpl-duha-prayer",
            title = "صلاة الضحى ركعتين",
            category = "prayer",
            frequency = "daily",
            duration = 30,
            targetPerPeriod = 1,
            subtitle = "صدقة عن كل مفصل في بداية اليوم"
        ),
        ChallengeTemplate(
            id = "tpl-weekly-charity",
            title = "صدقة أو معروف أسبوعي",
            category = "charity",
            frequency = "weekly",
            duration = 8,
            targetPerPeriod = 1,
            subtitle = "عطية خفية أو كلمة طيبة كل أسبوع"
        ),
        ChallengeTemplate(
            id = "tpl-surah-kahf",
            title = "قراءة سورة الكهف يوم الجمعة",
            category = "quran",
            frequency = "weekly",
            duration = 12,
            targetPerPeriod = 1,
            subtitle = "نور بين الجمعتين وموعد أسبوعي مبارك"
        ),
        ChallengeTemplate(
            id = "tpl-dua-parents",
            title = "دعاء للوالدين والأهل",
            category = "dua",
            frequency = "daily",
            duration = 30,
            targetPerPeriod = 1,
            subtitle = "برٌّ مستمر وأثر لا ينقطع"
        ),
        ChallengeTemplate(
            id = "tpl-calm-speech",
            title = "حفظ اللسان وتجنب الغيبة",
            category = "character",
            frequency = "daily",
            duration = 14,
            targetPerPeriod = 1,
            subtitle = "تزكية للنفس وعافية في العلاقات"
        )
    )

    private fun shortArabicDay(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.SATURDAY -> "س"
        DayOfWeek.SUNDAY -> "ح"
        DayOfWeek.MONDAY -> "ن"
        DayOfWeek.TUESDAY -> "ث"
        DayOfWeek.WEDNESDAY -> "ر"
        DayOfWeek.THURSDAY -> "خ"
        DayOfWeek.FRIDAY -> "ج"
    }

    fun countForDay(item: ChallengeItem, dateKey: String): Int {
        return item.dates.count { it == dateKey }
    }

    fun uniqueDates(item: ChallengeItem): Set<String> = item.dates.toSet()

    fun currentStreak(dates: Set<String>, today: LocalDate): Int {
        if (dates.isEmpty()) return 0
        var cursor = if (today.toString() in dates) today else today.minusDays(1)
        var streak = 0
        while (cursor.toString() in dates && streak < 3650) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun bestStreak(dates: Set<String>): Int {
        val sorted = dates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.sorted()
        if (sorted.isEmpty()) return 0
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] == sorted[i - 1].plusDays(1)) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }
        return best
    }

    fun computeProgress(item: ChallengeItem, todayKey: String = ArabicFormatting.todayKey()): ChallengeProgress {
        val today = runCatching { LocalDate.parse(todayKey) }.getOrElse { LocalDate.now() }
        val unique = uniqueDates(item)
        val todayStr = today.toString()
        val goal = item.duration.coerceAtLeast(1)
        val perPeriod = item.targetPerPeriod.coerceAtLeast(1)

        val todayCount = countForDay(item, todayStr)
        val doneToday = when (item.frequency) {
            "weekly" -> {
                val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
                val weekHits = item.dates.count { d ->
                    val ld = runCatching { LocalDate.parse(d) }.getOrNull()
                    ld != null && !ld.isBefore(weekStart) && !ld.isAfter(today)
                }
                weekHits >= perPeriod
            }
            "count" -> todayCount > 0
            else -> todayCount >= perPeriod
        }

        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
        val weekDone = item.dates.count { d ->
            val ld = runCatching { LocalDate.parse(d) }.getOrNull()
            ld != null && !ld.isBefore(weekStart) && !ld.isAfter(today)
        }

        val doneCount = when (item.frequency) {
            "count" -> item.dates.size
            "weekly" -> {
                // Count distinct weeks that met at least 1 recorded completion (or targetPerPeriod)
                val byWeek = item.dates.mapNotNull { d ->
                    runCatching { LocalDate.parse(d) }.getOrNull()?.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
                }.groupingBy { it }.eachCount()
                byWeek.count { it.value >= perPeriod }
            }
            else -> {
                // For daily challenges: count days meeting targetPerPeriod (or unique dates if targetPerPeriod == 1)
                if (perPeriod <= 1) unique.size
                else item.dates.groupingBy { it }.eachCount().count { it.value >= perPeriod }
            }
        }

        val lastSeven = (6 downTo 0).map { offset ->
            val day = today.minusDays(offset.toLong())
            val key = day.toString()
            val hits = countForDay(item, key)
            val isDayDone = if (item.frequency == "daily" && perPeriod > 1) hits >= perPeriod else hits > 0
            ChallengeDayDot(
                dateKey = key,
                label = shortArabicDay(day.dayOfWeek),
                done = isDayDone,
                isToday = offset == 0
            )
        }

        val streak = if (item.frequency == "weekly") {
            val completedWeeks = item.dates.mapNotNull { d ->
                runCatching { LocalDate.parse(d) }.getOrNull()?.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
            }.groupingBy { it }.eachCount().filter { it.value >= perPeriod }.keys
            var wCursor = weekStart
            if (wCursor !in completedWeeks) wCursor = wCursor.minusWeeks(1)
            var s = 0
            while (wCursor in completedWeeks && s < 520) {
                s++
                wCursor = wCursor.minusWeeks(1)
            }
            s
        } else {
            currentStreak(unique, today)
        }

        val fraction = (doneCount.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
        return ChallengeProgress(
            doneCount = doneCount,
            goalCount = goal,
            fraction = fraction,
            doneToday = doneToday,
            todayCount = todayCount,
            targetPerPeriod = perPeriod,
            currentStreak = streak,
            bestStreak = bestStreak(unique),
            weekDone = weekDone,
            lastSevenDays = lastSeven,
            isCompleted = doneCount >= goal
        )
    }
}
