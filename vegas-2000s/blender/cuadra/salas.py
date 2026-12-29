"""Interiores a los que se entra desde la calle: el casino del Paris (detrás de las tres puertas de la Ópera) y el del Aladdin (detrás del arco y de la entrada al casino).
Las salas (piso, muros, plafón, puertas de vidrio, luces) se hacen aquí; los muebles son piezas de Meshy (<CUADRA_MESHY>/<nombre>.glb) repetidas. Coordenadas del mundo: x al oriente, y al norte."""
import bpy, math, os
from mathutils import Vector, Matrix
from base import Malla, MAT, imagen, liso, foco, kelvin, texto

# mueble: (eje de medida, metros, factor a lo ancho). En todos, el frente mira al sur (−Y) con giro 0
MUEBLE = {'slot1': ('alto', 1.92, 1.), 'bj': ('alto', 1.2, 1.), 'ruleta': ('alto', 1.15, 1.), 'candil': ('alto', 3., 1.), 'calle': ('ancho', 18.9, 1.), 'calle_al': ('ancho', 16.5, 1.), 'columna': ('alto', 11.6, .52), 'columna_al': ('alto', 7.6, .6),
          'gustav': ('ancho', 8.6, 1.), 'rocnest': ('ancho', 8.2, 1.), 'tapete': ('ancho', 4.2, 1.)}
BRILLO_M = {'slot1': ((1., 1., 1.), .3), 'candil': ((1., .82, .55), .45), 'calle': ((1., .85, .65), .16), 'calle_al': ((1., .85, .65), .12), 'gustav': ((1., .85, .6), .16), 'rocnest': ((1., .82, .55), .22), 'tapete': ((1., .9, .75), .12),
            'columna': ((1., .85, .65), .05), 'columna_al': ((1., .85, .65), .08), 'bj': ((1., 1., 1.), .04), 'ruleta': ((1., 1., 1.), .04)}
PUESTOS = {}                                                                          # nombre -> [(x, y, z, giro en grados)], también para Unreal


def pone(n, x, y, z, giro=0.): PUESTOS.setdefault(n, []).append((x, y, z, giro))


def banco(M, x, y, z, giro):
    """Cuatro maquinitas juntas, cada una con su banquillo. Las máquinas son piezas aparte para que en el juego funcionen una por una."""
    c, s = math.cos(math.radians(giro)), math.sin(math.radians(giro))
    for i in range(4):
        u = (i - 1.5) * 1.07; pone('slot1', x + u * c, y + u * s, z, giro); bx, by = x + u * c + .78 * s, y + u * s - .78 * c
        M.torno([(.24, 0), (.24, .03), (.05, .06), (.04, .56), (.15, .58)], bx, by, 'cromo_sala', 14, z0=z); M.torno([(.15, .56), (.21, .58), (.22, .64), (.19, .69), (0, .7)], bx, by, 'cuero_sala', 16, z0=z)


SIMBOLOS = ('7', 'BAR', 'CHERRY', 'BAR3', 'BELL', 'BAR2', 'LEMON', 'DIAMOND')                # orden en la tira del rodillo (p_rodillo.png), de arriba abajo
RODILLO = {'r': .2, 'ancho': .172, 'x': (-.266, -.072, .122), 'y': .103, 'z': 1.062}               # medidas dentro de la máquina: origen al centro del piso, frente hacia −Y


def rodillo():
    """Un rodillo suelto: cilindro con eje X y la tira de ocho símbolos. Con rotación 0 el 7 queda centrado en la línea de pago; cada 45° sobre X pasa al siguiente."""
    M = Malla(); n = 48; r, w = RODILLO['r'], RODILLO['ancho'] / 2; f = lambda t: (-r * math.cos(t), r * math.sin(t))
    for i in range(n):
        a, b = (2 * math.pi * k / n for k in (i, i + 1)); (y0, z0), (y1, z1) = f(a), f(b); va, vb = 1 - .0625 + i / n, 1 - .0625 + (i + 1) / n
        M.cara([(-w, y0, z0), (w, y0, z0), (w, y1, z1), (-w, y1, z1)], 'sala_rodillo', (0, -math.cos((a + b) / 2), math.sin((a + b) / 2)), True, [(0, va), (1, va), (1, vb), (0, vb)])
    return M.obj('meshy_rodillo')


