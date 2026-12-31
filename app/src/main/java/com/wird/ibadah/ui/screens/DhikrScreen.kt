package com.wird.ibadah.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.RadioButtonChecked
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
import com.wird.ibadah.R
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.ui.components.DhikrEditDialog
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdProgressMeter
import com.wird.ibadah.ui.components.WirdSectionBanner
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdStatTile
import com.wird.ibadah.ui.theme.LocalWirdColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DhikrScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    var showAddDialog by remember { mutableStateOf(false) }
    val counters = state.appState.dhikrCounters
    val todayTotal = state.appState.dhikrDailyTotals[ArabicFormatting.todayKey()] ?: 0
    val allTotal = counters.sumOf { it.total.coerceAtLeast(0) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dhikr_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionBanner(
                imageRes = R.drawable.section_dhikr_beads,
                eyebrow = "تسبيح وذكر",
                title = "المسبحة اليومية",
                subtitle = "اضغط للتسبيح، واضغط مطوّلاً على أي بطاقة للتذكير أو التصفير أو التعديل.",
                creditLabel = "Wikimedia Commons — Tasbih Beads",
                creditUrl = "https://commons.wikimedia.org/wiki/Category:Prayer_beads",
                trailingAction = {
                    WirdAccentButton(
                        text = "إضافة",
                        icon = Icons.Outlined.Add,
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("dhikr_add_button")
                    )
                }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WirdStatTile(
                    value = ArabicFormatting.number(todayTotal),
                    label = "تسبيحات اليوم",
                    modifier = Modifier.weight(1f)
                )
                WirdStatTile(
                    value = ArabicFormatting.number(allTotal),
                    label = "المجموع التراكمي",
                    highlightGold = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (counters.isEmpty()) {
            item {
                WirdEmptyState(
                    icon = Icons.Outlined.RadioButtonChecked,
                    title = "لا توجد أذكار بعد",
                    subtitle = "أضف أول تسبيح لمتابعة وردك اليومي."
                )
            }
        } else {
            items(counters, key = { it.id }) { counter ->
                val goal = counter.goal.coerceAtLeast(1)
                val done = counter.count >= goal
                val progress = counter.count.toFloat() / goal.toFloat()
                val hasReminder = state.appState.reminders.any { it.kind == "dhikr" && it.itemId == counter.id && it.enabled }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .combinedClickable(
                            onClick = { viewModel.changeDhikrCount(counter.id, +1) },
                            onLongClick = { viewModel.openContextMenu("counter", counter.id) }
                        )
                        .testTag("dhikr_card_${counter.id}"),
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, if (done) colors.gold.copy(alpha = 0.65f) else colors.line)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(counter.name, style = MaterialTheme.typography.titleLarge, color = colors.ink)
                                Text(
                                    text = "الإجمالي: ${ArabicFormatting.number(counter.total)} · الهدف: ${ArabicFormatting.number(goal)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.openReminderDialog("dhikr", counter.id) }) {
                                    Icon(
                                        Icons.Outlined.Notifications,
                                        contentDescription = "تذكير",
                                        tint = if (hasReminder) colors.gold else colors.muted
                                    )
                                }
                                IconButton(onClick = { viewModel.openContextMenu("counter", counter.id) }) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = "خيارات الذكر", tint = colors.muted)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "${ArabicFormatting.number(counter.count)} / ${ArabicFormatting.number(goal)}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = if (done) colors.gold else colors.accent
                            )
                            if (done) {
                                Text("اكتمل الهدف", style = MaterialTheme.typography.labelMedium, color = colors.gold)
                            }
                        }

                        WirdProgressMeter(
                            progress = progress,
                            fillColor = if (done) colors.gold else colors.accentDeep
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WirdAccentButton(
                                text = if (done) "مكتمل" else "+١ تسبيح",
                                enabled = !done,
                                onClick = { viewModel.changeDhikrCount(counter.id, +1) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dhikr_plus_${counter.id}")
                            )
                            WirdSoftButton(
                                text = "تراجع",
                                icon = Icons.AutoMirrored.Outlined.Undo,
                                enabled = counter.count > 0,
                                onClick = { viewModel.changeDhikrCount(counter.id, -1) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        DhikrEditDialog(
            initial = null,
            onSave = { name, goal -> viewModel.addOrEditDhikr(name, goal) },
            onDismiss = { showAddDialog = false }
        )
    }
}
