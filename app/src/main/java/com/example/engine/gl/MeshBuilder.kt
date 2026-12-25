package com.example.engine.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interleaved vertex layout: pos(3), normal(3), uv(2), color(3) = 11 floats per vertex.
 */
class MeshData(val buffer: FloatBuffer, val vertexCount: Int) {
    fun draw(shader: WorldShaderProgram, mode: Int = GLES20.GL_TRIANGLES) {
        if (vertexCount <= 0) return
        val strideBytes = STRIDE_FLOATS * 4
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(shader.aPos)
        GLES20.glVertexAttribPointer(shader.aPos, 3, GLES20.GL_FLOAT, false, strideBytes, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(shader.aNormal)
        GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, strideBytes, buffer)

        buffer.position(6)
        GLES20.glEnableVertexAttribArray(shader.aTex)
        GLES20.glVertexAttribPointer(shader.aTex, 2, GLES20.GL_FLOAT, false, strideBytes, buffer)

        buffer.position(8)
        GLES20.glEnableVertexAttribArray(shader.aColor)
        GLES20.glVertexAttribPointer(shader.aColor, 3, GLES20.GL_FLOAT, false, strideBytes, buffer)

        GLES20.glDrawArrays(mode, 0, vertexCount)
    }

    companion object {
        const val STRIDE_FLOATS = 11
    }
}

class MeshBuilder(initialFloats: Int = 2048) {
    private var data = FloatArray(initialFloats)
    private var count = 0

    private fun ensure(extra: Int) {
        if (count + extra > data.size) {
            data = data.copyOf(maxOf(data.size * 2, count + extra + 1024))
        }
    }

