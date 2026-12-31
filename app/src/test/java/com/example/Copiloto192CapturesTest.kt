package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.data.TripEntity
import com.example.gps.GpsSignalStatus
import com.example.gps.LiveRecordingState
import com.example.media.MediaPlaybackSnapshot
import com.example.ui.components.RiderMediaPreviewState
import com.example.ui.screens.GrabandoCockpitContent
import com.example.ui.screens.TripDetailScreen
import com.example.ui.theme.BikerlyTheme
import com.example.ui.theme.SpeedometerStyle
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Generador opcional de capturas reales de pantalla (412x915 dp) con Robolectric Native.
 * Solo escribe PNGs cuando se define la variable de entorno `COPILOTO_CAPTURES_DIR`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class Copiloto192CapturesTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private fun outputDir(): File? {
        val path = (System.getenv("COPILOTO_CAPTURES_DIR") ?: System.getProperty("copiloto.capturesDir"))
            ?.takeIf { it.isNotBlank() } ?: return null
        return File(path).apply { mkdirs() }
    }

    private fun saveCapture(name: String) {
        composeRule.mainClock.advanceTimeBy(400L)
        val dir = outputDir() ?: return
        var bmp: Bitmap? = null
        composeRule.activityRule.scenario.onActivity { activity ->
            val root = activity.window.decorView.rootView
            val w = root.width.coerceAtLeast(1)
            val h = root.height.coerceAtLeast(1)
            val outBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBmp)
            canvas.drawColor(Color.BLACK)
            root.draw(canvas)
            bmp = outBmp
        }
        val rendered = requireNotNull(bmp)
        assertTrue(rendered.width > 100 && rendered.height > 100)
        FileOutputStream(File(dir, "$name.png")).use { out ->
            rendered.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
    }

    private fun sampleCoverBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 160f, 160f,
                intArrayOf(Color.parseColor("#1D4ED8"), Color.parseColor("#7C3AED"), Color.parseColor("#0F172A")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, 160f, 160f, p)
        return bmp
    }

    @Test
    fun capture_grabando_digital_detenido() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
                GrabandoCockpitContent(
                    recordingState = LiveRecordingState(
                        isRecording = true, isPaused = false, currentSpeedKmh = 0.0,
                        isSpeedReliable = true, gpsStatus = GpsSignalStatus.GOOD,
                        distanceKm = 4.25, elapsedSeconds = 510L
                    ),
                    speedometerStyle = SpeedometerStyle.DIGITAL,
                    speedometerMaxKmh = 160,
                    speedLimitKmh = 70,
                    onMinimize = {}, onTogglePause = {}, onRequestFinish = {},
                    mediaPreviewState = RiderMediaPreviewState(
                        snapshot = MediaPlaybackSnapshot(isPlaying = false, hasActiveSession = false, listenerEnabled = false),
                        favoriteBtName = "Cardo Packtalk"
                    )
                )
            }
        }
        saveCapture("01_grabando_digital_detenido_sin_musica_bt_desc")
    }

    @Test
    fun capture_grabando_digital_movimiento_musica_bt_conectado() {
        composeRule.mainClock.autoAdvance = false
        val cover = sampleCoverBitmap()
        composeRule.setContent {
            BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
                GrabandoCockpitContent(
                    recordingState = LiveRecordingState(
                        isRecording = true, isPaused = false, currentSpeedKmh = 64.0,
                        isSpeedReliable = true, gpsStatus = GpsSignalStatus.GOOD,
                        distanceKm = 18.42, elapsedSeconds = 1520L
                    ),
                    speedometerStyle = SpeedometerStyle.DIGITAL,
                    speedometerMaxKmh = 160,
                    speedLimitKmh = 70,
                    onMinimize = {}, onTogglePause = {}, onRequestFinish = {},
                    mediaPreviewState = RiderMediaPreviewState(
                        snapshot = MediaPlaybackSnapshot(
                            title = "Midnight City", artist = "M83", artwork = cover,
                            isPlaying = true, hasActiveSession = true,
                            positionMs = 92_000L, durationMs = 243_000L, listenerEnabled = true
                        ),
                        connectedBtName = "Cardo Packtalk"
                    )
                )
            }
        }
        saveCapture("02_grabando_digital_movimiento_musica_bt_conectado")
    }

    @Test
    fun capture_grabando_digital_gps_debil_cancion_larga_pausada() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
                GrabandoCockpitContent(
                    recordingState = LiveRecordingState(
                        isRecording = true, isPaused = false, currentSpeedKmh = 0.0,
                        isSpeedReliable = false, gpsStatus = GpsSignalStatus.WEAK,
                        distanceKm = 2.13, elapsedSeconds = 245L
                    ),
                    speedometerStyle = SpeedometerStyle.DIGITAL,
                    speedometerMaxKmh = 160,
                    speedLimitKmh = 70,
                    onMinimize = {}, onTogglePause = {}, onRequestFinish = {},
                    mediaPreviewState = RiderMediaPreviewState(
                        snapshot = MediaPlaybackSnapshot(
                            title = "Bohemian Rhapsody (Remastered 2011 Live Edition Extended)",
                            artist = "Queen · Greatest Hits Deluxe",
                            artwork = null,
                            isPlaying = false, hasActiveSession = true,
                            positionMs = 148_000L, durationMs = 354_000L, listenerEnabled = true
                        ),
                        connectedBtName = null,
                        favoriteBtName = "Intercom Casco"
                    )
                )
            }
        }
        saveCapture("03_grabando_digital_gps_debil_pausado_larga_sin_portada")
    }

    @Test
    fun capture_grabando_digital_sin_senal() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
                GrabandoCockpitContent(
                    recordingState = LiveRecordingState(
                        isRecording = true, isPaused = false, currentSpeedKmh = 0.0,
                        isSpeedReliable = false, gpsStatus = GpsSignalStatus.NO_SIGNAL,
                        distanceKm = 9.80, elapsedSeconds = 815L
                    ),
                    speedometerStyle = SpeedometerStyle.DIGITAL,
                    speedometerMaxKmh = 160,
                    speedLimitKmh = 70,
                    onMinimize = {}, onTogglePause = {}, onRequestFinish = {},
                    mediaPreviewState = RiderMediaPreviewState(
                        snapshot = MediaPlaybackSnapshot(isPlaying = true, hasActiveSession = true, listenerEnabled = false),
                        connectedBtName = "Cardo Packtalk"
                    )
                )
            }
        }
        saveCapture("04_grabando_digital_sin_senal")
    }

    @Test
    fun capture_grabando_arco() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
                GrabandoCockpitContent(
                    recordingState = LiveRecordingState(
                        isRecording = true, isPaused = false, currentSpeedKmh = 68.0,
                        isSpeedReliable = true, gpsStatus = GpsSignalStatus.GOOD,
                        distanceKm = 12.60, elapsedSeconds = 990L
                    ),
                    speedometerStyle = SpeedometerStyle.ARCO,
                    speedometerMaxKmh = 160,
                    speedLimitKmh = 70,
                    onMinimize = {}, onTogglePause = {}, onRequestFinish = {},
                    mediaPreviewState = RiderMediaPreviewState(
                        snapshot = MediaPlaybackSnapshot(
                            title = "Midnight City", artist = "M83",
                            isPlaying = true, hasActiveSession = true,
                            positionMs = 92_000L, durationMs = 243_000L, listenerEnabled = true
                        ),
                        connectedBtName = "Cardo Packtalk"
                    )
                )
            }
        }
        saveCapture("05_grabando_arco")
    }

    @Test
    fun capture_grabando_aguja() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
                GrabandoCockpitContent(
                    recordingState = LiveRecordingState(
                        isRecording = true, isPaused = false, currentSpeedKmh = 76.0,
                        isSpeedReliable = true, gpsStatus = GpsSignalStatus.GOOD,
                        distanceKm = 15.10, elapsedSeconds = 1120L
                    ),
                    speedometerStyle = SpeedometerStyle.AGUJA,
                    speedometerMaxKmh = 160,
                    speedLimitKmh = 70,
                    onMinimize = {}, onTogglePause = {}, onRequestFinish = {},
                    mediaPreviewState = RiderMediaPreviewState(
                        snapshot = MediaPlaybackSnapshot(
                            title = "Starboy", artist = "The Weeknd",
                            isPlaying = true, hasActiveSession = true,
                            positionMs = 60_000L, durationMs = 230_000L, listenerEnabled = true
                        ),
                        connectedBtName = null,
                        favoriteBtName = "Cardo Packtalk"
                    )
                )
            }
        }
        saveCapture("06_grabando_aguja")
    }

    @Test
    fun capture_detalle_odometro_claro() {
        composeRule.mainClock.autoAdvance = false
        val base = 1_700_000_000_000L
        val reliableTrip = TripEntity(
            id = 11L, dateMillis = base, origin = "Casa", destination = "Oficina",
            distanceKm = 27.50, purpose = "Trabajo", estimatedCost = 36.50,
            startTimeMillis = base, endTimeMillis = base + 2_640_000L,
            totalTimeSeconds = 2_640L, movingTimeSeconds = 1_920L, stoppedTimeSeconds = 720L,
            avgSpeedKmh = 51.5, maxSpeedKmh = 87.3, stopCount = 4,
            hasGpsData = true, odometerAdjustmentKm = 0.80, confirmedOdometerKm = 30914.30
        )
        composeRule.setContent {
            BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
                TripDetailScreen(
                    trip = reliableTrip, onBack = {}, onUpdateTrip = {}, onDeleteTrip = {},
                    showInteractiveMap = false
                )
            }
        }
        saveCapture("07_detalle_odometro_claro")
    }

    @Test
    fun capture_detalle_gps_no_confiable() {
        composeRule.mainClock.autoAdvance = false
        val base = 1_700_000_000_000L
        val unreliableTrip = TripEntity(
            id = 12L, dateMillis = base, origin = "Inicio del viaje", destination = "Meta del viaje",
            distanceKm = 2.10, purpose = "Trabajo", estimatedCost = 3.20,
            startTimeMillis = base, endTimeMillis = base + 240_000L,
            totalTimeSeconds = 240L, movingTimeSeconds = 180L, stoppedTimeSeconds = 0L,
            avgSpeedKmh = 34.2, maxSpeedKmh = 48.0, stopCount = 0,
            hasGpsData = true, odometerAdjustmentKm = 2.40, confirmedOdometerKm = 10504.50
        )
        composeRule.setContent {
            BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
                TripDetailScreen(
                    trip = unreliableTrip, onBack = {}, onUpdateTrip = {}, onDeleteTrip = {},
                    showInteractiveMap = false
                )
            }
        }
        saveCapture("08_detalle_gps_no_confiable")
    }
}
