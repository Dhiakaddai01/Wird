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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.model.QuranFavorite
import com.wird.ibadah.model.QuranVerse
import com.wird.ibadah.ui.components.IslamicIcons
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.theme.AmiriFontFamily
import com.wird.ibadah.ui.theme.LocalWirdColors
import com.wird.ibadah.ui.theme.LocalWirdLang
import com.wird.ibadah.ui.theme.isEnglish
import com.wird.ibadah.ui.theme.tr

@Composable
fun QuranFavoritesScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val lang = LocalWirdLang.current
    val isEn = isEnglish()
    val favorites = state.appState.quranFavorites
    val layout = state.appState.preferences.favoriteVerseLayout
    val verseLookup = remember(state.thematicGroups) {
        buildMap<String, QuranVerse> {
            state.thematicGroups.forEach { group ->
                group.verses.forEach { v ->
                    put("${v.surah}:${v.ayah}", v)
                    if (v.surahNumber > 0) put("${v.surahNumber}:${v.ayah}", v)
                }
            }
        }
    }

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
                    Text(
                        tr("الآيات المفضلة", "Saved Verses"),
                        style = MaterialTheme.typography.titleLarge,
                        color = LocalWirdColors.current.ink
                    )
                    Text(
                        if (isEn) "${ArabicFormatting.number(favorites.size, lang)} saved verses on this device"
                        else "${ArabicFormatting.number(favorites.size, lang)} آية محفوظة على جهازك",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalWirdColors.current.muted
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdFilterChip(
                        label = tr("شبكة", "Grid"),
                        selected = layout == "grid",
                        testTag = "quran_fav_grid_button",
                        onClick = { viewModel.updatePreferences(syncWorkers = false) { it.copy(favoriteVerseLayout = "grid") } }
                    )
                    WirdFilterChip(
                        label = tr("قائمة", "List"),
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
                title = tr("لا توجد آيات محفوظة بعد", "No saved verses yet"),
                subtitle = tr("اضغط على أيقونة القلب في آية اليوم أو مكتبة الآيات لحفظها هنا.", "Tap the heart icon on the Verse of the Day or topic library to save verses here.")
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
                        val fallback = verseLookup[fav.id] ?: if (fav.surahNumber > 0) verseLookup["${fav.surahNumber}:${fav.ayah}"] else null
                        FavoriteVerseCard(fav = fav, fallback = fallback, compact = true, viewModel = viewModel)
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
                    val fallback = verseLookup[fav.id] ?: if (fav.surahNumber > 0) verseLookup["${fav.surahNumber}:${fav.ayah}"] else null
                    FavoriteVerseCard(fav = fav, fallback = fallback, compact = false, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun FavoriteVerseCard(
    fav: QuranFavorite,
    fallback: QuranVerse?,
    compact: Boolean,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val lang = LocalWirdLang.current
    val isEn = isEnglish()
    val textEn = fav.textEn.ifBlank { fallback?.textEn.orEmpty() }
    val surahEn = fav.surahEn.ifBlank { fallback?.surahEn.orEmpty() }
    val categoryEn = fav.categoryEn.ifBlank { fallback?.categoryEn.orEmpty() }
    val surahDisplay = if (isEn && surahEn.isNotBlank()) surahEn else fav.surah
    val categoryDisplay = if (isEn && categoryEn.isNotBlank()) categoryEn else fav.category
    val formattedRef = if (isEn) "Surah $surahDisplay · Ayah ${ArabicFormatting.number(fav.ayah, lang)}" else "سورة $surahDisplay · آية ${ArabicFormatting.number(fav.ayah, lang)}"
    val shareContent = if (isEn && textEn.isNotBlank()) {
        "﴿ ${fav.text} ﴾\n\n“$textEn”\n[Surah $surahDisplay: ${fav.ayah}]"
    } else {
        "﴿ ${fav.text} ﴾\n[سورة ${fav.surah}: ${fav.ayah}]"
    }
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
                    if (categoryDisplay.isNotBlank()) {
                        Text(
                            text = categoryDisplay,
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
                        maxLines = if (isEn && textEn.isNotBlank()) 3 else 5,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isEn && textEn.isNotBlank()) {
                        Text(
                            text = textEn,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp, fontStyle = FontStyle.Italic),
                            color = colors.ink.copy(alpha = 0.85f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "$surahDisplay · ${ArabicFormatting.number(fav.ayah, lang)}",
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
                                viewModel.copyToClipboard(surahDisplay, shareContent, if (isEn) "Verse copied" else "تم نسخ الآية")
                            }
                        ) {
                            Icon(IslamicIcons.Copy, contentDescription = tr("نسخ الآية", "Copy verse"), tint = colors.muted)
                        }
                        IconButton(onClick = { viewModel.toggleVerseFavorite(fav.id) }) {
                            Icon(IslamicIcons.HeartFilled, contentDescription = tr("إزالة من المفضلة", "Remove from favorites"), tint = colors.danger)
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
                if (isEn && textEn.isNotBlank()) {
                    Text(
                        text = "“$textEn”",
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp, fontStyle = FontStyle.Italic),
                        color = colors.ink.copy(alpha = 0.86f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formattedRef,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (colors.isDark) colors.accent else colors.accentDeep
                        )
                        if (categoryDisplay.isNotBlank()) {
                            Text(categoryDisplay, style = MaterialTheme.typography.labelSmall, color = colors.gold)
                        }
                    }
                    Row {
                        IconButton(
                            onClick = {
                                viewModel.shareText(
                                    if (isEn) "Verse from Surah $surahDisplay" else "آية من سورة ${fav.surah}",
                                    shareContent
                                )
                            }
                        ) {
                            Icon(IslamicIcons.ShareArch, contentDescription = tr("مشاركة الآية", "Share verse"), tint = colors.muted)
                        }
                        IconButton(
                            onClick = {
                                viewModel.copyToClipboard(surahDisplay, shareContent, if (isEn) "Verse copied" else "تم نسخ الآية")
                            }
                        ) {
                            Icon(IslamicIcons.Copy, contentDescription = tr("نسخ الآية", "Copy verse"), tint = colors.muted)
                        }
                        IconButton(onClick = { viewModel.toggleVerseFavorite(fav.id) }) {
                            Icon(IslamicIcons.HeartFilled, contentDescription = tr("إزالة من المفضلة", "Remove from favorites"), tint = colors.danger)
                        }
                    }
                }
            }
        }
    }
}
