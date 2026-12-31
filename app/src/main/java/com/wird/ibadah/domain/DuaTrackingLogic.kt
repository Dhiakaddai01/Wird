package com.wird.ibadah.domain

import com.wird.ibadah.model.DuaItem
import com.wird.ibadah.model.DuaReading
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class TrackedDuaSummary(
    val id: String,
    val title: String,
    val since: String,
    val readToday: Boolean,
    val presentDays: Int,
    val missedDays: Int,
    val lastReadAt: String
)

data class DuaReadingsSummary(
    val importantCount: Int,
    val totalReads: Int,
    val readsToday: Int,
    val presentDays: Int,
    val missedDays: Int,
    val tracked: List<TrackedDuaSummary>
)

object DuaTrackingLogic {
    fun recordDuaRead(readings: List<DuaReading>, duaId: String, at: Instant = Instant.now()): List<DuaReading> {
        val day = at.atZone(ZoneId.systemDefault()).toLocalDate().toString()
        val entry = DuaReading(duaId = duaId, day = day, readAt = at.toString())
        return (listOf(entry) + readings).take(10000)
    }

    fun setDuaImportance(dua: DuaItem, important: Boolean, todayKey: String = ArabicFormatting.todayKey()): DuaItem {
        return dua.copy(
            important = important,
            importantSince = if (important) {
                if (dua.important && dua.importantSince.isNotBlank()) dua.importantSince else todayKey
            } else ""
        )
    }

    private fun dayDistance(startKey: String, endKey: String): Int {
        return try {
            val start = LocalDate.parse(startKey)
            val end = LocalDate.parse(endKey)
            ChronoUnit.DAYS.between(start, end).toInt().coerceAtLeast(0)
        } catch (_: Exception) {
            0
        }
    }

    fun summarizeDuaReadings(
        duas: List<DuaItem>,
        readings: List<DuaReading>,
        todayKey: String = ArabicFormatting.todayKey()
    ): DuaReadingsSummary {
        val important = duas.filter { it.important }
        val tracked = important.map { dua ->
            val since = dua.importantSince.ifBlank { todayKey }
            val readDays = readings.asSequence()
                .filter { it.duaId == dua.id }
                .mapNotNull { reading ->
                    reading.day.ifBlank {
                        runCatching {
                            Instant.parse(reading.readAt).atZone(ZoneId.systemDefault()).toLocalDate().toString()
                        }.getOrNull()
                    }
                }
                .filter { it in since..todayKey }
                .toSet()

            val presentDays = readDays.count { it < todayKey }
            val elapsedDays = dayDistance(since, todayKey)
            val lastReadAt = readings.firstOrNull { it.duaId == dua.id }?.readAt.orEmpty()
            TrackedDuaSummary(
                id = dua.id,
                title = dua.title.ifBlank { "دعاء" },
                since = since,
                readToday = todayKey in readDays,
                presentDays = presentDays,
                missedDays = (elapsedDays - presentDays).coerceAtLeast(0),
                lastReadAt = lastReadAt
            )
        }
        val readsToday = readings.count { reading ->
            val day = reading.day.ifBlank {
                runCatching {
                    Instant.parse(reading.readAt).atZone(ZoneId.systemDefault()).toLocalDate().toString()
                }.getOrDefault("")
            }
            day == todayKey
        }
        return DuaReadingsSummary(
            importantCount = important.size,
            totalReads = readings.size,
            readsToday = readsToday,
            presentDays = tracked.sumOf { it.presentDays },
            missedDays = tracked.sumOf { it.missedDays },
            tracked = tracked
        )
    }
}
