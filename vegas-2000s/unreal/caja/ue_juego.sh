#!/bin/bash
# Corre la escena como JUEGO (no el editor), sin ventana, y guarda un cuadro por fotograma en Blank/Saved/Screenshots.
#   runuser -u ue4 -- /usr/local/bin/ue_juego.sh "BugItGo 235 295 200 -18.22 -129.75 0" 56.14 [segundos] [cuadros_por_segundo]
# Otro nivel u otro alto de imagen: MAPA=/Game/Vegas/Calle ALTO=1080 runuser -u ue4 --preserve-environment -- /usr/local/bin/ue_juego.sh ...
# Por qué: la herramienta de foto del editor (take_high_res_screenshot) tumbó la tarjeta dos veces; esta es la vía normal del juego.
# Los números de cada cámara (posición en cm, cabeceo, giro, alabeo y campo de visión horizontal) están en LEEME.md.
export HOME=/home/ue4 USER=ue4 LOGNAME=ue4 XDG_RUNTIME_DIR=/tmp/xdg-ue4
export VK_ICD_FILENAMES=/etc/vulkan/icd.d/nvidia_icd.json VK_DRIVER_FILES=/etc/vulkan/icd.d/nvidia_icd.json VK_LOADER_LAYERS_DISABLE='~implicit~'
unset DBUS_SESSION_BUS_ADDRESS ENABLE_PRIMUS_LAYER PRIMUS_VK_RENDERID PRIMUS_VK_DISPLAYID DISPLAY WAYLAND_DISPLAY LD_LIBRARY_PATH
mkdir -p "$XDG_RUNTIME_DIR"; chmod 700 "$XDG_RUNTIME_DIR"
Z=$HOME/.config/Epic/UnrealEngine/Common/Zen
if ! curl -s -m 2 -o /dev/null http://127.0.0.1:8558/health/ready; then
  setsid nohup $Z/Install/zenserver --port 8558 --data-dir $Z/Data --http asio --gc-cache-duration-seconds 1209600 --gc-interval-seconds 21600 --gc-low-diskspace-threshold 2147483648 --cache-bucket-limit-overwrites --quiet --restrict-content-types --allow-external-oidctoken-exe=false --security-config-path $Z/Install/security-config.json > /project/ue/zen.log 2>&1 &
  for i in $(seq 1 30); do curl -s -m 2 -o /dev/null http://127.0.0.1:8558/health/ready && break; sleep 1; done
fi
C="$1"; F="$2"; S=${3:-30}; R=${4:-4}; X=${5:--dumpmovie}
cd /home/ue4/UnrealEngine && exec ./Engine/Binaries/Linux/UnrealEditor /project/ue/Blank/Blank.uproject ${MAPA:-/Game/Vegas/Mesa} -game -RenderOffscreen -ResX=1920 -ResY=${ALTO:-1200} -ForceRes \
  -unattended -nosplash -nosound -NoZenAutoLaunch=127.0.0.1:8558 -benchmark -fps=$R -seconds=$S $X "-ExecCmds=$C,fov $F" -stdout -FullStdOutLogOutput > /project/ue/juego.log 2>&1
