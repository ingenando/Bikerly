package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BikeProfile::class,
        FuelLogEntity::class,
        ServiceLogEntity::class,
        MaintenanceReminderEntity::class,
        IssueEntity::class,
        TripEntity::class,
        DailyCheckInEntity::class,
        ExpenseEntity::class,
        DocumentEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class BikerlyDatabase : RoomDatabase() {
    abstract fun bikerlyDao(): BikerlyDao

    companion object {
        @Volatile
        private var INSTANCE: BikerlyDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN startTimeMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trips ADD COLUMN endTimeMillis INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trips ADD COLUMN totalTimeSeconds INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trips ADD COLUMN movingTimeSeconds INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trips ADD COLUMN avgSpeedKmh REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE trips ADD COLUMN maxSpeedKmh REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE trips ADD COLUMN stopCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trips ADD COLUMN stoppedTimeSeconds INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trips ADD COLUMN urbanDistanceKm REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE trips ADD COLUMN urbanTimeSeconds INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trips ADD COLUMN highwayDistanceKm REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE trips ADD COLUMN highwayTimeSeconds INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trips ADD COLUMN expresswayDistanceKm REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE trips ADD COLUMN expresswayTimeSeconds INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trips ADD COLUMN minAltitudeM REAL")
                db.execSQL("ALTER TABLE trips ADD COLUMN maxAltitudeM REAL")
                db.execSQL("ALTER TABLE trips ADD COLUMN hasGpsData INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trips ADD COLUMN isImportedGpx INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trips ADD COLUMN isPrivate INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE trips ADD COLUMN pointsJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE trips ADD COLUMN hasPassenger INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trips ADD COLUMN hasExtraLoad INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE trips ADD COLUMN heavyTraffic INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS daily_checkins (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        dateMillis INTEGER NOT NULL,
                        odometerKm REAL,
                        distanceSource TEXT NOT NULL DEFAULT 'MANUAL',
                        distanceKm REAL NOT NULL DEFAULT 0.0,
                        didRefuel INTEGER NOT NULL DEFAULT 0,
                        hasPassenger INTEGER NOT NULL DEFAULT 0,
                        heavyTraffic INTEGER NOT NULL DEFAULT 0,
                        hasExtraLoad INTEGER NOT NULL DEFAULT 0,
                        routeType TEXT NOT NULL DEFAULT 'Ciudad',
                        stopsEstimate INTEGER NOT NULL DEFAULT 0,
                        notes TEXT NOT NULL DEFAULT '',
                        isExample INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE maintenance_reminders ADD COLUMN lastDoneDateMillis INTEGER")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE fuel_logs ADD COLUMN fuelType TEXT NOT NULL DEFAULT 'Magna'")
                db.execSQL("ALTER TABLE fuel_logs ADD COLUMN stationName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE maintenance_reminders ADD COLUMN intervalDays INTEGER")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                listOf("fuel_logs","service_logs","maintenance_reminders","issues","trips","daily_checkins","expenses","documents").forEach { table ->
                    db.execSQL("ALTER TABLE $table ADD COLUMN bikeId INTEGER NOT NULL DEFAULT 1")
                }
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN odometerAdjustmentKm REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE trips ADD COLUMN confirmedOdometerKm REAL")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bike_profile ADD COLUMN fuelFloatReliable INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE fuel_logs ADD COLUMN gaugeState TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE service_logs ADD COLUMN serviceType TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE service_logs ADD COLUMN tireFrontBeforePsi REAL")
                db.execSQL("ALTER TABLE service_logs ADD COLUMN tireFrontAfterPsi REAL")
                db.execSQL("ALTER TABLE service_logs ADD COLUMN tireRearBeforePsi REAL")
                db.execSQL("ALTER TABLE service_logs ADD COLUMN tireRearAfterPsi REAL")
            }
        }

        fun getInstance(context: Context): BikerlyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BikerlyDatabase::class.java,
                    "bikerly_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
