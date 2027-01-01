package com.wird.ibadah.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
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
import com.wird.ibadah.model.WirdRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DhikrGlanceWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(130.dp, 120.dp), // Square circular ring card (2x2)
            DpSize(250.dp, 64.dp),  // Sleek horizontal strip (4x1)
            DpSize(250.dp, 120.dp)  // Wide ring + details card (4x2)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = withContext(Dispatchers.IO) {
            WirdWidgetDataLoader.currentDhikrSnapshot(context)
        }
        val isDark = WidgetPalette.isSystemDark(context)
        // Render ring bitmap once outside SizeMode.Responsive buckets
        val ringBitmap = WidgetPalette.renderDhikrRingBitmap(
            count = snap.counter.count,
            goal = snap.counter.goal,
            isDark = isDark,
            sizePx = 192
        )
        provideContent {
            currentState<Preferences>()[WirdWidgetKeys.REVISION]
            DhikrWidgetContent(
                context = context,
                snap = snap,
                ringBitmap = ringBitmap
            )
        }
    }
}

@Composable
private fun DhikrWidgetContent(
    context: Context,
    snap: DhikrWidgetSnapshot,
    ringBitmap: Bitmap
) {
    val size = LocalSize.current
    val isStrip = size.height < 95.dp && size.width >= 200.dp
    val isWide = size.width >= 220.dp && !isStrip

    if (isStrip) {
        DhikrHorizontalStrip(context, snap, ringBitmap)
    } else if (isWide) {
        DhikrWideCard(context, snap, ringBitmap)
    } else {
        DhikrSquareRingCard(context, snap, ringBitmap)
    }
}

