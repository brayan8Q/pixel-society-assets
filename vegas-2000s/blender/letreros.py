# Letreros esculpidos a partir de fotografías. Se ejecuta dentro de modelos.py (usa sus funciones).
# u: metros por pixel de la foto de referencia; (745,1500) es el centro, a la altura del remate de las pantallas.
u = .0133
def M2(px, py): return ((px - 745) * u, (1500 - py) * u)
def texto(body, font, size=1., ext=.1, bev=.0, res=3):
    c = bpy.data.curves.new('t', 'FONT'); c.body = body; c.font = bpy.data.fonts.load(os.path.join(HERE, 'fuentes', font), check_existing=True); c.size = size; c.extrude = ext; c.bevel_depth = bev; c.bevel_resolution = 1; c.resolution_u = res; c.align_x = 'LEFT'
    o = bpy.data.objects.new('t', c); scene.collection.objects.link(o); dg = bpy.context.evaluated_depsgraph_get(); m = bpy.data.meshes.new_from_object(o.evaluated_get(dg)); bpy.data.objects.remove(o); q = bpy.data.objects.new('txt', m); scene.collection.objects.link(q); m.materials.clear(); return q
def gira(parts, ry, t=(0, 0, 0), rx=0., rz=0.):
    A = Matrix.Translation(t) @ Euler((rx, ry, rz), 'XYZ').to_matrix().to_4x4(); I = A.inverted()
    for p in parts:
        p.o.data.transform(A)
        if callable(p.c): p.c = (lambda f: lambda x, y, z: f(*(I @ Vector((x, y, z)))))(p.c)
    return parts
def bez(P, n=24):
    """curva suave que pasa por los puntos (Catmull-Rom), radio incluido"""
    Q = [Vector(p) for p in P]; Q = [Q[0] * 2 - Q[1]] + Q + [Q[-1] * 2 - Q[-2]]; out = []
    for i in range(1, len(Q) - 2):
        for j in range(n if i == len(Q) - 3 else n):
            t = j / n; a, b, c, d = Q[i - 1:i + 3]; out.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - 3 * c + d - a) * t ** 3))
    return out + [Q[-2]]
def cinta(P, c, w, z=0, depth=.55, n=8, lit=.45, doble=True):
    """moldura dorada: P = [(px,py,grosor 0..1)]; sección plana con dos filetes"""
    q = bez([(*M2(a, b), r) for a, b, r in P], n); L = [limb([(v.x, v.y, z, max(.02, v.z * w)) for v in q], c, 8, flat=(1, depth / w if w else 1), lit=lit)]
    if doble:
        for s in (-1, 1):
            e = []
            for i, v in enumerate(q):
                a, b = q[max(i - 1, 0)], q[min(i + 1, len(q) - 1)]; d = Vector((b.x - a.x, b.y - a.y)).normalized(); g = max(.0, v.z * w - .05); e.append((v.x - d.y * g * s, v.y + d.x * g * s, z + depth * .75, max(.02, .075 * min(1, v.z * 1.6))))
            L.append(limb(e, 0xf0d890, 6, lit=lit + .15))
    return L
def voluta(px, py, r, vueltas, a0, giro, w, z=0, c=0xc09a50, hoyo=True):
    P = []; n = int(14 * vueltas)
    for i in range(n + 1):
        t = i / n; a = a0 + giro * t * vueltas * 2 * PI; q = r * (1 - t * .84); P.append((px + math.cos(a) * q, py - math.sin(a) * q, 1 - t * .5))
    L = cinta(P, c, w, z, .5, 2); x, y = M2(px, py); L.append(sph(x, y, z + .25, r * u * .26, 0xf0d890, (1, 1, 1), 12, lit=.6))
    if hoyo: L.append(cyl(x, y, z - .3, r * u * .8, r * u * .8, .2, 0x4a3018, 20, 0, (PI / 2, 0, 0), lit=.15))
    return L
