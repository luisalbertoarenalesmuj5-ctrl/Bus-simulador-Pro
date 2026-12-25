package com.example.engine.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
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

    fun createAll() {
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
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return id
    }

    private fun makeAsphalt(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(48, 52, 58))
        val p = Paint()
        val rng = Random(42)
        for (i in 0 until 2800) {
            val v = rng.nextInt(36, 70)
            p.color = Color.rgb(v, v + 2, v + 5)
            val x = rng.nextInt(size).toFloat()
            val y = rng.nextInt(size).toFloat()
            c.drawRect(x, y, x + 2f, y + 2f, p)
        }
        // Subtle tire tracks
        p.color = Color.argb(40, 20, 22, 26)
        c.drawRect(44f, 0f, 84f, size.toFloat(), p)
        c.drawRect(172f, 0f, 212f, size.toFloat(), p)
        // White edge lines
        p.color = Color.rgb(225, 232, 240)
        c.drawRect(8f, 0f, 15f, size.toFloat(), p)
        c.drawRect(size - 15f, 0f, size - 8f, size.toFloat(), p)
        // Yellow center dashed line
        p.color = Color.rgb(245, 180, 48)
        c.drawRect(size / 2f - 4f, 18f, size / 2f + 4f, 118f, p)
        c.drawRect(size / 2f - 4f, 146f, size / 2f + 4f, 244f, p)
        return bmp
    }

    private fun makeCobble(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(92, 86, 80))
        val p = Paint()
        val rng = Random(7)
        val rows = 16
        val cols = 12
        val rh = size / rows.toFloat()
        val cw = size / cols.toFloat()
        for (r in 0 until rows) {
            val offset = if (r % 2 == 0) 0f else cw * 0.5f
            for (col in -1..cols) {
                val base = rng.nextInt(108, 146)
                p.color = Color.rgb(base + 8, base, base - 10)
                val x = col * cw + offset + 1.5f
                val y = r * rh + 1.5f
                c.drawRoundRect(x, y, x + cw - 3f, y + rh - 3f, 3f, 3f, p)
            }
        }
        return bmp
    }

    private fun makeGrass(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(74, 118, 62))
        val p = Paint()
        val rng = Random(99)
        for (i in 0 until 2600) {
            val g = rng.nextInt(96, 142)
            p.color = Color.rgb(rng.nextInt(58, 92), g, rng.nextInt(44, 70))
            val x = rng.nextInt(size).toFloat()
            val y = rng.nextInt(size).toFloat()
            c.drawRect(x, y, x + 4f, y + 4f, p)
        }
        return bmp
    }

    private fun makeWater(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(24, 108, 148))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(12)
        for (i in 0 until 90) {
            val x = rng.nextInt(size).toFloat()
            val y = rng.nextInt(size).toFloat()
            p.color = Color.argb(rng.nextInt(25, 70), 110, 210, 240)
            c.drawOval(x, y, x + rng.nextInt(18, 56), y + rng.nextInt(3, 8), p)
        }
        return bmp
    }

    private fun makeModernFacade(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(210, 218, 226))
        val p = Paint()
        val rows = 8
        val cols = 4
        val rw = size / cols.toFloat()
        val rh = size / rows.toFloat()
        for (r in 0 until rows) {
            for (col in 0 until cols) {
                val lit = (r * 7 + col * 13) % 5 == 0
                p.color = if (lit) Color.rgb(252, 226, 152) else Color.rgb(46, 84, 114)
                c.drawRect(col * rw + 6f, r * rh + 5f, (col + 1) * rw - 6f, (r + 1) * rh - 5f, p)
                p.color = Color.argb(50, 180, 230, 255)
                c.drawRect(col * rw + 8f, r * rh + 7f, col * rw + 20f, (r + 1) * rh - 9f, p)
            }
        }
        return bmp
    }

    private fun makeColonialFacade(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(245, 236, 218))
        val p = Paint()
        // Lower stucco band
        p.color = Color.rgb(176, 88, 62)
        c.drawRect(0f, size - 48f, size.toFloat(), size.toFloat(), p)
        // Windows with dark wooden shutters
        for (col in 0 until 2) {
            val wx = 44f + col * 116f
            p.color = Color.rgb(66, 46, 36)
            c.drawRect(wx - 10f, 88f, wx + 66f, 174f, p)
            p.color = Color.rgb(34, 56, 72)
            c.drawRect(wx, 96f, wx + 56f, 166f, p)
            p.color = Color.rgb(230, 218, 198)
            c.drawRect(wx + 26f, 96f, wx + 30f, 166f, p)
            c.drawRect(wx, 129f, wx + 56f, 133f, p)
        }
        return bmp
    }

    private fun makeInteriorFloor(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        val tile = 32f
        for (y in 0 until 4) {
            for (x in 0 until 4) {
                p.color = if ((x + y) % 2 == 0) Color.rgb(196, 178, 152) else Color.rgb(168, 148, 124)
                c.drawRect(x * tile, y * tile, (x + 1) * tile, (y + 1) * tile, p)
            }
        }
        return bmp
    }

    private fun makeShadowBlob(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = RadialGradient(
            size / 2f, size / 2f, size / 2f,
            intArrayOf(Color.argb(175, 0, 0, 0), Color.argb(90, 0, 0, 0), Color.argb(0, 0, 0, 0)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, size.toFloat(), size.toFloat(), p)
        return bmp
    }
}
