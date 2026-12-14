package com.notora.app.data

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.Image as SkiaImage
import java.awt.FileDialog
import java.awt.Frame
import java.awt.SystemTray
import java.awt.Toolkit
import java.awt.TrayIcon
import java.io.File
import javax.imageio.ImageIO

actual object PlatformServices {
    private var trayIcon: TrayIcon? = null

    private fun ensureTrayIcon(): TrayIcon? {
        if (trayIcon != null) return trayIcon
        return try {
            if (!SystemTray.isSupported()) return null
            val tray = SystemTray.getSystemTray()
            val imgStream = Thread.currentThread().contextClassLoader.getResourceAsStream("notora_icon.png")
            val image = imgStream?.use { ImageIO.read(it) }
                ?: Toolkit.getDefaultToolkit().createImage(ByteArray(0))
            val icon = TrayIcon(image, "Notora").apply {
                isImageAutoSize = true
            }
            tray.add(icon)
            trayIcon = icon
            icon
        } catch (_: Exception) {
            null
        }
    }

    actual fun sendNotification(title: String, message: String) {
        try {
            val icon = ensureTrayIcon()
            icon?.displayMessage(title, message, TrayIcon.MessageType.INFO)
        } catch (_: Exception) {
        }
    }

    actual fun scheduleReminderNotification(reminder: ReminderItem) {
        // Desktop handles active & background firing inside the live Notora scheduler loop
    }

    actual fun cancelReminderNotification(reminderId: String) {
        // Handled by state list removal on Desktop
    }

    actual fun pickImageFromDevice(onPicked: (String?) -> Unit) {
        Thread {
            try {
                val dialog = FileDialog(null as Frame?, "Fotoğraf Seç — Notora", FileDialog.LOAD)
                dialog.setFilenameFilter { _, name ->
                    val lower = name.lowercase()
                    lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".webp") || lower.endsWith(".bmp")
                }
                dialog.isVisible = true
                val dir = dialog.directory
                val file = dialog.file
                if (dir != null && file != null) {
                    val src = File(dir, file)
                    val appData = System.getenv("APPDATA")
                    val imgDir = if (!appData.isNullOrBlank()) File(appData, "Notora/images")
                    else File(System.getProperty("user.home"), ".notora/images")
                    if (!imgDir.exists()) imgDir.mkdirs()
                    val ext = src.extension.ifBlank { "png" }
                    val dest = File(imgDir, "img_${System.currentTimeMillis()}.$ext")
                    src.copyTo(dest, overwrite = true)
                    onPicked(dest.absolutePath)
                } else {
                    onPicked(null)
                }
            } catch (_: Exception) {
                onPicked(null)
            }
        }.start()
    }

    actual fun loadImageBitmap(path: String): ImageBitmap? {
        return try {
            val f = File(path)
            if (!f.exists() || !f.isFile) return null
            SkiaImage.makeFromEncoded(f.readBytes()).toComposeImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}