def maquinas(L):
    """Tres rodillos por máquina, detenidos en una jugada cualquiera."""
    import random
    rnd = random.Random(7); o = rodillo(); me = o.data; bpy.data.objects.remove(o); B = Malla()
    B.caja(-.36, -.07, .87, .21, .33, 1.26, 'negro', 'y'); b = B.obj('meshy_cajon'); mb = b.data; bpy.data.objects.remove(b)
    for i, (x, y, z, g) in enumerate(L):
        T = Matrix.Translation((x, y, z)) @ Matrix.Rotation(math.radians(g), 4, 'Z'); c = bpy.data.objects.new(f'meshy_cajon_{i}', mb); bpy.context.scene.collection.objects.link(c); c.matrix_world = T
        for k, u in enumerate(RODILLO['x']): c = bpy.data.objects.new(f'meshy_rodillo_{i}_{k}', me); bpy.context.scene.collection.objects.link(c); c.matrix_world = T @ Matrix.Translation((u, RODILLO['y'], RODILLO['z'])) @ Matrix.Rotation(rnd.randrange(8) * math.pi / 4, 4, 'X')


def puertas(M, x, y0, y1, z0, z1, hojas, zt=2.45):
    """Cancel de bronce y vidrio en un vano que mira al poniente: `hojas` módulos; el par de en medio está abierto hacia adentro."""
    w = (y1 - y0) / hojas; zt = min(zt + z0, z1 - .06); m = (hojas - 2) // 2; g = .05
    for i in range(hojas + 1):
        y = y0 + i * w; alto = z1 if i in (0, m, m + 2, hojas) or z1 > zt + .4 else zt; b = zt if i == m + 1 else z0
        M.caja(x - g, y - g, b, x + g, y + g, alto, 'bronce')
    for z in (z0 + .03, zt, z1 - .04):
        for a, b in (((y0, y0 + m * w), (y0 + (m + 2) * w, y1)) if z < zt - .5 else ((y0, y1),)): M.caja(x - g, a, z - .04, x + g, b, z + .04, 'bronce')
    V = lambda a, b, c, d: M.cara([(x, a, c), (x, b, c), (x, b, d), (x, a, d)], 'vidrio', (-1, 0, 0))
    if m: V(y0, y0 + m * w, z0, zt); V(y0 + (m + 2) * w, y1, z0, zt)
    if z1 - zt > .3: V(y0, y1, zt, z1)
    for y, s in ((y0 + m * w, 1), (y0 + (m + 2) * w, -1)):                             # hojas abatidas a 90°
        M.cara([(x, y, z0 + .05), (x + w, y, z0 + .05), (x + w, y, zt - .05), (x, y, zt - .05)], 'vidrio', (0, s, 0))
        M.caja(x + w - .06, y - .025, z0 + .02, x + w, y + .025, zt - .03, 'bronce'); M.caja(x, y - .025, z0 + .02, x + w, y + .025, z0 + .14, 'bronce'); M.caja(x, y - .025, zt - .1, x + w, y + .025, zt - .03, 'bronce')
        M.caja(x + w - .16, y - .09, z0 + .8, x + w - .12, y + .09, z0 + 1.5, 'bronce')


