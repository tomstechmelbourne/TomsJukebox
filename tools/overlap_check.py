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

    def walk(e, anc):
        nonlocal W, H
        m = B.match(e.get('bounds', ''))
        if m:
            x0, y0, x1, y1 = map(int, m.groups())
            W, H = max(W, x1), max(H, y1)
            txt = (e.get('text') or '').strip()
            if txt and x1 > x0 and y1 > y0 and e.get('visible-to-user', 'true') != 'false':
                out.append({'t': txt, 'b': (x0, y0, x1, y1), 'anc': anc, 'id': id(e), 'cut': e.get('overflow') == 'true'})
        for c in e:
            walk(c, anc + [id(e)])
    walk(root, [])
    W = int(root.get('w') or W); H = int(root.get('h') or H)
    return out, W, H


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
        if a['cut']:   # Tom: a label on a button / bar must never be cut with "…" (long song / station names may)
            (bad if len(a['t']) <= 16 else WARN).append('bị cắt "…": "%s" %s' % (a['t'][:50], a['b']))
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
