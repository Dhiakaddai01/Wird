package com.wird.ibadah.ui.components

import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ListAlt
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Scale
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wird.ibadah.ui.theme.LocalWirdColors
import com.wird.ibadah.ui.theme.drawRubElHizb

fun glyphIcon(glyph: String, filled: Boolean = false): ImageVector = when (glyph) {
    "house" -> if (filled) Icons.Filled.Home else Icons.Outlined.Home
    "circle-dot" -> if (filled) Icons.Filled.RadioButtonChecked else Icons.Outlined.RadioButtonChecked
    "heart-handshake", "hand-heart" -> if (filled) Icons.Filled.VolunteerActivism else Icons.Outlined.VolunteerActivism
    "flag-triangle-right" -> if (filled) Icons.Filled.Flag else Icons.Outlined.Flag
    "sparkles" -> if (filled) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
    "award" -> if (filled) Icons.Filled.EmojiEvents else Icons.Outlined.EmojiEvents
    "calendar-days" -> Icons.Outlined.Today
    "calendar-check" -> Icons.Outlined.EventAvailable
    "heart" -> if (filled) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder
    "heart-filled" -> Icons.Outlined.Favorite
    "list-check" -> if (filled) Icons.AutoMirrored.Filled.ListAlt else Icons.AutoMirrored.Outlined.ListAlt
    "notebook-pen" -> if (filled) Icons.Filled.Description else Icons.Outlined.Description
    "share-2" -> if (filled) Icons.Filled.Share else Icons.Outlined.Share
    "book-open-check", "book-open" -> if (filled) Icons.AutoMirrored.Filled.MenuBook else Icons.AutoMirrored.Outlined.MenuBook
    "chart-column" -> Icons.Outlined.BarChart
    "moon-star" -> Icons.Outlined.DarkMode
    "id-card" -> if (filled) Icons.Filled.Badge else Icons.Outlined.Badge
    "settings-2" -> if (filled) Icons.Filled.Settings else Icons.Outlined.Settings
    "shield-check" -> Icons.Outlined.Shield
    "scale" -> Icons.Outlined.Scale
    "sun" -> Icons.Outlined.WbSunny
    "star" -> Icons.Outlined.StarOutline
    "star-filled" -> Icons.Outlined.Star
    "bell" -> Icons.Outlined.Notifications
    "copy" -> Icons.Outlined.ContentCopy
    "trash-2" -> Icons.Outlined.DeleteOutline
    "pencil" -> Icons.Outlined.Edit
    "rotate-ccw" -> Icons.Outlined.Refresh
    "pause" -> Icons.Outlined.Pause
    "play" -> Icons.Outlined.PlayArrow
    "pin" -> Icons.Outlined.PushPin
    "plus" -> Icons.Outlined.Add
    "minus" -> Icons.Outlined.Remove
    "check" -> Icons.Outlined.Check
    "check-circle" -> Icons.Outlined.CheckCircle
    "clock" -> Icons.Outlined.AccessTime
    "lightbulb" -> Icons.Outlined.Lightbulb
    "x" -> Icons.Outlined.Close
    else -> Icons.Outlined.AutoAwesome
}

/**
 * Tactile iOS-style spring press feedback that gently scales the control without blocking clicks.
 */
fun Modifier.liquidSpringPress(pressedScale: Float = 0.965f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "liquid_press_scale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(Unit) {
            while (true) {
                awaitPointerEventScope {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }
}

/**
 * Procedural 8-pointed Islamic star emblem (Rub el Hizb) for accents, dividers, and headers.
 */
@Composable
fun IslamicStarMedallion(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    color: Color? = null,
    strokeWidth: Float = 1.6f,
    filled: Boolean = false
) {
    val colors = LocalWirdColors.current
    val drawColor = color ?: colors.gold
    Canvas(modifier = modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = (minOf(this.size.width, this.size.height) / 2f) * 0.88f
        drawRubElHizb(
            center = center,
            radius = radius,
            color = drawColor,
            strokeWidth = strokeWidth * density,
            filled = filled
        )
    }
}

/**
 * Delicate Islamic geometric divider with a centered Rub el Hizb emblem.
 */
@Composable
fun IslamicDivider(
    modifier: Modifier = Modifier,
    color: Color? = null
) {
    val colors = LocalWirdColors.current
    val lineColor = color ?: colors.gold.copy(alpha = 0.28f)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(Color.Transparent, lineColor)))
        )
        IslamicStarMedallion(size = 12.dp, color = colors.gold.copy(alpha = 0.65f), strokeWidth = 1.1f)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(Brush.horizontalGradient(listOf(lineColor, Color.Transparent)))
        )
    }
}

