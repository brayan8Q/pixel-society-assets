"""Frente del Aladdin sobre el Strip (2000–2007): la galería morisca del Desert Passage.

Dos alas de arcadas con tiendas, un portal central con arco gigante y minaretes, y un pabellón con cúpula en cada punta.
Todo en el marco de fachada (u a lo largo, d hacia adentro, z arriba); mide 150 m de largo.
"""
import math, random
from mathutils import Matrix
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


def ala(M, u0, nb, luces, rotulos, T, rnd, bw=6.):
    """Ala de arcadas: planta baja en galería abierta con tiendas, planta alta con ventanas de celosía, cornisa y almenas."""
    u1 = u0 + nb * bw; Z1, Z2 = 7.0, 12.6; DG = 3.4; DT = 8.2
    cen = [u0 + (i + .5) * bw for i in range(nb)]
    # planta baja: arcada al frente
    M.panel_arco(u0, u1, 0, Z1, 0, .8, 'estuco', [(c, 4.3, 0, 3.3, 'quilla') for c in cen], 'estuco_claro', 20)
    M.panel_arco(u0, u1, 0, Z1, .8, 0, 'estuco_claro', [(c, 4.3, 0, 3.3, 'quilla') for c in cen], None, 20, frente=(0, 1, 0))     # cara del muro hacia la galería
    for c in cen:
        M.arquivolta(c, 4.3, 0, 3.3, 'quilla', 0, 'marmol', .28, .09, 20)
    for i in range(nb + 1):                                                # pilares con columna adosada y zócalo
        p = u0 + i * bw
        M.caja(p - .95, -.12, 0, p + .95, 0, .7, 'marmol'); columna(M, p, -.34, .0, 3.3, .2, 'marmol', 'oro_viejo', 14)
        M.caja(p - .12, -.07, 3.4, p + .12, 0, Z1, 'estuco_rosa')
    # galería: piso, plafón, fondo con vitrinas
    M.cara([(u0, 0, .01), (u1, 0, .01), (u1, DG, .01), (u0, DG, .01)], 'adoquin', (0, 0, 1))
    M.cara([(u0, .8, Z1 - .05), (u1, .8, Z1 - .05), (u1, DG, Z1 - .05), (u0, DG, Z1 - .05)], 'estuco_claro', (0, 0, -1))
    M.panel_arco(u0, u1, 0, Z1, DG, .25, 'estuco_ocre', [(c, 4.8, 0, 3.8, 'recto') for c in cen], 'madera')
    for i, c in enumerate(cen):
        puerta(M, c, DG, 4.8, 3.8)
        tienda(M, c - 2.9, c + 2.9, DG + .25, DT, 4.6, rnd)
        M.caja(c - 2.3, DG - .1, 4.1, c + 2.3, DG, 4.9, 'madera'); rotulos.append((rnd.choice(ROTULOS), c, DG - .12, 4.3))
        farol(M, c, 1.9, 5.0, luces, T)
        luces.append(((T @ Matrix.Translation((c, DG + 2.2, 4.3))).translation, kelvin(3300), 260., .5))
    # entrepiso
    cornisa(M, u0, u1, Z1, 0, .35, .4); M.caja(u0, -.04, Z1 + .4, u1, 0, Z1 + .75, 'azulejo', 'Y')
    # planta alta: dos ventanas apuntadas por tramo, celosía y balcón en tramos alternos
    H = []
    for c in cen: H += [(c - 1.15, 1.15, 8.6, 2.0, 'apuntado'), (c + 1.15, 1.15, 8.6, 2.0, 'apuntado')]
    M.panel_arco(u0, u1, Z1 + .4, Z2, 0, .4, 'estuco', H, 'estuco_claro', 12)
    for i, c in enumerate(cen):
        for s in (-1.15, 1.15):
            M.arquivolta(c + s, 1.15, 8.6, 2.0, 'apuntado', 0, 'marmol', .14, .05, 12)
            celosia(M, c + s, 8.6, 1.15, 3.3, .2)
            M.rect(c + s - .6, c + s + .6, 8.6, 12., .42, 'ventana' if rnd.random() < .7 else 'negro')
            M.caja(c + s - .7, -.12, 8.45, c + s + .7, 0, 8.6, 'marmol')
        if i % 2 == 0:
            M.caja(c - 2.1, -.95, 8.25, c + 2.1, 0, 8.45, 'marmol'); barandal(M, c - 2.1, c + 2.1, -.95, 8.45)
            for s in (-1.9, 1.7): M.prisma([(0, 7.75), (-.8, 8.25), (0, 8.25)], c + s, c + s + .2, 'marmol')
        else:
            M.caja(c - .5, -.06, 9., c + .5, 0, 11.2, 'azulejo', 'Y')                 # panel decorativo entre ventanas
            M.torno([(.0, 0), (.32, 0), (.32, .04), (.0, .04)], c, -.06, 'oro_viejo', 8, z0=10.1, ey=.2, suave=False)
    cornisa(M, u0, u1, Z2, 0, .55, .6); almenas(M, u0, u1, Z2 + .6, -.3)
    # cuerpo del edificio (cierra por atrás y por arriba)
    M.caja(u0, .42, Z1, u1, 46, Z2 + .6, 'estuco', 'yz'); M.caja(u0, DT, 0, u1, 46, Z1, 'estuco', 'yzZ')
    return u1


