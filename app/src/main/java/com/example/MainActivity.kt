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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.logging.AppLog
import com.example.gps.TripCheckpointStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.ui.BikerlyApp
import com.example.ui.theme.BikerlyTheme
import com.example.ui.theme.HomeLayoutStyle
import com.example.update.UpdateCheckScheduler
import com.example.update.UpdateCheckWorker

class MainActivity : ComponentActivity() {
    private var shortcutAction by mutableStateOf<String?>(null)
    private var openUpdates by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppLog.init(this)
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            AppLog.crash(error)
            previousHandler?.uncaughtException(thread, error)
        }
        if (savedInstanceState == null) {
            shortcutAction = intent?.getStringExtra("shortcut_action")
            openUpdates = intent?.getBooleanExtra(UpdateCheckWorker.EXTRA_OPEN_UPDATES, false) == true
        }
        UpdateCheckScheduler.schedule(this)
        CoroutineScope(Dispatchers.IO).launch { runCatching { TripCheckpointStore.recoverIfNeeded(applicationContext) } }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        val prefs = getSharedPreferences("copiloto_nx", MODE_PRIVATE)
        setContent {
            var appearanceMode by rememberSaveable { mutableStateOf(
                prefs.getString("appearance_mode", "oled") ?: "oled"
            ) }
            var homeLayoutKey by rememberSaveable { mutableStateOf(
                prefs.getString("home_layout_style", HomeLayoutStyle.DESTACADA.storageKey)
                    ?: HomeLayoutStyle.DESTACADA.storageKey
            ) }
            val homeLayoutStyle = HomeLayoutStyle.fromStorageKey(homeLayoutKey)
            val darkTheme = when (appearanceMode) {
                "blanco" -> false
                "sistema", "dinamico" -> isSystemInDarkTheme()
                else -> true
            }
            val useDynamic = appearanceMode == "oled" || appearanceMode == "dinamico"
            val useOledBlack = appearanceMode == "oled"
            BikerlyTheme(
                darkTheme = darkTheme,
                dynamicColor = useDynamic,
                oledBlack = useOledBlack
            ) {
                BikerlyApp(
                    shortcutAction = shortcutAction,
                    onShortcutConsumed = { shortcutAction = null },
                    openUpdates = openUpdates,
                    onOpenUpdatesConsumed = { openUpdates = false },
                    appearanceMode = appearanceMode,
                    onAppearanceChange = { mode ->
                        appearanceMode = mode
                        prefs.edit().putString("appearance_mode", mode).apply()
                        AppLog.log("apariencia", "modo=$mode")
                    },
                    homeLayoutStyle = homeLayoutStyle,
                    onHomeLayoutStyleChange = { style ->
                        homeLayoutKey = style.storageKey
                        prefs.edit().putString("home_layout_style", style.storageKey).apply()
                        AppLog.log("apariencia", "inicio=${style.storageKey}")
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        shortcutAction = intent.getStringExtra("shortcut_action")
        openUpdates = intent.getBooleanExtra(UpdateCheckWorker.EXTRA_OPEN_UPDATES, false)
    }
}
