# Esfinge del Luxor, medida sobre fotografías de 2003-2004 (frente, tres cuartos, perfil y costado).
# Unidad: 5 = de la banda de la frente a la barbilla. Origen al centro de la cara; +z hacia la calle.
PIEL, AZUL, OCRE = 0xe6d5b6, 0x4a86c0, 0xd9a43c
def pon(L, t, rx=0, s=(1, 1, 1)):
    A = Matrix.Translation(t) @ Euler((rx, 0, 0)).to_matrix().to_4x4() @ Matrix.Diagonal((*s, 1)); I = A.inverted()
    for p in L:
        p.o.data.transform(A)
        if callable(p.c): p.c = (lambda f: lambda x, y, z: f(*(I @ Vector((x, y, z)))))(p.c)
    return L
def _tabla(T, y):
    T = sorted(T); 
    if y <= T[0][0]: return T[0][1:]
    if y >= T[-1][0]: return T[-1][1:]
    for i in range(len(T) - 1):
        if T[i][0] <= y <= T[i + 1][0]:
            a, b, c, d = T[max(i - 1, 0)], T[i], T[i + 1], T[min(i + 2, len(T) - 1)]; t = (y - b[0]) / (c[0] - b[0]); return [.5 * (2 * q + (r - p) * t + (2 * p - 5 * q + 4 * r - s) * t * t + (3 * q - 3 * r + s - p) * t ** 3) for p, q, r, s in zip(a[1:], b[1:], c[1:], d[1:])]
_G = lambda d, s: math.exp(-(d / s) ** 2)
def _sm(a, b, x): t = max(0., min(1., (x - a) / (b - a))); return t * t * (3 - 2 * t)
#        renglón: y, z al centro, medio ancho, z del costado
CARA = [(3.3, .9, 1.5, -.9), (2.55, 1.88, 2.25, -.4), (1.9, 2.04, 2.48, -.3), (1.2, 2.06, 2.5, -.3), (.4, 2.12, 2.5, -.3), (-.4, 2.16, 2.45, -.34), (-1.1, 2.16, 2.32, -.4), (-1.7, 2.12, 2.12, -.46), (-2.15, 1.94, 1.95, -.52), (-2.5, 1.62, 1.66, -.6)]
def rasgos(x, y):
    """relieve de la cara en z: nariz, cejas, cuencas, pómulos, labios y barbilla"""
    q = abs(x); z = 0.
    if -.45 < y < 2.2:   # nariz recta: nace entre las cejas y termina ancha
        t = max(0., min(1., (1.75 - y) / 1.7)); h = .08 + .66 * t ** 1.15; h *= _sm(-.17, .06, y) * (1 - _sm(1.6, 2.1, y)); s = .24 + .16 * t; z += h * math.exp(-(q / s) ** 2.4)
    z += .4 * _G(q - .4, .2) * _G(y - .05, .2) + .1 * _G(x, .3) * _G(y - .12, .22)
    z += .09 * _G(y - (2.2 - .2 * max(0, q - 1.2) ** 2), .15) * _sm(.25, .6, q)
    z -= .24 * _G(q - 1.2, .72) * _G(y - 1.62, .26) + .2 * _G(q - .5, .22) * _G(y - 1.4, .34) + .12 * _G(q - 1.2, .7) * _G(y - 1.02, .2)
    z += .16 * math.exp(-((q - 1.08) / .62) ** 4) * _G(y - 1.4, .38)
    z += .14 * _G(q - 1.35, .75) * _G(y - .25, .6)
    z -= .07 * _G(q - (.62 + max(0, .1 - y) * .45), .13) * _sm(-1.1, -.6, y) * (1 - _sm(-.2, .15, y))
    z += .22 * _G(x, .95) * _G(y + 1.0, .5)
    bow = .05 * _G(q - .22, .16) - .05 * _G(x, .1)
    z += .29 * _G(y + .85 + .05 * q - bow, .15) * (1 - _sm(.48, .84, q)); z += .33 * _G(y + 1.33 - .08 * q, .2) * (1 - _sm(.4, .78, q)); z -= .26 * _G(y + 1.07 - .03 * q * q, .05) * (1 - _sm(.7, .88, q)); z -= .11 * _G(q - .88, .13) * _G(y + 1.05, .14)
    z -= .05 * _G(x, .1) * _G(y + .52, .2); z -= .14 * _G(x, .55) * _G(y + 1.66, .13); z += .16 * _G(x, .62) * _G(y + 2.1, .3); return z
