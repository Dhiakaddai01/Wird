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

class UnifiedWirdGlanceWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(240.dp, 140.dp),
            DpSize(310.dp, 190.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val revision = currentState<Preferences>()[WirdWidgetKeys.REVISION] ?: 0L
            val renderData = remember(revision) {
                val snap = WirdWidgetDataLoader.currentUnifiedSnapshot(context)
                val palette = WidgetPalette.colorsFor(context)
                val scale = WirdWidgetPrefs.getTextScaleFactor(context)
                val showBorder = WirdWidgetPrefs.isShowBorder(context)
                val cardBg = WidgetPalette.renderGlassCardBitmap(
                    isDark = palette.isDark,
                    opacityPercent = palette.opacityPercent,
                    showBorder = showBorder
                )
                val goal = snap.dhikr.counter.goal.coerceAtLeast(1)
                val progress = snap.dhikr.counter.count.toFloat() / goal.toFloat()
                val barBitmap = WidgetPalette.renderProgressBarBitmap(
                    progress = progress,
                    completed = snap.dhikr.counter.count >= goal,
                    isDark = palette.isDark
                )
                UnifiedRenderData(snap, palette, scale, cardBg, barBitmap)
            }
            UnifiedWirdContent(data = renderData)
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
private fun UnifiedWirdContent(data: UnifiedRenderData) {
    val size = LocalSize.current
    val isTall = size.height >= 175.dp
    val snap = data.snap
    val palette = data.palette
    val isVerse = snap.mode != "dua"
    val goal = snap.dhikr.counter.goal.coerceAtLeast(1)
    val completed = snap.dhikr.counter.count >= goal
    val mainSp = ((if (isTall) 14f else 12.5f) * data.textScale).roundToInt().coerceIn(10, 19).sp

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
                .padding(horizontal = 13.dp, vertical = 11.dp)
        ) {
            // Top bar: organized mode toggle + label + clean contextual buttons
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .height(34.dp)
                        .background(palette.goldPillBg)
                        .cornerRadius(12.dp)
                        .padding(horizontal = 10.dp)
                        .clickable(actionRunCallback<ToggleUnifiedModeAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                        Text(
                            text = if (isVerse) "آية" else "دعاء",
                            style = TextStyle(
                                color = palette.gold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.width(5.dp))
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_swap),
                            contentDescription = "تبديل بين آية ودعاء",
                            colorFilter = ColorFilter.tint(palette.gold),
                            modifier = GlanceModifier.size(13.dp)
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.width(8.dp))

                Text(
                    text = if (isVerse) "سورة ${snap.verse.verse.surah} • ${ArabicFormatting.number(snap.verse.verse.ayah)}"
                    else snap.dua.badgeLabel,
                    style = TextStyle(
                        color = palette.muted,
                        fontSize = 10.sp
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )

                if (isVerse) {
                    Box(
                        modifier = GlanceModifier
                            .size(34.dp)
                            .background(palette.pillBg)
                            .cornerRadius(11.dp)
                            .clickable(actionRunCallback<ToggleVerseFavoriteAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(
                                if (snap.verse.isFavorite) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart
                            ),
                            contentDescription = "مفضلة",
                            colorFilter = ColorFilter.tint(
                                if (snap.verse.isFavorite) palette.favorite else palette.ink
                            ),
                            modifier = GlanceModifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Box(
                        modifier = GlanceModifier
                            .size(34.dp)
                            .background(palette.pillBg)
                            .cornerRadius(11.dp)
                            .clickable(actionRunCallback<NextVerseAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_refresh),
                            contentDescription = "تبديل الآية",
                            colorFilter = ColorFilter.tint(palette.ink),
                            modifier = GlanceModifier.size(16.dp)
                        )
                    }
                } else {
                    if (snap.dua.hasCustomDuas) {
                        Box(
                            modifier = GlanceModifier
                                .size(34.dp)
                                .background(palette.accentPillBg)
                                .cornerRadius(11.dp)
                                .clickable(actionRunCallback<MarkDuaReadAction>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(R.drawable.ic_widget_check),
                                contentDescription = "تمت القراءة",
                                colorFilter = ColorFilter.tint(palette.onAccent),
                                modifier = GlanceModifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(6.dp))
                    }
                    Box(
                        modifier = GlanceModifier
                            .size(34.dp)
                            .background(palette.pillBg)
                            .cornerRadius(11.dp)
                            .clickable(actionRunCallback<NextDuaAction>()),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_next),
                            contentDescription = "الدعاء التالي",
                            colorFilter = ColorFilter.tint(palette.ink),
                            modifier = GlanceModifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))

            // Main spiritual text (strictly display-only — never launches the app)
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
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

            // Bottom embedded interactive Tasbih glass strip
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .background(palette.innerPanelBg)
                    .cornerRadius(16.dp)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Vertical.CenterVertically
                    ) {
                        Text(
                            text = snap.dhikr.counter.name,
                            style = TextStyle(
                                color = if (completed) palette.gold else palette.ink,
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
                                color = if (completed) palette.gold else palette.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(5.dp))
                    Image(
                        provider = ImageProvider(data.barBitmap),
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
                        .size(34.dp)
                        .background(palette.pillBg)
                        .cornerRadius(11.dp)
                        .clickable(actionRunCallback<NextDhikrAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_next),
                        contentDescription = "تبديل الذكر",
                        colorFilter = ColorFilter.tint(palette.ink),
                        modifier = GlanceModifier.size(15.dp)
                    )
                }

                Spacer(modifier = GlanceModifier.width(7.dp))

                Box(
                    modifier = GlanceModifier
                        .size(38.dp)
                        .background(palette.accentPillBg)
                        .cornerRadius(12.dp)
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
}

class UnifiedWirdWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UnifiedWirdGlanceWidget()
}
