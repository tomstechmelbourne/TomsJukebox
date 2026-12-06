#!/bin/bash
# 0.9.12 playback test (Tom asked: check carefully before handing over).
# Plays a test sound for 3 minutes as radio, song and podcast, with the screen on, and checks every 30 s that
#   - the media session says PLAYING (so the ⏸ button and the notification card are right),
#   - our music notification is showing,
#   - the app is still alive.
# Then: screen off/on while playing (must keep playing), pause + screen off/on (must stay paused).
# The test sound is made here and served from this computer (the emulator reaches it through adb reverse), so no internet is needed.
API=$1
M=com.tomstechsolutions.jukebox/.ui.MainActivity
PKG=com.tomstechsolutions.jukebox
OUT=shots/api${API}_playtest.txt
mkdir -p shots /tmp/tjsrv
: > $OUT
say() { echo "$*" | tee -a $OUT; }

python3 - <<'EOF'
import math, struct, wave
sr = 22050; sec = 240
with wave.open('/tmp/tjsrv/test.wav', 'wb') as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(sr)
    frames = bytearray()
    for i in range(sr * sec):
        t = i / sr
        f = 220 * (1 + (int(t) % 4) * 0.25)          # a slow 4-note pattern so it is clearly "music"
        frames += struct.pack('<h', int(9000 * math.sin(2 * math.pi * f * t)))
    w.writeframes(bytes(frames))
EOF
(cd /tmp/tjsrv && exec python3 -m http.server 8765 >/dev/null 2>&1 < /dev/null) &
SRV=$!
sleep 2
adb reverse tcp:8765 tcp:8765   # the phone reaches this computer as 127.0.0.1:8765 (works on every Android version)
adb push /tmp/tjsrv/test.wav /sdcard/Music/tj_test.wav >/dev/null 2>&1

state() {   # PLAYING / PAUSED / ... from the media session of our package
  adb shell dumpsys media_session | tr -d '\r' | awk -v p="$PKG" '
    index($0, "package=" p) { inside = 1 }
    inside && /PlaybackState \{/ { if (match($0, /\{state=[A-Z_]*\(?[0-9]*\)?/)) { s = substr($0, RSTART + 1, RLENGTH - 1) } ; print s; exit }'
}
notif() { adb shell dumpsys notification --noredact 2>/dev/null | tr -d '\r' | grep -c "pkg=$PKG.*id=1001\|NotificationRecord.*$PKG.*1001" ; }
alive() { [ -n "$(adb shell pidof $PKG | tr -d '\r')" ] && echo yes || echo no; }
ok=1

run() {   # kind url
  local kind=$1 url=$2
  say "=== $kind: $url"
  adb shell input keyevent KEYCODE_WAKEUP; adb shell input keyevent 82
  adb shell "am start -n $M --es test_play_url '$url' --es test_kind $kind --es open_tab 0" >/dev/null
  sleep 6
  local bad=0
  N=${PT_CHECKS:-7}; for k in $(seq 0 $((N-1))); do
    s=$(state); n=$(notif); a=$(alive)
    say "  t=$((k*30))s session=[$s] notification=$n alive=$a"
    case "$s" in *PLAYING*|*"(3)"*|"state=3") ;; *) bad=1 ;; esac
    [ "$n" -ge 1 ] 2>/dev/null || bad=1
    [ "$a" = yes ] || bad=1
    [ $k = 1 ] && { adb exec-out screencap -p > shots/api${API}_play_${kind}.png
                    adb shell cmd statusbar expand-notifications; sleep 2; adb exec-out screencap -p > shots/api${API}_play_${kind}_notif.png; adb shell cmd statusbar collapse; }
    [ $k -lt $((N-1)) ] && sleep 30
  done
  if [ $bad = 0 ]; then say "  PASS $kind: played $(( (N-1)/2 )) minute(s), notification showing the whole time"; else say "  FAIL $kind"; ok=0; fi
}

run track "http://127.0.0.1:8765/test.wav"
run radio "http://127.0.0.1:8765/test.wav"
run podcast "http://127.0.0.1:8765/test.wav"

say "=== screen off / on while playing"
adb shell "am start -n $M --es test_play_url 'http://127.0.0.1:8765/test.wav' --es test_kind track" >/dev/null; sleep 6
adb shell input keyevent KEYCODE_SLEEP; sleep 25
s1=$(state); adb shell input keyevent KEYCODE_WAKEUP; sleep 4; s2=$(state)
say "  screen off 25 s: [$s1]  after screen on: [$s2]"
case "$s1 $s2" in *PLAYING*PLAYING*|"state=3 state=3") say "  PASS keeps playing with the screen off and on" ;; *) say "  FAIL screen off/on"; ok=0 ;; esac

say "=== pause, screen off / on: must stay paused"
adb shell input keyevent 82
adb shell "am start -n $M --ez test_toggle true" >/dev/null; sleep 3
p1=$(state); adb shell input keyevent KEYCODE_SLEEP; sleep 15; adb shell input keyevent KEYCODE_WAKEUP; sleep 6; p2=$(state)
adb exec-out screencap -p > shots/api${API}_play_paused.png
say "  after pause: [$p1]  after screen off/on: [$p2]"
case "$p1 $p2" in *PAUSED*PAUSED*|"state=2 state=2") say "  PASS stays paused (no playing by itself)" ;; *) say "  FAIL stayed paused?"; ok=0 ;; esac

say "=== play log (Nhật Ký Phát Nhạc) lines"
adb logcat -d -s TJPlayLog:I | tail -40 | tee -a $OUT >/dev/null
[ $ok = 1 ] && say "PLAYTEST PASS" || say "PLAYTEST FAIL"
# keep the test server for the Fold8 shots; smoke.sh stops it
