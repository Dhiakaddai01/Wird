package com.wird.ibadah.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.wird.ibadah.model.NotificationCategorySetting
import com.wird.ibadah.model.WirdRoute
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSectionHeader
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.LocalWirdColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val prefs = state.appState.preferences
    val notif = prefs.notificationSettings

    val expanded = remember {
        mutableStateMapOf(
            "appearance" to true,
            "haptics" to false,
            "notifications" to true,
            "home" to false,
            "desktop" to false,
            "ai" to false,
            "backup" to false,
            "drive" to false
        )
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshNotificationPermissionState()
    }
    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> if (uri != null) viewModel.exportJsonToUri(uri) }
    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> if (uri != null) viewModel.exportZipToUri(uri) }
    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importBackupFromUri(uri, isZip = false) }
    val importZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importBackupFromUri(uri, isZip = true) }

    var googleKeyInput by remember { mutableStateOf("") }
    var openRouterKeyInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionHeader(
                eyebrow = "التخصيص والنسخ الاحتياطي",
                title = "الإعدادات"
            ) {
                WirdSoftButton(
                    text = "فتح الكل",
                    onClick = { expanded.keys.forEach { expanded[it] = true } }
                )
                WirdSoftButton(
                    text = "طي الكل",
                    onClick = { expanded.keys.forEach { expanded[it] = false } }
                )
            }
        }

        // 1. Appearance
        item {
            SettingsCard("المظهر", expanded["appearance"] == true, { expanded["appearance"] = !(expanded["appearance"] ?: false) }) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdFilterChip("تلقائي", selected = prefs.theme == "system", onClick = { viewModel.updatePreferences { it.copy(theme = "system") } })
                    WirdFilterChip("فاتح (عاجي)", selected = prefs.theme == "light", onClick = { viewModel.updatePreferences { it.copy(theme = "light") } })
                    WirdFilterChip("داكن (أوبسيديان)", selected = prefs.theme == "dark", onClick = { viewModel.updatePreferences { it.copy(theme = "dark") } })
                }
            }
        }

        // 2. Haptics
        item {
            SettingsCard("الاهتزاز واللمس", expanded["haptics"] == true, { expanded["haptics"] = !(expanded["haptics"] ?: false) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("اهتزاز خفيف عند التسبيح والضغط", style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
                    Switch(
                        checked = prefs.haptics,
                        onCheckedChange = { enabled -> viewModel.updatePreferences { it.copy(haptics = enabled) } }
                    )
                }
            }
        }

        // 3. Notifications & System Permissions
        item {
            SettingsCard("التذكيرات والإشعارات", expanded["notifications"] == true, { expanded["notifications"] = !(expanded["notifications"] ?: false) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.hasNotificationPermission) "صلاحية إشعارات النظام: مُفعّلة" else "صلاحية إشعارات النظام: غير مُمنوحة",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.hasNotificationPermission) colors.accent else colors.danger,
                        modifier = Modifier.weight(1f)
                    )
                    if (!state.hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        WirdAccentButton(
                            text = "منح الإذن",
                            onClick = { notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            modifier = Modifier.testTag("grant_notification_permission_button")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تفعيل إشعارات وِرد", style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                    Switch(
                        checked = notif.enabled,
                        onCheckedChange = { on ->
                            viewModel.updatePreferences { it.copy(notificationSettings = notif.copy(enabled = on)) }
                        }
                    )
                }
                WirdSoftButton(
                    text = "إرسال إشعار تجريبي",
                    icon = Icons.Outlined.Notifications,
                    onClick = { viewModel.sendTestNotification() },
                    modifier = Modifier.fillMaxWidth()
                )
                listOf("dhikr" to "الأذكار", "dua" to "الأدعية", "calendar" to "التقويم").forEach { (key, label) ->
                    val cat = notif.categories[key] ?: NotificationCategorySetting()
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceStrong,
                        border = BorderStroke(1.dp, colors.line)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("إشعارات $label", style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                Switch(
                                    checked = cat.enabled,
                                    onCheckedChange = { on ->
                                        val nextCats = notif.categories + (key to cat.copy(enabled = on))
                                        viewModel.updatePreferences { it.copy(notificationSettings = notif.copy(categories = nextCats)) }
                                    }
                                )
                            }
                            if (key != "calendar") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("تكرار دوري تلقائي", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                    Switch(
                                        checked = cat.repeatEnabled,
                                        onCheckedChange = { on ->
                                            val nextCats = notif.categories + (key to cat.copy(repeatEnabled = on))
                                            viewModel.updatePreferences { it.copy(notificationSettings = notif.copy(categories = nextCats)) }
                                        }
                                    )
                                }
                            }
                            WirdTextField(
                                value = cat.title,
                                onValueChange = { v ->
                                    val nextCats = notif.categories + (key to cat.copy(title = v))
                                    viewModel.updatePreferences { it.copy(notificationSettings = notif.copy(categories = nextCats)) }
                                },
                                label = "عنوان تنبيه $label"
                            )
                            WirdTextField(
                                value = cat.body,
                                onValueChange = { v ->
                                    val nextCats = notif.categories + (key to cat.copy(body = v))
                                    viewModel.updatePreferences { it.copy(notificationSettings = notif.copy(categories = nextCats)) }
                                },
                                label = "نص التنبيه"
                            )
                        }
                    }
                }
            }
        }

        // 4. Home Customization
        item {
            SettingsCard("تخصيص الشاشة الرئيسية", expanded["home"] == true, { expanded["home"] = !(expanded["home"] ?: false) }) {
                Text("ترتيب الأقسام", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("activity" to "النشاط", "frequent" to "الأكثر فتحاً", "priority" to "الترتيب الافتراضي", "manual" to "يدوي").forEach { (k, l) ->
                        WirdFilterChip(l, selected = prefs.homeSort == k, onClick = { viewModel.updatePreferences { it.copy(homeSort = k) } })
                    }
                }
                Text("الأقسام الظاهرة", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WirdRoute.entries.filter { it != WirdRoute.HOME && it != WirdRoute.SETTINGS }.forEach { r ->
                        val active = r.id in prefs.homeSections
                        WirdFilterChip(
                            label = r.label,
                            selected = active,
                            onClick = {
                                val next = if (active) prefs.homeSections - r.id else prefs.homeSections + r.id
                                viewModel.updatePreferences { it.copy(homeSections = next) }
                            }
                        )
                    }
                }
                if (prefs.homeSort == "manual") {
                    Text("الترتيب اليدوي", style = MaterialTheme.typography.labelMedium, color = colors.gold)
                    val selectedRoutes = WirdRoute.entries.filter { it != WirdRoute.HOME && it != WirdRoute.SETTINGS && it.id in prefs.homeSections }
                    val orderedIds = prefs.homeOrder.filter { id -> selectedRoutes.any { it.id == id } } +
                        selectedRoutes.map { it.id }.filter { it !in prefs.homeOrder }
                    orderedIds.forEach { id ->
                        val route = WirdRoute.fromId(id)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(route.label, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            Row {
                                IconButton(onClick = { viewModel.moveHomeSection(id, -1) }) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "تحريك لأعلى", tint = colors.accent)
                                }
                                IconButton(onClick = { viewModel.moveHomeSection(id, +1) }) {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "تحريك لأسفل", tint = colors.accent)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Desktop / Tablet Mode
        item {
            SettingsCard("تخطيط الحاسوب والأجهزة اللوحية", expanded["desktop"] == true, { expanded["desktop"] = !(expanded["desktop"] ?: false) }) {
                Text("تفعيل الشريط الجانبي", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("auto" to "تلقائي", "always" to "مفعل دائماً", "off" to "معطل").forEach { (k, l) ->
                        WirdFilterChip(l, selected = prefs.desktopMode == k, onClick = { viewModel.updatePreferences { it.copy(desktopMode = k) } })
                    }
                }
                Text("موقع الشريط وعرض التسميات", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WirdFilterChip("يمين", selected = prefs.desktopSidebarSide == "right", onClick = { viewModel.updatePreferences { it.copy(desktopSidebarSide = "right") } })
                    WirdFilterChip("يسار", selected = prefs.desktopSidebarSide == "left", onClick = { viewModel.updatePreferences { it.copy(desktopSidebarSide = "left") } })
                    WirdFilterChip("أسماء وأيقونات", selected = prefs.desktopNavDisplay == "labels", onClick = { viewModel.updatePreferences { it.copy(desktopNavDisplay = "labels") } })
                    WirdFilterChip("أيقونات فقط", selected = prefs.desktopNavDisplay == "icons", onClick = { viewModel.updatePreferences { it.copy(desktopNavDisplay = "icons") } })
                }
            }
        }

        // 6. AI Providers & Agents
        item {
            SettingsCard("مزودو الذكاء الاصطناعي والوكلاء", expanded["ai"] == true, { expanded["ai"] = !(expanded["ai"] ?: false) }) {
                Text(
                    text = "Google: ${if (state.ai.googleConfigured) "مضبوط" else "غير مضبوط"} · OpenRouter: ${if (state.ai.openRouterConfigured) "مضبوط" else "غير مضبوط"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.gold
                )
                WirdTextField(googleKeyInput, { googleKeyInput = it }, "مفتاح Google Gemini API")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdAccentButton(
                        text = "حفظ Google",
                        onClick = { viewModel.saveAiProviderKey("google", googleKeyInput); googleKeyInput = "" },
                        modifier = Modifier.weight(1f)
                    )
                    if (state.ai.googleConfigured) {
                        WirdSoftButton(text = "حذف", danger = true, onClick = { viewModel.deleteAiProviderKey("google") })
                    }
                }
                WirdTextField(openRouterKeyInput, { openRouterKeyInput = it }, "مفتاح OpenRouter API")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdAccentButton(
                        text = "حفظ OpenRouter",
                        onClick = { viewModel.saveAiProviderKey("openrouter", openRouterKeyInput); openRouterKeyInput = "" },
                        modifier = Modifier.weight(1f)
                    )
                    if (state.ai.openRouterConfigured) {
                        WirdSoftButton(text = "حذف", danger = true, onClick = { viewModel.deleteAiProviderKey("openrouter") })
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("الوكلاء (${ArabicFormatting.number(state.ai.agents.size)}/٥)", style = MaterialTheme.typography.titleSmall, color = colors.ink)
                    WirdSoftButton(text = "وكيل جديد", icon = Icons.Outlined.Add, onClick = { viewModel.beginEditAgent(null) })
                }

                state.ai.agents.forEach { ag ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceStrong,
                        border = BorderStroke(1.dp, colors.line)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ag.name, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                Text("${ag.provider} · ${ag.model}", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                            }
                            Row {
                                IconButton(onClick = { viewModel.testAiModel(ag.provider, ag.model) }) {
                                    Text("فحص", style = MaterialTheme.typography.labelSmall, color = colors.accent)
                                }
                                IconButton(onClick = { viewModel.beginEditAgent(ag) }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "تعديل الوكيل", tint = colors.gold)
                                }
                                if (state.ai.agents.size > 1) {
                                    IconButton(onClick = { viewModel.deleteAgent(ag.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "حذف الوكيل", tint = colors.danger)
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.appState.aiActivity.isNotEmpty()) {
                    Text("آخر نشاطات التدقيق (${ArabicFormatting.number(state.appState.aiActivity.size)})", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                    state.appState.aiActivity.take(5).forEach { act ->
                        Text("• ${act.event} · ${act.resource} (${ArabicFormatting.formatIsoTime(act.at)})", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                    }
                }
            }
        }

        // 7. Local Backup & Restore
        item {
            SettingsCard("النسخ الاحتياطي والاستعادة", expanded["backup"] == true, { expanded["backup"] = !(expanded["backup"] ?: false) }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdAccentButton(
                        text = "تصدير JSON",
                        onClick = { exportJsonLauncher.launch("wird-backup-${ArabicFormatting.todayKey()}.json") },
                        modifier = Modifier.weight(1f)
                    )
                    WirdAccentButton(
                        text = "تصدير ZIP",
                        onClick = { exportZipLauncher.launch("wird-backup-${ArabicFormatting.todayKey()}.zip") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdSoftButton(
                        text = "استعادة JSON",
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f)
                    )
                    WirdSoftButton(
                        text = "استعادة ZIP",
                        onClick = { importZipLauncher.launch(arrayOf("application/zip", "*/*")) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 8. Drive Sync Metadata
        item {
            SettingsCard("معلومات المزامنة السحابية", expanded["drive"] == true, { expanded["drive"] = !(expanded["drive"] ?: false) }) {
                WirdTextField(
                    value = prefs.driveEmail,
                    onValueChange = { email -> viewModel.updatePreferences { it.copy(driveEmail = email) } },
                    label = "البريد المرتبط بالنسخ (Google Drive)"
                )
                WirdTextField(
                    value = prefs.driveClientId,
                    onValueChange = { cid -> viewModel.updatePreferences { it.copy(driveClientId = cid) } },
                    label = "معرف العميل الاختياري (OAuth Client ID)"
                )
            }
        }
    }

    state.ai.editingAgent?.let { agent ->
        AiAgentEditDialog(
            initial = agent,
            onSave = { updated ->
                val list = state.ai.agents
                val next = if (list.any { it.id == updated.id }) {
                    list.map { if (it.id == updated.id) updated else it }
                } else {
                    list + updated
                }
                viewModel.saveAgents(next)
            },
            onDismiss = { viewModel.saveAgents(state.ai.agents, toastMsg = "") }
        )
    }
}

@Composable
private fun SettingsCard(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = LocalWirdColors.current
    WirdGlassCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggle)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
            Icon(
                imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                contentDescription = title,
                tint = colors.muted
            )
        }
        AnimatedVisibility(visible = isExpanded) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                content()
            }
        }
    }
}
