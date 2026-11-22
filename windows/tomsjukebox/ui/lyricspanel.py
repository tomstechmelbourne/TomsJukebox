"""Lyrics for the jetAudio window: the LY drawer (Lời Bài Hát) and the desktop lyrics line (Lời Bài Hát Nổi Trên Màn Hình).
Both read the lyrics the Now Playing page has already loaded (.lrc next to the song, the cache, or LRCLIB online)."""
from PySide6.QtCore import QPointF, QRectF, Qt
from PySide6.QtGui import QColor, QFont, QFontMetricsF, QPainter, QPainterPath, QPen
from PySide6.QtWidgets import QApplication, QFrame, QMenu, QWidget

from ..art.prefs import Prefs
from ..art.themes import ORANGE, t
from . import theme
from .artplayer import ticker


def lyrics_state(mw):
    """(lines, index of the current line or -1, timed?)"""
    now = getattr(mw, "pages", {}).get("now")
    if now is None:
        return [], -1, False
    timed = getattr(now, "timed", None) or []
    if timed:
        pos = mw.player.position() + 0.3
        idx = -1
        for i, (tt, _l) in enumerate(timed):
            if tt <= pos:
                idx = i
            else:
                break
        return [ln or "♪" for _t, ln in timed], idx, True
    lines = [now.lyr.item(i).text() for i in range(now.lyr.count())]
    return lines, -1, False


class LyricsPanel(QFrame):
    def __init__(self, mw):
        super().__init__(mw)
        self.mw = mw
        self.size_step = 0
        self.setMinimumHeight(118)
        self.setMaximumHeight(118)
        ticker().tick.connect(self._tick)
        self._last = None

    def _tick(self):
        if not self.isVisible():
            return
        st = lyrics_state(self.mw)
        key = (len(st[0]), st[1])
        if key != self._last:
            self._last = key
            self.update()

    def mousePressEvent(self, e):
        r = self.rect()
        if e.position().y() < 26 and e.position().x() > r.width() - 120:
            x = e.position().x() - (r.width() - 120)
            if x < 30:
                self.size_step = max(-2, self.size_step - 1)
            elif x < 60:
                self.size_step = min(4, self.size_step + 1)
            else:
                self.mw.toggle_desk_lyrics()
            self.update()

    def paintEvent(self, e):
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        p.setRenderHint(QPainter.TextAntialiasing)
        W, H = self.width(), self.height()
        ink = QColor(theme.c("ink"))
        muted = QColor(theme.c("muted"))
        f = QFont()
        f.setPixelSize(13)
        f.setBold(True)
        p.setFont(f)
        p.setPen(ink)
        p.drawText(QRectF(12, 4, 200, 20), Qt.AlignLeft | Qt.AlignVCenter, t("Lyrics", "Lời Bài Hát"))
        f.setBold(False)
        f.setPixelSize(11)
        p.setFont(f)
        p.setPen(muted)
        p.drawText(QRectF(W - 120, 4, 108, 20), Qt.AlignRight | Qt.AlignVCenter, "A-   A+   ⧉ " + t("Desktop", "Nổi"))
        lines, idx, timed = lyrics_state(self.mw)
        if not lines:
            lines = [t("No lyrics found for this song.", "Chưa tìm thấy lời bài hát này.")]
        base = 12 + self.size_step
        if timed and idx >= 0:
            show = [(lines[i] if 0 <= i < len(lines) else "", i == idx) for i in range(idx - 1, idx + 3)]
        elif timed:
            show = [(ln, False) for ln in lines[:4]]
        else:
            show = [(ln, i == 0) for i, ln in enumerate(lines[:4])]
        y = 30
        for text, cur in show:
            ff = QFont()
            ff.setPixelSize(base + (3 if cur else 0))
            ff.setBold(cur)
            p.setFont(ff)
            p.setPen(QColor(ORANGE.q()) if cur and timed else (ink if cur else muted))
            fm = QFontMetricsF(ff)
            p.drawText(QRectF(8, y, W - 16, base + 8), Qt.AlignCenter, fm.elidedText(text, Qt.ElideRight, W - 24))
            y += base + 8
        p.end()


