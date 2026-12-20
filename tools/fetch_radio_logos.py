#!/usr/bin/env python3
"""Tom's Car 0.9.38 (#487): fetch every radio station's logo at build time (on GitHub, which can reach the web)
and pack them into the app as assets/rlogos/<key>.png, so the station list shows logos from the first start.

Where a logo comes from, in order:
  1. the free radio directory (radio-browser.info, its servers looked up fresh) - the station's "favicon" picture
  2. TuneIn's public station search - the station logo
  3. the station's own website - apple-touch-icon / icon links / og:image in the page, then /favicon.ico
  4. the website icon service at Google (s2/favicons, 128 px)
PNG, JPG, GIF, WEBP, ICO and SVG are read. Each logo is saved as a 192 x 192 PNG with a see-through edge.
The file name is the same key the phone uses (Java String.hashCode of the lower-case name, in hex).
Stations with no logo are listed in rlogos/missing.txt and printed, so Tom can see them in the build log.

Usage: python3 tools/fetch_radio_logos.py app/src/main/assets/music/data.json app/src/main/assets/rlogos
"""
import io, json, os, re, sys, time, urllib.parse, urllib.request
from concurrent.futures import ThreadPoolExecutor

from PIL import Image

UA = 'TomsJukebox/0.9.17 (build; Tom\'s Technology Solutions)'
HOSTS = ['de1.api.radio-browser.info', 'nl1.api.radio-browser.info', 'at1.api.radio-browser.info', 'de2.api.radio-browser.info']
PX = 192   # 0.9.39 (#521): sharper on 2K screens
# Websites we know for sure (helps when the directory has no picture)
HOME = {
    'SBS Tiếng Việt (SBS Radio 1)': 'https://www.sbs.com.au', 'VOV1 – Thời Sự': 'https://vov.vn', 'VOV2 – Văn Hoá Xã Hội': 'https://vov.vn',
    'VOV3 – Âm Nhạc': 'https://vov.vn', 'VOV Giao Thông Hà Nội': 'https://vovgiaothong.vn', 'VOV Giao Thông TP.HCM': 'https://vovgiaothong.vn',
    'VOV Mê Kông': 'https://vovgiaothong.vn', 'Hà Nội FM 90': 'https://hanoionline.vn', 'Hà Nội FM 96': 'https://hanoionline.vn',
    'Đài Cần Thơ': 'https://canthotv.vn', '3ZZZ (Có Giờ Tiếng Việt)': 'https://3zzz.com.au', 'Cherry Radio (Melbourne)': 'https://cherryradio.com.au',
    '4EB 98.1 (Brisbane)': 'https://4eb.org.au', 'RFI Tiếng Việt': 'https://www.rfi.fr/vi', 'RVA Tiếng Việt (Vatican)': 'https://www.rvasia.org',
    'Little Saigon Radio': 'https://www.littlesaigonradio.com', 'Zing Bolero': 'https://zingmp3.vn',
}


def jhash(s):
    h = 0
    data = s.encode('utf-16-be')
    for i in range(0, len(data), 2):
        h = (31 * h + ((data[i] << 8) | data[i + 1])) & 0xFFFFFFFF
    return '%x' % h


def key(name):
    return jhash(name.lower().strip())


def get(url, t=12, limit=1_500_000):
    req = urllib.request.Request(url, headers={'User-Agent': UA, 'Accept': '*/*'})
    with urllib.request.urlopen(req, timeout=t) as r:
        b = r.read(limit + 1)
        if len(b) > limit:
            return None, ''
        return b, r.geturl()


