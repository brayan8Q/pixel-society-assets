"""Arma la cuadra y saca fotos de prueba.   python arma.py -- SALIDA_PREFIJO [partes] [muestras] [ancho]"""
import sys, os, time, math
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import bpy
from mathutils import Matrix, Vector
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
    PALMAS_AL = aladdin(fachada_este(AX, 150.) @ Matrix.Translation((0, 0, Z0)))[2]     # dónde van las palmeras de la plaza y sus terrazas
if 'paris' in partes:
    from paris import paris
    paris(fachada_este(PX, 320.) @ Matrix.Translation((0, 0, Z0)))
MESHY = os.environ.get('CUADRA_MESHY')          # carpeta con las piezas de Meshy: reemplazan ópera, torre, hotel, globo y arco
if MESHY:
    from piezas import piezas
    print('piezas de Meshy', piezas(MESHY, Z0), flush=True)
    from salas import salas
    salas(MESHY, Z0)
if 'torre' in partes and not MESHY:
    from torre import torre
    torre(PX + 25., 320. - 54., Z0, techo=10.)   # centro 30 m al norte del borde norte de la Ópera (paris.TU, paris.TD): las dos patas del frente bajan a la plaza y las de atrás salen por el techo del casino
if 'letreros' in partes:
    from letreros import globo
    from jardin import anuncio_aladdin
    globo(XF + 12., 162., Z0, solo_base=bool(MESHY))
    from piezas import hay
    if not hay('alanuncio'): anuncio_aladdin(XF + 2.5, 36., Z0)       # el macizo de roca con el anuncio va al sur, pasando la entrada del casino
if 'palmas' in partes:
    from palmas import palmeras
    D, A = palmeras(XF, Z0)
    for o in [o for o in bpy.data.objects if o.name.startswith('datilera') and abs((o.parent or o).location.x - (XF + 2.2)) < .1 and 150. < (o.parent or o).location.y < 320.]: bpy.data.objects.remove(o)   # Paris: sin datileras con foquitos en la plaza (ahí van la fuente, los faroles y los arbolitos)
    _k = 0
    for o in sorted([o for o in bpy.data.objects if o.name.startswith('datilera') and not o.parent and abs(o.location.x - 18.3) < .5 and 150. < o.location.y < 335.], key=lambda o: o.location.y):   # Paris: al borde de la banqueta, la mitad de las datileras, más chicas y sin foquitos en el tronco
        _k += 1
        for h in list(o.children): bpy.data.objects.remove(h)
        if _k % 2: bpy.data.objects.remove(o)
        else: o.scale = (.8, .8, .8)
    from palmas import copia
    import random as _r; _q = _r.Random(5)
    if globals().get('PALMAS_AL'):                             # plaza y jardín del Aladdin: datileras de 10–11 m SIN foquitos en el tronco (en las fotos de día no hay cable) y palmitas bajas
        from palmas import datilera
        DA = [datilera(f'datilera_al{i}', 9.4 + i * .9, 60 + i, focos=False) for i in range(2)]
        for g in DA: g[0].matrix_world = Matrix.Translation((0, -900, -50))
        for p, tipo, e in PALMAS_AL: copia((DA if tipo == 'D' else A)[_q.randrange(2)], p.x, p.y, p.z, _q.uniform(0, 6.28), e)
if 'coches' in partes:
    from coches import trafico
    print('coches', trafico(0.), flush=True)
