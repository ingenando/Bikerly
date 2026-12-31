package com.example

import com.example.data.BackupManager
import com.example.data.BikeProfile
import com.example.data.FuelLogEntity
import com.example.data.ServiceLogEntity
import com.example.data.TripEntity
import com.example.domain.BikerlyCalculator
import com.example.gps.TripMetricsAnalyzer
import com.example.gps.TripPoint
import com.example.logging.AppLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.cos
import kotlin.math.sin

class CopilotoNx170Test {
    @Test
    fun encodePointsPreservesFieldTripPoints() {
        val points = (0 until 1419).map { i ->
            TripPoint(
                timestampMillis = i * 1000L,
                latitude = 19.0 + i * 0.00001,
                longitude = -99.0 + sin(i / 40.0) * 0.001,
                speedKmh = 55.0,
                accuracyM = 4f
            )
        }
        val decoded = TripMetricsAnalyzer.decodePoints(TripMetricsAnalyzer.encodePoints(points))
        assertEquals(points.size, decoded.size)
        val analyzed = TripMetricsAnalyzer.analyze(points)
        val reanalyzed = TripMetricsAnalyzer.analyze(decoded)
        assertEquals(analyzed.distanceKm, reanalyzed.distanceKm, analyzed.distanceKm * 0.01)
    }

    @Test
    fun repairedTripDoesNotShrinkPlausibleStoredDistance() {
        val points = (0 until 80).map { i ->
            TripPoint(i * 8000L, 19.0 + i * 0.001, -99.0 + cos(i / 9.0) * 0.001, 45.0, accuracyM = 5f)
        }
        val trip = TripEntity(
            dateMillis = 0L, origin = "Inicio", destination = "Meta",
            distanceKm = 20.54, purpose = "Trabajo", estimatedCost = 16.0,
            avgSpeedKmh = 58.0, maxSpeedKmh = 90.0, hasGpsData = true,
            pointsJson = TripMetricsAnalyzer.encodePoints(points, maxPoints = 80)
        )
        assertEquals(20.54, TripMetricsAnalyzer.repairedTrip(trip).distanceKm, 0.001)
    }

    @Test
    fun partialFuelAccumulatesUntilNextFullTank() {
        val bike = BikeProfile(brand = "Italika", model = "FT200", displacementCc = 200, nickname = "Aguacate", colorName = "Verde", colorHex = "#2D6A4F", odometerKm = 1000.0)
        val logs = listOf(
            FuelLogEntity(id = 3, dateMillis = 3000, liters = 10.0, pricePerLiter = 24.0, totalPaid = 240.0, odometerKm = 1000.0, isFullTank = true),
            FuelLogEntity(id = 2, dateMillis = 2000, liters = 4.17, pricePerLiter = 23.99, totalPaid = 100.04, odometerKm = 850.0, isFullTank = false, gaugeState = "RESERVA_ROJA"),
            FuelLogEntity(id = 1, dateMillis = 1000, liters = 12.0, pricePerLiter = 24.0, totalPaid = 288.0, odometerKm = 500.0, isFullTank = true)
        )
        val summary = BikerlyCalculator.computeFuelSummary(bike, logs, emptyList(), emptyList())
        assertTrue(summary.averageKmPerLiter != null)
        assertEquals(500.0 / 14.17, summary.averageKmPerLiter!!, 0.01)
    }

    @Test
    fun invalidFullSegmentDoesNotMoveAnchorOrDiscardLiters() {
        val bike = BikeProfile(brand = "Italika", model = "FT200", displacementCc = 200, nickname = "Aguacate", colorName = "Verde", colorHex = "#2D6A4F", odometerKm = 1000.0)
        val logs = listOf(
            FuelLogEntity(id = 4, dateMillis = 4000, liters = 8.0, pricePerLiter = 24.0, totalPaid = 192.0, odometerKm = 1000.0, isFullTank = true),
            FuelLogEntity(id = 3, dateMillis = 3000, liters = 2.0, pricePerLiter = 24.0, totalPaid = 48.0, odometerKm = 400.0, isFullTank = true),
            FuelLogEntity(id = 2, dateMillis = 2000, liters = 4.0, pricePerLiter = 24.0, totalPaid = 96.0, odometerKm = 700.0, isFullTank = false),
            FuelLogEntity(id = 1, dateMillis = 1000, liters = 12.0, pricePerLiter = 24.0, totalPaid = 288.0, odometerKm = 500.0, isFullTank = true)
        )
        val summary = BikerlyCalculator.computeFuelSummary(bike, logs, emptyList(), emptyList())
        assertEquals(500.0 / 14.0, summary.averageKmPerLiter!!, 0.01)
    }

