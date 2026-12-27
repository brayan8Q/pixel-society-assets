#!/bin/bash
# manda.sh ARCHIVO NOMBRE i [tam] : imprime el trozo i del archivo en base64, para revisar una miniatura fuera de la máquina
# (la consola remota corta las salidas largas: se pide trozo por trozo)
f=$1; n=$2; i=$3; t=${4:-17500}
b=$(base64 -w0 "$f"); L=${#b}; N=$(( (L + t - 1) / t ))
echo "TROZO $n $i $N"; echo -n "${b:$(( (i-1)*t )):$t}"
