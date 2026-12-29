package com.example

import com.example.backup.DriveBackup
import com.example.ui.theme.HomeCardConfig
import com.example.ui.theme.HomeCardId
import com.example.ui.theme.HomeCardSize
import com.example.ui.theme.HomeCustomizationStore
import com.example.ui.theme.HomeLayoutStyle
import com.example.ui.theme.SpeedometerDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Copiloto19UnitTest {

    @Test
    fun suggestedMaxSpeedMatchesSpecificationTable() {
        assertEquals(120, SpeedometerDefaults.suggestedMaxSpeed("Italika", "FT 200 GTS", 200))
        assertEquals(120, SpeedometerDefaults.suggestedMaxSpeed("Vento", "Workman 250", 250))
        assertEquals(120, SpeedometerDefaults.suggestedMaxSpeed("Kurazai", "Classic 125", 125))
        assertEquals(120, SpeedometerDefaults.suggestedMaxSpeed("MB", "Tekken 250", 250))
        assertEquals(120, SpeedometerDefaults.suggestedMaxSpeed("Veloci", "Xeverus 250", 250))

        assertEquals(160, SpeedometerDefaults.suggestedMaxSpeed("Bajaj", "Pulsar NS200", 200))
        assertEquals(160, SpeedometerDefaults.suggestedMaxSpeed("Bajaj", "Dominar 400", 373))
        assertEquals(160, SpeedometerDefaults.suggestedMaxSpeed("KTM", "Duke 390", 373))
        assertEquals(160, SpeedometerDefaults.suggestedMaxSpeed("Yamaha", "MT-03", 321))
        assertEquals(160, SpeedometerDefaults.suggestedMaxSpeed("Honda", "CB300F", 293))
        assertEquals(160, SpeedometerDefaults.suggestedMaxSpeed("Kawasaki", "Ninja 400", 399))

        assertEquals(200, SpeedometerDefaults.suggestedMaxSpeed("Honda", "CB500X", 471))
        assertEquals(200, SpeedometerDefaults.suggestedMaxSpeed("Suzuki", "V-Strom 650", 645))

        assertEquals(240, SpeedometerDefaults.suggestedMaxSpeed("Yamaha", "MT-09", 890))
        assertEquals(240, SpeedometerDefaults.suggestedMaxSpeed("Yamaha", "YZF-R6", 599))

        assertEquals(140, SpeedometerDefaults.suggestedMaxSpeed("", "", null))
        assertEquals(140, SpeedometerDefaults.suggestedMaxSpeed("Honda", "CB190R", 184))
    }

    @Test
    fun homeCustomizationRoundTripPreservesOrderSizeAndVisibility() {
        val custom = listOf(
            HomeCardConfig(HomeCardId.ODOMETER, HomeCardSize.LARGE, true),
            HomeCardConfig(HomeCardId.BIKE_PHOTO, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.MONTHLY_EXPENSES, HomeCardSize.MEDIUM, false),
            HomeCardConfig(HomeCardId.FUEL, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.TRIP_GPS, HomeCardSize.SMALL, true),
            HomeCardConfig(HomeCardId.AUTONOMY, HomeCardSize.MEDIUM, true),
            HomeCardConfig(HomeCardId.LAST_TRIP, HomeCardSize.MEDIUM, true),
            HomeCardConfig(HomeCardId.UPCOMING_SERVICES, HomeCardSize.MEDIUM, true)
        )
        val encoded = HomeCustomizationStore.encode(custom)
        val decoded = HomeCustomizationStore.parse(encoded, HomeLayoutStyle.DESTACADA)

        assertEquals(custom.size, decoded.size)
        assertEquals(HomeCardId.ODOMETER, decoded[0].id)
        assertEquals(HomeCardSize.LARGE, decoded[0].size)
        assertTrue(decoded[0].visible)
        assertEquals(HomeCardId.MONTHLY_EXPENSES, decoded[2].id)
        assertFalse(decoded[2].visible)
    }

    @Test
    fun backupPreviewParsesCountsAccurately() {
        val sampleJson = """
            {
              "format": "copiloto-nx-backup",
              "version": 3,
              "exportedAtMillis": 1735490000000,
              "bike": { "nickname": "Aguacates", "brand": "Italika", "model": "FT 200 GTS", "odometerKm": 30886.2 },
              "bikes": [ { "nickname": "Aguacates", "brand": "Italika", "model": "FT 200 GTS", "odometerKm": 30886.2 } ],
              "fuelLogs": [{}, {}, {}],
              "trips": [{}, {}],
              "serviceLogs": [{}],
              "reminders": [{}, {}, {}, {}],
              "expenses": [{}, {}],
              "documents": [{}]
            }
        """.trimIndent()

        val preview = DriveBackup.parseBackupPreview(sampleJson)
        assertEquals(1, preview.bikeCount)
        assertEquals("Aguacates", preview.primaryBikeName)
        assertEquals(30886.2, preview.odometerKm ?: 0.0, 0.01)
        assertEquals(3, preview.fuelCount)
        assertEquals(2, preview.tripCount)
        assertEquals(1, preview.serviceCount)
        assertEquals(4, preview.reminderCount)
        assertEquals(2, preview.expenseCount)
        assertEquals(1, preview.documentCount)
    }
}
