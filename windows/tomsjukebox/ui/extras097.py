"""Tom's Jukebox 0.9.7 extras (Windows):
- Đổi Loa (choose the speakers / headphones) and Âm Thanh Độc Quyền (WASAPI exclusive mode)
- Tự Quét Khi Cắm Ổ Ngoài (a library drive comes back → rescan it)
- Sửa Thông Tin Hàng Loạt: rename files from a pattern, find missing album covers
- Chép Nhạc Ra USB Cho Xe (FLAC → MP3, tidy folders)
- Tổng Kết Năm ("Năm nay Tom nghe gì")
- Đồng Bộ Với Điện Thoại (favourites, playlists, podcasts, places in episodes) over the home Wi-Fi – no server
- Mở Cùng Windows
"""
import json
import os
import random
import re
import shutil
import socket
import threading
import time
from datetime import datetime
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

from PySide6.QtCore import QObject, Qt, QTimer, Signal
from PySide6.QtGui import QAction, QColor, QFont, QPainter
from PySide6.QtWidgets import (QCheckBox, QComboBox, QDialog, QFileDialog, QHBoxLayout, QLabel, QLineEdit, QListWidget,
                               QListWidgetItem, QMessageBox, QProgressBar, QPushButton, QTextEdit, QVBoxLayout, QWidget)

from .. import app_info, engine, scanner, tags, volumes, winint
from ..app_info import log
from ..art.prefs import Prefs
from ..art.themes import t

SYNC_PORT = 47820
DISCOVERY_PORT = 47821


# =========================================================================== Đổi Loa / WASAPI
def apply_output(win, announce=False):
    name = Prefs.outputDevice.value
    dev = None
    if name:
        for i, n in engine.output_devices():
            if n == name:
                dev = i
                break
    try:
        got = win.player.engine.reopen(dev, bool(Prefs.wasapiExclusive.value))
    except Exception as e:
        log.warning("output reopen failed: %s", e)
        got = None
    if announce:
        ex = win.player.engine.exclusive
        msg = t("Sound now goes to", "Âm thanh đang ra") + f": {got or '?'}"
        if Prefs.wasapiExclusive.value and not ex:
            msg += " — " + t("exclusive mode was refused, using shared mode", "chế độ độc quyền bị từ chối, dùng chế độ chung")
        elif ex:
            msg += " — " + t("exclusive (WASAPI)", "độc quyền (WASAPI)")
        win.toast(msg)


def fill_output_menu(win, menu):
    menu.clear()
    cur = Prefs.outputDevice.value
    a = menu.addAction(t("Windows Default", "Mặc Định Của Windows"))
    a.setCheckable(True)
    a.setChecked(not cur)
    a.triggered.connect(lambda: (setattr(Prefs.outputDevice, "value", ""), apply_output(win, True)))
    for _i, name in engine.output_devices():
        a = menu.addAction(name)
        a.setCheckable(True)
        a.setChecked(name == cur)
        a.triggered.connect(lambda _=False, n=name: (setattr(Prefs.outputDevice, "value", n), apply_output(win, True)))
    menu.addSeparator()
    a = menu.addAction(t("Exclusive Sound (WASAPI – bypasses the Windows mixer)", "Âm Thanh Độc Quyền (WASAPI – không qua bộ trộn Windows)"))
    a.setCheckable(True)
    a.setChecked(bool(Prefs.wasapiExclusive.value))
    a.triggered.connect(lambda on: (setattr(Prefs.wasapiExclusive, "value", bool(on)), apply_output(win, True)))


# =========================================================================== Tự quét ổ ngoài
class DriveWatcher(QObject):
    """Every 5 s: when a drive that holds a library folder comes back (USB / external disk plugged in), rescan it."""

    def __init__(self, win):
        super().__init__(win)
        self.win = win
        self.seen = set(volumes.drive_map(force=True).keys()) if hasattr(volumes, "drive_map") else set()
        self.timer = QTimer(self)
        self.timer.timeout.connect(self._check)
        self.timer.start(5000)

    def _check(self):
        if not Prefs.autoScanDrives.value:
            return
        try:
            now = set(volumes.drive_map(force=True).keys())
        except Exception:
            return
        new = now - self.seen
        self.seen = now
        if not new:
            return
        ids = [r["id"] for r in self.win.db.q("SELECT id, vol_serial FROM folders") if r["vol_serial"] in new]
        if ids:
            self.win.toast(t("Music drive plugged in – updating the library…", "Đã cắm ổ nhạc – đang cập nhật thư viện…"))
            self.win.rescan(ids)


# =========================================================================== Sửa hàng loạt
PATTERN_KEYS = {"track": "track_no", "disc": "disc_no", "title": "title", "artist": "artist", "album": "album",
                "albumartist": "albumartist", "year": "year", "genre": "genre"}


