package com.example.engine.gl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Log
import com.example.data.model.findGtLivery
import kotlin.math.sin

/**
 * Custom Guatemalan "Camioneta Extraurbana / Chicken Bus" mod kit.
 * Supports 6 authentic Guatemalan bus companies:
 *  - Transportes Raymundo (user's 12 real cropped PNG assets)
 *  - Transportes Rebuli, Esmeralda, Rutas Orientales, Litegua, Xelajú Express (high-res procedural packs)
 * Renders authentic 3D chrome tuning parts fitted to vintage_bus.glb:
 *  rooftop parrilla rack + cargo, rear ladder, front/rear chrome bumpers & GT plates,
 *  mataburros bull-bar + 4 aux fog lamps, West Coast dual-view mirrors + LEDs,
 *  dual vertical chrome exhaust stacks, dual air horns, Alcoa wheel simulators,
 *  window rain eyebrows + guard bars, mudflaps, crown lights, and night under-glow.
 */
class GuatemalanBusMod {
    private data class TexPack(
        val sideLeftLower: Int = 0,
        val sideLeftHeader: Int = 0,
        val sideRightLower: Int = 0,
        val sideRightHeader: Int = 0,
        val rearPanel: Int = 0,
        val visor: Int = 0,
        val led: Int = 0,
        val plate: Int = 0,
        val bumper: Int = 0,
        val hoodArt: Int = 0,
        val blessing: Int = 0,
        val badge: Int = 0
    ) {
        fun deleteAll() {
            val ids = intArrayOf(
                sideLeftLower, sideLeftHeader, sideRightLower, sideRightHeader,
                rearPanel, visor, led, plate, bumper, hoodArt, blessing, badge
            ).filter { it != 0 }.toIntArray()
            if (ids.isNotEmpty()) GLES20.glDeleteTextures(ids.size, ids, 0)
        }
    }

    private var loaded = false
    private var quadMesh: MeshData? = null
    private var raymundoPack = TexPack()
    private var proceduralPack = TexPack()
    private var proceduralPackId = ""

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        quadMesh = MeshBuilder(128).apply {
            // Standard right-handed outward quad (+Z normal, u=0 left / u=1 right, v=0 top / v=1 bottom)
            quad(
                -0.5f, -0.5f, 0f, 0f, 1f,
                0.5f, -0.5f, 0f, 1f, 1f,
                0.5f, 0.5f, 0f, 1f, 0f,
                -0.5f, 0.5f, 0f, 0f, 0f,
                0f, 0f, 1f,
                1f, 1f, 1f
            )
        }.build()

