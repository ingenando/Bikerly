package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BikeProfile::class,
        FuelLogEntity::class,
        ServiceLogEntity::class,
        MaintenanceReminderEntity::class,
        IssueEntity::class,
        TripEntity::class,
        ExpenseEntity::class,
        DocumentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BikerlyDatabase : RoomDatabase() {
    abstract fun bikerlyDao(): BikerlyDao

    companion object {
        @Volatile
        private var INSTANCE: BikerlyDatabase? = null

        fun getInstance(context: Context): BikerlyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BikerlyDatabase::class.java,
                    "bikerly_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
