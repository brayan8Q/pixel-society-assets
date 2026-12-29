# Las Vegas en Unreal Engine 5

La misma escena del render de Blender (`blender/mesa_hd/mesa_hd.py`: mesa de blackjack, sillas, dealer, mano y la sala) pasada a Unreal Engine 5.9 para verla en tiempo real con luz Lumen.

Estado: **funciona.** La mesa de blackjack corre como juego (sin ventana) en una computadora rentada con tarjeta NVIDIA RTX PRO 6000, y de ahí salió un video de 10 s a 1920×1200 con la cámara rodeando la mesa y las 105 maquinitas encendidas.

## Qué hay aquí

| Archivo | Para qué |
|---|---|
| `exporta_mesa.py` | Con Blender: arma la escena y saca `mesa/mesa.glb` (geometría y materiales) y `mesa/mesa.json` (luces y cámaras). |
| `mesa/` | Lo exportado, listo para importar. |
| `importa_mesa.py` | Dentro del editor: crea el nivel `/Game/Vegas/Mesa`, importa el GLB y guarda. |
| `monta_mesa.py` | Dentro del editor: pone las 49 luces y 6 cámaras con las mismas proporciones que en Blender y fija exposición y calidad de Lumen. |
| `foto.py` | Dentro del editor: foto desde una de las cámaras. |
| `caja/` | Lo que se necesita en la computadora rentada (ver abajo). |

## Exportar desde Blender

```
python exporta_mesa.py -- --out mesa --dealer ../blender/mesa_hd/dealer.glb
```

Cada grupo que se repite (conjunto de mesa y sillas, máquina, luces de máquina) sale como una sola malla y se coloca muchas veces: 223 piezas, 9 mallas, 52 materiales.

## Unidades de luz

Medido con Cycles (plano blanco a 2 m): un foco de P watts de Blender alumbra como una fuente de intensidad P / (4π), y una luz de área como un rectángulo de flujo P. Lo que brilla con fuerza 1 vale 1. `monta_mesa.py` usa esas mismas cifras como candelas, lúmenes y nits, y fija la exposición para que 1 nit dé 1.

## La computadora rentada (`caja/`)

El motor (82 GB) y el proyecto viven en `/project/ue`, que se conserva al apagar. Lo demás se repone con `prepara.sh`.

1. `arregla_primus.sh` — una sola vez: compila la copia corregida de la capa de video `primus_vk`. La original cierra el editor con ventanas cuyo alto no es múltiplo de 4.
2. `prepara.sh` — en cada computadora nueva: paquetes del sistema, usuario `ue4` y accesos.
3. `ue_inicia.sh` — abre el editor: `deskctl run --vulkan runuser -u ue4 -- /usr/local/bin/ue_inicia.sh`. Arranca aparte la caché del editor (Zen) y lo conecta por 127.0.0.1, porque la máquina no tiene IPv6.
4. `init_unreal.py` — va en `Content/Python/` del proyecto: buzón de órdenes para mandar scripts al editor abierto.
5. `ue_py NOMBRE < script.py` — manda un script a ese buzón y muestra lo que imprimió.
6. `DefaultEngine_extra.ini` — ajustes de render del proyecto.

## Cómo se graba (lo que sí funciona)

1. `prepara.sh` en la caja (instala los ayudantes y calienta el disco).
2. `ue_sin_ventana.sh` abre el editor sin ventana (unos 30 s con el disco caliente); los scripts se le mandan con `ue_py NOMBRE < script.py`: `importa_mesa.py`, `monta_mesa.py`, `ajusta_mesa.py`, `paseo.py`.
3. `ue_juego.sh "BugItGo X Y Z cabeceo giro 0" FOV segundos cuadros_por_segundo` corre el nivel como juego y guarda un PNG por cuadro en `Blank/Saved/Screenshots/LinuxEditor/`.
4. `ffmpeg -framerate 30 -start_number 90 -i MovieFrame%05d.png -frames:v 298 -c:v libx264 -crf 17 -pix_fmt yuv420p paseo.mp4` (esperar a que el juego termine de escribir los cuadros).

Cámaras (1920×1200; `BugItGo` en cm y grados | campo de visión horizontal):

