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

data class GlbMaterialInfo(
    val name: String,
    val baseR: Float,
    val baseG: Float,
    val baseB: Float,
    val alpha: Float,
    val isBlend: Boolean,
    val doubleSided: Boolean,
    val textureId: Int,
    val hasEmissive: Boolean,
    val emissiveStrength: Float,
    val isLamp: Boolean,
    val isHeadlight: Boolean = false,
    val isTailLight: Boolean = false,
    val isTurnAmber: Boolean = false,
    val isSirenRed: Boolean = false,
    val isSirenBlue: Boolean = false,
    val isCabinLight: Boolean = false,
    val isScreenOrSign: Boolean = false,
    val isLiveryBody: Boolean = false,
    val isGlass: Boolean = false,
    val isInteriorTrim: Boolean = false,
    val roughness: Float = 0.52f,
    val metallic: Float = 0.0f
)

class GlbPrimitive(
    vertexBuffer: FloatBuffer,
    indexBuffer: ShortBuffer,
    private val indexCount: Int,
    val material: GlbMaterialInfo
) {
    val vboId: Int
    val iboId: Int

    init {
        val ids = IntArray(2)
        GLES20.glGenBuffers(2, ids, 0)
        vboId = ids[0]
        iboId = ids[1]

        vertexBuffer.position(0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(
            GLES20.GL_ARRAY_BUFFER,
            vertexBuffer.remaining() * 4,
            vertexBuffer,
            GLES20.GL_STATIC_DRAW
        )

        indexBuffer.position(0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES20.glBufferData(
            GLES20.GL_ELEMENT_ARRAY_BUFFER,
            indexBuffer.remaining() * 2,
            indexBuffer,
            GLES20.GL_STATIC_DRAW
        )

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun release() {
        val ids = intArrayOf(vboId, iboId)
        GLES20.glDeleteBuffers(2, ids, 0)
    }
    fun draw(
        shader: WorldShaderProgram,
        modelMatrix: FloatArray,
        vpMatrix: FloatArray,
        mvpMatrix: FloatArray,
        nightFactor: Float,
        lightsOn: Boolean = false,
        braking: Boolean = false,
        blinkActive: Boolean = false,
        liveryTint: FloatArray? = null,
        sirenRedOn: Boolean = false,
        sirenBlueOn: Boolean = false,
        glassAlphaOverride: Float? = null,
        interiorLightBoost: Float = 0f,
        interiorRedOverride: Boolean = false
    ) {
        if (indexCount <= 0) return

        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMvp, 1, false, mvpMatrix, 0)

        var useTex = material.textureId != 0
        val matOverrideRgb: FloatArray? = if (interiorRedOverride) {
            when (material.name) {
                "Lining", "Cream", "Trim", "Livery_Vintage" -> floatArrayOf(0.76f, 0.05f, 0.07f)
                "Headliner", "Wood", "Wood_Pole" -> floatArrayOf(0.68f, 0.045f, 0.065f)
                "Lining_Dark", "Green_Deep", "Navy" -> floatArrayOf(0.50f, 0.03f, 0.045f)
                "Seat_Green", "Seat_Brown" -> floatArrayOf(0.72f, 0.05f, 0.07f)
                "Grab", "Grab_Steel", "Rail_Brass", "Chrome", "Steel", "Lens_Dim", "Plate_Back", "Pedal" -> floatArrayOf(0.80f, 0.06f, 0.08f)
                "Light" -> floatArrayOf(0.92f, 0.14f, 0.16f)
                else -> null
            }
        } else null

        if (matOverrideRgb != null) {
            useTex = false
            GLES20.glUniform3f(shader.uColorTint, matOverrideRgb[0], matOverrideRgb[1], matOverrideRgb[2])
        } else if (material.isLiveryBody && liveryTint != null) {
            // Preserve textures/details on buses while letting solid Paint cars match traffic colors cleanly
            val blend = if (useTex) 0.52f else 0.88f
            val r = VecMath.lerp(material.baseR, liveryTint[0], blend)
            val g = VecMath.lerp(material.baseG, liveryTint[1], blend)
            val b = VecMath.lerp(material.baseB, liveryTint[2], blend)
            GLES20.glUniform3f(shader.uColorTint, r, g, b)
        } else {
            GLES20.glUniform3f(shader.uColorTint, material.baseR, material.baseG, material.baseB)
        }

        val effectiveAlpha = if (material.isGlass && glassAlphaOverride != null) {
            minOf(material.alpha, glassAlphaOverride)
        } else {
            material.alpha
        }
        GLES20.glUniform1f(shader.uAlpha, effectiveAlpha)
        GLES20.glUniform1f(shader.uUseTex, if (useTex) 1f else 0f)

        val emissive = when {
            material.isSirenRed -> if (sirenRedOn) 1.0f else 0.14f
            material.isSirenBlue -> if (sirenBlueOn) 1.0f else 0.14f
            material.isTailLight -> if (braking) 1.0f else if (lightsOn) 0.52f else 0.14f
            material.isTurnAmber -> if (blinkActive) 1.0f else 0.08f
            material.isHeadlight -> if (lightsOn) 1.0f else 0.16f
            material.isScreenOrSign -> 0.85f
            material.isCabinLight -> if (lightsOn || nightFactor > 0.4f) 0.96f else 0.42f
            material.isLamp -> 0.35f + nightFactor * 0.65f
            material.hasEmissive -> (0.35f + nightFactor * 0.62f) * material.emissiveStrength
            material.isInteriorTrim && interiorLightBoost > 0f -> interiorLightBoost.coerceAtMost(0.18f)
            else -> 0f
        }
        GLES20.glUniform1f(shader.uEmissive, emissive.coerceIn(0f, 1f))
        GLES20.glUniform1f(shader.uMatRoughness, material.roughness)
        GLES20.glUniform1f(shader.uMatMetallic, material.metallic)

        if (useTex) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, material.textureId)
        }

        if (material.doubleSided) {
            GLES20.glDisable(GLES20.GL_CULL_FACE)
        }
        if (material.isBlend) {
            GLES20.glDepthMask(false)
        }

        val strideBytes = MeshData.STRIDE_FLOATS * 4
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)

        GLES20.glEnableVertexAttribArray(shader.aPos)
        GLES20.glVertexAttribPointer(shader.aPos, 3, GLES20.GL_FLOAT, false, strideBytes, 0)

        GLES20.glEnableVertexAttribArray(shader.aNormal)
        GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, strideBytes, 3 * 4)

        GLES20.glEnableVertexAttribArray(shader.aTex)
        GLES20.glVertexAttribPointer(shader.aTex, 2, GLES20.GL_FLOAT, false, strideBytes, 6 * 4)

        GLES20.glEnableVertexAttribArray(shader.aColor)
        GLES20.glVertexAttribPointer(shader.aColor, 3, GLES20.GL_FLOAT, false, strideBytes, 8 * 4)

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)

        if (material.isBlend) {
            GLES20.glDepthMask(true)
        }
    }
}

