package com.notora.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.notora.app.data.postAndroidNotification

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "Notora Hatırlatıcı"
        val message = intent.getStringExtra("message") ?: "Planladığın hatırlatıcı zamanı geldi!"
        postAndroidNotification(context.applicationContext, title, message)
    }
}
