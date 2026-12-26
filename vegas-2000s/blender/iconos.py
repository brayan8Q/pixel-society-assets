# Esculturas y letreros emblemáticos, modelados a partir de fotografías de la época. Se ejecuta dentro de modelos.py.
from mathutils import noise as NZ
S2 = (-1, 1)
def malla(fn, nu, nv, c, hacia=None, doble=.0, **k):
    """superficie paramétrica fn(u,v)->(x,y,z), u,v en 0..1; doble = grosor"""
    v = [fn(i / nu, j / nv) for i in range(nu + 1) for j in range(nv + 1)]; f = [(i * (nv + 1) + j, i * (nv + 1) + j + 1, (i + 1) * (nv + 1) + j + 1, (i + 1) * (nv + 1) + j) for i in range(nu) for j in range(nv)]
    o = mesh_obj(v, f)
    if hacia:
        bm = bmesh.new(); bm.from_mesh(o.data); bm.normal_update(); bmesh.ops.reverse_faces(bm, faces=[q for q in bm.faces if q.normal.dot(Vector(hacia(*q.calc_center_median()))) < 0]); bm.to_mesh(o.data); bm.free()
    if doble: apply(o, 'SOLIDIFY', thickness=doble, offset=0); fix(o)
    return Part(o, c, **k)
def linea(P, r, c, seg=6, n=5, **k): return limb([(*p, r) for p in bez(P, n)], c, seg, **k)
def esp(x, p): return math.copysign(abs(x) ** p, x)

# ---------------------------------------------------------------- león de bronce del MGM (foto de 2004): 13.7 m
def leon():
    au = 0xc9a25a; B = [limb([(0, .95, -2.5, .55), (0, 1.1, -2.1, .82), (0, 1.35, -1.2, .88), (0, 1.7, -.3, .92), (0, 1.85, .25, .86)], W, 22, flat=(.92, 1.04)), limb([(0, 1.5, .5, .72), (0, 2.1, .5, .78), (0, 2.8, .35, .66), (0, 3.2, .25, .5)], W, 18)]
    for s in S2: B += [sph(s * .72, .82, -1.95, .86, W, (.62, 1.02, 1.12), 18), limb([(s * .95, .5, -2.3, .34), (s * 1.12, .26, -1.6, .25), (s * 1.12, .2, -.9, .22), (s * 1.1, .17, -.55, .25)], W, 12), limb([(s * .62, 2.0, .28, .46), (s * .7, 1.45, .42, .4), (s * .66, .95, .52, .29), (s * .62, .55, .56, .26), (s * .62, .25, .62, .28)], W, 14), sph(s * .62, .22, .84, .34, W, (1, .74, 1.2), 14)] + [limb([(s * .62 + d, .28, .95, .13), (s * .62 + d * 1.1, .15, 1.24, .12)], W, 8) for d in (-.24, -.08, .08, .24)] + [limb([(s * .8, 1.75, .38, .16), (s * .86, 1.3, .5, .1), (s * .76, 1.0, .6, .05)], W, 8)]
    B += [limb([(-.3, .55, -2.85, .13), (-1.0, .22, -2.7, .11), (-1.45, .14, -1.7, .1), (-1.5, .16, -.9, .17), (-1.5, .16, -.6, .06)], W, 8)]
    L = [fuse(B, .05, au, 3, .42, lit=.35, angle=60)]
    # cabeza levantada, mirando al sur; hocico cuadrado, ceño y boca entreabierta
    H = [sph(0, 0, 0, .43, W, (.96, 1.02, 1.0), 18), limb([(0, .16, .34, .15), (0, .06, .58, .14), (0, -.02, .72, .15)], W, 12, flat=(1.25, 1)), sph(0, -.13, .58, .19, W, (1.15, .8, .95), 14), limb([(0, -.34, .22, .2), (0, -.36, .5, .15), (0, -.33, .62, .1)], W, 12, flat=(1.3, .8)), limb([(-.15, .0, .76, .05), (0, -.03, .82, .06), (.15, .0, .76, .05)], W, 8)]
    for s in S2: H += [sph(s * .13, -.12, .7, .125, W, (1, .85, .8), 12), limb([(s * .06, .2, .47, .07), (s * .24, .26, .4, .075), (s * .36, .16, .24, .05)], W, 8), sph(s * .28, -.05, .3, .2, W, (.8, 1, 1), 12), limb([(s * .3, .3, -.02, .12), (s * .4, .42, -.06, .06)], W, 8)]
    h = [fuse(H, .026, au, 2, .5, lit=.35, angle=50), sph(0, -.24, .56, .13, 0x4a3014, (1.15, .45, 1), 12)] + [sph(s * .19, .13, .42, .062, 0x5a3c18, (1.2, .7, .6), 10) for s in S2]
    # melena: placas facetadas en capas, como llamas
    LV_ = np.random.default_rng(3); mel = []; e = 1.5
    for q in h:
        q.o.data.transform(Matrix.Scale(e, 4))
    C = lambda t: Vector((0, .5 - 2.0 * t, -.2 + .1 * t)); R = lambda t: .6 + .5 * t - .14 * t * t
    for k, (t, m) in enumerate(((-.12, 12), (.03, 13), (.2, 14), (.38, 14), (.56, 13))):
        for i in range(m):
            a = i / m * 2 * PI + k * .23; fr = abs((a + PI) % (2 * PI) - PI); lim = (1.5, 1.2, .8, .3, 0)[k]
            if fr < lim: continue
            d = lambda q: Vector((math.sin(a + q), 0, math.cos(a + q) * .98)); g = LV_.uniform(.85, 1.15); w = .2 + .03 * k; p = [C(t) + d(0) * R(t) * .84, C(t + .1) + d(.05) * R(t + .1) * 1.0, C(t + .24 * g) + d(.1) * R(t + .24) * 1.03, C(t + .37 * g) + d(.14) * R(t + .37) * .98]
            mel.append(limb([(*p[0], w * .7), (*p[1], w), (*p[2], w * .82), (*p[3], .03)], [au, 0xba9450, 0xd6b26a][(i + k) % 3], 6, flat=(1, .42), lit=.35, angle=25))
    for r0, m, z0, col in ((.52, 13, .2, 0xd6b26a), (.6, 15, -.05, au)):
        for i in range(m):
            a = -2.0 + 4.0 * i / (m - 1); x, y = math.sin(a), math.cos(a); mel.append(limb([(x * r0 * .8, y * r0 * .88 + .05, z0 + .1, .1), (x * r0 * 1.18, y * r0 * 1.2 + .05, z0 - .06, .17), (x * r0 * 1.42, y * r0 * 1.36 - .02, z0 - .34, .14), (x * r0 * 1.46, y * r0 * 1.3 - .1, z0 - .6, .02)], col, 6, flat=(1, .42), lit=.35, angle=25))
    L += gira(h + mel, .1, (0, 3.1, .5), -.12); model('leon', L, ligero=.14)

