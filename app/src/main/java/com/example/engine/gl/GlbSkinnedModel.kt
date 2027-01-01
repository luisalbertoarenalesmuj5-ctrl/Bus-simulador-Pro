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
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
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
    val uRoughness: Int
    val uMetallic: Int
    val uMatKind: Int
    val uAlphaCutoff: Int
    val uBlink: Int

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
        uRoughness = GLES20.glGetUniformLocation(programId, "uRoughness")
        uMetallic = GLES20.glGetUniformLocation(programId, "uMetallic")
        uMatKind = GLES20.glGetUniformLocation(programId, "uMatKind")
        uAlphaCutoff = GLES20.glGetUniformLocation(programId, "uAlphaCutoff")
        uBlink = GLES20.glGetUniformLocation(programId, "uBlink")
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
            varying float vLocalY;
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
                vLocalY = localPos.y;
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
            uniform float uRoughness;
            uniform float uMetallic;
            // uMatKind: 0=other/fabric, 1=skin/face, 2=hair, 3=eye/gloss, 4=metal
            uniform float uMatKind;
            uniform float uAlphaCutoff;
            uniform float uBlink;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vTex;
            varying float vLocalY;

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
                if (uAlphaCutoff > 0.0 && texSample.a < uAlphaCutoff) discard;
                vec3 baseColor = uColorTint * texSample.rgb;

                vec3 n = normalize(vNormal);
                if (!gl_FrontFacing) n = -n;
                vec3 l = normalize(uLightDir);
                vec3 viewDir = normalize(uCameraPos - vWorldPos);
                vec3 halfVec = normalize(l + viewDir);

                float rough = clamp(uRoughness, 0.12, 0.98);
                float metal = clamp(uMetallic, 0.0, 1.0);
                float isSkin = 1.0 - step(0.5, abs(uMatKind - 1.0));
                float isHair = 1.0 - step(0.5, abs(uMatKind - 2.0));
                float isEye  = 1.0 - step(0.5, abs(uMatKind - 3.0));

                // Natural eyelid blink animation for eye meshes (smooth close to warm skin tone)
                float eyeOpen = 1.0 - clamp(uBlink, 0.0, 1.0);
                if (isEye > 0.5) {
                    baseColor = mix(vec3(0.76, 0.56, 0.42), baseColor, eyeOpen);
                }

                // Wrap diffuse with true skin subsurface scattering vs crisp cloth/metal falloff
                float ndlRaw = dot(n, l);
                float wrapAmt = mix(0.24, 0.48, isSkin);
                float ndlWrap = clamp((ndlRaw + wrapAmt) / (1.0 + wrapAmt), 0.0, 1.0);
                float ndlSharp = max(ndlRaw, 0.0);
                float terminator = exp(-pow(ndlRaw * 2.8, 2.0)) * mix(0.06, 0.24, isSkin);

                float hemi = clamp(n.y * 0.5 + 0.5, 0.0, 1.0);
                // Grounded local contact AO around ankles/shoes (works both on ground and inside bus!)
                float footAo = mix(0.72, 1.0, smoothstep(0.0, 0.44, vLocalY));
                // Subtle chin/collar vertical cavity darkening for facial depth
                float oppFill = max(-ndlRaw, 0.0) * mix(0.18, 0.28, isSkin);

                vec3 groundTint = vec3(0.52, 0.48, 0.44);
                vec3 skyTint = vec3(1.06, 1.12, 1.24);
                vec3 ambient = uAmbientColor * mix(groundTint, skyTint, hemi);
                vec3 fillTint = mix(uFogColor, vec3(0.62, 0.78, 0.98), 0.46);
                vec3 sssTint = vec3(1.16, 0.68, 0.52) * uLightColor * terminator;

                vec3 diffuseAlbedo = baseColor * (1.0 - metal * 0.85);
                vec3 lit = diffuseAlbedo * footAo * (ambient + uLightColor * ndlWrap * mix(1.08, 1.16, isSkin) + sssTint + fillTint * oppFill * hemi);

                // PBR roughness-driven GGX-style specular highlight
                float ndh = max(dot(n, halfVec), 0.0);
                float specPow = mix(96.0, 6.0, rough * rough);
                float specStrength = mix(0.58, 0.05, rough);
                vec3 f0 = mix(vec3(0.04), baseColor, metal);
                vec3 specColor = mix(uLightColor, baseColor * uLightColor, metal);
                vec3 spec = (specColor + f0 * 0.25) * pow(ndh, specPow) * specStrength * mix(ndlSharp, ndlWrap, isSkin * 0.5);

                // Anisotropic-like shifted dual sheen for realistic hair highlights
                if (isHair > 0.5) {
                    vec3 shiftedH = normalize(l + viewDir + vec3(0.0, 0.26, 0.0));
                    float ndhHair = max(dot(n, shiftedH), 0.0);
                    float strand = pow(ndhHair, 24.0) * 0.34 + pow(ndh, 10.0) * 0.12;
                    spec += mix(baseColor * 1.4, uLightColor, 0.55) * strand * ndlWrap;
                }
                // Crisp wet cornea catchlight for lifelike eyes (dims cleanly during blink)
                if (isEye > 0.5) {
                    spec += uLightColor * pow(ndh, 128.0) * 1.15 * eyeOpen;
                }
                lit += spec;

                // Crisp Fresnel rim backlight (stronger on hair shoulders & cloth silhouette)
                float fres = 1.0 - max(dot(n, viewDir), 0.0);
                float fresnel = fres * fres * fres;
                float rimWeight = mix(0.32, 0.52, max(isHair, isSkin * 0.6));
                lit += mix(uFogColor, uLightColor * vec3(1.12, 0.94, 0.78), 0.50) * fresnel * rimWeight * (0.35 + 0.65 * hemi);

                // ACES Filmic tone mapping with crisp natural saturation
                lit = acesHuman(lit * 1.08);
                float hLum = dot(lit, vec3(0.299, 0.587, 0.114));
                lit = clamp(mix(vec3(hLum), lit, 1.08), 0.0, 1.0);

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

