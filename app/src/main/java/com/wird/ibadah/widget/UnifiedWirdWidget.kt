package com.wird.ibadah.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.wird.ibadah.R
import com.wird.ibadah.domain.ArabicFormatting
import kotlin.math.roundToInt

/**
 * Minimalist iOS 27 Liquid Glass Unified Widget.
 * - Combines short Verse (tap to change) OR Dua (tap to change + Read/Undo pill)
 *   with an embedded UNBOUNDED General Tasbih strip synced to the main app.
 * - Includes the dedicated three-dots (⋯) per-widget settings button.
 */
class UnifiedWirdGlanceWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(240.dp, 145.dp),
            DpSize(310.dp, 195.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val openConfig = WirdWidgetUpdater.openWidgetConfigAction(context, WirdWidgetPrefs.TYPE_UNIFIED)
        provideContent {
            val revision = currentState<Preferences>()[WirdWidgetKeys.REVISION] ?: 0L
            val renderData = remember(revision) {
                val snap = WirdWidgetDataLoader.currentUnifiedSnapshot(context)
                val palette = WidgetPalette.colorsFor(context, WirdWidgetPrefs.TYPE_UNIFIED)
                val scale = WirdWidgetPrefs.getTextScaleFactor(context, WirdWidgetPrefs.TYPE_UNIFIED)
                val showBorder = WirdWidgetPrefs.isShowBorder(context, WirdWidgetPrefs.TYPE_UNIFIED)
                val cardBg = WidgetPalette.renderGlassCardBitmap(
                    isDark = palette.isDark,
                    opacityPercent = palette.opacityPercent,
                    showBorder = showBorder
                )
                val count = snap.dhikr.counter.count
                val cycle = count % 33
                val progress = if (count == 0) 0f else if (cycle == 0) 1f else cycle / 33f
                val isMilestone = count > 0 && (count % 33 == 0 || count % 100 == 0)
                val barBitmap = WidgetPalette.renderProgressBarBitmap(
                    progress = progress,
                    completed = isMilestone,
                    isDark = palette.isDark,
                    aura = palette.aura
                )
                UnifiedRenderData(snap, palette, scale, cardBg, barBitmap)
            }
            UnifiedWirdContent(data = renderData, openConfigAction = openConfig)
        }
    }
}

private data class UnifiedRenderData(
    val snap: UnifiedWidgetSnapshot,
    val palette: WidgetColors,
    val textScale: Float,
    val cardBg: Bitmap,
    val barBitmap: Bitmap
)

@Composable
private fun UnifiedWirdContent(
    data: UnifiedRenderData,
    openConfigAction: Action
) {
    val size = LocalSize.current
    val isTall = size.height >= 175.dp
    val snap = data.snap
    val palette = data.palette
    val isVerse = snap.mode != "dua"
    val count = snap.dhikr.counter.count
    val isMilestone = count > 0 && (count % 33 == 0 || count % 100 == 0)
    val mainSp = ((if (isTall) 14.5f else 13f) * data.textScale).roundToInt().coerceIn(10, 19).sp

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(28.dp)
    ) {
        Image(
            provider = ImageProvider(data.cardBg),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize()
        )
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Minimalist top bar: subtle mode switcher + 3-dots trigger
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .height(28.dp)
                        .background(palette.pillBg)
                        .cornerRadius(14.dp)
                        .padding(horizontal = 12.dp)
                        .clickable(actionRunCallback<ToggleUnifiedModeAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isVerse) "آية" else "دعاء",
                        style = TextStyle(
                            color = palette.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }

                Spacer(modifier = GlanceModifier.defaultWeight())

                if (!isVerse && snap.dua.hasCustomDuas) {
                    Box(
                        modifier = GlanceModifier
                            .height(28.dp)
                            .background(if (snap.dua.isMarkedRead) palette.undoPillBg else palette.accentPillBg)
                            .cornerRadius(14.dp)
                            .padding(horizontal = 12.dp)
                            .clickable(actionRunCallback<MarkDuaReadAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (snap.dua.isMarkedRead) "تراجع" else "تمت القراءة",
                            style = TextStyle(
                                color = if (snap.dua.isMarkedRead) palette.undoTint else palette.onAccent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(6.dp))
                }

                Box(
                    modifier = GlanceModifier
                        .size(28.dp)
                        .cornerRadius(14.dp)
                        .clickable(openConfigAction),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_more),
                        contentDescription = "إعدادات ويدجت وِردي الآن",
                        colorFilter = ColorFilter.tint(palette.moreTint),
                        modifier = GlanceModifier.size(16.dp)
                    )
                }
            }

            // Main spiritual text — tap to change verse or dua
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .clickable(
                        if (isVerse) actionRunCallback<NextVerseAction>()
                        else actionRunCallback<NextDuaAction>()
                    ),
                verticalAlignment = Alignment.Vertical.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally
            ) {
                Text(
                    text = if (isVerse) "﴿${snap.verse.verse.text.trim()}﴾" else snap.dua.displayText.trim(),
                    style = TextStyle(
                        color = palette.ink,
                        fontSize = mainSp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = if (isTall) 3 else 2
                )
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Embedded unbounded general Tasbih glass bar — tap anywhere on the bar to count
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(palette.innerPanelBg)
                    .cornerRadius(18.dp)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
                    .clickable(actionRunCallback<IncrementDhikrAction>()),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        Text(
                            text = "المسبحة العامة",
                            style = TextStyle(
                                color = if (isMilestone) palette.gold else palette.ink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight()
                        )
                        Text(
                            text = ArabicFormatting.number(count),
                            style = TextStyle(
                                color = if (isMilestone) palette.gold else palette.accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(5.dp))
                    Image(
                        provider = ImageProvider(data.barBitmap),
                        contentDescription = "تقدم المسبحة",
                        contentScale = ContentScale.FillBounds,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .cornerRadius(3.dp)
                    )
                }
            }
        }
    }
}

class UnifiedWirdWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UnifiedWirdGlanceWidget()
}