def pabellon(M, u0, w, luces, T, rnd, h=17.5, sale=1.6, rc=5.4):
    """Pabellón de esquina: cuerpo saliente con tres arcos, tambor octogonal y cúpula dorada de bulbo."""
    u1 = u0 + w; d = -sale; c = (u0 + u1) / 2; bw = w / 3
    M.panel_arco(u0, u1, 0, 8.2, d, 1., 'estuco', [(u0 + (i + .5) * bw, bw - 1.6, 0, 3.8, 'quilla') for i in range(3)], 'estuco_claro', 20)
    for i in range(3):
        cu = u0 + (i + .5) * bw; M.arquivolta(cu, bw - 1.6, 0, 3.8, 'quilla', d, 'marmol', .3, .1, 20)
        M.rect(cu - bw / 2 + .7, cu + bw / 2 - .7, 0, 7.6, d + 1.3, 'vidrio'); M.rect(cu - bw / 2 + .6, cu + bw / 2 - .6, 0, 7.8, d + 3.5, 'interior')
        for x in (-1.2, 0, 1.2): M.caja(cu + x - .03, d + 1.26, 0, cu + x + .03, d + 1.34, 7.6, 'bronce')
        M.caja(cu - bw / 2 + .7, d + 1.26, 2.7, cu + bw / 2 - .7, d + 1.34, 2.78, 'bronce')
        farol(M, cu, d + .5, 5.6, luces, T, 240.)
    for i in range(4): columna(M, u0 + i * bw, d - .3, 0, 3.8, .26, 'marmol', 'oro_viejo', 14)
    cornisa(M, u0 - .1, u1 + .1, 8.2, d, .4, .45); M.caja(u0, d - .04, 8.65, u1, d, 9.1, 'estuco_rosa', 'Y')
    H = [(u0 + (i + .5) * w / 5, 1.3, 10.2, 2.6, 'apuntado') for i in range(5)]
    M.panel_arco(u0, u1, 8.65, h, d, .45, 'estuco', H, 'estuco_claro', 12)
    for cu, ww, zb, hs, _ in H:
        M.arquivolta(cu, ww, zb, hs, 'apuntado', d, 'marmol', .15, .06, 12); celosia(M, cu, zb, ww, 4., d + .22); M.rect(cu - .7, cu + .7, zb, zb + 4.2, d + .47, 'ventana')
        M.caja(cu - .8, d - .12, zb - .15, cu + .8, d, zb, 'marmol')
    cornisa(M, u0 - .1, u1 + .1, h, d, .6, .7); almenas(M, u0, u1, h + .7, d - .3, paso=1.4, alto=1.2)
    # costados y cuerpo
    for u, n in ((u0, -1), (u1, 1)):
        M.cara([(u, d, 0), (u, 2, 0), (u, 2, h + .7), (u, d, h + .7)], 'estuco', (n, 0, 0))
    M.caja(u0, d + .47, 8.2, u1, 30, h + .7, 'estuco', 'yz'); M.caja(u0, d + 3.5, 0, u1, 30, 8.2, 'estuco', 'yzZ')
    M.cara([(u0, d + 1., 8.15), (u1, d + 1., 8.15), (u1, d + 3.5, 8.15), (u0, d + 3.5, 8.15)], 'estuco_claro', (0, 0, -1))
    # tambor y cúpula
    cd = d + w * .45; z = h + .7
    M.torno([(rc + .5, 0), (rc + .5, .6), (rc, .6), (rc, 3.2), (rc + .35, 3.3), (rc + .35, 3.7), (rc - .2, 3.7)], c, cd, 'estuco_claro', 8, a0=math.pi / 8, a1=2 * math.pi + math.pi / 8, z0=z, suave=False)
    for k in range(8):
        a = math.pi / 8 + (k + .5) * math.pi / 4; rr = (rc + .02) * math.cos(math.pi / 8)
        x, y = c + rr * math.cos(a), cd + rr * math.sin(a); tx, ty = -math.sin(a), math.cos(a)
        M.cara([(x - tx * .7, y - ty * .7, z + 1.), (x + tx * .7, y + ty * .7, z + 1.), (x + tx * .7, y + ty * .7, z + 2.8), (x - tx * .7, y - ty * .7, z + 2.8)], 'ventana', (math.cos(a), math.sin(a), 0))
    cupula(M, c, cd, z + 3.7, rc - .25, 'oro', 'bulbo', 32, 'oro')
    return u1


def minarete(M, cu, cd, luces, T, h=25., r=1.5):
    M.torno([(r + .25, 0), (r + .25, 1.2), (r, 1.4), (r * .92, h - 4.)], cu, cd, 'estuco', 8, z0=0, suave=False)
    M.torno([(r * .92, 0), (r + .7, .5), (r + .7, .7), (r + .55, .7)], cu, cd, 'marmol', 8, z0=h - 4., suave=False)           # balcón del almuédano
    for k in range(8):
        a = (k + .5) * math.pi / 4; M.caja(cu + (r + .62) * math.cos(a) - .04, cd + (r + .62) * math.sin(a) - .04, h - 3.3, cu + (r + .62) * math.cos(a) + .04, cd + (r + .62) * math.sin(a) + .04, h - 2.5, 'hierro')
    M.torno([(r * .7, 0), (r * .7, .3), (r * .62, .3), (r * .62, 2.6), (r * .8, 2.8), (r * .8, 3.1), (r * .5, 3.1)], cu, cd, 'estuco_claro', 8, z0=h - 3.3, suave=False)
    for k in range(8):
        a = (k + .5) * math.pi / 4; rr = r * .625 * math.cos(math.pi / 8)
        x, y = cu + rr * math.cos(a), cd + rr * math.sin(a); tx, ty = -math.sin(a), math.cos(a)
        M.cara([(x - tx * .22, y - ty * .22, h - 2.6), (x + tx * .22, y + ty * .22, h - 2.6), (x + tx * .22, y + ty * .22, h - 1.1), (x - tx * .22, y - ty * .22, h - 1.1)], 'farol', (math.cos(a), math.sin(a), 0))
    cupula(M, cu, cd, h - .2, r * .62, 'azulejo', 'bulbo', 20, 'oro')
    luces.append(((T @ Matrix.Translation((cu, cd - r - 1.2, .4))).translation, kelvin(2700), 2500., .15, (T @ Matrix.Translation((cu, cd - r * .3, h * .7))).translation, 38.))