def safe(s):
    s = re.sub(r'[\\/:*?"<>|]+', " ", str(s or "")).strip().rstrip(".")
    return re.sub(r"\s+", " ", s)[:120]


def render_pattern(pattern, row):
    def rep(m):
        key, fmt = m.group(1), m.group(2)
        v = row[PATTERN_KEYS[key]] if key in PATTERN_KEYS else ""
        if v is None or v == "":
            return ""
        if fmt and isinstance(v, (int, float)):
            try:
                return format(int(v), fmt)
            except ValueError:
                return str(v)
        return safe(v)
    out = re.sub(r"\{(\w+)(?::([^}]+))?\}", rep, pattern)
    out = re.sub(r"\s*-\s*-\s*", " - ", out).strip(" -")
    return out or "untitled"


class BatchDialog(QDialog):
    """Đổi Tên File Theo Mẫu + Tìm Ảnh Bìa Còn Thiếu for the chosen songs."""

    def __init__(self, win, rows):
        super().__init__(win)
        self.win, self.rows = win, list(rows)
        self.setWindowTitle(t("Batch Tools", "Sửa Hàng Loạt") + f" ({len(self.rows)})")
        self.setMinimumWidth(620)
        v = QVBoxLayout(self)
        h = QLabel(t("Rename files from a pattern. Keys: {track:02} {disc} {title} {artist} {album} {albumartist} {year} {genre}",
                     "Đổi tên file theo mẫu. Có thể dùng: {track:02} {disc} {title} {artist} {album} {albumartist} {year} {genre}"))
        h.setWordWrap(True)
        h.setObjectName("Hint")
        v.addWidget(h)
        self.pat = QComboBox()
        self.pat.setEditable(True)
        for p in ("{track:02} - {title}", "{track:02} - {artist} - {title}", "{artist} - {title}", "{disc}-{track:02} {title}"):
            self.pat.addItem(p)
        self.pat.setCurrentText(win.db.get("rename_pattern") or "{track:02} - {title}")
        self.pat.currentTextChanged.connect(self._preview)
        v.addWidget(self.pat)
        self.prev = QListWidget()
        self.prev.setMinimumHeight(220)
        v.addWidget(self.prev, 1)
        row = QHBoxLayout()
        self.b_tags = QPushButton(t("Edit Info Of All…", "Sửa Thông Tin Tất Cả…"))
        self.b_tags.clicked.connect(self._tags)
        self.b_cov = QPushButton(t("Find Missing Covers", "Tìm Ảnh Bìa Còn Thiếu"))
        self.b_cov.clicked.connect(self._covers)
        self.b_go = QPushButton(t("Rename Files", "Đổi Tên File"))
        self.b_go.setObjectName("Primary")
        self.b_go.clicked.connect(self._rename)
        close = QPushButton(t("Close", "Đóng"))
        close.clicked.connect(self.accept)
        for b in (self.b_tags, self.b_cov):
            row.addWidget(b)
        row.addStretch()
        row.addWidget(close)
        row.addWidget(self.b_go)
        v.addLayout(row)
        self.status = QLabel("")
        self.status.setObjectName("Hint")
        v.addWidget(self.status)
        self._preview()

    def _plan(self):
        out = []
        pat = self.pat.currentText().strip() or "{title}"
        for r in self.rows:
            src = scanner.track_path(r)
            if not src:
                continue
            ext = os.path.splitext(src)[1]
            dst = os.path.join(os.path.dirname(src), render_pattern(pat, r) + ext)
            out.append((r, src, dst))
        return out

    def _preview(self):
        self.prev.clear()
        for _r, src, dst in self._plan()[:400]:
            same = os.path.normcase(src) == os.path.normcase(dst)
            it = QListWidgetItem(f"{os.path.basename(src)}   →   {os.path.basename(dst)}" + ("   ✓" if same else ""))
            self.prev.addItem(it)

    def _rename(self):
        self.win.db.set("rename_pattern", self.pat.currentText())
        n = bad = 0
        for r, src, dst in self._plan():
            if os.path.normcase(src) == os.path.normcase(dst):
                continue
            if os.path.exists(dst):
                bad += 1
                continue
            try:
                os.rename(src, dst)
                for ext in (".lrc", ".txt"):
                    a, b = os.path.splitext(src)[0] + ext, os.path.splitext(dst)[0] + ext
                    if os.path.exists(a) and not os.path.exists(b):
                        os.rename(a, b)
                serial, rel, _lab = volumes.split(dst)
                self.win.db.x("UPDATE tracks SET path=?, rel_path=?, vol_serial=? WHERE id=?", (dst, rel, serial, r["id"]))
                n += 1
            except OSError as e:
                log.info("rename failed %s: %s", src, e)
                bad += 1
        self.status.setText(t(f"{n} files renamed, {bad} skipped.", f"Đã đổi tên {n} file, bỏ qua {bad} file."))
        self.rows = [self.win.db.one("SELECT * FROM tracks WHERE id=?", (r["id"],)) or r for r in self.rows]
        self._preview()
        self.win.refresh_all()

    def _tags(self):
        from .dialogs import TagEditor
        d = TagEditor(self.win, self.rows)
        if d.exec():
            self.rows = [self.win.db.one("SELECT * FROM tracks WHERE id=?", (r["id"],)) or r for r in self.rows]
            self._preview()

    def _covers(self):
        from .. import online
        from .common import run_bg
        missing = {}
        for r in self.rows:
            if not r["art_key"]:
                missing.setdefault((r["albumartist"] or r["artist"] or "", r["album"] or ""), []).append(r)
        if not missing:
            self.status.setText(t("Every song already has a cover.", "Bài nào cũng đã có ảnh bìa."))
            return
        self.status.setText(t("Looking online (MusicBrainz / Cover Art Archive)…", "Đang tìm trên mạng (MusicBrainz / Cover Art Archive)…"))
        db = self.win.db

        def work():
            found = 0
            for (artist, album), rows in missing.items():
                if not album:
                    continue
                try:
                    hits = online.mb_search(artist, rows[0]["title"], album) or []
                    rel = next((h.get("release_id") for h in hits if h.get("release_id")), None)
                    data = online.cover_art(rel) if rel else None
                except Exception:
                    data = None
                if not data:
                    continue
                for r in rows:
                    p = scanner.track_path(r)
                    if p:
                        try:
                            tags.write(p, {}, cover=data)
                        except Exception:
                            pass
                found += 1
                time.sleep(1.1)        # MusicBrainz asks for at most one request per second
            return found

        def done(found):
            self.status.setText(t(f"Covers found for {found} albums. Rescan to see them.", f"Tìm được ảnh bìa cho {found} album. Bấm Quét Lại để thấy."))
            self.win.rescan()
        run_bg(work, done=done, failed=lambda e: self.status.setText(str(e)))


