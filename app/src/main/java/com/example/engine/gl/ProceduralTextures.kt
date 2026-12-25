package com.example.engine.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.random.Random

class TextureAtlas {
    var asphaltId: Int = 0
    var cobbleId: Int = 0
    var grassId: Int = 0
    var waterId: Int = 0
    var modernFacadeId: Int = 0
    var colonialFacadeId: Int = 0
    var interiorFloorId: Int = 0
    var shadowBlobId: Int = 0

    private var maxAnisotropy: Float = 1f

    fun createAll() {
        val ext = GLES20.glGetString(GLES20.GL_EXTENSIONS) ?: ""
        if (ext.contains("GL_EXT_texture_filter_anisotropic")) {
            val arr = FloatArray(1)
            GLES20.glGetFloatv(GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT, arr, 0)
            maxAnisotropy = arr[0].coerceIn(1f, 8f)
        }
        asphaltId = upload(makeAsphalt(), repeat = true)
        cobbleId = upload(makeCobble(), repeat = true)
        grassId = upload(makeGrass(), repeat = true)
        waterId = upload(makeWater(), repeat = true)
        modernFacadeId = upload(makeModernFacade(), repeat = true)
        colonialFacadeId = upload(makeColonialFacade(), repeat = true)
        interiorFloorId = upload(makeInteriorFloor(), repeat = true)
        shadowBlobId = upload(makeShadowBlob(), repeat = false)
    }

