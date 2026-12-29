#!/bin/bash
# Saca una captura del JUEGO por cámara en el nivel de la cuadra: corre el nivel unos segundos y se queda con el último cuadro.
# Como root en la caja:  setsid nohup bash tomas_cuadra.sh > /root/tomas.log 2>&1 &     (unos 25 s por cámara; salen en /project/ue/out/cuadra/)
# OJO: el ue_juego.sh que quedó guardado en /project/ue/ es viejo y abre siempre el nivel de la mesa (ignora MAPA);
#      por eso aquí se saca una copia que abre /Game/Vegas/Cuadra3. Las cámaras son las que imprime cuadra.py (líneas CAM).
sed 's#/Game/Vegas/Mesa -game#/Game/Vegas/Cuadra3 -game#' /usr/local/bin/ue_juego.sh > /usr/local/bin/ue_juego_cuadra.sh; chmod +x /usr/local/bin/ue_juego_cuadra.sh
S=/project/ue/Blank/Saved/Screenshots/LinuxEditor; O=/project/ue/out/cuadra; mkdir -p $O; chown ue4:ue4 $O
toma() { rm -f $S/MovieFrame*.png; MAPA=/Game/Vegas/Cuadra3 runuser -u ue4 --preserve-environment -- /usr/local/bin/ue_juego_cuadra.sh "$2" $3 ${4:-10} 4; f=$(ls $S/MovieFrame*.png 2>/dev/null | tail -1); [ -n "$f" ] && cp "$f" $O/cuadra_$1.png; echo "TOMA $1 $(ls $S/MovieFrame*.png 2>/dev/null | wc -l) cuadros $(date -u +%T)"; }
toma f "BugItGo 2340 -9700 168 18.32 -53.35 0" 83.97 14
toma u "BugItGo 2350 -19000 170 10.58 -70.95 0" 83.97
toma j "BugItGo -900 -9600 210 10.54 -25.25 0" 73.74
toma n "BugItGo -1400 -6000 240 14.46 -31.83 0" 73.74
toma y "BugItGo 600 -15000 900 3.07 -65.91 0" 78.58
echo FIN
