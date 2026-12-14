package com.notora.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notora.app.data.NotoraState
import com.notora.app.theme.LocalNotoraColors
import com.notora.app.theme.NotoraTheme
import com.notora.app.ui.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class NavSection(val label: String, val shortLabel: String, val icon: ImageVector, val group: String) {
    DASHBOARD("Genel Bakış", "Bugün", Icons.Rounded.SpaceDashboard, "ÇALIŞMA ALANI"),
    NOTES("Notlar & Çizim", "Notlar", Icons.Rounded.Description, "ÇALIŞMA ALANI"),
    PDF_STUDIO("PDF & E-Kitap", "PDF", Icons.Rounded.PictureAsPdf, "ÇALIŞMA ALANI"),
    TASKS("Görevler & Kanban", "Görevler", Icons.Rounded.TaskAlt, "ÇALIŞMA ALANI"),
    PLANNER("Planlayıcı", "Plan", Icons.Rounded.CalendarMonth, "ÇALIŞMA ALANI"),
    UNIVERSITY("Üniversite", "Dersler", Icons.Rounded.School, "YAŞAM & GELİŞİM"),
    HABITS("Alışkanlık & Sayaç", "Sayaç", Icons.Rounded.LocalFireDepartment, "YAŞAM & GELİŞİM"),
    FITNESS("Spor & Sağlık", "Spor", Icons.Rounded.FitnessCenter, "YAŞAM & GELİŞİM"),
    BUDGET("Bütçe & Finans", "Bütçe", Icons.Rounded.AccountBalanceWallet, "YAŞAM & GELİŞİM"),
    FOCUS("Odak & Pomodoro", "Odak", Icons.Rounded.Timer, "ARAÇLAR"),
    WIDGETS("Post-it & Widget", "Widget", Icons.AutoMirrored.Rounded.StickyNote2, "ARAÇLAR"),
    SETTINGS("Ayarlar", "Ayarlar", Icons.Rounded.Settings, "SİSTEM")
}

