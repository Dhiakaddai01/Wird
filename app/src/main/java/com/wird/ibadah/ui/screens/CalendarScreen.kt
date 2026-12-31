package com.wird.ibadah.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wird.ibadah.R
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.DailyPlanLogic
import com.wird.ibadah.ui.components.AppointmentEditDialog
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSectionBanner
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.LocalWirdColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val visibleMonth = state.calendarVisibleMonth
    val selectedDate = state.calendarSelectedDate
    val today = ArabicFormatting.todayKey()
    val events = state.appState.calendarEvents
    val selectedDayData = events[selectedDate]

    var showAddAppt by remember { mutableStateOf(false) }

    val firstOfMonth = visibleMonth.atDay(1)
    val startOffset = DailyPlanLogic.jsWeekday(firstOfMonth)
    val daysInMonth = visibleMonth.lengthOfMonth()
    val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7
    val weeks = (0 until totalCells).chunked(7)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("calendar_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionBanner(
                imageRes = R.drawable.section_calendar_mosque,
                eyebrow = "الأيام والمواعيد",
                title = "تقويم الأنشطة",
                subtitle = "سجل أيام نشاطك وأضف مواعيدك مع تذكيرات وملاحظات يومية.",
                creditLabel = "Wikimedia Commons — Mosque Courtyard",
                creditUrl = "https://commons.wikimedia.org/wiki/Category:Mosque_courtyards",
                trailingAction = {
                    WirdAccentButton(
                        text = "موعد",
                        icon = Icons.Outlined.Add,
                        onClick = { showAddAppt = true },
                        modifier = Modifier.testTag("calendar_add_appt_button")
                    )
                }
            )
        }

        // Month Grid Card
        item {
            WirdGlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.shiftCalendarMonth(-1) }) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "الشهر السابق", tint = colors.ink)
                    }
                    Text(
                        text = ArabicFormatting.formatMonthYear(visibleMonth.year, visibleMonth.monthValue),
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.ink
                    )
                    IconButton(onClick = { viewModel.shiftCalendarMonth(1) }) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "الشهر التالي", tint = colors.ink)
                    }
                }

                // Weekday Labels
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("ح", "ن", "ث", "ر", "خ", "ج", "س").forEach { d ->
                        Text(
                            text = d,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.gold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                weeks.forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { cellIndex ->
                            val dayNum = cellIndex - startOffset + 1
                            if (dayNum !in 1..daysInMonth) {
                                Spacer(modifier = Modifier.weight(1f).height(48.dp))
                            } else {
                                val cellKey = visibleMonth.atDay(dayNum).toString()
                                val dayInfo = events[cellKey]
                                val isSelected = cellKey == selectedDate
                                val isToday = cellKey == today
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .combinedClickable(
                                            onClick = { viewModel.selectCalendarDate(cellKey) },
                                            onLongClick = { viewModel.openContextMenu("calendar", cellKey) }
                                        )
                                        .testTag("calendar_day_$cellKey"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) colors.accentSoft else colors.surfaceStrong,
                                    border = BorderStroke(
                                        width = if (isToday) 1.5.dp else 1.dp,
                                        color = when {
                                            isToday -> colors.gold
                                            isSelected -> colors.accent
                                            else -> colors.line
                                        }
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = ArabicFormatting.number(dayNum),
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal
                                            ),
                                            color = if (isSelected) (if (colors.isDark) colors.accent else colors.accentDeep) else colors.ink
                                        )
                                        if (dayInfo?.active == true || !dayInfo?.appointments.isNullOrEmpty()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                if (dayInfo?.active == true) {
                                                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(colors.accent))
                                                }
                                                if (!dayInfo?.appointments.isNullOrEmpty()) {
                                                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(colors.gold))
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

        // Selected Date Panel
        item {
            WirdGlassCard(accentBorder = selectedDayData?.active == true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ArabicFormatting.formatLocalDateArabic(selectedDate),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedDayData?.active == true) {
                        WirdSoftButton(
                            text = "يوم نشط",
                            icon = Icons.Outlined.CheckCircle,
                            onClick = { viewModel.toggleCalendarActive(selectedDate) }
                        )
                    } else {
                        WirdAccentButton(
                            text = "تسجيل نشاط",
                            icon = Icons.Outlined.CheckCircle,
                            onClick = { viewModel.toggleCalendarActive(selectedDate) }
                        )
                    }
                }

                WirdTextField(
                    value = selectedDayData?.note.orEmpty(),
                    onValueChange = { viewModel.updateCalendarNote(selectedDate, it) },
                    label = "ملاحظة هذا اليوم",
                    singleLine = false,
                    minLines = 2
                )
            }
        }

        val appointments = selectedDayData?.appointments.orEmpty()
        if (appointments.isNotEmpty()) {
            item {
                Text("مواعيد اليوم (${ArabicFormatting.number(appointments.size)})", style = MaterialTheme.typography.titleMedium, color = colors.ink)
            }
            items(appointments, key = { it.id }) { appt ->
                val hasReminder = state.appState.reminders.any { it.kind == "calendar" && it.itemId == appt.id && it.enabled }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { viewModel.openContextMenu("calendar-event", appt.id) }
                        ),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.line)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(appt.title.ifBlank { "موعد" }, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                            val sub = listOf(appt.time, appt.category, appt.reason).filter { it.isNotBlank() }.joinToString(" · ")
                            if (sub.isNotBlank()) {
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = colors.muted)
                            }
                        }
                        Row {
                            IconButton(onClick = { viewModel.openReminderDialog("calendar", appt.id) }) {
                                Icon(
                                    Icons.Outlined.Notifications,
                                    contentDescription = "تذكير الموعد",
                                    tint = if (hasReminder) colors.gold else colors.muted
                                )
                            }
                            IconButton(onClick = { viewModel.openContextMenu("calendar-event", appt.id) }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "خيارات الموعد", tint = colors.muted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAppt) {
        AppointmentEditDialog(
            initialDate = selectedDate,
            initial = null,
            onSave = { dk, t, c, tm, r -> viewModel.addOrEditAppointment(dk, t, c, tm, r) },
            onDismiss = { showAddAppt = false }
        )
    }
}
