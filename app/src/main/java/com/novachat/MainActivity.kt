package com.novachat

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novachat.model.NovaThemeMode
import com.novachat.state.NovaChatViewModel
import com.novachat.ui.navigation.NovaChatApp
import com.novachat.ui.theme.NovaChatTheme

class MainActivity : ComponentActivity() {

    private val viewModel: NovaChatViewModel by viewModels { NovaChatViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isLight = uiState.themeMode == NovaThemeMode.WARM_CERAMIC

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
}
