package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SimDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM owned_buses")
    fun observeOwnedBuses(): Flow<List<OwnedBusEntity>>

    @Query("SELECT * FROM owned_buses WHERE busId = :busId")
    suspend fun getOwnedBus(busId: String): OwnedBusEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOwnedBus(bus: OwnedBusEntity)

    @Query("SELECT * FROM hired_drivers ORDER BY id ASC")
    fun observeDrivers(): Flow<List<HiredDriverEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDriver(driver: HiredDriverEntity)

    @Update
    suspend fun updateDriver(driver: HiredDriverEntity)

    @Query("SELECT * FROM completed_routes ORDER BY completedAtMs DESC LIMIT 20")
    fun observeCompletedRoutes(): Flow<List<CompletedRouteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletedRoute(route: CompletedRouteEntity)
}
