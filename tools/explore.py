#!/usr/bin/env python3
"""0.9.8 research run (GitHub Actions): find Vietnamese stations in Australia, more VN/music stations, podcasts, Radio Chân Trời Mới."""
import json, re, time, urllib.parse, urllib.request

UA = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) TomsJukebox-explore/0.9.8"}
out = []
def say(s=""):
    out.append(str(s)); print(s, flush=True)

def get(url, n=400000, t=20):
    try:
        r = urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=t)
        return r.read(n).decode("utf-8", "replace"), r.headers.get("Content-Type", "")
    except Exception as e:
        return None, str(e)

def rb(path):
    for h in ["de1.api.radio-browser.info", "nl1.api.radio-browser.info", "at1.api.radio-browser.info", "de2.api.radio-browser.info"]:
        s, _ = get(f"https://{h}{path}")
        if s:
            try: return json.loads(s)
            except Exception: pass
    return []

def stream_ok(url):
    try:
        r = urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=12)
        ct = r.headers.get("Content-Type", ""); b = r.read(4096)
        return f"{r.status} {ct} {len(b)}B"
    except Exception as e:
        return "FAIL " + str(e)[:60]

say("##### RADIO BROWSER: Vietnamese language, Australia")
for o in rb("/json/stations/search?language=vietnamese&countrycode=AU&limit=100") + rb("/json/stations/search?countrycode=AU&tag=vietnamese&limit=100"):
    say(f"  {o.get('name')!r} | {o.get('url_resolved')} | {o.get('bitrate')} {o.get('codec')} | ok={o.get('lastcheckok')} | {o.get('homepage')}")

names = ["2VNR", "VNR", "Cherry Radio", "Cherry", "97.4", "FM974", "Vietnamese Voice", "Viet Uc", "Việt Úc", "Uc Chau", "Úc Châu", "Phat Thanh Viet Nam",
         "Vietnam Sydney", "2OOO", "2000FM", "Radio 2000", "3ZZZ", "Saigon Radio Australia", "VTV", "VOH", "VOH FM", "VOV Giao Thong", "Can Tho", "Vinh Long",
         "Dong Nai", "Binh Duong", "Dong Thap", "An Giang", "Long An", "Tien Giang", "Ben Tre", "Kien Giang", "Ca Mau", "Soc Trang", "Ba Ria", "Tay Ninh", "Khanh Hoa", "Da Nang", "Hue",
         "bolero", "nhac vang", "Trinh Cong Son", "tien chien", "nhac tru tinh", "Asia", "Thuy Nga", "Viet Nam Radio", "Radio Saigon",
         "chanson", "French oldies", "Nostalgie", "Gold AU", "Magic", "Smooth Chill", "smoothfm", "classical", "ABC Classic", "jazz", "smooth jazz",
         "meditation", "zen", "buddhist", "Phat Giao", "Catholic", "Radio Maria", "Vatican", "Veritas"]
for nm in names:
    say(f"##### name={nm}")
    for o in rb(f"/json/stations/search?name={urllib.parse.quote(nm)}&hidebroken=true&order=clickcount&reverse=true&limit=8"):
        say(f"  {o.get('name')!r} | {o.get('countrycode')} {o.get('state')} | {o.get('url_resolved')} | {o.get('bitrate')} {o.get('codec')} | votes={o.get('votes')} lang={o.get('language')}")
    time.sleep(0.4)

say("##### VIETNAMESE (VN country) by clickcount")
for o in rb("/json/stations/search?countrycode=VN&hidebroken=true&order=clickcount&reverse=true&limit=80"):
    say(f"  {o.get('name')!r} | {o.get('state')} | {o.get('url_resolved')} | {o.get('bitrate')} {o.get('codec')} | votes={o.get('votes')}")

