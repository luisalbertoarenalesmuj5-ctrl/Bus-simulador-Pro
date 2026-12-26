package com.example.engine.world

enum class TrafficKind {
    SEDAN,
    PICKUP,
    TRUCK,
    POLICE,
    AMBULANCE,
    FIRE_TRUCK,
    MICROBUS
}

class TrafficVehicle(
    val kind: TrafficKind,
    val loopIndex: Int,
    var waypointIndex: Int,
    var x: Float,
    var z: Float,
    var headingRad: Float,
    var speed: Float,
    val maxSpeed: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    var crashed: Boolean = false,
    var crashTimer: Float = 0f,
    var spinVel: Float = 0f
)

enum class PassengerStage {
    WAITING_AT_STOP,
    WALKING_TO_DOOR,
    CLIMBING_IN,
    BOARDED,
    DISEMBARKING,
    WALKING_AWAY
}

class PassengerActor(
    var x: Float,
    var y: Float = 0.02f,
    var z: Float,
    var headingRad: Float,
    var walkPhase: Float,
    var speed: Float = 0f,
    val variant: Int,
    var stage: PassengerStage,
    var stageTimer: Float = 0f,
    var queueIndex: Int = 0,
    var exitTargetX: Float = 0f,
    var exitTargetZ: Float = 0f,
    val maxWalkSpeed: Float = 1.9f
)

enum class PedestrianWalkState {
    ON_SIDEWALK,
    WAITING_AT_CROSSWALK,
    CROSSING,
    INJURED
}

class PedestrianNpc(
    var x: Float,
    var z: Float,
    var headingRad: Float,
    val homeX: Float,
    val homeZ: Float,
    var walkPhase: Float,
    var walkAngle: Float,
    val shirtR: Float,
    val shirtG: Float,
    val shirtB: Float,
    val isOfficer: Boolean = false,
    var isBoardingTarget: Boolean = false,
    var variant: Int = 0,
    var targetX: Float = homeX,
    var targetZ: Float = homeZ,
    var currentSpeed: Float = 0f,
    var cruiseSpeed: Float = 1.75f,
    var pauseTimer: Float = 0f,
    var sidewalkIndex: Int = -1,
    var sidewalkDir: Int = 1,
    var walkState: PedestrianWalkState = PedestrianWalkState.ON_SIDEWALK,
    var crossStartX: Float = 0f,
    var crossStartZ: Float = 0f,
    var crossEndX: Float = 0f,
    var crossEndZ: Float = 0f,
    var crossT: Float = 0f,
    var crossSignalId: String = "",
    var crossRoadAxis: String = "EW",
    var crossCooldown: Float = 0f,
    var injuredTimer: Float = 0f
)

enum class EmergencyUnitKind {
    POLICE,
    AMBULANCE
}

enum class EmergencyState {
    DISPATCHING,
    ON_SCENE,
    RETURNING
}

class EmergencyUnit(
    val kind: EmergencyUnitKind,
    var x: Float,
    var z: Float,
    var headingRad: Float,
    var speed: Float = 0f,
    var state: EmergencyState = EmergencyState.DISPATCHING,
    val spawnX: Float,
    val spawnZ: Float,
    var targetX: Float,
    var targetZ: Float,
    var responderActive: Boolean = false,
    var responderX: Float = 0f,
    var responderZ: Float = 0f,
    var responderHeadingRad: Float = 0f,
    var responderWalkPhase: Float = 0f,
    var responderSpeed: Float = 0f
)

class AccidentEvent(
    val id: Int,
    val x: Float,
    val z: Float,
    val isPedestrian: Boolean,
    val pedestrian: PedestrianNpc? = null,
    val vehicle: TrafficVehicle? = null,
    var timer: Float = 0f,
    val sceneHoldSec: Float = 13.5f,
    val police: EmergencyUnit,
    val ambulance: EmergencyUnit
)

enum class TrafficLightPhase {
    NS_GREEN,
    NS_YELLOW,
    EW_GREEN,
    EW_YELLOW
}

class AnimalNpc(
    var x: Float,
    var z: Float,
    var headingRad: Float,
    val homeX: Float,
    val homeZ: Float,
    var phase: Float,
    val isCow: Boolean
)

class RainDrop(
    var x: Float,
    var y: Float,
    var z: Float,
    val speed: Float
)

/**
 * Shared live input state updated from Compose touch controls and consumed by the GL render/physics loop.
 */
class SimControls {
    @Volatile var throttle: Float = 0f // 0..1
    @Volatile var brake: Float = 0f    // 0..1
    @Volatile var steer: Float = 0f    // -1..1
    @Volatile var hornPressed: Boolean = false
    @Volatile var joyX: Float = 0f     // -1..1
    @Volatile var joyY: Float = 0f     // -1..1
    @Volatile var runPressed: Boolean = false
    @Volatile var cameraYawDelta: Float = 0f
    @Volatile var cameraPitchDelta: Float = 0f

    fun consumeLookDelta(): Pair<Float, Float> {
        val dx = cameraYawDelta
        val dy = cameraPitchDelta
        cameraYawDelta = 0f
        cameraPitchDelta = 0f
        return dx to dy
    }
}
