package com.tomstechsolutions.jukebox.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 0.9.10 skins: the 7 new player-bar looks (One UI, Now Bar, Kính Mờ Theo Ảnh Bìa, Đảo Động, Gối Phồng, Viền Phát Sáng,
 * Winamp) and the 20 Giáng Sinh / Tết miền Nam scenes. They animate with the clock and the music.
 */
object SkinArt3 {
    val MODERN = listOf("oneui", "nowbar", "frostcover", "island", "puffy", "glowline", "winamp", "glass3d", "soft3d", "chrome3d", "amp3d", "smokeglass", "pianoblack", "deepsea", "winegloss", "mossmetal", "violetglass")
    val XMAS = listOf("x_nativity", "x_holynight", "x_bethlehem", "x_tree", "x_snow", "x_candy", "x_bells", "x_fireplace", "x_sleigh", "x_church", "x_aussie")
    val TET = listOf("t_mai", "t_flowerboat", "t_nguyenhue", "t_banhtet", "t_fruits", "t_lixi", "t_lion", "t_fireworks", "t_cholon", "t_aodai")
    val KEYS = MODERN + XMAS + TET
    private val NAMES = mapOf(
        "oneui" to ("Samsung One UI" to "Samsung One UI"), "nowbar" to ("Now Bar" to "Now Bar"), "frostcover" to ("Frosted Cover Glass" to "Kính Mờ Theo Ảnh Bìa"),
        "island" to ("Dynamic Island" to "Đảo Động"), "puffy" to ("Puffy" to "Gối Phồng"), "glowline" to ("Glowing Rim" to "Viền Phát Sáng"), "glass3d" to ("3D Glass One UI" to "Kính 3D One UI"), "soft3d" to ("Soft Raised" to "Khối Nổi Mềm"), "chrome3d" to ("Chrome Mirror" to "Gương Chrome"), "amp3d" to ("3D Amplifier" to "Ampli 3D"),
        "smokeglass" to ("Smoked Glass" to "Kính Khói Đen"), "pianoblack" to ("Glossy Piano Black" to "Đen Piano Bóng"), "deepsea" to ("Glossy Deep Sea" to "Xanh Biển Sâu Bóng"),
        "winegloss" to ("Glossy Wine Red" to "Đỏ Rượu Vang Bóng"), "mossmetal" to ("Metallic Moss" to "Xanh Rêu Kim Loại"), "violetglass" to ("Violet Glass" to "Kính Tím Than"),
        "winamp" to ("Winamp Classic" to "Winamp Cổ Điển"),
        "x_nativity" to ("Bethlehem Night (Manger Pictures)" to "Đêm Thánh Bê-lem"), "x_holynight" to ("Silent Night" to "Đêm Thánh Vô Cùng"), "x_bethlehem" to ("Bethlehem Manger" to "Hang Đá Bê-lem"), "x_tree" to ("Lit Christmas Tree" to "Cây Thông Đèn Màu"),
        "x_snow" to ("White Snow" to "Tuyết Trắng"), "x_candy" to ("Classic Red & Green" to "Đỏ Xanh Cổ Điển"), "x_bells" to ("Ringing Bells" to "Chuông Ngân"),
        "x_fireplace" to ("Warm Fireplace" to "Lò Sưởi Ấm"), "x_sleigh" to ("Flying Sleigh" to "Xe Tuần Lộc Bay"), "x_church" to ("Christmas Eve Church" to "Nhà Thờ Đêm Noel"),
        "x_aussie" to ("Aussie Summer Christmas" to "Giáng Sinh Ở Úc"),
        "t_mai" to ("Saigon Yellow Apricot" to "Mai Vàng Sài Gòn"), "t_flowerboat" to ("Bến Bình Đông Flower Boats" to "Chợ Hoa Bến Bình Đông"),
        "t_nguyenhue" to ("Nguyễn Huệ Flower Street" to "Đường Hoa Nguyễn Huệ"), "t_banhtet" to ("Bánh Tét" to "Bánh Tét Lá Chuối"),
        "t_fruits" to ("Southern Five-Fruit Tray" to "Mâm Ngũ Quả Miền Nam"), "t_lixi" to ("Red Lucky Money" to "Lì Xì Đỏ"), "t_lion" to ("Lion Dance Drums" to "Múa Lân Trống Rộn"),
        "t_fireworks" to ("New Year's Eve Fireworks" to "Pháo Hoa Giao Thừa"), "t_cholon" to ("Chợ Lớn Lanterns" to "Đèn Lồng Chợ Lớn"), "t_aodai" to ("Áo Dài Spring Outing" to "Áo Dài Du Xuân"),
    )
    fun name(k: String) = NAMES[k]?.let { t(it.first, it.second) } ?: k
    /** The edge light that goes with each skin ("Theo Skin"). */
    val EDGE = mapOf("oneui" to 28, "nowbar" to 30, "frostcover" to 55, "island" to 30, "puffy" to 33, "glowline" to 7, "winamp" to 44, "glass3d" to 28, "soft3d" to 33, "chrome3d" to 50, "amp3d" to 46, "smokeglass" to 28, "pianoblack" to 50, "deepsea" to 28, "winegloss" to 46, "mossmetal" to 50, "violetglass" to 28,
        "x_nativity" to 95, "x_holynight" to 61, "x_bethlehem" to 3, "x_tree" to 26, "x_snow" to 57, "x_candy" to 26, "x_bells" to 4, "x_fireplace" to 10, "x_sleigh" to 14,
        "x_church" to 46, "x_aussie" to 26, "t_mai" to 58, "t_flowerboat" to 58, "t_nguyenhue" to 54, "t_banhtet" to 3, "t_fruits" to 27, "t_lixi" to 27,
        "t_lion" to 19, "t_fireworks" to 65, "t_cholon" to 54, "t_aodai" to 58)

