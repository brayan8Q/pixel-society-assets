"""Arma la cuadra y saca fotos de prueba.   python arma.py -- SALIDA_PREFIJO [partes] [muestras] [ancho]"""
import sys, os, time, math
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy
from mathutils import Matrix
import base
from base import Malla, fachada_este, camara, cielo, render, MAT
from materiales import materiales

a = sys.argv[sys.argv.index('--') + 1:]; out = a[0]; partes = a[1].split(',') if len(a) > 1 else ['aladdin']; N = int(a[2]) if len(a) > 2 else 48; W = int(a[3]) if len(a) > 3 else 960
t0 = time.time(); base.limpia(); materiales()
XF = 26.          # borde oriente de la banqueta (m al oriente del eje de la avenida); ahí arranca el frente del Paris
AX = XF + 16.     # frente del Aladdin, remetido tras su jardín de palmeras
PX = XF + 14.     # frente del Paris, remetido tras su plaza con la fuente
Z0 = .15          # la banqueta está 15 cm sobre el asfalto
if 'aladdin' in partes:
    from aladdin import aladdin
    aladdin(fachada_este(AX, 150.) @ Matrix.Translation((0, 0, Z0)))
if 'paris' in partes:
    from paris import paris
    paris(fachada_este(PX, 320.) @ Matrix.Translation((0, 0, Z0)))
if 'torre' in partes:
    from torre import torre
    torre(PX + 25., 320. - 93., Z0)       # las patas del frente bajan a los lados del pabellón de la ópera, casi sobre la plaza
if 'letreros' in partes:
    from letreros import globo
    from jardin import anuncio_aladdin
    globo(XF + 4., 160., Z0); anuncio_aladdin(XF + 2.5, 112., Z0)
if 'palmas' in partes:
    from palmas import palmeras
    D, A = palmeras(XF, Z0)
    from jardin import jardin_aladdin
    jardin_aladdin(XF, AX, 1., 149., Z0, D, A, [(6., 10.), (26., 30.), (44., 48.), (62., 88.), (93., 131.), (140., 144.)])
if 'coches' in partes:
    from coches import trafico
    print('coches', trafico(0.), flush=True)
CAMS = {'u': ((23.5, 190., 1.7), (38., 232., 10.), 20.), 'y': ((6., 150., 9.), (44., 235., 14.), 22.), 'j': ((-9., 50., 2.1), (34., 112., 13.), 24.), 'f': ((23.4, 62., 1.68), (37., 112., 13.), 20.), 'g': ((23.6, 110., 1.68), (38., 200., 17.), 20.), 'k': ((11., 126., 6.5), (40., 196., 15.), 20.), 'e': ((21.5, 150., 1.65), (33., 188., 9.), 22.), 'h': ((7., 96., 6.5), (42., 205., 13.), 20.), 's': ((22., 100., 1.65), (26.5, 82., 3.2), 22.), 'v': ((9., 66., 7.5), (40., 200., 13.), 20.), 'w': ((21., 118., 1.7), (40., 210., 14.), 20.), 'x': ((10.5, 40., 1.4), (30., 120., 8.), 24.), 'p': ((14., 150., 1.7), (40., 235., 12.), 20.), 'q': ((8., 300., 7.5), (40., 230., 9.), 24.), 'r': ((20., 262., 1.7), (36., 270., 4.), 22.), 'm': ((19., 95., 7.5), (38., 215., 12.), 18.), 'a': ((14., 60., 1.7), (30., 85., 7.), 22.), 'b': ((6., 120., 7.5), (30., 60., 9.), 24.), 'c': ((20., 40., 1.7), (27., 30., 4.5), 20.), 'd': ((2., 75., 3.), (30., 75., 11.), 20.)}
if 'gente' in partes and os.environ.get('CUADRA_GENTE'):
    import random
    with bpy.data.libraries.load(os.environ['CUADRA_GENTE']) as (src, dst): dst.objects = [n for n in src.objects if n.startswith('persona')]
    P = [o for o in dst.objects if o]; rnd = random.Random(4); n = 0
    def pon(x, y, giro):
        global n
        if any((x - CAMS[k][0][0]) ** 2 + (y - CAMS[k][0][1]) ** 2 < 36. for k in a[4]): return
        o = rnd.choice([q for q in P if q is not pon.ant] or P); pon.ant = o; c = bpy.data.objects.new(f'peaton{n}', o.data); bpy.context.scene.collection.objects.link(c); n += 1
        c.matrix_world = Matrix.Translation((x, y, Z0)) @ Matrix.Rotation(giro, 4, 'Z')
    pon.ant = None; y = -40.
    while y < 430.:                                         # banqueta oriente: van y vienen, a veces en pareja o grupo
        k = rnd.choice((1, 1, 2, 2, 3)); norte = rnd.random() < .5; x = rnd.uniform(19.6, 24.6)
        for j in range(k): pon(x + j * rnd.uniform(.55, .75), y + rnd.uniform(-.4, .4), (math.pi if norte else 0.) + rnd.uniform(-.15, .15))
        y += rnd.uniform(2.5, 9.)
    for i in range(46):                                     # plaza del Paris y galería del Aladdin
        if i < 26: pon(rnd.uniform(26.5, PX - 2.), rnd.choice((rnd.uniform(172., 220.), rnd.uniform(234., 300.))), rnd.uniform(0, 6.28))
        elif i < 38: pon(rnd.uniform(AX + .9, AX + 2.8), rnd.uniform(8., 140.), rnd.choice((0., math.pi)) + rnd.uniform(-.3, .3))
        else: pon(rnd.uniform(27., AX - 4.), rnd.uniform(64., 86.), rnd.uniform(0, 6.28))
    y = -40.
    while y < 430.: pon(rnd.uniform(-25.5, -18.5), y, rnd.choice((0., math.pi)) + rnd.uniform(-.2, .2)); y += rnd.uniform(6., 20.)
    print('peatones', n, flush=True)
if 'calle' in partes:
    from calle import calle
    calle(XF, Z0)
else:
    M = Malla(); M.cara([(-40, -50, 0), (XF + 60, -50, 0), (XF + 60, 400, 0), (-40, 400, 0)], 'banqueta', (0, 0, 1)); M.obj('piso')
cielo(None, 1., (.006, .008, .022))
print('armado', round(time.time() - t0, 1), 's', len(bpy.data.objects), 'objetos', sum(len(o.data.polygons) for o in bpy.data.objects if o.type == 'MESH'), 'caras', flush=True)
for k in (a[4] if len(a) > 4 else 'ab'):
    if k not in CAMS: continue                          # p. ej. '-' para no sacar fotos
    p, m, l = CAMS[k]; t1 = time.time(); render(f'{out}_{k}.jpg', camara(p, m, l, 'cam_' + k), W, W * 9 // 16, N, float(a[5]) if len(a) > 5 else 0., gpu=bool(os.environ.get('CUADRA_GPU'))); print('foto', k, round(time.time() - t1), 's', flush=True)
if len(a) > 6: bpy.ops.wm.save_as_mainfile(filepath=a[6])
if os.environ.get('CUADRA_GLB'):                         # para llevarla a Unreal: mallas, materiales con sus texturas y luces
    t1 = time.time(); bpy.ops.export_scene.gltf(filepath=os.environ['CUADRA_GLB'], export_format='GLB', export_apply=True, export_lights=True, export_cameras=False, export_yup=True, export_image_format='JPEG', export_jpeg_quality=85)
    print('glb', round(os.path.getsize(os.environ['CUADRA_GLB']) / 1e6), 'MB', round(time.time() - t1), 's', flush=True)
print('FIN', flush=True)
