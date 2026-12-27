"""Saca la escena de blender/mesa_hd/mesa_hd.py (mesa, sillas, dealer, mano y la sala del render) para Unreal Engine.

Uso:  python exporta_mesa.py -- --out CARPETA [--dealer ../blender/mesa_hd/dealer.glb]
Deja en CARPETA:
  mesa.glb    la geometría con sus materiales (color, rugosidad, relieve, laca, pelusa, vidrio, lo que brilla).
              Cada grupo que se repite (el conjunto de mesa y sillas, la máquina, sus luces) va una sola vez y se coloca muchas.
  mesa.json   luces (potencia de Blender en watts, color, cono) y cámaras, en metros y ejes de Blender,
              para que monta_mesa.py las ponga en Unreal con las mismas proporciones.
Blender (x, y, z) en metros  ->  Unreal (x, -y, z) en centímetros.
"""
import bpy, os, sys, json, math, runpy
from mathutils import Matrix
import numpy as np
from PIL import Image

A = sys.argv[sys.argv.index('--') + 1:] if '--' in sys.argv else []
def arg(k, d=None): return A[A.index('--' + k) + 1] if '--' + k in A else d
AQUI = os.path.dirname(os.path.abspath(__file__)); MH = os.path.join(AQUI, '..', 'blender', 'mesa_hd')
OUT = os.path.abspath(arg('out', 'salida')); os.makedirs(os.path.join(OUT, 'tex'), exist_ok=True)

# 1) la escena, tal cual la arma mesa_hd.py (sin render ni horneado)
sys.argv = [sys.argv[0], '--', '--tex', os.path.join(MH, 'tex'), '--ph', os.path.join(MH, 'ph')] + (['--dealer', os.path.abspath(arg('dealer')), '--pose', arg('pose', 'base')] if arg('dealer') else [])
G = runpy.run_path(os.path.join(MH, 'mesa_hd.py'))
S = bpy.context.scene; VL = bpy.context.view_layer
CONJ, MANO, SALA, MAQ, MAQ_L, NADA = G['CONJ'], G['MANO'], G['SALA'], G['MAQ'], G['MAQ_L'], G['NADA']

# 2) materiales que el formato glTF entiende: imagen directa al color, rugosidad ya ajustada en la imagen, sin ruidos de nodos
def previo(s): return s.links[0].from_node if s.is_linked else None
def imagen_arriba(n, visto=None):
    visto = visto or set()
    if n is None or n in visto: return None
    visto.add(n)
    if n.type == 'TEX_IMAGE': return n
    for s in n.inputs:
        r = imagen_arriba(previo(s), visto)
        if r: return r
    return None
for m in bpy.data.materials:
    if not m.use_nodes: continue
    nt = m.node_tree; b = next((n for n in nt.nodes if n.type == 'BSDF_PRINCIPLED'), None)
    if not b: continue
    # color: imagen sola, o imagen x un color fijo (eso sí pasa como factor de color); lo demás (ruidos) se quita
    n = previo(b.inputs['Base Color'])
    if n and n.type != 'TEX_IMAGE':
        simple = n.type == 'MIX' and n.blend_type == 'MULTIPLY' and previo(n.inputs[6]) and previo(n.inputs[6]).type == 'TEX_IMAGE' and not n.inputs[7].is_linked
        if not simple:
            t = imagen_arriba(n)
            for l in list(b.inputs['Base Color'].links): nt.links.remove(l)
            if t: nt.links.new(t.outputs['Color'], b.inputs['Base Color'])
    # rugosidad: imagen x k + c  ->  imagen nueva ya ajustada
    n = previo(b.inputs['Roughness'])
    if n and n.type == 'MATH':
        t = imagen_arriba(n); k, c = (n.inputs[1].default_value, n.inputs[2].default_value) if n.operation == 'MULTIPLY_ADD' else (n.inputs[1].default_value, 0.)
        for l in list(b.inputs['Roughness'].links): nt.links.remove(l)
        if t:
            a = np.asarray(Image.open(bpy.path.abspath(t.image.filepath)).convert('L'), np.float32) / 255.
            p = os.path.join(OUT, 'tex', m.name + '_rug.jpg'); Image.fromarray((np.clip(a * k + c, 0, 1) * 255 + .5).astype(np.uint8)).save(p, quality=92)
            t2 = nt.nodes.new('ShaderNodeTexImage'); t2.image = bpy.data.images.load(p); t2.image.colorspace_settings.name = 'Non-Color'
            if t.inputs['Vector'].is_linked: nt.links.new(t.inputs['Vector'].links[0].from_socket, t2.inputs['Vector'])
            nt.links.new(t2.outputs['Color'], b.inputs['Roughness'])
    # relieve: solo mapas de normales
    n = previo(b.inputs['Normal'])
    if n and n.type != 'NORMAL_MAP':
        for l in list(b.inputs['Normal'].links): nt.links.remove(l)

