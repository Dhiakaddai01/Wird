package com.wird.ibadah.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.model.ShareItem
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSectionHeader
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.LocalWirdColors

@Composable
fun SharesScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val shares = state.appState.shares

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("shares_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionHeader(
                eyebrow = "استقبال من التطبيقات",
                title = "مشاركاتي (${ArabicFormatting.number(shares.size)})"
            )
        }

        if (shares.isEmpty()) {
            item {
                WirdEmptyState(
                    icon = Icons.Outlined.Share,
                    title = "لا توجد مشاركات واردة",
                    subtitle = "عند مشاركة نص أو رابط أو صورة إلى وِرد من أي تطبيق، ستظهر هنا لتصنيفها."
                )
            }
        } else {
            items(shares, key = { it.id }) { share ->
                ShareItemCard(share = share, viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShareItemCard(
    share: ShareItem,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val context = LocalContext.current
    val destOptions = listOf(
        "shares" to "مشاركاتي فقط",
        "ideas" to "مسودة الأفكار",
        "dua" to "الأدعية",
        "dhikr" to "المسبحة",
        "reflections" to "التأملات"
    )
    var destination by remember(share.id, share.savedTo) { mutableStateOf(share.savedTo.ifBlank { "shares" }) }
    val combinedBody = remember(share) {
        listOf(share.text, share.url).filter { it.isNotBlank() }.joinToString("\n")
    }
    var fTitle by remember(share.id) { mutableStateOf(share.title.ifBlank { combinedBody.lineSequence().firstOrNull().orEmpty().take(48) }) }
    var fBody by remember(share.id) { mutableStateOf(combinedBody) }
    var fCategory by remember(share.id) { mutableStateOf("من مشاركاتي") }
    var fSource by remember(share.id) { mutableStateOf("مشاركة محفوظة") }
    var fGoal by remember(share.id) { mutableStateOf("33") }

    WirdGlassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(share.title.ifBlank { "مشاركة واردة" }, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                Text(ArabicFormatting.formatIsoDateTime(share.receivedAt), style = MaterialTheme.typography.labelSmall, color = colors.gold)
            }
            IconButton(onClick = { viewModel.deleteShare(share.id) }) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف المشاركة", tint = colors.danger)
            }
        }

        if (share.text.isNotBlank()) {
            Text(share.text, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
        }
        if (share.url.isNotBlank()) {
            Text(
                text = share.url,
                style = MaterialTheme.typography.bodySmall,
                color = colors.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        runCatching {
                            val uri = Uri.parse(share.url)
                            if (uri.scheme == "http" || uri.scheme == "https") {
                                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            }
                        }
                    }
                    .padding(vertical = 4.dp)
            )
        }

        if (share.attachments.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                share.attachments.forEach { att ->
                    val file = remember(att.id) { viewModel.repository.sharedMediaFile(att.id) }
                    if (file != null && att.mimeType.startsWith("image/")) {
                        AsyncImage(
                            model = file,
                            contentDescription = att.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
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
                            Text(
                                text = att.name.ifBlank { "مرفق" },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.accent,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
            }
        }

        Text("توجيه نسخة إلى قسم", style = MaterialTheme.typography.labelLarge, color = colors.muted)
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
                WirdTextField(value = fTitle, onValueChange = { fTitle = it }, label = "عنوان المسودة")
                WirdTextField(value = fBody, onValueChange = { fBody = it }, label = "المحتوى", singleLine = false, minLines = 2)
            }
            "dua" -> {
                WirdTextField(value = fTitle, onValueChange = { fTitle = it }, label = "عنوان الدعاء")
                WirdTextField(value = fCategory, onValueChange = { fCategory = it }, label = "التصنيف")
                WirdTextField(value = fBody, onValueChange = { fBody = it }, label = "نص الدعاء", singleLine = false, minLines = 2)
                WirdTextField(value = fSource, onValueChange = { fSource = it }, label = "المصدر")
            }
            "dhikr" -> {
                WirdTextField(value = fTitle, onValueChange = { fTitle = it }, label = "اسم الذكر")
                WirdTextField(value = fGoal, onValueChange = { fGoal = it.filter(Char::isDigit) }, label = "الهدف اليومي")
            }
            "reflections" -> {
                WirdTextField(value = fBody, onValueChange = { fBody = it }, label = "الآية أو المقطع", singleLine = false, minLines = 2)
                WirdTextField(value = fTitle, onValueChange = { fTitle = it }, label = "المرجع")
            }
        }

        WirdAccentButton(
            text = if (destination == "shares") "إبقاء في مشاركاتي فقط" else "حفظ نسخة",
            onClick = {
                val map = when (destination) {
                    "ideas" -> mapOf("title" to fTitle, "body" to fBody)
                    "dua" -> mapOf("title" to fTitle, "category" to fCategory, "text" to fBody, "source" to fSource)
                    "dhikr" -> mapOf("name" to fTitle, "goal" to fGoal)
                    "reflections" -> mapOf("verse" to fBody, "reference" to fTitle, "text" to "")
                    else -> emptyMap()
                }
                viewModel.saveShareToSection(share.id, destination, map)
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