def cara(x, y):
    """punto de la superficie para una x dada (para posar ojos y cejas)"""
    zc, w, zs = _tabla(CARA, y); u = max(-1., min(1., x / w)); s = abs(u) ** (1 / .86); c = math.sqrt(max(0, 1 - s * s)) ** .72; return Vector((x, y, zs + (zc - zs) * c + rasgos(x, y) * min(1, c * 1.6)))
def busto():
    L = []; nu, nv = 128, 118; v, f = [], []
    for j in range(nv + 1):
        y = 3.3 - 5.8 * j / nv; zc, w, zs = _tabla(CARA, y)
        for i in range(nu + 1): a = (i / nu - .5) * PI; s = math.sin(a); x = esp(s, .86) * w; c = max(0., math.cos(a)) ** .72; v.append((x, y, zs + (zc - zs) * c + rasgos(x, y) * min(1, c * 1.6)))
    m = nu + 1
    for j in range(nv):
        for i in range(nu): f.append((j * m + i, (j + 1) * m + i, (j + 1) * m + i + 1, j * m + i + 1))
    # papada y cuello: de la barbilla hacia atrás y luego hacia el pecho
    CU = [(-2.7, 1.0, 1.5, -.66), (-2.78, .4, 1.56, -.8), (-2.9, 0, 1.7, -.95), (-3.3, -.15, 1.86, -1.05), (-4.4, 0, 2.05, -1.1), (-6.4, .4, 2.4, -1.1)]; b0 = nv * m; k0 = len(v)
    for y, zc, w, zs in CU:
        for i in range(nu + 1): a = (i / nu - .5) * PI; v.append((esp(math.sin(a), .92) * w, y, zs + (zc - zs) * max(0., math.cos(a)) ** .85))
    for k in range(len(CU)):
        p = b0 if k == 0 else k0 + (k - 1) * m; q = k0 + k * m
        for i in range(nu): f.append((p + i, q + i, q + i + 1, p + i + 1))
    o = mesh_obj(v, f); apply(o, 'DECIMATE', ratio=.42); L.append(Part(o, PIEL, .42, angle=85)); LI = lambda P, r, c, **k: L.append(limb([(*(cara(p.x, p.y) + Vector((0, 0, r * .25))), r) for p in bez([(*q, 0) for q in P], 6)], c, 6, **{'lit': .4, **k}))
    for s in S2:
        # ojo almendrado: córnea, iris azul, pupila; delineado y ceja azules hasta la sien
        ex, ey, ew = 1.08, 1.38, 1.3; arr = lambda t: ey + .35 * math.sin(PI * t ** .86) ** .75 - .06 * (1 - t); aba = lambda t: ey - .25 * math.sin(PI * t) ** .9 - .06 * (1 - t)
        def pt(u, w, h=.0): x = ex + (u - .5) * ew; p = cara(s * x, aba(u) + (arr(u) - aba(u)) * w); p.z += h + .1 * math.sin(PI * u) * math.sin(PI * w); return tuple(p)
        L.append(malla(lambda u, w: pt(u, w, .02), 18, 8, 0xf6f1e8, lambda *p: (0, 0, 1), lit=.6)); c = Vector(pt(.47, .58, .02)); c.x = s * abs(c.x)
        for r, h, col in ((.29, .012, 0x17406e), (.255, .026, 0x4a98d8), (.12, .04, 0x0a1420)): L.append(malla(lambda a, q: (lambda X, Y: (X, Y, pt((abs(X) - ex) / ew + .5, max(0, min(1, (Y - aba((abs(X) - ex) / ew + .5)) / (arr((abs(X) - ex) / ew + .5) - aba((abs(X) - ex) / ew + .5)))), .02 + h)[2]))(c.x + math.cos(a * 2 * PI) * r * q, c.y + math.sin(a * 2 * PI) * r * q), 22, 3, col, lambda *p: (0, 0, 1), lit=.6))
        x = lambda u: s * (ex + (u - .5) * ew); LI([(x(-.03), aba(0) - .03), (x(.1), arr(.1) + .02), (x(.28), arr(.28) + .03), (x(.5), arr(.5) + .04), (x(.72), arr(.72) + .03), (x(.9), arr(.9) + .02), (x(1.06), ey - .03), (x(1.2), ey - .22), (x(1.3), ey - .56)], .055, 0x2f69a4); LI([(x(-.05), aba(0) - .05), (x(.14), aba(.14) - .02), (x(.35), aba(.35) - .035), (x(.6), aba(.6) - .035), (x(.84), aba(.84) - .02), (x(1.03), ey - .05)], .04, 0x2f69a4)
        P = bez([(s * .44, 2.13, .05), (s * .75, 2.19, .075), (s * 1.15, 2.17, .08), (s * 1.55, 2.04, .075), (s * 1.86, 1.72, .07), (s * 2.02, 1.2, .06), (s * 2.06, .8, .05)], 6); L.append(limb([(*(cara(p.x, p.y) + Vector((0, 0, .02))), p.z) for p in P], 0x2f69a4, 8, flat=(1.1, .6), lit=.4))
        L += [sph(s * .2, -.09, 2.62, .1, 0x5a4634, (1.0, .5, .9), 8)]
        # oreja con hélice y lóbulo
        E = [limb([(s * 2.42, -.15, .2, .1), (s * 2.52, .2, .22, .13), (s * 2.72, .72, .14, .14), (s * 2.94, 1.08, .0, .15), (s * 3.1, 1.0, -.12, .15), (s * 3.12, .6, -.14, .14), (s * 2.98, .1, -.04, .14), (s * 2.76, -.36, .08, .17), (s * 2.56, -.5, .14, .16), (s * 2.44, -.3, .18, .13)], W, 8), sph(s * 2.74, .3, -.06, .5, W, (.7, 1.6, .44), 14), limb([(s * 2.66, .5, .1, .06), (s * 2.86, .5, .08, .07), (s * 2.84, .1, .1, .07), (s * 2.66, -.1, .14, .07)], W, 6)]; L.append(fuse(E, .05, PIEL, 2, .5, lit=.38, angle=80))
    L.append(limb([(*(cara(-.8 + i / 16 * 1.6, -1.07 + .03 * (-.8 + i / 16 * 1.6) ** 2) + Vector((0, 0, .015))), .028) for i in range(17)], 0x7a6450, 5))
    # nemes: casquete con franjas que nacen del borde de la frente y suben hacia la coronilla
    ax = -1.5; R = lambda b: 1 / math.sqrt((math.sin(b) / 3.0) ** 2 + (math.cos(b) / 3.74) ** 2)
    def ye(b): g = abs(b) / PI * 180; return _tabla([(0, 2.42), (25, 2.38), (42, 2.2), (54, 1.85), (64, 1.2), (74, .5), (95, .1)], g)[0]
    def cap(b, t, h=0.): r = (R(b) + h) * max(0, math.cos(t * PI / 2)) ** .5; y0 = ye(b); return (math.sin(b) * r, y0 + (4.4 + h - y0) * math.sin(t * PI / 2) ** 1.05, ax + math.cos(b) * r)
    n = 21
    for k in range(n):
        b0, b1 = (-96 + 192 * k / n) / 180 * PI, (-96 + 192 * (k + 1) / n) / 180 * PI; g = k % 2 == 0; L.append(malla(lambda u, t: cap(b0 + (b1 - b0) * u, t, .05 if g else 0), 3, 18, OCRE if g else AZUL, lambda x, y, z: (x, y - 1.4, z + 1.5), lit=.36, angle=50))
    L.append(limb([(*(Vector(cap((-94 + 188 * i / 40) / 180 * PI, 0)) + Vector((0, .02, -.05))), .1) for i in range(41)], AZUL, 6, lit=.36))
    # alas y caídas: una franja por renglón, cortada con la silueta de la foto
    sil = [(2.3, 2.9), (2.75, 2.6), (5.75, -2.75), (5.62, -3.1), (4.2, -3.75), (3.8, -4.3), (3.05, -6.75), (1.55, -6.75), (1.5, -4.3), (2.1, -2.9), (2.1, -.6)]
    def zf(x, y): return -.75 - .26 * max(0, x - 2.6) + 1.25 * _sm(-2.2, -4.8, y) + .5 * _sm(-4.4, -6.8, y)
    yy = [2.88 - i * .4 for i in range(26)]
    for s in S2:
        for i in range(len(yy) - 1):
            y1, y0 = yy[i], max(yy[i + 1], -6.74); g = i % 2 == 0; a, b = recorte(sil, y1 - .004), recorte(sil, y0 + .004)
            if not a or not b: continue
            e = .07 if g else 0; q = 5; v, f = [], []
            for j in range(q + 1):
                t = j / q; xa, xb = a[0] + (a[1] - a[0]) * t, b[0] + (b[1] - b[0]) * t; v += [(s * xa, y1, zf(xa, y1) + e), (s * xb, y0, zf(xb, y0) + e), (s * xb, y0, zf(xb, y0) - 1.1), (s * xa, y1, zf(xa, y1) - 1.1)]
            for j in range(q):
                for r in range(4): f.append((j * 4 + r, j * 4 + (r + 1) % 4, j * 4 + 4 + (r + 1) % 4, j * 4 + 4 + r))
            f += [(0, 1, 2, 3), tuple(q * 4 + r for r in range(4))]; L.append(Part(fix(mesh_obj(v, f)), OCRE if g else AZUL, .36, angle=30))
    L.append(fuse([limb([(0, 1.6, -2.5, 2.3), (0, -.6, -3.6, 2.7), (0, -3.0, -4.6, 3.3), (0, -5.0, -5.4, 3.5)], W, 20, flat=(1.22, 1))], .3, lambda x, y, z: OCRE if (y / .8) % 1 < .5 else AZUL, 3, .6, lit=.3))
    # cobra
    H = [(-.3, 2.3), (-.36, 2.75), (-.56, 3.3), (-.62, 3.75), (-.42, 4.1), (-.26, 4.4), (.26, 4.4), (.42, 4.1), (.62, 3.75), (.56, 3.3), (.36, 2.75), (.3, 2.3)]; oc = 0x94632a
    L += pon([prism([(-x, y - 2.3) for x, y in H], .42, oc, rot=(0, PI / 2, 0), bev=.14, lit=.34)] + [box(0, .4 + i * .27, .24, .34 + .1 * math.sin(i / 5 * PI), .09, .06, 0x6e4418, .02, lit=.2) for i in range(6)] + [limb([(0, 1.9, .0, .26), (0, 2.25, .12, .27), (0, 2.42, .42, .25), (0, 2.38, .72, .17), (0, 2.34, .84, .08)], oc, 12, flat=(1.1, .8), lit=.34)], (0, 2.3, 2.2), .16, (.7, .7, .8))
    # barba trenzada con casquillo ocre
    L += [prism([(-.9, 0), (.9, 0), (.94, .46), (-.94, .46)], 1.0, OCRE, z=1.3, y=-2.86, rot=(0, PI / 2, 0), bev=.08, lit=.36), limb([(0, -2.8, 1.12, .6), (0, -6.4, 1.0, .56)], 0x2c5c92, 14, flat=(1.42, .95), lit=.25)]
    for i in range(9):
        for e in S2:
            y = -2.92 - i * .38 - (.19 if e > 0 else 0); w = .88 - i * .014; P = [(e * w, y + .14, 1.1, .2), (e * w * .92, y + .05, 1.4, .25), (e * w * .5, y - .12, 1.64, .25), (e * w * .02, y - .3, 1.66, .2), (-e * w * .16, y - .37, 1.56, .12)]; L += [limb(P, AZUL if e > 0 else 0x5a96c4, 10, flat=(.95, .8), lit=.34), limb([(x, yy - q * .62, z + q * .5, .028) for x, yy, z, q in P], 0xb89a62, 5, lit=.36)]
    L += [limb([(math.cos(a) * .28 + s * .55, -6.4 + math.sin(a) * .28, 1.6, .12) for a in [i / 12 * 2 * PI for i in range(13)]], 0x5a96c4, 6, lit=.35) for s in S2]; return L
