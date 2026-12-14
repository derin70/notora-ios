package com.notora.app.data

import kotlinx.serialization.Serializable

@Serializable
enum class TaskPriority(val label: String, val shortLabel: String, val sortOrder: Int) {
    URGENT("Acil", "P1", 0),
    HIGH("Yüksek", "P2", 1),
    MEDIUM("Orta", "P3", 2),
    LOW("Düşük", "P4", 3)
}

@Serializable
enum class TaskStatus(val label: String) {
    TODO("Yapılacak"),
    IN_PROGRESS("Devam Ediyor"),
    DONE("Tamamlandı")
}

@Serializable
enum class BlockType(val label: String, val shortTag: String) {
    HEADING_1("Başlık 1", "H1"),
    HEADING_2("Başlık 2", "H2"),
    PARAGRAPH("Paragraf", "Aa"),
    TODO("Yapılacak", "T"),
    BULLET("Madde", "•"),
    TOGGLE("Açılır Kutu", "▸"),
    CALLOUT("Önemli Kutu", "!"),
    QUOTE("Alıntı", "“"),
    CODE("Kod Bloğu", "</>"),
    DIVIDER("Ayırıcı", "—")
}

@Serializable
enum class PaperStyle(val label: String) {
    DOT_GRID("Noktalı"),
    LINED("Çizgili"),
    SQUARED("Kareli"),
    BLANK("Düz")
}

@Serializable
enum class StudyMode(val label: String, val emoji: String) {
    DEEP_WORK("Derin Çalışma", "🧠"),
    REVIEW("Konu Tekrarı", "📖"),
    PROBLEM_SOLVING("Soru Çözümü", "✏️"),
    PROJECT("Proje / Ödev", "💻"),
    ROUTINE("Rutin / Mola", "☕")
}

@Serializable
enum class DayOfWeekTr(val label: String, val shortLabel: String, val isoNumber: Int) {
    MONDAY("Pazartesi", "Pzt", 1),
    TUESDAY("Salı", "Sal", 2),
    WEDNESDAY("Çarşamba", "Çar", 3),
    THURSDAY("Perşembe", "Per", 4),
    FRIDAY("Cuma", "Cum", 5),
    SATURDAY("Cumartesi", "Cmt", 6),
    SUNDAY("Pazar", "Paz", 7);

    companion object {
        fun fromIso(iso: Int): DayOfWeekTr = entries.firstOrNull { it.isoNumber == iso } ?: MONDAY
    }
}

@Serializable
enum class ExamType(val label: String) {
    MIDTERM("Vize"),
    FINAL("Final"),
    QUIZ("Quiz"),
    ASSIGNMENT("Ödev"),
    PROJECT("Proje"),
    PRESENTATION("Sunum")
}

@Serializable
enum class MoodLevel(val label: String, val emoji: String) {
    GREAT("Harika", "🔥"),
    GOOD("İyi", "😊"),
    OKAY("Normal", "🙂"),
    TIRED("Yorgun", "😴"),
    STRESSED("Stresli", "😤")
}

@Serializable
enum class LetterGrade(val code: String, val points: Double) {
    AA("AA", 4.0), BA("BA", 3.5), BB("BB", 3.0),
    CB("CB", 2.5), CC("CC", 2.0), DC("DC", 1.5),
    DD("DD", 1.0), FD("FD", 0.5), FF("FF", 0.0)
}

enum class NoteTemplate(val label: String, val tag: String, val description: String, val coverKey: String) {
    BLANK("Boş Sayfa (Word)", "Word Belge", "A4 belge, sürükle-boyutlandır fotoğraf & tablo", "tpl_blank"),
    CORNELL("Cornell Ders Notu", "Akademik", "Anahtar kavramlar, ders notları ve özet bölümü", "tpl_cornell"),
    WEEKLY_REVIEW("Haftalık Değerlendirme", "Planlama", "Kazanımlar, dersler ve gelecek hafta hedefleri", "tpl_weekly"),
    PROJECT_PLAN("Proje Planı", "Proje", "Amaç, aşamalar, yapılacaklar ve kaynaklar", "tpl_project"),
    BOOK_SUMMARY("Kitap & Makale Özeti", "Okuma", "Ana fikirler, alıntılar ve çıkarımlar", "tpl_book"),
    WORKOUT_LOG("Antrenman & Beslenme", "Spor", "Antrenman planı, hedefler ve gözlemler", "tpl_workout")
}

