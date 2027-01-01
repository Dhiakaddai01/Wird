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
import com.wird.ibadah.model.WirdRoute
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UnifiedWirdGlanceWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(240.dp, 140.dp),
            DpSize(310.dp, 190.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = withContext(Dispatchers.IO) {
            WirdWidgetDataLoader.currentUnifiedSnapshot(context)
        }
        val isDark = WidgetPalette.isSystemDark(context)
        val goal = snap.dhikr.counter.goal.coerceAtLeast(1)
        val progress = snap.dhikr.counter.count.toFloat() / goal.toFloat()
        val barBitmap = WidgetPalette.renderProgressBarBitmap(
            progress = progress,
            completed = snap.dhikr.counter.count >= goal,
            isDark = isDark
        )
        provideContent {
            currentState<Preferences>()[WirdWidgetKeys.REVISION]
            UnifiedWirdContent(
                context = context,
                snap = snap,
                barBitmap = barBitmap
            )
        }
    }
}

@Composable
private fun UnifiedWirdContent(
    context: Context,
    snap: UnifiedWidgetSnapshot,
    barBitmap: Bitmap
) {
    val size = LocalSize.current
    val isTall = size.height >= 175.dp
    val isVerse = snap.mode != "dua"
    val goal = snap.dhikr.counter.goal.coerceAtLeast(1)
    val completed = snap.dhikr.counter.count >= goal

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg_card))
            .cornerRadius(26.dp)
            .padding(horizontal = 13.dp, vertical = 11.dp)
    ) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            // Top bar: brand label + mode switcher pill (آية / دعاء) + refresh
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .background(ImageProvider(R.drawable.widget_bg_gold_pill))
                        .cornerRadius(10.dp)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .clickable(actionRunCallback<ToggleUnifiedModeAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                        Text(
                            text = if (isVerse) "آية" else "دعاء",
                            style = TextStyle(
                                color = WidgetPalette.gold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.width(4.dp))
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_swap),
                            contentDescription = "تبديل بين آية ودعاء",
                            colorFilter = ColorFilter.tint(WidgetPalette.gold),
                            modifier = GlanceModifier.size(11.dp)
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.width(8.dp))

                Text(
                    text = if (isVerse) "سورة ${snap.verse.verse.surah} • ${ArabicFormatting.number(snap.verse.verse.ayah)}"
                    else snap.dua.badgeLabel,
                    style = TextStyle(
                        color = WidgetPalette.muted,
                        fontSize = 10.sp
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )

                // Contextual action button (Fav for verse / Check for dua)
                if (isVerse) {
                    Box(
                        modifier = GlanceModifier
                            .size(28.dp)
                            .background(ImageProvider(R.drawable.widget_bg_pill))
                            .cornerRadius(9.dp)
                            .clickable(actionRunCallback<ToggleVerseFavoriteAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(
                                if (snap.verse.isFavorite) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart
                            ),
                            contentDescription = "مفضلة",
                            colorFilter = ColorFilter.tint(
                                if (snap.verse.isFavorite) WidgetPalette.favorite else WidgetPalette.ink
                            ),
                            modifier = GlanceModifier.size(13.dp)
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(5.dp))
                    Box(
                        modifier = GlanceModifier
                            .size(28.dp)
                            .background(ImageProvider(R.drawable.widget_bg_pill))
                            .cornerRadius(9.dp)
                            .clickable(actionRunCallback<NextVerseAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_refresh),
                            contentDescription = "تبديل الآية",
                            colorFilter = ColorFilter.tint(WidgetPalette.ink),
                            modifier = GlanceModifier.size(13.dp)
                        )
                    }
                } else {
                    if (snap.dua.hasCustomDuas) {
                        Box(
                            modifier = GlanceModifier
                                .size(28.dp)
                                .background(ImageProvider(R.drawable.widget_bg_accent_pill))
                                .cornerRadius(9.dp)
                                .clickable(actionRunCallback<MarkDuaReadAction>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_widget_check),
                                contentDescription = "تمت القراءة",
                                colorFilter = ColorFilter.tint(WidgetPalette.onAccent),
                                modifier = GlanceModifier.size(13.dp)
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(5.dp))
                    }
                    Box(
                        modifier = GlanceModifier
                            .size(28.dp)
                            .background(ImageProvider(R.drawable.widget_bg_pill))
                            .cornerRadius(9.dp)
                            .clickable(actionRunCallback<NextDuaAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_next),
                            contentDescription = "الدعاء التالي",
                            colorFilter = ColorFilter.tint(WidgetPalette.ink),
                            modifier = GlanceModifier.size(13.dp)
                        )
                    }
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            // Main spiritual text (Verse or Dua)
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .clickable(
                        WirdWidgetUpdater.openAppAction(
                            context,
                            if (isVerse) WirdRoute.HOME.id else WirdRoute.DUA.id
                        )
                    ),
                verticalAlignment = Alignment.Vertical.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally
            ) {
                Text(
                    text = if (isVerse) "﴿${snap.verse.verse.text.trim()}﴾" else snap.dua.displayText.trim(),
                    style = TextStyle(
                        color = WidgetPalette.ink,
                        fontSize = if (isTall) 14.sp else 12.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = if (isTall) 3 else 2
                )
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Bottom embedded interactive Tasbih glass strip
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(ImageProvider(R.drawable.widget_bg_inner_panel))
                    .cornerRadius(16.dp)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(WirdWidgetUpdater.openAppAction(context, WirdRoute.DHIKR.id))
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        Text(
                            text = snap.dhikr.counter.name,
                            style = TextStyle(
                                color = if (completed) WidgetPalette.gold else WidgetPalette.ink,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            modifier = GlanceModifier.defaultWeight()
                        )
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        Text(
                            text = "${ArabicFormatting.number(snap.dhikr.counter.count)} / ${ArabicFormatting.number(goal)}",
                            style = TextStyle(
                                color = if (completed) WidgetPalette.gold else WidgetPalette.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(5.dp))
                    Image(
                        provider = ImageProvider(barBitmap),
                        contentDescription = "تقدم الذكر",
                        contentScale = ContentScale.FillBounds,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .cornerRadius(3.dp)
                    )
                }

                Spacer(modifier = GlanceModifier.width(8.dp))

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
                        contentDescription = "تبديل الذكر",
                        colorFilter = ColorFilter.tint(WidgetPalette.ink),
                        modifier = GlanceModifier.size(13.dp)
                    )
                }

                Spacer(modifier = GlanceModifier.width(6.dp))

                Box(
                    modifier = GlanceModifier
                        .size(34.dp)
                        .background(ImageProvider(R.drawable.widget_bg_accent_pill))
                        .cornerRadius(11.dp)
                        .clickable(actionRunCallback<IncrementDhikrAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_plus),
                        contentDescription = "تسبيحة واحدة",
                        colorFilter = ColorFilter.tint(WidgetPalette.onAccent),
                        modifier = GlanceModifier.size(15.dp)
                    )
                }
            }
        }
    }
}

class UnifiedWirdWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UnifiedWirdGlanceWidget()
}
