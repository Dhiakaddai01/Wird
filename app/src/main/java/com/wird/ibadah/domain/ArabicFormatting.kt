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
    private val englishLocale = Locale.US
    private val arabicNumbers = NumberFormat.getIntegerInstance(arabicLocale)
    private val englishNumbers = NumberFormat.getIntegerInstance(englishLocale)
    private val ummAlQuraLocale = Locale.forLanguageTag("ar-SA-u-ca-islamic-umalqura")

    fun number(value: Number, lang: String = "ar"): String =
        if (lang == "en") englishNumbers.format(value.toLong()) else arabicNumbers.format(value.toLong())

    fun todayKey(): String = LocalDate.now().toString()

    fun dateKey(date: LocalDate): String = date.toString()

    fun todayHeaderLabel(lang: String = "ar"): String {
        val pattern = if (lang == "en") "EEEE, d MMMM" else "EEEE، d MMMM"
        val locale = if (lang == "en") englishLocale else arabicLocale
        return LocalDate.now().format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    fun hijriTodayLabel(lang: String = "ar"): String {
        return try {
            val cal = IslamicCalendar(ummAlQuraLocale)
            val day = cal.get(IslamicCalendar.DAY_OF_MONTH)
            val months = if (lang == "en") arrayOf(
                "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
                "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
                "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
            ) else arrayOf(
                "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
                "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
                "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
            )
            val monthIndex = cal.get(IslamicCalendar.MONTH).coerceIn(0, 11)
            "${number(day, lang)} ${months[monthIndex]}"
        } catch (_: Exception) {
            todayHeaderLabel(lang)
        }
    }

    fun formatDurationMinutes(seconds: Long, lang: String = "ar"): String {
        val totalMinutes = (seconds.coerceAtLeast(0L) / 60L).toInt()
        val hours = totalMinutes / 60
        val mins = totalMinutes % 60
        return if (lang == "en") {
            if (hours > 0) "${number(hours, lang)}h ${number(mins, lang)}m" else "${number(mins, lang)}m"
        } else {
            if (hours > 0) "${number(hours, lang)} س ${number(mins, lang)} د" else "${number(mins, lang)} د"
        }
    }

    fun formatClockHms(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun formatIsoTime(iso: String, lang: String = "ar"): String {
        if (iso.isBlank()) return if (lang == "en") "Still open" else "ما زالت مفتوحة"
        return try {
            val zdt = Instant.parse(iso).atZone(ZoneId.systemDefault())
            DateTimeFormatter.ofPattern("HH:mm", Locale.US).format(zdt)
        } catch (_: Exception) {
            "--:--"
        }
    }

    fun formatIsoDateShort(iso: String, lang: String = "ar"): String {
        if (iso.isBlank()) return ""
        return try {
            val zdt = Instant.parse(iso).atZone(ZoneId.systemDefault())
            DateTimeFormatter.ofPattern("d MMM yyyy", if (lang == "en") englishLocale else arabicLocale).format(zdt)
        } catch (_: Exception) {
            iso.take(10)
        }
    }

    fun formatIsoDateTime(iso: String, lang: String = "ar"): String {
        if (iso.isBlank()) return ""
        return try {
            val zdt = Instant.parse(iso).atZone(ZoneId.systemDefault())
            val pattern = if (lang == "en") "d MMM, HH:mm" else "d MMM، HH:mm"
            DateTimeFormatter.ofPattern(pattern, if (lang == "en") englishLocale else arabicLocale).format(zdt)
        } catch (_: Exception) {
            iso
        }
    }

    fun formatLocalDateArabic(dateKey: String, includeYear: Boolean = true, lang: String = "ar"): String {
        return try {
            val date = LocalDate.parse(dateKey)
            val pattern = when {
                lang == "en" && includeYear -> "EEEE, d MMMM yyyy"
                lang == "en" -> "EEEE, d MMMM"
                includeYear -> "EEEE، d MMMM yyyy"
                else -> "EEEE، d MMMM"
            }
            date.format(DateTimeFormatter.ofPattern(pattern, if (lang == "en") englishLocale else arabicLocale))
        } catch (_: Exception) {
            dateKey
        }
    }

    fun formatMonthYear(year: Int, month: Int, lang: String = "ar"): String {
        val date = LocalDate.of(year, month, 1)
        return date.format(DateTimeFormatter.ofPattern("MMMM yyyy", if (lang == "en") englishLocale else arabicLocale))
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
