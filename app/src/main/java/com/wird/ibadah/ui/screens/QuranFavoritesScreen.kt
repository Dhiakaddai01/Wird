package com.wird.ibadah.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.model.QuranFavorite
import com.wird.ibadah.ui.components.IslamicIcons
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.theme.AmiriFontFamily
import com.wird.ibadah.ui.theme.LocalWirdColors

@Composable
fun QuranFavoritesScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val favorites = state.appState.quranFavorites
    val layout = state.appState.preferences.favoriteVerseLayout

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("quran_favorites_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WirdGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("الآيات المفضلة", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${ArabicFormatting.number(favorites.size)} آية محفوظة على جهازك",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalWirdColors.current.muted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdFilterChip(
                        label = "شبكة",
                        selected = layout == "grid",
                        testTag = "quran_fav_grid_button",
                        onClick = { viewModel.updatePreferences(syncWorkers = false) { it.copy(favoriteVerseLayout = "grid") } }
                    )
                    WirdFilterChip(
                        label = "قائمة",
                        selected = layout != "grid",
                        testTag = "quran_fav_list_button",
                        onClick = { viewModel.updatePreferences(syncWorkers = false) { it.copy(favoriteVerseLayout = "list") } }
                    )
                }
            }
        }

        if (favorites.isEmpty()) {
            WirdEmptyState(
                icon = IslamicIcons.MushafBookmark,
                title = "لا توجد آيات محفوظة بعد",
                subtitle = "اضغط على أيقونة القلب في آية اليوم أو مكتبة الآيات لحفظها هنا."
            )
        } else if (layout == "grid") {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val columns = if (maxWidth >= 640.dp) GridCells.Adaptive(210.dp) else GridCells.Fixed(2)
                LazyVerticalGrid(
                    columns = columns,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("quran_fav_grid"),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(favorites, key = { it.id }) { fav ->
                        FavoriteVerseCard(fav = fav, compact = true, viewModel = viewModel)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("quran_fav_list"),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(favorites, key = { it.id }) { fav ->
                    FavoriteVerseCard(fav = fav, compact = false, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun FavoriteVerseCard(
    fav: QuranFavorite,
    compact: Boolean,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (compact) Modifier.heightIn(min = 178.dp) else Modifier),
        shape = RoundedCornerShape(if (compact) 20.dp else 22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line)
    ) {
        if (compact) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (fav.category.isNotBlank()) {
                        Text(
                            text = fav.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.gold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "﴿ ${fav.text} ﴾",
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.ink,
                        maxLines = 5,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${fav.surah} · ${ArabicFormatting.number(fav.ayah)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (colors.isDark) colors.accent else colors.accentDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = {
                                viewModel.copyToClipboard(fav.surah, "${fav.text}\n[سورة ${fav.surah}: ${fav.ayah}]", "تم نسخ الآية")
                            }
                        ) {
                            Icon(IslamicIcons.Copy, contentDescription = "نسخ الآية", tint = colors.muted)
                        }
                        IconButton(onClick = { viewModel.toggleVerseFavorite(fav.id) }) {
                            Icon(IslamicIcons.HeartFilled, contentDescription = "إزالة من المفضلة", tint = colors.danger)
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "﴿ ${fav.text} ﴾",
                    fontFamily = AmiriFontFamily,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.ink
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "سورة ${fav.surah} · آية ${ArabicFormatting.number(fav.ayah)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (colors.isDark) colors.accent else colors.accentDeep
                        )
                        if (fav.category.isNotBlank()) {
                            Text(fav.category, style = MaterialTheme.typography.labelSmall, color = colors.gold)
                        }
                    }
                    Row {
                        IconButton(
                            onClick = {
                                viewModel.shareText("آية من سورة ${fav.surah}", "﴿ ${fav.text} ﴾\n[سورة ${fav.surah}: ${fav.ayah}]")
                            }
                        ) {
                            Icon(IslamicIcons.ShareArch, contentDescription = "مشاركة الآية", tint = colors.muted)
                        }
                        IconButton(
                            onClick = {
                                viewModel.copyToClipboard(fav.surah, "${fav.text}\n[سورة ${fav.surah}: ${fav.ayah}]", "تم نسخ الآية")
                            }
                        ) {
                            Icon(IslamicIcons.Copy, contentDescription = "نسخ الآية", tint = colors.muted)
                        }
                        IconButton(onClick = { viewModel.toggleVerseFavorite(fav.id) }) {
                            Icon(IslamicIcons.HeartFilled, contentDescription = "إزالة من المفضلة", tint = colors.danger)
                        }
                    }
                }
            }
        }
    }
}
