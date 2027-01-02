package com.wird.ibadah.domain

import com.wird.ibadah.model.ChallengeItem
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

data class ChallengeTemplate(
    val id: String,
    val title: String,
    val category: String,
    val frequency: String,
    val duration: Int,
    val targetPerPeriod: Int,
    val subtitle: String,
    val scheduledDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
    val note: String = "",
    val titleEn: String = "",
    val subtitleEn: String = "",
    val noteEn: String = ""
)

data class ChallengeDayDot(
    val dateKey: String,
    val label: String,
    val done: Boolean,
    val isToday: Boolean,
    val isGrace: Boolean = false,
    val isScheduled: Boolean = true
)

data class ChallengeProgress(
    val doneCount: Int,
    val goalCount: Int,
    val fraction: Float,
    val doneToday: Boolean,
    val graceToday: Boolean,
    val isDueToday: Boolean,
    val todayCount: Int,
    val targetPerPeriod: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val consistencyPercent: Int,
    val graceCount: Int,
    val remainingDays: Int?,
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
        "fasting" to "صيام",
        "character" to "أخلاق"
    )

    val categoryLabelsEn: Map<String, String> = linkedMapOf(
        "quran" to "Quran",
        "dhikr" to "Dhikr",
        "dua" to "Dua",
        "prayer" to "Prayer",
        "charity" to "Charity",
        "fasting" to "Fasting",
        "character" to "Character"
    )

    val frequencyLabels: Map<String, String> = linkedMapOf(
        "daily" to "يومي / مجدول",
        "weekly" to "أسبوعي",
        "count" to "هدف بالعدد"
    )

    val frequencyLabelsEn: Map<String, String> = linkedMapOf(
        "daily" to "Daily / Scheduled",
        "weekly" to "Weekly",
        "count" to "Count Goal"
    )

    /** Saturday-first Arabic weekday labels mapped to ISO DayOfWeek values (1=Mon .. 7=Sun). */
    val weekdayOptions: List<Pair<Int, String>> = listOf(
        6 to "السبت",
        7 to "الأحد",
        1 to "الاثنين",
        2 to "الثلاثاء",
        3 to "الأربعاء",
        4 to "الخميس",
        5 to "الجمعة"
    )

    val weekdayOptionsEn: List<Pair<Int, String>> = listOf(
        6 to "Sat",
        7 to "Sun",
        1 to "Mon",
        2 to "Tue",
        3 to "Wed",
        4 to "Thu",
        5 to "Fri"
    )

    fun categoryLabel(key: String, lang: String = "ar"): String =
        if (lang == "en") (categoryLabelsEn[key] ?: categoryLabels[key] ?: key)
        else (categoryLabels[key] ?: key)

    fun frequencyLabel(key: String, lang: String = "ar"): String =
        if (lang == "en") (frequencyLabelsEn[key] ?: frequencyLabels[key] ?: key)
        else (frequencyLabels[key] ?: key)

    fun weekdays(lang: String = "ar"): List<Pair<Int, String>> =
        if (lang == "en") weekdayOptionsEn else weekdayOptions

    val templates: List<ChallengeTemplate> = listOf(
        ChallengeTemplate(
            id = "tpl-quran-two-pages",
            title = "قراءة صفحتين من القرآن يومياً",
            category = "quran",
            frequency = "daily",
            duration = 30,
            targetPerPeriod = 1,
            subtitle = "ورد قرآني يسير وثابت يجدد القلب كل يوم",
            note = "بعد صلاة الفجر أو قبل النوم مباشرة",
            titleEn = "Read 2 Quran pages daily",
            subtitleEn = "A gentle, steady daily portion that renews the heart",
            noteEn = "After Fajr prayer or right before sleep"
        ),
        ChallengeTemplate(
            id = "tpl-adhkar-morning-evening",
            title = "أذكار الصباح والمساء",
            category = "dhikr",
            frequency = "daily",
            duration = 30,
            targetPerPeriod = 2,
            subtitle = "حفظ للقلب والروح مرتين في اليوم",
            note = "مرة بعد الفجر ومرة بعد العصر",
            titleEn = "Morning & evening adhkar",
            subtitleEn = "Protection and peace for the heart twice a day",
            noteEn = "Once after Fajr and once after Asr"
        ),
        ChallengeTemplate(
            id = "tpl-fasting-mon-thu",
            title = "صيام الاثنين والخميس",
            category = "fasting",
            frequency = "daily",
            duration = 16,
            targetPerPeriod = 1,
            subtitle = "سنة نبوية مجدولة ليومي الاثنين والخميس فقط",
            scheduledDays = listOf(1, 4),
            note = "أيام تُعرض فيها الأعمال على الله",
            titleEn = "Fast Mondays & Thursdays",
            subtitleEn = "Prophetic Sunnah scheduled for Mon & Thu only",
            noteEn = "Days on which deeds are presented to Allah"
        ),
        ChallengeTemplate(
            id = "tpl-istighfar-100",
            title = "الاستغفار ١٠٠ مرة يومياً",
            category = "dhikr",
            frequency = "daily",
            duration = 21,
            targetPerPeriod = 1,
            subtitle = "مفتاح الطمأنينة والفرج والبركة",
            note = "أثناء المشي أو الانتظار",
            titleEn = "Seek forgiveness (Istighfar) 100 times",
            subtitleEn = "A key to serenity, relief, and blessing",
            noteEn = "While walking or waiting"
        ),
        ChallengeTemplate(
            id = "tpl-duha-prayer",
            title = "صلاة الضحى ركعتين",
            category = "prayer",
            frequency = "daily",
            duration = 30,
            targetPerPeriod = 1,
            subtitle = "صدقة عن كل مفصل في بداية اليوم",
            note = "من بعد الشروق بربع ساعة حتى قبل الظهر",
            titleEn = "Pray 2 rak'ahs of Duha",
            subtitleEn = "Charity for every joint at the start of your day",
            noteEn = "15 min after sunrise until before Dhuhr"
        ),
        ChallengeTemplate(
            id = "tpl-surah-kahf",
            title = "قراءة سورة الكهف يوم الجمعة",
            category = "quran",
            frequency = "daily",
            duration = 12,
            targetPerPeriod = 1,
            subtitle = "مجدول تلقائياً ليوم الجمعة فقط",
            scheduledDays = listOf(5),
            note = "نور بين الجمعتين",
            titleEn = "Read Surah Al-Kahf on Friday",
            subtitleEn = "Automatically scheduled for Fridays only",
            noteEn = "A light between the two Fridays"
        ),
        ChallengeTemplate(
            id = "tpl-qiyam-2",
            title = "قيام الليل بركعتين خفيفتين",
            category = "prayer",
            frequency = "daily",
            duration = 21,
            targetPerPeriod = 1,
            subtitle = "بداية واقعية للثبات على قيام الليل قبل الوتر",
            note = "لو قبل الفجر بعشر دقائق",
            titleEn = "2 light rak'ahs of night prayer",
            subtitleEn = "A realistic way to build consistency before Witr",
            noteEn = "Even 10 minutes before Fajr"
        ),
        ChallengeTemplate(
            id = "tpl-weekly-charity",
            title = "صدقة أو معروف أسبوعي",
            category = "charity",
            frequency = "weekly",
            duration = 8,
            targetPerPeriod = 1,
            subtitle = "عطية خفية أو كلمة طيبة أو تفريج كربة كل أسبوع",
            note = "المداومة أهم من الكثرة",
            titleEn = "Weekly charity or act of kindness",
            subtitleEn = "A hidden gift, kind word, or easing someone's burden",
            noteEn = "Consistency matters more than size"
        ),
        ChallengeTemplate(
            id = "tpl-dua-parents",
            title = "دعاء للوالدين والأهل",
            category = "dua",
            frequency = "daily",
            duration = 30,
            targetPerPeriod = 1,
            subtitle = "برٌّ مستمر وأثر لا ينقطع",
            note = "في السجود أو بعد الصلاة",
            titleEn = "Make dua for parents & family",
            subtitleEn = "Ongoing kindness and lasting reward",
            noteEn = "In sujud or right after prayer"
        ),
        ChallengeTemplate(
            id = "tpl-calm-speech",
            title = "حفظ اللسان وتجنب الغيبة",
            category = "character",
            frequency = "daily",
            duration = 14,
            targetPerPeriod = 1,
            subtitle = "تزكية للنفس وعافية في العلاقات",
            note = "الكلمة الطيبة صدقة",
            titleEn = "Guard the tongue & avoid backbiting",
            subtitleEn = "Self-purification and healthier relationships",
            noteEn = "A good word is charity"
        ),
        ChallengeTemplate(
            id = "tpl-charity-count",
            title = "إنجاز ١٠ صدقات أو أعمال خير",
            category = "charity",
            frequency = "count",
            duration = 10,
            targetPerPeriod = 1,
            subtitle = "هدف بالعدد مفتوح المدة حسب استطاعتك",
            note = "سجّل كل عمل خير فور إتمامه",
            titleEn = "Complete 10 acts of charity or good",
            subtitleEn = "Open-ended count goal at your own pace",
            noteEn = "Log each good deed as you finish it"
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

    fun shortDayLabel(dayOfWeek: DayOfWeek, lang: String = "ar"): String =
        if (lang == "en") when (dayOfWeek) {
            DayOfWeek.SATURDAY -> "Sa"
            DayOfWeek.SUNDAY -> "Su"
            DayOfWeek.MONDAY -> "Mo"
            DayOfWeek.TUESDAY -> "Tu"
            DayOfWeek.WEDNESDAY -> "We"
            DayOfWeek.THURSDAY -> "Th"
            DayOfWeek.FRIDAY -> "Fr"
        } else shortArabicDay(dayOfWeek)

    fun shortDayLabelFromKey(dateKey: String, lang: String = "ar"): String =
        runCatching { shortDayLabel(LocalDate.parse(dateKey).dayOfWeek, lang) }.getOrDefault("")

    fun formatScheduledDaysLabel(days: List<Int>, lang: String = "ar"): String {
        val clean = days.filter { it in 1..7 }.distinct()
        if (clean.isEmpty() || clean.size == 7) return if (lang == "en") "Every day" else "كل يوم"
        val sep = if (lang == "en") ", " else "، "
        return weekdays(lang).filter { it.first in clean }.joinToString(sep) { it.second }
    }

    fun countForDay(item: ChallengeItem, dateKey: String): Int = item.dates.count { it == dateKey }

    fun uniqueDates(item: ChallengeItem): Set<String> = item.dates.toSet()

    fun isScheduledOn(item: ChallengeItem, date: LocalDate): Boolean {
        if (item.frequency != "daily") return true
        val sched = item.scheduledDays.filter { it in 1..7 }.toSet()
        if (sched.isEmpty() || sched.size == 7) return true
        return date.dayOfWeek.value in sched
    }

    /**
     * Current streak respecting grace/excuse days (preserves streak without inflating count)
     * and unscheduled weekdays (never breaks streak on days you didn't commit to).
     */
    fun currentStreak(
        doneDates: Set<String>,
        graceDates: Set<String>,
        scheduledDays: Set<Int>,
        today: LocalDate
    ): Int {
        if (doneDates.isEmpty()) return 0
        val useAllDays = scheduledDays.isEmpty() || scheduledDays.size == 7
        var cursor = today
        var streak = 0
        var checked = 0
        // If today is scheduled & not yet logged (and not graced), check starting from yesterday
        val todayKey = today.toString()
        if (todayKey !in doneDates && todayKey !in graceDates) {
            cursor = today.minusDays(1)
        }
        while (checked < 3650) {
            val key = cursor.toString()
            val scheduled = useAllDays || cursor.dayOfWeek.value in scheduledDays
            when {
                key in doneDates -> {
                    streak++
                    cursor = cursor.minusDays(1)
                }
                key in graceDates -> {
                    // Grace day protects the streak without incrementing completed days
                    cursor = cursor.minusDays(1)
                }
                !scheduled -> {
                    // Unscheduled rest day never breaks the streak
                    cursor = cursor.minusDays(1)
                }
                else -> break
            }
            checked++
        }
        return streak
    }

    fun bestStreak(
        doneDates: Set<String>,
        graceDates: Set<String> = emptySet(),
        scheduledDays: Set<Int> = (1..7).toSet()
    ): Int {
        val parsedDone = doneDates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
        if (parsedDone.isEmpty()) return 0
        val parsedGrace = graceDates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.toSet()
        val useAllDays = scheduledDays.isEmpty() || scheduledDays.size == 7
        val first = parsedDone.minOrNull() ?: return 0
        val last = parsedDone.maxOrNull() ?: return 0
        var cursor = first
        var run = 0
        var best = 0
        var guard = 0
        while (!cursor.isAfter(last) && guard < 4000) {
            val scheduled = useAllDays || cursor.dayOfWeek.value in scheduledDays
            when {
                cursor in parsedDone -> {
                    run++
                    if (run > best) best = run
                }
                cursor in parsedGrace || !scheduled -> {
                    // Keep run intact
                }
                else -> run = 0
            }
            cursor = cursor.plusDays(1)
            guard++
        }
        return best
    }

    fun computeProgress(item: ChallengeItem, todayKey: String = ArabicFormatting.todayKey()): ChallengeProgress {
        val today = runCatching { LocalDate.parse(todayKey) }.getOrElse { LocalDate.now() }
        val unique = uniqueDates(item)
        val graceSet = item.graceDates.toSet()
        val schedSet = item.scheduledDays.filter { it in 1..7 }.toSet().ifEmpty { (1..7).toSet() }
        val todayStr = today.toString()
        val goal = item.duration.coerceAtLeast(1)
        val perPeriod = item.targetPerPeriod.coerceAtLeast(1)
        val isDueToday = !item.paused && isScheduledOn(item, today)
        val graceToday = todayStr in graceSet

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

        val completedDailySet = if (item.frequency == "daily" && perPeriod > 1) {
            item.dates.groupingBy { it }.eachCount().filter { it.value >= perPeriod }.keys
        } else unique

        val doneCount = when (item.frequency) {
            "count" -> item.dates.size
            "weekly" -> {
                val byWeek = item.dates.mapNotNull { d ->
                    runCatching { LocalDate.parse(d) }.getOrNull()?.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
                }.groupingBy { it }.eachCount()
                byWeek.count { it.value >= perPeriod }
            }
            else -> completedDailySet.size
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
                isToday = offset == 0,
                isGrace = key in graceSet && !isDayDone,
                isScheduled = isScheduledOn(item, day)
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
            currentStreak(completedDailySet, graceSet, schedSet, today)
        }

        val best = if (item.frequency == "weekly") {
            val completedWeeks = item.dates.mapNotNull { d ->
                runCatching { LocalDate.parse(d) }.getOrNull()?.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
            }.groupingBy { it }.eachCount().filter { it.value >= perPeriod }.keys.sorted()
            var run = 0
            var max = 0
            completedWeeks.forEachIndexed { idx, w ->
                if (idx == 0 || completedWeeks[idx - 1].plusWeeks(1) == w) run++ else run = 1
                if (run > max) max = run
            }
            max
        } else {
            bestStreak(completedDailySet, graceSet, schedSet)
        }

        // Realistic consistency % based on elapsed scheduled days (excluding grace days)
        val parsedStart = item.startDate.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val earliestDone = item.dates.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.minOrNull()
        val effectiveStart = listOfNotNull(parsedStart, earliestDone).minOrNull() ?: today
        val consistencyPercent = when (item.frequency) {
            "count" -> ((doneCount.toFloat() / goal.toFloat()) * 100f).toInt().coerceIn(0, 100)
            "weekly" -> {
                val startWeek = effectiveStart.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY))
                val elapsedWeeks = (ChronoUnit.WEEKS.between(startWeek, weekStart).toInt() + 1).coerceAtLeast(1)
                ((doneCount.toFloat() / elapsedWeeks.toFloat()) * 100f).toInt().coerceIn(0, 100)
            }
            else -> {
                var scheduledElapsed = 0
                var d = effectiveStart
                var guard = 0
                while (!d.isAfter(today) && guard < 1000) {
                    val key = d.toString()
                    if (isScheduledOn(item, d) && key !in graceSet) {
                        scheduledElapsed++
                    }
                    d = d.plusDays(1)
                    guard++
                }
                if (scheduledElapsed <= 0) {
                    if (doneToday) 100 else 0
                } else {
                    ((doneCount.toFloat() / scheduledElapsed.toFloat()) * 100f).toInt().coerceIn(0, 100)
                }
            }
        }

        val remainingDays = if (item.frequency == "count") null else (goal - doneCount).coerceAtLeast(0)
        val fraction = (doneCount.toFloat() / goal.toFloat()).coerceIn(0f, 1f)

        return ChallengeProgress(
            doneCount = doneCount,
            goalCount = goal,
            fraction = fraction,
            doneToday = doneToday,
            graceToday = graceToday,
            isDueToday = isDueToday,
            todayCount = todayCount,
            targetPerPeriod = perPeriod,
            currentStreak = streak,
            bestStreak = best,
            consistencyPercent = consistencyPercent,
            graceCount = graceSet.size,
            remainingDays = remainingDays,
            weekDone = weekDone,
            lastSevenDays = lastSeven,
            isCompleted = doneCount >= goal
        )
    }
}
