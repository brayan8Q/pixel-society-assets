# Azotea Pixel: fondo de pantalla vivo

Ciudad de neón en pixel art, dibujada por código en 240x520 y agrandada x6 exacto a 1440x3120 (Galaxy S26 Ultra).

## Qué hay

- `salida/azotea-pixel.apk`: fondo vivo para Android 8.1 o más nuevo. Sigue la hora real, da la hora en la pantalla
  del edificio y lanza cohetes donde tocas. No pide permisos y solo dibuja cuando el fondo está a la vista.
- `salida/azotea-pixel-{noche,atardecer,amanecer,dia}.mp4`: loops de 14 s a 30 fps, sin corte, para la pantalla de bloqueo.
- `app/`: código. `Escena.java` tiene toda la escena, `Paleta.java` los colores según la hora y `Sprites.java` los dibujos
  a mano. No dependen de Android, así que el mismo motor genera los videos y corre en el celular.
- `herramientas/compila.sh apk | videos | todo`: vuelve a armar `salida/` (los paquetes que necesita están al inicio del archivo).

## Firma

El APK va firmado con una llave local que no se sube al repo. Si lo compilas con otra llave, desinstala la versión
anterior antes de instalar la nueva (o pasa tu llave con `LLAVE=ruta.p12`).
