package com.wird.ibadah.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wird.ibadah.R
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.AchievementEngine
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.DailyPlanLogic
import com.wird.ibadah.model.WirdRoute
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdStatTile
import com.wird.ibadah.ui.components.glyphIcon
import com.wird.ibadah.ui.theme.AmiriFontFamily
import com.wird.ibadah.ui.theme.LocalWirdColors

@Composable
fun HomeScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val context = LocalContext.current
    val verse = state.featuredVerse
    val verseId = "${verse.surah}:${verse.ayah}"
    val isFav = state.appState.quranFavorites.any { it.id == verseId }
    var libraryExpanded by remember { mutableStateOf(false) }

    val achievements = remember(state.appState) {
        AchievementEngine.generateAchievements(state.appState)
    }
    val earnedCount = achievements.count { it.done }
    val totalDhikr = state.appState.dhikrCounters.sumOf { it.total.coerceAtLeast(0) }
    val orderedRoutes = remember(state.appState.preferences, state.appState.usageRecords) {
        resolveOrderedHomeRoutes(state)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            // Hero Verse Card with Shah Mosque background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(colors.surfaceStrong)
            ) {
                Image(
                    painter = painterResource(R.drawable.shah_mosque),
                    contentDescription = "آية اليوم",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xA6071119),
                                    Color(0xD9071119)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0x33D7AE5E),
                            border = BorderStroke(1.dp, Color(0x66D7AE5E))
                        ) {
                            Text(
                                text = ArabicFormatting.hijriTodayLabel(),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFD7AE5E),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(
                                onClick = { viewModel.toggleVerseFavorite(verseId) },
                                modifier = Modifier.testTag("hero_favorite_button")
                            ) {
                                Icon(
                                    imageVector = if (isFav) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = if (isFav) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                                    tint = if (isFav) Color(0xFFE49D8B) else Color(0xFFEEF6F7)
                                )
                            }
                            IconButton(
                                onClick = { viewModel.nextHomeVerse() },
                                modifier = Modifier.testTag("hero_next_verse_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "آية أخرى",
                                    tint = Color(0xFF8ED9C1)
                                )
                            }
                        }
                    }

                    Text(
                        text = verse.text,
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFFEEF6F7)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "سورة ${verse.surah} · آية ${ArabicFormatting.number(verse.ayah)}${if (verse.category.isNotBlank()) " · ${verse.category}" else ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF8ED9C1)
                        )
                    }

                    Text(
                        text = "الصورة: Shah Mosque, Isfahan — Wikimedia Commons",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFB5CCCE),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://commons.wikimedia.org/wiki/File:Shah_Mosque,_Isfahan.jpg"))
                                    )
                                }
                            }
                            .padding(vertical = 2.dp)
                    )
                }
            }
        }

        // Thematic Quran Verse Library Accordion
        item {
            WirdGlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { libraryExpanded = !libraryExpanded }
                        .testTag("home_thematic_library_toggle")
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("آيات القرآن حسب الموضوع", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        val count = state.thematicGroups.sumOf { it.verses.size }
                        Text(
                            text = "${ArabicFormatting.number(state.thematicGroups.size)} موضوعاً · ${ArabicFormatting.number(count)} آية",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                    }
                    Icon(
                        imageVector = if (libraryExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (libraryExpanded) "طي المكتبة" else "عرض المكتبة",
                        tint = colors.accent
                    )
                }

                AnimatedVisibility(visible = libraryExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalDivider(color = colors.line)
                        state.thematicGroups.forEach { group ->
                            ThematicCategorySection(
                                category = group.category,
                                glyph = group.glyph,
                                verses = group.verses,
                                favorites = state.appState.quranFavorites.map { it.id }.toSet(),
                                onToggleFavorite = viewModel::toggleVerseFavorite
                            )
                        }
                    }
                }
            }
        }

        // 2 Core Stat Tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WirdStatTile(
                    value = ArabicFormatting.number(totalDhikr),
                    label = "مجموع التسبيحات المحفوظة",
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { viewModel.navigate(WirdRoute.DHIKR) }
                )
                WirdStatTile(
                    value = "${ArabicFormatting.number(earnedCount)} / ${ArabicFormatting.number(achievements.size)}",
                    label = "إنجازات مسيرتك في وِرد",
                    highlightGold = true,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { viewModel.navigate(WirdRoute.ACHIEVEMENTS) }
                )
            }
        }

        // Shortcuts Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("أقسامك السريعة", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                WirdSoftButton(
                    text = "تخصيص",
                    onClick = { viewModel.navigate(WirdRoute.SETTINGS) }
                )
            }
        }

        // Quick Shortcut Cards
        items(orderedRoutes.size) { index ->
            val route = orderedRoutes[index]
            HomeShortcutCard(
                route = route,
                subtitle = homeRouteSummary(route, state),
                onClick = { viewModel.navigate(route) }
            )
        }
    }
}