@Serializable
enum class ActivityLevel(val label: String, val multiplier: Double) {
    SEDENTARY("Hareketsiz (Masa başı)", 1.2),
    LIGHT("Hafif (Haftada 1-3 gün)", 1.375),
    MODERATE("Orta (Haftada 3-5 gün)", 1.55),
    ACTIVE("Aktif (Haftada 6-7 gün)", 1.725),
    VERY_ACTIVE("Çok Aktif (Günde 2 idman)", 1.9)
}

@Serializable
enum class CalorieGoal(val label: String, val deltaKcal: Int) {
    AGGRESSIVE_CUT("Hızlı Yağ Yakımı (-600)", -600),
    MODERATE_CUT("Dengeli Yağ Yakımı (-400)", -400),
    MILD_CUT("Hafif Açık (-250)", -250),
    MAINTAIN("Kilo Koruma (0)", 0),
    LEAN_BULK("Temiz Kas Kazanımı (+300)", 300)
}

@Serializable
enum class ExpenseCategory(val label: String, val emoji: String, val colorHex: Long) {
    SUBSCRIPTIONS("Üyelikler", "🔄", 0xFF8B5CF6),
    FOOD("Yemek & Kafe", "🍽️", 0xFFF59E0B),
    TRANSPORT("Ulaşım", "🚇", 0xFF0EA5E9),
    EDUCATION("Eğitim & Kitap", "📚", 0xFF6366F1),
    SHOPPING("Alışveriş", "🛍️", 0xFFEC4899),
    BILLS("Faturalar", "⚡", 0xFFEF4444),
    ENTERTAINMENT("Eğlence", "🎬", 0xFF14B8A6),
    OTHER("Diğer", "📦", 0xFF6B7280)
}

@Serializable
enum class TransactionType(val label: String) {
    EXPENSE("Gider"),
    INCOME("Gelir")
}

@Serializable
enum class DrawTool(val label: String) {
    PEN("Kalem"),
    HIGHLIGHTER("Fosforlu"),
    RECTANGLE("Dikdörtgen"),
    CIRCLE("Daire"),
    ARROW("Ok"),
    LINE("Çizgi"),
    HIGHLIGHT_BOX("Vurgu Kutusu")
}

@Serializable
enum class ImageDisplayMode(val label: String) {
    FULL_PAGE("Tam Sayfa"),
    POPUP_CHIP("Pop-up")
}

@Serializable
data class DrawPoint(
    val x: Float, // normalized 0f..1f
    val y: Float  // normalized 0f..1f
)

@Serializable
data class DrawStroke(
    val id: String,
    val tool: DrawTool = DrawTool.PEN,
    val colorHex: Long = 0xFFF3F4F6,
    val strokeWidth: Float = 4f,
    val alpha: Float = 1f,
    val points: List<DrawPoint> = emptyList()
)

@Serializable
data class NoteImageAttachment(
    val id: String,
    val filePath: String,
    val caption: String = "",
    val displayMode: ImageDisplayMode = ImageDisplayMode.FULL_PAGE
)

@Serializable
data class PdfTextNote(
    val id: String,
    val pageIndex: Int,
    val x: Float = 0.08f, // normalized 0..1
    val y: Float = 0.12f, // normalized 0..1
    val text: String = "",
    val colorHex: Long = 0xFFFEF08A,
    val textColorHex: Long = 0xFF111827,
    val fontSizeSp: Int = 15,
    val transparentBg: Boolean = false
)

@Serializable
data class PdfDocumentItem(
    val id: String,
    val title: String,
    val filePath: String,
    val pageCount: Int = 1,
    val lastPageIndex: Int = 0,
    val addedAtEpochMs: Long = 0L,
    val bookmarkedPages: List<Int> = emptyList(),
    val pageRotations: Map<Int, Int> = emptyMap(),
    val pageDrawings: Map<Int, List<DrawStroke>> = emptyMap(),
    val textNotes: List<PdfTextNote> = emptyList(),
    val sideNoteText: String = ""
)

