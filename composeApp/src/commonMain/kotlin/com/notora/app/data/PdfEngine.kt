package com.notora.app.data

import androidx.compose.ui.graphics.ImageBitmap

data class PickedPdfResult(
    val title: String,
    val filePath: String,
    val pageCount: Int
)

expect fun <T> withCacheLock(block: () -> T): T

/**
 * Lightweight thread-safe LRU bitmap cache for silky-smooth continuous PDF scrolling
 * on Windows Desktop, Android (Honor Pad X9), and iOS (iPhone).
 */
object PdfBitmapCache {
    private val pageCache = LinkedHashMap<String, ImageBitmap>(12, 0.75f, true)
    private val thumbCache = LinkedHashMap<String, ImageBitmap>(36, 0.75f, true)

    fun getPage(key: String): ImageBitmap? = withCacheLock { pageCache[key] }

    fun putPage(key: String, bmp: ImageBitmap) = withCacheLock {
        pageCache[key] = bmp
        if (pageCache.size > 10) {
            val eldest = pageCache.entries.iterator().next().key
            pageCache.remove(eldest)
        }
    }

    fun getThumb(key: String): ImageBitmap? = withCacheLock { thumbCache[key] }

    fun putThumb(key: String, bmp: ImageBitmap) = withCacheLock {
        thumbCache[key] = bmp
        if (thumbCache.size > 36) {
            val eldest = thumbCache.entries.iterator().next().key
            thumbCache.remove(eldest)
        }
    }

    fun clearForFile(filePath: String) {
        withCacheLock {
            pageCache.keys.removeAll { it.startsWith(filePath) }
            thumbCache.keys.removeAll { it.startsWith(filePath) }
        }
    }
}

expect object PdfEngine {
    fun pickPdfFromDevice(onPicked: (PickedPdfResult?) -> Unit)
    fun getPageCount(filePath: String): Int
    fun renderPage(filePath: String, pageIndex: Int, targetWidthPx: Int = 1200, rotationDegrees: Int = 0): ImageBitmap?
    fun searchPagesContainingText(filePath: String, query: String): List<Int>
    fun exportAnnotatedPdf(doc: PdfDocumentItem): String?
    fun printPdfDocument(doc: PdfDocumentItem, includeAnnotations: Boolean = true): Boolean
    fun exportWordNoteToPdf(page: NotePage): String?
    fun printWordNote(page: NotePage): Boolean
}