    /** text, sub, button, border, corner (dp) */
    fun style(key: String): SkinStyle? {
        fun s(text: Long, sub: Long, btn: Long, border: Long, r: Int?) = SkinStyle(Color(text), Color(sub), Color(btn), Color(border), r?.dp)
        return when (key) {
            "oneui" -> s(0xFFFFFFFF, 0xFFDCE8FF, 0xFFFFFFFF, 0x55FFFFFF, 26)
            "nowbar" -> s(0xFFFFFFFF, 0xFFB8BEC8, 0xFFFFFFFF, 0x33FFFFFF, null)
            "frostcover" -> s(0xFFFFFFFF, 0xFFE8EEF2, 0xFFFFFFFF, 0x66FFFFFF, 24)
            "island" -> s(0xFFFFFFFF, 0xFFA0A4AA, 0xFFFFFFFF, 0xFF000000, null)
            "puffy" -> s(0xFF3B2F66, 0xFF6E6396, 0xFF5B4E86, 0x55FFFFFF, 30)
            "glowline" -> s(0xFFFFFFFF, 0xFFB8C7FF, 0xFFFFFFFF, 0xFF7DF9FF, 22)
            "winamp" -> s(0xFF7CFF6B, 0xFF4FAF45, 0xFF7CFF6B, 0xFF5A5E66, 4)
            "glass3d" -> s(0xFFFFFFFF, 0xFFE4E0FF, 0xFFFFFFFF, 0x66FFFFFF, 26)
            "soft3d" -> s(0xFF33404D, 0xFF66727F, 0xFFFB8C00, 0x00FFFFFF, 28)
            "chrome3d" -> s(0xFFF4F6F8, 0xFFB8C0C8, 0xFFE9EDF1, 0xFFC9D1D9, 20)
            "amp3d" -> s(0xFF222222, 0xFF4A4A4A, 0xFF2A2A2A, 0xFF8A6A3A, 12)
            // 0.9.16 (Tom's Car #477): chữ trắng trên nền tối bóng – luôn đủ tương phản
            "smokeglass" -> s(0xFFFFFFFF, 0xFFD0D4DA, 0xFFFFFFFF, 0x66FFFFFF, 26)
            "pianoblack" -> s(0xFFFFFFFF, 0xFFC9CDD2, 0xFFFFFFFF, 0xFF9AA2AA, 24)
            "deepsea" -> s(0xFFFFFFFF, 0xFFBFE3F2, 0xFFFFFFFF, 0x8848B0C8, 26)
            "winegloss" -> s(0xFFFFFFFF, 0xFFF1C9CF, 0xFFFFFFFF, 0x88E8A0AA, 26)
            "mossmetal" -> s(0xFFFFFFFF, 0xFFD5E2C8, 0xFFFFFFFF, 0xFFB8C9A6, 22)
            "violetglass" -> s(0xFFFFFFFF, 0xFFDCCFF2, 0xFFFFFFFF, 0x77C9B6F2, 26)
            "x_holynight" -> s(0xFFFFFFFF, 0xFFCFE0FF, 0xFFFFF3B0, 0xFFFFF3B0, 24)
            "x_bethlehem" -> s(0xFFFFF3D6, 0xFFE8CFA0, 0xFFFFC860, 0xFFFFC860, 24)
            "x_nativity" -> s(0xFFFFF3D6, 0xFFE3C98F, 0xFFFFE3A0, 0xFFD9A94E, 24)
            "x_tree" -> s(0xFFFFFFFF, 0xFFCFEBD8, 0xFFFFFFFF, 0xFFFFD23F, 24)
            "x_snow" -> s(0xFF22405A, 0xFF4A6E8A, 0xFF2C6FA8, 0xFFFFFFFF, 26)
            "x_candy" -> s(0xFFFFFFFF, 0xFFFFD6DC, 0xFFFFFFFF, 0xFF1F8A44, 22)
            "x_bells" -> s(0xFFFFE7A6, 0xFFE0C27A, 0xFFF2C14E, 0xFFF2C14E, 24)
            "x_fireplace" -> s(0xFFFFE1C2, 0xFFE0B08A, 0xFFFF8A1E, 0xFFFF8A1E, 20)
            "x_sleigh" -> s(0xFFFFFFFF, 0xFFC8D4FF, 0xFFFFE38A, 0xFF9AB4FF, 24)
            "x_church" -> s(0xFFFFFFFF, 0xFFD8CCF0, 0xFFFFD98A, 0xFFB49CFF, 24)
            "x_aussie" -> s(0xFF0E4A66, 0xFF2E6A86, 0xFF1F9FD1, 0xFFFFD23F, 24)
            "t_mai" -> s(0xFF8E1B1B, 0xFFA8502A, 0xFFFFB000, 0xFFFFB000, 26)
            "t_flowerboat" -> s(0xFFFFF6E0, 0xFFFFE0B0, 0xFFF28C28, 0xFFFFC23A, 24)
            "t_nguyenhue" -> s(0xFFFFE7A6, 0xFFE8C27A, 0xFFFFD21F, 0xFFE3262F, 24)
            "t_banhtet" -> s(0xFFF2EBC8, 0xFFC9D8A8, 0xFF9BD36A, 0xFF9BD36A, 22)
            "t_fruits" -> s(0xFFFFE7A6, 0xFFE8C27A, 0xFFE8C24A, 0xFFE8C24A, 24)
            "t_lixi" -> s(0xFFFFD25A, 0xFFFFE7A6, 0xFFFFD25A, 0xFFFFD25A, 22)
            "t_lion" -> s(0xFFFFE7A6, 0xFFE8C27A, 0xFFE3262F, 0xFFFF8A1E, 22)
            "t_fireworks" -> s(0xFFFFFFFF, 0xFFD0D4FF, 0xFFFFF3C4, 0xFFFFD23F, 24)
            "t_cholon" -> s(0xFFFFD98A, 0xFFE8B87A, 0xFFE3262F, 0xFFE3262F, 22)
            "t_aodai" -> s(0xFF8E0E1C, 0xFFA8502A, 0xFFC8102E, 0xFFFFD23F, 26)
            else -> null
        }
    }

