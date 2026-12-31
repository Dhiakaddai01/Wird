package com.wird.ibadah.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modern, cohesive Islamic vector icon library crafted on a 24x24 grid
 * with smooth rounded 1.85dp strokes and clean filled active states.
 * Designed in a contemporary geometric style inspired by HugeIcons / Solar Islamic packs.
 */
object IslamicIcons {
    private val Ink = SolidColor(Color.Black)
    private const val STROKE = 1.8f

    private fun icon(name: String, autoMirror: Boolean = false, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = "Islamic.$name",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
            autoMirror = autoMirror
        ).apply(block).build()
    }

    private fun ImageVector.Builder.strokePath(
        width: Float = STROKE,
        block: PathBuilder.() -> Unit
    ) {
        path(
            fill = null,
            stroke = Ink,
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }

    private fun ImageVector.Builder.fillPath(
        alpha: Float = 1f,
        fillType: PathFillType = PathFillType.NonZero,
        block: PathBuilder.() -> Unit
    ) {
        path(
            fill = Ink,
            fillAlpha = alpha,
            pathFillType = fillType,
            pathBuilder = block
        )
    }

    // ------------------------------------------------------------------
    // 1. Primary Islamic Navigation & Section Icons
    // ------------------------------------------------------------------

    /** Mosque dome with pointed ogee silhouette, finial, and mihrab archway */
    val MosqueHome: ImageVector by lazy {
        icon("MosqueHome") {
            strokePath {
                // Finial tip
                moveTo(12f, 2.5f)
                lineTo(12f, 4.6f)
                // Dome left -> apex -> right
                moveTo(5.6f, 11.4f)
                curveTo(5.6f, 7.6f, 9.0f, 6.2f, 12f, 4.6f)
                curveTo(15.0f, 6.2f, 18.4f, 7.6f, 18.4f, 11.4f)
                // Side walls and base
                lineTo(19.6f, 11.4f)
                lineTo(19.6f, 20.5f)
                lineTo(4.4f, 20.5f)
                lineTo(4.4f, 11.4f)
                close()
                // Mihrab doorway
                moveTo(9.4f, 20.5f)
                lineTo(9.4f, 16.4f)
                curveTo(9.4f, 14.6f, 10.8f, 13.8f, 12f, 13.0f)
                curveTo(13.2f, 13.8f, 14.6f, 14.6f, 14.6f, 16.4f)
                lineTo(14.6f, 20.5f)
                // Decorative base line
                moveTo(3.0f, 20.5f)
                lineTo(21.0f, 20.5f)
            }
        }
    }

    val MosqueHomeFilled: ImageVector by lazy {
        icon("MosqueHomeFilled") {
            strokePath(width = 1.6f) {
                moveTo(12f, 2.5f)
                lineTo(12f, 4.6f)
            }
            fillPath(fillType = PathFillType.EvenOdd) {
                moveTo(12f, 4.3f)
                curveTo(15.2f, 6.0f, 18.7f, 7.5f, 18.7f, 11.2f)
                lineTo(19.8f, 11.2f)
                curveTo(20.4f, 11.2f, 20.8f, 11.6f, 20.8f, 12.2f)
                lineTo(20.8f, 20.2f)
                curveTo(20.8f, 20.9f, 20.3f, 21.4f, 19.6f, 21.4f)
                lineTo(4.4f, 21.4f)
                curveTo(3.7f, 21.4f, 3.2f, 20.9f, 3.2f, 20.2f)
                lineTo(3.2f, 12.2f)
                curveTo(3.2f, 11.6f, 3.6f, 11.2f, 4.2f, 11.2f)
                lineTo(5.3f, 11.2f)
                curveTo(5.3f, 7.5f, 8.8f, 6.0f, 12f, 4.3f)
                close()
                // Doorway cutout
                moveTo(9.4f, 21.4f)
                lineTo(9.4f, 16.5f)
                curveTo(9.4f, 14.5f, 10.8f, 13.7f, 12f, 12.9f)
                curveTo(13.2f, 13.7f, 14.6f, 14.5f, 14.6f, 16.5f)
                lineTo(14.6f, 21.4f)
                close()
            }
        }
    }

    /** Tasbih prayer beads loop with imam bead & hanging tassel */
    val TasbihBeads: ImageVector by lazy {
        icon("TasbihBeads") {
            val cx = 12f
            val cy = 9.6f
            val r = 6.2f
            val count = 10
            // Subtle inner cord
            strokePath(width = 1.25f) {
                moveTo(cx, cy - r)
                arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx, cy + r)
                arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx, cy - r)
            }
            // Evenly spaced prayer beads
            for (i in 0 until count) {
                if (i == 5) continue // bottom reserved for imam bead
                val angle = -PI / 2.0 + i * (2.0 * PI / count)
                val bx = cx + (r * cos(angle)).toFloat()
                val by = cy + (r * sin(angle)).toFloat()
                fillPath {
                    moveTo(bx + 1.45f, by)
                    arcTo(1.45f, 1.45f, 0f, isMoreThanHalf = false, isPositiveArc = true, bx - 1.45f, by)
                    arcTo(1.45f, 1.45f, 0f, isMoreThanHalf = false, isPositiveArc = true, bx + 1.45f, by)
                    close()
                }
            }
            // Imam divider bead + tassel
            strokePath(width = 1.65f) {
                moveTo(12f, 15.6f)
                lineTo(12f, 18.2f)
                // Tassel flares
                moveTo(12f, 18.2f)
                lineTo(9.8f, 21.4f)
                moveTo(12f, 18.2f)
                lineTo(12f, 21.8f)
                moveTo(12f, 18.2f)
                lineTo(14.2f, 21.4f)
            }
            fillPath {
                moveTo(13.85f, 15.9f)
                arcTo(1.85f, 1.85f, 0f, isMoreThanHalf = false, isPositiveArc = true, 10.15f, 15.9f)
                arcTo(1.85f, 1.85f, 0f, isMoreThanHalf = false, isPositiveArc = true, 13.85f, 15.9f)
                close()
            }
        }
    }

    val TasbihBeadsFilled: ImageVector by lazy {
        icon("TasbihBeadsFilled") {
            val cx = 12f
            val cy = 9.5f
            val r = 6.2f
            val count = 10
            strokePath(width = 1.6f) {
                moveTo(cx, cy - r)
                arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx, cy + r)
                arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx, cy - r)
            }
            for (i in 0 until count) {
                if (i == 5) continue
                val angle = -PI / 2.0 + i * (2.0 * PI / count)
                val bx = cx + (r * cos(angle)).toFloat()
                val by = cy + (r * sin(angle)).toFloat()
                fillPath {
                    moveTo(bx + 1.85f, by)
                    arcTo(1.85f, 1.85f, 0f, isMoreThanHalf = false, isPositiveArc = true, bx - 1.85f, by)
                    arcTo(1.85f, 1.85f, 0f, isMoreThanHalf = false, isPositiveArc = true, bx + 1.85f, by)
                    close()
                }
            }
            fillPath {
                moveTo(12f, 14.0f)
                curveTo(13.3f, 14.0f, 14.2f, 14.9f, 14.2f, 16.0f)
                curveTo(14.2f, 17.0f, 13.6f, 17.7f, 13.1f, 18.0f)
                lineTo(15.0f, 21.6f)
                lineTo(9.0f, 21.6f)
                lineTo(10.9f, 18.0f)
                curveTo(10.4f, 17.7f, 9.8f, 17.0f, 9.8f, 16.0f)
                curveTo(9.8f, 14.9f, 10.7f, 14.0f, 12f, 14.0f)
                close()
            }
        }
    }

    /** Cupped raised palms in supplication (Dua) with serene crescent glow above */
    val DuaHands: ImageVector by lazy {
        icon("DuaHands") {
            strokePath {
                // Left raised palm
                moveTo(11.3f, 19.8f)
                lineTo(11.3f, 12.6f)
                curveTo(11.3f, 11.4f, 10.2f, 10.8f, 9.4f, 11.5f)
                lineTo(7.1f, 13.6f)
                lineTo(5.6f, 9.2f)
                curveTo(5.2f, 8.2f, 4.0f, 8.6f, 3.8f, 9.6f)
                lineTo(3.4f, 14.8f)
                curveTo(3.2f, 17.6f, 5.2f, 19.8f, 7.9f, 19.8f)
                close()
                // Right raised palm
                moveTo(12.7f, 19.8f)
                lineTo(12.7f, 12.6f)
                curveTo(12.7f, 11.4f, 13.8f, 10.8f, 14.6f, 11.5f)
                lineTo(16.9f, 13.6f)
                lineTo(18.4f, 9.2f)
                curveTo(18.8f, 8.2f, 20.0f, 8.6f, 20.2f, 9.6f)
                lineTo(20.6f, 14.8f)
                curveTo(20.8f, 17.6f, 18.8f, 19.8f, 16.1f, 19.8f)
                close()
                // Upward serene starspark above hands
                moveTo(12f, 3.4f)
                lineTo(12f, 7.4f)
                moveTo(10.0f, 5.4f)
                lineTo(14.0f, 5.4f)
            }
        }
    }

    val DuaHandsFilled: ImageVector by lazy {
        icon("DuaHandsFilled") {
            fillPath {
                // Left hand filled
                moveTo(11.3f, 20.3f)
                lineTo(7.8f, 20.3f)
                curveTo(4.7f, 20.3f, 2.5f, 17.8f, 2.8f, 14.6f)
                lineTo(3.3f, 9.4f)
                curveTo(3.5f, 7.9f, 5.5f, 7.6f, 6.2f, 9.0f)
                lineTo(7.6f, 12.1f)
                lineTo(9.0f, 10.9f)
                curveTo(10.2f, 10.0f, 11.5f, 10.9f, 11.5f, 12.4f)
                lineTo(11.5f, 20.3f)
                close()
                // Right hand filled
                moveTo(12.7f, 20.3f)
                lineTo(16.2f, 20.3f)
                curveTo(19.3f, 20.3f, 21.5f, 17.8f, 21.2f, 14.6f)
                lineTo(20.7f, 9.4f)
                curveTo(20.5f, 7.9f, 18.5f, 7.6f, 17.8f, 9.0f)
                lineTo(16.4f, 12.1f)
                lineTo(15.0f, 10.9f)
                curveTo(13.8f, 10.0f, 12.5f, 10.9f, 12.5f, 12.4f)
                lineTo(12.5f, 20.3f)
                close()
            }
            fillPath {
                // Radiant 4-point star
                moveTo(12f, 2.5f)
                quadTo(12.6f, 4.9f, 14.8f, 5.5f)
                quadTo(12.6f, 6.1f, 12f, 8.5f)
                quadTo(11.4f, 6.1f, 9.2f, 5.5f)
                quadTo(11.4f, 4.9f, 12f, 2.5f)
                close()
            }
        }
    }

    /** Pointed Islamic Mihrab arch framing a minimal profile silhouette */
    val MihrabProfile: ImageVector by lazy {
        icon("MihrabProfile") {
            strokePath {
                // Mihrab pointed arch frame
                moveTo(4.5f, 20.8f)
                lineTo(4.5f, 11.4f)
                curveTo(4.5f, 6.9f, 8.4f, 4.5f, 12f, 2.8f)
                curveTo(15.6f, 4.5f, 19.5f, 6.9f, 19.5f, 11.4f)
                lineTo(19.5f, 20.8f)
                close()
                // Head
                moveTo(14.5f, 10.8f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 9.5f, 10.8f)
                arcTo(2.5f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = true, 14.5f, 10.8f)
                // Shoulders
                moveTo(7.4f, 20.6f)
                curveTo(7.6f, 17.2f, 9.5f, 15.6f, 12f, 15.6f)
                curveTo(14.5f, 15.6f, 16.4f, 17.2f, 16.6f, 20.6f)
            }
        }
    }

    val MihrabProfileFilled: ImageVector by lazy {
        icon("MihrabProfileFilled") {
            fillPath(fillType = PathFillType.EvenOdd) {
                moveTo(12f, 2.6f)
                curveTo(15.9f, 4.4f, 20.0f, 6.9f, 20.0f, 11.5f)
                lineTo(20.0f, 20.2f)
                curveTo(20.0f, 20.9f, 19.4f, 21.4f, 18.7f, 21.4f)
                lineTo(5.3f, 21.4f)
                curveTo(4.6f, 21.4f, 4.0f, 20.9f, 4.0f, 20.2f)
                lineTo(4.0f, 11.5f)
                curveTo(4.0f, 6.9f, 8.1f, 4.4f, 12f, 2.6f)
                close()
                // Head cutout
                moveTo(14.8f, 10.7f)
                arcTo(2.8f, 2.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, 9.2f, 10.7f)
                arcTo(2.8f, 2.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, 14.8f, 10.7f)
                close()
                // Shoulders cutout
                moveTo(7.1f, 20.4f)
                curveTo(7.4f, 16.8f, 9.4f, 15.2f, 12f, 15.2f)
                curveTo(14.6f, 15.2f, 16.6f, 16.8f, 16.9f, 20.4f)
                close()
            }
        }
    }

    /** 4-tile Islamic diamond lattice grid (for central All Sections FAB) */
    val RubElHizbGrid: ImageVector by lazy {
        icon("RubElHizbGrid") {
            strokePath(width = 1.9f) {
                // Top-left tile
                moveTo(4.2f, 6.2f); curveTo(4.2f, 4.8f, 4.8f, 4.2f, 6.2f, 4.2f)
                lineTo(8.8f, 4.2f); curveTo(10.0f, 4.2f, 10.5f, 4.7f, 10.5f, 5.9f)
                lineTo(10.5f, 8.8f); curveTo(10.5f, 10.0f, 10.0f, 10.5f, 8.8f, 10.5f)
                lineTo(5.9f, 10.5f); curveTo(4.7f, 10.5f, 4.2f, 10.0f, 4.2f, 8.8f); close()
                // Top-right rotated diamond tile (Islamic accent!)
                moveTo(16.6f, 3.8f)
                lineTo(20.2f, 7.4f)
                lineTo(16.6f, 11.0f)
                lineTo(13.0f, 7.4f)
                close()
                // Bottom-left tile
                moveTo(4.2f, 15.2f); curveTo(4.2f, 14.0f, 4.7f, 13.5f, 5.9f, 13.5f)
                lineTo(8.8f, 13.5f); curveTo(10.0f, 13.5f, 10.5f, 14.0f, 10.5f, 15.2f)
                lineTo(10.5f, 18.1f); curveTo(10.5f, 19.3f, 10.0f, 19.8f, 8.8f, 19.8f)
                lineTo(6.2f, 19.8f); curveTo(4.8f, 19.8f, 4.2f, 19.2f, 4.2f, 17.8f); close()
                // Bottom-right tile
                moveTo(13.5f, 15.2f); curveTo(13.5f, 14.0f, 14.0f, 13.5f, 15.2f, 13.5f)
                lineTo(18.1f, 13.5f); curveTo(19.3f, 13.5f, 19.8f, 14.0f, 19.8f, 15.2f)
                lineTo(19.8f, 17.8f); curveTo(19.8f, 19.2f, 19.2f, 19.8f, 17.8f, 19.8f)
                lineTo(15.2f, 19.8f); curveTo(14.0f, 19.8f, 13.5f, 19.3f, 13.5f, 18.1f); close()
            }
        }
    }

    /** 8-pointed Islamic geometric rosette gear (Settings) */
    val RosetteGear: ImageVector by lazy {
        icon("RosetteGear") {
            strokePath(width = 1.75f) {
                val points = 16
                val outerR = 9.2f
                val innerR = 6.9f
                for (i in 0 until points) {
                    val angle = i * (2.0 * PI / points) - PI / 2.0
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = 12f + (r * cos(angle)).toFloat()
                    val y = 12f + (r * sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
                moveTo(15.1f, 12f)
                arcTo(3.1f, 3.1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 8.9f, 12f)
                arcTo(3.1f, 3.1f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.1f, 12f)
            }
        }
    }

    val RosetteGearFilled: ImageVector by lazy {
        icon("RosetteGearFilled") {
            fillPath(fillType = PathFillType.EvenOdd) {
                val points = 16
                val outerR = 9.5f
                val innerR = 7.0f
                for (i in 0 until points) {
                    val angle = i * (2.0 * PI / points) - PI / 2.0
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = 12f + (r * cos(angle)).toFloat()
                    val y = 12f + (r * sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
                moveTo(15.4f, 12f)
                arcTo(3.4f, 3.4f, 0f, isMoreThanHalf = false, isPositiveArc = true, 8.6f, 12f)
                arcTo(3.4f, 3.4f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.4f, 12f)
                close()
            }
        }
    }

    /** Open Mushaf (Quran/Hadith) resting on an X-shaped wooden Rehal stand */
    val MushafStand: ImageVector by lazy {
        icon("MushafStand") {
            strokePath {
                // Open book left page
                moveTo(12f, 12.2f)
                curveTo(10.0f, 10.6f, 6.2f, 9.6f, 3.2f, 9.8f)
                lineTo(3.2f, 5.2f)
                curveTo(6.2f, 5.0f, 10.0f, 6.0f, 12f, 7.8f)
                // Open book right page
                curveTo(14.0f, 6.0f, 17.8f, 5.0f, 20.8f, 5.2f)
                lineTo(20.8f, 9.8f)
                curveTo(17.8f, 9.6f, 14.0f, 10.6f, 12f, 12.2f)
                // Center spine
                moveTo(12f, 7.8f)
                lineTo(12f, 12.2f)
                // Classic X-shaped wooden Rehal stand legs
                moveTo(5.6f, 12.2f)
                lineTo(16.6f, 20.4f)
                moveTo(18.4f, 12.2f)
                lineTo(7.4f, 20.4f)
            }
        }
    }

    val MushafStandFilled: ImageVector by lazy {
        icon("MushafStandFilled") {
            fillPath {
                moveTo(12f, 7.4f)
                curveTo(10.0f, 5.5f, 6.0f, 4.4f, 2.7f, 4.6f)
                lineTo(2.7f, 10.2f)
                curveTo(6.0f, 10.0f, 9.9f, 11.1f, 12f, 12.8f)
                curveTo(14.1f, 11.1f, 18.0f, 10.0f, 21.3f, 10.2f)
                lineTo(21.3f, 4.6f)
                curveTo(18.0f, 4.4f, 14.0f, 5.5f, 12f, 7.4f)
                close()
            }
            strokePath(width = 2.0f) {
                moveTo(5.8f, 12.8f)
                lineTo(16.8f, 20.5f)
                moveTo(18.2f, 12.8f)
                lineTo(7.2f, 20.5f)
            }
        }
    }

    /** Islamic Hilal Banner (Challenges) */
    val HilalFlag: ImageVector by lazy {
        icon("HilalFlag") {
            strokePath {
                // Pole
                moveTo(6.0f, 21.0f)
                lineTo(6.0f, 3.8f)
                // Pointed swallowtail Islamic pennant
                moveTo(6.0f, 4.8f)
                lineTo(19.0f, 4.8f)
                lineTo(15.6f, 9.4f)
                lineTo(19.0f, 14.0f)
                lineTo(6.0f, 14.0f)
                // Crescent mark inside banner
                moveTo(12.2f, 7.2f)
                curveTo(10.2f, 7.3f, 9.1f, 8.6f, 9.2f, 10.1f)
                curveTo(9.3f, 11.3f, 10.4f, 12.1f, 11.8f, 11.9f)
                // Base pedestal
                moveTo(4.0f, 21.0f)
                lineTo(8.0f, 21.0f)
            }
        }
    }

    val HilalFlagFilled: ImageVector by lazy {
        icon("HilalFlagFilled") {
            strokePath(width = 2.0f) {
                moveTo(5.8f, 21.0f)
                lineTo(5.8f, 3.8f)
                moveTo(3.8f, 21.0f)
                lineTo(7.8f, 21.0f)
            }
            fillPath(fillType = PathFillType.EvenOdd) {
                moveTo(6.0f, 4.4f)
                lineTo(19.6f, 4.4f)
                lineTo(15.9f, 9.4f)
                lineTo(19.6f, 14.4f)
                lineTo(6.0f, 14.4f)
                close()
                // Star cutout
                moveTo(11.3f, 6.8f)
                lineTo(12.1f, 8.6f)
                lineTo(13.9f, 9.4f)
                lineTo(12.1f, 10.2f)
                lineTo(11.3f, 12.0f)
                lineTo(10.5f, 10.2f)
                lineTo(8.7f, 9.4f)
                lineTo(10.5f, 8.6f)
                close()
            }
        }
    }

    /** Quran Bookmark ribbon with subtle heart emblem (Quran Favorites) */
    val MushafBookmark: ImageVector by lazy {
        icon("MushafBookmark") {
            strokePath {
                moveTo(6.0f, 4.8f)
                curveTo(6.0f, 3.8f, 6.8f, 3.0f, 7.8f, 3.0f)
                lineTo(16.2f, 3.0f)
                curveTo(17.2f, 3.0f, 18.0f, 3.8f, 18.0f, 4.8f)
                lineTo(18.0f, 20.8f)
                lineTo(12.0f, 16.8f)
                lineTo(6.0f, 20.8f)
                close()
                // Crisp inner 4-point star
                moveTo(12f, 7.1f)
                lineTo(12f, 12.3f)
                moveTo(9.4f, 9.7f)
                lineTo(14.6f, 9.7f)
            }
        }
    }

    val MushafBookmarkFilled: ImageVector by lazy {
        icon("MushafBookmarkFilled") {
            fillPath(fillType = PathFillType.EvenOdd) {
                moveTo(5.6f, 4.6f)
                curveTo(5.6f, 3.5f, 6.5f, 2.6f, 7.6f, 2.6f)
                lineTo(16.4f, 2.6f)
                curveTo(17.5f, 2.6f, 18.4f, 3.5f, 18.4f, 4.6f)
                lineTo(18.4f, 21.2f)
                lineTo(12.0f, 17.0f)
                lineTo(5.6f, 21.2f)
                close()
                // Star cutout
                moveTo(12f, 6.6f)
                quadTo(12.7f, 9.1f, 15.0f, 9.8f)
                quadTo(12.7f, 10.5f, 12f, 13.0f)
                quadTo(11.3f, 10.5f, 9.0f, 9.8f)
                quadTo(11.3f, 9.1f, 12f, 6.6f)
                close()
            }
        }
    }

    /** Calligraphy Reed Pen (Qalam) & Parchment Scroll (Ideas) */
    val QalamScroll: ImageVector by lazy {
        icon("QalamScroll") {
            strokePath {
                // Qalam reed pen diagonal
                moveTo(19.6f, 4.4f)
                curveTo(16.2f, 4.2f, 12.6f, 6.0f, 9.8f, 9.0f)
                lineTo(6.6f, 13.8f)
                lineTo(5.4f, 17.6f)
                lineTo(9.2f, 16.4f)
                lineTo(14.0f, 13.2f)
                curveTo(17.0f, 10.4f, 19.2f, 7.2f, 19.6f, 4.4f)
                close()
                // Nib slit line
                moveTo(5.4f, 17.6f)
                lineTo(10.8f, 12.2f)
                // Calligraphic baseline flourish
                moveTo(3.8f, 20.6f)
                curveTo(8.0f, 20.6f, 12.8f, 20.6f, 19.6f, 20.6f)
            }
        }
    }

    val QalamScrollFilled: ImageVector by lazy {
        icon("QalamScrollFilled") {
            fillPath(fillType = PathFillType.EvenOdd) {
                moveTo(19.9f, 4.1f)
                curveTo(16.1f, 3.8f, 12.2f, 5.7f, 9.2f, 8.9f)
                lineTo(6.0f, 13.9f)
                lineTo(4.7f, 18.2f)
                lineTo(9.0f, 16.9f)
                lineTo(14.0f, 13.7f)
                curveTo(17.2f, 10.7f, 19.6f, 7.3f, 19.9f, 4.1f)
                close()
                // Inner ink slit cutout
                moveTo(6.8f, 16.2f)
                lineTo(11.6f, 11.4f)
                lineTo(12.6f, 12.4f)
                lineTo(7.8f, 17.2f)
                close()
            }
            strokePath(width = 1.9f) {
                moveTo(3.8f, 20.8f)
                lineTo(20.0f, 20.8f)
            }
        }
    }

    /** Modern Islamic Fanous Lantern (Wisdom & Insight / Light) */
    val FanousLantern: ImageVector by lazy {
        icon("FanousLantern") {
            strokePath {
                // Hanging ring
                moveTo(12f, 2.4f)
                lineTo(12f, 4.2f)
                // Top dome cap
                moveTo(8.6f, 7.4f)
                curveTo(9.2f, 5.2f, 10.6f, 4.2f, 12f, 4.2f)
                curveTo(13.4f, 4.2f, 14.8f, 5.2f, 15.4f, 7.4f)
                close()
                // Lantern glass body
                moveTo(8.0f, 7.4f)
                lineTo(16.0f, 7.4f)
                lineTo(17.0f, 13.8f)
                lineTo(15.2f, 18.2f)
                lineTo(8.8f, 18.2f)
                lineTo(7.0f, 13.8f)
                close()
                // Warm inner flame / star line
                moveTo(12f, 10.2f)
                lineTo(12f, 15.0f)
                moveTo(10.0f, 12.6f)
                lineTo(14.0f, 12.6f)
                // Stand base
                moveTo(7.6f, 20.8f)
                lineTo(16.4f, 20.8f)
                moveTo(9.2f, 18.2f)
                lineTo(8.6f, 20.8f)
                moveTo(14.8f, 18.2f)
                lineTo(15.4f, 20.8f)
            }
        }
    }

    /** Crescent Moon (Hilal) & Four-Point Star (Faith & Night Serenity) */
    val CrescentStar: ImageVector by lazy {
        icon("CrescentStar") {
            strokePath {
                moveTo(18.6f, 14.9f)
                arcTo(7.4f, 7.4f, 0f, isMoreThanHalf = true, isPositiveArc = true, 9.1f, 5.4f)
                arcTo(5.8f, 5.8f, 0f, isMoreThanHalf = false, isPositiveArc = false, 18.6f, 14.9f)
                close()
                // Companion star
                moveTo(17.8f, 4.4f)
                lineTo(17.8f, 8.6f)
                moveTo(15.7f, 6.5f)
                lineTo(19.9f, 6.5f)
            }
        }
    }

    /** Clean geometric 8-pointed Rub el Hizb star */
    val EightPointStar: ImageVector by lazy {
        icon("EightPointStar") {
            strokePath {
                // First upright square
                moveTo(6.2f, 6.2f)
                lineTo(17.8f, 6.2f)
                lineTo(17.8f, 17.8f)
                lineTo(6.2f, 17.8f)
                close()
                // Second diamond square rotated 45 deg
                moveTo(12f, 3.6f)
                lineTo(20.4f, 12f)
                lineTo(12f, 20.4f)
                lineTo(3.6f, 12f)
                close()
            }
        }
    }

    /** 8-pointed rosette medal with twin ribbons (Achievements) */
    val IslamicMedallion: ImageVector by lazy {
        icon("IslamicMedallion") {
            strokePath {
                val outerR = 6.2f
                val innerR = 4.6f
                val cy = 9.4f
                for (i in 0 until 16) {
                    val a = i * (2.0 * PI / 16.0) - PI / 2.0
                    val r = if (i % 2 == 0) outerR else innerR
                    val x = 12f + (r * cos(a)).toFloat()
                    val y = cy + (r * sin(a)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
                // Twin hanging ribbons
                moveTo(9.0f, 14.8f)
                lineTo(7.4f, 21.0f)
                lineTo(12.0f, 19.0f)
                lineTo(16.6f, 21.0f)
                lineTo(15.0f, 14.8f)
            }
        }
    }

    /** Arched daily schedule / plan sheet (Daily Plan) */
    val ArchChecklist: ImageVector by lazy {
        icon("ArchChecklist") {
            strokePath {
                moveTo(5.2f, 20.4f)
                lineTo(5.2f, 9.8f)
                curveTo(5.2f, 6.0f, 8.6f, 4.2f, 12f, 3.0f)
                curveTo(15.4f, 4.2f, 18.8f, 6.0f, 18.8f, 9.8f)
                lineTo(18.8f, 20.4f)
                close()
                // Checkmarks/lines
                moveTo(9.2f, 11.4f)
                lineTo(14.8f, 11.4f)
                moveTo(9.2f, 15.2f)
                lineTo(13.4f, 15.2f)
            }
        }
    }

    /** Modern curved share icon (Shares) */
    val ShareArch: ImageVector by lazy {
        icon("ShareArch") {
            strokePath {
                moveTo(12f, 4.2f)
                lineTo(12f, 14.8f)
                moveTo(8.2f, 7.8f)
                lineTo(12f, 4.0f)
                lineTo(15.8f, 7.8f)
                // Curved crescent tray
                moveTo(4.6f, 13.8f)
                lineTo(4.6f, 17.6f)
                curveTo(4.6f, 19.2f, 5.8f, 20.4f, 7.4f, 20.4f)
                lineTo(16.6f, 20.4f)
                curveTo(18.2f, 20.4f, 19.4f, 19.2f, 19.4f, 17.6f)
                lineTo(19.4f, 13.8f)
            }
        }
    }

    val ShareArchFilled: ImageVector by lazy {
        icon("ShareArchFilled") {
            strokePath(width = 2.0f) {
                moveTo(12f, 3.8f)
                lineTo(12f, 14.6f)
                moveTo(8.0f, 7.8f)
                lineTo(12f, 3.8f)
                lineTo(16.0f, 7.8f)
            }
            fillPath {
                moveTo(4.2f, 13.5f)
                lineTo(6.4f, 13.5f)
                lineTo(6.4f, 17.4f)
                curveTo(6.4f, 18.1f, 6.9f, 18.6f, 7.6f, 18.6f)
                lineTo(16.4f, 18.6f)
                curveTo(17.1f, 18.6f, 17.6f, 18.1f, 17.6f, 17.4f)
                lineTo(17.6f, 13.5f)
                lineTo(19.8f, 13.5f)
                lineTo(19.8f, 17.6f)
                curveTo(19.8f, 19.4f, 18.4f, 20.8f, 16.6f, 20.8f)
                lineTo(7.4f, 20.8f)
                curveTo(5.6f, 20.8f, 4.2f, 19.4f, 4.2f, 17.6f)
                close()
            }
        }
    }

    // ------------------------------------------------------------------
    // 2. Unified Modern Utility & Action Icons (Matching 1.8dp Rounded Style)
    // ------------------------------------------------------------------

    /** Dome-curved bell inspired by mosque silhouettes */
    val DomeBell: ImageVector by lazy {
        icon("DomeBell") {
            strokePath {
                moveTo(12f, 2.8f)
                lineTo(12f, 4.2f)
                moveTo(18.0f, 14.0f)
                curveTo(18.0f, 9.6f, 16.2f, 4.8f, 12f, 4.8f)
                curveTo(7.8f, 4.8f, 6.0f, 9.6f, 6.0f, 14.0f)
                lineTo(4.2f, 17.2f)
                lineTo(19.8f, 17.2f)
                close()
                moveTo(9.8f, 19.4f)
                curveTo(10.3f, 20.6f, 11.1f, 21.2f, 12f, 21.2f)
                curveTo(12.9f, 21.2f, 13.7f, 20.6f, 14.2f, 19.4f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        icon("Plus") {
            strokePath(width = 2.0f) {
                moveTo(12f, 5.2f); lineTo(12f, 18.8f)
                moveTo(5.2f, 12f); lineTo(18.8f, 12f)
            }
        }
    }

    val Minus: ImageVector by lazy {
        icon("Minus") {
            strokePath(width = 2.0f) {
                moveTo(5.5f, 12f); lineTo(18.5f, 12f)
            }
        }
    }

    val Close: ImageVector by lazy {
        icon("Close") {
            strokePath(width = 1.95f) {
                moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f)
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            strokePath(width = 2.1f) {
                moveTo(4.8f, 12.6f); lineTo(9.6f, 17.4f); lineTo(19.4f, 6.8f)
            }
        }
    }

    val CheckCircle: ImageVector by lazy {
        icon("CheckCircle") {
            strokePath {
                moveTo(20.6f, 12f)
                arcTo(8.6f, 8.6f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3.4f, 12f)
                arcTo(8.6f, 8.6f, 0f, isMoreThanHalf = false, isPositiveArc = true, 20.6f, 12f)
                moveTo(8.4f, 12.3f); lineTo(10.9f, 14.8f); lineTo(15.8f, 9.4f)
            }
        }
    }

    val Heart: ImageVector by lazy {
        icon("Heart") {
            strokePath {
                moveTo(12f, 20.0f)
                curveTo(12f, 20.0f, 3.8f, 14.8f, 3.8f, 9.0f)
                curveTo(3.8f, 6.2f, 6.0f, 4.2f, 8.5f, 4.2f)
                curveTo(10.1f, 4.2f, 11.4f, 5.0f, 12f, 6.2f)
                curveTo(12.6f, 5.0f, 13.9f, 4.2f, 15.5f, 4.2f)
                curveTo(18.0f, 4.2f, 20.2f, 6.2f, 20.2f, 9.0f)
                curveTo(20.2f, 14.8f, 12f, 20.0f, 12f, 20.0f)
                close()
            }
        }
    }

    val HeartFilled: ImageVector by lazy {
        icon("HeartFilled") {
            fillPath {
                moveTo(12f, 20.4f)
                curveTo(12f, 20.4f, 3.4f, 15.0f, 3.4f, 9.0f)
                curveTo(3.4f, 6.0f, 5.8f, 3.8f, 8.5f, 3.8f)
                curveTo(10.2f, 3.8f, 11.5f, 4.7f, 12f, 6.0f)
                curveTo(12.5f, 4.7f, 13.8f, 3.8f, 15.5f, 3.8f)
                curveTo(18.2f, 3.8f, 20.6f, 6.0f, 20.6f, 9.0f)
                curveTo(20.6f, 15.0f, 12f, 20.4f, 12f, 20.4f)
                close()
            }
        }
    }

    /** Islamic 8-pointed sparkle star */
    val Star: ImageVector by lazy {
        icon("Star") {
            strokePath {
                for (i in 0 until 16) {
                    val a = i * (2.0 * PI / 16.0) - PI / 2.0
                    val r = if (i % 2 == 0) 9.0f else 4.6f
                    val x = 12f + (r * cos(a)).toFloat()
                    val y = 12f + (r * sin(a)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
        }
    }

    val StarFilled: ImageVector by lazy {
        icon("StarFilled") {
            fillPath {
                for (i in 0 until 16) {
                    val a = i * (2.0 * PI / 16.0) - PI / 2.0
                    val r = if (i % 2 == 0) 9.2f else 4.5f
                    val x = 12f + (r * cos(a)).toFloat()
                    val y = 12f + (r * sin(a)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
        }
    }

    /** Modern Islamic spark cluster */
    val Sparkles: ImageVector by lazy {
        icon("Sparkles") {
            strokePath(width = 1.65f) {
                // Main 4-point star
                moveTo(10.5f, 3.8f)
                quadTo(11.3f, 8.7f, 16.2f, 9.5f)
                quadTo(11.3f, 10.3f, 10.5f, 15.2f)
                quadTo(9.7f, 10.3f, 4.8f, 9.5f)
                quadTo(9.7f, 8.7f, 10.5f, 3.8f)
                close()
                // Small secondary star
                moveTo(18.0f, 14.2f)
                lineTo(18.0f, 19.6f)
                moveTo(15.3f, 16.9f)
                lineTo(20.7f, 16.9f)
            }
        }
    }

    val Copy: ImageVector by lazy {
        icon("Copy") {
            strokePath {
                // Back rounded square
                moveTo(8.5f, 8.5f)
                lineTo(8.5f, 5.8f)
                curveTo(8.5f, 4.6f, 9.4f, 3.8f, 10.5f, 3.8f)
                lineTo(18.2f, 3.8f)
                curveTo(19.4f, 3.8f, 20.2f, 4.6f, 20.2f, 5.8f)
                lineTo(20.2f, 13.5f)
                curveTo(20.2f, 14.6f, 19.4f, 15.5f, 18.2f, 15.5f)
                lineTo(15.5f, 15.5f)
                // Front rounded square
                moveTo(5.8f, 8.5f)
                lineTo(13.5f, 8.5f)
                curveTo(14.6f, 8.5f, 15.5f, 9.4f, 15.5f, 10.5f)
                lineTo(15.5f, 18.2f)
                curveTo(15.5f, 19.4f, 14.6f, 20.2f, 13.5f, 20.2f)
                lineTo(5.8f, 20.2f)
                curveTo(4.6f, 20.2f, 3.8f, 19.4f, 3.8f, 18.2f)
                lineTo(3.8f, 10.5f)
                curveTo(3.8f, 9.4f, 4.6f, 8.5f, 5.8f, 8.5f)
                close()
            }
        }
    }

    val Trash: ImageVector by lazy {
        icon("Trash") {
            strokePath {
                moveTo(4.2f, 6.8f); lineTo(19.8f, 6.8f)
                moveTo(9.2f, 6.8f); lineTo(9.2f, 4.8f)
                curveTo(9.2f, 4.1f, 9.8f, 3.6f, 10.5f, 3.6f)
                lineTo(13.5f, 3.6f)
                curveTo(14.2f, 3.6f, 14.8f, 4.1f, 14.8f, 4.8f)
                lineTo(14.8f, 6.8f)
                moveTo(6.4f, 6.8f); lineTo(7.4f, 18.6f)
                curveTo(7.5f, 19.7f, 8.4f, 20.6f, 9.5f, 20.6f)
                lineTo(14.5f, 20.6f)
                curveTo(15.6f, 20.6f, 16.5f, 19.7f, 16.6f, 18.6f)
                lineTo(17.6f, 6.8f)
                moveTo(10.3f, 11.2f); lineTo(10.6f, 16.2f)
                moveTo(13.7f, 11.2f); lineTo(13.4f, 16.2f)
            }
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            strokePath {
                moveTo(19.4f, 12f)
                arcTo(7.4f, 7.4f, 0f, isMoreThanHalf = true, isPositiveArc = true, 16.8f, 6.3f)
                lineTo(19.4f, 8.6f)
                moveTo(19.6f, 4.4f); lineTo(19.6f, 8.8f); lineTo(15.2f, 8.8f)
            }
        }
    }

    val Undo: ImageVector by lazy {
        icon("Undo", autoMirror = true) {
            strokePath {
                moveTo(7.4f, 8.6f); lineTo(4.0f, 11.8f); lineTo(7.4f, 15.0f)
                moveTo(4.4f, 11.8f)
                lineTo(14.4f, 11.8f)
                curveTo(17.5f, 11.8f, 19.8f, 14.0f, 19.8f, 16.8f)
                curveTo(19.8f, 18.4f, 19.0f, 19.6f, 17.8f, 20.2f)
            }
        }
    }

    val Play: ImageVector by lazy {
        icon("Play") {
            strokePath {
                moveTo(7.4f, 5.4f)
                lineTo(18.6f, 12.0f)
                lineTo(7.4f, 18.6f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            strokePath(width = 2.0f) {
                moveTo(8.5f, 5.8f); lineTo(8.5f, 18.2f)
                moveTo(15.5f, 5.8f); lineTo(15.5f, 18.2f)
            }
        }
    }

    val Pin: ImageVector by lazy {
        icon("Pin") {
            strokePath {
                moveTo(8.2f, 4.4f); lineTo(15.8f, 4.4f)
                moveTo(9.4f, 4.4f); lineTo(9.4f, 10.6f)
                lineTo(6.8f, 13.6f); lineTo(17.2f, 13.6f)
                lineTo(14.6f, 10.6f); lineTo(14.6f, 4.4f)
                moveTo(12f, 13.6f); lineTo(12f, 20.6f)
            }
        }
    }

    val MoreVert: ImageVector by lazy {
        icon("MoreVert") {
            listOf(6.0f, 12.0f, 18.0f).forEach { cy ->
                fillPath {
                    moveTo(13.6f, cy)
                    arcTo(1.6f, 1.6f, 0f, isMoreThanHalf = false, isPositiveArc = true, 10.4f, cy)
                    arcTo(1.6f, 1.6f, 0f, isMoreThanHalf = false, isPositiveArc = true, 13.6f, cy)
                    close()
                }
            }
        }
    }

    /** Stylized serene lamp flame (Streak indicator) */
    val Flame: ImageVector by lazy {
        icon("Flame") {
            strokePath {
                moveTo(12f, 3.4f)
                curveTo(14.6f, 6.8f, 18.2f, 9.8f, 18.2f, 14.0f)
                curveTo(18.2f, 17.8f, 15.4f, 20.4f, 12f, 20.4f)
                curveTo(8.6f, 20.4f, 5.8f, 17.8f, 5.8f, 14.0f)
                curveTo(5.8f, 11.4f, 7.6f, 9.2f, 9.2f, 7.6f)
                curveTo(9.4f, 9.4f, 10.6f, 9.8f, 10.8f, 8.2f)
                curveTo(11.1f, 6.4f, 11.4f, 4.8f, 12f, 3.4f)
                close()
            }
        }
    }

    val Camera: ImageVector by lazy {
        icon("Camera") {
            strokePath {
                moveTo(4.0f, 9.2f)
                curveTo(4.0f, 7.8f, 5.1f, 6.8f, 6.4f, 6.8f)
                lineTo(8.2f, 6.8f)
                lineTo(9.8f, 4.6f)
                lineTo(14.2f, 4.6f)
                lineTo(15.8f, 6.8f)
                lineTo(17.6f, 6.8f)
                curveTo(18.9f, 6.8f, 20.0f, 7.8f, 20.0f, 9.2f)
                lineTo(20.0f, 17.2f)
                curveTo(20.0f, 18.6f, 18.9f, 19.6f, 17.6f, 19.6f)
                lineTo(6.4f, 19.6f)
                curveTo(5.1f, 19.6f, 4.0f, 18.6f, 4.0f, 17.2f)
                close()
                moveTo(15.2f, 13.1f)
                arcTo(3.2f, 3.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 8.8f, 13.1f)
                arcTo(3.2f, 3.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.2f, 13.1f)
            }
        }
    }

    /** Pointed arch padlock */
    val ArchLock: ImageVector by lazy {
        icon("ArchLock") {
            strokePath {
                moveTo(7.8f, 10.6f)
                lineTo(7.8f, 7.8f)
                curveTo(7.8f, 5.2f, 9.7f, 3.6f, 12f, 3.6f)
                curveTo(14.3f, 3.6f, 16.2f, 5.2f, 16.2f, 7.8f)
                lineTo(16.2f, 10.6f)
                moveTo(6.0f, 10.6f)
                lineTo(18.0f, 10.6f)
                curveTo(18.8f, 10.6f, 19.4f, 11.2f, 19.4f, 12.0f)
                lineTo(19.4f, 19.0f)
                curveTo(19.4f, 19.8f, 18.8f, 20.4f, 18.0f, 20.4f)
                lineTo(6.0f, 20.4f)
                curveTo(5.2f, 20.4f, 4.6f, 19.8f, 4.6f, 19.0f)
                lineTo(4.6f, 12.0f)
                curveTo(4.6f, 11.2f, 5.2f, 10.6f, 6.0f, 10.6f)
                close()
                moveTo(12f, 14.6f); lineTo(12f, 16.8f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        icon("Clock") {
            strokePath {
                moveTo(20.6f, 12f)
                arcTo(8.6f, 8.6f, 0f, isMoreThanHalf = false, isPositiveArc = true, 3.4f, 12f)
                arcTo(8.6f, 8.6f, 0f, isMoreThanHalf = false, isPositiveArc = true, 20.6f, 12f)
                moveTo(12f, 7.4f); lineTo(12f, 12.2f); lineTo(15.4f, 14.0f)
            }
        }
    }

    val Sun: ImageVector by lazy {
        icon("Sun") {
            strokePath {
                moveTo(15.8f, 12f)
                arcTo(3.8f, 3.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, 8.2f, 12f)
                arcTo(3.8f, 3.8f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.8f, 12f)
                for (i in 0 until 8) {
                    val a = i * (PI / 4.0)
                    moveTo(12f + (6.4f * cos(a)).toFloat(), 12f + (6.4f * sin(a)).toFloat())
                    lineTo(12f + (8.8f * cos(a)).toFloat(), 12f + (8.8f * sin(a)).toFloat())
                }
            }
        }
    }

    val Shield: ImageVector by lazy {
        icon("Shield") {
            strokePath {
                moveTo(12f, 3.0f)
                lineTo(19.2f, 5.8f)
                lineTo(19.2f, 11.4f)
                curveTo(19.2f, 15.8f, 16.0f, 19.2f, 12f, 21.0f)
                curveTo(8.0f, 19.2f, 4.8f, 15.8f, 4.8f, 11.4f)
                lineTo(4.8f, 5.8f)
                close()
            }
        }
    }

    val Scale: ImageVector by lazy {
        icon("Scale") {
            strokePath {
                moveTo(12f, 3.6f); lineTo(12f, 20.2f)
                moveTo(8.0f, 20.2f); lineTo(16.0f, 20.2f)
                moveTo(4.6f, 7.0f); lineTo(19.4f, 7.0f)
                moveTo(6.4f, 7.0f); lineTo(4.0f, 13.0f); lineTo(8.8f, 13.0f); close()
                moveTo(17.6f, 7.0f); lineTo(15.2f, 13.0f); lineTo(20.0f, 13.0f); close()
            }
        }
    }

    val BarChart: ImageVector by lazy {
        icon("BarChart") {
            strokePath(width = 2.0f) {
                moveTo(6.2f, 19.6f); lineTo(6.2f, 13.2f)
                moveTo(12.0f, 19.6f); lineTo(12.0f, 5.8f)
                moveTo(17.8f, 19.6f); lineTo(17.8f, 10.0f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        icon("ChevronDown") {
            strokePath(width = 2.0f) {
                moveTo(6.2f, 9.4f); lineTo(12f, 15.2f); lineTo(17.8f, 9.4f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        icon("ChevronUp") {
            strokePath(width = 2.0f) {
                moveTo(6.2f, 14.8f); lineTo(12f, 9.0f); lineTo(17.8f, 14.8f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        icon("ChevronLeft", autoMirror = true) {
            strokePath(width = 2.0f) {
                moveTo(14.8f, 6.2f); lineTo(9.0f, 12f); lineTo(14.8f, 17.8f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight", autoMirror = true) {
            strokePath(width = 2.0f) {
                moveTo(9.2f, 6.2f); lineTo(15.0f, 12f); lineTo(9.2f, 17.8f)
            }
        }
    }

    val ArrowForward: ImageVector by lazy {
        icon("ArrowForward", autoMirror = true) {
            strokePath(width = 2.0f) {
                moveTo(4.8f, 12f); lineTo(19.0f, 12f)
                moveTo(13.2f, 6.4f); lineTo(19.0f, 12f); lineTo(13.2f, 17.6f)
            }
        }
    }

    val ArrowUp: ImageVector by lazy {
        icon("ArrowUp") {
            strokePath(width = 2.0f) {
                moveTo(12f, 19.0f); lineTo(12f, 5.2f)
                moveTo(6.8f, 10.4f); lineTo(12f, 5.2f); lineTo(17.2f, 10.4f)
            }
        }
    }

    val ArrowDown: ImageVector by lazy {
        icon("ArrowDown") {
            strokePath(width = 2.0f) {
                moveTo(12f, 5.0f); lineTo(12f, 18.8f)
                moveTo(6.8f, 13.6f); lineTo(12f, 18.8f); lineTo(17.2f, 13.6f)
            }
        }
    }
}
