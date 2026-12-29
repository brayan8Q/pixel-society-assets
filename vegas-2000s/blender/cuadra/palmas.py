"""Palmeras de la cuadra, hoja por hoja.

- datilera (Phoenix dactylifera): tronco grueso con cicatrices, copa de frondas pinnadas y, como en el Strip, el tronco
  envuelto en una espiral de foquitos.
- abanico mexicana (Washingtonia robusta): tronco alto y delgado, copa de hojas en abanico y falda de hojas secas.
Cada especie se modela una vez por variante y se repite como instancia (misma malla), girada y escalada.
"""
import math, random
import bpy
from mathutils import Matrix, Vector
from base import Malla, focos_malla


def fronda(M, base, az, elev, largo, rnd, mat='hoja', n=26, caida=1.):
    """Fronda pinnada: raquis que se arquea por su peso y dos hileras de folíolos en V."""
    ca, sa = math.cos(az), math.sin(az); p = Vector(base); e = elev; paso = largo / n; R = [p.copy()]; E = [e]
    for i in range(n):
        e -= caida * (1.5 + 2.6 * i / n) * math.pi / 180 * (30 / n) * 1.9
        p = p + Vector((ca * math.cos(e), sa * math.cos(e), math.sin(e))) * paso; R.append(p.copy()); E.append(e)
    lado = Vector((-sa, ca, 0))
    for i in range(n):
        a, b = R[i], R[i + 1]; w = .035 * (1 - i / n) + .008
        M.cara([a - lado * w, a + lado * w, b + lado * w, b - lado * w], 'raquis', (0, 0, 1))
        if i < 2: continue
        t = i / n; lf = largo * (.2 + .16 * math.sin(math.pi * min(1., t * 1.25)) ** .7) * (1. if t < .85 else (1 - t) / .15 * .8 + .2)
        d = Vector((ca * math.cos(E[i]), sa * math.cos(E[i]), math.sin(E[i])))
        for s in (-1, 1):
            for k in range(2):
                q = a.lerp(b, k * .5 + rnd.uniform(-.1, .1)); v = (lado * s * .78 + d * .5 + Vector((0, 0, .22 - .5 * t))).normalized()
                tip = q + v * lf * rnd.uniform(.85, 1.1) + Vector((0, 0, -lf * .22)); mid = q.lerp(tip, .5) + Vector((0, 0, lf * .07)); ww = d * (.022 + .012 * (1 - t))
                M.cara([q - ww, q + ww, mid + ww * 1.2, mid - ww * 1.2], mat, (0, 0, 1)); M.cara([mid - ww * 1.2, mid + ww * 1.2, tip], mat, (0, 0, 1))


def datilera(nombre, h=9., semilla=1, focos=True):
    rnd = random.Random(semilla); M = Malla(); r = .3
    # tronco con anillos de cicatrices
    P = [(r * 1.35, 0), (r * 1.1, .25)]; n = int(h / .18)
    for i in range(n): z = .25 + (h - .25) * i / n; P += [(r * (1.02 - .12 * i / n), z), (r * (.93 - .12 * i / n), z + .09)]
    P += [(r * 1.25, h), (r * 1.45, h + .35), (r * 1.2, h + .7), (r * .4, h + .95), (0., h + 1.)]
    M.torno(P, 0, 0, 'corteza', 14)
    # copa: jóvenes arriba y viejas colgando
    N = 44
    for k in range(N):
        t = k / (N - 1); az = k * 2.39996 + rnd.uniform(-.2, .2); el = math.radians(78 - 118 * t ** 1.1 + rnd.uniform(-6, 6))
        fronda(M, (0, 0, h + .75 - .35 * t), az, el, rnd.uniform(3.3, 4.1) * (.8 + .2 * math.sin(math.pi * t)), rnd, 'hoja' if t < .82 else 'hoja_seca', caida=.7 + .9 * t)
    for k in range(10):                      # racimos de dátiles
        az = rnd.uniform(0, 6.28); M.torno([(.0, 0), (.09, -.25), (.12, -.6), (.05, -.9), (.0, -.95)], .45 * math.cos(az), .45 * math.sin(az), 'datil', 6, z0=h + .35)
    o = M.obj(nombre); objs = [o]
    if focos:
        pts = []; z = .5; a = 0.
        while z < h * .82:
            rr = r * (1.02 - .12 * z / h) + .035; pts.append((rr * math.cos(a), rr * math.sin(a), z)); a += .085 / rr; z += .085 * .3 / (2 * math.pi * rr)
        f = focos_malla(pts, .022, 'foquito', nombre + '_focos', seg=4); f.parent = o; objs.append(f)
    return objs