# 3) geometría: cada colección que se repite se vuelve una sola malla (con sus materiales) y se coloca donde iba cada copia
def incluye(lc):
    lc.exclude = False
    for ch in lc.children: incluye(ch)
incluye(VL.layer_collection); VL.update()
TMP = bpy.data.collections.new('ue'); S.collection.children.link(TMP)
def junta(objs, nombre, local=None):
    """una malla con todas las piezas (modificadores aplicados); local: matriz que se quita (para dejarla en ejes del grupo)"""
    dg = bpy.context.evaluated_depsgraph_get(); nuevos = []
    for o in objs:
        if o.type != 'MESH' or not o.data.polygons: continue
        me = bpy.data.meshes.new_from_object(o.evaluated_get(dg), preserve_all_data_layers=True, depsgraph=dg)
        n = bpy.data.objects.new(nombre, me); n.matrix_world = o.matrix_world.copy(); TMP.objects.link(n); nuevos.append(n)
    if not nuevos: return None
    VL.update()
    with bpy.context.temp_override(active_object=nuevos[0], object=nuevos[0], selected_objects=nuevos, selected_editable_objects=nuevos): bpy.ops.object.join()
    o = nuevos[0]; o.name = nombre; o.data.name = nombre
    o.data.transform(o.matrix_world); o.matrix_world = Matrix.Identity(4)      # la malla queda en ejes del grupo: sin esto las copias salían desplazadas por la primera pieza
    for me in [x for x in bpy.data.meshes if x.users == 0]: bpy.data.meshes.remove(me)
    return o
def vacia(c):
    return not any(o.type == 'MESH' for o in c.all_objects)
copias = [o for o in SALA.objects if o.instance_type == 'COLLECTION' and o.instance_collection]
grupos = {}
for c in [CONJ, MAQ] + list(MAQ_L):
    if c is NADA or vacia(c): continue
    grupos[c.name] = junta(list(c.all_objects), 'g_' + c.name)
piezas = []
for e in copias:
    g = grupos.get(e.instance_collection.name)
    if g: n = bpy.data.objects.new(e.name, g.data); n.matrix_world = e.matrix_world.copy(); TMP.objects.link(n); piezas.append(n)
    bpy.data.objects.remove(e)
for nombre, o in grupos.items():
    if nombre != CONJ.name: bpy.data.objects.remove(o)          # la máquina y sus luces solo existen como copias
    else: o.name = 'mesa_principal'; piezas.append(o)
sala = junta([o for o in SALA.objects if o.type == 'MESH'], 'sala'); mano = junta(list(MANO.all_objects), 'mano')
dealer = junta([G['DEALER']], 'dealer') if G.get('DEALER') else None
piezas += [o for o in (sala, mano, dealer) if o]

# 4) luces y cámaras a un JSON (el formato glTF no lleva luces de área ni el tamaño de la fuente)
def m4(o): return [list(r) for r in o.matrix_world]
luces = [dict(nombre=o.name, tipo=o.data.type, m=m4(o), w=o.data.energy, color=list(o.data.color), cono=getattr(o.data, 'spot_size', 0.), mezcla=getattr(o.data, 'spot_blend', 0.),
              radio=getattr(o.data, 'shadow_soft_size', 0.), lado=getattr(o.data, 'size', 0.)) for o in S.objects if o.type == 'LIGHT']
cams = [dict(nombre=o.name, m=m4(o), fov_v=2 * math.degrees(math.atan(12 / o.data.lens)), foco=o.data.dof.focus_distance, f=o.data.dof.aperture_fstop) for o in S.objects if o.type == 'CAMERA']
fondo = S.world.node_tree.nodes['Background']
json.dump(dict(luces=luces, camaras=cams, fondo=[v * fondo.inputs[1].default_value for v in fondo.inputs[0].default_value[:3]],
               piezas=[dict(nombre=o.name, malla=o.data.name, m=m4(o)) for o in piezas]), open(os.path.join(OUT, 'mesa.json'), 'w'))

# 5) el GLB: solo las piezas nuevas
for o in list(S.objects):
    if o not in piezas: bpy.data.objects.remove(o)
VL.update(); tris = {}
for o in piezas: tris[o.data.name] = sum(len(p.vertices) - 2 for p in o.data.polygons)
bpy.ops.export_scene.gltf(filepath=os.path.join(OUT, 'mesa.glb'), export_format='GLB', export_apply=False, export_yup=True, export_cameras=False, export_lights=False,
                          export_image_format='AUTO', export_jpeg_quality=92, export_tangents=False, export_animations=False, export_skins=False, export_morph=False)
print('piezas:', len(piezas), 'mallas:', tris, 'luces:', len(luces), 'cámaras:', len(cams), 'glb MB:', round(os.path.getsize(os.path.join(OUT, 'mesa.glb')) / 1e6, 1))
print('EXPORTA_FIN')
