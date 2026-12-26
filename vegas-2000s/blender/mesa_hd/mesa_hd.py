"""Mesa de blackjack detallada para render y horneado (Cycles).

Mismas medidas y lugares que la mesa del juego (js/games.js): el paño está a 0.93 m,
cinco círculos de apuesta, bandeja del dealer al centro, zapato a su izquierda.
Juego (x, y, z) -> Blender (x, -z, y): el jugador queda del lado -Y y el dealer del +Y.

Uso:
  blender -b -P mesa_hd.py -- --tex DIR --ph DIR --out foto_{cam}.png [--cam asiento,tres,cerca]
          [--res 1920x1200] [--spp 256] [--dev GPU|CPU] [--blend escena.blend]
          [--bake DIR --bake_res 4096 --bake_spp 128 --bake_que mesa,silla,dealer]
          [--dealer dealer.glb --pose base|da]
          [--pano foto360.png --pano_res 8192]
--tex: carpeta de texturas_mesa.py.  --ph: texturas CC0 de Poly Haven (madera, cuero, terciopelo).
"""
import bpy, bmesh, math, os, random, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from mathutils import Vector, Matrix, Euler

A = sys.argv[sys.argv.index('--') + 1:] if '--' in sys.argv else []
def arg(k, d=None): return A[A.index('--' + k) + 1] if '--' + k in A else d
TEX, PH, OUT, CAM = arg('tex', 'tex'), arg('ph', 'ph'), arg('out'), arg('cam', 'asiento')
RES = [int(v) for v in arg('res', '1920x1200').split('x')]; SPP = int(arg('spp', '256')); DEV = arg('dev', 'CPU')
BAKE, BAKE_RES, BAKE_SPP = arg('bake'), int(arg('bake_res', '4096')), int(arg('bake_spp', '128'))
random.seed(3); PI = math.pi
AX, BZ, YD, YF = 1.15, .95, .28, .93          # semiejes del óvalo, borde recto del dealer y altura del paño

bpy.ops.wm.read_factory_settings(use_empty=True)
S = bpy.context.scene
def col(name, padre=None):
    c = bpy.data.collections.new(name); (padre or S.collection).children.link(c); return c
CONJ = col('conjunto'); MESA = col('mesa', CONJ); SILLAS = col('sillas', CONJ); MANO = col('mano'); SALA = col('sala')

# ------------------------------------------------------------------ materiales
def img(p, cs='sRGB'):
    i = bpy.data.images.load(p, check_existing=True); i.colorspace_settings.name = cs; return i
ALIAS = {'color': ['Base Color'], 'rough': ['Roughness'], 'metal': ['Metallic'], 'ior': ['IOR'], 'spec': ['Specular IOR Level', 'Specular'], 'coat': ['Coat Weight', 'Clearcoat'],
         'coat_rough': ['Coat Roughness', 'Clearcoat Roughness'], 'sheen': ['Sheen Weight', 'Sheen'], 'sheen_rough': ['Sheen Roughness'], 'trans': ['Transmission Weight', 'Transmission'],
         'emit': ['Emission Color', 'Emission'], 'emit_s': ['Emission Strength'], 'aniso': ['Anisotropic'], 'alpha': ['Alpha']}
def P(b, **kw):
    for k, v in kw.items():
        for n in ALIAS[k]:
            if n in b.inputs:
                s = b.inputs[n]; s.default_value = (tuple(v) + (1,))[:4] if s.type == 'RGBA' else v; break
def mat(name, **kw):
    m = bpy.data.materials.new(name); m.use_nodes = True; b = m.node_tree.nodes['Principled BSDF']; P(b, **kw); return m
def nodo(m, tipo, **kw):
    n = m.node_tree.nodes.new(tipo)
    for k, v in kw.items(): setattr(n, k, v)
    return n
def une(m, a, b): m.node_tree.links.new(a, b)
def bsdf(m): return m.node_tree.nodes['Principled BSDF']
def uvmap(m, sx=1, sy=1, rot=0):
    tc = nodo(m, 'ShaderNodeTexCoord'); mp = nodo(m, 'ShaderNodeMapping'); mp.inputs['Scale'].default_value = (sx, sy, 1); mp.inputs['Rotation'].default_value = (0, 0, rot)
    une(m, tc.outputs['UV'], mp.inputs['Vector']); return mp.outputs['Vector']
def tex(m, path, vec=None, cs='sRGB', ext='REPEAT'):
    t = nodo(m, 'ShaderNodeTexImage', image=img(path, cs), extension=ext)
    if vec: une(m, vec, t.inputs['Vector'])
    return t
def mezcla(m, a, b, modo='MULTIPLY', fac=1.):
    x = nodo(m, 'ShaderNodeMix', data_type='RGBA', blend_type=modo); x.inputs[0].default_value = fac
    for s, v in ((x.inputs[6], a), (x.inputs[7], b)):
        if hasattr(v, 'links'): une(m, v, s)
        else: s.default_value = (tuple(v) + (1,))[:4]
    return x.outputs[2]
def normal(m, t, fuerza=1.):
    n = nodo(m, 'ShaderNodeNormalMap'); n.inputs['Strength'].default_value = fuerza; une(m, t.outputs['Color'], n.inputs['Color']); une(m, n.outputs['Normal'], bsdf(m).inputs['Normal'])
def pbr(name, slug, sx=1, sy=1, rot=0, tinte=None, rmul=1., radd=0., nor=1., **kw):
    """material con las tres texturas de Poly Haven: color, rugosidad y relieve"""
    m = mat(name, **kw); v = uvmap(m, sx, sy, rot); c = tex(m, os.path.join(PH, slug + '_col.jpg'), v)
    une(m, mezcla(m, c.outputs['Color'], tinte) if tinte else c.outputs['Color'], bsdf(m).inputs['Base Color'])
    r = tex(m, os.path.join(PH, slug + '_rough.jpg'), v, 'Non-Color'); k = nodo(m, 'ShaderNodeMath', operation='MULTIPLY_ADD'); k.use_clamp = True
    k.inputs[1].default_value = rmul; k.inputs[2].default_value = radd; une(m, r.outputs['Color'], k.inputs[0]); une(m, k.outputs[0], bsdf(m).inputs['Roughness'])
    normal(m, tex(m, os.path.join(PH, slug + '_nor.jpg'), v, 'Non-Color'), nor); return m

M = {}
M['madera'] = pbr('madera', 'lacquered_cherry_wood', 1.6, 1.6, tinte=(.80, .50, .42), rmul=.6, radd=.14, nor=.5, coat=.7, coat_rough=.1)
M['madera_osc'] = pbr('madera_osc', 'american_walnut_veneer', 1.5, 1.5, tinte=(.30, .22, .20), rmul=.5, radd=.1, nor=.5, coat=.8, coat_rough=.08)
M['cuero'] = pbr('cuero', 'brown_leather', 5, 5, tinte=(.05, .032, .032), rmul=.55, radd=.2, nor=1.3, coat=.25, coat_rough=.2)
M['cuero_rojo'] = pbr('cuero_rojo', 'brown_leather', 4, 4, tinte=(.95, .10, .09), rmul=.55, radd=.2, nor=1.1, coat=.25, coat_rough=.2)
M['aluminio'] = mat('aluminio', color=(.80, .81, .83), metal=1., rough=.3, aniso=.6)
M['cromo'] = mat('cromo', color=(.92, .92, .94), metal=1., rough=.07)
M['laton'] = mat('laton', color=(.86, .64, .28), metal=1., rough=.2)
M['negro'] = mat('negro', color=(.012, .012, .014), rough=.22, coat=.6, coat_rough=.05)
M['acrilico'] = mat('acrilico', color=(.85, .03, .05), rough=.04, trans=1., ior=1.49)
M['blanco'] = mat('blanco', color=(.9, .89, .86), rough=.5)
M['pared'] = mat('pared', color=(.2, .09, .06), rough=.8)
M['techo'] = mat('techo', color=(.36, .28, .2), rough=.9)
M['vidrio'] = mat('vidrio', color=(1, 1, 1), rough=.02, trans=1., ior=1.5)
M['ambar'] = mat('ambar', color=(.95, .62, .22), rough=.03, trans=1., ior=1.5)
M['trago'] = mat('trago', color=(.95, .6, .2), rough=.0, trans=1., ior=1.34)
M['servilleta'] = mat('servilleta', color=(.86, .85, .82), rough=.9)
M['columna'] = mat('columna', color=(.74, .68, .56), rough=.55)