@Serializable
data class ReminderItem(
    val id: String,
    val title: String,
    val message: String = "",
    val dateIso: String = "",
    val timeHHmm: String = "09:00",
    val repeatDaily: Boolean = false,
    val category: String = "Genel",
    val enabled: Boolean = true,
    val lastFiredKey: String = ""
)

@Serializable
data class NoteBlock(
    val id: String,
    val type: BlockType = BlockType.PARAGRAPH,
    val content: String = "",
    val checked: Boolean = false,
    val detail: String = "" // Used by TOGGLE active-recall collapsible block
)

@Serializable
enum class WordFontFamily(val label: String) {
    SANS("Modern Sans"),
    SERIF("Klasik Serif"),
    MONO("Daktilo Mono"),
    CURSIVE("El Yazısı")
}

@Serializable
enum class WordAlign(val label: String) {
    LEFT("Sola"),
    CENTER("Ortala"),
    RIGHT("Sağa"),
    JUSTIFY("Yasla")
}

@Serializable
enum class WordPaperTheme(val label: String) {
    WHITE("Beyaz A4"),
    CREAM("Sıcak Krem"),
    DARK("Gece Kağıdı")
}

@Serializable
enum class WordMargin(val label: String, val paddingDp: Int) {
    NARROW("Dar", 26),
    NORMAL("Normal", 48),
    WIDE("Geniş", 72)
}

@Serializable
data class WordFormatSpan(
    val start: Int,
    val end: Int,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val fontSizeSp: Int? = null,
    val textColorHex: Long? = null,
    val highlightHex: Long? = null
)

@Serializable
data class WordFloatingImage(
    val id: String,
    val filePath: String,
    val xDp: Float = 40f,
    val yDp: Float = 120f,
    val widthDp: Float = 240f,
    val heightDp: Float = 175f,
    val rotationDeg: Float = 0f,
    val behindText: Boolean = false,
    val caption: String = "",
    val cornerRadiusDp: Int = 6
)

@Serializable
data class WordTableData(
    val id: String,
    val rows: List<List<String>> = listOf(
        listOf("Başlık 1", "Başlık 2", "Başlık 3"),
        listOf("", "", ""),
        listOf("", "", "")
    ),
    val headerTintHex: Long = 0xFF4F46E5
)

@Serializable
data class WordDocumentData(
    val bodyText: String = "",
    val spans: List<WordFormatSpan> = emptyList(),
    val fontFamily: WordFontFamily = WordFontFamily.SANS,
    val baseFontSizeSp: Int = 15,
    val lineSpacingMult: Float = 1.45f,
    val alignment: WordAlign = WordAlign.LEFT,
    val paperTheme: WordPaperTheme = WordPaperTheme.WHITE,
    val margin: WordMargin = WordMargin.NORMAL,
    val floatingImages: List<WordFloatingImage> = emptyList(),
    val tables: List<WordTableData> = emptyList(),
    val drawings: List<DrawStroke> = emptyList()
)

@Serializable
data class NotePage(
    val id: String,
    val title: String,
    val icon: String = "",
    val category: String = "Genel",
    val coverColorHex: Long = 0xFF6366F1,
    val coverImageKey: String = "tpl_blank",
    val paperStyle: PaperStyle = PaperStyle.DOT_GRID,
    val isWordDocument: Boolean = false,
    val wordDoc: WordDocumentData = WordDocumentData(),
    val isFavorite: Boolean = false,
    val updatedAtEpochMs: Long,
    val blocks: List<NoteBlock> = emptyList(),
    val drawings: List<DrawStroke> = emptyList(),
    val images: List<NoteImageAttachment> = emptyList()
)

@Serializable
data class SubTask(
    val id: String,
    val title: String,
    val done: Boolean = false
)

