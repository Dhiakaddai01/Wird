package com.wird.ibadah.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.wird.ibadah.BuildConfig
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.DhikrStats
import com.wird.ibadah.model.NotificationCategorySetting
import com.wird.ibadah.model.WirdRoute
import com.wird.ibadah.ui.components.IslamicIcons
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdFilterChip
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdSectionHeader
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdStatTile
import com.wird.ibadah.ui.components.WirdTextField
import com.wird.ibadah.ui.theme.LocalWirdColors
import com.wird.ibadah.ui.theme.LocalWirdLang
import com.wird.ibadah.ui.theme.WirdUrls
import com.wird.ibadah.ui.theme.localizedLabel
import com.wird.ibadah.ui.theme.tr

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val context = LocalContext.current
    val lang = LocalWirdLang.current
    val isEn = lang == "en"
    val prefs = state.appState.preferences
    val notif = prefs.notificationSettings

    val expanded = remember {
        mutableStateMapOf(
            "language" to true,
            "appearance" to true,
            "haptics" to false,
            "notifications" to true,
            "home" to false,
            "version" to true
        )
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshNotificationPermissionState()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WirdSectionHeader(
                eyebrow = tr("التخصيص والتنبيهات", "Preferences & Alerts"),
                title = tr("الإعدادات", "Settings")
            ) {
                WirdSoftButton(
                    text = tr("فتح الكل", "Expand all"),
                    onClick = { expanded.keys.forEach { expanded[it] = true } }
                )
                WirdSoftButton(
                    text = tr("طي الكل", "Collapse all"),
                    onClick = { expanded.keys.forEach { expanded[it] = false } }
                )
            }
        }

        // 0. Language (ONLY Arabic & English)
        item {
            SettingsCard(
                title = tr("اللغة · Language", "Language · اللغة"),
                isExpanded = expanded["language"] == true,
                onToggle = { expanded["language"] = !(expanded["language"] ?: false) }
            ) {
                Text(
                    text = tr(
                        "اختر لغة التطبيق. تبقى النصوص القرآنية والأحاديث باللغة العربية الأصلية مع إضافة الترجمة الإنجليزية عند اختيار الإنجليزية.",
                        "Choose the app language. Original Arabic Quran verses and Hadiths stay visible alongside their English translations."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WirdFilterChip(
                        label = "العربية",
                        selected = prefs.language != "en",
                        testTag = "lang_ar_chip",
                        onClick = {
                            viewModel.updatePreferences(syncWorkers = false) { it.copy(language = "ar") }
                            viewModel.showToast("تم تغيير اللغة إلى العربية")
                        }
                    )
                    WirdFilterChip(
                        label = "English",
                        selected = prefs.language == "en",
                        testTag = "lang_en_chip",
                        onClick = {
                            viewModel.updatePreferences(syncWorkers = false) { it.copy(language = "en") }
                            viewModel.showToast("Language switched to English")
                        }
                    )
                }
            }
        }

        // 1. Appearance
        item {
            SettingsCard(
                title = tr("المظهر", "Appearance"),
                isExpanded = expanded["appearance"] == true,
                onToggle = { expanded["appearance"] = !(expanded["appearance"] ?: false) }
            ) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdFilterChip(
                        label = tr("تلقائي", "System"),
                        selected = prefs.theme == "system",
                        onClick = { viewModel.updatePreferences(syncWorkers = false) { it.copy(theme = "system") } }
                    )
                    WirdFilterChip(
                        label = tr("فاتح (عاجي)", "Light (Ivory)"),
                        selected = prefs.theme == "light",
                        onClick = { viewModel.updatePreferences(syncWorkers = false) { it.copy(theme = "light") } }
                    )
                    WirdFilterChip(
                        label = tr("داكن (أوبسيديان)", "Dark (Obsidian)"),
                        selected = prefs.theme == "dark",
                        onClick = { viewModel.updatePreferences(syncWorkers = false) { it.copy(theme = "dark") } }
                    )
                }
            }
        }

        // 2. Haptics
        item {
            SettingsCard(
                title = tr("الاهتزاز واللمس", "Haptics & Touch"),
                isExpanded = expanded["haptics"] == true,
                onToggle = { expanded["haptics"] = !(expanded["haptics"] ?: false) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("اهتزاز خفيف عند التسبيح والضغط", "Gentle vibration on tasbih taps and actions"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = prefs.haptics,
                        onCheckedChange = { enabled -> viewModel.updatePreferences(syncWorkers = false) { it.copy(haptics = enabled) } }
                    )
                }
            }
        }

        // 3. Notifications & System Permissions
        item {
            SettingsCard(
                title = tr("التذكيرات والإشعارات", "Reminders & Notifications"),
                isExpanded = expanded["notifications"] == true,
                onToggle = { expanded["notifications"] = !(expanded["notifications"] ?: false) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.hasNotificationPermission) {
                            tr("صلاحية إشعارات النظام: مُفعّلة", "System notification permission: Enabled")
                        } else {
                            tr("صلاحية إشعارات النظام: غير مُمنوحة", "System notification permission: Denied")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.hasNotificationPermission) colors.accent else colors.danger,
                        modifier = Modifier.weight(1f)
                    )
                    if (!state.hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        WirdAccentButton(
                            text = tr("منح الإذن", "Allow"),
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
                    Text(tr("تفعيل إشعارات وِرد", "Enable Wird notifications"), style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                    Switch(
                        checked = notif.enabled,
                        onCheckedChange = { on ->
                            viewModel.updatePreferences(syncWorkers = true) { it.copy(notificationSettings = notif.copy(enabled = on)) }
                        }
                    )
                }
                WirdSoftButton(
                    text = tr("إرسال إشعار تجريبي", "Send test notification"),
                    icon = IslamicIcons.DomeBell,
                    onClick = { viewModel.sendTestNotification() },
                    modifier = Modifier.fillMaxWidth()
                )
                listOf(
                    "dhikr" to tr("الأذكار", "Dhikr"),
                    "dua" to tr("الأدعية", "Duas")
                ).forEach { (key, label) ->
                    val cat = notif.categories[key] ?: NotificationCategorySetting()
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceStrong,
                        border = BorderStroke(1.dp, colors.line)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isEn) "$label reminders" else "إشعارات $label",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.ink
                                )
                                Switch(
                                    checked = cat.enabled,
                                    onCheckedChange = { on ->
                                        val nextCats = notif.categories + (key to cat.copy(enabled = on))
                                        viewModel.updatePreferences(syncWorkers = true) { it.copy(notificationSettings = notif.copy(categories = nextCats)) }
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(tr("تكرار دوري تلقائي", "Automatic repeat"), style = MaterialTheme.typography.bodySmall, color = colors.muted)
                                Switch(
                                    checked = cat.repeatEnabled,
                                    onCheckedChange = { on ->
                                        val nextCats = notif.categories + (key to cat.copy(repeatEnabled = on))
                                        viewModel.updatePreferences(syncWorkers = true) { it.copy(notificationSettings = notif.copy(categories = nextCats)) }
                                    }
                                )
                            }
                            WirdTextField(
                                value = cat.title,
                                onValueChange = { v ->
                                    val nextCats = notif.categories + (key to cat.copy(title = v))
                                    viewModel.updatePreferences(syncWorkers = false) { it.copy(notificationSettings = notif.copy(categories = nextCats)) }
                                },
                                label = if (isEn) "$label alert title" else "عنوان تنبيه $label"
                            )
                            WirdTextField(
                                value = cat.body,
                                onValueChange = { v ->
                                    val nextCats = notif.categories + (key to cat.copy(body = v))
                                    viewModel.updatePreferences(syncWorkers = false) { it.copy(notificationSettings = notif.copy(categories = nextCats)) }
                                },
                                label = tr("نص التنبيه", "Alert message")
                            )
                        }
                    }
                }
            }
        }

        // 4. Home Customization
        item {
            SettingsCard(
                title = tr("تخصيص الشاشة الرئيسية", "Customize Home Screen"),
                isExpanded = expanded["home"] == true,
                onToggle = { expanded["home"] = !(expanded["home"] ?: false) }
            ) {
                Text(tr("ترتيب الأقسام", "Section order"), style = MaterialTheme.typography.labelMedium, color = colors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WirdFilterChip(
                        label = tr("الترتيب الافتراضي", "Default order"),
                        selected = prefs.homeSort != "manual",
                        onClick = { viewModel.updatePreferences(syncWorkers = false) { it.copy(homeSort = "default") } }
                    )
                    WirdFilterChip(
                        label = tr("ترتيب يدوي", "Manual order"),
                        selected = prefs.homeSort == "manual",
                        onClick = { viewModel.updatePreferences(syncWorkers = false) { it.copy(homeSort = "manual") } }
                    )
                }
                Text(tr("الأقسام الظاهرة", "Visible sections"), style = MaterialTheme.typography.labelMedium, color = colors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WirdRoute.enabledEntries.filter { it != WirdRoute.HOME && it != WirdRoute.SETTINGS }.forEach { r ->
                        val active = r.id in prefs.homeSections
                        WirdFilterChip(
                            label = r.localizedLabel(isEn),
                            selected = active,
                            onClick = {
                                val next = if (active) prefs.homeSections - r.id else prefs.homeSections + r.id
                                viewModel.updatePreferences(syncWorkers = false) { it.copy(homeSections = next) }
                            }
                        )
                    }
                }
                if (prefs.homeSort == "manual") {
                    Text(tr("الترتيب اليدوي", "Manual order"), style = MaterialTheme.typography.labelMedium, color = colors.gold)
                    val selectedRoutes = WirdRoute.enabledEntries.filter { it != WirdRoute.HOME && it != WirdRoute.SETTINGS && it.id in prefs.homeSections }
                    val orderedIds = prefs.homeOrder.filter { id -> selectedRoutes.any { it.id == id } } +
                        selectedRoutes.map { it.id }.filter { it !in prefs.homeOrder }
                    orderedIds.forEach { id ->
                        val route = WirdRoute.fromIdOrNull(id) ?: return@forEach
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(route.localizedLabel(isEn), style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            Row {
                                IconButton(onClick = { viewModel.moveHomeSection(id, -1) }) {
                                    Icon(IslamicIcons.ArrowUp, contentDescription = tr("تحريك لأعلى", "Move up"), tint = colors.accent)
                                }
                                IconButton(onClick = { viewModel.moveHomeSection(id, +1) }) {
                                    Icon(IslamicIcons.ArrowDown, contentDescription = tr("تحريك لأسفل", "Move down"), tint = colors.accent)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. App Version, Source Code Link & Release Statistics
        item {
            val app = state.appState
            val totalVerses = state.thematicGroups.sumOf { it.verses.size }
            val totalHadiths = state.hadithCatalog.categories.sumOf { it.hadiths.size } + app.hadithsCustom.size
            val totalDhikr = DhikrStats.totalSaved(app)
            val enabledSections = WirdRoute.enabledEntries.size
            val buildTypeLabel = if (BuildConfig.DEBUG) tr("تطوير (Debug)", "Debug") else tr("إصدار نهائي (Release)", "Release")
            val versionSummary = buildString {
                if (isEn) {
                    appendLine("Wird — Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})")
                    appendLine("ID: ${BuildConfig.APPLICATION_ID}")
                    appendLine("Environment: $buildTypeLabel · Android API ${Build.VERSION.SDK_INT}")
                    appendLine("Source: ${WirdUrls.SOURCE_REPO}")
                    appendLine("Curated verses: $totalVerses · Hadiths: $totalHadiths")
                    append("Saved: ${app.dhikrCounters.size} counters ($totalDhikr tasbih) · ${app.duaItems.size} duas · ${app.quranFavorites.size} verses · ${app.hadithFavorites.size} hadiths · ${app.challenges.size} challenges · ${app.shares.size} shares")
                } else {
                    appendLine("وِرد — الإصدار ${BuildConfig.VERSION_NAME} (بناء ${BuildConfig.VERSION_CODE})")
                    appendLine("المعرّف: ${BuildConfig.APPLICATION_ID}")
                    appendLine("البيئة: $buildTypeLabel · Android API ${Build.VERSION.SDK_INT}")
                    appendLine("رابط المصدر: ${WirdUrls.SOURCE_REPO}")
                    appendLine("الأقسام المفعّلة: $enabledSections")
                    appendLine("الآيات المنتقاة: $totalVerses · الأحاديث: $totalHadiths")
                    append("سجلاتك: ${app.dhikrCounters.size} عداد ذكر ($totalDhikr تسبيحة) · ${app.duaItems.size} دعاء · ${app.quranFavorites.size} آية مفضلة · ${app.hadithFavorites.size} حديث مفضل · ${app.challenges.size} تحدٍ · ${app.shares.size} مشاركة")
                }
            }

            SettingsCard(
                title = tr("حول التطبيق والمصدر", "About & Source Code"),
                isExpanded = expanded["version"] == true,
                onToggle = { expanded["version"] = !(expanded["version"] ?: false) }
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile("v${BuildConfig.VERSION_NAME}", tr("رقم الإصدار", "Version"), Modifier.weight(1f), highlightGold = true)
                    WirdStatTile(ArabicFormatting.number(BuildConfig.VERSION_CODE, lang), tr("رقم البناء", "Build"), Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.number(totalVerses, lang), tr("الآيات الموثّقة", "Quran Verses"), Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(totalHadiths, lang), tr("الأحاديث النبوية", "Hadiths"), Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.number(enabledSections, lang), tr("الأقسام المفعّلة", "Sections"), Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(totalDhikr, lang), tr("إجمالي التسبيحات", "Total Tasbih"), Modifier.weight(1f), highlightGold = true)
                }

                // Open-source repository link
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.accentSoft.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tr("رابط المصدر (مفتوح المصدر)", "Source Code Repository (Open Source)"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                        Text(
                            text = WirdUrls.SOURCE_REPO,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (colors.isDark) colors.accent else colors.accentDeep
                        )
                        val sourceLinkLabel = tr("رابط المصدر", "Source link")
                        val sourceLinkCopiedMsg = tr("تم نسخ رابط المصدر", "Source link copied")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WirdAccentButton(
                                text = tr("فتح المصدر", "Open Repo"),
                                icon = IslamicIcons.ShareArch,
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(WirdUrls.SOURCE_REPO))
                                    runCatching { context.startActivity(intent) }.onFailure {
                                        viewModel.copyToClipboard(
                                            sourceLinkLabel,
                                            WirdUrls.SOURCE_REPO,
                                            sourceLinkCopiedMsg
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_source_repo_button")
                            )
                            WirdSoftButton(
                                text = tr("نسخ الرابط", "Copy Link"),
                                icon = IslamicIcons.Copy,
                                onClick = {
                                    viewModel.copyToClipboard(
                                        sourceLinkLabel,
                                        WirdUrls.SOURCE_REPO,
                                        sourceLinkCopiedMsg
                                    )
                                },
                                modifier = Modifier.testTag("copy_source_repo_button")
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceStrong.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, colors.line)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isEn) "Type: $buildTypeLabel" else "النوع: $buildTypeLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.ink
                        )
                        Text(
                            text = if (isEn) "ID: ${BuildConfig.APPLICATION_ID}" else "المعرّف: ${BuildConfig.APPLICATION_ID}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                        Text(
                            text = if (isEn) "System: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
                            else "نظام الجهاز: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted
                        )
                        Text(
                            text = if (isEn) {
                                "Saved: ${ArabicFormatting.number(app.duaItems.size, lang)} duas · ${ArabicFormatting.number(app.quranFavorites.size, lang)} verses · ${ArabicFormatting.number(app.hadithFavorites.size, lang)} hadiths · ${ArabicFormatting.number(app.challenges.size, lang)} challenges · ${ArabicFormatting.number(app.ideaNotes.size, lang)} ideas · ${ArabicFormatting.number(app.shares.size, lang)} shares"
                            } else {
                                "بياناتك المحفوظة: ${ArabicFormatting.number(app.duaItems.size, lang)} دعاء · ${ArabicFormatting.number(app.quranFavorites.size, lang)} آية مفضلة · ${ArabicFormatting.number(app.hadithFavorites.size, lang)} حديث مفضل · ${ArabicFormatting.number(app.challenges.size, lang)} تحدٍ · ${ArabicFormatting.number(app.ideaNotes.size, lang)} مسودة · ${ArabicFormatting.number(app.shares.size, lang)} مشاركة"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.gold
                        )
                    }
                }
                val versionStatsLabel = tr("إحصائيات وِرد", "Wird stats")
                val versionStatsCopiedMsg = tr("تم نسخ إحصائيات الإصدار", "Version summary copied")
                WirdSoftButton(
                    text = tr("نسخ ملخص الإصدار", "Copy version summary"),
                    icon = IslamicIcons.Copy,
                    onClick = {
                        viewModel.copyToClipboard(
                            versionStatsLabel,
                            versionSummary,
                            versionStatsCopiedMsg
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("copy_version_stats_button")
                )
            }
        }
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
                imageVector = if (isExpanded) IslamicIcons.ChevronUp else IslamicIcons.ChevronDown,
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
