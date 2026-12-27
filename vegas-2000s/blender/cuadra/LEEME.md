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

Medidas confirmadas por texto: torre de 540 pies (165 m, media escala) y arco de triunfo a dos tercios.

Lo que es interpretación propia, no dato: la galería de tiendas con puerta abierta a lo largo del frente (el
centro comercial real estaba adentro), el número de arcos y los rótulos de las tiendas, y el cartel de la pantalla.

## Pendiente

- Seguir cotejando con más fotos fechadas 2000–2005 (el archivo limita las descargas); falta sobre todo el Paris de noche.
- Interiores de las tiendas con más detalle y la entrada al casino.
- Pasarla a Unreal con sus texturas (hoy solo se ha visto en Cycles).
