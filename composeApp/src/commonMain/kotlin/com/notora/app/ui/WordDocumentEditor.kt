package com.notora.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatAlignLeft
import androidx.compose.material.icons.automirrored.rounded.FormatAlignRight
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notora.app.data.DrawPoint
import com.notora.app.data.DrawStroke
import com.notora.app.data.DrawTool
import com.notora.app.data.NotePage
import com.notora.app.data.NotoraState
import com.notora.app.data.PdfEngine
import com.notora.app.data.PlatformServices
import com.notora.app.data.WordAlign
import com.notora.app.data.WordDocumentData
import com.notora.app.data.WordFloatingImage
import com.notora.app.data.WordFontFamily
import com.notora.app.data.WordFormatSpan
import com.notora.app.data.WordMargin
import com.notora.app.data.WordPaperTheme
import com.notora.app.data.WordTableData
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

private val WordTextColors = listOf(
    0xFF111827L, // Siyah
    0xFFDC2626L, // Kırmızı
    0xFF2563EBL, // Mavi
    0xFF059669L, // Yeşil
    0xFF7C3AEDL, // Mor
    0xFFD97706L, // Turuncu
    0xFF6B7280L, // Gri
    0xFFF3F4F6L  // Beyaz
)

private val WordHighlightColors = listOf(
    0xFFFEF08AL, // Sarı Fosforlu
    0xFFBBF7D0L, // Yeşil Fosforlu
    0xFFBFDBFEL, // Mavi Fosforlu
    0xFFFBCFE8L, // Pembe Fosforlu
    0xFFFED7AAL  // Şeftali Fosforlu
)

