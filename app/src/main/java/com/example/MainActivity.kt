package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.notifications.WeatherNotificationHelper
import com.example.ui.navigation.WorldLensApp
import com.example.ui.theme.WorldLensTheme

class MainActivity : ComponentActivity() {

    private var deepLinkCameraId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkCameraId = intent?.getStringExtra(WeatherNotificationHelper.EXTRA_CAMERA_ID)

        setContent {
            WorldLensTheme {
                WorldLensApp(
                    deepLinkCameraId = deepLinkCameraId,
                    onDeepLinkConsumed = { deepLinkCameraId = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkCameraId = intent.getStringExtra(WeatherNotificationHelper.EXTRA_CAMERA_ID)
    }
}
