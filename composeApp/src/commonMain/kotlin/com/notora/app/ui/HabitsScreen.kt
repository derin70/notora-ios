package com.notora.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notora.app.data.DailyHabit
import com.notora.app.data.DayOfWeekTr
import com.notora.app.data.NotoraState
import com.notora.app.data.QuitTracker
import com.notora.app.theme.LocalNotoraColors
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import kotlinx.datetime.isoDayNumber

private val Milestones = listOf(1, 3, 7, 14, 20, 30, 60, 90)
private val GoalPresets = listOf(7, 14, 20, 30, 60, 90)

@Composable
fun HabitsScreen(
    state: NotoraState,
    isWide: Boolean
) {
    val colors = LocalNotoraColors.current
    val trackers = state.workspace.quitTrackers
    val dailyHabits = state.workspace.dailyHabits
    val last7 = remember { lastNDates(7) }

    var tabIndex by remember { mutableStateOf(0) } // 0 = Bağımlılık Sayaçları, 1 = Günlük Alışkanlıklar
    var nowMs by remember { mutableStateOf(Clock.System.now().toEpochMilliseconds()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = Clock.System.now().toEpochMilliseconds()
            delay(1000L)
        }
    }

    var showCreateQuit by remember { mutableStateOf(false) }
    var editingQuit by remember { mutableStateOf<QuitTracker?>(null) }
    var resettingQuit by remember { mutableStateOf<QuitTracker?>(null) }
    var showCreateHabit by remember { mutableStateOf(false) }

    if (showCreateQuit) {
        QuitTrackerDialog(null, { showCreateQuit = false }) { t, ic, mot, g, c, initD ->
            state.addQuitTracker(t, ic, mot, g, c, initD)
            showCreateQuit = false
        }
    }
    if (editingQuit != null) {
        val current = editingQuit!!
        QuitTrackerDialog(current, { editingQuit = null }) { t, ic, mot, g, c, _ ->
            state.updateQuitTracker(current.copy(title = t, icon = ic, motivation = mot, goalDays = g, colorHex = c))
            editingQuit = null
        }
    }
    if (resettingQuit != null) {
        val current = resettingQuit!!
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { resettingQuit = null },
            title = { Text("Sayacı Sıfırla — ${current.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Rekor süren kaydedilecek ve yeni serin hemen başlayacak.", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Tetikleyici not (opsiyonel)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = { state.resetQuitTracker(current.id, note); resettingQuit = null },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger)
                ) { Text("Sıfırla ve Yeniden Başla") }
            },
            dismissButton = { TextButton(onClick = { resettingQuit = null }) { Text("İptal") } }
        )
    }
    if (showCreateHabit) {
        DailyHabitDialog({ showCreateHabit = false }) { title, icon, color, target ->
            state.addDailyHabit(title, icon, color, target)
            showCreateHabit = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (isWide) 32.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        VisualHeroBanner(
            bannerKey = "habits",
            badge = "DİSİPLİN & ALIŞKANLIK MERKEZİ",
            title = "Bağımlılık Sayaçları & Günlük Zincir",
            subtitle = "${trackers.size} canlı bırakma sayacı • ${dailyHabits.size} günlük alışkanlık takibi",
            action = {
                Button(
                    onClick = { if (tabIndex == 0) showCreateQuit = true else showCreateHabit = true },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (tabIndex == 0) "Yeni Sayaç" else "Alışkanlık Ekle")
                }
            }
        )

        SegmentedTabs(
            options = listOf("Bağımlılık Sayaçları (${trackers.size})", "Günlük Alışkanlık Zinciri (${dailyHabits.size})"),
            selectedIndex = tabIndex,
            onSelect = { tabIndex = it }
        )

        // Contextual Habit Milestone & Daily Reminder Notification Box
        val notifCfg = state.workspace.moduleNotifications
        if (tabIndex == 0) {
            ModuleNotificationBox(
                title = "Kilometre Taşı Kutlama Bildirimleri",
                subtitle = "1. gün, 2. gün, 3. gün, 1 hafta, 1 ay ve 1 yıl tamamlandığında otomatik tebrik bildirimi al.",
                enabled = notifCfg.habitMilestonesEnabled,
                accent = colors.warning,
                pills = listOf("1. Gün", "2. Gün", "1 Hafta", "1 Ay", "1 Yıl"),
                onToggle = { en -> state.updateModuleNotifications { it.copy(habitMilestonesEnabled = en) } },
                onTestNotify = {
                    val name = trackers.firstOrNull()?.title ?: "Hedefin"
                    state.notifyNow("$name — 1. Günü Tamamladın!", "Harika bir başlangıç! 2. gün, 1 hafta ve 1 ay bildirimlerin aktif.")
                }
            )
        } else {
            ModuleNotificationBox(
                title = "Günlük Alışkanlık Hatırlatıcısı",
                subtitle = "Seçtiğin saatte günlük alışkanlık zincirini tamamlaman için bildirim gönderir.",
                enabled = notifCfg.habitDailyReminderEnabled,
                accent = colors.purple,
                selectedOption = notifCfg.habitDailyTime,
                options = listOf("19:00", "20:00", "21:00", "22:00"),
                onSelectOption = { t -> state.updateModuleNotifications { it.copy(habitDailyTime = t) } },
                onToggle = { en -> state.updateModuleNotifications { it.copy(habitDailyReminderEnabled = en) } },
                onTestNotify = { state.notifyNow("Alışkanlık Kontrolü", "Bugünkü alışkanlık zincirini işaretlemeyi unutma!") }
            )
        }

        if (tabIndex == 0) {
            if (trackers.isEmpty()) {
                EmptyStateCard("🛡️", "İlk Hedefini Başlat", "20, 30 veya 90 günlük canlı bağımlılık bırakma sayacı oluştur.", "Yeni Sayaç") { showCreateQuit = true }
            } else {
                if (isWide) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        trackers.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                                pair.forEach { q ->
                                    QuitTrackerCard(q, nowMs, Modifier.weight(1f), { editingQuit = q }, { resettingQuit = q }, { state.deleteQuitTracker(q.id) })
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        trackers.forEach { q ->
                            QuitTrackerCard(q, nowMs, Modifier.fillMaxWidth(), { editingQuit = q }, { resettingQuit = q }, { state.deleteQuitTracker(q.id) })
                        }
                    }
                }
            }
        } else {
            // DAILY POSITIVE HABITS (7-Day Interactive Chain)
            if (dailyHabits.isEmpty()) {
                EmptyStateCard("✨", "Alışkanlık Zincirini Kur", "Her gün tekrarlamak istediğin pozitif alışkanlıkları ekle.", "Alışkanlık Ekle") { showCreateHabit = true }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    dailyHabits.forEach { habit ->
                        DailyHabitRowCard(
                            habit = habit,
                            last7 = last7,
                            onToggleDate = { dateIso -> state.toggleDailyHabitDate(habit.id, dateIso) },
                            onDelete = { state.deleteDailyHabit(habit.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyHabitRowCard(
    habit: DailyHabit,
    last7: List<kotlinx.datetime.LocalDate>,
    onToggleDate: (String) -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalNotoraColors.current
    val accent = Color(habit.colorHex)
    val doneInLast7 = last7.count { habit.completedDatesIso.contains(it.toString()) }

    // Consecutive streak up to today
    var streak = 0
    for (d in last7.reversed()) {
        if (habit.completedDatesIso.contains(d.toString())) streak++ else break
    }

    NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) { Text(habit.icon, fontSize = 19.sp) }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(habit.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text("Son 7 günde $doneInLast7 / ${habit.targetPerWeek} hedef • Seri: $streak gün 🔥", fontSize = 12.sp, color = colors.textSecondary)
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = colors.textMuted, modifier = Modifier.size(17.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            last7.forEach { d ->
                val iso = d.toString()
                val checked = habit.completedDatesIso.contains(iso)
                val dow = DayOfWeekTr.fromIso(d.dayOfWeek.isoDayNumber)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (checked) accent.copy(alpha = 0.16f) else colors.cardElevated)
                        .border(1.dp, if (checked) accent else colors.border, RoundedCornerShape(10.dp))
                        .clickable { onToggleDate(iso) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(dow.shortLabel, fontSize = 10.5.sp, color = if (checked) accent else colors.textMuted)
                    Spacer(Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (checked) accent else Color.Transparent)
                            .border(1.5.dp, if (checked) accent else colors.border, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (checked) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                    Spacer(Modifier.height(3.dp))
                    Text("${d.dayOfMonth}", fontSize = 10.sp, color = colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun QuitTrackerCard(
    tracker: QuitTracker,
    nowMs: Long,
    modifier: Modifier = Modifier,
    onEdit: () -> Unit,
    onReset: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalNotoraColors.current
    val accent = Color(tracker.colorHex)

    val elapsedSec = ((nowMs - tracker.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
    val days = elapsedSec / 86400
    val hours = (elapsedSec % 86400) / 3600
    val mins = (elapsedSec % 3600) / 60
    val secs = elapsedSec % 60
    val progress = (elapsedSec / (tracker.goalDays.coerceAtLeast(1) * 86400L).toFloat()).coerceIn(0f, 1f)
    val bestSec = maxOf(tracker.bestStreakSeconds, elapsedSec)

    NotoraCard(modifier = modifier, contentPadding = PaddingValues(18.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                    Text(tracker.icon, fontSize = 20.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(tracker.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        if (days >= tracker.goalDays) "🎉 ${tracker.goalDays} günlük hedefe ulaştın!" else "Hedef: ${tracker.goalDays} gün",
                        fontSize = 12.sp,
                        color = if (days >= tracker.goalDays) colors.success else colors.textSecondary
                    )
                }
            }
            Row {
                IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.Edit, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp)) }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(16.dp)) }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            TimeUnitBox(days.toString(), "GÜN", accent, Modifier.weight(1f))
            TimeUnitBox(hours.toString().padStart(2, '0'), "SAAT", accent, Modifier.weight(1f))
            TimeUnitBox(mins.toString().padStart(2, '0'), "DK", accent, Modifier.weight(1f))
            TimeUnitBox(secs.toString().padStart(2, '0'), "SN", accent, Modifier.weight(1f))
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$days / ${tracker.goalDays} gün", fontSize = 12.sp, color = colors.textSecondary)
            Text("%${(progress * 100).toInt()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = accent)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)), color = accent, trackColor = colors.border)
        if (tracker.motivation.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text("“${tracker.motivation}”", fontSize = 12.5.sp, color = colors.textSecondary, lineHeight = 18.sp)
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Milestones.forEach { m ->
                val unlocked = days >= m
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (unlocked) accent.copy(alpha = 0.18f) else colors.cardElevated)
                        .border(1.dp, if (unlocked) accent else colors.border, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(if (unlocked) "✓ ${m}g" else "${m}g", fontSize = 11.sp, fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal, color = if (unlocked) accent else colors.textMuted)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        HorizontalDivider(color = colors.borderSubtle)
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Rekor Seri", fontSize = 10.5.sp, color = colors.textMuted)
                Text("🏆 ${formatDurationBrief(bestSec)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
            }
            OutlinedButton(onClick = onReset, shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.danger)) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("Sıfırla", fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun TimeUnitBox(value: String, unit: String, accent: Color, modifier: Modifier = Modifier) {
    val colors = LocalNotoraColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(colors.cardElevated)
            .border(1.dp, accent.copy(alpha = 0.22f), RoundedCornerShape(10.dp))
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = accent)
        Text(unit, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textMuted, letterSpacing = 0.8.sp)
    }
}

@Composable
private fun QuitTrackerDialog(
    initial: QuitTracker?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, Long, Int) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var icon by remember { mutableStateOf(initial?.icon ?: "🛡️") }
    var motivation by remember { mutableStateOf(initial?.motivation ?: "") }
    var goalDaysStr by remember { mutableStateOf((initial?.goalDays ?: 30).toString()) }
    var initialDaysStr by remember { mutableStateOf("0") }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: 0xFF10B981L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Yeni Bağımlılık Sayacı" else "Sayacı Düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Ne bırakıyorsun?") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = motivation, onValueChange = { motivation = it }, label = { Text("Motivasyon notun") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                SectionLabel("Hedef Süre")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    GoalPresets.forEach { p -> FilterChip(selected = goalDaysStr == p.toString(), onClick = { goalDaysStr = p.toString() }, label = { Text("$p Gün", fontSize = 11.5.sp) }) }
                }
                OutlinedTextField(value = goalDaysStr, onValueChange = { goalDaysStr = it.filter { c -> c.isDigit() } }, label = { Text("Özel Hedef Gün") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (initial == null) {
                    OutlinedTextField(value = initialDaysStr, onValueChange = { initialDaysStr = it.filter { c -> c.isDigit() } }, label = { Text("Kaç gündür devam ediyorsun? (0 = şimdi)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
                SectionLabel("Simge")
                EmojiPickerRow(HabitIcons, icon) { icon = it }
                SectionLabel("Renk")
                ColorPickerRow(colorHex) { colorHex = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) onSave(title, icon, motivation, goalDaysStr.toIntOrNull()?.coerceIn(1, 3650) ?: 30, colorHex, initialDaysStr.toIntOrNull()?.coerceAtLeast(0) ?: 0)
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
private fun DailyHabitDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var icon by remember { mutableStateOf("✨") }
    var colorHex by remember { mutableStateOf(0xFF6366F1L) }
    var targetStr by remember { mutableStateOf("7") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Günlük Alışkanlık") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Alışkanlık (örn. 30 dk kitap oku)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = targetStr, onValueChange = { targetStr = it.filter { c -> c.isDigit() } }, label = { Text("Haftalık Hedef Gün (1-7)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                SectionLabel("Simge")
                EmojiPickerRow(HabitIcons, icon) { icon = it }
                SectionLabel("Renk")
                ColorPickerRow(colorHex) { colorHex = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) onSave(title, icon, colorHex, targetStr.toIntOrNull()?.coerceIn(1, 7) ?: 7)
            }) { Text("Ekle") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}
