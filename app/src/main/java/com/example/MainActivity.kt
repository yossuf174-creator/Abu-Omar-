package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.notifications.NotificationHelper
import com.example.ui.SocialApp
import com.example.ui.components.ThemeTransitionWaveOverlay
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ThemeViewModel

class MainActivity : ComponentActivity() {

    private var pendingNotificationType by mutableStateOf<String?>(null)
    private var pendingNotificationTargetId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        NotificationHelper.createNotificationChannels(this)
        pendingNotificationType = intent?.getStringExtra(NotificationHelper.EXTRA_NOTIFICATION_TYPE)
        pendingNotificationTargetId = intent?.getStringExtra(NotificationHelper.EXTRA_TARGET_ID)

        setContent {
            val themeViewModel: ThemeViewModel = viewModel()
            val darkModeOverride by themeViewModel.darkModeOverride.collectAsStateWithLifecycle()
            val isDarkTheme = darkModeOverride ?: isSystemInDarkTheme()
            var themeTransitionToken by remember { mutableIntStateOf(0) }

            DisposableEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
                onDispose {}
            }

            MyApplicationTheme(darkTheme = isDarkTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        SocialApp(
                            pendingNotificationType = pendingNotificationType,
                            pendingNotificationTargetId = pendingNotificationTargetId,
                            onNotificationIntentConsumed = {
                                pendingNotificationType = null
                                pendingNotificationTargetId = null
                            },
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = { enabled ->
                                if (enabled != isDarkTheme) {
                                    themeTransitionToken++
                                }
                                themeViewModel.setDarkMode(enabled)
                            }
                        )
                    }
                    ThemeTransitionWaveOverlay(
                        transitionToken = themeTransitionToken,
                        isDarkTheme = isDarkTheme
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val type = intent.getStringExtra(NotificationHelper.EXTRA_NOTIFICATION_TYPE)
        if (!type.isNullOrBlank()) {
            pendingNotificationType = type
            pendingNotificationTargetId = intent.getStringExtra(NotificationHelper.EXTRA_TARGET_ID)
        }
    }
}
