package com.notora.app

import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNUserNotificationCenter

fun MainViewController(): UIViewController {
    // Request iOS local notification permissions cleanly at launch
    UNUserNotificationCenter.currentNotificationCenter().requestAuthorizationWithOptions(
        options = UNAuthorizationOptionAlert or UNAuthorizationOptionSound or UNAuthorizationOptionBadge
    ) { _, _ -> }

    return ComposeUIViewController {
        NotoraApp(isDesktop = false)
    }
}
