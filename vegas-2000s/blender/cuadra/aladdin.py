"""Frente del Aladdin sobre el Strip (2000–2005), según las fotos de la época y las medidas del arquitecto revisor.

De norte a sur, en 68 m: ala norte, torreón de esquina, torre de entrada al Desert Passage, bloque de tiendas, alminar,
entrada del casino y torre de cúpula verde: un racimo apretado de torres de 21–23 m sobre una plaza elevada. Más al sur,
jardín con roca y un muro crema de arcos ciegos; muy atrás (118 m), la losa del hotel con su cilindro.
Todo en el marco de fachada (u a lo largo, d hacia adentro, z arriba); d = 0 es el paño de la torre de entrada.
"""
import math, random
from mathutils import Matrix, Vector
from base import Malla, columna, cupula, texto, foco, kelvin, arco_pts

LARGO = 150.
ROTULOS = ['JEWELRY', 'SILKS', 'SPICES', 'RUGS', 'PERFUME', 'LAMPS', 'CAFE', 'BAZAAR', 'LEATHER', 'TEA & DATES', 'SILVER', 'CERAMICS', 'TAPESTRY', 'INCENSE', 'ANTIQUES', 'SWEETS']


def cornisa(M, u0, u1, z, d, sale=.45, alto=.5, mat='marmol'):
    M.prisma([(d, z), (d - sale * .25, z), (d - sale * .3, z + alto * .25), (d - sale * .7, z + alto * .55), (d - sale, z + alto * .75), (d - sale, z + alto), (d, z + alto)], u0, u1, mat)


def almenas(M, u0, u1, z, d, mat='estuco', paso=1.5, alto=1.0):
    """Remate escalonado típico: merlones de dos escalones."""
    n = max(1, int((u1 - u0) / paso)); p = (u1 - u0) / n
    for i in range(n):
        c = u0 + (i + .5) * p
        M.caja(c - p * .34, d, z, c + p * .34, d + .35, z + alto * .55, mat); M.caja(c - p * .17, d, z + alto * .55, c + p * .17, d + .35, z + alto, mat)


def celosia(M, cu, zb, w, h, d, mat='madera', paso=.13):
    n = int(w / paso); m = int(h / paso)
    for i in range(n + 1): x = cu - w / 2 + i * w / n; M.caja(x - .014, d, zb, x + .014, d + .03, zb + h, mat, 'zZ')
    for j in range(m + 1): z = zb + j * h / m; M.caja(cu - w / 2, d + .005, z - .014, cu + w / 2, d + .035, z + .014, mat, 'xX')


def barandal(M, u0, u1, d0, z, alto=1.0, mat='hierro'):
    """Barandal de hierro al frente de un balcón (y sus dos costados hasta d=0)."""
    M.caja(u0, d0, z + alto - .05, u1, d0 + .05, z + alto, mat); M.caja(u0, d0, z + .08, u1, d0 + .04, z + .12, mat)
    n = int((u1 - u0) / .13)
    for i in range(n + 1): x = u0 + i * (u1 - u0) / n; M.caja(x - .01, d0 + .01, z + .1, x + .01, d0 + .03, z + alto - .04, mat, 'zZ')
    for x in (u0, u1 - .05):
        M.caja(x, d0, z + alto - .05, x + .05, 0, z + alto, mat)
        for j in range(1, int(-d0 / .13)): M.caja(x + .015, d0 + j * .13 - .01, z + .1, x + .035, d0 + j * .13 + .01, z + alto - .04, mat, 'zZ')


def farol(M, cu, cd, z, luces, T, w=180.):
    """Farol morisco colgante: cadena, cuerpo de hierro y vidrio encendido."""
    M.caja(cu - .012, cd - .012, z + .55, cu + .012, cd + .012, z + 1.7, 'hierro', 'zZ')
    M.torno([(.0, .55), (.1, .5), (.2, .3), (.2, -.25), (.08, -.45), (.0, -.5)], cu, cd, 'farol', 6, z0=z, suave=False)
    M.torno([(.03, .62), (.13, .55), (.23, .32), (.215, .3), (.12, .52), (.03, .56)], cu, cd, 'hierro', 6, z0=z, suave=False)
    luces.append(((T @ Matrix.Translation((cu, cd, z - .7))).translation, kelvin(2400), w, .2))


def puerta(M, c, d, w, h, mat='bronce', hp=2.5, wp=1.7):
    """Aparador con la puerta de en medio abierta (se puede entrar): vidrios a los lados sobre un zoclo, montante arriba y dos hojas abatidas hacia adentro."""
    a = w / 2
    for s in (-1, 1):
        u0, u1 = sorted((c + s * wp / 2, c + s * a)); M.caja(u0, d, 0, u1, d + .25, .45, 'marmol'); M.rect(u0, u1, .45, h, d + .2, 'vidrio')
        M.caja(c + s * wp / 2 - .03, d + .16, 0, c + s * wp / 2 + .03, d + .26, h, mat); M.caja(c + s * a - (.05 if s > 0 else 0), d + .16, .45, c + s * a + (.05 if s < 0 else 0), d + .26, h, mat)
        M.caja(c + s * wp / 2 - .02, d + .25, .05, c + s * wp / 2 + .02, d + .25 + wp / 2 - .05, hp, 'vidrio'); M.caja(c + s * wp / 2 - .03, d + .25, hp - .04, c + s * wp / 2 + .03, d + .25 + wp / 2 - .05, hp + .04, mat)
        M.caja(c + s * wp / 2 - .03, d + .25 + wp / 2 - .11, .05, c + s * wp / 2 + .03, d + .25 + wp / 2 - .05, hp, mat); M.caja(c + s * wp / 2 - .05, d + .6, 1.0, c + s * wp / 2 + .05, d + .64, 1.3, 'oro_viejo')
    M.rect(c - wp / 2, c + wp / 2, hp + .05, h, d + .2, 'vidrio'); M.caja(c - a, d + .16, hp, c + a, d + .26, hp + .07, mat); M.caja(c - a, d + .16, h - .05, c + a, d + .26, h, mat)


def tienda(M, u0, u1, d0, d1, z1, rnd):
    """Local detrás de la vitrina: piso, fondo de color, plafón encendido y mercancía en repisas."""
    c = rnd.randrange(6); M.rect(u0, u1, 0, z1, d1, f'tienda{c}'); M.cara([(u0, d0, .02), (u1, d0, .02), (u1, d1, .02), (u0, d1, .02)], 'alfombra', (0, 0, 1))
    M.cara([(u0, d0, 0), (u0, d1, 0), (u0, d1, z1), (u0, d0, z1)], f'tienda{(c + 1) % 6}', (1, 0, 0)); M.cara([(u1, d0, 0), (u1, d1, 0), (u1, d1, z1), (u1, d0, z1)], f'tienda{(c + 2) % 6}', (-1, 0, 0))
    M.cara([(u0, d0, z1), (u1, d0, z1), (u1, d1, z1), (u0, d1, z1)], 'estuco_claro', (0, 0, -1))
    for k in range(3):                       # plafones
        a = u0 + (u1 - u0) * (k + .5) / 3; M.caja(a - .5, d0 + .8, z1 - .06, a + .5, d1 - .8, z1 - .02, 'vitrina', 'Z')
    for j in range(3):                       # repisas del fondo con mercancía
        z = .9 + j * .8; M.caja(u0 + .3, d1 - .5, z, u1 - .3, d1 - .05, z + .04, 'madera'); x = u0 + .4
        while x < u1 - .7:
            w = rnd.uniform(.18, .5); h = rnd.uniform(.2, .6); M.caja(x, d1 - .42, z + .04, x + w, d1 - .12, z + .04 + h, f'tienda{rnd.randrange(6)}'); x += w + rnd.uniform(.05, .3)
    for k in range(2):                       # mesas de exhibición
        a = u0 + (u1 - u0) * (k + .5) / 2; M.caja(a - .6, d0 + .9, 0, a + .6, d0 + 1.7, .8, 'madera')
        for q in range(4): M.caja(a - .5 + q * .27, d0 + 1.0, .8, a - .32 + q * .27, d0 + 1.5, .8 + rnd.uniform(.15, .5), f'tienda{rnd.randrange(6)}')


HP = 2.4          # altura de la plaza elevada sobre la banqueta (en las fotos se sube por escalinatas de unos 16 peldaños)


