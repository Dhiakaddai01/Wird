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
        val snap = withContext(Dispatchers.IO) {
            WirdWidgetDataLoader.currentVerseSnapshot(context)
        }
        provideContent {
            // Observe revision so updates trigger immediate recomposition during active sessions
            currentState<Preferences>()[WirdWidgetKeys.REVISION]
            VerseWidgetContent(context = context, snap = snap)
        }
    }
}

@Composable
private fun VerseWidgetContent(context: Context, snap: VerseWidgetSnapshot) {
    val size = LocalSize.current
    val isTall = size.height >= 165.dp
    val maxLines = when {
        size.height >= 210.dp -> 6
        isTall -> 4
        else -> 3
    }
    val verseFontSize = if (isTall) 16.sp else 14.sp
    val surahMeta = "سورة ${snap.verse.surah} • آية ${ArabicFormatting.number(snap.verse.ayah)}"
    val categoryLabel = snap.verse.category.ifBlank { "آية مختارة" }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_bg_card))
            .cornerRadius(26.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.Vertical.CenterVertically,
            horizontalAlignment = Alignment.Horizontal.CenterHorizontally
        ) {
            // Top bar: category badge + brand label
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Box(
                    modifier = GlanceModifier
                        .background(ImageProvider(R.drawable.widget_bg_gold_pill))
                        .cornerRadius(12.dp)
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                        .clickable(WirdWidgetUpdater.openAppAction(context, WirdRoute.HOME.id)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = categoryLabel,
                        style = TextStyle(
                            color = WidgetPalette.gold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = "آية للقلب",
                    style = TextStyle(
                        color = WidgetPalette.muted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Centered Quranic verse (tap opens Home)
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
                    .clickable(WirdWidgetUpdater.openAppAction(context, WirdRoute.HOME.id)),
                verticalAlignment = Alignment.Vertical.CenterVertically,
                horizontalAlignment = Alignment.Horizontal.CenterHorizontally
            ) {
                Text(
                    text = "﴿${snap.verse.text.trim()}﴾",
                    style = TextStyle(
                        color = WidgetPalette.ink,
                        fontSize = verseFontSize,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    ),
                    maxLines = maxLines
                )
            }

            Spacer(modifier = GlanceModifier.height(8.dp))

            // Bottom bar: surah reference + 3 interactive actions (Refresh / Favorite / Share)
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = surahMeta,
                    style = TextStyle(
                        color = WidgetPalette.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1,
                    modifier = GlanceModifier
                        .defaultWeight()
                        .clickable(WirdWidgetUpdater.openAppAction(context, WirdRoute.HOME.id))
                )

                // Share button
                Box(
                    modifier = GlanceModifier
                        .size(34.dp)
                        .background(ImageProvider(R.drawable.widget_bg_pill))
                        .cornerRadius(12.dp)
                        .clickable(actionRunCallback<ShareVerseAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_share),
                        contentDescription = "مشاركة الآية",
                        colorFilter = ColorFilter.tint(WidgetPalette.ink),
                        modifier = GlanceModifier.size(16.dp)
                    )
                }

                Spacer(modifier = GlanceModifier.width(6.dp))

                // Favorite button
                Box(
                    modifier = GlanceModifier
                        .size(34.dp)
                        .background(ImageProvider(R.drawable.widget_bg_pill))
                        .cornerRadius(12.dp)
                        .clickable(actionRunCallback<ToggleVerseFavoriteAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(
                            if (snap.isFavorite) R.drawable.ic_widget_heart_filled else R.drawable.ic_widget_heart
                        ),
                        contentDescription = if (snap.isFavorite) "إزالة من المفضلة" else "حفظ للمفضلة",
                        colorFilter = ColorFilter.tint(
                            if (snap.isFavorite) WidgetPalette.favorite else WidgetPalette.ink
                        ),
                        modifier = GlanceModifier.size(16.dp)
                    )
                }

                Spacer(modifier = GlanceModifier.width(6.dp))

                // Next verse button
                Box(
                    modifier = GlanceModifier
                        .size(34.dp)
                        .background(ImageProvider(R.drawable.widget_bg_accent_pill))
                        .cornerRadius(12.dp)
                        .clickable(actionRunCallback<NextVerseAction>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_refresh),
                        contentDescription = "آية جديدة",
                        colorFilter = ColorFilter.tint(WidgetPalette.onAccent),
                        modifier = GlanceModifier.size(16.dp)
                    )
                }
            }
        }
    }
}

class VerseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = VerseGlanceWidget()
}
