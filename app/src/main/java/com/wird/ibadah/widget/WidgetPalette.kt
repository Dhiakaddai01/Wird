package com.wird.ibadah.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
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
    val ink: GlanceColorProvider,
    val muted: GlanceColorProvider,
    val accent: GlanceColorProvider,
    val onAccent: GlanceColorProvider,
    val gold: GlanceColorProvider,
    val danger: GlanceColorProvider,
    val favorite: GlanceColorProvider,
    val pillBg: GlanceColorProvider,
    val accentPillBg: GlanceColorProvider,
    val goldPillBg: GlanceColorProvider,
    val innerPanelBg: GlanceColorProvider
)

object WidgetPalette {

    fun resolveIsDark(context: Context): Boolean {
        return when (WirdWidgetPrefs.getThemeMode(context)) {
            "dark" -> true
            "light" -> false
            else -> {
                val mode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                mode == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    fun colorsFor(context: Context): WidgetColors {
        val isDark = resolveIsDark(context)
        val opacity = WirdWidgetPrefs.getOpacityPercent(context)
        // Subtle pill contrast boost when background becomes very transparent so buttons stay crisp
        val pillBoost = if (opacity < 40) 0.16f else 0.0f
        return if (isDark) {
            WidgetColors(
                isDark = true,
                opacityPercent = opacity,
                ink = GlanceColorProvider(Color(0xFFF3F6F4)),
                muted = GlanceColorProvider(Color(0xFFA9BCB5)),
                accent = GlanceColorProvider(Color(0xFF8ED9C1)),
                onAccent = GlanceColorProvider(Color(0xFFF7FCFA)),
                gold = GlanceColorProvider(Color(0xFFDDBB72)),
                danger = GlanceColorProvider(Color(0xFFEF8C83)),
                favorite = GlanceColorProvider(Color(0xFFEF7F86)),
                pillBg = GlanceColorProvider(Color(0xFFFFFFFF).copy(alpha = (0.14f + pillBoost).coerceAtMost(0.36f))),
                accentPillBg = GlanceColorProvider(Color(0xFF1F7464).copy(alpha = 0.94f)),
                goldPillBg = GlanceColorProvider(Color(0xFFDDBB72).copy(alpha = (0.16f + pillBoost * 0.5f).coerceAtMost(0.30f))),
                innerPanelBg = GlanceColorProvider(Color(0xFF061110).copy(alpha = ((opacity / 100f) * 0.42f + 0.14f).coerceIn(0.14f, 0.56f)))
            )
        } else {
            WidgetColors(
                isDark = false,
                opacityPercent = opacity,
                ink = GlanceColorProvider(Color(0xFF102420)),
                muted = GlanceColorProvider(Color(0xFF4F6760)),
                accent = GlanceColorProvider(Color(0xFF166153)),
                onAccent = GlanceColorProvider(Color(0xFFFFFFFF)),
                gold = GlanceColorProvider(Color(0xFF936F24)),
                danger = GlanceColorProvider(Color(0xFFB33E36)),
                favorite = GlanceColorProvider(Color(0xFFC2484E)),
                pillBg = GlanceColorProvider(Color(0xFF123C34).copy(alpha = (0.09f + pillBoost * 0.6f).coerceAtMost(0.24f))),
                accentPillBg = GlanceColorProvider(Color(0xFF1A6658).copy(alpha = 0.96f)),
                goldPillBg = GlanceColorProvider(Color(0xFFB59148).copy(alpha = (0.16f + pillBoost * 0.4f).coerceAtMost(0.28f))),
                innerPanelBg = GlanceColorProvider(Color(0xFFFFFFFF).copy(alpha = ((opacity / 100f) * 0.48f + 0.12f).coerceIn(0.12f, 0.62f)))
            )
        }
    }

    /**
     * Renders a crisp rounded glass gradient card with exact dynamic opacity (0..100%)
     * and optional delicate gold hairline border.
     * Modestly sized (320x180 px) so memory stays tiny (~230 KB) inside RemoteViews limits.
     */
    fun computeCardAlpha(opacityPercent: Int): Int =
        ((opacityPercent.coerceIn(0, 100) / 100f) * 255f).roundToInt().coerceIn(0, 255)

    fun renderGlassCardBitmap(
        isDark: Boolean,
        opacityPercent: Int,
        showBorder: Boolean,
        widthPx: Int = 320,
        heightPx: Int = 180,
        cornerRadiusPx: Float = 40f
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val alpha = computeCardAlpha(opacityPercent)
        val inset = 2f
        val rect = RectF(inset, inset, widthPx - inset, heightPx - inset)

        if (alpha > 0) {
            val startCol: Int
            val centerCol: Int
            val endCol: Int
            if (isDark) {
                startCol = AndroidColor.argb(alpha, 10, 22, 21)
                centerCol = AndroidColor.argb(alpha, 14, 30, 27)
                endCol = AndroidColor.argb(alpha, 17, 39, 34)
            } else {
                startCol = AndroidColor.argb(alpha, 250, 247, 240)
                centerCol = AndroidColor.argb(alpha, 242, 239, 230)
                endCol = AndroidColor.argb(alpha, 231, 239, 234)
            }
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                    intArrayOf(startCol, centerCol, endCol),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, fillPaint)
        }

        if (showBorder) {
            val borderAlpha = if (isDark) 82 else 66
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.2f
                color = if (isDark) {
                    AndroidColor.argb(borderAlpha, 217, 182, 109)
                } else {
                    AndroidColor.argb(borderAlpha, 181, 145, 72)
                }
            }
            canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, borderPaint)
        }
        return bitmap
    }

