package com.notora.app.data

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.lang.ref.WeakReference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val androidCacheLock = Any()

actual fun <T> withCacheLock(block: () -> T): T = synchronized(androidCacheLock, block)

private var pdfAndroidContext: Context? = null
private var pdfAndroidActivityRef: WeakReference<Activity>? = null
private var pdfPickerLauncherRef: (((PickedPdfResult?) -> Unit) -> Unit)? = null

fun initAndroidPdfEngine(
    activity: Activity,
    launchPicker: ((PickedPdfResult?) -> Unit) -> Unit
) {
    pdfAndroidContext = activity.applicationContext
    pdfAndroidActivityRef = WeakReference(activity)
    pdfPickerLauncherRef = launchPicker
}

fun savePickedPdfUri(context: Context, uri: Uri): PickedPdfResult? {
    return try {
        val dir = File(context.filesDir, "notora_pdfs")
        if (!dir.exists()) dir.mkdirs()

        var displayName = "PDF Belgesi"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0 && cursor.moveToFirst()) {
                val rawName = cursor.getString(nameIdx)
                if (!rawName.isNullOrBlank()) displayName = rawName.removeSuffix(".pdf").removeSuffix(".PDF")
            }
        }

        val outFile = File(dir, "pdf_${System.currentTimeMillis()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output -> input.copyTo(output) }
        } ?: return null

        val pages = PdfEngine.getPageCount(outFile.absolutePath)
        PickedPdfResult(displayName, outFile.absolutePath, pages)
    } catch (_: Exception) {
        null
    }
}

