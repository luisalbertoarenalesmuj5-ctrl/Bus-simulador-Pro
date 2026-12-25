package com.example.engine.world

import com.example.data.model.CityDef
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class RoadSeg(
    val x1: Float, val z1: Float,
    val x2: Float, val z2: Float,
    val width: Float = 12f,
    val isCobble: Boolean = false
)

data class BuildingObj(
    val id: String,
    val x: Float, val z: Float,
    val w: Float, val h: Float, val d: Float,
    val r: Float, val g: Float, val b: Float,
    val roofR: Float, val roofG: Float, val roofB: Float,
    val style: BuildingStyle,
    val explorable: Boolean = false,
    val displayName: String = "",
    val doorOffsetX: Float = 0f,
    val doorOffsetZ: Float = 0f,
    val interiorType: InteriorType = InteriorType.CAFE
)

enum class BuildingStyle {
    MODERN_TOWER,
    COLONIAL_HOUSE,
    TERMINAL,
    GAS_STATION,
    WORKSHOP,
    BORDER_BOOTH,
    MILITARY_POST,
    MARKET,
    SCHOOL
}

enum class InteriorType(val label: String) {
    TERMINAL_OFFICE("Taquilla Terminal Central"),
    CAFE("Café & Comedor Chapín"),
    MARKET("Mercado Artesanal"),
    COLONIAL_HOUSE("Casa Colonial Antigua"),
    WORKSHOP_BAY("Oficina del Taller"),
    CUSTOMS_OFFICE("Oficina de Aduana"),
    DEPOT_OFFICE("Oficina Base de Flota")
}

data class ServiceZone(
    val x: Float, val z: Float, val radius: Float,
    val kind: ServiceKind,
    val cityName: String
)

enum class ServiceKind {
    GAS,
    WORKSHOP,
    BORDER_GATE,
    GARAGE_DEPOT
}

data class TreeObj(val x: Float, val z: Float, val scale: Float, val type: TreeType)
enum class TreeType { BROADLEAF, PINE, PALM }

data class LampObj(val x: Float, val z: Float, val rotYDeg: Float = 0f)
data class SignObj(val x: Float, val z: Float, val rotYDeg: Float, val kind: SignKind)
enum class SignKind { CITY_SIGN, SPEED_LIMIT, CHECKPOINT, STOP }

data class VolcanoObj(val x: Float, val z: Float, val radius: Float, val height: Float, val activeGlow: Boolean)
data class BoxCollider(val cx: Float, val cz: Float, val hw: Float, val hd: Float)
data class BusShelterObj(val x: Float, val z: Float, val rotYDeg: Float, val label: String)
data class DepotBayObj(val bayNumber: Int, val busId: String, val x: Float, val z: Float, val rotYDeg: Float)

data class WaypointNode(val x: Float, val z: Float)

class GuatemalaWorld(val cities: List<CityDef>) {
    val roads = mutableListOf<RoadSeg>()
    val buildings = mutableListOf<BuildingObj>()
    val serviceZones = mutableListOf<ServiceZone>()
    val trees = mutableListOf<TreeObj>()
    val lamps = mutableListOf<LampObj>()
    val signs = mutableListOf<SignObj>()
    val volcanoes = mutableListOf<VolcanoObj>()
    val busShelters = mutableListOf<BusShelterObj>()
    val depotBays = mutableListOf<DepotBayObj>()
    val colliders = mutableListOf<BoxCollider>()
    val trafficLoops = mutableListOf<List<WaypointNode>>()

    // Base Central de Buses yard bounds (north of east boulevard z=0)
    val depotMinX = 84f
    val depotMaxX = 176f
    val depotMinZ = -78f
    val depotMaxZ = -7f

    // Scenic Lake Atitlán bounds
    val lakeX = -430f
    val lakeZ = 120f
    val lakeW = 190f
    val lakeD = 240f

    init {
        buildRoads()
        buildVolcanoes()
        buildGuatemalaCity()
        buildBusDepot()
        buildAntigua()
        buildPanajachel()
        buildEscuintla()
        buildBorderPedroAlvarado()
        buildQuetzaltenango()
        buildCoban()
        buildHuehuetenango()
        buildChiquimula()
        buildRetalhuleu()
        buildBusShelters()
        buildHighwayProps()
        buildTrafficLoops()
    }

