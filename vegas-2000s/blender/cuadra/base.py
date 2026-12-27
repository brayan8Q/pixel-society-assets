"""Base de modelado de la cuadra Aladdin–Paris (Blender como módulo de Python).

Todo se arma en metros. Cada edificio se modela en su marco local de fachada:
  u = a lo largo de la fachada (de izquierda a derecha visto desde la calle)
  d = profundidad hacia adentro del edificio (el frente mira hacia -d)
  z = altura
y `Malla.obj(..., M=fachada_este(x, y))` lo coloca en la acera oriente mirando a la avenida.
Las texturas son de Poly Haven (CC0); se bajan con ../mesa_hd/baja_polyhaven.py a la carpeta CUADRA_TEX.
"""
import bpy, bmesh, math, os, random
from mathutils import Vector, Matrix

TEX = os.environ.get('CUADRA_TEX', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'ph'))
FUENTES = os.environ.get('CUADRA_FUENTES', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'fuentes'))
MAT = {}        # nombre -> (material, metros por repetición de textura)


def limpia():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    MAT.clear()


def fachada_este(x, y):
    """Marco de fachada en la acera oriente: u corre hacia el sur, el frente mira al poniente (-X)."""
    return Matrix(((0, 1, 0, x), (-1, 0, 0, y), (0, 0, 1, 0), (0, 0, 0, 1)))


def fachada_oeste(x, y):
    return Matrix(((0, -1, 0, x), (1, 0, 0, y), (0, 0, 1, 0), (0, 0, 0, 1)))


# ---------------------------------------------------------------- materiales
def _nodos(nombre):
    m = bpy.data.materials.new(nombre); m.use_nodes = True
    nt = m.node_tree; b = nt.nodes['Principled BSDF']
    return m, nt, b


def pbr(nombre, slug, escala=2., tinte=(1, 1, 1), rug=1., relieve=1., metal=0.):
    """Material con color, relieve y rugosidad de Poly Haven. `escala` = metros que cubre la textura."""
    m, nt, b = _nodos(nombre)
    def img(suf, datos):
        n = nt.nodes.new('ShaderNodeTexImage'); n.image = bpy.data.images.load(os.path.join(TEX, f'{slug}_{suf}.jpg'), check_existing=True)
        if datos: n.image.colorspace_settings.name = 'Non-Color'
        return n
    c = img('col', False)
    if tuple(tinte) != (1, 1, 1):
        mx = nt.nodes.new('ShaderNodeMix'); mx.data_type = 'RGBA'; mx.blend_type = 'MULTIPLY'; mx.inputs[0].default_value = 1.
        nt.links.new(c.outputs['Color'], mx.inputs[6]); mx.inputs[7].default_value = (*tinte, 1); nt.links.new(mx.outputs[2], b.inputs['Base Color'])
    else: nt.links.new(c.outputs['Color'], b.inputs['Base Color'])
    r = img('rough', True)
    if rug != 1.:
        mr = nt.nodes.new('ShaderNodeMath'); mr.operation = 'MULTIPLY'; mr.inputs[1].default_value = rug; mr.use_clamp = True
        nt.links.new(r.outputs['Color'], mr.inputs[0]); nt.links.new(mr.outputs[0], b.inputs['Roughness'])
    else: nt.links.new(r.outputs['Color'], b.inputs['Roughness'])
    n = img('nor', True); nm = nt.nodes.new('ShaderNodeNormalMap'); nm.inputs['Strength'].default_value = relieve
    nt.links.new(n.outputs['Color'], nm.inputs['Color']); nt.links.new(nm.outputs['Normal'], b.inputs['Normal'])
    b.inputs['Metallic'].default_value = metal
    MAT[nombre] = (m, escala); return m


def liso(nombre, color, rug=.5, metal=0., emis=None, fuerza=0., alfa=1., capa=0.):
    m, nt, b = _nodos(nombre)
    b.inputs['Base Color'].default_value = (*color, 1); b.inputs['Roughness'].default_value = rug; b.inputs['Metallic'].default_value = metal
    if emis is not None:
        b.inputs['Emission Color'].default_value = (*emis, 1); b.inputs['Emission Strength'].default_value = fuerza
    if capa: b.inputs['Coat Weight'].default_value = capa; b.inputs['Coat Roughness'].default_value = .06
    if alfa < 1.: b.inputs['Alpha'].default_value = alfa
    MAT[nombre] = (m, 1.); return m


