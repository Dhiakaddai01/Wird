package com.wird.ibadah.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.NightWorshipLogic
import com.wird.ibadah.model.NightActivity
import com.wird.ibadah.model.NightSession
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSectionHeader
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdStatTile
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.LocalWirdColors
import java.time.Instant

private val prayerCityPresets = listOf(
    Triple("مكة المكرمة", "Mecca", "Saudi Arabia"),
    Triple("المدينة المنورة", "Medina", "Saudi Arabia"),
    Triple("الرياض", "Riyadh", "Saudi Arabia"),
    Triple("القاهرة", "Cairo", "Egypt"),
    Triple("الجزائر", "Algiers", "Algeria"),
    Triple("تندوف", "Tindouf", "Algeria")
)

private fun cityDisplayLabel(city: String): String {
    return prayerCityPresets.firstOrNull { it.second.equals(city.trim(), ignoreCase = true) }?.first
        ?: city.ifBlank { "مكة المكرمة" }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrivateWorshipScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val pw = state.privateWorship
    val prefs = state.appState.preferences
    val cityLabel = cityDisplayLabel(prefs.prayerCity)
    val nowInstant = Instant.ofEpochMilli(pw.nowEpochMillis)
    val sessions = state.appState.nightSessions
    val activeSession = sessions.firstOrNull { it.status == "active" }
    val archivedSessions = sessions.filter { it.status != "active" }

    var shafGoal by remember { mutableStateOf(4) }
    var witrRakahs by remember { mutableStateOf(1) }
    var customActivityName by remember { mutableStateOf("") }
    var archiveExpanded by remember { mutableStateOf(false) }
    var locationEditorExpanded by remember { mutableStateOf(false) }
    var cityInput by remember(prefs.prayerCity) { mutableStateOf(prefs.prayerCity) }
    var countryInput by remember(prefs.prayerCountry) { mutableStateOf(prefs.prayerCountry) }

    LaunchedEffect(Unit) {
        if (pw.nightWindow == null && !pw.loading) {
            viewModel.refreshNightSchedules()
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("private_worship_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionHeader(
                eyebrow = "خلوة الليل · $cityLabel",
                title = "العبادات السرية"
            ) {
                WirdSoftButton(
                    text = "شاشة سوداء",
                    icon = Icons.Outlined.VisibilityOff,
                    onClick = { viewModel.setBlackoutMode(true) },
                    modifier = Modifier.testTag("night_blackout_button")
                )
            }
        }

        // Window / Prayer Schedule Card + City Selector
        item {
            WirdGlassCard(goldBorder = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("نافذة العشاء والفجر · $cityLabel", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                    Row {
                        IconButton(onClick = { locationEditorExpanded = !locationEditorExpanded }) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = "تغيير المدينة", tint = colors.accent)
                        }
                        IconButton(onClick = { viewModel.refreshNightSchedules() }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "تحديث المواقيت", tint = colors.gold)
                        }
                    }
                }

                AnimatedVisibility(visible = locationEditorExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            prayerCityPresets.forEach { (label, city, country) ->
                                WirdFilterChip(
                                    label = label,
                                    selected = prefs.prayerCity.equals(city, ignoreCase = true),
                                    onClick = {
                                        cityInput = city
                                        countryInput = country
                                        viewModel.updatePrayerLocation(city, country)
                                        locationEditorExpanded = false
                                    }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WirdTextField(
                                value = cityInput,
                                onValueChange = { cityInput = it },
                                label = "المدينة (بالإنجليزية)",
                                modifier = Modifier.weight(1f)
                            )
                            WirdTextField(
                                value = countryInput,
                                onValueChange = { countryInput = it },
                                label = "البلد (بالإنجليزية)",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        WirdAccentButton(
                            text = "حفظ المدينة وتحديث المواقيت",
                            onClick = {
                                viewModel.updatePrayerLocation(cityInput, countryInput)
                                locationEditorExpanded = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                when {
                    pw.loading -> {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.padding(4.dp), color = colors.gold)
                            Text("جارٍ تحميل مواقيت $cityLabel...", style = MaterialTheme.typography.bodyMedium, color = colors.muted)
                        }
                    }
                    pw.error.isNotBlank() -> {
                        Text(pw.error, style = MaterialTheme.typography.bodyMedium, color = colors.danger)
                        WirdSoftButton(text = "إعادة المحاولة", onClick = { viewModel.refreshNightSchedules() })
                    }
                    pw.nightWindow != null -> {
                        val win = pw.nightWindow
                        val startInst = runCatching { Instant.parse(win.startAt) }.getOrNull()
                        val fajrInst = runCatching { Instant.parse(win.fajrAt) }.getOrNull()
                        val remainingSecs = when {
                            win.status == "open" && fajrInst != null -> (fajrInst.epochSecond - nowInstant.epochSecond).coerceAtLeast(0L)
                            startInst != null -> (startInst.epochSecond - nowInstant.epochSecond).coerceAtLeast(0L)
                            else -> 0L
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WirdStatTile(
                                value = ArabicFormatting.formatIsoTime(win.startAt),
                                label = "بداية العشاء",
                                modifier = Modifier.weight(1f)
                            )
                            WirdStatTile(
                                value = ArabicFormatting.formatIsoTime(win.fajrAt),
                                label = "أذان الفجر",
                                modifier = Modifier.weight(1f)
                            )
                            WirdStatTile(
                                value = ArabicFormatting.formatClockHms(remainingSecs),
                                label = if (win.status == "open") "المتبقي للفجر" else "حتى العشاء",
                                highlightGold = win.status == "open",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = if (win.status == "open") {
                                "النافذة مفتوحة الآن · ليلة ${ArabicFormatting.formatLocalDateArabic(win.nightDate, includeYear = false)}"
                            } else {
                                "تُفتح الجلسة بعد صلاة العشاء وتُغلق تلقائياً عند أذان الفجر."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (win.status == "open") colors.accent else colors.muted
                        )
                    }
                }
            }
        }

        // Start session or render active session
        if (activeSession == null) {
            val windowOpen = pw.nightWindow?.status == "open"
            item {
                WirdGlassCard(accentBorder = windowOpen) {
                    Text("إعداد جلسة قيام الليل", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                    Text("هدف أزواج الشفع", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(2, 4, 6, 8, 10).forEach { goal ->
                            WirdFilterChip(
                                label = "${ArabicFormatting.number(goal)} أزواج",
                                selected = shafGoal == goal,
                                onClick = { shafGoal = goal }
                            )
                        }
                    }
                    Text("ركعات الوتر", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 3, 5).forEach { r ->
                            WirdFilterChip(
                                label = "${ArabicFormatting.number(r)} ركعة",
                                selected = witrRakahs == r,
                                onClick = { witrRakahs = r }
                            )
                        }
                    }
                    WirdAccentButton(
                        text = "بدء جلسة الليل",
                        icon = Icons.Outlined.DarkMode,
                        enabled = windowOpen,
                        onClick = { viewModel.startNightSession(shafGoal, witrRakahs) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("start_night_session_button")
                    )
                }
            }
        } else {
            item {
                WirdGlassCard(accentBorder = true) {
                    Text(
                        text = "جلسة نشطة · ليلة ${ArabicFormatting.formatLocalDateArabic(activeSession.nightDate, includeYear = false)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.accent
                    )
                    Text(
                        text = "بدأت ${ArabicFormatting.formatIsoTime(activeSession.startedAt)} وتنتهي تلقائياً عند الفجر ${ArabicFormatting.formatIsoTime(activeSession.fajrAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted
                    )
                }
            }

            items(activeSession.activities, key = { it.id }) { activity ->
                NightActivityCard(
                    session = activeSession,
                    activity = activity,
                    nowInstant = nowInstant,
                    viewModel = viewModel
                )
            }

            item {
                WirdGlassCard {
                    Text("إضافة عبادة إضافية للجلسة", style = MaterialTheme.typography.titleSmall, color = colors.ink)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WirdTextField(
                            value = customActivityName,
                            onValueChange = { customActivityName = it },
                            label = "اسم العبادة (مثال: استغفار)",
                            modifier = Modifier.weight(1f)
                        )
                        WirdAccentButton(
                            text = "إضافة",
                            icon = Icons.Outlined.Add,
                            onClick = {
                                if (customActivityName.isNotBlank()) {
                                    viewModel.mutateActiveNightSession { NightWorshipLogic.addCustomActivity(it, customActivityName) }
                                    customActivityName = ""
                                }
                            }
                        )
                    }
                }
            }
        }

        // Archived sessions
        item {
            WirdGlassCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { archiveExpanded = !archiveExpanded }
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سجل الجلسات الليلية (${ArabicFormatting.number(archivedSessions.size)})",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                    Icon(
                        imageVector = if (archiveExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = "سجل الجلسات",
                        tint = colors.muted
                    )
                }
                AnimatedVisibility(visible = archiveExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (archivedSessions.isEmpty()) {
                            Text("لا توجد جلسات مكتملة بعد.", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                        } else {
                            archivedSessions.take(20).forEach { s ->
                                val totalSecs = s.activities.sumOf { it.elapsedSeconds }
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.surfaceStrong,
                                    border = BorderStroke(1.dp, colors.line)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(ArabicFormatting.formatLocalDateArabic(s.nightDate), style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                            Text(
                                                "الوقت المسجل: ${ArabicFormatting.formatDurationMinutes(totalSecs)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.muted
                                            )
                                        }
                                        Text(
                                            text = if (s.endReason == "fajr") "أتمت حتى الفجر" else "مغلقة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.accent
                                        )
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

@Composable
private fun NightActivityCard(
    session: NightSession,
    activity: NightActivity,
    nowInstant: Instant,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val running = activity.timerStartedAt.isNotBlank()
    val elapsed = NightWorshipLogic.activityElapsedSeconds(activity, nowInstant)

    WirdGlassCard(accentBorder = running) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(activity.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                Text(
                    text = "المدة: ${ArabicFormatting.formatClockHms(elapsed)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (running) colors.accent else colors.gold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                WirdSoftButton(
                    text = if (running) "إيقاف" else "بدء المؤقت",
                    icon = if (running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    gold = running,
                    onClick = {
                        viewModel.mutateActiveNightSession { NightWorshipLogic.toggleActivityTimer(it, activity.id) }
                    }
                )
                if (activity.type == "other") {
                    IconButton(onClick = {
                        viewModel.mutateActiveNightSession { NightWorshipLogic.removeCustomActivity(it, activity.id) }
                    }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف النشاط", tint = colors.danger)
                    }
                }
            }
        }

        when (activity.type) {
            "qiyam" -> {
                Text(
                    text = "الشفع: ${ArabicFormatting.number(activity.shafPairsDone)} / ${ArabicFormatting.number(activity.shafPairsGoal)} أزواج · الوتر (${ArabicFormatting.number(activity.witrRakahs)} ركعات): ${if (activity.witrDone) "أُدي" else "لم يُؤدَّ"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdAccentButton(
                        text = "+١ زوج شفع",
                        enabled = !activity.witrDone,
                        onClick = {
                            viewModel.mutateActiveNightSession { NightWorshipLogic.recordShafPair(it, activity.id) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    WirdSoftButton(
                        text = if (activity.witrDone) "تم الوتر" else "تسجيل الوتر",
                        icon = Icons.Outlined.CheckCircle,
                        enabled = !activity.witrDone && activity.shafPairsDone >= 1,
                        gold = true,
                        onClick = {
                            viewModel.mutateActiveNightSession { NightWorshipLogic.recordWitr(it, activity.id) }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            "quran" -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdTextField(
                        value = activity.startPage.toString(),
                        onValueChange = { txt ->
                            val v = txt.filter(Char::isDigit).toIntOrNull() ?: 1
                            viewModel.updateNightActivityFields(activity.id) { it.copy(startPage = v) }
                        },
                        label = "من صفحة",
                        modifier = Modifier.weight(1f)
                    )
                    WirdTextField(
                        value = activity.currentPage.toString(),
                        onValueChange = { txt ->
                            val v = txt.filter(Char::isDigit).toIntOrNull() ?: 1
                            viewModel.updateNightActivityFields(activity.id) { it.copy(currentPage = v) }
                        },
                        label = "الصفحة الحالية",
                        modifier = Modifier.weight(1f)
                    )
                    WirdTextField(
                        value = activity.targetPages.toString(),
                        onValueChange = { txt ->
                            val v = txt.filter(Char::isDigit).toIntOrNull() ?: 1
                            viewModel.updateNightActivityFields(activity.id) { it.copy(targetPages = v) }
                        },
                        label = "الهدف",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            "dua", "dhikr", "other" -> {
                if (activity.type == "dhikr") {
                    WirdTextField(
                        value = activity.dhikrName,
                        onValueChange = { v -> viewModel.updateNightActivityFields(activity.id) { it.copy(dhikrName = v) } },
                        label = "الذكر"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "العدد: ${ArabicFormatting.number(activity.count)} / ${ArabicFormatting.number(activity.targetCount)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WirdAccentButton(
                            text = "+١",
                            onClick = {
                                viewModel.mutateActiveNightSession { NightWorshipLogic.incrementActivityCount(it, activity.id, 1) }
                            }
                        )
                        WirdSoftButton(
                            text = "-١",
                            enabled = activity.count > 0,
                            onClick = {
                                viewModel.mutateActiveNightSession { NightWorshipLogic.incrementActivityCount(it, activity.id, -1) }
                            }
                        )
                    }
                }
            }
        }
    }
}
