package com.notora.app.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.random.Random

class NotoraState {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
        encodeDefaults = true
    }

    var workspace by mutableStateOf(loadInitial())
        private set

    var selectedNoteId by mutableStateOf<String?>(workspace.notes.firstOrNull()?.id)

    // Desktop floating widget window toggles (runtime session state)
    var showPomodoroWidget by mutableStateOf(false)
    var showStreakWidget by mutableStateOf(false)
    var showTasksWidget by mutableStateOf(false)
    var isPdfFullscreen by mutableStateOf(false)
    var isWordFullscreen by mutableStateOf(false)
    var activePdfDocId by mutableStateOf<String?>(null)
    var activeNotificationBanner by mutableStateOf<Pair<String, String>?>(null)

    // Runtime Redo stacks (cleared when new stroke is drawn)
    private var noteRedoStacks by mutableStateOf<Map<String, List<DrawStroke>>>(emptyMap())
    private var wordRedoStacks by mutableStateOf<Map<String, List<DrawStroke>>>(emptyMap())
    private var pdfRedoStacks by mutableStateOf<Map<String, List<DrawStroke>>>(emptyMap())

    fun canRedoNoteDrawing(noteId: String): Boolean = noteRedoStacks[noteId].orEmpty().isNotEmpty()
    fun canRedoWordStroke(noteId: String): Boolean = wordRedoStacks[noteId].orEmpty().isNotEmpty()
    fun canRedoPdfStroke(docId: String, pageIndex: Int): Boolean = pdfRedoStacks["$docId:$pageIndex"].orEmpty().isNotEmpty()

    private fun loadInitial(): WorkspaceData {
        // 1. Try primary workspace JSON
        val raw = LocalStorage.loadRawJson()
        if (!raw.isNullOrBlank()) {
            try {
                val decoded = json.decodeFromString<WorkspaceData>(raw)
                // Save a lightweight automatic daily snapshot (rotates last 7 days)
                LocalStorage.saveDailyAutoSnapshot(todayIso(), raw)
                return decoded
            } catch (_: Exception) {
                // NEVER overwrite a non-empty file silently! Quarantine original bytes first.
                LocalStorage.quarantineCorruptFile()
            }
        }

        // 2. Try rolling automatic backup (.bak.json)
        val bak = LocalStorage.loadBackupJson()
        if (!bak.isNullOrBlank()) {
            try {
                val recovered = json.decodeFromString<WorkspaceData>(bak)
                persist(recovered)
                return recovered
            } catch (_: Exception) {
            }
        }

        // 3. Brand-new install (neither primary nor backup existed) -> create clean workspace
        val initial = SampleData.createInitialWorkspace()
        if (raw.isNullOrBlank()) {
            persist(initial)
        }
        return initial
    }

    private fun persist(data: WorkspaceData) {
        try { LocalStorage.saveRawJson(json.encodeToString(data)) } catch (_: Exception) {}
    }

    private fun update(transform: (WorkspaceData) -> WorkspaceData) {
        val updated = transform(workspace)
        workspace = updated
        persist(updated)
    }

    fun newId(prefix: String): String =
        "${prefix}-${Clock.System.now().toEpochMilliseconds()}-${Random.nextInt(1000, 9999)}"

    fun todayIso(): String =
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()

    // --- General Settings ---
    fun toggleDarkTheme() = update { it.copy(darkTheme = !it.darkTheme) }
    fun updateUserName(name: String) = update { it.copy(userName = name.trim()) }
    fun toggleWeekendInUniversity() = update { it.copy(showWeekendInUniversity = !it.showWeekendInUniversity) }
    fun exportJsonBackup(): String = LocalStorage.exportBackup(json.encodeToString(workspace))
    fun exportRawJsonString(): String = json.encodeToString(workspace)

    fun importRawJsonString(raw: String): Boolean {
        return try {
            val decoded = json.decodeFromString<WorkspaceData>(raw.trim())
            workspace = decoded
            selectedNoteId = decoded.notes.firstOrNull()?.id
            persist(decoded)
            true
        } catch (_: Exception) { false }
    }

    fun importJsonBackup(path: String): Boolean {
        val raw = LocalStorage.importBackup(path) ?: return false
        return importRawJsonString(raw)
    }

    fun clearAllWorkspaceData() {
        val keepDark = workspace.darkTheme
        val fresh = SampleData.createInitialWorkspace(darkTheme = keepDark)
        workspace = fresh
        selectedNoteId = null
        showPomodoroWidget = false
        showStreakWidget = false
        showTasksWidget = false
        persist(fresh)
    }

    // --- Notes + Templates + Drawing Canvas ---
    fun createNote(
        title: String,
        icon: String = "",
        category: String = "Genel",
        colorHex: Long = 0xFF6366F1,
        template: NoteTemplate = NoteTemplate.BLANK,
        coverImageKey: String = template.coverKey
    ): String {
        val id = newId("note")
        val now = Clock.System.now().toEpochMilliseconds()
        val blocks = when (template) {
            NoteTemplate.BLANK -> listOf(NoteBlock(newId("blk"), BlockType.PARAGRAPH, ""))
            NoteTemplate.CORNELL -> listOf(
                NoteBlock(newId("blk"), BlockType.CALLOUT, "Ders / Konu: ${title.ifBlank { "Konu Adı" }} • Tarih: ${todayIso()}"),
                NoteBlock(newId("blk"), BlockType.HEADING_2, "Anahtar Kavramlar & Aktif Hatırlama"),
                NoteBlock(newId("blk"), BlockType.TOGGLE, "Sınavda çıkabilecek kritik soru nedir?", false, "Cevabını buraya yaz ve çalışırken gizleyip kendini test et..."),
                NoteBlock(newId("blk"), BlockType.BULLET, "Temel tanım veya formül..."),
                NoteBlock(newId("blk"), BlockType.DIVIDER, ""),
                NoteBlock(newId("blk"), BlockType.HEADING_2, "Ders Notları"),
                NoteBlock(newId("blk"), BlockType.PARAGRAPH, "Ders sırasında alınan detaylı açıklamalar..."),
                NoteBlock(newId("blk"), BlockType.DIVIDER, ""),
                NoteBlock(newId("blk"), BlockType.HEADING_2, "Kendi Cümlelerinle Özet"),
                NoteBlock(newId("blk"), BlockType.QUOTE, "Bu dersten aklımda kalan en önemli 2-3 cümle...")
            )
            NoteTemplate.WEEKLY_REVIEW -> listOf(
                NoteBlock(newId("blk"), BlockType.HEADING_1, "Haftalık Değerlendirme"),
                NoteBlock(newId("blk"), BlockType.HEADING_2, "Bu Haftanın Kazanımları"),
                NoteBlock(newId("blk"), BlockType.BULLET, "En iyi giden şey:"),
                NoteBlock(newId("blk"), BlockType.TOGGLE, "Neyi daha iyi yapabilirim?", false, "Gelecek hafta odaklanacağın tek temel iyileştirme..."),
                NoteBlock(newId("blk"), BlockType.HEADING_2, "Gelecek Hafta Öncelikleri"),
                NoteBlock(newId("blk"), BlockType.TODO, "Ana hedef 1", false),
                NoteBlock(newId("blk"), BlockType.TODO, "Ana hedef 2", false)
            )
            NoteTemplate.PROJECT_PLAN -> listOf(
                NoteBlock(newId("blk"), BlockType.CALLOUT, "Proje Hedefi ve Teslim Tarihi: "),
                NoteBlock(newId("blk"), BlockType.HEADING_2, "Aşamalar"),
                NoteBlock(newId("blk"), BlockType.TODO, "Araştırma ve tasarım", false),
                NoteBlock(newId("blk"), BlockType.TODO, "Geliştirme ve test", false),
                NoteBlock(newId("blk"), BlockType.TODO, "Sunum ve teslim", false),
                NoteBlock(newId("blk"), BlockType.TOGGLE, "Riskler ve Notlar", false, "Olası engeller ve çözüm planı...")
            )
            NoteTemplate.BOOK_SUMMARY -> listOf(
                NoteBlock(newId("blk"), BlockType.CALLOUT, "Yazar / Kaynak: "),
                NoteBlock(newId("blk"), BlockType.HEADING_2, "Ana Fikirler"),
                NoteBlock(newId("blk"), BlockType.BULLET, "1. Temel çıkarım"),
                NoteBlock(newId("blk"), BlockType.TOGGLE, "Kitaptan Kendime Sorular", false, "Bu fikri hayatımda nasıl uygulayabilirim?"),
                NoteBlock(newId("blk"), BlockType.QUOTE, "Unutmak istemediğim cümle...")
            )
            NoteTemplate.WORKOUT_LOG -> listOf(
                NoteBlock(newId("blk"), BlockType.CALLOUT, "Antrenman Günü • Hedef Kalori & Protein"),
                NoteBlock(newId("blk"), BlockType.HEADING_2, "Ana Hareketler & PR"),
                NoteBlock(newId("blk"), BlockType.TODO, "Isınma ve mobilite (10 dk)", false),
                NoteBlock(newId("blk"), BlockType.TODO, "Ana bileşik egzersizler", false),
                NoteBlock(newId("blk"), BlockType.PARAGRAPH, "Enerji seviyesi ve form notları...")
            )
        }
        val page = NotePage(
            id = id,
            title = title.ifBlank { if (template == NoteTemplate.BLANK) "Adsız Belge" else template.label },
            icon = icon,
            category = category.ifBlank { "Genel" },
            coverColorHex = colorHex,
            coverImageKey = coverImageKey,
            paperStyle = if (template == NoteTemplate.CORNELL) PaperStyle.LINED else PaperStyle.DOT_GRID,
            isWordDocument = (template == NoteTemplate.BLANK),
            wordDoc = WordDocumentData(),
            isFavorite = false,
            updatedAtEpochMs = now,
            blocks = blocks,
            drawings = emptyList()
        )
        update { it.copy(notes = listOf(page) + it.notes) }
        selectedNoteId = id
        return id
    }

    fun exportNoteToMarkdown(page: NotePage): String {
        val sb = StringBuilder()
        sb.appendLine("# ${page.title}")
        sb.appendLine()
        if (page.isWordDocument || page.wordDoc.bodyText.isNotBlank()) {
            sb.appendLine(page.wordDoc.bodyText)
            page.wordDoc.tables.forEach { tbl ->
                sb.appendLine()
                tbl.rows.forEachIndexed { rIdx, row ->
                    sb.appendLine("| " + row.joinToString(" | ") + " |")
                    if (rIdx == 0) sb.appendLine("| " + row.joinToString(" | ") { "---" } + " |")
                }
            }
            return sb.toString().trim()
        }
        page.blocks.forEach { b ->
            when (b.type) {
                BlockType.HEADING_1 -> sb.appendLine("# ${b.content}")
                BlockType.HEADING_2 -> sb.appendLine("## ${b.content}")
                BlockType.PARAGRAPH -> sb.appendLine(b.content)
                BlockType.TODO -> sb.appendLine("- [${if (b.checked) "x" else " "}] ${b.content}")
                BlockType.BULLET -> sb.appendLine("- ${b.content}")
                BlockType.CALLOUT -> sb.appendLine("> Not: ${b.content}")
                BlockType.QUOTE -> sb.appendLine("> ${b.content}")
                BlockType.CODE -> sb.appendLine("```\n${b.content}\n```")
                BlockType.TOGGLE -> sb.appendLine("<details><summary>${b.content}</summary>\n\n${b.detail}\n</details>")
                BlockType.DIVIDER -> sb.appendLine("---")
            }
            sb.appendLine()
        }
        return sb.toString().trim()
    }

    fun updateNoteMeta(noteId: String, title: String, icon: String, category: String, colorHex: Long, coverImageKey: String? = null) {
        val now = Clock.System.now().toEpochMilliseconds()
        update { ws ->
            ws.copy(notes = ws.notes.map { n ->
                if (n.id == noteId) n.copy(
                    title = title, icon = icon, category = category, coverColorHex = colorHex,
                    coverImageKey = coverImageKey ?: n.coverImageKey, updatedAtEpochMs = now
                ) else n
            })
        }
    }

    fun updateNotePaperStyle(noteId: String, style: PaperStyle) {
        update { ws ->
            ws.copy(notes = ws.notes.map { n ->
                if (n.id == noteId) n.copy(paperStyle = style) else n
            })
        }
    }

    // --- Word Document Studio (Rich Text + Floating Draggable/Resizable Images + Tables) ---
    fun updateWordDoc(noteId: String, transform: (WordDocumentData) -> WordDocumentData) {
        val now = Clock.System.now().toEpochMilliseconds()
        update { ws ->
            ws.copy(notes = ws.notes.map { n ->
                if (n.id == noteId) n.copy(wordDoc = transform(n.wordDoc), updatedAtEpochMs = now) else n
            })
        }
    }

    fun addWordFloatingImage(noteId: String, filePath: String) {
        val existingCount = workspace.notes.firstOrNull { it.id == noteId }?.wordDoc?.floatingImages?.size ?: 0
        val img = WordFloatingImage(
            id = newId("wimg"),
            filePath = filePath,
            xDp = (44f + (existingCount % 3) * 28f),
            yDp = (110f + existingCount * 36f),
            widthDp = 250f,
            heightDp = 180f
        )
        updateWordDoc(noteId) { it.copy(floatingImages = it.floatingImages + img) }
    }

    fun updateWordFloatingImage(noteId: String, updated: WordFloatingImage) {
        updateWordDoc(noteId) { doc ->
            doc.copy(floatingImages = doc.floatingImages.map { if (it.id == updated.id) updated else it })
        }
    }

    fun deleteWordFloatingImage(noteId: String, imageId: String) {
        updateWordDoc(noteId) { doc ->
            doc.copy(floatingImages = doc.floatingImages.filterNot { it.id == imageId })
        }
    }

    fun addWordTable(noteId: String, rowCount: Int = 3, colCount: Int = 3) {
        val r = rowCount.coerceIn(2, 10)
        val c = colCount.coerceIn(2, 6)
        val rows = List(r) { rIdx ->
            List(c) { cIdx -> if (rIdx == 0) "Başlık ${cIdx + 1}" else "" }
        }
        val tbl = WordTableData(id = newId("wtbl"), rows = rows)
        updateWordDoc(noteId) { it.copy(tables = it.tables + tbl) }
    }

    fun updateWordTable(noteId: String, updated: WordTableData) {
        updateWordDoc(noteId) { doc ->
            doc.copy(tables = doc.tables.map { if (it.id == updated.id) updated else it })
        }
    }

    fun deleteWordTable(noteId: String, tableId: String) {
        updateWordDoc(noteId) { doc ->
            doc.copy(tables = doc.tables.filterNot { it.id == tableId })
        }
    }

    fun addWordStroke(noteId: String, stroke: DrawStroke) {
        if (stroke.points.size < 2) return
        wordRedoStacks = wordRedoStacks - noteId
        updateWordDoc(noteId) { doc -> doc.copy(drawings = doc.drawings + stroke) }
    }

    fun undoWordStroke(noteId: String) {
        val cur = workspace.notes.firstOrNull { it.id == noteId }?.wordDoc?.drawings.orEmpty()
        val removed = cur.lastOrNull() ?: return
        wordRedoStacks = wordRedoStacks + (noteId to (wordRedoStacks[noteId].orEmpty() + removed))
        updateWordDoc(noteId) { doc -> doc.copy(drawings = doc.drawings.dropLast(1)) }
    }

    fun redoWordStroke(noteId: String) {
        val stack = wordRedoStacks[noteId].orEmpty()
        val restored = stack.lastOrNull() ?: return
        wordRedoStacks = wordRedoStacks + (noteId to stack.dropLast(1))
        updateWordDoc(noteId) { doc -> doc.copy(drawings = doc.drawings + restored) }
    }

    fun eraseWordStrokeNear(noteId: String, nx: Float, ny: Float, radius: Float = 0.04f) {
        updateWordDoc(noteId) { doc ->
            val filtered = doc.drawings.filterNot { st ->
                st.points.any { pt ->
                    val dx = pt.x - nx
                    val dy = pt.y - ny
                    (dx * dx + dy * dy) <= radius * radius
                }
            }
            if (filtered.size != doc.drawings.size) doc.copy(drawings = filtered) else doc
        }
    }

    fun clearWordDrawings(noteId: String) {
        wordRedoStacks = wordRedoStacks - noteId
        updateWordDoc(noteId) { doc -> doc.copy(drawings = emptyList()) }
    }

    fun addDrawingStroke(noteId: String, stroke: DrawStroke) {
        if (stroke.points.size < 2) return
        val now = Clock.System.now().toEpochMilliseconds()
        noteRedoStacks = noteRedoStacks - noteId
        update { ws ->
            ws.copy(notes = ws.notes.map { n ->
                if (n.id == noteId) n.copy(drawings = n.drawings + stroke, updatedAtEpochMs = now) else n
            })
        }
    }

    fun undoDrawingStroke(noteId: String) {
        val target = workspace.notes.firstOrNull { it.id == noteId } ?: return
        val removed = target.drawings.lastOrNull() ?: return
        noteRedoStacks = noteRedoStacks + (noteId to (noteRedoStacks[noteId].orEmpty() + removed))
        update { ws ->
            ws.copy(notes = ws.notes.map { n ->
                if (n.id == noteId && n.drawings.isNotEmpty()) n.copy(drawings = n.drawings.dropLast(1)) else n
            })
        }
    }

    fun redoDrawingStroke(noteId: String) {
        val stack = noteRedoStacks[noteId].orEmpty()
        val restored = stack.lastOrNull() ?: return
        noteRedoStacks = noteRedoStacks + (noteId to stack.dropLast(1))
        val now = Clock.System.now().toEpochMilliseconds()
        update { ws ->
            ws.copy(notes = ws.notes.map { n ->
                if (n.id == noteId) n.copy(drawings = n.drawings + restored, updatedAtEpochMs = now) else n
            })
        }
    }

    fun clearDrawings(noteId: String) {
        noteRedoStacks = noteRedoStacks - noteId
        update { ws ->
            ws.copy(notes = ws.notes.map { n -> if (n.id == noteId) n.copy(drawings = emptyList()) else n })
        }
    }

    fun addNoteImage(noteId: String, filePath: String, displayMode: ImageDisplayMode = ImageDisplayMode.FULL_PAGE, caption: String = "") {
        val now = Clock.System.now().toEpochMilliseconds()
        val img = NoteImageAttachment(newId("img"), filePath, caption, displayMode)
        update { ws ->
            ws.copy(notes = ws.notes.map { n ->
                if (n.id == noteId) n.copy(images = n.images + img, updatedAtEpochMs = now) else n
            })
        }
    }

    fun toggleNoteImageMode(noteId: String, imageId: String) {
        update { ws ->
            ws.copy(notes = ws.notes.map { n ->
                if (n.id == noteId) n.copy(images = n.images.map { img ->
                    if (img.id == imageId) img.copy(
                        displayMode = if (img.displayMode == ImageDisplayMode.FULL_PAGE) ImageDisplayMode.POPUP_CHIP else ImageDisplayMode.FULL_PAGE
                    ) else img
                }) else n
            })
        }
    }

    fun updateNoteImageCaption(noteId: String, imageId: String, caption: String) {
        update { ws ->
            ws.copy(notes = ws.notes.map { n ->
                if (n.id == noteId) n.copy(images = n.images.map { img ->
                    if (img.id == imageId) img.copy(caption = caption) else img
                }) else n
            })
        }
    }

    fun deleteNoteImage(noteId: String, imageId: String) {
        update { ws ->
            ws.copy(notes = ws.notes.map { n ->
                if (n.id == noteId) n.copy(images = n.images.filterNot { it.id == imageId }) else n
            })
        }
    }

    fun toggleNoteFavorite(noteId: String) {
        update { ws -> ws.copy(notes = ws.notes.map { if (it.id == noteId) it.copy(isFavorite = !it.isFavorite) else it }) }
    }

    fun deleteNote(noteId: String) {
        update { ws -> ws.copy(notes = ws.notes.filterNot { it.id == noteId }) }
        if (selectedNoteId == noteId) selectedNoteId = workspace.notes.firstOrNull()?.id
    }

    fun addBlock(noteId: String, type: BlockType, content: String = "") {
        val now = Clock.System.now().toEpochMilliseconds()
        val newBlock = NoteBlock(newId("blk"), type, content, false)
        update { ws ->
            ws.copy(notes = ws.notes.map { n -> if (n.id == noteId) n.copy(blocks = n.blocks + newBlock, updatedAtEpochMs = now) else n })
        }
    }

    fun updateBlock(
        noteId: String,
        blockId: String,
        content: String? = null,
        checked: Boolean? = null,
        type: BlockType? = null,
        detail: String? = null
    ) {
        val now = Clock.System.now().toEpochMilliseconds()
        update { ws ->
            ws.copy(notes = ws.notes.map { n ->
                if (n.id == noteId) {
                    n.copy(updatedAtEpochMs = now, blocks = n.blocks.map { b ->
                        if (b.id == blockId) b.copy(
                            content = content ?: b.content,
                            checked = checked ?: b.checked,
                            type = type ?: b.type,
                            detail = detail ?: b.detail
                        ) else b
                    })
                } else n
            })
        }
    }

    fun moveBlock(noteId: String, blockId: String, up: Boolean) {
        update { ws ->
            ws.copy(notes = ws.notes.map { n ->
                if (n.id == noteId) {
                    val list = n.blocks.toMutableList()
                    val idx = list.indexOfFirst { it.id == blockId }
                    if (idx >= 0) {
                        val target = if (up) idx - 1 else idx + 1
                        if (target in list.indices) {
                            val item = list.removeAt(idx)
                            list.add(target, item)
                        }
                    }
                    n.copy(blocks = list)
                } else n
            })
        }
    }

    fun deleteBlock(noteId: String, blockId: String) {
        update { ws ->
            ws.copy(notes = ws.notes.map { n -> if (n.id == noteId) n.copy(blocks = n.blocks.filterNot { it.id == blockId }) else n })
        }
    }

    // --- Todos ---
    fun addTodoList(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        update { ws -> if (ws.todoLists.any { it.equals(clean, ignoreCase = true) }) ws else ws.copy(todoLists = ws.todoLists + clean) }
    }

    fun addTodo(title: String, description: String, listName: String, priority: TaskPriority, dueDateIso: String, isToday: Boolean, status: TaskStatus = TaskStatus.TODO, subtasks: List<SubTask> = emptyList()) {
        if (title.isBlank()) return
        val item = TodoItem(newId("todo"), title.trim(), description.trim(), listName.ifBlank { "Genel" }, priority, status, dueDateIso.trim(), isToday, status == TaskStatus.DONE, subtasks, Clock.System.now().toEpochMilliseconds())
        update { ws ->
            val lists = if (ws.todoLists.contains(item.listName)) ws.todoLists else ws.todoLists + item.listName
            ws.copy(todoLists = lists, todos = listOf(item) + ws.todos)
        }
    }

    fun updateTodo(updated: TodoItem) {
        val synced = updated.copy(
            completed = updated.status == TaskStatus.DONE || updated.completed,
            status = if (updated.completed) TaskStatus.DONE else if (updated.status == TaskStatus.DONE) TaskStatus.TODO else updated.status
        )
        update { ws -> ws.copy(todos = ws.todos.map { if (it.id == synced.id) synced else it }) }
    }

    fun setTodoStatus(id: String, status: TaskStatus) {
        update { ws -> ws.copy(todos = ws.todos.map { if (it.id == id) it.copy(status = status, completed = status == TaskStatus.DONE) else it }) }
    }

    fun toggleTodo(id: String) {
        update { ws ->
            ws.copy(todos = ws.todos.map {
                if (it.id == id) {
                    val nextCompleted = !it.completed
                    it.copy(completed = nextCompleted, status = if (nextCompleted) TaskStatus.DONE else TaskStatus.TODO)
                } else it
            })
        }
    }

    fun toggleSubTask(todoId: String, subTaskId: String) {
        update { ws ->
            ws.copy(todos = ws.todos.map { t ->
                if (t.id == todoId) t.copy(subtasks = t.subtasks.map { s -> if (s.id == subTaskId) s.copy(done = !s.done) else s }) else t
            })
        }
    }

    fun addSubTask(todoId: String, title: String) {
        if (title.isBlank()) return
        val st = SubTask(newId("sub"), title.trim(), false)
        update { ws -> ws.copy(todos = ws.todos.map { t -> if (t.id == todoId) t.copy(subtasks = t.subtasks + st) else t }) }
    }

    fun toggleTodoToday(id: String) = update { ws -> ws.copy(todos = ws.todos.map { if (it.id == id) it.copy(isToday = !it.isToday) else it }) }
    fun deleteTodo(id: String) = update { ws -> ws.copy(todos = ws.todos.filterNot { it.id == id }) }

    // --- Study Planner ---
    fun addStudyBlock(block: StudyBlock) = update { ws -> ws.copy(studyBlocks = (ws.studyBlocks + block).sortedWith(compareBy({ it.dateIso }, { it.startTime }))) }
    fun updateStudyBlock(block: StudyBlock) = update { ws -> ws.copy(studyBlocks = ws.studyBlocks.map { if (it.id == block.id) block else it }.sortedWith(compareBy({ it.dateIso }, { it.startTime }))) }
    fun toggleStudyBlock(id: String) = update { ws -> ws.copy(studyBlocks = ws.studyBlocks.map { if (it.id == id) it.copy(completed = !it.completed) else it }) }
    fun deleteStudyBlock(id: String) = update { ws -> ws.copy(studyBlocks = ws.studyBlocks.filterNot { it.id == id }) }

    // --- University ---
    fun addCourse(course: UniversityCourse) = update { ws -> ws.copy(courses = (ws.courses + course).sortedWith(compareBy({ it.day.isoNumber }, { it.startTime }))) }
    fun updateCourse(course: UniversityCourse) = update { ws -> ws.copy(courses = ws.courses.map { if (it.id == course.id) course else it }.sortedWith(compareBy({ it.day.isoNumber }, { it.startTime }))) }
    fun updateCourseGrade(courseId: String, grade: LetterGrade) = update { ws ->
        ws.copy(courses = ws.courses.map {
            if (it.id == courseId) it.copy(expectedGrade = grade, midtermScore = "", finalScore = "") else it
        })
    }

    fun updateCourseExamScores(courseId: String, midterm: String, finalExam: String) = update { ws ->
        ws.copy(courses = ws.courses.map { c ->
            if (c.id == courseId) {
                val updated = c.copy(midtermScore = midterm, finalScore = finalExam)
                updated.copy(expectedGrade = updated.effectiveLetterGrade())
            } else c
        })
    }
    fun adjustAbsence(courseId: String, delta: Int) = update { ws -> ws.copy(courses = ws.courses.map { c -> if (c.id == courseId) c.copy(absencesUsed = (c.absencesUsed + delta).coerceIn(0, 30)) else c }) }
    fun deleteCourse(id: String) = update { ws -> ws.copy(courses = ws.courses.filterNot { it.id == id }) }

    // --- Quit Trackers & Daily Habits ---
    fun addQuitTracker(title: String, icon: String, motivation: String, goalDays: Int, colorHex: Long, initialDaysOffset: Int = 0) {
        if (title.isBlank()) return
        val nowMs = Clock.System.now().toEpochMilliseconds()
        val startMs = nowMs - (initialDaysOffset.coerceAtLeast(0) * 86_400_000L)
        val tracker = QuitTracker(newId("quit"), title.trim(), icon.ifBlank { "🛡️" }, motivation.trim(), startMs, goalDays.coerceIn(1, 3650), initialDaysOffset.coerceAtLeast(0) * 86400L, colorHex)
        update { ws -> ws.copy(quitTrackers = listOf(tracker) + ws.quitTrackers) }
    }

    fun updateQuitTracker(tracker: QuitTracker) = update { ws -> ws.copy(quitTrackers = ws.quitTrackers.map { if (it.id == tracker.id) tracker else it }) }

    fun resetQuitTracker(id: String, note: String) {
        val nowMs = Clock.System.now().toEpochMilliseconds()
        update { ws ->
            ws.copy(quitTrackers = ws.quitTrackers.map { q ->
                if (q.id == id) {
                    val elapsedSec = ((nowMs - q.startedAtEpochMs) / 1000L).coerceAtLeast(0L)
                    val newBest = maxOf(q.bestStreakSeconds, elapsedSec)
                    q.copy(startedAtEpochMs = nowMs, bestStreakSeconds = newBest, resetHistory = listOf(HabitResetLog(nowMs, elapsedSec, note.trim())) + q.resetHistory.take(19))
                } else q
            })
        }
    }

    fun deleteQuitTracker(id: String) = update { ws -> ws.copy(quitTrackers = ws.quitTrackers.filterNot { it.id == id }) }

    fun addDailyHabit(title: String, icon: String, colorHex: Long, targetPerWeek: Int) {
        if (title.isBlank()) return
        update { ws -> ws.copy(dailyHabits = ws.dailyHabits + DailyHabit(newId("dh"), title.trim(), icon.ifBlank { "✨" }, colorHex, targetPerWeek.coerceIn(1, 7))) }
    }

    fun toggleDailyHabitDate(habitId: String, dateIso: String) {
        update { ws ->
            ws.copy(dailyHabits = ws.dailyHabits.map { h ->
                if (h.id == habitId) {
                    val next = if (h.completedDatesIso.contains(dateIso)) h.completedDatesIso - dateIso else h.completedDatesIso + dateIso
                    h.copy(completedDatesIso = next.distinct().sorted())
                } else h
            })
        }
    }

    fun deleteDailyHabit(habitId: String) = update { ws -> ws.copy(dailyHabits = ws.dailyHabits.filterNot { it.id == habitId }) }

    // --- Exams ---
    fun addExam(exam: ExamEvent) = update { ws -> ws.copy(exams = (ws.exams + exam).sortedBy { it.dateIso }) }
    fun updateExam(exam: ExamEvent) = update { ws -> ws.copy(exams = ws.exams.map { if (it.id == exam.id) exam else it }.sortedBy { it.dateIso }) }
    fun toggleExamCompleted(id: String) = update { ws -> ws.copy(exams = ws.exams.map { if (it.id == id) it.copy(completed = !it.completed) else it }) }
    fun deleteExam(id: String) = update { ws -> ws.copy(exams = ws.exams.filterNot { it.id == id }) }

    // --- Daily Check-In & Focus ---
    fun saveDailyCheckIn(mood: MoodLevel, note: String) {
        val today = todayIso()
        update { ws ->
            val existing = ws.checkIns.firstOrNull { it.dateIso == today }
            ws.copy(checkIns = listOf(DailyCheckIn(today, mood, note.trim(), existing?.focusMinutes ?: 0)) + ws.checkIns.filterNot { it.dateIso == today })
        }
    }

    fun recordFocusSession(durationMinutes: Int, label: String) {
        val today = todayIso()
        val log = FocusSessionLog(newId("focus"), today, durationMinutes, label.ifBlank { "Odaklanma Oturumu" }, Clock.System.now().toEpochMilliseconds())
        update { ws ->
            val existing = ws.checkIns.firstOrNull { it.dateIso == today }
            val updatedCheckIn = (existing ?: DailyCheckIn(today)).copy(focusMinutes = (existing?.focusMinutes ?: 0) + durationMinutes)
            ws.copy(focusLogs = listOf(log) + ws.focusLogs.take(99), checkIns = listOf(updatedCheckIn) + ws.checkIns.filterNot { it.dateIso == today })
        }
    }

    // --- Fitness & Health ---
    fun updateFitnessProfile(profile: FitnessProfile) = update { it.copy(fitnessProfile = profile) }

    fun adjustTodayWater(deltaMl: Int) {
        val today = todayIso()
        update { ws ->
            val cur = ws.fitnessProfile
            val base = if (cur.waterDateIso == today) cur.todayWaterMl else 0
            ws.copy(fitnessProfile = cur.copy(todayWaterMl = (base + deltaMl).coerceIn(0, 8000), waterDateIso = today))
        }
    }

    fun logWeight(weightKg: Double) {
        val today = todayIso()
        update { ws ->
            val updatedLogs = (ws.weightLogs.filterNot { it.dateIso == today } + WeightEntry(today, weightKg)).sortedBy { it.dateIso }
            ws.copy(fitnessProfile = ws.fitnessProfile.copy(weightKg = weightKg), weightLogs = updatedLogs)
        }
    }

    fun addWorkout(ex: WorkoutExercise) = update { ws -> ws.copy(workouts = ws.workouts + ex) }
    fun toggleWorkout(id: String) = update { ws -> ws.copy(workouts = ws.workouts.map { if (it.id == id) it.copy(completed = !it.completed) else it }) }
    fun deleteWorkout(id: String) = update { ws -> ws.copy(workouts = ws.workouts.filterNot { it.id == id }) }

    // --- Budget & Finance ---
    fun updateMonthlyBudgetLimit(limit: Double) = update { it.copy(monthlyBudgetLimit = limit.coerceAtLeast(100.0)) }

    fun addTransaction(tx: BudgetTransaction) = update { ws ->
        ws.copy(transactions = (listOf(tx) + ws.transactions).sortedByDescending { it.dateIso })
    }

    fun deleteTransaction(id: String) = update { ws -> ws.copy(transactions = ws.transactions.filterNot { it.id == id }) }

    fun addSubscription(sub: SubscriptionItem) = update { ws -> ws.copy(subscriptions = ws.subscriptions + sub) }

    fun toggleSubscriptionActive(id: String) = update { ws ->
        ws.copy(subscriptions = ws.subscriptions.map { if (it.id == id) it.copy(active = !it.active) else it })
    }

    fun deleteSubscription(id: String) = update { ws -> ws.copy(subscriptions = ws.subscriptions.filterNot { it.id == id }) }

    // --- Sticky Notes (Post-it & Desktop Widgets) ---
    fun addStickyNote(title: String = "Yeni Post-it", content: String = "", colorHex: Long = 0xFFFEF08A, openWidget: Boolean = false): String {
        val id = newId("sticky")
        val note = StickyNote(id, title, content, colorHex, openWidget)
        update { ws -> ws.copy(stickyNotes = listOf(note) + ws.stickyNotes) }
        return id
    }

    fun updateStickyNote(note: StickyNote) = update { ws ->
        ws.copy(stickyNotes = ws.stickyNotes.map { if (it.id == note.id) note else it })
    }

    fun toggleStickyDesktopWidget(id: String) = update { ws ->
        ws.copy(stickyNotes = ws.stickyNotes.map { if (it.id == id) it.copy(openAsDesktopWidget = !it.openAsDesktopWidget) else it })
    }

    fun deleteStickyNote(id: String) = update { ws ->
        ws.copy(stickyNotes = ws.stickyNotes.filterNot { it.id == id })
    }

    // --- Notifications & Reminders ---
    fun notifyNow(title: String, message: String) {
        activeNotificationBanner = title to message
        PlatformServices.sendNotification(title, message)
    }

    fun addReminder(
        title: String,
        message: String,
        dateIso: String,
        timeHHmm: String,
        repeatDaily: Boolean,
        category: String
    ) {
        if (title.isBlank()) return
        val item = ReminderItem(
            id = newId("rem"),
            title = title.trim(),
            message = message.trim(),
            dateIso = dateIso.trim().ifBlank { todayIso() },
            timeHHmm = timeHHmm.trim().ifBlank { "09:00" },
            repeatDaily = repeatDaily,
            category = category.ifBlank { "Genel" },
            enabled = true
        )
        update { ws -> ws.copy(reminders = (listOf(item) + ws.reminders).sortedBy { it.timeHHmm }) }
        PlatformServices.scheduleReminderNotification(item)
    }

    fun toggleReminder(id: String) {
        var toggled: ReminderItem? = null
        update { ws ->
            ws.copy(reminders = ws.reminders.map { r ->
                if (r.id == id) {
                    val next = r.copy(enabled = !r.enabled)
                    toggled = next
                    next
                } else r
            })
        }
        toggled?.let {
            if (it.enabled) PlatformServices.scheduleReminderNotification(it)
            else PlatformServices.cancelReminderNotification(it.id)
        }
    }

    fun deleteReminder(id: String) {
        PlatformServices.cancelReminderNotification(id)
        update { ws -> ws.copy(reminders = ws.reminders.filterNot { it.id == id }) }
    }

    // --- Contextual Smart Module Notifications ---
    fun updateModuleNotifications(transform: (ModuleNotificationsConfig) -> ModuleNotificationsConfig) {
        update { ws -> ws.copy(moduleNotifications = transform(ws.moduleNotifications)) }
        syncNativeModuleAlarms()
    }

    fun syncNativeModuleAlarms() {
        val cfg = workspace.moduleNotifications
        val today = todayIso()
        // Schedule Android AlarmManager daily alarms for enabled module toggles
        if (cfg.habitDailyReminderEnabled) {
            PlatformServices.scheduleReminderNotification(
                ReminderItem("mod_habit_daily", "Alışkanlık Kontrolü", "Bugünkü alışkanlıklarını işaretlemeyi ve serini korumayı unutma!", today, cfg.habitDailyTime, repeatDaily = true, category = "Alışkanlık", enabled = true)
            )
        } else {
            PlatformServices.cancelReminderNotification("mod_habit_daily")
        }
        if (cfg.tasksReminderEnabled) {
            PlatformServices.scheduleReminderNotification(
                ReminderItem("mod_tasks_daily", "Bugünkü Görevlerin", "Öncelikli görevlerini kontrol et ve güne planlı başla.", today, cfg.tasksReminderTime, repeatDaily = true, category = "Görevler", enabled = true)
            )
        } else {
            PlatformServices.cancelReminderNotification("mod_tasks_daily")
        }
        if (cfg.examReminderEnabled) {
            PlatformServices.scheduleReminderNotification(
                ReminderItem("mod_exam_daily", "Üniversite & Sınav Takibi", "Yaklaşan sınav ve ödev tarihlerini gözden geçir.", today, cfg.examReminderTime, repeatDaily = true, category = "Üniversite", enabled = true)
            )
        } else {
            PlatformServices.cancelReminderNotification("mod_exam_daily")
        }
    }

    fun checkAndFireSmartNotifications() {
        val nowInstant = Clock.System.now()
        val nowMs = nowInstant.toEpochMilliseconds()
        val nowDt = nowInstant.toLocalDateTime(TimeZone.currentSystemDefault())
        val today = nowDt.date.toString()
        val nowHHmm = "${nowDt.hour.toString().padStart(2, '0')}:${nowDt.minute.toString().padStart(2, '0')}"
        val cfg = workspace.moduleNotifications
        var nextCfg = cfg
        var changed = false

        // 1. Bağımlılık & Alışkanlık Kilometre Taşı Bildirimleri (1g, 2g, 3g, 1 hafta, 14g, 1 ay, 90g, 6 ay, 1 yıl)
        if (cfg.habitMilestonesEnabled && workspace.quitTrackers.isNotEmpty()) {
            val milestones = listOf(
                1 to "1. günü tamamladın! Harika bir başlangıç.",
                2 to "2. günü tamamladın! İrade kasın güçleniyor.",
                3 to "3. günü tamamladın! İlk kritik eşiği aştın.",
                7 to "1 hafta doldu! Tam 7 gündür serini koruyorsun.",
                14 to "2 hafta (14 gün) doldu! Yeni alışkanlık oturuyor.",
                30 to "1 ay doldu! 30 günlük harika bir başarı.",
                90 to "90 gün (3 ay) doldu! Kalıcı dönüşüm tamamlandı.",
                180 to "6 ay doldu! Yarım yıldır hedefindesin.",
                365 to "1 yıl doldu! Tam 365 gündür kendi rekorunu yazıyorsun."
            )
            val fired = nextCfg.firedHabitMilestones.toMutableList()
            workspace.quitTrackers.forEach { tracker ->
                val elapsedDays = ((nowMs - tracker.startedAtEpochMs) / 86_400_000L).toInt()
                if (elapsedDays >= 1) {
                    val highestReached = milestones.filter { elapsedDays >= it.first }.maxByOrNull { it.first }
                    if (highestReached != null) {
                        val key = "${tracker.id}:${tracker.startedAtEpochMs}:${highestReached.first}"
                        if (key !in fired) {
                            fired.add(key)
                            nextCfg = nextCfg.copy(firedHabitMilestones = fired.toList())
                            changed = true
                            notifyNow("${tracker.title} — ${highestReached.first}. Gün!", highestReached.second)
                        }
                    }
                }
            }
        }

        // 2. Su İçme Hatırlatıcısı ("Bugün su içtin mi?" — her N saatte)
        if (cfg.waterReminderEnabled) {
            val fp = workspace.fitnessProfile
            val todayWater = if (fp.waterDateIso == today) fp.todayWaterMl else 0
            val intervalMs = cfg.waterIntervalHours.coerceIn(1, 8) * 3_600_000L
            if (todayWater < fp.dailyWaterGoalMl && nowDt.hour in 8..22) {
                if (cfg.lastWaterNotifyMs == 0L || (nowMs - cfg.lastWaterNotifyMs) >= intervalMs) {
                    nextCfg = nextCfg.copy(lastWaterNotifyMs = nowMs)
                    changed = true
                    val remMl = (fp.dailyWaterGoalMl - todayWater).coerceAtLeast(0)
                    notifyNow("Bugün su içtin mi?", "Şu ana kadar $todayWater ml içtin. Günlük hedefe $remMl ml kaldı.")
                }
            }
        }

        // 3. Günlük Alışkanlık Hatırlatması
        if (cfg.habitDailyReminderEnabled && nowHHmm == cfg.habitDailyTime && nextCfg.lastDailyFiredKeys["habit"] != today) {
            val pending = workspace.dailyHabits.count { !it.completedDatesIso.contains(today) }
            nextCfg = nextCfg.copy(lastDailyFiredKeys = nextCfg.lastDailyFiredKeys + ("habit" to today))
            changed = true
            if (pending > 0 || workspace.quitTrackers.isNotEmpty()) {
                notifyNow("Alışkanlık Kontrolü", if (pending > 0) "Bugün işaretlenmeyi bekleyen $pending alışkanlığın var." else "Bağımlılık sayaçların harika ilerliyor!")
            }
        }

        // 4. Günlük Görevler Hatırlatması
        if (cfg.tasksReminderEnabled && nowHHmm == cfg.tasksReminderTime && nextCfg.lastDailyFiredKeys["tasks"] != today) {
            val openToday = workspace.todos.count { !it.completed && (it.isToday || it.dueDateIso == today) }
            nextCfg = nextCfg.copy(lastDailyFiredKeys = nextCfg.lastDailyFiredKeys + ("tasks" to today))
            changed = true
            if (openToday > 0) {
                notifyNow("Bugünkü Görevlerin", "Tamamlanmayı bekleyen $openToday görevin var.")
            }
        }

        // 5. Üniversite Sınav & Ödev Yaklaşım Bildirimi
        if (cfg.examReminderEnabled && nowHHmm == cfg.examReminderTime && nextCfg.lastDailyFiredKeys["exam"] != today) {
            val soonExams = workspace.exams.filter { !it.completed && it.dateIso >= today }.take(2)
            nextCfg = nextCfg.copy(lastDailyFiredKeys = nextCfg.lastDailyFiredKeys + ("exam" to today))
            changed = true
            if (soonExams.isNotEmpty()) {
                val first = soonExams.first()
                notifyNow("Yaklaşan ${first.type.label}", "${first.courseName} — ${first.title} (${first.dateIso})")
            }
        }

        // 6. Bütçe & Abonelik Uyarısı
        if (cfg.budgetAlertEnabled && nextCfg.lastDailyFiredKeys["budget"] != today) {
            val todayDay = nowDt.dayOfMonth
            val dueSubs = workspace.subscriptions.filter { it.active && it.billingDay == todayDay }
            val monthPrefix = today.take(7)
            val monthSpent = workspace.transactions.filter { it.type == TransactionType.EXPENSE && it.dateIso.startsWith(monthPrefix) }.sumOf { it.amount }
            val ratio = monthSpent / workspace.monthlyBudgetLimit.coerceAtLeast(1.0)
            if (dueSubs.isNotEmpty()) {
                nextCfg = nextCfg.copy(lastDailyFiredKeys = nextCfg.lastDailyFiredKeys + ("budget" to today))
                changed = true
                notifyNow("Abonelik Ödeme Günü", dueSubs.joinToString(", ") { it.name } + " bugün yenileniyor.")
            } else if (ratio >= 0.8) {
                nextCfg = nextCfg.copy(lastDailyFiredKeys = nextCfg.lastDailyFiredKeys + ("budget" to today))
                changed = true
                notifyNow("Bütçe Limiti Uyarısı", "Bu ay bütçe limitinin %${(ratio * 100).toInt()} kadarına ulaştın.")
            }
        }

        if (changed) {
            update { ws -> ws.copy(moduleNotifications = nextCfg) }
        }
    }

    fun checkAndFireDueReminders() {
        checkAndFireSmartNotifications()
    }

    // --- PDF Studio (Viewer, Annotator & Exporter) ---
    fun addPdfDocument(picked: PickedPdfResult): String {
        val id = newId("pdf")
        val doc = PdfDocumentItem(
            id = id,
            title = picked.title,
            filePath = picked.filePath,
            pageCount = picked.pageCount.coerceAtLeast(1),
            lastPageIndex = 0,
            addedAtEpochMs = Clock.System.now().toEpochMilliseconds()
        )
        update { ws -> ws.copy(pdfDocuments = listOf(doc) + ws.pdfDocuments) }
        return id
    }

    fun updatePdfLastPage(docId: String, pageIndex: Int) {
        update { ws ->
            ws.copy(pdfDocuments = ws.pdfDocuments.map { d ->
                if (d.id == docId) d.copy(lastPageIndex = pageIndex.coerceIn(0, (d.pageCount - 1).coerceAtLeast(0))) else d
            })
        }
    }

    fun togglePdfBookmark(docId: String, pageIndex: Int) {
        update { ws ->
            ws.copy(pdfDocuments = ws.pdfDocuments.map { d ->
                if (d.id == docId) {
                    val next = if (pageIndex in d.bookmarkedPages) d.bookmarkedPages - pageIndex else (d.bookmarkedPages + pageIndex).sorted()
                    d.copy(bookmarkedPages = next)
                } else d
            })
        }
    }

    fun addPdfStroke(docId: String, pageIndex: Int, stroke: DrawStroke) {
        if (stroke.points.size < 2) return
        pdfRedoStacks = pdfRedoStacks - "$docId:$pageIndex"
        update { ws ->
            ws.copy(pdfDocuments = ws.pdfDocuments.map { d ->
                if (d.id == docId) {
                    val cur = d.pageDrawings[pageIndex].orEmpty()
                    d.copy(pageDrawings = d.pageDrawings + (pageIndex to (cur + stroke)))
                } else d
            })
        }
    }

    fun undoPdfStroke(docId: String, pageIndex: Int) {
        val doc = workspace.pdfDocuments.firstOrNull { it.id == docId } ?: return
        val removed = doc.pageDrawings[pageIndex].orEmpty().lastOrNull() ?: return
        val key = "$docId:$pageIndex"
        pdfRedoStacks = pdfRedoStacks + (key to (pdfRedoStacks[key].orEmpty() + removed))
        update { ws ->
            ws.copy(pdfDocuments = ws.pdfDocuments.map { d ->
                if (d.id == docId) {
                    val cur = d.pageDrawings[pageIndex].orEmpty()
                    if (cur.isNotEmpty()) d.copy(pageDrawings = d.pageDrawings + (pageIndex to cur.dropLast(1))) else d
                } else d
            })
        }
    }

    fun redoPdfStroke(docId: String, pageIndex: Int) {
        val key = "$docId:$pageIndex"
        val stack = pdfRedoStacks[key].orEmpty()
        val restored = stack.lastOrNull() ?: return
        pdfRedoStacks = pdfRedoStacks + (key to stack.dropLast(1))
        update { ws ->
            ws.copy(pdfDocuments = ws.pdfDocuments.map { d ->
                if (d.id == docId) {
                    val cur = d.pageDrawings[pageIndex].orEmpty()
                    d.copy(pageDrawings = d.pageDrawings + (pageIndex to (cur + restored)))
                } else d
            })
        }
    }

    fun updatePdfSideNote(docId: String, text: String) {
        update { ws ->
            ws.copy(pdfDocuments = ws.pdfDocuments.map { d ->
                if (d.id == docId) d.copy(sideNoteText = text) else d
            })
        }
    }

    fun clearPdfPageDrawings(docId: String, pageIndex: Int) {
        pdfRedoStacks = pdfRedoStacks - "$docId:$pageIndex"
        update { ws ->
            ws.copy(pdfDocuments = ws.pdfDocuments.map { d ->
                if (d.id == docId) d.copy(pageDrawings = d.pageDrawings - pageIndex) else d
            })
        }
    }

    fun addPdfTextNote(
        docId: String,
        pageIndex: Int,
        text: String,
        colorHex: Long = 0xFFFEF08A,
        x: Float = 0.08f,
        y: Float = 0.12f,
        textColorHex: Long = 0xFF111827,
        fontSizeSp: Int = 15,
        transparentBg: Boolean = false,
        allowBlank: Boolean = false
    ): String {
        if (!allowBlank && text.isBlank()) return ""
        val id = newId("pnote")
        val note = PdfTextNote(
            id = id,
            pageIndex = pageIndex,
            x = x.coerceIn(0.02f, 0.85f),
            y = y.coerceIn(0.02f, 0.90f),
            text = if (allowBlank) text else text.trim(),
            colorHex = colorHex,
            textColorHex = textColorHex,
            fontSizeSp = fontSizeSp.coerceIn(10, 32),
            transparentBg = transparentBg
        )
        update { ws ->
            ws.copy(pdfDocuments = ws.pdfDocuments.map { d ->
                if (d.id == docId) d.copy(textNotes = d.textNotes + note) else d
            })
        }
        return id
    }

    fun updatePdfTextNote(docId: String, updatedNote: PdfTextNote) {
        update { ws ->
            ws.copy(pdfDocuments = ws.pdfDocuments.map { d ->
                if (d.id == docId) d.copy(textNotes = d.textNotes.map { if (it.id == updatedNote.id) updatedNote else it }) else d
            })
        }
    }

    fun rotatePdfPage(docId: String, pageIndex: Int) {
        update { ws ->
            ws.copy(pdfDocuments = ws.pdfDocuments.map { d ->
                if (d.id == docId) {
                    val nextRot = ((d.pageRotations[pageIndex] ?: 0) + 90) % 360
                    d.copy(pageRotations = d.pageRotations + (pageIndex to nextRot))
                } else d
            })
        }
    }

    fun erasePdfStrokeNear(docId: String, pageIndex: Int, nx: Float, ny: Float, radius: Float = 0.045f) {
        update { ws ->
            ws.copy(pdfDocuments = ws.pdfDocuments.map { d ->
                if (d.id == docId) {
                    val cur = d.pageDrawings[pageIndex].orEmpty()
                    val filtered = cur.filterNot { st ->
                        st.points.any { pt ->
                            val dx = pt.x - nx
                            val dy = pt.y - ny
                            (dx * dx + dy * dy) <= radius * radius
                        }
                    }
                    if (filtered.size != cur.size) d.copy(pageDrawings = d.pageDrawings + (pageIndex to filtered)) else d
                } else d
            })
        }
    }

    fun createStudyNoteFromPdf(doc: PdfDocumentItem): String {
        val id = newId("note")
        val now = Clock.System.now().toEpochMilliseconds()
        val blocks = mutableListOf<NoteBlock>()
        blocks.add(NoteBlock(newId("blk"), BlockType.CALLOUT, "PDF Kaynağı: ${doc.title} (${doc.pageCount} sayfa)"))
        if (doc.bookmarkedPages.isNotEmpty()) {
            blocks.add(NoteBlock(newId("blk"), BlockType.HEADING_2, "İşaretlenen Sayfalar"))
            blocks.add(NoteBlock(newId("blk"), BlockType.PARAGRAPH, doc.bookmarkedPages.joinToString(", ") { "Sayfa ${it + 1}" }))
        }
        if (doc.sideNoteText.isNotBlank()) {
            blocks.add(NoteBlock(newId("blk"), BlockType.HEADING_2, "Yan Notlar"))
            blocks.add(NoteBlock(newId("blk"), BlockType.PARAGRAPH, doc.sideNoteText.trim()))
        }
        if (doc.textNotes.isNotEmpty()) {
            blocks.add(NoteBlock(newId("blk"), BlockType.HEADING_2, "PDF Üzerindeki Notlarım"))
            doc.textNotes.sortedBy { it.pageIndex }.forEach { n ->
                blocks.add(NoteBlock(newId("blk"), BlockType.BULLET, "[Sayfa ${n.pageIndex + 1}] ${n.text}"))
            }
        } else if (doc.sideNoteText.isBlank()) {
            blocks.add(NoteBlock(newId("blk"), BlockType.PARAGRAPH, ""))
        }
        val page = NotePage(
            id = id,
            title = "${doc.title} — Çalışma Özeti",
            icon = "",
            category = "PDF Özeti",
            coverColorHex = 0xFF6366F1,
            coverImageKey = "tpl_book",
            isFavorite = false,
            updatedAtEpochMs = now,
            blocks = blocks
        )
        update { it.copy(notes = listOf(page) + it.notes) }
        selectedNoteId = id
        return id
    }

    fun deletePdfTextNote(docId: String, noteId: String) {
        update { ws ->
            ws.copy(pdfDocuments = ws.pdfDocuments.map { d ->
                if (d.id == docId) d.copy(textNotes = d.textNotes.filterNot { it.id == noteId }) else d
            })
        }
    }

    fun deletePdfDocument(docId: String) {
        val target = workspace.pdfDocuments.firstOrNull { it.id == docId }
        if (target != null) PdfBitmapCache.clearForFile(target.filePath)
        update { ws -> ws.copy(pdfDocuments = ws.pdfDocuments.filterNot { it.id == docId }) }
    }
}
