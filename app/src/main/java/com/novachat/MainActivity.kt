package com.novachat

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novachat.model.NovaThemeMode
import com.novachat.notifications.NovaForegroundTracker
import com.novachat.notifications.NovaNotificationManager
import com.novachat.notifications.NovaRealtimeService
import com.novachat.state.NovaChatViewModel
import com.novachat.ui.navigation.NovaChatApp
import com.novachat.ui.theme.NovaChatTheme

class MainActivity : ComponentActivity() {

    private val viewModel: NovaChatViewModel by viewModels {
        NovaChatViewModel.factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC

        NovaNotificationManager.ensureChannels(this)
        handleNotificationIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isLight = uiState.themeMode == NovaThemeMode.WARM_CERAMIC

            val notifPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted && uiState.isAuthenticated) {
                    NovaRealtimeService.startIfSignedIn(this)
                }
            }

            LaunchedEffect(uiState.isAuthenticated) {
                if (uiState.isAuthenticated) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !NovaNotificationManager.hasNotificationPermission(this@MainActivity)
                    ) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        NovaRealtimeService.startIfSignedIn(this@MainActivity)
                    }
                }
            }

            LaunchedEffect(uiState.blockScreenshots, uiState.isAppLocked) {
                if (uiState.blockScreenshots || uiState.isAppLocked) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            LaunchedEffect(isLight) {
                val barStyle = if (isLight) {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }

            NovaChatTheme(
                themeMode = uiState.themeMode,
                reducedMotion = uiState.reducedMotion
            ) {
                NovaChatApp(viewModel = viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        NovaForegroundTracker.isAppInForeground = true
        viewModel.onAppForegrounded()
    }

    override fun onStop() {
        NovaForegroundTracker.isAppInForeground = false
        viewModel.onAppBackgrounded()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val convId = intent?.getStringExtra(NovaNotificationManager.EXTRA_CONVERSATION_ID)
        if (!convId.isNullOrBlank()) {
            viewModel.requestOpenChatFromNotification(convId)
            intent.removeExtra(NovaNotificationManager.EXTRA_CONVERSATION_ID)
        }
    }
}