# ---------------------------------------------------------------- esfinge del Luxor
def recorte(pol, y):
    X = []
    for (x0, y0), (x1, y1) in zip(pol, pol[1:] + pol[:1]):
        if (y0 <= y < y1) or (y1 <= y < y0): X.append(x0 + (x1 - x0) * (y - y0) / (y1 - y0))
    return (min(X), max(X)) if len(X) > 1 else None
# ---------------------------------------------------------------- Victoria alada del Caesars (3.6 m)
def victoria():
    m = 0xf4f1ea; B = [lathe([(0, 0), (.5, 0), (.52, .06), (.44, .7), (.36, 1.3), (.33, 1.75), (.27, 2.0), (.31, 2.3), (.3, 2.5), (.16, 2.68), (0, 2.7)], 0, 0, 0, W, 40, sc=(1, 1, .82), wave=(11, .085)), limb([(.12, 1.7, .22, .2), (.16, 1.0, .36, .17), (.12, .4, .34, .14), (.1, .05, .4, .12)], W, 10), sph(.12, 2.3, .2, .14, W), sph(-.12, 2.3, .2, .14, W), limb([(0, 2.5, 0, .13), (0, 2.8, .02, .115), (0, 2.84, .02, .1)], W, 12)]
    for i in range(9): a = -.9 + i * .22; B.append(limb([(math.sin(a) * .3, 1.95, math.cos(a) * .22, .05), (math.sin(a) * .42 - .05, 1.2, math.cos(a) * .34 - .02, .06), (math.sin(a) * .52 - .2, .3, math.cos(a) * .42 - .1, .07), (math.sin(a) * .6 - .3, .02, math.cos(a) * .4 - .2, .04)], W, 6))
    B += [limb([(-.3, 1.5, -.1, .16), (-.5, .9, -.35, .15), (-.62, .3, -.6, .1), (-.75, .1, -.75, .03)], W, 8, flat=(1, .5)), limb([(.2, 1.4, -.2, .16), (.3, .8, -.45, .14), (.35, .2, -.75, .06)], W, 8, flat=(1, .5))]; L = [fuse(B, .035, m, 1, .5, lit=.5, angle=70)]
    for s in S2:
        L.append(limb([(s * .14, 2.45, -.14, .13), (s * .42, 2.75, -.38, .15), (s * .85, 3.2, -.62, .12), (s * 1.2, 3.5, -.82, .05)], m, 10, flat=(1, .7), lit=.5))
        for k, (n, ln, w) in enumerate(((11, 1.25, .085), (10, .8, .08), (9, .45, .07))):
            for i in range(n): t = i / (n - 1); p = Vector((s * (.18 + 1.05 * t), 2.42 + 1.05 * t, -.18 - .64 * t)); d = Vector((s * (.18 + .55 * t), -1 + .55 * t, -.42)).normalized() * ln * (.7 + .5 * t); q = Vector((0, 0, .035 * k)); L.append(limb([(*(p + q), w * .6), (*(p + q + d * .5), w), (*(p + q + d * .9), w * .8), (*(p + q + d), .01)], m, 6, flat=(1, .3), lit=.5))
    L += [box(0, -.34, 0, 1.25, .34, 1.1, m, .04, lit=.5), box(0, -1.1, 0, 1.0, .78, .9, 0x3a3634, .03), box(0, -1.24, 0, 1.3, .16, 1.15, m, .03, lit=.5)]; model('victoria', L)