# =========================================================================== Chép nhạc ra USB cho xe
class UsbExportDialog(QDialog):
    def __init__(self, win, rows=None, title=""):
        super().__init__(win)
        self.win = win
        self.setWindowTitle(t("Copy Music To A USB Stick For The Car", "Chép Nhạc Ra USB Cho Xe"))
        self.setMinimumWidth(560)
        v = QVBoxLayout(self)
        h = QLabel(t("Most car stereos play MP3 best. FLAC / ALAC / WAV are made into MP3; MP3 files are copied as they are.",
                     "Đa số máy nghe nhạc trên xe đọc MP3 tốt nhất. FLAC / ALAC / WAV sẽ đổi sang MP3; file MP3 chép y nguyên."))
        h.setWordWrap(True)
        h.setObjectName("Hint")
        v.addWidget(h)
        self.src = QComboBox()
        self.src.addItem(t("Songs chosen now", "Các bài đang chọn") + (f" ({len(rows)})" if rows else ""), "rows")
        self.src.addItem(t("★ Favourites", "★ Yêu Thích"), "favs")
        for pl in win.db.q("SELECT id, name FROM playlists ORDER BY sort, name"):
            self.src.addItem("♫ " + (pl["name"] or "?"), pl["id"])
        self.rows = list(rows or [])
        if not self.rows:
            self.src.setCurrentIndex(1)
        v.addWidget(QLabel(t("What to copy", "Chép gì")))
        v.addWidget(self.src)
        v.addWidget(QLabel(t("MP3 quality", "Chất lượng MP3")))
        self.q = QComboBox()
        for k, lab in ((320, "320 kbps"), (256, "256 kbps"), (192, "192 kbps")):
            self.q.addItem(lab, k)
        v.addWidget(self.q)
        v.addWidget(QLabel(t("Folders on the stick", "Thư mục trên USB")))
        self.lay = QComboBox()
        self.lay.addItem(t("Playlist name / 01 Artist - Title.mp3", "Tên playlist / 01 Nghệ Sĩ - Tên Bài.mp3"), "pl")
        self.lay.addItem(t("Artist / Album / 01 Title.mp3", "Nghệ Sĩ / Album / 01 Tên Bài.mp3"), "aa")
        v.addWidget(self.lay)
        row = QHBoxLayout()
        self.dest = QLineEdit()
        self.dest.setPlaceholderText(t("USB stick (e.g. E:\\)", "Ổ USB (vd E:\\)"))
        b = QPushButton(t("Choose…", "Chọn…"))
        b.clicked.connect(self._pick)
        row.addWidget(self.dest, 1)
        row.addWidget(b)
        v.addLayout(row)
        self.prog = QProgressBar()
        self.prog.hide()
        v.addWidget(self.prog)
        self.status = QLabel("")
        self.status.setObjectName("Hint")
        self.status.setWordWrap(True)
        v.addWidget(self.status)
        bb = QHBoxLayout()
        bb.addStretch()
        c = QPushButton(t("Close", "Đóng"))
        c.clicked.connect(self.reject)
        self.go = QPushButton(t("Copy", "Chép"))
        self.go.setObjectName("Primary")
        self.go.clicked.connect(self._go)
        bb.addWidget(c)
        bb.addWidget(self.go)
        v.addLayout(bb)
        self._stop = False

    def _pick(self):
        d = QFileDialog.getExistingDirectory(self, t("USB stick", "Ổ USB"))
        if d:
            self.dest.setText(d)

    def _tracks(self):
        k = self.src.currentData()
        db = self.win.db
        if k == "rows":
            return self.rows, ""
        if k == "favs":
            return db.q("SELECT * FROM tracks WHERE fav=1 AND kind='music' ORDER BY artist, album, disc_no, track_no"), t("Favourites", "Yêu Thích")
        rows = db.q("SELECT t.* FROM playlist_items i JOIN tracks t ON t.id=i.track_id WHERE i.playlist_id=? ORDER BY i.pos", (k,))
        name = (db.one("SELECT name FROM playlists WHERE id=?", (k,)) or {"name": "Playlist"})["name"]
        return rows, name

    def _go(self):
        dest = self.dest.text().strip()
        if not dest or not os.path.isdir(dest):
            QMessageBox.information(self, self.windowTitle(), t("Please choose the USB stick first.", "Tom chọn ổ USB trước nha."))
            return
        rows, plname = self._tracks()
        if not rows:
            QMessageBox.information(self, self.windowTitle(), t("Nothing to copy.", "Không có bài nào để chép."))
            return
        self.go.setEnabled(False)
        self.prog.show()
        self.prog.setRange(0, len(rows))
        kbps, layout = self.q.currentData(), self.lay.currentData()
        from .common import run_bg

        def work(progress, stop):
            done = fails = 0
            for i, r in enumerate(rows):
                if stop():
                    break
                src = scanner.track_path(r)
                if not src or not os.path.exists(src):
                    fails += 1
                    continue
                if layout == "pl":
                    folder = os.path.join(dest, safe(plname or "Tom's Jukebox"))
                    name = f"{i + 1:02d} {safe(r['artist'])} - {safe(r['title'])}"
                else:
                    folder = os.path.join(dest, safe(r["albumartist"] or r["artist"] or "Unknown"), safe(r["album"] or "Unknown"))
                    name = f"{int(r['track_no'] or i + 1):02d} {safe(r['title'])}"
                os.makedirs(folder, exist_ok=True)
                try:
                    if os.path.splitext(src)[1].lower() == ".mp3":
                        out = os.path.join(folder, name + ".mp3")
                        if not os.path.exists(out):
                            shutil.copy2(src, out)
                    else:
                        out = os.path.join(folder, name + ".mp3")
                        if not os.path.exists(out):
                            to_mp3(src, out, kbps)
                            try:
                                tags.write(out, {"title": r["title"], "artist": r["artist"], "album": r["album"],
                                                 "albumartist": r["albumartist"], "track_no": r["track_no"], "year": r["year"]})
                            except Exception:
                                pass
                    done += 1
                except Exception as e:
                    log.info("usb export failed %s: %s", src, e)
                    fails += 1
                progress((i + 1, len(rows), os.path.basename(src)))
            return done, fails

        def prog(a):
            n, total, f = a
            self.prog.setValue(n)
            self.status.setText(f"{n}/{total}  {f}")

        def fin(res):
            d, f = res
            self.go.setEnabled(True)
            self.status.setText(t(f"Done: {d} songs on the stick, {f} could not be copied. Eject the stick in Windows before pulling it out.",
                                  f"Xong: {d} bài đã chép ra USB, {f} bài không chép được. Nhớ bấm Eject trong Windows trước khi rút USB."))
        run_bg(work, done=fin, progress=prog, with_progress=True,
               failed=lambda e: (self.go.setEnabled(True), self.status.setText(str(e))))