class GlbNode(
    val name: String,
    val parentIdx: Int,
    val hasMesh: Boolean,
    val opaquePrimitives: List<GlbPrimitive>,
    val blendPrimitives: List<GlbPrimitive>,
    val baseMatrix: FloatArray
)

class GlbModel(
    val nodes: List<GlbNode>,
    val textureIds: IntArray,
    val steeringWheelPos: FloatArray? = null
) {
    private val worldNodeMats = Array(nodes.size) { FloatArray(16) }
    private val animMatrix = FloatArray(16)
    private val tempMatrix = FloatArray(16)

    fun release() {
        for (n in nodes) {
            for (p in n.opaquePrimitives) p.release()
            for (p in n.blendPrimitives) p.release()
        }
        val valid = textureIds.filter { it != 0 }.toIntArray()
        if (valid.isNotEmpty()) {
            GLES20.glDeleteTextures(valid.size, valid, 0)
        }
    }

    fun draw(
        shader: WorldShaderProgram,
        worldX: Float,
        worldY: Float,
        worldZ: Float,
        rotYDeg: Float,
        scale: Float,
        vpMatrix: FloatArray,
        scratchModel: FloatArray,
        scratchMvp: FloatArray,
        nightFactor: Float,
        pitchDeg: Float = 0f,
        rollDeg: Float = 0f,
        lightsOn: Boolean = false,
        braking: Boolean = false,
        blinkActive: Boolean = false,
        liveryTint: FloatArray? = null,
        sirenRedOn: Boolean = false,
        sirenBlueOn: Boolean = false,
        hideNodeName: String? = null,
        glassAlphaOverride: Float? = null,
        interiorLightBoost: Float = 0f,
        interiorRedOverride: Boolean = false,
        wheelWorldYOffsetProvider: ((String) -> Float)? = null,
        nodeAnimProvider: ((String, FloatArray) -> Unit)? = null
    ) {
        Matrix.setIdentityM(scratchModel, 0)
        Matrix.translateM(scratchModel, 0, worldX, worldY, worldZ)
        if (rotYDeg != 0f) Matrix.rotateM(scratchModel, 0, rotYDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(scratchModel, 0, pitchDeg, 1f, 0f, 0f)
        if (rollDeg != 0f) Matrix.rotateM(scratchModel, 0, rollDeg, 0f, 0f, 1f)
        if (scale != 1f) Matrix.scaleM(scratchModel, 0, scale, scale, scale)

        // Compute hierarchical node matrices in topological order (parents precede children)
        for (i in nodes.indices) {
            val node = nodes[i]
            val parentM = if (node.parentIdx >= 0) worldNodeMats[node.parentIdx] else scratchModel
            if (nodeAnimProvider != null) {
                Matrix.setIdentityM(animMatrix, 0)
                nodeAnimProvider(node.name, animMatrix)
                Matrix.multiplyMM(tempMatrix, 0, node.baseMatrix, 0, animMatrix, 0)
                Matrix.multiplyMM(worldNodeMats[i], 0, parentM, 0, tempMatrix, 0)
            } else {
                Matrix.multiplyMM(worldNodeMats[i], 0, parentM, 0, node.baseMatrix, 0)
            }
            if (wheelWorldYOffsetProvider != null && node.name.startsWith("Wheel_")) {
                worldNodeMats[i][13] += wheelWorldYOffsetProvider(node.name)
            }
        }

        // First pass: all opaque primitives across nodes
        for (i in nodes.indices) {
            val node = nodes[i]
            if (!node.hasMesh || node.opaquePrimitives.isEmpty()) continue
            if (hideNodeName != null && node.name == hideNodeName) continue
            val nm = worldNodeMats[i]
            for (p in node.opaquePrimitives) {
                p.draw(
                    shader, nm, vpMatrix, scratchMvp, nightFactor,
                    lightsOn, braking, blinkActive, liveryTint, sirenRedOn, sirenBlueOn,
                    glassAlphaOverride = glassAlphaOverride,
                    interiorLightBoost = interiorLightBoost,
                    interiorRedOverride = interiorRedOverride
                )
            }
        }
        // Second pass: all alpha-blended glass/lenses
        for (i in nodes.indices) {
            val node = nodes[i]
            if (!node.hasMesh || node.blendPrimitives.isEmpty()) continue
            if (hideNodeName != null && node.name == hideNodeName) continue
            val nm = worldNodeMats[i]
            for (p in node.blendPrimitives) {
                p.draw(
                    shader, nm, vpMatrix, scratchMvp, nightFactor,
                    lightsOn, braking, blinkActive, liveryTint, sirenRedOn, sirenBlueOn,
                    glassAlphaOverride = glassAlphaOverride,
                    interiorLightBoost = interiorLightBoost,
                    interiorRedOverride = interiorRedOverride
                )
            }
        }
        // Restore default world PBR state cleanly after GLB model finishes
        GLES20.glUniform1f(shader.uMatRoughness, 0.56f)
        GLES20.glUniform1f(shader.uMatMetallic, 0.0f)
    }

    companion object {
        private const val GLB_MAGIC = 0x46546C67 // 'glTF'
        private const val CHUNK_JSON = 0x4E4F534A // 'JSON'
        private const val CHUNK_BIN = 0x004E4942  // 'BIN\0'

        fun loadFromAssets(context: Context, assetPath: String): GlbModel? {
            return try {
                val bytes = context.assets.open(assetPath).use { it.readBytes() }
                parseGlb(bytes)
            } catch (e: Exception) {
                Log.e("GlbModel", "Failed to load GLB from $assetPath", e)
                null
            }
        }

        private fun linearToSrgb(c: Double): Float {
            return c.coerceIn(0.0, 1.0).pow(1.0 / 2.2).toFloat()
        }

        private fun quatToMatrix(out: FloatArray, qx: Float, qy: Float, qz: Float, qw: Float) {
            val xx = qx * qx; val yy = qy * qy; val zz = qz * qz
            val xy = qx * qy; val xz = qx * qz; val yz = qy * qz
            val wx = qw * qx; val wy = qw * qy; val wz = qw * qz

            out[0] = 1f - 2f * (yy + zz)
            out[1] = 2f * (xy + wz)
            out[2] = 2f * (xz - wy)
            out[3] = 0f

            out[4] = 2f * (xy - wz)
            out[5] = 1f - 2f * (xx + zz)
            out[6] = 2f * (yz + wx)
            out[7] = 0f

            out[8] = 2f * (xz + wy)
            out[9] = 2f * (yz - wx)
            out[10] = 1f - 2f * (xx + yy)
            out[11] = 0f

            out[12] = 0f; out[13] = 0f; out[14] = 0f; out[15] = 1f
        }

        private fun parseGlb(bytes: ByteArray): GlbModel? {
            val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            if (bb.int != GLB_MAGIC) return null
            if (bb.int != 2) return null
            bb.int // total length

            var jsonObj: JSONObject? = null
            var binBytes: ByteArray? = null

            while (bb.remaining() >= 8) {
                val chunkLen = bb.int
                val chunkType = bb.int
                if (chunkLen < 0 || bb.remaining() < chunkLen) break
                val chunk = ByteArray(chunkLen)
                bb.get(chunk)
                when (chunkType) {
                    CHUNK_JSON -> jsonObj = JSONObject(String(chunk, Charsets.UTF_8))
                    CHUNK_BIN -> binBytes = chunk
                }
            }

            val root = jsonObj ?: return null
            val bin = binBytes ?: return null
            val bufferViews = root.optJSONArray("bufferViews") ?: JSONArray()
            val accessors = root.optJSONArray("accessors") ?: JSONArray()
            val images = root.optJSONArray("images") ?: JSONArray()
            val textures = root.optJSONArray("textures") ?: JSONArray()
            val materials = root.optJSONArray("materials") ?: JSONArray()
            val meshes = root.optJSONArray("meshes") ?: return null
            val nodesArr = root.optJSONArray("nodes") ?: return null

            // Upload ONLY baseColor textures referenced by materials (skips unused normal maps!)
            val usedTexIndices = HashSet<Int>()
            for (i in 0 until materials.length()) {
                val pbr = materials.getJSONObject(i).optJSONObject("pbrMetallicRoughness")
                val texObj = pbr?.optJSONObject("baseColorTexture")
                if (texObj != null) usedTexIndices += texObj.optInt("index", -1)
            }

            val glTexByIndex = IntArray(textures.length())
            for (i in usedTexIndices) {
                if (i !in 0 until textures.length()) continue
                val texObj = textures.getJSONObject(i)
                val imgIdx = texObj.optInt("source", -1)
                if (imgIdx in 0 until images.length()) {
                    val imgObj = images.getJSONObject(imgIdx)
                    val bvIdx = imgObj.optInt("bufferView", -1)
                    if (bvIdx in 0 until bufferViews.length()) {
                        val bv = bufferViews.getJSONObject(bvIdx)
                        val off = bv.optInt("byteOffset", 0)
                        val len = bv.getInt("byteLength")
                        val bmp = BitmapFactory.decodeByteArray(bin, off, len)
                        if (bmp != null) {
                            val ids = IntArray(1)
                            GLES20.glGenTextures(1, ids, 0)
                            val texId = ids[0]
                            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
                            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
                            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
                            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
                            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
                            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
                            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
                            bmp.recycle()
                            glTexByIndex[i] = texId
                        }
                    }
                }
            }

            // Parse materials
            val parsedMats = ArrayList<GlbMaterialInfo>(materials.length())
            for (i in 0 until materials.length()) {
                val m = materials.getJSONObject(i)
                val name = m.optString("name", "Mat_$i")
                val pbr = m.optJSONObject("pbrMetallicRoughness")
                val baseColor = pbr?.optJSONArray("baseColorFactor")
                val r = if (baseColor != null) linearToSrgb(baseColor.getDouble(0)) else 1f
                val g = if (baseColor != null) linearToSrgb(baseColor.getDouble(1)) else 1f
                val b = if (baseColor != null) linearToSrgb(baseColor.getDouble(2)) else 1f
                val rawA = if (baseColor != null) baseColor.getDouble(3).toFloat() else 1f
                val lowerMat = name.lowercase()
                val isGlassMat = lowerMat.contains("glass") || lowerMat.contains("window") || lowerMat.contains("windshield") || lowerMat.contains("windscreen")
                val isBlend = m.optString("alphaMode") == "BLEND" || rawA < 0.99f || isGlassMat
                val a = if (isGlassMat) rawA.coerceAtMost(0.32f) else rawA
                val doubleSided = m.optBoolean("doubleSided", false)
                val texObj = pbr?.optJSONObject("baseColorTexture")
                val texId = if (texObj != null) {
                    val idx = texObj.optInt("index", -1)
                    if (idx in glTexByIndex.indices) glTexByIndex[idx] else 0
                } else 0
                val emArr = m.optJSONArray("emissiveFactor")
                val hasEmissive = emArr != null || m.has("emissiveTexture")
                val emStrength = if (emArr != null) {
                    maxOf(
                        linearToSrgb(emArr.getDouble(0)),
                        linearToSrgb(emArr.getDouble(1)),
                        linearToSrgb(emArr.getDouble(2))
                    )
                } else 0f

                val lower = name.lowercase()
                val rawRough = (pbr?.optDouble("roughnessFactor", 0.52) ?: 0.52).toFloat().coerceIn(0.05f, 1.0f)
                val rawMetal = (pbr?.optDouble("metallicFactor", 0.0) ?: 0.0).toFloat().coerceIn(0.0f, 1.0f)
                val isChromeOrMetal = lower.contains("chrome") || lower.contains("rim") || lower.contains("alloy") ||
                    lower.contains("steel") || lower.contains("brass") || lower.contains("metal") ||
                    lower.contains("mirror") || lower.startsWith("grab") || lower.contains("rail")
                val isRubberOrTire = lower.contains("tire") || lower.contains("tyre") || lower.contains("rubber") ||
                    lower.contains("mud") || lower.contains("pedal") || lower.contains("wiper")
                val isLiveryMat = lower.startsWith("livery_") || lower == "roof_white" || lower == "white_gloss" ||
                    lower == "yellow" || lower == "paint" || lower.contains("body")
                val isInteriorMat = lower.startsWith("seat_") || lower == "headliner" || lower == "lining" ||
                    lower == "lining_dark" || lower == "floor" || lower == "wood" || lower == "wood_pole" ||
                    lower == "trim" || lower == "cream" || lower == "rail_brass" || lower.startsWith("grab")
                val isLampMat = lower == "lamp" || lower == "lens" || lower == "led" || lower.contains("head") ||
                    lower == "lamp_red" || lower.contains("tail") || lower == "lamp_amber" || lower.contains("blink")

                val effRough = when {
                    isGlassMat -> 0.06f
                    isChromeOrMetal -> 0.14f
                    isRubberOrTire -> 0.86f
                    isLampMat -> 0.12f
                    isLiveryMat -> rawRough.coerceIn(0.16f, 0.30f)
                    isInteriorMat -> rawRough.coerceAtLeast(0.76f)
                    else -> rawRough
                }
                val effMetal = when {
                    isGlassMat -> 0.28f
                    isChromeOrMetal -> maxOf(rawMetal, 0.92f)
                    isRubberOrTire -> 0.0f
                    isLiveryMat -> maxOf(rawMetal, 0.18f)
                    isInteriorMat -> 0.0f
                    else -> rawMetal
                }
                val aGlass = if (isGlassMat) rawA.coerceAtMost(0.36f) else rawA

                parsedMats += GlbMaterialInfo(
                    name = name,
                    baseR = r, baseG = g, baseB = b,
                    alpha = aGlass,
                    isBlend = isBlend,
                    doubleSided = doubleSided,
                    textureId = texId,
                    hasEmissive = hasEmissive,
                    emissiveStrength = emStrength.coerceAtLeast(if (m.has("emissiveTexture")) 0.8f else 0f),
                    isLamp = lower == "lamp" || lower == "lens",
                    isHeadlight = lower == "led" || lower.contains("head"),
                    isTailLight = lower == "lamp_red" || lower.contains("tail"),
                    isTurnAmber = lower == "lamp_amber" || lower.contains("blink") || lower.contains("indicator"),
                    isSirenRed = lower == "lightred" || lower == "red_on",
                    isSirenBlue = lower == "lightblue",
                    isCabinLight = lower == "light",
                    isScreenOrSign = lower == "screens" || lower == "signs" || lower.contains("dest"),
                    isLiveryBody = isLiveryMat && !lower.contains("body_dark"),
                    isGlass = isGlassMat,
                    isInteriorTrim = isInteriorMat,
                    roughness = effRough,
                    metallic = effMetal
                )
            }

            val binBB = ByteBuffer.wrap(bin).order(ByteOrder.LITTLE_ENDIAN)

            fun readFloatArray(accIdx: Int, comps: Int): FloatArray {
                val acc = accessors.getJSONObject(accIdx)
                val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
                val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
                val stride = bv.optInt("byteStride", comps * 4)
                val count = acc.getInt("count")
                val out = FloatArray(count * comps)
                for (k in 0 until count) {
                    val pos = baseOffset + k * stride
                    for (c in 0 until comps) {
                        out[k * comps + c] = binBB.getFloat(pos + c * 4)
                    }
                }
                return out
            }

            fun readShortIndices(accIdx: Int): ShortArray {
                val acc = accessors.getJSONObject(accIdx)
                val bv = bufferViews.getJSONObject(acc.getInt("bufferView"))
                val baseOffset = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
                val compType = acc.getInt("componentType")
                val count = acc.getInt("count")
                val out = ShortArray(count)
                for (k in 0 until count) {
                    out[k] = when (compType) {
                        5123 -> binBB.getShort(baseOffset + k * 2) // UNSIGNED_SHORT
                        5121 -> (binBB.get(baseOffset + k).toInt() and 0xFF).toShort() // UNSIGNED_BYTE
                        5125 -> binBB.getInt(baseOffset + k * 4).toShort() // UNSIGNED_INT
                        else -> 0
                    }
                }
                return out
            }

            // Build per-mesh primitive lists once
            val meshOpaque = Array(meshes.length()) { ArrayList<GlbPrimitive>() }
            val meshBlend = Array(meshes.length()) { ArrayList<GlbPrimitive>() }

            for (mi in 0 until meshes.length()) {
                val prims = meshes.getJSONObject(mi).optJSONArray("primitives") ?: continue
                for (pi in 0 until prims.length()) {
                    val p = prims.getJSONObject(pi)
                    val attrs = p.getJSONObject("attributes")
                    if (!attrs.has("POSITION") || !p.has("indices")) continue

                    val posArr = readFloatArray(attrs.getInt("POSITION"), 3)
                    val vCount = posArr.size / 3
                    val normArr = if (attrs.has("NORMAL")) readFloatArray(attrs.getInt("NORMAL"), 3) else FloatArray(vCount * 3) { i -> if (i % 3 == 1) 1f else 0f }
                    val uvArr = if (attrs.has("TEXCOORD_0")) readFloatArray(attrs.getInt("TEXCOORD_0"), 2) else FloatArray(vCount * 2)
                    val idxArr = readShortIndices(p.getInt("indices"))

                    val interleaved = FloatArray(vCount * MeshData.STRIDE_FLOATS)
                    for (v in 0 until vCount) {
                        val dst = v * MeshData.STRIDE_FLOATS
                        interleaved[dst] = posArr[v * 3]
                        interleaved[dst + 1] = posArr[v * 3 + 1]
                        interleaved[dst + 2] = posArr[v * 3 + 2]
                        interleaved[dst + 3] = normArr[v * 3]
                        interleaved[dst + 4] = normArr[v * 3 + 1]
                        interleaved[dst + 5] = normArr[v * 3 + 2]
                        interleaved[dst + 6] = uvArr[v * 2]
                        interleaved[dst + 7] = uvArr[v * 2 + 1]
                        interleaved[dst + 8] = 1f
                        interleaved[dst + 9] = 1f
                        interleaved[dst + 10] = 1f
                    }

                    val vBuf = ByteBuffer.allocateDirect(interleaved.size * 4)
                        .order(ByteOrder.nativeOrder())
                        .asFloatBuffer()
                    vBuf.put(interleaved)
                    vBuf.position(0)

                    val iBuf = ByteBuffer.allocateDirect(idxArr.size * 2)
                        .order(ByteOrder.nativeOrder())
                        .asShortBuffer()
                    iBuf.put(idxArr)
                    iBuf.position(0)

                    val matIdx = p.optInt("material", 0)
                    val mat = parsedMats.getOrElse(matIdx) {
                        GlbMaterialInfo("Default", 0.8f, 0.8f, 0.8f, 1f, false, false, 0, false, 0f, false)
                    }
                    val prim = GlbPrimitive(vBuf, iBuf, idxArr.size, mat)
                    if (mat.isBlend) meshBlend[mi] += prim else meshOpaque[mi] += prim
                }
            }

            // Build articulated hierarchical node graph in topological order (parents before children)
            val nodeCount = nodesArr.length()
            val parentRaw = IntArray(nodeCount) { -1 }
            for (ni in 0 until nodeCount) {
                val ch = nodesArr.getJSONObject(ni).optJSONArray("children") ?: continue
                for (ci in 0 until ch.length()) {
                    val childIdx = ch.getInt(ci)
                    if (childIdx in 0 until nodeCount) parentRaw[childIdx] = ni
                }
            }
            val orderedRaw = ArrayList<Int>(nodeCount)
            val visited = BooleanArray(nodeCount)
            fun dfsVisit(ni: Int) {
                if (visited[ni]) return
                visited[ni] = true
                orderedRaw += ni
                val ch = nodesArr.getJSONObject(ni).optJSONArray("children") ?: return
                for (ci in 0 until ch.length()) {
                    val childIdx = ch.getInt(ci)
                    if (childIdx in 0 until nodeCount) dfsVisit(childIdx)
                }
            }
            for (ni in 0 until nodeCount) if (parentRaw[ni] == -1) dfsVisit(ni)
            for (ni in 0 until nodeCount) if (!visited[ni]) dfsVisit(ni)

            val rawToOrdered = IntArray(nodeCount) { -1 }
            for (i in orderedRaw.indices) rawToOrdered[orderedRaw[i]] = i

            val builtNodes = ArrayList<GlbNode>(nodeCount)
            var swPos: FloatArray? = null
            for (ni in orderedRaw) {
                val n = nodesArr.getJSONObject(ni)
                val nodeName = n.optString("name", "Node_$ni")
                val meshIdx = n.optInt("mesh", -1)
                val hasMesh = meshIdx in 0 until meshes.length()
                val baseM = FloatArray(16)
                Matrix.setIdentityM(baseM, 0)

                val tr = n.optJSONArray("translation")
                if (tr != null && tr.length() >= 3) {
                    val tx = tr.getDouble(0).toFloat()
                    val ty = tr.getDouble(1).toFloat()
                    val tz = tr.getDouble(2).toFloat()
                    Matrix.translateM(baseM, 0, tx, ty, tz)
                    if (nodeName == "Steering_Wheel") {
                        swPos = floatArrayOf(tx, ty, tz)
                    }
                }

                val rot = n.optJSONArray("rotation")
                if (rot != null && rot.length() >= 4) {
                    val rotM = FloatArray(16)
                    quatToMatrix(
                        rotM,
                        rot.getDouble(0).toFloat(),
                        rot.getDouble(1).toFloat(),
                        rot.getDouble(2).toFloat(),
                        rot.getDouble(3).toFloat()
                    )
                    val tmp = FloatArray(16)
                    Matrix.multiplyMM(tmp, 0, baseM, 0, rotM, 0)
                    System.arraycopy(tmp, 0, baseM, 0, 16)
                }

                val sc = n.optJSONArray("scale")
                if (sc != null && sc.length() >= 3) {
                    Matrix.scaleM(
                        baseM, 0,
                        sc.getDouble(0).toFloat(),
                        sc.getDouble(1).toFloat(),
                        sc.getDouble(2).toFloat()
                    )
                }

                val pRaw = parentRaw[ni]
                builtNodes += GlbNode(
                    name = nodeName,
                    parentIdx = if (pRaw >= 0) rawToOrdered[pRaw] else -1,
                    hasMesh = hasMesh,
                    opaquePrimitives = if (hasMesh) meshOpaque[meshIdx] else emptyList(),
                    blendPrimitives = if (hasMesh) meshBlend[meshIdx] else emptyList(),
                    baseMatrix = baseM
                )
            }

            return GlbModel(builtNodes, glTexByIndex, swPos)
        }
    }
}
