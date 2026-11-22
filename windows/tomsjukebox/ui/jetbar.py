"""Tom's Jukebox 0.9.7: the jetAudio-style main bar.

Cỡ x1 is 440 × 158: a title strip (logo, TOM'S JUKEBOX in its own font, menu ≡, pin, minimise, close), an LCD screen
(scrolling title, big time, format, small visualisation), the button cluster (⏮ ▶ ⏭ ⏹ / ● Thâu), a volume knob,
the time bar and the drawer buttons (EQ · PL · LY · ⏲ · Mini · x1/x2 · ▭). Double-click the title strip for the
one-line "Thu Gọn" bar. Kiểu thanh phát "Mặc Định (Tom's Tech)" and "Viên Thuốc" show the small card / pill
(ArtPlayer) between the title strip and the drawer buttons instead of the LCD.
Skins, button sets, button colours, LCD colours and edge lighting all apply."""
import math

from PySide6.QtCore import QPointF, QRectF, Qt, Signal
from PySide6.QtGui import QColor, QFont, QFontMetricsF, QImage, QLinearGradient, QPainter, QPainterPath, QPen
from PySide6.QtWidgets import QWidget

from ..art import skins2
from ..art.buttons import NEXT, PAUSE, PLAY, PREV, REC, REC_STOP, ButtonArt, buttonColour
from ..art.ds import DS, Color, clamp
from ..art.edge import edge_active, paint_edge
from ..art.prefs import Prefs
from ..art.skins import current_skin, paintSkin, skinStyle
from ..art.state import Core
from ..art.themes import ORANGE, SKY, Themes, VizStyles, t
from ..art.viz import drawViz
from .artplayer import ArtPlayer, clock, ticker
from .widgets import fmt_time

BASE_W, BASE_H, SHADE_H = 440, 158, 34
APP_ICON = None


def _q(c, a=None):
    if isinstance(c, QColor):
        q = QColor(c)
    else:
        q = QColor.fromRgbF(clamp(c.r, 0, 1), clamp(c.g, 0, 1), clamp(c.b, 0, 1), clamp(c.a, 0, 1))
    if a is not None:
        q.setAlphaF(clamp(a, 0, 1))
    return q


def brand_font(px):
    f = QFont("Bahnschrift")
    f.setFamilies(["Bahnschrift", "Segoe UI", "Arial"])
    f.setPixelSize(max(6, int(px)))
    f.setWeight(QFont.Bold)
    return f


def ui_font(px, w=QFont.Normal, fam=None):
    from ..art import fonts
    f = QFont(fam or fonts.body_family() or "Segoe UI")
    f.setPixelSize(max(6, int(px)))
    f.setWeight(w)
    return f


class SmallArt(ArtPlayer):
    """The card / pill drawn smaller (bản nhỏ): painted at its normal size, then scaled down."""

    def __init__(self, mw, parent):
        self.zoom = 0.7
        super().__init__(mw, parent, force_style="card")

    def update_height(self):
        self.update()

    def width(self):
        return int(super().width() / self.zoom)

    def height(self):
        return int(super().height() / self.zoom)

    def paintEvent(self, e):
        from PySide6.QtGui import QPainter as _P
        orig = _P.__init__
        z = self.zoom

        class Scaled(_P):
            def __init__(self, dev):
                super().__init__(dev)
                self.scale(z, z)
        import tomsjukebox.ui.artplayer as ap
        ap.QPainter = Scaled
        try:
            super().paintEvent(e)
        finally:
            ap.QPainter = _P
        del orig

    def _map(self, e):
        from PySide6.QtGui import QMouseEvent
        z = self.zoom
        pos = e.position() / z
        return QMouseEvent(e.type(), pos, e.globalPosition(), e.button(), e.buttons(), e.modifiers())

    def mousePressEvent(self, e):
        super().mousePressEvent(self._map(e))

    def mouseMoveEvent(self, e):
        super().mouseMoveEvent(self._map(e))

    def mouseReleaseEvent(self, e):
        super().mouseReleaseEvent(self._map(e))

    def mouseDoubleClickEvent(self, e):
        super().mouseDoubleClickEvent(self._map(e))


