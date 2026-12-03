package com.tomstechsolutions.jukebox.ui

import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.tomstechsolutions.jukebox.Prefs
import com.tomstechsolutions.jukebox.playback.Core
import com.tomstechsolutions.jukebox.t
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/** 0.9.7 skins (same as the Windows app art/skins2.py): 14 new skins with their own edge light and LCD colour,
 *  skins that follow the time of day, and skins Tom makes himself (Tự Làm Skin). */
object SkinArt2 {
    val KEYS = listOf("hifi", "nixie", "lcdgreen", "radio", "boombox", "turntable", "dash", "hud", "synth", "holo", "titan", "xacu", "lua", "gachbong")
    private val NAMES = mapOf(
        "hifi" to ("Hi-Fi Amplifier" to "Ampli Hi-Fi"), "nixie" to ("Nixie Tubes" to "Đèn Nixie"), "lcdgreen" to ("Green LCD" to "LCD Xanh Lá"),
        "radio" to ("Old Wooden Radio" to "Đài Radio Gỗ Xưa"), "boombox" to ("Boombox 80s" to "Boombox 80"), "turntable" to ("Turntable" to "Đầu Đĩa Than"),
        "dash" to ("Car Dashboard" to "Bảng Đồng Hồ Xe"), "hud" to ("Spaceship HUD" to "Màn Hình Phi Thuyền"), "synth" to ("Synthwave 80s" to "Synthwave 80"),
        "holo" to ("Hologram" to "Hologram Óng Ánh"), "titan" to ("Titanium / Granite" to "Titan / Đá Granite"),
        "xacu" to ("Mother-of-Pearl Inlay" to "Khảm Xà Cừ"), "lua" to ("Hà Đông Silk" to "Lụa Hà Đông"), "gachbong" to ("Saigon Patterned Tiles" to "Gạch Bông Sài Gòn"),
    )
    val EDGE = mapOf("hifi" to 45, "nixie" to 7, "lcdgreen" to 37, "radio" to 46, "boombox" to 17, "turntable" to 3, "dash" to 4, "hud" to 21,
        "synth" to 48, "holo" to 2, "titan" to 50, "xacu" to 31, "lua" to 44, "gachbong" to 29)
    val LCD = listOf(Triple("auto", "Follow Skin", "Theo Skin"), Triple("teal", "Teal", "Xanh Ngọc"), Triple("amber", "Amber", "Hổ Phách"),
        Triple("green", "Green", "Xanh Lá"), Triple("red", "Red", "Đỏ"), Triple("blue", "Blue", "Xanh Dương"), Triple("white", "White", "Trắng"))
    private val LCD_COL = mapOf("teal" to 0xFF7EE3C1, "amber" to 0xFFFFB347, "green" to 0xFF9BE15D, "red" to 0xFFFF5A4E, "blue" to 0xFF5AB4FF, "white" to 0xFFF2F6F8)
    private val SKIN_LCD = mapOf("hifi" to "amber", "nixie" to "amber", "lcdgreen" to "green", "radio" to "amber", "boombox" to "red", "turntable" to "amber",
        "dash" to "red", "hud" to "teal", "synth" to "blue", "holo" to "white", "titan" to "white", "xacu" to "teal", "lua" to "amber", "gachbong" to "teal")
    private val SKIN_INK = mapOf("lcdgreen" to 0xFF1F2A10, "holo" to 0xFF2A2F45, "gachbong" to 0xFF1E4F58, "lua" to 0xFF7A1424, "hifi" to 0xFFB8560E)

    fun name(k: String): String = NAMES[k]?.let { t(it.first, it.second) } ?: customGet(k)?.optString("name", t("My Skin", "Skin Của Tom")) ?: k

    fun effective(key: String): String {
        if (!Prefs.skinAuto.value) return key
        val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return if (h >= Prefs.skinDayFrom.value && h < Prefs.skinNightFrom.value) Prefs.skinDay.value else Prefs.skinNight.value
    }

    fun edge(key: String): Int? = EDGE[key] ?: SkinArt3.EDGE[key] ?: customGet(key)?.optInt("edge", 0)

    fun customs(): List<JSONObject> = try {
        val a = JSONArray(Prefs.customSkins.value); (0 until a.length()).map { a.getJSONObject(it) }
    } catch (e: Exception) { emptyList() }

    fun customGet(key: String): JSONObject? = if (!key.startsWith("c:")) null else key.substring(2).toIntOrNull()?.let { customs().getOrNull(it) }

