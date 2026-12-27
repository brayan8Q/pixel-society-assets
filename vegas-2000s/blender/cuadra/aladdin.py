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


def aladdin(T, semilla=7):
    """Arma todo el frente. T = marco de fachada (base.fachada_este). Devuelve (objetos, luces)."""
    rnd = random.Random(semilla); M = Malla(); luces = []; rotulos = []
    u = pabellon(M, 0, 16., luces, T, rnd)
    u = ala(M, u, 8, luces, rotulos, T, rnd)
    up = u; u = portal(M, u, 22., luces, T)
    u = ala(M, u, 8, luces, rotulos, T, rnd)
    u = pabellon(M, u, 16., luces, T, rnd)
    objs = [M.obj('aladdin_fachada', T)]
    objs.append(texto('DESERT PASSAGE', 'cinzel.ttf', 1.6, 'letra_oro', T @ Matrix.Translation((up + 11., -3.12, 17.75)), .12, 'aladdin_letrero'))
    for i, (t, c, d, z) in enumerate(rotulos): objs.append(texto(t, 'cinzel.ttf', .42, 'letra', T @ Matrix.Translation((c, d, z)), .03, f'aladdin_rotulo{i}'))
    # reflectores de piso que bañan la planta alta
    for i in range(int(u / 6) + 1):
        x = i * 6. + 3.
        if up - 1 < x < up + 23: continue
        luces.append(((T @ Matrix.Translation((x, -1.6, .3))).translation, kelvin(3900), 3200., .12, (T @ Matrix.Translation((x, .3, 11.))).translation, 62.))
    for a, b in ((0, 16), (u - 16, u)):
        for s in (-1, 1): luces.append(((T @ Matrix.Translation(((a + b) / 2 + s * 5., -1., 19.2))).translation, kelvin(2900), 5000., .2, (T @ Matrix.Translation(((a + b) / 2, 5.5, 27.))).translation, 80.))
    Lo = []
    for i, l in enumerate(luces):
        if len(l) == 4: Lo.append(foco(f'aladdin_luz{i}', l[0], l[1], l[2], l[3]))
        else: Lo.append(foco(f'aladdin_reflector{i}', l[0], l[1], l[2], l[3], 'SPOT', l[4], l[5]))
    return objs, Lo
