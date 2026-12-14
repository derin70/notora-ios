package com.notora.app.ui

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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notora.app.NavSection
import com.notora.app.data.LocalStorage
import com.notora.app.data.NotoraState
import com.notora.app.theme.LocalNotoraColors

@Composable
fun SettingsAndSearchScreen(
    state: NotoraState,
    isWide: Boolean,
    onNavigate: (NavSection) -> Unit
) {
    val colors = LocalNotoraColors.current
    val ws = state.workspace
    val clipboard = LocalClipboardManager.current

    var userNameInput by remember(ws.userName) { mutableStateOf(ws.userName) }
    var importPath by remember { mutableStateOf("") }
    var pastedJson by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Tüm Verileri Sıfırla") },
            text = {
                Text(
                    "Notlar, çizimler, görevler, planlayıcı, üniversite dersleri, bağımlılık sayaçları, spor ve bütçe kayıtlarının tamamı kalıcı olarak silinecek ve uygulama sıfırdan temiz hale gelecek. Emin misin?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        state.clearAllWorkspaceData()
                        showResetConfirm = false
                        statusMessage = "✓ Tüm veriler sıfırlandı. Tertemiz bir çalışma alanına hazırsın."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger)
                ) {
                    Text("Evet, Hepsini Sil")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("İptal") }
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
        PageHeader(
            title = "Ayarlar & Yedekleme",
            subtitle = "Görünüm, profil, PC ↔ Honor Pad X9 veri aktarımı ve veri sıfırlama"
        )

        // Brand Info
        NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                NotoraLogoImage(size = 54.dp)
                Column {
                    Text("Notora v9.2", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                    Text("Yerel Windows Masaüstü & Android Tablet/Telefon Çalışma Alanı", fontSize = 13.sp, color = colors.textSecondary)
                    Spacer(Modifier.height(3.dp))
                    Text("Atomik Kayıt + 7 Günlük Otomatik Yedekleme + Güncelleme Veri Koruması Aktif.", fontSize = 11.5.sp, color = colors.success)
                }
            }
        }

        // Profile & Theme
        NotoraCard(modifier = Modifier.fillMaxWidth()) {
            SectionLabel("Profil & Görünüm")
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = userNameInput,
                    onValueChange = { userNameInput = it },
                    label = { Text("İsmin (opsiyonel)") },
                    placeholder = { Text("Adını yaz...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                )
                Button(onClick = {
                    state.updateUserName(userNameInput)
                    statusMessage = "✓ Profil adı kaydedildi."
                }, shape = RoundedCornerShape(10.dp)) { Text("Kaydet") }
            }
            Spacer(Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Koyu Tema (Obsidian Dark)", style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                    Text("Koyu odak teması veya aydınlık kağıt görünümü", fontSize = 12.sp, color = colors.textMuted)
                }
                Switch(checked = ws.darkTheme, onCheckedChange = { state.toggleDarkTheme() })
            }
        }

        // Clipboard & File Backup (Super easy PC <-> Honor Pad X9 transfer!)
        NotoraCard(modifier = Modifier.fillMaxWidth()) {
            SectionLabel("PC ↔ Android / Tablet Yedekleme & Aktarım")
            Spacer(Modifier.height(6.dp))
            Text("Yerel veri dosyası: ${LocalStorage.getStoragePathDescription()}", fontSize = 11.5.sp, color = colors.textMuted)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    val exported = state.exportJsonBackup()
                    statusMessage = "✓ Dosya yedeği oluşturuldu: $exported"
                }, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Dosya Yedek Al")
                }
                FilledTonalButton(onClick = {
                    clipboard.setText(AnnotatedString(state.exportRawJsonString()))
                    statusMessage = "✓ Tüm verin JSON olarak panoya kopyalandı! Diğer cihazda yapıştırıp yükleyebilirsin."
                }, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Panoya Kopyala")
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pastedJson,
                    onValueChange = { pastedJson = it },
                    label = { Text("Kopyalanan JSON Yedeğini Yapıştır (Hızlı Aktarım)") },
                    maxLines = 2,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                )
                FilledTonalButton(onClick = {
                    val ok = state.importRawJsonString(pastedJson)
                    statusMessage = if (ok) { pastedJson = ""; "✓ Yedek başarıyla yüklendi!" } else "✗ Geçersiz JSON metni."
                }, shape = RoundedCornerShape(10.dp)) { Text("Yükle") }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = importPath,
                    onValueChange = { importPath = it },
                    label = { Text("veya Yedek Dosya Yolu ile İçe Aktar") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                )
                OutlinedButton(onClick = {
                    val ok = state.importJsonBackup(importPath)
                    statusMessage = if (ok) "✓ Dosyadan yedek başarıyla yüklendi!" else "✗ Dosya bulunamadı veya geçersiz."
                }, shape = RoundedCornerShape(10.dp)) { Text("Dosyadan Yükle") }
            }
            if (statusMessage != null) {
                Spacer(Modifier.height(10.dp))
                Text(statusMessage!!, fontSize = 12.5.sp, color = colors.accent)
            }
        }

        // Danger Zone: Reset All Data
        NotoraCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = colors.danger.copy(alpha = 0.35f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Tüm Verileri Sıfırla", style = MaterialTheme.typography.titleMedium, color = colors.danger)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Uygulamadaki bütün notları, görevleri, dersleri, sayaçları, spor ve bütçe kayıtlarını tamamen siler.",
                        fontSize = 12.sp,
                        color = colors.textSecondary
                    )
                }
                Spacer(Modifier.width(12.dp))
                Button(
                    onClick = { showResetConfirm = true },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.danger)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Verileri Sıfırla")
                }
            }
        }
    }
}
