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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.wird.ibadah.BuildConfig
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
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
import com.wird.ibadah.widget.DhikrWidgetReceiver
import com.wird.ibadah.widget.DuaWidgetReceiver
import com.wird.ibadah.widget.UnifiedWirdWidgetReceiver
import com.wird.ibadah.widget.VerseWidgetReceiver
import com.wird.ibadah.widget.WirdWidgetPrefs
import com.wird.ibadah.widget.WirdWidgetUpdater

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val prefs = state.appState.preferences
    val notif = prefs.notificationSettings

    val context = LocalContext.current
    val expanded = remember {
        mutableStateMapOf(
            "appearance" to true,
            "widgets" to true,
            "haptics" to false,
            "notifications" to true,
            "home" to false,
            "version" to true
        )
    }
    var widgetVerseCategory by remember { mutableStateOf(WirdWidgetPrefs.getVerseCategory(context)) }
    var widgetDuaImportantOnly by remember { mutableStateOf(WirdWidgetPrefs.isDuaImportantOnly(context)) }
    val canPinWidgets = remember { WirdWidgetUpdater.isPinSupported(context) }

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
                eyebrow = "التخصيص والتنبيهات",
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
                    WirdFilterChip("تلقائي", selected = prefs.theme == "system", onClick = { viewModel.updatePreferences(syncWorkers = false) { it.copy(theme = "system") } })
                    WirdFilterChip("فاتح (عاجي)", selected = prefs.theme == "light", onClick = { viewModel.updatePreferences(syncWorkers = false) { it.copy(theme = "light") } })
                    WirdFilterChip("داكن (أوبسيديان)", selected = prefs.theme == "dark", onClick = { viewModel.updatePreferences(syncWorkers = false) { it.copy(theme = "dark") } })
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
                        onCheckedChange = { enabled -> viewModel.updatePreferences(syncWorkers = false) { it.copy(haptics = enabled) } }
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
                            viewModel.updatePreferences(syncWorkers = true) { it.copy(notificationSettings = notif.copy(enabled = on)) }
                        }
                    )
                }
                WirdSoftButton(
                    text = "إرسال إشعار تجريبي",
                    icon = IslamicIcons.DomeBell,
                    onClick = { viewModel.sendTestNotification() },
                    modifier = Modifier.fillMaxWidth()
                )
                listOf("dhikr" to "الأذكار", "dua" to "الأدعية").forEach { (key, label) ->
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
                                Text("إشعارات $label", style = MaterialTheme.typography.titleSmall, color = colors.ink)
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
                                Text("تكرار دوري تلقائي", style = MaterialTheme.typography.bodySmall, color = colors.muted)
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
                                label = "عنوان تنبيه $label"
                            )
                            WirdTextField(
                                value = cat.body,
                                onValueChange = { v ->
                                    val nextCats = notif.categories + (key to cat.copy(body = v))
                                    viewModel.updatePreferences(syncWorkers = false) { it.copy(notificationSettings = notif.copy(categories = nextCats)) }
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
                    WirdFilterChip("الترتيب الافتراضي", selected = prefs.homeSort != "manual", onClick = { viewModel.updatePreferences(syncWorkers = false) { it.copy(homeSort = "default") } })
                    WirdFilterChip("ترتيب يدوي", selected = prefs.homeSort == "manual", onClick = { viewModel.updatePreferences(syncWorkers = false) { it.copy(homeSort = "manual") } })
                }
                Text("الأقسام الظاهرة", style = MaterialTheme.typography.labelMedium, color = colors.muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WirdRoute.enabledEntries.filter { it != WirdRoute.HOME && it != WirdRoute.SETTINGS }.forEach { r ->
                        val active = r.id in prefs.homeSections
                        WirdFilterChip(
                            label = r.label,
                            selected = active,
                            onClick = {
                                val next = if (active) prefs.homeSections - r.id else prefs.homeSections + r.id
                                viewModel.updatePreferences(syncWorkers = false) { it.copy(homeSections = next) }
                            }
                        )
                    }
                }
                if (prefs.homeSort == "manual") {
                    Text("الترتيب اليدوي", style = MaterialTheme.typography.labelMedium, color = colors.gold)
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
                            Text(route.label, style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                            Row {
                                IconButton(onClick = { viewModel.moveHomeSection(id, -1) }) {
                                    Icon(IslamicIcons.ArrowUp, contentDescription = "تحريك لأعلى", tint = colors.accent)
                                }
                                IconButton(onClick = { viewModel.moveHomeSection(id, +1) }) {
                                    Icon(IslamicIcons.ArrowDown, contentDescription = "تحريك لأسفل", tint = colors.accent)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4.5. Home Screen Widgets
        item {
            SettingsCard("الويدجات والشاشة الرئيسية", expanded["widgets"] == true, { expanded["widgets"] = !(expanded["widgets"] ?: false) }) {
                Text(
                    text = "أضف ويدجات وِرد التفاعلية إلى الشاشة الرئيسية للتسبيح وقراءة الأدعية والآيات بمزامنة لحظية.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted
                )
                val widgetEntries = listOf(
                    Triple("آية للقلب", "٤×٢ • تبديل ومفضلة ومشاركة", VerseWidgetReceiver::class.java),
                    Triple("دعاء اللحظة", "٢×٢ أو ٤×٢ • تسجيل القراءة مباشرة", DuaWidgetReceiver::class.java),
                    Triple("المسبحة السريعة", "٢×٢ حلقة أو ٤×١ شريط • تسبيح فوري", DhikrWidgetReceiver::class.java),
                    Triple("وِردي الآن (الشامل)", "٤×٢ • آية/دعاء + شريط تسبيح", UnifiedWirdWidgetReceiver::class.java)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    widgetEntries.forEachIndexed { idx, (label, desc, receiver) ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceStrong.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, colors.line)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(label, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                    Text(desc, style = MaterialTheme.typography.labelSmall, color = colors.muted)
                                }
                                WirdSoftButton(
                                    text = "إضافة",
                                    onClick = {
                                        val ok = WirdWidgetUpdater.pinWidget(context, receiver)
                                        if (!ok) {
                                            viewModel.showToast("أضف الويدجت بالضغط مطولاً على الشاشة الرئيسية ← الويدجات.")
                                        }
                                    },
                                    enabled = canPinWidgets,
                                    modifier = Modifier.testTag("pin_widget_$idx")
                                )
                            }
                        }
                    }
                }

                // Dua widget preference toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "عرض الأدعية المهمة والمفضلة فقط في ويدجت الدعاء",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.ink,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = widgetDuaImportantOnly,
                        onCheckedChange = { enabled ->
                            widgetDuaImportantOnly = enabled
                            viewModel.setWidgetDuaImportantOnly(enabled)
                        }
                    )
                }

                // Verse widget category selector
                if (state.thematicGroups.isNotEmpty()) {
                    Text("تصنيف ويدجت الآيات", style = MaterialTheme.typography.labelMedium, color = colors.gold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WirdFilterChip(
                            label = "الكل",
                            selected = widgetVerseCategory.isBlank(),
                            onClick = {
                                widgetVerseCategory = ""
                                viewModel.setWidgetVerseCategory("")
                            }
                        )
                        state.thematicGroups.forEach { group ->
                            WirdFilterChip(
                                label = group.category,
                                selected = widgetVerseCategory == group.category,
                                onClick = {
                                    widgetVerseCategory = group.category
                                    viewModel.setWidgetVerseCategory(group.category)
                                }
                            )
                        }
                    }
                }

                WirdAccentButton(
                    text = "تحديث جميع الويدجات الآن",
                    icon = IslamicIcons.Refresh,
                    onClick = { viewModel.refreshAllWidgets() },
                    modifier = Modifier.fillMaxWidth().testTag("refresh_widgets_button")
                )
            }
        }

        // 5. App Version & Release Statistics
        item {
            val app = state.appState
            val totalVerses = state.thematicGroups.sumOf { it.verses.size }
            val totalHadiths = state.hadithCatalog.categories.sumOf { it.hadiths.size } + app.hadithsCustom.size
            val totalDhikr = app.dhikrCounters.sumOf { it.total.coerceAtLeast(0) }
            val enabledSections = WirdRoute.enabledEntries.size
            val buildTypeLabel = if (BuildConfig.DEBUG) "تطوير (Debug)" else "إصدار نهائي (Release)"
            val versionSummary = buildString {
                appendLine("وِرد — الإصدار ${BuildConfig.VERSION_NAME} (بناء ${BuildConfig.VERSION_CODE})")
                appendLine("المعرّف: ${BuildConfig.APPLICATION_ID}")
                appendLine("البيئة: $buildTypeLabel · Android API ${Build.VERSION.SDK_INT}")
                appendLine("الأقسام المفعّلة: $enabledSections")
                appendLine("الآيات المنتقاة: $totalVerses · الأحاديث: $totalHadiths")
                append("سجلاتك: ${app.dhikrCounters.size} عداد ذكر ($totalDhikr تسبيحة) · ${app.duaItems.size} دعاء · ${app.quranFavorites.size} آية مفضلة · ${app.hadithFavorites.size} حديث مفضل · ${app.challenges.size} تحدٍ · ${app.shares.size} مشاركة")
            }

            SettingsCard("إحصائيات إصدار التطبيق", expanded["version"] == true, { expanded["version"] = !(expanded["version"] ?: false) }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile("v${BuildConfig.VERSION_NAME}", "رقم الإصدار", Modifier.weight(1f), highlightGold = true)
                    WirdStatTile(ArabicFormatting.number(BuildConfig.VERSION_CODE), "رقم البناء", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.number(totalVerses), "الآيات الموثّقة", Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(totalHadiths), "الأحاديث النبوية", Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WirdStatTile(ArabicFormatting.number(enabledSections), "الأقسام المفعّلة", Modifier.weight(1f))
                    WirdStatTile(ArabicFormatting.number(totalDhikr), "إجمالي التسبيحات", Modifier.weight(1f), highlightGold = true)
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
                        Text("النوع: $buildTypeLabel", style = MaterialTheme.typography.bodySmall, color = colors.ink)
                        Text("المعرّف: ${BuildConfig.APPLICATION_ID}", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                        Text("نظام الجهاز: Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", style = MaterialTheme.typography.bodySmall, color = colors.muted)
                        Text(
                            "بياناتك المحفوظة: ${ArabicFormatting.number(app.duaItems.size)} دعاء · ${ArabicFormatting.number(app.quranFavorites.size)} آية مفضلة · ${ArabicFormatting.number(app.hadithFavorites.size)} حديث مفضل · ${ArabicFormatting.number(app.challenges.size)} تحدٍ · ${ArabicFormatting.number(app.ideaNotes.size)} مسودة · ${ArabicFormatting.number(app.shares.size)} مشاركة",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.gold
                        )
                    }
                }
                WirdSoftButton(
                    text = "نسخ ملخص الإصدار",
                    icon = IslamicIcons.Copy,
                    onClick = { viewModel.copyToClipboard("إحصائيات وِرد", versionSummary, "تم نسخ إحصائيات الإصدار") },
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