class DeskLyrics(QWidget):
    """The floating line of lyrics on the desktop: always on top, drag to move, right-click for size / close."""

    def __init__(self, mw):
        super().__init__(None, Qt.Tool | Qt.FramelessWindowHint | Qt.WindowStaysOnTopHint)
        self.mw = mw
        self.setAttribute(Qt.WA_TranslucentBackground, True)
        self.setAttribute(Qt.WA_ShowWithoutActivating, True)
        self.px = 30
        self.resize(900, 110)
        self._drag = None
        self._last = None
        ticker().tick.connect(self._tick)
        self.destroyed.connect(lambda *_: None)
        pos = Prefs.deskLyricsPos.value
        scr = QApplication.primaryScreen().availableGeometry()
        try:
            x, y, px = [int(v) for v in pos.split(",")]
            self.px = px
            self.move(x, y)
        except (ValueError, AttributeError):
            self.move(scr.center().x() - 450, scr.bottom() - 170)
        self._fit()

    def _fit(self):
        self.resize(max(600, int(self.px * 30)), int(self.px * 2.6 + 20))

    def _tick(self):
        if not self.isVisible():
            return
        st = lyrics_state(self.mw)
        key = (len(st[0]), st[1], self.mw.player.current and self.mw.player.current.title)
        if key != self._last:
            self._last = key
            self.update()

    def _save(self):
        Prefs.deskLyricsPos.value = f"{self.x()},{self.y()},{self.px}"

    def mousePressEvent(self, e):
        if e.button() == Qt.LeftButton:
            self._drag = e.globalPosition().toPoint() - self.frameGeometry().topLeft()
        elif e.button() == Qt.RightButton:
            m = QMenu(self)
            m.addAction(t("Bigger", "Chữ To Hơn"), lambda: self._resize(4))
            m.addAction(t("Smaller", "Chữ Nhỏ Hơn"), lambda: self._resize(-4))
            m.addSeparator()
            m.addAction(t("Close desktop lyrics", "Tắt lời bài hát nổi"), self.mw.toggle_desk_lyrics)
            m.exec(e.globalPosition().toPoint())

    def _resize(self, d):
        self.px = max(16, min(64, self.px + d))
        self._fit()
        self._save()
        self.update()

    def mouseMoveEvent(self, e):
        if self._drag is not None:
            self.move(e.globalPosition().toPoint() - self._drag)

    def mouseReleaseEvent(self, e):
        self._drag = None
        self._save()

    def _outlined(self, p, rect, text, px, fill, bold=True):
        f = QFont()
        f.setPixelSize(px)
        f.setBold(bold)
        fm = QFontMetricsF(f)
        text = fm.elidedText(text, Qt.ElideRight, rect.width())
        path = QPainterPath()
        x = rect.left() + (rect.width() - fm.horizontalAdvance(text)) / 2
        path.addText(QPointF(x, rect.top() + fm.ascent()), f, text)
        p.setPen(QPen(QColor(0, 0, 0, 200), max(2.0, px / 9), Qt.SolidLine, Qt.RoundCap, Qt.RoundJoin))
        p.setBrush(Qt.NoBrush)
        p.drawPath(path)
        p.setPen(Qt.NoPen)
        p.setBrush(fill)
        p.drawPath(path)

    def paintEvent(self, e):
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        W = self.width()
        lines, idx, timed = lyrics_state(self.mw)
        it = self.mw.player.current
        if timed and idx >= 0:
            cur = lines[idx]
            nxt = lines[idx + 1] if idx + 1 < len(lines) else ""
        elif lines and not timed:
            cur = it.title if it else "Tom's Jukebox"
            nxt = t("(these lyrics have no timing)", "(lời bài hát này không có giờ chạy)")
        else:
            cur = (it.title if it else "Tom's Jukebox")
            nxt = (it.get("artist") or "") if it else ""
        if self.underMouse():
            p.setPen(Qt.NoPen)
            p.setBrush(QColor(0, 0, 0, 70))
            p.drawRoundedRect(QRectF(0, 0, W, self.height()), 16, 16)
        self._outlined(p, QRectF(10, 6, W - 20, self.px * 1.4), cur, self.px, QColor(ORANGE.q()))
        self._outlined(p, QRectF(10, 10 + self.px * 1.35, W - 20, self.px), nxt, int(self.px * 0.62), QColor("white"), bold=False)
        p.end()

    def enterEvent(self, e):
        self.update()

    def leaveEvent(self, e):
        self.update()
