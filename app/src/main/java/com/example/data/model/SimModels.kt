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
    COCKPIT("Conductor"),
    PASSENGER("Pasajero"),
    CINEMATIC("Cinemática"),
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

data class GtLiveryPreset(
    val id: String,
    val name: String,
    val shortName: String,
    val monogram: String,
    val route: String,
    val slogan: String,
    val visorText: String,
    val ledText: String,
    val rearText: String,
    val plateText: String,
    val primaryHex: String,
    val accentHex: String,
    val stripeHex: String,
    val ledColorHex: String,
    val glowR: Float,
    val glowG: Float,
    val glowB: Float,
    val usesRealAssets: Boolean = false
)

val GUATEMALAN_LIVERIES: List<GtLiveryPreset> = listOf(
    GtLiveryPreset(
        id = "raymundo",
        name = "Transportes Raymundo",
        shortName = "Raymundo",
        monogram = "TR",
        route = "Occidente • Quiché",
        slogan = "LA INSPIRACIÓN DA ENVIDIA",
        visorText = "MUÑECA",
        ledText = "GUATE",
        rearText = "DIOS ES MI SALVACIÓN",
        plateText = "P 123 ABC",
        primaryHex = "#F4EDD0",
        accentHex = "#C8102E",
        stripeHex = "#D4A017",
        ledColorHex = "#22FF7A",
        glowR = 1.0f, glowG = 0.22f, glowB = 0.16f,
        usesRealAssets = true
    ),
    GtLiveryPreset(
        id = "rebuli",
        name = "Transportes Rebuli",
        shortName = "Rebuli",
        monogram = "RB",
        route = "Atitlán • Panajachel",
        slogan = "CLÁSICO DE ATITLÁN",
        visorText = "EL CONSENTIDO",
        ledText = "PANAJACHEL",
        rearText = "DIOS ES MI GUÍA",
        plateText = "C 418 BTR",
        primaryHex = "#1D4ED8",
        accentHex = "#FACC15",
        stripeHex = "#10B981",
        ledColorHex = "#FFE047",
        glowR = 0.16f, glowG = 0.62f, glowB = 1.0f
    ),
    GtLiveryPreset(
        id = "esmeralda",
        name = "Transportes Esmeralda",
        shortName = "Esmeralda",
        monogram = "TE",
        route = "Costa Sur • Coatepeque",
        slogan = "EXPRESO COSTA SUR",
        visorText = "REY DEL CAMINO",
        ledText = "COATEPEQUE",
        rearText = "FE, ESPERANZA Y CARIDAD",
        plateText = "C 782 ESM",
        primaryHex = "#047857",
        accentHex = "#FDE047",
        stripeHex = "#FFFFFF",
        ledColorHex = "#34FF9C",
        glowR = 0.08f, glowG = 0.94f, glowB = 0.52f
    ),
    GtLiveryPreset(
        id = "orientales",
        name = "Rutas Orientales",
        shortName = "Orientales",
        monogram = "RO",
        route = "Oriente • Chiquimula",
        slogan = "ORGULLO DE ORIENTE",
        visorText = "SIN MIEDO",
        ledText = "CHIQUIMULA",
        rearText = "JESÚS GUÍA MI CAMINO",
        plateText = "C 205 ORI",
        primaryHex = "#B91C1C",
        accentHex = "#1E3A8A",
        stripeHex = "#F59E0B",
        ledColorHex = "#FFAE2B",
        glowR = 1.0f, glowG = 0.18f, glowB = 0.22f
    ),
    GtLiveryPreset(
        id = "litegua",
        name = "Litegua Atlántico",
        shortName = "Litegua",
        monogram = "LG",
        route = "Izabal • Pto. Barrios",
        slogan = "RUTA AL ATLÁNTICO",
        visorText = "ATLÁNTICO PRO",
        ledText = "PTO. BARRIOS",
        rearText = "DIOS BENDIGA ESTE BUS",
        plateText = "C 901 LTG",
        primaryHex = "#0369A1",
        accentHex = "#E0F2FE",
        stripeHex = "#06B6D4",
        ledColorHex = "#38F2FF",
        glowR = 0.12f, glowG = 0.88f, glowB = 1.0f
    ),
    GtLiveryPreset(
        id = "xelaju",
        name = "Xelajú Express",
        shortName = "Xelajú",
        monogram = "XE",
        route = "Altiplano • Xela",
        slogan = "TIERRA DE QUETZALES",
        visorText = "XELA EXPRESS",
        ledText = "XELAJÚ",
        rearText = "NACIDO PARA TRIUNFAR",
        plateText = "C 534 XEL",
        primaryHex = "#EA580C",
        accentHex = "#7F1D1D",
        stripeHex = "#FBBF24",
        ledColorHex = "#FFCF33",
        glowR = 1.0f, glowG = 0.48f, glowB = 0.08f
    ),
    GtLiveryPreset(
        id = "fuente_norte",
        name = "Fuente del Norte",
        shortName = "Fuente Norte",
        monogram = "FN",
        route = "Petén • Flores",
        slogan = "CLASE ORO GRAN LUJO",
        visorText = "CLASE ORO",
        ledText = "PETÉN FLORES",
        rearText = "EL SEÑOR ES MI PASTOR",
        plateText = "C 612 FDN",
        primaryHex = "#0F172A",
        accentHex = "#D97706",
        stripeHex = "#38BDF8",
        ledColorHex = "#FFCA28",
        glowR = 0.98f, glowG = 0.68f, glowB = 0.12f
    ),
    GtLiveryPreset(
        id = "marquensita",
        name = "Transportes Marquensita",
        shortName = "Marquensita",
        monogram = "MQ",
        route = "San Marcos • Xela",
        slogan = "PASIÓN SOBRE RUEDAS",
        visorText = "MI PRINCESA",
        ledText = "SAN MARCOS",
        rearText = "A DIOS GRACIAS",
        plateText = "C 319 MQT",
        primaryHex = "#7E22CE",
        accentHex = "#FACC15",
        stripeHex = "#F472B6",
        ledColorHex = "#FF66C4",
        glowR = 0.84f, glowG = 0.24f, glowB = 1.0f
    ),
    GtLiveryPreset(
        id = "sinaloa",
        name = "Transportes Sinaloa",
        shortName = "Sinaloa",
        monogram = "TS",
        route = "Interamericana • S.M.",
        slogan = "LEYENDA DEL ALTIPLANO",
        visorText = "EL AVENTURERO",
        ledText = "INTERAMERICANA",
        rearText = "PROHIBIDO ENAMORARSE",
        plateText = "C 845 SIN",
        primaryHex = "#DC2626",
        accentHex = "#FFFFFF",
        stripeHex = "#FBBF24",
        ledColorHex = "#FFEA47",
        glowR = 1.0f, glowG = 0.18f, glowB = 0.18f
    ),
    GtLiveryPreset(
        id = "monja_blanca",
        name = "Monja Blanca",
        shortName = "Monja Blanca",
        monogram = "MB",
        route = "Alta Verapaz • Cobán",
        slogan = "EXPRESO VERAPAZ",
        visorText = "ORGULLO CHAPÍN",
        ledText = "COBÁN",
        rearText = "DIOS BENDIGA LA RUTA",
        plateText = "C 107 TMB",
        primaryHex = "#F8FAFC",
        accentHex = "#15803D",
        stripeHex = "#0EA5E9",
        ledColorHex = "#34FF9C",
        glowR = 0.12f, glowG = 0.88f, glowB = 0.44f
    ),
    GtLiveryPreset(
        id = "quichelense",
        name = "Veloz Quichelense",
        shortName = "Quichelense",
        monogram = "VQ",
        route = "Quiché • Sta. Cruz",
        slogan = "LA VELOZ DE QUICHÉ",
        visorText = "MARILYN",
        ledText = "STA. CRUZ",
        rearText = "CON FE EN DIOS",
        plateText = "C 492 VQC",
        primaryHex = "#0E7490",
        accentHex = "#F97316",
        stripeHex = "#FEF08A",
        ledColorHex = "#38F2FF",
        glowR = 0.08f, glowG = 0.86f, glowB = 0.96f
    ),
    GtLiveryPreset(
        id = "rapidos_sur",
        name = "Rápidos del Sur",
        shortName = "Rápidos Sur",
        monogram = "RS",
        route = "Costa Sur • Frontera",
        slogan = "EXPRESO DEL SUR",
        visorText = "EL CONSENTIDO",
        ledText = "FRONTERA",
        rearText = "DIOS ES MI FUERZA",
        plateText = "C 731 RDS",
        primaryHex = "#0284C7",
        accentHex = "#EF4444",
        stripeHex = "#FDE047",
        ledColorHex = "#FFE047",
        glowR = 0.18f, glowG = 0.72f, glowB = 1.0f
    )
)