@Composable
fun NotoraApp(
    state: NotoraState = remember { NotoraState() },
    isDesktop: Boolean = false,
    initialSection: NavSection = NavSection.DASHBOARD,
    initialTasksTab: Int = 0,
    initialNotesMode: Int = 0
) {
    var currentSection by remember { mutableStateOf(initialSection) }
    var sidebarCollapsed by remember { mutableStateOf(false) }
    var showCommandPalette by remember { mutableStateOf(false) }

    // Background reminder ticker
    LaunchedEffect(Unit) {
        while (true) {
            state.checkAndFireDueReminders()
            delay(15_000L)
        }
    }

    // Auto-dismiss in-app toast banner after 5s
    LaunchedEffect(state.activeNotificationBanner) {
        if (state.activeNotificationBanner != null) {
            delay(5_000L)
            state.activeNotificationBanner = null
        }
    }

    NotoraTheme(darkTheme = state.workspace.darkTheme) {
        val colors = LocalNotoraColors.current
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val density = LocalDensity.current
        val imeBottomPx = WindowInsets.ime.getBottom(density)
        val isImeVisible = !isDesktop && imeBottomPx > 0

        fun dismissKeyboard() {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }

        if (showCommandPalette) {
            CommandPaletteDialog(
                state = state,
                onDismiss = { showCommandPalette = false },
                onNavigate = { currentSection = it }
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.isCtrlPressed && event.key == Key.K) {
                        showCommandPalette = !showCommandPalette
                        true
                    } else false
                },
            color = colors.canvas
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 820.dp
                val isCompactTablet = isWide && maxWidth < 1050.dp
                val fullPdfMode = state.isPdfFullscreen && currentSection == NavSection.PDF_STUDIO
                val fullWordMode = state.isWordFullscreen && currentSection == NavSection.NOTES

                if (fullPdfMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (!isDesktop) Modifier.safeDrawingPadding() else Modifier)
                            .background(colors.canvas)
                    ) {
                        PdfStudioScreen(state, isWide, onNavigate = { currentSection = it })
                    }
                } else if (fullWordMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (!isDesktop) Modifier.safeDrawingPadding() else Modifier)
                            .background(colors.canvas)
                    ) {
                        NotesScreen(state, isWide, initialEditorMode = initialNotesMode)
                    }
                } else if (isWide) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (!isDesktop) Modifier.safeDrawingPadding() else Modifier)
                    ) {
                        DesktopSidebar(
                            state = state,
                            currentSection = currentSection,
                            collapsed = sidebarCollapsed,
                            compactWidth = isCompactTablet,
                            onSelectSection = { currentSection = it },
                            onToggleCollapse = { sidebarCollapsed = !sidebarCollapsed },
                            onOpenCommandPalette = { showCommandPalette = true }
                        )
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(colors.border))
                        Box(modifier = Modifier.weight(1f).fillMaxHeight().background(colors.canvas)) {
                            ScreenRouter(
                                section = currentSection,
                                state = state,
                                isWide = true,
                                isDesktop = isDesktop,
                                initialTasksTab = initialTasksTab,
                                initialNotesMode = initialNotesMode,
                                onNavigate = { currentSection = it },
                                onOpenCommandPalette = { showCommandPalette = true }
                            )
                        }
                    }
                } else {
                    val drawerState = rememberDrawerState(DrawerValue.Closed)
                    val scope = rememberCoroutineScope()
                    val bottomItems = listOf(
                        NavSection.DASHBOARD,
                        NavSection.NOTES,
                        NavSection.PDF_STUDIO,
                        NavSection.TASKS,
                        NavSection.PLANNER
                    )

                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            ModalDrawerSheet(
                                drawerContainerColor = colors.sidebar,
                                modifier = Modifier.width(284.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    SidebarContent(
                                        state = state,
                                        currentSection = currentSection,
                                        onSelectSection = {
                                            currentSection = it
                                            scope.launch { drawerState.close() }
                                        },
                                        onOpenCommandPalette = {
                                            scope.launch { drawerState.close() }
                                            showCommandPalette = true
                                        }
                                    )
                                }
                            }
                        }
                    ) {
                        Scaffold(
                            containerColor = colors.canvas,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            topBar = {
                                Surface(color = colors.sidebar, modifier = Modifier.fillMaxWidth()) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .statusBarsPadding()
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { dismissKeyboard(); scope.launch { drawerState.open() } }) {
                                                    Icon(Icons.Rounded.Menu, contentDescription = "Menü", tint = colors.textPrimary)
                                                }
                                                NotoraLogoImage(size = 24.dp)
                                                Spacer(Modifier.width(8.dp))
                                                Text(currentSection.label, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                                                if (isImeVisible) {
                                                    FilledTonalButton(
                                                        onClick = { dismissKeyboard() },
                                                        shape = RoundedCornerShape(10.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                        modifier = Modifier.height(32.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.KeyboardHide, contentDescription = "Klavyeyi Kapat", tint = colors.accent, modifier = Modifier.size(16.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text("Bitti", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
                                                    }
                                                }
                                                IconButton(onClick = { dismissKeyboard(); showCommandPalette = true }) {
                                                    Icon(Icons.Rounded.Search, contentDescription = "Ara", tint = colors.textSecondary)
                                                }
                                                IconButton(onClick = { state.toggleDarkTheme() }) {
                                                    Icon(
                                                        if (state.workspace.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                                        contentDescription = "Tema",
                                                        tint = colors.textSecondary
                                                    )
                                                }
                                            }
                                        }
                                        HorizontalDivider(color = colors.borderSubtle)
                                    }
                                }
                            },
                            bottomBar = {
                                // Hide mobile capsule dock cleanly while typing on iPhone so keyboard has full room!
                                AnimatedVisibility(
                                    visible = !isImeVisible,
                                    enter = slideInVertically(tween(180)) { it } + fadeIn(tween(150)),
                                    exit = slideOutVertically(tween(150)) { it } + fadeOut(tween(120))
                                ) {
                                    // Floating Glassmorphic Mobile Capsule Dock
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .navigationBarsPadding()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(22.dp),
                                            color = colors.glass,
                                            border = BorderStroke(1.dp, if (colors.isDark) colors.specular else colors.border),
                                            shadowElevation = 14.dp
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                                                horizontalArrangement = Arrangement.SpaceEvenly,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                bottomItems.forEach { sec ->
                                                    val active = currentSection == sec
                                                    val bg by animateColorAsState(if (active) colors.accentSoft else Color.Transparent, tween(200))
                                                    val tint by animateColorAsState(if (active) colors.accent else colors.textSecondary, tween(200))
                                                    Column(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(bg)
                                                            .springClickable(0.92f) {
                                                                dismissKeyboard()
                                                                currentSection = sec
                                                            }
                                                            .padding(vertical = 5.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Icon(sec.icon, contentDescription = sec.shortLabel, tint = tint, modifier = Modifier.size(20.dp))
                                                        Text(
                                                            sec.shortLabel,
                                                            fontSize = 10.sp,
                                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                            color = tint,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                                    .imePadding()
                            ) {
                                ScreenRouter(
                                    section = currentSection,
                                    state = state,
                                    isWide = false,
                                    isDesktop = isDesktop,
                                    initialTasksTab = initialTasksTab,
                                    initialNotesMode = initialNotesMode,
                                    onNavigate = { dismissKeyboard(); currentSection = it },
                                    onOpenCommandPalette = { dismissKeyboard(); showCommandPalette = true }
                                )
                            }
                        }
                    }
                }

                // Floating iOS / Mobile Keyboard Dismiss Pill docked cleanly above the soft keyboard!
                AnimatedVisibility(
                    visible = isImeVisible,
                    enter = fadeIn(tween(150)) + scaleIn(tween(160), initialScale = 0.9f),
                    exit = fadeOut(tween(120)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .imePadding()
                        .padding(end = 14.dp, bottom = 10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.glass,
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.55f)),
                        shadowElevation = 12.dp,
                        modifier = Modifier.springClickable(0.92f) { dismissKeyboard() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.KeyboardHide, contentDescription = "Klavyeyi Kapat", tint = colors.accent, modifier = Modifier.size(16.dp))
                            Text("Klavyeyi Kapat", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                        }
                    }
                }

                // Animated Glassmorphic In-App Notification Toast Banner
                var lastBanner by remember { mutableStateOf<Pair<String, String>?>(null) }
                if (state.activeNotificationBanner != null) lastBanner = state.activeNotificationBanner

                AnimatedVisibility(
                    visible = state.activeNotificationBanner != null,
                    enter = slideInVertically(spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)) { -it } + fadeIn(tween(180)),
                    exit = slideOutVertically(tween(200)) { -it } + fadeOut(tween(160)),
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 18.dp, end = 22.dp)
                ) {
                    val banner = lastBanner
                    if (banner != null) {
                        Surface(
                            modifier = Modifier.widthIn(max = 385.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = colors.glass,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.55f)),
                            shadowElevation = 18.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(11.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(colors.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(banner.first, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Text(banner.second, fontSize = 12.sp, color = colors.textSecondary)
                                }
                                IconButton(onClick = { state.activeNotificationBanner = null }, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopSidebar(
    state: NotoraState,
    currentSection: NavSection,
    collapsed: Boolean,
    compactWidth: Boolean,
    onSelectSection: (NavSection) -> Unit,
    onToggleCollapse: () -> Unit,
    onOpenCommandPalette: () -> Unit
) {
    val colors = LocalNotoraColors.current
    val expandedW = if (compactWidth) 228.dp else 258.dp
    val animatedWidth by animateDpAsState(
        targetValue = if (collapsed) 72.dp else expandedW,
        animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
    )

    Column(
        modifier = Modifier
            .width(animatedWidth)
            .fillMaxHeight()
            .background(colors.sidebar)
            .padding(vertical = 14.dp, horizontal = if (collapsed) 9.dp else 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (!collapsed) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NotoraLogoImage(size = 30.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Notora", fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = (-0.3).sp, color = colors.textPrimary)
                        Text("Kişisel Stüdyo", fontSize = 10.5.sp, color = colors.textMuted)
                    }
                }
            }
            val collapseInteraction = remember { MutableInteractionSource() }
            val collapseHovered by collapseInteraction.collectIsHoveredAsState()
            val collapseBg by animateColorAsState(if (collapseHovered) colors.cardElevated else Color.Transparent, tween(140))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(collapseBg)
                    .hoverable(collapseInteraction)
                    .springClickable(0.9f) { onToggleCollapse() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (collapsed) Icons.Rounded.ChevronRight else Icons.Rounded.ChevronLeft,
                    contentDescription = "Daralt",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        if (collapsed) {
            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(11.dp))
                        .springClickable(0.92f) { onOpenCommandPalette() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Ara", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.height(4.dp))
                NavSection.entries.forEach { sec ->
                    val active = currentSection == sec
                    val inter = remember { MutableInteractionSource() }
                    val hov by inter.collectIsHoveredAsState()
                    val bg by animateColorAsState(
                        when {
                            active -> colors.accentSoft
                            hov -> colors.cardElevated
                            else -> Color.Transparent
                        },
                        tween(160)
                    )
                    val tint by animateColorAsState(if (active) colors.accent else colors.textSecondary, tween(160))
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(bg)
                            .border(1.dp, if (active) colors.accent.copy(alpha = 0.35f) else Color.Transparent, RoundedCornerShape(11.dp))
                            .hoverable(inter)
                            .springClickable(0.92f) { onSelectSection(sec) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(sec.icon, contentDescription = sec.label, tint = tint, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Box(
                modifier = Modifier.align(Alignment.CenterHorizontally).size(40.dp).clip(RoundedCornerShape(10.dp)).springClickable(0.9f) { state.toggleDarkTheme() },
                contentAlignment = Alignment.Center
            ) {
                Icon(if (state.workspace.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode, contentDescription = "Tema", tint = colors.textSecondary)
            }
        } else {
            SidebarContent(state, currentSection, onSelectSection, onOpenCommandPalette)
        }
    }
}

@Composable
private fun SidebarContent(
    state: NotoraState,
    currentSection: NavSection,
    onSelectSection: (NavSection) -> Unit,
    onOpenCommandPalette: () -> Unit
) {
    val colors = LocalNotoraColors.current
    val ws = state.workspace
    val openTasksCount = ws.todos.count { !it.completed }

    Column(modifier = Modifier.fillMaxHeight()) {
        // Spotlight Search Bar Pill
        val searchInter = remember { MutableInteractionSource() }
        val searchHovered by searchInter.collectIsHoveredAsState()
        val searchBorder by animateColorAsState(if (searchHovered) colors.accent.copy(alpha = 0.5f) else colors.border, tween(160))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(colors.card)
                .border(1.dp, searchBorder, RoundedCornerShape(11.dp))
                .hoverable(searchInter)
                .springClickable(0.97f) { onOpenCommandPalette() }
                .padding(horizontal = 11.dp, vertical = 9.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = if (searchHovered) colors.accent else colors.textMuted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text("Hızlı ara...", fontSize = 12.5.sp, color = colors.textMuted)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(colors.cardElevated)
                    .border(1.dp, colors.border, RoundedCornerShape(5.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text("Ctrl+K", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textMuted)
            }
        }

        Spacer(Modifier.height(14.dp))

        val groups = listOf("ÇALIŞMA ALANI", "YAŞAM & GELİŞİM", "ARAÇLAR")
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            groups.forEachIndexed { gIdx, groupName ->
                if (gIdx > 0) Spacer(Modifier.height(12.dp))
                Box(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                    SectionLabel(groupName)
                }
                NavSection.entries.filter { it.group == groupName }.forEach { sec ->
                    val active = currentSection == sec
                    val inter = remember { MutableInteractionSource() }
                    val hovered by inter.collectIsHoveredAsState()

                    val bg by animateColorAsState(
                        when {
                            active -> colors.accentSoft
                            hovered -> colors.cardElevated.copy(alpha = 0.72f)
                            else -> Color.Transparent
                        },
                        tween(170)
                    )
                    val iconTint by animateColorAsState(
                        when {
                            active -> colors.accent
                            hovered -> colors.textPrimary
                            else -> colors.textSecondary
                        },
                        tween(170)
                    )
                    val textCol by animateColorAsState(if (active) colors.accent else colors.textPrimary, tween(170))

                    val badge = when (sec) {
                        NavSection.PDF_STUDIO -> if (ws.pdfDocuments.isNotEmpty()) "${ws.pdfDocuments.size}" else null
                        NavSection.TASKS -> if (openTasksCount > 0) "$openTasksCount" else null
                        NavSection.HABITS -> if (ws.quitTrackers.isNotEmpty()) "${ws.quitTrackers.size}" else null
                        NavSection.WIDGETS -> if (ws.stickyNotes.isNotEmpty()) "${ws.stickyNotes.size}" else null
                        else -> null
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .hoverable(inter)
                            .springClickable(0.97f) { onSelectSection(sec) }
                            .padding(end = 10.dp, top = 8.5.dp, bottom = 8.5.dp, start = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            // Linear-style glowing left active pill indicator
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(if (active) 18.dp else 0.dp)
                                    .clip(CircleShape)
                                    .background(if (active) Brush.verticalGradient(listOf(colors.accent, colors.purple)) else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)))
                            )
                            Spacer(Modifier.width(7.dp))
                            Icon(sec.icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                sec.label,
                                fontSize = 12.8.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = textCol,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (badge != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) colors.accent.copy(alpha = 0.2f) else colors.cardElevated)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(badge, fontSize = 10.5.sp, color = if (active) colors.accent else colors.textMuted, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = colors.borderSubtle, modifier = Modifier.padding(vertical = 8.dp))

        // Settings & Theme Footer
        val settingsActive = currentSection == NavSection.SETTINGS
        val settingsBg by animateColorAsState(if (settingsActive) colors.accentSoft else Color.Transparent, tween(160))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(settingsBg)
                .springClickable(0.97f) { onSelectSection(NavSection.SETTINGS) }
                .padding(horizontal = 10.dp, vertical = 8.5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Settings, contentDescription = null, tint = if (settingsActive) colors.accent else colors.textSecondary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(10.dp))
            Text("Ayarlar & Yedekleme", fontSize = 12.5.sp, fontWeight = if (settingsActive) FontWeight.SemiBold else FontWeight.Medium, color = if (settingsActive) colors.accent else colors.textSecondary)
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.cardElevated.copy(alpha = 0.65f))
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(10.dp))
                .springClickable(0.97f) { state.toggleDarkTheme() }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (ws.darkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text(if (ws.darkTheme) "Obsidyen Koyu" else "Kağıt Aydınlık", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
            }
            Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun ScreenRouter(
    section: NavSection,
    state: NotoraState,
    isWide: Boolean,
    isDesktop: Boolean,
    initialTasksTab: Int = 0,
    initialNotesMode: Int = 0,
    onNavigate: (NavSection) -> Unit,
    onOpenCommandPalette: () -> Unit
) {
    AnimatedContent(
        targetState = section,
        transitionSpec = {
            (fadeIn(animationSpec = tween(220)) +
                slideInVertically(animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)) { 18 } +
                scaleIn(initialScale = 0.992f, animationSpec = tween(220)))
                .togetherWith(fadeOut(animationSpec = tween(120)))
        }
    ) { target ->
        when (target) {
            NavSection.DASHBOARD -> DashboardScreen(state, isWide, onNavigate, onOpenCommandPalette)
            NavSection.NOTES -> NotesScreen(state, isWide, initialEditorMode = initialNotesMode)
            NavSection.PDF_STUDIO -> PdfStudioScreen(state, isWide, onNavigate)
            NavSection.TASKS -> TasksScreen(state, isWide, initialTab = initialTasksTab)
            NavSection.PLANNER -> PlannerScreen(state, isWide)
            NavSection.UNIVERSITY -> UniversityScreen(state, isWide)
            NavSection.HABITS -> HabitsScreen(state, isWide)
            NavSection.FITNESS -> FitnessScreen(state, isWide)
            NavSection.BUDGET -> BudgetScreen(state, isWide)
            NavSection.FOCUS -> FocusTimerScreen(state, isWide)
            NavSection.WIDGETS -> WidgetsScreen(state, isWide, isDesktop)
            NavSection.SETTINGS -> SettingsAndSearchScreen(state, isWide, onNavigate)
        }
    }
}
