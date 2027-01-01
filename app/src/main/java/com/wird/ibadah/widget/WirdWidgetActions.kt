package com.wird.ibadah.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.action.ActionCallback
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
    val REVISION = longPreferencesKey("wird_widget_revision")
}

private val widgetMutationMutex = Mutex()

object WirdWidgetUpdater {

    /**
     * Builds a direct system share sheet intent for a verse so Android 12–16
     * never blocks it as a background ActionCallback trampoline.
     */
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
                val prefs = repo.loadAppState().preferences
                HapticsHelper(context).vibrate("tap", prefs.haptics)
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
                val prefs = repo.loadAppState().preferences
                HapticsHelper(context).vibrate("tap", prefs.haptics)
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
        withContext(Dispatchers.IO) {
            widgetMutationMutex.withLock {
                val repo = WirdRepository(context.applicationContext)
                val snap = WirdWidgetDataLoader.currentDuaSnapshot(context)
                val dua = snap.dua ?: return@withLock
                val state = repo.loadAppState()
                val now = Instant.now()
                val updatedReadings = DuaTrackingLogic.recordDuaRead(state.duaReadings, dua.id, now)
                val updatedDuas = state.duaItems.map { item ->
                    if (item.id == dua.id) item.copy(readCount = item.readCount + 1, lastReadAt = now.toString())
                    else item
                }
                repo.saveDuaReadings(updatedReadings)
                repo.saveDuaItems(updatedDuas)
                HapticsHelper(context).vibrate("success", state.preferences.haptics)
                WirdWidgetSyncBus.notifyChanged()
            }
        }
        WirdWidgetUpdater.updateAll(context)
    }
}

class IncrementDhikrAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.IO) {
            widgetMutationMutex.withLock {
                val repo = WirdRepository(context.applicationContext)
                val state = repo.loadAppState()
                val today = ArabicFormatting.todayKey()
                WirdWidgetPrefs.clearResetArm(context)

                val counters = if (state.dhikrCounters.isEmpty()) {
                    val starter = DhikrCounter(
                        id = "counter-starter-widget",
                        name = "سبحان الله وبحمده",
                        goal = 33,
                        count = 0,
                        total = 0,
                        day = today,
                        createdAt = Instant.now().toString()
                    )
                    WirdWidgetPrefs.setDhikrId(context, starter.id)
                    listOf(starter)
                } else {
                    state.dhikrCounters
                }

                val selectedId = WirdWidgetPrefs.getDhikrId(context)
                val activeIdx = counters.indexOfFirst { it.id == selectedId }.let { if (it >= 0) it else 0 }
                val active = counters[activeIdx]
                val goal = active.goal.coerceAtLeast(1)
                val newCount = active.count + 1
                val reachedGoal = newCount == goal || (active.count >= goal && newCount % goal == 0)

                val updatedDates = if (today in active.activityDates) active.activityDates else active.activityDates + today
                val updatedCounter = active.copy(
                    count = newCount,
                    total = active.total + 1,
                    day = today,
                    activityDates = updatedDates
                )
                val updatedCounters = counters.toMutableList().apply { set(activeIdx, updatedCounter) }
                val updatedDailyTotals = state.dhikrDailyTotals.toMutableMap().apply {
                    put(today, (this[today] ?: 0) + 1)
                }

                repo.saveDhikrCounters(updatedCounters)
                repo.saveDhikrDailyTotals(updatedDailyTotals)
                WirdWidgetPrefs.setDhikrId(context, updatedCounter.id)
                WirdWidgetSyncBus.notifyChanged()
                HapticsHelper(context).vibrate(if (reachedGoal) "success" else "count", state.preferences.haptics)
            }
        }
        WirdWidgetUpdater.updateAll(context)
    }
}

class NextDhikrAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.IO) {
            widgetMutationMutex.withLock {
                val repo = WirdRepository(context.applicationContext)
                val state = repo.loadAppState()
                val counters = state.dhikrCounters
                if (counters.size > 1) {
                    val selectedId = WirdWidgetPrefs.getDhikrId(context)
                    val idx = counters.indexOfFirst { it.id == selectedId }.let { if (it >= 0) it else 0 }
                    val next = counters[(idx + 1) % counters.size]
                    WirdWidgetPrefs.setDhikrId(context, next.id)
                    HapticsHelper(context).vibrate("tap", state.preferences.haptics)
                }
            }
        }
        WirdWidgetUpdater.updateAll(context)
    }
}

class ResetDhikrAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.IO) {
            widgetMutationMutex.withLock {
                val repo = WirdRepository(context.applicationContext)
                val state = repo.loadAppState()
                if (!WirdWidgetPrefs.isResetArmed(context)) {
                    WirdWidgetPrefs.armReset(context, 4500L)
                    HapticsHelper(context).vibrate("tap", state.preferences.haptics)
                } else {
                    WirdWidgetPrefs.clearResetArm(context)
                    if (state.dhikrCounters.isEmpty()) return@withLock
                    val selectedId = WirdWidgetPrefs.getDhikrId(context)
                    val idx = state.dhikrCounters.indexOfFirst { it.id == selectedId }.let { if (it >= 0) it else 0 }
                    val updated = state.dhikrCounters.toMutableList().apply {
                        set(idx, get(idx).copy(count = 0))
                    }
                    repo.saveDhikrCounters(updated)
                    WirdWidgetSyncBus.notifyChanged()
                    HapticsHelper(context).vibrate("tap", state.preferences.haptics)
                }
            }
        }
        WirdWidgetUpdater.updateAll(context)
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
