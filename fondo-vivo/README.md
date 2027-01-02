# Pixel Vivo: fondo de pantalla vivo

Dos escenarios en pixel art para el Galaxy S26 Ultra (1440x3120) que siguen la hora real, con un personaje que tiene vida propia.

- **Azotea**: ciudad de neón, dibujada toda por código en 240x520 y agrandada x6.
- **Montaña**: pueblo nevado con esquiadores. El paisaje se pintó con Higgsfield a cuatro horas del día y todo lo que se
  mueve va por código, en 360x780 y agrandado x4. El mockup está en `../montana-viva`.

## Qué hay

- `salida/pixel-vivo.apk`: la app, para Android 8.1 o más nuevo. No pide permisos y solo dibuja cuando el fondo está a la vista.
- `salida/{azotea,montana}-{amanecer,dia,atardecer,noche}.mp4`: loops de 14 s a 30 fps, sin corte, para la pantalla de bloqueo.
- `app/`: código. El motor (`Mundo`, `Azotea`, `Montana`, `Vida`, `Muneco`, `Lienzo`) no depende de Android, así que el
  mismo código genera los videos y corre en el celular.
- `herramientas/compila.sh apk | videos | todo`: vuelve a armar `salida/` (los paquetes que necesita están al inicio del archivo).

## Cómo funciona

- **Personaje**: `Vida.java` escoge qué hace según la hora y la pila; `Muneco.java` lo dibuja parte por parte. Se arma desde
  la app: tono de piel, barba, cabello, lentes, audífonos y chamarra.
- **Cambiar de escenario**: desde la app (azotea, montaña o uno cada día) o tocando al gato. De entrada sale la azotea.
- **Toques**: al personaje, saluda; en otro lado, cohetes (azotea) o bolas de nieve (montaña).
- **Celular**: al inclinarlo hay profundidad. Con poca pila se apagan los foquitos de la azotea y las casas del pueblo.

## Firma

El APK va firmado con una llave local que no se sube al repo. Si lo compilas con otra llave, desinstala la versión
anterior antes de instalar la nueva (o pasa tu llave con `LLAVE=ruta.p12`).