/**
 * Smooth rolling animated counter text for Dhikr counts and spiritual statistics.
 */
@Composable
fun WirdAnimatedCounterText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            ) { height -> height / 2 } + fadeIn(tween(180)))
                .togetherWith(
                    slideOutVertically(tween(160)) { height -> -height / 2 } + fadeOut(tween(140))
                )
                .using(SizeTransform(clip = false))
        },
        modifier = modifier,
        label = "rolling_counter"
    ) { value ->
        Text(text = value, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Multi-layered Islamic Liquid Glass card with specular rim lighting, soft inner sheen,
 * and subtle geometric corner accent when highlighted.
 */
@Composable
fun WirdGlassCard(
    modifier: Modifier = Modifier,
    flat: Boolean = false,
    accentBorder: Boolean = false,
    goldBorder: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalWirdColors.current
    val shape = RoundedCornerShape(24.dp)

    val rimBrush = when {
        goldBorder -> Brush.linearGradient(
            listOf(colors.gold.copy(alpha = 0.85f), colors.gold.copy(alpha = 0.22f), colors.glassRimTop.copy(alpha = 0.35f))
        )
        accentBorder -> Brush.linearGradient(
            listOf(colors.accent.copy(alpha = 0.78f), colors.accent.copy(alpha = 0.2f), colors.glassRimTop.copy(alpha = 0.35f))
        )
        else -> Brush.linearGradient(
            listOf(colors.glassRimTop, colors.line.copy(alpha = 0.28f), colors.glassRimBottom)
        )
    }

    val fillBrush = if (flat) {
        Brush.verticalGradient(listOf(colors.surfaceStrong, colors.surfaceStrong))
    } else {
        Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (!flat) {
                    Modifier.shadow(
                        elevation = 8.dp,
                        shape = shape,
                        ambientColor = if (colors.isDark) Color(0x66000000) else Color(0x22356B59),
                        spotColor = if (colors.isDark) Color(0x55000000) else Color(0x268C6829)
                    )
                } else Modifier
            )
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.dp, brush = rimBrush, shape = shape)
    ) {
        // Subtle specular light arc across the top of the glass
        if (!flat) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                colors.glassRimTop.copy(alpha = if (colors.isDark) 0.55f else 0.9f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun WirdAccentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null
) {
    val colors = LocalWirdColors.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 48.dp)
            .liquidSpringPress(0.955f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (enabled) Color.White.copy(alpha = if (colors.isDark) 0.22f else 0.45f) else Color.Transparent
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor ?: colors.accentDeep,
            contentColor = contentColor ?: Color(0xFFF6FBFA)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 3.dp,
            pressedElevation = 1.dp
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun WirdSoftButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    danger: Boolean = false,
    gold: Boolean = false
) {
    val colors = LocalWirdColors.current
    val fg = when {
        danger -> colors.danger
        gold -> colors.gold
        else -> colors.ink
    }
    val bg = when {
        danger -> colors.danger.copy(alpha = 0.16f)
        gold -> colors.goldSoft
        else -> colors.glassFillTop.copy(alpha = 0.85f)
    }
    val borderColor = when {
        danger -> colors.danger.copy(alpha = 0.45f)
        gold -> colors.gold.copy(alpha = 0.45f)
        else -> colors.glassRimTop.copy(alpha = if (colors.isDark) 0.28f else 0.8f)
    }
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 48.dp)
            .liquidSpringPress(0.955f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = bg, contentColor = fg),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun WirdSectionHeader(
    eyebrow: String,
    title: String,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = LocalWirdColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IslamicStarMedallion(size = 11.dp, color = colors.gold, strokeWidth = 1.2f)
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.gold
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.ink
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions
        )
    }
}

