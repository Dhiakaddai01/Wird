package com.wird.ibadah.widget

import android.content.Context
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
        val snap = withContext(Dispatchers.IO) {
            WirdWidgetDataLoader.currentDuaSnapshot(context)
        }
        provideContent {
            currentState<Preferences>()[WirdWidgetKeys.REVISION]
            DuaWidgetContent(context = context, snap = snap)
        }
    }
}

@Composable
private fun DuaWidgetContent(context: Context, snap: DuaWidgetSnapshot) {
    val size = LocalSize.current
    val isCompact = size.width < 200.dp
    val maxLines = when {
        size.height >= 150.dp -> 4
        isCompact -> 3
        else -> 2
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg_card))
            .cornerRadius(26.dp)
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally
        ) {
            // Top bar: context badge + today's read count
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .background(ImageProvider(R.drawable.widget_bg_gold_pill))
                        .cornerRadius(10.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .clickable(WirdWidgetUpdater.openAppAction(context, WirdRoute.DUA.id)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = snap.badgeLabel,
                        style = TextStyle(
                            color = WidgetPalette.gold,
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
                            color = WidgetPalette.muted,
                            fontSize = 10.sp
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            // Dua title & text
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .clickable(WirdWidgetUpdater.openAppAction(context, WirdRoute.DUA.id)),
                verticalAlignment = Alignment.Vertical.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally
            ) {
                if (!isCompact) {
                    Text(
                        text = snap.displayTitle,
                        style = TextStyle(
                            color = WidgetPalette.accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(2.dp))
                }
                Text(
                    text = snap.displayText.trim(),
                    style = TextStyle(
                        color = WidgetPalette.ink,
                        fontSize = if (isCompact) 12.sp else 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = maxLines
                )
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            // Action bar
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                if (snap.hasCustomDuas) {
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .height(34.dp)
                            .background(ImageProvider(R.drawable.widget_bg_accent_pill))
                            .cornerRadius(12.dp)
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
                                colorFilter = ColorFilter.tint(WidgetPalette.onAccent),
                                modifier = GlanceModifier.size(14.dp)
                            )
                            if (!isCompact) {
                                Spacer(modifier = GlanceModifier.width(5.dp))
                                Text(
                                    text = "تمت القراءة",
                                    style = TextStyle(
                                        color = WidgetPalette.onAccent,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = GlanceModifier.width(6.dp))

                    Box(
                        modifier = GlanceModifier
                            .size(34.dp)
                            .background(ImageProvider(R.drawable.widget_bg_pill))
                            .cornerRadius(12.dp)
                            .clickable(actionRunCallback<NextDuaAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_next),
                            contentDescription = "الدعاء التالي",
                            colorFilter = ColorFilter.tint(WidgetPalette.ink),
                            modifier = GlanceModifier.size(16.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(32.dp)
                            .background(ImageProvider(R.drawable.widget_bg_pill))
                            .cornerRadius(12.dp)
                            .clickable(WirdWidgetUpdater.openAppAction(context, WirdRoute.DUA.id)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isCompact) "أضف أدعيتك" else "افتح قسم الأدعية لإضافة أورادك",
                            style = TextStyle(
                                color = WidgetPalette.accent,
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
