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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.domain.DhikrStats
import com.wird.ibadah.model.DhikrCounter
import com.wird.ibadah.ui.components.DhikrEditDialog
import com.wird.ibadah.ui.components.IslamicDivider
import com.wird.ibadah.ui.components.IslamicIcons
import com.wird.ibadah.ui.components.IslamicStarMedallion
import com.wird.ibadah.ui.components.WirdAccentButton
import com.wird.ibadah.ui.components.WirdAnimatedCounterText
import com.wird.ibadah.ui.components.WirdEmptyState
import com.wird.ibadah.ui.components.WirdGlassCard
import com.wird.ibadah.ui.components.WirdProgressMeter
import com.wird.ibadah.ui.components.WirdSoftButton
import com.wird.ibadah.ui.components.liquidSpringPress
import com.wird.ibadah.ui.theme.AmiriFontFamily
import com.wird.ibadah.ui.theme.LocalWirdColors
import com.wird.ibadah.ui.theme.LocalWirdLang
import com.wird.ibadah.ui.theme.drawRubElHizb
import com.wird.ibadah.ui.theme.isEnglish
import com.wird.ibadah.ui.theme.tr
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
    val lang = LocalWirdLang.current
    val isEn = isEnglish()
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedCounterId by remember { mutableStateOf<String?>(null) }
    val counters = state.appState.dhikrCounters
    val todayTotal = DhikrStats.todaySaved(state.appState)
    val allTotal = DhikrStats.totalSaved(state.appState)
    val activeCounter = counters.firstOrNull { it.id == selectedCounterId }
        ?: counters.firstOrNull { it.count < it.goal.coerceAtLeast(1) }
        ?: counters.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dhikr_screen")
    ) {
        // Pinned top tasbih console so the interactive circle always stays visible while cards scroll below
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    CompactDhikrStatPill(
                        label = tr("اليوم", "Today"),
                        value = ArabicFormatting.number(todayTotal, lang),
                        highlightGold = false
                    )
                    CompactDhikrStatPill(
                        label = tr("الإجمالي", "Total"),
                        value = ArabicFormatting.number(allTotal, lang),
                        highlightGold = true
                    )
                }
                WirdAccentButton(
                    text = tr("إضافة", "Add"),
                    icon = IslamicIcons.Plus,
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("dhikr_add_button")
                )
            }

            if (activeCounter != null) {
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

            IslamicDivider()
        }

        // Scrollable list of dhikr counter cards underneath the pinned medallion
        if (counters.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                WirdEmptyState(
                    icon = IslamicIcons.TasbihBeads,
                    title = tr("لا توجد أذكار بعد", "No dhikr counters yet"),
                    subtitle = tr("أضف أول تسبيح لمتابعة وردك اليومي.", "Add your first tasbih counter to track your daily remembrance.")
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(counters, key = { it.id }) { counter ->
                    val goal = counter.goal.coerceAtLeast(1)
                    val done = counter.count >= goal
                    val progress = counter.count.toFloat() / goal.toFloat()
                    val hasReminder = state.appState.reminders.any { it.kind == "dhikr" && it.itemId == counter.id && it.enabled }
                    val isSelected = activeCounter?.id == counter.id
                    val cardShape = RoundedCornerShape(22.dp)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidSpringPress(0.975f)
                            .shadow(
                                elevation = if (isSelected) 10.dp else 4.dp,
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
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                        size = 13.dp,
                                        color = if (done) colors.gold else (if (isSelected) colors.accent else colors.muted),
                                        filled = done || isSelected
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = counter.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.ink,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isEn) {
                                                "Total: ${ArabicFormatting.number(counter.total, lang)} · Goal: ${ArabicFormatting.number(goal, lang)}"
                                            } else {
                                                "الإجمالي: ${ArabicFormatting.number(counter.total, lang)} · الهدف: ${ArabicFormatting.number(goal, lang)}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.muted
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { viewModel.openReminderDialog("dhikr", counter.id) }) {
                                        Icon(
                                            IslamicIcons.DomeBell,
                                            contentDescription = tr("تذكير", "Reminder"),
                                            tint = if (hasReminder) colors.gold else colors.muted
                                        )
                                    }
                                    IconButton(onClick = { viewModel.openContextMenu("counter", counter.id) }) {
                                        Icon(IslamicIcons.MoreVert, contentDescription = tr("خيارات الذكر", "Dhikr options"), tint = colors.muted)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                WirdAnimatedCounterText(
                                    text = "${ArabicFormatting.number(counter.count, lang)} / ${ArabicFormatting.number(goal, lang)}",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (done) colors.gold else (if (colors.isDark) colors.accent else colors.accentDeep)
                                )
                                if (done) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        IslamicStarMedallion(size = 11.dp, color = colors.gold, filled = true)
                                        Text(tr("اكتمل الهدف", "Goal complete"), style = MaterialTheme.typography.labelMedium, color = colors.gold)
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
                                    text = if (done) tr("مكتمل", "Completed") else tr("+١ تسبيح", "+1 Tasbih"),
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
                                    text = tr("تراجع", "Undo"),
                                    icon = IslamicIcons.Undo,
                                    enabled = counter.count > 0,
                                    onClick = { viewModel.changeDhikrCount(counter.id, -1) }
                                )
                            }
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

@Composable
private fun CompactDhikrStatPill(
    label: String,
    value: String,
    highlightGold: Boolean
) {
    val colors = LocalWirdColors.current
    val shape = RoundedCornerShape(999.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom)))
            .border(
                1.dp,
                if (highlightGold) colors.gold.copy(alpha = 0.55f) else colors.glassRimTop,
                shape
            )
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.muted)
        Text(
            value,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (highlightGold) colors.gold else colors.ink
        )
    }
}

