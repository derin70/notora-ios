package com.notora.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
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
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.notora.app.data.BlockType
import com.notora.app.data.DrawPoint
import com.notora.app.data.DrawStroke
import com.notora.app.data.DrawTool
import com.notora.app.data.ImageDisplayMode
import com.notora.app.data.NoteBlock
import com.notora.app.data.NoteImageAttachment
import com.notora.app.data.NotePage
import com.notora.app.data.NoteTemplate
import com.notora.app.data.NotoraState
import com.notora.app.data.PaperStyle
import com.notora.app.data.PlatformServices
import com.notora.app.theme.LocalNotoraColors
import org.jetbrains.compose.resources.painterResource
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val InkPalette = listOf(
    0xFFFDE047L, // Sarı Fosforlu
    0xFFF3F4F6L, // Beyaz
    0xFF818CF8L, // İndigo
    0xFF38BDF8L, // Turkuaz
    0xFF34D399L, // Zümrüt Fosforlu
    0xFFF472B6L, // Pembe Fosforlu
    0xFFF87171L, // Kırmızı
    0xFF1F2937L  // Koyu Mürekkep
)

private fun templateIcon(template: NoteTemplate): ImageVector = when (template) {
    NoteTemplate.BLANK -> Icons.Rounded.Description
    NoteTemplate.CORNELL -> Icons.Rounded.School
    NoteTemplate.WEEKLY_REVIEW -> Icons.Rounded.EventRepeat
    NoteTemplate.PROJECT_PLAN -> Icons.Rounded.AccountTree
    NoteTemplate.BOOK_SUMMARY -> Icons.Rounded.MenuBook
    NoteTemplate.WORKOUT_LOG -> Icons.Rounded.FitnessCenter
}

