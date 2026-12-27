#!/bin/bash
# Recorre en paralelo los archivos del motor. En una máquina recién rentada el primer recorrido del disco guardado es lento
# (el editor tardó 10 minutos en abrir); con esto corriendo antes, baja a un par de minutos.
cd /project/ue/UnrealEngine && ls -d Engine/Plugins/*/* Engine/Content/* Engine/Platforms/* Engine/Binaries/* Engine/Config Engine/Shaders Engine/Extras Engine/Programs Engine/Build 2>/dev/null \
  | xargs -P 32 -I{} find {} -type f -printf ""
echo CALENTADO