m = mat('pano', rough=.93, sheen=.55, sheen_rough=.45); M['pano'] = m       # paño: lo impreso + pelusa fina
t = tex(m, os.path.join(TEX, 'fieltro.png'), ext='EXTEND'); ru = nodo(m, 'ShaderNodeTexNoise'); ru.inputs['Scale'].default_value = 7; ru.inputs['Detail'].default_value = 6
rampa = nodo(m, 'ShaderNodeMapRange'); rampa.inputs[1].default_value = .3; rampa.inputs[2].default_value = .7; rampa.inputs[3].default_value = .86; rampa.inputs[4].default_value = 1.06
une(m, ru.outputs[0], rampa.inputs[0]); une(m, mezcla(m, t.outputs['Color'], rampa.outputs[0]), bsdf(m).inputs['Base Color'])
fino = nodo(m, 'ShaderNodeTexNoise'); fino.inputs['Scale'].default_value = 1500; r2 = nodo(m, 'ShaderNodeMapRange'); r2.inputs[1].default_value = .25; r2.inputs[2].default_value = .75; r2.inputs[3].default_value = .93; r2.inputs[4].default_value = 1.05
une(m, fino.outputs[0], r2.inputs[0]); une(m, mezcla(m, bsdf(m).inputs['Base Color'].links[0].from_socket, r2.outputs[0]), bsdf(m).inputs['Base Color'])
normal(m, tex(m, os.path.join(PH, 'velour_velvet_nor.jpg'), uvmap(m, 22, 12), 'Non-Color'), 1.0)

m = mat('alfombra', rough=1., sheen=.8, sheen_rough=.6); M['alfombra'] = m
t = tex(m, os.path.join(TEX, 'alfombra.jpg')); une(m, mezcla(m, t.outputs['Color'], (.78, .74, .74)), bsdf(m).inputs['Base Color'])
ru = nodo(m, 'ShaderNodeTexNoise'); ru.inputs['Scale'].default_value = 2600; bp = nodo(m, 'ShaderNodeBump'); bp.inputs['Strength'].default_value = .5; bp.inputs['Distance'].default_value = .004
une(m, ru.outputs[0], bp.inputs['Height']); une(m, bp.outputs[0], bsdf(m).inputs['Normal'])

def mat_img(name, archivo, emit=0., **kw):
    if name in M: return M[name]
    m = mat(name, **kw); t = tex(m, os.path.join(TEX, archivo), ext='EXTEND'); une(m, t.outputs['Color'], bsdf(m).inputs['Base Color'])
    if emit: une(m, t.outputs['Color'], bsdf(m).inputs[[n for n in ALIAS['emit'] if n in bsdf(m).inputs][0]]); P(bsdf(m), emit_s=emit)
    M[name] = m; return m
def luz_mat(name, color, fuerza):
    if name not in M: M[name] = mat(name, color=(0, 0, 0), emit=color, emit_s=fuerza)
    return M[name]

# ------------------------------------------------------------------ geometría
def obj(name, bm, mats, c, liso=True, uv=True):
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces); me = bpy.data.meshes.new(name); bm.to_mesh(me); bm.free()
    for mm in (mats if isinstance(mats, (list, tuple)) else [mats]): me.materials.append(mm)
    if liso is not None:
        for p in me.polygons: p.use_smooth = liso
    o = bpy.data.objects.new(name, me); c.objects.link(o); return o
def mod(o, tipo, **kw):
    md = o.modifiers.new(tipo, tipo)
    for k, v in kw.items(): setattr(md, k, v)
    return md
def suave(o, ang=40):
    """bordes vivos donde el ángulo es grande, liso en lo demás"""
    try: mod(o, 'WEIGHTED_NORMAL', keep_sharp=True)
    except Exception: pass
    return o
def caja(name, x, y, z, w, d, h, m, c, bisel=.004, rot=0., uvs=1.):
    """caja centrada en (x, y) que va de z a z+h"""
    bm = bmesh.new(); bmesh.ops.create_cube(bm, size=1, calc_uvs=True); bmesh.ops.scale(bm, vec=(w, d, h), verts=bm.verts)
    uvl = bm.loops.layers.uv.verify()
    for f in bm.faces:                         # UV por tamaño real para que la veta no se estire
        n = f.normal; ax = 0 if abs(n.x) > .5 else 1 if abs(n.y) > .5 else 2
        for l in f.loops:
            p = l.vert.co; q = [p.y, p.z] if ax == 0 else [p.x, p.z] if ax == 1 else [p.x, p.y]; l[uvl].uv = (q[1] * uvs, q[0] * uvs)
    o = obj(name, bm, m, c, liso=False); o.location = (x, y, z + h / 2); o.rotation_euler.z = rot
    if bisel: mod(o, 'BEVEL', width=bisel, segments=3, limit_method='ANGLE'); [setattr(p, 'use_smooth', True) for p in o.data.polygons]; suave(o)
    return o
def contorno(d=0., n=96, rc=.06):
    """borde de la mesa visto desde arriba, metido d metros hacia dentro"""
    a, b, yd, r = AX - d, BZ - d, YD - d, max(.006, rc - d); p = [(a, 0.)]
    p += [(a - r + r * math.cos(i / 6 * PI / 2), yd - r + r * math.sin(i / 6 * PI / 2)) for i in range(7)]
    p += [(-a + r + r * math.cos(PI / 2 + i / 6 * PI / 2), yd - r + r * math.sin(PI / 2 + i / 6 * PI / 2)) for i in range(7)]
    p.append((-a, 0.)); p += [(a * math.cos(PI + i / n * PI), b * math.sin(PI + i / n * PI)) for i in range(1, n)]; return p
def prisma(name, pts, z0, z1, m, c, uv_pano=False, k=1.6, tapas='ambas'):
    bm = bmesh.new(); uvl = bm.loops.layers.uv.verify(); lo = [bm.verts.new((x, y, z0)) for x, y in pts]; hi = [bm.verts.new((x, y, z1)) for x, y in pts]; n = len(pts); per = [0.]
    for i in range(n): per.append(per[-1] + math.dist(pts[i], pts[(i + 1) % n]))
    for i in range(n):
        f = bm.faces.new((lo[i], lo[(i + 1) % n], hi[(i + 1) % n], hi[i]))
        off = int(per[i] / 1.15) * 4.
        for l, (u, v) in zip(f.loops, ((per[i], z0), (per[i + 1], z0), (per[i + 1], z1), (per[i], z1))): l[uvl].uv = (v * k, (u + off) * k)
    for vs in {'ambas': (hi, lo[::-1]), 'arriba': (hi,), 'ninguna': ()}[tapas]:
        f = bm.faces.new(vs)
        for l in f.loops:
            x, y = l.vert.co.x, l.vert.co.y; l[uvl].uv = ((x + AX) / (2 * AX), 1 - (YD - y) / (YD + BZ)) if uv_pano else (y * k, x * k)
    for f in bm.faces: f.smooth = len(f.verts) == 4
    for e in bm.edges: e.smooth = all(len(f.verts) == 4 for f in e.link_faces)
    bmesh.ops.triangulate(bm, faces=[f for f in bm.faces if len(f.verts) > 4]); o = obj(name, bm, m, c, liso=None)
    try: o.data.use_auto_smooth = True
    except Exception: pass
    return o

def anillo(name, fuera, dentro, z, m, c, k=1.6):
    """franja plana entre dos contornos: el canto que sí se ve, sin la tapa escondida debajo"""
    bm = bmesh.new(); uvl = bm.loops.layers.uv.verify(); a = [bm.verts.new((x, y, z)) for x, y in fuera]; b = [bm.verts.new((x, y, z)) for x, y in dentro]; n = len(a)
    per = [0.]
    for i in range(n): per.append(per[-1] + math.dist(fuera[i], fuera[(i + 1) % n]))
    for i in range(n):
        f = bm.faces.new((a[i], a[(i + 1) % n], b[(i + 1) % n], b[i])); off = int(per[i] / 1.15) * 4.; w = math.dist(fuera[i], dentro[i])
        for l, (u, v) in zip(f.loops, ((per[i], 0), (per[i + 1], 0), (per[i + 1], w), (per[i], w))): l[uvl].uv = (v * k, (u + off) * k)
    return obj(name, bm, m, c, liso=False)
