#!/bin/bash
# Hornea la luz del piso de una o varias salas: exporta la sala del juego, la hornea en Cycles y la empaca en js/luz/<id>.js.
# Uso: BLENDER="blender -b -P" PY=python3 THREE_DIR=ruta/a/three ./hornea_salas.sh TRABAJO bellagio:2003 caesars:2003 wynn:2006 ...
#   BLENDER: cómo correr un script de Blender (con el módulo bpy de pip: BLENDER=python). PY: un Python con Pillow y numpy.
# Al terminar hay que agregar cada id a LUZ_SALAS en js/casino.js.
R="$(cd "$(dirname "$0")/.." && pwd)"; T="$1"; shift; mkdir -p "$T/luz"
for par in "$@"; do
  id=${par%%:*}; y=${par##*:}; [ "$y" = "$id" ] && y=2003
  node "$R/blender/mesa_hd/exporta_sala.js" "$id" "$T/$id" "$y" > "$T/$id.exp.log" 2>&1
  if [ ! -f "$T/$id.bin" ]; then echo "$id SIN EXPORTAR"; continue; fi
  ${BLENDER:-blender -b -P} "$R/blender/mesa_hd/sala_luz.py" -- --sala "$T/$id" --out "$T/luz" --res 1024 --spp 96 2>&1 | grep -a "focos\|nivel\|horneada\|Error\|Traceback"
  if [ -f "$T/luz/${id}_luz.png" ]; then ${PY:-python3} "$R/blender/mesa_hd/empaca.py" --luz "$T/luz/${id}_luz.png" "$R/js/luz/$id.js"; else echo "$id SIN HORNEAR"; fi
done