private class WordSpanVisualTransformation(
    private val spans: List<WordFormatSpan>,
    private val findQuery: String
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val len = raw.length
        val styled = buildAnnotatedString {
            append(raw)
            spans.forEach { sp ->
                val s = sp.start.coerceIn(0, len)
                val e = sp.end.coerceIn(0, len)
                if (e > s) {
                    val dec = when {
                        sp.underline && sp.strikethrough -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
                        sp.underline -> TextDecoration.Underline
                        sp.strikethrough -> TextDecoration.LineThrough
                        else -> null
                    }
                    addStyle(
                        SpanStyle(
                            fontWeight = if (sp.bold) FontWeight.Bold else null,
                            fontStyle = if (sp.italic) FontStyle.Italic else null,
                            textDecoration = dec,
                            fontSize = sp.fontSizeSp?.sp ?: androidx.compose.ui.unit.TextUnit.Unspecified,
                            color = sp.textColorHex?.let { Color(it) } ?: Color.Unspecified,
                            background = sp.highlightHex?.let { Color(it).copy(alpha = 0.72f) } ?: Color.Unspecified
                        ),
                        start = s,
                        end = e
                    )
                }
            }
            if (findQuery.isNotBlank()) {
                val q = findQuery.lowercase()
                val lower = raw.lowercase()
                var idx = lower.indexOf(q)
                while (idx >= 0) {
                    addStyle(
                        SpanStyle(background = Color(0xFFF59E0B).copy(alpha = 0.55f), color = Color(0xFF111827)),
                        start = idx,
                        end = (idx + q.length).coerceAtMost(len)
                    )
                    idx = lower.indexOf(q, idx + q.length.coerceAtLeast(1))
                }
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }
}

@Composable
fun WordDocumentEditor(
    page: NotePage,
    state: NotoraState,
    focusMode: Boolean,
    onToggleFocusMode: () -> Unit,
    onDraggingImageChange: (Boolean) -> Unit = {}
) {
    val colors = LocalNotoraColors.current
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val doc = page.wordDoc

    // Ribbon tab: 0 = Giriş, 1 = Ekle, 2 = Düzen & Çıktı
    var ribbonTab by remember { mutableStateOf(0) }
    var tfv by remember(page.id) { mutableStateOf(TextFieldValue(doc.bodyText, TextRange(doc.bodyText.length))) }
    LaunchedEffect(doc.bodyText) {
        if (tfv.text != doc.bodyText) {
            tfv = tfv.copy(text = doc.bodyText, selection = TextRange(tfv.selection.start.coerceIn(0, doc.bodyText.length), tfv.selection.end.coerceIn(0, doc.bodyText.length)))
        }
    }

    // Undo / Redo text history stacks
    val undoStack = remember(page.id) { mutableStateListOf<Pair<String, List<WordFormatSpan>>>() }
    val redoStack = remember(page.id) { mutableStateListOf<Pair<String, List<WordFormatSpan>>>() }

    // Find & Replace state
    var showFindReplace by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }

    // Color & Highlight sub-bars
    var showColorBar by remember { mutableStateOf(false) }
    var showHighlightBar by remember { mutableStateOf(false) }

    // Format Painter state
    var copiedSpanStyle by remember { mutableStateOf<WordFormatSpan?>(null) }

    // Floating image selection & drag state
    var selectedImageId by remember(page.id) { mutableStateOf<String?>(null) }
    var isDraggingImage by remember { mutableStateOf(false) }
    var showCenterGuide by remember { mutableStateOf(false) }
    var pageWidthDp by remember { mutableStateOf(800f) }
    var zoomScale by remember { mutableStateOf(1.0f) }

    // Direct Drawing over A4 Word Page (0 = Yazı, 1 = Çizim, 2 = Silgi)
    var wordDrawMode by remember(page.id) { mutableStateOf(0) }
    var wordDrawTool by remember { mutableStateOf(DrawTool.PEN) }
    var wordInkHex by remember { mutableStateOf(0xFF2563EBL) }
    var wordBrushWidth by remember { mutableStateOf(4.5f) }
    var wordCanvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val wordActivePoints = remember { mutableStateListOf<DrawPoint>() }

    LaunchedEffect(wordDrawMode, isDraggingImage) {
        onDraggingImageChange(wordDrawMode != 0 || isDraggingImage)
    }

    // Export / Print status feedback
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var busyExport by remember { mutableStateOf(false) }

    fun pushUndoSnapshot() {
        undoStack.add(doc.bodyText to doc.spans)
        if (undoStack.size > 40) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun resolveTargetRange(): Pair<Int, Int> {
        val text = tfv.text
        if (text.isEmpty()) return 0 to 0
        val selStart = min(tfv.selection.start, tfv.selection.end).coerceIn(0, text.length)
        val selEnd = max(tfv.selection.start, tfv.selection.end).coerceIn(0, text.length)
        if (selEnd > selStart) return selStart to selEnd
        // No selection -> apply cleanly to current paragraph!
        val lineStart = text.lastIndexOf('\n', (selStart - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', selStart).let { if (it < 0) text.length else it }
        return lineStart to lineEnd
    }

    fun applySpanStyle(mutate: (WordFormatSpan) -> WordFormatSpan) {
        val (s, e) = resolveTargetRange()
        if (e <= s) return
        pushUndoSnapshot()
        val existing = doc.spans.firstOrNull { it.start == s && it.end == e }
        val updated = mutate(existing ?: WordFormatSpan(s, e))
        val nextSpans = doc.spans.filterNot { it.start == s && it.end == e } + updated
        state.updateWordDoc(page.id) { it.copy(spans = nextSpans) }
    }

    fun adjustSpansForTextChange(oldText: String, newText: String, oldSpans: List<WordFormatSpan>): List<WordFormatSpan> {
        if (oldText == newText || oldSpans.isEmpty()) return oldSpans
        var prefix = 0
        val minLen = min(oldText.length, newText.length)
        while (prefix < minLen && oldText[prefix] == newText[prefix]) prefix++
        val delta = newText.length - oldText.length
        return oldSpans.mapNotNull { sp ->
            val ns = if (sp.start >= prefix) (sp.start + delta).coerceIn(0, newText.length) else sp.start.coerceIn(0, newText.length)
            val ne = if (sp.end >= prefix) (sp.end + delta).coerceIn(0, newText.length) else sp.end.coerceIn(0, newText.length)
            if (ne > ns) sp.copy(start = ns, end = ne) else null
        }
    }

    fun insertPrefixAtCurrentLine(prefix: String) {
        val text = tfv.text
        val cur = tfv.selection.start.coerceIn(0, text.length)
        val lineStart = text.lastIndexOf('\n', (cur - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
        pushUndoSnapshot()
        val nextText = text.substring(0, lineStart) + prefix + text.substring(lineStart)
        val nextSpans = adjustSpansForTextChange(text, nextText, doc.spans)
        val newCursor = (cur + prefix.length).coerceIn(0, nextText.length)
        tfv = TextFieldValue(nextText, TextRange(newCursor))
        state.updateWordDoc(page.id) { it.copy(bodyText = nextText, spans = nextSpans) }
    }

    fun insertAtCursor(snippet: String) {
        val text = tfv.text
        val s = min(tfv.selection.start, tfv.selection.end).coerceIn(0, text.length)
        val e = max(tfv.selection.start, tfv.selection.end).coerceIn(0, text.length)
        pushUndoSnapshot()
        val nextText = text.substring(0, s) + snippet + text.substring(e)
        val nextSpans = adjustSpansForTextChange(text, nextText, doc.spans)
        val newCur = (s + snippet.length).coerceIn(0, nextText.length)
        tfv = TextFieldValue(nextText, TextRange(newCur))
        state.updateWordDoc(page.id) { it.copy(bodyText = nextText, spans = nextSpans) }
    }

    // Live document statistics (Word Status Bar)
    val wordCount = remember(doc.bodyText) {
        doc.bodyText.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    }
    val charCount = doc.bodyText.length
    val paraCount = remember(doc.bodyText) {
        if (doc.bodyText.isBlank()) 0 else doc.bodyText.split("\n").count { it.isNotBlank() }
    }
    val estPages = ((wordCount / 280) + 1).coerceAtLeast(1)
    val readMins = ((wordCount + 179) / 180).coerceAtLeast(1)

    val findMatchCount = remember(doc.bodyText, findQuery) {
        if (findQuery.isBlank()) 0
        else {
            val q = findQuery.lowercase()
            val lower = doc.bodyText.lowercase()
            var c = 0; var i = lower.indexOf(q)
            while (i >= 0) { c++; i = lower.indexOf(q, i + q.length.coerceAtLeast(1)) }
            c
        }
    }

    val paperBg = when (doc.paperTheme) {
        WordPaperTheme.WHITE -> Color(0xFFFFFFFF)
        WordPaperTheme.CREAM -> Color(0xFFFBF7EE)
        WordPaperTheme.DARK -> Color(0xFF1A1D26)
    }
    val paperInk = if (doc.paperTheme == WordPaperTheme.DARK) Color(0xFFF1F3F8) else Color(0xFF181C24)
    val paperMuted = if (doc.paperTheme == WordPaperTheme.DARK) Color(0xFF8B95A8) else Color(0xFF64748B)
    val composeFontFamily = when (doc.fontFamily) {
        WordFontFamily.SANS -> FontFamily.SansSerif
        WordFontFamily.SERIF -> FontFamily.Serif
        WordFontFamily.MONO -> FontFamily.Monospace
        WordFontFamily.CURSIVE -> FontFamily.Cursive
    }
    val composeTextAlign = when (doc.alignment) {
        WordAlign.LEFT -> TextAlign.Start
        WordAlign.CENTER -> TextAlign.Center
        WordAlign.RIGHT -> TextAlign.End
        WordAlign.JUSTIFY -> TextAlign.Justify
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. MICROSOFT WORD-STYLE RIBBON TOOLBAR
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Ribbon Tab Headers + Quick Export/Print/Focus Actions
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf("Giriş", "Ekle", "Çizim", "Sayfa & Çıktı").forEachIndexed { idx, label ->
                            val sel = ribbonTab == idx
                            val bg by animateColorAsState(if (sel) colors.accent else colors.cardElevated, tween(160))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .springClickable(0.94f) {
                                        ribbonTab = idx
                                        wordDrawMode = if (idx == 2) 1 else 0
                                        if (idx == 2) {
                                            focusManager.clearFocus(force = true)
                                            keyboardController?.hide()
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 5.5.dp)
                            ) {
                                Text(label, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) Color.White else colors.textSecondary)
                            }
                        }

                        Box(modifier = Modifier.padding(horizontal = 4.dp).width(1.dp).height(18.dp).background(colors.border))

                        // Always-handy Quick Insert Image button right in the top bar!
                        FilledTonalButton(
                            onClick = {
                                PlatformServices.pickImageFromDevice { path ->
                                    if (path != null) {
                                        state.addWordFloatingImage(page.id, path)
                                        statusNotice = "Fotoğraf eklendi — sürükleyerek istediğin yere taşı, sağ alt tutamacıyla boyutlandır."
                                    }
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Fotoğraf Ekle", fontSize = 11.5.sp)
                        }

                        OutlinedButton(
                            onClick = { showFindReplace = !showFindReplace },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 9.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(Icons.Rounded.FindReplace, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Bul/Değiştir", fontSize = 11.sp)
                        }

                        IconButton(onClick = onToggleFocusMode, modifier = Modifier.size(30.dp)) {
                            Icon(
                                if (focusMode) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                contentDescription = "Odak Modu",
                                tint = if (focusMode) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Rounded.KeyboardHide,
                                contentDescription = "Klavyeyi Kapat",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.borderSubtle)

                // Ribbon Tab Content
                when (ribbonTab) {
                    0 -> {
                        // HOME TAB: Undo/Redo, Font, Size, B/I/U/S, Color, Highlight, Styles, Align, Spacing, Lists, Format Painter
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            RibbonIconBtn(Icons.AutoMirrored.Rounded.Undo, "Geri Al", enabled = undoStack.isNotEmpty()) {
                                if (undoStack.isNotEmpty()) {
                                    redoStack.add(doc.bodyText to doc.spans)
                                    val prev = undoStack.removeAt(undoStack.lastIndex)
                                    tfv = TextFieldValue(prev.first, TextRange(prev.first.length))
                                    state.updateWordDoc(page.id) { it.copy(bodyText = prev.first, spans = prev.second) }
                                }
                            }
                            RibbonIconBtn(Icons.AutoMirrored.Rounded.Redo, "Yinele", enabled = redoStack.isNotEmpty()) {
                                if (redoStack.isNotEmpty()) {
                                    undoStack.add(doc.bodyText to doc.spans)
                                    val next = redoStack.removeAt(redoStack.lastIndex)
                                    tfv = TextFieldValue(next.first, TextRange(next.first.length))
                                    state.updateWordDoc(page.id) { it.copy(bodyText = next.first, spans = next.second) }
                                }
                            }

                            RibbonDivider()

                            // Font Family cycle pill
                            RibbonTextPill(doc.fontFamily.label) {
                                val entries = WordFontFamily.entries
                                val next = entries[(entries.indexOf(doc.fontFamily) + 1) % entries.size]
                                state.updateWordDoc(page.id) { it.copy(fontFamily = next) }
                            }

                            // Font Size Stepper
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.cardElevated)
                                    .border(1.dp, colors.border, RoundedCornerShape(8.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { state.updateWordDoc(page.id) { it.copy(baseFontSizeSp = (it.baseFontSizeSp - 1).coerceAtLeast(10)) } },
                                    modifier = Modifier.size(26.dp)
                                ) { Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.textSecondary) }
                                Text("${doc.baseFontSizeSp}pt", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                                IconButton(
                                    onClick = { state.updateWordDoc(page.id) { it.copy(baseFontSizeSp = (it.baseFontSizeSp + 1).coerceAtMost(32)) } },
                                    modifier = Modifier.size(26.dp)
                                ) { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(13.dp), tint = colors.textSecondary) }
                            }

                            RibbonDivider()

                            // Bold / Italic / Underline / Strikethrough
                            RibbonFormatBtn("K", FontWeight.ExtraBold) { applySpanStyle { it.copy(bold = !it.bold) } }
                            RibbonFormatBtn("T", FontWeight.SemiBold, italic = true) { applySpanStyle { it.copy(italic = !it.italic) } }
                            RibbonFormatBtn("A", FontWeight.SemiBold, underline = true) { applySpanStyle { it.copy(underline = !it.underline) } }
                            RibbonFormatBtn("S", FontWeight.Medium, strike = true) { applySpanStyle { it.copy(strikethrough = !it.strikethrough) } }

                            // Text Color & Highlight Toggles
                            RibbonIconBtn(Icons.Rounded.FormatColorText, "Metin Rengi", active = showColorBar) {
                                showColorBar = !showColorBar
                                if (showColorBar) showHighlightBar = false
                            }
                            RibbonIconBtn(Icons.Rounded.BorderColor, "Fosforlu Vurgu", active = showHighlightBar) {
                                showHighlightBar = !showHighlightBar
                                if (showHighlightBar) showColorBar = false
                            }

                            // Format Painter (Biçim Boyacısı!)
                            RibbonIconBtn(
                                Icons.Rounded.FormatPaint,
                                "Biçim Boyacısı",
                                active = copiedSpanStyle != null
                            ) {
                                if (copiedSpanStyle == null) {
                                    val (s, e) = resolveTargetRange()
                                    val found = doc.spans.firstOrNull { it.start <= s && it.end >= e } ?: doc.spans.lastOrNull()
                                    if (found != null) {
                                        copiedSpanStyle = found
                                        statusNotice = "Biçim kopyalandı — uygulamak istediğin metni seçip tekrar Biçim Boyacısına tıkla."
                                    } else {
                                        statusNotice = "Kopyalanacak biçimli bir metin seç."
                                    }
                                } else {
                                    val tpl = copiedSpanStyle!!
                                    applySpanStyle {
                                        it.copy(
                                            bold = tpl.bold,
                                            italic = tpl.italic,
                                            underline = tpl.underline,
                                            strikethrough = tpl.strikethrough,
                                            fontSizeSp = tpl.fontSizeSp,
                                            textColorHex = tpl.textColorHex,
                                            highlightHex = tpl.highlightHex
                                        )
                                    }
                                    copiedSpanStyle = null
                                }
                            }

                            RibbonDivider()

                            // Quick Styles (Word Home Styles)
                            RibbonTextPill("Başlık 1") { applySpanStyle { it.copy(bold = true, fontSizeSp = 24) } }
                            RibbonTextPill("Başlık 2") { applySpanStyle { it.copy(bold = true, fontSizeSp = 19) } }
                            RibbonTextPill("Normal") { applySpanStyle { it.copy(bold = false, italic = false, underline = false, strikethrough = false, fontSizeSp = null, textColorHex = null, highlightHex = null) } }

                            RibbonDivider()

                            // Alignment
                            RibbonIconBtn(Icons.AutoMirrored.Rounded.FormatAlignLeft, "Sola", active = doc.alignment == WordAlign.LEFT) {
                                state.updateWordDoc(page.id) { it.copy(alignment = WordAlign.LEFT) }
                            }
                            RibbonIconBtn(Icons.Rounded.FormatAlignCenter, "Ortala", active = doc.alignment == WordAlign.CENTER) {
                                state.updateWordDoc(page.id) { it.copy(alignment = WordAlign.CENTER) }
                            }
                            RibbonIconBtn(Icons.AutoMirrored.Rounded.FormatAlignRight, "Sağa", active = doc.alignment == WordAlign.RIGHT) {
                                state.updateWordDoc(page.id) { it.copy(alignment = WordAlign.RIGHT) }
                            }
                            RibbonIconBtn(Icons.Rounded.FormatAlignJustify, "Yasla", active = doc.alignment == WordAlign.JUSTIFY) {
                                state.updateWordDoc(page.id) { it.copy(alignment = WordAlign.JUSTIFY) }
                            }

                            // Line Spacing & Lists
                            RibbonTextPill("${doc.lineSpacingMult}x") {
                                val next = when {
                                    doc.lineSpacingMult < 1.3f -> 1.45f
                                    doc.lineSpacingMult < 1.7f -> 1.85f
                                    else -> 1.15f
                                }
                                state.updateWordDoc(page.id) { it.copy(lineSpacingMult = next) }
                            }
                            RibbonIconBtn(Icons.AutoMirrored.Rounded.FormatListBulleted, "Madde İşareti") {
                                insertPrefixAtCurrentLine("• ")
                            }
                            RibbonIconBtn(Icons.Rounded.FormatListNumbered, "Numaralı Liste") {
                                insertPrefixAtCurrentLine("1. ")
                            }
                            RibbonIconBtn(Icons.Rounded.FormatQuote, "Alıntı") {
                                insertPrefixAtCurrentLine("“ ")
                            }
                        }
                    }

                    1 -> {
                        // INSERT TAB: Floating Image, Editable Table, Date, Divider
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    PlatformServices.pickImageFromDevice { path ->
                                        if (path != null) {
                                            state.addWordFloatingImage(page.id, path)
                                            statusNotice = "Fotoğraf sayfaya eklendi — üzerine dokunup sürükle veya sağ alttan boyutlandır."
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Yüzen Fotoğraf Ekle", fontSize = 12.sp)
                            }
                            FilledTonalButton(
                                onClick = { state.addWordTable(page.id, 3, 3) },
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tablo Ekle (3×3)", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { insertAtCursor(formatTurkishDate(todayLocalDate())) },
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tarih Ekle", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { insertAtCursor("\n──────────────────────────────\n") },
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.HorizontalRule, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Ayırıcı Çizgi", fontSize = 12.sp)
                            }
                        }
                    }

                    2 -> {
                        // DRAW DIRECTLY OVER THE WORD PAGE TAB!
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                Triple(0, "Yazı Modu", Icons.Rounded.Title),
                                Triple(1, "Çiz & İşaretle", Icons.Rounded.Edit),
                                Triple(2, "Silgi", Icons.Rounded.CleaningServices)
                            ).forEach { (mIdx, lbl, ic) ->
                                val sel = wordDrawMode == mIdx
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (sel) colors.accent else colors.cardElevated)
                                        .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(8.dp))
                                        .springClickable(0.94f) { wordDrawMode = mIdx }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(ic, contentDescription = null, tint = if (sel) Color.White else colors.textSecondary, modifier = Modifier.size(13.dp))
                                    Text(lbl, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (sel) Color.White else colors.textPrimary)
                                }
                            }
                            RibbonDivider()
                            listOf(
                                Triple(DrawTool.PEN, "Kalem", Icons.Rounded.Edit),
                                Triple(DrawTool.HIGHLIGHTER, "Fosforlu", Icons.Rounded.BorderColor),
                                Triple(DrawTool.RECTANGLE, "Dikdörtgen", Icons.Rounded.CropSquare),
                                Triple(DrawTool.CIRCLE, "Daire", Icons.Rounded.RadioButtonUnchecked),
                                Triple(DrawTool.ARROW, "Ok", Icons.Rounded.NorthEast),
                                Triple(DrawTool.LINE, "Çizgi", Icons.Rounded.HorizontalRule),
                                Triple(DrawTool.HIGHLIGHT_BOX, "Vurgu", Icons.Rounded.Highlight)
                            ).forEach { (tool, lbl, ic) ->
                                val sel = wordDrawMode == 1 && wordDrawTool == tool
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (sel) colors.accentSoft else colors.cardElevated)
                                        .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(8.dp))
                                        .springClickable(0.94f) {
                                            wordDrawMode = 1
                                            wordDrawTool = tool
                                            if (tool == DrawTool.HIGHLIGHTER || tool == DrawTool.HIGHLIGHT_BOX) wordInkHex = 0xFFFDE047L
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(ic, contentDescription = null, tint = if (sel) colors.accent else colors.textSecondary, modifier = Modifier.size(13.dp))
                                    Text(lbl, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) colors.accent else colors.textPrimary)
                                }
                            }
                            RibbonDivider()
                            listOf(0xFFFDE047L, 0xFFEF4444L, 0xFF2563EBL, 0xFF10B981L, 0xFF8B5CF6L, 0xFFF472B6L, 0xFF111827L).forEach { hex ->
                                Box(
                                    modifier = Modifier
                                        .size(21.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(if (wordInkHex == hex) 2.5.dp else 1.dp, colors.accent, CircleShape)
                                        .springClickable(0.9f) { wordInkHex = hex; wordDrawMode = 1 }
                                )
                            }
                            RibbonDivider()
                            listOf("İnce" to 3f, "Orta" to 5f, "Kalın" to 10f).forEach { (lbl, w) ->
                                RibbonTextPill(lbl, active = wordBrushWidth == w) { wordBrushWidth = w }
                            }
                            RibbonIconBtn(Icons.AutoMirrored.Rounded.Undo, "Çizimi Geri Al", enabled = doc.drawings.isNotEmpty()) {
                                state.undoWordStroke(page.id)
                            }
                            RibbonIconBtn(Icons.AutoMirrored.Rounded.Redo, "Çizimi Yinele", enabled = state.canRedoWordStroke(page.id)) {
                                state.redoWordStroke(page.id)
                            }
                            OutlinedButton(
                                onClick = { state.clearWordDrawings(page.id) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp),
                                modifier = Modifier.height(28.dp)
                            ) { Text("Temizle", fontSize = 11.sp, color = colors.danger) }
                        }
                    }

                    else -> {
                        // PAGE LAYOUT & EXPORT TAB: Paper Theme, Margins, Zoom, Export PDF, Print
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Kağıt:", fontSize = 11.5.sp, color = colors.textMuted)
                            WordPaperTheme.entries.forEach { pt ->
                                val sel = doc.paperTheme == pt
                                RibbonTextPill(pt.label, active = sel) {
                                    state.updateWordDoc(page.id) { it.copy(paperTheme = pt) }
                                }
                            }
                            RibbonDivider()
                            Text("Kenar:", fontSize = 11.5.sp, color = colors.textMuted)
                            WordMargin.entries.forEach { mg ->
                                val sel = doc.margin == mg
                                RibbonTextPill(mg.label, active = sel) {
                                    state.updateWordDoc(page.id) { it.copy(margin = mg) }
                                }
                            }
                            RibbonDivider()
                            Button(
                                onClick = {
                                    if (!busyExport) {
                                        busyExport = true
                                        scope.launch {
                                            val out = withContext(Dispatchers.Default) { PdfEngine.exportWordNoteToPdf(page) }
                                            busyExport = false
                                            statusNotice = if (out != null) "Word belgesi PDF olarak kaydedildi: $out" else "PDF dışa aktarılamadı."
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (busyExport) "..." else "PDF Olarak Kaydet", fontSize = 11.5.sp)
                            }
                            FilledTonalButton(
                                onClick = {
                                    if (!busyExport) {
                                        busyExport = true
                                        scope.launch {
                                            val ok = withContext(Dispatchers.Default) { PdfEngine.printWordNote(page) }
                                            busyExport = false
                                            statusNotice = if (ok) "Yazdırma penceresi açıldı." else "Yazdırma başlatılamadı."
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Yazdır", fontSize = 11.5.sp)
                            }
                        }
                    }
                }

                // Expandable Text Color Swatch Row
                AnimatedVisibility(visible = showColorBar) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Metin Rengi:", fontSize = 11.5.sp, color = colors.textMuted)
                        WordTextColors.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(1.dp, colors.border, CircleShape)
                                    .springClickable(0.9f) {
                                        applySpanStyle { it.copy(textColorHex = hex) }
                                        showColorBar = false
                                    }
                            )
                        }
                        TextButton(onClick = { applySpanStyle { it.copy(textColorHex = null) }; showColorBar = false }) {
                            Text("Otomatik", fontSize = 11.sp)
                        }
                    }
                }

                // Expandable Highlight Swatch Row
                AnimatedVisibility(visible = showHighlightBar) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Metin Vurgusu:", fontSize = 11.5.sp, color = colors.textMuted)
                        WordHighlightColors.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(hex))
                                    .border(1.dp, colors.border, RoundedCornerShape(6.dp))
                                    .springClickable(0.9f) {
                                        applySpanStyle { it.copy(highlightHex = hex) }
                                        showHighlightBar = false
                                    }
                            )
                        }
                        TextButton(onClick = { applySpanStyle { it.copy(highlightHex = null) }; showHighlightBar = false }) {
                            Text("Vurguyu Kaldır", fontSize = 11.sp)
                        }
                    }
                }

                // Expandable Find & Replace Bar (Word Ctrl+H)
                AnimatedVisibility(visible = showFindReplace) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = findQuery,
                            onValueChange = { findQuery = it },
                            placeholder = { Text("Bul...", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(9.dp)
                        )
                        OutlinedTextField(
                            value = replaceQuery,
                            onValueChange = { replaceQuery = it },
                            placeholder = { Text("Bununla değiştir...", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(9.dp)
                        )
                        if (findQuery.isNotBlank()) {
                            StatusPill("$findMatchCount eşleşme", colors.accent)
                        }
                        Button(
                            onClick = {
                                if (findQuery.isNotBlank() && findMatchCount > 0) {
                                    pushUndoSnapshot()
                                    val replaced = doc.bodyText.replace(findQuery, replaceQuery, ignoreCase = true)
                                    tfv = TextFieldValue(replaced, TextRange(replaced.length))
                                    state.updateWordDoc(page.id) { it.copy(bodyText = replaced) }
                                    statusNotice = "$findMatchCount eşleşme değiştirildi."
                                }
                            },
                            shape = RoundedCornerShape(9.dp)
                        ) { Text("Tümünü Değiştir", fontSize = 11.5.sp) }
                    }
                }
            }
        }

        // Status Feedback Banner
        if (statusNotice != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.accentSoft)
                    .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = colors.accent, modifier = Modifier.size(15.dp))
                    Text(statusNotice!!, fontSize = 12.sp, color = colors.textPrimary)
                }
                IconButton(onClick = { statusNotice = null }, modifier = Modifier.size(22.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(14.dp))
                }
            }
        }

        // 2. A4 WORD PAPER SHEET WORKSPACE (iPhone 17 Responsive Edge-to-Edge + Silky Vertical Scroll + 2-Finger Pinch-Zoom!)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(if (colors.isDark) Color(0xFF0A0C10) else Color(0xFFE4E7F0))
        ) {
            val deskW = maxWidth
            val isPhone = deskW < 600.dp
            val hMargin = if (isPhone) 4.dp else 14.dp
            val vMargin = if (isPhone) 8.dp else 22.dp
            val baseSheetW = if (isPhone) (deskW - hMargin * 2).value.coerceAtLeast(300f) else 780f
            val targetSheetW = (baseSheetW * zoomScale).coerceIn(280f, 1680f).dp
            val innerW = maxOf(deskW, targetSheetW + hMargin * 2)
            val allowHorizPan = zoomScale > 1.02f && (targetSheetW + hMargin * 2) > deskW && wordDrawMode == 0 && !isDraggingImage
            val effectiveMarginDp = if (isPhone) (doc.margin.paddingDp * 0.42f).coerceIn(14f, 22f) else doc.margin.paddingDp.toFloat()
            val sheetMinH = if (isPhone) 460.dp else 920.dp

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .twoFingerPinchZoom(page.id) { zoomFactor, _ ->
                        zoomScale = (zoomScale * zoomFactor).coerceIn(0.8f, 2.4f)
                    }
                    .horizontalScroll(rememberScrollState(), enabled = allowHorizPan)
            ) {
                Box(
                    modifier = Modifier
                        .width(innerW)
                        .padding(vertical = vMargin, horizontal = hMargin),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Surface(
                        modifier = Modifier
                            .width(minOf(targetSheetW, innerW - hMargin * 2))
                            .heightIn(min = sheetMinH)
                            .onSizeChanged { sz ->
                                wordCanvasSize = sz
                                pageWidthDp = with(density) { sz.width.toDp().value }.coerceAtLeast(280f)
                            },
                shape = RoundedCornerShape(if (isPhone) 10.dp else 6.dp),
                color = paperBg,
                border = BorderStroke(1.dp, if (doc.paperTheme == WordPaperTheme.DARK) colors.border else Color(0xFFD6DBE6)),
                shadowElevation = if (isPhone) 6.dp else 14.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = sheetMinH)
                        .pointerInput(Unit) {
                            detectTapGestures { selectedImageId = null }
                        }
                ) {
                    // Layer A: Behind-Text Floating Images
                    doc.floatingImages.filter { it.behindText }.forEach { img ->
                        DraggableResizableWordImage(
                            img = img,
                            selected = selectedImageId == img.id,
                            pageWidthDp = pageWidthDp,
                            marginDp = effectiveMarginDp,
                            onSelect = { selectedImageId = img.id },
                            onDragStateChange = { dragging, centered ->
                                isDraggingImage = dragging
                                onDraggingImageChange(dragging)
                                showCenterGuide = dragging && centered
                            },
                            onUpdate = { state.updateWordFloatingImage(page.id, it) },
                            onDelete = {
                                state.deleteWordFloatingImage(page.id, img.id)
                                if (selectedImageId == img.id) selectedImageId = null
                            }
                        )
                    }

                    // Layer B: Document Body Text + Editable Word Tables
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = effectiveMarginDp.dp, vertical = (effectiveMarginDp * 0.85f).dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val visualTrans = remember(doc.spans, findQuery) {
                            WordSpanVisualTransformation(doc.spans, findQuery)
                        }

                        Box(modifier = Modifier.fillMaxWidth().heightIn(min = if (isPhone) 380.dp else 560.dp)) {
                            if (tfv.text.isEmpty()) {
                                Text(
                                    "Belgeni yazmaya başla...\n\nİpucu: Yukarıdan 'Fotoğraf Ekle' ile görsel ekleyip sayfa içinde sürükleyebilir ve boyutlandırabilirsin.",
                                    fontSize = doc.baseFontSizeSp.sp,
                                    lineHeight = (doc.baseFontSizeSp * doc.lineSpacingMult).sp,
                                    fontFamily = composeFontFamily,
                                    color = paperMuted.copy(alpha = 0.65f)
                                )
                            }
                            BasicTextField(
                                value = tfv,
                                onValueChange = { nextVal ->
                                    val oldTxt = tfv.text
                                    tfv = nextVal
                                    if (nextVal.text != oldTxt) {
                                        if (abs(nextVal.text.length - oldTxt.length) > 4 || nextVal.text.endsWith(" ") || nextVal.text.endsWith("\n")) {
                                            pushUndoSnapshot()
                                        }
                                        val shifted = adjustSpansForTextChange(oldTxt, nextVal.text, doc.spans)
                                        state.updateWordDoc(page.id) { it.copy(bodyText = nextVal.text, spans = shifted) }
                                    }
                                },
                                visualTransformation = visualTrans,
                                textStyle = TextStyle(
                                    fontSize = doc.baseFontSizeSp.sp,
                                    lineHeight = (doc.baseFontSizeSp * doc.lineSpacingMult).sp,
                                    fontFamily = composeFontFamily,
                                    color = paperInk,
                                    textAlign = composeTextAlign
                                ),
                                cursorBrush = SolidColor(colors.accent),
                                modifier = Modifier.fillMaxWidth().heightIn(min = if (isPhone) 380.dp else 560.dp)
                            )
                        }

                        // Editable Word Tables
                        doc.tables.forEach { tbl ->
                            WordEditableTableView(
                                table = tbl,
                                isDarkPaper = doc.paperTheme == WordPaperTheme.DARK,
                                onUpdate = { state.updateWordTable(page.id, it) },
                                onDelete = { state.deleteWordTable(page.id, tbl.id) }
                            )
                        }
                    }

                    // Layer C: Center Magnetic Alignment Guide Line when dragging an image near center
                    if (showCenterGuide) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .width(1.5.dp)
                                .fillMaxHeight()
                                .background(colors.accent.copy(alpha = 0.75f))
                        )
                    }

                    // Layer D: In-Front-of-Text Floating Draggable & Resizable Images
                    doc.floatingImages.filterNot { it.behindText }.forEach { img ->
                        DraggableResizableWordImage(
                            img = img,
                            selected = selectedImageId == img.id,
                            pageWidthDp = pageWidthDp,
                            marginDp = effectiveMarginDp,
                            onSelect = { selectedImageId = img.id },
                            onDragStateChange = { dragging, centered ->
                                isDraggingImage = dragging
                                onDraggingImageChange(dragging || wordDrawMode != 0)
                                showCenterGuide = dragging && centered
                            },
                            onUpdate = { state.updateWordFloatingImage(page.id, it) },
                            onDelete = {
                                state.deleteWordFloatingImage(page.id, img.id)
                                if (selectedImageId == img.id) selectedImageId = null
                            }
                        )
                    }

                    // Layer E: Direct Freehand / Yellow Highlighter / Shapes Drawing Overlay over the A4 Blank Page!
                    val effectiveW = if (wordDrawTool == DrawTool.HIGHLIGHTER) (wordBrushWidth * 3.8f).coerceAtLeast(18f) else wordBrushWidth
                    val effectiveA = when (wordDrawTool) {
                        DrawTool.HIGHLIGHTER -> 0.36f
                        DrawTool.HIGHLIGHT_BOX -> 0.24f
                        else -> 1f
                    }
                    Canvas(
                        modifier = Modifier
                            .matchParentSize()
                            .then(
                                when (wordDrawMode) {
                                    1 -> Modifier.pointerInput(page.id, wordDrawTool, wordInkHex, wordBrushWidth) {
                                        detectDragGestures(
                                            onDragStart = { off ->
                                                wordActivePoints.clear()
                                                val w = wordCanvasSize.width.coerceAtLeast(1).toFloat()
                                                val h = wordCanvasSize.height.coerceAtLeast(1).toFloat()
                                                wordActivePoints.add(DrawPoint((off.x / w).coerceIn(0f, 1f), (off.y / h).coerceIn(0f, 1f)))
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                val w = wordCanvasSize.width.coerceAtLeast(1).toFloat()
                                                val h = wordCanvasSize.height.coerceAtLeast(1).toFloat()
                                                val pt = DrawPoint((change.position.x / w).coerceIn(0f, 1f), (change.position.y / h).coerceIn(0f, 1f))
                                                if (wordDrawTool == DrawTool.PEN || wordDrawTool == DrawTool.HIGHLIGHTER) wordActivePoints.add(pt)
                                                else if (wordActivePoints.size >= 2) wordActivePoints[1] = pt else wordActivePoints.add(pt)
                                            },
                                            onDragEnd = {
                                                if (wordActivePoints.size >= 2) {
                                                    state.addWordStroke(
                                                        page.id,
                                                        DrawStroke(state.newId("wdrw"), wordDrawTool, wordInkHex, effectiveW, effectiveA, wordActivePoints.toList())
                                                    )
                                                }
                                                wordActivePoints.clear()
                                            },
                                            onDragCancel = { wordActivePoints.clear() }
                                        )
                                    }
                                    2 -> Modifier.pointerInput(page.id) {
                                        detectDragGestures { change, _ ->
                                            change.consume()
                                            val w = wordCanvasSize.width.coerceAtLeast(1).toFloat()
                                            val h = wordCanvasSize.height.coerceAtLeast(1).toFloat()
                                            state.eraseWordStrokeNear(page.id, (change.position.x / w).coerceIn(0f, 1f), (change.position.y / h).coerceIn(0f, 1f))
                                        }
                                    }
                                    else -> Modifier
                                }
                            )
                    ) {
                        val bg = doc.drawings.filter { it.tool == DrawTool.HIGHLIGHTER || it.tool == DrawTool.HIGHLIGHT_BOX }
                        val fg = doc.drawings.filterNot { it.tool == DrawTool.HIGHLIGHTER || it.tool == DrawTool.HIGHLIGHT_BOX }
                        bg.forEach { drawWordPageStroke(it) }
                        fg.forEach { drawWordPageStroke(it) }
                        if (wordActivePoints.size >= 2) {
                            drawWordPageStroke(DrawStroke("prev", wordDrawTool, wordInkHex, effectiveW, effectiveA, wordActivePoints.toList()))
                        }
                    }
                }
            }
                }
            }
            if (abs(zoomScale - 1.0f) > 0.05f) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.glass,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.5f)),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .springClickable(0.92f) { zoomScale = 1.0f }
                ) {
                    Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.ZoomOutMap, contentDescription = null, tint = colors.accent, modifier = Modifier.size(13.dp))
                        Text("%${(zoomScale * 100).roundToInt()} • Sıfırla", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                    }
                }
            }
        }

        // 3. MICROSOFT WORD BOTTOM STATUS BAR (Words, Chars, Paragraphs, Pages, Reading Time, Zoom)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(11.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Sayfa ~$estPages", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary)
                    Text("$wordCount kelime", fontSize = 11.5.sp, color = colors.textSecondary)
                    Text("$charCount karakter", fontSize = 11.5.sp, color = colors.textMuted)
                    Text("$paraCount paragraf", fontSize = 11.5.sp, color = colors.textMuted)
                    Text("~$readMins dk okuma", fontSize = 11.5.sp, color = colors.textMuted)
                    if (doc.floatingImages.isNotEmpty()) StatusPill("${doc.floatingImages.size} fotoğraf", colors.accent)
                    if (doc.drawings.isNotEmpty()) StatusPill("${doc.drawings.size} çizim", colors.warning)
                    if (doc.tables.isNotEmpty()) StatusPill("${doc.tables.size} tablo", colors.info)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { zoomScale = (zoomScale - 0.1f).coerceAtLeast(0.65f) }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.ZoomOut, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                    }
                    Text(
                        "${(zoomScale * 100).roundToInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        modifier = Modifier.clip(RoundedCornerShape(5.dp)).springClickable(0.9f) { zoomScale = 1.0f }.padding(horizontal = 4.dp)
                    )
                    IconButton(onClick = { zoomScale = (zoomScale + 0.1f).coerceAtMost(2.4f) }, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Rounded.ZoomIn, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DraggableResizableWordImage(
    img: WordFloatingImage,
    selected: Boolean,
    pageWidthDp: Float,
    marginDp: Float,
    onSelect: () -> Unit,
    onDragStateChange: (dragging: Boolean, centered: Boolean) -> Unit,
    onUpdate: (WordFloatingImage) -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalNotoraColors.current
    val density = LocalDensity.current
    val bmp = remember(img.filePath) { PlatformServices.loadImageBitmap(img.filePath) }

    // Keep live local drag coordinates for buttery-smooth 120Hz dragging/resizing, commit on drag end!
    var liveX by remember(img.id, img.xDp) { mutableStateOf(img.xDp) }
    var liveY by remember(img.id, img.yDp) { mutableStateOf(img.yDp) }
    var liveW by remember(img.id, img.widthDp) { mutableStateOf(img.widthDp) }
    var liveH by remember(img.id, img.heightDp) { mutableStateOf(img.heightDp) }
    var resizing by remember { mutableStateOf(false) }

    val xPx = with(density) { liveX.dp.roundToPx() }
    val yPx = with(density) { liveY.dp.roundToPx() }

    Box(
        modifier = Modifier
            .offset { IntOffset(xPx, yPx) }
            .width(liveW.dp)
            .wrapContentHeight()
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Contextual Floating Mini-Toolbar above the selected image (Word Picture Layout bar!)
            if (selected) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.glass,
                    border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.55f)),
                    shadowElevation = 8.dp,
                    modifier = Modifier.padding(bottom = 5.dp)
                ) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 5.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        MiniImgAction(Icons.AutoMirrored.Rounded.FormatAlignLeft, "Sola Yasla") {
                            val nx = marginDp
                            liveX = nx
                            onUpdate(img.copy(xDp = nx, yDp = liveY, widthDp = liveW, heightDp = liveH))
                        }
                        MiniImgAction(Icons.Rounded.FormatAlignCenter, "Ortala") {
                            val nx = ((pageWidthDp - liveW) / 2f).coerceAtLeast(8f)
                            liveX = nx
                            onUpdate(img.copy(xDp = nx, yDp = liveY, widthDp = liveW, heightDp = liveH))
                        }
                        MiniImgAction(Icons.AutoMirrored.Rounded.FormatAlignRight, "Sağa Yasla") {
                            val nx = (pageWidthDp - marginDp - liveW).coerceAtLeast(8f)
                            liveX = nx
                            onUpdate(img.copy(xDp = nx, yDp = liveY, widthDp = liveW, heightDp = liveH))
                        }
                        MiniImgAction(Icons.AutoMirrored.Rounded.RotateRight, "Döndür 90°") {
                            onUpdate(img.copy(xDp = liveX, yDp = liveY, widthDp = liveW, heightDp = liveH, rotationDeg = (img.rotationDeg + 90f) % 360f))
                        }
                        MiniImgAction(
                            if (img.behindText) Icons.Rounded.FlipToFront else Icons.Rounded.FlipToBack,
                            if (img.behindText) "Metnin Önüne Al" else "Metnin Arkasına Al",
                            tint = if (img.behindText) colors.warning else colors.textPrimary
                        ) {
                            onUpdate(img.copy(xDp = liveX, yDp = liveY, widthDp = liveW, heightDp = liveH, behindText = !img.behindText))
                        }
                        MiniImgAction(Icons.Rounded.DeleteOutline, "Sil", tint = colors.danger) {
                            onDelete()
                        }
                    }
                }
            }

            // Image Frame with Free Drag-to-Move + Corner Drag-to-Resize Handle
            Box(
                modifier = Modifier
                    .size(width = liveW.dp, height = liveH.dp)
                    .rotate(img.rotationDeg)
                    .clip(RoundedCornerShape(img.cornerRadiusDp.dp))
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) colors.accent else Color(0x33000000),
                        shape = RoundedCornerShape(img.cornerRadiusDp.dp)
                    )
                    .pointerInput(img.id, pageWidthDp) {
                        detectTapGestures { onSelect() }
                    }
                    .pointerInput(img.id, pageWidthDp) {
                        detectDragGestures(
                            onDragStart = {
                                onSelect()
                                onDragStateChange(true, false)
                            },
                            onDrag = { change, drag ->
                                change.consume()
                                val dxDp = with(density) { drag.x.toDp().value }
                                val dyDp = with(density) { drag.y.toDp().value }
                                val rawX = (liveX + dxDp).coerceIn(4f, (pageWidthDp - liveW - 4f).coerceAtLeast(4f))
                                val centerTarget = (pageWidthDp - liveW) / 2f
                                val snapCenter = abs(rawX - centerTarget) < 10f
                                liveX = if (snapCenter) centerTarget else rawX
                                liveY = (liveY + dyDp).coerceIn(4f, 1800f)
                                onDragStateChange(true, snapCenter)
                            },
                            onDragEnd = {
                                onDragStateChange(false, false)
                                onUpdate(img.copy(xDp = liveX, yDp = liveY, widthDp = liveW, heightDp = liveH))
                            },
                            onDragCancel = {
                                onDragStateChange(false, false)
                            }
                        )
                    }
            ) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = img.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1F2937)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                }

                // Live Size Pill while Resizing
                if (resizing || selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xCC0F172A))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("${liveW.roundToInt()} × ${liveH.roundToInt()}", fontSize = 9.5.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Interactive Word-Style Corner Resize Handle (Bottom-Right)
                if (selected) {
                    // Decorative corner dots (top-left, top-right)
                    Box(modifier = Modifier.align(Alignment.TopStart).padding(2.dp).size(9.dp).clip(CircleShape).background(Color.White).border(1.5.dp, colors.accent, CircleShape))
                    Box(modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).size(9.dp).clip(CircleShape).background(Color.White).border(1.5.dp, colors.accent, CircleShape))

                    // Tactile Draggable Resize Knob (Bottom-Right)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                            .border(2.dp, Color.White, CircleShape)
                            .pointerInput(img.id, pageWidthDp) {
                                detectDragGestures(
                                    onDragStart = { resizing = true; onDragStateChange(true, false) },
                                    onDrag = { change, drag ->
                                        change.consume()
                                        val dw = with(density) { drag.x.toDp().value }
                                        val dh = with(density) { drag.y.toDp().value }
                                        liveW = (liveW + dw).coerceIn(72f, (pageWidthDp - liveX - 8f).coerceAtLeast(100f))
                                        liveH = (liveH + dh).coerceIn(56f, 760f)
                                    },
                                    onDragEnd = {
                                        resizing = false
                                        onDragStateChange(false, false)
                                        onUpdate(img.copy(xDp = liveX, yDp = liveY, widthDp = liveW, heightDp = liveH))
                                    },
                                    onDragCancel = {
                                        resizing = false
                                        onDragStateChange(false, false)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.OpenInFull, contentDescription = "Boyutlandır", tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun WordEditableTableView(
    table: WordTableData,
    isDarkPaper: Boolean,
    onUpdate: (WordTableData) -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalNotoraColors.current
    val borderCol = if (isDarkPaper) Color(0xFF374151) else Color(0xFFCBD5E1)
    val cellTextCol = if (isDarkPaper) Color(0xFFF3F4F6) else Color(0xFF111827)
    val headerBg = Color(table.headerTintHex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, borderCol, RoundedCornerShape(8.dp))
    ) {
        // Table Controls Mini-Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isDarkPaper) Color(0xFF232734) else Color(0xFFF1F5F9))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Tablo (${table.rows.size}×${table.rows.firstOrNull()?.size ?: 0})", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textMuted)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = {
                        val cols = table.rows.firstOrNull()?.size ?: 3
                        onUpdate(table.copy(rows = table.rows + listOf(List(cols) { "" })))
                    },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier.height(24.dp)
                ) { Text("+ Satır", fontSize = 10.5.sp) }
                TextButton(
                    onClick = {
                        if ((table.rows.firstOrNull()?.size ?: 0) < 6) {
                            onUpdate(table.copy(rows = table.rows.mapIndexed { idx, r -> r + if (idx == 0) "Sütun ${r.size + 1}" else "" }))
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                    modifier = Modifier.height(24.dp)
                ) { Text("+ Sütun", fontSize = 10.5.sp) }
                IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Tabloyu Sil", tint = colors.danger, modifier = Modifier.size(14.dp))
                }
            }
        }

        table.rows.forEachIndexed { rIdx, row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEachIndexed { cIdx, cellVal ->
                    val isHeader = rIdx == 0
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(if (isHeader) headerBg else Color.Transparent)
                            .border(0.6.dp, borderCol)
                            .padding(horizontal = 8.dp, vertical = 7.dp)
                    ) {
                        BasicTextField(
                            value = cellVal,
                            onValueChange = { nv ->
                                val nextRows = table.rows.mapIndexed { ri, r ->
                                    if (ri == rIdx) r.mapIndexed { ci, c -> if (ci == cIdx) nv else c } else r
                                }
                                onUpdate(table.copy(rows = nextRows))
                            },
                            textStyle = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
                                color = if (isHeader) Color.White else cellTextCol
                            ),
                            cursorBrush = SolidColor(if (isHeader) Color.White else colors.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniImgAction(icon: ImageVector, desc: String, tint: Color? = null, onClick: () -> Unit) {
    val colors = LocalNotoraColors.current
    IconButton(onClick = onClick, modifier = Modifier.size(26.dp)) {
        Icon(icon, contentDescription = desc, tint = tint ?: colors.textPrimary, modifier = Modifier.size(15.dp))
    }
}

@Composable
private fun RibbonDivider() {
    val colors = LocalNotoraColors.current
    Box(modifier = Modifier.padding(horizontal = 2.dp).width(1.dp).height(20.dp).background(colors.border))
}

@Composable
private fun RibbonIconBtn(
    icon: ImageVector,
    desc: String,
    active: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val colors = LocalNotoraColors.current
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (active) colors.accentSoft else Color.Transparent)
            .border(1.dp, if (active) colors.accent else Color.Transparent, RoundedCornerShape(7.dp))
            .then(if (enabled) Modifier.springClickable(0.9f) { onClick() } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            icon,
            contentDescription = desc,
            tint = when {
                !enabled -> colors.textMuted.copy(alpha = 0.4f)
                active -> colors.accent
                else -> colors.textSecondary
            },
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun RibbonFormatBtn(
    letter: String,
    weight: FontWeight,
    italic: Boolean = false,
    underline: Boolean = false,
    strike: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalNotoraColors.current
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(colors.cardElevated)
            .border(1.dp, colors.border, RoundedCornerShape(7.dp))
            .springClickable(0.9f) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter,
            fontSize = 13.sp,
            fontWeight = weight,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            textDecoration = when {
                underline -> TextDecoration.Underline
                strike -> TextDecoration.LineThrough
                else -> TextDecoration.None
            },
            color = colors.textPrimary
        )
    }
}

@Composable
private fun RibbonTextPill(label: String, active: Boolean = false, onClick: () -> Unit) {
    val colors = LocalNotoraColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (active) colors.accentSoft else colors.cardElevated)
            .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(7.dp))
            .springClickable(0.94f) { onClick() }
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(label, fontSize = 11.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = if (active) colors.accent else colors.textPrimary)
    }
}

private fun DrawScope.drawWordPageStroke(stroke: DrawStroke) {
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
