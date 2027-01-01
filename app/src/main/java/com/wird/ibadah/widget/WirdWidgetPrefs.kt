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
    private const val KEY_DHIKR_ID = "dhikr_id"
    private const val KEY_UNIFIED_MODE = "unified_mode"
    private const val KEY_RESET_ARMED_UNTIL = "reset_armed_until"
    private const val KEY_REVISION = "revision"

    // Visual & layout customization keys
    private const val KEY_OPACITY_PERCENT = "opacity_percent" // 0 (fully transparent) .. 100 (solid)
    private const val KEY_THEME_MODE = "theme_mode"           // "auto", "dark", "light"
    private const val KEY_TEXT_SCALE = "text_scale"           // "small", "normal", "large"
    private const val KEY_SHOW_BORDER = "show_border"
    private const val KEY_SHOW_VERSE_BADGE = "show_verse_badge"
    private const val KEY_SHOW_SHARE_BUTTON = "show_share_button"
    private const val KEY_SHOW_RESET_BUTTON = "show_reset_button"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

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

    fun getDhikrId(context: Context): String = prefs(context).getString(KEY_DHIKR_ID, "") ?: ""
    fun setDhikrId(context: Context, id: String) = prefs(context).edit {
        putString(KEY_DHIKR_ID, id)
        putLong(KEY_RESET_ARMED_UNTIL, 0L)
    }

    fun getUnifiedMode(context: Context): String = prefs(context).getString(KEY_UNIFIED_MODE, "verse") ?: "verse"
    fun setUnifiedMode(context: Context, mode: String) = prefs(context).edit { putString(KEY_UNIFIED_MODE, mode) }

    fun isResetArmed(context: Context, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return prefs(context).getLong(KEY_RESET_ARMED_UNTIL, 0L) > nowMillis
    }

    fun armReset(context: Context, durationMs: Long = 4500L) {
        prefs(context).edit { putLong(KEY_RESET_ARMED_UNTIL, System.currentTimeMillis() + durationMs) }
    }

    fun clearResetArm(context: Context) {
        prefs(context).edit { putLong(KEY_RESET_ARMED_UNTIL, 0L) }
    }

    // ---- Customization getters/setters ----
    fun getOpacityPercent(context: Context): Int =
        prefs(context).getInt(KEY_OPACITY_PERCENT, 88).coerceIn(0, 100)

    fun setOpacityPercent(context: Context, value: Int) {
        prefs(context).edit { putInt(KEY_OPACITY_PERCENT, value.coerceIn(0, 100)) }
    }

    fun getThemeMode(context: Context): String =
        prefs(context).getString(KEY_THEME_MODE, "auto") ?: "auto"

    fun setThemeMode(context: Context, mode: String) {
        val safe = if (mode in setOf("auto", "dark", "light")) mode else "auto"
        prefs(context).edit { putString(KEY_THEME_MODE, safe) }
    }

    fun getTextScale(context: Context): String =
        prefs(context).getString(KEY_TEXT_SCALE, "normal") ?: "normal"

    fun setTextScale(context: Context, scale: String) {
        val safe = if (scale in setOf("small", "normal", "large")) scale else "normal"
        prefs(context).edit { putString(KEY_TEXT_SCALE, safe) }
    }

    fun getTextScaleFactor(context: Context): Float = when (getTextScale(context)) {
        "small" -> 0.88f
        "large" -> 1.14f
        else -> 1.0f
    }

    fun isShowBorder(context: Context): Boolean = prefs(context).getBoolean(KEY_SHOW_BORDER, true)
    fun setShowBorder(context: Context, show: Boolean) = prefs(context).edit { putBoolean(KEY_SHOW_BORDER, show) }

    fun isShowVerseBadge(context: Context): Boolean = prefs(context).getBoolean(KEY_SHOW_VERSE_BADGE, true)
    fun setShowVerseBadge(context: Context, show: Boolean) = prefs(context).edit { putBoolean(KEY_SHOW_VERSE_BADGE, show) }

    fun isShowShareButton(context: Context): Boolean = prefs(context).getBoolean(KEY_SHOW_SHARE_BUTTON, true)
    fun setShowShareButton(context: Context, show: Boolean) = prefs(context).edit { putBoolean(KEY_SHOW_SHARE_BUTTON, show) }

    fun isShowResetButton(context: Context): Boolean = prefs(context).getBoolean(KEY_SHOW_RESET_BUTTON, true)
    fun setShowResetButton(context: Context, show: Boolean) = prefs(context).edit { putBoolean(KEY_SHOW_RESET_BUTTON, show) }

    fun getRevision(context: Context): Long = prefs(context).getLong(KEY_REVISION, 0L)

    fun bumpRevision(context: Context): Long {
        val next = prefs(context).getLong(KEY_REVISION, 0L) + 1L
        prefs(context).edit { putLong(KEY_REVISION, next) }
        return next
    }
}
