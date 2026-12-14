package com.notora.app.data

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import org.jetbrains.skia.Image as SkiaImage
import platform.CoreGraphics.CGContextAddArc
import platform.CoreGraphics.CGContextAddLineToPoint
import platform.CoreGraphics.CGContextMoveToPoint
import platform.CoreGraphics.CGContextRestoreGState
import platform.CoreGraphics.CGContextRotateCTM
import platform.CoreGraphics.CGContextSaveGState
import platform.CoreGraphics.CGContextScaleCTM
import platform.CoreGraphics.CGContextSetLineCap
import platform.CoreGraphics.CGContextSetLineJoin
import platform.CoreGraphics.CGContextSetLineWidth
import platform.CoreGraphics.CGContextSetRGBFillColor
import platform.CoreGraphics.CGContextSetRGBStrokeColor
import platform.CoreGraphics.CGContextStrokePath
import platform.CoreGraphics.CGContextTranslateCTM
import platform.CoreGraphics.CGLineCap
import platform.CoreGraphics.CGLineJoin
import platform.CoreGraphics.CGRectMake
import platform.CoreGraphics.CGSizeMake
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSRecursiveLock
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile
import platform.PDFKit.PDFDocument
import platform.PDFKit.kPDFDisplayBoxMediaBox
import platform.UIKit.NSFontAttributeName
import platform.UIKit.NSForegroundColorAttributeName
import platform.UIKit.UIBezierPath
import platform.UIKit.UIColor
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIFont
import platform.UIKit.UIGraphicsImageRenderer
import platform.UIKit.UIGraphicsPDFRenderer
import platform.UIKit.UIImage
import platform.UIKit.UIImagePNGRepresentation
import platform.UIKit.UIPrintInfo
import platform.UIKit.UIPrintInfoOutputType
import platform.UIKit.UIPrintInteractionController
import platform.UIKit.drawInRect
import platform.UniformTypeIdentifiers.UTTypePDF
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val iosCacheLock = NSRecursiveLock()

actual fun <T> withCacheLock(block: () -> T): T {
    iosCacheLock.lock()
    return try {
        block()
    } finally {
        iosCacheLock.unlock()
    }
}