def luz(nombre, color, fuerza):
    """Superficie que alumbra (focos, neón, letreros, vitrinas)."""
    return liso(nombre, (0, 0, 0), .5, emis=color, fuerza=fuerza)


def vidrio(nombre, tinte=(.82, .9, .92), rug=.02):
    m, nt, b = _nodos(nombre)
    b.inputs['Base Color'].default_value = (*tinte, 1); b.inputs['Roughness'].default_value = rug
    b.inputs['Transmission Weight'].default_value = 1.; b.inputs['IOR'].default_value = 1.45
    MAT[nombre] = (m, 1.); return m


def imagen(nombre, ruta, emis=0., rug=.5, alfa=False):
    """Material con una imagen propia (letreros, ventanas de torres lejanas). Usa el mapa UV 0..1 de `Malla.cara(..., uv=...)`."""
    m, nt, b = _nodos(nombre)
    n = nt.nodes.new('ShaderNodeTexImage'); n.image = bpy.data.images.load(ruta, check_existing=True)
    nt.links.new(n.outputs['Color'], b.inputs['Base Color']); b.inputs['Roughness'].default_value = rug
    if emis: nt.links.new(n.outputs['Color'], b.inputs['Emission Color']); b.inputs['Emission Strength'].default_value = emis
    if alfa: nt.links.new(n.outputs['Alpha'], b.inputs['Alpha'])
    MAT[nombre] = (m, 0.); return m


def kelvin(k):
    """Color aproximado de un cuerpo negro (para lámparas)."""
    t = k / 100.
    r = 255 if t <= 66 else 329.698727446 * (t - 60) ** -.1332047592
    g = 99.4708025861 * math.log(t) - 161.1195681661 if t <= 66 else 288.1221695283 * (t - 60) ** -.0755148492
    b = 255 if t >= 66 else 0 if t <= 19 else 138.5177312231 * math.log(t - 10) - 305.0447927307
    f = lambda v: (max(0., min(255., v)) / 255.) ** 2.2
    return (f(r), f(g), f(b))


