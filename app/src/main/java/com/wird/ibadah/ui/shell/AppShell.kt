package com.wird.ibadah.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.wird.ibadah.model.CalendarAppointment
import com.wird.ibadah.model.ChallengeItem
import com.wird.ibadah.model.ConnectionStatus
import com.wird.ibadah.model.DailyTask
import com.wird.ibadah.model.DhikrCounter
import com.wird.ibadah.model.DuaItem
import com.wird.ibadah.model.ReflectionItem
import com.wird.ibadah.model.WirdRoute
import com.wird.ibadah.ui.components.AllSectionsPickerDialog
import com.wird.ibadah.ui.components.AppointmentEditDialog
import com.wird.ibadah.ui.components.ChallengeEditDialog
import com.wird.ibadah.ui.components.DailyTaskEditDialog
import com.wird.ibadah.ui.components.DhikrEditDialog
import com.wird.ibadah.ui.components.DuaEditDialog
import com.wird.ibadah.ui.components.ReflectionEditDialog
import com.wird.ibadah.ui.components.WirdContextMenuSheet
import com.wird.ibadah.ui.components.WirdReminderDialog
import com.wird.ibadah.ui.components.glyphIcon
import com.wird.ibadah.ui.screens.AchievementsScreen
import com.wird.ibadah.ui.screens.AiAssistantScreen
import com.wird.ibadah.ui.screens.CalendarScreen
import com.wird.ibadah.ui.screens.ChallengesScreen
import com.wird.ibadah.ui.screens.DailyPlanScreen
import com.wird.ibadah.ui.screens.DhikrScreen
import com.wird.ibadah.ui.screens.DuaScreen
import com.wird.ibadah.ui.screens.HadithsScreen
import com.wird.ibadah.ui.screens.HomeScreen
import com.wird.ibadah.ui.screens.IdeasScreen
import com.wird.ibadah.ui.screens.PrivateWorshipScreen
import com.wird.ibadah.ui.screens.ProfileScreen
import com.wird.ibadah.ui.screens.QuranFavoritesScreen
import com.wird.ibadah.ui.screens.ReflectionsScreen
import com.wird.ibadah.ui.screens.SettingsScreen
import com.wird.ibadah.ui.screens.SharesScreen
import com.wird.ibadah.ui.screens.UsageScreen
import com.wird.ibadah.ui.theme.AmiriFontFamily
import com.wird.ibadah.ui.theme.LocalWirdColors
import com.wird.ibadah.ui.theme.WirdTheme

@Composable
fun WirdAppRoot(viewModel: WirdViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        WirdTheme(themePreference = state.appState.preferences.theme) {
            val colors = LocalWirdColors.current
            var editingDhikr by remember { mutableStateOf<DhikrCounter?>(null) }
            var editingDua by remember { mutableStateOf<DuaItem?>(null) }
            var editingChallenge by remember { mutableStateOf<ChallengeItem?>(null) }
            var editingReflection by remember { mutableStateOf<ReflectionItem?>(null) }
            var editingDailyTask by remember { mutableStateOf<DailyTask?>(null) }
            var editingAppointment by remember { mutableStateOf<Pair<String, CalendarAppointment>?>(null) }

            BackHandler(
                enabled = state.privateWorship.blackoutMode ||
                    state.contextMenu != null ||
                    state.reminderDialog != null ||
                    state.sectionsPickerOpen ||
                    state.routeHistory.isNotEmpty() ||
                    state.currentRoute != WirdRoute.HOME
            ) {
                viewModel.navigateBack()
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(colors.page, colors.page2)))
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val prefs = state.appState.preferences
                    val useSidebar = when (prefs.desktopMode) {
                        "always" -> maxWidth >= 600.dp
                        "off" -> false
                        else -> maxWidth >= 840.dp
                    }

                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useSidebar && prefs.desktopSidebarSide == "right") {
                            WirdSidebar(state = state, viewModel = viewModel)
                        }

                        Scaffold(
                            modifier = Modifier.weight(1f),
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            topBar = {
                                WirdTopBar(
                                    state = state,
                                    onBrandClick = { viewModel.navigate(WirdRoute.HOME) },
                                    onLampClick = { viewModel.showToast(state.connectionStatus.label) },
                                    onSettingsClick = { viewModel.navigate(WirdRoute.SETTINGS) }
                                )
                            },
                            bottomBar = {
                                if (!useSidebar) {
                                    WirdBottomNav(
                                        currentRoute = state.currentRoute,
                                        onNavigate = viewModel::navigate,
                                        onOpenSections = { viewModel.setSectionsPickerOpen(true) }
                                    )
                                }
                            }
                        ) { innerPadding ->
                            val contentMaxWidth = if (prefs.desktopContentWidth == "medium") 720.dp else 980.dp
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .widthIn(max = contentMaxWidth)
                                ) {
                                    WirdRouteHost(state = state, viewModel = viewModel)
                                }
                            }
                        }

                        if (useSidebar && prefs.desktopSidebarSide == "left") {
                            WirdSidebar(state = state, viewModel = viewModel)
                        }
                    }
                }

                // Floating Toast overlay
                AnimatedVisibility(
                    visible = !state.toastMessage.isNullOrBlank(),
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 92.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.dialogBg,
                        border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.45f)),
                        shadowElevation = 6.dp
                    ) {
                        Text(
                            text = state.toastMessage.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.ink,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Full-screen Blackout Mode for Night Worship
                if (state.privateWorship.blackoutMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { viewModel.setBlackoutMode(false) }
                            .testTag("night_blackout_overlay"),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Text(
                            text = "اضغط في أي مكان للعودة",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF424A4C),
                            modifier = Modifier
                                .navigationBarsPadding()
                                .padding(bottom = 28.dp)
                        )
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
                    onEditReflection = { editingReflection = it },
                    onEditDailyTask = { editingDailyTask = it },
                    onEditAppointment = { dateKey, appt -> editingAppointment = dateKey to appt },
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
                    onSave = { t, d -> viewModel.addOrEditChallenge(t, d, editId = item.id) },
                    onDismiss = { editingChallenge = null }
                )
            }
            editingReflection?.let { item ->
                ReflectionEditDialog(
                    initial = item,
                    onSave = { v, r, tx -> viewModel.addOrEditReflection(v, r, tx, editId = item.id) },
                    onDismiss = { editingReflection = null }
                )
            }
            editingDailyTask?.let { item ->
                DailyTaskEditDialog(
                    initial = item,
                    onSave = { viewModel.saveDailyTask(it) },
                    onDismiss = { editingDailyTask = null }
                )
            }
            editingAppointment?.let { (dateKey, appt) ->
                AppointmentEditDialog(
                    initialDate = dateKey,
                    initial = appt,
                    onSave = { dk, t, c, tm, r -> viewModel.addOrEditAppointment(dk, t, c, tm, r, editId = appt.id) },
                    onDismiss = { editingAppointment = null }
                )
            }
        }
    }
}