# ---------------------------------------------------------------- flor de paneles del Flamingo: 21 m de ancho
def loto():
    ro, na, ma, bl = 0xe0408a, 0xf0843a, 0xb4246a, 0xf4eef2; L = []
    fr = lambda *p: (0, .25, 1)
    def petalo(a, x0, largo, ancho, tiende, c1, c2, z=0, neon=0xffd8f0, tab=14, y0=.2, curva=.0, cu=.5):
        """pétalo que mira a la calle: nace en x0, crece con inclinación a (0 = vertical) y se tiende hacia el frente"""
        ux, uy = math.sin(a), math.cos(a)
        def P(u, v):
            t = v; q = (u - .5) * 2; w = ancho * math.sin(PI * min(1, .1 + .9 * t) ** .85) if t < .999 else 0; b = curva * t * t; d = a + b * .5; dx, dy = math.sin(d), math.cos(d); return (x0 + dx * largo * t + dy * q * w, y0 + dy * largo * t - dx * q * w, z + tiende * t * t - cu * w * (1 - q * q))
        for j in range(tab):
            v0, v1 = j / tab, (j + .84) / tab; L.append(malla(lambda u, v: P(.05 + u * .9, v0 + (v1 - v0) * v), 6, 1, c1 if j % 2 else c2, fr, lit=.8, angle=50))
        L.append(malla(lambda u, v: tuple(Vector(P(u, v)) + Vector((0, 0, -.14))), 6, 12, 0x6a1a44, fr, lit=.3))
        for u in (0., 1.): L.append(limb([(*P(u, v / 12), .13) for v in range(13)], bl, 5, lit=.85)); L.append(limb([(*(Vector(P(.07 + u * .86, v / 12)) + Vector((0, 0, .1))), .05) for v in range(12)], neon, 5, glow=True))
    H = 10.5; n = 8; R = lambda t: 5.4 * math.sin(PI * (t * .84 + .1)) ** .72 * (1 - .1 * t)
    for g in range(n):
        a0 = PI * (g / n) - PI / 2; a1 = a0 + PI / n
        for j in range(18): t0, t1 = j / 18, (j + .86) / 18; L.append(malla(lambda u, v: (math.sin(a0 + (a1 - a0) * (.05 + u * .9)) * R(t0 + (t1 - t0) * v), .3 + H * (t0 + (t1 - t0) * v), math.cos(a0 + (a1 - a0) * (.05 + u * .9)) * R(t0 + (t1 - t0) * v) * .74), 5, 1, (ro if j % 2 else 0xd63886) if g % 2 else (na if j % 2 else 0xe4742c), lambda x, y, z: (x, 0, z), lit=.9, angle=50))
    L.append(malla(lambda u, v: (math.sin((u - .5) * PI) * R(v) * .97, .3 + H * v, math.cos((u - .5) * PI) * R(v) * .715), 24, 14, 0x8a2050, lambda x, y, z: (x, 0, z), lit=.3))
    for g in range(n + 1): a = PI * (g / n) - PI / 2; q = [(math.sin(a) * R(v / 16) * 1.02, .3 + H * v / 16, math.cos(a) * R(v / 16) * .755) for v in range(17)]; L += [limb([(*p, .1 + .13 * math.sin(i / 16 * PI)) for i, p in enumerate(q)], bl, 6, flat=(1.4, .8), lit=.85), limb([(p[0] * 1.02, p[1], p[2] * 1.03 + .1, .05) for p in q], 0xfff0f8, 5, glow=True)]
    L.append(limb([(0, 10.4, .3, .6), (0, 11.2, .3, .4), (0, 12.6, .3, .03)], na, 8, lit=.95))
    for s in S2:
        for a, x0, h, w in ((.28, 2.6, 11.4, .6), (.5, 3.4, 11.2, .7), (.74, 4.2, 10.6, .78), (.98, 4.8, 9.6, .8), (1.2, 5.2, 8.4, .8)): petalo(s * a, s * x0, h, w, -1.2, 0xffffff, 0xeee2ea, -2.2, 0xffffff, 10, .3, -s * .35)   # hojas blancas de atrás
        petalo(s * .62, s * 4.6, 9.6, 2.0, -.4, ma, 0xc83078, -.6, 0xff70b8, 15, .2, s * .15); petalo(s * .98, s * 5.0, 9.0, 1.9, .2, ro, ma, .2, 0xff70b8, 15, .1, s * .2); petalo(s * 1.3, s * 5.2, 8.2, 1.6, .8, 0xf4a0c0, ro, .9, 0xffb070, 14, .3, s * .12)
        petalo(s * .42, s * 3.3, 6.2, 1.7, 1.0, ma, 0xc83078, 2.6, 0xff70b8, 12, 0, s * .5); petalo(s * .8, s * 4.6, 5.6, 1.5, 1.2, ro, ma, 2.2, 0xffb070, 12, 0, s * .4)
    model('loto', L, ao=.7)