# ---------------------------------------------------------------- geometría
def arco_pts(w, hs, tipo='medio', n=16):
    """Contorno del arco de jamba a jamba: [(x, z)] con x de -w/2 a w/2 y z medido desde el umbral."""
    a = w / 2.
    if tipo == 'recto': return [(-a, hs), (a, hs)]
    if tipo == 'medio':
        return [(-a * math.cos(math.pi * i / n), hs + a * math.sin(math.pi * i / n)) for i in range(n + 1)]
    if tipo == 'rebajado':
        return [(-a * math.cos(math.pi * i / n), hs + .45 * a * math.sin(math.pi * i / n)) for i in range(n + 1)]
    # apuntado (morisco): dos arcos con el centro corrido; 'quilla' remata con una punta en contracurva
    c = a * (.5 if tipo == 'apuntado' else .28); R = a + c; ang = math.acos(c / R); pts = []; m = n // 2
    for i in range(m + 1):
        t = ang * i / m; pts.append((c - R * math.cos(t), hs + R * math.sin(t)))
    if tipo == 'quilla':
        zt = pts[-1][1]; k = max(2, m // 3)
        for i in range(k):                      # los últimos puntos suben en contracurva hacia la punta
            f = (i + 1) / k; j = len(pts) - k + i; x, z = pts[j]; pts[j] = (x, z + .22 * a * f * f)
    return pts + [(-x, z) for x, z in reversed(pts[:-1])]


class Malla:
    """Acumulador de caras con material por cara. No comparte vértices hasta `obj()`."""
    def __init__(s): s.v = []; s.f = []; s.uv = {}

    def cara(s, pts, mat, n=None, suave=False, uv=None):
        pts = [Vector(p) for p in pts]
        if n is not None and len(pts) >= 3:
            nn = Vector((0, 0, 0))
            for i in range(len(pts)): a, b = pts[i], pts[(i + 1) % len(pts)]; nn += Vector(((a.y - b.y) * (a.z + b.z), (a.z - b.z) * (a.x + b.x), (a.x - b.x) * (a.y + b.y)))
            if nn.dot(Vector(n)) < 0: pts.reverse(); uv = list(reversed(uv)) if uv else None
        i0 = len(s.v); s.v += pts; s.f.append((list(range(i0, i0 + len(pts))), mat, suave))
        if uv: s.uv[len(s.f) - 1] = uv
        return s

    def rect(s, u0, u1, z0, z1, d, mat, n=(0, -1, 0), uv=None):
        if u1 - u0 < 1e-5 or z1 - z0 < 1e-5: return s
        return s.cara([(u0, d, z0), (u1, d, z0), (u1, d, z1), (u0, d, z1)], mat, n, uv=[(0, 0), (1, 0), (1, 1), (0, 1)] if uv else None)

    def caja(s, x0, y0, z0, x1, y1, z1, mat, sin=''):
        """Caja de ejes. `sin` quita caras: letras entre x X y Y z Z (minúscula = cara baja)."""
        P = lambda i: (x1 if i & 1 else x0, y1 if i & 2 else y0, z1 if i & 4 else z0)
        for k, idx, n in (('x', (0, 4, 6, 2), (-1, 0, 0)), ('X', (1, 3, 7, 5), (1, 0, 0)), ('y', (0, 1, 5, 4), (0, -1, 0)), ('Y', (2, 6, 7, 3), (0, 1, 0)), ('z', (0, 2, 3, 1), (0, 0, -1)), ('Z', (4, 5, 7, 6), (0, 0, 1))):
            if k not in sin: s.cara([P(i) for i in idx], mat, n)
        return s

    def prisma(s, perfil, u0, u1, mat, tapas=True):
        """Extruye a lo largo de u un perfil cerrado [(d, z)] (cornisas, molduras, repisas)."""
        cd = sum(p[0] for p in perfil) / len(perfil); cz = sum(p[1] for p in perfil) / len(perfil); k = len(perfil)
        for i in range(k):
            (d0, z0), (d1, z1) = perfil[i], perfil[(i + 1) % k]
            md, mz = (d0 + d1) / 2 - cd, (z0 + z1) / 2 - cz; nd, nz = (z1 - z0), -(d1 - d0)
            if nd * md + nz * mz < 0: nd, nz = -nd, -nz
            s.cara([(u0, d0, z0), (u1, d0, z0), (u1, d1, z1), (u0, d1, z1)], mat, (0, nd, nz))
        if tapas:
            s.cara([(u0, d, z) for d, z in perfil], mat, (-1, 0, 0)); s.cara([(u1, d, z) for d, z in perfil], mat, (1, 0, 0))
        return s

    def torno(s, perfil, cu, cd, mat, seg=20, a0=0., a1=2 * math.pi, ex=1., ey=1., suave=True, z0=0.):
        """Sólido de revolución de un perfil [(r, z)] alrededor de la vertical en (cu, cd)."""
        P = lambda r, z, a: (cu + r * ex * math.cos(a), cd + r * ey * math.sin(a), z0 + z)
        for i in range(len(perfil) - 1):
            (r0, za), (r1, zb) = perfil[i], perfil[i + 1]
            for j in range(seg):
                b0 = a0 + (a1 - a0) * j / seg; b1 = a0 + (a1 - a0) * (j + 1) / seg; bm = (b0 + b1) / 2
                dr, dz = r1 - r0, zb - za; n = (dz * math.cos(bm), dz * math.sin(bm), -dr)
                if abs(dz) < 1e-6 and abs(dr) < 1e-6: continue
                q = [P(r0, za, b0), P(r0, za, b1), P(r1, zb, b1), P(r1, zb, b0)]
                if r0 < 1e-6: q = q[1:]
                elif r1 < 1e-6: q = q[:3]
                s.cara(q, mat, n, suave)
        return s

    def panel_arco(s, u0, u1, z0, z1, d, g, mat, huecos, mat_in=None, n=16, frente=(0, -1, 0)):
        """Muro en el plano d con huecos en arco. huecos = [(centro_u, ancho, z_umbral, alto_de_jamba, tipo)] ordenados. `g` = grueso del muro (intradós)."""
        mat_in = mat_in or mat; u = u0
        for cu, w, zb, hs, tipo in huecos:
            a, b = cu - w / 2, cu + w / 2
            s.rect(u, a, z0, z1, d, mat, frente); s.rect(a, b, z0, zb, d, mat, frente)
            pts = [(cu + x, zb + z) for x, z in arco_pts(w, hs, tipo, n)]
            for i in range(len(pts) - 1):
                (xa, za), (xb, zb2) = pts[i], pts[i + 1]
                s.cara([(xa, d, za), (xb, d, zb2), (xb, d, z1), (xa, d, z1)], mat, frente)
                if g: s.cara([(xa, d, za), (xb, d, zb2), (xb, d + g, zb2), (xa, d + g, za)], mat_in, (cu - (xa + xb) / 2, 0, zb + hs * .6 - (za + zb2) / 2), tipo != 'recto')
            if g:
                s.cara([(a, d, zb), (a, d + g, zb), (a, d + g, zb + hs), (a, d, zb + hs)], mat_in, (1, 0, 0))
                s.cara([(b, d, zb), (b, d + g, zb), (b, d + g, zb + hs), (b, d, zb + hs)], mat_in, (-1, 0, 0))
                if zb > z0 + 1e-4: s.cara([(a, d, zb), (b, d, zb), (b, d + g, zb), (a, d + g, zb)], mat_in, (0, 0, 1))
            u = b
        s.rect(u, u1, z0, z1, d, mat, frente); return s

    def arquivolta(s, cu, w, zb, hs, tipo, d, mat, ancho=.25, sale=.08, n=16):
        """Moldura que sigue el contorno del arco por fuera (resalta `sale` del muro)."""
        A = [(cu + x, zb + z) for x, z in arco_pts(w, hs, tipo, n)]; B = [(cu + x, zb + z) for x, z in arco_pts(w + 2 * ancho, hs, tipo, n)]
        if tipo != 'recto':                      # el contorno exterior sube `ancho` en la clave
            B = [(cu + (x - cu) , z + ancho * min(1., (z - zb - hs) / max(1e-4, w * .25))) for x, z in B]
        A = [(cu - w / 2, zb)] + A + [(cu + w / 2, zb)]; B = [(cu - w / 2 - ancho, zb)] + B + [(cu + w / 2 + ancho, zb)]
        f = d - sale
        for i in range(len(A) - 1):
            s.cara([(A[i][0], f, A[i][1]), (A[i + 1][0], f, A[i + 1][1]), (B[i + 1][0], f, B[i + 1][1]), (B[i][0], f, B[i][1])], mat, (0, -1, 0))
            s.cara([(B[i][0], f, B[i][1]), (B[i + 1][0], f, B[i + 1][1]), (B[i + 1][0], d, B[i + 1][1]), (B[i][0], d, B[i][1])], mat, (B[i][0] - cu, 0, B[i][1] - zb - hs * .5))
            s.cara([(A[i][0], f, A[i][1]), (A[i + 1][0], f, A[i + 1][1]), (A[i + 1][0], d, A[i + 1][1]), (A[i][0], d, A[i][1])], mat, (cu - A[i][0], 0, zb + hs * .5 - A[i][1]))
        return s

    def une(s, o, M=None):
        i0 = len(s.v); f0 = len(s.f)
        s.v += [(M @ v) if M else v for v in o.v]; s.f += [([i + i0 for i in idx], m, sv) for idx, m, sv in o.f]
        for k, v in o.uv.items(): s.uv[k + f0] = v
        return s

    def obj(s, nombre, M=None, col=None, soldar=True):
        mats = []
        for _, m, _ in s.f:
            if m not in mats: mats.append(m)
        me = bpy.data.meshes.new(nombre); me.from_pydata([tuple(v) for v in s.v], [], [f[0] for f in s.f])
        for m in mats: me.materials.append(MAT[m][0])
        uvl = me.uv_layers.new(name='UVMap')
        for p, (idx, m, sv) in zip(me.polygons, s.f):
            p.material_index = mats.index(m); p.use_smooth = sv; e = MAT[m][1]; n = p.normal
            if p.index in s.uv:
                for li, t in zip(p.loop_indices, s.uv[p.index]): uvl.data[li].uv = t
                continue
            if not e: continue
            ax = max(range(3), key=lambda i: abs(n[i]))
            for li in p.loop_indices:
                v = me.vertices[me.loops[li].vertex_index].co
                uvl.data[li].uv = ((v.y, v.z) if ax == 0 else (v.x, v.z) if ax == 1 else (v.x, v.y))
                uvl.data[li].uv = (uvl.data[li].uv[0] / e, uvl.data[li].uv[1] / e)
        if soldar:
            bm = bmesh.new(); bm.from_mesh(me); bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=.0005); bm.to_mesh(me); bm.free()
        o = bpy.data.objects.new(nombre, me); (col or bpy.context.scene.collection).objects.link(o)
        if M is not None: o.matrix_world = M
        return o


