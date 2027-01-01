package com.wird.ibadah.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.state.updateAppWidgetState
import com.wird.ibadah.data.WirdRepository
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.DuaTrackingLogic
import com.wird.ibadah.domain.ThematicVerses
import com.wird.ibadah.model.DhikrCounter
import com.wird.ibadah.model.QuranVerse
import com.wird.ibadah.system.HapticsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant

object WirdWidgetKeys {
    const val EXTRA_OPEN_ROUTE = "wird_open_route"
    const val EXTRA_WIDGET_TYPE = "wird_widget_type"
    val REVISION = longPreferencesKey("wird_widget_revision")
}

private val widgetMutationMutex = Mutex()

object WirdWidgetUpdater {

    /**
     * Opens ONLY the lightweight translucent floating settings popover for the tapped widget
     * (never launches the full Wird app or adds an entry to Recents).
     */
    fun openWidgetConfigAction(context: Context, widgetType: String): Action {
        val intent = Intent(context.applicationContext, WidgetConfigActivity::class.java).apply {
            putExtra(WirdWidgetKeys.EXTRA_WIDGET_TYPE, widgetType)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
        }
        return actionStartActivity(intent)
    }

    fun buildShareVerseIntent(verse: QuranVerse): Intent {
        val text = buildString {
            append("﴿")
            append(verse.text.trim())
            append("﴾\n")
            append("سورة ")
            append(verse.surah)
            append(" • آية ")
            append(ArabicFormatting.number(verse.ayah))
            append("\n— من تطبيق وِرد")
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        return Intent.createChooser(sendIntent, "مشاركة الآية").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    suspend fun updateAll(context: Context) {
        val appContext = context.applicationContext
        val rev = WirdWidgetPrefs.bumpRevision(appContext)
        withContext(Dispatchers.IO) {
            pushUpdate(appContext, VerseGlanceWidget(), rev)
            pushUpdate(appContext, DuaGlanceWidget(), rev)
            pushUpdate(appContext, DhikrGlanceWidget(), rev)
            pushUpdate(appContext, UnifiedWirdGlanceWidget(), rev)
        }
    }

    private suspend fun <T : GlanceAppWidget> pushUpdate(
        context: Context,
        widget: T,
        revision: Long
    ) {
        runCatching {
            val manager = GlanceAppWidgetManager(context)
            val ids = manager.getGlanceIds(widget::class.java)
            for (glanceId in ids) {
                updateAppWidgetState(context, glanceId) { prefs ->
                    prefs[WirdWidgetKeys.REVISION] = revision
                }
                widget.update(context, glanceId)
            }
        }
    }

    fun isPinSupported(context: Context): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        return manager.isRequestPinAppWidgetSupported
    }

    fun pinWidget(context: Context, receiverClass: Class<*>): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, receiverClass)
        return runCatching {
            manager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
    }

    suspend fun resetGeneralCounterDisplay(context: Context) {
        withContext(Dispatchers.IO) {
            widgetMutationMutex.withLock {
                val repo = WirdRepository(context.applicationContext)
                val state = repo.loadAppState()
                val idx = state.dhikrCounters.indexOfFirst { it.id == WirdWidgetDataLoader.GENERAL_COUNTER_ID }
                if (idx >= 0) {
                    val updated = state.dhikrCounters.toMutableList().apply {
                        // Reset only the visible session count; lifetime total & archived history remain safely saved.
                        set(idx, get(idx).copy(count = 0))
                    }
                    repo.saveDhikrCounters(updated)
                    WirdWidgetSyncBus.notifyChanged()
                    HapticsHelper(context).vibrate("tap", state.preferences.haptics)
                }
            }
        }
        updateAll(context)
    }

    /**
     * Toggles the current dua between "تمت القراءة" (mark read) and "تراجع" (undo last widget reading).
     */
    suspend fun toggleDuaReadInRepo(context: Context) {
        withContext(Dispatchers.IO) {
            widgetMutationMutex.withLock {
                val repo = WirdRepository(context.applicationContext)
                val snap = WirdWidgetDataLoader.currentDuaSnapshot(context)
                val dua = snap.dua ?: return@withLock
                val state = repo.loadAppState()
                val lastReadAt = WirdWidgetPrefs.getLastWidgetDuaReadingAt(context, dua.id)
                val existingIdx = if (lastReadAt.isNotBlank()) {
                    state.duaReadings.indexOfFirst { it.duaId == dua.id && it.readAt == lastReadAt }
                } else -1

                if (existingIdx >= 0) {
                    // Undo last reading
                    val updatedReadings = state.duaReadings.toMutableList().apply { removeAt(existingIdx) }
                    val newLastRead = updatedReadings.firstOrNull { it.duaId == dua.id }?.readAt.orEmpty()
                    val updatedDuas = state.duaItems.map { item ->
                        if (item.id == dua.id) {
                            item.copy(
                                readCount = (item.readCount - 1).coerceAtLeast(0),
                                lastReadAt = newLastRead
                            )
                        } else item
                    }
                    repo.saveDuaReadings(updatedReadings)
                    repo.saveDuaItems(updatedDuas)
                    WirdWidgetPrefs.clearLastWidgetDuaReadingAt(context, dua.id)
                    HapticsHelper(context).vibrate("tap", state.preferences.haptics)
                } else {
                    // Record new reading
                    val now = Instant.now()
                    val readAtIso = now.toString()
                    val updatedReadings = DuaTrackingLogic.recordDuaRead(state.duaReadings, dua.id, now)
                    val updatedDuas = state.duaItems.map { item ->
                        if (item.id == dua.id) {
                            item.copy(readCount = item.readCount + 1, lastReadAt = readAtIso)
                        } else item
                    }
                    repo.saveDuaReadings(updatedReadings)
                    repo.saveDuaItems(updatedDuas)
                    WirdWidgetPrefs.setLastWidgetDuaReadingAt(context, dua.id, readAtIso)
                    HapticsHelper(context).vibrate("success", state.preferences.haptics)
                }
                WirdWidgetSyncBus.notifyChanged()
            }
        }
        updateAll(context)
    }