    private fun buildRoads() {
        // Capital hub grid
        roads += RoadSeg(-60f, 0f, 60f, 0f, 14f)
        roads += RoadSeg(0f, -60f, 0f, 60f, 14f)

        // Capital (0,0) -> Antigua (-180,-40)
        roads += RoadSeg(-60f, 0f, -120f, -20f, 12f)
        roads += RoadSeg(-120f, -20f, -180f, -40f, 12f)
        // Antigua cobblestone avenue
        roads += RoadSeg(-225f, -40f, -145f, -40f, 12f, isCobble = true)
        roads += RoadSeg(-180f, -85f, -180f, 10f, 10f, isCobble = true)

        // Antigua (-180,-40) -> Panajachel / Atitlán (-360,120)
        roads += RoadSeg(-180f, 10f, -250f, 55f, 11f)
        roads += RoadSeg(-250f, 55f, -310f, 80f, 11f)
        roads += RoadSeg(-310f, 80f, -360f, 120f, 11f)
        roads += RoadSeg(-360f, 85f, -360f, 165f, 11f)

        // Panajachel (-360,120) -> Quetzaltenango (-220,280)
        roads += RoadSeg(-360f, 165f, -320f, 235f, 11f)
        roads += RoadSeg(-320f, 235f, -220f, 280f, 11f)
        roads += RoadSeg(-270f, 280f, -170f, 280f, 12f)

        // Quetzaltenango (-220,280) -> Escuintla (20,240)
        roads += RoadSeg(-170f, 280f, -80f, 260f, 11f)
        roads += RoadSeg(-80f, 260f, 20f, 240f, 11f)

        // Capital (0,0) -> Escuintla (20,240) — Autopista Palín-Escuintla
        roads += RoadSeg(0f, 60f, 10f, 150f, 14f)
        roads += RoadSeg(10f, 150f, 20f, 240f, 14f)
        roads += RoadSeg(-35f, 240f, 75f, 240f, 12f)

        // Escuintla (20,240) -> Frontera Pedro de Alvarado (210,310)
        roads += RoadSeg(75f, 240f, 145f, 275f, 12f)
        roads += RoadSeg(145f, 275f, 210f, 310f, 12f)
        roads += RoadSeg(210f, 310f, 275f, 310f, 12f)

        // Capital (60,0) -> Base Central de Buses (130,0) -> Chiquimula (380,-40)
        roads += RoadSeg(60f, 0f, 190f, 0f, 14f)
        roads += RoadSeg(190f, 0f, 285f, -18f, 12f)
        roads += RoadSeg(285f, -18f, 380f, -40f, 12f)
        roads += RoadSeg(340f, -40f, 430f, -40f, 12f)
        roads += RoadSeg(380f, -90f, 380f, 12f, 11f)

        // Chiquimula (380,12) -> Frontera Pedro de Alvarado (275,310) — Corredor Oriental
        roads += RoadSeg(380f, 12f, 365f, 140f, 12f)
        roads += RoadSeg(365f, 140f, 325f, 240f, 12f)
        roads += RoadSeg(325f, 240f, 275f, 310f, 12f)

        // Capital (0,-60) -> Cobán (110,-260) — Autopista al Norte / Verapaces
        roads += RoadSeg(0f, -60f, 30f, -140f, 13f)
        roads += RoadSeg(30f, -140f, 75f, -205f, 13f)
        roads += RoadSeg(75f, -205f, 110f, -260f, 12f)
        roads += RoadSeg(55f, -260f, 170f, -260f, 12f)
        roads += RoadSeg(110f, -310f, 110f, -215f, 11f)

        // Cobán (55,-260) -> Huehuetenango (-360,-220) — Franja Transversal del Norte
        roads += RoadSeg(55f, -260f, -70f, -255f, 12f)
        roads += RoadSeg(-70f, -255f, -220f, -240f, 12f)
        roads += RoadSeg(-220f, -240f, -360f, -220f, 12f)
        roads += RoadSeg(-415f, -220f, -310f, -220f, 12f)
        roads += RoadSeg(-360f, -270f, -360f, -170f, 11f)

        // Huehuetenango (-360,-170) -> Antigua (-180,-85) — Interamericana Occidente
        roads += RoadSeg(-360f, -170f, -300f, -120f, 12f)
        roads += RoadSeg(-300f, -120f, -225f, -80f, 12f)
        roads += RoadSeg(-225f, -80f, -180f, -85f, 11f)

        // Xela (-220,280) -> Retalhuleu (-320,440) — Bajada Costa Sur
        roads += RoadSeg(-220f, 280f, -265f, 355f, 12f)
        roads += RoadSeg(-265f, 355f, -320f, 440f, 12f)
        roads += RoadSeg(-380f, 440f, -260f, 440f, 12f)
        roads += RoadSeg(-320f, 390f, -320f, 485f, 11f)

        // Retalhuleu (-260,440) -> Escuintla (20,240) — Autopista del Pacífico
        roads += RoadSeg(-260f, 440f, -135f, 420f, 13f)
        roads += RoadSeg(-135f, 420f, -15f, 365f, 13f)
        roads += RoadSeg(-15f, 365f, 20f, 240f, 13f)

        // Bypass Sur-Oriente: (-15,365) -> Frontera (275,310)
        roads += RoadSeg(-15f, 365f, 125f, 405f, 12f)
        roads += RoadSeg(125f, 405f, 235f, 365f, 12f)
        roads += RoadSeg(235f, 365f, 275f, 310f, 12f)
    }

    private fun buildVolcanoes() {
        // Iconic Guatemala volcano silhouettes framing the expanded valley
        volcanoes += VolcanoObj(-170f, -430f, 130f, 124f, false) // Volcán de Agua
        volcanoes += VolcanoObj(-510f, -190f, 115f, 112f, true)  // Volcán de Fuego (subtle summit glow at night!)
        volcanoes += VolcanoObj(200f, 140f, 95f, 84f, true)     // Volcán Pacaya
        volcanoes += VolcanoObj(-650f, 80f, 135f, 126f, false)  // San Pedro
        volcanoes += VolcanoObj(-620f, 290f, 125f, 114f, false) // Atitlán
        volcanoes += VolcanoObj(-110f, 620f, 145f, 118f, false) // Santa María
        volcanoes += VolcanoObj(560f, 240f, 130f, 108f, false)  // Volcán Tacaná / Oriente
        volcanoes += VolcanoObj(340f, -350f, 135f, 102f, false) // Sierra de las Minas
    }

    private fun addBuilding(b: BuildingObj) {
        buildings += b
        colliders += BoxCollider(b.x, b.z, b.w * 0.5f + 0.4f, b.d * 0.5f + 0.4f)
    }

