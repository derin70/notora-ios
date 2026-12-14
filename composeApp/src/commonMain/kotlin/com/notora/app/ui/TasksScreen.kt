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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notora.app.data.NotoraState
import com.notora.app.data.SubTask
import com.notora.app.data.TaskPriority
import com.notora.app.data.TaskStatus
import com.notora.app.data.TodoItem
import com.notora.app.theme.LocalNotoraColors

@Composable
fun TasksScreen(
    state: NotoraState,
    isWide: Boolean,
    initialTab: Int = 0
) {
    val colors = LocalNotoraColors.current
    val ws = state.workspace
    val todayIso = remember { todayLocalDate().toString() }

    var tabIndex by remember { mutableStateOf(initialTab) } // 0 Bugün, 1 Öncelik, 2 Kanban, 3 Listeler
    var selectedList by remember { mutableStateOf("Tümü") }
    var selectedPriorityFilter by remember { mutableStateOf<TaskPriority?>(null) }
    var quickTitle by remember { mutableStateOf("") }
    var quickPriority by remember { mutableStateOf(TaskPriority.HIGH) }

    var editingTodo by remember { mutableStateOf<TodoItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showNewListDialog by remember { mutableStateOf(false) }

    val baseTodos = when (tabIndex) {
        0 -> ws.todos.filter { it.isToday || it.dueDateIso == todayIso }
        3 -> if (selectedList == "Tümü") ws.todos else ws.todos.filter { it.listName == selectedList }
        else -> ws.todos
    }

    val visibleTodos = baseTodos
        .filter { selectedPriorityFilter == null || it.priority == selectedPriorityFilter }
        .sortedWith(compareBy({ it.completed }, { it.priority.sortOrder }, { it.dueDateIso.ifBlank { "9999-99-99" } }))

    if (showAddDialog) {
        TodoEditorDialog(
            initial = null,
            lists = ws.todoLists,
            defaultToday = tabIndex == 0,
            defaultList = if (selectedList != "Tümü") selectedList else ws.todoLists.firstOrNull() ?: "Genel",
            onDismiss = { showAddDialog = false },
            onSave = { title, desc, list, prio, status, due, isToday, subs ->
                state.addTodo(title, desc, list, prio, due, isToday, status, subs)
                showAddDialog = false
            },
            idGenerator = { state.newId("sub") }
        )
    }

    if (editingTodo != null) {
        val current = editingTodo!!
        TodoEditorDialog(
            initial = current,
            lists = ws.todoLists,
            defaultToday = current.isToday,
            defaultList = current.listName,
            onDismiss = { editingTodo = null },
            onSave = { title, desc, list, prio, status, due, isToday, subs ->
                state.updateTodo(
                    current.copy(
                        title = title,
                        description = desc,
                        listName = list,
                        priority = prio,
                        status = status,
                        completed = status == TaskStatus.DONE,
                        dueDateIso = due,
                        isToday = isToday,
                        subtasks = subs
                    )
                )
                editingTodo = null
            },
            idGenerator = { state.newId("sub") }
        )
    }

    if (showNewListDialog) {
        var newListName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewListDialog = false },
            title = { Text("Yeni Liste") },
            text = {
                OutlinedTextField(
                    value = newListName,
                    onValueChange = { newListName = it },
                    label = { Text("Liste Adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    state.addTodoList(newListName)
                    if (newListName.isNotBlank()) selectedList = newListName.trim()
                    showNewListDialog = false
                }) { Text("Ekle") }
            },
            dismissButton = { TextButton(onClick = { showNewListDialog = false }) { Text("İptal") } }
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
            title = "Görevler & Öncelikler",
            subtitle = "Bugün yapılacaklar, öncelik matrisi, alt görevler ve Kanban akışı",
            action = {
                Button(onClick = { showAddDialog = true }, shape = RoundedCornerShape(10.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Görev Ekle")
                }
            }
        )

        val notifCfg = state.workspace.moduleNotifications
        ModuleNotificationBox(
            title = "Günlük Görev Hatırlatıcısı",
            subtitle = "Bugün tamamlanması gereken görevlerin için seçtiğin saatte özet bildirim gönderir.",
            enabled = notifCfg.tasksReminderEnabled,
            accent = colors.success,
            selectedOption = notifCfg.tasksReminderTime,
            options = listOf("08:00", "09:00", "12:00", "18:00"),
            onSelectOption = { t -> state.updateModuleNotifications { it.copy(tasksReminderTime = t) } },
            onToggle = { en -> state.updateModuleNotifications { it.copy(tasksReminderEnabled = en) } }
        )

        // Clean Segmented Switcher + Priority Filter
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SegmentedTabs(
                options = listOf("Bugün", "Öncelik", "Kanban", "Listeler"),
                selectedIndex = tabIndex,
                onSelect = { tabIndex = it }
            )
            if (tabIndex != 2) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriority.entries.forEach { p ->
                        val active = selectedPriorityFilter == p
                        val pc = priorityColor(p)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) pc.copy(alpha = 0.2f) else colors.card)
                                .border(1.dp, if (active) pc else colors.border, RoundedCornerShape(8.dp))
                                .clickable { selectedPriorityFilter = if (active) null else p }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(p.shortLabel, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = if (active) pc else colors.textSecondary)
                        }
                    }
                }
            }
        }

        if (tabIndex == 3) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("Tümü").plus(ws.todoLists).forEach { list ->
                    val sel = selectedList == list
                    val cnt = if (list == "Tümü") ws.todos.count { !it.completed } else ws.todos.count { it.listName == list && !it.completed }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) colors.accentSoft else colors.card)
                            .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(8.dp))
                            .clickable { selectedList = list }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("$list ($cnt)", fontSize = 12.sp, color = if (sel) colors.accent else colors.textSecondary, fontWeight = FontWeight.Medium)
                    }
                }
                AssistChip(onClick = { showNewListDialog = true }, label = { Text("+ Liste", fontSize = 12.sp) })
            }
        }

        // Minimalist Inline Quick Add
        NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = quickTitle,
                    onValueChange = { quickTitle = it },
                    placeholder = { Text("Hızlı görev ekle...", fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(9.dp)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(priorityColor(quickPriority).copy(alpha = 0.16f))
                        .clickable {
                            val next = (TaskPriority.entries.indexOf(quickPriority) + 1) % TaskPriority.entries.size
                            quickPriority = TaskPriority.entries[next]
                        }
                        .padding(horizontal = 11.dp, vertical = 10.dp)
                ) {
                    Text(quickPriority.shortLabel, color = priorityColor(quickPriority), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Button(
                    onClick = {
                        if (quickTitle.isNotBlank()) {
                            state.addTodo(
                                title = quickTitle,
                                description = "",
                                listName = if (selectedList != "Tümü") selectedList else "Genel",
                                priority = quickPriority,
                                dueDateIso = if (tabIndex == 0) todayIso else "",
                                isToday = tabIndex == 0
                            )
                            quickTitle = ""
                        }
                    },
                    shape = RoundedCornerShape(9.dp)
                ) { Text("Ekle") }
            }
        }

        when (tabIndex) {
            2 -> {
                // KANBAN BOARD (Yapılacak | Devam Ediyor | Tamamlandı)
                val columns = listOf(
                    Triple(TaskStatus.TODO, "Yapılacak", colors.info),
                    Triple(TaskStatus.IN_PROGRESS, "Devam Ediyor", colors.warning),
                    Triple(TaskStatus.DONE, "Tamamlandı", colors.success)
                )
                if (isWide) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                        columns.forEach { (status, title, accent) ->
                            val items = ws.todos.filter {
                                (if (it.completed) TaskStatus.DONE else it.status) == status
                            }.sortedBy { it.priority.sortOrder }
                            KanbanColumn(
                                title = title,
                                accent = accent,
                                items = items,
                                status = status,
                                state = state,
                                onEdit = { editingTodo = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        columns.forEach { (status, title, accent) ->
                            val items = ws.todos.filter {
                                (if (it.completed) TaskStatus.DONE else it.status) == status
                            }.sortedBy { it.priority.sortOrder }
                            KanbanColumn(
                                title = title,
                                accent = accent,
                                items = items,
                                status = status,
                                state = state,
                                onEdit = { editingTodo = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
            1 -> {
                // PRIORITY GROUPED VIEW
                TaskPriority.entries.forEach { prio ->
                    val group = visibleTodos.filter { it.priority == prio }
                    if (group.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusPill("${prio.shortLabel} • ${prio.label}", priorityColor(prio))
                                Text("${group.size}", fontSize = 12.sp, color = colors.textMuted)
                            }
                            group.forEach { todo ->
                                TodoItemCard(todo, state, onEdit = { editingTodo = todo })
                            }
                        }
                    }
                }
            }
            else -> {
                if (visibleTodos.isEmpty()) {
                    EmptyStateCard("✓", "Her Şey Tamamlandı", "Bu görünümde bekleyen görev yok.", "Yeni Görev Ekle") { showAddDialog = true }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        visibleTodos.forEach { todo ->
                            TodoItemCard(todo, state, onEdit = { editingTodo = todo })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KanbanColumn(
    title: String,
    accent: Color,
    items: List<TodoItem>,
    status: TaskStatus,
    state: NotoraState,
    onEdit: (TodoItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNotoraColors.current
    NotoraCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(accent))
                Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            }
            StatusPill("${items.size}", accent)
        }
        Spacer(Modifier.height(12.dp))
        if (items.isEmpty()) {
            Text("Görev yok", fontSize = 12.sp, color = colors.textMuted, modifier = Modifier.padding(vertical = 12.dp))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items.forEach { item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.cardElevated)
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .clickable { onEdit(item) }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            StatusPill(item.priority.shortLabel, priorityColor(item.priority))
                            Text(item.listName, fontSize = 10.5.sp, color = colors.textMuted)
                        }
                        Text(
                            item.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.subtasks.isNotEmpty()) {
                            val done = item.subtasks.count { it.done }
                            Text("☑ $done/${item.subtasks.size} alt görev", fontSize = 11.sp, color = colors.textSecondary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (status != TaskStatus.TODO) {
                                Text(
                                    "← Geri",
                                    fontSize = 11.sp,
                                    color = colors.textSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.card)
                                        .clickable {
                                            val prev = if (status == TaskStatus.DONE) TaskStatus.IN_PROGRESS else TaskStatus.TODO
                                            state.setTodoStatus(item.id, prev)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (status != TaskStatus.DONE) {
                                val nextLabel = if (status == TaskStatus.TODO) "Başla →" else "Bitir ✓"
                                val nextStatus = if (status == TaskStatus.TODO) TaskStatus.IN_PROGRESS else TaskStatus.DONE
                                Text(
                                    nextLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(accent.copy(alpha = 0.14f))
                                        .clickable { state.setTodoStatus(item.id, nextStatus) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodoItemCard(
    todo: TodoItem,
    state: NotoraState,
    onEdit: () -> Unit
) {
    val colors = LocalNotoraColors.current
    var expanded by remember(todo.id) { mutableStateOf(false) }
    var newSubTitle by remember { mutableStateOf("") }

    NotoraCard(modifier = Modifier.fillMaxWidth(), onClick = onEdit, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(21.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (todo.completed) colors.success else Color.Transparent)
                    .border(1.5.dp, if (todo.completed) colors.success else priorityColor(todo.priority), RoundedCornerShape(6.dp))
                    .clickable { state.toggleTodo(todo.id) },
                contentAlignment = Alignment.Center
            ) {
                if (todo.completed) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = todo.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (todo.completed) colors.textMuted else colors.textPrimary,
                    textDecoration = if (todo.completed) TextDecoration.LineThrough else TextDecoration.None
                )
                if (todo.description.isNotBlank()) {
                    Text(todo.description, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary, maxLines = 2)
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill("${todo.priority.shortLabel} ${todo.priority.label}", priorityColor(todo.priority))
                    StatusPill(todo.listName, colors.accent)
                    if (todo.status == TaskStatus.IN_PROGRESS && !todo.completed) StatusPill("Devam Ediyor", colors.warning)
                    if (todo.dueDateIso.isNotBlank()) StatusPill(todo.dueDateIso, colors.textMuted)
                    if (todo.subtasks.isNotEmpty()) {
                        val done = todo.subtasks.count { it.done }
                        StatusPill("☑ $done/${todo.subtasks.size}", colors.info)
                    }
                }
            }
            IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(30.dp)) {
                Icon(
                    if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.Checklist,
                    contentDescription = "Alt Görevler",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = { state.toggleTodoToday(todo.id) }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.WbSunny, contentDescription = "Bugün", tint = if (todo.isToday) colors.warning else colors.textMuted.copy(alpha = 0.35f), modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { state.deleteTodo(todo.id) }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = colors.textMuted, modifier = Modifier.size(18.dp))
            }
        }

        // Expandable inline Subtasks drawer
        if (expanded || todo.subtasks.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = colors.borderSubtle)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                todo.subtasks.forEach { st ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { state.toggleSubTask(todo.id, st.id) }
                            .padding(vertical = 3.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (st.done) Icons.Rounded.CheckBox else Icons.Rounded.CheckBoxOutlineBlank,
                            contentDescription = null,
                            tint = if (st.done) colors.success else colors.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            st.title,
                            fontSize = 12.5.sp,
                            color = if (st.done) colors.textMuted else colors.textSecondary,
                            textDecoration = if (st.done) TextDecoration.LineThrough else TextDecoration.None
                        )
                    }
                }
                if (expanded) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newSubTitle,
                            onValueChange = { newSubTitle = it },
                            placeholder = { Text("Alt görev ekle...", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        FilledTonalButton(onClick = {
                            if (newSubTitle.isNotBlank()) {
                                state.addSubTask(todo.id, newSubTitle)
                                newSubTitle = ""
                            }
                        }, shape = RoundedCornerShape(8.dp)) { Text("Ekle", fontSize = 12.sp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodoEditorDialog(
    initial: TodoItem?,
    lists: List<String>,
    defaultToday: Boolean,
    defaultList: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, TaskPriority, TaskStatus, String, Boolean, List<SubTask>) -> Unit,
    idGenerator: () -> String
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var listName by remember { mutableStateOf(initial?.listName ?: defaultList) }
    var priority by remember { mutableStateOf(initial?.priority ?: TaskPriority.HIGH) }
    var status by remember { mutableStateOf(initial?.status ?: TaskStatus.TODO) }
    var dueDate by remember { mutableStateOf(initial?.dueDateIso ?: todayLocalDate().toString()) }
    var isToday by remember { mutableStateOf(initial?.isToday ?: defaultToday) }
    var subtasks by remember { mutableStateOf(initial?.subtasks ?: emptyList()) }
    var newSub by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Yeni Görev" else "Görevi Düzenle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Başlık") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Açıklama") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                SectionLabel("Öncelik")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text("${p.shortLabel} ${p.label}", fontSize = 11.5.sp) })
                    }
                }
                SectionLabel("Durum")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    TaskStatus.entries.forEach { s ->
                        FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s.label, fontSize = 11.5.sp) })
                    }
                }
                SectionLabel("Liste")
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    lists.forEach { l ->
                        FilterChip(selected = listName == l, onClick = { listName = l }, label = { Text(l, fontSize = 11.5.sp) })
                    }
                }
                OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Tarih (YYYY-AA-GG)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isToday, onCheckedChange = { isToday = it })
                    Text("'Bugün' ekranında göster", fontSize = 13.sp)
                }
                SectionLabel("Alt Görevler (${subtasks.size})")
                subtasks.forEach { st ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("• ${st.title}", fontSize = 12.5.sp, modifier = Modifier.weight(1f))
                        IconButton(onClick = { subtasks = subtasks.filterNot { it.id == st.id } }, modifier = Modifier.size(22.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newSub, onValueChange = { newSub = it }, placeholder = { Text("Alt görev...", fontSize = 12.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                    FilledTonalButton(onClick = {
                        if (newSub.isNotBlank()) {
                            subtasks = subtasks + SubTask(idGenerator(), newSub.trim(), false)
                            newSub = ""
                        }
                    }) { Text("+") }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isNotBlank()) onSave(title, desc, listName, priority, status, dueDate, isToday, subtasks)
            }) { Text("Kaydet") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}
