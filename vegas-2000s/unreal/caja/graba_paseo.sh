#!/bin/bash
# Graba el paseo (paseo_paris.py) desde el JUEGO y lo convierte a video. Como root en la caja:
#   python3 -m pip install -q --target /root/iff imageio-ffmpeg        (la caja no trae ffmpeg)
#   setsid nohup bash graba_paseo.sh > /root/graba.log 2>&1 &          (870 cuadros de 1920x1080; sale /root/paris_walk.mp4)
# Prueba rápida de luz: los dos últimos números en "30 2" en vez de "29 30" (58 cuadros, menos de un minuto).
S=/project/ue/Blank/Saved/Screenshots/LinuxEditor; rm -f $S/MovieFrame*.png
MAPA=/Game/Vegas/Cuadra3 ALTO=1080 runuser -u ue4 --preserve-environment -- /usr/local/bin/ue_juego.sh "vegas.SlotsSolas 1" 90 29 30
F=$(ls /root/iff/imageio_ffmpeg/binaries/ffmpeg*)
$F -y -loglevel error -framerate 30 -start_number 60 -i $S/MovieFrame%05d.png -c:v libx264 -crf 17 -preset medium -pix_fmt yuv420p -movflags +faststart /root/paris_walk.mp4
echo GRABADO $(ls $S | wc -l) cuadros