fun findGtLivery(id: String): GtLiveryPreset =
    GUATEMALAN_LIVERIES.firstOrNull { it.id == id } ?: GUATEMALAN_LIVERIES.first()

data class SimSettings(
    val controlStyle: ControlStyle = ControlStyle.WHEEL,
    val autoGearbox: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.ULTRA,
    val masterVolume: Float = 0.7f,
    val showMinimap: Boolean = true,
    val showMirrors: Boolean = true,
    val gtLiveryId: String = "raymundo",
    val gtRackEnabled: Boolean = true,
    val gtExhaustEnabled: Boolean = true,
    val gtBullbarEnabled: Boolean = true,
    val gtNeonEnabled: Boolean = true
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
    val emergencyLabel: String = "",
    val hasAyudante: Boolean = true,
    val inBusAisle: Boolean = false,
    val uncollectedFares: Int = 0,
    val faresCollected: Int = 0,
    val fareEarnedQ: Int = 0,
    val ayudanteCallout: String = "",
    val challengeTitle: String = "",
    val challengeLimitKmh: Int = 0,
    val challengeTimeLeftSec: Float = 0f,
    val challengeStars: Int = 3,
    val challengeViolations: Int = 0,
    val hoodOpen: Boolean = false,
    val jakeBrakeOn: Boolean = false,
    val engineTempC: Int = 88,
    val turboBoostBar: Float = 0f
)