| cámara | BugItGo | FOV |
|---|---|---|
| asiento | `0 128 136 -16.62 -90 0` | 85.46 |
| tres | `235 295 200 -18.22 -129.75 0` | 56.14 |
| cerca | `36 100 125 -26.63 -122.20 0` | 49.13 |
| dealer | `42 95 142 -8.73 -107.04 0` | 53.61 |
| lado | `190 -35 150 -13.32 178.49 0` | 51.28 |
| maquina.105 | `201 -1025 130 -9.41 -69.59 0` | 87.66 |

## La calle

`exporta_calle.js` abre el juego web sin ventana, construye los 36 lotes del año pedido y saca la avenida completa a un solo GLB con materiales normales de glTF (el color por vértice pasa a una textura paleta; lo que brilla sale con textura de brillo; los focos de marquesina salen como rombos con su parpadeo en uv1 y uv2; palmeras y arbustos llevan material aparte).

```
node exporta_calle.js calle.glb 2002 noche ruta/three.min.js ruta/GLTFExporter.js
```

En `calle/` está el resultado del año 2002 de noche, partido en tres para que quepa en el repositorio (2.9 millones de triángulos, 276 materiales, 18,485 focos) y `calle.json` con los faroles:

```
cat calle/calle.glb.parte* > /project/ue/in/calle.glb && cp calle/calle.json /project/ue/in/
```

`calle.py` (dentro del editor, `ue_py calle < calle.py`) hace todo por pasos: importa, ajusta materiales (paleta sin promedios, brillo, **viento en palmeras y arbustos**, **focos que parpadean** como en el juego), monta cielo de noche, faroles, exposición y Lumen, y deja una cámara que recorre la avenida del Aladdin al Caesars en 40 s. En Blender se comprobó que el GLB abre y se ve bien.

**Ya se corrió en Unreal 5.9** (RTX PRO 6000, 20 minutos de renta): los cuatro pasos pasaron a la primera. Entran 1,698 actores, 856 mallas, 275 materiales y 284 texturas en 51 s. El recorrido de 1,290 cuadros a 1920×1080 se graba en 5 minutos:

```
MAPA=/Game/Vegas/Calle ALTO=1080 runuser -u ue4 --preserve-environment -- /usr/local/bin/ue_juego.sh "BugItGo -6815 -304862 750 -2.00 -88.34 0" 87.7 43 30
ffmpeg -framerate 30 -start_number 90 -i MovieFrame%05d.png -c:v libx264 -crf 19 -pix_fmt yuv420p calle.mp4
```

Lo que se ajustó al verlo (ya está en `calle.py`): la exposición de 1.6 quemaba todo, quedó en 0.5; el brillo de letreros y fachadas bañadas bajó a la mitad; los faroles del JSON a menos de 5 m de altura eran faros de autos y teñían el asfalto de rojo y verde, se quitaron; la cámara a la altura de la banqueta atravesaba los autobuses parados, va a 7.5 m.

**Resultado honesto: funciona, pero NO se ve real.** La geometría es la del juego web: cajas de color plano, sin relieve ni materiales. Unreal solo la ilumina mejor. La mesa de blackjack se ve real porque se modeló con detalle y materiales medidos; la calle necesita ese mismo trato edificio por edificio (fachadas con relieve, materiales PBR de piedra, estuco, vidrio y asfalto, autos y palmeras de verdad, gente). Este GLB sirve de plano a escala para colocar esos edificios, no como arte final.

No salen en el GLB: cielo, cerros, gente, chorros de las fuentes ni destellos (en el juego son sombreadores propios); los autos salen quietos.

## Lo que NO hay que hacer

- **No usar `take_high_res_screenshot` (`foto.py`, `ue_foto`) en el editor.** Con los materiales ya compilados tumbó la tarjeta tres veces (`VK_ERROR_DEVICE_LOST` en Lumen) en dos tarjetas L40S distintas; una tarjeta caída no se recupera hasta cambiar de computadora. El modo juego con `-dumpmovie` no falla.
- No prender el trazado de rayos por hardware junto con una importación (primera caída).
- El exportador ya deja cada grupo repetido en sus propios ejes; antes las luces de las maquinitas salían enterradas bajo el piso y por eso se veían apagadas.

