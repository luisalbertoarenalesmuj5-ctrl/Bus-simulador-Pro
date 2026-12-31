package com.example.engine.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.data.model.GtLiveryPreset
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates crisp, high-resolution procedural decals matching exact UV proportions
 * of the Transportes Raymundo reference pack for authentic Guatemalan extraurbano companies.
 */
object GuatemalanLiveryArt {

    private fun col(hex: String, fallback: Int = Color.WHITE): Int =
        runCatching { Color.parseColor(hex) }.getOrDefault(fallback)

    private fun isLight(color: Int): Boolean {
        val r = Color.red(color) * 0.299f
        val g = Color.green(color) * 0.587f
        val b = Color.blue(color) * 0.114f
        return (r + g + b) > 155f
    }

    private fun drawStar(canvas: Canvas, cx: Float, cy: Float, outerR: Float, fillColor: Int, strokeColor: Int) {
        val innerR = outerR * 0.44f
        val path = Path()
        for (i in 0 until 10) {
            val angle = Math.toRadians((-90 + i * 36).toDouble())
            val r = if (i % 2 == 0) outerR else innerR
            val px = cx + (r * cos(angle)).toFloat()
            val py = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.FILL
        p.color = fillColor
        canvas.drawPath(path, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = outerR * 0.14f
        p.color = strokeColor
        canvas.drawPath(path, p)
    }

    private fun drawOutlinedText(
        canvas: Canvas,
        text: String,
        cx: Float,
        baselineY: Float,
        size: Float,
        fillColor: Int,
        outlineColor: Int,
        strokeWidth: Float,
        italic: Boolean = false,
        align: Paint.Align = Paint.Align.CENTER,
        maxWidth: Float = 0f
    ) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = align
            textSize = size
            typeface = Typeface.create(Typeface.SANS_SERIF, if (italic) Typeface.BOLD_ITALIC else Typeface.BOLD)
            isFakeBoldText = true
        }
        if (maxWidth > 0f) {
            val measured = p.measureText(text)
            if (measured > maxWidth) {
                p.textSize = size * (maxWidth / measured)
            }
        }
        p.style = Paint.Style.STROKE
        p.strokeJoin = Paint.Join.ROUND
        p.strokeCap = Paint.Cap.ROUND
        p.strokeWidth = strokeWidth
        p.color = outlineColor
        canvas.drawText(text, cx, baselineY, p)

        p.style = Paint.Style.FILL
        p.color = fillColor
        canvas.drawText(text, cx, baselineY, p)
    }

    fun makeSideLower(preset: GtLiveryPreset, showSlogan: Boolean): Bitmap {
        val w = 1024; val h = 192
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val primary = col(preset.primaryHex)
        val accent = col(preset.accentHex)
        val stripe = col(preset.stripeHex)
        val darkInk = Color.parseColor("#0A1018")
        val textFill = if (isLight(primary)) Color.parseColor("#111827") else Color.WHITE
        val textStroke = if (isLight(primary)) Color.WHITE else darkInk

        // Sweeping GT side base gradient
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), primary, Color.argb(255, (Color.red(primary) * 0.78f).toInt(), (Color.green(primary) * 0.78f).toInt(), (Color.blue(primary) * 0.78f).toInt()), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        // Triple dynamic diagonal ribbons across front/rear edges
        val ribbon = Paint(Paint.ANTI_ALIAS_FLAG)
        val p1 = Path().apply {
            moveTo(0f, h * 0.16f); lineTo(w.toFloat(), h * 0.16f); lineTo(w.toFloat(), h * 0.34f); lineTo(0f, h * 0.34f); close()
        }
        ribbon.color = accent
        c.drawPath(p1, ribbon)

        val p2 = Path().apply {
            moveTo(0f, h * 0.78f); lineTo(w.toFloat(), h * 0.78f); lineTo(w.toFloat(), h * 0.94f); lineTo(0f, h * 0.94f); close()
        }
        ribbon.color = accent
        c.drawPath(p2, ribbon)

        // Sweeping gold/chrome pinstripe borders
        ribbon.color = stripe
        c.drawRect(0f, h * 0.11f, w.toFloat(), h * 0.16f, ribbon)
        c.drawRect(0f, h * 0.34f, w.toFloat(), h * 0.39f, ribbon)
        c.drawRect(0f, h * 0.73f, w.toFloat(), h * 0.78f, ribbon)

