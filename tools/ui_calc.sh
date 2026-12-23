#!/bin/bash
# Device pass for the calculator itself: the edge cases the review fixed.
# usage: ui_calc.sh NAME LANG   (runs inside a booted emulator, app already installed as out/dev.apk)
NAME=${1:-phone-ar}; LANG_=${2:-ar}
export PATH=${ANDROID_HOME:-$HOME/sdk}/platform-tools:$PATH
mkdir -p shots
P=com.temzit.calculator
FAIL=0
# shot LABEL EXPECT_TEXT keys...
shot() {
  local label=$1 want=$2 keys=$3
  adb shell am force-stop $P
  adb shell am start -W -n $P/.MainActivity --es lang $LANG_ --es welcome skip --es theme light --es keys "$keys" >/dev/null
  sleep 2
  adb exec-out screencap -p > shots/$NAME-$label.png
  adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1
  adb pull /sdcard/u.xml shots/$NAME-$label.xml >/dev/null 2>&1
  if [ -n "$want" ] && ! grep -q "$want" shots/$NAME-$label.xml; then
    echo "== $label: MISSING '$want'"; FAIL=1
  else
    echo "== $label: ok"
  fi
}
adb shell settings put global window_animation_scale 0 >/dev/null
adb shell settings put global transition_animation_scale 0 >/dev/null
adb shell settings put global animator_duration_scale 0 >/dev/null
# division by zero, and zero over zero, both name the problem
shot div0 "لا يمكن القسمة على صفر" "5/0="
shot div0b "لا يمكن القسمة على صفر" "0/0="
# out of range results and factorials over the limit say "خطأ", never a blank or a crash
shot overflow "خطأ" "9^999="
shot fact "خطأ" "171!="
# grouping, percent, and a backspace that leaves a usable expression
shot grouped "1,234,567,000" "1234567*1000="
shot percent "220" "200+10%="
shot backspace "5" "5+3B="
# an empty expression is not an error: pressing = does nothing
shot empty "0" "A="
# the expense sheet's exclusion chip must toggle on a tap (it used to swallow its own tap)
adb shell am force-stop $P
adb shell am start -W -n $P/.MainActivity --es lang $LANG_ --es welcome skip --es theme light --es mode billsheet >/dev/null
sleep 2
adb shell uiautomator dump /sdcard/e1.xml >/dev/null 2>&1; adb pull /sdcard/e1.xml /tmp/e1.xml >/dev/null 2>&1
read EX EY < <(python3 tools/ui_tap_text.py /tmp/e1.xml "استثناء")
adb shell input tap $EX $EY; sleep 1
adb shell uiautomator dump /sdcard/e2.xml >/dev/null 2>&1; adb pull /sdcard/e2.xml /tmp/e2.xml >/dev/null 2>&1
read PX PY < <(python3 tools/ui_tap_text.py /tmp/e2.xml "مشمول" 0)
adb shell input tap $PX $PY; sleep 1
adb exec-out screencap -p > shots/$NAME-chip.png
adb shell uiautomator dump /sdcard/e3.xml >/dev/null 2>&1; adb pull /sdcard/e3.xml shots/$NAME-chip.xml >/dev/null 2>&1
if grep -q "مستثنى" shots/$NAME-chip.xml; then echo "== exclude chip: toggled"; else echo "== exclude chip: DID NOT TOGGLE"; FAIL=1; fi
# rotation on a tablet-sized screen keeps the screen the user was on (history here)
adb shell wm size 1600x2560 >/dev/null; adb shell wm density 240 >/dev/null; sleep 2
adb shell settings put system accelerometer_rotation 0 >/dev/null
adb shell settings put system user_rotation 1 >/dev/null
adb shell am force-stop $P
adb shell am start -W -n $P/.MainActivity --es lang $LANG_ --es welcome skip --es theme light --es mode hist >/dev/null
sleep 2
adb shell settings put system user_rotation 0 >/dev/null; sleep 2
adb exec-out screencap -p > shots/$NAME-rotate-history.png
adb shell uiautomator dump /sdcard/r.xml >/dev/null 2>&1; adb pull /sdcard/r.xml shots/$NAME-rotate-history.xml >/dev/null 2>&1
if grep -q "السجل\|History" shots/$NAME-rotate-history.xml; then echo "== rotate: history kept"; else echo "== rotate: SCREEN LOST"; FAIL=1; fi
adb shell settings put system user_rotation 1 >/dev/null
adb shell wm size reset >/dev/null; adb shell wm density reset >/dev/null
adb logcat -d -s AndroidRuntime:E > shots/$NAME-crashes.txt
if grep -q 'com.temzit.calculator' shots/$NAME-crashes.txt; then echo "CRASH in logcat"; head -20 shots/$NAME-crashes.txt; FAIL=1; fi
exit $FAIL
