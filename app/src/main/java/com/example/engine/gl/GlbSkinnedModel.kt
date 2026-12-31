package com.example.engine.gl

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.pow
import kotlin.math.sqrt

class SkinnedShaderProgram {
    val programId: Int
    val aPos: Int
    val aNormal: Int
    val aTex: Int
    val aJoints: Int
    val aWeights: Int

    val uMvp: Int
    val uModel: Int
    val uJoints: Int
    val uLightDir: Int
    val uLightColor: Int
    val uAmbientColor: Int
    val uFogColor: Int
    val uFogStart: Int
    val uFogEnd: Int
    val uCameraPos: Int
    val uColorTint: Int
    val uUseTex: Int
    val uTex: Int

    init {
        programId = link(VERTEX_SRC, FRAGMENT_SRC)
        aPos = GLES20.glGetAttribLocation(programId, "aPos")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aTex = GLES20.glGetAttribLocation(programId, "aTex")
        aJoints = GLES20.glGetAttribLocation(programId, "aJoints")
        aWeights = GLES20.glGetAttribLocation(programId, "aWeights")

        uMvp = GLES20.glGetUniformLocation(programId, "uMvp")
        uModel = GLES20.glGetUniformLocation(programId, "uModel")
        uJoints = GLES20.glGetUniformLocation(programId, "uJoints")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
        uLightColor = GLES20.glGetUniformLocation(programId, "uLightColor")
        uAmbientColor = GLES20.glGetUniformLocation(programId, "uAmbientColor")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogStart = GLES20.glGetUniformLocation(programId, "uFogStart")
        uFogEnd = GLES20.glGetUniformLocation(programId, "uFogEnd")
        uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uColorTint = GLES20.glGetUniformLocation(programId, "uColorTint")
        uUseTex = GLES20.glGetUniformLocation(programId, "uUseTex")
        uTex = GLES20.glGetUniformLocation(programId, "uTex")
    }

    fun use() = GLES20.glUseProgram(programId)