def portal(M, u0, w, luces, T, h=21.5, sale=3.0):
    """Portal central: arco de quilla gigante en tres planos, friso con el nombre, minaretes y cúpula mayor."""
    u1 = u0 + w; c = (u0 + u1) / 2; d = -sale
    for k, (ww, hs, g) in enumerate(((11.5, 8.6, 1.2), (9.6, 7.9, 1.2), (7.8, 7.2, .6))):
        dd = d + k * 1.2; a0, a1 = (u0, u1) if k == 0 else (c - (11.5, 9.6)[k - 1] / 2 - .01, c + (11.5, 9.6)[k - 1] / 2 + .01)
        M.panel_arco(a0, a1, 0, h if k == 0 else 18.5, dd, g, 'estuco' if k != 1 else 'estuco_rosa', [(c, ww, 0, hs, 'quilla')], 'estuco_claro', 28)
        M.arquivolta(c, ww, 0, hs, 'quilla', dd, 'marmol' if k != 1 else 'oro_viejo', .35 if k == 0 else .22, .12, 28)
    dd = d + 3.0
    M.rect(c - 3.9, c + 3.9, 0, 14.5, dd, 'vidrio'); M.rect(c - 3.9, c + 3.9, 0, 14.6, dd + 2.5, 'interior')
    for x in (-3.9, -1.95, 0, 1.95, 3.84): M.caja(c + x, dd - .05, 0, c + x + .06, dd + .05, 14.5, 'bronce')
    for z in (2.9, 3.0, 6.5, 10.): M.caja(c - 3.9, dd - .05, z, c + 3.9, dd + .05, z + .07, 'bronce')
    M.caja(c - 4.4, dd - 1.4, 3.05, c + 4.4, dd, 3.3, 'bronce')                                # marquesina sobre las puertas
    M.caja(c - 4.2, dd - 1.3, 3.0, c + 4.2, dd - .1, 3.05, 'plafon', 'Z')
    for s in (-1, 1):                                                                           # columnas colosales a los lados del arco
        columna(M, c + s * 6.6, d - .55, 0, 8.6, .42, 'marmol', 'oro_viejo', 18); columna(M, c + s * 8.4, d - .55, 0, 8.6, .42, 'marmol', 'oro_viejo', 18)
        M.caja(c + s * 7.5 - 1.6, d - 1.0, 8.6 + .1, c + s * 7.5 + 1.6, d, 9.3, 'marmol')
        M.caja(c + s * 7.5 - 1.3, d - .05, 10.2, c + s * 7.5 + 1.3, d, 16.5, 'estuco_rosa', 'Y')
        celosia(M, c + s * 7.5, 10.6, 2.0, 5.5, d - .1, 'oro_viejo', .25)
    M.caja(u0, d - .06, 17.4, u1, d, 19.9, 'estuco_claro', 'Y'); M.caja(u0, d - .1, 17.4, u1, d - .06, 17.7, 'azulejo', 'Y'); M.caja(u0, d - .1, 19.6, u1, d - .06, 19.9, 'azulejo', 'Y')                                 # friso del letrero
    cornisa(M, u0 - .1, u1 + .1, 16.9, d, .4, .5); cornisa(M, u0 - .1, u1 + .1, h, d, .7, .8); almenas(M, u0, u1, h + .8, d - .35, paso=1.5, alto=1.3)
    for u, n in ((u0, -1), (u1, 1)): M.cara([(u, d, 0), (u, 2, 0), (u, 2, h + .8), (u, d, h + .8)], 'estuco', (n, 0, 0))
    M.caja(u0, d + .2, 18.5, u1, 34, h + .8, 'estuco', 'yz'); M.caja(u0, dd + 2.5, 0, u1, 34, 18.5, 'estuco', 'yzZ')
    M.cara([(u0, d + 1., 18.45), (u1, d + 1., 18.45), (u1, dd + 2.5, 18.45), (u0, dd + 2.5, 18.45)], 'estuco_claro', (0, 0, -1))
    for s in (-1, 1): minarete(M, c + s * (w / 2 + .4), d + .4, luces, T, 29.)
    rc = 7.2; z = h + .8; cd = d + 13.
    M.torno([(rc + .6, 0), (rc + .6, .8), (rc, .8), (rc, 4.), (rc + .4, 4.1), (rc + .4, 4.6), (rc - .25, 4.6)], c, cd, 'estuco_claro', 12, z0=z, suave=False)
    cupula(M, c, cd, z + 4.6, rc - .3, 'estuco_rosa', 'bulbo', 40, 'oro')
    luces.append(((T @ Matrix.Translation((c, dd - 1.5, 13.5))).translation, kelvin(2900), 1200., 1.2))
    luces.append(((T @ Matrix.Translation((c, d - 9., .5))).translation, kelvin(3000), 9000., .2, (T @ Matrix.Translation((c, d, 15.))).translation, 70.))
    return u1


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


