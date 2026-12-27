"""Tráfico de principios de los 2000: sedanes, camionetas, taxis y una limusina larga.

Cada carrocería es una superficie continua (secciones a lo largo del coche), con cabina de vidrio, ruedas con rin,
faros y calaveras encendidos. Se modela una vez por variante y se repite como instancia. Sin marcas ni emblemas.
Marco del coche: x hacia adelante, y a la izquierda, z arriba, origen en el piso al centro.
"""
import math, random
import bpy
from mathutils import Matrix, Vector
from base import Malla, foco, liso, MAT

PINTURAS = {'blanco': (.62, .62, .6), 'plata': (.3, .31, .33), 'negro': (.012, .012, .015), 'vino': (.22, .02, .03), 'azul': (.02, .06, .2), 'arena': (.5, .42, .28), 'verde': (.03, .12, .08), 'taxi': (.85, .5, .02)}


def paso(a, b, x): t = max(0., min(1., (x - a) / (b - a))); return t * t * (3 - 2 * t)


def rueda(M, x, y, R=.32, w=.21, lado=1):
    W = Malla(); rr = R * .62
    W.torno([(rr, -w / 2), (R * .94, -w / 2), (R, -w / 3), (R, w / 3), (R * .94, w / 2), (rr, w / 2)], 0, 0, 'goma', 20)
    W.torno([(.0, w / 2 - .05), (rr * .3, w / 2 - .03), (rr * .95, w / 2 - .06), (rr, w / 2)], 0, 0, 'cromo', 20); W.torno([(.0, -w / 2 + .02), (rr, -w / 2)], 0, 0, 'negro', 12)
    T = Matrix.Translation((x, y, R)) @ Matrix.Rotation(-lado * math.pi / 2, 4, 'X'); M.une(W, T)


def coche(nombre, color, L=4.8, W=1.8, H=1.42, cinto=.9, cofre=.78, cajuela=.86, cab=(.62, .28, -.42, -.78), taxi=False, alto_piso=.2):
    """cab = (base del parabrisas, inicio del techo, fin del techo, base del medallón) como fracción de L/2."""
    M = Malla(); pm = 'pint_' + color; n = 26; S = []
    x0, x1, x2, x3 = [c * L / 2 for c in cab]
    def ancho(t): return W / 2 * (1 - .16 * abs(t) ** 5) * (1 - .1 * paso(.9, 1., abs(t)))
    for i in range(n + 1):
        t = -1 + 2 * i / n; x = t * L / 2; w = ancho(t)
        zt = cinto if x3 <= x <= x0 else (cinto + (cofre - cinto) * paso(x0, x0 + L * .12, x) if x > x0 else cinto + (cajuela - cinto) * paso(x3, x3 - L * .06, x))
        zt -= .2 * paso(.86, 1., abs(t)); zb = alto_piso + .14 * paso(.82, 1., abs(t))
        S.append([(x, 0, zb), (x, w * .82, zb), (x, w * .98, zb + .1), (x, w, (zb + zt) * .5 + .05), (x, w * .97, zt - .07), (x, w * .86, zt), (x, 0, zt)])
    for i in range(n):
        for k in range(6):
            for s in (1, -1):
                a, b, c, d = S[i][k], S[i][k + 1], S[i + 1][k + 1], S[i + 1][k]; q = [(p[0], p[1] * s, p[2]) for p in (a, b, c, d)]
                cz = (a[2] + c[2]) / 2 - (cinto + alto_piso) / 2; cy = s * (a[1] + c[1]) / 2
                M.cara(q, pm if k else 'negro', (0, cy if 1 <= k <= 4 else 0, cz if k in (0, 5) else cz * .3), True)
    for S0, nx in ((S[0], -1), (S[-1], 1)): M.cara([(p[0], p[1], p[2]) for p in S0] + [(p[0], -p[1], p[2]) for p in reversed(S0[1:-1])], pm, (nx, 0, 0), True)
    # cabina
    def secc(x, f):
        w = ancho(x / (L / 2)); z = cinto + f * (H - cinto); return [(x, w * .95, cinto - .01), (x, w * (.95 - .15 * f), cinto + (z - cinto) * .93), (x, w * (.95 - .33 * f), z), (x, 0, z)]
    C = [secc(x0, 0.), secc(x1, 1.), secc((x1 + x2) / 2, 1.), secc(x2, 1.), secc(x3, 0.)]
    for i in range(4):
        for k in range(3):
            for s in (1, -1):
                q = [(p[0], p[1] * s, p[2]) for p in (C[i][k], C[i][k + 1], C[i + 1][k + 1], C[i + 1][k])]
                m = 'vidrio_coche' if (k == 0 or i in (0, 3)) else pm
                M.cara(q, m, (.6 if i == 0 else -.6 if i == 3 else 0, s * (1 if k == 0 else .2), 1 if k else .15), True)
    for x in (x1, (x1 + x2) / 2, x2):          # postes
        for s in (1, -1):
            a, b = secc(x - .04, 1.)[:2], secc(x + .04, 1.)[:2]; M.cara([(a[0][0], s * (a[0][1] + .006), a[0][2]), (b[0][0], s * (b[0][1] + .006), b[0][2]), (b[1][0], s * (b[1][1] + .006), b[1][2]), (a[1][0], s * (a[1][1] + .006), a[1][2])], pm, (0, s, .2))
    # ruedas y salpicaderas
    R = .33 if H < 1.6 else .38
    for xr in (L * .31, -L * .3):
        for s in (1, -1):
            w = ancho(xr / (L / 2)); rueda(M, xr, s * (w - .095), R, .21, s)
            k = 14; P = [(xr + (R + .07) * math.cos(math.pi * j / k), (R + .0) + (R + .07) * math.sin(math.pi * j / k)) for j in range(k + 1)]
            M.cara([(px, s * (w + .004), max(alto_piso, pz)) for px, pz in P] + [(xr - R - .07, s * (w + .004), alto_piso), ], 'negro', (0, s, 0))
    # faros, calaveras, parrilla, placas y defensas
    w = ancho(.985) ; xf = L / 2 - .005; zf = cofre - .26
    for s in (1, -1):
        M.cara([(xf + .012, s * w * .5, zf - .07), (xf + .012, s * w * .92, zf - .07), (xf - .05, s * w * .98, zf + .07), (xf + .012, s * w * .5, zf + .07)], 'faro', (1, 0, 0))
        M.cara([(-xf - .012, s * w * .55, cajuela - .34), (-xf - .012, s * w * .94, cajuela - .34), (-xf + .04, s * w * .98, cajuela - .2), (-xf - .012, s * w * .55, cajuela - .2)], 'calavera', (-1, 0, 0))
        M.cara([(xf + .014, s * w * .55, alto_piso + .2), (xf + .014, s * w * .8, alto_piso + .2), (xf + .014, s * w * .8, alto_piso + .27), (xf + .014, s * w * .55, alto_piso + .27)], 'cuarto', (1, 0, 0))
    M.cara([(xf + .012, -w * .42, zf - .08), (xf + .012, w * .42, zf - .08), (xf + .012, w * .42, zf + .05), (xf + .012, -w * .42, zf + .05)], 'negro', (1, 0, 0))
    M.cara([(xf + .014, -w * .44, zf - .09), (xf + .014, w * .44, zf - .09), (xf + .014, w * .44, zf - .075), (xf + .014, -w * .44, zf - .075)], 'cromo', (1, 0, 0))
    M.cara([(-xf - .014, -.16, alto_piso + .28), (-xf - .014, .16, alto_piso + .28), (-xf - .014, .16, alto_piso + .43), (-xf - .014, -.16, alto_piso + .43)], 'placa', (-1, 0, 0))
    M.cara([(-xf - .013, -w * .5, cajuela - .3), (-xf - .013, w * .5, cajuela - .3), (-xf - .013, w * .5, cajuela - .285), (-xf - .013, -w * .5, cajuela - .285)], 'cromo', (-1, 0, 0))
    for s in (1, -1):                           # espejos
        M.caja(x0 - .12, s * (W / 2 - .02) - .09 * (s < 0), cinto + .02, x0 + .02, s * (W / 2 - .02) + .09 * (s > 0), cinto + .13, pm)
    if taxi:
        zr = H + .005; M.caja(-.25, -.42, zr, .05, .42, zr + .17, 'taxi_luz'); M.caja(-.3, -.46, zr - .01, .1, .46, zr + .02, 'negro')
    return M.obj(nombre)


