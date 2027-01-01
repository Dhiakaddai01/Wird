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
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.wird.ibadah.R
import com.wird.ibadah.domain.ArabicFormatting
import kotlin.math.roundToInt

/**
 * Minimalist iOS 27 Liquid Glass Verse Widget.
 * - Displays ONLY concise verses (no overflow/clipping).
 * - Zero action buttons: only the subtle three-dots (⋯) settings trigger.
 * - Tapping the verse itself switches immediately to another short verse.
 */
class VerseGlanceWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override val sizeMode = SizeMode.Responsive(
        setOf(
            DpSize(180.dp, 110.dp),
            DpSize(250.dp, 120.dp),
            DpSize(310.dp, 180.dp)
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val openConfig = WirdWidgetUpdater.openWidgetConfigAction(context, WirdWidgetPrefs.TYPE_VERSE)
        provideContent {
            val revision = currentState<Preferences>()[WirdWidgetKeys.REVISION] ?: 0L
            val renderData = remember(revision) {
                val snap = WirdWidgetDataLoader.currentVerseSnapshot(context)
                val palette = WidgetPalette.colorsFor(context, WirdWidgetPrefs.TYPE_VERSE)
                val scale = WirdWidgetPrefs.getTextScaleFactor(context, WirdWidgetPrefs.TYPE_VERSE)
                val showBorder = WirdWidgetPrefs.isShowBorder(context, WirdWidgetPrefs.TYPE_VERSE)
                val showRef = WirdWidgetPrefs.isShowSurahRef(context, WirdWidgetPrefs.TYPE_VERSE)
                val cardBg = WidgetPalette.renderGlassCardBitmap(
                    isDark = palette.isDark,
                    opacityPercent = palette.opacityPercent,
                    showBorder = showBorder
                )
                VerseRenderData(snap, palette, scale, showRef, cardBg)
            }
            VerseWidgetContent(data = renderData, openConfigAction = openConfig)
        }
    }
}

private data class VerseRenderData(
    val snap: VerseWidgetSnapshot,
    val palette: WidgetColors,
    val textScale: Float,
    val showRef: Boolean,
    val cardBg: Bitmap
)

@Composable
private fun VerseWidgetContent(
    data: VerseRenderData,
    openConfigAction: Action
) {
    val size = LocalSize.current
    val isTall = size.height >= 165.dp
    val maxLines = when {
        size.height >= 200.dp -> 5
        isTall -> 4
        else -> 3
    }
    val verseSp = ((if (isTall) 16.5f else 14.5f) * data.textScale).roundToInt().coerceIn(11, 22).sp
    val surahMeta = "سورة ${data.snap.verse.surah} • ${ArabicFormatting.number(data.snap.verse.ayah)}"
    val palette = data.palette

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
            // Minimalist top bar with ONLY the three-dots (⋯) per-widget settings button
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
                        contentDescription = "إعدادات ويدجت الآية",
                        colorFilter = ColorFilter.tint(palette.moreTint),
                        modifier = GlanceModifier.size(18.dp)
                    )
                }
            }

            // Pure short verse — tap anywhere on the verse to change it immediately
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .clickable(actionRunCallback<NextVerseAction>()),
                verticalAlignment = Alignment.Vertical.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally
            ) {
                Text(
                    text = "﴿${data.snap.verse.text.trim()}﴾",
                    style = TextStyle(
                        color = palette.ink,
                        fontSize = verseSp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = maxLines
                )
                if (data.showRef) {
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    Text(
                        text = surahMeta,
                        style = TextStyle(
                            color = palette.accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(6.dp))
        }
    }
}

class VerseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VerseGlanceWidget()
}
