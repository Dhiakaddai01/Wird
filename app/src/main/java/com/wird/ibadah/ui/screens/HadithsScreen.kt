package com.wird.ibadah.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.wird.ibadah.ui.components.WirdSoftButton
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
    FAVORITES("المفضلة"),
    CUSTOM("المضافة"),
    BUNDLED("المأثورة")
}

private enum class HadithSortMode(val label: String) {
    DEFAULT("الافتراضي"),
    SHORTEST("الأقصر"),
    LONGEST("الأطول"),
    NARRATOR("حسب الراوي")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HadithsScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var showFilterSheet by remember { mutableStateOf(false) }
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
    val availableGrades = remember(allEntries) {
        allEntries.mapNotNull { it.item.grade.takeIf { g -> g.isNotBlank() } }.distinct().sorted()
    }
    val availableCollections = remember(allEntries) {
        allEntries.flatMap { e -> e.item.sources.mapNotNull { s -> s.collection.takeIf { it.isNotBlank() } } }
            .distinct()
            .sorted()
    }
    val availableNarrators = remember(allEntries) {
        allEntries.mapNotNull { it.item.narrator.takeIf { n -> n.isNotBlank() } }.distinct().sorted()
    }

    val advancedFiltersCount = listOf(
        selectedCategory != "الكل",
        selectedGrade != "الكل",
        selectedCollection != "الكل",
        selectedNarrator != "الكل",
        sortMode != HadithSortMode.DEFAULT
    ).count { it }

    val totalActiveFiltersCount = advancedFiltersCount + if (originFilter != HadithOriginFilter.ALL) 1 else 0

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
                val hay = ArabicFormatting.stripArabicDiacritics(
                    "${h.text} ${h.narrator} ${entry.categoryTitle} $src ${h.grade}".lowercase()
                )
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
        val src = h.sources.joinToString(" · ") {
            listOf(it.collection, it.number).filter { s -> s.isNotBlank() }.joinToString(" ")
        }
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
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("hadiths_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Calm, minimal header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "الأحاديث النبوية",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.ink
                )
                val subtitle = if (totalActiveFiltersCount > 0 || searchQuery.isNotBlank()) {
                    "${ArabicFormatting.number(filtered.size)} من أصل ${ArabicFormatting.number(allEntries.size)} حديث"
                } else {
                    "${ArabicFormatting.number(allEntries.size)} حديثاً موثقاً · ${ArabicFormatting.number(favoriteIds.size)} في المفضلة"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
            }

            Surface(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { showAddDialog = true }
                    .testTag("hadith_add_button"),
                shape = CircleShape,
                color = colors.accentSoft,
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.35f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = IslamicIcons.Plus,
                        contentDescription = "إضافة حديث جديد",
                        tint = if (colors.isDark) colors.accent else colors.accentDeep,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // 2. Single sleek search & filter bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "ابحث عن حديث أو راوٍ أو مصدر...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.muted.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    SearchMagnifierIcon(color = colors.muted, modifier = Modifier.size(18.dp))
                },
                trailingIcon = if (searchQuery.isNotBlank()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = IslamicIcons.Close,
                                contentDescription = "مسح البحث",
                                tint = colors.muted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.ink,
                    unfocusedTextColor = colors.ink,
                    focusedContainerColor = colors.glassFillTop.copy(alpha = 0.85f),
                    unfocusedContainerColor = colors.glassFillTop.copy(alpha = 0.65f),
                    focusedBorderColor = colors.accent.copy(alpha = 0.7f),
                    unfocusedBorderColor = colors.line.copy(alpha = 0.7f),
                    cursorColor = colors.accent
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("hadith_search_input")
            )

