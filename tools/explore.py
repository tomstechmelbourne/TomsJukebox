#!/usr/bin/env python3
"""Check every built-in radio station and every suggested podcast: does it still play? (run on GitHub Actions)"""
import json, re, subprocess, time, urllib.parse, urllib.request, email.utils, datetime
from concurrent.futures import ThreadPoolExecutor
UA = "Mozilla/5.0 (Linux; Android 15) TomsJukebox/0.9.10"
D = "app/src/main/java/com/tomstechsolutions/jukebox/data/"
src = open(D + "Stations.kt", encoding="utf-8").read()
rows = re.findall(r'Station\("((?:[^"\\]|\\.)*)", "((?:[^"\\]|\\.)*)", "(\w+)", "(\w+)", "(\w+)"(?:, "([^"]*)")?', src)

def play(url, secs=4):
    """Really decode a few seconds of audio with ffmpeg. Returns (ok, note)."""
    try:
        p = subprocess.run(["ffmpeg", "-hide_banner", "-nostdin", "-loglevel", "error", "-user_agent", UA, "-rw_timeout", "15000000",
                            "-i", url, "-t", str(secs), "-vn", "-f", "null", "-"], capture_output=True, text=True, timeout=40)
        err = (p.stderr or "").strip().splitlines()
        if p.returncode == 0: return True, ""
        return False, (err[-1] if err else f"exit {p.returncode}")[:120]
    except subprocess.TimeoutExpired:
        return False, "timeout"

hosts = ["de1.api.radio-browser.info", "nl1.api.radio-browser.info", "at1.api.radio-browser.info", "de2.api.radio-browser.info"]
def rb(path):
    for h in hosts:
        try:
            return json.loads(urllib.request.urlopen(urllib.request.Request(f"https://{h}{path}", headers={"User-Agent": UA}), timeout=20).read().decode())
        except Exception:
            continue
    return None

