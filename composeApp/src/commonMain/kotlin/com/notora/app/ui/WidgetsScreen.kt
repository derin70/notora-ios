package com.notora.app.ui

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notora.app.data.NotoraState
import com.notora.app.data.StickyNote
import com.notora.app.data.TaskPriority
import com.notora.app.theme.LocalNotoraColors
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock

@Composable
fun WidgetsScreen(
    state: NotoraState,
    isWide: Boolean,
    isDesktop: Boolean
) {
    val colors = LocalNotoraColors.current
    val stickies = state.workspace.stickyNotes
    val todayIso = remember { todayLocalDate().toString() }

    // Live ticker for interactive visual widgets
    var nowMs by remember { mutableStateOf(Clock.System.now().toEpochMilliseconds()) }
    var miniRunning by remember { mutableStateOf(false) }
    var miniTotalSec by remember { mutableStateOf(25 * 60) }
    var miniSec by remember { mutableStateOf(25 * 60) }
    var quickTask by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = Clock.System.now().toEpochMilliseconds()
            delay(1000L)
        }
    }
    LaunchedEffect(miniRunning, miniSec) {
        if (miniRunning && miniSec > 0) {
            delay(1000L)
            miniSec -= 1
            if (miniSec == 0) {
                miniRunning = false
                state.recordFocusSession(miniTotalSec / 60, "Widget Odak")
                state.notifyNow("Odak Oturumu Bitti", "${miniTotalSec / 60} dakikalık Pomodoro tamamlandı.")
                miniSec = miniTotalSec
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (isWide) 32.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        VisualHeroBanner(
            bannerKey = "tpl_project",
            badge = if (isDesktop) "POST-IT & MASAÜSTÜ WİDGET MERKEZİ" else "POST-IT & TABLET MİNİ ARAÇLAR",
            title = "Görsel Widget'lar & Yapışkan Notlar",
            subtitle = if (isDesktop) "Dairesel Pomodoro sayacını, canlı dijital serini, hızlı görev listeni ve Post-it notlarını doğrudan Windows masaüstünde yüzen pencereler olarak kullan."
            else "Honor Pad X9 ve Android cihazlarda dairesel Pomodoro, dijital seri sayacı, hızlı görev ekleme, su takibi ve renkli Post-it panon tek ekranda.",
            action = {
                Button(
                    onClick = {
                        state.addStickyNote("Yeni Post-it", "", StickyColors[stickies.size % StickyColors.size], openWidget = isDesktop)
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Post-it Ekle")
                }
            }
        )

        if (isDesktop) {
            SectionLabel("Masaüstü Yüzen Mini Widget'lar (Always-On-Top)")
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                WidgetToggleTile(Icons.Rounded.Timer, "Dairesel Pomodoro", "25/50 dk animasyonlu halka", state.showPomodoroWidget, colors.accent, Modifier.weight(1f)) {
                    state.showPomodoroWidget = !state.showPomodoroWidget
                }
                WidgetToggleTile(Icons.Rounded.Shield, "Dijital Bağımlılık Sayacı", "Gün • Saat • Dk • Sn kutuları", state.showStreakWidget, colors.warning, Modifier.weight(1f)) {
                    state.showStreakWidget = !state.showStreakWidget
                }
                WidgetToggleTile(Icons.Rounded.TaskAlt, "Bugünkü Görevler", "Hızlı ekleme + işaretleme", state.showTasksWidget, colors.success, Modifier.weight(1f)) {
                    state.showTasksWidget = !state.showTasksWidget
                }
            }
        }

        // Rich Visual Interactive Mini Widgets Deck (Available on BOTH Honor Pad X9/Android & Desktop!)
        SectionLabel(if (isDesktop) "Canlı Kontrol Paneli Önizleme" else "Etkileşimli Mini Widget'lar")

        val miniPomodoroCard: @Composable (Modifier) -> Unit = { mod ->
            val m = miniSec / 60
            val s = miniSec % 60
            val progress by animateFloatAsState(
                targetValue = 1f - (miniSec.toFloat() / miniTotalSec.coerceAtLeast(1)),
                animationSpec = tween(400)
            )
            NotoraCard(modifier = mod, contentPadding = PaddingValues(16.dp), borderColor = colors.accent.copy(alpha = 0.28f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(colors.accentSoft), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        }
                        Text("Mini Pomodoro", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    StatusPill(if (miniRunning) "Odakta" else "${miniTotalSec / 60} dk", colors.accent)
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                            val sw = 6.dp.toPx()
                            val dia = size.minDimension - sw
                            val tl = Offset((size.width - dia) / 2f, (size.height - dia) / 2f)
                            drawArc(colors.border, -90f, 360f, false, tl, Size(dia, dia), style = Stroke(sw, cap = StrokeCap.Round))
                            drawArc(colors.accent, -90f, (progress * 360f).coerceIn(3f, 360f), false, tl, Size(dia, dia), style = Stroke(sw, cap = StrokeCap.Round))
                        }
                        Text("${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                        Button(onClick = { miniRunning = !miniRunning }, shape = RoundedCornerShape(9.dp), modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 6.dp)) {
                            Icon(if (miniRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (miniRunning) "Duraklat" else "Başlat", fontSize = 12.sp)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    miniRunning = false
                                    miniTotalSec = if (miniTotalSec == 25 * 60) 50 * 60 else 25 * 60
                                    miniSec = miniTotalSec
                                },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) { Text(if (miniTotalSec == 25 * 60) "50 dk" else "25 dk", fontSize = 11.sp) }
                            FilledTonalIconButton(onClick = { miniRunning = false; miniSec = miniTotalSec }, modifier = Modifier.size(34.dp)) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Sıfırla", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        val miniStreakCard: @Composable (Modifier) -> Unit = { mod ->
            val top = state.workspace.quitTrackers.firstOrNull()
            val accent = top?.let { Color(it.colorHex) } ?: colors.warning
            NotoraCard(modifier = mod, contentPadding = PaddingValues(16.dp), borderColor = accent.copy(alpha = 0.28f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(accent.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        }
                        Text("Canlı Seri Sayacı", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    if (top != null) StatusPill("${top.goalDays}g hedef", accent)
                }
                Spacer(Modifier.height(12.dp))
                if (top == null) {
                    Text("Henüz aktif bağımlılık bırakma sayacı yok. Alışkanlıklar bölümünden ekleyebilirsin.", fontSize = 12.sp, color = colors.textMuted)
                } else {
                    val el = ((nowMs - top.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
                    val d = el / 86400; val h = (el % 86400) / 3600; val mi = (el % 3600) / 60; val se = el % 60
                    val prog = (el / (top.goalDays.coerceAtLeast(1) * 86400f)).coerceIn(0f, 1f)
                    Text(top.title, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            d.toString() to "GÜN",
                            h.toString().padStart(2, '0') to "SAAT",
                            mi.toString().padStart(2, '0') to "DK",
                            se.toString().padStart(2, '0') to "SN"
                        ).forEach { (num, lbl) ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(colors.cardElevated)
                                    .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(9.dp))
                                    .padding(vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(num, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = accent)
                                Text(lbl, fontSize = 8.5.sp, color = colors.textMuted, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { prog },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color = accent,
                        trackColor = colors.cardElevated
                    )
                }
            }
        }

        val miniTasksCard: @Composable (Modifier) -> Unit = { mod ->
            val todayList = state.workspace.todos.filter { it.isToday || it.dueDateIso == todayIso }.take(4)
            NotoraCard(modifier = mod, contentPadding = PaddingValues(16.dp), borderColor = colors.success.copy(alpha = 0.28f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(colors.success.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = colors.success, modifier = Modifier.size(16.dp))
                        }
                        Text("Bugünkü Görevler", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    StatusPill("${todayList.count { !it.completed }} kalan", colors.success)
                }
                Spacer(Modifier.height(10.dp))
                if (todayList.isEmpty()) {
                    Text("Bugün için görev yok — aşağıdan anında ekle.", fontSize = 12.sp, color = colors.textMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        todayList.forEach { t ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).springClickable(0.97f) { state.toggleTodo(t.id) }.padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(if (t.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, contentDescription = null, tint = if (t.completed) colors.success else colors.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(t.title, fontSize = 12.5.sp, color = if (t.completed) colors.textMuted else colors.textPrimary, textDecoration = if (t.completed) TextDecoration.LineThrough else TextDecoration.None, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.cardElevated)
                        .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                        .padding(horizontal = 9.dp, vertical = 5.dp),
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

        val miniHydrationCard: @Composable (Modifier) -> Unit = { mod ->
            val fp = state.workspace.fitnessProfile
            val waterMl = if (fp.waterDateIso == todayIso) fp.todayWaterMl else 0
            val goalMl = fp.dailyWaterGoalMl.coerceAtLeast(1000)
            val waterProg = (waterMl.toFloat() / goalMl.toFloat()).coerceIn(0f, 1f)
            val todayFocusMin = state.workspace.focusLogs.filter { it.dateIso == todayIso }.sumOf { it.durationMinutes }

            NotoraCard(modifier = mod, contentPadding = PaddingValues(16.dp), borderColor = colors.info.copy(alpha = 0.28f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(colors.info.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = colors.info, modifier = Modifier.size(16.dp))
                        }
                        Text("Su & Odak Özeti", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    StatusPill("$todayFocusMin dk odak", colors.purple)
                }
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Text("$waterMl ml", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = colors.info)
                    Text("Hedef: $goalMl ml", fontSize = 11.5.sp, color = colors.textMuted)
                }
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { waterProg },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                    color = colors.info,
                    trackColor = colors.cardElevated
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { state.adjustTodayWater(250) }, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 5.dp)) {
                        Text("+250 ml", fontSize = 11.5.sp)
                    }
                    OutlinedButton(onClick = { state.adjustTodayWater(500) }, shape = RoundedCornerShape(8.dp), modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 5.dp)) {
                        Text("+500 ml", fontSize = 11.5.sp)
                    }
                }
            }
        }

        if (isWide) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                miniPomodoroCard(Modifier.weight(1f))
                miniStreakCard(Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                miniTasksCard(Modifier.weight(1f))
                miniHydrationCard(Modifier.weight(1f))
            }
        } else {
            miniPomodoroCard(Modifier.fillMaxWidth())
            miniStreakCard(Modifier.fillMaxWidth())
            miniTasksCard(Modifier.fillMaxWidth())
            miniHydrationCard(Modifier.fillMaxWidth())
        }

        // Sticky Notes / Post-it Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Post-it Panosu (${stickies.size})")
            Text(
                if (isDesktop) "Her Post-it'i 'Masaüstüne Çıkar' ile bağımsız pencere yapabilirsin" else "Anında düzenle ve kaydet",
                fontSize = 11.5.sp,
                color = colors.textMuted
            )
        }

        if (stickies.isEmpty()) {
            EmptyStateCard(
                icon = Icons.AutoMirrored.Rounded.StickyNote2,
                title = "Henüz Post-it Yok",
                subtitle = "Hızlı hatırlatmalar ve notlar için renkli Post-it ekle.",
                buttonLabel = "İlk Post-it'i Ekle"
            ) {
                state.addStickyNote("Hızlı Not", "", 0xFFFEF08A, openWidget = isDesktop)
            }
        } else {
            val cols = if (isWide) 3 else 1
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                stickies.chunked(cols).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                        rowItems.forEach { sticky ->
                            StickyBoardCard(
                                sticky = sticky,
                                isDesktop = isDesktop,
                                onUpdate = { state.updateStickyNote(it) },
                                onToggleDesktop = { state.toggleStickyDesktopWidget(sticky.id) },
                                onDelete = { state.deleteStickyNote(sticky.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetToggleTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit
) {
    val colors = LocalNotoraColors.current
    NotoraCard(
        modifier = modifier,
        onClick = onToggle,
        borderColor = if (active) accent else colors.border,
        contentPadding = PaddingValues(15.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.08f)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Switch(checked = active, onCheckedChange = { onToggle() })
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        Text(subtitle, fontSize = 11.5.sp, color = colors.textMuted)
    }
}

@Composable
private fun StickyBoardCard(
    sticky: StickyNote,
    isDesktop: Boolean,
    onUpdate: (StickyNote) -> Unit,
    onToggleDesktop: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = Color(sticky.colorHex)
    val isDarkSticky = sticky.colorHex == 0xFF232630L
    val ink = if (isDarkSticky) Color(0xFFF3F4F6) else Color(0xFF1F2937)
    val inkMuted = if (isDarkSticky) Color(0xFF9CA3AF) else Color(0xFF4B5563)

    Surface(
        modifier = modifier.height(220.dp),
        shape = RoundedCornerShape(15.dp),
        color = bgColor,
        border = BorderStroke(1.dp, ink.copy(alpha = 0.14f))
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = sticky.title,
                    onValueChange = { onUpdate(sticky.copy(title = it)) },
                    textStyle = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = ink),
                    cursorBrush = SolidColor(ink),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Sil", tint = inkMuted, modifier = Modifier.size(15.dp))
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 7.dp), color = ink.copy(alpha = 0.12f))
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (sticky.content.isEmpty()) Text("Buraya yaz...", fontSize = 12.5.sp, color = inkMuted.copy(alpha = 0.6f))
                BasicTextField(
                    value = sticky.content,
                    onValueChange = { onUpdate(sticky.copy(content = it)) },
                    textStyle = TextStyle(fontSize = 13.sp, lineHeight = 19.sp, color = ink),
                    cursorBrush = SolidColor(ink),
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    StickyColors.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(1.dp, ink.copy(alpha = if (hex == sticky.colorHex) 0.9f else 0.25f), CircleShape)
                                .clickable { onUpdate(sticky.copy(colorHex = hex)) }
                        )
                    }
                }
                if (isDesktop) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(ink.copy(alpha = if (sticky.openAsDesktopWidget) 0.18f else 0.08f))
                            .springClickable(0.94f) { onToggleDesktop() }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = ink, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (sticky.openAsDesktopWidget) "Masaüstünde" else "Masaüstüne Çıkar", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = ink)
                    }
                }
            }
        }
    }
}
