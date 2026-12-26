"""La dealer en 3D con esqueleto (GLB generado a partir de la imagen de concepto): poses y exportación al juego.

Como módulo lo usa mesa_hd.py (--dealer archivo.glb) para pararla detrás de la mesa, renderizarla y hornearle la luz.
Solo:  blender -b -P dealer.py -- dealer.glb CARPETA   ->  dealer_hd.bin/.json (malla, pesos, huesos y poses) y dealer_color.png

Las poses se guardan como un giro por hueso medido desde la pose de reposo, en ejes del mundo:
así el juego arma huesos sin giro propio y solo interpola entre poses, sin calcular brazos.
Ejes de Blender: +X es la izquierda de ella, -Y el frente, +Z arriba. Juego: (x, z, -y).
"""
import bpy, math, os, sys
from mathutils import Vector, Matrix, Quaternion

ADELANTE = .50          # qué tan atrás del centro de la mesa se para (m); el borde de la mesa queda a 0.22 m de ella
LADOS = (('Left', 1.), ('Right', -1.))

def carga(glb, col=None):
    """importa el GLB; regresa (esqueleto, malla)"""
    antes = set(bpy.data.objects); bpy.ops.import_scene.gltf(filepath=glb); nuevos = [o for o in bpy.data.objects if o not in antes]
    arm = [o for o in nuevos if o.type == 'ARMATURE'][0]; malla = [o for o in nuevos if o.type == 'MESH' and o.parent == arm][0]
    for o in nuevos:
        if o not in (arm, malla): bpy.data.objects.remove(o)
        elif col:
            for c in list(o.users_collection): c.objects.unlink(o)
            col.objects.link(o)
    return arm, malla

def gira(a, b):
    return a.rotation_difference(b)

def poses(arm):
    """{nombre: {hueso: giro en el espacio del esqueleto}} para todas las poses"""
    B = arm.data.bones; h0 = {b.name: b.head_local.copy() for b in B}; t0 = {b.name: b.tail_local.copy() for b in B}
    def pose(inclina=0., cabeza=.12, manos=None, torcer=(0., 0., 0.), codo=(.75, .25, -.6)):
        D = {}; X = Vector((1, 0, 0))
        D['Spine02'] = Quaternion(X, inclina * .6); D['Spine01'] = Quaternion(X, inclina) ; D['Spine'] = Quaternion(X, inclina)
        D['neck'] = Quaternion(X, inclina + cabeza * .4); D['Head'] = Quaternion(X, inclina * .5 + cabeza)
        # dónde quedan los hombros con el torso inclinado
        pos = {}
        def donde(n):
            if n in pos: return pos[n]
            b = B[n]
            if not b.parent: pos[n] = h0[n].copy(); return pos[n]
            pn = b.parent.name; pos[n] = donde(pn) + padre(pn) @ (h0[n] - h0[pn]); return pos[n]
        def padre(n):
            while n and n not in D: n = B[n].parent.name if B[n].parent else None
            return D[n] if n else Quaternion()
        for lado, s in LADOS:
            u, f, m = lado + 'Arm', lado + 'ForeArm', lado + 'Hand'; W, dm = manos[lado]; tu, tf, tm = torcer if lado == 'Left' else tuple(-v for v in torcer)
            Sh = donde(u); a = (h0[f] - h0[u]).length; b = (h0[m] - h0[f]).length; v = W - Sh; d = min(v.length, (a + b) * .998); n = v.normalized()
            x = (a * a - b * b + d * d) / (2 * d); alto = math.sqrt(max(0., a * a - x * x)); p = Vector((codo[0] * s, codo[1], codo[2])); p = (p - n * p.dot(n)).normalized(); E = Sh + n * x + p * alto; W = Sh + n * d
            Dp = padre(B[u].parent.name); du = (E - Sh).normalized(); D[u] = Quaternion(du, tu) @ gira(Dp @ (h0[f] - h0[u]).normalized(), du) @ Dp
            df = (W - E).normalized(); D[f] = Quaternion(df, tf) @ gira(D[u] @ (h0[m] - h0[f]).normalized(), df) @ D[u]
            dm = Vector((dm[0] * s, dm[1], dm[2])).normalized(); D[m] = Quaternion(dm, tm) @ gira(D[f] @ (t0[m] - h0[m]).normalized(), dm) @ D[f]
        return D
    M = lambda x, y, z: Vector((x, y, z))
    borde = {'Left': (M(.275, -.255, .985), (-.12, -1, -.10)), 'Right': (M(-.275, -.255, .985), (-.12, -1, -.10))}
    reparte = {'Left': borde['Left'], 'Right': (M(-.10, -.47, 1.02), (.25, -1, -.22))}
    T = (.55, 1.25, 1.35)        # cuánto se tuerce cada tramo del brazo para que las palmas miren a la mesa
    return {'base': pose(.03, .14, borde, T), 'da': pose(.24, .20, reparte, T)}