def abanico(nombre, h=16., semilla=1):
    rnd = random.Random(semilla); M = Malla(); r = .2
    P = [(r * 1.6, 0), (r * 1.15, .5)]; n = int(h / .3)
    for i in range(n): z = .5 + (h - .5) * i / n; P += [(r * (1.05 - .25 * i / n), z), (r * (.98 - .25 * i / n), z + .15)]
    P += [(r * .8, h), (0., h + .2)]
    M.torno(P, rnd.uniform(-.1, .1), 0, 'corteza', 10)
    def hoja(base, az, el, mat, rad=.95, pec=1.1):
        ca, sa = math.cos(az), math.sin(az); d = Vector((ca * math.cos(el), sa * math.cos(el), math.sin(el))); lado = Vector((-sa, ca, 0)); arriba = lado.cross(d)
        c = Vector(base) + d * pec; M.cara([Vector(base) - lado * .02, Vector(base) + lado * .02, c + lado * .02, c - lado * .02], 'raquis', (0, 0, 1))
        k = 16
        for i in range(k):
            a0 = -1.9 + 3.8 * i / k; a1 = -1.9 + 3.8 * (i + 1) / k; am = (a0 + a1) / 2
            p0 = c + (d * math.cos(a0) + lado * math.sin(a0)) * rad * .96; p1 = c + (d * math.cos(a1) + lado * math.sin(a1)) * rad * .96
            pm = c + (d * math.cos(am) + lado * math.sin(am)) * rad * 1.08 + arriba * .05 - Vector((0, 0, rad * .25 * abs(math.sin(am))))
            M.cara([c, p0, pm], mat, (0, 0, 1)); M.cara([c, pm, p1], mat, (0, 0, 1))
    for k in range(34):
        t = k / 33; hoja((0, 0, h + .1 - .3 * t), k * 2.39996, math.radians(80 - 125 * t + rnd.uniform(-8, 8)), 'hoja', rnd.uniform(.8, 1.05), rnd.uniform(.9, 1.4))
    for k in range(40):                      # falda de hojas secas pegada al tronco
        t = k / 39; hoja((0, 0, h - .3 - 1.8 * t), k * 2.39996, math.radians(-62 - 22 * t + rnd.uniform(-6, 6)), 'hoja_seca', rnd.uniform(.6, .85), rnd.uniform(.3, .6))
    return [M.obj(nombre)]


def copia(objs, x, y, z, giro=0., escala=1., nombre=None):
    """Instancia de una palmera (comparte malla con la original)."""
    r = None
    for o in objs:
        c = bpy.data.objects.new((nombre or o.name) + '_i', o.data); bpy.context.scene.collection.objects.link(c)
        if o.parent and r: c.parent = r
        else: c.matrix_world = Matrix.Translation((x, y, z)) @ Matrix.Rotation(giro, 4, 'Z') @ Matrix.Scale(escala, 4); r = c
    return r


def palmeras(XF, Z0, semilla=5):
    """Planta las palmeras: datileras iluminadas al borde de la banqueta y en la plaza del Paris, abanicos en el camellón."""
    rnd = random.Random(semilla); lejos = Matrix.Translation((0, -900, -50))
    D = [datilera(f'datilera{i}', 8.5 + i * 1.1, 20 + i) for i in range(3)]; A = [abanico(f'abanico{i}', 14. + i * 2.5, 40 + i) for i in range(3)]
    for g in D + A: g[0].matrix_world = lejos                      # las originales se guardan fuera de cuadro
    y = -60.
    while y < 440.:
        if not (150 < y < 172 or 80 < y <= 150): copia(D[rnd.randrange(3)], 18.3 + rnd.uniform(-.2, .2), y + rnd.uniform(-1, 1), Z0, rnd.uniform(0, 6.28), rnd.uniform(.9, 1.08))      # (frente a la entrada del Aladdin no había palmeras al borde de la banqueta)
        y += 11.5
    y = -70.
    while y < 450.:
        if abs((y + 60.) % 42.) > 4.: copia(A[rnd.randrange(3)], rnd.uniform(-.3, .3), y, .2, rnd.uniform(0, 6.28), rnd.uniform(.9, 1.1))
        y += 9.
    for y in (172., 184., 196., 245., 258., 270., 282.): copia(D[rnd.randrange(3)], XF + 2.2, y, Z0, rnd.uniform(0, 6.28), rnd.uniform(.85, 1.))
    y = -60.
    while y < 440.: copia(D[rnd.randrange(3)], -17.9 - 4.5, y + rnd.uniform(-1.5, 1.5), Z0, rnd.uniform(0, 6.28), rnd.uniform(.9, 1.1)); y += 14.
    return D, A