def rombos(M, u0, u1, z0, z1, d, mat, paso=.7, g=.05):
    """Celosía de rombos en relieve (tiras diagonales a 45°, recortadas al paño) sobre un muro."""
    h = z1 - z0; n = int((u1 - u0 + h) / paso) + 2
    for s in (1, -1):
        for i in range(-n, n + 1):
            uc = (u0 if s > 0 else u1) + s * i * paso                      # la tira pasa por (uc, z0) y sube hacia s
            za = max(z0, z0 + ((u0 - uc) if s > 0 else (uc - u1))); zb = min(z1, z0 + ((u1 - uc) if s > 0 else (uc - u0)))
            if zb - za < .06: continue
            a = uc + s * (za - z0); b = uc + s * (zb - z0)
            M.cara([(a - g, d, za), (a + g, d, za), (b + g, d, zb), (b - g, d, zb)], mat, (0, -1, 0))




# ---------------------------------------------------------------- utilerías de trazo
def herradura(w0, wm, zm, ht, n=24):
    """Arco de herradura apuntada: arranca con ancho w0, se abre a wm a la altura zm y cierra en punta suave a la altura ht.
    Devuelve [(x, z)] de jamba a jamba (número impar de puntos, la clave en medio; z monótona en cada mitad)."""
    a = wm / 2.; h = ht - zm; k = n // 4 if zm > 1e-4 else 0; m = n // 2 - k; P = []
    for i in range(k): t = i / k; P.append((-(w0 / 2 + (a - w0 / 2) * math.sin(t * math.pi / 2)), zm * t))
    if h > a:
        c = (h * h - a * a) / (2 * a); R = a + c; ang = math.acos(c / R)
        for i in range(m + 1): t = ang * i / m; P.append((c - R * math.cos(t), zm + R * math.sin(t)))
    else:
        for i in range(m + 1): t = math.pi / 2 * i / m; P.append((-a * math.cos(t), zm + h * math.sin(t)))
    return P + [(-x, z) for x, z in reversed(P[:-1])]


def muro_hueco(M, u0, u1, z1, d, mat, P, n=(0, -1, 0)):
    """Muro en el plano d entre u0 y u1, desde el arranque del contorno P hasta z1, con el hueco P (de `herradura`)."""
    k = len(P) // 2
    for i in range(k):
        (xa, za), (xb, zb) = P[i], P[i + 1]
        if zb - za > 1e-5: M.cara([(u0, d, za), (xa, d, za), (xb, d, zb), (u0, d, zb)], mat, n)
    for i in range(k, len(P) - 1):
        (xa, za), (xb, zb) = P[i], P[i + 1]
        if za - zb > 1e-5: M.cara([(xa, d, za), (u1, d, za), (u1, d, zb), (xb, d, zb)], mat, n)
    M.rect(u0, u1, P[k][1], z1, d, mat, n)


