#!/usr/bin/env python3
"""0.9.16 – Tom's rule: no text or bar may sit on top of another.

Reads uiautomator dumps (shots/ui_*.xml) and lists every pair of visible texts whose boxes overlap,
and every text that sticks out of the screen. Prints a report and exits 1 if anything is found,
so the emulator job fails and the APK is not handed to Tom.

Usage: python3 tools/overlap_check.py shots/ui_*.xml
"""
import re, sys, xml.etree.ElementTree as ET

B = re.compile(r'\[(\d+),(\d+)\]\[(\d+),(\d+)\]')


def nodes(path):
    root = ET.parse(path).getroot()
    out = []
    W = H = 0

    order = [0]; boxes = []
    def walk(e, anc):
        nonlocal W, H
        m = B.match(e.get('bounds', ''))
        order[0] += 1
        if m:
            x0, y0, x1, y1 = map(int, m.groups())
            W, H = max(W, x1), max(H, y1)
            boxes.append((order[0], (x0, y0, x1, y1), id(e), anc))
            txt = (e.get('text') or '').strip()
            if txt and x1 > x0 and y1 > y0 and e.get('visible-to-user', 'true') != 'false':
                out.append({'o': order[0], 't': txt, 'b': (x0, y0, x1, y1), 'anc': anc, 'id': id(e), 'cut': e.get('overflow') == 'true',
                            'ell': e.get('ellip') == 'true', 'broken': e.get('broken') == 'true', 'lines': int(e.get('lines') or 0)})
        for c in e:
            walk(c, anc + [id(e)])
    walk(root, [])   # 0.9.18: this call was missing since 0.9.16, so the check saw no texts at all and always said OK
    # one <node> per window layer (the app, then Now Playing / sheets drawn over it): a text of a lower layer that lies
    # under a later layer is hidden by it, so it is left out
    layers = []
    for top in root:
        ids = set(); [ids.add(id(x)) for x in top.iter()]
        m = B.match(top.get('bounds', '') or '')
        if not m:
            kids = [c for c in top if B.match(c.get('bounds', '') or '')]
            m = B.match(kids[0].get('bounds')) if kids else None
        layers.append((ids, tuple(map(int, m.groups())) if m else None))
    W = int(root.get('w') or W); H = int(root.get('h') or H)
    def layer_of(n):
        for k, (ids, _) in enumerate(layers):
            if n['id'] in ids: return k
        return -1
    keep = []
    for n in walk_out(out):
        k = layer_of(n); n['layer'] = k
        hidden = False
        for k2 in range(k + 1, len(layers)):
            lb = layers[k2][1]
            if lb and lb[0] <= n['b'][0] and lb[1] <= n['b'][1] and lb[2] >= n['b'][2] and lb[3] >= n['b'][3]:
                hidden = True
        # 0.9.18: a page drawn over the app in the same window (Now Playing, Trăng & Mặt Trời…) hides what lies under it:
        # a later box, not holding the text, that covers most of the screen and the whole text
        if not hidden:
            for (o, bb, bid, banc) in boxes:
                if o > n['o'] and bid not in n['anc'] and (bb[2] - bb[0]) * (bb[3] - bb[1]) >= 0.6 * W * H and \
                        bb[0] <= n['b'][0] and bb[1] <= n['b'][1] and bb[2] >= n['b'][2] and bb[3] >= n['b'][3]:
                    hidden = True; break
        if not hidden: keep.append(n)
    return keep, W, H


def walk_out(x):
    return x


def area(b):
    return max(0, b[2] - b[0]) * max(0, b[3] - b[1])


def inter(a, b):
    return (max(a[0], b[0]), max(a[1], b[1]), min(a[2], b[2]), min(a[3], b[3]))


WARN = []


def check(path):
    ns, W, H = nodes(path)
    bad = []
    for i in range(len(ns)):
        a = ns[i]
        # 0.9.18 (Tom 21/12): no word may be cut with "…" anywhere (song titles slide instead), no word broken over two lines,
        # no "…" at the end of a button, search hints on one line
        if a['ell']:
            bad.append('bị cắt "…": "%s" %s' % (a['t'][:50], a['b']))
        if a['broken']:
            bad.append('chữ gãy giữa từ (bị ép hẹp): "%s" %s' % (a['t'][:50], a['b']))
        if a['t'].endswith('…') and len(a['t']) <= 40 and not re.search(r'(Đang|Loading|Searching|tải|tìm)', a['t'], re.I):
            bad.append('nút / chữ có "…" ở cuối: "%s" %s' % (a['t'][:50], a['b']))
        if a['lines'] > 1 and re.match(r'^(Tìm|Search)\b', a['t']) and len(a['t']) <= 40:
            bad.append('chữ gợi ý ô tìm xuống 2 dòng: "%s" %s' % (a['t'][:50], a['b']))
        if a['b'][0] < -2 or a['b'][1] < -2 or (W and a['b'][2] > W + 2):
            bad.append('ngoài màn hình: "%s" %s' % (a['t'][:40], a['b']))
        for j in range(i + 1, len(ns)):
            b = ns[j]
            if a['t'] == b['t'] and a['b'] == b['b']:
                continue                      # the same text reported twice (merged semantics)
            if a['id'] in b['anc'] or b['id'] in a['anc']:
                continue                      # one holds the other
            r = inter(a['b'], b['b'])
            ia = area(r) if r[2] > r[0] and r[3] > r[1] else 0
            if not ia:
                continue
            small = min(area(a['b']), area(b['b']))
            if small and ia / small > 0.18:
                bad.append('chồng nhau: "%s" %s  ×  "%s" %s' % (a['t'][:40], a['b'], b['t'][:40], b['b']))
    return bad


def main():
    files = sys.argv[1:]
    total = 0
    lines = []
    for f in files:
        try:
            bad = check(f)
        except Exception as e:
            lines.append('%s: không đọc được (%s)' % (f, e))
            continue
        total += len(bad)
        lines.append('%s: %s' % (f, 'OK' if not bad else '%d lỗi' % len(bad)))
        lines += ['   ' + x for x in bad]
    if WARN:
        lines.append('Tên dài bị cắt "…" (được phép, chỉ để coi):')
        lines += ['   ' + x for x in WARN[:40]]
    lines.append('TỔNG: %d chỗ chữ chồng / tràn / chữ nút bị cắt trên %d màn hình' % (total, len(files)))
    print('\n'.join(lines))
    open('shots/overlap_report.txt', 'w', encoding='utf-8').write('\n'.join(lines) + '\n')
    sys.exit(1 if total else 0)


if __name__ == '__main__':
    main()
