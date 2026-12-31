package com.example

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.gps.LiveRecordingState
import com.example.gps.SpeedOverlayService
import com.example.media.BluetoothAudioHelper
import com.example.media.BluetoothDeviceSummary
import com.example.media.MediaPlaybackController
import com.example.media.MediaPlaybackSnapshot
import com.example.ui.components.RiderMediaPreviewState
import com.example.ui.screens.FinishTripConfirmationDialog
import com.example.ui.screens.GrabandoCockpitContent
import com.example.ui.theme.BikerlyTheme
import com.example.ui.theme.SpeedometerDefaults
import com.example.ui.theme.SpeedometerStyle
import com.example.widget.WidgetDataStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Copiloto191Test {

    @get:Rule
    val composeRule = createComposeRule()

    private fun verifyGrabandoViewport(
        label: String,
        fontScale: Float,
        style: SpeedometerStyle,
        speedKmh: Double
    ) {
        val sampleState = LiveRecordingState(
            isRecording = true,
            isPaused = false,
            currentSpeedKmh = speedKmh,
            isSpeedReliable = true,
            gpsStatus = com.example.gps.GpsSignalStatus.GOOD,
            distanceKm = 18.4,
            elapsedSeconds = 1520L
        )
        val previewMedia = RiderMediaPreviewState(
            snapshot = MediaPlaybackSnapshot(
                title = "Midnight City",
                artist = "M83",
                isPlaying = true,
                hasActiveSession = true,
                positionMs = 85_000L,
                durationMs = 240_000L,
                listenerEnabled = true
            ),
            connectedBtName = "Cardo Packtalk"
        )

        var savedClicked = false
        var discardedClicked = false

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = fontScale)
            ) {
                BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        var showFinish by remember { mutableStateOf(false) }
                        GrabandoCockpitContent(
                            recordingState = sampleState,
                            speedometerStyle = style,
                            speedometerMaxKmh = 160,
                            speedLimitKmh = 70,
                            onMinimize = {},
                            onTogglePause = {},
                            onRequestFinish = { showFinish = true },
                            mediaPreviewState = previewMedia
                        )
                        if (showFinish) {
                            FinishTripConfirmationDialog(
                                onSave = {
                                    savedClicked = true
                                    showFinish = false
                                },
                                onDiscard = {
                                    discardedClicked = true
                                    showFinish = false
                                },
                                onKeepRecording = { showFinish = false }
                            )
                        }
                    }
                }
            }
        }

        // Verificar presencia y visibilidad de controles clave
        composeRule.onNodeWithTag("grabando_topbar").assertIsDisplayed()
        composeRule.onNodeWithText("Ruta").assertIsDisplayed()
        composeRule.onNodeWithTag("trip_minimize_overlay_button").assertIsDisplayed()
        composeRule.onNodeWithTag("grabando_speedometer_container").assertIsDisplayed()
        composeRule.onNodeWithTag("rider_media_capsule").assertIsDisplayed()
        composeRule.onNodeWithTag("rider_bt_connected_icon").assertIsDisplayed()
        composeRule.onNodeWithTag("grabando_metrics_row").assertIsDisplayed()
        composeRule.onNodeWithTag("trip_pause_button").assertIsDisplayed()
        composeRule.onNodeWithTag("trip_stop_recording_button").assertIsDisplayed()

        // Sin banners de velocidad ni barra inferior de navegación
        composeRule.onNodeWithText("Arriba de 70 km/h", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Ritmo controlado", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("marcas cada 20", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Gasolina").assertDoesNotExist()
        composeRule.onNodeWithText("Ajustes").assertDoesNotExist()

        // Geometría sin solapes y controles inferiores completamente dentro del viewport
        val rootBounds = composeRule.onNodeWithTag("grabando_screen").getUnclippedBoundsInRoot()
        val topBarBounds = composeRule.onNodeWithTag("grabando_topbar").getUnclippedBoundsInRoot()
        val speedBounds = composeRule.onNodeWithTag("grabando_speedometer_container").getUnclippedBoundsInRoot()
        val mediaBounds = composeRule.onNodeWithTag("rider_media_capsule").getUnclippedBoundsInRoot()
        val metricsBounds = composeRule.onNodeWithTag("grabando_metrics_row").getUnclippedBoundsInRoot()
        val actionsBounds = composeRule.onNodeWithTag("grabando_actions_row").getUnclippedBoundsInRoot()

        assertTrue("$label: TopBar overlaps speedometer", topBarBounds.bottom <= speedBounds.top + 1.dp)
        assertTrue("$label: Speedometer overlaps media capsule", speedBounds.bottom <= mediaBounds.top + 1.dp)
        assertTrue("$label: Media capsule overlaps metrics row", mediaBounds.bottom <= metricsBounds.top + 1.dp)
        assertTrue("$label: Metrics row overlaps action buttons", metricsBounds.bottom <= actionsBounds.top + 1.dp)
        assertTrue(
            "$label: Bottom actions clipped off-screen: actionsBottom=${actionsBounds.bottom}, rootBottom=${rootBounds.bottom}",
            actionsBounds.bottom <= rootBounds.bottom + 1.dp
        )

        val speedHeight = (speedBounds.bottom - speedBounds.top).value
        val rootHeight = (rootBounds.bottom - rootBounds.top).value
        assertTrue(
            "$label: Speedometer height ratio too small ($speedHeight / $rootHeight)",
            speedHeight >= rootHeight * 0.38f
        )

        // Tocar Finalizar debe abrir el diálogo con Guardar / Descartar / Seguir grabando
        composeRule.onNodeWithTag("trip_stop_recording_button").performClick()
        composeRule.onNodeWithTag("trip_finish_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("trip_dialog_save").assertIsDisplayed()
        composeRule.onNodeWithTag("trip_dialog_discard").assertIsDisplayed()
        composeRule.onNodeWithTag("trip_dialog_keep_recording").assertIsDisplayed()

        // Probar Seguir grabando cierra el diálogo sin guardar ni descartar
        composeRule.onNodeWithTag("trip_dialog_keep_recording").performClick()
        composeRule.onNodeWithTag("trip_finish_dialog").assertDoesNotExist()
        assertFalse(savedClicked)
        assertFalse(discardedClicked)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h780dp-xxhdpi")
    fun grabandoLayout_61Inch_Font100_Arco_NoOverlap() {
        verifyGrabandoViewport("6.1\" 360x780 1.0x Arco", 1.0f, SpeedometerStyle.ARCO, 58.0)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h780dp-xxhdpi")
    fun grabandoLayout_61Inch_Font115_Aguja_NoOverlap() {
        verifyGrabandoViewport("6.1\" 360x780 1.15x Aguja", 1.15f, SpeedometerStyle.AGUJA, 84.0)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun grabandoLayout_69Inch_Font100_Digital_NoOverlap() {
        verifyGrabandoViewport("6.9\" 412x915 1.0x Digital", 1.0f, SpeedometerStyle.DIGITAL, 76.0)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun grabandoLayout_69Inch_Font115_Arco_NoOverlap() {
        verifyGrabandoViewport("6.9\" 412x915 1.15x Arco", 1.15f, SpeedometerStyle.ARCO, 62.0)
    }

    @Test
    fun widgetDataStore_neverReturnsFakeValues() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        WidgetDataStore.update(context, odometerKm = null, autonomyKm = null)
        val empty = WidgetDataStore.read(context)
        assertEquals("—", empty.odometerText)
        assertEquals("Sin datos", empty.autonomyText)

        WidgetDataStore.update(context, odometerKm = 0.0, autonomyKm = -5.0)
        val zeros = WidgetDataStore.read(context)
        assertEquals("—", zeros.odometerText)
        assertEquals("Sin datos", zeros.autonomyText)

        WidgetDataStore.update(context, odometerKm = 12450.4, autonomyKm = 240.2)
        val populated = WidgetDataStore.read(context)
        assertTrue(populated.odometerText.endsWith(" km"))
        assertTrue(populated.odometerText.contains("12") && populated.odometerText.contains("450"))
        assertEquals("240 km", populated.autonomyText)
    }

    @Test
    fun overlayService_remembersPositionAndRespectsSpeedLimitColor() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNull(SpeedOverlayService.loadOverlayPosition(context))

        SpeedOverlayService.saveOverlayPosition(context, 240, 510)
        assertEquals(240 to 510, SpeedOverlayService.loadOverlayPosition(context))

        assertEquals(SpeedOverlayService.COLOR_PIXEL_BLUE, SpeedOverlayService.overlayAccentColorHex(65.0, 70, false))
        assertEquals(SpeedOverlayService.COLOR_PIXEL_BLUE, SpeedOverlayService.overlayAccentColorHex(70.0, 70, false))
        assertEquals(SpeedOverlayService.COLOR_LIMIT_AMBER, SpeedOverlayService.overlayAccentColorHex(75.0, 70, false))
        assertEquals(SpeedOverlayService.COLOR_LIMIT_RED, SpeedOverlayService.overlayAccentColorHex(85.0, 70, false))
        assertEquals(SpeedOverlayService.COLOR_PAUSED, SpeedOverlayService.overlayAccentColorHex(90.0, 70, true))
    }

    @Test
    fun bluetoothFavoritePersistenceAndMediaListenerDefaults() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNull(BluetoothAudioHelper.getFavoriteDevice(context))

        val intercom = BluetoothDeviceSummary(name = "Cardo Freecom 4X", address = "AA:BB:CC:DD:EE:FF")
        BluetoothAudioHelper.setFavoriteDevice(context, intercom)
        assertEquals(intercom, BluetoothAudioHelper.getFavoriteDevice(context))

        BluetoothAudioHelper.setFavoriteDevice(context, null)
        assertNull(BluetoothAudioHelper.getFavoriteDevice(context))

        assertEquals(
            "Solo para ver qué canción suena, no leemos tus mensajes",
            MediaPlaybackController.NOTIFICATION_LISTENER_EXPLANATION
        )
        assertFalse(MediaPlaybackController.isNotificationListenerEnabled(context))
        assertEquals(70, SpeedometerDefaults.sanitizeSpeedLimit(999))
        assertEquals(80, SpeedometerDefaults.sanitizeSpeedLimit(80))
    }
}