    @Test
    fun fullTankWithoutOdometerAccumulatesUntilNextMeasuredFull() {
        val bike = BikeProfile(brand = "Italika", model = "FT200", displacementCc = 200, nickname = "Aguacate", colorName = "Verde", colorHex = "#2D6A4F", odometerKm = 1000.0)
        val logs = listOf(
            FuelLogEntity(id = 3, dateMillis = 3000, liters = 7.0, pricePerLiter = 24.0, totalPaid = 168.0, odometerKm = 1000.0, isFullTank = true),
            FuelLogEntity(id = 2, dateMillis = 2000, liters = 7.0, pricePerLiter = 24.0, totalPaid = 168.0, odometerKm = null, isFullTank = true),
            FuelLogEntity(id = 1, dateMillis = 1000, liters = 12.0, pricePerLiter = 24.0, totalPaid = 288.0, odometerKm = 500.0, isFullTank = true)
        )
        val summary = BikerlyCalculator.computeFuelSummary(bike, logs, emptyList(), emptyList())
        assertEquals(500.0 / 14.0, summary.averageKmPerLiter!!, 0.01)
    }

    @Test
    fun diagnosticSanitizerHidesEmailAndCoordinatesByDefault() {
        val raw = "correo persona@example.com punto 19.123456, -99.123456 token=secreto"
        val sanitized = AppLog.sanitize(raw, Int.MAX_VALUE)
        assertFalse(sanitized.contains("persona@example.com"))
        assertFalse(sanitized.contains("19.123456"))
        assertFalse(sanitized.contains("secreto"))
        val detailed = AppLog.sanitizeSecretsOnly(raw)
        assertFalse(detailed.contains("19.123456"))
        assertFalse(detailed.contains("persona@example.com"))
        assertFalse(detailed.contains("secreto"))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CopilotoNx170BackupTest {
    @Test
    fun backupPreservesGaugeFloatAndTirePressures() {
        val bike = BikeProfile(
            brand = "Italika", model = "FT200", displacementCc = 200,
            nickname = "Aguacate", colorName = "Verde", colorHex = "#2D6A4F",
            odometerKm = 1000.0, fuelFloatReliable = false
        )
        val fuel = FuelLogEntity(
            dateMillis = 1000, liters = 4.17, pricePerLiter = 23.99,
            totalPaid = 100.04, odometerKm = 900.0, isFullTank = false,
            gaugeState = "RESERVA_ROJA"
        )
        val service = ServiceLogEntity(
            dateMillis = 2000, odometerKm = 950.0, cost = 0.0,
            parts = "Llantas y calibración de aire",
            serviceType = "Llantas y calibración de aire",
            tireFrontBeforePsi = 24.0, tireFrontAfterPsi = 28.0,
            tireRearBeforePsi = 27.0, tireRearAfterPsi = 32.0
        )
        val parsed = BackupManager.parse(
            BackupManager.exportJson(
                bikes = listOf(bike), activeBikeId = 1,
                fuel = listOf(fuel), services = listOf(service),
                reminders = emptyList(), issues = emptyList(), trips = emptyList(),
                checkIns = emptyList(), expenses = emptyList(), documents = emptyList()
            )
        )
        assertFalse(parsed.bikes.single().fuelFloatReliable)
        assertEquals("RESERVA_ROJA", parsed.fuel.single().gaugeState)
        assertEquals("Llantas y calibración de aire", parsed.services.single().serviceType)
        assertEquals(24.0, parsed.services.single().tireFrontBeforePsi!!, 0.001)
        assertEquals(28.0, parsed.services.single().tireFrontAfterPsi!!, 0.001)
        assertEquals(27.0, parsed.services.single().tireRearBeforePsi!!, 0.001)
        assertEquals(32.0, parsed.services.single().tireRearAfterPsi!!, 0.001)
    }

}
