#!/usr/bin/env python3
# 0.9.15 probe: podcast names (iTunes) + radio names (Radio Browser) + direct stream links
import json, time, urllib.parse, urllib.request
UA={"User-Agent":"TomsJukebox-CI"}
def get(u,t=20,n=None):
    r=urllib.request.urlopen(urllib.request.Request(u,headers=UA),timeout=t); return r.read(n) if n else r.read()
out=[]
pods={
 "news":["BBC Tiếng Việt","BBC News Tiếng Việt","VOA Tiếng Việt","SBS Vietnamese","SBS Việt ngữ","Người Việt","VnExpress","Tuổi Trẻ podcast","RFI Tiếng Việt","RFA Tiếng Việt","Thanh Niên podcast","Tin tức thời sự","Bản tin"],
 "hymn":["Thánh Ca","Thánh ca Công Giáo","Thánh ca Việt Nam","Hát Thánh Ca","Thánh Ca Giáng Sinh","Thánh Ca Tuyển Chọn","Catholic hymns","Taizé"],
 "comedy":["Hughesy We Have A Problem","The Little Dum Dum Club","Wilosophy","Fitzy and Wippa","Will and Woody","Kyle and Jackie O","Hamish and Andy","Chrissie Swan","Shameless podcast","Mamamia Comedy","Australian comedy podcast"],
 "calm":["Piano Music Ronald Johns","Relaxing Piano Playlist","Quietude","Restnote","Keyzen","Calm Pills","YourClassical Daily Download","Classical Podcasts","Classical New York","Classical Guitar LPs","Classical Guitar Composers","tonebase","Hidden Guzheng Echoes","solo piano","classical guitar music"],
}
for g,qs in pods.items():
  for q in qs:
    for c in ["vn","au","us"]:
      u=f"https://itunes.apple.com/search?media=podcast&country={c}&limit=6&term={urllib.parse.quote(q)}"
      d={"results":[]}
      for a in range(3):
        try: d=json.loads(get(u)); break
        except Exception: time.sleep(8)
      res=[r for r in d.get("results",[]) if r.get("feedUrl")]
      out.append(f"== [{g}] {q} ({c})")
      for r in res: out.append(f"   {r.get('collectionId')} | {r.get('releaseDate','')[:10]} | {r.get('trackCount')} | {r.get('collectionName')} | {r.get('artistName')}")
      time.sleep(3)
      if res: break
ids="879841586,1557483436,381153201,1366089840,1435939939,1880008932,1571503601,1574624782,1731182745,161320292,1516748346,1896670849,1503989676,1861572093,1121926361,1852311207,1459332175,350709505,1455446173"
try:
  d=json.loads(get("https://itunes.apple.com/lookup?id="+ids)); out.append("== LOOKUP")
  for r in d.get("results",[]): out.append(f"   {r.get('collectionId')} | {r.get('releaseDate','')[:10]} | {r.get('collectionName')}")
except Exception as e: out.append(f"LOOKUP ERR {e}")
hosts=["de1.api.radio-browser.info","nl1.api.radio-browser.info","at1.api.radio-browser.info"]
def rb(p):
  for h in hosts:
    try: return json.loads(get(f"https://{h}{p}"))
    except Exception: pass
  return None
for q in ["Radio Art - Piano","Radio Art - Guitar","Radio Art - Solo","Radio Art","Calm Radio - Solo Piano","Calm Radio - Classical Guitar","Calm Radio - Guitar","Relaxing Guitar","Guitar Meditation","Chopin","Liszt","Nocturne","Piano Trio","Sonata","Radio Swiss Classic","Divine Mercy","Vietnamese Radio","Veritas Asia","Long Chua","Chan Ly"]:
  d=rb(f"/json/stations/search?name={urllib.parse.quote(q)}&hidebroken=true&order=clickcount&reverse=true&limit=12")
  out.append(f"== RADIO {q}")
  for s in d or []: out.append(f"   {s.get('name')} | {s.get('countrycode')} | {s.get('codec')} {s.get('bitrate')} | {s.get('lastcheckok')} | {s.get('url_resolved')}")
for u in ["https://livestream.rvasia.org:8443/Vietnamese.mp3","https://zeno.fm/radio/Divine-Mercy-Vietnamese-Radio/","https://stream.srg-ssr.ch/srgssr/rsc_de/aac/96","https://stream.srg-ssr.ch/srgssr/rsc_de/mp3/128","http://air.radioart.com/fPiano.mp3","http://air.radioart.com/fPiano_guitar.mp3","http://air.radioart.com/fSolo_instruments.mp3"]:
  try:
    r=urllib.request.urlopen(urllib.request.Request(u,headers=UA),timeout=15); b=r.read(4000)
    out.append(f"URL OK {r.status} {r.headers.get('content-type')} {u} :: {b[:0] if 'audio' in str(r.headers.get('content-type')) else b.decode('utf-8','ignore')[:0]}")
    if 'zeno.fm' in u:
      import re; page=get(u,20).decode('utf-8','ignore'); out.append("   zeno streams: "+" ".join(sorted(set(re.findall(r'https://stream\.zeno\.fm/[A-Za-z0-9]+',page)))[:5]))
  except Exception as e: out.append(f"URL ERR {u} {e}")
open("explore.txt","w").write("\n".join(out))