@Composable
fun NotesScreen(
    state: NotoraState,
    isWide: Boolean,
    initialEditorMode: Int = 0
) {
    val colors = LocalNotoraColors.current
    val notes = state.workspace.notes
    var searchQuery by remember { mutableStateOf("") }
    var tabIndex by remember { mutableStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showMetaDialog by remember { mutableStateOf(false) }
    var mobileEditing by remember { mutableStateOf(false) }
    val wordFocusMode = state.isWordFullscreen

    val filteredNotes = notes.filter { page ->
        val matchesFav = tabIndex == 0 || page.isFavorite
        val q = searchQuery.trim().lowercase()
        val matchesQuery = q.isEmpty() ||
            page.title.lowercase().contains(q) ||
            page.category.lowercase().contains(q) ||
            page.blocks.any { it.content.lowercase().contains(q) || it.detail.lowercase().contains(q) }
        matchesFav && matchesQuery
    }

    val activeNote = notes.firstOrNull { it.id == state.selectedNoteId } ?: filteredNotes.firstOrNull()

    if (showCreateDialog) {
        NoteCreateWithTemplateDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, cat, color, template ->
                state.createNote(title, "", cat, color, template, template.coverKey)
                showCreateDialog = false
                if (!isWide) mobileEditing = true
            }
        )
    }

    if (showMetaDialog && activeNote != null) {
        NoteMetaDialog(
            initialTitle = activeNote.title,
            initialCategory = activeNote.category,
            initialColor = activeNote.coverColorHex,
            initialCoverKey = activeNote.coverImageKey,
            onDismiss = { showMetaDialog = false },
            onConfirm = { title, cat, color, coverKey ->
                state.updateNoteMeta(activeNote.id, title, activeNote.icon, cat, color, coverKey)
                showMetaDialog = false
            }
        )
    }

    if (isWide) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (!wordFocusMode) {
                Column(
                    modifier = Modifier
                        .width(272.dp)
                        .fillMaxHeight()
                        .background(colors.sidebar)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Notlar & Eskiz", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        FilledTonalIconButton(onClick = { showCreateDialog = true }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = "Yeni Sayfa", tint = colors.accent, modifier = Modifier.size(18.dp))
                        }
                    }
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Sayfalarda ara...", fontSize = 12.5.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(17.dp)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    SegmentedTabs(listOf("Tümü (${notes.size})", "Favoriler"), tabIndex, onSelect = { tabIndex = it })
                    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        filteredNotes.forEach { page ->
                            NoteListItem(page = page, selected = page.id == activeNote?.id) {
                                state.selectedNoteId = page.id
                            }
                        }
                    }
                }

                Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(colors.border))
            }

            Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                if (activeNote != null) {
                    NoteEditorPane(
                        page = activeNote,
                        state = state,
                        showBack = false,
                        onBack = {},
                        onOpenMeta = { showMetaDialog = true },
                        initialEditorMode = initialEditorMode,
                        wordFocusMode = wordFocusMode,
                        onToggleWordFocusMode = { state.isWordFullscreen = !state.isWordFullscreen }
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        EmptyStateCard(
                            icon = Icons.Rounded.EditNote,
                            title = "İlk Notunu Oluştur",
                            subtitle = "Minimal görsel şablonlarla yaz, açılır kutularla aktif tekrar yap, noktalı/çizgili kağıtta çizim yap ve galeriden fotoğraf ekle.",
                            buttonLabel = "Görsel Şablon Seç"
                        ) { showCreateDialog = true }
                    }
                }
            }
        }
    } else {
        if (mobileEditing && activeNote != null) {
            NoteEditorPane(
                page = activeNote,
                state = state,
                showBack = true,
                onBack = { state.isWordFullscreen = false; mobileEditing = false },
                onOpenMeta = { showMetaDialog = true },
                initialEditorMode = initialEditorMode,
                wordFocusMode = wordFocusMode,
                onToggleWordFocusMode = { state.isWordFullscreen = !state.isWordFullscreen }
            )
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PageHeader(
                    title = "Notlar & Çizim",
                    subtitle = "${notes.size} sayfa",
                    action = {
                        Button(onClick = { showCreateDialog = true }, shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Yeni")
                        }
                    }
                )
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Ara...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
                SegmentedTabs(listOf("Tümü", "Favoriler"), tabIndex, onSelect = { tabIndex = it })
                if (filteredNotes.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Rounded.EditNote,
                        title = "Henüz Sayfa Yok",
                        subtitle = "Görsel şablonlarla ilk notunu veya çizim sayfanı hemen oluştur.",
                        buttonLabel = "Şablon Seç"
                    ) { showCreateDialog = true }
                } else {
                    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredNotes.forEach { page ->
                            val thumbRes = bannerResourceForKey(page.coverImageKey)
                            NotoraCard(
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { state.selectedNoteId = page.id; mobileEditing = true },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(page.coverColorHex).copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (thumbRes != null) {
                                            Image(painter = painterResource(thumbRes), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            Icon(Icons.Rounded.Description, contentDescription = null, tint = Color(page.coverColorHex), modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(page.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${page.category} • ${page.blocks.size} blok" +
                                                (if (page.images.isNotEmpty()) " • ${page.images.size} fotoğraf" else "") +
                                                (if (page.drawings.isNotEmpty()) " • ${page.drawings.size} çizim" else ""),
                                            fontSize = 11.5.sp,
                                            color = colors.textMuted
                                        )
                                    }
                                    if (page.isFavorite) Icon(Icons.Rounded.Star, contentDescription = null, tint = colors.warning, modifier = Modifier.size(16.dp))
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
private fun NoteListItem(page: NotePage, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalNotoraColors.current
    val thumbRes = bannerResourceForKey(page.coverImageKey)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) colors.accentSoft else Color.Transparent)
            .springClickable(0.97f) { onClick() }
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Color(page.coverColorHex).copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            if (thumbRes != null) {
                Image(painter = painterResource(thumbRes), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                Icon(Icons.Rounded.Description, contentDescription = null, tint = if (selected) colors.accent else colors.textSecondary, modifier = Modifier.size(15.dp))
            }
        }
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(page.title, style = MaterialTheme.typography.labelLarge, color = if (selected) colors.accent else colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(page.category, fontSize = 10.5.sp, color = colors.textMuted, maxLines = 1)
                if (page.images.isNotEmpty()) Icon(Icons.Rounded.Image, contentDescription = null, tint = colors.info, modifier = Modifier.size(11.dp))
                if (page.drawings.isNotEmpty()) Icon(Icons.Rounded.Draw, contentDescription = null, tint = colors.accent, modifier = Modifier.size(11.dp))
            }
        }
        if (page.isFavorite) Icon(Icons.Rounded.Star, contentDescription = null, tint = colors.warning, modifier = Modifier.size(13.dp))
    }
}

@Composable
private fun NoteEditorPane(
    page: NotePage,
    state: NotoraState,
    showBack: Boolean,
    onBack: () -> Unit,
    onOpenMeta: () -> Unit,
    initialEditorMode: Int = 0,
    wordFocusMode: Boolean = false,
    onToggleWordFocusMode: () -> Unit = {}
) {
    val colors = LocalNotoraColors.current
    val coverColor = Color(page.coverColorHex)
    val coverRes = bannerResourceForKey(page.coverImageKey)
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var copiedNotice by remember(page.id) { mutableStateOf(false) }
    var editorMode by remember(page.id) {
        mutableStateOf(
            when {
                initialEditorMode == 1 -> 2
                page.isWordDocument || page.wordDoc.bodyText.isNotBlank() || page.wordDoc.floatingImages.isNotEmpty() -> 0
                else -> 1
            }
        )
    }
    var isDraggingWordImage by remember(page.id) { mutableStateOf(false) }
    var popupImage by remember { mutableStateOf<NoteImageAttachment?>(null) }

    val wordCount = if (editorMode == 0) {
        page.wordDoc.bodyText.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    } else {
        page.blocks.sumOf { b ->
            (b.content + " " + b.detail).trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        }
    }
    val readMin = ((wordCount + 179) / 180).coerceAtLeast(1)

    if (popupImage != null) {
        val curImg = page.images.firstOrNull { it.id == popupImage!!.id } ?: popupImage!!
        NoteImagePopupDialog(
            image = curImg,
            onToggleMode = { state.toggleNoteImageMode(page.id, curImg.id) },
            onCaptionChange = { state.updateNoteImageCaption(page.id, curImg.id, it) },
            onDelete = {
                state.deleteNoteImage(page.id, curImg.id)
                popupImage = null
            },
            onDismiss = { popupImage = null }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactPhone = maxWidth < 600.dp

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState(), enabled = editorMode != 2 && !isDraggingWordImage),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Minimal Visual Cover Banner (Smoothly hides in Word Focus Mode!)
            AnimatedVisibility(visible = !(editorMode == 0 && wordFocusMode)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isCompactPhone) 78.dp else 124.dp)
                        .background(coverColor.copy(alpha = 0.2f))
                ) {
                    if (coverRes != null) {
                        Image(painter = painterResource(coverRes), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x55000000), Color(0xB8101218)))))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = if (isCompactPhone) 10.dp else 22.dp, vertical = if (isCompactPhone) 10.dp else 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())
                        ) {
                            if (showBack) {
                                IconButton(
                                    onClick = {
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                        onBack()
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = Color.White)
                                }
                            }
                            StatusPill(page.category, Color(0xFFE5E7EB))
                            StatusPill("$wordCount kelime", Color(0xFFD1D5DB))
                            if (!isCompactPhone) StatusPill("~$readMin dk", Color(0xFFD1D5DB))
                            if (copiedNotice) StatusPill("Kopyalandı", colors.success)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(state.exportNoteToMarkdown(page)))
                                    copiedNotice = true
                                },
                                modifier = Modifier.size(if (isCompactPhone) 34.dp else 40.dp)
                            ) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Markdown", tint = Color(0xFFE5E7EB), modifier = Modifier.size(17.dp)) }
                            IconButton(
                                onClick = { state.toggleNoteFavorite(page.id) },
                                modifier = Modifier.size(if (isCompactPhone) 34.dp else 40.dp)
                            ) {
                                Icon(if (page.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder, contentDescription = null, tint = if (page.isFavorite) colors.warning else Color(0xFFE5E7EB), modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = onOpenMeta,
                                modifier = Modifier.size(if (isCompactPhone) 34.dp else 40.dp)
                            ) { Icon(Icons.Rounded.Palette, contentDescription = "Kapak", tint = Color(0xFFE5E7EB), modifier = Modifier.size(18.dp)) }
                            IconButton(
                                onClick = { state.deleteNote(page.id); onBack() },
                                modifier = Modifier.size(if (isCompactPhone) 34.dp else 40.dp)
                            ) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = colors.danger, modifier = Modifier.size(18.dp)) }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (editorMode == 0 && wordFocusMode) Modifier.fillMaxWidth()
                        else Modifier.widthIn(max = if (editorMode == 0) 1120.dp else 880.dp)
                    )
                    .padding(
                        horizontal = if (isCompactPhone) 10.dp else if (editorMode == 0) 18.dp else 24.dp,
                        vertical = if (isCompactPhone) 10.dp else 16.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(if (isCompactPhone) 10.dp else 12.dp)
            ) {
                if (isCompactPhone) {
                    // iPhone 17 / Compact Phone: Full-width Title ABOVE full-width Mode Switcher (never squishes title!)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(coverColor.copy(alpha = 0.16f))
                                .springClickable(0.92f) { onOpenMeta() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null, tint = coverColor, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        BasicTextField(
                            value = page.title,
                            onValueChange = { state.updateNoteMeta(page.id, it, page.icon, page.category, page.coverColorHex) },
                            textStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary, letterSpacing = (-0.3).sp),
                            cursorBrush = SolidColor(colors.accent),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    SegmentedTabs(
                        options = listOf("Belge (Word)", "Bloklar", "Çizim (${page.drawings.size})"),
                        selectedIndex = editorMode,
                        onSelect = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            editorMode = it
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(coverColor.copy(alpha = 0.16f))
                                    .springClickable(0.92f) { onOpenMeta() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, tint = coverColor, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            BasicTextField(
                                value = page.title,
                                onValueChange = { state.updateNoteMeta(page.id, it, page.icon, page.category, page.coverColorHex) },
                                textStyle = TextStyle(fontSize = 23.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary, letterSpacing = (-0.4).sp),
                                cursorBrush = SolidColor(colors.accent),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        SegmentedTabs(
                            options = listOf("Belge (Word)", "Bloklar", "Çizim (${page.drawings.size})"),
                            selectedIndex = editorMode,
                            onSelect = {
                                focusManager.clearFocus(force = true)
                                keyboardController?.hide()
                                editorMode = it
                            }
                        )
                    }
                }

            HorizontalDivider(color = colors.borderSubtle)

            if (editorMode == 0) {
                // MICROSOFT WORD-STYLE DOCUMENT STUDIO (A4 Sheet, Ribbon, Floating Draggable/Resizable Images, Tables, Find & Replace, Export PDF & Print!)
                WordDocumentEditor(
                    page = page,
                    state = state,
                    focusMode = wordFocusMode,
                    onToggleFocusMode = onToggleWordFocusMode,
                    onDraggingImageChange = { isDraggingWordImage = it }
                )
            } else if (editorMode == 1) {
                // Pop-up Thumbnail Strip for POPUP_CHIP attached photos
                val popupChips = page.images.filter { it.displayMode == ImageDisplayMode.POPUP_CHIP }
                if (popupChips.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        popupChips.forEach { img ->
                            val bmp = remember(img.filePath) { PlatformServices.loadImageBitmap(img.filePath) }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.card)
                                    .border(1.dp, colors.accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                    .springClickable(0.95f) { popupImage = img }
                                    .padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (bmp != null) {
                                    Image(bitmap = bmp, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(38.dp).clip(RoundedCornerShape(7.dp)))
                                } else {
                                    Icon(Icons.Rounded.Image, contentDescription = null, tint = colors.accent, modifier = Modifier.size(28.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(img.caption.ifBlank { "Pop-up Fotoğraf" }, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary, maxLines = 1)
                                    Text("Büyütmek için dokun", fontSize = 10.sp, color = colors.accent)
                                }
                            }
                        }
                    }
                }

                // Text & Active-Recall Toggle Blocks
                page.blocks.forEachIndexed { idx, block ->
                    NoteBlockEditorRow(
                        block = block,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < page.blocks.lastIndex,
                        onContentChange = { state.updateBlock(page.id, block.id, content = it) },
                        onDetailChange = { state.updateBlock(page.id, block.id, detail = it) },
                        onCheckedChange = { state.updateBlock(page.id, block.id, checked = it) },
                        onMoveUp = { state.moveBlock(page.id, block.id, up = true) },
                        onMoveDown = { state.moveBlock(page.id, block.id, up = false) },
                        onDelete = { state.deleteBlock(page.id, block.id) }
                    )
                }

                // Full-Page Inline Attached Photos
                val fullPageImages = page.images.filter { it.displayMode == ImageDisplayMode.FULL_PAGE }
                if (fullPageImages.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        fullPageImages.forEach { img ->
                            val bmp = remember(img.filePath) { PlatformServices.loadImageBitmap(img.filePath) }
                            NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = img.caption,
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 420.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { popupImage = img }
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                                        Text("Görsel bulunamadı", color = colors.textMuted)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    BasicTextField(
                                        value = img.caption,
                                        onValueChange = { state.updateNoteImageCaption(page.id, img.id, it) },
                                        textStyle = TextStyle(fontSize = 12.5.sp, color = colors.textSecondary),
                                        cursorBrush = SolidColor(colors.accent),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        decorationBox = { inner ->
                                            if (img.caption.isEmpty()) Text("Fotoğraf açıklaması ekle...", fontSize = 12.sp, color = colors.textMuted)
                                            inner()
                                        }
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        AssistChip(onClick = { popupImage = img }, label = { Text("Pop-up", fontSize = 11.sp) })
                                        AssistChip(onClick = { state.toggleNoteImageMode(page.id, img.id) }, label = { Text("Küçült", fontSize = 11.sp) })
                                        IconButton(onClick = { state.deleteNoteImage(page.id, img.id) }, modifier = Modifier.size(28.dp)) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = colors.danger, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Add Block + Gallery Photo Attachment Bar
                NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("Blok & Fotoğraf Ekle")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    PlatformServices.pickImageFromDevice { path ->
                                        if (path != null) state.addNoteImage(page.id, path, ImageDisplayMode.FULL_PAGE)
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Tam Sayfa Fotoğraf", fontSize = 11.5.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    PlatformServices.pickImageFromDevice { path ->
                                        if (path != null) state.addNoteImage(page.id, path, ImageDisplayMode.POPUP_CHIP)
                                    }
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Pop-up Fotoğraf", fontSize = 11.5.sp)
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BlockType.entries.forEach { bt ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.cardElevated)
                                    .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                                    .springClickable(0.94f) { state.addBlock(page.id, bt) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(bt.shortTag, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.accent)
                                Spacer(Modifier.width(5.dp))
                                Text(bt.label, fontSize = 12.sp, color = colors.textPrimary)
                            }
                        }
                    }
                }
            } else {
                // GoodNotes-Inspired Drawing Studio with 4 Paper Styles + Redo!
                NoteDrawingCanvasSection(
                    page = page,
                    canRedo = state.canRedoNoteDrawing(page.id),
                    onAddStroke = { state.addDrawingStroke(page.id, it) },
                    onUndo = { state.undoDrawingStroke(page.id) },
                    onRedo = { state.redoDrawingStroke(page.id) },
                    onClear = { state.clearDrawings(page.id) },
                    onPaperStyleChange = { state.updateNotePaperStyle(page.id, it) },
                    idGenerator = { state.newId("drw") }
                )
            }

            Spacer(Modifier.height(72.dp))
        }
    }
    }
}

