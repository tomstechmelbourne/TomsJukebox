#!/bin/bash
# Quick check for a small build (Tom's choice 7/12/2026): one emulator, real playback 1 minute each, only the screens that changed.
set -x
API=$1
APK=$(ls app/build/outputs/apk/release/*.apk | head -1)
M=com.tomstechsolutions.jukebox/.ui.MainActivity
mkdir -p shots
adb wait-for-device
for i in $(seq 1 60); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ] && break; sleep 5; done
sleep 30
ok=0
for i in 1 2 3; do
  until adb shell pm path android >/dev/null 2>&1; do sleep 5; done
  if adb install -r -g "$APK" 2>&1 | grep -q Success; then ok=1; break; fi
  sleep 30
done
[ $ok = 1 ] || { echo "INSTALL FAILED (emulator)"; exit 1; }
adb shell pm grant com.tomstechsolutions.jukebox android.permission.POST_NOTIFICATIONS 2>/dev/null
adb logcat -c
adb shell settings put global animator_duration_scale 1; adb shell settings put global transition_animation_scale 1; adb shell settings put global window_animation_scale 1
# 1. the app opens (with the new opening) and is alive
adb shell am start -n $M; for k in 0 1 2 3 4 5 6 7 8 9 10 11; do adb exec-out screencap -p > shots/api${API}_0_open_$k.png; done
sleep 5; adb exec-out screencap -p > shots/api${API}_1_start.png
# 2. the 4 new openings (the emulator runs with animations off: switch them on, or the opening ends at once)
# (slowed 4×, three moments each: melting, sharp + neon, calming)
for st in 0 1 2 3; do adb shell am start -n $M --ei preview_splash $st --ei splash_slow 4; sleep 2.2
  adb exec-out screencap -p > shots/api${API}_splash14_${st}_a.png; sleep 1.5; adb exec-out screencap -p > shots/api${API}_splash14_${st}_b.png
  sleep 1.6; adb exec-out screencap -p > shots/api${API}_splash14_${st}_c.png; sleep 3; done
# 3. Podcast page: the two new groups (they load from the internet)
adb shell am start -n $M --es open_tab 2; sleep 20
for k in 1 2 3 4 5 6; do adb exec-out screencap -p > shots/api${API}_pod_$k.png; adb shell input swipe 500 1500 500 600 400; sleep 2; done
# 4. an audiobook channel: part 1 first, "Phần 1/N"
adb shell am start -n $M --ei open_book 0; sleep 12; adb exec-out screencap -p > shots/api${API}_book_0.png
adb shell am start -n $M --ei open_book 1; sleep 12; adb exec-out screencap -p > shots/api${API}_book_1.png
adb shell input keyevent 4; sleep 1
# 5. real playback, 1 minute each + screen off/on
[ "$SKIP_PLAY" = 1 ] || PT_CHECKS=3 bash tools/playtest.sh $API
# 6. Fold8 shapes for the Podcast page
for sz in 1386x1848 1152x1820; do
  case $sz in 1152x1820) adb shell wm density 448 ;; *) adb shell wm density 315 ;; esac
  adb shell wm size $sz; sleep 4
  [ $sz = 1152x1820 ] && adb shell am start -n $M --ez force_cover true --es open_tab 2 || adb shell am start -n $M --ez force_cover false --es open_tab 2
  sleep 6; adb exec-out screencap -p > shots/api${API}_fold8_${sz}_podcast.png
done
adb shell wm size reset; adb shell wm density reset; adb shell am start -n $M --ez force_cover false; sleep 2
pkill -f 'http.server 8765' || true
python3 -c "
import glob
for f in glob.glob('shots/*.png'):
    b=open(f,'rb').read(); i=b.find(b'\\x89PNG')
    if i>0: open(f,'wb').write(b[i:])
" || true
PID=$(adb shell pidof com.tomstechsolutions.jukebox)
adb logcat -d > shots/api${API}_logcat.txt
grep -A 30 "FATAL EXCEPTION" shots/api${API}_logcat.txt | grep -B2 -A 28 "Process: com.tomstechsolutions.jukebox" > shots/api${API}_crash.txt || true
if [ -z "$PID" ] || [ -s shots/api${API}_crash.txt ]; then echo "APP CRASHED on API $API"; cat shots/api${API}_crash.txt; exit 1; fi
echo "API $API OK (pid $PID)"
