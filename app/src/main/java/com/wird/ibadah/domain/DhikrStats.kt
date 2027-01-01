package com.wird.ibadah.domain

import com.wird.ibadah.model.AppState

/**
 * Single source of truth for displaying saved tasbih totals consistently across
 * Home, Dhikr, Profile, and Settings screens — preserving historical counts even
 * when individual counters are reset or deleted.
 */
object DhikrStats {
    fun totalSaved(app: AppState): Int {
        val countersSum = app.dhikrCounters.sumOf { it.total.coerceAtLeast(0) }
        val dailySum = app.dhikrDailyTotals.values.sumOf { it.coerceAtLeast(0) }
        return maxOf(app.dhikrArchivedTotal.coerceAtLeast(0), countersSum, dailySum)
    }

    fun todaySaved(app: AppState, todayKey: String = ArabicFormatting.todayKey()): Int {
        return (app.dhikrDailyTotals[todayKey] ?: 0).coerceAtLeast(0)
    }
}
