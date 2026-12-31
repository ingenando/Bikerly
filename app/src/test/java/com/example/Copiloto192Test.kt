package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.example.data.TripEntity
import com.example.domain.Formatters
import com.example.gps.GpsSignalStatus
import com.example.gps.GpsThresholds
import com.example.gps.LiveGpsTracker
import com.example.gps.LiveRecordingState
import com.example.gps.OdometerAdjustmentAssessment
import com.example.gps.OdometerReliability
import com.example.gps.SpeedOverlayService
import com.example.gps.TripMetricsAnalyzer
import com.example.gps.TripPoint
import com.example.logging.AppLog
import com.example.media.MediaPlaybackSnapshot
import com.example.ui.components.RiderMediaCapsule
import com.example.ui.components.RiderMediaPreviewState
import com.example.ui.screens.GrabandoCockpitContent
import com.example.ui.screens.TripDetailScreen
import com.example.ui.theme.BikerlyTheme
import com.example.ui.theme.SpeedometerStyle
import com.example.update.UpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class Copiloto192Test {

    @get:Rule
    val composeRule = createComposeRule()

    // -----------------------------------------------------------------------
    // 1. GPS HONESTO, SALTOS IMPOSIBLES, INICIO EN MOVIMIENTO, DERIVA Y HUECOS
    // -----------------------------------------------------------------------

    @Test
    fun impossibleJump150Kmh_isRejectedAndDoesNotContaminateMaxOrDistance() {
        val tracker = LiveGpsTracker(configuredMaxSpeedKmh = 120)
        val t0 = 1_700_000_000_000L
        tracker.reset(t0)

        // Dos puntos confiables a ~35 km/h (~9.7 m/s ≈ 0.000087 deg lat/s)
        val p0 = TripPoint(t0, 19.4300, -99.1300, speedKmh = 35.0, accuracyM = 8f)
        val p1 = TripPoint(t0 + 2_000L, 19.43018, -99.1300, speedKmh = 36.0, accuracyM = 9f)
        tracker.onFix(p0, t0, hasSensorSpeed = true)
        val e1 = tracker.onFix(p1, t0 + 2_000L, hasSensorSpeed = true)
        assertTrue(e1.accepted)

        // Salto imposible a ~150.9 km/h en 4 segundos (~168 m de golpe)
        val jump = TripPoint(t0 + 6_000L, 19.43170, -99.1300, speedKmh = 36.0, accuracyM = 20f)
        val eJump = tracker.onFix(jump, t0 + 6_000L, hasSensorSpeed = true)
        assertFalse("Salto de ~150.9 km/h debe ser rechazado", eJump.accepted)
        assertNull("Velocidad tras salto sospechoso debe ser null (--)", eJump.reliableSpeedKmh)
        assertEquals(GpsSignalStatus.WEAK, eJump.status)

        // Punto siguiente vuelve a la ruta real (~35 km/h desde p1)
        val p2 = TripPoint(t0 + 8_000L, 19.43070, -99.1300, speedKmh = 35.0, accuracyM = 8f)
        val e2 = tracker.onFix(p2, t0 + 8_000L, hasSensorSpeed = true)
        assertTrue(e2.accepted)
        assertTrue("Máxima no puede ser contaminada por 150.9 km/h: ${tracker.maxReliableSpeedKmh}", tracker.maxReliableSpeedKmh < 55.0)
        assertTrue("Distancia filtrada debe ser mucho menor a la cruda con salto", tracker.filteredDistanceKm < 0.15)
    }

    @Test
    fun badAccuracy86And122m_rejectedAndSpeedShowsDashNotZero() {
        val tracker = LiveGpsTracker(configuredMaxSpeedKmh = 140)
        val t0 = 1_700_000_000_000L
        tracker.reset(t0)

        // Caso real 30 dic: precisión empeorando 28 -> 54 -> 68 -> 86 -> 122 m
        val accuracies = listOf(28f, 30f, 54f, 60f, 61f, 68f, 86f, 122f)
        accuracies.forEachIndexed { idx, acc ->
            val ts = t0 + (idx + 1) * 3_000L
            val pt = TripPoint(ts, 19.43 + idx * 0.0005, -99.13, speedKmh = 0.0, accuracyM = acc)
            val eval = tracker.onFix(pt, ts, hasSensorSpeed = true)
            assertFalse("Precisión $acc m debe rechazarse", eval.accepted)
            assertNull("Con mala precisión no debe fingirse 0 km/h", eval.reliableSpeedKmh)
        }
        assertEquals(0.0, tracker.filteredDistanceKm, 0.0001)
        assertEquals(GpsSignalStatus.WEAK, tracker.currentStatus)
    }

    @Test
    fun speedZeroWhileDistanceRising_dec30FieldBug_rejected() {
        val tracker = LiveGpsTracker(configuredMaxSpeedKmh = 140)
        val t0 = 1_700_000_000_000L
        tracker.reset(t0)

        tracker.onFix(TripPoint(t0, 19.4300, -99.1300, speedKmh = 0.0, accuracyM = 8f), t0, hasSensorSpeed = true)
        // Sensor dice 0.0 km/h pero coordenadas saltan 150 m en 4 s (~135 km/h derivados)
        val badJump = TripPoint(t0 + 4_000L, 19.43135, -99.1300, speedKmh = 0.0, accuracyM = 18f)
        val eval = tracker.onFix(badJump, t0 + 4_000L, hasSensorSpeed = true)
        assertFalse(eval.accepted)
        assertEquals(0.0, tracker.filteredDistanceKm, 0.0001)
        assertNull(eval.reliableSpeedKmh)
    }

    @Test
    fun startInMotion_discardsErraticFirstFixAndStabilizes() {
        val tracker = LiveGpsTracker(configuredMaxSpeedKmh = 140)
        val t0 = 1_700_000_000_000L
        tracker.reset(t0)

        // Primer punto dudoso (precisión 22 m, lejos de la ruta real)
        val erraticFirst = TripPoint(t0, 19.4500, -99.1300, speedKmh = 35.0, accuracyM = 22f)
        val e0 = tracker.onFix(erraticFirst, t0, hasSensorSpeed = true)
        assertFalse(e0.accepted)
        assertEquals(GpsSignalStatus.SEARCHING, e0.status)

        // Segundo punto real a 2 km de distancia en 2 s -> descarta el primer punto errático
        val real1 = TripPoint(t0 + 2_000L, 19.4300, -99.1300, speedKmh = 35.0, accuracyM = 18f)
        val e1 = tracker.onFix(real1, t0 + 2_000L, hasSensorSpeed = true)
        assertFalse(e1.accepted)
        assertEquals("salto_inicio_descartado", e1.rejectReason)
        assertEquals(0.0, tracker.filteredDistanceKm, 0.0001)

        // Tercer punto coherente con real1 (~20 m en 2 s ≈ 36 km/h) -> confirma inicio limpio
        val real2 = TripPoint(t0 + 4_000L, 19.43018, -99.1300, speedKmh = 36.0, accuracyM = 15f)
        val e2 = tracker.onFix(real2, t0 + 4_000L, hasSensorSpeed = true)
        assertTrue(e2.accepted)
        assertEquals(GpsSignalStatus.GOOD, e2.status)
        assertTrue(tracker.filteredDistanceKm in 0.015..0.030)
    }

    @Test
    fun stationaryDrift_withGoodGps_addsZeroDistanceAndZeroSpeed() {
        val tracker = LiveGpsTracker(configuredMaxSpeedKmh = 140)
        val t0 = 1_700_000_000_000L
        tracker.reset(t0)

        tracker.onFix(TripPoint(t0, 19.43000, -99.13000, speedKmh = 0.0, accuracyM = 6f), t0, hasSensorSpeed = true)
        // Oscilaciones pequeñas de 3-6 metros estando parado (sensor < 2 km/h)
        val drifts = listOf(
            19.43003 to -99.13002,
            19.42998 to -99.13001,
            19.43004 to -99.12999,
            19.43000 to -99.13000
        )
        drifts.forEachIndexed { idx, (lat, lon) ->
            val ts = t0 + (idx + 1) * 2_000L
            val eval = tracker.onFix(TripPoint(ts, lat, lon, speedKmh = 0.5, accuracyM = 7f), ts, hasSensorSpeed = true)
            assertTrue(eval.accepted)
            assertEquals(0.0, eval.reliableSpeedKmh ?: -1.0, 0.01)
            assertFalse(eval.isMoving)
        }
        assertEquals(0.0, tracker.filteredDistanceKm, 0.0001)
    }

    @Test
    fun signalLoss10sWeak_30sNoSignal_andHysteresisRecovery() {
        val tracker = LiveGpsTracker(configuredMaxSpeedKmh = 140)
        val t0 = 1_700_000_000_000L
        tracker.reset(t0)

        // Arranque: Buscando GPS
        assertEquals(GpsSignalStatus.SEARCHING, tracker.currentStatus)

        // Primer punto bueno
        tracker.onFix(TripPoint(t0, 19.4300, -99.1300, speedKmh = 40.0, accuracyM = 8f), t0, hasSensorSpeed = true)
        assertEquals(GpsSignalStatus.GOOD, tracker.currentStatus)
        assertNotNull(tracker.smoothedSpeedKmh)

        // 6 s sin punto -> velocidad ya caducó (> 5 s), debe mostrar "--" (null)
        tracker.onTick(t0 + 6_000L, isPaused = false, hasPermission = true, isLocationEnabled = true)
        assertNull("Velocidad > 5 s debe mostrar --", tracker.smoothedSpeedKmh)

        // 11 s sin punto -> GPS débil
        val st11 = tracker.onTick(t0 + 11_000L, isPaused = false, hasPermission = true, isLocationEnabled = true)
        assertEquals(GpsSignalStatus.WEAK, st11)
        assertEquals("GPS débil", st11.label)

        // 31 s sin punto -> Sin señal GPS
        val st31 = tracker.onTick(t0 + 31_000L, isPaused = false, hasPermission = true, isLocationEnabled = true)
        assertEquals(GpsSignalStatus.NO_SIGNAL, st31)
        assertEquals("Sin señal GPS", st31.label)

        // Ubicación apagada y sin permiso
        assertEquals(
            GpsSignalStatus.LOCATION_OFF,
            tracker.onTick(t0 + 32_000L, isPaused = false, hasPermission = true, isLocationEnabled = false)
        )
        assertEquals(
            GpsSignalStatus.NO_PERMISSION,
            tracker.onTick(t0 + 33_000L, isPaused = false, hasPermission = false, isLocationEnabled = true)
        )

        // Volver a estado sin señal y recuperar con 2 puntos confiables (precisión 20 m -> histéresis de 2 puntos)
        tracker.onTick(t0 + 34_000L, isPaused = false, hasPermission = true, isLocationEnabled = true)
        val rec1 = tracker.onFix(TripPoint(t0 + 35_000L, 19.4350, -99.1300, speedKmh = 42.0, accuracyM = 20f), t0 + 35_000L, hasSensorSpeed = true)
        assertEquals("Hueco grande NO debe inventar tramo recto", 0.0, rec1.deltaDistanceKm, 0.0001)
        assertEquals("Primer punto 20m aún en histéresis", GpsSignalStatus.NO_SIGNAL, rec1.status)

        val rec2 = tracker.onFix(TripPoint(t0 + 37_000L, 19.4352, -99.1300, speedKmh = 42.0, accuracyM = 18f), t0 + 37_000L, hasSensorSpeed = true)
        assertEquals(GpsSignalStatus.RECOVERED, rec2.status)
        assertEquals("GPS recuperado", rec2.status.label)
        assertNotNull(rec2.reliableSpeedKmh)

        // Tras pasar la ventana breve de "GPS recuperado", vuelve a estado normal GOOD
        val afterRecovery = tracker.onTick(t0 + 42_000L, isPaused = false, hasPermission = true, isLocationEnabled = true)
        assertEquals(GpsSignalStatus.GOOD, afterRecovery)
    }

    // -----------------------------------------------------------------------
    // 2. TIEMPOS CONSISTENTES, PROMEDIO EXPLICABLE Y ODÓMETRO CLARO
    // -----------------------------------------------------------------------

    @Test
    fun timeAccounting_alwaysSumsExactlyToTotalAcrossNormalStopPauseWeakAndSpike() {
        val base = 1_700_000_000_000L
        val pts = mutableListOf<TripPoint>()
        var t = base
        var lat = 19.4300

        // 1) 60 s en movimiento normal (~36 km/h = 10 m/s, 2 s por fix)
        for (i in 0..30) {
            pts.add(TripPoint(t, lat, -99.1300, speedKmh = 36.0, accuracyM = 8f))
            t += 2_000L
            lat += 0.00018
        }
        // 2) Salto ida-vuelta aislado (150 km/h) -> debe ser descartado
        pts.add(TripPoint(t, lat + 0.0025, -99.1300, speedKmh = 36.0, accuracyM = 18f))
        t += 2_000L
        pts.add(TripPoint(t, lat + 0.00018, -99.1300, speedKmh = 36.0, accuracyM = 8f))
        lat += 0.00018

        // 3) 40 s detenido con buen GPS
        for (i in 0 until 20) {
            t += 2_000L
            pts.add(TripPoint(t, lat, -99.1300, speedKmh = 0.0, accuracyM = 6f))
        }

        // 4) 30 s sin GPS confiable (hueco de 30 s)
        t += 30_000L
        lat += 0.0030
        pts.add(TripPoint(t, lat, -99.1300, speedKmh = 36.0, accuracyM = 9f))

        // 5) 20 s adicionales en movimiento tras recuperar
        for (i in 1..10) {
            t += 2_000L
            lat += 0.00018
            pts.add(TripPoint(t, lat, -99.1300, speedKmh = 38.0, accuracyM = 8f))
        }

        val metrics = TripMetricsAnalyzer.analyze(
            rawPoints = pts,
            configuredMaxSpeedKmh = 120,
            pausedSecondsOverride = 10L
        )
        val sum = metrics.movingTimeSeconds +
            metrics.stoppedTimeSeconds +
            metrics.pausedTimeSeconds +
            metrics.noReliableGpsSeconds +
            metrics.unclassifiedTimeSeconds

        assertEquals("La suma de categorías de tiempo SIEMPRE debe igualar totalTimeSeconds", metrics.totalTimeSeconds, sum)
        assertTrue("Debe registrar tiempo en movimiento", metrics.movingTimeSeconds >= 60L)
        assertTrue("Debe registrar tiempo detenido", metrics.stoppedTimeSeconds >= 30L)
        assertTrue("Debe registrar pausa manual", metrics.pausedTimeSeconds == 10L)
        assertTrue("Debe registrar tiempo sin GPS confiable por el hueco", metrics.noReliableGpsSeconds >= 15L)
        assertTrue("Salto 150 km/h no debe contaminar máxima: ${metrics.maxSpeedKmh}", metrics.maxSpeedKmh < 60.0)
        assertTrue("Promedio debe ser consistente con distancia/movimiento", metrics.avgSpeedKmh in 25.0..50.0)
    }

    @Test
    fun odometerReliability_handlesDec30ShortUnreliableAndLongReliableCases() {
        // Caso real 30 dic: distancia 2.1 km y ajuste +2.4 km -> NO CONFIABLE
        val badCase = OdometerReliability.evaluate(gpsDistanceKm = 2.10, adjustmentKm = 2.40)
        assertFalse(badCase.isReliable)
        assertEquals("Ajuste no confiable por GPS débil", OdometerAdjustmentAssessment.UNRELIABLE_TITLE)

        // Caso real 30 dic: distancia 27.50 km y ajuste +0.80 km -> CONFIABLE
        val goodCase = OdometerReliability.evaluate(gpsDistanceKm = 27.50, adjustmentKm = 0.80)
        assertTrue(goodCase.isReliable)
        assertEquals("27.50 km", Formatters.kmPrecise(27.5))
        assertEquals("+0.80 km", Formatters.signedKmPrecise(0.8))
    }

    // -----------------------------------------------------------------------
    // 3. GUARDIA DE INACTIVIDAD SEGURA (PUNTO 7)
    // -----------------------------------------------------------------------

    @Test
    fun inactivityGuard_triggersOnlyWithGoodGpsStopNeverOnWeakOrNoSignalOrPause() {
        val tracker = LiveGpsTracker(configuredMaxSpeedKmh = 140)
        val t0 = 1_700_000_000_000L
        tracker.reset(t0)

        // Primero nos movemos realmente
        tracker.onFix(TripPoint(t0, 19.4300, -99.1300, speedKmh = 35.0, accuracyM = 8f), t0, hasSensorSpeed = true)
        tracker.onFix(TripPoint(t0 + 2_000L, 19.43018, -99.1300, speedKmh = 35.0, accuracyM = 8f), t0 + 2_000L, hasSensorSpeed = true)

        // Si se pierde GPS (30+ s sin señal) durante 20 min, JAMÁS debe disparar guardia
        var now = t0 + 4_000L
        repeat(20 * 60) {
            now += 1_000L
            tracker.onTick(now, isPaused = false, hasPermission = true, isLocationEnabled = true)
        }
        assertFalse("Nunca disparar guardia con Sin señal GPS", tracker.inactivityAlertTriggered)

        // Recuperar buen GPS y quedar detenido real 15 min
        tracker.onFix(TripPoint(now + 1_000L, 19.4302, -99.1300, speedKmh = 0.0, accuracyM = 6f), now + 1_000L, hasSensorSpeed = true)
        now += 2_000L
        repeat(GpsThresholds.INACTIVITY_ALERT_AFTER_SEC.toInt() + 2) { idx ->
            now += 1_000L
            if (idx % 3 == 0) {
                tracker.onFix(TripPoint(now, 19.4302, -99.1300, speedKmh = 0.0, accuracyM = 6f), now, hasSensorSpeed = true)
            }
            tracker.onTick(now, isPaused = false, hasPermission = true, isLocationEnabled = true)
        }
        assertTrue("Con GPS bueno y 15 min detenido real debe preguntar ¿Sigues en ruta?", tracker.inactivityAlertTriggered)

        // Posponer 10 minutos apaga el aviso temporalmente
        tracker.snoozeInactivity(now)
        assertFalse(tracker.inactivityAlertTriggered)
    }

    // -----------------------------------------------------------------------
    // 4. ACTUALIZADOR, OVERLAY Y PRIVACIDAD SIN COORDENADAS
    // -----------------------------------------------------------------------

    @Test
    fun updater_detectsCurrentVersionAsLatestWithoutFalseWarning() {
        val release191NoApk = """
            {
              "tag_name": "v1.9.1",
              "name": "Copiloto NX 1.9.1",
              "body": "Mejoras de ruta",
              "assets": []
            }
        """.trimIndent()
        assertNull(UpdateManager.parseLatestReleaseJson(release191NoApk, "1.9.1"))

        val release192WithApk = """
            {
              "tag_name": "v1.9.2",
              "name": "Copiloto NX 1.9.2",
              "body": "GPS honesto",
              "assets": [
                { "name": "Copiloto-NX.apk", "browser_download_url": "https://example.com/Copiloto-NX.apk", "size": 123456 }
              ]
            }
        """.trimIndent()
        val parsed = UpdateManager.parseLatestReleaseJson(release192WithApk, "1.9.1")
        assertNotNull(parsed)
        assertEquals("1.9.2", parsed?.version)
    }

    @Test
    fun diagnosticsSanitizer_neverLeaksLatLonCoordinates() {
        val raw = "resumen estado=GOOD lat=19.43261 lon=-99.13321 coord=19.4326,-99.1332 correo=test@example.com"
        val cleaned = AppLog.sanitizeSecretsOnly(raw)
        assertFalse(cleaned.contains("19.4326"))
        assertFalse(cleaned.contains("-99.1332"))
        assertFalse(cleaned.contains("test@example.com"))
    }

    @Test
    fun overlayHelper_showsStatusWhenDegradedAndColorForWeakOrLost() {
        assertEquals("GPS débil", SpeedOverlayService.overlayGpsStatusLabel(GpsSignalStatus.WEAK, false))
        assertEquals("Sin señal GPS", SpeedOverlayService.overlayGpsStatusLabel(GpsSignalStatus.NO_SIGNAL, false))
        assertNull(SpeedOverlayService.overlayGpsStatusLabel(GpsSignalStatus.GOOD, false))
        assertEquals(
            SpeedOverlayService.COLOR_LIMIT_AMBER,
            SpeedOverlayService.overlayAccentColorHex(null, 70, false, GpsSignalStatus.WEAK)
        )
        assertEquals(
            SpeedOverlayService.COLOR_LIMIT_RED,
            SpeedOverlayService.overlayAccentColorHex(null, 70, false, GpsSignalStatus.NO_SIGNAL)
        )
    }

    // -----------------------------------------------------------------------
    // 5. PRUEBAS UI COMPOSE: DIGITAL PROTAGONISTA, MÚSICA GRANDE Y ODÓMETRO CLARO
    // -----------------------------------------------------------------------

    @Test
    @Config(sdk = [34], qualifiers = "w360dp-h780dp-xxhdpi")
    fun grabandoDigital_weakGpsShowsDashAndLargeMusicButtonsFitWithoutOverlap() {
        val weakState = LiveRecordingState(
            isRecording = true,
            isPaused = false,
            currentSpeedKmh = 0.0,
            isSpeedReliable = false,
            gpsStatus = GpsSignalStatus.WEAK,
            distanceKm = 2.13,
            elapsedSeconds = 240L
        )
        composeRule.setContent {
            BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
                Box(modifier = Modifier.fillMaxSize()) {
                    GrabandoCockpitContent(
                        recordingState = weakState,
                        speedometerStyle = SpeedometerStyle.DIGITAL,
                        speedometerMaxKmh = 160,
                        speedLimitKmh = 70,
                        onMinimize = {},
                        onTogglePause = {},
                        onRequestFinish = {},
                        mediaPreviewState = RiderMediaPreviewState(
                            snapshot = MediaPlaybackSnapshot(
                                title = "Canción con título bastante largo para probar recorte limpio",
                                artist = "Artista de prueba",
                                isPlaying = true,
                                hasActiveSession = true,
                                positionMs = 75_000L,
                                durationMs = 210_000L,
                                listenerEnabled = true
                            ),
                            connectedBtName = null,
                            favoriteBtName = "Cardo Packtalk"
                        )
                    )
                }
            }
        }

        // Velocidad honesta "--" y estado exacto "GPS débil"
        composeRule.onNodeWithTag("speedometer_value_text").assertTextEquals("--")
        composeRule.onNodeWithTag("speedometer_gps_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("grabando_gps_status").assertTextEquals("GPS débil")
        // Distancia con dos decimales
        composeRule.onNodeWithText("2.13 km").assertIsDisplayed()
        // Botón BT visible cuando está desconectado
        composeRule.onNodeWithTag("rider_bt_output_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("rider_media_progress").assertIsDisplayed()

        // Botones de música >= 64 dp y sin solapes
        val prevBounds = composeRule.onNodeWithTag("rider_media_prev").getUnclippedBoundsInRoot()
        val playBounds = composeRule.onNodeWithTag("rider_media_play_pause").getUnclippedBoundsInRoot()
        assertTrue("Botón anterior debe medir >= 64 dp", (prevBounds.bottom - prevBounds.top) >= 63.5.dp)
        assertTrue("Botón play/pausa debe medir >= 64 dp", (playBounds.bottom - playBounds.top) >= 63.5.dp)

        val rootBounds = composeRule.onNodeWithTag("grabando_screen").getUnclippedBoundsInRoot()
        val actionsBounds = composeRule.onNodeWithTag("grabando_actions_row").getUnclippedBoundsInRoot()
        assertTrue("Controles inferiores completos dentro de pantalla", actionsBounds.bottom <= rootBounds.bottom + 1.dp)
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun musicCard_connectedBtHidesConnectButtonAndIdleShowsSafeNoPlayback() {
        composeRule.setContent {
            BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
                RiderMediaCapsule(
                    buttonHeight = 72.dp,
                    previewState = RiderMediaPreviewState(
                        snapshot = MediaPlaybackSnapshot(isPlaying = false, hasActiveSession = false, listenerEnabled = false),
                        connectedBtName = "Intercom Casco"
                    )
                )
            }
        }
        composeRule.onNodeWithText("Sin reproducción").assertIsDisplayed()
        composeRule.onNodeWithText("Listo para controlar").assertIsDisplayed()
        composeRule.onNodeWithTag("rider_bt_connected_icon").assertIsDisplayed()
        composeRule.onNodeWithTag("rider_bt_output_pill").assertDoesNotExist()
        composeRule.onNodeWithTag("rider_media_progress_unknown").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun tripDetail_showsClearOdometerCardAndUnreliableWarningCard() {
        val base = 1_700_000_000_000L
        val unreliableTrip = TripEntity(
            id = 10L,
            dateMillis = base,
            origin = "Casa",
            destination = "Centro",
            distanceKm = 2.10,
            purpose = "Trabajo",
            estimatedCost = 3.20,
            startTimeMillis = base,
            endTimeMillis = base + 240_000L,
            totalTimeSeconds = 240L,
            movingTimeSeconds = 180L,
            stoppedTimeSeconds = 0L,
            avgSpeedKmh = 34.2,
            maxSpeedKmh = 48.0,
            hasGpsData = true,
            odometerAdjustmentKm = 2.40,
            confirmedOdometerKm = 10504.50
        )

        composeRule.setContent {
            BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
                TripDetailScreen(
                    trip = unreliableTrip,
                    onBack = {},
                    onUpdateTrip = {},
                    onDeleteTrip = {},
                    showInteractiveMap = false
                )
            }
        }

        composeRule.onNodeWithTag("trip_detail_odometer_card").assertIsDisplayed()
        composeRule.onNodeWithText("Ajuste no confiable por GPS débil").assertIsDisplayed()
        composeRule.onAllNodesWithText("2.10 km", substring = true)[0].assertIsDisplayed()
        composeRule.onNodeWithText("Sin GPS confiable").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
    fun tripDetail_showsReliableOdometerCardWithTwoDecimals() {
        val base = 1_700_000_000_000L
        val reliableTrip = TripEntity(
            id = 11L,
            dateMillis = base,
            origin = "Casa",
            destination = "Oficina",
            distanceKm = 27.50,
            purpose = "Trabajo",
            estimatedCost = 36.50,
            startTimeMillis = base,
            endTimeMillis = base + 2_640_000L,
            totalTimeSeconds = 2_640L,
            movingTimeSeconds = 1_920L,
            stoppedTimeSeconds = 720L,
            avgSpeedKmh = 51.5,
            maxSpeedKmh = 87.3,
            hasGpsData = true,
            odometerAdjustmentKm = 0.80,
            confirmedOdometerKm = 30914.30
        )

        composeRule.setContent {
            BikerlyTheme(darkTheme = true, dynamicColor = false, oledBlack = true) {
                TripDetailScreen(
                    trip = reliableTrip,
                    onBack = {},
                    onUpdateTrip = {},
                    onDeleteTrip = {},
                    showInteractiveMap = false
                )
            }
        }

        composeRule.onNodeWithTag("trip_detail_odometer_card").assertIsDisplayed()
        composeRule.onNodeWithText("Odómetro y GPS").assertIsDisplayed()
        composeRule.onAllNodesWithText("27.50 km", substring = true)[0].assertIsDisplayed()
        composeRule.onNodeWithText("+0.80 km").assertIsDisplayed()
        composeRule.onNodeWithText("30,914.30 km").assertIsDisplayed()
    }
}