    private fun upload(bmp: Bitmap, repeat: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_MIN_FILTER,
            GLES20.GL_LINEAR_MIPMAP_LINEAR
        )
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_MAG_FILTER,
            GLES20.GL_LINEAR
        )
        if (maxAnisotropy > 1f) {
            GLES20.glTexParameterf(GLES20.GL_TEXTURE_2D, GL_TEXTURE_MAX_ANISOTROPY_EXT, maxAnisotropy)
        }
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return id
    }

    private fun makeAsphalt(): Bitmap {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(44, 47, 53))
        val p = Paint()
        val rng = Random(42)

        // Fine stone aggregate grain
        for (i in 0 until 14000) {
            val v = rng.nextInt(30, 74)
            val tint = rng.nextInt(-3, 5)
            p.color = Color.rgb((v + tint).coerceIn(0, 255), (v + 2).coerceIn(0, 255), (v + 5).coerceIn(0, 255))
            val x = rng.nextInt(size).toFloat()
            val y = rng.nextInt(size).toFloat()
            val w = if (i % 5 == 0) 3f else 2f
            c.drawRect(x, y, x + w, y + w, p)
        }

        // Subtle longitudinal tar seal seams and weathered cracks
        p.color = Color.argb(65, 22, 24, 28)
        c.drawRect(size * 0.495f, 0f, size * 0.505f, size.toFloat(), p)
        p.strokeWidth = 2f
        p.style = Paint.Style.STROKE
        for (k in 0 until 10) {
            var cx = rng.nextFloat() * size
            var cy = rng.nextFloat() * size
            for (seg in 0 until 8) {
                val nx = cx + rng.nextFloat() * 16f - 8f
                val ny = cy + rng.nextFloat() * 20f
                c.drawLine(cx, cy, nx, ny, p)
                cx = nx; cy = ny
            }
        }
        p.style = Paint.Style.FILL

        // Polished dark rubber tire lanes
        p.color = Color.argb(58, 16, 18, 22)
        c.drawRect(78f, 0f, 152f, size.toFloat(), p)
        c.drawRect(172f, 0f, 214f, size.toFloat(), p)
        c.drawRect(298f, 0f, 340f, size.toFloat(), p)
        c.drawRect(360f, 0f, 434f, size.toFloat(), p)

        // Reflective crisp shoulder lines with slight wear
        p.color = Color.rgb(228, 234, 242)
        c.drawRect(16f, 0f, 28f, size.toFloat(), p)
        c.drawRect(size - 28f, 0f, size - 16f, size.toFloat(), p)
        // Amber center dashed highway stripe
        p.color = Color.rgb(248, 184, 42)
        c.drawRect(size / 2f - 7f, 28f, size / 2f + 7f, 226f, p)
        c.drawRect(size / 2f - 7f, 290f, size / 2f + 7f, 488f, p)
        // Subtle paint wear specks
        p.color = Color.argb(55, 44, 47, 53)
        for (i in 0 until 240) {
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            c.drawRect(x, y, x + 3f, y + 3f, p)
        }
        return bmp
    }

    private fun makeCobble(): Bitmap {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(66, 62, 58))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(7)
        val rows = 20
        val cols = 14
        val rh = size / rows.toFloat()
        val cw = size / cols.toFloat()
        for (r in 0 until rows) {
            val offset = if (r % 2 == 0) 0f else cw * 0.5f
            for (col in -1..cols) {
                val base = rng.nextInt(98, 152)
                val warm = rng.nextInt(-6, 12)
                val x = col * cw + offset + 2.5f
                val y = r * rh + 2.5f
                val rRect = x + cw - 5f
                val bRect = y + rh - 5f
                // Dark recessed bevel shadow
                p.color = Color.rgb((base * 0.62f).toInt(), (base * 0.58f).toInt(), (base * 0.54f).toInt())
                c.drawRoundRect(x, y + 1.5f, rRect, bRect + 1.5f, 5f, 5f, p)
                // Main volcanic stone crown
                p.color = Color.rgb((base + warm).coerceIn(0, 255), base.coerceIn(0, 255), (base - 10).coerceIn(0, 255))
                c.drawRoundRect(x, y, rRect, bRect, 5f, 5f, p)
                // Subtle specular highlight on stone top edge
                p.color = Color.argb(48, 255, 246, 230)
                c.drawRoundRect(x + 2f, y + 1.5f, rRect - 2f, y + rh * 0.36f, 4f, 4f, p)
            }
        }
        return bmp
    }

    private fun makeGrass(): Bitmap {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(68, 112, 54))
        val p = Paint()
        val rng = Random(99)
        // Broad terrain variation patches
        for (i in 0 until 90) {
            val dark = i % 2 == 0
            p.color = if (dark) Color.argb(38, 42, 74, 34) else Color.argb(34, 108, 148, 72)
            val rad = rng.nextInt(26, 72).toFloat()
            c.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rad, p)
        }
        // Fine grass blade clusters
        for (i in 0 until 11000) {
            val g = rng.nextInt(90, 148)
            p.color = Color.rgb(rng.nextInt(52, 92), g, rng.nextInt(38, 68))
            val x = rng.nextInt(size).toFloat()
            val y = rng.nextInt(size).toFloat()
            c.drawRect(x, y, x + 3f, y + 6f, p)
        }
        return bmp
    }

    private fun makeWater(): Bitmap {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(18, 92, 134))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(12)
        // Deep volcanic lake tonal swells
        for (i in 0 until 120) {
            val x = rng.nextInt(size).toFloat()
            val y = rng.nextInt(size).toFloat()
            p.color = Color.argb(rng.nextInt(28, 64), 12, 62, 102)
            c.drawOval(x, y, x + rng.nextInt(40, 110), y + rng.nextInt(14, 34), p)
        }
        // Sunlit ripple crests & subtle caustic glints
        for (i in 0 until 260) {
            val x = rng.nextInt(size).toFloat()
            val y = rng.nextInt(size).toFloat()
            p.color = Color.argb(rng.nextInt(22, 68), 140, 224, 248)
            c.drawOval(x, y, x + rng.nextInt(22, 76), y + rng.nextInt(4, 11), p)
        }
        return bmp
    }

    private fun makeModernFacade(): Bitmap {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(198, 208, 220))
        val p = Paint()
        val rows = 8
        val cols = 4
        val rw = size / cols.toFloat()
        val rh = size / rows.toFloat()
        // Horizontal architectural slab bands
        for (r in 0 until rows) {
            p.color = Color.rgb(172, 182, 194)
            c.drawRect(0f, r * rh, size.toFloat(), r * rh + 8f, p)
            for (col in 0 until cols) {
                val x0 = col * rw + 10f
                val y0 = r * rh + 12f
                val x1 = (col + 1) * rw - 10f
                val y1 = (r + 1) * rh - 8f
                val lit = (r * 7 + col * 13) % 5 == 0
                if (lit) {
                    p.shader = LinearGradient(x0, y0, x0, y1, Color.rgb(252, 228, 160), Color.rgb(208, 162, 92), Shader.TileMode.CLAMP)
                } else {
                    p.shader = LinearGradient(x0, y0, x0, y1, Color.rgb(86, 134, 174), Color.rgb(34, 62, 92), Shader.TileMode.CLAMP)
                }
                c.drawRect(x0, y0, x1, y1, p)
                p.shader = null
                // Diagonal sky reflection highlight streak
                p.color = Color.argb(if (lit) 38 else 64, 210, 238, 255)
                c.drawRect(x0 + 4f, y0 + 2f, x0 + 28f, y1 - 4f, p)
                // Dark window mullion dividers
                p.color = Color.rgb(42, 48, 56)
                c.drawRect((x0 + x1) * 0.5f - 2f, y0, (x0 + x1) * 0.5f + 2f, y1, p)
            }
        }
        return bmp
    }

    private fun makeColonialFacade(): Bitmap {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(246, 236, 218))
        val p = Paint()
        val rng = Random(33)
        // Subtle weathered lime stucco brush speckles
        for (i in 0 until 4500) {
            val d = rng.nextInt(-14, 10)
            p.color = Color.argb(38, (238 + d).coerceIn(0, 255), (224 + d).coerceIn(0, 255), (200 + d).coerceIn(0, 255))
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            c.drawRect(x, y, x + 6f, y + 6f, p)
        }
        // Lower terracotta stucco zócalo band + top stone trim
        p.color = Color.rgb(168, 82, 56)
        c.drawRect(0f, size - 98f, size.toFloat(), size.toFloat(), p)
        p.color = Color.rgb(218, 204, 182)
        c.drawRect(0f, size - 108f, size.toFloat(), size - 96f, p)
        // Windows with sculpted wooden shutters & wrought-iron bars
        for (col in 0 until 2) {
            val wx = 88f + col * 232f
            // Stone surround recess shadow
            p.color = Color.rgb(198, 184, 164)
            c.drawRect(wx - 28f, 164f, wx + 140f, 356f, p)
            // Wooden shutter frame
            p.color = Color.rgb(72, 48, 34)
            c.drawRect(wx - 18f, 174f, wx + 130f, 346f, p)
            // Glass pane gradient
            p.shader = LinearGradient(wx, 188f, wx, 330f, Color.rgb(46, 72, 92), Color.rgb(22, 34, 48), Shader.TileMode.CLAMP)
            c.drawRect(wx, 188f, wx + 112f, 330f, p)
            p.shader = null
            // Cream colonial window muntins
            p.color = Color.rgb(228, 216, 194)
            c.drawRect(wx + 53f, 188f, wx + 59f, 330f, p)
            c.drawRect(wx, 256f, wx + 112f, 262f, p)
            // Wrought-iron security grille bars
            p.color = Color.rgb(30, 32, 36)
            for (b in 0..3) {
                val bx = wx + 14f + b * 28f
                c.drawRect(bx, 188f, bx + 4f, 330f, p)
            }
        }
        return bmp
    }

    private fun makeInteriorFloor(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        val tile = 64f
        for (y in 0 until 4) {
            for (x in 0 until 4) {
                p.color = if ((x + y) % 2 == 0) Color.rgb(202, 184, 158) else Color.rgb(166, 146, 122)
                c.drawRect(x * tile, y * tile, (x + 1) * tile, (y + 1) * tile, p)
                p.color = Color.argb(40, 60, 48, 36)
                c.drawRect(x * tile, y * tile, (x + 1) * tile, y * tile + 2f, p)
                c.drawRect(x * tile, y * tile, x * tile + 2f, (y + 1) * tile, p)
            }
        }
        return bmp
    }

    private fun makeShadowBlob(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            size / 2f, size / 2f, size / 2f,
            intArrayOf(
                Color.argb(205, 4, 6, 10),
                Color.argb(128, 6, 8, 12),
                Color.argb(48, 8, 10, 14),
                Color.argb(0, 0, 0, 0)
            ),
            floatArrayOf(0f, 0.36f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        return bmp
    }

    companion object {
        private const val GL_TEXTURE_MAX_ANISOTROPY_EXT = 0x84FE
        private const val GL_MAX_TEXTURE_MAX_ANISOTROPY_EXT = 0x84FF
    }
}
