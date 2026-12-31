package com.example.engine.gl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import com.example.data.model.findGtLivery
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates high-resolution realistic procedural cockpit textures for the Guatemalan extraurbano bus:
 *  - Analog instrument cluster faceplate with glass sheen & chrome bezels
 *  - Lacquered mahogany/walnut burl woodgrain texture
 *  - Matte charcoal stitched dash leather pad texture
 *  - Authentic Mayan/Guatemalan típico woven textile for the cenefa valance
 *  - Plush shaded burgundy velvet texture for pleated side curtains
 *  - Perforated round brushed-chrome speaker grille
 *  - CA-1 GPS navigation tablet, stereo LCD, fare-box LED, overhead blessing header & crest plaque
 */
class GuatemalanCockpitArt {
    private var loadedPresetId = ""
    private var quadMesh: MeshData? = null

    var clusterTex = 0; private set
    var gpsTex = 0; private set
    var radioTex = 0; private set
    var fareTex = 0; private set
    var headerTex = 0; private set
    var plaqueTex = 0; private set
    var woodTex = 0; private set
    var leatherTex = 0; private set
    var tipicoTex = 0; private set
    var velvetTex = 0; private set
    var speakerTex = 0; private set
    var diamondPlateTex = 0; private set
    var matTex = 0; private set
    var clipboardTex = 0; private set
    var ceilingDiffuserTex = 0; private set
    var quiltedLeatherTex = 0; private set
    var airVentTex = 0; private set

    // Real uploaded Transportes Raymundo interior/cockpit mod PNG textures
    var modHeaderJblTex = 0; private set
    var modWingConducidoTex = 0; private set
    var modWingTrTex = 0; private set
    var modClusterBezelTex = 0; private set
    var modSwitchPanelTex = 0; private set
    var modDashGuatemalaTex = 0; private set
    var modGloveboxRedTex = 0; private set
    var modWingBendigaTex = 0; private set
    var modWheelEmblemRTex = 0; private set
    var modShifterCapTex = 0; private set
    var modPlateRaymundoTex = 0; private set
    var modPedalPadTex = 0; private set
    var modSalonHeaderGtTex = 0; private set
    var modDiosTeBendigaTex = 0; private set
    var modSeatBenchRedTex = 0; private set
    var modPanelSwooshTex = 0; private set
    var modStuddedFloorTex = 0; private set
    var modTrimStripeTex = 0; private set
    var modCushionRedTex = 0; private set
    var modSpeakerPanelTex = 0; private set
    var modShifterBootTex = 0; private set
    var modPillarLeftTex = 0; private set
    var modLowerLeftTrimTex = 0; private set
    var modDoorRightTex = 0; private set
    var modControlPodTex = 0; private set
    var modDashVentBezelTex = 0; private set
    var modSeatBackSingleTex = 0; private set
    var modAisleDiamondTex = 0; private set
    var modSpeakerGrilleTex = 0; private set
    var modCeilingTex = 0; private set
    var modLedDomeTex = 0; private set
    var modBlackLeatherRimTex = 0; private set
    var hasRaymundoInteriorMod = false; private set

    private fun uploadAsset(context: Context?, assetPath: String, repeat: Boolean = false): Int {
        context ?: return 0
        return runCatching {
            context.assets.open(assetPath).use { stream ->
                val bmp = BitmapFactory.decodeStream(stream) ?: return 0
                upload(bmp, repeat = repeat)
            }
        }.getOrDefault(0)
    }