    // ---------------- little drawing helpers ----------------
    private fun DrawScope.vg(vararg c: Long) = drawRect(Brush.verticalGradient(c.map { Color(it) }))
    private fun DrawScope.star5(c: Offset, r: Float, col: Color, inner: Float = 0.45f) {
        val p = Path(); for (k in 0 until 10) { val rr = if (k % 2 == 0) r else r * inner; val a = -PI / 2 + k * PI / 5
            val x = c.x + (rr * cos(a)).toFloat(); val y = c.y + (rr * sin(a)).toFloat(); if (k == 0) p.moveTo(x, y) else p.lineTo(x, y) }
        p.close(); drawPath(p, col)
    }
    private fun DrawScope.stars(n: Int, seed: Int, clock: Float, col: Color = Color.White, yMax: Float = size.height) {
        val r = Random(seed); repeat(n) { val x = r.nextFloat() * size.width; val y = r.nextFloat() * yMax; val ph = r.nextFloat() * 6f
            drawCircle(col.copy(alpha = (0.35f + 0.6f * abs(sin(clock * 1.3f + ph)))), r.nextFloat() * 1.6f + 0.6f, Offset(x, y)) }
    }
    private fun DrawScope.snow(n: Int, seed: Int, clock: Float, speed: Float = 14f) {
        val r = Random(seed); repeat(n) { val x0 = r.nextFloat() * size.width; val sp = speed * (0.6f + r.nextFloat()); val s = r.nextFloat() * 2.2f + 1f
            val y = (r.nextFloat() * size.height + clock * sp) % (size.height + 6f) - 3f; val x = x0 + sin(clock * 0.8f + x0) * 6f
            drawCircle(Color.White.copy(alpha = 0.55f + r.nextFloat() * 0.4f), s, Offset(x, y)) }
    }
    private fun DrawScope.tree(x: Float, y: Float, h: Float, col: Color) {
        for (k in 0 until 4) { val w = h * (0.26f + 0.16f * k); val top = y + k * h * 0.2f
            val p = Path().apply { moveTo(x, top); lineTo(x - w / 2, top + h * 0.32f); lineTo(x + w / 2, top + h * 0.32f); close() }; drawPath(p, col.copy(red = col.red * (1 - k * 0.06f))) }
        drawRect(Color(0xFF6B3E1E), Offset(x - h * 0.05f, y + h * 0.9f), Size(h * 0.1f, h * 0.12f))
    }
    private val bulbs = listOf(Color(0xFFFF4D4D), Color(0xFFFFD23F), Color(0xFF3BE36B), Color(0xFF4CB8D4), Color(0xFFFF8AD8))
    private fun DrawScope.bulb(c: Offset, k: Int, clock: Float, lv: FloatArray, r: Float = 3f) {
        val col = bulbs[k % bulbs.size]; val on = 0.45f + 0.55f * abs(sin(clock * 2.2f + k * 1.7f)) * (0.6f + lv.getOrElse(k % 24) { 0f })
        drawCircle(Brush.radialGradient(listOf(col.copy(alpha = on.coerceIn(0f, 1f)), Color.Transparent), c, r * 3.2f), r * 3.2f, c); drawCircle(col, r * 0.8f, c)
    }
    private fun DrawScope.maiFlower(c: Offset, s: Float, col: Color = Color(0xFFFFD21F)) {
        for (k in 0 until 5) { val a = k * 2 * PI / 5 - PI / 2; drawCircle(col, s * 0.5f, Offset(c.x + (cos(a) * s * 0.55f).toFloat(), c.y + (sin(a) * s * 0.55f).toFloat())) }
        drawCircle(Color(0xFFE07B00), s * 0.28f, c)
    }
    private fun DrawScope.maiBranch(x0: Float, y0: Float, dx: Float, dy: Float, seed: Int, scale: Float, clock: Float) {
        val r = Random(seed); val sway = sin(clock * 0.9f + seed) * 2f
        val p = Path().apply { moveTo(x0, y0); cubicTo(x0 + dx * 0.3f, y0 + dy * 0.6f, x0 + dx * 0.6f, y0 + dy * 0.2f, x0 + dx + sway, y0 + dy) }
        drawPath(p, Color(0xFF5A3418), style = Stroke(3.2f * scale, cap = StrokeCap.Round))
        val m = androidx.compose.ui.graphics.PathMeasure().apply { setPath(p, false) }
        for (k in 1..7) { val q = m.getPosition(m.length * k / 7.5f); maiFlower(Offset(q.x + r.nextFloat() * 8f - 4f, q.y + r.nextFloat() * 8f - 6f), 5.5f * scale * (0.8f + r.nextFloat() * 0.4f)) }
    }
    private fun DrawScope.petalsFall(n: Int, seed: Int, clock: Float, col: Color) {
        val r = Random(seed); repeat(n) { val x0 = r.nextFloat() * size.width; val sp = 10f + r.nextFloat() * 14f
            val y = (r.nextFloat() * size.height + clock * sp) % (size.height + 8f) - 4f
            rotate(clock * 60f + x0, Offset(x0 + sin(clock + x0) * 10f, y)) { drawOval(col, Offset(x0 + sin(clock + x0) * 10f - 3f, y - 1.6f), Size(6f, 3.2f)) } }
    }
    private fun DrawScope.lantern(c: Offset, s: Float, clock: Float, phase: Float = 0f) {
        rotate(sin(clock * 1.1f + phase) * 6f, Offset(c.x, c.y - s * 1.5f)) {
            drawLine(Color(0xFFFFD25A), Offset(c.x, c.y - s * 1.5f), Offset(c.x, c.y - s * 0.8f), 1f)
            drawCircle(Brush.radialGradient(listOf(Color(0x88FFB347), Color.Transparent), c, s * 1.8f), s * 1.8f, c)
            drawOval(Color(0xFFE3262F), Offset(c.x - s, c.y - s * 0.8f), Size(2 * s, 1.6f * s))
            drawRect(Color(0xFFFFD25A), Offset(c.x - s * 0.45f, c.y - s * 0.95f), Size(s * 0.9f, s * 0.22f)); drawRect(Color(0xFFFFD25A), Offset(c.x - s * 0.45f, c.y + s * 0.75f), Size(s * 0.9f, s * 0.22f))
            drawLine(Color(0xFFFFD25A), Offset(c.x, c.y + s * 0.97f), Offset(c.x, c.y + s * 1.6f), 1f)
        }
    }
    private fun DrawScope.firework(c: Offset, rr: Float, col: Color, k: Float) {
        val a = (1f - k).coerceIn(0f, 1f); for (j in 0 until 16) { val an = j * 2 * PI / 16
            val p0 = Offset(c.x + (cos(an) * rr * k * 0.4f).toFloat(), c.y + (sin(an) * rr * k * 0.4f).toFloat()); val p1 = Offset(c.x + (cos(an) * rr * k).toFloat(), c.y + (sin(an) * rr * k).toFloat())
            drawLine(col.copy(alpha = a), p0, p1, 1.6f, StrokeCap.Round); drawCircle(Color.White.copy(alpha = a), 1.3f, p1) }
    }
    private fun DrawScope.bell(c: Offset, s: Float, col: Color, swing: Float) = rotate(swing, Offset(c.x, c.y - s)) {
        val p = Path().apply { moveTo(c.x - s, c.y + s * 0.8f); cubicTo(c.x - s * 0.9f, c.y - s * 0.2f, c.x - s * 0.6f, c.y - s, c.x, c.y - s)
            cubicTo(c.x + s * 0.6f, c.y - s, c.x + s * 0.9f, c.y - s * 0.2f, c.x + s, c.y + s * 0.8f); close() }
        drawPath(p, col); drawCircle(col.copy(red = col.red * 0.7f, green = col.green * 0.7f, blue = col.blue * 0.7f), s * 0.22f, Offset(c.x, c.y + s * 0.95f))
        drawOval(Color.White.copy(alpha = 0.45f), Offset(c.x - s * 0.5f, c.y - s * 0.55f), Size(s * 0.3f, s * 0.7f))
    }

