package com.tomstechsolutions.jukebox.ui

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 0.9.10 button sets 13–29: each one belongs to a Giao Diện (look) – the 12 new player-bar looks and the
 * Giáng Sinh / Tết looks. Drawn on an Android Canvas like ButtonArt, so app, lock screen and widgets match.
 */
object ButtonArt2 {
    val names = listOf(
        "One UI 3D" to "Nổi 3D One UI", "Minimal White" to "Trắng Tối Giản", "Puffy" to "Gối Phồng", "Winamp Keys" to "Phím Winamp",
        "Amp Knob" to "Núm Ampli", "Ivory Keys" to "Phím Ngà", "Lacquer Gold" to "Viền Vàng Sơn Mài", "Christmas Bauble" to "Trái Châu Noel",
        "Ice" to "Băng Trong", "Golden Bell" to "Chuông Vàng", "Candle Glow" to "Ánh Nến", "Apricot Blossom" to "Bông Mai",
        "Red Lantern" to "Đèn Lồng", "Gold Coin" to "Đồng Xu Vàng", "Lion Drum" to "Trống Lân", "Firework Glow" to "Pháo Hoa Sáng",
        "Candy Cane" to "Kẹo Gậy",
        // 0.9.16 (Tom's Car #475): 6 kiểu nút mới (30–35)
        "Clear Crystal" to "Pha Lê Trong", "White Porcelain" to "Gốm Sứ Trắng", "Champagne Gold" to "Vàng Champagne", "Chrome Mirror" to "Chrome Gương",
        "Blue Neon Ring" to "Viền Neon Xanh", "Glass In Bar Colour" to "Kính Theo Màu Thanh",
    )
    private const val REC = ButtonArt.REC; private const val REC_STOP = ButtonArt.REC_STOP