actual object PdfEngine {
    actual fun pickPdfFromDevice(onPicked: (PickedPdfResult?) -> Unit) {
        val launcher = pdfPickerLauncherRef
        if (launcher != null) launcher(onPicked) else onPicked(null)
    }

    actual fun getPageCount(filePath: String): Int {
        return try {
            val file = File(filePath)
            if (!file.exists()) return 1
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer -> renderer.pageCount.coerceAtLeast(1) }
            }
        } catch (_: Exception) {
            1
        }
    }

    actual fun renderPage(filePath: String, pageIndex: Int, targetWidthPx: Int, rotationDegrees: Int): ImageBitmap? {
        val normRot = ((rotationDegrees % 360) + 360) % 360
        val cacheKey = "$filePath#$pageIndex#$targetWidthPx#$normRot"
        val isThumb = targetWidthPx <= 300
        if (isThumb) PdfBitmapCache.getThumb(cacheKey)?.let { return it }
        else PdfBitmapCache.getPage(cacheKey)?.let { return it }

        return try {
            val file = File(filePath)
            if (!file.exists()) return null
            val renderedBmp = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (pageIndex !in 0 until renderer.pageCount) return null
                    renderer.openPage(pageIndex).use { page ->
                        val scale = (targetWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.35f, 3f)
                        val w = (page.width * scale).toInt().coerceIn(100, 1900)
                        val h = (page.height * scale).toInt().coerceIn(120, 2600)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(AndroidColor.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        if (normRot == 0) bmp else rotateBitmap(bmp, normRot)
                    }
                }
            }
            val img = renderedBmp.asImageBitmap()
            if (isThumb) PdfBitmapCache.putThumb(cacheKey, img) else PdfBitmapCache.putPage(cacheKey, img)
            img
        } catch (_: Exception) {
            null
        }
    }

    actual fun searchPagesContainingText(filePath: String, query: String): List<Int> {
        // Android native PdfRenderer does not extract text streams without external parser;
        // fallback searches user annotations/page numbers gracefully in UI.
        return emptyList()
    }

    actual fun exportAnnotatedPdf(doc: PdfDocumentItem): String? {
        val ctx = pdfAndroidContext ?: return null
        return try {
            val srcFile = File(doc.filePath)
            if (!srcFile.exists()) return null
            val outDir = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "NotoraPDFs")
            if (!outDir.exists()) outDir.mkdirs()
            val outFile = File(outDir, "${doc.title.replace(Regex("[^a-zA-Z0-9_\\- ]"), "_")}_duzenli_${System.currentTimeMillis()}.pdf")

            val outPdf = PdfDocument()
            ParcelFileDescriptor.open(srcFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { srcPage ->
                            val rot = ((doc.pageRotations[i] ?: 0) % 360 + 360) % 360
                            val w = (srcPage.width * 2).coerceIn(600, 1500)
                            val h = (srcPage.height * 2).coerceIn(800, 2100)
                            val baseBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            baseBmp.eraseColor(AndroidColor.WHITE)
                            srcPage.render(baseBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                            val bmp = if (rot == 0) baseBmp else rotateBitmap(baseBmp, rot)

                            val canvas = Canvas(bmp)
                            val strokes = doc.pageDrawings[i].orEmpty()
                            strokes.filter { it.tool == DrawTool.HIGHLIGHTER || it.tool == DrawTool.HIGHLIGHT_BOX }
                                .forEach { drawStrokeOnAndroidCanvas(canvas, it, bmp.width.toFloat(), bmp.height.toFloat()) }
                            strokes.filterNot { it.tool == DrawTool.HIGHLIGHTER || it.tool == DrawTool.HIGHLIGHT_BOX }
                                .forEach { drawStrokeOnAndroidCanvas(canvas, it, bmp.width.toFloat(), bmp.height.toFloat()) }

                            doc.textNotes.filter { it.pageIndex == i && it.text.isNotBlank() }.forEach { note ->
                                val nx = note.x * bmp.width
                                val ny = note.y * bmp.height
                                val fontPx = (note.fontSizeSp * (bmp.width / 720f)).coerceIn(18f, 64f)
                                val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = note.textColorHex.toInt()
                                    textSize = fontPx
                                    isFakeBoldText = true
                                }
                                val lines = note.text.lines().take(8)
                                val bw = max(180f, (lines.maxOfOrNull { txtPaint.measureText(it) } ?: 100f) + 36f)
                                val lineH = fontPx * 1.3f
                                val bh = lines.size * lineH + 24f
                                if (!note.transparentBg) {
                                    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = note.colorHex.toInt(); alpha = 235 }
                                    canvas.drawRoundRect(RectF(nx, ny, nx + bw, ny + bh), 14f, 14f, bgPaint)
                                }
                                lines.forEachIndexed { li, line ->
                                    canvas.drawText(line, nx + 16f, ny + 12f + fontPx + li * lineH, txtPaint)
                                }
                            }

                            val outW = if (rot == 90 || rot == 270) srcPage.height else srcPage.width
                            val outH = if (rot == 90 || rot == 270) srcPage.width else srcPage.height
                            val pageInfo = PdfDocument.PageInfo.Builder(outW, outH, i + 1).create()
                            val newPage = outPdf.startPage(pageInfo)
                            newPage.canvas.drawBitmap(bmp, null, RectF(0f, 0f, outW.toFloat(), outH.toFloat()), null)
                            outPdf.finishPage(newPage)
                            bmp.recycle()
                        }
                    }
                }
            }
            FileOutputStream(outFile).use { outPdf.writeTo(it) }
            outPdf.close()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    actual fun printPdfDocument(doc: PdfDocumentItem, includeAnnotations: Boolean): Boolean {
        val activity = pdfAndroidActivityRef?.get() ?: return false
        return try {
            val hasEdits = doc.pageDrawings.values.any { it.isNotEmpty() } || doc.textNotes.isNotEmpty() || doc.pageRotations.values.any { it != 0 }
            val fileToPrint = if (includeAnnotations && hasEdits) {
                exportAnnotatedPdf(doc)?.let { File(it) } ?: File(doc.filePath)
            } else {
                File(doc.filePath)
            }
            if (!fileToPrint.exists()) return false

            val printManager = activity.getSystemService(Context.PRINT_SERVICE) as PrintManager
            val adapter = object : PrintDocumentAdapter() {
                override fun onLayout(
                    oldAttributes: PrintAttributes?,
                    newAttributes: PrintAttributes?,
                    cancellationSignal: CancellationSignal?,
                    callback: LayoutResultCallback?,
                    extras: Bundle?
                ) {
                    if (cancellationSignal?.isCanceled == true) {
                        callback?.onLayoutCancelled()
                        return
                    }
                    val info = PrintDocumentInfo.Builder("${doc.title}.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(doc.pageCount)
                        .build()
                    callback?.onLayoutFinished(info, true)
                }

                override fun onWrite(
                    pages: Array<out PageRange>?,
                    destination: ParcelFileDescriptor?,
                    cancellationSignal: CancellationSignal?,
                    callback: WriteResultCallback?
                ) {
                    try {
                        FileInputStream(fileToPrint).use { input ->
                            FileOutputStream(destination!!.fileDescriptor).use { output ->
                                input.copyTo(output)
                            }
                        }
                        callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    } catch (e: Exception) {
                        callback?.onWriteFailed(e.message)
                    }
                }
            }
            activity.runOnUiThread {
                printManager.print("Notora — ${doc.title}", adapter, PrintAttributes.Builder().build())
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    actual fun exportWordNoteToPdf(page: NotePage): String? {
        val ctx = pdfAndroidContext ?: return null
        return try {
            val outDir = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "Notora_Belgeler")
            outDir.mkdirs()
            val safeName = page.title.replace(Regex("[^a-zA-Z0-9ğüşöçıİĞÜŞÖÇ _-]"), "").trim().ifBlank { "Notora_Belge" }
            val outFile = File(outDir, "${safeName}_${System.currentTimeMillis() % 10000}.pdf")

            val w = 1240
            val h = 1754
            val scale = w.toFloat() / 820f
            val doc = page.wordDoc

            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(w, h, 1).create()
            val pdfPage = pdfDocument.startPage(pageInfo)
            val canvas = pdfPage.canvas

            val bgCol = when (doc.paperTheme) {
                WordPaperTheme.WHITE -> 0xFFFFFFFF.toInt()
                WordPaperTheme.CREAM -> 0xFFFBF7EE.toInt()
                WordPaperTheme.DARK -> 0xFF1A1D26.toInt()
            }
            val fgCol = if (doc.paperTheme == WordPaperTheme.DARK) 0xFFF1F3F8.toInt() else 0xFF181C24.toInt()
            canvas.drawColor(bgCol)

            fun drawFloatingList(list: List<WordFloatingImage>) {
                list.forEach { fi ->
                    val f = File(fi.filePath)
                    if (f.exists()) {
                        try {
                            val bmp = android.graphics.BitmapFactory.decodeFile(f.absolutePath)
                            if (bmp != null) {
                                val lx = fi.xDp * scale
                                val ty = fi.yDp * scale
                                val iw = (fi.widthDp * scale).coerceAtLeast(24f)
                                val ih = (fi.heightDp * scale).coerceAtLeast(24f)
                                canvas.save()
                                if (fi.rotationDeg != 0f) {
                                    canvas.rotate(fi.rotationDeg, lx + iw / 2f, ty + ih / 2f)
                                }
                                canvas.drawBitmap(bmp, null, RectF(lx, ty, lx + iw, ty + ih), Paint(Paint.FILTER_BITMAP_FLAG))
                                canvas.restore()
                                bmp.recycle()
                            }
                        } catch (_: Exception) {}
                    }
                }
            }

            drawFloatingList(doc.floatingImages.filter { it.behindText })

            val tf = when (doc.fontFamily) {
                WordFontFamily.SANS -> android.graphics.Typeface.SANS_SERIF
                WordFontFamily.SERIF -> android.graphics.Typeface.SERIF
                WordFontFamily.MONO -> android.graphics.Typeface.MONOSPACE
                WordFontFamily.CURSIVE -> android.graphics.Typeface.SERIF
            }
            val marginPx = doc.margin.paddingDp * scale
            val contentW = w - marginPx * 2f
            var cursorY = marginPx + 42f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fgCol
                typeface = android.graphics.Typeface.create(tf, android.graphics.Typeface.BOLD)
                textSize = 26f * scale
            }
            canvas.drawText(page.title, marginPx, cursorY, titlePaint)
            cursorY += 34f * scale

            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fgCol
                typeface = tf
                textSize = (doc.baseFontSizeSp * scale).coerceIn(14f, 60f)
            }
            val lineH = bodyPaint.textSize * doc.lineSpacingMult * 1.15f
            doc.bodyText.split("\n").forEach { para ->
                if (para.isEmpty()) {
                    cursorY += lineH
                } else {
                    val words = para.split(" ")
                    var line = ""
                    words.forEach { word ->
                        val test = if (line.isEmpty()) word else "$line $word"
                        if (bodyPaint.measureText(test) > contentW && line.isNotEmpty()) {
                            val drawX = when (doc.alignment) {
                                WordAlign.CENTER -> marginPx + (contentW - bodyPaint.measureText(line)) / 2f
                                WordAlign.RIGHT -> marginPx + contentW - bodyPaint.measureText(line)
                                else -> marginPx
                            }
                            canvas.drawText(line, drawX, cursorY, bodyPaint)
                            cursorY += lineH
                            line = word
                        } else {
                            line = test
                        }
                    }
                    if (line.isNotEmpty()) {
                        val drawX = when (doc.alignment) {
                            WordAlign.CENTER -> marginPx + (contentW - bodyPaint.measureText(line)) / 2f
                            WordAlign.RIGHT -> marginPx + contentW - bodyPaint.measureText(line)
                            else -> marginPx
                        }
                        canvas.drawText(line, drawX, cursorY, bodyPaint)
                        cursorY += lineH
                    }
                }
            }

            // Tables
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.5f
                color = if (doc.paperTheme == WordPaperTheme.DARK) 0xFF374151.toInt() else 0xFFD1D5DB.toInt()
            }
            doc.tables.forEach { tbl ->
                if (tbl.rows.isNotEmpty()) {
                    cursorY += 20f
                    val cols = tbl.rows.maxOf { it.size }.coerceAtLeast(1)
                    val colW = contentW / cols
                    val rowH = 34f * scale
                    tbl.rows.forEachIndexed { rIdx, row ->
                        row.forEachIndexed { cIdx, cell ->
                            val cx = marginPx + cIdx * colW
                            val rect = RectF(cx, cursorY, cx + colW, cursorY + rowH)
                            if (rIdx == 0) {
                                val fill = Paint().apply { color = tbl.headerTintHex.toInt(); style = Paint.Style.FILL }
                                canvas.drawRect(rect, fill)
                                bodyPaint.color = 0xFFFFFFFF.toInt()
                            } else {
                                canvas.drawRect(rect, borderPaint)
                                bodyPaint.color = fgCol
                            }
                            canvas.drawText(cell.take(28), cx + 10f, cursorY + rowH - 14f, bodyPaint)
                        }
                        cursorY += rowH
                    }
                }
            }

            drawFloatingList(doc.floatingImages.filterNot { it.behindText })
            doc.drawings.forEach { st -> drawStrokeOnAndroidCanvas(canvas, st, w.toFloat(), h.toFloat()) }
            pdfDocument.finishPage(pdfPage)
            FileOutputStream(outFile).use { pdfDocument.writeTo(it) }
            pdfDocument.close()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    actual fun printWordNote(page: NotePage): Boolean {
        if (pdfAndroidActivityRef?.get() == null) return false
        val pdfPath = exportWordNoteToPdf(page) ?: return false
        val fakeDoc = PdfDocumentItem(id = page.id, title = page.title, filePath = pdfPath, pageCount = 1)
        return printPdfDocument(fakeDoc, includeAnnotations = false)
    }

    private fun rotateBitmap(src: Bitmap, degrees: Int): Bitmap {
        val m = Matrix().apply { postRotate(degrees.toFloat()) }
        val rotated = Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
        if (rotated != src) src.recycle()
        return rotated
    }

    private fun drawStrokeOnAndroidCanvas(canvas: Canvas, st: DrawStroke, w: Float, h: Float) {
        if (st.points.size < 2) return
        val sx = st.points.first().x * w
        val sy = st.points.first().y * h
        val ex = st.points.last().x * w
        val ey = st.points.last().y * h
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = st.colorHex.toInt()
            alpha = (st.alpha * 255).toInt().coerceIn(20, 255)
            strokeWidth = (st.strokeWidth * (w / 720f)).coerceAtLeast(3f)
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        when (st.tool) {
            DrawTool.PEN, DrawTool.HIGHLIGHTER -> {
                val path = Path().apply {
                    moveTo(sx, sy)
                    for (i in 1 until st.points.size) lineTo(st.points[i].x * w, st.points[i].y * h)
                }
                canvas.drawPath(path, paint)
            }
            DrawTool.LINE -> canvas.drawLine(sx, sy, ex, ey, paint)
            DrawTool.RECTANGLE -> canvas.drawRoundRect(RectF(min(sx, ex), min(sy, ey), max(sx, ex), max(sy, ey)), 12f, 12f, paint)
            DrawTool.HIGHLIGHT_BOX -> {
                val rect = RectF(min(sx, ex), min(sy, ey), max(sx, ex), max(sy, ey))
                val fill = Paint(paint).apply { style = Paint.Style.FILL; alpha = 64 }
                canvas.drawRoundRect(rect, 14f, 14f, fill)
                paint.alpha = 220
                canvas.drawRoundRect(rect, 14f, 14f, paint)
            }
            DrawTool.CIRCLE -> canvas.drawOval(RectF(min(sx, ex), min(sy, ey), max(sx, ex), max(sy, ey)), paint)
            DrawTool.ARROW -> {
                canvas.drawLine(sx, sy, ex, ey, paint)
                val ang = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
                val len = (paint.strokeWidth * 4f).coerceIn(22f, 52f)
                canvas.drawLine(ex, ey, ex - (len * cos(ang - PI / 6)).toFloat(), ey - (len * sin(ang - PI / 6)).toFloat(), paint)
                canvas.drawLine(ex, ey, ex - (len * cos(ang + PI / 6)).toFloat(), ey - (len * sin(ang + PI / 6)).toFloat(), paint)
            }
        }
    }
}