def check_station(r):
    name, search, country, group, genre, url = r
    if url:
        ok, note = play(url)
        if not ok: ok, note = play(url)  # one retry
        return f"{'OK ' if ok else 'DEAD'} | {group:5s} | {name} | direct | {url[:90]} | {note}"
    cc = {"AU": "&countrycode=AU", "VN": "&countrycode=VN"}.get(country, "")
    arr = rb(f"/json/stations/search?name={urllib.parse.quote(search)}{cc}&hidebroken=true&order=clickcount&reverse=true&limit=15")
    if arr is None: return f"??  | {group:5s} | {name} | radio-browser not reachable"
    if not arr and cc and country == "OS":
        arr = rb(f"/json/stations/search?name={urllib.parse.quote(search)}&hidebroken=true&order=clickcount&reverse=true&limit=15") or []
    found = [s for s in arr if s.get("lastcheckok", 1) != 0 and s.get("url_resolved")]
    if not found: return f"DEAD | {group:5s} | {name} | radio-browser: not found ('{search}')"
    order = sorted(range(len(found)), key=lambda i: -(min(found[i].get("bitrate", 0), 320) // 64 * 1000 - i))
    pick = found[order[0]]
    ok, note = play(pick["url_resolved"])
    if ok: return f"OK  | {group:5s} | {name} | rb pick: {pick['name'][:40]} {pick.get('bitrate')}k | {pick['url_resolved'][:90]}"
    for i in order[1:6]:
        s = found[i]; ok2, _ = play(s["url_resolved"])
        if ok2: return f"ALT | {group:5s} | {name} | pick fails ({note}); works: {s['name'][:40]} {s.get('bitrate')}k | {s['url_resolved']}"
    return f"DEAD | {group:5s} | {name} | rb pick fails: {pick['name'][:40]} | {pick['url_resolved'][:90]} | {note}"

out = [f"Stations: {len(rows)}   (checked {datetime.datetime.utcnow():%Y-%m-%d %H:%M} UTC from GitHub Actions, USA)"]
with ThreadPoolExecutor(10) as ex:
    res = list(ex.map(check_station, rows))
out += res
out.append(f"SUMMARY stations: OK {sum(r.startswith('OK') for r in res)}  ALT {sum(r.startswith('ALT') for r in res)}  DEAD {sum(r.startswith('DEAD') for r in res)}  ?? {sum(r.startswith('??') for r in res)}")

# ---------------------------------------------------------------- podcasts
psrc = open(D + "PodcastGroups.kt", encoding="utf-8").read()
groups = re.findall(r'PodGroup\("(\w+)", "([^"]+)", "([^"]+)", listOf\((.*?)\)(?:, news = true)?\)', psrc, re.S)
def lookup(ids):
    got = {}
    for country in ["", "&country=vn", "&country=au", "&country=us"]:
        need = [i for i in ids if i not in got]
        if not need: break
        for a in range(3):
            try:
                d = json.load(urllib.request.urlopen(urllib.request.Request("https://itunes.apple.com/lookup?id=" + ",".join(need) + country, headers={"User-Agent": UA}), timeout=25))
                for r in d.get("results", []):
                    if r.get("feedUrl"): got[str(r.get("collectionId"))] = r
                break
            except Exception:
                time.sleep(8)
        time.sleep(3)
    return got
def feed(url):
    try:
        p = subprocess.run(["curl", "-sL", "-m", "30", "-A", UA, "-w", "\n%{http_code}", url], capture_output=True, timeout=40)
        body = p.stdout.decode("utf-8", "replace"); code = body.rsplit("\n", 1)[-1]; body = body.rsplit("\n", 1)[0]
        items = body.count("<item")
        dates = []
        for m in re.findall(r"<pubDate>\s*([^<]+?)\s*</pubDate>", body):
            try: dates.append(email.utils.parsedate_to_datetime(m).replace(tzinfo=None))
            except Exception: pass
        enc = re.search(r'<enclosure[^>]*url="([^"]+)"', body)
        last = max(dates) if dates else None
        playable = None
        if enc:
            e = enc.group(1).replace("&amp;", "&")
            q = subprocess.run(["curl", "-sL", "-m", "25", "-A", UA, "-r", "0-20000", "-o", "/dev/null", "-w", "%{http_code} %{size_download}", e], capture_output=True, text=True, timeout=35).stdout.split()
            playable = bool(q) and q[0] in ("200", "206") and int(q[1]) > 5000
        return code, items, last, playable
    except Exception as e:
        return "ERR", 0, None, None
now = datetime.datetime.utcnow()
pres = []
for key, en, vi, body in groups:
    ids = re.findall(r'"(\d+)"', body)
    got = lookup(ids)
    out.append(f"== PODCAST {vi} ({key}) {len(got)}/{len(ids)}")
    def one(i):
        r = got.get(i)
        if not r: return f"  GONE | {i} | not on Apple Podcasts any more"
        code, items, last, playable = feed(r["feedUrl"])
        age = (now - last).days if last else None
        st = "OK  " if code == "200" and items and playable else ("DEAD" if code != "200" or not items else "NOAUDIO")
        if st == "OK  " and age is not None and age > 365: st = "STOP"
        return f"  {st} | {i} | {r.get('collectionName')} | newest {last:%Y-%m-%d} ({age} days)" if last else f"  {st} | {i} | {r.get('collectionName')} | http {code} items {items}"
    with ThreadPoolExecutor(6) as ex:
        lines = list(ex.map(one, ids))
    out += lines; pres += lines
for name, u in [("Chân Trời Mới Media", "https://feeds.soundcloud.com/users/soundcloud:users:228720654/sounds.rss")]:
    code, items, last, playable = feed(u); out.append(f"  extra | {name} | http {code} items {items} newest {last} audio {playable}")
out.append(f"SUMMARY podcasts: OK {sum(' OK ' in l for l in pres)}  STOP(>1y) {sum('STOP' in l for l in pres)}  DEAD {sum('DEAD' in l for l in pres)}  GONE {sum('GONE' in l for l in pres)}  NOAUDIO {sum('NOAUDIO' in l for l in pres)}")
open("explore.txt", "w", encoding="utf-8").write("\n".join(out) + "\n")
print("\n".join(out))