def to_mp3(src, out, kbps=320):
    """Decode anything PyAV reads and write an MP3 (LAME) at kbps."""
    import av
    tmp = out + ".part"
    with av.open(src) as ic:
        ist = next(s for s in ic.streams if s.type == "audio")
        with av.open(tmp, "w", format="mp3") as oc:
            ost = oc.add_stream("libmp3lame", rate=44100)
            ost.bit_rate = int(kbps) * 1000
            try:
                ost.layout = "stereo"
            except Exception:
                pass
            res = av.AudioResampler(format="s16p", layout="stereo", rate=44100)
            for frame in ic.decode(ist):
                frame.pts = None
                for f in res.resample(frame):
                    for pkt in ost.encode(f):
                        oc.mux(pkt)
            for f in res.resample(None):
                for pkt in ost.encode(f):
                    oc.mux(pkt)
            for pkt in ost.encode(None):
                oc.mux(pkt)
    os.replace(tmp, out)


# =========================================================================== Tổng kết năm
def year_stats(db, year=None):
    year = year or datetime.now().year
    a = time.mktime(datetime(year, 1, 1).timetuple())
    b = time.mktime(datetime(year + 1, 1, 1).timetuple())
    hist = db.q("SELECT h.track_id, h.played_at, t.title, t.artist, t.album, t.genre, t.duration, t.art_key "
                "FROM history h JOIN tracks t ON t.id=h.track_id WHERE h.played_at>=? AND h.played_at<?", (a, b))
    songs, artists, genres, albums, months, hours = {}, {}, {}, {}, [0] * 12, [0] * 24
    secs = 0.0
    for h in hist:
        key = (h["title"], h["artist"])
        songs[key] = songs.get(key, 0) + 1
        if h["artist"]:
            artists[h["artist"]] = artists.get(h["artist"], 0) + 1
        if h["genre"]:
            genres[h["genre"]] = genres.get(h["genre"], 0) + 1
        if h["album"]:
            albums[h["album"]] = albums.get(h["album"], 0) + 1
        secs += float(h["duration"] or 0)
        lt = time.localtime(h["played_at"])
        months[lt.tm_mon - 1] += 1
        hours[lt.tm_hour] += 1
    top = lambda d, n=5: sorted(d.items(), key=lambda kv: -kv[1])[:n]  # noqa: E731
    return {"year": year, "plays": len(hist), "hours": secs / 3600, "songs": top(songs), "artists": top(artists),
            "genres": top(genres), "albums": top(albums, 3), "months": months, "hours_of_day": hours,
            "new_songs": len(songs)}


