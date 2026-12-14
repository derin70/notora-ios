package com.notora.app.data

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.graphics.image.JPEGFactory
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory
import javax.imageio.ImageIO
import org.apache.pdfbox.printing.PDFPageable
import org.apache.pdfbox.rendering.ImageType
import org.apache.pdfbox.rendering.PDFRenderer
import org.apache.pdfbox.text.PDFTextStripper
import java.awt.print.PrinterJob
import java.awt.AlphaComposite
import java.awt.BasicStroke
import java.awt.Color as AwtColor
import java.awt.FileDialog
import java.awt.Font
import java.awt.Frame
import java.awt.RenderingHints
import java.awt.geom.AffineTransform
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val desktopCacheLock = Any()

actual fun <T> withCacheLock(block: () -> T): T = synchronized(desktopCacheLock, block)

actual object PdfEngine {
    private val pdfDir: File by lazy {
        val appData = System.getenv("APPDATA")
        val base = if (!appData.isNullOrBlank()) File(appData, "Notora/pdfs")
        else File(System.getProperty("user.home"), ".notora/pdfs")
        if (!base.exists()) base.mkdirs()
        base
    }

    actual fun pickPdfFromDevice(onPicked: (PickedPdfResult?) -> Unit) {
        Thread {
            try {
                val dialog = FileDialog(null as Frame?, "PDF Seç — Notora", FileDialog.LOAD)
                dialog.setFilenameFilter { _, name -> name.lowercase().endsWith(".pdf") }
                dialog.isVisible = true
                val dir = dialog.directory
                val file = dialog.file
                if (dir != null && file != null) {
                    val src = File(dir, file)
                    val dest = File(pdfDir, "pdf_${System.currentTimeMillis()}.pdf")
                    src.copyTo(dest, overwrite = true)
                    val pages = getPageCount(dest.absolutePath)
                    val cleanTitle = src.nameWithoutExtension.ifBlank { "PDF Belgesi" }
                    onPicked(PickedPdfResult(cleanTitle, dest.absolutePath, pages))
                } else {
                    onPicked(null)
                }
            } catch (_: Exception) {
                onPicked(null)
            }
        }.start()
    }

    actual fun getPageCount(filePath: String): Int {
        return try {
            PDDocument.load(File(filePath)).use { it.numberOfPages.coerceAtLeast(1) }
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
            val f = File(filePath)
            if (!f.exists()) return null
            val rendered = PDDocument.load(f).use { doc ->
                if (pageIndex !in 0 until doc.numberOfPages) return null
                val page = doc.getPage(pageIndex)
                val pageWidthPt = page.cropBox.width.coerceAtLeast(100f)
                val dpi = ((targetWidthPx / pageWidthPt) * 72f).coerceIn(36f, 200f)
                val renderer = PDFRenderer(doc)
                val base = renderer.renderImageWithDPI(pageIndex, dpi, ImageType.RGB)
                if (normRot == 0) base else rotateBufferedImage(base, normRot)
            }
            val bmp = rendered.toComposeImageBitmap()
            if (isThumb) PdfBitmapCache.putThumb(cacheKey, bmp) else PdfBitmapCache.putPage(cacheKey, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    actual fun searchPagesContainingText(filePath: String, query: String): List<Int> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return try {
            val f = File(filePath)
            if (!f.exists()) return emptyList()
            val hits = mutableListOf<Int>()
            PDDocument.load(f).use { doc ->
                val stripper = PDFTextStripper()
                for (i in 0 until doc.numberOfPages) {
                    stripper.startPage = i + 1
                    stripper.endPage = i + 1
                    val text = stripper.getText(doc)
                    if (text.lowercase().contains(q)) hits.add(i)
                }
            }
            hits
        } catch (_: Exception) {
            emptyList()
        }
    }

    actual fun exportAnnotatedPdf(doc: PdfDocumentItem): String? {
        return try {
            val srcFile = File(doc.filePath)
            if (!srcFile.exists()) return null
            val exportDir = File(pdfDir, "exported")
            if (!exportDir.exists()) exportDir.mkdirs()
            val outFile = File(exportDir, "${doc.title.replace(Regex("[^a-zA-Z0-9_\\- ]"), "_")}_duzenli_${System.currentTimeMillis()}.pdf")

            PDDocument.load(srcFile).use { srcPdf ->
                PDDocument().use { outPdf ->
                    val renderer = PDFRenderer(srcPdf)
                    for (i in 0 until srcPdf.numberOfPages) {
                        val rot = ((doc.pageRotations[i] ?: 0) % 360 + 360) % 360
                        val rawImg = renderer.renderImageWithDPI(i, 150f, ImageType.RGB)
                        val rendered = if (rot == 0) rawImg else rotateBufferedImage(rawImg, rot)
                        val annotated = BufferedImage(rendered.width, rendered.height, BufferedImage.TYPE_INT_RGB)
                        val g = annotated.createGraphics()
                        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
                        g.drawImage(rendered, 0, 0, null)

                        val strokes = doc.pageDrawings[i].orEmpty()
                        strokes.filter { it.tool == DrawTool.HIGHLIGHTER || it.tool == DrawTool.HIGHLIGHT_BOX }
                            .forEach { drawStrokeOnAwt(g, it, annotated.width.toFloat(), annotated.height.toFloat()) }
                        strokes.filterNot { it.tool == DrawTool.HIGHLIGHTER || it.tool == DrawTool.HIGHLIGHT_BOX }
                            .forEach { drawStrokeOnAwt(g, it, annotated.width.toFloat(), annotated.height.toFloat()) }

                        val notes = doc.textNotes.filter { it.pageIndex == i && it.text.isNotBlank() }
                        notes.forEach { note ->
                            val nx = (note.x * annotated.width).toInt()
                            val ny = (note.y * annotated.height).toInt()
                            val fontPx = (note.fontSizeSp * (annotated.width / 740f)).toInt().coerceIn(14, 52)
                            g.font = Font("SansSerif", Font.BOLD, fontPx)
                            val fm = g.fontMetrics
                            val lines = note.text.lines().take(8)
                            val maxLineW = lines.maxOfOrNull { fm.stringWidth(it) } ?: 100
                            val lineH = fm.height + 4
                            val padX = 14
                            val padY = 10

                            if (!note.transparentBg) {
                                g.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.92f)
                                g.color = awtColorFromHex(note.colorHex)
                                g.fillRoundRect(nx, ny, maxLineW + padX * 2, lines.size * lineH + padY * 2, 14, 14)
                            }
                            g.composite = AlphaComposite.SrcOver
                            g.color = awtColorFromHex(note.textColorHex)
                            lines.forEachIndexed { li, line ->
                                g.drawString(line, nx + padX, ny + padY + fm.ascent + li * lineH)
                            }
                        }
                        g.dispose()

                        val aspect = annotated.width.toFloat() / annotated.height.coerceAtLeast(1).toFloat()
                        val ptW = 595f
                        val ptH = ptW / aspect
                        val rect = PDRectangle(ptW, ptH)
                        val newPage = PDPage(rect)
                        outPdf.addPage(newPage)
                        val pdImg = JPEGFactory.createFromImage(outPdf, annotated, 0.90f)
                        PDPageContentStream(outPdf, newPage).use { cs ->
                            cs.drawImage(pdImg, 0f, 0f, rect.width, rect.height)
                        }
                    }
                    outPdf.save(outFile)
                }
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    actual fun printPdfDocument(doc: PdfDocumentItem, includeAnnotations: Boolean): Boolean {
        return try {
            val hasEdits = doc.pageDrawings.values.any { it.isNotEmpty() } || doc.textNotes.isNotEmpty() || doc.pageRotations.values.any { it != 0 }
            val fileToPrint = if (includeAnnotations && hasEdits) {
                exportAnnotatedPdf(doc)?.let { File(it) } ?: File(doc.filePath)
            } else {
                File(doc.filePath)
            }
            if (!fileToPrint.exists()) return false
            val pdDoc = PDDocument.load(fileToPrint)
            val job = PrinterJob.getPrinterJob()
            job.jobName = "Notora — ${doc.title}"
            job.setPageable(PDFPageable(pdDoc))
            if (job.printDialog()) {
                Thread {
                    try {
                        job.print()
                    } catch (_: Exception) {
                    } finally {
                        try { pdDoc.close() } catch (_: Exception) {}
                    }
                }.start()
                true
            } else {
                pdDoc.close()
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    actual fun exportWordNoteToPdf(page: NotePage): String? {
        return try {
            val outDir = File(System.getProperty("user.home"), "Documents/Notora_Belgeler")
            outDir.mkdirs()
            val safeName = page.title.replace(Regex("[^a-zA-Z0-9ğüşöçıİĞÜŞÖÇ _-]"), "").trim().ifBlank { "Notora_Belge" }
            val outFile = File(outDir, "${safeName}_${System.currentTimeMillis() % 10000}.pdf")

            val w = 1240
            val h = 1754
            val scale = w.toFloat() / 820f
            val doc = page.wordDoc
            val img = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
            val g = img.createGraphics()
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)

            // Paper fill
            val bgColor = when (doc.paperTheme) {
                WordPaperTheme.WHITE -> AwtColor(255, 255, 255)
                WordPaperTheme.CREAM -> AwtColor(251, 247, 238)
                WordPaperTheme.DARK -> AwtColor(26, 29, 38)
            }
            val fgColor = if (doc.paperTheme == WordPaperTheme.DARK) AwtColor(241, 243, 248) else AwtColor(24, 28, 36)
            g.color = bgColor
            g.fillRect(0, 0, w, h)

            fun drawFloatingList(list: List<WordFloatingImage>) {
                list.forEach { fi ->
                    val f = File(fi.filePath)
                    if (f.exists()) {
                        try {
                            val pic = ImageIO.read(f)
                            if (pic != null) {
                                val ix = (fi.xDp * scale).toInt()
                                val iy = (fi.yDp * scale).toInt()
                                val iw = (fi.widthDp * scale).toInt().coerceAtLeast(24)
                                val ih = (fi.heightDp * scale).toInt().coerceAtLeast(24)
                                val oldTx = g.transform
                                if (fi.rotationDeg != 0f) {
                                    g.rotate(Math.toRadians(fi.rotationDeg.toDouble()), ix + iw / 2.0, iy + ih / 2.0)
                                }
                                g.drawImage(pic, ix, iy, iw, ih, null)
                                g.transform = oldTx
                            }
                        } catch (_: Exception) {}
                    }
                }
            }

            // Behind-text images first
            drawFloatingList(doc.floatingImages.filter { it.behindText })

            val fontName = when (doc.fontFamily) {
                WordFontFamily.SANS -> "SansSerif"
                WordFontFamily.SERIF -> "Serif"
                WordFontFamily.MONO -> "Monospaced"
                WordFontFamily.CURSIVE -> "Serif"
            }
            val marginPx = (doc.margin.paddingDp * scale).toInt()
            val contentW = w - marginPx * 2
            var cursorY = marginPx + 42

            // Document Title
            g.color = fgColor
            g.font = java.awt.Font(fontName, java.awt.Font.BOLD, (26f * scale).toInt())
            g.drawString(page.title, marginPx, cursorY)
            cursorY += (34f * scale).toInt()

            // Body Text (wrapped cleanly by line & word)
            val bodySizePx = (doc.baseFontSizeSp * scale).toInt().coerceIn(14, 60)
            g.font = java.awt.Font(fontName, java.awt.Font.PLAIN, bodySizePx)
            val fm = g.fontMetrics
            val lineH = (fm.height * doc.lineSpacingMult).toInt()
            doc.bodyText.split("\n").forEach { para ->
                if (para.isEmpty()) {
                    cursorY += lineH
                } else {
                    val words = para.split(" ")
                    var line = ""
                    words.forEach { word ->
                        val test = if (line.isEmpty()) word else "$line $word"
                        if (fm.stringWidth(test) > contentW && line.isNotEmpty()) {
                            val drawX = when (doc.alignment) {
                                WordAlign.CENTER -> marginPx + (contentW - fm.stringWidth(line)) / 2
                                WordAlign.RIGHT -> marginPx + contentW - fm.stringWidth(line)
                                else -> marginPx
                            }
                            g.drawString(line, drawX, cursorY)
                            cursorY += lineH
                            line = word
                        } else {
                            line = test
                        }
                    }
                    if (line.isNotEmpty()) {
                        val drawX = when (doc.alignment) {
                            WordAlign.CENTER -> marginPx + (contentW - fm.stringWidth(line)) / 2
                            WordAlign.RIGHT -> marginPx + contentW - fm.stringWidth(line)
                            else -> marginPx
                        }
                        g.drawString(line, drawX, cursorY)
                        cursorY += lineH
                    }
                }
            }

            // Tables
            doc.tables.forEach { tbl ->
                if (tbl.rows.isNotEmpty()) {
                    cursorY += 20
                    val cols = tbl.rows.maxOf { it.size }.coerceAtLeast(1)
                    val colW = contentW / cols
                    val rowH = (34f * scale).toInt()
                    tbl.rows.forEachIndexed { rIdx, row ->
                        row.forEachIndexed { cIdx, cell ->
                            val cx = marginPx + cIdx * colW
                            if (rIdx == 0) {
                                g.color = awtColorFromHex(tbl.headerTintHex)
                                g.fillRect(cx, cursorY, colW, rowH)
                                g.color = AwtColor.WHITE
                            } else {
                                g.color = if (doc.paperTheme == WordPaperTheme.DARK) AwtColor(55, 62, 78) else AwtColor(210, 215, 224)
                                g.drawRect(cx, cursorY, colW, rowH)
                                g.color = fgColor
                            }
                            g.font = java.awt.Font(fontName, if (rIdx == 0) java.awt.Font.BOLD else java.awt.Font.PLAIN, (13f * scale).toInt())
                            g.drawString(cell.take(28), cx + 10, cursorY + rowH - 14)
                        }
                        cursorY += rowH
                    }
                }
            }

            // Front floating images
            drawFloatingList(doc.floatingImages.filterNot { it.behindText })
            // Freehand / Highlighter / Shape drawings layered over the Word page
            doc.drawings.forEach { st -> drawStrokeOnAwt(g, st, w.toFloat(), h.toFloat()) }
            g.dispose()

            PDDocument().use { outDoc ->
                val pdPage = PDPage(PDRectangle.A4)
                outDoc.addPage(pdPage)
                val pdImg = LosslessFactory.createFromImage(outDoc, img)
                PDPageContentStream(outDoc, pdPage).use { cs ->
                    cs.drawImage(pdImg, 0f, 0f, PDRectangle.A4.width, PDRectangle.A4.height)
                }
                outDoc.save(outFile)
            }
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    actual fun printWordNote(page: NotePage): Boolean {
        val pdfPath = exportWordNoteToPdf(page) ?: return false
        return try {
            val pdDoc = PDDocument.load(File(pdfPath))
            val job = PrinterJob.getPrinterJob()
            job.jobName = "Notora — ${page.title}"
            job.setPageable(PDFPageable(pdDoc))
            if (job.printDialog()) {
                Thread {
                    try { job.print() } catch (_: Exception) {} finally {
                        try { pdDoc.close() } catch (_: Exception) {}
                    }
                }.start()
                true
            } else {
                pdDoc.close()
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun rotateBufferedImage(src: BufferedImage, degrees: Int): BufferedImage {
        val swap = degrees == 90 || degrees == 270
        val dstW = if (swap) src.height else src.width
        val dstH = if (swap) src.width else src.height
        val dst = BufferedImage(dstW, dstH, BufferedImage.TYPE_INT_RGB)
        val g = dst.createGraphics()
        val at = AffineTransform()
        at.translate(dstW / 2.0, dstH / 2.0)
        at.rotate(Math.toRadians(degrees.toDouble()))
        at.translate(-src.width / 2.0, -src.height / 2.0)
        g.drawImage(src, at, null)
        g.dispose()
        return dst
    }

    private fun awtColorFromHex(hex: Long): AwtColor {
        val r = ((hex shr 16) and 0xFF).toInt()
        val g = ((hex shr 8) and 0xFF).toInt()
        val b = (hex and 0xFF).toInt()
        return AwtColor(r, g, b)
    }

    private fun drawStrokeOnAwt(g: java.awt.Graphics2D, st: DrawStroke, w: Float, h: Float) {
        if (st.points.size < 2) return
        val c = awtColorFromHex(st.colorHex)
        val sx = st.points.first().x * w
        val sy = st.points.first().y * h
        val ex = st.points.last().x * w
        val ey = st.points.last().y * h
        val scaleW = (st.strokeWidth * (w / 760f)).coerceAtLeast(2f)
        g.color = c
        g.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, st.alpha.coerceIn(0.1f, 1f))
        g.stroke = BasicStroke(scaleW, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)

        when (st.tool) {
            DrawTool.PEN, DrawTool.HIGHLIGHTER -> {
                val path = Path2D.Float()
                path.moveTo(sx, sy)
                for (i in 1 until st.points.size) path.lineTo(st.points[i].x * w, st.points[i].y * h)
                g.draw(path)
            }
            DrawTool.LINE -> g.drawLine(sx.toInt(), sy.toInt(), ex.toInt(), ey.toInt())
            DrawTool.RECTANGLE -> g.drawRoundRect(min(sx, ex).toInt(), min(sy, ey).toInt(), max(4f, abs(ex - sx)).toInt(), max(4f, abs(ey - sy)).toInt(), 10, 10)
            DrawTool.HIGHLIGHT_BOX -> {
                val lx = min(sx, ex).toInt(); val ty = min(sy, ey).toInt()
                val rw = max(4f, abs(ex - sx)).toInt(); val rh = max(4f, abs(ey - sy)).toInt()
                g.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.25f)
                g.fillRoundRect(lx, ty, rw, rh, 12, 12)
                g.composite = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f)
                g.drawRoundRect(lx, ty, rw, rh, 12, 12)
            }
            DrawTool.CIRCLE -> g.drawOval(min(sx, ex).toInt(), min(sy, ey).toInt(), max(4f, abs(ex - sx)).toInt(), max(4f, abs(ey - sy)).toInt())
            DrawTool.ARROW -> {
                g.drawLine(sx.toInt(), sy.toInt(), ex.toInt(), ey.toInt())
                val ang = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
                val len = (scaleW * 4f).coerceIn(18f, 44f)
                val x1 = ex - (len * cos(ang - PI / 6)).toFloat()
                val y1 = ey - (len * sin(ang - PI / 6)).toFloat()
                val x2 = ex - (len * cos(ang + PI / 6)).toFloat()
                val y2 = ey - (len * sin(ang + PI / 6)).toFloat()
                g.drawLine(ex.toInt(), ey.toInt(), x1.toInt(), y1.toInt())
                g.drawLine(ex.toInt(), ey.toInt(), x2.toInt(), y2.toInt())
            }
        }
        g.composite = AlphaComposite.SrcOver
    }
}
