package com.notora.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notora.app.data.DayOfWeekTr
import com.notora.app.data.NotoraState
import com.notora.app.theme.LocalNotoraColors
import kotlinx.coroutines.delay
import kotlinx.datetime.isoDayNumber

private enum class FocusPreset(val label: String, val focusMin: Int, val breakMin: Int) {
    POMODORO("25 / 5", 25, 5),
    DEEP("50 / 10", 50, 10),
    SPRINT("15 / 3", 15, 3),
    MARATHON("90 / 15", 90, 15)
}

@Composable
fun FocusTimerScreen(
    state: NotoraState,
    isWide: Boolean
) {
    val colors = LocalNotoraColors.current
    val todayIso = remember { todayLocalDate().toString() }
    val last7 = remember { lastNDates(7) }

    var presetIdx by remember { mutableStateOf(0) }
    val preset = FocusPreset.entries[presetIdx]
    var isBreak by remember { mutableStateOf(false) }
    var totalSeconds by remember { mutableStateOf(preset.focusMin * 60) }
    var remainingSeconds by remember { mutableStateOf(preset.focusMin * 60) }
    var running by remember { mutableStateOf(false) }
    var sessionLabel by remember { mutableStateOf("Derin Çalışma") }
    var completedBanner by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(running, remainingSeconds) {
        if (running && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds -= 1
            if (remainingSeconds == 0) {
                running = false
                if (!isBreak) {
                    state.recordFocusSession(preset.focusMin, sessionLabel)
                    completedBanner = "${preset.focusMin} dakikalık '$sessionLabel' oturumu kaydedildi."
                    state.notifyNow("Odak Oturumu Tamamlandı", "${preset.focusMin} dk '$sessionLabel' bitti. ${preset.breakMin} dk mola zamanı.")
                    isBreak = true
                    totalSeconds = preset.breakMin * 60
                    remainingSeconds = preset.breakMin * 60
                } else {
                    completedBanner = "Mola tamamlandı. Yeni odak bloğuna hazırsın."
                    state.notifyNow("Mola Bitti", "Yeni odaklanma oturumuna hazırsın.")
                    isBreak = false
                    totalSeconds = preset.focusMin * 60
                    remainingSeconds = preset.focusMin * 60
                }
            }
        }
    }

    val progress = if (totalSeconds > 0) 1f - (remainingSeconds.toFloat() / totalSeconds.toFloat()) else 0f
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val ringColor = if (isBreak) colors.success else colors.accent

    val todayLogs = state.workspace.focusLogs.filter { it.dateIso == todayIso }
    val todayTotalMins = todayLogs.sumOf { it.durationMinutes }
    val focusBars = last7.map { d ->
        val lbl = DayOfWeekTr.fromIso(d.dayOfWeek.isoDayNumber).shortLabel
        val m = state.workspace.focusLogs.filter { it.dateIso == d.toString() }.sumOf { it.durationMinutes }
        lbl to m
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (isWide) 32.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        PageHeader(
            title = "Odak & Pomodoro",
            subtitle = "Bugün $todayTotalMins dk • Son 7 gün toplam ${focusBars.sumOf { it.second }} dk odaklandın"
        )

        if (completedBanner != null) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(colors.success.copy(alpha = 0.14f)).padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(completedBanner!!, color = colors.textPrimary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = { completedBanner = null }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
                }
            }
        }

        SegmentedTabs(
            options = FocusPreset.entries.map { it.label },
            selectedIndex = presetIdx,
            onSelect = { idx ->
                presetIdx = idx
                val p = FocusPreset.entries[idx]
                running = false
                isBreak = false
                totalSeconds = p.focusMin * 60
                remainingSeconds = p.focusMin * 60
            }
        )

        val timerCard: @Composable (Modifier) -> Unit = { mod ->
            NotoraCard(modifier = mod, contentPadding = PaddingValues(26.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StatusPill(if (isBreak) "Mola (${preset.breakMin} dk)" else "Odak (${preset.focusMin} dk)", ringColor)
                    Box(modifier = Modifier.size(216.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(colors.border, -90f, 360f, false, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
                            drawArc(ringColor, -90f, 360f * progress.coerceIn(0f, 1f), false, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round))
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}", fontSize = 44.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            Text(if (running) "Odaklanıyor..." else "Hazır", fontSize = 12.5.sp, color = colors.textMuted)
                        }
                    }
                    OutlinedTextField(
                        value = sessionLabel,
                        onValueChange = { sessionLabel = it },
                        label = { Text("Çalışma Konusu") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = { running = !running }, shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)) {
                            Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(5.dp))
                            Text(if (running) "Duraklat" else "Başlat")
                        }
                        FilledTonalButton(onClick = {
                            running = false
                            val m = if (isBreak) preset.breakMin else preset.focusMin
                            totalSeconds = m * 60
                            remainingSeconds = m * 60
                        }, shape = RoundedCornerShape(10.dp)) { Text("Sıfırla") }
                        OutlinedButton(onClick = {
                            running = false
                            isBreak = !isBreak
                            val m = if (isBreak) preset.breakMin else preset.focusMin
                            totalSeconds = m * 60
                            remainingSeconds = m * 60
                        }, shape = RoundedCornerShape(10.dp)) { Text(if (isBreak) "Odak" else "Mola") }
                    }
                    if (!isBreak) {
                        TextButton(onClick = {
                            val elapsed = ((totalSeconds - remainingSeconds) / 60).coerceAtLeast(1)
                            state.recordFocusSession(elapsed, sessionLabel)
                            completedBanner = "✓ $elapsed dk çalışma oturumu kaydedildi."
                            running = false
                            totalSeconds = preset.focusMin * 60
                            remainingSeconds = preset.focusMin * 60
                        }) { Text("Şimdi Kaydet & Bitir", fontSize = 12.sp) }
                    }
                }
            }
        }

        val statsColumn: @Composable (Modifier) -> Unit = { mod ->
            Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                NotoraCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Son 7 Gün Odak Grafiği", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(12.dp))
                    WeeklyBarChart(bars = focusBars, accent = colors.accent)
                }

                val courseNames = state.workspace.courses.map { it.name }.distinct()
                if (courseNames.isNotEmpty()) {
                    NotoraCard(modifier = Modifier.fillMaxWidth()) {
                        SectionLabel("Derslerinden Seç")
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            courseNames.forEach { cn ->
                                AssistChip(onClick = { sessionLabel = cn }, label = { Text(cn, fontSize = 12.sp) })
                            }
                        }
                    }
                }

                NotoraCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Bugünkü Kayıtlar", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        StatusPill("$todayTotalMins dk", colors.accent)
                    }
                    Spacer(Modifier.height(10.dp))
                    if (todayLogs.isEmpty()) {
                        Text("Henüz tamamlanan oturum yok.", fontSize = 12.5.sp, color = colors.textMuted)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            todayLogs.forEach { log ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(colors.cardElevated).padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("✓ ${log.label}", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                    StatusPill("${log.durationMinutes} dk", colors.accent)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isWide) {
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.fillMaxWidth()) {
                timerCard(Modifier.weight(1.15f))
                statsColumn(Modifier.weight(1f))
            }
        } else {
            timerCard(Modifier.fillMaxWidth())
            statsColumn(Modifier.fillMaxWidth())
        }
    }
}
