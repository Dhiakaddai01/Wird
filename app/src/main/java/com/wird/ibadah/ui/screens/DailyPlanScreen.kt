package com.wird.ibadah.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreVert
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.DailyPlanLogic
import com.wird.ibadah.model.DailyTask
import com.wird.ibadah.ui.components.DailyTaskEditDialog
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdProgressMeter
import com.wird.ibadah.ui.components.WirdSectionHeader
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdStatTile
import com.wird.ibadah.ui.theme.LocalWirdColors
import java.time.LocalDate

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun DailyPlanScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val dayKey = state.dailyPlanDate
    val plan = state.appState.dailyPlan
    val tasks = remember(plan, dayKey) { DailyPlanLogic.tasksForDate(plan, dayKey) }
    val summary = remember(plan, dayKey) { DailyPlanLogic.summarizeDailyPlan(plan, dayKey) }
    var showAddDialog by remember { mutableStateOf(false) }
    var detailTask by remember { mutableStateOf<DailyTask?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("daily_plan_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionHeader(
                eyebrow = "ترتيب اليوم",
                title = "خطة يومي"
            ) {
                WirdAccentButton(
                    text = "مهمة جديدة",
                    icon = Icons.Outlined.Add,
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("daily_plan_add_button")
                )
            }
        }

        // Date switcher
        item {
            WirdGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val prev = LocalDate.parse(dayKey).minusDays(1).toString()
                            viewModel.selectDailyPlanDate(prev)
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "اليوم السابق", tint = colors.ink)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(
                            text = ArabicFormatting.formatLocalDateArabic(dayKey),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                        if (dayKey != ArabicFormatting.todayKey()) {
                            WirdSoftButton(
                                text = "العودة إلى اليوم",
                                onClick = { viewModel.selectDailyPlanDate(ArabicFormatting.todayKey()) }
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val next = LocalDate.parse(dayKey).plusDays(1).toString()
                            viewModel.selectDailyPlanDate(next)
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "اليوم التالي", tint = colors.ink)
                    }
                }

                val ratio = if (summary.total > 0) summary.done.toFloat() / summary.total.toFloat() else 0f
                WirdProgressMeter(progress = ratio)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(
                        value = "${ArabicFormatting.number(summary.done)} / ${ArabicFormatting.number(summary.total)}",
                        label = "مكتمل",
                        modifier = Modifier.weight(1f)
                    )
                    WirdStatTile(
                        value = ArabicFormatting.number(summary.partial),
                        label = "جزئي",
                        highlightGold = true,
                        modifier = Modifier.weight(1f)
                    )
                    WirdStatTile(
                        value = ArabicFormatting.number(summary.pending),
                        label = "بانتظار",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (tasks.isEmpty()) {
            item {
                WirdEmptyState(
                    icon = Icons.AutoMirrored.Outlined.ListAlt,
                    title = "لا توجد مهام مجدولة لهذا اليوم",
                    subtitle = "أضف مهمة وحدد فترتها وأيامها المتكررة."
                )
            }
        } else {
            DailyPlanLogic.dailyPeriods.forEach { periodKey ->
                val periodTasks = tasks.filter { it.period == periodKey }
                if (periodTasks.isNotEmpty()) {
                    item(key = "period_$periodKey") {
                        Text(
                            text = DailyPlanLogic.periodLabels[periodKey] ?: periodKey,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.gold
                        )
                    }
                    items(periodTasks.size, key = { idx -> periodTasks[idx].id }) { idx ->
                        val task = periodTasks[idx]
                        val status = DailyPlanLogic.taskStatusForDate(task, plan, dayKey)
                        DailyTaskCard(
                            task = task,
                            status = status,
                            onStatusChange = { next -> viewModel.setDailyTaskStatus(task.id, next) },
                            onOpenDetails = { detailTask = task },
                            onOpenMenu = { viewModel.openContextMenu("daily-plan-task", task.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        DailyTaskEditDialog(
            initial = null,
            onSave = { viewModel.saveDailyTask(it) },
            onDismiss = { showAddDialog = false }
        )
    }

    detailTask?.let { t ->
        Dialog(onDismissRequest = { detailTask = null }) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = colors.dialogBg,
                border = BorderStroke(1.dp, colors.line)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(t.title, style = MaterialTheme.typography.titleLarge, color = colors.ink)
                    Text(
                        text = "${DailyPlanLogic.periodLabels[t.period] ?: t.period} · ${DailyPlanLogic.categoryLabels[t.category] ?: t.category}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.gold
                    )
                    val timeStr = listOf(t.startTime, t.endTime).filter { it.isNotBlank() }.joinToString(" - ")
                    if (timeStr.isNotBlank() || t.whenLabel.isNotBlank()) {
                        Text(
                            text = listOf(timeStr, t.whenLabel).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accent
                        )
                    }
                    if (t.details.isNotBlank()) {
                        Text(t.details, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                    }
                    val daysText = DailyPlanLogic.weekdays.filter { it.first in t.weekdays }.joinToString("، ") { it.second }
                    Text("الأيام: $daysText", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                    WirdSoftButton(text = "إغلاق", onClick = { detailTask = null }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun DailyTaskCard(
    task: DailyTask,
    status: String,
    onStatusChange: (String) -> Unit,
    onOpenDetails: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val colors = LocalWirdColors.current
    val border = when (status) {
        "done", "always" -> colors.accent.copy(alpha = 0.65f)
        "partial" -> colors.gold.copy(alpha = 0.6f)
        "missed" -> colors.danger.copy(alpha = 0.6f)
        else -> colors.line
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onOpenDetails,
                onLongClick = onOpenMenu
            )
            .testTag("daily_task_card_${task.id}"),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(task.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                    val meta = buildString {
                        append(DailyPlanLogic.categoryLabels[task.category] ?: task.category)
                        if (task.startTime.isNotBlank() || task.endTime.isNotBlank()) {
                            append(" · ${listOf(task.startTime, task.endTime).filter { it.isNotBlank() }.joinToString(" - ")}")
                        }
                        if (task.whenLabel.isNotBlank()) append(" · ${task.whenLabel}")
                        if (task.optional) append(" · اختياري")
                    }
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = colors.muted)
                }
                IconButton(onClick = onOpenMenu) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "خيارات المهمة", tint = colors.muted)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("done", "partial", "missed", "always", "pending").forEach { key ->
                    WirdFilterChip(
                        label = DailyPlanLogic.statusLabels[key] ?: key,
                        selected = status == key,
                        onClick = { onStatusChange(key) },
                        testTag = "daily_task_${task.id}_status_$key"
                    )
                }
            }
        }
    }
}