@Serializable
data class TodoItem(
    val id: String,
    val title: String,
    val description: String = "",
    val listName: String = "Genel",
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val status: TaskStatus = TaskStatus.TODO,
    val dueDateIso: String = "",
    val isToday: Boolean = true,
    val completed: Boolean = false,
    val subtasks: List<SubTask> = emptyList(),
    val createdAtEpochMs: Long = 0L
)

@Serializable
data class StudyBlock(
    val id: String,
    val dateIso: String,
    val startTime: String,
    val endTime: String,
    val title: String,
    val subject: String = "",
    val mode: StudyMode = StudyMode.DEEP_WORK,
    val notes: String = "",
    val completed: Boolean = false
)

@Serializable
data class UniversityCourse(
    val id: String,
    val name: String,
    val code: String = "",
    val day: DayOfWeekTr = DayOfWeekTr.MONDAY,
    val startTime: String = "09:00",
    val endTime: String = "10:50",
    val room: String = "",
    val instructor: String = "",
    val credits: Int = 3,
    val colorHex: Long = 0xFF6366F1,
    val absencesUsed: Int = 0,
    val maxAbsences: Int = 4,
    val midtermScore: String = "",
    val finalScore: String = "",
    val expectedGrade: LetterGrade = LetterGrade.CC
) {
    fun computedNumericScore(): Double? {
        val m = midtermScore.replace(',', '.').toDoubleOrNull()
        val f = finalScore.replace(',', '.').toDoubleOrNull()
        return if (m != null && f != null) (m * 0.40 + f * 0.60).coerceIn(0.0, 100.0) else null
    }

    fun effectiveLetterGrade(): LetterGrade {
        val score = computedNumericScore() ?: return expectedGrade
        val f = finalScore.replace(',', '.').toDoubleOrNull() ?: 0.0
        if (f < 50.0) return LetterGrade.FF
        return when {
            score >= 90.0 -> LetterGrade.AA
            score >= 85.0 -> LetterGrade.BA
            score >= 80.0 -> LetterGrade.BB
            score >= 75.0 -> LetterGrade.CB
            score >= 70.0 -> LetterGrade.CC
            score >= 65.0 -> LetterGrade.DC
            score >= 60.0 -> LetterGrade.DD
            score >= 50.0 -> LetterGrade.FD
            else -> LetterGrade.FF
        }
    }

    fun neededFinalForPass(passThreshold: Double = 60.0): Int? {
        val m = midtermScore.replace(',', '.').toDoubleOrNull() ?: return null
        val needed = ((passThreshold - (m * 0.40)) / 0.60)
        return kotlin.math.ceil(needed).toInt().coerceIn(50, 100)
    }
}

@Serializable
data class HabitResetLog(
    val resetAtEpochMs: Long,
    val streakDurationSeconds: Long,
    val note: String = ""
)

@Serializable
data class QuitTracker(
    val id: String,
    val title: String,
    val icon: String = "🛡️",
    val motivation: String = "",
    val startedAtEpochMs: Long,
    val goalDays: Int = 30,
    val bestStreakSeconds: Long = 0L,
    val colorHex: Long = 0xFF10B981,
    val resetHistory: List<HabitResetLog> = emptyList()
)

@Serializable
data class DailyHabit(
    val id: String,
    val title: String,
    val icon: String = "✨",
    val colorHex: Long = 0xFF6366F1,
    val targetPerWeek: Int = 7,
    val completedDatesIso: List<String> = emptyList()
)

@Serializable
data class ExamEvent(
    val id: String,
    val title: String,
    val courseName: String = "",
    val type: ExamType = ExamType.MIDTERM,
    val dateIso: String,
    val time: String = "10:00",
    val weightPercent: Int = 30,
    val score: String = "",
    val completed: Boolean = false,
    val notes: String = ""
)

@Serializable
data class DailyCheckIn(
    val dateIso: String,
    val mood: MoodLevel = MoodLevel.GOOD,
    val note: String = "",
    val focusMinutes: Int = 0
)

@Serializable
data class FocusSessionLog(
    val id: String,
    val dateIso: String,
    val durationMinutes: Int,
    val label: String,
    val completedAtEpochMs: Long
)

