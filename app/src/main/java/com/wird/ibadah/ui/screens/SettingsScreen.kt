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
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    var widgetOpacity by remember { mutableIntStateOf(WirdWidgetPrefs.getOpacityPercent(context)) }
    var widgetTheme by remember { mutableStateOf(WirdWidgetPrefs.getThemeMode(context)) }
    var widgetTextScale by remember { mutableStateOf(WirdWidgetPrefs.getTextScale(context)) }
    var widgetShowBorder by remember { mutableStateOf(WirdWidgetPrefs.isShowBorder(context)) }
    var widgetShowVerseBadge by remember { mutableStateOf(WirdWidgetPrefs.isShowVerseBadge(context)) }
    var widgetShowShareButton by remember { mutableStateOf(WirdWidgetPrefs.isShowShareButton(context)) }
    var widgetShowResetButton by remember { mutableStateOf(WirdWidgetPrefs.isShowResetButton(context)) }
    val systemDark = isSystemInDarkTheme()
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

        // 4.5. Home Screen Widgets & Full Customization
        item {
            SettingsCard("الويدجات والشاشة الرئيسية", expanded["widgets"] == true, { expanded["widgets"] = !(expanded["widgets"] ?: false) }) {
                val previewDark = when (widgetTheme) {
                    "dark" -> true
                    "light" -> false
                    else -> systemDark
                }
                val previewAlpha = widgetOpacity / 100f
                val previewInk = if (previewDark) Color(0xFFF3F6F4) else Color(0xFF102420)
                val previewMuted = if (previewDark) Color(0xFFA9BCB5) else Color(0xFF4F6760)
                val previewAccent = if (previewDark) Color(0xFF8ED9C1) else Color(0xFF166153)
                val previewGold = if (previewDark) Color(0xFFDDBB72) else Color(0xFF936F24)
                val previewFontSp = when (widgetTextScale) {
                    "small" -> 13.sp
                    "large" -> 17.sp
                    else -> 15.sp
                }

                // Live Preview inside a subtle wallpaper-like backdrop so transparency is clearly visible
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1B3B38), Color(0xFF435D4F), Color(0xFF6B5A3C))
                            )
                        )
                        .padding(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = if (previewDark) Color(0xFF0D1E1B).copy(alpha = previewAlpha) else Color(0xFFF6F3EB).copy(alpha = previewAlpha),
                        border = if (widgetShowBorder) {
                            BorderStroke(1.dp, if (previewDark) Color(0x55DDBB72) else Color(0x44B59148))
                        } else null
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (widgetShowVerseBadge) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = previewGold.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = widgetVerseCategory.ifBlank { "معاينة حية" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = previewGold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "شفافية ${ArabicFormatting.number(100 - widgetOpacity)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = previewMuted
                                )
                            }
                            Text(
                                text = "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾",
                                fontSize = previewFontSp,
                                color = previewInk,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("سورة الرعد • ٢٨", style = MaterialTheme.typography.labelSmall, color = previewAccent)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (widgetShowShareButton) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(previewInk.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(IslamicIcons.ShareArch, contentDescription = null, tint = previewInk, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(previewInk.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(IslamicIcons.Heart, contentDescription = null, tint = previewInk, modifier = Modifier.size(14.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .background(Color(0xFF1F7464)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(IslamicIcons.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Transparency / Opacity slider
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("تعتيم خلفية الويدجت", style = MaterialTheme.typography.labelMedium, color = colors.gold)
                        Text("${ArabicFormatting.number(widgetOpacity)}%", style = MaterialTheme.typography.bodySmall, color = colors.ink)
                    }
                    Slider(
                        value = widgetOpacity.toFloat(),
                        onValueChange = { widgetOpacity = it.toInt() },
                        onValueChangeFinished = { viewModel.setWidgetOpacityPercent(widgetOpacity) },
                        valueRange = 0f..100f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.accent,
                            activeTrackColor = colors.accent
                        ),
                        modifier = Modifier.testTag("widget_opacity_slider")
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("شفاف ١٥٪" to 15, "زجاجي ٤٥٪" to 45, "متوازن ٨٠٪" to 80, "معتم ١٠٠٪" to 100).forEach { (label, presetValue) ->
                            WirdFilterChip(
                                label = label,
                                selected = kotlin.math.abs(widgetOpacity - presetValue) <= 5,
                                onClick = {
                                    widgetOpacity = presetValue
                                    viewModel.setWidgetOpacityPercent(presetValue)
                                }
                            )
                        }
                    }
                }

                // Widget theme mode
                Text("مظهر الويدجت", style = MaterialTheme.typography.labelMedium, color = colors.gold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WirdFilterChip("تلقائي", selected = widgetTheme == "auto", onClick = {
                        widgetTheme = "auto"
                        viewModel.setWidgetThemeMode("auto")
                    })
                    WirdFilterChip("داكن زجاجي", selected = widgetTheme == "dark", onClick = {
                        widgetTheme = "dark"
                        viewModel.setWidgetThemeMode("dark")
                    })
                    WirdFilterChip("فاتح عاجي", selected = widgetTheme == "light", onClick = {
                        widgetTheme = "light"
                        viewModel.setWidgetThemeMode("light")
                    })
                }

                // Text size
                Text("حجم خط الويدجت", style = MaterialTheme.typography.labelMedium, color = colors.gold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WirdFilterChip("صغير", selected = widgetTextScale == "small", onClick = {
                        widgetTextScale = "small"
                        viewModel.setWidgetTextScale("small")
                    })
                    WirdFilterChip("عادي", selected = widgetTextScale == "normal", onClick = {
                        widgetTextScale = "normal"
                        viewModel.setWidgetTextScale("normal")
                    })
                    WirdFilterChip("كبير", selected = widgetTextScale == "large", onClick = {
                        widgetTextScale = "large"
                        viewModel.setWidgetTextScale("large")
                    })
                }

                // Visibility & layout switches
                WidgetToggleRow("إظهار الإطار الذهبي حول الويدجت", widgetShowBorder) {
                    widgetShowBorder = it
                    viewModel.setWidgetShowBorder(it)
                }
                WidgetToggleRow("إظهار شارة التصنيف في ويدجت الآية", widgetShowVerseBadge) {
                    widgetShowVerseBadge = it
                    viewModel.setWidgetShowVerseBadge(it)
                }
                WidgetToggleRow("إظهار زر المشاركة في ويدجت الآية", widgetShowShareButton) {
                    widgetShowShareButton = it
                    viewModel.setWidgetShowShareButton(it)
                }
                WidgetToggleRow("إظهار زر التصفير في المسبحة", widgetShowResetButton) {
                    widgetShowResetButton = it
                    viewModel.setWidgetShowResetButton(it)
                }
                WidgetToggleRow("عرض الأدعية المهمة والمفضلة فقط", widgetDuaImportantOnly) {
                    widgetDuaImportantOnly = it
                    viewModel.setWidgetDuaImportantOnly(it)
                }

                // Pin buttons
                Text("إضافة الويدجات للشاشة الرئيسية", style = MaterialTheme.typography.labelMedium, color = colors.gold)
                Text(
                    text = "الأزرار تعمل مباشرة داخل الويدجت، والضغط على النص لا يفتح التطبيق.",
                    style = MaterialTheme.typography.labelSmall,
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

@Composable
private fun WidgetToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalWirdColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.ink,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
