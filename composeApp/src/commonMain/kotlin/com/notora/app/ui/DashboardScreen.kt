package com.notora.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notora.app.NavSection
import com.notora.app.data.DayOfWeekTr
import com.notora.app.data.MoodLevel
import com.notora.app.data.NotoraState
import com.notora.app.data.TaskPriority
import com.notora.app.theme.LocalNotoraColors
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import kotlinx.datetime.isoDayNumber
import org.jetbrains.compose.resources.painterResource

@Composable
fun DashboardScreen(
    state: NotoraState,
    isWide: Boolean,
    onNavigate: (NavSection) -> Unit,
    onOpenCommandPalette: () -> Unit
) {
    val colors = LocalNotoraColors.current
    val ws = state.workspace
    val today = remember { todayLocalDate() }
    val todayIso = today.toString()
    val todayDow = remember { todayDayOfWeekTr() }
    val last7 = remember { lastNDates(7) }

    var nowMs by remember { mutableStateOf(Clock.System.now().toEpochMilliseconds()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = Clock.System.now().toEpochMilliseconds()
            delay(1000L)
        }
    }

    val todayTodos = ws.todos
        .filter { it.isToday || it.dueDateIso == todayIso }
        .sortedWith(compareBy({ it.completed }, { it.priority.sortOrder }))
    val completedTodayTodos = todayTodos.count { it.completed }
    val todayStudy = ws.studyBlocks.filter { it.dateIso == todayIso }.sortedBy { it.startTime }
    val todayCourses = ws.courses.filter { it.day == todayDow }.sortedBy { it.startTime }
    val upcomingExams = ws.exams.filter { !it.completed }.sortedBy { it.dateIso }.take(3)
    val todayFocusMins = ws.focusLogs.filter { it.dateIso == todayIso }.sumOf { it.durationMinutes }
    val habitsDoneToday = ws.dailyHabits.count { it.completedDatesIso.contains(todayIso) }
    val todayCheckIn = ws.checkIns.firstOrNull { it.dateIso == todayIso }

    var selectedMood by remember(todayCheckIn) { mutableStateOf(todayCheckIn?.mood ?: MoodLevel.GOOD) }
    var moodNote by remember(todayCheckIn) { mutableStateOf(todayCheckIn?.note ?: "") }
    var checkInSavedFeedback by remember { mutableStateOf(false) }

    val focusBars = last7.map { d ->
        val lbl = DayOfWeekTr.fromIso(d.dayOfWeek.isoDayNumber).shortLabel
        val mins = ws.focusLogs.filter { it.dateIso == d.toString() }.sumOf { it.durationMinutes }
        lbl to mins
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (isWide) 32.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Cinematic Hero Cover Banner
        val greetingTitle = if (ws.userName.isBlank() || ws.userName.trim().equals("Hoş Geldin", ignoreCase = true)) {
            "Hoş Geldin"
        } else {
            "Merhaba, ${ws.userName}"
        }
        Box(modifier = Modifier.animateEnter(0)) {
            VisualHeroBanner(
                bannerKey = "workspace",
                badge = formatTurkishDate(today).uppercase(),
                title = greetingTitle,
                subtitle = "Bugün ${todayTodos.count { !it.completed }} görev, ${todayCourses.size} ders ve ${todayFocusMins} dk odak kaydın var.",
                height = if (isWide) 150.dp else 138.dp,
                action = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isWide) {
                            FilledTonalButton(
                                onClick = onOpenCommandPalette,
                                shape = RoundedCornerShape(11.dp),
                                contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp)
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Hızlı Ara", fontSize = 12.sp)
                            }
                        }
                        Button(
                            onClick = { onNavigate(NavSection.FOCUS) },
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 9.5.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Odaklan", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            )
        }

        // 2. Quick-Action Command Dock (Craft / Things 3 style 1-tap workflows)
        val quickActions = listOf(
            Triple("Yeni Not", "Şablonla yaz veya çiz", Icons.AutoMirrored.Rounded.NoteAdd) to (colors.accent to {
                onNavigate(NavSection.NOTES)
            }),
            Triple("PDF & E-Kitap", "${ws.pdfDocuments.size} kayıtlı belge", Icons.AutoMirrored.Rounded.MenuBook) to (colors.info to {
                onNavigate(NavSection.PDF_STUDIO)
            }),
            Triple("Planlayıcı", "${todayStudy.size} zaman bloğu", Icons.Rounded.CalendarMonth) to (colors.purple to {
                onNavigate(NavSection.PLANNER)
            }),
            Triple("Widget & Post-it", "${ws.stickyNotes.size} yapışkan not", Icons.Rounded.DashboardCustomize) to (colors.warning to {
                onNavigate(NavSection.WIDGETS)
            })
        )

        Box(modifier = Modifier.animateEnter(1)) {
            if (isWide) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    quickActions.forEach { (meta, actionPair) ->
                        QuickActionCard(
                            title = meta.first,
                            subtitle = meta.second,
                            icon = meta.third,
                            accent = actionPair.first,
                            modifier = Modifier.weight(1f),
                            onClick = actionPair.second
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    quickActions.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { (meta, actionPair) ->
                                QuickActionCard(
                                    title = meta.first,
                                    subtitle = meta.second,
                                    icon = meta.third,
                                    accent = actionPair.first,
                                    modifier = Modifier.weight(1f),
                                    onClick = actionPair.second
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Linear / Craft KPI Metric Strip
        Box(modifier = Modifier.animateEnter(2)) {
            if (isWide) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                    MetricTile(
                        title = "Bugünkü Görevler",
                        value = "$completedTodayTodos / ${todayTodos.size}",
                        subtitle = if (todayTodos.isEmpty()) "Görev ekle" else "%${(completedTodayTodos * 100 / todayTodos.size.coerceAtLeast(1))} tamamlandı",
                        icon = Icons.Rounded.TaskAlt,
                        accent = colors.success,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(NavSection.TASKS) }
                    )
                    MetricTile(
                        title = "Günlük Alışkanlık",
                        value = "$habitsDoneToday / ${ws.dailyHabits.size}",
                        subtitle = "Bugün işaretlenen",
                        icon = Icons.Rounded.AutoAwesome,
                        accent = colors.purple,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(NavSection.HABITS) }
                    )
                    MetricTile(
                        title = "Bağımlılık Sayaçları",
                        value = "${ws.quitTrackers.size} aktif",
                        subtitle = ws.quitTrackers.maxByOrNull { nowMs - it.startedAtEpochMs }?.let {
                            val d = ((nowMs - it.startedAtEpochMs) / 86_400_000L).coerceAtLeast(0L)
                            "En uzun seri: $d gün"
                        } ?: "Sayaç başlat",
                        icon = Icons.Rounded.Shield,
                        accent = colors.warning,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(NavSection.HABITS) }
                    )
                    MetricTile(
                        title = "Bugünkü Odak",
                        value = "${todayFocusMins} dk",
                        subtitle = "${todayCourses.size} ders (${todayDow.shortLabel})",
                        icon = Icons.Rounded.Timer,
                        accent = colors.accent,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(NavSection.FOCUS) }
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("Görevler", "$completedTodayTodos/${todayTodos.size}", "Bugün", Icons.Rounded.TaskAlt, colors.success, Modifier.weight(1f)) { onNavigate(NavSection.TASKS) }
                        MetricTile("Alışkanlık", "$habitsDoneToday/${ws.dailyHabits.size}", "Zincir", Icons.Rounded.AutoAwesome, colors.purple, Modifier.weight(1f)) { onNavigate(NavSection.HABITS) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile("Sayaçlar", "${ws.quitTrackers.size}", "Aktif seri", Icons.Rounded.Shield, colors.warning, Modifier.weight(1f)) { onNavigate(NavSection.HABITS) }
                        MetricTile("Odak", "${todayFocusMins}dk", "${todayCourses.size} ders", Icons.Rounded.Timer, colors.accent, Modifier.weight(1f)) { onNavigate(NavSection.FOCUS) }
                    }
                }
            }
        }

        // 4. Quick 1-Tap Daily Habits Chain
        if (ws.dailyHabits.isNotEmpty()) {
            NotoraCard(modifier = Modifier.fillMaxWidth().animateEnter(3), contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("Bugünkü Alışkanlık Zinciri")
                    Text(
                        "Tümünü Yönet →",
                        fontSize = 11.5.sp,
                        color = colors.accent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { onNavigate(NavSection.HABITS) }
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ws.dailyHabits.forEach { habit ->
                        val done = habit.completedDatesIso.contains(todayIso)
                        val c = Color(habit.colorHex)
                        val bg by animateColorAsState(if (done) c.copy(alpha = 0.16f) else colors.cardElevated, tween(180))
                        val bdr by animateColorAsState(if (done) c else colors.border, tween(180))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(11.dp))
                                .background(bg)
                                .border(1.dp, bdr, RoundedCornerShape(11.dp))
                                .springClickable(0.94f) { state.toggleDailyHabitDate(habit.id, todayIso) }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(if (done) c else Color.Transparent)
                                    .border(1.5.dp, if (done) c else colors.textMuted, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (done) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(habit.title, fontSize = 12.5.sp, fontWeight = if (done) FontWeight.SemiBold else FontWeight.Medium, color = if (done) colors.textPrimary else colors.textSecondary)
                        }
                    }
                }
            }
        }

        // 5. Main 2-Column Bento Workspace Grid
        if (isWide) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.fillMaxWidth().animateEnter(4)) {
                Column(modifier = Modifier.weight(1.22f), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    DashboardTodayTodosCard(todayTodos, todayIso, state, onNavigate)
                    DashboardStudyBlocksCard(todayStudy, state, onNavigate)
                    DashboardFocusAnalyticsCard(focusBars, onNavigate)
                    DashboardRecentNotesCard(ws.notes.take(4), state, onNavigate)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    DashboardQuitTrackersCard(ws.quitTrackers.take(3), nowMs, onNavigate)
                    DashboardTodayCoursesCard(todayDow.label, todayCourses, onNavigate)
                    DashboardExamsCard(upcomingExams, onNavigate)
                    DashboardCheckInCard(
                        selectedMood = selectedMood,
                        note = moodNote,
                        savedFeedback = checkInSavedFeedback,
                        onMoodChange = { selectedMood = it; checkInSavedFeedback = false },
                        onNoteChange = { moodNote = it; checkInSavedFeedback = false },
                        onSave = {
                            state.saveDailyCheckIn(selectedMood, moodNote)
                            checkInSavedFeedback = true
                        }
                    )
                }
            }
        } else {
            DashboardTodayTodosCard(todayTodos, todayIso, state, onNavigate)
            DashboardQuitTrackersCard(ws.quitTrackers.take(3), nowMs, onNavigate)
            DashboardTodayCoursesCard(todayDow.label, todayCourses, onNavigate)
            DashboardStudyBlocksCard(todayStudy, state, onNavigate)
            DashboardFocusAnalyticsCard(focusBars, onNavigate)
            DashboardExamsCard(upcomingExams, onNavigate)
            DashboardCheckInCard(
                selectedMood = selectedMood,
                note = moodNote,
                savedFeedback = checkInSavedFeedback,
                onMoodChange = { selectedMood = it; checkInSavedFeedback = false },
                onNoteChange = { moodNote = it; checkInSavedFeedback = false },
                onSave = {
                    state.saveDailyCheckIn(selectedMood, moodNote)
                    checkInSavedFeedback = true
                }
            )
            DashboardRecentNotesCard(ws.notes.take(4), state, onNavigate)
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalNotoraColors.current
    NotoraCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.22f), accent.copy(alpha = 0.08f))))
                    .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, fontSize = 11.sp, color = colors.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Rounded.ArrowForwardIos, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(12.dp))
        }
    }
}

