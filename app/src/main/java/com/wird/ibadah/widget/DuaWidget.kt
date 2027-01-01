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

class DuaGlanceWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(130.dp, 110.dp),
            DpSize(240.dp, 120.dp),
            DpSize(310.dp, 160.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val revision = currentState<Preferences>()[WirdWidgetKeys.REVISION] ?: 0L
            val renderData = remember(revision) {
                val snap = WirdWidgetDataLoader.currentDuaSnapshot(context)
                val palette = WidgetPalette.colorsFor(context)
                val scale = WirdWidgetPrefs.getTextScaleFactor(context)
                val showBorder = WirdWidgetPrefs.isShowBorder(context)
                val cardBg = WidgetPalette.renderGlassCardBitmap(
                    isDark = palette.isDark,
                    opacityPercent = palette.opacityPercent,
                    showBorder = showBorder
                )
                DuaRenderData(snap, palette, scale, cardBg)
            }
            DuaWidgetContent(data = renderData)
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
private fun DuaWidgetContent(data: DuaRenderData) {
    val size = LocalSize.current
    val isCompact = size.width < 200.dp
    val maxLines = when {
        size.height >= 150.dp -> 4
        isCompact -> 3
        else -> 2
    }
    val bodySp = ((if (isCompact) 12f else 13f) * data.textScale).roundToInt().coerceIn(10, 18).sp
    val palette = data.palette
    val snap = data.snap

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
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically,
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally
        ) {
            // Top bar: context badge + today's read count (strictly non-clickable)
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .background(palette.goldPillBg)
                        .cornerRadius(11.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = snap.badgeLabel,
                        style = TextStyle(
                            color = palette.gold,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
                if (!isCompact) {
                    Text(
                        text = "قراءات اليوم: ${ArabicFormatting.number(snap.todayReads)}",
                        style = TextStyle(
                            color = palette.muted,
                            fontSize = 10.sp
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            // Dua text (display-only — never launches the app)
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
                verticalAlignment = Alignment.Vertical.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally
            ) {
                if (!isCompact) {
                    Text(
                        text = snap.displayTitle,
                        style = TextStyle(
                            color = palette.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(3.dp))
                }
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

            // Cleanly aligned action buttons
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                if (snap.hasCustomDuas) {
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .height(38.dp)
                            .background(palette.accentPillBg)
                            .cornerRadius(13.dp)
                            .clickable(actionRunCallback<MarkDuaReadAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.Vertical.CenterVertically,
                            horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                        ) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_widget_check),
                                contentDescription = "تمت القراءة",
                                colorFilter = ColorFilter.tint(palette.onAccent),
                                modifier = GlanceModifier.size(16.dp)
                            )
                            if (!isCompact) {
                                Spacer(modifier = GlanceModifier.width(6.dp))
                                Text(
                                    text = "تمت القراءة",
                                    style = TextStyle(
                                        color = palette.onAccent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = GlanceModifier.width(7.dp))

                    Box(
                        modifier = GlanceModifier
                            .size(38.dp)
                            .background(palette.pillBg)
                            .cornerRadius(13.dp)
                            .clickable(actionRunCallback<NextDuaAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_next),
                            contentDescription = "الدعاء التالي",
                            colorFilter = ColorFilter.tint(palette.ink),
                            modifier = GlanceModifier.size(17.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .background(palette.pillBg)
                            .cornerRadius(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isCompact) "أضف أدعيتك" else "لا توجد أدعية مضافة بعد",
                            style = TextStyle(
                                color = palette.muted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

class DuaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DuaGlanceWidget()
}
