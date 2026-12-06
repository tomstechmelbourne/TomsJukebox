#!/bin/bash
# Fold only: find what stops the emulator after the Fold8 resize.
V=$1
set -x
APK=$(ls app/build/outputs/apk/release/*.apk | head -1); [ "$V" = old0912 ] && APK=tools/old0912.apk; M=com.tomstechsolutions.jukebox/.ui.MainActivity
mkdir -p shots
adb wait-for-device
for i in $(seq 1 60); do [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = "1" ] && break; sleep 5; done
sleep 40
# control: the same resize with only the home screen showing (no Tom's Jukebox)
adb shell input keyevent 3; sleep 3
adb shell wm density 315; sleep 3; adb shell wm size 1386x1848; sleep 10
adb exec-out screencap -p > shots/c_home_resized.png; echo "CONTROL alive: $(adb shell echo yes)"
adb shell wm size reset; adb shell wm density reset; sleep 8
adb install -r -g "$APK" | tail -1
adb shell pm grant com.tomstechsolutions.jukebox android.permission.POST_NOTIFICATIONS 2>/dev/null
adb logcat -c
( adb logcat -v time > shots/live_logcat.txt 2>&1 & )
( while true; do echo "== $(date +%T)"; free -m | sed -n 2p; ps -o rss=,comm= -C qemu-system-x86_64 2>/dev/null; sleep 3; done > shots/host_mem.txt 2>&1 & )
python3 -c "
import wave,struct,math
w=wave.open('test.wav','wb'); w.setnchannels(2); w.setsampwidth(2); w.setframerate(22050)
w.writeframes(b''.join(struct.pack('<hh',int(8000*math.sin(i/9)),int(8000*math.sin(i/9))) for i in range(22050*240)))"
( exec python3 -m http.server 8765 > /dev/null 2>&1 & ); adb reverse tcp:8765 tcp:8765
adb shell am start -n $M; sleep 12
adb shell "am start -n $M --es test_play_url 'http://127.0.0.1:8765/test.wav' --es test_kind track"; sleep 8
case $V in
  pill_simple) adb shell am start -n $M --ei knob_fx 4 --es player_style pill ;;
  nowbar_simple) adb shell am start -n $M --ei knob_fx 4 --es player_style nowbar ;;
  pill_glow) adb shell am start -n $M --ei knob_fx 0 --es player_style pill ;;
  paused) adb shell input keyevent 85 ;;
esac
sleep 5
adb exec-out screencap -p > shots/f0_start.png
step() { echo "### STEP $1 $(date +%T)"; adb shell dumpsys meminfo com.tomstechsolutions.jukebox | grep -E "TOTAL|Graphics|GL" | head -4; adb exec-out screencap -p > shots/f_$1.png; }
adb shell wm density 315; sleep 3; step density
adb shell wm size 1386x1848; sleep 6; step size
adb shell am start -n $M --ez force_cover false; sleep 6; step cover_off
adb shell am start -n $M --es open_tab 0; sleep 6; step tab0
adb shell am start -n $M --es open_tab 1; sleep 6; step tab1
adb shell am start -n $M --es open_tab 2; sleep 6; step tab2
adb shell am start -n $M --ez open_now true; sleep 6; step now
adb shell input keyevent 85; sleep 4; step paused
adb shell am start -n $M --es open_tab 0; sleep 6; step tab0_paused
adb shell wm size 1848x1386; sleep 6; step land
adb shell wm size reset; adb shell wm density reset; sleep 6; step reset
pkill -f 'http.server 8765' || true; sleep 2; pkill -f "logcat -v time" || true; pkill -f "free -m" || true
echo DONE
