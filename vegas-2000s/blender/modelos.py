"""Modela en Blender la gente, coches, mesas, tragamonedas, esculturas y utilería del recorrido.

Uso:  pip install bpy numpy  &&  python modelos.py
Salida: modelos.blend (para abrir en Blender) y ../js/modelos.js (lo que carga la página).
Los modelos se escriben con Y hacia arriba y el frente en +Z, como en la página; aquí se giran a Z arriba.
"""
import base64, json, math, os, sys
import bpy, bmesh
import numpy as np
from mathutils import Matrix, Vector, Euler

HERE = os.path.dirname(os.path.abspath(__file__))
PI = math.pi
bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene
scene.render.engine = 'CYCLES'; scene.cycles.device = 'CPU'; scene.cycles.samples = 24
scene.world = bpy.data.worlds.new('mundo'); scene.render.bake.target = 'VERTEX_COLORS'
Y2Z = Matrix(((1, 0, 0, 0), (0, 0, -1, 0), (0, 1, 0, 0), (0, 0, 0, 1)))  # juego -> Blender

def rgb(h): return ((h >> 16 & 255) / 255, (h >> 8 & 255) / 255, (h & 255) / 255)
def mesh_obj(verts, faces, name='p'):
    m = bpy.data.meshes.new(name); m.from_pydata([tuple(v) for v in verts], [], faces); m.validate(); m.update()
    o = bpy.data.objects.new(name, m); scene.collection.objects.link(o); return o
def activate(o):
    for q in bpy.context.selected_objects: q.select_set(False)
    o.select_set(True); bpy.context.view_layer.objects.active = o
def apply(o, kind, **kw):
    m = o.modifiers.new('m', kind)
    for k, v in kw.items(): setattr(m, k, v)
    activate(o); bpy.ops.object.modifier_apply(modifier=m.name); return o
def fix(o):
    bm = bmesh.new(); bm.from_mesh(o.data); bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-5); bmesh.ops.recalc_face_normals(bm, faces=bm.faces); bm.to_mesh(o.data); bm.free(); return o

class Part:
    """pieza: objeto + color (hex o función de posición) + brillo propio + bandera de neón"""
    def __init__(s, o, c=0xffffff, lit=0., glow=False, tag=None, angle=35): s.o, s.c, s.lit, s.glow, s.tag, s.angle = o, c, lit, glow, tag, angle

def place(o, x, y, z, rot):
    if rot: o.data.transform(Euler(rot, 'XYZ').to_matrix().to_4x4())
    o.data.transform(Matrix.Translation((x, y, z))); return o
def box(x, y, z, w, h, d, c, bev=.02, seg=2, rot=None, **k):
    v = [(sx * w / 2, sy * h / 2 + h / 2, sz * d / 2) for sx in (-1, 1) for sy in (-1, 1) for sz in (-1, 1)]
    o = mesh_obj(v, [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)]); fix(o)
    if bev: apply(o, 'BEVEL', width=min(bev, w * .45, h * .45, d * .45), segments=seg)
    return Part(place(o, x, y, z, rot), c, **k)
def lathe(prof, x, y, z, c, seg=20, rot=None, sc=(1, 1, 1), sub=0, wave=None, **k):
    v, f = [], []; n = len(prof)
    for i in range(seg):
        a = i / seg * 2 * PI
        for r, h in prof:
            q = r * (1 + (wave[1] * math.sin(a * wave[0]) if wave else 0)); v.append((math.cos(a) * q * sc[0], h * sc[1], math.sin(a) * q * sc[2]))
    for i in range(seg):
        for j in range(n - 1): f.append((i * n + j, ((i + 1) % seg) * n + j, ((i + 1) % seg) * n + j + 1, i * n + j + 1))
    o = fix(mesh_obj(v, f))
    if sub: apply(o, 'SUBSURF', levels=sub, render_levels=sub)
    return Part(place(o, x, y, z, rot), c, **k)
def cyl(x, y, z, r0, r1, h, c, seg=18, bev=0, rot=None, **k):
    b = min(bev, h * .4, max(r0, r1) * .5)
    p = [(0, 0), (max(r0 - b, .0001), 0), (r0, b), (r1, h - b), (max(r1 - b, .0001), h), (0, h)] if b else [(0, 0), (r0, 0), (r1, h), (0, h)]
    return lathe(p, x, y, z, c, seg, rot, **k)
