"""Dealer nueva: cuerpo humano de MakeHuman (MPFB2, CC0) con esqueleto completo, dedos incluidos.

Uso (Blender 4.2+ con la extensión MPFB2 instalada como bl_ext.user_default.mpfb):
    python dealer2.py -- <carpeta base de assets de MakeHuman> <ojos low-poly.mhclo> <salida.blend>

Arma el cuerpo, le pone esqueleto "game_engine" (nombres tipo Unreal: upperarm_l, hand_r, index_01_l...),
ojos, cejas, pestañas, cabello recogido, camisa de manga larga, pantalón y zapatos; pinta la camisa de blanco,
el pantalón de negro, y le construye encima el chaleco y el moño del uniforme. Sin logotipos.
"""
import sys, os, bpy, bmesh, numpy as np
from mathutils import Vector
a = sys.argv[sys.argv.index('--') + 1:]; A, OJO, OUT = a[0].rstrip('/') + '/', a[1], a[2]
bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.preferences.addon_enable(module='bl_ext.user_default.mpfb')
from bl_ext.user_default.mpfb.services.humanservice import HumanService

macro = {'gender': 0.0, 'age': 0.52, 'muscle': 0.5, 'weight': 0.48, 'proportions': 0.62, 'height': 0.47, 'cupsize': 0.42, 'firmness': 0.6, 'race': {'asian': 0.2, 'caucasian': 0.6, 'african': 0.2}}
bm = HumanService.create_human(mask_helpers=True, detailed_helpers=True, extra_vertex_groups=True, feet_on_ground=True, scale=0.1, macro_detail_dict=macro)
rig = HumanService.add_builtin_rig(bm, 'game_engine', import_weights=True)
pon = (lambda p, t: HumanService.add_mhclo_asset(p, bm, asset_type=t, subdiv_levels=0, material_type='GAMEENGINE'))
ojos = pon(OJO, 'Eyes'); cejas = pon(A + 'eyebrows/eyebrow003/eyebrow003.mhclo', 'Eyebrows'); pest = pon(A + 'eyelashes/eyelashes02/eyelashes02.mhclo', 'Eyelashes')
pelo = pon(A + 'hair/ponytail01/ponytail01.mhclo', 'Hair'); ropa = pon(A + 'clothes/male_casualsuit01/male_casualsuit01.mhclo', 'Clothes'); zap = pon(A + 'clothes/shoes03/shoes03.mhclo', 'Clothes')
HumanService.set_character_skin(A + 'skins/young_caucasian_female/young_caucasian_female.mhmat', bm, skin_type='GAMEENGINE', material_instances=False)
bm.name = 'cuerpo'; ojos.name = 'ojos'; cejas.name = 'cejas'; pest.name = 'pestanas'; pelo.name = 'pelo'; zap.name = 'zapatos'

def mat(n, col=None, img=None, rug=.6):
    m = bpy.data.materials.new(n); m.use_nodes = True; b = m.node_tree.nodes['Principled BSDF']; b.inputs['Roughness'].default_value = rug
    if col: b.inputs['Base Color'].default_value = (*col, 1)
    if img: t = m.node_tree.nodes.new('ShaderNodeTexImage'); t.image = img; m.node_tree.links.new(t.outputs[0], b.inputs['Base Color'])
    return m
hueso = lambda n: rig.data.bones[n].head_local
peso = lambda o, v, ns: sum(g.weight for g in v.groups if o.vertex_groups[g.group].name in ns)
BRAZO = {s + '_' + l for s in ('upperarm', 'lowerarm', 'hand') for l in 'lr'}

# ojos cafés
im = bpy.data.images.load(A + 'eyes/materials/brown_eye.png' if os.path.exists(A + 'eyes/materials/brown_eye.png') else A + 'eyes/materials/brownlight_eye.png'); ojos.data.materials.clear(); ojos.data.materials.append(mat('ojo', img=im, rug=.15))

# --- camisa y pantalón: la prenda trae las dos cosas en una malla; se separan por piezas sueltas ---
me = ropa.data; uv = me.uv_layers.active.data; clase = []
for p in me.polygons:
    u = sum(uv[l].uv.x for l in p.loop_indices) / p.loop_total; v = sum(uv[l].uv.y for l in p.loop_indices) / p.loop_total
    clase.append('pan' if .355 < u < .715 else 'cam')
es_cam = {}; vpan = set()
for p in me.polygons:
    for i in p.vertices:
        if clase[p.index] == 'cam': es_cam[i] = True
        elif clase[p.index] == 'pan': vpan.add(i)
for i in range(len(me.vertices)): es_cam.setdefault(i, False)
zc = hueso('pelvis').z; ztop = max(me.vertices[i].co.z for i in vpan); print('pantalon llega a', round(ztop, 3), 'pelvis', round(zc, 3), {k: clase.count(k) for k in set(clase)})
# textura de la camisa: la misma tela con sus pliegues, en blanco
src = bpy.data.images.load(A + 'clothes/male_casualsuit01/male_casualsuit01_diffuse.png'); w, h = src.size; px = np.array(src.pixels[:], dtype=np.float32).reshape(h, w, 4)
lum = px[..., 0] * .3 + px[..., 1] * .59 + px[..., 2] * .11; lum = lum / (np.percentile(lum, 90) + 1e-6)
bl = np.clip(.60 + .34 * lum, 0, .95); bl[int(h * .68):, :int(w * .33)] = .9; bl[int(h * .78):, int(w * .7):] = .9; out = px.copy(); out[..., 0] = bl; out[..., 1] = bl * .995; out[..., 2] = bl * .975; out[..., 3] = 1
tex = bpy.data.images.new('camisa_blanca', w, h); tex.pixels = out.ravel(); tex.filepath_raw = os.path.splitext(OUT)[0] + '_camisa.png'; tex.file_format = 'PNG'; tex.save()
me.materials.clear(); me.materials.append(mat('camisa', img=tex, rug=.75)); me.materials.append(mat('negro', col=(.012, .012, .014), rug=.7))
for p in me.polygons: p.material_index = 0 if clase[p.index] == 'cam' else 1

