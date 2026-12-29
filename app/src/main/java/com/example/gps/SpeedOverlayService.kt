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
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Velocímetro flotante minimalista sobre Waze / Google Maps.
 * - Muestra únicamente la velocidad actual en km/h.
 * - Arrastrable en pantalla; tocarlo abre Copiloto NX y oculta el overlay al instante
 *   para no obstruir controles críticos ni impedir finalizar el viaje.
 * - Se detiene automáticamente al terminar o descartar la grabación.
 */
class SpeedOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var speedText: TextView? = null
    private var unitText: TextView? = null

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

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(18f), dp(10f), dp(18f), dp(10f))
            elevation = dp(10f).toFloat()
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(26f).toFloat()
                setColor(Color.parseColor("#EB12151D"))
            }
        }

        val speedView = TextView(this).apply {
            text = "0"
            setTextColor(Color.parseColor("#A8C7FA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 30f)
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

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(16f)
            y = dp(136f)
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
                    params.x = initialX + dx
                    params.y = initialY + dy
                    runCatching { wm.updateViewLayout(container, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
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
            AppLog.log("overlay", "velocímetro flotante mostrado")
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
                val kmh = state.currentSpeedKmh
                speedText?.text = "${kmh.toInt()}"
                speedText?.setTextColor(
                    when {
                        state.isPaused -> Color.parseColor("#A4ABBD")
                        kmh > 70.0 -> Color.parseColor("#FF453A")
                        kmh >= 62.0 -> Color.parseColor("#FF9F0A")
                        kmh >= 52.0 -> Color.parseColor("#FFD60A")
                        kmh >= 32.0 -> Color.parseColor("#8CE6AF")
                        else -> Color.parseColor("#A8C7FA")
                    }
                )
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
