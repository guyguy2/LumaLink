package com.happypuppy.lumalink

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.window.ComposeUIViewController
import com.happypuppy.lumalink.di.initIosKoin
import com.happypuppy.lumalink.ui.screens.LumaLinkAppRoot
import com.happypuppy.lumalink.ui.theme.LumaLinkTheme
import com.happypuppy.lumalink.ui.viewmodels.LumaLinkViewModel
import org.koin.compose.viewmodel.koinViewModel
import platform.Foundation.NSNotificationCenter
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationWillResignActiveNotification
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController {
    initIosKoin()
    return ComposeUIViewController {
        val viewModel: LumaLinkViewModel = koinViewModel()
        val uiState by viewModel.uiState.collectAsState()

        DisposableEffect(viewModel) {
            val nc = NSNotificationCenter.defaultCenter
            val resignObserver = nc.addObserverForName(
                name = UIApplicationWillResignActiveNotification,
                `object` = null,
                queue = null,
            ) { _ ->
                viewModel.onAppBackground()
            }
            val activeObserver = nc.addObserverForName(
                name = UIApplicationDidBecomeActiveNotification,
                `object` = null,
                queue = null,
            ) { _ ->
                viewModel.onAppForeground()
            }
            onDispose {
                nc.removeObserver(resignObserver)
                nc.removeObserver(activeObserver)
            }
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