def columna(M, cu, cd, z0, h, r, mat, mat_cap=None, seg=14, a0=0., a1=2 * math.pi):
    """Columna con basa, fuste con éntasis y capitel acampanado."""
    mat_cap = mat_cap or mat; hb = .22 * r * 4; hc = .3 * r * 4
    M.torno([(r * 1.45, 0), (r * 1.45, hb * .35), (r * 1.25, hb * .5), (r * 1.3, hb * .75), (r * 1.05, hb)], cu, cd, mat_cap, seg, a0, a1, z0=z0)
    M.torno([(r * 1.05, hb), (r, hb + (h - hb - hc) * .3), (r * .86, h - hc)], cu, cd, mat, seg, a0, a1, z0=z0)
    M.torno([(r * .86, h - hc), (r * .98, h - hc + .05), (r * .9, h - hc + .1), (r * 1.15, h - hc * .45), (r * 1.5, h - hc * .12), (r * 1.55, h)], cu, cd, mat_cap, seg, a0, a1, z0=z0)
    M.caja(cu - r * 1.6, cd - r * 1.6, z0 + h, cu + r * 1.6, cd + r * 1.6, z0 + h + .1, mat_cap)
    return M


def cupula(M, cu, cd, z0, r, mat, tipo='bulbo', seg=28, remate=None):
    """Cúpula: 'bulbo' (cebolla), 'media' (media naranja) o 'apuntada'."""
    P = []; n = 18
    for i in range(n + 1):
        t = i / n
        if tipo == 'bulbo': rr = r * (1.0 + .22 * math.sin(math.pi * min(1., t * 1.9))) * math.cos(t * math.pi / 2) ** .75; zz = r * 1.55 * t ** .9
        elif tipo == 'apuntada': rr = r * math.cos(t * math.pi / 2) ** .8; zz = r * 1.35 * math.sin(t * math.pi / 2) ** .9 * (1 + .12 * t)
        else: rr = r * math.cos(t * math.pi / 2); zz = r * math.sin(t * math.pi / 2)
        P.append((max(rr, 0.), zz))
    M.torno(P, cu, cd, mat, seg, z0=z0); zt = z0 + P[-1][1]
    if remate:
        M.torno([(0.0, 0), (r * .05, 0), (r * .02, r * .12), (r * .08, r * .2), (r * .02, r * .3), (r * .05, r * .36), (0.0, r * .55)], cu, cd, remate, 8, z0=zt - .02)
    return M