    private fun upload(bmp: Bitmap, repeat: Boolean = false): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return id
    }

    fun getQuad(): MeshData {
        val existing = quadMesh
        if (existing != null) return existing
        val created = MeshBuilder(64).apply {
            quad(
                -0.5f, -0.5f, 0f, 0f, 1f,
                0.5f, -0.5f, 0f, 1f, 1f,
                0.5f, 0.5f, 0f, 1f, 0f,
                -0.5f, 0.5f, 0f, 0f, 0f,
                0f, 0f, 1f,
                1f, 1f, 1f
            )
        }.build()
        quadMesh = created
        return created
    }

    fun ensureLoaded(presetId: String, context: Context? = null) {
        if (loadedPresetId == presetId && clusterTex != 0 && woodTex != 0) return
        deleteTextures()
        val preset = findGtLivery(presetId)
        val accent = runCatching { Color.parseColor(preset.accentHex) }.getOrDefault(Color.YELLOW)
        val stripe = runCatching { Color.parseColor(preset.stripeHex) }.getOrDefault(Color.CYAN)
        val led = runCatching { Color.parseColor(preset.ledColorHex) }.getOrDefault(Color.GREEN)

        clusterTex = upload(makeClusterBmp(stripe, led))
        gpsTex = upload(makeGpsBmp(preset.shortName.uppercase(), preset.ledText))
        radioTex = upload(makeRadioBmp(led))
        fareTex = upload(makeFareBmp(preset.plateText))
        headerTex = upload(makeHeaderBmp(preset.name.uppercase(), preset.rearText, accent, stripe))
        plaqueTex = upload(makePlaqueBmp(preset.monogram, preset.shortName.uppercase(), accent, stripe))
        woodTex = upload(makeWoodgrainBmp(), repeat = true)
        leatherTex = upload(makeDashLeatherBmp(stripe), repeat = true)
        tipicoTex = upload(makeTipicoFabricBmp(accent, stripe), repeat = true)
        velvetTex = upload(makeVelvetBmp(accent), repeat = false)
        speakerTex = upload(makeSpeakerGrilleBmp(), repeat = false)
        diamondPlateTex = upload(makeDiamondPlateBmp(), repeat = true)
        matTex = upload(makeFloorMatBmp(accent), repeat = false)
        clipboardTex = upload(makeClipboardBmp(preset.shortName.uppercase(), preset.plateText, stripe), repeat = false)
        ceilingDiffuserTex = upload(makeCeilingDiffuserBmp(), repeat = false)
        quiltedLeatherTex = upload(makeQuiltedLeatherBmp(accent), repeat = true)
        airVentTex = upload(makeAirVentBmp(), repeat = false)

        // Load real Transportes Raymundo interior/cockpit mod pack for Raymundo (or default GT mod)
        val base = "liveries/raymundo_interior"
        if (context != null) {
            modHeaderJblTex = uploadAsset(context, "$base/header_jbl.png")
            modWingConducidoTex = uploadAsset(context, "$base/wing_conducido.png")
            modWingTrTex = uploadAsset(context, "$base/wing_tr.png")
            modClusterBezelTex = uploadAsset(context, "$base/cluster_bezel.png")
            modSwitchPanelTex = uploadAsset(context, "$base/switch_panel.png")
            modDashGuatemalaTex = uploadAsset(context, "$base/dash_guatemala.png")
            modGloveboxRedTex = uploadAsset(context, "$base/glovebox_red.png")
            modWingBendigaTex = uploadAsset(context, "$base/wing_bendiga.png")
            modWheelEmblemRTex = uploadAsset(context, "$base/wheel_emblem_r.png")
            modShifterCapTex = uploadAsset(context, "$base/shifter_cap.png")
            modPlateRaymundoTex = uploadAsset(context, "$base/plate_raymundo.png")
            modPedalPadTex = uploadAsset(context, "$base/pedal_pad.png")
            modSalonHeaderGtTex = uploadAsset(context, "$base/salon_header_gt.png")
            modDiosTeBendigaTex = uploadAsset(context, "$base/dios_te_bendiga.png")
            modSeatBenchRedTex = uploadAsset(context, "$base/seat_bench_red.png")
            modPanelSwooshTex = uploadAsset(context, "$base/panel_swoosh.png")
            modStuddedFloorTex = uploadAsset(context, "$base/studded_floor.png", repeat = true)
            modTrimStripeTex = uploadAsset(context, "$base/trim_stripe.png")
            modCushionRedTex = uploadAsset(context, "$base/cushion_red.png")
            modSpeakerPanelTex = uploadAsset(context, "$base/speaker_panel.png")
            modShifterBootTex = uploadAsset(context, "$base/shifter_boot.png")
            modPillarLeftTex = uploadAsset(context, "$base/pillar_left.png")
            modLowerLeftTrimTex = uploadAsset(context, "$base/lower_left_trim.png")
            modDoorRightTex = uploadAsset(context, "$base/door_right.png")
            modControlPodTex = uploadAsset(context, "$base/control_pod.png")
            modDashVentBezelTex = uploadAsset(context, "$base/dash_vent_bezel.png")
            modSeatBackSingleTex = uploadAsset(context, "$base/seat_back_single.png")
            modAisleDiamondTex = uploadAsset(context, "$base/aisle_diamond.png", repeat = true)
            modSpeakerGrilleTex = uploadAsset(context, "$base/speaker_grille.png")
            modCeilingTex = upload(makeRaymundoCeilingBmp(), repeat = false)
            modLedDomeTex = upload(makeRaymundoLedDomeBmp(), repeat = false)
            modBlackLeatherRimTex = upload(makePebbledBlackLeatherBmp(), repeat = true)
            hasRaymundoInteriorMod = (modHeaderJblTex != 0 && modDashGuatemalaTex != 0)
        }
        loadedPresetId = presetId
    }

    fun release() {
        deleteTextures()
        quadMesh = null
        loadedPresetId = ""
    }

    fun resetAfterContextLoss() {
        clusterTex = 0; gpsTex = 0; radioTex = 0; fareTex = 0; headerTex = 0; plaqueTex = 0
        woodTex = 0; leatherTex = 0; tipicoTex = 0; velvetTex = 0; speakerTex = 0
        diamondPlateTex = 0; matTex = 0; clipboardTex = 0; ceilingDiffuserTex = 0
        quiltedLeatherTex = 0; airVentTex = 0
        modHeaderJblTex = 0; modWingConducidoTex = 0; modWingTrTex = 0; modClusterBezelTex = 0
        modSwitchPanelTex = 0; modDashGuatemalaTex = 0; modGloveboxRedTex = 0; modWingBendigaTex = 0
        modWheelEmblemRTex = 0; modShifterCapTex = 0; modPlateRaymundoTex = 0; modPedalPadTex = 0
        modSalonHeaderGtTex = 0; modDiosTeBendigaTex = 0; modSeatBenchRedTex = 0; modPanelSwooshTex = 0
        modStuddedFloorTex = 0; modTrimStripeTex = 0; modCushionRedTex = 0; modSpeakerPanelTex = 0
        modShifterBootTex = 0; modPillarLeftTex = 0; modLowerLeftTrimTex = 0; modDoorRightTex = 0
        modControlPodTex = 0; modDashVentBezelTex = 0; modSeatBackSingleTex = 0; modAisleDiamondTex = 0
        modSpeakerGrilleTex = 0; modCeilingTex = 0; modLedDomeTex = 0; modBlackLeatherRimTex = 0
        hasRaymundoInteriorMod = false
        quadMesh = null
        loadedPresetId = ""
    }

    private fun deleteTextures() {
        val ids = intArrayOf(
            clusterTex, gpsTex, radioTex, fareTex, headerTex, plaqueTex,
            woodTex, leatherTex, tipicoTex, velvetTex, speakerTex,
            diamondPlateTex, matTex, clipboardTex, ceilingDiffuserTex,
            quiltedLeatherTex, airVentTex,
            modHeaderJblTex, modWingConducidoTex, modWingTrTex, modClusterBezelTex,
            modSwitchPanelTex, modDashGuatemalaTex, modGloveboxRedTex, modWingBendigaTex,
            modWheelEmblemRTex, modShifterCapTex, modPlateRaymundoTex, modPedalPadTex,
            modSalonHeaderGtTex, modDiosTeBendigaTex, modSeatBenchRedTex, modPanelSwooshTex,
            modStuddedFloorTex, modTrimStripeTex, modCushionRedTex, modSpeakerPanelTex,
            modShifterBootTex, modPillarLeftTex, modLowerLeftTrimTex, modDoorRightTex,
            modControlPodTex, modDashVentBezelTex, modSeatBackSingleTex, modAisleDiamondTex,
            modSpeakerGrilleTex, modCeilingTex, modLedDomeTex, modBlackLeatherRimTex
        ).filter { it != 0 }.toIntArray()
        if (ids.isNotEmpty()) GLES20.glDeleteTextures(ids.size, ids, 0)
        clusterTex = 0; gpsTex = 0; radioTex = 0; fareTex = 0; headerTex = 0; plaqueTex = 0
        woodTex = 0; leatherTex = 0; tipicoTex = 0; velvetTex = 0; speakerTex = 0
        diamondPlateTex = 0; matTex = 0; clipboardTex = 0; ceilingDiffuserTex = 0
        quiltedLeatherTex = 0; airVentTex = 0
        modHeaderJblTex = 0; modWingConducidoTex = 0; modWingTrTex = 0; modClusterBezelTex = 0
        modSwitchPanelTex = 0; modDashGuatemalaTex = 0; modGloveboxRedTex = 0; modWingBendigaTex = 0
        modWheelEmblemRTex = 0; modShifterCapTex = 0; modPlateRaymundoTex = 0; modPedalPadTex = 0
        modSalonHeaderGtTex = 0; modDiosTeBendigaTex = 0; modSeatBenchRedTex = 0; modPanelSwooshTex = 0
        modStuddedFloorTex = 0; modTrimStripeTex = 0; modCushionRedTex = 0; modSpeakerPanelTex = 0
        modShifterBootTex = 0; modPillarLeftTex = 0; modLowerLeftTrimTex = 0; modDoorRightTex = 0
        modControlPodTex = 0; modDashVentBezelTex = 0; modSeatBackSingleTex = 0; modAisleDiamondTex = 0
        modSpeakerGrilleTex = 0; modCeilingTex = 0; modLedDomeTex = 0; modBlackLeatherRimTex = 0
        hasRaymundoInteriorMod = false
    }

    // ------------------------------------------------------------------
    // REALISTIC MATERIAL SURFACE TEXTURES
    // ------------------------------------------------------------------

    private fun makeWoodgrainBmp(): Bitmap {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#3B1C0E"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rnd = Random(1957)
        for (y in 0 until h step 2) {
            val base = sin(y * 0.09f) * 14f + sin(y * 0.27f) * 5f
            val tone = (0.72f + 0.28f * sin(y * 0.14f + base * 0.08f)).coerceIn(0.45f, 1.0f)
            val r = (124 * tone).toInt().coerceIn(30, 170)
            val g = (58 * tone).toInt().coerceIn(14, 90)
            val b = (24 * tone).toInt().coerceIn(8, 46)
            p.color = Color.rgb(r, g, b)
            p.strokeWidth = 2.6f
            val path = Path()
            path.moveTo(0f, y.toFloat())
            for (x in 0..w step 32) {
                val off = sin((x + y * 2.2f) * 0.025f) * 3.8f + (rnd.nextFloat() - 0.5f) * 1.4f
                path.lineTo(x.toFloat(), y + off)
            }
            p.style = Paint.Style.STROKE
            c.drawPath(path, p)
        }
        // Subtle glossy lacquer sheen band across center
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(Color.argb(42, 255, 224, 180), Color.argb(8, 0, 0, 0), Color.argb(65, 16, 6, 2)),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        return bmp
    }

    private fun makeDashLeatherBmp(stitchAccent: Int): Bitmap {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                Color.parseColor("#1B2028"),
                Color.parseColor("#12151B"),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        // Fine pebble grain texture
        val rnd = Random(404)
        val dot = Paint()
        for (i in 0 until 4800) {
            val x = rnd.nextFloat() * w
            val y = rnd.nextFloat() * h
            val bright = rnd.nextBoolean()
            dot.color = if (bright) Color.argb(18, 190, 200, 215) else Color.argb(26, 4, 6, 10)
            c.drawCircle(x, y, 1.1f + rnd.nextFloat() * 1.4f, dot)
        }
        // Twin subtle luxury French-stitch seam running along front lip
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(145, Color.red(stitchAccent), Color.green(stitchAccent), Color.blue(stitchAccent))
            strokeWidth = 2.5f
            strokeCap = Paint.Cap.ROUND
        }
        for (x in 8 until w step 18) {
            c.drawLine(x.toFloat(), 148f, (x + 10).toFloat(), 148f, st)
            c.drawLine(x.toFloat(), 160f, (x + 10).toFloat(), 160f, st)
        }
        return bmp
    }

    private fun makeTipicoFabricBmp(accent: Int, stripe: Int): Bitmap {
        val w = 512; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#4E0A16"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val palette = intArrayOf(
            Color.parseColor("#7F1D1D"),
            Color.parseColor("#F59E0B"),
            Color.parseColor("#0D9488"),
            Color.parseColor("#1D4ED8"),
            Color.parseColor("#FDE047"),
            accent,
            stripe
        )
        // Horizontal woven Guatemalan bands
        val bandY = floatArrayOf(0f, 34f, 52f, 88f, 152f, 186f, 208f, 232f, 256f)
        val bandCol = intArrayOf(
            Color.parseColor("#1E1B4B"),
            Color.parseColor("#F59E0B"),
            Color.parseColor("#991B1B"),
            Color.parseColor("#0F766E"),
            Color.parseColor("#991B1B"),
            Color.parseColor("#FACC15"),
            Color.parseColor("#1E3A8A"),
            Color.parseColor("#B91C1C")
        )
        for (i in bandCol.indices) {
            p.color = bandCol[i]
            c.drawRect(0f, bandY[i], w.toFloat(), bandY[i + 1], p)
        }
        // Iconic Mayan diamond motif row across central band
        val dPath = Path()
        for (cx in 32 until w step 64) {
            val cy = 120f
            dPath.reset()
            dPath.moveTo(cx.toFloat(), cy - 26f)
            dPath.lineTo(cx + 26f, cy)
            dPath.lineTo(cx.toFloat(), cy + 26f)
            dPath.lineTo(cx - 26f, cy)
            dPath.close()
            p.color = Color.parseColor("#FEF08A")
            c.drawPath(dPath, p)
            dPath.reset()
            dPath.moveTo(cx.toFloat(), cy - 14f)
            dPath.lineTo(cx + 14f, cy)
            dPath.lineTo(cx.toFloat(), cy + 14f)
            dPath.lineTo(cx - 14f, cy)
            dPath.close()
            p.color = palette[(cx / 64) % palette.size]
            c.drawPath(dPath, p)
            p.color = Color.WHITE
            c.drawCircle(cx.toFloat(), cy, 4.5f, p)
        }
        // Fine gold zig-zag trim line + vertical thread weave texture
        p.style = Paint.Style.STROKE; p.strokeWidth = 3.5f; p.color = Color.parseColor("#FDE68A")
        val zz = Path()
        zz.moveTo(0f, 70f)
        for (x in 16..w step 16) zz.lineTo(x.toFloat(), if ((x / 16) % 2 == 0) 70f else 56f)
        c.drawPath(zz, p)
        p.strokeWidth = 1.2f; p.color = Color.argb(30, 0, 0, 0)
        for (x in 0 until w step 4) c.drawLine(x.toFloat(), 0f, x.toFloat(), h.toFloat(), p)
        // Golden tassel fringe border along bottom hem
        p.style = Paint.Style.FILL; p.color = Color.parseColor("#F59E0B")
        c.drawRect(0f, h - 22f, w.toFloat(), h.toFloat(), p)
        p.color = Color.parseColor("#78350F")
        for (x in 0 until w step 10) c.drawRect(x.toFloat(), h - 18f, (x + 3).toFloat(), h.toFloat(), p)
        return bmp
    }

    private fun makeVelvetBmp(accent: Int): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val baseR = (Color.red(accent) * 0.42f + 56f).toInt().coerceIn(58, 128)
        val baseG = (Color.green(accent) * 0.14f + 8f).toInt().coerceIn(8, 36)
        val baseB = (Color.blue(accent) * 0.18f + 18f).toInt().coerceIn(16, 48)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(
            0f, 0f, w.toFloat(), 0f,
            intArrayOf(
                Color.rgb((baseR * 0.55f).toInt(), (baseG * 0.55f).toInt(), (baseB * 0.55f).toInt()),
                Color.rgb(baseR, baseG, baseB),
                Color.rgb((baseR * 0.65f).toInt(), (baseG * 0.65f).toInt(), (baseB * 0.65f).toInt()),
                Color.rgb(minOf(255, (baseR * 1.18f).toInt()), minOf(255, (baseG * 1.1f).toInt()), minOf(255, (baseB * 1.1f).toInt())),
                Color.rgb((baseR * 0.55f).toInt(), (baseG * 0.55f).toInt(), (baseB * 0.55f).toInt())
            ),
            null,
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        // Gold embroidered inner trim border & delicate corner fringe
        p.shader = null
        p.color = Color.parseColor("#EAB308")
        c.drawRect(w - 18f, 0f, w - 10f, h.toFloat(), p)
        c.drawRect(0f, h - 18f, w.toFloat(), h - 12f, p)
        p.color = Color.parseColor("#FEF08A")
        c.drawRect(w - 10f, 0f, w - 6f, h.toFloat(), p)
        return bmp
    }

    private fun makeSpeakerGrilleBmp(): Bitmap {
        val sz = 256
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val cx = sz * 0.5f; val cy = sz * 0.5f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Brushed chrome outer rim
        p.shader = RadialGradient(cx - 20f, cy - 20f, 128f, Color.parseColor("#E2E8F0"), Color.parseColor("#475569"), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, 122f, p)
        p.shader = null
        // Dark acoustic perforated cone
        p.color = Color.parseColor("#0F172A")
        c.drawCircle(cx, cy, 102f, p)
        p.color = Color.parseColor("#1E293B")
        for (ry in -88..88 step 14) {
            for (rx in -88..88 step 14) {
                if (rx * rx + ry * ry < 92 * 92) {
                    c.drawCircle(cx + rx, cy + ry, 3.6f, p)
                }
            }
        }
        // Metallic dust cap dome
        p.shader = RadialGradient(cx - 10f, cy - 10f, 34f, Color.parseColor("#94A3B8"), Color.parseColor("#0F172A"), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, 32f, p)
        return bmp
    }

    // ------------------------------------------------------------------
    // CRISP ANTI-ALIASED GAUGES, GPS, STEREO, FARE & BLESSING ART
    // ------------------------------------------------------------------

    private fun drawDialTicks(c: Canvas, cx: Float, cy: Float, r: Float, labels: List<String>, redFromIdx: Int, accentColor: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(cx, cy - r * 0.25f, r * 1.15f, Color.parseColor("#16202E"), Color.parseColor("#060A10"), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r, p)
        p.shader = null
        p.style = Paint.Style.STROKE
        p.strokeWidth = 5f
        p.color = Color.parseColor("#94A3B8")
        c.drawCircle(cx, cy, r, p)
        p.strokeWidth = 2.5f
        p.color = accentColor
        c.drawCircle(cx, cy, r * 0.88f, p)

        val n = labels.size
        val textP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = r * 0.19f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            color = Color.WHITE
        }
        p.style = Paint.Style.STROKE
        for (i in 0 until n) {
            val frac = i.toFloat() / (n - 1).coerceAtLeast(1)
            val deg = 135f + frac * 270f
            val rad = Math.toRadians(deg.toDouble())
            val isRed = redFromIdx in 0..i
            p.color = if (isRed) Color.parseColor("#EF4444") else Color.parseColor("#F1F5F9")
            p.strokeWidth = if (i % 2 == 0) 3.5f else 2f
            val rIn = r * 0.72f
            val rOut = r * 0.84f
            c.drawLine(
                cx + (cos(rad) * rIn).toFloat(), cy + (sin(rad) * rIn).toFloat(),
                cx + (cos(rad) * rOut).toFloat(), cy + (sin(rad) * rOut).toFloat(), p
            )
            if (labels[i].isNotEmpty()) {
                textP.color = if (isRed) Color.parseColor("#FCA5A5") else Color.WHITE
                val tr = r * 0.56f
                c.drawText(labels[i], cx + (cos(rad) * tr).toFloat(), cy + (sin(rad) * tr).toFloat() + textP.textSize * 0.34f, textP)
            }
        }
        // Subtle diagonal glass glare arc across top half
        p.style = Paint.Style.FILL
        p.shader = LinearGradient(cx - r, cy - r, cx, cy, Color.argb(38, 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r * 0.90f, p)
    }

    private fun makeClusterBmp(stripeColor: Int, ledColor: Int): Bitmap {
        val w = 1024; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Rich dark brushed walnut/charcoal cluster backing plate
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.parseColor("#0D121A"), Color.parseColor("#1C222D"), Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(RectF(4f, 4f, w - 4f, h - 4f), 26f, 26f, bg)
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 4.5f; color = Color.parseColor("#64748B")
        }
        c.drawRoundRect(RectF(6f, 6f, w - 6f, h - 6f), 24f, 24f, border)

        // Analog classic gauges arranged to match physical chrome bezels
        drawDialTicks(c, 224f, 128f, 96f, listOf("0", "20", "40", "60", "80", "100", "120"), 5, Color.parseColor("#38BDF8"))
        val lbl = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; textSize = 18f; color = Color.parseColor("#7DD3FC")
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText("KM/H", 224f, 188f, lbl)

        drawDialTicks(c, 496f, 128f, 96f, listOf("0", "5", "10", "15", "20", "25", "30"), 5, stripeColor)
        lbl.color = stripeColor
        c.drawText("RPM x100", 496f, 188f, lbl)

        drawDialTicks(c, 740f, 128f, 68f, listOf("0", "40", "80", "120", "150"), -1, Color.parseColor("#22C55E"))
        lbl.textSize = 14f; lbl.color = Color.parseColor("#4ADE80")
        c.drawText("AIR PSI", 740f, 174f, lbl)

        drawDialTicks(c, 902f, 128f, 68f, listOf("E", "", "1/2", "", "F"), -1, Color.parseColor("#FACC15"))
        lbl.color = ledColor
        c.drawText("DIÉSEL", 902f, 174f, lbl)
        return bmp
    }

    private fun makeGpsBmp(company: String, dest: String): Bitmap {
        val w = 512; val h = 288
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#0B1C26"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.parseColor("#133344"); p.strokeWidth = 2f
        for (x in 0..w step 48) c.drawLine(x.toFloat(), 0f, x.toFloat(), h.toFloat(), p)
        for (y in 0..h step 48) c.drawLine(0f, y.toFloat(), w.toFloat(), y.toFloat(), p)

        p.strokeWidth = 9f; p.color = Color.parseColor("#235066")
        c.drawLine(20f, 240f, 490f, 95f, p)
        c.drawLine(140f, 20f, 340f, 270f, p)

        val route = Path().apply { moveTo(256f, 250f); cubicTo(256f, 170f, 310f, 145f, 360f, 70f) }
        p.style = Paint.Style.STROKE; p.strokeWidth = 14f; p.color = Color.parseColor("#10B981"); p.strokeCap = Paint.Cap.ROUND
        c.drawPath(route, p)
        p.strokeWidth = 6f; p.color = Color.parseColor("#A7F3D0")
        c.drawPath(route, p)

        p.style = Paint.Style.FILL; p.color = Color.parseColor("#38BDF8")
        val arrow = Path().apply { moveTo(256f, 212f); lineTo(274f, 254f); lineTo(256f, 244f); lineTo(238f, 254f); close() }
        c.drawPath(arrow, p)

        p.color = Color.parseColor("#F59E0B"); c.drawCircle(360f, 70f, 15f, p)
        p.color = Color.WHITE; c.drawCircle(360f, 70f, 6f, p)

        p.color = Color.parseColor("#EB06121A"); c.drawRect(0f, 0f, w.toFloat(), 52f, p)
        val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#34D399"); textSize = 22f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText("GPS • $dest", 16f, 34f, txt)
        txt.textAlign = Paint.Align.RIGHT; txt.color = Color.parseColor("#FDE047"); txt.textSize = 18f
        c.drawText(company, w - 16f, 33f, txt)

        p.color = Color.parseColor("#0F172A")
        c.drawRoundRect(RectF(16f, 216f, 124f, 270f), 10f, 10f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 2.5f; p.color = Color.parseColor("#38BDF8")
        c.drawRoundRect(RectF(16f, 216f, 124f, 270f), 10f, 10f, p)
        p.style = Paint.Style.FILL
        txt.textAlign = Paint.Align.CENTER; txt.color = Color.WHITE; txt.textSize = 17f
        c.drawText("CA-1 GT", 70f, 249f, txt)
        return bmp
    }

    private fun makeRadioBmp(ledColor: Int): Bitmap {
        val w = 512; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.parseColor("#111827"), Color.parseColor("#090D14"), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 4f; color = Color.parseColor("#64748B")
        }
        c.drawRoundRect(RectF(4f, 4f, w - 4f, h - 4f), 12f, 12f, p)
        p.style = Paint.Style.FILL
        p.color = Color.parseColor("#334155"); c.drawCircle(52f, 64f, 26f, p); c.drawCircle(w - 52f, 64f, 26f, p)
        p.color = Color.parseColor("#CBD5E1"); c.drawCircle(52f, 64f, 16f, p); c.drawCircle(w - 52f, 64f, 16f, p)
        p.color = Color.parseColor("#0D1B1A")
        c.drawRoundRect(RectF(100f, 18f, w - 100f, 76f), 8f, 8f, p)
        val t = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ledColor; textAlign = Paint.Align.CENTER; textSize = 29f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        c.drawText("MARIMBA 98.5 FM", w * 0.5f, 56f, t)
        t.textSize = 17f; t.color = Color.parseColor("#FDE047")
        c.drawText("• STEREO GT PRO •", w * 0.5f, 108f, t)
        return bmp
    }

    private fun makeFareBmp(plateText: String): Bitmap {
        val w = 384; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#08110E"))
        val t = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4ADE80"); textAlign = Paint.Align.CENTER; textSize = 36f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        c.drawText("PASAJE Q5.00", w * 0.5f, 54f, t)
        t.color = Color.parseColor("#FDE047"); t.textSize = 22f
        c.drawText("¡GRACIAS! • $plateText", w * 0.5f, 100f, t)
        val b = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 5f; color = Color.parseColor("#334155") }
        c.drawRect(3f, 3f, w - 3f, h - 3f, b)
        return bmp
    }

    private fun makeHeaderBmp(name: String, blessing: String, accent: Int, stripe: Int): Bitmap {
        val w = 1024; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Rich dark mahogany/burgundy header plaque (natural, never garish!)
        val darkAccent = Color.rgb(
            (Color.red(accent) * 0.45f).toInt(),
            (Color.green(accent) * 0.45f).toInt(),
            (Color.blue(accent) * 0.45f).toInt()
        )
        val bg = Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), 0f, Color.parseColor("#111319"), darkAccent, Shader.TileMode.MIRROR)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        val p = Paint().apply { color = Color.parseColor("#EAB308") }
        c.drawRect(0f, 0f, w.toFloat(), 7f, p)
        c.drawRect(0f, h - 7f, w.toFloat(), h.toFloat(), p)
        val t = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; textSize = 42f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD_ITALIC)
            color = Color.parseColor("#FEFCE8")
        }
        if (t.measureText(blessing) > w - 120f) t.textSize = 42f * ((w - 120f) / t.measureText(blessing))
        c.drawText(blessing, w * 0.5f, 56f, t)
        t.textSize = 24f; t.color = stripe; t.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        c.drawText("★  $name  •  BUEN VIAJE  ★", w * 0.5f, 100f, t)
        return bmp
    }

    private fun makePlaqueBmp(monogram: String, name: String, accent: Int, stripe: Int): Bitmap {
        val w = 256; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#131720"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 5f; color = Color.parseColor("#CBD5E1") }
        c.drawRoundRect(RectF(6f, 6f, w - 6f, h - 6f), 14f, 14f, p)
        p.style = Paint.Style.FILL; p.color = accent
        c.drawCircle(58f, 64f, 34f, p)
        val t = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; textSize = 28f; color = Color.WHITE
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
        }
        c.drawText(monogram, 58f, 74f, t)
        t.textAlign = Paint.Align.LEFT; t.textSize = 24f; t.color = stripe
        c.drawText(name, 106f, 59f, t)
        t.textSize = 17f; t.color = Color.parseColor("#7DD3FC")
        c.drawText("GUATEMALA", 106f, 86f, t)
        return bmp
    }

    private fun makeDiamondPlateBmp(): Bitmap {
        val sz = 256
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#596270"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val hi = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B8C4D4") }
        val lo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2A313C") }
        val step = 32
        for (row in 0 until sz / step) {
            for (col in 0 until sz / step) {
                val cx = col * step + step * 0.5f
                val cy = row * step + step * 0.5f
                val angle = if ((row + col) % 2 == 0) 45f else -45f
                c.save()
                c.rotate(angle, cx, cy)
                c.drawRoundRect(RectF(cx - 8.5f, cy - 2.6f, cx + 8.5f, cy + 3.4f), 3f, 3f, lo)
                c.drawRoundRect(RectF(cx - 8.0f, cy - 3.2f, cx + 8.0f, cy + 2.4f), 3f, 3f, hi)
                c.restore()
            }
        }
        p.shader = LinearGradient(0f, 0f, sz.toFloat(), sz.toFloat(), Color.argb(30, 255, 255, 255), Color.argb(24, 0, 0, 0), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, sz.toFloat(), sz.toFloat(), p)
        return bmp
    }

    private fun makeFloorMatBmp(accent: Int): Bitmap {
        val w = 256; val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#13161B"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Heavy-duty horizontal traction ribs
        for (y in 20 until h - 20 step 14) {
            p.color = Color.parseColor("#232933")
            c.drawRect(18f, y.toFloat(), w - 18f, (y + 5).toFloat(), p)
            p.color = Color.parseColor("#0A0C10")
            c.drawRect(18f, (y + 5).toFloat(), w - 18f, (y + 8).toFloat(), p)
        }
        // Subtle stitched colored piping border
        p.style = Paint.Style.STROKE; p.strokeWidth = 6f; p.color = accent
        c.drawRoundRect(RectF(8f, 8f, w - 8f, h - 8f), 18f, 18f, p)
        p.style = Paint.Style.FILL; p.color = Color.parseColor("#2E3542")
        c.drawRoundRect(RectF(48f, 148f, w - 48f, 224f), 10f, 10f, p)
        return bmp
    }

    private fun makeClipboardBmp(company: String, plateText: String, stripe: Int): Bitmap {
        val w = 256; val h = 320
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Hardboard backing + metal clip
        c.drawColor(Color.parseColor("#4E2E18"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.parseColor("#94A3B8")
        c.drawRoundRect(RectF(72f, 8f, w - 72f, 38f), 8f, 8f, p)
        // Cream route control paper sheet
        p.color = Color.parseColor("#F5F0E1")
        c.drawRoundRect(RectF(18f, 30f, w - 18f, h - 18f), 4f, 4f, p)
        p.color = Color.parseColor("#1E3A8A")
        c.drawRect(18f, 30f, w - 18f, 64f, p)
        val t = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; textSize = 18f; color = Color.WHITE
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        c.drawText("CONTROL DE RUTA", w * 0.5f, 53f, t)
        t.textAlign = Paint.Align.LEFT; t.textSize = 14f; t.color = Color.parseColor("#1E293B")
        c.drawText("EMPRESA: $company", 28f, 88f, t)
        c.drawText("PLACA: $plateText", 28f, 110f, t)
        p.color = Color.parseColor("#CBD5E1"); p.strokeWidth = 2f
        val stops = listOf("SALIDA     06:00", "CHIMALT.   06:45", "ANTIGUA    07:20", "PANAJ.     09:10", "PASAJE     Q5.00")
        for ((i, s) in stops.withIndex()) {
            val yy = 144f + i * 30f
            c.drawLine(28f, yy + 6f, w - 28f, yy + 6f, p)
            t.color = if (i == 4) Color.parseColor("#B91C1C") else Color.parseColor("#334155")
            c.drawText(s, 30f, yy, t)
        }
        // Subtle blue dispatcher ink stamp
        p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = stripe
        c.drawCircle(w - 56f, h - 54f, 24f, p)
        t.textAlign = Paint.Align.CENTER; t.textSize = 10f; t.color = stripe
        c.drawText("GT OK", w - 56f, h - 50f, t)
        return bmp
    }

    private fun makeCeilingDiffuserBmp(): Bitmap {
        val w = 256; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#334155"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(
            0f, 10f, 0f, h - 10f,
            intArrayOf(Color.parseColor("#FEF3C7"), Color.parseColor("#FFFBEB"), Color.parseColor("#FDE68A")),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRoundRect(RectF(8f, 10f, w - 8f, h - 10f), 20f, 20f, p)
        p.shader = null; p.color = Color.argb(46, 180, 130, 50)
        for (x in 24 until w - 20 step 14) {
            c.drawLine(x.toFloat(), 14f, x.toFloat(), h - 14f, p)
        }
        p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.color = Color.parseColor("#CBD5E1")
        c.drawRoundRect(RectF(8f, 10f, w - 8f, h - 10f), 20f, 20f, p)
        return bmp
    }

    private fun makeQuiltedLeatherBmp(accent: Int): Bitmap {
        val sz = 256
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // Deep espresso/burgundy-tinted luxury coach upholstery base
        val baseR = (Color.red(accent) * 0.16f + 24f).toInt().coerceIn(22, 56)
        val baseG = (Color.green(accent) * 0.08f + 18f).toInt().coerceIn(16, 42)
        val baseB = (Color.blue(accent) * 0.10f + 22f).toInt().coerceIn(20, 48)
        c.drawColor(Color.rgb(baseR, baseG, baseB))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val cell = 64
        // Soft padded diamond pillow highlights
        for (ry in -cell until sz + cell step cell) {
            for (rx in -cell until sz + cell step cell) {
                val cx = rx + if (((ry / cell) and 1) == 0) 0 else cell / 2
                val path = Path().apply {
                    moveTo(cx.toFloat(), (ry - cell / 2).toFloat())
                    lineTo((cx + cell / 2).toFloat(), ry.toFloat())
                    lineTo(cx.toFloat(), (ry + cell / 2).toFloat())
                    lineTo((cx - cell / 2).toFloat(), ry.toFloat())
                    close()
                }
                p.style = Paint.Style.FILL
                p.shader = RadialGradient(
                    cx.toFloat(), ry - 6f, cell * 0.52f,
                    Color.rgb(minOf(255, baseR + 28), minOf(255, baseG + 24), minOf(255, baseB + 26)),
                    Color.rgb(maxOf(0, baseR - 14), maxOf(0, baseG - 12), maxOf(0, baseB - 12)),
                    Shader.TileMode.CLAMP
                )
                c.drawPath(path, p)
                p.shader = null
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2.0f
                p.color = Color.argb(120, 212, 175, 55)
                c.drawPath(path, p)
                // Recessed tufted button at diamond corner
                p.style = Paint.Style.FILL
                p.color = Color.rgb(maxOf(0, baseR - 20), maxOf(0, baseG - 16), maxOf(0, baseB - 16))
                c.drawCircle(cx.toFloat(), (ry - cell / 2).toFloat(), 4.2f, p)
                p.color = Color.argb(110, 234, 179, 8)
                c.drawCircle(cx.toFloat(), (ry - cell / 2).toFloat(), 1.8f, p)
            }
        }
        return bmp
    }

    private fun makeAirVentBmp(): Bitmap {
        val w = 256; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#111827"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE; p.strokeWidth = 6f; p.color = Color.parseColor("#94A3B8")
        c.drawRoundRect(RectF(6f, 6f, w - 6f, h - 6f), 14f, 14f, p)
        p.style = Paint.Style.FILL
        for (y in 24 until h - 20 step 14) {
            p.color = Color.parseColor("#030712")
            c.drawRect(20f, y.toFloat(), w - 20f, (y + 8).toFloat(), p)
            p.color = Color.parseColor("#334155")
            c.drawRect(20f, y.toFloat(), w - 20f, (y + 3).toFloat(), p)
        }
        return bmp
    }

    /** Glossy candy-red ceiling panel with vivid crimson curved flame swooshes (zero white/cream) */
    private fun makeRaymundoCeilingBmp(): Bitmap {
        val w = 512; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#9A0C12"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Glossy candy-red rib shading & transverse panel seams
        p.style = Paint.Style.FILL
        for (bay in 0 until 3) {
            val y0 = bay * (h / 3f)
            p.shader = LinearGradient(
                0f, y0, w.toFloat(), y0,
                intArrayOf(Color.parseColor("#7D080D"), Color.parseColor("#BA0F16"), Color.parseColor("#7D080D")),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawRect(0f, y0, w.toFloat(), y0 + h / 3f, p)
            p.shader = null
            // Vivid crimson curved twin flame swooshes flanking centerline
            val cy = y0 + h / 6f
            val path = Path().apply {
                moveTo(22f, cy - 36f)
                quadTo(w * 0.5f, cy - 72f, w - 22f, cy - 36f)
                quadTo(w * 0.5f, cy - 18f, 22f, cy - 36f)
                close()
            }
            p.style = Paint.Style.FILL
            p.color = Color.parseColor("#E61A22")
            c.drawPath(path, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 3.5f
            p.color = Color.parseColor("#1A1012")
            c.drawPath(path, p)
            val path2 = Path().apply {
                moveTo(46f, cy + 28f)
                quadTo(w * 0.5f, cy - 12f, w - 46f, cy + 28f)
                quadTo(w * 0.5f, cy + 44f, 46f, cy + 28f)
                close()
            }
            p.style = Paint.Style.FILL
            p.color = Color.parseColor("#B90F14")
            c.drawPath(path2, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 3.0f
            p.color = Color.parseColor("#1A1012")
            c.drawPath(path2, p)
            // Outer red border bands
            p.style = Paint.Style.FILL
            p.color = Color.parseColor("#C81116")
            c.drawRect(0f, y0, 18f, y0 + h / 3f, p)
            c.drawRect(w - 18f, y0, w.toFloat(), y0 + h / 3f, p)
            // Thin panel seam
            p.color = Color.parseColor("#7A6852")
            c.drawRect(0f, y0, w.toFloat(), y0 + 2.5f, p)
        }
        return bmp
    }

    /** Crisp circular recessed ruby-red LED ceiling dome lamp with dark brushed bezel */
    private fun makeRaymundoLedDomeBmp(): Bitmap {
        val sz = 192
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        val cx = sz / 2f; val cy = sz / 2f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Outer dark recess & dark chrome/red bezel ring
        p.color = Color.parseColor("#180A0C")
        c.drawCircle(cx, cy, sz * 0.48f, p)
        p.shader = LinearGradient(0f, 0f, sz.toFloat(), sz.toFloat(), Color.parseColor("#B91C1C"), Color.parseColor("#450A0A"), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, sz * 0.45f, p)
        p.shader = null
        // Warm glowing ruby-red interior LED core (zero white)
        p.shader = RadialGradient(cx, cy, sz * 0.37f, intArrayOf(Color.parseColor("#FF5A36"), Color.parseColor("#DC1820"), Color.parseColor("#7F1D1D")), floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, sz * 0.37f, p)
        p.shader = null
        return bmp
    }

    /** Pebbled dark black leather texture matching Sheet 2 steering wheel rim */
    private fun makePebbledBlackLeatherBmp(): Bitmap {
        val sz = 256
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#181C23"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rnd = Random(2026)
        for (i in 0 until 2400) {
            val px = rnd.nextFloat() * sz
            val py = rnd.nextFloat() * sz
            val v = rnd.nextInt(14, 58)
            p.color = Color.rgb(v, v + 3, v + 8)
            c.drawCircle(px, py, rnd.nextFloat() * 2.2f + 0.8f, p)
        }
        return bmp
    }
}
