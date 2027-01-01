package com.wird.ibadah.widget

import android.content.Context
import androidx.core.content.edit

object WirdWidgetPrefs {
    private const val PREFS_NAME = "wird_widget_prefs"
    private const val KEY_VERSE_REF = "verse_ref"
    private const val KEY_VERSE_CATEGORY = "verse_category"
    private const val KEY_VERSE_INDEX = "verse_index"
    private const val KEY_DUA_INDEX = "dua_index"
    private const val KEY_DUA_IMPORTANT_ONLY = "dua_important_only"
    private const val KEY_DUA_LAST_READING_MAP = "dua_last_reading_id_"
    private const val KEY_DHIKR_ID = "dhikr_id"
    private const val KEY_UNIFIED_MODE = "unified_mode"
    private const val KEY_RESET_ARMED_UNTIL = "reset_armed_until"
    private const val KEY_REVISION = "revision"

    // Per-widget customization prefix helper
    private fun k(type: String, name: String) = "w_${type}_${name}"

    const val TYPE_VERSE = "verse"
    const val TYPE_DUA = "dua"
    const val TYPE_DHIKR = "dhikr"
    const val TYPE_UNIFIED = "unified"

    const val DEFAULT_OPACITY = 82
    const val DEFAULT_VERSE_MAX_CHARS = 125

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ---- Shared content cursors ----
    fun getVerseRef(context: Context): String = prefs(context).getString(KEY_VERSE_REF, "") ?: ""
    fun setVerseRef(context: Context, ref: String) = prefs(context).edit { putString(KEY_VERSE_REF, ref) }

    fun getVerseCategory(context: Context): String = prefs(context).getString(KEY_VERSE_CATEGORY, "") ?: ""
    fun setVerseCategory(context: Context, category: String) {
        prefs(context).edit {
            putString(KEY_VERSE_CATEGORY, category)
            putString(KEY_VERSE_REF, "")
            putInt(KEY_VERSE_INDEX, 0)
        }
    }

    fun getVerseIndex(context: Context): Int = prefs(context).getInt(KEY_VERSE_INDEX, 0)
    fun setVerseIndex(context: Context, index: Int) = prefs(context).edit { putInt(KEY_VERSE_INDEX, index) }

    fun getDuaIndex(context: Context): Int = prefs(context).getInt(KEY_DUA_INDEX, 0)
    fun setDuaIndex(context: Context, index: Int) = prefs(context).edit { putInt(KEY_DUA_INDEX, index) }

    fun isDuaImportantOnly(context: Context): Boolean = prefs(context).getBoolean(KEY_DUA_IMPORTANT_ONLY, false)
    fun setDuaImportantOnly(context: Context, enabled: Boolean) {
        prefs(context).edit {
            putBoolean(KEY_DUA_IMPORTANT_ONLY, enabled)
            putInt(KEY_DUA_INDEX, 0)
        }
    }

    // Track last widget-recorded reading timestamp per dua so Undo ("تراجع") works accurately
    fun getLastWidgetDuaReadingAt(context: Context, duaId: String): String =
        prefs(context).getString("$KEY_DUA_LAST_READING_MAP$duaId", "") ?: ""

    fun setLastWidgetDuaReadingAt(context: Context, duaId: String, readAtIso: String) =
        prefs(context).edit { putString("$KEY_DUA_LAST_READING_MAP$duaId", readAtIso) }

    fun clearLastWidgetDuaReadingAt(context: Context, duaId: String) =
        prefs(context).edit { remove("$KEY_DUA_LAST_READING_MAP$duaId") }

    fun getDhikrId(context: Context): String = prefs(context).getString(KEY_DHIKR_ID, "") ?: ""
    fun setDhikrId(context: Context, id: String) = prefs(context).edit {
        putString(KEY_DHIKR_ID, id)
        putLong(KEY_RESET_ARMED_UNTIL, 0L)
    }

    fun getUnifiedMode(context: Context): String = prefs(context).getString(KEY_UNIFIED_MODE, "verse") ?: "verse"
    fun setUnifiedMode(context: Context, mode: String) = prefs(context).edit { putString(KEY_UNIFIED_MODE, mode) }

