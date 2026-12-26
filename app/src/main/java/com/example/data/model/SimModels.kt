package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class BusesConfigWrapper(val buses: List<BusSpec>)

@JsonClass(generateAdapter = true)
data class BusSpec(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val price: Int,
    val unlockLevel: Int,
    val seats: Int,
    val maxSpeedKmh: Int,
    val acceleration: Float,
    val braking: Float,
    val turnRate: Float,
    val fuelTankL: Float,
    val fuelBurnPerKm: Float,
    val length: Float,
    val width: Float,
    val height: Float,
    val bodyStyle: String,
    val defaultPrimaryColor: String,
    val defaultAccentColor: String
)

@JsonClass(generateAdapter = true)
data class WorldConfigWrapper(
    val stages: List<ContinentStage>,
    val cities: List<CityDef>
)

@JsonClass(generateAdapter = true)
data class ContinentStage(
    val stageNumber: Int,
    val continent: String,
    val title: String,
    val countries: List<String>,
    val playable: Boolean,
    val summary: String,
    val mapX: Float,
    val mapY: Float
)

@JsonClass(generateAdapter = true)
data class CityDef(
    val id: String,
    val name: String,
    val shortName: String,
    val region: String,
    val description: String,
    val x: Float,
    val z: Float,
    val hasGasStation: Boolean,
    val hasWorkshop: Boolean,
    val hasBorderControl: Boolean,
    val biome: String
)

@JsonClass(generateAdapter = true)
data class MissionsConfigWrapper(val missions: List<RouteContract>)

@JsonClass(generateAdapter = true)
data class RouteContract(
    val id: String,
    val title: String,
    val originId: String,
    val destinationId: String,
    val distanceKm: Float,
    val estMinutes: Int,
    val passengers: Int,
    val reward: Int,
    val xpReward: Int,
    val difficulty: String
)

enum class GameScreen {
    MENU,
    PLAYING,
    GARAGE,
    ROUTES,
    WORLD_MAP,
    COMPANY,
    SETTINGS
}

enum class PlayerMode {
    DRIVING,
    ON_FOOT,
    IN_INTERIOR
}

enum class CameraMode(val label: String) {
    CHASE("Exterior"),
    COCKPIT("Interior"),
    TOP_DOWN("Aérea")
}

enum class WeatherType(val label: String) {
    SUNNY("Soleado"),
    RAIN("Lluvia"),
    STORM("Tormenta"),
    FOG("Niebla")
}

enum class Gear(val label: String, val ratio: Float) {
    R("R", -0.35f),
    N("N", 0.0f),
    D("D", 1.0f),
    G1("1", 0.30f),
    G2("2", 0.50f),
    G3("3", 0.72f),
    G4("4", 0.88f),
    G5("5", 1.08f)
}

enum class ControlStyle(val label: String) {
    WHEEL("Volante"),
    BUTTONS("Flechas")
}

enum class GraphicsQuality(val label: String, val drawDistance: Float, val rainCount: Int, val treeDensity: Int) {
    LOW("Baja", 170f, 80, 1),
    MEDIUM("Media", 230f, 140, 2),
    HIGH("Alta", 295f, 220, 3),
    ULTRA("Ultra Pro", 360f, 300, 4)
}

enum class InteriorTheme(val label: String, val dashHex: Long, val seatHex: Long, val trimHex: Long) {
    CLASSIC("Clásico", 0xFF2B3440, 0xFF1D4ED8, 0xFF94A3B8),
    LEATHER("Cuero Oscuro", 0xFF1F1A17, 0xFF5C3A21, 0xFFD97706),
    QUETZAL("Quetzal Vivo", 0xFF0E2A2B, 0xFF0F766E, 0xFFF5A623),
    TOURIST("Turístico Azul", 0xFF14213D, 0xFF0369A1, 0xFF38BDF8)
}

enum class InteractionKind {
    NONE,
    BOARD_BUS,
    ENTER_BUILDING,
    EXIT_BUILDING,
    REFUEL,
    REPAIR,
    BOARD_PASSENGERS,
    UNLOAD_PASSENGERS,
    BUY_COFFEE,
    ACCEPT_TICKET,
    REST_SLEEP,
    BORDER_CHECK,
    OPEN_GARAGE
}

data class InteractionPrompt(
    val kind: InteractionKind = InteractionKind.NONE,
    val label: String = "",
    val detail: String = "",
    val buildingId: String = "",
    val cost: Int = 0
)

data class ActiveMissionState(
    val contract: RouteContract,
    val originCity: CityDef,
    val destinationCity: CityDef,
    val passengersPickedUp: Boolean = false,
    val boardedCount: Int = 0,
    val elapsedSeconds: Float = 0f,
    val damageTaken: Float = 0f
)

data class SimSettings(
    val controlStyle: ControlStyle = ControlStyle.WHEEL,
    val autoGearbox: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.ULTRA,
    val masterVolume: Float = 0.7f,
    val showMinimap: Boolean = true,
    val showMirrors: Boolean = true
)

data class HudSnapshot(
    val playerMode: PlayerMode = PlayerMode.DRIVING,
    val speedKmh: Float = 0f,
    val rpmRatio: Float = 0.16f,
    val gear: Gear = Gear.D,
    val steerAngle: Float = 0f,
    val fuelRatio: Float = 1f,
    val damageRatio: Float = 0f,
    val lightsOn: Boolean = false,
    val leftSignal: Boolean = false,
    val rightSignal: Boolean = false,
    val hazardsOn: Boolean = false,
    val doorOpen: Boolean = false,
    val wipersOn: Boolean = false,
    val hornActive: Boolean = false,
    val cameraMode: CameraMode = CameraMode.CHASE,
    val timeOfDay: Float = 10.5f, // 0..24 hours
    val weather: WeatherType = WeatherType.SUNNY,
    val busX: Float = 0f,
    val busZ: Float = 16f,
    val busHeadingRad: Float = 0f,
    val playerX: Float = 4f,
    val playerZ: Float = 16f,
    val playerHeadingRad: Float = 0f,
    val nearestCityName: String = "Ciudad de Guatemala",
    val interiorName: String = "",
    val gpsTargetX: Float? = null,
    val gpsTargetZ: Float? = null,
    val gpsTargetLabel: String = "",
    val gpsDistanceM: Float = 0f,
    val prompt: InteractionPrompt = InteractionPrompt(),
    val statusBanner: String = "",
    val energyRatio: Float = 1f,
    val boardingProgress: Int = 0,
    val passengerCount: Int = 0,
    val trafficCount: Int = 0,
    val checkpointAlert: Boolean = false,
    val fps: Int = 60,
    val signalBlinkOn: Boolean = false,
    val emergencyActive: Boolean = false,
    val emergencyLabel: String = ""
)
