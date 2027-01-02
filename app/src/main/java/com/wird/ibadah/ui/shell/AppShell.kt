package com.wird.ibadah.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wird.ibadah.WirdUiState
import com.wird.ibadah.WirdViewModel
import com.wird.ibadah.domain.ArabicFormatting
import com.wird.ibadah.model.ChallengeItem
import com.wird.ibadah.model.DailyTask
import com.wird.ibadah.model.DhikrCounter
import com.wird.ibadah.model.DuaItem
import com.wird.ibadah.model.WirdRoute
import com.wird.ibadah.ui.components.AllSectionsPickerDialog
import com.wird.ibadah.ui.components.ChallengeEditDialog
import com.wird.ibadah.ui.components.DailyTaskEditDialog
import com.wird.ibadah.ui.components.DhikrEditDialog
import com.wird.ibadah.ui.components.DuaEditDialog
import com.wird.ibadah.ui.components.IslamicIcons
import com.wird.ibadah.ui.components.IslamicStarMedallion
import com.wird.ibadah.ui.components.WirdContextMenuSheet
import com.wird.ibadah.ui.components.WirdReminderDialog
import com.wird.ibadah.ui.components.glyphIcon
import com.wird.ibadah.ui.components.liquidSpringPress
import com.wird.ibadah.ui.screens.AchievementsScreen
import com.wird.ibadah.ui.screens.ChallengesScreen
import com.wird.ibadah.ui.screens.DailyPlanScreen
import com.wird.ibadah.ui.screens.DhikrScreen
import com.wird.ibadah.ui.screens.DuaScreen
import com.wird.ibadah.ui.screens.HadithsScreen
import com.wird.ibadah.ui.screens.HomeScreen
import com.wird.ibadah.ui.screens.IdeasScreen
import com.wird.ibadah.ui.screens.ProfileScreen
import com.wird.ibadah.ui.screens.QuranFavoritesScreen
import com.wird.ibadah.ui.screens.SettingsScreen
import com.wird.ibadah.ui.screens.SharesScreen
import com.wird.ibadah.ui.theme.AmiriFontFamily
import com.wird.ibadah.ui.theme.IslamicAmbientBackdrop
import com.wird.ibadah.ui.theme.LocalWirdColors
import com.wird.ibadah.ui.theme.LocalWirdLang
import com.wird.ibadah.ui.theme.WirdTheme
import com.wird.ibadah.ui.theme.currentIslamicAtmosphere
import com.wird.ibadah.ui.theme.isEnglish
import com.wird.ibadah.ui.theme.localizedDockLabel
import com.wird.ibadah.ui.theme.localizedLabel
import com.wird.ibadah.ui.theme.tr
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private val PRIMARY_SWIPE_ROUTES = listOf(
    WirdRoute.HOME,
    WirdRoute.DHIKR,
    WirdRoute.DUA,
    WirdRoute.PROFILE
)