    fun isResetArmed(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean =
        prefs(context).getLong(KEY_RESET_ARMED_UNTIL, 0L) > nowMillis

    fun armReset(context: Context, durationMs: Long = 4500L) =
        prefs(context).edit { putLong(KEY_RESET_ARMED_UNTIL, System.currentTimeMillis() + durationMs) }

    fun clearResetArm(context: Context) =
        prefs(context).edit { putLong(KEY_RESET_ARMED_UNTIL, 0L) }

    // ---- Per-widget visual & behavior settings ----
    fun getOpacityPercent(context: Context, type: String = TYPE_VERSE): Int =
        prefs(context).getInt(k(type, "opacity"), prefs(context).getInt("opacity_percent", DEFAULT_OPACITY)).coerceIn(0, 100)

    fun setOpacityPercent(context: Context, value: Int, type: String? = null) {
        val clamped = value.coerceIn(0, 100)
        prefs(context).edit {
            if (type != null) putInt(k(type, "opacity"), clamped)
            else {
                putInt("opacity_percent", clamped)
                listOf(TYPE_VERSE, TYPE_DUA, TYPE_DHIKR, TYPE_UNIFIED).forEach {
                    putInt(k(it, "opacity"), clamped)
                }
            }
        }
    }

    fun getThemeMode(context: Context, type: String = TYPE_VERSE): String =
        prefs(context).getString(k(type, "theme"), prefs(context).getString("theme_mode", "auto")) ?: "auto"

    fun setThemeMode(context: Context, mode: String, type: String? = null) {
        val safe = if (mode in setOf("auto", "dark", "light")) mode else "auto"
        prefs(context).edit {
            if (type != null) putString(k(type, "theme"), safe)
            else {
                putString("theme_mode", safe)
                listOf(TYPE_VERSE, TYPE_DUA, TYPE_DHIKR, TYPE_UNIFIED).forEach {
                    putString(k(it, "theme"), safe)
                }
            }
        }
    }

    fun getTextScale(context: Context, type: String = TYPE_VERSE): String =
        prefs(context).getString(k(type, "scale"), prefs(context).getString("text_scale", "normal")) ?: "normal"

    fun setTextScale(context: Context, scale: String, type: String? = null) {
        val safe = if (scale in setOf("small", "normal", "large")) scale else "normal"
        prefs(context).edit {
            if (type != null) putString(k(type, "scale"), safe)
            else {
                putString("text_scale", safe)
                listOf(TYPE_VERSE, TYPE_DUA, TYPE_DHIKR, TYPE_UNIFIED).forEach {
                    putString(k(it, "scale"), safe)
                }
            }
        }
    }

    fun getTextScaleFactor(context: Context, type: String = TYPE_VERSE): Float = when (getTextScale(context, type)) {
        "small" -> 0.88f
        "large" -> 1.14f
        else -> 1.0f
    }

    fun isShowBorder(context: Context, type: String = TYPE_VERSE): Boolean =
        prefs(context).getBoolean(k(type, "border"), prefs(context).getBoolean("show_border", true))

    fun setShowBorder(context: Context, show: Boolean, type: String? = null) {
        prefs(context).edit {
            if (type != null) putBoolean(k(type, "border"), show)
            else {
                putBoolean("show_border", show)
                listOf(TYPE_VERSE, TYPE_DUA, TYPE_DHIKR, TYPE_UNIFIED).forEach {
                    putBoolean(k(it, "border"), show)
                }
            }
        }
    }

    fun isShowSurahRef(context: Context, type: String = TYPE_VERSE): Boolean =
        prefs(context).getBoolean(k(type, "show_ref"), true)

    fun setShowSurahRef(context: Context, show: Boolean, type: String = TYPE_VERSE) =
        prefs(context).edit { putBoolean(k(type, "show_ref"), show) }

    fun getVerseMaxChars(context: Context): Int =
        prefs(context).getInt(k(TYPE_VERSE, "max_chars"), DEFAULT_VERSE_MAX_CHARS).coerceIn(60, 220)

    fun setVerseMaxChars(context: Context, maxChars: Int) {
        prefs(context).edit {
            putInt(k(TYPE_VERSE, "max_chars"), maxChars.coerceIn(60, 220))
            putString(KEY_VERSE_REF, "")
            putInt(KEY_VERSE_INDEX, 0)
        }
    }

    fun getDhikrAura(context: Context, type: String = TYPE_DHIKR): String =
        prefs(context).getString(k(type, "aura"), "emerald") ?: "emerald" // "emerald", "gold", "teal"

    fun setDhikrAura(context: Context, aura: String, type: String = TYPE_DHIKR) {
        val safe = if (aura in setOf("emerald", "gold", "teal")) aura else "emerald"
        prefs(context).edit { putString(k(type, "aura"), safe) }
    }

    // Legacy compatibility helpers used by existing SettingsScreen toggles
    fun isShowVerseBadge(context: Context): Boolean = isShowSurahRef(context, TYPE_VERSE)
    fun setShowVerseBadge(context: Context, show: Boolean) = setShowSurahRef(context, show, TYPE_VERSE)
    fun isShowShareButton(context: Context): Boolean = prefs(context).getBoolean("show_share_button", false)
    fun setShowShareButton(context: Context, show: Boolean) = prefs(context).edit { putBoolean("show_share_button", show) }
    fun isShowResetButton(context: Context): Boolean = prefs(context).getBoolean("show_reset_button", false)
    fun setShowResetButton(context: Context, show: Boolean) = prefs(context).edit { putBoolean("show_reset_button", show) }

    fun getRevision(context: Context): Long = prefs(context).getLong(KEY_REVISION, 0L)

    fun bumpRevision(context: Context): Long {
        val next = prefs(context).getLong(KEY_REVISION, 0L) + 1L
        prefs(context).edit { putLong(KEY_REVISION, next) }
        return next
    }
}
