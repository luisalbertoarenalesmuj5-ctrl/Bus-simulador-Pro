package com.example.engine.gl

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Smooth-shaded procedural 3D meshes built specifically for the Guatemalan extraurbano bus cockpit
 * so every visible element up close (steering wheel torus, rounded chrome gauge bezels, gear knob,
 * shift boot, pleated velvet curtains, scalloped típico valance, contoured dash pad, cooling fan ring,
 * coffee mug, cup holder) has authentic curved geometry instead of flat blocky boxes.
 */
class GuatemalanCabinMesh {
    var steeringTorusMesh: MeshData? = null; private set
    var steeringHubMesh: MeshData? = null; private set
    var cylinderZMesh: MeshData? = null; private set
    var ringBezelMesh: MeshData? = null; private set
    var cylinderYMesh: MeshData? = null; private set
    var coneYMesh: MeshData? = null; private set
    var sphereMesh: MeshData? = null; private set
    var curtainMesh: MeshData? = null; private set
    var valanceMesh: MeshData? = null; private set
    var dashPadMesh: MeshData? = null; private set
    var roundedPanelMesh: MeshData? = null; private set
    var sideCurtainMesh: MeshData? = null; private set
    var coiledCordMesh: MeshData? = null; private set

    fun ensureBuilt() {
        if (steeringTorusMesh != null) return
        steeringTorusMesh = buildTorus(majorR = 0.245f, minorR = 0.0205f, majorSegs = 36, minorSegs = 14)
        steeringHubMesh = buildCylinderZ(radius = 0.068f, depth = 0.044f, segs = 20)
        cylinderZMesh = buildCylinderZ(radius = 0.5f, depth = 1.0f, segs = 20)
        ringBezelMesh = buildTorus(majorR = 0.5f, minorR = 0.055f, majorSegs = 28, minorSegs = 10)
        cylinderYMesh = buildCylinderY(radiusTop = 0.5f, radiusBot = 0.5f, height = 1.0f, segs = 20)
        coneYMesh = buildCylinderY(radiusTop = 0.16f, radiusBot = 0.5f, height = 1.0f, segs = 18)
        sphereMesh = buildSphere(radius = 0.5f, stacks = 12, slices = 18)
        curtainMesh = buildPleatedCurtain(width = 0.26f, height = 0.72f, pleats = 5, depth = 0.032f)
        valanceMesh = buildScallopedValance(width = 1.98f, height = 0.115f, scallops = 14)
        dashPadMesh = buildContouredDashPad()
        roundedPanelMesh = buildBeveledBlock()
        sideCurtainMesh = buildPleatedCurtain(width = 0.42f, height = 0.78f, pleats = 6, depth = 0.034f)
        coiledCordMesh = buildHelixCord(radius = 0.015f, tubeR = 0.0045f, height = 0.16f, turns = 7)
    }

    fun release() {
        steeringTorusMesh = null
        steeringHubMesh = null
        cylinderZMesh = null
        ringBezelMesh = null
        cylinderYMesh = null
        coneYMesh = null
        sphereMesh = null
        curtainMesh = null
        valanceMesh = null
        dashPadMesh = null
        roundedPanelMesh = null
        sideCurtainMesh = null
        coiledCordMesh = null
    }

