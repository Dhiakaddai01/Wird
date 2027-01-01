package com.wird.ibadah.widget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wird.ibadah.R
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.ui.theme.WirdTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Lightweight floating iOS 27 Liquid Glass popover shown when tapping the three-dots (⋯)
 * button on any home-screen widget. Strictly configures ONLY that single widget without
 * opening the full Wird application.
 */
class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val rawType = intent?.getStringExtra(WirdWidgetKeys.EXTRA_WIDGET_TYPE).orEmpty()
        val widgetType = when (rawType) {
            WirdWidgetPrefs.TYPE_VERSE,
            WirdWidgetPrefs.TYPE_DUA,
            WirdWidgetPrefs.TYPE_DHIKR,
            WirdWidgetPrefs.TYPE_UNIFIED -> rawType
            else -> WirdWidgetPrefs.TYPE_VERSE
        }

        setContent {
            val systemDark = isSystemInDarkTheme()
            var themeMode by remember { mutableStateOf(WirdWidgetPrefs.getThemeMode(this, widgetType)) }
            val sheetDark = when (themeMode) {
                "dark" -> true
                "light" -> false
                else -> systemDark
            }
            WirdTheme(themePreference = if (sheetDark) "dark" else "light") {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    WidgetConfigPopover(
                        widgetType = widgetType,
                        themeMode = themeMode,
                        onThemeModeChanged = { next ->
                            themeMode = next
                            WirdWidgetPrefs.setThemeMode(this, next, widgetType)
                        },
                        onDismiss = { finish() }
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetConfigPopover(
    widgetType: String,
    themeMode: String,
    onThemeModeChanged: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> systemDark
    }

    var opacity by remember { mutableIntStateOf(WirdWidgetPrefs.getOpacityPercent(context, widgetType)) }
    var textScale by remember { mutableStateOf(WirdWidgetPrefs.getTextScale(context, widgetType)) }
    var showBorder by remember { mutableStateOf(WirdWidgetPrefs.isShowBorder(context, widgetType)) }
    var showRef by remember { mutableStateOf(WirdWidgetPrefs.isShowSurahRef(context, widgetType)) }
    var aura by remember { mutableStateOf(WirdWidgetPrefs.getDhikrAura(context, widgetType)) }
    var maxChars by remember { mutableIntStateOf(WirdWidgetPrefs.getVerseMaxChars(context)) }
    var verseCategory by remember { mutableStateOf(WirdWidgetPrefs.getVerseCategory(context)) }
    var duaImportantOnly by remember { mutableStateOf(WirdWidgetPrefs.isDuaImportantOnly(context)) }
    var unifiedMode by remember { mutableStateOf(WirdWidgetPrefs.getUnifiedMode(context)) }
    var previewTick by remember { mutableIntStateOf(0) }
    var resetConfirmed by remember { mutableStateOf(false) }

    val categories = remember { WirdWidgetDataLoader.getVerseCategories(context) }
    val verseSnap = remember(previewTick, verseCategory, maxChars) {
        WirdWidgetDataLoader.currentVerseSnapshot(context)
    }
    val duaSnap = remember(previewTick, duaImportantOnly) {
        WirdWidgetDataLoader.currentDuaSnapshot(context)
    }
    val dhikrSnap = remember(previewTick) {
        WirdWidgetDataLoader.currentDhikrSnapshot(context)
    }

    fun pushUpdate() {
        previewTick++
        scope.launch { WirdWidgetUpdater.updateAll(context) }
    }

    val accentColor = when (aura) {
        "gold" -> if (isDark) Color(0xFFE7C980) else Color(0xFF9A7120)
        "teal" -> if (isDark) Color(0xFF8CDCE8) else Color(0xFF1A6B78)
        else -> if (isDark) Color(0xFF8FE0C4) else Color(0xFF166153)
    }
    val sheetBg = if (isDark) {
        Brush.verticalGradient(
            listOf(Color(0xF0152524), Color(0xF20D1A1A))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xF5FCFBF7), Color(0xF5F1EFE9))
        )
    }
    val sheetBorder = if (isDark) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), accentColor.copy(alpha = 0.22f), Color.White.copy(alpha = 0.08f)))
    } else {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.90f), accentColor.copy(alpha = 0.24f), Color.Black.copy(alpha = 0.08f)))
    }
    val inkColor = if (isDark) Color(0xFFF5F8F7) else Color(0xFF102421)
    val mutedColor = if (isDark) Color(0xFFAEBEB9) else Color(0xFF4F665F)

    val title = when (widgetType) {
        WirdWidgetPrefs.TYPE_VERSE -> "إعدادات ويدجت الآية"
        WirdWidgetPrefs.TYPE_DUA -> "إعدادات ويدجت الدعاء"
        WirdWidgetPrefs.TYPE_DHIKR -> "إعدادات المسبحة العامة"
        else -> "إعدادات ويدجت وِردي الآن"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = {
                    scope.launch { WirdWidgetUpdater.updateAll(context) }
                    onDismiss()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(sheetBg)
                .border(1.2.dp, sheetBorder, RoundedCornerShape(30.dp))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = { /* absorb clicks inside sheet */ }
                )
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 10.dp, top = 14.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = inkColor,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "تُطبَّق على هذا الويدجت فقط",
                            style = MaterialTheme.typography.bodySmall.copy(color = mutedColor)
                        )
                    }
                    IconButton(
                        onClick = {
                            scope.launch { WirdWidgetUpdater.updateAll(context) }
                            onDismiss()
                        },
                        modifier = Modifier.testTag("widget_config_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق",
                            tint = mutedColor
                        )
                    }
                }

                // Scrollable body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Live Liquid Glass Preview
                    val previewBitmap = remember(isDark, opacity, showBorder) {
                        WidgetPalette.renderGlassCardBitmap(
                            isDark = isDark,
                            opacityPercent = opacity,
                            showBorder = showBorder,
                            widthPx = 340,
                            heightPx = 150,
                            cornerRadiusPx = 46f
                        )
                    }
                    val previewOrb = remember(dhikrSnap.counter.count, isDark, aura) {
                        WidgetPalette.renderDhikrOrbBitmap(
                            totalCount = dhikrSnap.counter.count,
                            isDark = isDark,
                            aura = aura,
                            sizePx = 160
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    if (isDark) listOf(Color(0xFF0A171C), Color(0xFF183634), Color(0xFF284339))
                                    else listOf(Color(0xFFBFD4CF), Color(0xFFE0DDD1), Color(0xFFCCE0DC))
                                )
                            )
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = "معاينة خلفية الويدجت",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )
                            when (widgetType) {
                                WirdWidgetPrefs.TYPE_DHIKR -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(68.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                bitmap = previewOrb.asImageBitmap(),
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Text(
                                                text = ArabicFormatting.number(dhikrSnap.counter.count),
                                                color = inkColor,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 18.sp
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = "المسبحة العامة",
                                                color = inkColor,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                            Text(
                                                text = "اليوم ${ArabicFormatting.number(dhikrSnap.todayTotal)}",
                                                color = mutedColor,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                }
                                WirdWidgetPrefs.TYPE_DUA -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = duaSnap.displayText,
                                            color = inkColor,
                                            fontSize = (12f * scaleFactorFor(textScale)).sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = accentColor.copy(alpha = if (isDark) 0.28f else 0.16f)
                                        ) {
                                            Text(
                                                text = if (duaSnap.isMarkedRead) "تراجع" else "تمت القراءة",
                                                color = accentColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = "﴿${verseSnap.verse.text.trim()}﴾",
                                            color = inkColor,
                                            fontSize = (12f * scaleFactorFor(textScale)).sp,
                                            fontWeight = FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (showRef || widgetType == WirdWidgetPrefs.TYPE_UNIFIED) {
                                            Text(
                                                text = "سورة ${verseSnap.verse.surah} • ${ArabicFormatting.number(verseSnap.verse.ayah)}",
                                                color = accentColor,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Transparency / Opacity Slider
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("شفافية الزجاج", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("${ArabicFormatting.number(opacity)}٪", color = accentColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        Slider(
                            value = opacity.toFloat(),
                            onValueChange = { raw ->
                                opacity = raw.roundToInt().coerceIn(0, 100)
                                WirdWidgetPrefs.setOpacityPercent(context, opacity, widgetType)
                            },
                            onValueChangeFinished = { pushUpdate() },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor
                            ),
                            modifier = Modifier.testTag("widget_config_opacity_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "شفاف" to 15,
                                "زجاجي" to 45,
                                "متوازن" to 82,
                                "معتم" to 100
                            ).forEach { (label, preset) ->
                                OptionChip(
                                    label = label,
                                    selected = kotlin.math.abs(opacity - preset) <= 3,
                                    accent = accentColor,
                                    isDark = isDark,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        opacity = preset
                                        WirdWidgetPrefs.setOpacityPercent(context, preset, widgetType)
                                        pushUpdate()
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = inkColor.copy(alpha = 0.08f))

                    // Theme & Text Scale
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("مظهر الويدجت", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("auto" to "تلقائي", "dark" to "داكن", "light" to "فاتح").forEach { (mode, label) ->
                                OptionChip(
                                    label = label,
                                    selected = themeMode == mode,
                                    accent = accentColor,
                                    isDark = isDark,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onThemeModeChanged(mode)
                                        pushUpdate()
                                    }
                                )
                            }
                        }
                        if (widgetType != WirdWidgetPrefs.TYPE_DHIKR) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text("حجم الخط", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("small" to "صغير", "normal" to "عادي", "large" to "كبير").forEach { (scale, label) ->
                                    OptionChip(
                                        label = label,
                                        selected = textScale == scale,
                                        accent = accentColor,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            textScale = scale
                                            WirdWidgetPrefs.setTextScale(context, scale, widgetType)
                                            pushUpdate()
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Glass border switch
                    ConfigSwitchRow(
                        title = "حدود الزجاج المضيئة",
                        checked = showBorder,
                        inkColor = inkColor,
                        accent = accentColor,
                        onCheckedChange = { checked ->
                            showBorder = checked
                            WirdWidgetPrefs.setShowBorder(context, checked, widgetType)
                            pushUpdate()
                        }
                    )

                    // ---- Per-Widget Specialized Controls ----
                    when (widgetType) {
                        WirdWidgetPrefs.TYPE_VERSE -> {
                            HorizontalDivider(color = inkColor.copy(alpha = 0.08f))
                            ConfigSwitchRow(
                                title = "إظهار اسم السورة ورقم الآية",
                                checked = showRef,
                                inkColor = inkColor,
                                accent = accentColor,
                                onCheckedChange = { checked ->
                                    showRef = checked
                                    WirdWidgetPrefs.setShowSurahRef(context, checked, widgetType)
                                    pushUpdate()
                                }
                            )
                            Text("طول الآيات المعروضة", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    85 to "قصيرة جداً",
                                    125 to "قصيرة",
                                    175 to "متوسطة"
                                ).forEach { (limit, label) ->
                                    OptionChip(
                                        label = label,
                                        selected = maxChars == limit,
                                        accent = accentColor,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            maxChars = limit
                                            WirdWidgetPrefs.setVerseMaxChars(context, limit)
                                            pushUpdate()
                                        }
                                    )
                                }
                            }
                            Text("موضوع الآيات", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OptionChip(
                                    label = "الكل",
                                    selected = verseCategory.isBlank(),
                                    accent = accentColor,
                                    isDark = isDark,
                                    onClick = {
                                        verseCategory = ""
                                        WirdWidgetPrefs.setVerseCategory(context, "")
                                        pushUpdate()
                                    }
                                )
                                categories.forEach { cat ->
                                    OptionChip(
                                        label = cat,
                                        selected = verseCategory == cat,
                                        accent = accentColor,
                                        isDark = isDark,
                                        onClick = {
                                            verseCategory = cat
                                            WirdWidgetPrefs.setVerseCategory(context, cat)
                                            pushUpdate()
                                        }
                                    )
                                }
                            }
                        }

                        WirdWidgetPrefs.TYPE_DUA -> {
                            HorizontalDivider(color = inkColor.copy(alpha = 0.08f))
                            ConfigSwitchRow(
                                title = "الأدعية المهمة والمفضلة فقط",
                                checked = duaImportantOnly,
                                inkColor = inkColor,
                                accent = accentColor,
                                onCheckedChange = { checked ->
                                    duaImportantOnly = checked
                                    WirdWidgetPrefs.setDuaImportantOnly(context, checked)
                                    pushUpdate()
                                }
                            )
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        withContext(Dispatchers.IO) { WirdWidgetDataLoader.advanceDua(context) }
                                        pushUpdate()
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_widget_next),
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("عرض الدعاء التالي", color = inkColor)
                            }
                        }

                        WirdWidgetPrefs.TYPE_DHIKR -> {
                            HorizontalDivider(color = inkColor.copy(alpha = 0.08f))
                            Text("هالة الكرة الزجاجية", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    Triple("emerald", "زمردي", Color(0xFF39B996)),
                                    Triple("gold", "ذهبي", Color(0xFFD9B258)),
                                    Triple("teal", "فيروزي", Color(0xFF3CB5C7))
                                ).forEach { (id, label, swatch) ->
                                    AuraSwatchChip(
                                        label = label,
                                        swatch = swatch,
                                        selected = aura == id,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            aura = id
                                            WirdWidgetPrefs.setDhikrAura(context, id, widgetType)
                                            pushUpdate()
                                        }
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("إجمالي المسبحة المحفوظ", color = mutedColor, fontSize = 11.sp)
                                        Text(
                                            text = "${ArabicFormatting.number(dhikrSnap.lifetimeTotal)} تسبيحة",
                                            color = inkColor,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                    Text(
                                        text = "اليوم ${ArabicFormatting.number(dhikrSnap.todayTotal)}",
                                        color = accentColor,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    if (!resetConfirmed) {
                                        resetConfirmed = true
                                    } else {
                                        resetConfirmed = false
                                        scope.launch {
                                            WirdWidgetUpdater.resetGeneralCounterDisplay(context)
                                            previewTick++
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("widget_config_reset_dhikr")
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_widget_reset),
                                    contentDescription = null,
                                    tint = if (resetConfirmed) MaterialTheme.colorScheme.error else mutedColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (resetConfirmed) "اضغط مجدداً لتصفير العداد الظاهر فقط" else "تصفير العداد الظاهر (مع حفظ الإجمالي)",
                                    color = if (resetConfirmed) MaterialTheme.colorScheme.error else inkColor,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        WirdWidgetPrefs.TYPE_UNIFIED -> {
                            HorizontalDivider(color = inkColor.copy(alpha = 0.08f))
                            Text("المحتوى المعروض", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("verse" to "آية قصيرة", "dua" to "دعاء").forEach { (m, label) ->
                                    OptionChip(
                                        label = label,
                                        selected = unifiedMode == m,
                                        accent = accentColor,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            unifiedMode = m
                                            WirdWidgetPrefs.setUnifiedMode(context, m)
                                            pushUpdate()
                                        }
                                    )
                                }
                            }
                            Text("لون الهالة", color = inkColor, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    Triple("emerald", "زمردي", Color(0xFF39B996)),
                                    Triple("gold", "ذهبي", Color(0xFFD9B258)),
                                    Triple("teal", "فيروزي", Color(0xFF3CB5C7))
                                ).forEach { (id, label, swatch) ->
                                    AuraSwatchChip(
                                        label = label,
                                        swatch = swatch,
                                        selected = aura == id,
                                        isDark = isDark,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            aura = id
                                            WirdWidgetPrefs.setDhikrAura(context, id, widgetType)
                                            pushUpdate()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Done button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                WirdWidgetUpdater.updateAll(context)
                                onDismiss()
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = if (isDark) Color(0xFF0A1D1B) else Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("widget_config_done")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تم", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}

private fun scaleFactorFor(scale: String): Float = when (scale) {
    "small" -> 0.88f
    "large" -> 1.14f
    else -> 1.0f
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    accent: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = when {
        selected -> accent.copy(alpha = if (isDark) 0.24f else 0.16f)
        isDark -> Color.White.copy(alpha = 0.06f)
        else -> Color.Black.copy(alpha = 0.045f)
    }
    val borderColor = if (selected) accent.copy(alpha = 0.65f) else Color.Transparent
    val textColor = when {
        selected -> accent
        isDark -> Color(0xFFDCE5E2)
        else -> Color(0xFF283E3A)
    }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun AuraSwatchChip(
    label: String,
    swatch: Color,
    selected: Boolean,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (selected) swatch.copy(alpha = if (isDark) 0.24f else 0.16f)
    else if (isDark) Color.White.copy(alpha = 0.06f)
    else Color.Black.copy(alpha = 0.045f)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, if (selected) swatch.copy(alpha = 0.72f) else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(swatch)
            )
            Text(
                text = label,
                color = if (isDark) Color(0xFFF0F5F3) else Color(0xFF152925),
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ConfigSwitchRow(
    title: String,
    checked: Boolean,
    inkColor: Color,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = inkColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent
            )
        )
    }
}