def faraon():
    """estatua adosada al pecho: 7.4 unidades de alto, pies en y=0"""
    q = 0xe4d6bf; B = [limb([(0, 5.95, -.1, .62), (0, 5.5, .05, .8), (0, 4.8, .08, .72), (0, 4.15, .02, .56), (0, 3.75, 0, .62)], W, 18, flat=(1.32, .72)), limb([(-1.1, 5.72, -.05, .36), (-.5, 5.95, 0, .3), (.5, 5.95, 0, .3), (1.1, 5.72, -.05, .36)], W, 12), sph(.38, 5.4, .42, .42, W, (1.1, .75, .55), 14), sph(-.38, 5.4, .42, .42, W, (1.1, .75, .55), 14), limb([(0, 5.9, 0, .32), (0, 6.5, .08, .3)], W, 12)]
    for s in S2: B += [limb([(s * 1.18, 5.68, -.05, .38), (s * 1.34, 5.0, 0, .32), (s * 1.34, 4.2, .1, .27), (s * 1.28, 3.5, .22, .21), (s * 1.24, 3.05, .3, .28)], W, 12), limb([(s * .4, 3.0, .05, .46), (s * .42, 1.75, .1, .36), (s * .42, 1.55, .12, .34), (s * .42, .95, .02, .33), (s * .42, .25, .05, .22)], W, 14), limb([(s * .42, .16, .0, .22), (s * .45, .14, .6, .22), (s * .46, .1, .9, .15)], W, 10)]
    L = [fuse(B, .085, q, 2, .5, lit=.4, angle=80), lathe([(.5, 0), (.94, .02), (.9, .7), (.8, 1.35), (.72, 1.62), (.5, 1.64)], 0, 2.35, .02, 0xf4efe6, 26, sc=(1, 1, .74), wave=(13, .02), lit=.5), lathe([(.6, 0), (.76, 0), (.76, .2), (.6, .2)], 0, 3.86, .02, 0xa27648, 24, sc=(1, 1, .74), lit=.35), prism([(-.12, .95), (.12, .95), (.3, -.1), (-.3, -.1)], .16, 0xf6f1e8, z=.72, y=2.35, rot=(0, PI / 2, 0), bev=.03, lit=.5)] + [box(0, 2.33 + i * .17, .8, .4, .04, .05, 0xcabda8, 0) for i in range(5)]
    c = [sph(0, 6.9, .22, .52, q, (.94, 1.08, .92), 22, lit=.42), limb([(0, 7.05, .66, .06), (0, 6.82, .76, .09)], q, 8, lit=.42), limb([(-.17, 6.6, .66, .03), (0, 6.59, .72, .055), (.17, 6.6, .66, .03)], 0xc4aa90, 8), prism([(-.15, 6.4), (.15, 6.4), (.13, 6.02), (-.13, 6.02)], .22, 0x3c5c7a, z=.62, rot=(0, PI / 2, 0), bev=.03, lit=.3), sph(0, 7.12, .06, .62, 0x6a7f90, (.98, .95, 1), 20, lit=.35)]
    cut(c[-1], [box(0, 5.6, .9, 2, 1.62, .9, W, 0)])
    for s in S2: c += [sph(s * .2, 6.98, .62, .085, 0x2f69a4, (1.3, .7, .5), 8, lit=.4), limb([(s * .06, 7.12, .66, .02), (s * .22, 7.18, .62, .03), (s * .4, 7.08, .48, .02)], 0x2f69a4, 5), sph(s * .5, 6.9, .2, .14, q, (.5, 1.2, .7), 8, lit=.4)] + [Part(fix(mesh_obj([(s * a0, y1, .16), (s * a1, y1, .02), (s * b1, y0, .02), (s * b0, y0, .2), (s * a0, y1, -.4), (s * a1, y1, -.4), (s * b1, y0, -.4), (s * b0, y0, -.4)], [(0, 1, 2, 3), (4, 7, 6, 5), (0, 3, 7, 4), (1, 5, 6, 2), (0, 4, 5, 1), (3, 2, 6, 7)])), 0xb08a5a if i % 2 else 0x5f7488, .35, angle=30) for i, (y1, y0, a0, a1, b0, b1) in enumerate([(7.2 - j * .16, 7.04 - j * .16, .42 - max(0, j - 5) * .02, .6 + (j if j < 6 else 11 - j) * .062, .42 - max(0, j - 4) * .02, .6 + (j + 1 if j < 5 else 10 - j) * .062) for j in range(10)])]
    return L + pon(c + [limb([(0, 7.5, .5, .1), (0, 7.7, .64, .12), (0, 7.78, .76, .06)], 0x94632a, 8, lit=.35)], (0, .45, 0), 0, (1.32, .94, 1.15))