    /**
     * Increments the unbounded general Tasbih counter and persists every single tap to the app
     * (counter total, daily totals, archived lifetime total, and activity dates).
     */
    suspend fun incrementGeneralDhikrInRepo(context: Context) {
        withContext(Dispatchers.IO) {
            widgetMutationMutex.withLock {
                val repo = WirdRepository(context.applicationContext)
                val state = repo.loadAppState()
                val today = ArabicFormatting.todayKey()
                val counters = state.dhikrCounters.toMutableList()
                val idx = counters.indexOfFirst { it.id == WirdWidgetDataLoader.GENERAL_COUNTER_ID }

                val current = if (idx >= 0) {
                    counters[idx]
                } else {
                    DhikrCounter(
                        id = WirdWidgetDataLoader.GENERAL_COUNTER_ID,
                        name = WirdWidgetDataLoader.GENERAL_COUNTER_NAME,
                        goal = 33,
                        count = 0,
                        total = 0,
                        day = today,
                        createdAt = Instant.now().toString()
                    )
                }

                val newCount = current.count + 1
                val newTotal = current.total + 1
                val updatedDates = if (today in current.activityDates) current.activityDates else current.activityDates + today
                val updatedCounter = current.copy(
                    name = WirdWidgetDataLoader.GENERAL_COUNTER_NAME,
                    count = newCount,
                    total = newTotal,
                    day = today,
                    activityDates = updatedDates
                )

                if (idx >= 0) counters[idx] = updatedCounter else counters.add(0, updatedCounter)

                val updatedDailyTotals = state.dhikrDailyTotals.toMutableMap().apply {
                    put(today, (this[today] ?: 0) + 1)
                }
                val nextArchived = (state.dhikrArchivedTotal + 1).coerceAtLeast(newTotal)

                repo.saveDhikrCounters(counters)
                repo.saveDhikrDailyTotals(updatedDailyTotals)
                repo.saveDhikrArchivedTotal(nextArchived)
                WirdWidgetPrefs.setDhikrId(context, updatedCounter.id)
                WirdWidgetSyncBus.notifyChanged()

                val isMilestone = newCount > 0 && (newCount % 33 == 0 || newCount % 100 == 0)
                HapticsHelper(context).vibrate(if (isMilestone) "success" else "count", state.preferences.haptics)
            }
        }
        updateAll(context)
    }
}

class NextVerseAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.IO) {
            widgetMutationMutex.withLock {
                WirdWidgetDataLoader.advanceVerse(context)
                val repo = WirdRepository(context.applicationContext)
                HapticsHelper(context).vibrate("tap", repo.loadAppState().preferences.haptics)
            }
        }
        WirdWidgetUpdater.updateAll(context)
    }
}

class ToggleVerseFavoriteAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.IO) {
            widgetMutationMutex.withLock {
                val repo = WirdRepository(context.applicationContext)
                val snap = WirdWidgetDataLoader.currentVerseSnapshot(context)
                val state = repo.loadAppState()
                val updated = ThematicVerses.toggleFavorite(state.quranFavorites, snap.verse)
                repo.saveQuranFavorites(updated)
                HapticsHelper(context).vibrate("favorite", state.preferences.haptics)
                WirdWidgetSyncBus.notifyChanged()
            }
        }
        WirdWidgetUpdater.updateAll(context)
    }
}

class NextDuaAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.IO) {
            widgetMutationMutex.withLock {
                WirdWidgetDataLoader.advanceDua(context)
                val repo = WirdRepository(context.applicationContext)
                HapticsHelper(context).vibrate("tap", repo.loadAppState().preferences.haptics)
            }
        }
        WirdWidgetUpdater.updateAll(context)
    }
}

class MarkDuaReadAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        WirdWidgetUpdater.toggleDuaReadInRepo(context)
    }
}

class IncrementDhikrAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        WirdWidgetUpdater.incrementGeneralDhikrInRepo(context)
    }
}

class ResetDhikrAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        WirdWidgetUpdater.resetGeneralCounterDisplay(context)
    }
}

class ToggleUnifiedModeAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.IO) {
            widgetMutationMutex.withLock {
                val current = WirdWidgetPrefs.getUnifiedMode(context)
                WirdWidgetPrefs.setUnifiedMode(context, if (current == "verse") "dua" else "verse")
                val repo = WirdRepository(context.applicationContext)
                HapticsHelper(context).vibrate("tap", repo.loadAppState().preferences.haptics)
            }
        }
        WirdWidgetUpdater.updateAll(context)
    }
}
