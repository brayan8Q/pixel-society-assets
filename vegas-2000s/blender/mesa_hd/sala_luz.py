"""Hornea la luz del piso de una sala del juego, con la sala de verdad.

La geometría sale del propio juego (posiciones, color y qué brilla; la vuelca una herramienta con Playwright:
objetos con malla, matriz e instancias en <sala>.json + <sala>.bin). Aquí se arma en Blender, se le ponen los focos
del techo (uno bajo cada plafón del juego) y los de las mesas (los mismos de mesa_hd.py), y Cycles calcula cuánta
luz llega a cada punto del piso: charcos de luz bajo las lámparas, sombra de mesas, bancos y máquinas, y el rebote
de color.

Qué cuenta como lámpara: (a) lo que brilla pegado al techo (ojos de buey, focos de los candiles) y (b) los globos que
cuelgan o van en farol (piezas que brillan, redondas y de más de 3 m de alto). Cada una lleva un foco hacia abajo.
Las salas con pocas lámparas (bóvedas de bambú, de vigas o de cielo pintado) se alumbran en el juego sobre todo con
franjas de luz indirecta: para ellas se añade una retícula pareja de focos tenues, con la potencia justa para que el
piso llegue al mismo nivel medio que las demás salas (se mide con dos horneados chiquitos antes del bueno). En el juego: luz del piso = color del piso x este mapa x 0.88 (0.88 = paso de AgX de Blender al revelado
del juego, medido con una rampa de grises).

Uso: blender -b -P sala_luz.py -- --sala DIR/bellagio --out DIR [--res 2048] [--spp 256] [--dev GPU|CPU] [--vista foto.png]
Sale <id>_luz.png (8 bits: raíz de luz/MAX, sin gestión de color) y <id>_luz.json {max, w, d}.
Ejes: juego (x, y, z) -> Blender (x, -z, y).
"""
import bpy, json, math, os, sys
import numpy as np

A = sys.argv[sys.argv.index('--') + 1:] if '--' in sys.argv else []
def arg(k, d=None): return A[A.index('--' + k) + 1] if '--' + k in A else d
SALA, OUT, RES, SPP, DEV = arg('sala'), arg('out', '.'), int(arg('res', '2048')), int(arg('spp', '256')), arg('dev', 'CPU')
W, D, MAXV = 60., 78., 4.            # la sala mide 60 x 78 m; MAXV: luz máxima que se guarda
E_BRILLO, E_ROTULO, E_LIT = float(arg('e_brillo', '1.')), float(arg('e_rotulo', '.9')), float(arg('e_lit', '.6'))
W_TECHO, W_MESA = float(arg('w_techo', '380')), float(arg('w_mesa', '312'))      # vatios de Blender por foco
W_MAX, N_REF, NIVEL = float(arg('w_max', '700')), 126, float(arg('nivel', '.22'))      # tope por lámpara; lámparas de la sala de referencia (Bellagio); luz media del piso que se busca

bpy.ops.wm.read_factory_settings(use_empty=True); S = bpy.context.scene; C = S.collection
meta = json.load(open(SALA + '.json')); raw = open(SALA + '.bin', 'rb').read(); nombre = os.path.basename(SALA)

