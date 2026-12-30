package com.example.gps

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import com.example.MainActivity
import com.example.logging.AppLog
import com.example.ui.theme.SpeedometerDefaults
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Velocímetro flotante minimalista sobre Waze / Google Maps.
 * - Ancho mínimo 96 dp, fondo negro OLED `#000000` de alta opacidad y contorno sutil
 *   azul Pixel `#A8C7FA` (ámbar/rojo únicamente si supera el límite configurado).
 * - Arrastrable en pantalla recordando su última posición.
 * - Un toque regresa directo a `Grabando` y oculta el overlay.
 * - Se detiene automáticamente al terminar o descartar la grabación.
 */
class SpeedOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var overlayBackground: GradientDrawable? = null
    private var speedText: TextView? = null
    private var unitText: TextView? = null
    private var strokeWidthPx: Int = 2

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_HIDE) {
            removeOverlay()
            stopSelf()
            return START_NOT_STICKY
        }
        if (!canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (overlayView == null) {
            createOverlay()
            observeRecording()
        }
        return START_NOT_STICKY
    }

    private fun createOverlay() {
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val density = resources.displayMetrics.density
        fun dp(v: Float): Int = (v * density).toInt()
        strokeWidthPx = dp(1.5f).coerceAtLeast(2)

        val bgDrawable = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(24f).toFloat()
            setColor(Color.parseColor("#F5000000"))
            setStroke(strokeWidthPx, Color.parseColor(COLOR_PIXEL_BLUE))
        }
        overlayBackground = bgDrawable

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            minimumWidth = dp(96f)
            setPadding(dp(16f), dp(10f), dp(16f), dp(10f))
            elevation = dp(10f).toFloat()
            background = bgDrawable
        }

        val speedView = TextView(this).apply {
            text = "0"
            setTextColor(Color.parseColor(COLOR_PIXEL_BLUE))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 32f)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            fontFeatureSettings = "tnum"
            gravity = Gravity.CENTER
            includeFontPadding = false
        }
        val unitView = TextView(this).apply {
            text = "km/h"
            setTextColor(Color.parseColor("#A4ABBD"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            includeFontPadding = false
        }

        container.addView(speedView)
        container.addView(unitView)

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val defaultX = dp(16f)
        val defaultY = dp(136f)
        val savedPos = loadOverlayPosition(this)
        val maxX = (resources.displayMetrics.widthPixels - dp(96f)).coerceAtLeast(0)
        val maxY = (resources.displayMetrics.heightPixels - dp(72f)).coerceAtLeast(0)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (savedPos?.first ?: defaultX).coerceIn(0, maxX)
            y = (savedPos?.second ?: defaultY).coerceIn(0, maxY)
        }

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false
        val touchSlop = dp(10f)

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                        moved = true
                    }
                    params.x = (initialX + dx).coerceIn(0, maxX)
                    params.y = (initialY + dy).coerceIn(0, maxY)
                    runCatching { wm.updateViewLayout(container, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (moved) {
                        saveOverlayPosition(this, params.x, params.y)
                    } else {
                        returnToApp()
                    }
                    true
                }
                else -> false
            }
        }

        runCatching {
            wm.addView(container, params)
            overlayView = container
            speedText = speedView
            unitText = unitView
            AppLog.log("overlay", "velocímetro flotante mostrado x=${params.x} y=${params.y}")
        }.onFailure { err ->
            AppLog.warn("overlay", "no se pudo mostrar overlay tipo=${err.javaClass.simpleName}")
            stopSelf()
        }
    }

    private fun observeRecording() {
        scope.launch {
            TripRecordingStateHolder.state.collectLatest { state ->
                if (!state.isRecording) {
                    removeOverlay()
                    stopSelf()
                    return@collectLatest
                }
                val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val limitKmh = SpeedometerDefaults.sanitizeSpeedLimit(
                    prefs.getInt(KEY_SPEED_LIMIT_KMH, SpeedometerDefaults.DEFAULT_SPEED_LIMIT_KMH)
                )
                val kmh = state.currentSpeedKmh
                val accentHex = overlayAccentColorHex(kmh, limitKmh, state.isPaused)
                val accentInt = Color.parseColor(accentHex)

                speedText?.text = "${kmh.toInt()}"
                speedText?.setTextColor(accentInt)
                overlayBackground?.setStroke(strokeWidthPx, accentInt)
                unitText?.text = if (state.isPaused) "pausa" else "km/h"
            }
        }
    }

    private fun returnToApp() {
        removeOverlay()
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
            putExtra(EXTRA_OPEN_RECORDING, true)
        }
        runCatching { startActivity(intent) }
        stopSelf()
    }

    private fun removeOverlay() {
        val view = overlayView ?: return
        overlayView = null
        overlayBackground = null
        speedText = null
        unitText = null
        runCatching { windowManager?.removeView(view) }
    }

    override fun onDestroy() {
        removeOverlay()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_OPEN_RECORDING = "open_recording_screen"
        private const val ACTION_SHOW = "com.example.gps.OVERLAY_SHOW"
        private const val ACTION_HIDE = "com.example.gps.OVERLAY_HIDE"
        private const val PREFS_NAME = "copiloto_nx"
        private const val KEY_SPEED_LIMIT_KMH = "speed_limit_kmh"
        private const val KEY_OVERLAY_X = "overlay_x"
        private const val KEY_OVERLAY_Y = "overlay_y"
        private const val KEY_OVERLAY_POS_SAVED = "overlay_pos_saved"

        const val COLOR_PIXEL_BLUE = "#A8C7FA"
        const val COLOR_LIMIT_AMBER = "#F5B700"
        const val COLOR_LIMIT_RED = "#FF453A"
        const val COLOR_PAUSED = "#A4ABBD"

        fun overlayAccentColorHex(kmh: Double, limitKmh: Int, isPaused: Boolean): String {
            val cleanLimit = SpeedometerDefaults.sanitizeSpeedLimit(limitKmh).toDouble()
            return when {
                isPaused -> COLOR_PAUSED
                kmh > cleanLimit + 10.0 -> COLOR_LIMIT_RED
                kmh > cleanLimit -> COLOR_LIMIT_AMBER
                else -> COLOR_PIXEL_BLUE
            }
        }

        fun saveOverlayPosition(context: Context, x: Int, y: Int) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_OVERLAY_X, x)
                .putInt(KEY_OVERLAY_Y, y)
                .putBoolean(KEY_OVERLAY_POS_SAVED, true)
                .apply()
        }

        fun loadOverlayPosition(context: Context): Pair<Int, Int>? {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (!prefs.getBoolean(KEY_OVERLAY_POS_SAVED, false)) return null
            return prefs.getInt(KEY_OVERLAY_X, 0) to prefs.getInt(KEY_OVERLAY_Y, 0)
        }

        fun canDrawOverlays(context: Context): Boolean =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Settings.canDrawOverlays(context)
            } else {
                true
            }

        fun show(context: Context): Boolean {
            if (!canDrawOverlays(context)) return false
            val intent = Intent(context.applicationContext, SpeedOverlayService::class.java).apply {
                action = ACTION_SHOW
            }
            return runCatching { context.applicationContext.startService(intent) }.isSuccess
        }

        fun hide(context: Context) {
            runCatching {
                context.applicationContext.stopService(
                    Intent(context.applicationContext, SpeedOverlayService::class.java)
                )
            }
        }
    }
}