def hoja(P, w, z=0, c=0xb48c48, lit=.4):
    """hoja de acanto: ancha en medio, punta aguda, con nervadura"""
    q = bez([(*M2(a, b), 0) for a, b in P], 6); n = len(q); L = [limb([(v.x, v.y, z + math.sin(i / (n - 1) * PI) * .25, max(.015, w * math.sin(min(1, i / (n - 1) * .86 + .14) * PI))) for i, v in enumerate(q)], c, 8, flat=(1, .42), lit=lit)]
    L.append(limb([(v.x, v.y, z + math.sin(i / (n - 1) * PI) * .25 + w * .4 * math.sin(min(1, i / (n - 1) * .86 + .14) * PI), .035) for i, v in enumerate(q)], 0xf0d890, 5, lit=lit + .15)); return L

def calavera():
    """6.5 m de barbilla a coronilla; cara hacia +z"""
    H = lambda s, *p: [(s * x, y, z, r) for x, y, z, r in p]; B = [sph(0, 4.55, -.5, 1.95, W, (.93, .98, 1.1), 28), sph(0, 4.75, .72, 1.45, W, (1.02, .86, .8), 24), sph(0, 2.6, 1.1, .92, W, (.95, .95, .9), 20), limb([(0, 4.45, 1.62, .34), (0, 3.95, 1.86, .24), (0, 3.55, 2.06, .15)], W, 12), sph(0, .28, 1.6, .5, W, (1.15, .8, .8), 16), limb([(-.72, .86, 1.1, .3), (0, .9, 1.58, .32), (.72, .86, 1.1, .3)], W, 12)]
    for s in (-1, 1): B += [limb(H(s, (.2, 4.5, 1.66, .22), (.75, 4.62, 1.62, .22), (1.3, 4.42, 1.24, .2), (1.55, 3.9, .82, .16)), W, 12), limb(H(s, (.5, 2.72, 1.6, .3), (1.02, 2.92, 1.38, .32), (1.44, 3.12, .88, .25), (1.7, 3.36, .1, .16)), W, 12), limb(H(s, (1.6, 3.0, -.35, .26), (1.46, 1.95, -.1, .32), (1.2, 1.1, .34, .38), (.74, .5, 1.1, .38), (.32, .26, 1.55, .36)), W, 14), limb(H(s, (.95, 2.5, 1.2, .3), (.5, 2.2, 1.75, .28), (0, 2.18, 1.92, .26)), W, 12)]
    def hu(x, y, z):
        q = abs(x); e = ((q - .75) / .52) ** 2 + ((y - 3.74) / .57) ** 2 + ((z - 1.75) / 1.02) ** 2; n = ((q - .15) / .24) ** 2 + ((y - 3.0) / .47) ** 2 + ((z - 2.05) / .56) ** 2
        return 0x0e0806 if e < 1.06 or n < 1.08 else 0xf0e7d2 if y > 3.3 or z > 1.5 else 0xe2d6ba
    b = fuse(B, .075, hu, 13, .42, lit=.55, angle=85); T = []
    for s in (-1, 1): T += [sph(s * .75, 3.74, 1.75, .52, W, (1, 1.1, 1.96), 24), sph(s * .15, 3.0, 2.05, .24, W, (1, 1.96, 2.3), 16), sph(s * 1.42, 2.1, 1.1, .36, W, (.9, 1.3, 1), 12)]
    for q in T: cut(b, [q])
    L = [b, sph(0, 1.72, .72, .95, 0x0a0504, (1.05, .72, .82), 16)]
    for k, (y, h, R, zz, n) in enumerate(((2.0, .42, .94, 1.0, 12), (1.34, .38, .82, .96, 12))):
        for i in range(n):
            a = (i - (n - 1) / 2) * .2; q = 1 if 3 < i < n - 4 else .84; L.append(box(math.sin(a) * R, y - h / 2 * (1 if k == 0 else .9), zz + math.cos(a) * .96, .175, h * q, .2, 0xfbf5e4, .07, 2, (0, a, 0), lit=.75))
    # grietas del hueso
    L += [limb([(.55, 5.05, 1.98, .012), (.7, 4.9, 1.93, .022), (.62, 4.78, 1.98, .02), (.8, 4.62, 1.93, .012)], 0x6a5a48, 5), limb([(-1.0, 3.12, 1.78, .012), (-1.15, 2.98, 1.73, .02), (-1.1, 2.84, 1.68, .012)], 0x6a5a48, 5)]
    # paliacate morado con franjas azul marino y filo amarillo
    def tela(x, y, z):
        t = x * .95 + (y - 5) * .55 - z * .12; return 0xe8c860 if 1.0 < t < 1.1 or .28 < t < .35 else 0x28286a if .35 <= t <= 1.0 or t > 1.75 else 0x7c3a62 if math.sin(t * 9) > -.6 else 0x64284e
    p = sph(0, 4.62, -.5, 2.1, tela, (.935, .985, 1.09), 40, lit=.5); f = Part(p.o, tela); fr = sph(0, 4.8, .74, 1.57, tela, (1.02, .85, .8), 28); g = fuse([f, fr], .08, tela, 3, .6, lit=.5); cut(g, [gira([box(0, -6, 0, 9, 6, 9, W, 0)], 0, (0, 5.12, 0), .24, -.12)[0]]); L.append(g)
    ring = [];
    for i in range(41):
        a = i / 40 * 2 * PI; x = math.cos(a) * 1.9; z = -.38 + math.sin(a) * (2.32 if math.sin(a) > 0 else 2.1); ring.append((x, 5.12 - .12 * x - .245 * z, z, .13))
    L.append(limb(ring, 0x8a4470, 8, flat=(1, 1.3), lit=.55)); K1 = (1.98, 4.72, -.55); L.append(sph(*K1, .42, 0x3a2a70, (1, 1.1, 1), 12, lit=.45))
    for e in ([(2.7, 5.05, -.5), (3.5, 5.0, -.35), (4.1, 5.35, -.3)], [(2.7, 4.5, -.4), (3.3, 3.95, -.2), (3.95, 3.55, -.25)], [(2.3, 4.1, -.6), (2.5, 3.4, -.5), (2.45, 2.7, -.45)], [(2.6, 4.75, -.7), (3.4, 4.45, -.6), (4.3, 4.5, -.5)]):
        q = bez([(*K1, .25), (*e[0], .42), (*e[1], .5), (*e[2], .04)], 6); L.append(limb([(v.x, v.y, v.z + math.sin(i * .9) * .08, max(.03, w)) for i, (v, w) in enumerate([(Vector(c[:3]), LVr(i, len(q))) for i, c in enumerate(q)])], lambda x, y, z: 0x5a2e5a if math.sin(x * 3 + y * 2) > .3 else 0x1f1f54, 8, flat=(1, .24), lit=.35))
    return L