            Box(modifier = Modifier.size(48.dp)) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .clickable { showFilterSheet = true }
                        .testTag("hadith_toggle_filters"),
                    shape = CircleShape,
                    color = if (advancedFiltersCount > 0) colors.goldSoft else colors.glassFillTop.copy(alpha = 0.75f),
                    border = BorderStroke(
                        1.dp,
                        if (advancedFiltersCount > 0) colors.gold.copy(alpha = 0.6f) else colors.line.copy(alpha = 0.75f)
                    )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        FilterSlidersIcon(
                            color = if (advancedFiltersCount > 0) colors.gold else colors.ink,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (advancedFiltersCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(colors.gold),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = ArabicFormatting.number(advancedFiltersCount),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFF1A1407)
                        )
                    }
                }
            }
        }

        // 3. One quiet horizontal quick-filter strip (zero stacked walls of buttons)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                HadithOriginFilter.ALL,
                HadithOriginFilter.FAVORITES,
                HadithOriginFilter.CUSTOM
            ).forEach { origin ->
                QuietTabPill(
                    label = origin.label,
                    selected = originFilter == origin,
                    onClick = { originFilter = origin },
                    modifier = Modifier.testTag("hadith_origin_${origin.name.lowercase()}")
                )
            }

            if (advancedFiltersCount > 0 || originFilter == HadithOriginFilter.BUNDLED) {
                Surface(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { clearAllFilters() }
                        .testTag("hadith_clear_filters"),
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "مسح التصفية",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.gold
                        )
                        Icon(
                            imageVector = IslamicIcons.Close,
                            contentDescription = "مسح التصفية",
                            tint = colors.gold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        // 4. Serene reading area
        if (filtered.isEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            WirdEmptyState(
                icon = IslamicIcons.MushafStand,
                title = "لا توجد أحاديث مطابقة",
                subtitle = "جرّب تعديل كلمة البحث أو مسح خيارات التصفية."
            )
            if (totalActiveFiltersCount > 0 || searchQuery.isNotBlank()) {
                WirdSoftButton(
                    text = "إعادة ضبط العرض",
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
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("hadith_grid"),
                            contentPadding = PaddingValues(bottom = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(filtered, key = { idx, e -> "${e.item.id}_$idx" }) { _, entry ->
                                SereneHadithCard(
                                    entry = entry,
                                    isFavorite = entry.item.id in favoriteIds,
                                    compact = true,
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
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 16.dp)
                            .testTag("hadith_stories"),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            pageSpacing = 14.dp
                        ) { page ->
                            val entry = filtered[page]
                            SereneHadithCard(
                                entry = entry,
                                isFavorite = entry.item.id in favoriteIds,
                                compact = false,
                                featured = true,
                                onOpen = { detailEntry = entry },
                                onFavorite = { viewModel.toggleHadithFavorite(entry.item.id) },
                                onCopy = { viewModel.copyToClipboard("حديث نبوي", formatHadithShareText(entry), "تم نسخ الحديث") },
                                onShare = { viewModel.shareText("حديث نبوي · ${entry.categoryTitle}", formatHadithShareText(entry)) },
                                onEdit = if (entry.isCustom) ({ editingHadith = entry.item }) else null,
                                onDelete = if (entry.isCustom) ({ pendingDelete = entry.item }) else null
                            )
                        }

                        // Calm pager footer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                enabled = pagerState.currentPage > 0,
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = IslamicIcons.ChevronRight,
                                    contentDescription = "الحديث السابق",
                                    tint = if (pagerState.currentPage > 0) colors.ink else colors.muted.copy(alpha = 0.35f)
                                )
                            }

                            Text(
                                text = "${ArabicFormatting.number(pagerState.currentPage + 1)} / ${ArabicFormatting.number(filtered.size)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.muted
                            )

                            IconButton(
                                enabled = pagerState.currentPage < filtered.lastIndex,
                                onClick = {
                                    scope.launch {
                                        pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(filtered.lastIndex))
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = IslamicIcons.ChevronLeft,
                                    contentDescription = "الحديث التالي",
                                    tint = if (pagerState.currentPage < filtered.lastIndex) colors.ink else colors.muted.copy(alpha = 0.35f)
                                )
                            }
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("hadith_list"),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(filtered, key = { idx, e -> "${e.item.id}_$idx" }) { _, entry ->
                            SereneHadithCard(
                                entry = entry,
                                isFavorite = entry.item.id in favoriteIds,
                                compact = false,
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

    // Serene Modal Bottom Sheet for Layout + All Filters + Sort
    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = colors.dialogBg,
            contentColor = colors.ink,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "العرض والتصفية",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.ink
                    )
                    if (totalActiveFiltersCount > 0 || searchQuery.isNotBlank()) {
                        TextButton(
                            onClick = { clearAllFilters() },
                            modifier = Modifier.testTag("hadith_sheet_clear_filters")
                        ) {
                            Text("مسح الكل", color = colors.gold)
                        }
                    }
                }

                // Layout selector
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("طريقة العرض", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WirdFilterChip(
                            label = "قائمة",
                            selected = state.hadithLayout == "list",
                            testTag = "hadith_layout_list",
                            onClick = { viewModel.setHadithLayout("list") },
                            modifier = Modifier.weight(1f)
                        )
                        WirdFilterChip(
                            label = "شبكة",
                            selected = state.hadithLayout == "grid",
                            testTag = "hadith_layout_grid",
                            onClick = { viewModel.setHadithLayout("grid") },
                            modifier = Modifier.weight(1f)
                        )
                        WirdFilterChip(
                            label = "بطاقات",
                            selected = state.hadithLayout == "stories",
                            testTag = "hadith_layout_stories",
                            onClick = { viewModel.setHadithLayout("stories") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(color = colors.line.copy(alpha = 0.6f))

                // Origin
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("النطاق", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HadithOriginFilter.entries.forEach { origin ->
                            WirdFilterChip(
                                label = origin.label,
                                selected = originFilter == origin,
                                onClick = { originFilter = origin }
                            )
                        }
                    }
                }

                FilterGroupRow("التصنيف", listOf("الكل") + availableCategories, selectedCategory) {
                    selectedCategory = it
                }
                if (availableGrades.isNotEmpty()) {
                    FilterGroupRow("الدرجة", listOf("الكل") + availableGrades, selectedGrade) {
                        selectedGrade = it
                    }
                }
                if (availableCollections.isNotEmpty()) {
                    FilterGroupRow("المصدر", listOf("الكل") + availableCollections, selectedCollection) {
                        selectedCollection = it
                    }
                }
                if (availableNarrators.isNotEmpty()) {
                    FilterGroupRow("الراوي", listOf("الكل") + availableNarrators, selectedNarrator) {
                        selectedNarrator = it
                    }
                }

                // Sort
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("الترتيب", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HadithSortMode.entries.forEach { mode ->
                            WirdFilterChip(
                                label = mode.label,
                                selected = sortMode == mode,
                                onClick = { sortMode = mode }
                            )
                        }
                    }
                }

                WirdAccentButton(
                    text = "عرض ${ArabicFormatting.number(filtered.size)} حديث",
                    onClick = { showFilterSheet = false },
                    modifier = Modifier.fillMaxWidth()
                )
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
                shape = RoundedCornerShape(28.dp),
                color = colors.dialogBg,
                border = BorderStroke(1.dp, colors.line)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IslamicStarMedallion(size = 12.dp, color = colors.gold, filled = true)
                            Text(
                                text = entry.categoryTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.gold
                            )
                        }
                        IconButton(onClick = { detailEntry = null }) {
                            Icon(IslamicIcons.Close, contentDescription = "إغلاق", tint = colors.muted)
                        }
                    }

                    Text(
                        text = h.text,
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.headlineMedium.copy(lineHeight = 40.sp),
                        color = colors.ink
                    )

                    IslamicDivider()

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (h.narrator.isNotBlank()) {
                            Text(
                                text = "الراوي: ${h.narrator}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = if (colors.isDark) colors.accent else colors.accentDeep
                            )
                        }
                        if (h.grade.isNotBlank()) {
                            Text(
                                text = "الدرجة: ${h.grade}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.gold
                            )
                        }
                        if (sourceLines.isNotBlank()) {
                            Text(
                                text = sourceLines,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.muted
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WirdAccentButton(
                            text = "نسخ",
                            icon = IslamicIcons.Copy,
                            onClick = {
                                viewModel.copyToClipboard("حديث نبوي", formatHadithShareText(entry), "تم نسخ الحديث")
                            },
                            modifier = Modifier.weight(1f)
                        )
                        WirdSoftButton(
                            text = "مشاركة",
                            icon = IslamicIcons.ShareArch,
                            onClick = {
                                viewModel.shareText("حديث نبوي", formatHadithShareText(entry))
                            },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.toggleHadithFavorite(h.id) }) {
                            Icon(
                                imageVector = if (isFav) IslamicIcons.HeartFilled else IslamicIcons.Heart,
                                contentDescription = if (isFav) "إزالة من المفضلة" else "حفظ في المفضلة",
                                tint = if (isFav) colors.danger else colors.muted
                            )
                        }
                    }

                    if (entry.isCustom) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WirdSoftButton(
                                text = "تعديل",
                                icon = IslamicIcons.QalamScroll,
                                gold = true,
                                onClick = {
                                    detailEntry = null
                                    editingHadith = h
                                },
                                modifier = Modifier.weight(1f)
                            )
                            WirdSoftButton(
                                text = "حذف",
                                icon = IslamicIcons.Trash,
                                danger = true,
                                onClick = {
                                    detailEntry = null
                                    pendingDelete = h
                                },
                                modifier = Modifier.weight(1f)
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
            text = { Text("سيتم حذف هذا الحديث نهائياً من جهازك.") },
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
private fun QuietTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWirdColors.current
    val bg by animateColorAsState(
        targetValue = if (selected) colors.accentDeep else colors.glassFillTop.copy(alpha = 0.5f),
        animationSpec = tween(200),
        label = "quiet_tab_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Color(0xFFF6FBFA) else colors.muted,
        animationSpec = tween(200),
        label = "quiet_tab_fg"
    )
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(
            1.dp,
            if (selected) Color.Transparent else colors.line.copy(alpha = 0.6f)
        )
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = fg,
                maxLines = 1
            )
        }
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
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = colors.muted)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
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
private fun SereneHadithCard(
    entry: HadithEntry,
    isFavorite: Boolean,
    compact: Boolean,
    featured: Boolean = false,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val colors = LocalWirdColors.current
    val item = entry.item
    var menuExpanded by remember { mutableStateOf(false) }

    val shape = RoundedCornerShape(if (compact) 20.dp else 24.dp)
    val borderColor = if (isFavorite) {
        colors.gold.copy(alpha = 0.45f)
    } else {
        colors.line.copy(alpha = 0.55f)
    }

    val footerMeta = remember(item.narrator, item.grade, item.sources, compact) {
        if (compact) {
            item.narrator.ifBlank { item.grade }
        } else {
            val primarySource = item.sources.firstOrNull()?.let { s ->
                listOf(s.collection, s.number).filter { it.isNotBlank() }.joinToString(" ")
            }.orEmpty()
            listOf(item.narrator, item.grade.ifBlank { primarySource })
                .filter { it.isNotBlank() }
                .joinToString(" · ")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                when {
                    featured -> Modifier.fillMaxSize()
                    compact -> Modifier.heightIn(min = 184.dp)
                    else -> Modifier
                }
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.glassFillTop.copy(alpha = if (colors.isDark) 0.72f else 0.88f),
                        colors.glassFillBottom.copy(alpha = if (colors.isDark) 0.62f else 0.78f)
                    )
                )
            )
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onOpen)
    ) {
        Column(
            modifier = Modifier
                .then(if (featured) Modifier.fillMaxSize().verticalScroll(rememberScrollState()) else Modifier.fillMaxWidth())
                .padding(
                    horizontal = if (compact) 14.dp else 20.dp,
                    vertical = if (compact) 14.dp else 18.dp
                ),
            verticalArrangement = if (featured) Arrangement.SpaceBetween else Arrangement.spacedBy(12.dp)
        ) {
            // Subtle eyebrow line — no noisy bordered pill badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.categoryTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.gold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (entry.isCustom && !compact) {
                    Text(
                        text = "مضاف",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (colors.isDark) colors.accent else colors.accentDeep
                    )
                }
            }

            // Editorial Amiri Hadith text
            Text(
                text = item.text,
                fontFamily = AmiriFontFamily,
                style = when {
                    featured -> MaterialTheme.typography.headlineMedium.copy(
                        lineHeight = 44.sp,
                        textAlign = TextAlign.Center
                    )
                    compact -> MaterialTheme.typography.bodyLarge.copy(lineHeight = 25.sp)
                    else -> MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Normal,
                        lineHeight = 33.sp
                    )
                },
                color = colors.ink,
                maxLines = if (compact) 5 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
                modifier = if (featured) {
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp)
                } else {
                    Modifier.fillMaxWidth()
                }
            )

            // Calm single-line footer: narrator/grade + at most 2 quiet icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = footerMeta,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onFavorite) {
                        Icon(
                            imageVector = if (isFavorite) IslamicIcons.HeartFilled else IslamicIcons.Heart,
                            contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
                            tint = if (isFavorite) colors.danger else colors.muted.copy(alpha = 0.8f),
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    if (!compact) {
                        Box {
                            IconButton(onClick = { menuExpanded = true }) {
                                Icon(
                                    imageVector = IslamicIcons.MoreVert,
                                    contentDescription = "خيارات الحديث",
                                    tint = colors.muted.copy(alpha = 0.8f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = menuExpanded,
                                onDismissRequest = { menuExpanded = false },
                                containerColor = colors.dialogBg
                            ) {
                                DropdownMenuItem(
                                    text = { Text("نسخ", color = colors.ink) },
                                    leadingIcon = {
                                        Icon(IslamicIcons.Copy, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onCopy()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("مشاركة", color = colors.ink) },
                                    leadingIcon = {
                                        Icon(IslamicIcons.ShareArch, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onShare()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("عرض التفاصيل", color = colors.ink) },
                                    leadingIcon = {
                                        Icon(IslamicIcons.MushafStand, contentDescription = null, tint = colors.muted, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        menuExpanded = false
                                        onOpen()
                                    }
                                )
                                if (onEdit != null) {
                                    DropdownMenuItem(
                                        text = { Text("تعديل", color = colors.gold) },
                                        leadingIcon = {
                                            Icon(IslamicIcons.QalamScroll, contentDescription = null, tint = colors.gold, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onEdit()
                                        }
                                    )
                                }
                                if (onDelete != null) {
                                    DropdownMenuItem(
                                        text = { Text("حذف", color = colors.danger) },
                                        leadingIcon = {
                                            Icon(IslamicIcons.Trash, contentDescription = null, tint = colors.danger, modifier = Modifier.size(18.dp))
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            onDelete()
                                        }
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

@Composable
private fun SearchMagnifierIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1.8.dp.toPx()
        val r = size.minDimension * 0.32f
        val cx = size.width * 0.43f
        val cy = size.height * 0.43f
        drawCircle(
            color = color,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = strokeWidth)
        )
        drawLine(
            color = color,
            start = Offset(cx + r * 0.72f, cy + r * 0.72f),
            end = Offset(size.width * 0.86f, size.height * 0.86f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun FilterSlidersIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = 1.8.dp.toPx()
        val y1 = size.height * 0.28f
        val y2 = size.height * 0.50f
        val y3 = size.height * 0.72f
        val left = size.width * 0.16f
        val right = size.width * 0.84f
        val knobR = size.minDimension * 0.09f

        listOf(
            Triple(y1, size.width * 0.36f, knobR),
            Triple(y2, size.width * 0.66f, knobR),
            Triple(y3, size.width * 0.44f, knobR)
        ).forEach { (y, kx, r) ->
            if (kx - r > left) {
                drawLine(color, Offset(left, y), Offset(kx - r, y), stroke, StrokeCap.Round)
            }
            if (kx + r < right) {
                drawLine(color, Offset(kx + r, y), Offset(right, y), stroke, StrokeCap.Round)
            }
            drawCircle(color, r, Offset(kx, y), style = Stroke(width = stroke))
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
    var category by remember(initial) {
        mutableStateOf(initial?.category?.ifBlank { "الأحاديث المضافة" } ?: "الأحاديث المضافة")
    }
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
            shape = RoundedCornerShape(26.dp),
            color = colors.dialogBg,
            border = BorderStroke(1.dp, colors.line)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initial == null) "إضافة حديث نبوي" else "تعديل الحديث",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.ink
                )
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
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suggestedCategories.take(6).forEach { cat ->
                            WirdFilterChip(cat, selected = category == cat, onClick = { category = cat })
                        }
                    }
                }
                WirdTextField(
                    value = sources,
                    onValueChange = { sources = it },
                    label = "المصادر (مثال: صحيح البخاري - 1)",
                    singleLine = false,
                    minLines = 2
                )
                WirdTextField(value = grade, onValueChange = { grade = it }, label = "الدرجة")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    suggestedGrades.forEach { g ->
                        WirdFilterChip(g, selected = grade == g, onClick = { grade = g })
                    }
                }
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.danger) }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hadith_save_button")
                    )
                    WirdSoftButton(text = "إلغاء", onClick = onDismiss)
                }
            }
        }
    }
}