@Composable
private fun NoteImagePopupDialog(
    image: NoteImageAttachment,
    onToggleMode: () -> Unit,
    onCaptionChange: (String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalNotoraColors.current
    val bmp = remember(image.filePath) { PlatformServices.loadImageBitmap(image.filePath) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f).heightIn(max = 760.dp),
            shape = RoundedCornerShape(18.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(image.caption.ifBlank { "Fotoğraf Önizleme" }, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(onClick = onToggleMode, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                if (image.displayMode == ImageDisplayMode.FULL_PAGE) "Pop-up Moduna Al" else "Tam Sayfa Göster",
                                fontSize = 12.sp
                            )
                        }
                        IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", tint = colors.danger) }
                        IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = colors.textSecondary) }
                    }
                }
                Box(
                    modifier = Modifier.weight(1f, fill = false).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF0D0F14)),
                    contentAlignment = Alignment.Center
                ) {
                    if (bmp != null) {
                        Image(bitmap = bmp, contentDescription = image.caption, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp))
                    } else {
                        Text("Görsel yüklenemedi", color = colors.textMuted, modifier = Modifier.padding(32.dp))
                    }
                }
                OutlinedTextField(
                    value = image.caption,
                    onValueChange = onCaptionChange,
                    label = { Text("Fotoğraf Notu / Başlığı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                )
            }
        }
    }
}

