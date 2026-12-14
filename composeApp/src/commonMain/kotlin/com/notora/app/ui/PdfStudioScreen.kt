package com.notora.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notora.app.NavSection
import com.notora.app.data.DrawPoint
import com.notora.app.data.DrawStroke
import com.notora.app.data.DrawTool
import com.notora.app.data.NotoraState
import com.notora.app.data.PdfDocumentItem
import com.notora.app.data.PdfEngine
import com.notora.app.data.PdfTextNote
import com.notora.app.theme.LocalNotoraColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class PdfStudioMode(val label: String, val icon: ImageVector) {
    READ("Oku & Kaydır", Icons.Rounded.Visibility),
    DRAW("Çiz & İşaretle", Icons.Rounded.Edit),
    TEXT("Yazı Yaz", Icons.Rounded.Title),
    ERASER("Silgi", Icons.Rounded.CleaningServices)
}

private enum class PdfRibbonTab(val label: String, val icon: ImageVector) {
    VIEW("Görünüm", Icons.Rounded.Visibility),
    DRAW("Çizim", Icons.Rounded.Edit),
    TEXT("Metin & Damga", Icons.Rounded.Title),
    FILE("Dosya & Araçlar", Icons.Rounded.FolderOpen)
}

private enum class PdfViewMode(val label: String, val icon: ImageVector) {
    CONTINUOUS("Kesintisiz", Icons.Rounded.ViewAgenda),
    SINGLE("Tek Sayfa", Icons.Rounded.CropPortrait),
    EBOOK("E-Kitap", Icons.AutoMirrored.Rounded.MenuBook)
}

private enum class PdfReadingFilter(val label: String) {
    ORIGINAL("Orijinal"),
    CREAM("Kitap Kağıdı"),
    SEPIA("Sepya"),
    NIGHT("Gece")
}

private val PdfInkColors = listOf(
    0xFFFDE047L, // Sarı Fosforlu
    0xFFEF4444L, // Kırmızı
    0xFF2563EBL, // Mavi
    0xFF10B981L, // Yeşil
    0xFF8B5CF6L, // Mor
    0xFFF472B6L, // Pembe Fosforlu
    0xFF111827L  // Siyah
)

private val PdfTextColors = listOf(
    0xFF111827L, 0xFFDC2626L, 0xFF1D4ED8L, 0xFF047857L, 0xFF7C3AEDL, 0xFFF3F4F6L
)

private val QuickStamps = listOf(
    Triple("SINAVDA ÇIKAR", 0xFFFEE2E2L, 0xFFDC2626L),
    Triple("ÖNEMLİ", 0xFFFEF08AL, 0xFF92400EL),
    Triple("TEKRAR ET", 0xFFDBEAFEL, 0xFF1D4ED8L),
    Triple("ONAYLANDI", 0xFFD1FAE5L, 0xFF047857L),
    Triple("SORU / KONTROL", 0xFFEDE9FEL, 0xFF6D28D9L)
)

/**
 * Multi-touch 2-finger pinch-to-zoom & pan detector that NEVER steals 1-finger scrolling, tapping,
 * drawing, or stamp-dragging!
 */
fun Modifier.twoFingerPinchZoom(
    key: Any? = Unit,
    onPinch: (zoomFactor: Float, panDelta: Offset) -> Unit
): Modifier = pointerInput(key) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            val pressedCount = event.changes.count { it.pressed }
            if (pressedCount >= 2) {
                val zoomChange = event.calculateZoom()
                val panChange = event.calculatePan()
                if (zoomChange != 1f || panChange != Offset.Zero) {
                    onPinch(zoomChange, panChange)
                    event.changes.forEach { if (it.pressed) it.consume() }
                }
            }
        } while (event.changes.any { it.pressed })
    }
}

