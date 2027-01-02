# Pixel Vivo: fondo de pantalla vivo

Tres escenarios en pixel art para el Galaxy S26 Ultra (1440x3120) que siguen la hora real, con un personaje que tiene vida propia.

- **Azotea**: ciudad de neón, dibujada toda por código en 240x520 y agrandada x6.
- **Montaña**: pueblo nevado con esquiadores. El paisaje se pintó con Higgsfield a cuatro horas del día y todo lo que se
  mueve va por código, en 360x780 y agrandado x4. El mockup está en `../montana-viva`.
- **Cafetería**: local en 2.5D que abre a las 6:30 y cierra a medianoche. El local se pintó con Higgsfield de día y de noche; la gente,
  el cielo, la lluvia y las luces van por código, en 480x1040 y agrandado x3. El mockup está en `../cafeteria-viva`.

## Qué hay

- `salida/pixel-vivo.apk`: la app, para Android 8.1 o más nuevo. No pide permisos y solo dibuja cuando el fondo está a la vista.
- `salida/{azotea,montana}-{amanecer,dia,atardecer,noche}.mp4`: loops de 14 s a 30 fps, sin corte, para la pantalla de bloqueo.
- `app/`: código. El motor (todo menos `InicioActivity`, `FondoService`, `Pintor` y `Ajustes`) no depende de Android, así que el
  mismo código genera los videos y corre en el celular.
- `herramientas/compila.sh apk | videos | todo`: vuelve a armar `salida/` (los paquetes que necesita están al inicio del archivo).

## Cómo funciona

- **Personaje**: `Vida.java` escoge qué hace según la hora y la pila; `Muneco.java` lo dibuja parte por parte. Se arma desde
  la app: tono de piel, barba, cabello, lentes, audífonos y chamarra.
- **Cambiar de escenario**: desde la app (cafetería, montaña, azotea o uno cada día) o tocando al gato. De entrada sale la azotea.
- **Clientes de la cafetería**: `Clientela.java` planea a cada visitante justo antes de que aparezca (ruta, mesa, pedido) y escoge el plan
  que menos estorba a los demás, así que no hay un ciclo que se repita. `Persona.java` los dibuja y `Volumen.java` les da profundidad.
- **Toques**: al personaje, saluda; en otro lado, cohetes (azotea) o bolas de nieve (montaña). En la cafetería: a la gente, saluda;
  a los panes de la barra, el gato se los roba; al cielo, llueve o escampa; ya cerrado, se prenden las luces un rato.
- **Celular**: al inclinarlo hay profundidad. Con poca pila se apagan los foquitos de la azotea, las casas del pueblo
  y las velas de la cafetería; con menos de 15 % la cafetería se dibuja a la mitad de cuadros.

## Firma

El APK va firmado con una llave local que no se sube al repo. Si lo compilas con otra llave, desinstala la versión
anterior antes de instalar la nueva (o pasa tu llave con `LLAVE=ruta.p12`).