@Composable
private fun DashboardFocusAnalyticsCard(
    bars: List<Pair<String, Int>>,
    onNavigate: (NavSection) -> Unit
) {
    val colors = LocalNotoraColors.current
    val totalWeekMins = bars.sumOf { it.second }
    NotoraCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Son 7 Gün Odak Analitiği", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text("Toplam ${totalWeekMins / 60} sa ${totalWeekMins % 60} dk odaklanma", fontSize = 12.sp, color = colors.textMuted)
            }
            Text(
                "Zamanlayıcı →",
                fontSize = 12.sp,
                color = colors.accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onNavigate(NavSection.FOCUS) }
            )
        }
        Spacer(Modifier.height(14.dp))
        WeeklyBarChart(bars = bars, accent = colors.accent)
    }
}

@Composable
private fun DashboardTodayTodosCard(
    todos: List<com.notora.app.data.TodoItem>,
    todayIso: String,
    state: NotoraState,
    onNavigate: (NavSection) -> Unit
) {
    val colors = LocalNotoraColors.current
    var quickTitle by remember { mutableStateOf("") }

    NotoraCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Bugün Ne Yapılacak?", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                if (todos.isNotEmpty()) StatusPill("${todos.count { !it.completed }} kalan", colors.accent)
            }
            Text("Tümü →", fontSize = 12.sp, color = colors.accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onNavigate(NavSection.TASKS) })
        }
        Spacer(Modifier.height(10.dp))
        if (todos.isEmpty()) {
            Text("Bugün için görev yok. Aşağıdan anında yeni görev ekleyebilirsin.", color = colors.textMuted, style = MaterialTheme.typography.bodyMedium)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                todos.take(6).forEach { todo ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.cardElevated.copy(alpha = 0.45f))
                            .springClickable(0.98f) { state.toggleTodo(todo.id) }
                            .padding(vertical = 8.dp, horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(19.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (todo.completed) colors.success else Color.Transparent)
                                .border(1.5.dp, if (todo.completed) colors.success else priorityColor(todo.priority), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (todo.completed) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = todo.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (todo.completed) colors.textMuted else colors.textPrimary,
                                textDecoration = if (todo.completed) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subInfo = if (todo.subtasks.isNotEmpty()) {
                                "${todo.listName} • ${todo.subtasks.count { it.done }}/${todo.subtasks.size} alt görev"
                            } else todo.listName
                            Text(subInfo, fontSize = 11.sp, color = colors.textMuted)
                        }
                        StatusPill(todo.priority.shortLabel, priorityColor(todo.priority))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        // Things 3 style inline quick-add input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(colors.cardElevated)
                .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, tint = colors.accent, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (quickTitle.isEmpty()) Text("Bugüne hızlı görev ekle...", fontSize = 12.5.sp, color = colors.textMuted)
                BasicTextField(
                    value = quickTitle,
                    onValueChange = { quickTitle = it },
                    textStyle = TextStyle(fontSize = 13.sp, color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (quickTitle.isNotBlank()) {
                FilledTonalButton(
                    onClick = {
                        state.addTodo(quickTitle, "", "Genel", TaskPriority.MEDIUM, todayIso, true)
                        quickTitle = ""
                    },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(28.dp)
                ) { Text("Ekle", fontSize = 11.sp) }
            }
        }
    }
}

@Composable
private fun DashboardQuitTrackersCard(
    trackers: List<com.notora.app.data.QuitTracker>,
    nowMs: Long,
    onNavigate: (NavSection) -> Unit
) {
    val colors = LocalNotoraColors.current
    NotoraCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Bağımlılık Sayaçları", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text("Yönet →", fontSize = 12.sp, color = colors.accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onNavigate(NavSection.HABITS) })
        }
        Spacer(Modifier.height(10.dp))
        if (trackers.isEmpty()) {
            Text("Henüz aktif bir sayaç yok.", color = colors.textMuted, style = MaterialTheme.typography.bodyMedium)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                trackers.forEach { q ->
                    val elapsedSec = ((nowMs - q.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
                    val days = elapsedSec / 86400
                    val hours = (elapsedSec % 86400) / 3600
                    val mins = (elapsedSec % 3600) / 60
                    val secs = elapsedSec % 60
                    val goalSec = (q.goalDays.coerceAtLeast(1) * 86400L).toFloat()
                    val progress = (elapsedSec / goalSec).coerceIn(0f, 1f)
                    val accent = Color(q.colorHex)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.cardElevated)
                            .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                            .springClickable(0.98f) { onNavigate(NavSection.HABITS) }
                            .padding(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                                }
                                Spacer(Modifier.width(9.dp))
                                Text(q.title, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            StatusPill("${days}/${q.goalDays}g", accent)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${days}g  ${hours.toString().padStart(2, '0')}s  ${mins.toString().padStart(2, '0')}dk  ${secs.toString().padStart(2, '0')}sn",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Spacer(Modifier.height(7.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                            color = accent,
                            trackColor = colors.border
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardTodayCoursesCard(
    dayLabel: String,
    courses: List<com.notora.app.data.UniversityCourse>,
    onNavigate: (NavSection) -> Unit
) {
    val colors = LocalNotoraColors.current
    NotoraCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Bugünkü Dersler ($dayLabel)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text("Program →", fontSize = 12.sp, color = colors.accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onNavigate(NavSection.UNIVERSITY) })
        }
        Spacer(Modifier.height(10.dp))
        if (courses.isEmpty()) {
            Text("Bugün kayıtlı üniversite dersi yok.", color = colors.textMuted, style = MaterialTheme.typography.bodyMedium)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                courses.forEach { c ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.cardElevated)
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(3.5.dp).height(34.dp).clip(RoundedCornerShape(2.dp)).background(Color(c.colorHex)))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${c.startTime} - ${c.endTime}" + if (c.room.isNotBlank()) " • ${c.room}" else "", fontSize = 11.5.sp, color = colors.textSecondary)
                        }
                        if (c.code.isNotBlank()) StatusPill(c.code, Color(c.colorHex))
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardStudyBlocksCard(
    blocks: List<com.notora.app.data.StudyBlock>,
    state: NotoraState,
    onNavigate: (NavSection) -> Unit
) {
    val colors = LocalNotoraColors.current
    NotoraCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Bugünkü Çalışma Blokları", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text("Planlayıcı →", fontSize = 12.sp, color = colors.accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onNavigate(NavSection.PLANNER) })
        }
        Spacer(Modifier.height(10.dp))
        if (blocks.isEmpty()) {
            Text("Bugün için zaman bloğu planlanmamış.", color = colors.textMuted, style = MaterialTheme.typography.bodyMedium)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                blocks.forEach { b ->
                    val modeColor = studyModeColor(b.mode)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.cardElevated)
                            .springClickable(0.98f) { state.toggleStudyBlock(b.id) }
                            .padding(11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(modeColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(studyModeIcon(b.mode), contentDescription = null, tint = modeColor, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                b.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (b.completed) colors.textMuted else colors.textPrimary,
                                textDecoration = if (b.completed) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("${b.startTime} - ${b.endTime} • ${b.mode.label}", fontSize = 11.5.sp, color = colors.textMuted)
                        }
                        Icon(
                            if (b.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (b.completed) colors.success else colors.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardExamsCard(
    exams: List<com.notora.app.data.ExamEvent>,
    onNavigate: (NavSection) -> Unit
) {
    val colors = LocalNotoraColors.current
    NotoraCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Yaklaşan Sınav & Ödevler", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text("Tümü →", fontSize = 12.sp, color = colors.accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onNavigate(NavSection.UNIVERSITY) })
        }
        Spacer(Modifier.height(10.dp))
        if (exams.isEmpty()) {
            Text("Yaklaşan sınav veya ödev yok.", color = colors.textMuted, style = MaterialTheme.typography.bodyMedium)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                exams.forEach { e ->
                    val left = daysUntilIso(e.dateIso)
                    val badgeText = when {
                        left == null -> e.dateIso
                        left < 0 -> "Geçti"
                        left == 0 -> "Bugün"
                        left == 1 -> "Yarın"
                        else -> "$left gün"
                    }
                    val badgeColor = when {
                        left == null -> colors.info
                        left <= 3 -> colors.danger
                        left <= 7 -> colors.warning
                        else -> colors.info
                    }
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(e.title, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${e.courseName} • ${e.type.label}", fontSize = 11.5.sp, color = colors.textMuted)
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusPill(badgeText, badgeColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardRecentNotesCard(
    notes: List<com.notora.app.data.NotePage>,
    state: NotoraState,
    onNavigate: (NavSection) -> Unit
) {
    val colors = LocalNotoraColors.current
    NotoraCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Son Notlar", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text("Çalışma Alanı →", fontSize = 12.sp, color = colors.accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.clickable { onNavigate(NavSection.NOTES) })
        }
        Spacer(Modifier.height(10.dp))
        if (notes.isEmpty()) {
            Text("Henüz oluşturulmuş bir not sayfası yok.", color = colors.textMuted, style = MaterialTheme.typography.bodyMedium)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                notes.forEach { n ->
                    val thumbRes = bannerResourceForKey(n.coverImageKey)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.cardElevated.copy(alpha = 0.45f))
                            .springClickable(0.98f) {
                                state.selectedNoteId = n.id
                                onNavigate(NavSection.NOTES)
                            }
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(Color(n.coverColorHex).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (thumbRes != null) {
                                Image(painter = painterResource(thumbRes), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            } else {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = Color(n.coverColorHex), modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(n.title, style = MaterialTheme.typography.labelLarge, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${n.category} • ${n.blocks.size} blok", fontSize = 11.sp, color = colors.textMuted)
                        }
                        if (n.isFavorite) Icon(Icons.Rounded.Star, contentDescription = null, tint = colors.warning, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardCheckInCard(
    selectedMood: MoodLevel,
    note: String,
    savedFeedback: Boolean,
    onMoodChange: (MoodLevel) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit
) {
    val colors = LocalNotoraColors.current
    NotoraCard(modifier = Modifier.fillMaxWidth()) {
        Text("Günlük Yansıma", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            MoodLevel.entries.forEach { mood ->
                val isSel = mood == selectedMood
                val bg by animateColorAsState(if (isSel) colors.accentSoft else colors.cardElevated, tween(170))
                val bdr by animateColorAsState(if (isSel) colors.accent else Color.Transparent, tween(170))
                val tint by animateColorAsState(if (isSel) colors.accent else colors.textSecondary, tween(170))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .border(1.dp, bdr, RoundedCornerShape(10.dp))
                        .springClickable(0.93f) { onMoodChange(mood) }
                        .padding(vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(moodIcon(mood), contentDescription = mood.label, tint = tint, modifier = Modifier.size(19.dp))
                    Text(mood.label, fontSize = 9.5.sp, fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium, color = tint, maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = note,
            onValueChange = onNoteChange,
            placeholder = { Text("Bugünün ana niyeti veya kısa notun...", fontSize = 12.5.sp) },
            modifier = Modifier.fillMaxWidth(),
            maxLines = 2,
            shape = RoundedCornerShape(11.dp)
        )
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            if (savedFeedback) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.success, modifier = Modifier.size(15.dp))
                    Text("Kaydedildi", color = colors.success, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            } else Spacer(Modifier.width(1.dp))
            FilledTonalButton(onClick = onSave, shape = RoundedCornerShape(9.dp)) {
                Text("Kaydet", fontSize = 12.sp)
            }
        }
    }
}
