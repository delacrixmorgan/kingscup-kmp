#!/bin/bash
# Captures one screen of the app from a throwaway emulator, with a made-up game. It never touches a phone.
#   capture.sh start [avd]               needs an emulator image without Google Play, on Android 12
#   capture.sh <scene> <Dark|Light> <name> [language]    writes screens/<name>.png. The scenes are in seed.py
#   capture.sh tablet                   makes the running emulator a tablet on its side, use POS=33 and names like tablet/king
#   capture.sh square|wide|outer        makes it a foldable: the two open screens, 1:1 and 4:3, and the closed 10:16 one. POS as in shape()
#   capture.sh all nl de ...           everything the panorama needs, per language, into screens/<language>/
#   capture.sh again waterfall nl de     one card with a moving emoji once more
#   capture.sh stop
# POS=26 (default) opens a card facing the bottom of the phone. DECK=own plays with the sample deck "Friday Night".
# For decks.png and edit.png, tap there by hand and use: capture.sh now - <name>
cd "$(dirname "$0")" || exit 1
PKG=com.delacrixmorgan.kingscup; PORT=${PORT:-5600}; SDK=${ANDROID_HOME:-$HOME/Library/Android/sdk}; DATA=/data/data/$PKG/files
a() { "$SDK/platform-tools/adb" -s "emulator-$PORT" "$@"; }
shoot() { a exec-out screencap -p > "screens/$1.png"; echo "screens/$1.png"; }
# scene, theme, name, language
scene() {
  tmp=$(mktemp -d); POS=${POS:-26} python3 seed.py "$tmp" "$1" "$2" || exit 1
  echo "<?xml version='1.0' encoding='UTF-8' standalone='yes' ?><locales application_locales=\"${4:-en}\" />" > "$tmp/androidx.appcompat.app.AppCompatDelegate.application_locales_record_file"
  a shell am force-stop $PKG; a push "$tmp/." $DATA/ >/dev/null 2>&1
  a shell "u=\$(stat -c %u /data/data/$PKG); chown \$u:\$u $DATA/*; restorecon -R $DATA 2>/dev/null; am start -W -n $PKG/.MainActivity >/dev/null"
  sleep "${WAIT:-3}"; shoot "$3"; rm -r "$tmp"
}
# What the emulator is now: its folder in screens/<language>/, the position that opens a card facing the bottom, the width, and where the decks button is.
shape() {
  case "$(a shell wm size | tail -1 | tr -d '\r')" in
    *1800x2880) echo "tablet 33 2880 1748 934" ;;
    *2106x2106) echo "square 30 2106 1275 1091" ;;
    *2016x2688) echo "wide 33 2688 1634 1044" ;;
    *1260x2016) echo "outer 32 1260 839 1044" ;;
    *) echo ". 26 1620 1160 1822" ;;
  esac
}
# A card whose emoji moves: several captures, and the fullest one stays. scene, folder, language
best() {
  f="screens/$2/$1.png"; n="screens/$2/.next"; scene "$1" Dark "$2/$1" "$3"
  for i in 1 2 3 4 5; do a exec-out screencap -p > "$n"; if [ "$(stat -f %z "$n")" -gt "$(stat -f %z "$f")" ]; then mv "$n" "$f"; fi; sleep .3; done; rm -f "$n"
}
# Everything the pictures need in one language, on the emulator as it is now. English goes in screens/ itself.
language() {
  read -r kind pos wide x y < <(shape); [ "$1" = en ] && dir=$kind || dir=$1/$kind
  case $1 in he|fa) x=$((wide - x)) ;; esac
  case $kind in
    square) moving="king"; still=""; own="mid2:table_mid" ;;
    wide) moving="waterfall"; still="thumb chicks"; own="decks" ;;
    outer) moving=""; still="never"; own="" ;;
    *) moving="king waterfall"; still="thumb chicks never"; own="custom:dance mid2:table_mid decks" ;;
  esac
  mkdir -p "screens/$dir"; export POS=$pos DECK=classic DECKS; DECKS=$(node -p "JSON.stringify(require('./copy/$1.js').decks || undefined) || ''")
  for s in $moving; do best "$s" "$dir" "$1"; done
  for s in $still; do scene "$s" Dark "$dir/$s" "$1"; done
  export DECK=own
  for s in $own; do
    if [ "$s" = decks ]; then scene new Dark "$dir/decks" "$1"; a shell input tap "$x" "$y"; sleep 1.5; shoot "$dir/decks"
    else scene "${s%:*}" Dark "$dir/${s#*:}" "$1"; fi
  done
}
case "$1" in
  start)
    ("$SDK/emulator/emulator" -avd "${2:-Api31_Repro}" -port "$PORT" -read-only -no-snapshot -no-window -no-audio -no-boot-anim >/dev/null 2>&1 &)
    a wait-for-device; until [ "$(a shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 1; done
    a root >/dev/null; sleep 3; a wait-for-device
    a shell "wm size 1620x3510; wm density 630
      cmd overlay fabricate --target android --name corners android:dimen/rounded_corner_radius 0x05 0x0000B400
      cmd overlay enable --user 0 com.android.shell:corners; cmd overlay enable --user 0 com.android.internal.display.cutout.emulation.hole"
    a install -r ../../../../composeApp/build/outputs/apk/benchmark/composeApp-benchmark.apk
    a shell am start -W -n $PKG/.MainActivity >/dev/null; sleep 5 ;;
  square|wide|outer) # the sizes Play asks for (wide is turned, because Android takes at most twice the width it has), without a camera in the picture. As for tablets, the corners are drawn by kit.js
    case "$1" in square) size=2106x2106 density=420 side=0 ;; wide) size=2016x2688 density=480 side=1 ;; outer) size=1260x2016 density=480 side=0 ;;
    esac
    a shell "wm size $size; wm density $density; settings put system accelerometer_rotation 0; settings put system user_rotation $side
      cmd overlay disable --user 0 com.android.internal.display.cutout.emulation.hole
      cmd overlay fabricate --target android --name corners android:dimen/rounded_corner_radius 0x05 0x00005000; cmd overlay enable --user 0 com.android.shell:corners"; sleep 2 ;;
  tablet)
    a shell "wm size 1800x2880; wm density 360; settings put system accelerometer_rotation 0; settings put system user_rotation 1
      cmd overlay disable --user 0 com.android.internal.display.cutout.emulation.hole
      cmd overlay fabricate --target android --name corners android:dimen/rounded_corner_radius 0x05 0x00004000; cmd overlay enable --user 0 com.android.shell:corners"; sleep 2 ;;
  stop) a emu kill ;;
  now) shoot "$3" ;;
  all) shift; for l in "$@"; do language "$l"; done ;;
  again) # one moving card once more: capture.sh again waterfall it ru
    c=$2; shift 2; export DECK=classic; read -r kind pos _ < <(shape); for l in "$@"; do [ "$l" = en ] && d=$kind || d=$l/$kind; POS=$pos best "$c" "$d" "$l"; done ;;
  *) scene "$@" ;;
esac