## Pendiente

- Pantallas de las maquinitas: brillan en color liso; falta pasarles su dibujo (la textura de brillo no viaja en el glb).
- Vidrio, ámbar y acrílico: el motor avisa que no los acepta como translúcidos en mallas Nanite; hay que quitar Nanite a `mano` y `g_conjunto` o separar esas piezas.
- Comparar cuadro contra el render de Blender (cromo, laca, pelo del dealer) y afinar.
- Trazado de rayos por hardware: apagado. La única vez que se prendió, la tarjeta rentada se desconectó reportando un error de memoria propio; no quedó claro si tuvo relación.
- Una sala completa de casino y la calle.

## La cuadra Aladdin–Paris (nivel `/Game/Vegas/Cuadra3`)

Sale de `../blender/cuadra/arma.py` con `CUADRA_GLB=…/cuadra.glb CUADRA_TEXMAX=1024 CUADRA_SIN_FOTOS=1`: un GLB de 79 MB (texturas a 1k)
y un `cuadra.json` con las 351 luces, las cámaras de Blender y la tabla de lo que brilla. Aquí están en `cuadra/` (el GLB partido en dos: `cat cuadra.glb.parte* > /project/ue/in/cuadra.glb`).

1. `ue_py cuadra 600 < cuadra.py` — importa (54 s), ajusta los 30 materiales que brillan y monta cielo, luces y exposición. Imprime una línea `CAM` por cámara.
2. `caja/tomas_cuadra.sh` — una captura del juego por cámara (unos 25 s cada una), en `/project/ue/out/cuadra/`.

3. `ue_py piezas 1500 < piezas.py` — edificios horneados (`caja/hornea.py`), muebles y las 136 maquinitas jugables; `ue_py epic 900 < epic.py` — 113 coches y 258 personas (la primera vez tarda unos 11 min preparando los personajes).
4. `ue_py paseo_paris 60 < paseo_paris.py` y `caja/graba_paseo.sh` — video de 27 s de la banqueta a las maquinitas del Paris (870 cuadros, unos 6 min).

Aprendido con las piezas horneadas (capturas `horneado_*.jpg`):
- La luz propia de los materiales importados sale plana (la textura no la modula) y lava el color horneado: va casi en cero (`RELLENO` en `piezas.py`) y alumbran los focos.
- Nanite también tuerce la cuadra importada (postes, puertas): `cuadra.py` ya lo quita.
- El nivel viejo `/Game/Vegas/Cuadra` se queda atorado al abrirse en el editor; por eso ahora es `Cuadra3`.
- La compilación del módulo fallaba con código 245 usando el repartidor UBA; pasó al volver a correrla con `bAllowUBAExecutor` y `bAllowUBALocalExecutor` en false en BuildConfiguration.xml.
- `BugItGo` no mueve la cámara si el punto choca con algo: para fotos de adentro, usar una cámara de cine en una secuencia.

Capturas reales del juego en `cuadra/capturas/` (1920×1200, RTX PRO 6000, Lumen sin trazado de rayos por hardware).

Lo que se aprendió en esa corrida:
- Ejes: Blender (x, y, z) m → Unreal (x, −y, z) cm; las cámaras cuadran con los renders de Blender.
- El color de las luces del JSON ya viene lineal: con `set_light_color(…, False)` todo sale naranja quemado; va con `True`.
- Con la exposición de Blender (1.2) el juego sale oscuro; quedó en 2.0, con luz ambiente 4 y luna 0.3.
- El `ue_juego.sh` guardado en la caja (`/project/ue/`) es una versión vieja que siempre abre la mesa; `tomas_cuadra.sh` saca su propia copia. Falta reemplazarlo por el de `caja/`.

Pendiente para que se acerque al mockup: la geometría de las fachadas es sencilla y de cerca se nota; la gente es de MakeHuman (se ve de maniquí);
las 375 luces chicas no dan sombra; la pata de la torre y la fachada de Paris se queman de blanco; el piso no refleja (no se ve mojado ni pulido).
