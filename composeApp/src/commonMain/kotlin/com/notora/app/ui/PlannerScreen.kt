package com.notora.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notora.app.data.DayOfWeekTr
import com.notora.app.data.NotoraState
import com.notora.app.data.StudyBlock
import com.notora.app.data.StudyMode
import com.notora.app.theme.LocalNotoraColors
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

@Composable
fun PlannerScreen(
    state: NotoraState,
    isWide: Boolean
) {
    val colors = LocalNotoraColors.current
    val ws = state.workspace
    val today = remember { todayLocalDate() }

    var tabIndex by remember { mutableStateOf(0) } // 0 = Günlük, 1 = Haftalık
    var selectedDate by remember { mutableStateOf(today) }
    var selectedModeFilter by remember { mutableStateOf<StudyMode?>(null) }
    var showAddDialogForDate by remember { mutableStateOf<String?>(null) }
    var editingBlock by remember { mutableStateOf<StudyBlock?>(null) }

    val selectedIso = selectedDate.toString()
    val dayBlocks = ws.studyBlocks
        .filter { it.dateIso == selectedIso }
        .filter { selectedModeFilter == null || it.mode == selectedModeFilter }
        .sortedBy { it.startTime }

    val totalMins = dayBlocks.sumOf { calculateMinutesBetween(it.startTime, it.endTime) }
    val doneMins = dayBlocks.filter { it.completed }.sumOf { calculateMinutesBetween(it.startTime, it.endTime) }

    val mondayOfWeek = selectedDate.minus(DatePeriod(days = selectedDate.dayOfWeek.isoDayNumber - 1))
    val weekDates = (0..6).map { mondayOfWeek.plus(DatePeriod(days = it)) }

    if (showAddDialogForDate != null) {
        StudyBlockDialog(null, showAddDialogForDate!!, { showAddDialogForDate = null }, {
            state.addStudyBlock(it)
            showAddDialogForDate = null
        }, { state.newId("sb") })
    }

    if (editingBlock != null) {
        StudyBlockDialog(editingBlock, editingBlock!!.dateIso, { editingBlock = null }, {
            state.updateStudyBlock(it)
            editingBlock = null
        }, { editingBlock!!.id })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (isWide) 32.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        PageHeader(
            title = "Günlük & Haftalık Planlayıcı",
            subtitle = "Farklı çalışma modlarına göre zaman blokları oluştur ve haftanı yönet",
            action = {
                Button(onClick = { showAddDialogForDate = selectedIso }, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Blok Ekle")
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SegmentedTabs(
                options = listOf("Günlük Program", "Haftalık Plan"),
                selectedIndex = tabIndex,
                onSelect = { tabIndex = it }
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilledTonalIconButton(
                    onClick = { selectedDate = selectedDate.minus(DatePeriod(days = if (tabIndex == 0) 1 else 7)) },
                    modifier = Modifier.size(34.dp)
                ) { Icon(Icons.Rounded.ChevronLeft, contentDescription = "Önceki") }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(colors.card)
                        .border(1.dp, colors.border, RoundedCornerShape(9.dp))
                        .clickable { selectedDate = today }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (tabIndex == 0) formatTurkishDate(selectedDate)
                        else "${formatShortTurkishDate(weekDates.first())} – ${formatShortTurkishDate(weekDates.last())}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.textPrimary
                    )
                }

                FilledTonalIconButton(
                    onClick = { selectedDate = selectedDate.plus(DatePeriod(days = if (tabIndex == 0) 1 else 7)) },
                    modifier = Modifier.size(34.dp)
                ) { Icon(Icons.Rounded.ChevronRight, contentDescription = "Sonraki") }
            }
        }

        if (tabIndex == 0) {
            // Day Strip
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                weekDates.forEach { d ->
                    val isSel = d == selectedDate
                    val isToday = d == today
                    val cnt = ws.studyBlocks.count { it.dateIso == d.toString() }
                    val dow = DayOfWeekTr.fromIso(d.dayOfWeek.isoDayNumber)
                    Column(
                        modifier = Modifier
                            .width(74.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) colors.accentSoft else colors.card)
                            .border(1.dp, if (isSel) colors.accent else if (isToday) colors.warning else colors.border, RoundedCornerShape(12.dp))
                            .clickable { selectedDate = d }
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(dow.shortLabel, fontSize = 11.sp, color = if (isSel) colors.accent else colors.textMuted)
                        Text("${d.dayOfMonth}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                        Text("$cnt blok", fontSize = 10.sp, color = colors.textSecondary)
                    }
                }
            }

            // Progress + Study Mode Filter
            NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Günlük Çalışma İlerlemesi", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("${doneMins / 60} sa ${doneMins % 60} dk / ${totalMins / 60} sa ${totalMins % 60} dk planlandı", fontSize = 12.sp, color = colors.textSecondary)
                    }
                    StatusPill("%${if (totalMins > 0) doneMins * 100 / totalMins else 0}", colors.accent)
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { if (totalMins > 0) (doneMins.toFloat() / totalMins).coerceIn(0f, 1f) else 0f },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                    color = colors.accent,
                    trackColor = colors.border
                )
                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudyMode.entries.forEach { m ->
                        val active = selectedModeFilter == m
                        val mc = studyModeColor(m)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) mc.copy(alpha = 0.18f) else colors.cardElevated)
                                .border(1.dp, if (active) mc else colors.border, RoundedCornerShape(8.dp))
                                .clickable { selectedModeFilter = if (active) null else m }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("${m.emoji} ${m.label}", fontSize = 11.5.sp, color = if (active) mc else colors.textSecondary)
                        }
                    }
                }
            }

            if (dayBlocks.isEmpty()) {
                EmptyStateCard("🗓️", "Bu Gün Boş", "Saatlik çalışma blokları ekleyerek gününü yapılandır.", "Blok Ekle") { showAddDialogForDate = selectedIso }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    dayBlocks.forEach { block ->
                        val mColor = studyModeColor(block.mode)
                        val mins = calculateMinutesBetween(block.startTime, block.endTime)
                        NotoraCard(modifier = Modifier.fillMaxWidth(), onClick = { editingBlock = block }, contentPadding = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.width(64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(block.startTime, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = colors.textPrimary)
                                    Text(block.endTime, fontSize = 11.5.sp, color = colors.textMuted)
                                    if (mins > 0) Text("${mins}dk", fontSize = 10.5.sp, color = mColor, fontWeight = FontWeight.SemiBold)
                                }
                                Box(modifier = Modifier.width(3.5.dp).height(46.dp).clip(RoundedCornerShape(2.dp)).background(mColor))
                                Spacer(Modifier.width(12.dp))
                                Checkbox(checked = block.completed, onCheckedChange = { state.toggleStudyBlock(block.id) })
                                Spacer(Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${block.mode.emoji} ${block.title}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (block.completed) colors.textMuted else colors.textPrimary,
                                        textDecoration = if (block.completed) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    if (block.notes.isNotBlank()) Text(block.notes, fontSize = 12.sp, color = colors.textSecondary, maxLines = 2)
                                    Spacer(Modifier.height(5.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusPill(block.mode.label, mColor)
                                        if (block.subject.isNotBlank()) StatusPill(block.subject, colors.textMuted)
                                    }
                                }
                                IconButton(onClick = { state.deleteStudyBlock(block.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = colors.textMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // WEEKLY OVERVIEW
            val columnsContent: @Composable (LocalDate, Modifier) -> Unit = { d, mod ->
                val iso = d.toString()
                val blocksForDay = ws.studyBlocks.filter { it.dateIso == iso }.sortedBy { it.startTime }
                val todosForDay = ws.todos.filter { it.dueDateIso == iso }
                val dow = DayOfWeekTr.fromIso(d.dayOfWeek.isoDayNumber)
                val isToday = d == today

                NotoraCard(modifier = mod, contentPadding = PaddingValues(13.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.clickable { selectedDate = d; tabIndex = 0 }) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(dow.label, style = MaterialTheme.typography.titleMedium, color = if (isToday) colors.accent else colors.textPrimary)
                                if (isToday) StatusPill("Bugün", colors.accent)
                            }
                            Text(formatShortTurkishDate(d), fontSize = 11.sp, color = colors.textMuted)
                        }
                        IconButton(onClick = { showAddDialogForDate = iso }, modifier = Modifier.size(26.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = "Ekle", tint = colors.accent, modifier = Modifier.size(17.dp))
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.borderSubtle)
                    if (blocksForDay.isEmpty() && todosForDay.isEmpty()) {
                        Text("Plan yok", fontSize = 11.5.sp, color = colors.textMuted, modifier = Modifier.padding(vertical = 6.dp))
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            blocksForDay.forEach { b ->
                                val c = studyModeColor(b.mode)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(c.copy(alpha = 0.12f))
                                        .clickable { state.toggleStudyBlock(b.id) }
                                        .padding(8.dp)
                                ) {
                                    Text("${b.startTime}–${b.endTime}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = c)
                                    Text(
                                        "${b.mode.emoji} ${b.title}",
                                        fontSize = 12.sp,
                                        color = if (b.completed) colors.textMuted else colors.textPrimary,
                                        textDecoration = if (b.completed) TextDecoration.LineThrough else TextDecoration.None,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            todosForDay.forEach { t ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(colors.cardElevated)
                                        .clickable { state.toggleTodo(t.id) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (t.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (t.completed) colors.success else priorityColor(t.priority),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(t.title, fontSize = 11.5.sp, color = if (t.completed) colors.textMuted else colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            if (isWide) {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    weekDates.forEach { d -> columnsContent(d, Modifier.width(235.dp)) }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    weekDates.forEach { d -> columnsContent(d, Modifier.fillMaxWidth()) }
                }
            }
        }
    }
}

@Composable
private fun StudyBlockDialog(
    initial: StudyBlock?,
    defaultDateIso: String,
    onDismiss: () -> Unit,
    onSave: (StudyBlock) -> Unit,
    idGenerator: () -> String
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var subject by remember { mutableStateOf(initial?.subject ?: "") }
    var dateIso by remember { mutableStateOf(initial?.dateIso ?: defaultDateIso) }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "09:00") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "10:30") }
    var mode by remember { mutableStateOf(initial?.mode ?: StudyMode.DEEP_WORK) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Çalışma Bloğu Ekle" else "Çalışma Bloğunu Düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Çalışma Konusu") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Ders / Etiket") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Tarih (YYYY-AA-GG)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Başlangıç") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("Bitiş") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                SectionLabel("Çalışma Modu")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    StudyMode.entries.forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text("${m.emoji} ${m.label}", fontSize = 11.5.sp) })
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Not (opsiyonel)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSave(
                        StudyBlock(
                            id = initial?.id ?: idGenerator(),
                            dateIso = dateIso.trim().ifBlank { defaultDateIso },
                            startTime = startTime.trim().ifBlank { "09:00" },
                            endTime = endTime.trim().ifBlank { "10:00" },
                            title = title.trim(),
                            subject = subject.trim(),
                            mode = mode,
                            notes = notes.trim(),
                            completed = initial?.completed ?: false
                        )
                    )
                }
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}
