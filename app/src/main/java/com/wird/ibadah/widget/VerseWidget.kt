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
import androidx.glance.appwidget.action.actionStartActivity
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
        provideContent {
            // CRITICAL: read snapshot & preferences inside provideContent keyed on revision
            // so Glance recomposes immediately during active sessions on every button tap.
            val revision = currentState<Preferences>()[WirdWidgetKeys.REVISION] ?: 0L
            val renderData = remember(revision) {
                val snap = WirdWidgetDataLoader.currentVerseSnapshot(context)
                val palette = WidgetPalette.colorsFor(context)
                val scale = WirdWidgetPrefs.getTextScaleFactor(context)
                val showBorder = WirdWidgetPrefs.isShowBorder(context)
                val showBadge = WirdWidgetPrefs.isShowVerseBadge(context)
                val showShare = WirdWidgetPrefs.isShowShareButton(context)
                val cardBg = WidgetPalette.renderGlassCardBitmap(
                    isDark = palette.isDark,
                    opacityPercent = palette.opacityPercent,
                    showBorder = showBorder
                )
                VerseRenderData(snap, palette, scale, showBadge, showShare, cardBg)
            }
            VerseWidgetContent(data = renderData)
        }
    }
}

private data class VerseRenderData(
    val snap: VerseWidgetSnapshot,
    val palette: WidgetColors,
    val textScale: Float,
    val showBadge: Boolean,
    val showShare: Boolean,
    val cardBg: Bitmap
)

@Composable
private fun VerseWidgetContent(data: VerseRenderData) {
    val size = LocalSize.current
    val isTall = size.height >= 165.dp
    val maxLines = when {
        size.height >= 210.dp -> 6
        isTall -> 4
        else -> 3
    }
    val verseSp = ((if (isTall) 16f else 14f) * data.textScale).roundToInt().coerceIn(11, 22).sp
    val surahMeta = "سورة ${data.snap.verse.surah} • آية ${ArabicFormatting.number(data.snap.verse.ayah)}"
    val categoryLabel = data.snap.verse.category.ifBlank { "آية مختارة" }
    val palette = data.palette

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
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically,
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally
        ) {
            // Top bar (non-clickable — never launches the app)
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                if (data.showBadge) {
                    Box(
                        modifier = GlanceModifier
                            .background(palette.goldPillBg)
                            .cornerRadius(12.dp)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = categoryLabel,
                            style = TextStyle(
                                color = palette.gold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "آية للقلب",
                    style = TextStyle(
                        color = palette.muted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Centered Quranic verse (strictly display-only — never launches the app)
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight(),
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
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Cleanly aligned bottom bar: surah info + organized action buttons
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = surahMeta,
                    style = TextStyle(
                        color = palette.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight()
                )

                if (data.showShare) {
                    Box(
                        modifier = GlanceModifier
                            .size(38.dp)
                            .background(palette.pillBg)
                            .cornerRadius(13.dp)
                            .clickable(actionStartActivity(WirdWidgetUpdater.buildShareVerseIntent(data.snap.verse))),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(R.drawable.ic_widget_share),
                            contentDescription = "مشاركة الآية",
                            colorFilter = ColorFilter.tint(palette.ink),
                            modifier = GlanceModifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = GlanceModifier.width(7.dp))
                }

                Box(
                    modifier = GlanceModifier
                        .size(38.dp)
                        .background(palette.pillBg)
                        .cornerRadius(13.dp)
                        .clickable(actionRunCallback<ToggleVerseFavoriteAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(
                            if (data.snap.isFavorite) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart
                        ),
                        contentDescription = if (data.snap.isFavorite) "إزالة من المفضلة" else "حفظ للمفضلة",
                        colorFilter = ColorFilter.tint(
                            if (data.snap.isFavorite) palette.favorite else palette.ink
                        ),
                        modifier = GlanceModifier.size(17.dp)
                    )
                }

                Spacer(modifier = GlanceModifier.width(7.dp))

                Box(
                    modifier = GlanceModifier
                        .size(38.dp)
                        .background(palette.accentPillBg)
                        .cornerRadius(13.dp)
                        .clickable(actionRunCallback<NextVerseAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_refresh),
                        contentDescription = "آية جديدة",
                        colorFilter = ColorFilter.tint(palette.onAccent),
                        modifier = GlanceModifier.size(17.dp)
                    )
                }
            }
        }
    }
}

class VerseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VerseGlanceWidget()
}
