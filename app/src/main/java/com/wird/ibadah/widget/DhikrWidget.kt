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

class DhikrGlanceWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(130.dp, 120.dp),
            DpSize(250.dp, 64.dp),
            DpSize(250.dp, 120.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val revision = currentState<Preferences>()[WirdWidgetKeys.REVISION] ?: 0L
            val renderData = remember(revision) {
                val snap = WirdWidgetDataLoader.currentDhikrSnapshot(context)
                val palette = WidgetPalette.colorsFor(context)
                val scale = WirdWidgetPrefs.getTextScaleFactor(context)
                val showBorder = WirdWidgetPrefs.isShowBorder(context)
                val showReset = WirdWidgetPrefs.isShowResetButton(context)
                val cardBg = WidgetPalette.renderGlassCardBitmap(
                    isDark = palette.isDark,
                    opacityPercent = palette.opacityPercent,
                    showBorder = showBorder
                )
                val ringBitmap = WidgetPalette.renderDhikrRingBitmap(
                    count = snap.counter.count,
                    goal = snap.counter.goal,
                    isDark = palette.isDark,
                    sizePx = 192
                )
                DhikrRenderData(snap, palette, scale, showReset, cardBg, ringBitmap)
            }
            DhikrWidgetContent(data = renderData)
        }
    }
}

private data class DhikrRenderData(
    val snap: DhikrWidgetSnapshot,
    val palette: WidgetColors,
    val textScale: Float,
    val showReset: Boolean,
    val cardBg: Bitmap,
    val ringBitmap: Bitmap
)

@Composable
private fun DhikrWidgetContent(data: DhikrRenderData) {
    val size = LocalSize.current
    val isStrip = size.height < 95.dp && size.width >= 200.dp
    val isWide = size.width >= 220.dp && !isStrip

    when {
        isStrip -> DhikrHorizontalStrip(data)
        isWide -> DhikrWideCard(data)
        else -> DhikrSquareRingCard(data)
    }
}

