"""Empaca la dealer de dealer2.py en js/dealer2.js: una sola malla con esqueleto (dedos incluidos), partes por material
y texturas dentro. Añade huesos de giro en brazo y antebrazo y reparte en ellos los pesos, para que al girar la muñeca
la manga y la piel giren poco a poco a lo largo del antebrazo (como un brazo de verdad) y no se retuerzan en un punto.

    python empaca2.py -- <dealer.blend> <salida.js>
Ejes de salida (los del juego): ella mira a +Z, su izquierda es +X, arriba +Y, en metros."""
import sys, os, bpy, json, base64, tempfile, numpy as np
a = sys.argv[sys.argv.index('--') + 1:]; SRC, OUT = a[0], a[1]
bpy.ops.wm.open_mainfile(filepath=SRC)
rig = [o for o in bpy.data.objects if o.type == 'ARMATURE'][0]; ALTO = 1.035; ADELANTE = .42
G = lambda v: (v[0] * ALTO, v[2] * ALTO, -v[1] * ALTO)                     # Blender (Z arriba, mira a -Y) -> juego
# --- huesos, padres antes que hijos, más los de giro ---
H = []; idx = {}
def baja(b, p):
    idx[b.name] = len(H); H.append({'n': b.name, 'p': p, 'h': [round(x, 5) for x in G(b.head_local)]}); i = idx[b.name]
    for c in b.children: baja(c, i)
for b in rig.data.bones:
    if not b.parent: baja(b, -1)
for l in 'lr':
    for n in ('upperarm', 'lowerarm'):
        idx[n + '_twist_' + l] = len(H); H.append({'n': n + '_twist_' + l, 'p': idx[n + '_' + l], 'h': H[idx[n + '_' + l]]['h']})
head = lambda n: np.array(rig.data.bones[n].head_local)
TRAMO = {}
for l in 'lr':
    TRAMO['upperarm_' + l] = (head('upperarm_' + l), head('lowerarm_' + l), 'upperarm_twist_' + l, .12, .88)
    TRAMO['lowerarm_' + l] = (head('lowerarm_' + l), head('hand_' + l), 'lowerarm_twist_' + l, .08, .92)
ss = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(min(1, max(0, (x - a) / (b - a))))
# --- mallas ---
PARTE = {'piel': [], 'ojo': [], 'cejas': [], 'pestanas': [], 'pelo': [], 'camisa': [], 'negro': []}
def clase(o, m):
    n = o.name
    if n == 'cuerpo': return 'piel'
    if n == 'ojos': return 'ojo'
    if n in ('cejas', 'pestanas', 'pelo'): return n
    if n == 'ropa' and m and m.name.startswith('camisa'): return 'camisa'
    return 'negro'
dg = bpy.context.evaluated_depsgraph_get()
for o in bpy.data.objects:
    if o.type != 'MESH': continue
    for m in o.modifiers:
        if m.type == 'ARMATURE': m.show_viewport = False
dg = bpy.context.evaluated_depsgraph_get(); dg.update()
VP, VN, VU, VI, VW = [], [], [], [], []; nv = 0
for o in sorted(bpy.data.objects, key=lambda o: o.name):
    if o.type != 'MESH': continue
    e = o.evaluated_get(dg); me = e.to_mesh(); me.calc_loop_triangles(); uv = me.uv_layers.active.data if me.uv_layers.active else None
    gn = [g.name for g in o.vertex_groups]; cn = me.corner_normals; mapa = {}
    for t in me.loop_triangles:
        cl = clase(o, o.material_slots[t.material_index].material if o.material_slots else None); tri = []
        for li in t.loops:
            vi = me.loops[li].vertex_index; n = cn[li].vector; u = uv[li].uv if uv else (0, 0); k = (vi, round(u[0], 4), round(u[1], 4), round(n[0], 1), round(n[1], 1), round(n[2], 1))
            j = mapa.get(k)
            if j is None:
                v = me.vertices[vi]; w = {}
                for g in v.groups:
                    b = gn[g.group]
                    if b not in idx or g.weight < 1e-4: continue
                    if b in TRAMO:
                        p0, p1, tw, t0, t1 = TRAMO[b]; ax = p1 - p0; s = ss(t0, t1, float(np.dot(np.array(v.co) - p0, ax) / np.dot(ax, ax)))
                        w[idx[b]] = w.get(idx[b], 0) + g.weight * (1 - s); w[idx[tw]] = w.get(idx[tw], 0) + g.weight * s
                    else: w[idx[b]] = w.get(idx[b], 0) + g.weight
                ws = sorted(w.items(), key=lambda x: -x[1])[:4]; tot = sum(x[1] for x in ws) or 1
                if not ws: ws = [(idx['head'] if o.name in ('ojos', 'cejas', 'pestanas', 'pelo') else idx['spine_03'], 1)]; tot = 1
                ws += [(0, 0)] * (4 - len(ws)); j = mapa[k] = nv; nv += 1
                VP.append(G(v.co)); VN.append((n[0], n[2], -n[1])); VU.append((u[0], 1 - u[1])); VI.append([x[0] for x in ws]); VW.append([x[1] / tot for x in ws])
            tri.append(j)
        PARTE[cl].append(tri)
    e.to_mesh_clear(); print('MALLA', o.name, len(mapa))