# ---------------------------------------------------------------- payaso del Circus Circus: 37.5 m, cara hacia +z
def payaso():
    U = .0865
    def P(x, y): return ((x - 695) * U, (457 - y) * U)
    ro, am, bl, az, re = 0xf07aa8, 0xffd23a, 0xfaf6f0, 0x3a78d8, 0xd8203a; L = []
    def tubo(pts, c, r=.09, z=1.0, n=5, cer=False): q = pts + ([pts[0]] if cer else []); L.append(limb([(*P(p.x, p.y), z, r) for p in bez([(*a, 0) for a in q], n)], c, 5, glow=True))
    def placa(pts, z, gr, c, bev=.18, n=5, suave=True, **k):
        q = [(p.x, p.y) for p in bez([(*a, 0) for a in pts + [pts[0]]], n)][:-1] if suave else pts; L.append(prism([P(*p) for p in q], gr, c, z=z, rot=(0, PI / 2, 0), bev=bev, **{'lit': .55, **k}))
    def remolino(x, y, r, c, z, g=1, w=.13, v=1.4, a0=0.): L.append(limb([(*P(x + math.cos(a0 + g * i / 16 * v * 2 * PI) * r * (1 - i / 16 * .85), y + math.sin(a0 + g * i / 16 * v * 2 * PI) * r * (1 - i / 16 * .85)), z, w) for i in range(17)], c, 5, glow=True))
    # caja de pantalla y letrero
    x0, y0 = P(608, 388); x1, y1 = P(782, 238); L += [box((x0 + x1) / 2, y0, 0, x1 - x0 + 1.6, y1 - y0 + .4, 1.7, 0xe85a92, .15, lit=.5), box((x0 + x1) / 2, y0 + .3, .5, x1 - x0, y1 - y0 - .2, 1.0, 0x0c0a10, .1)]
    for s, x in ((-1, x0 - .45), (1, x1 + .45)):
        for i in range(26): L.append(box(x, y0 + .3 + i * (y1 - y0) / 26, .9, .62, .2, .12, 0xff8ac0 if i % 2 else 0xffe8f4, 0, glow=True))
    a, b = P(612, 236); c, d = P(782, 140); L += [box((a + c) / 2, b, .1, c - a + 1.0, d - b, 2.0, 0xc81c3c, .3, lit=.6)]
    for i, t in enumerate(('CIRCUS CIRCUS', 'HOTEL·CASINO')):
        for ext, z, col, g in ((.12, 1.18, 0x3a0c14, False), (.06, 1.3, 0xfffaf0, True)):
            o = texto(t, 'Rye-Regular.ttf', 1, ext, 0, 2); q = np.empty(len(o.data.vertices) * 3, 'f'); o.data.vertices.foreach_get('co', q); q = q.reshape(-1, 3); m0, m1 = q[:, 0].min(), q[:, 0].max(); h0, h1 = q[:, 1].min(), q[:, 1].max(); wd = c - a - .3; e = 1 if not g else .985
            for v in o.data.vertices: v.co = ((a + c) / 2 + ((v.co.x - m0) / (m1 - m0) - .5) * wd * e, b + .5 + (1 - i) * (d - b) * .47 + ((v.co.y - h0) / (h1 - h0)) * (d - b) * .4, z + v.co.z)
            L.append(Part(fix(o), col, .9 if g else .1, glow=g, angle=30))
    # hombros y mangas rosas con remolinos
    placa([(622, 146), (610, 128), (628, 106), (655, 108), (695, 128), (735, 108), (768, 116), (786, 140), (782, 150), (695, 152)], -.1, 1.8, ro, .3)
    placa([(625, 140), (604, 150), (600, 168), (590, 180), (598, 200), (615, 206), (628, 190)], .1, 1.5, 0xf4a04a, .3); placa([(772, 128), (792, 150), (800, 176), (796, 200), (782, 204), (776, 180), (770, 150)], .1, 1.5, 0xf4a04a, .3)
    for x, y, r, g in ((612, 164, 10, 1), (606, 188, 9, -1), (790, 168, 9, -1), (788, 190, 8, 1), (640, 124, 8, 1), (752, 126, 8, -1), (662, 132, 7, -1), (730, 134, 7, 1)): remolino(x, y, r, am if y > 140 else 0xffb0d8, 1.05, g)
    # cuello de holanes azul y blanco
    for i in range(15):
        a = (i - 7) / 7; x = 695 + a * 58; y = 128 - 14 * abs(a) ** 1.7 + 6 * math.cos(a * 2); X, Y = P(x, y); L.append(sph(X, Y, .75, 1.2, 0x2a62c8 if i % 2 else 0xe8f0ff, (.72, 1.35, .75), 14, lit=.6)); remolino(x, y, 8.5, 0xffffff if i % 2 else 0x5aa0ff, 1.7, 1 if i % 2 else -1, .1, 1.2, i)
    # cabeza: cara blanca, mejillas, nariz, boca, pelo rojo y sombrero de cono
    X, Y = P(688, 96); L += [sph(X, Y, 1.0, 3.05, 0xfdeee6, (.92, 1.08, .55), 32, lit=.75), sph(X, Y - .2, 2.75, .82, 0xff2a3a, (1.05, .95, .8), 18, lit=1.1), sph(X, Y - 1.5, 2.1, 1.7, 0xffffff, (1.15, .62, .45), 22, lit=.85), sph(X, Y - 1.62, 2.62, 1.0, 0xc81428, (1.05, .5, .3), 18, lit=.8), limb([(X - 1.75, Y - .95, 2.0, .1), (X - 1.1, Y - 1.5, 2.72, .15), (X, Y - 1.72, 2.92, .17), (X + 1.1, Y - 1.5, 2.72, .15), (X + 1.75, Y - .95, 2.0, .1)], 0xff3048, 8, glow=True)]
    for s in S2:
        L += [sph(X + s * .95, Y + .95, 2.1, .72, 0xffffff, (.78, 1.25, .5), 16, lit=.95), sph(X + s * .85, Y + .8, 2.5, .36, 0x1a4aa8, (.85, 1.15, .5), 12, lit=.6), sph(X + s * .84, Y + .78, 2.68, .18, 0x0a0a12, (.9, 1.1, .5), 10), limb([(X + s * .5, Y + 2.0, 2.2, .07), (X + s * 1.0, Y + 2.3, 2.1, .1), (X + s * 1.5, Y + 1.95, 1.9, .05)], 0x20304a, 6), sph(X + s * 1.75, Y - .55, 1.9, .6, 0xff8aa0, (1, .9, .4), 14, lit=.8)]
        for i, (dx, dy, r) in enumerate(((2.9, .9, 1.35), (3.35, -.35, 1.3), (2.75, -1.5, 1.1), (2.5, 2.0, 1.0), (4.1, .5, .95))): L.append(sph(X + s * dx, Y + dy, .5 + .1 * i, r, 0xd0202a, (1, 1, .7), 16, lit=.7)); q = 13 + i; px, py = 688 + s * dx / U, 96 - dy / U; remolino(px, py, r / U * .75, 0xff6a50, 1.55 + .1 * i, s, .09, 1.3, i)
    hx, hy = P(676, 66); tx, ty = P(664, 18); A = Vector((hx, hy, .9)); T = Vector((tx, ty, .9))
    for i in range(9): t0, t1 = i / 9, (i + 1) / 9; p, q = A.lerp(T, t0), A.lerp(T, t1); L.append(limb([(*p, 1.75 * (1 - t0) + .12), (*q, 1.75 * (1 - t1) + .12)], am if i % 2 else 0xd8407a, 22, lit=.85)); L.append(limb([(q.x + math.cos(a) * (1.75 * (1 - t1) + .16), q.y + math.cos(a) * -.35 * (1 - t1), q.z + math.sin(a) * (1.75 * (1 - t1) + .16), .06) for a in [j / 18 * PI for j in range(19)]], 0xfff0a0, 5, glow=True))
    L.append(sph(tx, ty + .1, .9, .55, 0xff70a8, seg=14, lit=1.0))
    # manos enguantadas: una señala a la entrada, la otra lleva la paleta
    px, py = P(582, 178); L += [sph(px, py, .7, 1.5, bl, (1.1, .95, .55), 18, lit=.8), limb([(px - .9, py + .45, .9, .5), (px - 2.4, py + .4, .9, .42), (px - 3.6, py + .25, .9, .36)], bl, 12, lit=.8), limb([(px - .2, py + 1.0, 1.0, .5), (px + .2, py + 1.9, 1.0, .44), (px - .1, py + 2.4, 1.0, .34)], bl, 12, lit=.8)] + [limb([(px - .8, py - .1 - i * .5, 1.1, .4), (px - 1.75, py - .15 - i * .5, 1.15, .4), (px - 1.3, py - .25 - i * .5, 1.55, .34)], bl, 10, lit=.8) for i in range(3)]; L += [limb([(px - 3.7, py + .75, 1.3, .06), (px - 2.4, py + .95, 1.4, .06), (px - .9, py + 1.05, 1.4, .06)], 0x60d8ff, 5, glow=True), cyl(px + 1.4, py - 1.2, .6, 1.15, 1.15, .7, az, 18, .1, (0, 0, PI / 2), lit=.6)]
    gx, gy = P(772, 140); lx, ly = P(738, 62); L += [limb([(gx, gy - 1.4, 1.2, .2), (lx, ly, 1.0, .2)], 0xfff4e0, 8, lit=.8), sph(gx, gy, .9, 1.35, bl, (.95, 1.05, .6), 18, lit=.8)] + [limb([(gx - 1.0, gy + .75 - i * .55, 1.5, .34), (gx, gy + .85 - i * .55, 1.95, .38), (gx + 1.0, gy + .7 - i * .55, 1.5, .34)], bl, 10, lit=.8) for i in range(4)]
    L += [cyl(lx, ly, .74, 2.5, 2.5, .62, 0xff5a7a, 40, .12, (PI / 2, 0, 0), lit=.6)]
    for i in range(8):
        for k in range(2): L.append(limb([(lx + math.cos(i / 8 * 2 * PI + t * 1.3 + k * .32) * 2.3 * t, ly + math.sin(i / 8 * 2 * PI + t * 1.3 + k * .32) * 2.3 * t, 1.42, .05 + .12 * t) for t in [.12 + j / 7 * .88 for j in range(8)]], 0xffffff if k else 0xff3a5a, 5, glow=True))
    L.append(limb([(lx + math.cos(a) * 2.5, ly + math.sin(a) * 2.5, 1.1, .11) for a in [i / 36 * 2 * PI for i in range(37)]], 0xfff0a0, 5, glow=True))
    # holanes del pantalón y zapatones
    for i in range(9):
        x = 612 + i * 21; X, Y = P(x, 402 + 6 * (i % 2)); L.append(sph(X, Y, .3, 1.45, 0xf4a04a if i % 2 else ro, (.8, 1.05, .6), 14, lit=.6)); remolino(x, 402 + 6 * (i % 2), 11, am if i % 2 else 0xff9ad0, 1.25, 1 if i % 2 else -1, .12, 1.4, i)
    for s, x in ((-1, 640), (1, 748)):
        X, Y = P(x, 457); L += [box(X, 0, 0, 2.6, 5.0, 1.7, ro, .3, lit=.5)]; D = -s if False else s; q = 1 if s > 0 else 1
        L += [fuse([limb([(X - s * -.4, 1.5, .3, 1.35), (X + s * 2.0, 1.4, .35, 1.3), (X + s * 4.0, 1.75, .4, 1.6), (X + s * 5.2, 1.7, .4, 1.3)], W, 18, flat=(1, .75))], .16, am if s < 0 else am, 3, .5, lit=.75), limb([(X + s * -.6, .35, .4, .4), (X + s * 3, .3, .45, .42), (X + s * 5.8, .5, .45, .45), (X + s * 6.5, 1.1, .45, .3)], re, 10, flat=(1, 2.6), lit=.6), sph(X + s * 5.1, 2.05, .6, 1.25, re, (.95, .85, .85), 16, lit=.7)]
        L += [limb([(X + s * (.6 + i * .8), 2.75, -.5, .13), (X + s * (.9 + i * .8), 2.95, .7, .13), (X + s * (.6 + i * .8), 2.0, 1.5, .1)], 0xffffff, 6, glow=True) for i in range(3)] + [limb([(X - s * .8, .2, 1.45, .08), (X + s * 3, .15, 1.6, .08), (X + s * 6.4, .5, 1.5, .08), (X + s * 6.7, 1.4, 1.2, .08), (X + s * 5.6, 3.2, 1.0, .08), (X + s * 3.8, 3.3, 1.2, .08)], 0xfff0a0, 5, glow=True)]
    tubo([(610, 238), (600, 206), (586, 182), (602, 150), (612, 126), (634, 104)], 0xff9ad0, z=1.05); tubo([(784, 238), (800, 200), (802, 172), (790, 146), (770, 114)], 0xff9ad0, z=1.05)
    model('payaso', L, ao=.75, ligero=.3)

