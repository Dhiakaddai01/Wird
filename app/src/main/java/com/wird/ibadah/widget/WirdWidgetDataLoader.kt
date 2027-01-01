package com.wird.ibadah.widget

import android.content.Context
import com.wird.ibadah.data.WirdRepository
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.ThematicVerses
import com.wird.ibadah.model.DhikrCounter
import com.wird.ibadah.model.DuaItem
import com.wird.ibadah.model.QuranVerse
import com.wird.ibadah.model.ThematicVerseGroup
import java.time.LocalTime

data class VerseWidgetSnapshot(
    val verse: QuranVerse,
    val isFavorite: Boolean,
    val selectedCategory: String,
    val totalCount: Int
)

data class DuaWidgetSnapshot(
    val dua: DuaItem?,
    val displayTitle: String,
    val displayText: String,
    val badgeLabel: String,
    val todayReads: Int,
    val isImportant: Boolean,
    val importantOnly: Boolean,
    val hasCustomDuas: Boolean
)

data class DhikrWidgetSnapshot(
    val counter: DhikrCounter,
    val todayTotal: Int,
    val counterCount: Int,
    val resetArmed: Boolean
)

data class UnifiedWidgetSnapshot(
    val mode: String,
    val verse: VerseWidgetSnapshot,
    val dua: DuaWidgetSnapshot,
    val dhikr: DhikrWidgetSnapshot
)

object WirdWidgetDataLoader {
    @Volatile
    private var cachedGroups: List<ThematicVerseGroup>? = null

    private val defaultFallbackDua = DuaItem(
        id = "__starter_dua__",
        title = "دعاء جامع",
        category = "أدعية قرآنية",
        text = "رَبَّنَا آتِنَا فِي الدُّنْيَا حَسَنَةً وَفِي الْآخِرَةِ حَسَنَةً وَقِنَا عَذَابَ النَّارِ",
        source = "البقرة: ٢٠١",
        important = true
    )

    private val defaultFallbackCounter = DhikrCounter(
        id = "__starter_dhikr__",
        name = "سبحان الله وبحمده",
        goal = 33,
        count = 0,
        total = 0
    )

    fun loadVerseGroups(context: Context): List<ThematicVerseGroup> {
        cachedGroups?.let { if (it.isNotEmpty()) return it }
        val repo = WirdRepository(context.applicationContext)
        val loaded = repo.loadBundledThematicVerses()
        val resolved = if (loaded.isNotEmpty()) loaded else ThematicVerses.embeddedGroups
        cachedGroups = resolved
        return resolved
    }

    fun getVerseCategories(context: Context): List<String> =
        loadVerseGroups(context).map { it.category }

    fun filteredVerses(context: Context, category: String): List<QuranVerse> {
        val groups = loadVerseGroups(context)
        val matchingGroups = if (category.isBlank()) groups else groups.filter { it.category == category }
        val finalGroups = if (matchingGroups.isNotEmpty()) matchingGroups else groups
        return finalGroups.flatMap { g -> g.verses.map { v -> v.copy(category = g.category) } }
    }

    fun currentVerseSnapshot(context: Context): VerseWidgetSnapshot {
        val repo = WirdRepository(context.applicationContext)
        val state = repo.loadAppState()
        val selectedCategory = WirdWidgetPrefs.getVerseCategory(context)
        val pool = filteredVerses(context, selectedCategory)
        val savedRef = WirdWidgetPrefs.getVerseRef(context)

        val chosen = if (savedRef.isNotBlank()) {
            pool.firstOrNull { "${it.surah}:${it.ayah}" == savedRef }
        } else null

        val verse = chosen ?: run {
            val idx = if (pool.isNotEmpty()) {
                (WirdWidgetPrefs.getVerseIndex(context).coerceAtLeast(0)) % pool.size
            } else 0
            val fallback = pool.getOrNull(idx) ?: ThematicVerses.pickVerse(ThematicVerses.embeddedGroups)
            WirdWidgetPrefs.setVerseRef(context, "${fallback.surah}:${fallback.ayah}")
            fallback
        }

        val ref = "${verse.surah}:${verse.ayah}"
        val isFav = state.quranFavorites.any { it.id == ref }
        return VerseWidgetSnapshot(
            verse = verse,
            isFavorite = isFav,
            selectedCategory = selectedCategory,
            totalCount = pool.size
        )
    }

