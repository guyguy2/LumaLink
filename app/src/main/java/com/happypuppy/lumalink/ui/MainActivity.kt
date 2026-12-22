package com.happypuppy.lumalink.ui

import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.happypuppy.lumalink.domain.model.ThemeMode
import com.happypuppy.lumalink.ui.screens.LumaLinkAppRoot
import com.happypuppy.lumalink.ui.theme.LumaLinkTheme
import com.happypuppy.lumalink.ui.viewmodels.LumaLinkViewModel
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {

    companion object {
        private const val SPLASH_MAX_HOLD_MS = 2_000L
    }

    private val viewModel: LumaLinkViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        val splashDeadlineMs = SystemClock.elapsedRealtime() + SPLASH_MAX_HOLD_MS
        splashScreen.setKeepOnScreenCondition {
            !viewModel.uiState.value.settingsLoaded &&
                SystemClock.elapsedRealtime() < splashDeadlineMs
        }

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isLightTheme = uiState.settings.themeMode.resolve(systemDark) == ThemeMode.LIGHT

            DisposableEffect(isLightTheme) {
                val barStyle = if (isLightTheme) {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                } else {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
                onDispose {}
            }

            LumaLinkTheme(
                themeMode = uiState.settings.themeMode,
                hapticsEnabled = uiState.settings.hapticsEnabled,
                reducedMotionOverride = uiState.settings.reducedMotionEnabled,
            ) {
                LumaLinkAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppBackground()
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppForeground()
    }
}
