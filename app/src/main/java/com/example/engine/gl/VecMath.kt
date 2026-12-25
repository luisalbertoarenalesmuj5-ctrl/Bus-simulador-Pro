package com.example.engine.gl

import android.graphics.Color
import android.opengl.Matrix
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object VecMath {
    const val DEG_TO_RAD = (PI / 180.0).toFloat()
    const val RAD_TO_DEG = (180.0 / PI).toFloat()

    fun hexToRgb(hex: String): FloatArray {
        val c = runCatching { Color.parseColor(hex) }.getOrDefault(Color.rgb(24, 197, 184))
        return floatArrayOf(Color.red(c) / 255f, Color.green(c) / 255f, Color.blue(c) / 255f)
    }

    fun dist2D(x1: Float, z1: Float, x2: Float, z2: Float): Float {
        val dx = x2 - x1
        val dz = z2 - z1
        return sqrt(dx * dx + dz * dz)
    }

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun clamp(v: Float, lo: Float, hi: Float): Float = if (v < lo) lo else if (v > hi) hi else v

    fun wrapAngle(rad: Float): Float {
        var a = rad
        while (a > PI.toFloat()) a -= (2.0 * PI).toFloat()
        while (a < -PI.toFloat()) a += (2.0 * PI).toFloat()
        return a
    }

    fun moveAngleToward(current: Float, target: Float, maxDelta: Float): Float {
        val diff = wrapAngle(target - current)
        return if (abs(diff) <= maxDelta) target else current + if (diff > 0) maxDelta else -maxDelta
    }

    fun buildModelMatrix(
        out: FloatArray,
        tx: Float,
        ty: Float,
        tz: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
        sx: Float = 1f,
        sy: Float = 1f,
        sz: Float = 1f
    ) {
        Matrix.setIdentityM(out, 0)
        Matrix.translateM(out, 0, tx, ty, tz)
        if (rotYDeg != 0f) Matrix.rotateM(out, 0, rotYDeg, 0f, 1f, 0f)
        if (rotXDeg != 0f) Matrix.rotateM(out, 0, rotXDeg, 1f, 0f, 0f)
        if (rotZDeg != 0f) Matrix.rotateM(out, 0, rotZDeg, 0f, 0f, 1f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(out, 0, sx, sy, sz)
    }

    fun normalize(x: Float, y: Float, z: Float): FloatArray {
        val len = sqrt(x * x + y * y + z * z).coerceAtLeast(1e-5f)
        return floatArrayOf(x / len, y / len, z / len)
    }

    fun headingFromDelta(dx: Float, dz: Float): Float = atan2(dx, dz)

    fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = clamp((x - edge0) / (edge1 - edge0), 0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun blendRgb(a: FloatArray, b: FloatArray, t: Float, out: FloatArray) {
        out[0] = lerp(a[0], b[0], t)
        out[1] = lerp(a[1], b[1], t)
        out[2] = lerp(a[2], b[2], t)
    }

    fun sinF(rad: Float): Float = sin(rad.toDouble()).toFloat()
    fun cosF(rad: Float): Float = cos(rad.toDouble()).toFloat()
}
