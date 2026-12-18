"""0.9.27 (#308): builds app/src/main/assets/music/data.json from Tom's Jukebox (stations + podcast groups)."""
import re, json, sys, pathlib
J = pathlib.Path(sys.argv[1]) / 'app/src/main/java/com/tomstechsolutions/jukebox/data'
st_src = (J / 'Stations.kt').read_text()
body = st_src[st_src.index('private val builtIn'):st_src.index('/** Stations Tom added himself')]
stations = []
for m in re.finditer(r'Station\(((?:"[^"]*"\s*,\s*){4}"[^"]*")((?:\s*,\s*(?:"[^"]*"|\d+))*)\)', st_src):
    if m.start() < st_src.index('val sbsViet') and False: pass
    a = re.findall(r'"([^"]*)"', m.group(1))
    rest = re.findall(r'"([^"]*)"|(\d+)', m.group(2))
    strs = [r[0] for r in rest if r[0] != '' or (r[1] == '')]
    url = rest[0][0] if rest else ''
    codec = ''
    br = 0
    for s, n in rest[1:]:
        if n: br = int(n)
        elif s: codec = s
    stations.append({'n': a[0], 'q': a[1], 'c': a[2], 'g': a[3], 'ge': a[4], 'u': url, 'co': codec, 'br': br})
seen = set(); out = []
for s in stations:
    if s['n'] in seen: continue
    seen.add(s['n']); out.append(s)
pg = (J / 'PodcastGroups.kt').read_text()
pods = []
for m in re.finditer(r'PodGroup\("(\w+)",\s*"([^"]*)",\s*"([^"]*)",\s*(listOf\(([^)]*)\)|emptyList\(\))(.*?)\)(?=,?\s*(?://[^\n]*\n\s*)*(?:PodGroup|\)))', pg, re.S):
    key, en, vi = m.group(1), m.group(2), m.group(3)
    ids = re.findall(r'"(\d+)"', m.group(5) or '')
    tail = m.group(6)
    terms = re.findall(r'"([^"]+)"\s+to\s+"([^"]+)"', tail)
    g = {'k': key, 'vi': vi, 'en': en, 'ids': ids}
    if 'news = true' in tail: g['news'] = True
    if 'books = true' in tail: g['books'] = True
    if terms: g['terms'] = [list(t) for t in terms]
    pods.append(g)
# Giờ Tiếng Việt (from Jukebox VnHours, checked 5/12/2026)
vnh = [
  {'st': 'SBS Tiếng Việt (SBS Radio 1)', 'days': [0,1,2,3,4,5,6], 'from': '19:00', 'to': '21:00', 'note': 'SBS Việt ngữ mỗi ngày'},
  {'st': '3ZZZ (Có Giờ Tiếng Việt)', 'days': [4], 'from': '18:00', 'to': '19:00', 'note': 'Chương trình tiếng Việt · giờ có thể thay đổi'},
  {'st': '4EB 98.1 (Brisbane)', 'days': [0], 'from': '18:00', 'to': '19:00', 'note': 'Brisbane · giờ có thể thay đổi'},
  {'st': '2TripleO 98.5 (Radio 2ooo, Sydney)', 'days': [0], 'from': '21:00', 'to': '22:00', 'note': 'Sydney · giờ có thể thay đổi'},
]
names = {s['n'] for s in out}
vnh = [v for v in vnh if v['st'] in names or True]
data = {'v': '0.9.14', 'stations': out, 'pods': pods, 'vnHours': vnh}
dst = pathlib.Path(sys.argv[2]); dst.write_text(json.dumps(data, ensure_ascii=False, indent=0))
print(len(out), 'stations,', len(pods), 'groups:', [p['k'] for p in pods], '| vnHours stations missing:', [v['st'] for v in vnh if v['st'] not in names])
