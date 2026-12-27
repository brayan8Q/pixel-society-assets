"""Empaca la mano con dedos articulados para el juego:  python manos.py manos/mano_derecha.glb ../../js/manos_hd.js

Ejes de la mano (mano derecha): origen en la muñeca, +Z hacia los dedos, +Y el dorso, +X el lado del pulgar.
Los huesos se guardan sin giro propio (solo su posición), en cadena: muñeca -> metacarpo -> falanges -> punta.
"""
import bpy, sys, json, base64, struct
import numpy as np
from mathutils import Vector
src, out = sys.argv[-2], sys.argv[-1]
bpy.ops.wm.read_factory_settings(use_empty=True); bpy.ops.import_scene.gltf(filepath=src)
arm = [o for o in bpy.data.objects if o.type == 'ARMATURE'][0]; me = max([o for o in bpy.data.objects if o.type == 'MESH'], key=lambda o: len(o.data.vertices))
C = lambda v: np.array((v.y, v.x, -v.z))                      # ejes de Blender del archivo -> ejes de la mano
W0 = C(arm.matrix_world @ arm.data.bones['wrist'].head_local)
DEDOS = ('thumb', 'index-finger', 'middle-finger', 'ring-finger', 'pinky-finger')
orden = ['wrist']; padre = {'wrist': None}
for d in DEDOS:
    cad = [b.name for b in arm.data.bones if b.name.startswith(d)]
    cad.sort(key=lambda n: ['metacarpal', 'proximal', 'intermediate', 'distal', 'tip'].index(n.split('-')[-1]))
    for i, n in enumerate(cad): padre[n] = cad[i - 1] if i else 'wrist'; orden.append(n)
H = {n: C(arm.matrix_world @ arm.data.bones[n].head_local) - W0 for n in orden}
m = me.data; m.calc_loop_triangles(); n = len(m.vertices)
P = np.array([C(me.matrix_world @ v.co) - W0 for v in m.vertices]); N = np.array([C(me.matrix_world.to_3x3() @ v.normal) for v in m.vertices]); N /= np.linalg.norm(N, axis=1)[:, None]
gi = {g.index: orden.index(g.name) for g in me.vertex_groups if g.name in orden}
SI = np.zeros((n, 4), np.uint8); SW = np.zeros((n, 4))
for v in m.vertices:
    gs = sorted([(g.weight, gi[g.group]) for g in v.groups if g.group in gi and g.weight > 0], reverse=True)[:4]; t = sum(w for w, _ in gs) or 1
    for k, (w, i) in enumerate(gs): SI[v.index, k] = i; SW[v.index, k] = w / t
T = np.array([t.vertices[:] for t in m.loop_triangles], np.uint16)
# proporción: la mano de origen tiene los dedos muy delgados para su largo; se engrosan alrededor de su hueso (más en la base que en la
# punta), se acortan un poco y la palma gana cuerpo, para que quede una mano de mujer real (17 cm de largo, dedos de 16-18 mm)
GRUESO, LARGO = 1.17, .95
hijo = {padre[k]: k for k in orden if padre[k] and padre[k] != 'wrist'}
for d in DEDOS:                                              # acorta cada falange desde el nudillo (mueve huesos y vértices igual)
    cad = [k for k in orden if k.startswith(d) and 'metacarpal' not in k] if d != 'thumb' else [k for k in orden if k.startswith('thumb')][1:]
    for j in range(1, len(cad)):
        a0, b0 = H[cad[j - 1]].copy(), H[cad[j]].copy(); mov = (b0 - a0) * (LARGO - 1)
        ids = [orden.index(k) for k in cad[j:]]
        for i in range(n):
            w = sum(SW[i, k] for k in range(4) if SI[i, k] in ids)
            if w > 0: P[i] += mov * w
        for k in cad[j:]: H[k] = H[k] + mov
for i in range(n):
    q = np.zeros(3); wt = 0
    for k in range(4):
        b = orden[SI[i, k]]; w = SW[i, k]
        if w <= 0 or b == 'wrist' or 'metacarpal' in b and not b.startswith('thumb'): continue
        a0 = H[b]; b0 = H[hijo[b]] if b in hijo else H[b] + (H[b] - H[padre[b]]) * .5; e = b0 - a0; L = np.linalg.norm(e) or 1; e = e / L
        r = (P[i] - a0) - e * (P[i] - a0).dot(e); g = GRUESO - (.07 if b.endswith('distal') or b.endswith('tip') else 0)
        q += r * (g - 1) * w; wt += w
    P[i] += q
    if wt < .5: P[i, 1] *= 1 + .10 * (1 - wt * 2)            # palma y dorso con más cuerpo
# uñas: la parte de arriba de la última falange
una = np.zeros(n)
for d in DEDOS:
    dist, tip = (d + '-phalanx-distal', d + '-tip') if d != 'thumb' else ('thumb-phalanx-distal', 'thumb-tip')
    a, b = H[dist], H[tip]; eje = (b - a); L = np.linalg.norm(eje); eje /= L
    dorso = np.array((0, 1., 0)) if d != 'thumb' else (H['thumb-phalanx-distal'] - H['index-finger-phalanx-proximal'])
    dorso = dorso - eje * dorso.dot(eje); dorso /= np.linalg.norm(dorso)
    for i in range(n):
        if orden[SI[i, 0]] in (dist, tip):
            s = (P[i] - a).dot(eje) / L; r = P[i] - a - eje * (P[i] - a).dot(eje); rn = np.linalg.norm(r) or 1
            una[i] = max(0., min(1., (s - .25) * 6)) * max(0., min(1., (r.dot(dorso) / rn - .55) * 5)) * max(0., min(1., (1.25 - s) * 6))
# detalle de la piel: pliegues (donde un vértice se reparte entre dos huesos hay una articulación), palma y yemas
pliegue = np.clip((1 - SW.max(1)) * 2.2, 0, 1); palma = np.clip(-N[:, 1] * 1.4 - .1, 0, 1)
yema = np.array([1. if orden[SI[i, 0]].endswith('tip') else .55 if orden[SI[i, 0]].endswith('distal') else 0. for i in range(n)])
W8 = np.round(SW * 255).astype(np.uint8)
binario = P.astype('<f4').tobytes() + np.round(N * 127).astype(np.int8).tobytes() + SI.tobytes() + W8.tobytes() + np.round(np.stack([una, pliegue, palma, yema], 1) * 255).astype(np.uint8).tobytes()
binario += b'\0' * (-len(binario) % 2) + T.astype('<u2').tobytes()
D = dict(verts=n, tris=len(T), huesos=[dict(n=k, p=orden.index(padre[k]) if padre[k] else -1, h=[round(float(x), 5) for x in H[k]]) for k in orden], bin=base64.b64encode(binario).decode())
open(out, 'w').write('/* Generado por blender/mesa_hd/manos.py a partir de manos/mano_derecha.glb (MIT, Copyright (c) 2019 Amazon). No editar a mano. */\nwindow.MANOS_HD=' + json.dumps(D, separators=(',', ':')) + ';\n')
print('verts', n, 'tris', len(T), 'huesos', len(orden), 'uñas', int((una > .5).sum()), 'caja', P.min(0).round(3), P.max(0).round(3))
for k in orden: print(k, padre[k], H[k].round(3))
