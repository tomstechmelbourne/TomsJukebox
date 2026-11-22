"""0.9.7 skins (same as Android ui/SkinArt2.kt): 14 new skins, each with its own edge light and LCD colour,
skins that change with the time of day, and skins Tom makes himself (Tự Làm Skin)."""
import json
import math
import os
import random
import time as _time

from .ds import Brush, Color, CornerRadius, Offset, Path, Size, Stroke, clamp, cos, sin
from .prefs import Prefs
from .state import Core
from .themes import SkinStyle, t

KEYS = ["hifi", "nixie", "lcdgreen", "radio", "boombox", "turntable", "dash", "hud", "synth", "holo", "titan",
        "xacu", "lua", "gachbong"]
NAMES = {
    "hifi": ("Hi-Fi Amplifier", "Ampli Hi-Fi"), "nixie": ("Nixie Tubes", "Đèn Nixie"), "lcdgreen": ("Green LCD", "LCD Xanh Lá"),
    "radio": ("Old Wooden Radio", "Đài Radio Gỗ Xưa"), "boombox": ("Boombox 80s", "Boombox 80"), "turntable": ("Turntable", "Đầu Đĩa Than"),
    "dash": ("Car Dashboard", "Bảng Đồng Hồ Xe"), "hud": ("Spaceship HUD", "Màn Hình Phi Thuyền"), "synth": ("Synthwave 80s", "Synthwave 80"),
    "holo": ("Hologram", "Hologram Óng Ánh"), "titan": ("Titanium / Granite", "Titan / Đá Granite"),
    "xacu": ("Mother-of-Pearl Inlay", "Khảm Xà Cừ"), "lua": ("Hà Đông Silk", "Lụa Hà Đông"), "gachbong": ("Saigon Patterned Tiles", "Gạch Bông Sài Gòn"),
}
# the edge effect that comes with each skin (index into EdgeEffects.names)
EDGE = {"hifi": 45, "nixie": 7, "lcdgreen": 37, "radio": 46, "boombox": 17, "turntable": 3, "dash": 4, "hud": 21, "synth": 48,
        "holo": 2, "titan": 50, "xacu": 31, "lua": 44, "gachbong": 29}
# LCD colours
LCD = [("auto", "Theo Skin", "Follow Skin", None), ("teal", "Xanh Ngọc", "Teal", 0xFF7EE3C1), ("amber", "Hổ Phách", "Amber", 0xFFFFB347),
       ("green", "Xanh Lá", "Green", 0xFF9BE15D), ("red", "Đỏ", "Red", 0xFFFF5A4E), ("blue", "Xanh Dương", "Blue", 0xFF5AB4FF),
       ("white", "Trắng", "White", 0xFFF2F6F8)]
SKIN_LCD = {"hifi": "amber", "nixie": "amber", "lcdgreen": "green", "radio": "amber", "boombox": "red", "turntable": "amber",
            "dash": "red", "hud": "teal", "synth": "blue", "holo": "white", "titan": "white", "xacu": "teal", "lua": "amber", "gachbong": "teal"}

W = Color.White
C = Color


def name(k):
    if k in NAMES:
        return t(*NAMES[k])
    cs = custom_get(k)
    return cs.get("name", t("My Skin", "Skin Của Tom")) if cs else k


# ---------------------------------------------------------------- time of day / custom
def effective(key):
    """The skin really shown: Tom's choice, or the day / night skin when 'Đổi Theo Giờ' is on."""
    if Prefs.skinAuto.value:
        h = _time.localtime().tm_hour
        day = int(Prefs.skinDayFrom.value) <= h < int(Prefs.skinNightFrom.value)
        return Prefs.skinDay.value if day else Prefs.skinNight.value
    return key


def customs():
    try:
        v = json.loads(Prefs.customSkins.value or "[]")
        return v if isinstance(v, list) else []
    except ValueError:
        return []


def custom_get(key):
    if not str(key).startswith("c:"):
        return None
    try:
        i = int(str(key)[2:])
    except ValueError:
        return None
    cs = customs()
    return cs[i] if 0 <= i < len(cs) else None


