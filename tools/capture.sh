#!/bin/sh
# Captures raw store screenshots from the emulator into store/raw (debug build, fresh install).
ADB=/c/Users/erhan/AppData/Local/Android/Sdk/platform-tools/adb
OUT="$(dirname "$0")/../store/raw"
mkdir -p "$OUT"
shot() { $ADB exec-out screencap -p > "$OUT/$1.png"; }
tap() { $ADB shell input tap $1 $2; }
hud() { tap 1400 250; sleep 1.5; }
back() { $ADB shell input keyevent 4; sleep 2.5; }

$ADB shell am start -n com.maximasoft.luminareef/.MainActivity >/dev/null
sleep 22
tap 1110 797; sleep 2            # claim daily pearls
# settings: Day + Sun rays
hud; tap 1750 890; sleep 3; tap 404 597; sleep 1; tap 1012 729; sleep 1; back
sleep 9; shot 1_home
hud; sleep 1; shot 2_hud
# decorate
tap 470 890; sleep 4; tap 320 207; sleep 2; shot 3_edit; tap 1921 120; sleep 3
# sounds
hud; tap 652 890; sleep 3; tap 340 480; sleep 1; tap 730 480; sleep 2; shot 4_sounds; tap 2007 155; sleep 2
# focus
hud; tap 834 890; sleep 3; tap 1206 757; sleep 6; shot 5_focus; back
# breathe (calm), start
hud; tap 1016 890; sleep 3; tap 248 462; sleep 1; tap 203 893; sleep 6; shot 6_breathe; back
# night + rain
hud; tap 1750 890; sleep 3; tap 790 597; sleep 1; tap 421 729; sleep 1; back
sleep 12; shot 7_night_rain
# night + snow
hud; tap 1750 890; sleep 3; tap 799 729; sleep 1; back
sleep 12; shot 8_night_snow
# sunset + sun rays back
hud; tap 1750 890; sleep 3; tap 590 597; sleep 1; tap 1012 729; sleep 1; back
sleep 10; shot 9_sunset
echo done