def cuarto(M, x0, x1, y0, y1, z0, z1, alfombra, muro, vanos, afuera='pa_techo', tile=2.4):
    """Caja vista por dentro: alfombra, cuatro muros y plafón pintado. `vanos` = [(y0, y1, z1)] en el muro del poniente."""
    q = lambda x, y: ((x - x0) / tile, (y - y0) / tile)
    P = [(x0, y0), (x1, y0), (x1, y1), (x0, y1)]
    M.cara([(x, y, z0) for x, y in P], alfombra, (0, 0, 1), False, [q(*p) for p in P])
    M.cara([(x, y, z1) for x, y in P], 'sala_cielo', (0, 0, -1), False, [(0, 0), (0, 1), (1, 1), (1, 0)])
    M.cara([(x, y, z1 + .3) for x, y in P], afuera, (0, 0, 1))
    for y, n in ((y0, 1), (y1, -1)): M.caja(x0, y - (.3 if n > 0 else 0), z0, x1, y + (.3 if n < 0 else 0), z1 + .3, muro)
    M.caja(x1, y0 - .3, z0, x1 + .3, y1 + .3, z1 + .3, muro); y = y0
    for a, b, h in sorted(vanos): M.caja(x0 - .25, y, z0, x0, a, z1 + .3, muro); M.caja(x0 - .25, a, h, x0, b, z1 + .3, muro); y = b
    M.caja(x0 - .25, y, z0, x0, y1, z1 + .3, muro)
    for z, h, s in ((z0, .35, .06), (z1 - .5, .5, .3), (z0 + 1.1, .08, .05)):             # zoclo, cornisa y moldura
        for y, n in ((y0, 1), (y1, -1)): M.caja(x0, min(y, y + n * s), z, x1, max(y, y + n * s), z + h, 'al_letra_oro' if h > .4 else 'madera')
        M.caja(x1 - s, y0, z, x1, y1, z + h, 'al_letra_oro' if h > .4 else 'madera')


