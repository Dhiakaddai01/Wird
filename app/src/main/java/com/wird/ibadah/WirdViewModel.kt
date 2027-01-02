package com.wird.ibadah

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wird.ibadah.data.WirdRepository
import com.wird.ibadah.data.WirdSyncBus
import com.wird.ibadah.domain.AchievementEngine
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.ChallengeLogic
import com.wird.ibadah.domain.ChallengeTemplate
import com.wird.ibadah.domain.DailyPlanLogic
import com.wird.ibadah.domain.DhikrStats
import com.wird.ibadah.domain.DuaTrackingLogic
import com.wird.ibadah.domain.ThematicVerses
import com.wird.ibadah.model.*
import com.wird.ibadah.system.HapticsHelper
import com.wird.ibadah.system.NotificationHelper
import com.wird.ibadah.system.ReminderScheduler
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

data class ContextMenuTarget(val type: String, val itemId: String)

data class ReminderDialogTarget(val kind: String, val itemId: String, val title: String, val body: String)

data class WirdUiState(
    val appState: AppState = AppState(),
    val currentRoute: WirdRoute = WirdRoute.HOME,
    val routeHistory: List<WirdRoute> = emptyList(),
    val toastMessage: String? = null,
    val sectionsPickerOpen: Boolean = false,
    val contextMenu: ContextMenuTarget? = null,
    val reminderDialog: ReminderDialogTarget? = null,
    val thematicGroups: List<ThematicVerseGroup> = ThematicVerses.embeddedGroups,
    val featuredVerse: QuranVerse = ThematicVerses.pickVerse(ThematicVerses.embeddedGroups),
    val hadithCatalog: HadithCatalog = HadithCatalog(),
    val hadithLayout: String = "grid",
    val dailyPlanDate: String = ArabicFormatting.todayKey(),
    val hasNotificationPermission: Boolean = true
)

class WirdViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    val repository = WirdRepository(context)
    private val haptics = HapticsHelper(context)

    private val _uiState = MutableStateFlow(WirdUiState())
    val uiState: StateFlow<WirdUiState> = _uiState.asStateFlow()

    private var knownAchievementIds: MutableSet<String>? = null
    private var toastJob: Job? = null
    private var userChangedVerse = false
    private val initialLoadComplete = CompletableDeferred<Unit>()
    private val processedIntentKeys = LinkedHashSet<String>()

    init {
        loadInitialData()
        viewModelScope.launch {
            WirdSyncBus.sharesChanged.collect {
                syncSharesFromDisk()
            }
        }
        viewModelScope.launch {
            WirdSyncBus.dhikrChanged.collect {
                syncDhikrFromDisk()
            }
        }
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) { repository.loadAppState() }
                val hadiths = withContext(Dispatchers.IO) { repository.loadBundledHadiths() }
                val bundledVerses = withContext(Dispatchers.IO) { repository.loadBundledThematicVerses() }
                val groups = if (bundledVerses.isNotEmpty()) bundledVerses else ThematicVerses.embeddedGroups

                val syncedLoaded = if (FeatureFlags.ACHIEVEMENTS_ENABLED) {
                    val earned = AchievementEngine.generateAchievements(loaded).filter { it.done }.map { it.id }
                    val history = (loaded.achievementBadges + earned).distinct().sorted()
                    knownAchievementIds = history.toMutableSet()
                    if (history != loaded.achievementBadges) {
                        loaded.copy(achievementBadges = history).also {
                            withContext(Dispatchers.IO) { repository.saveAchievementBadges(history) }
                        }
                    } else loaded
                } else {
                    knownAchievementIds = null
                    loaded
                }

                val reconciledDhikrTotal = DhikrStats.totalSaved(syncedLoaded)
                val finalLoaded = if (reconciledDhikrTotal != syncedLoaded.dhikrArchivedTotal) {
                    withContext(Dispatchers.IO) { repository.saveDhikrArchivedTotal(reconciledDhikrTotal) }
                    syncedLoaded.copy(dhikrArchivedTotal = reconciledDhikrTotal)
                } else syncedLoaded

                val featured = ThematicVerses.pickVerse(groups)
                _uiState.update { current ->
                    // Never clobber any shares that may have arrived while loading
                    val mergedShares = if (current.appState.shares.isNotEmpty()) {
                        (current.appState.shares + finalLoaded.shares).distinctBy { it.id }
                    } else finalLoaded.shares
                    current.copy(
                        appState = finalLoaded.copy(shares = mergedShares),
                        thematicGroups = groups,
                        featuredVerse = if (userChangedVerse) current.featuredVerse else featured,
                        hadithCatalog = hadiths,
                        hasNotificationPermission = NotificationHelper.hasNotificationPermission(context)
                    )
                }

                withContext(Dispatchers.IO) {
                    ReminderScheduler.rescheduleAll(context)
                }
            } finally {
                if (!initialLoadComplete.isCompleted) {
                    initialLoadComplete.complete(Unit)
                }
            }
        }
    }

    fun refreshNotificationPermissionState() {
        _uiState.update { it.copy(hasNotificationPermission = NotificationHelper.hasNotificationPermission(context)) }
    }

    fun syncSharesFromDisk() {
        viewModelScope.launch {
            initialLoadComplete.await()
            val freshShares = withContext(Dispatchers.IO) {
                WirdSyncBus.sharesMutex.withLock { repository.loadAppState().shares }
            }
            _uiState.update { current ->
                if (current.appState.shares == freshShares) current
                else current.copy(appState = current.appState.copy(shares = freshShares))
            }
        }
    }

    fun syncDhikrFromDisk() {
        viewModelScope.launch {
            initialLoadComplete.await()
            val fresh = withContext(Dispatchers.IO) {
                WirdSyncBus.dhikrMutex.withLock { repository.loadAppState() }
            }
            _uiState.update { current ->
                current.copy(
                    appState = current.appState.copy(
                        dhikrCounters = fresh.dhikrCounters,
                        dhikrDailyTotals = fresh.dhikrDailyTotals,
                        dhikrArchivedTotal = DhikrStats.totalSaved(fresh)
                    )
                )
            }
        }
    }

    fun syncExternalChanges() {
        viewModelScope.launch {
            initialLoadComplete.await()
            val fresh = withContext(Dispatchers.IO) { repository.loadAppState() }
            _uiState.update { current ->
                current.copy(
                    appState = current.appState.copy(
                        shares = fresh.shares,
                        dhikrCounters = fresh.dhikrCounters,
                        dhikrDailyTotals = fresh.dhikrDailyTotals,
                        dhikrArchivedTotal = DhikrStats.totalSaved(fresh)
                    )
                )
            }
        }
    }

    fun vibrate(pattern: String = "tap") {
        haptics.vibrate(pattern, _uiState.value.appState.preferences.haptics)
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update { if (it.toastMessage == message) it.copy(toastMessage = null) else it }
        }
    }

    private val currentLang: String
        get() = _uiState.value.appState.preferences.language

    private fun t(ar: String, en: String): String =
        if (currentLang == "en") en else ar

    fun copyToClipboard(label: String, text: String, feedback: String = t("تم النسخ", "Copied")) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        vibrate("tap")
        showToast(feedback)
    }

    fun shareText(title: String, text: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            if (title.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, title.ifBlank { t("مشاركة", "Share") }).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
            .onFailure { showToast(t("تعذر فتح قائمة المشاركة.", "Could not open share menu.")) }
    }

    // ---- Navigation ----
    fun navigate(route: WirdRoute) {
        if (!route.isEnabled) return
        _uiState.update { current ->
            if (current.currentRoute == route) {
                return@update current.copy(sectionsPickerOpen = false)
            }
            val cleanedHistory = (current.routeHistory.filter { it.isEnabled } + current.currentRoute)
                .filterIndexed { idx, r -> idx == 0 || r != current.routeHistory.getOrNull(idx - 1) }
                .takeLast(20)
            current.copy(
                currentRoute = route,
                routeHistory = cleanedHistory,
                sectionsPickerOpen = false
            )
        }
        vibrate("tap")
    }

    fun syncPrimaryTab(route: WirdRoute) {
        if (!route.isEnabled) return
        if (route !in setOf(WirdRoute.HOME, WirdRoute.DHIKR, WirdRoute.DUA, WirdRoute.PROFILE)) return
        _uiState.update { current ->
            if (current.currentRoute == route) current
            else current.copy(currentRoute = route, sectionsPickerOpen = false)
        }
    }

    fun navigateBack(): Boolean {
        val state = _uiState.value
        if (state.contextMenu != null) {
            dismissContextMenu()
            return true
        }
        if (state.reminderDialog != null) {
            dismissReminderDialog()
            return true
        }
        if (state.sectionsPickerOpen) {
            setSectionsPickerOpen(false)
            return true
        }
        val validHistory = state.routeHistory.filter { it.isEnabled && it != state.currentRoute }
        if (validHistory.isNotEmpty()) {
            val prev = validHistory.last()
            _uiState.update {
                it.copy(
                    currentRoute = prev,
                    routeHistory = validHistory.dropLast(1),
                    sectionsPickerOpen = false
                )
            }
            return true
        }
        if (state.currentRoute != WirdRoute.HOME) {
            // Reset directly to HOME without pushing current route back onto history (fixes infinite Back loop)
            _uiState.update {
                it.copy(
                    currentRoute = WirdRoute.HOME,
                    routeHistory = emptyList(),
                    sectionsPickerOpen = false
                )
            }
            return true
        }
        return false
    }

    fun setSectionsPickerOpen(open: Boolean) {
        _uiState.update { it.copy(sectionsPickerOpen = open) }
    }

    fun openContextMenu(type: String, itemId: String) {
        vibrate("tap")
        _uiState.update { it.copy(contextMenu = ContextMenuTarget(type, itemId)) }
    }

    fun dismissContextMenu() {
        _uiState.update { it.copy(contextMenu = null) }
    }

    private fun updateAppState(transform: (AppState) -> AppState) {
        var badgesToSave: List<String>? = null
        var earnedToast: String? = null

        _uiState.update { current ->
            val nextApp = transform(current.appState)
            val finalApp = if (FeatureFlags.ACHIEVEMENTS_ENABLED) {
                val earned = AchievementEngine.generateAchievements(nextApp).filter { it.done }
                val newlyEarned = knownAchievementIds?.let { known ->
                    earned.filter { it.id !in known }
                }.orEmpty()
                earned.forEach { knownAchievementIds?.add(it.id) }
                val mergedBadges = (nextApp.achievementBadges + earned.map { it.id }).distinct().sorted()

                if (newlyEarned.size == 1) {
                    earnedToast = "إنجاز جديد: ${newlyEarned[0].title}"
                } else if (newlyEarned.size > 1) {
                    val names = newlyEarned.take(2).joinToString("، ") { it.title }
                    val extra = if (newlyEarned.size > 2) " و${newlyEarned.size - 2} أخرى" else ""
                    earnedToast = "إنجازات جديدة: $names$extra"
                }

                if (mergedBadges != nextApp.achievementBadges) {
                    badgesToSave = mergedBadges
                    nextApp.copy(achievementBadges = mergedBadges)
                } else nextApp
            } else {
                nextApp
            }
            current.copy(appState = finalApp)
        }

        badgesToSave?.let { badges ->
            viewModelScope.launch(Dispatchers.IO) { repository.saveAchievementBadges(badges) }
        }
        earnedToast?.let { msg -> showToast(msg) }
    }

    // ---- Home & Quran Favorites ----
    fun nextHomeVerse() {
        vibrate("tap")
        userChangedVerse = true
        val current = _uiState.value.featuredVerse
        val next = ThematicVerses.pickVerse(_uiState.value.thematicGroups, "${current.surah}:${current.ayah}")
        _uiState.update { it.copy(featuredVerse = next) }
    }

    fun toggleVerseFavorite(reference: String) {
        vibrate("favorite")
        val verse = ThematicVerses.findVerseByReference(_uiState.value.thematicGroups, reference)
            ?: _uiState.value.appState.quranFavorites.firstOrNull { it.id == reference }?.let {
                QuranVerse(
                    text = it.text,
                    surah = it.surah,
                    surahNumber = it.surahNumber,
                    ayah = it.ayah,
                    category = it.category,
                    textEn = it.textEn,
                    surahEn = it.surahEn,
                    categoryEn = it.categoryEn
                )
            }
        if (verse == null) {
            showToast(t("تعذر العثور على نص الآية.", "Could not find this verse."))
            return
        }
        val exists = _uiState.value.appState.quranFavorites.any { it.id == reference }
        val updated = ThematicVerses.toggleFavorite(_uiState.value.appState.quranFavorites, verse)
        updateAppState { it.copy(quranFavorites = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveQuranFavorites(updated)
        }
        showToast(
            if (exists) t("أُزيلت الآية من المفضلة.", "Removed verse from favorites.")
            else t("أُضيفت الآية إلى المفضلة.", "Added verse to favorites.")
        )
    }

    // ---- Dhikr ----
    fun changeDhikrCount(id: String, delta: Int) {
        val list = _uiState.value.appState.dhikrCounters.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0) return
        val item = list[idx]
        val goal = item.goal.coerceAtLeast(1)
        if (delta > 0 && item.count >= goal) {
            showToast(t("اكتمل الهدف؛ أعد ضبط العداد من خياراته لبدء دورة جديدة.", "Goal reached; reset the counter from its menu to start a new round."))
            return
        }
        val nextCount = (item.count + delta).coerceIn(0, goal)
        val applied = nextCount - item.count
        if (applied == 0) return
        vibrate(if (applied > 0) "count" else "tap")
        val today = ArabicFormatting.todayKey()
        val nextDates = if (applied > 0 && today !in item.activityDates) item.activityDates + today else item.activityDates
        list[idx] = item.copy(
            count = nextCount,
            total = (item.total + applied).coerceAtLeast(0),
            activityDates = nextDates
        )
        val minCountersSum = list.sumOf { it.total.coerceAtLeast(0) }
        val nextArchived = (_uiState.value.appState.dhikrArchivedTotal + applied).coerceAtLeast(minCountersSum)
        val nextDailyTotals = _uiState.value.appState.dhikrDailyTotals.toMutableMap()
        if (applied != 0) {
            nextDailyTotals[today] = ((nextDailyTotals[today] ?: 0) + applied).coerceAtLeast(0)
        }
        updateAppState {
            it.copy(dhikrCounters = list, dhikrArchivedTotal = nextArchived, dhikrDailyTotals = nextDailyTotals)
        }
        viewModelScope.launch(Dispatchers.IO) {
            WirdSyncBus.dhikrMutex.withLock {
                repository.saveDhikrCounters(list)
                repository.saveDhikrArchivedTotal(nextArchived)
                repository.saveDhikrDailyTotals(nextDailyTotals)
            }
            WirdSyncBus.notifyDhikrChanged()
        }
        if (nextCount == goal) {
            vibrate("success")
        }
    }

    fun addOrEditDhikr(name: String, goal: Int, editId: String? = null) {
        val cleanName = name.trim()
        if (cleanName.isBlank() || goal < 1) {
            showToast(t("أدخل اسم الذكر وهدفه", "Enter a dhikr name and goal"))
            return
        }
        val list = _uiState.value.appState.dhikrCounters.toMutableList()
        if (editId == null) {
            list.add(
                DhikrCounter(
                    id = "counter-${UUID.randomUUID().toString().take(8)}",
                    name = cleanName,
                    goal = goal,
                    day = ArabicFormatting.todayKey(),
                    createdAt = Instant.now().toString()
                )
            )
        } else {
            val idx = list.indexOfFirst { it.id == editId }
            if (idx >= 0) {
                val old = list[idx]
                list[idx] = old.copy(name = cleanName, goal = goal, count = old.count.coerceAtMost(goal))
            }
        }
        updateAppState { it.copy(dhikrCounters = list) }
        viewModelScope.launch(Dispatchers.IO) {
            WirdSyncBus.dhikrMutex.withLock { repository.saveDhikrCounters(list) }
            WirdSyncBus.notifyDhikrChanged()
        }
    }

    fun resetDhikrCounter(id: String) {
        val list = _uiState.value.appState.dhikrCounters.map { if (it.id == id) it.copy(count = 0) else it }
        updateAppState { it.copy(dhikrCounters = list) }
        viewModelScope.launch(Dispatchers.IO) {
            WirdSyncBus.dhikrMutex.withLock { repository.saveDhikrCounters(list) }
            WirdSyncBus.notifyDhikrChanged()
        }
    }

    fun deleteDhikrCounter(id: String) {
        val preservedTotal = DhikrStats.totalSaved(_uiState.value.appState)
        val list = _uiState.value.appState.dhikrCounters.filterNot { it.id == id }
        val orphaned = _uiState.value.appState.reminders.filter { it.kind == "dhikr" && it.itemId == id }
        orphaned.forEach { ReminderScheduler.cancelReminder(context, it.id) }
        val remainingReminders = _uiState.value.appState.reminders.filterNot { it.kind == "dhikr" && it.itemId == id }
        updateAppState { it.copy(dhikrCounters = list, dhikrArchivedTotal = preservedTotal, reminders = remainingReminders) }
        viewModelScope.launch(Dispatchers.IO) {
            WirdSyncBus.dhikrMutex.withLock {
                repository.saveDhikrCounters(list)
                repository.saveDhikrArchivedTotal(preservedTotal)
                if (orphaned.isNotEmpty()) repository.saveReminders(remainingReminders)
            }
            WirdSyncBus.notifyDhikrChanged()
        }
    }

    // ---- Dua ----
    fun addOrEditDua(title: String, category: String, text: String, source: String, editId: String? = null) {
        if (title.isBlank() || category.isBlank() || text.isBlank() || source.isBlank()) {
            showToast(t("أكمل جميع حقول الدعاء", "Complete all dua fields"))
            return
        }
        val list = _uiState.value.appState.duaItems.toMutableList()
        if (editId == null) {
            list.add(
                0,
                DuaItem(
                    id = "dua-${UUID.randomUUID().toString().take(8)}",
                    title = title.trim(),
                    category = category.trim(),
                    text = text.trim(),
                    source = source.trim()
                )
            )
        } else {
            val idx = list.indexOfFirst { it.id == editId }
            if (idx >= 0) {
                list[idx] = list[idx].copy(
                    title = title.trim(),
                    category = category.trim(),
                    text = text.trim(),
                    source = source.trim()
                )
            }
        }
        updateAppState { it.copy(duaItems = list) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveDuaItems(list)
        }
    }

    fun deleteDua(id: String) {
        val list = _uiState.value.appState.duaItems.filterNot { it.id == id }
        val favs = _uiState.value.appState.duaFavorites.filterNot { it == id }
        val orphaned = _uiState.value.appState.reminders.filter { it.kind == "dua" && it.itemId == id }
        orphaned.forEach { ReminderScheduler.cancelReminder(context, it.id) }
        val remainingReminders = _uiState.value.appState.reminders.filterNot { it.kind == "dua" && it.itemId == id }
        updateAppState { it.copy(duaItems = list, duaFavorites = favs, reminders = remainingReminders) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveDuaItems(list)
            repository.saveDuaFavorites(favs)
            if (orphaned.isNotEmpty()) repository.saveReminders(remainingReminders)
        }
    }

    fun toggleDuaFavorite(id: String) {
        vibrate("favorite")
        val set = _uiState.value.appState.duaFavorites.toMutableSet()
        if (id in set) set.remove(id) else set.add(id)
        val updated = set.toList()
        updateAppState { it.copy(duaFavorites = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveDuaFavorites(updated)
        }
    }

    fun toggleDuaImportant(id: String) {
        vibrate("tap")
        val updated = _uiState.value.appState.duaItems.map {
            if (it.id == id) DuaTrackingLogic.setDuaImportance(it, !it.important) else it
        }
        updateAppState { it.copy(duaItems = updated) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveDuaItems(updated)
        }
        val isNow = updated.firstOrNull { it.id == id }?.important == true
        showToast(if (isNow) t("بدأ تتبع هذا الدعاء.", "Tracking started for this dua.") else t("أُلغي تتبع هذا الدعاء.", "Tracking stopped for this dua."))
    }

    fun markDuaRead(id: String) {
        vibrate("success")
        val now = Instant.now()
        val readings = DuaTrackingLogic.recordDuaRead(_uiState.value.appState.duaReadings, id, now)
        val items = _uiState.value.appState.duaItems.map {
            if (it.id == id) it.copy(readCount = it.readCount + 1, lastReadAt = now.toString()) else it
        }
        updateAppState { it.copy(duaReadings = readings, duaItems = items) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveDuaReadings(readings)
            repository.saveDuaItems(items)
        }
        val time = ArabicFormatting.formatIsoTime(now.toString(), currentLang)
        showToast(t("سُجّلت قراءة الدعاء في $time.", "Dua reading logged at $time."))
    }

    // ---- Challenges ----
    fun addOrEditChallenge(
        title: String,
        duration: Int,
        frequency: String = "daily",
        category: String = "dhikr",
        targetPerPeriod: Int = 1,
        scheduledDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
        note: String = "",
        editId: String? = null
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() || duration < 1) {
            showToast(t("أدخل عنوان التحدي ومدته", "Enter a challenge title and duration"))
            return
        }
        val safeFreq = frequency.takeIf { it in ChallengeLogic.frequencyLabels } ?: "daily"
        val safeCat = category.takeIf { it in ChallengeLogic.categoryLabels } ?: "dhikr"
        val safeTarget = targetPerPeriod.coerceIn(1, 50)
        val safeDays = scheduledDays.filter { it in 1..7 }.distinct().sorted().ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) }
        val cleanNote = note.trim().take(240)
        val list = _uiState.value.appState.challenges.toMutableList()
        if (editId == null) {
            list.add(
                0,
                ChallengeItem(
                    id = "challenge-${UUID.randomUUID().toString().take(8)}",
                    title = cleanTitle,
                    duration = duration,
                    frequency = safeFreq,
                    category = safeCat,
                    targetPerPeriod = safeTarget,
                    scheduledDays = safeDays,
                    note = cleanNote,
                    startDate = ArabicFormatting.todayKey()
                )
            )
            showToast(t("أُضيف التحدي بنجاح.", "Challenge added."))
        } else {
            val idx = list.indexOfFirst { it.id == editId }
            if (idx >= 0) {
                list[idx] = list[idx].copy(
                    title = cleanTitle,
                    duration = duration,
                    frequency = safeFreq,
                    category = safeCat,
                    targetPerPeriod = safeTarget,
                    scheduledDays = safeDays,
                    note = cleanNote,
                    startDate = list[idx].startDate.ifBlank { ArabicFormatting.todayKey() }
                )
                showToast(t("تم تحديث التحدي.", "Challenge updated."))
            }
        }
        updateAppState { it.copy(challenges = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveChallenges(list) }
    }

    fun addChallengeFromTemplate(template: ChallengeTemplate) {
        val localizedTitle = if (currentLang == "en") template.titleEn.ifBlank { template.title } else template.title
        val localizedNote = if (currentLang == "en") template.noteEn.ifBlank { template.note } else template.note
        val existing = _uiState.value.appState.challenges.any {
            it.title == template.title || (template.titleEn.isNotBlank() && it.title == template.titleEn)
        }
        if (existing) {
            showToast(t("هذا التحدي مضاف مسبقاً.", "This challenge is already added."))
            return
        }
        vibrate("success")
        addOrEditChallenge(
            title = localizedTitle,
            duration = template.duration,
            frequency = template.frequency,
            category = template.category,
            targetPerPeriod = template.targetPerPeriod,
            scheduledDays = template.scheduledDays,
            note = localizedNote
        )
    }

    fun toggleChallengeDoneToday(id: String) {
        vibrate("count")
        val today = ArabicFormatting.todayKey()
        val list = _uiState.value.appState.challenges.map { item ->
            if (item.id != id || item.paused) item
            else {
                val perPeriod = item.targetPerPeriod.coerceAtLeast(1)
                val todayCount = item.dates.count { it == today }
                val nextDates = item.dates.toMutableList()
                when {
                    item.frequency == "count" -> nextDates.add(today)
                    perPeriod > 1 -> {
                        if (todayCount < perPeriod) nextDates.add(today)
                        else nextDates.removeAll { it == today }
                    }
                    else -> {
                        if (today in nextDates) nextDates.removeAll { it == today } else nextDates.add(today)
                    }
                }
                // Completing today removes grace flag for today automatically
                val nextGrace = if (today in nextDates) item.graceDates.filterNot { it == today } else item.graceDates
                item.copy(dates = nextDates, graceDates = nextGrace)
            }
        }
        updateAppState { it.copy(challenges = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveChallenges(list) }
    }

    fun toggleChallengeGraceToday(id: String) {
        vibrate("tap")
        val today = ArabicFormatting.todayKey()
        var marked = false
        val list = _uiState.value.appState.challenges.map { item ->
            if (item.id != id || item.paused) item
            else {
                val hasGrace = today in item.graceDates
                val nextGrace = if (hasGrace) item.graceDates.filterNot { it == today } else (item.graceDates + today).distinct()
                val nextDates = if (!hasGrace) item.dates.filterNot { it == today } else item.dates
                marked = !hasGrace
                item.copy(dates = nextDates, graceDates = nextGrace)
            }
        }
        updateAppState { it.copy(challenges = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveChallenges(list) }
        showToast(
            if (marked) t("سُجّل اليوم كراحة/عذر دون كسر السلسلة.", "Marked as a rest/excuse day without breaking your streak.")
            else t("أُلغي يوم الراحة.", "Rest day removed.")
        )
    }

    fun undoChallengeToday(id: String) {
        vibrate("tap")
        val today = ArabicFormatting.todayKey()
        val list = _uiState.value.appState.challenges.map { item ->
            if (item.id != id || item.paused) item
            else {
                val nextDates = item.dates.toMutableList()
                val idx = nextDates.lastIndexOf(today)
                if (idx >= 0) nextDates.removeAt(idx)
                item.copy(dates = nextDates)
            }
        }
        updateAppState { it.copy(challenges = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveChallenges(list) }
    }

    fun togglePauseChallenge(id: String) {
        val list = _uiState.value.appState.challenges.map { if (it.id == id) it.copy(paused = !it.paused) else it }
        updateAppState { it.copy(challenges = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveChallenges(list) }
    }

    fun deleteChallenge(id: String) {
        val list = _uiState.value.appState.challenges.filterNot { it.id == id }
        updateAppState { it.copy(challenges = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveChallenges(list) }
    }

    // ---- Daily Plan ----
    fun selectDailyPlanDate(dateKey: String) {
        _uiState.update { it.copy(dailyPlanDate = dateKey) }
    }

    fun setDailyTaskStatus(taskId: String, status: String) {
        vibrate("tap")
        val day = _uiState.value.dailyPlanDate
        val updatedPlan = DailyPlanLogic.setTaskStatus(_uiState.value.appState.dailyPlan, taskId, status, day)
        updateAppState { it.copy(dailyPlan = updatedPlan) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveDailyPlan(updatedPlan) }
    }

    fun saveDailyTask(task: DailyTask) {
        val plan = _uiState.value.appState.dailyPlan
        val tasks = plan.tasks.toMutableList()
        val idx = tasks.indexOfFirst { it.id == task.id }
        if (idx >= 0) {
            tasks[idx] = task
        } else {
            tasks.add(task)
        }
        val updated = plan.copy(tasks = tasks)
        updateAppState { it.copy(dailyPlan = updated) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveDailyPlan(updated) }
    }

    fun deleteDailyTask(taskId: String) {
        val plan = _uiState.value.appState.dailyPlan
        val tasks = plan.tasks.filterNot { it.id == taskId }
        val days = plan.days.mapValues { (_, record) ->
            record.copy(statuses = record.statuses - taskId)
        }
        val updated = plan.copy(tasks = tasks, days = days)
        updateAppState { it.copy(dailyPlan = updated) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveDailyPlan(updated) }
    }

    // ---- Ideas ----
    fun addIdeaNote(title: String, body: String): Boolean {
        if (title.isBlank()) {
            showToast(t("أدخل عنواناً للفكرة", "Enter a title for the idea"))
            return false
        }
        val note = IdeaNote(
            id = "note-${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            body = body.trim(),
            updatedAt = Instant.now().toString()
        )
        val list = listOf(note) + _uiState.value.appState.ideaNotes
        updateAppState { it.copy(ideaNotes = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveIdeaNotes(list) }
        return true
    }

    fun updateIdeaNote(id: String, title: String? = null, body: String? = null) {
        val list = _uiState.value.appState.ideaNotes.map {
            if (it.id == id) it.copy(
                title = title ?: it.title,
                body = body ?: it.body,
                updatedAt = Instant.now().toString()
            ) else it
        }
        updateAppState { it.copy(ideaNotes = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveIdeaNotes(list) }
    }

    fun togglePinNote(id: String) {
        vibrate("tap")
        val list = _uiState.value.appState.ideaNotes.map {
            if (it.id == id) it.copy(pinned = !it.pinned, updatedAt = Instant.now().toString()) else it
        }
        updateAppState { it.copy(ideaNotes = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveIdeaNotes(list) }
    }

    fun deleteIdeaNote(id: String) {
        val list = _uiState.value.appState.ideaNotes.filterNot { it.id == id }
        updateAppState { it.copy(ideaNotes = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveIdeaNotes(list) }
    }

    // ---- Shares & Share Intent Handling ----
    fun handleIncomingShareIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        if (action != Intent.ACTION_SEND && action != Intent.ACTION_SEND_MULTIPLE) {
            val routeArg = intent.getStringExtra(NotificationHelper.EXTRA_ROUTE)
            if (!routeArg.isNullOrBlank()) {
                intent.removeExtra(NotificationHelper.EXTRA_ROUTE)
                WirdRoute.fromIdOrNull(routeArg)?.let { navigate(it) }
            }
            return
        }
        // Snapshot including ClipData + URI read grant flags, and mark processed safely
        val snapshot = Intent(intent).apply {
            clipData = intent.clipData
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val intentKey = buildString {
            append(action).append('|')
            append(intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()).append('|')
            append(intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty()).append('|')
            append(intent.clipData?.itemCount ?: 0).append('|')
            append(intent.getStringExtra("wird_intent_nonce").orEmpty())
        }
        // Clear action to avoid duplicate import on activity recreation/rotation
        intent.action = null
        // Allow genuinely new intents with identical text only if arriving via onNewIntent (different nonce/time handled by caller clearing flag)
        if (intentKey in processedIntentKeys && intent.getBooleanExtra("wird_recreated", false)) return
        processedIntentKeys.add(intentKey)
        if (processedIntentKeys.size > 30) {
            processedIntentKeys.iterator().let { if (it.hasNext()) { it.next(); it.remove() } }
        }

        // Navigate immediately to Shares screen so user sees it right away
        navigate(WirdRoute.SHARES)

        viewModelScope.launch {
            // Wait for initial state load so loadInitialData() can NEVER overwrite this share
            initialLoadComplete.await()
            WirdSyncBus.sharesMutex.withLock {
                val res = withContext(Dispatchers.IO) {
                    repository.ingestShareIntent(snapshot, context.contentResolver)
                }
                res.onSuccess { shareItem ->
                    val updated = withContext(Dispatchers.IO) {
                        val diskShares = repository.loadAppState().shares
                        val merged = (listOf(shareItem) + diskShares + _uiState.value.appState.shares)
                            .distinctBy { it.id }
                        repository.saveShares(merged)
                        merged
                    }
                    updateAppState { it.copy(shares = updated) }
                    WirdSyncBus.notifySharesChanged()
                    vibrate("success")
                    showToast(t("تم حفظ المشاركة في مشاركاتي فوراً.", "Saved immediately to My Shares."))
                }.onFailure { err ->
                    showToast(err.message ?: t("تعذر استلام المشاركة.", "Could not receive shared item."))
                }
            }
        }
    }

    fun addManualShare(title: String, rawText: String): Boolean {
        val cleanText = rawText.trim()
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank() && cleanText.isBlank()) {
            showToast(t("أدخل نصاً أو رابطاً للحفظ.", "Enter text or a link to save."))
            return false
        }
        val detectedUrl = Regex("""https?://[^\s<>"']+""").find(cleanText)?.value
            ?.trimEnd(')', ',', '.', '!', '?', '،', '؛') ?: ""
        val share = ShareItem(
            id = "share-${UUID.randomUUID().toString().replace("-", "").take(12)}",
            title = cleanTitle.ifBlank {
                cleanText.lines().firstOrNull { it.isNotBlank() }?.take(120) ?: t("مشاركة محفوظة", "Saved Share")
            },
            text = cleanText,
            url = detectedUrl,
            receivedAt = Instant.now().toString(),
            savedTo = "shares",
            attachments = emptyList()
        )
        viewModelScope.launch {
            initialLoadComplete.await()
            WirdSyncBus.sharesMutex.withLock {
                val updated = withContext(Dispatchers.IO) {
                    val diskShares = repository.loadAppState().shares
                    val merged = (listOf(share) + diskShares + _uiState.value.appState.shares)
                        .distinctBy { it.id }
                    repository.saveShares(merged)
                    merged
                }
                updateAppState { it.copy(shares = updated) }
                WirdSyncBus.notifySharesChanged()
            }
            vibrate("success")
            showToast(t("تمت إضافة المشاركة إلى مشاركاتي.", "Added to My Shares."))
        }
        return true
    }

    fun deleteShare(shareId: String) {
        viewModelScope.launch {
            initialLoadComplete.await()
            WirdSyncBus.sharesMutex.withLock {
                val remaining = withContext(Dispatchers.IO) {
                    val diskShares = repository.loadAppState().shares
                    repository.deleteShareWithMedia(shareId, diskShares)
                }
                updateAppState { it.copy(shares = remaining) }
                WirdSyncBus.notifySharesChanged()
            }
            showToast(t("حُذفت المشاركة ومرفقاتها.", "Share and attachments deleted."))
        }
    }

    fun openSharedAttachment(attachmentId: String, mimeType: String) {
        val file = repository.sharedMediaFile(attachmentId) ?: return showToast(t("الملف غير موجود", "File not found"))
        if (!file.exists()) return showToast(t("الملف غير موجود", "File not found"))
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(viewIntent) }.onFailure { showToast(t("لا يوجد تطبيق لفتح هذا النوع من الملفات", "No app found to open this file type")) }
    }

    fun saveShareToSection(
        shareId: String,
        destination: String,
        fields: Map<String, String>
    ) {
        val share = _uiState.value.appState.shares.firstOrNull { it.id == shareId }
            ?: return showToast(t("تعذر العثور على المشاركة.", "Could not find this share."))
        val destLabels = if (currentLang == "en") {
            mapOf("ideas" to "Ideas", "dua" to "Duas", "dhikr" to "Tasbih")
        } else {
            mapOf("ideas" to "مسودة الأفكار", "dua" to "الأدعية", "dhikr" to "المسبحة")
        }

        val prevDest = share.savedTo
        if (prevDest != destination && prevDest in destLabels) {
            removeCopyFromSection(shareId, prevDest)
        }

        if (destination == "shares") {
            viewModelScope.launch {
                initialLoadComplete.await()
                WirdSyncBus.sharesMutex.withLock {
                    val updatedShares = withContext(Dispatchers.IO) {
                        val diskShares = repository.loadAppState().shares
                        val next = diskShares.map { if (it.id == shareId) it.copy(savedTo = "shares") else it }
                        repository.saveShares(next)
                        next
                    }
                    updateAppState { it.copy(shares = updatedShares) }
                    WirdSyncBus.notifySharesChanged()
                }
            }
            showToast(t("ستبقى المشاركة في قسم مشاركاتي فقط.", "Share will stay in My Shares only."))
            return
        }

        when (destination) {
            "ideas" -> {
                val title = fields["title"]?.trim().orEmpty()
                if (title.isBlank()) return showToast(t("أدخل عنوان المسودة.", "Enter a draft title."))
                val notes = _uiState.value.appState.ideaNotes.toMutableList()
                val existingIdx = notes.indexOfFirst { it.sourceShareId == shareId }
                val entry = IdeaNote(
                    id = if (existingIdx >= 0) notes[existingIdx].id else "note-${UUID.randomUUID().toString().take(8)}",
                    title = title,
                    body = fields["body"].orEmpty(),
                    updatedAt = Instant.now().toString(),
                    attachments = share.attachments,
                    sourceShareId = shareId
                )
                if (existingIdx >= 0) notes[existingIdx] = entry else notes.add(0, entry)
                updateAppState { it.copy(ideaNotes = notes) }
                viewModelScope.launch(Dispatchers.IO) { repository.saveIdeaNotes(notes) }
            }
            "dua" -> {
                val title = fields["title"]?.trim().orEmpty()
                val cat = fields["category"]?.trim().orEmpty()
                val text = fields["text"]?.trim().orEmpty()
                val src = fields["source"]?.trim().orEmpty()
                if (title.isBlank() || cat.isBlank() || text.isBlank() || src.isBlank()) return showToast(t("أكمل حقول الدعاء قبل الحفظ.", "Complete all dua fields before saving."))
                val items = _uiState.value.appState.duaItems.toMutableList()
                val existingIdx = items.indexOfFirst { it.sourceShareId == shareId }
                val entry = DuaItem(
                    id = if (existingIdx >= 0) items[existingIdx].id else "dua-${UUID.randomUUID().toString().take(8)}",
                    title = title, category = cat, text = text, source = src, sourceShareId = shareId
                )
                if (existingIdx >= 0) items[existingIdx] = entry else items.add(0, entry)
                updateAppState { it.copy(duaItems = items) }
                viewModelScope.launch(Dispatchers.IO) { repository.saveDuaItems(items) }
            }
            "dhikr" -> {
                val name = fields["name"]?.trim().orEmpty()
                val goal = fields["goal"]?.toIntOrNull() ?: 0
                if (name.isBlank() || goal < 1) return showToast(t("أدخل اسم الذكر وهدفًا صحيحًا.", "Enter a valid dhikr name and goal."))
                val counters = _uiState.value.appState.dhikrCounters.toMutableList()
                val existingIdx = counters.indexOfFirst { it.sourceShareId == shareId }
                val old = counters.getOrNull(existingIdx)
                val entry = DhikrCounter(
                    id = old?.id ?: "counter-${UUID.randomUUID().toString().take(8)}",
                    name = name.take(120), goal = goal, count = old?.count ?: 0, total = old?.total ?: 0,
                    activityDates = old?.activityDates.orEmpty(), day = ArabicFormatting.todayKey(),
                    createdAt = old?.createdAt ?: Instant.now().toString(), sourceShareId = shareId
                )
                if (existingIdx >= 0) counters[existingIdx] = entry else counters.add(0, entry)
                updateAppState { it.copy(dhikrCounters = counters) }
                viewModelScope.launch(Dispatchers.IO) { repository.saveDhikrCounters(counters) }
            }
        }
        viewModelScope.launch {
            initialLoadComplete.await()
            WirdSyncBus.sharesMutex.withLock {
                val updatedShares = withContext(Dispatchers.IO) {
                    val diskShares = repository.loadAppState().shares
                    val next = diskShares.map { if (it.id == shareId) it.copy(savedTo = destination) else it }
                    repository.saveShares(next)
                    next
                }
                updateAppState { it.copy(shares = updatedShares) }
                WirdSyncBus.notifySharesChanged()
            }
        }
        showToast(t("حُفظت نسخة في ${destLabels[destination]}.", "Saved a copy to ${destLabels[destination]}."))
    }

    private fun removeCopyFromSection(shareId: String, section: String) {
        when (section) {
            "ideas" -> {
                val next = _uiState.value.appState.ideaNotes.filterNot { it.sourceShareId == shareId }
                updateAppState { it.copy(ideaNotes = next) }
                viewModelScope.launch(Dispatchers.IO) { repository.saveIdeaNotes(next) }
            }
            "dua" -> {
                val removedIds = _uiState.value.appState.duaItems.filter { it.sourceShareId == shareId }.map { it.id }.toSet()
                val next = _uiState.value.appState.duaItems.filterNot { it.id in removedIds }
                val orphaned = _uiState.value.appState.reminders.filter { it.kind == "dua" && it.itemId in removedIds }
                orphaned.forEach { ReminderScheduler.cancelReminder(context, it.id) }
                val nextReminders = _uiState.value.appState.reminders.filterNot { it.kind == "dua" && it.itemId in removedIds }
                updateAppState { it.copy(duaItems = next, reminders = nextReminders) }
                viewModelScope.launch(Dispatchers.IO) {
                    repository.saveDuaItems(next)
                    if (orphaned.isNotEmpty()) repository.saveReminders(nextReminders)
                }
            }
            "dhikr" -> {
                val removedIds = _uiState.value.appState.dhikrCounters.filter { it.sourceShareId == shareId }.map { it.id }.toSet()
                val next = _uiState.value.appState.dhikrCounters.filterNot { it.id in removedIds }
                val orphaned = _uiState.value.appState.reminders.filter { it.kind == "dhikr" && it.itemId in removedIds }
                orphaned.forEach { ReminderScheduler.cancelReminder(context, it.id) }
                val nextReminders = _uiState.value.appState.reminders.filterNot { it.kind == "dhikr" && it.itemId in removedIds }
                updateAppState { it.copy(dhikrCounters = next, reminders = nextReminders) }
                viewModelScope.launch(Dispatchers.IO) {
                    repository.saveDhikrCounters(next)
                    if (orphaned.isNotEmpty()) repository.saveReminders(nextReminders)
                }
            }
        }
    }

    // ---- Hadiths ----
    fun setHadithLayout(layout: String) {
        if (layout in listOf("grid", "list", "stories")) {
            _uiState.update { it.copy(hadithLayout = layout) }
        }
    }

    fun toggleHadithFavorite(id: String) {
        vibrate("favorite")
        val set = _uiState.value.appState.hadithFavorites.toMutableSet()
        val added = if (id in set) {
            set.remove(id); false
        } else {
            set.add(id); true
        }
        val updated = set.toList()
        updateAppState { it.copy(hadithFavorites = updated) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveHadithFavorites(updated) }
        showToast(if (added) t("حُفظ الحديث في المفضلة.", "Hadith saved to favorites.") else t("أُزيل الحديث من المفضلة.", "Hadith removed from favorites."))
    }

    fun addCustomHadith(text: String, narrator: String, category: String, sourcesText: String, grade: String): Boolean {
        val cleanText = text.trim()
        if (cleanText.isBlank()) {
            showToast(t("أدخل نص الحديث.", "Enter the hadith text."))
            return false
        }
        val normalizedNew = ArabicFormatting.stripArabicDiacritics(cleanText)
        val bundled = _uiState.value.hadithCatalog.categories.flatMap { it.hadiths }
        val custom = _uiState.value.appState.hadithsCustom
        if ((bundled + custom).any { ArabicFormatting.stripArabicDiacritics(it.text) == normalizedNew }) {
            showToast(t("هذا الحديث مضاف مسبقًا في مجموعة الأحاديث.", "This hadith already exists in the collection."))
            return false
        }
        val parsedSources = sourcesText.lines().mapNotNull { line ->
            val trimmed = line.trim()
            if (trimmed.isBlank()) null
            else {
                val parts = trimmed.split("·", "-", limit = 2).map { it.trim() }
                HadithSource(parts.firstOrNull().orEmpty(), parts.getOrNull(1).orEmpty())
            }
        }
        val newItem = HadithItem(
            id = "hadith-${UUID.randomUUID().toString().take(8)}",
            category = category.trim().ifBlank { t("الأحاديث المضافة", "Added Hadiths") },
            text = cleanText,
            narrator = narrator.trim(),
            sources = parsedSources,
            grade = grade.trim(),
            addedAt = Instant.now().toString()
        )
        val next = listOf(newItem) + custom
        updateAppState { it.copy(hadithsCustom = next) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveHadithsCustom(next) }
        showToast(t("تم حفظ الحديث على هذا الجهاز.", "Hadith saved on this device."))
        return true
    }

    fun editCustomHadith(id: String, text: String, narrator: String, category: String, sourcesText: String, grade: String): Boolean {
        val cleanText = text.trim()
        if (cleanText.isBlank()) {
            showToast(t("أدخل نص الحديث.", "Enter the hadith text."))
            return false
        }
        val parsedSources = sourcesText.lines().mapNotNull { line ->
            val trimmed = line.trim()
            if (trimmed.isBlank()) null
            else {
                val parts = trimmed.split("·", "-", limit = 2).map { it.trim() }
                HadithSource(parts.firstOrNull().orEmpty(), parts.getOrNull(1).orEmpty())
            }
        }
        val next = _uiState.value.appState.hadithsCustom.map { item ->
            if (item.id == id) item.copy(
                category = category.trim().ifBlank { t("الأحاديث المضافة", "Added Hadiths") },
                text = cleanText,
                narrator = narrator.trim(),
                sources = parsedSources,
                grade = grade.trim()
            ) else item
        }
        updateAppState { it.copy(hadithsCustom = next) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveHadithsCustom(next) }
        showToast(t("تم تحديث الحديث.", "Hadith updated."))
        return true
    }

    fun deleteCustomHadith(id: String) {
        val next = _uiState.value.appState.hadithsCustom.filterNot { it.id == id }
        val nextFavs = _uiState.value.appState.hadithFavorites.filterNot { it == id }
        updateAppState { it.copy(hadithsCustom = next, hadithFavorites = nextFavs) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveHadithsCustom(next)
            repository.saveHadithFavorites(nextFavs)
        }
        showToast(t("تم حذف الحديث.", "Hadith deleted."))
    }

    // ---- Profile ----
    fun saveProfile(updated: UserProfile, toast: String? = t("تم حفظ بطاقة التعريف.", "Profile card saved.")) {
        vibrate("success")
        updateAppState { it.copy(profile = updated) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveProfile(updated) }
        if (!toast.isNullOrBlank()) showToast(toast)
    }

    fun setProfilePhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            val encoded = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val bmp = BitmapFactory.decodeStream(stream) ?: return@use null
                        val maxDim = maxOf(bmp.width, bmp.height).coerceAtLeast(1)
                        val scale = (640f / maxDim).coerceAtMost(1f)
                        val w = (bmp.width * scale).toInt().coerceAtLeast(1)
                        val h = (bmp.height * scale).toInt().coerceAtLeast(1)
                        val resized = Bitmap.createScaledBitmap(bmp, w, h, true)
                        val baos = ByteArrayOutputStream()
                        resized.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                        "data:image/jpeg;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    }
                }.getOrNull()
            }
            if (encoded.isNullOrBlank()) {
                showToast(t("تعذرت معالجة الصورة المختارة.", "Could not process selected photo."))
            } else {
                val next = _uiState.value.appState.profile.copy(photo = encoded)
                saveProfile(next, toast = t("تم تحديث الصورة الشخصية", "Profile photo updated"))
            }
        }
    }

    fun removeProfilePhoto() {
        val next = _uiState.value.appState.profile.copy(photo = "")
        saveProfile(next, toast = t("تمت إزالة الصورة الشخصية", "Profile photo removed"))
    }

    // ---- Reminders ----
    fun openReminderDialog(kind: String, itemId: String) {
        var title = t("تذكير", "Reminder")
        var body = t("لديك تذكير جديد.", "You have a new reminder.")
        when (kind) {
            "dhikr" -> _uiState.value.appState.dhikrCounters.firstOrNull { it.id == itemId }?.let {
                title = it.name
                body = t("ذكر محفوظ: ${it.name}.", "Saved dhikr: ${it.name}.")
            }
            "dua" -> _uiState.value.appState.duaItems.firstOrNull { it.id == itemId }?.let {
                title = it.title
                body = it.text
            }
        }
        _uiState.update { it.copy(reminderDialog = ReminderDialogTarget(kind, itemId, title, body)) }
    }

    fun dismissReminderDialog() {
        _uiState.update { it.copy(reminderDialog = null) }
    }

    fun saveItemReminder(kind: String, itemId: String, title: String, body: String, mode: String, minutes: Int, customTime: String) {
        val triggerAt = when (mode) {
            "now" -> Instant.now()
            "custom" -> {
                val clean = customTime.trim()
                val parsed = runCatching { LocalTime.parse(clean, DateTimeFormatter.ofPattern("H:mm")) }.getOrNull()
                    ?: runCatching { LocalTime.parse(clean) }.getOrNull()
                if (parsed == null) {
                    showToast(t("أدخل الوقت بصيغة صحيحة مثل 08:30 أو 20:00.", "Enter a valid time like 08:30 or 20:00."))
                    return
                }
                var dt = LocalDateTime.of(LocalDate.now(), parsed)
                if (!dt.isAfter(LocalDateTime.now())) dt = dt.plusDays(1)
                dt.atZone(ZoneId.systemDefault()).toInstant()
            }
            else -> Instant.now().plusSeconds(minutes.coerceAtLeast(1) * 60L)
        }
        val oldReminders = _uiState.value.appState.reminders.filter { it.kind == kind && it.itemId == itemId }
        oldReminders.forEach { ReminderScheduler.cancelReminder(context, it.id) }

        val reminder = ReminderItem(
            id = "reminder-${UUID.randomUUID().toString().take(8)}",
            kind = kind,
            title = title,
            body = body,
            section = kind,
            itemId = itemId,
            enabled = true,
            triggerAt = triggerAt.toString(),
            createdAt = Instant.now().toString()
        )
        val filtered = _uiState.value.appState.reminders.filterNot { it.kind == kind && it.itemId == itemId }
        val updated = listOf(reminder) + filtered
        updateAppState { it.copy(reminders = updated) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveReminders(updated) }
        if (mode == "now") {
            NotificationHelper.showNotification(context, title, body, kind, reminder.id.hashCode())
        } else {
            ReminderScheduler.scheduleReminder(context, reminder)
        }
        dismissReminderDialog()
        showToast(if (mode == "now") t("أُرسل التذكير.", "Reminder sent.") else t("تم حفظ وتفعيل التذكير.", "Reminder saved and enabled."))
    }

    fun disableItemReminder(kind: String, itemId: String) {
        val target = _uiState.value.appState.reminders.filter { it.kind == kind && it.itemId == itemId }
        target.forEach { ReminderScheduler.cancelReminder(context, it.id) }
        val updated = _uiState.value.appState.reminders.filterNot { it.kind == kind && it.itemId == itemId }
        updateAppState { it.copy(reminders = updated) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveReminders(updated) }
        dismissReminderDialog()
        showToast(t("تم إيقاف التذكير", "Reminder turned off"))
    }

    fun sendTestNotification() {
        val ok = NotificationHelper.showNotification(
            context,
            t("تجربة إشعارات وِرد", "Wird Test Notification"),
            t("تصل التذكيرات الآن مباشرة إلى إشعارات الهاتف.", "Reminders are delivered directly to your device."),
            "settings"
        )
        showToast(if (ok) t("أُرسل الإشعار التجريبي.", "Test notification sent.") else t("اسمح بإشعارات النظام أولًا من الإعدادات.", "Enable system notifications first in Settings."))
    }

    // ---- Settings & Preferences ----
    fun updatePreferences(syncWorkers: Boolean = true, transform: (AppPreferences) -> AppPreferences) {
        val next = transform(_uiState.value.appState.preferences)
        updateAppState { it.copy(preferences = next) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.savePreferences(next)
            if (syncWorkers) {
                ReminderScheduler.syncPeriodicCategoryWorkers(context, next.notificationSettings)
            }
        }
    }

    fun moveHomeSection(id: String, direction: Int) {
        val prefs = _uiState.value.appState.preferences
        val selected = WirdRoute.enabledEntries.filter { it != WirdRoute.HOME && it != WirdRoute.SETTINGS && it.id in prefs.homeSections }.map { it.id }
        val order = (prefs.homeOrder.filter { it in selected } + selected.filter { it !in prefs.homeOrder }).toMutableList()
        val idx = order.indexOf(id)
        val nextIdx = idx + direction
        if (idx >= 0 && nextIdx in order.indices) {
            val tmp = order[idx]
            order[idx] = order[nextIdx]
            order[nextIdx] = tmp
            updatePreferences(syncWorkers = false) { it.copy(homeSort = "manual", homeOrder = order) }
        }
    }
}