def texto(txt, fuente, alto, mat, M, grosor=.05, nombre='letrero', centro=True, bisel=0.):
    """Letras con volumen, de frente a la avenida. M coloca el origen (centro inferior del texto) en el marco de fachada."""
    cu = bpy.data.curves.new(nombre, 'FONT'); cu.body = txt; cu.font = bpy.data.fonts.load(os.path.join(FUENTES, fuente), check_existing=True)
    cu.size = alto; cu.extrude = grosor; cu.bevel_depth = bisel; cu.align_x = 'CENTER' if centro else 'LEFT'
    o = bpy.data.objects.new(nombre, cu); bpy.context.scene.collection.objects.link(o); o.data.materials.append(MAT[mat][0])
    # el texto nace en el plano XY mirando a +Z: se levanta para que mire a -d (hacia la calle)
    o.matrix_world = M @ Matrix.Rotation(math.pi / 2, 4, 'X')
    return o


def foco(nombre, pos, color, watts, radio=.08, tipo='POINT', mira=None, cono=60., col=None):
    l = bpy.data.lights.new(nombre, tipo); l.color = color; l.energy = watts; l.shadow_soft_size = radio
    if tipo == 'SPOT': l.spot_size = math.radians(cono); l.spot_blend = .5
    o = bpy.data.objects.new(nombre, l); (col or bpy.context.scene.collection).objects.link(o); o.location = pos
    if mira is not None: o.rotation_euler = (Vector(mira) - Vector(pos)).to_track_quat('-Z', 'Y').to_euler()
    return o


def focos_malla(pts, r, mat, nombre, M=None, seg=6):
    """Muchos focos como una sola malla de pequeñas esferas facetadas (bombillas de marquesina)."""
    A = Malla(); k = seg; q = []
    for i in range(k): a = 2 * math.pi * i / k; q.append((math.cos(a), math.sin(a)))
    for p in pts:
        x, y, z = p
        for i in range(k):
            (c0, s0), (c1, s1) = q[i], q[(i + 1) % k]
            A.cara([(x, y, z + r), (x + r * c0, y + r * s0, z), (x + r * c1, y + r * s1, z)], mat, None, True)
            A.cara([(x, y, z - r), (x + r * c1, y + r * s1, z), (x + r * c0, y + r * s0, z)], mat, None, True)
    return A.obj(nombre, M, soldar=False)


