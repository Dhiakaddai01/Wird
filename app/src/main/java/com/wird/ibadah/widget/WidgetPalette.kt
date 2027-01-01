package com.wird.ibadah.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class WidgetColors(
    val isDark: Boolean,
    val opacityPercent: Int,
    val aura: String,
    val ink: GlanceColorProvider,
    val muted: GlanceColorProvider,
    val accent: GlanceColorProvider,
    val onAccent: GlanceColorProvider,
    val gold: GlanceColorProvider,
    val undoTint: GlanceColorProvider,
    val pillBg: GlanceColorProvider,
    val accentPillBg: GlanceColorProvider,
    val undoPillBg: GlanceColorProvider,
    val moreTint: GlanceColorProvider,
    val innerPanelBg: GlanceColorProvider
)

object WidgetPalette {

    fun resolveIsDark(context: Context, widgetType: String = WirdWidgetPrefs.TYPE_VERSE): Boolean {
        return when (WirdWidgetPrefs.getThemeMode(context, widgetType)) {
            "dark" -> true
            "light" -> false
            else -> {
                val mode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                mode == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    fun colorsFor(context: Context, widgetType: String = WirdWidgetPrefs.TYPE_VERSE): WidgetColors {
        val isDark = resolveIsDark(context, widgetType)
        val opacity = WirdWidgetPrefs.getOpacityPercent(context, widgetType)
        val aura = WirdWidgetPrefs.getDhikrAura(context, widgetType)
        val pillBoost = if (opacity < 40) 0.14f else 0.0f

        val (darkAccent, lightAccent, darkPillAccent, lightPillAccent) = when (aura) {
            "gold" -> arrayOf(0xFFE7C980L, 0xFF9A7120L, 0xFF9D7728L, 0xFF9D7728L)
            "teal" -> arrayOf(0xFF8CDCE8L, 0xFF1A6B78L, 0xFF1D7885L, 0xFF1A6B78L)
            else -> arrayOf(0xFF8FE0C4L, 0xFF166153L, 0xFF1D7464L, 0xFF1A6658L)
        }

        return if (isDark) {
            WidgetColors(
                isDark = true,
                opacityPercent = opacity,
                aura = aura,
                ink = GlanceColorProvider(Color(0xFFF6F9F8)),
                muted = GlanceColorProvider(Color(0xFFB4C6C0)),
                accent = GlanceColorProvider(Color(darkAccent)),
                onAccent = GlanceColorProvider(Color(0xFFFAFDFF)),
                gold = GlanceColorProvider(Color(0xFFE0C078)),
                undoTint = GlanceColorProvider(Color(0xFFEEC882)),
                pillBg = GlanceColorProvider(Color(0xFFFFFFFF).copy(alpha = (0.14f + pillBoost).coerceAtMost(0.34f))),
                accentPillBg = GlanceColorProvider(Color(darkPillAccent).copy(alpha = 0.90f)),
                undoPillBg = GlanceColorProvider(Color(0xFFFFFFFF).copy(alpha = (0.16f + pillBoost).coerceAtMost(0.32f))),
                moreTint = GlanceColorProvider(Color(0xFFFFFFFF).copy(alpha = 0.62f)),
                innerPanelBg = GlanceColorProvider(Color(0xFFFFFFFF).copy(alpha = ((opacity / 100f) * 0.09f + 0.08f).coerceIn(0.08f, 0.18f)))
            )
        } else {
            WidgetColors(
                isDark = false,
                opacityPercent = opacity,
                aura = aura,
                ink = GlanceColorProvider(Color(0xFF0E2320)),
                muted = GlanceColorProvider(Color(0xFF4D665F)),
                accent = GlanceColorProvider(Color(lightAccent)),
                onAccent = GlanceColorProvider(Color(0xFFFFFFFF)),
                gold = GlanceColorProvider(Color(0xFF8F6B20)),
                undoTint = GlanceColorProvider(Color(0xFF8A5E18)),
                pillBg = GlanceColorProvider(Color(0xFF0E2A26).copy(alpha = (0.08f + pillBoost * 0.5f).coerceAtMost(0.22f))),
                accentPillBg = GlanceColorProvider(Color(lightPillAccent).copy(alpha = 0.94f)),
                undoPillBg = GlanceColorProvider(Color(0xFFB59148).copy(alpha = 0.22f)),
                moreTint = GlanceColorProvider(Color(0xFF0E2320).copy(alpha = 0.45f)),
                innerPanelBg = GlanceColorProvider(Color(0xFFFFFFFF).copy(alpha = ((opacity / 100f) * 0.36f + 0.20f).coerceIn(0.20f, 0.56f)))
            )
        }
    }

    fun computeCardAlpha(opacityPercent: Int): Int =
        ((opacityPercent.coerceIn(0, 100) / 100f) * 255f).roundToInt().coerceIn(0, 255)

    /**
     * Renders an iOS 27 Liquid Glass rounded squircle card with:
     * - Smooth translucent gradient base (exact 0..100% opacity)
     * - Diagonal luminous specular glass sheen at top edge
     * - Delicate inner refraction rim
     */
    fun renderGlassCardBitmap(
        isDark: Boolean,
        opacityPercent: Int,
        showBorder: Boolean,
        widthPx: Int = 340,
        heightPx: Int = 190,
        cornerRadiusPx: Float = 52f
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val alpha = computeCardAlpha(opacityPercent)
        val inset = 2.5f
        val rect = RectF(inset, inset, widthPx - inset, heightPx - inset)

        if (alpha > 0) {
            // Base frosted glass layer
            val baseColors = if (isDark) {
                intArrayOf(
                    AndroidColor.argb(alpha, 16, 30, 30),
                    AndroidColor.argb(alpha, 11, 22, 23),
                    AndroidColor.argb(alpha, 14, 28, 26)
                )
            } else {
                intArrayOf(
                    AndroidColor.argb(alpha, 253, 251, 247),
                    AndroidColor.argb(alpha, 244, 243, 238),
                    AndroidColor.argb(alpha, 234, 241, 238)
                )
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                    baseColors,
                    floatArrayOf(0f, 0.50f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, fillPaint)

            // iOS 27 Liquid Glass top specular light wash
            val sheenAlpha = ((alpha / 255f) * (if (isDark) 42f else 115f)).roundToInt().coerceIn(0, 140)
            val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, heightPx * 0.55f,
                    intArrayOf(
                        AndroidColor.argb(sheenAlpha, 255, 255, 255),
                        AndroidColor.argb(0, 255, 255, 255)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, sheenPaint)

            // Subtle luminous corner orb for depth
            val orbAlpha = ((alpha / 255f) * (if (isDark) 34f else 28f)).roundToInt().coerceIn(0, 50)
            val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    widthPx * 0.82f, heightPx * 0.16f, widthPx * 0.45f,
                    if (isDark) AndroidColor.argb(orbAlpha, 143, 224, 196)
                    else AndroidColor.argb(orbAlpha, 217, 182, 109),
                    AndroidColor.argb(0, 0, 0, 0),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, orbPaint)
        }

        if (showBorder) {
            // Crisp liquid-glass edge refraction highlight (brighter top, softer bottom)
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.6f
                shader = LinearGradient(
                    0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                    if (isDark) {
                        intArrayOf(
                            AndroidColor.argb(115, 255, 255, 255),
                            AndroidColor.argb(58, 224, 192, 120),
                            AndroidColor.argb(46, 255, 255, 255)
                        )
                    } else {
                        intArrayOf(
                            AndroidColor.argb(195, 255, 255, 255),
                            AndroidColor.argb(72, 181, 145, 72),
                            AndroidColor.argb(95, 255, 255, 255)
                        )
                    },
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, borderPaint)
        }
        return bitmap
    }

    /**
     * Renders the signature iOS 27 Liquid Glass glowing Tasbih Orb for the unlimited general counter.
     * The orbital progress glides smoothly in endless 33-count luminous cycles while the total rises infinitely.
     */
    fun renderDhikrOrbBitmap(
        totalCount: Int,
        isDark: Boolean,
        aura: String = "emerald",
        sizePx: Int = 256
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val cycleCount = totalCount % 33
        val isMilestone = totalCount > 0 && (totalCount % 33 == 0 || totalCount % 100 == 0)
        val progress = if (totalCount == 0) 0f else if (cycleCount == 0) 1f else cycleCount / 33f

        val (c1, c2, glowRgb) = when (aura) {
            "gold" -> Triple(0xFFF3D998.toInt(), 0xFFB88A30.toInt(), Triple(224, 192, 120))
            "teal" -> Triple(0xFF9BEBF5.toInt(), 0xFF28899B.toInt(), Triple(130, 224, 238))
            else -> Triple(0xFFA2F0D4.toInt(), 0xFF258570.toInt(), Triple(143, 224, 196))
        }
        val (gr, gg, gb) = glowRgb

        // Outer ambient halo glow
        val ambientRadius = sizePx * 0.49f
        val ambientAlpha = if (isMilestone) 120 else if (isDark) 68 else 46
        val ambientPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, ambientRadius,
                intArrayOf(
                    AndroidColor.argb(ambientAlpha, gr, gg, gb),
                    AndroidColor.argb(ambientAlpha / 4, gr, gg, gb),
                    AndroidColor.argb(0, gr, gg, gb)
                ),
                floatArrayOf(0.55f, 0.80f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, ambientRadius, ambientPaint)

        // Concentric outer whisper ring
        val outerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = if (isDark) AndroidColor.argb(58, 255, 255, 255) else AndroidColor.argb(52, gr, gg, gb)
        }
        canvas.drawCircle(cx, cy, sizePx * 0.435f, outerRingPaint)

        // Frosted inner glass orb disc
        val orbRadius = sizePx * 0.35f
        val orbFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx - orbRadius * 0.28f, cy - orbRadius * 0.32f, orbRadius * 1.35f,
                if (isDark) {
                    intArrayOf(
                        AndroidColor.argb(115, gr, gg, gb),
                        AndroidColor.argb(72, 16, 36, 34),
                        AndroidColor.argb(128, 7, 16, 17)
                    )
                } else {
                    intArrayOf(
                        AndroidColor.argb(235, 255, 255, 255),
                        AndroidColor.argb(200, 238, 246, 243),
                        AndroidColor.argb(180, 224, 236, 232)
                    )
                },
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, orbRadius, orbFill)

        // Specular curved highlight inside the liquid glass orb
        val specPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx, cy - orbRadius, cx, cy,
                intArrayOf(
                    AndroidColor.argb(if (isDark) 82 else 170, 255, 255, 255),
                    AndroidColor.argb(0, 255, 255, 255)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        val specRect = RectF(
            cx - orbRadius * 0.72f,
            cy - orbRadius * 0.88f,
            cx + orbRadius * 0.72f,
            cy + orbRadius * 0.08f
        )
        canvas.drawOval(specRect, specPaint)

        // Delicate rim around orb
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.0f
            shader = LinearGradient(
                cx - orbRadius, cy - orbRadius, cx + orbRadius, cy + orbRadius,
                intArrayOf(
                    AndroidColor.argb(if (isDark) 130 else 210, 255, 255, 255),
                    AndroidColor.argb(if (isDark) 60 else 80, gr, gg, gb)
                ),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, orbRadius, rimPaint)

        // Luminous orbital cycle track & arc
        val trackRadius = sizePx * 0.40f
        val strokeWidth = sizePx * 0.042f
        val arcRect = RectF(cx - trackRadius, cy - trackRadius, cx + trackRadius, cy + trackRadius)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            color = if (isDark) AndroidColor.argb(46, 255, 255, 255) else AndroidColor.argb(38, 14, 42, 38)
        }
        canvas.drawArc(arcRect, 0f, 360f, false, trackPaint)

        if (progress > 0f) {
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
                strokeCap = Paint.Cap.ROUND
                shader = LinearGradient(
                    0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                    if (isMilestone) intArrayOf(0xFFFFEAB0.toInt(), 0xFFD4A742.toInt())
                    else intArrayOf(c1, c2),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            val sweep = (progress * 360f).coerceAtLeast(8f)
            canvas.drawArc(arcRect, -90f, sweep, false, arcPaint)

            // Glowing bead floating at head of the orbital arc
            val angleRad = Math.toRadians((-90f + sweep).toDouble())
            val beadX = cx + (trackRadius * cos(angleRad)).toFloat()
            val beadY = cy + (trackRadius * sin(angleRad)).toFloat()
            val beadGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    beadX, beadY, strokeWidth * 1.9f,
                    AndroidColor.argb(if (isMilestone) 210 else 155, gr, gg, gb),
                    AndroidColor.argb(0, gr, gg, gb),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(beadX, beadY, strokeWidth * 1.9f, beadGlow)
            val beadCore = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFFFFFFFF.toInt()
            }
            canvas.drawCircle(beadX, beadY, strokeWidth * 0.56f, beadCore)
        }

        return bitmap
    }

    /**
     * Renders a sleek rounded horizontal luminous progress bar bitmap for the Unified widget.
     */
    fun renderProgressBarBitmap(
        progress: Float,
        completed: Boolean,
        isDark: Boolean,
        aura: String = "emerald",
        widthPx: Int = 360,
        heightPx: Int = 14
    ): Bitmap {
        val clamped = progress.coerceIn(0f, 1f)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val r = heightPx / 2f

        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) 0x30FFFFFF else 0x22176657
        }
        canvas.drawRoundRect(RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()), r, r, track)

        if (clamped > 0f) {
            val fillWidth = (widthPx * clamped).coerceAtLeast(heightPx.toFloat())
            val colors = when {
                completed || aura == "gold" -> intArrayOf(0xFFC59B42.toInt(), 0xFFF3D998.toInt())
                aura == "teal" -> intArrayOf(0xFF28899B.toInt(), 0xFF9BEBF5.toInt())
                isDark -> intArrayOf(0xFF2E8E78.toInt(), 0xFFA2F0D4.toInt())
                else -> intArrayOf(0xFF14564A.toInt(), 0xFF2B8876.toInt())
            }
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, fillWidth, 0f, colors, null, Shader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(RectF(0f, 0f, fillWidth, heightPx.toFloat()), r, r, fill)
        }
        return bitmap
    }
}
