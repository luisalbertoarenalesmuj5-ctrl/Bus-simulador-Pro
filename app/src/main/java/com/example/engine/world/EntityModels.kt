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
    val b: Float
)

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
    var isBoardingTarget: Boolean = false
)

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
