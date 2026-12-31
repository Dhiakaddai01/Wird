package com.wird.ibadah.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.model.HadithItem
import com.wird.ibadah.ui.components.IslamicDivider
import com.wird.ibadah.ui.components.IslamicIcons
import com.wird.ibadah.ui.components.IslamicStarMedallion
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSectionHeader
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdStatTile
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.AmiriFontFamily
import com.wird.ibadah.ui.theme.LocalWirdColors
import kotlinx.coroutines.launch

private data class HadithEntry(
    val item: HadithItem,
    val categoryTitle: String,
    val isCustom: Boolean
)

private enum class HadithOriginFilter(val label: String) {
    ALL("الكل"),
    BUNDLED("المأثورة"),
    CUSTOM("المضافة"),
    FAVORITES("المفضلة")
}

private enum class HadithSortMode(val label: String) {
    DEFAULT("الافتراضي"),
    SHORTEST("الأقصر"),
    LONGEST("الأطول"),
    NARRATOR("حسب الراوي")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HadithsScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var showFiltersPanel by remember { mutableStateOf(false) }
    var originFilter by remember { mutableStateOf(HadithOriginFilter.ALL) }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var selectedGrade by remember { mutableStateOf("الكل") }
    var selectedCollection by remember { mutableStateOf("الكل") }
    var selectedNarrator by remember { mutableStateOf("الكل") }
    var sortMode by remember { mutableStateOf(HadithSortMode.DEFAULT) }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingHadith by remember { mutableStateOf<HadithItem?>(null) }
    var detailEntry by remember { mutableStateOf<HadithEntry?>(null) }
    var pendingDelete by remember { mutableStateOf<HadithItem?>(null) }

    val favoriteIds = remember(state.appState.hadithFavorites) {
        state.appState.hadithFavorites.toSet()
    }

    val allEntries = remember(state.hadithCatalog, state.appState.hadithsCustom) {
        val list = mutableListOf<HadithEntry>()
        state.hadithCatalog.categories.forEach { cat ->
            cat.hadiths.forEach { h -> list.add(HadithEntry(h, cat.title, isCustom = false)) }
        }
        state.appState.hadithsCustom.forEach { h ->
            list.add(HadithEntry(h, h.category.ifBlank { "الأحاديث المضافة" }, isCustom = true))
        }
        list
    }

    val availableCategories = remember(allEntries) { allEntries.map { it.categoryTitle }.distinct() }
    val availableGrades = remember(allEntries) { allEntries.mapNotNull { it.item.grade.takeIf { g -> g.isNotBlank() } }.distinct().sorted() }
    val availableCollections = remember(allEntries) {
        allEntries.flatMap { e -> e.item.sources.mapNotNull { s -> s.collection.takeIf { it.isNotBlank() } } }.distinct().sorted()
    }
    val availableNarrators = remember(allEntries) {
        allEntries.mapNotNull { it.item.narrator.takeIf { n -> n.isNotBlank() } }.distinct().sorted()
    }

    val activeFiltersCount = listOf(
        originFilter != HadithOriginFilter.ALL,
        selectedCategory != "الكل",
        selectedGrade != "الكل",
        selectedCollection != "الكل",
        selectedNarrator != "الكل",
        sortMode != HadithSortMode.DEFAULT
    ).count { it }

    val filtered = remember(
        allEntries, favoriteIds, searchQuery,
        originFilter, selectedCategory, selectedGrade,
        selectedCollection, selectedNarrator, sortMode
    ) {
        val q = ArabicFormatting.stripArabicDiacritics(searchQuery.trim().lowercase())
        val base = allEntries.filter { entry ->
            val h = entry.item
            val matchOrigin = when (originFilter) {
                HadithOriginFilter.ALL -> true
                HadithOriginFilter.BUNDLED -> !entry.isCustom
                HadithOriginFilter.CUSTOM -> entry.isCustom
                HadithOriginFilter.FAVORITES -> h.id in favoriteIds
            }
            val matchCat = selectedCategory == "الكل" || entry.categoryTitle == selectedCategory
            val matchGrade = selectedGrade == "الكل" || h.grade == selectedGrade
            val matchColl = selectedCollection == "الكل" || h.sources.any { it.collection == selectedCollection }
            val matchNarr = selectedNarrator == "الكل" || h.narrator == selectedNarrator
            val matchQuery = if (q.isBlank()) true else {
                val src = h.sources.joinToString(" ") { "${it.collection} ${it.number}" }
                val hay = ArabicFormatting.stripArabicDiacritics("${h.text} ${h.narrator} ${entry.categoryTitle} $src ${h.grade}".lowercase())
                q in hay
            }
            matchOrigin && matchCat && matchGrade && matchColl && matchNarr && matchQuery
        }
        when (sortMode) {
            HadithSortMode.DEFAULT -> base
            HadithSortMode.SHORTEST -> base.sortedBy { it.item.text.length }
            HadithSortMode.LONGEST -> base.sortedByDescending { it.item.text.length }
            HadithSortMode.NARRATOR -> base.sortedBy { it.item.narrator }
        }
    }

