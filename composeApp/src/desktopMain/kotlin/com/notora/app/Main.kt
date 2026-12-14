package com.notora.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.*
import com.notora.app.data.NotoraState
import com.notora.app.theme.LocalNotoraColors
import com.notora.app.theme.NotoraTheme
import com.notora.app.ui.NotoraLogoImage
import com.notora.app.ui.springClickable
import java.awt.Cursor
import java.awt.Frame
import java.awt.GraphicsEnvironment
import java.awt.Rectangle
import java.awt.Toolkit
import javax.imageio.ImageIO
import kotlin.math.roundToInt

private fun getSafeWorkArea(window: java.awt.Window?): Rectangle {
    val ge = GraphicsEnvironment.getLocalGraphicsEnvironment()
    val gc = window?.graphicsConfiguration ?: ge.defaultScreenDevice.defaultConfiguration
    val bounds = gc.bounds
    val insets = Toolkit.getDefaultToolkit().getScreenInsets(gc)
    return Rectangle(
        bounds.x + insets.left,
        bounds.y + insets.top,
        (bounds.width - insets.left - insets.right).coerceAtLeast(640),
        (bounds.height - insets.top - insets.bottom).coerceAtLeast(480)
    )
}

fun main() = application {
    val state = remember { NotoraState() }

    // Compute DPI-safe initial window size strictly within the usable work area (never overflows 125%/150% laptops)
    val initialWorkArea = remember { getSafeWorkArea(null) }
    val initW = (initialWorkArea.width - 64).coerceIn(880, 1280)
    val initH = (initialWorkArea.height - 56).coerceIn(600, 820)

    val windowState = rememberWindowState(
        size = DpSize(initW.dp, initH.dp),
        position = WindowPosition(Alignment.Center)
    )
    var alwaysOnTop by remember { mutableStateOf(false) }
    var isCustomMaximized by remember { mutableStateOf(false) }
    var savedFloatingBounds by remember { mutableStateOf<Rectangle?>(null) }

    val appIcon = remember {
        try {
            val stream = Thread.currentThread().contextClassLoader.getResourceAsStream("notora_icon.png")
            stream?.use { ImageIO.read(it)?.toPainter() }
        } catch (_: Exception) {
            null
        }
    }

    Window(
        onCloseRequest = ::exitApplication,
        title = "Notora",
        icon = appIcon,
        state = windowState,
        undecorated = true,
        resizable = true,
        alwaysOnTop = alwaysOnTop
    ) {
        // Intercept OS-triggered maximize (e.g. titlebar double-click or Win+Up) and route to exact work-area bounds
        LaunchedEffect(windowState.placement) {
            if (windowState.placement == WindowPlacement.Maximized) {
                windowState.placement = WindowPlacement.Floating
                if (!isCustomMaximized) {
                    savedFloatingBounds = Rectangle(window.bounds)
                    val wa = getSafeWorkArea(window)
                    window.extendedState = Frame.NORMAL
                    window.setBounds(wa.x, wa.y, wa.width, wa.height)
                    isCustomMaximized = true
                } else {
                    val restore = savedFloatingBounds ?: run {
                        val wa = getSafeWorkArea(window)
                        val rw = initW.coerceAtMost(wa.width - 40)
                        val rh = initH.coerceAtMost(wa.height - 40)
                        Rectangle(wa.x + (wa.width - rw) / 2, wa.y + (wa.height - rh) / 2, rw, rh)
                    }
                    window.extendedState = Frame.NORMAL
                    window.setBounds(restore.x, restore.y, restore.width, restore.height)
                    isCustomMaximized = false
                }
            }
        }

        fun toggleCustomMaximize() {
            if (!isCustomMaximized) {
                savedFloatingBounds = Rectangle(window.bounds)
                val wa = getSafeWorkArea(window)
                window.extendedState = Frame.NORMAL
                window.setBounds(wa.x, wa.y, wa.width, wa.height)
                isCustomMaximized = true
            } else {
                val restore = savedFloatingBounds ?: run {
                    val wa = getSafeWorkArea(window)
                    val rw = initW.coerceAtMost(wa.width - 40)
                    val rh = initH.coerceAtMost(wa.height - 40)
                    Rectangle(wa.x + (wa.width - rw) / 2, wa.y + (wa.height - rh) / 2, rw, rh)
                }
                window.extendedState = Frame.NORMAL
                window.setBounds(restore.x, restore.y, restore.width, restore.height)
                isCustomMaximized = false
            }
        }

        NotoraTheme(darkTheme = state.workspace.darkTheme) {
            val colors = LocalNotoraColors.current

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.canvas)
                    .then(if (!isCustomMaximized) Modifier.border(1.dp, colors.border) else Modifier)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Sleek Custom Integrated Titlebar (Drag to move, double-click to maximize/restore)
                    WindowDraggableArea {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .background(colors.sidebar)
                                .padding(start = 14.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                NotoraLogoImage(size = 20.dp)
                                Spacer(Modifier.width(9.dp))
                                Text("Notora", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.accentSoft)
                                        .padding(horizontal = 6.dp, vertical = 1.5.dp)
                                ) {
                                    Text("v9.2", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = colors.accent)
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                TitlebarPillButton(
                                    icon = Icons.AutoMirrored.Rounded.StickyNote2,
                                    label = "Post-it",
                                    active = state.workspace.stickyNotes.any { it.openAsDesktopWidget },
                                    onClick = {
                                        val first = state.workspace.stickyNotes.firstOrNull()
                                        if (first != null) state.toggleStickyDesktopWidget(first.id)
                                        else state.addStickyNote("Hızlı Not", "", 0xFFFEF08A, openWidget = true)
                                    }
                                )
                                TitlebarPillButton(
                                    icon = Icons.Rounded.Timer,
                                    label = "Odak",
                                    active = state.showPomodoroWidget,
                                    onClick = { state.showPomodoroWidget = !state.showPomodoroWidget }
                                )
                                TitlebarPillButton(
                                    icon = Icons.Rounded.LocalFireDepartment,
                                    label = "Sayaç",
                                    active = state.showStreakWidget,
                                    onClick = { state.showStreakWidget = !state.showStreakWidget }
                                )
                                TitlebarPillButton(
                                    icon = Icons.Rounded.CheckCircle,
                                    label = "Görev",
                                    active = state.showTasksWidget,
                                    onClick = { state.showTasksWidget = !state.showTasksWidget }
                                )

                                Box(modifier = Modifier.padding(horizontal = 6.dp).width(1.dp).height(16.dp).background(colors.border))

                                TitlebarIconButton(
                                    icon = Icons.Rounded.PushPin,
                                    tint = if (alwaysOnTop) colors.accent else colors.textMuted,
                                    onClick = { alwaysOnTop = !alwaysOnTop }
                                )
                                TitlebarIconButton(
                                    icon = Icons.Rounded.Remove,
                                    tint = colors.textSecondary,
                                    onClick = { windowState.isMinimized = true }
                                )
                                TitlebarIconButton(
                                    icon = if (isCustomMaximized) Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
                                    tint = colors.textSecondary,
                                    onClick = { toggleCustomMaximize() }
                                )
                                TitlebarIconButton(
                                    icon = Icons.Rounded.Close,
                                    tint = colors.textSecondary,
                                    hoverDanger = true,
                                    onClick = ::exitApplication
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.border))

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        NotoraApp(state = state, isDesktop = true)
                    }
                }

                // Subtle Edge & Corner Resize Handles when floating (for undecorated window ergonomics)
                if (!isCustomMaximized) {
                    // Right edge resize
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(5.dp)
                            .pointerHoverIcon(PointerIcon(Cursor.getPredefinedCursor(Cursor.E_RESIZE_CURSOR)))
                            .pointerInput(Unit) {
                                detectDragGestures { _, drag ->
                                    val newW = (window.width + drag.x.roundToInt()).coerceAtLeast(820)
                                    window.setSize(newW, window.height)
                                }
                            }
                    )
                    // Bottom edge resize
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(5.dp)
                            .pointerHoverIcon(PointerIcon(Cursor.getPredefinedCursor(Cursor.S_RESIZE_CURSOR)))
                            .pointerInput(Unit) {
                                detectDragGestures { _, drag ->
                                    val newH = (window.height + drag.y.roundToInt()).coerceAtLeast(560)
                                    window.setSize(window.width, newH)
                                }
                            }
                    )
                    // Bottom-right corner resize
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(14.dp)
                            .pointerHoverIcon(PointerIcon(Cursor.getPredefinedCursor(Cursor.SE_RESIZE_CURSOR)))
                            .pointerInput(Unit) {
                                detectDragGestures { _, drag ->
                                    val newW = (window.width + drag.x.roundToInt()).coerceAtLeast(820)
                                    val newH = (window.height + drag.y.roundToInt()).coerceAtLeast(560)
                                    window.setSize(newW, newH)
                                }
                            }
                    )
                }
            }
        }
    }

    DesktopFloatingWidgetsHost(state = state)
}

