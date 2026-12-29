"""La torre Eiffel del Paris: réplica a media escala (165 m), de celosía de verdad: cada pata con sus cuatro
montantes y sus cruces, los arcos decorativos de la base, tres plataformas y el remate con faro.
Coordenadas del mundo (X oriente, Y norte, Z arriba).
"""
import math
from mathutils import Vector
from base import Malla, foco, kelvin, focos_malla, texto, fachada_este
from mathutils import Matrix

H = 165.
P1, P2, P3 = 28.5, 57.5, 138.          # alturas de las tres plataformas (la mitad de las reales)


def viga(M, p, q, t, mat='pa_torre'):
    """Barra de sección cuadrada de lado t entre dos puntos."""
    p, q = Vector(p), Vector(q); e = q - p
    if mat == 'pa_torre': t *= 1.75                       # en las fotos la celosía se lee maciza, no de alambre
    if e.length < 1e-6: return
    a = e.cross(Vector((0, 0, 1)));  a = a if a.length > 1e-6 else e.cross(Vector((1, 0, 0)))
    a.normalize(); b = e.cross(a).normalized(); a *= t / 2; b *= t / 2
    C = [a + b, a - b, -a - b, -a + b]
    for i in range(4): c0, c1 = C[i], C[(i + 1) % 4]; M.cara([p + c0, p + c1, q + c1, q + c0], mat, c0 + c1)


def perfil(z):
    """A la altura z: (distancia del eje de la torre al centro de cada pata, medio ancho de la pata)."""
    if z <= P2:
        t = z / P2; c = 24.75 * (1 - t) ** 1.55 + 5.9 * t ** .9 * (1 - (1 - t) ** 1.55) / max(1e-6, t ** .9) if t > 0 else 24.75
        c = 24.75 + (5.9 - 24.75) * (1 - (1 - t) ** 1.7); hw = 6.25 + (2.4 - 6.25) * t ** .75
        return c, hw
    t = (z - P2) / (H - 5. - P2); return 0., 8.3 * (1 - t) ** 1.9 + 1.5 * (1 - (1 - t) ** 1.9)


