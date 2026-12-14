package com.notora.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notora.app.data.DrawPoint
import com.notora.app.data.DrawStroke
import com.notora.app.data.NotoraState
import com.notora.app.theme.LocalNotoraColors
import com.notora.app.theme.NotoraTheme
import com.notora.app.ui.NotoraLogoImage
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image as SkiaImage
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    val rootOut = File("C:\\Users\\derin\\.gemini\\antigravity\\scratch\\Notora\\promo_screenshots")
    val rawDir = File(rootOut, "raw")
    val artifactOut = File("C:\\Users\\derin\\.gemini\\antigravity\\brain\\88f2b23f-cd4c-46e4-a42e-b468edbb0a9c\\promo")
    rawDir.mkdirs()
    artifactOut.mkdirs()

    val state = NotoraState()
    // Seed a crisp vector graph sketch on Algorithms note if empty
    val algoNote = state.workspace.notes.firstOrNull { it.id == "note-algo" }
    if (algoNote != null && algoNote.drawings.isEmpty()) {
        fun circleStroke(id: String, cx: Float, cy: Float, r: Float, colorHex: Long): DrawStroke {
            val pts = (0..36).map { i ->
                val a = (i / 36.0) * 2.0 * PI
                DrawPoint(cx + (cos(a) * r).toFloat(), cy + (sin(a) * r * 1.42).toFloat())
            }
            return DrawStroke(id = id, colorHex = colorHex, strokeWidth = 5.5f, points = pts)
        }
        fun lineStroke(id: String, x1: Float, y1: Float, x2: Float, y2: Float, colorHex: Long): DrawStroke =
            DrawStroke(id = id, colorHex = colorHex, strokeWidth = 4.5f, points = listOf(DrawPoint(x1, y1), DrawPoint(x2, y2)))

        state.addDrawingStroke("note-algo", circleStroke("d1", 0.50f, 0.18f, 0.044f, 0xFF818CF8))
        state.addDrawingStroke("note-algo", circleStroke("d2", 0.30f, 0.48f, 0.044f, 0xFF38BDF8))
        state.addDrawingStroke("note-algo", circleStroke("d3", 0.70f, 0.48f, 0.044f, 0xFF38BDF8))
        state.addDrawingStroke("note-algo", circleStroke("d4", 0.19f, 0.78f, 0.039f, 0xFF34D399))
        state.addDrawingStroke("note-algo", circleStroke("d5", 0.41f, 0.78f, 0.039f, 0xFF34D399))
        state.addDrawingStroke("note-algo", circleStroke("d6", 0.60f, 0.78f, 0.039f, 0xFFFBBF24))
        state.addDrawingStroke("note-algo", circleStroke("d7", 0.81f, 0.78f, 0.039f, 0xFFFBBF24))
        state.addDrawingStroke("note-algo", lineStroke("e1", 0.46f, 0.24f, 0.33f, 0.42f, 0xFFF3F4F6))
        state.addDrawingStroke("note-algo", lineStroke("e2", 0.54f, 0.24f, 0.67f, 0.42f, 0xFFF3F4F6))
        state.addDrawingStroke("note-algo", lineStroke("e3", 0.27f, 0.54f, 0.21f, 0.72f, 0xFFF3F4F6))
        state.addDrawingStroke("note-algo", lineStroke("e4", 0.33f, 0.54f, 0.39f, 0.72f, 0xFFF3F4F6))
        state.addDrawingStroke("note-algo", lineStroke("e5", 0.67f, 0.54f, 0.62f, 0.72f, 0xFFF3F4F6))
        state.addDrawingStroke("note-algo", lineStroke("e6", 0.73f, 0.54f, 0.79f, 0.72f, 0xFFF3F4F6))
    }

    fun captureRaw(
        fileName: String,
        section: NavSection,
        noteId: String? = null,
        tasksTab: Int = 0,
        notesMode: Int = 0
    ): SkiaImage {
        if (noteId != null) state.selectedNoteId = noteId
        val scene = ImageComposeScene(width = 1480, height = 920, density = Density(1.12f)) {
            MockFramedDesktopWindow(state) {
                NotoraApp(
                    state = state,
                    isDesktop = true,
                    initialSection = section,
                    initialTasksTab = tasksTab,
                    initialNotesMode = notesMode
                )
            }
        }
        return try {
            scene.render(0L)
            val img = scene.render(300_000_000L)
            img.encodeToData(EncodedImageFormat.PNG)?.let { File(rawDir, fileName).writeBytes(it.bytes) }
            println("Raw captured: $fileName")
            img
        } finally {
            scene.close()
        }
    }

    val rawDash = captureRaw("raw_01_dashboard.png", NavSection.DASHBOARD)
    val rawNotesText = captureRaw("raw_02_notes_text.png", NavSection.NOTES, noteId = "note-algo", notesMode = 0)
    val rawNotesDraw = captureRaw("raw_02b_notes_draw.png", NavSection.NOTES, noteId = "note-algo", notesMode = 1)
    val rawKanban = captureRaw("raw_03_tasks_kanban.png", NavSection.TASKS, tasksTab = 2)
    val rawUni = captureRaw("raw_04_university.png", NavSection.UNIVERSITY)
    val rawHabits = captureRaw("raw_05_habits.png", NavSection.HABITS)
    val rawFitness = captureRaw("raw_06_fitness.png", NavSection.FITNESS)
    val rawBudget = captureRaw("raw_07_budget.png", NavSection.BUDGET)
    val rawWidgets = captureRaw("raw_08_widgets.png", NavSection.WIDGETS)

    data class PromoSpec(
        val outName: String,
        val stepTag: String,
        val headline: String,
        val subtitle: String,
        val accent: Color,
        val secondaryGlow: Color,
        val features: List<String>,
        val mainImage: SkiaImage,
        val insetImage: SkiaImage? = null,
        val insetBadge: String? = null
    )

    val promos = listOf(
        PromoSpec(
            outName = "01_Notora_Genel_Bakis.png",
            stepTag = "01 / 07  •  WINDOWS MASAÜSTÜ & ANDROID YEREL UYGULAMA",
            headline = "Tüm Hayatın Tek, Sakin Bir Çalışma Alanında",
            subtitle = "Notlar, görevler, üniversite dersleri, alışkanlıklar, spor ve bütçen tamamen cihazında ve çevrimdışı çalışır.",
            accent = Color(0xFF818CF8),
            secondaryGlow = Color(0xFF38BDF8),
            features = listOf(
                "✦ Web Değil — %100 Native Windows + Android",
                "✦ Ctrl+K Hızlı Komut & Arama",
                "✦ Özel Çerçevesiz Koyu/Aydınlık Arayüz",
                "✦ Son 7 Gün Odak Analitiği"
            ),
            mainImage = rawDash
        ),
        PromoSpec(
            outName = "02_Notlar_ve_Cizim_Tuvali.png",
            stepTag = "02 / 07  •  NOTİON TARZI BLOK EDİTÖR + ESKİZ TUVALİ",
            headline = "Zengin Şablonlarla Not Al, Özgürce Çizim Yap",
            subtitle = "Başlık, kod bloğu, yapılacak listesi ve Cornell şablonlarının yanında her sayfada noktalı serbest çizim tuvali.",
            accent = Color(0xFF38BDF8),
            secondaryGlow = Color(0xFF818CF8),
            features = listOf(
                "✦ 9 Blok Tipi + Kod Bloğu",
                "✦ 7 Renkli Serbest Çizim Tuvali",
                "✦ Hazır Görsel Kapaklar & Şablonlar",
                "✦ Tek Tık Markdown Kopyalama"
            ),
            mainImage = rawNotesText,
            insetImage = rawNotesDraw,
            insetBadge = "🎨 Dahili Çizim & Diyagram Tuvali"
        ),
        PromoSpec(
            outName = "03_Gorevler_Kanban_ve_Planlayici.png",
            stepTag = "03 / 07  •  ÖNCELİK MATRİSİ, ALT GÖREVLER & KANBAN",
            headline = "Bugün Ne Yapacağını Netleştir, Akışı Yönet",
            subtitle = "P1–P4 öncelik sıralaması, alt görevler, özel listeler ve 3 sütunlu Kanban panosuyla işlerini zahmetsizce tamamla.",
            accent = Color(0xFFA78BFA),
            secondaryGlow = Color(0xFF34D399),
            features = listOf(
                "✦ Bugün / Öncelik / Kanban / Listeler",
                "✦ Kart İçi Alt Görev Takibi",
                "✦ Saatlik Günlük & Haftalık Planlayıcı",
                "✦ Tek Tıkla Durum İlerletme"
            ),
            mainImage = rawKanban
        ),
        PromoSpec(
            outName = "04_Universite_Ders_Programi_GNO.png",
            stepTag = "04 / 07  •  ÜNİVERSİTE AKADEMİK MERKEZİ",
            headline = "Ders Programı, Devamsızlık ve 4.00 GNO Hesabı",
            subtitle = "Pazartesi'den Cuma'ya renkli ders çizelgeni yönet, devamsızlık haklarını izle ve harf notlarınla GNO'nu anında gör.",
            accent = Color(0xFF38BDF8),
            secondaryGlow = Color(0xFF6366F1),
            features = listOf(
                "✦ Haftalık Renkli Ders Çizelgesi",
                "✦ Ders Bazlı Devamsızlık Hakkı Sayacı",
                "✦ Vize / Final / Ödev Geri Sayımı",
                "✦ 4.00 Sistemli Anlık GNO Hesaplayıcı"
            ),
            mainImage = rawUni
        ),
        PromoSpec(
            outName = "05_Bagimlilik_Sayaci_ve_Aliskanliklar.png",
            stepTag = "05 / 07  •  CANLI SÜRE SAYACI & ALIŞKANLIK ZİNCİRİ",
            headline = "20, 30, 90 Günlük Hedeflerle Disiplinini İnşa Et",
            subtitle = "Bırakmak istediğin alışkanlıklar için saniye saniye işleyen canlı sayaçlar, kilometre taşları ve 7 günlük pozitif zincir.",
            accent = Color(0xFFF59E0B),
            secondaryGlow = Color(0xFF10B981),
            features = listOf(
                "✦ Canlı Gün : Saat : Dakika : Saniye",
                "✦ 1g–90g Kilometre Taşı Rozetleri",
                "✦ Rekor Seri & Motivasyon Notu",
                "✦ 7 Günlük Pozitif Alışkanlık Zinciri"
            ),
            mainImage = rawHabits
        ),
        PromoSpec(
            outName = "06_Spor_Yag_Orani_ve_Kalori_Acigi.png",
            stepTag = "06 / 07  •  SPOR & SAĞLIK MERKEZİ",
            headline = "Yağ Oranı, Kalori Açığı ve Makro Planlaman Hazır",
            subtitle = "US Navy vücut yağ oranı, Mifflin-St Jeor TDEE/kalori açığı, protein-karbonhidrat-yağ hedefleri, antrenman ve su takibi.",
            accent = Color(0xFF10B981),
            secondaryGlow = Color(0xFF14B8A6),
            features = listOf(
                "✦ US Navy Vücut Yağ Oranı & Kas Kütlesi",
                "✦ Kalori Açığı & Haftalık Kilo Tahmini",
                "✦ Otomatik Protein / Karb / Yağ Makroları",
                "✦ Push-Pull-Legs Antrenman & Su Takibi"
            ),
            mainImage = rawFitness
        ),
        PromoSpec(
            outName = "07_Butce_Pasta_Grafigi_ve_Widgetlar.png",
            stepTag = "07 / 07  •  BÜTÇE PASTA GRAFİĞİ + MASAÜSTÜ WİDGET'LARI",
            headline = "Harcamalarını Gör, Masaüstüne Widget'larını Sabitle",
            subtitle = "Pasta dilimi grafiğiyle üyelik ve harcamalarını takip et; Post-it, Pomodoro ve sayaçlarını Windows masaüstünde yüzdür.",
            accent = Color(0xFFFBBF24),
            secondaryGlow = Color(0xFF8B5CF6),
            features = listOf(
                "✦ Kategori Bazlı Pasta Dilimi Grafiği",
                "✦ Aylık & Yıllık Abonelik Takipçisi",
                "✦ Masaüstü Yüzen Post-it & Pomodoro",
                "✦ PC ↔ Android JSON Yedekleme"
            ),
            mainImage = rawBudget,
            insetImage = rawWidgets,
            insetBadge = "📌 Masaüstü Yüzen Post-it & Mini Widget'lar"
        )
    )

    promos.forEach { spec ->
        val scene = ImageComposeScene(width = 1920, height = 1080, density = Density(1.0f)) {
            PromoPosterCanvas(
                stepTag = spec.stepTag,
                headline = spec.headline,
                subtitle = spec.subtitle,
                accent = spec.accent,
                secondaryGlow = spec.secondaryGlow,
                features = spec.features,
                mainImage = spec.mainImage,
                insetImage = spec.insetImage,
                insetBadge = spec.insetBadge
            )
        }
        try {
            val img = scene.render(0L)
            val bytes = img.encodeToData(EncodedImageFormat.PNG)!!.bytes
            File(rootOut, spec.outName).writeBytes(bytes)
            File(artifactOut, spec.outName).writeBytes(bytes)
            println("Poster generated: ${spec.outName} (${bytes.size / 1024} KB)")
        } finally {
            scene.close()
        }
    }
    println("ALL 7 PROMO POSTERS GENERATED SUCCESSFULLY!")
}

