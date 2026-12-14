package com.notora.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.window.WindowDraggableArea
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.rememberWindowState
import com.notora.app.data.NotoraState
import com.notora.app.data.StickyNote
import com.notora.app.data.TaskPriority
import com.notora.app.theme.LocalNotoraColors
import com.notora.app.theme.NotoraTheme
import com.notora.app.ui.StickyColors
import com.notora.app.ui.springClickable
import com.notora.app.ui.todayLocalDate
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock

@Composable
fun DesktopFloatingWidgetsHost(state: NotoraState) {
    if (state.showPomodoroWidget) {
        PomodoroFloatingWidget(state = state, onClose = { state.showPomodoroWidget = false })
    }
    if (state.showStreakWidget) {
        StreakFloatingWidget(state = state, onClose = { state.showStreakWidget = false })
    }
    if (state.showTasksWidget) {
        TasksFloatingWidget(state = state, onClose = { state.showTasksWidget = false })
    }
    state.workspace.stickyNotes
        .filter { it.openAsDesktopWidget }
        .forEachIndexed { idx, sticky ->
            key(sticky.id) {
                StickyNoteFloatingWidget(
                    sticky = sticky,
                    indexOffset = idx,
                    onUpdate = { state.updateStickyNote(it) },
                    onClose = { state.toggleStickyDesktopWidget(sticky.id) }
                )
            }
        }
}