    fun advanceVerse(context: Context): QuranVerse {
        val selectedCategory = WirdWidgetPrefs.getVerseCategory(context)
        val pool = filteredVerses(context, selectedCategory)
        if (pool.isEmpty()) return ThematicVerses.pickVerse(ThematicVerses.embeddedGroups)

        val currentRef = WirdWidgetPrefs.getVerseRef(context)
        val currentIdx = pool.indexOfFirst { "${it.surah}:${it.ayah}" == currentRef }
        val nextIdx = if (currentIdx >= 0) {
            // Jump smoothly to a varied verse so each tap feels inspiring and fresh
            (currentIdx + 1) % pool.size
        } else {
            (WirdWidgetPrefs.getVerseIndex(context) + 1) % pool.size
        }
        val nextVerse = pool[nextIdx]
        WirdWidgetPrefs.setVerseIndex(context, nextIdx)
        WirdWidgetPrefs.setVerseRef(context, "${nextVerse.surah}:${nextVerse.ayah}")
        return nextVerse
    }

    fun currentTimeBadge(): String {
        val hour = LocalTime.now().hour
        return when (hour) {
            in 4..11 -> "وِرد الصباح"
            in 12..15 -> "دعاء اليوم"
            in 16..20 -> "وِرد المساء"
            else -> "سَكينة الليل"
        }
    }

    fun currentDuaSnapshot(context: Context): DuaWidgetSnapshot {
        val repo = WirdRepository(context.applicationContext)
        val state = repo.loadAppState()
        val importantOnly = WirdWidgetPrefs.isDuaImportantOnly(context)
        val today = ArabicFormatting.todayKey()
        val todayReads = state.duaReadings.count { it.day == today }

        val favoriteIds = state.duaFavorites.toSet()
        val rawDuas = state.duaItems
        val pool = if (importantOnly) {
            val filtered = rawDuas.filter { it.important || it.id in favoriteIds }
            filtered.ifEmpty { rawDuas }
        } else rawDuas

        if (pool.isEmpty()) {
            return DuaWidgetSnapshot(
                dua = null,
                displayTitle = defaultFallbackDua.title,
                displayText = defaultFallbackDua.text,
                badgeLabel = currentTimeBadge(),
                todayReads = todayReads,
                isImportant = false,
                importantOnly = importantOnly,
                hasCustomDuas = false
            )
        }

        val idx = (WirdWidgetPrefs.getDuaIndex(context).coerceAtLeast(0)) % pool.size
        val active = pool[idx]
        val isImp = active.important || active.id in favoriteIds
        val badge = if (isImp) "دعاء مهم" else active.category.ifBlank { currentTimeBadge() }

        return DuaWidgetSnapshot(
            dua = active,
            displayTitle = active.title.ifBlank { "دعاء" },
            displayText = active.text,
            badgeLabel = badge,
            todayReads = todayReads,
            isImportant = isImp,
            importantOnly = importantOnly,
            hasCustomDuas = true
        )
    }

    fun advanceDua(context: Context) {
        val repo = WirdRepository(context.applicationContext)
        val state = repo.loadAppState()
        val importantOnly = WirdWidgetPrefs.isDuaImportantOnly(context)
        val favoriteIds = state.duaFavorites.toSet()
        val pool = if (importantOnly) {
            state.duaItems.filter { it.important || it.id in favoriteIds }.ifEmpty { state.duaItems }
        } else state.duaItems
        if (pool.isEmpty()) return
        val next = (WirdWidgetPrefs.getDuaIndex(context) + 1) % pool.size
        WirdWidgetPrefs.setDuaIndex(context, next)
    }

    fun currentDhikrSnapshot(context: Context): DhikrWidgetSnapshot {
        val repo = WirdRepository(context.applicationContext)
        val state = repo.loadAppState()
        val today = ArabicFormatting.todayKey()
        val savedId = WirdWidgetPrefs.getDhikrId(context)
        val active = state.dhikrCounters.firstOrNull { it.id == savedId }
            ?: state.dhikrCounters.firstOrNull()
            ?: defaultFallbackCounter

        val todayTotal = state.dhikrDailyTotals[today] ?: 0
        return DhikrWidgetSnapshot(
            counter = active,
            todayTotal = todayTotal,
            counterCount = state.dhikrCounters.size,
            resetArmed = WirdWidgetPrefs.isResetArmed(context)
        )
    }

    fun currentUnifiedSnapshot(context: Context): UnifiedWidgetSnapshot {
        return UnifiedWidgetSnapshot(
            mode = WirdWidgetPrefs.getUnifiedMode(context),
            verse = currentVerseSnapshot(context),
            dua = currentDuaSnapshot(context),
            dhikr = currentDhikrSnapshot(context)
        )
    }
}
