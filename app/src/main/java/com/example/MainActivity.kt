package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.glassapp.overlay.shortcuts.ShortcutHelper
import com.glassapp.overlay.ui.screens.GlassCompanionScreen
import com.glassapp.overlay.ui.screens.GlassMainViewModel
import com.glassapp.overlay.ui.theme.GlassAppTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GlassMainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleLaunchIntent(intent)

        setContent {
            GlassAppTheme {
                GlassCompanionScreen(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        val miniApp = intent?.getStringExtra(ShortcutHelper.EXTRA_MINI_APP)
        val pkg = intent?.getStringExtra(ShortcutHelper.EXTRA_TARGET_PACKAGE)
        if (!miniApp.isNullOrBlank() || !pkg.isNullOrBlank()) {
            viewModel.handleShortcutLaunch(miniAppName = miniApp, targetPackage = pkg)
        }
    }
}
