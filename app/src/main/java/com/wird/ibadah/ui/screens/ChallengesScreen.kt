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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.wird.ibadah.R
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.ui.components.ChallengeEditDialog
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdProgressMeter
import com.wird.ibadah.ui.components.WirdSectionBanner
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.theme.LocalWirdColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChallengesScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    var showAddDialog by remember { mutableStateOf(false) }
    val today = ArabicFormatting.todayKey()
    val challenges = state.appState.challenges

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
                subtitle = "التزم بخطوات صغيرة ثابتة كل يوم لبناء عادة روحية راسخة.",
                creditLabel = "Wikimedia Commons — Prayer Rug",
                creditUrl = "https://commons.wikimedia.org/wiki/Category:Prayer_rugs",
                trailingAction = {
                    WirdAccentButton(
                        text = "إضافة",
                        icon = Icons.Outlined.Add,
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("challenge_add_button")
                    )
                }
            )
        }

        if (challenges.isEmpty()) {
            item {
                WirdEmptyState(
                    icon = Icons.Outlined.Flag,
                    title = "لا توجد تحديات حالية",
                    subtitle = "أضف تحدياً لمدة أسبوع أو شهر لتتبع التزامك اليومي."
                )
            }
        } else {
            items(challenges, key = { it.id }) { item ->
                val doneToday = today in item.dates
                val goal = item.duration.coerceAtLeast(1)
                val progress = item.dates.size.toFloat() / goal.toFloat()

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (item.paused) 0.7f else 1f)
                        .clip(RoundedCornerShape(22.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { viewModel.openContextMenu("challenge", item.id) }
                        )
                        .testTag("challenge_card_${item.id}"),
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, if (doneToday) colors.accent.copy(alpha = 0.6f) else colors.line)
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
                                Text(item.title, style = MaterialTheme.typography.titleLarge, color = colors.ink)
                                Text(
                                    text = buildString {
                                        append("${ArabicFormatting.number(item.dates.size)} من ${ArabicFormatting.number(goal)} يوم")
                                        if (item.paused) append(" · متوقف مؤقتاً")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.paused) colors.gold else colors.muted
                                )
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

                        WirdProgressMeter(
                            progress = progress,
                            fillColor = if (doneToday) colors.accentDeep else colors.gold
                        )

                        if (doneToday) {
                            WirdSoftButton(
                                text = "أُنجز اليوم · تراجع",
                                icon = Icons.Outlined.CheckCircle,
                                enabled = !item.paused,
                                onClick = { viewModel.toggleChallengeDoneToday(item.id) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            WirdAccentButton(
                                text = "تسجيل إنجاز اليوم",
                                icon = Icons.Outlined.CheckCircle,
                                enabled = !item.paused,
                                onClick = { viewModel.toggleChallengeDoneToday(item.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("challenge_check_${item.id}")
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ChallengeEditDialog(
            initial = null,
            onSave = { title, duration -> viewModel.addOrEditChallenge(title, duration) },
            onDismiss = { showAddDialog = false }
        )
    }
}
