package com.wird.ibadah.widget

import android.content.Context
import com.wird.ibadah.data.WirdRepository
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.ThematicVerses
import com.wird.ibadah.model.DhikrCounter
import com.wird.ibadah.model.DuaItem
import com.wird.ibadah.model.QuranVerse
import com.wird.ibadah.model.ThematicVerseGroup

data class VerseWidgetSnapshot(
    val verse: QuranVerse,
    val isFavorite: Boolean,
    val selectedCategory: String,
    val totalCount: Int,
    val maxChars: Int
)

data class DuaWidgetSnapshot(
    val dua: DuaItem?,
    val displayTitle: String,
    val displayText: String,
    val isMarkedRead: Boolean,
    val importantOnly: Boolean,
    val hasCustomDuas: Boolean
)

data class DhikrWidgetSnapshot(
    val counter: DhikrCounter,
    val todayTotal: Int,
    val lifetimeTotal: Int
)

data class UnifiedWidgetSnapshot(
    val mode: String,
    val verse: VerseWidgetSnapshot,
    val dua: DuaWidgetSnapshot,
    val dhikr: DhikrWidgetSnapshot
)

object WirdWidgetDataLoader {
    const val GENERAL_COUNTER_ID = "counter-general-widget"
    const val GENERAL_COUNTER_NAME = "المسبحة العامة"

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

    private val defaultGeneralCounter = DhikrCounter(
        id = GENERAL_COUNTER_ID,
        name = GENERAL_COUNTER_NAME,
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

    /**
     * Returns only concise verses under [maxChars] so the minimalist Verse widget never clips or overflows.
     * Falls back to the shortest available verses in the selected category if none fall strictly under [maxChars].
     */
    fun filteredShortVerses(
        context: Context,
        category: String,
        maxChars: Int = WirdWidgetPrefs.getVerseMaxChars(context)
    ): List<QuranVerse> {
        val pool = filteredVerses(context, category)
        if (pool.isEmpty()) return emptyList()
        val safeMax = maxChars.coerceIn(60, 220)
        val shortOnes = pool.filter { it.text.trim().length <= safeMax }
        return if (shortOnes.isNotEmpty()) {
            shortOnes
        } else {
            pool.sortedBy { it.text.trim().length }.take(20)
        }
    }

    fun currentVerseSnapshot(context: Context): VerseWidgetSnapshot {
        val repo = WirdRepository(context.applicationContext)
        val state = repo.loadAppState()
        val selectedCategory = WirdWidgetPrefs.getVerseCategory(context)
        val maxChars = WirdWidgetPrefs.getVerseMaxChars(context)
        val pool = filteredShortVerses(context, selectedCategory, maxChars)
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
            totalCount = pool.size,
            maxChars = maxChars
        )
    }

    fun advanceVerse(context: Context): QuranVerse {
        val selectedCategory = WirdWidgetPrefs.getVerseCategory(context)
        val maxChars = WirdWidgetPrefs.getVerseMaxChars(context)
        val pool = filteredShortVerses(context, selectedCategory, maxChars)
        if (pool.isEmpty()) return ThematicVerses.pickVerse(ThematicVerses.embeddedGroups)

        val currentRef = WirdWidgetPrefs.getVerseRef(context)
        val currentIdx = pool.indexOfFirst { "${it.surah}:${it.ayah}" == currentRef }
        val nextIdx = if (currentIdx >= 0) {
            (currentIdx + 1) % pool.size
        } else {
            (WirdWidgetPrefs.getVerseIndex(context) + 1) % pool.size
        }
        val nextVerse = pool[nextIdx]
        WirdWidgetPrefs.setVerseIndex(context, nextIdx)
        WirdWidgetPrefs.setVerseRef(context, "${nextVerse.surah}:${nextVerse.ayah}")
        return nextVerse
    }

    fun currentDuaSnapshot(context: Context): DuaWidgetSnapshot {
        val repo = WirdRepository(context.applicationContext)
        val state = repo.loadAppState()
        val importantOnly = WirdWidgetPrefs.isDuaImportantOnly(context)

        val favoriteIds = state.duaFavorites.toSet()
        val rawDuas = state.duaItems
        val pool = if (importantOnly) {
            rawDuas.filter { it.important || it.id in favoriteIds }.ifEmpty { rawDuas }
        } else rawDuas

        if (pool.isEmpty()) {
            return DuaWidgetSnapshot(
                dua = null,
                displayTitle = defaultFallbackDua.title,
                displayText = defaultFallbackDua.text,
                isMarkedRead = false,
                importantOnly = importantOnly,
                hasCustomDuas = false
            )
        }

        val idx = (WirdWidgetPrefs.getDuaIndex(context).coerceAtLeast(0)) % pool.size
        val active = pool[idx]
        val lastWidgetReadAt = WirdWidgetPrefs.getLastWidgetDuaReadingAt(context, active.id)
        val isMarkedRead = lastWidgetReadAt.isNotBlank() &&
            state.duaReadings.any { it.duaId == active.id && it.readAt == lastWidgetReadAt }

        return DuaWidgetSnapshot(
            dua = active,
            displayTitle = active.title.ifBlank { "دعاء" },
            displayText = active.text,
            isMarkedRead = isMarkedRead,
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
        val general = state.dhikrCounters.firstOrNull { it.id == GENERAL_COUNTER_ID }
            ?: defaultGeneralCounter
        val todayTotal = state.dhikrDailyTotals[today] ?: 0
        val lifetimeTotal = maxOf(state.dhikrArchivedTotal, state.dhikrCounters.sumOf { it.total })
        return DhikrWidgetSnapshot(
            counter = general,
            todayTotal = todayTotal,
            lifetimeTotal = lifetimeTotal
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
