package com.wird.ibadah.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wird.ibadah.R
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.ChallengeDayDot
import com.wird.ibadah.domain.ChallengeLogic
import com.wird.ibadah.domain.ChallengeTemplate
import com.wird.ibadah.model.ChallengeItem
import com.wird.ibadah.ui.components.ChallengeEditDialog
import com.wird.ibadah.ui.components.IslamicDivider
import com.wird.ibadah.ui.components.IslamicStarMedallion
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdProgressMeter
import com.wird.ibadah.ui.components.WirdSectionBanner
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdStatTile
import com.wird.ibadah.ui.components.liquidSpringPress
import com.wird.ibadah.ui.theme.LocalWirdColors

private enum class ChallengeFilter(val label: String) {
    ALL("الكل"),
    ACTIVE("النشطة"),
    DONE_TODAY("المنجزة اليوم"),
    PAUSED("المتوقفة")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChallengesScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    var showAddDialog by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(ChallengeFilter.ALL) }
    val today = ArabicFormatting.todayKey()
    val challenges = state.appState.challenges

    val progressById = remember(challenges, today) {
        challenges.associate { it.id to ChallengeLogic.computeProgress(it, today) }
    }
    val activeCount = challenges.count { !it.paused }
    val doneTodayCount = challenges.count { !it.paused && progressById[it.id]?.doneToday == true }
    val topStreak = progressById.values.maxOfOrNull { it.currentStreak } ?: 0

    val filtered = remember(challenges, activeFilter, progressById) {
        when (activeFilter) {
            ChallengeFilter.ALL -> challenges
            ChallengeFilter.ACTIVE -> challenges.filter { !it.paused }
            ChallengeFilter.DONE_TODAY -> challenges.filter { !it.paused && progressById[it.id]?.doneToday == true }
            ChallengeFilter.PAUSED -> challenges.filter { it.paused }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("challenges_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionBanner(
                imageRes = R.drawable.section_challenge_rug,
                eyebrow = "تدرج وثبات",
                title = "التحديات اليومية",
                subtitle = "التزم بخطوات صغيرة ثابتة مع سلاسل الإنجاز وتقويم أسبوعي وقوالب جاهزة.",
                creditLabel = "Wikimedia Commons — Prayer Rug",
                creditUrl = "https://commons.wikimedia.org/wiki/Category:Prayer_rugs",
                trailingAction = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WirdSoftButton(
                            text = "قوالب",
                            icon = Icons.Outlined.AutoAwesome,
                            onClick = { showTemplatesSheet = true },
                            modifier = Modifier.testTag("challenge_templates_button")
                        )
                        WirdAccentButton(
                            text = "إضافة",
                            icon = Icons.Outlined.Add,
                            onClick = { showAddDialog = true },
                            modifier = Modifier.testTag("challenge_add_button")
                        )
                    }
                }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WirdStatTile(ArabicFormatting.number(activeCount), "النشطة", Modifier.weight(1f))
                WirdStatTile(ArabicFormatting.number(doneTodayCount), "منجزة اليوم", Modifier.weight(1f))
                WirdStatTile(ArabicFormatting.number(topStreak), "أعلى سلسلة", Modifier.weight(1f), highlightGold = true)
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChallengeFilter.entries.forEach { filter ->
                    WirdFilterChip(
                        label = filter.label,
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                WirdEmptyState(
                    icon = Icons.Outlined.Flag,
                    title = if (challenges.isEmpty()) "لا توجد تحديات حالية" else "لا توجد تحديات مطابقة",
                    subtitle = if (challenges.isEmpty()) {
                        "اختر قالباً إسلامياً جاهزاً أو أضف تحدياً خاصاً بك."
                    } else {
                        "بدّل التصفية لعرض تحديات أخرى."
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val progress = progressById[item.id] ?: ChallengeLogic.computeProgress(item, today)
                val catLabel = ChallengeLogic.categoryLabels[item.category] ?: "ذكر"
                val freqLabel = ChallengeLogic.frequencyLabels[item.frequency] ?: "يومي"
                val catColor = categoryTint(item.category, colors.accent, colors.gold, colors.isDark)
                val cardShape = RoundedCornerShape(24.dp)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (item.paused) 0.74f else 1f)
                        .liquidSpringPress(0.98f)
                        .shadow(
                            elevation = if (progress.doneToday || progress.isCompleted) 8.dp else 4.dp,
                            shape = cardShape,
                            ambientColor = Color(0x40000000),
                            spotColor = if (progress.isCompleted) colors.gold.copy(alpha = 0.28f) else colors.accent.copy(alpha = 0.16f)
                        )
                        .clip(cardShape)
                        .background(Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom)))
                        .border(
                            width = if (progress.doneToday || progress.isCompleted) 1.3.dp else 1.dp,
                            brush = Brush.linearGradient(
                                when {
                                    progress.isCompleted -> listOf(colors.gold.copy(alpha = 0.85f), colors.gold.copy(alpha = 0.25f))
                                    progress.doneToday -> listOf(colors.accent.copy(alpha = 0.7f), colors.glassRimBottom)
                                    else -> listOf(colors.glassRimTop, colors.glassRimBottom)
                                }
                            ),
                            shape = cardShape
                        )
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { viewModel.openContextMenu("challenge", item.id) }
                        )
                        .testTag("challenge_card_${item.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Top metadata pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = catColor.copy(alpha = if (colors.isDark) 0.20f else 0.13f),
                                    border = BorderStroke(1.dp, catColor.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = catLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = catColor,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colors.surfaceStrong.copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, colors.line)
                                ) {
                                    Text(
                                        text = freqLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.muted,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                if (progress.currentStreak > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = colors.gold.copy(alpha = 0.15f),
                                        border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.45f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.LocalFireDepartment,
                                                contentDescription = "سلسلة الالتزام",
                                                tint = colors.gold,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            val unit = if (item.frequency == "weekly") "أسبوع" else "يوم"
                                            Text(
                                                text = "${ArabicFormatting.number(progress.currentStreak)} $unit",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = colors.gold
                                            )
                                        }
                                    }
                                }
                            }
                            Row {
                                IconButton(onClick = { viewModel.togglePauseChallenge(item.id) }) {
                                    Icon(
                                        imageVector = if (item.paused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                                        contentDescription = if (item.paused) "استئناف" else "إيقاف مؤقت",
                                        tint = colors.gold
                                    )
                                }
                                IconButton(onClick = { viewModel.openContextMenu("challenge", item.id) }) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = "خيارات التحدي", tint = colors.muted)
                                }
                            }
                        }

                        // Title & progress label
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleLarge, color = colors.ink)
                            Text(
                                text = challengeProgressSummary(item, progress.doneCount, progress.goalCount, progress.todayCount, progress.targetPerPeriod),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (item.paused) colors.gold else colors.muted
                            )
                        }

                        // 7-day mini weekly calendar strip
                        WeeklyDotsStrip(dots = progress.lastSevenDays)

                        WirdProgressMeter(
                            progress = progress.fraction,
                            fillColor = when {
                                progress.isCompleted -> colors.gold
                                progress.doneToday -> colors.accentDeep
                                else -> colors.accent
                            }
                        )

                        // Flexible action buttons
                        ChallengeActionRow(
                            item = item,
                            doneToday = progress.doneToday,
                            todayCount = progress.todayCount,
                            targetPerPeriod = progress.targetPerPeriod,
                            onPrimary = { viewModel.toggleChallengeDoneToday(item.id) },
                            onUndo = { viewModel.undoChallengeToday(item.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ChallengeEditDialog(
            initial = null,
            onSave = { title, duration, frequency, category, targetPerPeriod ->
                viewModel.addOrEditChallenge(
                    title = title,
                    duration = duration,
                    frequency = frequency,
                    category = category,
                    targetPerPeriod = targetPerPeriod
                )
            },
            onDismiss = { showAddDialog = false }
        )
    }

    if (showTemplatesSheet) {
        ChallengeTemplatesSheet(
            existingTitles = challenges.map { it.title }.toSet(),
            onPick = { tpl -> viewModel.addChallengeFromTemplate(tpl) },
            onDismiss = { showTemplatesSheet = false }
        )
    }
}

private fun challengeProgressSummary(
    item: ChallengeItem,
    doneCount: Int,
    goalCount: Int,
    todayCount: Int,
    targetPerPeriod: Int
): String {
    val unit = when (item.frequency) {
        "weekly" -> "أسبوع"
        "count" -> "مرة"
        else -> "يوم"
    }
    return buildString {
        append("${ArabicFormatting.number(doneCount)} من ${ArabicFormatting.number(goalCount)} $unit")
        if (item.frequency == "daily" && targetPerPeriod > 1) {
            append(" · اليوم: ${ArabicFormatting.number(todayCount)}/${ArabicFormatting.number(targetPerPeriod)}")
        } else if (item.frequency == "count" && todayCount > 0) {
            append(" · اليوم: +${ArabicFormatting.number(todayCount)}")
        }
        if (item.paused) append(" · متوقف مؤقتاً")
    }
}

@Composable
private fun WeeklyDotsStrip(dots: List<ChallengeDayDot>) {
    val colors = LocalWirdColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceStrong.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        dots.forEach { dot ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                dot.done -> colors.accentDeep
                                dot.isToday -> colors.gold.copy(alpha = 0.2f)
                                else -> colors.line.copy(alpha = 0.35f)
                            }
                        )
                        .border(
                            width = if (dot.isToday) 1.4.dp else 0.dp,
                            color = if (dot.isToday) colors.gold else Color.Transparent,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (dot.done) {
                        IslamicStarMedallion(size = 10.dp, color = Color(0xFFF6FBFA), filled = true)
                    }
                }
                Text(
                    text = dot.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (dot.isToday) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (dot.isToday) colors.gold else colors.muted
                )
            }
        }
    }
}