@Composable
fun PdfStudioScreen(
    state: NotoraState,
    isWide: Boolean,
    onNavigate: (NavSection) -> Unit
) {
    val colors = LocalNotoraColors.current
    val docs = state.workspace.pdfDocuments
    val activeDoc = docs.firstOrNull { it.id == state.activePdfDocId }
    var launchInEbookMode by remember { mutableStateOf(false) }

    if (activeDoc != null) {
        AcrobatPdfWorkspace(
            doc = activeDoc,
            state = state,
            isWide = isWide,
            initialViewMode = if (launchInEbookMode) PdfViewMode.EBOOK else PdfViewMode.CONTINUOUS,
            onClose = {
                state.isPdfFullscreen = false
                state.activePdfDocId = null
                launchInEbookMode = false
            },
            onOpenNotes = {
                state.isPdfFullscreen = false
                onNavigate(NavSection.NOTES)
            }
        )
    } else {
        LaunchedEffect(Unit) { state.isPdfFullscreen = false }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(if (isWide) 32.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            VisualHeroBanner(
                bannerKey = "tpl_book",
                badge = "PDF STÜDYOSU & E-KİTAP OKUYUCU",
                title = "PDF Düzenleme, E-Kitap Modu & Yazdırma",
                subtitle = "${docs.size} kayıtlı belge • İki parmakla yakınlaştırma, doğrudan sayfa üzerine yazı yazma, sürüklenebilir damgalar, çift sayfalı e-kitap okuma ve yazdırma.",
                action = {
                    Button(
                        onClick = {
                            PdfEngine.pickPdfFromDevice { picked ->
                                if (picked != null) {
                                    launchInEbookMode = false
                                    val newId = state.addPdfDocument(picked)
                                    state.activePdfDocId = newId
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF Aç / Ekle")
                    }
                }
            )

            if (docs.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    title = "PDF & E-Kitap Kütüphanen Hazır",
                    subtitle = "Ders slaytlarını, kitapları veya makaleleri aç — iki parmakla yakınlaştır, doğrudan üzerine yaz, ayraç ekle veya yazıcıdan çıktı al.",
                    buttonLabel = "İlk PDF Belgesini Aç",
                    onAction = {
                        PdfEngine.pickPdfFromDevice { picked ->
                            if (picked != null) {
                                launchInEbookMode = false
                                val newId = state.addPdfDocument(picked)
                                state.activePdfDocId = newId
                            }
                        }
                    }
                )
            } else {
                val recentDoc = docs.first()
                val recentProgress = ((recentDoc.lastPageIndex + 1).toFloat() / recentDoc.pageCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                val recentPct = (recentProgress * 100).roundToInt()

                NotoraCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = colors.accent.copy(alpha = 0.35f),
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(colors.accentSoft)
                                    .border(1.dp, colors.accent.copy(alpha = 0.3f), RoundedCornerShape(13.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = colors.accent, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                SectionLabel("Kaldığın Yerden Devam Et")
                                Spacer(Modifier.height(2.dp))
                                Text(recentDoc.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("Sayfa ${recentDoc.lastPageIndex + 1} / ${recentDoc.pageCount}", fontSize = 12.sp, color = colors.textSecondary, fontWeight = FontWeight.Medium)
                                    StatusPill("%$recentPct tamamlandı", colors.accent)
                                    if (recentDoc.bookmarkedPages.isNotEmpty()) {
                                        StatusPill("${recentDoc.bookmarkedPages.size} ayraç", colors.warning)
                                    }
                                }
                            }
                        }
                        if (isWide) {
                            Spacer(Modifier.width(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { launchInEbookMode = false; state.activePdfDocId = recentDoc.id },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("PDF Stüdyo")
                                }
                                Button(
                                    onClick = { launchInEbookMode = true; state.activePdfDocId = recentDoc.id },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("E-Kitap Modunda Aç")
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { recentProgress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = colors.accent,
                        trackColor = colors.cardElevated
                    )
                    if (!isWide) {
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { launchInEbookMode = false; state.activePdfDocId = recentDoc.id },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("PDF Stüdyo", fontSize = 12.sp) }
                            Button(
                                onClick = { launchInEbookMode = true; state.activePdfDocId = recentDoc.id },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("E-Kitap Oku", fontSize = 12.sp) }
                        }
                    }
                }

                SectionLabel("Tüm Belgeler (${docs.size})")
                val cols = if (isWide) 3 else 1
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    docs.chunked(cols).forEach { rowDocs ->
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                            rowDocs.forEach { d ->
                                val totalStrokes = d.pageDrawings.values.sumOf { it.size }
                                val pct = (((d.lastPageIndex + 1).toFloat() / d.pageCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f))
                                NotoraCard(
                                    modifier = Modifier.weight(1f),
                                    onClick = { launchInEbookMode = false; state.activePdfDocId = d.id },
                                    contentPadding = PaddingValues(16.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                                        Box(
                                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(11.dp)).background(colors.danger.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = colors.danger, modifier = Modifier.size(22.dp))
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            IconButton(
                                                onClick = { launchInEbookMode = true; state.activePdfDocId = d.id },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = "E-Kitap Modu", tint = colors.accent, modifier = Modifier.size(17.dp))
                                            }
                                            IconButton(onClick = { state.deletePdfDocument(d.id) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = colors.textMuted, modifier = Modifier.size(17.dp))
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Text(d.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                        StatusPill("${d.pageCount} sayfa", colors.accent)
                                        if (totalStrokes > 0) StatusPill("$totalStrokes çizim", colors.warning)
                                        if (d.textNotes.isNotEmpty()) StatusPill("${d.textNotes.size} not", colors.info)
                                        if (d.bookmarkedPages.isNotEmpty()) StatusPill("${d.bookmarkedPages.size} ayraç", colors.success)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { pct },
                                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                        color = colors.accent,
                                        trackColor = colors.cardElevated
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    Text("Kaldığın sayfa: ${d.lastPageIndex + 1} / ${d.pageCount} (%${(pct * 100).roundToInt()})", fontSize = 11.sp, color = colors.textMuted)
                                }
                            }
                            repeat(cols - rowDocs.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AcrobatPdfWorkspace(
    doc: PdfDocumentItem,
    state: NotoraState,
    isWide: Boolean,
    initialViewMode: PdfViewMode,
    onClose: () -> Unit,
    onOpenNotes: () -> Unit
) {
    val colors = LocalNotoraColors.current
    val scope = rememberCoroutineScope()

    val pagesListState = rememberLazyListState(initialFirstVisibleItemIndex = doc.lastPageIndex.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0)))
    val thumbListState = rememberLazyListState()

    var currentPage by remember(doc.id) { mutableStateOf(doc.lastPageIndex.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))) }
    var viewMode by remember(doc.id, initialViewMode) { mutableStateOf(initialViewMode) }
    var activeRibbonTab by remember { mutableStateOf(PdfRibbonTab.VIEW) }
    var ribbonExpanded by remember { mutableStateOf(true) }
    var pageTurnForward by remember { mutableStateOf(true) }
    var showThumbnailRail by remember { mutableStateOf(isWide) }
    var railBookmarksOnly by remember { mutableStateOf(false) }
    var showSideNotes by remember { mutableStateOf(false) }

    // Unified zoom & pan state (supports both Toolbar +/- AND 2-Finger Pinch-to-Zoom!)
    var zoomScale by remember(doc.id) { mutableStateOf(1.0f) }
    var ebookZoom by remember(doc.id) { mutableStateOf(1.0f) }
    var ebookPan by remember(doc.id) { mutableStateOf(Offset.Zero) }

    var readingFilter by remember(initialViewMode) {
        mutableStateOf(if (initialViewMode == PdfViewMode.EBOOK) PdfReadingFilter.CREAM else PdfReadingFilter.ORIGINAL)
    }

    var studioMode by remember { mutableStateOf(PdfStudioMode.READ) }
    var activeDrawTool by remember { mutableStateOf(DrawTool.HIGHLIGHTER) }
    var inkHex by remember { mutableStateOf(0xFFFDE047L) }
    var brushWidth by remember { mutableStateOf(5f) }

    // Direct Inline Text Box Editing State (NO Popup Dialog!)
    var activeTextNoteId by remember(doc.id) { mutableStateOf<String?>(null) }
    var defaultTextTransparent by remember { mutableStateOf(true) }
    var defaultTextColorHex by remember { mutableStateOf(0xFF111827L) }
    var defaultTextBgHex by remember { mutableStateOf(0xFFFEF08AL) }
    var defaultTextFontSp by remember { mutableStateOf(16) }
    var isDraggingOverlay by remember { mutableStateOf(false) }

    // Search & Jump state
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchHits by remember { mutableStateOf<List<Int>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    var exportMessage by remember { mutableStateOf<String?>(null) }
    var exporting by remember { mutableStateOf(false) }
    var printing by remember { mutableStateOf(false) }

    val selectedTextNote = doc.textNotes.firstOrNull { it.id == activeTextNoteId }
    val ebookStep = if (viewMode == PdfViewMode.EBOOK && isWide) 2 else 1

    val firstVisible by remember { derivedStateOf { pagesListState.firstVisibleItemIndex } }
    LaunchedEffect(firstVisible, viewMode) {
        if (viewMode == PdfViewMode.CONTINUOUS && firstVisible in 0 until doc.pageCount) {
            currentPage = firstVisible
            state.updatePdfLastPage(doc.id, firstVisible)
            if (showThumbnailRail && !state.isPdfFullscreen && !railBookmarksOnly) {
                try { thumbListState.animateScrollToItem(firstVisible) } catch (_: Exception) {}
            }
        }
    }

    fun jumpToPage(target: Int) {
        val safe = target.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
        pageTurnForward = safe >= currentPage
        currentPage = safe
        ebookZoom = 1.0f
        ebookPan = Offset.Zero
        state.updatePdfLastPage(doc.id, safe)
        if (viewMode == PdfViewMode.CONTINUOUS) {
            scope.launch { pagesListState.animateScrollToItem(safe) }
        }
    }

    val paperColorFilter = remember(readingFilter) {
        when (readingFilter) {
            PdfReadingFilter.ORIGINAL -> null
            PdfReadingFilter.CREAM -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.98f, 0.01f, 0.0f, 0f, 0f,
                        0.01f, 0.96f, 0.0f, 0f, 0f,
                        0.0f, 0.01f, 0.89f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            PdfReadingFilter.SEPIA -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        0.95f, 0.04f, 0.0f, 0f, 0f,
                        0.02f, 0.89f, 0.0f, 0f, 0f,
                        0.0f, 0.02f, 0.74f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            PdfReadingFilter.NIGHT -> ColorFilter.colorMatrix(
                ColorMatrix(
                    floatArrayOf(
                        -0.88f, 0f, 0f, 0f, 232f,
                        0f, -0.88f, 0f, 0f, 234f,
                        0f, 0f, -0.86f, 0f, 240f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
    }

    val isBookmarked = currentPage in doc.bookmarkedPages

    Column(modifier = Modifier.fillMaxSize().background(colors.canvas)) {
        // OFFICE / ACROBAT CATEGORIZED RIBBON TOP BAR (Cleanly fits PC & Tablet with ZERO clipping!)
        Surface(color = colors.sidebar, modifier = Modifier.fillMaxWidth()) {
            Column {
                // Row 1: Compact Ribbon Tab Strip + Page Stepper + Fullscreen Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Back + Sidebar + Doc Title + Category Ribbon Tabs
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalIconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Kütüphane", modifier = Modifier.size(17.dp))
                        }
                        if (isWide && !state.isPdfFullscreen) {
                            IconButton(onClick = { showThumbnailRail = !showThumbnailRail }, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Rounded.VerticalSplit, contentDescription = "Önizleme Paneli", tint = if (showThumbnailRail) colors.accent else colors.textSecondary, modifier = Modifier.size(17.dp))
                            }
                        }
                        Text(
                            doc.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 150.dp)
                        )

                        Box(modifier = Modifier.padding(horizontal = 2.dp).width(1.dp).height(18.dp).background(colors.border))

                        // Office-Style Ribbon Category Tabs
                        PdfRibbonTab.entries.forEach { tab ->
                            val sel = activeRibbonTab == tab && ribbonExpanded
                            val bg by animateColorAsState(if (sel) colors.accent else colors.cardElevated, tween(160))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(8.dp))
                                    .springClickable(0.94f) {
                                        if (activeRibbonTab == tab && ribbonExpanded) {
                                            ribbonExpanded = false
                                        } else {
                                            activeRibbonTab = tab
                                            ribbonExpanded = true
                                            when (tab) {
                                                PdfRibbonTab.DRAW -> studioMode = PdfStudioMode.DRAW
                                                PdfRibbonTab.TEXT -> studioMode = PdfStudioMode.TEXT
                                                PdfRibbonTab.VIEW -> studioMode = PdfStudioMode.READ
                                                PdfRibbonTab.FILE -> Unit
                                            }
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 5.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(tab.icon, contentDescription = null, tint = if (sel) Color.White else colors.textSecondary, modifier = Modifier.size(14.dp))
                                Text(tab.label, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) Color.White else colors.textPrimary)
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    // Right: Always-visible Page Stepper + Fullscreen Toggle
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        FilledTonalIconButton(onClick = { jumpToPage(currentPage - ebookStep) }, enabled = currentPage > 0, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Önceki", modifier = Modifier.size(16.dp))
                        }
                        StatusPill("${currentPage + 1} / ${doc.pageCount}", colors.accent)
                        FilledTonalIconButton(onClick = { jumpToPage(currentPage + ebookStep) }, enabled = currentPage + ebookStep < doc.pageCount, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Sonraki", modifier = Modifier.size(16.dp))
                        }
                        FilledTonalIconButton(
                            onClick = { state.isPdfFullscreen = !state.isPdfFullscreen },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                if (state.isPdfFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = "Tam Ekran",
                                tint = if (state.isPdfFullscreen) colors.accent else colors.textPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                // Row 2: Contextual Office Ribbon Panel (Smoothly swaps per selected category!)
                AnimatedVisibility(visible = ribbonExpanded) {
                    Surface(color = colors.card, modifier = Modifier.fillMaxWidth()) {
                        AnimatedContent(targetState = activeRibbonTab, transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(110))) }) { tab ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                when (tab) {
                                    PdfRibbonTab.VIEW -> {
                                        // View Mode: Kesintisiz / Tek Sayfa / E-Kitap
                                        PdfViewMode.entries.forEach { vm ->
                                            val sel = viewMode == vm
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) colors.accentSoft else colors.cardElevated)
                                                    .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(8.dp))
                                                    .springClickable(0.94f) {
                                                        viewMode = vm
                                                        if (vm == PdfViewMode.EBOOK && readingFilter == PdfReadingFilter.ORIGINAL) {
                                                            readingFilter = PdfReadingFilter.CREAM
                                                        }
                                                        if (vm == PdfViewMode.CONTINUOUS) {
                                                            scope.launch { pagesListState.scrollToItem(currentPage) }
                                                        }
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 5.5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(vm.icon, contentDescription = null, tint = if (sel) colors.accent else colors.textSecondary, modifier = Modifier.size(14.dp))
                                                Text(vm.label, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) colors.accent else colors.textPrimary)
                                            }
                                        }

                                        Box(modifier = Modifier.width(1.dp).height(18.dp).background(colors.border))

                                        // Zoom Controls (Synced with 2-finger pinch!)
                                        val activeZoom = if (viewMode == PdfViewMode.EBOOK) ebookZoom else zoomScale
                                        IconButton(
                                            onClick = {
                                                if (viewMode == PdfViewMode.EBOOK) {
                                                    ebookZoom = (ebookZoom - 0.2f).coerceAtLeast(1.0f)
                                                    if (ebookZoom <= 1.01f) ebookPan = Offset.Zero
                                                } else {
                                                    zoomScale = (zoomScale - 0.15f).coerceAtLeast(0.65f)
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) { Icon(Icons.Rounded.ZoomOut, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp)) }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(colors.cardElevated)
                                                .springClickable(0.92f) {
                                                    if (viewMode == PdfViewMode.EBOOK) { ebookZoom = 1.0f; ebookPan = Offset.Zero }
                                                    else zoomScale = 1.0f
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("${(activeZoom * 100).roundToInt()}%", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                        }
                                        IconButton(
                                            onClick = {
                                                if (viewMode == PdfViewMode.EBOOK) ebookZoom = (ebookZoom + 0.2f).coerceAtMost(3.0f)
                                                else zoomScale = (zoomScale + 0.15f).coerceAtMost(2.8f)
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) { Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp)) }

                                        Box(modifier = Modifier.width(1.dp).height(18.dp).background(colors.border))

                                        // Paper Filter (Orijinal / Kitap Kağıdı / Sepya / Gece)
                                        PdfReadingFilter.entries.forEach { f ->
                                            val sel = readingFilter == f
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(if (sel) colors.accentSoft else colors.cardElevated)
                                                    .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(7.dp))
                                                    .springClickable(0.94f) { readingFilter = f }
                                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                                            ) { Text(f.label, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) colors.accent else colors.textSecondary) }
                                        }

                                        Box(modifier = Modifier.width(1.dp).height(18.dp).background(colors.border))

                                        OutlinedButton(
                                            onClick = { state.rotatePdfPage(doc.id, currentPage) },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Döndür", fontSize = 11.sp)
                                        }
                                        FilledTonalButton(
                                            onClick = { state.togglePdfBookmark(doc.id, currentPage) },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Icon(if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, contentDescription = null, tint = if (isBookmarked) colors.warning else colors.accent, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isBookmarked) "Ayraçlı" else "Ayraç", fontSize = 11.sp)
                                        }
                                    }

                                    PdfRibbonTab.DRAW -> {
                                        // Read vs Draw vs Eraser toggle
                                        listOf(PdfStudioMode.READ, PdfStudioMode.DRAW, PdfStudioMode.ERASER).forEach { m ->
                                            val sel = studioMode == m
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) colors.accent else colors.cardElevated)
                                                    .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(8.dp))
                                                    .springClickable(0.94f) { studioMode = m }
                                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(m.icon, contentDescription = null, tint = if (sel) Color.White else colors.textSecondary, modifier = Modifier.size(13.dp))
                                                Text(m.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (sel) Color.White else colors.textPrimary)
                                            }
                                        }

                                        Box(modifier = Modifier.width(1.dp).height(18.dp).background(colors.border))

                                        listOf(
                                            Triple(DrawTool.HIGHLIGHTER, "Fosforlu", Icons.Rounded.BorderColor),
                                            Triple(DrawTool.PEN, "Kalem", Icons.Rounded.Edit),
                                            Triple(DrawTool.RECTANGLE, "Dikdörtgen", Icons.Rounded.CropSquare),
                                            Triple(DrawTool.CIRCLE, "Daire", Icons.Rounded.RadioButtonUnchecked),
                                            Triple(DrawTool.ARROW, "Ok", Icons.Rounded.NorthEast),
                                            Triple(DrawTool.LINE, "Çizgi", Icons.Rounded.HorizontalRule),
                                            Triple(DrawTool.HIGHLIGHT_BOX, "Vurgu", Icons.Rounded.Highlight)
                                        ).forEach { (tool, lbl, icon) ->
                                            val sel = studioMode == PdfStudioMode.DRAW && activeDrawTool == tool
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) colors.accentSoft else colors.cardElevated)
                                                    .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(8.dp))
                                                    .springClickable(0.94f) {
                                                        studioMode = PdfStudioMode.DRAW
                                                        activeDrawTool = tool
                                                        if (tool == DrawTool.HIGHLIGHTER || tool == DrawTool.HIGHLIGHT_BOX) inkHex = 0xFFFDE047L
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(icon, contentDescription = null, tint = if (sel) colors.accent else colors.textSecondary, modifier = Modifier.size(13.dp))
                                                Text(lbl, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) colors.accent else colors.textPrimary)
                                            }
                                        }

                                        Box(modifier = Modifier.width(1.dp).height(18.dp).background(colors.border))

                                        PdfInkColors.forEach { hex ->
                                            val sel = hex == inkHex
                                            Box(
                                                modifier = Modifier
                                                    .size(21.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(hex))
                                                    .border(if (sel) 2.5.dp else 1.dp, if (sel) colors.accent else colors.border, CircleShape)
                                                    .springClickable(0.9f) { inkHex = hex; studioMode = PdfStudioMode.DRAW }
                                            )
                                        }

                                        Box(modifier = Modifier.width(1.dp).height(18.dp).background(colors.border))

                                        listOf("İnce" to 3f, "Orta" to 5f, "Kalın" to 10f).forEach { (lbl, w) ->
                                            val sel = brushWidth == w
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(if (sel) colors.accentSoft else colors.cardElevated)
                                                    .springClickable(0.93f) { brushWidth = w }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) { Text(lbl, fontSize = 11.sp, color = if (sel) colors.accent else colors.textSecondary) }
                                        }

                                        FilledTonalIconButton(onClick = { state.undoPdfStroke(doc.id, currentPage) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Geri Al", modifier = Modifier.size(15.dp))
                                        }
                                        FilledTonalIconButton(
                                            onClick = { state.redoPdfStroke(doc.id, currentPage) },
                                            enabled = state.canRedoPdfStroke(doc.id, currentPage),
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Yinele", modifier = Modifier.size(15.dp))
                                        }
                                        OutlinedButton(
                                            onClick = { state.clearPdfPageDrawings(doc.id, currentPage) },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) { Text("Temizle", fontSize = 11.sp, color = colors.danger) }
                                    }

                                    PdfRibbonTab.TEXT -> {
                                        // Direct Tap-to-Type Mode Toggle + Inline Selected Text Styling + Draggable Stamps!
                                        val isTextMode = studioMode == PdfStudioMode.TEXT
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (isTextMode) colors.accent else colors.cardElevated)
                                                .border(1.dp, if (isTextMode) colors.accent else colors.border, RoundedCornerShape(8.dp))
                                                .springClickable(0.94f) {
                                                    studioMode = if (isTextMode) PdfStudioMode.READ else PdfStudioMode.TEXT
                                                }
                                                .padding(horizontal = 10.dp, vertical = 5.5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(Icons.Rounded.Title, contentDescription = null, tint = if (isTextMode) Color.White else colors.textSecondary, modifier = Modifier.size(14.dp))
                                            Text(if (isTextMode) "Dokun & Yaz Aktif" else "Yazı Modunu Aç", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isTextMode) Color.White else colors.textPrimary)
                                        }

                                        Box(modifier = Modifier.width(1.dp).height(18.dp).background(colors.border))

                                        // Transparent vs Colored Box Style (applies live to selected note OR defaults!)
                                        val curTransp = selectedTextNote?.transparentBg ?: defaultTextTransparent
                                        val curFontSp = selectedTextNote?.fontSizeSp ?: defaultTextFontSp
                                        val curTxtHex = selectedTextNote?.textColorHex ?: defaultTextColorHex
                                        val curBgHex = selectedTextNote?.colorHex ?: defaultTextBgHex

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(if (curTransp) colors.accentSoft else colors.cardElevated)
                                                .border(1.dp, if (curTransp) colors.accent else colors.border, RoundedCornerShape(7.dp))
                                                .springClickable(0.94f) {
                                                    if (selectedTextNote != null) state.updatePdfTextNote(doc.id, selectedTextNote.copy(transparentBg = !curTransp))
                                                    else defaultTextTransparent = !defaultTextTransparent
                                                }
                                                .padding(horizontal = 8.dp, vertical = 4.5.dp)
                                        ) { Text(if (curTransp) "Şeffaf Metin" else "Renkli Kutu", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (curTransp) colors.accent else colors.textPrimary) }

                                        // Font Size Stepper
                                        Row(
                                            modifier = Modifier.clip(RoundedCornerShape(7.dp)).background(colors.cardElevated).border(1.dp, colors.border, RoundedCornerShape(7.dp)),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    val next = (curFontSp - 2).coerceAtLeast(10)
                                                    if (selectedTextNote != null) state.updatePdfTextNote(doc.id, selectedTextNote.copy(fontSizeSp = next))
                                                    else defaultTextFontSp = next
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) { Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.textSecondary) }
                                            Text("${curFontSp}pt", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                            IconButton(
                                                onClick = {
                                                    val next = (curFontSp + 2).coerceAtMost(32)
                                                    if (selectedTextNote != null) state.updatePdfTextNote(doc.id, selectedTextNote.copy(fontSizeSp = next))
                                                    else defaultTextFontSp = next
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.textSecondary) }
                                        }

                                        // Text Colors
                                        PdfTextColors.forEach { hex ->
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(hex))
                                                    .border(if (curTxtHex == hex) 2.5.dp else 1.dp, colors.accent, CircleShape)
                                                    .springClickable(0.9f) {
                                                        if (selectedTextNote != null) state.updatePdfTextNote(doc.id, selectedTextNote.copy(textColorHex = hex))
                                                        else defaultTextColorHex = hex
                                                    }
                                            )
                                        }

                                        if (!curTransp) {
                                            Box(modifier = Modifier.width(1.dp).height(18.dp).background(colors.border))
                                            StickyColors.take(5).forEach { hex ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(Color(hex))
                                                        .border(if (curBgHex == hex) 2.dp else 1.dp, colors.accent, RoundedCornerShape(5.dp))
                                                        .springClickable(0.9f) {
                                                            if (selectedTextNote != null) state.updatePdfTextNote(doc.id, selectedTextNote.copy(colorHex = hex))
                                                            else defaultTextBgHex = hex
                                                        }
                                                )
                                            }
                                        }

                                        if (selectedTextNote != null) {
                                            IconButton(
                                                onClick = {
                                                    state.deletePdfTextNote(doc.id, selectedTextNote.id)
                                                    activeTextNoteId = null
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Seçili Kutuyu Sil", tint = colors.danger, modifier = Modifier.size(16.dp)) }
                                        }

                                        Box(modifier = Modifier.width(1.dp).height(18.dp).background(colors.border))

                                        // Draggable Quick Stamps!
                                        QuickStamps.forEach { (label, bg, fg) ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(Color(bg))
                                                    .springClickable(0.94f) {
                                                        val createdId = state.addPdfTextNote(doc.id, currentPage, label, bg, 0.12f, 0.14f, fg, 14, false)
                                                        activeTextNoteId = createdId
                                                    }
                                                    .padding(horizontal = 9.dp, vertical = 4.5.dp)
                                            ) { Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(fg)) }
                                        }
                                    }

                                    PdfRibbonTab.FILE -> {
                                        FilledTonalButton(
                                            onClick = { showSearchBar = !showSearchBar },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("PDF İçinde Ara", fontSize = 11.5.sp)
                                        }
                                        FilledTonalButton(
                                            onClick = { showSideNotes = !showSideNotes },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.StickyNote2, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Yan Çalışma Notları", fontSize = 11.5.sp)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                state.createStudyNoteFromPdf(doc)
                                                exportMessage = "PDF notların ve ayraçların Notlar bölümüne aktarıldı."
                                                onOpenNotes()
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text("Notora Notu Oluştur", fontSize = 11.5.sp)
                                        }
                                        FilledTonalButton(
                                            onClick = {
                                                if (!printing) {
                                                    printing = true
                                                    scope.launch {
                                                        val ok = withContext(Dispatchers.Default) { PdfEngine.printPdfDocument(doc, includeAnnotations = true) }
                                                        printing = false
                                                        exportMessage = if (ok) "Yazdırma penceresi açıldı — yazıcını seçip çıktı alabilirsin." else "Yazdırma başlatılamadı veya iptal edildi."
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(if (printing) "..." else "Yazdır", fontSize = 11.5.sp)
                                        }
                                        Button(
                                            onClick = {
                                                if (!exporting) {
                                                    exporting = true
                                                    scope.launch {
                                                        val saved = withContext(Dispatchers.Default) { PdfEngine.exportAnnotatedPdf(doc) }
                                                        exporting = false
                                                        exportMessage = if (saved != null) "Düzenlenmiş PDF kaydedildi: $saved" else "PDF kaydedilemedi."
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.height(30.dp)
                                        ) {
                                            Icon(Icons.Rounded.SaveAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(if (exporting) "..." else "PDF Kaydet", fontSize = 11.5.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Expandable In-PDF Search & Page Jump Bar
                AnimatedVisibility(visible = showSearchBar) {
                    Row(
                        modifier = Modifier.fillMaxWidth().background(colors.card).padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Kelime veya sayfa no (örn. 12) ara...", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(9.dp)
                        )
                        Button(
                            onClick = {
                                val asNum = searchQuery.trim().toIntOrNull()
                                if (asNum != null && asNum in 1..doc.pageCount) {
                                    jumpToPage(asNum - 1)
                                } else if (searchQuery.isNotBlank()) {
                                    searching = true
                                    scope.launch {
                                        val contentHits = withContext(Dispatchers.Default) {
                                            PdfEngine.searchPagesContainingText(doc.filePath, searchQuery)
                                        }
                                        val noteHits = doc.textNotes
                                            .filter { it.text.lowercase().contains(searchQuery.trim().lowercase()) }
                                            .map { it.pageIndex }
                                        searchHits = (contentHits + noteHits).distinct().sorted()
                                        searching = false
                                        searchHits.firstOrNull()?.let { jumpToPage(it) }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(9.dp)
                        ) { Text(if (searching) "..." else "Bul", fontSize = 12.sp) }
                        if (searchHits.isNotEmpty()) {
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                searchHits.take(8).forEach { pIdx ->
                                    AssistChip(onClick = { jumpToPage(pIdx) }, label = { Text("S.${pIdx + 1}", fontSize = 11.sp) })
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.border)
            }
        }

        if (exportMessage != null) {
            Row(
                modifier = Modifier.fillMaxWidth().background(colors.accentSoft).padding(horizontal = 16.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                    Text(exportMessage!!, fontSize = 12.sp, color = colors.textPrimary)
                }
                IconButton(onClick = { exportMessage = null }, modifier = Modifier.size(22.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(15.dp), tint = colors.textSecondary)
                }
            }
        }

        // MAIN WORKSPACE: Left Visual Thumbnails + Center Viewer/E-Book (with 2-Finger Pinch-Zoom!) + Side Notes
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (isWide && showThumbnailRail && !state.isPdfFullscreen) {
                val visiblePages = if (railBookmarksOnly) doc.bookmarkedPages else (0 until doc.pageCount).toList()
                Column(
                    modifier = Modifier
                        .width(164.dp)
                        .fillMaxHeight()
                        .background(colors.sidebar)
                        .padding(10.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(false to "Tümü (${doc.pageCount})", true to "Ayraç (${doc.bookmarkedPages.size})").forEach { (onlyBm, lbl) ->
                            val sel = railBookmarksOnly == onlyBm
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (sel) colors.accentSoft else colors.cardElevated)
                                    .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(7.dp))
                                    .springClickable(0.95f) { railBookmarksOnly = onlyBm }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, fontSize = 10.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) colors.accent else colors.textSecondary, maxLines = 1)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (visiblePages.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.BookmarkBorder, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(24.dp))
                                Text("Henüz sayfa ayracı yok", fontSize = 11.sp, color = colors.textMuted)
                            }
                        }
                    } else {
                        LazyColumn(
                            state = thumbListState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(visiblePages, key = { it }) { pageIdx ->
                                PdfThumbnailItem(
                                    filePath = doc.filePath,
                                    pageIndex = pageIdx,
                                    rotation = doc.pageRotations[pageIdx] ?: 0,
                                    selected = pageIdx == currentPage || (viewMode == PdfViewMode.EBOOK && isWide && pageIdx == currentPage + 1),
                                    bookmarked = pageIdx in doc.bookmarkedPages,
                                    hasAnnotations = doc.pageDrawings[pageIdx].orEmpty().isNotEmpty() || doc.textNotes.any { it.pageIndex == pageIdx },
                                    onClick = { jumpToPage(pageIdx) }
                                )
                            }
                        }
                    }
                }
                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(colors.border))
            }

            val viewportBg = when {
                readingFilter == PdfReadingFilter.NIGHT -> Color(0xFF07080B)
                viewMode == PdfViewMode.EBOOK && readingFilter == PdfReadingFilter.SEPIA -> Color(0xFF1F1A14)
                viewMode == PdfViewMode.EBOOK -> if (colors.isDark) Color(0xFF131110) else Color(0xFFDDD5C7)
                readingFilter == PdfReadingFilter.SEPIA -> Color(0xFF1A1814)
                else -> if (colors.isDark) Color(0xFF0C0E13) else Color(0xFFE5E9F0)
            }

            val onTapCreateInlineText: (Int, Float, Float) -> Unit = { pIdx, nx, ny ->
                val newId = state.addPdfTextNote(
                    docId = doc.id,
                    pageIndex = pIdx,
                    text = "",
                    colorHex = defaultTextBgHex,
                    x = nx,
                    y = ny,
                    textColorHex = defaultTextColorHex,
                    fontSizeSp = defaultTextFontSp,
                    transparentBg = defaultTextTransparent,
                    allowBlank = true
                )
                activeTextNoteId = newId
                activeRibbonTab = PdfRibbonTab.TEXT
                ribbonExpanded = true
            }

            if (viewMode == PdfViewMode.EBOOK) {
                EbookReaderViewport(
                    doc = doc,
                    currentPage = currentPage,
                    pageTurnForward = pageTurnForward,
                    isWide = isWide,
                    viewportBg = viewportBg,
                    studioMode = studioMode,
                    activeDrawTool = activeDrawTool,
                    inkHex = inkHex,
                    brushWidth = brushWidth,
                    paperColorFilter = paperColorFilter,
                    ebookZoom = ebookZoom,
                    ebookPan = ebookPan,
                    activeTextNoteId = activeTextNoteId,
                    state = state,
                    onZoomPanChange = { z, p -> ebookZoom = z; ebookPan = p },
                    onTurnPage = { next -> jumpToPage(next) },
                    onTapForText = onTapCreateInlineText,
                    onSelectNote = { id ->
                        activeTextNoteId = id
                        if (id != null) {
                            activeRibbonTab = PdfRibbonTab.TEXT
                            ribbonExpanded = true
                        }
                    },
                    onDraggingOverlay = { isDraggingOverlay = it },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            } else {
                val scrollEnabled = (studioMode == PdfStudioMode.READ || studioMode == PdfStudioMode.TEXT) && !isDraggingOverlay

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(viewportBg)
                ) {
                    val isPhone = maxWidth < 600.dp
                    val hPad = if (isPhone) 8.dp else 24.dp
                    val basePageWidth = when {
                        state.isPdfFullscreen && isWide -> 920.dp
                        isWide && !showSideNotes -> 760.dp
                        isWide -> 640.dp
                        else -> (maxWidth - hPad * 2).coerceIn(280.dp, 540.dp)
                    }
                    val scaledWidth = basePageWidth * zoomScale
                    val contentW = maxOf(maxWidth, scaledWidth + hPad * 2)
                    val allowHorizPan = zoomScale > 1.02f && (scaledWidth + hPad * 2) > maxWidth && scrollEnabled

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .twoFingerPinchZoom(doc.id) { zoomFactor, _ ->
                                zoomScale = (zoomScale * zoomFactor).coerceIn(0.65f, 2.8f)
                            }
                            .horizontalScroll(rememberScrollState(), enabled = allowHorizPan)
                    ) {
                        if (viewMode == PdfViewMode.CONTINUOUS) {
                            LazyColumn(
                                state = pagesListState,
                                userScrollEnabled = scrollEnabled,
                                modifier = Modifier.width(contentW).fillMaxHeight(),
                                contentPadding = PaddingValues(vertical = if (isPhone) 12.dp else 22.dp, horizontal = hPad),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(if (isPhone) 14.dp else 20.dp)
                            ) {
                            items(doc.pageCount, key = { "${doc.id}_$it" }) { pageIdx ->
                                InteractivePdfPageCard(
                                    doc = doc,
                                    pageIndex = pageIdx,
                                    targetWidthDp = scaledWidth,
                                    isWide = isWide,
                                    studioMode = studioMode,
                                    activeDrawTool = activeDrawTool,
                                    inkHex = inkHex,
                                    brushWidth = brushWidth,
                                    paperColorFilter = paperColorFilter,
                                    activeTextNoteId = activeTextNoteId,
                                    state = state,
                                    showRibbon = true,
                                    onTapForText = { x, y -> onTapCreateInlineText(pageIdx, x, y) },
                                    onSelectNote = { id ->
                                        activeTextNoteId = id
                                        if (id != null) {
                                            activeRibbonTab = PdfRibbonTab.TEXT
                                            ribbonExpanded = true
                                        }
                                    },
                                    onDraggingOverlay = { isDraggingOverlay = it }
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .width(contentW)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState(), enabled = scrollEnabled)
                                .padding(vertical = 22.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            InteractivePdfPageCard(
                                doc = doc,
                                pageIndex = currentPage,
                                targetWidthDp = scaledWidth,
                                isWide = isWide,
                                studioMode = studioMode,
                                activeDrawTool = activeDrawTool,
                                inkHex = inkHex,
                                brushWidth = brushWidth,
                                paperColorFilter = paperColorFilter,
                                activeTextNoteId = activeTextNoteId,
                                state = state,
                                showRibbon = true,
                                onTapForText = { x, y -> onTapCreateInlineText(currentPage, x, y) },
                                onSelectNote = { id ->
                                    activeTextNoteId = id
                                    if (id != null) {
                                        activeRibbonTab = PdfRibbonTab.TEXT
                                        ribbonExpanded = true
                                    }
                                },
                                onDraggingOverlay = { isDraggingOverlay = it }
                            )
                        }
                    }
                    }

                    // Quick Zoom Reset Pill anchored cleanly to bottom-right viewport corner!
                    if (abs(zoomScale - 1.0f) > 0.05f) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colors.glass,
                            border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.5f)),
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp)
                                .springClickable(0.92f) { zoomScale = 1.0f }
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.ZoomOutMap, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                                Text("%${(zoomScale * 100).roundToInt()} • Sıfırla", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                            }
                        }
                    }
                }
            }

            // Split-Screen Side Notes Panel
            AnimatedVisibility(visible = showSideNotes) {
                Row(modifier = Modifier.fillMaxHeight()) {
                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(colors.border))
                    Column(
                        modifier = Modifier
                            .width(if (isWide) 295.dp else 250.dp)
                            .fillMaxHeight()
                            .background(colors.sidebar)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.StickyNote2, contentDescription = null, tint = colors.accent, modifier = Modifier.size(17.dp))
                                Text("Yan Çalışma Notları", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            }
                            IconButton(onClick = { showSideNotes = false }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                        OutlinedTextField(
                            value = doc.sideNoteText,
                            onValueChange = { state.updatePdfSideNote(doc.id, it) },
                            placeholder = { Text("Sayfa ${currentPage + 1} için notların...", fontSize = 12.5.sp) },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp)
                        )
                        Button(
                            onClick = {
                                state.createStudyNoteFromPdf(doc)
                                exportMessage = "Yan notların, ayraçların ve PDF metin notların Notlar bölümüne aktarıldı."
                                onOpenNotes()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Notora Notu Oluştur", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EbookReaderViewport(
    doc: PdfDocumentItem,
    currentPage: Int,
    pageTurnForward: Boolean,
    isWide: Boolean,
    viewportBg: Color,
    studioMode: PdfStudioMode,
    activeDrawTool: DrawTool,
    inkHex: Long,
    brushWidth: Float,
    paperColorFilter: ColorFilter?,
    ebookZoom: Float,
    ebookPan: Offset,
    activeTextNoteId: String?,
    state: NotoraState,
    onZoomPanChange: (Float, Offset) -> Unit,
    onTurnPage: (Int) -> Unit,
    onTapForText: (Int, Float, Float) -> Unit,
    onSelectNote: (String?) -> Unit,
    onDraggingOverlay: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNotoraColors.current
    val twoPageSpread = isWide && doc.pageCount > 1
    val leftPageIdx = if (twoPageSpread) (currentPage / 2) * 2 else currentPage
    val rightPageIdx = if (twoPageSpread && leftPageIdx + 1 < doc.pageCount) leftPageIdx + 1 else null

    val shownLastIdx = rightPageIdx ?: leftPageIdx
    val progress = ((shownLastIdx + 1).toFloat() / doc.pageCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val remainingPages = (doc.pageCount - (shownLastIdx + 1)).coerceAtLeast(0)
    val estMinutesLeft = (remainingPages * 1.5).roundToInt().coerceAtLeast(if (remainingPages > 0) 1 else 0)
    val step = if (twoPageSpread) 2 else 1

    // Keep latest zoom/pan in remembered state holders so pointerInput always reads fresh values!
    val latestZoom = rememberUpdatedState(ebookZoom)
    val latestPan = rememberUpdatedState(ebookPan)

    Column(
        modifier = modifier.background(viewportBg),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Book Stage with 2-Finger Pinch-to-Zoom + Zoomed Pan + Tactile Page-Turn Animation!
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .twoFingerPinchZoom(doc.id) { zoomFactor, panDelta ->
                    val newZoom = (latestZoom.value * zoomFactor).coerceIn(1.0f, 3.0f)
                    val newPan = if (newZoom <= 1.01f) Offset.Zero else {
                        val maxPan = (newZoom - 1f) * 480f
                        Offset(
                            (latestPan.value.x + panDelta.x).coerceIn(-maxPan, maxPan),
                            (latestPan.value.y + panDelta.y).coerceIn(-maxPan, maxPan)
                        )
                    }
                    onZoomPanChange(newZoom, newPan)
                }
                .then(
                    if (ebookZoom > 1.02f && studioMode == PdfStudioMode.READ) {
                        Modifier.pointerInput(doc.id, ebookZoom) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                val maxPan = (latestZoom.value - 1f) * 480f
                                onZoomPanChange(
                                    latestZoom.value,
                                    Offset(
                                        (latestPan.value.x + drag.x).coerceIn(-maxPan, maxPan),
                                        (latestPan.value.y + drag.y).coerceIn(-maxPan, maxPan)
                                    )
                                )
                            }
                        }
                    } else Modifier
                )
                .padding(horizontal = if (isWide) 24.dp else 10.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = ebookZoom
                        scaleY = ebookZoom
                        translationX = ebookPan.x
                        translationY = ebookPan.y
                    },
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = leftPageIdx,
                    transitionSpec = {
                        val dir = if (pageTurnForward) 1 else -1
                        (slideInHorizontally(animationSpec = tween(300)) { width -> dir * (width / 3) } +
                            fadeIn(animationSpec = tween(240)) +
                            scaleIn(initialScale = 0.96f, animationSpec = tween(280)))
                            .togetherWith(
                                slideOutHorizontally(animationSpec = tween(260)) { width -> -dir * (width / 3) } +
                                    fadeOut(animationSpec = tween(200)) +
                                    scaleOut(targetScale = 0.96f, animationSpec = tween(240))
                            )
                    }
                ) { spreadStart ->
                    val spreadRight = if (twoPageSpread && spreadStart + 1 < doc.pageCount) spreadStart + 1 else null
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val maxH = maxHeight
                        val maxW = maxWidth
                        val singlePageW = if (spreadRight != null) {
                            minOf((maxW - 76.dp) / 2f, maxH * 0.72f).coerceIn(240.dp, 540.dp)
                        } else {
                            minOf(maxW - 48.dp, maxH * 0.74f).coerceIn(260.dp, 620.dp)
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF1F1C18),
                            shadowElevation = 20.dp,
                            border = BorderStroke(1.dp, Color(0x44FFFFFF))
                        ) {
                            Row(
                                modifier = Modifier.padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                InteractivePdfPageCard(
                                    doc = doc,
                                    pageIndex = spreadStart,
                                    targetWidthDp = singlePageW,
                                    isWide = isWide,
                                    studioMode = studioMode,
                                    activeDrawTool = activeDrawTool,
                                    inkHex = inkHex,
                                    brushWidth = brushWidth,
                                    paperColorFilter = paperColorFilter,
                                    activeTextNoteId = activeTextNoteId,
                                    state = state,
                                    showHeaderBar = false,
                                    showRibbon = true,
                                    cornerShape = if (spreadRight != null) RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 2.dp, bottomEnd = 2.dp) else RoundedCornerShape(10.dp),
                                    onTapForText = { x, y -> onTapForText(spreadStart, x, y) },
                                    onSelectNote = onSelectNote,
                                    onDraggingOverlay = onDraggingOverlay
                                )

                                if (spreadRight != null) {
                                    Box(
                                        modifier = Modifier
                                            .width(12.dp)
                                            .height((singlePageW / 0.72f).coerceAtMost(maxH - 16.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0x38000000), Color(0x78000000), Color(0x38000000))
                                                )
                                            )
                                    )
                                    InteractivePdfPageCard(
                                        doc = doc,
                                        pageIndex = spreadRight,
                                        targetWidthDp = singlePageW,
                                        isWide = isWide,
                                        studioMode = studioMode,
                                        activeDrawTool = activeDrawTool,
                                        inkHex = inkHex,
                                        brushWidth = brushWidth,
                                        paperColorFilter = paperColorFilter,
                                        activeTextNoteId = activeTextNoteId,
                                        state = state,
                                        showHeaderBar = false,
                                        showRibbon = true,
                                        cornerShape = RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 10.dp, bottomEnd = 10.dp),
                                        onTapForText = { x, y -> onTapForText(spreadRight, x, y) },
                                        onSelectNote = onSelectNote,
                                        onDraggingOverlay = onDraggingOverlay
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating Tactile Page-Turn Side Buttons
            if (leftPageIdx > 0 && ebookZoom <= 1.05f) {
                Surface(
                    shape = CircleShape,
                    color = colors.card.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .size(42.dp)
                        .springClickable(0.9f) { onTurnPage((leftPageIdx - step).coerceAtLeast(0)) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Önceki Sayfa", tint = colors.textPrimary, modifier = Modifier.size(24.dp))
                    }
                }
            }
            if (shownLastIdx < doc.pageCount - 1 && ebookZoom <= 1.05f) {
                Surface(
                    shape = CircleShape,
                    color = colors.card.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, colors.border),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(42.dp)
                        .springClickable(0.9f) { onTurnPage((leftPageIdx + step).coerceAtMost(doc.pageCount - 1)) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Sonraki Sayfa", tint = colors.textPrimary, modifier = Modifier.size(24.dp))
                    }
                }
            }

            // Zoom Reset Floating Chip when pinched in E-Book Mode!
            if (ebookZoom > 1.04f) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.glass,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.55f)),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .springClickable(0.92f) { onZoomPanChange(1.0f, Offset.Zero) }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.ZoomOutMap, contentDescription = null, tint = colors.accent, modifier = Modifier.size(14.dp))
                        Text("%${(ebookZoom * 100).roundToInt()} • Sıfırla", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                    }
                }
            }
        }

        // Bottom E-Book Reading Progress & Quick Bookmarks Bar
        Surface(color = colors.sidebar.copy(alpha = 0.96f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Text(
                            if (rightPageIdx != null) "Sayfa ${leftPageIdx + 1}-${rightPageIdx + 1} / ${doc.pageCount}"
                            else "Sayfa ${leftPageIdx + 1} / ${doc.pageCount}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary
                        )
                        StatusPill("%${(progress * 100).roundToInt()} okundu", colors.accent)
                        if (remainingPages > 0) Text("~$estMinutesLeft dk kaldı", fontSize = 11.sp, color = colors.textMuted)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (doc.bookmarkedPages.isNotEmpty()) {
                            Row(
                                modifier = Modifier.widthIn(max = 220.dp).horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                doc.bookmarkedPages.forEach { bmPage ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(colors.warning.copy(alpha = 0.16f))
                                            .springClickable(0.94f) { onTurnPage(bmPage) }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("Ayraç S.${bmPage + 1}", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = colors.warning)
                                    }
                                }
                            }
                        }
                        FilledTonalButton(
                            onClick = { state.togglePdfBookmark(doc.id, leftPageIdx) },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                if (leftPageIdx in doc.bookmarkedPages) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                tint = if (leftPageIdx in doc.bookmarkedPages) colors.warning else colors.accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(if (leftPageIdx in doc.bookmarkedPages) "Ayracı Kaldır" else "Ayraç Ekle", fontSize = 11.sp)
                        }
                    }
                }
                if (doc.pageCount > 1) {
                    Slider(
                        value = leftPageIdx.toFloat(),
                        onValueChange = { onTurnPage(it.roundToInt()) },
                        valueRange = 0f..(doc.pageCount - 1).toFloat(),
                        modifier = Modifier.fillMaxWidth().height(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SilkBookmarkRibbon(
    bookmarked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ribbonColor by animateColorAsState(
        targetValue = if (bookmarked) Color(0xFFDC2626) else Color(0x551F2937),
        animationSpec = tween(220)
    )
    val heightAnim by animateFloatAsState(
        targetValue = if (bookmarked) 44f else 26f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)
    )
    Box(
        modifier = modifier
            .width(28.dp)
            .height(heightAnim.dp)
            .springClickable(0.92f) { onClick() }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h)
                lineTo(w / 2f, h - 10.dp.toPx())
                lineTo(0f, h)
                close()
            }
            drawPath(path, color = ribbonColor)
            if (bookmarked) {
                drawLine(
                    color = Color(0xFFFDE047).copy(alpha = 0.7f),
                    start = Offset(w * 0.5f, 4.dp.toPx()),
                    end = Offset(w * 0.5f, h - 14.dp.toPx()),
                    strokeWidth = 1.4.dp.toPx()
                )
            }
        }
    }
}

