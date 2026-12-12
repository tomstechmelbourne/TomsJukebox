#!/usr/bin/env python3
import re, urllib.request
UA={"User-Agent":"Mozilla/5.0 (Linux; Android 14) TomsJukebox-CI"}
out=[]
for u in ["https://zeno.fm/radio/Divine-Mercy-Vietnamese-Radio/","https://radioltxc.org/","https://radioltxc.org/category/cac-thanh/","https://zeno.fm/api/stations/search?query=Divine%20Mercy%20Vietnamese","https://api.zeno.fm/api/stations/?search=Divine%20Mercy%20Vietnamese"]:
  try:
    b=urllib.request.urlopen(urllib.request.Request(u,headers=UA),timeout=20).read().decode('utf-8','ignore')
    out.append(f"== {u} len={len(b)}")
    for m in sorted(set(re.findall(r'[^"\'\s<>]*(?:stream|mount|zeno\.fm/[a-z0-9]{8,}|\.mp3|\.aac|icecast|listen)[^"\'\s<>]*',b,re.I)))[:80]: out.append("   "+m[:220])
  except Exception as e: out.append(f"ERR {u} {e}")
open("explore.txt","w").write("\n".join(out))