    fun clearAllFilters() {
        searchQuery = ""
        originFilter = HadithOriginFilter.ALL
        selectedCategory = "الكل"
        selectedGrade = "الكل"
        selectedCollection = "الكل"
        selectedNarrator = "الكل"
        sortMode = HadithSortMode.DEFAULT
    }

    fun formatHadithShareText(entry: HadithEntry): String {
        val h = entry.item
        val src = h.sources.joinToString(" · ") { listOf(it.collection, it.number).filter { s -> s.isNotBlank() }.joinToString(" ") }
        return buildString {
            appendLine(h.text)
            if (h.narrator.isNotBlank()) appendLine("الراوي: ${h.narrator}")
            val meta = listOf(src, h.grade).filter { it.isNotBlank() }.joinToString(" · ")
            if (meta.isNotBlank()) append(meta)
        }.trim()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("hadiths_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        WirdSectionHeader(
            eyebrow = "سنة ومأثور موثق",
            title = "الأحاديث النبوية (${ArabicFormatting.number(allEntries.size)})"
        ) {
            WirdAccentButton(
                text = "إضافة",
                icon = IslamicIcons.Plus,
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("hadith_add_button")
            )
        }

        // Live stats
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WirdStatTile(ArabicFormatting.number(filtered.size), "المعروضة", Modifier.weight(1f))
            WirdStatTile(ArabicFormatting.number(favoriteIds.size), "المفضلة", Modifier.weight(1f), highlightGold = true)
            WirdStatTile(ArabicFormatting.number(state.appState.hadithsCustom.size), "المضافة", Modifier.weight(1f))
        }

        // Search + View Switcher + Filter Toggle
        WirdGlassCard {
            WirdTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = "ابحث في النص، الراوي، المصدر أو الدرجة...",
                testTag = "hadith_search_input"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WirdFilterChip("قائمة", selected = state.hadithLayout == "list", testTag = "hadith_layout_list", onClick = { viewModel.setHadithLayout("list") })
                WirdFilterChip("شبكة", selected = state.hadithLayout == "grid", testTag = "hadith_layout_grid", onClick = { viewModel.setHadithLayout("grid") })
                WirdFilterChip("بطاقات", selected = state.hadithLayout == "stories", testTag = "hadith_layout_stories", onClick = { viewModel.setHadithLayout("stories") })
                val filterLabel = if (activeFiltersCount > 0) "تصفية (${ArabicFormatting.number(activeFiltersCount)})" else "تصفية متقدمة"
                WirdFilterChip(
                    label = filterLabel,
                    selected = showFiltersPanel || activeFiltersCount > 0,
                    testTag = "hadith_toggle_filters",
                    onClick = { showFiltersPanel = !showFiltersPanel }
                )
            }

