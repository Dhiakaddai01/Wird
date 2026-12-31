package com.wird.ibadah.domain

import android.icu.util.IslamicCalendar
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object ArabicFormatting {
    private val arabicLocale = Locale.forLanguageTag("ar")
    private val arabicNumbers = NumberFormat.getIntegerInstance(arabicLocale)
    private val ummAlQuraLocale = Locale.forLanguageTag("ar-SA-u-ca-islamic-umalqura")

    fun number(value: Number): String = arabicNumbers.format(value.toLong())

    fun todayKey(): String = LocalDate.now().toString()

    fun dateKey(date: LocalDate): String = date.toString()

    fun todayHeaderLabel(): String {
        val formatter = DateTimeFormatter.ofPattern("EEEE، d MMMM", arabicLocale)
        return LocalDate.now().format(formatter)
    }

    fun hijriTodayLabel(): String {
        return try {
            val cal = IslamicCalendar(ummAlQuraLocale)
            val day = cal.get(IslamicCalendar.DAY_OF_MONTH)
            val months = arrayOf(
                "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
                "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
                "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
            )
            val monthIndex = cal.get(IslamicCalendar.MONTH).coerceIn(0, 11)
            "${number(day)} ${months[monthIndex]}"
        } catch (_: Exception) {
            todayHeaderLabel()
        }
    }

    fun formatDurationMinutes(seconds: Long): String {
        val totalMinutes = (seconds.coerceAtLeast(0L) / 60L).toInt()
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return if (hours > 0) "${number(hours)} س ${number(mins)} د" else "${number(mins)} د"
    }

    fun formatClockHms(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun formatIsoTime(iso: String): String {
        if (iso.isBlank()) return "ما زالت مفتوحة"
        return try {
            val zdt = Instant.parse(iso).atZone(ZoneId.systemDefault())
            DateTimeFormatter.ofPattern("HH:mm", Locale.US).format(zdt)
        } catch (_: Exception) {
            "--:--"
        }
    }

    fun formatIsoDateShort(iso: String): String {
        if (iso.isBlank()) return ""
        return try {
            val zdt = Instant.parse(iso).atZone(ZoneId.systemDefault())
            DateTimeFormatter.ofPattern("d MMM yyyy", arabicLocale).format(zdt)
        } catch (_: Exception) {
            iso.take(10)
        }
    }

    fun formatIsoDateTime(iso: String): String {
        if (iso.isBlank()) return ""
        return try {
            val zdt = Instant.parse(iso).atZone(ZoneId.systemDefault())
            DateTimeFormatter.ofPattern("d MMM، HH:mm", arabicLocale).format(zdt)
        } catch (_: Exception) {
            iso
        }
    }

    fun formatLocalDateArabic(dateKey: String, includeYear: Boolean = true): String {
        return try {
            val date = LocalDate.parse(dateKey)
            val pattern = if (includeYear) "EEEE، d MMMM yyyy" else "EEEE، d MMMM"
            date.format(DateTimeFormatter.ofPattern(pattern, arabicLocale))
        } catch (_: Exception) {
            dateKey
        }
    }

    fun formatMonthYear(year: Int, month: Int): String {
        val date = LocalDate.of(year, month, 1)
        return date.format(DateTimeFormatter.ofPattern("MMMM yyyy", arabicLocale))
    }

    fun stripArabicDiacritics(input: String): String {
        return input
            .replace(Regex("[\u064B-\u065F\u0670\u06D6-\u06ED]"), "")
            .replace("أ", "ا")
            .replace("إ", "ا")
            .replace("آ", "ا")
            .replace("ى", "ي")
            .replace("ة", "ه")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
    }
}