def custom_save(i, data):
    cs = customs()
    if i is None or i >= len(cs):
        cs.append(data)
        i = len(cs) - 1
    else:
        cs[i] = data
    Prefs.customSkins.value = json.dumps(cs, ensure_ascii=False)
    return "c:%d" % i


def custom_delete(i):
    cs = customs()
    if 0 <= i < len(cs):
        cs.pop(i)
        Prefs.customSkins.value = json.dumps(cs, ensure_ascii=False)


# light skins get a dark LCD ink when the colour follows the skin
SKIN_LCD_INK = {"lcdgreen": 0xFF1F2A10, "holo": 0xFF2A2F45, "gachbong": 0xFF1E4F58, "lua": 0xFF7A1424, "hifi": 0xFFB8560E}


def lcd_colour(key=None):
    """The colour of the LCD numbers / text for this skin."""
    sel = Prefs.lcdColour.value
    if sel == "auto":
        cs = custom_get(key)
        if cs and cs.get("lcd"):
            return Color(int(cs["lcd"]))
        if key in SKIN_LCD_INK:
            return Color(SKIN_LCD_INK[key])
        sel = SKIN_LCD.get(key, "teal")
    for k, _vi, _en, v in LCD:
        if k == sel and v:
            return Color(v)
    return Color(0xFF7EE3C1)


# ---------------------------------------------------------------- styles
def _ss(text, sub, btn, border, radius=None, waves=True, edge=None):
    s = SkinStyle(text, sub, btn, border, radius)
    s.sub, s.btn, s.waves, s.edge = sub, btn, waves, edge
    return s


def style(key):
    e = EDGE.get(key)
    tbl = {
        "hifi": (C(0xFF1C1C1C), C(0xFF4A4A4A), C(0xFF1C1C1C), C(0xFF8C9096), 14),
        "nixie": (C(0xFFFFB347), C(0xFFCC8A3A), C(0xFFFFB347), C(0xFF3A2A1A), 16),
        "lcdgreen": (C(0xFF1F2A10), C(0xFF3C4A22), C(0xFF1F2A10), C(0xFF59663A), 18),
        "radio": (C(0xFFF6E2B8), C(0xFFD9BE8A), C(0xFFF6E2B8), C(0xFF2A160A), 22),
        "boombox": (W, C(0xFFCFCFCF), W, C(0xFF0E0E0E), 12),
        "turntable": (C(0xFFFCEBD0), C(0xFFE0C7A0), C(0xFFFCEBD0), C(0xFF2A1A0B), 18),
        "dash": (C(0xFFFF6A5A), C(0xFFB0473C), C(0xFFFF6A5A), C(0xFF2A0E0E), 20),
        "hud": (C(0xFF8CF2FF), C(0xFF4FA9B8), C(0xFF8CF2FF), C(0xFF2AD4FF), 10),
        "synth": (W, C(0xFFFFB3E6), C(0xFFFFE066), C(0xFFFF3DCB), 16),
        "holo": (C(0xFF1E2333), C(0xFF4A5068), C(0xFF1E2333), C(0xAAFFFFFF), None),
        "titan": (W, C(0xFFC9CED4), W, C(0xFF5C6268), 14),
        "xacu": (C(0xFFF5F0E6), C(0xFFCFC6B2), C(0xFFF5F0E6), C(0xFF8C7A5A), 20),
        "lua": (C(0xFF5A1020), C(0xFF8A3A4A), C(0xFF5A1020), C(0xFFC9A227), 22),
        "gachbong": (C(0xFF1E2A33), C(0xFF3D4D58), C(0xFF1E2A33), C(0xFF2C6E7A), 16),
    }
    if key in tbl:
        return _ss(*tbl[key], edge=e)
    cs = custom_get(key)
    if cs:
        txt = C(int(cs.get("text", 0xFFFFFFFF)))
        btn = C(int(cs.get("btn", 0xFFFFFFFF)))
        return _ss(txt, txt.copy(alpha=0.75), btn, C(int(cs.get("border", 0x40FFFFFF))), None, True, cs.get("edge"))
    return None


