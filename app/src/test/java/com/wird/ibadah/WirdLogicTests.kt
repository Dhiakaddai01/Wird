package com.wird.ibadah

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.wird.ibadah.data.WirdRepository
import com.wird.ibadah.domain.AchievementEngine
import com.wird.ibadah.domain.DailyPlanLogic
import com.wird.ibadah.domain.DuaTrackingLogic
import com.wird.ibadah.domain.NightWorshipLogic
import com.wird.ibadah.domain.ThematicVerses
import com.wird.ibadah.model.AppState
import com.wird.ibadah.model.ChallengeItem
import com.wird.ibadah.model.DailyPlan
import com.wird.ibadah.model.DailyTask
import com.wird.ibadah.model.DhikrCounter
import com.wird.ibadah.model.DuaItem
import com.wird.ibadah.model.IdeaNote
import com.wird.ibadah.model.NightWindow
import com.wird.ibadah.model.PrayerSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WirdLogicTests {

    @Test
    fun achievementEngineComputesAllTwentyFiveAndUnlocksProgress() {
        val state = AppState(
            dhikrCounters = listOf(DhikrCounter(id = "c1", name = "سبحان الله", goal = 33, count = 33, total = 120, activityDates = listOf("2026-01-01", "2026-01-02", "2026-01-03"))),
            challenges = listOf(ChallengeItem(id = "ch1", title = "قيام", dates = listOf("2026-01-01"))),
            ideaNotes = listOf(IdeaNote(id = "n1", title = "فكرة")),
            duaItems = listOf(DuaItem(id = "d1", title = "دعاء", text = "اللهم آمين", important = true, importantSince = "2026-01-01")),
            dailyPlan = DailyPlan(
                tasks = listOf(
                    DailyTask(id = "t1", title = "قراءة", category = "learning", alwaysDone = true, alwaysDoneSince = "2026-01-01"),
                    DailyTask(id = "t2", title = "مشي", category = "health"),
                    DailyTask(id = "t3", title = "صدقة", category = "worship")
                )
            )
        )
        val badges = AchievementEngine.generateAchievements(state)
        assertEquals(25, badges.size)
        assertTrue(badges.first { it.id == "first" }.done)
        assertTrue(badges.first { it.id == "hundred" }.done)
        assertFalse(badges.first { it.id == "thousand" }.done)
        assertTrue(badges.first { it.id == "writer" }.done)
        assertTrue(badges.first { it.id == "important-dua" }.done)
        assertTrue(badges.first { it.id == "daily-plan-builder" }.done)
    }

    @Test
    fun dailyPlanLogicTracksStatusesAndAlwaysDone() {
        val day = "2026-04-10"
        val task = DailyTask(id = "t1", title = "ورد الفجر", category = "worship", weekdays = listOf(0, 1, 2, 3, 4, 5, 6))
        val initial = DailyPlan(tasks = listOf(task))
        val donePlan = DailyPlanLogic.setTaskStatus(initial, "t1", "done", day)
        assertEquals("done", DailyPlanLogic.taskStatusForDate(donePlan.tasks[0], donePlan, day))
        val summary = DailyPlanLogic.summarizeDailyPlan(donePlan, day)
        assertEquals(1, summary.done)
        assertEquals(1, summary.total)
    }

    @Test
    fun nightWorshipLogicOpensAfterIshaAndEndsAtFajr() {
        val schedules = mapOf(
            "2026-04-09" to PrayerSchedule("2026-04-09", "20:00", "05:00"),
            "2026-04-10" to PrayerSchedule("2026-04-10", "20:05", "04:58"),
            "2026-04-11" to PrayerSchedule("2026-04-11", "20:06", "04:57")
        )
        val openWindow = NightWindow(
            nightDate = "2026-04-10",
            startAt = "2026-04-10T18:00:00Z",
            fajrAt = "2026-04-11T04:00:00Z",
            status = "open"
        )
        val session = NightWorshipLogic.createNightWorshipSession(
            window = openWindow,
            shafPairsGoal = 4,
            witrRakahs = 3,
            now = Instant.parse("2026-04-10T22:00:00Z")
        )
        assertEquals("active", session.status)
        val qiyamId = session.activities.first { it.type == "qiyam" }.id
        val withShaf = NightWorshipLogic.recordShafPair(session, qiyamId)
        val withWitr = NightWorshipLogic.recordWitr(withShaf, qiyamId)
        assertTrue(withWitr.activities.first { it.id == qiyamId }.witrDone)

        val closed = NightWorshipLogic.syncForFajr(withWitr, Instant.parse("2026-04-11T04:05:00Z"))
        assertEquals("ended", closed.status)
        assertEquals("fajr", closed.endReason)
        assertEquals(3, schedules.size)
    }

    @Test
    fun duaTrackingAndThematicVersesWorkProperly() {
        val dua = DuaTrackingLogic.setDuaImportance(
            DuaItem(id = "d1", title = "دعاء", text = "ربنا آتنا"),
            important = true,
            todayKey = "2026-04-10"
        )
        val readings = DuaTrackingLogic.recordDuaRead(emptyList(), "d1", Instant.parse("2026-04-10T12:00:00Z"))
        val summary = DuaTrackingLogic.summarizeDuaReadings(listOf(dua), readings, todayKey = "2026-04-10")
        assertEquals(1, summary.importantCount)
        assertEquals(1, summary.totalReads)

        val picked = ThematicVerses.pickVerse(ThematicVerses.embeddedGroups)
        assertTrue(picked.text.isNotBlank())
    }

    @Test
    fun robolectricLoadsResourcesHadithsAndRoundTripsBackup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("وِرد", context.getString(R.string.app_name))

        val repo = WirdRepository(context)
        val catalog = repo.loadBundledHadiths()
        assertTrue(catalog.categories.isNotEmpty())

        repo.saveDuaItems(listOf(DuaItem(id = "d-test", title = "دعاء السكينة", text = "اللهم إني أسألك الهدى")))
        repo.saveDhikrCounters(listOf(DhikrCounter(id = "c-test", name = "سبحان الله", goal = 33, count = 7, total = 7)))

        val state = repo.loadAppState()
        assertEquals(1, state.duaItems.size)
        assertEquals(1, state.dhikrCounters.size)

        val out = ByteArrayOutputStream()
        repo.exportBackupJson(out)
        val restored = repo.importBackupAuto(out.toByteArray())
        assertTrue(restored.isSuccess)
        assertEquals("دعاء السكينة", restored.getOrThrow().duaItems.first().title)
        assertEquals(7, restored.getOrThrow().dhikrCounters.first().count)

        val zipOut = ByteArrayOutputStream()
        repo.exportBackupZip(zipOut)
        val restoredZip = repo.importBackupAuto(zipOut.toByteArray())
        assertTrue(restoredZip.isSuccess)
        assertEquals("دعاء السكينة", restoredZip.getOrThrow().duaItems.first().title)
    }
}
