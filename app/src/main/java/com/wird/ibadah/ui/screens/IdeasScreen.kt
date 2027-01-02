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
import androidx.compose.ui.window.Dialog
import com.wird.ibadah.R
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.ui.components.IslamicIcons
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdSectionBanner
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.LocalWirdColors
import com.wird.ibadah.ui.theme.LocalWirdLang
import com.wird.ibadah.ui.theme.isEnglish
import com.wird.ibadah.ui.theme.tr

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun IdeasScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val lang = LocalWirdLang.current
    val isEn = isEnglish()
    var showAddDialog by remember { mutableStateOf(false) }
    val sortedNotes = remember(state.appState.ideaNotes) {
        state.appState.ideaNotes.sortedWith(compareByDescending<com.wird.ibadah.model.IdeaNote> { it.pinned }.thenByDescending { it.updatedAt })
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ideas_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionBanner(
                imageRes = R.drawable.section_ideas_calligraphy,
                eyebrow = tr("تدوين وملاحظات", "Notes & Thoughts"),
                title = tr("مسودة الأفكار", "Ideas Scratchpad"),
                subtitle = tr("مساحة حرة لالتقاط الأفكار والخواطر وتثبيت ما يهمك منها.", "A calm space to jot down ideas and pin what matters most."),
                creditLabel = "Wikimedia Commons — Arabic Calligraphy",
                creditUrl = "https://commons.wikimedia.org/wiki/Category:Arabic_calligraphy",
                trailingAction = {
                    WirdAccentButton(
                        text = tr("مسودة", "New note"),
                        icon = IslamicIcons.Plus,
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("ideas_add_button")
                    )
                }
            )
        }

        if (sortedNotes.isEmpty()) {
            item {
                WirdEmptyState(
                    icon = IslamicIcons.QalamScroll,
                    title = tr("لا توجد مسودات بعد", "No ideas yet"),
                    subtitle = tr("اضغط على زر مسودة لتدوين أول فكرة.", "Tap New note to capture your first thought.")
                )
            }
        } else {
            items(sortedNotes, key = { it.id }) { note ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { viewModel.openContextMenu("note", note.id) }
                        )
                        .testTag("idea_card_${note.id}"),
                    shape = RoundedCornerShape(22.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, if (note.pinned) colors.gold.copy(alpha = 0.65f) else colors.line)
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
                            Text(
                                text = if (note.pinned) {
                                    if (isEn) "Pinned · ${ArabicFormatting.formatIsoDateShort(note.updatedAt, lang)}"
                                    else "مثبتة · ${ArabicFormatting.formatIsoDateShort(note.updatedAt, lang)}"
                                } else {
                                    ArabicFormatting.formatIsoDateShort(note.updatedAt, lang)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (note.pinned) colors.gold else colors.muted
                            )
                            Row {
                                IconButton(onClick = { viewModel.togglePinNote(note.id) }) {
                                    Icon(
                                        IslamicIcons.Pin,
                                        contentDescription = if (note.pinned) tr("إلغاء التثبيت", "Unpin") else tr("تثبيت", "Pin"),
                                        tint = if (note.pinned) colors.gold else colors.muted
                                    )
                                }
                                IconButton(onClick = { viewModel.openContextMenu("note", note.id) }) {
                                    Icon(IslamicIcons.MoreVert, contentDescription = tr("خيارات المسودة", "Note options"), tint = colors.muted)
                                }
                            }
                        }

                        WirdTextField(
                            value = note.title,
                            onValueChange = { viewModel.updateIdeaNote(note.id, title = it) },
                            label = tr("عنوان الفكرة", "Title")
                        )
                        WirdTextField(
                            value = note.body,
                            onValueChange = { viewModel.updateIdeaNote(note.id, body = it) },
                            label = tr("التفاصيل", "Details"),
                            singleLine = false,
                            minLines = 3
                        )

                        if (note.attachments.isNotEmpty()) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                note.attachments.forEach { att ->
                                    WirdFilterChip(
                                        label = att.name.ifBlank { tr("مرفق", "Attachment") },
                                        selected = false,
                                        onClick = { viewModel.openSharedAttachment(att.id, att.mimeType) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }
        Dialog(onDismissRequest = { showAddDialog = false }) {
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
                    Text(tr("مسودة جديدة", "New Idea"), style = MaterialTheme.typography.titleLarge, color = colors.ink)
                    WirdTextField(value = title, onValueChange = { title = it; errorMsg = null }, label = tr("العنوان", "Title"), testTag = "idea_title_input")
                    WirdTextField(value = body, onValueChange = { body = it }, label = tr("نص الفكرة", "Details"), singleLine = false, minLines = 3, testTag = "idea_body_input")
                    errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.danger) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        WirdAccentButton(
                            text = tr("حفظ", "Save"),
                            onClick = {
                                if (title.isBlank()) {
                                    errorMsg = if (isEn) "Enter a title first" else "أدخل عنواناً للفكرة أولاً"
                                } else if (viewModel.addIdeaNote(title, body)) {
                                    showAddDialog = false
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("idea_save_button")
                        )
                        WirdSoftButton(text = tr("إلغاء", "Cancel"), onClick = { showAddDialog = false })
                    }
                }
            }
        }
    }
}
