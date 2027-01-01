package com.wird.ibadah.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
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
import com.wird.ibadah.domain.DhikrStats
import com.wird.ibadah.model.WirdRoute
import com.wird.ibadah.ui.components.IslamicDivider
import com.wird.ibadah.ui.components.IslamicIcons
import com.wird.ibadah.ui.components.IslamicStarMedallion
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdStatTile
import com.wird.ibadah.ui.components.glyphIcon
import com.wird.ibadah.ui.components.liquidSpringPress
import com.wird.ibadah.ui.theme.AmiriFontFamily
import com.wird.ibadah.ui.theme.LocalWirdColors
import com.wird.ibadah.ui.theme.drawRubElHizb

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
    var expandedCategories by remember { mutableStateOf(emptySet<String>()) }
    val favoriteIds = remember(state.appState.quranFavorites) {
        state.appState.quranFavorites.map { it.id }.toSet()
    }

    val earnedCount = remember(state.appState) {
        if (com.wird.ibadah.FeatureFlags.ACHIEVEMENTS_ENABLED) AchievementEngine.generateAchievements(state.appState).count { it.done } else 0
    }
    val totalAchievementsCount = remember(state.appState) {
        if (com.wird.ibadah.FeatureFlags.ACHIEVEMENTS_ENABLED) AchievementEngine.generateAchievements(state.appState).size else 0
    }
    val totalDhikr = DhikrStats.totalSaved(state.appState)
    val todayDhikr = DhikrStats.todaySaved(state.appState)
    val activeChallengesCount = state.appState.challenges.count { !it.paused }
    val orderedRoutes = remember(state.appState.preferences) {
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
            val heroShape = RoundedCornerShape(30.dp)
            // Illuminated Islamic Glass Hero Verse Card with Shah Mosque background
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 16.dp,
                        shape = heroShape,
                        ambientColor = Color(0x66000000),
                        spotColor = colors.gold.copy(alpha = 0.25f)
                    )
                    .clip(heroShape)
                    .background(colors.surfaceStrong)
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color(0xAAD7AE5E),
                                Color(0x66EEF6F7),
                                Color(0x338ED9C1),
                                Color(0x55D7AE5E)
                            )
                        ),
                        shape = heroShape
                    )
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
                                    Color(0x9607131D),
                                    Color(0xDB07131D)
                                )
                            )
                        )
                )
                // Delicate Rub el Hizb watermark framing the verse
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRubElHizb(
                        center = Offset(size.width * 0.14f, size.height * 0.52f),
                        radius = minOf(size.width, size.height) * 0.42f,
                        color = Color(0x1FD7AE5E),
                        strokeWidth = 1.2f * density
                    )
                    drawRubElHizb(
                        center = Offset(size.width * 0.88f, size.height * 0.22f),
                        radius = minOf(size.width, size.height) * 0.18f,
                        color = Color(0x188ED9C1),
                        strokeWidth = 1f * density
                    )
                }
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
                            color = Color(0x38D7AE5E),
                            border = BorderStroke(1.dp, Color(0x88D7AE5E))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IslamicStarMedallion(size = 11.dp, color = Color(0xFFEAC87C), filled = true)
                                Text(
                                    text = ArabicFormatting.hijriTodayLabel(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFF3D999)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .liquidSpringPress(0.9f)
                                    .clip(CircleShape)
                                    .background(Color(0x28FFFFFF))
                                    .border(1.dp, Color(0x38FFFFFF), CircleShape)
                                    .clickable { viewModel.toggleVerseFavorite(verseId) }
                                    .testTag("hero_favorite_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isFav) IslamicIcons.HeartFilled else IslamicIcons.Heart,
                                    contentDescription = if (isFav) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                                    tint = if (isFav) Color(0xFFE49D8B) else Color(0xFFEEF6F7),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .liquidSpringPress(0.9f)
                                    .clip(CircleShape)
                                    .background(Color(0x28FFFFFF))
                                    .border(1.dp, Color(0x38FFFFFF), CircleShape)
                                    .clickable { viewModel.nextHomeVerse() }
                                    .testTag("hero_next_verse_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = IslamicIcons.Refresh,
                                    contentDescription = "آية أخرى",
                                    tint = Color(0xFF8ED9C1),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = verse,
                        transitionSpec = {
                            (fadeIn(tween(260)) + slideInVertically(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) { it / 4 }) togetherWith
                                (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 4 })
                        },
                        label = "hero_verse_transition"
                    ) { v ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "﴿ ${v.text} ﴾",
                                fontFamily = AmiriFontFamily,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color(0xFFF6FBFA)
                            )
                            Text(
                                text = "سورة ${v.surah} · آية ${ArabicFormatting.number(v.ayah)}${if (v.category.isNotBlank()) " · ${v.category}" else ""}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF8ED9C1)
                            )
                        }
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

        // Thematic Quran Verse Library Header
        item(key = "thematic_library_header") {
            WirdGlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { libraryExpanded = !libraryExpanded }
                        .testTag("home_thematic_library_toggle")
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.goldSoft)
                                .border(1.dp, colors.gold.copy(alpha = 0.42f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = IslamicIcons.MushafStand,
                                contentDescription = null,
                                tint = colors.gold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("آيات القرآن حسب الموضوع", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                            val count = state.thematicGroups.sumOf { it.verses.size }
                            Text(
                                text = "${ArabicFormatting.number(state.thematicGroups.size)} موضوعاً · ${ArabicFormatting.number(count)} آية",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                    }
                    Icon(
                        imageVector = if (libraryExpanded) IslamicIcons.ChevronUp else IslamicIcons.ChevronDown,
                        contentDescription = if (libraryExpanded) "طي المكتبة" else "عرض المكتبة",
                        tint = colors.ink.copy(alpha = 0.85f)
                    )
                }
            }
        }

        if (libraryExpanded) {
            state.thematicGroups.forEach { group ->
                val catExpanded = group.category in expandedCategories
                item(key = "thematic_cat_${group.category}") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceStrong.copy(alpha = 0.88f),
                        border = BorderStroke(
                            1.dp,
                            if (catExpanded) colors.gold.copy(alpha = 0.55f) else colors.line
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable {
                                    expandedCategories = if (catExpanded) {
                                        expandedCategories - group.category
                                    } else {
                                        expandedCategories + group.category
                                    }
                                }
                                .testTag("thematic_cat_toggle_${group.category}")
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = glyphIcon(group.glyph),
                                    contentDescription = group.category,
                                    tint = colors.gold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = group.category,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text(
                                    text = "(${ArabicFormatting.number(group.verses.size)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted
                                )
                            }
                            Icon(
                                imageVector = if (catExpanded) IslamicIcons.ChevronUp else IslamicIcons.ChevronDown,
                                contentDescription = group.category,
                                tint = colors.muted
                            )
                        }
                    }
                }

                if (catExpanded) {
                    items(
                        items = group.verses,
                        key = { v -> "verse_${group.category}_${v.surahNumber}_${v.ayah}" }
                    ) { v ->
                        val ref = "${v.surah}:${v.ayah}"
                        val fav = ref in favoriteIds
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.page.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, colors.line)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "﴿ ${v.text} ﴾",
                                        fontFamily = AmiriFontFamily,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.ink
                                    )
                                    Text(
                                        text = "سورة ${v.surah} · آية ${ArabicFormatting.number(v.ayah)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (colors.isDark) colors.accent else colors.accentDeep
                                    )
                                }
                                IconButton(onClick = { viewModel.toggleVerseFavorite(ref) }) {
                                    Icon(
                                        imageVector = if (fav) IslamicIcons.HeartFilled else IslamicIcons.Heart,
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

        // 2 Core Animated Stat Tiles
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WirdStatTile(
                    value = ArabicFormatting.number(totalDhikr),
                    label = if (todayDhikr > 0) "تسبيحات محفوظة · اليوم ${ArabicFormatting.number(todayDhikr)}" else "مجموع التسبيحات المحفوظة",
                    modifier = Modifier
                        .weight(1f)
                        .liquidSpringPress(0.955f)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { viewModel.navigate(WirdRoute.DHIKR) }
                )
                if (com.wird.ibadah.FeatureFlags.ACHIEVEMENTS_ENABLED) {
                    WirdStatTile(
                        value = "${ArabicFormatting.number(earnedCount)} / ${ArabicFormatting.number(totalAchievementsCount)}",
                        label = "إنجازات مسيرتك في وِرد",
                        highlightGold = true,
                        modifier = Modifier
                            .weight(1f)
                            .liquidSpringPress(0.955f)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { viewModel.navigate(WirdRoute.ACHIEVEMENTS) }
                    )
                } else {
                    WirdStatTile(
                        value = ArabicFormatting.number(activeChallengesCount),
                        label = "تحديات نشطة الآن",
                        highlightGold = true,
                        modifier = Modifier
                            .weight(1f)
                            .liquidSpringPress(0.955f)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { viewModel.navigate(WirdRoute.CHALLENGES) }
                    )
                }
            }
        }

        item {
            IslamicDivider()
        }

        // Shortcuts Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IslamicStarMedallion(size = 13.dp, color = colors.gold, filled = true)
                    Text("أقسامك السريعة", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                }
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
private fun HomeShortcutCard(
    route: WirdRoute,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalWirdColors.current
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .liquidSpringPress(0.965f)
            .shadow(
                elevation = 5.dp,
                shape = shape,
                ambientColor = if (colors.isDark) Color(0x44000000) else Color(0x16356B59)
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom)))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(listOf(colors.glassRimTop, colors.glassRimBottom)),
                shape = shape
            )
            .clickable(onClick = onClick)
            .testTag("home_shortcut_${route.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (colors.isDark) Color.White.copy(alpha = 0.06f)
                        else Color(0xFF171C1B).copy(alpha = 0.05f)
                    )
                    .border(1.dp, colors.line, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = glyphIcon(route.glyph, filled = false),
                    contentDescription = route.label,
                    tint = colors.ink.copy(alpha = 0.9f),
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(route.label, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(
                imageVector = IslamicIcons.ChevronLeft,
                contentDescription = null,
                tint = colors.gold.copy(alpha = 0.72f),
                modifier = Modifier.size(20.dp)
            )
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
        WirdRoute.CHALLENGES -> "${ArabicFormatting.number(app.challenges.count { !it.paused })} تحديات نشطة"
        WirdRoute.ACHIEVEMENTS -> if (com.wird.ibadah.FeatureFlags.ACHIEVEMENTS_ENABLED) "${ArabicFormatting.number(AchievementEngine.generateAchievements(app).count { it.done })} إنجازات محققة" else route.label
        WirdRoute.QURAN_FAVORITES -> "${ArabicFormatting.number(app.quranFavorites.size)} آيات محفوظة"
        WirdRoute.IDEAS -> "${ArabicFormatting.number(app.ideaNotes.size)} مسودة محفوظة"
        WirdRoute.SHARES -> "${ArabicFormatting.number(app.shares.size)} مشاركات واردة"
        WirdRoute.HADITHS -> "${ArabicFormatting.number(state.hadithCatalog.categories.sumOf { it.hadiths.size } + app.hadithsCustom.size)} حديث نبوي"
        WirdRoute.PROFILE -> app.profile.name.ifBlank { "ملفك وأورادك اليومية" }
        else -> route.label
    }
}

private fun resolveOrderedHomeRoutes(state: WirdUiState): List<WirdRoute> {
    val prefs = state.appState.preferences
    val selected = WirdRoute.enabledEntries.filter { it != WirdRoute.HOME && it != WirdRoute.SETTINGS && it.id in prefs.homeSections }
    return if (prefs.homeSort == "manual") {
        val orderMap = prefs.homeOrder.withIndex().associate { it.value to it.index }
        selected.sortedBy { orderMap[it.id] ?: Int.MAX_VALUE }
    } else {
        selected.sortedBy { it.ordinal }
    }
}
