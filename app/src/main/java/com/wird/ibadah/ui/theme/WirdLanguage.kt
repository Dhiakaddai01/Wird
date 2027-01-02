package com.wird.ibadah.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.wird.ibadah.model.WirdRoute

val LocalWirdLang = staticCompositionLocalOf { "ar" }

@Composable
@ReadOnlyComposable
fun isEnglish(): Boolean = LocalWirdLang.current == "en"

@Composable
@ReadOnlyComposable
fun tr(ar: String, en: String): String = if (LocalWirdLang.current == "en") en else ar

fun trLang(lang: String, ar: String, en: String): String = if (lang == "en") en else ar

object WirdUrls {
    const val SOURCE_REPO = "https://github.com/DhiaDevX/Wird"
}

fun WirdRoute.localizedLabel(isEn: Boolean): String = if (!isEn) label else when (this) {
    WirdRoute.HOME -> "Today"
    WirdRoute.DHIKR -> "Tasbih"
    WirdRoute.DUA -> "Duas"
    WirdRoute.CHALLENGES -> "Challenges"
    WirdRoute.ACHIEVEMENTS -> "Achievements"
    WirdRoute.QURAN_FAVORITES -> "Saved Verses"
    WirdRoute.DAILY_PLAN -> "Daily Plan"
    WirdRoute.IDEAS -> "Ideas"
    WirdRoute.SHARES -> "Shares"
    WirdRoute.HADITHS -> "Hadiths"
    WirdRoute.PROFILE -> "Profile"
    WirdRoute.SETTINGS -> "Settings"
}

fun WirdRoute.localizedDockLabel(isEn: Boolean): String = when (this) {
    WirdRoute.HOME -> if (isEn) "Today" else "اليوم"
    WirdRoute.DHIKR -> if (isEn) "Tasbih" else "المسبحة"
    WirdRoute.DUA -> if (isEn) "Duas" else "الأدعية"
    WirdRoute.PROFILE -> if (isEn) "Card" else "البطاقة"
    else -> localizedLabel(isEn)
}
