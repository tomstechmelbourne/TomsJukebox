#!/usr/bin/env python3
import json, re, subprocess, urllib.parse, urllib.request
UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Safari/537.36"
out = []
def play(url):
    try:
        p = subprocess.run(["ffmpeg","-hide_banner","-nostdin","-loglevel","error","-user_agent",UA,"-rw_timeout","15000000","-i",url,"-t","4","-vn","-f","null","-"],capture_output=True,text=True,timeout=40)
        return p.returncode == 0, (p.stderr.strip().splitlines() or [""])[-1][:100]
    except Exception as e: return False, str(e)
for q in ["2TripleO", "TripleO", "2OOO", "98.5 Sydney", "2000 Languages"]:
    try:
        d = json.load(urllib.request.urlopen(urllib.request.Request("https://de1.api.radio-browser.info/json/stations/search?name="+urllib.parse.quote(q)+"&hidebroken=false&limit=10", headers={"User-Agent": UA}), timeout=20))
        out.append(f"== RB {q}")
        for s in d[:6]:
            ok, n = play(s['url_resolved']); out.append(f"   {'OK ' if ok else 'BAD'} {s['name']} | {s['countrycode']} | {s['codec']} {s['bitrate']} | {s['url_resolved']} | {n}")
    except Exception as e: out.append(f"== RB {q} ERR {e}")
for page in ["https://radio2tripleo.com.au/", "https://www.radio2tripleo.com.au/listen-live/", "https://streema.com/radios/2000FM", "https://onlineradiobox.com/au/2ooo/"]:
    try:
        h = urllib.request.urlopen(urllib.request.Request(page, headers={"User-Agent": UA}), timeout=20).read().decode("utf-8", "replace")
        urls = sorted(set(re.findall(r'https?://[^"\'\s<>]+?(?:\.mp3|\.aac|\.m3u8|\.pls|/stream|/live|/listen|icecast[^"\'\s<>]*|streamguys[^"\'\s<>]*|radio\.co[^"\'\s<>]*|stream[^"\'\s<>]*)', h)))[:40]
        out.append(f"== PAGE {page} ({len(h)} bytes)"); out += ["   " + u for u in urls]
    except Exception as e: out.append(f"== PAGE {page} ERR {e}")
open("explore.txt","w").write("\n".join(out)); print("\n".join(out))
