package com.notora.app.data

import androidx.compose.ui.graphics.ImageBitmap

expect object PlatformServices {
    fun sendNotification(title: String, message: String)
    fun scheduleReminderNotification(reminder: ReminderItem)
    fun cancelReminderNotification(reminderId: String)
    fun pickImageFromDevice(onPicked: (String?) -> Unit)
    fun loadImageBitmap(path: String): ImageBitmap?
}
