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
import com.wird.ibadah.domain.ChallengeProgress
import com.wird.ibadah.domain.ChallengeTemplate
import com.wird.ibadah.model.ChallengeItem
import com.wird.ibadah.ui.components.ChallengeEditDialog
import com.wird.ibadah.ui.components.IslamicDivider
import com.wird.ibadah.ui.components.IslamicIcons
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
import com.wird.ibadah.ui.theme.LocalWirdLang
import com.wird.ibadah.ui.theme.isEnglish
import com.wird.ibadah.ui.theme.tr

private enum class ChallengeFilter(val labelAr: String, val labelEn: String) {
    ALL("الكل", "All"),
    DUE_TODAY("المطلوبة اليوم", "Due today"),
    DONE_TODAY("المنجزة اليوم", "Done today"),
    GRACE("أيام عذر", "Rest/Excuse"),
    COMPLETED("مكتملة", "Completed"),
    PAUSED("متوقفة", "Paused");

    fun label(isEn: Boolean): String = if (isEn) labelEn else labelAr
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChallengesScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val lang = LocalWirdLang.current
    val isEn = isEnglish()
    var showAddDialog by remember { mutableStateOf(false) }
    var showTemplatesSheet by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(ChallengeFilter.ALL) }
    val today = ArabicFormatting.todayKey()
    val challenges = state.appState.challenges

    val progressById = remember(challenges, today) {
        challenges.associate { it.id to ChallengeLogic.computeProgress(it, today) }
    }
    val activeChallenges = challenges.filter { !it.paused }
    val dueTodayRemaining = activeChallenges.count {
        val p = progressById[it.id]
        p != null && p.isDueToday && !p.doneToday && !p.graceToday && !p.isCompleted
    }
    val doneTodayCount = activeChallenges.count { progressById[it.id]?.doneToday == true }
    val avgConsistency = remember(activeChallenges, progressById) {
        if (activeChallenges.isEmpty()) 0
        else activeChallenges.map { progressById[it.id]?.consistencyPercent ?: 0 }.average().toInt()
    }

    val filtered = remember(challenges, activeFilter, progressById) {
        val base = when (activeFilter) {
            ChallengeFilter.ALL -> challenges
            ChallengeFilter.DUE_TODAY -> challenges.filter {
                val p = progressById[it.id]
                !it.paused && p != null && p.isDueToday && !p.doneToday && !p.graceToday && !p.isCompleted
            }
            ChallengeFilter.DONE_TODAY -> challenges.filter { !it.paused && progressById[it.id]?.doneToday == true }
            ChallengeFilter.GRACE -> challenges.filter { (progressById[it.id]?.graceToday == true) || it.graceDates.isNotEmpty() }
            ChallengeFilter.COMPLETED -> challenges.filter { progressById[it.id]?.isCompleted == true }
            ChallengeFilter.PAUSED -> challenges.filter { it.paused }
        }
        // Smart realistic ordering: due today first -> rest/grace -> done today -> completed -> paused
        base.sortedBy { item ->
            val p = progressById[item.id]
            when {
                item.paused -> 4
                p?.isCompleted == true -> 3
                p?.doneToday == true -> 2
                p?.graceToday == true || p?.isDueToday == false -> 1
                else -> 0
            }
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
                eyebrow = tr("تدرج واقعي وثبات", "Realistic Consistency"),
                title = tr("التحديات اليومية", "Daily Challenges"),
                subtitle = tr("جدول أيامك بواقعية، واحمِ سلسلتك بأيام الراحة أو العذر، وتابع نسبة التزامك الحقيقية.", "Schedule realistic days, protect your streak with grace days, and track genuine consistency."),
                creditLabel = "Wikimedia Commons — Prayer Rug",
                creditUrl = "https://commons.wikimedia.org/wiki/Category:Prayer_rugs",
                trailingAction = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WirdSoftButton(
                            text = tr("قوالب", "Templates"),
                            icon = IslamicIcons.Sparkles,
                            onClick = { showTemplatesSheet = true },
                            modifier = Modifier.testTag("challenge_templates_button")
                        )
                        WirdAccentButton(
                            text = tr("إضافة", "Add"),
                            icon = IslamicIcons.Plus,
                            onClick = { showAddDialog = true },
                            modifier = Modifier.testTag("challenge_add_button")
                        )
                    }
                }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WirdStatTile(ArabicFormatting.number(dueTodayRemaining, lang), tr("متبقٍ اليوم", "Due today"), Modifier.weight(1f))
                WirdStatTile(ArabicFormatting.number(doneTodayCount, lang), tr("منجزة اليوم", "Done today"), Modifier.weight(1f))
                WirdStatTile("${ArabicFormatting.number(avgConsistency, lang)}%", tr("نسبة الالتزام", "Consistency"), Modifier.weight(1f), highlightGold = true)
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
                        label = filter.label(isEn),
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                WirdEmptyState(
                    icon = IslamicIcons.HilalFlag,
                    title = if (challenges.isEmpty()) tr("لا توجد تحديات حالية", "No challenges yet") else tr("لا توجد تحديات مطابقة", "No matching challenges"),
                    subtitle = if (challenges.isEmpty()) {
                        tr("اختر قالباً إسلامياً واقعياً أو أضف تحدياً مخصصاً لأيام أسبوعك.", "Pick a realistic template or create a custom challenge for your week.")
                    } else {
                        tr("بدّل التصفية لعرض بقية التحديات.", "Switch filters to view your other challenges.")
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                val progress = progressById[item.id] ?: ChallengeLogic.computeProgress(item, today)
                val catLabel = ChallengeLogic.categoryLabel(item.category, lang)
                val schedLabel = if (item.frequency == "daily") {
                    ChallengeLogic.formatScheduledDaysLabel(item.scheduledDays, lang)
                } else {
                    ChallengeLogic.frequencyLabel(item.frequency, lang)
                }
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
                            width = if (progress.doneToday || progress.isCompleted || progress.graceToday) 1.3.dp else 1.dp,
                            brush = Brush.linearGradient(
                                when {
                                    progress.isCompleted -> listOf(colors.gold.copy(alpha = 0.85f), colors.gold.copy(alpha = 0.25f))
                                    progress.doneToday -> listOf(colors.accent.copy(alpha = 0.7f), colors.glassRimBottom)
                                    progress.graceToday -> listOf(colors.gold.copy(alpha = 0.55f), colors.glassRimBottom)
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
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState())
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = catColor.copy(alpha = if (colors.isDark) 0.18f else 0.12f),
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
                                        text = schedLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.muted,
                                        maxLines = 1,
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
                                                IslamicIcons.Flame,
                                                contentDescription = tr("سلسلة الالتزام", "Streak"),
                                                tint = colors.gold,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            val unit = if (item.frequency == "weekly") tr("أسبوع", "wk") else tr("يوم", "d")
                                            Text(
                                                text = "${ArabicFormatting.number(progress.currentStreak, lang)} $unit",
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
                                        imageVector = if (item.paused) IslamicIcons.Play else IslamicIcons.Pause,
                                        contentDescription = if (item.paused) tr("استئناف", "Resume") else tr("إيقاف مؤقت", "Pause"),
                                        tint = colors.gold
                                    )
                                }
                                IconButton(onClick = { viewModel.openContextMenu("challenge", item.id) }) {
                                    Icon(IslamicIcons.MoreVert, contentDescription = tr("خيارات التحدي", "Challenge options"), tint = colors.muted)
                                }
                            }
                        }

                        // Title & realistic summary
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleLarge, color = colors.ink)
                            Text(
                                text = challengeProgressSummary(item, progress, lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = when {
                                    item.paused || progress.graceToday -> colors.gold
                                    !progress.isDueToday && item.frequency == "daily" -> colors.accent
                                    else -> colors.muted
                                }
                            )
                            if (item.note.isNotBlank()) {
                                Text(
                                    text = if (isEn) "Intention / Time: ${item.note}" else "النية / الوقت: ${item.note}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Realistic mini metrics bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniMetricPill(
                                if (isEn) "Consistency ${ArabicFormatting.number(progress.consistencyPercent, lang)}%"
                                else "التزام ${ArabicFormatting.number(progress.consistencyPercent, lang)}%",
                                colors.accent,
                                Modifier.weight(1f)
                            )
                            MiniMetricPill(
                                if (isEn) "Best ${ArabicFormatting.number(progress.bestStreak, lang)}"
                                else "أعلى ${ArabicFormatting.number(progress.bestStreak, lang)}",
                                colors.gold,
                                Modifier.weight(1f)
                            )
                            if (progress.graceCount > 0) {
                                MiniMetricPill(
                                    if (isEn) "Grace ${ArabicFormatting.number(progress.graceCount, lang)}"
                                    else "عذر ${ArabicFormatting.number(progress.graceCount, lang)}",
                                    colors.muted,
                                    Modifier.weight(1f)
                                )
                            } else if (progress.remainingDays != null) {
                                MiniMetricPill(
                                    if (isEn) "Left ${ArabicFormatting.number(progress.remainingDays, lang)}"
                                    else "متبقٍ ${ArabicFormatting.number(progress.remainingDays, lang)}",
                                    colors.muted,
                                    Modifier.weight(1f)
                                )
                            }
                        }

                        // 7-day mini weekly calendar strip with Done / Grace / Rest / Due status
                        WeeklyDotsStrip(dots = progress.lastSevenDays)

                        WirdProgressMeter(
                            progress = progress.fraction,
                            fillColor = when {
                                progress.isCompleted -> colors.gold
                                progress.doneToday -> colors.accentDeep
                                progress.graceToday -> colors.gold
                                else -> colors.accent
                            }
                        )

                        // Flexible action buttons including real-life Grace / Rest day toggle
                        ChallengeActionRow(
                            item = item,
                            progress = progress,
                            onPrimary = { viewModel.toggleChallengeDoneToday(item.id) },
                            onGrace = { viewModel.toggleChallengeGraceToday(item.id) },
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
            onSave = { title, duration, frequency, category, targetPerPeriod, scheduledDays, note ->
                viewModel.addOrEditChallenge(
                    title = title,
                    duration = duration,
                    frequency = frequency,
                    category = category,
                    targetPerPeriod = targetPerPeriod,
                    scheduledDays = scheduledDays,
                    note = note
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

@Composable
private fun MiniMetricPill(text: String, tint: Color, modifier: Modifier = Modifier) {
    val colors = LocalWirdColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceStrong.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, colors.line)
    ) {
        Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
            Text(text = text, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun challengeProgressSummary(
    item: ChallengeItem,
    progress: ChallengeProgress,
    lang: String
): String {
    val isEn = lang == "en"
    val unit = when (item.frequency) {
        "weekly" -> if (isEn) "wk" else "أسبوع"
        else -> if (isEn) "times" else "مرة"
    }
    return buildString {
        if (isEn) {
            append("${ArabicFormatting.number(progress.doneCount, lang)} of ${ArabicFormatting.number(progress.goalCount, lang)} $unit")
            if (item.frequency == "daily" && progress.targetPerPeriod > 1) {
                append(" · Today: ${ArabicFormatting.number(progress.todayCount, lang)}/${ArabicFormatting.number(progress.targetPerPeriod, lang)}")
            } else if (item.frequency == "count" && progress.todayCount > 0) {
                append(" · Today: +${ArabicFormatting.number(progress.todayCount, lang)}")
            }
            when {
                item.paused -> append(" · Paused")
                progress.isCompleted -> append(" · Goal completed")
                progress.graceToday -> append(" · Rest/excuse day (streak safe)")
                item.frequency == "daily" && !progress.isDueToday -> append(" · Not scheduled today")
            }
        } else {
            append("${ArabicFormatting.number(progress.doneCount, lang)} من ${ArabicFormatting.number(progress.goalCount, lang)} $unit")
            if (item.frequency == "daily" && progress.targetPerPeriod > 1) {
                append(" · اليوم: ${ArabicFormatting.number(progress.todayCount, lang)}/${ArabicFormatting.number(progress.targetPerPeriod, lang)}")
            } else if (item.frequency == "count" && progress.todayCount > 0) {
                append(" · اليوم: +${ArabicFormatting.number(progress.todayCount, lang)}")
            }
            when {
                item.paused -> append(" · متوقف مؤقتاً")
                progress.isCompleted -> append(" · اكتمل الهدف بحمد الله")
                progress.graceToday -> append(" · يوم راحة/عذر (السلسلة محفوظة)")
                item.frequency == "daily" && !progress.isDueToday -> append(" · ليس من أيامك المجدولة اليوم")
            }
        }
    }
}

@Composable
private fun WeeklyDotsStrip(dots: List<ChallengeDayDot>) {
    val colors = LocalWirdColors.current
    val lang = LocalWirdLang.current
    val isEn = isEnglish()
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
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                dot.done -> colors.accentDeep
                                dot.isGrace -> colors.gold.copy(alpha = 0.25f)
                                !dot.isScheduled -> Color.Transparent
                                dot.isToday -> colors.gold.copy(alpha = 0.14f)
                                else -> colors.line.copy(alpha = 0.35f)
                            }
                        )
                        .border(
                            width = when {
                                dot.isToday -> 1.5.dp
                                dot.isGrace -> 1.dp
                                !dot.isScheduled -> 1.dp
                                else -> 0.dp
                            },
                            color = when {
                                dot.isToday -> colors.gold
                                dot.isGrace -> colors.gold.copy(alpha = 0.7f)
                                !dot.isScheduled -> colors.line.copy(alpha = 0.5f)
                                else -> Color.Transparent
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        dot.done -> IslamicStarMedallion(size = 11.dp, color = Color(0xFFF6FBFA), filled = true)
                        dot.isGrace -> Text(if (isEn) "R" else "ع", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = colors.gold)
                        !dot.isScheduled -> Text("·", style = MaterialTheme.typography.labelSmall, color = colors.muted.copy(alpha = 0.55f))
                    }
                }
                Text(
                    text = ChallengeLogic.shortDayLabelFromKey(dot.dateKey, lang).ifBlank { dot.label },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (dot.isToday) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = when {
                        dot.isToday -> colors.gold
                        !dot.isScheduled -> colors.muted.copy(alpha = 0.55f)
                        else -> colors.muted
                    }
                )
            }
        }
    }
}

