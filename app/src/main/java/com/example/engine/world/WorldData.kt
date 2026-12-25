package com.example.engine.world

import com.example.data.model.CityDef
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class RoadSeg(
    val x1: Float, val z1: Float,
    val x2: Float, val z2: Float,
    val width: Float = 12f,
    val isCobble: Boolean = false
)

data class SidewalkSeg(
    val x1: Float, val z1: Float,
    val x2: Float, val z2: Float,
    val width: Float = 3.2f,
    val cityId: String = ""
)

data class CrosswalkDef(
    val id: String,
    val x: Float, val z: Float,
    val axis: String, // "NS" = road runs NS (pedestrians cross EW along X), "EW" = road runs EW (pedestrians cross NS along Z)
    val roadWidth: Float,
    val signalId: String
)

data class TrafficSignalDef(
    val id: String,
    val x: Float, val z: Float,
    val phaseOffsetSec: Float = 0f
)

data class RoadJunction(val x: Float, val z: Float, val radius: Float, val isCobble: Boolean)

data class HousePlacement(
    val x: Float,
    val z: Float,
    val rotYDeg: Float,
    val scale: Float,
    val kind: Int // 0=family, 1=modern, 2=bungalow, 3=beach, 4=stone_cottage, 5=victorian, 6=tiny, 7=log_cabin, 8=a_frame, 9=container, 10=villa, 11=townhouses, 12=apt1, 13=apt2, 14=cafe, 15=playground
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
data class BusShelterObj(val x: Float, val z: Float, val rotYDeg: Float, val label: String, val waitOffsetX: Float = 0f, val waitOffsetZ: Float = 0f)
data class DepotBayObj(val bayNumber: Int, val busId: String, val x: Float, val z: Float, val rotYDeg: Float)

data class WaypointNode(val x: Float, val z: Float)

class GuatemalaWorld(val cities: List<CityDef>) {
    val roads = mutableListOf<RoadSeg>()
    val junctions = mutableListOf<RoadJunction>()
    val sidewalks = mutableListOf<SidewalkSeg>()
    val crosswalks = mutableListOf<CrosswalkDef>()
    val trafficSignals = mutableListOf<TrafficSignalDef>()
    val buildings = mutableListOf<BuildingObj>()
    val houses = mutableListOf<HousePlacement>()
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
        buildJunctions()
        buildSidewalksAndCrosswalks()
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
        buildNeighborhoodHouses()
        buildHighwayProps()
        buildTrafficLoops()
    }

    private fun buildRoads() {
        // Capital expanded downtown boulevard grid (clean right-angle intersections!)
        roads += RoadSeg(-60f, 0f, 60f, 0f, 14f)
        roads += RoadSeg(0f, -60f, 0f, 60f, 14f)
        // Capital inner ring avenues (lots of drivable urban streets!)
        roads += RoadSeg(-60f, -60f, 60f, -60f, 12f)
        roads += RoadSeg(-60f, 60f, 60f, 60f, 12f)
        roads += RoadSeg(-60f, -60f, -60f, 60f, 12f)
        roads += RoadSeg(60f, -60f, 60f, 60f, 12f)

        // Capital (0,0) -> Antigua (-180,-40)
        roads += RoadSeg(-60f, 0f, -120f, -20f, 12f)
        roads += RoadSeg(-120f, -20f, -180f, -40f, 12f)
        // Antigua cobblestone grid
        roads += RoadSeg(-225f, -40f, -145f, -40f, 12f, isCobble = true)
        roads += RoadSeg(-180f, -85f, -180f, 10f, 10f, isCobble = true)
        roads += RoadSeg(-225f, -80f, -145f, -80f, 10f, isCobble = true)
        roads += RoadSeg(-225f, 10f, -145f, 10f, 10f, isCobble = true)
        roads += RoadSeg(-225f, -80f, -225f, 10f, 10f, isCobble = true)
        roads += RoadSeg(-145f, -80f, -145f, 10f, 10f, isCobble = true)

        // Antigua (-180,10) -> Panajachel / Atitlán (-360,120)
        roads += RoadSeg(-180f, 10f, -250f, 55f, 11f)
        roads += RoadSeg(-250f, 55f, -310f, 80f, 11f)
        roads += RoadSeg(-310f, 80f, -360f, 120f, 11f)
        roads += RoadSeg(-360f, 85f, -360f, 165f, 11f)
        roads += RoadSeg(-360f, 85f, -315f, 85f, 10f)
        roads += RoadSeg(-315f, 85f, -315f, 165f, 10f)
        roads += RoadSeg(-360f, 165f, -315f, 165f, 10f)

        // Panajachel (-360,165) -> Quetzaltenango (-220,280)
        roads += RoadSeg(-360f, 165f, -320f, 235f, 11f)
        roads += RoadSeg(-320f, 235f, -220f, 280f, 11f)
        roads += RoadSeg(-270f, 280f, -170f, 280f, 12f)
        roads += RoadSeg(-270f, 325f, -170f, 325f, 10f)
        roads += RoadSeg(-270f, 280f, -270f, 325f, 10f)
        roads += RoadSeg(-170f, 280f, -170f, 325f, 10f)

        // Quetzaltenango (-170,280) -> Escuintla (20,240)
        roads += RoadSeg(-170f, 280f, -80f, 260f, 11f)
        roads += RoadSeg(-80f, 260f, 20f, 240f, 11f)

        // Capital (0,60) -> Escuintla (20,240) — Autopista Palín-Escuintla
        roads += RoadSeg(0f, 60f, 10f, 150f, 14f)
        roads += RoadSeg(10f, 150f, 20f, 240f, 14f)
        roads += RoadSeg(-35f, 240f, 75f, 240f, 12f)
        roads += RoadSeg(-35f, 282f, 75f, 282f, 10f)
        roads += RoadSeg(-35f, 240f, -35f, 282f, 10f)
        roads += RoadSeg(75f, 240f, 75f, 282f, 10f)

        // Escuintla (75,240) -> Frontera Pedro de Alvarado (275,310)
        roads += RoadSeg(75f, 240f, 145f, 275f, 12f)
        roads += RoadSeg(145f, 275f, 210f, 310f, 12f)
        roads += RoadSeg(210f, 310f, 275f, 310f, 12f)

        // Capital (60,0) -> Base Central de Buses (130,0) -> Chiquimula (380,-40)
        roads += RoadSeg(60f, 0f, 190f, 0f, 14f)
        roads += RoadSeg(190f, 0f, 285f, -18f, 12f)
        roads += RoadSeg(285f, -18f, 380f, -40f, 12f)
        roads += RoadSeg(340f, -40f, 430f, -40f, 12f)
        roads += RoadSeg(380f, -90f, 380f, 12f, 11f)
        roads += RoadSeg(340f, 12f, 430f, 12f, 10f)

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
        roads += RoadSeg(55f, -310f, 170f, -310f, 10f)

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

        // Extra East-West Capital -> Escuintla scenic avenue connector (East suburbs!)
        roads += RoadSeg(60f, 60f, 110f, 120f, 11f)
        roads += RoadSeg(110f, 120f, 145f, 275f, 11f)
        roads += RoadSeg(-60f, 60f, -110f, 140f, 11f)
        roads += RoadSeg(-110f, 140f, -80f, 260f, 11f)
    }

    private fun buildJunctions() {
        // Place smooth octagonal intersection caps at EVERY unique road endpoint to prevent cracks/gaps
        val map = LinkedHashMap<String, RoadJunction>()
        for (r in roads) {
            val rad = r.width * 0.56f
            val k1 = "${r.x1.toInt()}_${r.z1.toInt()}"
            val k2 = "${r.x2.toInt()}_${r.z2.toInt()}"
            val cur1 = map[k1]
            if (cur1 == null || rad > cur1.radius) {
                map[k1] = RoadJunction(r.x1, r.z1, rad, r.isCobble)
            }
            val cur2 = map[k2]
            if (cur2 == null || rad > cur2.radius) {
                map[k2] = RoadJunction(r.x2, r.z2, rad, r.isCobble)
            }
        }
        junctions.addAll(map.values)
    }

    private fun addDualSidewalk(x1: Float, z1: Float, x2: Float, z2: Float, roadWidth: Float, cityId: String, sideWidth: Float = 3.2f) {
        val dx = x2 - x1
        val dz = z2 - z1
        val len = sqrt(dx * dx + dz * dz).coerceAtLeast(0.1f)
        val nx = -dz / len
        val nz = dx / len
        val off = roadWidth * 0.5f + sideWidth * 0.5f + 0.15f
        // Pull endpoints back slightly past intersection curb corners so sidewalks frame junctions cleanly
        val trim = (roadWidth * 0.55f).coerceAtMost(len * 0.25f)
        val tx = (dx / len) * trim
        val tz = (dz / len) * trim
        sidewalks += SidewalkSeg(x1 + tx + nx * off, z1 + tz + nz * off, x2 - tx + nx * off, z2 - tz + nz * off, sideWidth, cityId)
        sidewalks += SidewalkSeg(x1 + tx - nx * off, z1 + tz - nz * off, x2 - tx - nx * off, z2 - tz - nz * off, sideWidth, cityId)
    }

    private fun buildSidewalksAndCrosswalks() {
        // Raised concrete sidewalks along ALL main urban avenues & boulevards!
        // Capital hub
        addDualSidewalk(-60f, 0f, -2f, 0f, 14f, "guatemala_city")
        addDualSidewalk(2f, 0f, 60f, 0f, 14f, "guatemala_city")
        addDualSidewalk(0f, -60f, 0f, -2f, 14f, "guatemala_city")
        addDualSidewalk(0f, 2f, 0f, 60f, 14f, "guatemala_city")
        addDualSidewalk(-60f, -60f, 60f, -60f, 12f, "guatemala_city")
        addDualSidewalk(-60f, 60f, 60f, 60f, 12f, "guatemala_city")
        addDualSidewalk(-60f, -60f, -60f, 60f, 12f, "guatemala_city")
        addDualSidewalk(60f, -60f, 60f, 60f, 12f, "guatemala_city")

        // East boulevard past Base Central de Buses
        addDualSidewalk(60f, 0f, 190f, 0f, 14f, "base_buses")

        // Antigua cobblestone sidewalks
        addDualSidewalk(-225f, -40f, -145f, -40f, 12f, "antigua")
        addDualSidewalk(-180f, -80f, -180f, 10f, 10f, "antigua")

        // Panajachel sidewalks
        addDualSidewalk(-360f, 85f, -360f, 165f, 11f, "panajachel")

        // Escuintla sidewalks
        addDualSidewalk(-35f, 240f, 75f, 240f, 12f, "escuintla")
        addDualSidewalk(20f, 190f, 20f, 240f, 14f, "escuintla")

        // Quetzaltenango sidewalks
        addDualSidewalk(-270f, 280f, -170f, 280f, 12f, "quetzaltenango")

        // Cobán sidewalks
        addDualSidewalk(55f, -260f, 170f, -260f, 12f, "coban")

        // Huehuetenango sidewalks
        addDualSidewalk(-415f, -220f, -310f, -220f, 12f, "huehuetenango")

        // Chiquimula sidewalks
        addDualSidewalk(340f, -40f, 430f, -40f, 12f, "chiquimula")

        // Retalhuleu sidewalks
        addDualSidewalk(-380f, 440f, -260f, 440f, 12f, "retalhuleu")

        // Synchronized Traffic Signals at major urban intersections!
        val sigDefs = listOf(
            Triple("gt_center", 0f to 0f, 0f),
            Triple("gt_east", 60f to 0f, 5.5f),
            Triple("gt_west", -60f to 0f, 5.5f),
            Triple("gt_north", 0f to -60f, 11.0f),
            Triple("gt_south", 0f to 60f, 11.0f),
            Triple("ant_center", -180f to -40f, 2.5f),
            Triple("esc_center", 20f to 240f, 7.0f),
            Triple("xela_center", -220f to 280f, 3.0f),
            Triple("coban_center", 110f to -260f, 9.0f),
            Triple("chiq_center", 380f to -40f, 4.0f)
        )
        for ((id, pos, offset) in sigDefs) {
            trafficSignals += TrafficSignalDef(id, pos.first, pos.second, offset)
            val rw = if (id.startsWith("gt_center")) 14f else 12f
            val d = rw * 0.5f + 2.2f
            // 4 zebra crosswalks framing each signalized intersection
            crosswalks += CrosswalkDef("${id}_ew_n", pos.first, pos.second - d, "NS", rw, id)
            crosswalks += CrosswalkDef("${id}_ew_s", pos.first, pos.second + d, "NS", rw, id)
            crosswalks += CrosswalkDef("${id}_ns_w", pos.first - d, pos.second, "EW", rw, id)
            crosswalks += CrosswalkDef("${id}_ns_e", pos.first + d, pos.second, "EW", rw, id)
        }
    }

    private fun buildVolcanoes() {
        volcanoes += VolcanoObj(-170f, -430f, 130f, 124f, false) // Volcán de Agua
        volcanoes += VolcanoObj(-510f, -190f, 115f, 112f, true)  // Volcán de Fuego
        volcanoes += VolcanoObj(200f, 140f, 95f, 84f, true)     // Volcán Pacaya
        volcanoes += VolcanoObj(-650f, 80f, 135f, 126f, false)  // San Pedro
        volcanoes += VolcanoObj(-620f, 290f, 125f, 114f, false) // Atitlán
        volcanoes += VolcanoObj(-110f, 620f, 145f, 118f, false) // Santa María
        volcanoes += VolcanoObj(560f, 240f, 130f, 108f, false)  // Tacaná / Oriente
        volcanoes += VolcanoObj(340f, -350f, 135f, 102f, false) // Sierra de las Minas
    }

    private fun addBuilding(b: BuildingObj) {
        buildings += b
        colliders += BoxCollider(b.x, b.z, b.w * 0.5f + 0.4f, b.d * 0.5f + 0.4f)
    }

    private fun buildGuatemalaCity() {
        addBuilding(
            BuildingObj(
                id = "gt_terminal", x = 28f, z = -28f, w = 22f, h = 7.5f, d = 14f,
                r = 0.86f, g = 0.90f, b = 0.94f, roofR = 0.09f, roofG = 0.52f, roofB = 0.50f,
                style = BuildingStyle.TERMINAL, explorable = true,
                displayName = "Terminal Central GT", doorOffsetX = -4f, doorOffsetZ = 7.6f,
                interiorType = InteriorType.TERMINAL_OFFICE
            )
        )
        addBuilding(BuildingObj("gt_t1", -28f, -28f, 16f, 34f, 16f, 0.72f, 0.80f, 0.88f, 0.25f, 0.34f, 0.42f, BuildingStyle.MODERN_TOWER))
        addBuilding(BuildingObj("gt_t2", -44f, -30f, 12f, 26f, 12f, 0.80f, 0.84f, 0.88f, 0.28f, 0.36f, 0.45f, BuildingStyle.MODERN_TOWER))
        addBuilding(BuildingObj("gt_t3", 44f, -34f, 13f, 29f, 13f, 0.78f, 0.86f, 0.92f, 0.16f, 0.24f, 0.32f, BuildingStyle.MODERN_TOWER))
        addBuilding(BuildingObj("gt_t4", 32f, 32f, 15f, 22f, 14f, 0.86f, 0.84f, 0.80f, 0.30f, 0.34f, 0.38f, BuildingStyle.MODERN_TOWER))

        addBuilding(
            BuildingObj(
                id = "gt_cafe", x = -28f, z = 28f, w = 12f, h = 5.5f, d = 10f,
                r = 0.94f, g = 0.78f, b = 0.54f, roofR = 0.68f, roofG = 0.28f, roofB = 0.18f,
                style = BuildingStyle.MARKET, explorable = true,
                displayName = "Café & Comedor Chapín", doorOffsetX = 0f, doorOffsetZ = -5.6f,
                interiorType = InteriorType.CAFE
            )
        )
        addBuilding(
            BuildingObj(
                id = "gt_gas", x = 32f, z = 44f, w = 12f, h = 5.0f, d = 9f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION, displayName = "Gasolinera Reforma"
            )
        )
        serviceZones += ServiceZone(20f, 44f, 8.5f, ServiceKind.GAS, "Ciudad de Guatemala")

        addBuilding(
            BuildingObj(
                id = "gt_workshop", x = -30f, z = 46f, w = 14f, h = 6.2f, d = 11f,
                r = 0.52f, g = 0.58f, b = 0.66f, roofR = 0.12f, roofG = 0.48f, roofB = 0.62f,
                style = BuildingStyle.WORKSHOP, explorable = true,
                displayName = "Taller Mecánico Central", doorOffsetX = 7.5f, doorOffsetZ = 0f,
                interiorType = InteriorType.WORKSHOP_BAY
            )
        )
        serviceZones += ServiceZone(-18f, 46f, 8.5f, ServiceKind.WORKSHOP, "Ciudad de Guatemala")

        signs += SignObj(13f, 11f, 0f, SignKind.CITY_SIGN)
        signs += SignObj(-13f, -11f, 90f, SignKind.SPEED_LIMIT)
        lamps += LampObj(11f, -16f); lamps += LampObj(-11f, 16f)
        lamps += LampObj(11f, 36f); lamps += LampObj(-11f, -36f)
        lamps += LampObj(42f, 10.5f); lamps += LampObj(-42f, -10.5f)
    }

    private fun buildBusDepot() {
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
                rotYDeg = 0f
            )
        }

        addBuilding(
            BuildingObj(
                id = "base_gas", x = 96f, z = -22f, w = 10f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION, displayName = "Diésel Base Central"
            )
        )
        serviceZones += ServiceZone(104f, -22f, 8.2f, ServiceKind.GAS, "Base Central de Buses")

        addBuilding(
            BuildingObj(
                id = "base_office", x = 164f, z = -22f, w = 12f, h = 6.0f, d = 10f,
                r = 0.84f, g = 0.90f, b = 0.94f, roofR = 0.08f, roofG = 0.54f, roofB = 0.52f,
                style = BuildingStyle.TERMINAL, explorable = true,
                displayName = "Oficina Base de Flota", doorOffsetX = -6.5f, doorOffsetZ = 0f,
                interiorType = InteriorType.DEPOT_OFFICE
            )
        )
        addBuilding(
            BuildingObj(
                id = "base_workshop", x = 164f, z = -38f, w = 12f, h = 5.8f, d = 10f,
                r = 0.48f, g = 0.56f, b = 0.64f, roofR = 0.10f, roofG = 0.46f, roofB = 0.62f,
                style = BuildingStyle.WORKSHOP, displayName = "Taller Base Central"
            )
        )
        serviceZones += ServiceZone(153f, -38f, 8.2f, ServiceKind.WORKSHOP, "Base Central de Buses")
        serviceZones += ServiceZone(130f, -26f, 9.0f, ServiceKind.GARAGE_DEPOT, "Base Central de Buses")

        colliders += BoxCollider(84f, -43.5f, 1.0f, 35.5f)
        colliders += BoxCollider(176f, -43.5f, 1.0f, 35.5f)
        colliders += BoxCollider(130f, -78f, 47f, 1.2f)
        colliders += BoxCollider(99f, -9f, 15f, 1.0f)
        colliders += BoxCollider(161f, -9f, 15f, 1.0f)

        signs += SignObj(113f, -10.5f, 0f, SignKind.CITY_SIGN)
        signs += SignObj(147f, -10.5f, 0f, SignKind.SPEED_LIMIT)
        lamps += LampObj(112f, -12f); lamps += LampObj(148f, -12f)
        lamps += LampObj(112f, -38f); lamps += LampObj(148f, -38f)
    }

    private fun buildAntigua() {
        addBuilding(
            BuildingObj(
                id = "ant_house1", x = -162f, z = -60f, w = 14f, h = 5.6f, d = 11f,
                r = 0.94f, g = 0.72f, b = 0.34f, roofR = 0.64f, roofG = 0.28f, roofB = 0.18f,
                style = BuildingStyle.COLONIAL_HOUSE, explorable = true,
                displayName = "Casa Colonial Santa Clara", doorOffsetX = 0f, doorOffsetZ = 6.2f,
                interiorType = InteriorType.COLONIAL_HOUSE
            )
        )
        addBuilding(
            BuildingObj(
                id = "ant_market", x = -202f, z = -60f, w = 18f, h = 5.8f, d = 12f,
                r = 0.92f, g = 0.46f, b = 0.38f, roofR = 0.58f, roofG = 0.25f, roofB = 0.16f,
                style = BuildingStyle.MARKET, explorable = true,
                displayName = "Mercado de Artesanías", doorOffsetX = 0f, doorOffsetZ = 6.5f,
                interiorType = InteriorType.MARKET
            )
        )
        addBuilding(
            BuildingObj(
                id = "ant_house2", x = -162f, z = -18f, w = 14f, h = 5.4f, d = 10f,
                r = 0.95f, g = 0.88f, b = 0.72f, roofR = 0.66f, roofG = 0.30f, roofB = 0.18f,
                style = BuildingStyle.COLONIAL_HOUSE
            )
        )
        addBuilding(
            BuildingObj(
                id = "ant_house3", x = -202f, z = -18f, w = 14f, h = 5.6f, d = 11f,
                r = 0.86f, g = 0.42f, b = 0.40f, roofR = 0.56f, roofG = 0.24f, roofB = 0.16f,
                style = BuildingStyle.COLONIAL_HOUSE
            )
        )
        addBuilding(
            BuildingObj(
                id = "ant_gas", x = -242f, z = -22f, w = 11f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.90f, b = 0.86f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION, displayName = "Estación Antigua"
            )
        )
        serviceZones += ServiceZone(-236f, -32f, 8.5f, ServiceKind.GAS, "Antigua Guatemala")
        signs += SignObj(-145f, -30f, -90f, SignKind.CITY_SIGN)
        lamps += LampObj(-164f, -49f); lamps += LampObj(-196f, -31f)
    }

    private fun buildPanajachel() {
        addBuilding(
            BuildingObj(
                id = "pan_cafe", x = -336f, z = 112f, w = 13f, h = 5.2f, d = 10f,
                r = 0.90f, g = 0.86f, b = 0.72f, roofR = 0.58f, roofG = 0.30f, roofB = 0.18f,
                style = BuildingStyle.MARKET, explorable = true,
                displayName = "Comedor Vista al Lago", doorOffsetX = -7f, doorOffsetZ = 0f,
                interiorType = InteriorType.CAFE
            )
        )
        addBuilding(
            BuildingObj(
                id = "pan_terminal", x = -336f, z = 144f, w = 16f, h = 6.2f, d = 12f,
                r = 0.84f, g = 0.90f, b = 0.92f, roofR = 0.06f, roofG = 0.45f, roofB = 0.56f,
                style = BuildingStyle.TERMINAL, displayName = "Muelle & Terminal Pana"
            )
        )
        addBuilding(
            BuildingObj(
                id = "pan_gas", x = -336f, z = 96f, w = 10f, h = 4.6f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(-348f, 96f, 8.5f, ServiceKind.GAS, "Panajachel")
        signs += SignObj(-330f, 108f, 180f, SignKind.CITY_SIGN)
        lamps += LampObj(-369f, 108f); lamps += LampObj(-369f, 148f)
    }

    private fun buildEscuintla() {
        addBuilding(
            BuildingObj(
                id = "esc_terminal", x = 48f, z = 216f, w = 18f, h = 6.5f, d = 12f,
                r = 0.90f, g = 0.88f, b = 0.82f, roofR = 0.14f, roofG = 0.46f, roofB = 0.34f,
                style = BuildingStyle.TERMINAL, displayName = "Terminal Escuintla"
            )
        )
        addBuilding(
            BuildingObj(
                id = "esc_gas", x = -12f, z = 216f, w = 12f, h = 5f, d = 9f,
                r = 0.94f, g = 0.94f, b = 0.94f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(-12f, 228f, 8.5f, ServiceKind.GAS, "Escuintla")
        addBuilding(
            BuildingObj(
                id = "esc_work", x = 48f, z = 262f, w = 14f, h = 6f, d = 12f,
                r = 0.56f, g = 0.60f, b = 0.64f, roofR = 0.18f, roofG = 0.46f, roofB = 0.64f,
                style = BuildingStyle.WORKSHOP
            )
        )
        serviceZones += ServiceZone(36f, 260f, 8.5f, ServiceKind.WORKSHOP, "Escuintla")
        addBuilding(
            BuildingObj(
                id = "esc_market", x = -14f, z = 262f, w = 14f, h = 5.4f, d = 10f,
                r = 0.96f, g = 0.70f, b = 0.42f, roofR = 0.62f, roofG = 0.28f, roofB = 0.18f,
                style = BuildingStyle.MARKET, explorable = true,
                displayName = "Tienda Autopista Sur", doorOffsetX = 0f, doorOffsetZ = -5.6f,
                interiorType = InteriorType.MARKET
            )
        )
        signs += SignObj(10f, 224f, 0f, SignKind.CITY_SIGN)
        signs += SignObj(30f, 210f, 0f, SignKind.CHECKPOINT)
        lamps += LampObj(10f, 175f); lamps += LampObj(30f, 252f)
    }

    private fun buildBorderPedroAlvarado() {
        addBuilding(
            BuildingObj(
                id = "border_office", x = 228f, z = 288f, w = 18f, h = 6.0f, d = 11f,
                r = 0.86f, g = 0.88f, b = 0.90f, roofR = 0.14f, roofG = 0.30f, roofB = 0.48f,
                style = BuildingStyle.BORDER_BOOTH, explorable = true,
                displayName = "Aduana Pedro de Alvarado", doorOffsetX = 0f, doorOffsetZ = 6.2f,
                interiorType = InteriorType.CUSTOMS_OFFICE
            )
        )
        addBuilding(
            BuildingObj(
                id = "border_military", x = 228f, z = 334f, w = 14f, h = 5.2f, d = 10f,
                r = 0.36f, g = 0.42f, b = 0.32f, roofR = 0.24f, roofG = 0.30f, roofB = 0.22f,
                style = BuildingStyle.MILITARY_POST, displayName = "Puesto Seguridad (Ficticio)"
            )
        )
        addBuilding(
            BuildingObj(
                id = "border_gas", x = 188f, z = 286f, w = 11f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(188f, 298f, 8.5f, ServiceKind.GAS, "Aduana Sur")
        serviceZones += ServiceZone(218f, 310f, 9.5f, ServiceKind.BORDER_GATE, "Frontera Pedro de Alvarado")
        signs += SignObj(188f, 320f, 90f, SignKind.CHECKPOINT)
        signs += SignObj(250f, 320f, 90f, SignKind.STOP)
        lamps += LampObj(210f, 300f); lamps += LampObj(242f, 300f)
    }

    private fun buildQuetzaltenango() {
        addBuilding(
            BuildingObj(
                id = "xela_terminal", x = -220f, z = 254f, w = 18f, h = 6.8f, d = 12f,
                r = 0.86f, g = 0.88f, b = 0.90f, roofR = 0.16f, roofG = 0.38f, roofB = 0.58f,
                style = BuildingStyle.TERMINAL, explorable = true,
                displayName = "Terminal de Occidente", doorOffsetX = 0f, doorOffsetZ = 6.6f,
                interiorType = InteriorType.TERMINAL_OFFICE
            )
        )
        addBuilding(
            BuildingObj(
                id = "xela_school", x = -246f, z = 302f, w = 16f, h = 6.0f, d = 11f,
                r = 0.95f, g = 0.82f, b = 0.42f, roofR = 0.58f, roofG = 0.28f, roofB = 0.16f,
                style = BuildingStyle.SCHOOL, displayName = "Escuela Altense"
            )
        )
        addBuilding(
            BuildingObj(
                id = "xela_work", x = -194f, z = 304f, w = 14f, h = 6.0f, d = 12f,
                r = 0.52f, g = 0.58f, b = 0.64f, roofR = 0.18f, roofG = 0.48f, roofB = 0.56f,
                style = BuildingStyle.WORKSHOP
            )
        )
        serviceZones += ServiceZone(-194f, 292f, 8.5f, ServiceKind.WORKSHOP, "Quetzaltenango")
        addBuilding(
            BuildingObj(
                id = "xela_gas", x = -256f, z = 258f, w = 11f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(-256f, 268f, 8.5f, ServiceKind.GAS, "Quetzaltenango")
        signs += SignObj(-200f, 268f, 0f, SignKind.CITY_SIGN)
        lamps += LampObj(-220f, 269f); lamps += LampObj(-198f, 290f)
    }

    private fun buildCoban() {
        addBuilding(
            BuildingObj(
                id = "coban_terminal", x = 136f, z = -286f, w = 18f, h = 6.6f, d = 12f,
                r = 0.86f, g = 0.90f, b = 0.88f, roofR = 0.09f, roofG = 0.46f, roofB = 0.36f,
                style = BuildingStyle.TERMINAL, explorable = true,
                displayName = "Terminal Verapaz", doorOffsetX = 0f, doorOffsetZ = 6.6f,
                interiorType = InteriorType.TERMINAL_OFFICE
            )
        )
        addBuilding(
            BuildingObj(
                id = "coban_market", x = 84f, z = -286f, w = 15f, h = 5.4f, d = 10f,
                r = 0.92f, g = 0.68f, b = 0.44f, roofR = 0.56f, roofG = 0.28f, roofB = 0.16f,
                style = BuildingStyle.MARKET, explorable = true,
                displayName = "Mercado Cobán", doorOffsetX = 0f, doorOffsetZ = 5.6f,
                interiorType = InteriorType.MARKET
            )
        )
        addBuilding(
            BuildingObj(
                id = "coban_gas", x = 84f, z = -236f, w = 11f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(84f, -246f, 8.5f, ServiceKind.GAS, "Cobán")
        addBuilding(
            BuildingObj(
                id = "coban_work", x = 136f, z = -236f, w = 14f, h = 5.8f, d = 11f,
                r = 0.52f, g = 0.58f, b = 0.64f, roofR = 0.12f, roofG = 0.48f, roofB = 0.58f,
                style = BuildingStyle.WORKSHOP
            )
        )
        serviceZones += ServiceZone(124f, -242f, 8.5f, ServiceKind.WORKSHOP, "Cobán")
        signs += SignObj(122f, -246f, 0f, SignKind.CITY_SIGN)
        lamps += LampObj(96f, -248f); lamps += LampObj(126f, -271f)
    }

    private fun buildHuehuetenango() {
        addBuilding(
            BuildingObj(
                id = "huehue_terminal", x = -384f, z = -246f, w = 18f, h = 6.4f, d = 12f,
                r = 0.88f, g = 0.88f, b = 0.90f, roofR = 0.18f, roofG = 0.36f, roofB = 0.54f,
                style = BuildingStyle.TERMINAL, explorable = true,
                displayName = "Terminal Cuchumatanes", doorOffsetX = 0f, doorOffsetZ = 6.6f,
                interiorType = InteriorType.TERMINAL_OFFICE
            )
        )
        addBuilding(
            BuildingObj(
                id = "huehue_cafe", x = -336f, z = -246f, w = 12f, h = 5.2f, d = 10f,
                r = 0.94f, g = 0.78f, b = 0.52f, roofR = 0.62f, roofG = 0.28f, roofB = 0.18f,
                style = BuildingStyle.MARKET, explorable = true,
                displayName = "Comedor Alturas", doorOffsetX = 0f, doorOffsetZ = 5.6f,
                interiorType = InteriorType.CAFE
            )
        )
        addBuilding(
            BuildingObj(
                id = "huehue_gas", x = -334f, z = -196f, w = 11f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(-344f, -196f, 8.5f, ServiceKind.GAS, "Huehuetenango")
        signs += SignObj(-344f, -208f, 90f, SignKind.CITY_SIGN)
        lamps += LampObj(-372f, -208f); lamps += LampObj(-346f, -231f)
    }

    private fun buildChiquimula() {
        addBuilding(
            BuildingObj(
                id = "chiq_terminal", x = 404f, z = -66f, w = 18f, h = 6.8f, d = 12f,
                r = 0.88f, g = 0.90f, b = 0.94f, roofR = 0.12f, roofG = 0.48f, roofB = 0.52f,
                style = BuildingStyle.TERMINAL, explorable = true,
                displayName = "Terminal Oriente", doorOffsetX = 0f, doorOffsetZ = 6.6f,
                interiorType = InteriorType.TERMINAL_OFFICE
            )
        )
        addBuilding(
            BuildingObj(
                id = "chiq_t1", x = 356f, z = -68f, w = 14f, h = 22f, d = 14f,
                r = 0.80f, g = 0.84f, b = 0.88f, roofR = 0.24f, roofG = 0.34f, roofB = 0.42f,
                style = BuildingStyle.MODERN_TOWER
            )
        )
        addBuilding(
            BuildingObj(
                id = "chiq_gas", x = 356f, z = -16f, w = 11f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(356f, -26f, 8.5f, ServiceKind.GAS, "Chiquimula")
        addBuilding(
            BuildingObj(
                id = "chiq_work", x = 406f, z = -16f, w = 14f, h = 5.8f, d = 11f,
                r = 0.54f, g = 0.58f, b = 0.64f, roofR = 0.16f, roofG = 0.46f, roofB = 0.58f,
                style = BuildingStyle.WORKSHOP
            )
        )
        serviceZones += ServiceZone(394f, -22f, 8.5f, ServiceKind.WORKSHOP, "Chiquimula")
        signs += SignObj(368f, -28f, 0f, SignKind.CITY_SIGN)
        lamps += LampObj(392f, -28f); lamps += LampObj(368f, -51f)
    }

    private fun buildRetalhuleu() {
        addBuilding(
            BuildingObj(
                id = "reu_terminal", x = -344f, z = 414f, w = 18f, h = 6.2f, d = 12f,
                r = 0.92f, g = 0.90f, b = 0.84f, roofR = 0.14f, roofG = 0.52f, roofB = 0.36f,
                style = BuildingStyle.TERMINAL, explorable = true,
                displayName = "Terminal Pacífico Reu", doorOffsetX = 0f, doorOffsetZ = 6.6f,
                interiorType = InteriorType.TERMINAL_OFFICE
            )
        )
        addBuilding(
            BuildingObj(
                id = "reu_gas", x = -296f, z = 414f, w = 11f, h = 4.8f, d = 8f,
                r = 0.92f, g = 0.94f, b = 0.96f, roofR = 0.92f, roofG = 0.56f, roofB = 0.10f,
                style = BuildingStyle.GAS_STATION
            )
        )
        serviceZones += ServiceZone(-296f, 424f, 8.5f, ServiceKind.GAS, "Retalhuleu")
        addBuilding(
            BuildingObj(
                id = "reu_market", x = -294f, z = 468f, w = 14f, h = 5.4f, d = 10f,
                r = 0.94f, g = 0.72f, b = 0.42f, roofR = 0.62f, roofG = 0.28f, roofB = 0.16f,
                style = BuildingStyle.MARKET
            )
        )
        signs += SignObj(-308f, 428f, 0f, SignKind.CITY_SIGN)
        lamps += LampObj(-332f, 428f); lamps += LampObj(-306f, 452f)
    }

    private fun buildBusShelters() {
        // Every shelter sits cleanly on the grass verge / sidewalk WELL CLEAR of the asphalt lane!
        // Minimum clearance: roadHalfWidth + 5.2m away from road center AND >= 18m from intersections.
        busShelters += BusShelterObj(x = 24.0f, z = 12.6f, rotYDeg = 180f, label = "Parada Terminal Central", waitOffsetX = 0f, waitOffsetZ = -1.8f)
        busShelters += BusShelterObj(x = -26.0f, z = -12.6f, rotYDeg = 0f, label = "Parada Zona 10", waitOffsetX = 0f, waitOffsetZ = 1.8f)
        // Base Central de Buses entrance stop (south grass verge across from depot gate)
        busShelters += BusShelterObj(x = 122.0f, z = 12.8f, rotYDeg = 180f, label = "Parada Base de Flota", waitOffsetX = 0f, waitOffsetZ = -1.8f)
        // Antigua Guatemala (south grass verge of cobblestone avenue z=-40)
        busShelters += BusShelterObj(x = -162.0f, z = -28.6f, rotYDeg = 180f, label = "Parada Arco de Antigua", waitOffsetX = 0f, waitOffsetZ = -1.8f)
        // Lago de Atitlán (Panajachel east verge of x=-360)
        busShelters += BusShelterObj(x = -348.2f, z = 126.0f, rotYDeg = -90f, label = "Parada Muelle Atitlán", waitOffsetX = -1.8f, waitOffsetZ = 0f)
        // Escuintla (north verge of z=240)
        busShelters += BusShelterObj(x = 46.0f, z = 228.5f, rotYDeg = 0f, label = "Parada Autopista Sur", waitOffsetX = 0f, waitOffsetZ = 1.8f)
        // Frontera Pedro de Alvarado (north verge of z=310)
        busShelters += BusShelterObj(x = 196.0f, z = 298.5f, rotYDeg = 0f, label = "Parada Aduana Sur", waitOffsetX = 0f, waitOffsetZ = 1.8f)
        // Quetzaltenango (Xela north verge of z=280)
        busShelters += BusShelterObj(x = -196.0f, z = 268.2f, rotYDeg = 0f, label = "Parada Occidente Xela", waitOffsetX = 0f, waitOffsetZ = 1.8f)
        // Regional cities (all >= 5.2m clear of road edge!)
        busShelters += BusShelterObj(x = 134.0f, z = -271.5f, rotYDeg = 0f, label = "Parada Cobán Centro", waitOffsetX = 0f, waitOffsetZ = 1.8f)
        busShelters += BusShelterObj(x = -336.0f, z = -231.5f, rotYDeg = 0f, label = "Parada Huehuetenango", waitOffsetX = 0f, waitOffsetZ = 1.8f)
        busShelters += BusShelterObj(x = 404.0f, z = -51.5f, rotYDeg = 0f, label = "Parada Chiquimula", waitOffsetX = 0f, waitOffsetZ = 1.8f)
        busShelters += BusShelterObj(x = -292.0f, z = 428.5f, rotYDeg = 0f, label = "Parada Retalhuleu", waitOffsetX = 0f, waitOffsetZ = 1.8f)

        for (s in busShelters) {
            val isSide = abs(s.rotYDeg) == 90f
            colliders += BoxCollider(
                cx = s.x,
                cz = s.z,
                hw = if (isSide) 1.25f else 2.35f,
                hd = if (isSide) 2.35f else 1.25f
            )
        }
    }

    private fun tryAddHouse(x: Float, z: Float, rotYDeg: Float, scale: Float, kind: Int, minRoadClear: Float = 11.5f) {
        if (x in (depotMinX - 8f)..(depotMaxX + 8f) && z in (depotMinZ - 8f)..(depotMaxZ + 12f)) return
        if (x < lakeX + lakeW * 0.56f && x > lakeX - lakeW * 0.56f &&
            z > lakeZ - lakeD * 0.56f && z < lakeZ + lakeD * 0.56f
        ) return
        if (isTooCloseToRoadOrBuilding(x, z, minRoadClear)) return
        houses += HousePlacement(x, z, rotYDeg, scale, kind)
        val half = 6.2f * scale
        colliders += BoxCollider(x, z, half, half)
    }

    private fun buildNeighborhoodHouses() {
        // 1. Hand-crafted vibrant suburbs & playgrounds around Capital ring
        val curated = listOf(
            // Guatemala City outer neighborhoods
            HousePlacement(-84f, -38f, 90f, 0.85f, 1), // modern
            HousePlacement(-84f, 24f, 90f, 0.82f, 2),  // bungalow
            HousePlacement(-84f, 46f, 90f, 0.85f, 5),  // victorian
            HousePlacement(84f, 26f, -90f, 0.82f, 0),  // family
            HousePlacement(84f, 48f, -90f, 0.80f, 1),  // modern
            HousePlacement(28f, -82f, 0f, 0.88f, 1),   // modern
            HousePlacement(-28f, -82f, 0f, 0.82f, 5),  // victorian
            HousePlacement(34f, 82f, 180f, 0.82f, 2),  // bungalow
            HousePlacement(-34f, 82f, 180f, 0.80f, 15),// playground!
            // Antigua charming cottages & villas
            HousePlacement(-252f, -64f, 90f, 0.82f, 4), // stone cottage
            HousePlacement(-124f, -72f, 0f, 0.80f, 10), // villa
            HousePlacement(-162f, 30f, 180f, 0.82f, 0), // family
            HousePlacement(-204f, 30f, 180f, 0.84f, 5), // victorian
            // Panajachel / Lago Atitlán beach houses & A-frame cabins
            HousePlacement(-296f, 104f, -90f, 0.84f, 3),
            HousePlacement(-296f, 128f, -90f, 0.86f, 8),
            HousePlacement(-296f, 152f, -90f, 0.82f, 7),
            HousePlacement(-336f, 186f, 180f, 0.85f, 3),
            // Escuintla tropical homes
            HousePlacement(-56f, 260f, 90f, 0.84f, 3),
            HousePlacement(94f, 260f, -90f, 0.82f, 9),
            HousePlacement(22f, 302f, 180f, 0.85f, 15), // playground
            // Quetzaltenango mountain cabins & cottages
            HousePlacement(-292f, 304f, 90f, 0.84f, 4),
            HousePlacement(-146f, 304f, -90f, 0.84f, 7),
            HousePlacement(-222f, 348f, 180f, 0.85f, 5),
            // Cobán pine cabins
            HousePlacement(192f, -264f, -90f, 0.85f, 7),
            HousePlacement(192f, -296f, -90f, 0.85f, 8),
            HousePlacement(34f, -294f, 90f, 0.85f, 4),
            // Huehuetenango stone cottages
            HousePlacement(-434f, -240f, 90f, 0.85f, 4),
            HousePlacement(-434f, -206f, 90f, 0.85f, 7),
            // Chiquimula modern town houses
            HousePlacement(452f, -44f, -90f, 0.85f, 1),
            HousePlacement(452f, -12f, -90f, 0.85f, 2),
            HousePlacement(318f, -14f, 90f, 0.85f, 6),
            // Retalhuleu sunny bungalows
            HousePlacement(-396f, 444f, 90f, 0.84f, 3),
            HousePlacement(-244f, 472f, 180f, 0.84f, 2)
        )
        for (h in curated) {
            tryAddHouse(h.x, h.z, h.rotYDeg, h.scale, h.kind, minRoadClear = 9.5f)
        }

        // 2. Auto-populate houses along ALL highway corridors so the whole country feels lived-in!
        val rng = Random(2027)
        for (r in roads) {
            val dx = r.x2 - r.x1
            val dz = r.z2 - r.z1
            val len = sqrt(dx * dx + dz * dz)
            if (len < 36f) continue
            val nx = -dz / len
            val nz = dx / len
            val steps = (len / 44f).toInt().coerceIn(1, 3)
            val rotBase = (kotlin.math.atan2(dx.toDouble(), dz.toDouble()) * 180.0 / Math.PI).toFloat()
            for (s in 1..steps) {
                val t = s.toFloat() / (steps + 1)
                val bx = r.x1 + dx * t
                val bz = r.z1 + dz * t
                val side = if (rng.nextBoolean()) 1f else -1f
                val dist = r.width * 0.5f + 16.5f + rng.nextFloat() * 10f
                val hx = bx + nx * side * dist
                val hz = bz + nz * side * dist
                val kind = when {
                    hz < -180f -> listOf(4, 7, 8, 6)[rng.nextInt(4)]
                    hx < -250f && hz > 40f -> listOf(3, 8, 7, 2)[rng.nextInt(4)]
                    hz > 310f -> listOf(3, 2, 9, 6)[rng.nextInt(4)]
                    else -> listOf(0, 1, 2, 4, 5, 6, 9)[rng.nextInt(7)]
                }
                val rot = rotBase + if (side > 0f) -90f else 90f
                tryAddHouse(hx, hz, rot, 0.72f + rng.nextFloat() * 0.16f, kind, minRoadClear = 12.0f)
            }
        }
    }

    private fun buildHighwayProps() {
        val rng = Random(2026)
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
            if (abs(x - c.cx) < c.hw + minClear && abs(z - c.cz) < c.hd + minClear) {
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
        return sqrt(dx * dx + dz * dz)
    }

    /**
     * Converts an exact road-centerline polyline into smooth right-hand lane waypoints.
     * In OpenGL Y-up with forward = (sin(h), cos(h)), screen-right is (-fz, fx).
     */
    private fun offsetClosedLoop(nodes: List<Pair<Float, Float>>, laneOffset: Float): List<WaypointNode> {
        val n = nodes.size
        val result = ArrayList<WaypointNode>(n)
        for (i in 0 until n) {
            val prev = nodes[(i - 1 + n) % n]
            val cur = nodes[i]
            val next = nodes[(i + 1) % n]

            val dx1 = cur.first - prev.first
            val dz1 = cur.second - prev.second
            val l1 = sqrt(dx1 * dx1 + dz1 * dz1).coerceAtLeast(0.001f)
            val rx1 = -dz1 / l1
            val rz1 = dx1 / l1

            val dx2 = next.first - cur.first
            val dz2 = next.second - cur.second
            val l2 = sqrt(dx2 * dx2 + dz2 * dz2).coerceAtLeast(0.001f)
            val rx2 = -dz2 / l2
            val rz2 = dx2 / l2

            var ax = rx1 + rx2
            var az = rz1 + rz2
            val al = sqrt(ax * ax + az * az)
            if (al < 0.1f) {
                ax = rx2
                az = rz2
            } else {
                ax /= al
                az /= al
            }
            // Clamp miter factor so sharp corners stay strictly inside the asphalt road
            val dot = (ax * rx2 + az * rz2).coerceAtLeast(0.62f)
            val push = (laneOffset / dot).coerceAtMost(laneOffset * 1.45f)
            result += WaypointNode(cur.first + ax * push, cur.second + az * push)
        }
        return result
    }

    private fun buildTrafficLoops() {
        val lane = 3.05f

        // Loop 0: Capital Inner Ring (clockwise -> smooth city traffic!)
        val capitalCW = listOf(
            -60f to -60f, 0f to -60f, 60f to -60f,
            60f to 0f, 60f to 60f,
            0f to 60f, -60f to 60f,
            -60f to 0f
        )
        trafficLoops += offsetClosedLoop(capitalCW, lane)

        // Loop 1: Capital Inner Ring (counter-clockwise on opposite lane!)
        trafficLoops += offsetClosedLoop(capitalCW.reversed(), lane)

        // Loop 2: Grand West Highway — EVERY SINGLE road vertex (NO diagonal corner cuts!)
        val westLoop = listOf(
            0f to 0f,
            -60f to 0f,
            -120f to -20f,
            -180f to -40f,
            -180f to 10f,
            -250f to 55f,
            -310f to 80f,
            -360f to 120f,
            -360f to 165f,
            -320f to 235f,
            -220f to 280f,
            -170f to 280f,
            -80f to 260f,
            20f to 240f,
            10f to 150f,
            0f to 60f
        )
        trafficLoops += offsetClosedLoop(westLoop, lane)

        // Loop 3: Grand West Highway reversed
        trafficLoops += offsetClosedLoop(westLoop.reversed(), lane)

        // Loop 4: Northern Highlands Loop (exact vertices!)
        val northLoop = listOf(
            0f to 0f,
            0f to -60f,
            30f to -140f,
            75f to -205f,
            110f to -260f,
            55f to -260f,
            -70f to -255f,
            -220f to -240f,
            -360f to -220f,
            -360f to -170f,
            -300f to -120f,
            -225f to -80f,
            -180f to -85f,
            -180f to -40f,
            -120f to -20f,
            -60f to 0f
        )
        trafficLoops += offsetClosedLoop(northLoop, lane)

        // Loop 5: Eastern & Border Corridor (exact vertices!)
        val eastLoop = listOf(
            0f to 0f,
            60f to 0f,
            190f to 0f,
            285f to -18f,
            380f to -40f,
            380f to 12f,
            365f to 140f,
            325f to 240f,
            275f to 310f,
            210f to 310f,
            145f to 275f,
            75f to 240f,
            20f to 240f,
            10f to 150f,
            0f to 60f
        )
        trafficLoops += offsetClosedLoop(eastLoop, lane)

        // Loop 6: Pacific Coast Loop (Xela -> Retalhuleu -> Escuintla -> Xela)
        val southLoop = listOf(
            -220f to 280f,
            -265f to 355f,
            -320f to 440f,
            -260f to 440f,
            -135f to 420f,
            -15f to 365f,
            20f to 240f,
            -80f to 260f,
            -170f to 280f
        )
        trafficLoops += offsetClosedLoop(southLoop, lane)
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
                val dist = sqrt(distSq)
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

fun circlePoint(cx: Float, cz: Float, r: Float, angleRad: Float): Pair<Float, Float> {
    return Pair(cx + cos(angleRad) * r, cz + sin(angleRad) * r)
}
