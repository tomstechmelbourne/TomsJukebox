"""Tự Làm Skin: Tom picks a background picture, colours, LCD colour and edge light, sees it live, and saves it as his own skin."""
import os
import shutil

from PySide6.QtCore import Qt
from PySide6.QtWidgets import (QComboBox, QDialog, QFileDialog, QHBoxLayout, QLabel, QLineEdit, QListWidget,
                               QListWidgetItem, QMessageBox, QPushButton, QSlider, QVBoxLayout, QWidget)

from ..art import skins2
from ..art.prefs import Prefs
from ..art.themes import EdgeEffects, t
from .. import app_info


def _hue_to_rgb(h, s=0.75, v=0.95):
    from PySide6.QtGui import QColor
    c = QColor.fromHsvF(h / 360.0, s, v)
    return 0xFF000000 | (c.red() << 16) | (c.green() << 8) | c.blue()


class SkinMaker(QDialog):
    def __init__(self, parent=None, edit_index=None):
        super().__init__(parent)
        self.setWindowTitle(t("Make Your Own Skin", "Tự Làm Skin"))
        self.setMinimumWidth(560)
        self.idx = edit_index
        cs = skins2.customs()
        self.data = dict(cs[edit_index]) if edit_index is not None and edit_index < len(cs) else {
            "name": t("My Skin", "Skin Của Tom"), "base1": 0xFF1E4A63, "base2": 0xFF0D2C40, "text": 0xFFFFFFFF,
            "btn": 0xFFFFFFFF, "border": 0x40FFFFFF, "lcd": 0xFF7EE3C1, "edge": 0, "dim": 0.3, "imgAlpha": 0.85, "image": ""}
        self._old = Prefs.skin.value
        v = QVBoxLayout(self)
        top = QHBoxLayout()
        self.lst = QListWidget()
        self.lst.setMaximumWidth(170)
        self._fill_list()
        self.lst.itemClicked.connect(self._pick)
        top.addWidget(self.lst)
        form = QVBoxLayout()
        self.name = QLineEdit(self.data["name"])
        form.addWidget(QLabel(t("Name", "Tên Skin")))
        form.addWidget(self.name)
        bimg = QPushButton(t("Choose Background Picture…", "Chọn Ảnh Nền…"))
        bimg.clicked.connect(self._image)
        self.img_lab = QLabel(os.path.basename(self.data.get("image", "")) or t("(no picture – colours only)", "(không có ảnh – chỉ dùng màu)"))
        self.img_lab.setObjectName("Hint")
        form.addWidget(bimg)
        form.addWidget(self.img_lab)
        self.sliders = {}
        for key, label in (("base1", t("Top colour", "Màu trên")), ("base2", t("Bottom colour", "Màu dưới")),
                           ("btn", t("Button colour", "Màu nút")), ("lcd", t("LCD colour", "Màu màn hình LCD"))):
            form.addWidget(QLabel(label))
            s = QSlider(Qt.Horizontal)
            s.setRange(-1, 359)
            s.setValue(-1 if self.data[key] in (0xFFFFFFFF,) else self._hue(self.data[key]))
            s.valueChanged.connect(lambda val, k=key: self._set_col(k, val))
            form.addWidget(s)
            self.sliders[key] = s
        form.addWidget(QLabel(t("Darken the picture", "Làm tối ảnh nền")))
        self.dim = QSlider(Qt.Horizontal)
        self.dim.setRange(0, 90)
        self.dim.setValue(int(float(self.data.get("dim", 0.3)) * 100))
        self.dim.valueChanged.connect(lambda val: self._set("dim", val / 100))
        form.addWidget(self.dim)
        form.addWidget(QLabel(t("Edge light", "Ánh sáng chạy viền")))
        self.edge = QComboBox()
        for i in range(len(EdgeEffects.names)):
            self.edge.addItem(EdgeEffects.name(i), i)
        self.edge.setCurrentIndex(int(self.data.get("edge", 0)))
        self.edge.currentIndexChanged.connect(lambda i: self._set("edge", i))
        form.addWidget(self.edge)
        top.addLayout(form, 1)
        v.addLayout(top)
        hint = QLabel(t("The player behind this window shows your skin while you change it.",
                        "Thanh phát nhạc phía sau đổi theo ngay khi Tom chỉnh."))
        hint.setObjectName("Hint")
        hint.setWordWrap(True)
        v.addWidget(hint)
        row = QHBoxLayout()
        self.b_del = QPushButton(t("Delete", "Xoá"))
        self.b_del.clicked.connect(self._delete)
        self.b_del.setEnabled(self.idx is not None)
        b_new = QPushButton(t("New", "Tạo Mới"))
        b_new.clicked.connect(self._new)
        b_cancel = QPushButton(t("Cancel", "Huỷ"))
        b_cancel.clicked.connect(self.reject)
        b_save = QPushButton(t("Save And Use", "Lưu Và Dùng"))
        b_save.setObjectName("Primary")
        b_save.clicked.connect(self._save)
        row.addWidget(self.b_del)
        row.addWidget(b_new)
        row.addStretch()
        row.addWidget(b_cancel)
        row.addWidget(b_save)
        v.addLayout(row)
        self._preview()

    @staticmethod
    def _hue(c):
        from PySide6.QtGui import QColor
        q = QColor((c >> 16) & 255, (c >> 8) & 255, c & 255)
        return max(0, q.hsvHue())

    def _fill_list(self):
        self.lst.clear()
        for i, cs in enumerate(skins2.customs()):
            it = QListWidgetItem(cs.get("name", "?"))
            it.setData(Qt.UserRole, i)
            self.lst.addItem(it)

    def _pick(self, it):
        d = SkinMaker(self.parent(), it.data(Qt.UserRole))
        self.done(0)
        d.exec()

    def _set(self, k, val):
        self.data[k] = val
        self._preview()

    def _set_col(self, k, val):
        self.data[k] = 0xFFFFFFFF if val < 0 else _hue_to_rgb(val, 0.7 if k in ("base1", "base2") else 0.6,
                                                               0.45 if k == "base1" else 0.25 if k == "base2" else 1.0)
        self._preview()

    def _image(self):
        f, _ = QFileDialog.getOpenFileName(self, t("Background picture", "Ảnh nền"), "", "Images (*.png *.jpg *.jpeg *.bmp *.webp)")
        if not f:
            return
        d = os.path.join(app_info.data_dir(), "skins")
        os.makedirs(d, exist_ok=True)
        dst = os.path.join(d, os.path.basename(f))
        try:
            shutil.copy2(f, dst)
        except OSError:
            dst = f
        self.data["image"] = dst
        self.img_lab.setText(os.path.basename(dst))
        self._preview()

    def _preview(self):
        # show the skin being made on the real player (as a temporary custom slot)
        data = dict(self.data)
        data["name"] = self.name.text() if hasattr(self, "name") else data["name"]
        cs = skins2.customs()
        tmp = cs + [data]
        import json
        self._saved_customs = getattr(self, "_saved_customs", Prefs.customSkins.value)
        Prefs.customSkins.value = json.dumps(tmp, ensure_ascii=False)
        Prefs.skin.value = "c:%d" % (len(tmp) - 1)

    def _restore(self):
        if hasattr(self, "_saved_customs"):
            Prefs.customSkins.value = self._saved_customs

    def _new(self):
        self._restore()
        Prefs.skin.value = self._old
        self.done(0)
        SkinMaker(self.parent()).exec()

    def _delete(self):
        if self.idx is None:
            return
        if QMessageBox.question(self, t("Delete skin", "Xoá skin"), t("Delete this skin?", "Xoá skin này?")) != QMessageBox.Yes:
            return
        self._restore()
        skins2.custom_delete(self.idx)
        Prefs.skin.value = "pill" if str(self._old).startswith("c:") else self._old
        self.accept()

    def _save(self):
        self._restore()
        self.data["name"] = self.name.text().strip() or t("My Skin", "Skin Của Tom")
        Prefs.skin.value = skins2.custom_save(self.idx, self.data)
        self.accept()

    def reject(self):
        self._restore()
        Prefs.skin.value = self._old
        super().reject()
