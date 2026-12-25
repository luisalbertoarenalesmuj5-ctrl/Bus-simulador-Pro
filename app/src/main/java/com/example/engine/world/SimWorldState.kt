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
import kotlin.random.Random

interface SimulationCallbacks {
    fun onMissionBoarded(count: Int)
    fun onMissionCompleted(mission: ActiveMissionState, netReward: Int, bonusTip: Int)
    fun onSpendRequest(cost: Int, onApproved: () -> Unit)
    fun onBannerMessage(message: String)
    fun onConditionPersist(busId: String, fuelRatio: Float, damageRatio: Float)
    fun onTicketDeskOpened()
    fun onGarageOpened()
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

    // Bus physical state
    var busX: Float = 2f
    var busZ: Float = 14f
    var busHeadingRad: Float = Math.PI.toFloat() // facing -Z toward Terminal Central & Antigua turn
    var speedMs: Float = 0f // m/s signed
    var steerVisual: Float = 0f // -1..1
    var wheelSpinRad: Float = 0f
    var bodyPitchDeg: Float = 0f
    var bodyRollDeg: Float = 0f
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
    var doorAnim: Float = 0f // 0..1
    var wipersOn: Boolean = false
    var wiperPhase: Float = 0f
    private var prevSignalBlink = false
    private var blinkTimer = 0f
    var signalBlinkOn = false

    // Driver 3D human character state
    var playerMode: PlayerMode = PlayerMode.DRIVING
    var playerX: Float = 5f
    var playerZ: Float = 14f
    var playerHeadingRad: Float = 0f
    var playerWalkPhase: Float = 0f
    var playerSpeed: Float = 0f
    var energyRatio: Float = 1f
    var activeBuilding: BuildingObj? = null
    var interiorX: Float = 0f
    var interiorZ: Float = 3.2f

    // Camera state
    var cameraMode: CameraMode = CameraMode.CHASE
    var camYawOffset: Float = 0f
    var camPitchDeg: Float = 10f

    // Environment
    var timeOfDay: Float = 10.5f // 0..24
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