@Serializable
data class FitnessProfile(
    val isMale: Boolean = true,
    val age: Int = 20,
    val heightCm: Double = 175.0,
    val weightKg: Double = 70.0,
    val waistCm: Double = 80.0,
    val neckCm: Double = 37.0,
    val hipCm: Double = 92.0,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    val calorieGoal: CalorieGoal = CalorieGoal.MAINTAIN,
    val dailyWaterGoalMl: Int = 2500,
    val todayWaterMl: Int = 0,
    val waterDateIso: String = ""
)

@Serializable
data class WorkoutExercise(
    val id: String,
    val name: String,
    val splitDay: String = "Push (İtiş)",
    val sets: Int = 4,
    val reps: String = "8-12",
    val weightKg: String = "40",
    val completed: Boolean = false
)

@Serializable
data class WeightEntry(
    val dateIso: String,
    val weightKg: Double
)

@Serializable
data class BudgetTransaction(
    val id: String,
    val title: String,
    val amount: Double,
    val type: TransactionType = TransactionType.EXPENSE,
    val category: ExpenseCategory = ExpenseCategory.FOOD,
    val dateIso: String,
    val note: String = ""
)

@Serializable
data class SubscriptionItem(
    val id: String,
    val name: String,
    val amount: Double,
    val billingDay: Int = 1,
    val colorHex: Long = 0xFF8B5CF6,
    val active: Boolean = true
)

@Serializable
data class StickyNote(
    val id: String,
    val title: String = "Hızlı Not",
    val content: String = "",
    val colorHex: Long = 0xFFFEF08A,
    val openAsDesktopWidget: Boolean = false
)

@Serializable
data class ModuleNotificationsConfig(
    // Bağımlılık & Alışkanlıklar (1g, 2g, 3g, 1 hafta, 1 ay, 1 yıl bildirimleri + günlük hatırlatma)
    val habitMilestonesEnabled: Boolean = true,
    val habitDailyReminderEnabled: Boolean = false,
    val habitDailyTime: String = "20:00",
    val firedHabitMilestones: List<String> = emptyList(),
    // Spor & Sağlık — Su İçme ("Bugün su içtin mi?")
    val waterReminderEnabled: Boolean = false,
    val waterIntervalHours: Int = 2,
    val lastWaterNotifyMs: Long = 0L,
    // Görevler & Günlük Plan
    val tasksReminderEnabled: Boolean = false,
    val tasksReminderTime: String = "09:00",
    // Üniversite Sınav & Ödevler
    val examReminderEnabled: Boolean = true,
    val examReminderTime: String = "10:00",
    // Bütçe & Abonelik Uyarıları
    val budgetAlertEnabled: Boolean = false,
    val lastDailyFiredKeys: Map<String, String> = emptyMap()
)

@Serializable
data class WorkspaceData(
    val userName: String = "",
    val darkTheme: Boolean = true,
    val showWeekendInUniversity: Boolean = false,
    val todoLists: List<String> = listOf("Genel", "Üniversite", "Kişisel"),
    val notes: List<NotePage> = emptyList(),
    val todos: List<TodoItem> = emptyList(),
    val studyBlocks: List<StudyBlock> = emptyList(),
    val courses: List<UniversityCourse> = emptyList(),
    val quitTrackers: List<QuitTracker> = emptyList(),
    val dailyHabits: List<DailyHabit> = emptyList(),
    val exams: List<ExamEvent> = emptyList(),
    val checkIns: List<DailyCheckIn> = emptyList(),
    val focusLogs: List<FocusSessionLog> = emptyList(),
    val fitnessProfile: FitnessProfile = FitnessProfile(),
    val workouts: List<WorkoutExercise> = emptyList(),
    val weightLogs: List<WeightEntry> = emptyList(),
    val monthlyBudgetLimit: Double = 10000.0,
    val transactions: List<BudgetTransaction> = emptyList(),
    val subscriptions: List<SubscriptionItem> = emptyList(),
    val stickyNotes: List<StickyNote> = emptyList(),
    val reminders: List<ReminderItem> = emptyList(),
    val moduleNotifications: ModuleNotificationsConfig = ModuleNotificationsConfig(),
    val pdfDocuments: List<PdfDocumentItem> = emptyList()
)
