package com.wird.ibadah

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wird.ibadah.data.WirdRepository
import com.wird.ibadah.domain.AchievementEngine
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.DailyPlanLogic
import com.wird.ibadah.domain.DuaTrackingLogic
import com.wird.ibadah.domain.NightWorshipLogic
import com.wird.ibadah.domain.ThematicVerses
import com.wird.ibadah.model.*
import com.wird.ibadah.network.AiAgentClient
import com.wird.ibadah.network.PrayerTimesClient
import com.wird.ibadah.network.QuranApiClient
import com.wird.ibadah.system.ConnectivityObserver
import com.wird.ibadah.system.HapticsHelper
import com.wird.ibadah.system.NotificationHelper
import com.wird.ibadah.system.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID

data class ContextMenuTarget(val type: String, val itemId: String)

data class ReminderDialogTarget(val kind: String, val itemId: String, val title: String, val body: String)

data class AiUiState(
    val agents: List<AiAgent> = emptyList(),
    val selectedAgentId: String = "",
    val selectedChatId: String = "",
    val googleConfigured: Boolean = false,
    val openRouterConfigured: Boolean = false,
    val modelsByProvider: Map<String, List<AiModelInfo>> = emptyMap(),
    val draftAttachments: List<Pair<Uri, AiAttachment>> = emptyList(),
    val draftMessageText: String = "",
    val isSending: Boolean = false,
    val thinkingElapsedSeconds: Int = 0,
    val editingAgent: AiAgent? = null,
    val agentSaveStatus: String = ""
)

data class PrivateWorshipUiState(
    val loading: Boolean = false,
    val error: String = "",
    val schedules: Map<String, PrayerSchedule> = emptyMap(),
    val nightWindow: NightWindow? = null,
    val blackoutMode: Boolean = false,
    val nowEpochMillis: Long = System.currentTimeMillis()
)

data class WirdUiState(
    val appState: AppState = AppState(),
    val currentRoute: WirdRoute = WirdRoute.HOME,
    val routeHistory: List<WirdRoute> = emptyList(),
    val connectionStatus: ConnectionStatus = ConnectionStatus.CHECKING,
    val toastMessage: String? = null,
    val sectionsPickerOpen: Boolean = false,
    val contextMenu: ContextMenuTarget? = null,
    val reminderDialog: ReminderDialogTarget? = null,
    val thematicGroups: List<ThematicVerseGroup> = ThematicVerses.embeddedGroups,
    val featuredVerse: QuranVerse = ThematicVerses.pickVerse(ThematicVerses.embeddedGroups),
    val hadithCatalog: HadithCatalog = HadithCatalog(),
    val hadithLayout: String = "grid",
    val calendarSelectedDate: String = ArabicFormatting.todayKey(),
    val calendarVisibleMonth: YearMonth = YearMonth.now(),
    val dailyPlanDate: String = ArabicFormatting.todayKey(),
    val privateStats: PrivateWorshipStats = PrivateWorshipStats(),
    val privateWorship: PrivateWorshipUiState = PrivateWorshipUiState(),
    val ai: AiUiState = AiUiState(),
    val hasNotificationPermission: Boolean = true
)

class WirdViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    val repository = WirdRepository(context)
    private val quranClient = QuranApiClient(repository)
    private val prayerClient = PrayerTimesClient(repository)
    private val aiClient = AiAgentClient(context, repository)
    private val haptics = HapticsHelper(context)
    private val connectivity = ConnectivityObserver(context)

    private val _uiState = MutableStateFlow(WirdUiState())
    val uiState: StateFlow<WirdUiState> = _uiState.asStateFlow()

    private var knownAchievementIds: MutableSet<String>? = null
    private var activeUsageSession: UsageSession? = null
    private var usageLastTickMillis: Long = System.currentTimeMillis()

    init {
        loadInitialData()
        observeConnectivity()
        startBackgroundTickers()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) { repository.loadAppState() }
            val hadiths = withContext(Dispatchers.IO) { repository.loadBundledHadiths() }
            val agents = withContext(Dispatchers.IO) { repository.readAiAgents() }
            val gKey = withContext(Dispatchers.IO) { repository.readAiKey("google") }
            val oKey = withContext(Dispatchers.IO) { repository.readAiKey("openrouter") }
            val pStats = withContext(Dispatchers.IO) { repository.computePrivateStats() }
            val cachedVerses = withContext(Dispatchers.IO) { repository.loadCachedThematicVerses() }
            val groups = cachedVerses ?: ThematicVerses.embeddedGroups

            val earned = AchievementEngine.generateAchievements(loaded).filter { it.done }.map { it.id }
            val history = (loaded.achievementBadges + earned).distinct().sorted()
            knownAchievementIds = history.toMutableSet()
            val syncedLoaded = if (history != loaded.achievementBadges) {
                loaded.copy(achievementBadges = history).also {
                    withContext(Dispatchers.IO) { repository.saveAchievementBadges(history) }
                }
            } else loaded

            val featured = ThematicVerses.pickVerse(groups)
            _uiState.update {
                it.copy(
                    appState = syncedLoaded,
                    thematicGroups = groups,
                    featuredVerse = featured,
                    hadithCatalog = hadiths,
                    privateStats = pStats,
                    hasNotificationPermission = NotificationHelper.hasNotificationPermission(context),
                    ai = it.ai.copy(
                        agents = agents,
                        selectedAgentId = agents.firstOrNull()?.id.orEmpty(),
                        selectedChatId = syncedLoaded.aiChats.firstOrNull()?.id.orEmpty(),
                        googleConfigured = gKey.isNotBlank(),
                        openRouterConfigured = oKey.isNotBlank()
                    )
                )
            }

            startUsageSession(syncedLoaded)
            withContext(Dispatchers.IO) {
                ReminderScheduler.rescheduleAll(context)
            }

            // Background fetch of full 389 thematic verses + AI model lists + Prayer times
            launch {
                val remoteGroups = quranClient.loadThematicVerses()
                if (remoteGroups.sumOf { g -> g.verses.size } >= 300) {
                    _uiState.update { st ->
                        st.copy(
                            thematicGroups = remoteGroups,
                            featuredVerse = ThematicVerses.pickVerse(remoteGroups)
                        )
                    }
                }
            }
            if (gKey.isNotBlank()) launch { refreshAiModels("google", silent = true) }
            if (oKey.isNotBlank()) launch { refreshAiModels("openrouter", silent = true) }
        }
    }

    private fun observeConnectivity() {
        viewModelScope.launch {
            connectivity.observeStatus().collect { status ->
                _uiState.update { it.copy(connectionStatus = status) }
            }
        }
    }

    private fun startBackgroundTickers() {
        // 1-second ticker for Night Worship timers & countdowns + 15-second usage flush
        viewModelScope.launch {
            var usageCounter = 0
            while (true) {
                delay(1000L)
                val now = System.currentTimeMillis()
                val sessions = _uiState.value.appState.nightSessions
                val active = sessions.firstOrNull { it.status == "active" }
                if (active != null) {
                    val synced = NightWorshipLogic.syncForFajr(active, Instant.ofEpochMilli(now))
                    if (synced != active) {
                        val updatedList = sessions.map { if (it.id == synced.id) synced else it }
                        updateAppState { it.copy(nightSessions = updatedList) }
                        withContext(Dispatchers.IO) { repository.saveNightSessions(updatedList) }
                        showToast("انتهت جلسة العبادة الليلية عند الفجر المحدد.")
                    }
                }
                _uiState.update { it.copy(privateWorship = it.privateWorship.copy(nowEpochMillis = now)) }

                usageCounter++
                if (usageCounter >= 15) {
                    usageCounter = 0
                    tickUsage(forcePersist = true)
                }
            }
        }
    }

    fun refreshNotificationPermissionState() {
        _uiState.update { it.copy(hasNotificationPermission = NotificationHelper.hasNotificationPermission(context)) }
    }

    fun vibrate(pattern: String = "tap") {
        haptics.vibrate(pattern, _uiState.value.appState.preferences.haptics)
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
        viewModelScope.launch {
            delay(2200L)
            _uiState.update { if (it.toastMessage == message) it.copy(toastMessage = null) else it }
        }
    }

    fun copyToClipboard(label: String, text: String, feedback: String = "تم النسخ") {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        vibrate("tap")
        showToast(feedback)
    }

    // ---- Navigation ----
    fun navigate(route: WirdRoute) {
        val prev = _uiState.value.currentRoute
        if (prev == route) {
            _uiState.update { it.copy(sectionsPickerOpen = false) }
            return
        }
        vibrate("tap")
        recordUsageRoute(route.id)
        _uiState.update {
            it.copy(
                currentRoute = route,
                routeHistory = (it.routeHistory + prev).takeLast(20),
                sectionsPickerOpen = false
            )
        }
        if (route == WirdRoute.PRIVATE_WORSHIP) refreshNightSchedules()
        if (route == WirdRoute.PROFILE) refreshPrivateStats()
    }

    fun navigateBack(): Boolean {
        val state = _uiState.value
        if (state.privateWorship.blackoutMode) {
            setBlackoutMode(false)
            return true
        }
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
        if (state.routeHistory.isNotEmpty()) {
            val prev = state.routeHistory.last()
            recordUsageRoute(prev.id)
            _uiState.update { it.copy(currentRoute = prev, routeHistory = it.routeHistory.dropLast(1)) }
            return true
        }
        if (state.currentRoute != WirdRoute.HOME) {
            navigate(WirdRoute.HOME)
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
        _uiState.update { current ->
            val nextApp = transform(current.appState)
            val earned = AchievementEngine.generateAchievements(nextApp).filter { it.done }
            val newlyEarned = knownAchievementIds?.let { known ->
                earned.filter { it.id !in known }
            }.orEmpty()
            earned.forEach { knownAchievementIds?.add(it.id) }
            val mergedBadges = (nextApp.achievementBadges + earned.map { it.id }).distinct().sorted()
            val finalApp = if (mergedBadges != nextApp.achievementBadges) {
                viewModelScope.launch(Dispatchers.IO) { repository.saveAchievementBadges(mergedBadges) }
                nextApp.copy(achievementBadges = mergedBadges)
            } else nextApp

            if (newlyEarned.size == 1) {
                showToast("إنجاز جديد: ${newlyEarned[0].title}")
            } else if (newlyEarned.size > 1) {
                val names = newlyEarned.take(2).joinToString("، ") { it.title }
                val extra = if (newlyEarned.size > 2) " و${newlyEarned.size - 2} أخرى" else ""
                showToast("إنجازات جديدة: $names$extra")
            }
            current.copy(appState = finalApp)
        }
    }

    // ---- Usage Analytics ----
    private fun startUsageSession(state: AppState) {
        val now = Instant.now()
        val dayKey = ArabicFormatting.todayKey()
        val oldDays = state.usageRecords.days.toMutableMap()
        val oldDay = oldDays[dayKey] ?: UsageDay()
        oldDays[dayKey] = oldDay.copy(
            visits = oldDay.visits + 1,
            routeVisits = oldDay.routeVisits + ("home" to ((oldDay.routeVisits["home"] ?: 0) + 1))
        )
        val session = UsageSession(
            startedAt = now.toString(),
            routeVisits = mapOf("home" to 1)
        )
        activeUsageSession = session
        usageLastTickMillis = System.currentTimeMillis()
        val closedPrevious = state.usageRecords.sessions.map {
            if (it.endedAt.isBlank()) it.copy(endedAt = now.toString()) else it
        }
        val nextRecords = state.usageRecords.copy(
            days = oldDays,
            sessions = (listOf(session) + closedPrevious).take(500)
        )
        _uiState.update { it.copy(appState = it.appState.copy(usageRecords = nextRecords)) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveUsageRecords(nextRecords)
            repository.appendAiActivity("app_opened", "app", "")
        }
    }

    private fun tickUsage(forcePersist: Boolean = false) {
        val session = activeUsageSession ?: return
        val now = System.currentTimeMillis()
        val elapsed = ((now - usageLastTickMillis) / 1000L).coerceIn(0L, 90L)
        usageLastTickMillis = now
        if (elapsed <= 0L) return
        val route = _uiState.value.currentRoute.id
        val dayKey = ArabicFormatting.todayKey()

        val updatedSession = session.copy(
            seconds = session.seconds + elapsed,
            routeSeconds = session.routeSeconds + (route to ((session.routeSeconds[route] ?: 0L) + elapsed))
        )
        activeUsageSession = updatedSession

        val rec = _uiState.value.appState.usageRecords
        val days = rec.days.toMutableMap()
        val day = days[dayKey] ?: UsageDay()
        days[dayKey] = day.copy(
            seconds = day.seconds + elapsed,
            routeSeconds = day.routeSeconds + (route to ((day.routeSeconds[route] ?: 0L) + elapsed))
        )
        val nextSessions = listOf(updatedSession) + rec.sessions.drop(1)
        val nextRec = rec.copy(days = days, sessions = nextSessions)
        _uiState.update { it.copy(appState = it.appState.copy(usageRecords = nextRec)) }
        if (forcePersist) {
            viewModelScope.launch(Dispatchers.IO) { repository.saveUsageRecords(nextRec) }
        }
    }

    private fun recordUsageRoute(route: String) {
        tickUsage()
        val session = activeUsageSession ?: return
        val dayKey = ArabicFormatting.todayKey()
        val now = Instant.now().toString()
        val event = UsageEvent(at = now, route = route, kind = "page", value = route)
        val updatedSession = session.copy(
            routeVisits = session.routeVisits + (route to ((session.routeVisits[route] ?: 0) + 1)),
            events = (session.events + event).takeLast(120)
        )
        activeUsageSession = updatedSession

        val rec = _uiState.value.appState.usageRecords
        val days = rec.days.toMutableMap()
        val day = days[dayKey] ?: UsageDay()
        days[dayKey] = day.copy(
            routeVisits = day.routeVisits + (route to ((day.routeVisits[route] ?: 0) + 1))
        )
        val nextRec = rec.copy(days = days, sessions = listOf(updatedSession) + rec.sessions.drop(1))
        _uiState.update { it.copy(appState = it.appState.copy(usageRecords = nextRec)) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveUsageRecords(nextRec) }
    }

    fun recordUsageAction(action: String) {
        tickUsage()
        val session = activeUsageSession ?: return
        val dayKey = ArabicFormatting.todayKey()
        val route = _uiState.value.currentRoute.id
        val event = UsageEvent(at = Instant.now().toString(), route = route, kind = "action", value = action)
        val updatedSession = session.copy(events = (session.events + event).takeLast(120))
        activeUsageSession = updatedSession

        val rec = _uiState.value.appState.usageRecords
        val days = rec.days.toMutableMap()
        val day = days[dayKey] ?: UsageDay()
        days[dayKey] = day.copy(actions = day.actions + (action to ((day.actions[action] ?: 0) + 1)))
        val nextRec = rec.copy(days = days, sessions = listOf(updatedSession) + rec.sessions.drop(1))
        _uiState.update { it.copy(appState = it.appState.copy(usageRecords = nextRec)) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveUsageRecords(nextRec) }
    }

    // ---- Home & Quran Favorites ----
    fun nextHomeVerse() {
        vibrate("tap")
        val current = _uiState.value.featuredVerse
        val next = ThematicVerses.pickVerse(_uiState.value.thematicGroups, "${current.surah}:${current.ayah}")
        _uiState.update { it.copy(featuredVerse = next) }
    }

    fun toggleVerseFavorite(reference: String) {
        vibrate("favorite")
        val verse = ThematicVerses.findVerseByReference(_uiState.value.thematicGroups, reference)
            ?: _uiState.value.appState.quranFavorites.firstOrNull { it.id == reference }?.let {
                QuranVerse(it.text, it.surah, it.surahNumber, it.ayah, it.category)
            }
        if (verse == null) {
            showToast("تعذر العثور على نص الآية.")
            return
        }
        val exists = _uiState.value.appState.quranFavorites.any { it.id == reference }
        val updated = ThematicVerses.toggleFavorite(_uiState.value.appState.quranFavorites, verse)
        updateAppState { it.copy(quranFavorites = updated) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveQuranFavorites(updated) }
        showToast(if (exists) "أُزيلت الآية من المفضلة." else "أُضيفت الآية إلى المفضلة.")
    }

    // ---- Dhikr ----
    fun changeDhikrCount(id: String, delta: Int) {
        val list = _uiState.value.appState.dhikrCounters.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0) return
        val item = list[idx]
        val goal = item.goal.coerceAtLeast(1)
        if (delta > 0 && item.count >= goal) {
            showToast("اكتمل الهدف؛ أعد ضبط العداد من خياراته لبدء دورة جديدة.")
            return
        }
        val nextCount = (item.count + delta).coerceIn(0, goal)
        val applied = nextCount - item.count
        if (applied == 0) return
        vibrate(if (applied > 0) "count" else "tap")
        recordUsageAction(if (applied > 0) "count" else "undo-count")
        val today = ArabicFormatting.todayKey()
        val nextDates = if (applied > 0 && today !in item.activityDates) item.activityDates + today else item.activityDates
        list[idx] = item.copy(
            count = nextCount,
            total = (item.total + applied).coerceAtLeast(0),
            activityDates = nextDates
        )
        val nextArchived = (_uiState.value.appState.dhikrArchivedTotal + applied.coerceAtLeast(0)).coerceAtLeast(0)
        val nextDailyTotals = _uiState.value.appState.dhikrDailyTotals.toMutableMap()
        if (applied != 0) {
            nextDailyTotals[today] = ((nextDailyTotals[today] ?: 0) + applied).coerceAtLeast(0)
        }
        updateAppState {
            it.copy(dhikrCounters = list, dhikrArchivedTotal = nextArchived, dhikrDailyTotals = nextDailyTotals)
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveDhikrCounters(list)
            repository.saveDhikrArchivedTotal(nextArchived)
            repository.saveDhikrDailyTotals(nextDailyTotals)
        }
        if (nextCount == goal) {
            vibrate("success")
        }
    }

    fun addOrEditDhikr(name: String, goal: Int, editId: String? = null) {
        val cleanName = name.trim()
        if (cleanName.isBlank() || goal < 1) {
            showToast("أدخل اسم الذكر وهدفه")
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
            recordUsageAction("add-counter")
        } else {
            val idx = list.indexOfFirst { it.id == editId }
            if (idx >= 0) {
                val old = list[idx]
                list[idx] = old.copy(name = cleanName, goal = goal, count = old.count.coerceAtMost(goal))
            }
        }
        updateAppState { it.copy(dhikrCounters = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveDhikrCounters(list) }
    }

    fun resetDhikrCounter(id: String) {
        val list = _uiState.value.appState.dhikrCounters.map { if (it.id == id) it.copy(count = 0) else it }
        updateAppState { it.copy(dhikrCounters = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveDhikrCounters(list) }
    }

    fun deleteDhikrCounter(id: String) {
        val list = _uiState.value.appState.dhikrCounters.filterNot { it.id == id }
        updateAppState { it.copy(dhikrCounters = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveDhikrCounters(list) }
    }

    // ---- Dua ----
    fun addOrEditDua(title: String, category: String, text: String, source: String, editId: String? = null) {
        if (title.isBlank() || category.isBlank() || text.isBlank() || source.isBlank()) {
            showToast("أكمل جميع حقول الدعاء")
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
            recordUsageAction("add-dua")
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
        viewModelScope.launch(Dispatchers.IO) { repository.saveDuaItems(list) }
    }

    fun deleteDua(id: String) {
        val list = _uiState.value.appState.duaItems.filterNot { it.id == id }
        val favs = _uiState.value.appState.duaFavorites.filterNot { it == id }
        updateAppState { it.copy(duaItems = list, duaFavorites = favs) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveDuaItems(list)
            repository.saveDuaFavorites(favs)
        }
    }

    fun toggleDuaFavorite(id: String) {
        vibrate("favorite")
        recordUsageAction("favorite-dua")
        val set = _uiState.value.appState.duaFavorites.toMutableSet()
        if (id in set) set.remove(id) else set.add(id)
        val updated = set.toList()
        updateAppState { it.copy(duaFavorites = updated) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveDuaFavorites(updated) }
    }

    fun toggleDuaImportant(id: String) {
        vibrate("tap")
        recordUsageAction("toggle-dua-important")
        val updated = _uiState.value.appState.duaItems.map {
            if (it.id == id) DuaTrackingLogic.setDuaImportance(it, !it.important) else it
        }
        updateAppState { it.copy(duaItems = updated) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveDuaItems(updated) }
        val isNow = updated.firstOrNull { it.id == id }?.important == true
        showToast(if (isNow) "بدأ تتبع هذا الدعاء." else "أُلغي تتبع هذا الدعاء.")
    }

    fun markDuaRead(id: String) {
        vibrate("success")
        recordUsageAction("mark-dua-read")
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
        showToast("سُجّلت قراءة الدعاء في ${ArabicFormatting.formatIsoTime(now.toString())}.")
    }

    // ---- Challenges ----
    fun addOrEditChallenge(title: String, duration: Int, editId: String? = null) {
        if (title.isBlank() || duration < 1) {
            showToast("أدخل عنوان التحدي ومدته")
            return
        }
        val list = _uiState.value.appState.challenges.toMutableList()
        if (editId == null) {
            list.add(
                ChallengeItem(
                    id = "challenge-${UUID.randomUUID().toString().take(8)}",
                    title = title.trim(),
                    duration = duration
                )
            )
            recordUsageAction("add-challenge")
        } else {
            val idx = list.indexOfFirst { it.id == editId }
            if (idx >= 0) list[idx] = list[idx].copy(title = title.trim(), duration = duration)
        }
        updateAppState { it.copy(challenges = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveChallenges(list) }
    }

    fun toggleChallengeDoneToday(id: String) {
        vibrate("count")
        recordUsageAction("challenge-check")
        val today = ArabicFormatting.todayKey()
        val list = _uiState.value.appState.challenges.map { item ->
            if (item.id != id || item.paused) item
            else {
                val dates = item.dates.toMutableSet()
                if (today in dates) dates.remove(today) else dates.add(today)
                item.copy(dates = dates.toList())
            }
        }
        updateAppState { it.copy(challenges = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveChallenges(list) }
    }

    fun togglePauseChallenge(id: String) {
        recordUsageAction("toggle-pause-challenge")
        val list = _uiState.value.appState.challenges.map { if (it.id == id) it.copy(paused = !it.paused) else it }
        updateAppState { it.copy(challenges = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveChallenges(list) }
    }

    fun deleteChallenge(id: String) {
        val list = _uiState.value.appState.challenges.filterNot { it.id == id }
        updateAppState { it.copy(challenges = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveChallenges(list) }
    }

    // ---- Reflections ----
    fun addOrEditReflection(verse: String, reference: String, text: String, editId: String? = null) {
        if (verse.isBlank() || reference.isBlank()) {
            showToast("أدخل الآية ومصدرها")
            return
        }
        val list = _uiState.value.appState.reflections.toMutableList()
        if (editId == null) {
            list.add(
                0,
                ReflectionItem(
                    id = "reflection-${UUID.randomUUID().toString().take(8)}",
                    verse = verse.trim(),
                    reference = reference.trim(),
                    text = text.trim()
                )
            )
            recordUsageAction("add-reflection")
        } else {
            val idx = list.indexOfFirst { it.id == editId }
            if (idx >= 0) {
                list[idx] = list[idx].copy(verse = verse.trim(), reference = reference.trim(), text = text.trim())
            }
        }
        updateAppState { it.copy(reflections = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveReflections(list) }
    }

    fun updateReflectionText(id: String, text: String) {
        val list = _uiState.value.appState.reflections.map { if (it.id == id) it.copy(text = text) else it }
        updateAppState { it.copy(reflections = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveReflections(list) }
    }

    fun featureReflection(id: String) {
        val list = _uiState.value.appState.reflections.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx > 0) {
            val chosen = list.removeAt(idx)
            list.add(0, chosen)
            updateAppState { it.copy(reflections = list) }
            viewModelScope.launch(Dispatchers.IO) { repository.saveReflections(list) }
        }
    }

    fun deleteReflection(id: String) {
        val list = _uiState.value.appState.reflections.filterNot { it.id == id }
        updateAppState { it.copy(reflections = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveReflections(list) }
    }

    // ---- Calendar ----
    fun selectCalendarDate(dateKey: String) {
        recordUsageAction("select-date")
        _uiState.update { it.copy(calendarSelectedDate = dateKey) }
    }

    fun shiftCalendarMonth(delta: Long) {
        recordUsageAction(if (delta < 0) "month-prev" else "month-next")
        _uiState.update { it.copy(calendarVisibleMonth = it.calendarVisibleMonth.plusMonths(delta)) }
    }

    fun toggleCalendarActive(dateKey: String) {
        vibrate("tap")
        recordUsageAction("toggle-activity")
        val events = _uiState.value.appState.calendarEvents.toMutableMap()
        val day = events[dateKey] ?: CalendarDay()
        events[dateKey] = day.copy(active = !day.active)
        updateAppState { it.copy(calendarEvents = events) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveCalendarEvents(events) }
    }

    fun updateCalendarNote(dateKey: String, note: String) {
        val events = _uiState.value.appState.calendarEvents.toMutableMap()
        val day = events[dateKey] ?: CalendarDay()
        events[dateKey] = day.copy(note = note)
        updateAppState { it.copy(calendarEvents = events) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveCalendarEvents(events) }
    }

    fun addOrEditAppointment(
        dateKey: String,
        title: String,
        category: String,
        time: String,
        reason: String,
        editId: String? = null
    ) {
        if (dateKey.isBlank()) {
            showToast("اختر تاريخ الموعد")
            return
        }
        if (title.isBlank() && category.isBlank() && time.isBlank() && reason.isBlank()) {
            showToast("أضف معلومة واحدة على الأقل للموعد")
            return
        }
        val events = _uiState.value.appState.calendarEvents.toMutableMap()
        if (editId != null) {
            events.keys.toList().forEach { k ->
                val d = events[k] ?: return@forEach
                val filtered = d.appointments.filterNot { it.id == editId }
                if (filtered.size != d.appointments.size) {
                    if (filtered.isEmpty() && !d.active && d.note.isBlank() && d.title.isBlank()) events.remove(k)
                    else events[k] = d.copy(appointments = filtered)
                }
            }
        } else {
            recordUsageAction("add-calendar")
        }
        val appt = CalendarAppointment(
            id = editId ?: "event-${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            category = category.trim(),
            time = time.trim(),
            reason = reason.trim()
        )
        val targetDay = events[dateKey] ?: CalendarDay()
        events[dateKey] = targetDay.copy(appointments = targetDay.appointments + appt)
        updateAppState { it.copy(calendarEvents = events) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveCalendarEvents(events) }
    }

    fun deleteAppointment(id: String) {
        val events = _uiState.value.appState.calendarEvents.toMutableMap()
        events.keys.toList().forEach { k ->
            val d = events[k] ?: return@forEach
            val filtered = d.appointments.filterNot { it.id == id }
            if (filtered.size != d.appointments.size) {
                if (filtered.isEmpty() && !d.active && d.note.isBlank() && d.title.isBlank()) events.remove(k)
                else events[k] = d.copy(appointments = filtered)
            }
        }
        updateAppState { it.copy(calendarEvents = events) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveCalendarEvents(events) }
    }

    fun deleteCalendarDay(dateKey: String) {
        val events = _uiState.value.appState.calendarEvents.toMutableMap().apply { remove(dateKey) }
        updateAppState { it.copy(calendarEvents = events) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveCalendarEvents(events) }
    }

    // ---- Daily Plan ----
    fun selectDailyPlanDate(dateKey: String) {
        _uiState.update { it.copy(dailyPlanDate = dateKey) }
    }

    fun setDailyTaskStatus(taskId: String, status: String) {
        vibrate("tap")
        recordUsageAction("daily-plan-status")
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
            recordUsageAction("edit-daily-task")
        } else {
            tasks.add(task)
            recordUsageAction("add-daily-task")
        }
        val updated = plan.copy(tasks = tasks)
        updateAppState { it.copy(dailyPlan = updated) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveDailyPlan(updated) }
    }

    fun deleteDailyTask(taskId: String) {
        recordUsageAction("delete-daily-task")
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
    fun addIdeaNote(title: String, body: String) {
        if (title.isBlank()) {
            showToast("أدخل عنواناً للفكرة")
            return
        }
        recordUsageAction("add-note")
        val note = IdeaNote(
            id = "note-${UUID.randomUUID().toString().take(8)}",
            title = title.trim(),
            body = body.trim(),
            updatedAt = Instant.now().toString()
        )
        val list = listOf(note) + _uiState.value.appState.ideaNotes
        updateAppState { it.copy(ideaNotes = list) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveIdeaNotes(list) }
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
        recordUsageAction("pin-note")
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
        if (intent.action != Intent.ACTION_SEND && intent.action != Intent.ACTION_SEND_MULTIPLE) {
            val routeArg = intent.getStringExtra(NotificationHelper.EXTRA_ROUTE)
            if (!routeArg.isNullOrBlank()) navigate(WirdRoute.fromId(routeArg))
            return
        }
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                repository.ingestShareIntent(intent, context.contentResolver)
            }
            res.onSuccess { shareItem ->
                val updated = listOf(shareItem) + _uiState.value.appState.shares
                updateAppState { it.copy(shares = updated) }
                withContext(Dispatchers.IO) { repository.saveShares(updated) }
                navigate(WirdRoute.SHARES)
                showToast("تم حفظ المشاركة في مشاركاتي.")
            }.onFailure { err ->
                showToast(err.message ?: "تعذر استلام المشاركة.")
            }
        }
    }

    fun deleteShare(shareId: String) {
        viewModelScope.launch {
            val remaining = withContext(Dispatchers.IO) {
                repository.deleteShareWithMedia(shareId, _uiState.value.appState.shares)
            }
            updateAppState { it.copy(shares = remaining) }
            showToast("حُذفت المشاركة ومرفقاتها.")
        }
    }

    fun openSharedAttachment(attachmentId: String, mimeType: String) {
        val file = repository.sharedMediaFile(attachmentId) ?: return showToast("الملف غير موجود")
        if (!file.exists()) return showToast("الملف غير موجود")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType.ifBlank { "*/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(viewIntent) }.onFailure { showToast("لا يوجد تطبيق لفتح هذا النوع من الملفات") }
    }

    fun saveShareToSection(
        shareId: String,
        destination: String,
        fields: Map<String, String>
    ) {
        val share = _uiState.value.appState.shares.firstOrNull { it.id == shareId }
            ?: return showToast("تعذر العثور على المشاركة.")
        val destLabels = mapOf("ideas" to "مسودة الأفكار", "dua" to "الأدعية", "dhikr" to "المسبحة", "reflections" to "التأملات")

        // Remove previous copy from old section if destination changed
        val prevDest = share.savedTo
        if (prevDest != destination && prevDest in destLabels) {
            removeCopyFromSection(shareId, prevDest)
        }

        if (destination == "shares") {
            val updatedShares = _uiState.value.appState.shares.map { if (it.id == shareId) it.copy(savedTo = "shares") else it }
            updateAppState { it.copy(shares = updatedShares) }
            viewModelScope.launch(Dispatchers.IO) { repository.saveShares(updatedShares) }
            showToast("ستبقى المشاركة في قسم مشاركاتي فقط.")
            return
        }

        when (destination) {
            "ideas" -> {
                val title = fields["title"]?.trim().orEmpty()
                if (title.isBlank()) return showToast("أدخل عنوان المسودة.")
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
                if (title.isBlank() || cat.isBlank() || text.isBlank() || src.isBlank()) return showToast("أكمل حقول الدعاء قبل الحفظ.")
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
                if (name.isBlank() || goal < 1) return showToast("أدخل اسم الذكر وهدفًا صحيحًا.")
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
            "reflections" -> {
                val verse = fields["verse"]?.trim().orEmpty()
                val ref = fields["reference"]?.trim().orEmpty()
                if (verse.isBlank() || ref.isBlank()) return showToast("أدخل المقطع ومرجعه قبل الحفظ.")
                val list = _uiState.value.appState.reflections.toMutableList()
                val existingIdx = list.indexOfFirst { it.sourceShareId == shareId }
                val entry = ReflectionItem(
                    id = if (existingIdx >= 0) list[existingIdx].id else "reflection-${UUID.randomUUID().toString().take(8)}",
                    verse = verse, reference = ref, text = fields["text"].orEmpty(), sourceShareId = shareId
                )
                if (existingIdx >= 0) list[existingIdx] = entry else list.add(0, entry)
                updateAppState { it.copy(reflections = list) }
                viewModelScope.launch(Dispatchers.IO) { repository.saveReflections(list) }
            }
        }
        val updatedShares = _uiState.value.appState.shares.map { if (it.id == shareId) it.copy(savedTo = destination) else it }
        updateAppState { it.copy(shares = updatedShares) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveShares(updatedShares) }
        showToast("حُفظت نسخة في ${destLabels[destination]}.")
    }

    private fun removeCopyFromSection(shareId: String, section: String) {
        when (section) {
            "ideas" -> {
                val next = _uiState.value.appState.ideaNotes.filterNot { it.sourceShareId == shareId }
                updateAppState { it.copy(ideaNotes = next) }
                viewModelScope.launch(Dispatchers.IO) { repository.saveIdeaNotes(next) }
            }
            "dua" -> {
                val next = _uiState.value.appState.duaItems.filterNot { it.sourceShareId == shareId }
                updateAppState { it.copy(duaItems = next) }
                viewModelScope.launch(Dispatchers.IO) { repository.saveDuaItems(next) }
            }
            "dhikr" -> {
                val next = _uiState.value.appState.dhikrCounters.filterNot { it.sourceShareId == shareId }
                updateAppState { it.copy(dhikrCounters = next) }
                viewModelScope.launch(Dispatchers.IO) { repository.saveDhikrCounters(next) }
            }
            "reflections" -> {
                val next = _uiState.value.appState.reflections.filterNot { it.sourceShareId == shareId }
                updateAppState { it.copy(reflections = next) }
                viewModelScope.launch(Dispatchers.IO) { repository.saveReflections(next) }
            }
        }
    }

    // ---- Hadiths ----
    fun setHadithLayout(layout: String) {
        if (layout in listOf("grid", "list", "stories")) {
            recordUsageAction("hadith-layout")
            _uiState.update { it.copy(hadithLayout = layout) }
        }
    }

    fun addCustomHadith(text: String, narrator: String, category: String, sourcesText: String, grade: String) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return showToast("أدخل نص الحديث.")
        val normalizedNew = ArabicFormatting.stripArabicDiacritics(cleanText)
        val bundled = _uiState.value.hadithCatalog.categories.flatMap { it.hadiths }
        val custom = _uiState.value.appState.hadithsCustom
        if ((bundled + custom).any { ArabicFormatting.stripArabicDiacritics(it.text) == normalizedNew }) {
            return showToast("هذا الحديث مضاف مسبقًا في مجموعة الأحاديث.")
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
            category = category.trim().ifBlank { "الأحاديث المضافة" },
            text = cleanText,
            narrator = narrator.trim(),
            sources = parsedSources,
            grade = grade.trim(),
            addedAt = Instant.now().toString()
        )
        val next = custom + newItem
        updateAppState { it.copy(hadithsCustom = next) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveHadithsCustom(next) }
        showToast("تم حفظ الحديث على هذا الجهاز.")
    }

    // ---- Private Worship & Night Sessions ----
    fun setBlackoutMode(enabled: Boolean) {
        _uiState.update { it.copy(privateWorship = it.privateWorship.copy(blackoutMode = enabled)) }
    }

    fun refreshPrivateStats() {
        viewModelScope.launch {
            val stats = withContext(Dispatchers.IO) { repository.computePrivateStats() }
            _uiState.update { it.copy(privateStats = stats) }
        }
    }

    fun refreshNightSchedules() {
        viewModelScope.launch {
            _uiState.update { it.copy(privateWorship = it.privateWorship.copy(loading = true, error = "")) }
            val result = prayerClient.fetchNightSchedules(LocalDate.now())
            result.onSuccess { schedules ->
                runCatching { NightWorshipLogic.nightWindowFor(schedules) }
                    .onSuccess { win ->
                        _uiState.update {
                            it.copy(privateWorship = it.privateWorship.copy(loading = false, error = "", schedules = schedules, nightWindow = win))
                        }
                    }
                    .onFailure { err ->
                        _uiState.update {
                            it.copy(privateWorship = it.privateWorship.copy(loading = false, error = err.message ?: "تعذر حساب فترة الليل."))
                        }
                    }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(privateWorship = it.privateWorship.copy(loading = false, error = err.message ?: "تعذر تحميل مواقيت العشاء والفجر."))
                }
            }
        }
    }

    fun startNightSession(shafPairsGoal: Int, witrRakahs: Int) {
        val window = _uiState.value.privateWorship.nightWindow ?: return showToast("لم تصل مواقيت الليل بعد.")
        try {
            val session = NightWorshipLogic.createNightWorshipSession(window, shafPairsGoal, witrRakahs)
            val sessions = (listOf(session) + _uiState.value.appState.nightSessions.filterNot { it.status == "active" }).take(365)
            recordUsageAction("start-night-session")
            updateAppState { it.copy(nightSessions = sessions) }
            viewModelScope.launch(Dispatchers.IO) { repository.saveNightSessions(sessions) }
            showToast("بدأت جلسة العبادة الليلية.")
        } catch (e: Exception) {
            showToast(e.message ?: "تعذر بدء الجلسة الليلية.")
        }
    }

    fun mutateActiveNightSession(transform: (NightSession) -> NightSession) {
        val sessions = _uiState.value.appState.nightSessions
        val active = sessions.firstOrNull { it.status == "active" } ?: return
        val updated = transform(active)
        if (updated == active) return
        val next = sessions.map { if (it.id == updated.id) updated else it }
        updateAppState { it.copy(nightSessions = next) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveNightSessions(next) }
    }

    fun updateNightActivityFields(activityId: String, transform: (NightActivity) -> NightActivity) {
        mutateActiveNightSession { session ->
            session.copy(activities = session.activities.map { if (it.id == activityId) transform(it) else it })
        }
    }

    // ---- Profile ----
    fun saveProfile(updated: UserProfile) {
        vibrate("success")
        updateAppState { it.copy(profile = updated) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveProfile(updated) }
        showToast("تم حفظ بطاقة التعريف.")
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
                showToast("تعذرت معالجة الصورة المختارة.")
            } else {
                val next = _uiState.value.appState.profile.copy(photo = encoded)
                saveProfile(next)
                showToast("تم تحديث الصورة الشخصية")
            }
        }
    }

    fun removeProfilePhoto() {
        val next = _uiState.value.appState.profile.copy(photo = "")
        saveProfile(next)
        showToast("تمت إزالة الصورة الشخصية")
    }

    // ---- Reminders ----
    fun openReminderDialog(kind: String, itemId: String) {
        var title = "تذكير"
        var body = "لديك تذكير جديد."
        when (kind) {
            "dhikr" -> _uiState.value.appState.dhikrCounters.firstOrNull { it.id == itemId }?.let {
                title = it.name
                body = "ذكر محفوظ: ${it.name}."
            }
            "dua" -> _uiState.value.appState.duaItems.firstOrNull { it.id == itemId }?.let {
                title = it.title
                body = it.text
            }
            "calendar" -> {
                _uiState.value.appState.calendarEvents.values.flatMap { it.appointments }.firstOrNull { it.id == itemId }?.let {
                    title = it.title.ifBlank { "موعد في التقويم" }
                    body = it.reason.ifBlank { it.category.ifBlank { "تذكير من التقويم." } }
                }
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
                val parsed = runCatching { LocalTime.parse(customTime) }.getOrNull()
                if (parsed != null) {
                    var dt = LocalDateTime.of(LocalDate.now(), parsed)
                    if (!dt.isAfter(LocalDateTime.now())) dt = dt.plusDays(1)
                    dt.atZone(ZoneId.systemDefault()).toInstant()
                } else Instant.now().plusSeconds(900)
            }
            else -> Instant.now().plusSeconds(minutes.coerceAtLeast(1) * 60L)
        }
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
        showToast(if (mode == "now") "أُرسل التذكير." else "تم حفظ وتفعيل التذكير.")
    }

    fun disableItemReminder(kind: String, itemId: String) {
        val target = _uiState.value.appState.reminders.firstOrNull { it.kind == kind && it.itemId == itemId }
        if (target != null) ReminderScheduler.cancelReminder(context, target.id)
        val updated = _uiState.value.appState.reminders.filterNot { it.kind == kind && it.itemId == itemId }
        updateAppState { it.copy(reminders = updated) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveReminders(updated) }
        dismissReminderDialog()
        showToast("تم إيقاف التذكير")
    }

    fun sendTestNotification() {
        val ok = NotificationHelper.showNotification(
            context,
            "تجربة إشعارات وِرد",
            "تصل التذكيرات الآن مباشرة إلى إشعارات الهاتف.",
            "settings"
        )
        showToast(if (ok) "أُرسل الإشعار التجريبي." else "اسمح بإشعارات النظام أولًا من الإعدادات.")
    }

    // ---- Settings & Preferences ----
    fun updatePreferences(transform: (AppPreferences) -> AppPreferences) {
        val next = transform(_uiState.value.appState.preferences)
        updateAppState { it.copy(preferences = next) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.savePreferences(next)
            ReminderScheduler.syncPeriodicCategoryWorkers(context, next.notificationSettings)
        }
    }

    fun moveHomeSection(id: String, direction: Int) {
        val prefs = _uiState.value.appState.preferences
        val selected = WirdRoute.entries.filter { it != WirdRoute.HOME && it != WirdRoute.SETTINGS && it.id in prefs.homeSections }.map { it.id }
        val order = (prefs.homeOrder.filter { it in selected } + selected.filter { it !in prefs.homeOrder }).toMutableList()
        val idx = order.indexOf(id)
        val nextIdx = idx + direction
        if (idx >= 0 && nextIdx in order.indices) {
            val tmp = order[idx]
            order[idx] = order[nextIdx]
            order[nextIdx] = tmp
            updatePreferences { it.copy(homeSort = "manual", homeOrder = order) }
        }
    }

    // ---- Backup & Restore ----
    fun exportJsonToUri(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        repository.exportBackupJson(out)
                    }
                    true
                }.getOrDefault(false)
            }
            showToast(if (ok) "تم تصدير النسخة الاحتياطية (JSON)." else "تعذر تصدير النسخة.")
        }
    }

    fun exportZipToUri(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        repository.exportBackupZip(out)
                    }
                    true
                }.getOrDefault(false)
            }
            showToast(if (ok) "تم تصدير النسخة المضغوطة (ZIP)." else "تعذر تصدير ملف ZIP.")
        }
    }

    fun importBackupFromUri(uri: Uri, isZip: Boolean) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    if (isZip) repository.importBackupZip(input) else repository.importBackupJson(input)
                } ?: Result.failure(IllegalStateException("تعذر فتح الملف."))
            }
            res.onSuccess { restored ->
                val pStats = withContext(Dispatchers.IO) { repository.computePrivateStats() }
                val agents = withContext(Dispatchers.IO) { repository.readAiAgents() }
                _uiState.update {
                    it.copy(
                        appState = restored,
                        privateStats = pStats,
                        ai = it.ai.copy(agents = agents)
                    )
                }
                showToast("تمت استعادة النسخة الاحتياطية بنجاح.")
            }.onFailure { err ->
                showToast(err.message ?: "تعذر استيراد النسخة.")
            }
        }
    }

    // ---- AI Assistant & Agents ----
    fun saveAiProviderKey(provider: String, key: String) {
        if (key.isBlank()) return showToast("أدخل المفتاح أولًا.")
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.saveAiKey(provider, key) }
            _uiState.update {
                it.copy(
                    ai = it.ai.copy(
                        googleConfigured = if (provider == "google") true else it.ai.googleConfigured,
                        openRouterConfigured = if (provider == "openrouter") true else it.ai.openRouterConfigured
                    )
                )
            }
            showToast("حُفظ مفتاح $provider على هذا الجهاز.")
            refreshAiModels(provider, silent = true)
        }
    }

    fun deleteAiProviderKey(provider: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.deleteAiKey(provider) }
            _uiState.update {
                it.copy(
                    ai = it.ai.copy(
                        googleConfigured = if (provider == "google") false else it.ai.googleConfigured,
                        openRouterConfigured = if (provider == "openrouter") false else it.ai.openRouterConfigured
                    )
                )
            }
            showToast("حُذف مفتاح $provider.")
        }
    }

    fun refreshAiModels(provider: String, silent: Boolean = false) {
        viewModelScope.launch {
            val key = withContext(Dispatchers.IO) { repository.readAiKey(provider) }
            if (key.isBlank()) {
                if (!silent) showToast("احفظ مفتاح $provider أولًا.")
                return@launch
            }
            val res = aiClient.fetchModels(provider, key)
            res.onSuccess { list ->
                _uiState.update { st ->
                    st.copy(ai = st.ai.copy(modelsByProvider = st.ai.modelsByProvider + (provider to list)))
                }
                if (!silent) showToast("تم تحديث النماذج · ${ArabicFormatting.number(list.size)} نموذج")
            }.onFailure { err ->
                if (!silent) showToast(err.message ?: "تعذر تحميل النماذج.")
            }
        }
    }

    fun testAiModel(provider: String, model: String) {
        viewModelScope.launch {
            val key = withContext(Dispatchers.IO) { repository.readAiKey(provider) }
            val res = aiClient.testModel(provider, key, model)
            res.onSuccess { showToast("الاتصال يعمل بنجاح · $it") }
                .onFailure { showToast(it.message ?: "فشل اختبار النموذج.") }
        }
    }

    fun selectAiAgent(agentId: String) {
        _uiState.update { it.copy(ai = it.ai.copy(selectedAgentId = agentId)) }
    }

    fun updateSelectedAgentModel(model: String) {
        val agents = _uiState.value.ai.agents
        val targetId = _uiState.value.ai.selectedAgentId
        val next = agents.map { if (it.id == targetId) it.copy(model = model) else it }
        saveAgents(next, toastMsg = "تم حفظ $model للوكيل.")
    }

    fun beginEditAgent(agent: AiAgent?) {
        val edited = agent ?: run {
            if (_uiState.value.ai.agents.size >= WirdRepository.MAX_AI_AGENTS) {
                showToast("وصلت إلى الحد الأقصى وهو خمسة وكلاء.")
                return
            }
            val existingRoles = _uiState.value.ai.agents.map { it.role }.toSet()
            val role = listOf("data", "data_plus", "product", "audit", "repair").firstOrNull { it !in existingRoles } ?: "custom"
            val names = mapOf(
                "data" to "محرر بياناتي", "data_plus" to "المحرر المتقدم",
                "product" to "مقترح التطوير", "audit" to "الفاحص البرمجي", "repair" to "منسق الإصلاح"
            )
            AiAgent(
                id = "agent-${UUID.randomUUID().toString().take(8)}",
                name = names[role] ?: "وكيل جديد",
                provider = "google",
                model = WirdRepository.DEFAULT_GEMINI_MODEL,
                role = role,
                goal = "حدد تخصص هذا الوكيل وطريقة عمله.",
                readResources = WirdRepository.allAgentResources,
                writeResources = WirdRepository.allAgentResources.filter { it != "ai/activity" }
            )
        }
        _uiState.update { it.copy(ai = it.ai.copy(editingAgent = edited)) }
    }

    fun saveAgents(next: List<AiAgent>, toastMsg: String = "تم حفظ إعدادات الوكلاء.") {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repository.writeAiAgents(next) }
            val updated = withContext(Dispatchers.IO) { repository.readAiAgents() }
            _uiState.update { st ->
                val validSelected = if (updated.any { it.id == st.ai.selectedAgentId }) st.ai.selectedAgentId else updated.firstOrNull()?.id.orEmpty()
                st.copy(
                    appState = st.appState.copy(aiActivity = repository.loadAppState().aiActivity),
                    ai = st.ai.copy(agents = updated, selectedAgentId = validSelected, editingAgent = null)
                )
            }
            if (toastMsg.isNotBlank()) showToast(toastMsg)
        }
    }

    fun deleteAgent(agentId: String) {
        val agents = _uiState.value.ai.agents
        if (agents.size <= 1) return
        saveAgents(agents.filterNot { it.id == agentId }, toastMsg = "تم حذف الوكيل.")
    }

    fun createNewAiChat() {
        val chat = AiChat(
            id = "chat-${UUID.randomUUID().toString().take(8)}",
            createdAt = Instant.now().toString(),
            updatedAt = Instant.now().toString()
        )
        val next = (listOf(chat) + _uiState.value.appState.aiChats).take(50)
        updateAppState { it.copy(aiChats = next) }
        _uiState.update { it.copy(ai = it.ai.copy(selectedChatId = chat.id, draftAttachments = emptyList())) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveAiChats(next) }
    }

    fun selectAiChat(chatId: String) {
        _uiState.update { it.copy(ai = it.ai.copy(selectedChatId = chatId, draftAttachments = emptyList())) }
    }

    fun deleteAiChat(chatId: String) {
        val next = _uiState.value.appState.aiChats.filterNot { it.id == chatId }
        updateAppState { it.copy(aiChats = next) }
        _uiState.update { st ->
            val nextSel = if (st.ai.selectedChatId == chatId) next.firstOrNull()?.id.orEmpty() else st.ai.selectedChatId
            st.copy(ai = st.ai.copy(selectedChatId = nextSel))
        }
        viewModelScope.launch(Dispatchers.IO) { repository.saveAiChats(next) }
    }

    fun updateAiDraftText(text: String) {
        _uiState.update { it.copy(ai = it.ai.copy(draftMessageText = text)) }
    }

    fun addAiDraftUris(uris: List<Uri>) {
        val combined = _uiState.value.ai.draftAttachments.toMutableList()
        for (uri in uris) {
            if (combined.size >= 4) {
                showToast("يمكن إرفاق أربعة ملفات كحد أقصى.")
                break
            }
            val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
            var name = "ملف مرفق"
            var size = 0L
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val ni = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val si = c.getColumnIndex(OpenableColumns.SIZE)
                    if (ni >= 0) name = c.getString(ni) ?: name
                    if (si >= 0) size = c.getLong(si)
                }
            }
            combined.add(uri to AiAttachment(name = name, type = mime, size = size))
        }
        _uiState.update { it.copy(ai = it.ai.copy(draftAttachments = combined)) }
    }

    fun removeAiDraftAt(index: Int) {
        val list = _uiState.value.ai.draftAttachments.toMutableList()
        if (index in list.indices) list.removeAt(index)
        _uiState.update { it.copy(ai = it.ai.copy(draftAttachments = list)) }
    }

    fun editUserAiMessage(chatId: String, messageId: String) {
        val chat = _uiState.value.appState.aiChats.firstOrNull { it.id == chatId } ?: return
        val idx = chat.messages.indexOfFirst { it.id == messageId }
        if (idx < 0) return
        val msg = chat.messages[idx]
        val updatedChats = _uiState.value.appState.aiChats.map {
            if (it.id == chatId) it.copy(messages = it.messages.take(idx), updatedAt = Instant.now().toString()) else it
        }
        updateAppState { it.copy(aiChats = updatedChats) }
        _uiState.update { it.copy(ai = it.ai.copy(selectedChatId = chatId, draftMessageText = msg.text)) }
        viewModelScope.launch(Dispatchers.IO) { repository.saveAiChats(updatedChats) }
    }

    fun retryAiMessage(chatId: String, retryMessageId: String) {
        editUserAiMessage(chatId, retryMessageId)
        sendAiMessage()
    }

    fun sendAiMessage(overrideText: String? = null) {
        if (_uiState.value.ai.isSending) return
        val text = (overrideText ?: _uiState.value.ai.draftMessageText).trim()
        val attachments = _uiState.value.ai.draftAttachments
        if (text.isBlank() && attachments.isEmpty()) return

        val agent = _uiState.value.ai.agents.firstOrNull { it.id == _uiState.value.ai.selectedAgentId }
            ?: _uiState.value.ai.agents.firstOrNull()
            ?: return showToast("لا يوجد وكيل متاح.")

        var chatId = _uiState.value.ai.selectedChatId
        var chats = _uiState.value.appState.aiChats
        if (chats.none { it.id == chatId }) {
            val fresh = AiChat(id = "chat-${UUID.randomUUID().toString().take(8)}", createdAt = Instant.now().toString())
            chatId = fresh.id
            chats = listOf(fresh) + chats
        }

        val userMsg = AiMessage(
            id = "msg-${UUID.randomUUID().toString().take(8)}",
            role = "user",
            text = text,
            attachments = attachments.map { it.second },
            createdAt = Instant.now().toString()
        )
        chats = chats.map { c ->
            if (c.id != chatId) c
            else c.copy(
                title = c.title.ifBlank { text.take(44).ifBlank { attachments.firstOrNull()?.second?.name ?: "محادثة جديدة" } },
                messages = c.messages + userMsg,
                updatedAt = userMsg.createdAt
            )
        }
        updateAppState { it.copy(aiChats = chats) }
        _uiState.update {
            it.copy(ai = it.ai.copy(selectedChatId = chatId, draftMessageText = "", draftAttachments = emptyList(), isSending = true, thinkingElapsedSeconds = 0))
        }
        viewModelScope.launch(Dispatchers.IO) { repository.saveAiChats(chats) }

        val ticker = viewModelScope.launch {
            while (_uiState.value.ai.isSending) {
                delay(1000L)
                _uiState.update { it.copy(ai = it.ai.copy(thinkingElapsedSeconds = it.ai.thinkingElapsedSeconds + 1)) }
            }
        }

        val history = chats.first { it.id == chatId }.messages
        viewModelScope.launch {
            val res = aiClient.runAgentChat(agent, history, attachments)
            ticker.cancel()
            val assistantMsg = res.fold(
                onSuccess = { reply ->
                    AiMessage(
                        id = "msg-${UUID.randomUUID().toString().take(8)}",
                        role = "assistant",
                        text = reply.text,
                        agentName = reply.agentName,
                        activity = reply.activity,
                        pendingActions = reply.pendingActions,
                        createdAt = Instant.now().toString()
                    )
                },
                onFailure = { err ->
                    AiMessage(
                        id = "msg-${UUID.randomUUID().toString().take(8)}",
                        role = "assistant",
                        text = "تعذر إكمال الطلب: ${err.message}",
                        retryMessageId = if (attachments.isEmpty()) userMsg.id else "",
                        isError = true,
                        createdAt = Instant.now().toString()
                    )
                }
            )
            val updatedChats = _uiState.value.appState.aiChats.map { c ->
                if (c.id == chatId) c.copy(messages = c.messages + assistantMsg, updatedAt = assistantMsg.createdAt) else c
            }
            updateAppState { it.copy(aiChats = updatedChats) }
            _uiState.update { it.copy(ai = it.ai.copy(isSending = false)) }
            withContext(Dispatchers.IO) { repository.saveAiChats(updatedChats) }
        }
    }

    fun resolveAiPendingAction(chatId: String, actionId: String, approve: Boolean) {
        val chats = _uiState.value.appState.aiChats
        val targetAction = chats.firstOrNull { it.id == chatId }?.messages
            ?.flatMap { it.pendingActions }
            ?.firstOrNull { it.id == actionId }
            ?: return

        viewModelScope.launch {
            if (approve) {
                val applied = withContext(Dispatchers.IO) {
                    repository.applyResourceJsonUpdate(targetAction.resource, targetAction.proposedJson)
                }
                if (!applied) {
                    showToast("تعذر تطبيق التغيير على ${targetAction.resource}")
                    return@launch
                }
                val reloaded = withContext(Dispatchers.IO) { repository.loadAppState() }
                updateAppState { reloaded.copy(aiChats = _uiState.value.appState.aiChats) }
            } else {
                withContext(Dispatchers.IO) {
                    repository.appendAiActivity("assistant_change_rejected", targetAction.resource, "", source = "assistant")
                }
            }
            val nextChats = _uiState.value.appState.aiChats.map { c ->
                if (c.id != chatId) c
                else c.copy(messages = c.messages.map { m ->
                    m.copy(pendingActions = m.pendingActions.map { a ->
                        if (a.id == actionId) a.copy(status = if (approve) "applied" else "cancelled") else a
                    })
                })
            }
            updateAppState { it.copy(aiChats = nextChats) }
            withContext(Dispatchers.IO) { repository.saveAiChats(nextChats) }
            showToast(if (approve) "تم تطبيق التغيير." else "تم إلغاء التغيير المقترح.")
        }
    }
}