class RecapCard(QWidget):
    """A big colourful page like a 'Wrapped' card."""

    def __init__(self, st):
        super().__init__()
        self.st = st
        self.setMinimumSize(560, 640)

    def paintEvent(self, e):
        from PySide6.QtCore import QRectF
        from PySide6.QtGui import QLinearGradient
        st = self.st
        p = QPainter(self)
        p.setRenderHint(QPainter.Antialiasing)
        W, H = self.width(), self.height()
        g = QLinearGradient(0, 0, W, H)
        g.setColorAt(0, QColor("#0D2C40"))
        g.setColorAt(0.55, QColor("#0E88AA"))
        g.setColorAt(1, QColor("#FBB040"))
        p.setPen(Qt.NoPen)
        p.setBrush(g)
        p.drawRoundedRect(QRectF(0, 0, W, H), 22, 22)

        def txt(x, y, w, h, s, px, bold=False, col="white", align=Qt.AlignLeft | Qt.AlignVCenter):
            f = QFont()
            f.setPixelSize(px)
            f.setBold(bold)
            p.setFont(f)
            p.setPen(QColor(col))
            p.drawText(QRectF(x, y, w, h), align, s)
        txt(28, 20, W - 56, 30, t("Tom's Jukebox · Year In Music", "Tom's Jukebox · Tổng Kết Năm"), 15, True, "#FFE2A8")
        txt(28, 50, W - 56, 60, t(f"Your {st['year']} in music", f"Năm {st['year']} Tom nghe gì"), 36, True)
        txt(28, 116, W / 2, 50, f"{st['plays']:,}".replace(",", "."), 40, True)
        txt(28, 160, W / 2, 24, t("songs played", "lượt nghe"), 14, False, "#CFE3EC")
        hrs = st["hours"]
        txt(W / 2, 116, W / 2 - 28, 50, (f"{hrs:.0f} " + t("h", "giờ")) if hrs >= 1 else (f"{hrs * 60:.0f} " + t("min", "phút")), 40, True)
        txt(W / 2, 160, W / 2 - 28, 24, t("of music", "nghe nhạc"), 14, False, "#CFE3EC")
        y = 200
        txt(28, y, W - 56, 26, t("Top songs", "Bài nghe nhiều nhất"), 17, True, "#FFE2A8")
        y += 28
        for i, ((title, artist), n) in enumerate(st["songs"]):
            txt(28, y, W - 120, 22, f"{i + 1}.  {title}  —  {artist or ''}", 14)
            txt(W - 100, y, 72, 22, f"{n}×", 14, False, "#CFE3EC", Qt.AlignRight | Qt.AlignVCenter)
            y += 22
        y += 10
        txt(28, y, W / 2 - 40, 26, t("Top artists", "Nghệ sĩ hàng đầu"), 17, True, "#FFE2A8")
        txt(W / 2, y, W / 2 - 28, 26, t("Top genres", "Thể loại hàng đầu"), 17, True, "#FFE2A8")
        y += 28
        for i in range(5):
            if i < len(st["artists"]):
                txt(28, y + i * 22, W / 2 - 40, 22, f"{i + 1}.  {st['artists'][i][0]}", 14)
            if i < len(st["genres"]):
                txt(W / 2, y + i * 22, W / 2 - 28, 22, f"{i + 1}.  {st['genres'][i][0]}", 14)
        y += 5 * 22 + 16
        txt(28, y, W - 56, 26, t("Month by month", "Theo từng tháng"), 17, True, "#FFE2A8")
        y += 30
        mx = max(st["months"]) or 1
        bw = (W - 56) / 12
        for i, n in enumerate(st["months"]):
            bh = 70 * n / mx
            p.setPen(Qt.NoPen)
            p.setBrush(QColor(255, 255, 255, 210))
            p.drawRoundedRect(QRectF(28 + i * bw + 4, y + 70 - bh, bw - 8, max(2, bh)), 4, 4)
            txt(28 + i * bw, y + 72, bw, 16, str(i + 1), 10, False, "#E8F6FB", Qt.AlignCenter)
        busiest = max(range(24), key=lambda h: st["hours_of_day"][h]) if st["plays"] else None
        if busiest is not None:
            txt(28, H - 44, W - 56, 24, t(f"You listen most around {busiest}:00.", f"Tom hay nghe nhạc nhất vào khoảng {busiest} giờ."), 14, False, "#2A1A00")
        p.end()