@Composable
fun WirdAppRoot(viewModel: WirdViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lang = state.appState.preferences.language
    val isEn = lang == "en"
    val layoutDir = if (isEn) LayoutDirection.Ltr else LayoutDirection.Rtl

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDir,
        LocalWirdLang provides lang
    ) {
        WirdTheme(themePreference = state.appState.preferences.theme) {
            val colors = LocalWirdColors.current
            val scope = rememberCoroutineScope()
            var editingDhikr by remember { mutableStateOf<DhikrCounter?>(null) }
            var editingDua by remember { mutableStateOf<DuaItem?>(null) }
            var editingChallenge by remember { mutableStateOf<ChallengeItem?>(null) }
            var editingDailyTask by remember { mutableStateOf<DailyTask?>(null) }

            val initialPrimaryIndex = PRIMARY_SWIPE_ROUTES.indexOf(state.currentRoute).coerceAtLeast(0)
            val pagerState = rememberPagerState(
                initialPage = initialPrimaryIndex,
                pageCount = { PRIMARY_SWIPE_ROUTES.size }
            )
            val isPrimaryRoute = state.currentRoute in PRIMARY_SWIPE_ROUTES
            val latestRoute by rememberUpdatedState(state.currentRoute)
            val latestIsPrimary by rememberUpdatedState(isPrimaryRoute)
            var isUserDragging by remember { mutableStateOf(false) }

            // Track ONLY genuine user horizontal drags (never programmatic jumps or secondary returns)
            LaunchedEffect(pagerState) {
                pagerState.interactionSource.interactions.collect { interaction ->
                    when (interaction) {
                        is DragInteraction.Start -> isUserDragging = true
                        is DragInteraction.Stop, is DragInteraction.Cancel -> {
                            // Keep flag alive until settledPage finishes animating
                        }
                    }
                }
            }

            // Synchronize ViewModel route strictly after a genuine user swipe settles
            LaunchedEffect(pagerState) {
                snapshotFlow { Triple(pagerState.settledPage, pagerState.isScrollInProgress, isUserDragging) }
                    .distinctUntilChanged()
                    .collect { (settled, scrolling, dragging) ->
                        if (dragging && !scrolling && latestIsPrimary) {
                            isUserDragging = false
                            val target = PRIMARY_SWIPE_ROUTES.getOrNull(settled) ?: return@collect
                            if (latestRoute != target) {
                                viewModel.syncPrimaryTab(target)
                            }
                        }
                    }
            }

            // Smoothly scroll (or jump cleanly when returning from secondary) when route changes externally
            var wasPrimary by remember { mutableStateOf(isPrimaryRoute) }
            LaunchedEffect(state.currentRoute) {
                val targetIndex = PRIMARY_SWIPE_ROUTES.indexOf(state.currentRoute)
                val nowPrimary = targetIndex >= 0
                if (nowPrimary) {
                    isUserDragging = false
                    if (!wasPrimary) {
                        // Returning from secondary route: jump immediately so stale page can never flash or override
                        if (pagerState.currentPage != targetIndex) {
                            pagerState.scrollToPage(targetIndex)
                        }
                    } else if (pagerState.currentPage != targetIndex) {
                        pagerState.animateScrollToPage(
                            page = targetIndex,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                }
                wasPrimary = nowPrimary
            }

            // Subtle iOS-style depth pushback when the All Sections glass sheet is open
            val sheetPushScale by animateFloatAsState(
                targetValue = if (state.sectionsPickerOpen) 0.945f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "sheet_depth_scale"
            )
            val sheetPushAlpha by animateFloatAsState(
                targetValue = if (state.sectionsPickerOpen) 0.78f else 1f,
                animationSpec = tween(220),
                label = "sheet_depth_alpha"
            )

            BackHandler(
                enabled = state.contextMenu != null ||
                    state.reminderDialog != null ||
                    state.sectionsPickerOpen ||
                    state.routeHistory.isNotEmpty() ||
                    state.currentRoute != WirdRoute.HOME
            ) {
                viewModel.navigateBack()
            }

            Box(modifier = Modifier.fillMaxSize()) {
                // Living Islamic Time-of-Day Ambient Backdrop with breathing aurora glow & Rub el Hizb lattice
                IslamicAmbientBackdrop()

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = sheetPushScale
                            scaleY = sheetPushScale
                            alpha = sheetPushAlpha
                            clip = state.sectionsPickerOpen
                            shape = RoundedCornerShape(if (state.sectionsPickerOpen) 28.dp else 0.dp)
                        }
                ) {
                    val useSidebar = maxWidth >= 840.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useSidebar) {
                            WirdSidebar(state = state, viewModel = viewModel)
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f),
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            topBar = {
                                WirdGlassTopBar(
                                    state = state,
                                    isPrimaryRoute = isPrimaryRoute,
                                    onBrandClick = {
                                        if (isPrimaryRoute) {
                                            scope.launch {
                                                pagerState.animateScrollToPage(
                                                    0,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                )
                                            }
                                        }
                                        viewModel.navigate(WirdRoute.HOME)
                                    },
                                    onBackClick = { viewModel.navigateBack() },
                                    onSettingsClick = { viewModel.navigate(WirdRoute.SETTINGS) }
                                )
                            },
                            bottomBar = {
                                if (!useSidebar) {
                                    val continuousPage = if (isPrimaryRoute) {
                                        (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                                            .coerceIn(0f, (PRIMARY_SWIPE_ROUTES.size - 1).toFloat())
                                    } else {
                                        -1f
                                    }
                                    WirdFloatingGlassDock(
                                        currentRoute = state.currentRoute,
                                        continuousPage = continuousPage,
                                        onSelectPrimary = { route ->
                                            val idx = PRIMARY_SWIPE_ROUTES.indexOf(route)
                                            if (idx >= 0) {
                                                isUserDragging = false
                                                viewModel.navigate(route)
                                                if (isPrimaryRoute) {
                                                    scope.launch {
                                                        pagerState.animateScrollToPage(
                                                            idx,
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioLowBouncy,
                                                                stiffness = Spring.StiffnessMediumLow
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        onOpenSections = {
                                            viewModel.vibrate("tap")
                                            viewModel.setSectionsPickerOpen(true)
                                        }
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = 980.dp)
                                ) {
                                    AnimatedContent(
                                        targetState = isPrimaryRoute,
                                        transitionSpec = {
                                            val dirSign = if (isEn) 1 else -1
                                            if (targetState) {
                                                // Returning to primary swipe deck
                                                (fadeIn(tween(260)) + scaleIn(
                                                    initialScale = 0.96f,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                )) togetherWith (fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { dirSign * it / 6 })
                                            } else {
                                                // Entering secondary section with crisp shared-axis push
                                                (fadeIn(tween(260)) + slideInHorizontally(
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                                        stiffness = Spring.StiffnessMediumLow
                                                    )
                                                ) { dirSign * it / 5 } + scaleIn(initialScale = 0.97f)) togetherWith
                                                    (fadeOut(tween(180)) + scaleOut(targetScale = 0.95f))
                                            }
                                        },
                                        label = "primary_secondary_transition"
                                    ) { showingPrimary ->
                                        if (showingPrimary) {
                                            HorizontalPager(
                                                state = pagerState,
                                                beyondViewportPageCount = 1,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .testTag("primary_swipe_pager")
                                            ) { page ->
                                                val pageOffset = (
                                                    (pagerState.currentPage - page) +
                                                        pagerState.currentPageOffsetFraction
                                                    ).absoluteValue.coerceIn(0f, 1f)

                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .graphicsLayer {
                                                            // Smooth iOS depth & parallax during horizontal gesture swipe
                                                            val scale = 1f - (0.045f * pageOffset)
                                                            scaleX = scale
                                                            scaleY = scale
                                                            alpha = 1f - (0.28f * pageOffset)
                                                            val parallaxSign = if (isEn) -1f else 1f
                                                            translationX = parallaxSign * (pagerState.currentPage - page + pagerState.currentPageOffsetFraction) * 32f
                                                        }
                                                ) {
                                                    when (PRIMARY_SWIPE_ROUTES[page]) {
                                                        WirdRoute.HOME -> HomeScreen(state, viewModel)
                                                        WirdRoute.DHIKR -> DhikrScreen(state, viewModel)
                                                        WirdRoute.DUA -> DuaScreen(state, viewModel)
                                                        WirdRoute.PROFILE -> ProfileScreen(state, viewModel)
                                                        else -> HomeScreen(state, viewModel)
                                                    }
                                                }
                                            }
                                        } else {
                                            AnimatedContent(
                                                targetState = state.currentRoute,
                                                transitionSpec = {
                                                    val dirSign = if (isEn) 1 else -1
                                                    (fadeIn(tween(240)) + slideInHorizontally(
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioLowBouncy,
                                                            stiffness = Spring.StiffnessMediumLow
                                                        )
                                                    ) { dirSign * it / 6 } + scaleIn(initialScale = 0.97f)) togetherWith
                                                        (fadeOut(tween(180)) + slideOutHorizontally(tween(200)) { -dirSign * it / 8 })
                                                },
                                                label = "secondary_route_transition"
                                            ) { route ->
                                                WirdSecondaryRouteHost(route = route, state = state, viewModel = viewModel)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Dynamic Top Islamic Glass Toast Pill (Dynamic Island inspired)
                AnimatedVisibility(
                    visible = !state.toastMessage.isNullOrBlank(),
                    enter = slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { -it * 2 } + fadeIn(tween(200)) + scaleIn(initialScale = 0.85f),
                    exit = slideOutVertically(tween(220)) { -it * 2 } + fadeOut(tween(180)) + scaleOut(targetScale = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 66.dp, start = 20.dp, end = 20.dp)
                ) {
                    val pillShape = RoundedCornerShape(999.dp)
                    Box(
                        modifier = Modifier
                            .shadow(12.dp, pillShape, ambientColor = Color(0x66000000), spotColor = colors.gold.copy(alpha = 0.3f))
                            .clip(pillShape)
                            .background(Brush.verticalGradient(listOf(colors.dialogBg, colors.dockGlassBg)))
                            .border(
                                1.dp,
                                Brush.horizontalGradient(
                                    listOf(
                                        colors.gold.copy(alpha = 0.65f),
                                        colors.glassRimTop,
                                        colors.accent.copy(alpha = 0.55f)
                                    )
                                ),
                                pillShape
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslamicStarMedallion(size = 14.dp, color = colors.gold, strokeWidth = 1.4f, filled = true)
                            Text(
                                text = state.toastMessage.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.ink,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            if (state.sectionsPickerOpen) {
                AllSectionsPickerDialog(
                    currentRoute = state.currentRoute,
                    onSelect = { viewModel.navigate(it) },
                    onDismiss = { viewModel.setSectionsPickerOpen(false) }
                )
            }

            state.contextMenu?.let { target ->
                WirdContextMenuSheet(
                    target = target,
                    state = state,
                    viewModel = viewModel,
                    onEditDhikr = { editingDhikr = it },
                    onEditDua = { editingDua = it },
                    onEditChallenge = { editingChallenge = it },
                    onEditDailyTask = { editingDailyTask = it },
                    onDismiss = { viewModel.dismissContextMenu() }
                )
            }

            state.reminderDialog?.let { target ->
                val existingEnabled = state.appState.reminders.any {
                    it.kind == target.kind && it.itemId == target.itemId && it.enabled
                }
                WirdReminderDialog(
                    target = target,
                    existingEnabled = existingEnabled,
                    onSave = { title, body, mode, minutes, customTime ->
                        viewModel.saveItemReminder(target.kind, target.itemId, title, body, mode, minutes, customTime)
                    },
                    onDisable = { viewModel.disableItemReminder(target.kind, target.itemId) },
                    onDismiss = { viewModel.dismissReminderDialog() }
                )
            }

            editingDhikr?.let { item ->
                DhikrEditDialog(
                    initial = item,
                    onSave = { name, goal -> viewModel.addOrEditDhikr(name, goal, editId = item.id) },
                    onDismiss = { editingDhikr = null }
                )
            }
            editingDua?.let { item ->
                DuaEditDialog(
                    initial = item,
                    onSave = { t, c, tx, s -> viewModel.addOrEditDua(t, c, tx, s, editId = item.id) },
                    onDismiss = { editingDua = null }
                )
            }
            editingChallenge?.let { item ->
                ChallengeEditDialog(
                    initial = item,
                    onSave = { title, duration, frequency, category, targetPerPeriod, scheduledDays, note ->
                        viewModel.addOrEditChallenge(
                            title = title,
                            duration = duration,
                            frequency = frequency,
                            category = category,
                            targetPerPeriod = targetPerPeriod,
                            scheduledDays = scheduledDays,
                            note = note,
                            editId = item.id
                        )
                    },
                    onDismiss = { editingChallenge = null }
                )
            }
            editingDailyTask?.let { item ->
                DailyTaskEditDialog(
                    initial = item,
                    onSave = { viewModel.saveDailyTask(it) },
                    onDismiss = { editingDailyTask = null }
                )
            }
        }
    }
}

@Composable
private fun WirdGlassTopBar(
    state: WirdUiState,
    isPrimaryRoute: Boolean,
    onBrandClick: () -> Unit,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val colors = LocalWirdColors.current
    val lang = LocalWirdLang.current
    val isEn = lang == "en"
    val atmosphere = remember(colors.isDark, lang) { currentIslamicAtmosphere(colors.isDark, lang = lang) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.dockGlassBg.copy(alpha = if (colors.isDark) 0.78f else 0.85f),
                        colors.dockGlassBg.copy(alpha = if (colors.isDark) 0.30f else 0.36f),
                        Color.Transparent
                    )
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isPrimaryRoute) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .liquidSpringPress(0.92f)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom)))
                        .border(1.dp, Brush.linearGradient(listOf(colors.glassRimTop, colors.glassRimBottom)), CircleShape)
                        .clickable(onClick = onBackClick)
                        .testTag("topbar_back_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = IslamicIcons.ArrowForward,
                        contentDescription = tr("رجوع", "Back"),
                        tint = colors.ink,
                        modifier = Modifier
                            .size(21.dp)
                            .graphicsLayer { scaleX = if (isEn) -1f else 1f }
                    )
                }
            } else {
                val brandShape = RoundedCornerShape(999.dp)
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .liquidSpringPress(0.94f)
                        .shadow(4.dp, brandShape, ambientColor = Color(0x33000000))
                        .clip(brandShape)
                        .background(Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom)))
                        .border(1.dp, Brush.linearGradient(listOf(colors.gold.copy(alpha = 0.55f), colors.glassRimBottom)), brandShape)
                        .clickable(onClick = onBrandClick)
                        .testTag("topbar_brand_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(colors.accentDeep, colors.accent.copy(alpha = 0.85f))
                                    )
                                )
                                .border(1.dp, colors.gold.copy(alpha = 0.72f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tr("و", "W"),
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF6FBFA),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Text(
                            text = tr("وِرد", "Wird"),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    IslamicStarMedallion(size = 9.dp, color = colors.gold, filled = true)
                    Text(
                        text = "${atmosphere.periodLabel} · ${ArabicFormatting.todayHeaderLabel(lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.gold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                AnimatedContent(
                    targetState = state.currentRoute.localizedLabel(isEn),
                    transitionSpec = {
                        (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 3 }) togetherWith
                            (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 3 })
                    },
                    label = "topbar_title_anim"
                ) { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .liquidSpringPress(0.92f)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(colors.glassFillTop, colors.glassFillBottom)))
                    .border(
                        1.dp,
                        if (state.currentRoute == WirdRoute.SETTINGS) {
                            Brush.linearGradient(listOf(colors.accent, colors.gold))
                        } else {
                            Brush.linearGradient(listOf(colors.glassRimTop, colors.glassRimBottom))
                        },
                        CircleShape
                    )
                    .clickable(onClick = onSettingsClick)
                    .testTag("topbar_settings_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.currentRoute == WirdRoute.SETTINGS) IslamicIcons.RosetteGearFilled else IslamicIcons.RosetteGear,
                    contentDescription = tr("الإعدادات", "Settings"),
                    tint = if (state.currentRoute == WirdRoute.SETTINGS) colors.accent else colors.ink,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Floating iOS 27 Liquid Glass Capsule Dock with:
 * - Real-time sliding glass lens synced to HorizontalPager swipe gestures
 * - Central glowing Rub el Hizb Islamic Star Orb (tap OR swipe up to open All Sections)
 */
@Composable
private fun WirdFloatingGlassDock(
    currentRoute: WirdRoute,
    continuousPage: Float,
    onSelectPrimary: (WirdRoute) -> Unit,
    onOpenSections: () -> Unit
) {
    val colors = LocalWirdColors.current
    val capsuleShape = RoundedCornerShape(34.dp)
    val lensAlpha by animateFloatAsState(
        targetValue = if (continuousPage >= 0f) 1f else 0f,
        animationSpec = tween(220),
        label = "lens_alpha"
    )
    var cumulativeDrag by remember { mutableFloatStateOf(0f) }

    // Map continuous pager index [0..3] onto 5-slot RTL dock [0, 1, (orb=2), 3, 4]
    val slotPositions = remember { floatArrayOf(0f, 1f, 3f, 4f) }
    val activeSlotFraction = if (continuousPage >= 0f) {
        val clamped = continuousPage.coerceIn(0f, 3f)
        val low = clamped.toInt().coerceIn(0, 2)
        val frac = clamped - low
        slotPositions[low] + (slotPositions[low + 1] - slotPositions[low]) * frac
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = capsuleShape,
                    ambientColor = if (colors.isDark) Color(0x80000000) else Color(0x28356B59),
                    spotColor = if (colors.isDark) Color(0x66000000) else Color(0x308C6829)
                )
                .clip(capsuleShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.dockGlassBg.copy(alpha = if (colors.isDark) 0.90f else 0.94f),
                            colors.dockGlassBg.copy(alpha = if (colors.isDark) 0.80f else 0.88f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            colors.glassRimTop.copy(alpha = if (colors.isDark) 0.65f else 1f),
                            colors.gold.copy(alpha = 0.25f),
                            colors.glassRimBottom
                        )
                    ),
                    shape = capsuleShape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val density = LocalDensity.current
            val totalWidthPx = with(density) { maxWidth.toPx() }
            val slotWidthDp = maxWidth / 5f
            val slotWidthPx = totalWidthPx / 5f

            // Specular highlight arc across top of the floating capsule
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(0.75f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, colors.glassRimTop, Color.Transparent)
                        )
                    )
            )

            // Continuous sliding Liquid Glass Lens synced to finger swipe!
            val isEn = isEnglish()
            if (lensAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .graphicsLayer {
                            alpha = lensAlpha
                            translationX = if (isEn) activeSlotFraction * slotWidthPx else -(activeSlotFraction * slotWidthPx)
                        }
                        .width(slotWidthDp)
                        .height(54.dp)
                        .padding(horizontal = 3.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    colors.dockLens,
                                    colors.accentSoft.copy(alpha = 0.22f)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    colors.accent.copy(alpha = 0.6f),
                                    colors.gold.copy(alpha = 0.28f)
                                )
                            ),
                            shape = RoundedCornerShape(26.dp)
                        )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockTabItem(
                    route = WirdRoute.HOME,
                    selected = currentRoute == WirdRoute.HOME,
                    onClick = { onSelectPrimary(WirdRoute.HOME) },
                    modifier = Modifier.weight(1f)
                )
                DockTabItem(
                    route = WirdRoute.DHIKR,
                    selected = currentRoute == WirdRoute.DHIKR,
                    onClick = { onSelectPrimary(WirdRoute.DHIKR) },
                    modifier = Modifier.weight(1f)
                )

                // Central glowing Islamic Star (Rub el Hizb) Orb — Tap or Swipe Up!
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .liquidSpringPress(0.90f)
                            .shadow(
                                elevation = 8.dp,
                                shape = CircleShape,
                                ambientColor = Color(0x55000000),
                                spotColor = colors.accent.copy(alpha = 0.35f)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(colors.accentDeep, colors.accent.copy(alpha = 0.88f))
                                )
                            )
                            .border(
                                width = 1.5.dp,
                                brush = Brush.linearGradient(
                                    listOf(colors.gold.copy(alpha = 0.9f), Color.White.copy(alpha = 0.35f))
                                ),
                                shape = CircleShape
                            )
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { cumulativeDrag = 0f },
                                    onDragEnd = { cumulativeDrag = 0f },
                                    onVerticalDrag = { _, dragAmount ->
                                        cumulativeDrag += dragAmount
                                        if (cumulativeDrag < -36f) {
                                            cumulativeDrag = 0f
                                            onOpenSections()
                                        }
                                    }
                                )
                            }
                            .clickable(onClick = onOpenSections)
                            .testTag("bottom_sections_fab"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = IslamicIcons.RubElHizbGrid,
                            contentDescription = tr("الأقسام", "Sections"),
                            tint = Color(0xFFF6FBFA),
                            modifier = Modifier.size(23.dp)
                        )
                    }
                }

                DockTabItem(
                    route = WirdRoute.DUA,
                    selected = currentRoute == WirdRoute.DUA,
                    onClick = { onSelectPrimary(WirdRoute.DUA) },
                    modifier = Modifier.weight(1f)
                )
                DockTabItem(
                    route = WirdRoute.PROFILE,
                    selected = currentRoute == WirdRoute.PROFILE,
                    onClick = { onSelectPrimary(WirdRoute.PROFILE) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DockTabItem(
    route: WirdRoute,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWirdColors.current
    val fg by animateColorAsState(
        targetValue = if (selected) (if (colors.isDark) colors.accent else colors.accentDeep) else colors.muted,
        animationSpec = tween(220),
        label = "dock_tab_fg"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dock_icon_scale"
    )
    val isEn = isEnglish()
    val localized = route.localizedLabel(isEn)
    val dockLabel = route.localizedDockLabel(isEn)
    Column(
        modifier = modifier
            .heightIn(min = 54.dp)
            .liquidSpringPress(0.92f)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("bottom_nav_${route.id}")
            .padding(vertical = 5.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = glyphIcon(route.glyph, filled = selected),
            contentDescription = localized,
            tint = fg,
            modifier = Modifier
                .size(23.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = dockLabel,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WirdSidebar(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    val colors = LocalWirdColors.current
    val isEn = isEnglish()

    Surface(
        modifier = Modifier
            .width(244.dp)
            .fillMaxHeight(),
        color = colors.dockGlassBg,
        border = BorderStroke(1.dp, colors.line)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                IslamicStarMedallion(size = 20.dp, color = colors.gold, strokeWidth = 1.4f)
                Text(
                    text = tr("وِرد · الأقسام", "Wird · Sections"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink
                )
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(WirdRoute.enabledEntries) { route ->
                    val active = route == state.currentRoute
                    val routeLabel = route.localizedLabel(isEn)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .liquidSpringPress(0.96f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { viewModel.navigate(route) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) colors.accentSoft else Color.Transparent,
                        border = if (active) BorderStroke(1.dp, colors.accent.copy(alpha = 0.5f)) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = glyphIcon(route.glyph, filled = active),
                                contentDescription = routeLabel,
                                tint = if (active) (if (colors.isDark) colors.accent else colors.accentDeep) else colors.ink.copy(alpha = 0.85f),
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = routeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) colors.ink else colors.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WirdSecondaryRouteHost(
    route: WirdRoute,
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    when (route) {
        WirdRoute.CHALLENGES -> ChallengesScreen(state, viewModel)
        WirdRoute.ACHIEVEMENTS -> if (route.isEnabled) AchievementsScreen(state, viewModel) else HomeScreen(state, viewModel)
        WirdRoute.QURAN_FAVORITES -> QuranFavoritesScreen(state, viewModel)
        WirdRoute.DAILY_PLAN -> if (route.isEnabled) DailyPlanScreen(state, viewModel) else HomeScreen(state, viewModel)
        WirdRoute.IDEAS -> IdeasScreen(state, viewModel)
        WirdRoute.SHARES -> SharesScreen(state, viewModel)
        WirdRoute.HADITHS -> HadithsScreen(state, viewModel)
        WirdRoute.SETTINGS -> SettingsScreen(state, viewModel)
        else -> HomeScreen(state, viewModel)
    }
}