def to_png(b):
    """bytes of any picture -> 192 px PNG bytes, or None"""
    if not b:
        return None
    head = b[:400].lstrip().lower()
    try:
        if head.startswith(b'<svg') or head.startswith(b'<?xml') and b'<svg' in b[:2000].lower():
            import cairosvg
            b = cairosvg.svg2png(bytestring=b, output_width=PX * 2)
        im = Image.open(io.BytesIO(b))
        if im.format == 'ICO':
            im = im.ico.getimage(max(im.ico.sizes(), key=lambda s: s[0] * s[1]))
        im.load()
        im = im.convert('RGBA')
    except Exception:
        return None
    if im.width < 24 or im.height < 24:
        return None
    # a single flat colour is a broken or blank picture
    ex = im.convert('RGB').getextrema()
    if all(hi - lo < 6 for lo, hi in ex):
        return None
    sc = min(PX / im.width, PX / im.height)
    w, h = max(1, round(im.width * sc)), max(1, round(im.height * sc))
    out = Image.new('RGBA', (PX, PX), (0, 0, 0, 0))
    out.paste(im.resize((w, h), Image.LANCZOS), ((PX - w) // 2, (PX - h) // 2))
    bo = io.BytesIO()
    out.save(bo, 'PNG')
    return bo.getvalue()


ERR = {}


def note(k, e):
    if k not in ERR:
        ERR[k] = str(e)[:160]


def servers():
    out = []
    try:
        b, _ = get('https://all.api.radio-browser.info/json/servers', t=10)
        out = [x['name'] for x in json.loads(b) if x.get('name')]
    except Exception as e:
        note('servers-api', e)
    if not out:
        try:
            import socket
            for ip in {a[4][0] for a in socket.getaddrinfo('all.api.radio-browser.info', 443)}:
                try:
                    out.append(socket.gethostbyaddr(ip)[0])
                except Exception:
                    pass
        except Exception as e:
            note('servers-dns', e)
    out = [h for h in dict.fromkeys(out) if h.endswith('radio-browser.info')]
    return out or HOSTS


SRV = []


def directory(q):
    for h in SRV:
        try:
            b, _ = get('https://%s/json/stations/search?name=%s&hidebroken=true&order=votes&reverse=true&limit=8' % (h, urllib.parse.quote(q)))
            return json.loads(b or b'[]')
        except Exception as e:
            note('directory ' + h, e)
            continue
    return []


def fold(s):
    import unicodedata
    s = unicodedata.normalize('NFD', s.lower().replace('đ', 'd'))
    return re.sub(r'[^a-z0-9]+', ' ', ''.join(c for c in s if unicodedata.category(c) != 'Mn')).strip()


def tunein(q):
    try:
        b, _ = get('https://opml.radiotime.com/Search.ashx?render=json&types=station&query=' + urllib.parse.quote(q))
        body = json.loads(b or b'{}').get('body') or []
    except Exception as e:
        note('tunein', e)
        return []
    want = set(fold(q).split())
    out = []
    for it in body:
        img, txt = it.get('image') or '', fold(it.get('text') or '')
        if not img.startswith('http') or it.get('item') not in (None, 'station'):
            continue
        hit = len(want & set(txt.split())) / max(1, len(want))
        if hit >= 0.6:
            out.append((hit, img.replace('q.png', 'd.png') if img.endswith('q.png') else img))
    out.sort(key=lambda x: -x[0])
    return [u for _, u in out]


def page_icons(home):
    out = []
    try:
        b, final = get(home, limit=800_000)
        html = (b or b'').decode('utf-8', 'ignore')
    except Exception:
        return [urllib.parse.urljoin(home, '/favicon.ico')]
    for m in re.finditer(r'<link[^>]+>', html, re.I):
        tag = m.group(0)
        rel = re.search(r'rel=["\']([^"\']+)', tag, re.I)
        href = re.search(r'href=["\']([^"\']+)', tag, re.I)
        if rel and href and re.search(r'apple-touch-icon|icon', rel.group(1), re.I):
            sz = re.search(r'sizes=["\'](\d+)', tag)
            out.append((int(sz.group(1)) if sz else (180 if 'apple' in rel.group(1).lower() else 32), urllib.parse.urljoin(final, href.group(1))))
    og = re.search(r'<meta[^>]+property=["\']og:image["\'][^>]+content=["\']([^"\']+)', html, re.I)
    out.sort(key=lambda x: -x[0])
    urls = [u for _, u in out]
    if og:
        urls.append(urllib.parse.urljoin(final, og.group(1)))
    urls.append(urllib.parse.urljoin(final, '/favicon.ico'))
    return urls


def one(s):
    name, q = s['n'], s.get('q') or s['n']
    tried = []
    rows = directory(q)
    homes = [HOME[name]] if name in HOME else []
    for r in rows:
        f = r.get('favicon') or ''
        if f.startswith('http'):
            tried.append(f)
        if r.get('homepage', '').startswith('http'):
            homes.append(r['homepage'])
    for f in tried[:3]:
        try:
            p = to_png(get(f)[0])
            if p:
                return name, p, 'directory'
        except Exception as e:
            note('favicon', e)
    for f in tunein(q)[:2] + (tunein(name)[:2] if q != name else []):
        try:
            big = re.sub(r'q(\.(png|jpg|jpeg))$', r'd\1', f)   # 0.9.39: TunIn's large picture first, the small one if missing
            p = (to_png(get(big)[0]) if big != f else None) or to_png(get(f)[0])
            if p:
                return name, p, 'tunein'
        except Exception as e:
            note('tunein-img', e)
    for home in homes[:2]:
        for u in page_icons(home)[:5]:
            try:
                p = to_png(get(u)[0])
                if p:
                    return name, p, 'website'
            except Exception:
                pass
        host = urllib.parse.urlparse(home).hostname or ''
        if host:
            try:
                p = to_png(get('https://www.google.com/s2/favicons?domain=%s&sz=256' % host)[0])
                if p:
                    return name, p, 'website icon'
            except Exception:
                pass
    return name, None, ''


def main():
    src, out = sys.argv[1], sys.argv[2]
    os.makedirs(out, exist_ok=True)
    st = json.load(open(src, encoding='utf-8'))['stations']
    seen, todo = set(), []
    for s in st:
        k = key(s['n'])
        if k not in seen:
            seen.add(k)
            todo.append(s)
    SRV[:] = servers()
    print('[logos] directory servers: ' + ', '.join(SRV))
    t0 = time.time()
    got, miss, how = 0, [], {}
    with ThreadPoolExecutor(8) as ex:
        for name, png, src_ in ex.map(one, todo):
            if png:
                open(os.path.join(out, key(name) + '.png'), 'wb').write(png)
                got += 1
                how[src_] = how.get(src_, 0) + 1
            else:
                miss.append(name)
    # same brand, same logo (ABC local stations, SEN, Triple M, Radio Paradise ...)
    BRAND = ['Radio Paradise', 'Triple M', 'ABC', 'SEN', 'Gold', 'Magic']
    have = {n: key(n) for n in [s['n'] for s in todo] if n not in miss}
    for n in list(miss):
        br = next((b for b in BRAND if n.startswith(b + ' ') or n.startswith(b + ' –')), None)
        src_n = next((h for h in have if br and h.startswith(br)), None) if br else None
        if src_n:
            open(os.path.join(out, key(n) + '.png'), 'wb').write(open(os.path.join(out, have[src_n] + '.png'), 'rb').read())
            miss.remove(n); got += 1; how['same brand'] = how.get('same brand', 0) + 1
    open(os.path.join(out, 'missing.txt'), 'w', encoding='utf-8').write('\n'.join(miss) + '\n')
    print('[logos] %d / %d stations have a logo (%s) in %.0f s' % (got, len(todo), ', '.join('%s %d' % kv for kv in how.items()), time.time() - t0))
    print('[logos] missing %d: %s' % (len(miss), ' | '.join(miss)))
    for k, v in list(ERR.items())[:12]:
        print('[logos] first error · %s: %s' % (k, v))


if __name__ == '__main__':
    main()