def cinta(M, A, B, d, mats, cada=1):
    """Banda plana entre dos contornos de igual número de puntos, a profundidad d. `mats` = material, o lista que se alterna cada `cada` tramos (dovelas, dentículos)."""
    for i in range(len(A) - 1):
        m = mats if isinstance(mats, str) else mats[(i // cada) % len(mats)]
        M.cara([(A[i][0], d, A[i][1]), (A[i + 1][0], d, A[i + 1][1]), (B[i + 1][0], d, B[i + 1][1]), (B[i][0], d, B[i][1])], m, (0, -1, 0))


def canto(M, P, d0, d1, mat, cu, cz, adentro=True):
    """Superficie que sigue el contorno P entre las profundidades d0 y d1: intradós (mira al centro) o canto exterior de una moldura."""
    s = 1 if adentro else -1
    for i in range(len(P) - 1):
        (xa, za), (xb, zb) = P[i], P[i + 1]
        M.cara([(xa, d0, za), (xb, d0, zb), (xb, d1, zb), (xa, d1, za)], mat, (s * (cu - (xa + xb) / 2), 0, s * (cz - (za + zb) / 2)), True)


def curva(F, R, cu, cd, giro=0.):
    """Enrolla una malla plana (x a lo largo, -y hacia afuera) sobre un cilindro de radio R centrado en (cu, cd)."""
    G = Malla(); G.f = F.f; G.uv = F.uv
    G.v = [Vector((cu + (R - v.y) * math.sin(v.x / R + giro), cd - (R - v.y) * math.cos(v.x / R + giro), v.z)) for v in F.v]
    return G


def disco(M, cu, cz, r, d, mat, n=16, ez=1.):
    M.cara([(cu + r * math.cos(i * 2 * math.pi / n), d, cz + r * ez * math.sin(i * 2 * math.pi / n)) for i in range(n)], mat, (0, -1, 0))


def almena_flecha(F, cx, z, alto=1.35, ancho=1.32, g=.5, mat='al_durazno'):
    """Merlón en punta de flecha con hombros redondos (local: x a lo largo, y de 0 a g hacia adentro)."""
    s = ancho / 1.32; k = alto / 1.35
    P = [(-.38, 0), (-.38, .22), (-.6, .4), (-.66, .62), (-.56, .86), (0, 1.35), (.56, .86), (.66, .62), (.6, .4), (.38, .22), (.38, 0)]
    P = [(cx + x * s, z + y * k) for x, y in P]
    for a, b in ((0, 5), (5, 10)):                       # dos mitades convexas
        Q = P[a:b + 1] + ([(cx, z)] if a == 0 else [(cx, z)])
        F.cara([(x, 0, y) for x, y in Q], mat, (0, -1, 0)); F.cara([(x, g, y) for x, y in Q], mat, (0, 1, 0))
    for i in range(len(P) - 1):
        (xa, za), (xb, zb) = P[i], P[i + 1]; F.cara([(xa, 0, za), (xb, 0, zb), (xb, g, zb), (xa, g, za)], mat, ((xa + xb) / 2 - cx, 0, (za + zb) / 2 - z - alto * .45))


def cuatro(M, F, cu, cd):
    """Repite una malla local en las cuatro caras de un cuerpo cuadrado centrado en (cu, cd)."""
    for k in range(4): M.une(F, Matrix.Translation((cu, cd, 0)) @ Matrix.Rotation(k * math.pi / 2, 4, 'Z'))


# ---------------------------------------------------------------- torre de entrada
def corona(w):
    """Remate de la torre de entrada para una cara de ancho w (local: x de 0 a w, frente en y=0): dentículos 17.5–18.2,
    friso 18.2–21.6 con octágonos alargados unidos por barras dobles solo en los 4 m de cada extremo, cornisa 21.6–23.2 y almenas en punta de flecha."""
    F = Malla()
    F.caja(-.12, -.12, 17.5, w + .12, 0, 18.2, 'al_durazno', 'Y'); n = int(w / .55); p = w / n
    for i in range(n): F.caja(i * p + p * .2, -.26, 17.62, i * p + p * .8, -.12, 17.98, 'al_friso_cl', 'Y')
    F.rect(0, w, 18.2, 21.6, 0, 'al_friso')
    for z in (18.42, 21.26): F.caja(.25, -.04, z, w - .25, 0, z + .12, 'al_durazno_osc', 'Y')
    a, b, q = .62, 1.2, .3
    for e in (0, 1):
        for j in range(2):
            cx = 1.15 + j * 1.9; s = 1
            if e: cx = w - cx; s = -1
            F.cara([(cx + x, -.03, 19.9 + z) for x, z in ((-a + q, -b), (a - q, -b), (a, -b + q), (a, b - q), (a - q, b), (-a + q, b), (-a, b - q), (-a, -b + q))], 'al_friso_cl', (0, -1, 0))
            x0, x1 = sorted((cx + s * a, cx + s * (a + .66)))
            for zz in (19.62, 20.08): F.caja(x0, -.04, zz, x1, 0, zz + .1, 'al_durazno_osc', 'Y')
    F.prisma([(0, 21.6), (-.15, 21.6), (-.15, 21.85), (-.32, 22.), (-.32, 22.45), (-.5, 22.65), (-.5, 23.2), (0, 23.2)], -.5, w + .5, 'al_durazno')
    m = round((w - 2.9) / 1.75)
    for i in range(m): almena_flecha(F, w / 2 + (i - (m - 1) / 2) * 1.75, 23.2)
    for x in (.72, w - .72): almena_flecha(F, x, 23.2, 2.2, 1.45)
    return F


def puerta_desierto(M, u0, w=18.5, P=12.):
    """Torre de entrada al Desert Passage: 18.5 × 23.2 m de sillería durazno. Arco de herradura apuntada (vano de 5.7–6.8 m entre 7.5 y 13.5 m)
    con arquivolta de tres bandas; adentro, nicho terracota con 4 ventanas oscuras sobre un dintel crema; abajo, pórtico con dos columnas gordas,
    el letrero oscuro y las puertas de latón. Sin vidriera, sin marquesina y sin contrafuertes. Devuelve el eje."""
    u1 = u0 + w; c = u0 + w / 2; G = 3.5; S = 'al_sillar'
    M.rect(u0, c - 5.5, 0, 7.5, 0, S); M.rect(c + 5.5, u1, 0, 7.5, 0, S)
    C = [[(c + x, 7.5 + z) for x, z in herradura(5.7 + 2 * o, 6.8 + 2 * o, 2., 6. + 1.09 * o, 44)] for o in (0., .95, 1.65, 2.3)]
    muro_hueco(M, u0, u1, 17.5, 0, S, C[0])
    cinta(M, C[0], C[1], -.14, 'al_friso_cl'); cinta(M, C[1], C[2], -.22, 'al_durazno'); cinta(M, C[2], C[3], -.13, ['al_friso_cl', 'al_durazno_osc'])     # dovelas lisas, banda de medios círculos (lisa) y dentículos
    canto(M, C[1], -.22, -.14, 'al_durazno', c, 10.); canto(M, C[2], -.22, -.13, 'al_durazno', c, 10., False); canto(M, C[3], -.13, 0, 'al_durazno_osc', c, 10., False)
    canto(M, C[0], -.14, G, 'al_terracota', c, 10.)                                        # nicho: intradós terracota
    M.rect(c - 3.5, c + 3.5, 7.5, 13.6, G, 'al_terracota_cl')
    for x in (-2.13, -.71, .71, 2.13):                                                      # 4 ventanas oscuras con marco terracota
        M.caja(c + x - .66, G - .1, 7.62, c + x + .66, G, 10.22, 'al_terracota', 'Y'); M.rect(c + x - .54, c + x + .54, 7.74, 10.1, G - .11, 'vidrio_oscuro')
    M.cara([(c - 5.5, 0, 7.5), (c + 5.5, 0, 7.5), (c + 5.5, G, 7.5), (c - 5.5, G, 7.5)], 'al_crema', (0, 0, 1))
    M.caja(c - 5.5, -.12, 6.5, c + 5.5, .5, 7.5, 'al_crema', 'Y')                           # dintel crema
    M.cara([(c - 5.5, .5, 6.5), (c + 5.5, .5, 6.5), (c + 5.5, G, 6.5), (c - 5.5, G, 6.5)], 'al_crema', (0, 0, -1))
    for s in (-1, 1): M.cara([(c + s * 5.5, 0, 0), (c + s * 5.5, G, 0), (c + s * 5.5, G, 6.5), (c + s * 5.5, 0, 6.5)], 'al_durazno', (-s, 0, 0))
    M.rect(c - 5.5, c + 5.5, 0, 6.5, G, 'al_durazno')
    M.rect(c - 3.9, c + 3.9, 0, 4.4, G - .06, 'vidrio_oscuro')                              # montante oscuro y 8 puertas de latón de 2.44 m
    for i in range(9): x = c - 3.9 + i * .975; M.caja(x - .05, G - .16, 0, x + .05, G - .06, 4.4 if i % 2 == 0 else 2.5, 'al_laton', 'Y')
    for z in (0., 2.44, 4.32): M.caja(c - 3.9, G - .16, z, c + 3.9, G - .06, z + .1, 'al_laton', 'Y')
    for s in (-1, 1):                                                                       # columnas gordas con tachones en rombo
        cu = c + s * 4.7; cd = .98
        M.torno([(.96, 0), (.96, .3), (.8, .42), (.8, 5.85), (.98, 6.05), (.98, 6.5)], cu, cd, 'al_durazno', 28)
        for j in range(9):
            for k in range(12):
                a = (k + .5 * (j % 2)) * math.pi / 6; z = .95 + j * .55; q = lambda da, dz: (cu + .825 * math.cos(a + da), cd + .825 * math.sin(a + da), z + dz)
                M.cara([q(0, .11), q(.11, 0), q(0, -.11), q(-.11, 0)], 'al_durazno_osc', (math.cos(a), math.sin(a), 0))
    M.caja(c - 3.55, 1.5, 4.5, c + 3.55, 1.7, 6.3, 'al_tablero')                            # letrero plano oscuro con marco de latón
    for z in (4.42, 6.3): M.caja(c - 3.63, 1.46, z, c + 3.63, 1.7, z + .08, 'al_laton')
    for x in (c - 3.63, c + 3.55): M.caja(x, 1.46, 4.5, x + .08, 1.7, 6.3, 'al_laton')
    M.une(corona(w), Matrix.Translation((u0, 0, 0)))
    M.une(corona(P), Matrix.Translation((u1, 0, 0)) @ Matrix.Rotation(math.pi / 2, 4, 'Z')); M.une(corona(P), Matrix.Translation((u0, P, 0)) @ Matrix.Rotation(-math.pi / 2, 4, 'Z'))
    for u, n in ((u0, -1), (u1, 1)): M.cara([(u, 0, 0), (u, P, 0), (u, P, 17.5), (u, 0, 17.5)], S, (n, 0, 0))
    M.cara([(u0, 0, 23.2), (u1, 0, 23.2), (u1, P, 23.2), (u0, P, 23.2)], 'al_durazno', (0, 0, 1)); M.rect(u0, u1, 0, 23.2, P, 'al_durazno', (0, 1, 0))
    return c


# ---------------------------------------------------------------- torreón de esquina
def torreon(M, cu, cd, R=3.7, N=8):
    """Torreón redondo y esbelto (Ø 7.4 × 20 m): arcada baja abierta de 8 arcos crema sobre muro salmón, banda de rótulo, balcón con balaustrada blanca corrida,
    logia alta, tambor terracota con rombos y medallones turquesa, cornisa de colgantes y cúpula rebajada blanca con cenefa de mosaico verde."""
    bw = 2 * math.pi * R / N
    A = [(x, 3.4 + z) for x, z in herradura(bw - .5, bw - .36, .45, 2.7, 24)]; B = [(x, 3.4 + z) for x, z in herradura(bw - .02, bw - .02, .45, 2.98, 24)]
    F = Malla(); muro_hueco(F, -bw / 2, bw / 2, 7.1, 0, 'al_salmon', A); cinta(F, A, B, -.06, 'al_crema'); canto(F, A, -.06, .45, 'al_crema', 0, 4.5)
    A2 = [(x, 12. + z) for x, z in herradura(bw - .5, bw - .3, .4, 2.4, 24)]; B2 = [(x, 12. + z) for x, z in herradura(bw - .02, bw - .02, .4, 3.0, 24)]
    F2 = Malla(); muro_hueco(F2, -bw / 2, bw / 2, 16.8, 0, 'al_terracota', A2); cinta(F2, A2, B2, -.07, 'al_crema'); canto(F2, A2, -.07, .4, 'al_crema', 0, 13.)
    disco(F2, 0, 15.12, .3, -.08, 'al_crema', 12)                                           # remate circular del arco
    for q in range(6): x0 = -bw / 2 + q * bw / 6; rombos(F2, x0, x0 + bw / 6, 15.45, 16.8, -.03, 'al_terracota_cl', bw / 6, .035)
    disco(F2, -bw / 2, 15.4, .62, -.05, 'al_crema', 16); disco(F2, -bw / 2, 15.4, .5, -.07, 'al_turquesa', 16)   # medallón entre arco y arco
    for k in range(N):
        g = k * 2 * math.pi / N; M.une(curva(F, R, cu, cd, g)); M.une(curva(F2, R, cu, cd, g)); a = g + math.pi / N
        x, y = cu + (R - .25) * math.sin(a), cd - (R - .25) * math.cos(a)
        columna(M, x, y, 0, 3.4, .22, 'al_crema', 'al_crema', 12); columna(M, x, y, 8.3, 3.7, .2, 'al_crema', 'al_crema', 12)
        M.caja(x - .16, y - .16, 8.3, x + .16, y + .16, 9.3, 'al_blanco')
    M.torno([(R - .9, 0), (R - .9, 7.)], cu, cd, 'vidrio_oscuro', 24); M.torno([(0.0, 6.95), (R - .3, 6.95)], cu, cd, 'al_crema', 24)
    M.torno([(R + .06, 7.1), (R + .06, 8.1)], cu, cd, 'al_crema', 48)                       # banda del rótulo, entre dos filetes terracota
    for z in (7.1, 7.98): M.torno([(R + .09, z), (R + .09, z + .12)], cu, cd, 'al_terracota', 48)
    M.torno([(R + .06, 8.1), (R + .42, 8.12), (R + .42, 8.3), (R - .8, 8.3)], cu, cd, 'al_blanco', 48)
    for i in range(64):                                                                     # balaustrada blanca corrida de 1 m
        a = i * 2 * math.pi / 64; x, y = cu + (R + .3) * math.cos(a), cd + (R + .3) * math.sin(a); M.caja(x - .05, y - .05, 8.3, x + .05, y + .05, 9.18, 'al_blanco', 'zZ')
    M.torno([(R + .2, 9.18), (R + .4, 9.18), (R + .4, 9.3), (R + .2, 9.3), (R + .2, 9.18)], cu, cd, 'al_blanco', 48)
    M.torno([(R - .7, 8.3), (R - .7, 14.7)], cu, cd, 'vidrio_oscuro', 24); M.torno([(0.0, 14.6), (R - .3, 14.6)], cu, cd, 'al_crema', 24)
    M.torno([(R, 16.8), (R, 17.2)], cu, cd, 'al_terracota', 48); M.torno([(R + .08, 17.15), (R + .08, 17.6)], cu, cd, 'al_crema', 48)
    for i in range(24):                                                                     # cornisa de colgantes
        a = i * math.pi / 12; q = lambda da, z: (cu + (R + .07) * math.cos(a + da), cd + (R + .07) * math.sin(a + da), z)
        M.cara([q(-.13, 17.15), q(.13, 17.15), q(0, 16.78)], 'al_crema', (math.cos(a), math.sin(a), 0))
    M.torno([(R + .08, 17.6), (R + .3, 17.85), (R + .3, 18.1), (R + .48, 18.2), (R + .48, 18.4), (R - .7, 18.4)], cu, cd, 'al_crema', 48)
    M.torno([(3.1, 18.4), (3.1, 18.75), (3., 18.75)], cu, cd, 'al_durazno', 48)
    D = [(3. * math.cos(i / 16 * math.pi / 2), 18.75 + 1.6 * math.sin(i / 16 * math.pi / 2)) for i in range(17)]
    M.torno(D[:7], cu, cd, 'al_mosaico', 48); M.torno(D[6:], cu, cd, 'al_blanco', 48)


def ala_norte(M, u0, u1, d, rotulos, fondo=14.):
    """Ala norte: muro crema con franjas salmón de 15 m y almenas escalonadas; arcos ciegos de herradura abajo, banda de rótulo a 7–8 m y ventanas de medio punto a 10–12.6 m."""
    w = u1 - u0; nb = max(1, round(w / 5.5)); bw = w / nb
    for i in range(nb):
        c = u0 + (i + .5) * bw; A = [(c + x, z) for x, z in herradura(4.1, 4.5, 3.2, 6.3, 28)]; B = [(c + x, z) for x, z in herradura(4.8, 5.2, 3.2, 6.7, 28)]
        muro_hueco(M, c - bw / 2, c + bw / 2, 7., d, 'al_salmon', A); cinta(M, A, B, d - .08, 'al_crema'); canto(M, A, d - .08, d + .5, 'al_crema', c, 3.)
        M.rect(c - 2.3, c + 2.3, 0, 3.6, d + .5, 'vidrio_oscuro'); M.rect(c - 2.3, c + 2.3, 3.6, 6.4, d + .45, 'al_crema'); M.caja(c - 2.3, d + .36, 3.5, c + 2.3, d + .5, 3.66, 'marco_oscuro', 'Y')
    M.rect(u0, u1, 7., 8., d, 'al_crema')
    for z in (6.95, 7.93): M.caja(u0, d - .05, z, u1, d, z + .12, 'al_terracota', 'Y')
    nv = max(1, int(w / 2.7)); H = [(u0 + (i + .5) * w / nv, 1.3, 10., 1.95, 'medio') for i in range(nv)]
    M.panel_arco(u0, u1, 8., 15., d, .35, 'al_crema', H, 'al_crema', 12)
    for cu, ww, zb, hs, _ in H: M.rect(cu - .7, cu + .7, 9.9, 12.7, d + .35, 'vidrio_oscuro'); M.caja(cu - .8, d - .1, 9.85, cu + .8, d, 10., 'al_crema', 'Y')
    M.caja(u0, d - .03, 13.3, u1, d, 14.2, 'al_salmon', 'Y'); cornisa(M, u0, u1, 15., d, .35, .4, 'al_crema'); almenas(M, u0, u1, 15.4, d - .2, 'al_crema', 1.6, 1.2)
    M.cara([(u0, d, 0), (u0, fondo, 0), (u0, fondo, 15.4), (u0, d, 15.4)], 'al_crema', (-1, 0, 0)); M.cara([(u0, d, 15.4), (u1, d, 15.4), (u1, fondo, 15.4), (u0, fondo, 15.4)], 'al_durazno', (0, 0, 1))
    rotulos.append(('FASHION', (u0 + u1) / 2, d - .07, 7.3, .4))


# ---------------------------------------------------------------- bloque de tiendas
def tiendas(M, u0, rotulos, w=10., d=-2.75, wc=4.3, ws=3.3, h=13.5):
    """Bloque de tiendas (10 × 13.5 m) que sale 2–3 m delante de la torre, con los extremos achaflanados. Tres tramos (3.3, 4.3, 3.3):
    escaparate de vidrio oscuro hasta 4.3 m, tímpano en arco de quilla hasta 7.4 m y panel alto de celosía fina de 7.8 a 12.4 m. Remate plano con cornisa café; sin almenas."""
    u1 = u0 + w; lat = (w - wc) / 2; ch = math.sqrt(ws * ws - lat * lat); ang = math.atan2(ch, lat)
    def bahia(wb):
        F = Malla(); a = (wb - .9) / 2; hs = 7.4 - 1.469 * a
        F.panel_arco(-wb / 2, wb / 2, 0, h - .2, 0, .35, 'al_durazno', [(0, wb - .9, 0, hs, 'quilla')], 'al_crema', 20); F.arquivolta(0, wb - .9, 0, hs, 'quilla', 0, 'al_crema', .22, .07, 20)
        F.rect(-a, a, 0, 4.3, .35, 'vidrio_oscuro'); F.rect(-a, a, 4.3, 7.6, .3, 'al_timpano'); F.caja(-a, .2, 4.2, a, .36, 4.36, 'al_crema', 'Y')
        for x in (-a / 3, a / 3): F.caja(x - .03, .29, 0, x + .03, .36, 4.2, 'marco_oscuro', 'Y')
        for s in (-1, 1): F.caja(s * (a + .11) - .16, -.12, 4.05, s * (a + .11) + .16, 0, 4.4, 'al_crema', 'Y')           # capitelillos al arranque del arco
        F.caja(-wb / 2 + .4, -.05, 7.8, wb / 2 - .4, 0, 12.5, 'al_crema', 'Y'); F.rect(-wb / 2 + .55, wb / 2 - .55, 7.95, 12.35, -.06, 'al_celosia')
        F.caja(-wb / 2 - .06, -.14, h - .2, wb / 2 + .06, 0, h, 'al_cafe', 'Y'); return F
    M.une(bahia(wc), Matrix.Translation((u0 + w / 2, d, 0)))
    M.une(bahia(ws), Matrix.Translation((u0 + lat / 2, d + ch / 2, 0)) @ Matrix.Rotation(-ang, 4, 'Z')); M.une(bahia(ws), Matrix.Translation((u1 - lat / 2, d + ch / 2, 0)) @ Matrix.Rotation(ang, 4, 'Z'))
    M.cara([(u0, d + ch, h), (u0 + lat, d, h), (u1 - lat, d, h), (u1, d + ch, h), (u1, 6., h), (u0, 6., h)], 'al_durazno', (0, 0, 1))
    for u, n in ((u0, -1), (u1, 1)): M.cara([(u, d + ch, 0), (u, 6., 0), (u, 6., h), (u, d + ch, h)], 'al_durazno', (n, 0, 0))
    M.torno([(.28, 0), (.28, .5), (.4, .6), (.12, 1.3), (.2, 1.45), (.0, 1.9)], u0 + lat, d + .3, 'al_durazno', 8, z0=h)     # pináculo de esquina
    rotulos.append(('COSMETICS', u0 + w / 2, d + .27, 4.72, .3))


# ---------------------------------------------------------------- alminar
def alminar(M, cu, cd, a=2.7):
    """Alminar: base cuadrada de 5.4 × 21 m con almenas, esquineras de ladrillo expuesto y pilastras en diente de sierra; fuste corto que se afila (21–25 m),
    balcón de mocárabes (25–26.5), linterna redonda con banda de rombos rojos, cúpula dorada a 32 m y aguja a 34 m."""
    M.caja(cu - a, cd - a, 0, cu + a, cd + a, 8., 'al_cafe', 'zZ'); M.caja(cu - a, cd - a, 8., cu + a, cd + a, 21., 'al_crema', 'z')
    F = Malla(); F.caja(-a - .12, -a - .12, 8., a + .12, -a, 8.4, 'al_durazno', 'Y')
    for i in range(10): F.caja(-a + i * .54 + .1, -a - .2, 8.08, -a + i * .54 + .44, -a - .12, 8.32, 'al_crema', 'Y')
    for s in (-1, 1):
        for z0, z1 in ((9.2, 11.9), (13.1, 14.7), (16.2, 19.)):                               # ladrillo expuesto en las esquinas
            x0, x1 = sorted((s * a, s * (a - .55))); F.caja(x0, -a - .03, z0, x1, -a, z1, 'ladrillo', 'Y')
        for j in range(20): z = 8.9 + j * .55; F.caja(s * 1.3 - .18, -a - (.16 if j % 2 else .08), z, s * 1.3 + .18, -a, z + .55, 'al_durazno', 'Y')     # pilastra en diente de sierra
    F.caja(-.5, -a - .05, 16.4, .5, -a, 18.2, 'al_durazno', 'Y'); F.rect(-.36, .36, 16.55, 18.05, -a - .06, 'vidrio_oscuro')
    F.caja(-a - .25, -a - .25, 20.4, a + .25, -a, 21., 'al_crema', 'Y'); almenas(F, -a - .25, a + .25, 21., -a - .25, 'al_crema', .9, .9)
    cuatro(M, F, cu, cd); q = math.sqrt(2.)
    M.torno([(1.45 * q, 21.), (1.1 * q, 25.)], cu, cd, 'al_crema', 4, a0=math.pi / 4, a1=2.25 * math.pi, suave=False)
    M.rect(cu - .3, cu + .3, 22.3, 23.3, cd - 1.34, 'vidrio_oscuro')
    M.torno([(1.1 * q, 25.), (1.5 * q, 25.3), (1.5 * q, 25.5), (1.9 * q, 25.8), (1.9 * q, 26.), (2.25 * q, 26.2), (2.25 * q, 26.5), (0.0, 26.5)], cu, cd, 'al_crema', 4, a0=math.pi / 4, a1=2.25 * math.pi, suave=False)
    M.torno([(1.42, 26.5), (1.42, 27.3)], cu, cd, 'al_terracota', 16); M.torno([(1.4, 27.3), (1.4, 29.6), (1.62, 29.7), (1.62, 30.), (1.25, 30.)], cu, cd, 'al_blanco', 16)
    for k in range(8):
        b = k * math.pi / 4; x, y = cu + 1.42 * math.cos(b), cd + 1.42 * math.sin(b); tx, ty = -math.sin(b) * .27, math.cos(b) * .27
        M.cara([(x - tx, y - ty, 27.6), (x + tx, y + ty, 27.6), (x + tx, y + ty, 29.), (x, y, 29.35), (x - tx, y - ty, 29.)], 'vidrio_oscuro', (math.cos(b), math.sin(b), 0))
    cupula(M, cu, cd, 30., 1.3, 'oro', 'apuntada', 20, 'oro'); M.torno([(.07, 31.9), (.03, 34.)], cu, cd, 'oro', 6)


# ---------------------------------------------------------------- entrada del casino
def dovelas(M, cu, w, hs, d):
    P = arco_pts(w, hs, 'apuntado', 24); a = w / 2
    cinta(M, [(cu + x, z) for x, z in P], [(cu + x * (a + .42) / a, hs + (z - hs) * 1.22) for x, z in P], d, ['al_crema', 'al_dovela_roja', 'al_crema', 'al_dovela_gris'], 2)


def entrada_casino(M, u0, w=9.5, d=-1., hb=8., h=21.):
    """Entrada del casino (9.5 × 21 m): base café oscuro con 3 arcos de 2.6 m de dovelas alternadas (crema, rojo, gris-azul) y vanos oscuros; marquesina en quilla
    con borde dorado de focos; franja de 7 ventanitas de medio punto (8.5–11 m); pantalla de 9.5 × 4.7 m (14.3–19 m) cuyo tercio izquierdo son dos carteles fijos; remate almenado."""
    u1 = u0 + w; c = u0 + w / 2; bw = w / 3; H = [(u0 + (i + .5) * bw, 2.6, 0, 3.2, 'apuntado') for i in range(3)]
    M.panel_arco(u0, u1, 0, hb, d, 1., 'al_cafe', H, 'al_cafe', 24)
    for cu, ww, zb, hs, _ in H: dovelas(M, cu, ww, hs, d - .06); M.rect(cu - 1.3, cu + 1.3, 0, 5.2, d + 1., 'negro')
    A = [(c + x, 2.7 + z) for x, z in herradura(3.5, 3.5, .8, 2.8, 24)]; B = [(c + x, 2.6 + z) for x, z in herradura(3.9, 3.9, .9, 3.1, 24)]      # marquesina en quilla
    M.cara([(x, d - .7, z) for x, z in A], 'al_tablero', (0, -1, 0)); cinta(M, A, B, d - .72, 'al_laton'); canto(M, B, d - .72, d, 'al_tablero', c, 4., False)
    M.cara([(c - 1.95, d - .72, 2.6), (c + 1.95, d - .72, 2.6), (c + 1.95, d, 2.6), (c - 1.95, d, 2.6)], 'al_tablero', (0, 0, -1))
    M.b = getattr(M, 'b', []) + [((xa + xb) / 2, d - .76, (za + zb) / 2) for (xa, za), (xb, zb) in zip(A, B)]
    cornisa(M, u0, u1, hb, d, .3, .35, 'al_cafe'); M.rect(u0, u1, hb, h, d + .2, 'al_durazno')
    M.rect(u0 + .3, u1 - .3, 8.45, 11.2, d + .19, 'al_cafe')                                 # franja de 7 ventanitas
    for i in range(7):
        cu = u0 + .3 + (i + .5) * (w - .6) / 7; P = [(cu + x, 8.7 + z) for x, z in arco_pts(.9, 1.35, 'medio', 10)]
        M.cara([(cu - .45, d + .17, 8.7)] + [(x, d + .17, z) for x, z in P] + [(cu + .45, d + .17, 8.7)], 'vidrio_oscuro', (0, -1, 0)); M.arquivolta(cu, .9, 8.7, 1.35, 'medio', d + .19, 'al_durazno', .1, .04, 10)
    M.caja(u0, d - .12, 14.15, u1, d + .2, 19.15, 'negro', 'Y')                              # pantalla; el tercio izquierdo, dos carteles fijos
    M.rect(u0 + .15, u0 + 1.6, 14.3, 19., d - .13, 'al_cartel1'); M.rect(u0 + 1.7, u0 + 3.15, 14.3, 19., d - .13, 'al_cartel2'); M.rect(u0 + 3.25, u1 - .15, 14.3, 19., d - .13, 'pantalla', uv=True)
    for i in range(7): x = u0 + (i + .5) * w / 7; M.caja(x - .2, d + .08, 19.75, x + .2, d + .2, 20.15, 'al_cafe', 'Y')      # tachones cuadrados
    for s, u in ((1, u0), (-1, u1)): M.cara([(u, d + .18, 19.2), (u + s * 1.1, d + .18, 19.2), (u + s * .7, d + .18, 20.2), (u + s * .25, d + .18, 21.), (u, d + .18, 21.)], 'ladrillo', (0, -1, 0))     # aplanado caído
    almenas(M, u0, u1, h, d + .2, 'al_durazno', 1.2, 1.)
    for u, n in ((u0, -1), (u1, 1)): M.cara([(u, d, 0), (u, 8., 0), (u, 8., hb), (u, d, hb)], 'al_cafe', (n, 0, 0)); M.cara([(u, d + .2, hb), (u, 8., hb), (u, 8., h), (u, d + .2, h)], 'al_durazno', (n, 0, 0))
    M.cara([(u0, d + .2, h), (u1, d + .2, h), (u1, 8., h), (u0, 8., h)], 'al_durazno', (0, 0, 1))
    return c


# ---------------------------------------------------------------- torre de cúpula verde
def torre_verde(M, u0, w=7.3, d=-2.5, h=22.):
    """Torre de cúpula verde (7.3 × 22 m): sin almenas ni tambor. Base café con arco; dos ventanas de celosía (9.2–12.8); recuadro de celosía crema de 5.5 m (13.5–19.5)
    con arco de quilla de celosía rojiza; friso de arquitos ciegos (20.5–22) y cornisa. Cúpula casi semiesférica (Ø 7, flecha 3.6) verde celadón con banda dorada y aguja dorada."""
    c = w / 2
    def cara(frente):
        F = Malla()
        if frente:
            F.panel_arco(0, w, 0, 8., 0, .8, 'al_cafe', [(c, 2.6, 0, 3.2, 'apuntado')], 'al_cafe', 24); dovelas(F, c, 2.6, 3.2, -.06); F.rect(c - 1.3, c + 1.3, 0, 5.2, .8, 'negro')
        else: F.rect(0, w, 0, 8., 0, 'al_cafe')
        F.rect(0, w, 8., h, 0, 'al_crema'); cornisa(F, -.05, w + .05, 8., 0, .25, .3, 'al_crema')
        for s in (-1, 1): F.caja(c + s * 1.6 - .85, -.05, 9.1, c + s * 1.6 + .85, 0, 12.9, 'al_durazno', 'Y'); F.rect(c + s * 1.6 - .7, c + s * 1.6 + .7, 9.25, 12.75, -.06, 'al_celosia_osc')
        F.caja(c - 2.9, -.06, 13.35, c + 2.9, 0, 19.65, 'al_durazno', 'Y'); F.rect(c - 2.75, c + 2.75, 13.5, 19.5, -.07, 'al_celosia')
        A = [(c + x, 14.1 + z) for x, z in arco_pts(3.2, 1.6, 'quilla', 20)]
        F.cara([(c - 1.6, -.09, 14.1)] + [(x, -.09, z) for x, z in A] + [(c + 1.6, -.09, 14.1)], 'al_celosia_roja', (0, -1, 0)); F.arquivolta(c, 3.2, 14.1, 1.6, 'quilla', -.07, 'al_crema', .22, .06, 20)
        for i in range(9):                                                                 # friso de arquitos ciegos
            cu = (i + .5) * w / 9; P = [(cu + x, 20.75 + z) for x, z in arco_pts(.5, .45, 'medio', 8)]
            F.cara([(cu - .25, -.02, 20.75)] + [(x, -.02, z) for x, z in P] + [(cu + .25, -.02, 20.75)], 'al_durazno_osc', (0, -1, 0))
        F.caja(-.03, -.05, 20.4, w + .03, 0, 20.52, 'al_durazno', 'Y'); cornisa(F, -.1, w + .1, h, 0, .4, .35, 'al_crema'); return F
    M.une(cara(True), Matrix.Translation((u0, d, 0))); M.une(cara(False), Matrix.Translation((u0 + w, d, 0)) @ Matrix.Rotation(math.pi / 2, 4, 'Z')); M.une(cara(False), Matrix.Translation((u0, d + w, 0)) @ Matrix.Rotation(-math.pi / 2, 4, 'Z'))
    M.rect(u0, u0 + w, 0, h, d + w, 'al_crema', (0, 1, 0)); M.cara([(u0, d, h + .35), (u0 + w, d, h + .35), (u0 + w, d + w, h + .35), (u0, d + w, h + .35)], 'al_crema', (0, 0, 1))
    D = [(3.5 * math.cos(i / 18 * math.pi / 2), h + .35 + 3.6 * math.sin(i / 18 * math.pi / 2)) for i in range(19)]; cu, cd = u0 + c, d + c
    M.torno(D[:3], cu, cd, 'al_verde', 40); M.torno(D[2:7], cu, cd, 'oro_viejo', 40); M.torno(D[6:], cu, cd, 'al_verde', 40)
    M.torno([(.0, 0), (.28, 0), (.1, .25), (.2, .45), (.05, .7), (.0, 1.6)], cu, cd, 'oro', 8, z0=h + 3.9)


# ---------------------------------------------------------------- tramo sur y jardín
def muro_sur(M, u0, u1, d=3., h=9.5):
    """Tramo sur, detrás del jardín y la roca: muro crema de 9.5 m con arcos apuntados ciegos sobre columnas delgadas, celosía y estrellas de 8 puntas. No hay galería de tiendas."""
    nb = max(1, round((u1 - u0) / 5.2)); bw = (u1 - u0) / nb; a = (bw - 1.4) / 2; H = [(u0 + (i + .5) * bw, 2 * a, 0, 4.2, 'apuntado') for i in range(nb)]
    M.panel_arco(u0, u1, 0, h, d, .3, 'al_crema', H, 'al_crema', 16)
    for cu, ww, zb, hs, _ in H:
        M.rect(cu - a, cu + a, 0, 7.2, d + .3, 'al_celosia'); M.arquivolta(cu, ww, 0, hs, 'apuntado', d, 'al_durazno', .2, .06, 16)
        for s in (-1, 1): columna(M, cu + s * (a + .02), d - .16, 0, 4.2, .12, 'al_crema', 'al_crema', 8)
    for i in range(nb + 1):
        cu = u0 + i * bw
        for g in (0, math.pi / 4): M.cara([(cu + .42 * math.cos(g + k * math.pi / 2), d - .03, 7.9 + .42 * math.sin(g + k * math.pi / 2)) for k in range(4)], 'al_terracota', (0, -1, 0))
    cornisa(M, u0, u1, h, d, .3, .35, 'al_crema')
    M.cara([(u0, d, h + .35), (u1, d, h + .35), (u1, d + 8., h + .35), (u0, d + 8., h + .35)], 'al_durazno', (0, 0, 1)); M.cara([(u1, d, 0), (u1, d + 8., 0), (u1, d + 8., h + .35), (u1, d, h + .35)], 'al_crema', (1, 0, 0))


# ---------------------------------------------------------------- hotel
def hotel_cara(L, H, vidrio=None, banda=None):
    """Cara de la losa del hotel (local: x de 0 a L, frente en y=0). Módulo de 7.3 m: dos ranuras de vidrio de 1.1 m separadas 1.4 m y machón crema de 3.7 m con raya beige;
    ranuras cortadas con banda crema cada 2 pisos; cornisa con ménsulas al 78 % de la altura y encima ranuras pareadas con arco apuntado y medallones azul cobalto
    (o banda corrida de vidrio en el tramo `banda`); `vidrio` = tramo de vidrio oscuro a toda altura."""
    F = Malla(); zc = H * .78; g0, g1 = vidrio or (L + 9., L + 9.); b0, b1 = banda or (L + 9., L + 9.)
    F.rect(0, L, 0, zc, 0, 'al_hotel'); F.rect(0, L, zc, H, 0, 'al_hotel_alto'); x = 0.
    while x + 7.3 <= L + .01:
        m = x + 3.65
        if not (g0 - .1 < m < g1 + .1):
            for xs in (x + .5, x + 3.):
                z = 13.
                while z < zc - 4.: F.rect(xs, xs + 1.1, z + .9, min(z + 6.1, zc - 1.6), -.05, 'al_hotel_vidrio'); z += 6.1
                if not (b0 < m < b1):
                    F.rect(xs, xs + 1.1, zc + 2.6, H - 8.6, -.05, 'al_hotel_vidrio'); F.cara([(xs, -.05, H - 8.6), (xs + 1.1, -.05, H - 8.6), (xs + .55, -.05, H - 7.3)], 'al_hotel_vidrio', (0, -1, 0))
            F.rect(x + 5.7, x + 6.2, 13., zc - 1.4, -.03, 'al_hotel_beige')
            if not (b0 < m < b1): F.cara([(x + 2.3, -.05, H - 5.6), (x + 2.75, -.05, H - 5.), (x + 2.3, -.05, H - 4.4), (x + 1.85, -.05, H - 5.)], 'al_cobalto', (0, -1, 0)); F.cara([(x + 5.95, -.05, H - 5.6), (x + 6.4, -.05, H - 5.), (x + 5.95, -.05, H - 4.4), (x + 5.5, -.05, H - 5.)], 'al_cobalto', (0, -1, 0))
        x += 7.3
    if banda:
        F.rect(b0, b1, zc + 3.5, H - 6.5, -.05, 'al_hotel_vidrio'); x = b0
        while x <= b1 + .01: F.rect(x - .3, x + .3, zc + 3.5, H - 6.5, -.07, 'al_hotel_alto'); x += 7.3
    if vidrio:
        F.rect(g0, g1, 8., H - 2.5, -.06, 'al_hotel_vidrio'); z = 11.05
        while z < H - 3.: F.rect(g0, g1, z, z + .1, -.08, 'al_hotel_marco'); z += 3.05
    F.caja(-.3, -1.1, zc, L + .3, 0, zc + 1.2, 'al_hotel_alto'); x = .4
    while x < L: F.caja(x - .25, -.85, zc - 1.3, x + .25, 0, zc, 'al_hotel'); x += 3.65
    F.caja(-.3, -.6, H - 1.6, L + .3, 0, H, 'al_hotel_alto')
    return F


def ala_baja(F, x, r=8.8, largo=30., h=68.):
    """Ala baja pegada a la losa, con su extremo redondo (el «cilindro» que se ve tras la torre de entrada): retícula de ventanas cuadradas en 28 tramos,
    dos pisos de arcos apuntados entre dos cornisas anulares y tapa lisa; tope a ~55 % de la losa."""
    F.caja(x - r, -largo, 0, x + r, 0, h, 'al_hotel', 'zY')
    for s in (-1, 1):
        y = -largo + 9.
        while y < -2.:
            z = 13.
            while z < h - 4.: F.cara([(x + s * (r + .03), y, z), (x + s * (r + .03), y + 1.3, z), (x + s * (r + .03), y + 1.3, z + 1.5), (x + s * (r + .03), y, z + 1.5)], 'al_hotel_vidrio', (s, 0, 0)); z += 3.05
            y += 3.6
    F.torno([(r, 0), (r, h - 10.), (r + .45, h - 9.8), (r + .45, h - 9.1), (r, h - 8.9), (r, h - 3.2), (r + .55, h - 3.), (r + .55, h - 2.2), (r, h - 2.), (r, h + 3.), (0.0, h + 3.)], x, -largo, 'al_hotel', 56)
    for k in range(28):
        a = k * 2 * math.pi / 28
        if math.sin(a) > .45: continue
        cx, cy = x + (r + .04) * math.cos(a), -largo + (r + .04) * math.sin(a); tx, ty = -math.sin(a) * .58, math.cos(a) * .58; n = (math.cos(a), math.sin(a), 0); z = 13.
        while z < h - 11.5: F.cara([(cx - tx, cy - ty, z), (cx + tx, cy + ty, z), (cx + tx, cy + ty, z + 1.6), (cx - tx, cy - ty, z + 1.6)], 'al_hotel_vidrio', n); z += 3.05
        F.cara([(cx - tx, cy - ty, h - 8.4), (cx + tx, cy + ty, h - 8.4), (cx + tx, cy + ty, h - 4.6), (cx, cy, h - 3.6), (cx - tx, cy - ty, h - 4.6)], 'al_hotel_vidrio', n)


def hotel(M, H=122., d=118.):
    """La torre del hotel, lejos (cara de la losa a 118 m del frente): losa en chevrón con el vértice de vidrio oscuro hacia el Strip, y dos alas bajas de extremo redondo.
    De noche el muro va bañado en luz dorada (material que emite) y las ventanas quedan oscuras. Planta y número de pisos son interpretación (el informe no los pudo determinar)."""
    for T, L, vid, ban, xb in ((Matrix.Translation((0, d, 0)), 127., (116., 127.), (2., 58.), 52.5), (Matrix.Translation((127., d, 0)) @ Matrix.Rotation(math.radians(24.), 4, 'Z'), 80., (0., 7.3), (44., 78.), 34.)):
        F = hotel_cara(L, H, vid, ban); F.caja(0, 0, 0, L, 28., H, 'al_hotel', 'yzZ'); F.cara([(0, 0, H), (L, 0, H), (L, 28., H), (0, 28., H)], 'concreto', (0, 0, 1))
        F.caja(L * .3, 6., H, L * .62, 22., H + 5., 'al_hotel', 'z'); ala_baja(F, xb); M.une(F, T)


# ---------------------------------------------------------------- plaza
def poste(M, u, d, h=14.):
    """Poste rojo óxido de ~14 m con dos reflectores, de los que bañan la fachada."""
    M.torno([(.2, 0), (.2, .5), (.13, .62), (.1, h)], u, d, 'al_poste', 10); M.caja(u - .85, d - .05, h - .55, u + .85, d + .05, h - .43, 'al_poste')
    for s in (-.65, .65): M.caja(u + s - .2, d - .05, h - 1., u + s + .2, d + .32, h - .58, 'al_poste'); M.rect(u + s - .16, u + s + .16, h - .96, h - .62, d + .325, 'al_reflector', (0, 1, 0))


def plaza(u0, u1, T, rnd, escaleras, rampa, d0=-14., d1=-8., fondo=6.):
    """Plaza elevada HP: escalinatas angostas en dos tramos con descanso y pasamanos; rampa larga con barandal negro; entre ellas, terrazas de piedra blanca
    con flores rosas y blancas bajas en tiras continuas. Macetones blancos al pie de las escaleras y pedestales con esfera arriba."""
    M = Malla(); M.caja(u0, d1, 0, u1, fondo, HP, 'adoquin', 'z'); M.caja(u0, d1 - .05, HP - .25, u1, d1, HP + .03, 'piedra', 'Y')
    ns = 16; ch = HP / ns; hu = (d1 - d0 - 1.2) / ns; cortes = []
    for a, b in escaleras:
        cortes.append((a, b))
        for i in range(ns): M.caja(a, d0 + i * hu + (1.2 if i >= ns // 2 else 0), 0, b, d1, (i + 1) * ch, 'piedra_gris', 'zY')
        for x in (a + .06, (a + b) / 2, b - .06):                                            # pasamanos
            M.cara([(x - .03, d0, .95), (x + .03, d0, .95), (x + .03, d1, HP + .95), (x - .03, d1, HP + .95)], 'hierro', (0, -1, 1))
            for i in range(0, ns + 1, 4): dd = d0 + i * (d1 - d0) / ns; M.caja(x - .03, dd - .03, 0, x + .03, dd + .03, i * ch + .95, 'hierro', 'z')
        for x in (a - 1.3, b + 1.3):                                                         # macetón cilíndrico blanco al pie y pedestal con esfera arriba
            M.torno([(.5, 0), (.65, .15), (.65, 1.1), (.58, 1.2), (.0, 1.2)], x, d0 - .9, 'al_blanco', 16); M.torno([(.0, 1.15), (.5, 1.3), (.42, 1.75), (.0, 1.95)], x, d0 - .9, 'seto', 10)
        for x in (a - .5, b + .5): M.caja(x - .4, d1 - .1, HP, x + .4, d1 + .7, HP + 1., 'piedra', 'z'); M.torno([(.0, 0), (.25, .05), (.35, .35), (.25, .65), (.0, .7)], x, d1 + .3, 'al_blanco', 12, z0=HP + 1.)
    ra, rb, rw = rampa; cortes.append((ra - 2., ra))                                         # rampa: baja hacia el sur pegada a la banqueta
    M.caja(ra - 2., d0, 0, ra, d1, HP, 'piedra', 'z'); M.cara([(ra, d0, HP), (rb, d0, 0), (rb, d0 + rw, 0), (ra, d0 + rw, HP)], 'banqueta', (0, 0, 1)); M.cara([(ra, d0, 0), (rb, d0, 0), (ra, d0, HP)], 'piedra', (0, -1, 0))
    for dd in (d0 + .04, d0 + rw - .04):
        M.cara([(ra - 2., dd, HP + 1.), (rb, dd, 1.), (rb, dd, .94), (ra - 2., dd, HP + .94)], 'hierro', (0, -1, 0)); M.cara([(ra - 2., dd, HP + 1.), (rb, dd, 1.), (rb, dd, .94), (ra - 2., dd, HP + .94)], 'hierro', (0, 1, 0)); x = ra - 2.
        while x <= rb: z = HP * min(1., (rb - x) / (rb - ra)); M.caja(x - .025, dd - .025, z, x + .025, dd + .025, z + .97, 'hierro', 'zZ'); x += 1.25
    cortes.sort(); tramos = []; u = u0
    for a, b in cortes:
        if a - u > 1.: tramos.append((u, a))
        u = max(u, b)
    if u1 - u > 1.: tramos.append((u, u1))
    for a, b in tramos:                                                                      # terrazas
        da0 = d0 + (rw if a >= ra - .1 else 0.); pr = (d1 - da0) / 3
        for k in range(3):
            da, db = da0 + k * pr, da0 + (k + 1) * pr; z = HP * (k + 1) / 3
            M.caja(a, da, 0, b, d1, z, 'piedra', 'zY'); M.caja(a - .04, da - .05, z - .1, b + .04, da + .2, z + .03, 'al_blanco'); M.caja(a + .25, da + .25, z - .02, b - .25, db - (.0 if k < 2 else .3), z + .03, 'tierra', 'z')
            for j, col in enumerate(('flor_rosa', 'flor_blanca', 'flor_rosa') if k != 1 else ('flor_blanca', 'flor_rosa', 'flor_blanca')):      # tiras continuas de flores bajas
                w = (db - da - .9) / 3; M.caja(a + .45, da + .4 + j * w, z + .02, b - .45, da + .4 + (j + .8) * w, z + .2, col if j != 1 or k != 2 else 'al_pasto', 'z')
    return M.obj('aladdin_plaza', T)


def jardin_sur(u0, u1, T, rnd):
    """De la torre verde al macizo del anuncio: jardín a nivel de banqueta con roca arenisca. El detalle a nivel de piso no se ve en las fotos: va sobrio."""
    from jardin import roca
    G = Malla(); G.caja(u0 + .3, -15., 0, u1, 2.9, .4, 'piedra', 'z'); G.caja(u0 + .6, -14.7, .3, u1 - .3, 2.9, .45, 'al_pasto', 'z')
    for cu, cd, wu, wd, h in ((u0 + 7., -4.5, 12., 10., 5.5), (u0 + 19., -6.5, 15., 12., 7.5), (u0 + 30., -3., 10., 8., 4.5)): roca(G, cu, cd, wd, wu, h, rnd, n=22)
    for a, b in ((u0 + 2., u0 + 12.), (u0 + 26., u0 + 40.), (u1 - 14., u1 - 2.)):
        G.caja(a, -14.3, .42, b, -13.3, .62, 'flor_rosa', 'z'); G.caja(a, -13.1, .42, b, -12.3, .6, 'flor_blanca', 'z')
    return G.obj('aladdin_jardin', T)


def aladdin(T, semilla=7):
    """Arma el frente como en las fotos de 2000–2005 (Wikimedia Commons: 'CASSINO-ALADIM.JPG' y 'Desert Passage (2141561504).jpg').
    T = marco de fachada a nivel de banqueta. Devuelve (objetos, luces, [(punto, 'D' datilera sin foquitos | 'A' palma baja, escala)])."""
    rnd = random.Random(semilla); M = Malla(); luces = []; rotulos = []; T2 = T @ Matrix.Translation((0, 0, HP))
    from base import MAT, TEX, imagen, focos_malla
    if 'pantalla' not in MAT:
        import os; from jardin import pantalla_png; imagen('pantalla', pantalla_png(os.path.join(TEX, '..', 'gen', 'pantalla_aladdin.png')), 2.)
    from piezas import hay; F, E = hay('alpuerta'), hay('alcasino'); ug, uc = 26.25, 55.75     # piezas de Meshy: reemplazan la puerta con sus tiendas y la entrada del casino
    ala_norte(M, 0., 9. if F else 17., 1., rotulos)                                                      # (su último tramo queda detrás del torreón)
    if not F: torreon(M, 14.5, -.3); ug = puerta_desierto(M, 17.); tiendas(M, 35.5, rotulos)
    if not E: alminar(M, 48.25, .2); uc = entrada_casino(M, 51.); torre_verde(M, 60.5)
    muro_sur(M, 68., 150.)
    if F and E: M.caja(0., 41.5, 0, 70., 112., 12., 'al_durazno', 'z'); M.caja(0., 13., 0, 9., 41.5, 12., 'al_durazno', 'z'); M.caja(66.5, 10., 0, 150., 112., 12., 'al_durazno', 'z')     # deja libre la sala de juego (salas.py)
    else: M.caja(0., 6., 0, 150., 112., 12., 'al_durazno', 'z')                                 # el cuerpo del casino entre el frente y el hotel
    for u, d in ((20.6, -5.), (23.1, -7.), (36.6, -5.5), (41.9, -5.5)): poste(M, u, d)      # postes rojo óxido de 14 m: dos frente al arco y dos frente a las tiendas
    objs = [M.obj('aladdin_fachada', T2)]
    if not hay('alhotel'): Hh = Malla(); hotel(Hh); objs.append(Hh.obj('aladdin_hotel', T2))
    b = getattr(M, 'b', [])
    if b: objs.append(focos_malla(b, .05, 'foquito', 'aladdin_foquitos', T2))
    import bpy
    if not F:
        o = texto('DESERT PASSAGE', 'aladin.ttf', 2., 'al_bronce', T2 @ Matrix.Translation((ug, -.03, 19.2)), .1, 'aladdin_letrero'); bpy.context.view_layer.update()
        if o.dimensions.x > .1: o.matrix_world = o.matrix_world @ Matrix.Scale(9.7 / o.dimensions.x, 4)     # 9.7 m de largo, letras de ~1.45 m
        objs.append(o)
        objs.append(texto('DESERT PASSAGE SHOPS', 'aladin.ttf', .62, 'al_letra_oro', T2 @ Matrix.Translation((ug, 1.48, 5.5)), .03, 'aladdin_tiendas1'))
        objs.append(texto('ENTRANCE', 'aladin.ttf', .72, 'al_letra_oro', T2 @ Matrix.Translation((ug, 1.48, 4.68)), .03, 'aladdin_tiendas2'))
        objs.append(texto('BOUTIQUE', 'cinzel.ttf', .36, 'al_bronce', T2 @ Matrix.Translation((14.5, -4.28, 7.42)), .03, 'aladdin_rotulo_torreon'))
    if not E:
        objs.append(texto('CASINO', 'cinzel.ttf', .42, 'al_letra_oro', T2 @ Matrix.Translation((uc, -1.73, 4.02)), .03, 'aladdin_casino1'))
        objs.append(texto('ENTRANCE', 'cinzel.ttf', .36, 'al_letra_oro', T2 @ Matrix.Translation((uc, -1.73, 3.45)), .03, 'aladdin_casino2'))
    for i, (t, c, d, z, al) in enumerate(rotulos): objs.append(texto(t, 'cinzel.ttf', al, 'al_bronce', T2 @ Matrix.Translation((c, d, z)), .03, f'aladdin_rotulo{i}'))
    objs.append(plaza(0., 68., T, rnd, [(8.5, 14.5), (ug - 2.5, ug + 2.5)], (40., 64., 1.7))); objs.append(jardin_sur(68., 150., T, rnd))
    # luz de noche (interpretación: el informe no pudo determinar la luz nocturna del frente bajo): baño parejo a 4000 K desde lo alto, más los reflectores de los postes; nada desde el piso
    P = lambda u, d, z: (T2 @ Matrix.Translation((u, d, z))).translation
    for u in (16., 52.): luces.append((P(u, -46., 44.), kelvin(4000), 17000., 1.5, P(u, 0., 11.), 58.))
    for u, d, m in ((20.6, -5., (22., 0., 15.)), (23.1, -7., (27., 0., 9.)), (36.6, -5.5, (38.5, -2., 5.)), (41.9, -5.5, (42., -2., 5.))): luces.append((P(u, d + .5, 13.2), kelvin(4000), 500. if u < 30 else 140., .3, P(*m), 110.))
    luces.append((P(ug, 2.2, 5.9), kelvin(3500), 260., .6)); luces.append((P(uc, -2.4, 6.2), kelvin(3200), 160., .3, P(uc, -1.5, 3.5), 100.))
    Lo = []
    for i, l in enumerate(luces):
        if len(l) == 4: Lo.append(foco(f'aladdin_luz{i}', l[0], l[1], l[2], l[3]))
        else: Lo.append(foco(f'aladdin_reflector{i}', l[0], l[1], l[2], l[3], 'SPOT', l[4], l[5]))
    Q = lambda u, d, z: (T @ Matrix.Translation((u, d, z))).translation
    pal = [(Q(ug - 3.4, -9., HP), 'D', 1.), (Q(ug + 3.4, -9., HP), 'D', 1.05), (Q(5., -9.2, HP), 'D', .95), (Q(17.5, -9.2, HP), 'D', 1.), (Q(33.5, -9.2, HP), 'D', .95), (Q(47., -9., HP), 'D', 1.05), (Q(57., -9., HP), 'D', 1.)]
    pal += [(Q(u, d, .4), 'D', e) for u, d, e in ((72., -9., 1.), (79., -12., .9), (86., -3., 1.05), (93., -11., 1.), (100., -8., .92), (136., -9., 1.), (143., -12., .95), (147., -4., 1.05))]
    pal += [(Q(u, d, z), 'A', e) for u, d, z, e in ((3., -12.8, HP / 3, .2), (20., -12.8, HP / 3, .18), (31., -11., HP * 2 / 3, .2), (50., -11.5, HP / 3, .2), (60., -11.5, HP / 3, .17), (70., -13., .4, .22), (83., -13.5, .4, .2), (96., -13., .4, .24), (139., -13., .4, .22))]
    return objs, Lo, pal