def sph(x, y, z, r, c, s=(1, 1, 1), seg=16, rot=None, **k):
    n = max(6, seg * 2 // 3); return lathe([(math.sin(i / n * PI) * r, -math.cos(i / n * PI) * r) for i in range(n + 1)], x, y, z, c, seg, rot, s, **k)
def casco(x, y, z, r, c, s=(1, 1, 1), frente=.9, lado=1.5, nuca=2.0, seg=22, an=8, grosor=.014, **k):
    """casquete de pelo abierto por abajo: la línea del pelo sube en la frente (z+) y baja en la nuca"""
    sm = lambda a, b, t: (lambda q: q * q * (3 - 2 * q))(max(0., min(1., (t - a) / (b - a))))
    v, f = [(0, r, 0)], []
    for i in range(1, an + 1):
        for j in range(seg):
            a = 2 * PI * j / seg; cz = math.cos(a); lim = lado + (frente - lado) * sm(.1, .85, cz); lim += (nuca - lim) * sm(.15, .9, -cz); p = lim * i / an
            v.append((r * math.sin(p) * math.sin(a), r * math.cos(p), r * math.sin(p) * math.cos(a)))
    f += [(0, 1 + j, 1 + (j + 1) % seg) for j in range(seg)]
    for i in range(an - 1):
        for j in range(seg): a, b = 1 + i * seg + j, 1 + i * seg + (j + 1) % seg; f.append((a, a + seg, b + seg, b))
    o = mesh_obj([(px * s[0], py * s[1], pz * s[2]) for px, py, pz in v], f); fix(o); apply(o, 'SOLIDIFY', thickness=grosor, offset=1); fix(o)
    return Part(place(o, x, y, z, None), c, **k)
def limb(pts, c, seg=10, caps=True, sub=0, flat=(1, 1), **k):
    """tubo de radio variable: pts = [(x,y,z,r)]"""
    P = [Vector(p[:3]) for p in pts]; v, f = [], []; up = None
    for i, p in enumerate(P):
        t = (P[min(i + 1, len(P) - 1)] - P[max(i - 1, 0)]).normalized()
        if up is None: up = Vector((0, 0, 1)) if abs(t.z) < .9 else Vector((0, 1, 0))
        a = t.cross(up).normalized(); b = a.cross(t).normalized(); up = b
        for j in range(seg):
            q = j / seg * 2 * PI; v.append(p + a * math.cos(q) * pts[i][3] * flat[0] + b * math.sin(q) * pts[i][3] * flat[1])
    for i in range(len(P) - 1):
        for j in range(seg): f.append((i * seg + j, i * seg + (j + 1) % seg, (i + 1) * seg + (j + 1) % seg, (i + 1) * seg + j))
    if caps: f += [tuple(range(seg))[::-1], tuple((len(P) - 1) * seg + j for j in range(seg))]
    o = fix(mesh_obj(v, f))
    if sub: apply(o, 'SUBSURF', levels=sub, render_levels=sub)
    return Part(o, c, **k)
def prism(prof, w, c, x=0, y=0, z=0, bev=.02, seg=2, cuts=1, warp=None, rot=None, axis='x', **k):
    """perfil 2D extruido. axis='x': perfil en (z,y); axis='y': perfil en (x,z) con altura w"""
    v, f = [], []; n = len(prof)
    for i in range(cuts + 1):
        t = i / cuts - .5
        for a, b in prof: v.append((t * w, b, a) if axis == 'x' else (a, (t + .5) * w, b))
    for i in range(cuts):
        for j in range(n): f.append((i * n + j, i * n + (j + 1) % n, (i + 1) * n + (j + 1) % n, (i + 1) * n + j))
    f += [tuple(range(n)), tuple(cuts * n + j for j in range(n))[::-1]]
    o = fix(mesh_obj(v, f))
    if warp:
        for q in o.data.vertices: q.co = Vector(warp(*q.co))
    if bev: apply(o, 'BEVEL', width=bev, segments=seg, limit_method='ANGLE', angle_limit=.5)
    return Part(place(o, x, y, z, rot), c, **k)
def join(parts):
    activate(parts[0].o)
    for p in parts: p.o.select_set(True)
    bpy.ops.object.join(); return bpy.context.view_layer.objects.active
def fuse(parts, vox, c=None, smooth=6, ratio=.3, **k):
    """funde piezas en una sola escultura con remesh de vóxeles"""
    o = join(parts); apply(o, 'REMESH', mode='VOXEL', voxel_size=vox)
    if smooth: apply(o, 'SMOOTH', factor=.5, iterations=smooth)
    apply(o, 'DECIMATE', ratio=ratio); k.setdefault('angle', 80); return Part(o, c if c is not None else parts[0].c, **k)
def cut(p, tools):
    t = join(tools); fix(t); apply(p.o, 'BOOLEAN', operation='DIFFERENCE', object=t, solver='EXACT'); bpy.data.objects.remove(t); return p

OUT, SHOW = {}, []
def model(name, parts, ao=1., keep_parts=False, aodist=None, ligero=0):
    """hornea oclusión, pinta por vértice y exporta"""
    L = [p for p in parts if p]
    for i, p in enumerate(L):
        m = p.o.data; ca = m.color_attributes.new('Col', 'FLOAT_COLOR', 'CORNER'); ix = m.attributes.new('part', 'INT', 'FACE')
        co = np.empty(len(m.vertices) * 3, 'f'); m.vertices.foreach_get('co', co); co = co.reshape(-1, 3); lv = np.empty(len(m.loops), 'i'); m.loops.foreach_get('vertex_index', lv)
        A = np.ones((len(m.loops), 4), 'f')
        if callable(p.c): A[:, :3] = [rgb(p.c(*co[j])) for j in lv]
        else: A[:, :3] = rgb(p.c)
        ca.data.foreach_set('color', A.ravel()); ix.data.foreach_set('value', np.full(len(m.polygons), i, 'i'))
        m.polygons.foreach_set('use_smooth', np.ones(len(m.polygons), bool)); m.set_sharp_from_angle(angle=math.radians(p.angle))
    o = join(L); o.name = name; m = o.data; m.transform(Y2Z); apply(o, 'TRIANGULATE')
    m = o.data; a = m.color_attributes.new('AO', 'FLOAT_COLOR', 'CORNER'); m.color_attributes.active_color = a; scene.world.light_settings.distance = aodist or max(o.dimensions) * .35
    for q in SHOW: q.hide_render = True  # que no se tapen entre modelos
    activate(o); bpy.ops.object.bake(type='AO')
    n = len(m.loops); g = lambda at, k, w: (lambda b: (at.data.foreach_get(k, b), b.reshape(-1, w))[1])(np.empty(n * w, 'f'))
    AO = g(m.color_attributes['AO'], 'color', 4)[:, 0]; COL = g(m.color_attributes['Col'], 'color', 4)[:, :3]
    lv = np.empty(n, 'i'); m.loops.foreach_get('vertex_index', lv); co = np.empty(len(m.vertices) * 3, 'f'); m.vertices.foreach_get('co', co); co = co.reshape(-1, 3)[lv]
    no = np.empty(n * 3, 'f'); m.corner_normals.foreach_get('vector', no); no = no.reshape(-1, 3)
    pt = np.empty(len(m.polygons), 'i'); m.attributes['part'].data.foreach_get('value', pt); pt = np.repeat(pt, 3)
    pos = np.stack([co[:, 0], co[:, 2], -co[:, 1]], 1); nor = np.stack([no[:, 0], no[:, 2], -no[:, 1]], 1)
    shade = 1 - ao * (1 - np.clip(AO, 0, 1)) * .85
    for i, p in enumerate(L):  # el color final queda visible en el .blend
        if p.glow: shade[pt == i] = 1
    fin = np.ones((n, 4), 'f'); fin[:, :3] = COL * shade[:, None]; m.color_attributes['Col'].data.foreach_set('color', fin.ravel())
    groups = {}
    for i, p in enumerate(L):
        key = 'glow' if p.glow else 'solid'; sel = pt == i
        extra = np.tile(np.array(p.tag if p.tag else (0, 0, 0), 'f'), (sel.sum(), 1)); lit = np.full(sel.sum(), p.lit, 'f')
        groups.setdefault(key, []).append((pos[sel], nor[sel], COL[sel] if keep_parts else COL[sel] * shade[sel][:, None], lit, extra, shade[sel]))
    bb0, bb1 = pos.min(0), pos.max(0); sc = float(max(np.abs(bb0).max(), np.abs(bb1).max())); rec = {'s': sc}; tri = 0
    for key, G in groups.items():
        P, N, C, Li, E, Sh = [np.concatenate([q[i] for q in G]) for i in range(6)]
        qp = np.round(P / sc * 32767).astype('<i2'); qn = np.round(N * 127).astype('i1'); qc = np.clip(np.round(np.concatenate([C, Li[:, None] / 2], 1) * 255), 0, 255).astype('u1'); qe = np.concatenate([E + 1, np.clip(Sh * 255, 0, 255)[:, None]], 1).round().astype('u1')
        rows = np.concatenate([qp.view('u1').reshape(-1, 6), qn.view('u1').reshape(-1, 3), qc, qe], 1); _, first, inv = np.unique(rows, axis=0, return_index=True, return_inverse=True); inv = inv.ravel().astype('<u2' if len(first) < 65536 else '<u4'); tri += len(inv) // 3
        b = lambda q: base64.b64encode(np.ascontiguousarray(q).tobytes()).decode()
        rec[key] = {'p': b(qp[first]), 'n': b(qn[first]), 'c': b(qc[first]), 'i': b(inv), 'w': 2 if inv.dtype.itemsize == 2 else 4}
        if keep_parts: rec[key]['e'] = b(qe[first])
    OUT[name] = rec; SHOW.append(o); m.color_attributes.active_color = m.color_attributes['Col']
    if ligero: aligera(o, name + '_ch', L, ligero)
    print(f'{name:14s} {tri:6d} tris', flush=True)

def aligera(o, name, L, ratio):
    """copia con menos triángulos, para repetirla o para el teléfono"""
    q = o.copy(); q.data = o.data.copy(); scene.collection.objects.link(q); apply(q, 'DECIMATE', ratio=ratio); apply(q, 'TRIANGULATE'); m = q.data; n = len(m.loops); g = lambda at, k, w: (lambda b: (at.data.foreach_get(k, b), b.reshape(-1, w))[1])(np.empty(n * w, 'f')); C = g(m.color_attributes['Col'], 'color', 4)[:, :3]
    lv = np.empty(n, 'i'); m.loops.foreach_get('vertex_index', lv); co = np.empty(len(m.vertices) * 3, 'f'); m.vertices.foreach_get('co', co); co = co.reshape(-1, 3)[lv]; no = np.empty(n * 3, 'f'); m.corner_normals.foreach_get('vector', no); no = no.reshape(-1, 3); pt = np.empty(len(m.polygons), 'i'); m.attributes['part'].data.foreach_get('value', pt); pt = np.repeat(pt, 3)
    pos = np.stack([co[:, 0], co[:, 2], -co[:, 1]], 1); nor = np.stack([no[:, 0], no[:, 2], -no[:, 1]], 1); sc = float(np.abs(pos).max()); rec = {'s': sc}; gl = np.array([p.glow for p in L])[pt]; Li = np.array([p.lit for p in L], 'f')[pt]
    for key, sel in (('solid', ~gl), ('glow', gl)):
        if not sel.any(): continue
        rows = np.concatenate([np.round(pos[sel] / sc * 32767).astype('<i2').view('u1').reshape(-1, 6), np.round(nor[sel] * 127).astype('i1').view('u1').reshape(-1, 3), np.clip(np.round(np.concatenate([C[sel], Li[sel][:, None] / 2], 1) * 255), 0, 255).astype('u1')], 1); _, first, inv = np.unique(rows, axis=0, return_index=True, return_inverse=True); r = np.ascontiguousarray(rows[first]); inv = inv.ravel().astype('<u2' if len(first) < 65536 else '<u4'); b = lambda a: base64.b64encode(np.ascontiguousarray(a).tobytes()).decode(); rec[key] = {'p': b(r[:, :6]), 'n': b(r[:, 6:9]), 'c': b(r[:, 9:13]), 'i': b(inv), 'w': 2 if inv.dtype.itemsize == 2 else 4}
    OUT[name] = rec; print(f'{name:14s} {len(pt) // 3:6d} tris', flush=True); bpy.data.objects.remove(q)
W, K = 0xffffff, 0x0b0d12
# ------------------------------------------------------------------ PERSONA (huesos: ver people.js)
def persona():
    P = []; add = lambda p, bone, col, acc=-1: (setattr(p, 'tag', (bone, col, acc)), P.append(p))
    head = fuse([sph(0, 1.655, -.008, .108, W, (.92, 1.08, 1.05)), sph(0, 1.592, .022, .078, W, (.92, 1, .98)), sph(0, 1.555, .05, .036, W, (1.15, .8, .9)), sph(0, 1.622, .118, .021, W, (.8, 1.25, 1)), sph(0, 1.655, .1, .018, W, (.6, 2, .9)), *[sph(s * .102, 1.632, -.004, .026, W, (.45, 1.25, .8)) for s in (-1, 1)], *[sph(s * .05, 1.61, .075, .032, W) for s in (-1, 1)], cyl(0, 1.44, -.012, .058, .053, .13, W)], .0125, smooth=3, ratio=.26); add(head, 0, 2)
    for s in (-1, 1): add(sph(s * .038, 1.648, .1, .0165, K, (1.15, .85, .55), 8), 0, 4); add(sph(s * .04, 1.677, .101, .02, K, (1.3, .28, .5), 8), 0, 3)
    add(sph(0, 1.578, .098, .024, W, (1.15, .32, .5), 8), 0, 8)
    hair = casco(0, 1.664, -.014, .117, W, (.95, 1.09, 1.09)); add(hair, 0, 3)
    lh = fuse([sph(0, 1.62, -.06, .125, W, (1.02, 1.1, .75)), sph(0, 1.48, -.09, .115, W, (1.12, 1.3, .55)), *[limb([(s * .095, 1.72, .01, .035), (s * .118, 1.6, .02, .036), (s * .122, 1.45, .0, .035), (s * .1, 1.36, -.03, .02)], W, 8) for s in (-1, 1)]], .018, smooth=3, ratio=.25); add(lh, 0, 3, 3)
    tor = fuse([lathe([(0, .86), (.13, .87), (.155, .94), (.135, 1.08), (.16, 1.24), (.17, 1.35), (.12, 1.45), (.06, 1.49), (0, 1.49)], 0, 0, 0, W, 18, sc=(1.06, 1, .7)), sph(.145, 1.395, -.005, .068, W, (1.1, .9, 1)), sph(-.145, 1.395, -.005, .068, W, (1.1, .9, 1)), *[sph(s * .062, 1.31, .062, .062, W, (1.1, .95, .75)) for s in (-1, 1)]], .02, smooth=3, ratio=.3); add(tor, 0, 0)
    add(lathe([(.062, 1.465), (.078, 1.47), (.07, 1.505), (.06, 1.5)], 0, 0, -.008, W, 14), 0, 0); add(box(0, .9, 0, .29, .035, .2, K, .012), 0, 4)
    for s in (1, -1):
        b = 1 if s > 0 else 3; l = 5 if s > 0 else 7
        add(limb([(s * .19, 1.44, 0, .02), (s * .204, 1.42, 0, .055), (s * .212, 1.34, 0, .06), (s * .217, 1.24, 0, .052), (s * .217, 1.15, .002, .05), (s * .216, 1.125, .002, .044)], W, 10), b, 0)
        add(fuse([limb([(s * .215, 1.17, 0, .034), (s * .215, 1.09, 0, .042), (s * .215, .98, .003, .034), (s * .214, .9, .006, .026)], W, 10), sph(s * .213, .855, .01, .036, W, (.62, 1.1, 1)), limb([(s * .213, .84, .02, .025), (s * .211, .79, .03, .024), (s * .208, .755, .038, .014)], W, 8, flat=(.6, 1.35)), limb([(s * .205, .87, .03, .014), (s * .198, .835, .055, .012), (s * .196, .81, .062, .008)], W, 6)], .0105, smooth=2, ratio=.2), b + 1, 2)
        add(limb([(s * .08, .96, 0, .06), (s * .09, .9, 0, .092), (s * .094, .8, 0, .088), (s * .094, .65, .004, .072), (s * .093, .52, .006, .062), (s * .093, .47, .006, .055)], W, 10), l, 1)
        add(limb([(s * .093, .52, .004, .054), (s * .093, .42, -.006, .062), (s * .093, .28, -.004, .052), (s * .093, .12, 0, .05), (s * .093, .07, .004, .054)], W, 10), l + 1, 1)
        add(fuse([sph(s * .093, .05, -.02, .05, K, (.9, .9, 1.2)), sph(s * .096, .038, .085, .046, K, (1, .72, 1.5)), box(s * .095, .0, .04, .085, .03, .24, K, .012)], .014, smooth=2, ratio=.25), l + 1, 4)
    add(lathe([(.15, .98), (.175, .9), (.24, .72), (.33, .48), (.32, .475), (.23, .72), (.14, .96)], 0, 0, 0, W, 28, wave=(7, .045)), 0, 5, 0)
    add(lathe([(.105, 1.735), (.2, 1.728), (.225, 1.745), (.2, 1.742), (.122, 1.745), (.116, 1.83), (.1, 1.875), (.045, 1.862), (0, 1.86)], 0, 0, 0, W, 22, sc=(1, 1, 1.12)), 0, 6, 1); add(lathe([(.124, 1.745), (.124, 1.775), (.118, 1.775)], 0, 0, 0, K, 20, sc=(1, 1, 1.12)), 0, 4, 1)
    def pluma(L, w, ang, y, z, curve=.25):
        v, f, n = [], [], 7
        for i in range(n + 1):
            t = i / n; r = w * math.sin(min(1, t * .92 + .1) * PI) ** .7 * (1 + .18 * (i % 2)); q = L * t; bend = curve * t * t
            for j in (-1, 0, 1): v.append((j * r, q, -bend + (abs(j) * -.03)))
        for i in range(n):
            for j in range(2): a = i * 3 + j; f.append((a, a + 1, a + 4, a + 3))
        o = mesh_obj(v, f); apply(o, 'SOLIDIFY', thickness=.012); return Part(place(o, 0, y, z, (0, 0, ang)), W, angle=80)
    for i in range(11): add(pluma(.98 - abs(i - 5) * .03, .1, (i - 5) * .27, 1.32, -.14, .3), 0, 7, 2)
    for i in range(7): add(pluma(.42, .045, (i - 3) * .26, 1.72, -.04, .14), 0, 7, 2)
    add(lathe([(.1, 1.7), (.122, 1.715), (.118, 1.76), (.1, 1.76)], 0, 0, .0, W, 16, sc=(1, 1, 1.1)), 0, 7, 2)
    lite = []
    for p in P:
        d = p.o.copy(); d.data = p.o.data.copy(); scene.collection.objects.link(d); q = Part(d, p.c, tag=p.tag, angle=80); n = len(d.data.polygons)
        if n > 60: apply(d, 'DECIMATE', ratio=max(.1, min(1, (34 if p.tag[2] == 2 else 90) / (n * 1.6))))
        if p.tag[1] not in (4, 8) or p.tag[0]: lite.append(q)
    model('persona', P, keep_parts=True, aodist=.35); model('persona_lejos', lite, keep_parts=True, aodist=.35)

# ------------------------------------------------------------------ COCHES
def wheel(x, z, r, w=.24):
    s = 1 if x > 0 else -1; R = (0, 0, -PI / 2 * s); L = [lathe([(0, 0), (r * .62, 0), (r * .66, w * .1), (r * .96, w * .08), (r, w * .25), (r, w * .8), (r * .9, w), (0, w)], x - s * w, r, z, 0x101014, 22, R)]
    L.append(cyl(x - s * .035, r, z, r * .6, r * .55, .045, 0xb8bcc4, 18, .01, R, lit=.12)); L.append(cyl(x, r, z, r * .16, r * .12, .02, 0x6a6e78, 10, 0, R))
    for i in range(5): a = i / 5 * 2 * PI; L.append(box(x - s * .008, r + math.sin(a) * r * .33 - r * .05, z + math.cos(a) * r * .33, .02, r * .1, r * .42, 0x30333a, 0, rot=None))
    return L
def coche(name, side, top, w, wheels, r, lampf, lampb, extra=(), roofk=.86, doors=()):
    L2 = max(abs(p[0]) for p in side)
    def warp(x, y, z):
        q = abs(z / L2); x *= 1 - .16 * max(0, (q - .72) / .28) ** 2; y -= .035 * (x / (w / 2)) ** 2 * (1 if y > .7 else 0); x *= 1 + .035 * math.sin(max(0, min(1, (y - .3) / .7)) * PI); return x, y, z
    b = prism(side, w, W, bev=.05, seg=2, cuts=8, warp=warp, lit=.06); cut(b, [cyl(-w, r, z, r * 1.2, r * 1.2, w * 2, W, 24, rot=(0, 0, -PI / 2)) for z in wheels])
    P = [b, box(0, .22, 0, w * .82, .3, L2 * 1.86, K, 0)]
    y0 = min(p[1] for p in top); y1 = max(p[1] for p in top); tum = lambda x, y, z: (x * (1 - .17 * (y - y0) / (y1 - y0)), y + .02 * (1 - (x / (w * .43)) ** 2) * (y > y0 + .1), z)
    P.append(prism(top, w * roofk, 0x10151c, bev=.035, cuts=4, warp=tum, lit=.12)); zs = sorted(p[0] for p in top if p[1] > y1 - .06); P.append(box(0, y1 - .012, (zs[0] + zs[-1]) / 2, w * roofk * .84, .045, zs[-1] - zs[0] + .1, W, .02, lit=.06))
    zt = sorted(p[0] for p in top); bot = [min(p[0] for p in top), max(p[0] for p in top)]
    for s in (-1, 1):
        A = [(s * w * roofk * .505, y0, bot[0] + .06), (s * w * roofk * .425, y1, zs[0])]; B = [(s * w * roofk * .505, y0, bot[1] - .04), (s * w * roofk * .425, y1, zs[-1])]
        for q in (A, B): P.append(limb([(*q[0], .038), (*q[1], .034)], W, 6, lit=.06))
        for d in doors: P.append(limb([(s * w * roofk * .5, y0, d, .034), (s * w * roofk * .428, y1, d, .034)], W, 6)); P.append(box(s * w * .512, .42, d, .012, .44, .014, 0x1a1a1e, 0)); P.append(box(s * w * .517, .76, d - .16, .02, .03, .15, 0xc8ccd4, .006, lit=.1))
        P.append(sph(s * (w * .5 + .06), y0 + .06, bot[1] - .32, .085, W, (1.2, .8, .7), 10, lit=.06)); P.append(box(s * w * .36, lampf[1], lampf[0], w * .2, .13, .08, 0xfff4dc, .03, glow=True)); P.append(box(s * w * .37, lampb[1], lampb[0], w * .2, .13, .07, 0xff2418, .03, glow=True))
    P += [box(0, lampf[1] - .03, lampf[0] + .01, w * .42, .16, .06, 0x24262c, .02), box(0, .34, lampf[0] + .02, w * .9, .13, .1, 0x3a3c44, .04), box(0, .34, lampb[0] - .02, w * .9, .13, .1, 0x3a3c44, .04), box(0, .5, lampb[0] - .035, .34, .15, .03, 0xe8ecf4, .01, lit=.3)]
    for i in range(4): P.append(box(0, lampf[1] - .012 + i * .034, lampf[0] + .045, w * .4, .012, .02, 0xb8bcc6, 0, lit=.1))
    for z in wheels:
        for s in (-1, 1): P += wheel(s * w * .5, z, r)
    model(name, P + list(extra))
def coches():
    side = [(-2.36, .34), (2.3, .3), (2.38, .52), (2.3, .74), (1.25, .93), (.9, .96), (-1.7, .99), (-2.3, .94), (-2.4, .62)]; top = [(-1.78, .94), (1.2, .92), (.42, 1.42), (-1.12, 1.44)]
    coche('sedan', side, top, 1.82, (-1.44, 1.48), .335, (2.36, .6), (-2.38, .68), doors=(-.42,))
    ad = [box(0, 1.5, -.35, 1.0, .36, .26, 0xfff0c8, .05, glow=True), box(0, 1.45, -.35, 1.05, .06, .3, K, .01), *[box(s * .922, .6, .1 - i * .3, .012, .14, .15, K if i % 2 else 0xf4f4f4, 0) for s in (-1, 1) for i in range(-3, 5)]]
    coche('taxi', side, top, 1.82, (-1.44, 1.48), .335, (2.36, .6), (-2.38, .68), ad, doors=(-.42,))
    side = [(-4.3, .36), (4.25, .32), (4.34, .56), (4.25, .78), (3.15, .98), (2.8, 1.0), (-3.5, 1.03), (-4.25, .98), (-4.36, .64)]; top = [(-3.62, .98), (3.05, .96), (2.2, 1.47), (-3.05, 1.49)]
    coche('limo', side, top, 1.88, (-3.3, 3.25), .35, (4.32, .62), (-4.34, .72), [box(s * .82, 1.0, -.4, .02, .03, 5.2, 0xff50c0, 0, glow=True) for s in (-1, 1)], doors=(-2.1, -.7, .7, 1.7))
    side = [(-2.4, .46), (2.36, .42), (2.44, .7), (2.36, .98), (1.35, 1.12), (-2.3, 1.16), (-2.44, .8)]; top = [(-2.32, 1.1), (1.25, 1.08), (.66, 1.74), (-2.16, 1.78)]
    coche('suv', side, top, 1.96, (-1.5, 1.52), .41, (2.42, .78), (-2.42, .9), [box(s * .7, 1.8, -.8, .04, .05, 2.2, 0x2a2c32, .01) for s in (-1, 1)], roofk=.9, doors=(-1.2, -.1))
    L = [prism([(-5.5, .45), (5.3, .4), (5.5, .7), (5.5, 2.3), (5.36, 4.1), (-5.4, 4.15), (-5.5, 3.9)], 2.5, W, bev=.12, seg=3, cuts=2, lit=.28)]
    for s in (-1, 1):
        for y, n, z0 in ((1.45, 7, -4.4), (3.0, 8, -4.7)):
            for i in range(n): L.append(box(s * 1.245, y, z0 + i * 1.25, .03, .86, 1.12, 0xffe6bc, .03, glow=True)); 
        L.append(box(s * 1.26, 2.45, 0, .03, .32, 10.4, 0x2a7ac0, 0, lit=.5)); L.append(box(s * 1.25, .55, 4.55, .04, 1.9, .95, 0x20303c, .02, lit=.2)); L.append(box(s * .9, .8, 5.5, .3, .2, .06, 0xfff4dc, .03, glow=True)); L.append(box(s * .95, .85, -5.52, .22, .3, .05, 0xff2418, .03, glow=True)); L.append(limb([(s * 1.1, 2.5, 5.45, .03), (s * 1.45, 2.45, 5.7, .03)], K, 6)); L.append(box(s * 1.45, 1.9, 5.7, .22, .5, .08, K, .03))
        for z in (-3.3, 3.5): L += wheel(s * 1.24, z, .5, .3)
    L += [box(0, 1.35, 5.44, 2.2, 1.1, .1, 0x18222c, .05, lit=.25), box(0, 2.9, 5.4, 2.2, .95, .1, 0x18222c, .05, lit=.25), box(0, 2.5, 5.46, 1.6, .3, .06, 0xffa030, .02, glow=True)]; model('bus', L)
    L = [prism([(1.9, .5), (3.95, .45), (4.0, 1.2), (3.6, 1.35), (3.15, 2.1), (2.0, 2.15)], 1.95, W, bev=.07, cuts=4, lit=.06), prism([(3.1, 1.3), (3.66, 1.3), (3.24, 2.02), (3.0, 2.02)], 1.8, 0x141a22, bev=.02, lit=.15), box(0, .55, -.9, 1.7, .25, 6, 0x1c1c20, .03), box(0, .8, -.8, .66, 2.8, 5.9, 0x24242a, .04), *[box(0, y, -.8, .72, .08, 6, 0xffd080, .02, glow=True) for y in (.84, 3.52)]]
    for s in (-1, 1):
        L += [box(s * .72, .72, 3.99, .34, .2, .06, 0xfff4dc, .03, glow=True), box(s * .7, .62, -3.9, .3, .14, .05, 0xff2418, .02, glow=True)]
        for z in (-2.7, 3): L += wheel(s * .97, z, .42)
    model('promo', L)

def deportivo():
    """Convertible de premio: diseño propio, sin marca ni emblema."""
    side = [(-2.12, .4), (2.05, .24), (2.2, .4), (2.12, .56), (1.35, .8), (.55, .87), (-.2, .86), (-1.2, .9), (-1.95, .93), (-2.2, .78)]; w = 1.92; r = .345; wh = (-1.2, 1.32)
    def warp(x, y, z):
        q = abs(z / 2.2); x *= 1 - .2 * max(0, (q - .7) / .3) ** 2; b = sum(math.exp(-((z - c) / .42) ** 2) for c in wh); y += .07 * b * max(0, abs(x) / .96 - .45) * (y > .6); x *= 1 - .05 * math.exp(-((z + .1) / .6) ** 2) * (y < .75); y -= .05 * (1 - (x / .96) ** 2) * (y > .75) * (z > .6) * -.6; return x, y, z
    b = prism(side, w, W, bev=.07, seg=3, cuts=12, warp=warp, lit=.08, angle=50); cut(b, [cyl(-w, r, z, r * 1.17, r * 1.17, w * 2, W, 28, rot=(0, 0, -PI / 2)) for z in wh] + [box(0, .5, -.42, 1.34, .6, 1.5, K, .06)])
    P = [b, box(0, .2, 0, 1.5, .25, 3.9, K, 0), box(0, .42, -.42, 1.3, .06, 1.44, 0x141416, .02)]
    for s in (-1, 1):
        P += [box(s * .36, .48, -.62, .5, .16, .55, 0x1a1a1e, .06), box(s * .36, .56, -.92, .48, .56, .16, 0x1a1a1e, .07, rot=(-.22, 0, 0)), box(s * .36, 1.06, -1.0, .24, .17, .1, 0x1a1a1e, .04), limb([(s * .6, .86, -1.1, .035), (s * .52, 1.16, -1.14, .035), (s * .2, 1.16, -1.14, .035), (s * .14, .86, -1.1, .035)], W, 8)]
        P += [limb([(s * .74, .84, .56, .022), (s * .6, 1.22, .1, .022)], 0x101012, 8), sph(s * 1.03, .94, .32, .1, W, (1, .7, .8), 12, lit=.1), box(s * .72, .62, 1.98, .34, .13, .2, 0xeef4ff, .05, glow=True, rot=(0, s * .35, 0)), box(s * .7, .72, -2.16, .36, .12, .08, 0xff2418, .03, glow=True), box(s * .955, .55, .52, .05, .22, .5, 0x0c0c0e, .02), limb([(s * .97, .22, .85, .05), (s * .98, .22, -.75, .05)], 0x16161a, 8)]
        for z in wh:
            P.append(lathe([(0, 0), (r * .74, 0), (r * .78, .03), (r * .98, .03), (r, .07), (r, .24), (r * .9, .29), (0, .29)], s * .67, r, z, 0x0e0e10, 30, (0, 0, -PI / 2 * s))); P.append(lathe([(r * .68, 0), (r * .76, .02), (r * .74, -.06), (r * .66, -.05)], s * .955, r, z, 0xd8dce4, 30, (0, 0, -PI / 2 * s), lit=.35)); P.append(cyl(s * .87, r, z, r * .5, r * .5, .03, 0x6a6e76, 24, 0, (0, 0, -PI / 2 * s))); P.append(cyl(s * .955, r, z, r * .15, r * .12, .025, 0xd8dce4, 14, .005, (0, 0, -PI / 2 * s), lit=.3))
            for i in range(5):
                for e in (-.12, .12): a = i / 5 * 2 * PI; P.append(limb([(s * .965, r + math.sin(a + e) * r * .14, z + math.cos(a + e) * r * .14, .022), (s * .955, r + math.sin(a + e * 1.7) * r * .7, z + math.cos(a + e * 1.7) * r * .7, .017)], 0xd8dce4, 6, lit=.3))
    P += [mesh_part([(-.6, 1.22, .1), (.6, 1.22, .1), (.76, .84, .56), (-.76, .84, .56)], [(0, 1, 2, 3)], 0x5a6a74, .2), limb([(-.6, 1.22, .1, .02), (0, 1.25, .13, .02), (.6, 1.22, .1, .02)], 0x101012, 8), box(0, .36, 2.13, 1.1, .16, .12, 0x08080a, .04), box(0, .34, 2.16, .05, .16, .1, W, .01), box(0, .76, .34, 1.3, .16, .2, 0x141416, .05), lathe([(.15, 0), (.17, .015), (.17, .03), (.15, .03)], .36, .84, .12, 0x1a1a1e, 24, (1.1, 0, 0)), box(0, .4, -2.16, 1.3, .2, .08, 0x101012, .03), *[cyl(s * .5, .28, -2.2, .05, .05, .1, 0xc8ccd4, 14, 0, (PI / 2, 0, 0)) for s in (-1, 1)], limb([(0, .815, 1.45, .04), (0, .85, .9, .06)], W, 8)]
    model('deportivo', P)
def mesh_part(v, f, c, lit): return Part(fix(mesh_obj(v, f)), c, lit)
# ------------------------------------------------------------------ CASINO
def casino():
    # tragamonedas inclinada de video póker, como las de los bares de principios de los 2000
    ch = 0xc8a868; L = [prism([(-.34, 0), (.3, 0), (.34, .62), (.5, .7), (.5, .76), (.12, .98), (-.06, 1.42), (-.34, 1.42)], .74, 0x2a1a14, bev=.02, cuts=1, lit=.08), box(0, .865, .31, .62, .015, .34, 0xd8dce8, .01, rot=(.5, 0, 0), glow=True), box(0, 1.2, .045, .62, .4, .02, 0xffffff, .015, rot=(-.38, 0, 0), glow=True), box(0, 1.16, .02, .72, .5, .05, ch, .02, rot=(-.38, 0, 0), lit=.3)]
    L += [box(-.22 + i * .11, .765, .475, .085, .025, .05, [0xffffff, 0xffffff, 0xffffff, 0xffffff, 0xffb020][i], .008, glow=True) for i in range(5)] + [box(-.24 + i * .12, .885, .3, .1, .012, .14, 0xf4f4f0, .004, rot=(.5, 0, 0), glow=True) for i in range(5)] + [cyl(.3, 1.43, -.1, .035, .03, .09, 0xffe060, 12, 0, glow=True), box(0, .3, .33, .5, .3, .02, 0x7a1a1a, .01, lit=.3), box(.31, .74, .42, .06, .05, .1, 0x101012, .01)]; model('inclinada', L)
    pr = [(-.3, 0), (.24, 0), (.26, .5), (.44, .62), (.44, .68), (.2, .8), (.1, 1.32), (.1, 1.62), (-.3, 1.62)]; ch = 0xd4d8e2
    L = [prism(pr, .62, W, bev=.02, cuts=1, lit=.05), box(0, .1, .245, .5, .36, .03, 0xffffff, .02, glow=True), *[box(s * .315, .02, -.03, .02, 1.58, .5, 0x26262c, .01) for s in (-1, 1)]]
    L += [box(0, .87, .165, .5, .36, .03, ch, .02, rot=(-.19, 0, 0), lit=.15), box(0, 1.34, .085, .5, .24, .04, 0xffffff, .02, glow=True), lathe([(0, 0), (.26, 0), (.26, .05), (.0, .05)], 0, 1.62, .08, 0xffffff, 28, (PI / 2, 0, 0), sc=(1, 1, 1), glow=True), box(0, 1.6, -.1, .6, .06, .38, ch, .02, lit=.2), cyl(0, 1.86, -.02, .03, .03, .07, 0xffe060, 10, 0, glow=True), cyl(0, 1.93, -.02, .032, .032, .06, 0xff3040, 10, 0, glow=True)]
    L += [lathe([(.0, .02), (.12, .0), (.17, .05), (.18, .09), (.165, .09), (.13, .04), (0, .035)], 0, .5, .36, ch, 20, sc=(1.25, 1, .7), lit=.2), *[cyl(-.18 + i * .09, .705, .335, .03, .027, .025, [0xff4040, 0xffc030, 0xffffff, 0x40a0ff, 0x40e080][i], 12, .005, glow=True) for i in range(5)], box(.24, .69, .3, .06, .02, .1, ch, .008, lit=.2)]
    L += [cyl(.33, .78, .02, .045, .045, .05, ch, 14, .01, (0, 0, -PI / 2), lit=.2), limb([(.37, .78, .02, .016), (.385, .95, .05, .014), (.385, 1.2, .02, .012)], ch, 8, lit=.2), sph(.385, 1.23, .02, .042, 0xe01828, seg=12, lit=.3)]
    model('tragamonedas', L)
    model('banco', [cyl(0, 0, 0, .23, .2, .03, ch, 20, .01, lit=.1), cyl(0, .03, 0, .035, .03, .5, ch, 10, lit=.1), lathe([(.0, .52), (.19, .52), (.215, .56), (.2, .61), (.12, .635), (0, .63)], 0, 0, 0, W, 20), limb([(-.17, .6, -.15, .02), (-.19, .8, -.21, .02), (0, .87, -.25, .02), (.19, .8, -.21, .02), (.17, .6, -.15, .02)], ch, 8, lit=.1), box(0, .72, -.23, .3, .2, .05, W, .025)])
    n = 22; arc = [(math.cos(PI - i / n * PI) * 1.15, math.sin(i / n * PI) * .95) for i in range(n + 1)] + [(1.15, -.28), (-1.15, -.28)]; felt = lambda x, y, z: 0x0f7a48
    small = [(a * .9, b * .9) for a, b in arc]
    L = [prism(small, .06, felt, 0, .87, 0, 0, axis='y', lit=.18), prism(arc, .1, 0x5a2a18, 0, .76, 0, .02, axis='y'), limb([(a, .925, b, .055) for a, b in arc[:n + 1]], 0x3a1812, 8), box(0, .86, -.24, 1.9, .06, .1, 0x6a3420, .02)]
    L += [cyl(s * .45, 0, .2, .2, .1, .76, 0x4a2214, 14, .02) for s in (-1, 1)] + [box(0, .05, .2, 1.3, .1, .16, 0x4a2214, .03)] + [box(0, .925, -.1, .62, .025, .16, 0x15151a, .01)] + [cyl(-.26 + i * .087, .94, -.1, .028, .028, .05, [0xd02030, 0x2050c0, 0x18181c, 0x208040, 0x8020a0, 0xe8e0d0, 0xd02030][i], 12) for i in range(7)] + [box(.62, .93, -.05, .14, .12, .26, 0x1a1a22, .02, rot=(0, .4, 0))]
    L += [lathe([(.085, .932), (.095, .932), (.095, .935), (.085, .935)], math.cos(PI * (.12 + i * .19)) * .74, 0, math.sin(PI * (.12 + i * .19)) * .62, 0xf4e8b0, 20, lit=.3) for i in range(5)]
    model('mesa_bj', L)
    L = [box(0, .74, .35, 1.36, .14, 2.9, 0x5a2a18, .04), box(0, .88, .55, 1.14, .02, 2.3, 0x0f7a48, 0, lit=.18), *[box(s * .64, .86, .35, .1, .09, 2.9, 0x3a1812, .035) for s in (-1, 1)], box(0, .86, 1.76, 1.36, .09, .1, 0x3a1812, .035), cyl(0, .8, -.78, .5, .52, .1, 0x6a3018, 32, .02)]
    for i in range(12):
        for j in range(3): L.append(box(-.3 + j * .24, .896, -.05 + i * .13, .21, .004, .11, 0xc01c28 if (i + j) % 2 else 0x101014, 0, lit=.2))
    for i in range(3): L.append(box(.38, .896, .14 + i * .52, .14, .004, .48, 0x0c6a3c, 0, lit=.25))
    L += [cyl(s * .4, 0, z, .1, .07, .74, 0x4a2214, 12, .02) for s in (-1, 1) for z in (-.6, 1.4)]; model('mesa_ruleta', L)
    L = [lathe([(0, .0), (.14, .0), (.3, .045), (.34, .05), (.42, .1), (.4, .1), (0, .02)], 0, 0, 0, 0x7a3a1c, 40, lit=.1), lathe([(0, .03), (.05, .035), (.03, .1), (.06, .13), (.02, .17), (0, .175)], 0, 0, 0, 0xe0b850, 16, lit=.3)]
    for i in range(37): a = i / 37 * 2 * PI; L.append(box(math.cos(a) * .305, .05, math.sin(a) * .305, .07, .012, .044, 0x0c8a48 if i == 0 else 0xc01c28 if i % 2 else 0x101014, 0, rot=(0, -a, 0), lit=.25))
    model('ruleta', L)
    n = 40; oval = [(math.copysign(abs(math.cos(i / n * 2 * PI)) ** .7, math.cos(i / n * 2 * PI)) * 1.5, math.copysign(abs(math.sin(i / n * 2 * PI)) ** .7, math.sin(i / n * 2 * PI)) * .72) for i in range(n)]
    L = [prism([(a * .93, b * .88) for a, b in oval], .02, 0x0f7a48, 0, .74, 0, 0, axis='y', lit=.2), prism(oval, .5, 0x5a2a18, 0, .5, 0, .02, axis='y')]; cut(L[1], [prism([(a * .93, b * .88) for a, b in oval], .5, W, 0, .72, 0, 0, axis='y')]); L += [limb([(a * .97, 1.02, b * .95, .055) for a, b in oval + oval[:1]], 0x3a1812, 8), box(-.5, .762, -.2, .7, .004, .3, 0xe8e4c8, 0, lit=.2), box(-.5, .764, -.2, .66, .004, .26, 0x0f7a48, 0, lit=.2), box(.45, .762, .1, 1.1, .004, .12, 0xc02430, 0, lit=.2)] + [cyl(s * 1.05, 0, t * .35, .13, .08, .5, 0x4a2214, 12, .02) for s in (-1, 1) for t in (-1, 1)] + [box(.4 + i * .09, .762, -.15 + i * .07, .05, .05, .05, 0xd01c28, .008, rot=(0, i, 0), lit=.3) for i in range(2)]; model('mesa_dados', L)
    L = [limb([(0, 0, 0, .012), (0, .9, 0, .012)], 0xd8a840, 6, lit=.8)]
    for t, (r, y, m) in enumerate(((.95, 0, 12), (.62, -.32, 8), (.3, -.6, 5))):
        L.append(lathe([(r - .02, y), (r + .02, y), (r + .02, y + .05), (r - .02, y + .05)], 0, 0, 0, 0xe0b050, 28, lit=1.))
        for i in range(m): a = i / m * 2 * PI + t; x, z = math.cos(a) * r, math.sin(a) * r; L += [cyl(x, y + .05, z, .03, .02, .12, 0xf8f0e0, 8, lit=1), sph(x, y + .23, z, .045, 0xffdf9c, (.8, 1.5, .8), 8, glow=True), limb([(x * .05, y + .5, z * .05, .012), (x * .6, y + .25, z * .6, .012), (x, y + .05, z, .014)], 0xd8a840, 5, lit=.9)]; 
        for i in range(m * 2): a = i / m * PI; L.append(sph(math.cos(a) * r, y - .09, math.sin(a) * r, .035, 0xe8f4ff, (.7, 1.6, .7), 6, lit=1.4))
    model('candelabro', L)

# ------------------------------------------------------------------ ESCULTURAS Y ANIMALES
def paleta(a, b, f): return lambda x, y, z: a if f(x, y, z) else b
def cuadrupedo(kind):
    if kind == 'caballo':
        body = [limb([(0, 1.28, -.78, .1), (0, 1.3, -.66, .27), (0, 1.27, -.4, .33), (0, 1.2, 0, .32), (0, 1.24, .42, .31), (0, 1.3, .66, .22)], W, 14, flat=(.86, 1.08)), limb([(0, 1.32, .5, .24), (0, 1.6, .82, .17), (0, 1.9, 1.02, .13), (0, 2.02, 1.1, .11)], W, 12, flat=(.62, 1.15)), limb([(0, 2.06, 1.02, .1), (0, 1.99, 1.2, .115), (0, 1.84, 1.38, .08), (0, 1.74, 1.5, .062), (0, 1.7, 1.55, .04)], W, 10, flat=(.8, 1)), *[limb([(s * .05, 2.1, 1.02, .032), (s * .06, 2.24, 1.03, .008)], W, 6) for s in (-1, 1)], *[sph(s * .15, 1.05, z, .17, W, (.7, 1.5, 1)) for s in (-1, 1) for z in (-.58, .5)]]
        coat = lambda x, y, z: 0xf4f0ea; b = fuse(body, .04, coat, smooth=4, ratio=.3, lit=.1)
        L = [b, fuse([limb([(0, 2.14, 1.06, .04), (0, 2.05, .88, .06), (0, 1.8, .7, .07), (0, 1.5, .44, .05)], W, 8, flat=(.5, 1.4))], .03, lambda *a: 0x3a2a22, 2, .4), fuse([limb([(0, 1.42, -.78, .06), (0, 1.36, -.98, .08), (0, 1.0, -1.06, .09), (0, .62, -1.02, .03)], W, 8)], .035, lambda *a: 0x3a2a22, 2, .4), *[sph(s * .075, 1.96, 1.22, .022, K, seg=8) for s in (-1, 1)], prism([(-.42, 1.5), (.3, 1.56), (.34, 1.62), (-.1, 1.6), (-.4, 1.74)], .42, 0x7a3a1c, bev=.03)]
        model('caballo', L); model('caballo_pata', [fuse([limb([(0, .04, 0, .15), (0, -.25, .01, .11), (0, -.5, -.01, .068), (0, -.78, -.02, .048), (0, -.92, .01, .056)], W, 10)], .03, coat, 2, .4), cyl(0, -1.04, .02, .078, .06, .11, 0x2a2220, 12, .01)])
    if kind == 'tigre':
        def st(x, y, z): q = math.sin(z * 21 + math.sin(y * 9 + x * 3) * 1.3 + abs(x) * 7); return 0x26262c if q > .72 and y > .42 else 0xf6f4f0
        body = [limb([(0, .72, -.62, .14), (0, .76, -.48, .2), (0, .74, -.1, .21), (0, .74, .3, .22), (0, .8, .52, .19)], W, 14, flat=(.85, 1)), limb([(0, .82, .46, .18), (0, .94, .68, .16), (0, .98, .78, .15)], W, 12), sph(0, 1.0, .84, .165, W, (1.02, .95, 1)), sph(0, .945, .97, .085, W, (1.15, .85, 1)), *[sph(s * .115, 1.13, .8, .05, W, (1, 1.1, .5)) for s in (-1, 1)], limb([(0, .76, -.68, .05), (0, .6, -.9, .045), (0, .5, -1.12, .04), (0, .62, -1.3, .036)], W, 8), *[sph(s * .12, .62, z, .13, W, (.75, 1.5, 1)) for s in (-1, 1) for z in (-.46, .42)]]
        model('tigre', [fuse(body, .026, st, 3, .5, lit=.12), sph(0, .975, 1.052, .024, 0xd88a90, (1.3, .8, .7), 8), *[sph(s * .068, 1.03, .975, .021, 0x68b8e8, seg=8, lit=.5) for s in (-1, 1)], *[sph(s * .069, 1.03, .991, .01, K, seg=6) for s in (-1, 1)]]); model('tigre_pata', [fuse([limb([(0, .05, 0, .1), (0, -.15, .02, .082), (0, -.36, -.01, .06), (0, -.52, .0, .056)], W, 10), sph(0, -.565, .05, .068, W, (1, .62, 1.35))], .024, lambda x, y, z: 0x26262c if math.sin(y * 34) > .74 else 0xf6f4f0, 2, .5, lit=.12)])
def esculturas():
    st = 0xf2ecdf
    def dama(raise_arm, crown):  # figura con manto
        P = [lathe([(0, 0), (.34, 0), (.36, .05), (.3, .5), (.25, .85), (.2, 1.02), (.23, 1.25), (.21, 1.38), (.08, 1.46), (0, 1.46)], 0, 0, 0, W, 26, sc=(1, 1, .8), wave=(9, .07)), cyl(0, 1.4, 0, .062, .056, .16, W, 12), sph(0, 1.65, .01, .115, W, (.92, 1.18, 1)), sph(0, 1.62, .12, .022, W, (.8, 1.6, 1)), sph(0, 1.69, -.03, .128, W, (1, 1, 1)), sph(0, 1.68, -.14, .07, W), limb([(-.2, 1.36, 0, .07), (-.27, 1.12, .06, .06), (-.14, 1.0, .2, .05), (-.05, 1.02, .22, .04)], W, 10), limb([(.24, 1.36, .1, .1), (.0, 1.1, .2, .09), (-.24, .8, .1, .1), (-.26, .4, .0, .08)], W, 10)]
        P += [limb([(.2, 1.36, 0, .072), (.3, 1.6, .02, .06), (.34, 1.9, .06, .046), (.34, 2.02, .06, .05)], W, 10)] if raise_arm else [limb([(.2, 1.36, 0, .07), (.29, 1.14, .04, .058), (.34, .92, .14, .045), (.35, .86, .17, .045)], W, 10)]; return P
    model('estatua', [fuse(dama(False, 0), .028, st, 2, .32, lit=.55), box(0, -.5, 0, .9, .5, .9, st, .05, lit=.6), box(0, -.62, 0, 1.05, .14, 1.05, st, .03, lit=.6)])
    g = 0x74b09a; model('antorcha', [fuse(dama(True, 1), .026, lambda x, y, z: 0x6aa890 if math.sin(math.atan2(z, x) * 9) < -.2 and y < 1.3 else 0x82bfa8, 1, .4, lit=.7), *[limb([(math.sin(a) * .13, 1.76 + math.cos(a) * .02, .04 + 0 * a, .018), (math.sin(a) * .32, 1.8 + math.cos(a) * .24, .06, .004)], g, 6, lit=.8) for a in (-1.2, -.8, -.4, 0, .4, .8, 1.2)], lathe([(.03, 0), (.045, .1), (.1, .14), (.1, .18), (0, .18)], .34, 2.0, .06, g, 14, lit=.8), sph(.34, 2.27, .06, .075, 0xffc040, (1, 1.6, 1), 12, glow=True), box(-.13, .96, .22, .2, .3, .06, g, .01, rot=(.2, .3, .25), lit=.7)])
    wd = 0x7a5232; L = [fuse([prism([(-1.05, 0), (1.05, 0), (1.25, 1.6), (1.15, 3.3), (.8, 3.9), (-.8, 3.9), (-1.15, 3.3), (-1.25, 1.6)], 1.7, W, rot=(0, -PI / 2, 0), bev=.25), limb([(-1.15, 2.95, .85, .2), (-.5, 3.1, 1.05, .22), (0, 2.85, 1.1, .2), (.5, 3.1, 1.05, .22), (1.15, 2.95, .85, .2)], W, 10), limb([(0, 2.9, 1.0, .18), (0, 2.2, 1.2, .24), (0, 1.75, 1.25, .34)], W, 10), limb([(-.9, .95, .9, .16), (-.4, 1.35, 1.05, .17), (.4, 1.35, 1.05, .17), (.9, .95, .9, .16), (.4, .5, 1.0, .17), (-.4, .5, 1.0, .17), (-.9, .95, .9, .16)], W, 10)], .09, lambda x, y, z: 0x5e3c22 if math.sin(y * 13 + math.sin(x * 5)) > .55 else wd, 2, .3, lit=.7), box(0, .62, .86, 1.2, .62, .12, 0x1c0f08, .04)]
    L += [box(-.42 + i * .21, .98, .92, .17, .24, .1, 0xf6ecd2, .03, lit=.6) for i in range(5)] + [box(-.31 + i * .21, .62, .92, .17, .2, .1, 0xf6ecd2, .03, lit=.6) for i in range(4)] + [sph(s * .55, 2.45, .88, .27, 0xf0dcb0, (1.15, .8, .5), 14, lit=.7) for s in (-1, 1)] + [sph(s * .55, 2.45, 1.0, .13, 0xff8a20, (1, 1, .5), 10, glow=True) for s in (-1, 1)] + [limb([(math.sin(a) * .7, 3.8, math.cos(a) * .3, .16), (math.sin(a) * 1.2, 4.5, math.cos(a) * .4, .13), (math.sin(a) * 1.7, 4.9 - abs(a) * .25, math.cos(a) * .5, .03)], 0x2f8a56, 6, flat=(.4, 1.6), lit=.6) for a in (-1.4, -1, -.6, -.2, .2, .6, 1, 1.4)]; model('tiki', L)
    ct = 0xc8965a; L = [fuse([limb([(0, 1.35, -.95, .16), (0, 1.5, -.7, .36), (0, 1.55, 0, .42), (0, 1.5, .6, .36), (0, 1.5, .85, .2)], W, 14), sph(0, 2.02, -.05, .3, W, (.8, 1.05, 1.1)), limb([(0, 1.5, .8, .2), (0, 1.35, 1.15, .15), (0, 1.7, 1.45, .12), (0, 2.2, 1.55, .11)], W, 10), limb([(0, 2.3, 1.48, .13), (0, 2.28, 1.7, .12), (0, 2.2, 1.95, .08)], W, 10), *[limb([(s * .2, 1.35, z, .15), (s * .22, .8, z + .03, .08), (s * .22, .25, z, .06), (s * .22, .05, z + .05, .1)], W, 8) for s in (-1, 1) for z in (-.62, .6)], limb([(0, 1.5, -1.05, .05), (0, .95, -1.12, .04)], W, 6)], .05, ct, 3, .34, lit=.6), sph(.1, 2.33, 1.68, .025, K, seg=6), sph(-.1, 2.33, 1.68, .025, K, seg=6), box(0, 1.72, -.02, .95, .06, .8, 0xb02a2a, .02, lit=.7), box(0, 1.2, -.02, .98, .5, .55, 0xe0a030, .03, lit=.6)]; model('camello', L)
    L = [fuse([limb([(0, .98, -.34, .03), (0, 1.0, -.18, .14), (0, 1.02, .02, .18), (0, 1.05, .16, .11)], W, 12), limb([(0, 1.08, .14, .07), (0, 1.3, .26, .045), (0, 1.55, .16, .038), (0, 1.7, .22, .036), (0, 1.72, .32, .055)], W, 8)], .022, 0xff7a96, 2, .35, lit=.35), limb([(0, 1.72, .36, .036), (0, 1.67, .45, .026), (0, 1.6, .47, .01)], lambda x, y, z: K if y < 1.655 else 0xffe0d0, 8), limb([(.05, .95, 0, .018), (.05, .5, .03, .012), (.05, .02, 0, .013)], 0xf0708a, 6), limb([(-.05, .95, 0, .018), (-.05, .62, .12, .012), (-.05, .66, -.1, .012)], 0xf0708a, 6), sph(.035, 1.745, .34, .01, K, seg=6), sph(-.035, 1.745, .34, .01, K, seg=6)]; model('flamenco', L)
def utileria():
    hull = []; n = 14
    def sec(t): z = (t - .5) * 10; w = .72 * math.sin(max(.001, min(.999, t)) * PI) ** .55; y0 = .05 + abs(t - .5) ** 3.2 * 11 * (1.25 if t > .5 else 1); return z, w, y0, y0 + .5 - .2 * abs(t - .5)
    v, f = [], []
    for i in range(n + 1):
        z, w, a, b = sec(i / n); v += [(0, a, z), (w * .62, a + .1, z), (w, b, z), (w * .86, b, z), (0, a + .16, z), (-w * .86, b, z), (-w, b, z), (-w * .62, a + .1, z)]
    for i in range(n):
        for j in range(8): f.append((i * 8 + j, i * 8 + (j + 1) % 8, (i + 1) * 8 + (j + 1) % 8, (i + 1) * 8 + j))
    f += [tuple(range(8)), tuple(n * 8 + j for j in range(8))[::-1]]; o = fix(mesh_obj(v, f)); L = [Part(o, 0x15151c, .15), box(0, .34, -.2, .9, .12, .5, 0xb01c2c, .04, lit=.4), box(0, .42, -.46, .9, .5, .1, 0xb01c2c, .04, lit=.4), box(0, .34, 1.1, .8, .1, .4, 0xb01c2c, .04, lit=.4), limb([(0, 1.35, 4.9, .05), (0, 1.9, 5.05, .06), (0, 2.15, 4.9, .05)], 0xd8dce6, 8, lit=.5), *[box(0, 1.45 + i * .11, 5.06, .03, .06, .2, 0xd8dce6, 0, lit=.5) for i in range(5)], limb([(s * .7, .56, z, .02) for s in (1,) for z in (-3, 0, 3)], 0xe0b040, 6, lit=.5), limb([(-.7, .56, z, .02) for z in (-3, 0, 3)], 0xe0b040, 6, lit=.5)]; model('gondola', L)
    pt = [(-.72, -.55), (.72, -.55), (.76, .1), (.62, .7), (.3, 1.1), (-.05, 1.4), (-.4, 1.5), (-.68, 1.3), (-.76, .8)]; L = [prism(pt, .3, W, 0, .68, 0, .03, 3, axis='y', lit=.15), prism([(a * .97, b * .97) for a, b in pt], .03, W, .42, 1.25, 0, .01, rot=(0, 0, .75), axis='y', lit=.2), prism([(a * .9, b * .9) for a, b in pt], .012, 0xd8a040, 0, .955, .02, 0, axis='y', lit=.5), limb([(.6, .98, .5, .015), (.35, 1.45, .5, .015)], 0xd8a040, 6), box(0, .72, -.68, 1.42, .1, .3, W, .02, lit=.15), box(0, .815, -.68, 1.24, .018, .17, 0xfafafa, .003, lit=.4), *[box(-.57 + i * .1, .826, -.63, .055, .022, .1, K, .004) for i in range(12) if i % 7 not in (2, 6)], box(0, .98, -.42, .9, .34, .03, W, .01, rot=(-.25, 0, 0)), box(0, .42, -1.25, .8, .09, .36, K, .03), *[cyl(x, 0, z, .035, .06, .68, W, 10, .01) for x, z in ((-.6, -.4), (.6, -.4), (-.35, 1.15))], *[cyl(s * .32, 0, -1.25, .025, .025, .42, K, 8) for s in (-1, 1)]]; model('piano', L)
    L = []; base = lambda y, r, h: lathe([(0, 0), (r * .9, 0), (r, h * .3), (r, h), (r * .9, h), (r * .82, h * .55), (0, h * .5)], 0, y, 0, 0xf0e6d2, 36, lit=.5); L += [base(0, 2.2, .6), lathe([(.4, .3), (.3, .7), (.22, 1.1), (.34, 1.4), (.2, 1.5)], 0, 0, 0, 0xf0e6d2, 20, lit=.5), lathe([(0, 0), (.4, .05), (1.1, .3), (1.16, .36), (1.02, .34), (0, .14)], 0, 1.45, 0, 0xf0e6d2, 32, lit=.6), lathe([(.24, .1), (.16, .5), (.12, .8), (.2, .95)], 0, 1.5, 0, 0xf0e6d2, 16, lit=.6), lathe([(0, 0), (.2, .04), (.58, .2), (.62, .25), (.52, .23), (0, .1)], 0, 2.42, 0, 0xf0e6d2, 28, lit=.7), sph(0, 2.75, 0, .15, 0xf0e6d2, (1, 1.4, 1), 12, lit=.7), cyl(0, .42, 0, 1.85, 1.85, .02, 0x4ac0d0, 32, glow=True), cyl(0, 1.7, 0, .95, .95, .02, 0x4ac0d0, 28, glow=True)]; model('fuente', L)
    L = [limb([(0, .95, -.62, .2), (0, 1.0, -.5, .33), (0, 1.02, 0, .36), (0, 1.05, .5, .33), (0, 1.02, .66, .2)], 0x6a4024, 16), box(0, 1.33, -.05, .5, .08, .6, 0xa06a3a, .03), limb([(0, 1.4, .14, .05), (0, 1.5, .2, .04)], 0xa06a3a, 8), limb([(-.55, 1.35, .72, .02), (-.34, 1.2, .66, .055), (0, 1.16, .66, .07), (.34, 1.2, .66, .055), (.55, 1.35, .72, .02)], 0xe8dcc0, 8), cyl(0, .1, 0, .22, .14, .62, 0x33363e, 16, .02), cyl(0, 0, 0, .7, .66, .1, 0x33363e, 24, .02)]; model('toro', L)
    # palma con foliolos
    tr = [(math.sin(t * 1.0) * .7, t * 10.4, 0, .34 - .13 * t + (.1 if t < .06 else 0) + .015 * (i % 2)) for i, t in enumerate([j / 13 for j in range(14)])]; tx, ty = tr[-1][0], tr[-1][1]
    L = [limb(tr, lambda x, y, z: 0xa89274 if int(y * 1.35) % 2 else 0x8e7a5e, 8, lit=.3)]; v, f = [], []; rn = np.random.default_rng(4)
    for k in range(18):
        a = k / 18 * 2 * PI + (k % 2) * .2; up = (1.35, .7, .05)[k % 3]; R = 3.5 + (k % 3) * .3; m = 17; d = Vector((math.cos(a), 0, math.sin(a))); sd = Vector((-math.sin(a), 0, math.cos(a))); q = []
        for i in range(m + 1): t = i / m; q.append(Vector((tx, ty, 0)) + d * (t * R) + Vector((0, up * t * 2.1 - t * t * (2.4 + up * .6), 0)))
        for i in range(m):
            t = (i + .5) / m; wl = .92 * math.sin(min(1, t * .95 + .16) * PI) + .1; mid = (q[i] + q[i + 1]) / 2
            for s in (-1, 1):
                b = len(v); v += [q[i], q[i + 1], mid + d * .5 + sd * s * wl + Vector((0, -.34 * wl - .06, 0))]; f.append((b, b + 1, b + 2) if s > 0 else (b + 1, b, b + 2))
    o = mesh_obj(v, f); L += [Part(o, lambda x, y, z: 0x6a9c4a if math.hypot(x - tx, z) > 2 else 0x4a7a3a, .4, angle=20), sph(tx, ty - .25, 0, .42, 0x7a6236, (1, 1.2, 1), 8, lit=.4)]; model('palmera', L, ao=.8)

for f in ('letreros.py', 'iconos.py', 'esfinge.py'): exec(compile(open(os.path.join(HERE, f)).read(), f, 'exec'))
SOLO = os.environ.get('SOLO')
if SOLO: globals()[SOLO](); bpy.ops.wm.save_as_mainfile(filepath=os.environ['SALIDA']); sys.exit()
persona(); coches(); deportivo(); casino(); cuadrupedo('caballo'); cuadrupedo('tigre'); esculturas(); utileria(); letrero_ti(); iconos()
js = '/* Generado por blender/modelos.py: no editar a mano. */\nwindow.MODELOS=' + json.dumps(OUT, separators=(',', ':')) + ';\n'
open(os.path.join(HERE, '..', 'js', 'modelos.js'), 'w').write(js); print('modelos.js', len(js) // 1024, 'KB')
# acomoda todo en una vitrina y guarda el .blend
mat = bpy.data.materials.new('ColorPorVertice'); mat.use_nodes = True; nt = mat.node_tree; bs = next(n for n in nt.nodes if n.type == 'BSDF_PRINCIPLED'); at = nt.nodes.new('ShaderNodeVertexColor'); at.layer_name = 'Col'; nt.links.new(at.outputs['Color'], bs.inputs['Base Color']); bs.inputs['Roughness'].default_value = .5
x = 0.; row = 0.; hi = 0.
for o in SHOW:
    o.data.materials.clear(); o.data.materials.append(mat); s = 1 if max(o.dimensions) < 14 else 14 / max(o.dimensions); o.scale = (s, s, s); w = max(o.dimensions.x, 1.) * 1 + 1.4
    if x + w > 44: x = 0.; row -= hi + 2.5; hi = 0.
    o.location = (x + w / 2, row, 0); x += w; hi = max(hi, o.dimensions.y)
bpy.ops.wm.save_as_mainfile(filepath=os.path.join(HERE, 'modelos.blend'), compress=True)