CAMS = {'u': ((23.5, 190., 1.7), (38., 232., 10.), 20.), 'y': ((6., 150., 9.), (44., 235., 14.), 22.), 'j': ((-18., 100., 1.8), (42., 121., 13.5), 30.), 'f': ((23.4, 97., 1.68), (42., 122., 12.), 20.), 'n': ((-27., 118., 1.7), (42., 98., 27.), 24.), 'g': ((23.6, 110., 1.68), (38., 200., 17.), 20.), 'k': ((11., 126., 6.5), (40., 196., 15.), 20.), 'e': ((21.5, 150., 1.65), (33., 188., 9.), 22.), 'h': ((7., 96., 6.5), (42., 205., 13.), 20.), 's': ((22., 100., 1.65), (26.5, 82., 3.2), 22.), 'v': ((9., 66., 7.5), (40., 200., 13.), 20.), 'w': ((21., 118., 1.7), (40., 210., 14.), 20.), 'x': ((10.5, 40., 1.4), (30., 120., 8.), 24.), 'p': ((14., 150., 1.7), (40., 235., 12.), 20.), 'q': ((8., 300., 7.5), (40., 230., 9.), 24.), 'r': ((20., 262., 1.7), (36., 270., 4.), 22.), 'm': ((19., 95., 7.5), (38., 215., 12.), 18.), 'a': ((14., 60., 1.7), (30., 85., 7.), 22.), 'b': ((6., 120., 7.5), (30., 60., 9.), 24.), 'c': ((20., 40., 1.7), (27., 30., 4.5), 20.), 'd': ((2., 75., 3.), (30., 75., 11.), 20.)}
CAMS.update({'u': ((22.5, 172., 1.7), (52., 228., 15.), 20.), 'y': ((4., 150., 9.), (50., 235., 20.), 20.), 'g': ((23.6, 108., 1.68), (38., 164., 27.), 20.),      # Paris: banqueta hacia la Ópera, vista alta y el globo desde el Aladdin
             'o': ((5., 116., 2.), (38., 164., 29.), 22.), 'z': ((-16., 232., 2.5), (50., 236., 24.), 14.), 't': ((-150., 215., 95.), (50., 235., 12.), 40.), 'i': ((6., 84., 2.), (52., 215., 58.), 20.), '1': ((21., 312., 1.7), (42., 288., 9.), 18.), '2': ((21., 220., 1.7), (42., 243., 9.), 18.), '3': ((22., 192., 1.6), (58., 246., 40.), 14.), '5': ((-20., 20., 2.), (55., 230., 78.), 24.)})   # 3 = como la foto c03 (Ópera y torre), 5 = como c05 (torre y globo de lejos)   # globo desde enfrente, frente completo, aérea y torre con globo
CAMS['4'] = ((-330., 262., 95.), (62., 232., 72.), 42.); CAMS['6'] = ((-330., 262., 95.), (50., 240., 24.), 68.)      # como la foto u4: frente completo de día desde el poniente en alto
CAMS.update({'P': ((53.4, 212., 1.75), (68., 225., 3.4), 18.), 'M': ((58.6, 206.7, 1.62), (57.3, 208.9, 1.25), 26.), 'Q': ((44.5, 224.5, 1.75), (70., 218., 3.2), 24.), 'R': ((22.5, 118., 1.7), (52., 124., 9.), 20.), 'S': ((53.2, 117., 4.3), (69., 124., 5.), 18.), 'T': ((-24., 98., 1.8), (50., 112., 17.), 22.), '5': ((-330., 100., 95.), (62., 90., 62.), 42.)})     # P y Q: casino del Paris; R, S y T: Aladdin
if 'gente' in partes and os.environ.get('CUADRA_GENTE'):
    import random
    with bpy.data.libraries.load(os.environ['CUADRA_GENTE']) as (src, dst): dst.objects = [n for n in src.objects if n.startswith('persona')]
    P = [o for o in dst.objects if o]; rnd = random.Random(4); n = 0
    def pon(x, y, giro, z=0.):
        global n
        if any((x - CAMS[k][0][0]) ** 2 + (y - CAMS[k][0][1]) ** 2 < 36. for k in a[4] if k in CAMS): return
        o = rnd.choice([q for q in P if q is not pon.ant] or P); pon.ant = o; c = bpy.data.objects.new(f'peaton{n}', o.data); bpy.context.scene.collection.objects.link(c); n += 1
        c.matrix_world = Matrix.Translation((x, y, Z0 + z)) @ Matrix.Rotation(giro, 4, 'Z')
    pon.ant = None; y = -40.
    if MESHY:                                               # gente adentro: casino del Paris y del Aladdin
        for i in range(34): pon(rnd.uniform(54., 73.), rnd.choice((rnd.uniform(211.3, 213.), rnd.uniform(216.2, 217.), rnd.uniform(227.2, 228.), rnd.uniform(231., 232.2))), rnd.uniform(0, 6.28), .12)
        for i in range(52): pon(rnd.uniform(53., 79.), rnd.choice((rnd.uniform(86.8, 88.6), rnd.uniform(96.9, 98.6), rnd.uniform(102., 103.6), rnd.uniform(107.6, 111.), rnd.uniform(115.5, 117.5), rnd.uniform(129.4, 131.), rnd.uniform(135.6, 137.5))), rnd.uniform(0, 6.28), 2.54)
    while y < 430.:                                         # banqueta oriente: van y vienen, a veces en pareja o grupo
        k = rnd.choice((1, 1, 2, 2, 3)); norte = rnd.random() < .5; x = rnd.uniform(19.6, 24.6)
        for j in range(k): pon(x + j * rnd.uniform(.55, .75), y + rnd.uniform(-.4, .4), (math.pi if norte else 0.) + rnd.uniform(-.15, .15))
        y += rnd.uniform(2.5, 9.)
    for i in range(46):                                     # plaza del Paris y galería del Aladdin
        if i < 26: pon(rnd.uniform(26.5, PX - 2.), rnd.choice((rnd.uniform(192., 213.), rnd.uniform(231., 330.))), rnd.uniform(0, 6.28))
        elif i < 38: pon(rnd.uniform(AX - 7.4, AX - 4.8), rnd.uniform(84., 146.), rnd.choice((0., math.pi)) + rnd.uniform(-.3, .3), 2.4)      # arriba, en la plaza elevada del Aladdin (u de 4 a 66)
        else: pon(rnd.uniform(AX - 7., AX - 1.), rnd.uniform(119., 129.), rnd.uniform(0, 6.28), 2.4)                                           # frente a las puertas de la torre de entrada
    y = -40.
    while y < 430.: pon(rnd.uniform(-25.5, -18.5), y, rnd.choice((0., math.pi)) + rnd.uniform(-.2, .2)); y += rnd.uniform(6., 20.)
    print('peatones', n, flush=True)