@Composable
private fun PomodoroFloatingWidget(state: NotoraState, onClose: () -> Unit) {
    val wState = rememberWindowState(size = DpSize(264.dp, 224.dp), position = WindowPosition(Alignment.BottomEnd))
    var pinned by remember { mutableStateOf(true) }
    var running by remember { mutableStateOf(false) }
    var totalSec by remember { mutableStateOf(25 * 60) }
    var remaining by remember { mutableStateOf(25 * 60) }

    LaunchedEffect(running, remaining) {
        if (running && remaining > 0) {
            delay(1000L)
            remaining -= 1
            if (remaining == 0) {
                running = false
                state.recordFocusSession(totalSec / 60, "Widget Odak")
                state.notifyNow("Odak Oturumu Bitti", "${totalSec / 60} dakikalık Pomodoro tamamlandı.")
                remaining = totalSec
            }
        }
    }

    Window(
        onCloseRequest = onClose,
        state = wState,
        title = "Notora Pomodoro",
        undecorated = true,
        transparent = true,
        resizable = false,
        alwaysOnTop = pinned
    ) {
        NotoraTheme(darkTheme = state.workspace.darkTheme) {
            val colors = LocalNotoraColors.current
            val progress by animateFloatAsState(
                targetValue = 1f - (remaining.toFloat() / totalSec.coerceAtLeast(1)),
                animationSpec = tween(400)
            )
            Surface(
                modifier = Modifier.fillMaxSize().padding(5.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.card.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(colors.accent.copy(alpha = 0.10f), Color.Transparent)
                            )
                        )
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WindowDraggableArea {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)).background(colors.accentSoft),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = colors.accent, modifier = Modifier.size(13.dp))
                                }
                                Text("Odak Sayacı", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(onClick = { pinned = !pinned }, modifier = Modifier.size(22.dp)) {
                                    Icon(Icons.Rounded.PushPin, contentDescription = "Sabitle", tint = if (pinned) colors.accent else colors.textMuted, modifier = Modifier.size(13.dp))
                                }
                                IconButton(onClick = onClose, modifier = Modifier.size(22.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = colors.textMuted, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // Animated Circular Ring Countdown
                    Box(modifier = Modifier.size(110.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                            val strokeW = 7.dp.toPx()
                            val diameter = size.minDimension - strokeW
                            val tl = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                            val arcSz = Size(diameter, diameter)
                            drawArc(
                                color = colors.border,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = tl,
                                size = arcSz,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = colors.accent,
                                startAngle = -90f,
                                sweepAngle = (progress * 360f).coerceIn(2f, 360f),
                                useCenter = false,
                                topLeft = tl,
                                size = arcSz,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                        val mins = remaining / 60
                        val secs = remaining % 60
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}",
                                fontSize = 25.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                            Text(
                                if (running) "ODAKTA" else "HAZIR",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (running) colors.accent else colors.textMuted,
                                letterSpacing = 1.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(colors.cardElevated)
                                .border(1.dp, colors.border, RoundedCornerShape(7.dp))
                                .springClickable(0.92f) {
                                    running = false
                                    totalSec = if (totalSec == 25 * 60) 50 * 60 else 25 * 60
                                    remaining = totalSec
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(if (totalSec == 25 * 60) "25 dk" else "50 dk", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(colors.accent)
                                .springClickable(0.93f) { running = !running }
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Text(if (running) "Duraklat" else "Başlat", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                        IconButton(onClick = { running = false; remaining = totalSec }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Sıfırla", tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakFloatingWidget(state: NotoraState, onClose: () -> Unit) {
    val wState = rememberWindowState(size = DpSize(296.dp, 164.dp), position = WindowPosition(Alignment.TopEnd))
    var pinned by remember { mutableStateOf(true) }
    var nowMs by remember { mutableStateOf(Clock.System.now().toEpochMilliseconds()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = Clock.System.now().toEpochMilliseconds()
            delay(1000L)
        }
    }

    Window(
        onCloseRequest = onClose,
        state = wState,
        title = "Notora Sayaç",
        undecorated = true,
        transparent = true,
        resizable = false,
        alwaysOnTop = pinned
    ) {
        NotoraTheme(darkTheme = state.workspace.darkTheme) {
            val colors = LocalNotoraColors.current
            val tracker = state.workspace.quitTrackers.firstOrNull()
            val accent = tracker?.let { Color(it.colorHex) } ?: colors.success

            Surface(
                modifier = Modifier.fillMaxSize().padding(5.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.card.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.10f), Color.Transparent)))
                        .padding(14.dp)
                ) {
                    WindowDraggableArea {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                }
                                Text(
                                    tracker?.title ?: "Aktif Sayaç Yok",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row {
                                IconButton(onClick = { pinned = !pinned }, modifier = Modifier.size(22.dp)) {
                                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = if (pinned) accent else colors.textMuted, modifier = Modifier.size(13.dp))
                                }
                                IconButton(onClick = onClose, modifier = Modifier.size(22.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                    if (tracker != null) {
                        val elapsed = ((nowMs - tracker.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
                        val d = elapsed / 86400
                        val h = (elapsed % 86400) / 3600
                        val m = (elapsed % 3600) / 60
                        val s = elapsed % 60
                        val prog = (elapsed / (tracker.goalDays.coerceAtLeast(1) * 86400f)).coerceIn(0f, 1f)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(
                                d.toString() to "GÜN",
                                h.toString().padStart(2, '0') to "SAAT",
                                m.toString().padStart(2, '0') to "DK",
                                s.toString().padStart(2, '0') to "SN"
                            ).forEach { (num, lbl) ->
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(colors.cardElevated)
                                        .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(9.dp))
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(num, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = accent)
                                    Text(lbl, fontSize = 8.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textMuted)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { prog },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                            color = accent,
                            trackColor = colors.border
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("Hedef: $d / ${tracker.goalDays} gün (%${(prog * 100).toInt()})", fontSize = 10.5.sp, color = colors.textMuted)
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Alışkanlıklar bölümünden sayaç başlat.", fontSize = 11.5.sp, color = colors.textMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TasksFloatingWidget(state: NotoraState, onClose: () -> Unit) {
    val wState = rememberWindowState(size = DpSize(308.dp, 356.dp), position = WindowPosition(Alignment.CenterEnd))
    var pinned by remember { mutableStateOf(true) }
    var quickTask by remember { mutableStateOf("") }
    val todayIso = remember { todayLocalDate().toString() }

    Window(
        onCloseRequest = onClose,
        state = wState,
        title = "Notora Görevler",
        undecorated = true,
        transparent = true,
        resizable = true,
        alwaysOnTop = pinned
    ) {
        NotoraTheme(darkTheme = state.workspace.darkTheme) {
            val colors = LocalNotoraColors.current
            val todayTodos = state.workspace.todos
                .filter { it.isToday || it.dueDateIso == todayIso }
                .sortedWith(compareBy({ it.completed }, { it.priority.sortOrder }))
            val doneCount = todayTodos.count { it.completed }
            val prog = if (todayTodos.isEmpty()) 0f else doneCount.toFloat() / todayTodos.size.toFloat()

            Surface(
                modifier = Modifier.fillMaxSize().padding(5.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.card.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, colors.border),
                shadowElevation = 12.dp
            ) {
                Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                    WindowDraggableArea {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                Box(
                                    modifier = Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(colors.success.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = colors.success, modifier = Modifier.size(14.dp))
                                }
                                Column {
                                    Text("Bugünkü Görevler", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                    Text("${todayTodos.size - doneCount} kalan • $doneCount bitti", fontSize = 10.sp, color = colors.textMuted)
                                }
                            }
                            Row {
                                IconButton(onClick = { pinned = !pinned }, modifier = Modifier.size(22.dp)) {
                                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = if (pinned) colors.accent else colors.textMuted, modifier = Modifier.size(13.dp))
                                }
                                IconButton(onClick = onClose, modifier = Modifier.size(22.dp)) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { prog },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = colors.success,
                        trackColor = colors.border
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (todayTodos.isEmpty()) {
                            Text("Bugün için görev yok. Aşağıdan hızlıca ekleyebilirsin.", fontSize = 11.5.sp, color = colors.textMuted, modifier = Modifier.padding(top = 8.dp))
                        }
                        todayTodos.forEach { t ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.cardElevated.copy(alpha = 0.5f))
                                    .clickable { state.toggleTodo(t.id) }
                                    .padding(vertical = 6.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (t.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (t.completed) colors.success else colors.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    t.title,
                                    fontSize = 12.sp,
                                    color = if (t.completed) colors.textMuted else colors.textPrimary,
                                    textDecoration = if (t.completed) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    // Inline Quick-Add Task Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(colors.cardElevated)
                            .border(1.dp, colors.border, RoundedCornerShape(9.dp))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (quickTask.isEmpty()) Text("Hızlı görev ekle...", fontSize = 11.5.sp, color = colors.textMuted)
                            BasicTextField(
                                value = quickTask,
                                onValueChange = { quickTask = it },
                                textStyle = TextStyle(fontSize = 12.sp, color = colors.textPrimary),
                                cursorBrush = SolidColor(colors.accent),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        IconButton(
                            onClick = {
                                if (quickTask.isNotBlank()) {
                                    state.addTodo(quickTask, "", "Genel", TaskPriority.MEDIUM, todayIso, true)
                                    quickTask = ""
                                }
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Rounded.AddCircle, contentDescription = "Ekle", tint = colors.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StickyNoteFloatingWidget(
    sticky: StickyNote,
    indexOffset: Int,
    onUpdate: (StickyNote) -> Unit,
    onClose: () -> Unit
) {
    val wState = rememberWindowState(
        size = DpSize(256.dp, 254.dp),
        position = WindowPosition((120 + indexOffset * 34).dp, (120 + indexOffset * 34).dp)
    )
    var pinned by remember { mutableStateOf(true) }
    val bgColor = Color(sticky.colorHex)
    val isDarkSticky = sticky.colorHex == 0xFF232630L
    val ink = if (isDarkSticky) Color(0xFFF3F4F6) else Color(0xFF1F2937)
    val inkMuted = if (isDarkSticky) Color(0xFF9CA3AF) else Color(0xFF4B5563)

    Window(
        onCloseRequest = onClose,
        state = wState,
        title = "Post-it: ${sticky.title}",
        undecorated = true,
        transparent = true,
        resizable = true,
        alwaysOnTop = pinned
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            shape = RoundedCornerShape(16.dp),
            color = bgColor,
            border = BorderStroke(1.dp, ink.copy(alpha = 0.16f)),
            shadowElevation = 12.dp
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(13.dp)) {
                WindowDraggableArea {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = sticky.title,
                            onValueChange = { onUpdate(sticky.copy(title = it)) },
                            textStyle = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = ink),
                            cursorBrush = SolidColor(ink),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { pinned = !pinned }, modifier = Modifier.size(22.dp)) {
                                Icon(Icons.Rounded.PushPin, contentDescription = null, tint = if (pinned) ink else inkMuted.copy(alpha = 0.45f), modifier = Modifier.size(13.dp))
                            }
                            IconButton(onClick = onClose, modifier = Modifier.size(22.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = inkMuted, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = ink.copy(alpha = 0.12f))
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    if (sticky.content.isEmpty()) {
                        Text("Notunu buraya yaz...", fontSize = 12.5.sp, color = inkMuted.copy(alpha = 0.6f))
                    }
                    BasicTextField(
                        value = sticky.content,
                        onValueChange = { onUpdate(sticky.copy(content = it)) },
                        textStyle = TextStyle(fontSize = 13.sp, lineHeight = 19.sp, color = ink),
                        cursorBrush = SolidColor(ink),
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    StickyColors.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(1.dp, ink.copy(alpha = if (hex == sticky.colorHex) 0.9f else 0.25f), CircleShape)
                                .clickable { onUpdate(sticky.copy(colorHex = hex)) }
                        )
                    }
                }
            }
        }
    }
}
