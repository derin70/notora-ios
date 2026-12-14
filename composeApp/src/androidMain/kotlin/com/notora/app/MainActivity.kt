package com.notora.app

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.notora.app.data.NotoraState
import com.notora.app.data.PickedPdfResult
import com.notora.app.data.initAndroidPdfEngine
import com.notora.app.data.initAndroidPlatformServices
import com.notora.app.data.initAndroidStorage
import com.notora.app.data.savePickedPdfUri
import com.notora.app.data.savePickedUriToLocalImage

class MainActivity : ComponentActivity() {
    private var pendingImageCallback: ((String?) -> Unit)? = null
    private var pendingPdfCallback: ((PickedPdfResult?) -> Unit)? = null

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val cb = pendingImageCallback
        pendingImageCallback = null
        if (uri != null && cb != null) {
            val savedPath = savePickedUriToLocalImage(applicationContext, uri)
            cb(savedPath)
        } else {
            cb?.invoke(null)
        }
    }

    private val pickPdfLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val cb = pendingPdfCallback
        pendingPdfCallback = null
        if (uri != null && cb != null) {
            val result = savePickedPdfUri(applicationContext, uri)
            cb(result)
        } else {
            cb?.invoke(null)
        }
    }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initAndroidStorage(applicationContext)
        initAndroidPlatformServices(applicationContext) { callback ->
            pendingImageCallback = callback
            pickImageLauncher.launch("image/*")
        }
        initAndroidPdfEngine(this) { callback ->
            pendingPdfCallback = callback
            pickPdfLauncher.launch("application/pdf")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            val state = remember { NotoraState() }
            val isDark = state.workspace.darkTheme

            LaunchedEffect(isDark) {
                if (isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    )
                }
            }

            NotoraApp(state = state, isDesktop = false)
        }
    }
}
