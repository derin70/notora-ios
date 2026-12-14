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
    private val pageCache = LinkedHashMap<String, ImageBitmap>()
    private val thumbCache = LinkedHashMap<String, ImageBitmap>()

    fun getPage(key: String): ImageBitmap? = withCacheLock {
        val hit = pageCache.remove(key) ?: return@withCacheLock null
        pageCache[key] = hit
        hit
    }

    fun putPage(key: String, bmp: ImageBitmap) = withCacheLock {
        pageCache.remove(key)
        pageCache[key] = bmp
        if (pageCache.size > 10) {
            val eldest = pageCache.entries.iterator().next().key
            pageCache.remove(eldest)
        }
    }

    fun getThumb(key: String): ImageBitmap? = withCacheLock {
        val hit = thumbCache.remove(key) ?: return@withCacheLock null
        thumbCache[key] = hit
        hit
    }

    fun putThumb(key: String, bmp: ImageBitmap) = withCacheLock {
        thumbCache.remove(key)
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
