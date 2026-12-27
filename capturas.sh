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

# El widget puesto de verdad en la pantalla de inicio, ida y vuelta a la tabla
set +e
adb shell settings put system font_scale 1.0
toca() { # toca lo primero que tenga ese texto o descripcion
  for intento in 1 2 3 4 5; do
    adb shell uiautomator dump /sdcard/v.xml >/dev/null 2>&1
    adb exec-out cat /sdcard/v.xml > v.xml
    xy=$(python3 -c "
import re,sys
for n in re.findall(r'<node [^>]*>', open('v.xml', encoding='utf-8').read()):
    if re.search(r'(text|content-desc)=\"[^\"]*(' + sys.argv[1] + ')', n, re.I):
        a = list(map(int, re.search(r'bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]', n).groups()))
        print((a[0] + a[2]) // 2, (a[1] + a[3]) // 2); break
" "$1")
    if [ -n "$xy" ]; then echo "Toco $1 en $xy"; adb shell input tap $xy; return 0; fi
    sleep 3
  done
  echo "No encuentro $1"; grep -oE '(text|content-desc)="[^"]+"' v.xml | head -40
}
adb shell am force-stop es.cabanillas.widget
adb shell am start -W -n es.cabanillas.widget/.Inicio
sleep 6
toca 'Añadir widget'; sleep 5
toca 'Add to home|Add automatically|Añadir a'; sleep 4
adb shell input keyevent HOME; sleep 6
adb exec-out screencap -p > capturas/puesto.png
toca 'pts'; sleep 6
adb exec-out screencap -p > capturas/tabla.png
toca 'Volver'; sleep 4
adb exec-out screencap -p > capturas/vuelta.png
toca 'pts'; sleep 6
echo "Inicio antes: $(adb shell pidof com.google.android.apps.nexuslauncher)"
adb shell cmd uimode night yes; sleep 8
echo "Inicio despues: $(adb shell pidof com.google.android.apps.nexuslauncher)"
grep -q x v.xml; adb shell uiautomator dump /sdcard/v.xml >/dev/null 2>&1
adb exec-out cat /sdcard/v.xml | grep -q 'Volver' || { echo "Paso de pagina"; adb shell input swipe 900 1200 150 1200 200; sleep 3; }
adb exec-out screencap -p > capturas/tabla-oscura.png
echo "Fallos: $(adb logcat -d -b crash | grep -c FATAL)"
adb logcat -d -b crash | tail -30
adb logcat -d | grep -E 'Cabanillas|AndroidRuntime' | tail -40 || true