def LVr(i, n): t = i / (n - 1); return .2 + .34 * math.sin(min(1, t * 1.15) * PI * .62) if t < .8 else .5 * (1 - t) / .2 * .9 + .03

def sable(P, w, z, c):
    """hoja curva con canal; P va de la guarda a la punta"""
    q = bez([(*M2(a, b), 0) for a, b in P], 10); n = len(q); v, f = [], []
    for i, p in enumerate(q):
        t = i / (n - 1); a, b = q[max(i - 1, 0)], q[min(i + 1, n - 1)]; d = Vector((b.x - a.x, b.y - a.y)).normalized(); N = Vector((-d.y, d.x)); g = w * (.82 + .3 * t) * (1 if t < .82 else max(.02, 1 - ((t - .82) / .18) ** 1.4)); s = N * g
        for k, h in ((-.5, 0), (-.28, .1), (.05, .12), (.16, .05), (.36, .05), (.44, .1), (.5, 0)): v.append((p.x + s.x * k, p.y + s.y * k, z + h))
        for k, h in ((.44, -.1), (-.28, -.1)): v.append((p.x + s.x * k, p.y + s.y * k, z + h))
    m = 9
    for i in range(n - 1):
        for j in range(m): f.append((i * m + j, i * m + (j + 1) % m, (i + 1) * m + (j + 1) % m, (i + 1) * m + j))
    f += [tuple(range(m)), tuple((n - 1) * m + j for j in range(m))]; return Part(fix(mesh_obj(v, f)), c, .45, angle=28)