    private fun spawnTraffic() {
        val rng = Random(91)
        val palette = listOf(
            floatArrayOf(0.86f, 0.22f, 0.20f),
            floatArrayOf(0.18f, 0.45f, 0.80f),
            floatArrayOf(0.88f, 0.88f, 0.90f),
            floatArrayOf(0.24f, 0.28f, 0.34f),
            floatArrayOf(0.92f, 0.62f, 0.14f),
            floatArrayOf(0.20f, 0.60f, 0.42f)
        )
        world.trafficLoops.forEachIndexed { loopIdx, loop ->
            val count = if (loopIdx == 2) 3 else 5
            for (i in 0 until count) {
                val wpIdx = (i * loop.size / count) % loop.size
                val nextIdx = (wpIdx + 1) % loop.size
                val a = loop[wpIdx]
                val b = loop[nextIdx]
                val t = rng.nextFloat() * 0.4f
                val x = VecMath.lerp(a.x, b.x, t)
                val z = VecMath.lerp(a.z, b.z, t)
                val heading = VecMath.headingFromDelta(b.x - a.x, b.z - a.z)
                val kind = when {
                    loopIdx == 0 && i == 1 -> TrafficKind.POLICE
                    loopIdx == 1 && i == 2 -> TrafficKind.AMBULANCE
                    loopIdx == 0 && i == 3 -> TrafficKind.FIRE_TRUCK
                    loopIdx == 2 && i == 1 -> TrafficKind.POLICE
                    i % 4 == 0 -> TrafficKind.TRUCK
                    i % 3 == 0 -> TrafficKind.PICKUP
                    i % 2 == 0 -> TrafficKind.MICROBUS
                    else -> TrafficKind.SEDAN
                }
                val col = when (kind) {
                    TrafficKind.POLICE -> floatArrayOf(0.10f, 0.24f, 0.46f)
                    TrafficKind.AMBULANCE -> floatArrayOf(0.95f, 0.95f, 0.96f)
                    TrafficKind.FIRE_TRUCK -> floatArrayOf(0.82f, 0.12f, 0.12f)
                    else -> palette[rng.nextInt(palette.size)]
                }
                traffic += TrafficVehicle(
                    kind = kind,
                    loopIndex = loopIdx,
                    waypointIndex = nextIdx,
                    x = x,
                    z = z,
                    headingRad = heading,
                    speed = 9f,
                    maxSpeed = if (kind == TrafficKind.TRUCK) 10.5f else 14f,
                    r = col[0], g = col[1], b = col[2]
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
        world.cities.forEach { city ->
            val count = if (city.id == "guatemala_city" || city.id == "antigua") 5 else 3
            for (i in 0 until count) {
                val ox = (rng.nextFloat() - 0.5f) * 26f
                val oz = (rng.nextFloat() - 0.5f) * 26f
                val s = shirts[rng.nextInt(shirts.size)]
                val isOfficer = city.hasBorderControl && i == 0 || (city.id == "escuintla" && i == 0)
                val variant = if (isOfficer) {
                    3
                } else {
                    when ((i + city.name.length) % 7) {
                        0 -> 1 // casual_woman
                        1 -> 2 // business_man
                        2 -> 4 // doctor
                        3 -> 5 // business_woman
                        4 -> 6 // construction_worker
                        5 -> 7 // runner_woman
                        else -> 0 // casual_man
                    }
                }
                val startX = city.x + ox + 10f
                val startZ = city.z + oz + 10f
                val homeX = city.x + 12f
                val homeZ = city.z + 12f
                val cruise = when {
                    isOfficer -> 0f
                    variant == 7 -> 3.85f + rng.nextFloat() * 0.65f // realistic jogger
                    else -> 1.45f + rng.nextFloat() * 0.75f // natural walk pace
                }
                pedestrians += PedestrianNpc(
                    x = startX,
                    z = startZ,
                    headingRad = rng.nextFloat() * 6.28f,
                    homeX = homeX,
                    homeZ = homeZ,
                    walkPhase = rng.nextFloat() * 6.28f,
                    walkAngle = rng.nextFloat() * 6.28f,
                    shirtR = if (isOfficer) 0.14f else s[0],
                    shirtG = if (isOfficer) 0.24f else s[1],
                    shirtB = if (isOfficer) 0.34f else s[2],
                    isOfficer = isOfficer,
                    variant = variant,
                    targetX = homeX + (rng.nextFloat() - 0.5f) * 26f,
                    targetZ = homeZ + (rng.nextFloat() - 0.5f) * 26f,
                    currentSpeed = cruise * 0.6f,
                    cruiseSpeed = cruise,
                    pauseTimer = if (isOfficer) 0f else rng.nextFloat() * 1.4f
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
            busHeadingRad = Math.PI.toFloat() // facing north straight into the 7 bus bays
        } else {
            busX = c.x + 2f
            busZ = c.z + 10f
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
        boardingTimer = 0f
        busX = mission.originCity.x + 3f
        busZ = mission.originCity.z + 12f
        speedMs = 0f
        playerMode = PlayerMode.DRIVING
        activeBuilding = null
        doorOpen = true
        spawnWaitingPassengers(mission.originCity.x, mission.originCity.z, mission.contract.passengers)
        audio.triggerDoorHiss()
        showBanner("Ruta iniciada: ${mission.contract.title}. Aborda pasajeros.")
    }

    private fun spawnWaitingPassengers(cx: Float, cz: Float, count: Int) {
        boardingPassengers.clear()
        val visualCount = count.coerceIn(3, 8)
        for (i in 0 until visualCount) {
            val variant = when (i % 7) {
                0 -> 5 // business_woman
                1 -> 2 // business_man
                2 -> 1 // casual_woman
                3 -> 4 // doctor
                4 -> 6 // construction_worker
                5 -> 0 // casual_man
                else -> 7 // runner_woman
            }
            val qx = cx + 8.5f + (i % 2) * 1.15f
            val qz = cz + 14.5f - (i / 2) * 1.55f
            boardingPassengers += PassengerActor(
                x = qx,
                y = 0.02f,
                z = qz,
                headingRad = Math.PI.toFloat() * -0.5f,
                walkPhase = pedRng.nextFloat() * 6.28f,
                speed = 0f,
                variant = variant,
                stage = PassengerStage.WAITING_AT_STOP,
                queueIndex = i,
                maxWalkSpeed = 1.75f + (i % 3) * 0.2f
            )
        }
    }

    private fun busDoorWorldPos(outsideOffset: Float): Pair<Float, Float> {
        // Right-side front passenger door (-X local side in glTF right-handed frame, +3.1m forward)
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
        unloadOriginX = destX + 10f
        unloadOriginZ = destZ + 8f
    }

    fun showBanner(msg: String) {
        statusBanner = msg
        bannerTimer = 4.2f
        callbacks.onBannerMessage(msg)
    }

    fun toggleLights() {
        lightsOn = !lightsOn
        showBanner(if (lightsOn) "Faros encendidos" else "Faros apagados")
    }

    fun toggleLeftSignal() {
        leftSignal = !leftSignal
        if (leftSignal) {
            rightSignal = false
            hazardsOn = false
        }
    }

    fun toggleRightSignal() {
        rightSignal = !rightSignal
        if (rightSignal) {
            leftSignal = false
            hazardsOn = false
        }
    }

    fun toggleHazards() {
        hazardsOn = !hazardsOn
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
                if (d < 42f) {
                    if (boardingPassengers.isEmpty()) {
                        spawnWaitingPassengers(mission.originCity.x, mission.originCity.z, mission.contract.passengers)
                    }
                    boardingTimer = 0.01f
                    showBanner("Abordando pasajeros en ${mission.originCity.shortName}...")
                }
            } else if (boardingPassengers.isEmpty() && abs(speedMs) < 1.5f) {
                // Free-roam realistic stop pickup: up to 3 waiting commuters walk onto the bus
                val shelter = world.busShelters.minByOrNull { VecMath.dist2D(busX, busZ, it.x, it.z) }
                if (shelter != null && VecMath.dist2D(busX, busZ, shelter.x, shelter.z) < 28f) {
                    val (doorOutX, doorOutZ) = busDoorWorldPos(5.2f)
                    for (i in 0 until 3) {
                        val variant = (i * 2 + 1) % 7
                        boardingPassengers += PassengerActor(
                            x = shelter.x + (i - 1) * 1.1f + (doorOutX - shelter.x) * 0.15f,
                            y = 0.02f,
                            z = shelter.z + (doorOutZ - shelter.z) * 0.15f,
                            headingRad = 0f,
                            walkPhase = i * 1.7f,
                            speed = 0f,
                            variant = variant,
                            stage = PassengerStage.WAITING_AT_STOP,
                            queueIndex = i,
                            maxWalkSpeed = 1.75f + i * 0.15f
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
    }

    fun cycleCamera() {
        cameraMode = when (cameraMode) {
            CameraMode.CHASE -> CameraMode.COCKPIT
            CameraMode.COCKPIT -> CameraMode.TOP_DOWN
            CameraMode.TOP_DOWN -> CameraMode.CHASE
        }
        camYawOffset = 0f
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
            // Place driver next to real passenger doors (-X local side in glTF right-handed frame)
            val rightX = -cos(busHeadingRad)
            val rightZ = sin(busHeadingRad)
            playerX = busX + rightX * 2.8f
            playerZ = busZ + rightZ * 2.8f
            playerHeadingRad = busHeadingRad
            playerMode = PlayerMode.ON_FOOT
            camYawOffset = 0f
            showBanner("Modo conductor a pie activo")
        } else if (playerMode == PlayerMode.ON_FOOT) {
            val d = VecMath.dist2D(playerX, playerZ, busX, busZ)
            if (d < 6.5f) {
                playerMode = PlayerMode.DRIVING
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
        val bonusTip = if (m.damageTaken < 0.08f) 220 else 60
        val net = (m.contract.reward - dmgPenalty + bonusTip).coerceAtLeast(300)
        callbacks.onMissionCompleted(m, net, bonusTip)
        activeMission = null
        boardingCount = 0
        showBanner("¡Ruta completada! +Q$net ganados • Pasajeros bajando...")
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

        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) statusBanner = ""
        }
        if (impactCooldown > 0f) impactCooldown -= dt

        // Blinker timer
        blinkTimer += dt
        if (blinkTimer >= 0.42f) {
            blinkTimer = 0f
            signalBlinkOn = !signalBlinkOn
            if (signalBlinkOn && (leftSignal || rightSignal || hazardsOn) && isPlaying && !isPaused) {
                audio.triggerSignalClick()
            }
        }
        prevSignalBlink = signalBlinkOn

        // Door & wiper animations
        val targetDoor = if (doorOpen) 1f else 0f
        doorAnim = VecMath.lerp(doorAnim, targetDoor, dt * 3.8f)
        if (wipersOn || weather == WeatherType.RAIN || weather == WeatherType.STORM) {
            wiperPhase += dt * (if (weather == WeatherType.STORM) 5.2f else 3.2f)
        } else {
            wiperPhase = VecMath.lerp(wiperPhase, 0f, dt * 4f)
        }

        // Border barrier auto-close
        if (borderGateOpenAnim > 0f) {
            val dBorder = VecMath.dist2D(busX, busZ, 218f, 310f)
            if (dBorder > 26f) {
                borderGateOpenAnim = (borderGateOpenAnim - dt * 0.5f).coerceAtLeast(0f)
            }
        }

        // Day/night progression
        if (autoTime && isPlaying && !isPaused) {
            timeOfDay = (timeOfDay + dt * 0.025f) % 24f
        }

        // Storm lightning
        if (weather == WeatherType.STORM) {
            lightningTimer -= dt
            if (lightningTimer <= 0f) {
                lightningFlash = 1.0f
                lightningTimer = 7f + Random.nextFloat() * 9f
                if (isPlaying) audio.triggerThunder()
            }
        }
        if (lightningFlash > 0f) {
            lightningFlash = (lightningFlash - dt * 2.4f).coerceAtLeast(0f)
        }

        // Rain physics
        val rainActive = weather == WeatherType.RAIN || weather == WeatherType.STORM
        audio.rainIntensity = when (weather) {
            WeatherType.RAIN -> if (isPlaying) 0.55f else 0f
            WeatherType.STORM -> if (isPlaying) 0.95f else 0f
            else -> 0f
        }
        if (rainActive) {
            for (drop in rainDrops) {
                drop.y -= drop.speed * dt
                if (drop.y < -1f) {
                    drop.y = 18f + Random.nextFloat() * 6f
                }
            }
        }

        // Look drag
        val (dyaw, dpitch) = controls.consumeLookDelta()
        if (dyaw != 0f || dpitch != 0f) {
            camYawOffset = VecMath.wrapAngle(camYawOffset - dyaw * 0.006f)
            camPitchDeg = VecMath.clamp(camPitchDeg + dpitch * 0.09f, -6f, 36f)
        }

        if (isPaused) {
            audio.engineOn = false
            audio.hornOn = false
            return
        }

        // Update traffic & world life even behind the menu for living preview!
        stepTraffic(dt)
        stepPedestrians(dt)
        stepAnimals(dt)

        if (!isPlaying) {
            audio.engineOn = false
            audio.hornOn = false
            return
        }

        audio.masterVolume = settings.masterVolume
        audio.hornOn = controls.hornPressed && playerMode == PlayerMode.DRIVING
        audio.engineOn = playerMode == PlayerMode.DRIVING && fuelRatio > 0.005f

        when (playerMode) {
            PlayerMode.DRIVING -> stepDriving(dt)
            PlayerMode.ON_FOOT -> stepOnFoot(dt)
            PlayerMode.IN_INTERIOR -> stepInterior(dt)
        }

        stepMissionBoarding(dt)
        updateContextPrompt()

        // Periodic persistence of fuel & damage
        persistTimer += dt
        if (persistTimer >= 5f) {
            persistTimer = 0f
            activeBusSpec?.let { callbacks.onConditionPersist(it.id, fuelRatio, damageRatio) }
        }
    }

    private fun stepDriving(dt: Float) {
        val spec = activeBusSpec ?: return
        val maxSpeedMs = (spec.maxSpeedKmh / 3.6f) * (1f + (engineLevel - 1) * 0.08f) * (1f - damageRatio * 0.25f)
        val accelRate = spec.acceleration * (1f + (engineLevel - 1) * 0.12f)
        val brakeRate = spec.braking * (1f + (brakeLevel - 1) * 0.14f)

        val throttle = if (fuelRatio > 0.005f) controls.throttle else 0f
        val brake = controls.brake

        // Auto-gearbox switching
        if (settings.autoGearbox) {
            val kmh = abs(speedMs) * 3.6f
            gear = when {
                speedMs < -0.5f -> Gear.R
                brake > 0.2f && speedMs <= 0.4f -> Gear.R
                throttle > 0.05f && speedMs >= -0.3f -> {
                    when {
                        kmh < 22f -> Gear.D
                        else -> Gear.D
                    }
                }
                else -> if (speedMs < -0.1f) Gear.R else Gear.D
            }
        }

        // Smooth steering wheel response
        val steerTarget = controls.steer
        steerVisual = VecMath.lerp(steerVisual, steerTarget, dt * (if (abs(steerTarget) > 0.05f) 6.5f else 5.2f))

        // Forward / Reverse force
        val prevSpeed = speedMs
        if (gear == Gear.N) {
            speedMs *= (1f - dt * 0.55f)
        } else if (gear == Gear.R || (settings.autoGearbox && brake > 0.15f && speedMs <= 0.2f)) {
            val revInput = if (settings.autoGearbox) brake else throttle
            if (revInput > 0.02f) {
                speedMs = (speedMs - accelRate * 0.55f * revInput * dt).coerceAtLeast(-maxSpeedMs * 0.32f)
            } else {
                speedMs = VecMath.lerp(speedMs, 0f, dt * 1.4f)
            }
            if (!settings.autoGearbox && brake > 0.02f) {
                speedMs = VecMath.lerp(speedMs, 0f, dt * (brakeRate / 4f))
            }
        } else {
            val ratioCap = if (settings.autoGearbox) 1f else gear.ratio.coerceAtLeast(0.25f)
            if (throttle > 0.02f && !doorOpen) {
                speedMs += accelRate * throttle * dt * (1.15f - abs(speedMs) / (maxSpeedMs * ratioCap + 4f)).coerceAtLeast(0.15f)
                speedMs = speedMs.coerceAtMost(maxSpeedMs * ratioCap)
            } else if (throttle > 0.02f && doorOpen) {
                // Soft speed limiter with door open for realism
                speedMs = (speedMs + accelRate * 0.3f * throttle * dt).coerceAtMost(3.5f)
            } else {
                speedMs *= (1f - dt * 0.42f)
            }
            if (brake > 0.02f) {
                if (prevSpeed > 6.5f && brake > 0.65f) audio.triggerAirBrake()
                speedMs = (speedMs - brakeRate * brake * dt).coerceAtLeast(0f)
            }
        }

        // Dynamic body pitch/roll suspension feedback
        val accelDelta = (speedMs - prevSpeed) / dt
        bodyPitchDeg = VecMath.lerp(bodyPitchDeg, VecMath.clamp(-accelDelta * 0.35f, -3.5f, 3.5f), dt * 6f)
        val turnStrength = (speedMs / (maxSpeedMs * 0.55f + 4f)).coerceIn(-1f, 1f)
        bodyRollDeg = VecMath.lerp(bodyRollDeg, steerVisual * turnStrength * 3.8f, dt * 6f)

        // Turning radius physics
        if (abs(speedMs) > 0.15f) {
            val speedFactor = VecMath.clamp(abs(speedMs) / 7f, 0.25f, 1.0f)
            val highSpeedStability = VecMath.clamp(1.15f - abs(speedMs) / 48f, 0.55f, 1.0f)
            val dir = if (speedMs >= 0f) 1f else -1f
            busHeadingRad = VecMath.wrapAngle(
                busHeadingRad - steerVisual * spec.turnRate * speedFactor * highSpeedStability * dir * dt
            )
        }

        // Move bus
        val dx = sin(busHeadingRad) * speedMs * dt
        val dz = cos(busHeadingRad) * speedMs * dt
        val nextX = busX + dx
        val nextZ = busZ + dz

        // Border barrier stop check if gate closed
        val nearGate = abs(nextX - 220f) < 3.2f && abs(nextZ - 310f) < 7.0f
        if (nearGate && borderGateOpenAnim < 0.5f && abs(speedMs) > 0.2f) {
            speedMs = -speedMs * 0.2f
            showBanner("Detente en la Aduana e interactúa para pasar")
        } else {
            val res = world.resolveCircleCollision(nextX, nextZ, spec.width * 0.55f + 0.6f)
            busX = res[0]
            busZ = res[1]
            if (res[2] > 0.5f && abs(speedMs) > 2.2f && impactCooldown <= 0f) {
                registerImpact(abs(speedMs) * 0.015f)
                speedMs *= -0.25f
            }
        }

        // Traffic collision check
        for (v in traffic) {
            val dist = VecMath.dist2D(busX, busZ, v.x, v.z)
            if (dist < 3.8f && impactCooldown <= 0f && abs(speedMs) > 2.5f) {
                registerImpact(abs(speedMs) * 0.02f)
                speedMs *= 0.25f
                v.speed = 0f
            }
        }

        // Wheel spin & fuel consumption
        wheelSpinRad += (speedMs / 0.52f) * dt
        val distMeters = abs(speedMs) * dt
        if (distMeters > 0.001f) {
            val fuelUsed = (distMeters / 1000f) * spec.fuelBurnPerKm / spec.fuelTankL * 14f
            fuelRatio = (fuelRatio - fuelUsed).coerceAtLeast(0f)
        }

        // Engine RPM estimation for audio + dashboard tachometer
        val kmh = abs(speedMs) * 3.6f
        val targetRpm = VecMath.clamp(0.16f + (kmh % 28f) / 36f + throttle * 0.25f, 0.16f, 0.98f)
        rpmRatio = VecMath.lerp(rpmRatio, targetRpm, dt * 7f)
        audio.engineRpm = rpmRatio
        audio.throttleLoad = throttle

        // Gentle energy drain while driving long stretches
        energyRatio = (energyRatio - dt * 0.0005f).coerceAtLeast(0.15f)
    }

    private fun registerImpact(amount: Float) {
        impactCooldown = 0.8f
        damageRatio = (damageRatio + amount).coerceAtMost(1f)
        activeMission = activeMission?.let { it.copy(damageTaken = (it.damageTaken + amount).coerceAtMost(1f)) }
        audio.triggerImpact()
        showBanner("¡Colisión! Daño mecánico +${(amount * 100).toInt()}%")
    }

    private fun stepOnFoot(dt: Float) {
        val jx = controls.joyX
        val jy = controls.joyY
        val mag = kotlin.math.sqrt(jx * jx + jy * jy)
        if (mag > 0.08f) {
            val moveSpeed = if (controls.runPressed) 8.4f else 4.2f
            val baseYaw = playerHeadingRad + camYawOffset
            val inputAngle = kotlin.math.atan2(jx, -jy)
            val worldDir = baseYaw + inputAngle * 0.35f
            val fx = sin(worldDir)
            val fz = cos(worldDir)
            // Keep intuitive screen-aligned movement using camera forward/right
            val camForwardX = sin(playerHeadingRad + camYawOffset)
            val camForwardZ = cos(playerHeadingRad + camYawOffset)
            val camRightX = cos(playerHeadingRad + camYawOffset)
            val camRightZ = -sin(playerHeadingRad + camYawOffset)
            val vx = (camForwardX * -jy + camRightX * jx) * moveSpeed
            val vz = (camForwardZ * -jy + camRightZ * jx) * moveSpeed
            val res = world.resolveCircleCollision(playerX + vx * dt, playerZ + vz * dt, 0.65f)
            playerX = res[0]
            playerZ = res[1]
            playerHeadingRad = VecMath.moveAngleToward(playerHeadingRad, VecMath.headingFromDelta(vx, vz), dt * 6f)
            playerWalkPhase += dt * (if (controls.runPressed) 13f else 8f)
            playerSpeed = moveSpeed * mag.coerceAtMost(1f)
            if (controls.runPressed) energyRatio = (energyRatio - dt * 0.008f).coerceAtLeast(0.15f)
            // Silence unused warning
            @Suppress("UNUSED_VARIABLE") val unused = fx + fz
        } else {
            playerSpeed = VecMath.lerp(playerSpeed, 0f, dt * 10f)
        }
    }

    private fun stepInterior(dt: Float) {
        val jx = controls.joyX
        val jy = controls.joyY
        val mag = kotlin.math.sqrt(jx * jx + jy * jy)
        if (mag > 0.08f) {
            val speed = if (controls.runPressed) 5.5f else 3.2f
            interiorX = (interiorX + jx * speed * dt).coerceIn(-5.2f, 5.2f)
            interiorZ = (interiorZ + jy * speed * dt).coerceIn(-3.6f, 4.4f)
            playerHeadingRad = VecMath.headingFromDelta(jx, jy)
            playerWalkPhase += dt * 9f
            playerSpeed = speed
        } else {
            playerSpeed = VecMath.lerp(playerSpeed, 0f, dt * 10f)
        }
    }

    private fun stepMissionBoarding(dt: Float) {
        val mission = activeMission

        // 1. Disembarking burst animation at destination
        if (unloadBurstTimer > 0f) {
            unloadBurstTimer += dt
            if (unloadSpawnedCount < unloadTargetCount && unloadBurstTimer >= 0.55f) {
                unloadBurstTimer = 0.01f
                val (dx, dz) = busDoorWorldPos(0.95f)
                val (outX, outZ) = busDoorWorldPos(4.0f)
                boardingPassengers += PassengerActor(
                    x = dx,
                    y = 0.42f,
                    z = dz,
                    headingRad = VecMath.headingFromDelta(outX - dx, outZ - dz),
                    walkPhase = 0f,
                    speed = 1.55f,
                    variant = (unloadSpawnedCount * 2) % 7,
                    stage = PassengerStage.DISEMBARKING,
                    stageTimer = 0f,
                    exitTargetX = unloadOriginX + (unloadSpawnedCount % 3) * 2.1f,
                    exitTargetZ = unloadOriginZ + (unloadSpawnedCount / 3) * 2.2f,
                    maxWalkSpeed = 1.85f + (unloadSpawnedCount % 2) * 0.25f
                )
                unloadSpawnedCount++
                audio.triggerChime()
            } else if (unloadSpawnedCount >= unloadTargetCount) {
                unloadBurstTimer = 0f
            }
        }

        // 2. Step all real visible PassengerActor instances (waiting -> walk to bus door -> climb steps -> enter)
        if (boardingPassengers.isNotEmpty()) {
            val (doorOutX, doorOutZ) = busDoorWorldPos(2.35f)
            val (doorInX, doorInZ) = busDoorWorldPos(0.85f)
            val allowBoard = doorOpen && abs(speedMs) < 3.5f

            val waiting = boardingPassengers.filter { it.stage == PassengerStage.WAITING_AT_STOP }
            val activeBoarders = boardingPassengers.count { it.stage == PassengerStage.WALKING_TO_DOOR || it.stage == PassengerStage.CLIMBING_IN }

            // Release next waiting passenger smoothly so they form a realistic boarding stream
            if (allowBoard && activeBoarders < 2 && waiting.isNotEmpty()) {
                val nextP = waiting.minByOrNull { it.queueIndex }
                if (nextP != null) {
                    nextP.stage = PassengerStage.WALKING_TO_DOOR
                    nextP.stageTimer = 0f
                }
            }

            var boardedNow = 0
            val iter = boardingPassengers.iterator()
            while (iter.hasNext()) {
                val p = iter.next()
                when (p.stage) {
                    PassengerStage.WAITING_AT_STOP -> {
                        // Look naturally toward the approaching bus when nearby
                        if (VecMath.dist2D(p.x, p.z, busX, busZ) < 24f) {
                            val face = VecMath.headingFromDelta(busX - p.x, busZ - p.z)
                            p.headingRad = VecMath.moveAngleToward(p.headingRad, face, dt * 3.0f)
                        }
                        p.speed = VecMath.lerp(p.speed, 0f, dt * 8f)
                        p.y = VecMath.lerp(p.y, 0.02f, dt * 8f)
                    }
                    PassengerStage.WALKING_TO_DOOR -> {
                        if (!allowBoard) {
                            p.stage = PassengerStage.WAITING_AT_STOP
                            p.speed = 0f
                        } else {
                            val dx = doorOutX - p.x
                            val dz = doorOutZ - p.z
                            val dist = kotlin.math.sqrt(dx * dx + dz * dz)
                            if (dist < 0.72f) {
                                p.stage = PassengerStage.CLIMBING_IN
                                p.stageTimer = 0f
                            } else {
                                val targetH = VecMath.headingFromDelta(dx, dz)
                                p.headingRad = VecMath.moveAngleToward(p.headingRad, targetH, dt * 5.2f)
                                val spd = p.maxWalkSpeed
                                p.speed = VecMath.lerp(p.speed, spd, dt * 6f)
                                p.x += (dx / dist) * p.speed * dt
                                p.z += (dz / dist) * p.speed * dt
                                p.walkPhase += dt * p.speed * 3.85f
                            }
                        }
                    }
                    PassengerStage.CLIMBING_IN -> {
                        p.stageTimer += dt
                        val t = (p.stageTimer / 0.75f).coerceIn(0f, 1f)
                        p.x = VecMath.lerp(p.x, doorInX, dt * 4.5f)
                        p.z = VecMath.lerp(p.z, doorInZ, dt * 4.5f)
                        p.y = VecMath.lerp(0.02f, 0.62f, t)
                        val faceIn = VecMath.headingFromDelta(doorInX - p.x, doorInZ - p.z)
                        p.headingRad = VecMath.moveAngleToward(p.headingRad, faceIn, dt * 6f)
                        p.speed = 1.25f
                        p.walkPhase += dt * 4.8f
                        if (t >= 1f) {
                            p.stage = PassengerStage.BOARDED
                            boardedNow++
                            audio.triggerChime()
                        }
                    }
                    PassengerStage.BOARDED -> {
                        // Already inside bus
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
                        val dist = kotlin.math.sqrt(dx * dx + dz * dz)
                        if (dist < 1.2f || p.stageTimer > 9f) {
                            iter.remove()
                        } else {
                            val th = VecMath.headingFromDelta(dx, dz)
                            p.headingRad = VecMath.moveAngleToward(p.headingRad, th, dt * 4.5f)
                            p.speed = VecMath.lerp(p.speed, p.maxWalkSpeed, dt * 5f)
                            p.x += (dx / dist) * p.speed * dt
                            p.z += (dz / dist) * p.speed * dt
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
                callbacks.onMissionBoarded(boardingCount)
                if (visualBoarded >= visualTotal) {
                    boardingCount = target
                    boardingTimer = 0f
                    boardingPassengers.clear()
                    activeMission = mission.copy(passengersPickedUp = true, boardedCount = target)
                    doorOpen = false
                    audio.triggerDoorHiss()
                    audio.triggerChime()
                    showBanner("$target pasajeros a bordo. Sigue el GPS a ${mission.destinationCity.shortName}.")
                }
            } else if (mission == null && boardingTimer > 0f) {
                // Free-roam pickup finished
                val remaining = boardingPassengers.count { it.stage != PassengerStage.BOARDED }
                if (remaining == 0) {
                    boardingPassengers.clear()
                    boardingTimer = 0f
                    doorOpen = false
                    audio.triggerDoorHiss()
                    showBanner("Pasajeros a bordo. Buen viaje.")
                }
            }
        }
    }

    private fun stepTraffic(dt: Float) {
        for (v in traffic) {
            val loop = world.trafficLoops[v.loopIndex]
            val target = loop[v.waypointIndex]
            val dx = target.x - v.x
            val dz = target.z - v.z
            val dist = kotlin.math.sqrt(dx * dx + dz * dz)
            if (dist < 4.5f) {
                v.waypointIndex = (v.waypointIndex + 1) % loop.size
            }
            val desiredHeading = VecMath.headingFromDelta(dx, dz)
            v.headingRad = VecMath.moveAngleToward(v.headingRad, desiredHeading, dt * 2.4f)

            // Slow down when approaching player bus ahead
            val busDist = VecMath.dist2D(v.x, v.z, busX, busZ)
            val targetSpeed = if (busDist < 12f) 0f else v.maxSpeed
            v.speed = VecMath.lerp(v.speed, targetSpeed, dt * 2.5f)
            v.x += sin(v.headingRad) * v.speed * dt
            v.z += cos(v.headingRad) * v.speed * dt
        }
    }

    private fun stepPedestrians(dt: Float) {
        for (p in pedestrians) {
            if (p.isOfficer) {
                // Subtle natural idle stance for border/checkpoint officers
                p.walkPhase += dt * 1.1f
                p.currentSpeed = 0f
                continue
            }

            // Yield naturally if the player's bus is right next to the pedestrian
            val busDist = VecMath.dist2D(p.x, p.z, busX, busZ)
            if (busDist < 6.0f && abs(speedMs) > 0.6f) {
                p.currentSpeed = VecMath.lerp(p.currentSpeed, 0f, dt * 7f)
                val faceBus = VecMath.headingFromDelta(busX - p.x, busZ - p.z)
                p.headingRad = VecMath.moveAngleToward(p.headingRad, faceBus, dt * 3.8f)
                continue
            }

            // Realistic idle pause between walks
            if (p.pauseTimer > 0f) {
                p.pauseTimer -= dt
                p.currentSpeed = VecMath.lerp(p.currentSpeed, 0f, dt * 6f)
                p.walkPhase += dt * 1.0f
                if (p.pauseTimer <= 0f) {
                    p.targetX = p.homeX + (pedRng.nextFloat() - 0.5f) * 30f
                    p.targetZ = p.homeZ + (pedRng.nextFloat() - 0.5f) * 30f
                }
                continue
            }

            val dx = p.targetX - p.x
            val dz = p.targetZ - p.z
            val dist = kotlin.math.sqrt(dx * dx + dz * dz)
            if (dist < 1.2f) {
                p.pauseTimer = if (p.variant == 7) 0.4f else 1.5f + pedRng.nextFloat() * 3.0f
                continue
            }

            val desiredHeading = VecMath.headingFromDelta(dx, dz)
            p.headingRad = VecMath.moveAngleToward(p.headingRad, desiredHeading, dt * 4.2f)
            val targetSpd = p.cruiseSpeed * if (dist < 3.0f) 0.65f else 1.0f
            p.currentSpeed = VecMath.lerp(p.currentSpeed, targetSpd, dt * 4.0f)
            p.x += sin(p.headingRad) * p.currentSpeed * dt
            p.z += cos(p.headingRad) * p.currentSpeed * dt
            // Footstep-coupled gait phase so feet never slide across the pavement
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
                if (dBus < 6.0f) {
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
                if (m != null && !m.passengersPickedUp && VecMath.dist2D(busX, busZ, m.originCity.x, m.originCity.z) < 38f && abs(speedMs) < 3f) {
                    InteractionPrompt(InteractionKind.BOARD_PASSENGERS, "ABORDAR PASAJEROS", "${m.contract.passengers} en espera")
                } else if (m != null && m.passengersPickedUp && VecMath.dist2D(busX, busZ, m.destinationCity.x, m.destinationCity.z) < 42f && abs(speedMs) < 3.5f) {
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
            passengerCount = m?.let { if (it.passengersPickedUp) it.contract.passengers else boardingCount } ?: 0,
            trafficCount = traffic.size,
            checkpointAlert = VecMath.dist2D(busX, busZ, 218f, 310f) < 28f && borderGateOpenAnim < 0.5f,
            fps = currentFps,
            signalBlinkOn = signalBlinkOn
        )
    }
}
