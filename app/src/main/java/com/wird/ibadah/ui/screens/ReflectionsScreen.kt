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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PushPin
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wird.ibadah.R
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.ui.components.ReflectionEditDialog
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSectionBanner
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.AmiriFontFamily
import com.wird.ibadah.ui.theme.LocalWirdColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReflectionsScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    var showAddDialog by remember { mutableStateOf(false) }
    val reflections = state.appState.reflections
    val featured = reflections.firstOrNull()
    val archive = reflections.drop(1)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("reflections_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionBanner(
                imageRes = R.drawable.section_reflection_quran,
                eyebrow = "تدبر وخواطر",
                title = "التأملات القرآنية",
                subtitle = "دوّن ما يفتح الله به عليك حول الآيات واحتفظ بأرشيف هادئ لخواطرك.",
                creditLabel = "Wikimedia Commons — Quran Manuscript",
                creditUrl = "https://commons.wikimedia.org/wiki/Category:Quran_manuscripts",
                trailingAction = {
                    WirdAccentButton(
                        text = "إضافة",
                        icon = Icons.Outlined.Add,
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("reflection_add_button")
                    )
                }
            )
        }

        if (featured == null) {
            item {
                WirdEmptyState(
                    icon = Icons.Outlined.AutoAwesome,
                    title = "لا توجد تأملات بعد",
                    subtitle = "أضف آية أو مقطعاَ وتأملك حوله للبدء."
                )
            }
        } else {
            item(key = featured.id) {
                WirdGlassCard(
                    goldBorder = true,
                    modifier = Modifier
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { viewModel.openContextMenu("reflection", featured.id) }
                        )
                        .testTag("featured_reflection_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("المقطع البارز", style = MaterialTheme.typography.labelMedium, color = colors.gold)
                        Row {
                            IconButton(
                                onClick = {
                                    viewModel.copyToClipboard(featured.reference, "${featured.verse}\n${featured.text}", "تم نسخ التأمل")
                                }
                            ) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ التأمل", tint = colors.muted)
                            }
                            IconButton(onClick = { viewModel.openContextMenu("reflection", featured.id) }) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "خيارات التأمل", tint = colors.muted)
                            }
                        }
                    }
                    Text(
                        text = featured.verse,
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.ink
                    )
                    Text(featured.reference, style = MaterialTheme.typography.labelMedium, color = colors.accent)
                    WirdTextField(
                        value = featured.text,
                        onValueChange = { viewModel.updateReflectionText(featured.id, it) },
                        label = "خاطرتك وتأملك",
                        placeholder = "اكتب ما استقر في قلبك حول هذه الآية...",
                        singleLine = false,
                        minLines = 3,
                        testTag = "featured_reflection_note_input"
                    )
                }
            }

            if (archive.isNotEmpty()) {
                item {
                    Text("أرشيف التأملات", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                }
                items(archive, key = { it.id }) { item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .combinedClickable(
                                onClick = { viewModel.featureReflection(item.id) },
                                onLongClick = { viewModel.openContextMenu("reflection", item.id) }
                            )
                            .testTag("reflection_archive_${item.id}"),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.line)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(item.reference, style = MaterialTheme.typography.labelMedium, color = colors.gold)
                                Row {
                                    IconButton(onClick = { viewModel.featureReflection(item.id) }) {
                                        Icon(Icons.Outlined.PushPin, contentDescription = "تثبيت بالأعلى", tint = colors.accent)
                                    }
                                    IconButton(onClick = { viewModel.openContextMenu("reflection", item.id) }) {
                                        Icon(Icons.Outlined.MoreVert, contentDescription = "خيارات", tint = colors.muted)
                                    }
                                }
                            }
                            Text(
                                text = item.verse,
                                fontFamily = AmiriFontFamily,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (item.text.isNotBlank()) {
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.muted,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ReflectionEditDialog(
            initial = null,
            onSave = { verse, ref, text -> viewModel.addOrEditReflection(verse, ref, text) },
            onDismiss = { showAddDialog = false }
        )
    }
}
