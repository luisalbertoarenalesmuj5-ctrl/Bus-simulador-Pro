package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val companyName: String = "Transportes Quetzal S.A.",
    val driverName: String = "Carlos Mendoza",
    val credits: Int = 9500,
    val xp: Int = 0,
    val level: Int = 1,
    val totalKm: Float = 0f,
    val totalPassengers: Int = 0,
    val routesCompleted: Int = 0,
    val activeBusId: String = "chicken_quetzal",
    val reputation: Float = 4.8f
)

@Entity(tableName = "owned_buses")
data class OwnedBusEntity(
    @PrimaryKey val busId: String,
    val primaryColorHex: String,
    val accentColorHex: String,
    val interiorTheme: String = "CLASSIC",
    val engineLevel: Int = 1,
    val brakeLevel: Int = 1,
    val fuelRatio: Float = 0.92f,
    val damageRatio: Float = 0f
)

@Entity(tableName = "hired_drivers")
data class HiredDriverEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val assignedBusId: String,
    val skillLevel: Int,
    val salaryPerTrip: Int,
    val tripsCompleted: Int = 0,
    val totalEarned: Int = 0
)

@Entity(tableName = "completed_routes")
data class CompletedRouteEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val missionId: String,
    val title: String,
    val reward: Int,
    val passengers: Int,
    val completedAtMs: Long = System.currentTimeMillis()
)