@Composable
private fun PromoPosterCanvas(
    stepTag: String,
    headline: String,
    subtitle: String,
    accent: Color,
    secondaryGlow: Color,
    features: List<String>,
    mainImage: SkiaImage,
    insetImage: SkiaImage?,
    insetBadge: String?
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF0A0B10),
                        Color(0xFF10131E),
                        Color(0xFF0C0E16)
                    )
                )
            )
    ) {
        // Soft ambient top-right glow
        Box(
            modifier = Modifier
                .size(900.dp)
                .align(Alignment.TopEnd)
                .offset(x = 220.dp, y = (-260).dp)
                .background(
                    Brush.radialGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent))
                )
        )
        // Soft ambient bottom-left glow
        Box(
            modifier = Modifier
                .size(820.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-220).dp, y = 240.dp)
                .background(
                    Brush.radialGradient(listOf(secondaryGlow.copy(alpha = 0.16f), Color.Transparent))
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 64.dp, vertical = 40.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Top Promo Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        NotoraLogoImage(size = 34.dp)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = 0.16f))
                                .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = stepTag,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = headline,
                        fontSize = 40.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFF9FAFB),
                        letterSpacing = (-1.0).sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        fontSize = 17.sp,
                        color = Color(0xFF9CA3AF)
                    )
                }

                // Top-Right Brand Pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF161923))
                        .border(1.dp, Color(0xFF2B3040), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF34D399)))
                    Text("Notora v3.0", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF3F4F6))
                    Text("•  Windows + Android", fontSize = 13.sp, color = Color(0xFF9CA3AF))
                }
            }

            // Feature Callout Pills Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                features.forEach { feat ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color(0xCC161923))
                            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(11.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = feat,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE5E7EB),
                            maxLines = 1
                        )
                    }
                }
            }

            // Main Framed Real App Screenshot (+ optional secondary real inset card!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxHeight()
                        .aspectRatio(1480f / 920f),
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF111215),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, accent.copy(alpha = 0.45f)),
                    shadowElevation = 24.dp
                ) {
                    Image(
                        bitmap = mainImage.toComposeImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Optional floating secondary real screenshot inset on bottom-right!
                if (insetImage != null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-10).dp, y = (-8).dp)
                            .width(560.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF141720))
                            .border(2.dp, accent, RoundedCornerShape(16.dp))
                    ) {
                        if (insetBadge != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(accent.copy(alpha = 0.22f))
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Text(insetBadge, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF9FAFB))
                            }
                        }
                        Image(
                            bitmap = insetImage.toComposeImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(320.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MockFramedDesktopWindow(state: NotoraState, content: @Composable () -> Unit) {
    NotoraTheme(darkTheme = state.workspace.darkTheme) {
        val colors = LocalNotoraColors.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .border(1.dp, colors.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(colors.sidebar)
                    .padding(start = 14.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NotoraLogoImage(size = 20.dp)
                    Spacer(Modifier.width(9.dp))
                    Text("Notora", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text("v3.0", fontSize = 10.sp, color = colors.textMuted)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("Post-it", "Odak", "Sayaç", "Görev").forEach { lbl ->
                        Text(lbl, fontSize = 11.sp, color = colors.textSecondary)
                    }
                    Box(modifier = Modifier.width(1.dp).height(14.dp).background(colors.border))
                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(14.dp))
                    Icon(Icons.Rounded.Remove, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                    Icon(Icons.Rounded.CropSquare, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                    Box(
                        modifier = Modifier.size(26.dp).clip(RoundedCornerShape(6.dp)).background(colors.danger.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.danger, modifier = Modifier.size(14.dp))
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.border))
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                content()
            }
        }
    }
}