    /**
     * Renders a compact, crisp antialiased circular progress ring bitmap for the Tasbih widget.
     */
    fun renderDhikrRingBitmap(
        count: Int,
        goal: Int,
        isDark: Boolean,
        sizePx: Int = 192
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val safeGoal = goal.coerceAtLeast(1)
        val progress = (count.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
        val completed = count >= safeGoal

        val strokeWidth = sizePx * 0.088f
        val inset = strokeWidth * 1.15f
        val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)
        val cx = sizePx / 2f
        val cy = sizePx / 2f
        val radius = (sizePx - inset * 2f) / 2f

        val innerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isDark) {
                if (completed) 0x2BDDBB72 else 0x1A8ED9C1
            } else {
                if (completed) 0x20B59148 else 0x141A6658
            }
        }
        canvas.drawCircle(cx, cy, radius - strokeWidth * 0.65f, innerFillPaint)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            color = if (isDark) 0x34FFFFFF else 0x24176657
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(rect, 0f, 360f, false, trackPaint)

        val hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = 1.6f
            color = if (isDark) 0x38DDBB72 else 0x33B59148
        }
        canvas.drawCircle(cx, cy, radius - strokeWidth * 0.95f, hairlinePaint)

        if (progress > 0f) {
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
                strokeCap = Paint.Cap.ROUND
                shader = if (completed) {
                    LinearGradient(
                        0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                        intArrayOf(0xFFE7CA82.toInt(), 0xFFC59B42.toInt()),
                        null,
                        Shader.TileMode.CLAMP
                    )
                } else {
                    LinearGradient(
                        0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                        if (isDark) {
                            intArrayOf(0xFF9BE4CC.toInt(), 0xFF3E9C87.toInt())
                        } else {
                            intArrayOf(0xFF2B8876.toInt(), 0xFF14564A.toInt())
                        },
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
            }
            val sweep = (progress * 360f).coerceAtLeast(6f)
            canvas.drawArc(rect, -90f, sweep, false, arcPaint)

            val angleRad = Math.toRadians((-90f + sweep).toDouble())
            val dotX = cx + (radius * cos(angleRad)).toFloat()
            val dotY = cy + (radius * sin(angleRad)).toFloat()
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = if (completed) 0xFFFFF0C4.toInt() else if (isDark) 0xFFE9FFF7.toInt() else 0xFFFFFFFF.toInt()
            }
            canvas.drawCircle(dotX, dotY, strokeWidth * 0.28f, dotPaint)
        }
        return bitmap
    }

    /**
     * Renders a crisp rounded horizontal progress bar bitmap for the Unified widget Tasbih strip.
     */
    fun renderProgressBarBitmap(
        progress: Float,
        completed: Boolean,
        isDark: Boolean,
        widthPx: Int = 360,
        heightPx: Int = 14
    ): Bitmap {
        val clamped = progress.coerceIn(0f, 1f)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val r = heightPx / 2f

        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) 0x33FFFFFF else 0x22176657
        }
        canvas.drawRoundRect(RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()), r, r, track)

        if (clamped > 0f) {
            val fillWidth = (widthPx * clamped).coerceAtLeast(heightPx.toFloat())
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, fillWidth, 0f,
                    when {
                        completed -> intArrayOf(0xFFC59B42.toInt(), 0xFFE9CB86.toInt())
                        isDark -> intArrayOf(0xFF3E9C87.toInt(), 0xFF9BE4CC.toInt())
                        else -> intArrayOf(0xFF14564A.toInt(), 0xFF2B8876.toInt())
                    },
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(0f, 0f, fillWidth, heightPx.toFloat()), r, r, fill)
        }
        return bitmap
    }
}
