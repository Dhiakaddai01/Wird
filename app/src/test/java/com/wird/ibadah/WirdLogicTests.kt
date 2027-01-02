package com.wird.ibadah

import android.app.Application
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.wird.ibadah.data.WirdRepository
import com.wird.ibadah.domain.AchievementEngine
import com.wird.ibadah.domain.ChallengeLogic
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
import com.wird.ibadah.model.WirdRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.Locale
import kotlin.random.Random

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
        val arConfig = Configuration(context.resources.configuration).apply { setLocale(Locale("ar")) }
        val enConfig = Configuration(context.resources.configuration).apply { setLocale(Locale.ENGLISH) }
        assertEquals("وِرد", context.createConfigurationContext(arConfig).getString(R.string.app_name))
        assertEquals("Wird", context.createConfigurationContext(enConfig).getString(R.string.app_name))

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

    @Test
    fun challengeLogicComputesStreaksWeeklyAndCountProgress() {
        val daily = ChallengeItem(
            id = "ch-daily",
            title = "أذكار الصباح والمساء",
            duration = 30,
            frequency = "daily",
            category = "dhikr",
            targetPerPeriod = 2,
            dates = listOf("2026-04-08", "2026-04-08", "2026-04-09", "2026-04-09", "2026-04-10")
        )
        val pDaily = com.wird.ibadah.domain.ChallengeLogic.computeProgress(daily, "2026-04-10")
        assertEquals(2, pDaily.doneCount)
        assertEquals(1, pDaily.todayCount)
        assertFalse(pDaily.doneToday)
        assertEquals(2, pDaily.currentStreak)
        assertEquals(7, pDaily.lastSevenDays.size)
        assertTrue(pDaily.lastSevenDays.last().isToday)

        val weekly = ChallengeItem(
            id = "ch-weekly",
            title = "سورة الكهف",
            duration = 4,
            frequency = "weekly",
            category = "quran",
            targetPerPeriod = 1,
            dates = listOf("2026-04-03", "2026-04-10")
        )
        val pWeekly = com.wird.ibadah.domain.ChallengeLogic.computeProgress(weekly, "2026-04-10")
        assertEquals(2, pWeekly.doneCount)
        assertTrue(pWeekly.doneToday)
        assertEquals(2, pWeekly.currentStreak)

        val countBased = ChallengeItem(
            id = "ch-count",
            title = "صدقة",
            duration = 10,
            frequency = "count",
            category = "charity",
            targetPerPeriod = 1,
            dates = listOf("2026-04-10", "2026-04-10", "2026-04-10")
        )
        val pCount = com.wird.ibadah.domain.ChallengeLogic.computeProgress(countBased, "2026-04-10")
        assertEquals(3, pCount.doneCount)
        assertEquals(3, pCount.todayCount)
        assertTrue(pCount.doneToday)
    }

    @Test
    fun curatedThematicVersesHaveNoDuplicatesAndNonBlankContent() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = WirdRepository(context)
        val groups = repo.loadBundledThematicVerses()
        val expectedCounts = mapOf(
            "أسماء الله وصفاته وعظمته" to 200,
            "الإيمان والعقيدة" to 100,
            "الموت والبعث والحساب" to 100,
            "الوحي والنبوة" to 50,
            "الشرك والضلال والكفر" to 100,
            "الأخلاق الحسنة" to 100,
            "المعاصي والرذائل" to 100,
            "الأحكام والتشريعات" to 100,
            "المجتمع والعدالة" to 50,
            "الأسرة والقرابة" to 50,
            "الصلاة" to 100,
            "الصيام والزكاة والحج والعبادات" to 100,
            "الأنبياء والرسل" to 100
        )
        assertEquals(13, groups.size)
        expectedCounts.forEach { (category, expected) ->
            val group = groups.firstOrNull { it.category == category }
            assertTrue("Missing category: $category", group != null)
            assertEquals("Count mismatch for $category", expected, group!!.verses.size)
        }
        val allVerses = groups.flatMap { it.verses }
        assertEquals(1250, allVerses.size)
        val uniqueRefs = allVerses.map { "${it.surahNumber}:${it.ayah}" }.toSet()
        assertEquals(1250, uniqueRefs.size)
        assertTrue(allVerses.all { it.text.isNotBlank() && it.surah.isNotBlank() && it.surahNumber in 1..114 && it.ayah > 0 })
    }

    @Test
    fun featureFlagsHideDisabledRoutesWithoutRemovingSource() {
        val enabled = com.wird.ibadah.model.WirdRoute.enabledEntries
        assertEquals(FeatureFlags.ACHIEVEMENTS_ENABLED, com.wird.ibadah.model.WirdRoute.ACHIEVEMENTS in enabled)
        assertEquals(FeatureFlags.DAILY_PLAN_ENABLED, com.wird.ibadah.model.WirdRoute.DAILY_PLAN in enabled)
        assertFalse(FeatureFlags.ACHIEVEMENTS_ENABLED)
        assertFalse(FeatureFlags.DAILY_PLAN_ENABLED)
        assertEquals(null, com.wird.ibadah.model.WirdRoute.fromIdOrNull("achievements"))
        assertEquals(null, com.wird.ibadah.model.WirdRoute.fromIdOrNull("daily-plan"))
        assertEquals(null, com.wird.ibadah.model.WirdRoute.fromIdOrNull("reflections"))
    }

    @Test
    fun challengeLogicHandlesGraceDaysAndScheduledWeekdays() {
        // Daily challenge with a grace/excuse day on Apr 9: streak preserved, doneCount not inflated
        val withGrace = ChallengeItem(
            id = "ch-grace",
            title = "ورد القرآن",
            duration = 10,
            frequency = "daily",
            category = "quran",
            targetPerPeriod = 1,
            startDate = "2026-04-08",
            dates = listOf("2026-04-08", "2026-04-10"),
            graceDates = listOf("2026-04-09")
        )
        val pGrace = ChallengeLogic.computeProgress(withGrace, "2026-04-10")
        assertEquals(2, pGrace.doneCount)
        assertEquals(1, pGrace.graceCount)
        assertEquals(2, pGrace.currentStreak)
        assertTrue(pGrace.doneToday)
        assertEquals(100, pGrace.consistencyPercent)
        assertEquals(8, pGrace.remainingDays)

        // Monday (1) & Thursday (4) fasting: 2026-04-06 is Mon, 2026-04-09 is Thu, 2026-04-10 is Fri (not due)
        val fasting = ChallengeItem(
            id = "ch-fast",
            title = "صيام الاثنين والخميس",
            duration = 8,
            frequency = "daily",
            category = "worship",
            targetPerPeriod = 1,
            startDate = "2026-04-06",
            scheduledDays = listOf(1, 4),
            dates = listOf("2026-04-06", "2026-04-09")
        )
        val pFastFri = ChallengeLogic.computeProgress(fasting, "2026-04-10")
        assertFalse(pFastFri.isDueToday)
        assertEquals(2, pFastFri.doneCount)
        assertEquals(2, pFastFri.currentStreak)
        assertEquals(100, pFastFri.consistencyPercent)
    }

    @Test
    fun shareIngestionHandlesTextClipDataHtmlAndSequentialPersistence() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = WirdRepository(context)
        val resolver = context.contentResolver

        val sendTextIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "فائدة")
            putExtra(Intent.EXTRA_TEXT, "تأمل هذه المقالة https://example.com/article.")
        }
        val first = repo.ingestShareIntent(sendTextIntent, resolver).getOrThrow()
        assertTrue(first.url == "https://example.com/article")

        val clipIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            clipData = ClipData.newPlainText("quote", "ذكر الله طمأنينة للقلب")
        }
        val second = repo.ingestShareIntent(clipIntent, resolver).getOrThrow()
        assertTrue(second.text.contains("طمأنينة"))

        val htmlIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/html"
            putExtra(Intent.EXTRA_HTML_TEXT, "<p>نص <b>منسق</b> من متصفح</p>")
        }
        val third = repo.ingestShareIntent(htmlIntent, resolver).getOrThrow()
        assertTrue(third.text.contains("منسق"))

        // Persist sequentially and verify none are dropped
        val shares = listOf(third, second, first)
        repo.saveShares(shares)
        val loaded = repo.loadAppState().shares
        assertEquals(3, loaded.size)
        assertEquals(setOf(first.id, second.id, third.id), loaded.map { it.id }.toSet())
    }

    @Test
    fun hadithFavoritesRoundTripPersists() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = WirdRepository(context)
        val favs = listOf("h-01", "h-12", "custom-abc")
        repo.saveHadithFavorites(favs)
        val loaded = repo.loadAppState().hadithFavorites
        assertEquals(favs, loaded)
    }

    @Test
    fun randomizedNavigationNeverHitsDisabledRoutesOrLoopsOnBack() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = WirdViewModel(app)
        val rng = Random(42)
        val allRoutes = WirdRoute.entries
        val enabledRoutes = WirdRoute.enabledEntries
        val primaryRoutes = listOf(WirdRoute.HOME, WirdRoute.DHIKR, WirdRoute.DUA, WirdRoute.PROFILE)

        repeat(250) {
            when (rng.nextInt(10)) {
                in 0..5 -> {
                    val target = allRoutes[rng.nextInt(allRoutes.size)]
                    vm.navigate(target)
                    val actual = vm.uiState.value.currentRoute
                    if (target in enabledRoutes) {
                        assertEquals("Expected exact route for enabled $target", target, actual)
                    } else {
                        assertTrue("Disabled route $target should never be active", actual in enabledRoutes)
                    }
                }
                in 6..7 -> {
                    val tab = primaryRoutes[rng.nextInt(primaryRoutes.size)]
                    vm.syncPrimaryTab(tab)
                    val actual = vm.uiState.value.currentRoute
                    assertEquals(tab, actual)
                }
                else -> {
                    val handled = vm.navigateBack()
                    val actual = vm.uiState.value.currentRoute
                    assertTrue(actual in enabledRoutes)
                    if (!handled) {
                        assertEquals(WirdRoute.HOME, actual)
                    }
                }
            }
        }

        // Draining back stack must terminate quickly and end at HOME
        var backSteps = 0
        while (vm.navigateBack()) {
            backSteps++
            assertTrue("Back stack exceeded safe limit (possible loop)", backSteps < 300)
        }
        assertEquals(WirdRoute.HOME, vm.uiState.value.currentRoute)
        assertFalse(vm.navigateBack())
    }

    @Test
    fun dhikrStatsPreservesSavedTotalsAcrossDeletesAndDailyTotals() {
        val today = com.wird.ibadah.domain.ArabicFormatting.todayKey()

        // Counters sum exceeds archived -> returns counters sum
        val stateWithCounters = AppState(
            dhikrCounters = listOf(
                DhikrCounter(id = "c1", name = "سبحان الله", goal = 33, count = 10, total = 66),
                DhikrCounter(id = "c2", name = "الحمد لله", goal = 33, count = 5, total = 34)
            ),
            dhikrArchivedTotal = 40,
            dhikrDailyTotals = mapOf(today to 25)
        )
        assertEquals(100, com.wird.ibadah.domain.DhikrStats.totalSaved(stateWithCounters))
        assertEquals(25, com.wird.ibadah.domain.DhikrStats.todaySaved(stateWithCounters, today))

        // After deleting counters, archived total preserves historical saved tasbihs
        val afterDelete = AppState(
            dhikrCounters = emptyList(),
            dhikrArchivedTotal = 100,
            dhikrDailyTotals = mapOf(today to 25)
        )
        assertEquals(100, com.wird.ibadah.domain.DhikrStats.totalSaved(afterDelete))
        assertEquals(25, com.wird.ibadah.domain.DhikrStats.todaySaved(afterDelete, today))

        // Daily totals higher than archived/counters still surface accurately
        val dailyDominates = AppState(
            dhikrCounters = listOf(DhikrCounter(id = "c1", name = "استغفر الله", goal = 100, count = 5, total = 5)),
            dhikrArchivedTotal = 5,
            dhikrDailyTotals = mapOf("2026-04-09" to 80, today to 45)
        )
        assertEquals(125, com.wird.ibadah.domain.DhikrStats.totalSaved(dailyDominates))
        assertEquals(45, com.wird.ibadah.domain.DhikrStats.todaySaved(dailyDominates, today))
    }

    @Test
    fun shareSyncBusAndDiskMergePreserveSequentialSharesAcrossInstances() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repoA = WirdRepository(context)
        val repoB = WirdRepository(context)
        val resolver = context.contentResolver

        repoA.saveShares(emptyList())

        var notifications = 0
        val collector = launch(kotlinx.coroutines.Dispatchers.Unconfined) {
            com.wird.ibadah.data.WirdSyncBus.sharesChanged.collect {
                notifications++
            }
        }

        // First share arrives via repoA
        val firstIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "فائدة أولى محفوظة")
        }
        val first = repoA.ingestShareIntent(firstIntent, resolver).getOrThrow()
        repoA.saveShares(listOf(first) + repoA.loadAppState().shares)
        com.wird.ibadah.data.WirdSyncBus.notifySharesChanged()

        // Second share arrives from a separate instance (repoB) while app is already open
        val secondIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "فائدة ثانية من تطبيق آخر")
        }
        val second = repoB.ingestShareIntent(secondIntent, resolver).getOrThrow()
        val merged = (listOf(second) + repoB.loadAppState().shares).distinctBy { it.id }
        repoB.saveShares(merged)
        com.wird.ibadah.data.WirdSyncBus.notifySharesChanged()

        val finalShares = repoA.loadAppState().shares
        assertEquals(2, finalShares.size)
        assertEquals(setOf(first.id, second.id), finalShares.map { it.id }.toSet())
        assertTrue("Expected WirdSyncBus notifications, got $notifications", notifications >= 2)

        collector.cancel()
    }

    @Test
    fun allVersesAndHadithsIncludeEnglishTranslations() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = WirdRepository(context)

        val groups = repo.loadBundledThematicVerses()
        assertEquals(13, groups.size)
        assertTrue(groups.all { it.categoryEn.isNotBlank() })
        val allVerses = groups.flatMap { it.verses }
        assertEquals(1250, allVerses.size)
        assertTrue(
            "Expected all 1250 verses to have non-blank textEn/surahEn/categoryEn",
            allVerses.all { it.textEn.isNotBlank() && it.surahEn.isNotBlank() && it.categoryEn.isNotBlank() }
        )

        val catalog = repo.loadBundledHadiths()
        assertEquals(4, catalog.categories.size)
        assertTrue(catalog.categories.all { it.titleEn.isNotBlank() })
        val allHadiths = catalog.categories.flatMap { it.hadiths }
        assertEquals(26, allHadiths.size)
        assertTrue(
            "Expected all 26 hadiths to have non-blank English fields",
            allHadiths.all {
                it.textEn.isNotBlank() &&
                    it.narratorEn.isNotBlank() &&
                    it.gradeEn.isNotBlank() &&
                    it.categoryEn.isNotBlank() &&
                    it.sources.all { s -> s.collectionEn.isNotBlank() }
            }
        )
    }

    @Test
    fun languagePreferenceRoundTripsAndClampsToArabicOrEnglish() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = WirdRepository(context)

        val initial = repo.loadAppState().preferences
        repo.savePreferences(initial.copy(language = "en"))
        assertEquals("en", repo.loadAppState().preferences.language)

        repo.savePreferences(initial.copy(language = "fr"))
        assertEquals("ar", repo.loadAppState().preferences.language)

        repo.savePreferences(initial.copy(language = "ar"))
        assertEquals("ar", repo.loadAppState().preferences.language)
    }
}
