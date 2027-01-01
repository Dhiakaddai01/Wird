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
import com.wird.ibadah.MainActivity
import com.wird.ibadah.data.WirdRepository
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.DuaTrackingLogic
import com.wird.ibadah.domain.ThematicVerses
import com.wird.ibadah.model.DhikrCounter
import com.wird.ibadah.system.HapticsHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant

object WirdWidgetKeys {
    const val EXTRA_OPEN_ROUTE = "wird_open_route"
    val REVISION = longPreferencesKey("wird_widget_revision")
}

object WirdWidgetUpdater {

    fun openAppAction(context: Context, routeId: String): Action {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            putExtra(WirdWidgetKeys.EXTRA_OPEN_ROUTE, routeId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return actionStartActivity(intent)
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
            WirdWidgetDataLoader.advanceVerse(context)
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
            val repo = WirdRepository(context.applicationContext)
            val snap = WirdWidgetDataLoader.currentVerseSnapshot(context)
            val state = repo.loadAppState()
            val updated = ThematicVerses.toggleFavorite(state.quranFavorites, snap.verse)
            repo.saveQuranFavorites(updated)
            HapticsHelper(context).vibrate("favorite", state.preferences.haptics)
            WirdWidgetSyncBus.notifyChanged()
        }
        WirdWidgetUpdater.updateAll(context)
    }
}

class ShareVerseAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val snap = withContext(Dispatchers.IO) {
            WirdWidgetDataLoader.currentVerseSnapshot(context)
        }
        val text = buildString {
            append("﴿")
            append(snap.verse.text.trim())
            append("﴾\n")
            append("سورة ")
            append(snap.verse.surah)
            append(" • آية ")
            append(ArabicFormatting.number(snap.verse.ayah))
            append("\n— من تطبيق وِرد")
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(shareIntent, "مشاركة الآية").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }
}

class NextDuaAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        withContext(Dispatchers.IO) {
            WirdWidgetDataLoader.advanceDua(context)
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
            val repo = WirdRepository(context.applicationContext)
            val snap = WirdWidgetDataLoader.currentDuaSnapshot(context)
            val dua = snap.dua ?: return@withContext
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
        WirdWidgetUpdater.updateAll(context)
    }
}

class IncrementDhikrAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val hitGoal = withContext(Dispatchers.IO) {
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
            reachedGoal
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
            val repo = WirdRepository(context.applicationContext)
            val counters = repo.loadAppState().dhikrCounters
            if (counters.size > 1) {
                val selectedId = WirdWidgetPrefs.getDhikrId(context)
                val idx = counters.indexOfFirst { it.id == selectedId }.let { if (it >= 0) it else 0 }
                val next = counters[(idx + 1) % counters.size]
                WirdWidgetPrefs.setDhikrId(context, next.id)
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
        val didReset = withContext(Dispatchers.IO) {
            if (!WirdWidgetPrefs.isResetArmed(context)) {
                WirdWidgetPrefs.armReset(context, 4500L)
                false
            } else {
                WirdWidgetPrefs.clearResetArm(context)
                val repo = WirdRepository(context.applicationContext)
                val state = repo.loadAppState()
                if (state.dhikrCounters.isEmpty()) return@withContext false
                val selectedId = WirdWidgetPrefs.getDhikrId(context)
                val idx = state.dhikrCounters.indexOfFirst { it.id == selectedId }.let { if (it >= 0) it else 0 }
                val updated = state.dhikrCounters.toMutableList().apply {
                    set(idx, get(idx).copy(count = 0))
                }
                repo.saveDhikrCounters(updated)
                WirdWidgetSyncBus.notifyChanged()
                HapticsHelper(context).vibrate("tap", state.preferences.haptics)
                true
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
            val current = WirdWidgetPrefs.getUnifiedMode(context)
            WirdWidgetPrefs.setUnifiedMode(context, if (current == "verse") "dua" else "verse")
        }
        WirdWidgetUpdater.updateAll(context)
    }
}