# ---------------------------------------------------------------- painting
_img_cache = {}


def _image(path):
    from PySide6.QtGui import QImage
    if path not in _img_cache:
        im = QImage(path) if path and os.path.exists(path) else QImage()
        _img_cache[path] = im
    return _img_cache[path]


def paint(ds, clock, key, jet=False):
    """jet=True: the jetAudio bar – keep the surface, leave out the big pictures (meters, speakers, dial…) behind the buttons."""
    w, h = ds.size.width, ds.size.height
    lv = Core.levels

    def vg(*c):
        ds.drawRect(Brush.verticalGradient([Color(x) for x in c]))

    def gloss(k=0.3):
        ds.drawRect(Brush.verticalGradient([Color(1, 1, 1, k), Color.Transparent], 0, h * 0.45))

    if key == "hifi":
        vg(0xFFE4E6E9, 0xFFBFC3C8, 0xFFD3D6DA)
        r = random.Random(2)
        for y in range(0, int(h), 2):
            ds.drawLine(Color.White.copy(alpha=r.random() * 0.25), Offset(0, y), Offset(w, y))
        # two VU meters on the right
        for i in (range(2) if not jet else ()):
            cx, cy, rr = w - h * (0.95 - i * 0.55) * 0.9, h * 0.62, h * 0.28
            ds.drawRoundRect(C(0xFFFFE9B0), Offset(cx - rr * 1.1, cy - rr * 0.95), Size(rr * 2.2, rr * 1.3), CornerRadius(4))
            ds.drawRoundRect(C(0x55FFB347), Offset(cx - rr * 1.1, cy - rr * 0.95), Size(rr * 2.2, rr * 1.3), CornerRadius(4))
            ds.drawArc(C(0x99000000), 205, 130, False, Offset(cx - rr, cy - rr * 0.75), Size(rr * 2, rr * 2), style=Stroke(1))
            v = clamp(sum(lv[i * 3:i * 3 + 4]) / 4 * 1.4, 0, 1)
            a = math.radians(205 + 130 * v)
            ds.drawLine(C(0xFFB0261E), Offset(cx, cy + rr * 0.25), Offset(cx + cos(a) * rr * 0.95, cy + rr * 0.25 + sin(a) * rr * 0.95), 1.6)
        gloss(0.25)
    elif key == "nixie":
        vg(0xFF1A1512, 0xFF0B0907)
        r = random.Random(4)
        for _ in range(240):
            ds.drawCircle(Color.White.copy(alpha=0.03), 0.8, Offset(r.random() * w, r.random() * h))
        for k in range(6):
            x = w * (0.08 + k * 0.035)
            ds.drawRoundRect(C(0x22FFB347), Offset(x, h * 0.18), Size(w * 0.028, h * 0.5), CornerRadius(w * 0.014))
        glow = 0.15 + sum(lv[:4]) / 4 * 0.25
        ds.drawRect(Brush.radialGradient([C(0xFFFF8A2A).copy(alpha=glow), Color.Transparent], Offset(w * 0.2, h * 0.45), h))
    elif key == "lcdgreen":
        vg(0xFFB9C98E, 0xFF9FB070)
        for x in range(0, int(w), 3):
            ds.drawLine(C(0x0A000000), Offset(x, 0), Offset(x, h))
        ds.drawRect(Brush.verticalGradient([C(0x30FFFFFF), Color.Transparent], 0, h * 0.3))
    elif key == "radio":
        vg(0xFF7A4A24, 0xFF4E2C12)
        if jet:
            gloss(0.18)
            return True
        # speaker cloth on the right, tuning dial at the bottom
        cl = Offset(w * 0.62, h * 0.12)
        cs = Size(w * 0.34, h * 0.56)
        ds.drawRoundRect(C(0xFFC9B48A), cl, cs, CornerRadius(10))
        for k in range(int(cs.width / 4)):
            ds.drawLine(C(0x22000000), Offset(cl.x + k * 4, cl.y), Offset(cl.x + k * 4, cl.y + cs.height))
        for k in range(int(cs.height / 4)):
            ds.drawLine(C(0x18000000), Offset(cl.x, cl.y + k * 4), Offset(cl.x + cs.width, cl.y + k * 4))
        dial_y = h * 0.82
        ds.drawRoundRect(C(0xFFF3E2B0), Offset(w * 0.05, dial_y - 6), Size(w * 0.9, 12), CornerRadius(6))
        for k in range(30):
            x = w * 0.07 + k * w * 0.86 / 29
            ds.drawLine(C(0x88402010), Offset(x, dial_y - (4 if k % 5 else 6)), Offset(x, dial_y + 2), 1)
        px = w * 0.07 + (Core.progress if hasattr(Core, "progress") else (clock * 0.01) % 1) * w * 0.86
        ds.drawLine(C(0xFFD0201A), Offset(px, dial_y - 7), Offset(px, dial_y + 7), 2)
        gloss(0.18)
    elif key == "boombox":
        vg(0xFF2B2B2B, 0xFF121212)
        b = sum(lv[:3]) / 3
        for cx in ((w * 0.1, w * 0.9) if not jet else ()):
            c = Offset(cx, h * 0.5)
            rr = h * 0.36
            ds.drawCircle(C(0xFF0A0A0A), rr, c)
            ds.drawCircle(C(0xFF3A3A3A), rr, c, style=Stroke(3))
            ds.drawCircle(C(0xFF1E1E1E), rr * (0.55 + b * 0.12), c)
            ds.drawCircle(C(0xFF555555), rr * 0.18, c)
        ds.drawRect(C(0xFFC0C0C0).copy(alpha=0.25), Offset(0, h * 0.05), Size(w, 2))
        ds.drawRect(C(0xFFC0C0C0).copy(alpha=0.25), Offset(0, h * 0.93), Size(w, 2))
    elif key == "turntable":
        ds.drawRect(Brush.linearGradient([C(0xFF8A5A2E), C(0xFF5A3618), C(0xFF7A4A24)], Offset(0, 0), Offset(w, h)))
        if jet:
            gloss(0.15)
            return True
        c = Offset(w - h * 0.55, h * 0.5)
        rr = h * 0.44
        ds.drawCircle(C(0xFF111111), rr, c)
        with ds.rotate(clock * 200 if Core.playing else 0, c):
            for k in range(6):
                ds.drawCircle(C(0x22FFFFFF), rr * (0.45 + k * 0.09), c, style=Stroke(0.6))
            ds.drawCircle(C(0xFFC9302C), rr * 0.3, c)
            ds.drawCircle(C(0x55FFFFFF), rr * 0.05, Offset(c.x + rr * 0.15, c.y))
        ds.drawLine(C(0xFFD0D0D0), Offset(c.x + rr * 1.0, c.y - rr * 0.9), Offset(c.x + rr * 0.35, c.y + rr * 0.1), 2.5)
        gloss(0.15)
    elif key == "dash":
        vg(0xFF120808, 0xFF060303)
        if jet:
            ds.drawRect(Brush.radialGradient([C(0x33FF3B30), Color.Transparent], Offset(w * 0.85, h * 0.6), h * 0.8))
            return True
        c = Offset(w - h * 0.55, h * 0.58)
        rr = h * 0.4
        ds.drawArc(C(0x55FF3B30), 150, 240, False, Offset(c.x - rr, c.y - rr), Size(rr * 2, rr * 2), style=Stroke(2))
        for k in range(13):
            a = math.radians(150 + k * 20)
            ds.drawLine(C(0xAAFF5A4E), Offset(c.x + cos(a) * rr * 0.82, c.y + sin(a) * rr * 0.82), Offset(c.x + cos(a) * rr, c.y + sin(a) * rr), 1.5 if k % 2 else 2.5)
        vol = clamp(float(getattr(Core, "volume", 0.7)), 0, 1)
        a = math.radians(150 + 240 * vol)
        ds.drawLine(C(0xFFFF3B30), c, Offset(c.x + cos(a) * rr * 0.9, c.y + sin(a) * rr * 0.9), 2.5)
        ds.drawCircle(C(0xFF2A0E0E), rr * 0.12, c)
        ds.drawRect(Brush.radialGradient([C(0x33FF3B30), Color.Transparent], c, rr * 1.4))
    elif key == "hud":
        vg(0xFF04121A, 0xFF020A10)
        g = C(0x332AD4FF)
        for x in range(0, int(w), 16):
            ds.drawLine(g.copy(alpha=0.08), Offset(x, 0), Offset(x, h))
        for y in range(0, int(h), 16):
            ds.drawLine(g.copy(alpha=0.08), Offset(0, y), Offset(w, y))
        k = 10
        for (x, y, sx, sy) in ((6, 6, 1, 1), (w - 6, 6, -1, 1), (6, h - 6, 1, -1), (w - 6, h - 6, -1, -1)):
            ds.drawLine(C(0xFF2AD4FF), Offset(x, y), Offset(x + sx * k * 2, y), 1.5)
            ds.drawLine(C(0xFF2AD4FF), Offset(x, y), Offset(x, y + sy * k * 2), 1.5)
        sy = (clock * 40) % h
        ds.drawLine(C(0x552AD4FF), Offset(0, sy), Offset(w, sy), 1)
    elif key == "synth":
        vg(0xFF1A0633, 0xFF3A0A4A, 0xFF120322)
        sun = Offset(w * 0.5, h * 0.95) if jet else Offset(w * 0.78, h * 0.62)
        rr = h * (0.3 if jet else 0.42)
        ds.drawCircle(Brush.verticalGradient([C(0xFFFFE066), C(0xFFFF3DCB)], sun.y - rr, sun.y + rr), rr, sun)
        for k in range(5):
            yy = sun.y + rr * (0.1 + k * 0.18)
            ds.drawRect(C(0xFF1A0633), Offset(sun.x - rr, yy), Size(rr * 2, 2 + k))
        hz = h * 0.72
        for k in range(12):
            x = w * k / 11
            ds.drawLine(C(0x88FF3DCB), Offset(w / 2 + (x - w / 2) * 0.2, hz), Offset(x, h), 1)
        off = (clock * 12) % 10
        for k in range(6):
            y = hz + (k * 10 + off) * (1 + k * 0.4) * 0.35
            if y < h:
                ds.drawLine(C(0x88FF3DCB), Offset(0, y), Offset(w, y), 1)
    elif key == "holo":
        sh = clock * 0.15
        cols = [Color.hsv(((sh + i / 6) % 1) * 360, 0.35, 1.0) for i in range(7)]
        ds.drawRect(Brush.linearGradient(cols, Offset(0, 0), Offset(w, h)))
        ds.drawRect(Brush.linearGradient([Color(1, 1, 1, 0.45), Color.Transparent, Color(1, 1, 1, 0.3), Color.Transparent], Offset(0, 0), Offset(w, h)))
    elif key == "titan":
        if Prefs.titanType.value == 1:
            vg(0xFF2A2A2C, 0xFF151516)
            r = random.Random(11)
            for _ in range(700):
                ds.drawCircle([C(0x22FFFFFF), C(0x33000000), C(0x18C9A227)][r.randrange(3)], 0.6 + r.random() * 1.6, Offset(r.random() * w, r.random() * h))
        else:
            ds.drawRect(Brush.linearGradient([C(0xFF6E737A), C(0xFF3E4248), C(0xFF5A5F66), C(0xFF2E3136)], Offset(0, 0), Offset(w, h)))
            r = random.Random(12)
            for y in range(0, int(h), 2):
                ds.drawLine(Color.White.copy(alpha=r.random() * 0.06), Offset(0, y), Offset(w, y))
        gloss(0.12)
    elif key == "xacu":
        vg(0xFF1A1210, 0xFF0B0706)
        r = random.Random(21)
        for k in range(9 if not jet else 5):
            cx, cy = r.random() * w, r.random() * h
            s = 6 + r.random() * 14
            pc = Color.hsv((clock * 20 + k * 40) % 360, 0.25, 1.0).copy(alpha=0.55)
            for j in range(5):
                a = math.radians(j * 72 + k * 10)
                ds.drawOval(pc, Offset(cx + cos(a) * s * 0.6 - s * 0.35, cy + sin(a) * s * 0.6 - s * 0.2), Size(s * 0.7, s * 0.4))
            ds.drawCircle(C(0xAAF5F0E6), s * 0.18, Offset(cx, cy))
        p = Path()
        for k in range(41):
            x = w * k / 40
            y = h * 0.85 + sin(x * 0.05) * 4
            p.moveTo(x, y) if k == 0 else p.lineTo(x, y)
        ds.drawPath(p, C(0x66F5F0E6), style=Stroke(1.2))
        gloss(0.15)
    elif key == "lua":
        vg(0xFFF4D9B0, 0xFFE8C48A)
        for k in range(8):
            p = Path()
            for i in range(41):
                x = w * i / 40
                y = h * (k / 8) + sin(x * 0.03 + k + clock * 0.4) * h * 0.04
                p.moveTo(x, y) if i == 0 else p.lineTo(x, y)
            ds.drawPath(p, C(0x14FFFFFF), style=Stroke(h * 0.06))
        r = random.Random(8)
        for _ in range(10):
            cx, cy, s = r.random() * w, r.random() * h, 5 + r.random() * 6
            for j in range(4):
                a = math.radians(j * 90 + 45)
                ds.drawOval(C(0x18A0522D), Offset(cx + cos(a) * s * 0.5 - s * 0.3, cy + sin(a) * s * 0.5 - s * 0.3), Size(s * 0.6, s * 0.6))
        gloss(0.2)
    elif key == "gachbong":
        vg(0xFFF2EBDD, 0xFFE6DCC6)
        tile = max(24.0, h / 2.2) if not jet else 30.0
        ka = 0.35 if jet else 1.0
        y = 0.0
        while y < h:
            x = 0.0
            while x < w:
                c = Offset(x + tile / 2, y + tile / 2)
                ds.drawRect(C(0x332C6E7A).copy(alpha=0.2 * ka), Offset(x, y), Size(tile, tile), style=Stroke(1))
                for j in range(4):
                    a = math.radians(j * 90 + 45)
                    ds.drawOval(C(0x88B0413E).copy(alpha=0.53 * ka), Offset(c.x + cos(a) * tile * 0.22 - tile * 0.12, c.y + sin(a) * tile * 0.22 - tile * 0.12), Size(tile * 0.24, tile * 0.24))
                ds.drawCircle(C(0xAA2C6E7A).copy(alpha=0.67 * ka), tile * 0.1, c)
                for (cx, cy) in ((x, y), (x + tile, y), (x, y + tile), (x + tile, y + tile)):
                    ds.drawCircle(C(0x662C6E7A).copy(alpha=0.4 * ka), tile * 0.12, Offset(cx, cy))
                x += tile
            y += tile
        ds.drawRect(Brush.verticalGradient([C(0x22FFFFFF), C(0x10000000)]))
    else:
        cs = custom_get(key)
        if cs:
            ds.drawRect(Brush.verticalGradient([C(int(cs.get("base1", 0xFF1E4A63))), C(int(cs.get("base2", 0xFF0D2C40)))]))
            im = _image(cs.get("image", ""))
            if not im.isNull():
                from PySide6.QtCore import QRectF
                p = ds.p
                iw, ih = im.width(), im.height()
                sc = max(w / iw, h / ih)
                tw, th = iw * sc, ih * sc
                p.save()
                p.setOpacity(clamp(float(cs.get("imgAlpha", 0.85)), 0, 1))
                p.drawImage(QRectF((w - tw) / 2, (h - th) / 2, tw, th), im)
                p.restore()
                ds.drawRect(Color(0, 0, 0, clamp(float(cs.get("dim", 0.3)), 0, 0.9)))
            return True
        return False
    return True