    /** Paints a 0.9.10 skin. Returns false if [key] isn't one of them. */
    fun paint(ds: DrawScope, clock: Float, key: String): Boolean = with(ds) {
        if (key !in KEYS) return false
        val w = size.width; val h = size.height
        val lv = Core.levels.value
        val bass = (lv.getOrElse(0) { 0f } + lv.getOrElse(1) { 0f } + lv.getOrElse(2) { 0f }) / 3f
        val pal = Core.palette.value.map { Color(it) }
        when (key) {
            "oneui" -> { vg(0xFF3E82F7, 0xFF2563D9); drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.18f), Color.Transparent), 0f, h * 0.5f)) }
            "nowbar" -> { vg(0xFF1C1D21, 0xFF0E0F12)
                val r = h * 0.3f; val c = Offset(h * 0.5f, h / 2); drawCircle(Brush.linearGradient(pal.ifEmpty { listOf(ORANGE, SKY) }), r, c); drawCircle(Color(0xFF0E0F12), r * 0.22f, c)
                for (i in 0 until 24) { val x = h + i * (w - h * 1.3f) / 24; val bh = h * 0.12f * (0.3f + lv.getOrElse(i) { 0f }); drawLine(Color.White.copy(alpha = 0.35f), Offset(x, h * 0.86f - bh), Offset(x, h * 0.86f), 2f, StrokeCap.Round) } }
            "frostcover" -> { val cs = pal.ifEmpty { listOf(Color(0xFF3B5A94), Color(0xFF7E57C2)) }
                drawRect(Brush.linearGradient(cs.map { it.copy(alpha = 1f) }, Offset.Zero, Offset(w, h))); drawRect(Color.White.copy(alpha = 0.16f))
                val r = Random(3); repeat(6) { drawCircle(Color.White.copy(alpha = 0.06f), h * (0.4f + r.nextFloat()), Offset(r.nextFloat() * w, r.nextFloat() * h)) } }
            "island" -> { drawRect(Color.Black) }
            "puffy" -> { vg(0xFFF4F1FB, 0xFFDAD3EE); drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.7f), Color.Transparent), 0f, h * 0.45f))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0x22000000)), h * 0.6f, h)) }
            "glowline" -> { vg(0xFF0B0E1E, 0xFF070812)
                val a = 0.35f + bass * 0.6f
                drawRoundRect(Brush.sweepGradient(listOf(Color(0xFF7DF9FF), Color(0xFFB388FF), Color(0xFFFF3DCB), Color(0xFF7DF9FF)), Offset(w / 2, h / 2)), Offset(3f, 3f), Size(w - 6f, h - 6f), CornerRadius(h * 0.3f), alpha = a, style = Stroke(5f)) }
            // 0.9.15 – 4 look 3D (tab K)
            "glass3d" -> { val cs = pal.ifEmpty { listOf(Color(0xFFFF7A59), Color(0xFF7A5CFF), Color(0xFF2EC5FF)) }
                vg(0xFF14122A, 0xFF1C1838)
                cs.take(3).forEachIndexed { i, c -> drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.55f), Color.Transparent), Offset(w * (0.15f + i * 0.35f + 0.05f * sin(clock * 0.3f + i)), h * (0.3f + i * 0.2f)), h * 1.1f), h * 1.1f, Offset(w * (0.15f + i * 0.35f), h * (0.3f + i * 0.2f))) }
                drawRoundRect(Color.White.copy(alpha = 0.14f), Offset(3f, 3f), Size(w - 6f, h - 6f), CornerRadius(h * 0.3f))
                drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.1f))), Offset(3f, 3f), Size(w - 6f, h - 6f), CornerRadius(h * 0.3f), style = Stroke(1.6f))
                drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), 0f, h * 0.45f)) }
            "soft3d" -> { vg(0xFFE6EAF0, 0xFFDDE2E9)
                drawRoundRect(Color(0x40FFFFFF), Offset(4f, 4f), Size(w - 8f, h * 0.5f), CornerRadius(h * 0.3f))
                drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.9f), Color.Transparent), 0f, h * 0.35f), Offset(2f, 2f), Size(w - 4f, h - 4f), CornerRadius(h * 0.3f), style = Stroke(3f))
                drawRoundRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0x33A0A8B4)), h * 0.6f, h), Offset(2f, 2f), Size(w - 4f, h - 4f), CornerRadius(h * 0.3f), style = Stroke(4f)) }
            "chrome3d" -> { vg(0xFF1A1F25, 0xFF0F1317)
                val sh = (clock * 0.08f) % 1f
                drawRoundRect(Brush.linearGradient(listOf(Color(0xFF5D646C), Color(0xFFF4F6F8), Color(0xFF8D949B), Color.White, Color(0xFF6F767D), Color(0xFFD9DDE1), Color(0xFF50565C)),
                    Offset(w * (sh - 0.5f), 0f), Offset(w * (sh + 0.5f), h)), Offset(2f, 2f), Size(w - 4f, h - 4f), CornerRadius(h * 0.25f), style = Stroke(5f))
                drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent), 0f, h * 0.4f)) }
            "amp3d" -> { drawRect(Brush.horizontalGradient(listOf(Color(0xFF3B2414), Color(0xFF6B4226), Color(0xFF5A361D), Color(0xFF6B4226), Color(0xFF3B2414))))
                val px = w * 0.03f; val pw = w * 0.94f; val py = h * 0.12f; val ph = h * 0.76f
                drawRoundRect(Color(0xFFBFC2C6), Offset(px, py), Size(pw, ph), CornerRadius(h * 0.12f))
                var x = px; while (x < px + pw) { drawLine(Color(0x22000000), Offset(x, py), Offset(x, py + ph)); x += 3f }
                drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent), py, py + ph * 0.4f), Offset(px, py), Size(pw, ph), CornerRadius(h * 0.12f))
                // two little VU meters on the right
                for (ch in 0..1) { val mx = px + pw * (0.70f + ch * 0.14f); val mw = pw * 0.12f; val my = py + ph * 0.18f; val mh = ph * 0.64f
                    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFFF3CF), Color(0xFFF0C66D)), my, my + mh), Offset(mx, my), Size(mw, mh), CornerRadius(4f))
                    val v = (if (ch == 0) (lv.getOrElse(2) { 0f } + lv.getOrElse(6) { 0f }) else (lv.getOrElse(3) { 0f } + lv.getOrElse(9) { 0f })) / 2f
                    val a = (-0.8f + v.coerceIn(0f, 1.05f) * 1.6f); val cx = mx + mw / 2; val cy = my + mh * 1.1f
                    drawLine(Color(0xFF111111), Offset(cx, cy), Offset(cx + sin(a) * mh * 0.95f, cy - cos(a) * mh * 0.95f), 2f) } }
            "smokeglass", "pianoblack", "deepsea", "winegloss", "mossmetal", "violetglass" -> {
                val (top, bot) = when (key) { "smokeglass" -> 0xFF3A3F46 to 0xFF121417; "pianoblack" -> 0xFF2A2C30 to 0xFF050506; "deepsea" -> 0xFF0E4A6B to 0xFF041E2E
                    "winegloss" -> 0xFF6E1A2A to 0xFF2A0710; "mossmetal" -> 0xFF4A5B3A to 0xFF1E2717; else -> 0xFF3D2F63 to 0xFF161026 }
                vg(top, bot)
                if (key == "mossmetal") { var x = 0f; while (x < w) { drawLine(Color(0x14FFFFFF), Offset(x, 0f), Offset(x, h)); x += 3f } }
                val glass = key.endsWith("glass")
                drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = if (glass) 0.30f else 0.42f), Color.White.copy(alpha = 0.04f)), 0f, h * 0.5f), Offset(4f, 3f), Size(w - 8f, h * 0.46f), CornerRadius(h * 0.3f))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)), h * 0.6f, h), Offset(0f, h * 0.6f), Size(w, h * 0.4f))
                drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f))), Offset(1.5f, 1.5f), Size(w - 3f, h - 3f), CornerRadius(h * 0.3f), style = Stroke(1.6f)) }
            "winamp" -> { vg(0xFF3A3D44, 0xFF23252A)
                drawRect(Color(0xFF000000), Offset(w * 0.04f, h * 0.12f), Size(w * 0.92f, h * 0.76f)); var y = h * 0.14f
                while (y < h * 0.86f) { drawLine(Color(0x1A7CFF6B), Offset(w * 0.04f, y), Offset(w * 0.96f, y)); y += 3f }
                for (i in 0 until 19) { val x = w * 0.62f + i * w * 0.017f; val bh = h * 0.5f * lv.getOrElse(i) { 0f }; drawRect(Color(0xFF7CFF6B).copy(alpha = 0.55f), Offset(x, h * 0.8f - bh), Size(w * 0.012f, bh)) } }

            // ---------------- Giáng Sinh ----------------
            "x_holynight" -> { vg(0xFF061A3A, 0xFF0B2E5C); stars(70, 1, clock, yMax = h * 0.8f)
                val c = Offset(w * 0.82f, h * 0.28f); drawCircle(Brush.radialGradient(listOf(Color(0xAAFFF6C8), Color.Transparent), c, h * 0.6f), h * 0.6f, c)
                star5(c, h * 0.12f * (1f + bass * 0.3f), Color(0xFFFFF3B0), 0.3f)
                val hill = Path().apply { moveTo(0f, h * 0.86f); cubicTo(w * 0.3f, h * 0.72f, w * 0.6f, h * 0.9f, w, h * 0.78f); lineTo(w, h); lineTo(0f, h); close() }; drawPath(hill, Color(0xFF081226))
                snow(30, 2, clock, 8f) }
            "x_nativity" -> {   // Tom's manger picture of the day, soft and dimmed, a wooden beam with fairy lights on top
                val ctx = Core.app; val img = ctx?.let { Nativity.soft(it, Nativity.today()) }
                if (img != null) drawImage(img, srcOffset = androidx.compose.ui.unit.IntOffset(0, (img.height * 0.3f).toInt()), srcSize = androidx.compose.ui.unit.IntSize(img.width, (img.height * 0.4f).toInt()),
                    dstSize = androidx.compose.ui.unit.IntSize(w.toInt(), h.toInt()))
                else vg(0xFF3A2312, 0xFF101A33)
                drawRect(Color(0x73000000))
                val beam = h * 0.16f; drawRect(Brush.verticalGradient(listOf(Color(0xFF6B4526), Color(0xFF3A2312)), 0f, beam), size = Size(w, beam))
                val n = (w / (h * 0.11f)).toInt().coerceIn(6, 30)
                for (k in 0 until n) { val f = (k + 0.5f) / n; val q = Offset(w * f, beam + sin(f * Math.PI.toFloat() * 2) * h * 0.03f + h * 0.02f); bulb(q, k, clock, lv, 2.4f) }
                star5(Offset(w * 0.92f, h * 0.45f), h * 0.08f * (1f + bass * 0.3f), Color(0xFFFFF3B0), 0.3f) }
            "x_bethlehem" -> { vg(0xFF1B1030, 0xFF3A2410); stars(30, 3, clock, yMax = h * 0.5f)
                star5(Offset(w * 0.5f, h * 0.14f), h * 0.07f, Color(0xFFFFE38A), 0.35f)
                val roof = Path().apply { moveTo(w * 0.3f, h * 0.48f); lineTo(w * 0.5f, h * 0.22f); lineTo(w * 0.7f, h * 0.48f); close() }; drawPath(roof, Color(0xFF4A2C12))
                drawRect(Color(0xFF2C1A0A), Offset(w * 0.33f, h * 0.47f), Size(w * 0.34f, h * 0.53f))
                val glow = 0.6f + 0.4f * abs(sin(clock * 1.5f)); val c = Offset(w * 0.5f, h * 0.85f)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFC860).copy(alpha = 0.8f * glow), Color.Transparent), c, h * 0.45f), h * 0.45f, c)
                for (x in listOf(w * 0.38f, w * 0.62f)) { drawRect(Color(0xFFFFF0C0), Offset(x - 2f, h * 0.76f), Size(4f, h * 0.12f)); drawCircle(Color(0xFFFFD060).copy(alpha = glow), 4f, Offset(x, h * 0.74f)) } }
            "x_tree" -> { vg(0xFF0D2B1E, 0xFF06140E); snow(18, 4, clock, 6f)
                for ((x, sc) in listOf(w * 0.12f to 0.9f, w * 0.88f to 0.75f)) { tree(x, h * (1f - sc * 0.95f), h * sc * 0.9f, Color(0xFF1F8A44)); star5(Offset(x, h * (1f - sc * 0.95f)), h * 0.05f, Color(0xFFFFD23F)) }
                val n = 26; for (k in 0 until n) { val x = w * k / (n - 1f); val y = h * 0.06f + sin(k * 0.55f) * h * 0.04f + h * 0.04f; bulb(Offset(x, y), k, clock, lv) } }
            "x_snow" -> { vg(0xFFDDEFFF, 0xFF9FC9EC)
                val hill = Path().apply { moveTo(0f, h * 0.78f); cubicTo(w * 0.3f, h * 0.66f, w * 0.65f, h * 0.86f, w, h * 0.72f); lineTo(w, h); lineTo(0f, h); close() }; drawPath(hill, Color.White)
                for ((x, sc) in listOf(w * 0.08f to 0.6f, w * 0.92f to 0.7f, w * 0.18f to 0.45f)) tree(x, h * (0.86f - sc), h * sc, Color(0xFF5E9C8A)); snow(45, 5, clock, 16f) }
            "x_candy" -> { vg(0xFF8E0E1C, 0xFF4A0710)
                var x = -h; while (x < w + h) { drawLine(Color.White.copy(alpha = 0.12f), Offset(x + (clock * 12f) % 44f, 0f), Offset(x - h + (clock * 12f) % 44f, h), 10f); x += 22f }
                val n = 22; for (k in 0 until n) bulb(Offset(w * k / (n - 1f), h * 0.94f), k + 2, clock, lv, 2.6f) }
            "x_bells" -> { vg(0xFF2A0B12, 0xFF14050A); stars(26, 7, clock, Color(0xFFFFD98A))
                val sw = sin(clock * 3f) * (8f + bass * 18f); bell(Offset(w * 0.85f, h * 0.45f), h * 0.2f, Color(0xFFF2C14E), sw); bell(Offset(w * 0.93f, h * 0.5f), h * 0.17f, Color(0xFFE8B33A), -sw)
                drawCircle(Color(0xFFC21F2E), h * 0.06f, Offset(w * 0.89f, h * 0.24f))
                for (k in 0 until 3) drawArc(Color(0xFFFFD98A).copy(alpha = (0.5f - k * 0.14f) * (0.5f + bass)), 200f, 140f, false, Offset(w * 0.89f - h * (0.35f + k * 0.12f), h * 0.45f - h * (0.35f + k * 0.12f)), Size(h * (0.7f + k * 0.24f), h * (0.7f + k * 0.24f)), style = Stroke(2f)) }
            "x_fireplace" -> { drawRect(Color(0xFF2B140C)); val bw = h * 0.22f; val bh = h * 0.12f
                var row = 0; var y = 0f; while (y < h) { var x = -(row % 2) * bw / 2; while (x < w) { drawRect(if ((row + (x / bw).toInt()) % 3 == 0) Color(0xFF8C3B29) else Color(0xFF7A3324), Offset(x + 1, y + 1), Size(bw - 2, bh - 2)); x += bw }; y += bh; row++ }
                val fx = w * 0.85f; drawRoundRect(Color(0xFF1A0A05), Offset(fx - h * 0.4f, h * 0.3f), Size(h * 0.8f, h * 0.7f), CornerRadius(h * 0.3f))
                for ((dx, hh, c) in listOf(Triple(0f, 0.5f, 0xFFFF8A1E), Triple(-0.13f, 0.36f, 0xFFFFB347), Triple(0.13f, 0.4f, 0xFFFF6A1E), Triple(0f, 0.28f, 0xFFFFE07A))) {
                    val fl = hh * (0.85f + 0.15f * sin(clock * 9f + dx * 20) + bass * 0.3f); val x = fx + dx * h
                    val p = Path().apply { moveTo(x - h * 0.12f, h); cubicTo(x - h * 0.14f, h - fl * h * 0.6f, x - h * 0.03f, h - fl * h * 0.8f, x, h - fl * h); cubicTo(x + h * 0.03f, h - fl * h * 0.8f, x + h * 0.14f, h - fl * h * 0.6f, x + h * 0.12f, h); close() }
                    drawPath(p, Color(c)) }
                drawRect(Brush.radialGradient(listOf(Color(0x55FF8A1E), Color.Transparent), Offset(fx, h), h * 1.4f)) }
            "x_sleigh" -> { vg(0xFF0B1440, 0xFF1E2E6E); stars(50, 8, clock)
                drawCircle(Color(0xFFF5F1D8), h * 0.18f, Offset(w * 0.86f, h * 0.3f)); drawCircle(Color(0xFF0F1A4E), h * 0.16f, Offset(w * 0.9f, h * 0.26f))
                val sx = (clock * 40f) % (w + h * 3f) - h * 1.5f; val sy = h * 0.45f + sin(clock * 1.2f) * h * 0.06f; val sil = Color(0xFF0A0F25)
                for (k in 0 until 3) { val x = sx - k * h * 0.32f; drawOval(sil, Offset(x, sy), Size(h * 0.22f, h * 0.1f)); drawLine(sil, Offset(x + h * 0.18f, sy), Offset(x + h * 0.24f, sy - h * 0.12f), 2f) }
                drawRoundRect(sil, Offset(sx + h * 0.3f, sy - h * 0.05f), Size(h * 0.36f, h * 0.14f), CornerRadius(5f))
                for (k in 0 until 20) drawCircle(Color(0xFFFFE38A).copy(alpha = 1f - k / 20f), 1.4f, Offset(sx + h * 0.66f + k * 4f, sy + k * 1.2f)) }
            "x_church" -> { vg(0xFF101A3C, 0xFF2A1A3A); stars(36, 10, clock, yMax = h * 0.6f); snow(20, 11, clock, 8f)
                val cx = w * 0.86f; drawRect(Color(0xFF1A1426), Offset(cx - h * 0.4f, h * 0.45f), Size(h * 0.8f, h * 0.55f))
                drawPath(Path().apply { moveTo(cx - h * 0.12f, h * 0.45f); lineTo(cx, h * 0.08f); lineTo(cx + h * 0.12f, h * 0.45f); close() }, Color(0xFF1A1426))
                drawRect(Color(0xFFE8D9A0), Offset(cx - 1.5f, h * 0.0f), Size(3f, h * 0.1f)); drawRect(Color(0xFFE8D9A0), Offset(cx - 6f, h * 0.03f), Size(12f, 3f))
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFE3262F), Color(0xFFFFD23F), Color(0xFF3B7DD8), Color(0xFF2BAA55)), h * 0.55f, h * 0.85f), Offset(cx - h * 0.1f, h * 0.55f), Size(h * 0.2f, h * 0.3f), CornerRadius(h * 0.1f), alpha = 0.7f + 0.3f * abs(sin(clock))) }
            "x_aussie" -> { drawRect(Brush.verticalGradient(listOf(Color(0xFF5EC3F0), Color(0xFFBDEBFF)), 0f, h * 0.55f), size = Size(w, h * 0.55f))
                drawRect(Color(0xFF1F9FD1), Offset(0f, h * 0.55f), Size(w, h * 0.2f)); drawRect(Color(0xFFF2D9A0), Offset(0f, h * 0.75f), Size(w, h * 0.25f))
                drawCircle(Color(0xFFFFE066), h * 0.12f, Offset(w * 0.12f, h * 0.22f))
                for (k in 0 until 4) { val x = (k * w / 3.5f + clock * 10f) % w; drawLine(Color.White.copy(alpha = 0.7f), Offset(x, h * 0.62f), Offset(x + w * 0.08f, h * 0.62f), 2f) }
                tree(w * 0.88f, h * 0.18f, h * 0.7f, Color(0xFF1F8A44)); star5(Offset(w * 0.88f, h * 0.18f), h * 0.05f, Color(0xFFFFD23F))
                for (k in 0 until 8) bulb(Offset(w * 0.88f + (if (k % 2 == 0) -1 else 1) * h * 0.04f * k * 0.5f, h * 0.28f + k * h * 0.07f), k, clock, lv, 2.4f) }

            // ---------------- Tết miền Nam ----------------
            "t_mai" -> { vg(0xFFFFF4D6, 0xFFFFD98C); maiBranch(-6f, h * 0.1f, w * 0.38f, h * 0.35f, 1, h / 110f, clock); maiBranch(w + 6f, h * 0.05f, -w * 0.32f, h * 0.45f, 2, h / 120f, clock)
                petalsFall(14, 3, clock, Color(0xFFFFD21F)) }
            "t_flowerboat" -> { drawRect(Brush.verticalGradient(listOf(Color(0xFFFFB45E), Color(0xFFFFE1A8)), 0f, h * 0.55f), size = Size(w, h * 0.55f))
                drawRect(Brush.verticalGradient(listOf(Color(0xFF5C8F9E), Color(0xFF2E5E6E)), h * 0.55f, h), Offset(0f, h * 0.55f), Size(w, h * 0.45f))
                drawCircle(Color(0xFFFFF0C0).copy(alpha = 0.85f), h * 0.12f, Offset(w * 0.5f, h * 0.5f))
                for ((bx, sc) in listOf(w * 0.05f to 1f, w * 0.62f to 1.1f)) { val x = bx + sin(clock * 0.6f + bx) * 6f; val y = h * 0.78f + sin(clock * 1.3f + bx) * 2f; val s = h / 120f * sc
                    drawPath(Path().apply { moveTo(x, y); lineTo(x + 95 * s, y); lineTo(x + 80 * s, y + 16 * s); lineTo(x + 12 * s, y + 16 * s); close() }, Color(0xFF5A3418))
                    listOf(0xFFFFD21F, 0xFFFF8C1A, 0xFFFFD21F, 0xFFF05A28, 0xFFFFE45E).forEachIndexed { j, cc -> drawCircle(Color(cc), 8 * s, Offset(x + 12 * s + j * 16 * s, y - 6 * s)) } } }
            "t_nguyenhue" -> { vg(0xFF160B2E, 0xFF3A0F1A); stars(16, 13, clock, yMax = h * 0.4f)
                drawRect(Color(0xFF2A1838), Offset(0f, h * 0.25f), Size(w * 0.08f, h)); drawRect(Color(0xFF2A1838), Offset(w * 0.92f, h * 0.15f), Size(w * 0.08f, h))
                val n = 7; for (k in 0 until n) lantern(Offset(w * (0.12f + k * 0.76f / (n - 1)), h * 0.22f), h * 0.07f, clock, k.toFloat())
                for (k in 0 until 28) maiFlower(Offset(w * k / 27f, h * 0.92f + sin(k * 1.3f) * h * 0.03f), h * 0.035f, if (k % 2 == 0) Color(0xFFFFD21F) else Color(0xFFFF7A2E)) }
            "t_banhtet" -> { vg(0xFF2F6B2A, 0xFF173A14); var x = -h; while (x < w) { drawLine(Color(0x339BD36A), Offset(x, 0f), Offset(x + h * 0.6f, h), 18f); x += 55f }
                val px = w * 0.84f; drawRoundRect(Color(0xFF5B5B5B), Offset(px - h * 0.35f, h * 0.55f), Size(h * 0.7f, h * 0.45f), CornerRadius(8f))
                val r = Random(14); repeat(6) { k -> val yy = h * 0.5f - ((clock * 10f + k * 9f) % (h * 0.5f)); drawOval(Color.White.copy(alpha = 0.3f * (yy / h + 0.2f)), Offset(px + r.nextFloat() * 30f - 25f, yy), Size(24f, 14f)) }
                for (bx in listOf(w * 0.08f, w * 0.15f)) { drawRoundRect(Color(0xFF3E8E2E), Offset(bx, h * 0.45f), Size(h * 0.16f, h * 0.38f), CornerRadius(h * 0.07f))
                    for (j in 0 until 3) drawRect(Color(0xFFC9B27A), Offset(bx, h * (0.52f + j * 0.1f)), Size(h * 0.16f, 2.5f)) } }
            "t_fruits" -> { vg(0xFF8E1B1B, 0xFF4A0A0A); maiBranch(w + 4f, h * 0.02f, -w * 0.25f, h * 0.3f, 15, h / 130f, clock)
                val cx = w * 0.82f; drawOval(Color(0xFFC9A227), Offset(cx - h * 0.5f, h * 0.78f), Size(h, h * 0.2f))
                for ((dx, dy, rr, c) in listOf(listOf(-0.25f, 0.68f, 0.16f, 0xFF8DC26F), listOf(0f, 0.6f, 0.18f, 0xFF6E4A2E), listOf(0.22f, 0.7f, 0.14f, 0xFFF28C28), listOf(-0.38f, 0.76f, 0.1f, 0xFFE3C93A), listOf(0.36f, 0.78f, 0.09f, 0xFFE14B3B)))
                    drawCircle(Color((c as Number).toLong()), (rr as Float) * h, Offset(cx + (dx as Float) * h, (dy as Float) * h)) }
            "t_lixi" -> { vg(0xFFC8102E, 0xFF7A0A1A)
                for (k in 0 until 26) drawCircle(Color(0x22FFD98A), h * 0.12f, Offset((k % 9) * w / 8f + ((k / 9) % 2) * w / 16f, (k / 9) * h * 0.4f), style = Stroke(1f))
                for (k in 0 until 4) { val x = w * (0.6f + k * 0.1f); val y = h * 0.5f + sin(clock * 1.4f + k) * h * 0.06f; rotate(-12f + k * 8f + sin(clock + k) * 3f, Offset(x, y)) {
                    drawRoundRect(Color(0xFFE3262F), Offset(x - h * 0.13f, y - h * 0.2f), Size(h * 0.26f, h * 0.4f), CornerRadius(4f))
                    drawPath(Path().apply { moveTo(x - h * 0.13f, y - h * 0.2f); lineTo(x, y - h * 0.08f); lineTo(x + h * 0.13f, y - h * 0.2f); close() }, Color(0xFFB3001B))
                    drawCircle(Color(0xFFFFD25A), h * 0.05f, Offset(x, y + h * 0.04f)) } } }
            "t_lion" -> { vg(0xFF3A0E12, 0xFF160406); val r = Random(16)
                repeat(40) { val x = r.nextFloat() * w; val y = (r.nextFloat() * h + clock * (14f + r.nextFloat() * 10f)) % h; drawRect(listOf(Color(0xFFE3262F), Color(0xFFFFD23F), Color(0xFFFF8A1E))[it % 3], Offset(x, y), Size(3f, 6f)) }
                val cx = w * 0.84f; val cy = h * 0.52f; val bob = sin(clock * 5f) * h * 0.03f * (0.4f + bass * 1.6f)
                rotate(sin(clock * 3f) * 8f * (0.3f + bass), Offset(cx, cy)) {
                    drawOval(Color(0xFFE3262F), Offset(cx - h * 0.36f, cy - h * 0.3f + bob), Size(h * 0.72f, h * 0.6f)); drawOval(Color(0xFFFFD23F), Offset(cx - h * 0.28f, cy - h * 0.12f + bob), Size(h * 0.56f, h * 0.38f))
                    for (s in listOf(-1, 1)) { drawCircle(Color.White, h * 0.075f, Offset(cx + s * h * 0.13f, cy - h * 0.08f + bob)); drawCircle(Color(0xFF111111), h * 0.035f, Offset(cx + s * h * 0.12f, cy - h * 0.07f + bob)) }
                    drawCircle(Color(0xFF2BAA55), h * 0.05f, Offset(cx, cy - h * 0.33f + bob)); drawLine(Color.White, Offset(cx - h * 0.15f, cy + h * 0.1f + bob), Offset(cx + h * 0.15f, cy + h * 0.1f + bob), 4f, StrokeCap.Round) }
                drawOval(Color(0xFF7A3B1A), Offset(w * 0.04f, h * 0.7f), Size(h * 0.3f, h * 0.2f)); drawOval(Color(0xFFC9A06A), Offset(w * 0.04f, h * 0.68f), Size(h * 0.3f, h * 0.1f)) }
            "t_fireworks" -> { vg(0xFF05061A, 0xFF14102E)
                val cols = listOf(Color(0xFFFFD23F), Color(0xFFFF4D6D), Color(0xFF4CB8D4), Color(0xFF3BE36B))
                for (k in 0 until 5) { val cyc = ((clock * 0.45f + k * 0.23f) % 1f); val rnd = Random(k * 31 + ((clock * 0.45f + k * 0.23f).toInt()))
                    firework(Offset(w * (0.1f + rnd.nextFloat() * 0.8f), h * (0.2f + rnd.nextFloat() * 0.4f)), h * (0.25f + bass * 0.2f), cols[k % 4], cyc) }
                drawRect(Color(0xFF0A0A16), Offset(0f, h * 0.84f), Size(w, h * 0.16f)); for (k in 0 until 9) drawRect(Color(0xFF0A0A16), Offset(w * k / 9f, h * (0.84f - 0.08f - (k % 3) * 0.05f)), Size(w / 11f, h * 0.2f)) }
            "t_cholon" -> { vg(0xFF3A0A0A, 0xFF170404)
                for (row in 0 until 2) { val y = h * (0.22f + row * 0.4f); drawLine(Color(0x99FFD25A), Offset(0f, y - h * 0.12f), Offset(w, y - h * 0.08f), 1f)
                    val n = 9; for (k in 0 until n) lantern(Offset(w * (k + 0.5f + row * 0.5f) / n, y), h * 0.065f, clock, (k + row).toFloat()) } }
            "t_aodai" -> { vg(0xFFF7E3A8, 0xFFE9B949)
                for (k in 0 until 8) { val x = w * k / 7.5f; val y = h * (0.2f + (k % 2) * 0.45f); drawArc(Color(0x55C8102E), 0f, 270f, false, Offset(x, y), Size(h * 0.22f, h * 0.22f), style = Stroke(2f)) }
                val cx = w * 0.86f; val sway = sin(clock * 1.2f) * 3f
                drawPath(Path().apply { moveTo(cx - h * 0.07f, h * 0.1f); lineTo(cx + h * 0.07f, h * 0.1f); lineTo(cx + h * 0.11f, h * 0.45f); lineTo(cx + h * 0.2f + sway, h); lineTo(cx - h * 0.2f + sway, h); lineTo(cx - h * 0.11f, h * 0.45f); close() }, Color(0xFFC8102E))
                drawRect(Color(0xFFFFD23F), Offset(cx - h * 0.06f, h * 0.05f), Size(h * 0.12f, h * 0.06f))
                for (k in 0 until 4) maiFlower(Offset(cx + (k % 2 - 0.5f) * h * 0.05f, h * (0.25f + k * 0.16f)), h * 0.03f)
                maiBranch(-6f, h * 0.7f, w * 0.25f, -h * 0.4f, 17, h / 140f, clock); petalsFall(8, 18, clock, Color(0xFFFFD21F)) }
        }
        true
    }

    /** Border for the 0.9.10 skins that need one (Now Bar has none, Đảo Động is a black island). */
    fun border(ds: DrawScope, key: String, radiusPx: Float, clock: Float): Boolean = with(ds) {
        when (key) {
            "glowline" -> { for ((wd, a) in listOf(10f to 0.15f, 5f to 0.35f, 2f to 1f)) drawRoundRect(Brush.sweepGradient(listOf(Color(0xFF7DF9FF), Color(0xFFB388FF), Color(0xFFFF3DCB), Color(0xFF7DF9FF))), Offset(2f, 2f), Size(size.width - 4f, size.height - 4f), CornerRadius(radiusPx), alpha = a, style = Stroke(wd)); true }
            "x_tree", "x_candy", "x_aussie" -> { val n = ((size.width + size.height) * 2 / 26f).toInt().coerceAtLeast(12)
                val p = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(2f, 2f, size.width - 2f, size.height - 2f, CornerRadius(radiusPx))) }
                val m = androidx.compose.ui.graphics.PathMeasure().apply { setPath(p, true) }
                for (k in 0 until n) { val q = m.getPosition(m.length * k / n); bulb(q, k, clock, Core.levels.value, 2.2f) }; true }
            "nowbar", "island" -> true
            else -> false
        }
    }
}
