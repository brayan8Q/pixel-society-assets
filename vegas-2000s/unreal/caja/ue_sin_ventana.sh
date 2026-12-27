#!/bin/bash
# Abre el editor SIN ventana: dibuja directo en la tarjeta NVIDIA, sin la capa primus_vk del escritorio.
#   setsid nohup runuser -u ue4 -- /usr/local/bin/ue_sin_ventana.sh &
# Por qué: con la ventana en el escritorio (ue_inicia.sh) la tarjeta se perdió dos veces (VK_ERROR_DEVICE_LOST) y quedó
# inservible hasta cambiar de máquina. Las fotos salen igual (foto.py / ue_foto); lo que se pierde es ver el editor en vivo.
export HOME=/home/ue4 USER=ue4 LOGNAME=ue4 XDG_RUNTIME_DIR=/tmp/xdg-ue4
export VK_ICD_FILENAMES=/etc/vulkan/icd.d/nvidia_icd.json VK_DRIVER_FILES=/etc/vulkan/icd.d/nvidia_icd.json VK_LOADER_LAYERS_DISABLE='~implicit~'
unset DBUS_SESSION_BUS_ADDRESS ENABLE_PRIMUS_LAYER PRIMUS_VK_RENDERID PRIMUS_VK_DISPLAYID DISPLAY WAYLAND_DISPLAY LD_LIBRARY_PATH
mkdir -p "$XDG_RUNTIME_DIR"; chmod 700 "$XDG_RUNTIME_DIR"
Z=$HOME/.config/Epic/UnrealEngine/Common/Zen
if ! curl -s -m 2 -o /dev/null http://127.0.0.1:8558/health/ready; then
  setsid nohup $Z/Install/zenserver --port 8558 --data-dir $Z/Data --http asio --gc-cache-duration-seconds 1209600 --gc-interval-seconds 21600 --gc-low-diskspace-threshold 2147483648 --cache-bucket-limit-overwrites --quiet --restrict-content-types --allow-external-oidctoken-exe=false --security-config-path $Z/Install/security-config.json > /project/ue/zen.log 2>&1 &
  for i in $(seq 1 30); do curl -s -m 2 -o /dev/null http://127.0.0.1:8558/health/ready && break; sleep 1; done
fi
# sin ventana no hay "primer plano": se le quita al editor el ahorro de CPU en segundo plano para que la luz termine de asentarse
cd /home/ue4/UnrealEngine && exec ./Engine/Binaries/Linux/UnrealEditor /project/ue/Blank/Blank.uproject -RenderOffscreen -unattended -nosplash \
  -NoZenAutoLaunch=127.0.0.1:8558 "-ini:EditorSettings:[/Script/UnrealEd.EditorPerformanceSettings]:bThrottleCPUWhenNotForeground=False" \
  -stdout -FullStdOutLogOutput > /project/ue/editor.log 2>&1