    companion object {
        const val MAX_JOINTS = 20

        private const val VERTEX_SRC = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            uniform mat4 uJoints[20];
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec2 aTex;
            attribute vec4 aJoints;
            attribute vec4 aWeights;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vTex;
            void main() {
                mat4 skinMat =
                    aWeights.x * uJoints[int(aJoints.x)] +
                    aWeights.y * uJoints[int(aJoints.y)] +
                    aWeights.z * uJoints[int(aJoints.z)] +
                    aWeights.w * uJoints[int(aJoints.w)];
                vec4 localPos = skinMat * vec4(aPos, 1.0);
                vec3 localNorm = mat3(skinMat) * aNormal;
                vec4 worldPos = uModel * localPos;
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModel) * localNorm);
                vTex = aTex;
                gl_Position = uMvp * localPos;
            }
        """

        private const val FRAGMENT_SRC = """
            precision mediump float;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform vec3 uAmbientColor;
            uniform vec3 uFogColor;
            uniform float uFogStart;
            uniform float uFogEnd;
            uniform vec3 uCameraPos;
            uniform vec3 uColorTint;
            uniform float uUseTex;
            uniform sampler2D uTex;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vTex;
            vec3 acesHuman(vec3 x) {
                const float a = 2.51;
                const float b = 0.03;
                const float c = 2.43;
                const float d = 0.59;
                const float e = 0.14;
                return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
            }

            void main() {
                vec4 texSample = (uUseTex > 0.5) ? texture2D(uTex, vTex) : vec4(1.0);
                vec3 baseColor = uColorTint * texSample.rgb;
                vec3 n = normalize(vNormal);
                vec3 l = normalize(uLightDir);
                vec3 viewDir = normalize(uCameraPos - vWorldPos);

                // Warm subsurface-style wrap diffuse + soft terminator skin scatter + opposite sky fill
                float ndlRaw = dot(n, l);
                float ndlWrap = clamp((ndlRaw + 0.38) / 1.38, 0.0, 1.0);
                float terminator = exp(-pow(ndlRaw * 3.0, 2.0)) * 0.16;
                float oppFill = max(-ndlRaw, 0.0) * 0.22;
                float hemi = clamp(n.y * 0.5 + 0.5, 0.0, 1.0);
                float footAo = mix(0.70, 1.0, smoothstep(0.0, 0.48, vWorldPos.y));
                vec3 ambient = uAmbientColor * mix(vec3(0.58, 0.53, 0.48), vec3(1.06, 1.12, 1.22), hemi);
                vec3 fillTint = mix(uFogColor, vec3(0.60, 0.78, 0.98), 0.45);
                vec3 sssTint = vec3(1.08, 0.80, 0.68) * uLightColor * terminator;
                vec3 lit = baseColor * footAo * (ambient + uLightColor * ndlWrap * 1.15 + sssTint + fillTint * oppFill * hemi);

                // Dual specular sheen for hair, eyes/skin highlights, and leather/uniform trims
                vec3 halfVec = normalize(l + viewDir);
                float ndh = max(dot(n, halfVec), 0.0);
                float sheen = (pow(ndh, 28.0) * 0.28 + pow(ndh, 9.0) * 0.08) * ndlWrap;
                lit += uLightColor * sheen;

                // Crisp Fresnel rim backlight so 3D characters stand out cleanly in daylight & dusk
                float fres = 1.0 - max(dot(n, viewDir), 0.0);
                float fresnel = fres * fres * fres;
                lit += mix(uFogColor, uLightColor * vec3(1.14, 0.94, 0.76), 0.46) * fresnel * 0.40 * hemi;

                // ACES Filmic tone mapping with crisp natural saturation
                lit = acesHuman(lit * 1.10);
                float hLum = dot(lit, vec3(0.299, 0.587, 0.114));
                lit = clamp(mix(vec3(hLum), lit, 1.09), 0.0, 1.0);

                float dist = length(vWorldPos - uCameraPos);
                float fogFactor = clamp((dist - uFogStart) / max(uFogEnd - uFogStart, 1.0), 0.0, 1.0);
                lit = mix(lit, uFogColor, fogFactor * fogFactor);
                gl_FragColor = vec4(lit, 1.0);
            }
        """

        private fun compile(type: Int, src: String): Int {
            val s = GLES20.glCreateShader(type)
            GLES20.glShaderSource(s, src)
            GLES20.glCompileShader(s)
            val status = IntArray(1)
            GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, status, 0)
            if (status[0] == 0) Log.e("SkinnedShader", GLES20.glGetShaderInfoLog(s))
            return s
        }

        private fun link(vs: String, fs: String): Int {
            val prog = GLES20.glCreateProgram()
            GLES20.glAttachShader(prog, compile(GLES20.GL_VERTEX_SHADER, vs))
            GLES20.glAttachShader(prog, compile(GLES20.GL_FRAGMENT_SHADER, fs))
            GLES20.glLinkProgram(prog)
            val status = IntArray(1)
            GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
            if (status[0] == 0) Log.e("SkinnedShader", GLES20.glGetProgramInfoLog(prog))
            return prog
        }
    }
}

private class SkinnedPrimitive(
    vertexBuf: FloatBuffer, // stride 16 floats: pos3, norm3, uv2, joint4, weight4
    indexBuf: ShortBuffer,
    val indexCount: Int,
    val baseR: Float,
    val baseG: Float,
    val baseB: Float,
    val textureId: Int
) {
    val vboId: Int
    val iboId: Int

    init {
        val ids = IntArray(2)
        GLES20.glGenBuffers(2, ids, 0)
        vboId = ids[0]
        iboId = ids[1]

        vertexBuf.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            vertexBuf.remaining() * 4,
            vertexBuf,
            GLES20.GL_STATIC_DRAW
        )

        indexBuf.position(0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES20.glBufferData(
            GLES20.GL_ELEMENT_ARRAY_BUFFER,
            indexBuf.remaining() * 2,
            indexBuf,
            GLES20.GL_STATIC_DRAW
        )

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun release() {
        val ids = intArrayOf(vboId, iboId)
        GLES20.glDeleteBuffers(2, ids, 0)
    }
}

private class JointRestPose(
    val nodeIdx: Int,
    val parentJointIdx: Int,
    val tx: Float, val ty: Float, val tz: Float,
    val qx: Float, val qy: Float, val qz: Float, val qw: Float,
    val sx: Float, val sy: Float, val sz: Float,
    val invBind: FloatArray
)

private class AnimChannel(
    val jointIdx: Int,
    val isRotation: Boolean,
    val times: FloatArray,
    val values: FloatArray // 3 floats/key for translation, 4 for rotation
)

private class SkinnedClip(
    val name: String,
    val duration: Float,
    val channels: List<AnimChannel>
)

/**
 * Lightweight GPU skeletal-skinning GLB model for human characters (driver, pedestrians, soldiers)
 * with embedded glTF `Idle`, `Walk`, and `Run` animations.
 */
class GlbSkinnedModel private constructor(
    private val primitives: List<SkinnedPrimitive>,
    private val joints: List<JointRestPose>,
    private val clips: Map<String, SkinnedClip>,
    private val textureIds: IntArray
) {
    private val curT = FloatArray(joints.size * 3)
    private val curQ = FloatArray(joints.size * 4)
    private val localMats = Array(joints.size) { FloatArray(16) }
    private val globalMats = Array(joints.size) { FloatArray(16) }
    private val jointPalette = FloatArray(SkinnedShaderProgram.MAX_JOINTS * 16)
    private val scratchRot = FloatArray(16)
    private val scratchTmp = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    init {
        for (i in 0 until SkinnedShaderProgram.MAX_JOINTS) {
            Matrix.setIdentityM(jointPalette, i * 16)
        }
    }

    fun release() {
        for (p in primitives) p.release()
        val valid = textureIds.filter { it != 0 }.toIntArray()
        if (valid.isNotEmpty()) GLES20.glDeleteTextures(valid.size, valid, 0)
    }

    private fun evaluateClip(clipName: String, timeSec: Float) {
        val jCount = joints.size
        for (i in 0 until jCount) {
            val j = joints[i]
            curT[i * 3] = j.tx; curT[i * 3 + 1] = j.ty; curT[i * 3 + 2] = j.tz
            curQ[i * 4] = j.qx; curQ[i * 4 + 1] = j.qy; curQ[i * 4 + 2] = j.qz; curQ[i * 4 + 3] = j.qw
        }

        val clip = clips[clipName] ?: clips["Idle"]
        if (clip != null && clip.duration > 0.001f) {
            val t = ((timeSec % clip.duration) + clip.duration) % clip.duration
            for (ch in clip.channels) {
                val times = ch.times
                if (times.isEmpty()) continue
                var i0 = 0
                var i1 = 0
                var alpha = 0f
                if (t <= times[0] || times.size == 1) {
                    i0 = 0; i1 = 0; alpha = 0f
                } else if (t >= times.last()) {
                    i0 = times.lastIndex; i1 = i0; alpha = 0f
                } else {
                    for (k in 0 until times.lastIndex) {
                        if (t in times[k]..times[k + 1]) {
                            i0 = k; i1 = k + 1
                            val span = (times[i1] - times[i0]).coerceAtLeast(0.0001f)
                            alpha = (t - times[i0]) / span
                            break
                        }
                    }
                }
                val ji = ch.jointIdx
                if (ch.isRotation) {
                    var ax = ch.values[i0 * 4]; var ay = ch.values[i0 * 4 + 1]
                    var az = ch.values[i0 * 4 + 2]; var aw = ch.values[i0 * 4 + 3]
                    var bx = ch.values[i1 * 4]; var by = ch.values[i1 * 4 + 1]
                    var bz = ch.values[i1 * 4 + 2]; var bw = ch.values[i1 * 4 + 3]
                    if (ax * bx + ay * by + az * bz + aw * bw < 0f) {
                        bx = -bx; by = -by; bz = -bz; bw = -bw
                    }
                    var rx = ax + (bx - ax) * alpha
                    var ry = ay + (by - ay) * alpha
                    var rz = az + (bz - az) * alpha
                    var rw = aw + (bw - aw) * alpha
                    val len = sqrt(rx * rx + ry * ry + rz * rz + rw * rw).coerceAtLeast(0.0001f)
                    rx /= len; ry /= len; rz /= len; rw /= len
                    curQ[ji * 4] = rx; curQ[ji * 4 + 1] = ry; curQ[ji * 4 + 2] = rz; curQ[ji * 4 + 3] = rw
                } else {
                    curT[ji * 3] = ch.values[i0 * 3] + (ch.values[i1 * 3] - ch.values[i0 * 3]) * alpha
                    curT[ji * 3 + 1] = ch.values[i0 * 3 + 1] + (ch.values[i1 * 3 + 1] - ch.values[i0 * 3 + 1]) * alpha
                    curT[ji * 3 + 2] = ch.values[i0 * 3 + 2] + (ch.values[i1 * 3 + 2] - ch.values[i0 * 3 + 2]) * alpha
                }
            }
        }

        for (i in 0 until jCount) {
            val j = joints[i]
            val m = localMats[i]
            Matrix.setIdentityM(m, 0)
            Matrix.translateM(m, 0, curT[i * 3], curT[i * 3 + 1], curT[i * 3 + 2])
            quatToMat(scratchRot, curQ[i * 4], curQ[i * 4 + 1], curQ[i * 4 + 2], curQ[i * 4 + 3])
            Matrix.multiplyMM(scratchTmp, 0, m, 0, scratchRot, 0)
            System.arraycopy(scratchTmp, 0, m, 0, 16)
            if (j.sx != 1f || j.sy != 1f || j.sz != 1f) {
                Matrix.scaleM(m, 0, j.sx, j.sy, j.sz)
            }
            if (j.parentJointIdx >= 0) {
                Matrix.multiplyMM(globalMats[i], 0, globalMats[j.parentJointIdx], 0, m, 0)
            } else {
                System.arraycopy(m, 0, globalMats[i], 0, 16)
            }
            if (i < SkinnedShaderProgram.MAX_JOINTS) {
                Matrix.multiplyMM(jointPalette, i * 16, globalMats[i], 0, j.invBind, 0)
            }
        }
    }

    fun draw(
        shader: SkinnedShaderProgram,
        worldX: Float,
        worldY: Float,
        worldZ: Float,
        rotYDeg: Float,
        scale: Float,
        clipName: String,
        timeSec: Float,
        vpMatrix: FloatArray,
        lightDir: FloatArray,
        lightColor: FloatArray,
        ambientColor: FloatArray,
        fogColor: FloatArray,
        fogStart: Float,
        fogEnd: Float,
        camPos: FloatArray,
        pitchDeg: Float = 0f
    ) {
        evaluateClip(clipName, timeSec)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, worldX, worldY, worldZ)
        if (rotYDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        if (scale != 1f) Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        shader.use()
        GLES20.glUniformMatrix4fv(shader.uModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uJoints, SkinnedShaderProgram.MAX_JOINTS, false, jointPalette, 0)
        GLES20.glUniform3fv(shader.uLightDir, 1, lightDir, 0)
        GLES20.glUniform3fv(shader.uLightColor, 1, lightColor, 0)
        GLES20.glUniform3fv(shader.uAmbientColor, 1, ambientColor, 0)
        GLES20.glUniform3fv(shader.uFogColor, 1, fogColor, 0)
        GLES20.glUniform1f(shader.uFogStart, fogStart)
        GLES20.glUniform1f(shader.uFogEnd, fogEnd)
        GLES20.glUniform3fv(shader.uCameraPos, 1, camPos, 0)
        GLES20.glUniform1i(shader.uTex, 0)

        val strideBytes = 16 * 4
        for (p in primitives) {
            val useTex = p.textureId != 0
            GLES20.glUniform3f(shader.uColorTint, p.baseR, p.baseG, p.baseB)
            GLES20.glUniform1f(shader.uUseTex, if (useTex) 1f else 0f)
            if (useTex) {
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, p.textureId)
            }
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, p.vboId)
            GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, p.iboId)
            GLES20.glEnableVertexAttribArray(shader.aPos)
            GLES20.glVertexAttribPointer(shader.aPos, 3, GLES20.GL_FLOAT, false, strideBytes, 0)
            GLES20.glEnableVertexAttribArray(shader.aNormal)
            GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, strideBytes, 3 * 4)
            GLES20.glEnableVertexAttribArray(shader.aTex)
            GLES20.glVertexAttribPointer(shader.aTex, 2, GLES20.GL_FLOAT, false, strideBytes, 6 * 4)
            GLES20.glEnableVertexAttribArray(shader.aJoints)
            GLES20.glVertexAttribPointer(shader.aJoints, 4, GLES20.GL_FLOAT, false, strideBytes, 8 * 4)
            GLES20.glEnableVertexAttribArray(shader.aWeights)
            GLES20.glVertexAttribPointer(shader.aWeights, 4, GLES20.GL_FLOAT, false, strideBytes, 12 * 4)

            GLES20.glDrawElements(GLES20.GL_TRIANGLES, p.indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(shader.aJoints)
        GLES20.glDisableVertexAttribArray(shader.aWeights)
    }

    companion object {
        private const val GLB_MAGIC = 0x46546C67
        private const val CHUNK_JSON = 0x4E4F534A
        private const val CHUNK_BIN = 0x004E4942

        fun loadFromAssets(context: Context, assetPath: String): GlbSkinnedModel? {
            return try {
                val bytes = context.assets.open(assetPath).use { it.readBytes() }
                parse(bytes)
            } catch (e: Exception) {
                Log.e("GlbSkinnedModel", "Failed to load $assetPath", e)
                null
            }
        }

        private fun linearToSrgb(c: Double): Float = c.coerceIn(0.0, 1.0).pow(1.0 / 2.2).toFloat()

        private fun quatToMat(out: FloatArray, qx: Float, qy: Float, qz: Float, qw: Float) {
            val xx = qx * qx; val yy = qy * qy; val zz = qz * qz
            val xy = qx * qy; val xz = qx * qz; val yz = qy * qz
            val wx = qw * qx; val wy = qw * qy; val wz = qw * qz
            out[0] = 1f - 2f * (yy + zz); out[1] = 2f * (xy + wz); out[2] = 2f * (xz - wy); out[3] = 0f
            out[4] = 2f * (xy - wz); out[5] = 1f - 2f * (xx + zz); out[6] = 2f * (yz + wx); out[7] = 0f
            out[8] = 2f * (xz + wy); out[9] = 2f * (yz - wx); out[10] = 1f - 2f * (xx + yy); out[11] = 0f
            out[12] = 0f; out[13] = 0f; out[14] = 0f; out[15] = 1f
        }

        private fun parse(bytes: ByteArray): GlbSkinnedModel? {
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            if (bb.int != GLB_MAGIC || bb.int != 2) return null
            bb.int
            var jsonObj: JSONObject? = null
            var bin: ByteArray? = null
            while (bb.remaining() >= 8) {
                val len = bb.int
                val type = bb.int
                if (len < 0 || bb.remaining() < len) break
                val chunk = ByteArray(len)
                bb.get(chunk)
                if (type == CHUNK_JSON) jsonObj = JSONObject(String(chunk, Charsets.UTF_8))
                if (type == CHUNK_BIN) bin = chunk
            }
            val root = jsonObj ?: return null
            val binBytes = bin ?: return null
            val binBB = ByteBuffer.wrap(binBytes).order(ByteOrder.LITTLE_ENDIAN)

            val bufferViews = root.optJSONArray("bufferViews") ?: JSONArray()
            val accessors = root.optJSONArray("accessors") ?: JSONArray()
            val images = root.optJSONArray("images") ?: JSONArray()
            val textures = root.optJSONArray("textures") ?: JSONArray()
            val materials = root.optJSONArray("materials") ?: JSONArray()
            val meshes = root.optJSONArray("meshes") ?: return null
            val nodesArr = root.optJSONArray("nodes") ?: return null
            val skinsArr = root.optJSONArray("skins") ?: return null
            if (skinsArr.length() == 0) return null

            fun readFloats(accIdx: Int, comps: Int): FloatArray {
                val acc = accessors.getJSONObject(accIdx)
                val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
                val base = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
                val stride = bv.optInt("byteStride", comps * 4)
                val count = acc.getInt("count")
                val out = FloatArray(count * comps)
                for (k in 0 until count) {
                    val pos = base + k * stride
                    for (c in 0 until comps) out[k * comps + c] = binBB.getFloat(pos + c * 4)
                }
                return out
            }

            fun readJointsUByte(accIdx: Int): FloatArray {
                val acc = accessors.getJSONObject(accIdx)
                val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
                val base = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
                val compType = acc.getInt("componentType")
                val count = acc.getInt("count")
                val stride = bv.optInt("byteStride", if (compType == 5121) 4 else 8)
                val out = FloatArray(count * 4)
                for (k in 0 until count) {
                    val pos = base + k * stride
                    for (c in 0 until 4) {
                        val j = when (compType) {
                            5121 -> binBB.get(pos + c).toInt() and 0xFF
                            5123 -> binBB.getShort(pos + c * 2).toInt() and 0xFFFF
                            else -> 0
                        }
                        out[k * 4 + c] = j.coerceIn(0, SkinnedShaderProgram.MAX_JOINTS - 1).toFloat()
                    }
                }
                return out
            }

            fun readShorts(accIdx: Int): ShortArray {
                val acc = accessors.getJSONObject(accIdx)
                val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
                val base = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
                val compType = acc.getInt("componentType")
                val count = acc.getInt("count")
                val out = ShortArray(count)
                for (k in 0 until count) {
                    out[k] = when (compType) {
                        5123 -> binBB.getShort(base + k * 2)
                        5121 -> (binBB.get(base + k).toInt() and 0xFF).toShort()
                        5125 -> binBB.getInt(base + k * 4).toShort()
                        else -> 0
                    }
                }
                return out
            }

            // Upload only baseColor textures used by materials
            val usedTex = HashSet<Int>()
            for (i in 0 until materials.length()) {
                val pbr = materials.getJSONObject(i).optJSONObject("pbrMetallicRoughness")
                val t = pbr?.optJSONObject("baseColorTexture")
                if (t != null) usedTex += t.optInt("index", -1)
            }
            val glTex = IntArray(textures.length())
            for (i in usedTex) {
                if (i !in 0 until textures.length()) continue
                val imgIdx = textures.getJSONObject(i).optInt("source", -1)
                if (imgIdx !in 0 until images.length()) continue
                val bvIdx = images.getJSONObject(imgIdx).optInt("bufferView", -1)
                if (bvIdx !in 0 until bufferViews.length()) continue
                val bv = bufferViews.getJSONObject(bvIdx)
                val bmp = BitmapFactory.decodeByteArray(binBytes, bv.optInt("byteOffset", 0), bv.getInt("byteLength"))
                if (bmp != null) {
                    val ids = IntArray(1)
                    GLES20.glGenTextures(1, ids, 0)
                    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, ids[0])
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                    GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
                    GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
                    bmp.recycle()
                    glTex[i] = ids[0]
                }
            }

            // Parse skin joints
            val skin = skinsArr.getJSONObject(0)
            val jointNodesArr = skin.getJSONArray("joints")
            val jointCount = jointNodesArr.length().coerceAtMost(SkinnedShaderProgram.MAX_JOINTS)
            val invBindRaw = readFloats(skin.getInt("inverseBindMatrices"), 16)
            val nodeToJoint = HashMap<Int, Int>()
            for (ji in 0 until jointCount) {
                nodeToJoint[jointNodesArr.getInt(ji)] = ji
            }
            val nodeParent = IntArray(nodesArr.length()) { -1 }
            for (ni in 0 until nodesArr.length()) {
                val ch = nodesArr.getJSONObject(ni).optJSONArray("children") ?: continue
                for (ci in 0 until ch.length()) nodeParent[ch.getInt(ci)] = ni
            }
            val joints = ArrayList<JointRestPose>(jointCount)
            for (ji in 0 until jointCount) {
                val ni = jointNodesArr.getInt(ji)
                val n = nodesArr.getJSONObject(ni)
                val tr = n.optJSONArray("translation")
                val rot = n.optJSONArray("rotation")
                val sc = n.optJSONArray("scale")
                val ibm = FloatArray(16)
                System.arraycopy(invBindRaw, ji * 16, ibm, 0, 16)
                val pNode = nodeParent[ni]
                joints += JointRestPose(
                    nodeIdx = ni,
                    parentJointIdx = nodeToJoint[pNode] ?: -1,
                    tx = tr?.optDouble(0, 0.0)?.toFloat() ?: 0f,
                    ty = tr?.optDouble(1, 0.0)?.toFloat() ?: 0f,
                    tz = tr?.optDouble(2, 0.0)?.toFloat() ?: 0f,
                    qx = rot?.optDouble(0, 0.0)?.toFloat() ?: 0f,
                    qy = rot?.optDouble(1, 0.0)?.toFloat() ?: 0f,
                    qz = rot?.optDouble(2, 0.0)?.toFloat() ?: 0f,
                    qw = rot?.optDouble(3, 1.0)?.toFloat() ?: 1f,
                    sx = sc?.optDouble(0, 1.0)?.toFloat() ?: 1f,
                    sy = sc?.optDouble(1, 1.0)?.toFloat() ?: 1f,
                    sz = sc?.optDouble(2, 1.0)?.toFloat() ?: 1f,
                    invBind = ibm
                )
            }

            // Parse primitives
            val builtPrims = ArrayList<SkinnedPrimitive>()
            val prims = meshes.getJSONObject(0).optJSONArray("primitives") ?: return null
            for (pi in 0 until prims.length()) {
                val p = prims.getJSONObject(pi)
                val attrs = p.getJSONObject("attributes")
                if (!attrs.has("POSITION") || !attrs.has("JOINTS_0") || !attrs.has("WEIGHTS_0") || !p.has("indices")) continue
                val pos = readFloats(attrs.getInt("POSITION"), 3)
                val vCount = pos.size / 3
                val norm = if (attrs.has("NORMAL")) readFloats(attrs.getInt("NORMAL"), 3) else FloatArray(vCount * 3)
                val uv = if (attrs.has("TEXCOORD_0")) readFloats(attrs.getInt("TEXCOORD_0"), 2) else FloatArray(vCount * 2)
                val jnt = readJointsUByte(attrs.getInt("JOINTS_0"))
                val wgt = readFloats(attrs.getInt("WEIGHTS_0"), 4)
                val idx = readShorts(p.getInt("indices"))

                val data = FloatArray(vCount * 16)
                for (v in 0 until vCount) {
                    val d = v * 16
                    data[d] = pos[v * 3]; data[d + 1] = pos[v * 3 + 1]; data[d + 2] = pos[v * 3 + 2]
                    data[d + 3] = norm[v * 3]; data[d + 4] = norm[v * 3 + 1]; data[d + 5] = norm[v * 3 + 2]
                    data[d + 6] = uv[v * 2]; data[d + 7] = uv[v * 2 + 1]
                    data[d + 8] = jnt[v * 4]; data[d + 9] = jnt[v * 4 + 1]; data[d + 10] = jnt[v * 4 + 2]; data[d + 11] = jnt[v * 4 + 3]
                    var wx = wgt[v * 4]; var wy = wgt[v * 4 + 1]; var wz = wgt[v * 4 + 2]; var ww = wgt[v * 4 + 3]
                    val sum = wx + wy + wz + ww
                    if (sum > 0.0001f) { wx /= sum; wy /= sum; wz /= sum; ww /= sum } else { wx = 1f; wy = 0f; wz = 0f; ww = 0f }
                    data[d + 12] = wx; data[d + 13] = wy; data[d + 14] = wz; data[d + 15] = ww
                }
                val vBuf = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(data); position(0) }
                val iBuf = ByteBuffer.allocateDirect(idx.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().apply { put(idx); position(0) }

                val mIdx = p.optInt("material", 0)
                val m = if (mIdx in 0 until materials.length()) materials.getJSONObject(mIdx) else null
                val pbr = m?.optJSONObject("pbrMetallicRoughness")
                val bc = pbr?.optJSONArray("baseColorFactor")
                val r = if (bc != null) linearToSrgb(bc.getDouble(0)) else 1f
                val g = if (bc != null) linearToSrgb(bc.getDouble(1)) else 1f
                val b = if (bc != null) linearToSrgb(bc.getDouble(2)) else 1f
                val texIdx = pbr?.optJSONObject("baseColorTexture")?.optInt("index", -1) ?: -1
                val texId = if (texIdx in glTex.indices) glTex[texIdx] else 0
                builtPrims += SkinnedPrimitive(vBuf, iBuf, idx.size, r, g, b, texId)
            }

            // Parse animations (`Idle`, `Walk`, `Run`)
            val clips = HashMap<String, SkinnedClip>()
            val animsArr = root.optJSONArray("animations") ?: JSONArray()
            for (ai in 0 until animsArr.length()) {
                val a = animsArr.getJSONObject(ai)
                val name = a.optString("name", "Anim_$ai")
                val samplers = a.getJSONArray("samplers")
                val channels = a.getJSONArray("channels")
                val parsed = ArrayList<AnimChannel>()
                var maxDur = 0f
                for (ci in 0 until channels.length()) {
                    val ch = channels.getJSONObject(ci)
                    val target = ch.getJSONObject("target")
                    val path = target.getString("path")
                    if (path != "rotation" && path != "translation") continue
                    val ji = nodeToJoint[target.getInt("node")] ?: continue
                    val samp = samplers.getJSONObject(ch.getInt("sampler"))
                    val times = readFloats(samp.getInt("input"), 1)
                    if (times.isNotEmpty() && times.last() > maxDur) maxDur = times.last()
                    val isRot = path == "rotation"
                    val vals = readFloats(samp.getInt("output"), if (isRot) 4 else 3)
                    parsed += AnimChannel(ji, isRot, times, vals)
                }
                clips[name] = SkinnedClip(name, maxDur, parsed)
            }

            return GlbSkinnedModel(builtPrims, joints, clips, glTex)
        }
    }
}