def torre(cx, cy, z0=0., techo=None, podio=None):
    """Las dos patas del frente (poniente) bajan a la plaza sobre zapatas de piedra; las dos de atrás atraviesan el techo
    del casino a la altura `techo` (ahí llevan brocal). `podio` = (x0, x1) si se quiere además el cuerpo del casino."""
    M = Malla(); luces = []; pts = []                       # pts = hileras de focos dorados que perfilan la torre
    def hilera(p, q, paso=1.1):
        p, q = Vector(p), Vector(q); n = max(1, int((q - p).length / paso))
        for i in range(n): pts.append(tuple(p.lerp(q, i / n)))
    zs = [0.]
    while zs[-1] < P2 - 2.5: zs.append(min(P2, zs[-1] + 3.2 + zs[-1] * .035))
    zs[-1] = P2
    # cuatro patas hasta la segunda plataforma
    for sx in (-1, 1):
        for sy in (-1, 1):
            ant = None
            for z in zs:
                c, hw = perfil(z); E = [Vector((cx + sx * (c + ax * hw), cy + sy * (c + ay * hw), z0 + z)) for ax, ay in ((-1, -1), (1, -1), (1, 1), (-1, 1))]
                mat = 'pa_torre'; k = 4 if z <= P1 else (3 if z < P2 * .8 else 2)      # paños de celosía por cara
                for i in range(4): viga(M, E[i], E[(i + 1) % 4], .2, mat)
                if ant:
                    for i in range(4):
                        viga(M, ant[i], E[i], .42, mat); j = (i + 1) % 4; o = (E[i] - Vector((cx, cy, E[i].z))).normalized() * .3; hilera(ant[i] + o, E[i] + o)
                        for q in range(k):
                            a0 = ant[i].lerp(ant[j], q / k); a1 = ant[i].lerp(ant[j], (q + 1) / k); e0 = E[i].lerp(E[j], q / k); e1 = E[i].lerp(E[j], (q + 1) / k)
                            viga(M, a0, e1, .13, mat); viga(M, a1, e0, .13, mat)
                            if q: viga(M, a0, e0, .2, mat)
                ant = E
    # fuste único de la segunda plataforma a la punta
    zs2 = [P2]
    while zs2[-1] < H - 6.: zs2.append(min(H - 5., zs2[-1] + 3.6))
    ant = None
    for z in zs2:
        _, hw = perfil(z); E = [Vector((cx + ax * hw, cy + ay * hw, z0 + z)) for ax, ay in ((-1, -1), (1, -1), (1, 1), (-1, 1))]
        for i in range(4): viga(M, E[i], E[(i + 1) % 4], .16)
        if ant:
            for i in range(4):
                viga(M, ant[i], E[i], .34); j = (i + 1) % 4; viga(M, ant[i], E[j], .13); viga(M, ant[j], E[i], .13); o = (E[i] - Vector((cx, cy, E[i].z))).normalized() * .25; hilera(ant[i] + o, E[i] + o)
                m0 = (ant[i] + ant[j]) / 2; m1 = (E[i] + E[j]) / 2; viga(M, m0, m1, .16)
        ant = E
    # arcos decorativos de la base (uno por lado)
    c0, h0 = perfil(0.); c1, h1 = perfil(P1); n = 18
    for k in range(4):
        ax, ay = ((1, 0), (0, 1), (-1, 0), (0, -1))[k]; tx, ty = -ay, ax; off = c1 + h1 + .1
        A = []; B = []
        for i in range(n + 1):
            t = i / n; s = (t * 2 - 1); r = c0 - h0 - 1.2; u = s * r; zc = 5. + (P1 - 9.) * math.sqrt(max(0., 1 - s * s)) ** 1.0
            ca, _ = perfil(max(0., zc)); o = max(off, perfil(zc)[0] + perfil(zc)[1])
            A.append(Vector((cx + ax * o + tx * u, cy + ay * o + ty * u, z0 + zc))); B.append(Vector((cx + ax * o + tx * u * 1.07, cy + ay * o + ty * u * 1.07, z0 + zc + 2.2 * math.sqrt(max(0., 1 - s * s)) + .6)))
        for i in range(n):
            viga(M, A[i], A[i + 1], .26); viga(M, B[i], B[i + 1], .26); viga(M, A[i], B[i], .12); viga(M, A[i], B[i + 1], .1); hilera(A[i] + Vector((ax, ay, -.2)) * .3, A[i + 1] + Vector((ax, ay, -.2)) * .3)
    # plataformas. La primera lleva el restaurante: caja de vidrio oscuro bajo una losa oscura volada, con su letrero amarillo
    def plataforma(z, r, alto, rest=False):
        M.caja(cx - r, cy - r, z0 + z, cx + r, cy + r, z0 + z + .5, 'pa_torre'); M.caja(cx - r - .6, cy - r - .6, z0 + z + .5, cx + r + .6, cy + r + .6, z0 + z + .75, 'pa_torre')
        if rest:
            M.caja(cx - r + .8, cy - r + .8, z0 + z + .75, cx + r - .8, cy + r - .8, z0 + z + alto, 'pa_vidrio_rest', 'zZ')
            ra, rb, zt = r + 4.2, perfil(z + alto + 5.5)[0] + perfil(z + alto + 5.5)[1] + .3, z0 + z + alto + 5.5      # techo café inclinado del restaurante, volado sobre el vidrio
            A = [(cx - ra, cy - ra, z0 + z + alto + .45), (cx + ra, cy - ra, z0 + z + alto + .45), (cx + ra, cy + ra, z0 + z + alto + .45), (cx - ra, cy + ra, z0 + z + alto + .45)]
            B = [(cx - rb, cy - rb, zt), (cx + rb, cy - rb, zt), (cx + rb, cy + rb, zt), (cx - rb, cy + rb, zt)]
            for i, nn in enumerate(((0, -1, 1), (1, 0, 1), (0, 1, 1), (-1, 0, 1))): j = (i + 1) % 4; M.cara([A[i], A[j], B[j], B[i]], 'pa_techo_rest', nn)
            M.caja(cx - ra, cy - ra, z0 + z + alto - .25, cx + ra, cy + ra, z0 + z + alto + .45, 'pa_techo_rest'); M.caja(cx - r - 2.2, cy - r - 2.2, z0 + z - .2, cx + r + 2.2, cy + r + 2.2, z0 + z + .75, 'pa_techo_rest')
            M.caja(cx - r - 1.6, cy - r - 1.6, z0 + z + alto, cx + r + 1.6, cy + r + 1.6, z0 + z + alto + .45, 'pa_losa'); M.caja(cx - r + 1.5, cy - r + 1.5, z0 + z + alto + .45, cx + r - 1.5, cy + r - 1.5, z0 + z + alto + .9, 'pa_losa', 'z')
            for i in range(int(2 * r / 1.6) + 1):
                for sx, sy, hor in ((-1, 0, False), (1, 0, False), (0, -1, True), (0, 1, True)):
                    u = -r + .8 + i * (2 * r - 1.6) / max(1, int(2 * r / 1.6))
                    x, y = (cx + u, cy + sy * (r - .8)) if hor else (cx + sx * (r - .8), cy + u)
                    M.caja(x - .06, y - .06, z0 + z + .75, x + .06, y + .06, z0 + z + alto, 'pa_losa', 'zZ')
        for i in range(int(8 * r / 1.2)):                 # barandal perimetral
            q = i / int(8 * r / 1.2) * 4; e = int(q); f = q - e; rr = r + .5
            x, y = ((-rr + 2 * rr * f, -rr), (rr, -rr + 2 * rr * f), (rr - 2 * rr * f, rr), (-rr, rr - 2 * rr * f))[e]
            M.caja(cx + x - .03, cy + y - .03, z0 + z + .75, cx + x + .03, cy + y + .03, z0 + z + 1.8, 'pa_torre', 'z')
        rr = r + .75; zz = z0 + z + .62; C = [(cx - rr, cy - rr, zz), (cx + rr, cy - rr, zz), (cx + rr, cy + rr, zz), (cx - rr, cy + rr, zz)]
        for i in range(4): hilera(C[i], C[(i + 1) % 4], .9)
    c, hw = perfil(P1); r1 = c + hw + .6; plataforma(P1, r1, 4.2, True)
    c, hw = perfil(P2); plataforma(P2, c + hw + 1.2, 3.2)
    _, hw = perfil(P3); plataforma(P3, hw + 1.4, 2.8)
    # remate: cabina, cupulín y faro
    M.torno([(1.9, 0), (1.9, 2.2), (2.3, 2.3), (1.2, 3.6), (.5, 4.2), (.4, 7.), (.0, 7.4)], cx, cy, 'pa_torre', 12, z0=z0 + H - 8.)
    M.torno([(.0, -.4), (.45, -.2), (.5, .2), (.0, .45)], cx, cy, 'faro', 10, z0=z0 + H)
    if techo:                                              # brocal donde cada pata de atrás sale del techo del casino
        c, hw = perfil(techo); z = z0 + techo; g = hw + .9
        for sy in (-1, 1):
            px, py = cx + c, cy + sy * c
            M.caja(px - g, py - g, z, px + g, py - g + .5, z + .8, 'pa_techo'); M.caja(px - g, py + g - .5, z, px + g, py + g, z + .8, 'pa_techo')
            M.caja(px - g, py - g, z, px - g + .5, py + g, z + .8, 'pa_techo'); M.caja(px + g - .5, py - g, z, px + g, py + g, z + .8, 'pa_techo')
        if podio: M.caja(podio[0], cy - 38., z0, podio[1], cy + 38., z, 'pa_techo', 'z')
    c0, h0 = perfil(0.)
    for sy in (-1, 1):                                     # zapatas de las patas del frente, en la plaza
        for ax, ay in ((-1, -1), (1, -1), (1, 1), (-1, 1)):
            px, py = cx - (c0 + ax * h0), cy + sy * (c0 + ay * h0); M.caja(px - 1.2, py - 1.2, z0, px + 1.2, py + 1.2, z0 + 1.3, 'pa_piedra', 'z'); M.caja(px - .9, py - .9, z0 + 1.3, px + .9, py + .9, z0 + 1.7, 'pa_piedra', 'z')
    o = M.obj('torre_eiffel')
    focos_malla(pts, .16, 'pa_foco_oro', 'torre_focos', seg=5)
    T = fachada_este(cx - r1 - 4.25, cy)                    # letrero del restaurante sobre el canto de la losa, hacia la avenida
    texto('EIFFEL TOWER RESTAURANT', 'barlow-700.ttf', 1.05, 'pa_letra_amarilla', T @ Matrix.Translation((0, 0, z0 + P1 + 4.2 - .1)), .05, 'torre_restaurante')
    # iluminación dorada: la da sobre todo el propio material y las hileras de focos; estos reflectores solo modelan el volumen
    for sx in (-1, 1):
        for sy in (-1, 1):
            foco(f'torre_pie{sx}{sy}', (cx + sx * (c0 + h0 + 6.), cy + sy * (c0 + h0 + 6.), z0 + max(3., (techo or 0.) + 2. if sx > 0 else 3.)), (1., .42, .06), 12000., .5, 'SPOT', (cx + sx * 8., cy + sy * 8., z0 + 50.), 50.)
            foco(f'torre_medio{sx}{sy}', (cx + sx * 11., cy + sy * 11., z0 + P2 + 1.), (1., .42, .06), 8000., .4, 'SPOT', (cx + sx * 1.5, cy + sy * 1.5, z0 + 135.), 28.)
    return o
