#!/usr/bin/env python3
import json, subprocess, urllib.parse, urllib.request
UA = "Mozilla/5.0 (Linux; Android 15) TomsJukebox/0.9.11"
out = []
def play(url):
    try:
        p = subprocess.run(["ffmpeg","-hide_banner","-nostdin","-loglevel","error","-user_agent",UA,"-rw_timeout","15000000","-i",url,"-t","4","-vn","-f","null","-"],capture_output=True,text=True,timeout=40)
        return p.returncode == 0, (p.stderr.strip().splitlines() or [""])[-1][:100]
    except Exception as e: return False, str(e)
for q in ["4EB", "4EB Global", "Radio 2ooo", "2ooo", "2000FM", "Radio 2000", "5EBI", "3ZZZ", "SBS Radio 1"]:
    try:
        d = json.load(urllib.request.urlopen(urllib.request.Request("https://de1.api.radio-browser.info/json/stations/search?name="+urllib.parse.quote(q)+"&hidebroken=true&order=clickcount&reverse=true&limit=10", headers={"User-Agent": UA}), timeout=20))
        out.append(f"== RB {q}")
        for s in d[:6]:
            ok, n = play(s['url_resolved'])
            out.append(f"   {'OK ' if ok else 'BAD'} {s['name']} | {s['countrycode']} | {s['codec']} {s['bitrate']} | {s['url_resolved']} | {n}")
    except Exception as e: out.append(f"== RB {q} ERR {e}")
open("explore.txt","w").write("\n".join(out)); print("\n".join(out))
