#!/bin/bash
# Deja lista una computadora nueva (escritorio rentado, Ubuntu 24.04) para abrir Unreal desde /project/ue. Se corre como root: bash /project/ue/prepara.sh
# Lo que está en /project se conserva al apagar; lo demás (paquetes, usuario, /usr/local) se pierde y esto lo repone.
export DEBIAN_FRONTEND=noninteractive
apt-get update -qq
apt-get install -y --no-install-recommends ca-certificates curl unzip zstd pigz procps psmisc xdg-user-dirs shared-mime-info xkb-data xfonts-base libvulkan1 vulkan-tools libnss3 libnspr4 libgbm1 libasound2t64 libatk1.0-0t64 libatk-bridge2.0-0t64 libcairo2 libfontconfig1 libfreetype6 libpango-1.0-0 libpangocairo-1.0-0 libsm6 libxcomposite1 libxcursor1 libxdamage1 libxi6 libxkbcommon-x11-0 libxrandr2 libxrender1 libxss1 libxtst6 libxv1 libglu1-mesa libegl1 libgl1 libgles2 xdotool file imagemagick ffmpeg || exit 1
id ue4 >/dev/null 2>&1 || { groupadd -g 10002 ue4; useradd -m -u 10002 -g 10002 -s /bin/bash ue4; }
mkdir -p /project/ue/home/.config /project/ue/home/.cache /project/ue/home/.local /project/ue/cmd /project/ue/out
for d in .config .cache .local; do [ -e /home/ue4/$d ] || ln -s /project/ue/home/$d /home/ue4/$d; done
ln -sfn /project/ue/UnrealEngine /home/ue4/UnrealEngine
chown -h ue4:ue4 /home/ue4/UnrealEngine /home/ue4/.config /home/ue4/.cache /home/ue4/.local 2>/dev/null
chown ue4:ue4 /project/ue /project/ue/cmd /project/ue/out /project/ue/home
for f in ue_inicia.sh ue_sin_ventana.sh ue_juego.sh ue_py ue_foto manda.sh calienta.sh; do [ -f /project/ue/$f ] && install -m 755 /project/ue/$f /usr/local/bin/$f; done
(setsid nohup /usr/local/bin/calienta.sh > /root/calienta.log 2>&1 &)      # el disco guardado llega frío: se recorre de una vez, en paralelo
# el editor abre directo en el nivel de la mesa
grep -q EditorStartupMap /project/ue/Blank/Config/DefaultEngine.ini || printf '\n[/Script/EngineSettings.GameMapsSettings]\nEditorStartupMap=/Game/Vegas/Mesa.Mesa\n' >> /project/ue/Blank/Config/DefaultEngine.ini
mkdir -p /project/ue/py; chown -R ue4:ue4 /project/ue/py /project/ue/Blank/Config
echo "LISTO. Sin ventana (recomendado):  setsid nohup runuser -u ue4 -- /usr/local/bin/ue_sin_ventana.sh &"
echo "       Con ventana en el escritorio:  deskctl run --vulkan runuser -u ue4 -- /usr/local/bin/ue_inicia.sh"
