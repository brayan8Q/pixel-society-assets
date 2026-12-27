"""Peatones de la cuadra: personas de MakeHuman (MPFB2, CC0) con ropa de calle, puestas a media zancada o de pie.

    python gente.py -- <assets de MakeHuman>/base <eyes/low-poly/low-poly.mhclo> gente.blend [cuántas]

Cada persona sale como una sola malla ya posada (sin esqueleto), lista para repetirse como instancia en la banqueta.
Sin logotipos en la ropa. Para el juego en vivo estas mismas personas se exportan con esqueleto (ver ../dealer2).
"""
import sys, os, math, random, bpy, numpy as np
from mathutils import Matrix, Vector
a = sys.argv[sys.argv.index('--') + 1:]; A, OJO, OUT = a[0].rstrip('/') + '/', a[1], a[2]; N = int(a[3]) if len(a) > 3 else 10
bpy.ops.wm.read_factory_settings(use_empty=True)
bpy.ops.preferences.addon_enable(module='bl_ext.user_default.mpfb')
from bl_ext.user_default.mpfb.services.humanservice import HumanService

H = ['short01', 'short02', 'short03', 'short04']; M = ['long01', 'bob01', 'bob02', 'ponytail01', 'braid01']
ROPA_H = ['male_casualsuit01', 'male_casualsuit02', 'male_casualsuit03', 'male_casualsuit04', 'male_casualsuit05', 'male_casualsuit06', 'male_elegantsuit01']
ROPA_M = ['female_casualsuit01', 'female_casualsuit02', 'female_elegantsuit01', 'female_sportsuit01', 'male_casualsuit02']
RAZAS = [('caucasian', {'asian': .1, 'caucasian': .8, 'african': .1}), ('caucasian', {'asian': .2, 'caucasian': .6, 'african': .2}), ('asian', {'asian': .8, 'caucasian': .15, 'african': .05}), ('african', {'asian': .05, 'caucasian': .15, 'african': .8}), ('caucasian', {'asian': .3, 'caucasian': .5, 'african': .2})]


def gira(rig, nombre, eje, grados):
    """Gira un hueso alrededor de un eje del mundo, encima de la pose que ya lleve (la suya y la de sus padres)."""
    pb = rig.pose.bones[nombre]; bpy.context.view_layer.update(); R = pb.bone.matrix_local.to_3x3(); pb.rotation_mode = 'QUATERNION'
    if pb.parent: R = pb.parent.matrix.to_3x3().normalized() @ pb.parent.bone.matrix_local.to_3x3().inverted() @ R
    pb.rotation_quaternion = (R.inverted() @ Matrix.Rotation(math.radians(grados), 3, eje) @ R).to_quaternion() @ pb.rotation_quaternion


def posa(rig, rnd, tipo):
    """El personaje mira hacia -Y. Giro en X negativo = hacia adelante."""
    for s in 'lr':                                        # brazos abajo (venían en "A") y codo casi recto
        b = rig.data.bones['upperarm_' + s]; v = (b.tail_local - b.head_local).normalized(); ang = math.degrees(math.acos(max(-1, min(1, -v.z))))
        gira(rig, 'upperarm_' + s, 'Y', (ang - rnd.uniform(6, 10)) * (1 if v.x > 0 else -1)); gira(rig, 'lowerarm_' + s, 'X', 30)
    if tipo == 'camina':
        f = rnd.choice((1, -1)); z = rnd.uniform(.75, 1.1)
        gira(rig, 'thigh_l', 'X', -24 * f * z); gira(rig, 'thigh_r', 'X', 20 * f * z)
        gira(rig, 'calf_l', 'X', (8 if f > 0 else 34) * z); gira(rig, 'calf_r', 'X', (34 if f > 0 else 8) * z)
        gira(rig, 'foot_l', 'X', -8 * f); gira(rig, 'foot_r', 'X', 10 * f)
        gira(rig, 'upperarm_l', 'X', 20 * f * z); gira(rig, 'upperarm_r', 'X', -22 * f * z); gira(rig, 'lowerarm_l', 'X', -12 - 10 * (f < 0)); gira(rig, 'lowerarm_r', 'X', -12 - 10 * (f > 0))
        gira(rig, 'spine_02', 'X', -3)
    else:                                                  # de pie, el peso en una pierna, mirando hacia un lado
        f = rnd.choice((1, -1)); gira(rig, 'thigh_l', 'X', -4 * f); gira(rig, 'thigh_r', 'X', 3 * f); gira(rig, 'calf_r' if f > 0 else 'calf_l', 'X', 9)
        gira(rig, 'lowerarm_l', 'X', -rnd.uniform(5, 50)); gira(rig, 'lowerarm_r', 'X', -rnd.uniform(5, 25)); gira(rig, 'head', 'Z', rnd.uniform(-30, 30)); gira(rig, 'spine_03', 'Z', rnd.uniform(-10, 10))


