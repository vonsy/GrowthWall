package com.vonsy.growthwall.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ProfileEntity::class, MeasurementEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GrowthDatabase : RoomDatabase() {
    abstract fun growthDao(): GrowthDao

    companion object {
        @Volatile
        private var INSTANCE: GrowthDatabase? = null

        fun getInstance(context: Context): GrowthDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GrowthDatabase::class.java,
                    "growthwall.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