def torreon(M, cu, cd, luces, T, rot, ap=7., N=12):
    """Torreón redondo de la esquina norte: arcada crema abajo, piso alto de terracota con celosía de rombos y balcones, tambor con medallones y cúpula baja crema con cenefa turquesa."""
    w = 2 * ap * math.tan(math.pi / N); rr = ap / math.cos(math.pi / N)
    for k in range(N):
        th = (k - (N - 1) / 2) * 2 * math.pi / N; F = Malla(); frente = abs(th) < math.pi * .62
        if frente:
            F.panel_arco(-w / 2, w / 2, 0, 5.2, 0, .45, 'estuco_claro', [(0, w - 1.2, 0, 2.5, 'quilla')], 'estuco_claro', 16); F.arquivolta(0, w - 1.2, 0, 2.5, 'quilla', 0, 'marmol', .16, .06, 16)
            F.rect(-w / 2 + .6, w / 2 - .6, 0, 4.4, .45, 'vidrio'); F.rect(-w / 2 + .5, w / 2 - .5, 0, 4.6, 1.6, 'interior')
            F.caja(-w / 2 + .6, .4, 2.6, w / 2 - .6, .5, 2.68, 'bronce'); F.caja(-.03, .4, 0, .03, .5, 4.4, 'bronce')
            F.panel_arco(-w / 2, w / 2, 6.5, 12., 0, .4, 'terracota', [(0, 1.9, 7.3, 2.3, 'apuntado')], 'estuco_claro', 12); F.arquivolta(0, 1.9, 7.3, 2.3, 'apuntado', 0, 'estuco_claro', .22, .07, 12)
            F.rect(-.95, .95, 7.3, 11., .4, 'ventana'); rombos(F, -w / 2 + .1, w / 2 - .1, 10.7, 11.9, -.03, 'estuco_claro', .55, .04)
            for x in (-w / 2 + .32, w / 2 - .32): rombos(F, x - .22, x + .22, 6.7, 10.5, -.03, 'estuco_claro', .44, .035)
            F.caja(-1.25, -.55, 7.05, 1.25, 0, 7.3, 'marmol'); F.caja(-1.25, -.55, 8.15, 1.25, -.45, 8.27, 'marmol')                     # balcón con balaustres blancos
            for i in range(9): x = -1.15 + i * 2.3 / 8; F.caja(x - .05, -.53, 7.3, x + .05, -.47, 8.15, 'marmol', 'zZ')
        else:
            F.rect(-w / 2, w / 2, 0, 5.2, 0, 'estuco_claro'); F.rect(-w / 2, w / 2, 6.5, 12., 0, 'terracota')
        F.rect(-w / 2, w / 2, 5.2, 6.5, 0, 'estuco_claro'); F.caja(-w / 2, -.12, 5.15, w / 2, 0, 5.3, 'marmol', 'Y'); F.caja(-w / 2, -.12, 6.4, w / 2, 0, 6.55, 'marmol', 'Y')
        F.caja(-w / 2, -.25, 12., w / 2, 0, 12.4, 'marmol', 'Y'); F.rect(-w / 2, w / 2, 12.4, 14.6, .5, 'estuco_claro'); F.caja(-w / 2, .25, 14.6, w / 2, .5, 15., 'marmol', 'Y')
        F.cara([(-w / 2, -.25, 12.4), (w / 2, -.25, 12.4), (w / 2, .5, 12.4), (-w / 2, .5, 12.4)], 'marmol', (0, 0, 1))
        if frente: F.cara([(.55 * math.cos(a * math.pi / 4), .47, 13.5 + .55 * math.sin(a * math.pi / 4)) for a in range(8)], 'azulejo', (0, -1, 0))   # medallón redondo
        M.une(F, Matrix.Translation((cu, cd, 0)) @ Matrix.Rotation(th + rot, 4, 'Z') @ Matrix.Translation((0, -ap, 0)))
    M.torno([(0.0, 5.2), (rr, 5.2)], cu, cd, 'estuco_claro', N, z0=0); M.torno([(0.0, 12.39), (rr + .2, 12.39)], cu, cd, 'marmol', N, z0=0)
    r = ap - .6; M.torno([(r + .25, 0), (r + .25, .5), (r, .5)], cu, cd, 'azulejo', 32, z0=15.)                                                 # cenefa turquesa al pie de la cúpula
    P = [(r * math.cos(i / 14 * math.pi / 2), .5 + r * .52 * math.sin(i / 14 * math.pi / 2)) for i in range(15)]; M.torno(P, cu, cd, 'cupula_crema', 32, z0=15.)
    M.torno([(0.0, 0), (.35, 0), (.12, .5), (.3, .9), (.0, 1.7)], cu, cd, 'oro', 8, z0=15.5 + r * .52 - .05)
    for s in (-1, 1): luces.append(((T @ Matrix.Translation((cu + s * 5., cd - ap - 3.2, .3))).translation, kelvin(3200), 5200., .12, (T @ Matrix.Translation((cu + s * 2., cd - ap, 10.))).translation, 70.))
    luces.append(((T @ Matrix.Translation((cu, cd - ap - 1.5, 15.3))).translation, kelvin(3000), 2600., .2, (T @ Matrix.Translation((cu, cd, 19.))).translation, 100.))


def puerta_desierto(M, u0, w, luces, T, h=27., sale=2.5):
    """La torre de entrada al Desert Passage: bloque color durazno, arco apuntado gigante con vidriera oscura al fondo, friso geométrico con el nombre en letras de bronce y remate de almenas escalonadas."""
    u1 = u0 + w; c = (u0 + u1) / 2; d = -sale; wa = 15.; hs = 7.6
    M.panel_arco(u0, u1, 0, h, d, 2.6, 'estuco_rosa', [(c, wa, 0, hs, 'apuntado')], 'estuco_ocre', 36); M.arquivolta(c, wa, 0, hs, 'apuntado', d, 'estuco_claro', .9, .18, 36)
    M.arquivolta(c, wa + 2.6, 0, hs, 'apuntado', d, 'estuco_ocre', .25, .08, 36)
    dd = d + 2.6                                                                         # fondo del arco: vidriera oscura con retícula, y abajo las puertas
    M.rect(c - wa / 2, c + wa / 2, 5.4, 18.5, dd, 'vidrio_oscuro'); M.rect(c - wa / 2, c + wa / 2, 0, 4.2, dd + .1, 'vidrio'); M.rect(c - wa / 2, c + wa / 2, 0, 4.3, dd + 3., 'interior')
    for i in range(9): x = c - wa / 2 + i * wa / 8; M.caja(x - .06, dd - .08, 0, x + .06, dd + .04, 18.3, 'bronce', 'zZ')
    for z in (8., 11., 14.): M.caja(c - wa / 2, dd - .08, z, c + wa / 2, dd + .04, z + .1, 'bronce', 'xX')
    M.caja(c - wa / 2, dd - 1.5, 4.2, c + wa / 2, dd + .1, 5.4, 'bronce'); M.caja(c - wa / 2 + .2, dd - 1.4, 4.15, c + wa / 2 - .2, dd, 4.2, 'plafon', 'Z')          # marquesina con el letrero de las tiendas
    for s in (-1, 1):                                                                    # contrafuertes lisos a los lados y pilastras del arco
        M.caja(c + s * (w / 2 - 1.5) - 1.5, d - .35, 0, c + s * (w / 2 - 1.5) + 1.5, d, h - 5.2, 'estuco_rosa', 'Y'); M.caja(c + s * (wa / 2 + .55) - .55, d - .5, 0, c + s * (wa / 2 + .55) + .55, d, hs, 'estuco_ocre', 'Y')
        M.caja(c + s * (wa / 2 + .55) - .75, d - .6, hs, c + s * (wa / 2 + .55) + .75, d, hs + .45, 'estuco_claro', 'Y')
    zf = h - 8.2                                                                          # friso: dos cenefas, hexágonos en relieve y el nombre
    for z in (zf, zf + 5.3): M.caja(u0, d - .12, z, u1, d, z + .35, 'estuco_claro', 'Y')
    nh = 9; ph = (w - 2.) / nh
    for i in range(nh):
        cx = u0 + 1. + (i + .5) * ph; cz = zf + 2.85; R = ph * .52; P = [(cx + R * math.cos(a * math.pi / 3), cz + R * 1.9 * math.sin(a * math.pi / 3)) for a in range(6)]
        for a in range(6):
            (xa, za), (xb, zb) = P[a], P[(a + 1) % 6]; nx, nz = (za - zb), (xb - xa); l = math.hypot(nx, nz) or 1.; nx, nz = nx / l * .07, nz / l * .07
            M.cara([(xa - nx, d - .04, za - nz), (xb - nx, d - .04, zb - nz), (xb + nx, d - .04, zb + nz), (xa + nx, d - .04, za + nz)], 'estuco_ocre', (0, -1, 0))
    cornisa(M, u0 - .15, u1 + .15, h - 2.2, d, .5, .55, 'estuco_claro'); M.caja(u0, d - .3, h - 1.65, u1, d, h, 'estuco_rosa', 'Y'); almenas(M, u0, u1, h, d - .3, 'estuco_rosa', 2.33, 2.1)
    for u, n in ((u0, -1), (u1, 1)): M.cara([(u, d, 0), (u, 6., 0), (u, 6., h), (u, d, h)], 'estuco_rosa', (n, 0, 0)); almenas_lado(M, u, d, 6., h, n)
    M.caja(u0, dd + 3., 0, u1, 6., h, 'estuco_rosa', 'yz'); M.cara([(u0, d, h), (u1, d, h), (u1, 6., h), (u0, 6., h)], 'estuco_ocre', (0, 0, 1))
    luces.append(((T @ Matrix.Translation((c, dd - 1.2, 3.7))).translation, kelvin(3000), 900., 1.5)); luces.append(((T @ Matrix.Translation((c, dd - .8, 12.))).translation, kelvin(2900), 900., 2.5))
    for x in (-10.5, -3.5, 3.5, 10.5): luces.append(((T @ Matrix.Translation((c + x, d - 3.2, .3))).translation, kelvin(3100), 9000., .15, (T @ Matrix.Translation((c + x * .8, d, 17.))).translation, 56.))
    return u1


