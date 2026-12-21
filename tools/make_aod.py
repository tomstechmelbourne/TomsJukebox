#!/usr/bin/env python3
"""Builds app/src/main/assets/aod/aod.html from the demo page Tom approved (tools/demo/index.html).

The clock faces (B, B+, B++, Đêm Thánh Bê-lem) are drawn by the very same canvas code as the demo, inside a WebView,
so what Tom saw is what the phone shows. The app feeds real data through window.JB.state() (song, levels, weather,
goat style); fake dates are never used.   Usage:  python3 tools/make_aod.py
"""
import os, re
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
src = open(os.path.join(ROOT, 'tools/demo/index.html'), encoding='utf-8').read()

fonts = re.search(r'<style id="vnfonts">.*?</style>', src, re.S).group(0)
scripts = re.findall(r'<script>(.*?)</script>', src, re.S)
SEP = '\n</script>\n<script>\n'   # 0.9.15: one <script> per demo block, so a block that needs the demo page's buttons can't stop the others
js = SEP.join(scripts)
# don't start the demo's own loop
i = js.rstrip().rfind('requestAnimationFrame(frame);')
js = js[:i] + js[i:].replace('requestAnimationFrame(frame);', '', 1)

R = [
    ("g.fillText('♪ Đang phát: Phôi Pha – Trịnh Công Sơn', cx, H * .86);", "g.fillText(songLabel(), cx, H * .86);"),
    ("ctext(g, '♪ Đang phát: Phôi Pha – Trịnh Công Sơn', W / 2, H * .93, col);", "ctext(g, songLabel(), W / 2, H * .93, col);"),
    ("function natFooter(g, W, H, u, col = '#E9D9B0', song = 'Đêm Thánh Vô Cùng') { font(g, 400, 9.5 * u); ctext(g, '♪ Đang phát: ' + song,",
     "function natFooter(g, W, H, u, col = '#E9D9B0', song = '') { font(g, 400, 9.5 * u); ctext(g, songLabel(),"),
    ("g.fillText('♪ Đêm Thánh Vô Cùng', 15 * u, H * .9);", "g.fillText(songLabel(), 15 * u, H * .9);"),
    ("ctext(g, '♪ Đang phát: Đêm Thánh Vô Cùng', gx, H * .88, '#E9D9B0');", "ctext(g, songLabel(), gx, H * .88, '#E9D9B0');"),
    ("const temp = { sun: 27, cloud: 22, rain: 16, fog: 12, storm: 19 }[wx]", "const temp = JBS.temp != null ? Math.round(JBS.temp) : { sun: 27, cloud: 22, rain: 16, fog: 12, storm: 19 }[wx]"),
    ("'App lấy thời tiết thật (Open-Meteo)'", "'Thời tiết: Open-Meteo'"),
]
for a, b in R:
    if a not in js: raise SystemExit('missing: ' + a[:70])
    js = js.replace(a, b)

stub = r"""
(function () {   // the demo page's controls are not here: hand out quiet stand-ins with the demo's defaults
  const real = document.getElementById.bind(document), D = { smo: '40', bars: '16', hgt: '100', lGlow: '70', lBri: '100', lSpd: '100', lThk: '100' }, M = {};
  document.getElementById = id => real(id) || M[id] || (M[id] = (() => { const e = document.createElement(id in D ? 'input' : 'div'); if (id in D) e.value = D[id]; return e; })());
})();
window.JBS = { title: '', artist: '', playing: false, levels: null, beatAge: 9999, wx: 'sun', temp: null, goat: 'side' };
function songLabel() { return JBS.title ? '♪ ' + JBS.title + (JBS.artist ? ' – ' + JBS.artist : '') : "♪ Tom's Jukebox"; }
"""

loop = r"""
const AC = document.getElementById('aodc'), AG = AC.getContext('2d'), OFF = document.createElement('canvas');
let FACE = new URLSearchParams(location.search).get('f') || 'b:0', FST = {}, T0 = performance.now(), odd = false;
window.setFace = f => { if (f !== FACE) { FACE = f; FST = {}; } };
function fit() { const r = window.devicePixelRatio || 1; AC.width = Math.round(innerWidth * r); AC.height = Math.round(innerHeight * r); AC.style.width = innerWidth + 'px'; AC.style.height = innerHeight + 'px'; }
addEventListener('resize', fit); fit();
function pull(t) {
  try { if (window.JB) Object.assign(JBS, JSON.parse(JB.state())); } catch (e) { }
  if (JBS.levels && JBS.levels.length) {
    const L = JBS.levels; for (let i = 0; i < N; i++) lv[i] = lv[i] * .5 + (L[Math.floor(i * L.length / N)] || 0) * .5;
    bass = (lv[0] + lv[1] + lv[2]) / 3; avg = lv.reduce((a, b) => a + b) / N;
    const nb = Math.exp(-JBS.beatAge / 180); if (nb > .95 && beat < .9) lastBeat++; beat = nb;
  } else if (JBS.playing) music(t); else { for (let i = 0; i < N; i++) lv[i] *= .9; bass *= .9; avg *= .9; beat *= .9; }
  wx = JBS.wx || wx; goatStyle = JBS.goat || goatStyle;
}
function draw(t) {
  const W = AC.width, H = AC.height, k = FACE.split(':')[0], i = +FACE.split(':')[1] || 0;
  AG.fillStyle = '#000'; AG.fillRect(0, 0, W, H);
  if (FACE === 'd:2' && W / H > .7) { drawDWide(AG, W, H, W / H > 1.3 ? 'land' : 'fold', t); return; }
  let pw = W, ph = H; if (W / H > .62) { ph = H; pw = Math.round(H * .46); }
  if (OFF.width !== pw || OFF.height !== ph) { OFF.width = pw; OFF.height = ph; }
  const g = OFF.getContext('2d'); g.setTransform(1, 0, 0, 1, 0, 0); g.globalAlpha = 1; g.shadowBlur = 0;
  if (k === 'b') drawAod(g, pw, ph, i, t, FST);
  else if (k === 'b2') drawF2(g, pw, ph, i, t, FST);
  else if (k === 'b3') drawF3(g, pw, ph, i, t, FST);
  else if (k === 'd') drawD(g, pw, ph, i, t);
  else if (k === 'k') kFace(g, pw, ph, i, t);   // 0.9.15: 3D faces + Trái Đất (tab K)
  AG.drawImage(OFF, Math.round((W - pw) / 2), 0);
}
function aodLoop() {
  odd = !odd;
  if (odd) { const t = (performance.now() - T0) / 1000; pull(t); try { draw(t); } catch (e) { } }   // 30 frames a second is plenty
  requestAnimationFrame(aodLoop);
}
requestAnimationFrame(aodLoop);
"""

html = f"""<!DOCTYPE html>
<html lang="vi"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1">
{fonts}
<style>html,body{{margin:0;background:#000;overflow:hidden}}canvas{{display:block}}</style></head>
<body><canvas id="aodc"></canvas>
<script>{stub}</script>
<script>{js}</script>
<script>{loop}</script>
</body></html>
"""
out = os.path.join(ROOT, 'app/src/main/assets/aod/aod.html')
os.makedirs(os.path.dirname(out), exist_ok=True)
open(out, 'w', encoding='utf-8').write(html)
print(out, len(html))

# 0.9.18: fonts out as files, fewer weights (lighter app)
import subprocess; subprocess.run([sys.executable if 'sys' in dir() else 'python3', os.path.join(ROOT, 'tools/slim_aod.py')], check=False)