def camara(pos, mira, lente=24., nombre='cam'):
    c = bpy.data.objects.new(nombre, bpy.data.cameras.new(nombre)); bpy.context.scene.collection.objects.link(c)
    c.location = pos; c.rotation_euler = (Vector(mira) - Vector(pos)).to_track_quat('-Z', 'Y').to_euler(); c.data.lens = lente; c.data.clip_end = 4000.
    return c


def cielo(hdr=None, fuerza=.6, tinte=(.02, .025, .06)):
    sc = bpy.context.scene; w = bpy.data.worlds.new('noche'); sc.world = w; w.use_nodes = True; nt = w.node_tree; bg = nt.nodes['Background']
    if hdr and os.path.exists(hdr):
        e = nt.nodes.new('ShaderNodeTexEnvironment'); e.image = bpy.data.images.load(hdr); nt.links.new(e.outputs[0], bg.inputs[0])
    else:
        # degradado: resplandor de la ciudad en el horizonte y azul profundo arriba
        tc = nt.nodes.new('ShaderNodeTexCoord'); sx = nt.nodes.new('ShaderNodeSeparateXYZ'); cr = nt.nodes.new('ShaderNodeValToRGB')
        nt.links.new(tc.outputs['Generated'], sx.inputs[0]); nt.links.new(sx.outputs['Z'], cr.inputs[0]); nt.links.new(cr.outputs[0], bg.inputs[0])
        e = cr.color_ramp.elements; e[0].position = 0.; e[0].color = (tinte[0] * 7 + .02, tinte[1] * 4 + .012, tinte[2] * 2.2, 1); e[1].position = .45; e[1].color = (*tinte, 1)
    bg.inputs[1].default_value = fuerza


def halo(ruta, fuerza=.35):
    """Resplandor de las luces sobre la foto ya guardada (lo que hace el lente de una cámara de noche). Va con Pillow
    porque el compositor de Blender necesita tarjeta gráfica y en un servidor sin pantalla no arranca."""
    try: from PIL import Image, ImageFilter
    except ImportError: print('sin Pillow: foto sin resplandor', flush=True); return
    import numpy as np
    im = Image.open(ruta).convert('RGB'); w = im.width; A = np.asarray(im, dtype=np.float32) / 255.
    k = np.clip((A.max(axis=2, keepdims=True) - .8) / .2, 0, 1) ** 1.5; hl = Image.fromarray((A * k * 255).astype(np.uint8))
    g = sum(np.asarray(hl.filter(ImageFilter.GaussianBlur(w / d)), dtype=np.float32) / 255. * p for d, p in ((260., 1.), (80., .9), (26., .8)))
    Image.fromarray(((1. - (1. - A) * (1. - np.clip(g * fuerza, 0, 1))) * 255).astype(np.uint8)).save(ruta, quality=93)


def render(ruta, cam, w=960, h=540, muestras=64, exposicion=0., gpu=False, resplandor=.35):
    sc = bpy.context.scene; sc.camera = cam; sc.render.engine = 'CYCLES'; sc.cycles.samples = muestras; sc.cycles.use_denoising = True
    sc.cycles.max_bounces = 5; sc.cycles.diffuse_bounces = 3; sc.cycles.glossy_bounces = 3; sc.cycles.transmission_bounces = 4; sc.cycles.sample_clamp_indirect = 6.
    sc.cycles.use_light_tree = True; sc.cycles.caustics_reflective = False; sc.cycles.caustics_refractive = False
    if gpu:
        p = bpy.context.preferences.addons['cycles'].preferences; p.compute_device_type = 'OPTIX'; p.get_devices()
        for dv in p.devices: dv.use = True
        sc.cycles.device = 'GPU'
    sc.render.resolution_x = w; sc.render.resolution_y = h; sc.render.resolution_percentage = 100
    sc.view_settings.view_transform = 'AgX'; sc.view_settings.look = 'AgX - Medium High Contrast'; sc.view_settings.exposure = exposicion
    sc.render.filepath = ruta; sc.render.image_settings.file_format = 'JPEG' if ruta.endswith('.jpg') else 'PNG'; sc.render.image_settings.quality = 92
    bpy.ops.render.render(write_still=True)
    if resplandor: halo(ruta, resplandor)
