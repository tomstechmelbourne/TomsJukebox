#!/usr/bin/env python3
import subprocess
out = []
def cu(u, ua, extra=[]):
    p = subprocess.run(["curl", "-s", "-m", "12", "-A", ua, "-D", "-", "-o", "/tmp/body", "-w", "\n=> %{http_code} %{size_download} %{url_effective}", "-r", "0-3000"] + extra + [u], capture_output=True, timeout=30)
    return p.stdout.decode("utf-8", "replace")[-900:]
for ua in ["ExoPlayerLib/2.19.1", "Mozilla/5.0 (Linux; Android 15; SM-F966B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36", "TomsJukebox/0.9.4 (Android; Tom's Technology Solutions)", "VLC/3.0.20 LibVLC/3.0.20"]:
    for u in ["https://cherryradio.com.au/stream/tin-tuc.mp3", "https://cherryradio.com.au/stream/tru-tinh.mp3"]:
        out.append(f"== {ua[:30]} {u}\n" + cu(u, ua))
for u in ["https://a11.asurahosting.com:6750/radio.mp3", "http://varadio.serverroom.net:7968/", "http://varadio.serverroom.net:7968/;", "https://tinhca.org/podcast/kinh-nguyen.xml", "https://www.theguardian.com/news/series/todayinfocus/podcast.xml", "https://feeds.acast.com/public/shows/todayinfocus"]:
    out.append(f"== EXO {u}\n" + cu(u, "ExoPlayerLib/2.19.1", ["-L"]))
    out.append(f"== CHROME {u}\n" + cu(u, "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Safari/537.36", ["-L"]))
open("explore.txt", "w").write("\n".join(out)); print("\n".join(out))