@Composable
private fun ChallengeActionRow(
    item: ChallengeItem,
    progress: ChallengeProgress,
    onPrimary: () -> Unit,
    onGrace: () -> Unit,
    onUndo: () -> Unit
) {
    val lang = LocalWirdLang.current
    val isEn = isEnglish()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        when {
            item.frequency == "count" -> {
                WirdAccentButton(
                    text = tr("تسجيل +١", "Log +1"),
                    icon = IslamicIcons.Plus,
                    enabled = !item.paused,
                    onClick = onPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("challenge_check_${item.id}")
                )
                if (progress.todayCount > 0) {
                    WirdSoftButton(
                        text = tr("تراجع", "Undo"),
                        icon = IslamicIcons.Undo,
                        enabled = !item.paused,
                        onClick = onUndo
                    )
                }
            }
            item.frequency == "daily" && progress.targetPerPeriod > 1 && !progress.doneToday -> {
                WirdAccentButton(
                    text = if (isEn) {
                        "Log (${ArabicFormatting.number(progress.todayCount, lang)}/${ArabicFormatting.number(progress.targetPerPeriod, lang)})"
                    } else {
                        "تسجيل (${ArabicFormatting.number(progress.todayCount, lang)}/${ArabicFormatting.number(progress.targetPerPeriod, lang)})"
                    },
                    icon = IslamicIcons.Plus,
                    enabled = !item.paused,
                    onClick = onPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("challenge_check_${item.id}")
                )
                if (progress.todayCount > 0) {
                    WirdSoftButton(
                        text = tr("تراجع", "Undo"),
                        icon = IslamicIcons.Undo,
                        enabled = !item.paused,
                        onClick = onUndo
                    )
                } else {
                    WirdSoftButton(
                        text = if (progress.graceToday) tr("إلغاء العذر", "Clear rest") else tr("يوم عذر", "Rest day"),
                        enabled = !item.paused,
                        onClick = onGrace,
                        modifier = Modifier.testTag("challenge_grace_${item.id}")
                    )
                }
            }
            progress.doneToday -> {
                WirdSoftButton(
                    text = if (item.frequency == "weekly") {
                        tr("أُنجز هذا الأسبوع · تراجع", "Done this week · Undo")
                    } else {
                        tr("أُنجز اليوم · تراجع", "Done today · Undo")
                    },
                    icon = IslamicIcons.CheckCircle,
                    enabled = !item.paused,
                    onClick = onPrimary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("challenge_check_${item.id}")
                )
            }
            else -> {
                WirdAccentButton(
                    text = if (item.frequency == "weekly") tr("إنجاز الأسبوع", "Complete week") else tr("إنجاز اليوم", "Complete today"),
                    icon = IslamicIcons.CheckCircle,
                    enabled = !item.paused,
                    onClick = onPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("challenge_check_${item.id}")
                )
                if (item.frequency == "daily") {
                    WirdSoftButton(
                        text = if (progress.graceToday) tr("إلغاء العذر", "Clear rest") else tr("راحة/عذر", "Rest/Excuse"),
                        enabled = !item.paused,
                        onClick = onGrace,
                        modifier = Modifier.testTag("challenge_grace_${item.id}")
                    )
                }
            }
        }
    }
}

