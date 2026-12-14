package com.notora.app.ui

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notora.app.data.NotoraState
import com.notora.app.theme.LocalNotoraColors

private val ReminderCategories = listOf("Genel", "Ders / Sınav", "Görev", "Su & Spor", "Alışkanlık", "Bütçe")

@Composable
fun RemindersScreen(
    state: NotoraState,
    isWide: Boolean
) {
    val colors = LocalNotoraColors.current
    val reminders = state.workspace.reminders
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        ReminderEditorDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, msg, dateIso, timeHHmm, daily, cat ->
                state.addReminder(title, msg, dateIso, timeHHmm, daily, cat)
                showAddDialog = false
            }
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
            bannerKey = "habits",
            badge = "PC & MOBİL BİLDİRİM MERKEZİ",
            title = "Bildirimler & Hatırlatıcılar",
            subtitle = "${reminders.count { it.enabled }} aktif hatırlatıcı • Windows bildirim merkezi ve Android arka plan alarmları aktif",
            action = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = {
                            state.notifyNow("Notora Bildirim Testi", "Harika! Bildirimler bu cihazda sorunsuz çalışıyor 🎉")
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Test Et", fontSize = 12.5.sp)
                    }
                    Button(onClick = { showAddDialog = true }, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Hatırlatıcı")
                    }
                }
            }
        )

        // Quick 1-Tap Preset Templates
        NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
            SectionLabel("Tek Tıkla Hazır Hatırlatıcı Ekle")
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val today = todayLocalDate().toString()
                val presets = listOf(
                    Triple("💧 Su İçme Hatırlatıcısı", "14:00", "Su & Spor"),
                    Triple("📚 Akşam Ders Tekrarı", "20:00", "Ders / Sınav"),
                    Triple("🌙 Uyku Vakti", "23:30", "Alışkanlık"),
                    Triple("☀️ Sabah Planlama", "09:00", "Görev")
                )
                presets.forEach { (title, time, cat) ->
                    AssistChip(
                        onClick = {
                            state.addReminder(title, "Günlük planlı hatırlatıcı", today, time, true, cat)
                        },
                        label = { Text("+ $title ($time)", fontSize = 12.sp) }
                    )
                }
            }
        }

        if (reminders.isEmpty()) {
            EmptyStateCard(
                emoji = "🔔",
                title = "Henüz Hatırlatıcı Yok",
                subtitle = "Ders, sınav, su içme, antrenman veya fatura ödemelerin için bildirim hatırlatıcısı kur.",
                buttonLabel = "İlk Hatırlatıcıyı Oluştur",
                onAction = { showAddDialog = true }
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                reminders.forEach { rem ->
                    NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(15.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (rem.enabled) colors.accentSoft else colors.cardElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    rem.timeHHmm,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (rem.enabled) colors.accent else colors.textMuted
                                )
                            }
                            Spacer(Modifier.width(13.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    rem.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (rem.enabled) colors.textPrimary else colors.textMuted
                                )
                                if (rem.message.isNotBlank()) {
                                    Text(rem.message, fontSize = 12.sp, color = colors.textSecondary)
                                }
                                Spacer(Modifier.height(5.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StatusPill(rem.category, colors.accent)
                                    StatusPill(if (rem.repeatDaily) "🔁 Her Gün" else "📅 ${rem.dateIso}", colors.info)
                                }
                            }
                            Switch(checked = rem.enabled, onCheckedChange = { state.toggleReminder(rem.id) })
                            IconButton(onClick = { state.deleteReminder(rem.id) }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = colors.textMuted, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderEditorDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Boolean, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(todayLocalDate().toString()) }
    var timeHHmm by remember { mutableStateOf("20:00") }
    var repeatDaily by remember { mutableStateOf(true) }
    var category by remember { mutableStateOf("Genel") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Bildirim / Hatırlatıcı") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Hatırlatıcı Başlığı") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Bildirim Mesajı (opsiyonel)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = timeHHmm, onValueChange = { timeHHmm = it.take(5) }, label = { Text("Saat (SS:DD)") }, singleLine = true, modifier = Modifier.weight(1f))
                    if (!repeatDaily) {
                        OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Tarih (YYYY-AA-GG)") }, singleLine = true, modifier = Modifier.weight(1.3f))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = repeatDaily, onCheckedChange = { repeatDaily = it })
                    Text("Her gün bu saatte tekrarla", fontSize = 13.sp)
                }
                SectionLabel("Kategori")
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReminderCategories.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat, fontSize = 11.5.sp) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) onSave(title, message, dateIso, timeHHmm, repeatDaily, category)
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}