@Composable
private fun ChallengeActionRow(
    item: ChallengeItem,
    doneToday: Boolean,
    todayCount: Int,
    targetPerPeriod: Int,
    onPrimary: () -> Unit,
    onUndo: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when {
            item.frequency == "count" -> {
                WirdAccentButton(
                    text = "تسجيل +١",
                    icon = Icons.Outlined.Add,
                    enabled = !item.paused,
                    onClick = onPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("challenge_check_${item.id}")
                )
                if (todayCount > 0) {
                    WirdSoftButton(
                        text = "تراجع",
                        icon = Icons.AutoMirrored.Outlined.Undo,
                        enabled = !item.paused,
                        onClick = onUndo
                    )
                }
            }
            item.frequency == "daily" && targetPerPeriod > 1 && !doneToday -> {
                WirdAccentButton(
                    text = "تسجيل (${ArabicFormatting.number(todayCount)}/${ArabicFormatting.number(targetPerPeriod)})",
                    icon = Icons.Outlined.Add,
                    enabled = !item.paused,
                    onClick = onPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("challenge_check_${item.id}")
                )
                if (todayCount > 0) {
                    WirdSoftButton(
                        text = "تراجع",
                        icon = Icons.AutoMirrored.Outlined.Undo,
                        enabled = !item.paused,
                        onClick = onUndo
                    )
                }
            }
            doneToday -> {
                WirdSoftButton(
                    text = if (item.frequency == "weekly") "أُنجز هذا الأسبوع · تراجع" else "أُنجز اليوم · تراجع",
                    icon = Icons.Outlined.CheckCircle,
                    enabled = !item.paused,
                    onClick = onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("challenge_check_${item.id}")
                )
            }
            else -> {
                WirdAccentButton(
                    text = if (item.frequency == "weekly") "تسجيل إنجاز الأسبوع" else "تسجيل إنجاز اليوم",
                    icon = Icons.Outlined.CheckCircle,
                    enabled = !item.paused,
                    onClick = onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("challenge_check_${item.id}")
                )
            }
        }
    }
}

