package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.example.gps.SpeedOverlayService
import com.example.gps.TripCheckpointStore
import com.example.logging.AppLog
import com.example.ui.BikerlyApp
import com.example.ui.theme.BikerlyTheme
import com.example.ui.theme.HomeCustomizationStore
import com.example.ui.theme.HomeLayoutStyle
import com.example.ui.theme.SpeedometerDefaults
import com.example.ui.theme.SpeedometerStyle
import com.example.update.UpdateCheckScheduler
import com.example.update.UpdateCheckWorker
import com.example.widget.CopilotoWidgets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var shortcutAction by mutableStateOf<String?>(null)
    private var openUpdates by mutableStateOf(false)
    private var openRecording by mutableStateOf(false)
    private var startTripNow by mutableStateOf(false)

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
            openRecording = intent?.getBooleanExtra(SpeedOverlayService.EXTRA_OPEN_RECORDING, false) == true
            startTripNow = intent?.getBooleanExtra(CopilotoWidgets.EXTRA_START_TRIP_NOW, false) == true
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
            var appearanceMode by rememberSaveable {
                mutableStateOf(prefs.getString("appearance_mode", "oled") ?: "oled")
            }
            var homeLayoutKey by rememberSaveable {
                mutableStateOf(
                    prefs.getString("home_layout_style", HomeLayoutStyle.DESTACADA.storageKey)
                        ?: HomeLayoutStyle.DESTACADA.storageKey
                )
            }
            val homeLayoutStyle = HomeLayoutStyle.fromStorageKey(homeLayoutKey)
            var homeCardConfigs by remember {
                mutableStateOf(HomeCustomizationStore.load(this@MainActivity, homeLayoutStyle))
            }
            var speedometerStyleKey by rememberSaveable {
                mutableStateOf(
                    prefs.getString("speedometer_style", SpeedometerStyle.ARCO.storageKey)
                        ?: SpeedometerStyle.ARCO.storageKey
                )
            }
            val speedometerStyle = SpeedometerStyle.fromStorageKey(speedometerStyleKey)
            var speedometerMaxKmh by rememberSaveable {
                mutableIntStateOf(
                    SpeedometerDefaults.sanitizeMaxSpeed(
                        prefs.getInt("speedometer_max_kmh", SpeedometerDefaults.DEFAULT_MAX_SPEED_KMH)
                    )
                )
            }
            var speedometerMaxUserSet by rememberSaveable {
                mutableStateOf(prefs.getBoolean("speedometer_max_user_set", false))
            }
            var speedLimitKmh by rememberSaveable {
                mutableIntStateOf(
                    SpeedometerDefaults.sanitizeSpeedLimit(
                        prefs.getInt("speed_limit_kmh", SpeedometerDefaults.DEFAULT_SPEED_LIMIT_KMH)
                    )
                )
            }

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
                    openRecording = openRecording,
                    onOpenRecordingConsumed = { openRecording = false },
                    startTripNow = startTripNow,
                    onStartTripNowConsumed = { startTripNow = false },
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
                        homeCardConfigs = HomeCustomizationStore.applyTemplate(this@MainActivity, style)
                        AppLog.log("apariencia", "inicio=${style.storageKey}")
                    },
                    homeCardConfigs = homeCardConfigs,
                    onHomeCardConfigsChange = { updated ->
                        homeCardConfigs = updated
                        HomeCustomizationStore.save(this@MainActivity, updated)
                    },
                    onResetHomeCardConfigs = {
                        homeCardConfigs = HomeCustomizationStore.applyTemplate(this@MainActivity, homeLayoutStyle)
                        AppLog.log("apariencia", "inicio_restablecido=${homeLayoutStyle.storageKey}")
                    },
                    speedometerStyle = speedometerStyle,
                    onSpeedometerStyleChange = { style ->
                        speedometerStyleKey = style.storageKey
                        prefs.edit().putString("speedometer_style", style.storageKey).apply()
                        AppLog.log("apariencia", "velocimetro=${style.storageKey}")
                    },
                    speedometerMaxKmh = speedometerMaxKmh,
                    speedometerMaxUserSet = speedometerMaxUserSet,
                    onSpeedometerMaxKmhChange = { maxKmh ->
                        val sanitized = SpeedometerDefaults.sanitizeMaxSpeed(maxKmh)
                        speedometerMaxKmh = sanitized
                        speedometerMaxUserSet = true
                        prefs.edit()
                            .putInt("speedometer_max_kmh", sanitized)
                            .putBoolean("speedometer_max_user_set", true)
                            .apply()
                        AppLog.log("apariencia", "velocimetro_max=$sanitized")
                    },
                    speedLimitKmh = speedLimitKmh,
                    onSpeedLimitKmhChange = { limit ->
                        val sanitized = SpeedometerDefaults.sanitizeSpeedLimit(limit)
                        speedLimitKmh = sanitized
                        prefs.edit().putInt("speed_limit_kmh", sanitized).apply()
                        AppLog.log("apariencia", "limite_velocidad=$sanitized")
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Al volver a Copiloto NX ocultar el overlay flotante para no tapar controles críticos.
        SpeedOverlayService.hide(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        shortcutAction = intent.getStringExtra("shortcut_action")
        openUpdates = intent.getBooleanExtra(UpdateCheckWorker.EXTRA_OPEN_UPDATES, false)
        openRecording = intent.getBooleanExtra(SpeedOverlayService.EXTRA_OPEN_RECORDING, false)
        startTripNow = intent.getBooleanExtra(CopilotoWidgets.EXTRA_START_TRIP_NOW, false)
    }
}