@OptIn(ExperimentalForeignApi::class)
actual object PdfEngine {
    private var activePdfPickerDelegate: NSObject? = null

    private val docsDir: String by lazy {
        val paths = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
        (paths.firstOrNull() as? String) ?: ""
    }

    private val pdfDir: String by lazy {
        val dir = "$docsDir/notora_pdfs"
        val fm = NSFileManager.defaultManager
        if (!fm.fileExistsAtPath(dir)) {
            fm.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
        }
        dir
    }

    actual fun pickPdfFromDevice(onPicked: (PickedPdfResult?) -> Unit) {
        dispatch_async(dispatch_get_main_queue()) {
            val vc = topIosViewController()
            if (vc == null) {
                onPicked(null)
                return@dispatch_async
            }
            val picker = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypePDF), asCopy = true)
            val delegate = object : NSObject(), UIDocumentPickerDelegateProtocol {
                override fun documentPicker(controller: UIDocumentPickerViewController, didPickDocumentsAtURLs: List<*>) {
                    val url = didPickDocumentsAtURLs.firstOrNull() as? NSURL
                    var res: PickedPdfResult? = null
                    if (url != null) {
                        val srcPath = url.path
                        if (srcPath != null) {
                            val ts = (NSDate().timeIntervalSince1970 * 1000.0).toLong()
                            val destPath = "$pdfDir/pdf_$ts.pdf"
                            val fm = NSFileManager.defaultManager
                            if (fm.fileExistsAtPath(destPath)) fm.removeItemAtPath(destPath, error = null)
                            if (fm.copyItemAtPath(srcPath, toPath = destPath, error = null)) {
                                val pages = getPageCount(destPath)
                                val name = url.lastPathComponent?.removeSuffix(".pdf")?.removeSuffix(".PDF") ?: "PDF Belgesi"
                                res = PickedPdfResult(name, destPath, pages)
                            }
                        }
                    }
                    activePdfPickerDelegate = null
                    onPicked(res)
                }

                override fun documentPickerWasCancelled(controller: UIDocumentPickerViewController) {
                    activePdfPickerDelegate = null
                    onPicked(null)
                }
            }
            activePdfPickerDelegate = delegate
            picker.delegate = delegate
            vc.presentViewController(picker, animated = true, completion = null)
        }
    }

    actual fun getPageCount(filePath: String): Int {
        return try {
            val pdf = PDFDocument(uRL = NSURL.fileURLWithPath(filePath)) ?: return 1
            pdf.pageCount.toInt().coerceAtLeast(1)
        } catch (_: Exception) {
            1
        }
    }

    actual fun renderPage(filePath: String, pageIndex: Int, targetWidthPx: Int, rotationDegrees: Int): ImageBitmap? {
        val isThumb = targetWidthPx <= 320
        val key = "$filePath|$pageIndex|$targetWidthPx|$rotationDegrees"
        val cached = if (isThumb) PdfBitmapCache.getThumb(key) else PdfBitmapCache.getPage(key)
        if (cached != null) return cached

        return try {
            val pdf = PDFDocument(uRL = NSURL.fileURLWithPath(filePath)) ?: return null
            val safeIdx = pageIndex.coerceIn(0, (pdf.pageCount.toInt() - 1).coerceAtLeast(0))
            val page = pdf.pageAtIndex(safeIdx.toULong()) ?: return null
            val bounds = page.boundsForBox(kPDFDisplayBoxMediaBox)
            val pageW = bounds.useContents { size.width }.coerceAtLeast(1.0)
            val pageH = bounds.useContents { size.height }.coerceAtLeast(1.0)
            val normRot = ((rotationDegrees % 360) + 360) % 360
            val swap = normRot == 90 || normRot == 270
            val outW = targetWidthPx.coerceIn(140, 1600).toDouble()
            val aspect = if (swap) pageW / pageH else pageH / pageW
            val outH = (outW * aspect).coerceAtLeast(100.0)

            val renderer = UIGraphicsImageRenderer(size = CGSizeMake(outW, outH))
            val uiImage = renderer.imageWithActions { ctx ->
                val cg = ctx?.CGContext ?: return@imageWithActions
                CGContextSetRGBFillColor(cg, 1.0, 1.0, 1.0, 1.0)
                UIBezierPath.bezierPathWithRect(CGRectMake(0.0, 0.0, outW, outH)).fill()
                CGContextSaveGState(cg)
                // Flip CoreGraphics coordinate system for PDFKit drawing
                CGContextTranslateCTM(cg, outW / 2.0, outH / 2.0)
                if (normRot != 0) {
                    CGContextRotateCTM(cg, normRot * PI / 180.0)
                }
                val drawW = if (swap) outH else outW
                val drawH = if (swap) outW else outH
                CGContextScaleCTM(cg, drawW / pageW, -(drawH / pageH))
                CGContextTranslateCTM(cg, -pageW / 2.0, -pageH / 2.0)
                page.drawWithBox(kPDFDisplayBoxMediaBox, toContext = cg)
                CGContextRestoreGState(cg)
            }

            val pngData = UIImagePNGRepresentation(uiImage) ?: return null
            val bytes = nsDataToByteArray(pngData)
            if (bytes.isEmpty()) return null
            val bmp = SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
            if (isThumb) PdfBitmapCache.putThumb(key, bmp) else PdfBitmapCache.putPage(key, bmp)
            bmp
        } catch (_: Exception) {
            null
        }
    }

    actual fun searchPagesContainingText(filePath: String, query: String): List<Int> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return try {
            val pdf = PDFDocument(uRL = NSURL.fileURLWithPath(filePath)) ?: return emptyList()
            val hits = mutableListOf<Int>()
            val total = pdf.pageCount.toInt()
            for (i in 0 until total) {
                val txt = pdf.pageAtIndex(i.toULong())?.string?.lowercase() ?: ""
                if (txt.contains(q)) hits.add(i)
            }
            hits
        } catch (_: Exception) {
            emptyList()
        }
    }

    actual fun exportAnnotatedPdf(doc: PdfDocumentItem): String? {
        return try {
            val srcPdf = PDFDocument(uRL = NSURL.fileURLWithPath(doc.filePath)) ?: return null
            val safeName = doc.title.replace(Regex("[^a-zA-Z0-9ğüşöçıİĞÜŞÖÇ _-]"), "").trim().ifBlank { "Notora_PDF" }
            val ts = (NSDate().timeIntervalSince1970 * 1000.0).toLong() % 10000
            val outPath = "$docsDir/${safeName}_Duzenlenmis_$ts.pdf"

            val pageRect = CGRectMake(0.0, 0.0, 595.0, 842.0)
            val renderer = UIGraphicsPDFRenderer(bounds = pageRect)
            val pdfData = renderer.PDFDataWithActions { ctx ->
                val total = srcPdf.pageCount.toInt()
                for (i in 0 until total) {
                    val page = srcPdf.pageAtIndex(i.toULong()) ?: continue
                    val b = page.boundsForBox(kPDFDisplayBoxMediaBox)
                    val pw = b.useContents { size.width }.coerceAtLeast(100.0)
                    val ph = b.useContents { size.height }.coerceAtLeast(100.0)
                    ctx?.beginPageWithBounds(CGRectMake(0.0, 0.0, pw, ph), pageInfo = emptyMap<Any?, Any>())
                    val cg = ctx?.CGContext ?: continue
                    CGContextSaveGState(cg)
                    CGContextTranslateCTM(cg, 0.0, ph)
                    CGContextScaleCTM(cg, 1.0, -1.0)
                    page.drawWithBox(kPDFDisplayBoxMediaBox, toContext = cg)
                    CGContextRestoreGState(cg)

                    // Draw strokes
                    doc.pageDrawings[i].orEmpty().forEach { st -> drawStrokeOnCg(cg, st, pw, ph) }
                    // Draw text notes
                    doc.textNotes.filter { it.pageIndex == i }.forEach { note ->
                        val nx = note.x * pw
                        val ny = note.y * ph
                        val attrs = mapOf<Any?, Any>(
                            NSFontAttributeName to UIFont.boldSystemFontOfSize(note.fontSizeSp.toDouble()),
                            NSForegroundColorAttributeName to uiColorFromHex(note.textColorHex)
                        )
                        if (!note.transparentBg) {
                            uiColorFromHex(note.colorHex, 0.92).setFill()
                            UIBezierPath.bezierPathWithRoundedRect(
                                CGRectMake(nx - 4.0, ny - 2.0, max(90.0, note.text.length * note.fontSizeSp * 0.62), note.fontSizeSp * 1.8),
                                cornerRadius = 6.0
                            ).fill()
                        }
                        NSString.create(string = note.text).drawInRect(
                            CGRectMake(nx, ny, pw - nx - 12.0, 200.0),
                            withAttributes = attrs
                        )
                    }
                }
            }
            if (pdfData.writeToFile(outPath, atomically = true)) outPath else null
        } catch (_: Exception) {
            null
        }
    }

    actual fun printPdfDocument(doc: PdfDocumentItem, includeAnnotations: Boolean): Boolean {
        return try {
            val hasEdits = includeAnnotations && (doc.pageDrawings.values.any { it.isNotEmpty() } || doc.textNotes.isNotEmpty())
            val printPath = if (hasEdits) (exportAnnotatedPdf(doc) ?: doc.filePath) else doc.filePath
            val data = NSData.dataWithContentsOfFile(printPath) ?: return false
            dispatch_async(dispatch_get_main_queue()) {
                val controller = UIPrintInteractionController.sharedPrintController()
                val info = UIPrintInfo.printInfo()
                info.outputType = UIPrintInfoOutputType.UIPrintInfoOutputGeneral
                info.jobName = "Notora — ${doc.title}"
                controller.printInfo = info
                controller.printingItem = data
                controller.presentAnimated(true, completionHandler = null)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    actual fun exportWordNoteToPdf(page: NotePage): String? {
        return try {
            val safeName = page.title.replace(Regex("[^a-zA-Z0-9ğüşöçıİĞÜŞÖÇ _-]"), "").trim().ifBlank { "Notora_Belge" }
            val ts = (NSDate().timeIntervalSince1970 * 1000.0).toLong() % 10000
            val outPath = "$docsDir/${safeName}_$ts.pdf"
            val w = 595.0
            val h = 842.0
            val scale = w / 820.0
            val doc = page.wordDoc
            val renderer = UIGraphicsPDFRenderer(bounds = CGRectMake(0.0, 0.0, w, h))
            val pdfData = renderer.PDFDataWithActions { ctx ->
                ctx?.beginPage()
                val cg = ctx?.CGContext ?: return@PDFDataWithActions
                val bg = when (doc.paperTheme) {
                    WordPaperTheme.WHITE -> UIColor.whiteColor
                    WordPaperTheme.CREAM -> UIColor.colorWithRed(0.984, 0.969, 0.933, 1.0)
                    WordPaperTheme.DARK -> UIColor.colorWithRed(0.102, 0.114, 0.149, 1.0)
                }
                val fg = if (doc.paperTheme == WordPaperTheme.DARK) UIColor.whiteColor else UIColor.blackColor
                bg.setFill()
                UIBezierPath.bezierPathWithRect(CGRectMake(0.0, 0.0, w, h)).fill()

                fun drawImgs(list: List<WordFloatingImage>) {
                    list.forEach { fi ->
                        val imgData = NSData.dataWithContentsOfFile(fi.filePath)
                        val uiImg = imgData?.let { UIImage(data = it) }
                        if (uiImg != null) {
                            uiImg.drawInRect(CGRectMake(fi.xDp * scale, fi.yDp * scale, fi.widthDp * scale, fi.heightDp * scale))
                        }
                    }
                }

                drawImgs(doc.floatingImages.filter { it.behindText })

                val m = doc.margin.paddingDp * scale
                val cw = w - m * 2.0
                val titleAttrs = mapOf<Any?, Any>(
                    NSFontAttributeName to UIFont.boldSystemFontOfSize(20.0),
                    NSForegroundColorAttributeName to fg
                )
                NSString.create(string = page.title).drawInRect(CGRectMake(m, m, cw, 34.0), withAttributes = titleAttrs)

                val bodyAttrs = mapOf<Any?, Any>(
                    NSFontAttributeName to UIFont.systemFontOfSize((doc.baseFontSizeSp * scale).coerceIn(10.0, 28.0)),
                    NSForegroundColorAttributeName to fg
                )
                NSString.create(string = doc.bodyText).drawInRect(CGRectMake(m, m + 36.0, cw, h - m * 2.0 - 40.0), withAttributes = bodyAttrs)

                drawImgs(doc.floatingImages.filterNot { it.behindText })
                doc.drawings.forEach { st -> drawStrokeOnCg(cg, st, w, h) }
            }
            if (pdfData.writeToFile(outPath, atomically = true)) outPath else null
        } catch (_: Exception) {
            null
        }
    }

    actual fun printWordNote(page: NotePage): Boolean {
        val path = exportWordNoteToPdf(page) ?: return false
        return printPdfDocument(PdfDocumentItem(page.id, page.title, path, 1), includeAnnotations = false)
    }

    private fun uiColorFromHex(hex: Long, alpha: Double = 1.0): UIColor {
        val r = ((hex shr 16) and 0xFF).toDouble() / 255.0
        val g = ((hex shr 8) and 0xFF).toDouble() / 255.0
        val b = (hex and 0xFF).toDouble() / 255.0
        return UIColor.colorWithRed(r, g, b, alpha)
    }

    private fun drawStrokeOnCg(cg: platform.CoreGraphics.CGContextRef, st: DrawStroke, w: Double, h: Double) {
        if (st.points.size < 2) return
        val r = ((st.colorHex shr 16) and 0xFF).toDouble() / 255.0
        val g = ((st.colorHex shr 8) and 0xFF).toDouble() / 255.0
        val b = (st.colorHex and 0xFF).toDouble() / 255.0
        val a = st.alpha.toDouble().coerceIn(0.1, 1.0)
        val sw = (st.strokeWidth * (w / 760.0)).coerceAtLeast(1.5)
        val sx = st.points.first().x * w
        val sy = st.points.first().y * h
        val ex = st.points.last().x * w
        val ey = st.points.last().y * h

        CGContextSaveGState(cg)
        CGContextSetRGBStrokeColor(cg, r, g, b, a)
        CGContextSetLineWidth(cg, sw)
        CGContextSetLineCap(cg, CGLineCap.kCGLineCapRound)
        CGContextSetLineJoin(cg, CGLineJoin.kCGLineJoinRound)

        when (st.tool) {
            DrawTool.PEN, DrawTool.HIGHLIGHTER -> {
                CGContextMoveToPoint(cg, sx, sy)
                for (i in 1 until st.points.size) {
                    CGContextAddLineToPoint(cg, st.points[i].x * w, st.points[i].y * h)
                }
                CGContextStrokePath(cg)
            }
            DrawTool.LINE -> {
                CGContextMoveToPoint(cg, sx, sy)
                CGContextAddLineToPoint(cg, ex, ey)
                CGContextStrokePath(cg)
            }
            DrawTool.RECTANGLE, DrawTool.HIGHLIGHT_BOX -> {
                val rect = CGRectMake(min(sx, ex), min(sy, ey), max(2.0, abs(ex - sx)), max(2.0, abs(ey - sy)))
                if (st.tool == DrawTool.HIGHLIGHT_BOX) {
                    CGContextSetRGBFillColor(cg, r, g, b, 0.24)
                    UIBezierPath.bezierPathWithRoundedRect(rect, cornerRadius = 6.0).fill()
                }
                UIBezierPath.bezierPathWithRoundedRect(rect, cornerRadius = 6.0).stroke()
            }
            DrawTool.CIRCLE -> {
                val rect = CGRectMake(min(sx, ex), min(sy, ey), max(2.0, abs(ex - sx)), max(2.0, abs(ey - sy)))
                UIBezierPath.bezierPathWithOvalInRect(rect).stroke()
            }
            DrawTool.ARROW -> {
                CGContextMoveToPoint(cg, sx, sy)
                CGContextAddLineToPoint(cg, ex, ey)
                val ang = atan2(ey - sy, ex - sx)
                val len = (sw * 3.8).coerceIn(10.0, 26.0)
                CGContextMoveToPoint(cg, ex, ey)
                CGContextAddLineToPoint(cg, ex - len * cos(ang - PI / 6.0), ey - len * sin(ang - PI / 6.0))
                CGContextMoveToPoint(cg, ex, ey)
                CGContextAddLineToPoint(cg, ex - len * cos(ang + PI / 6.0), ey - len * sin(ang + PI / 6.0))
                CGContextStrokePath(cg)
            }
        }
        CGContextRestoreGState(cg)
    }
}
