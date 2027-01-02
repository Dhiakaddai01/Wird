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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.wird.ibadah.domain.DuaTrackingLogic
import com.wird.ibadah.ui.components.DuaEditDialog
import com.wird.ibadah.ui.components.IslamicIcons
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSectionBanner
import com.wird.ibadah.ui.components.WirdStatTile
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.AmiriFontFamily
import com.wird.ibadah.ui.theme.LocalWirdColors
import com.wird.ibadah.ui.theme.LocalWirdLang
import com.wird.ibadah.ui.theme.isEnglish
import com.wird.ibadah.ui.theme.tr

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun DuaScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val lang = LocalWirdLang.current
    val isEn = isEnglish()
    var showAddDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("all") } // all, fav, important

    val summary = remember(state.appState.duaItems, state.appState.duaReadings) {
        DuaTrackingLogic.summarizeDuaReadings(state.appState.duaItems, state.appState.duaReadings)
    }
    val trackedMap = remember(summary) { summary.tracked.associateBy { it.id } }
    val favIds = remember(state.appState.duaFavorites) { state.appState.duaFavorites.toSet() }
    val normalizedQuery = remember(searchQuery) { ArabicFormatting.stripArabicDiacritics(searchQuery) }

    val filtered = remember(state.appState.duaItems, filterMode, normalizedQuery, favIds) {
        state.appState.duaItems.filter { item ->
            val matchFilter = when (filterMode) {
                "fav" -> item.id in favIds
                "important" -> item.important
                else -> true
            }
            val matchSearch = normalizedQuery.isBlank() ||
                ArabicFormatting.stripArabicDiacritics("${item.title} ${item.category} ${item.text} ${item.source}")
                    .contains(normalizedQuery)
            matchFilter && matchSearch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dua_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionBanner(
                imageRes = R.drawable.section_dua_prayer,
                eyebrow = tr("مناجاة وتضرع", "Supplication & Reflection"),
                title = tr("الأدعية والأوراد", "Duas & Supplications"),
                subtitle = tr("تتبع أدعيتك المهمة وسجل قراءتك اليومية وأضف تذكيرات مخصصة.", "Track your important duas, log daily readings, and set custom reminders."),
                creditLabel = "Wikimedia Commons — Dua Prayer",
                creditUrl = "https://commons.wikimedia.org/wiki/Category:Islamic_prayer",
                trailingAction = {
                    WirdAccentButton(
                        text = tr("إضافة", "Add"),
                        icon = IslamicIcons.Plus,
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("dua_add_button")
                    )
                }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WirdStatTile(
                    value = ArabicFormatting.number(state.appState.duaItems.size, lang),
                    label = tr("إجمالي الأدعية", "Total duas"),
                    modifier = Modifier.weight(1f)
                )
                WirdStatTile(
                    value = ArabicFormatting.number(summary.importantCount, lang),
                    label = tr("أدعية قريبة", "Tracked duas"),
                    highlightGold = true,
                    modifier = Modifier.weight(1f)
                )
                WirdStatTile(
                    value = ArabicFormatting.number(summary.readsToday, lang),
                    label = tr("قراءات اليوم", "Read today"),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            WirdGlassCard {
                WirdTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = tr("بحث في الأدعية", "Search duas"),
                    placeholder = tr("اكتب كلمة من الدعاء أو عنوانه...", "Search by title, text, or source..."),
                    testTag = "dua_search_input"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WirdFilterChip(tr("الكل", "All"), selected = filterMode == "all", onClick = { filterMode = "all" })
                    WirdFilterChip(tr("المفضلة", "Favorites"), selected = filterMode == "fav", onClick = { filterMode = "fav" })
                    WirdFilterChip(tr("الأدعية المتتبعة", "Tracked"), selected = filterMode == "important", onClick = { filterMode = "important" })
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                WirdEmptyState(
                    icon = IslamicIcons.DuaHands,
                    title = tr("لا توجد أدعية مطابقة", "No matching duas"),
                    subtitle = tr("جرّب تغيير البحث أو أضف دعاءً جديداً.", "Try a different search or add a new dua.")
                )
            }
        } else {
            items(filtered, key = { it.id }) { dua ->
                val isFav = dua.id in favIds
                val tracked = trackedMap[dua.id]
                val hasReminder = state.appState.reminders.any { it.kind == "dua" && it.itemId == dua.id && it.enabled }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { viewModel.openContextMenu("dua", dua.id) }
                        )
                        .testTag("dua_card_${dua.id}"),
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, if (dua.important) colors.gold.copy(alpha = 0.6f) else colors.line)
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
                                Text(dua.title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                                Text("${dua.category} · ${dua.source}", style = MaterialTheme.typography.labelSmall, color = colors.gold)
                            }
                            Row {
                                IconButton(onClick = { viewModel.toggleDuaImportant(dua.id) }) {
                                    Icon(
                                        imageVector = if (dua.important) IslamicIcons.StarFilled else IslamicIcons.Star,
                                        contentDescription = tr("تتبع الدعاء", "Track dua"),
                                        tint = if (dua.important) colors.gold else colors.muted
                                    )
                                }
                                IconButton(onClick = { viewModel.toggleDuaFavorite(dua.id) }) {
                                    Icon(
                                        imageVector = if (isFav) IslamicIcons.HeartFilled else IslamicIcons.Heart,
                                        contentDescription = tr("المفضلة", "Favorite"),
                                        tint = if (isFav) colors.danger else colors.muted
                                    )
                                }
                                IconButton(onClick = { viewModel.openContextMenu("dua", dua.id) }) {
                                    Icon(IslamicIcons.MoreVert, contentDescription = tr("خيارات الدعاء", "Dua options"), tint = colors.muted)
                                }
                            }
                        }

                        Text(
                            text = dua.text,
                            fontFamily = AmiriFontFamily,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.ink
                        )

                        if (tracked != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (tracked.readToday) colors.accentSoft else colors.goldSoft,
                                border = BorderStroke(1.dp, colors.line)
                            ) {
                                Text(
                                    text = buildString {
                                        if (isEn) {
                                            append(if (tracked.readToday) "Read today · " else "Not read today · ")
                                            append("Present: ${ArabicFormatting.number(tracked.presentDays, lang)} · ")
                                            append("Missed: ${ArabicFormatting.number(tracked.missedDays, lang)}")
                                            if (tracked.lastReadAt.isNotBlank()) {
                                                append(" · Last read ${ArabicFormatting.formatIsoTime(tracked.lastReadAt, lang)}")
                                            }
                                        } else {
                                            append(if (tracked.readToday) "قُرئ اليوم · " else "لم يُقرأ اليوم · ")
                                            append("حضور: ${ArabicFormatting.number(tracked.presentDays, lang)} · ")
                                            append("فوات: ${ArabicFormatting.number(tracked.missedDays, lang)}")
                                            if (tracked.lastReadAt.isNotBlank()) {
                                                append(" · آخر قراءة ${ArabicFormatting.formatIsoTime(tracked.lastReadAt, lang)}")
                                            }
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (tracked.readToday) (if (colors.isDark) colors.accent else colors.accentDeep) else colors.gold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WirdAccentButton(
                                text = tr("قرأت الدعاء", "Mark as read"),
                                icon = IslamicIcons.CheckCircle,
                                onClick = { viewModel.markDuaRead(dua.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dua_read_${dua.id}")
                            )
                            IconButton(onClick = { viewModel.openReminderDialog("dua", dua.id) }) {
                                Icon(
                                    IslamicIcons.DomeBell,
                                    contentDescription = tr("تذكير الدعاء", "Dua reminder"),
                                    tint = if (hasReminder) colors.gold else colors.muted
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.copyToClipboard(dua.title, "${dua.text}\n(${dua.source})", if (isEn) "Dua copied" else "تم نسخ الدعاء")
                                }
                            ) {
                                Icon(IslamicIcons.Copy, contentDescription = tr("نسخ الدعاء", "Copy dua"), tint = colors.muted)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        DuaEditDialog(
            initial = null,
            onSave = { title, cat, text, source -> viewModel.addOrEditDua(title, cat, text, source) },
            onDismiss = { showAddDialog = false }
        )
    }
}