        // Diagonal front & rear speed chevrons
        val chevL = Path().apply {
            moveTo(20f, h.toFloat()); lineTo(118f, 0f); lineTo(164f, 0f); lineTo(66f, h.toFloat()); close()
        }
        ribbon.color = stripe
        c.drawPath(chevL, ribbon)
        val chevR = Path().apply {
            moveTo(w - 170f, h.toFloat()); lineTo(w - 72f, 0f); lineTo(w - 22f, 0f); lineTo(w - 120f, h.toFloat()); close()
        }
        ribbon.color = accent
        c.drawPath(chevR, ribbon)

        // Ornate diamond monogram emblem on left
        val dx = 205f; val dy = h * 0.56f
        val diamond = Path().apply {
            moveTo(dx, dy - 46f); lineTo(dx + 58f, dy); lineTo(dx, dy + 46f); lineTo(dx - 58f, dy); close()
        }
        ribbon.color = accent
        c.drawPath(diamond, ribbon)
        ribbon.style = Paint.Style.STROKE; ribbon.strokeWidth = 5f; ribbon.color = stripe
        c.drawPath(diamond, ribbon)
        ribbon.style = Paint.Style.FILL
        drawOutlinedText(c, preset.monogram, dx, dy + 17f, 44f, Color.WHITE, darkInk, 5f, italic = true)

        // Huge bold company wordmark
        drawOutlinedText(
            c,
            preset.shortName.uppercase(),
            if (showSlogan) 560f else 590f,
            if (showSlogan) h * 0.61f else h * 0.67f,
            if (showSlogan) 74f else 84f,
            textFill,
            accent,
            9f,
            italic = true,
            maxWidth = 600f
        )

        if (showSlogan) {
            drawOutlinedText(c, preset.slogan, 560f, h * 0.89f, 22f, Color.WHITE, textStroke.let { darkInk }, 4f, maxWidth = 560f)
        }

        drawStar(c, 882f, h * 0.56f, 24f, stripe, darkInk)
        drawStar(c, 926f, h * 0.56f, 16f, Color.WHITE, accent)

