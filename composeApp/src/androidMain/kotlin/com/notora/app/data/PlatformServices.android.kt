package com.notora.app.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.notora.app.MainActivity
import com.notora.app.ReminderReceiver
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar

private const val NOTORA_CHANNEL_ID = "notora_reminders_channel"

private var androidServiceContext: Context? = null
private var imagePickerLauncherRef: (((String?) -> Unit) -> Unit)? = null

fun initAndroidPlatformServices(
    context: Context,
    launchPicker: ((String?) -> Unit) -> Unit
) {
    androidServiceContext = context.applicationContext
    imagePickerLauncherRef = launchPicker
    ensureNotificationChannel(context.applicationContext)
}

fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            NOTORA_CHANNEL_ID,
            "Notora Hatırlatıcılar",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Görev, ders, su, pomodoro ve özel hatırlatıcı bildirimleri"
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)
    }
}

fun savePickedUriToLocalImage(context: Context, uri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "notora_images")
        if (!dir.exists()) dir.mkdirs()
        val input = context.contentResolver.openInputStream(uri) ?: return null
        val decoded = input.use { BitmapFactory.decodeStream(it) } ?: return null
        // Scale down large camera photos cleanly (max 1600px) for snappy rendering on tablets/phones
        val maxDim = 1600
        val bmp = if (decoded.width > maxDim || decoded.height > maxDim) {
            val scale = maxDim.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
            Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt(), (decoded.height * scale).toInt(), true)
        } else decoded
        val outFile = File(dir, "img_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
        }
        outFile.absolutePath
    } catch (_: Exception) {
        null
    }
}

fun postAndroidNotification(ctx: Context, title: String, message: String) {
    try {
        ensureNotificationChannel(ctx)
        val openIntent = Intent(ctx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            ctx, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.Notification.Builder(ctx, NOTORA_CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            android.app.Notification.Builder(ctx)
        }
        val notification = builder
            .setSmallIcon(ctx.applicationInfo.icon)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(android.app.Notification.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify((System.currentTimeMillis() and 0x7FFFFFFF).toInt(), notification)
    } catch (_: Exception) {
    }
}

actual object PlatformServices {
    actual fun sendNotification(title: String, message: String) {
        val ctx = androidServiceContext ?: return
        postAndroidNotification(ctx, title, message)
    }

    actual fun scheduleReminderNotification(reminder: ReminderItem) {
        val ctx = androidServiceContext ?: return
        if (!reminder.enabled) {
            cancelReminderNotification(reminder.id)
            return
        }
        try {
            val parts = reminder.timeHHmm.split(":")
            val hour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
            val min = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
            val cal = Calendar.getInstance().apply {
                if (!reminder.repeatDaily && reminder.dateIso.isNotBlank()) {
                    val dp = reminder.dateIso.split("-")
                    if (dp.size == 3) {
                        set(Calendar.YEAR, dp[0].toIntOrNull() ?: get(Calendar.YEAR))
                        set(Calendar.MONTH, (dp[1].toIntOrNull() ?: 1) - 1)
                        set(Calendar.DAY_OF_MONTH, dp[2].toIntOrNull() ?: get(Calendar.DAY_OF_MONTH))
                    }
                }
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, min)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    if (reminder.repeatDaily) add(Calendar.DAY_OF_YEAR, 1) else return
                }
            }

            val intent = Intent(ctx, ReminderReceiver::class.java).apply {
                putExtra("title", reminder.title)
                putExtra("message", reminder.message.ifBlank { "${reminder.category} hatırlatıcısı (${reminder.timeHHmm})" })
            }
            val pi = PendingIntent.getBroadcast(
                ctx,
                reminder.id.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (reminder.repeatDaily) {
                am.setInexactRepeating(AlarmManager.RTC_WAKEUP, cal.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
            }
        } catch (_: Exception) {
        }
    }

    actual fun cancelReminderNotification(reminderId: String) {
        val ctx = androidServiceContext ?: return
        try {
            val intent = Intent(ctx, ReminderReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                ctx,
                reminderId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(pi)
        } catch (_: Exception) {
        }
    }

    actual fun pickImageFromDevice(onPicked: (String?) -> Unit) {
        val launcher = imagePickerLauncherRef
        if (launcher != null) launcher(onPicked) else onPicked(null)
    }

    actual fun loadImageBitmap(path: String): ImageBitmap? {
        return try {
            val f = File(path)
            if (!f.exists() || !f.isFile) return null
            BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}
