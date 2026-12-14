package com.notora.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notora.app.data.DayOfWeekTr
import com.notora.app.data.ExamEvent
import com.notora.app.data.ExamType
import com.notora.app.data.LetterGrade
import com.notora.app.data.NotoraState
import com.notora.app.data.UniversityCourse
import com.notora.app.theme.LocalNotoraColors
import kotlin.math.roundToInt

@Composable
fun UniversityScreen(
    state: NotoraState,
    isWide: Boolean
) {
    val colors = LocalNotoraColors.current
    val ws = state.workspace
    val todayDow = remember { todayDayOfWeekTr() }

    var tabIndex by remember { mutableStateOf(0) } // 0 Ders Programı, 1 Sınav & Ödev, 2 GNO Hesaplayıcı
    val visibleDays = if (ws.showWeekendInUniversity) DayOfWeekTr.entries else listOf(
        DayOfWeekTr.MONDAY, DayOfWeekTr.TUESDAY, DayOfWeekTr.WEDNESDAY, DayOfWeekTr.THURSDAY, DayOfWeekTr.FRIDAY
    )

    var selectedMobileDay by remember { mutableStateOf(if (todayDow in visibleDays) todayDow else DayOfWeekTr.MONDAY) }
    var showAddCourseForDay by remember { mutableStateOf<DayOfWeekTr?>(null) }
    var editingCourse by remember { mutableStateOf<UniversityCourse?>(null) }
    var showAddExam by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<ExamEvent?>(null) }
    var examFilter by remember { mutableStateOf<ExamType?>(null) }

    val totalCredits = ws.courses.sumOf { it.credits }
    val gpa = if (totalCredits > 0) {
        ws.courses.sumOf { it.credits * it.effectiveLetterGrade().points } / totalCredits.toDouble()
    } else 0.0
    val scoredCourses = ws.courses.mapNotNull { c -> c.computedNumericScore()?.let { c.credits to it } }
    val avg100 = if (scoredCourses.isNotEmpty()) {
        val wCredits = scoredCourses.sumOf { it.first }.coerceAtLeast(1)
        scoredCourses.sumOf { it.first * it.second } / wCredits.toDouble()
    } else null
    val gpaFormatted = ((gpa * 100.0).roundToInt() / 100.0).toString().let {
        if (it.contains(".")) {
            val parts = it.split(".")
            "${parts[0]}.${parts[1].padEnd(2, '0')}"
        } else "$it.00"
    }

    if (showAddCourseForDay != null) {
        CourseEditorDialog(null, showAddCourseForDay!!, { showAddCourseForDay = null }, {
            state.addCourse(it)
            showAddCourseForDay = null
        }, { state.newId("course") })
    }
    if (editingCourse != null) {
        CourseEditorDialog(editingCourse, editingCourse!!.day, { editingCourse = null }, {
            state.updateCourse(it)
            editingCourse = null
        }, { editingCourse!!.id })
    }
    if (showAddExam) {
        UniExamEditorDialog(null, { showAddExam = false }, {
            state.addExam(it)
            showAddExam = false
        }, { state.newId("exam") })
    }
    if (editingExam != null) {
        UniExamEditorDialog(editingExam, { editingExam = null }, {
            state.updateExam(it)
            editingExam = null
        }, { editingExam!!.id })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (isWide) 32.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        VisualHeroBanner(
            bannerKey = "university",
            badge = "AKADEMİK MERKEZ",
            title = "Üniversite Ders Programı, Sınavlar & GNO",
            subtitle = "${ws.courses.size} ders • $totalCredits kredi • Tahmini Dönem GNO: $gpaFormatted",
            action = {
                if (tabIndex == 1) {
                    Button(onClick = { showAddExam = true }, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Sınav / Ödev")
                    }
                } else {
                    Button(onClick = { showAddCourseForDay = selectedMobileDay }, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Ders Ekle")
                    }
                }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SegmentedTabs(
                options = listOf("Ders Programı", "Sınav & Ödev (${ws.exams.count { !it.completed }})", "GNO Hesaplayıcı"),
                selectedIndex = tabIndex,
                onSelect = { tabIndex = it }
            )
            if (tabIndex == 0) {
                FilterChip(
                    selected = ws.showWeekendInUniversity,
                    onClick = { state.toggleWeekendInUniversity() },
                    label = { Text("Hafta Sonu", fontSize = 12.sp) }
                )
            }
        }

        AnimatedContent(
            targetState = tabIndex,
            transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(110))) }
        ) { activeTab ->
            when (activeTab) {
                0 -> {
                // TIMETABLE
                if (isWide) {
                    val fitAllColumns = !ws.showWeekendInUniversity
                    Row(
                        modifier = if (fitAllColumns) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        visibleDays.forEach { day ->
                            val dayCourses = ws.courses.filter { it.day == day }.sortedBy { it.startTime }
                            val isToday = day == todayDow
                            val colMod = if (fitAllColumns) Modifier.weight(1f) else Modifier.width(232.dp)
                            NotoraCard(modifier = colMod, contentPadding = PaddingValues(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(day.label, style = MaterialTheme.typography.titleMedium, color = if (isToday) colors.accent else colors.textPrimary)
                                        if (isToday) StatusPill("Bugün", colors.accent)
                                    }
                                    IconButton(onClick = { showAddCourseForDay = day }, modifier = Modifier.size(26.dp)) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Ekle", tint = colors.accent, modifier = Modifier.size(17.dp))
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.borderSubtle)
                                if (dayCourses.isEmpty()) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(colors.cardElevated).clickable { showAddCourseForDay = day }.padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) { Text("+ Ders ekle", fontSize = 12.sp, color = colors.textMuted) }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        dayCourses.forEach { course ->
                                            CourseCard(
                                                course = course,
                                                onEdit = { editingCourse = course },
                                                onAdjustAbsence = { state.adjustAbsence(course.id, it) },
                                                onDelete = { state.deleteCourse(course.id) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        visibleDays.forEach { day ->
                            val cnt = ws.courses.count { it.day == day }
                            FilterChip(selected = selectedMobileDay == day, onClick = { selectedMobileDay = day }, label = { Text("${day.label} ($cnt)") })
                        }
                    }
                    val dayCourses = ws.courses.filter { it.day == selectedMobileDay }.sortedBy { it.startTime }
                    if (dayCourses.isEmpty()) {
                        EmptyStateCard("🎓", "${selectedMobileDay.label} Günü Boş", "Bu güne ders ekleyebilirsin.", "Ders Ekle") { showAddCourseForDay = selectedMobileDay }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            dayCourses.forEach { course ->
                                CourseCard(course, { editingCourse = course }, { state.adjustAbsence(course.id, it) }, { state.deleteCourse(course.id) })
                            }
                        }
                    }
                }
            }
            1 -> {
                // EXAMS & ASSIGNMENTS + Contextual Exam Reminder Box
                val notifCfg = ws.moduleNotifications
                ModuleNotificationBox(
                    title = "Sınav & Ödev Yaklaşım Bildirimi",
                    subtitle = "Yaklaşan vize, final ve ödev teslim tarihleri için günlük hatırlatma bildirimi al.",
                    enabled = notifCfg.examReminderEnabled,
                    accent = colors.accent,
                    selectedOption = notifCfg.examReminderTime,
                    options = listOf("09:00", "10:00", "19:00"),
                    onSelectOption = { t -> state.updateModuleNotifications { it.copy(examReminderTime = t) } },
                    onToggle = { en -> state.updateModuleNotifications { it.copy(examReminderEnabled = en) } }
                )
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = examFilter == null, onClick = { examFilter = null }, label = { Text("Tümü") })
                    ExamType.entries.forEach { t ->
                        FilterChip(selected = examFilter == t, onClick = { examFilter = if (examFilter == t) null else t }, label = { Text(t.label) })
                    }
                }
                val visibleExams = ws.exams
                    .filter { examFilter == null || it.type == examFilter }
                    .sortedWith(compareBy({ it.completed }, { it.dateIso }))
                if (visibleExams.isEmpty()) {
                    EmptyStateCard("🎯", "Sınav veya Ödev Yok", "Vize, final ve ödev teslim tarihlerini buradan takip et.", "Yeni Ekle") { showAddExam = true }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        visibleExams.forEach { exam ->
                            val left = daysUntilIso(exam.dateIso)
                            val countdownLabel = when {
                                exam.completed -> "Tamamlandı ✓"
                                left == null -> exam.dateIso
                                left < 0 -> "${-left} gün geçti"
                                left == 0 -> "BUGÜN"
                                left == 1 -> "YARIN"
                                else -> "$left gün kaldı"
                            }
                            val countdownColor = when {
                                exam.completed -> colors.success
                                left == null -> colors.info
                                left <= 3 -> colors.danger
                                left <= 7 -> colors.warning
                                else -> colors.info
                            }
                            NotoraCard(modifier = Modifier.fillMaxWidth(), onClick = { editingExam = exam }, contentPadding = PaddingValues(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = exam.completed, onCheckedChange = { state.toggleExamCompleted(exam.id) })
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            exam.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (exam.completed) colors.textMuted else colors.textPrimary,
                                            textDecoration = if (exam.completed) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        Text(
                                            "${exam.courseName.ifBlank { "Genel" }} • ${exam.dateIso} ${exam.time} • %${exam.weightPercent}" +
                                                if (exam.score.isNotBlank()) " • Not: ${exam.score}" else "",
                                            fontSize = 12.sp,
                                            color = colors.textSecondary
                                        )
                                        if (exam.notes.isNotBlank()) Text(exam.notes, fontSize = 11.5.sp, color = colors.textMuted)
                                        Spacer(Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(exam.type.label, colors.purple)
                                            StatusPill(countdownLabel, countdownColor)
                                        }
                                    }
                                    IconButton(onClick = { state.deleteExam(exam.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = colors.textMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                // GPA / GNO CALCULATOR (Vize %40 + Final %60 -> 4.00 Scale)
                val gpaColor = when {
                    ws.courses.isEmpty() -> colors.textSecondary
                    gpa >= 3.5 -> colors.success
                    gpa >= 2.5 -> colors.accent
                    gpa >= 2.0 -> colors.warning
                    else -> colors.danger
                }
                val honorText = when {
                    ws.courses.isEmpty() -> "Ders ekleyip Vize (%40) ve Final (%60) notlarını girerek anında hesapla"
                    gpa >= 3.5 -> "Yüksek Onur Öğrencisi Düzeyi"
                    gpa >= 3.0 -> "Onur Öğrencisi Düzeyi"
                    gpa >= 2.0 -> "Başarılı Dönem Ortalaması"
                    else -> "Kritik Ortalama — Finalde yükseltme hedefle"
                }

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(22.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                SectionLabel("Dönem GNO (Vize %40 + Final %60)")
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Text(gpaFormatted, fontSize = 40.sp, fontWeight = FontWeight.Bold, color = gpaColor)
                                    if (avg100 != null) {
                                        Text(
                                            "(${formatDecimal1(avg100)} / 100)",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.textSecondary,
                                            modifier = Modifier.padding(bottom = 7.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(honorText, fontSize = 12.5.sp, color = colors.textSecondary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                StatusPill("Vize %40 • Final %60", colors.accent)
                                Spacer(Modifier.height(6.dp))
                                Text("$totalCredits kredi • ${ws.courses.size} ders", fontSize = 12.sp, color = colors.textMuted)
                            }
                        }
                    }

                    if (ws.courses.isEmpty()) {
                        EmptyStateCard("🎓", "Henüz Ders Eklenmedi", "Derslerini ekle; Vize (%40) ve Final (%60) notlarınla GNO otomatik hesaplansın.", "İlk Dersi Ekle") {
                            showAddCourseForDay = DayOfWeekTr.MONDAY
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ws.courses.forEach { course ->
                                CourseGpaCard(
                                    course = course,
                                    onScoresChange = { mid, fin -> state.updateCourseExamScores(course.id, mid, fin) },
                                    onManualGrade = { g -> state.updateCourseGrade(course.id, g) }
                                )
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
private fun CourseGpaCard(
    course: UniversityCourse,
    onScoresChange: (String, String) -> Unit,
    onManualGrade: (LetterGrade) -> Unit
) {
    val colors = LocalNotoraColors.current
    var midText by remember(course.id) { mutableStateOf(course.midtermScore) }
    var finText by remember(course.id) { mutableStateOf(course.finalScore) }

    val numeric = course.computedNumericScore()
    val effectiveGrade = course.effectiveLetterGrade()
    val neededFinal = if (course.finalScore.isBlank()) course.neededFinalForPass(60.0) else null
    val gradeColor = when {
        effectiveGrade.points >= 3.0 -> colors.success
        effectiveGrade.points >= 2.0 -> colors.accent
        effectiveGrade.points >= 1.0 -> colors.warning
        else -> colors.danger
    }

    NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.width(4.dp).height(36.dp).clip(RoundedCornerShape(2.dp)).background(Color(course.colorHex)))
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(course.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${course.code.ifBlank { "Ders" }} • ${course.credits} Kredi • Katsayı: ${effectiveGrade.points}",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (numeric != null) {
                    StatusPill("${formatDecimal1(numeric)} puan", colors.info)
                } else if (neededFinal != null) {
                    StatusPill("Geçmek için Final ≥ $neededFinal", colors.warning)
                }
                StatusPill(effectiveGrade.code, gradeColor)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Vize (%40) + Final (%60) live score inputs
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = midText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(5)
                    midText = filtered
                    onScoresChange(filtered, finText)
                },
                label = { Text("Vize (%40)", fontSize = 12.sp) },
                placeholder = { Text("0-100", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            )
            OutlinedTextField(
                value = finText,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == '.' || it == ',' }.take(5)
                    finText = filtered
                    onScoresChange(midText, filtered)
                },
                label = { Text("Final (%60)", fontSize = 12.sp) },
                placeholder = { Text("0-100", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp)
            )
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LetterGrade.entries.forEach { g ->
                val sel = effectiveGrade == g
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (sel) colors.accent else colors.cardElevated)
                        .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(7.dp))
                        .springClickable(0.93f) {
                            midText = ""
                            finText = ""
                            onManualGrade(g)
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(g.code, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = if (sel) Color.White else colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun CourseCard(
    course: UniversityCourse,
    onEdit: () -> Unit,
    onAdjustAbsence: (Int) -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalNotoraColors.current
    val accent = Color(course.colorHex)
    val absenceWarn = course.absencesUsed >= (course.maxAbsences - 1).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(accent.copy(alpha = 0.09f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(11.dp))
            .clickable { onEdit() }
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${course.startTime} – ${course.endTime}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = accent)
            if (course.code.isNotBlank()) StatusPill(course.code, accent)
        }
        Text(course.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (course.room.isNotBlank() || course.instructor.isNotBlank()) {
            Text(
                listOfNotNull(
                    course.room.takeIf { it.isNotBlank() }?.let { "📍 $it" },
                    course.instructor.takeIf { it.isNotBlank() }?.let { "👤 $it" }
                ).joinToString(" • "),
                fontSize = 11.5.sp,
                color = colors.textSecondary,
                maxLines = 2
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    "Devamsızlık ${course.absencesUsed}/${course.maxAbsences}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (absenceWarn) colors.danger else colors.textSecondary
                )
                IconButton(onClick = { onAdjustAbsence(-1) }, modifier = Modifier.size(22.dp)) {
                    Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.textSecondary)
                }
                IconButton(onClick = { onAdjustAbsence(1) }, modifier = Modifier.size(22.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.textSecondary)
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(22.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(14.dp), tint = colors.textMuted)
            }
        }
    }
}

@Composable
private fun CourseEditorDialog(
    initial: UniversityCourse?,
    defaultDay: DayOfWeekTr,
    onDismiss: () -> Unit,
    onSave: (UniversityCourse) -> Unit,
    idGenerator: () -> String
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var code by remember { mutableStateOf(initial?.code ?: "") }
    var day by remember { mutableStateOf(initial?.day ?: defaultDay) }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "09:00") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "11:50") }
    var room by remember { mutableStateOf(initial?.room ?: "") }
    var instructor by remember { mutableStateOf(initial?.instructor ?: "") }
    var creditsStr by remember { mutableStateOf((initial?.credits ?: 3).toString()) }
    var maxAbsStr by remember { mutableStateOf((initial?.maxAbsences ?: 4).toString()) }
    var colorHex by remember { mutableStateOf(initial?.colorHex ?: 0xFF6366F1L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Yeni Ders" else "Dersi Düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Ders Adı") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Ders Kodu") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                SectionLabel("Gün")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    DayOfWeekTr.entries.forEach { d ->
                        FilterChip(selected = day == d, onClick = { day = d }, label = { Text(d.shortLabel) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Başlangıç") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("Bitiş") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = room, onValueChange = { room = it }, label = { Text("Derslik / Amfi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = instructor, onValueChange = { instructor = it }, label = { Text("Öğretim Üyesi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = creditsStr, onValueChange = { creditsStr = it.filter { c -> c.isDigit() } }, label = { Text("Kredi") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = maxAbsStr, onValueChange = { maxAbsStr = it.filter { c -> c.isDigit() } }, label = { Text("Devamsızlık Hakkı") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                SectionLabel("Renk")
                ColorPickerRow(colorHex) { colorHex = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) {
                    onSave(
                        UniversityCourse(
                            id = initial?.id ?: idGenerator(),
                            name = name.trim(),
                            code = code.trim(),
                            day = day,
                            startTime = startTime.trim().ifBlank { "09:00" },
                            endTime = endTime.trim().ifBlank { "10:50" },
                            room = room.trim(),
                            instructor = instructor.trim(),
                            credits = creditsStr.toIntOrNull()?.coerceIn(0, 15) ?: 3,
                            colorHex = colorHex,
                            absencesUsed = initial?.absencesUsed ?: 0,
                            maxAbsences = maxAbsStr.toIntOrNull()?.coerceIn(1, 30) ?: 4,
                            midtermScore = initial?.midtermScore ?: "",
                            finalScore = initial?.finalScore ?: "",
                            expectedGrade = initial?.expectedGrade ?: LetterGrade.CC
                        )
                    )
                }
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
private fun UniExamEditorDialog(
    initial: ExamEvent?,
    onDismiss: () -> Unit,
    onSave: (ExamEvent) -> Unit,
    idGenerator: () -> String
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var courseName by remember { mutableStateOf(initial?.courseName ?: "") }
    var type by remember { mutableStateOf(initial?.type ?: ExamType.MIDTERM) }
    var dateIso by remember { mutableStateOf(initial?.dateIso ?: todayLocalDate().toString()) }
    var time by remember { mutableStateOf(initial?.time ?: "10:00") }
    var weightStr by remember { mutableStateOf((initial?.weightPercent ?: 30).toString()) }
    var score by remember { mutableStateOf(initial?.score ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Sınav / Ödev Ekle" else "Düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Başlık") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = courseName, onValueChange = { courseName = it }, label = { Text("Ders Kodu / Adı") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                SectionLabel("Tür")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ExamType.entries.forEach { t -> FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label, fontSize = 11.5.sp) }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Tarih (YYYY-AA-GG)") }, singleLine = true, modifier = Modifier.weight(1.3f))
                    OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Saat") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = weightStr, onValueChange = { weightStr = it.filter { c -> c.isDigit() } }, label = { Text("Ağırlık (%)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = score, onValueChange = { score = it }, label = { Text("Alınan Not") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Konular / Notlar") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) {
                    onSave(
                        ExamEvent(
                            id = initial?.id ?: idGenerator(),
                            title = title.trim(),
                            courseName = courseName.trim(),
                            type = type,
                            dateIso = dateIso.trim().ifBlank { todayLocalDate().toString() },
                            time = time.trim().ifBlank { "10:00" },
                            weightPercent = weightStr.toIntOrNull()?.coerceIn(0, 100) ?: 30,
                            score = score.trim(),
                            completed = initial?.completed ?: false,
                            notes = notes.trim()
                        )
                    )
                }
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}