        // Subtle chrome edge border
        val edge = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 4f; color = Color.parseColor("#E2E8F0") }
        c.drawRect(2f, 2f, w - 2f, h - 2f, edge)
        return bmp
    }

    fun makeSideHeader(preset: GtLiveryPreset): Bitmap {
        val w = 1024; val h = 96
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val accent = col(preset.accentHex)
        val stripe = col(preset.stripeHex)
        val darkInk = Color.parseColor("#0A1018")

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), 0f, accent, Color.argb(255, (Color.red(accent) * 0.72f).toInt(), (Color.green(accent) * 0.72f).toInt(), (Color.blue(accent) * 0.72f).toInt()), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = stripe
        c.drawRect(0f, 0f, w.toFloat(), 10f, p)
        c.drawRect(0f, h - 10f, w.toFloat(), h.toFloat(), p)

        drawStar(c, 58f, h * 0.5f, 20f, stripe, darkInk)
        drawStar(c, w - 58f, h * 0.5f, 20f, stripe, darkInk)
        drawOutlinedText(
            c,
            "${preset.name.uppercase()}  •  ${preset.route.uppercase()}",
            w * 0.5f,
            h * 0.65f,
            34f,
            Color.WHITE,
            darkInk,
            6f,
            italic = true,
            maxWidth = w - 180f
        )
        return bmp
    }

    fun makeRearPanel(preset: GtLiveryPreset): Bitmap {
        val w = 512; val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val primary = col(preset.primaryHex)
        val accent = col(preset.accentHex)
        val stripe = col(preset.stripeHex)
        val darkInk = Color.parseColor("#090E16")

        // Background painted gradient
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), primary, Color.argb(255, (Color.red(primary) * 0.72f).toInt(), (Color.green(primary) * 0.72f).toInt(), (Color.blue(primary) * 0.72f).toInt()), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Iconic lower rear V-chevron stripes
        val vOuter = Path().apply {
            moveTo(0f, h * 0.62f); lineTo(w * 0.5f, h * 0.92f); lineTo(w.toFloat(), h * 0.62f)
            lineTo(w.toFloat(), h.toFloat()); lineTo(0f, h.toFloat()); close()
        }
        p.color = accent
        c.drawPath(vOuter, p)

        val vGold = Path().apply {
            moveTo(0f, h * 0.56f); lineTo(w * 0.5f, h * 0.86f); lineTo(w.toFloat(), h * 0.56f)
            lineTo(w.toFloat(), h * 0.63f); lineTo(w * 0.5f, h * 0.93f); lineTo(0f, h * 0.63f); close()
        }
        p.color = stripe
        c.drawPath(vGold, p)

        // Ornate header arch banner
        p.color = accent
        c.drawRect(0f, 0f, w.toFloat(), 96f, p)
        p.color = stripe
        c.drawRect(0f, 94f, w.toFloat(), 106f, p)
        drawOutlinedText(c, preset.shortName.uppercase(), w * 0.5f, 66f, 52f, Color.WHITE, darkInk, 7f, italic = true, maxWidth = 420f)

        // Center shield medallion
        val shield = RectF(64f, 146f, w - 64f, 344f)
        p.color = Color.argb(235, 10, 16, 26)
        c.drawRoundRect(shield, 34f, 34f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 7f; p.color = stripe
        c.drawRoundRect(shield, 34f, 34f, p)
        p.style = Paint.Style.FILL

        // Split long rear blessing text cleanly onto 2 lines
        val words = preset.rearText.split(" ")
        val mid = (words.size + 1) / 2
        val line1 = words.take(mid).joinToString(" ")
        val line2 = words.drop(mid).joinToString(" ")
        drawOutlinedText(c, line1, w * 0.5f, 224f, 44f, stripe, darkInk, 6f, italic = true, maxWidth = 340f)
        drawOutlinedText(c, line2, w * 0.5f, 294f, 44f, Color.WHITE, accent, 6f, italic = true, maxWidth = 340f)

        drawStar(c, 58f, 420f, 24f, stripe, darkInk)
        drawStar(c, w - 58f, 420f, 24f, stripe, darkInk)
        drawOutlinedText(c, preset.route.uppercase(), w * 0.5f, 456f, 24f, Color.WHITE, darkInk, 4f, maxWidth = 320f)
        drawOutlinedText(c, "GUATEMALA", w * 0.5f, 492f, 20f, stripe, darkInk, 3f)

        // Outer chrome trim
        p.style = Paint.Style.STROKE; p.strokeWidth = 10f; p.color = Color.parseColor("#CBD5E1")
        c.drawRect(5f, 5f, w - 5f, h - 5f, p)
        return bmp
    }

    fun makeVisor(preset: GtLiveryPreset): Bitmap {
        val w = 512; val h = 96
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val accent = col(preset.accentHex)
        val stripe = col(preset.stripeHex)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.parseColor("#0B111C"), Color.parseColor("#182336"), Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(RectF(2f, 2f, w - 2f, h - 2f), 14f, 14f, bg)
        p.style = Paint.Style.STROKE; p.strokeWidth = 5f; p.color = stripe
        c.drawRoundRect(RectF(4f, 4f, w - 4f, h - 4f), 12f, 12f, p)
        p.style = Paint.Style.FILL
        drawStar(c, 42f, h * 0.5f, 16f, stripe, accent)
        drawStar(c, w - 42f, h * 0.5f, 16f, stripe, accent)
        drawOutlinedText(c, preset.visorText, w * 0.5f, h * 0.67f, 44f, Color.WHITE, accent, 7f, italic = true, maxWidth = 370f)
        return bmp
    }

    fun makeLed(preset: GtLiveryPreset): Bitmap {
        val w = 512; val h = 160
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val ledColor = col(preset.ledColorHex, Color.parseColor("#22FF7A"))
        c.drawColor(Color.parseColor("#050809"))

        // Subtle dark dot-matrix LED grid background
        val dotP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(38, Color.red(ledColor), Color.green(ledColor), Color.blue(ledColor)) }
        var y = 14f
        while (y < h - 10f) {
            var x = 14f
            while (x < w - 10f) {
                c.drawCircle(x, y, 2.2f, dotP)
                x += 12f
            }
            y += 12f
        }

        // Glow halo pass
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(110, Color.red(ledColor), Color.green(ledColor), Color.blue(ledColor))
            textAlign = Paint.Align.CENTER
            textSize = 78f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            isFakeBoldText = true
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        val measured = glow.measureText(preset.ledText)
        if (measured > w - 46f) glow.textSize = 78f * ((w - 46f) / measured)
        c.drawText(preset.ledText, w * 0.5f, h * 0.68f, glow)

        glow.style = Paint.Style.FILL
        glow.color = ledColor
        c.drawText(preset.ledText, w * 0.5f, h * 0.68f, glow)

        val border = Paint().apply { style = Paint.Style.STROKE; strokeWidth = 6f; color = Color.parseColor("#1F2937") }
        c.drawRect(3f, 3f, w - 3f, h - 3f, border)
        return bmp
    }

    fun makePlate(preset: GtLiveryPreset): Bitmap {
        val w = 256; val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#F8FAFC"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Authentic Guatemala sky-blue header & subtle bottom band
        p.color = Color.parseColor("#1D4ED8")
        c.drawRect(0f, 0f, w.toFloat(), 32f, p)
        p.color = Color.parseColor("#38BDF8")
        c.drawRect(0f, h - 22f, w.toFloat(), h.toFloat(), p)

        drawOutlinedText(c, "GUATEMALA", w * 0.5f, 23f, 18f, Color.WHITE, Color.parseColor("#0F172A"), 2f)
        drawOutlinedText(c, preset.plateText, w * 0.5f, 82f, 40f, Color.parseColor("#0F172A"), Color.WHITE, 2f, maxWidth = 232f)
        drawOutlinedText(c, "CENTRO AMÉRICA", w * 0.5f, 117f, 14f, Color.parseColor("#0F172A"), Color.WHITE, 1.2f)

        p.style = Paint.Style.STROKE; p.strokeWidth = 6f; p.color = Color.parseColor("#334155")
        c.drawRect(3f, 3f, w - 3f, h - 3f, p)
        return bmp
    }

    fun makeBumper(preset: GtLiveryPreset): Bitmap {
        val w = 512; val h = 96
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val accent = col(preset.accentHex)
        val stripe = col(preset.stripeHex)
        val darkInk = Color.parseColor("#0B1016")

        // Metallic brushed chrome backing
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), Color.parseColor("#F1F5F9"), Color.parseColor("#94A3B8"), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in -1..11) {
            val sx = i * 48f
            p.color = if (i % 2 == 0) accent else stripe
            val path = Path().apply {
                moveTo(sx, h.toFloat()); lineTo(sx + 24f, 0f); lineTo(sx + 40f, 0f); lineTo(sx + 16f, h.toFloat()); close()
            }
            if (i in 0..2 || i in 8..10) c.drawPath(path, p)
        }
        drawStar(c, 168f, h * 0.5f, 18f, stripe, darkInk)
        drawStar(c, w - 168f, h * 0.5f, 18f, stripe, darkInk)
        return bmp
    }

    fun makeHoodArt(preset: GtLiveryPreset): Bitmap {
        val w = 512; val h = 384
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val primary = col(preset.primaryHex)
        val accent = col(preset.accentHex)
        val stripe = col(preset.stripeHex)
        val darkInk = Color.parseColor("#0B1016")

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), primary, accent, Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(RectF(6f, 6f, w - 6f, h - 6f), 28f, 28f, bg)

        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Winged speed stripes from center medallion
        for (side in intArrayOf(-1, 1)) {
            val cx = w * 0.5f
            val path = Path().apply {
                moveTo(cx, 185f); lineTo(cx + side * 230f, 80f); lineTo(cx + side * 230f, 126f); lineTo(cx, 232f); close()
            }
            p.color = stripe
            c.drawPath(path, p)
        }
        p.color = darkInk
        c.drawCircle(w * 0.5f, 196f, 86f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 8f; p.color = stripe
        c.drawCircle(w * 0.5f, 196f, 86f, p)
        p.style = Paint.Style.FILL
        drawOutlinedText(c, preset.monogram, w * 0.5f, 224f, 82f, Color.WHITE, accent, 8f, italic = true)
        drawOutlinedText(c, preset.shortName.uppercase(), w * 0.5f, 342f, 44f, Color.WHITE, darkInk, 6f, italic = true, maxWidth = 420f)
        return bmp
    }

    fun makeJesusDecal(preset: GtLiveryPreset): Bitmap {
        val w = 256; val h = 64
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.TRANSPARENT)
        drawOutlinedText(c, "Jesús te guía", w * 0.5f, 45f, 32f, col(preset.stripeHex, Color.YELLOW), Color.parseColor("#0A1018"), 6f, italic = true, maxWidth = 236f)
        return bmp
    }

    fun makeBadge(preset: GtLiveryPreset): Bitmap {
        val w = 256; val h = 64
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val accent = col(preset.accentHex)
        val stripe = col(preset.stripeHex)
        val darkInk = Color.parseColor("#0B1016")
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent }
        val r = RectF(4f, 6f, w - 4f, h - 6f)
        c.drawRoundRect(r, 12f, 12f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 4f; p.color = stripe
        c.drawRoundRect(r, 12f, 12f, p)
        p.style = Paint.Style.FILL
        drawStar(c, 34f, h * 0.5f, 15f, stripe, darkInk)
        drawStar(c, w - 34f, h * 0.5f, 15f, stripe, darkInk)
        drawOutlinedText(c, "${preset.monogram} • GT", w * 0.5f, h * 0.67f, 28f, Color.WHITE, darkInk, 4f, italic = true)
        return bmp
    }
}
