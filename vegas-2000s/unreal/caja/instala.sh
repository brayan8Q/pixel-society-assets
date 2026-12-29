#!/bin/bash
# Se corre como root en la caja: instala.sh <commit> <carpeta con los paq_*.tar>. Baja del repositorio la cuadra y el módulo de las maquinitas y compila el juego.
R=https://raw.githubusercontent.com/brayan8q/pixel-society-assets/$1/vegas-2000s; U=/project/ue; mkdir -p $U/in/piezas $U/py $U/Blank/Source/Vegas
for f in Blank.Target.cs BlankEditor.Target.cs Vegas/Vegas.Build.cs Vegas/Vegas.cpp Vegas/Tragamonedas.h Vegas/Tragamonedas.cpp; do curl -fsS -o $U/Blank/Source/$f $R/unreal/juego/Source/$f & done
for f in cuadra piezas epic; do curl -fsS -o $U/py/$f.py $R/unreal/$f.py & done
for f in rodillo.glb giro.wav freno.wav premio.wav; do curl -fsS -o $U/in/piezas/$f $R/unreal/juego/recursos/$f & done
curl -fsS -o $U/in/cuadra.json $R/unreal/cuadra/cuadra.json & curl -fsS -o /root/g0 $R/unreal/cuadra/cuadra.glb.parte00 & curl -fsS -o /root/g1 $R/unreal/cuadra/cuadra.glb.parte01 & wait
cat /root/g0 /root/g1 > $U/in/cuadra.glb; for t in $2/paq_*.tar; do tar xf $t -C $U/in/piezas & done; wait
python3 - <<'P'
import json; f='/project/ue/Blank/Blank.uproject'; j=json.load(open(f)); j['Modules']=[{'Name':'Vegas','Type':'Runtime','LoadingPhase':'Default'}]; json.dump(j,open(f,'w'),indent=1)
P
chown -R ue4:ue4 $U/Blank/Source $U/Blank/Blank.uproject $U/in $U/py; ls -la $U/in $U/in/piezas | awk '{print $5,$9}'