def esfinge():
    c = PIEL; Y = 17.4; B = [limb([(0, 12.0, -5.2, 4.2), (0, 9, -5.6, 5.0), (0, 5, -5.4, 5.2)], W, 24, flat=(1.12, .82)), limb([(0, 10.2, -6, 4.8), (0, 9.4, -10, 5.5), (0, 8.4, -16, 5.5), (0, 8.2, -23, 5.2), (0, 6.6, -28, 3.6), (0, 4.6, -30.4, 1.8)], W, 22, flat=(1.12, 1))]
    for s in S2: B += [limb([(s * 3.2, 12.3, -6.4, 2.4), (s * 5.2, 11.0, -5.8, 3.0), (s * 6.5, 7.8, -4.4, 3.2), (s * 6.6, 6.2, -3.4, 3.0)], W, 20), sph(s * 5.6, 5.4, -22.5, 5.2, W, (.72, 1.05, 1.2), 20), limb([(s * 7.6, 1.6, -27, 1.6), (s * 8.4, 1.5, -20, 1.6), (s * 8.4, 1.4, -14.5, 1.7)], W, 12)]
    dedos = [fuse([limb([(s * 6.5 + d * .62, 3.5, 4.5, 1.5), (s * 6.5 + d * .85, 3.6, 8.5, 1.15), (s * 6.5 + d, 3.6, 11.6, 1.1), (s * 6.5 + d * 1.05, 3.6, 14.0, 1.16), (s * 6.5 + d * 1.05, 2.4, 15.7, 1.12), (s * 6.5 + d * 1.05, .95, 16.1, .95)], W, 14) for d in (-2.3, -.77, .77, 2.3)] + [limb([(s * 6.4, 8.4, -5.0, 2.6), (s * 6.6, 6.4, -3.4, 3.1), (s * 6.7, 4.8, -.6, 3.1), (s * 6.6, 3.6, 4, 2.85), (s * 6.5, 3.1, 9, 2.6), (s * 6.5, 2.6, 13, 2.2)], W, 20)], .22, c, 6, .28, lit=.36, angle=70) for s in S2]
    L = dedos + [fuse(B, .34, c, 22, .3, lit=.36, angle=85)] + pon(busto(), (0, Y, -1.4), -.09)
    L += [box(0, 2.2, .1, 2.9, 9.7, 2.4, 0xdac8a8, .06, lit=.36), box(0, 0, .3, 5, 2.4, 3.6, 0xd4c2a2, .1, lit=.3)] + pon(faraon(), (0, 2.7, 1.6), 0, (.8, 1.16, .84)); L.append(box(0, .1, -11, 13.4, 3.4, 7, 0x1c1814, .3, lit=.02))
    model('esfinge', L, ligero=.1)