@Composable
private fun WirdTopBar(
    state: WirdUiState,
    onBrandClick: () -> Unit,
    onLampClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val colors = LocalWirdColors.current
    val pulseTransition = rememberInfiniteTransition(label = "lamp_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "lamp_alpha"
    )
    val lampColor = when (state.connectionStatus) {
        ConnectionStatus.CHECKING -> colors.lampChecking
        ConnectionStatus.ONLINE -> colors.lampOnline
        ConnectionStatus.SYNCING -> colors.lampSyncing
        ConnectionStatus.OFFLINE -> colors.lampOffline
    }

    Surface(
        color = colors.barBg,
        border = BorderStroke(1.dp, colors.line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onBrandClick)
                    .testTag("topbar_brand_button"),
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceStrong,
                border = BorderStroke(1.dp, colors.line)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(listOf(colors.accentDeep, colors.gold))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "و",
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF6FBFA),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Text(
                        text = "وِرد",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.ink
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = ArabicFormatting.todayHeaderLabel(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.gold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = state.currentRoute.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onLampClick)
                    .testTag("connection_lamp_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(lampColor.copy(alpha = 0.2f * pulseAlpha)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .alpha(if (state.connectionStatus == ConnectionStatus.CHECKING || state.connectionStatus == ConnectionStatus.SYNCING) pulseAlpha else 1f)
                            .clip(CircleShape)
                            .background(lampColor)
                    )
                }
            }

            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier.testTag("topbar_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "الإعدادات",
                    tint = if (state.currentRoute == WirdRoute.SETTINGS) colors.accent else colors.ink
                )
            }
        }
    }
}

