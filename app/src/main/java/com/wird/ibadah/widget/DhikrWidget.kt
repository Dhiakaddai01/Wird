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

/**
 * Standout iOS 27 Liquid Glass General Tasbih Orb Widget.
 * - UNBOUNDED general counter (no fixed 33 limit — counts continuously forever).
 * - Every single tap saves directly to the app (counter, daily totals, archived lifetime total).
 * - Luminous orbital bead glides endlessly in 33-count glowing cycles with milestone halos.
 * - Dedicated three-dots (⋯) button opens ONLY this widget's popover settings.
 */
class DhikrGlanceWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(130.dp, 120.dp),
            DpSize(250.dp, 68.dp),
            DpSize(250.dp, 130.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val openConfig = WirdWidgetUpdater.openWidgetConfigAction(context, WirdWidgetPrefs.TYPE_DHIKR)
        provideContent {
            val revision = currentState<Preferences>()[WirdWidgetKeys.REVISION] ?: 0L
            val renderData = remember(revision) {
                val snap = WirdWidgetDataLoader.currentDhikrSnapshot(context)
                val palette = WidgetPalette.colorsFor(context, WirdWidgetPrefs.TYPE_DHIKR)
                val showBorder = WirdWidgetPrefs.isShowBorder(context, WirdWidgetPrefs.TYPE_DHIKR)
                val cardBg = WidgetPalette.renderGlassCardBitmap(
                    isDark = palette.isDark,
                    opacityPercent = palette.opacityPercent,
                    showBorder = showBorder
                )
                val orbBitmap = WidgetPalette.renderDhikrOrbBitmap(
                    totalCount = snap.counter.count,
                    isDark = palette.isDark,
                    aura = palette.aura,
                    sizePx = 256
                )
                DhikrRenderData(snap, palette, cardBg, orbBitmap)
            }
            DhikrWidgetContent(data = renderData, openConfigAction = openConfig)
        }
    }
}

private data class DhikrRenderData(
    val snap: DhikrWidgetSnapshot,
    val palette: WidgetColors,
    val cardBg: Bitmap,
    val orbBitmap: Bitmap
)

@Composable
private fun DhikrWidgetContent(
    data: DhikrRenderData,
    openConfigAction: Action
) {
    val size = LocalSize.current
    val isStrip = size.height < 95.dp && size.width >= 200.dp
    val isWide = size.width >= 220.dp && !isStrip

    when {
        isStrip -> DhikrOrbStrip(data, openConfigAction)
        isWide -> DhikrOrbWide(data, openConfigAction)
        else -> DhikrOrbSquare(data, openConfigAction)
    }
}

