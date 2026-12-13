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
# 2. (0.9.15) Library with the orange sub-tabs, Radio: Nhạc Nhẹ & Hòa Tấu and Thánh Ca & Giờ Kinh
adb exec-out screencap -p > shots/api${API}_2_library.png
for f in CALM HYMN; do adb shell am start -n $M --es radio_filter $f; sleep 4; adb exec-out screencap -p > shots/api${API}_radio_$f.png; done
# 3. every new station plays (state 3 = playing in the media session)
: > shots/stations15.txt
while IFS= read -r st; do
  adb shell am start -n $M --es play_station "'$st'"; sleep 14
  s=$(adb shell dumpsys media_session | grep -o "state=PlaybackState {state=[0-9]*" | head -1 | grep -o "[0-9]*$")
  echo "$s | $st" >> shots/stations15.txt
done <<'EOS'
Chân Lý Á Châu (Radio Veritas Asia)
Radio Lòng Chúa Thương Xót @Hoa Kỳ
Radio Art – Piano & Guitar
Radio Art – Piano
Radio Art – Solo Instruments (Độc Tấu)
Radio Art – Solo Guitar
Radio Art – Guitar
Radio Art – Piano Trios (Tam Tấu)
Radio Art – Chopin
Calm Radio – Solo Piano
Chopin (Epic Piano)
Liszt (Epic Piano)
Classical Radio – Liszt
Baroque Sonatas Radio
Radio Swiss Classic
EOS
cat shots/stations15.txt
# 4. 3D covers on Now Playing (a station is playing), the 4 look 3D, the 3 3D visualisations
for cs in tilt vinyl cd cassette; do adb shell am start -n $M --es cover_style $cs --ez open_now true; sleep 4; adb exec-out screencap -p > shots/api${API}_cover_$cs.png; done
for lk in glass3d soft3d chrome3d amp3d; do adb shell am start -n $M --es apply_look lk:$lk --ez open_now true; sleep 4; adb exec-out screencap -p > shots/api${API}_look_$lk.png; done
adb shell am start -n $M --es apply_look lk:default --es cover_style flat; sleep 2
for v in 0 1 2; do adb shell am start -n $M --ei set_viz3d $v --ez full_viz true; sleep 4; adb exec-out screencap -p > shots/api${API}_viz3d_$v.png; adb shell input keyevent 4; sleep 1; done
# 5. 3D and Earth clock faces (standby)
for f in 0 1 2 3 4 5; do adb shell am start -n $M --es standby_face k:$f --ez force_standby true; sleep 5; adb exec-out screencap -p > shots/api${API}_face_k$f.png; done
adb shell am start -n $M --ez force_standby false; sleep 2
# 6. page change: card flip and turning box, caught half way
for fx in flip cube; do adb shell am start -n $M --es page_fx $fx --es open_tab 0; sleep 2
  adb shell am start -n $M --es open_tab 1; sleep 0.25; adb exec-out screencap -p > shots/api${API}_page_$fx.png; sleep 2; done
adb shell am start -n $M --es page_fx fade --es open_tab 2; sleep 25
for k in 1 2 3 4 5 6 7 8; do adb exec-out screencap -p > shots/api${API}_pod_$k.png; adb shell input swipe 500 1500 500 500 400; sleep 2; done
adb shell am start -n $M --es open_tab 0; sleep 2
# 7. real playback, 1 minute each + screen off/on
[ "$SKIP_PLAY" = 1 ] || PT_CHECKS=3 bash tools/playtest.sh $API
# 8. Fold8 shapes for the Podcast page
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
