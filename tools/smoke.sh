#!/bin/bash
# Emulator smoke test: install, start, look around, check that the app is still alive, take screenshots.
set -x
API=$1
APK=$(ls app/build/outputs/apk/release/*.apk | head -1)
mkdir -p shots
# wait until Android has really settled (new system images restart system_server once after boot)
adb wait-for-device
for i in $(seq 1 60); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ] && break; sleep 5; done
sleep 45
ok=0
for i in 1 2 3; do
  adb wait-for-device
  until adb shell pm path android >/dev/null 2>&1; do sleep 5; done
  if adb install -r -g "$APK" 2>&1 | grep -q Success; then ok=1; break; fi
  echo "install try $i failed, waiting"; sleep 40
done
[ $ok = 1 ] || { echo "INSTALL FAILED (emulator)"; exit 1; }
adb shell pm grant com.tomstechsolutions.jukebox android.permission.POST_NOTIFICATIONS 2>/dev/null
adb logcat -c
adb shell am start -n com.tomstechsolutions.jukebox/.ui.MainActivity
for k in 0 1 2 3 4 5 6 7 8 9; do adb exec-out screencap -p > shots/api${API}_0_splash_$k.png; done
sleep 6
adb exec-out screencap -p > shots/api${API}_1_library.png
# bottom nav taps (pages) using keyboard shortcuts 2..5
for k in 9 10 11 12; do adb shell input keyevent $k; sleep 3; adb exec-out screencap -p > shots/api${API}_page_$k.png; done
adb shell input keyevent 8; sleep 2
# open Now Playing with L (lyrics) then back
adb shell input keyevent 40; sleep 3; adb exec-out screencap -p > shots/api${API}_now.png
adb shell input keyevent 111; sleep 2
# rotate to landscape
adb shell settings put system accelerometer_rotation 0
adb shell settings put system user_rotation 1; sleep 4
adb exec-out screencap -p > shots/api${API}_landscape.png
adb shell settings put system user_rotation 0; sleep 3
# 0.9.3 pages: theme pack picker, visualisation picker, a theme pack applied, full-screen flag visualisation, podcast page
M=com.tomstechsolutions.jukebox/.ui.MainActivity
adb shell am start -n $M --es open_picker pack; sleep 4; adb exec-out screencap -p > shots/api${API}_picker_pack.png
adb shell input keyevent 4; sleep 2
adb shell am start -n $M --es open_picker viz; sleep 4; adb exec-out screencap -p > shots/api${API}_picker_viz.png
adb shell input keyevent 4; sleep 2
adb shell am start -n $M --ei apply_pack 55 --es open_tab 0; sleep 4; adb exec-out screencap -p > shots/api${API}_pack55.png
adb shell am start -n $M --ei set_viz 70 --ez full_viz true; sleep 4; adb exec-out screencap -p > shots/api${API}_viz70.png
adb shell input keyevent 4; sleep 2
adb shell am start -n $M --ei apply_pack 52 --es open_tab 2; sleep 12; adb exec-out screencap -p > shots/api${API}_podcast.png
adb shell am start -n $M --es open_tab 4; sleep 3; adb exec-out screencap -p > shots/api${API}_more.png
# 0.9.8: the opening animation (warm start) and the new edge effects
adb shell settings put global animator_duration_scale 1; sleep 1
adb shell am start -n $M --ei preview_splash 6 --ei splash_slow 10; for k in 0 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15 16 17 18 19; do adb exec-out screencap -p > shots/api${API}_wake_$k.png; done
sleep 3
for e in 57 65; do adb shell am start -n $M --ei try_edge $e --es open_tab 0; sleep 2.5; adb exec-out screencap -p > shots/api${API}_edge_$e.png; done
# 0.9.10: one Giao Diện for everything
adb shell am start -n $M --es open_picker look; sleep 4; adb exec-out screencap -p > shots/api${API}_picker_look.png
adb shell input keyevent 4; sleep 2
for L in x_holynight x_tree x_aussie t_mai t_lion t_fireworks oneui nowbar boombox tinted; do adb shell am start -n $M --es apply_look lk:$L --es open_tab 0; sleep 3; adb exec-out screencap -p > shots/api${API}_look_$L.png; done
adb shell am start -n $M --es open_tab 4; sleep 3; adb exec-out screencap -p > shots/api${API}_more_look.png
for k in 1 2 3 4 5 6; do adb shell input swipe 500 1000 500 300 300; sleep 1.5; adb exec-out screencap -p > shots/api${API}_more_scroll_$k.png; done
adb shell am start -n $M --es open_tab 3; sleep 3; for k in 1 2 3; do adb shell input swipe 500 1000 500 300 300; sleep 1.5; adb exec-out screencap -p > shots/api${API}_eq_scroll_$k.png; done
# Z Fold cover screen: compact layout, the 12 new edges, the editor
adb shell am start -n $M --ez force_cover true --es open_tab 0; sleep 3; adb exec-out screencap -p > shots/api${API}_cover_compact.png
for e in 66 67 68 69 70 71 72 73 74 75 76 77; do adb shell am start -n $M --ez force_cover true --ei cover_edge $e; sleep 2.5; adb exec-out screencap -p > shots/api${API}_cover_edge_$e.png; done
adb shell am start -n $M --ez cover_editor true; sleep 3; adb exec-out screencap -p > shots/api${API}_cover_editor.png
adb shell input swipe 500 1000 500 300 300; sleep 1.5; adb exec-out screencap -p > shots/api${API}_cover_editor_2.png
adb shell input keyevent 4; sleep 2
adb shell dumpsys battery unplug; adb shell am start -n $M --ez force_cover false --ez force_tabletop true; sleep 7; adb exec-out screencap -p > shots/api${API}_tabletop.png; adb shell dumpsys battery reset
adb shell am start -n $M --ez force_tabletop false --ez force_standby true; sleep 3; adb exec-out screencap -p > shots/api${API}_standby.png
adb shell am start -n $M --ez force_standby false --ez sound_path true; sleep 3; adb exec-out screencap -p > shots/api${API}_sound_path.png
adb shell input keyevent 4; sleep 2
# 0.9.11: new edges, clock faces, Đêm Thánh Bê-lem, Giờ Tiếng Việt, the lock screen card
for e in 78 81 86 90 92 95; do adb shell am start -n $M --ei try_edge $e --es open_tab 0; sleep 2.5; adb exec-out screencap -p > shots/api${API}_edge_$e.png; done
adb shell am start -n $M --es apply_look lk:x_nativity --es open_tab 0; sleep 3; adb exec-out screencap -p > shots/api${API}_look_x_nativity.png
for F in b:0 b:3 b2:1 b2:5 b2:11 b2:13 b3:1 b3:9 d:2 d:3; do adb shell am start -n $M --es standby_face $F --ez force_standby true; sleep 5; adb exec-out screencap -p > shots/api${API}_face_${F/:/_}.png; done
adb shell am start -n $M --ez force_standby false --es standby_face classic; sleep 2
adb shell am start -n $M --es radio_filter VNHOURS; sleep 3; adb exec-out screencap -p > shots/api${API}_vnhours.png; adb shell input swipe 500 900 500 300 300; sleep 1.5; adb exec-out screencap -p > shots/api${API}_vnhours_2.png
adb shell "am start -n $M --es play_station 'Cherry Radio (Melbourne)'"; sleep 15; adb shell cmd statusbar expand-notifications; sleep 3; adb exec-out screencap -p > shots/api${API}_notif_radio.png
adb shell cmd statusbar collapse; sleep 1
adb shell "am start -n $M --es play_station 'SBS Radio 1'"; sleep 15; adb shell cmd statusbar expand-notifications; sleep 3; adb exec-out screencap -p > shots/api${API}_notif_radio2.png
adb shell cmd statusbar collapse; adb shell input keyevent 85; sleep 1
adb shell am start -n $M --es apply_look lk:default --es open_tab 0; sleep 2
if [ "$API" = "fold" ]; then
  adb emu fold; sleep 5; adb exec-out screencap -p > shots/api${API}_folded.png
  adb emu unfold; sleep 5; adb exec-out screencap -p > shots/api${API}_unfolded.png
  adb shell settings put system user_rotation 1; sleep 4; adb exec-out screencap -p > shots/api${API}_unfolded_land.png
  adb shell settings put system user_rotation 0; sleep 3
fi
# ---------- 0.9.12 ----------
# new opening animations (slowed down so each step can be seen)
for st in 7 8 9 10 11 12 13 14; do adb shell am start -n $M --ei preview_splash $st --ei splash_slow 6; sleep 1.2; adb exec-out screencap -p > shots/api${API}_splash12_${st}_a.png; sleep 2.2; adb exec-out screencap -p > shots/api${API}_splash12_${st}_b.png; sleep 6; done
# clock face picker: must have a solid background and the Done bar (normal and cover screen)
adb shell am start -n $M --es open_tab 4 --ez face_picker true; sleep 3; adb exec-out screencap -p > shots/api${API}_facepicker.png
adb shell input swipe 500 1400 500 500 300; sleep 1.5; adb exec-out screencap -p > shots/api${API}_facepicker_2.png
adb shell input keyevent 4; sleep 1
adb shell am start -n $M --ez force_cover true --es open_tab 4 --ez face_picker true; sleep 3; adb exec-out screencap -p > shots/api${API}_facepicker_cover.png
adb shell input keyevent 4; adb shell am start -n $M --ez force_cover false; sleep 2
# Settings › More: the Font and Record Button sections must be gone
adb shell am start -n $M --es open_tab 4; sleep 3; for k in 1 2 3 4 5 6 7 8; do adb shell input swipe 500 1300 500 300 300; sleep 1.2; adb exec-out screencap -p > shots/api${API}_more12_$k.png; done
# the real playback test (3 minutes each for song, radio, podcast; screen off/on)
bash tools/playtest.sh $API
# Galaxy Z Fold8 sizes: inner screen upright (3:4), inner screen sideways (4:3), cover screen (10:16)
adb shell "am start -n $M --es test_play_url 'http://127.0.0.1:8765/test.wav' --es test_kind track --es open_tab 0"; sleep 4
# same shapes as the Fold8 screens, sized so every emulator can show them (inner 3:4 upright 704×939 dp, inner 4:3, cover 10:16 ≈ 412 dp wide)
for sz in 1386x1848 1848x1386 1152x1820; do
  case $sz in 1152x1820) adb shell wm density 448 ;; *) adb shell wm density 315 ;; esac
  adb shell wm size $sz; sleep 5
  [ $sz = 1152x1820 ] && adb shell am start -n $M --ez force_cover true --es open_tab 0 || adb shell am start -n $M --ez force_cover false --es open_tab 0
  sleep 4; adb exec-out screencap -p > shots/api${API}_fold8_${sz}_library.png
  adb shell am start -n $M --es open_tab 1; sleep 3; adb exec-out screencap -p > shots/api${API}_fold8_${sz}_radio.png
  adb shell am start -n $M --es open_tab 4; sleep 3; adb exec-out screencap -p > shots/api${API}_fold8_${sz}_more.png
  adb shell settings put system font_scale 1.3; sleep 3; adb exec-out screencap -p > shots/api${API}_fold8_${sz}_bigtext.png; adb shell settings put system font_scale 1.0
done
adb shell wm size reset; adb shell wm density reset; adb shell am start -n $M --ez force_cover false; sleep 3
# ---------- 0.9.13 ----------
adb shell "am start -n $M --es test_play_url 'http://127.0.0.1:8765/test.wav' --es test_kind track"; sleep 5
D=$(adb shell wm size | tr -d '\r' | awk -F'[ x]' '/Physical/{print $3" "$4}'); W=${D% *}; H=${D#* }
DEN=$(adb shell wm density | tr -d '\r' | awk '/Physical/{print $3}'); [ -z "$DEN" ] && DEN=420
dp() { echo $(( $1 * DEN / 160 )); }
# Now Playing kiểu B + labelled bottom row; every knob effect
for fx in 0 1 2 3 4 5 6 7 8 9 10 11; do adb shell am start -n $M --ei knob_fx $fx --ez open_now true; sleep 2.5; adb exec-out screencap -p > shots/api${API}_knob_$fx.png; done
adb shell am start -n $M --ei knob_fx 0 --ez open_now true; sleep 2
adb shell am start -n $M --ez force_cover true --ez open_now true; sleep 3; adb exec-out screencap -p > shots/api${API}_now13_cover.png
adb shell am start -n $M --ez force_cover false; sleep 2; adb shell input keyevent 4; sleep 1
# the Now Bar in the app on each tab, the new lists
for tb in 0 1 2; do adb shell am start -n $M --es open_tab $tb; sleep 3; adb exec-out screencap -p > shots/api${API}_tab13_$tb.png
  adb shell input swipe $((W/2)) $((H*2/3)) $((W/2)) $((H/3)) 400; sleep 1.5; adb exec-out screencap -p > shots/api${API}_tab13_${tb}_scrolled.png; done
adb shell am start -n $M --es open_tab 0 --es row_size compact; sleep 2; adb exec-out screencap -p > shots/api${API}_tab13_0_compact.png
adb shell am start -n $M --es row_size medium; sleep 1
adb shell am start -n $M --es open_tab 0 --ez force_cover true; sleep 3; adb exec-out screencap -p > shots/api${API}_tab13_0_cover.png
adb shell am start -n $M --ez force_cover false; sleep 2
# swipe a row to the right (= ♥) on Radio
adb shell am start -n $M --es open_tab 1; sleep 3
adb shell input swipe $((W/6)) $((H*56/100)) $((W*5/6)) $((H*56/100)) 350; sleep 1.5; adb exec-out screencap -p > shots/api${API}_swipe_row.png
# hold the Radio tab and drag it one place to the right (API 30+: motion events)
NY=$(( H - $(dp 64) )); X1=$(( W * 3 / 10 )); X2=$(( W * 5 / 10 ))
if [ "$API" != "24" ] && [ "$API" != "29" ]; then
  adb shell input motionevent DOWN $X1 $NY; sleep 1.0
  for k in 1 2 3 4 5 6; do adb shell input motionevent MOVE $(( X1 + (X2 - X1) * k / 6 )) $NY; sleep 0.08; done
  adb shell input motionevent UP $X2 $NY; sleep 1.5
  adb exec-out screencap -p > shots/api${API}_nav_dragged.png
  adb shell am start -n $M --es open_tab 4; sleep 2
fi
# the lock screen: small bar, then the big card
adb shell am start -n $M --ez open_lock false; sleep 4; adb exec-out screencap -p > shots/api${API}_lock13_bar.png
adb shell input keyevent 4; sleep 1
adb shell am start -n $M --ez open_lock true; sleep 4; adb exec-out screencap -p > shots/api${API}_lock13_big.png
adb shell input keyevent 4; sleep 1
# Settings: the knob picker and the list settings
adb shell am start -n $M --es open_tab 4; sleep 3; for k in 1 2 3 4 5 6; do adb shell input swipe $((W/2)) $((H*3/4)) $((W/2)) $((H/4)) 300; sleep 1.2; adb exec-out screencap -p > shots/api${API}_more13_$k.png; done
adb shell input keyevent 85; sleep 1
pkill -f 'http.server 8765' || true
# phones with two screens print a warning line before the picture: cut it off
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