# Playeras que traen el emblema de MakeHuman: (caja del emblema, de dónde se copia tela limpia), y dónde está la playera en la textura.
EMBLEMA = {'male_casualsuit02': ((.48, .08, .65, .25), -.41), 'female_casualsuit01': ((.69, .12, .91, .34), -.50), 'female_casualsuit02': ((.69, .12, .91, .34), -.50)}
PLAYERA = {'male_casualsuit02': (.43, .70), 'female_casualsuit01': (.44, .72), 'female_casualsuit02': (.42, .72)}
TINTES = [(.85, .85, .82), (.5, .06, .07), (.05, .05, .06), (.08, .26, .14), (.7, .55, .16), (.75, .36, .46), (.32, .32, .35), (.1, .14, .36), (.75, .4, .12), (.55, .7, .8)]


def retinta(ob, nom, rnd):
    """Quita el emblema de la playera (sin logotipos) y le da un color distinto a cada persona."""
    if nom not in EMBLEMA: return
    for m in ob.data.materials:
        for nd in (m.node_tree.nodes if m and m.use_nodes else ()):
            if nd.type != 'TEX_IMAGE' or not nd.image or 'diffuse' not in nd.image.filepath: continue
            im = nd.image; w, h = im.size; px = np.array(im.pixels[:], dtype=np.float32).reshape(h, w, 4)[::-1].copy()      # fila 0 = arriba
            (x0, y0, x1, y1), dx = EMBLEMA[nom]; c0, c1, r0, r1, d = int(x0 * w), int(x1 * w), int(y0 * h), int(y1 * h), int(dx * w)
            fu = np.clip(np.minimum(np.arange(c1 - c0), np.arange(c1 - c0)[::-1]) / ((c1 - c0) * .14), 0, 1); fv = np.clip(np.minimum(np.arange(r1 - r0), np.arange(r1 - r0)[::-1]) / ((r1 - r0) * .14), 0, 1)
            k = (fv[:, None] * fu[None, :])[..., None]; px[r0:r1, c0:c1, :3] = px[r0:r1, c0 + d:c1 + d, :3] * k + px[r0:r1, c0:c1, :3] * (1 - k)
            ys, xs = PLAYERA[nom]; Y, X = np.mgrid[0:h, 0:w]; r, g, b = px[..., 0], px[..., 1], px[..., 2]
            naranja = (r > 1.6 * b) & (r > .45); azul = b > 2.3 * r
            zona = (Y < ys * h) | ((X > xs * w) & (azul | naranja)); lum = r * .3 + g * .59 + b * .11; med = np.median(lum[zona & azul]); t = np.array(rnd.choice(TINTES), dtype=np.float32)
            f = np.clip(lum / med, .35, 1.5); f[naranja] = .55
            for c in range(3): px[..., c] = np.where(zona, np.clip(t[c] * f, 0, 1), px[..., c])
            n = bpy.data.images.new(f'{nom}_{ob.name}', w, h); n.pixels = px[::-1].ravel(); n.pack(); nd.image = n


