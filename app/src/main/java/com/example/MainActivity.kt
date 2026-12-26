package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.logging.AppLog
import com.example.ui.BikerlyApp
import com.example.ui.theme.BikerlyTheme

class MainActivity : ComponentActivity() {
    private var shortcutAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLog.init(this)
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            AppLog.crash(error)
            previousHandler?.uncaughtException(thread, error)
        }
        shortcutAction = intent?.getStringExtra("shortcut_action")
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val prefs = getSharedPreferences("copiloto_nx", MODE_PRIVATE)
        setContent {
            var appearanceMode by mutableStateOf(
                prefs.getString("appearance_mode", "oled") ?: "oled"
            )
            val darkTheme = when (appearanceMode) {
                "blanco" -> false
                "sistema" -> isSystemInDarkTheme()
                else -> true
            }
            BikerlyTheme(darkTheme = darkTheme) {
                BikerlyApp(
                    shortcutAction = shortcutAction,
                    onShortcutConsumed = { shortcutAction = null },
                    appearanceMode = appearanceMode,
                    onAppearanceChange = { mode ->
                        appearanceMode = mode
                        prefs.edit().putString("appearance_mode", mode).apply()
                        AppLog.log("apariencia", "modo=$mode")
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        shortcutAction = intent.getStringExtra("shortcut_action")
    }
}