def letrero_ti():
    G0, G1, G2, BL = 0xc8a258, 0xecd08a, 0x94703a, 0xc0ccf4; L = []
    A1, A2 = math.asin(690 / 1214), math.asin(617 / 1051)
    def B(t, v):
        a, b = t * A1, t * A2; x0, y0 = 745 + 1214 * math.sin(a), 1479 - 1214 * math.cos(a); x1, y1 = 745 + 1051 * math.sin(b), 1596 - 1051 * math.cos(b); return M2(x0 + (x1 - x0) * v, y0 + (y1 - y0) * v)
    def arco(v0, v1, z0, z1, c, n=44, t0=-1, t1=1, **k):
        V, F2 = [], []
        for i in range(n + 1):
            t = t0 + (t1 - t0) * i / n
            for v, z in ((v0, z0), (v0, z1), (v1, z1), (v1, z0)): V.append((*B(t, v), z))
        for i in range(n):
            for j in range(4): F2.append((i * 4 + j, i * 4 + (j + 1) % 4, i * 4 + 4 + (j + 1) % 4, i * 4 + 4 + j))
        F2 += [(0, 1, 2, 3), tuple(n * 4 + j for j in range(4))]; return Part(fix(mesh_obj(V, F2)), c, **k)
    # listón arqueado: fondo azul, molduras doradas escalonadas y cuentas
    L += [arco(.06, .96, -.2, .95, BL, lit=.34), arco(-.01, .055, -.2, 1.12, G1, lit=.5), arco(.055, .11, -.2, 1.22, G0, lit=.45), arco(.11, .165, -.2, 1.08, G1, lit=.5), arco(.165, .185, -.2, 1.0, G2, lit=.3), arco(.815, .835, -.2, 1.0, G2, lit=.3), arco(.835, .885, -.2, 1.08, G1, lit=.5), arco(.885, .955, -.2, 1.22, G0, lit=.45), arco(.955, 1.01, -.2, 1.12, G1, lit=.5)]
    for t0, t1 in ((-1.012, -.985), (.985, 1.012)): L.append(arco(-.01, 1.01, -.2, 1.0, 0x3c4870, 1, t0, t1, lit=.25))
    for v, c, s, n in ((.083, 0xf8e4a8, .1, 74), (.92, 0xf8e4a8, .095, 64)):
        for i in range(n): x, y = B(-.985 + i / (n - 1) * 1.97, v); L.append(sph(x, y, 1.22, s, c, (.8, 1.1, .7), 8, lit=.75) if i % 4 or v < .5 else sph(x, y, 1.24, s * .9, 0xfff0c0, (1, 1, .8), 8, glow=True))
    # letras en relieve: canto oscuro y cara crema
    body = 'TReasuRe Island'
    for ext, z, c, li, bv in ((.15, 1.05, 0x39415e, .12, .0), (.05, 1.25, 0xfdf6e0, .92, .035)):
        o = texto(body, 'CinzelDecorative-Bold.ttf', 1, ext, 0); m = o.data; n = len(m.vertices); q = np.empty(n * 3, 'f'); m.vertices.foreach_get('co', q); q = q.reshape(-1, 3); x0, x1 = q[:, 0].min(), q[:, 0].max(); cap = .7
        for vt in m.vertices: t = -.925 + (vt.co.x - x0) / (x1 - x0) * 1.85; X, Y = B(t, .775 - vt.co.y / cap * .55); vt.co = (X, Y, z + vt.co.z)
        L.append(Part(fix(o), c, li, angle=30))
    # remate: concha con rubí y roleos
    cx, cy = M2(752, 188)
    for i in range(11):
        a = PI / 2 + (i - 5) * .3; r = 1.42 * (1 - .035 * abs(i - 5)); L.append(limb([(cx, cy - .1, .62, .09), (cx + math.cos(a) * r * .55, cy + math.sin(a) * r * .6, .95, .2), (cx + math.cos(a) * r, cy + math.sin(a) * r * 1.05, .62, .2)], [G0, 0x9a7440][i % 2], 8, flat=(1, .8), lit=.4))
    L.append(sph(cx, cy + .55, .35, 1.0, 0x3a2614, (1.1, .9, .4), 16, lit=.1)); jx, jy = M2(742, 208); L += [sph(jx, jy, 1.05, .32, 0xc01c30, (1, 1.45, .7), 18, lit=1.0), limb([(jx + math.cos(a) * .4, jy + math.sin(a) * .56, 1.0, .085) for a in [i / 24 * 2 * PI for i in range(25)]], 0xf4e8c8, 8, lit=.7)]
    for s in (-1, 1): R = lambda *p: [(745 + s * (x - 745), y, r) for x, y, r in p]; L += cinta(R((775, 205, .8), (840, 185, 1), (900, 228, .8), (960, 252, .7), (1000, 246, .5)), G0, .24, .6, .5, 6); L += voluta(745 + s * 988, 240, 20, 1.2, -PI / 2, s, .14, .6, G0, False) if False else [sph(*M2(745 + s * 252, 238), .65, .26, G1, (1, 1, 1), 12, lit=.6)]; L += voluta(745 + s * 78, 215, 26, 1.3, 0 if s > 0 else PI, -s, .13, .75, G1, False); L += hoja([(745 + s * 120, 232), (745 + s * 170, 215), (745 + s * 215, 240)], .2, .8, G1)
    # postes gemelos, reja de acero y columnas de bronce con anillos
    for s in (-1, 1):
        for dx, top in ((0, 105), (32, 135)): a, b = M2(745 + s * (517 - dx), top), M2(745 + s * (470 - dx), 760); L += [limb([(*a, -.6, .1), (*b, -.6, .13)], 0x3c342e, 8, lit=.15)]
        x, _ = M2(745 + s * 410, 0); L += [cyl(x, 0, -.15, .56, .5, 10.4, 0x4e3826, 20, 0, lit=.22)] + [cyl(x, y, -.15, .8, .8, h, 0xdcd4bc, 24, .1, lit=.5) for y, h in ((3.3, .62), (4.45, .62))] + [cyl(x, y, -.15, .7, .7, .2, G0, 24, .04, lit=.4) for y in (4.1, 5.2, 7.6)]
    for py, x0, x1, r in ((640, 420, 1090, .07), (780, 420, 1090, .07), (915, 105, 1370, .1), (946, 150, 1390, .1), (1060, 350, 1130, .07), (1200, 350, 1130, .07), (1330, 350, 1130, .07)): L.append(limb([(*M2(x0, py), -.45, r), (*M2(x1, py), -.45, r)], 0x55534f, 6, lit=.14))
    for px in (465, 560, 850, 1020): L.append(limb([(*M2(px, 1495), -.5, .08), (*M2(px, 590), -.5, .08)], 0x55534f, 6, lit=.14))
    # volutas y hojas de acanto a cada lado
    L += voluta(388, 690, 78, 1.9, -.1, 1, .2, .35); L += cinta([(466, 700, 1), (440, 790, 1), (350, 870, .9), (285, 935, .7), (262, 965, .4)], G0, .3, .35, .5, 7); L += cinta([(195, 930, .3), (270, 975, .8), (318, 1030, 1), (300, 1100, .9)], G0, .22, .3, .5, 7); L += voluta(255, 1088, 48, 1.7, .1, -1, .16, .35)
    for P, w in (([(330, 790), (250, 760), (150, 765)], .3), ([(330, 810), (240, 800), (130, 806)], .26), ([(325, 830), (250, 840), (165, 838)], .22), ([(345, 760), (270, 700), (215, 690)], .28), ([(330, 830), (270, 860), (222, 880)], .34), ([(470, 720), (520, 680), (565, 640)], .22), ([(480, 640), (500, 690), (530, 760)], .2), ([(330, 1010), (380, 1090), (350, 1130)], .2)): L += hoja(P, w, .3)
    L += voluta(1072, 728, 58, 1.7, 2.6, -1, .18, .35); L += cinta([(1022, 700, .5), (1060, 662, 1), (1120, 690, 1), (1165, 780, 1), (1120, 880, .9), (1150, 960, .9), (1182, 1030, .8), (1160, 1085, .6), (1128, 1070, .4)], G0, .27, .35, .5, 7); L += voluta(1292, 790, 48, 1.6, .2, 1, .16, .35); L += cinta([(1335, 800, .7), (1290, 840, .8), (1225, 850, .8), (1205, 910, .7)], G0, .2, .35, .5, 7); L += voluta(1232, 925, 32, 1.4, 2.4, 1, .13, .35); L += voluta(1152, 862, 32, 1.4, 1.2, -1, .13, .45); L += [sph(*M2(1136, 1070), .45, .24, G1, (1, 1, 1), 12, lit=.6)]
    for P, w in (([(1060, 670), (1020, 640), (980, 595)], .24), ([(1070, 690), (1010, 670), (960, 660)], .18), ([(1180, 760), (1230, 735), (1290, 740)], .24), ([(1230, 860), (1290, 880), (1335, 875)], .24), ([(1240, 890), (1300, 905), (1360, 915)], .22), ([(1180, 700), (1230, 700), (1262, 680)], .2)): L += hoja(P, w, .3)
    L += [limb([(*M2(1185, 1090), .1, .3), (*M2(1240, 1050), .15, .26), (*M2(1290, 1010), .1, .13), (*M2(1296, 965), .1, .03)], 0x3a2a1e, 10, lit=.2), limb([(*M2(300, 1110), .1, .28), (*M2(250, 1060), .15, .2), (*M2(214, 1010), .1, .12), (*M2(204, 965), .1, .03)], 0x3a2a1e, 10, lit=.2), sph(*M2(1242, 1172), .0, .54, 0x3c2c20, (1, 1.05, .6), 16, lit=.2)]
    # espadas cruzadas y sus empuñaduras
    L += [sable([(985, 1352), (850, 1290), (700, 1188), (540, 1040), (412, 838)], .86, 1.05, 0xaab6d2), sable([(470, 1335), (600, 1262), (735, 1165), (900, 1030), (1038, 838)], .86, .62, 0x9aa6c6)]
    for i in range(6): t = i / 5; L.append(limb([(*M2(540 + t * 60 - 14, 1062 + t * 62 + 12), 1.19, .02), (*M2(540 + t * 60 + 16, 1062 + t * 62 - 14), 1.19, .02)], 0x50597a, 4))
    # izquierda: guarda de concha y puño claro con estrías
    a, b = Vector((*M2(455, 1345), .7)), Vector((*M2(222, 1432), .7)); L += [limb([tuple(a.lerp(b, i / 15)) + (.42 + .1 * (i % 3 == 0) + .08 * math.sin(i / 15 * PI),) for i in range(16)], lambda x, y, z: 0xf4ecd8 if int(x * 5) % 3 else 0xc8b890, 14, lit=.55), sph(*b, .52, 0xe8dcc0, (1, 1, 1), 14, lit=.55), *gira([sph(0, 0, 0, 1.0, lambda x, y, z: 0xe4d8bc if math.sin(math.atan2(z, y) * 12) > 0 else 0x9a8a6a, (.42, 1.5, .8), 28, lit=.45)], 0, (*M2(415, 1372), .85), rz=.32), limb([(*M2(368, 1255), .9, .05), (*M2(352, 1330), 1.25, .12), (*M2(300, 1420), 1.3, .12), (*M2(225, 1450), 1.0, .1)], G1, 8, lit=.5), limb([(*M2(462, 1250), .9, .05), (*M2(440, 1300), 1.0, .16), (*M2(440, 1440), 1.0, .16), (*M2(470, 1494), .9, .05)], G0, 8, lit=.5)]
    # derecha: puño oscuro con alambre dorado y gavilán en S
    a, b = Vector((*M2(985, 1355), 1.0)), Vector((*M2(1215, 1462), 1.0)); L += [limb([tuple(a.lerp(b, i / 15)) + (.36 + .07 * (i % 3 == 0),) for i in range(16)], lambda x, y, z: 0x5a2a26 if int(x * 6) % 3 else 0xd0a850, 12, lit=.45), sph(*b, .5, G0, (1, 1, 1), 14, lit=.5), limb([(*M2(1012, 1232), 1.0, .06), (*M2(1006, 1290), 1.05, .2), (*M2(968, 1360), 1.1, .3), (*M2(985, 1430), 1.05, .22), (*M2(1010, 1488), 1.0, .06)], G1, 10, lit=.55), limb([(*M2(1000, 1440), 1.0, .1), (*M2(1110, 1500), 1.2, .13), (*M2(1210, 1475), 1.0, .1)], G0, 8, lit=.5), limb([(*M2(935, 1345), .98, .4), (*M2(955, 1353), .98, .46)], G1, 14, lit=.5)]
    # cofa de vigía, tejida, con luz ámbar adentro
    x, _ = M2(720, 0); z = .9; rr = lambda h: 1.72 + (h - .3) / 2.4 * .62
    L += [cyl(x, .3, z, rr(.3) - .12, rr(2.7) - .12, 2.35, 0xb85c22, 28, 0, glow=True), cyl(x, 0, z, 1.86, 1.8, .34, 0xc8d4d8, 32, .06, lit=.5), lathe([(2.2, 0), (2.5, .05), (2.56, .2), (2.5, .36), (2.2, .4), (2.0, .2)], x, 2.62, z, 0xa8c4cc, 36, lit=.55)] + [limb([(x + math.cos(a) * rr(.3), .3, z + math.sin(a) * rr(.3), .12), (x + math.cos(a) * rr(2.7), 2.7, z + math.sin(a) * rr(2.7), .13)], 0xb4c6cc, 6, lit=.42) for a in [i / 18 * 2 * PI for i in range(18)]] + [lathe([(rr(h) - .02, 0), (rr(h) + .08, .06), (rr(h) + .06, .2), (rr(h) - .02, .24)], x, h, z, 0xb4c6cc, 32, lit=.42) for h in (.85, 1.45, 2.05)]
    # calavera girada un poco, con su arracada
    sx, sy = M2(716, 1112); cv = calavera()
    for p in cv:
        p.o.data.transform(Matrix.Scale(1.1, 4))
        if callable(p.c): p.c = (lambda f: lambda x, y, z: f(x / 1.1, y / 1.1, z / 1.1))(p.c)
    L += gira(cv, -.24, (sx, sy - .1, 1.35)); ex, ey = M2(534, 888); L.append(limb([(ex + math.cos(a) * .56, ey + math.sin(a) * .6, 1.2, .085) for a in [i / 28 * 2 * PI for i in range(29)]], 0xd8a838, 8, lit=.6))
    # repisa con lámparas sobre las pantallas
    L += [box(-.3, -.34, .1, 18.8, .3, 1.7, 0xd4c08c, .05, lit=.35), box(-.3, -.06, .1, 18.4, .08, 1.9, 0x6a5636, .02, lit=.2)]
    model('letrero_ti', L, ao=.72, aodist=1.6)
