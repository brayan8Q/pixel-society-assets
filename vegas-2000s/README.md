# Las Vegas Strip 2000s

Recorrido 3D a pie por el Strip de Las Vegas entre 2000 y 2009, a escala real, en una página web
(computadora y teléfono). Se camina la avenida, se entra a los casinos, se ven los espectáculos de
cada año y se juega blackjack sentado a la mesa, en primera persona.

## Abrirlo

Es una página estática: `index.html` carga `js/` y `fonts/`. Cualquier servidor de archivos sirve:

    cd vegas-2000s && python3 -m http.server 8000      # y abre http://localhost:8000

Parámetros opcionales: `?q=baja|media|alta|ultra` (calidad), `y=2000…2009` (año),
`h=dia|atardecer|noche`, `hd=0|1` (piezas horneadas apagadas o forzadas).

## Qué hay en cada carpeta

| Carpeta | Contenido |
| --- | --- |
| `js/` | El juego (Three.js r160). `main.js` motor y revelado, `strip.js` avenida, `casino.js` e `interior.js` salas, `games.js` blackjack y dealer, `shows.js` espectáculos, `data.js` fichas históricas. |
| `js/*_hd.js`, `js/pano_mesa*.js`, `js/luz/` | Piezas con la luz horneada en Cycles: mesa, banco, tragamonedas, dealer, la foto de 360° que se ve al sentarte y la luz del piso de cada sala. Los genera `blender/mesa_hd/empaca.py`; no se editan a mano. |
| `blender/` | Scripts de Blender que modelan todo (`modelos.py`, `letreros.py`, `texturas.py`…). |
| `blender/mesa_hd/` | La mesa de blackjack, la tragamonedas y la dealer en alta calidad, y el horneado. |
| `js/dealer2.js`, `js/dealer_ik.js` | La dealer: un cuerpo humano completo hecho con MakeHuman / MPFB2 (CC0) con esqueleto de 57 huesos, 15 por mano, y su movimiento calculado en vivo (cadera, torso, clavículas, codos, muñecas con límites humanos, dedos, piernas y cabeza). Se genera con `blender/dealer2/dealer2.py` y `blender/dealer2/empaca2.py`. |
| `js/ruleta.js` | La ruleta americana (0 y 00): tapete con los 38 números y las apuestas de fuera, rueda con el orden real de los casilleros y bola que rueda y cae, apuestas tocando el tapete (pleno, caballo, calle, cuadro, línea, columnas, docenas y sencillas) y la dealer que gira, marca el número, recoge y paga con la mano. Fichas de mentira. |
| `blender/mesa_hd/tex/`, `ph/` | Texturas que usa `mesa_hd.py`: paño, alfombra y cartas (propias) y madera, cuero y terciopelo (Poly Haven, CC0). |
| `blender/mesa_hd/horneado/`, `pano/`, `luz_salas/` | Lo que salió de Cycles antes de empacarlo para la página: piezas horneadas, las fotos de 360° (8192 x 4096) y el mapa de luz del piso de cada sala. |
| `geo/` | Scripts que sacan las medidas reales de la ciudad (lidar y huellas de edificios). |
| `concepto/` | Renders de Blender e imágenes de concepto (no son capturas del juego). En `concepto/renders/` están los PNG originales. |
| `capturas/` | Fotos reales del juego corriendo en el navegador. |
| `herramientas/` | Capturas automáticas (`captura.js`), prueba como visitante (`prueba_visitante.js`), horneado por lotes de la luz de las salas (`hornea_salas.sh`). |

## Cómo se hornea

1. **Piezas** (mesa, banco, tragamonedas, dealer): `blender -b -P blender/mesa_hd/mesa_hd.py -- --tex tex --ph ph --bake SALIDA --bake_que mesa|silla|maquina`
   y luego `python blender/mesa_hd/empaca.py SALIDA js/<pieza>_hd.js 1024 90 <pieza>`.
2. **Foto de 360° del asiento**: `mesa_hd.py … --pano` y `empaca.py --pano`.
3. **Luz del piso de una sala**: `node blender/mesa_hd/exporta_sala.js <casino> DIR/<casino>` vuelca la sala
   del juego; `blender -b -P blender/mesa_hd/sala_luz.py -- --sala DIR/<casino> --out DIR` la hornea;
   `empaca.py --luz DIR/<casino>_luz.png js/luz/<casino>.js` la empaca. La lista de salas con luz
   horneada está en `LUZ_SALAS` (`js/casino.js`).
   Con `--vol` (o `--solo_vol` para no rehacer el piso) `sala_luz.py` hornea además la **luz de toda la sala**:
   una rejilla de 60 x 78 x 8 sondas que guarda cuánta luz llega por cada una de las seis caras
   (`<casino>_vol.npy`). `empaca.py` la mete en el mismo `js/luz/<casino>.js` y el juego alumbra con ella
   paredes, techo, columnas, muebles y gente (`volPatch` en `js/core.js`). Hace falta WebGL 2; sin él
   la sala se ve como antes. Avance: se hornea sala por sala; las que aún no la tienen siguen con la luz anterior.

Las imágenes horneadas salen de Cycles ya reveladas (AgX); `empaca.py` las pasa por la curva inversa
del revelado del juego para que en pantalla se vean igual que en el render.

Si cambia la distribución de una sala hay que volver a hornear su luz de piso (paso 3).

## Fuentes y licencias

- **Medidas de la ciudad**: lidar del USGS 3DEP (dominio público) y huellas de edificios de
  Overture Maps / © colaboradores de OpenStreetMap (ODbL).
- **Texturas y cielos**: Poly Haven (CC0).
- **Tipografías**: Google Fonts con licencia SIL OFL (los textos de cada licencia están en `fonts/`).
- **Dealer**: malla generada con IA a partir de una imagen de concepto propia; poses y horneado en Blender.
- **Manos de la dealer**: mano genérica de `@webxr-input-profiles/assets` (licencia MIT, Copyright (c) 2019 Amazon); ver `blender/mesa_hd/manos/ORIGEN.md`.
- Todo lo demás (edificios, interiores, gente, coches, sonidos) está modelado o sintetizado por los scripts de este repositorio.

Los nombres de hoteles y espectáculos se usan como referencia histórica; no se usan logotipos ni
material de las marcas, y los montajes y la música de los espectáculos son originales.

## Límites conocidos

- Las salas de los casinos comparten por ahora la misma planta; falta la distribución real de cada uno.
- Al sentarte, el fondo es una foto de 360° de una sala genérica, no de la sala en la que estás.
- La gente que camina sigue siendo de modelo sencillo; solo la dealer es de alta calidad.
- Paredes, techos y columnas se alumbran con luces simples en vivo; solo el piso y las piezas llevan luz horneada.