def almenas_lado(M, u, d0, d1, z, n):
    k = max(1, int((d1 - d0) / 2.33)); p = (d1 - d0) / k
    for i in range(k):
        c = d0 + (i + .5) * p; a, b = (u - .3, u) if n > 0 else (u, u + .3)
        M.caja(a, c - p * .34, z, b, c + p * .34, z + 1.15, 'estuco_rosa'); M.caja(a, c - p * .17, z + 1.15, b, c + p * .17, z + 2.1, 'estuco_rosa')


def tiendas_bajas(M, u0, nb, luces, rotulos, T, rnd, bw=5., h=10.5, d=-1.):
    """Cuerpo bajo de tiendas: aparador abajo, rótulo y un paño ciego en arco de quilla arriba."""
    u1 = u0 + nb * bw
    for i in range(nb):
        c = u0 + (i + .5) * bw
        M.panel_arco(c - bw / 2, c + bw / 2, 0, h, d, .5, 'estuco_rosa', [(c, bw - 1.3, 0, 3.9, 'recto')], 'estuco_ocre', 4)
        puerta(M, c, d + .35, bw - 1.3, 3.9, 'marco_oscuro', 2.5, 1.5); tienda(M, c - bw / 2 + .65, c + bw / 2 - .65, d + .62, d + 6.5, 4.2, rnd)
        M.caja(c - bw / 2 + .5, d - .1, 3.95, c + bw / 2 - .5, d, 4.75, 'marco_oscuro', 'Y'); rotulos.append((ROTULOS[(rnd.randrange(99) + i) % len(ROTULOS)], c, d - .12, 4.17))
        A = [(c + x, 5.3 + z) for x, z in arco_pts(bw - 1.7, 2.6, 'quilla', 16)]                      # paño ciego en arco
        M.cara([(c - bw / 2 + .85, d - .01, 5.3)] + [(x, d - .01, z) for x, z in A] + [(c + bw / 2 - .85, d - .01, 5.3)], 'estuco_ocre', (0, -1, 0)); M.arquivolta(c, bw - 1.7, 5.3, 2.6, 'quilla', d, 'estuco_claro', .2, .08, 16)
        luces.append(((T @ Matrix.Translation((c, d - 1.6, .3))).translation, kelvin(3100), 1500., .1, (T @ Matrix.Translation((c, d, 8.))).translation, 62.))
    cornisa(M, u0 - .1, u1 + .1, h, d, .4, .45, 'estuco_claro'); almenas(M, u0, u1, h + .45, d - .25, 'estuco_rosa', 1.6, 1.2)
    for u, n in ((u0, -1), (u1, 1)): M.cara([(u, d, 0), (u, 6., 0), (u, 6., h + .45), (u, d, h + .45)], 'estuco_rosa', (n, 0, 0))
    M.caja(u0, d + 6.5, 0, u1, 8., h + .45, 'estuco_rosa', 'yz'); M.cara([(u0, d, h + .45), (u1, d, h + .45), (u1, 8., h + .45), (u0, 8., h + .45)], 'estuco_ocre', (0, 0, 1)); return u1