    fun draw(c: Canvas, kind: Int, style: Int, size: Float, col: Int, pressed: Boolean, glow: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = size / 2; val cy = size / 2; val r = size * 0.46f
        val isRec = kind == REC || kind == REC_STOP
        fun glyph(colour: Int, scale: Float = 0.5f, dy: Float = 0f, round: Float = 0.05f) {
            val s = size * scale; val o = (size - s) / 2
            val g = ButtonArt.glyph(kind, 0, o, o + dy, s)
            p.reset(); p.isAntiAlias = true; p.color = colour; p.style = Paint.Style.FILL_AND_STROKE; p.strokeJoin = Paint.Join.ROUND; p.strokeWidth = size * round
            c.drawPath(g, p)
        }
        fun radial(x: Float, y: Float, rr: Float, vararg cols: Int) { p.reset(); p.isAntiAlias = true; p.shader = RadialGradient(x, y, rr, cols, null, Shader.TileMode.CLAMP) }
        fun linear(y0: Float, y1: Float, vararg cols: Int) { p.reset(); p.isAntiAlias = true; p.shader = LinearGradient(0f, y0, 0f, y1, cols, null, Shader.TileMode.CLAMP) }
        when (style) {
            13 -> { // One UI 3D: blue puck with soft top light
                p.color = 0x33000000; c.drawCircle(cx, cy + size * 0.04f, r, p)
                linear(0f, size, 0xFF5DA0FF.toInt(), 0xFF2E6FE8.toInt()); c.drawCircle(cx, cy, r, p)
                radial(cx, cy - r * 0.6f, r, 0x66FFFFFF, 0x00FFFFFF); c.drawCircle(cx, cy, r * 0.95f, p)
                glyph(if (isRec) 0xFFFF5A4E.toInt() else 0xFFFFFFFF.toInt())
            }
            14 -> glyph(col, 0.66f, round = 0.09f) // minimal white (Now Bar / Đảo Động)
            15 -> { // puffy pillow
                p.color = 0x40000000; c.drawRoundRect(RectF(size * 0.08f, size * 0.12f, size * 0.94f, size * 0.98f), size * 0.36f, size * 0.36f, p)
                radial(cx * 0.8f, cy * 0.7f, size * 0.8f, 0xFFFFFFFF.toInt(), 0xFFE7E4F2.toInt(), 0xFFC9C3DC.toInt())
                c.drawRoundRect(RectF(size * 0.06f, size * 0.06f, size * 0.94f, size * 0.92f), size * 0.36f, size * 0.36f, p)
                glyph(if (isRec) 0xFFE0475A.toInt() else 0xFF5B4E86.toInt(), 0.46f, round = 0.1f)
            }
            16 -> { // Winamp bevelled key
                val d = if (pressed) size * 0.03f else 0f
                p.color = 0xFF14161A.toInt(); c.drawRect(size * 0.06f, size * 0.12f, size * 0.94f, size * 0.88f, p)
                linear(size * 0.12f, size * 0.88f, 0xFF8C9098.toInt(), 0xFF4A4E56.toInt()); c.drawRect(size * 0.08f + d, size * 0.14f + d, size * 0.92f, size * 0.86f, p)
                p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.025f; p.color = 0xFFC7CBD2.toInt()
                c.drawLine(size * 0.08f, size * 0.14f, size * 0.92f, size * 0.14f, p); c.drawLine(size * 0.08f, size * 0.14f, size * 0.08f, size * 0.86f, p)
                glyph(if (isRec) 0xFFFF4A3A.toInt() else 0xFF7CFF6B.toInt(), 0.42f, d)
            }
            17 -> { // amp knob
                p.color = 0x55000000; c.drawCircle(cx, cy + size * 0.03f, r, p)
                linear(0f, size, 0xFFE9EBEE.toInt(), 0xFF8E949B.toInt(), 0xFF5A6067.toInt()); c.drawCircle(cx, cy, r, p)
                p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.color = 0x22000000
                for (k in 0 until 24) { val a = k * PI / 12; c.drawLine(cx + (r * 0.84f * cos(a)).toFloat(), cy + (r * 0.84f * sin(a)).toFloat(), cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat(), p) }
                linear(size * 0.2f, size * 0.8f, 0xFF3A3F45.toInt(), 0xFF1E2226.toInt()); c.drawCircle(cx, cy, r * 0.72f, p)
                glyph(if (isRec) 0xFFFF6A4A.toInt() else 0xFFFFB347.toInt(), 0.42f)
            }
            18 -> { // ivory radio key
                val d = if (pressed) size * 0.04f else 0f
                p.color = 0xFF3A2410.toInt(); c.drawRoundRect(RectF(size * 0.06f, size * 0.1f, size * 0.94f, size * 0.94f), size * 0.12f, size * 0.12f, p)
                linear(0f, size, 0xFFFFF8E6.toInt(), 0xFFE6D6B0.toInt()); c.drawRoundRect(RectF(size * 0.08f, size * 0.06f + d, size * 0.92f, size * 0.86f + d), size * 0.1f, size * 0.1f, p)
                glyph(if (isRec) 0xFFC0392B.toInt() else 0xFF4A2E14.toInt(), 0.42f, d)
            }
            19 -> { // lacquer gold ring
                p.color = 0xFF1A0A08.toInt(); c.drawCircle(cx, cy, r, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.07f
                p.shader = android.graphics.SweepGradient(cx, cy, intArrayOf(0xFFFFE08A.toInt(), 0xFFB8860B.toInt(), 0xFFFFF3C0.toInt(), 0xFFB8860B.toInt(), 0xFFFFE08A.toInt()), null)
                c.drawCircle(cx, cy, r * 0.92f, p)
                glyph(if (isRec) 0xFFE53935.toInt() else 0xFFFFD98A.toInt(), 0.44f)
            }
            20 -> { // christmas bauble
                p.color = 0xFFD9B24A.toInt(); c.drawRect(cx - size * 0.1f, size * 0.02f, cx + size * 0.1f, size * 0.12f, p)
                radial(cx - r * 0.35f, cy - r * 0.35f, r * 1.4f, 0xFFFF8A8A.toInt(), 0xFFD32F2F.toInt(), 0xFF8E0E1C.toInt()); c.drawCircle(cx, cy + size * 0.03f, r * 0.92f, p)
                p.reset(); p.isAntiAlias = true; p.color = 0x88FFFFFF.toInt(); c.drawOval(RectF(cx - r * 0.55f, cy - r * 0.6f, cx - r * 0.1f, cy - r * 0.35f), p)
                glyph(if (isRec) 0xFFFFE082.toInt() else 0xFFFFFFFF.toInt(), 0.42f, size * 0.03f)
            }
            21 -> { // ice
                radial(cx, cy, r, 0xCCFFFFFF.toInt(), 0x99B8E4FF.toInt()); c.drawCircle(cx, cy, r, p)
                p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.025f; p.color = 0xEEFFFFFF.toInt(); c.drawCircle(cx, cy, r, p)
                p.strokeWidth = size * 0.012f; p.color = 0x55FFFFFF
                for (k in 0 until 3) { val a = k * PI / 3; c.drawLine(cx - (r * 0.8f * cos(a)).toFloat(), cy - (r * 0.8f * sin(a)).toFloat(), cx + (r * 0.8f * cos(a)).toFloat(), cy + (r * 0.8f * sin(a)).toFloat(), p) }
                glyph(if (isRec) 0xFFE0475A.toInt() else 0xFF2C6FA8.toInt(), 0.44f)
            }
            22 -> { // golden bell
                val path = Path(); val b = r * 0.95f
                path.moveTo(cx - b, cy + b * 0.75f); path.cubicTo(cx - b * 0.9f, cy - b * 0.2f, cx - b * 0.6f, cy - b, cx, cy - b)
                path.cubicTo(cx + b * 0.6f, cy - b, cx + b * 0.9f, cy - b * 0.2f, cx + b, cy + b * 0.75f); path.close()
                linear(cy - b, cy + b, 0xFFFFE9A0.toInt(), 0xFFF2C14E.toInt(), 0xFFB8860B.toInt()); c.drawPath(path, p)
                p.reset(); p.isAntiAlias = true; p.color = 0xFF8A6508.toInt(); c.drawCircle(cx, cy + b * 0.9f, b * 0.18f, p)
                glyph(if (isRec) 0xFFC0392B.toInt() else 0xFF5A3A05.toInt(), 0.38f, size * 0.04f)
            }
            23 -> { // candle glow
                radial(cx, cy, r * 1.1f, 0xFFFFF3C0.toInt(), 0xFFFFC860.toInt(), 0x00FFC860); c.drawCircle(cx, cy, r * 1.05f, p)
                glyph(if (isRec) 0xFFC0392B.toInt() else 0xFF3A2410.toInt(), 0.42f)
            }
            24 -> { // apricot (mai) blossom
                p.color = 0xFFFFD21F.toInt()
                for (k in 0 until 5) { val a = -PI / 2 + k * 2 * PI / 5; c.drawCircle(cx + (r * 0.52f * cos(a)).toFloat(), cy + (r * 0.52f * sin(a)).toFloat(), r * 0.48f, p) }
                p.color = 0xFFFFB000.toInt(); c.drawCircle(cx, cy, r * 0.5f, p)
                glyph(if (isRec) 0xFFC8102E.toInt() else 0xFF8E1B1B.toInt(), 0.4f)
            }
            25 -> { // red lantern
                p.color = 0xFFFFD25A.toInt(); c.drawRect(cx - r * 0.45f, cy - r * 0.98f, cx + r * 0.45f, cy - r * 0.78f, p); c.drawRect(cx - r * 0.45f, cy + r * 0.78f, cx + r * 0.45f, cy + r * 0.98f, p)
                radial(cx, cy, r, 0xFFFF6B5A.toInt(), 0xFFE3262F.toInt(), 0xFF9E0E1A.toInt()); c.drawOval(RectF(cx - r, cy - r * 0.85f, cx + r, cy + r * 0.85f), p)
                glyph(if (isRec) 0xFFFFE082.toInt() else 0xFFFFE7A6.toInt(), 0.4f)
            }
            26 -> { // gold coin
                radial(cx - r * 0.3f, cy - r * 0.3f, r * 1.5f, 0xFFFFF0A0.toInt(), 0xFFE0A800.toInt(), 0xFFB07800.toInt()); c.drawCircle(cx, cy, r, p)
                p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.025f; p.color = 0xFF8A6508.toInt(); c.drawCircle(cx, cy, r * 0.82f, p)
                glyph(if (isRec) 0xFFC8102E.toInt() else 0xFF7A0A1A.toInt(), 0.4f)
            }
            27 -> { // lion-dance drum
                p.color = 0xFFFFD23F.toInt(); c.drawCircle(cx, cy, r, p)
                p.color = 0xFFC8102E.toInt(); c.drawCircle(cx, cy, r * 0.9f, p)
                p.color = 0xFFF3E2B8.toInt(); c.drawCircle(cx, cy, r * 0.7f, p)
                p.color = 0xFFFFD23F.toInt(); for (k in 0 until 8) { val a = k * PI / 4; c.drawCircle(cx + (r * 0.8f * cos(a)).toFloat(), cy + (r * 0.8f * sin(a)).toFloat(), size * 0.025f, p) }
                glyph(if (isRec) 0xFFC8102E.toInt() else 0xFF7A0A1A.toInt(), 0.36f)
            }
            28 -> { // firework glow
                val k = 0.6f + glow * 0.4f
                radial(cx, cy, r * 1.2f, ((k * 200).toInt() shl 24) or 0xFFD23F, 0x00FFD23F); c.drawCircle(cx, cy, r * 1.15f, p)
                p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.02f; p.strokeCap = Paint.Cap.ROUND
                val cols = intArrayOf(0xFFFF4D6D.toInt(), 0xFF4CB8D4.toInt(), 0xFF3BE36B.toInt(), 0xFFFFD23F.toInt())
                for (j in 0 until 12) { val a = j * PI / 6; p.color = cols[j % 4]; c.drawLine(cx + (r * 0.75f * cos(a)).toFloat(), cy + (r * 0.75f * sin(a)).toFloat(), cx + (r * 0.98f * cos(a)).toFloat(), cy + (r * 0.98f * sin(a)).toFloat(), p) }
                p.style = Paint.Style.FILL; p.color = 0xFFFFF3C4.toInt(); c.drawCircle(cx, cy, r * 0.62f, p)
                glyph(if (isRec) 0xFFC8102E.toInt() else 0xFF0D0B24.toInt(), 0.38f)
            }
            29 -> { // candy cane ring
                p.color = 0xFFFFFFFF.toInt(); c.drawCircle(cx, cy, r, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.08f; p.color = 0xFFC8102E.toInt()
                p.pathEffect = android.graphics.DashPathEffect(floatArrayOf(size * 0.12f, size * 0.1f), 0f); c.drawCircle(cx, cy, r * 0.9f, p); p.pathEffect = null
                p.style = Paint.Style.FILL; p.color = 0xFFC8102E.toInt(); c.drawCircle(cx, cy, r * 0.68f, p)
                glyph(if (isRec) 0xFFFFE082.toInt() else 0xFFFFFFFF.toInt(), 0.4f)
            }
            30 -> { // Pha Lê Trong: clear crystal with a bright edge and sparkle
                p.color = 0x22000000; c.drawCircle(cx, cy + size * 0.04f, r, p)
                radial(cx, cy, r, 0x33FFFFFF, 0x55DDEEFF, 0x99FFFFFF.toInt()); c.drawCircle(cx, cy, r, p)
                p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.03f; p.color = 0xCCFFFFFF.toInt(); c.drawCircle(cx, cy, r * 0.96f, p)
                p.style = Paint.Style.FILL; radial(cx - r * 0.35f, cy - r * 0.45f, r * 0.5f, 0xDDFFFFFF.toInt(), 0x00FFFFFF); c.drawCircle(cx - r * 0.35f, cy - r * 0.45f, r * 0.45f, p)
                glyph(if (isRec) 0xFFFF5A4E.toInt() else 0xFFFFFFFF.toInt(), 0.46f)
            }
            31 -> { // Gốm Sứ Trắng: glazed white porcelain, dark glyph
                p.color = 0x40000000; c.drawCircle(cx, cy + size * 0.05f, r, p)
                linear(cy - r, cy + r, 0xFFFFFFFF.toInt(), 0xFFE6E8EC.toInt(), 0xFFCDD1D7.toInt()); c.drawCircle(cx, cy, r, p)
                radial(cx, cy - r * 0.55f, r * 0.8f, 0xAAFFFFFF.toInt(), 0x00FFFFFF); c.drawCircle(cx, cy - r * 0.2f, r * 0.7f, p)
                glyph(if (isRec) 0xFFD32F2F.toInt() else 0xFF2B3440.toInt(), 0.44f)
            }
            32 -> { // Vàng Champagne: brushed champagne gold
                p.color = 0x40000000; c.drawCircle(cx, cy + size * 0.05f, r, p)
                linear(cy - r, cy + r, 0xFFF7E7C6.toInt(), 0xFFE2C48E.toInt(), 0xFFB8935A.toInt()); c.drawCircle(cx, cy, r, p)
                p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.025f; p.color = 0x88FFFFFF.toInt(); c.drawCircle(cx, cy, r * 0.94f, p)
                p.style = Paint.Style.FILL
                glyph(if (isRec) 0xFFB71C1C.toInt() else 0xFF3E2A10.toInt(), 0.44f)
            }
            33 -> { // Chrome Gương: mirror chrome bands
                p.color = 0x55000000; c.drawCircle(cx, cy + size * 0.05f, r, p)
                linear(cy - r, cy + r, 0xFFFFFFFF.toInt(), 0xFF9AA2AA.toInt(), 0xFFF4F6F8.toInt(), 0xFF5D646C.toInt(), 0xFFD9DDE1.toInt()); c.drawCircle(cx, cy, r, p)
                linear(cy - r, cy + r, 0xFF2A2F35.toInt(), 0xFF6F767D.toInt()); c.drawCircle(cx, cy, r * 0.78f, p)
                glyph(if (isRec) 0xFFFF5A4E.toInt() else 0xFFFFFFFF.toInt(), 0.42f)
            }
            34 -> { // Viền Neon Xanh: dark centre, glowing blue ring
                val k = 0.7f + glow * 0.3f
                radial(cx, cy, r * 1.15f, ((k * 170).toInt() shl 24) or 0x2EC5FF, 0x002EC5FF); c.drawCircle(cx, cy, r * 1.12f, p)
                p.reset(); p.isAntiAlias = true; p.color = 0xFF07131C.toInt(); c.drawCircle(cx, cy, r * 0.9f, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.05f; p.color = 0xFF2EC5FF.toInt(); c.drawCircle(cx, cy, r * 0.9f, p)
                p.style = Paint.Style.FILL
                glyph(if (isRec) 0xFFFF5A4E.toInt() else 0xFF8FE3FF.toInt(), 0.42f)
            }
            35 -> { // Kính Theo Màu Thanh: glass tinted with the colour of the song / bar
                val tint = (com.tomstechsolutions.jukebox.playback.Core.palette.value.firstOrNull() ?: 0xFF0E88AA.toInt()) and 0x00FFFFFF
                p.color = 0x33000000; c.drawCircle(cx, cy + size * 0.04f, r, p)
                radial(cx, cy, r, (0x99 shl 24) or tint, (0xDD shl 24) or tint); c.drawCircle(cx, cy, r, p)
                radial(cx, cy - r * 0.6f, r, 0x77FFFFFF, 0x00FFFFFF); c.drawCircle(cx, cy, r * 0.95f, p)
                p.reset(); p.isAntiAlias = true; p.style = Paint.Style.STROKE; p.strokeWidth = size * 0.02f; p.color = 0x99FFFFFF.toInt(); c.drawCircle(cx, cy, r * 0.97f, p)
                p.style = Paint.Style.FILL
                glyph(if (isRec) 0xFFFF5A4E.toInt() else 0xFFFFFFFF.toInt(), 0.46f)
            }
            else -> glyph(col, 0.7f)
        }
    }
}