@Composable
private fun DhikrSquareRingCard(data: DhikrRenderData) {
    val snap = data.snap
    val palette = data.palette
    val counter = snap.counter
    val goal = counter.goal.coerceAtLeast(1)
    val completed = counter.count >= goal
    val nameSp = (11f * data.textScale).roundToInt().coerceIn(9, 15).sp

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
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = counter.name,
                style = TextStyle(
                    color = if (completed) palette.gold else palette.ink,
                    fontSize = nameSp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                modifier = GlanceModifier.fillMaxWidth()
            )

            Spacer(modifier = GlanceModifier.height(4.dp))

            // Dedicated interactive Tasbih ring
            Box(
                modifier = GlanceModifier
                    .size(82.dp)
                    .clickable(actionRunCallback<IncrementDhikrAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(data.ringBitmap),
                    contentDescription = "تسبيح",
                    modifier = GlanceModifier.fillMaxSize()
                )
                Column(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
                    Text(
                        text = ArabicFormatting.number(counter.count),
                        style = TextStyle(
                            color = if (completed) palette.gold else palette.ink,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "/ ${ArabicFormatting.number(goal)}",
                        style = TextStyle(
                            color = palette.muted,
                            fontSize = 10.sp
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(5.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                if (data.showReset) {
                    Box(
                        modifier = GlanceModifier
                            .size(34.dp)
                            .background(palette.pillBg)
                            .cornerRadius(11.dp)
                            .clickable(actionRunCallback<ResetDhikrAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_reset),
                            contentDescription = if (snap.resetArmed) "اضغط مجدداً للتصفير" else "تصفير",
                            colorFilter = ColorFilter.tint(
                                if (snap.resetArmed) palette.danger else palette.muted
                            ),
                            modifier = GlanceModifier.size(15.dp)
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = if (snap.resetArmed) "تأكيد؟" else "اليوم ${ArabicFormatting.number(snap.todayTotal)}",
                    style = TextStyle(
                        color = if (snap.resetArmed) palette.danger else palette.muted,
                        fontSize = 9.sp,
                        fontWeight = if (snap.resetArmed) FontWeight.Bold else FontWeight.Normal
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Box(
                    modifier = GlanceModifier
                        .size(34.dp)
                        .background(palette.pillBg)
                        .cornerRadius(11.dp)
                        .clickable(actionRunCallback<NextDhikrAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_next),
                        contentDescription = "الذكر التالي",
                        colorFilter = ColorFilter.tint(palette.ink),
                        modifier = GlanceModifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DhikrWideCard(data: DhikrRenderData) {
    val snap = data.snap
    val palette = data.palette
    val counter = snap.counter
    val goal = counter.goal.coerceAtLeast(1)
    val completed = counter.count >= goal
    val titleSp = (15f * data.textScale).roundToInt().coerceIn(12, 20).sp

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
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(
                modifier = GlanceModifier.defaultWeight(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .background(palette.goldPillBg)
                        .cornerRadius(10.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (completed) "اكتمل الورد" else "المسبحة السريعة",
                        style = TextStyle(
                            color = palette.gold,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = counter.name,
                    style = TextStyle(
                        color = palette.ink,
                        fontSize = titleSp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 2
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = if (snap.resetArmed) "اضغط التصفير مرة أخرى للتأكيد"
                    else "إجمالي اليوم: ${ArabicFormatting.number(snap.todayTotal)}",
                    style = TextStyle(
                        color = if (snap.resetArmed) palette.danger else palette.muted,
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(8.dp))
                Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                    if (data.showReset) {
                        Box(
                            modifier = GlanceModifier
                                .size(36.dp)
                                .background(palette.pillBg)
                                .cornerRadius(12.dp)
                                .clickable(actionRunCallback<ResetDhikrAction>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_widget_reset),
                                contentDescription = "تصفير",
                                colorFilter = ColorFilter.tint(
                                    if (snap.resetArmed) palette.danger else palette.muted
                                ),
                                modifier = GlanceModifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(7.dp))
                    }
                    Box(
                        modifier = GlanceModifier
                            .size(36.dp)
                            .background(palette.pillBg)
                            .cornerRadius(12.dp)
                            .clickable(actionRunCallback<NextDhikrAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_next),
                            contentDescription = "الذكر التالي",
                            colorFilter = ColorFilter.tint(palette.ink),
                            modifier = GlanceModifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = GlanceModifier.width(12.dp))

            Box(
                modifier = GlanceModifier
                    .size(94.dp)
                    .clickable(actionRunCallback<IncrementDhikrAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(data.ringBitmap),
                    contentDescription = "تسبيح",
                    modifier = GlanceModifier.fillMaxSize()
                )
                Column(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
                    Text(
                        text = ArabicFormatting.number(counter.count),
                        style = TextStyle(
                            color = if (completed) palette.gold else palette.ink,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "/ ${ArabicFormatting.number(goal)}",
                        style = TextStyle(
                            color = palette.muted,
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun DhikrHorizontalStrip(data: DhikrRenderData) {
    val snap = data.snap
    val palette = data.palette
    val counter = snap.counter
    val goal = counter.goal.coerceAtLeast(1)
    val completed = counter.count >= goal

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(22.dp)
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
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(44.dp)
                    .clickable(actionRunCallback<IncrementDhikrAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(data.ringBitmap),
                    contentDescription = "تسبيح",
                    modifier = GlanceModifier.fillMaxSize()
                )
                Text(
                    text = ArabicFormatting.number(counter.count),
                    style = TextStyle(
                        color = if (completed) palette.gold else palette.ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Spacer(modifier = GlanceModifier.width(10.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = counter.name,
                    style = TextStyle(
                        color = palette.ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = "${ArabicFormatting.number(counter.count)} / ${ArabicFormatting.number(goal)} • اليوم ${ArabicFormatting.number(snap.todayTotal)}",
                    style = TextStyle(
                        color = if (completed) palette.gold else palette.muted,
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Box(
                modifier = GlanceModifier
                    .size(38.dp)
                    .background(palette.pillBg)
                    .cornerRadius(12.dp)
                    .clickable(actionRunCallback<NextDhikrAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_next),
                    contentDescription = "تبديل الذكر",
                    colorFilter = ColorFilter.tint(palette.ink),
                    modifier = GlanceModifier.size(16.dp)
                )
            }
            Spacer(modifier = GlanceModifier.width(7.dp))
            Box(
                modifier = GlanceModifier
                    .size(40.dp)
                    .background(palette.accentPillBg)
                    .cornerRadius(13.dp)
                    .clickable(actionRunCallback<IncrementDhikrAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_plus),
                    contentDescription = "تسبيحة واحدة",
                    colorFilter = ColorFilter.tint(palette.onAccent),
                    modifier = GlanceModifier.size(18.dp)
                )
            }
        }
    }
}

class DhikrWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DhikrGlanceWidget()
}