    fun vertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float,
        r: Float, g: Float, b: Float
    ) {
        ensure(MeshData.STRIDE_FLOATS)
        val i = count
        data[i] = x; data[i + 1] = y; data[i + 2] = z
        data[i + 3] = nx; data[i + 4] = ny; data[i + 5] = nz
        data[i + 6] = u; data[i + 7] = v
        data[i + 8] = r; data[i + 9] = g; data[i + 10] = b
        count += MeshData.STRIDE_FLOATS
    }

    fun quad(
        x0: Float, y0: Float, z0: Float, u0: Float, v0: Float,
        x1: Float, y1: Float, z1: Float, u1: Float, v1: Float,
        x2: Float, y2: Float, z2: Float, u2: Float, v2: Float,
        x3: Float, y3: Float, z3: Float, u3: Float, v3: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float
    ) {
        vertex(x0, y0, z0, nx, ny, nz, u0, v0, r, g, b)
        vertex(x1, y1, z1, nx, ny, nz, u1, v1, r, g, b)
        vertex(x2, y2, z2, nx, ny, nz, u2, v2, r, g, b)
        vertex(x0, y0, z0, nx, ny, nz, u0, v0, r, g, b)
        vertex(x2, y2, z2, nx, ny, nz, u2, v2, r, g, b)
        vertex(x3, y3, z3, nx, ny, nz, u3, v3, r, g, b)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        w: Float, h: Float, d: Float,
        r: Float, g: Float, b: Float,
        uScale: Float = 1f, vScale: Float = 1f
    ) {
        val hw = w * 0.5f
        val hh = h * 0.5f
        val hd = d * 0.5f
        val x0 = cx - hw; val x1 = cx + hw
        val y0 = cy - hh; val y1 = cy + hh
        val z0 = cz - hd; val z1 = cz + hd
        // Front (+Z)
        quad(x0, y0, z1, 0f, vScale, x1, y0, z1, uScale, vScale, x1, y1, z1, uScale, 0f, x0, y1, z1, 0f, 0f, 0f, 0f, 1f, r, g, b)
        // Back (-Z)
        quad(x1, y0, z0, 0f, vScale, x0, y0, z0, uScale, vScale, x0, y1, z0, uScale, 0f, x1, y1, z0, 0f, 0f, 0f, 0f, -1f, r, g, b)
        // Left (-X)
        quad(x0, y0, z0, 0f, vScale, x0, y0, z1, uScale, vScale, x0, y1, z1, uScale, 0f, x0, y1, z0, 0f, 0f, -1f, 0f, 0f, r, g, b)
        // Right (+X)
        quad(x1, y0, z1, 0f, vScale, x1, y0, z0, uScale, vScale, x1, y1, z0, uScale, 0f, x1, y1, z1, 0f, 0f, 1f, 0f, 0f, r, g, b)
        // Top (+Y)
        quad(x0, y1, z1, 0f, vScale, x1, y1, z1, uScale, vScale, x1, y1, z0, uScale, 0f, x0, y1, z0, 0f, 0f, 0f, 1f, 0f, r, g, b)
        // Bottom (-Y)
        quad(x0, y0, z0, 0f, vScale, x1, y0, z0, uScale, vScale, x1, y0, z1, uScale, 0f, x0, y0, z1, 0f, 0f, 0f, -1f, 0f, r, g, b)
    }

    fun addPlaneY(
        cx: Float, y: Float, cz: Float,
        w: Float, d: Float,
        r: Float, g: Float, b: Float,
        uScale: Float = 1f, vScale: Float = 1f
    ) {
        val hw = w * 0.5f
        val hd = d * 0.5f
        quad(
            cx - hw, y, cz + hd, 0f, vScale,
            cx + hw, y, cz + hd, uScale, vScale,
            cx + hw, y, cz - hd, uScale, 0f,
            cx - hw, y, cz - hd, 0f, 0f,
            0f, 1f, 0f, r, g, b
        )
    }

    fun addRoadSegment(
        x1: Float, z1: Float,
        x2: Float, z2: Float,
        width: Float,
        y: Float,
        r: Float, g: Float, b: Float,
        vTileMeters: Float = 14f
    ) {
        val dx = x2 - x1
        val dz = z2 - z1
        val len = kotlin.math.sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
        val nx = -dz / len * (width * 0.5f)
        val nz = dx / len * (width * 0.5f)
        val vEnd = len / vTileMeters
        quad(
            x1 - nx, y, z1 - nz, 0f, 0f,
            x1 + nx, y, z1 + nz, 1f, 0f,
            x2 + nx, y, z2 + nz, 1f, vEnd,
            x2 - nx, y, z2 - nz, 0f, vEnd,
            0f, 1f, 0f, r, g, b
        )
    }

    fun addCone(
        cx: Float, baseY: Float, cz: Float,
        radiusBottom: Float, height: Float,
        segments: Int,
        r: Float, g: Float, b: Float
    ) {
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val x0 = cx + cos(a0) * radiusBottom
            val z0 = cz + sin(a0) * radiusBottom
            val x1 = cx + cos(a1) * radiusBottom
            val z1 = cz + sin(a1) * radiusBottom
            val am = (a0 + a1) * 0.5f
            val nx = cos(am)
            val nz = sin(am)
            vertex(cx, baseY + height, cz, nx * 0.8f, 0.6f, nz * 0.8f, 0.5f, 0f, r, g, b)
            vertex(x0, baseY, z0, cos(a0) * 0.85f, 0.52f, sin(a0) * 0.85f, 0f, 1f, r * 0.88f, g * 0.88f, b * 0.88f)
            vertex(x1, baseY, z1, cos(a1) * 0.85f, 0.52f, sin(a1) * 0.85f, 1f, 1f, r * 0.88f, g * 0.88f, b * 0.88f)
        }
    }

    fun addCylinderY(
        cx: Float, baseY: Float, cz: Float,
        radius: Float, height: Float,
        segments: Int,
        r: Float, g: Float, b: Float
    ) {
        val step = (2.0 * PI / segments).toFloat()
        val y1 = baseY + height
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            quad(
                cx + c0 * radius, baseY, cz + s0 * radius, 0f, 1f,
                cx + c1 * radius, baseY, cz + s1 * radius, 1f, 1f,
                cx + c1 * radius, y1, cz + s1 * radius, 1f, 0f,
                cx + c0 * radius, y1, cz + s0 * radius, 0f, 0f,
                (c0 + c1) * 0.5f, 0.1f, (s0 + s1) * 0.5f,
                r, g, b
            )
            // Top cap
            vertex(cx, y1, cz, 0f, 1f, 0f, 0.5f, 0.5f, r * 1.05f, g * 1.05f, b * 1.05f)
            vertex(cx + c1 * radius, y1, cz + s1 * radius, 0f, 1f, 0f, 1f, 0f, r, g, b)
            vertex(cx + c0 * radius, y1, cz + s0 * radius, 0f, 1f, 0f, 0f, 0f, r, g, b)
        }
    }

    fun addWheelX(
        radius: Float, width: Float, segments: Int = 12,
        tireR: Float = 0.13f, tireG: Float = 0.14f, tireB: Float = 0.16f,
        rimR: Float = 0.72f, rimG: Float = 0.75f, rimB: Float = 0.8f
    ) {
        val hw = width * 0.5f
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val y0 = cos(a0) * radius; val z0 = sin(a0) * radius
            val y1 = cos(a1) * radius; val z1 = sin(a1) * radius
            val ny = cos((a0 + a1) * 0.5f)
            val nz = sin((a0 + a1) * 0.5f)
            // Tread
            quad(-hw, y0, z0, 0f, 0f, hw, y0, z0, 1f, 0f, hw, y1, z1, 1f, 1f, -hw, y1, z1, 0f, 1f, 0f, ny, nz, tireR, tireG, tireB)
            // Outer side (+X)
            vertex(hw, 0f, 0f, 1f, 0f, 0f, 0.5f, 0.5f, rimR, rimG, rimB)
            vertex(hw, y0, z0, 1f, 0f, 0f, 0f, 0f, tireR * 1.1f, tireG * 1.1f, tireB * 1.1f)
            vertex(hw, y1, z1, 1f, 0f, 0f, 1f, 0f, tireR * 1.1f, tireG * 1.1f, tireB * 1.1f)
            // Inner side (-X)
            vertex(-hw, 0f, 0f, -1f, 0f, 0f, 0.5f, 0.5f, rimR, rimG, rimB)
            vertex(-hw, y1, z1, -1f, 0f, 0f, 1f, 0f, tireR * 1.1f, tireG * 1.1f, tireB * 1.1f)
            vertex(-hw, y0, z0, -1f, 0f, 0f, 0f, 0f, tireR * 1.1f, tireG * 1.1f, tireB * 1.1f)
        }
    }

    fun build(): MeshData {
        val fb = ByteBuffer.allocateDirect(count * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        fb.put(data, 0, count)
        fb.position(0)
        return MeshData(fb, count / MeshData.STRIDE_FLOATS)
    }
}
