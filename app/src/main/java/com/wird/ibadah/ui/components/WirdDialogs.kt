package com.wird.ibadah.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.wird.ibadah.ContextMenuTarget
import com.wird.ibadah.ReminderDialogTarget
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.FeatureFlags
import com.wird.ibadah.domain.AchievementEngine
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.ChallengeLogic
import com.wird.ibadah.domain.DailyPlanLogic
import com.wird.ibadah.model.ChallengeItem
import com.wird.ibadah.model.DailyTask
import com.wird.ibadah.model.DhikrCounter
import com.wird.ibadah.model.DuaItem
import com.wird.ibadah.model.WirdRoute
import com.wird.ibadah.ui.theme.LocalWirdColors
import com.wird.ibadah.ui.theme.LocalWirdLang
import com.wird.ibadah.ui.theme.isEnglish
import com.wird.ibadah.ui.theme.localizedLabel
import com.wird.ibadah.ui.theme.tr
import java.time.Instant
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllSectionsPickerDialog(
    currentRoute: WirdRoute,
    onSelect: (WirdRoute) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWirdColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = colors.dialogBg,
        contentColor = colors.ink
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IslamicStarMedallion(size = 22.dp, color = colors.gold, strokeWidth = 1.4f)
                    Column {
                        Text(tr("أقسام وِرد", "Wird Sections"), style = MaterialTheme.typography.titleLarge, color = colors.ink)
                        Text(
                            text = tr("اختر القسم أو اسحب بين الشاشات الرئيسية", "Choose a section or swipe between main tabs"),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.muted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_sections_picker")
                ) {
                    Icon(IslamicIcons.Close, contentDescription = tr("إغلاق", "Close"), tint = colors.muted)
                }
            }
            IslamicDivider()
            val isEn = isEnglish()
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                contentPadding = PaddingValues(bottom = 26.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(WirdRoute.enabledEntries) { route ->
                    val active = route == currentRoute
                    val routeLabel = route.localizedLabel(isEn)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .liquidSpringPress(0.945f)
                            .testTag("section_picker_${route.id}")
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onSelect(route) },
                        shape = RoundedCornerShape(20.dp),
                        color = if (active) colors.accentSoft else colors.glassFillTop.copy(alpha = 0.88f),
                        border = BorderStroke(
                            1.dp,
                            if (active) colors.gold.copy(alpha = 0.72f) else colors.glassRimTop.copy(alpha = if (colors.isDark) 0.25f else 0.85f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (active) colors.accentDeep
                                        else if (colors.isDark) Color.White.copy(alpha = 0.06f)
                                        else Color(0xFF171C1B).copy(alpha = 0.05f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (active) colors.gold.copy(alpha = 0.72f) else colors.line,
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = glyphIcon(route.glyph, filled = active),
                                    contentDescription = routeLabel,
                                    tint = if (active) Color(0xFFF6FBFA) else colors.ink.copy(alpha = 0.9f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = routeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WirdReminderDialog(
    target: ReminderDialogTarget,
    existingEnabled: Boolean,
    onSave: (title: String, body: String, mode: String, minutes: Int, customTime: String) -> Unit,
    onDisable: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWirdColors.current
    val lang = LocalWirdLang.current
    val isEn = lang == "en"
    var title by remember(target) { mutableStateOf(target.title) }
    var body by remember(target) { mutableStateOf(target.body) }
    var mode by remember { mutableStateOf("minutes") }
    var minutes by remember { mutableStateOf(15) }
    var customTime by remember { mutableStateOf("20:00") }
    var timeError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.dialogBg,
            border = BorderStroke(1.dp, colors.line)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(tr("إعداد التذكير", "Set Reminder"), style = MaterialTheme.typography.titleLarge, color = colors.ink)
                    IconButton(onClick = onDismiss) {
                        Icon(IslamicIcons.Close, contentDescription = tr("إغلاق", "Close"), tint = colors.muted)
                    }
                }
                WirdTextField(value = title, onValueChange = { title = it }, label = tr("عنوان التذكير", "Reminder title"))
                WirdTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = tr("نص الإشعار", "Notification message"),
                    singleLine = false,
                    minLines = 2
                )
                Text(tr("موعد الإرسال", "When to send"), style = MaterialTheme.typography.labelLarge, color = colors.muted)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WirdFilterChip(tr("الآن", "Now"), selected = mode == "now", onClick = { mode = "now" })
                    listOf(5, 15, 30, 60, 180).forEach { m ->
                        val label = when (m) {
                            60 -> tr("ساعة", "1h")
                            180 -> tr("٣ ساعات", "3h")
                            else -> if (isEn) "${ArabicFormatting.number(m, lang)}m" else "${ArabicFormatting.number(m, lang)} د"
                        }
                        WirdFilterChip(
                            label = label,
                            selected = mode == "minutes" && minutes == m,
                            onClick = {
                                mode = "minutes"
                                minutes = m
                            }
                        )
                    }
                    WirdFilterChip(tr("وقت محدد", "Custom time"), selected = mode == "custom", onClick = { mode = "custom" })
                }
                if (mode == "custom") {
                    WirdTextField(
                        value = customTime,
                        onValueChange = {
                            customTime = it
                            timeError = null
                        },
                        label = tr("الساعة (مثال 20:30)", "Time (e.g. 20:30)"),
                        placeholder = "HH:mm"
                    )
                }
                timeError?.let { err ->
                    Text(err, style = MaterialTheme.typography.bodySmall, color = colors.danger)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WirdAccentButton(
                        text = if (mode == "now") tr("إرسال الآن", "Send now") else tr("حفظ التذكير", "Save reminder"),
                        onClick = {
                            if (mode == "custom") {
                                val parts = customTime.trim().split(":")
                                val h = parts.getOrNull(0)?.toIntOrNull()
                                val m = parts.getOrNull(1)?.toIntOrNull()
                                if (parts.size != 2 || h == null || m == null || h !in 0..23 || m !in 0..59) {
                                    timeError = if (isEn) "Enter a valid time like 08:30 or 20:00" else "أدخل الوقت بصيغة صحيحة مثل 08:30 أو 20:00"
                                    return@WirdAccentButton
                                }
                            }
                            onSave(title, body, mode, minutes, customTime.trim())
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_reminder_button")
                    )
                    if (existingEnabled) {
                        WirdSoftButton(
                            text = tr("إيقاف", "Turn off"),
                            onClick = onDisable,
                            danger = true
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WirdContextMenuSheet(
    target: ContextMenuTarget,
    state: WirdUiState,
    viewModel: WirdViewModel,
    onEditDhikr: (DhikrCounter) -> Unit,
    onEditDua: (DuaItem) -> Unit,
    onEditChallenge: (ChallengeItem) -> Unit,
    onEditDailyTask: (DailyTask) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWirdColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.dialogBg,
        contentColor = colors.ink
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when (target.type) {
                "counter" -> {
                    val item = state.appState.dhikrCounters.firstOrNull { it.id == target.itemId }
                    if (item != null) {
                        Text(item.name, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        ContextActionRow(tr("إضافة تذكير", "Add reminder"), "bell") {
                            onDismiss()
                            viewModel.openReminderDialog("dhikr", item.id)
                        }
                        ContextActionRow(tr("تعديل الذكر", "Edit dhikr"), "pencil") {
                            onDismiss()
                            onEditDhikr(item)
                        }
                        ContextActionRow(tr("تصفير العداد", "Reset counter"), "rotate-ccw") {
                            onDismiss()
                            viewModel.resetDhikrCounter(item.id)
                        }
                        ContextActionRow(tr("حذف الذكر", "Delete dhikr"), "trash-2", danger = true) {
                            onDismiss()
                            viewModel.deleteDhikrCounter(item.id)
                        }
                    }
                }
                "dua" -> {
                    val item = state.appState.duaItems.firstOrNull { it.id == target.itemId }
                    if (item != null) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        ContextActionRow(tr("قرأت الدعاء", "Mark as read"), "check-circle") {
                            onDismiss()
                            viewModel.markDuaRead(item.id)
                        }
                        ContextActionRow(
                            if (item.important) tr("إلغاء تتبع الدعاء", "Stop tracking dua") else tr("تمييز كدعاء مهم للتتبع", "Track as important dua"),
                            "star"
                        ) {
                            onDismiss()
                            viewModel.toggleDuaImportant(item.id)
                        }
                        ContextActionRow(tr("إضافة تذكير", "Add reminder"), "bell") {
                            onDismiss()
                            viewModel.openReminderDialog("dua", item.id)
                        }
                        val copiedMsg = tr("تم نسخ الدعاء", "Dua copied")
                        ContextActionRow(tr("نسخ النص", "Copy text"), "copy") {
                            onDismiss()
                            viewModel.copyToClipboard(item.title, "${item.text}\n(${item.source})", copiedMsg)
                        }
                        ContextActionRow(tr("تعديل الدعاء", "Edit dua"), "pencil") {
                            onDismiss()
                            onEditDua(item)
                        }
                        ContextActionRow(tr("حذف الدعاء", "Delete dua"), "trash-2", danger = true) {
                            onDismiss()
                            viewModel.deleteDua(item.id)
                        }
                    }
                }
                "challenge" -> {
                    val item = state.appState.challenges.firstOrNull { it.id == target.itemId }
                    if (item != null) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        ContextActionRow(if (item.paused) tr("استئناف التحدي", "Resume challenge") else tr("إيقاف مؤقت", "Pause"), if (item.paused) "play" else "pause") {
                            onDismiss()
                            viewModel.togglePauseChallenge(item.id)
                        }
                        ContextActionRow(tr("تعديل التحدي", "Edit challenge"), "pencil") {
                            onDismiss()
                            onEditChallenge(item)
                        }
                        ContextActionRow(tr("حذف التحدي", "Delete challenge"), "trash-2", danger = true) {
                            onDismiss()
                            viewModel.deleteChallenge(item.id)
                        }
                    }
                }
                "note" -> {
                    val item = state.appState.ideaNotes.firstOrNull { it.id == target.itemId }
                    if (item != null) {
                        Text(item.title.ifBlank { tr("مسودة", "Draft") }, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        ContextActionRow(if (item.pinned) tr("إلغاء التثبيت", "Unpin") else tr("تثبيت المسودة", "Pin draft"), "pin") {
                            onDismiss()
                            viewModel.togglePinNote(item.id)
                        }
                        val copiedMsg = tr("تم نسخ المسودة", "Draft copied")
                        ContextActionRow(tr("نسخ النص", "Copy text"), "copy") {
                            onDismiss()
                            viewModel.copyToClipboard(item.title, "${item.title}\n${item.body}", copiedMsg)
                        }
                        ContextActionRow(tr("حذف المسودة", "Delete draft"), "trash-2", danger = true) {
                            onDismiss()
                            viewModel.deleteIdeaNote(item.id)
                        }
                    }
                }
                "daily-plan-task" -> if (FeatureFlags.DAILY_PLAN_ENABLED) {
                    val item = state.appState.dailyPlan.tasks.firstOrNull { it.id == target.itemId }
                    if (item != null) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        ContextActionRow(tr("تعديل المهمة", "Edit task"), "pencil") {
                            onDismiss()
                            onEditDailyTask(item)
                        }
                        ContextActionRow(tr("حذف المهمة", "Delete task"), "trash-2", danger = true) {
                            onDismiss()
                            viewModel.deleteDailyTask(item.id)
                        }
                    }
                }
                "badge" -> if (FeatureFlags.ACHIEVEMENTS_ENABLED) {
                    val badge = AchievementEngine.generateAchievements(state.appState).firstOrNull { it.id == target.itemId }
                    if (badge != null) {
                        Text(badge.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        Text(badge.description, style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                        Text(
                            text = if (badge.done) tr("الحالة: مكتمل · الصعوبة: ${badge.difficulty}", "Status: Completed · Difficulty: ${badge.difficulty}")
                            else tr("الحالة: لم يكتمل بعد · الصعوبة: ${badge.difficulty}", "Status: In progress · Difficulty: ${badge.difficulty}"),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (badge.done) colors.accent else colors.gold
                        )
                    }
                }
                "profile" -> {
                    Text(tr("خيارات بطاقة المسلم", "Profile Card Options"), style = MaterialTheme.typography.titleMedium, color = colors.ink)
                    val copiedTitle = tr("بطاقة المسلم", "Profile Card")
                    val copiedMsg = tr("تم نسخ البطاقة", "Card copied")
                    val fallbackText = tr("بطاقة المسلم — وِرد", "Profile Card — Wird")
                    ContextActionRow(tr("نسخ الملخص الشخصي", "Copy summary"), "copy") {
                        onDismiss()
                        val p = state.appState.profile
                        val text = buildString {
                            if (p.name.isNotBlank()) appendLine(p.name)
                            if (p.title.isNotBlank()) appendLine(p.title)
                            if (p.motto.isNotBlank()) appendLine(p.motto)
                        }.ifBlank { fallbackText }
                        viewModel.copyToClipboard(copiedTitle, text, copiedMsg)
                    }
                    ContextActionRow(tr("الذهاب إلى الإعدادات", "Go to Settings"), "settings-2") {
                        onDismiss()
                        viewModel.navigate(WirdRoute.SETTINGS)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ContextActionRow(
    label: String,
    glyph: String,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalWirdColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = glyphIcon(glyph),
            contentDescription = label,
            tint = if (danger) colors.danger else colors.accent,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (danger) colors.danger else colors.ink
        )
    }
}

@Composable
fun DhikrEditDialog(
    initial: DhikrCounter?,
    onSave: (name: String, goal: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWirdColors.current
    val isEn = isEnglish()
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var goalText by remember(initial) { mutableStateOf((initial?.goal ?: 33).toString()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.dialogBg,
            border = BorderStroke(1.dp, colors.line)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(if (initial == null) tr("إضافة ذكر جديد", "New Dhikr") else tr("تعديل الذكر", "Edit Dhikr"), style = MaterialTheme.typography.titleLarge, color = colors.ink)
                WirdTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = tr("نص الذكر", "Dhikr phrase"),
                    testTag = "dhikr_name_input"
                )
                WirdTextField(
                    value = goalText,
                    onValueChange = {
                        goalText = it.filter(Char::isDigit)
                        errorMsg = null
                    },
                    label = tr("الهدف اليومي", "Daily goal"),
                    testTag = "dhikr_goal_input"
                )
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.danger) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    WirdAccentButton(
                        text = tr("حفظ", "Save"),
                        onClick = {
                            val parsedGoal = goalText.toIntOrNull() ?: 0
                            when {
                                name.isBlank() -> errorMsg = if (isEn) "Enter the dhikr phrase first" else "أدخل نص الذكر أولاً"
                                parsedGoal < 1 -> errorMsg = if (isEn) "Enter a goal greater than zero" else "أدخل هدفاً يومياً أكبر من صفر"
                                else -> {
                                    onSave(name.trim(), parsedGoal)
                                    onDismiss()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("dhikr_save_button")
                    )
                    WirdSoftButton(text = tr("إلغاء", "Cancel"), onClick = onDismiss)
                }
            }
        }
    }
}

@Composable
fun DuaEditDialog(
    initial: DuaItem?,
    onSave: (title: String, category: String, text: String, source: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWirdColors.current
    val isEn = isEnglish()
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember(initial) { mutableStateOf(initial?.category ?: if (isEn) "Prophetic Duas" else "أدعية نبوية") }
    var text by remember(initial) { mutableStateOf(initial?.text.orEmpty()) }
    var source by remember(initial) { mutableStateOf(initial?.source ?: if (isEn) "Personal" else "مصدر خاص") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.dialogBg,
            border = BorderStroke(1.dp, colors.line)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(if (initial == null) tr("إضافة دعاء", "Add Dua") else tr("تعديل الدعاء", "Edit Dua"), style = MaterialTheme.typography.titleLarge, color = colors.ink)
                WirdTextField(value = title, onValueChange = { title = it; errorMsg = null }, label = tr("عنوان الدعاء", "Dua title"), testTag = "dua_title_input")
                WirdTextField(value = category, onValueChange = { category = it; errorMsg = null }, label = tr("التصنيف", "Category"), testTag = "dua_category_input")
                WirdTextField(value = text, onValueChange = { text = it; errorMsg = null }, label = tr("نص الدعاء", "Dua text"), singleLine = false, minLines = 3, testTag = "dua_text_input")
                WirdTextField(value = source, onValueChange = { source = it; errorMsg = null }, label = tr("المصدر", "Source"), testTag = "dua_source_input")
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.danger) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    WirdAccentButton(
                        text = tr("حفظ", "Save"),
                        onClick = {
                            if (title.isBlank() || category.isBlank() || text.isBlank() || source.isBlank()) {
                                errorMsg = if (isEn) "Please fill in all fields" else "يرجى إكمال جميع حقول الدعاء"
                            } else {
                                onSave(title.trim(), category.trim(), text.trim(), source.trim())
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("dua_save_button")
                    )
                    WirdSoftButton(text = tr("إلغاء", "Cancel"), onClick = onDismiss)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChallengeEditDialog(
    initial: ChallengeItem?,
    onSave: (
        title: String,
        duration: Int,
        frequency: String,
        category: String,
        targetPerPeriod: Int,
        scheduledDays: List<Int>,
        note: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWirdColors.current
    val lang = LocalWirdLang.current
    val isEn = lang == "en"
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var duration by remember(initial) { mutableStateOf((initial?.duration ?: 30).toString()) }
    var frequency by remember(initial) { mutableStateOf(initial?.frequency?.takeIf { it in ChallengeLogic.frequencyLabels } ?: "daily") }
    var category by remember(initial) { mutableStateOf(initial?.category?.takeIf { it in ChallengeLogic.categoryLabels } ?: "dhikr") }
    var targetText by remember(initial) { mutableStateOf((initial?.targetPerPeriod ?: 1).toString()) }
    var scheduledDays by remember(initial) {
        mutableStateOf((initial?.scheduledDays?.filter { it in 1..7 }?.distinct()?.ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) } ?: listOf(1, 2, 3, 4, 5, 6, 7)).toSet())
    }
    var note by remember(initial) { mutableStateOf(initial?.note.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val durationLabel = when (frequency) {
        "weekly" -> tr("عدد الأسابيع", "Number of weeks")
        "count" -> tr("الهدف الإجمالي بالعدد", "Total count target")
        else -> tr("عدد المرات المستهدفة", "Target days")
    }
    val targetLabel = when (frequency) {
        "weekly" -> tr("مرات الإنجاز أسبوعياً", "Times per week")
        else -> tr("مرات الإنجاز في اليوم", "Times per day")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.dialogBg,
            border = BorderStroke(1.dp, colors.line)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(if (initial == null) tr("إضافة تحدٍ واقعي", "New Challenge") else tr("تعديل التحدي", "Edit Challenge"), style = MaterialTheme.typography.titleLarge, color = colors.ink)
                WirdTextField(value = title, onValueChange = { title = it; errorMsg = null }, label = tr("عنوان التحدي", "Challenge title"), testTag = "challenge_title_input")

                Text(tr("التصنيف", "Category"), style = MaterialTheme.typography.labelLarge, color = colors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChallengeLogic.categoryLabels.keys.forEach { key ->
                        WirdFilterChip(
                            label = ChallengeLogic.categoryLabel(key, lang),
                            selected = category == key,
                            onClick = { category = key }
                        )
                    }
                }

                Text(tr("نوع التحدي", "Frequency"), style = MaterialTheme.typography.labelLarge, color = colors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChallengeLogic.frequencyLabels.keys.forEach { key ->
                        WirdFilterChip(
                            label = ChallengeLogic.frequencyLabel(key, lang),
                            selected = frequency == key,
                            onClick = {
                                frequency = key
                                errorMsg = null
                            }
                        )
                    }
                }

                if (frequency == "daily") {
                    Text(tr("أيام الالتزام الأسبوعية", "Scheduled days"), style = MaterialTheme.typography.labelLarge, color = colors.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        WirdFilterChip(tr("كل يوم", "Every day"), selected = scheduledDays.size == 7, onClick = { scheduledDays = (1..7).toSet() })
                        WirdFilterChip(tr("الاثنين والخميس", "Mon & Thu"), selected = scheduledDays == setOf(1, 4), onClick = { scheduledDays = setOf(1, 4) })
                        WirdFilterChip(tr("الجمعة فقط", "Fridays only"), selected = scheduledDays == setOf(5), onClick = { scheduledDays = setOf(5) })
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChallengeLogic.weekdays(lang).forEach { (dayIso, dayLabel) ->
                            val picked = dayIso in scheduledDays
                            WirdFilterChip(
                                label = dayLabel,
                                selected = picked,
                                onClick = {
                                    scheduledDays = if (picked && scheduledDays.size > 1) scheduledDays - dayIso
                                    else scheduledDays + dayIso
                                }
                            )
                        }
                    }
                }

                WirdTextField(
                    value = duration,
                    onValueChange = { duration = it.filter(Char::isDigit); errorMsg = null },
                    label = durationLabel,
                    testTag = "challenge_duration_input"
                )

                if (frequency != "count") {
                    WirdTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter(Char::isDigit); errorMsg = null },
                        label = targetLabel,
                        testTag = "challenge_target_input"
                    )
                }

                WirdTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = tr("النية أو وقت التنفيذ المفضل (اختياري)", "Intention or preferred time (optional)"),
                    singleLine = false,
                    minLines = 2,
                    testTag = "challenge_note_input"
                )

                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.danger) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    WirdAccentButton(
                        text = tr("حفظ", "Save"),
                        onClick = {
                            val parsedDuration = duration.toIntOrNull() ?: 0
                            val parsedTarget = if (frequency == "count") 1 else (targetText.toIntOrNull() ?: 1)
                            when {
                                title.isBlank() -> errorMsg = if (isEn) "Enter a challenge title first" else "أدخل عنوان التحدي أولاً"
                                parsedDuration < 1 -> errorMsg = if (isEn) "Enter a target greater than zero" else "أدخل هدفاً أو مدة أكبر من صفر"
                                parsedTarget < 1 || parsedTarget > 50 -> errorMsg = if (isEn) "Keep times per period between 1 and 50" else "اجعل مرات الإنجاز بين ١ و ٥٠"
                                else -> {
                                    onSave(
                                        title.trim(),
                                        parsedDuration,
                                        frequency,
                                        category,
                                        parsedTarget,
                                        scheduledDays.toList().sorted(),
                                        note.trim()
                                    )
                                    onDismiss()
                                }
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("challenge_save_button")
                    )
                    WirdSoftButton(text = tr("إلغاء", "Cancel"), onClick = onDismiss)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyTaskEditDialog(
    initial: DailyTask?,
    onSave: (DailyTask) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWirdColors.current
    var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
    var period by remember(initial) { mutableStateOf(initial?.period ?: "morning") }
    var startTime by remember(initial) { mutableStateOf(initial?.startTime.orEmpty()) }
    var endTime by remember(initial) { mutableStateOf(initial?.endTime.orEmpty()) }
    var whenLabel by remember(initial) { mutableStateOf(initial?.whenLabel.orEmpty()) }
    var category by remember(initial) { mutableStateOf(initial?.category ?: "personal") }
    var weekdays by remember(initial) { mutableStateOf(initial?.weekdays ?: listOf(0, 1, 2, 3, 4, 5, 6)) }
    var optional by remember(initial) { mutableStateOf(initial?.optional ?: false) }
    var details by remember(initial) { mutableStateOf(initial?.details.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = colors.dialogBg,
            border = BorderStroke(1.dp, colors.line)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (initial == null) "مهمة يومية جديدة" else "تعديل المهمة", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                WirdTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = "عنوان المهمة",
                    testTag = "daily_task_title_input"
                )
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.danger) }
                Text("الفترة", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DailyPlanLogic.dailyPeriods.forEach { p ->
                        WirdFilterChip(
                            label = DailyPlanLogic.periodLabels[p] ?: p,
                            selected = period == p,
                            onClick = { period = p }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdTextField(value = startTime, onValueChange = { startTime = it }, label = "من (08:00)", modifier = Modifier.weight(1f))
                    WirdTextField(value = endTime, onValueChange = { endTime = it }, label = "إلى (09:00)", modifier = Modifier.weight(1f))
                }
                WirdTextField(value = whenLabel, onValueChange = { whenLabel = it }, label = "الوقت / التوقيت النصي (مثال: بعد الفجر)")
                Text("التصنيف", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DailyPlanLogic.categoryLabels.forEach { (key, label) ->
                        WirdFilterChip(label = label, selected = category == key, onClick = { category = key })
                    }
                }
                Text("أيام الأسبوع", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DailyPlanLogic.weekdays.forEach { (dayIdx, dayLabel) ->
                        val active = dayIdx in weekdays
                        WirdFilterChip(
                            label = dayLabel,
                            selected = active,
                            onClick = {
                                weekdays = if (active) weekdays.filterNot { it == dayIdx } else (weekdays + dayIdx).sorted()
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { optional = !optional }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = optional, onCheckedChange = { optional = it })
                    Text("مهمة اختيارية / مرنة", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                }
                WirdTextField(value = details, onValueChange = { details = it }, label = "تفاصيل إضافية", singleLine = false, minLines = 2)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    WirdAccentButton(
                        text = "حفظ المهمة",
                        onClick = {
                            if (title.isBlank()) {
                                errorMsg = "أدخل عنوان المهمة أولاً"
                            } else {
                                onSave(
                                    DailyTask(
                                        id = initial?.id ?: "task-${UUID.randomUUID().toString().take(8)}",
                                        title = title.trim(),
                                        period = period,
                                        whenLabel = whenLabel.trim(),
                                        startTime = startTime.trim(),
                                        endTime = endTime.trim(),
                                        category = category,
                                        weekdays = weekdays.ifEmpty { listOf(0, 1, 2, 3, 4, 5, 6) },
                                        optional = optional,
                                        details = details.trim(),
                                        createdAt = initial?.createdAt ?: Instant.now().toString(),
                                        alwaysDone = initial?.alwaysDone ?: false,
                                        alwaysDoneSince = initial?.alwaysDoneSince.orEmpty()
                                    )
                                )
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("daily_task_save_button")
                    )
                    WirdSoftButton(text = "إلغاء", onClick = onDismiss)
                }
            }
        }
    }
}