    private fun buildGuatemalaCity() {
        // Terminal Central (with explorable ticket office!)
        addBuilding(
            BuildingObj(
                id = "gt_terminal", x = 22f, z = -22f, w = 22f, h = 7.5f, d = 14f,
                r = 0.86f, g = 0.90f, b = 0.94f, roofR = 0.09f, roofG = 0.52f, roofB = 0.50f,
                style = BuildingStyle.TERMINAL, explorable = true,
                displayName = "Terminal Central GT", doorOffsetX = -6f, doorOffsetZ = 7.6f,
                interiorType = InteriorType.TERMINAL_OFFICE
            )
        )
        // Modern Zone 10 Skyline
        addBuilding(BuildingObj("gt_t1", -28f, -28f, 16f, 34f, 16f, 0.72f, 0.80f, 0.88f, 0.25f, 0.34f, 0.42f, BuildingStyle.MODERN_TOWER))
        addBuilding(BuildingObj("gt_t2", -48f, -26f, 14f, 26f, 14f, 0.80f, 0.84f, 0.88f, 0.28f, 0.36f, 0.45f, BuildingStyle.MODERN_TOWER))
        addBuilding(BuildingObj("gt_t3", 46f, -28f, 14f, 29f, 14f, 0.78f, 0.86f, 0.92f, 0.16f, 0.24f, 0.32f, BuildingStyle.MODERN_TOWER))
        addBuilding(BuildingObj("gt_t4", 28f, 28f, 16f, 22f, 15f, 0.86f, 0.84f, 0.80f, 0.30f, 0.34f, 0.38f, BuildingStyle.MODERN_TOWER))

        // Explorable Café / Comedor
        addBuilding(
            BuildingObj(
                id = "gt_cafe", x = -22f, z = 24f, w = 12f, h = 5.5f, d = 10f,
                r = 0.94f, g = 0.78f, b = 0.54f, roofR = 0.68f, roofG = 0.28f, roofB = 0.18f,
                style = BuildingStyle.MARKET, explorable = true,
                displayName = "Café & Comedor Chapín", doorOffsetX = 0f, doorOffsetZ = -5.6f,
                interiorType = InteriorType.CAFE
            )
        )
        // Gas Station
        addBuilding(
            BuildingObj(
                id = "gt_gas", x = 22f, z = 44f, w = 12f, h = 5.0f, d = 9f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION, displayName = "Gasolinera Reforma"
            )
        )
        serviceZones += ServiceZone(14f, 44f, 8.5f, ServiceKind.GAS, "Ciudad de Guatemala")

        // Workshop / Taller
        addBuilding(
            BuildingObj(
                id = "gt_workshop", x = -24f, z = 46f, w = 15f, h = 6.2f, d = 12f,
                r = 0.52f, g = 0.58f, b = 0.66f, roofR = 0.12f, roofG = 0.48f, roofB = 0.62f,
                style = BuildingStyle.WORKSHOP, explorable = true,
                displayName = "Taller Mecánico Central", doorOffsetX = 7.8f, doorOffsetZ = 0f,
                interiorType = InteriorType.WORKSHOP_BAY
            )
        )
        serviceZones += ServiceZone(-13f, 46f, 8.5f, ServiceKind.WORKSHOP, "Ciudad de Guatemala")

        signs += SignObj(11f, 8f, 0f, SignKind.CITY_SIGN)
        signs += SignObj(-11f, -10f, 90f, SignKind.SPEED_LIMIT)
        lamps += LampObj(9f, -14f); lamps += LampObj(-9f, 14f)
        lamps += LampObj(9f, 34f); lamps += LampObj(-9f, -34f)
    }

    private fun buildBusDepot() {
        // Base Central de Buses — Cochera Principal with 7 covered fleet parking bays
        val bayIds = listOf(
            "urbano_gt42",
            "chicken_quetzal",
            "microbus_atitlan",
            "escolar_amarillo",
            "turistico_colonial",
            "pullman_intercity",
            "world_liner_vip"
        )
        val bayStartX = 94f
        val bayStep = 12f
        bayIds.forEachIndexed { idx, busId ->
            depotBays += DepotBayObj(
                bayNumber = idx + 1,
                busId = busId,
                x = bayStartX + idx * bayStep,
                z = -58f,
                rotYDeg = 0f // facing south (+Z) toward exit boulevard
            )
        }

        // Private depot fuel island (West)
        addBuilding(
            BuildingObj(
                id = "base_gas", x = 96f, z = -22f, w = 10f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION, displayName = "Diésel Base Central"
            )
        )
        serviceZones += ServiceZone(104f, -22f, 8.2f, ServiceKind.GAS, "Base Central de Buses")

        // Explorable Depot Office & Fleet Control (East)
        addBuilding(
            BuildingObj(
                id = "base_office", x = 164f, z = -22f, w = 12f, h = 6.0f, d = 10f,
                r = 0.84f, g = 0.90f, b = 0.94f, roofR = 0.08f, roofG = 0.54f, roofB = 0.52f,
                style = BuildingStyle.TERMINAL, explorable = true,
                displayName = "Oficina Base de Flota", doorOffsetX = -6.5f, doorOffsetZ = 0f,
                interiorType = InteriorType.DEPOT_OFFICE
            )
        )
        // Depot Workshop & Wash Bay (East-North)
        addBuilding(
            BuildingObj(
                id = "base_workshop", x = 164f, z = -38f, w = 12f, h = 5.8f, d = 10f,
                r = 0.48f, g = 0.56f, b = 0.64f, roofR = 0.10f, roofG = 0.46f, roofB = 0.62f,
                style = BuildingStyle.WORKSHOP, displayName = "Taller Base Central"
            )
        )
        serviceZones += ServiceZone(153f, -38f, 8.2f, ServiceKind.WORKSHOP, "Base Central de Buses")

        // Open Garage / Fleet management zone in center courtyard
        serviceZones += ServiceZone(130f, -26f, 9.0f, ServiceKind.GARAGE_DEPOT, "Base Central de Buses")

        // Perimeter wall colliders leaving a wide 32m entrance gate (x = 114..146, z = -9)
        colliders += BoxCollider(84f, -43.5f, 1.0f, 35.5f)   // West wall
        colliders += BoxCollider(176f, -43.5f, 1.0f, 35.5f)  // East wall
        colliders += BoxCollider(130f, -78f, 47f, 1.2f)      // North back wall
        colliders += BoxCollider(99f, -9f, 15f, 1.0f)        // Front-left fence
        colliders += BoxCollider(161f, -9f, 15f, 1.0f)       // Front-right fence

        signs += SignObj(113f, -6.5f, 0f, SignKind.CITY_SIGN)
        signs += SignObj(147f, -6.5f, 0f, SignKind.SPEED_LIMIT)
        lamps += LampObj(112f, -12f); lamps += LampObj(148f, -12f)
        lamps += LampObj(112f, -38f); lamps += LampObj(148f, -38f)
    }

