# Cuadra Aladdin – Paris (lado oriente del Strip, hacia 2002)

Primera cuadra reconstruida con detalle de verdad (no los bloques del juego web): fachadas con arcos, columnas,
cornisas, tiendas con aparador y puerta abierta para entrar, torre de celosía, globo-anuncio, macizo de roca con pantalla, palmeras con
foquitos, tráfico y peatones. Todo es geometría hecha por código en Blender; los materiales son PBR de Poly Haven.
Sin logotipos: los nombres aparecen solo como referencia histórica y todos los rótulos están en inglés.

Escala 1:1 en metros. Ejes de Blender: X = oriente, Y = norte, Z = arriba. La avenida va por X ∈ [-16.5, 16.5];
la banqueta oriente llega a X = 26. El frente del Aladdin (150 m) está remetido 16 m tras su jardín de palmeras
y el del Paris (170 m) 8 m. La torre mide 165 m (media escala de la original).

## Archivos

| Archivo | Qué arma |
|---|---|
| `base.py` | Utilidades: materiales PBR, mallas (cajas, arcos, tornos, paneles con huecos), texto, luces, cámara, render |
| `materiales.py` | Todos los materiales de la cuadra |
| `aladdin.py` | Frente morisco de Desert Passage: galería de arcos de quilla, tiendas, ajimeces, almenas, pabellones con cúpula, portal |
| `paris.py` | Frente parisino: planta baja almohadillada con tiendas y café, piso noble, mansarda de pizarra, pabellón de la ópera, arco |
| `torre.py` | Torre de celosía a media escala con sus tres plataformas |
| `letreros.py` | Globo-anuncio del Paris con tableros de marquesina |
| `jardin.py` | Lo que había frente al Aladdin: jardín de palmeras y setos, y el macizo de roca con la torre de anuncio (pantalla y «ALADDIN» en rojo) |
| `calle.py` | Avenida, camellón, banquetas, luminarias de sodio, lado poniente y torres lejanas |
| `palmas.py` | Palmeras datileras (con foquitos en el tronco) y de abanico |
| `coches.py` | Coches de la época sin marca (sedanes, taxis, camionetas, limusina) y tráfico |
| `gente.py` | Peatones de MakeHuman (MPFB2, CC0) ya posados; guarda `gente.blend` |
| `arma.py` | Junta todo y saca las fotos |

## Cómo correrlo

1. Texturas (CC0, polyhaven.com), en 2k:

       python ../mesa_hd/baja_polyhaven.py ph beige_wall_001 yellow_plaster white_sandstone_blocks_02 asphalt_04 \
           concrete_pavement_02 roof_slates_02 palm_tree_bark patterned_paving marble_01 plastered_wall_04

2. Tipografías: las mismas del juego (`../../fonts/*.woff2`, licencia OFL), convertidas a TTF en `fuentes/`:

       python -c "import sys,glob,os; from fontTools.ttLib import TTFont
       for f in glob.glob('../../fonts/*.woff2'): t=TTFont(f); t.flavor=None; t.save('fuentes/'+os.path.basename(f)[:-6]+'.ttf')"

3. Peatones (opcional; necesita Blender con la extensión MPFB2 y los assets de MakeHuman, ver `../dealer2/ORIGEN.md`):

       python gente.py -- <assets de MakeHuman>/base <eyes/low-poly/low-poly.mhclo> gente.blend 12

4. Armar y fotografiar:

       CUADRA_TEX=ph CUADRA_FUENTES=fuentes CUADRA_GENTE=gente.blend \
       python arma.py -- salida aladdin,paris,calle,torre,letreros,palmas,coches,gente 48 960 jfh 1.2 [escena.blend]

   Argumentos: prefijo de salida, partes, muestras de Cycles, ancho en píxeles, cámaras (una letra cada una, ver
   `CAMS` en `arma.py`), exposición y, si se quiere, dónde guardar el `.blend`.

## Cotejado con fotos de la época

De Wikimedia Commons, categoría *Exterior of Aladdin* (solo como referencia; no se copian ni se incluyen aquí):

