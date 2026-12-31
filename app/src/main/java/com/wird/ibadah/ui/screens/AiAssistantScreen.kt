package com.wird.ibadah.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.model.AiMessage
import com.wird.ibadah.model.WirdRoute
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.LocalWirdColors

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val ai = state.ai
    val selectedAgent = ai.agents.firstOrNull { it.id == ai.selectedAgentId } ?: ai.agents.firstOrNull()
    val currentChat = state.appState.aiChats.firstOrNull { it.id == ai.selectedChatId }
    val messages = currentChat?.messages.orEmpty()
    var showChatsSheet by remember { mutableStateOf(false) }
    var showModelMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val attachPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addAiDraftUris(uris)
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("ai_assistant_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Toolbar Card
        WirdGlassCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    WirdSoftButton(
                        text = "المحادثات (${ArabicFormatting.number(state.appState.aiChats.size)})",
                        icon = Icons.Outlined.Forum,
                        onClick = { showChatsSheet = true },
                        modifier = Modifier.testTag("ai_chats_drawer_button")
                    )
                    IconButton(onClick = { viewModel.createNewAiChat() }) {
                        Icon(Icons.Outlined.Add, contentDescription = "محادثة جديدة", tint = colors.accent)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    selectedAgent?.let { ag ->
                        IconButton(onClick = { viewModel.refreshAiModels(ag.provider) }) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "تحديث النماذج", tint = colors.gold)
                        }
                    }
                    IconButton(onClick = { viewModel.navigate(WirdRoute.SETTINGS) }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "إعدادات المزودين", tint = colors.muted)
                    }
                }
            }

            if (ai.agents.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ai.agents.forEach { agent ->
                        WirdFilterChip(
                            label = agent.name,
                            selected = agent.id == selectedAgent?.id,
                            onClick = { viewModel.selectAiAgent(agent.id) }
                        )
                    }
                }
            }

            selectedAgent?.let { ag ->
                val providerConfigured = if (ag.provider == "openrouter") ai.openRouterConfigured else ai.googleConfigured
                val models = ai.modelsByProvider[ag.provider].orEmpty()
                Box {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showModelMenu = true }
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${if (ag.provider == "openrouter") "OpenRouter" else "Google"} · ${ag.model}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (providerConfigured) "تبديل النموذج" else "أضف المفتاح بالإعدادات",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (providerConfigured) colors.gold else colors.danger
                        )
                    }
                    DropdownMenu(
                        expanded = showModelMenu,
                        onDismissRequest = { showModelMenu = false }
                    ) {
                        if (models.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("لا توجد نماذج محمّلة — حدّث من الإعدادات") },
                                onClick = { showModelMenu = false }
                            )
                        } else {
                            models.take(25).forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(m.displayName.ifBlank { m.id }) },
                                    onClick = {
                                        viewModel.updateSelectedAgentModel(m.id)
                                        showModelMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Chat Transcript
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    WirdGlassCard(accentBorder = true) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.SmartToy, contentDescription = null, tint = colors.accent)
                            Text("أهلاً بك في مساعد وِرد", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        }
                        Text(
                            text = "يساعدك الوكيل في قراءة بياناتك وترتيب خطتك اليومية واقتراح الأذكار والأدعية مع طلب موافقتك قبل أي تعديل.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                "رتّب خطتي اليومية بناءً على مهامي",
                                "لخّص نشاطي خلال الأسبوع الماضي",
                                "اقترح لي أذكاراً للصباح والمساء"
                            ).forEach { suggestion ->
                                WirdFilterChip(
                                    label = suggestion,
                                    selected = false,
                                    onClick = { viewModel.sendAiMessage(overrideText = suggestion) }
                                )
                            }
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    AiMessageBubble(
                        chatId = currentChat?.id.orEmpty(),
                        msg = msg,
                        viewModel = viewModel
                    )
                }
            }

            if (ai.isSending) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceStrong,
                        border = BorderStroke(1.dp, colors.line)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.accent)
                            Text(
                                text = "جارٍ التفكير (${ArabicFormatting.number(ai.thinkingElapsedSeconds)} ث)...",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.muted
                            )
                        }
                    }
                }
            }
        }

        // Composer
        WirdGlassCard(contentPadding = PaddingValues(10.dp)) {
            if (ai.draftAttachments.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ai.draftAttachments.forEachIndexed { idx, (_, att) ->
                        WirdFilterChip(
                            label = "✕ ${att.name}",
                            selected = true,
                            onClick = { viewModel.removeAiDraftAt(idx) }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        attachPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    Icon(Icons.Outlined.AttachFile, contentDescription = "إرفاق صورة", tint = colors.gold)
                }
                WirdTextField(
                    value = ai.draftMessageText,
                    onValueChange = { viewModel.updateAiDraftText(it) },
                    label = "اسأل مساعد وِرد...",
                    singleLine = false,
                    minLines = 1,
                    maxLines = 4,
                    modifier = Modifier.weight(1f),
                    testTag = "ai_message_input"
                )
                IconButton(
                    enabled = !ai.isSending && (ai.draftMessageText.isNotBlank() || ai.draftAttachments.isNotEmpty()),
                    onClick = { viewModel.sendAiMessage() },
                    modifier = Modifier.testTag("ai_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "إرسال", tint = colors.accent)
                }
            }
        }
    }

    if (showChatsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showChatsSheet = false },
            containerColor = colors.dialogBg,
            contentColor = colors.ink
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("المحادثات", style = MaterialTheme.typography.titleLarge, color = colors.ink)
                    WirdAccentButton(
                        text = "محادثة جديدة",
                        icon = Icons.Outlined.Add,
                        onClick = {
                            viewModel.createNewAiChat()
                            showChatsSheet = false
                        }
                    )
                }
                state.appState.aiChats.forEach { chat ->
                    val active = chat.id == ai.selectedChatId
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.selectAiChat(chat.id)
                                showChatsSheet = false
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) colors.accentSoft else colors.surfaceStrong,
                        border = BorderStroke(1.dp, if (active) colors.accent else colors.line)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = chat.title.ifBlank { "محادثة بدون عنوان" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ArabicFormatting.number(chat.messages.size)} رسائل",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.muted
                                )
                            }
                            IconButton(onClick = { viewModel.deleteAiChat(chat.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف المحادثة", tint = colors.danger)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiMessageBubble(
    chatId: String,
    msg: AiMessage,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val isUser = msg.role == "user"
    var activityExpanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = when {
            msg.isError -> colors.danger.copy(alpha = 0.14f)
            isUser -> colors.accentSoft
            else -> colors.surface
        },
        border = BorderStroke(1.dp, if (msg.isError) colors.danger.copy(alpha = 0.5f) else colors.line)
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
                    text = if (isUser) "أنت" else msg.agentName.ifBlank { "مساعد وِرد" },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isUser) colors.accent else colors.gold
                )
                if (isUser) {
                    IconButton(onClick = { viewModel.editUserAiMessage(chatId, msg.id) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "تعديل الرسالة", tint = colors.muted, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (msg.text.isNotBlank()) {
                Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
            }

            if (msg.isError && msg.retryMessageId.isNotBlank()) {
                WirdSoftButton(
                    text = "إعادة المحاولة",
                    icon = Icons.Outlined.Refresh,
                    onClick = { viewModel.retryAiMessage(chatId, msg.retryMessageId) }
                )
            }

            if (msg.activity.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { activityExpanded = !activityExpanded }
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "خطوات التنفيذ (${ArabicFormatting.number(msg.activity.size)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.muted
                    )
                    Icon(
                        imageVector = if (activityExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = "خطوات التنفيذ",
                        tint = colors.muted
                    )
                }
                AnimatedVisibility(visible = activityExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        msg.activity.forEach { step ->
                            Text("• ${step.summary}", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                        }
                    }
                }
            }

            msg.pendingActions.forEach { action ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceStrong,
                    border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(action.description, style = MaterialTheme.typography.titleSmall, color = colors.gold)
                        Text("قبل: ${action.previousPreview}", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                        Text("بعد: ${action.preview}", style = MaterialTheme.typography.bodySmall, color = colors.accent)
                        when (action.status) {
                            "pending" -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WirdAccentButton(
                                    text = "موافقة وتطبيق",
                                    icon = Icons.Outlined.Check,
                                    onClick = { viewModel.resolveAiPendingAction(chatId, action.id, approve = true) },
                                    modifier = Modifier.weight(1f)
                                )
                                WirdSoftButton(
                                    text = "رفض",
                                    icon = Icons.Outlined.Close,
                                    danger = true,
                                    onClick = { viewModel.resolveAiPendingAction(chatId, action.id, approve = false) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            "applied" -> Text("تم التطبيق ✓", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                            else -> Text("تم الإلغاء", style = MaterialTheme.typography.labelMedium, color = colors.danger)
                        }
                    }
                }
            }
        }
    }
}