class RecapDialog(QDialog):
    def __init__(self, win):
        super().__init__(win)
        self.win = win
        self.setWindowTitle(t("Year In Music", "Tổng Kết Năm"))
        v = QVBoxLayout(self)
        row = QHBoxLayout()
        self.year = QComboBox()
        now = datetime.now().year
        years = sorted({time.localtime(r["played_at"]).tm_year for r in win.db.q("SELECT played_at FROM history")} | {now}, reverse=True)
        for y in years:
            self.year.addItem(str(y), y)
        self.year.currentIndexChanged.connect(self._load)
        row.addWidget(QLabel(t("Year", "Năm")))
        row.addWidget(self.year)
        row.addStretch()
        b = QPushButton(t("Save As Picture…", "Lưu Thành Hình…"))
        b.clicked.connect(self._save)
        row.addWidget(b)
        v.addLayout(row)
        self.host = QVBoxLayout()
        v.addLayout(self.host, 1)
        self.card = None
        self._load()

    def _load(self):
        st = year_stats(self.win.db, self.year.currentData())
        if self.card is not None:
            self.card.setParent(None)
        self.card = RecapCard(st)
        self.host.addWidget(self.card)

    def _save(self):
        f, _ = QFileDialog.getSaveFileName(self, self.windowTitle(), f"TomsJukebox-{self.year.currentData()}.png", "PNG (*.png)")
        if f:
            self.card.grab().save(f)


# =========================================================================== Đồng bộ với điện thoại
def track_key(title, artist):
    norm = lambda s: re.sub(r"[^\w]+", " ", (s or "").lower()).strip()  # noqa: E731
    return f"{norm(title)}|{norm(artist)}"


def sync_state(db):
    favs = [track_key(r["title"], r["artist"]) for r in db.q("SELECT title, artist FROM tracks WHERE fav=1 AND kind='music'")]
    pls = []
    for pl in db.q("SELECT id, name FROM playlists WHERE smart_rules IS NULL OR smart_rules=''"):
        items = db.q("SELECT t.title, t.artist FROM playlist_items i JOIN tracks t ON t.id=i.track_id WHERE i.playlist_id=? ORDER BY i.pos", (pl["id"],))
        pls.append({"name": pl["name"], "tracks": [track_key(r["title"], r["artist"]) for r in items]})
    pods = [{"title": r["title"], "feed": r["feed"]} for r in db.q("SELECT * FROM podcasts")] if _has_table(db, "podcasts") else []
    pos = []
    try:
        for r in db.q("SELECT guid, position FROM episodes WHERE position>5"):
            pos.append({"guid": r["guid"], "pos": r["position"]})
    except Exception:
        pass
    return {"app": "TomsJukebox", "from": "windows", "version": app_info.VERSION, "at": time.time(),
            "favourites": favs, "playlists": pls, "podcasts": pods, "positions": pos}