@Composable
private fun DhikrOrbSquare(
    data: DhikrRenderData,
    openConfigAction: Action
) {
    val snap = data.snap
    val palette = data.palette
    val count = snap.counter.count
    val isMilestone = count > 0 && (count % 33 == 0 || count % 100 == 0)
    val countSp = when {
        count >= 10000 -> 18.sp
        count >= 1000 -> 22.sp
        else -> 27.sp
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(30.dp)
    ) {
        Image(
            provider = ImageProvider(data.cardBg),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize()
        )
        // Main tap zone — glowing Liquid Glass Tasbih Orb
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .clickable(actionRunCallback<IncrementDhikrAction>()),
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Spacer(modifier = GlanceModifier.height(10.dp))
            Box(
                modifier = GlanceModifier.size(96.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(data.orbBitmap),
                    contentDescription = "انقر للتسبيح",
                    modifier = GlanceModifier.fillMaxSize()
                )
                Text(
                    text = ArabicFormatting.number(count),
                    style = TextStyle(
                        color = if (isMilestone) palette.gold else palette.ink,
                        fontSize = countSp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = "اليوم ${ArabicFormatting.number(snap.todayTotal)}",
                style = TextStyle(
                    color = palette.muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )
        }
        // Floating 3-dots trigger in top corner
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Spacer(modifier = GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .size(28.dp)
                    .cornerRadius(14.dp)
                    .clickable(openConfigAction),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_more),
                    contentDescription = "إعدادات المسبحة",
                    colorFilter = ColorFilter.tint(palette.moreTint),
                    modifier = GlanceModifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun DhikrOrbWide(
    data: DhikrRenderData,
    openConfigAction: Action
) {
    val snap = data.snap
    val palette = data.palette
    val count = snap.counter.count
    val isMilestone = count > 0 && (count % 33 == 0 || count % 100 == 0)
    val countSp = when {
        count >= 10000 -> 20.sp
        count >= 1000 -> 24.sp
        else -> 28.sp
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(30.dp)
    ) {
        Image(
            provider = ImageProvider(data.cardBg),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize()
        )
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clickable(actionRunCallback<IncrementDhikrAction>()),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(
                modifier = GlanceModifier.defaultWeight(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = "المسبحة العامة",
                    style = TextStyle(
                        color = palette.ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "اليوم ${ArabicFormatting.number(snap.todayTotal)} • الإجمالي ${ArabicFormatting.number(snap.lifetimeTotal)}",
                    style = TextStyle(
                        color = if (isMilestone) palette.gold else palette.muted,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "مفتوحة بلا حدود — انقر للتسبيح",
                    style = TextStyle(
                        color = palette.accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(12.dp))
            Box(
                modifier = GlanceModifier.size(100.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(data.orbBitmap),
                    contentDescription = "انقر للتسبيح",
                    modifier = GlanceModifier.fillMaxSize()
                )
                Text(
                    text = ArabicFormatting.number(count),
                    style = TextStyle(
                        color = if (isMilestone) palette.gold else palette.ink,
                        fontSize = countSp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = 1
                )
            }
        }
        // Floating 3-dots trigger in top corner
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Spacer(modifier = GlanceModifier.defaultWeight())
            Box(
                modifier = GlanceModifier
                    .size(28.dp)
                    .cornerRadius(14.dp)
                    .clickable(openConfigAction),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_more),
                    contentDescription = "إعدادات المسبحة",
                    colorFilter = ColorFilter.tint(palette.moreTint),
                    modifier = GlanceModifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun DhikrOrbStrip(
    data: DhikrRenderData,
    openConfigAction: Action
) {
    val snap = data.snap
    val palette = data.palette
    val count = snap.counter.count
    val isMilestone = count > 0 && (count % 33 == 0 || count % 100 == 0)

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
    ) {
        Image(
            provider = ImageProvider(data.cardBg),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = GlanceModifier.fillMaxSize()
        )
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(actionRunCallback<IncrementDhikrAction>()),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(data.orbBitmap),
                        contentDescription = "تسبيح",
                        modifier = GlanceModifier.fillMaxSize()
                    )
                    Text(
                        text = ArabicFormatting.number(count),
                        style = TextStyle(
                            color = if (isMilestone) palette.gold else palette.ink,
                            fontSize = if (count >= 1000) 11.sp else 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
                Spacer(modifier = GlanceModifier.width(12.dp))
                Column {
                    Text(
                        text = "المسبحة العامة",
                        style = TextStyle(
                            color = palette.ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "اليوم ${ArabicFormatting.number(snap.todayTotal)} • انقر للتسبيح",
                        style = TextStyle(
                            color = palette.muted,
                            fontSize = 10.sp
                        ),
                        maxLines = 1
                    )
                }
            }
            Box(
                modifier = GlanceModifier
                    .size(30.dp)
                    .cornerRadius(15.dp)
                    .clickable(openConfigAction),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_more),
                    contentDescription = "إعدادات المسبحة",
                    colorFilter = ColorFilter.tint(palette.moreTint),
                    modifier = GlanceModifier.size(16.dp)
                )
            }
        }
    }
}

class DhikrWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DhikrGlanceWidget()
}
