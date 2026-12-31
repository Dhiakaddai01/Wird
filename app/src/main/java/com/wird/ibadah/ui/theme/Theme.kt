package com.wird.ibadah.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wird.ibadah.R

val AmiriFontFamily = FontFamily(
    Font(R.font.amiri, FontWeight.Normal),
    Font(R.font.amiri, FontWeight.Bold)
)

val IbmPlexArabicFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_arabic, FontWeight.Bold)
)

@Immutable
data class WirdColors(
    val isDark: Boolean,
    val page: Color,
    val page2: Color,
    val surface: Color,
    val surfaceStrong: Color,
    val barBg: Color,
    val dialogBg: Color,
    val inputBg: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val accent: Color,
    val accentDeep: Color,
    val accentSoft: Color,
    val gold: Color,
    val goldSoft: Color,
    val danger: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassRimTop: Color,
    val glassRimBottom: Color,
    val dockGlassBg: Color,
    val dockLens: Color
)

val ObsidianTokens = WirdColors(
    isDark = true,
    page = Color(0xFF0B1B2B),
    page2 = Color(0xFF113D49),
    surface = Color(0xE60F171F),
    surfaceStrong = Color(0xFF152C38),
    barBg = Color(0xF509121A),
    dialogBg = Color(0xFA0D1923),
    inputBg = Color(0xFF112834),
    ink = Color(0xFFEEF6F7),
    muted = Color(0xFFC5D7D9),
    line = Color(0x2ED6E2EA),
    accent = Color(0xFF8ED9C1),
    accentDeep = Color(0xFF0E6A5F),
    accentSoft = Color(0x338ED9C1),
    gold = Color(0xFFD7AE5E),
    goldSoft = Color(0x1FD7AE5E),
    danger = Color(0xFFE49D8B),
    glassFillTop = Color(0xCC162C39),
    glassFillBottom = Color(0xBF0B1722),
    glassRimTop = Color(0x52EEF6F7),
    glassRimBottom = Color(0x14D7AE5E),
    dockGlassBg = Color(0xD80A1824),
    dockLens = Color(0x388ED9C1)
)

val IvoryTokens = WirdColors(
    isDark = false,
    page = Color(0xFFF0EDE7),
    page2 = Color(0xFFE5E1D8),
    surface = Color(0xF5FFFFFC),
    surfaceStrong = Color(0xFFFFFEFA),
    barBg = Color(0xFAFFFEFA),
    dialogBg = Color(0xFCFFFEFA),
    inputBg = Color(0xFFFFFEFA),
    ink = Color(0xFF171C1B),
    muted = Color(0xFF4E5A58),
    line = Color(0x3D273632),
    accent = Color(0xFFA8D5C5),
    accentDeep = Color(0xFF356B59),
    accentSoft = Color(0x29356B59),
    gold = Color(0xFF8C6829),
    goldSoft = Color(0x1FC69D4D),
    danger = Color(0xFFB56C4F),
    glassFillTop = Color(0xE8FFFFFC),
    glassFillBottom = Color(0xCCFAF6EE),
    glassRimTop = Color(0xFFFFFFFF),
    glassRimBottom = Color(0x388C6829),
    dockGlassBg = Color(0xEBFFFCF6),
    dockLens = Color(0x2E356B59)
)

val LocalWirdColors = staticCompositionLocalOf { ObsidianTokens }

val WirdTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = AmiriFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 44.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = AmiriFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 36.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    titleSmall = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 26.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = IbmPlexArabicFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp
    )
)

val WirdShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WirdTheme(
    themePreference: String,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themePreference) {
        "light" -> false
        "dark" -> true
        else -> systemDark
    }
    val tokens = if (useDark) ObsidianTokens else IvoryTokens

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = tokens.accentDeep,
            onPrimary = Color(0xFFF6FBFA),
            primaryContainer = tokens.accentSoft,
            onPrimaryContainer = tokens.accent,
            secondary = tokens.gold,
            onSecondary = Color(0xFF141819),
            secondaryContainer = tokens.goldSoft,
            onSecondaryContainer = tokens.gold,
            background = tokens.page,
            onBackground = tokens.ink,
            surface = tokens.surfaceStrong,
            onSurface = tokens.ink,
            surfaceVariant = tokens.inputBg,
            onSurfaceVariant = tokens.muted,
            outline = tokens.line,
            error = tokens.danger,
            onError = Color(0xFF1A100D)
        )
    } else {
        lightColorScheme(
            primary = tokens.accentDeep,
            onPrimary = Color(0xFFFEFCFA),
            primaryContainer = tokens.accentSoft,
            onPrimaryContainer = tokens.accentDeep,
            secondary = tokens.gold,
            onSecondary = Color(0xFFFEFCFA),
            secondaryContainer = tokens.goldSoft,
            onSecondaryContainer = tokens.gold,
            background = tokens.page,
            onBackground = tokens.ink,
            surface = tokens.surfaceStrong,
            onSurface = tokens.ink,
            surfaceVariant = tokens.page2,
            onSurfaceVariant = tokens.muted,
            outline = tokens.line,
            error = tokens.danger,
            onError = Color(0xFFFEFCFA)
        )
    }

    CompositionLocalProvider(LocalWirdColors provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WirdTypography,
            shapes = WirdShapes,
            content = content
        )
    }
}