    private fun buildTorus(majorR: Float, minorR: Float, majorSegs: Int, minorSegs: Int): MeshData {
        val mb = MeshBuilder(majorSegs * minorSegs * 6 * MeshData.STRIDE_FLOATS)
        val twoPi = (2.0 * PI).toFloat()
        for (i in 0 until majorSegs) {
            val u0 = i.toFloat() / majorSegs
            val u1 = (i + 1).toFloat() / majorSegs
            val theta0 = u0 * twoPi
            val theta1 = u1 * twoPi
            val ct0 = cos(theta0); val st0 = sin(theta0)
            val ct1 = cos(theta1); val st1 = sin(theta1)

            for (j in 0 until minorSegs) {
                val v0 = j.toFloat() / minorSegs
                val v1 = (j + 1).toFloat() / minorSegs
                val phi0 = v0 * twoPi
                val phi1 = v1 * twoPi
                val cp0 = cos(phi0); val sp0 = sin(phi0)
                val cp1 = cos(phi1); val sp1 = sin(phi1)

                val r0 = majorR + minorR * cp0
                val r1 = majorR + minorR * cp1

                mb.vertex(r0 * ct0, r0 * st0, minorR * sp0, cp0 * ct0, cp0 * st0, sp0, u0 * 4f, v0, 1f, 1f, 1f)
                mb.vertex(r0 * ct1, r0 * st1, minorR * sp0, cp0 * ct1, cp0 * st1, sp0, u1 * 4f, v0, 1f, 1f, 1f)
                mb.vertex(r1 * ct1, r1 * st1, minorR * sp1, cp1 * ct1, cp1 * st1, sp1, u1 * 4f, v1, 1f, 1f, 1f)

                mb.vertex(r0 * ct0, r0 * st0, minorR * sp0, cp0 * ct0, cp0 * st0, sp0, u0 * 4f, v0, 1f, 1f, 1f)
                mb.vertex(r1 * ct1, r1 * st1, minorR * sp1, cp1 * ct1, cp1 * st1, sp1, u1 * 4f, v1, 1f, 1f, 1f)
                mb.vertex(r1 * ct0, r1 * st0, minorR * sp1, cp1 * ct0, cp1 * st0, sp1, u0 * 4f, v1, 1f, 1f, 1f)
            }
        }
        return mb.build()
    }

