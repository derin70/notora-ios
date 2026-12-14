package com.notora.app.data

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import org.jetbrains.skia.Image as SkiaImage
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.writeToFile
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNTimeIntervalNotificationTrigger
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
internal fun topIosViewController(): UIViewController? {
    val windows = UIApplication.sharedApplication.windows
    val keyWindow = windows.firstOrNull { (it as? UIWindow)?.isKeyWindow() == true } as? UIWindow
        ?: windows.firstOrNull() as? UIWindow
    var top = keyWindow?.rootViewController
    while (top?.presentedViewController != null) {
        top = top.presentedViewController
    }
    return top
}

@OptIn(ExperimentalForeignApi::class)
internal fun nsDataToByteArray(data: NSData): ByteArray {
    val size = data.length.toInt()
    if (size <= 0) return ByteArray(0)
    val out = ByteArray(size)
    out.usePinned { pinned ->
        memcpy(pinned.addressOf(0), data.bytes, data.length)
    }
    return out
}

@OptIn(ExperimentalForeignApi::class)
actual object PlatformServices {
    private var activeImageDelegate: NSObject? = null

    private val imagesDir: String by lazy {
        val paths = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true)
        val docs = (paths.firstOrNull() as? String) ?: ""
        val dir = "$docs/notora_images"
        val fm = NSFileManager.defaultManager
        if (!fm.fileExistsAtPath(dir)) {
            fm.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
        }
        dir
    }

    actual fun sendNotification(title: String, message: String) {
        val content = UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(message)
            setSound(UNNotificationSound.defaultSound())
        }
        val trigger = UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(1.0, repeats = false)
        val id = "notora_now_${(NSDate().timeIntervalSince1970 * 1000.0).toLong()}"
        val req = UNNotificationRequest.requestWithIdentifier(id, content = content, trigger = trigger)
        UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(req, withCompletionHandler = null)
    }

    actual fun scheduleReminderNotification(reminder: ReminderItem) {
        if (!reminder.enabled) return
        val parts = reminder.timeHHmm.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: 9
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: 0

        val content = UNMutableNotificationContent().apply {
            setTitle(reminder.title)
            setBody(reminder.message.ifBlank { "${reminder.category} hatırlatıcısı (${reminder.timeHHmm})" })
            setSound(UNNotificationSound.defaultSound())
        }
        val dateComps = NSDateComponents().apply {
            this.hour = hour.toLong()
            this.minute = minute.toLong()
        }
        val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(dateComps, repeats = reminder.repeatDaily)
        val req = UNNotificationRequest.requestWithIdentifier(reminder.id, content = content, trigger = trigger)
        UNUserNotificationCenter.currentNotificationCenter().addNotificationRequest(req, withCompletionHandler = null)
    }

    actual fun cancelReminderNotification(reminderId: String) {
        UNUserNotificationCenter.currentNotificationCenter().removePendingNotificationRequestsWithIdentifiers(listOf(reminderId))
    }

    actual fun pickImageFromDevice(onPicked: (String?) -> Unit) {
        dispatch_async(dispatch_get_main_queue()) {
            val vc = topIosViewController()
            if (vc == null) {
                onPicked(null)
                return@dispatch_async
            }
            val picker = UIImagePickerController()
            picker.sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypePhotoLibrary
            val delegate = object : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
                override fun imagePickerController(picker: UIImagePickerController, didFinishPickingMediaWithInfo: Map<Any?, *>) {
                    val img = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage
                    var savedPath: String? = null
                    if (img != null) {
                        val jpg = UIImageJPEGRepresentation(img, 0.9)
                        if (jpg != null) {
                            val ts = (NSDate().timeIntervalSince1970 * 1000.0).toLong()
                            val path = "$imagesDir/img_$ts.jpg"
                            if (jpg.writeToFile(path, atomically = true)) {
                                savedPath = path
                            }
                        }
                    }
                    picker.dismissViewControllerAnimated(true) {
                        activeImageDelegate = null
                        onPicked(savedPath)
                    }
                }

                override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
                    picker.dismissViewControllerAnimated(true) {
                        activeImageDelegate = null
                        onPicked(null)
                    }
                }
            }
            activeImageDelegate = delegate
            picker.delegate = delegate
            vc.presentViewController(picker, animated = true, completion = null)
        }
    }

    actual fun loadImageBitmap(path: String): ImageBitmap? {
        return try {
            val data = NSData.dataWithContentsOfFile(path) ?: return null
            val bytes = nsDataToByteArray(data)
            if (bytes.isEmpty()) return null
            SkiaImage.makeFromEncoded(bytes).toComposeImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}