P = np.array(VP, np.float32); mn, mx = P.min(0), P.max(0); q = np.round((P - mn) / (mx - mn) * 65535).astype(np.uint16)
N = np.clip(np.round(np.array(VN) * 127), -127, 127).astype(np.int8); U = np.round(np.clip(np.array(VU), 0, 1) * 65535).astype(np.uint16)
SI = np.array(VI, np.uint8); W = np.array(VW); W8 = np.round(W * 255).astype(np.int32); W8[:, 0] += 255 - W8.sum(1); W8 = W8.astype(np.uint8)
partes, I = [], []
for k, tr in PARTE.items():
    if tr: partes.append({'n': k, 'i0': len(I) * 3, 'ni': len(tr) * 3}); I += tr
I = np.array(I, np.uint32); secc = {}; buf = b''
for k, arr in (('P', q), ('N', N), ('U', U), ('SI', SI), ('SW', W8), ('I', I)):
    buf += b'\0' * (-len(buf) % 4); secc[k] = len(buf); buf += arr.tobytes()
# --- texturas ---
sc = bpy.context.scene; sc.view_settings.view_transform = 'Standard'; tmp = tempfile.mkdtemp()
def tex(nombre, lado, fmt, cal=88):
    im = next((i for i in bpy.data.images if i.name.startswith(nombre)), None)
    if not im: print('SIN TEXTURA', nombre); return None
    im = im.copy(); im.scale(lado, lado); sc.render.image_settings.file_format = fmt; sc.render.image_settings.quality = cal; sc.render.image_settings.color_mode = 'RGBA' if fmt != 'JPEG' else 'RGB'
    p = os.path.join(tmp, nombre + ('.jpg' if fmt == 'JPEG' else '.webp' if fmt == 'WEBP' else '.png')); im.save_render(p, scene=sc); d = open(p, 'rb').read(); print('TEX', nombre, lado, fmt, len(d) // 1024, 'KB')
    return 'data:image/' + ('jpeg' if fmt == 'JPEG' else 'webp' if fmt == 'WEBP' else 'png') + ';base64,' + base64.b64encode(d).decode()
TEX = {'piel': tex('young_lightskinned_female_diffuse', 1024, 'JPEG', 90), 'ojo': tex('brown', 128, 'JPEG'), 'cejas': tex('eyebrow003', 256, 'WEBP', 85), 'pestanas': tex('eyelashes02', 256, 'WEBP', 85), 'pelo': tex('ponytail01_diffuse', 1024, 'WEBP', 82), 'camisa': tex('camisa_blanca', 1024, 'JPEG', 86)}
for p in partes: p['tex'] = TEX.get(p['n'])
D = {'verts': nv, 'tris': len(I), 'min': [float(x) for x in mn], 'max': [float(x) for x in mx], 'adelante': ADELANTE, 'huesos': H, 'partes': partes, 'secc': secc, 'bin': base64.b64encode(buf).decode()}
open(OUT, 'w').write('/* Generado por blender/dealer2/empaca2.py. Cuerpo y esqueleto: MakeHuman / MPFB2 (CC0). No editar a mano. */\nwindow.DEALER2=' + json.dumps(D, separators=(',', ':')) + ';\n')
print('LISTO', nv, 'vertices', len(I), 'triangulos', len(H), 'huesos', os.path.getsize(OUT) // 1024, 'KB', [(p['n'], p['ni'] // 3) for p in partes])
