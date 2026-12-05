#!/usr/bin/env python3
import json, subprocess, urllib.parse, urllib.request, re
UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Safari/537.36"
out = []
def sh(c): return subprocess.run(c, capture_output=True, text=True, timeout=60).stdout + subprocess.run(["true"]).__class__.__name__ * 0
def play(url, hdr=""):
    c = ["ffmpeg", "-hide_banner", "-nostdin", "-loglevel", "error", "-user_agent", UA] + (["-headers", hdr] if hdr else []) + ["-rw_timeout", "15000000", "-i", url, "-t", "4", "-vn", "-f", "null", "-"]
    try: p = subprocess.run(c, capture_output=True, text=True, timeout=40); return p.returncode == 0, (p.stderr.strip().splitlines() or [""])[-1][:120]
    except Exception as e: return False, str(e)
for q in ["ABC Sydney", "702", "ABC Radio Sydney NSW", "ABC Brisbane", "612 ABC", "ABC Radio Brisbane QLD", "Ultra 106", "Ultra106five", "Viet Washington", "VOH", "Cherry Radio", "Vinh Long", "ABC Local", "ABC Radio"]:
    try:
        d = json.load(urllib.request.urlopen(urllib.request.Request("https://de1.api.radio-browser.info/json/stations/search?name=" + urllib.parse.quote(q) + "&hidebroken=true&order=clickcount&reverse=true&limit=25", headers={"User-Agent": UA}), timeout=20))
        out.append(f"== RB {q}")
        for s in d: out.append(f"   {s['name']} | {s['countrycode']} {s.get('state','')} | {s['codec']} {s['bitrate']} | ok={s.get('lastcheckok')} | {s['url_resolved']}")
    except Exception as e: out.append(f"== RB {q} ERR {e}")
voh = open("voh.txt").read().strip()
for name, u, h in [("cherry tin-tuc referer", "https://cherryradio.com.au/stream/tin-tuc.mp3", "Referer: https://cherryradio.com.au/\r\n"),
                   ("cherry tru-tinh referer", "https://cherryradio.com.au/stream/tru-tinh.mp3", "Referer: https://cherryradio.com.au/\r\n"),
                   ("voh999 referer", voh, "Referer: https://voh.com.vn/\r\nOrigin: https://voh.com.vn\r\n")]:
    ok, n = play(u, h); out.append(f"== PLAY {name}: {ok} {n}")
for u in ["https://cherryradio.com.au/stream/tin-tuc.mp3", "https://cherryradio.com.au/", "https://radiovietnamonline.com/api/v3/radios/phatthanh/radio-vinhlong.m3u8", voh]:
    p = subprocess.run(["curl", "-sL", "-m", "15", "-A", UA, "-D", "-", "-r", "0-600", u], capture_output=True, timeout=30)
    out.append(f"== CURL {u[:80]}\n" + p.stdout[:1200].decode("utf-8", "replace"))
for u in ["https://www.theguardian.com/news/series/todayinfocus/podcast.xml"]:
    p = subprocess.run(["curl", "-sL", "-m", "20", "-A", UA, "-o", "/dev/null", "-w", "%{http_code} %{size_download} %{url_effective}", u], capture_output=True, text=True, timeout=30); out.append(f"== FEED {u} {p.stdout}")
d = json.load(urllib.request.urlopen("https://itunes.apple.com/lookup?id=1440133626,6834661764"))
for r in d["results"]:
    p = subprocess.run(["curl", "-sL", "-m", "20", "-A", UA, "-w", "\n%{http_code}", r["feedUrl"]], capture_output=True, timeout=30)
    b = p.stdout.decode("utf-8", "replace"); out.append(f"== FEED {r['collectionName']} {r['feedUrl']} -> {b[-4:]} items {b.count('<item')} {b[:200]!r}")
open("explore.txt", "w").write("\n".join(out)); print("\n".join(out))