# --- chaleco: las caras del torso de la camisa, separadas unos milímetros, en negro ---
zcue = hueso('neck_01').z; zpecho = hueso('spine_03').z; ybase = hueso('spine_02').y
def chaleco(v):
    if not es_cam[v.index] or peso(ropa, v, BRAZO) > .30: return False
    z, x, y = v.co.z, abs(v.co.x), v.co.y
    if z < ztop - .035 or z > zcue - .012: return False
    if y < ybase and z > zcue - .17 + x * 1.9: return False          # escote en V por delante
    if y >= ybase and z > zcue - .035 - x * .15: return False            # por detrás no sube al cuello
    return True
ok = {v.index for v in me.vertices if chaleco(v)}
b = bmesh.new(); b.from_mesh(me); b.faces.ensure_lookup_table()
bmesh.ops.delete(b, geom=[f for f in b.faces if not all(v.index in ok for v in f.verts)], context='FACES')
bmesh.ops.delete(b, geom=[v for v in b.verts if not v.link_faces], context='VERTS')
b.normal_update(); b.verts.ensure_lookup_table()
# orillas limpias: los vértices del borde se alisan a lo largo del propio borde (quita el escalonado del corte)
for _ in range(10):
    nv = {}
    for v in b.verts:
        if not v.is_boundary: continue
        ve = [e.other_vert(v).co for e in v.link_edges if e.is_boundary]
        if len(ve) == 2: nv[v] = v.co * .4 + (ve[0] + ve[1]) * .3
    for v, c in nv.items(): v.co = c
# tela con cuerpo: se alisa (no se pega al busto como pintura) sin meterse nunca en la camisa
orig = {v: (v.co.copy(), v.normal.copy()) for v in b.verts}
for _ in range(14): bmesh.ops.smooth_vert(b, verts=[v for v in b.verts if not v.is_boundary], factor=.5, use_axis_x=True, use_axis_y=True, use_axis_z=True)
for v in b.verts:
    c, n = orig[v]; d = (v.co - c).dot(n)
    v.co = v.co + n * max(.006 - d, 0) if d < .006 else v.co
b.normal_update()
cm = bpy.data.meshes.new('chaleco'); b.to_mesh(cm); b.free(); ch = bpy.data.objects.new('chaleco', cm); bpy.context.scene.collection.objects.link(ch)
for g in ropa.vertex_groups: ch.vertex_groups.new(name=g.name)
ch.parent = rig; cm.materials.clear(); cm.materials.append(mat('chaleco', col=(.014, .014, .017), rug=.55))
for p in cm.polygons: p.material_index = 0; p.use_smooth = True
md = ch.modifiers.new('grosor', 'SOLIDIFY'); md.thickness = .004; md.offset = 1
# la camisa va fajada: fuera lo que cuelga por debajo de la cintura
b = bmesh.new(); b.from_mesh(me); b.verts.ensure_lookup_table()
b.faces.ensure_lookup_table(); bmesh.ops.delete(b, geom=[f for f in b.faces if clase[f.index] == 'zap' or (clase[f.index] == 'cam' and all(v.co.z < ztop - .02 for v in f.verts))], context='FACES'); b.to_mesh(me); b.free(); ropa.name = 'ropa'

# --- moño ---
fr = [v.co for v in me.vertices if abs(v.co.x) < .02 and zcue - .07 < v.co.z < zcue + .0 and v.co.y < ybase]
yf = min(c.y for c in fr) if fr else ybase - .1; zb = zcue - .045; b = bmesh.new()
def caja(c, d):
    r = bmesh.ops.create_cube(b, size=1)['verts']
    for v in r: v.co = Vector((c[0] + v.co.x * d[0], c[1] + v.co.y * d[1], c[2] + v.co.z * d[2]))
    return r
caja((0, 0, 0), (.017, .014, .02))
for s in (-1, 1):
    for v in caja((s * .034, .002, 0), (.052, .01, .02)):
        if v.co.x * s > .034: v.co.z *= 1.9; v.co.y += .004
bmesh.ops.subdivide_edges(b, edges=b.edges[:], cuts=1, use_grid_fill=True)
for v in b.verts: v.co = Vector((v.co.x, v.co.y + yf - .012, v.co.z + zb))
mm = bpy.data.meshes.new('mono'); b.to_mesh(mm); b.free(); mo = bpy.data.objects.new('mono', mm); bpy.context.scene.collection.objects.link(mo); mo.parent = rig
g = mo.vertex_groups.new(name='spine_03'); g.add(range(len(mm.vertices)), 1, 'REPLACE'); mm.materials.append(mat('mono', col=(.01, .01, .012), rug=.45))
for p in mm.polygons: p.use_smooth = False
print('MONO', round(yf, 3), round(zb, 3), 'cuello', round(zcue, 3), 'pecho', round(zpecho, 3))
# el cabello, un poco más oscuro
for o in bpy.data.objects:
    if o.type == 'MESH': print('OBJ', o.name, len(o.data.vertices), [m.type for m in o.modifiers])
for n in ['pelvis', 'spine_03', 'neck_01', 'head', 'hand_l', 'foot_l']: print('HUESO', n, [round(x, 3) for x in hueso(n)])
bpy.ops.wm.save_as_mainfile(filepath=OUT)