def persona(i, rnd):
    mujer = i % 2 == 1; raza, mezcla = RAZAS[i % len(RAZAS)]; edad = rnd.choice(('young', 'young', 'middleage', 'middleage', 'old'))
    macro = {'gender': .0 if mujer else 1., 'age': {'young': .45, 'middleage': .62, 'old': .82}[edad] + rnd.uniform(-.04, .04), 'muscle': rnd.uniform(.35, .65), 'weight': rnd.uniform(.4, .82),
             'proportions': rnd.uniform(.4, .65), 'height': rnd.uniform(.35, .6) if mujer else rnd.uniform(.45, .7), 'cupsize': .5, 'firmness': .5, 'race': mezcla}
    bm = HumanService.create_human(mask_helpers=True, detailed_helpers=True, extra_vertex_groups=True, feet_on_ground=True, scale=0.1, macro_detail_dict=macro)
    rig = HumanService.add_builtin_rig(bm, 'game_engine', import_weights=True)
    pon = lambda p, t: HumanService.add_mhclo_asset(p, bm, asset_type=t, subdiv_levels=0, material_type='GAMEENGINE')
    piezas = [bm, pon(OJO, 'Eyes'), pon(A + 'eyebrows/eyebrow003/eyebrow003.mhclo', 'Eyebrows')]
    pelo = rnd.choice(M if mujer else H); ropa = rnd.choice(ROPA_M if mujer else ROPA_H); zap = rnd.choice(('shoes01', 'shoes02', 'shoes03', 'shoes04', 'shoes05', 'shoes06'))
    for carp, nom, t in (('hair', pelo, 'Hair'), ('clothes', ropa, 'Clothes'), ('clothes', zap, 'Clothes')):
        try: piezas.append(pon(f'{A}{carp}/{nom}/{nom}.mhclo', t)); retinta(piezas[-1], nom, rnd)
        except Exception as e: print('sin', nom, repr(e)[:80])
    sk = f'{edad}_{raza}_{"female" if mujer else "male"}'; HumanService.set_character_skin(f'{A}skins/{sk}/{sk}.mhmat', bm, skin_type='GAMEENGINE', material_instances=False)
    posa(rig, rnd, 'camina' if rnd.random() < .72 else 'parado')
    dg = bpy.context.evaluated_depsgraph_get(); nuevos = []
    for o in piezas:
        me = bpy.data.meshes.new_from_object(o.evaluated_get(dg)); n = bpy.data.objects.new('p', me); bpy.context.scene.collection.objects.link(n); n.matrix_world = o.matrix_world.copy(); nuevos.append(n)
    for o in piezas + [rig]: bpy.data.objects.remove(o)
    bpy.ops.object.select_all(action='DESELECT')
    for n in nuevos: n.select_set(True)
    bpy.context.view_layer.objects.active = nuevos[0]; bpy.ops.object.join(); o = nuevos[0]; o.name = f'persona{i}'; o.data.name = o.name
    bpy.ops.object.transform_apply(location=True, rotation=True, scale=True)
    z = min(v.co.z for v in o.data.vertices); x = sum(v.co.x for v in o.data.vertices) / len(o.data.vertices); y = sum(v.co.y for v in o.data.vertices) / len(o.data.vertices)
    alto = rnd.uniform(1.56, 1.7) if mujer else rnd.uniform(1.68, 1.86); k = alto / max(v.co.z - z for v in o.data.vertices)      # estaturas reales
    for v in o.data.vertices: v.co = (v.co - Vector((x, y, z))) * k
    for p in o.data.polygons: p.use_smooth = True
    o.location = (i * 1.2, 0, 0); print('persona', i, 'mujer' if mujer else 'hombre', edad, raza, ropa, pelo, round(alto, 2), 'm', len(o.data.polygons), 'caras', flush=True)
    return o


rnd = random.Random(2002)
for i in range(N): persona(i, rnd)
bpy.ops.file.pack_all(); bpy.ops.wm.save_as_mainfile(filepath=OUT); print('FIN', flush=True)