# ---------------------------------------------------------------- rocas y plantas
def roca(name, sx, sy, sz, sd, capas=.5):
    """peñasco de concreto labrado: estratos horizontales, grietas verticales; base en y=0"""
    bm = bmesh.new(); bmesh.ops.create_icosphere(bm, subdivisions=5, radius=1); m = bpy.data.meshes.new('r'); bm.to_mesh(m); bm.free(); o = bpy.data.objects.new('r', m); scene.collection.objects.link(o); s = Vector((sd * 7.3, sd * 3.1, sd * 5.7))
    for v in m.vertices:
        p = v.co.copy(); q = Vector((esp(p.x, .62), esp(p.y, .5), esp(p.z, .62))); w = Vector((q.x * sx / 2, (q.y + 1) * sy / 2, q.z * sz / 2)); d = Vector((p.x, 0, p.z)); n1 = NZ.fractal(w * .16 + s, 1.0, 2.0, 4); gr = abs(NZ.noise(Vector((w.x * .45, w.y * .07, w.z * .45)) + s)); es = ((w.y / capas / 1.7 + n1 * 1.2) % 1); k = 1 + .28 * n1 - .22 * max(0, .16 - gr) / .16 + .09 * (es ** 3) + .05 * NZ.noise(w * .9 + s) - .16 * (q.y * .5 + .5)
        v.co = Vector((w.x * k, max(-.4, w.y * (1 + .16 * NZ.noise(Vector((w.x * .2, 0, w.z * .2)) + s))), w.z * k))
    apply(o, 'DECIMATE', ratio=.13)
    def col(x, y, z): g = NZ.noise(Vector((x * .3, y * .9, z * .3)) + s); return 0xe8cfb0 if g > .15 else 0xcdae8c if g > -.2 else 0xb4957a
    model(name, [Part(o, col, .12, angle=24)], ao=1.0)