def _has_table(db, name):
    return bool(db.one("SELECT name FROM sqlite_master WHERE type='table' AND name=?", (name,)))


def merge_state(db, st):
    """Adds what the phone has (never deletes anything here). Returns a short summary."""
    added_f = added_p = added_pod = 0
    keymap = {}
    for r in db.q("SELECT id, title, artist, fav FROM tracks WHERE kind='music'"):
        keymap.setdefault(track_key(r["title"], r["artist"]), []).append(r)
    for k in st.get("favourites", []):
        for r in keymap.get(k, []):
            if not r["fav"]:
                db.x("UPDATE tracks SET fav=1 WHERE id=?", (r["id"],))
                added_f += 1
    for pl in st.get("playlists", []):
        name = (pl.get("name") or "").strip()
        if not name:
            continue
        ids = [keymap[k][0]["id"] for k in pl.get("tracks", []) if k in keymap]
        row = db.one("SELECT id FROM playlists WHERE name=?", (name,))
        if row is None:
            pid = db.x("INSERT INTO playlists(name, created) VALUES(?,?)", (name, time.time()))
            for i, tid in enumerate(ids):
                db.x("INSERT INTO playlist_items(playlist_id,pos,track_id) VALUES(?,?,?)", (pid, i, tid))
            added_p += 1
        else:
            have = {r["track_id"] for r in db.q("SELECT track_id FROM playlist_items WHERE playlist_id=?", (row["id"],))}
            n = len(have)
            for tid in ids:
                if tid not in have:
                    db.x("INSERT INTO playlist_items(playlist_id,pos,track_id) VALUES(?,?,?)", (row["id"], n, tid))
                    n += 1
    if _has_table(db, "podcasts"):
        have = {r["feed"] for r in db.q("SELECT feed FROM podcasts")}
        for p in st.get("podcasts", []):
            if p.get("feed") and p["feed"] not in have:
                try:
                    db.x("INSERT INTO podcasts(title, feed) VALUES(?,?)", (p.get("title") or p["feed"], p["feed"]))
                    added_pod += 1
                except Exception:
                    pass
    for e in st.get("positions", []):
        try:
            db.x("UPDATE episodes SET position=? WHERE guid=? AND (position IS NULL OR position<?)", (e["pos"], e["guid"], e["pos"]))
        except Exception:
            pass
    return {"favourites": added_f, "playlists": added_p, "podcasts": added_pod}


class _SyncBus(QObject):
    synced = Signal(str)


class SyncServer:
    """The phone finds the computer on the home Wi-Fi (UDP broadcast) and talks to it with a 6-digit PIN."""

    def __init__(self, win):
        self.win = win
        self.bus = _SyncBus()
        self.bus.synced.connect(win.toast)
        self.httpd = None
        self.udp = None
        if not Prefs.syncPin.value:
            Prefs.syncPin.value = "%06d" % random.randint(0, 999999)

    @staticmethod
    def local_ip():
        try:
            s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            s.connect(("10.255.255.255", 1))
            ip = s.getsockname()[0]
            s.close()
            return ip
        except OSError:
            return "127.0.0.1"

    def start(self):
        if self.httpd:
            return True
        win, bus = self.win, self.bus
        pin = Prefs.syncPin.value

        class H(BaseHTTPRequestHandler):
            def log_message(self, *a):
                pass

            def _ok(self):
                return self.headers.get("X-Pin") == pin

            def _send(self, code, obj):
                data = json.dumps(obj, ensure_ascii=False).encode("utf-8")
                self.send_response(code)
                self.send_header("Content-Type", "application/json; charset=utf-8")
                self.send_header("Content-Length", str(len(data)))
                self.end_headers()
                self.wfile.write(data)

            def do_GET(self):
                if self.path.startswith("/hello"):
                    self._send(200, {"app": "TomsJukebox", "name": socket.gethostname()})
                    return
                if not self._ok():
                    self._send(403, {"error": "pin"})
                    return
                if self.path.startswith("/sync"):
                    from ..db import DB
                    d = DB(str(win.db.path)) if hasattr(win.db, "path") else win.db
                    try:
                        self._send(200, sync_state(d))
                    finally:
                        if d is not win.db:
                            d.close()
                    return
                self._send(404, {})

            def do_POST(self):
                if not self._ok():
                    self._send(403, {"error": "pin"})
                    return
                n = int(self.headers.get("Content-Length") or 0)
                try:
                    st = json.loads(self.rfile.read(n).decode("utf-8"))
                except ValueError:
                    self._send(400, {})
                    return
                from ..db import DB
                d = DB(str(win.db.path)) if hasattr(win.db, "path") else win.db
                try:
                    res = merge_state(d, st)
                finally:
                    if d is not win.db:
                        d.close()
                self._send(200, res)
                bus.synced.emit(t(f"Synced with the phone: +{res['favourites']} ★, +{res['playlists']} playlists, +{res['podcasts']} podcasts",
                                  f"Đã đồng bộ với điện thoại: +{res['favourites']} ★, +{res['playlists']} playlist, +{res['podcasts']} podcast"))
        try:
            self.httpd = ThreadingHTTPServer(("0.0.0.0", SYNC_PORT), H)
        except OSError as e:
            log.info("sync server failed: %s", e)
            return False
        threading.Thread(target=self.httpd.serve_forever, daemon=True, name="sync-http").start()
        threading.Thread(target=self._discovery, daemon=True, name="sync-udp").start()
        return True

    def _discovery(self):
        try:
            s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            s.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
            s.bind(("", DISCOVERY_PORT))
            self.udp = s
            while self.httpd:
                data, addr = s.recvfrom(256)
                if data.startswith(b"TOMSJUKEBOX?"):
                    s.sendto(json.dumps({"app": "TomsJukebox", "name": socket.gethostname(), "port": SYNC_PORT}).encode(), addr)
        except OSError as e:
            log.info("sync discovery stopped: %s", e)

    def stop(self):
        if self.httpd:
            self.httpd.shutdown()
            self.httpd = None
        if self.udp:
            try:
                self.udp.close()
            except OSError:
                pass
            self.udp = None