@Composable
private fun TitlebarPillButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalNotoraColors.current
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val bg by animateColorAsState(
        when {
            active -> colors.accentSoft
            hovered -> colors.cardElevated
            else -> Color.Transparent
        },
        tween(150)
    )
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, if (active) colors.accent.copy(alpha = 0.45f) else Color.Transparent, RoundedCornerShape(8.dp))
            .hoverable(inter)
            .springClickable(0.93f) { onClick() }
            .padding(horizontal = 8.5.dp, vertical = 4.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = if (active || hovered) colors.accent else colors.textMuted, modifier = Modifier.size(13.5.dp))
        Spacer(Modifier.width(4.5.dp))
        Text(label, fontSize = 11.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium, color = if (active) colors.accent else colors.textSecondary)
        if (active) {
            Spacer(Modifier.width(5.dp))
            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(colors.accent))
        }
    }
}

@Composable
private fun TitlebarIconButton(
    icon: ImageVector,
    tint: Color,
    hoverDanger: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalNotoraColors.current
    val inter = remember { MutableInteractionSource() }
    val hovered by inter.collectIsHoveredAsState()
    val bg by animateColorAsState(
        when {
            hovered && hoverDanger -> colors.danger
            hovered -> colors.cardElevated
            hoverDanger -> colors.danger.copy(alpha = 0.12f)
            else -> Color.Transparent
        },
        tween(140)
    )
    val iconColor by animateColorAsState(
        when {
            hovered && hoverDanger -> Color.White
            hoverDanger -> colors.danger
            hovered -> colors.textPrimary
            else -> tint
        },
        tween(140)
    )
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .hoverable(inter)
            .springClickable(0.88f) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(15.dp))
    }
}