def mesa():
    c = MESA
    prisma('faldon', contorno(0), .80, .9265, M['madera'], c, tapas='ninguna'); anillo('faldon_canto', contorno(0), contorno(.018), .9265, M['madera'], c)
    prisma('moldura', contorno(-.012), .792, .812, M['madera_osc'], c, tapas='ninguna'); anillo('moldura_canto', contorno(-.012), contorno(.002), .812, M['madera_osc'], c)
    prisma('moldura2', contorno(-.006), .812, .822, M['laton'], c, tapas='ninguna'); anillo('moldura2_canto', contorno(-.006), contorno(.002), .822, M['laton'], c)
    prisma('pano', contorno(.012), .925, YF, M['pano'], c, uv_pano=True, tapas='arriba')
    # descansabrazos acolchado: un perfil barrido por el lado de los jugadores
    d, n, yfin = .062, 140, .15; a, b = AX - d, BZ - d
    cam = [(a, yfin), (a, yfin * .66), (a, yfin * .33)] + [(a * math.cos(2 * PI - i / n * PI), b * math.sin(2 * PI - i / n * PI)) for i in range(n + 1)] + [(-a, yfin * .33), (-a, yfin * .66), (-a, yfin)]
    perf = [(-.068, .921), (-.071, .945), (-.063, .968), (-.043, .984), (-.013, .991), (.02, .990), (.048, .981), (.067, .963), (.075, .937), (.074, .906), (.065, .880), (.046, .869), (.0, .868), (-.035, .895)]
    bm = bmesh.new(); uvl = bm.loops.layers.uv.verify(); an = []; L = [0.]
    for i in range(len(cam)):
        p0, p1 = cam[max(0, i - 1)], cam[min(len(cam) - 1, i + 1)]; tx, ty = p1[0] - p0[0], p1[1] - p0[1]; q = math.hypot(tx, ty); nx, ny = -ty / q, tx / q
        an.append([bm.verts.new((cam[i][0] + nx * pn, cam[i][1] + ny * pn, pz)) for pn, pz in perf])
        if i: L.append(L[-1] + math.dist(cam[i], cam[i - 1]))
    k = len(perf)
    for i in range(len(cam) - 1):
        for j in range(k):
            f = bm.faces.new((an[i][j], an[i][(j + 1) % k], an[i + 1][(j + 1) % k], an[i + 1][j]))
            for l, (u, v) in zip(f.loops, ((L[i], j), (L[i], j + 1), (L[i + 1], j + 1), (L[i + 1], j))): l[uvl].uv = (u + (i // 30) * 4., v / k * .33)
    bm.faces.new(an[0][::-1]); bm.faces.new(an[-1])
    o = obj('descansabrazos', bm, M['cuero'], c); mod(o, 'SUBSURF', levels=2, render_levels=2)
    # base: dos pedestales con zócalo y un panel al frente
    for sx in (-1, 1):
        caja('pedestal', sx * .56, -.16, .09, .30, .52, .71, M['madera'], c, bisel=.012); caja('zocalo', sx * .56, -.16, 0, .36, .58, .09, M['negro'], c, bisel=.006); caja('zocalo_l', sx * .56, -.16, .09, .345, .565, .012, M['laton'], c, bisel=.003)
    caja('panel', 0, -.36, .14, .86, .03, .66, M['madera_osc'], c, bisel=.004)
    # bandeja de fichas del dealer: marco de aluminio hundido en el paño, canales y filas de fichas de canto
    x0, x1, y0, y1, zb = -.335, .335, -.005, .215, .912
    caja('bandeja_piso', 0, (y0 + y1) / 2, zb - .006, x1 - x0, y1 - y0, .006, M['aluminio'], c, bisel=0)
    for (x, y, w, dd) in ((0, y0, x1 - x0, .008), (0, y1, x1 - x0, .008), (x0, (y0 + y1) / 2, .008, y1 - y0), (x1, (y0 + y1) / 2, .008, y1 - y0)): caja('bandeja_marco', x, y, zb - .006, w, dd, .038, M['aluminio'], c, bisel=.002)
    filas = ['1', '1', '5', '5', '5', '25', '25', '100', '100', '500']; paso = (x1 - x0 - .016) / len(filas)
    for i, den in enumerate(filas):
        x = x0 + .008 + paso * (i + .5)
        if i: caja('bandeja_div', x - paso / 2, (y0 + y1) / 2, zb, .003, y1 - y0 - .008, .013, M['aluminio'], c, bisel=0)
        n = random.randint(26, 54); largo = n * GF; yb = y1 - .008; fila(den, n, x, yb - largo, yb, zb + RF + .0008, c)
    zapato(c); descarte(c); letrero(c)

# ------------------------------------------------------------------ fichas y cartas (mismas medidas que el juego)
RF, GF, CW, CH = .0195, .0033, .089, .125
MALLA = {}
def malla_ficha():
    if 'ficha' in MALLA: return MALLA['ficha']
    bm = bmesh.new(); uvl = bm.loops.layers.uv.verify(); seg = 48; bis = .0007; an = [(RF - bis * 1.4, 0.), (RF, bis), (RF, GF - bis), (RF - bis * 1.4, GF)]
    vs = [[bm.verts.new((r * math.cos(2 * PI * i / seg), r * math.sin(2 * PI * i / seg), z)) for i in range(seg)] for r, z in an]
    cara = lambda v: (.25 + v.co.x / RF * .25, .25 + v.co.y / RF * .25)
    for ring, inv in ((vs[0], True), (vs[3], False)):
        f = bm.faces.new(ring[::-1] if inv else ring)
        for l in f.loops: l[uvl].uv = cara(l.vert)
    vv = [.5, .56, .94, 1.]
    for j in range(3):
        for i in range(seg):
            f = bm.faces.new((vs[j][i], vs[j][(i + 1) % seg], vs[j + 1][(i + 1) % seg], vs[j + 1][i]))
            for l, (u, v) in zip(f.loops, ((i / seg, vv[j]), ((i + 1) / seg, vv[j]), ((i + 1) / seg, vv[j + 1]), (i / seg, vv[j + 1]))): l[uvl].uv = (u, v)
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces); me = bpy.data.meshes.new('ficha'); bm.to_mesh(me); bm.free()
    for p in me.polygons: p.use_smooth = len(p.vertices) == 4
    MALLA['ficha'] = me; return me
def ficha(den, x, y, z, c, rot=None, eje=None):
    base = malla_ficha(); key = 'ficha' + den
    if key not in MALLA: me = base.copy(); me.materials.append(mat_img('m_ficha' + den, f'ficha_{den}.png', rough=.5)); MALLA[key] = me
    o = bpy.data.objects.new('ficha' + den, MALLA[key]); c.objects.link(o); o.location = (x, y, z); o.rotation_euler = eje or (0, 0, random.uniform(0, 6.28) if rot is None else rot); return o
def pila(den, n, x, y, c, z=YF):
    for i in range(n): ficha(den, x + random.gauss(0, .0005), y + random.gauss(0, .0005), z + i * (GF + .00006), c)
def fila(den, n, x, ya, yb, z, c):
    """fichas de canto dentro de la bandeja: un cilindro con el canto repetido y una ficha de tapa"""
    bm = bmesh.new(); uvl = bm.loops.layers.uv.verify(); uvh = bm.loops.layers.uv.new('horneado'); seg = 40; largo = yb - ya - GF
    a = [bm.verts.new((RF * math.cos(2 * PI * i / seg), 0, RF * math.sin(2 * PI * i / seg))) for i in range(seg)]; b = [bm.verts.new((v.co.x, largo, v.co.z)) for v in a]
    for i in range(seg):
        f = bm.faces.new((a[i], a[(i + 1) % seg], b[(i + 1) % seg], b[i]))
        for l, (u, v) in zip(f.loops, ((i / seg, 0), ((i + 1) / seg, 0), ((i + 1) / seg, n - 1), (i / seg, n - 1))): l[uvl].uv = (u, v); l[uvh].uv = (u * 2 * PI * RF, v / max(1, n - 1) * largo)
    key = 'm_canto' + den
    if key not in M:
        mm = mat(key, rough=.5); t = tex(mm, os.path.join(TEX, f'ficha_{den}_canto.png')); une(mm, t.outputs['Color'], bsdf(mm).inputs['Base Color']); M[key] = mm
    o = obj('fila' + den, bm, M[key], c); o.location = (x, ya + GF, z); ficha(den, x, ya + GF, z, c, eje=(PI / 2, random.uniform(0, 6), 0))
def carta(nombre, x, y, z, rot, c, abajo=False, grosor=.0003, n=1):
    """carta con esquinas redondas; abajo=True la deja boca abajo. n>1 hace un mazo"""
    bm = bmesh.new(); uvl = bm.loops.layers.uv.verify(); r = .0042; h = grosor * n; pts = []
    for cx, cy, a0 in ((CW / 2 - r, CH / 2 - r, 0), (-CW / 2 + r, CH / 2 - r, PI / 2), (-CW / 2 + r, -CH / 2 + r, PI), (CW / 2 - r, -CH / 2 + r, 1.5 * PI)):
        pts += [(cx + r * math.cos(a0 + i / 5 * PI / 2), cy + r * math.sin(a0 + i / 5 * PI / 2)) for i in range(6)]
    lo = [bm.verts.new((px, py, 0)) for px, py in pts]; hi = [bm.verts.new((px, py, h)) for px, py in pts]; k = len(pts)
    f = bm.faces.new(hi); f.material_index = 0
    for l in f.loops: l[uvl].uv = (l.vert.co.x / CW + .5, l.vert.co.y / CH + .5)
    f = bm.faces.new(lo[::-1]); f.material_index = 1
    for l in f.loops: l[uvl].uv = (.5 - l.vert.co.x / CW, l.vert.co.y / CH + .5)
    for i in range(k): f = bm.faces.new((lo[i], lo[(i + 1) % k], hi[(i + 1) % k], hi[i])); f.material_index = 2
    cara = mat_img('m_' + nombre, f'carta_{nombre}.png', rough=.32, coat=.35, coat_rough=.15); rev = mat_img('m_reverso', 'carta_reverso.png', rough=.32, coat=.35, coat_rough=.15)
    o = obj('carta_' + nombre, bm, [rev, cara, M['blanco']] if abajo else [cara, rev, M['blanco']], c, liso=False); o.location = (x, y, z); o.rotation_euler.z = rot; return o

def zapato(c):
    """zapato de reparto: cuerpo negro, tapa de acrílico rojo y una carta asomando"""
    bm = bmesh.new(); w = .05; perf = [(0, 0), (.25, 0), (.25, .105), (.09, .105), (0, .042)]
    a = [bm.verts.new((px, -w, pz)) for px, pz in perf]; b = [bm.verts.new((px, w, pz)) for px, pz in perf]; k = len(perf)
    bm.faces.new(a[::-1]); bm.faces.new(b)
    for i in range(k): bm.faces.new((a[i], a[(i + 1) % k], b[(i + 1) % k], b[i]))
    o = obj('zapato', bm, M['negro'], c, liso=False); mod(o, 'BEVEL', width=.006, segments=4, limit_method='ANGLE'); [setattr(p, 'use_smooth', True) for p in o.data.polygons]; suave(o)
    R = Matrix.Translation((.565, .02, YF)) @ Matrix.Rotation(.42, 4, 'Z'); o.matrix_world = R
    t = caja('zapato_tapa', 0, 0, 0, .19, .088, .004, M['acrilico'], c, bisel=.001); t.matrix_world = R @ Matrix.Translation((.165, 0, .107))
    t = caja('zapato_boca', 0, 0, 0, .004, .088, .05, M['acrilico'], c, bisel=.001); t.matrix_world = R @ Matrix.Translation((.05, 0, .05)) @ Matrix.Rotation(-.62, 4, 'Y')
    k = carta('reverso', 0, 0, 0, 0, c); k.matrix_world = R @ Matrix.Translation((.012, 0, .02)) @ Matrix.Rotation(PI / 2, 4, 'Z') @ Matrix.Rotation(.62, 4, 'X')
def descarte(c):
    R = Matrix.Translation((-.60, .075, YF)) @ Matrix.Rotation(-.3, 4, 'Z')
    for (x, y, z, w, d, h) in ((0, 0, 0, .105, .14, .005), (0, .0675, 0, .105, .005, .06), (-.05, 0, 0, .005, .14, .035)):
        o = caja('descarte', x, y, z, w, d, h, M['acrilico'], c, bisel=.0012); o.matrix_world = R @ Matrix.Translation((x, y, z + h / 2))
    k = carta('reverso', 0, 0, 0, 0, c, n=70); k.matrix_world = R @ Matrix.Translation((.004, -.002, .0052))
def letrero(c):
    bm = bmesh.new(); bmesh.ops.create_cone(bm, cap_ends=True, segments=20, radius1=.006, radius2=.006, depth=.13, calc_uvs=True); o = obj('letrero_poste', bm, M['laton'], c); o.location = (-.93, .17, YF + .065)
    bm = bmesh.new(); bmesh.ops.create_cone(bm, cap_ends=True, segments=28, radius1=.03, radius2=.026, depth=.008, calc_uvs=True); o = obj('letrero_base', bm, M['laton'], c); o.location = (-.93, .17, YF + .004)
    bm = bmesh.new(); uvl = bm.loops.layers.uv.verify(); w, h = .105, .148; vs = [bm.verts.new(p) for p in ((-w / 2, 0, 0), (w / 2, 0, 0), (w / 2, 0, h), (-w / 2, 0, h))]; f = bm.faces.new(vs)
    for l, uv in zip(f.loops, ((0, 0), (1, 0), (1, 1), (0, 1))): l[uvl].uv = uv
    o = obj('letrero', bm, mat_img('m_letrero', 'letrero.png', rough=.12, coat=1., coat_rough=.03), c, liso=False); mod(o, 'SOLIDIFY', thickness=.005, offset=1)
    o.matrix_world = Matrix.Translation((-.93, .165, YF + .10)) @ Matrix.Rotation(.25, 4, 'Z') @ Matrix.Rotation(-.22, 4, 'X')

def silla(x, y, rot, c):
    """taburete alto de casino: asiento y respaldo de cuero, columna y aro de cromo"""
    R = Matrix.Translation((x, y, 0)) @ Matrix.Rotation(rot, 4, 'Z'); partes = []
    def cil(name, r0, r1, h, z, m, seg=32, bis=0.):
        bm = bmesh.new(); bmesh.ops.create_cone(bm, cap_ends=True, segments=seg, radius1=r0, radius2=r1, depth=h); o = obj(name, bm, m, c)
        if bis: mod(o, 'BEVEL', width=bis, segments=4, limit_method='ANGLE'); suave(o)
        o.matrix_world = R @ Matrix.Translation((0, 0, z + h / 2)); return o
    cil('silla_base', .23, .2, .028, 0, M['cromo'], bis=.008); cil('silla_col', .028, .028, .58, .028, M['cromo']); cil('silla_placa', .12, .15, .02, .6, M['negro'])
    o = cil('silla_asiento', .205, .215, .085, .62, M['cuero_rojo'], seg=40, bis=.03)
    bm = bmesh.new(); n1, n2, R1, r1 = 48, 12, .19, .011
    vs = [[bm.verts.new(((R1 + r1 * math.cos(2 * PI * j / n2)) * math.cos(2 * PI * i / n1), (R1 + r1 * math.cos(2 * PI * j / n2)) * math.sin(2 * PI * i / n1), r1 * math.sin(2 * PI * j / n2))) for j in range(n2)] for i in range(n1)]
    for i in range(n1):
        for j in range(n2): bm.faces.new((vs[i][j], vs[(i + 1) % n1][j], vs[(i + 1) % n1][(j + 1) % n2], vs[i][(j + 1) % n2]))
    o = obj('silla_aro', bm, M['cromo'], c); o.matrix_world = R @ Matrix.Translation((0, 0, .27))
    for a in (0, 2.1, 4.2): t = caja('silla_rayo', 0, 0, 0, .17, .014, .012, M['cromo'], c, bisel=.002); t.matrix_world = R @ Matrix.Rotation(a, 4, 'Z') @ Matrix.Translation((.105, 0, .27))
    # respaldo curvo
    bm = bmesh.new(); uvl = bm.loops.layers.uv.verify(); seg = 14; r0, r1 = .215, .255
    filas_ = []
    for j, (z, dr) in enumerate(((.80, 0.), (.87, .012), (.96, .02), (1.03, .012))):
        fila_ = []
        for i in range(seg + 1):
            a = -PI / 2 - .85 + 1.7 * i / seg; fila_.append((bm.verts.new(((r0 + dr * .2) * math.cos(a), (r0 + dr * .2) * math.sin(a), z)), bm.verts.new(((r1 + dr) * math.cos(a), (r1 + dr) * math.sin(a), z))))
        filas_.append(fila_)
    for j in range(3):
        for i in range(seg):
            for s in (0, 1):
                q = (filas_[j][i][s], filas_[j][i + 1][s], filas_[j + 1][i + 1][s], filas_[j + 1][i][s]); f = bm.faces.new(q)
                for l in f.loops: l[uvl].uv = (math.atan2(l.vert.co.y, l.vert.co.x) * .3, l.vert.co.z)
    for j in (0, 3):
        for i in range(seg): bm.faces.new((filas_[j][i][0], filas_[j][i + 1][0], filas_[j][i + 1][1], filas_[j][i][1]))
    for i in (0, seg):
        for j in range(3): bm.faces.new((filas_[j][i][0], filas_[j + 1][i][0], filas_[j + 1][i][1], filas_[j][i][1]))
    o = obj('silla_respaldo', bm, M['cuero_rojo'], c); mod(o, 'SUBSURF', levels=2, render_levels=2); o.matrix_world = R
    for sx in (-1, 1): t = caja('silla_sop', 0, 0, 0, .03, .012, .2, M['cromo'], c, bisel=.003); t.matrix_world = R @ Matrix.Translation((sx * .1, -.215, .70)) @ Matrix.Rotation(.12, 4, 'X')

mesa()
ASIENTOS = [(math.sin((i - 2) * .55) * 1.45, -(-.1 + math.cos((i - 2) * .55) * 1.5), (i - 2) * .55) for i in range(5)]
SILLA_C = []
for i, (x, y, r) in enumerate(ASIENTOS):
    antes = set(SILLAS.objects); silla(x, y, r, SILLAS)
    if i == 2: SILLA_C = [o for o in SILLAS.objects if o not in antes]      # el banco de en medio es el que se hornea para el juego

# ------------------------------------------------------------------ la mano en juego (la misma de la captura del juego)
Y0 = YF + .0004
carta('Qc', -.055, .15 * -1 + 0, Y0, 0, MANO); carta('reverso', .045, -.15, Y0 + .0003, 0, MANO, abajo=False)
carta('8d', 0, -.44, Y0, .03, MANO); carta('10t', .024, -.41, Y0 + .0004, -.04, MANO)
ficha('25', 0, -.62, YF, MANO); pila('100', 8, -.047, -.765, MANO); pila('25', 7, 0, -.765, MANO); pila('5', 5, .047, -.765, MANO)
t = PI * (.12 + 4 * .19); vx, vy = math.cos(t) * .74, -math.sin(t) * .62           # vecino de la izquierda
carta('Jp', vx + .105, vy + .15, Y0, -.62, MANO); carta('6c', vx + .135, vy + .135, Y0 + .0004, -.66, MANO)
pila('5', 2, vx, vy, MANO); pila('25', 4, vx - .13, vy - .05, MANO); pila('5', 9, vx - .085, vy - .075, MANO)

def vaso(name, x, y, r, h, m, c, pared=.003, fondo=.008, liquido=None):
    bm = bmesh.new(); seg = 40; perf = [(0, 0), (r * .94, 0), (r, h), (r - pared, h), (r * .94 - pared, fondo), (0, fondo)]
    vs = [[bm.verts.new((pr * math.cos(2 * PI * i / seg), pr * math.sin(2 * PI * i / seg), pz)) for i in range(seg)] if pr else [bm.verts.new((0, 0, pz))] for pr, pz in perf]
    for j in range(len(perf) - 1):
        a, b = vs[j], vs[j + 1]
        for i in range(seg):
            q = [a[i % len(a)], a[(i + 1) % len(a)], b[(i + 1) % len(b)], b[i % len(b)]]; q = [v for k, v in enumerate(q) if v not in q[:k]]; bm.faces.new(q)
    o = obj(name, bm, m, c); o.location = (x, y, YF)
    if liquido:
        bm = bmesh.new(); bmesh.ops.create_cone(bm, cap_ends=True, segments=seg, radius1=r * .94 - pared - .0002, radius2=r - pared - .0004, depth=h * .55); o = obj(name + '_liq', bm, liquido, c); o.location = (x, y, YF + fondo + h * .275 + .0002)
vaso('cenicero', -.42, -.68, .055, .028, M['ambar'], MANO, pared=.008, fondo=.01)
caja('servilleta', .78, -.36, YF, .11, .11, .0012, M['servilleta'], MANO, bisel=0, rot=.5); vaso('vaso', .78, -.36, .037, .095, M['vidrio'], MANO, liquido=M['trago']); bpy.data.objects['vaso'].location.z += .0012; bpy.data.objects['vaso_liq'].location.z += .0012

# ------------------------------------------------------------------ la sala
def plano(name, x, y, z, w, d, m, c, rot=(0, 0, 0), k=1.):
    bm = bmesh.new(); uvl = bm.loops.layers.uv.verify(); vs = [bm.verts.new(p) for p in ((-w / 2, -d / 2, 0), (w / 2, -d / 2, 0), (w / 2, d / 2, 0), (-w / 2, d / 2, 0))]; f = bm.faces.new(vs)
    for l in f.loops: l[uvl].uv = (l.vert.co.x * k, l.vert.co.y * k)
    o = obj(name, bm, m, c, liso=False); o.location = (x, y, z); o.rotation_euler = rot; return o
plano('piso', 0, 4, 0, 44, 44, M['alfombra'], SALA, k=1 / 2.4); plano('techo', 0, 4, 4.3, 44, 44, M['techo'], SALA, rot=(PI, 0, 0))
for (x, y, w, rz) in ((0, 22, 44, 0), (0, -9, 44, 0), (-19, 6, 44, PI / 2), (19, 6, 44, PI / 2)): plano('pared', x, y, 2.15, w, 4.3, M['pared'], SALA, rot=(PI / 2, 0, rz))
for (x, y) in ((-5.2, 5.6), (5.2, 5.6), (-5.2, 12.5), (5.2, 12.5), (-11, 1.5), (11, 1.5)):
    bm = bmesh.new(); bmesh.ops.create_cone(bm, cap_ends=False, segments=40, radius1=.42, radius2=.38, depth=4.3); o = obj('columna', bm, M['columna'], SALA); o.location = (x, y, 2.15)
    caja('columna_base', x, y, 0, 1.0, 1.0, .5, M['columna'], SALA, bisel=.03)
# luces empotradas del techo: se ven y se reflejan, pero la luz la dan los focos de abajo
bm = bmesh.new()
for i in range(-9, 10):
    for j in range(-4, 11):
        if (i + j) % 2: continue
        r = bmesh.ops.create_circle(bm, cap_ends=True, segments=14, radius=.075, matrix=Matrix.Translation((i * 2.0 + (j % 2) * 1.0, j * 1.9, 4.29)))
o = obj('focos_techo', bm, luz_mat('m_foco', (1., .78, .5), 60.), SALA, liso=False); o.visible_diffuse = False
# tragamonedas de rodillos de principios de los 2000, genérica y sin marca: mueble oscuro con molduras de cromo, repisa de
# botones, charola y palanca. Tiene las medidas de la del juego (blender/modelos.py) para que sus vidrios encendidos y sus
# dibujos caigan en su lugar. Ejes: frente hacia -Y. `c` recibe el mueble (lo que se hornea) y `cl` lo que alumbra.
M['maq_mueble'] = mat('maq_mueble', color=(.028, .028, .032), rough=.34, coat=.5, coat_rough=.12); M['maq_perilla'] = mat('maq_perilla', color=(.5, .015, .02), rough=.15, coat=1., coat_rough=.03)
def maquina(c, cl, x0=0., y0=0., luz_c=(1., .72, .45), k=1.3):
    antes = {o.name for o in bpy.data.objects}; cr, al = M['cromo'], M['aluminio']
    def cj(name, x, y, zc, w, d, h, m, bis=.005, rx=0.): o = caja(name, x, y, zc - h / 2, w, d, h, m, c, bisel=bis); o.rotation_euler.x = rx; return o
    def cono(name, r0, r1, h, loc, m, seg=20, rot=(0, 0, 0), cc=None):
        bm = bmesh.new(); bmesh.ops.create_cone(bm, cap_ends=True, segments=seg, radius1=r0, radius2=r1, depth=h); o = obj(name, bm, m, cc or c); o.location = loc; o.rotation_euler = rot; return o
    def tubo(name, a, b, r, m):
        a, b = Vector(a), Vector(b); o = cono(name, r, r, (b - a).length, (a + b) / 2, m, seg=12); o.rotation_euler = (b - a).to_track_quat('Z', 'Y').to_euler(); return o
    # mueble: perfil de lado (y, z) estirado a lo ancho
    pts = [(.3, 0), (-.24, 0), (-.26, .5), (-.44, .62), (-.44, .68), (-.2, .8), (-.1, 1.32), (-.1, 1.62), (.3, 1.62)]; bm = bmesh.new(); n = len(pts)
    a = [bm.verts.new((-.3, y, z)) for y, z in pts]; b = [bm.verts.new((.3, y, z)) for y, z in pts]
    for i in range(n): bm.faces.new((a[i], a[(i + 1) % n], b[(i + 1) % n], b[i]))
    bm.faces.new(a[::-1]); bm.faces.new(b); bmesh.ops.triangulate(bm, faces=[f for f in bm.faces if len(f.verts) > 4]); o = obj('maq_mueble', bm, M['maq_mueble'], c, liso=False)
    mod(o, 'BEVEL', width=.012, segments=3, limit_method='ANGLE', angle_limit=math.radians(25)); [setattr(q, 'use_smooth', True) for q in o.data.polygons]; suave(o)
    for s in (-1, 1):
        cj('maq_lado', s * .312, .03, .81, .024, .5, 1.58, M['negro'], bis=.006)
        cj('maq_mold', s * .285, -.262, .29, .03, .02, .42, cr, bis=.008); cj('maq_mold', s * .285, -.158, 1.0615, .03, .02, .5, cr, bis=.008, rx=-.19); cj('maq_mold', s * .285, -.108, 1.47, .03, .02, .26, cr, bis=.008)
        cj('maq_marco', s * .26, -.262, .28, .02, .024, .36, cr); cj('maq_marco', s * .26, -.108, 1.46, .02, .022, .24, cr)
    for z in (.09, .47): cj('maq_marco', 0, -.262, z, .54, .024, .02, cr)
    for z in (1.33, 1.59): cj('maq_marco', 0, -.108, z, .54, .022, .02, cr)
    cj('maq_rodillos', 0, -.14, 1.05, .5, .03, .36, cr, bis=.006, rx=-.19)                    # marco de los rodillos, echado hacia atrás
    cj('maq_tapa', 0, .1, 1.63, .6, .38, .06, al, bis=.012); cj('maq_zoclo', 0, -.252, .04, .6, .012, .07, cr, bis=.004)
    cj('maq_repisa', 0, -.3207, .7413, .56, .25, .003, al, bis=.001, rx=.4636); cj('maq_borde', 0, -.445, .65, .625, .03, .07, cr, bis=.012); cj('maq_ranura', .24, -.3, .757, .06, .1, .014, cr, bis=.004, rx=.4636)
    # corona: aro de cromo y tapa trasera
    bm = bmesh.new(); R1, r1, n1s, n2s = .262, .014, 40, 8; an = [[bm.verts.new(((R1 + r1 * math.cos(j / n2s * 2 * PI)) * math.cos(i / n1s * 2 * PI), (R1 + r1 * math.cos(j / n2s * 2 * PI)) * math.sin(i / n1s * 2 * PI), r1 * math.sin(j / n2s * 2 * PI))) for j in range(n2s)] for i in range(n1s)]
    for i in range(n1s):
        for j in range(n2s): bm.faces.new((an[i][j], an[(i + 1) % n1s][j], an[(i + 1) % n1s][(j + 1) % n2s], an[i][(j + 1) % n2s]))
    o = obj('maq_aro', bm, cr, c); o.location = (0, -.128, 1.62); o.rotation_euler.x = PI / 2
    cono('maq_corona_atras', .262, .262, .03, (0, -.085, 1.62), M['negro'], seg=40, rot=(PI / 2, 0, 0))
    # vela: poste y tapa
    cono('maq_poste', .012, .012, .2, (0, .02, 1.76), cr, seg=10); cono('maq_poste_base', .04, .034, .014, (0, .02, 1.667), cr); cono('maq_vela_tapa', .034, .03, .012, (0, .02, 1.996), cr)
    # charola de monedas
    perf = [(0, .02), (.12, 0), (.17, .05), (.18, .09), (.165, .09), (.13, .04), (0, .035)]; bm = bmesh.new(); seg = 24
    an = [[bm.verts.new((r * math.cos(j / seg * 2 * PI) * 1.25, r * math.sin(j / seg * 2 * PI) * .7, h)) for j in range(seg)] if r > 1e-6 else [bm.verts.new((0, 0, h))] for r, h in perf]
    for p_, q_ in zip(an, an[1:]):
        for j in range(seg):
            if len(p_) == 1: bm.faces.new((p_[0], q_[j], q_[(j + 1) % seg]))
            elif len(q_) == 1: bm.faces.new((p_[j], p_[(j + 1) % seg], q_[0]))
            else: bm.faces.new((p_[j], p_[(j + 1) % seg], q_[(j + 1) % seg], q_[j]))
    o = obj('maq_charola', bm, cr, c); o.location = (0, -.36, .5)
    # palanca
    cono('maq_eje', .045, .045, .05, (.335, -.02, .78), cr, rot=(0, PI / 2, 0)); tubo('maq_brazo', (.37, -.02, .78), (.385, -.05, .95), .015, cr); tubo('maq_brazo', (.385, -.05, .95), (.385, -.02, 1.2), .013, cr)
    bm = bmesh.new(); bmesh.ops.create_uvsphere(bm, u_segments=16, v_segments=10, radius=.042); o = obj('maq_perilla', bm, M['maq_perilla'], c); o.location = (.385, -.02, 1.23)
    # lo que alumbra: vidrios, botones y vela (en el juego son piezas aparte, con su dibujo y su brillo)
    lm = luz_mat('m_maq_%.2f_%.2f_%.2f' % tuple(luz_c), luz_c, k)
    plano('maq_v_panza', 0, -.2655, .28, .49, .35, lm, cl, rot=(PI / 2, 0, 0)); plano('maq_v_rodillos', 0, -.158, 1.05, .44, .3, luz_mat('m_maq_rod', (1., .93, .8), k), cl, rot=(PI / 2 - .19, 0, 0)); plano('maq_v_marq', 0, -.112, 1.46, .49, .23, lm, cl, rot=(PI / 2, 0, 0))
    bm = bmesh.new(); bmesh.ops.create_circle(bm, cap_ends=True, segments=32, radius=.25); o = obj('maq_v_corona', bm, lm, cl, liso=False); o.location = (0, -.139, 1.62); o.rotation_euler.x = PI / 2
    for i, q in enumerate(((1., .08, .08), (1., .55, .08), (1., 1., 1.), (.1, .4, 1.), (.1, .9, .3))): cono('maq_boton', .03, .027, .025, (-.18 + i * .09, -.335, .7175), luz_mat('m_maq_b%d' % i, q, 2.), seg=12, cc=cl)
    cono('maq_vela', .03, .03, .07, (0, .02, 1.895), luz_mat('m_maq_vela1', (1., .8, .2), 3.), seg=12, cc=cl); cono('maq_vela', .032, .032, .06, (0, .02, 1.96), luz_mat('m_maq_vela2', (1., .1, .12), 3.), seg=12, cc=cl)
    nuevos = [o for o in bpy.data.objects if o.name not in antes]; B = [o for o in nuevos if o.data.materials[0].name.startswith('m_maq')]; A = [o for o in nuevos if o not in B]
    for o in nuevos: o.location.x += x0; o.location.y += y0
    return A, B
MAQ = col('maquina'); MAQ_L = [col('maquina_luz%d' % i) for i in range(4)]; NADA = col('maquina_nada')        # 4 juegos de vidrios de distinto color sobre el mismo mueble
for i, q in enumerate(((1., .72, .45), (.35, .6, 1.), (1., .3, .25), (.4, 1., .55))): maquina(MAQ if i == 0 else NADA, MAQ_L[i], luz_c=q)
MAQ_XY = (2.76, 12.4)                                    # la que se hornea: una de verdad, en su fila, con vecinas a los lados
MAQ_R, MAQ_RL = maquina(SALA, SALA, *MAQ_XY)
def inst(c, x, y, rz, name):
    e = bpy.data.objects.new(name, None); e.instance_type = 'COLLECTION'; e.instance_collection = c; e.location = (x, y, 0); e.rotation_euler.z = rz; SALA.objects.link(e); return e
for (x, y, rz) in ((3.4, 0, 0), (-3.4, 0, 0), (0, 3.5, PI), (3.4, 3.5, PI), (-3.4, 3.5, PI), (6.8, 0, 0), (-6.8, 0, 0), (6.8, 3.5, PI), (-6.8, 3.5, PI)): inst(CONJ, x, y, rz, 'otra_mesa')
for fila_y, rz in ((8.4, 0), (9.6, PI), (12.4, 0), (13.6, PI), (16.4, 0)):
    for i in range(-10, 11):                                   # cada .92 m, como en el juego
        if i in (-6, 0, 6) or (round(i * .92, 2), fila_y) == MAQ_XY: continue
        inst(MAQ, i * .92, fila_y, rz, 'maquina'); inst(random.choice(MAQ_L), i * .92, fila_y, rz, 'maquina_luz')
for sx in (-1, 1):
    for j in range(8): inst(MAQ, sx * 10.4, -4 + j * .92, -sx * PI / 2, 'maquina'); inst(random.choice(MAQ_L), sx * 10.4, -4 + j * .92, -sx * PI / 2, 'maquina_luz')
vl = bpy.context.view_layer
def excluye(lc, name):
    for ch in lc.children:
        if ch.name == name: ch.exclude = True
        excluye(ch, name)
for sc in [MAQ, NADA] + MAQ_L: excluye(vl.layer_collection, sc.name)

KL = float(arg('luz', '.12'))
def luz(name, tipo, x, y, z, w, color=(1., .82, .62), rot=(0, 0, 0), **kw):
    d = bpy.data.lights.new(name, tipo); d.energy = w * KL; d.color = color
    for k, v in kw.items(): setattr(d, k, v)
    o = bpy.data.objects.new(name, d); o.location = (x, y, z); o.rotation_euler = rot; SALA.objects.link(o); return o
for (x, y, w) in ((-.75, -.2, 1500), (0, -.35, 1700), (.75, -.2, 1500), (0, .5, 900)): luz('foco_mesa', 'SPOT', x, y, 4.1, w, spot_size=1.0, spot_blend=.7, shadow_soft_size=.09)
for (x, y) in ((3.4, 0), (-3.4, 0), (0, 3.5), (3.4, 3.5), (-3.4, 3.5), (6.8, 0), (-6.8, 0), (6.8, 3.5), (-6.8, 3.5)): luz('foco_otra', 'SPOT', x, y - .2 if y < 1 else y + .2, 4.1, 2600, spot_size=1.15, spot_blend=.7, shadow_soft_size=.1)
for i in range(-3, 4):
    for j in range(5): luz('foco_sala', 'SPOT', i * 4.2, 8 + j * 2.6, 4.1, 2600, spot_size=1.5, spot_blend=.8, shadow_soft_size=.15)
luz('relleno', 'AREA', 0, -3.2, 3.2, 260, color=(1., .86, .7), rot=(.9, 0, 0), size=3.5)
w = bpy.data.worlds.new('mundo'); S.world = w; w.use_nodes = True; w.node_tree.nodes['Background'].inputs[0].default_value = (.05, .032, .02, 1); w.node_tree.nodes['Background'].inputs[1].default_value = .35

# ------------------------------------------------------------------ la dealer (opcional): --dealer archivo.glb [--pose base|da]
DEALER = None
if arg('dealer'):
    import dealer as DL
    arm, dm = DL.carga(os.path.abspath(arg('dealer')), col('dealer')); arm.location = (0, DL.ADELANTE, 0); bpy.context.view_layer.update()
    DL.aplica(arm, DL.poses(arm)[arg('pose', 'base')]); DEALER = dm

# ------------------------------------------------------------------ cámaras
def camara(name, loc, rot=None, mira=None, lente=None, fov_v=None, foco=1., f=2.8):
    d = bpy.data.cameras.new(name); o = bpy.data.objects.new(name, d); SALA.objects.link(o); o.location = loc; d.sensor_fit = 'VERTICAL'; d.sensor_height = 24
    d.lens = 12 / math.tan(math.radians(fov_v) / 2) if fov_v else lente
    o.rotation_euler = rot if rot else (Vector(mira) - Vector(loc)).to_track_quat('-Z', 'Y').to_euler()
    d.dof.use_dof = True; d.dof.focus_distance = foco; d.dof.aperture_fstop = f; d.clip_start = .05; return o
CAMS = {'asiento': camara('asiento', (0, -1.28, 1.36), rot=(PI / 2 - .29, 0, 0), fov_v=60, foco=1.0, f=2.2),          # la misma vista que tienes sentado en el juego
        'tres': camara('tres', (2.35, -2.95, 2.0), mira=(-.02, -.1, .78), lente=36, foco=3.75, f=3.5),
        'cerca': camara('cerca', (.36, -1.0, 1.25), mira=(.02, -.46, .93), lente=42, foco=.72, f=5.),
        'dealer': camara('dealer', (.42, -.95, 1.42), mira=(0, .42, 1.2), lente=38, foco=1.45, f=4.),
        'lado': camara('lado', (1.9, .35, 1.5), mira=(0, .3, 1.05), lente=40, foco=1.9, f=4.),
        'maquina': camara('maquina', (MAQ_XY[0] - .75, MAQ_XY[1] - 2.15, 1.3), mira=(MAQ_XY[0] + .05, MAQ_XY[1], .92), lente=20, foco=1.9, f=8.)}
S.camera = CAMS[CAM.split(',')[0]]

# ------------------------------------------------------------------ render
S.render.engine = 'CYCLES'; cy = S.cycles; cy.samples = SPP; cy.use_adaptive_sampling = True; cy.adaptive_threshold = .012; cy.use_denoising = True
cy.max_bounces = 8; cy.glossy_bounces = 6; cy.transmission_bounces = 8; cy.sample_clamp_indirect = 8.; cy.caustics_reflective = False; cy.caustics_refractive = True
try: cy.use_light_tree = True
except Exception: pass
if DEV == 'GPU':
    pr = bpy.context.preferences.addons['cycles'].preferences
    for tipo in ('OPTIX', 'CUDA'):
        try:
            pr.compute_device_type = tipo; pr.get_devices()
            if any(d.type == tipo for d in pr.devices): break
        except Exception: pass
    for d in pr.devices: d.use = d.type != 'CPU'
    cy.device = 'GPU'; print('GPU:', pr.compute_device_type, [d.name for d in pr.devices if d.use])
    try: cy.denoising_use_gpu = True
    except Exception: pass
S.render.resolution_x, S.render.resolution_y = RES; S.render.resolution_percentage = 100; S.render.image_settings.file_format = 'PNG'
for vt in ('AgX', 'Filmic'):
    try: S.view_settings.view_transform = vt; break
    except Exception: pass
for lk in ('AgX - Medium High Contrast', 'Medium High Contrast', 'None'):
    try: S.view_settings.look = lk; break
    except Exception: pass
S.view_settings.exposure = float(arg('exp', '0'))
tris = 0; dg = bpy.context.evaluated_depsgraph_get()
for o in list(MESA.objects):
    if o.type == 'MESH': e = o.evaluated_get(dg).to_mesh(); tris += sum(len(p.vertices) - 2 for p in e.polygons)
print('mesa:', len(MESA.objects), 'piezas,', tris, 'triángulos')
if arg('blend'): bpy.ops.wm.save_as_mainfile(filepath=os.path.abspath(arg('blend')))
if OUT:
    import time
    for nombre in CAM.split(','):                     # varias cámaras en una sola pasada: --cam asiento,tres,cerca --out foto_{cam}.png
        t1 = time.time(); S.camera = CAMS[nombre]; S.render.filepath = os.path.abspath(OUT.replace('{cam}', nombre)); bpy.ops.render.render(write_still=True); print('render listo', nombre, round(time.time() - t1, 1), 's', flush=True)

# ------------------------------------------------------------------ foto de 360° desde el asiento: --pano foto.png [--pano_res 8192] [--pano_f 5.6]
# Es el fondo que el juego pone al sentarte. La mesa, sus bancos, la mano y la dealer no salen en la foto (en el juego van encima, en vivo),
# pero siguen dando sombra y rebote: los originales se sacan de la vista y se pone una copia que la cámara no ve.
if arg('pano'):
    import time
    t1 = time.time(); excluye(vl.layer_collection, CONJ.name); e = inst(CONJ, 0, 0, 0, 'mesa_sin_camara'); e.visible_camera = False
    for o in list(MANO.objects) + ([DEALER] if DEALER else []): o.visible_camera = False
    d = bpy.data.cameras.new('pano'); d.type = 'PANO'; d.panorama_type = 'EQUIRECTANGULAR'; d.lens = 12 / math.tan(math.radians(30)); d.clip_start = .05
    d.dof.use_dof = True; d.dof.focus_distance = 1.3; d.dof.aperture_fstop = float(arg('pano_f', '5.6'))
    o = bpy.data.objects.new('pano', d); SALA.objects.link(o); o.location = (0, -1.28, 1.36); o.rotation_euler = (PI / 2, 0, 0); S.camera = o
    n = int(arg('pano_res', '8192')); S.render.resolution_x, S.render.resolution_y = n, n // 2; S.render.filepath = os.path.abspath(arg('pano')); bpy.ops.render.render(write_still=True)
    print('pano listo', round(time.time() - t1, 1), 's', flush=True)

# ------------------------------------------------------------------ horneado
# Junta unas piezas en una sola malla, le hace un UV sin traslapes y hornea ahí la luz con todo y color.
# Sale <nombre>_horneada.png y la malla <nombre>_hd.bin/.json en las medidas del juego.
def hornea(nombre, fuente, ocultar=(), org=(0., 0.), res=4096, smart=False, pesos=None, decima=0.):
    import struct, json, time
    from bpy_extras import mesh_utils
    t0 = time.time(); fuente = [o for o in fuente if o.type == 'MESH']
    for o in fuente:
        for md in o.modifiers:
            if md.type == 'SUBSURF': md.levels = md.render_levels = 1
    dg = bpy.context.evaluated_depsgraph_get(); dg.update(); BK = col('horneado_' + nombre); piezas = []
    for o in fuente:
        me = bpy.data.meshes.new_from_object(o.evaluated_get(dg), preserve_all_data_layers=True, depsgraph=dg)
        if not me.uv_layers: me.uv_layers.new(name='UVMap')
        me.uv_layers[0].name = 'UVMap'; me.uv_layers.active = me.uv_layers['UVMap']
        if 'horneado' not in me.uv_layers: me.uv_layers.new(name='horneado')
        n = bpy.data.objects.new('h_' + o.name, me); n.matrix_world = o.matrix_world.copy(); BK.objects.link(n); piezas.append(n)
    for o in list(fuente) + list(ocultar): o.hide_render = True
    for o in vl.objects: o.select_set(False)
    for n in piezas: n.select_set(True)
    vl.objects.active = piezas[0]; bpy.ops.object.join(); H = vl.objects.active; H.name = nombre + '_horneada'; me = H.data
    if decima: md = H.modifiers.new('dec', 'DECIMATE'); md.ratio = decima; bpy.ops.object.modifier_apply(modifier=md.name); me = H.data      # menos triángulos: en el juego hay cientos
    me.uv_layers['UVMap'].active_render = True; me.uv_layers.active = me.uv_layers['horneado']
    bpy.ops.object.mode_set(mode='EDIT'); bpy.ops.mesh.select_all(action='SELECT'); bpy.ops.uv.select_all(action='SELECT')
    if smart: bpy.ops.uv.smart_project(angle_limit=math.radians(66), island_margin=.002)
    bpy.ops.uv.average_islands_scale(); bpy.ops.object.mode_set(mode='OBJECT')
    # más pixeles para lo que se ve de cerca y menos para lo demás
    me = H.data; nombres = [mm.name for mm in me.materials]; me.uv_layers.active = me.uv_layers['horneado']; uvd = me.uv_layers['horneado'].data
    for isla in mesh_utils.mesh_linked_uv_islands(me) if pesos else ():
        k = pesos.get(nombres[me.polygons[isla[0]].material_index], 1.)
        if k == 1.: continue
        ls = [li for pi in isla for li in me.polygons[pi].loop_indices]; ux = sum(uvd[li].uv.x for li in ls) / len(ls); uy = sum(uvd[li].uv.y for li in ls) / len(ls)
        for li in ls: uvd[li].uv = (ux + (uvd[li].uv.x - ux) * k, uy + (uvd[li].uv.y - uy) * k)
    bpy.ops.object.mode_set(mode='EDIT'); bpy.ops.mesh.select_all(action='SELECT'); bpy.ops.uv.select_all(action='SELECT'); bpy.ops.uv.pack_islands(margin=.0012 if res > 2048 else .003, rotate=True); bpy.ops.object.mode_set(mode='OBJECT')
    print('horneado', nombre + ': malla lista,', len(me.polygons), 'caras,', round(time.time() - t0, 1), 's', flush=True)
    im = bpy.data.images.new(nombre + '_horneada', res, res, alpha=False, float_buffer=True); puestos = []
    for mm in me.materials:
        nt = mm.node_tree
        for nd in nt.nodes: nd.select = False
        nd = nt.nodes.new('ShaderNodeTexImage'); nd.image = im; nd.select = True; nt.nodes.active = nd; puestos.append((nt, nd))
    cy.samples = BAKE_SPP; cy.use_adaptive_sampling = False; S.render.bake.margin = 6; S.render.bake.use_clear = True
    S.render.image_settings.file_format = 'PNG'; S.render.image_settings.color_mode = 'RGB'
    for o in vl.objects: o.select_set(False)
    H.select_set(True); vl.objects.active = H
    bpy.ops.object.bake(type='COMBINED'); im.save_render(os.path.join(BAKE, nombre + '_horneada.png'), scene=S); print('horneado', nombre + ': imagen lista,', round(time.time() - t0, 1), 's', flush=True)
    for nt, nd in puestos: nt.nodes.remove(nd)
    # malla para el juego: x igual, y = altura, z = -y de Blender, medida desde `org`; posiciones y UV en enteros de 16 bits
    me.calc_loop_triangles(); uvd = me.uv_layers['horneado'].data; mw = H.matrix_world; mapa = {}; pos = []; uvs = []; idx = []
    for t in me.loop_triangles:
        for li in t.loops:
            vi = me.loops[li].vertex_index; uv = uvd[li].uv; key = (vi, int(round(min(1, max(0, uv.x)) * 65535)), int(round(min(1, max(0, uv.y)) * 65535)))
            if key not in mapa: mapa[key] = len(pos); c = mw @ me.vertices[vi].co; pos.append((c.x - org[0], c.z, -(c.y - org[1]))); uvs.append(key[1:])
            idx.append(mapa[key])
    lo = [min(p[i] for p in pos) for i in range(3)]; hi = [max(p[i] for p in pos) for i in range(3)]
    q = [int(round((p[i] - lo[i]) / (hi[i] - lo[i]) * 65535)) for p in pos for i in range(3)]; q += [0] * (len(q) % 2)      # relleno: los índices de 32 bits empiezan en múltiplo de 4
    with open(os.path.join(BAKE, nombre + '_hd.bin'), 'wb') as f:
        f.write(struct.pack('<%dH' % len(q), *q)); f.write(struct.pack('<%dH' % (len(uvs) * 2), *[v for uv in uvs for v in uv])); f.write(struct.pack('<%dI' % len(idx), *idx))
    json.dump({'verts': len(pos), 'tris': len(idx) // 3, 'min': lo, 'max': hi}, open(os.path.join(BAKE, nombre + '_hd.json'), 'w'))
    print('horneado', nombre + ': exportado', len(pos), 'vértices,', len(idx) // 3, 'triángulos,', round(time.time() - t0, 1), 's', flush=True)
    for o in list(fuente) + list(ocultar): o.hide_render = False
    H.hide_render = True

def hornea_uv(nombre, o, res=2048):
    """hornea la luz sobre el UV que la pieza ya trae (la dealer): no se toca su malla"""
    import time
    t0 = time.time(); im = bpy.data.images.new(nombre + '_horneada', res, res, alpha=False, float_buffer=True); puestos = []
    for mm in o.data.materials:
        nt = mm.node_tree
        for nd in nt.nodes: nd.select = False
        nd = nt.nodes.new('ShaderNodeTexImage'); nd.image = im; nd.select = True; nt.nodes.active = nd; puestos.append((nt, nd))
    cy.samples = BAKE_SPP; cy.use_adaptive_sampling = False; S.render.bake.margin = 8; S.render.bake.use_clear = True
    S.render.image_settings.file_format = 'PNG'; S.render.image_settings.color_mode = 'RGB'
    for q in vl.objects: q.select_set(False)
    o.select_set(True); vl.objects.active = o
    bpy.ops.object.bake(type='COMBINED'); im.save_render(os.path.join(BAKE, nombre + '_horneada.png'), scene=S); print('horneado', nombre + ': imagen lista,', round(time.time() - t0, 1), 's', flush=True)
    for nt, nd in puestos: nt.nodes.remove(nd)

if BAKE:
    os.makedirs(BAKE, exist_ok=True)
    w.node_tree.nodes['Background'].inputs[0].default_value = (.5, .38, .27, 1); w.node_tree.nodes['Background'].inputs[1].default_value = .45      # luz de relleno pareja: en el juego la base no debe quedar negra
    QUE = arg('bake_que', 'mesa').split(',')
    if 'dealer' in QUE and DEALER: hornea_uv('dealer', DEALER, min(BAKE_RES, 2048))
    if 'maquina' in QUE: hornea('maquina', MAQ_R, org=MAQ_XY, res=min(BAKE_RES, 2048), smart=True, decima=float(arg('maq_dec', '.55')), pesos={'maq_mueble': .8, 'negro': .6})
    if 'silla' in QUE: hornea('silla', SILLA_C, org=(ASIENTOS[2][0], ASIENTOS[2][1]), res=min(BAKE_RES, 2048), smart=True, decima=.45)
    if 'mesa' in QUE:      # la mano en juego se esconde para que sus sombras no queden pintadas en el paño
        hornea('mesa', list(MESA.objects), ocultar=list(MANO.objects), res=BAKE_RES, pesos={'pano': 1.5, 'm_letrero': 1.6, 'madera': .6, 'madera_osc': .6, 'negro': .5, 'laton': .7})
