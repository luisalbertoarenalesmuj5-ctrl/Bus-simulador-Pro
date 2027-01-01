package com.example.engine.world

import com.example.data.model.ActiveMissionState
import com.example.data.model.BusSpec
import com.example.data.model.CameraMode
import com.example.data.model.Gear
import com.example.data.model.HudSnapshot
import com.example.data.model.InteractionKind
import com.example.data.model.InteractionPrompt
import com.example.data.model.InteriorTheme
import com.example.data.model.PlayerMode
import com.example.data.model.SimSettings
import com.example.data.model.WeatherType
import com.example.engine.audio.SimAudioEngine
import com.example.engine.gl.VecMath
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

interface SimulationCallbacks {
    fun onMissionBoarded(count: Int)
    fun onMissionCompleted(mission: ActiveMissionState, netReward: Int, bonusTip: Int)
    fun onSpendRequest(cost: Int, onApproved: () -> Unit)
    fun onBannerMessage(message: String)
    fun onConditionPersist(busId: String, fuelRatio: Float, damageRatio: Float)
    fun onTicketDeskOpened()
    fun onGarageOpened()
    fun onFareCollected(amount: Int, passengerCount: Int)
}

/**
 * Core deterministic physics & open-world simulation state for Bus Simulator Pro.
 * Runs inside the GL render loop with clamped dt for smooth stability on any device.
 */
