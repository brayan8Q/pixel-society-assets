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
