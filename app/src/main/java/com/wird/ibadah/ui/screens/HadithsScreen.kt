package com.wird.ibadah.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.model.HadithItem
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSectionHeader
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.AmiriFontFamily
import com.wird.ibadah.ui.theme.LocalWirdColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HadithsScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("الكل") }

    val mergedCategories = remember(state.hadithCatalog, state.appState.hadithsCustom) {
        val map = linkedMapOf<String, MutableList<HadithItem>>()
        state.hadithCatalog.categories.forEach { cat ->
            map.getOrPut(cat.title) { mutableListOf() }.addAll(cat.hadiths)
        }
        state.appState.hadithsCustom.forEach { custom ->
            val target = custom.category.ifBlank { "الأحاديث المضافة" }
            map.getOrPut(target) { mutableListOf() }.add(custom)
        }
        map
    }
    val allFlat = remember(mergedCategories, selectedCategory) {
        if (selectedCategory == "الكل") {
            mergedCategories.entries.flatMap { (cat, list) -> list.map { it to cat } }
        } else {
            mergedCategories[selectedCategory].orEmpty().map { it to selectedCategory }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("hadiths_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        WirdSectionHeader(
            eyebrow = "سنة ومأثور",
            title = "الأحاديث (${ArabicFormatting.number(mergedCategories.values.sumOf { it.size })})"
        ) {
            WirdAccentButton(
                text = "إضافة",
                icon = Icons.Outlined.Add,
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("hadith_add_button")
            )
        }

        WirdGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WirdFilterChip("شبكة", selected = state.hadithLayout == "grid", onClick = { viewModel.setHadithLayout("grid") })
                WirdFilterChip("قائمة", selected = state.hadithLayout == "list", onClick = { viewModel.setHadithLayout("list") })
                WirdFilterChip("بطاقات", selected = state.hadithLayout == "stories", onClick = { viewModel.setHadithLayout("stories") })
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                WirdFilterChip("الكل", selected = selectedCategory == "الكل", onClick = { selectedCategory = "الكل" })
                mergedCategories.keys.forEach { cat ->
                    WirdFilterChip(cat, selected = selectedCategory == cat, onClick = { selectedCategory = cat })
                }
            }
        }

        if (allFlat.isEmpty()) {
            WirdEmptyState(
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                title = "لا توجد أحاديث في هذا القسم",
                subtitle = "اختر تصنيفاً آخر أو أضف حديثاً يدوياً."
            )
        } else {
            when (state.hadithLayout) {
                "grid" -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(240.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(allFlat, key = { idx, pair -> "${pair.first.id}_$idx" }) { idx, (item, cat) ->
                            HadithCard(item = item, categoryTitle = cat, accentVariant = idx % 3, onCopy = {
                                viewModel.copyToClipboard("حديث", "${item.text}\n(${item.narrator})", "تم نسخ الحديث")
                            })
                        }
                    }
                }
                "stories" -> {
                    val pagerState = rememberPagerState(pageCount = { allFlat.size })
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${ArabicFormatting.number(pagerState.currentPage + 1)} / ${ArabicFormatting.number(allFlat.size)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.gold
                        )
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            pageSpacing = 12.dp
                        ) { page ->
                            val (item, cat) = allFlat[page]
                            HadithCard(
                                item = item,
                                categoryTitle = cat,
                                accentVariant = page % 3,
                                modifier = Modifier.fillMaxWidth(),
                                onCopy = {
                                    viewModel.copyToClipboard("حديث", "${item.text}\n(${item.narrator})", "تم نسخ الحديث")
                                }
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(allFlat, key = { idx, pair -> "${pair.first.id}_$idx" }) { idx, (item, cat) ->
                            HadithCard(item = item, categoryTitle = cat, accentVariant = idx % 3, onCopy = {
                                viewModel.copyToClipboard("حديث", "${item.text}\n(${item.narrator})", "تم نسخ الحديث")
                            })
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var text by remember { mutableStateOf("") }
        var narrator by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("الأحاديث المضافة") }
        var sources by remember { mutableStateOf("") }
        var grade by remember { mutableStateOf("صحيح") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        Dialog(onDismissRequest = { showAddDialog = false }) {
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
                    Text("إضافة حديث نبوي", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                    WirdTextField(value = text, onValueChange = { text = it; errorMsg = null }, label = "نص الحديث", singleLine = false, minLines = 3, testTag = "hadith_text_input")
                    WirdTextField(value = narrator, onValueChange = { narrator = it; errorMsg = null }, label = "الراوي")
                    WirdTextField(value = category, onValueChange = { category = it }, label = "التصنيف")
                    WirdTextField(value = sources, onValueChange = { sources = it }, label = "المصادر (سطر لكل مصدر)", singleLine = false, minLines = 2)
                    WirdTextField(value = grade, onValueChange = { grade = it }, label = "الدرجة")
                    errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.danger) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        WirdAccentButton(
                            text = "حفظ الحديث",
                            onClick = {
                                if (text.isBlank()) {
                                    errorMsg = "أدخل نص الحديث أولاً"
                                } else {
                                    val saved = viewModel.addCustomHadith(text, narrator, category, sources, grade)
                                    if (saved) {
                                        showAddDialog = false
                                    } else {
                                        errorMsg = "هذا الحديث موجود مسبقاً أو تعذّر حفظه"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("hadith_save_button")
                        )
                        WirdSoftButton(text = "إلغاء", onClick = { showAddDialog = false })
                    }
                }
            }
        }
    }
}

@Composable
private fun HadithCard(
    item: HadithItem,
    categoryTitle: String,
    accentVariant: Int,
    modifier: Modifier = Modifier,
    onCopy: () -> Unit
) {
    val colors = LocalWirdColors.current
    val borderColor = when (accentVariant) {
        0 -> colors.gold.copy(alpha = 0.55f)
        1 -> colors.accent.copy(alpha = 0.5f)
        else -> colors.line
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, borderColor)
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
                Text(categoryTitle, style = MaterialTheme.typography.labelMedium, color = colors.gold)
                IconButton(onClick = onCopy) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "نسخ الحديث", tint = colors.muted)
                }
            }
            Text(
                text = item.text,
                fontFamily = AmiriFontFamily,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.ink
            )
            if (item.narrator.isNotBlank()) {
                Text("الراوي: ${item.narrator}", style = MaterialTheme.typography.labelMedium, color = colors.accent)
            }
            val sourceText = item.sources.joinToString(" · ") { listOf(it.collection, it.number).filter { s -> s.isNotBlank() }.joinToString(" ") }
            val meta = listOf(sourceText, item.grade).filter { it.isNotBlank() }.joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(meta, style = MaterialTheme.typography.bodySmall, color = colors.muted)
            }
        }
    }
}