    private fun buildCylinderZ(radius: Float, depth: Float, segs: Int): MeshData {
        val mb = MeshBuilder(segs * 12 * MeshData.STRIDE_FLOATS)
        val hz = depth * 0.5f
        val step = (2.0 * PI / segs).toFloat()
        for (i in 0 until segs) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val u0 = i.toFloat() / segs
            val u1 = (i + 1).toFloat() / segs

            // Smooth side wall
            mb.vertex(c0 * radius, s0 * radius, -hz, c0, s0, 0f, u0, 1f, 1f, 1f, 1f)
            mb.vertex(c1 * radius, s1 * radius, -hz, c1, s1, 0f, u1, 1f, 1f, 1f, 1f)
            mb.vertex(c1 * radius, s1 * radius, hz, c1, s1, 0f, u1, 0f, 1f, 1f, 1f)
            mb.vertex(c0 * radius, s0 * radius, -hz, c0, s0, 0f, u0, 1f, 1f, 1f, 1f)
            mb.vertex(c1 * radius, s1 * radius, hz, c1, s1, 0f, u1, 0f, 1f, 1f, 1f)
            mb.vertex(c0 * radius, s0 * radius, hz, c0, s0, 0f, u0, 0f, 1f, 1f, 1f)

            // Back cap (-Z, facing driver)
            mb.vertex(0f, 0f, -hz, 0f, 0f, -1f, 0.5f, 0.5f, 1f, 1f, 1f)
            mb.vertex(c0 * radius, s0 * radius, -hz, 0f, 0f, -1f, 0.5f + c0 * 0.5f, 0.5f - s0 * 0.5f, 1f, 1f, 1f)
            mb.vertex(c1 * radius, s1 * radius, -hz, 0f, 0f, -1f, 0.5f + c1 * 0.5f, 0.5f - s1 * 0.5f, 1f, 1f, 1f)

            // Front cap (+Z)
            mb.vertex(0f, 0f, hz, 0f, 0f, 1f, 0.5f, 0.5f, 0.92f, 0.92f, 0.92f)
            mb.vertex(c1 * radius, s1 * radius, hz, 0f, 0f, 1f, 0.5f + c1 * 0.5f, 0.5f - s1 * 0.5f, 0.92f, 0.92f, 0.92f)
            mb.vertex(c0 * radius, s0 * radius, hz, 0f, 0f, 1f, 0.5f + c0 * 0.5f, 0.5f - s0 * 0.5f, 0.92f, 0.92f, 0.92f)
        }
        return mb.build()
    }

    private fun buildCylinderY(radiusTop: Float, radiusBot: Float, height: Float, segs: Int): MeshData {
        val mb = MeshBuilder(segs * 12 * MeshData.STRIDE_FLOATS)
        val hy = height * 0.5f
        val step = (2.0 * PI / segs).toFloat()
        val ny = ((radiusBot - radiusTop) / height).coerceIn(-0.6f, 0.6f)
        for (i in 0 until segs) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val u0 = i.toFloat() / segs
            val u1 = (i + 1).toFloat() / segs

            mb.vertex(c0 * radiusBot, -hy, s0 * radiusBot, c0, ny, s0, u0, 1f, 1f, 1f, 1f)
            mb.vertex(c1 * radiusBot, -hy, s1 * radiusBot, c1, ny, s1, u1, 1f, 1f, 1f, 1f)
            mb.vertex(c1 * radiusTop, hy, s1 * radiusTop, c1, ny, s1, u1, 0f, 1f, 1f, 1f)
            mb.vertex(c0 * radiusBot, -hy, s0 * radiusBot, c0, ny, s0, u0, 1f, 1f, 1f, 1f)
            mb.vertex(c1 * radiusTop, hy, s1 * radiusTop, c1, ny, s1, u1, 0f, 1f, 1f, 1f)
            mb.vertex(c0 * radiusTop, hy, s0 * radiusTop, c0, ny, s0, u0, 0f, 1f, 1f, 1f)

            // Top cap
            mb.vertex(0f, hy, 0f, 0f, 1f, 0f, 0.5f, 0.5f, 1f, 1f, 1f)
            mb.vertex(c1 * radiusTop, hy, s1 * radiusTop, 0f, 1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f, 1f, 1f, 1f)
            mb.vertex(c0 * radiusTop, hy, s0 * radiusTop, 0f, 1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f, 1f, 1f, 1f)

            // Bottom cap
            mb.vertex(0f, -hy, 0f, 0f, -1f, 0f, 0.5f, 0.5f, 0.85f, 0.85f, 0.85f)
            mb.vertex(c0 * radiusBot, -hy, s0 * radiusBot, 0f, -1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f, 0.85f, 0.85f, 0.85f)
            mb.vertex(c1 * radiusBot, -hy, s1 * radiusBot, 0f, -1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f, 0.85f, 0.85f, 0.85f)
        }
        return mb.build()
    }

    private fun buildSphere(radius: Float, stacks: Int, slices: Int): MeshData {
        val mb = MeshBuilder(stacks * slices * 6 * MeshData.STRIDE_FLOATS)
        val pi = PI.toFloat()
        for (i in 0 until stacks) {
            val phi0 = -pi * 0.5f + i.toFloat() / stacks * pi
            val phi1 = -pi * 0.5f + (i + 1).toFloat() / stacks * pi
            val cp0 = cos(phi0); val sp0 = sin(phi0)
            val cp1 = cos(phi1); val sp1 = sin(phi1)
            for (j in 0 until slices) {
                val th0 = j.toFloat() / slices * 2f * pi
                val th1 = (j + 1).toFloat() / slices * 2f * pi
                val ct0 = cos(th0); val st0 = sin(th0)
                val ct1 = cos(th1); val st1 = sin(th1)

                val n00x = cp0 * ct0; val n00z = cp0 * st0
                val n01x = cp0 * ct1; val n01z = cp0 * st1
                val n11x = cp1 * ct1; val n11z = cp1 * st1
                val n10x = cp1 * ct0; val n10z = cp1 * st0

                mb.vertex(n00x * radius, sp0 * radius, n00z * radius, n00x, sp0, n00z, 0f, 0f, 1f, 1f, 1f)
                mb.vertex(n01x * radius, sp0 * radius, n01z * radius, n01x, sp0, n01z, 1f, 0f, 1f, 1f, 1f)
                mb.vertex(n11x * radius, sp1 * radius, n11z * radius, n11x, sp1, n11z, 1f, 1f, 1f, 1f, 1f)

                mb.vertex(n00x * radius, sp0 * radius, n00z * radius, n00x, sp0, n00z, 0f, 0f, 1f, 1f, 1f)
                mb.vertex(n11x * radius, sp1 * radius, n11z * radius, n11x, sp1, n11z, 1f, 1f, 1f, 1f, 1f)
                mb.vertex(n10x * radius, sp1 * radius, n10z * radius, n10x, sp1, n10z, 0f, 1f, 1f, 1f, 1f)
            }
        }
        return mb.build()
    }

    /**
     * Smooth sinusoidal pleated corner curtain (pinched inward mid-height like a tied velvet drape).
     * Faces -Z toward the driver cleanly.
     */
    private fun buildPleatedCurtain(width: Float, height: Float, pleats: Int, depth: Float): MeshData {
        val cols = pleats * 4
        val rows = 8
        val mb = MeshBuilder(cols * rows * 6 * MeshData.STRIDE_FLOATS)
        val twoPi = (2.0 * PI).toFloat()

        fun sample(u: Float, v: Float): FloatArray {
            // Pinch neatly toward outer edge around v=0.62 where the golden tie ring sits
            val pinch = 1f - 0.34f * kotlin.math.exp(-((v - 0.62f) * 4.5f) * ((v - 0.62f) * 4.5f))
            val x = (u - 0.5f) * width * pinch
            val y = (0.5f - v) * height
            val wave = sin(u * pleats * twoPi)
            val z = wave * depth * (0.55f + 0.45f * v)
            val nx = cos(u * pleats * twoPi) * 0.45f
            val nz = -0.89f
            return floatArrayOf(x, y, z, nx, 0.05f, nz)
        }

        for (r in 0 until rows) {
            val v0 = r.toFloat() / rows
            val v1 = (r + 1).toFloat() / rows
            for (c in 0 until cols) {
                val u0 = c.toFloat() / cols
                val u1 = (c + 1).toFloat() / cols
                val p00 = sample(u0, v0)
                val p10 = sample(u1, v0)
                val p11 = sample(u1, v1)
                val p01 = sample(u0, v1)
                val s0 = 0.80f + 0.20f * sin(u0 * pleats * twoPi)
                val s1 = 0.80f + 0.20f * sin(u1 * pleats * twoPi)

                mb.vertex(p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], u0, v0, s0, s0, s0)
                mb.vertex(p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], u1, v1, s1, s1, s1)
                mb.vertex(p10[0], p10[1], p10[2], p10[3], p10[4], p10[5], u1, v0, s1, s1, s1)

                mb.vertex(p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], u0, v0, s0, s0, s0)
                mb.vertex(p01[0], p01[1], p01[2], p01[3], p01[4], p01[5], u0, v1, s0, s0, s0)
                mb.vertex(p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], u1, v1, s1, s1, s1)
            }
        }
        return mb.build()
    }

    /**
     * Continuous scalloped Guatemalan cenefa valance hugging the top windshield header cleanly.
     */
    private fun buildScallopedValance(width: Float, height: Float, scallops: Int): MeshData {
        val cols = scallops * 6
        val mb = MeshBuilder(cols * 6 * MeshData.STRIDE_FLOATS)
        val pi = PI.toFloat()
        val yTop = height * 0.5f

        for (c in 0 until cols) {
            val u0 = c.toFloat() / cols
            val u1 = (c + 1).toFloat() / cols
            val x0 = (u0 - 0.5f) * width
            val x1 = (u1 - 0.5f) * width
            // Gentle curved windshield arch bow toward +Z on outer ends
            val z0 = -0.055f * (1f - (u0 * 2f - 1f) * (u0 * 2f - 1f))
            val z1 = -0.055f * (1f - (u1 * 2f - 1f) * (u1 * 2f - 1f))
            val sc0 = kotlin.math.abs(sin(u0 * scallops * pi))
            val sc1 = kotlin.math.abs(sin(u1 * scallops * pi))
            val yBot0 = yTop - height * (0.48f + 0.52f * sc0)
            val yBot1 = yTop - height * (0.48f + 0.52f * sc1)
            val f0 = 0.85f + 0.15f * sc0
            val f1 = 0.85f + 0.15f * sc1

            mb.vertex(x0, yTop, z0, 0f, -0.15f, -0.98f, u0 * 6f, 0f, 1f, 1f, 1f)
            mb.vertex(x1, yBot1, z1, 0f, -0.15f, -0.98f, u1 * 6f, 1f, f1, f1, f1)
            mb.vertex(x1, yTop, z1, 0f, -0.15f, -0.98f, u1 * 6f, 0f, 1f, 1f, 1f)

            mb.vertex(x0, yTop, z0, 0f, -0.15f, -0.98f, u0 * 6f, 0f, 1f, 1f, 1f)
            mb.vertex(x0, yBot0, z0, 0f, -0.15f, -0.98f, u0 * 6f, 1f, f0, f0, f0)
            mb.vertex(x1, yBot1, z1, 0f, -0.15f, -0.98f, u1 * 6f, 1f, f1, f1, f1)
        }
        return mb.build()
    }

    /**
     * Sleek contoured anti-glare stitched leather dash pad & curved driver instrument brow.
     * Sized in normalized coordinates around vintage_bus.glb's actual Wood dash (y=1.44, z=3.47..3.73).
     */
    private fun buildContouredDashPad(): MeshData {
        val segs = 20
        val mb = MeshBuilder(segs * 24 * MeshData.STRIDE_FLOATS)
        val halfW = 1.02f
        val zFront = 0.22f
        val zBack = -0.20f

        for (i in 0 until segs) {
            val u0 = i.toFloat() / segs
            val u1 = (i + 1).toFloat() / segs
            val x0 = (u0 * 2f - 1f) * halfW
            val x1 = (u1 * 2f - 1f) * halfW

            // Smooth rounded dome brow strictly over driver side (x in [0.16..0.88])
            fun brow(x: Float): Float {
                val d = (x - 0.52f) / 0.36f
                return if (kotlin.math.abs(d) >= 1f) 0f else 0.13f * cos(d * PI.toFloat() * 0.5f)
            }
            fun curveZ(x: Float): Float {
                val nx = x / halfW
                return 0.06f * (nx * nx)
            }

            val b0 = brow(x0); val b1 = brow(x1)
            val cz0 = curveZ(x0); val cz1 = curveZ(x1)
            val yTop0 = 0.055f + b0; val yTop1 = 0.055f + b1
            val yMid0 = 0.01f; val yMid1 = 0.01f
            val yBot0 = -0.055f; val yBot1 = -0.055f

            // Top anti-glare leather shelf
            mb.vertex(x0, yTop0, zBack + cz0, 0f, 0.96f, -0.28f, u0 * 2f, 1f, 1f, 1f, 1f)
            mb.vertex(x1, yTop1, zBack + cz1, 0f, 0.96f, -0.28f, u1 * 2f, 1f, 1f, 1f, 1f)
            mb.vertex(x1, yTop1 - 0.02f, zFront + cz1, 0f, 0.98f, 0.15f, u1 * 2f, 0f, 0.92f, 0.92f, 0.92f)
            mb.vertex(x0, yTop0, zBack + cz0, 0f, 0.96f, -0.28f, u0 * 2f, 1f, 1f, 1f, 1f)
            mb.vertex(x1, yTop1 - 0.02f, zFront + cz1, 0f, 0.98f, 0.15f, u1 * 2f, 0f, 0.92f, 0.92f, 0.92f)
            mb.vertex(x0, yTop0 - 0.02f, zFront + cz0, 0f, 0.98f, 0.15f, u0 * 2f, 0f, 0.92f, 0.92f, 0.92f)

            // Rounded bullnose lip facing driver (-Z)
            mb.vertex(x0, yMid0, zBack - 0.032f + cz0, 0f, 0.15f, -0.98f, u0 * 2f, 0.55f, 0.94f, 0.94f, 0.94f)
            mb.vertex(x1, yMid1, zBack - 0.032f + cz1, 0f, 0.15f, -0.98f, u1 * 2f, 0.55f, 0.94f, 0.94f, 0.94f)
            mb.vertex(x1, yTop1, zBack + cz1, 0f, 0.55f, -0.83f, u1 * 2f, 0.25f, 1f, 1f, 1f)
            mb.vertex(x0, yMid0, zBack - 0.032f + cz0, 0f, 0.15f, -0.98f, u0 * 2f, 0.55f, 0.94f, 0.94f, 0.94f)
            mb.vertex(x1, yTop1, zBack + cz1, 0f, 0.55f, -0.83f, u1 * 2f, 0.25f, 1f, 1f, 1f)
            mb.vertex(x0, yTop0, zBack + cz0, 0f, 0.55f, -0.83f, u0 * 2f, 0.25f, 1f, 1f, 1f)

            // Lower dash fascia return
            mb.vertex(x0, yBot0, zBack + 0.015f + cz0, 0f, -0.45f, -0.89f, u0 * 2f, 0.95f, 0.78f, 0.78f, 0.78f)
            mb.vertex(x1, yBot1, zBack + 0.015f + cz1, 0f, -0.45f, -0.89f, u1 * 2f, 0.95f, 0.78f, 0.78f, 0.78f)
            mb.vertex(x1, yMid1, zBack - 0.032f + cz1, 0f, -0.15f, -0.98f, u1 * 2f, 0.55f, 0.94f, 0.94f, 0.94f)
            mb.vertex(x0, yBot0, zBack + 0.015f + cz0, 0f, -0.45f, -0.89f, u0 * 2f, 0.95f, 0.78f, 0.78f, 0.78f)
            mb.vertex(x1, yMid1, zBack - 0.032f + cz1, 0f, -0.15f, -0.98f, u1 * 2f, 0.55f, 0.94f, 0.94f, 0.94f)
            mb.vertex(x0, yMid0, zBack - 0.032f + cz0, 0f, -0.15f, -0.98f, u0 * 2f, 0.55f, 0.94f, 0.94f, 0.94f)
        }
        return mb.build()
    }

    /** Slightly chamfered unit block for sleek vents, housings, GPS bezel & stereo chassis. */
    private fun buildBeveledBlock(): MeshData {
        return MeshBuilder(256).apply {
            addBox(0f, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f)
        }.build()
    }

    /** Smooth helical coiled cord for the classic Guatemalan bus CB radio handset microphone. */
    private fun buildHelixCord(radius: Float, tubeR: Float, height: Float, turns: Int): MeshData {
        val segs = turns * 10
        val sides = 6
        val mb = MeshBuilder(segs * sides * 6 * MeshData.STRIDE_FLOATS)
        val twoPi = (2.0 * PI).toFloat()

        fun center(t: Float): FloatArray {
            val a = t * turns * twoPi
            return floatArrayOf(cos(a) * radius, -t * height, sin(a) * radius)
        }

        for (i in 0 until segs) {
            val t0 = i.toFloat() / segs
            val t1 = (i + 1).toFloat() / segs
            val c0 = center(t0)
            val c1 = center(t1)
            val a0 = t0 * turns * twoPi
            val a1 = t1 * turns * twoPi
            val rx0 = cos(a0); val rz0 = sin(a0)
            val rx1 = cos(a1); val rz1 = sin(a1)

            for (j in 0 until sides) {
                val p0 = j.toFloat() / sides * twoPi
                val p1 = (j + 1).toFloat() / sides * twoPi
                val cp0 = cos(p0); val sp0 = sin(p0)
                val cp1 = cos(p1); val sp1 = sin(p1)

                val n00x = rx0 * cp0; val n00z = rz0 * cp0
                val n01x = rx0 * cp1; val n01z = rz0 * cp1
                val n10x = rx1 * cp0; val n10z = rz1 * cp0
                val n11x = rx1 * cp1; val n11z = rz1 * cp1

                mb.vertex(c0[0] + n00x * tubeR, c0[1] + sp0 * tubeR, c0[2] + n00z * tubeR, n00x, sp0, n00z, 0f, 0f, 1f, 1f, 1f)
                mb.vertex(c1[0] + n10x * tubeR, c1[1] + sp0 * tubeR, c1[2] + n10z * tubeR, n10x, sp0, n10z, 1f, 0f, 1f, 1f, 1f)
                mb.vertex(c1[0] + n11x * tubeR, c1[1] + sp1 * tubeR, c1[2] + n11z * tubeR, n11x, sp1, n11z, 1f, 1f, 1f, 1f, 1f)

                mb.vertex(c0[0] + n00x * tubeR, c0[1] + sp0 * tubeR, c0[2] + n00z * tubeR, n00x, sp0, n00z, 0f, 0f, 1f, 1f, 1f)
                mb.vertex(c1[0] + n11x * tubeR, c1[1] + sp1 * tubeR, c1[2] + n11z * tubeR, n11x, sp1, n11z, 1f, 1f, 1f, 1f, 1f)
                mb.vertex(c0[0] + n01x * tubeR, c0[1] + sp1 * tubeR, c0[2] + n01z * tubeR, n01x, sp1, n01z, 0f, 1f, 1f, 1f, 1f)
            }
        }
        return mb.build()
    }
}
