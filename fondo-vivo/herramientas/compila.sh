#!/bin/bash
# Arma todo en salida/: el APK del fondo vivo y los videos para la pantalla de bloqueo.
#   herramientas/compila.sh apk | videos | todo
# Necesita (Ubuntu): apt install openjdk-21-jdk-headless ffmpeg aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
set -euo pipefail
cd "$(dirname "$0")/.."
T=${TRABAJO:-/tmp/fondo-vivo}; mkdir -p "$T/pc" "$T/droide" "$T/res/drawable-nodpi" salida
SRC=app/java/com/pixelsociety/fondovivo
MOTOR=$(printf "$SRC/%s.java " Lienzo Paleta Sprites Aspecto Muneco Escenario Mundo Vida Azotea Montana Volumen Persona Clientela Cafeteria)
javac -nowarn -Xlint:-options --release 8 -d "$T/pc" $MOTOR herramientas/Exporta.java
saca() { java -cp "$T/pc" com.pixelsociety.fondovivo.Exporta "$@"; }

apk() {
  # Clases del sistema Android (16) solo para compilar; vienen de Maven Central
  local A=$T/android-all.jar V=16-robolectric-13921718-2
  [ -f "$A" ] || curl -fsS -o "$A" "https://repo1.maven.org/maven2/org/robolectric/android-all/$V/android-all-$V.jar"
  saca foto montana 18.8 1.8 30 4 "$T/escena.png" 1
  ffmpeg -v error -y -i "$T/escena.png" -vf "crop=432:432:368:2332" -frames:v 1 "$T/res/drawable-nodpi/icono_escena.png"
  ffmpeg -v error -y -i "$T/escena.png" -vf "crop=1440:1440:0:1400,scale=360:360:flags=neighbor" -frames:v 1 "$T/res/drawable-nodpi/miniatura.png"
  rm -rf "$T/droide"; mkdir -p "$T/droide"
  aapt package --auto-add-overlay -f -J "$T" -M app/AndroidManifest.xml -S app/res -S "$T/res" -I /usr/lib/android-sdk/platforms/android-23/android.jar
  javac -nowarn -Xlint:-options --release 8 -cp "$A" -d "$T/droide" $SRC/*.java "$T/R.java"
  dalvik-exchange --dex --min-sdk-version=26 --output="$T/classes.dex" "$T/droide"
  aapt package --auto-add-overlay -f -0 arsc -M app/AndroidManifest.xml -S app/res -S "$T/res" -I /usr/lib/android-sdk/platforms/android-23/android.jar -F "$T/crudo.apk"
  (cd "$T" && aapt add crudo.apk classes.dex >/dev/null)
  zipalign -f 4 "$T/crudo.apk" "$T/alineado.apk"
  # Llave local; no se sube al repo. Con otra llave hay que desinstalar antes de actualizar.
  local L=${LLAVE:-$T/llave.p12}
  [ -f "$L" ] || keytool -genkeypair -keystore "$L" -storetype PKCS12 -storepass pixel-local -alias fondo \
      -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Pixel Vivo" 2>/dev/null
  apksigner sign --ks "$L" --ks-pass pass:pixel-local --out salida/pixel-vivo.apk "$T/alineado.apk"
  rm -f salida/*.idsig
}

video() { # nombre escenario hora actividades [horas que pasan]
  # 14 s: la guia de Samsung pide menos de 15 s y menos de 100 MB
  local w=240 h=520; [ "$2" = montana ] && w=360 h=780
  saca video "$2" "$3" 14 30 "$4" ${5:-} | ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s ${w}x$h -r 30 -i - \
    -vf "scale=1440:3120:flags=neighbor:out_color_matrix=bt709:out_range=tv,format=yuv420p" \
    -c:v libx264 -profile:v high -level 5.1 -preset medium -crf 19 -maxrate 50M -bufsize 50M \
    -color_primaries bt709 -color_trc bt709 -colorspace bt709 -color_range tv -movflags +faststart "salida/$1.mp4"
}
videos() {
  local p=()
  video montana-dia montana 13 11 & p+=($!); video montana-atardecer montana 18.8 6 & p+=($!)
  video montana-noche montana 22 7,3 & p+=($!); video montana-amanecer montana 6.8 2,1 & p+=($!)
  video azotea-dia azotea 13 10 & p+=($!); video azotea-atardecer azotea 19.1 6 & p+=($!)
  video azotea-noche azotea 23 5,1 & p+=($!); video azotea-amanecer azotea 6.6 2,3 & p+=($!)
  for i in "${p[@]}"; do wait "$i"; done
}

case "${1:-todo}" in apk) apk;; videos) videos;; todo) apk; videos;; *) echo "uso: $0 apk|videos|todo"; exit 1;; esac
ls -l salida