def mat(name, tipo):
    m = bpy.data.materials.new(name); m.use_nodes = True; nt = m.node_tree; b = nt.nodes['Principled BSDF']; b.inputs['Roughness'].default_value = .85
    if tipo in (0, 1):
        a = nt.nodes.new('ShaderNodeAttribute'); a.attribute_name = 'Col'; a.attribute_type = 'GEOMETRY'
    if tipo == 0:        # pared, columna, mueble: color del juego; lo que el juego pinta muy "encendido" (pantallas de lámpara) alumbra un poco
        nt.links.new(a.outputs['Color'], b.inputs['Base Color']); l = nt.nodes.new('ShaderNodeAttribute'); l.attribute_name = 'lit'; l.attribute_type = 'GEOMETRY'
        r = nt.nodes.new('ShaderNodeMapRange'); r.inputs['From Min'].default_value = .6; r.inputs['From Max'].default_value = 1.; r.inputs['To Min'].default_value = 0.; r.inputs['To Max'].default_value = E_LIT
        nt.links.new(l.outputs['Fac'], r.inputs['Value']); nt.links.new(a.outputs['Color'], b.inputs['Emission Color']); nt.links.new(r.outputs['Result'], b.inputs['Emission Strength'])
    elif tipo == 1:      # lo que brilla en el juego (focos, neón, pantallas): alumbra con su mismo color y fuerza
        b.inputs['Base Color'].default_value = (0, 0, 0, 1); nt.links.new(a.outputs['Color'], b.inputs['Emission Color']); b.inputs['Emission Strength'].default_value = E_BRILLO
    elif tipo == 2:      # rótulos y pantallas con dibujo: luz cálida pareja
        b.inputs['Base Color'].default_value = (0, 0, 0, 1); b.inputs['Emission Color'].default_value = (1., .8, .58, 1); b.inputs['Emission Strength'].default_value = E_ROTULO
    else:                # mesas y bancos ya horneados: solo estorban la luz
        b.inputs['Base Color'].default_value = (.09, .07, .05, 1)
    if tipo in (0, 1, 2) and not arg('nee'): m.cycles.emission_sampling = 'NONE'      # miles de triángulos chiquitos que brillan: que no compitan con los focos al muestrear (menos ruido)
    return m
MATS = {t: mat('m%d' % t, t) for t in range(5)}; MATS[4] = MATS[3]

def f32(off, n): return np.frombuffer(raw, dtype='<f4', count=n, offset=off)
def piezas(V, I):
    """piezas sueltas de una malla (triángulos unidos entre sí) -> (centro, tamaño, área, y mínima) de cada una"""
    _, inv = np.unique(np.round(V, 3), axis=0, return_inverse=True); inv = inv.ravel(); T = inv[I].reshape(-1, 3); p = list(range(int(inv.max()) + 1))
    def raiz(a):
        while p[a] != a: p[a] = p[p[a]]; a = p[a]
        return a
    for a, b, c in T.tolist():
        ra, rb, rc = raiz(a), raiz(b), raiz(c); m = min(ra, rb, rc); p[ra] = p[rb] = p[rc] = m
    tr = np.array([raiz(a) for a in T[:, 0].tolist()]); P = V[I].reshape(-1, 3, 3); ar = .5 * np.linalg.norm(np.cross(P[:, 1] - P[:, 0], P[:, 2] - P[:, 0]), axis=1); out = []
    for u in np.unique(tr):
        s = tr == u; q = P[s].reshape(-1, 3); out.append((q.mean(0), q.max(0) - q.min(0), float(ar[s].sum()), float(q[:, 1].min())))
    return out
