package com.wird.ibadah

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.wird.ibadah.data.WirdRepository
import com.wird.ibadah.domain.AchievementEngine
import com.wird.ibadah.domain.DailyPlanLogic
import com.wird.ibadah.domain.DuaTrackingLogic
import com.wird.ibadah.domain.ThematicVerses
import com.wird.ibadah.model.AppState
import com.wird.ibadah.model.ChallengeItem
import com.wird.ibadah.model.DailyPlan
import com.wird.ibadah.model.DailyTask
import com.wird.ibadah.model.DhikrCounter
import com.wird.ibadah.model.DuaItem
import com.wird.ibadah.model.IdeaNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WirdLogicTests {

    @Test
    fun achievementEngineComputesAllTwentyTwoAndUnlocksProgress() {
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
        assertEquals(22, badges.size)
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
    fun robolectricLoadsResourcesHadithsAndPersistsState() {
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
        assertEquals("دعاء السكينة", state.duaItems.first().title)
        assertEquals(7, state.dhikrCounters.first().count)
    }
}