/**
 * Compact Pinned Liquid Glass Islamic Tasbih Medallion so both the interactive circle
 * and the scrollable list of dhikr cards remain visible together.
 */
@Composable
private fun InteractiveTasbihMedallion(
    counter: DhikrCounter,
    onTap: () -> Unit
) {
    val colors = LocalWirdColors.current
    val lang = LocalWirdLang.current
    val isEn = isEnglish()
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
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(164.dp)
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
                    val outerRadius = minOf(size.width, size.height) * 0.45f
                    val arcRadius = outerRadius * 0.80f

                    val p = pulse.value
                    if (p > 0f && p < 1f) {
                        drawCircle(
                            color = accentCol.copy(alpha = (1f - p) * 0.42f),
                            radius = arcRadius + (outerRadius - arcRadius) * (0.4f + p * 1.15f),
                            center = center,
                            style = Stroke(width = (3.5f * (1f - p)) * density)
                        )
                    }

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

                    rotate(degrees = animatedProgress * 45f, pivot = center) {
                        drawRubElHizb(
                            center = center,
                            radius = arcRadius * 0.78f,
                            color = colors.gold.copy(alpha = if (done) 0.36f else 0.18f),
                            strokeWidth = 1.0f * density
                        )
                    }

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
                            radius = (if (lit) 3.1f else 1.9f) * density,
                            center = Offset(bx, by)
                        )
                    }

                    val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                    val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                    drawArc(
                        color = colors.line.copy(alpha = 0.45f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )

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
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    WirdAnimatedCounterText(
                        text = ArabicFormatting.number(counter.count, lang),
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (done) colors.gold else colors.ink
                    )
                    Text(
                        text = if (done) tr("تقبل الله", "Well done") else if (isEn) "of ${ArabicFormatting.number(goal, lang)}" else "من ${ArabicFormatting.number(goal, lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (done) colors.gold else colors.muted
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (done) tr("اكتمل الورد", "Goal reached") else tr("الذكر النشط", "Active dhikr"),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (done) colors.gold else colors.accent
                )
                Text(
                    text = counter.name,
                    fontFamily = AmiriFontFamily,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.ink,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (done) tr("اضغط بطاقة أخرى للمتابعة", "Tap another card to continue") else tr("اضغط الدائرة أو البطاقات أدناه", "Tap the orb or cards below"),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    textAlign = TextAlign.Start
                )
            }
        }
    }
}
