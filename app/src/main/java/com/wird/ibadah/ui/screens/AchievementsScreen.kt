package com.wird.ibadah.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.wird.ibadah.R
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.AchievementEngine
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdProgressMeter
import com.wird.ibadah.ui.components.WirdSectionBanner
import com.wird.ibadah.ui.components.glyphIcon
import com.wird.ibadah.ui.theme.LocalWirdColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AchievementsScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val allBadges = remember(state.appState) { AchievementEngine.generateAchievements(state.appState) }
    val earnedCount = allBadges.count { it.done }
    val expandedCategories = remember {
        mutableStateMapOf<String, Boolean>().apply {
            AchievementEngine.categoryOrder.forEach { put(it.first, true) }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("achievements_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionBanner(
                imageRes = R.drawable.section_achievement_tile,
                eyebrow = "حصاد المواظبة",
                title = "الإنجازات والشارات",
                subtitle = "كل خطوة ثابتة في الذكر والدعاء والعمل تترك أثراً مضيئاً في مسيرتك.",
                creditLabel = "Wikimedia Commons — Islamic Tilework",
                creditUrl = "https://commons.wikimedia.org/wiki/Category:Islamic_tiles"
            )
        }

        item {
            WirdGlassCard(goldBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("التقدم العام", style = MaterialTheme.typography.labelMedium, color = colors.gold)
                        Text(
                            text = "${ArabicFormatting.number(earnedCount)} من ${ArabicFormatting.number(allBadges.size)} إنجاز",
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.ink
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.goldSoft,
                        border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.4f))
                    ) {
                        val pct = if (allBadges.isNotEmpty()) (earnedCount * 100 / allBadges.size) else 0
                        Text(
                            text = "${ArabicFormatting.number(pct)}٪",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.gold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                val ratio = if (allBadges.isNotEmpty()) earnedCount.toFloat() / allBadges.size.toFloat() else 0f
                WirdProgressMeter(progress = ratio, fillColor = colors.gold)
            }
        }

        AchievementEngine.categoryOrder.forEach { (catId, catTitle, catGlyph) ->
            val catBadges = allBadges.filter { it.category == catId }
            val catDone = catBadges.count { it.done }
            val isExpanded = expandedCategories[catId] ?: true

            item(key = "cat_$catId") {
                WirdGlassCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { expandedCategories[catId] = !isExpanded }
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(glyphIcon(catGlyph), contentDescription = catTitle, tint = colors.accent, modifier = Modifier.size(20.dp))
                            Text(catTitle, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                            Text(
                                text = "${ArabicFormatting.number(catDone)}/${ArabicFormatting.number(catBadges.size)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.gold
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = catTitle,
                            tint = colors.muted
                        )
                    }

                    AnimatedVisibility(visible = isExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            catBadges.forEach { badge ->
                                val diffColor = when (badge.difficulty) {
                                    "صعب" -> colors.danger
                                    "متوسط" -> colors.gold
                                    else -> colors.accent
                                }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .alpha(if (badge.done) 1f else 0.72f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .combinedClickable(
                                            onClick = { viewModel.openContextMenu("badge", badge.id) },
                                            onLongClick = { viewModel.openContextMenu("badge", badge.id) }
                                        )
                                        .testTag("achievement_${badge.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (badge.done) colors.surfaceStrong else colors.page.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, if (badge.done) colors.gold.copy(alpha = 0.6f) else colors.line)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(if (badge.done) colors.goldSoft else colors.line),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (badge.done) Icons.Outlined.CheckCircle else Icons.Outlined.Lock,
                                                contentDescription = badge.title,
                                                tint = if (badge.done) colors.gold else colors.muted,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(badge.title, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                            Text(badge.description, style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(diffColor))
                                            Text(badge.difficulty, style = MaterialTheme.typography.labelSmall, color = diffColor)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
