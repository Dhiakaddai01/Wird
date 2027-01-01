package com.wird.ibadah.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import kotlin.math.cos
import kotlin.math.sin

object WidgetPalette {
    val ink = ColorProvider(day = Color(0xFF102420), night = Color(0xFFF0F4F1))
    val muted = ColorProvider(day = Color(0xFF536B64), night = Color(0xFFA0B3AC))
    val accent = ColorProvider(day = Color(0xFF176657), night = Color(0xFF8ED9C1))
    val onAccent = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFFF6FBF9))
    val gold = ColorProvider(day = Color(0xFF9C7628), night = Color(0xFFD9B66D))
    val danger = ColorProvider(day = Color(0xFFB34038), night = Color(0xFFEA847B))
    val favorite = ColorProvider(day = Color(0xFFC24A4E), night = Color(0xFFEB7D82))
    val subtleDivider = ColorProvider(day = Color(0x1F102420), night = Color(0x22FFFFFF))

    fun isSystemDark(context: Context): Boolean {
        val mode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return mode == Configuration.UI_MODE_NIGHT_YES
    }

    /**
     * Renders a compact, crisp antialiased circular progress ring bitmap for the Tasbih widget.
     * Sized modestly (<= 192x192 px) to remain well inside RemoteViews bitmap memory limits.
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

        // Subtle inner radial circle fill
        val innerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = if (isDark) {
                if (completed) 0x26D9B66D else 0x168ED9C1
            } else {
                if (completed) 0x1CB59148 else 0x121E6B5D
            }
        }
        canvas.drawCircle(cx, cy, radius - strokeWidth * 0.65f, innerFillPaint)

        // Background track ring
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            color = if (isDark) 0x2EFFFFFF else 0x22176657
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawArc(rect, 0f, 360f, false, trackPaint)

        // Delicate thin gold hairline inside ring for Islamic architectural feel
        val hairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = 1.6f
            color = if (isDark) 0x33D9B66D else 0x33B59148
        }
        canvas.drawCircle(cx, cy, radius - strokeWidth * 0.95f, hairlinePaint)

        // Progress arc
        if (progress > 0f) {
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
                strokeCap = Paint.Cap.ROUND
                shader = if (completed) {
                    LinearGradient(
                        0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                        intArrayOf(0xFFE5C77E.toInt(), 0xFFC59B42.toInt()),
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

            // Small luminous bead at tip of progress arc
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
            color = if (isDark) 0x2BFFFFFF else 0x1E176657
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