def hojas(L, C, n, tam, cols, rn, lit=.2, sz=(1, 1, 1)):
    v, f = [], []
    for i in range(n):
        c, r = C[int(rn.integers(len(C)))]; d = Vector(rn.normal(size=3)).normalized()
        if d.y < -.45: d.y *= -1
        p = Vector(c) + Vector((d.x * r * sz[0], d.y * r * sz[1], d.z * r * sz[2])) * float(rn.uniform(.86, 1.12)); t = d.cross(Vector(rn.normal(size=3))).normalized(); b = (d * .5 + d.cross(t)).normalized(); q = tam * float(rn.uniform(.6, 1.3)); j = len(v); v += [p - t * q * .45, p + b * q, p + t * q * .45, p - b * q * .35]; f.append((j, j + 1, j + 2, j + 3))
    o = mesh_obj(v, f); cc = lambda x, y, z: cols[int(abs(NZ.noise(Vector((x * 1.3, y * 1.3, z * 1.3)))) * 9) % len(cols)]; L.append(Part(o, cc, lit, angle=10))
def plantas():
    rn = np.random.default_rng(8)
    # palma datilera: tronco grueso con rombos, copa llena y racimos naranja
    tr = lambda a, y: .36 + .012 * math.cos(y * 5.2) + (.1 if y < .4 else 0) + (.09 * max(0, y - 6.6))
    L = [malla(lambda u, w: (lambda a, y: (math.cos(a) * tr(a, y) * (1 + .09 * math.sin(a * 5 + y * 5) * math.sin(a * 5 - y * 5)), y, math.sin(a) * tr(a, y) * (1 + .09 * math.sin(a * 5 + y * 5) * math.sin(a * 5 - y * 5))))(u * 2 * PI, w * 7.6), 10, 22, lambda x, y, z: 0xa08a6a if math.sin(math.atan2(z, x) * 5 + y * 5) * math.sin(math.atan2(z, x) * 5 - y * 5) > 0 else 0x76624a, lit=.2), sph(0, 7.7, 0, .62, 0x9a7a4a, (1, .9, 1), 9, lit=.2)]
    v, f = [], []; N = 48
    for k in range(N):
        a = k * 2.39996; q = k / N; up = 1.5 - 2.15 * q; R = 2.6 + 1.5 * math.sin(q * PI * .8 + .4); m = 13; d = Vector((math.cos(a), 0, math.sin(a))); sd = Vector((-math.sin(a), 0, math.cos(a))); P_ = [Vector((0, 7.75, 0)) + d * (R * math.sin(t * 1.45) / .99 * (1 - .12 * t)) + Vector((0, up * t * 2.0 + .5 * t - t * t * (1.9 + .6 * up), 0)) for t in [i / m for i in range(m + 1)]]
        for i in range(m):
            t = (i + .5) / m; wl = .8 * math.sin(min(1, t * .9 + .2) * PI) + .1; mid = (P_[i] + P_[i + 1]) / 2
            for s in S2: b = len(v); v += [P_[i], P_[i + 1], mid + d * .42 + sd * s * wl + Vector((0, .16 * wl * (1 if up > .2 else -.6), 0))]; f.append((b, b + 1, b + 2) if s > 0 else (b + 1, b, b + 2))
    L.append(Part(mesh_obj(v, f), lambda x, y, z: 0xd3e78a if y < 7.2 and math.hypot(x, z) > 1.2 else 0x91d06a if y > 8.6 else 0x73b359, .3, angle=20))
    for k in range(4): a = k * 1.7; L.append(limb([(math.cos(a) * .4, 7.5, math.sin(a) * .4, .05), (math.cos(a) * .95, 7.3, math.sin(a) * .95, .12), (math.cos(a) * 1.15, 6.7, math.sin(a) * 1.15, .17), (math.cos(a) * 1.15, 6.2, math.sin(a) * 1.15, .04)], 0xc88a3c, 6, lit=.25))
    model('datilera', L, ao=.8)
    # árbol frondoso, pino y arbustos con hojas de verdad
    C = [((0, 5.2, 0), 1.7), ((1.3, 4.4, .3), 1.35), ((-1.2, 4.5, -.4), 1.4), ((.2, 4.1, 1.3), 1.25), ((-.2, 4.3, -1.4), 1.3)]; L = [limb([(0, 0, 0, .2), (.06, 1.6, 0, .15), (.1, 2.8, .05, .13), (0, 4.4, 0, .06)], 0x6a5440, 7)] + [limb([(.06, 2.2, 0, .09), (c[0] * .6, 3.4, c[2] * .6, .06), (*c, .02)], 0x6a5440, 5) for c, r in C[1:]] + [sph(*c, r * .86, 0x3c6433, seg=8, lit=.05) for c, r in C]; hojas(L, C, 950, .42, (0x76b853, 0x5fa147, 0x8dd05f, 0xa4e770), rn, .18); model('arbol', L, ao=.75)
    L = [limb([(0, 0, 0, .2), (0, 8.4, 0, .04)], 0x5e4a38, 7)]; C = []
    for i in range(7): y = 1.8 + i * 1.02; r = 2.15 * (1 - i / 8.2); C += [((math.cos(a) * r * .62, y, math.sin(a) * r * .62), r * .52) for a in [j / 5 * 2 * PI + i for j in range(5)]]; L.append(lathe([(0, 0), (r * .8, -.1), (r * .45, .7), (0, 1.3)], 0, y, 0, 0x305336, 9))
    hojas(L, C, 900, .46, (0x51874a, 0x447642, 0x63a156), rn, .12, (1, .6, 1)); model('pino', L, ao=.75)
    C = [((0, .5, 0), .62), ((.6, .4, .15), .48), ((-.6, .42, -.1), .5), ((.1, .38, .5), .42)]; L = [sph(*c, r * .88, 0x396433, seg=7, lit=.05) for c, r in C]; hojas(L, C, 260, .22, (0x76b853, 0x5fa147, 0x91d764), rn, .18); model('arbusto', L, ao=.7)
    L = [sph(*c, r * .88, 0x447339, seg=7, lit=.05) for c, r in C]; hojas(L, C, 150, .2, (0x76b853, 0x5fa147), rn, .18); hojas(L, C, 210, .15, (0xe0407a, 0xd0307a, 0xf4e0ec, 0xe85a3a), rn, .4); model('flores', L, ao=.6)
def iconos():
    leon(); esfinge(); victoria(); loto(); payaso(); plantas()
    for i, d in enumerate(((11, 9, 7), (8, 14, 7), (14, 6, 9))): roca('roca%d' % (i + 1), *d, i + 2)
