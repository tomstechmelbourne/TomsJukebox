#!/usr/bin/env python3
import json, re, urllib.request
UA = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/120 Safari/537.36"}
out = []
def say(s=""): out.append(str(s)); print(s, flush=True)
def get(url, n=2000000, t=20):
    try:
        r = urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=t); return r.read(n).decode("utf-8", "replace"), r.headers.get("Content-Type", "")
    except Exception as e: return None, str(e)
def ok(url):
    try:
        r = urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=12); b = r.read(3000); return f"{r.status} {r.headers.get('Content-Type','')} {len(b)}B {b[:120]!r}"
    except Exception as e: return "FAIL " + str(e)[:80]
URLRE = r'https?://[^\s"\'<>\\)]+'
for page in ["https://embed.radio.co/player/e6d396d.js", "https://www.2vnrradio.com/", "https://cherryradio.com.au/js/jquery001.js?vs=1.1.1", "https://cherryradio.com.au/news/realtimechannel/realtime",
             "https://cherryradio.com.au/news/realtimechannel/index", "https://cherryradio.com.au/", "https://radiovietnamonline.com/api/v3/radios/phatthanh", "https://radiovietnamonline.com/",
             "https://radiovietnamonline.com/api/v3/radios", "https://fm974.com.au/", "http://www.fm974.com.au/", "https://www.fm974.com.au/"]:
    s, ct = get(page)
    say(f"##### {page}: {ct if not s else str(len(s)) + ' chars'}")
    if not s: continue
    for u in sorted(set(re.findall(URLRE, s))):
        if re.search(r"stream|listen|radio\.co|\.m3u|\.mp3|\.aac|icecast|shoutcast|zeno|:\d{4}|live|api/v3|radio-", u, re.I) and not re.search(r"\.(css|png|jpg|gif|svg|woff)", u):
            say(f"   {u}  -> {ok(u) if re.search(r'm3u|mp3|aac|listen|stream|:\\d{4}|zeno|radio-', u) else ''}")
    for m in re.findall(r'(?:src|file|url|stream|source)["\']?\s*[:=]\s*["\']([^"\']+)["\']', s)[:40]:
        if re.search(r"mp3|aac|m3u|stream|listen|radio", m, re.I): say(f"   attr: {m}")
    if "radio-" in page or "api" in page: say(s[:3000])
for slug in ["radio-cantho", "radio-vinhlong", "radio-dongnai", "radio-binhduong", "radio-dongthap", "radio-angiang", "radio-longan", "radio-tiengiang", "radio-bentre", "radio-kiengiang",
             "radio-camau", "radio-soctrang", "radio-baria", "radio-tayninh", "radio-binhphuoc", "radio-travinh", "radio-baclieu", "radio-haugiang", "radio-khanhhoa", "radio-danang", "radio-hue",
             "radio-voh999", "radio-voh956", "radio-vovgt", "radio-vov1", "radio-vov3", "radio-hanoi"]:
    say(f"{slug}: {ok('https://radiovietnamonline.com/api/v3/radios/phatthanh/' + slug + '.m3u8')}")
open("explore.txt", "w", encoding="utf-8").write("\n".join(out) + "\n")