private fun categoryTint(category: String, accent: Color, gold: Color, isDark: Boolean): Color = when (category) {
    "quran" -> if (isDark) Color(0xFF6AD5B6) else Color(0xFF1A6B52)
    "dhikr" -> accent
    "dua" -> if (isDark) Color(0xFF9AC5F4) else Color(0xFF285F9E)
    "prayer" -> gold
    "fasting" -> if (isDark) Color(0xFF81D4FA) else Color(0xFF0277BD)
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
    val lang = LocalWirdLang.current
    val isEn = isEnglish()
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
                    Text(tr("قوالب تحديات واقعية", "Realistic Challenge Templates"), style = MaterialTheme.typography.titleLarge, color = colors.ink)
                    Text(tr("اختر قالباً مجدولاً يناسب روتينك اليومي", "Pick a scheduled template that fits your routine"), style = MaterialTheme.typography.labelSmall, color = colors.muted)
                }
                IconButton(onClick = onDismiss) {
                    Icon(IslamicIcons.Close, contentDescription = tr("إغلاق", "Close"), tint = colors.muted)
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
                    val added = tpl.title in existingTitles || (tpl.titleEn.isNotBlank() && tpl.titleEn in existingTitles)
                    val catLabel = ChallengeLogic.categoryLabel(tpl.category, lang)
                    val schedLabel = if (tpl.frequency == "daily") {
                        ChallengeLogic.formatScheduledDaysLabel(tpl.scheduledDays, lang)
                    } else {
                        ChallengeLogic.frequencyLabel(tpl.frequency, lang)
                    }
                    val tplTitle = if (isEn && tpl.titleEn.isNotBlank()) tpl.titleEn else tpl.title
                    val tplSub = if (isEn && tpl.subtitleEn.isNotBlank()) tpl.subtitleEn else tpl.subtitle
                    val unitLabel = if (tpl.frequency == "weekly") tr("أسابيع", "weeks") else tr("مرة", "times")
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
                                    text = tplTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.ink,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tplSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted
                                )
                                Text(
                                    text = "$catLabel · $schedLabel · ${ArabicFormatting.number(tpl.duration, lang)} $unitLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.gold
                                )
                            }
                            Text(
                                text = if (added) tr("مضاف", "Added") else tr("إضافة", "Add"),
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