class JetBar(QWidget):
    want_menu = Signal(object)        # global point – the full menu (≡)
    want_drawer = Signal(str)         # eq | pl | ly
    want_sleep = Signal()
    want_mini = Signal()
    want_scale = Signal()
    want_shade = Signal()
    want_pin = Signal()
    want_min = Signal()
    want_close = Signal()
    want_record = Signal()
    want_cast = Signal()
    want_fav = Signal()
    want_player_menu = Signal(object)

    def __init__(self, mw):
        super().__init__(mw)
        self.mw = mw
        self.player = mw.player
        self.setMouseTracking(True)
        self.setAttribute(Qt.WA_TranslucentBackground, True)
        self._hits = []
        self._hover = None
        self._pressed = None
        self._drag_seek = None
        self._drag_knob = None
        self._remaining = False
        self._msg, self._msg_at = "", -9.0
        self.player.changed.connect(lambda _it: self.update())
        self.player.state.connect(lambda _p: self.update())
        ticker().tick.connect(self._tick)
        # the small card / pill (Kiểu Thanh Phát) lives inside the bar
        self.art = SmallArt(mw, self)
        self.art.open_now.connect(lambda: self.want_drawer.emit("pl"))
        self.art.want_cast.connect(self.want_cast.emit)
        self.art.want_menu.connect(self.want_player_menu.emit)
        self.art.want_record.connect(self.want_record.emit)
        self.art.want_fav.connect(self.want_fav.emit)
        self._layout_art()

    # ---------------------------------------------------------------- geometry
    @property
    def s(self):
        return 2.0 if int(Prefs.jetScale.value) == 2 else 1.0

    def mode(self):
        return Prefs.jetMode.value if Prefs.jetMode.value in ("lcd", "card", "pill") else "lcd"

    def shaded(self):
        return bool(Prefs.jetShade.value)

    def art_height(self):
        return 150 if self.mode() == "card" else 92

    def wanted_height(self):
        s = self.s
        if self.shaded():
            return int(SHADE_H * s)
        if self.mode() == "lcd":
            return int(BASE_H * s)
        return int((28 + 26) * s + self.art_height() + 8)

    def wanted_width(self):
        return int(BASE_W * self.s)

    def _layout_art(self):
        show = not self.shaded() and self.mode() != "lcd"
        self.art.setVisible(show)
        if show:
            s = self.s
            self.art.force = "card" if self.mode() == "card" else "pill"
            self.art.zoom = 0.7 if self.mode() == "card" else 0.667
            self.art.setGeometry(int(6 * s), int(28 * s), self.width() - int(12 * s), self.art_height())
        self.setFixedHeight(self.wanted_height())

    def refresh_layout(self):
        self._layout_art()
        self.update()

    def resizeEvent(self, e):
        super().resizeEvent(e)
        if self.art.isVisible():
            s = self.s
            self.art.setGeometry(int(6 * s), int(28 * s), self.width() - int(12 * s), self.art_height())

    # ---------------------------------------------------------------- state helpers
    def _tick(self):
        if self.isVisible():
            self.update()

    def show_msg(self, text):
        self._msg, self._msg_at = text, clock()
        self.update()

    def _texts(self):
        it = self.player.current
        if not it:
            return "Tom's Jukebox", t("Nothing playing – open a song or a radio station", "Chưa phát bài nào – mở bài hát hoặc đài radio"), ""
        title = it.title or "Tom's Jukebox"
        k = it.get("kind")
        if k == "radio":
            sub = it.get("now_title") or it.get("artist") or ""
        else:
            sub = " · ".join(x for x in (it.get("artist") or "", it.get("album") or "") if x)
        parts = []
        codec = (it.get("codec") or "").upper()
        if codec:
            parts.append(codec)
        bits, sr = it.get("bits"), it.get("samplerate")
        if bits and sr:
            parts.append(f"{bits}-bit/{sr / 1000:g}kHz")
        elif sr:
            parts.append(f"{sr / 1000:g}kHz")
        br = it.get("bitrate")
        if br:
            parts.append(f"{int(br / 1000) if br > 10000 else int(br)} kbps")
        ch = it.get("channels")
        if ch:
            parts.append("Stereo" if ch == 2 else ("Mono" if ch == 1 else f"{ch} ch"))
        if Prefs.wasapiExclusive.value:
            parts.append(t("Bit-perfect", "Nguyên Gốc"))
        sl = getattr(self.mw, "sleep", None)
        b = sl.badge() if sl is not None else ""
        if b:
            parts.append(b)
        return title, sub, " · ".join(parts)

    def _volume(self):
        try:
            return int(self.mw.db.get("volume") or 80)
        except Exception:
            return 80

    def _set_volume(self, v):
        v = int(clamp(v, 0, 100))
        self.mw.db.set("volume", v)
        self.player.set_volume(v)
        Core.volume = v / 100
        if hasattr(self.mw, "vol_slider"):
            self.mw.vol_slider.blockSignals(True)
            self.mw.vol_slider.setValue(v)
            self.mw.vol_slider.blockSignals(False)
        self.show_msg(t("Volume", "Âm Lượng") + f" {v}%")

    def _kind(self):
        return (self.player.current or {}).get("kind") or ""

    def _recording(self):
        return bool(getattr(Core, "recording", False))

    # ---------------------------------------------------------------- painting
    def _body(self, p, rect, radius):
        sk = current_skin()
        path = QPainterPath()
        path.addRoundedRect(rect, radius, radius)
        p.save()
        p.setClipPath(path)
        p.translate(rect.topLeft())
        if sk in ("pill", "slim"):
            jt = Themes.now()
            g = QLinearGradient(0, 0, 0, rect.height())
            g.setColorAt(0, _q(jt.accent).darker(260) if not jt.light else QColor("#1E4A63"))
            g.setColorAt(0.45, QColor("#0D2C40"))
            g.setColorAt(1, QColor("#071A26"))
            p.fillRect(QRectF(0, 0, rect.width(), rect.height()), g)
        else:
            paintSkin(DS(p, rect.width(), rect.height()), clock(), 0.0, sk, jet=True)
        p.restore()
        st = skinStyle(sk)
        p.setPen(QPen(_q(st.border, 0.5), 1))
        p.setBrush(Qt.NoBrush)
        p.drawRoundedRect(rect.adjusted(0.5, 0.5, -0.5, -0.5), radius, radius)
        return st

    def _hit_add(self, rect, name):
        self._hits.append((rect, name))

    def _icon_text(self, p, rect, glyph, col, px, name, active=False):
        hov = self._hover == name
        if active or hov:
            p.setPen(Qt.NoPen)
            p.setBrush(QColor(255, 255, 255, 40 if hov else 30) if not active else _q(Color(ORANGE.r, ORANGE.g, ORANGE.b), 1))
            p.drawRoundedRect(rect, rect.height() / 2, rect.height() / 2)
        p.setFont(ui_font(px, QFont.DemiBold))
        p.setPen(QColor("#2A1A00") if active else col)
        p.drawText(rect, Qt.AlignCenter, glyph)
        self._hit_add(rect, name)

    def _title_strip(self, p, s, st, ink, muted, y=0.0, h=28.0):
        from .. import app_info
        global APP_ICON
        if APP_ICON is None:
            APP_ICON = QImage(str(app_info.asset("app_icon_256.png")))
        p.drawImage(QRectF(10 * s, y + (h - 18) / 2 * s, 18 * s, 18 * s), APP_ICON)
        p.setFont(brand_font(13 * s))
        fm = QFontMetricsF(p.font())
        bx, by = 33 * s, y + (h / 2 + 5) * s
        p.setPen(_q(SKY))
        p.drawText(QPointF(bx, by), "TOM'S")
        p.setPen(_q(ORANGE))
        p.drawText(QPointF(bx + fm.horizontalAdvance("TOM'S "), by), "JUKEBOX")
        x = self.width() - 10 * s
        for glyph, name in (("✕", "close"), ("—", "min"), ("📌", "pin"), ("≡", "menu")):
            r = QRectF(x - 22 * s, y + (h - 20) / 2 * s, 22 * s, 20 * s)
            active = name == "pin" and bool(Prefs.winOnTop.value)
            if name == "close" and self._hover == "close":
                p.setPen(Qt.NoPen)
                p.setBrush(QColor("#E5484D"))
                p.drawRoundedRect(r, 6 * s, 6 * s)
            self._icon_text(p, r, glyph, muted if name != "close" or self._hover != "close" else QColor("white"),
                            (12 if glyph != "≡" else 15) * s, name, active and name == "pin")
            x -= 24 * s
        self._title_rect = QRectF(0, y, x, h * s)

    def paintEvent(self, e):
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        p.setRenderHint(QPainter.TextAntialiasing)
        p.setRenderHint(QPainter.SmoothPixmapTransform)
        self._hits = []
        s = self.s
        W, H = self.width(), self.height()
        rect = QRectF(0.5, 0.5, W - 1, H - 1)
        radius = (H / 2 if self.shaded() else 16 * s)
        st = self._body(p, rect, radius)
        ink, muted = _q(st.text), _q(st.sub)
        if self.shaded():
            self._paint_shade(p, s, st, ink, muted)
        else:
            self._title_strip(p, s, st, ink, muted)
            if self.mode() == "lcd":
                self._paint_lcd(p, s, st, ink, muted)
            self._paint_drawer_row(p, s, ink, H - 24 * s)
        if Prefs.edgeOn.value and Prefs.edgeWhere.value != "window" and edge_active():
            paint_edge(DS(p, W, H), clock(), radius, uri=str((self.player.current or {}).get("id", "")), scale=s * 0.8)
        if self._msg and clock() - self._msg_at < 1.6:
            p.setFont(ui_font(11 * s, QFont.DemiBold))
            fm = QFontMetricsF(p.font())
            tw = fm.horizontalAdvance(self._msg) + 24 * s
            r = QRectF((W - tw) / 2, 6 * s, tw, 20 * s)
            p.setPen(Qt.NoPen)
            p.setBrush(QColor(0, 0, 0, 190))
            p.drawRoundedRect(r, 10 * s, 10 * s)
            p.setPen(QColor("white"))
            p.drawText(r, Qt.AlignCenter, self._msg)
        p.end()

    def _btn(self, p, kind, cx, cy, size, colour, name, circle=None):
        hov = self._hover == name
        if circle is not None:
            p.setPen(Qt.NoPen)
            p.setBrush(circle.lighter(115) if hov else circle)
            p.drawEllipse(QPointF(cx, cy), size * 0.78, size * 0.78)
        elif hov:
            p.setPen(Qt.NoPen)
            p.setBrush(QColor(255, 255, 255, 34))
            p.drawEllipse(QPointF(cx, cy), size * 0.7, size * 0.7)
        sz = size * float(Prefs.btnScale.value)
        p.save()
        if kind == REC_STOP and Prefs.recBlink.value and int(clock() * 2) % 2:
            p.setOpacity(0.35)
        p.translate(cx - sz / 2, cy - sz / 2)
        ButtonArt.draw(p, kind, int(Prefs.btnStyle.value), sz, colour, pressed=self._pressed == name, glow=sum(Core.levels[:4]) / 4)
        p.restore()
        self._hit_add(QRectF(cx - size * 0.8, cy - size * 0.8, size * 1.6, size * 1.6), name)

    def _paint_lcd(self, p, s, st, ink, muted):
        W = self.width()
        sk = current_skin()
        lc = _q(skins2.lcd_colour(sk))
        light_lcd = lc.lightnessF() < 0.38
        lcd = QRectF(10 * s, 30 * s, W - 190 * s, 84 * s)
        g = QLinearGradient(lcd.topLeft(), lcd.bottomLeft())
        if light_lcd:
            g.setColorAt(0, QColor(255, 255, 255, 120))
            g.setColorAt(1, QColor(255, 255, 255, 70))
            frame = QColor(0, 0, 0, 60)
        else:
            g.setColorAt(0, QColor(4, 19, 28, 235))
            g.setColorAt(1, QColor(10, 37, 51, 215))
            frame = _q(lc, 0.35)
        p.setPen(QPen(frame, 1))
        p.setBrush(g)
        p.drawRoundedRect(lcd, 10 * s, 10 * s)
        self._hit_add(lcd, "lcd")
        title, sub, fmt = self._texts()
        clip = QPainterPath()
        clip.addRoundedRect(lcd.adjusted(1, 1, -1, -1), 9 * s, 9 * s)
        p.save()
        p.setClipPath(clip)
        # visualisation (right part of the LCD)
        if Prefs.vizOn.value:
            vw, vh = 96 * s, 38 * s
            p.save()
            p.translate(lcd.right() - vw - 8 * s, lcd.top() + 26 * s)
            p.setOpacity(0.9)
            style = VizStyles.autoPick(clock()) if Prefs.vizAuto.value else int(Prefs.viz.value)
            try:
                drawViz(DS(p, vw, vh), style, clock() * float(Prefs.vizSpeed.value), list(Core.levels), list(Core.palette))
            except Exception:
                pass
            p.restore()
        # scrolling title
        tf = ui_font(12 * s, QFont.DemiBold, self._title_family())
        p.setFont(tf)
        line = "♪ " + title + (("  ·  " + sub) if sub else "")
        fm = QFontMetricsF(tf)
        tw = fm.horizontalAdvance(line)
        avail = lcd.width() - 20 * s
        tcol = lc if light_lcd else QColor("#E8F6FB")
        p.setPen(tcol)
        if tw <= avail:
            p.drawText(QRectF(lcd.left() + 10 * s, lcd.top() + 5 * s, avail, 18 * s), Qt.AlignLeft | Qt.AlignVCenter, line)
        else:
            gap = 60 * s
            off = (clock() * 28 * s) % (tw + gap)
            for k in (0, 1):
                p.drawText(QRectF(lcd.left() + 10 * s - off + k * (tw + gap), lcd.top() + 5 * s, tw + 4, 18 * s), Qt.AlignLeft | Qt.AlignVCenter, line)
        # big time
        pos = self.player.position() or 0
        dur = self.player.duration() or 0
        live = self._kind() == "radio" or dur <= 0
        shown = (dur - pos) if (self._remaining and not live) else pos
        tf2 = QFont("Bahnschrift")
        tf2.setFamilies(["Bahnschrift", "Segoe UI", "Arial"])
        tf2.setPixelSize(int(34 * s))
        tf2.setWeight(QFont.Light)
        p.setFont(tf2)
        p.setPen(lc)
        ttxt = ("-" if self._remaining and not live else "") + fmt_time(shown)
        p.drawText(QPointF(lcd.left() + 10 * s, lcd.top() + 61 * s), ttxt)
        tw2 = QFontMetricsF(tf2).horizontalAdvance(ttxt)
        p.setFont(ui_font(11 * s))
        p.setPen(_q(lc, 0.7) if not light_lcd else lc)
        p.drawText(QPointF(lcd.left() + 16 * s + tw2, lcd.top() + 59 * s), ("/ " + fmt_time(dur)) if not live else ("● LIVE" if self._kind() == "radio" else ""))
        self._time_rect = QRectF(lcd.left() + 6 * s, lcd.top() + 26 * s, tw2 + 8 * s, 40 * s)
        p.setFont(ui_font(9.5 * s))
        p.setPen(QColor("#7FA9BC") if not light_lcd else _q(lc, 0.85))
        p.drawText(QRectF(lcd.left() + 10 * s, lcd.top() + 64 * s, lcd.width() - 20 * s, 16 * s), Qt.AlignLeft | Qt.AlignVCenter,
                   fm.elidedText(fmt, Qt.ElideRight, lcd.width() - 20 * s) if fmt else "")
        p.restore()
        # buttons (on a soft plate so busy skins stay readable)
        col = buttonColour(st.button)
        cx = lcd.right() + 8 * s
        plate = QRectF(lcd.right() + 6 * s, lcd.top(), W - lcd.right() - 12 * s, lcd.height())
        p.setPen(Qt.NoPen)
        p.setBrush(QColor(0, 0, 0, 55) if ink.lightnessF() > 0.5 else QColor(255, 255, 255, 90))
        p.drawRoundedRect(plate, 10 * s, 10 * s)
        playing = self.player.is_playing()
        self._btn(p, PREV, cx + 24 * s, 58 * s, 26 * s, col, "prev")
        basic = int(Prefs.btnStyle.value) == 0
        self._btn(p, PAUSE if playing else PLAY, cx + 76 * s, 58 * s, 28 * s if basic else 34 * s,
                  QColor("#2A1A00") if basic else col, "play", circle=_q(ORANGE) if basic else None)
        self._btn(p, NEXT, cx + 128 * s, 58 * s, 26 * s, col, "next")
        # stop / record
        r = QRectF(cx + 14 * s, 92 * s, 18 * s, 18 * s)
        p.setPen(Qt.NoPen)
        p.setBrush(QColor(255, 255, 255, 40) if self._hover == "stop" else Qt.transparent)
        p.drawRoundedRect(r.adjusted(-4 * s, -4 * s, 4 * s, 4 * s), 6 * s, 6 * s)
        p.setBrush(col)
        p.drawRoundedRect(r.adjusted(3 * s, 3 * s, -3 * s, -3 * s), 3 * s, 3 * s)
        self._hit_add(r.adjusted(-4 * s, -4 * s, 4 * s, 4 * s), "stop")
        if self._kind() in ("radio", "episode"):
            self._btn(p, REC_STOP if self._recording() else REC, cx + 50 * s, 101 * s, 20 * s, col, "rec")
        else:
            p.setFont(ui_font(10 * s))
            p.setPen(muted)
            p.drawText(QRectF(cx + 38 * s, 92 * s, 60 * s, 18 * s), Qt.AlignLeft | Qt.AlignVCenter, f"🔊 {self._volume()}%")
        # volume knob
        kc = QPointF(W - 34 * s, 98 * s)
        kr = 15 * s
        p.setPen(QPen(QColor(255, 255, 255, 60), 1))
        p.setBrush(QColor(255, 255, 255, 25))
        p.drawEllipse(kc, kr, kr)
        v = self._volume() / 100
        p.setPen(QPen(_q(ORANGE), 3 * s, Qt.SolidLine, Qt.RoundCap))
        p.setBrush(Qt.NoBrush)
        p.drawArc(QRectF(kc.x() - kr - 4 * s, kc.y() - kr - 4 * s, (kr + 4 * s) * 2, (kr + 4 * s) * 2), 225 * 16, int(-270 * v * 16))
        a = math.radians(225 - 270 * v)
        p.setPen(QPen(ink, 2.5 * s, Qt.SolidLine, Qt.RoundCap))
        p.drawLine(kc, QPointF(kc.x() + kr * 0.6 * math.cos(a), kc.y() - kr * 0.6 * math.sin(a)))
        self._knob_c = kc
        self._hit_add(QRectF(kc.x() - kr - 6 * s, kc.y() - kr - 6 * s, (kr + 6 * s) * 2, (kr + 6 * s) * 2), "knob")
        # time bar
        sb = QRectF(12 * s, 121 * s, W - 24 * s, 7 * s)
        self._seek_rect = sb
        p.setPen(Qt.NoPen)
        p.setBrush(QColor(255, 255, 255, 40) if ink.lightnessF() > 0.5 else QColor(15, 42, 56, 55))
        p.drawRoundedRect(sb, 3.5 * s, 3.5 * s)
        frac = (self._drag_seek if self._drag_seek is not None else (pos / dur if dur > 0 else 0))
        if not live:
            gr = QLinearGradient(sb.topLeft(), sb.topRight())
            gr.setColorAt(0, _q(Core.palette[0]) if Prefs.barColour.value == "cover" else _q(SKY))
            gr.setColorAt(1, _q(ORANGE))
            p.setBrush(gr)
            p.drawRoundedRect(QRectF(sb.x(), sb.y(), max(sb.height(), sb.width() * frac), sb.height()), 3.5 * s, 3.5 * s)
            p.setBrush(QColor("white"))
            p.setPen(QPen(QColor(0, 0, 0, 60), 1))
            p.drawEllipse(QPointF(sb.x() + sb.width() * frac, sb.center().y()), 6.5 * s, 6.5 * s)
        self._hit_add(sb.adjusted(0, -6 * s, 0, 6 * s), "seek")

    def _title_family(self):
        from ..art import fonts
        try:
            return fonts.family(Prefs.fontTitle.value)
        except Exception:
            return None

    def _paint_drawer_row(self, p, s, ink, y):
        win = self.mw
        items = [("EQ", "eq", win._drawer_open("eq")), ("PL", "pl", win._drawer_open("pl")), ("LY", "ly", win._drawer_open("ly")),
                 ("⏲", "sleep", bool(getattr(win, "sleep", None) and win.sleep.badge())), ("Mini", "mini", False),
                 ("x2" if self.s == 1 else "x1", "scale", False), ("▭", "shade", False)]
        x = 12 * s
        p.setFont(ui_font(10 * s, QFont.DemiBold))
        for lab, name, on in items:
            w = (16 + len(lab) * 7) * s
            r = QRectF(x, y + 3 * s, w, 18 * s)
            hov = self._hover == name
            p.setPen(QPen(QColor(255, 255, 255, 50) if ink.lightnessF() > 0.5 else QColor(15, 42, 56, 70), 1))
            p.setBrush(_q(ORANGE) if on else (QColor(255, 255, 255, 50 if hov else 22) if ink.lightnessF() > 0.5 else QColor(15, 42, 56, 40 if hov else 18)))
            p.drawRoundedRect(r, 9 * s, 9 * s)
            p.setPen(QColor("#2A1A00") if on else ink)
            p.drawText(r, Qt.AlignCenter, lab)
            self._hit_add(r, name)
            x += w + 6 * s
        tips = {"eq": t("Equaliser", "Chỉnh Âm"), "pl": t("Playlist, Library, Radio, Podcasts…", "Danh Sách, Thư Viện, Radio, Podcast…"),
                "ly": t("Lyrics", "Lời Bài Hát"), "sleep": t("Sleep timer", "Hẹn Giờ Tắt"), "mini": t("Mini player", "Trình Phát Mini"),
                "scale": t("Size x1 / x2", "Cỡ x1 / x2"), "shade": t("One-line bar (or double-click the title)", "Thu gọn 1 dòng (hoặc bấm đúp thanh tiêu đề)")}
        self.setToolTip(tips.get(self._hover, ""))

    def _paint_shade(self, p, s, st, ink, muted):
        from .. import app_info
        global APP_ICON
        if APP_ICON is None:
            APP_ICON = QImage(str(app_info.asset("app_icon_256.png")))
        W, H = self.width(), self.height()
        p.drawImage(QRectF(10 * s, (H - 18 * s) / 2, 18 * s, 18 * s), APP_ICON)
        title, sub, _fmt = self._texts()
        p.setFont(ui_font(12 * s, QFont.DemiBold, self._title_family()))
        p.setPen(ink)
        fm = QFontMetricsF(p.font())
        line = title + ((" – " + sub) if sub else "")
        avail = W - 250 * s
        p.drawText(QRectF(34 * s, 0, avail, H), Qt.AlignLeft | Qt.AlignVCenter, fm.elidedText(line, Qt.ElideRight, avail))
        lc = _q(skins2.lcd_colour(current_skin()))
        tf = QFont("Bahnschrift")
        tf.setFamilies(["Bahnschrift", "Segoe UI"])
        tf.setPixelSize(int(15 * s))
        p.setFont(tf)
        p.setPen(lc)
        p.drawText(QRectF(W - 212 * s, 0, 54 * s, H), Qt.AlignCenter, fmt_time(self.player.position() or 0))
        col = buttonColour(st.button)
        self._btn(p, PREV, W - 140 * s, H / 2, 18 * s, col, "prev")
        self._btn(p, PAUSE if self.player.is_playing() else PLAY, W - 112 * s, H / 2, 20 * s, _q(ORANGE), "play")
        self._btn(p, NEXT, W - 84 * s, H / 2, 18 * s, col, "next")
        r = QRectF(W - 62 * s, (H - 20 * s) / 2, 22 * s, 20 * s)
        self._icon_text(p, r, "▾", muted, 12 * s, "unshade")
        r2 = QRectF(W - 36 * s, (H - 20 * s) / 2, 22 * s, 20 * s)
        self._icon_text(p, r2, "✕", muted, 12 * s, "close")
        self._title_rect = QRectF(0, 0, W - 220 * s, H)

    # ---------------------------------------------------------------- mouse
    def _hit(self, pos):
        for rect, name in reversed(self._hits):
            if rect.contains(pos):
                return name
        return None

    def mouseMoveEvent(self, e):
        pos = e.position()
        if self._drag_seek is not None:
            r = self._seek_rect
            self._drag_seek = clamp((pos.x() - r.left()) / max(1.0, r.width()), 0, 1)
            self.update()
            return
        if self._drag_knob is not None:
            y0, v0 = self._drag_knob
            self._set_volume(v0 + (y0 - pos.y()) * 0.8 / self.s)
            self.update()
            return
        h = self._hit(pos)
        if h != self._hover:
            self._hover = h
            self.setCursor(Qt.PointingHandCursor if h not in (None, "lcd") else Qt.ArrowCursor)
            self.update()

    def leaveEvent(self, e):
        self._hover = None
        self.update()

    def mousePressEvent(self, e):
        if e.button() == Qt.RightButton:
            self.want_player_menu.emit(e.globalPosition().toPoint())
            return
        if e.button() != Qt.LeftButton:
            return
        pos = e.position()
        h = self._hit(pos)
        self._pressed = h
        if h == "seek" and self._kind() != "radio":
            r = self._seek_rect
            self._drag_seek = clamp((pos.x() - r.left()) / max(1.0, r.width()), 0, 1)
        elif h == "knob":
            self._drag_knob = (pos.y(), self._volume())
        elif h is None or h == "lcd" and not getattr(self, "_time_rect", QRectF()).contains(pos):
            wh = self.window().windowHandle()
            if wh is not None and hasattr(wh, "startSystemMove"):
                wh.startSystemMove()
            self._pressed = None
        self.update()

    def mouseReleaseEvent(self, e):
        if e.button() != Qt.LeftButton:
            return
        h = self._hit(e.position())
        pressed, self._pressed = self._pressed, None
        if self._drag_seek is not None:
            frac, self._drag_seek = self._drag_seek, None
            dur = self.player.duration() or 0
            if dur > 0:
                self.player.seek(frac * dur)
            self.update()
            return
        if self._drag_knob is not None:
            self._drag_knob = None
            return
        if h is None or h != pressed:
            self.update()
            return
        pl = self.player
        if h == "play":
            pl.toggle()
        elif h == "prev":
            pl.prev()
        elif h == "next":
            pl.next()
        elif h == "stop":
            pl.stop()
        elif h == "rec":
            self.want_record.emit()
        elif h == "lcd":
            if getattr(self, "_time_rect", QRectF()).contains(e.position()):
                self._remaining = not self._remaining
        elif h in ("eq", "pl", "ly"):
            self.want_drawer.emit(h)
        elif h == "sleep":
            self.want_sleep.emit()
        elif h == "mini":
            self.want_mini.emit()
        elif h == "scale":
            self.want_scale.emit()
        elif h in ("shade", "unshade"):
            self.want_shade.emit()
        elif h == "menu":
            self.want_menu.emit(self.mapToGlobal(e.position().toPoint()))
        elif h == "pin":
            self.want_pin.emit()
        elif h == "min":
            self.want_min.emit()
        elif h == "close":
            self.want_close.emit()
        self.update()

    def mouseDoubleClickEvent(self, e):
        tr_ = getattr(self, "_title_rect", None)
        if tr_ is not None and tr_.contains(e.position()) and self._hit(e.position()) is None:
            self.want_shade.emit()

    def wheelEvent(self, e):
        self._set_volume(self._volume() + (5 if e.angleDelta().y() > 0 else -5))
        self.update()
