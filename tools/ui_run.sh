#!/bin/bash
# usage: ui_run.sh NAME LANG TABLET  (runs inside a booted emulator)
NAME=$1; LANG_=$2; TAB=$3
mkdir -p shots
adb install -r out/ci.apk || exit 1
adb logcat -c
P=com.temzit.calculator
FAIL=0
W() { adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1 | cut -dx -f1; }
# shot LABEL EXPECT [intent extras...]
shot() {
  local label=$1 expect=$2; shift 2
  adb shell am force-stop $P
  adb shell am start -W -n $P/.MainActivity --es lang $LANG_ "$@" >/dev/null
  sleep 3
  adb exec-out screencap -p > shots/$NAME-$label.png
  adb shell uiautomator dump /sdcard/u.xml >/dev/null; adb pull /sdcard/u.xml shots/$NAME-$label.xml >/dev/null
  echo "== $label"; python3 tools/ui_check.py shots/$NAME-$label.xml $LANG_ $(W) $expect || FAIL=1
}
# first run: welcome must show (fresh install), three pages
shot welcome-0 welcome
shot welcome-1 welcome --ei page 1
shot welcome-2 welcome --ei page 2
# plain relaunch still shows welcome (it was never finished)
# finish it, then it must not come back
shot after-skip nowelcome --es welcome skip
shot relaunch nowelcome
shot sci nowelcome --es mode sci
shot hist nowelcome --es mode hist
shot histnote nowelcome --es mode histnote
# history item actions: light tap opens the menu, long press starts multi-select
adb shell am force-stop $P
adb shell am start -W -n $P/.MainActivity --es lang $LANG_ --es mode hist >/dev/null
sleep 3
adb shell uiautomator dump /sdcard/h.xml >/dev/null; adb pull /sdcard/h.xml /tmp/h.xml >/dev/null
read TX TY < <(python3 tools/ui_tap.py /tmp/h.xml 0)
read X2 Y2 < <(python3 tools/ui_tap.py /tmp/h.xml 1)
echo "entry1 $TX $TY entry2 $X2 $Y2"
adb shell input tap $TX $TY; sleep 1
adb exec-out screencap -p > shots/$NAME-hist-menu.png
adb shell uiautomator dump /sdcard/hm.xml >/dev/null; adb pull /sdcard/hm.xml shots/$NAME-hist-menu.xml >/dev/null
echo "== hist-menu"; python3 tools/ui_check.py shots/$NAME-hist-menu.xml $LANG_ $(W) histmenu || FAIL=1
adb shell input keyevent KEYCODE_BACK; sleep 1
adb shell input swipe $TX $TY $TX $TY 800; sleep 1
adb exec-out screencap -p > shots/$NAME-hist-select.png
adb shell uiautomator dump /sdcard/hs.xml >/dev/null; adb pull /sdcard/hs.xml shots/$NAME-hist-select.xml >/dev/null
echo "== hist-select"; python3 tools/ui_check.py shots/$NAME-hist-select.xml $LANG_ $(W) histselect || FAIL=1
adb shell input tap $X2 $Y2; sleep 1
adb exec-out screencap -p > shots/$NAME-hist-select2.png
adb shell uiautomator dump /sdcard/hs2.xml >/dev/null; adb pull /sdcard/hs2.xml shots/$NAME-hist-select2.xml >/dev/null
echo "== hist-select2"; python3 tools/ui_check.py shots/$NAME-hist-select2.xml $LANG_ $(W) histselect2 || FAIL=1
adb shell input keyevent KEYCODE_BACK; sleep 1
# bill splitter: list, detail, report, expense sheet, settings
shot bills bills --es mode bills
shot bill bill --es mode bill
shot bill-report report --es mode report
# the bottom of the bill page: the settlement section and the report action (a tablet shows the whole page at once)
if [ "$TAB" != "true" ]; then
adb shell am force-stop $P
adb shell am start -W -n $P/.MainActivity --es lang $LANG_ --es mode bill >/dev/null
sleep 3
for i in 1 2 3 4; do adb shell input swipe 540 1900 540 600 300; sleep 1; done
adb exec-out screencap -p > shots/$NAME-bill-bottom.png
adb shell uiautomator dump /sdcard/bb.xml >/dev/null; adb pull /sdcard/bb.xml shots/$NAME-bill-bottom.xml >/dev/null
echo "== bill-bottom"; python3 tools/ui_check.py shots/$NAME-bill-bottom.xml $LANG_ $(W) billbottom || FAIL=1
fi
# the bill from his report: participants carry amounts and nothing was added as an expense
shot bill-paid billpaid --es mode billpaid
if [ "$TAB" != "true" ]; then
adb shell am force-stop $P
adb shell am start -W -n $P/.MainActivity --es lang $LANG_ --es mode billpaid >/dev/null
sleep 3
for i in 1 2 3 4 5 6; do adb shell input swipe 540 1900 540 600 300; sleep 1; done
adb exec-out screencap -p > shots/$NAME-bill-paid-bottom.png
adb shell uiautomator dump /sdcard/bp.xml >/dev/null; adb pull /sdcard/bp.xml shots/$NAME-bill-paid-bottom.xml >/dev/null
echo "== bill-paid-bottom"; python3 tools/ui_check.py shots/$NAME-bill-paid-bottom.xml $LANG_ $(W) billpaidbottom || FAIL=1
fi
shot bill-sheet nowelcome --es mode billsheet
shot bill-person person --es mode personsheet
shot settings settings --es mode settings
shot menu menu --es mode menu
shot bill-menu billmenu --es mode billmenu
shot bill-sel2 billsel2 --es mode billsel2
shot archived archived --es mode archived
shot conv nowelcome --es mode conv
for c in 0 1 2 3 4 5 6 7 8 9 10 11 12; do shot cat-$c nowelcome --es mode conv --es cat $c; done
# floating mini calculator: grant the overlay permission through appops (the runtime settings screen cannot be driven here)
adb shell appops set $P SYSTEM_ALERT_WINDOW allow
adb shell am force-stop $P
adb shell am start -W -n $P/.MainActivity --es lang $LANG_ --es float 1 >/dev/null
sleep 2
adb shell input keyevent KEYCODE_HOME
sleep 3
adb exec-out screencap -p > shots/$NAME-float.png
adb shell dumpsys window windows | grep -c CalculatorFloat > shots/$NAME-float-window-count.txt
cat shots/$NAME-float-window-count.txt
if [ "$(cat shots/$NAME-float-window-count.txt)" -lt 1 ]; then echo "FLOAT WINDOW NOT PRESENT"; FAIL=1; fi
adb shell uiautomator dump /sdcard/f.xml >/dev/null; adb pull /sdcard/f.xml shots/$NAME-float.xml >/dev/null
grep -c 'key 7' shots/$NAME-float.xml || echo "(float keys not in uiautomator dump)"
adb shell am startservice -n $P/.FloatingCalcService -a com.temzit.calculator.STOP_FLOAT >/dev/null 2>&1
# dark look, once (the setting persists, so keep this late in the run)
if [ "$NAME" = "phone-ar" ]; then
  shot dark-main nowelcome --es theme dark
  shot dark-bills nowelcome --es theme dark --es mode bills
  shot dark-bill nowelcome --es theme dark --es mode bill
  shot dark-settings nowelcome --es theme dark --es mode settings
fi
if [ "$TAB" = "true" ]; then
  adb shell settings put system accelerometer_rotation 0
  adb shell settings put system user_rotation 1
  sleep 2
  shot land-basic nowelcome
  shot land-conv nowelcome --es mode conv
  shot land-sci nowelcome --es mode sci
  adb shell settings put system user_rotation 0
else
  adb shell settings put system accelerometer_rotation 0
  adb shell settings put system user_rotation 1
  sleep 2
  adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 2
  adb shell dumpsys window | grep -m3 -i 'mCurrentRotation' > shots/$NAME-rotation.txt
  cat shots/$NAME-rotation.txt
  grep -qE 'ROTATION_0|mCurrentRotation=0' shots/$NAME-rotation.txt && echo "phone stayed portrait" || { echo "PHONE ROTATED"; FAIL=1; }
fi
adb logcat -d -s AndroidRuntime:E > shots/$NAME-crashes.txt
if grep -q 'com.temzit.calculator' shots/$NAME-crashes.txt; then echo "CRASH in logcat"; head -20 shots/$NAME-crashes.txt; FAIL=1; fi
exit $FAIL
