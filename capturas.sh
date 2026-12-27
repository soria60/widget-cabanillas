#!/bin/sh
# Abre la app en el emulador y saca una captura de cada caso
set -e
mkdir -p capturas
adb install -r app/build/outputs/apk/debug/app-debug.apk
foto() {
  adb shell am force-stop es.cabanillas.widget
  adb shell am start -W -n es.cabanillas.widget/.Inicio --ei alto "$2"
  sleep "$3"
  adb exec-out screencap -p > "capturas/$1.png"
}
foto claro 174 15
foto bajo 110 4
adb shell cmd uimode night yes
foto oscuro 174 6
adb shell cmd uimode night no
adb shell settings put system font_scale 1.3
foto letra-grande 174 6
adb logcat -d | grep -E 'Cabanillas|AndroidRuntime' | tail -40 || true