@Composable
fun WirdSectionBanner(
    @DrawableRes imageRes: Int,
    eyebrow: String,
    title: String,
    subtitle: String,
    creditLabel: String,
    creditUrl: String,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val colors = LocalWirdColors.current
    val context = LocalContext.current
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = Color(0x55000000),
                spotColor = colors.gold.copy(alpha = 0.22f)
            )
            .clip(shape)
            .background(colors.surfaceStrong)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color(0x88D7AE5E),
                        Color(0x44EEF6F7),
                        Color(0x228ED9C1)
                    )
                ),
                shape = shape
            )
    ) {
        Image(
            painter = painterResource(imageRes),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize()
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x8007131D),
                            Color(0xCC07131D)
                        )
                    )
                )
        )
        // Subtle Islamic geometric watermark inside banner top-end corner
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRubElHizb(
                center = Offset(size.width * 0.12f, size.height * 0.22f),
                radius = size.height * 0.36f,
                color = Color(0x1FD7AE5E),
                strokeWidth = 1.2f * density
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IslamicStarMedallion(size = 12.dp, color = Color(0xFFD7AE5E), strokeWidth = 1.2f)
                        Text(
                            text = eyebrow,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFD7AE5E)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color(0xFFEEF6F7)
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD3E2E4)
                    )
                }
                if (trailingAction != null) {
                    Spacer(Modifier.width(8.dp))
                    trailingAction()
                }
            }
            Text(
                text = creditLabel,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFB5CCCE),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(creditUrl)))
                        }
                    }
                    .padding(vertical = 4.dp, horizontal = 2.dp)
            )
        }
    }
}

@Composable
fun WirdEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalWirdColors.current
    WirdGlassCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.accentSoft)
                    .border(1.dp, colors.accent.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (colors.isDark) colors.accent else colors.accentDeep,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.muted)
        }
    }
}

@Composable
fun WirdProgressMeter(
    progress: Float,
    modifier: Modifier = Modifier,
    trackColor: Color? = null,
    fillColor: Color? = null
) {
    val colors = LocalWirdColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "progress_fill"
    )
    val startColor by animateColorAsState(
        targetValue = fillColor ?: colors.accentDeep,
        animationSpec = tween(300),
        label = "progress_color"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(trackColor ?: colors.line.copy(alpha = 0.65f))
            .border(0.5.dp, colors.glassRimTop.copy(alpha = 0.25f), RoundedCornerShape(999.dp))
    ) {
        if (animatedProgress > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                startColor,
                                if (fillColor == colors.gold) Color(0xFFEAC87C) else colors.accent
                            )
                        )
                    )
            )
        }
    }
}

@Composable
fun WirdFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val colors = LocalWirdColors.current
    val mod = if (testTag != null) modifier.testTag(testTag) else modifier
    val bg by animateColorAsState(
        targetValue = if (selected) colors.accentSoft else colors.glassFillTop.copy(alpha = 0.8f),
        animationSpec = tween(220),
        label = "chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.accent else colors.glassRimTop.copy(alpha = if (colors.isDark) 0.25f else 0.7f),
        animationSpec = tween(220),
        label = "chip_border"
    )
    Surface(
        modifier = mod
            .heightIn(min = 48.dp)
            .liquidSpringPress(0.95f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) (if (colors.isDark) colors.accent else colors.accentDeep) else colors.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun WirdTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    testTag: String? = null
) {
    val colors = LocalWirdColors.current
    val base = if (testTag != null) modifier.testTag(testTag) else modifier
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isNotBlank()) ({ Text(placeholder, color = colors.muted.copy(alpha = 0.65f)) }) else null,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        modifier = base.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = colors.ink,
            unfocusedTextColor = colors.ink,
            focusedContainerColor = colors.inputBg,
            unfocusedContainerColor = colors.inputBg,
            focusedBorderColor = colors.accentDeep,
            unfocusedBorderColor = colors.line,
            focusedLabelColor = colors.accent,
            unfocusedLabelColor = colors.muted,
            cursorColor = colors.accent
        )
    )
}

@Composable
fun WirdStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    highlightGold: Boolean = false
) {
    val colors = LocalWirdColors.current
    val shape = RoundedCornerShape(22.dp)
    val rimBrush = if (highlightGold) {
        Brush.linearGradient(listOf(colors.gold.copy(alpha = 0.72f), colors.gold.copy(alpha = 0.16f)))
    } else {
        Brush.linearGradient(listOf(colors.glassRimTop, colors.glassRimBottom))
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = 6.dp,
                shape = shape,
                ambientColor = if (colors.isDark) Color(0x4D000000) else Color(0x18356B59)
            )
            .clip(shape)
            .background(Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom)))
            .border(1.dp, rimBrush, shape)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRubElHizb(
                center = Offset(size.width * 0.12f, size.height * 0.5f),
                radius = minOf(size.width, size.height) * 0.38f,
                color = if (highlightGold) colors.gold.copy(alpha = 0.09f) else colors.accent.copy(alpha = 0.07f),
                strokeWidth = 1f * density
            )
        }
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            WirdAnimatedCounterText(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = if (highlightGold) colors.gold else (if (colors.isDark) colors.accent else colors.accentDeep)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