def alminar(M, cu, cd, luces, T):
    """Alminar cuadrado de tres cuerpos con linterna octogonal y remate dorado (el que se ve a la derecha de la torre de entrada)."""
    z = 0.
    for a, hh, mat in ((2.3, 17.5, 'estuco_rosa'), (1.8, 5., 'estuco_ocre'), (1.35, 3.2, 'estuco_rosa')):
        M.caja(cu - a, cd - a, z, cu + a, cd + a, z + hh, mat, 'z')
        for s in (-1, 1): M.caja(cu + s * a * .55 - .1, cd - a - .05, z + 1., cu + s * a * .55 + .1, cd - a, z + hh - .8, 'estuco_claro', 'Y')
        M.rect(cu - a * .3, cu + a * .3, z + hh * .55, z + hh - 1., cd - a - .02, 'vidrio_oscuro'); z += hh
        M.caja(cu - a - .35, cd - a - .35, z, cu + a + .35, cd + a + .35, z + .4, 'estuco_claro'); z += .4
    M.torno([(1.15, 0), (1.15, 2.6), (1.4, 2.7), (1.4, 3.), (.9, 3.)], cu, cd, 'estuco_claro', 8, a0=math.pi / 8, a1=2 * math.pi + math.pi / 8, z0=z, suave=False)
    for k in range(8):
        a = math.pi / 8 + (k + .5) * math.pi / 4; q = 1.16 * math.cos(math.pi / 8); x, y = cu + q * math.cos(a), cd + q * math.sin(a); tx, ty = -math.sin(a), math.cos(a)
        M.cara([(x - tx * .25, y - ty * .25, z + .5), (x + tx * .25, y + ty * .25, z + .5), (x + tx * .25, y + ty * .25, z + 2.2), (x - tx * .25, y - ty * .25, z + 2.2)], 'farol', (math.cos(a), math.sin(a), 0))
    cupula(M, cu, cd, z + 3., .95, 'oro', 'bulbo', 20, 'oro')
    luces.append(((T @ Matrix.Translation((cu, cd - 5.5, .3))).translation, kelvin(3000), 9000., .15, (T @ Matrix.Translation((cu, cd - 1., 22.))).translation, 30.))


def entrada_casino(M, u0, w, luces, T, d=-1.5, hb=9.2, h=19.5):
    """Entrada del casino: basamento de piedra café con tres arcos de quilla, marquesina en arco sobre el de en medio y encima la pantalla."""
    u1 = u0 + w; c = (u0 + u1) / 2; bw = w / 3
    M.panel_arco(u0, u1, 0, hb, d, 1.2, 'piedra_cafe', [(u0 + (i + .5) * bw, 5.2, 0, 3.7, 'quilla') for i in range(3)], 'piedra_cafe', 20)
    for i in range(3):
        cu = u0 + (i + .5) * bw; M.arquivolta(cu, 5.2, 0, 3.7, 'quilla', d, 'estuco_ocre', .3, .1, 20)
        M.rect(cu - 2.6, cu + 2.6, 0, 6.6, d + 1.2, 'vidrio'); M.rect(cu - 2.6, cu + 2.6, 0, 6.8, d + 4., 'interior')
        for x in (-1.3, 0, 1.3): M.caja(cu + x - .04, d + 1.15, 0, cu + x + .04, d + 1.25, 6.6, 'bronce', 'zZ')
        M.caja(cu - 2.6, d + 1.15, 2.7, cu + 2.6, d + 1.25, 2.8, 'bronce', 'xX'); farol(M, cu, d + .5, 5.3, luces, T, 260.)
    A = [(c + x, 3.2 + z) for x, z in arco_pts(6.4, 1.3, 'rebajado', 14)]                      # marquesina: tablero en arco con marco de foquitos
    M.cara([(c - 3.2, d - .9, 3.2)] + [(x, d - .9, z) for x, z in A] + [(c + 3.2, d - .9, 3.2)], 'negro', (0, -1, 0)); M.caja(c - 3.3, d - .95, 3.0, c + 3.3, d, 3.2, 'oro_viejo')
    M.b = getattr(M, 'b', []) + [(x, d - .96, z) for x, z in A] + [(c - 3.2 + i * .4, d - .96, 3.28) for i in range(17)]
    M.rect(u0, u1, hb, h, d + .3, 'estuco_ocre'); cornisa(M, u0 - .1, u1 + .1, hb, d, .5, .5, 'estuco_claro')
    M.caja(c - 7., d - .1, 10.6, c + 7., d + .3, 16.6, 'negro', 'Y'); M.rect(c - 6.7, c + 6.7, 10.9, 16.3, d - .11, 'pantalla', uv=True)
    cornisa(M, u0 - .1, u1 + .1, h, d + .3, .4, .45, 'estuco_claro'); almenas(M, u0, u1, h + .45, d + .05, 'estuco_ocre', 1.7, 1.3)
    for u, n in ((u0, -1), (u1, 1)): M.cara([(u, d, 0), (u, 8., 0), (u, 8., h + .45), (u, d, h + .45)], 'estuco_ocre', (n, 0, 0))
    M.caja(u0, d + 4., 0, u1, 8., hb, 'piedra_cafe', 'yz'); M.cara([(u0, d, h + .45), (u1, d, h + .45), (u1, 8., h + .45), (u0, 8., h + .45)], 'estuco_ocre', (0, 0, 1))
    for x in (-8., 0., 8.): luces.append(((T @ Matrix.Translation((c + x, d - 2.6, .3))).translation, kelvin(3000), 4200., .12, (T @ Matrix.Translation((c + x, d, 9.))).translation, 64.))
    luces.append(((T @ Matrix.Translation((c, d - 2.5, 13.6))).translation, (.5, .6, 1.), 700., 3.))
    return u1