say("##### WEBSITES (look for stream links)")
for site in ["http://fm974.com.au/", "https://cherryradio.com.au/", "https://www.2vnrradio.com/", "https://www.2vnrradio.com/listen.html",
             "https://www.daiphatthanhvietnamucchau.com/", "https://www.radio2tripleo.com.au/", "https://www.3zzz.com.au/", "https://voh.com.vn/radio.html",
             "https://www.nguoiviet.tv/radio-chan-troi-moi/"]:
    s, ct = get(site, 900000)
    if not s:
        say(f"  {site}: {ct}"); continue
    links = set(re.findall(r'(https?://[^\s"\'<>]+?(?:\.mp3|\.aac|\.m3u8?|\.pls|/stream[^\s"\'<>]*|/live[^\s"\'<>]*|:\d{4}/[^\s"\'<>]*|listen[^\s"\'<>]*|icecast[^\s"\'<>]*|shoutcast[^\s"\'<>]*|zeno\.fm[^\s"\'<>]*|streamguys[^\s"\'<>]*|radio\.co[^\s"\'<>]*|soundcloud[^\s"\'<>]*|mixlr[^\s"\'<>]*))', s, re.I))
    say(f"  {site}: {len(s)} chars; candidates:")
    for l in sorted(links)[:40]:
        say(f"     {l}  -> {stream_ok(l) if re.search(r'mp3|aac|m3u|pls|stream|live|:\d{4}|zeno|streamguys', l, re.I) else ''}")

say("##### SOUNDCLOUD radio-ctm")
for u in ["https://soundcloud.com/radio-ctm", "https://soundcloud.com/chantroimoimedia"]:
    s, ct = get(u, 2000000)
    if not s:
        say(f"  {u}: {ct}"); continue
    ids = set(re.findall(r'soundcloud://users:(\d+)', s)) | set(re.findall(r'"id":(\d+),"kind":"user"', s)) | set(re.findall(r'users:(\d+)', s))
    say(f"  {u}: ids={ids}")
    for i in list(ids)[:3]:
        f, fct = get(f"https://feeds.soundcloud.com/users/soundcloud:users:{i}/sounds.rss", 600000)
        if f:
            titles = re.findall(r"<title>(.*?)</title>", f)[:6]; dates = re.findall(r"<pubDate>(.*?)</pubDate>", f)[:3]
            say(f"    RSS {i}: OK {len(f)} chars; titles={titles}; dates={dates}")
        else:
            say(f"    RSS {i}: {fct}")

say("##### ITUNES PODCAST SEARCH")
terms = ["Chân Trời Mới", "Radio Chan Troi Moi", "SBS Vietnamese", "sách nói", "truyện đêm khuya", "kể chuyện", "Việt Nam podcast", "Hiếu TV", "Have A Sip",
         "Vietcetera", "Tri thức", "suy niệm Lời Chúa", "Lời Chúa mỗi ngày", "Công Giáo", "Dòng Tên", "Vatican News Tiếng Việt", "Thánh Kinh", "Phật Giáo",
         "đời sống Úc", "sức khỏe", "công nghệ Việt", "tiếng Anh cho người Việt", "BBC Global News", "ABC News Daily", "The Daily", "Casefile True Crime",
         "Darknet Diaries", "Hamish and Andy", "Conversations ABC", "Lex Fridman", "TED Talks Daily", "The Briefing Australia"]
for term in terms:
    s, _ = get("https://itunes.apple.com/search?" + urllib.parse.urlencode({"term": term, "entity": "podcast", "limit": 8, "country": "au"}))
    say(f"## {term}")
    try:
        for r in json.loads(s or "{}").get("results", []):
            say(f"  {r.get('collectionId')} | {r.get('collectionName')} | {r.get('artistName')} | {r.get('releaseDate','')[:10]} | n={r.get('trackCount')} | {r.get('feedUrl')}")
    except Exception as e:
        say("  err " + str(e))
    time.sleep(2.5)

open("explore.txt", "w", encoding="utf-8").write("\n".join(out) + "\n")
