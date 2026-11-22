"""Ánh Sáng Chạy Viền 28–55 (0.9.7): Samsung-style effects (Basic, Multicolour, Glow, Glitter, Bubble, Heart,
Spotlight, Echo, Eclipse, Dots, Boomerang, Celebrate, Galaxy, Loop, Black Hole) and Tom's Jukebox's own
(Sea Waves, Silk Ribbon, Amp LEDs, Moonlight, Fireflies, Neon Rain, ECG, Liquid Glass, Cherry Blossom,
Blue Plasma, Matrix, Hội An Lanterns, Two Cover Colours Breathing).
Shared with the Android app (ui/EdgeLight2.kt) so both look alike."""
import math
import random

from .ds import PI, ROUND, Brush, Color, Offset, Path, Stroke, clamp, sin


def heart_path(cx, cy, s):
    p = Path()
    p.moveTo(cx, cy + s * 0.35)
    p.cubicTo(cx - s * 1.1, cy - s * 0.35, cx - s * 0.45, cy - s * 1.05, cx, cy - s * 0.45)
    p.cubicTo(cx + s * 0.45, cy - s * 1.05, cx + s * 1.1, cy - s * 0.35, cx, cy + s * 0.35)
    return p


def draw(e, c):
    """e: effect index 28..55. c: context with ds, W, H, pm, path, ln, t, time, a, thick, cols, lv, av, bass,
    radius, seg, whole, wholeBrush, pos, colourAt, L (trail length factor)."""
    ds, W, H, ln, t, time, a, th = c.ds, c.W, c.H, c.ln, c.t, c.time, c.a, c.thick
    cols, lv, av, bass, seg, whole, pos, col, L = c.cols, c.lv, c.av, c.bass, c.seg, c.whole, c.pos, c.colourAt, c.L
    center = ds.center
    if e == 28:                                                     # Cơ Bản (Basic)
        seg(t * ln * 0.2, ln * 0.18 * L, col(cols, 0), th * 0.7)
    elif e == 29:                                                   # Đa Sắc (Multicolour)
        n = 6
        for k in range(n):
            seg(t * ln * 0.12 + k * ln / n, ln / n * 0.92, col(cols + [Color(0xFFFF5E7E), Color(0xFF7EE3C1)], k / n))
    elif e == 30:                                                   # Tỏa Sáng (Glow)
        p = (t * 0.45) % 1
        k = 1 - p
        cc = col(cols, t * 0.07)
        for i in range(5):
            ds.drawPath(c.path, cc.copy(alpha=clamp(a * k * (0.5 - i * 0.09), 0, 1)), style=Stroke(th * (1 + i * 2.2)))
    elif e == 31:                                                   # Kim Tuyến (Glitter)
        r = random.Random(31)
        whole(col(cols, 0), a * 0.12)
        for k in range(110):
            d = r.random() * ln
            tw = max(0.0, sin(time * (3 + r.random() * 5) + k))
            cc = Color(0xFFFFE9A8) if k % 3 == 0 else col(cols, r.random())
            ds.drawCircle(cc.copy(alpha=a * tw), 0.5 + th * 0.35 * tw, pos(d))
    elif e == 32:                                                   # Bong Bóng (Bubble)
        whole(col(cols, 0), a * 0.2)
        r = random.Random(32)
        for k in range(26):
            d = r.random() * ln
            life = (time * (0.25 + r.random() * 0.3) + r.random()) % 1
            p = pos(d)
            q = Offset(p.x + (center.x - p.x) * life * 0.12, p.y + (center.y - p.y) * life * 0.12)
            rad = th * (0.8 + life * 2.4)
            cc = col(cols, k / 26)
            ds.drawCircle(cc.copy(alpha=a * (1 - life) * 0.8), rad, q, style=Stroke(1.2))
            ds.drawCircle(Color.White.copy(alpha=a * (1 - life) * 0.6), rad * 0.25, Offset(q.x - rad * 0.35, q.y - rad * 0.35))
    elif e == 33:                                                   # Trái Tim (Heart)
        whole(Color(0xFFFF6F91), a * 0.25)
        corners = [Offset(c.radius, c.radius), Offset(W - c.radius, c.radius), Offset(W - c.radius, H - c.radius), Offset(c.radius, H - c.radius)]
        for i, o in enumerate(corners):
            for k in range(3):
                life = (time * 0.4 + k / 3 + i * 0.11) % 1
                s = th * (1.2 + life * 1.6)
                x = o.x + sin(life * 6 + k) * th * 2
                y = o.y - life * min(H, 120) * 0.35
                ds.drawPath(heart_path(x, y, s), Color(0xFFFF4D6D).copy(alpha=a * (1 - life)))
    elif e == 34:                                                   # Đèn Rọi (Spotlight)
        p = pos(t * ln * 0.1)
        whole(col(cols, 0), a * 0.1)
        ds.drawCircle(Brush.radialGradient([col(cols, 0).copy(alpha=a * 0.7), Color.Transparent], p, th * 14), th * 14, p)
        seg(t * ln * 0.1 - ln * 0.04 * L, ln * 0.08 * L, Color.White, th)
    elif e == 35:                                                   # Tiếng Vọng (Echo)
        for i in range(4):
            ph = (time * 0.6 + i / 4) % 1
            ins = ph * min(W, H) * 0.12
            r_ = max(0.0, c.radius - ins)
            pth = Path().addRoundRect((c.inset + ins, c.inset + ins, W - 2 * (c.inset + ins), H - 2 * (c.inset + ins)), r_, r_)
            ds.drawPath(pth, col(cols, i / 4).copy(alpha=a * (1 - ph) * (0.6 + av)), style=Stroke(th * (1 - ph * 0.6)))
    elif e == 36:                                                   # Nhật Thực (Eclipse) – ring around the logo / disc corner
        o = Offset(c.radius + th * 4, c.radius + th * 4)
        rr = min(W, H) * 0.12 + av * th * 3
        ang = t * 120
        with ds.rotate(ang, o):
            ds.drawCircle(Brush.sweepGradient([col(cols, 0), Color.Transparent, col(cols, 0.5), Color.Transparent, col(cols, 0)], o),
                          rr, o, alpha=a, style=Stroke(th))
        ds.drawCircle(Color.White.copy(alpha=a * 0.7), rr, o, style=Stroke(th * 0.3))
        whole(col(cols, 0), a * 0.35)
    elif e == 37:                                                   # Chấm Bi (Dots)
        n = 40
        for k in range(n):
            ph = (k / n + t * 0.1) % 1
            ds.drawCircle(col(cols, k / n).copy(alpha=a * (0.4 + 0.6 * ph)), th * (0.4 + 0.6 * ph), pos(ph * ln))
    elif e == 38:                                                   # Boomerang
        p = (t * 0.35) % 2
        f = p if p < 1 else 2 - p
        f = f * f * (3 - 2 * f)
        seg(f * ln * 0.75, ln * 0.16 * L, col(cols, f))
        seg(f * ln * 0.75 + ln / 2, ln * 0.16 * L, col(cols, 1 - f))
    elif e == 39:                                                   # Ăn Mừng (Celebrate) – confetti
        r = random.Random(39)
        conf = [Color(0xFFFF5E7E), Color(0xFFFBB040), Color(0xFF48B0C8), Color(0xFF7EE3C1), Color(0xFFB45CFF)]
        burst = c.change
        for k in range(70):
            life = (time * (0.3 + r.random() * 0.4) + r.random()) % 1 if burst < 0 else clamp(burst * (0.6 + r.random() * 0.6), 0, 1)
            x = r.random() * W
            y = life * H * 0.25 + r.random() * th * 4
            y = y if k % 2 == 0 else H - y
            w = th * (0.6 + r.random())
            with ds.rotate(life * 720 * (1 if k % 2 else -1), Offset(x, y)):
                ds.drawRect(conf[k % 5].copy(alpha=a * (1 - life)), Offset(x - w / 2, y - w / 4), c.Size(w, w / 2))
        whole(col(cols, 0), a * 0.2)
    elif e == 40:                                                   # Thiên Hà (Galaxy)
        whole(Color(0xFF6B4BFF), a * 0.2)
        for arm in range(2):
            for k in range(30):
                f = k / 30
                d = t * ln * 0.07 + arm * ln / 2 - f * ln * 0.3 * L
                p = pos(d)
                jj = sin(f * 14 + time * 2) * th * 1.5
                ds.drawCircle([Color(0xFFE8D9FF), Color(0xFF8C7BFF), Color(0xFF48B0C8)][k % 3].copy(alpha=a * (1 - f)),
                              th * 0.25 + (1 - f) * th * 0.5, Offset(p.x + jj, p.y - jj))
    elif e == 41:                                                   # Vòng Lặp (Loop) – two braided strands
        for strand in range(2):
            pth = Path()
            n = 160
            for k in range(n + 1):
                d = ln * k / n
                p = pos(d)
                jj = sin(d * 0.06 - t * 5 + strand * PI) * th * 1.4
                pth.moveTo(p.x + jj, p.y + jj) if k == 0 else pth.lineTo(p.x + jj, p.y + jj)
            ds.drawPath(pth, col(cols, strand * 0.5).copy(alpha=a * 0.3), style=Stroke(th * 2.4))
            ds.drawPath(pth, col(cols, strand * 0.5).copy(alpha=a), style=Stroke(th * 0.7))
    elif e == 42:                                                   # Hố Đen (Black Hole)
        ph = (time * 0.35) % 1
        hole = Offset(W - c.radius, H - c.radius)
        n = 48
        for k in range(n):
            d = ln * k / n
            p = pos(d)
            f = ph * ph if ph < 0.8 else (1 - (ph - 0.8) / 0.2)
            q = Offset(p.x + (hole.x - p.x) * f, p.y + (hole.y - p.y) * f)
            ds.drawCircle(col(cols, k / n).copy(alpha=a * (1 - f * 0.5)), th * (0.6 - f * 0.3), q)
        ds.drawCircle(Color(0xFF000000).copy(alpha=0.8 * a), th * (1.5 + 3 * ph), hole)
        ds.drawCircle(Color(0xFFFF9A3C).copy(alpha=a * 0.6), th * (1.5 + 3 * ph), hole, style=Stroke(1.5))
    elif e == 43:                                                   # Sóng Biển
        whole(Color(0xFF0A84FF), a * 0.2)
        pth = Path()
        n = 180
        for k in range(n + 1):
            d = ln * k / n
            p = pos(d)
            jj = (sin(d * 0.045 - t * 3) * 0.6 + sin(d * 0.11 + t * 2) * 0.4) * th * (1.2 + bass * 2)
            pth.moveTo(p.x, p.y + jj) if k == 0 else pth.lineTo(p.x + jj * 0.3, p.y + jj)
        ds.drawPath(pth, Brush.linearGradient([Color(0xFF00C6FF), Color(0xFF0072FF), Color(0xFF7EE3C1)], Offset(0, 0), Offset(W, H)),
                    alpha=a, style=Stroke(th))
        ds.drawPath(pth, Color.White.copy(alpha=a * 0.5), style=Stroke(th * 0.25))
    elif e == 44:                                                   # Dải Lụa Viền
        for k in range(3):
            pth = Path()
            n = 140
            for i in range(n + 1):
                d = ln * i / n
                p = pos(d)
                jj = sin(d * 0.02 + t * (1.5 + k * 0.4) + k) * th * (1 + k * 0.5)
                pth.moveTo(p.x + jj, p.y + jj) if i == 0 else pth.lineTo(p.x + jj, p.y + jj)
            ds.drawPath(pth, col(cols, k / 3 + t * 0.05).copy(alpha=a * (0.55 - k * 0.12)), style=Stroke(th * (1.6 - k * 0.3)))
    elif e == 45:                                                   # Đèn LED Ampli
        n = 64
        for k in range(n):
            v = lv[(k * 24 // n) % len(lv)]
            lit = v > ((k % 8) / 8) * 0.9
            cc = Color(0xFF34C759) if k % 8 < 5 else (Color(0xFFFFCC00) if k % 8 < 7 else Color(0xFFFF3B30))
            p = pos(ln * k / n)
            ds.drawRoundRect(cc.copy(alpha=a if lit else a * 0.12), Offset(p.x - th * 0.6, p.y - th * 0.6), c.Size(th * 1.2, th * 1.2), c.CR(th * 0.3))
    elif e == 46:                                                   # Ánh Trăng
        whole(Color(0xFFCFE3FF), a * 0.22)
        p = pos(t * ln * 0.04)
        ds.drawCircle(Brush.radialGradient([Color(0xFFF5F8FF).copy(alpha=a), Color(0xFFBFD3FF).copy(alpha=a * 0.3), Color.Transparent], p, th * 6), th * 6, p)
        seg(t * ln * 0.04 - ln * 0.12 * L, ln * 0.12 * L, Color(0xFFE6EEFF), th * 0.6, a * 0.7)
    elif e == 47:                                                   # Đom Đóm
        r = random.Random(47)
        for k in range(36):
            d = r.random() * ln + sin(time * 0.5 + k) * 30
            p = pos(d)
            off = sin(time * 1.3 + k * 2) * th * 3
            glow = max(0.0, sin(time * (1.5 + r.random() * 2) + k * 3))
            q = Offset(p.x + off * 0.5, p.y + off)
            ds.drawCircle(Color(0xFFDDFF55).copy(alpha=a * glow * 0.35), th * 1.8, q)
            ds.drawCircle(Color(0xFFF4FFB0).copy(alpha=a * glow), th * 0.45, q)
    elif e == 48:                                                   # Mưa Neon
        neon = [Color(0xFFFF2D9A), Color(0xFF00E5FF), Color(0xFFB45CFF)]
        whole(neon[int(time) % 3], a * 0.15)
        for k in range(40):
            x = ((k * 0.618) % 1) * W
            y = ((time * (0.5 + (k % 5) * 0.12) + k * 0.13) % 1) * H
            top = y < th * 8 or y > H - th * 8 or x < th * 6 or x > W - th * 6
            if top or k % 4 == 0:
                ds.drawLine(neon[k % 3].copy(alpha=a), Offset(x, y), Offset(x, y - th * 5), th * 0.5)
    elif e == 49:                                                   # Điện Tâm Đồ
        whole(Color(0xFF34C759), a * 0.12)
        head = (t * ln * 0.18) % ln
        n = 90
        pth = Path()
        for k in range(n + 1):
            d = head - ln * 0.3 * L * (1 - k / n)
            p = pos(d)
            ph = (k / n * 6) % 1
            spike = (3 if 0.42 < ph < 0.47 else -1.2 if 0.47 <= ph < 0.52 else 1 if 0.52 <= ph < 0.56 else 0) * th * (1 + bass)
            vx, vy = center.x - p.x, center.y - p.y
            vl = max(1e-3, math.hypot(vx, vy))
            q = (p.x + vx / vl * spike, p.y + vy / vl * spike)
            pth.moveTo(*q) if k == 0 else pth.lineTo(*q)
        ds.drawPath(pth, Color(0xFF34C759).copy(alpha=a * 0.3), style=Stroke(th * 2.5))
        ds.drawPath(pth, Color(0xFFB8FFB0).copy(alpha=a), style=Stroke(th * 0.6))
    elif e == 50:                                                   # Viền Kính Lỏng
        ds.drawPath(c.path, Color.White.copy(alpha=a * 0.18), style=Stroke(th * 3))
        ds.drawPath(c.path, Brush.linearGradient([Color.White.copy(alpha=0.9), Color.White.copy(alpha=0.05), Color.White.copy(alpha=0.6),
                                                  Color.White.copy(alpha=0.05)], Offset(0, 0), Offset(W, H)), alpha=a, style=Stroke(th * 0.6))
        seg(t * ln * 0.06, ln * 0.2 * L, col(cols, 0), th * 1.3, a * 0.45)
    elif e == 51:                                                   # Hoa Anh Đào Rơi
        whole(Color(0xFFFFB7C5), a * 0.2)
        r = random.Random(51)
        for k in range(30):
            x = r.random() * W + sin(time + k) * th * 3
            y = ((time * (0.12 + r.random() * 0.1) + r.random()) % 1) * H
            near = x < W * 0.15 or x > W * 0.85 or y < H * 0.15 or y > H * 0.85
            if not near:
                continue
            s = th * (0.8 + r.random() * 0.6)
            with ds.rotate(time * 60 + k * 40, Offset(x, y)):
                ds.drawOval(Color(0xFFFFC0D0).copy(alpha=a * 0.9), Offset(x - s, y - s / 2), c.Size(s * 2, s))
    elif e == 52:                                                   # Plasma Xanh
        for k in range(3):
            pth = Path()
            n = 150
            for i in range(n + 1):
                d = ln * i / n
                p = pos(d)
                jj = (sin(d * 0.08 + t * (6 + k)) + sin(d * 0.19 - t * 9)) * th * 0.5 * (1 + av)
                pth.moveTo(p.x + jj, p.y - jj) if i == 0 else pth.lineTo(p.x + jj, p.y - jj)
            ds.drawPath(pth, [Color(0xFF00E5FF), Color(0xFF2979FF), Color(0xFFB388FF)][k].copy(alpha=a * 0.45), style=Stroke(th * (1.5 - k * 0.3)))
        ds.drawPath(c.path, Color.White.copy(alpha=a * 0.5), style=Stroke(th * 0.2))
    elif e == 53:                                                   # Ma Trận chạy viền
        n = 48
        r = random.Random(int(time * 6))
        for k in range(n):
            ph = (k / n + t * 0.05) % 1
            p = pos(ph * ln)
            g = r.random()
            ds.drawText("01アカサタナ"[int(g * 7)], p.x, p.y + th, Color(0xFF3DFF7A).copy(alpha=a * (0.35 + 0.65 * ((k + int(time * 8)) % 6 == 0))),
                        size_px=max(7.0, th * 2.4), family="Consolas")
    elif e == 54:                                                   # Đèn Lồng Hội An
        lan = [Color(0xFFFF3B30), Color(0xFFFFCC00), Color(0xFFFF9500), Color(0xFF34C759), Color(0xFFAF52DE)]
        ds.drawPath(c.path, Color(0xFF6B3E1E).copy(alpha=a * 0.7), style=Stroke(th * 0.35))
        n = 16
        for k in range(n):
            p = pos(ln * k / n + sin(time + k) * 3)
            sway = sin(time * 1.4 + k) * 6
            s = th * 1.4
            with ds.rotate(sway, p):
                cc = lan[k % 5]
                ds.drawCircle(cc.copy(alpha=a * 0.25), s * 2.2, p)
                ds.drawOval(cc.copy(alpha=a), Offset(p.x - s, p.y - s * 1.2), c.Size(s * 2, s * 2.4))
                ds.drawLine(Color(0xFFFFE08A).copy(alpha=a), Offset(p.x, p.y + s * 1.2), Offset(p.x, p.y + s * 1.9), 1.2)
    elif e == 55:                                                   # Hai Màu Ảnh Bìa Nhịp Thở
        s = sin(time * 1.3)
        c1, c2 = col(cols, 0), col(cols, 0.5)
        mix = Color.lerp(c1, c2, s * s)
        whole(mix, a * (0.3 + 0.7 * (0.5 + 0.5 * sin(time * 2.6))), th * (1 + av))
    else:
        whole(col(cols, 0))