def torre_cupula(M, u0, w, luces, T, d=-2.6, h=22.):
    """Torre cuadrada crema con paño de celosía en arco, almenas y cúpula verde pálido."""
    u1 = u0 + w; c = (u0 + u1) / 2
    M.panel_arco(u0, u1, 0, h, d, .8, 'estuco_claro', [(c, 4.6, 0, 4.2, 'quilla')], 'estuco_ocre', 20); M.arquivolta(c, 4.6, 0, 4.2, 'quilla', d, 'marmol', .3, .1, 20)
    M.rect(c - 2.3, c + 2.3, 0, 6.6, d + .8, 'vidrio'); M.rect(c - 2.3, c + 2.3, 0, 6.8, d + 3.5, 'interior')
    A = [(c + x, 10. + z) for x, z in arco_pts(5.4, 5., 'quilla', 20)]
    M.cara([(c - 2.7, d - .01, 10.)] + [(x, d - .01, z) for x, z in A] + [(c + 2.7, d - .01, 10.)], 'estuco_rosa', (0, -1, 0)); M.arquivolta(c, 5.4, 10., 5., 'quilla', d, 'marmol', .28, .1, 20)
    rombos(M, c - 2.5, c + 2.5, 10.2, 15., d - .04, 'estuco_claro', .62, .045)
    cornisa(M, u0 - .1, u1 + .1, 8.2, d, .35, .4, 'marmol'); cornisa(M, u0 - .1, u1 + .1, h, d, .5, .55, 'marmol'); almenas(M, u0, u1, h + .55, d - .3, 'estuco_claro', 1.55, 1.3)
    for u, n in ((u0, -1), (u1, 1)): M.cara([(u, d, 0), (u, w + d, 0), (u, w + d, h + .55), (u, d, h + .55)], 'estuco_claro', (n, 0, 0))
    M.caja(u0, d + 3.5, 0, u1, w + d, h + .55, 'estuco_claro', 'yz'); M.cara([(u0, d, h + .55), (u1, d, h + .55), (u1, w + d, h + .55), (u0, w + d, h + .55)], 'estuco_ocre', (0, 0, 1))
    r = w * .4; cd = d + w / 2
    M.torno([(r + .3, 0), (r + .3, 1.6), (r, 1.7)], c, cd, 'estuco_claro', 8, a0=math.pi / 8, a1=2 * math.pi + math.pi / 8, z0=h + .55, suave=False); cupula(M, c, cd, h + 2.25, r, 'cupula_verde', 'apuntada', 32, 'oro')
    for s in (-1, 1): luces.append(((T @ Matrix.Translation((c + s * 3.5, d - 2.8, .3))).translation, kelvin(3200), 6500., .12, (T @ Matrix.Translation((c + s * 2., d, 14.))).translation, 52.))
    luces.append(((T @ Matrix.Translation((c, d - .5, h + 2.))).translation, kelvin(3000), 2200., .2, (T @ Matrix.Translation((c, cd, h + 6.))).translation, 100.))
    return u1


def hotel(M, u0, u1, d0, d1, h, rnd):
    """La torre del hotel detrás: losa crema con franjas verticales de vidrio azul oscuro, arcos en el remate y cuartos encendidos al azar."""
    M.caja(u0, d0, 12., u1, d1, h, 'hotel', 'z'); n = int((u1 - u0) / 3.6); p = (u1 - u0) / n; pisos = int((h - 22.) / 3.05)
    for i in range(n):
        c = u0 + (i + .5) * p; M.rect(c - .95, c + .95, 16., h - 9., d0 - .02, 'vidrio_oscuro')
        A = [(c + x, h - 9. + z) for x, z in arco_pts(1.9, .0, 'medio', 8)]; M.cara([(x, d0 - .02, z) for x, z in A], 'vidrio_oscuro', (0, -1, 0))
        for j in range(pisos):
            if rnd.random() < .3: z = 16.3 + j * 3.05; M.rect(c - .9, c + .9, z, z + 2.2, d0 - .04, 'ventana' if rnd.random() < .8 else 'ventana_fuerte')
    for z in (h - 6.5, h - 1.2): M.caja(u0 - .3, d0 - .4, z, u1 + .3, d0, z + .7, 'hotel', 'Y')
    for s, u in ((-1, u0), (1, u1)):                                                     # costados
        m = int((d1 - d0) / 3.6)
        for i in range(m):
            c = d0 + (i + .5) * (d1 - d0) / m; M.cara([(u + s * .02, c - .95, 16.), (u + s * .02, c + .95, 16.), (u + s * .02, c + .95, h - 9.), (u + s * .02, c - .95, h - 9.)], 'vidrio_oscuro', (s, 0, 0))
    cu, cd, r = u0 + (u1 - u0) * .32, d0 - 9., 8.5                                       # el cilindro de elevadores al frente
    M.torno([(r, 12.), (r, h * .62), (r + .5, h * .62 + .4), (r + .5, h * .62 + 1.4), (0.0, h * .62 + 1.4)], cu, cd, 'hotel', 40, z0=0)
    for k in range(40):
        if k % 2: continue
        a = k * 2 * math.pi / 40; x, y = cu + (r + .03) * math.cos(a), cd + (r + .03) * math.sin(a); tx, ty = -math.sin(a) * .42, math.cos(a) * .42
        M.cara([(x - tx, y - ty, 15.), (x + tx, y + ty, 15.), (x + tx, y + ty, h * .62 - 2.), (x - tx, y - ty, h * .62 - 2.)], 'vidrio_oscuro', (math.cos(a), math.sin(a), 0))