if 'calle' in partes:
    from calle import calle
    calle(XF, Z0)
else:
    M = Malla(); M.cara([(-40, -50, 0), (XF + 60, -50, 0), (XF + 60, 400, 0), (-40, 400, 0)], 'banqueta', (0, 0, 1)); M.obj('piso')
cielo(None, 1., (.006, .008, .022))
DIA = bool(os.environ.get('CUADRA_DIA'))        # CUADRA_DIA=1: foto de día (sol de la tarde y cielo despejado) para comparar con las fotos reales; sin la variable todo queda igual
if DIA:
    for o in bpy.data.objects:
        if o.type == 'LIGHT': o.hide_render = True                                   # de día no cuenta la luz artificial
    for m in bpy.data.materials:                                                     # ni lo que brilla (letreros, focos, vitrinas); las pantallas quedan visibles
        b = m.node_tree.nodes.get('Principled BSDF') if m.use_nodes else None
        if b: b.inputs['Emission Strength'].default_value *= .5 if m.name.startswith('pantalla') else .03
    w = bpy.data.worlds.new('dia'); bpy.context.scene.world = w; w.use_nodes = True; nt = w.node_tree; bg = nt.nodes['Background']
    tc = nt.nodes.new('ShaderNodeTexCoord'); sx = nt.nodes.new('ShaderNodeSeparateXYZ'); cr = nt.nodes.new('ShaderNodeValToRGB')
    nt.links.new(tc.outputs['Generated'], sx.inputs[0]); nt.links.new(sx.outputs['Z'], cr.inputs[0]); nt.links.new(cr.outputs[0], bg.inputs[0])
    e = cr.color_ramp.elements; e[0].position = 0.; e[0].color = (.5, .66, .95, 1); e[1].position = .55; e[1].color = (.07, .2, .72, 1); bg.inputs[1].default_value = float(os.environ.get('CUADRA_DIA_CIELO', '1.'))
    sol = bpy.data.lights.new('sol', 'SUN'); sol.energy = float(os.environ.get('CUADRA_DIA_SOL', '4.5')); sol.color = (1., .95, .86); sol.angle = math.radians(1.)
    so = bpy.data.objects.new('sol', sol); bpy.context.scene.collection.objects.link(so); so.rotation_euler = Vector((-.70, -.36, .62)).to_track_quat('Z', 'Y').to_euler()   # sol al poniente-suroeste, a unos 38° de altura: da de frente a las fachadas
