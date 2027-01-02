package com.wird.ibadah.ui.screens

import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.model.ShareItem
import com.wird.ibadah.ui.components.IslamicIcons
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSectionHeader
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdStatTile
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.LocalWirdColors
import com.wird.ibadah.ui.theme.LocalWirdLang
import com.wird.ibadah.ui.theme.isEnglish
import com.wird.ibadah.ui.theme.tr

private enum class ShareFilter(val labelAr: String, val labelEn: String) {
    ALL("الكل", "All"),
    TEXT("نصوص", "Text"),
    LINKS("روابط", "Links"),
    MEDIA("صور وملفات", "Media"),
    ROUTED("موجّهة لقسم", "Routed");

    fun label(isEn: Boolean): String = if (isEn) labelEn else labelAr
}

@Composable
fun SharesScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val lang = LocalWirdLang.current
    val isEn = isEnglish()
    val shares = state.appState.shares
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ShareFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<ShareItem?>(null) }

    val linksCount = remember(shares) { shares.count { it.url.isNotBlank() } }
    val mediaCount = remember(shares) { shares.count { it.attachments.isNotEmpty() } }

    val filtered = remember(shares, searchQuery, activeFilter) {
        val q = ArabicFormatting.stripArabicDiacritics(searchQuery.trim().lowercase())
        shares.filter { item ->
            val matchesFilter = when (activeFilter) {
                ShareFilter.ALL -> true
                ShareFilter.TEXT -> item.text.isNotBlank() && item.url.isBlank() && item.attachments.isEmpty()
                ShareFilter.LINKS -> item.url.isNotBlank()
                ShareFilter.MEDIA -> item.attachments.isNotEmpty()
                ShareFilter.ROUTED -> item.savedTo in setOf("ideas", "dua", "dhikr")
            }
            val matchesSearch = if (q.isBlank()) true else {
                val hay = ArabicFormatting.stripArabicDiacritics("${item.title} ${item.text} ${item.url}".lowercase())
                q in hay
            }
            matchesFilter && matchesSearch
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("shares_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionHeader(
                eyebrow = tr("استقبال فوري وحفظ منظم", "Instant capture & organization"),
                title = if (isEn) "My Shares (${ArabicFormatting.number(shares.size, lang)})"
                else "مشاركاتي (${ArabicFormatting.number(shares.size, lang)})"
            ) {
                WirdAccentButton(
                    text = tr("إضافة", "Add"),
                    icon = IslamicIcons.Plus,
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("share_add_manual_button")
                )
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WirdStatTile(ArabicFormatting.number(shares.size, lang), tr("الإجمالي", "Total"), Modifier.weight(1f), highlightGold = true)
                WirdStatTile(ArabicFormatting.number(linksCount, lang), tr("روابط", "Links"), Modifier.weight(1f))
                WirdStatTile(ArabicFormatting.number(mediaCount, lang), tr("مرفقات", "Attachments"), Modifier.weight(1f))
            }
        }

        item {
            WirdGlassCard {
                WirdTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = tr("ابحث في العناوين أو النصوص أو الروابط...", "Search titles, text, or links..."),
                    testTag = "shares_search_input"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShareFilter.entries.forEach { filter ->
                        WirdFilterChip(
                            label = filter.label(isEn),
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                WirdEmptyState(
                    icon = IslamicIcons.ShareArch,
                    title = if (shares.isEmpty()) tr("لا توجد مشاركات واردة بعد", "No saved shares yet") else tr("لا توجد مشاركات مطابقة", "No matching shares"),
                    subtitle = if (shares.isEmpty()) {
                        tr(
                            "شارك أي نص أو رابط أو صورة إلى وِرد من أي تطبيق وستظهر هنا فوراً دون الحاجة لإعادة التشغيل، أو اضغط إضافة للصق من الحافظة.",
                            "Share any text, link, or image to Wird from another app and it will appear instantly, or tap Add to paste from clipboard."
                        )
                    } else {
                        tr("جرّب تغيير كلمة البحث أو التصفية.", "Try changing your search or filter.")
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { share ->
                ShareItemCard(
                    share = share,
                    viewModel = viewModel,
                    onRequestDelete = { pendingDelete = share }
                )
            }
        }
    }

    if (showAddDialog) {
        AddManualShareDialog(
            onSave = { title, text ->
                if (viewModel.addManualShare(title, text)) {
                    showAddDialog = false
                }
            },
            onDismiss = { showAddDialog = false }
        )
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(tr("حذف المشاركة؟", "Delete share?")) },
            text = {
                Text(
                    if (isEn) "“${target.title.ifBlank { "This share" }}” and its attachments will be permanently removed from your device."
                    else "سيتم حذف «${target.title.ifBlank { "هذه المشاركة" }}» ومرفقاتها نهائياً من جهازك."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteShare(target.id)
                        pendingDelete = null
                    }
                ) {
                    Text(tr("حذف", "Delete"), color = LocalWirdColors.current.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(tr("إلغاء", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun AddManualShareDialog(
    onSave: (title: String, text: String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalWirdColors.current
    val isEn = isEnglish()
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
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
                Text(tr("إضافة أو لصق مشاركة", "Add or paste share"), style = MaterialTheme.typography.titleLarge, color = colors.ink)
                WirdSoftButton(
                    text = tr("لصق من الحافظة", "Paste from clipboard"),
                    icon = IslamicIcons.Copy,
                    onClick = {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
                        if (clip.isNotBlank()) {
                            text = clip
                            if (title.isBlank()) title = clip.lines().firstOrNull { it.isNotBlank() }?.take(60).orEmpty()
                            errorMsg = null
                        } else {
                            errorMsg = if (isEn) "Clipboard is empty" else "الحافظة فارغة حالياً"
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("share_paste_clipboard_button")
                )
                WirdTextField(value = title, onValueChange = { title = it; errorMsg = null }, label = tr("عنوان اختياري", "Optional title"))
                WirdTextField(
                    value = text,
                    onValueChange = { text = it; errorMsg = null },
                    label = tr("النص أو الرابط", "Text or link"),
                    singleLine = false,
                    minLines = 3,
                    testTag = "share_manual_text_input"
                )
                errorMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = colors.danger) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    WirdAccentButton(
                        text = tr("حفظ المشاركة", "Save share"),
                        onClick = {
                            if (title.isBlank() && text.isBlank()) errorMsg = if (isEn) "Enter text or a link first" else "أدخل نصاً أو رابطاً أولاً"
                            else onSave(title, text)
                        },
                        modifier = Modifier.weight(1f).testTag("share_manual_save_button")
                    )
                    WirdSoftButton(text = tr("إلغاء", "Cancel"), onClick = onDismiss)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShareItemCard(
    share: ShareItem,
    viewModel: WirdViewModel,
    onRequestDelete: () -> Unit
) {
    val colors = LocalWirdColors.current
    val lang = LocalWirdLang.current
    val isEn = isEnglish()
    val context = LocalContext.current
    val destOptions = remember(isEn) {
        listOf(
            "shares" to if (isEn) "Shares only" else "مشاركاتي فقط",
            "ideas" to if (isEn) "Ideas" else "مسودة الأفكار",
            "dua" to if (isEn) "Duas" else "الأدعية",
            "dhikr" to if (isEn) "Tasbih" else "المسبحة"
        )
    }
    val destLabels = remember(destOptions) { destOptions.toMap() }
    val allowedDestinations = remember(destLabels) { destLabels.keys }
    var routeExpanded by remember(share.id) { mutableStateOf(false) }
    var destination by remember(share.id, share.savedTo) {
        mutableStateOf(share.savedTo.takeIf { it in allowedDestinations } ?: "shares")
    }
    val combinedBody = remember(share) {
        listOf(share.text, share.url.takeIf { it !in share.text }.orEmpty())
            .filter { it.isNotBlank() }
            .joinToString("\n")
    }
    var fTitle by remember(share.id) { mutableStateOf(share.title.ifBlank { combinedBody.lineSequence().firstOrNull().orEmpty().take(48) }) }
    var fBody by remember(share.id) { mutableStateOf(combinedBody) }
    var fCategory by remember(share.id) { mutableStateOf(if (isEn) "From Shares" else "من مشاركاتي") }
    var fSource by remember(share.id) { mutableStateOf(if (isEn) "Saved Share" else "مشاركة محفوظة") }
    var fGoal by remember(share.id) { mutableStateOf("33") }

    val typeBadge = when {
        share.attachments.any { it.mimeType.startsWith("image/") } -> tr("صورة", "Image")
        share.attachments.isNotEmpty() -> tr("مرفق", "File")
        share.url.isNotBlank() -> tr("رابط", "Link")
        else -> tr("نص", "Text")
    }

    WirdGlassCard(modifier = Modifier.testTag("share_card_${share.id}")) {
        // Badges row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.goldSoft,
                    border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = typeBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.gold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                if (share.savedTo in setOf("ideas", "dua", "dhikr")) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.accentSoft,
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = if (isEn) "Saved in: ${destLabels[share.savedTo]}" else "محفوظ في: ${destLabels[share.savedTo]}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (colors.isDark) colors.accent else colors.accentDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Text(
                text = ArabicFormatting.formatIsoDateTime(share.receivedAt, lang),
                style = MaterialTheme.typography.labelSmall,
                color = colors.muted
            )
        }

        // Title & text
        Text(share.title.ifBlank { tr("مشاركة واردة", "Incoming share") }, style = MaterialTheme.typography.titleMedium, color = colors.ink)
        if (share.text.isNotBlank()) {
            Text(share.text, style = MaterialTheme.typography.bodyMedium, color = colors.ink.copy(alpha = 0.9f))
        }
        if (share.url.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        runCatching {
                            val uri = Uri.parse(share.url)
                            if (uri.scheme == "http" || uri.scheme == "https") {
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            } else {
                                viewModel.showToast(if (isEn) "Link scheme is not supported." else "الرابط غير مدعوم للفتح المباشر.")
                            }
                        }.onFailure {
                            viewModel.showToast(if (isEn) "No browser found to open link." else "لا يوجد متصفح لفتح الرابط.")
                        }
                    },
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceStrong.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, colors.line)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = share.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (colors.isDark) colors.accent else colors.accentDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = tr("فتح", "Open"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.gold,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        // Attachments
        if (share.attachments.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                share.attachments.forEach { att ->
                    val file = remember(att.id) { viewModel.repository.sharedMediaFile(att.id) }
                    val sizeKb = (att.size / 1024L).coerceAtLeast(1L)
                    if (file != null && file.exists() && att.mimeType.startsWith("image/")) {
                        AsyncImage(
                            model = file,
                            contentDescription = att.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.openSharedAttachment(att.id, att.mimeType) }
                        )
                    } else {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.openSharedAttachment(att.id, att.mimeType) },
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceStrong,
                            border = BorderStroke(1.dp, colors.line)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = att.name.ifBlank { tr("مرفق", "Attachment") },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (colors.isDark) colors.accent else colors.accentDeep,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (isEn) "${ArabicFormatting.number(sizeKb.toInt(), lang)} KB · Open"
                                    else "${ArabicFormatting.number(sizeKb.toInt(), lang)} ك.ب · فتح",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Clean action bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val shareFallbackLabel = tr("مشاركة", "Share")
            val shareCopiedMsg = tr("تم نسخ المشاركة", "Share copied")
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = {
                        viewModel.copyToClipboard(
                            share.title.ifBlank { shareFallbackLabel },
                            combinedBody.ifBlank { share.title },
                            shareCopiedMsg
                        )
                    }
                ) {
                    Icon(IslamicIcons.Copy, contentDescription = tr("نسخ", "Copy"), tint = colors.muted)
                }
                IconButton(
                    onClick = {
                        viewModel.shareText(share.title, combinedBody.ifBlank { share.title })
                    }
                ) {
                    Icon(IslamicIcons.ShareArch, contentDescription = tr("مشاركة", "Share"), tint = colors.muted)
                }
                IconButton(onClick = onRequestDelete) {
                    Icon(IslamicIcons.Trash, contentDescription = tr("حذف المشاركة", "Delete share"), tint = colors.danger)
                }
            }
            WirdSoftButton(
                text = if (routeExpanded) tr("إخفاء التوجيه", "Hide routing") else tr("توجيه لقسم", "Route to section"),
                icon = if (routeExpanded) IslamicIcons.ChevronUp else IslamicIcons.ChevronDown,
                onClick = { routeExpanded = !routeExpanded }
            )
        }

        AnimatedVisibility(visible = routeExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                HorizontalDivider(color = colors.line)
                Text(tr("توجيه نسخة إلى قسم", "Save a copy to a section"), style = MaterialTheme.typography.labelLarge, color = colors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    destOptions.forEach { (key, label) ->
                        WirdFilterChip(
                            label = label,
                            selected = destination == key,
                            onClick = { destination = key }
                        )
                    }
                }

                when (destination) {
                    "ideas" -> {
                        WirdTextField(value = fTitle, onValueChange = { fTitle = it }, label = tr("عنوان المسودة", "Note title"))
                        WirdTextField(value = fBody, onValueChange = { fBody = it }, label = tr("المحتوى", "Content"), singleLine = false, minLines = 2)
                    }
                    "dua" -> {
                        WirdTextField(value = fTitle, onValueChange = { fTitle = it }, label = tr("عنوان الدعاء", "Dua title"))
                        WirdTextField(value = fCategory, onValueChange = { fCategory = it }, label = tr("التصنيف", "Category"))
                        WirdTextField(value = fBody, onValueChange = { fBody = it }, label = tr("نص الدعاء", "Dua text"), singleLine = false, minLines = 2)
                        WirdTextField(value = fSource, onValueChange = { fSource = it }, label = tr("المصدر", "Source"))
                    }
                    "dhikr" -> {
                        WirdTextField(value = fTitle, onValueChange = { fTitle = it }, label = tr("اسم الذكر", "Dhikr name"))
                        WirdTextField(value = fGoal, onValueChange = { fGoal = it.filter(Char::isDigit) }, label = tr("الهدف اليومي", "Daily goal"))
                    }
                }

                WirdAccentButton(
                    text = if (destination == "shares") tr("إبقاء في مشاركاتي فقط", "Keep in Shares only")
                    else if (isEn) "Save copy to ${destLabels[destination]}"
                    else "حفظ نسخة في ${destLabels[destination]}",
                    onClick = {
                        val map = when (destination) {
                            "ideas" -> mapOf("title" to fTitle, "body" to fBody)
                            "dua" -> mapOf("title" to fTitle, "category" to fCategory, "text" to fBody, "source" to fSource)
                            "dhikr" -> mapOf("name" to fTitle, "goal" to fGoal)
                            else -> emptyMap()
                        }
                        viewModel.saveShareToSection(share.id, destination, map)
                        routeExpanded = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