@Composable
private fun PdfThumbnailItem(
    filePath: String,
    pageIndex: Int,
    rotation: Int,
    selected: Boolean,
    bookmarked: Boolean,
    hasAnnotations: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalNotoraColors.current
    var thumb by remember(filePath, pageIndex, rotation) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(filePath, pageIndex, rotation) {
        thumb = withContext(Dispatchers.Default) {
            PdfEngine.renderPage(filePath, pageIndex, targetWidthPx = 200, rotationDegrees = rotation)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.accentSoft else colors.card)
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.accent else colors.border, RoundedCornerShape(10.dp))
            .springClickable(0.95f) { onClick() }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            if (thumb != null) {
                Image(bitmap = thumb!!, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            } else {
                Text("${pageIndex + 1}", fontSize = 13.sp, color = Color.Gray)
            }
        }
        Spacer(Modifier.height(5.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Sayfa ${pageIndex + 1}", fontSize = 11.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) colors.accent else colors.textSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                if (hasAnnotations) Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(colors.info))
                if (bookmarked) Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = colors.warning, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun InteractivePdfPageCard(
    doc: PdfDocumentItem,
    pageIndex: Int,
    targetWidthDp: Dp,
    isWide: Boolean,
    studioMode: PdfStudioMode,
    activeDrawTool: DrawTool,
    inkHex: Long,
    brushWidth: Float,
    paperColorFilter: ColorFilter?,
    activeTextNoteId: String?,
    state: NotoraState,
    showHeaderBar: Boolean = true,
    showRibbon: Boolean = true,
    cornerShape: RoundedCornerShape = RoundedCornerShape(10.dp),
    onTapForText: (Float, Float) -> Unit,
    onSelectNote: (String?) -> Unit,
    onDraggingOverlay: (Boolean) -> Unit
) {
    val colors = LocalNotoraColors.current
    val rotation = doc.pageRotations[pageIndex] ?: 0
    val renderPx = if (isWide) 1300 else 1050

    var bmp by remember(doc.filePath, pageIndex, rotation) { mutableStateOf<ImageBitmap?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val activePoints = remember { mutableStateListOf<DrawPoint>() }

    LaunchedEffect(doc.filePath, pageIndex, rotation) {
        bmp = withContext(Dispatchers.Default) {
            PdfEngine.renderPage(doc.filePath, pageIndex, targetWidthPx = renderPx, rotationDegrees = rotation)
        }
    }

    val pageStrokes = doc.pageDrawings[pageIndex].orEmpty()
    val pageNotes = doc.textNotes.filter { it.pageIndex == pageIndex }
    val isBookmarked = pageIndex in doc.bookmarkedPages
    val effectiveWidth = if (activeDrawTool == DrawTool.HIGHLIGHTER) (brushWidth * 3.8f).coerceAtLeast(18f) else brushWidth
    val effectiveAlpha = when (activeDrawTool) {
        DrawTool.HIGHLIGHTER -> 0.36f
        DrawTool.HIGHLIGHT_BOX -> 0.24f
        else -> 1f
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (showHeaderBar) {
            Row(
                modifier = Modifier.width(targetWidthDp).padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Sayfa ${pageIndex + 1} / ${doc.pageCount}", fontSize = 11.sp, color = colors.textMuted, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (pageStrokes.isNotEmpty()) StatusPill("${pageStrokes.size} çizim", colors.info)
                    if (pageNotes.isNotEmpty()) StatusPill("${pageNotes.size} not", colors.warning)
                    if (isBookmarked) StatusPill("Ayraçlı", colors.success)
                }
            }
        }

        val currentBmp = bmp
        val aspect = if (currentBmp != null) currentBmp.width.toFloat() / currentBmp.height.coerceAtLeast(1).toFloat() else 0.707f

        Surface(
            modifier = Modifier.width(targetWidthDp).aspectRatio(aspect),
            shape = cornerShape,
            color = Color.White,
            shadowElevation = if (showHeaderBar) 12.dp else 0.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .then(
                        when (studioMode) {
                            PdfStudioMode.DRAW -> Modifier.pointerInput(doc.id, pageIndex, activeDrawTool, inkHex, brushWidth) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        activePoints.clear()
                                        val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                        val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                        activePoints.add(DrawPoint((offset.x / w).coerceIn(0f, 1f), (offset.y / h).coerceIn(0f, 1f)))
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                        val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                        val pt = DrawPoint((change.position.x / w).coerceIn(0f, 1f), (change.position.y / h).coerceIn(0f, 1f))
                                        if (activeDrawTool == DrawTool.PEN || activeDrawTool == DrawTool.HIGHLIGHTER) activePoints.add(pt)
                                        else if (activePoints.size >= 2) activePoints[1] = pt else activePoints.add(pt)
                                    },
                                    onDragEnd = {
                                        if (activePoints.size >= 2) {
                                            state.addPdfStroke(
                                                doc.id,
                                                pageIndex,
                                                DrawStroke(state.newId("pdrw"), activeDrawTool, inkHex, effectiveWidth, effectiveAlpha, activePoints.toList())
                                            )
                                        }
                                        activePoints.clear()
                                    },
                                    onDragCancel = { activePoints.clear() }
                                )
                            }
                            PdfStudioMode.ERASER -> Modifier.pointerInput(doc.id, pageIndex) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                    state.erasePdfStrokeNear(doc.id, pageIndex, (change.position.x / w).coerceIn(0f, 1f), (change.position.y / h).coerceIn(0f, 1f))
                                }
                            }
                            PdfStudioMode.TEXT -> Modifier.pointerInput(doc.id, pageIndex) {
                                detectTapGestures { offset ->
                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                    onTapForText((offset.x / w).coerceIn(0.02f, 0.78f), (offset.y / h).coerceIn(0.02f, 0.88f))
                                }
                            }
                            PdfStudioMode.READ -> Modifier.pointerInput(doc.id, pageIndex) {
                                detectTapGestures { onSelectNote(null) }
                            }
                        }
                    )
            ) {
                if (currentBmp != null) {
                    Image(
                        bitmap = currentBmp,
                        contentDescription = "PDF Sayfa ${pageIndex + 1}",
                        contentScale = ContentScale.FillBounds,
                        colorFilter = paperColorFilter,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), color = colors.accent)
                    }
                }

                // Vector Annotations Layer
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val bg = pageStrokes.filter { it.tool == DrawTool.HIGHLIGHTER || it.tool == DrawTool.HIGHLIGHT_BOX }
                    val fg = pageStrokes.filterNot { it.tool == DrawTool.HIGHLIGHTER || it.tool == DrawTool.HIGHLIGHT_BOX }
                    bg.forEach { drawPdfOverlayStroke(it) }
                    fg.forEach { drawPdfOverlayStroke(it) }
                    if (activePoints.size >= 2) {
                        drawPdfOverlayStroke(DrawStroke("prev", activeDrawTool, inkHex, effectiveWidth, effectiveAlpha, activePoints.toList()))
                    }
                }

                if (showRibbon) {
                    SilkBookmarkRibbon(
                        bookmarked = isBookmarked,
                        onClick = { state.togglePdfBookmark(doc.id, pageIndex) },
                        modifier = Modifier.align(Alignment.TopEnd).padding(end = 18.dp)
                    )
                }

                if (!showHeaderBar) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x88111827))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("${pageIndex + 1}", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Medium)
                    }
                }

                // Direct Inline Editable & Smoothly Draggable Text Boxes + Stamps!
                pageNotes.forEach { note ->
                    key(note.id) {
                        DraggableInlinePdfTextBox(
                            note = note,
                            selected = note.id == activeTextNoteId,
                            canvasSize = canvasSize,
                            onSelect = { onSelectNote(note.id) },
                            onTextChange = { newTxt -> state.updatePdfTextNote(doc.id, note.copy(text = newTxt)) },
                            onPositionCommit = { nx, ny -> state.updatePdfTextNote(doc.id, note.copy(x = nx, y = ny)) },
                            onDelete = {
                                state.deletePdfTextNote(doc.id, note.id)
                                if (activeTextNoteId == note.id) onSelectNote(null)
                            },
                            onDraggingChange = onDraggingOverlay
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DraggableInlinePdfTextBox(
    note: PdfTextNote,
    selected: Boolean,
    canvasSize: IntSize,
    onSelect: () -> Unit,
    onTextChange: (String) -> Unit,
    onPositionCommit: (Float, Float) -> Unit,
    onDelete: () -> Unit,
    onDraggingChange: (Boolean) -> Unit
) {
    val colors = LocalNotoraColors.current
    val density = LocalDensity.current
    val focusRequester = remember { FocusRequester() }

    // Smooth live drag state committed to workspace on drag end (prevents jank & scroll conflict!)
    var liveX by remember(note.id, note.x) { mutableStateOf(note.x) }
    var liveY by remember(note.id, note.y) { mutableStateOf(note.y) }
    val latestCanvas = rememberUpdatedState(canvasSize)

    LaunchedEffect(selected) {
        if (selected && note.text.isEmpty()) {
            try { focusRequester.requestFocus() } catch (_: Exception) {}
        }
    }

    val ox = (liveX * canvasSize.width).roundToInt()
    val oy = (liveY * canvasSize.height).roundToInt()

    Row(
        modifier = Modifier
            .offset { IntOffset(ox, oy) }
            .clip(RoundedCornerShape(8.dp))
            .background(if (note.transparentBg) Color.Transparent else Color(note.colorHex).copy(alpha = 0.94f))
            .border(
                width = if (selected) 1.8.dp else if (note.transparentBg) 0.dp else 1.dp,
                color = if (selected) colors.accent else Color(0x30000000),
                shape = RoundedCornerShape(8.dp)
            )
            .pointerInput(note.id) {
                detectDragGestures(
                    onDragStart = {
                        onSelect()
                        onDraggingChange(true)
                    },
                    onDrag = { change, drag ->
                        change.consume()
                        val w = latestCanvas.value.width.coerceAtLeast(1).toFloat()
                        val h = latestCanvas.value.height.coerceAtLeast(1).toFloat()
                        liveX = (liveX + drag.x / w).coerceIn(0.01f, 0.85f)
                        liveY = (liveY + drag.y / h).coerceIn(0.01f, 0.91f)
                    },
                    onDragEnd = {
                        onDraggingChange(false)
                        onPositionCommit(liveX, liveY)
                    },
                    onDragCancel = { onDraggingChange(false) }
                )
            }
            .padding(horizontal = 7.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (selected) {
            Icon(
                Icons.Rounded.DragIndicator,
                contentDescription = "Taşı",
                tint = colors.accent,
                modifier = Modifier.size(15.dp)
            )
        }
        Box(
            modifier = Modifier
                .widthIn(min = if (selected) 88.dp else 28.dp, max = 280.dp)
                .pointerInput(note.id) {
                    detectTapGestures { onSelect() }
                }
        ) {
            if (selected) {
                if (note.text.isEmpty()) {
                    Text(
                        "Buraya yaz...",
                        fontSize = with(density) { note.fontSizeSp.sp },
                        color = Color(note.textColorHex).copy(alpha = 0.45f)
                    )
                }
                BasicTextField(
                    value = note.text,
                    onValueChange = onTextChange,
                    textStyle = TextStyle(
                        fontSize = with(density) { note.fontSizeSp.sp },
                        fontWeight = FontWeight.SemiBold,
                        color = Color(note.textColorHex),
                        lineHeight = (note.fontSizeSp + 4).sp
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier.focusRequester(focusRequester)
                )
            } else {
                Text(
                    text = note.text.ifBlank { "Metin..." },
                    fontSize = with(density) { note.fontSizeSp.sp },
                    fontWeight = FontWeight.SemiBold,
                    color = Color(note.textColorHex),
                    lineHeight = (note.fontSizeSp + 4).sp
                )
            }
        }
        if (selected) {
            IconButton(onClick = onDelete, modifier = Modifier.size(20.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = "Sil", tint = colors.danger, modifier = Modifier.size(14.dp))
            }
        }
    }
}

private fun DrawScope.drawPdfOverlayStroke(stroke: DrawStroke) {
    if (stroke.points.size < 2) return
    val baseColor = Color(stroke.colorHex)
    val start = Offset(stroke.points.first().x * size.width, stroke.points.first().y * size.height)
    val end = Offset(stroke.points.last().x * size.width, stroke.points.last().y * size.height)

    when (stroke.tool) {
        DrawTool.PEN, DrawTool.HIGHLIGHTER -> {
            val path = Path().apply {
                moveTo(start.x, start.y)
                for (i in 1 until stroke.points.size) lineTo(stroke.points[i].x * size.width, stroke.points[i].y * size.height)
            }
            drawPath(
                path = path,
                color = baseColor.copy(alpha = stroke.alpha),
                style = Stroke(
                    width = stroke.strokeWidth,
                    cap = if (stroke.tool == DrawTool.HIGHLIGHTER) StrokeCap.Square else StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
        DrawTool.LINE -> drawLine(baseColor.copy(alpha = stroke.alpha), start, end, stroke.strokeWidth, StrokeCap.Round)
        DrawTool.RECTANGLE -> drawRoundRect(
            color = baseColor.copy(alpha = stroke.alpha),
            topLeft = Offset(min(start.x, end.x), min(start.y, end.y)),
            size = Size(max(2f, abs(end.x - start.x)), max(2f, abs(end.y - start.y))),
            cornerRadius = CornerRadius(8f, 8f),
            style = Stroke(width = stroke.strokeWidth)
        )
        DrawTool.HIGHLIGHT_BOX -> {
            val tl = Offset(min(start.x, end.x), min(start.y, end.y))
            val sz = Size(max(4f, abs(end.x - start.x)), max(4f, abs(end.y - start.y)))
            drawRoundRect(baseColor.copy(alpha = 0.24f), tl, sz, CornerRadius(10f, 10f))
            drawRoundRect(baseColor.copy(alpha = 0.85f), tl, sz, CornerRadius(10f, 10f), style = Stroke(width = stroke.strokeWidth.coerceAtMost(4f)))
        }
        DrawTool.CIRCLE -> drawOval(
            color = baseColor.copy(alpha = stroke.alpha),
            topLeft = Offset(min(start.x, end.x), min(start.y, end.y)),
            size = Size(max(2f, abs(end.x - start.x)), max(2f, abs(end.y - start.y))),
            style = Stroke(width = stroke.strokeWidth)
        )
        DrawTool.ARROW -> {
            drawLine(baseColor, start, end, stroke.strokeWidth, StrokeCap.Round)
            val ang = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
            val len = (stroke.strokeWidth * 3.8f).coerceIn(16f, 34f)
            drawLine(baseColor, end, Offset(end.x - (len * cos(ang - PI / 6)).toFloat(), end.y - (len * sin(ang - PI / 6)).toFloat()), stroke.strokeWidth, StrokeCap.Round)
            drawLine(baseColor, end, Offset(end.x - (len * cos(ang + PI / 6)).toFloat(), end.y - (len * sin(ang + PI / 6)).toFloat()), stroke.strokeWidth, StrokeCap.Round)
        }
    }
}