class SyncDialog(QDialog):
    def __init__(self, win):
        super().__init__(win)
        self.win = win
        self.setWindowTitle(t("Sync With The Phone", "Đồng Bộ Với Điện Thoại"))
        self.setMinimumWidth(480)
        v = QVBoxLayout(self)
        h = QLabel(t("Phone and computer on the same home Wi-Fi. On the phone: Tom's Jukebox › More › Sync With The Computer, then type the PIN. "
                     "Favourites ★, playlists, followed podcasts and where you stopped in episodes are added both ways. Nothing is deleted and nothing goes to the internet.",
                     "Điện thoại và máy tính cùng mạng Wi-Fi trong nhà. Trên điện thoại: Tom's Jukebox › Thêm › Đồng Bộ Với Máy Tính, rồi gõ mã PIN. "
                     "Yêu Thích ★, playlist, kênh podcast đang theo dõi và chỗ nghe dở được thêm qua lại hai bên. Không xoá gì, không gửi gì lên mạng."))
        h.setWordWrap(True)
        v.addWidget(h)
        self.on = QCheckBox(t("Allow syncing (Windows may ask to allow Tom's Jukebox on private networks)",
                              "Cho phép đồng bộ (Windows có thể hỏi cho phép Tom's Jukebox trên mạng riêng)"))
        self.on.setChecked(bool(Prefs.syncOn.value))
        self.on.toggled.connect(self._toggle)
        v.addWidget(self.on)
        self.info = QLabel("")
        f = self.info.font()
        f.setPointSizeF(f.pointSizeF() + 4)
        f.setBold(True)
        self.info.setFont(f)
        v.addWidget(self.info)
        b = QPushButton(t("New PIN", "Đổi Mã PIN"))
        b.clicked.connect(self._new_pin)
        c = QPushButton(t("Close", "Đóng"))
        c.clicked.connect(self.accept)
        row = QHBoxLayout()
        row.addWidget(b)
        row.addStretch()
        row.addWidget(c)
        v.addLayout(row)
        self._show()

    def _show(self):
        srv = getattr(self.win, "sync_server", None)
        if Prefs.syncOn.value and srv and srv.httpd:
            self.info.setText(f"PIN: {Prefs.syncPin.value}    IP: {srv.local_ip()}")
        else:
            self.info.setText(t("Syncing is off.", "Đang tắt đồng bộ."))

    def _toggle(self, on):
        Prefs.syncOn.value = bool(on)
        self.win.sync_apply()
        self._show()

    def _new_pin(self):
        Prefs.syncPin.value = "%06d" % random.randint(0, 999999)
        if getattr(self.win, "sync_server", None):
            self.win.sync_server.stop()
            self.win.sync_server = None
        self.win.sync_apply()
        self._show()


# =========================================================================== wiring into the window
def install(win):
    win.drive_watcher = DriveWatcher(win)
    win.sync_server = None
    if Prefs.outputDevice.value or Prefs.wasapiExclusive.value:
        QTimer.singleShot(500, lambda: apply_output(win))
    if Prefs.syncOn.value:
        QTimer.singleShot(1500, win.sync_apply)
    if Prefs.startWithWindows.value:
        winint.set_start_with_windows(True, bool(Prefs.startMinimised.value))
