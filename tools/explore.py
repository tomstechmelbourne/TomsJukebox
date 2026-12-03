#!/usr/bin/env python3
import json, re, time, urllib.parse, urllib.request
UA = {"User-Agent": "Mozilla/5.0 TomsJukebox-explore/0.9.10"}
out = []
def say(s=""): out.append(str(s)); print(s, flush=True)
def get(url, n=600000, t=20):
    try:
        r = urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=t); return r.read(n).decode("utf-8", "replace"), r.headers.get("Content-Type", "")
    except Exception as e: return None, str(e)
def ok(url):
    try:
        r = urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=12); b = r.read(2000); return f"{r.status} {r.headers.get('Content-Type','')} {len(b)}B"
    except Exception as e: return "FAIL " + str(e)[:60]
def rb(path):
    for h in ["de1.api.radio-browser.info", "nl1.api.radio-browser.info", "at1.api.radio-browser.info"]:
        s, _ = get("https://" + h + path)
        if s:
            try: return json.loads(s)
            except Exception: pass
    return []
say("##### HI-FI streams")
for u in ["https://stream.radioparadise.com/flac", "https://stream.radioparadise.com/mellow-flac", "https://stream.radioparadise.com/rock-flac", "https://stream.radioparadise.com/global-flac",
          "https://stream.radioparadise.com/aac-320", "https://stream.radioparadise.com/mellow-aac-320", "https://icecast.radiofrance.fr/fip-hifi.aac", "https://icecast.radiofrance.fr/francemusique-hifi.aac",
          "https://icecast.radiofrance.fr/fipjazz-hifi.aac", "https://icecast.radiofrance.fr/fipgroove-hifi.aac", "https://stream.srg-ssr.ch/srgssr/rsc_de/aac/96", "https://stream.srg-ssr.ch/srgssr/rsc_de/mp3/128",
          "https://live-radio01.mediahubaustralia.com/2FMW/aac/", "https://mediaserviceslive.akamaized.net/hls/live/2038317/classic2/index.m3u8"]:
    say(f"  {u} -> {ok(u)}")
for q in ["/json/stations/search?codec=FLAC&hidebroken=true&order=clickcount&reverse=true&limit=25"]:
    for o in rb(q): say(f"  RB {o.get('name')!r} | {o.get('url_resolved')} | {o.get('bitrate')} {o.get('codec')} | {o.get('countrycode')}")
say("##### Thanh Ca radio")
for nm in ["Thanh Ca", "Thánh Ca", "Catholic Vietnam", "Radio Veritas", "Radio Maria Vietnam", "Vietcatholic", "Cong Giao", "Ave Maria", "Gregorian", "Catholic"]:
    say(f"## {nm}")
    for o in rb(f"/json/stations/search?name={urllib.parse.quote(nm)}&hidebroken=true&order=clickcount&reverse=true&limit=8"):
        say(f"  {o.get('name')!r} | {o.get('countrycode')} | {o.get('url_resolved')} | {o.get('bitrate')} {o.get('codec')} | lang={o.get('language')}")
    time.sleep(0.4)
say("##### ITUNES")
for term in ["Thánh Ca", "Thánh Ca Công Giáo", "Nhạc Thánh Ca", "Thánh Ca Mùa Vọng", "Thánh Ca Giáng Sinh", "Giờ Kinh Phụng Vụ", "Kinh Mân Côi", "Lời Chúa Hằng Ngày", "Kinh Truyền Tin", "Catholic hymns", "Gregorian chant"]:
    s, _ = get("https://itunes.apple.com/search?" + urllib.parse.urlencode({"term": term, "entity": "podcast", "limit": 10, "country": "au"}))
    say(f"## {term}")
    try:
        for r in json.loads(s or "{}").get("results", []):
            say(f"  {r.get('collectionId')} | {r.get('collectionName')} | {r.get('artistName')} | {r.get('releaseDate','')[:10]} | n={r.get('trackCount')}")
    except Exception as e: say("  err " + str(e))
    time.sleep(2.5)
open("explore.txt", "w", encoding="utf-8").write("\n".join(out) + "\n")