@Composable
private fun WirdBottomNav(
    currentRoute: WirdRoute,
    onNavigate: (WirdRoute) -> Unit,
    onOpenSections: () -> Unit
) {
    val colors = LocalWirdColors.current
    Surface(
        color = colors.barBg,
        border = BorderStroke(1.dp, colors.line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavTab(
                route = WirdRoute.HOME,
                selected = currentRoute == WirdRoute.HOME,
                onClick = { onNavigate(WirdRoute.HOME) },
                modifier = Modifier.weight(1f)
            )
            BottomNavTab(
                route = WirdRoute.DHIKR,
                selected = currentRoute == WirdRoute.DHIKR,
                onClick = { onNavigate(WirdRoute.DHIKR) },
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .offset(y = (-6).dp),
                contentAlignment = Alignment.Center
            ) {
                FloatingActionButton(
                    onClick = onOpenSections,
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("bottom_sections_fab"),
                    shape = RoundedCornerShape(18.dp),
                    containerColor = colors.accentDeep,
                    contentColor = Color(0xFFF6FBFA),
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp)
                ) {
                    Icon(Icons.Outlined.GridView, contentDescription = "الأقسام")
                }
            }
            BottomNavTab(
                route = WirdRoute.DUA,
                selected = currentRoute == WirdRoute.DUA,
                onClick = { onNavigate(WirdRoute.DUA) },
                modifier = Modifier.weight(1f)
            )
            BottomNavTab(
                route = WirdRoute.PROFILE,
                selected = currentRoute == WirdRoute.PROFILE,
                onClick = { onNavigate(WirdRoute.PROFILE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BottomNavTab(
    route: WirdRoute,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalWirdColors.current
    val fg = if (selected) (if (colors.isDark) colors.accent else colors.accentDeep) else colors.muted
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("bottom_nav_${route.id}")
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = glyphIcon(route.glyph),
            contentDescription = route.label,
            tint = fg,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = when (route) {
                WirdRoute.HOME -> "الرئيسية"
                WirdRoute.PROFILE -> "بطاقتي"
                else -> route.label
            },
            style = MaterialTheme.typography.labelSmall,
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
    val prefs = state.appState.preferences
    val collapsed = prefs.desktopSidebarCollapsed || prefs.desktopNavDisplay == "icons"
    val width = if (collapsed) 78.dp else 236.dp

    Surface(
        modifier = Modifier
            .width(width)
            .fillMaxHeight(),
        color = colors.barBg,
        border = BorderStroke(1.dp, colors.line)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!collapsed) {
                    Text("وِرد · الأقسام", style = MaterialTheme.typography.titleMedium, color = colors.ink)
                }
                IconButton(
                    onClick = {
                        viewModel.updatePreferences { it.copy(desktopSidebarCollapsed = !it.desktopSidebarCollapsed) }
                    }
                ) {
                    Icon(
                        imageVector = if (collapsed) Icons.AutoMirrored.Outlined.KeyboardArrowLeft else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = "طي الشريط الجانبي",
                        tint = colors.muted
                    )
                }
            }
            if (!collapsed && prefs.desktopQuickSections.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    prefs.desktopQuickSections.take(4).forEach { id ->
                        val r = WirdRoute.fromId(id)
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.navigate(r) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (state.currentRoute == r) colors.accentSoft else colors.surfaceStrong,
                            border = BorderStroke(1.dp, colors.line)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(glyphIcon(r.glyph), contentDescription = r.label, tint = colors.gold, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
                HorizontalDivider(color = colors.line)
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(WirdRoute.entries) { route ->
                    val active = route == state.currentRoute
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { viewModel.navigate(route) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) colors.accentSoft else Color.Transparent,
                        border = if (active) BorderStroke(1.dp, colors.accent.copy(alpha = 0.5f)) else null
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (collapsed) Arrangement.Center else Arrangement.Start
                        ) {
                            Icon(
                                imageVector = glyphIcon(route.glyph),
                                contentDescription = route.label,
                                tint = if (active) (if (colors.isDark) colors.accent else colors.accentDeep) else colors.muted,
                                modifier = Modifier.size(20.dp)
                            )
                            if (!collapsed) {
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = route.label,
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
}

@Composable
private fun WirdRouteHost(
    state: WirdUiState,
    viewModel: WirdViewModel
) {
    when (state.currentRoute) {
        WirdRoute.HOME -> HomeScreen(state, viewModel)
        WirdRoute.DHIKR -> DhikrScreen(state, viewModel)
        WirdRoute.DUA -> DuaScreen(state, viewModel)
        WirdRoute.CHALLENGES -> ChallengesScreen(state, viewModel)
        WirdRoute.REFLECTIONS -> ReflectionsScreen(state, viewModel)
        WirdRoute.ACHIEVEMENTS -> AchievementsScreen(state, viewModel)
        WirdRoute.CALENDAR -> CalendarScreen(state, viewModel)
        WirdRoute.QURAN_FAVORITES -> QuranFavoritesScreen(state, viewModel)
        WirdRoute.DAILY_PLAN -> DailyPlanScreen(state, viewModel)
        WirdRoute.IDEAS -> IdeasScreen(state, viewModel)
        WirdRoute.SHARES -> SharesScreen(state, viewModel)
        WirdRoute.AI_ASSISTANT -> AiAssistantScreen(state, viewModel)
        WirdRoute.HADITHS -> HadithsScreen(state, viewModel)
        WirdRoute.USAGE -> UsageScreen(state, viewModel)
        WirdRoute.PRIVATE_WORSHIP -> PrivateWorshipScreen(state, viewModel)
        WirdRoute.PROFILE -> ProfileScreen(state, viewModel)
        WirdRoute.SETTINGS -> SettingsScreen(state, viewModel)
    }
}