    fun customSave(index: Int?, o: JSONObject): String {
        val list = customs().toMutableList()
        val i = if (index == null || index >= list.size) { list += o; list.size - 1 } else { list[index] = o; index }
        Prefs.customSkins.value = JSONArray(list).toString()
        return "c:$i"
    }

    fun customDelete(i: Int) {
        val list = customs().toMutableList(); if (i in list.indices) { list.removeAt(i); Prefs.customSkins.value = JSONArray(list).toString() }
    }

    fun lcdColour(key: String): Color {
        var sel = Prefs.lcdColour.value
        if (sel == "auto") {
            customGet(key)?.let { if (it.has("lcd")) return Color(it.getLong("lcd").toInt()) }
            SKIN_INK[key]?.let { return Color(it) }
            sel = SKIN_LCD[key] ?: "teal"
        }
        return Color(LCD_COL[sel] ?: 0xFF7EE3C1)
    }

    /** true when the time digits should take the LCD colour */
    fun lcdActive(key: String) = Prefs.lcdColour.value != "auto" || key in KEYS || key.startsWith("c:")

    fun style(key: String): SkinStyle? {
        fun s(text: Long, sub: Long, btn: Long, border: Long, r: Int?) = SkinStyle(Color(text), Color(sub), Color(btn), Color(border), r?.dp)
        return when (key) {
            "hifi" -> s(0xFF1C1C1C, 0xFF4A4A4A, 0xFF1C1C1C, 0xFF8C9096, 14)
            "nixie" -> s(0xFFFFB347, 0xFFCC8A3A, 0xFFFFB347, 0xFF3A2A1A, 16)
            "lcdgreen" -> s(0xFF1F2A10, 0xFF3C4A22, 0xFF1F2A10, 0xFF59663A, 18)
            "radio" -> s(0xFFF6E2B8, 0xFFD9BE8A, 0xFFF6E2B8, 0xFF2A160A, 22)
            "boombox" -> s(0xFFFFFFFF, 0xFFCFCFCF, 0xFFFFFFFF, 0xFF0E0E0E, 12)
            "turntable" -> s(0xFFFCEBD0, 0xFFE0C7A0, 0xFFFCEBD0, 0xFF2A1A0B, 18)
            "dash" -> s(0xFFFF6A5A, 0xFFB0473C, 0xFFFF6A5A, 0xFF2A0E0E, 20)
            "hud" -> s(0xFF8CF2FF, 0xFF4FA9B8, 0xFF8CF2FF, 0xFF2AD4FF, 10)
            "synth" -> s(0xFFFFFFFF, 0xFFFFB3E6, 0xFFFFE066, 0xFFFF3DCB, 16)
            "holo" -> s(0xFF1E2333, 0xFF4A5068, 0xFF1E2333, 0xAAFFFFFF, null)
            "titan" -> s(0xFFFFFFFF, 0xFFC9CED4, 0xFFFFFFFF, 0xFF5C6268, 14)
            "xacu" -> s(0xFFF5F0E6, 0xFFCFC6B2, 0xFFF5F0E6, 0xFF8C7A5A, 20)
            "lua" -> s(0xFF5A1020, 0xFF8A3A4A, 0xFF5A1020, 0xFFC9A227, 22)
            "gachbong" -> s(0xFF1E2A33, 0xFF3D4D58, 0xFF1E2A33, 0xFF2C6E7A, 16)
            else -> customGet(key)?.let { o ->
                val txt = Color(o.optLong("text", 0xFFFFFFFF).toInt())
                SkinStyle(txt, txt.copy(alpha = 0.75f), Color(o.optLong("btn", 0xFFFFFFFF).toInt()), Color(o.optLong("border", 0x40FFFFFF).toInt()), null)
            }
        }
    }

    private val imgCache = HashMap<String, ImageBitmap?>()
    private fun image(path: String): ImageBitmap? = imgCache.getOrPut(path) {
        try { BitmapFactory.decodeFile(path)?.asImageBitmap() } catch (e: Exception) { null }
    }

