"""Piezas del Paris hechas en Meshy a partir de las vistas del casino que dio el usuario: ópera, torre, hotel, globo y arco.
Se importan, se llevan a tamaño real y se ponen en su lugar. Carpeta con los GLB: variable CUADRA_MESHY (archivos opera_l.glb, torre_l.glb…)."""
import os, math
import bpy
from mathutils import Matrix, Vector

# nombre: (eje de medida, metros, x del frente o del centro, y del centro, z, ancla)   x crece al oriente, y al norte; el frente de cada pieza mira al poniente (la avenida)
# Acomodo según las fotos aéreas del frente: de norte a sur ala, pata de la torre, ópera, arco (atrás) y globo; el hotel al fondo.
LUGAR = {'ala': ('ancho', 45., 41., 312., 0., 'frente'),
         'torre': ('alto', 164.6, 86., 270., 0., 'centro'),          # 540 pies. Girada 45°: una sola pata baja a la plaza y las otras tres entran por el techo del casino
         'ala_torre': ('ancho', 42., 61., 269., 0., 'frente'),        # la misma ala otra vez: la galería del casino detrás de la pata del frente
         'opera': ('ancho', 50., 41., 222., 0., 'frente'),
         'fuente': ('ancho', 12., 32., 222., 0., 'centro'),
         'arco': ('alto', 33., 92., 184., 0., 'centro'),
         'globo': ('alto', 31., 38., 162., 21.2, 'centro'),
         'hotel': ('ancho', 122., 148., 292., 0., 'frente'),
         # Aladdin: medidas del informe de fachada (puerta de 18.5 × 23.2 m, alminar a 32 m, hotel de 122 m); va sobre la plaza elevada, a 2.4 m
         'alpuerta': ('ancho', 36.6, 38.5, 123.6, 2.4, 'frente'),
         'alcasino': ('alto', 30., 39.5, 91.5, 2.4, 'frente'),
         'alhotel': ('alto', 122., 128., 75., 0., 'frente'),
         'alanuncio': ('alto', 34., 30., 36., 0., 'frente')}
ARCHIVO = {'ala_torre': 'ala'}
GIRO = {'torre': math.radians(45.)}
BASE = {'torre': 62.5, 'alhotel': 150., 'alcasino': 33.}                                                # la original mide 125 m de lado en la base; a media escala, 62.5
TINTE = {'torre': (.7, 1.4)}                                        # (saturación, luz): beige grisáceo como en las fotos de día, no café


def hay(nombre):
    c = os.environ.get('CUADRA_MESHY'); return bool(c) and os.path.exists(f'{c}/{ARCHIVO.get(nombre, nombre)}_l.glb')


def tinte(m, sat, luz):
    import numpy as np
    n = next((l.from_node for l in m.node_tree.links if l.to_socket.name == 'Base Color' and l.from_node.type == 'TEX_IMAGE'), None)
    if not n: print('sin textura de color', m.name); return
    im = n.image; a = np.empty(len(im.pixels), 'f'); im.pixels.foreach_get(a); a = a.reshape(-1, 4); g = a[:, :3].mean(1, keepdims=True); a[:, :3] = np.clip((g + (a[:, :3] - g) * sat) * luz, 0, 1)
    im.pixels.foreach_set(a.ravel()); im.update(); im.pack()


def pieza(ruta, nombre, z0=0.):
    eje, m, x, y, z, ancla = LUGAR[nombre]; antes = set(bpy.data.objects); bpy.ops.import_scene.gltf(filepath=ruta)
    nuevos = [o for o in bpy.data.objects if o not in antes]; mallas = [o for o in nuevos if o.type == 'MESH']; bpy.context.view_layer.update()
    P = [o.matrix_world @ Vector(c) for o in mallas for c in o.bound_box]; lo = [min(p[i] for p in P) for i in range(3)]; hi = [max(p[i] for p in P) for i in range(3)]
    k = m / (hi[0] - lo[0] if eje == 'ancho' else hi[2] - lo[2]); base = Matrix.Translation((-(lo[0] + hi[0]) / 2, -(lo[1] if ancla == 'frente' else (lo[1] + hi[1]) / 2), -lo[2]))
    q = BASE[nombre] / (hi[0] - lo[0]) if nombre in BASE else k
    T = Matrix.Translation((x, y, z0 + z)) @ Matrix.Rotation(-math.pi / 2 + GIRO.get(nombre, 0.), 4, 'Z') @ Matrix.Diagonal((q, q, k, 1.)) @ base      # el frente del GLB (−Y en Blender) pasa a mirar al poniente (−X)
    for i, o in enumerate(mallas): w = T @ o.matrix_world; o.parent = None; o.matrix_world = w; o.name = f'meshy_{nombre}{i or ""}'
    for o in nuevos:
        if o not in mallas: bpy.data.objects.remove(o)
    for o in mallas:
        for s in o.material_slots:
            if s.material: s.material.name = 'meshy_' + nombre
            if nombre in TINTE: tinte(s.material, *TINTE[nombre])
    print('pieza', nombre, [round((hi[i] - lo[i]) * k, 1) for i in range(3)], 'm', sum(len(o.data.polygons) for o in mallas), 'caras', flush=True); return mallas


def piezas(carpeta, z0=0.):
    r = []
    for n in LUGAR:
        f = f'{carpeta}/{ARCHIVO.get(n, n)}_l.glb'
        if os.path.exists(f): pieza(f, n, z0); r.append(n)
    return r
