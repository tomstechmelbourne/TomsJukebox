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
# 2. (0.9.16) every screen: texts must not sit on top of each other or be cut "…" (Tom's rule) – phone size first
D=/sdcard/Android/data/com.tomstechsolutions.jukebox/files
dump() {  # $1 = name, rest = extras for the activity
  local n=$1; shift
  adb shell am start -n $M "$@" --es ui_dump "$n" < /dev/null; sleep 6
  adb pull $D/ui_$n.xml shots/ui_$n.xml >/dev/null 2>&1 < /dev/null
  adb exec-out screencap -p > shots/api${API}_$n.png < /dev/null
}
screens() {  # $1 = size tag
  local z=$1
  dump ${z}_library --es open_tab 0
  for f in HOME VIC SA VN VIET NAT HYMN CALM; do dump ${z}_radio_$f --es radio_filter $f; done
  dump ${z}_podcast --es open_tab 2
  dump ${z}_more --es open_tab 4 --es more_group none
  for g in look lock edge play fold text data; do dump ${z}_more_$g --es more_group $g; done   # 0.9.17: Thêm in 7 groups
  dump ${z}_sleep --ez open_sleep true                                                         # 0.9.17: sheet from the bottom
  dump ${z}_eq --es open_tab 3                                                                 # 0.9.18: 7 Samsung sound styles
  dump ${z}_moonsun --ez open_moonsun true                                                     # 0.9.18: Trăng & Mặt Trời
  dump ${z}_now_radio --ez open_now true
}
adb shell am start -n $M --es play_station "'Fox FM 101.9'" < /dev/null; sleep 15
screens phone
# 3. back 30 seconds and Trực Tiếp (radio from memory)
adb shell am start -n $M --es play_station "'Radio Art – Piano'" < /dev/null; sleep 45
adb shell am start -n $M --ez radio_back true < /dev/null; sleep 6
adb shell am start -n $M --ez open_now true < /dev/null; sleep 4; adb exec-out screencap -p > shots/api${API}_back30.png
echo "back30: $(adb shell dumpsys media_session < /dev/null | grep -m1 -o "PlaybackState {state=[^,]*")" > shots/back30.txt
adb logcat -d | grep -i "TJPlayLog" | tail -20 >> shots/back30.txt; cat shots/back30.txt
# 4. new Melbourne / Adelaide stations play
: > shots/stations16.txt
while IFS= read -r st; do
  adb shell am start -n $M --es play_station "'$st'" < /dev/null; sleep 14
  s=$(adb shell dumpsys media_session < /dev/null | grep -m1 -o "PlaybackState {state=[^,]*")
  echo "$s | $st" >> shots/stations16.txt
done <<'EOS'
Fox FM 101.9
SEN 1116
Coast FM 88.7
EOS
cat shots/stations16.txt
# 5. the 6 new glossy looks (with the new buttons) on Now Playing, the kept waves, the clock faces
for lk in oneui oneui_light oneui_frost oneui_black; do adb shell am start -n $M --es apply_look lk:$lk --ez open_now true < /dev/null; sleep 4; adb exec-out screencap -p > shots/api${API}_look_$lk.png; done
adb shell am start -n $M --es apply_look lk:oneui < /dev/null; sleep 2   # 0.9.17: back to the default look
for bt in blue light; do adb shell am start -n $M --es bar_tint $bt --es open_tab 0 < /dev/null; sleep 4; adb exec-out screencap -p > shots/api${API}_bar_$bt.png; done   # 0.9.18 Màu Thanh Nhạc
adb shell am start -n $M --es bar_tint cover < /dev/null; sleep 2
for cs in vinyl cd; do adb shell am start -n $M --es cover_style $cs --ez open_now true < /dev/null; sleep 4; adb exec-out screencap -p > shots/api${API}_cover_$cs.png; done
adb shell am start -n $M --es cover_style flat < /dev/null; sleep 1
for f in 0 1 2 4; do adb shell am start -n $M --es standby_face k:$f --ez force_standby true < /dev/null; sleep 6; adb exec-out screencap -p > shots/api${API}_face_k$f.png; done
adb shell am start -n $M --ez force_standby false < /dev/null; sleep 2
# 7. real playback, 1 minute each + screen off/on
[ "$SKIP_PLAY" = 1 ] || PT_CHECKS=3 bash tools/playtest.sh $API
# 8. Fold8 shapes (inner and outer screen): the same text check
for sz in 1386x1848 1152x1820; do
  case $sz in 1152x1820) adb shell wm density 448 ;; *) adb shell wm density 315 ;; esac
  adb shell wm size $sz; sleep 4
  if [ $sz = 1152x1820 ]; then adb shell am start -n $M --ez force_cover true < /dev/null; tag=outer; else adb shell am start -n $M --ez force_cover false < /dev/null; tag=inner; fi
  sleep 4; screens fold8$tag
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
python3 tools/overlap_check.py shots/ui_*.xml; OVL=$?
adb logcat -d > shots/api${API}_logcat.txt
grep -A 30 "FATAL EXCEPTION" shots/api${API}_logcat.txt | grep -B2 -A 28 "Process: com.tomstechsolutions.jukebox" > shots/api${API}_crash.txt || true
if [ -z "$PID" ] || [ -s shots/api${API}_crash.txt ]; then echo "APP CRASHED on API $API"; cat shots/api${API}_crash.txt; exit 1; fi
if [ $OVL != 0 ]; then echo "TEXT OVERLAP / CUT LABELS FOUND – see shots/overlap_report.txt"; exit 1; fi
echo "API $API OK (pid $PID)"
