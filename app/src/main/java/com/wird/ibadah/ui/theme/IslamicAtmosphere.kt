package com.wird.ibadah.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Time-of-day spiritual palette accent for the living ambient backdrop behind liquid glass.
 */
@Immutable
data class IslamicTimeAtmosphere(
    val periodLabel: String,
    val primaryGlow: Color,
    val secondaryGlow: Color,
    val tertiaryGlow: Color,
    val topBase: Color,
    val bottomBase: Color
)

fun currentIslamicAtmosphere(
    isDark: Boolean,
    hour: Int = LocalTime.now().hour,
    lang: String = "ar"
): IslamicTimeAtmosphere {
    val isEn = lang == "en"
    return when (hour) {
        in 4..6 -> if (isDark) {
            IslamicTimeAtmosphere(
                periodLabel = if (isEn) "Dawn Light" else "نور الفجر",
                primaryGlow = Color(0x402C6F7E),
                secondaryGlow = Color(0x36D7A56E),
                tertiaryGlow = Color(0x285B7FA6),
                topBase = Color(0xFF0A1626),
                bottomBase = Color(0xFF152E3E)
            )
        } else {
            IslamicTimeAtmosphere(
                periodLabel = if (isEn) "Dawn Light" else "نور الفجر",
                primaryGlow = Color(0x389DC9C2),
                secondaryGlow = Color(0x38E7C08E),
                tertiaryGlow = Color(0x24B8CFE2),
                topBase = Color(0xFFF3EFE8),
                bottomBase = Color(0xFFE7E2D8)
            )
        }

        in 7..14 -> if (isDark) {
            IslamicTimeAtmosphere(
                periodLabel = if (isEn) "Morning Calm" else "سكينة الضحى",
                primaryGlow = Color(0x381B7E74),
                secondaryGlow = Color(0x29C8A252),
                tertiaryGlow = Color(0x242A627A),
                topBase = Color(0xFF0A1926),
                bottomBase = Color(0xFF103A46)
            )
        } else {
            IslamicTimeAtmosphere(
                periodLabel = if (isEn) "Morning Calm" else "سكينة الضحى",
                primaryGlow = Color(0x3D9AD0BD),
                secondaryGlow = Color(0x2BDDBB74),
                tertiaryGlow = Color(0x26C4DCD4),
                topBase = Color(0xFFF3F0E9),
                bottomBase = Color(0xFFE4E6DF)
            )
        }

        in 15..18 -> if (isDark) {
            IslamicTimeAtmosphere(
                periodLabel = if (isEn) "Evening Peace" else "هدوء الأصيل",
                primaryGlow = Color(0x36C79248),
                secondaryGlow = Color(0x2E186666),
                tertiaryGlow = Color(0x26A87654),
                topBase = Color(0xFF0E1824),
                bottomBase = Color(0xFF1D2F3A)
            )
        } else {
            IslamicTimeAtmosphere(
                periodLabel = if (isEn) "Evening Peace" else "هدوء الأصيل",
                primaryGlow = Color(0x3CE0B979),
                secondaryGlow = Color(0x2E9BC4B7),
                tertiaryGlow = Color(0x28D4AE86),
                topBase = Color(0xFFF4EDE2),
                bottomBase = Color(0xFFE8DFD1)
            )
        }

        else -> if (isDark) {
            IslamicTimeAtmosphere(
                periodLabel = if (isEn) "Night Stillness" else "سكون الليل",
                primaryGlow = Color(0x38126368),
                secondaryGlow = Color(0x2AD7AE5E),
                tertiaryGlow = Color(0x2A1A3F59),
                topBase = Color(0xFF07131F),
                bottomBase = Color(0xFF0E2C38)
            )
        } else {
            IslamicTimeAtmosphere(
                periodLabel = if (isEn) "Night Stillness" else "سكون الليل",
                primaryGlow = Color(0x328DBDB2),
                secondaryGlow = Color(0x26C9A55A),
                tertiaryGlow = Color(0x22AEBECC),
                topBase = Color(0xFFEDEAE3),
                bottomBase = Color(0xFFE0DDD5)
            )
        }
    }
}

/**
 * Full-screen living Islamic ambient backdrop combining:
 * - Soft time-of-day gradient mesh
 * - Slowly breathing luminous aurora orbs that shine through Liquid Glass cards
 * - Delicate procedural 8-pointed Rub el Hizb geometric lattice
 */