enum class HumanMatRole {
    SKIN,
    HAIR,
    EYE,
    TOP_GARMENT,
    BOTTOM_GARMENT,
    METAL,
    OTHER
}

private class SkinnedPrimitive(
    vertexBuf: FloatBuffer, // stride 16 floats: pos3, norm3, uv2, joint4, weight4
    indexBuf: ShortBuffer,
    val indexCount: Int,
    val baseR: Float,
    val baseG: Float,
    val baseB: Float,
    val textureId: Int,
    val roughness: Float,
    val metallic: Float,
    val doubleSided: Boolean,
    val alphaCutoff: Float,
    val role: HumanMatRole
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
    val name: String,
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
 * High-realism GPU skeletal-skinning GLB character model with:
 * - True PBR roughness/metallic & skin SSS + anisotropic hair + eye catchlight shading
 * - doubleSided hair rendering & alpha cutoff support
 * - Smooth quaternion SLERP & clip cross-fade blending
 * - Procedural skeletal poses (Sit, Drive, Wave, Wait, Climb, breathing & Head gaze look-at)
 * - Per-instance clothing & hair tint variation that preserves natural skin/eye colors
 */
class GlbSkinnedModel private constructor(
    private val primitives: List<SkinnedPrimitive>,
    private val joints: List<JointRestPose>,
    private val clips: Map<String, SkinnedClip>,
    private val textureIds: IntArray
) {
    private val jointIndexByName = HashMap<String, Int>(joints.size).apply {
        joints.forEachIndexed { idx, j -> this[j.name] = idx }
    }

    private val curT = FloatArray(joints.size * 3)
    private val curQ = FloatArray(joints.size * 4)
    private val tmpT = FloatArray(joints.size * 3)
    private val tmpQ = FloatArray(joints.size * 4)
    private val localMats = Array(joints.size) { FloatArray(16) }
    private val globalMats = Array(joints.size) { FloatArray(16) }
    private val jointPalette = FloatArray(SkinnedShaderProgram.MAX_JOINTS * 16)
    private val scratchRot = FloatArray(16)
    private val scratchTmp = FloatArray(16)
    private val scratchQ = FloatArray(4)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    // Cached joint indices for zero-allocation procedural poses
    private val idxHips = jointIndexByName["Hips"] ?: -1
    private val idxSpine = jointIndexByName["Spine"] ?: -1
    private val idxChest = jointIndexByName["Chest"] ?: -1
    private val idxNeck = jointIndexByName["Neck"] ?: -1
    private val idxHead = jointIndexByName["Head"] ?: -1
    private val idxUpperArmL = jointIndexByName["UpperArm_L"] ?: -1
    private val idxLowerArmL = jointIndexByName["LowerArm_L"] ?: -1
    private val idxHandL = jointIndexByName["Hand_L"] ?: -1
    private val idxUpperArmR = jointIndexByName["UpperArm_R"] ?: -1
    private val idxLowerArmR = jointIndexByName["LowerArm_R"] ?: -1
    private val idxHandR = jointIndexByName["Hand_R"] ?: -1
    private val idxUpperLegL = jointIndexByName["UpperLeg_L"] ?: -1
    private val idxLowerLegL = jointIndexByName["LowerLeg_L"] ?: -1
    private val idxFootL = jointIndexByName["Foot_L"] ?: -1
    private val idxUpperLegR = jointIndexByName["UpperLeg_R"] ?: -1
    private val idxLowerLegR = jointIndexByName["LowerLeg_R"] ?: -1
    private val idxFootR = jointIndexByName["Foot_R"] ?: -1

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

    private fun sampleClipInto(clipName: String, timeSec: Float, outT: FloatArray, outQ: FloatArray) {
        val jCount = joints.size
        for (i in 0 until jCount) {
            val j = joints[i]
            outT[i * 3] = j.tx; outT[i * 3 + 1] = j.ty; outT[i * 3 + 2] = j.tz
            outQ[i * 4] = j.qx; outQ[i * 4 + 1] = j.qy; outQ[i * 4 + 2] = j.qz; outQ[i * 4 + 3] = j.qw
        }

        val clip = clips[clipName] ?: clips["Idle"] ?: return
        if (clip.duration <= 0.001f) return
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
                slerp(
                    outQ, ji * 4,
                    ch.values[i0 * 4], ch.values[i0 * 4 + 1], ch.values[i0 * 4 + 2], ch.values[i0 * 4 + 3],
                    ch.values[i1 * 4], ch.values[i1 * 4 + 1], ch.values[i1 * 4 + 2], ch.values[i1 * 4 + 3],
                    alpha
                )
            } else {
                outT[ji * 3] = ch.values[i0 * 3] + (ch.values[i1 * 3] - ch.values[i0 * 3]) * alpha
                outT[ji * 3 + 1] = ch.values[i0 * 3 + 1] + (ch.values[i1 * 3 + 1] - ch.values[i0 * 3 + 1]) * alpha
                outT[ji * 3 + 2] = ch.values[i0 * 3 + 2] + (ch.values[i1 * 3 + 2] - ch.values[i0 * 3 + 2]) * alpha
            }
        }
    }

    /** Multiplies a local Euler delta (deg, XYZ order) into joint rotation `curQ[ji*4..+3]`. */
    private fun applyLocalRotDeg(ji: Int, rxDeg: Float, ryDeg: Float, rzDeg: Float) {
        if (ji < 0 || ji >= joints.size) return
        if (rxDeg == 0f && ryDeg == 0f && rzDeg == 0f) return
        eulerToQuat(scratchQ, rxDeg, ryDeg, rzDeg)
        val b = ji * 4
        val ax = curQ[b]; val ay = curQ[b + 1]; val az = curQ[b + 2]; val aw = curQ[b + 3]
        val bx = scratchQ[0]; val by = scratchQ[1]; val bz = scratchQ[2]; val bw = scratchQ[3]
        var rx = aw * bx + ax * bw + ay * bz - az * by
        var ry = aw * by - ax * bz + ay * bw + az * bx
        var rz = aw * bz + ax * by - ay * bx + az * bw
        var rw = aw * bw - ax * bx - ay * by - az * bz
        val inv = 1f / sqrt(rx * rx + ry * ry + rz * rz + rw * rw).coerceAtLeast(0.0001f)
        curQ[b] = rx * inv; curQ[b + 1] = ry * inv; curQ[b + 2] = rz * inv; curQ[b + 3] = rw * inv
    }

    /** Replaces joint rotation with rest * Euler delta (deg) for rock-solid procedural Sit/Wave poses. */
    private fun setRestPlusRotDeg(ji: Int, rxDeg: Float, ryDeg: Float, rzDeg: Float, blend: Float = 1f) {
        if (ji < 0 || ji >= joints.size) return
        val j = joints[ji]
        eulerToQuat(scratchQ, rxDeg, ryDeg, rzDeg)
        val bx = scratchQ[0]; val by = scratchQ[1]; val bz = scratchQ[2]; val bw = scratchQ[3]
        var tx = j.qw * bx + j.qx * bw + j.qy * bz - j.qz * by
        var ty = j.qw * by - j.qx * bz + j.qy * bw + j.qz * bx
        var tz = j.qw * bz + j.qx * by - j.qy * bx + j.qz * bw
        var tw = j.qw * bw - j.qx * bx - j.qy * by - j.qz * bz
        val inv = 1f / sqrt(tx * tx + ty * ty + tz * tz + tw * tw).coerceAtLeast(0.0001f)
        tx *= inv; ty *= inv; tz *= inv; tw *= inv
        val b = ji * 4
        if (blend >= 0.999f) {
            curQ[b] = tx; curQ[b + 1] = ty; curQ[b + 2] = tz; curQ[b + 3] = tw
        } else {
            slerp(curQ, b, curQ[b], curQ[b + 1], curQ[b + 2], curQ[b + 3], tx, ty, tz, tw, blend)
        }
    }

    private fun evaluateClip(
        clipName: String,
        timeSec: Float,
        poseOverride: String?,
        lookYawDeg: Float,
        lookPitchDeg: Float,
        spineStoopDeg: Float,
        driveHandsMode: Boolean,
        breathPhase: Float,
        blendClipName: String? = null,
        blendFactor: Float = 0f,
        sitBlend: Float = 1f,
        lodLevel: Int = 0
    ) {
        val jCount = joints.size
        sampleClipInto(clipName, timeSec, curT, curQ)

        // LOD 2 (distant > 62m): skip cross-fade & micro-expression math for peak Android FPS
        if (lodLevel < 2 && blendClipName != null && blendFactor > 0.01f) {
            val bf = blendFactor.coerceIn(0f, 1f)
            sampleClipInto(blendClipName, timeSec, tmpT, tmpQ)
            for (i in 0 until jCount) {
                val tb = i * 3
                curT[tb] += (tmpT[tb] - curT[tb]) * bf
                curT[tb + 1] += (tmpT[tb + 1] - curT[tb + 1]) * bf
                curT[tb + 2] += (tmpT[tb + 2] - curT[tb + 2]) * bf
                val qb = i * 4
                slerp(
                    curQ, qb,
                    curQ[qb], curQ[qb + 1], curQ[qb + 2], curQ[qb + 3],
                    tmpQ[qb], tmpQ[qb + 1], tmpQ[qb + 2], tmpQ[qb + 3],
                    bf
                )
            }
        }

        // Natural living breathing micro-animation (Chest expansion & gentle shoulder sway)
        val breath = sin(breathPhase)
        val swaySlow = sin(breathPhase * 0.43f)
        if (lodLevel == 0 && poseOverride != "Dead") {
            applyLocalRotDeg(idxChest, breath * 1.4f, swaySlow * 0.9f, 0f)
            applyLocalRotDeg(idxSpine, breath * 0.7f + spineStoopDeg * 0.55f, 0f, swaySlow * 0.6f)
            if (spineStoopDeg != 0f) {
                applyLocalRotDeg(idxChest, spineStoopDeg * 0.45f, 0f, 0f)
                applyLocalRotDeg(idxNeck, -spineStoopDeg * 0.45f, 0f, 0f)
            }
        } else if (poseOverride != "Dead" && spineStoopDeg != 0f) {
            applyLocalRotDeg(idxSpine, spineStoopDeg * 0.65f, 0f, 0f)
        }

        // Procedural skeletal pose overrides keyed by exact 17-joint human rig names
        when (poseOverride) {
            "Sit" -> {
                // Smooth cubic-eased sitting-down / standing-up blend (0f = standing, 1f = seated)
                val sbRaw = sitBlend.coerceIn(0f, 1f)
                val sb = sbRaw * sbRaw * (3f - 2f * sbRaw)
                if (idxHips >= 0) {
                    val restY = joints[idxHips].ty
                    val restZ = joints[idxHips].tz
                    curT[idxHips * 3 + 1] = restY + (restY * 0.64f - restY) * sb
                    curT[idxHips * 3 + 2] = restZ - (restY * 0.04f) * sb
                }
                setRestPlusRotDeg(idxSpine, -4f + breath * 1.1f, swaySlow * 1.2f, 0f, blend = sb)
                setRestPlusRotDeg(idxChest, 3f + breath * 1.4f, swaySlow * 1.0f, 0f, blend = sb)
                setRestPlusRotDeg(idxUpperLegL, -84f, 5f, -4f, blend = sb)
                setRestPlusRotDeg(idxUpperLegR, -84f, -5f, 4f, blend = sb)
                setRestPlusRotDeg(idxLowerLegL, 82f, 0f, 0f, blend = sb)
                setRestPlusRotDeg(idxLowerLegR, 82f, 0f, 0f, blend = sb)
                setRestPlusRotDeg(idxFootL, 6f, 0f, 0f, blend = sb)
                setRestPlusRotDeg(idxFootR, 6f, 0f, 0f, blend = sb)
                if (driveHandsMode) {
                    val steerArm = sin(breathPhase * 0.35f) * 2.5f
                    setRestPlusRotDeg(idxUpperArmL, -56f, 10f, -12f, blend = sb)
                    setRestPlusRotDeg(idxLowerArmL, -34f + steerArm, -8f, 0f, blend = sb)
                    setRestPlusRotDeg(idxHandL, 0f, 0f, 12f, blend = sb)
                    setRestPlusRotDeg(idxUpperArmR, -56f, -10f, 12f, blend = sb)
                    setRestPlusRotDeg(idxLowerArmR, -34f - steerArm, 8f, 0f, blend = sb)
                    setRestPlusRotDeg(idxHandR, 0f, 0f, -12f, blend = sb)
                } else {
                    val handDrift = sin(breathPhase * 0.55f) * 2.2f
                    setRestPlusRotDeg(idxUpperArmL, -28f, 12f, -10f, blend = sb)
                    setRestPlusRotDeg(idxLowerArmL, -52f + handDrift, -16f, 0f, blend = sb)
                    setRestPlusRotDeg(idxUpperArmR, -28f, -12f, 10f, blend = sb)
                    setRestPlusRotDeg(idxLowerArmR, -52f - handDrift, 16f, 0f, blend = sb)
                }
            }
            "Wave" -> {
                val waveOsc = sin(breathPhase * 4.2f)
                setRestPlusRotDeg(idxUpperArmR, -135f, -18f, 22f + waveOsc * 10f, blend = 0.92f)
                setRestPlusRotDeg(idxLowerArmR, -42f, 0f, waveOsc * 24f, blend = 0.92f)
                setRestPlusRotDeg(idxHandR, 0f, 0f, waveOsc * 16f, blend = 0.85f)
                setRestPlusRotDeg(idxUpperArmL, -10f, 0f, -8f, blend = 0.72f)
                setRestPlusRotDeg(idxLowerArmL, -18f, 0f, 0f, blend = 0.72f)
                applyLocalRotDeg(idxChest, -3f, -6f, -2f)
            }
            "Talk" -> {
                // Friendly natural conversation pose: alternating expressive hand gestures + head nod!
                val gR = sin(breathPhase * 2.4f)
                val gL = sin(breathPhase * 1.9f + 1.6f)
                val nod = sin(breathPhase * 3.1f) * 4.5f
                val sway = sin(breathPhase * 0.7f) * 3.5f
                applyLocalRotDeg(idxHips, 0f, sway, sin(breathPhase * 0.55f) * 1.8f)
                applyLocalRotDeg(idxChest, 2f + nod * 0.25f, -sway * 0.7f, 0f)
                applyLocalRotDeg(idxHead, nod, sin(breathPhase * 1.3f) * 7f, sin(breathPhase * 0.8f) * 3f)
                setRestPlusRotDeg(idxUpperArmR, -42f + gR * 12f, -12f, 12f + gR * 6f, blend = 0.82f)
                setRestPlusRotDeg(idxLowerArmR, -56f + gR * 16f, -10f, 0f, blend = 0.82f)
                setRestPlusRotDeg(idxHandR, gR * 14f, 0f, gR * 10f, blend = 0.75f)
                setRestPlusRotDeg(idxUpperArmL, -28f + gL * 9f, 10f, -10f - gL * 4f, blend = 0.74f)
                setRestPlusRotDeg(idxLowerArmL, -46f + gL * 14f, 12f, 0f, blend = 0.74f)
            }
            "Wait" -> {
                val shift = sin(breathPhase * 0.52f)
                if (lodLevel < 2 && idxHips >= 0) curT[idxHips * 3] = joints[idxHips].tx + shift * 0.018f
                applyLocalRotDeg(idxHips, 0f, shift * 3f, shift * 2.2f)
                applyLocalRotDeg(idxUpperArmL, -8f + breath * 1.4f, 0f, -6f)
                applyLocalRotDeg(idxLowerArmL, -22f + shift * 4f, 0f, 0f)
                applyLocalRotDeg(idxUpperArmR, -10f - breath * 1.4f, 0f, 6f)
                applyLocalRotDeg(idxLowerArmR, -20f - shift * 4f, 0f, 0f)
            }
            "Climb" -> {
                applyLocalRotDeg(idxSpine, 10f, 0f, 0f)
                applyLocalRotDeg(idxChest, 8f, 0f, 0f)
                applyLocalRotDeg(idxUpperLegL, -24f * (0.5f + 0.5f * sin(timeSec * 6.5f)), 0f, 0f)
                applyLocalRotDeg(idxLowerLegL, 28f * (0.5f + 0.5f * sin(timeSec * 6.5f)), 0f, 0f)
                applyLocalRotDeg(idxUpperLegR, -24f * (0.5f - 0.5f * sin(timeSec * 6.5f)), 0f, 0f)
                applyLocalRotDeg(idxLowerLegR, 28f * (0.5f - 0.5f * sin(timeSec * 6.5f)), 0f, 0f)
                applyLocalRotDeg(idxUpperArmR, -38f, 0f, 10f)
                applyLocalRotDeg(idxLowerArmR, -28f, 0f, 0f)
            }
        }

        // Expressive natural head gaze (split gracefully across Neck + Head)
        if (lodLevel < 2 && poseOverride != "Dead" && (abs(lookYawDeg) > 0.2f || abs(lookPitchDeg) > 0.2f)) {
            val yawClamped = lookYawDeg.coerceIn(-48f, 48f)
            val pitchClamped = lookPitchDeg.coerceIn(-22f, 22f)
            applyLocalRotDeg(idxNeck, pitchClamped * 0.35f, yawClamped * 0.35f, 0f)
            applyLocalRotDeg(idxHead, pitchClamped * 0.65f, yawClamped * 0.65f, -yawClamped * 0.06f)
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
        pitchDeg: Float = 0f,
        rollDeg: Float = 0f,
        poseOverride: String? = null,
        lookYawDeg: Float = 0f,
        lookPitchDeg: Float = 0f,
        spineStoopDeg: Float = 0f,
        driveHandsMode: Boolean = false,
        breathPhase: Float = timeSec * 1.9f,
        garmentTint: FloatArray? = null,
        pantsTint: FloatArray? = null,
        hairTint: FloatArray? = null,
        blendClipName: String? = null,
        blendFactor: Float = 0f,
        blinkAmt: Float = 0f,
        sitBlend: Float = 1f,
        lodLevel: Int = 0
    ) {
        evaluateClip(
            clipName = clipName,
            timeSec = timeSec,
            poseOverride = if (pitchDeg != 0f) "Dead" else poseOverride,
            lookYawDeg = lookYawDeg,
            lookPitchDeg = lookPitchDeg,
            spineStoopDeg = spineStoopDeg,
            driveHandsMode = driveHandsMode,
            breathPhase = breathPhase,
            blendClipName = blendClipName,
            blendFactor = blendFactor,
            sitBlend = sitBlend,
            lodLevel = lodLevel
        )
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, worldX, worldY, worldZ)
        if (rotYDeg != 0f) Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        if (rollDeg != 0f) Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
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
        GLES20.glUniform1f(shader.uBlink, blinkAmt.coerceIn(0f, 1f))
        GLES20.glUniform1i(shader.uTex, 0)

        val strideBytes = 16 * 4
        var cullDisabled = false
        for (p in primitives) {
            if (p.doubleSided && !cullDisabled) {
                GLES20.glDisable(GLES20.GL_CULL_FACE)
                cullDisabled = true
            } else if (!p.doubleSided && cullDisabled) {
                GLES20.glEnable(GLES20.GL_CULL_FACE)
                cullDisabled = false
            }

            var tr = p.baseR
            var tg = p.baseG
            var tb = p.baseB
            when (p.role) {
                HumanMatRole.TOP_GARMENT -> if (garmentTint != null) {
                    tr *= garmentTint[0]; tg *= garmentTint[1]; tb *= garmentTint[2]
                }
                HumanMatRole.BOTTOM_GARMENT -> if (pantsTint != null) {
                    tr *= pantsTint[0]; tg *= pantsTint[1]; tb *= pantsTint[2]
                }
                HumanMatRole.HAIR -> if (hairTint != null) {
                    tr *= hairTint[0]; tg *= hairTint[1]; tb *= hairTint[2]
                }
                else -> Unit
            }

            val matKindF = when (p.role) {
                HumanMatRole.SKIN -> 1f
                HumanMatRole.HAIR -> 2f
                HumanMatRole.EYE -> 3f
                HumanMatRole.METAL -> 4f
                else -> 0f
            }

            val useTex = p.textureId != 0
            GLES20.glUniform3f(shader.uColorTint, tr, tg, tb)
            GLES20.glUniform1f(shader.uUseTex, if (useTex) 1f else 0f)
            GLES20.glUniform1f(shader.uRoughness, p.roughness)
            GLES20.glUniform1f(shader.uMetallic, p.metallic)
            GLES20.glUniform1f(shader.uMatKind, matKindF)
            GLES20.glUniform1f(shader.uAlphaCutoff, p.alphaCutoff)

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
        if (cullDisabled) {
            GLES20.glEnable(GLES20.GL_CULL_FACE)
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glDisableVertexAttribArray(shader.aJoints)
        GLES20.glDisableVertexAttribArray(shader.aWeights)
    }

    /**
     * Draw inside an existing local parent transform (e.g. bus cabin pitch/roll/heading)
     * so seated driver, passengers & walking ayudante lock rigidly to the bus frame.
     */
    fun drawInParentTransform(
        shader: SkinnedShaderProgram,
        parentMat: FloatArray,
        localX: Float,
        localY: Float,
        localZ: Float,
        localRotYDeg: Float,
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
        poseOverride: String? = null,
        lookYawDeg: Float = 0f,
        lookPitchDeg: Float = 0f,
        spineStoopDeg: Float = 0f,
        driveHandsMode: Boolean = false,
        breathPhase: Float = timeSec * 1.9f,
        garmentTint: FloatArray? = null,
        pantsTint: FloatArray? = null,
        hairTint: FloatArray? = null,
        blinkAmt: Float = 0f,
        sitBlend: Float = 1f,
        lodLevel: Int = 0
    ) {
        evaluateClip(
            clipName = clipName,
            timeSec = timeSec,
            poseOverride = poseOverride,
            lookYawDeg = lookYawDeg,
            lookPitchDeg = lookPitchDeg,
            spineStoopDeg = spineStoopDeg,
            driveHandsMode = driveHandsMode,
            breathPhase = breathPhase,
            sitBlend = sitBlend,
            lodLevel = lodLevel
        )
        System.arraycopy(parentMat, 0, modelMatrix, 0, 16)
        Matrix.translateM(modelMatrix, 0, localX, localY, localZ)
        if (localRotYDeg != 0f) Matrix.rotateM(modelMatrix, 0, localRotYDeg, 0f, 1f, 0f)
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
        GLES20.glUniform1f(shader.uBlink, blinkAmt.coerceIn(0f, 1f))
        GLES20.glUniform1i(shader.uTex, 0)

        val strideBytes = 16 * 4
        var cullDisabled = false
        for (p in primitives) {
            if (p.doubleSided && !cullDisabled) {
                GLES20.glDisable(GLES20.GL_CULL_FACE)
                cullDisabled = true
            } else if (!p.doubleSided && cullDisabled) {
                GLES20.glEnable(GLES20.GL_CULL_FACE)
                cullDisabled = false
            }

            var tr = p.baseR
            var tg = p.baseG
            var tb = p.baseB
            when (p.role) {
                HumanMatRole.TOP_GARMENT -> if (garmentTint != null) {
                    tr *= garmentTint[0]; tg *= garmentTint[1]; tb *= garmentTint[2]
                }
                HumanMatRole.BOTTOM_GARMENT -> if (pantsTint != null) {
                    tr *= pantsTint[0]; tg *= pantsTint[1]; tb *= pantsTint[2]
                }
                HumanMatRole.HAIR -> if (hairTint != null) {
                    tr *= hairTint[0]; tg *= hairTint[1]; tb *= hairTint[2]
                }
                else -> Unit
            }

            val matKindF = when (p.role) {
                HumanMatRole.SKIN -> 1f
                HumanMatRole.HAIR -> 2f
                HumanMatRole.EYE -> 3f
                HumanMatRole.METAL -> 4f
                else -> 0f
            }

            val useTex = p.textureId != 0
            GLES20.glUniform3f(shader.uColorTint, tr, tg, tb)
            GLES20.glUniform1f(shader.uUseTex, if (useTex) 1f else 0f)
            GLES20.glUniform1f(shader.uRoughness, p.roughness)
            GLES20.glUniform1f(shader.uMetallic, p.metallic)
            GLES20.glUniform1f(shader.uMatKind, matKindF)
            GLES20.glUniform1f(shader.uAlphaCutoff, p.alphaCutoff)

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
        if (cullDisabled) {
            GLES20.glEnable(GLES20.GL_CULL_FACE)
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
        private const val DEG_TO_RAD = (Math.PI / 180.0).toFloat()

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

        private fun classifyRole(matName: String): HumanMatRole {
            val n = matName.lowercase()
            return when {
                "skin" in n || "face" in n || "lip" in n || "ear" in n -> HumanMatRole.SKIN
                "hair" in n || "beard" in n || "brow" in n -> HumanMatRole.HAIR
                "eye" in n -> HumanMatRole.EYE
                "steel" in n || "chrome" in n || "metal" in n || "gold" in n || "buckle" in n || "badge" in n || "can_" in n -> HumanMatRole.METAL
                "tee" in n || "shirt" in n || "knit" in n || "suit" in n || "tweed" in n || "scrub" in n ||
                    "jacket" in n || "coat" in n || "hood" in n || "sweater" in n || "vest" in n || "red" == n ||
                    "sky" == n || "green" == n || "yellow" == n || "orange" == n -> HumanMatRole.TOP_GARMENT
                "denim" in n || "pant" in n || "slack" in n || "cord" in n || "legging" in n || "jean" in n ||
                    "trouser" in n || "brown" == n || "charcoal" == n || "tan" == n -> HumanMatRole.BOTTOM_GARMENT
                else -> HumanMatRole.OTHER
            }
        }

        private fun slerp(
            out: FloatArray, offset: Int,
            ax: Float, ay: Float, az: Float, aw: Float,
            bx0: Float, by0: Float, bz0: Float, bw0: Float,
            t: Float
        ) {
            var bx = bx0; var by = by0; var bz = bz0; var bw = bw0
            var dot = ax * bx + ay * by + az * bz + aw * bw
            if (dot < 0f) {
                dot = -dot
                bx = -bx; by = -by; bz = -bz; bw = -bw
            }
            if (dot > 0.9995f) {
                var rx = ax + (bx - ax) * t
                var ry = ay + (by - ay) * t
                var rz = az + (bz - az) * t
                var rw = aw + (bw - aw) * t
                val inv = 1f / sqrt(rx * rx + ry * ry + rz * rz + rw * rw).coerceAtLeast(0.0001f)
                out[offset] = rx * inv; out[offset + 1] = ry * inv; out[offset + 2] = rz * inv; out[offset + 3] = rw * inv
                return
            }
            val theta0 = acos(dot.coerceIn(-1f, 1f))
            val theta = theta0 * t
            val sinTheta = sin(theta)
            val sinTheta0 = sin(theta0).coerceAtLeast(0.0001f)
            val s0 = cos(theta) - dot * sinTheta / sinTheta0
            val s1 = sinTheta / sinTheta0
            out[offset] = s0 * ax + s1 * bx
            out[offset + 1] = s0 * ay + s1 * by
            out[offset + 2] = s0 * az + s1 * bz
            out[offset + 3] = s0 * aw + s1 * bw
        }

        private fun eulerToQuat(out: FloatArray, rxDeg: Float, ryDeg: Float, rzDeg: Float) {
            val hx = rxDeg * DEG_TO_RAD * 0.5f
            val hy = ryDeg * DEG_TO_RAD * 0.5f
            val hz = rzDeg * DEG_TO_RAD * 0.5f
            val cx = cos(hx); val sx = sin(hx)
            val cy = cos(hy); val sy = sin(hy)
            val cz = cos(hz); val sz = sin(hz)
            // YXZ intrinsic order: natural for human head/neck/spine/limb rotation
            out[0] = cy * sx * cz + sy * cx * sz
            out[1] = sy * cx * cz - cy * sx * sz
            out[2] = cy * cx * sz - sy * sx * cz
            out[3] = cy * cx * cz + sy * sx * sz
        }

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

            // Upload baseColor textures with crisp filtering & edge clamping (prevents eye/face seam bleed)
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
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
                    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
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
                    name = n.optString("name", "J_$ji"),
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

            // Parse primitives with true PBR factors, doubleSided hair flags & material roles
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
                val matName = m?.optString("name", "") ?: ""
                val role = classifyRole(matName)
                val pbr = m?.optJSONObject("pbrMetallicRoughness")
                val bc = pbr?.optJSONArray("baseColorFactor")
                val r = if (bc != null) linearToSrgb(bc.getDouble(0)) else 1f
                val g = if (bc != null) linearToSrgb(bc.getDouble(1)) else 1f
                val b = if (bc != null) linearToSrgb(bc.getDouble(2)) else 1f
                val rough = pbr?.optDouble("roughnessFactor", 0.78)?.toFloat()?.coerceIn(0.12f, 0.98f) ?: 0.78f
                val metal = if (pbr != null && pbr.has("metallicFactor")) {
                    pbr.optDouble("metallicFactor", 0.0).toFloat().coerceIn(0f, 1f)
                } else if (role == HumanMatRole.METAL) {
                    0.85f
                } else {
                    0.0f
                }
                val doubleSided = m?.optBoolean("doubleSided", false) == true || role == HumanMatRole.HAIR
                val alphaMode = m?.optString("alphaMode", "OPAQUE") ?: "OPAQUE"
                val alphaCutoff = if (alphaMode == "MASK") m?.optDouble("alphaCutoff", 0.5)?.toFloat() ?: 0.5f else 0f
                val texIdx = pbr?.optJSONObject("baseColorTexture")?.optInt("index", -1) ?: -1
                val texId = if (texIdx in glTex.indices) glTex[texIdx] else 0
                builtPrims += SkinnedPrimitive(vBuf, iBuf, idx.size, r, g, b, texId, rough, metal, doubleSided, alphaCutoff, role)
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