def salas(carpeta, z0=0.):
    for n, a, e in (('sala_alf_paris', 'alf_paris', 0.), ('sala_alf_aladdin', 'alf_aladdin', 0.), ('sala_cielo', 'cielo', .22), ('sala_rodillo', 'rodillo', .7)): imagen(n, f'{carpeta}/p_{a}.png', e, .9)
    liso('cromo_sala', (.7, .7, .72), .18, 1.); liso('cuero_sala', (.22, .02, .03), .4); liso('hierro_sala', (.13, .075, .045), .5, .4)
    M = Malla(); PUESTOS.clear()
    # --- Paris: la sala de 28 × 38 m dentro de la Ópera (frente en x = 41, puertas a 10.4 m del frente) ---
    Z = z0 + .12; H = 12.;                    # plafón de cielo a 12 m, como el real (40 pies)
    V = [(247. - b, 247. - a) for a, b in ((14.95, 20.15), (23.55, 28.85), (32.15, 37.45))]
    cuarto(M, 52.2, 80.5, 203., 241., Z, Z + H, 'sala_alf_paris', 'estuco_claro', [(a, b, z0 + 5.9) for a, b in V])
    for a, b in V:
        puertas(M, 51.3, a, b, Z, z0 + 5.9, 4); M.cara([(49.5, a, Z), (52.2, a, Z), (52.2, b, Z), (49.5, b, Z)], 'marmol', (0, 0, 1))
        for y in (a, b): M.cara([(50.6, y, Z), (52.2, y, Z), (52.2, y, z0 + 5.9), (50.6, y, z0 + 5.9)], 'marmol', (0, 1 if y == a else -1, 0))
        M.cara([(50.6, a, z0 + 5.9), (52.2, a, z0 + 5.9), (52.2, b, z0 + 5.9), (50.6, b, z0 + 5.9)], 'marmol', (0, 0, -1))
    for y in (212.5, 231.5): pone('calle', 80.4, y, Z, -90.)                               # la calle parisina de adentro da la vuelta a la sala; media pieza queda detrás del muro
    pone('calle', 64.5, 240.9, Z, 0.); pone('calle', 64.5, 203.1, Z, 180.)
    pone('gustav', 64., 222., Z, -90.)                                                     # el bar de video póker al pie de una pata de la torre (en el real, Gustav's)
    for i in range(4):                                                                     # la pata sigue hasta el plafón
        a, b = (i & 1) * 2 - 1, (i & 2) - 1; M.caja(64. + a * .95 - .13, 222. + b * .95 - .13, Z + 7.2, 64. + a * .95 + .13, 222. + b * .95 + .13, Z + H, 'hierro_sala')
    for i in range(4):
        z = Z + 7.4 + i * 1.15
        for s in (-1, 1): M.caja(63.05, 222. + s * .95 - .06, z, 64.95, 222. + s * .95 + .06, z + .12, 'hierro_sala'); M.caja(64. + s * .95 - .06, 221.05, z, 64. + s * .95 + .06, 222.95, z + .12, 'hierro_sala')
    for x in (59.8, 68.4): [pone('columna', x, y, Z) for y in (212.6, 231.4)]
    for x in (57., 64.1, 71.2):
        for y in (210.1, 232.9): banco(M, x, y - .42, Z, 0.); banco(M, x, y + .42, Z, 180.)
    for x, y, n, g in ((56.2, 214.6, 'bj', 90.), (56.2, 229.4, 'bj', 90.), (64.1, 214.6, 'ruleta', 0.), (64.1, 229.6, 'ruleta', 0.), (72.6, 215., 'bj', -90.), (72.6, 222., 'ruleta', 90.), (72.6, 229., 'bj', -90.)): pone(n, x, y, Z, g)
    for x in (57., 71.): [pone('candil', x, y, Z + H - 3.05) for y in (214., 222., 230.)]
    for x in (57., 71.):
        for y in (210., 222., 234.): foco(f'sala_paris_{x}_{y}', Vector((x, y, Z + 8.)), kelvin(3000), 620., .5)
    # --- Aladdin: una sola sala de 32 × 56 m para las dos entradas (piso de la plaza elevada) ---
    Z = z0 + 2.4 + .14; H = 7.8; F = (119.8, 127.05); C = ((86.33, 88.8), (89.52, 93.48), (94.2, 96.67))
    cuarto(M, 50.8, 83., 84., 140., Z, Z + H, 'sala_alf_aladdin', 'al_durazno', [(F[0], F[1], Z + 3.2)] + [(a, b, Z + 2.1) for a, b in C], 'al_durazno')
    for a, b, x, h, n in ((*F, 47.8, z0 + 2.4 + 3.3, 6), (*C[0], 46.6, z0 + 2.4 + 2.05, 2), (*C[1], 46.6, z0 + 2.4 + 2.05, 4), (*C[2], 46.6, z0 + 2.4 + 2.05, 2)):
        puertas(M, x, a, b, Z, h, n); M.cara([(x - 1., a, Z), (50.8, a, Z), (50.8, b, Z), (x - 1., b, Z)], 'marmol', (0, 0, 1)); M.cara([(x, a, h), (50.8, a, h), (50.8, b, h), (x, b, h)], 'al_durazno', (0, 0, -1))
        for y in (a, b): M.cara([(x, y, Z), (50.8, y, Z), (50.8, y, h), (x, y, h)], 'al_durazno', (0, 1 if y == a else -1, 0))
    for y in (92.2, 108.7, 125.2): pone('calle_al', 83., y, Z, -90.)                      # el bazar al fondo
    for x in (56.5, 66.5, 76.): [pone('columna_al', x, y, Z) for y in (90.6, 98.8, 109.6, 134.6)]
    pone('rocnest', 67., 123.4, Z, -90.)                                                   # el bar del huevo del ave Roc (Roc Nest, según las reseñas del 2000)
    for x in (55., 61.5, 71.4):
        for y in (94.8, 105.6): banco(M, x, y - .42, Z, 0.); banco(M, x, y + .42, Z, 180.)
    for x in (55., 60., 65., 70., 75.): banco(M, x, 84.6, Z, 180.); banco(M, x, 139.4, Z, 0.)
    for x, y, n, g in ((61.5, 90., 'bj', 0.), (71.5, 90., 'ruleta', 0.), (61.5, 100.4, 'ruleta', 0.), (71.5, 100.4, 'bj', 0.), (57., 113.4, 'bj', 0.), (66., 113.4, 'ruleta', 0.), (75., 113.4, 'bj', 0.), (58., 132.6, 'bj', 180.), (67., 133.4, 'ruleta', 0.), (75.5, 132.6, 'bj', 180.), (77., 123.4, 'bj', -90.)): pone(n, x, y, Z, g)
    for x, y, g in ((61.5, 100.4, 20.), (71.5, 90., -160.), (57., 113.4, 60.), (75., 113.4, -30.), (60., 131., 150.), (57.5, 123.4, 90.)): pone('tapete', x, y, Z + 4.6, g)
    for x, y in ((61.5, 90.), (71.5, 100.4), (66., 113.4), (74., 131.)): pone('candil', x, y, Z + H - 3.05)
    for x in (58., 73.):
        for y in (90., 101., 112., 123., 134.): foco(f'sala_aladdin_{x}_{y}', Vector((x, y, Z + 5.6)), kelvin(2800), 230., .5)
    # tiendas junto al arco (y 106–114)
    Zt = z0 + 2.4 + .35; M.cara([(39.6, 106., Zt), (47., 106., Zt), (47., 114., Zt), (39.6, 114., Zt)], 'marmol', (0, 0, 1)); M.cara([(47., 106., Zt), (47., 114., Zt), (47., 114., Zt + 3.7), (47., 106., Zt + 3.7)], 'interior', (-1, 0, 0))
    M.cara([(39.8, 106., Zt + 3.65), (47., 106., Zt + 3.65), (47., 114., Zt + 3.65), (39.8, 114., Zt + 3.65)], 'estuco_claro', (0, 0, -1))
    for y in (106., 114.): M.cara([(39.8, y, Zt), (47., y, Zt), (47., y, Zt + 3.7), (39.8, y, Zt + 3.7)], 'estuco_claro', (0, 1 if y < 110 else -1, 0))
    for a, b in ((106.4, 107.9), (108.85, 111.5), (112.4, 113.85)): puertas(M, 39.85, a, b, Zt, z0 + 2.4 + 3.95, 2 if b - a < 2 else 4)
    for i, y in enumerate((107.2, 110.2, 113.)):
        M.caja(44.2, y - .8, Zt, 45., y + .8, Zt + .95, 'madera')
        for k in range(5): M.caja(44.35, y - .7 + k * .3, Zt + .95, 44.75, y - .52 + k * .3, Zt + 1.15 + .12 * ((i + k) % 3), ('al_cobalto', 'toldo_rojo', 'al_letra_oro')[(i + k) % 3])
    foco('tienda_al', Vector((42.6, 110., Zt + 3.2)), kelvin(3200), 380., .4)
    M.obj('salas'); N = {}
    for n, L in PUESTOS.items():
        r = f'{carpeta}/{n}.glb'
        if not os.path.exists(r): print('falta mueble', n); continue
        me, k, a = mueble(r, n); N[n] = len(L)
        for i, (x, y, z, g) in enumerate(L):
            o = bpy.data.objects.new(f'meshy_{n}_{i}', me); bpy.context.scene.collection.objects.link(o); o.matrix_world = Matrix.Translation((x, y, z)) @ Matrix.Rotation(math.radians(g), 4, 'Z') @ Matrix.Diagonal((k * MUEBLE[n][2], k * MUEBLE[n][2], k, 1.)) @ Matrix.Translation(a)
    if 'slot1' in N: maquinas(PUESTOS['slot1'])
    print('salas', N, flush=True)


