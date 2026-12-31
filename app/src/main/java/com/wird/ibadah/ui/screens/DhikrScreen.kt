package com.wird.ibadah.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wird.ibadah.R
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.model.DhikrCounter
import com.wird.ibadah.ui.components.DhikrEditDialog
import com.wird.ibadah.ui.components.IslamicDivider
import com.wird.ibadah.ui.components.IslamicStarMedallion
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdAnimatedCounterText
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdProgressMeter
import com.wird.ibadah.ui.components.WirdSectionBanner
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.WirdStatTile
import com.wird.ibadah.ui.components.liquidSpringPress
import com.wird.ibadah.ui.theme.AmiriFontFamily
import com.wird.ibadah.ui.theme.LocalWirdColors
import com.wird.ibadah.ui.theme.drawRubElHizb
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DhikrScreen(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedCounterId by remember { mutableStateOf<String?>(null) }
    val counters = state.appState.dhikrCounters
    val todayTotal = state.appState.dhikrDailyTotals[ArabicFormatting.todayKey()] ?: 0
    val allTotal = counters.sumOf { it.total.coerceAtLeast(0) }
    val activeCounter = counters.firstOrNull { it.id == selectedCounterId }
        ?: counters.firstOrNull { it.count < it.goal.coerceAtLeast(1) }
        ?: counters.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dhikr_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            WirdSectionBanner(
                imageRes = R.drawable.section_dhikr_beads,
                eyebrow = "تسبيح وذكر",
                title = "المسبحة اليومية",
                subtitle = "اضغط داخل حلقة المسبحة أو على أي بطاقة للتسبيح بسلاسة وخشوع.",
                creditLabel = "Wikimedia Commons — Tasbih Beads",
                creditUrl = "https://commons.wikimedia.org/wiki/Category:Prayer_beads",
                trailingAction = {
                    WirdAccentButton(
                        text = "إضافة",
                        icon = Icons.Outlined.Add,
                        onClick = { showAddDialog = true },
                        modifier = Modifier.testTag("dhikr_add_button")
                    )
                }
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WirdStatTile(
                    value = ArabicFormatting.number(todayTotal),
                    label = "تسبيحات اليوم",
                    modifier = Modifier.weight(1f)
                )
                WirdStatTile(
                    value = ArabicFormatting.number(allTotal),
                    label = "المجموع التراكمي",
                    highlightGold = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (activeCounter != null) {
            item {
                InteractiveTasbihMedallion(
                    counter = activeCounter,
                    onTap = {
                        selectedCounterId = activeCounter.id
                        if (activeCounter.count < activeCounter.goal.coerceAtLeast(1)) {
                            viewModel.changeDhikrCount(activeCounter.id, +1)
                        }
                    }
                )
            }
        }

        item {
            IslamicDivider()
        }

        if (counters.isEmpty()) {
            item {
                WirdEmptyState(
                    icon = Icons.Outlined.RadioButtonChecked,
                    title = "لا توجد أذكار بعد",
                    subtitle = "أضف أول تسبيح لمتابعة وردك اليومي."
                )
            }
        } else {
            items(counters, key = { it.id }) { counter ->
                val goal = counter.goal.coerceAtLeast(1)
                val done = counter.count >= goal
                val progress = counter.count.toFloat() / goal.toFloat()
                val hasReminder = state.appState.reminders.any { it.kind == "dhikr" && it.itemId == counter.id && it.enabled }
                val isSelected = activeCounter?.id == counter.id
                val cardShape = RoundedCornerShape(24.dp)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidSpringPress(0.975f)
                        .shadow(
                            elevation = if (isSelected) 10.dp else 5.dp,
                            shape = cardShape,
                            ambientColor = Color(0x44000000),
                            spotColor = if (done) colors.gold.copy(alpha = 0.28f) else colors.accent.copy(alpha = 0.18f)
                        )
                        .clip(cardShape)
                        .background(Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom)))
                        .border(
                            width = if (isSelected || done) 1.3.dp else 1.dp,
                            brush = Brush.linearGradient(
                                when {
                                    done -> listOf(colors.gold.copy(alpha = 0.85f), colors.gold.copy(alpha = 0.25f))
                                    isSelected -> listOf(colors.accent.copy(alpha = 0.72f), colors.glassRimBottom)
                                    else -> listOf(colors.glassRimTop, colors.glassRimBottom)
                                }
                            ),
                            shape = cardShape
                        )
                        .combinedClickable(
                            onClick = {
                                selectedCounterId = counter.id
                                viewModel.changeDhikrCount(counter.id, +1)
                            },
                            onLongClick = { viewModel.openContextMenu("counter", counter.id) }
                        )
                        .testTag("dhikr_card_${counter.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IslamicStarMedallion(
                                    size = 14.dp,
                                    color = if (done) colors.gold else (if (isSelected) colors.accent else colors.muted),
                                    filled = done || isSelected
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(counter.name, style = MaterialTheme.typography.titleLarge, color = colors.ink)
                                    Text(
                                        text = "الإجمالي: ${ArabicFormatting.number(counter.total)} · الهدف: ${ArabicFormatting.number(goal)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.muted
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.openReminderDialog("dhikr", counter.id) }) {
                                    Icon(
                                        Icons.Outlined.Notifications,
                                        contentDescription = "تذكير",
                                        tint = if (hasReminder) colors.gold else colors.muted
                                    )
                                }
                                IconButton(onClick = { viewModel.openContextMenu("counter", counter.id) }) {
                                    Icon(Icons.Outlined.MoreVert, contentDescription = "خيارات الذكر", tint = colors.muted)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            WirdAnimatedCounterText(
                                text = "${ArabicFormatting.number(counter.count)} / ${ArabicFormatting.number(goal)}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = if (done) colors.gold else (if (colors.isDark) colors.accent else colors.accentDeep)
                            )
                            if (done) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    IslamicStarMedallion(size = 11.dp, color = colors.gold, filled = true)
                                    Text("اكتمل الهدف", style = MaterialTheme.typography.labelMedium, color = colors.gold)
                                }
                            }
                        }

                        WirdProgressMeter(
                            progress = progress,
                            fillColor = if (done) colors.gold else colors.accentDeep
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WirdAccentButton(
                                text = if (done) "مكتمل" else "+١ تسبيح",
                                enabled = !done,
                                onClick = {
                                    selectedCounterId = counter.id
                                    viewModel.changeDhikrCount(counter.id, +1)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dhikr_plus_${counter.id}")
                            )
                            WirdSoftButton(
                                text = "تراجع",
                                icon = Icons.AutoMirrored.Outlined.Undo,
                                enabled = counter.count > 0,
                                onClick = { viewModel.changeDhikrCount(counter.id, -1) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        DhikrEditDialog(
            initial = null,
            onSave = { name, goal -> viewModel.addOrEditDhikr(name, goal) },
            onDismiss = { showAddDialog = false }
        )
    }
}

/**
 * Interactive Liquid Glass Islamic Tasbih Medallion featuring:
 * - Luminous ripple pulse wave on every tap
 * - 33 radial prayer beads lighting up around the arc
 * - Rotating Rub el Hizb geometric halo
 * - Rolling counter digits inside frosted glass core
 */
@Composable
private fun InteractiveTasbihMedallion(
    counter: DhikrCounter,
    onTap: () -> Unit
) {
    val colors = LocalWirdColors.current
    val goal = counter.goal.coerceAtLeast(1)
    val done = counter.count >= goal
    val targetProgress = (counter.count.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "tasbih_arc"
    )

    var pulseSeed by remember { mutableIntStateOf(0) }
    val pulse = remember { Animatable(0f) }

    LaunchedEffect(pulseSeed) {
        if (pulseSeed > 0) {
            pulse.snapTo(0f)
            pulse.animateTo(1f, tween(durationMillis = 520, easing = FastOutSlowInEasing))
        }
    }

    val beadCount = goal.coerceIn(11, 33)
    val filledBeads = (animatedProgress * beadCount).toInt()
    val accentCol = if (done) colors.gold else (if (colors.isDark) colors.accent else colors.accentDeep)

    WirdGlassCard(
        goldBorder = done,
        accentBorder = !done,
        contentPadding = PaddingValues(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = counter.name,
                fontFamily = AmiriFontFamily,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                modifier = Modifier
                    .size(218.dp)
                    .liquidSpringPress(0.93f)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable {
                        pulseSeed++
                        onTap()
                    }
                    .testTag("tasbih_interactive_orb"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = minOf(size.width, size.height) * 0.44f
                    val arcRadius = outerRadius * 0.80f

                    // Expanding luminous tap pulse ring
                    val p = pulse.value
                    if (p > 0f && p < 1f) {
                        drawCircle(
                            color = accentCol.copy(alpha = (1f - p) * 0.42f),
                            radius = arcRadius + (outerRadius - arcRadius) * (0.4f + p * 1.15f),
                            center = center,
                            style = Stroke(width = (3.5f * (1f - p)) * density)
                        )
                    }

                    // Soft radial spiritual glow inside orb
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(
                                accentCol.copy(alpha = if (done) 0.24f else 0.16f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = outerRadius
                        ),
                        center = center,
                        radius = outerRadius
                    )

                    // Subtle geometric 8-pointed Rub el Hizb halo slowly rotating with progress
                    rotate(degrees = animatedProgress * 45f, pivot = center) {
                        drawRubElHizb(
                            center = center,
                            radius = arcRadius * 0.78f,
                            color = colors.gold.copy(alpha = if (done) 0.36f else 0.18f),
                            strokeWidth = 1.1f * density
                        )
                    }

                    // Radial prayer beads around outer rim
                    for (i in 0 until beadCount) {
                        val angle = (i * 2.0 * PI / beadCount) - PI / 2.0
                        val bx = center.x + (outerRadius * cos(angle)).toFloat()
                        val by = center.y + (outerRadius * sin(angle)).toFloat()
                        val lit = i < filledBeads || done
                        drawCircle(
                            color = when {
                                lit && done -> colors.gold
                                lit -> accentCol
                                else -> colors.line.copy(alpha = 0.55f)
                            },
                            radius = (if (lit) 3.6f else 2.2f) * density,
                            center = Offset(bx, by)
                        )
                    }

                    // Background glass track arc
                    val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                    val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                    drawArc(
                        color = colors.line.copy(alpha = 0.45f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Animated luminous progress arc
                    if (animatedProgress > 0.005f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(
                                    colors.accentDeep,
                                    accentCol,
                                    if (done) Color(0xFFEAC87C) else colors.accent
                                ),
                                center = center
                            ),
                            startAngle = -90f,
                            sweepAngle = animatedProgress * 360f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                // Center rolling counter display
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    WirdAnimatedCounterText(
                        text = ArabicFormatting.number(counter.count),
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (done) colors.gold else colors.ink
                    )
                    Text(
                        text = if (done) "تقبل الله" else "من ${ArabicFormatting.number(goal)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (done) colors.gold else colors.muted
                    )
                }
            }

            Spacer(Modifier.height(2.dp))
            Text(
                text = if (done) "اكتمل وردك المبارك لهذا الذكر" else "اضغط داخل الحلقة للتسبيح",
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted
            )
        }
    }
}
