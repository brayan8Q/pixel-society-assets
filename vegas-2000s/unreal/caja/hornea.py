# Hornea en la GPU (Blender sin ventana, OptiX) el detalle de cada pieza original de Meshy en su versión ligera:
#   relieve 8K (de los millones de caras del original), sombra de rincones, y el color original a 8K.
#   /root/bl/bin/python hornea.py <carpeta originales> <carpeta ligeras> <carpeta salida> pieza1 pieza2 …
import bpy, sys, os, time, json, struct, io
import numpy as np
from PIL import Image
Image.MAX_IMAGE_PIXELS = None
ORI, LIG, SAL, *K = sys.argv[1:]; os.makedirs(SAL, exist_ok=True); RES, RAO = 8192, 4096


def abre(ruta):
    f = open(ruta, 'rb'); f.read(12); n, _ = struct.unpack('<II', f.read(8)); j = json.loads(f.read(n)); m, _ = struct.unpack('<II', f.read(8)); return j, f.read(m)


def imagen_de(j, que):
    m = j['materials'][0]; t = m['pbrMetallicRoughness']['baseColorTexture'] if que == 'color' else m['normalTexture']; return j['textures'][t['index']]['source']


def bytes_de(j, b, i): v = j['bufferViews'][j['images'][i]['bufferView']]; o = v.get('byteOffset', 0); return b[o:o + v['byteLength']]


def carga(ruta):
    antes = set(bpy.data.objects); bpy.ops.import_scene.gltf(filepath=ruta); T = [o for o in bpy.data.objects if o not in antes and o.type == 'MESH']
    for o in T: M = o.matrix_world.copy(); o.parent = None; o.matrix_world = M
    return T


def nueva(n, r, color):
    i = bpy.data.images.new(n, r, r, alpha=False, float_buffer=False); i.colorspace_settings.name = 'Non-Color'; i.generated_color = (*color, 1.); return i


def a_pil(i): r = i.size[0]; a = np.empty(r * r * 4, np.float32); i.pixels.foreach_get(a); return Image.fromarray((np.flipud(a.reshape(r, r, 4)[..., :3]) * 255 + .5).clip(0, 255).astype(np.uint8))


def jpg(q, c): s = io.BytesIO(); q.save(s, 'JPEG', quality=c, subsampling=0); return s.getvalue()


for k in K:
    t = time.time(); bpy.ops.wm.read_factory_settings(use_empty=True); sc = bpy.context.scene; sc.render.engine = 'CYCLES'
    p = bpy.context.preferences.addons['cycles'].preferences; p.compute_device_type = 'OPTIX'; p.get_devices(); [setattr(d, 'use', d.type == 'OPTIX') for d in p.devices]; sc.cycles.device = 'GPU'
    sc.world = bpy.data.worlds.new('w'); H = carga(f'{ORI}/{k}.glb'); L = carga(f'{LIG}/{k}.glb'); tam = max(max(o.dimensions) for o in L)
    nor, ao = nueva('nor', RES, (.5, .5, 1.)), nueva('ao', RAO, (1., 1., 1.)); mats = {m for o in L for m in o.data.materials if m}
    sc.world.light_settings.distance = tam * .02
    for img, tipo, mu in ((nor, 'NORMAL', 4), (ao, 'AO', 48)):
        for m in mats: n = m.node_tree.nodes.new('ShaderNodeTexImage'); n.image = img; m.node_tree.nodes.active = n
        sc.cycles.samples = mu
        for o in L:
            bpy.ops.object.select_all(action='DESELECT'); [h.select_set(True) for h in H]; o.select_set(True); bpy.context.view_layer.objects.active = o
            bpy.ops.object.bake(type=tipo, use_selected_to_active=True, cage_extrusion=tam * .004, max_ray_distance=tam * .012, margin=8, use_clear=False)
    N, A = a_pil(nor), a_pil(ao); jo, bo = abre(f'{ORI}/{k}.glb'); C = Image.open(io.BytesIO(bytes_de(jo, bo, imagen_de(jo, 'color')))).convert('RGB'); C = C.resize((RES, RES), Image.LANCZOS) if C.size[0] != RES else C
    a8 = np.asarray(A.convert('L').resize((RES, RES), Image.BICUBIC), np.float32) / 255.; C = Image.fromarray((np.asarray(C, np.float32) * (.5 + .5 * a8)[..., None]).clip(0, 255).astype(np.uint8))
    j, b = abre(f'{LIG}/{k}.glb'); nuevo = {imagen_de(j, 'color'): jpg(C, 93), imagen_de(j, 'normal'): jpg(N, 93)}; ima = {q['bufferView']: i for i, q in enumerate(j['images'])}; sal = b''
    for i, v in enumerate(j['bufferViews']):
        d = nuevo.get(ima.get(i)) if i in ima else None
        if d is None: o = v.get('byteOffset', 0); d = b[o:o + v['byteLength']]
        else: j['images'][ima[i]]['mimeType'] = 'image/jpeg'
        v['byteOffset'], v['byteLength'] = len(sal), len(d); sal += d + b'\0' * (-len(d) % 4)
    j['buffers'] = [{'byteLength': len(sal)}]; c = json.dumps(j, separators=(',', ':')).encode(); c += b' ' * (-len(c) % 4)
    with open(f'{SAL}/{k}.glb', 'wb') as f: f.write(struct.pack('<4sII', b'glTF', 2, 28 + len(c) + len(sal)) + struct.pack('<I4s', len(c), b'JSON') + c + struct.pack('<I4s', len(sal), b'BIN\0') + sal)
    N.resize((1024, 1024)).save(f'{SAL}/{k}_nor.jpg'); A.resize((1024, 1024)).save(f'{SAL}/{k}_ao.jpg'); print('HORNEADA', k, round(tam, 2), 'ao media', round(float(a8.mean()), 3), os.path.getsize(f'{SAL}/{k}.glb') >> 20, 'MB', round(time.time() - t), 's', flush=True)
print('FIN')
