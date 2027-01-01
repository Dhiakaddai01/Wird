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
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.wird.ibadah.R
import kotlin.math.roundToInt

/**
 * Minimalist iOS 27 Liquid Glass Dua Widget.
 * - Zero default icons, badges, titles, read counts, or clutter.
 * - Shows ONLY the dua text + one clean toggle pill ("تمت القراءة" / "تراجع") + three-dots (⋯).
 * - Tapping the dua text advances smoothly to the next dua.
 */
class DuaGlanceWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(150.dp, 110.dp),
            DpSize(240.dp, 120.dp),
            DpSize(310.dp, 165.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val openConfig = WirdWidgetUpdater.openWidgetConfigAction(context, WirdWidgetPrefs.TYPE_DUA)
        provideContent {
            val revision = currentState<Preferences>()[WirdWidgetKeys.REVISION] ?: 0L
            val renderData = remember(revision) {
                val snap = WirdWidgetDataLoader.currentDuaSnapshot(context)
                val palette = WidgetPalette.colorsFor(context, WirdWidgetPrefs.TYPE_DUA)
                val scale = WirdWidgetPrefs.getTextScaleFactor(context, WirdWidgetPrefs.TYPE_DUA)
                val showBorder = WirdWidgetPrefs.isShowBorder(context, WirdWidgetPrefs.TYPE_DUA)
                val cardBg = WidgetPalette.renderGlassCardBitmap(
                    isDark = palette.isDark,
                    opacityPercent = palette.opacityPercent,
                    showBorder = showBorder
                )
                DuaRenderData(snap, palette, scale, cardBg)
            }
            DuaWidgetContent(data = renderData, openConfigAction = openConfig)
        }
    }
}

private data class DuaRenderData(
    val snap: DuaWidgetSnapshot,
    val palette: WidgetColors,
    val textScale: Float,
    val cardBg: Bitmap
)

@Composable
private fun DuaWidgetContent(
    data: DuaRenderData,
    openConfigAction: Action
) {
    val size = LocalSize.current
    val isCompact = size.width < 200.dp
    val maxLines = when {
        size.height >= 155.dp -> 4
        isCompact -> 3
        else -> 3
    }
    val bodySp = ((if (isCompact) 12.5f else 14f) * data.textScale).roundToInt().coerceIn(10, 19).sp
    val palette = data.palette
    val snap = data.snap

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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally
        ) {
            // Minimalist top bar with ONLY the three-dots (⋯) button
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Spacer(modifier = GlanceModifier.defaultWeight())
                Box(
                    modifier = GlanceModifier
                        .size(30.dp)
                        .cornerRadius(15.dp)
                        .clickable(openConfigAction),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_more),
                        contentDescription = "إعدادات ويدجت الدعاء",
                        colorFilter = ColorFilter.tint(palette.moreTint),
                        modifier = GlanceModifier.size(18.dp)
                    )
                }
            }

            // Pure dua text — tapping advances to the next dua
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .clickable(actionRunCallback<NextDuaAction>()),
                verticalAlignment = Alignment.Vertical.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally
            ) {
                Text(
                    text = snap.displayText.trim(),
                    style = TextStyle(
                        color = palette.ink,
                        fontSize = bodySp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = maxLines
                )
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Single clean pill button: "تمت القراءة" or "تراجع"
            if (snap.hasCustomDuas) {
                Box(
                    modifier = GlanceModifier
                        .height(34.dp)
                        .background(if (snap.isMarkedRead) palette.undoPillBg else palette.accentPillBg)
                        .cornerRadius(17.dp)
                        .padding(horizontal = 20.dp)
                        .clickable(actionRunCallback<MarkDuaReadAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (snap.isMarkedRead) "تراجع" else "تمت القراءة",
                        style = TextStyle(
                            color = if (snap.isMarkedRead) palette.undoTint else palette.onAccent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            } else {
                Text(
                    text = "أضف أدعيتك من التطبيق",
                    style = TextStyle(
                        color = palette.muted,
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.height(4.dp))
        }
    }
}

class DuaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DuaGlanceWidget()
}