@Composable
private fun NoteDrawingCanvasSection(
    page: NotePage,
    canRedo: Boolean,
    onAddStroke: (DrawStroke) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onClear: () -> Unit,
    onPaperStyleChange: (PaperStyle) -> Unit,
    idGenerator: () -> String
) {
    val colors = LocalNotoraColors.current
    var activeTool by remember { mutableStateOf(DrawTool.PEN) }
    var inkHex by remember { mutableStateOf(if (colors.isDark) 0xFFF3F4F6L else 0xFF1F2937L) }
    var brushWidth by remember { mutableStateOf(5f) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    val activePoints = remember { mutableStateListOf<DrawPoint>() }

    val effectiveWidth = if (activeTool == DrawTool.HIGHLIGHTER) (brushWidth * 3.8f).coerceAtLeast(18f) else brushWidth
    val effectiveAlpha = when (activeTool) {
        DrawTool.HIGHLIGHTER -> 0.36f
        DrawTool.HIGHLIGHT_BOX -> 0.24f
        else -> 1f
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NotoraCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(11.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val toolMeta = listOf(
                    Triple(DrawTool.PEN, "Kalem", Icons.Rounded.Edit),
                    Triple(DrawTool.HIGHLIGHTER, "Fosforlu", Icons.Rounded.BorderColor),
                    Triple(DrawTool.RECTANGLE, "Dikdörtgen", Icons.Rounded.CropSquare),
                    Triple(DrawTool.CIRCLE, "Daire", Icons.Rounded.RadioButtonUnchecked),
                    Triple(DrawTool.ARROW, "Ok", Icons.Rounded.NorthEast),
                    Triple(DrawTool.LINE, "Çizgi", Icons.Rounded.HorizontalRule),
                    Triple(DrawTool.HIGHLIGHT_BOX, "Vurgu Kutusu", Icons.Rounded.Highlight)
                )
                toolMeta.forEach { (tool, label, icon) ->
                    val sel = activeTool == tool
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) colors.accentSoft else colors.cardElevated)
                            .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(8.dp))
                            .springClickable(0.94f) {
                                activeTool = tool
                                if (tool == DrawTool.HIGHLIGHTER || tool == DrawTool.HIGHLIGHT_BOX) {
                                    inkHex = 0xFFFDE047L
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = if (sel) colors.accent else colors.textSecondary, modifier = Modifier.size(14.dp))
                        Text(label, fontSize = 11.5.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) colors.accent else colors.textPrimary)
                    }
                }
            }

            Spacer(Modifier.height(9.dp))

            // Color Palette + Brush Width + 4 GoodNotes Paper Styles + Undo/Redo/Clear
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    InkPalette.forEach { hex ->
                        val sel = hex == inkHex
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(if (sel) 2.5.dp else 1.dp, if (sel) colors.accent else colors.border, CircleShape)
                                .springClickable(0.9f) { inkHex = hex }
                        )
                    }
                }

                Box(modifier = Modifier.width(1.dp).height(20.dp).background(colors.border))

                listOf("İnce" to 3f, "Orta" to 6f, "Kalın" to 11f).forEach { (lbl, w) ->
                    val sel = brushWidth == w
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (sel) colors.accentSoft else colors.cardElevated)
                            .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(7.dp))
                            .springClickable(0.93f) { brushWidth = w }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(lbl, fontSize = 11.5.sp, color = if (sel) colors.accent else colors.textSecondary, fontWeight = FontWeight.Medium)
                    }
                }

                Box(modifier = Modifier.width(1.dp).height(20.dp).background(colors.border))

                // Paper Pattern Selector (GoodNotes Style: Noktalı / Çizgili / Kareli / Düz)
                PaperStyle.entries.forEach { style ->
                    val sel = page.paperStyle == style
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (sel) colors.accent else colors.cardElevated)
                            .border(1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(7.dp))
                            .springClickable(0.93f) { onPaperStyleChange(style) }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(style.label, fontSize = 11.sp, color = if (sel) Color.White else colors.textSecondary, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium)
                    }
                }

                Box(modifier = Modifier.width(1.dp).height(20.dp).background(colors.border))

                FilledTonalIconButton(onClick = onUndo, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Geri Al", modifier = Modifier.size(16.dp))
                }
                FilledTonalIconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Yinele", modifier = Modifier.size(16.dp))
                }
                OutlinedButton(onClick = onClear, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("Temizle", fontSize = 11.5.sp, color = colors.danger)
                }
            }
        }

        // Interactive Sketchpad Surface with Paper Patterns
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(490.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (colors.isDark) Color(0xFF14161B) else Color(0xFFFFFFFF))
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .onSizeChanged { canvasSize = it }
                .pointerInput(page.id, activeTool, inkHex, brushWidth) {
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
                            if (activeTool == DrawTool.PEN || activeTool == DrawTool.HIGHLIGHTER) {
                                activePoints.add(pt)
                            } else {
                                if (activePoints.size >= 2) activePoints[1] = pt else activePoints.add(pt)
                            }
                        },
                        onDragEnd = {
                            if (activePoints.size >= 2) {
                                onAddStroke(
                                    DrawStroke(
                                        id = idGenerator(),
                                        tool = activeTool,
                                        colorHex = inkHex,
                                        strokeWidth = effectiveWidth,
                                        alpha = effectiveAlpha,
                                        points = activePoints.toList()
                                    )
                                )
                            }
                            activePoints.clear()
                        },
                        onDragCancel = { activePoints.clear() }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val patternColor = if (colors.isDark) Color(0xFF282C37) else Color(0xFFE2E6EE)
                when (page.paperStyle) {
                    PaperStyle.DOT_GRID -> {
                        val step = 24.dp.toPx()
                        var x = step
                        while (x < size.width) {
                            var y = step
                            while (y < size.height) {
                                drawCircle(patternColor, radius = 1.25.dp.toPx(), center = Offset(x, y))
                                y += step
                            }
                            x += step
                        }
                    }
                    PaperStyle.LINED -> {
                        val step = 28.dp.toPx()
                        var y = step
                        while (y < size.height) {
                            drawLine(patternColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                            y += step
                        }
                        // Classic subtle vertical margin rule
                        drawLine(
                            color = Color(0xFFEF4444).copy(alpha = if (colors.isDark) 0.25f else 0.30f),
                            start = Offset(48.dp.toPx(), 0f),
                            end = Offset(48.dp.toPx(), size.height),
                            strokeWidth = 1.2.dp.toPx()
                        )
                    }
                    PaperStyle.SQUARED -> {
                        val step = 24.dp.toPx()
                        var x = step
                        while (x < size.width) {
                            drawLine(patternColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 0.9.dp.toPx())
                            x += step
                        }
                        var y = step
                        while (y < size.height) {
                            drawLine(patternColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.9.dp.toPx())
                            y += step
                        }
                    }
                    PaperStyle.BLANK -> Unit
                }

                val backgroundStrokes = page.drawings.filter { it.tool == DrawTool.HIGHLIGHTER || it.tool == DrawTool.HIGHLIGHT_BOX }
                val foregroundStrokes = page.drawings.filterNot { it.tool == DrawTool.HIGHLIGHTER || it.tool == DrawTool.HIGHLIGHT_BOX }
                backgroundStrokes.forEach { drawShapeStroke(it) }
                foregroundStrokes.forEach { drawShapeStroke(it) }

                if (activePoints.size >= 2) {
                    drawShapeStroke(
                        DrawStroke("preview", activeTool, inkHex, effectiveWidth, effectiveAlpha, activePoints.toList())
                    )
                }
            }

            if (page.drawings.isEmpty() && activePoints.isEmpty()) {
                Text(
                    "Kalem, Sarı Fosforlu, Dikdörtgen, Daire veya Ok seçip sürükleyerek çiz",
                    fontSize = 12.sp,
                    color = colors.textMuted,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawShapeStroke(stroke: DrawStroke) {
    if (stroke.points.size < 2) return
    val baseColor = Color(stroke.colorHex)
    val start = Offset(stroke.points.first().x * size.width, stroke.points.first().y * size.height)
    val end = Offset(stroke.points.last().x * size.width, stroke.points.last().y * size.height)

    when (stroke.tool) {
        DrawTool.PEN, DrawTool.HIGHLIGHTER -> {
            val path = Path().apply {
                moveTo(start.x, start.y)
                for (i in 1 until stroke.points.size) {
                    val pt = stroke.points[i]
                    lineTo(pt.x * size.width, pt.y * size.height)
                }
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
        DrawTool.LINE -> {
            drawLine(baseColor.copy(alpha = stroke.alpha), start, end, stroke.strokeWidth, StrokeCap.Round)
        }
        DrawTool.RECTANGLE -> {
            val left = min(start.x, end.x)
            val top = min(start.y, end.y)
            val w = max(2f, kotlin.math.abs(end.x - start.x))
            val h = max(2f, kotlin.math.abs(end.y - start.y))
            drawRoundRect(
                color = baseColor.copy(alpha = stroke.alpha),
                topLeft = Offset(left, top),
                size = Size(w, h),
                cornerRadius = CornerRadius(8f, 8f),
                style = Stroke(width = stroke.strokeWidth)
            )
        }
        DrawTool.HIGHLIGHT_BOX -> {
            val left = min(start.x, end.x)
            val top = min(start.y, end.y)
            val w = max(4f, kotlin.math.abs(end.x - start.x))
            val h = max(4f, kotlin.math.abs(end.y - start.y))
            drawRoundRect(baseColor.copy(alpha = 0.24f), Offset(left, top), Size(w, h), CornerRadius(10f, 10f))
            drawRoundRect(baseColor.copy(alpha = 0.85f), Offset(left, top), Size(w, h), CornerRadius(10f, 10f), style = Stroke(width = stroke.strokeWidth.coerceAtMost(4f)))
        }
        DrawTool.CIRCLE -> {
            val left = min(start.x, end.x)
            val top = min(start.y, end.y)
            val w = max(2f, kotlin.math.abs(end.x - start.x))
            val h = max(2f, kotlin.math.abs(end.y - start.y))
            drawOval(baseColor.copy(alpha = stroke.alpha), Offset(left, top), Size(w, h), style = Stroke(width = stroke.strokeWidth))
        }
        DrawTool.ARROW -> {
            drawLine(baseColor.copy(alpha = stroke.alpha), start, end, stroke.strokeWidth, StrokeCap.Round)
            val angle = atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
            val headLen = (stroke.strokeWidth * 3.8f).coerceIn(16f, 34f)
            val a1 = angle - PI / 6.0
            val a2 = angle + PI / 6.0
            drawLine(baseColor, end, Offset(end.x - (headLen * cos(a1)).toFloat(), end.y - (headLen * sin(a1)).toFloat()), stroke.strokeWidth, StrokeCap.Round)
            drawLine(baseColor, end, Offset(end.x - (headLen * cos(a2)).toFloat(), end.y - (headLen * sin(a2)).toFloat()), stroke.strokeWidth, StrokeCap.Round)
        }
    }
}

@Composable
private fun NoteBlockEditorRow(
    block: NoteBlock,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onContentChange: (String) -> Unit,
    onDetailChange: (String) -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalNotoraColors.current
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.Top) {
        Box(modifier = Modifier.weight(1f)) {
            when (block.type) {
                BlockType.HEADING_1 -> BlockInput(block.content, "Başlık 1...", TextStyle(fontSize = 21.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary), onContentChange)
                BlockType.HEADING_2 -> BlockInput(block.content, "Alt başlık...", TextStyle(fontSize = 16.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary), onContentChange)
                BlockType.PARAGRAPH -> BlockInput(block.content, "Bir şeyler yaz...", TextStyle(fontSize = 14.5.sp, lineHeight = 23.sp, color = colors.textPrimary), onContentChange)
                BlockType.TODO -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = block.checked, onCheckedChange = onCheckedChange, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        BlockInput(block.content, "Yapılacak madde...", TextStyle(fontSize = 14.5.sp, color = if (block.checked) colors.textMuted else colors.textPrimary, textDecoration = if (block.checked) TextDecoration.LineThrough else TextDecoration.None), onContentChange)
                    }
                }
                BlockType.BULLET -> {
                    Row(verticalAlignment = Alignment.Top) {
                        Text("•", fontSize = 18.sp, color = colors.accent, modifier = Modifier.padding(end = 9.dp))
                        BlockInput(block.content, "Liste maddesi...", TextStyle(fontSize = 14.5.sp, lineHeight = 22.sp, color = colors.textPrimary), onContentChange)
                    }
                }
                BlockType.TOGGLE -> {
                    val arrowDeg by animateFloatAsState(targetValue = if (block.checked) 90f else 0f, animationSpec = tween(180))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.cardElevated.copy(alpha = 0.65f))
                            .border(1.dp, colors.border, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onCheckedChange(!block.checked) }, modifier = Modifier.size(24.dp)) {
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = "Aç/Kapat",
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp).rotate(arrowDeg)
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            BlockInput(
                                block.content,
                                "Soru veya açılır başlık...",
                                TextStyle(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = colors.textPrimary),
                                onContentChange
                            )
                        }
                        AnimatedVisibility(visible = block.checked) {
                            Column(modifier = Modifier.padding(start = 28.dp, top = 8.dp)) {
                                HorizontalDivider(color = colors.borderSubtle)
                                Spacer(Modifier.height(8.dp))
                                BlockInput(
                                    block.detail,
                                    "Gizli cevap veya detay açıklaması...",
                                    TextStyle(fontSize = 13.5.sp, lineHeight = 21.sp, color = colors.textSecondary),
                                    onDetailChange
                                )
                            }
                        }
                    }
                }
                BlockType.CALLOUT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(colors.accentSoft).border(1.dp, colors.accent.copy(alpha = 0.25f), RoundedCornerShape(10.dp)).padding(13.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp).padding(top = 1.dp))
                        Spacer(Modifier.width(10.dp))
                        BlockInput(block.content, "Önemli not...", TextStyle(fontSize = 13.5.sp, lineHeight = 20.sp, color = colors.textPrimary), onContentChange)
                    }
                }
                BlockType.QUOTE -> {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.width(3.dp).heightIn(min = 24.dp).background(colors.accent, RoundedCornerShape(2.dp)))
                        Spacer(Modifier.width(12.dp))
                        BlockInput(block.content, "Alıntı...", TextStyle(fontSize = 14.5.sp, fontStyle = FontStyle.Italic, color = colors.textSecondary), onContentChange)
                    }
                }
                BlockType.CODE -> {
                    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFF0D0F14)).border(1.dp, colors.border, RoundedCornerShape(10.dp)).padding(14.dp)) {
                        BlockInput(block.content, "// Kod bloğu...", TextStyle(fontSize = 13.sp, lineHeight = 20.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF93C5FD)), onContentChange)
                    }
                }
                BlockType.DIVIDER -> HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = colors.border)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (canMoveUp) IconButton(onClick = onMoveUp, modifier = Modifier.size(24.dp)) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(15.dp)) }
            if (canMoveDown) IconButton(onClick = onMoveDown, modifier = Modifier.size(24.dp)) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(15.dp)) }
            IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) { Icon(Icons.Rounded.Close, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(14.dp)) }
        }
    }
}

