#!/bin/bash
# usage: ui_run.sh NAME LANG TABLET  (runs inside a booted emulator)
set -e
NAME=$1; LANG_=$2; TAB=$3
mkdir -p shots
adb install -r out/ci.apk
P=com.temzit.calculator
shot() { adb shell am force-stop $P; adb shell am start -W -n $P/.MainActivity --es lang $LANG_ "${@:2}" >/dev/null; sleep 3
  adb exec-out screencap -p > shots/$NAME-$1.png
  adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb pull /sdcard/u.xml shots/$NAME-$1.xml >/dev/null
  W=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1 | cut -dx -f1)
  python3 tools/ui_check.py shots/$NAME-$1.xml $LANG_ $W; }
shot basic
shot sci --es mode sci
shot conv --es mode conv
for c in 0 4 6 9 11 ; do shot cat-$c --es mode conv --es cat "$c" || true; done
if [ "$TAB" = "true" ]; then
  adb shell settings put system accelerometer_rotation 0
  adb shell settings put system user_rotation 1
  sleep 2
  shot land-basic
  shot land-conv --es mode conv
else
  # phones must stay portrait even if rotation is requested
  adb shell settings put system accelerometer_rotation 0
  adb shell settings put system user_rotation 1
  sleep 2
  adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 2
  adb shell dumpsys window | grep -q 'mCurrentRotation=ROTATION_0\|mCurrentRotation=0' && echo "phone stayed portrait" || { adb shell dumpsys window | grep -i rotation | head; exit 1; }
fi
