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
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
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
import com.notora.app.data.BudgetTransaction
import com.notora.app.data.ExpenseCategory
import com.notora.app.data.NotoraState
import com.notora.app.data.SubscriptionItem
import com.notora.app.data.TransactionType
import com.notora.app.theme.LocalNotoraColors
import kotlin.math.roundToInt

@Composable
fun BudgetScreen(
    state: NotoraState,
    isWide: Boolean
) {
    val colors = LocalNotoraColors.current
    val ws = state.workspace

    var tabIndex by remember { mutableStateOf(0) } // 0 Genel & Pasta Grafik, 1 Üyelikler, 2 İşlemler
    var showAddTx by remember { mutableStateOf(false) }
    var showAddSub by remember { mutableStateOf(false) }
    var showLimitDialog by remember { mutableStateOf(false) }
    var categoryFilter by remember { mutableStateOf<ExpenseCategory?>(null) }

    val activeSubsTotal = ws.subscriptions.filter { it.active }.sumOf { it.amount }
    val txExpenses = ws.transactions.filter { it.type == TransactionType.EXPENSE }
    val txIncome = ws.transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val totalExpenses = txExpenses.sumOf { it.amount } + activeSubsTotal
    val netBalance = txIncome - totalExpenses
    val budgetRatio = (totalExpenses / ws.monthlyBudgetLimit.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1.5f)

    // Combine transactions + active subscriptions by ExpenseCategory for Donut Chart
    val categoryTotals = ExpenseCategory.entries.mapNotNull { cat ->
        val txSum = txExpenses.filter { it.category == cat }.sumOf { it.amount }
        val totalForCat = if (cat == ExpenseCategory.SUBSCRIPTIONS) txSum + activeSubsTotal else txSum
        if (totalForCat > 0.0) cat to totalForCat else null
    }.sortedByDescending { it.second }

    val donutSlices = categoryTotals.map { (cat, amount) ->
        DonutSlice(cat.label, amount, Color(cat.colorHex))
    }

    if (showAddTx) {
        TransactionDialog(
            onDismiss = { showAddTx = false },
            onSave = { tx -> state.addTransaction(tx); showAddTx = false },
            idGenerator = { state.newId("tx") }
        )
    }

    if (showAddSub) {
        SubscriptionDialog(
            onDismiss = { showAddSub = false },
            onSave = { sub -> state.addSubscription(sub); showAddSub = false },
            idGenerator = { state.newId("sub") }
        )
    }

    if (showLimitDialog) {
        var limitStr by remember { mutableStateOf(ws.monthlyBudgetLimit.roundToInt().toString()) }
        AlertDialog(
            onDismissRequest = { showLimitDialog = false },
            title = { Text("Aylık Harcama Limiti (₺)") },
            text = {
                OutlinedTextField(
                    value = limitStr,
                    onValueChange = { limitStr = it.filter { c -> c.isDigit() } },
                    label = { Text("Aylık Bütçe Limiti") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    limitStr.toDoubleOrNull()?.let { state.updateMonthlyBudgetLimit(it) }
                    showLimitDialog = false
                }) { Text("Kaydet") }
            },
            dismissButton = { TextButton(onClick = { showLimitDialog = false }) { Text("İptal") } }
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
            bannerKey = "budget",
            badge = "BÜTÇE & FİNANS TAKİBİ",
            title = "Harcamalar, Pasta Grafiği & Üyelikler",
            subtitle = "Toplam Harcama: ${formatMoneyTr(totalExpenses)} • Üyelikler: ${formatMoneyTr(activeSubsTotal)}/ay • Kalan: ${formatMoneyTr(netBalance)}",
            action = {
                Button(
                    onClick = { if (tabIndex == 1) showAddSub = true else showAddTx = true },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (tabIndex == 1) "Üyelik Ekle" else "İşlem Ekle")
                }
            }
        )

        SegmentedTabs(
            options = listOf("Genel & Pasta Grafiği", "Üyelikler (${ws.subscriptions.count { it.active }})", "Tüm İşlemler (${ws.transactions.size})"),
            selectedIndex = tabIndex,
            onSelect = { tabIndex = it }
        )

        val notifCfg = ws.moduleNotifications
        ModuleNotificationBox(
            title = "Bütçe Limiti & Abonelik Bildirimleri",
            subtitle = "Aylık harcaman bütçenin %80'ine ulaştığında ve üyelik ödeme günlerinde otomatik uyarır.",
            enabled = notifCfg.budgetAlertEnabled,
            accent = colors.warning,
            onToggle = { en -> state.updateModuleNotifications { it.copy(budgetAlertEnabled = en) } }
        )

        when (tabIndex) {
            0 -> {
                // Summary Metric Cards
                if (isWide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricTile("Toplam Gelir", formatMoneyTr(txIncome), "Kayıtlı gelirler", Icons.AutoMirrored.Rounded.TrendingUp, colors.success, Modifier.weight(1f))
                        MetricTile("Toplam Harcama", formatMoneyTr(totalExpenses), "İşlemler + aktif üyelikler", Icons.AutoMirrored.Rounded.TrendingDown, colors.danger, Modifier.weight(1f))
                        MetricTile("Aylık Üyelikler", formatMoneyTr(activeSubsTotal), "Yıllık: ${formatMoneyTr(activeSubsTotal * 12)}", Icons.Rounded.Autorenew, colors.purple, Modifier.weight(1f)) { tabIndex = 1 }
                        MetricTile("Net Bakiye", formatMoneyTr(netBalance), "Limit: ${formatMoneyTr(ws.monthlyBudgetLimit)}", Icons.Rounded.AccountBalanceWallet, if (netBalance >= 0) colors.accent else colors.danger, Modifier.weight(1f)) { showLimitDialog = true }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile("Gelir", formatMoneyTr(txIncome), "Toplam", Icons.AutoMirrored.Rounded.TrendingUp, colors.success, Modifier.weight(1f))
                            MetricTile("Harcama", formatMoneyTr(totalExpenses), "Üyelik dahil", Icons.AutoMirrored.Rounded.TrendingDown, colors.danger, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile("Üyelikler", formatMoneyTr(activeSubsTotal), "Aylık sabit", Icons.Rounded.Autorenew, colors.purple, Modifier.weight(1f)) { tabIndex = 1 }
                            MetricTile("Net Bakiye", formatMoneyTr(netBalance), "Limit ayarla", Icons.Rounded.AccountBalanceWallet, colors.accent, Modifier.weight(1f)) { showLimitDialog = true }
                        }
                    }
                }

                // Monthly Budget Limit Bar
                NotoraCard(modifier = Modifier.fillMaxWidth(), onClick = { showLimitDialog = true }, contentPadding = PaddingValues(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Aylık Bütçe Limiti Kullanımı", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("${formatMoneyTr(totalExpenses)} / ${formatMoneyTr(ws.monthlyBudgetLimit)} (değiştirmek için tıkla)", fontSize = 12.sp, color = colors.textSecondary)
                        }
                        val pct = (budgetRatio * 100).roundToInt()
                        StatusPill("%$pct", if (pct >= 90) colors.danger else if (pct >= 70) colors.warning else colors.success)
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { budgetRatio.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = if (budgetRatio >= 0.9f) colors.danger else if (budgetRatio >= 0.7f) colors.warning else colors.accent,
                        trackColor = colors.border
                    )
                }

                // DONUT / PIE CHART + CATEGORY BREAKDOWN
                NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(22.dp)) {
                    SectionLabel("Kategori Bazlı Harcama Dağılımı (Pasta Grafiği)")
                    Spacer(Modifier.height(16.dp))
                    if (isWide) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(28.dp), modifier = Modifier.fillMaxWidth()) {
                            DonutPieChart(
                                slices = donutSlices,
                                centerTitle = formatMoneyTr(totalExpenses),
                                centerSubtitle = "Toplam Gider",
                                size = 216.dp
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CategoryBreakdownList(categoryTotals, totalExpenses)
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.fillMaxWidth()) {
                            DonutPieChart(
                                slices = donutSlices,
                                centerTitle = formatMoneyTr(totalExpenses),
                                centerSubtitle = "Toplam Gider",
                                size = 196.dp
                            )
                            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CategoryBreakdownList(categoryTotals, totalExpenses)
                            }
                        }
                    }
                }
            }

            1 -> {
                // SUBSCRIPTIONS MANAGER
                NotoraCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Sabit Aylık Üyelikler", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Yıllık toplam maliyet: ${formatMoneyTr(activeSubsTotal * 12)}", fontSize = 12.sp, color = colors.textSecondary)
                        }
                        Text(formatMoneyTr(activeSubsTotal) + "/ay", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.purple)
                    }
                }

                if (ws.subscriptions.isEmpty()) {
                    EmptyStateCard("🔄", "Üyelik Eklenmemiş", "Spotify, YouTube, Spor Salonu gibi düzenli aboneliklerini ekle.", "Üyelik Ekle") { showAddSub = true }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ws.subscriptions.forEach { sub ->
                            val c = Color(sub.colorHex)
                            NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Box(modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(c.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Autorenew, contentDescription = null, tint = c, modifier = Modifier.size(19.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sub.name, style = MaterialTheme.typography.titleMedium, color = if (sub.active) colors.textPrimary else colors.textMuted)
                                        Text("Her ayın ${sub.billingDay}. günü • Yıllık ${formatMoneyTr(sub.amount * 12)}", fontSize = 11.5.sp, color = colors.textMuted)
                                    }
                                    Text(formatMoneyTr(sub.amount), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = if (sub.active) colors.textPrimary else colors.textMuted)
                                    Spacer(Modifier.width(8.dp))
                                    Switch(checked = sub.active, onCheckedChange = { state.toggleSubscriptionActive(sub.id) })
                                    IconButton(onClick = { state.deleteSubscription(sub.id) }, modifier = Modifier.size(28.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = colors.textMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // TRANSACTIONS LIST
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = categoryFilter == null, onClick = { categoryFilter = null }, label = { Text("Tümü") })
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                            leadingIcon = { Icon(expenseCategoryIcon(cat), contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(cat.label, fontSize = 11.5.sp) }
                        )
                    }
                }
                val visibleTx = ws.transactions.filter { categoryFilter == null || it.category == categoryFilter }
                if (visibleTx.isEmpty()) {
                    EmptyStateCard("💳", "İşlem Bulunamadı", "Gelir ve harcamalarını ekleyerek bütçeni takip et.", "İşlem Ekle") { showAddTx = true }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        visibleTx.forEach { tx ->
                            val isIncome = tx.type == TransactionType.INCOME
                            val accent = if (isIncome) colors.success else Color(tx.category.colorHex)
                            NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(13.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Box(modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                                        Icon(
                                            if (isIncome) Icons.Rounded.TrendingUp else expenseCategoryIcon(tx.category),
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${if (isIncome) "Gelir" else tx.category.label} • ${tx.dateIso}" + if (tx.note.isNotBlank()) " • ${tx.note}" else "", fontSize = 11.5.sp, color = colors.textMuted)
                                    }
                                    Text(
                                        (if (isIncome) "+" else "-") + formatMoneyTr(tx.amount),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = if (isIncome) colors.success else colors.danger
                                    )
                                    IconButton(onClick = { state.deleteTransaction(tx.id) }, modifier = Modifier.size(28.dp)) {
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
}

@Composable
private fun CategoryBreakdownList(
    totals: List<Pair<ExpenseCategory, Double>>,
    grandTotal: Double
) {
    val colors = LocalNotoraColors.current
    if (totals.isEmpty()) {
        Text("Henüz harcama kaydı yok.", color = colors.textMuted, fontSize = 13.sp)
        return
    }
    val safeTotal = grandTotal.coerceAtLeast(1.0)
    totals.forEach { (cat, amount) ->
        val pct = ((amount / safeTotal) * 100.0).roundToInt()
        val c = Color(cat.colorHex)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(c))
                    Spacer(Modifier.width(8.dp))
                    Text("${cat.emoji} ${cat.label}", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(formatMoneyTr(amount), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    StatusPill("%$pct", c)
                }
            }
            LinearProgressIndicator(
                progress = { (amount / safeTotal).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                color = c,
                trackColor = colors.border
            )
        }
    }
}

@Composable
private fun TransactionDialog(
    onDismiss: () -> Unit,
    onSave: (BudgetTransaction) -> Unit,
    idGenerator: () -> String
) {
    var title by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.EXPENSE) }
    var category by remember { mutableStateOf(ExpenseCategory.FOOD) }
    var dateIso by remember { mutableStateOf(todayLocalDate().toString()) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gelir / Harcama Ekle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransactionType.entries.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Açıklama (örn. Kahve, Burs)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountStr, onValueChange = { amountStr = it.filter { c -> c.isDigit() || c == '.' || c == ',' } }, label = { Text("Tutar (₺)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (type == TransactionType.EXPENSE) {
                    SectionLabel("Kategori")
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExpenseCategory.entries.forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text("${c.emoji} ${c.label}", fontSize = 11.5.sp) })
                        }
                    }
                }
                OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Tarih (YYYY-AA-GG)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Not (opsiyonel)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountStr.replace(',', '.').toDoubleOrNull()
                if (title.isNotBlank() && amt != null && amt > 0) {
                    onSave(BudgetTransaction(idGenerator(), title.trim(), amt, type, category, dateIso.trim().ifBlank { todayLocalDate().toString() }, note.trim()))
                }
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}

@Composable
private fun SubscriptionDialog(
    onDismiss: () -> Unit,
    onSave: (SubscriptionItem) -> Unit,
    idGenerator: () -> String
) {
    var name by remember { mutableStateOf("") }
    var amountStr by remember { mutableStateOf("") }
    var dayStr by remember { mutableStateOf("1") }
    var colorHex by remember { mutableStateOf(0xFF8B5CF6L) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Aylık Üyelik") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Üyelik Adı (örn. Spotify, Spor Salonu)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = amountStr, onValueChange = { amountStr = it.filter { c -> c.isDigit() || c == '.' || c == ',' } }, label = { Text("Aylık Tutar (₺)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = dayStr, onValueChange = { dayStr = it.filter { c -> c.isDigit() } }, label = { Text("Ödeme Günü (1-31)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                SectionLabel("Renk")
                ColorPickerRow(colorHex) { colorHex = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                val amt = amountStr.replace(',', '.').toDoubleOrNull()
                if (name.isNotBlank() && amt != null && amt > 0) {
                    onSave(SubscriptionItem(idGenerator(), name.trim(), amt, dayStr.toIntOrNull()?.coerceIn(1, 31) ?: 1, colorHex, true))
                }
            }) { Text("Ekle") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}
