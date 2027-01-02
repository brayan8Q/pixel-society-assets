#!/bin/bash
# Arma todo en salida/: el APK del fondo vivo y los videos para la pantalla de bloqueo.
#   herramientas/compila.sh apk | videos | todo
# Necesita (Ubuntu): apt install openjdk-21-jdk-headless ffmpeg aapt apksigner zipalign dalvik-exchange android-sdk-platform-23
set -euo pipefail
cd "$(dirname "$0")/.."
T=${TRABAJO:-/tmp/fondo-vivo}; mkdir -p "$T/pc" "$T/droide" "$T/res/drawable-nodpi" salida
SRC=app/java/com/pixelsociety/fondovivo
MOTOR="$SRC/Lienzo.java $SRC/Paleta.java $SRC/Sprites.java $SRC/Escena.java"
javac -nowarn -Xlint:-options --release 8 -d "$T/pc" $MOTOR herramientas/Exporta.java
saca() { java -cp "$T/pc" com.pixelsociety.fondovivo.Exporta "$@"; }

apk() {
  # Clases del sistema Android (16) solo para compilar; vienen de Maven Central
  local A=$T/android-all.jar V=16-robolectric-13921718-2
  [ -f "$A" ] || curl -fsS -o "$A" "https://repo1.maven.org/maven2/org/robolectric/android-all/$V/android-all-$V.jar"
  saca foto 22.5 3.4 4 "$T/escena.png"
  ffmpeg -v error -y -i "$T/escena.png" -vf "crop=432:432:320:1348" -frames:v 1 "$T/res/drawable-nodpi/icono_escena.png"
  ffmpeg -v error -y -i "$T/escena.png" -vf "crop=960:960:0:900,scale=240:240:flags=neighbor" -frames:v 1 "$T/res/drawable-nodpi/miniatura.png"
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
      -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Azotea Pixel" 2>/dev/null
  apksigner sign --ks "$L" --ks-pass pass:pixel-local --out salida/azotea-pixel.apk "$T/alineado.apk"
  rm -f salida/*.idsig
}

video() { # nombre hora
  # 14 s: la guia de Samsung pide menos de 15 s y menos de 100 MB
  saca video "$2" 14 30 | ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s 240x520 -r 30 -i - \
    -vf "scale=1440:3120:flags=neighbor:out_color_matrix=bt709:out_range=tv,format=yuv420p" \
    -c:v libx264 -profile:v high -level 5.1 -preset slow -crf 17 -maxrate 50M -bufsize 50M \
    -color_primaries bt709 -color_trc bt709 -colorspace bt709 -color_range tv -movflags +faststart "salida/azotea-pixel-$1.mp4"
}
videos() {
  local p=()
  video noche 23 & p+=($!); video atardecer 19.1 & p+=($!); video amanecer 6.6 & p+=($!); video dia 13 & p+=($!)
  for i in "${p[@]}"; do wait "$i"; done
}

case "${1:-todo}" in apk) apk;; videos) videos;; todo) apk; videos;; *) echo "uso: $0 apk|videos|todo"; exit 1;; esac
ls -l salida