@Composable
private fun DhikrSquareRingCard(
    context: Context,
    snap: DhikrWidgetSnapshot,
    ringBitmap: Bitmap
) {
    val counter = snap.counter
    val goal = counter.goal.coerceAtLeast(1)
    val completed = counter.count >= goal

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg_card))
            .cornerRadius(26.dp)
            .padding(horizontal = 10.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            // Header row: Dhikr name + tiny swap/reset icon
            Text(
                text = counter.name,
                style = TextStyle(
                    color = if (completed) WidgetPalette.gold else WidgetPalette.ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                ),
                maxLines = 1,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(WirdWidgetUpdater.openAppAction(context, WirdRoute.DHIKR.id))
            )

            Spacer(modifier = GlanceModifier.height(4.dp))

            // Central interactive ring — tap anywhere on the ring to count!
            Box(
                modifier = GlanceModifier
                    .size(80.dp)
                    .clickable(actionRunCallback<IncrementDhikrAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(ringBitmap),
                    contentDescription = "تسبيح",
                    modifier = GlanceModifier.fillMaxSize()
                )
                Column(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
                    Text(
                        text = ArabicFormatting.number(counter.count),
                        style = TextStyle(
                            color = if (completed) WidgetPalette.gold else WidgetPalette.ink,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "/ ${ArabicFormatting.number(goal)}",
                        style = TextStyle(
                            color = WidgetPalette.muted,
                            fontSize = 10.sp
                        )
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(4.dp))

            // Subtle bottom controls
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(28.dp)
                        .background(ImageProvider(R.drawable.widget_bg_pill))
                        .cornerRadius(9.dp)
                        .clickable(actionRunCallback<ResetDhikrAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_reset),
                        contentDescription = if (snap.resetArmed) "اضغط مجدداً للتصفير" else "تصفير",
                        colorFilter = ColorFilter.tint(
                            if (snap.resetArmed) WidgetPalette.danger else WidgetPalette.muted
                        ),
                        modifier = GlanceModifier.size(13.dp)
                    )
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = if (snap.resetArmed) "تأكيد؟" else "اليوم ${ArabicFormatting.number(snap.todayTotal)}",
                    style = TextStyle(
                        color = if (snap.resetArmed) WidgetPalette.danger else WidgetPalette.muted,
                        fontSize = 9.sp,
                        fontWeight = if (snap.resetArmed) FontWeight.Bold else FontWeight.Normal
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Box(
                    modifier = GlanceModifier
                        .size(28.dp)
                        .background(ImageProvider(R.drawable.widget_bg_pill))
                        .cornerRadius(9.dp)
                        .clickable(actionRunCallback<NextDhikrAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_next),
                        contentDescription = "الذكر التالي",
                        colorFilter = ColorFilter.tint(WidgetPalette.ink),
                        modifier = GlanceModifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DhikrWideCard(
    context: Context,
    snap: DhikrWidgetSnapshot,
    ringBitmap: Bitmap
) {
    val counter = snap.counter
    val goal = counter.goal.coerceAtLeast(1)
    val completed = counter.count >= goal

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg_card))
            .cornerRadius(26.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            // Left/Start info & controls
            Column(
                modifier = GlanceModifier.defaultWeight(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .background(ImageProvider(R.drawable.widget_bg_gold_pill))
                        .cornerRadius(10.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (completed) "اكتمل الورد" else "المسبحة السريعة",
                        style = TextStyle(
                            color = WidgetPalette.gold,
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
                        color = WidgetPalette.ink,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 2,
                    modifier = GlanceModifier.clickable(WirdWidgetUpdater.openAppAction(context, WirdRoute.DHIKR.id))
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = if (snap.resetArmed) "اضغط التصفير مرة أخرى للتأكيد"
                    else "إجمالي اليوم: ${ArabicFormatting.number(snap.todayTotal)}",
                    style = TextStyle(
                        color = if (snap.resetArmed) WidgetPalette.danger else WidgetPalette.muted,
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(8.dp))
                Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                    Box(
                        modifier = GlanceModifier
                            .size(30.dp)
                            .background(ImageProvider(R.drawable.widget_bg_pill))
                            .cornerRadius(10.dp)
                            .clickable(actionRunCallback<ResetDhikrAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_reset),
                            contentDescription = "تصفير",
                            colorFilter = ColorFilter.tint(
                                if (snap.resetArmed) WidgetPalette.danger else WidgetPalette.muted
                            ),
                            modifier = GlanceModifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Box(
                        modifier = GlanceModifier
                            .size(30.dp)
                            .background(ImageProvider(R.drawable.widget_bg_pill))
                            .cornerRadius(10.dp)
                            .clickable(actionRunCallback<NextDhikrAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_next),
                            contentDescription = "الذكر التالي",
                            colorFilter = ColorFilter.tint(WidgetPalette.ink),
                            modifier = GlanceModifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = GlanceModifier.width(12.dp))

            // Interactive progress ring
            Box(
                modifier = GlanceModifier
                    .size(92.dp)
                    .clickable(actionRunCallback<IncrementDhikrAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(ringBitmap),
                    contentDescription = "تسبيح",
                    modifier = GlanceModifier.fillMaxSize()
                )
                Column(horizontalAlignment = Alignment.Horizontal.CenterHorizontally) {
                    Text(
                        text = ArabicFormatting.number(counter.count),
                        style = TextStyle(
                            color = if (completed) WidgetPalette.gold else WidgetPalette.ink,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "/ ${ArabicFormatting.number(goal)}",
                        style = TextStyle(
                            color = WidgetPalette.muted,
                            fontSize = 11.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun DhikrHorizontalStrip(
    context: Context,
    snap: DhikrWidgetSnapshot,
    ringBitmap: Bitmap
) {
    val counter = snap.counter
    val goal = counter.goal.coerceAtLeast(1)
    val completed = counter.count >= goal

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg_card))
            .cornerRadius(22.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .size(44.dp)
                    .clickable(actionRunCallback<IncrementDhikrAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(ringBitmap),
                    contentDescription = "تسبيح",
                    modifier = GlanceModifier.fillMaxSize()
                )
                Text(
                    text = ArabicFormatting.number(counter.count),
                    style = TextStyle(
                        color = if (completed) WidgetPalette.gold else WidgetPalette.ink,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
            Spacer(modifier = GlanceModifier.width(10.dp))
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .clickable(WirdWidgetUpdater.openAppAction(context, WirdRoute.DHIKR.id))
            ) {
                Text(
                    text = counter.name,
                    style = TextStyle(
                        color = WidgetPalette.ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = "${ArabicFormatting.number(counter.count)} / ${ArabicFormatting.number(goal)} • اليوم ${ArabicFormatting.number(snap.todayTotal)}",
                    style = TextStyle(
                        color = if (completed) WidgetPalette.gold else WidgetPalette.muted,
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Box(
                modifier = GlanceModifier
                    .size(34.dp)
                    .background(ImageProvider(R.drawable.widget_bg_pill))
                    .cornerRadius(11.dp)
                    .clickable(actionRunCallback<NextDhikrAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_next),
                    contentDescription = "تبديل الذكر",
                    colorFilter = ColorFilter.tint(WidgetPalette.ink),
                    modifier = GlanceModifier.size(15.dp)
                )
            }
            Spacer(modifier = GlanceModifier.width(6.dp))
            Box(
                modifier = GlanceModifier
                    .size(36.dp)
                    .background(ImageProvider(R.drawable.widget_bg_accent_pill))
                    .cornerRadius(12.dp)
                    .clickable(actionRunCallback<IncrementDhikrAction>()),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_plus),
                    contentDescription = "تسبيحة واحدة",
                    colorFilter = ColorFilter.tint(WidgetPalette.onAccent),
                    modifier = GlanceModifier.size(16.dp)
                )
            }
        }
    }
}

class DhikrWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DhikrGlanceWidget()
}