        val base = "liveries/raymundo"
        raymundoPack = TexPack(
            sideLeftLower = loadAssetTex(context, "$base/side_left_lower.png"),
            sideLeftHeader = loadAssetTex(context, "$base/side_left_header.png"),
            sideRightLower = loadAssetTex(context, "$base/side_right_lower.png"),
            sideRightHeader = loadAssetTex(context, "$base/side_right_header.png"),
            rearPanel = loadAssetTex(context, "$base/rear_panel.png"),
            visor = loadAssetTex(context, "$base/muneca_visor.png"),
            led = loadAssetTex(context, "$base/guate_led.png"),
            plate = loadAssetTex(context, "$base/plate_gt.png"),
            bumper = loadAssetTex(context, "$base/bumper_front.png"),
            hoodArt = loadAssetTex(context, "$base/hood_art.png"),
            blessing = loadAssetTex(context, "$base/jesus_decal.png"),
            badge = loadAssetTex(context, "$base/badge_red.png")
        )
    }

    private fun uploadBitmapTex(bmp: Bitmap): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return id
    }

    private fun loadAssetTex(context: Context, assetPath: String): Int {
        return try {
            val bmp = context.assets.open(assetPath).use { BitmapFactory.decodeStream(it) } ?: return 0
            uploadBitmapTex(bmp)
        } catch (t: Throwable) {
            Log.w("GuatemalanBusMod", "Failed to load livery texture $assetPath: ${t.message}")
            0
        }
    }

    private fun activePack(presetId: String): TexPack {
        val preset = findGtLivery(presetId)
        if (preset.usesRealAssets) return raymundoPack
        if (proceduralPackId == preset.id) return proceduralPack

        proceduralPack.deleteAll()
        proceduralPack = TexPack(
            sideLeftLower = uploadBitmapTex(GuatemalanLiveryArt.makeSideLower(preset, showSlogan = true)),
            sideLeftHeader = uploadBitmapTex(GuatemalanLiveryArt.makeSideHeader(preset)),
            sideRightLower = uploadBitmapTex(GuatemalanLiveryArt.makeSideLower(preset, showSlogan = false)),
            sideRightHeader = uploadBitmapTex(GuatemalanLiveryArt.makeSideHeader(preset)),
            rearPanel = uploadBitmapTex(GuatemalanLiveryArt.makeRearPanel(preset)),
            visor = uploadBitmapTex(GuatemalanLiveryArt.makeVisor(preset)),
            led = uploadBitmapTex(GuatemalanLiveryArt.makeLed(preset)),
            plate = uploadBitmapTex(GuatemalanLiveryArt.makePlate(preset)),
            bumper = uploadBitmapTex(GuatemalanLiveryArt.makeBumper(preset)),
            hoodArt = uploadBitmapTex(GuatemalanLiveryArt.makeHoodArt(preset)),
            blessing = uploadBitmapTex(GuatemalanLiveryArt.makeJesusDecal(preset)),
            badge = uploadBitmapTex(GuatemalanLiveryArt.makeBadge(preset))
        )
        proceduralPackId = preset.id
        return proceduralPack
    }

    fun release() {
        raymundoPack.deleteAll()
        proceduralPack.deleteAll()
        raymundoPack = TexPack()
        proceduralPack = TexPack()
        proceduralPackId = ""
        quadMesh = null
        loaded = false
    }

    fun resetAfterContextLoss() {
        raymundoPack = TexPack()
        proceduralPack = TexPack()
        proceduralPackId = ""
        quadMesh = null
        loaded = false
    }

    fun draw(
        shader: WorldShaderProgram,
        unitBoxMesh: MeshData,
        vpMatrix: FloatArray,
        scratchModel: FloatArray,
        scratchMvp: FloatArray,
        x: Float,
        z: Float,
        yDeg: Float,
        pitchDeg: Float,
        rollDeg: Float,
        lightsOn: Boolean,
        isDark: Boolean,
        timeSec: Float,
        showNightCrown: Boolean = true,
        presetId: String = "raymundo",
        rackEnabled: Boolean = true,
        exhaustEnabled: Boolean = true,
        bullbarEnabled: Boolean = true,
        neonEnabled: Boolean = true,
        inCockpit: Boolean = false,
        yOffset: Float = 0f
    ) {
        val qm = quadMesh ?: return
        val preset = findGtLivery(presetId)
        val pack = activePack(preset.id)

        fun setupBusFrame(
            lx: Float, ly: Float, lz: Float,
            rxDeg: Float = 0f, ryDeg: Float = 0f, rzDeg: Float = 0f,
            sx: Float, sy: Float, sz: Float
        ) {
            Matrix.setIdentityM(scratchModel, 0)
            Matrix.translateM(scratchModel, 0, x, yOffset, z)
            Matrix.rotateM(scratchModel, 0, yDeg, 0f, 1f, 0f)
            Matrix.rotateM(scratchModel, 0, pitchDeg, 1f, 0f, 0f)
            Matrix.rotateM(scratchModel, 0, rollDeg, 0f, 0f, 1f)
            Matrix.translateM(scratchModel, 0, lx, ly, lz)
            if (ryDeg != 0f) Matrix.rotateM(scratchModel, 0, ryDeg, 0f, 1f, 0f)
            if (rxDeg != 0f) Matrix.rotateM(scratchModel, 0, rxDeg, 1f, 0f, 0f)
            if (rzDeg != 0f) Matrix.rotateM(scratchModel, 0, rzDeg, 0f, 0f, 1f)
            Matrix.scaleM(scratchModel, 0, sx, sy, sz)
            Matrix.multiplyMM(scratchMvp, 0, vpMatrix, 0, scratchModel, 0)
            GLES20.glUniformMatrix4fv(shader.uModel, 1, false, scratchModel, 0)
            GLES20.glUniformMatrix4fv(shader.uMvp, 1, false, scratchMvp, 0)
        }

        fun drawBox(
            lx: Float, ly: Float, lz: Float,
            sx: Float, sy: Float, sz: Float,
            r: Float, g: Float, b: Float,
            emissive: Float = 0f,
            alpha: Float = 1f,
            rxDeg: Float = 0f,
            ryDeg: Float = 0f
        ) {
            setupBusFrame(lx, ly, lz, rxDeg = rxDeg, ryDeg = ryDeg, sx = sx, sy = sy, sz = sz)
            // Material-aware PBR roughness & metallic for chrome trim, rubber mudflaps & mirror glass
            val isBrightChrome = r > 0.80f && g > 0.83f && b > 0.86f && emissive < 0.35f
            val isMirrorGlass = b > r + 0.14f && g > r + 0.08f && alpha >= 0.99f && emissive <= 0.25f
            val isMatteRubber = r < 0.15f && g < 0.15f && b < 0.16f && emissive < 0.05f
            val rough = when {
                isMirrorGlass -> 0.06f
                isBrightChrome -> 0.12f
                isMatteRubber -> 0.90f
                emissive >= 0.45f -> 0.12f
                else -> 0.40f
            }
            val metal = when {
                isMirrorGlass -> 0.94f
                isBrightChrome -> 0.96f
                else -> 0.0f
            }
            GLES20.glUniform3f(shader.uColorTint, r, g, b)
            GLES20.glUniform1f(shader.uAlpha, alpha)
            GLES20.glUniform1f(shader.uUseTex, 0f)
            GLES20.glUniform1f(shader.uEmissive, emissive)
            GLES20.glUniform1f(shader.uMatRoughness, rough)
            GLES20.glUniform1f(shader.uMatMetallic, metal)
            unitBoxMesh.draw(shader)
        }

        fun drawDecal(
            texId: Int,
            lx: Float, ly: Float, lz: Float,
            w: Float, h: Float,
            ryDeg: Float = 0f,
            rxDeg: Float = 0f,
            emissive: Float = 0.08f,
            alpha: Float = 1f
        ) {
            if (texId == 0) return
            setupBusFrame(lx, ly, lz, rxDeg = rxDeg, ryDeg = ryDeg, sx = w, sy = h, sz = 1f)
            GLES20.glUniform3f(shader.uColorTint, 1f, 1f, 1f)
            GLES20.glUniform1f(shader.uAlpha, alpha)
            GLES20.glUniform1f(shader.uUseTex, 1f)
            GLES20.glUniform1f(shader.uEmissive, emissive)
            GLES20.glUniform1f(shader.uMatRoughness, 0.22f)
            GLES20.glUniform1f(shader.uMatMetallic, 0.14f)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            qm.draw(shader)
        }

        val nightBoost = if (lightsOn || isDark) 0.30f else 0.08f
        val chrR = 0.87f; val chrG = 0.90f; val chrB = 0.94f

        // ------------------------------------------------------------------
        // 1. ACTIVE GUATEMALAN LIVERY DECALS (flush on vintage_bus.glb)
        // Body half-width = 1.21m, Front face = +4.47m, Rear face = -4.54m
        // ------------------------------------------------------------------
        if (!inCockpit) {
            drawDecal(pack.sideLeftLower, 1.238f, 1.38f, -0.25f, 7.35f, 0.90f, ryDeg = 90f, emissive = nightBoost * 0.62f)
            drawDecal(pack.sideLeftHeader, 1.218f, 2.66f, -0.25f, 7.20f, 0.34f, ryDeg = 90f, emissive = nightBoost * 0.62f)
            drawDecal(pack.sideRightLower, -1.238f, 1.38f, -0.58f, 6.70f, 0.90f, ryDeg = -90f, emissive = nightBoost * 0.62f)
            drawDecal(pack.sideRightHeader, -1.218f, 2.66f, -0.25f, 7.20f, 0.34f, ryDeg = -90f, emissive = nightBoost * 0.62f)
            drawDecal(pack.rearPanel, 0f, 1.72f, -4.565f, 2.24f, 1.98f, ryDeg = 180f, emissive = nightBoost * 0.56f)
            drawDecal(pack.hoodArt, 0f, 1.28f, 4.495f, 1.36f, 0.78f, ryDeg = 0f, emissive = nightBoost * 0.50f)
            drawDecal(pack.visor, 0f, 2.74f, 4.10f, 2.24f, 0.36f, ryDeg = 0f, rxDeg = -18f, emissive = nightBoost * 0.68f)

            // Glowing dot-matrix LED destination sign
            drawBox(0f, 2.98f, 3.92f, 1.44f, 0.34f, 0.14f, 0.08f, 0.09f, 0.11f)
            drawDecal(pack.led, 0f, 2.98f, 3.998f, 1.34f, 0.28f, ryDeg = 0f, emissive = if (lightsOn || isDark) 1.0f else 0.76f)

            // Front windshield blessing decal + rear side star-chevron badges
            drawDecal(pack.blessing, -0.64f, 2.38f, 4.24f, 0.68f, 0.17f, ryDeg = 0f, rxDeg = -10f, emissive = 0.28f)
            drawDecal(pack.badge, 1.244f, 1.02f, -3.55f, 0.85f, 0.22f, ryDeg = 90f, emissive = 0.22f)
            drawDecal(pack.badge, -1.244f, 1.02f, -3.55f, 0.85f, 0.22f, ryDeg = -90f, emissive = 0.22f)

            // Polished chrome hood emblem crest ("aguila cromada") & amber wheel-arch fender markers
            drawBox(0f, 1.72f, 4.50f, 0.06f, 0.10f, 0.22f, chrR, chrG, chrB, emissive = 0.16f)
            drawBox(0f, 1.76f, 4.52f, 0.26f, 0.04f, 0.08f, chrR, chrG, chrB, emissive = 0.18f)
            val fenderEm = if (lightsOn || isDark) 0.96f else 0.26f
            for (side in floatArrayOf(-1f, 1f)) {
                for (wz in floatArrayOf(2.45f, -1.95f)) {
                    drawBox(side * 1.25f, 0.96f, wz + 0.56f, 0.04f, 0.06f, 0.14f, 1.0f, 0.70f, 0.12f, emissive = fenderEm)
                    drawBox(side * 1.25f, 0.96f, wz - 0.56f, 0.04f, 0.06f, 0.14f, 1.0f, 0.70f, 0.12f, emissive = fenderEm)
                }
            }
            // Chrome passenger boarding side grab handle beside front stepwell
            drawBox(-1.26f, 1.48f, 2.98f, 0.04f, 0.84f, 0.04f, chrR, chrG, chrB, emissive = 0.14f)
            drawBox(-1.23f, 1.88f, 2.98f, 0.08f, 0.04f, 0.04f, chrR, chrG, chrB, emissive = 0.14f)
            drawBox(-1.23f, 1.08f, 2.98f, 0.08f, 0.04f, 0.04f, chrR, chrG, chrB, emissive = 0.14f)
        }

        // ------------------------------------------------------------------
        // 2. FRONT/REAR CHROME BUMPERS, GT PLATES, BULL-BAR & 4 AUX FOG LAMPS
        // ------------------------------------------------------------------
        drawBox(0f, 0.50f, 4.62f, 2.48f, 0.42f, 0.22f, chrR, chrG, chrB, emissive = 0.06f)
        drawBox(0f, 0.71f, 4.54f, 2.44f, 0.05f, 0.28f, 0.94f, 0.96f, 0.98f, emissive = 0.08f)
        if (!inCockpit) {
            drawDecal(pack.bumper, 0f, 0.50f, 4.742f, 2.38f, 0.34f, ryDeg = 0f, emissive = if (lightsOn || isDark) 0.42f else 0.14f)
        }

        drawBox(0f, 0.52f, 4.752f, 0.58f, 0.30f, 0.02f, 0.12f, 0.14f, 0.18f)
        if (!inCockpit) {
            drawDecal(pack.plate, 0f, 0.52f, 4.768f, 0.54f, 0.26f, ryDeg = 0f, emissive = if (lightsOn || isDark) 0.45f else 0.12f)
        }
        drawBox(0f, 0.56f, -4.64f, 2.44f, 0.36f, 0.20f, chrR, chrG, chrB, emissive = 0.05f)
        if (!inCockpit) {
            drawDecal(pack.bumper, 0f, 0.56f, -4.752f, 2.32f, 0.28f, ryDeg = 180f, emissive = if (lightsOn || isDark) 0.38f else 0.12f)
            drawDecal(pack.plate, 0f, 0.56f, -4.766f, 0.50f, 0.24f, ryDeg = 180f, emissive = if (lightsOn || isDark) 0.42f else 0.12f)
        }

        // Rear corner chevron reflectors & heavy chrome tow hooks
        for (sx in floatArrayOf(-1.02f, 1.02f)) {
            drawBox(sx, 0.56f, -4.755f, 0.24f, 0.10f, 0.02f, 1.0f, 0.12f, 0.12f, emissive = if (lightsOn || isDark) 0.85f else 0.28f)
            drawBox(sx * 0.62f, 0.38f, -4.72f, 0.07f, 0.12f, 0.14f, chrR, chrG, chrB, emissive = 0.08f)
        }

        // Front Chrome Bull-Bar ("mataburros") + 4 aux fog lamps + corner guide poles
        if (bullbarEnabled) {
            drawBox(-0.62f, 0.96f, 4.76f, 0.09f, 0.96f, 0.09f, chrR, chrG, chrB, emissive = 0.10f)
            drawBox(0.62f, 0.96f, 4.76f, 0.09f, 0.96f, 0.09f, chrR, chrG, chrB, emissive = 0.10f)
            drawBox(0f, 1.38f, 4.76f, 1.32f, 0.08f, 0.08f, chrR, chrG, chrB, emissive = 0.10f)
            drawBox(0f, 1.02f, 4.76f, 1.32f, 0.06f, 0.06f, chrR, chrG, chrB, emissive = 0.10f)

            // 4 Auxiliary Chrome Driving / Fog Lamps mounted on bull-bar crossbar
            val fogEm = if (lightsOn || isDark) 1.0f else 0.22f
            for ((i, fx) in floatArrayOf(-0.46f, -0.18f, 0.18f, 0.46f).withIndex()) {
                drawBox(fx, 1.12f, 4.82f, 0.18f, 0.14f, 0.12f, chrR, chrG, chrB, emissive = 0.10f)
                val isAmber = (i == 0 || i == 3)
                drawBox(
                    fx, 1.12f, 4.885f, 0.14f, 0.10f, 0.02f,
                    if (isAmber) 1.0f else 0.96f,
                    if (isAmber) 0.74f else 0.98f,
                    if (isAmber) 0.16f else 0.90f,
                    emissive = fogEm
                )
            }

            // Corner bumper guide poles ("palillos") with amber illuminated tips
            for (sx in floatArrayOf(-1.21f, 1.21f)) {
                drawBox(sx, 0.98f, 4.68f, 0.035f, 0.88f, 0.035f, chrR, chrG, chrB, emissive = 0.08f)
                drawBox(sx, 1.44f, 4.68f, 0.08f, 0.08f, 0.08f, 1.0f, 0.72f, 0.10f, emissive = if (lightsOn || isDark) 1.0f else 0.35f)
            }
        }

        // Rear rubber mudflaps ("loderas") with stainless steel weight plates & DOT reflective stripes
        for (sx in floatArrayOf(-1.03f, 1.03f)) {
            drawBox(sx, 0.28f, -2.55f, 0.56f, 0.44f, 0.04f, 0.08f, 0.08f, 0.10f)
            drawBox(sx, 0.13f, -2.578f, 0.52f, 0.11f, 0.02f, chrR, chrG, chrB, emissive = 0.10f)
            drawBox(sx, 0.08f, -2.584f, 0.50f, 0.04f, 0.015f, 0.94f, 0.14f, 0.14f, emissive = 0.25f)
        }

        // Polished Chrome Side Fuel Tank & Battery Box between axles
        drawBox(1.22f, 0.50f, 0.42f, 0.18f, 0.40f, 1.42f, chrR, chrG, chrB, emissive = 0.12f)
        drawBox(1.315f, 0.50f, 0.05f, 0.03f, 0.42f, 0.08f, 0.14f, 0.16f, 0.20f)
        drawBox(1.315f, 0.50f, 0.78f, 0.03f, 0.42f, 0.08f, 0.14f, 0.16f, 0.20f)
        drawBox(-1.22f, 0.50f, 0.15f, 0.16f, 0.36f, 0.96f, chrR, chrG, chrB, emissive = 0.10f)

        // ------------------------------------------------------------------
        // 3. WEST COAST DUAL-VIEW CHROME MIRRORS, WINDOW EYEBROWS & GUARD BARS
        // ------------------------------------------------------------------
        for (side in floatArrayOf(-1f, 1f)) {
            val mx = side * 1.52f
            // Heavy tubular C-brackets anchored to A-pillar
            drawBox(side * 1.36f, 2.48f, 3.60f, 0.34f, 0.04f, 0.04f, chrR, chrG, chrB, emissive = 0.10f)
            drawBox(side * 1.36f, 1.94f, 3.60f, 0.34f, 0.04f, 0.04f, chrR, chrG, chrB, emissive = 0.10f)
            drawBox(mx, 2.21f, 3.60f, 0.04f, 0.58f, 0.04f, chrR, chrG, chrB, emissive = 0.10f)
            // Main flat mirror housing + lower convex spot mirror
            drawBox(mx, 2.28f, 3.55f, 0.16f, 0.38f, 0.08f, chrR, chrG, chrB, emissive = 0.12f)
            drawBox(mx, 2.01f, 3.55f, 0.14f, 0.14f, 0.08f, chrR, chrG, chrB, emissive = 0.12f)
            // Reflective glass facing rear
            drawBox(mx, 2.28f, 3.505f, 0.13f, 0.34f, 0.01f, 0.34f, 0.48f, 0.58f, emissive = 0.22f)
            // Amber LED mirror-back marker dot facing forward
            drawBox(mx, 2.30f, 3.60f, 0.09f, 0.09f, 0.02f, 1.0f, 0.68f, 0.08f, emissive = if (lightsOn || isDark) 1.0f else 0.35f)

            // Window rain eyebrow chrome strip & subtle protective guard bar
            drawBox(side * 1.245f, 2.42f, -0.35f, 0.05f, 0.04f, 6.85f, chrR, chrG, chrB, emissive = 0.12f)
            drawBox(side * 1.24f, 1.98f, -0.35f, 0.03f, 0.03f, 6.75f, chrR, chrG, chrB, emissive = 0.08f)
        }

        // ------------------------------------------------------------------
        // 4. ALCOA-STYLE POLISHED CHROME WHEEL SIMULATORS (4 wheels)
        // ------------------------------------------------------------------
        for (wx in floatArrayOf(-1.14f, 1.14f)) {
            for (wz in floatArrayOf(2.45f, -1.95f)) {
                val sideOut = if (wx > 0f) 0.04f else -0.04f
                // Outer polished dish ring & center lug hubcap
                drawBox(wx + sideOut * 0.6f, 0.50f, wz, 0.05f, 0.44f, 0.44f, chrR, chrG, chrB, emissive = 0.10f)
                drawBox(wx + sideOut, 0.50f, wz, 0.06f, 0.20f, 0.20f, 0.96f, 0.97f, 0.99f, emissive = 0.14f)
            }
        }

        // ------------------------------------------------------------------
        // 5. CHROME ROOFTOP PARRILLA RACK, CARGO, LADDER & DUAL EXHAUST STACKS
        // ------------------------------------------------------------------
        val rackY = 3.24f
        val rackTopY = 3.54f
        val rackZ = -0.75f
        val rackLen = 6.2f
        val rackWid = 2.08f
        val halfRW = rackWid * 0.5f
        val halfRL = rackLen * 0.5f

        if (rackEnabled) {
            drawBox(-halfRW, rackY, rackZ, 0.06f, 0.06f, rackLen, chrR, chrG, chrB, emissive = 0.08f)
            drawBox(halfRW, rackY, rackZ, 0.06f, 0.06f, rackLen, chrR, chrG, chrB, emissive = 0.08f)
            drawBox(0f, rackY, rackZ + halfRL, rackWid, 0.06f, 0.06f, chrR, chrG, chrB, emissive = 0.08f)
            drawBox(0f, rackY, rackZ - halfRL, rackWid, 0.06f, 0.06f, chrR, chrG, chrB, emissive = 0.08f)

            drawBox(-halfRW, rackTopY, rackZ, 0.06f, 0.06f, rackLen, chrR, chrG, chrB, emissive = 0.10f)
            drawBox(halfRW, rackTopY, rackZ, 0.06f, 0.06f, rackLen, chrR, chrG, chrB, emissive = 0.10f)
            drawBox(0f, rackTopY, rackZ + halfRL, rackWid, 0.06f, 0.06f, chrR, chrG, chrB, emissive = 0.10f)
            drawBox(0f, rackTopY, rackZ - halfRL, rackWid, 0.06f, 0.06f, chrR, chrG, chrB, emissive = 0.10f)

            for (i in 0..5) {
                val sz = rackZ - halfRL + i * (rackLen / 5f)
                drawBox(-halfRW, 3.30f, sz, 0.055f, 0.52f, 0.055f, chrR, chrG, chrB, emissive = 0.06f)
                drawBox(halfRW, 3.30f, sz, 0.055f, 0.52f, 0.055f, chrR, chrG, chrB, emissive = 0.06f)
                drawBox(0f, rackY - 0.02f, sz, rackWid, 0.04f, 0.06f, 0.72f, 0.76f, 0.80f)
            }

            // Authentic Guatemalan market luggage / woven tarp cargo tucked inside rack
            drawBox(0.18f, 3.44f, -1.6f, 1.38f, 0.42f, 1.85f, 0.10f, 0.38f, 0.72f)
            drawBox(-0.28f, 3.42f, 0.45f, 1.15f, 0.38f, 1.40f, 0.78f, 0.14f, 0.18f)
            drawBox(0.45f, 3.40f, 0.95f, 0.68f, 0.34f, 0.75f, 0.92f, 0.68f, 0.14f)
            drawBox(0.18f, 3.66f, -1.6f, 1.42f, 0.03f, 0.05f, 0.88f, 0.84f, 0.70f)
            drawBox(0f, 3.62f, 0.45f, 1.72f, 0.03f, 0.05f, 0.88f, 0.84f, 0.70f)

            // Rear Chrome Ladder (on right rear side -X)
            val ladX = -0.84f
            val ladZ = -4.64f
            drawBox(ladX - 0.18f, 2.08f, ladZ, 0.05f, 2.86f, 0.05f, chrR, chrG, chrB, emissive = 0.08f)
            drawBox(ladX + 0.18f, 2.08f, ladZ, 0.05f, 2.86f, 0.05f, chrR, chrG, chrB, emissive = 0.08f)
            for (r in 0..6) {
                drawBox(ladX, 0.86f + r * 0.40f, ladZ, 0.38f, 0.04f, 0.04f, chrR, chrG, chrB, emissive = 0.08f)
            }
        }

        // Rear Aerodynamic Roof Spoiler ("cola de pato") with subtle glowing tail brake strip
        drawBox(0f, 3.24f, -4.46f, 2.18f, 0.08f, 0.38f, chrR, chrG, chrB, emissive = 0.12f, rxDeg = 14f)
        drawBox(-0.98f, 3.16f, -4.42f, 0.08f, 0.18f, 0.34f, preset.glowR, preset.glowG, preset.glowB, emissive = 0.15f)
        drawBox(0.98f, 3.16f, -4.42f, 0.08f, 0.18f, 0.34f, preset.glowR, preset.glowG, preset.glowB, emissive = 0.15f)
        drawBox(0f, 3.26f, -4.65f, 1.56f, 0.04f, 0.04f, 1.0f, 0.12f, 0.12f, emissive = if (lightsOn || isDark) 0.95f else 0.35f)

        // Twin Vertical Rear Chrome Exhaust Stacks ("doble escape cromado") with angled rain-flaps
        if (exhaustEnabled) {
            for (sx in floatArrayOf(-1.26f, 1.26f)) {
                drawBox(sx, 2.15f, -4.34f, 0.11f, 2.95f, 0.11f, chrR, chrG, chrB, emissive = 0.12f)
                drawBox(sx, 3.65f, -4.38f, 0.12f, 0.16f, 0.16f, 0.22f, 0.24f, 0.28f, rxDeg = -25f)
                drawBox(sx, 1.35f, -4.34f, 0.145f, 0.12f, 0.145f, 0.96f, 0.98f, 1.0f, emissive = 0.12f)
                drawBox(sx, 2.85f, -4.34f, 0.145f, 0.12f, 0.145f, 0.96f, 0.98f, 1.0f, emissive = 0.12f)
            }
        }

        // ------------------------------------------------------------------
        // 6. TRIPLE CHROME TRAIN AIR HORNS ("corneta triple cromada")
        // ------------------------------------------------------------------
        for ((idx, hx) in floatArrayOf(-0.74f, 0.0f, 0.74f).withIndex()) {
            val hLen = if (idx == 1) 0.98f else 0.78f
            val hZ = if (idx == 1) 3.16f else 3.06f
            drawBox(hx, 3.22f, hZ, 0.09f, 0.09f, hLen, chrR, chrG, chrB, emissive = 0.12f)
            drawBox(hx, 3.22f, hZ + hLen * 0.5f + 0.08f, 0.17f, 0.17f, 0.20f, chrR, chrG, chrB, emissive = 0.14f)
            drawBox(hx, 3.22f, hZ + hLen * 0.5f + 0.19f, 0.13f, 0.13f, 0.03f, 0.14f, 0.16f, 0.18f)
        }

        // ------------------------------------------------------------------
        // 7. FESTIVE CROWN LIGHTS ("gallinitas"), ROOF LED BAR & UNDER-CHASSIS NEON
        // ------------------------------------------------------------------
        if (showNightCrown && neonEnabled) {
            val bulbEmissive = if (lightsOn || isDark) 1.0f else 0.45f
            val bulbAlpha = if (lightsOn || isDark) 0.96f else 0.72f
            val pulse = 0.72f + 0.28f * sin(timeSec * 4.5f)
            val palette = arrayOf(
                floatArrayOf(preset.glowR, preset.glowG, preset.glowB),
                floatArrayOf(1.0f, 0.74f, 0.08f),
                floatArrayOf(0.10f, 0.92f, 0.86f),
                floatArrayOf(0.16f, 0.96f, 0.42f)
            )
            // Front roof high-power LED strobe/flood bar ("barra LED copete")
            drawBox(0f, 3.31f, 3.74f, 1.18f, 0.07f, 0.08f, 0.14f, 0.16f, 0.20f)
            drawBox(0f, 3.31f, 3.788f, 1.10f, 0.045f, 0.02f, 0.94f, 0.98f, 1.0f, emissive = if (lightsOn || isDark) 1.0f else 0.30f)

            for (i in 0..8) {
                val bx = -0.96f + i * 0.24f
                val col = palette[i % palette.size]
                val ph = if (i % 2 == 0) pulse else (1.44f - pulse).coerceIn(0.6f, 1f)
                drawBox(bx, 3.19f, 3.84f, 0.09f, 0.09f, 0.09f, col[0], col[1], col[2], emissive = bulbEmissive * ph, alpha = bulbAlpha)
            }
            if (rackEnabled) {
                for (i in 0..5) {
                    val bz = -3.3f + i * 1.12f
                    val col = if (i % 2 == 0) palette[1] else palette[0]
                    drawBox(-halfRW - 0.04f, rackTopY, bz, 0.07f, 0.07f, 0.09f, col[0], col[1], col[2], emissive = bulbEmissive, alpha = bulbAlpha)
                    drawBox(halfRW + 0.04f, rackTopY, bz, 0.07f, 0.07f, 0.09f, col[0], col[1], col[2], emissive = bulbEmissive, alpha = bulbAlpha)
                }
            }
            for (i in 0..6) {
                val bx = -0.90f + i * 0.30f
                val col = if (i % 2 == 0) palette[0] else palette[1]
                drawBox(bx, 2.94f, -4.58f, 0.10f, 0.09f, 0.06f, col[0], col[1], col[2], emissive = bulbEmissive, alpha = bulbAlpha)
            }

            // Iconic Guatemalan night under-chassis LED accent strips matching active livery
            if (lightsOn || isDark) {
                val neonPulse = 0.78f + 0.22f * sin(timeSec * 3.1f)
                drawBox(-1.14f, 0.26f, 0.25f, 0.06f, 0.04f, 3.4f, preset.glowR, preset.glowG, preset.glowB, emissive = neonPulse, alpha = 0.85f)
                drawBox(1.14f, 0.26f, 0.25f, 0.06f, 0.04f, 3.4f, preset.glowR, preset.glowG, preset.glowB, emissive = neonPulse, alpha = 0.85f)
                drawBox(0f, 0.16f, -4.56f, 1.65f, 0.04f, 0.08f, preset.glowR, preset.glowG, preset.glowB, emissive = neonPulse, alpha = 0.75f)
            }
        }
        // Restore default world PBR state cleanly after Raymundo mod finishes
        GLES20.glUniform1f(shader.uMatRoughness, 0.56f)
        GLES20.glUniform1f(shader.uMatMetallic, 0.0f)
    }
}