            // Quick origin row always visible
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HadithOriginFilter.entries.forEach { origin ->
                    WirdFilterChip(
                        label = origin.label,
                        selected = originFilter == origin,
                        testTag = "hadith_origin_${origin.name.lowercase()}",
                        onClick = { originFilter = origin }
                    )
                }
            }

            // Full advanced filter panel
            AnimatedVisibility(visible = showFiltersPanel) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = colors.line)

                    FilterGroupRow("التصنيف", listOf("الكل") + availableCategories, selectedCategory) { selectedCategory = it }
                    if (availableGrades.isNotEmpty()) {
                        FilterGroupRow("الدرجة", listOf("الكل") + availableGrades, selectedGrade) { selectedGrade = it }
                    }
                    if (availableCollections.isNotEmpty()) {
                        FilterGroupRow("المصدر", listOf("الكل") + availableCollections, selectedCollection) { selectedCollection = it }
                    }
                    if (availableNarrators.isNotEmpty()) {
                        FilterGroupRow("الراوي", listOf("الكل") + availableNarrators, selectedNarrator) { selectedNarrator = it }
                    }

                    Text("الترتيب", style = MaterialTheme.typography.labelMedium, color = colors.gold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        HadithSortMode.entries.forEach { mode ->
                            WirdFilterChip(mode.label, selected = sortMode == mode, onClick = { sortMode = mode })
                        }
                    }

                    if (activeFiltersCount > 0 || searchQuery.isNotBlank()) {
                        WirdSoftButton(
                            text = "مسح جميع الفلاتر",
                            icon = IslamicIcons.Close,
                            onClick = { clearAllFilters() },
                            modifier = Modifier.fillMaxWidth().testTag("hadith_clear_filters")
                        )
                    }
                }
            }
        }

        // Content area
        if (filtered.isEmpty()) {
            WirdEmptyState(
                icon = IslamicIcons.MushafStand,
                title = "لا توجد أحاديث مطابقة",
                subtitle = "عدّل خيارات التصفية أو البحث، أو أضف حديثاً جديداً."
            )
            if (activeFiltersCount > 0 || searchQuery.isNotBlank()) {
                WirdSoftButton(
                    text = "إعادة تعيين الفلاتر",
                    onClick = { clearAllFilters() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            when (state.hadithLayout) {
                "grid" -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val cols = if (maxWidth >= 640.dp) GridCells.Adaptive(210.dp) else GridCells.Fixed(2)
                        LazyVerticalGrid(
                            columns = cols,
                            modifier = Modifier.fillMaxSize().testTag("hadith_grid"),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(filtered, key = { idx, e -> "${e.item.id}_$idx" }) { idx, entry ->
                                HadithCard(
                                    entry = entry,
                                    isFavorite = entry.item.id in favoriteIds,
                                    compact = true,
                                    accentVariant = idx % 3,
                                    onOpen = { detailEntry = entry },
                                    onFavorite = { viewModel.toggleHadithFavorite(entry.item.id) },
                                    onCopy = { viewModel.copyToClipboard("حديث نبوي", formatHadithShareText(entry), "تم نسخ الحديث") },
                                    onShare = { viewModel.shareText("حديث نبوي · ${entry.categoryTitle}", formatHadithShareText(entry)) },
                                    onEdit = if (entry.isCustom) ({ editingHadith = entry.item }) else null,
                                    onDelete = if (entry.isCustom) ({ pendingDelete = entry.item }) else null
                                )
                            }
                        }
                    }
                }
                "stories" -> {
                    val pagerState = rememberPagerState(pageCount = { filtered.size })
                    Column(
                        modifier = Modifier.fillMaxSize().testTag("hadith_stories"),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WirdSoftButton(
                                text = "السابق",
                                enabled = pagerState.currentPage > 0,
                                onClick = {
                                    scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) }
                                }
                            )
                            Text(
                                text = "${ArabicFormatting.number(pagerState.currentPage + 1)} / ${ArabicFormatting.number(filtered.size)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.gold
                            )
                            WirdSoftButton(
                                text = "التالي",
                                enabled = pagerState.currentPage < filtered.lastIndex,
                                onClick = {
                                    scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(filtered.lastIndex)) }
                                }
                            )
                        }
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                            pageSpacing = 12.dp
                        ) { page ->
                            val entry = filtered[page]
                            HadithCard(
                                entry = entry,
                                isFavorite = entry.item.id in favoriteIds,
                                compact = false,
                                featured = true,
                                accentVariant = page % 3,
                                onOpen = { detailEntry = entry },
                                onFavorite = { viewModel.toggleHadithFavorite(entry.item.id) },
                                onCopy = { viewModel.copyToClipboard("حديث نبوي", formatHadithShareText(entry), "تم نسخ الحديث") },
                                onShare = { viewModel.shareText("حديث نبوي · ${entry.categoryTitle}", formatHadithShareText(entry)) },
                                onEdit = if (entry.isCustom) ({ editingHadith = entry.item }) else null,
                                onDelete = if (entry.isCustom) ({ pendingDelete = entry.item }) else null
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().testTag("hadith_list"),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(filtered, key = { idx, e -> "${e.item.id}_$idx" }) { idx, entry ->
                            HadithCard(
                                entry = entry,
                                isFavorite = entry.item.id in favoriteIds,
                                compact = false,
                                accentVariant = idx % 3,
                                onOpen = { detailEntry = entry },
                                onFavorite = { viewModel.toggleHadithFavorite(entry.item.id) },
                                onCopy = { viewModel.copyToClipboard("حديث نبوي", formatHadithShareText(entry), "تم نسخ الحديث") },
                                onShare = { viewModel.shareText("حديث نبوي · ${entry.categoryTitle}", formatHadithShareText(entry)) },
                                onEdit = if (entry.isCustom) ({ editingHadith = entry.item }) else null,
                                onDelete = if (entry.isCustom) ({ pendingDelete = entry.item }) else null
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        HadithEditDialog(
            initial = null,
            suggestedCategories = availableCategories,
            suggestedGrades = listOf("متفق عليه", "صحيح", "حسن صحيح", "حسن"),
            onSave = { text, narrator, category, sources, grade ->
                if (viewModel.addCustomHadith(text, narrator, category, sources, grade)) {
                    showAddDialog = false
                    true
                } else false
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingHadith?.let { target ->
        HadithEditDialog(
            initial = target,
            suggestedCategories = availableCategories,
            suggestedGrades = listOf("متفق عليه", "صحيح", "حسن صحيح", "حسن"),
            onSave = { text, narrator, category, sources, grade ->
                if (viewModel.editCustomHadith(target.id, text, narrator, category, sources, grade)) {
                    editingHadith = null
                    true
                } else false
            },
            onDismiss = { editingHadith = null }
        )
    }

    detailEntry?.let { entry ->
        val h = entry.item
        val isFav = h.id in favoriteIds
        val sourceLines = h.sources.joinToString("\n") {
            listOf(it.collection, it.number.takeIf { n -> n.isNotBlank() }?.let { n -> "رقم $n" }.orEmpty())
                .filter { s -> s.isNotBlank() }
                .joinToString(" · ")
        }
        Dialog(onDismissRequest = { detailEntry = null }) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = colors.dialogBg,
                border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.55f))
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IslamicStarMedallion(size = 14.dp, color = colors.gold, filled = true)
                            Text(entry.categoryTitle, style = MaterialTheme.typography.titleSmall, color = colors.gold)
                        }
                        IconButton(onClick = { detailEntry = null }) {
                            Icon(IslamicIcons.Close, contentDescription = "إغلاق", tint = colors.muted)
                        }
                    }
                    Text(
                        text = h.text,
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    IslamicDivider()
                    if (h.narrator.isNotBlank()) {
                        Text("الراوي: ${h.narrator}", style = MaterialTheme.typography.titleSmall, color = if (colors.isDark) colors.accent else colors.accentDeep)
                    }
                    if (h.grade.isNotBlank()) {
                        Text("الدرجة: ${h.grade}", style = MaterialTheme.typography.bodySmall, color = colors.gold)
                    }
                    if (sourceLines.isNotBlank()) {
                        Text(sourceLines, style = MaterialTheme.typography.bodySmall, color = colors.muted)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WirdAccentButton(
                            text = "نسخ",
                            icon = IslamicIcons.Copy,
                            onClick = { viewModel.copyToClipboard("حديث نبوي", formatHadithShareText(entry), "تم نسخ الحديث") },
                            modifier = Modifier.weight(1f)
                        )
                        WirdSoftButton(
                            text = "مشاركة",
                            icon = IslamicIcons.ShareArch,
                            onClick = { viewModel.shareText("حديث نبوي", formatHadithShareText(entry)) }
                        )
                        IconButton(onClick = { viewModel.toggleHadithFavorite(h.id) }) {
                            Icon(
                                imageVector = if (isFav) IslamicIcons.HeartFilled else IslamicIcons.Heart,
                                contentDescription = if (isFav) "إزالة من المفضلة" else "حفظ في المفضلة",
                                tint = if (isFav) colors.danger else colors.muted
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف الحديث المضاف؟") },
            text = { Text("سيتم حذف هذا الحديث من جهازك.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCustomHadith(target.id)
                        pendingDelete = null
                    }
                ) {
                    Text("حذف", color = colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun FilterGroupRow(
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val colors = LocalWirdColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = colors.gold)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { option ->
                WirdFilterChip(
                    label = option,
                    selected = selected == option,
                    onClick = { onSelect(option) }
                )
            }
        }
    }
}

@Composable
private fun HadithCard(
    entry: HadithEntry,
    isFavorite: Boolean,
    compact: Boolean,
    featured: Boolean = false,
    accentVariant: Int,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val colors = LocalWirdColors.current
    val item = entry.item
    val borderColor = when {
        isFavorite -> colors.gold.copy(alpha = 0.65f)
        accentVariant == 0 -> colors.gold.copy(alpha = 0.42f)
        accentVariant == 1 -> colors.accent.copy(alpha = 0.38f)
        else -> colors.line
    }
    val shape = RoundedCornerShape(if (compact) 20.dp else 24.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (compact) Modifier.heightIn(min = 196.dp) else Modifier)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom)))
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onOpen)
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            // Top badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.goldSoft,
                    border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = entry.categoryTitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.gold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (item.grade.isNotBlank() && !compact) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.surfaceStrong.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, colors.line)
                    ) {
                        Text(
                            text = item.grade,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (colors.isDark) colors.accent else colors.accentDeep,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Text(
                text = item.text,
                fontFamily = AmiriFontFamily,
                style = when {
                    featured -> MaterialTheme.typography.headlineMedium
                    compact -> MaterialTheme.typography.bodyLarge
                    else -> MaterialTheme.typography.headlineSmall
                },
                color = colors.ink,
                maxLines = if (compact) 5 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis
            )

            if (item.narrator.isNotBlank()) {
                Text(
                    text = "الراوي: ${item.narrator}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (colors.isDark) colors.accent else colors.accentDeep,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val sourceText = item.sources.joinToString(" · ") {
                listOf(it.collection, it.number).filter { s -> s.isNotBlank() }.joinToString(" ")
            }
            if (sourceText.isNotBlank() && !compact) {
                Text(sourceText, style = MaterialTheme.typography.bodySmall, color = colors.muted)
            }

            // Action buttons (all 48dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row {
                    IconButton(onClick = onFavorite) {
                        Icon(
                            imageVector = if (isFavorite) IslamicIcons.HeartFilled else IslamicIcons.Heart,
                            contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                            tint = if (isFavorite) colors.danger else colors.muted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onCopy) {
                        Icon(IslamicIcons.Copy, contentDescription = "نسخ الحديث", tint = colors.muted, modifier = Modifier.size(20.dp))
                    }
                    if (!compact) {
                        IconButton(onClick = onShare) {
                            Icon(IslamicIcons.ShareArch, contentDescription = "مشاركة الحديث", tint = colors.muted, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                if (onEdit != null && onDelete != null && !compact) {
                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(IslamicIcons.QalamScroll, contentDescription = "تعديل الحديث", tint = colors.gold, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onDelete) {
                            Icon(IslamicIcons.Trash, contentDescription = "حذف الحديث", tint = colors.danger, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HadithEditDialog(
    initial: HadithItem?,
    suggestedCategories: List<String>,
    suggestedGrades: List<String>,
    onSave: (text: String, narrator: String, category: String, sources: String, grade: String) -> Boolean,
    onDismiss: () -> Unit
) {
    val colors = LocalWirdColors.current
    var text by remember(initial) { mutableStateOf(initial?.text.orEmpty()) }
    var narrator by remember(initial) { mutableStateOf(initial?.narrator.orEmpty()) }
    var category by remember(initial) { mutableStateOf(initial?.category?.ifBlank { "الأحاديث المضافة" } ?: "الأحاديث المضافة") }
    var sources by remember(initial) {
        mutableStateOf(
            initial?.sources?.joinToString("\n") {
                listOf(it.collection, it.number).filter { s -> s.isNotBlank() }.joinToString(" - ")
            }.orEmpty()
        )
    }
    var grade by remember(initial) { mutableStateOf(initial?.grade?.ifBlank { "صحيح" } ?: "صحيح") }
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
                Text(if (initial == null) "إضافة حديث نبوي" else "تعديل الحديث", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                WirdTextField(
                    value = text,
                    onValueChange = { text = it; errorMsg = null },
                    label = "نص الحديث",
                    singleLine = false,
                    minLines = 3,
                    testTag = "hadith_text_input"
                )
                WirdTextField(value = narrator, onValueChange = { narrator = it }, label = "الراوي")
                WirdTextField(value = category, onValueChange = { category = it }, label = "التصنيف")
                if (suggestedCategories.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        suggestedCategories.take(6).forEach { cat ->
                            WirdFilterChip(cat, selected = category == cat, onClick = { category = cat })
                        }
                    }
                }
                WirdTextField(value = sources, onValueChange = { sources = it }, label = "المصادر (سطر لكل مصدر، مثل: صحيح البخاري - 1)", singleLine = false, minLines = 2)
                WirdTextField(value = grade, onValueChange = { grade = it }, label = "الدرجة")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    suggestedGrades.forEach { g ->
                        WirdFilterChip(g, selected = grade == g, onClick = { grade = g })
                    }
                }
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.danger) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    WirdAccentButton(
                        text = if (initial == null) "حفظ الحديث" else "تحديث الحديث",
                        onClick = {
                            if (text.isBlank()) {
                                errorMsg = "أدخل نص الحديث أولاً"
                            } else {
                                val ok = onSave(text, narrator, category, sources, grade)
                                if (!ok) errorMsg = "هذا الحديث موجود مسبقاً أو تعذّر حفظه"
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("hadith_save_button")
                    )
                    WirdSoftButton(text = "إلغاء", onClick = onDismiss)
                }
            }
        }
    }
}
