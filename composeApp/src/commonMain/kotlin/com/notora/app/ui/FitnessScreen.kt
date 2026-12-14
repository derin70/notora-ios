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
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notora.app.data.ActivityLevel
import com.notora.app.data.CalorieGoal
import com.notora.app.data.NotoraState
import com.notora.app.data.WorkoutExercise
import com.notora.app.theme.LocalNotoraColors
import kotlin.math.log10
import kotlin.math.roundToInt

@Composable
fun FitnessScreen(
    state: NotoraState,
    isWide: Boolean
) {
    val colors = LocalNotoraColors.current
    val ws = state.workspace
    val p = ws.fitnessProfile
    val todayIso = remember { todayLocalDate().toString() }

    var tabIndex by remember { mutableStateOf(0) } // 0 Analiz & Kalori, 1 Antrenman, 2 Su & Kilo
    var showAddWorkout by remember { mutableStateOf(false) }

    // Local editable string states (stable while user types decimals like "76.5")
    var ageStr by remember { mutableStateOf(p.age.toString()) }
    var heightStr by remember { mutableStateOf(formatDecimal1(p.heightCm)) }
    var weightStr by remember { mutableStateOf(formatDecimal1(p.weightKg)) }
    var waistStr by remember { mutableStateOf(formatDecimal1(p.waistCm)) }
    var neckStr by remember { mutableStateOf(formatDecimal1(p.neckCm)) }
    var hipStr by remember { mutableStateOf(formatDecimal1(p.hipCm)) }

    // Scientific Calculations (US Navy Body Fat + Mifflin-St Jeor BMR/TDEE)
    val heightM = (p.heightCm / 100.0).coerceAtLeast(0.5)
    val bmi = p.weightKg / (heightM * heightM)

    val bodyFatPct = run {
        val raw = if (p.isMale) {
            val diff = (p.waistCm - p.neckCm).coerceAtLeast(1.0)
            495.0 / (1.0324 - 0.19077 * log10(diff) + 0.15456 * log10(p.heightCm.coerceAtLeast(100.0))) - 450.0
        } else {
            val diff = (p.waistCm + p.hipCm - p.neckCm).coerceAtLeast(1.0)
            495.0 / (1.29579 - 0.35004 * log10(diff) + 0.22100 * log10(p.heightCm.coerceAtLeast(100.0))) - 450.0
        }
        raw.coerceIn(4.0, 55.0)
    }

    val bodyFatLabel = if (p.isMale) {
        when {
            bodyFatPct < 10 -> "Yarışma / Çok Düşük"
            bodyFatPct < 15 -> "Atletik"
            bodyFatPct < 20 -> "Fit & Sağlıklı"
            bodyFatPct < 25 -> "Ortalama"
            else -> "Yüksek"
        }
    } else {
        when {
            bodyFatPct < 17 -> "Atletik"
            bodyFatPct < 24 -> "Fit & Sağlıklı"
            bodyFatPct < 31 -> "Ortalama"
            else -> "Yüksek"
        }
    }

    val fatMassKg = p.weightKg * (bodyFatPct / 100.0)
    val leanMassKg = (p.weightKg - fatMassKg).coerceAtLeast(20.0)

    val bmr = if (p.isMale) {
        (10.0 * p.weightKg) + (6.25 * p.heightCm) - (5.0 * p.age) + 5.0
    } else {
        (10.0 * p.weightKg) + (6.25 * p.heightCm) - (5.0 * p.age) - 161.0
    }.coerceAtLeast(1000.0)

    val tdee = bmr * p.activityLevel.multiplier
    val targetCalories = (tdee + p.calorieGoal.deltaKcal).coerceAtLeast(1200.0).roundToInt()
    val weeklyChangeKg = (p.calorieGoal.deltaKcal * 7.0) / 7700.0

    // Macros (Protein 2g/kg, Fat 0.8g/kg, Carbs remainder)
    val proteinG = (p.weightKg * 2.0).roundToInt()
    val fatG = (p.weightKg * 0.85).roundToInt()
    val carbsG = (((targetCalories - (proteinG * 4) - (fatG * 9)).coerceAtLeast(120)) / 4.0).roundToInt()

    val todayWaterMl = if (p.waterDateIso == todayIso) p.todayWaterMl else 0

    if (showAddWorkout) {
        WorkoutEditorDialog(
            onDismiss = { showAddWorkout = false },
            onSave = { ex -> state.addWorkout(ex); showAddWorkout = false },
            idGenerator = { state.newId("w") }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(if (isWide) 32.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        VisualHeroBanner(
            bannerKey = "fitness",
            badge = "SPOR & SAĞLIK MERKEZİ",
            title = "Vücut Analizi, Kalori & Antrenman",
            subtitle = "Yağ oranı %${formatDecimal1(bodyFatPct)} ($bodyFatLabel) • Hedef: $targetCalories kcal/gün • Su: ${todayWaterMl}/${p.dailyWaterGoalMl} ml",
            action = {
                if (tabIndex == 1) {
                    Button(onClick = { showAddWorkout = true }, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Hareket Ekle")
                    }
                }
            }
        )

        SegmentedTabs(
            options = listOf("Yağ Oranı & Kalori Açığı", "Antrenman (${ws.workouts.size})", "Su & Kilo Takibi"),
            selectedIndex = tabIndex,
            onSelect = { tabIndex = it }
        )

        when (tabIndex) {
            0 -> {
                // Top 4 Health Metrics
                if (isWide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricTile("Vücut Yağ Oranı", "%${formatDecimal1(bodyFatPct)}", "$bodyFatLabel • Kas: ${formatDecimal1(leanMassKg)} kg", Icons.Rounded.MonitorHeart, colors.success, Modifier.weight(1f))
                        MetricTile("Günlük Harcama (TDEE)", "${tdee.roundToInt()} kcal", "Bazal (BMR): ${bmr.roundToInt()} kcal", Icons.Rounded.LocalFireDepartment, colors.warning, Modifier.weight(1f))
                        MetricTile("Hedef Kalori", "$targetCalories kcal", "${if (p.calorieGoal.deltaKcal > 0) "+" else ""}${p.calorieGoal.deltaKcal} kcal/gün", Icons.Rounded.TrackChanges, colors.accent, Modifier.weight(1f))
                        MetricTile("Vücut Kitle (BMI)", formatDecimal1(bmi), "Haftalık: ${if (weeklyChangeKg > 0) "+" else ""}${formatDecimal1(weeklyChangeKg)} kg", Icons.Rounded.Speed, colors.info, Modifier.weight(1f))
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile("Yağ Oranı", "%${formatDecimal1(bodyFatPct)}", bodyFatLabel, Icons.Rounded.MonitorHeart, colors.success, Modifier.weight(1f))
                            MetricTile("Hedef Kalori", "$targetCalories", "TDEE ${tdee.roundToInt()}", Icons.Rounded.TrackChanges, colors.accent, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile("Kas Kütlesi", "${formatDecimal1(leanMassKg)} kg", "BMI ${formatDecimal1(bmi)}", Icons.Rounded.FitnessCenter, colors.info, Modifier.weight(1f))
                            MetricTile("Haftalık Değişim", "${if (weeklyChangeKg > 0) "+" else ""}${formatDecimal1(weeklyChangeKg)} kg", p.calorieGoal.label.take(18), Icons.AutoMirrored.Rounded.TrendingDown, colors.warning, Modifier.weight(1f))
                        }
                    }
                }

                // Measurements Form + Macro Breakdown
                val measurementsCard: @Composable (Modifier) -> Unit = { mod ->
                    NotoraCard(modifier = mod) {
                        SectionLabel("Vücut Ölçülerin (US Navy Formülü)")
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = p.isMale, onClick = { state.updateFitnessProfile(p.copy(isMale = true)) }, label = { Text("Erkek") })
                            FilterChip(selected = !p.isMale, onClick = { state.updateFitnessProfile(p.copy(isMale = false)) }, label = { Text("Kadın") })
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = ageStr, onValueChange = { ageStr = it; it.toIntOrNull()?.let { v -> state.updateFitnessProfile(p.copy(age = v.coerceIn(12, 99))) } }, label = { Text("Yaş") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = heightStr, onValueChange = { heightStr = it; it.replace(',', '.').toDoubleOrNull()?.let { v -> state.updateFitnessProfile(p.copy(heightCm = v.coerceIn(120.0, 230.0))) } }, label = { Text("Boy (cm)") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = weightStr, onValueChange = { weightStr = it; it.replace(',', '.').toDoubleOrNull()?.let { v -> state.updateFitnessProfile(p.copy(weightKg = v.coerceIn(35.0, 220.0))) } }, label = { Text("Kilo (kg)") }, singleLine = true, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = waistStr, onValueChange = { waistStr = it; it.replace(',', '.').toDoubleOrNull()?.let { v -> state.updateFitnessProfile(p.copy(waistCm = v.coerceIn(50.0, 170.0))) } }, label = { Text("Bel (cm)") }, singleLine = true, modifier = Modifier.weight(1f))
                            OutlinedTextField(value = neckStr, onValueChange = { neckStr = it; it.replace(',', '.').toDoubleOrNull()?.let { v -> state.updateFitnessProfile(p.copy(neckCm = v.coerceIn(25.0, 65.0))) } }, label = { Text("Boyun (cm)") }, singleLine = true, modifier = Modifier.weight(1f))
                            if (!p.isMale) {
                                OutlinedTextField(value = hipStr, onValueChange = { hipStr = it; it.replace(',', '.').toDoubleOrNull()?.let { v -> state.updateFitnessProfile(p.copy(hipCm = v.coerceIn(60.0, 170.0))) } }, label = { Text("Kalça (cm)") }, singleLine = true, modifier = Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        SectionLabel("Aktivite Seviyesi")
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ActivityLevel.entries.forEach { lvl ->
                                FilterChip(
                                    selected = p.activityLevel == lvl,
                                    onClick = { state.updateFitnessProfile(p.copy(activityLevel = lvl)) },
                                    label = { Text(lvl.label, fontSize = 11.5.sp) }
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        SectionLabel("Kalori Açığı / Hedef Modu")
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CalorieGoal.entries.forEach { g ->
                                FilterChip(
                                    selected = p.calorieGoal == g,
                                    onClick = { state.updateFitnessProfile(p.copy(calorieGoal = g)) },
                                    label = { Text(g.label, fontSize = 11.5.sp) }
                                )
                            }
                        }
                    }
                }

                val macrosCard: @Composable (Modifier) -> Unit = { mod ->
                    NotoraCard(modifier = mod) {
                        SectionLabel("Günlük Makro Hedefleri")
                        Spacer(Modifier.height(14.dp))
                        val totalMacroKcal = (proteinG * 4 + carbsG * 4 + fatG * 9).coerceAtLeast(1)
                        MacroBar("Protein (Kas Koruma)", "${proteinG}g", "${proteinG * 4} kcal", (proteinG * 4f) / totalMacroKcal, colors.success)
                        Spacer(Modifier.height(12.dp))
                        MacroBar("Karbonhidrat (Enerji)", "${carbsG}g", "${carbsG * 4} kcal", (carbsG * 4f) / totalMacroKcal, colors.info)
                        Spacer(Modifier.height(12.dp))
                        MacroBar("Sağlıklı Yağlar", "${fatG}g", "${fatG * 9} kcal", (fatG * 9f) / totalMacroKcal, colors.warning)
                        Spacer(Modifier.height(18.dp))
                        HorizontalDivider(color = colors.borderSubtle)
                        Spacer(Modifier.height(14.dp))
                        SectionLabel("Vücut Kompozisyonu Özeti")
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Yağsız Kütle (Kas/Kemik)", fontSize = 12.5.sp, color = colors.textSecondary)
                            Text("${formatDecimal1(leanMassKg)} kg", fontWeight = FontWeight.Bold, color = colors.success)
                        }
                        Spacer(Modifier.height(5.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Tahmini Yağ Kütlesi", fontSize = 12.5.sp, color = colors.textSecondary)
                            Text("${formatDecimal1(fatMassKg)} kg (%${formatDecimal1(bodyFatPct)})", fontWeight = FontWeight.Bold, color = colors.warning)
                        }
                        Spacer(Modifier.height(5.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("1 Aylık Tahmini Değişim", fontSize = 12.5.sp, color = colors.textSecondary)
                            val monthly = weeklyChangeKg * 4.3
                            Text("${if (monthly > 0) "+" else ""}${formatDecimal1(monthly)} kg", fontWeight = FontWeight.Bold, color = colors.accent)
                        }
                    }
                }

                if (isWide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                        measurementsCard(Modifier.weight(1.25f))
                        macrosCard(Modifier.weight(1f))
                    }
                } else {
                    measurementsCard(Modifier.fillMaxWidth())
                    macrosCard(Modifier.fillMaxWidth())
                }
            }

            1 -> {
                // WORKOUT SPLIT
                val groups = ws.workouts.groupBy { it.splitDay }
                if (groups.isEmpty()) {
                    EmptyStateCard("🏋️", "Antrenman Programı Boş", "Push, Pull, Legs veya Kardiyo hareketlerini ekle.", "Hareket Ekle") { showAddWorkout = true }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        groups.forEach { (splitName, exercises) ->
                            NotoraCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(splitName, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    StatusPill("${exercises.count { it.completed }}/${exercises.size} tamamlandı", colors.success)
                                }
                                Spacer(Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    exercises.forEach { ex ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(9.dp))
                                                .background(colors.cardElevated)
                                                .clickable { state.toggleWorkout(ex.id) }
                                                .padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(checked = ex.completed, onCheckedChange = { state.toggleWorkout(ex.id) }, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    ex.name,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (ex.completed) colors.textMuted else colors.textPrimary,
                                                    textDecoration = if (ex.completed) TextDecoration.LineThrough else TextDecoration.None
                                                )
                                                Text(
                                                    "${ex.sets} set × ${ex.reps}" + if (ex.weightKg.isNotBlank() && ex.weightKg != "0") " • ${ex.weightKg} kg" else "",
                                                    fontSize = 11.5.sp,
                                                    color = colors.textSecondary
                                                )
                                            }
                                            IconButton(onClick = { state.deleteWorkout(ex.id) }, modifier = Modifier.size(26.dp)) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // WATER & WEIGHT TRACKER
                var newWeightInput by remember(p.weightKg) { mutableStateOf(formatDecimal1(p.weightKg)) }
                val waterProgress = (todayWaterMl.toFloat() / p.dailyWaterGoalMl.coerceAtLeast(500)).coerceIn(0f, 1f)

                NotoraCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.WaterDrop, contentDescription = null, tint = colors.info, modifier = Modifier.size(18.dp))
                                Text("Günlük Su Takibi", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            }
                            Text("$todayWaterMl ml / ${p.dailyWaterGoalMl} ml (%${(waterProgress * 100).toInt()})", fontSize = 12.5.sp, color = colors.textSecondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { state.adjustTodayWater(-250) }, shape = RoundedCornerShape(8.dp)) { Text("-250") }
                            Button(onClick = { state.adjustTodayWater(250) }, shape = RoundedCornerShape(8.dp)) { Text("+250 ml") }
                            FilledTonalButton(onClick = { state.adjustTodayWater(500) }, shape = RoundedCornerShape(8.dp)) { Text("+500 ml") }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { waterProgress },
                        modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(5.dp)),
                        color = colors.info,
                        trackColor = colors.border
                    )
                }

                // Contextual Water Reminder Notification Box ("Bugün su içtin mi?")
                val notifCfg = ws.moduleNotifications
                ModuleNotificationBox(
                    title = "Su İçme Bildirimleri",
                    subtitle = "Günlük hedefine ulaşmadığında seçtiğin aralıkta 'Bugün su içtin mi?' bildirimi gönderir.",
                    enabled = notifCfg.waterReminderEnabled,
                    accent = colors.info,
                    selectedOption = "${notifCfg.waterIntervalHours} sa",
                    options = listOf("1 sa", "2 sa", "3 sa", "4 sa"),
                    onSelectOption = { opt ->
                        val hrs = opt.filter { it.isDigit() }.toIntOrNull() ?: 2
                        state.updateModuleNotifications { it.copy(waterIntervalHours = hrs) }
                    },
                    onToggle = { en -> state.updateModuleNotifications { it.copy(waterReminderEnabled = en, lastWaterNotifyMs = 0L) } },
                    onTestNotify = {
                        val rem = (p.dailyWaterGoalMl - todayWaterMl).coerceAtLeast(0)
                        state.notifyNow("Bugün su içtin mi?", "Şu ana kadar $todayWaterMl ml içtin. Hedefe $rem ml kaldı.")
                    }
                )

                NotoraCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.MonitorWeight, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Text("Kilo Geçmişi & Takibi", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = newWeightInput,
                            onValueChange = { newWeightInput = it },
                            label = { Text("Bugünkü Kilon (kg)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Button(onClick = {
                            newWeightInput.replace(',', '.').toDoubleOrNull()?.let { state.logWeight(it) }
                        }, shape = RoundedCornerShape(10.dp)) { Text("Kaydet") }
                    }
                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ws.weightLogs.reversed().forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(colors.cardElevated).padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(entry.dateIso, fontSize = 12.5.sp, color = colors.textSecondary)
                                Text("${formatDecimal1(entry.weightKg)} kg", fontWeight = FontWeight.Bold, color = colors.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroBar(label: String, grams: String, kcal: String, ratio: Float, color: Color) {
    val colors = LocalNotoraColors.current
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.5.sp, color = colors.textPrimary, fontWeight = FontWeight.Medium)
            Text("$grams  ($kcal)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color)
        }
        Spacer(Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { ratio.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = colors.border
        )
    }
}

@Composable
private fun WorkoutEditorDialog(
    onDismiss: () -> Unit,
    onSave: (WorkoutExercise) -> Unit,
    idGenerator: () -> String
) {
    var name by remember { mutableStateOf("") }
    var splitDay by remember { mutableStateOf("Push (İtiş)") }
    var setsStr by remember { mutableStateOf("4") }
    var reps by remember { mutableStateOf("8-12") }
    var weight by remember { mutableStateOf("30") }
    val splitPresets = listOf("Push (İtiş)", "Pull (Çekiş)", "Legs (Bacak)", "Full Body", "Kardiyo")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Antrenman Hareketi") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Hareket Adı (örn. Bench Press)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                SectionLabel("Antrenman Günü")
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    splitPresets.forEach { s -> FilterChip(selected = splitDay == s, onClick = { splitDay = s }, label = { Text(s, fontSize = 11.5.sp) }) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = setsStr, onValueChange = { setsStr = it.filter { c -> c.isDigit() } }, label = { Text("Set") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = reps, onValueChange = { reps = it }, label = { Text("Tekrar") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = weight, onValueChange = { weight = it }, label = { Text("Ağırlık (kg)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank()) onSave(WorkoutExercise(idGenerator(), name.trim(), splitDay, setsStr.toIntOrNull() ?: 3, reps.trim(), weight.trim(), false))
            }) { Text("Ekle") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}