class SimWorldSimulation(
    val world: GuatemalaWorld,
    val controls: SimControls,
    val audio: SimAudioEngine,
    private val callbacks: SimulationCallbacks
) {
    @Volatile var settings: SimSettings = SimSettings()
    @Volatile var activeBusSpec: BusSpec? = null
    @Volatile var busPrimaryHex: String = "#18C5B8"
    @Volatile var busAccentHex: String = "#F5F7FA"
    @Volatile var interiorTheme: InteriorTheme = InteriorTheme.CLASSIC
    @Volatile var engineLevel: Int = 1
    @Volatile var brakeLevel: Int = 1
    @Volatile var activeMission: ActiveMissionState? = null
    @Volatile var fleetColors: Map<String, String> = emptyMap()
    @Volatile var isPlaying: Boolean = false
    @Volatile var isPaused: Boolean = false

    // Bus physical state (starts cleanly in right-hand lane facing north toward Terminal Central)
    var busX: Float = 3.1f
    var busZ: Float = 24f
    var busHeadingRad: Float = Math.PI.toFloat()
    var speedMs: Float = 0f
    var steerVisual: Float = 0f
    var wheelSpinRad: Float = 0f
    var bodyPitchDeg: Float = 0f
    var bodyRollDeg: Float = 0f
    var suspHeaveY: Float = 0f
    private var suspHeaveVel: Float = 0f
    private var bodyPitchVel: Float = 0f
    private var bodyRollVel: Float = 0f
    var wheelJounceFrontL: Float = 0f
    var wheelJounceFrontR: Float = 0f
    var wheelJounceRearL: Float = 0f
    var wheelJounceRearR: Float = 0f
    var steerAngleLeftDeg: Float = 0f
    var steerAngleRightDeg: Float = 0f
    var throttleSmoothed: Float = 0f
    var brakeSmoothed: Float = 0f
    var brakeLightsActive: Boolean = false
    var roadSlopeDeg: Float = 0f
    var roadSurfaceRoughness: Float = 0f
    private var roadBumpPhase: Float = 0f
    var camLagOffset: Float = 0f
    var fuelRatio: Float = 0.92f
    var damageRatio: Float = 0f
    var gear: Gear = Gear.D
    var rpmRatio: Float = 0.16f

    // Bus systems
    var lightsOn: Boolean = false
    var leftSignal: Boolean = false
    var rightSignal: Boolean = false
    var hazardsOn: Boolean = false
    var doorOpen: Boolean = false
    var doorAnim: Float = 0f
    var wipersOn: Boolean = false
    var wiperPhase: Float = 0f
    private var blinkTimer = 0f
    var signalBlinkOn = false
    private var signalTurnAccum = 0f
    private var prevBusHeadingRad = Math.PI.toFloat()
    var cameraShake: Float = 0f
    var cobbleVib: Float = 0f
    private var doorWarnCooldown = 0f
    private var nightLightsHinted = false
    private var lowFuelWarned = false

    // Synchronized traffic lights clock
    var trafficLightClock: Float = 0f

    // Driver 3D human character state (separate camera yaw fixes uncontrollable spinning!)
    var playerMode: PlayerMode = PlayerMode.DRIVING
    var playerX: Float = 6.5f
    var playerZ: Float = 24f
    var playerHeadingRad: Float = 0f
    var onFootCamYaw: Float = Math.PI.toFloat()
    var playerWalkPhase: Float = 0f
    var playerSpeed: Float = 0f
    var energyRatio: Float = 1f
    var activeBuilding: BuildingObj? = null
    var interiorX: Float = 0f
    var interiorZ: Float = 3.2f

    // Camera state
    var cameraMode: CameraMode = CameraMode.CHASE
    var camYawOffset: Float = 0f
    var camPitchDeg: Float = 11f

    // Environment
    var timeOfDay: Float = 10.5f
    var autoTime: Boolean = true
    var weather: WeatherType = WeatherType.SUNNY
    var lightningFlash: Float = 0f
    private var lightningTimer: Float = 8f

    // World life
    val traffic = mutableListOf<TrafficVehicle>()
    val pedestrians = mutableListOf<PedestrianNpc>()
    val boardingPassengers = mutableListOf<PassengerActor>()
    val animals = mutableListOf<AnimalNpc>()
    val rainDrops = mutableListOf<RainDrop>()
    private val pedRng = Random(420)
    private var unloadBurstTimer: Float = 0f
    private var unloadSpawnedCount: Int = 0
    private var unloadTargetCount: Int = 0
    private var unloadOriginX: Float = 0f
    private var unloadOriginZ: Float = 0f

    // Persistent seated passenger count rendered visibly inside the bus cabin!
    var seatedPassengersCount: Int = 4

    // Ayudante (cobrador) & driver-in-bus-aisle fare collection system
    var hasAyudante: Boolean = true
    var inBusAisle: Boolean = false
    var aisleZ: Float = 1.8f
    var ayudanteZ: Float = 1.2f
    private var ayudanteDir: Float = -1f
    var ayudantePhase: Float = 0f
    private var ayudanteFareTimer: Float = 3.2f
    private var ayudanteCalloutTimer: Float = 0f
    var ayudanteCallout: String = ""
    var uncollectedFares: Int = 4
    var faresCollected: Int = 0
    var fareEarnedQ: Int = 0
    private val ayudanteLines = listOf(
        "¡Pasaje por favor!",
        "¡Con cuidado al subir!",
        "¡Directo por la CA-1!",
        "¡Pase adelante que hay lugar!",
        "¡Bajan en la próxima parada!"
    )
    private var ayudanteLineIdx = 0

    // Real Cummins ISB 6.7 / DT466 diesel engine bay inspection & Jake Brake state
    var hoodOpen: Boolean = false
    var hoodOpenAnim: Float = 0f
    var jakeBrakeOn: Boolean = false
    var engineTempC: Float = 86f
    var turboBoostBar: Float = 0f
    var engineFanPhase: Float = 0f

    // Authentic Guatemalan highway challenge state
    var challengeTitle: String = ""
    var challengeLimitKmh: Int = 0
    var challengeTimeLeftSec: Float = 0f
    var challengeStars: Int = 3
    var challengeViolations: Int = 0
    private var overspeedAccum: Float = 0f
    private var challengeTimeoutWarned: Boolean = false

    // Live accidents & emergency response (Police + Ambulance!)
    val activeAccidents = mutableListOf<AccidentEvent>()
    private var nextAccidentId = 1

    // Dynamic feedback
    var statusBanner: String = ""
    private var bannerTimer: Float = 0f
    var boardingCount: Int = 0
    private var boardingTimer: Float = 0f
    var prompt: InteractionPrompt = InteractionPrompt()
    var borderGateOpenAnim: Float = 0f
    private var persistTimer: Float = 0f
    private var frameCounter: Int = 0
    private var fpsTimer: Float = 0f
    var currentFps: Int = 60
    private var impactCooldown: Float = 0f

    init {
        spawnTraffic()
        spawnPedestrians()
        spawnAnimals()
        spawnRain()
    }

    fun trafficLightPhase(signalId: String): TrafficLightPhase {
        val def = world.trafficSignals.firstOrNull { it.id == signalId }
        val offset = def?.phaseOffsetSec ?: 0f
        val cycle = ((trafficLightClock + offset) % 22f + 22f) % 22f
        return when {
            cycle < 8.5f -> TrafficLightPhase.NS_GREEN
            cycle < 11.0f -> TrafficLightPhase.NS_YELLOW
            cycle < 19.5f -> TrafficLightPhase.EW_GREEN
            else -> TrafficLightPhase.EW_YELLOW
        }
    }

    fun canPedestrianCross(signalId: String, roadAxis: String): Boolean {
        val phase = trafficLightPhase(signalId)
        return when (roadAxis) {
            "NS" -> phase == TrafficLightPhase.EW_GREEN // Cars on NS road have RED!
            else -> phase == TrafficLightPhase.NS_GREEN // Cars on EW road have RED!
        }
    }

    /** Remaining seconds of safe WALK green phase for synchronized pedestrian countdown signals. */
    fun pedestrianGreenRemainingSec(signalId: String, roadAxis: String): Float {
        val def = world.trafficSignals.firstOrNull { it.id == signalId }
        val offset = def?.phaseOffsetSec ?: 0f
        val cycle = ((trafficLightClock + offset) % 22f + 22f) % 22f
        return when (roadAxis) {
            "NS" -> if (cycle in 11.0f..19.5f) (19.5f - cycle) else 0f
            else -> if (cycle < 8.5f) (8.5f - cycle) else 0f
        }
    }

    private fun spawnTraffic() {
        val rng = Random(91)
        val palette = listOf(
            floatArrayOf(0.86f, 0.22f, 0.20f),
            floatArrayOf(0.18f, 0.45f, 0.80f),
            floatArrayOf(0.88f, 0.88f, 0.90f),
            floatArrayOf(0.24f, 0.28f, 0.34f),
            floatArrayOf(0.92f, 0.62f, 0.14f),
            floatArrayOf(0.20f, 0.60f, 0.42f),
            floatArrayOf(0.56f, 0.24f, 0.68f)
        )
        world.trafficLoops.forEachIndexed { loopIdx, loop ->
            // Balanced urban vs highway density keeping Android FPS rock-solid (~40 total active vehicles)
            val count = when (loopIdx) {
                0, 1 -> 6 // Lively capital city inner loops
                2, 3 -> 5 // West / Antigua corridors
                else -> 5 // Highland & regional loops
            }
            for (i in 0 until count) {
                val wpIdx = (i * loop.size / count) % loop.size
                val nextIdx = (wpIdx + 1) % loop.size
                val a = loop[wpIdx]
                val b = loop[nextIdx]
                val t = 0.2f + rng.nextFloat() * 0.25f
                val x = VecMath.lerp(a.x, b.x, t)
                val z = VecMath.lerp(a.z, b.z, t)
                val heading = VecMath.headingFromDelta(b.x - a.x, b.z - a.z)
                val isHighway = loopIdx >= 2
                val kind = when {
                    loopIdx == 0 && i == 1 -> TrafficKind.POLICE
                    loopIdx == 1 && i == 2 -> TrafficKind.AMBULANCE
                    loopIdx == 2 && i == 2 -> TrafficKind.FIRE_TRUCK
                    loopIdx == 5 && i == 1 -> TrafficKind.POLICE
                    loopIdx <= 1 && i == 0 -> TrafficKind.URBAN_BUS
                    isHighway && i == 0 -> TrafficKind.COACH_BUS
                    i == 3 && (loopIdx % 2 == 0) -> TrafficKind.MOTORCYCLE
                    i == 4 && (loopIdx % 2 == 1) -> TrafficKind.MOTORCYCLE
                    i == 2 && loopIdx <= 1 -> TrafficKind.MOTORCYCLE
                    i == 4 -> TrafficKind.COMMERCIAL_VAN
                    i == 1 && isHighway -> TrafficKind.TRUCK
                    i % 4 == 0 -> TrafficKind.TRUCK
                    i % 3 == 0 -> TrafficKind.PICKUP
                    i % 2 == 0 -> TrafficKind.MICROBUS
                    else -> TrafficKind.SEDAN
                }
                val col = when (kind) {
                    TrafficKind.POLICE -> floatArrayOf(0.10f, 0.24f, 0.46f)
                    TrafficKind.AMBULANCE -> floatArrayOf(0.95f, 0.95f, 0.96f)
                    TrafficKind.FIRE_TRUCK -> floatArrayOf(0.82f, 0.12f, 0.12f)
                    TrafficKind.URBAN_BUS -> floatArrayOf(0.10f, 0.72f, 0.66f)
                    TrafficKind.COACH_BUS -> floatArrayOf(0.12f, 0.44f, 0.78f)
                    TrafficKind.COMMERCIAL_VAN -> floatArrayOf(0.92f, 0.93f, 0.95f)
                    else -> palette[rng.nextInt(palette.size)]
                }
                val weight = when (kind) {
                    TrafficKind.MOTORCYCLE -> 0.35f
                    TrafficKind.SEDAN -> 1.0f
                    TrafficKind.POLICE, TrafficKind.PICKUP -> 1.15f
                    TrafficKind.COMMERCIAL_VAN, TrafficKind.AMBULANCE -> 1.32f
                    TrafficKind.MICROBUS -> 1.45f
                    TrafficKind.URBAN_BUS -> 2.0f
                    TrafficKind.COACH_BUS -> 2.1f
                    TrafficKind.TRUCK, TrafficKind.FIRE_TRUCK -> 2.25f
                }
                val maxSpd = when (kind) {
                    TrafficKind.MOTORCYCLE -> 14.5f
                    TrafficKind.POLICE, TrafficKind.AMBULANCE -> 14.0f
                    TrafficKind.TRUCK, TrafficKind.FIRE_TRUCK -> 9.8f
                    TrafficKind.URBAN_BUS -> 10.6f
                    TrafficKind.COACH_BUS -> 12.2f
                    TrafficKind.COMMERCIAL_VAN, TrafficKind.MICROBUS -> 11.8f
                    else -> 13.0f
                }
                traffic += TrafficVehicle(
                    kind = kind,
                    loopIndex = loopIdx,
                    waypointIndex = nextIdx,
                    x = x,
                    z = z,
                    headingRad = heading,
                    speed = maxSpd * 0.68f,
                    maxSpeed = maxSpd,
                    r = col[0], g = col[1], b = col[2],
                    weightClass = weight
                )
            }
        }
    }

    private fun spawnPedestrians() {
        val rng = Random(77)
        val shirts = listOf(
            floatArrayOf(0.18f, 0.62f, 0.72f),
            floatArrayOf(0.88f, 0.36f, 0.28f),
            floatArrayOf(0.95f, 0.72f, 0.22f),
            floatArrayOf(0.28f, 0.56f, 0.38f),
            floatArrayOf(0.76f, 0.32f, 0.58f)
        )
        // Spawn pedestrians strictly ON concrete sidewalks!
        val sidewalks = world.sidewalks
        if (sidewalks.isNotEmpty()) {
            sidewalks.forEachIndexed { swIdx, sw ->
                val dx = sw.x2 - sw.x1
                val dz = sw.z2 - sw.z1
                val len = sqrt(dx * dx + dz * dz)
                if (len < 16f) return@forEachIndexed
                val countOnSw = if (sw.cityId == "guatemala_city" && swIdx < 12) 2 else if (swIdx % 2 == 0) 1 else 0
                for (k in 0 until countOnSw) {
                    val t = if (countOnSw == 1) 0.25f + rng.nextFloat() * 0.5f else (0.2f + k * 0.5f)
                    val px = VecMath.lerp(sw.x1, sw.x2, t)
                    val pz = VecMath.lerp(sw.z1, sw.z2, t)
                    if (world.roadClearance(px, pz) < 1.0f) continue
                    val dir = if (rng.nextBoolean()) 1 else -1
                    val pick = (swIdx + k * 3) % 12
                    val variant: Int
                    val demo: HumanDemographic
                    val cruise: Float
                    val scaleF: Float
                    when (pick) {
                        0 -> { variant = 1; demo = HumanDemographic.ADULT; cruise = 1.55f + rng.nextFloat() * 0.35f; scaleF = 1.0f }
                        1 -> { variant = 12; demo = HumanDemographic.SENIOR; cruise = 1.05f + rng.nextFloat() * 0.25f; scaleF = 0.96f } // grandfather_with_cane
                        2 -> { variant = 2; demo = HumanDemographic.ADULT; cruise = 1.65f + rng.nextFloat() * 0.30f; scaleF = 1.02f }
                        3 -> { variant = 7; demo = HumanDemographic.YOUTH; cruise = 3.35f + rng.nextFloat() * 0.50f; scaleF = 0.97f } // runner_woman
                        4 -> { variant = 13; demo = HumanDemographic.SENIOR; cruise = 1.12f + rng.nextFloat() * 0.22f; scaleF = 0.97f } // retired_gardener
                        5 -> { variant = 5; demo = HumanDemographic.ADULT; cruise = 1.60f + rng.nextFloat() * 0.30f; scaleF = 1.0f }
                        6 -> { variant = 0; demo = HumanDemographic.YOUTH; cruise = 1.92f + rng.nextFloat() * 0.28f; scaleF = 0.98f }
                        7 -> { variant = 4; demo = HumanDemographic.ADULT; cruise = 1.62f + rng.nextFloat() * 0.28f; scaleF = 1.0f }
                        8 -> { variant = 15; demo = HumanDemographic.SENIOR; cruise = 1.08f + rng.nextFloat() * 0.20f; scaleF = 0.95f } // old_man
                        9 -> { variant = 6; demo = HumanDemographic.ADULT; cruise = 1.52f + rng.nextFloat() * 0.25f; scaleF = 1.02f }
                        10 -> { variant = 1; demo = HumanDemographic.YOUTH; cruise = 1.88f + rng.nextFloat() * 0.26f; scaleF = 0.96f }
                        else -> { variant = 0; demo = HumanDemographic.ADULT; cruise = 1.58f + rng.nextFloat() * 0.30f; scaleF = 1.0f }
                    }
                    val s = shirts[rng.nextInt(shirts.size)]
                    val tx = if (dir > 0) sw.x2 else sw.x1
                    val tz = if (dir > 0) sw.z2 else sw.z1
                    val parentPed = PedestrianNpc(
                        x = px,
                        z = pz,
                        headingRad = VecMath.headingFromDelta(tx - px, tz - pz),
                        homeX = px,
                        homeZ = pz,
                        walkPhase = rng.nextFloat() * 6.28f,
                        walkAngle = 0f,
                        shirtR = s[0], shirtG = s[1], shirtB = s[2],
                        isOfficer = false,
                        variant = variant,
                        targetX = tx,
                        targetZ = tz,
                        currentSpeed = cruise * 0.6f,
                        cruiseSpeed = cruise,
                        pauseTimer = rng.nextFloat() * 1.2f,
                        sidewalkIndex = swIdx,
                        sidewalkDir = dir,
                        walkState = PedestrianWalkState.ON_SIDEWALK,
                        demographic = demo,
                        garmentTintIdx = (swIdx * 3 + k + 1) % 8,
                        scaleFactor = scaleF
                    )
                    pedestrians += parentPed
                    // Pair selected adults cleanly with an accompanying child on the same sidewalk!
                    if (demo == HumanDemographic.ADULT && (swIdx % 4 == 0) && k == 0 && len > 20f) {
                        val sDirX = dx / len
                        val sDirZ = dz / len
                        val childX = px - sDirX * dir * 1.05f
                        val childZ = pz - sDirZ * dir * 1.05f
                        if (world.roadClearance(childX, childZ) >= 1.2f) {
                            pedestrians += PedestrianNpc(
                                x = childX,
                                z = childZ,
                                headingRad = parentPed.headingRad,
                                homeX = childX,
                                homeZ = childZ,
                                walkPhase = rng.nextFloat() * 6.28f,
                                walkAngle = 0f,
                                shirtR = 0.96f, shirtG = 0.42f, shirtB = 0.24f,
                                isOfficer = false,
                                variant = 14, // child.glb (native 1.32m rig!)
                                targetX = tx,
                                targetZ = tz,
                                currentSpeed = cruise * 0.6f,
                                cruiseSpeed = cruise,
                                pauseTimer = parentPed.pauseTimer,
                                sidewalkIndex = swIdx,
                                sidewalkDir = dir,
                                walkState = PedestrianWalkState.ON_SIDEWALK,
                                demographic = HumanDemographic.CHILD,
                                garmentTintIdx = (swIdx + 2) % 8,
                                scaleFactor = 0.96f,
                                companionOf = parentPed
                            )
                        }
                    }
                }
            }
        }

        // Fixed border checkpoint officer on sidewalk clear of traffic lane
        var officerX = 224f
        var officerZ = 299f
        if (world.roadClearance(officerX, officerZ) < 1.2f) {
            officerX += 3.5f
            officerZ += 2.0f
        }
        pedestrians += PedestrianNpc(
            x = officerX, z = officerZ, headingRad = 0f,
            homeX = officerX, homeZ = officerZ, walkPhase = 0f, walkAngle = 0f,
            shirtR = 0.14f, shirtG = 0.24f, shirtB = 0.34f,
            isOfficer = true, variant = 3, cruiseSpeed = 0f
        )

        // Dedicated terminal travelers walking between ticket booths, doorways & shelters!
        val terminalHubs = listOf(
            Triple(24f, -18.5f, 4),   // Terminal Central Guatemala plaza
            Triple(-220f, 263.5f, 3), // Terminal de Occidente Xela
            Triple(130f, -26f, 2)     // Base Central de Buses yard walkway
        )
        for ((hubIdx, hub) in terminalHubs.withIndex()) {
            val (hx, hz, tCount) = hub
            for (ti in 0 until tCount) {
                val tx = hx + (ti - tCount * 0.5f) * 3.2f
                val tz = hz + (if (ti % 2 == 0) 1.4f else -1.2f)
                if (hx < 90f && world.roadClearance(tx, tz) < 1.3f) continue
                val demo = when ((hubIdx + ti) % 4) {
                    0 -> HumanDemographic.ADULT
                    1 -> HumanDemographic.SENIOR
                    2 -> HumanDemographic.YOUTH
                    else -> HumanDemographic.ADULT
                }
                val v = when ((hubIdx * 3 + ti) % 7) {
                    0 -> 1
                    1 -> 12
                    2 -> 0
                    3 -> 5
                    4 -> 13
                    5 -> 2
                    else -> 15
                }
                val spd = when (demo) {
                    HumanDemographic.SENIOR -> 1.08f + rng.nextFloat() * 0.18f
                    HumanDemographic.YOUTH -> 1.85f + rng.nextFloat() * 0.22f
                    else -> 1.50f + rng.nextFloat() * 0.25f
                }
                val s = shirts[(hubIdx + ti) % shirts.size]
                pedestrians += PedestrianNpc(
                    x = tx, z = tz,
                    headingRad = rng.nextFloat() * 6.28f,
                    homeX = tx, homeZ = tz,
                    walkPhase = rng.nextFloat() * 6.28f,
                    walkAngle = 0f,
                    shirtR = s[0], shirtG = s[1], shirtB = s[2],
                    variant = v,
                    targetX = hx + (rng.nextFloat() - 0.5f) * 14f,
                    targetZ = hz + (rng.nextFloat() - 0.5f) * 4.5f,
                    currentSpeed = spd * 0.5f,
                    cruiseSpeed = spd,
                    pauseTimer = rng.nextFloat() * 1.6f,
                    walkState = PedestrianWalkState.TERMINAL_WALK,
                    demographic = demo,
                    garmentTintIdx = (hubIdx * 2 + ti + 1) % 8,
                    scaleFactor = if (demo == HumanDemographic.SENIOR) 0.96f else 1.0f,
                    isTerminalWalker = true,
                    terminalCenterX = hx,
                    terminalCenterZ = hz
                )
            }
        }
    }

    private fun spawnAnimals() {
        val rng = Random(55)
        val spots = listOf(
            Pair(-95f, 20f), Pair(-280f, 35f), Pair(-120f, 220f), Pair(80f, 195f),
            Pair(50f, -180f), Pair(-240f, -200f), Pair(310f, 80f), Pair(-180f, 390f)
        )
        spots.forEach { (sx, sz) ->
            for (i in 0 until 2) {
                animals += AnimalNpc(
                    x = sx + rng.nextFloat() * 14f,
                    z = sz + rng.nextFloat() * 14f,
                    headingRad = rng.nextFloat() * 6.28f,
                    homeX = sx,
                    homeZ = sz,
                    phase = rng.nextFloat() * 6.28f,
                    isCow = i == 0
                )
            }
        }
    }

    private fun spawnRain() {
        val rng = Random(303)
        for (i in 0 until 280) {
            rainDrops += RainDrop(
                x = (rng.nextFloat() - 0.5f) * 44f,
                y = rng.nextFloat() * 22f,
                z = (rng.nextFloat() - 0.5f) * 44f,
                speed = 24f + rng.nextFloat() * 10f
            )
        }
    }

    fun applyBusState(spec: BusSpec, primary: String, accent: String, theme: InteriorTheme, engLvl: Int, brkLvl: Int, fuel: Float, damage: Float) {
        activeBusSpec = spec
        busPrimaryHex = primary
        busAccentHex = accent
        interiorTheme = theme
        engineLevel = engLvl
        brakeLevel = brkLvl
        fuelRatio = fuel.coerceIn(0.05f, 1f)
        damageRatio = damage.coerceIn(0f, 1f)
    }

    fun teleportToCity(cityId: String) {
        val c = world.cities.firstOrNull { it.id == cityId } ?: return
        if (cityId == "base_buses") {
            busX = 130f
            busZ = -18f
            busHeadingRad = Math.PI.toFloat()
        } else {
            busX = c.x + 3.1f
            busZ = c.z + 18f
            busHeadingRad = if (cityId == "antigua") (-Math.PI / 2).toFloat() else Math.PI.toFloat()
        }
        speedMs = 0f
        playerMode = PlayerMode.DRIVING
        activeBuilding = null
        showBanner("Ubicado en ${c.name}")
    }

    fun startMission(mission: ActiveMissionState) {
        activeMission = mission
        boardingCount = 0
        seatedPassengersCount = 0
        boardingTimer = 0f
        // Pull up nicely along the curb beside the nearest shelter off the intersection
        val shelter = world.busShelters.minByOrNull { VecMath.dist2D(mission.originCity.x, mission.originCity.z, it.x, it.z) }
        if (shelter != null && VecMath.dist2D(mission.originCity.x, mission.originCity.z, shelter.x, shelter.z) < 50f) {
            val isSide = abs(shelter.rotYDeg) == 90f
            if (isSide) {
                busX = shelter.x - 7.0f
                busZ = shelter.z
                busHeadingRad = 0f
            } else {
                busX = shelter.x
                busZ = shelter.z + (if (shelter.z >= 0f) -7.5f else 7.5f)
                busHeadingRad = (if (shelter.z >= 0f) Math.PI * 0.5 else -Math.PI * 0.5).toFloat()
            }
        } else {
            busX = mission.originCity.x + 3.1f
            busZ = mission.originCity.z + 18f
            busHeadingRad = Math.PI.toFloat()
        }
        speedMs = 0f
        playerMode = PlayerMode.DRIVING
        inBusAisle = false
        aisleZ = 1.8f
        uncollectedFares = mission.contract.passengers.coerceAtLeast(4)
        activeBuilding = null
        doorOpen = true
        activateChallengeForMission(mission)
        spawnWaitingPassengers(mission.originCity.x, mission.originCity.z, mission.contract.passengers)
        audio.triggerDoorHiss()
        showBanner("Desafío GT activo: ${mission.contract.title} (Máx ${challengeLimitKmh} km/h)")
    }

    private fun activateChallengeForMission(mission: ActiveMissionState) {
        challengeTitle = mission.contract.title
        challengeLimitKmh = when {
            mission.originCity.id == "antigua" || mission.destinationCity.id == "antigua" -> 55
            mission.contract.difficulty == "Fácil" -> 65
            mission.contract.difficulty == "Media" -> 75
            else -> 85
        }
        challengeTimeLeftSec = (mission.contract.estMinutes * 60f + 45f).coerceIn(150f, 660f)
        challengeStars = 3
        challengeViolations = 0
        overspeedAccum = 0f
        challengeTimeoutWarned = false
    }

    fun startQuickHighwayChallenge(mission: ActiveMissionState) {
        startMission(mission)
        cameraMode = CameraMode.COCKPIT
        showBanner("¡En carretera CA-1! Máx ${challengeLimitKmh} km/h • 3⭐ sin choques")
    }

    fun toggleAyudante() {
        hasAyudante = !hasAyudante
        if (hasAyudante) {
            ayudanteFareTimer = 2.0f
            ayudanteCallout = "¡Presente patrón, ya cobro el pasaje!"
            ayudanteCalloutTimer = 4.0f
            showBanner("Ayudante a bordo • Cobrando pasajes automáticamente")
        } else {
            ayudanteCallout = ""
            ayudanteCalloutTimer = 0f
            showBanner("Sin ayudante • Pasa al pasillo para cobrar")
        }
    }

    fun toggleBusAisle() {
        if (playerMode != PlayerMode.DRIVING) return
        inBusAisle = !inBusAisle
        if (inBusAisle) {
            aisleZ = 1.6f
            camYawOffset = 0f
            camPitchDeg = 4f
            if (abs(speedMs) > 0.5f) {
                showBanner("Frenando para pasar al pasillo...")
            } else {
                showBanner("En el pasillo • Camina y cobra los pasajes")
            }
        } else {
            camYawOffset = 0f
            camPitchDeg = 11f
            showBanner("De vuelta al volante")
        }
    }

    fun toggleHood() {
        hoodOpen = !hoodOpen
        audio.triggerSignalClick()
        if (hoodOpen) {
            inBusAisle = false
            camYawOffset = 0f
            showBanner("Capó abierto • Motor diésel Cummins ISB 6.7 / DT466 I6")
        } else {
            showBanner("Capó cerrado")
        }
    }

    fun toggleJakeBrake() {
        jakeBrakeOn = !jakeBrakeOn
        audio.triggerSignalClick()
        showBanner(
            if (jakeBrakeOn) "Freno de motor (Jake Brake) ACTIVADO"
            else "Freno de motor desactivado"
        )
    }

    fun collectManualFare() {
        if (uncollectedFares <= 0) {
            showBanner("Todos los pasajeros ya pagaron su boleto")
            return
        }
        val fare = if (challengeLimitKmh >= 75) 10 else 8
        uncollectedFares = (uncollectedFares - 1).coerceAtLeast(0)
        faresCollected++
        fareEarnedQ += fare
        audio.triggerChime()
        callbacks.onFareCollected(fare, 1)
        showBanner("¡Pasaje cobrado! +Q$fare ($uncollectedFares pendientes)")
    }

    private fun spawnWaitingPassengers(cx: Float, cz: Float, count: Int) {
        boardingPassengers.clear()
        val visualCount = count.coerceIn(3, 8)
        val shelter = world.busShelters.minByOrNull { VecMath.dist2D(cx, cz, it.x, it.z) }
        val baseX = (shelter?.x ?: (cx + 12f)) + (shelter?.waitOffsetX ?: 0f)
        val baseZ = (shelter?.z ?: (cz + 12f)) + (shelter?.waitOffsetZ ?: 0f)
        val sideX = if (shelter != null && abs(shelter.rotYDeg) == 90f) 0f else 1f
        val sideZ = if (shelter != null && abs(shelter.rotYDeg) == 90f) 1f else 0f

        for (i in 0 until visualCount) {
            val (variant, demo, walkSpd, scaleF) = when (i % 8) {
                0 -> Quad(1, HumanDemographic.ADULT, 1.72f, 1.0f)    // adult woman
                1 -> Quad(14, HumanDemographic.CHILD, 1.85f, 0.96f)  // child paired right behind adult!
                2 -> Quad(12, HumanDemographic.SENIOR, 1.18f, 0.97f) // grandfather with cane
                3 -> Quad(0, HumanDemographic.YOUTH, 2.02f, 0.98f)   // young man
                4 -> Quad(5, HumanDemographic.ADULT, 1.76f, 1.0f)    // business woman
                5 -> Quad(13, HumanDemographic.SENIOR, 1.22f, 0.97f) // retired gardener senior
                6 -> Quad(2, HumanDemographic.ADULT, 1.80f, 1.02f)   // business man
                else -> Quad(15, HumanDemographic.SENIOR, 1.20f, 0.95f) // older man
            }
            // Orderly queue lined up cleanly along the shelter edge with subtle natural human offset
            val jitter = ((i % 3) - 1) * 0.14f
            val row = (i / 5) * 0.95f
            val col = (i % 5) * 0.98f - 1.9f
            var qx = baseX + sideX * col + sideZ * (row + jitter)
            var qz = baseZ + sideZ * col - sideX * (row + jitter)
            if (world.roadClearance(qx, qz) < 1.15f) {
                qx = baseX + sideX * (i * 0.72f - 1.2f)
                qz = baseZ + sideZ * (i * 0.72f - 1.2f)
            }
            boardingPassengers += PassengerActor(
                x = qx,
                y = 0.02f,
                z = qz,
                headingRad = VecMath.headingFromDelta(busX - qx, busZ - qz),
                walkPhase = pedRng.nextFloat() * 6.28f,
                speed = 0f,
                variant = variant,
                stage = PassengerStage.WAITING_AT_STOP,
                queueIndex = i,
                maxWalkSpeed = walkSpd,
                demographic = demo,
                garmentTintIdx = (i * 3 + 1) % 8,
                scaleFactor = scaleF,
                expression = if (demo == HumanDemographic.YOUTH || demo == HumanDemographic.CHILD) FacialExpression.FRIENDLY else FacialExpression.NEUTRAL
            )
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun busDoorWorldPos(outsideOffset: Float): Pair<Float, Float> {
        val rightX = -cos(busHeadingRad)
        val rightZ = sin(busHeadingRad)
        val fwdX = sin(busHeadingRad)
        val fwdZ = cos(busHeadingRad)
        return Pair(
            busX + fwdX * 3.1f + rightX * outsideOffset,
            busZ + fwdZ * 3.1f + rightZ * outsideOffset
        )
    }

    private fun triggerDisembarkAnimation(destX: Float, destZ: Float, passengerCount: Int) {
        boardingPassengers.clear()
        unloadTargetCount = passengerCount.coerceIn(3, 8)
        unloadSpawnedCount = 0
        unloadBurstTimer = 0.01f
        val shelter = world.busShelters.minByOrNull { VecMath.dist2D(destX, destZ, it.x, it.z) }
        unloadOriginX = shelter?.x ?: (destX + 12f)
        unloadOriginZ = shelter?.z ?: (destZ + 12f)
    }

    fun showBanner(msg: String) {
        statusBanner = msg
        bannerTimer = 4.2f
        callbacks.onBannerMessage(msg)
    }

    fun toggleLights() {
        lightsOn = !lightsOn
        audio.triggerSignalClick()
        showBanner(if (lightsOn) "Faros encendidos" else "Faros apagados")
    }

    fun toggleLeftSignal() {
        leftSignal = !leftSignal
        audio.triggerSignalClick()
        if (leftSignal) {
            rightSignal = false
            hazardsOn = false
        }
    }

    fun toggleRightSignal() {
        rightSignal = !rightSignal
        audio.triggerSignalClick()
        if (rightSignal) {
            leftSignal = false
            hazardsOn = false
        }
    }

    fun toggleHazards() {
        hazardsOn = !hazardsOn
        audio.triggerSignalClick()
        if (hazardsOn) {
            leftSignal = false
            rightSignal = false
        }
    }

    fun toggleDoor() {
        doorOpen = !doorOpen
        audio.triggerDoorHiss()
        if (doorOpen) {
            val mission = activeMission
            if (mission != null && !mission.passengersPickedUp) {
                val d = VecMath.dist2D(busX, busZ, mission.originCity.x, mission.originCity.z)
                if (d < 55f) {
                    if (boardingPassengers.isEmpty()) {
                        spawnWaitingPassengers(mission.originCity.x, mission.originCity.z, mission.contract.passengers)
                    }
                    boardingTimer = 0.01f
                    showBanner("Abordando pasajeros en ${mission.originCity.shortName}...")
                }
            } else if (boardingPassengers.isEmpty() && abs(speedMs) < 1.8f) {
                val shelter = world.busShelters.minByOrNull { VecMath.dist2D(busX, busZ, it.x, it.z) }
                if (shelter != null && VecMath.dist2D(busX, busZ, shelter.x, shelter.z) < 30f) {
                    val stopCast = arrayOf(
                        Quad(1, HumanDemographic.ADULT, 1.72f, 1.0f),
                        Quad(14, HumanDemographic.CHILD, 1.85f, 0.96f),
                        Quad(12, HumanDemographic.SENIOR, 1.18f, 0.97f)
                    )
                    for (i in stopCast.indices) {
                        val (variant, demo, spd, sc) = stopCast[i]
                        val qx = shelter.x + shelter.waitOffsetX + (i - 1) * 1.15f
                        val qz = shelter.z + shelter.waitOffsetZ
                        boardingPassengers += PassengerActor(
                            x = qx,
                            y = 0.02f,
                            z = qz,
                            headingRad = VecMath.headingFromDelta(busX - qx, busZ - qz),
                            walkPhase = i * 1.7f,
                            speed = 0f,
                            variant = variant,
                            stage = PassengerStage.WAITING_AT_STOP,
                            queueIndex = i,
                            maxWalkSpeed = spd,
                            demographic = demo,
                            garmentTintIdx = (i * 2 + 2) % 8,
                            scaleFactor = sc
                        )
                    }
                    boardingTimer = 0.01f
                    showBanner("Pasajeros subiendo en ${shelter.label}...")
                }
            }
        }
    }

    fun toggleWipers() {
        wipersOn = !wipersOn
        audio.triggerSignalClick()
        showBanner(if (wipersOn) "Limpiaparabrisas encendidos" else "Limpiaparabrisas apagados")
    }

    fun cycleCamera() {
        cameraMode = when (cameraMode) {
            CameraMode.CHASE -> CameraMode.COCKPIT
            CameraMode.COCKPIT -> CameraMode.PASSENGER
            CameraMode.PASSENGER -> CameraMode.CINEMATIC
            CameraMode.CINEMATIC -> CameraMode.TOP_DOWN
            CameraMode.TOP_DOWN -> CameraMode.CHASE
        }
        camYawOffset = 0f
        audio.triggerSignalClick()
        showBanner("Cámara: ${cameraMode.label}")
    }

    fun shiftGearUp() {
        gear = when (gear) {
            Gear.R -> Gear.N
            Gear.N -> Gear.G1
            Gear.G1 -> Gear.G2
            Gear.G2 -> Gear.G3
            Gear.G3 -> Gear.G4
            Gear.G4 -> Gear.G5
            Gear.G5 -> Gear.G5
            Gear.D -> Gear.D
        }
    }

    fun shiftGearDown() {
        gear = when (gear) {
            Gear.G5 -> Gear.G4
            Gear.G4 -> Gear.G3
            Gear.G3 -> Gear.G2
            Gear.G2 -> Gear.G1
            Gear.G1 -> Gear.N
            Gear.N -> Gear.R
            Gear.R -> Gear.R
            Gear.D -> Gear.R
        }
    }

    fun toggleEnterExitBus() {
        if (playerMode == PlayerMode.DRIVING) {
            if (abs(speedMs) > 2.0f) {
                showBanner("Detén el autobús antes de bajar")
                return
            }
            if (!doorOpen) {
                doorOpen = true
                audio.triggerDoorHiss()
            }
            val rightX = -cos(busHeadingRad)
            val rightZ = sin(busHeadingRad)
            playerX = busX + rightX * 2.8f
            playerZ = busZ + rightZ * 2.8f
            playerHeadingRad = busHeadingRad
            onFootCamYaw = busHeadingRad
            inBusAisle = false
            playerMode = PlayerMode.ON_FOOT
            camYawOffset = 0f
            showBanner("Modo conductor a pie activo")
        } else if (playerMode == PlayerMode.ON_FOOT) {
            val d = VecMath.dist2D(playerX, playerZ, busX, busZ)
            if (d < 7.0f) {
                playerMode = PlayerMode.DRIVING
                inBusAisle = false
                doorOpen = false
                audio.triggerDoorHiss()
                camYawOffset = 0f
                showBanner("Volviste al puesto del conductor")
            }
        }
    }

    fun performContextAction() {
        when (prompt.kind) {
            InteractionKind.BOARD_BUS -> toggleEnterExitBus()
            InteractionKind.ENTER_BUILDING -> {
                val b = world.buildings.firstOrNull { it.id == prompt.buildingId } ?: return
                activeBuilding = b
                interiorX = 0f
                interiorZ = 3.2f
                playerMode = PlayerMode.IN_INTERIOR
                camYawOffset = 0f
                showBanner("Entraste a ${b.displayName}")
            }
            InteractionKind.EXIT_BUILDING -> {
                val b = activeBuilding
                if (b != null) {
                    playerX = b.x + b.doorOffsetX
                    playerZ = b.z + b.doorOffsetZ + if (b.doorOffsetZ >= 0) 2.2f else -2.2f
                }
                activeBuilding = null
                playerMode = PlayerMode.ON_FOOT
                showBanner("Saliste al exterior")
            }
            InteractionKind.REFUEL -> {
                val cost = prompt.cost.coerceAtLeast(150)
                callbacks.onSpendRequest(cost) {
                    fuelRatio = 1f
                    audio.triggerChime()
                    showBanner("Tanque lleno al 100% (-Q$cost)")
                }
            }
            InteractionKind.REPAIR -> {
                val cost = prompt.cost.coerceAtLeast(180)
                callbacks.onSpendRequest(cost) {
                    damageRatio = 0f
                    audio.triggerChime()
                    showBanner("Autobús reparado al 100% (-Q$cost)")
                }
            }
            InteractionKind.BOARD_PASSENGERS -> {
                doorOpen = true
                audio.triggerDoorHiss()
                boardingTimer = 0.01f
            }
            InteractionKind.UNLOAD_PASSENGERS -> completeActiveMission()
            InteractionKind.BUY_COFFEE -> {
                callbacks.onSpendRequest(65) {
                    energyRatio = 1f
                    audio.triggerChime()
                    showBanner("Café recién hecho • Energía restaurada")
                }
            }
            InteractionKind.ACCEPT_TICKET -> callbacks.onTicketDeskOpened()
            InteractionKind.REST_SLEEP -> {
                timeOfDay = 7.0f
                energyRatio = 1f
                showBanner("Descansaste hasta el amanecer (07:00)")
            }
            InteractionKind.BORDER_CHECK -> {
                borderGateOpenAnim = 1f
                audio.triggerChime()
                showBanner("Aduana aprobada • Paso libre autorizado")
            }
            InteractionKind.OPEN_GARAGE -> callbacks.onGarageOpened()
            InteractionKind.NONE -> Unit
        }
    }

    private fun completeActiveMission() {
        val m = activeMission ?: return
        doorOpen = true
        audio.triggerDoorHiss()
        audio.triggerChime()
        triggerDisembarkAnimation(m.destinationCity.x, m.destinationCity.z, m.contract.passengers)
        val dmgPenalty = (m.damageTaken * m.contract.reward * 0.25f).toInt()
        val starBonus = if (challengeStars >= 3 && challengeViolations == 0) 300 else if (challengeStars == 2) 120 else 0
        val bonusTip = (if (m.damageTaken < 0.08f) 220 else 60) + starBonus
        val net = (m.contract.reward - dmgPenalty + bonusTip).coerceAtLeast(300)
        callbacks.onMissionCompleted(m, net, bonusTip)
        val finalStars = challengeStars
        activeMission = null
        challengeTitle = ""
        challengeLimitKmh = 0
        challengeTimeLeftSec = 0f
        boardingCount = 0
        seatedPassengersCount = 0
        uncollectedFares = 0
        inBusAisle = false
        showBanner("¡Desafío completado ($finalStars⭐)! +Q$net ganados")
    }

    fun step(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        frameCounter++
        fpsTimer += dt
        if (fpsTimer >= 0.5f) {
            currentFps = (frameCounter / fpsTimer).toInt().coerceIn(1, 120)
            frameCounter = 0
            fpsTimer = 0f
        }

        trafficLightClock += dt

        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) statusBanner = ""
        }
        if (impactCooldown > 0f) impactCooldown -= dt
        if (doorWarnCooldown > 0f) doorWarnCooldown -= dt

        // Smart driver hints for night headlights & low fuel reserve
        val isDarkNow = timeOfDay < 6.0f || timeOfDay > 19.0f
        if (!isDarkNow) nightLightsHinted = false
        if (isPlaying && !isPaused && playerMode == PlayerMode.DRIVING && isDarkNow && !lightsOn && !nightLightsHinted && abs(speedMs) > 2.0f) {
            nightLightsHinted = true
            showBanner("Es de noche • Enciende los faros para mayor visibilidad")
        }
        if (fuelRatio > 0.25f) lowFuelWarned = false
        if (isPlaying && !isPaused && playerMode == PlayerMode.DRIVING && fuelRatio in 0.01f..0.18f && !lowFuelWarned) {
            lowFuelWarned = true
            showBanner("Reserva de diésel baja • Visita una gasolinera")
        }

        blinkTimer += dt
        if (blinkTimer >= 0.42f) {
            blinkTimer = 0f
            signalBlinkOn = !signalBlinkOn
            if (signalBlinkOn && (leftSignal || rightSignal || hazardsOn) && isPlaying && !isPaused) {
                audio.triggerSignalClick()
            }
        }

        val targetDoor = if (doorOpen) 1f else 0f
        doorAnim = VecMath.lerp(doorAnim, targetDoor, dt * 3.8f)
        val targetHood = if (hoodOpen) 1f else 0f
        hoodOpenAnim = VecMath.lerp(hoodOpenAnim, targetHood, dt * 3.6f)
        engineFanPhase = (engineFanPhase + dt * (12f + rpmRatio * 46f)) % 628.318f
        val targetBoost = if (playerMode == PlayerMode.DRIVING && fuelRatio > 0.005f) {
            (controls.throttle * (0.4f + rpmRatio * 1.45f)).coerceIn(0f, 1.85f)
        } else 0f
        turboBoostBar = VecMath.lerp(turboBoostBar, targetBoost, dt * 3.5f)
        val targetTemp = if (playerMode == PlayerMode.DRIVING) {
            84f + rpmRatio * 9f + turboBoostBar * 2.5f
        } else 82f
        engineTempC = VecMath.lerp(engineTempC, targetTemp, dt * 0.25f)
        if (wipersOn || weather == WeatherType.RAIN || weather == WeatherType.STORM) {
            val speedBoost = if (abs(speedMs) > 14f) 1.22f else 1.0f
            wiperPhase += dt * (if (weather == WeatherType.STORM) 5.2f else 3.2f) * speedBoost
        } else {
            wiperPhase = VecMath.lerp(wiperPhase, 0f, dt * 4f)
        }

        if (borderGateOpenAnim > 0f) {
            val dBorder = VecMath.dist2D(busX, busZ, 218f, 310f)
            if (dBorder > 26f) {
                borderGateOpenAnim = (borderGateOpenAnim - dt * 0.5f).coerceAtLeast(0f)
            }
        }

        if (autoTime && isPlaying && !isPaused) {
            timeOfDay = (timeOfDay + dt * 0.025f) % 24f
        }

        if (weather == WeatherType.STORM) {
            lightningTimer -= dt
            if (lightningTimer <= 0f) {
                lightningFlash = 1.0f
                lightningTimer = 7f + Random.nextFloat() * 9f
                cameraShake = (cameraShake + 0.38f).coerceAtMost(1.0f)
                if (isPlaying) audio.triggerThunder()
            }
        }
        if (lightningFlash > 0f) {
            lightningFlash = (lightningFlash - dt * 2.4f).coerceAtLeast(0f)
        }
        if (cameraShake > 0f) {
            cameraShake = (cameraShake - dt * 2.8f).coerceAtLeast(0f)
        }
        cobbleVib = VecMath.lerp(cobbleVib, 0f, dt * 8f)

        val rainActive = weather == WeatherType.RAIN || weather == WeatherType.STORM
        audio.rainIntensity = when (weather) {
            WeatherType.RAIN -> if (isPlaying) 0.55f else 0f
            WeatherType.STORM -> if (isPlaying) 0.95f else 0f
            else -> 0f
        }
        if (rainActive) {
            for (drop in rainDrops) {
                drop.y -= drop.speed * dt
                if (drop.y < -1f) drop.y = 18f + Random.nextFloat() * 6f
            }
        }

        val (dyaw, dpitch) = controls.consumeLookDelta()
        if (dyaw != 0f || dpitch != 0f) {
            if (playerMode == PlayerMode.ON_FOOT) {
                onFootCamYaw = VecMath.wrapAngle(onFootCamYaw - dyaw * 0.0055f)
                camPitchDeg = VecMath.clamp(camPitchDeg + dpitch * 0.08f, 4f, 34f)
            } else {
                camYawOffset = VecMath.wrapAngle(camYawOffset - dyaw * 0.0055f)
                camPitchDeg = VecMath.clamp(camPitchDeg + dpitch * 0.08f, -6f, 36f)
            }
        }

        if (isPaused) {
            audio.engineOn = false
            audio.hornOn = false
            audio.sirenOn = false
            audio.reverseBeepOn = false
            audio.speedRatio = 0f
            audio.cobbleActive = false
            audio.inCabin = false
            audio.wiperActive = false
            audio.suspensionVib = 0f
            return
        }

        stepTraffic(dt)
        stepPedestrians(dt)
        stepAccidents(dt)
        stepAnimals(dt)

        if (!isPlaying) {
            audio.engineOn = false
            audio.hornOn = false
            audio.sirenOn = false
            audio.reverseBeepOn = false
            audio.speedRatio = 0f
            audio.cobbleActive = false
            audio.inCabin = false
            audio.wiperActive = false
            audio.suspensionVib = 0f
            return
        }

        audio.masterVolume = settings.masterVolume
        audio.hornOn = controls.hornPressed && playerMode == PlayerMode.DRIVING
        audio.engineOn = playerMode == PlayerMode.DRIVING && fuelRatio > 0.005f
        audio.reverseBeepOn = playerMode == PlayerMode.DRIVING && gear == Gear.R && speedMs < -0.15f
        audio.speedRatio = if (playerMode == PlayerMode.DRIVING) (abs(speedMs) / 28f).coerceIn(0f, 1f) else 0f
        audio.cobbleActive = playerMode == PlayerMode.DRIVING && cobbleVib > 0.02f
        audio.jakeBrakeOn = playerMode == PlayerMode.DRIVING && jakeBrakeOn
        audio.inCabin = playerMode == PlayerMode.DRIVING && (cameraMode == CameraMode.COCKPIT || cameraMode == CameraMode.PASSENGER || inBusAisle)
        audio.passengerCount = seatedPassengersCount
        audio.wiperActive = playerMode == PlayerMode.DRIVING && (wipersOn || weather == WeatherType.RAIN || weather == WeatherType.STORM)
        audio.suspensionVib = if (playerMode == PlayerMode.DRIVING) (cameraShake * 0.9f + cobbleVib * 0.85f).coerceIn(0f, 1f) else 0f
        audio.sirenOn = activeAccidents.any {
            it.police.state != EmergencyState.RETURNING || it.ambulance.state != EmergencyState.RETURNING
        }

        when (playerMode) {
            PlayerMode.DRIVING -> stepDriving(dt)
            PlayerMode.ON_FOOT -> stepOnFoot(dt)
            PlayerMode.IN_INTERIOR -> stepInterior(dt)
        }

        stepAyudante(dt)
        stepChallenge(dt)
        stepMissionBoarding(dt)
        updateContextPrompt()

        persistTimer += dt
        if (persistTimer >= 5f) {
            persistTimer = 0f
            activeBusSpec?.let { callbacks.onConditionPersist(it.id, fuelRatio, damageRatio) }
        }
    }

    private fun stepDriving(dt: Float) {
        val spec = activeBusSpec ?: return
        // Per-bus physical weight, wheelbase & air-suspension tuning so every model drives distinctly
        val busMassFactor = when (spec.bodyStyle) {
            "MINIBUS", "MICRO" -> 0.78f
            "SCHOOL" -> 1.02f
            "URBAN", "CHICKEN" -> 1.06f
            "TOURIST" -> 1.24f
            "PULLMAN" -> 1.34f
            "DOUBLE_DECK" -> 1.52f
            else -> 1.10f
        }
        val suspHeaveK = when (spec.bodyStyle) {
            "MINIBUS", "MICRO" -> 34f
            "SCHOOL" -> 28f
            "URBAN", "CHICKEN" -> 24f
            "TOURIST", "PULLMAN" -> 19f
            "DOUBLE_DECK" -> 16f
            else -> 22f
        }
        val suspPitchK = suspHeaveK * 0.90f
        val suspRollK = when (spec.bodyStyle) {
            "DOUBLE_DECK" -> 14f
            "TOURIST", "PULLMAN" -> 18f
            "URBAN", "CHICKEN" -> 22f
            else -> 26f
        }
        val suspDampRatio = when (spec.bodyStyle) {
            "TOURIST", "PULLMAN" -> 0.84f
            "DOUBLE_DECK" -> 0.78f
            "URBAN", "CHICKEN" -> 0.76f
            else -> 0.82f
        }
        val physDt = dt.coerceIn(0.001f, 0.04f)

        val maxSpeedMs = (spec.maxSpeedKmh / 3.6f) * (1f + (engineLevel - 1) * 0.08f) * (1f - damageRatio * 0.25f)
        val accelRate = spec.acceleration * (1f + (engineLevel - 1) * 0.12f)
        val brakeRate = spec.braking * (1f + (brakeLevel - 1) * 0.14f)

        // Road surface type & natural grade detection (lightweight, zero allocations)
        val onCobblestone = busX in -232f..-138f && busZ in -88f..18f
        val onMountainGrade = busX < -240f || busZ < -260f || busZ > 240f
        val surfaceGrip = when {
            onCobblestone -> 0.92f
            onMountainGrade -> 0.96f
            else -> 1.0f
        }
        roadSurfaceRoughness = when {
            onCobblestone -> 0.72f
            onMountainGrade -> 0.28f
            else -> 0.12f
        }
        // Subtle simulated longitudinal road grade on mountain corridors (uphill/downhill weight feel)
        val targetSlope = if (onMountainGrade) {
            (sin(busX * 0.011f + busZ * 0.009f) * 4.2f).coerceIn(-4.2f, 4.2f)
        } else 0f
        roadSlopeDeg = VecMath.lerp(roadSlopeDeg, targetSlope, physDt * 2.2f)

        // Weather-aware road traction combined with surface grip
        val weatherGrip = when (weather) {
            WeatherType.STORM -> 0.78f
            WeatherType.RAIN -> 0.86f
            WeatherType.FOG -> 0.95f
            else -> 1.0f
        }
        val roadGrip = surfaceGrip * weatherGrip
        val effectiveBrakeRate = brakeRate * roadGrip

        val rawThrottle = if (fuelRatio > 0.005f && !inBusAisle) controls.throttle.coerceIn(0f, 1f) else 0f
        val rawBrake = if (inBusAisle) 1f else controls.brake.coerceIn(0f, 1f)

        // Progressive heavy-diesel throttle & pneumatic air-brake actuation (responsive yet weighty!)
        val throttleRamp = (if (rawThrottle > throttleSmoothed) 5.8f else 7.6f) / busMassFactor.coerceIn(0.85f, 1.35f)
        throttleSmoothed = VecMath.lerp(throttleSmoothed, rawThrottle, (physDt * throttleRamp).coerceAtMost(1f))
        val brakeRamp = if (rawBrake > brakeSmoothed) 6.6f else 8.4f
        brakeSmoothed = VecMath.lerp(brakeSmoothed, rawBrake, (physDt * brakeRamp).coerceAtMost(1f))

        val throttle = throttleSmoothed
        val brake = brakeSmoothed

        if (inBusAisle) {
            speedMs = VecMath.lerp(speedMs, 0f, physDt * 4.5f)
            if (abs(speedMs) < 0.08f) speedMs = 0f
            val jy = controls.joyY
            if (abs(jy) > 0.08f) {
                aisleZ = (aisleZ + jy * 2.15f * physDt).coerceIn(-2.6f, 2.0f)
            }
        } else if (settings.autoGearbox) {
            gear = when {
                speedMs < -0.5f -> Gear.R
                rawBrake > 0.2f && speedMs <= 0.4f -> Gear.R
                rawThrottle > 0.05f && speedMs >= -0.3f -> Gear.D
                else -> if (speedMs < -0.1f) Gear.R else Gear.D
            }
        }

        // Responsive steering weighted slightly by bus mass and high-speed stability
        val steerTarget = if (inBusAisle) 0f else controls.steer.coerceIn(-1f, 1f)
        val steerBaseSpeed = if (abs(steerTarget) > 0.05f) 9.8f else (8.6f + (abs(speedMs) * 0.08f).coerceAtMost(2.5f))
        val steerSpeed = steerBaseSpeed / (0.85f + busMassFactor * 0.14f)
        steerVisual = VecMath.lerp(steerVisual, steerTarget, (physDt * steerSpeed).coerceAtMost(1f))
        val steerCurve = steerVisual * (0.62f + 0.38f * abs(steerVisual))

        // Authentic Ackermann front steering angles (inner wheel turns ~14% tighter than outer wheel!)
        val baseSteerDeg = -steerVisual * 26.5f
        steerAngleLeftDeg = if (baseSteerDeg > 0f) baseSteerDeg * 1.12f else baseSteerDeg * 0.90f
        steerAngleRightDeg = if (baseSteerDeg < 0f) baseSteerDeg * 1.12f else baseSteerDeg * 0.90f

        val prevSpeed = speedMs
        // Subtle gravity contribution on highland grades (reduced when stopped so bus holds cleanly!)
        val gradeAccel = if (abs(speedMs) > 0.25f || rawThrottle > 0.02f) {
            -sin(roadSlopeDeg * VecMath.DEG_TO_RAD) * 3.1f * (0.78f + busMassFactor * 0.20f)
        } else 0f

        if (inBusAisle) {
            speedMs *= (1f - physDt * 5f)
        } else if (gear == Gear.N) {
            speedMs = (speedMs + gradeAccel * physDt) * (1f - physDt * 0.58f)
        } else if (gear == Gear.R || (settings.autoGearbox && rawBrake > 0.15f && speedMs <= 0.2f)) {
            val revInput = if (settings.autoGearbox) brake else throttle
            if (revInput > 0.02f) {
                speedMs = (speedMs - accelRate * 0.60f * revInput * physDt).coerceAtLeast(-maxSpeedMs * 0.32f)
            } else {
                speedMs = VecMath.lerp(speedMs, 0f, physDt * 1.8f)
            }
            if (!settings.autoGearbox && brake > 0.02f) {
                speedMs = VecMath.lerp(speedMs, 0f, physDt * (effectiveBrakeRate / 3.8f))
            }
        } else {
            val ratioCap = if (settings.autoGearbox) 1f else gear.ratio.coerceAtLeast(0.25f)
            if (throttle > 0.02f && !doorOpen) {
                val torqueCurve = (1.18f - abs(speedMs) / (maxSpeedMs * ratioCap + 4f)).coerceAtLeast(0.18f)
                speedMs += (accelRate * roadGrip.coerceAtLeast(0.88f) * throttle * torqueCurve + gradeAccel) * physDt
                speedMs = speedMs.coerceAtMost(maxSpeedMs * ratioCap)
            } else if (throttle > 0.02f && doorOpen) {
                speedMs = (speedMs + accelRate * 0.3f * throttle * physDt).coerceAtMost(3.5f)
                if (doorWarnCooldown <= 0f) {
                    doorWarnCooldown = 7f
                    showBanner("Cierra la puerta para acelerar a velocidad normal")
                }
            } else {
                speedMs = (speedMs + gradeAccel * physDt) * (1f - physDt * (0.44f / busMassFactor.coerceIn(0.85f, 1.35f)))
                if (jakeBrakeOn && speedMs > 4.0f) {
                    // Authentic compression engine retarding on steep Guatemalan grades
                    speedMs = (speedMs - 2.35f * physDt).coerceAtLeast(0f)
                }
            }
            if (brake > 0.02f) {
                if (prevSpeed > 6.5f && rawBrake > 0.65f) audio.triggerAirBrake()
                speedMs = (speedMs - effectiveBrakeRate * brake * physDt).coerceAtLeast(0f)
            }
        }

        // Brake lights stay synced with pedal press, air-brake pressure fade, and active Jake Brake retarding
        brakeLightsActive = rawBrake > 0.06f || brakeSmoothed > 0.08f || (jakeBrakeOn && speedMs > 4.0f && rawThrottle < 0.08f)

        // Smooth comfortable turning physics (easy at low speed, rock-steady on highways!)
        prevBusHeadingRad = busHeadingRad
        val yawRateRadPerSec: Float
        if (abs(speedMs) > 0.12f) {
            val speedFactor = VecMath.clamp(abs(speedMs) / 5.5f, 0.30f, 1.0f)
            val highSpeedStability = VecMath.clamp(1.10f - abs(speedMs) / 42f, 0.52f, 1.0f)
            val dir = if (speedMs >= 0f) 1f else -1f
            val wetTurnScale = if (roadGrip < 0.9f) 0.94f else 1.0f
            yawRateRadPerSec = -steerCurve * (spec.turnRate * 1.18f) * speedFactor * highSpeedStability * wetTurnScale * dir
            busHeadingRad = VecMath.wrapAngle(busHeadingRad + yawRateRadPerSec * physDt)
        } else {
            yawRateRadPerSec = 0f
        }

        // Road surface micro-irregularities & cobblestone chatter
        val absSpd = abs(speedMs)
        roadBumpPhase += absSpd * physDt * 0.52f
        val jointWave = sin(roadBumpPhase * 2.15f)
        val bumpPulse = if (absSpd > 1.8f && jointWave > 0.96f) (jointWave - 0.96f) * 25f * roadSurfaceRoughness else 0f
        val cobbleNoiseL = if (onCobblestone && absSpd > 1.4f) sin(trafficLightClock * 17.5f) * 0.5f + sin(trafficLightClock * 29f) * 0.5f else 0f
        val cobbleNoiseR = if (onCobblestone && absSpd > 1.4f) sin(trafficLightClock * 18.2f + 1.4f) * 0.5f + cos(trafficLightClock * 27f) * 0.5f else 0f
        val speedNorm = (absSpd / 16f).coerceIn(0f, 1.25f)

        // Real 2nd-order damped spring-damper suspension (heave, pitch dive/squat, cornering roll!)
        val accelMs2 = ((speedMs - prevSpeed) / physDt).coerceIn(-16f, 12f)
        val latAccelG = (speedMs * -yawRateRadPerSec * 0.102f).coerceIn(-0.85f, 0.85f)

        // Target body pose driven by real physics forces
        val targetHeaveY = (bumpPulse * 0.032f + (cobbleNoiseL + cobbleNoiseR) * 0.012f * speedNorm +
            kotlin.math.abs(accelMs2) * 0.0022f - if (brake > 0.25f && absSpd > 1.2f) 0.018f else 0f).coerceIn(-0.055f, 0.065f)
        val heaveC = 2f * suspDampRatio * sqrt(suspHeaveK)
        val heaveForce = (targetHeaveY - suspHeaveY) * suspHeaveK - suspHeaveVel * heaveC
        suspHeaveVel += heaveForce * physDt
        suspHeaveY = (suspHeaveY + suspHeaveVel * physDt).coerceIn(-0.075f, 0.085f)

        val pitchBump = bumpPulse * 0.55f + (cobbleNoiseL + cobbleNoiseR) * 0.42f * speedNorm
        val targetPitchDeg = ((-accelMs2 * 0.36f * busMassFactor.coerceIn(0.85f, 1.38f)) +
            roadSlopeDeg * 0.22f + pitchBump).coerceIn(-4.2f, 3.8f)
        val pitchC = 2f * suspDampRatio * sqrt(suspPitchK)
        val pitchForce = (targetPitchDeg - bodyPitchDeg) * suspPitchK - bodyPitchVel * pitchC
        bodyPitchVel += pitchForce * physDt
        bodyPitchDeg = (bodyPitchDeg + bodyPitchVel * physDt).coerceIn(-4.8f, 4.4f)

        val rollBump = (cobbleNoiseL - cobbleNoiseR) * 0.65f * speedNorm
        val targetRollDeg = ((latAccelG * 4.8f * busMassFactor.coerceIn(0.85f, 1.45f)) + rollBump).coerceIn(-4.6f, 4.6f)
        val rollC = 2f * (suspDampRatio - 0.04f) * sqrt(suspRollK)
        val rollForce = (targetRollDeg - bodyRollDeg) * suspRollK - bodyRollVel * rollC
        bodyRollVel += rollForce * physDt
        bodyRollDeg = (bodyRollDeg + bodyRollVel * physDt).coerceIn(-5.2f, 5.2f)

        // Independent per-wheel vertical articulation (keeps tires glued smoothly on road bumps!)
        val jounceBase = -suspHeaveY * 0.85f
        val pitchWheelOff = sin(bodyPitchDeg * VecMath.DEG_TO_RAD) * (spec.length * 0.26f)
        val rollWheelOff = sin(bodyRollDeg * VecMath.DEG_TO_RAD) * (spec.width * 0.36f)
        val microL = (cobbleNoiseL * 0.016f + bumpPulse * 0.012f) * speedNorm
        val microR = (cobbleNoiseR * 0.016f + bumpPulse * 0.012f) * speedNorm
        wheelJounceFrontL = (jounceBase + pitchWheelOff - rollWheelOff + microL).coerceIn(-0.07f, 0.07f)
        wheelJounceFrontR = (jounceBase + pitchWheelOff + rollWheelOff + microR).coerceIn(-0.07f, 0.07f)
        wheelJounceRearL = (jounceBase - pitchWheelOff - rollWheelOff - microR * 0.65f).coerceIn(-0.07f, 0.07f)
        wheelJounceRearR = (jounceBase - pitchWheelOff + rollWheelOff - microL * 0.65f).coerceIn(-0.07f, 0.07f)

        // Subtle damped chase-camera longitudinal lag (gives real heavy-coach momentum feel, zero dizziness!)
        val targetCamLag = (accelMs2 * 0.085f).coerceIn(-0.75f, 0.95f)
        camLagOffset = VecMath.lerp(camLagOffset, targetCamLag, (physDt * 3.8f).coerceAtMost(1f))

        // Real-coach automatic turn-signal cancellation after completing a turn
        val headingDelta = VecMath.wrapAngle(busHeadingRad - prevBusHeadingRad)
        if ((leftSignal || rightSignal) && !hazardsOn && abs(speedMs) > 1.5f) {
            if ((leftSignal && headingDelta > 0f) || (rightSignal && headingDelta < 0f)) {
                signalTurnAccum += abs(headingDelta)
            }
            if (signalTurnAccum > 0.56f && abs(steerVisual) < 0.22f) {
                leftSignal = false
                rightSignal = false
                signalTurnAccum = 0f
                audio.triggerSignalClick()
            }
        } else {
            signalTurnAccum = 0f
        }

        // Tactile audio/chassis vibration scaled by real surface roughness & speed
        if (onCobblestone && absSpd > 1.8f) {
            cobbleVib = VecMath.clamp((absSpd / 13f) * 0.26f, 0f, 0.26f)
        } else if (bumpPulse > 0.25f) {
            cobbleVib = maxOf(cobbleVib, (bumpPulse * 0.14f).coerceAtMost(0.18f))
        }

        val dx = sin(busHeadingRad) * speedMs * dt
        val dz = cos(busHeadingRad) * speedMs * dt
        val nextX = busX + dx
        val nextZ = busZ + dz

        val nearGate = abs(nextX - 220f) < 3.2f && abs(nextZ - 310f) < 7.0f
        if (nearGate && borderGateOpenAnim < 0.5f && abs(speedMs) > 0.2f) {
            speedMs = -speedMs * 0.2f
            showBanner("Detente en la Aduana e interactúa para pasar")
        } else {
            val hitWorld = resolveBusBodyCollision(nextX, nextZ, busHeadingRad, spec)
            if (hitWorld) {
                if (abs(speedMs) > 2.4f && impactCooldown <= 0f) {
                    registerImpact((abs(speedMs) * 0.015f).coerceIn(0.03f, 0.20f))
                    speedMs *= -0.22f
                } else {
                    speedMs = 0f
                }
            }
        }

        // Solid multi-sphere Bus-vs-Traffic chassis collision (front/center/rear vs car/truck spine!)
        val bFwdX = sin(busHeadingRad)
        val bFwdZ = cos(busHeadingRad)
        val busRad = spec.width * 0.50f + 0.14f
        val busSpineOff = (spec.length * 0.50f - busRad).coerceAtLeast(1.5f)
        val busOffsets = floatArrayOf(busSpineOff, 0f, -busSpineOff)

        for (v in traffic) {
            val vFwdX = sin(v.headingRad)
            val vFwdZ = cos(v.headingRad)
            val vRad = when (v.kind) {
                TrafficKind.MOTORCYCLE -> 0.65f
                TrafficKind.TRUCK, TrafficKind.FIRE_TRUCK, TrafficKind.URBAN_BUS, TrafficKind.COACH_BUS -> 1.48f
                TrafficKind.MICROBUS, TrafficKind.AMBULANCE, TrafficKind.COMMERCIAL_VAN -> 1.32f
                else -> 1.15f
            }
            val vOff = when (v.kind) {
                TrafficKind.MOTORCYCLE -> 0.72f
                TrafficKind.URBAN_BUS, TrafficKind.COACH_BUS -> 3.0f
                TrafficKind.TRUCK, TrafficKind.FIRE_TRUCK -> 2.15f
                TrafficKind.MICROBUS, TrafficKind.AMBULANCE, TrafficKind.COMMERCIAL_VAN -> 1.55f
                else -> 1.15f
            }
            // Quick broadphase reject
            if (VecMath.dist2D(busX, busZ, v.x, v.z) > busSpineOff + vOff + busRad + vRad + 0.5f) continue

            var totalPushX = 0f
            var totalPushZ = 0f
            var hitTraffic = false
            val minSep = busRad + vRad
            for (bo in busOffsets) {
                val bx = busX + bFwdX * bo
                val bz = busZ + bFwdZ * bo
                for (vo in floatArrayOf(vOff, -vOff)) {
                    val cx = v.x + vFwdX * vo
                    val cz = v.z + vFwdZ * vo
                    val ddx = bx - cx
                    val ddz = bz - cz
                    val dSq = ddx * ddx + ddz * ddz
                    if (dSq < minSep * minSep) {
                        hitTraffic = true
                        val d = sqrt(dSq)
                        val nx = if (d > 0.001f) ddx / d else bFwdX
                        val nz = if (d > 0.001f) ddz / d else bFwdZ
                        val overlap = minSep - d
                        if (overlap > 0.001f) {
                            totalPushX += nx * overlap
                            totalPushZ += nz * overlap
                        }
                    }
                }
            }

            if (hitTraffic) {
                val pLen = sqrt(totalPushX * totalPushX + totalPushZ * totalPushZ).coerceAtLeast(0.001f)
                val nx = totalPushX / pLen
                val nz = totalPushZ / pLen
                val pushMag = pLen.coerceAtMost(2.2f)
                val bRes = world.resolveCircleCollision(busX + nx * pushMag * 0.45f, busZ + nz * pushMag * 0.45f, busRad, includeProps = true)
                busX = bRes[0]; busZ = bRes[1]
                val vRes = world.resolveCircleCollision(v.x - nx * pushMag * 0.55f, v.z - nz * pushMag * 0.55f, vRad, includeProps = false)
                v.x = vRes[0]; v.z = vRes[1]

                // Cancel inward velocity even at low creep speed so bus never pushes through cars!
                val inward = -(bFwdX * nx + bFwdZ * nz) * speedMs
                if (impactCooldown <= 0f && abs(speedMs) > 3.2f) {
                    val dmg = (abs(speedMs) * 0.022f).coerceAtLeast(0.05f).coerceAtMost(0.22f)
                    registerImpact(dmg)
                    speedMs *= -0.18f
                    v.crashed = true
                    v.crashTimer = 0f
                    v.speed = 0f
                    v.spinVel = if ((v.x + v.z).toInt() % 2 == 0) 2.2f else -2.2f
                    triggerAccident(v.x, v.z, isPedestrian = false, vehicle = v)
                } else if (inward > 0f) {
                    speedMs = 0f
                    v.speed *= 0.25f
                }
            }
        }

        // Check collision with pedestrians -> real accident + Police & Ambulance response!
        for (p in pedestrians) {
            if (p.walkState == PedestrianWalkState.INJURED) continue
            val dist = VecMath.dist2D(busX, busZ, p.x, p.z)
            if (dist < 3.1f && abs(speedMs) > 2.2f) {
                p.walkState = PedestrianWalkState.INJURED
                p.currentSpeed = 0f
                p.injuredTimer = 0f
                // Nudge slightly forward away from bumper so injured figure is clearly visible
                p.x += sin(busHeadingRad) * 2.4f
                p.z += cos(busHeadingRad) * 2.4f
                if (impactCooldown <= 0f) {
                    registerImpact(0.10f)
                }
                speedMs *= 0.28f
                triggerAccident(p.x, p.z, isPedestrian = true, pedestrian = p)
                break
            }
        }

        val wheelRadiusM = when (spec.bodyStyle) {
            "MINIBUS", "MICRO" -> 0.42f
            "DOUBLE_DECK", "PULLMAN" -> 0.54f
            else -> 0.51f
        }
        wheelSpinRad += (speedMs / wheelRadiusM) * dt
        val distMeters = abs(speedMs) * dt
        if (distMeters > 0.001f) {
            val fuelUsed = (distMeters / 1000f) * spec.fuelBurnPerKm / spec.fuelTankL * 14f
            fuelRatio = (fuelRatio - fuelUsed).coerceAtLeast(0f)
        }

        val kmh = abs(speedMs) * 3.6f
        val targetRpm = VecMath.clamp(0.16f + (kmh % 28f) / 36f + throttle * 0.25f, 0.16f, 0.98f)
        rpmRatio = VecMath.lerp(rpmRatio, targetRpm, dt * 7f)
        audio.engineRpm = rpmRatio
        audio.throttleLoad = throttle
        energyRatio = (energyRatio - dt * 0.0005f).coerceAtLeast(0.15f)
    }

    private fun resolveBusBodyCollision(candX: Float, candZ: Float, headingRad: Float, spec: BusSpec): Boolean {
        var bx = candX
        var bz = candZ
        val fwdX = sin(headingRad)
        val fwdZ = cos(headingRad)
        val r = spec.width * 0.50f + 0.14f
        val halfOff = (spec.length * 0.50f - r).coerceAtLeast(1.5f)
        val offsets = floatArrayOf(halfOff, 0f, -halfOff)
        var hit = false
        repeat(2) {
            for (off in offsets) {
                val sx = bx + fwdX * off
                val sz = bz + fwdZ * off
                val res = world.resolveCircleCollision(sx, sz, r, includeProps = true)
                if (res[2] > 0.5f) {
                    bx += (res[0] - sx)
                    bz += (res[1] - sz)
                    hit = true
                }
            }
        }
        busX = bx
        busZ = bz
        return hit
    }

    private fun stepAyudante(dt: Float) {
        if (ayudanteCalloutTimer > 0f) {
            ayudanteCalloutTimer -= dt
            if (ayudanteCalloutTimer <= 0f) ayudanteCallout = ""
        }
        if (!hasAyudante) return
        val walkSpeed = if (uncollectedFares > 0) 0.95f else 0.45f
        ayudanteZ += ayudanteDir * walkSpeed * dt
        if (ayudanteZ < -2.6f) {
            ayudanteZ = -2.6f
            ayudanteDir = 1f
        } else if (ayudanteZ > 1.9f) {
            ayudanteZ = 1.9f
            ayudanteDir = -1f
        }
        ayudantePhase += dt * (2.5f + walkSpeed * 3.8f)

        if (isPlaying && !isPaused && playerMode == PlayerMode.DRIVING && uncollectedFares > 0) {
            ayudanteFareTimer -= dt
            if (ayudanteFareTimer <= 0f) {
                ayudanteFareTimer = 4.5f
                val fare = if (challengeLimitKmh >= 75) 10 else 8
                uncollectedFares = (uncollectedFares - 1).coerceAtLeast(0)
                faresCollected++
                fareEarnedQ += fare
                ayudanteCallout = ayudanteLines[ayudanteLineIdx % ayudanteLines.size]
                ayudanteLineIdx++
                ayudanteCalloutTimer = 3.2f
                audio.triggerChime()
                callbacks.onFareCollected(fare, 1)
            }
        }
    }

    private fun stepChallenge(dt: Float) {
        if (challengeTitle.isBlank() || activeMission == null) return
        if (challengeTimeLeftSec > 0f) {
            challengeTimeLeftSec = (challengeTimeLeftSec - dt).coerceAtLeast(0f)
        } else if (!challengeTimeoutWarned) {
            challengeTimeoutWarned = true
            challengeViolations++
            challengeStars = (challengeStars - 1).coerceAtLeast(1)
            showBanner("Tiempo del desafío excedido • Termina la ruta")
        }
        if (playerMode == PlayerMode.DRIVING && challengeLimitKmh > 0) {
            val kmh = abs(speedMs) * 3.6f
            if (kmh > challengeLimitKmh + 8f) {
                overspeedAccum += dt
                if (overspeedAccum >= 2.5f) {
                    overspeedAccum = 0f
                    challengeViolations++
                    challengeStars = (challengeStars - 1).coerceAtLeast(1)
                    showBanner("¡Exceso de velocidad! Límite ${challengeLimitKmh} km/h")
                }
            } else {
                overspeedAccum = (overspeedAccum - dt * 1.5f).coerceAtLeast(0f)
            }
        }
    }

    private fun registerImpact(amount: Float) {
        impactCooldown = 0.85f
        cameraShake = (cameraShake + (0.45f + amount * 2.5f)).coerceAtMost(1.0f)
        damageRatio = (damageRatio + amount).coerceAtMost(1f)
        activeMission = activeMission?.let { it.copy(damageTaken = (it.damageTaken + amount).coerceAtMost(1f)) }
        if (challengeTitle.isNotBlank() && amount >= 0.04f) {
            challengeViolations++
            challengeStars = (challengeStars - 1).coerceAtLeast(1)
        }
        audio.triggerImpact()
        showBanner("¡Colisión! Daño mecánico +${(amount * 100).toInt()}%")
    }

    private fun triggerAccident(
        ax: Float, az: Float,
        isPedestrian: Boolean,
        pedestrian: PedestrianNpc? = null,
        vehicle: TrafficVehicle? = null
    ) {
        // Avoid spawning duplicate overlapping dispatches at the exact same spot
        if (activeAccidents.any { VecMath.dist2D(it.x, it.z, ax, az) < 18f }) return
        if (activeAccidents.size >= 2) {
            // Release oldest finished/earliest unit so performance stays silky smooth
            val old = activeAccidents.removeAt(0)
            old.vehicle?.let { it.crashed = false; it.spinVel = 0f }
            old.pedestrian?.let { it.walkState = PedestrianWalkState.ON_SIDEWALK; it.x = it.homeX; it.z = it.homeZ }
        }

        val policeTarget = world.resolveCircleCollision(ax + 6.4f, az - 3.8f, 2.2f)
        val ambTarget = world.resolveCircleCollision(ax - 6.8f, az + 4.0f, 2.4f)
        val policeSpawn = world.resolveCircleCollision(ax + 68f, az - 24f, 2.2f)
        val ambSpawn = world.resolveCircleCollision(ax - 74f, az + 26f, 2.4f)

        val policeUnit = EmergencyUnit(
            kind = EmergencyUnitKind.POLICE,
            x = policeSpawn[0], z = policeSpawn[1],
            headingRad = VecMath.headingFromDelta(policeTarget[0] - policeSpawn[0], policeTarget[1] - policeSpawn[1]),
            speed = 16f,
            state = EmergencyState.DISPATCHING,
            spawnX = policeSpawn[0], spawnZ = policeSpawn[1],
            targetX = policeTarget[0], targetZ = policeTarget[1]
        )
        val ambUnit = EmergencyUnit(
            kind = EmergencyUnitKind.AMBULANCE,
            x = ambSpawn[0], z = ambSpawn[1],
            headingRad = VecMath.headingFromDelta(ambTarget[0] - ambSpawn[0], ambTarget[1] - ambSpawn[1]),
            speed = 15f,
            state = EmergencyState.DISPATCHING,
            spawnX = ambSpawn[0], spawnZ = ambSpawn[1],
            targetX = ambTarget[0], targetZ = ambTarget[1]
        )
        activeAccidents += AccidentEvent(
            id = nextAccidentId++,
            x = ax, z = az,
            isPedestrian = isPedestrian,
            pedestrian = pedestrian,
            vehicle = vehicle,
            police = policeUnit,
            ambulance = ambUnit
        )
        showBanner(
            if (isPedestrian) "🚨 ¡ACCIDENTE! Peatón atropellado — Policía y Ambulancia en camino"
            else "🚨 ¡CHOQUE VIAL! Policía y Ambulancia despachadas a la escena"
        )
    }

    private fun stepEmergencyUnit(unit: EmergencyUnit, accident: AccidentEvent, dt: Float) {
        val goalX = if (unit.state == EmergencyState.RETURNING) unit.spawnX else unit.targetX
        val goalZ = if (unit.state == EmergencyState.RETURNING) unit.spawnZ else unit.targetZ

        when (unit.state) {
            EmergencyState.DISPATCHING -> {
                val dx = goalX - unit.x
                val dz = goalZ - unit.z
                val dist = sqrt(dx * dx + dz * dz)
                if (dist < 2.2f) {
                    unit.speed = 0f
                    unit.state = EmergencyState.ON_SCENE
                    unit.headingRad = VecMath.headingFromDelta(accident.x - unit.x, accident.z - unit.z)
                    // Deploy Officer (police) or Paramedic (ambulance) right beside the vehicle!
                    unit.responderActive = true
                    unit.responderX = unit.x + sin(unit.headingRad + 1.57f) * 2.1f
                    unit.responderZ = unit.z + cos(unit.headingRad + 1.57f) * 2.1f
                    unit.responderHeadingRad = VecMath.headingFromDelta(accident.x - unit.responderX, accident.z - unit.responderZ)
                    unit.responderWalkPhase = 0f
                } else {
                    val targetH = VecMath.headingFromDelta(dx, dz)
                    unit.headingRad = VecMath.moveAngleToward(unit.headingRad, targetH, dt * 4.8f)
                    val desiredSpd = if (dist < 14f) 7.5f else 17.5f
                    unit.speed = VecMath.lerp(unit.speed, desiredSpd, dt * 3.5f)
                    val nx = unit.x + sin(unit.headingRad) * unit.speed * dt
                    val nz = unit.z + cos(unit.headingRad) * unit.speed * dt
                    val res = world.resolveCircleCollision(nx, nz, 2.0f)
                    unit.x = res[0]
                    unit.z = res[1]
                    if (res[2] > 0.5f) {
                        // Slide cleanly around building corner toward target
                        unit.headingRad = VecMath.wrapAngle(unit.headingRad + 0.55f)
                    }
                }
            }
            EmergencyState.ON_SCENE -> {
                unit.speed = 0f
                if (unit.responderActive) {
                    val stopDist = if (unit.kind == EmergencyUnitKind.AMBULANCE) 1.55f else 3.2f
                    val rdx = accident.x - unit.responderX
                    val rdz = accident.z - unit.responderZ
                    val rDist = sqrt(rdx * rdx + rdz * rdz)
                    if (rDist > stopDist) {
                        unit.responderHeadingRad = VecMath.moveAngleToward(unit.responderHeadingRad, VecMath.headingFromDelta(rdx, rdz), dt * 6f)
                        unit.responderSpeed = 2.9f
                        unit.responderX += (rdx / rDist) * unit.responderSpeed * dt
                        unit.responderZ += (rdz / rDist) * unit.responderSpeed * dt
                        unit.responderWalkPhase += dt * 10.5f
                    } else {
                        unit.responderSpeed = 0f
                        unit.responderHeadingRad = VecMath.moveAngleToward(unit.responderHeadingRad, VecMath.headingFromDelta(rdx, rdz), dt * 4f)
                    }
                }
            }
            EmergencyState.RETURNING -> {
                unit.responderActive = false
                val dx = goalX - unit.x
                val dz = goalZ - unit.z
                val dist = sqrt(dx * dx + dz * dz)
                if (dist > 1.5f) {
                    unit.headingRad = VecMath.moveAngleToward(unit.headingRad, VecMath.headingFromDelta(dx, dz), dt * 4.2f)
                    unit.speed = VecMath.lerp(unit.speed, 16.0f, dt * 3.0f)
                    val res = world.resolveCircleCollision(
                        unit.x + sin(unit.headingRad) * unit.speed * dt,
                        unit.z + cos(unit.headingRad) * unit.speed * dt,
                        2.0f
                    )
                    unit.x = res[0]; unit.z = res[1]
                }
            }
        }
    }

    private fun stepAccidents(dt: Float) {
        val iter = activeAccidents.iterator()
        while (iter.hasNext()) {
            val acc = iter.next()
            acc.timer += dt
            acc.pedestrian?.let { it.injuredTimer += dt }
            acc.vehicle?.let {
                it.crashTimer += dt
                if (abs(it.spinVel) > 0.05f) {
                    it.headingRad = VecMath.wrapAngle(it.headingRad + it.spinVel * dt)
                    it.spinVel = VecMath.lerp(it.spinVel, 0f, dt * 3.2f)
                }
            }
            stepEmergencyUnit(acc.police, acc, dt)
            stepEmergencyUnit(acc.ambulance, acc, dt)

            val bothOnScene = acc.police.state == EmergencyState.ON_SCENE && acc.ambulance.state == EmergencyState.ON_SCENE
            if (bothOnScene && acc.timer >= acc.sceneHoldSec) {
                acc.police.state = EmergencyState.RETURNING
                acc.ambulance.state = EmergencyState.RETURNING
                acc.police.responderActive = false
                acc.ambulance.responderActive = false
                acc.pedestrian?.let {
                    it.walkState = PedestrianWalkState.ON_SIDEWALK
                    it.x = it.homeX
                    it.z = it.homeZ
                    it.crossCooldown = 12f
                }
                acc.vehicle?.let {
                    it.crashed = false
                    it.spinVel = 0f
                    it.speed = 3.5f
                }
                showBanner("✅ Emergencia atendida — Policía y Ambulancia despejan la vía")
            }

            if (acc.police.state == EmergencyState.RETURNING && acc.ambulance.state == EmergencyState.RETURNING && acc.timer >= acc.sceneHoldSec + 6.5f) {
                iter.remove()
            }
        }
    }

    private fun stepOnFoot(dt: Float) {
        val jx = controls.joyX
        val jy = controls.joyY
        val mag = sqrt(jx * jx + jy * jy)
        if (mag > 0.08f) {
            val moveSpeed = if (controls.runPressed) 8.4f else 4.2f
            // Exact OpenGL right-handed Y-up screen-aligned vectors using independent camera yaw!
            val camForwardX = sin(onFootCamYaw)
            val camForwardZ = cos(onFootCamYaw)
            val camRightX = -cos(onFootCamYaw)
            val camRightZ = sin(onFootCamYaw)
            val vx = (camForwardX * -jy + camRightX * jx) * moveSpeed
            val vz = (camForwardZ * -jy + camRightZ * jx) * moveSpeed
            val res = world.resolveCircleCollision(playerX + vx * dt, playerZ + vz * dt, 0.65f)
            playerX = res[0]
            playerZ = res[1]
            playerHeadingRad = VecMath.moveAngleToward(playerHeadingRad, VecMath.headingFromDelta(vx, vz), dt * 8.5f)
            playerWalkPhase += dt * (if (controls.runPressed) 13f else 8f)
            playerSpeed = moveSpeed * mag.coerceAtMost(1f)
            if (controls.runPressed) energyRatio = (energyRatio - dt * 0.008f).coerceAtLeast(0.15f)
        } else {
            playerSpeed = VecMath.lerp(playerSpeed, 0f, dt * 10f)
        }
    }

    private fun stepInterior(dt: Float) {
        val jx = controls.joyX
        val jy = controls.joyY
        val mag = sqrt(jx * jx + jy * jy)
        if (mag > 0.08f) {
            val speed = if (controls.runPressed) 5.5f else 3.2f
            interiorX = (interiorX + jx * speed * dt).coerceIn(-5.2f, 5.2f)
            interiorZ = (interiorZ + jy * speed * dt).coerceIn(-3.6f, 4.4f)
            playerHeadingRad = VecMath.moveAngleToward(playerHeadingRad, VecMath.headingFromDelta(jx, jy), dt * 9f)
            playerWalkPhase += dt * 9f
            playerSpeed = speed
        } else {
            playerSpeed = VecMath.lerp(playerSpeed, 0f, dt * 10f)
        }
    }

    private fun stepMissionBoarding(dt: Float) {
        val mission = activeMission

        if (unloadBurstTimer > 0f) {
            unloadBurstTimer += dt
            if (unloadSpawnedCount < unloadTargetCount && unloadBurstTimer >= 0.72f) {
                unloadBurstTimer = 0.01f
                val spec = activeBusSpec
                val len = spec?.length ?: 11.2f
                val wid = spec?.width ?: 2.55f
                val seatY = when (spec?.bodyStyle) {
                    "MICRO" -> 1.12f
                    "DOUBLE_DECK" -> 1.32f
                    else -> 1.38f
                }
                val startZ = len * 0.18f
                val rowStep = (len * 0.56f / 7f).coerceIn(0.82f, 1.25f)
                val sideX = (wid * 0.28f).coerceAtMost(0.76f)
                val sIdx = unloadSpawnedCount % 10
                val sRow = sIdx / 2
                val isLeft = (sIdx % 2 == 0)
                val slx = if (isLeft) sideX else -sideX
                val slz = startZ - sRow * rowStep
                val (dx, dz) = busDoorWorldPos(0.95f)
                val (outX, outZ) = busDoorWorldPos(4.0f)
                val exitDemo = when (unloadSpawnedCount % 4) {
                    1 -> HumanDemographic.CHILD
                    2 -> HumanDemographic.SENIOR
                    3 -> HumanDemographic.YOUTH
                    else -> HumanDemographic.ADULT
                }
                boardingPassengers += PassengerActor(
                    x = dx,
                    y = 0.42f,
                    z = dz,
                    headingRad = VecMath.headingFromDelta(outX - dx, outZ - dz),
                    walkPhase = 0f,
                    speed = 0f,
                    variant = when (unloadSpawnedCount % 6) {
                        0 -> 1; 1 -> 14; 2 -> 12; 3 -> 0; 4 -> 5; else -> 13
                    },
                    stage = PassengerStage.STANDING_UP,
                    stageTimer = 0f,
                    exitTargetX = unloadOriginX + (unloadSpawnedCount % 3) * 1.8f,
                    exitTargetZ = unloadOriginZ + (unloadSpawnedCount / 3) * 1.8f,
                    maxWalkSpeed = if (exitDemo == HumanDemographic.SENIOR) 1.25f else 1.85f,
                    demographic = exitDemo,
                    garmentTintIdx = (unloadSpawnedCount * 3 + 2) % 8,
                    scaleFactor = if (exitDemo == HumanDemographic.SENIOR) 0.96f else 1.0f,
                    seatIndex = sIdx,
                    seatLocalX = slx,
                    seatLocalZ = slz,
                    seatY = seatY,
                    localX = slx,
                    localZ = slz,
                    localRotYDeg = 0f,
                    sitBlend = 1f,
                    expression = FacialExpression.FRIENDLY
                )
                unloadSpawnedCount++
                audio.triggerChime()
            } else if (unloadSpawnedCount >= unloadTargetCount) {
                unloadBurstTimer = 0f
            }
        }

        if (boardingPassengers.isNotEmpty()) {
            val spec = activeBusSpec
            val len = spec?.length ?: 11.2f
            val wid = spec?.width ?: 2.55f
            val seatY = when (spec?.bodyStyle) {
                "MICRO" -> 1.12f
                "DOUBLE_DECK" -> 1.32f
                else -> 1.38f
            }
            val startZ = len * 0.18f
            val rowStep = (len * 0.56f / 7f).coerceIn(0.82f, 1.25f)
            val sideX = (wid * 0.28f).coerceAtMost(0.76f)
            val (doorApronX, doorApronZ) = busDoorWorldPos(2.75f)
            val (doorStepX, doorStepZ) = busDoorWorldPos(1.55f)
            val (doorInX, doorInZ) = busDoorWorldPos(0.45f)
            val allowBoard = doorOpen && abs(speedMs) < 3.5f

            val waiting = boardingPassengers.filter { it.stage == PassengerStage.WAITING_AT_STOP }
            val activeDoorBoarders = boardingPassengers.count {
                it.stage == PassengerStage.WALKING_TO_DOOR || it.stage == PassengerStage.CLIMBING_IN
            }

            if (allowBoard && activeDoorBoarders < 1 && waiting.isNotEmpty()) {
                val nextP = waiting.minByOrNull { it.queueIndex }
                if (nextP != null) {
                    nextP.stage = PassengerStage.WALKING_TO_DOOR
                    nextP.stageTimer = 0f
                    nextP.isWaving = false
                }
            }

            // Advance waiting passengers gently forward into an orderly queue as people board!
            val sortedWaiting = waiting.sortedBy { it.queueIndex }
            val shelterNear = world.busShelters.minByOrNull { VecMath.dist2D(busX, busZ, it.x, it.z) }
            val qSideX = if (shelterNear != null && abs(shelterNear.rotYDeg) == 90f) 0f else 1f
            val qSideZ = if (shelterNear != null && abs(shelterNear.rotYDeg) == 90f) 1f else 0f
            for ((slotIdx, wp) in sortedWaiting.withIndex()) {
                if (slotIdx > 0) {
                    val prev = sortedWaiting[slotIdx - 1]
                    val targetQx = prev.x + qSideX * 0.96f
                    val targetQz = prev.z + qSideZ * 0.96f
                    val qDist = VecMath.dist2D(wp.x, wp.z, targetQx, targetQz)
                    if (qDist > 1.35f && world.roadClearance(targetQx, targetQz) >= 1.15f) {
                        val moveSpd = (wp.maxWalkSpeed * 0.65f)
                        wp.x = VecMath.lerp(wp.x, targetQx, (dt * 1.4f).coerceAtMost(1f))
                        wp.z = VecMath.lerp(wp.z, targetQz, (dt * 1.4f).coerceAtMost(1f))
                        wp.speed = VecMath.lerp(wp.speed, moveSpd, dt * 5f)
                        wp.walkPhase += dt * wp.speed * 3.8f
                    }
                }
            }

            // Track seats currently claimed by walking/sitting-down passengers
            val claimedSeats = HashSet<Int>()
            for (bp in boardingPassengers) {
                if (bp.seatIndex >= 0 && (bp.stage == PassengerStage.WALKING_TO_SEAT || bp.stage == PassengerStage.SITTING_DOWN || bp.stage == PassengerStage.BOARDED)) {
                    claimedSeats += bp.seatIndex
                }
            }

            var boardedNow = 0
            val iter = boardingPassengers.iterator()
            while (iter.hasNext()) {
                val p = iter.next()
                when (p.stage) {
                    PassengerStage.WAITING_AT_STOP -> {
                        val distToBus = VecMath.dist2D(p.x, p.z, busX, busZ)
                        if (distToBus < 34f) {
                            val face = VecMath.headingFromDelta(doorApronX - p.x, doorApronZ - p.z)
                            p.headingRad = VecMath.moveAngleToward(p.headingRad, face, dt * 3.5f)
                            val relLook = VecMath.wrapAngle(face - p.headingRad) * VecMath.RAD_TO_DEG
                            p.lookYawDeg = VecMath.lerp(p.lookYawDeg, relLook.coerceIn(-40f, 40f), dt * 5f)
                            p.isWaving = distToBus in 5.5f..28f && (p.queueIndex == 0 || (p.demographic == HumanDemographic.YOUTH && p.queueIndex <= 2))
                            p.expression = if (distToBus < 14f) FacialExpression.FRIENDLY else FacialExpression.NEUTRAL
                        } else {
                            p.lookYawDeg = VecMath.lerp(p.lookYawDeg, 0f, dt * 4f)
                            p.isWaving = false
                        }
                        p.speed = VecMath.lerp(p.speed, 0f, dt * 8f)
                        p.y = VecMath.lerp(p.y, 0.02f, dt * 8f)
                    }
                    PassengerStage.WALKING_TO_DOOR -> {
                        if (!allowBoard) {
                            p.stage = PassengerStage.WAITING_AT_STOP
                            p.speed = 0f
                        } else {
                            val dx = doorApronX - p.x
                            val dz = doorApronZ - p.z
                            val dist = sqrt(dx * dx + dz * dz)
                            if (dist < 0.55f) {
                                p.stage = PassengerStage.CLIMBING_IN
                                p.stageTimer = 0f
                            } else {
                                val targetH = VecMath.headingFromDelta(dx, dz)
                                p.headingRad = VecMath.moveAngleToward(p.headingRad, targetH, dt * 6.5f)
                                val spd = p.maxWalkSpeed * if (dist < 1.8f) 0.72f else 1.0f
                                p.speed = VecMath.lerp(p.speed, spd, dt * 6.5f)
                                p.x += (dx / dist) * p.speed * dt
                                p.z += (dz / dist) * p.speed * dt
                                p.walkPhase += dt * p.speed * 3.85f
                                p.expression = FacialExpression.FRIENDLY
                            }
                        }
                    }
                    PassengerStage.CLIMBING_IN -> {
                        p.stageTimer += dt
                        val t = (p.stageTimer / 0.85f).coerceIn(0f, 1f)
                        val goalX = if (t < 0.45f) doorStepX else doorInX
                        val goalZ = if (t < 0.45f) doorStepZ else doorInZ
                        p.x = VecMath.lerp(p.x, goalX, dt * 5.2f)
                        p.z = VecMath.lerp(p.z, goalZ, dt * 5.2f)
                        p.y = when {
                            t < 0.35f -> VecMath.lerp(0.02f, 0.38f, t / 0.35f)
                            else -> VecMath.lerp(0.38f, 0.78f, (t - 0.35f) / 0.65f)
                        }
                        val faceIn = VecMath.headingFromDelta(doorInX - p.x, doorInZ - p.z)
                        p.headingRad = VecMath.moveAngleToward(p.headingRad, faceIn, dt * 7.5f)
                        p.speed = 1.15f
                        p.walkPhase += dt * 4.5f
                        if (t >= 1f) {
                            // Find the first free available seat inside the bus!
                            var freeSeat = (seatedPassengersCount % 14)
                            for (si in 0 until 14) {
                                if (si !in claimedSeats && si >= seatedPassengersCount % 14) {
                                    freeSeat = si; break
                                }
                            }
                            while (freeSeat in claimedSeats && claimedSeats.size < 14) {
                                freeSeat = (freeSeat + 1) % 14
                            }
                            claimedSeats += freeSeat
                            val row = freeSeat / 2
                            val isLeft = (freeSeat % 2 == 0)
                            p.seatIndex = freeSeat
                            p.seatLocalX = if (isLeft) sideX else -sideX
                            p.seatLocalZ = startZ - row * rowStep
                            p.seatY = seatY
                            p.localX = 0f
                            p.localZ = len * 0.28f
                            p.localRotYDeg = 180f
                            p.sitBlend = 0f
                            p.stage = PassengerStage.WALKING_TO_SEAT
                            p.stageTimer = 0f
                            audio.triggerChime()
                        }
                    }
                    PassengerStage.WALKING_TO_SEAT -> {
                        p.stageTimer += dt
                        val dz = p.seatLocalZ - p.localZ
                        val walkSpd = if (p.demographic == HumanDemographic.SENIOR) 1.25f else 1.65f
                        if (abs(dz) > 0.14f) {
                            val step = (if (dz < 0f) -1f else 1f) * walkSpd * dt
                            p.localZ += if (abs(step) > abs(dz)) dz else step
                            p.localX = VecMath.lerp(p.localX, 0f, dt * 7f)
                            p.localRotYDeg = if (dz < 0f) 180f else 0f
                            p.speed = walkSpd
                            p.walkPhase += dt * walkSpd * 3.85f
                        } else {
                            p.localZ = p.seatLocalZ
                            val dx = p.seatLocalX - p.localX
                            if (abs(dx) > 0.06f) {
                                p.localX += (if (dx > 0f) 1f else -1f) * minOf(abs(dx), 1.3f * dt)
                                p.localRotYDeg = if (dx > 0f) 90f else -90f
                                p.speed = 1.1f
                                p.walkPhase += dt * 3.6f
                            } else {
                                p.localX = p.seatLocalX
                                p.stage = PassengerStage.SITTING_DOWN
                                p.stageTimer = 0f
                            }
                        }
                    }
                    PassengerStage.SITTING_DOWN -> {
                        p.stageTimer += dt
                        val t = (p.stageTimer / 0.72f).coerceIn(0f, 1f)
                        p.sitBlend = t
                        p.localRotYDeg = VecMath.lerp(p.localRotYDeg, 0f, (dt * 7.5f).coerceAtMost(1f))
                        p.speed = 0f
                        if (t >= 1f) {
                            p.sitBlend = 1f
                            p.localRotYDeg = 0f
                            p.stage = PassengerStage.BOARDED
                            boardedNow++
                            val maxSeats = activeBusSpec?.seats ?: 24
                            seatedPassengersCount = (seatedPassengersCount + 1).coerceAtMost(maxSeats)
                            uncollectedFares = (uncollectedFares + 1).coerceAtMost(48)
                        }
                    }
                    PassengerStage.BOARDED -> Unit
                    PassengerStage.STANDING_UP -> {
                        p.stageTimer += dt
                        val t = (p.stageTimer / 0.60f).coerceIn(0f, 1f)
                        p.sitBlend = 1f - t
                        p.localRotYDeg = VecMath.lerp(p.localRotYDeg, if (p.seatLocalX > 0f) -90f else 90f, (dt * 6.5f).coerceAtMost(1f))
                        if (t >= 1f) {
                            p.sitBlend = 0f
                            val (dx, dz) = busDoorWorldPos(0.95f)
                            p.x = dx; p.z = dz; p.y = 0.42f
                            p.stage = PassengerStage.DISEMBARKING
                            p.stageTimer = 0f
                        }
                    }
                    PassengerStage.DISEMBARKING -> {
                        p.stageTimer += dt
                        val t = (p.stageTimer / 0.55f).coerceIn(0f, 1f)
                        val (outX, outZ) = busDoorWorldPos(2.7f)
                        p.x = VecMath.lerp(p.x, outX, dt * 4.0f)
                        p.z = VecMath.lerp(p.z, outZ, dt * 4.0f)
                        p.y = VecMath.lerp(0.45f, 0.02f, t)
                        p.speed = 1.45f
                        p.walkPhase += dt * 4.6f
                        if (t >= 1f) {
                            p.stage = PassengerStage.WALKING_AWAY
                            p.stageTimer = 0f
                        }
                    }
                    PassengerStage.WALKING_AWAY -> {
                        p.stageTimer += dt
                        val dx = p.exitTargetX - p.x
                        val dz = p.exitTargetZ - p.z
                        val dist = sqrt(dx * dx + dz * dz)
                        if (dist < 1.2f || p.stageTimer > 9f) {
                            iter.remove()
                        } else {
                            val th = VecMath.headingFromDelta(dx, dz)
                            p.headingRad = VecMath.moveAngleToward(p.headingRad, th, dt * 4.5f)
                            p.speed = VecMath.lerp(p.speed, p.maxWalkSpeed, dt * 5f)
                            val cx = p.x + (dx / dist) * p.speed * dt
                            val cz = p.z + (dz / dist) * p.speed * dt
                            val col = world.resolveCircleCollision(cx, cz, 0.40f, includeProps = true)
                            p.x = col[0]; p.z = col[1]
                            p.walkPhase += dt * p.speed * 3.85f
                        }
                    }
                }
            }

            if (boardedNow > 0 && mission != null && !mission.passengersPickedUp) {
                val visualTotal = boardingPassengers.size.coerceAtLeast(1)
                val visualBoarded = boardingPassengers.count { it.stage == PassengerStage.BOARDED }
                val target = mission.contract.passengers
                val mapped = ((visualBoarded.toFloat() / visualTotal) * target).toInt().coerceAtMost(target)
                boardingCount = mapped
                seatedPassengersCount = mapped
                callbacks.onMissionBoarded(boardingCount)
                if (visualBoarded >= visualTotal) {
                    boardingCount = target
                    seatedPassengersCount = target
                    boardingTimer = 0f
                    boardingPassengers.clear()
                    activeMission = mission.copy(passengersPickedUp = true, boardedCount = target)
                    doorOpen = false
                    audio.triggerDoorHiss()
                    audio.triggerChime()
                    showBanner("$target pasajeros sentados a bordo. Sigue el GPS a ${mission.destinationCity.shortName}.")
                }
            } else if (mission == null && boardingTimer > 0f) {
                val remaining = boardingPassengers.count { it.stage != PassengerStage.BOARDED }
                if (remaining == 0) {
                    boardingPassengers.clear()
                    boardingTimer = 0f
                    doorOpen = false
                    audio.triggerDoorHiss()
                    showBanner("Pasajeros sentados ($seatedPassengersCount a bordo). ¡Buen viaje!")
                }
            }
        }
    }

    private fun stepTraffic(dt: Float) {
        val nTraffic = traffic.size
        val stepDt = dt.coerceIn(0.001f, 0.045f)
        val weatherFactor = when (weather) {
            WeatherType.STORM -> 0.62f
            WeatherType.FOG -> 0.66f
            WeatherType.RAIN -> 0.78f
            else -> 1.0f
        }

        for (i in 0 until nTraffic) {
            val v = traffic[i]
            if (v.crashed) {
                v.speed = VecMath.lerp(v.speed, 0f, stepDt * 5.5f)
                v.brakeLightOn = true
                v.turnSignalLeft = signalBlinkOn
                v.turnSignalRight = signalBlinkOn
                continue
            }

            if (v.hornCooldown > 0f) v.hornCooldown -= stepDt
            if (v.laneChangeCooldown > 0f) v.laneChangeCooldown -= stepDt
            if (v.busStopCooldown > 0f) v.busStopCooldown -= stepDt
            if (v.stopSignCooldown > 0f) v.stopSignCooldown -= stepDt

            val loop = world.trafficLoops[v.loopIndex]
            val target = loop[v.waypointIndex]
            val dxRaw = target.x - v.x
            val dzRaw = target.z - v.z
            val dist = sqrt(dxRaw * dxRaw + dzRaw * dzRaw)
            if (dist < (if (v.kind == TrafficKind.URBAN_BUS || v.kind == TrafficKind.COACH_BUS) 5.2f else 4.2f)) {
                v.waypointIndex = (v.waypointIndex + 1) % loop.size
            }

            // Smooth lateral offset relative to path right vector (enables clean overtaking & bus curb pull-ins)
            val baseHeading = VecMath.headingFromDelta(dxRaw, dzRaw)
            val rightX = -cos(baseHeading)
            val rightZ = sin(baseHeading)
            v.laneOffset = VecMath.lerp(v.laneOffset, v.targetLaneOffset, (stepDt * 2.2f).coerceAtMost(1f))
            val adjTargetX = target.x + rightX * v.laneOffset
            val adjTargetZ = target.z + rightZ * v.laneOffset
            val desiredHeading = VecMath.headingFromDelta(adjTargetX - v.x, adjTargetZ - v.z)
            val prevHeading = v.headingRad
            val turnErr = VecMath.wrapAngle(desiredHeading - v.headingRad)
            val absTurnErr = abs(turnErr)

            // Turn rate scales realistically with vehicle weight & size (motorcycles agile, buses/trucks wider)
            val turnRate = (5.4f / (0.65f + v.weightClass * 0.30f)).coerceIn(2.6f, 6.2f)
            v.headingRad = VecMath.moveAngleToward(v.headingRad, desiredHeading, stepDt * turnRate)
            val yawRate = VecMath.wrapAngle(v.headingRad - prevHeading) / stepDt

            val fwdX = sin(v.headingRad)
            val fwdZ = cos(v.headingRad)
            var mustStop = false
            var stoppedAtSignalOrCrosswalk = false
            val onCobble = v.x in -232f..-138f && v.z in -88f..18f
            val cornerFactor = if (absTurnErr > 0.45f) 0.50f else if (absTurnErr > 0.22f) 0.76f else 1.0f
            val cobbleFactor = if (onCobble) 0.78f else 1.0f
            var slowLimit = v.maxSpeed * weatherFactor * cornerFactor * cobbleFactor

            // Turn signals anticipate upcoming intersection turns or active lane shifts
            val laneShiftDelta = v.targetLaneOffset - v.laneOffset
            v.turnSignalLeft = (turnErr > 0.20f) || (laneShiftDelta < -0.22f)
            v.turnSignalRight = (turnErr < -0.20f) || (laneShiftDelta > 0.22f) || (v.busStopTimer > 0f)

            // 1. Respect RED traffic signals right before the crosswalk stop line
            val isMostlyNS = abs(fwdZ) >= abs(fwdX)
            for (sig in world.trafficSignals) {
                val sdx = sig.x - v.x
                val sdz = sig.z - v.z
                if (abs(sdx) > 19f || abs(sdz) > 19f) continue
                val sDist = sqrt(sdx * sdx + sdz * sdz)
                if (sDist in 8.0f..17.8f) {
                    val ahead = sdx * fwdX + sdz * fwdZ
                    val lateral = abs(sdx * -fwdZ + sdz * fwdX)
                    if (ahead > 7.5f && lateral < 6.2f) {
                        val phase = trafficLightPhase(sig.id)
                        val isGreen = if (isMostlyNS) phase == TrafficLightPhase.NS_GREEN else phase == TrafficLightPhase.EW_GREEN
                        if (!isGreen) {
                            mustStop = true
                            stoppedAtSignalOrCrosswalk = true
                            break
                        }
                    }
                }
            }

            // 2. Respect STOP & SPEED_LIMIT traffic signs cleanly
            if (!mustStop && v.stopSignPause > 0f) {
                v.stopSignPause -= stepDt
                mustStop = true
            } else if (!mustStop && v.stopSignCooldown <= 0f) {
                for (sgn in world.signs) {
                    val sdx = sgn.x - v.x
                    val sdz = sgn.z - v.z
                    if (abs(sdx) > 16f || abs(sdz) > 16f) continue
                    val ahead = sdx * fwdX + sdz * fwdZ
                    val lateral = abs(sdx * -fwdZ + sdz * fwdX)
                    if (ahead in 4.0f..12.5f && lateral < 6.5f) {
                        if (sgn.kind == SignKind.STOP && v.kind != TrafficKind.POLICE && v.kind != TrafficKind.AMBULANCE && v.kind != TrafficKind.FIRE_TRUCK) {
                            v.stopSignPause = 1.4f
                            v.stopSignCooldown = 14f
                            mustStop = true
                            break
                        } else if (sgn.kind == SignKind.SPEED_LIMIT) {
                            slowLimit = minOf(slowLimit, 9.2f)
                        }
                    }
                }
            }

            // 3. AI Urban & Extraurbano Buses pull over smoothly and pause at real bus shelters!
            val isAiBus = v.kind == TrafficKind.URBAN_BUS || v.kind == TrafficKind.COACH_BUS
            if (!mustStop && isAiBus) {
                if (v.busStopTimer > 0f) {
                    v.busStopTimer -= stepDt
                    mustStop = true
                    stoppedAtSignalOrCrosswalk = true
                    v.targetLaneOffset = 1.15f
                    if (v.busStopTimer <= 0f) {
                        v.targetLaneOffset = 0f
                        v.busStopCooldown = 26f
                    }
                } else if (v.busStopCooldown <= 0f) {
                    for (sh in world.busShelters) {
                        val bdx = sh.x - v.x
                        val bdz = sh.z - v.z
                        if (abs(bdx) > 18f || abs(bdz) > 18f) continue
                        val ahead = bdx * fwdX + bdz * fwdZ
                        val lateral = abs(bdx * -fwdZ + bdz * fwdX)
                        if (ahead in 0.5f..8.5f && lateral < 6.5f) {
                            v.busStopTimer = 3.2f
                            v.targetLaneOffset = 1.15f
                            mustStop = true
                            stoppedAtSignalOrCrosswalk = true
                            break
                        }
                    }
                }
            }

            // 4. Yield politely to ANY pedestrian crossing or injured on the road
            if (!mustStop) {
                for (p in pedestrians) {
                    if (p.walkState != PedestrianWalkState.CROSSING && p.walkState != PedestrianWalkState.INJURED) continue
                    val pdx = p.x - v.x
                    val pdz = p.z - v.z
                    if (abs(pdx) > 17f || abs(pdz) > 17f) continue
                    val ahead = pdx * fwdX + pdz * fwdZ
                    val lateral = abs(pdx * -fwdZ + pdz * fwdX)
                    if (ahead in 1.0f..16.0f && lateral < 5.2f) {
                        mustStop = true
                        stoppedAtSignalOrCrosswalk = true
                        break
                    }
                }
            }

            // 5. Yield to active accident scenes
            if (!mustStop) {
                for (acc in activeAccidents) {
                    if (VecMath.dist2D(v.x, v.z, acc.x, acc.z) < 16f) {
                        mustStop = true
                        stoppedAtSignalOrCrosswalk = true
                        break
                    }
                }
            }

            // 6. Yield to player's bus when ahead (+ polite short horn if player stalls on green!)
            var blockedByPlayerBus = false
            if (!mustStop) {
                val bdx = busX - v.x
                val bdz = busZ - v.z
                if (abs(bdx) < 18f && abs(bdz) < 18f) {
                    val ahead = bdx * fwdX + bdz * fwdZ
                    val lateral = abs(bdx * -fwdZ + bdz * fwdX)
                    val safeGap = if (isAiBus || v.kind == TrafficKind.TRUCK) 16.5f else 14.0f
                    if (ahead in 0.5f..safeGap && lateral < 4.3f) {
                        mustStop = true
                        blockedByPlayerBus = true
                    }
                }
            }

            // 6b. Yield politely when the player is walking on foot near the lane
            if (!mustStop && playerMode == PlayerMode.ON_FOOT) {
                val pdx = playerX - v.x
                val pdz = playerZ - v.z
                if (abs(pdx) < 16f && abs(pdz) < 16f) {
                    val ahead = pdx * fwdX + pdz * fwdZ
                    val lateral = abs(pdx * -fwdZ + pdz * fwdX)
                    if (ahead in 0.5f..15.0f && lateral < 4.6f) {
                        mustStop = true
                        stoppedAtSignalOrCrosswalk = true
                    }
                }
            }

            // 7. Car-to-car following distance & safe passing lane-shift for lighter vehicles
            var wantsPassLeft = false
            val baseStopDist = when (v.kind) {
                TrafficKind.MOTORCYCLE -> 6.8f
                TrafficKind.URBAN_BUS, TrafficKind.COACH_BUS, TrafficKind.TRUCK, TrafficKind.FIRE_TRUCK -> 11.4f
                else -> 8.8f
            }
            if (!mustStop) {
                for (j in 0 until nTraffic) {
                    if (i == j) continue
                    val other = traffic[j]
                    val odx = other.x - v.x
                    val odz = other.z - v.z
                    if (abs(odx) > 16f || abs(odz) > 16f) continue
                    val ahead = odx * fwdX + odz * fwdZ
                    if (ahead in 0.5f..14.8f) {
                        val lateral = abs(odx * -fwdZ + odz * fwdX)
                        if (lateral < 3.0f) {
                            if (ahead < baseStopDist) {
                                mustStop = true
                            } else {
                                slowLimit = minOf(slowLimit, other.speed * 0.92f)
                            }
                            // Light agile vehicles consider a clean lane pass around slower stopped vehicles
                            if (v.laneChangeCooldown <= 0f && !isAiBus && v.kind != TrafficKind.TRUCK && v.kind != TrafficKind.FIRE_TRUCK && other.speed < v.maxSpeed * 0.45f) {
                                wantsPassLeft = true
                            }
                        }
                    }
                }
            }
            if (wantsPassLeft && v.targetLaneOffset > -1.0f) {
                // Verify left passing lane is clear of nearby vehicles and the player bus
                val passCheckX = v.x - rightX * 2.4f + fwdX * 5.0f
                val passCheckZ = v.z - rightZ * 2.4f + fwdZ * 5.0f
                var laneClear = VecMath.dist2D(passCheckX, passCheckZ, busX, busZ) > 6.5f
                if (laneClear) {
                    for (j in 0 until nTraffic) {
                        if (i == j) continue
                        if (VecMath.dist2D(passCheckX, passCheckZ, traffic[j].x, traffic[j].z) < 6.0f) {
                            laneClear = false; break
                        }
                    }
                }
                if (laneClear) {
                    v.targetLaneOffset = if (v.kind == TrafficKind.MOTORCYCLE) -1.55f else -2.15f
                    v.laneChangeCooldown = 5.5f
                    mustStop = false
                }
            } else if (v.laneChangeCooldown <= 0f && v.busStopTimer <= 0f && abs(v.targetLaneOffset) > 0.05f) {
                v.targetLaneOffset = 0f
                v.laneChangeCooldown = 4.0f
            }

            // Soft polite horn if player's bus blocks moving traffic for >4 seconds
            if (blockedByPlayerBus && !stoppedAtSignalOrCrosswalk && abs(speedMs) < 0.8f) {
                v.stopWaitTimer += stepDt
                if (v.stopWaitTimer > 4.2f && v.hornCooldown <= 0f && isPlaying && VecMath.dist2D(v.x, v.z, busX, busZ) < 28f) {
                    audio.triggerTrafficHorn()
                    v.hornCooldown = 7.5f
                    v.stopWaitTimer = 0f
                }
            } else {
                v.stopWaitTimer = 0f
            }

            // Weight-aware longitudinal acceleration & progressive braking
            val prevSpeed = v.speed
            val targetSpeed = if (mustStop) 0f else slowLimit
            val accelGain = (if (mustStop) 5.2f else 2.8f) / (0.65f + v.weightClass * 0.35f)
            v.speed = VecMath.lerp(v.speed, targetSpeed, (stepDt * accelGain).coerceAtMost(1f))
            if (v.speed < 0.08f && mustStop) v.speed = 0f

            val accelMs2 = (v.speed - prevSpeed) / stepDt
            v.brakeLightOn = mustStop || accelMs2 < -1.1f || v.speed < 0.7f

            // Synchronized wheel spin, front steering angle, suspension dive/squat & motorcycle lean!
            val wheelRadius = when (v.kind) {
                TrafficKind.MOTORCYCLE -> 0.32f
                TrafficKind.URBAN_BUS, TrafficKind.COACH_BUS, TrafficKind.TRUCK, TrafficKind.FIRE_TRUCK -> 0.52f
                else -> 0.36f
            }
            v.wheelSpinDeg = (v.wheelSpinDeg + (v.speed / wheelRadius) * VecMath.RAD_TO_DEG * stepDt) % 360f
            v.wheelSteerDeg = VecMath.lerp(v.wheelSteerDeg, (-turnErr * VecMath.RAD_TO_DEG).coerceIn(-24f, 24f), stepDt * 8f)

            val targetPitch = (-accelMs2 * (if (v.weightClass > 1.5f) 0.42f else 0.28f)).coerceIn(-3.6f, 3.2f)
            v.pitchDeg = VecMath.lerp(v.pitchDeg, targetPitch, stepDt * 6.5f)
            val targetRoll = if (v.kind == TrafficKind.MOTORCYCLE) {
                (yawRate * v.speed * 2.2f).coerceIn(-26f, 26f) // Natural leaning rider in curves!
            } else {
                (yawRate * v.speed * 0.42f * v.weightClass.coerceAtMost(1.8f)).coerceIn(-4.2f, 4.2f)
            }
            v.rollDeg = VecMath.lerp(v.rollDeg, targetRoll, stepDt * 6.5f)
            val targetHeave = if (onCobble && v.speed > 1.5f) {
                sin(trafficLightClock * 16f + i * 1.7f) * 0.024f
            } else {
                sin(trafficLightClock * 5.2f + i * 0.9f) * (v.speed / 28f).coerceAtMost(1f) * 0.008f
            }
            v.suspHeaveY = VecMath.lerp(v.suspHeaveY, targetHeave, stepDt * 8f)

            val nextVx = v.x + fwdX * v.speed * stepDt
            val nextVz = v.z + fwdZ * v.speed * stepDt
            val colRad = when (v.kind) {
                TrafficKind.MOTORCYCLE -> 0.85f
                TrafficKind.URBAN_BUS, TrafficKind.COACH_BUS, TrafficKind.TRUCK, TrafficKind.FIRE_TRUCK -> 2.15f
                else -> 1.85f
            }
            // Solid building/house collision so NO traffic vehicle EVER drives through a building!
            val vRes = world.resolveCircleCollision(nextVx, nextVz, colRad, includeProps = false)
            v.x = vRes[0]
            v.z = vRes[1]
            if (vRes[2] > 0.5f) v.speed *= 0.25f
        }

        // Solid Traffic-vs-Traffic separation scaled by vehicle size so vehicles never clip
        for (i in 0 until nTraffic) {
            val a = traffic[i]
            val aRad = when (a.kind) {
                TrafficKind.MOTORCYCLE -> 0.95f
                TrafficKind.URBAN_BUS, TrafficKind.COACH_BUS, TrafficKind.TRUCK -> 2.15f
                else -> 1.65f
            }
            for (j in i + 1 until nTraffic) {
                val b = traffic[j]
                val dx = a.x - b.x
                val dz = a.z - b.z
                if (abs(dx) > 5.0f || abs(dz) > 5.0f) continue
                val bRad = when (b.kind) {
                    TrafficKind.MOTORCYCLE -> 0.95f
                    TrafficKind.URBAN_BUS, TrafficKind.COACH_BUS, TrafficKind.TRUCK -> 2.15f
                    else -> 1.65f
                }
                val dSq = dx * dx + dz * dz
                val minSep = aRad + bRad
                if (dSq < minSep * minSep && dSq > 0.001f) {
                    val d = sqrt(dSq)
                    val overlap = (minSep - d) * 0.5f
                    val nx = dx / d
                    val nz = dz / d
                    val aRes = world.resolveCircleCollision(a.x + nx * overlap, a.z + nz * overlap, aRad, includeProps = false)
                    val bRes = world.resolveCircleCollision(b.x - nx * overlap, b.z - nz * overlap, bRad, includeProps = false)
                    a.x = aRes[0]; a.z = aRes[1]
                    b.x = bRes[0]; b.z = bRes[1]
                }
            }
        }
    }

    private fun findNearbyCrosswalk(px: Float, pz: Float): CrosswalkDef? {
        var best: CrosswalkDef? = null
        var bestD = 4.2f
        for (cw in world.crosswalks) {
            val d = VecMath.dist2D(px, pz, cw.x, cw.z)
            if (d < bestD) {
                bestD = d
                best = cw
            }
        }
        return best
    }

    private fun stepPedestrians(dt: Float) {
        val sidewalks = world.sidewalks
        for (p in pedestrians) {
            if (p.isOfficer) {
                p.walkPhase += dt * 1.1f
                p.currentSpeed = 0f
                continue
            }
            if (p.walkState == PedestrianWalkState.INJURED) {
                p.currentSpeed = 0f
                p.injuredTimer += dt
                continue
            }

            if (p.crossCooldown > 0f) p.crossCooldown -= dt
            if (p.buildingCooldown > 0f) p.buildingCooldown -= dt
            if (p.stopCooldown > 0f) p.stopCooldown -= dt
            if (p.talkCooldown > 0f) p.talkCooldown -= dt

            // Distance-based AI throttling: still step far pedestrians cleanly at lower math cost
            val pFocusDist = VecMath.dist2D(p.x, p.z, busX, busZ)
            val isNear = pFocusDist < 95f

            // State: INSIDE_BUILDING (shopping / café / terminal ticket errand)
            if (p.walkState == PedestrianWalkState.INSIDE_BUILDING) {
                p.isInsideHidden = true
                p.currentSpeed = 0f
                p.activityTimer -= dt
                if (p.activityTimer <= 0f) {
                    p.isInsideHidden = false
                    p.x = p.doorX
                    p.z = p.doorZ
                    p.walkState = PedestrianWalkState.EXITING_BUILDING
                    p.activityTimer = 0f
                    p.buildingCooldown = 26f + pedRng.nextFloat() * 18f
                    p.expression = FacialExpression.FRIENDLY
                }
                continue
            }

            // State: ENTERING_BUILDING (walking cleanly through a shop/market/terminal entrance!)
            if (p.walkState == PedestrianWalkState.ENTERING_BUILDING) {
                val dx = p.doorX - p.x
                val dz = p.doorZ - p.z
                val dist = sqrt(dx * dx + dz * dz)
                if (dist < 0.72f) {
                    p.walkState = PedestrianWalkState.INSIDE_BUILDING
                    p.isInsideHidden = true
                    p.activityTimer = 5.5f + pedRng.nextFloat() * 8.5f
                    p.currentSpeed = 0f
                } else {
                    val th = VecMath.headingFromDelta(dx, dz)
                    p.headingRad = VecMath.moveAngleToward(p.headingRad, th, dt * 5.2f)
                    p.currentSpeed = VecMath.lerp(p.currentSpeed, p.cruiseSpeed * 0.85f, dt * 4.5f)
                    p.x += (dx / dist) * p.currentSpeed * dt
                    p.z += (dz / dist) * p.currentSpeed * dt
                    p.walkPhase += dt * p.currentSpeed * 3.85f
                }
                continue
            }

            // State: EXITING_BUILDING (returning calmly from doorway back onto sidewalk / terminal!)
            if (p.walkState == PedestrianWalkState.EXITING_BUILDING) {
                val goalX = if (p.isTerminalWalker) p.terminalCenterX + (pedRng.nextFloat() - 0.5f) * 8f else {
                    val sw = sidewalks.getOrNull(p.sidewalkIndex)
                    if (sw != null) (sw.x1 + sw.x2) * 0.5f else p.homeX
                }
                val goalZ = if (p.isTerminalWalker) p.terminalCenterZ + (pedRng.nextFloat() - 0.5f) * 4f else {
                    val sw = sidewalks.getOrNull(p.sidewalkIndex)
                    if (sw != null) (sw.z1 + sw.z2) * 0.5f else p.homeZ
                }
                p.activityTimer += dt
                val dx = goalX - p.x
                val dz = goalZ - p.z
                val dist = sqrt(dx * dx + dz * dz)
                if (dist < 1.6f || p.activityTimer > 4.2f) {
                    p.walkState = if (p.isTerminalWalker) PedestrianWalkState.TERMINAL_WALK else PedestrianWalkState.ON_SIDEWALK
                    p.targetX = goalX; p.targetZ = goalZ
                    p.expression = FacialExpression.NEUTRAL
                } else {
                    val th = VecMath.headingFromDelta(dx, dz)
                    p.headingRad = VecMath.moveAngleToward(p.headingRad, th, dt * 4.8f)
                    p.currentSpeed = VecMath.lerp(p.currentSpeed, p.cruiseSpeed * 0.82f, dt * 4f)
                    val cx = p.x + (dx / dist) * p.currentSpeed * dt
                    val cz = p.z + (dz / dist) * p.currentSpeed * dt
                    if (world.roadClearance(cx, cz) >= 1.15f) {
                        p.x = cx; p.z = cz
                    } else {
                        p.walkState = if (p.isTerminalWalker) PedestrianWalkState.TERMINAL_WALK else PedestrianWalkState.ON_SIDEWALK
                    }
                    p.walkPhase += dt * p.currentSpeed * 3.85f
                }
                continue
            }

            // State: CONVERSING (two pedestrians facing each other with expressive hand gestures & nods!)
            if (p.walkState == PedestrianWalkState.CONVERSING) {
                val partner = p.talkPartner
                p.activityTimer -= dt
                p.currentSpeed = VecMath.lerp(p.currentSpeed, 0f, dt * 8f)
                p.expression = FacialExpression.TALKING
                if (partner != null) {
                    val face = VecMath.headingFromDelta(partner.x - p.x, partner.z - p.z)
                    p.headingRad = VecMath.moveAngleToward(p.headingRad, face, dt * 5f)
                    p.lookYawDeg = VecMath.lerp(p.lookYawDeg, 0f, dt * 5f)
                }
                if (p.activityTimer <= 0f || partner == null || partner.walkState != PedestrianWalkState.CONVERSING) {
                    p.talkPartner = null
                    p.talkCooldown = 22f + pedRng.nextFloat() * 14f
                    p.expression = FacialExpression.NEUTRAL
                    p.walkState = if (p.isTerminalWalker) PedestrianWalkState.TERMINAL_WALK else PedestrianWalkState.ON_SIDEWALK
                }
                continue
            }

            // State: WAITING_AT_STOP (paused naturally at a bus shelter glancing at & waving at incoming buses!)
            if (p.walkState == PedestrianWalkState.WAITING_AT_STOP) {
                p.activityTimer -= dt
                p.currentSpeed = VecMath.lerp(p.currentSpeed, 0f, dt * 8f)
                var incomingBusX = busX
                var incomingBusZ = busZ
                var incomingBusDist = pFocusDist
                var hasIncomingAiBus = false
                if (isNear) {
                    for (tv in traffic) {
                        if (tv.kind != TrafficKind.URBAN_BUS && tv.kind != TrafficKind.COACH_BUS) continue
                        val td = VecMath.dist2D(p.x, p.z, tv.x, tv.z)
                        if (td < incomingBusDist && td < 28f && abs(tv.speed) > 0.8f) {
                            incomingBusDist = td
                            incomingBusX = tv.x
                            incomingBusZ = tv.z
                            hasIncomingAiBus = true
                        }
                    }
                }
                val faceBus = VecMath.headingFromDelta(incomingBusX - p.x, incomingBusZ - p.z)
                val relYaw = (VecMath.wrapAngle(faceBus - p.headingRad) * VecMath.RAD_TO_DEG).coerceIn(-48f, 48f)
                p.lookYawDeg = VecMath.lerp(p.lookYawDeg, if (incomingBusDist < 38f) relYaw else 0f, dt * 4.5f)
                p.isWaving = (incomingBusDist in 5.5f..26f) && (hasIncomingAiBus || abs(speedMs) > 0.5f)
                p.expression = if (incomingBusDist < 20f) FacialExpression.FRIENDLY else FacialExpression.NEUTRAL
                if (p.activityTimer <= 0f) {
                    p.isWaving = false
                    p.stopCooldown = 28f + pedRng.nextFloat() * 18f
                    p.walkState = if (p.isTerminalWalker) PedestrianWalkState.TERMINAL_WALK else PedestrianWalkState.ON_SIDEWALK
                }
                continue
            }

            // State: TERMINAL_WALK (free roaming travelers inside terminal plazas, doorways & benches!)
            if (p.walkState == PedestrianWalkState.TERMINAL_WALK) {
                if (p.pauseTimer > 0f) {
                    p.pauseTimer -= dt
                    p.currentSpeed = VecMath.lerp(p.currentSpeed, 0f, dt * 6f)
                    continue
                }
                val dx = p.targetX - p.x
                val dz = p.targetZ - p.z
                val dist = sqrt(dx * dx + dz * dz)
                if (dist < 1.3f) {
                    // Occasionally step right into the terminal doorway!
                    if (isNear && p.buildingCooldown <= 0f && pedRng.nextInt(100) < 30) {
                        val b = world.buildings.firstOrNull {
                            it.explorable && VecMath.dist2D(p.x, p.z, it.x + it.doorOffsetX, it.z + it.doorOffsetZ) < 16f
                        }
                        if (b != null) {
                            p.doorX = b.x + b.doorOffsetX
                            p.doorZ = b.z + b.doorOffsetZ
                            p.walkState = PedestrianWalkState.ENTERING_BUILDING
                            continue
                        }
                    }
                    p.pauseTimer = 1.2f + pedRng.nextFloat() * 2.8f
                    p.targetX = p.terminalCenterX + (pedRng.nextFloat() - 0.5f) * 16f
                    p.targetZ = p.terminalCenterZ + (pedRng.nextFloat() - 0.5f) * 5.0f
                    continue
                }
                val th = VecMath.headingFromDelta(dx, dz)
                p.headingRad = VecMath.moveAngleToward(p.headingRad, th, dt * 4.6f)
                p.currentSpeed = VecMath.lerp(p.currentSpeed, p.cruiseSpeed, dt * 4f)
                var nx = p.x + (dx / dist) * p.currentSpeed * dt
                var nz = p.z + (dz / dist) * p.currentSpeed * dt
                if (isNear) {
                    val col = world.resolveCircleCollision(nx, nz, 0.42f, includeProps = true)
                    nx = col[0]; nz = col[1]
                }
                if (p.terminalCenterX < 90f && world.roadClearance(nx, nz) < 1.2f) {
                    p.targetX = p.terminalCenterX; p.targetZ = p.terminalCenterZ
                } else {
                    p.x = nx; p.z = nz
                }
                p.walkPhase += dt * p.currentSpeed * 3.85f
                continue
            }

            // State: Crossing a zebra crosswalk across the road (hurries if light changes or traffic closes in!)
            if (p.walkState == PedestrianWalkState.CROSSING) {
                val crossSpeed = (p.cruiseSpeed * 1.05f).coerceIn(1.7f, 2.6f)
                val distTotal = VecMath.dist2D(p.crossStartX, p.crossStartZ, p.crossEndX, p.crossEndZ).coerceAtLeast(1f)
                val hornAlert = controls.hornPressed && playerMode == PlayerMode.DRIVING && pFocusDist < 22f
                val lightEnding = !canPedestrianCross(p.crossSignalId, p.crossRoadAxis) ||
                    pedestrianGreenRemainingSec(p.crossSignalId, p.crossRoadAxis) < 2.2f
                val playerApproaching = pFocusDist < 15.5f && abs(speedMs) > 2.2f
                var trafficApproaching = false
                if (isNear && pFocusDist < 75f) {
                    for (tv in traffic) {
                        if (abs(tv.speed) < 1.5f) continue
                        val td = VecMath.dist2D(p.x, p.z, tv.x, tv.z)
                        if (td < 12.5f) {
                            trafficApproaching = true
                            break
                        }
                    }
                }
                val hurry = hornAlert || lightEnding || playerApproaching || trafficApproaching
                val effectiveCrossSpeed = when {
                    hornAlert || playerApproaching || trafficApproaching -> crossSpeed * 1.62f
                    lightEnding -> crossSpeed * 1.42f
                    else -> crossSpeed
                }
                p.expression = if (hurry) FacialExpression.ALERT else FacialExpression.NEUTRAL
                p.lookYawDeg = VecMath.lerp(
                    p.lookYawDeg,
                    if (playerApproaching || hornAlert) {
                        (VecMath.wrapAngle(VecMath.headingFromDelta(busX - p.x, busZ - p.z) - p.headingRad) * VecMath.RAD_TO_DEG).coerceIn(-48f, 48f)
                    } else 0f,
                    dt * 5.0f
                )
                p.crossT += (effectiveCrossSpeed / distTotal) * dt
                val t = p.crossT.coerceIn(0f, 1f)
                p.x = VecMath.lerp(p.crossStartX, p.crossEndX, t)
                p.z = VecMath.lerp(p.crossStartZ, p.crossEndZ, t)
                p.headingRad = VecMath.headingFromDelta(p.crossEndX - p.crossStartX, p.crossEndZ - p.crossStartZ)
                p.currentSpeed = effectiveCrossSpeed
                p.walkPhase += dt * effectiveCrossSpeed * 3.85f
                if (t >= 1f) {
                    p.walkState = PedestrianWalkState.ON_SIDEWALK
                    p.crossCooldown = 9f + pedRng.nextFloat() * 8f
                    var bestSw = p.sidewalkIndex
                    var bestD = Float.MAX_VALUE
                    var bestDir = -p.sidewalkDir
                    sidewalks.forEachIndexed { idx, sw ->
                        val d1 = VecMath.dist2D(p.x, p.z, sw.x1, sw.z1)
                        if (d1 < bestD && world.roadClearance(sw.x1, sw.z1) >= 1.2f) {
                            bestD = d1; bestSw = idx; bestDir = 1
                        }
                        val d2 = VecMath.dist2D(p.x, p.z, sw.x2, sw.z2)
                        if (d2 < bestD && world.roadClearance(sw.x2, sw.z2) >= 1.2f) {
                            bestD = d2; bestSw = idx; bestDir = -1
                        }
                    }
                    p.sidewalkIndex = bestSw
                    p.sidewalkDir = bestDir
                    val sw = sidewalks.getOrNull(bestSw)
                    if (sw != null) {
                        val sx = if (bestDir > 0) sw.x1 else sw.x2
                        val sz = if (bestDir > 0) sw.z1 else sw.z2
                        if (world.roadClearance(sx, sz) >= 1.2f) {
                            p.x = sx; p.z = sz
                        } else {
                            p.x = (sw.x1 + sw.x2) * 0.5f
                            p.z = (sw.z1 + sw.z2) * 0.5f
                        }
                        p.targetX = if (bestDir > 0) sw.x2 else sw.x1
                        p.targetZ = if (bestDir > 0) sw.z2 else sw.z1
                    }
                }
                continue
            }

            // State: Waiting patiently on the curb for the road light to turn RED!
            if (p.walkState == PedestrianWalkState.WAITING_AT_CROSSWALK) {
                p.currentSpeed = VecMath.lerp(p.currentSpeed, 0f, dt * 8f)
                p.walkPhase += dt * 0.9f
                p.expression = if (pFocusDist < 12f && abs(speedMs) > 2f) FacialExpression.ALERT else FacialExpression.NEUTRAL
                p.headingRad = VecMath.moveAngleToward(
                    p.headingRad,
                    VecMath.headingFromDelta(p.crossEndX - p.x, p.crossEndZ - p.z),
                    dt * 4f
                )
                // Naturally track passing bus or nearby vehicles with head gaze while waiting at curb
                var gazeX = busX
                var gazeZ = busZ
                var gazeDist = pFocusDist
                if (isNear && pFocusDist > 16f) {
                    for (tv in traffic) {
                        val td = VecMath.dist2D(p.x, p.z, tv.x, tv.z)
                        if (td < gazeDist && td < 18f) {
                            gazeDist = td; gazeX = tv.x; gazeZ = tv.z
                        }
                    }
                }
                val relYaw = if (gazeDist < 20f) {
                    (VecMath.wrapAngle(VecMath.headingFromDelta(gazeX - p.x, gazeZ - p.z) - p.headingRad) * VecMath.RAD_TO_DEG).coerceIn(-46f, 46f)
                } else 0f
                p.lookYawDeg = VecMath.lerp(p.lookYawDeg, relYaw, dt * 4.2f)
                if (canPedestrianCross(p.crossSignalId, p.crossRoadAxis) &&
                    pedestrianGreenRemainingSec(p.crossSignalId, p.crossRoadAxis) > 2.0f
                ) {
                    p.walkState = PedestrianWalkState.CROSSING
                    p.crossT = 0f
                    p.expression = FacialExpression.NEUTRAL
                }
                continue
            }

            // Companion child stays close beside accompanying adult on sidewalk!
            val parent = p.companionOf
            if (parent != null && parent.walkState == PedestrianWalkState.ON_SIDEWALK) {
                val followDist = 1.15f
                val targetX = parent.x - sin(parent.headingRad) * followDist
                val targetZ = parent.z - cos(parent.headingRad) * followDist
                val cdx = targetX - p.x
                val cdz = targetZ - p.z
                val cDist = sqrt(cdx * cdx + cdz * cdz)
                if (cDist > 0.25f) {
                    val spd = (parent.currentSpeed + cDist * 1.1f).coerceAtMost(2.5f)
                    val cx = p.x + (cdx / cDist) * spd * dt
                    val cz = p.z + (cdz / cDist) * spd * dt
                    if (world.roadClearance(cx, cz) >= 1.15f) {
                        p.x = cx; p.z = cz
                    }
                    p.currentSpeed = VecMath.lerp(p.currentSpeed, spd, dt * 5f)
                    p.headingRad = VecMath.moveAngleToward(p.headingRad, VecMath.headingFromDelta(cdx, cdz), dt * 5.5f)
                    p.walkPhase += dt * p.currentSpeed * 4.4f
                } else {
                    p.currentSpeed = VecMath.lerp(p.currentSpeed, 0f, dt * 6f)
                    p.headingRad = VecMath.moveAngleToward(p.headingRad, parent.headingRad, dt * 4f)
                }
                val lookTx = if (playerMode == PlayerMode.ON_FOOT) playerX else busX
                val lookTz = if (playerMode == PlayerMode.ON_FOOT) playerZ else busZ
                val dLook = VecMath.dist2D(p.x, p.z, lookTx, lookTz)
                val targetYaw = if (dLook < 18f) {
                    (VecMath.wrapAngle(VecMath.headingFromDelta(lookTx - p.x, lookTz - p.z) - p.headingRad) * VecMath.RAD_TO_DEG).coerceIn(-40f, 40f)
                } else 0f
                p.lookYawDeg = VecMath.lerp(p.lookYawDeg, targetYaw, dt * 4.5f)
                p.expression = if (dLook < 14f) FacialExpression.FRIENDLY else FacialExpression.NEUTRAL
                continue
            }

            // Friendly head gaze, bus-stop recognition, shop entry & conversation initiation (near camera only!)
            val focusX = if (playerMode == PlayerMode.ON_FOOT) playerX else busX
            val focusZ = if (playerMode == PlayerMode.ON_FOOT) playerZ else busZ
            val focusDist = VecMath.dist2D(p.x, p.z, focusX, focusZ)
            val desiredLookYaw = if (focusDist < 20f) {
                (VecMath.wrapAngle(VecMath.headingFromDelta(focusX - p.x, focusZ - p.z) - p.headingRad) * VecMath.RAD_TO_DEG).coerceIn(-38f, 38f)
            } else 0f
            p.lookYawDeg = VecMath.lerp(p.lookYawDeg, desiredLookYaw, dt * 4f)
            p.isWaving = playerMode == PlayerMode.ON_FOOT && focusDist in 2.5f..8.0f && p.currentSpeed < 0.4f
            p.expression = if (p.isWaving || focusDist < 10f) FacialExpression.FRIENDLY else FacialExpression.NEUTRAL

            val honkedNear = controls.hornPressed && playerMode == PlayerMode.DRIVING && pFocusDist < 18f
            var threatVehX = busX
            var threatVehZ = busZ
            var closeTrafficThreat = false
            if (isNear && pFocusDist < 58f && !honkedNear) {
                for (tv in traffic) {
                    if (abs(tv.speed) < 1.2f) continue
                    val td = VecMath.dist2D(p.x, p.z, tv.x, tv.z)
                    if (td < 5.0f) {
                        threatVehX = tv.x
                        threatVehZ = tv.z
                        closeTrafficThreat = true
                        break
                    }
                }
            }
            if ((pFocusDist < 5.5f && abs(speedMs) > 0.6f) || honkedNear || closeTrafficThreat) {
                p.currentSpeed = VecMath.lerp(p.currentSpeed, 0f, dt * 7.5f)
                p.expression = FacialExpression.ALERT
                p.headingRad = VecMath.moveAngleToward(
                    p.headingRad,
                    VecMath.headingFromDelta(threatVehX - p.x, threatVehZ - p.z),
                    dt * (if (honkedNear) 6.0f else 4.2f)
                )
                // Gently step back away from the curb / close vehicle without leaving sidewalk
                val bdx = p.x - threatVehX
                val bdz = p.z - threatVehZ
                val bd = sqrt(bdx * bdx + bdz * bdz).coerceAtLeast(0.1f)
                val stepX = p.x + (bdx / bd) * 0.9f * dt
                val stepZ = p.z + (bdz / bd) * 0.9f * dt
                if (world.roadClearance(stepX, stepZ) >= 1.35f) {
                    val col = world.resolveCircleCollision(stepX, stepZ, 0.42f, includeProps = true)
                    p.x = col[0]; p.z = col[1]
                }
                continue
            }

            // Check natural behaviors while strolling nearby on sidewalks
            if (isNear && p.variant != 7) {
                // A) Enter nearby shop/café/market/terminal through its real doorway!
                if (p.buildingCooldown <= 0f && pedRng.nextInt(320) == 0) {
                    val shop = world.buildings.firstOrNull {
                        it.explorable && VecMath.dist2D(p.x, p.z, it.x + it.doorOffsetX, it.z + it.doorOffsetZ) < 11.5f
                    }
                    if (shop != null) {
                        p.doorX = shop.x + shop.doorOffsetX
                        p.doorZ = shop.z + shop.doorOffsetZ
                        p.walkState = PedestrianWalkState.ENTERING_BUILDING
                        continue
                    }
                }
                // B) Recognize nearby bus shelter & wait naturally
                if (p.stopCooldown <= 0f && pedRng.nextInt(420) == 0) {
                    val sh = world.busShelters.firstOrNull { VecMath.dist2D(p.x, p.z, it.x, it.z) < 9.5f }
                    if (sh != null) {
                        p.walkState = PedestrianWalkState.WAITING_AT_STOP
                        p.activityTimer = 5.0f + pedRng.nextFloat() * 6.0f
                        continue
                    }
                }
                // C) Start a friendly conversation with another nearby pedestrian!
                if (p.talkCooldown <= 0f && pedRng.nextInt(360) == 0) {
                    val partner = pedestrians.firstOrNull {
                        it !== p && !it.isOfficer && it.companionOf == null &&
                            it.talkCooldown <= 0f && it.walkState == PedestrianWalkState.ON_SIDEWALK &&
                            VecMath.dist2D(p.x, p.z, it.x, it.z) in 1.1f..2.6f
                    }
                    if (partner != null) {
                        val dur = 4.5f + pedRng.nextFloat() * 3.5f
                        p.walkState = PedestrianWalkState.CONVERSING
                        p.talkPartner = partner
                        p.activityTimer = dur
                        partner.walkState = PedestrianWalkState.CONVERSING
                        partner.talkPartner = p
                        partner.activityTimer = dur
                        continue
                    }
                }
            }

            // Natural idle pause on sidewalk
            if (p.pauseTimer > 0f) {
                p.pauseTimer -= dt
                p.currentSpeed = VecMath.lerp(p.currentSpeed, 0f, dt * 6f)
                p.walkPhase += dt * 1.0f
                continue
            }

            // Strictly follow concrete sidewalk segment endpoints!
            val sw = sidewalks.getOrNull(p.sidewalkIndex)
            if (sw == null) {
                p.currentSpeed = 0f
                continue
            }
            val destX = if (p.sidewalkDir > 0) sw.x2 else sw.x1
            val destZ = if (p.sidewalkDir > 0) sw.z2 else sw.z1
            val dx = destX - p.x
            val dz = destZ - p.z
            val dist = sqrt(dx * dx + dz * dz)
            if (dist < 1.2f) {
                // Check if a crosswalk is right here at the corner to cross legally on RED light!
                val cw = if (p.crossCooldown <= 0f && pedRng.nextInt(100) < 48) findNearbyCrosswalk(p.x, p.z) else null
                if (cw != null) {
                    val half = cw.roadWidth * 0.5f + 2.2f
                    if (cw.axis == "NS") {
                        val sideSign = if (p.x >= cw.x) 1f else -1f
                        p.crossStartX = cw.x + sideSign * half
                        p.crossStartZ = cw.z
                        p.crossEndX = cw.x - sideSign * half
                        p.crossEndZ = cw.z
                    } else {
                        val sideSign = if (p.z >= cw.z) 1f else -1f
                        p.crossStartX = cw.x
                        p.crossStartZ = cw.z + sideSign * half
                        p.crossEndX = cw.x
                        p.crossEndZ = cw.z - sideSign * half
                    }
                    p.x = p.crossStartX
                    p.z = p.crossStartZ
                    p.crossSignalId = cw.signalId
                    p.crossRoadAxis = cw.axis
                    p.walkState = if (canPedestrianCross(cw.signalId, cw.axis)) {
                        p.crossT = 0f
                        PedestrianWalkState.CROSSING
                    } else {
                        PedestrianWalkState.WAITING_AT_CROSSWALK
                    }
                    continue
                }
                // Otherwise turn around on the SAME sidewalk with a natural pause
                p.sidewalkDir = -p.sidewalkDir
                p.pauseTimer = if (p.variant == 7) 0.5f else 1.4f + pedRng.nextFloat() * 2.6f
                continue
            }

            // Pedestrian-to-pedestrian soft collision avoidance steering (prevents clipping/ghosting!)
            var steerX = dx / dist
            var steerZ = dz / dist
            if (isNear) {
                for (other in pedestrians) {
                    if (other === p || other.isInsideHidden) continue
                    val ox = p.x - other.x
                    val oz = p.z - other.z
                    if (abs(ox) > 1.2f || abs(oz) > 1.2f) continue
                    val odSq = ox * ox + oz * oz
                    if (odSq in 0.001f..0.85f) {
                        val od = sqrt(odSq)
                        val push = (0.92f - od) * 1.4f
                        steerX += (ox / od) * push
                        steerZ += (oz / od) * push
                    }
                }
            }
            val sLen = sqrt(steerX * steerX + steerZ * steerZ).coerceAtLeast(0.01f)
            steerX /= sLen; steerZ /= sLen

            val desiredHeading = VecMath.headingFromDelta(steerX, steerZ)
            p.headingRad = VecMath.moveAngleToward(p.headingRad, desiredHeading, dt * 5.0f)
            val targetSpd = p.cruiseSpeed * if (dist < 2.6f) 0.65f else 1.0f
            p.currentSpeed = VecMath.lerp(p.currentSpeed, targetSpd, dt * 4.2f)
            var candPx = p.x + steerX * p.currentSpeed * dt
            var candPz = p.z + steerZ * p.currentSpeed * dt
            if (isNear) {
                val resolved = world.resolveCircleCollision(candPx, candPz, 0.42f, includeProps = true)
                candPx = resolved[0]; candPz = resolved[1]
            }
            // Safety guard: never allow an ON_SIDEWALK pedestrian to step into asphalt!
            if (world.roadClearance(candPx, candPz) < 1.15f) {
                p.x = VecMath.lerp(p.x, (sw.x1 + sw.x2) * 0.5f, 0.25f)
                p.z = VecMath.lerp(p.z, (sw.z1 + sw.z2) * 0.5f, 0.25f)
                p.sidewalkDir = -p.sidewalkDir
            } else {
                p.x = candPx
                p.z = candPz
            }
            val phaseRate = if (p.variant == 7) 2.75f else 3.85f
            p.walkPhase += dt * p.currentSpeed * phaseRate
        }
    }

    private fun stepAnimals(dt: Float) {
        for (a in animals) {
            a.phase += dt * 0.9f
            a.headingRad = sin(a.phase * 0.4f) * 1.4f
            a.x = a.homeX + sin(a.phase * 0.2f) * 5f
            a.z = a.homeZ + cos(a.phase * 0.2f) * 5f
        }
    }

    private fun updateContextPrompt() {
        prompt = when (playerMode) {
            PlayerMode.IN_INTERIOR -> {
                val b = activeBuilding
                when {
                    interiorZ > 2.4f -> InteractionPrompt(InteractionKind.EXIT_BUILDING, "SALIR", b?.displayName ?: "")
                    interiorZ < -1.0f && b?.interiorType == InteriorType.CAFE ->
                        InteractionPrompt(InteractionKind.BUY_COFFEE, "COMPRAR CAFÉ", "Restaura energía", cost = 65)
                    interiorZ < -1.0f && b?.interiorType == InteriorType.TERMINAL_OFFICE ->
                        InteractionPrompt(InteractionKind.ACCEPT_TICKET, "VER RUTAS", "Taquilla de viajes")
                    interiorZ < -1.0f && b?.interiorType == InteriorType.COLONIAL_HOUSE ->
                        InteractionPrompt(InteractionKind.REST_SLEEP, "DESCANSAR", "Avanzar al amanecer")
                    interiorZ < -1.0f && b?.interiorType == InteriorType.WORKSHOP_BAY ->
                        InteractionPrompt(InteractionKind.REPAIR, "REPARAR AUTOBÚS", "Taller completo", cost = ((damageRatio * 750f).toInt() + 120))
                    interiorZ < -1.0f && b?.interiorType == InteriorType.CUSTOMS_OFFICE ->
                        InteractionPrompt(InteractionKind.BORDER_CHECK, "SELLAR ADUANA", "Abrir barrera sur")
                    interiorZ < -1.0f && b?.interiorType == InteriorType.DEPOT_OFFICE ->
                        InteractionPrompt(InteractionKind.OPEN_GARAGE, "ABRIR GARAJE", "Gestionar flota en base")
                    else -> InteractionPrompt()
                }
            }
            PlayerMode.ON_FOOT -> {
                val dBus = VecMath.dist2D(playerX, playerZ, busX, busZ)
                if (dBus < 6.5f) {
                    InteractionPrompt(InteractionKind.BOARD_BUS, "SUBIR AL AUTOBÚS", activeBusSpec?.name ?: "")
                } else {
                    var found: InteractionPrompt? = null
                    for (b in world.buildings) {
                        if (!b.explorable) continue
                        val doorX = b.x + b.doorOffsetX
                        val doorZ = b.z + b.doorOffsetZ
                        if (VecMath.dist2D(playerX, playerZ, doorX, doorZ) < 6.0f) {
                            found = InteractionPrompt(InteractionKind.ENTER_BUILDING, "ENTRAR", b.displayName, buildingId = b.id)
                            break
                        }
                    }
                    found ?: InteractionPrompt()
                }
            }
            PlayerMode.DRIVING -> {
                val m = activeMission
                if (m != null && !m.passengersPickedUp && VecMath.dist2D(busX, busZ, m.originCity.x, m.originCity.z) < 48f && abs(speedMs) < 3f) {
                    InteractionPrompt(InteractionKind.BOARD_PASSENGERS, "ABORDAR PASAJEROS", "${m.contract.passengers} en espera")
                } else if (m != null && m.passengersPickedUp && VecMath.dist2D(busX, busZ, m.destinationCity.x, m.destinationCity.z) < 48f && abs(speedMs) < 3.5f) {
                    InteractionPrompt(InteractionKind.UNLOAD_PASSENGERS, "FINALIZAR RUTA", "Desembarcar en ${m.destinationCity.shortName}")
                } else {
                    var zonePrompt: InteractionPrompt? = null
                    for (sz in world.serviceZones) {
                        if (VecMath.dist2D(busX, busZ, sz.x, sz.z) < sz.radius + 4f && abs(speedMs) < 4f) {
                            zonePrompt = when (sz.kind) {
                                ServiceKind.GAS -> if (fuelRatio < 0.96f) {
                                    InteractionPrompt(InteractionKind.REFUEL, "RECARGAR DIÉSEL", sz.cityName, cost = ((1f - fuelRatio) * 520f).toInt().coerceAtLeast(80))
                                } else null
                                ServiceKind.WORKSHOP -> if (damageRatio > 0.03f) {
                                    InteractionPrompt(InteractionKind.REPAIR, "REPARAR EN TALLER", sz.cityName, cost = (damageRatio * 780f).toInt().coerceAtLeast(120))
                                } else null
                                ServiceKind.BORDER_GATE -> if (borderGateOpenAnim < 0.5f) {
                                    InteractionPrompt(InteractionKind.BORDER_CHECK, "CONTROL ADUANA", "Solicitar paso fronterizo")
                                } else null
                                ServiceKind.GARAGE_DEPOT ->
                                    InteractionPrompt(InteractionKind.OPEN_GARAGE, "GARAJE DE FLOTA", "Cambiar o pintar buses")
                            }
                            if (zonePrompt != null) break
                        }
                    }
                    zonePrompt ?: InteractionPrompt()
                }
            }
        }
    }

    fun snapshot(): HudSnapshot {
        val nearest = world.nearestCity(
            if (playerMode == PlayerMode.DRIVING) busX else playerX,
            if (playerMode == PlayerMode.DRIVING) busZ else playerZ
        )
        val m = activeMission
        val tx: Float? = if (m != null) {
            if (m.passengersPickedUp) m.destinationCity.x else m.originCity.x
        } else null
        val tz: Float? = if (m != null) {
            if (m.passengersPickedUp) m.destinationCity.z else m.originCity.z
        } else null
        val tLabel = if (m != null) {
            if (m.passengersPickedUp) m.destinationCity.shortName else "Abordar • ${m.originCity.shortName}"
        } else ""
        val distM = if (tx != null && tz != null) VecMath.dist2D(busX, busZ, tx, tz) else 0f

        return HudSnapshot(
            playerMode = playerMode,
            speedKmh = abs(speedMs) * 3.6f,
            rpmRatio = rpmRatio,
            gear = gear,
            steerAngle = steerVisual,
            fuelRatio = fuelRatio,
            damageRatio = damageRatio,
            lightsOn = lightsOn,
            leftSignal = leftSignal,
            rightSignal = rightSignal,
            hazardsOn = hazardsOn,
            doorOpen = doorOpen,
            wipersOn = wipersOn || weather == WeatherType.RAIN || weather == WeatherType.STORM,
            hornActive = controls.hornPressed,
            cameraMode = cameraMode,
            timeOfDay = timeOfDay,
            weather = weather,
            busX = busX,
            busZ = busZ,
            busHeadingRad = busHeadingRad,
            playerX = playerX,
            playerZ = playerZ,
            playerHeadingRad = playerHeadingRad,
            nearestCityName = nearest.name,
            interiorName = activeBuilding?.displayName ?: "",
            gpsTargetX = tx,
            gpsTargetZ = tz,
            gpsTargetLabel = tLabel,
            gpsDistanceM = distM,
            prompt = prompt,
            statusBanner = statusBanner,
            energyRatio = energyRatio,
            boardingProgress = boardingCount,
            passengerCount = seatedPassengersCount,
            trafficCount = traffic.size,
            checkpointAlert = VecMath.dist2D(busX, busZ, 218f, 310f) < 28f && borderGateOpenAnim < 0.5f,
            fps = currentFps,
            signalBlinkOn = signalBlinkOn,
            emergencyActive = activeAccidents.isNotEmpty(),
            emergencyLabel = activeAccidents.firstOrNull()?.let { acc ->
                val arriving = acc.police.state == EmergencyState.ON_SCENE || acc.ambulance.state == EmergencyState.ON_SCENE
                if (arriving) "EMERGENCIA EN ESCENA • POLICÍA Y AMBULANCIA"
                else "EMERGENCIA DESPACHADA • SIRENAS EN CAMINO"
            } ?: "",
            hasAyudante = hasAyudante,
            inBusAisle = inBusAisle,
            uncollectedFares = uncollectedFares,
            faresCollected = faresCollected,
            fareEarnedQ = fareEarnedQ,
            ayudanteCallout = ayudanteCallout,
            challengeTitle = challengeTitle,
            challengeLimitKmh = challengeLimitKmh,
            challengeTimeLeftSec = challengeTimeLeftSec,
            challengeStars = challengeStars,
            challengeViolations = challengeViolations,
            hoodOpen = hoodOpen,
            jakeBrakeOn = jakeBrakeOn,
            engineTempC = engineTempC.toInt(),
            turboBoostBar = turboBoostBar
        )
    }
}