nv = 0; PLAF = []; ALTOS = []; GLOBOS = []; MESAS = [(x + math.sin(r) * .55, z + math.cos(r) * .55) for (x, z, r) in meta['asientos']]
for i, o in enumerate(meta['objs']):
    g = meta['geos'][o['g']]; n = g['n']; P = np.c_[f32(g['pos'], n * 3).reshape(n, 3), np.ones(n)]
    I = np.frombuffer(raw, dtype='<u4', count=g['ni'], offset=g['idx']).astype(np.int64) if 'idx' in g else np.arange(n, dtype=np.int64)
    I = I[:len(I) // 3 * 3]; Wm = np.array(o['w']).reshape(4, 4).T
    Ms = [Wm @ m.T for m in f32(o['inst'], o['ni'] * 16).reshape(o['ni'], 4, 4)] if 'inst' in o else [Wm]
    V = np.concatenate([(P @ M.T)[:, :3] for M in Ms]); k = len(Ms)
    if o['t'] == 1 and k == 1:
        PLAF.append(V[V[:, 1] > meta['H'] - .15])          # lo que brilla pegado al techo: los plafones
        GLOBOS += [(c, y0) for c, e, a, y0 in piezas(V, I) if e.min() >= .15 and e.max() <= .8 and a >= .3 and 3. < c[1] <= meta['H'] - .15]      # globos colgantes y de farol
    if o['t'] in (0, 1) and k == 1: ALTOS.append(V[V[:, 1] > 1.8])      # lo que cuelga: para poner cada foco debajo de su pantalla y que no lo tape
    e = P[:, :3].max(0) - P[:, :3].min(0)
    if o['t'] == 0 and 'inst' in o and k <= 12 and max(e[0], e[2]) > 2.2 and .8 < e[1] < 1.4: MESAS += [tuple((M @ np.array([0, 0, 0, 1.]))[[0, 2]]) for M in Ms]      # ruletas y dados
    V = np.c_[V[:, 0], -V[:, 2], V[:, 1]].astype(np.float32)
    F = np.concatenate([I + j * n for j in range(k)]).astype(np.int32); nf = len(F) // 3
    me = bpy.data.meshes.new('g%d' % i); me.vertices.add(len(V)); me.vertices.foreach_set('co', V.ravel()); me.loops.add(len(F)); me.loops.foreach_set('vertex_index', F)
    me.polygons.add(nf); me.polygons.foreach_set('loop_start', np.arange(nf, dtype=np.int32) * 3); me.polygons.foreach_set('loop_total', np.full(nf, 3, dtype=np.int32)); me.update(calc_edges=True); me.validate()
    if o['t'] in (0, 1):
        col = np.tile(f32(g['col'], n * 3).reshape(n, 3), (k, 1)) * np.array(o['c']) if 'col' in g else np.tile(np.array(o['c'], dtype=np.float32), (len(V), 1))
        if o['t'] == 0: col = np.clip(col, 0, .85)
        if len(me.vertices) == len(V):
            a = me.color_attributes.new('Col', 'FLOAT_COLOR', 'POINT'); a.data.foreach_set('color', np.c_[col, np.ones(len(col))].astype(np.float32).ravel())
            l = me.attributes.new('lit', 'FLOAT', 'POINT'); l.data.foreach_set('value', (np.tile(f32(g['lit'], n), k) if 'lit' in g else np.zeros(len(V))).astype(np.float32))
    me.materials.append(MATS[o['t']]); ob = bpy.data.objects.new('g%d' % i, me); C.objects.link(ob); nv += len(V); ob.visible_shadow = o['t'] != 1      # lo que brilla no tapa a su propio foco
print('sala', nombre + ':', len(meta['objs']), 'objetos,', nv, 'vértices', flush=True)

def plano(name, z, m, arriba=True):
    me = bpy.data.meshes.new(name); v = [(-W / 2, -D / 2, z), (W / 2, -D / 2, z), (W / 2, D / 2, z), (-W / 2, D / 2, z)]; me.from_pydata(v, [], [(0, 1, 2, 3) if arriba else (3, 2, 1, 0)])
    uv = me.uv_layers.new(name='UVMap')
    for lp in me.loops: c = me.vertices[lp.vertex_index].co; uv.data[lp.index].uv = (c.x / W + .5, c.y / D + .5)
    me.materials.append(m); o = bpy.data.objects.new(name, me); C.objects.link(o); return o
def liso(name, c):
    m = bpy.data.materials.new(name); m.use_nodes = True; b = m.node_tree.nodes['Principled BSDF']; b.inputs['Base Color'].default_value = (*c, 1); b.inputs['Roughness'].default_value = .9; return m
hexa = lambda h: tuple(((int(h[i:i + 2], 16) / 255) ** 2.2) for i in (1, 3, 5))
PISO = plano('piso', 0., liso('m_piso', hexa(meta['th']['carpet'][0]))); plano('techo', meta['H'] + .08, liso('m_techo', (.3, .26, .22)), arriba=False)

def foco(name, x, z, y, w, cono, r):
    d = bpy.data.lights.new(name, 'SPOT'); d.energy = w; d.color = (1., .82, .62); d.spot_size = cono; d.spot_blend = .8; d.shadow_soft_size = r
    o = bpy.data.objects.new(name, d); C.objects.link(o); o.location = (x, -z, y); return o
# focos de las mesas de juego: uno por mesa, como en mesa_hd.py (2600 W x .12, cono de 1.15 rad)
ALTOS = np.concatenate(ALTOS) if ALTOS else np.zeros((0, 3))
for (x, z) in MESAS:
    c = ALTOS[(np.abs(ALTOS[:, 0] - x) < 1.1) & (np.abs(ALTOS[:, 2] - z) < 1.1)]; y = min(4.1, float(c[:, 1].min()) - .1 if len(c) else 9.)      # debajo de la lámpara colgante
    foco('foco_mesa', x, z, y, W_MESA * ((y - .95) / 3.15) ** 2, 1.15 if y > 3.6 else 1.6, .1)      # misma luz sobre el paño aunque el foco quede más bajo
# plafones: se agrupan los vértices brillantes del techo (a menos de 1.5 m = el mismo plafón) y va un foco bajo cada uno
cen = []
PLAF = np.concatenate(PLAF) if PLAF else np.zeros((0, 3)); yp = float(PLAF[:, 1].min()) - .08 if len(PLAF) else meta['H'] - .2
for (x, z) in np.unique(np.round(PLAF[:, [0, 2]], 1), axis=0):
    for c in cen:
        if abs(c[0] / c[2] - x) < 1.5 and abs(c[1] / c[2] - z) < 1.5: c[0] += x; c[1] += z; c[2] += 1; break
    else: cen.append([x, z, 1])
GLOBOS = [g for g in GLOBOS if all(math.hypot(g[0][0] - x, g[0][2] - z) > 1.3 for (x, z) in MESAS)]      # el globo de una lámpara de mesa ya tiene su foco
n = len(cen) + len(GLOBOS); wl = min(W_MAX, max(W_TECHO, W_TECHO * N_REF / max(n, 1)))      # pocas lámparas: cada una más fuerte, con tope
cono = lambda y: min(2.4, max(float(arg('cono', '1.45')), 2 * math.atan(.6 * math.sqrt(W * D / max(n, 1)) / max(y, 1.))))      # y más abierta
for c in cen: foco('plafon', c[0] / c[2], c[1] / c[2], yp, wl, cono(yp), .15)
for (c, y0) in GLOBOS:
    v = ALTOS[(np.hypot(ALTOS[:, 0] - c[0], ALTOS[:, 2] - c[2]) < .7) & (ALTOS[:, 1] > c[1] - 1.) & (ALTOS[:, 1] < c[1] + .2)]; y = (float(v[:, 1].min()) if len(v) else y0) - .08
    foco('globo', c[0], c[2], y, wl, cono(y), .12)
# relleno: retícula pareja de focos tenues (la luz indirecta de las franjas del techo); su potencia se ajusta más abajo, midiendo
RELLENO = []; yr = min(4.2, meta['H'] - .9)
for i in range(11):
    for j in range(14): RELLENO.append(foco('relleno', -W / 2 + (i + .5) * W / 11, -D / 2 + (j + .5) * D / 14, yr, 100., 2., .2))
print('focos:', len(MESAS), 'de mesa,', len(cen), 'plafones a', round(yp, 2), 'm,', len(GLOBOS), 'globos;', round(wl), 'W cada uno', flush=True)
w = bpy.data.worlds.new('mundo'); S.world = w; w.use_nodes = True; w.node_tree.nodes['Background'].inputs[0].default_value = (.05, .032, .02, 1); w.node_tree.nodes['Background'].inputs[1].default_value = .35

S.render.engine = 'CYCLES'; cy = S.cycles; cy.samples = SPP; cy.use_adaptive_sampling = False; cy.use_denoising = True; cy.max_bounces = 6; cy.diffuse_bounces = 3; cy.sample_clamp_direct = 8; cy.sample_clamp_indirect = 3; cy.use_light_tree = True
if DEV == 'GPU':
    pr = bpy.context.preferences.addons['cycles'].preferences
    for t in ('OPTIX', 'CUDA'):
        try:
            pr.compute_device_type = t; pr.get_devices()
            if any(d.type == t for d in pr.devices):
                for d in pr.devices: d.use = d.type == t
                cy.device = 'GPU'; print('GPU:', t, flush=True); break
        except Exception as e: print('sin', t, e)
vl = bpy.context.view_layer; os.makedirs(OUT, exist_ok=True)

for o in RELLENO: o.hide_render = True
if arg('vista'):      # foto desde arriba (sin techo) para revisar que la sala se armó bien
    bpy.data.objects['techo'].hide_render = True; d = bpy.data.cameras.new('c'); d.type = 'ORTHO'; d.ortho_scale = D; o = bpy.data.objects.new('c', d); C.objects.link(o); o.location = (0, 0, 40); S.camera = o
    S.render.resolution_x, S.render.resolution_y = int(900 * W / D), 900; S.render.filepath = os.path.abspath(arg('vista')); S.view_settings.exposure = 2.5; bpy.ops.render.render(write_still=True); bpy.data.objects['techo'].hide_render = False

import time
nt = PISO.data.materials[0].node_tree; nd = nt.nodes.new('ShaderNodeTexImage'); nt.nodes.active = nd; nd.select = True
for o in vl.objects: o.select_set(False)
PISO.select_set(True); vl.objects.active = PISO; bk = S.render.bake; bk.use_pass_direct = True; bk.use_pass_indirect = True; bk.use_pass_color = False; bk.margin = 2; bk.use_clear = True
def hornea(ry, spp):
    rx = int(ry * W / D / 16) * 16; im = bpy.data.images.new('luz%d' % ry, rx, ry, alpha=False, float_buffer=True); nd.image = im; cy.samples = spp
    bpy.ops.object.bake(type='DIFFUSE'); return np.array(im.pixels[:], dtype=np.float32).reshape(ry, rx, 4)[..., :3], rx
def relleno(w):
    for o in RELLENO: o.data.energy = w; o.hide_render = w <= 0
t0 = time.time(); relleno(0.); m0 = float(hornea(96, 32)[0].mean()); wr = 0.
if m0 < NIVEL * .9 and not arg('sin_relleno'):      # sala con pocas lámparas: cuánto relleno hace falta para llegar al nivel
    relleno(100.); m1 = float(hornea(96, 32)[0].mean()) - m0; wr = min(600., 100. * (NIVEL - m0) / max(m1, 1e-4))
relleno(wr); print('nivel sin relleno %.3f; relleno %d W x %d; %.1f s' % (m0, wr, len(RELLENO), time.time() - t0), flush=True)
t0 = time.time(); px, rx = hornea(RES, SPP); ry = RES
print('luz horneada', rx, 'x', ry, round(time.time() - t0, 1), 's; media', px.mean(axis=(0, 1)).round(4), 'máx', float(px.max()), 'p99', float(np.percentile(px, 99)), flush=True)
cod = np.sqrt(np.clip(px / MAXV, 0, 1)); o8 = bpy.data.images.new('luz8', rx, ry, alpha=False); o8.colorspace_settings.name = 'Non-Color'
o8.pixels.foreach_set(np.c_[cod.reshape(-1, 3), np.ones(rx * ry, dtype=np.float32)].ravel()); o8.filepath_raw = os.path.join(os.path.abspath(OUT), nombre + '_luz.png'); o8.file_format = 'PNG'; o8.save()
json.dump({'max': MAXV, 'w': W, 'd': D, 'rx': rx, 'ry': ry, 'relleno': round(wr)}, open(os.path.join(OUT, nombre + '_luz.json'), 'w')); print('listo', nombre, flush=True)
