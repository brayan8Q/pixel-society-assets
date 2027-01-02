#!/bin/bash
# Compila la escena y arma el video (un dia completo en 86 s, en ciclo) y la imagen con cuatro horas.
set -e
cd "$(dirname "$0")"
unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
tmp=$(mktemp -d)
trap 'rm -rf "$tmp"' EXIT
motor=../fondo-vivo/app/java/com/pixelsociety/fondovivo
javac -nowarn -d "$tmp" $motor/{Lienzo,Paleta,Sprites,Aspecto,Muneco,Escenario,Mundo,Vida,Volumen,Persona}.java Cafeteria.java Mockup.java
x="java -cp $tmp com.pixelsociety.fondovivo.Mockup"
$x revisa
$x foto 22 3 $tmp/1.png 30.5 3 $tmp/2.png 42.5 3 $tmp/3.png 63.9 3 $tmp/4.png
python3 -I celulares.py cafeteria-viva-mockup.png $tmp/{1,2,3,4}.png
partes=4; cuantos=$((86 * 30 / partes)); pids=()
for p in $(seq 0 $((partes - 1))); do
  ($x video 30 $((p * cuantos)) $cuantos | ffmpeg -v error -y -f rawvideo -pix_fmt rgb24 -s 480x1040 -r 30 -i - \
    -vf "scale=1440:3120:flags=neighbor:out_color_matrix=bt709:out_range=tv,format=yuv420p" \
    -c:v libx264 -profile:v high -level 5.1 -preset fast -crf 21 -threads 1 \
    -colorspace bt709 -color_primaries bt709 -color_trc bt709 -color_range tv "$tmp/$p.mp4") &
  pids+=($!)
  echo "file '$tmp/$p.mp4'" >> "$tmp/lista"
done
for p in "${pids[@]}"; do wait "$p"; done
ffmpeg -v error -y -f concat -safe 0 -i "$tmp/lista" -c copy -movflags +faststart cafeteria-viva-mockup.mp4
ls -l cafeteria-viva-mockup.*
