package com.wird.ibadah.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.DailyPlanLogic
import com.wird.ibadah.domain.DuaTrackingLogic
import com.wird.ibadah.model.WirdRoute
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSectionHeader
import com.wird.ibadah.ui.components.WirdStatTile
import com.wird.ibadah.ui.theme.LocalWirdColors
import java.time.LocalDate

@Composable
fun UsageScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val app = state.appState
    val usage = app.usageRecords
    val todayKey = ArabicFormatting.todayKey()
    val todayUsage = usage.days[todayKey]
    val totalSeconds = usage.days.values.sumOf { it.seconds }
    val todayDhikr = app.dhikrDailyTotals[todayKey] ?: 0
    val totalDhikr = app.dhikrCounters.sumOf { it.total.coerceAtLeast(0) }
    val challengeDays = app.challenges.sumOf { it.dates.size }
    val duaSummary = remember(app.duaItems, app.duaReadings) {
        DuaTrackingLogic.summarizeDuaReadings(app.duaItems, app.duaReadings)
    }
    val planSummary = remember(app.dailyPlan, todayKey) {
        DailyPlanLogic.summarizeDailyPlan(app.dailyPlan, todayKey)
    }
    val planMetrics = remember(app.dailyPlan, todayKey) {
        DailyPlanLogic.achievementMetrics(app.dailyPlan, todayKey)
    }
    val topActions = remember(usage) {
        buildMap<String, Int> {
            usage.days.values.forEach { d ->
                d.actions.forEach { (k, v) -> put(k, (get(k) ?: 0) + v) }
            }
        }.entries.sortedByDescending { it.value }.take(8)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("usage_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionHeader(
                eyebrow = "قراءة يومية",
                title = "إحصاءات الاستخدام"
            )
        }

        // 10 Overview Stats (5 rows of 2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.formatDurationMinutes(totalSeconds), "إجمالي وقت الاستخدام", Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(usage.sessions.size), "جلسات مسجلة", Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.number(usage.days.size), "أيام النشاط", Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(todayUsage?.visits ?: 0), "زيارات اليوم", Modifier.weight(1f), highlightGold = true)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.number(todayDhikr), "تسبيحات اليوم", Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(totalDhikr), "إجمالي التسبيحات", Modifier.weight(1f), highlightGold = true)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.number(duaSummary.totalReads), "قراءات الأدعية", Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(challengeDays), "أيام التحديات", Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile("${ArabicFormatting.number(planSummary.done)}/${ArabicFormatting.number(planSummary.total)}", "خطة يومي اليوم", Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(app.nightSessions.size), "جلسات العبادة الليلية", Modifier.weight(1f))
                }
            }
        }

        // 1. 14-day chart
        item {
            CollapsibleUsageSection(title = "النشاط خلال ١٤ يوماً", defaultExpanded = true) {
                val colors = LocalWirdColors.current
                val last14 = (13 downTo 0).map { offset ->
                    val key = LocalDate.now().minusDays(offset.toLong()).toString()
                    val secs = usage.days[key]?.seconds ?: 0L
                    val dhikr = app.dhikrDailyTotals[key] ?: 0
                    Triple(key, secs, dhikr)
                }
                val maxSecs = (last14.maxOfOrNull { it.second } ?: 1L).coerceAtLeast(60L)
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                ) {
                    val slotW = size.width / last14.size.toFloat()
                    val barW = (slotW * 0.55f).coerceAtLeast(6f)
                    last14.forEachIndexed { idx, (_, secs, _) ->
                        val ratio = (secs.toFloat() / maxSecs.toFloat()).coerceIn(0.04f, 1f)
                        val h = size.height * ratio
                        val left = idx * slotW + (slotW - barW) / 2f
                        drawRoundRect(
                            color = if (secs > 0) colors.accent else colors.line,
                            topLeft = Offset(left, size.height - h),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                    }
                }
                Text(
                    text = "تمثيل بصري لمدة الاستخدام اليومية لآخر أسبوعين (${ArabicFormatting.number(last14.count { it.second > 0 || it.third > 0 })} أيام نشطة)",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }
        }

        // 2. Important Dua tracking
        item {
            CollapsibleUsageSection(title = "تتبع الأدعية المهمة (${ArabicFormatting.number(duaSummary.importantCount)})") {
                val colors = LocalWirdColors.current
                if (duaSummary.tracked.isEmpty()) {
                    Text("لا توجد أدعية محددة كمهمة بعد.", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                } else {
                    duaSummary.tracked.forEach { d ->
                        UsageListRow(
                            title = d.title,
                            value = "حضور ${ArabicFormatting.number(d.presentDays)} · فوات ${ArabicFormatting.number(d.missedDays)}"
                        )
                    }
                }
            }
        }

        // 3. Daily Plan stats
        item {
            CollapsibleUsageSection(title = "إحصاءات خطة يومي") {
                UsageListRow("إجمالي المهام المجدولة", ArabicFormatting.number(app.dailyPlan.tasks.size))
                UsageListRow("الأيام التي تحققت فيها مهام", ArabicFormatting.number(planMetrics.completedDays.size))
                UsageListRow("إجمالي المهام المنجزة", ArabicFormatting.number(planMetrics.completedTasks))
            }
        }

        // 4. Night sessions summary
        item {
            CollapsibleUsageSection(title = "العبادات الليلية (${ArabicFormatting.number(app.nightSessions.size)})") {
                val totalNightSecs = app.nightSessions.flatMap { it.activities }.sumOf { it.elapsedSeconds }
                UsageListRow("المدة الليلية المسجلة", ArabicFormatting.formatDurationMinutes(totalNightSecs))
                val completedFajr = app.nightSessions.count { it.status == "ended" && it.endReason == "fajr" }
                UsageListRow("جلسات أُتمّت حتى الفجر", ArabicFormatting.number(completedFajr))
            }
        }

        // 5. Today visits per section
        item {
            CollapsibleUsageSection(title = "زيارات اليوم حسب الأقسام") {
                val visits = todayUsage?.routeVisits.orEmpty().entries.sortedByDescending { it.value }
                if (visits.isEmpty()) {
                    Text("لا توجد زيارات مسجلة اليوم بعد.", style = MaterialTheme.typography.bodySmall, color = LocalWirdColors.current.muted)
                } else {
                    visits.forEach { (r, count) ->
                        UsageListRow(WirdRoute.fromId(r).label, "${ArabicFormatting.number(count)} زيارة")
                    }
                }
            }
        }

        // 6. Recent sessions
        item {
            CollapsibleUsageSection(title = "سجل الجلسات الأخيرة") {
                usage.sessions.take(10).forEach { s ->
                    UsageListRow(
                        title = ArabicFormatting.formatIsoDateTime(s.startedAt),
                        value = ArabicFormatting.formatDurationMinutes(s.seconds)
                    )
                }
            }
        }

        // 7. Top actions
        item {
            CollapsibleUsageSection(title = "أكثر الأنشطة تنفيذاً") {
                val colors = LocalWirdColors.current
                if (topActions.isEmpty()) {
                    Text("لا توجد أنشطة مسجلة بعد.", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                } else {
                    topActions.forEach { (action, count) ->
                        UsageListRow(action, ArabicFormatting.number(count))
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsibleUsageSection(
    title: String,
    defaultExpanded: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = LocalWirdColors.current
    var expanded by remember { mutableStateOf(defaultExpanded) }
    WirdGlassCard {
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
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
            Icon(
                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = title,
                tint = colors.muted
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun UsageListRow(title: String, value: String) {
    val colors = LocalWirdColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceStrong,
        border = BorderStroke(1.dp, colors.line)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
            Text(value, style = MaterialTheme.typography.labelLarge, color = colors.accent)
        }
    }
}
