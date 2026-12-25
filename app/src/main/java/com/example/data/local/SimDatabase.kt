package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlayerProfileEntity::class,
        OwnedBusEntity::class,
        HiredDriverEntity::class,
        CompletedRouteEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SimDatabase : RoomDatabase() {
    abstract fun simDao(): SimDao

    companion object {
        @Volatile
        private var instance: SimDatabase? = null

        fun getInstance(context: Context): SimDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SimDatabase::class.java,
                    "bus_sim_world.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