@Composable
fun IslamicAmbientBackdrop(
    modifier: Modifier = Modifier
) {
    val colors = LocalWirdColors.current
    val atmosphere = remember(colors.isDark) { currentIslamicAtmosphere(colors.isDark) }

    val topBase by animateColorAsState(atmosphere.topBase, tween(900), label = "topBase")
    val bottomBase by animateColorAsState(atmosphere.bottomBase, tween(900), label = "bottomBase")
    val glowA by animateColorAsState(atmosphere.primaryGlow, tween(900), label = "glowA")
    val glowB by animateColorAsState(atmosphere.secondaryGlow, tween(900), label = "glowB")
    val glowC by animateColorAsState(atmosphere.tertiaryGlow, tween(900), label = "glowC")

    val infinite = rememberInfiniteTransition(label = "islamic_ambient")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_drift"
    )
    val patternSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 160000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pattern_spin"
    )

    val latticeColor = if (colors.isDark) {
        colors.gold.copy(alpha = 0.055f)
    } else {
        colors.accentDeep.copy(alpha = 0.055f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(topBase, bottomBase)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft aurora orbs behind frosted glass surfaces
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowA, Color.Transparent),
                    center = Offset(w * (0.20f + 0.16f * drift), h * (0.14f + 0.06f * drift)),
                    radius = maxOf(w, h) * 0.56f
                ),
                center = Offset(w * (0.20f + 0.16f * drift), h * (0.14f + 0.06f * drift)),
                radius = maxOf(w, h) * 0.56f
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowB, Color.Transparent),
                    center = Offset(w * (0.86f - 0.14f * drift), h * (0.28f + 0.10f * drift)),
                    radius = maxOf(w, h) * 0.48f
                ),
                center = Offset(w * (0.86f - 0.14f * drift), h * (0.28f + 0.10f * drift)),
                radius = maxOf(w, h) * 0.48f
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowC, Color.Transparent),
                    center = Offset(w * (0.50f + 0.12f * (0.5f - drift)), h * (0.84f - 0.08f * drift)),
                    radius = maxOf(w, h) * 0.55f
                ),
                center = Offset(w * (0.50f + 0.12f * (0.5f - drift)), h * (0.84f - 0.08f * drift)),
                radius = maxOf(w, h) * 0.55f
            )

            // Large subtle rotating Khatam / Rub el Hizb watermark in the upper background
            val medallionRadius = min(w, h) * 0.46f
            val medallionCenter = Offset(w * 0.5f, h * 0.18f)
            rotate(degrees = patternSpin, pivot = medallionCenter) {
                drawRubElHizb(
                    center = medallionCenter,
                    radius = medallionRadius,
                    color = latticeColor,
                    strokeWidth = 1.25f
                )
                drawRubElHizb(
                    center = medallionCenter,
                    radius = medallionRadius * 0.68f,
                    color = latticeColor.copy(alpha = latticeColor.alpha * 0.85f),
                    strokeWidth = 1f
                )
                drawCircle(
                    color = latticeColor.copy(alpha = latticeColor.alpha * 0.7f),
                    radius = medallionRadius * 0.86f,
                    center = medallionCenter,
                    style = Stroke(width = 0.9f)
                )
            }

            // Delicate lower geometric anchor ring
            val lowerCenter = Offset(w * 0.5f, h * 0.92f)
            rotate(degrees = -patternSpin * 0.6f, pivot = lowerCenter) {
                drawRubElHizb(
                    center = lowerCenter,
                    radius = min(w, h) * 0.34f,
                    color = latticeColor.copy(alpha = latticeColor.alpha * 0.65f),
                    strokeWidth = 1f
                )
            }
        }
    }
}

/**
 * Draws a crisp Islamic 8-pointed star (Rub el Hizb / two overlapping rotated squares).
 */
fun DrawScope.drawRubElHizb(
    center: Offset,
    radius: Float,
    color: Color,
    strokeWidth: Float = 1.5f,
    filled: Boolean = false
) {
    val squareSide = radius * 1.414f
    val half = squareSide / 2f
    val topLeft = Offset(center.x - half, center.y - half)
    val rectSize = Size(squareSide, squareSide)

    if (filled) {
        drawRect(color = color, topLeft = topLeft, size = rectSize)
        rotate(degrees = 45f, pivot = center) {
            drawRect(color = color, topLeft = topLeft, size = rectSize)
        }
    } else {
        drawRect(
            color = color,
            topLeft = topLeft,
            size = rectSize,
            style = Stroke(width = strokeWidth)
        )
        rotate(degrees = 45f, pivot = center) {
            drawRect(
                color = color,
                topLeft = topLeft,
                size = rectSize,
                style = Stroke(width = strokeWidth)
            )
        }
    }
}

/**
 * Draws a fine 12-petal Islamic rosette used inside hero headers or Tasbih medallions.
 */
fun DrawScope.drawIslamicRosette(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    points: Int = 8,
    color: Color,
    strokeWidth: Float = 1.4f
) {
    val path = Path()
    val total = points * 2
    for (i in 0 until total) {
        val angle = (i * 2.0 * PI / total) - PI / 2.0
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color, style = Stroke(width = strokeWidth))
}
