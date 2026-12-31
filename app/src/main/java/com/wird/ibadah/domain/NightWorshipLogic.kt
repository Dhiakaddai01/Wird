package com.wird.ibadah.domain

import com.wird.ibadah.model.NightActivity
import com.wird.ibadah.model.NightSession
import com.wird.ibadah.model.NightWindow
import com.wird.ibadah.model.PrayerSchedule
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object NightWorshipLogic {

    private fun parseDateTime(dateKey: String, hhmm: String): Instant? {
        return try {
            val date = LocalDate.parse(dateKey)
            val time = LocalTime.parse(hhmm.take(5))
            LocalDateTime.of(date, time).atZone(ZoneId.systemDefault()).toInstant()
        } catch (_: Exception) {
            null
        }
    }

    fun nightWindowFor(schedules: Map<String, PrayerSchedule>, now: Instant = Instant.now()): NightWindow {
        val todayDate = now.atZone(ZoneId.systemDefault()).toLocalDate()
        val todayKey = todayDate.toString()
        val prevKey = todayDate.minusDays(1).toString()
        val nextKey = todayDate.plusDays(1).toString()

        val today = schedules[todayKey]
        val previous = schedules[prevKey]
        val next = schedules[nextKey]
        if (today == null || previous == null || next == null) {
            throw IllegalStateException("لم تصل مواقيت العشاء والفجر للأيام المطلوبة.")
        }

        val todayFajr = parseDateTime(todayKey, today.fajr)
        val todayIsha = parseDateTime(todayKey, today.isha)
        val previousIsha = parseDateTime(previous.date, previous.isha)
        val nextFajr = parseDateTime(next.date, next.fajr)
        if (todayFajr == null || todayIsha == null || previousIsha == null || nextFajr == null) {
            throw IllegalStateException("وقت العشاء أو الفجر غير صالح.")
        }

        return when {
            now.isBefore(todayFajr) -> NightWindow(
                nightDate = previous.date,
                startAt = previousIsha.toString(),
                fajrAt = todayFajr.toString(),
                status = "open"
            )
            !now.isBefore(todayIsha) -> NightWindow(
                nightDate = todayKey,
                startAt = todayIsha.toString(),
                fajrAt = nextFajr.toString(),
                status = "open"
            )
            else -> NightWindow(
                nightDate = todayKey,
                startAt = todayIsha.toString(),
                fajrAt = nextFajr.toString(),
                status = "upcoming"
            )
        }
    }

    fun createNightWorshipSession(
        window: NightWindow,
        shafPairsGoal: Int = 4,
        witrRakahs: Int = 1,
        now: Instant = Instant.now()
    ): NightSession {
        val start = Instant.parse(window.startAt)
        val fajr = Instant.parse(window.fajrAt)
        require(fajr.isAfter(start)) { "نافذة العشاء والفجر غير صالحة." }
        require(window.status == "open" && !now.isBefore(start) && now.isBefore(fajr)) {
            "تبدأ الجلسة بعد العشاء وتنتهي عند الفجر فقط."
        }
        val id = "night-${window.nightDate}"
        val cleanGoal = shafPairsGoal.coerceIn(1, 50)
        val cleanWitr = if (witrRakahs in listOf(1, 3, 5, 7)) witrRakahs else 1
        return NightSession(
            id = id,
            nightDate = window.nightDate,
            windowStartAt = start.toString(),
            fajrAt = fajr.toString(),
            startedAt = now.toString(),
            status = "active",
            activities = listOf(
                NightActivity(
                    id = "$id-qiyam",
                    type = "qiyam",
                    title = "قيام الليل",
                    shafPairsGoal = cleanGoal,
                    shafPairsDone = 0,
                    witrRakahs = cleanWitr,
                    witrDone = false
                ),
                NightActivity(
                    id = "$id-dua",
                    type = "dua",
                    title = "الدعاء",
                    count = 0,
                    targetCount = 3,
                    durationMinutes = 10
                ),
                NightActivity(
                    id = "$id-quran",
                    type = "quran",
                    title = "قراءة القرآن",
                    startPage = 1,
                    currentPage = 1,
                    targetPages = 2
                ),
                NightActivity(
                    id = "$id-dhikr",
                    type = "dhikr",
                    title = "الأذكار",
                    dhikrName = "سبحان الله",
                    count = 0,
                    targetCount = 33,
                    durationMinutes = 10
                )
            )
        )
    }

    fun syncForFajr(session: NightSession, now: Instant = Instant.now()): NightSession {
        if (session.status != "active") return session
        val fajr = runCatching { Instant.parse(session.fajrAt) }.getOrNull() ?: return session
        if (now.isBefore(fajr)) return session
        val stoppedActivities = session.activities.map { activity ->
            if (activity.timerStartedAt.isBlank()) activity
            else {
                val started = runCatching { Instant.parse(activity.timerStartedAt) }.getOrDefault(fajr)
                val add = (fajr.epochSecond - started.epochSecond).coerceAtLeast(0L)
                activity.copy(elapsedSeconds = activity.elapsedSeconds + add, timerStartedAt = "")
            }
        }
        return session.copy(
            activities = stoppedActivities,
            status = "ended",
            endedAt = fajr.toString(),
            endReason = "fajr"
        )
    }

    fun activityElapsedSeconds(activity: NightActivity, now: Instant = Instant.now()): Long {
        val running = if (activity.timerStartedAt.isNotBlank()) {
            val started = runCatching { Instant.parse(activity.timerStartedAt) }.getOrDefault(now)
            (now.epochSecond - started.epochSecond).coerceAtLeast(0L)
        } else 0L
        return (activity.elapsedSeconds + running).coerceAtLeast(0L)
    }

    fun toggleActivityTimer(session: NightSession, activityId: String, now: Instant = Instant.now()): NightSession {
        if (session.status != "active") return session
        return session.copy(activities = session.activities.map { activity ->
            if (activity.id != activityId) activity
            else if (activity.timerStartedAt.isBlank()) activity.copy(timerStartedAt = now.toString())
            else {
                val started = runCatching { Instant.parse(activity.timerStartedAt) }.getOrDefault(now)
                val add = (now.epochSecond - started.epochSecond).coerceAtLeast(0L)
                activity.copy(elapsedSeconds = activity.elapsedSeconds + add, timerStartedAt = "")
            }
        })
    }

    fun recordShafPair(session: NightSession, activityId: String): NightSession {
        return session.copy(activities = session.activities.map { activity ->
            if (activity.id == activityId && activity.type == "qiyam" && !activity.witrDone) {
                activity.copy(shafPairsDone = (activity.shafPairsDone + 1).coerceAtMost(100))
            } else activity
        })
    }

    fun recordWitr(session: NightSession, activityId: String): NightSession {
        return session.copy(activities = session.activities.map { activity ->
            if (activity.id == activityId && activity.type == "qiyam" && !activity.witrDone && activity.shafPairsDone >= 1) {
                activity.copy(witrDone = true)
            } else activity
        })
    }

    fun incrementActivityCount(session: NightSession, activityId: String, amount: Int = 1): NightSession {
        return session.copy(activities = session.activities.map { activity ->
            if (activity.id == activityId && activity.type in listOf("dua", "dhikr", "other")) {
                activity.copy(count = (activity.count + amount).coerceAtLeast(0))
            } else activity
        })
    }

    fun addCustomActivity(session: NightSession, title: String): NightSession {
        val clean = title.trim().take(80)
        if (session.status != "active" || clean.isBlank()) return session
        val id = "${session.id}-other-${System.currentTimeMillis()}"
        return session.copy(
            activities = session.activities + NightActivity(
                id = id,
                type = "other",
                title = clean,
                count = 0,
                targetCount = 1
            )
        )
    }

    fun removeCustomActivity(session: NightSession, activityId: String): NightSession {
        if (session.status != "active") return session
        return session.copy(activities = session.activities.filterNot { it.id == activityId && it.type == "other" })
    }
}