@Composable
private fun BlockInput(value: String, placeholder: String, textStyle: TextStyle, onValueChange: (String) -> Unit) {
    val colors = LocalNotoraColors.current
    Box(modifier = Modifier.fillMaxWidth()) {
        if (value.isEmpty()) Text(placeholder, style = textStyle.copy(color = colors.textMuted))
        BasicTextField(value = value, onValueChange = onValueChange, textStyle = textStyle, cursorBrush = SolidColor(colors.accent), modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun NoteCreateWithTemplateDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Long, NoteTemplate) -> Unit
) {
    val colors = LocalNotoraColors.current
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Genel") }
    var color by remember { mutableStateOf(0xFF6366F1L) }
    var template by remember { mutableStateOf(NoteTemplate.BLANK) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f).widthIn(max = 640.dp).heightIn(max = 680.dp),
            shape = RoundedCornerShape(18.dp),
            color = colors.card,
            border = BorderStroke(1.dp, colors.border),
            tonalElevation = 8.dp
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Yeni Sayfa & Görsel Şablonlar", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                        Text("Her şablon özel minimalist kapak tasarımı ve hazır bloklarla açılır.", fontSize = 12.sp, color = colors.textMuted)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Kapat", tint = colors.textSecondary) }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Sayfa Başlığı") }, singleLine = true, modifier = Modifier.weight(1.4f), shape = RoundedCornerShape(10.dp))
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Kategori") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp))
                }

                SectionLabel("Şablon Galerisi")

                // 2-Column Visual Template Card Grid using the 6 bespoke generated artworks!
                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NoteTemplate.entries.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            pair.forEach { t ->
                                val sel = template == t
                                val res = bannerResourceForKey(t.coverKey)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(112.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(if (sel) 2.5.dp else 1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(12.dp))
                                        .springClickable(0.96f) { template = t }
                                ) {
                                    if (res != null) {
                                        Image(painter = painterResource(res), contentDescription = t.label, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color(0x40000000), Color(0xDC0D0F14))
                                                )
                                            )
                                    )
                                    Column(
                                        modifier = Modifier.fillMaxSize().padding(11.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color.White.copy(alpha = 0.18f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text(t.tag, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .background(if (sel) colors.accent else Color.Black.copy(alpha = 0.35f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    if (sel) Icons.Rounded.Check else templateIcon(t),
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                        Column {
                                            Text(t.label, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = Color.White, maxLines = 1)
                                            Text(t.description, fontSize = 10.5.sp, color = Color(0xFFD1D5DB), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) { Text("İptal") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { onConfirm(title, category, color, template) }, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Sayfayı Oluştur")
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteMetaDialog(
    initialTitle: String,
    initialCategory: String,
    initialColor: Long,
    initialCoverKey: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, Long, String) -> Unit
) {
    val colors = LocalNotoraColors.current
    var title by remember { mutableStateOf(initialTitle) }
    var category by remember { mutableStateOf(initialCategory) }
    var color by remember { mutableStateOf(initialColor) }
    var coverKey by remember { mutableStateOf(initialCoverKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sayfa & Kapak Görseli") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Başlık") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Kategori") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                SectionLabel("Minimalist Kapak Tasarımı")
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CoverVisualOptions.forEach { (key, label) ->
                        val res = bannerResourceForKey(key)
                        val sel = coverKey == key
                        Box(
                            modifier = Modifier
                                .width(114.dp)
                                .height(58.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .border(if (sel) 2.dp else 1.dp, if (sel) colors.accent else colors.border, RoundedCornerShape(9.dp))
                                .springClickable(0.95f) { coverKey = key }
                        ) {
                            if (res != null) Image(painter = painterResource(res), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            Box(modifier = Modifier.fillMaxSize().background(Color(0x88000000)), contentAlignment = Alignment.Center) {
                                Text(label, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1)
                            }
                        }
                    }
                }
                SectionLabel("Vurgu Rengi")
                ColorPickerRow(color) { color = it }
            }
        },
        confirmButton = { Button(onClick = { onConfirm(title, category, color, coverKey) }) { Text("Kaydet") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("İptal") } }
    )
}