    private fun buildAntigua() {
        // Colonial pastel houses around Antigua's cobblestone avenue
        addBuilding(
            BuildingObj(
                id = "ant_house1", x = -164f, z = -56f, w = 14f, h = 5.6f, d = 11f,
                r = 0.94f, g = 0.72f, b = 0.34f, roofR = 0.64f, roofG = 0.28f, roofB = 0.18f,
                style = BuildingStyle.COLONIAL_HOUSE, explorable = true,
                displayName = "Casa Colonial Santa Clara", doorOffsetX = 0f, doorOffsetZ = 6.2f,
                interiorType = InteriorType.COLONIAL_HOUSE
            )
        )
        addBuilding(
            BuildingObj(
                id = "ant_market", x = -198f, z = -56f, w = 18f, h = 5.8f, d = 12f,
                r = 0.92f, g = 0.46f, b = 0.38f, roofR = 0.58f, roofG = 0.25f, roofB = 0.16f,
                style = BuildingStyle.MARKET, explorable = true,
                displayName = "Mercado de Artesanías", doorOffsetX = 0f, doorOffsetZ = 6.5f,
                interiorType = InteriorType.MARKET
            )
        )
        addBuilding(
            BuildingObj(
                id = "ant_house2", x = -164f, z = -22f, w = 14f, h = 5.4f, d = 10f,
                r = 0.95f, g = 0.88f, b = 0.72f, roofR = 0.66f, roofG = 0.30f, roofB = 0.18f,
                style = BuildingStyle.COLONIAL_HOUSE
            )
        )
        addBuilding(
            BuildingObj(
                id = "ant_house3", x = -202f, z = -22f, w = 14f, h = 5.6f, d = 11f,
                r = 0.86f, g = 0.42f, b = 0.40f, roofR = 0.56f, roofG = 0.24f, roofB = 0.16f,
                style = BuildingStyle.COLONIAL_HOUSE
            )
        )
        addBuilding(
            BuildingObj(
                id = "ant_gas", x = -222f, z = -20f, w = 11f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.90f, b = 0.86f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION, displayName = "Estación Antigua"
            )
        )
        serviceZones += ServiceZone(-214f, -30f, 8.5f, ServiceKind.GAS, "Antigua Guatemala")
        signs += SignObj(-145f, -32f, -90f, SignKind.CITY_SIGN)
        lamps += LampObj(-166f, -47f); lamps += LampObj(-194f, -33f)
    }