@Composable
private fun ThematicCategorySection(
    category: String,
    glyph: String,
    verses: List<com.wird.ibadah.model.QuranVerse>,
    favorites: Set<String>,
    onToggleFavorite: (String) -> Unit
) {
    val colors = LocalWirdColors.current
    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceStrong,
        border = BorderStroke(1.dp, colors.line)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(glyphIcon(glyph), contentDescription = category, tint = colors.gold, modifier = Modifier.size(20.dp))
                    Text(category, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                    Text("(${ArabicFormatting.number(verses.size)})", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                }
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = category,
                    tint = colors.muted
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    verses.forEach { v ->
                        val ref = "${v.surah}:${v.ayah}"
                        val fav = ref in favorites
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.page.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, colors.line)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(v.text, fontFamily = AmiriFontFamily, style = MaterialTheme.typography.bodyLarge, color = colors.ink)
                                    Text(
                                        text = "سورة ${v.surah} · آية ${ArabicFormatting.number(v.ayah)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.accent
                                    )
                                }
                                IconButton(onClick = { onToggleFavorite(ref) }) {
                                    Icon(
                                        imageVector = if (fav) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "تبديل المفضلة",
                                        tint = if (fav) colors.danger else colors.muted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeShortcutCard(
    route: WirdRoute,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalWirdColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("home_shortcut_${route.id}"),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.line)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = glyphIcon(route.glyph),
                    contentDescription = route.label,
                    tint = if (colors.isDark) colors.accent else colors.accentDeep,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(route.label, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun homeRouteSummary(route: WirdRoute, state: WirdUiState): String {
    val app = state.appState
    val today = ArabicFormatting.todayKey()
    return when (route) {
        WirdRoute.DAILY_PLAN -> {
            val s = DailyPlanLogic.summarizeDailyPlan(app.dailyPlan, today)
            "${ArabicFormatting.number(s.done)} من ${ArabicFormatting.number(s.total)} مهام اليوم"
        }
        WirdRoute.DHIKR -> "${ArabicFormatting.number(app.dhikrCounters.size)} عدادات ذكر"
        WirdRoute.DUA -> "${ArabicFormatting.number(app.duaItems.size)} دعاء مأثور"
        WirdRoute.CHALLENGES -> "${ArabicFormatting.number(app.challenges.size)} تحديات جارية"
        WirdRoute.REFLECTIONS -> "${ArabicFormatting.number(app.reflections.size)} تأملات قرآنية"
        WirdRoute.ACHIEVEMENTS -> "${ArabicFormatting.number(AchievementEngine.generateAchievements(app).count { it.done })} إنجازات محققة"
        WirdRoute.CALENDAR -> "${ArabicFormatting.number(app.calendarEvents.values.sumOf { it.appointments.size })} موعد ونشاط"
        WirdRoute.QURAN_FAVORITES -> "${ArabicFormatting.number(app.quranFavorites.size)} آيات محفوظة"
        WirdRoute.IDEAS -> "${ArabicFormatting.number(app.ideaNotes.size)} مسودة محفوظة"
        WirdRoute.SHARES -> "${ArabicFormatting.number(app.shares.size)} مشاركات واردة"
        WirdRoute.AI_ASSISTANT -> "مساعد ذكي متصل ببياناتك"
        WirdRoute.HADITHS -> "${ArabicFormatting.number(state.hadithCatalog.categories.sumOf { it.hadiths.size } + app.hadithsCustom.size)} حديث نبوي"
        WirdRoute.USAGE -> "إحصاءات الوقت والورد اليومي"
        WirdRoute.PRIVATE_WORSHIP -> "مواقيت الليل وجلسات القيام"
        WirdRoute.PROFILE -> app.profile.name.ifBlank { "ملفك وتطلعاتك اليومية" }
        else -> route.label
    }
}

private fun resolveOrderedHomeRoutes(state: WirdUiState): List<WirdRoute> {
    val prefs = state.appState.preferences
    val selected = WirdRoute.entries.filter { it != WirdRoute.HOME && it != WirdRoute.SETTINGS && it.id in prefs.homeSections }
    val todayVisits = state.appState.usageRecords.days[ArabicFormatting.todayKey()]?.routeVisits.orEmpty()
    val totalVisits = buildMap<String, Int> {
        state.appState.usageRecords.days.values.forEach { day ->
            day.routeVisits.forEach { (k, v) -> put(k, (get(k) ?: 0) + v) }
        }
    }
    return when (prefs.homeSort) {
        "manual" -> {
            val orderMap = prefs.homeOrder.withIndex().associate { it.value to it.index }
            selected.sortedBy { orderMap[it.id] ?: Int.MAX_VALUE }
        }
        "frequent" -> selected.sortedByDescending { totalVisits[it.id] ?: 0 }
        "priority" -> selected.sortedBy { it.ordinal }
        else -> selected.sortedByDescending { (todayVisits[it.id] ?: 0) * 10 + (totalVisits[it.id] ?: 0) }
    }
}