- `Aladdin (869261537).jpg`: vista desde el Strip. De ahí salen el color crema del estuco, las cúpulas rosadas y
  turquesa, el jardín tupido de palmeras entre banqueta y fachada, el macizo de roca con la torre de anuncio
  («ALADDIN» en mayúsculas rojas sobre una pantalla, no un pilón suelto) y la entrada blanca de Desert Passage
  con azulejo turquesa.
- `26th Floor of the new Spa Tower at Bellagio.jpg`: vista aérea. De ahí salen el orden de norte a sur
  (torre y casino del Paris, globo-anuncio, macizo del Aladdin) y las dos caras en ángulo del anuncio.

Segunda vuelta (frente del Aladdin rehecho en `aladdin.py`):

- `CASSINO-ALADIM.JPG`: el frente completo de noche. De ahí sale el orden real de norte a sur: torreón redondo de
  esquina (arcada crema, piso alto de terracota con celosía de rombos y balcones de balaustre blanco, cúpula baja
  crema con cenefa turquesa), la torre almenada de entrada al centro comercial con su arco apuntado gigante,
  tiendas bajas con paños en arco, un alminar delgado, la entrada del casino sobre basamento de piedra café con
  marquesina en arco y pantalla encima, una torre cuadrada con celosía y cúpula verde pálido, y al sur el macizo
  de roca con «ALADDIN» en rojo. Atrás, la torre del hotel: losa crema con franjas de vidrio azul oscuro y un
  cilindro al frente. El modelo anterior tenía el anuncio al norte y la entrada al centro: estaba al revés.
- `Desert Passage (2141561504).jpg` (2003, de día): la torre de entrada de cerca. De ahí salen el estuco durazno,
  el friso geométrico con el nombre en letras de bronce oscuro, el rótulo sobre las puertas, y sobre todo la
  **plaza elevada**: se sube por escalinatas con pasamanos, entre terrazas de jardineras con flores rosas y rojas
  y pilastras rematadas con esferas blancas. Las datileras están al pie, sobre la banqueta.
- Video «Las Vegas 2002» (grabado el 27 de enero de 2002) y «Las Vegas Strip (2002 Night-time Sightseeing
  Views)»: el globo del Paris es azul profundo con la red en neón amarillo, banda roja y dorada, y «Paris» en
  manuscrita de neón blanco; la torre se ve dorada, perfilada con hileras de focos.
- `Paris hotel Vegas.jpg` y `Strip Vegas 5.jpg`: frente del Paris (ópera con columnas pareadas y cúpulas verdes)
  y globo junto a la torre, de noche.

Por texto (Wikipedia, «Paris Las Vegas» y «Planet Hollywood Las Vegas»): el Aladdin nuevo abrió el 18 de agosto
de 2000 con el piso de casino elevado y una entrada desde el Strip «poco invitante», por escaleras; el Paris abrió
el 1 de septiembre de 1999; tres patas de su torre bajan dentro del casino y la cuarta queda afuera, sobre el
Strip (al principio era la taquilla del mirador); el globo-anuncio mide 75 pies de diámetro.

Medidas confirmadas por texto: torre de 540 pies (165 m, media escala) y arco de triunfo a dos tercios.

Lo que es interpretación propia, no dato: las medidas exactas de cada cuerpo del frente (sacadas a ojo de las
fotos, con las personas y los coches como escala), la galería de arcos del tramo sur, los rótulos de las tiendas
(nombres genéricos, sin marcas) y el cartel de las pantallas.

## Pendiente

- La cuarta pata de la torre del Paris: falta saber cuál es la que queda afuera y rehacer ese pie como taquilla.
- Perfilar la torre con hileras de focos dorados como en el video de 2002.
- Fotos fechadas del tramo sur del Aladdin (entre la torre de cúpula verde y el macizo del anuncio).
- Interiores de las tiendas con más detalle y la entrada al casino.
- Pasarla a Unreal con sus texturas (hoy solo se ha visto en Cycles).