    /** Paints one of the 0.9.7 skins (or a custom one). Returns false if [key] isn't one of them. */
    fun paint(ds: DrawScope, clock: Float, key: String): Boolean = with(ds) {
        val w = size.width; val h = size.height
        val lv = Core.levels.value.toList()
        fun vg(vararg c: Long) = drawRect(Brush.verticalGradient(c.map { Color(it) }))
        fun gloss(k: Float = 0.3f) = drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = k), Color.Transparent), 0f, h * 0.45f))
        fun C(x: Long) = Color(x)
        when (key) {
            "hifi" -> {
                vg(0xFFE4E6E9, 0xFFBFC3C8, 0xFFD3D6DA)
                val r = Random(2); var y = 0f; while (y < h) { drawLine(Color.White.copy(alpha = r.nextFloat() * 0.25f), Offset(0f, y), Offset(w, y)); y += 2f }
                for (i in 0 until 2) {
                    val rr = h * 0.28f; val cx = w - h * (0.95f - i * 0.55f) * 0.9f; val cy = h * 0.62f
                    drawRoundRect(C(0xFFFFE9B0), Offset(cx - rr * 1.1f, cy - rr * 0.95f), Size(rr * 2.2f, rr * 1.3f), CornerRadius(4f))
                    drawArc(C(0x99000000), 205f, 130f, false, Offset(cx - rr, cy - rr * 0.75f), Size(rr * 2, rr * 2), style = Stroke(1f))
                    val v = (lv.drop(i * 3).take(4).average().toFloat() * 1.4f).coerceIn(0f, 1f); val a = Math.toRadians((205 + 130 * v).toDouble())
                    drawLine(C(0xFFB0261E), Offset(cx, cy + rr * 0.25f), Offset(cx + cos(a).toFloat() * rr * 0.95f, cy + rr * 0.25f + sin(a).toFloat() * rr * 0.95f), 1.6f * density)
                }
                gloss(0.25f)
            }
            "nixie" -> {
                vg(0xFF1A1512, 0xFF0B0907)
                for (k in 0 until 6) drawRoundRect(C(0x22FFB347), Offset(w * (0.08f + k * 0.035f), h * 0.18f), Size(w * 0.028f, h * 0.5f), CornerRadius(w * 0.014f))
                val glow = 0.15f + lv.take(4).average().toFloat() * 0.25f
                drawRect(Brush.radialGradient(listOf(C(0xFFFF8A2A).copy(alpha = glow), Color.Transparent), Offset(w * 0.2f, h * 0.45f), h))
            }
            "lcdgreen" -> { vg(0xFFB9C98E, 0xFF9FB070); var x = 0f; while (x < w) { drawLine(C(0x0A000000), Offset(x, 0f), Offset(x, h)); x += 3f }
                drawRect(Brush.verticalGradient(listOf(C(0x30FFFFFF), Color.Transparent), 0f, h * 0.3f)) }
            "radio" -> {
                vg(0xFF7A4A24, 0xFF4E2C12)
                val cl = Offset(w * 0.62f, h * 0.12f); val cs = Size(w * 0.34f, h * 0.56f)
                drawRoundRect(C(0xFFC9B48A), cl, cs, CornerRadius(10f))
                var k = 0f; while (k < cs.width) { drawLine(C(0x22000000), Offset(cl.x + k, cl.y), Offset(cl.x + k, cl.y + cs.height)); k += 4f }
                k = 0f; while (k < cs.height) { drawLine(C(0x18000000), Offset(cl.x, cl.y + k), Offset(cl.x + cs.width, cl.y + k)); k += 4f }
                val dy = h * 0.84f
                drawRoundRect(C(0xFFF3E2B0), Offset(w * 0.05f, dy - 6f), Size(w * 0.9f, 12f), CornerRadius(6f))
                val px = w * 0.07f + ((clock * 0.01f) % 1f) * w * 0.86f
                drawLine(C(0xFFD0201A), Offset(px, dy - 7f), Offset(px, dy + 7f), 2f * density)
                gloss(0.18f)
            }
            "boombox" -> {
                vg(0xFF2B2B2B, 0xFF121212); val b = lv.take(3).average().toFloat()
                for (cx in listOf(w * 0.1f, w * 0.9f)) { val c = Offset(cx, h * 0.5f); val rr = h * 0.36f
                    drawCircle(C(0xFF0A0A0A), rr, c); drawCircle(C(0xFF3A3A3A), rr, c, style = Stroke(3f)); drawCircle(C(0xFF1E1E1E), rr * (0.55f + b * 0.12f), c); drawCircle(C(0xFF555555), rr * 0.18f, c) }
            }
            "turntable" -> {
                drawRect(Brush.linearGradient(listOf(C(0xFF8A5A2E), C(0xFF5A3618), C(0xFF7A4A24)), Offset.Zero, Offset(w, h)))
                val c = Offset(w - h * 0.55f, h * 0.5f); val rr = h * 0.44f
                drawCircle(C(0xFF111111), rr, c)
                rotate(if (Core.playing.value) clock * 200f else 0f, c) {
                    for (k in 0 until 6) drawCircle(C(0x22FFFFFF), rr * (0.45f + k * 0.09f), c, style = Stroke(0.6f))
                    drawCircle(C(0xFFC9302C), rr * 0.3f, c); drawCircle(C(0x55FFFFFF), rr * 0.05f, Offset(c.x + rr * 0.15f, c.y))
                }
                drawLine(C(0xFFD0D0D0), Offset(c.x + rr, c.y - rr * 0.9f), Offset(c.x + rr * 0.35f, c.y + rr * 0.1f), 2.5f * density)
                gloss(0.15f)
            }
            "dash" -> {
                vg(0xFF120808, 0xFF060303)
                val c = Offset(w - h * 0.55f, h * 0.58f); val rr = h * 0.4f
                drawArc(C(0x55FF3B30), 150f, 240f, false, Offset(c.x - rr, c.y - rr), Size(rr * 2, rr * 2), style = Stroke(2f))
                for (k in 0 until 13) { val a = Math.toRadians((150 + k * 20).toDouble())
                    drawLine(C(0xAAFF5A4E), Offset(c.x + cos(a).toFloat() * rr * 0.82f, c.y + sin(a).toFloat() * rr * 0.82f), Offset(c.x + cos(a).toFloat() * rr, c.y + sin(a).toFloat() * rr), if (k % 2 == 1) 1.5f else 2.5f) }
                val vol = (0.15f + lv.take(4).average().toFloat() * 1.1f).coerceIn(0f, 1f); val a = Math.toRadians((150 + 240 * vol).toDouble())
                drawLine(C(0xFFFF3B30), c, Offset(c.x + cos(a).toFloat() * rr * 0.9f, c.y + sin(a).toFloat() * rr * 0.9f), 2.5f * density)
                drawRect(Brush.radialGradient(listOf(C(0x33FF3B30), Color.Transparent), c, rr * 1.4f))
            }
            "hud" -> {
                vg(0xFF04121A, 0xFF020A10)
                val g = C(0x152AD4FF); var x = 0f; while (x < w) { drawLine(g, Offset(x, 0f), Offset(x, h)); x += 16f * density }
                var y = 0f; while (y < h) { drawLine(g, Offset(0f, y), Offset(w, y)); y += 16f * density }
                val k = 20f * density; val c = C(0xFF2AD4FF); val m = 6f * density
                drawLine(c, Offset(m, m), Offset(m + k, m), 1.5f * density); drawLine(c, Offset(m, m), Offset(m, m + k), 1.5f * density)
                drawLine(c, Offset(w - m, h - m), Offset(w - m - k, h - m), 1.5f * density); drawLine(c, Offset(w - m, h - m), Offset(w - m, h - m - k), 1.5f * density)
                val sy = (clock * 40f * density) % h; drawLine(C(0x552AD4FF), Offset(0f, sy), Offset(w, sy), 1f)
            }
            "synth" -> {
                vg(0xFF1A0633, 0xFF3A0A4A, 0xFF120322)
                val sun = Offset(w * 0.78f, h * 0.62f); val rr = h * 0.42f
                drawCircle(Brush.verticalGradient(listOf(C(0xFFFFE066), C(0xFFFF3DCB)), sun.y - rr, sun.y + rr), rr, sun)
                for (k in 0 until 5) drawRect(C(0xFF1A0633), Offset(sun.x - rr, sun.y + rr * (0.1f + k * 0.18f)), Size(rr * 2, 2f + k))
                val hz = h * 0.72f
                for (k in 0 until 12) { val x = w * k / 11f; drawLine(C(0x88FF3DCB), Offset(w / 2 + (x - w / 2) * 0.2f, hz), Offset(x, h), 1f) }
                val off = (clock * 12f) % 10f
                for (k in 0 until 6) { val y = hz + (k * 10 + off) * (1 + k * 0.4f) * 0.35f * density; if (y < h) drawLine(C(0x88FF3DCB), Offset(0f, y), Offset(w, y), 1f) }
            }
            "holo" -> {
                val sh = clock * 0.15f
                drawRect(Brush.linearGradient(List(7) { Color.hsv((((sh + it / 6f) % 1f) * 360f), 0.35f, 1f) }, Offset.Zero, Offset(w, h)))
                drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent, Color.White.copy(alpha = 0.3f), Color.Transparent), Offset.Zero, Offset(w, h)))
            }
            "titan" -> {
                if (Prefs.titanType.value == 1) { vg(0xFF2A2A2C, 0xFF151516); val r = Random(11)
                    repeat(700) { drawCircle(listOf(C(0x22FFFFFF), C(0x33000000), C(0x18C9A227))[r.nextInt(3)], 0.6f + r.nextFloat() * 1.6f, Offset(r.nextFloat() * w, r.nextFloat() * h)) }
                } else {
                    drawRect(Brush.linearGradient(listOf(C(0xFF6E737A), C(0xFF3E4248), C(0xFF5A5F66), C(0xFF2E3136)), Offset.Zero, Offset(w, h)))
                    val r = Random(12); var y = 0f; while (y < h) { drawLine(Color.White.copy(alpha = r.nextFloat() * 0.06f), Offset(0f, y), Offset(w, y)); y += 2f }
                }
                gloss(0.12f)
            }
            "xacu" -> {
                vg(0xFF1A1210, 0xFF0B0706); val r = Random(21)
                for (k in 0 until 9) { val cx = r.nextFloat() * w; val cy = r.nextFloat() * h; val s = (6 + r.nextFloat() * 14) * density
                    val pc = Color.hsv(((clock * 20 + k * 40) % 360f), 0.25f, 1f).copy(alpha = 0.55f)
                    for (j in 0 until 5) { val a = Math.toRadians((j * 72 + k * 10).toDouble())
                        drawOval(pc, Offset(cx + cos(a).toFloat() * s * 0.6f - s * 0.35f, cy + sin(a).toFloat() * s * 0.6f - s * 0.2f), Size(s * 0.7f, s * 0.4f)) }
                    drawCircle(C(0xAAF5F0E6), s * 0.18f, Offset(cx, cy)) }
                gloss(0.15f)
            }
            "lua" -> {
                vg(0xFFF4D9B0, 0xFFE8C48A)
                for (k in 0 until 8) { val p = Path(); for (i in 0..40) { val x = w * i / 40f; val y = h * (k / 8f) + sin(x * 0.03f / density + k + clock * 0.4f) * h * 0.04f; if (i == 0) p.moveTo(x, y) else p.lineTo(x, y) }
                    drawPath(p, C(0x14FFFFFF), style = Stroke(h * 0.06f)) }
                val r = Random(8)
                repeat(10) { val cx = r.nextFloat() * w; val cy = r.nextFloat() * h; val s = (5 + r.nextFloat() * 6) * density
                    for (j in 0 until 4) { val a = Math.toRadians((j * 90 + 45).toDouble()); drawOval(C(0x18A0522D), Offset(cx + cos(a).toFloat() * s * 0.5f - s * 0.3f, cy + sin(a).toFloat() * s * 0.5f - s * 0.3f), Size(s * 0.6f, s * 0.6f)) } }
                gloss(0.2f)
            }
            "gachbong" -> {
                vg(0xFFF2EBDD, 0xFFE6DCC6)
                val tile = max(24f * density, h / 2.2f); var y = 0f
                while (y < h) { var x = 0f
                    while (x < w) { val c = Offset(x + tile / 2, y + tile / 2)
                        drawRect(C(0x332C6E7A), Offset(x, y), Size(tile, tile), style = Stroke(1f))
                        for (j in 0 until 4) { val a = Math.toRadians((j * 90 + 45).toDouble()); drawOval(C(0x88B0413E), Offset(c.x + cos(a).toFloat() * tile * 0.22f - tile * 0.12f, c.y + sin(a).toFloat() * tile * 0.22f - tile * 0.12f), Size(tile * 0.24f, tile * 0.24f)) }
                        drawCircle(C(0xAA2C6E7A), tile * 0.1f, c)
                        for (o in listOf(Offset(x, y), Offset(x + tile, y), Offset(x, y + tile), Offset(x + tile, y + tile))) drawCircle(C(0x662C6E7A), tile * 0.12f, o)
                        x += tile }
                    y += tile }
                drawRect(Brush.verticalGradient(listOf(C(0x22FFFFFF), C(0x10000000))))
            }
            else -> {
                val o = customGet(key) ?: return@with false
                drawRect(Brush.verticalGradient(listOf(Color(o.optLong("base1", 0xFF1E4A63).toInt()), Color(o.optLong("base2", 0xFF0D2C40).toInt()))))
                val img = o.optString("image", "").takeIf { it.isNotEmpty() }?.let { image(it) }
                if (img != null) {
                    val sc = max(w / img.width, h / img.height); val tw = img.width * sc; val th = img.height * sc
                    drawImage(img, srcOffset = IntOffset.Zero, srcSize = IntSize(img.width, img.height),
                        dstOffset = IntOffset(((w - tw) / 2).toInt(), ((h - th) / 2).toInt()), dstSize = IntSize(tw.toInt(), th.toInt()),
                        alpha = o.optDouble("imgAlpha", 0.85).toFloat().coerceIn(0f, 1f))
                    drawRect(Color.Black.copy(alpha = o.optDouble("dim", 0.3).toFloat().coerceIn(0f, 0.9f)))
                }
            }
        }
        true
    }
}
