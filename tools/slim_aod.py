#!/usr/bin/env python3
"""0.9.18 (Tom 21/12, app lighter): take the fonts out of assets/aod/aod.html as real .woff2 files next to it (base64 text is
~33% bigger and zips badly) and drop the Be Vietnam Pro weights the faces barely use (300, 500, 600 – the browser uses the
nearest weight that is left). Run after tools/make_aod.py (it calls this by itself)."""
import base64, hashlib, os, re, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
P = os.path.join(ROOT, 'app/src/main/assets/aod/aod.html'); FD = os.path.join(ROOT, 'app/src/main/assets/aod/fonts')
s = open(P, encoding='utf-8').read(); before = len(s)
os.makedirs(FD, exist_ok=True)
DROP = {'300', '500', '600'}
def face(m):
    block = m.group(0)
    fam = re.search(r"font-family:'([^']+)'", block).group(1); w = re.search(r'font-weight:(\d+)', block).group(1)
    if fam == 'Be Vietnam Pro' and w in DROP: return ''
    def rep(u):
        b = base64.b64decode(u.group(1)); n = hashlib.sha1(b).hexdigest()[:12] + '.woff2'
        open(os.path.join(FD, n), 'wb').write(b); return "url(fonts/" + n + ")"
    return re.sub(r'url\(data:font/woff2;base64,([A-Za-z0-9+/=]+)\)', rep, block)
s = re.sub(r'@font-face\{[^}]*\}', face, s)
open(P, 'w', encoding='utf-8').write(s)
print('aod.html', before, '->', len(s), 'bytes;', len(os.listdir(FD)), 'font files')