private fun categoryTint(category: String, accent: Color, gold: Color, isDark: Boolean): Color = when (category) {
    "quran" -> if (isDark) Color(0xFF6AD5B6) else Color(0xFF1A6B52)
    "dhikr" -> accent
    "dua" -> if (isDark) Color(0xFF9AC5F4) else Color(0xFF285F9E)
    "prayer" -> gold
    "charity" -> if (isDark) Color(0xFFF0B27A) else Color(0xFFB35D1E)
    "character" -> if (isDark) Color(0xFFD2B4DE) else Color(0xFF6C3E82)
    else -> accent
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChallengeTemplatesSheet(
    existingTitles: Set<String>,
    onPick: (ChallengeTemplate) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWirdColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(30.dp),
        containerColor = colors.dialogBg,
        contentColor = colors.ink
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("قوالب تحديات إسلامية", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                    Text("اختر قالباً لإضافته مباشرة إلى قائمة تحدياتك", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "إغلاق", tint = colors.muted)
                }
            }
            IslamicDivider()
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(ChallengeLogic.templates, key = { it.id }) { tpl ->
                    val added = tpl.title in existingTitles
                    val catLabel = ChallengeLogic.categoryLabels[tpl.category] ?: "ذكر"
                    val freqLabel = ChallengeLogic.frequencyLabels[tpl.frequency] ?: "يومي"
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = !added) { onPick(tpl) }
                            .testTag("challenge_template_${tpl.id}"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (added) colors.surfaceStrong.copy(alpha = 0.55f) else colors.glassFillTop.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, if (added) colors.gold.copy(alpha = 0.5f) else colors.line)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = tpl.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tpl.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted
                                )
                                Text(
                                    text = "$catLabel · $freqLabel · ${ArabicFormatting.number(tpl.duration)} ${if (tpl.frequency == "weekly") "أسابيع" else "يوم"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.gold
                                )
                            }
                            Text(
                                text = if (added) "مضاف" else "إضافة",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (added) colors.muted else colors.accent,
                                modifier = Modifier.padding(start = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