print('armado', round(time.time() - t0, 1), 's', len(bpy.data.objects), 'objetos', sum(len(o.data.polygons) for o in bpy.data.objects if o.type == 'MESH'), 'caras', flush=True)
for k in (a[4] if len(a) > 4 else 'ab'):
    if k not in CAMS or os.environ.get('CUADRA_SIN_FOTOS'): continue      # solo armar (y exportar), sin sacar fotos
    p, m, l = CAMS[k]; t1 = time.time(); render(f'{out}_{k}.jpg', camara(p, m, l, 'cam_' + k), W, W * 9 // 16, N, float(os.environ.get('CUADRA_DIA_EXP', '-.5')) if DIA else float(a[5]) if len(a) > 5 else 0., gpu=bool(os.environ.get('CUADRA_GPU')), resplandor=0. if DIA else .35); print('foto', k, round(time.time() - t1), 's', flush=True)
if len(a) > 6: bpy.ops.wm.save_as_mainfile(filepath=a[6])
if os.environ.get('CUADRA_GLB'):                         # para llevarla a Unreal: mallas y materiales con sus texturas en el GLB; luces y cámaras en un JSON
    import json
    t1 = time.time(); G = os.environ['CUADRA_GLB']; L = []
    for o in bpy.context.view_layer.objects:
        if o is None or o.type != 'LIGHT': continue
        d = o.data; p = o.matrix_world.translation; e = o.matrix_world.to_3x3() @ Vector((0, 0, -1))
        L.append([d.type, round(p.x, 2), round(p.y, 2), round(p.z, 2), round(d.color[0], 3), round(d.color[1], 3), round(d.color[2], 3), round(d.energy, 1), round(d.shadow_soft_size, 2),
                  round(e.x, 3), round(e.y, 3), round(e.z, 3), round(math.degrees(d.spot_size), 1) if d.type == 'SPOT' else 0.])
    B = {}                                               # lo que brilla: fuerza y color (None si el color viene de una imagen)
    for m in bpy.data.materials:
        b = m.node_tree.nodes.get('Principled BSDF') if m.use_nodes and m.users else None
        if b and b.inputs['Emission Strength'].default_value > 0 and (b.inputs['Emission Color'].is_linked or max(b.inputs['Emission Color'].default_value[:3]) > 0):
            c = b.inputs['Emission Color']; B[m.name] = [round(b.inputs['Emission Strength'].default_value, 3)] + ([None] * 3 if c.is_linked else [round(v, 4) for v in c.default_value[:3]])
    from piezas import para_unreal
    import salas as S
    if MESHY: S.exporta_rodillo(os.path.join(os.path.dirname(G), 'rodillo.glb'))
    json.dump({'piezas': para_unreal(Z0) if MESHY else {}, 'muebles': S.para_unreal() if MESHY else {}, 'brillo': B, 'luces': L, 'camaras': {k: [list(v[0]), list(v[1]), v[2]] for k, v in CAMS.items()}, 'exposicion': float(a[5]) if len(a) > 5 else 0.}, open(os.path.splitext(G)[0] + '.json', 'w'))
    tm = int(os.environ.get('CUADRA_TEXMAX', '0'))        # tope de tamaño de textura, para que el archivo pese menos
    for im in bpy.data.images:
        if tm and max(im.size) > tm: im.scale(max(1, im.size[0] * tm // max(im.size)), max(1, im.size[1] * tm // max(im.size)))
    for o in bpy.context.view_layer.objects:             # sin luces ni cámaras, ni las palmeras originales guardadas fuera de cuadro
        if o is None: continue
        o.select_set(o.type not in ('LIGHT', 'CAMERA') and o.matrix_world.translation.y > -500. and not o.name.startswith('meshy_'))      # las piezas de Meshy van aparte, completas (unreal/piezas.py)
    bpy.ops.export_scene.gltf(filepath=G, export_format='GLB', use_selection=True, export_apply=True, export_lights=False, export_cameras=False, export_yup=True, export_image_format='JPEG', export_jpeg_quality=int(os.environ.get('CUADRA_JPG', '82')))
    print('glb', round(os.path.getsize(G) / 1e6), 'MB', len(L), 'luces', round(time.time() - t1), 's', flush=True)
print('FIN', flush=True)
