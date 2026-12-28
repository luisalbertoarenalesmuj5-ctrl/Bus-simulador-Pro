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
            maxAnisotropy = arr[0].coerceIn(1f, 16f)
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

        // Fine stone aggregate grain with subtle warm granite mineral flecks
        for (i in 0 until 14000) {
            val v = rng.nextInt(30, 74)
            val tint = rng.nextInt(-3, 5)
            p.color = Color.rgb((v + tint).coerceIn(0, 255), (v + 2).coerceIn(0, 255), (v + 5).coerceIn(0, 255))
            val x = rng.nextInt(size).toFloat()
            val y = rng.nextInt(size).toFloat()
            val w = if (i % 5 == 0) 3f else 2f
            c.drawRect(x, y, x + w, y + w, p)
        }
        for (i in 0 until 900) {
            val gv = rng.nextInt(82, 118)
            p.color = Color.argb(95, gv + 8, gv + 4, gv - 4)
            val gx = rng.nextInt(size).toFloat()
            val gy = rng.nextInt(size).toFloat()
            c.drawRect(gx, gy, gx + 2f, gy + 2f, p)
        }

        // Subtle longitudinal tar seal seams, transverse expansion joints, and weathered cracks
        p.color = Color.argb(65, 22, 24, 28)
        c.drawRect(size * 0.495f, 0f, size * 0.505f, size.toFloat(), p)
        p.color = Color.argb(36, 18, 20, 24)
        c.drawRect(0f, size * 0.248f, size.toFloat(), size * 0.252f, p)
        c.drawRect(0f, size * 0.748f, size.toFloat(), size * 0.752f, p)
        p.color = Color.argb(65, 22, 24, 28)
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

        // Polished dark rubber tire lanes + subtle center oil sheen
        p.color = Color.argb(58, 16, 18, 22)
        c.drawRect(78f, 0f, 152f, size.toFloat(), p)
        c.drawRect(172f, 0f, 214f, size.toFloat(), p)
        c.drawRect(298f, 0f, 340f, size.toFloat(), p)
        c.drawRect(360f, 0f, 434f, size.toFloat(), p)
        p.color = Color.argb(26, 8, 10, 14)
        c.drawRect(148f, 0f, 174f, size.toFloat(), p)
        c.drawRect(338f, 0f, 364f, size.toFloat(), p)

        // Reflective crisp shoulder lines with realistic light tire-edge weathering
        p.color = Color.rgb(228, 234, 242)
        c.drawRect(16f, 0f, 28f, size.toFloat(), p)
        c.drawRect(size - 28f, 0f, size - 16f, size.toFloat(), p)
        p.color = Color.argb(52, 48, 52, 58)
        for (i in 0 until 24) {
            val wy = rng.nextInt(size).toFloat()
            c.drawRect(15f, wy, 29f, wy + rng.nextInt(4, 12).toFloat(), p)
            c.drawRect(size - 29f, wy, size - 15f, wy + rng.nextInt(4, 12).toFloat(), p)
        }
        // Amber center dashed highway stripe
        p.color = Color.rgb(248, 188, 40)
        c.drawRect(size / 2f - 7f, 24f, size / 2f + 7f, 226f, p)
        c.drawRect(size / 2f - 7f, 286f, size / 2f + 7f, 488f, p)
        // Reflective amber highway cat's-eye studs between dashes
        p.color = Color.rgb(255, 228, 128)
        c.drawRoundRect(size / 2f - 5f, 250f, size / 2f + 5f, 262f, 3f, 3f, p)
        c.drawRoundRect(size / 2f - 5f, 500f, size / 2f + 5f, 510f, 3f, 3f, p)
        // Subtle paint wear specks
        p.color = Color.argb(58, 44, 47, 53)
        for (i in 0 until 260) {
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
                val base = rng.nextInt(92, 158)
                val warm = rng.nextInt(-8, 18)
                val blueShift = rng.nextInt(-14, 4)
                val x = col * cw + offset + 2.5f
                val y = r * rh + 2.5f
                val rRect = x + cw - 5f
                val bRect = y + rh - 5f
                // Deep dark volcanic mortar bevel shadow
                p.color = Color.rgb((base * 0.52f).toInt(), (base * 0.49f).toInt(), (base * 0.46f).toInt())
                c.drawRoundRect(x, y + 2.0f, rRect, bRect + 2.0f, 6f, 6f, p)
                // Main Antigua volcanic basalt stone crown
                p.color = Color.rgb(
                    (base + warm).coerceIn(0, 255),
                    base.coerceIn(0, 255),
                    (base + blueShift).coerceIn(0, 255)
                )
                c.drawRoundRect(x, y, rRect, bRect, 6f, 6f, p)
                // Crisp sunlit stone top bevel highlight
                p.color = Color.argb(62, 255, 248, 232)
                c.drawRoundRect(x + 2.5f, y + 1.5f, rRect - 2.5f, y + rh * 0.34f, 4f, 4f, p)
                // Occasional delicate moss speck in colonial basalt mortar seams
                if (rng.nextInt(7) == 0) {
                    p.color = Color.argb(72, 74, 108, 52)
                    c.drawCircle(x + 1.5f, bRect + 1.2f, 2.2f, p)
                }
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
        // Fine grass blade clusters & subtle highland wildflower specks
        for (i in 0 until 13000) {
            val g = rng.nextInt(88, 156)
            p.color = Color.rgb(rng.nextInt(48, 92), g, rng.nextInt(34, 68))
            val x = rng.nextInt(size).toFloat()
            val y = rng.nextInt(size).toFloat()
            c.drawRect(x, y, x + 3f, y + 6f, p)
        }
        for (i in 0 until 95) {
            p.color = when (i % 3) {
                0 -> Color.argb(120, 246, 212, 92)
                1 -> Color.argb(110, 250, 248, 238)
                else -> Color.argb(105, 224, 108, 148)
            }
            c.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 2.2f + 1.0f, p)
        }
        // Subtle sunlit dew-tipped clover flecks for natural highland micro-depth
        for (i in 0 until 140) {
            p.color = Color.argb(70, 152, 204, 96)
            val cx = rng.nextFloat() * size
            val cy = rng.nextFloat() * size
            c.drawCircle(cx, cy, 1.8f, p)
        }
        return bmp
    }

    private fun makeWater(): Bitmap {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(14, 86, 132))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rng = Random(12)
        // Deep volcanic lake tonal swells (Lago de Atitlán sapphire-teal)
        for (i in 0 until 140) {
            val x = rng.nextInt(size).toFloat()
            val y = rng.nextInt(size).toFloat()
            p.color = Color.argb(rng.nextInt(32, 70), 8, 56, 98)
            c.drawOval(x, y, x + rng.nextInt(44, 118), y + rng.nextInt(14, 34), p)
        }
        // Turquoise volcanic shallow mineral swirls
        for (i in 0 until 65) {
            val x = rng.nextInt(size).toFloat()
            val y = rng.nextInt(size).toFloat()
            p.color = Color.argb(rng.nextInt(22, 48), 28, 152, 168)
            c.drawOval(x, y, x + rng.nextInt(60, 150), y + rng.nextInt(18, 42), p)
        }
        // Sunlit ripple crests & crisp caustic glints
        for (i in 0 until 320) {
            val x = rng.nextInt(size).toFloat()
            val y = rng.nextInt(size).toFloat()
            p.color = Color.argb(rng.nextInt(26, 82), 148, 230, 252)
            c.drawOval(x, y, x + rng.nextInt(20, 72), y + rng.nextInt(3, 10), p)
        }
        // Delicate specular water sparkle points
        for (i in 0 until 110) {
            p.color = Color.argb(rng.nextInt(60, 125), 218, 248, 255)
            c.drawCircle(rng.nextFloat() * size, rng.nextFloat() * size, rng.nextFloat() * 1.8f + 0.7f, p)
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
                // Subtle horizontal architectural blinds inside lit office windows
                if (lit) {
                    p.color = Color.argb(38, 124, 86, 40)
                    var ly = y0 + 8f
                    while (ly < y1 - 4f) {
                        c.drawRect(x0 + 2f, ly, x1 - 2f, ly + 2f, p)
                        ly += 7f
                    }
                }
                // Dark window mullion dividers
                p.color = Color.rgb(42, 48, 56)
                c.drawRect((x0 + x1) * 0.5f - 2f, y0, (x0 + x1) * 0.5f + 2f, y1, p)
            }
            // Subtle architectural spandrel accent line below floor slab
            p.color = Color.argb(72, 236, 244, 255)
            c.drawRect(0f, r * rh + 8f, size.toFloat(), r * rh + 10f, p)
        }
        // Warm subtle illuminated ground-floor lobby strip
        p.shader = LinearGradient(0f, size - 36f, 0f, size.toFloat(), Color.argb(65, 255, 224, 152), Color.argb(20, 180, 130, 70), Shader.TileMode.CLAMP)
        c.drawRect(0f, size - 36f, size.toFloat(), size.toFloat(), p)
        p.shader = null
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
            // Wrought-iron security grille bars with decorative Antigua horizontal crossbar & scrollwork rings
            p.color = Color.rgb(26, 28, 32)
            for (b in 0..3) {
                val bx = wx + 14f + b * 28f
                c.drawRect(bx, 188f, bx + 4f, 330f, p)
            }
            c.drawRect(wx - 4f, 228f, wx + 116f, 234f, p)
            c.drawRect(wx - 4f, 286f, wx + 116f, 292f, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 3f
            c.drawCircle(wx + 28f, 259f, 9f, p)
            c.drawCircle(wx + 84f, 259f, 9f, p)
            p.style = Paint.Style.FILL
            // Antigua terracotta windowsill flower box with bougainvillea blossoms
            p.color = Color.rgb(142, 72, 46)
            c.drawRect(wx - 4f, 338f, wx + 116f, 360f, p)
            for (fx in 0..5) {
                val bx = wx + 8f + fx * 19f
                p.color = Color.rgb(38, 92, 42)
                c.drawCircle(bx, 334f, 8f, p)
                p.color = if (fx % 2 == 0) Color.rgb(218, 48, 118) else Color.rgb(242, 92, 146)
                c.drawCircle(bx + 2f, 331f, 4.5f, p)
            }
        }
        // Subtle cast shadow under each colonial window frame
        p.color = Color.argb(46, 54, 42, 30)
        for (col in 0 until 2) {
            val wx = 88f + col * 232f
            c.drawRect(wx - 22f, 356f, wx + 138f, 372f, p)
        }
        // Grounded lime-wash moisture patina along lower edge of terracotta zócalo
        p.shader = LinearGradient(0f, size - 46f, 0f, size.toFloat(), Color.argb(0, 62, 30, 20), Color.argb(85, 52, 26, 18), Shader.TileMode.CLAMP)
        c.drawRect(0f, size - 46f, size.toFloat(), size.toFloat(), p)
        p.shader = null
        // Crisp top cornice shadow lip for authentic lime-wash depth
        p.color = Color.argb(55, 42, 32, 24)
        c.drawRect(0f, 0f, size.toFloat(), 18f, p)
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
        // Subtle warm stone travertine grain speckles
        val rng = Random(55)
        for (i in 0 until 1200) {
            p.color = if (i % 2 == 0) Color.argb(26, 98, 78, 56) else Color.argb(22, 255, 246, 232)
            val gx = rng.nextFloat() * size
            val gy = rng.nextFloat() * size
            c.drawRect(gx, gy, gx + 2f, gy + 2f, p)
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