def flota():
    """Las variantes de coche (una malla por variante)."""
    for k, c in PINTURAS.items(): liso('pint_' + k, c, .22 if k != 'plata' else .3, .0 if k not in ('plata', 'arena') else .7, capa=1.)
    V = [coche('sedan_plata', 'plata'), coche('sedan_blanco', 'blanco'), coche('sedan_vino', 'vino', L=4.95, H=1.44), coche('sedan_azul', 'azul', L=4.6, H=1.4),
         coche('sedan_arena', 'arena', L=5.2, W=1.9, H=1.45, cab=(.55, .22, -.4, -.74)), coche('sedan_negro', 'negro', L=5.1, W=1.88),
         coche('camioneta_verde', 'verde', L=4.9, W=1.92, H=1.8, cinto=1.08, cofre=1.0, cajuela=1.06, cab=(.5, .3, -.9, -.97), alto_piso=.3),
         coche('camioneta_blanca', 'blanco', L=5.3, W=2.0, H=1.9, cinto=1.12, cofre=1.05, cajuela=1.1, cab=(.52, .32, -.9, -.97), alto_piso=.32),
         coche('taxi', 'taxi', L=5.3, W=1.95, H=1.48, taxi=True, cab=(.56, .24, -.42, -.76))]
    limo = coche('limusina', 'blanco', L=8.6, W=1.95, H=1.46, cab=(.72, .52, -.62, -.84))
    return V, limo


def trafico(Z=0., semilla=9, y0=-70., y1=450., medio=1.6, carril=3.6):
    rnd = random.Random(semilla); V, limo = flota(); lejos = Matrix.Translation((0, -900, -60)); n = 0
    for o in V + [limo]: o.matrix_world = lejos
    def pon(o, x, y, norte):
        nonlocal n
        c = bpy.data.objects.new(f'{o.name}_{n}', o.data); bpy.context.scene.collection.objects.link(c); n += 1
        c.matrix_world = Matrix.Translation((x, y, Z)) @ Matrix.Rotation(math.pi / 2 if norte else -math.pi / 2, 4, 'Z'); L = max(v.co.x for v in o.data.vertices); s = 1 if norte else -1
        foco(f'faros_{n}', (x, y + s * (L + .1), Z + .62), (1., .93, .8), 1500., .12, 'SPOT', (x, y + s * (L + 14.), Z - .3), 70.)
        foco(f'calaveras_{n}', (x, y - s * (L + .25), Z + .6), (1., .03, .02), 22., .3)
    for k in range(4):
        for norte in (True, False):
            x = (medio + (k + .5) * carril) * (1 if norte else -1); y = y0 + rnd.uniform(0, 20)
            while y < y1:
                if norte and k == 3 and 60 < y < 75: o = limo
                else: o = V[-1] if rnd.random() < .16 else V[rnd.randrange(len(V) - 1)]
                pon(o, x + rnd.uniform(-.25, .25), y, norte); y += rnd.uniform(14., 60.) + (5 if o is limo else 0)
    return n