def plaza(u0, u1, escaleras, T, rnd, d0=-13., d1=-7.):
    """Plaza elevada frente a la fachada: se sube por escalinatas; entre ellas, tres terrazas de jardineras con flores. Devuelve (objeto, puntos para palmeras)."""
    M = Malla(); palmas = []
    M.caja(u0, d1, 0, u1, 1., HP, 'adoquin', 'z'); M.caja(u0, d1 - .04, HP - .3, u1, d1, HP + .02, 'marmol', 'Y')
    ns = 16; ch = HP / ns; hu = (d1 - d0) / ns; tramos = []; u = u0
    for a, b in sorted(escaleras):
        if a - u > 1.: tramos.append((u, a))
        for i in range(ns): M.caja(a, d0 + i * hu, 0, b, d1, (i + 1) * ch, 'piedra_gris', 'zY')
        for x in (a, (a + b) / 2, b):                                                    # pasamanos y, en los extremos, pilastras con esfera blanca
            M.cara([(x - .03, d0, .95), (x + .03, d0, .95), (x + .03, d1, HP + .95), (x - .03, d1, HP + .95)], 'hierro', (0, -1, 1)); M.cara([(x, d0, .88), (x, d1, HP + .88), (x, d1, HP + .95), (x, d0, .95)], 'hierro', (1, 0, 0))
            for i in range(0, ns + 1, 4): dd = d0 + i * hu; M.caja(x - .03, dd - .03, i * ch, x + .03, dd + .03, i * ch + .95, 'hierro', 'z')
        for x in (a - .45, b + .45):
            for dd, zz in ((d0 - .4, 0.), (d1 + .2, HP)):
                M.caja(x - .45, dd - .45, zz, x + .45, dd + .45, zz + 1.15, 'estuco_claro', 'z'); M.torno([(0.0, 0), (.3, .05), (.42, .35), (.3, .68), (0.0, .78)], x, dd, 'marmol', 12, z0=zz + 1.15)
        u = b
    if u1 - u > 1.: tramos.append((u, u1))
    for a, b in tramos:                                                                  # terrazas de jardineras
        a += .9; b -= .9; pr = (d1 - d0) / 3
        for k in range(3):
            da, db = d0 + k * pr, d0 + (k + 1) * pr; z = HP * (k + 1) / 3
            M.caja(a, da, 0, b, d1, z, 'estuco_claro', 'zY'); M.caja(a - .06, da - .06, z - .12, b + .06, da + .22, z + .03, 'marmol'); M.caja(a + .25, da + .25, z - .02, b - .25, db - (.0 if k < 2 else .3), z + .04, 'tierra', 'z')
            x = a + .5
            while x < b - .6:
                l = min(rnd.uniform(.9, 2.2), b - .5 - x); col = rnd.choice(('flor_rosa', 'flor_rosa', 'flor_roja', 'flor_blanca', 'seto'))
                M.caja(x, da + .4, z + .02, x + l, db - .35, z + (.22 if col != 'seto' else rnd.uniform(.5, .8)), col, 'z'); x += l + rnd.uniform(.0, .25)
            if k == 1:
                x = a + 2.5
                while x < b - 2.: palmas.append((x, (da + db) / 2, z, .2)); x += rnd.uniform(4.5, 6.5)
        x = a + 3.
        while x < b - 2.5: palmas.append((x, d0 - 1.6, 0., .9)); x += rnd.uniform(9., 12.)
    return M.obj('aladdin_plaza', T), palmas


def aladdin(T, semilla=7):
    """Arma el frente como en las fotos de 2000–2006 (Wikimedia Commons: 'CASSINO-ALADIM.JPG' y 'Desert Passage (2141561504).jpg').
    De norte a sur: torreón de esquina, torre de entrada al Desert Passage, tiendas bajas, alminar, entrada del casino con pantalla,
    torre de cúpula verde y, ya junto al macizo de roca del anuncio, la galería de arcos. Todo sobre una plaza elevada con escalinatas.
    T = marco de fachada a nivel de banqueta. Devuelve (objetos, luces, puntos para palmeras en coordenadas del marco)."""
    rnd = random.Random(semilla); M = Malla(); luces = []; rotulos = []; T2 = T @ Matrix.Translation((0, 0, HP))
    from base import MAT, TEX, imagen
    if 'pantalla' not in MAT:
        import os; from jardin import pantalla_png; imagen('pantalla', pantalla_png(os.path.join(TEX, '..', 'gen', 'pantalla_aladdin.png')), 2.)
    torreon(M, 9., 2.5, luces, T2, 0.)
    M.caja(0., 2., 0, 17., 9., 12., 'estuco_rosa', 'z')
    u = puerta_desierto(M, 17., 28., luces, T2); ug = 17. + 14.
    u = tiendas_bajas(M, u, 3, luces, rotulos, T2, rnd)
    alminar(M, u + 2.6, -1.2, luces, T2); M.caja(u, 1., 0, u + 6., 8., 10.5, 'estuco_rosa', 'z'); u += 6.
    uc = u; u = entrada_casino(M, u, 24., luces, T2)
    u = torre_cupula(M, u, 11., luces, T2)
    us = u; u = ala(M, u, 8, luces, rotulos, T2, rnd)
    cu = us + 30.; M.torno([(8.2, 0), (8.2, 5.), (8.6, 5.1), (8.6, 5.6), (7.9, 5.6)], cu, 12., 'estuco_claro', 12, z0=17.5, suave=False); cupula(M, cu, 12., 23.1, 7.9, 'cupula_crema', 'bulbo', 40, 'oro')
    M.caja(us, 2., 0, u, 24., 17.5, 'estuco', 'z'); minarete(M, cu - 11., 6., luces, T2, 33.)
    hotel(M, 20., 128., 40., 68., 118., rnd)
    M.caja(0., 8., 0, 150., 40., 14., 'estuco', 'z')                                      # el cuerpo del casino entre el frente y la torre
    objs = [M.obj('aladdin_fachada', T2)]
    b = getattr(M, 'b', [])
    if b:
        from base import focos_malla
        objs.append(focos_malla(b, .05, 'foquito', 'aladdin_foquitos', T2))
    objs.append(texto('DESERT PASSAGE', 'cinzel.ttf', 2.1, 'letra_bronce', T2 @ Matrix.Translation((ug, -2.56, 20.55)), .14, 'aladdin_letrero'))
    objs.append(texto('THE SHOPS · ENTRANCE', 'cinzel.ttf', .55, 'letra_oro', T2 @ Matrix.Translation((ug, -1.45, 4.5)), .04, 'aladdin_tiendas'))
    objs.append(texto('CASINO ENTRANCE', 'cinzel.ttf', .62, 'letra_oro', T2 @ Matrix.Translation((uc + 12., -2.46, 3.45)), .04, 'aladdin_casino'))
    for i, (t, c, d, z) in enumerate(rotulos): objs.append(texto(t, 'cinzel.ttf', .42, 'letra', T2 @ Matrix.Translation((c, d, z)), .03, f'aladdin_rotulo{i}'))
    pl, palmas = plaza(0., 150., [(ug - 8., ug + 8.), (uc + 4., uc + 20.), (135., 146.)], T, rnd); objs.append(pl)
    Lo = []
    for i, l in enumerate(luces):
        if len(l) == 4: Lo.append(foco(f'aladdin_luz{i}', l[0], l[1], l[2], l[3]))
        else: Lo.append(foco(f'aladdin_reflector{i}', l[0], l[1], l[2], l[3], 'SPOT', l[4], l[5]))
    return objs, Lo, [((T @ Matrix.Translation((x, d, z))).translation, e) for x, d, z, e in palmas]