def mueble(ruta, n):
    from piezas import brillo
    antes = set(bpy.data.objects); bpy.ops.import_scene.gltf(filepath=ruta); T = [o for o in bpy.data.objects if o not in antes]; o = next(o for o in T if o.type == 'MESH'); me = o.data; me.transform(o.matrix_world)
    for q in T: bpy.data.objects.remove(q)
    P = [v.co for v in me.vertices]; lo = [min(p[i] for p in P) for i in range(3)]; hi = [max(p[i] for p in P) for i in range(3)]; eje, m, _ = MUEBLE[n]; k = m / (hi[0] - lo[0] if eje == 'ancho' else hi[2] - lo[2])
    for mt in me.materials: mt.name = 'meshy_' + n; brillo(mt, *BRILLO_M[n])
    print('mueble', n, [round((hi[i] - lo[i]) * k, 2) for i in range(3)], len(me.polygons)); return me, k, Vector((-(lo[0] + hi[0]) / 2, -(lo[1] + hi[1]) / 2, -lo[2]))


def para_unreal():
    """Muebles repetidos y maquinitas, para unreal/piezas.py."""
    return {n: {'archivo': n, 'eje': MUEBLE[n][0], 'm': MUEBLE[n][1], 'ancho': MUEBLE[n][2], 'brillo': BRILLO_M[n], 'puestos': [[round(v, 3) for v in q] for q in L]} for n, L in PUESTOS.items()}


def exporta_rodillo(ruta):
    o = rodillo(); [q.select_set(False) for q in bpy.context.view_layer.objects if q]; o.select_set(True); bpy.ops.export_scene.gltf(filepath=ruta, export_format='GLB', use_selection=True, export_yup=True); bpy.data.objects.remove(o)
