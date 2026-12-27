#!/bin/bash
# Abre el editor en la pantalla del escritorio, como el usuario ue4:  deskctl run --vulkan runuser -u ue4 -- /usr/local/bin/ue_inicia.sh
# La capa de video del escritorio (primus_vk 1.6.4) aborta con ventanas cuyo alto no es múltiplo de 4: se usa la copia corregida de /project/ue/primus/lib (arregla_primus.sh)
# Esta máquina no tiene IPv6 y el editor busca su caché (Zen) en [::1]: aquí se arranca Zen aparte y el editor se conecta por 127.0.0.1
export LD_LIBRARY_PATH=/project/ue/primus/lib HOME=/home/ue4 USER=ue4 LOGNAME=ue4 XDG_RUNTIME_DIR=/tmp/xdg-ue4; unset DBUS_SESSION_BUS_ADDRESS
mkdir -p "$XDG_RUNTIME_DIR"; chmod 700 "$XDG_RUNTIME_DIR"
Z=$HOME/.config/Epic/UnrealEngine/Common/Zen
if ! curl -s -m 2 -o /dev/null http://127.0.0.1:8558/health/ready; then
  setsid nohup $Z/Install/zenserver --port 8558 --data-dir $Z/Data --http asio --gc-cache-duration-seconds 1209600 --gc-interval-seconds 21600 --gc-low-diskspace-threshold 2147483648 --cache-bucket-limit-overwrites --quiet --restrict-content-types --allow-external-oidctoken-exe=false --security-config-path $Z/Install/security-config.json > /project/ue/zen.log 2>&1 &
  for i in $(seq 1 30); do curl -s -m 2 -o /dev/null http://127.0.0.1:8558/health/ready && break; sleep 1; done
fi
cd /home/ue4/UnrealEngine && exec ./Engine/Binaries/Linux/UnrealEditor /project/ue/Blank/Blank.uproject -NoZenAutoLaunch=127.0.0.1:8558 -stdout -FullStdOutLogOutput > /project/ue/editor.log 2>&1