def locales(arm, D):
    """giro local de cada hueso (respecto a su padre) para huesos sin giro propio, en ejes del juego: [x, y, z, w]"""
    out = []
    for b in arm.data.bones:
        def tot(n):
            while n and n not in D: n = arm.data.bones[n].parent.name if arm.data.bones[n].parent else None
            return D[n] if n else Quaternion()
        q = tot(b.parent.name).inverted() @ tot(b.name) if b.parent else tot(b.name)
        out.append([round(v, 5) for v in (q.x, q.z, -q.y, q.w)])
    return out

def aplica(arm, D):
    """deja el esqueleto de Blender en esa pose (para render y horneado)"""
    B = arm.data.bones; h0 = {b.name: b.head_local.copy() for b in B}; pos = {}
    def tot(n):
        while n and n not in D: n = B[n].parent.name if B[n].parent else None
        return D[n] if n else Quaternion()
    for b in B:                      # los padres van primero
        n = b.name; pos[n] = pos[b.parent.name] + tot(b.parent.name) @ (h0[n] - h0[b.parent.name]) if b.parent else h0[n].copy()
        arm.pose.bones[n].matrix = Matrix.Translation(pos[n]) @ tot(n).to_matrix().to_4x4() @ b.matrix_local.to_3x3().to_4x4()
        bpy.context.view_layer.update()

def exporta(arm, malla, carpeta):
    import json, struct
    os.makedirs(carpeta, exist_ok=True); me = malla.data; B = list(arm.data.bones); idx_h = {b.name: i for i, b in enumerate(B)}
    assert all(not b.parent or idx_h[b.parent.name] < i for i, b in enumerate(B))
    grupo = {g.index: idx_h.get(g.name, 0) for g in malla.vertex_groups}; me.calc_loop_triangles(); uvd = me.uv_layers[0].data
    mapa = {}; pos = []; uvs = []; si = []; sw = []; idx = []
    for t in me.loop_triangles:
        for li in t.loops:
            vi = me.loops[li].vertex_index; uv = uvd[li].uv; key = (vi, int(round(min(1, max(0, uv.x)) * 65535)), int(round(min(1, max(0, uv.y)) * 65535)))
            if key not in mapa:
                mapa[key] = len(pos); c = me.vertices[vi].co; pos.append((c.x, c.z, -c.y)); uvs.append(key[1:])
                g = sorted(((e.weight, grupo[e.group]) for e in me.vertices[vi].groups), reverse=True)[:4]; g += [(0., 0)] * (4 - len(g)); tot = sum(w for w, _ in g) or 1.
                w8 = [int(round(w / tot * 255)) for w, _ in g]; w8[0] += 255 - sum(w8); si.append([i for _, i in g]); sw.append(w8)
            idx.append(mapa[key])
    n = len(pos); lo = [min(p[i] for p in pos) for i in range(3)]; hi = [max(p[i] for p in pos) for i in range(3)]
    q = [int(round((p[i] - lo[i]) / (hi[i] - lo[i]) * 65535)) for p in pos for i in range(3)]; q += [0] * (len(q) % 2)
    with open(os.path.join(carpeta, 'dealer_hd.bin'), 'wb') as f:
        f.write(struct.pack('<%dH' % len(q), *q)); f.write(struct.pack('<%dH' % (n * 2), *[v for uv in uvs for v in uv]))
        f.write(struct.pack('<%dB' % (n * 4), *[v for s in si for v in s])); f.write(struct.pack('<%dB' % (n * 4), *[v for s in sw for v in s]))
        f.write(struct.pack('<%d%s' % (len(idx), 'H' if n < 65536 else 'I'), *idx))
    P = poses(arm)
    meta = {'verts': n, 'tris': len(idx) // 3, 'min': lo, 'max': hi, 'i16': n < 65536, 'adelante': ADELANTE,
            'huesos': [{'n': b.name, 'p': idx_h[b.parent.name] if b.parent else -1, 'h': [round(v, 5) for v in (b.head_local.x, b.head_local.z, -b.head_local.y)]} for b in B],
            'poses': {k: locales(arm, D) for k, D in P.items()}}
    json.dump(meta, open(os.path.join(carpeta, 'dealer_hd.json'), 'w'), separators=(',', ':'))
    for nd in me.materials[0].node_tree.nodes:                    # el color sin luz, por si no hay textura horneada
        if nd.type == 'BSDF_PRINCIPLED' and nd.inputs['Base Color'].links:
            im = nd.inputs['Base Color'].links[0].from_node.image; im.filepath_raw = os.path.join(carpeta, 'dealer_color.png'); im.file_format = 'PNG'; im.save()
    print('dealer: exportada', n, 'vértices,', len(idx) // 3, 'triángulos,', len(B), 'huesos', flush=True)

if __name__ == '__main__':
    A = sys.argv[sys.argv.index('--') + 1:]
    bpy.ops.wm.read_factory_settings(use_empty=True); arm, malla = carga(A[0]); exporta(arm, malla, A[1])