    private fun buildPanajachel() {
        addBuilding(
            BuildingObj(
                id = "pan_cafe", x = -342f, z = 116f, w = 13f, h = 5.2f, d = 10f,
                r = 0.90f, g = 0.86f, b = 0.72f, roofR = 0.58f, roofG = 0.30f, roofB = 0.18f,
                style = BuildingStyle.MARKET, explorable = true,
                displayName = "Comedor Vista al Lago", doorOffsetX = -7f, doorOffsetZ = 0f,
                interiorType = InteriorType.CAFE
            )
        )
        addBuilding(
            BuildingObj(
                id = "pan_terminal", x = -342f, z = 142f, w = 16f, h = 6.2f, d = 12f,
                r = 0.84f, g = 0.90f, b = 0.92f, roofR = 0.06f, roofG = 0.45f, roofB = 0.56f,
                style = BuildingStyle.TERMINAL, displayName = "Muelle & Terminal Pana"
            )
        )
        addBuilding(
            BuildingObj(
                id = "pan_gas", x = -342f, z = 95f, w = 10f, h = 4.6f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(-352f, 95f, 8.5f, ServiceKind.GAS, "Panajachel")
        signs += SignObj(-332f, 108f, 180f, SignKind.CITY_SIGN)
        lamps += LampObj(-368f, 108f); lamps += LampObj(-368f, 148f)
    }

    private fun buildEscuintla() {
        addBuilding(
            BuildingObj(
                id = "esc_terminal", x = 44f, z = 222f, w = 18f, h = 6.5f, d = 12f,
                r = 0.90f, g = 0.88f, b = 0.82f, roofR = 0.14f, roofG = 0.46f, roofB = 0.34f,
                style = BuildingStyle.TERMINAL, displayName = "Terminal Escuintla"
            )
        )
        addBuilding(
            BuildingObj(
                id = "esc_gas", x = -8f, z = 220f, w = 12f, h = 5f, d = 9f,
                r = 0.94f, g = 0.94f, b = 0.94f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(-8f, 232f, 8.5f, ServiceKind.GAS, "Escuintla")
        addBuilding(
            BuildingObj(
                id = "esc_work", x = 44f, z = 262f, w = 14f, h = 6f, d = 12f,
                r = 0.56f, g = 0.60f, b = 0.64f, roofR = 0.18f, roofG = 0.46f, roofB = 0.64f,
                style = BuildingStyle.WORKSHOP
            )
        )
        serviceZones += ServiceZone(32f, 260f, 8.5f, ServiceKind.WORKSHOP, "Escuintla")
        addBuilding(
            BuildingObj(
                id = "esc_market", x = -12f, z = 260f, w = 14f, h = 5.4f, d = 10f,
                r = 0.96f, g = 0.70f, b = 0.42f, roofR = 0.62f, roofG = 0.28f, roofB = 0.18f,
                style = BuildingStyle.MARKET, explorable = true,
                displayName = "Tienda Autopista Sur", doorOffsetX = 0f, doorOffsetZ = -5.6f,
                interiorType = InteriorType.MARKET
            )
        )
        signs += SignObj(12f, 224f, 0f, SignKind.CITY_SIGN)
        signs += SignObj(28f, 210f, 0f, SignKind.CHECKPOINT)
        lamps += LampObj(12f, 175f); lamps += LampObj(28f, 252f)
    }

    private fun buildBorderPedroAlvarado() {
        // Aduana booth + security / fictional military post
        addBuilding(
            BuildingObj(
                id = "border_office", x = 228f, z = 290f, w = 18f, h = 6.0f, d = 11f,
                r = 0.86f, g = 0.88f, b = 0.90f, roofR = 0.14f, roofG = 0.30f, roofB = 0.48f,
                style = BuildingStyle.BORDER_BOOTH, explorable = true,
                displayName = "Aduana Pedro de Alvarado", doorOffsetX = 0f, doorOffsetZ = 6.2f,
                interiorType = InteriorType.CUSTOMS_OFFICE
            )
        )
        addBuilding(
            BuildingObj(
                id = "border_military", x = 228f, z = 332f, w = 14f, h = 5.2f, d = 10f,
                r = 0.36f, g = 0.42f, b = 0.32f, roofR = 0.24f, roofG = 0.30f, roofB = 0.22f,
                style = BuildingStyle.MILITARY_POST, displayName = "Puesto Seguridad (Ficticio)"
            )
        )
        addBuilding(
            BuildingObj(
                id = "border_gas", x = 192f, z = 290f, w = 11f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(192f, 302f, 8.5f, ServiceKind.GAS, "Aduana Sur")
        serviceZones += ServiceZone(218f, 310f, 9.5f, ServiceKind.BORDER_GATE, "Frontera Pedro de Alvarado")
        signs += SignObj(188f, 318f, 90f, SignKind.CHECKPOINT)
        signs += SignObj(250f, 318f, 90f, SignKind.STOP)
        lamps += LampObj(210f, 302f); lamps += LampObj(242f, 302f)
    }

    private fun buildQuetzaltenango() {
        addBuilding(
            BuildingObj(
                id = "xela_terminal", x = -220f, z = 258f, w = 18f, h = 6.8f, d = 12f,
                r = 0.86f, g = 0.88f, b = 0.90f, roofR = 0.16f, roofG = 0.38f, roofB = 0.58f,
                style = BuildingStyle.TERMINAL, explorable = true,
                displayName = "Terminal de Occidente", doorOffsetX = 0f, doorOffsetZ = 6.6f,
                interiorType = InteriorType.TERMINAL_OFFICE
            )
        )
        addBuilding(
            BuildingObj(
                id = "xela_school", x = -246f, z = 300f, w = 16f, h = 6.0f, d = 11f,
                r = 0.95f, g = 0.82f, b = 0.42f, roofR = 0.58f, roofG = 0.28f, roofB = 0.16f,
                style = BuildingStyle.SCHOOL, displayName = "Escuela Altense"
            )
        )
        addBuilding(
            BuildingObj(
                id = "xela_work", x = -194f, z = 302f, w = 14f, h = 6.0f, d = 12f,
                r = 0.52f, g = 0.58f, b = 0.64f, roofR = 0.18f, roofG = 0.48f, roofB = 0.56f,
                style = BuildingStyle.WORKSHOP
            )
        )
        serviceZones += ServiceZone(-194f, 290f, 8.5f, ServiceKind.WORKSHOP, "Quetzaltenango")
        addBuilding(
            BuildingObj(
                id = "xela_gas", x = -256f, z = 262f, w = 11f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(-256f, 272f, 8.5f, ServiceKind.GAS, "Quetzaltenango")
        signs += SignObj(-202f, 270f, 0f, SignKind.CITY_SIGN)
        lamps += LampObj(-220f, 272f); lamps += LampObj(-200f, 288f)
    }

    private fun buildCoban() {
        addBuilding(
            BuildingObj(
                id = "coban_terminal", x = 132f, z = -282f, w = 18f, h = 6.6f, d = 12f,
                r = 0.86f, g = 0.90f, b = 0.88f, roofR = 0.09f, roofG = 0.46f, roofB = 0.36f,
                style = BuildingStyle.TERMINAL, explorable = true,
                displayName = "Terminal Verapaz", doorOffsetX = 0f, doorOffsetZ = 6.6f,
                interiorType = InteriorType.TERMINAL_OFFICE
            )
        )
        addBuilding(
            BuildingObj(
                id = "coban_market", x = 86f, z = -282f, w = 15f, h = 5.4f, d = 10f,
                r = 0.92f, g = 0.68f, b = 0.44f, roofR = 0.56f, roofG = 0.28f, roofB = 0.16f,
                style = BuildingStyle.MARKET, explorable = true,
                displayName = "Mercado Cobán", doorOffsetX = 0f, doorOffsetZ = 5.6f,
                interiorType = InteriorType.MARKET
            )
        )
        addBuilding(
            BuildingObj(
                id = "coban_gas", x = 86f, z = -238f, w = 11f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(86f, -248f, 8.5f, ServiceKind.GAS, "Cobán")
        addBuilding(
            BuildingObj(
                id = "coban_work", x = 136f, z = -238f, w = 14f, h = 5.8f, d = 11f,
                r = 0.52f, g = 0.58f, b = 0.64f, roofR = 0.12f, roofG = 0.48f, roofB = 0.58f,
                style = BuildingStyle.WORKSHOP
            )
        )
        serviceZones += ServiceZone(124f, -240f, 8.5f, ServiceKind.WORKSHOP, "Cobán")
        signs += SignObj(122f, -246f, 0f, SignKind.CITY_SIGN)
        lamps += LampObj(96f, -250f); lamps += LampObj(126f, -270f)
    }

    private fun buildHuehuetenango() {
        addBuilding(
            BuildingObj(
                id = "huehue_terminal", x = -384f, z = -242f, w = 18f, h = 6.4f, d = 12f,
                r = 0.88f, g = 0.88f, b = 0.90f, roofR = 0.18f, roofG = 0.36f, roofB = 0.54f,
                style = BuildingStyle.TERMINAL, explorable = true,
                displayName = "Terminal Cuchumatanes", doorOffsetX = 0f, doorOffsetZ = 6.6f,
                interiorType = InteriorType.TERMINAL_OFFICE
            )
        )
        addBuilding(
            BuildingObj(
                id = "huehue_cafe", x = -336f, z = -242f, w = 12f, h = 5.2f, d = 10f,
                r = 0.94f, g = 0.78f, b = 0.52f, roofR = 0.62f, roofG = 0.28f, roofB = 0.18f,
                style = BuildingStyle.MARKET, explorable = true,
                displayName = "Comedor Alturas", doorOffsetX = 0f, doorOffsetZ = 5.6f,
                interiorType = InteriorType.CAFE
            )
        )
        addBuilding(
            BuildingObj(
                id = "huehue_gas", x = -334f, z = -198f, w = 11f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(-344f, -198f, 8.5f, ServiceKind.GAS, "Huehuetenango")
        signs += SignObj(-344f, -210f, 90f, SignKind.CITY_SIGN)
        lamps += LampObj(-372f, -210f); lamps += LampObj(-346f, -230f)
    }

    private fun buildChiquimula() {
        addBuilding(
            BuildingObj(
                id = "chiq_terminal", x = 404f, z = -62f, w = 18f, h = 6.8f, d = 12f,
                r = 0.88f, g = 0.90f, b = 0.94f, roofR = 0.12f, roofG = 0.48f, roofB = 0.52f,
                style = BuildingStyle.TERMINAL, explorable = true,
                displayName = "Terminal Oriente", doorOffsetX = 0f, doorOffsetZ = 6.6f,
                interiorType = InteriorType.TERMINAL_OFFICE
            )
        )
        addBuilding(
            BuildingObj(
                id = "chiq_t1", x = 356f, z = -64f, w = 14f, h = 22f, d = 14f,
                r = 0.80f, g = 0.84f, b = 0.88f, roofR = 0.24f, roofG = 0.34f, roofB = 0.42f,
                style = BuildingStyle.MODERN_TOWER
            )
        )
        addBuilding(
            BuildingObj(
                id = "chiq_gas", x = 356f, z = -18f, w = 11f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(356f, -28f, 8.5f, ServiceKind.GAS, "Chiquimula")
        addBuilding(
            BuildingObj(
                id = "chiq_work", x = 406f, z = -18f, w = 14f, h = 5.8f, d = 11f,
                r = 0.54f, g = 0.58f, b = 0.64f, roofR = 0.16f, roofG = 0.46f, roofB = 0.58f,
                style = BuildingStyle.WORKSHOP
            )
        )
        serviceZones += ServiceZone(394f, -20f, 8.5f, ServiceKind.WORKSHOP, "Chiquimula")
        signs += SignObj(368f, -28f, 0f, SignKind.CITY_SIGN)
        lamps += LampObj(392f, -30f); lamps += LampObj(368f, -50f)
    }

    private fun buildRetalhuleu() {
        addBuilding(
            BuildingObj(
                id = "reu_terminal", x = -344f, z = 418f, w = 18f, h = 6.2f, d = 12f,
                r = 0.92f, g = 0.90f, b = 0.84f, roofR = 0.14f, roofG = 0.52f, roofB = 0.36f,
                style = BuildingStyle.TERMINAL, explorable = true,
                displayName = "Terminal Pacífico Reu", doorOffsetX = 0f, doorOffsetZ = 6.6f,
                interiorType = InteriorType.TERMINAL_OFFICE
            )
        )
        addBuilding(
            BuildingObj(
                id = "reu_gas", x = -296f, z = 418f, w = 11f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(-296f, 428f, 8.5f, ServiceKind.GAS, "Retalhuleu")
        addBuilding(
            BuildingObj(
                id = "reu_market", x = -294f, z = 464f, w = 14f, h = 5.4f, d = 10f,
                r = 0.94f, g = 0.72f, b = 0.42f, roofR = 0.62f, roofG = 0.28f, roofB = 0.16f,
                style = BuildingStyle.MARKET
            )
        )
        signs += SignObj(-308f, 430f, 0f, SignKind.CITY_SIGN)
        lamps += LampObj(-332f, 430f); lamps += LampObj(-306f, 452f)
    }

    private fun buildBusShelters() {
        // Right beside the player's starting bus in Ciudad de Guatemala (visible immediately!)
        busShelters += BusShelterObj(x = 9.0f, z = 6.0f, rotYDeg = -90f, label = "Parada Terminal Central")
        busShelters += BusShelterObj(x = -9.5f, z = -12.0f, rotYDeg = 90f, label = "Parada Zona 10")
        // Base Central de Buses entrance stop
        busShelters += BusShelterObj(x = 120.0f, z = 8.5f, rotYDeg = 0f, label = "Parada Base de Flota")
        // Antigua Guatemala (along cobblestone avenue facing road)
        busShelters += BusShelterObj(x = -172.0f, z = -31.5f, rotYDeg = 180f, label = "Parada Arco de Antigua")
        // Lago de Atitlán (Panajachel)
        busShelters += BusShelterObj(x = -352.0f, z = 128.0f, rotYDeg = -90f, label = "Parada Muelle Atitlán")
        // Escuintla
        busShelters += BusShelterObj(x = 29.0f, z = 231.0f, rotYDeg = 180f, label = "Parada Autopista Sur")
        // Frontera Pedro de Alvarado
        busShelters += BusShelterObj(x = 207.0f, z = 301.5f, rotYDeg = 0f, label = "Parada Aduana Sur")
        // Quetzaltenango (Xela)
        busShelters += BusShelterObj(x = -220.0f, z = 271.5f, rotYDeg = 0f, label = "Parada Occidente Xela")
        // New regional cities
        busShelters += BusShelterObj(x = 118.0f, z = -269.0f, rotYDeg = 0f, label = "Parada Cobán Centro")
        busShelters += BusShelterObj(x = -352.0f, z = -229.0f, rotYDeg = 0f, label = "Parada Huehuetenango")
        busShelters += BusShelterObj(x = 388.0f, z = -49.0f, rotYDeg = 0f, label = "Parada Chiquimula")
        busShelters += BusShelterObj(x = -312.0f, z = 431.0f, rotYDeg = 0f, label = "Parada Retalhuleu")

        // Add subtle curb collision footprints so buses don't drive straight through the glass shelter
        for (s in busShelters) {
            val isSide = kotlin.math.abs(s.rotYDeg) == 90f
            colliders += BoxCollider(
                cx = s.x,
                cz = s.z,
                hw = if (isSide) 1.25f else 2.25f,
                hd = if (isSide) 2.25f else 1.25f
            )
        }
    }

    private fun buildHighwayProps() {
        val rng = Random(2026)
        // Scatter trees across the expanded Guatemala map respecting road, depot & lake bounds
        for (i in 0 until 420) {
            val tx = rng.nextFloat() * 1120f - 580f
            val tz = rng.nextFloat() * 900f - 380f
            if (tx in (depotMinX - 10f)..(depotMaxX + 10f) && tz in (depotMinZ - 10f)..(depotMaxZ + 12f)) continue
            if (isTooCloseToRoadOrBuilding(tx, tz, 11.5f)) continue
            if (tx < lakeX + lakeW * 0.55f && tx > lakeX - lakeW * 0.55f &&
                tz > lakeZ - lakeD * 0.55f && tz < lakeZ + lakeD * 0.55f
            ) continue
            val type = when {
                tx < -200f && tz > 160f && tz < 350f -> TreeType.PINE
                tz < -160f -> TreeType.PINE
                tz > 340f || (tz > 190f && tx > -40f) -> TreeType.PALM
                tx > 260f -> if (rng.nextInt(3) == 0) TreeType.PALM else TreeType.BROADLEAF
                else -> if (rng.nextBoolean()) TreeType.BROADLEAF else TreeType.PINE
            }
            trees += TreeObj(tx, tz, rng.nextFloat() * 0.45f + 0.85f, type)
        }
    }

    private fun isTooCloseToRoadOrBuilding(x: Float, z: Float, minClear: Float): Boolean {
        for (r in roads) {
            val d = pointToSegmentDist(x, z, r.x1, r.z1, r.x2, r.z2)
            if (d < r.width * 0.5f + minClear) return true
        }
        for (c in colliders) {
            if (kotlin.math.abs(x - c.cx) < c.hw + minClear && kotlin.math.abs(z - c.cz) < c.hd + minClear) {
                return true
            }
        }
        return false
    }

    private fun pointToSegmentDist(px: Float, pz: Float, x1: Float, z1: Float, x2: Float, z2: Float): Float {
        val vx = x2 - x1
        val vz = z2 - z1
        val wx = px - x1
        val wz = pz - z1
        val lenSq = (vx * vx + vz * vz).coerceAtLeast(0.001f)
        val t = ((wx * vx + wz * vz) / lenSq).coerceIn(0f, 1f)
        val cx = x1 + vx * t
        val cz = z1 + vz * t
        val dx = px - cx
        val dz = pz - cz
        return kotlin.math.sqrt(dx * dx + dz * dz)
    }

    private fun buildTrafficLoops() {
        // Grand loop: Capital -> Antigua -> Atitlán -> Xela -> Escuintla -> Capital
        trafficLoops += listOf(
            WaypointNode(3f, -20f),
            WaypointNode(-180f, -37f),
            WaypointNode(-250f, 58f),
            WaypointNode(-357f, 120f),
            WaypointNode(-317f, 235f),
            WaypointNode(-220f, 283f),
            WaypointNode(20f, 243f),
            WaypointNode(13f, 150f),
            WaypointNode(3f, 20f)
        )
        // Reverse loop on opposite lane
        trafficLoops += listOf(
            WaypointNode(-3f, 20f),
            WaypointNode(7f, 150f),
            WaypointNode(17f, 237f),
            WaypointNode(-220f, 277f),
            WaypointNode(-323f, 235f),
            WaypointNode(-363f, 120f),
            WaypointNode(-250f, 52f),
            WaypointNode(-180f, -43f),
            WaypointNode(-3f, -20f)
        )
        // Border highway shuttle: Escuintla <-> Aduana Sur
        trafficLoops += listOf(
            WaypointNode(25f, 243f),
            WaypointNode(145f, 278f),
            WaypointNode(248f, 313f),
            WaypointNode(248f, 307f),
            WaypointNode(145f, 272f),
            WaypointNode(25f, 237f)
        )
        // Northern loop: Capital -> Cobán -> Huehuetenango -> Antigua -> Capital
        trafficLoops += listOf(
            WaypointNode(3f, -60f),
            WaypointNode(75f, -205f),
            WaypointNode(110f, -257f),
            WaypointNode(-70f, -252f),
            WaypointNode(-220f, -237f),
            WaypointNode(-357f, -217f),
            WaypointNode(-300f, -117f),
            WaypointNode(-180f, -82f),
            WaypointNode(-120f, -17f),
            WaypointNode(-20f, 3f)
        )
        // Eastern loop: Capital -> Base Central -> Chiquimula -> Frontera -> Escuintla -> Capital
        trafficLoops += listOf(
            WaypointNode(60f, 3f),
            WaypointNode(190f, 3f),
            WaypointNode(380f, -37f),
            WaypointNode(368f, 140f),
            WaypointNode(328f, 240f),
            WaypointNode(275f, 313f),
            WaypointNode(145f, 272f),
            WaypointNode(20f, 237f),
            WaypointNode(7f, 150f),
            WaypointNode(-3f, 20f)
        )
        // Pacific coastal loop: Xela -> Retalhuleu -> Escuintla -> Xela
        trafficLoops += listOf(
            WaypointNode(-220f, 283f),
            WaypointNode(-265f, 355f),
            WaypointNode(-317f, 443f),
            WaypointNode(-135f, 423f),
            WaypointNode(-15f, 368f),
            WaypointNode(23f, 240f),
            WaypointNode(-80f, 257f),
            WaypointNode(-170f, 277f)
        )
    }

    fun nearestCity(x: Float, z: Float): CityDef {
        var best = cities.first()
        var bestDist = Float.MAX_VALUE
        for (c in cities) {
            val dx = c.x - x
            val dz = c.z - z
            val d = dx * dx + dz * dz
            if (d < bestDist) {
                bestDist = d
                best = c
            }
        }
        return best
    }

    fun isPointOnRoad(x: Float, z: Float): Boolean {
        for (r in roads) {
            if (pointToSegmentDist(x, z, r.x1, r.z1, r.x2, r.z2) < r.width * 0.6f) return true
        }
        return false
    }

    fun resolveCircleCollision(x: Float, z: Float, radius: Float): FloatArray {
        var outX = x.coerceIn(-580f, 540f)
        var outZ = z.coerceIn(-380f, 520f)
        var collided = false

        // Keep out of Lake Atitlán water
        val waterRight = lakeX + lakeW * 0.45f
        if (outX - radius < waterRight && outZ > lakeZ - lakeD * 0.5f && outZ < lakeZ + lakeD * 0.5f && outX < -370f) {
            outX = waterRight + radius
            collided = true
        }

        for (c in colliders) {
            val closestX = outX.coerceIn(c.cx - c.hw, c.cx + c.hw)
            val closestZ = outZ.coerceIn(c.cz - c.hd, c.cz + c.hd)
            val dx = outX - closestX
            val dz = outZ - closestZ
            val distSq = dx * dx + dz * dz
            if (distSq < radius * radius) {
                collided = true
                val dist = kotlin.math.sqrt(distSq)
                if (dist > 0.001f) {
                    val push = radius - dist
                    outX += (dx / dist) * push
                    outZ += (dz / dist) * push
                } else {
                    outZ = c.cz + c.hd + radius
                }
            }
        }
        return floatArrayOf(outX, outZ, if (collided) 1f else 0f)
    }

    fun wheelRotationDeg(headingRad: Float): Float = headingRad * (180f / Math.PI.toFloat())
}

// Helper for random ambient positions
fun circlePoint(cx: Float, cz: Float, r: Float, angleRad: Float): Pair<Float, Float> {
    return Pair(cx + cos(angleRad) * r, cz + sin(angleRad) * r)
}
