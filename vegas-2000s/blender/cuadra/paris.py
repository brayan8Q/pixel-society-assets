"""Frente del Paris sobre el Strip (abrió en 1999): alas de palacio francés con mansarda de pizarra,
pabellón central tipo Ópera con columnata y cúpula de cobre, terraza de café con toldos rojos, farolas de tres globos
y el arco de triunfo al norte. Mide 170 m de largo en el marco de fachada.
"""
import math, random
from mathutils import Matrix
from base import Malla, columna, cupula, texto, foco, kelvin
from aladdin import cornisa, barandal, tienda, puerta

LARGO = 170.


def pilastra(M, u, d, z0, z1, mat='piedra', w=.55, sale=.14):
    M.caja(u - w / 2, d - sale, z0, u + w / 2, d, z1 - .45, mat, 'Y'); M.caja(u - w / 2 - .06, d - sale - .04, z0, u + w / 2 + .06, d, z0 + .35, mat, 'Y')
    M.caja(u - w / 2 - .1, d - sale - .08, z1 - .45, u + w / 2 + .1, d, z1, mat, 'Y'); M.caja(u - w / 2 - .04, d - sale - .03, z1 - .6, u + w / 2 + .04, d, z1 - .45, 'oro_viejo', 'Y')


def fronton(M, cu, z, w, d, mat='piedra', curvo=False):
    """Frontón sobre una ventana: triangular o curvo."""
    M.caja(cu - w / 2, d - .22, z, cu + w / 2, d, z + .14, mat, 'Y')
    if curvo:
        n = 8; P = [(cu - w / 2 + w * i / n, z + .14 + .42 * math.sin(math.pi * i / n)) for i in range(n + 1)]
    else: P = [(cu - w / 2, z + .14), (cu, z + .62), (cu + w / 2, z + .14)]
    for i in range(len(P) - 1):
        (a, za), (b, zb) = P[i], P[i + 1]
        M.cara([(a, d - .2, za), (b, d - .2, zb), (b, d, zb), (a, d, za)], mat, (0, -.3, 1)); M.cara([(a, d - .2, z + .14), (b, d - .2, z + .14), (b, d - .2, zb), (a, d - .2, za)], mat, (0, -1, 0))


def ventana(M, cu, zb, w, h, d, rnd, lit=.6):
    """Ventana francesa: vidrio, bastidor blanco en cruz y cortina encendida o apagada detrás."""
    M.rect(cu - w / 2, cu + w / 2, zb, zb + h, d + .3, 'ventana' if rnd.random() < lit else 'negro'); M.rect(cu - w / 2, cu + w / 2, zb, zb + h, d + .18, 'vidrio')
    for x in (-w / 2, -.03, w / 2 - .06): M.caja(cu + x, d + .14, zb, cu + x + .06, d + .2, zb + h, 'marco')
    for z in (0, h * .72, h - .06): M.caja(cu - w / 2, d + .14, zb + z, cu + w / 2, d + .2, zb + z + .06, 'marco')


def toldo(M, cu, z, w, d, mat='toldo_rojo', sale=1.9):
    M.cara([(cu - w / 2, d, z + 1.0), (cu + w / 2, d, z + 1.0), (cu + w / 2, d - sale, z), (cu - w / 2, d - sale, z)], mat, (0, -.5, 1))
    M.cara([(cu - w / 2, d - sale, z), (cu + w / 2, d - sale, z), (cu + w / 2, d - sale, z - .3), (cu - w / 2, d - sale, z - .3)], mat, (0, -1, 0))
    for s in (-1, 1): M.cara([(cu + s * w / 2, d, z + 1.0), (cu + s * w / 2, d - sale, z), (cu + s * w / 2, d, z)], mat, (s, 0, 0))
    M.cara([(cu - w / 2, d, z + .98), (cu + w / 2, d, z + .98), (cu + w / 2, d - sale, z - .02), (cu - w / 2, d - sale, z - .02)], mat, (0, .5, -1))


def farola(M, u, d, luces, T, z0=0.):
    """Farola parisina de tres globos."""
    M.torno([(.22, 0), (.22, .25), (.12, .4), (.09, .9), (.07, 1.0), (.06, 3.4), (.1, 3.5), (.05, 3.6)], u, d, 'hierro_verde', 10, z0=z0)
    for k, (a, hh) in enumerate(((0, 4.15), (2.1, 3.75), (4.2, 3.75))):
        x, y = (u, d) if k == 0 else (u + .55 * math.cos(a), d + .55 * math.sin(a))
        if k: M.caja(min(u, x) - .02, min(d, y) - .02, z0 + 3.5, max(u, x) + .02, max(d, y) + .02, z0 + 3.55, 'hierro_verde')
        M.torno([(.03, 0), (.03, hh - 3.5 - .2)], x, y, 'hierro_verde', 6, z0=z0 + 3.5)
        M.torno([(.0, -.21), (.12, -.17), (.2, -.05), (.21, .04), (.17, .14), (.08, .2), (.0, .21)], x, y, 'globo_luz', 12, z0=z0 + hh)
    luces.append(((T @ Matrix.Translation((u, d, z0 + 4.5))).translation, kelvin(2900), 520., .3))


def mesa_cafe(M, u, d, rnd, z0=0.):
    M.torno([(.24, 0), (.03, .04), (.03, .7), (.38, .72), (.38, .75), (.0, .75)], u, d, 'marmol', 12, z0=z0)
    for k in range(rnd.choice((2, 2, 3))):
        a = rnd.uniform(0, 6.28) + k * 2.2; x, y = u + .62 * math.cos(a), d + .62 * math.sin(a)
        M.torno([(.19, .44), (.2, .47), (.0, .47)], x, y, 'mimbre', 8, z0=z0); M.torno([(.015, 0), (.015, .45)], x + .12, y + .12, 'hierro', 4, z0=z0); M.torno([(.015, 0), (.015, .45)], x - .12, y - .12, 'hierro', 4, z0=z0)
        M.caja(x - .2 + .34 * math.cos(a) * .5, y - .02 + .34 * math.sin(a) * .5, z0 + .47, x + .2 + .34 * math.cos(a) * .5, y + .02 + .34 * math.sin(a) * .5, z0 + .9, 'mimbre')
    M.torno([(.02, 0), (.03, .06), (.0, .07)], u, d, 'farol', 6, z0=z0 + .76)


def ala_francesa(M, u0, nb, luces, T, rnd, bw=5., cafe=False, d=0.):
    """Ala de palacio: planta baja almohadillada con arcos, piso noble con ventanas y frontones, cornisa con modillones, balaustrada y mansarda."""
    u1 = u0 + nb * bw; Z1, Z2 = 6.2, 12.6; cen = [u0 + (i + .5) * bw for i in range(nb)]
    M.panel_arco(u0, u1, 0, Z1, d, .55, 'piedra', [(c, 3.1, 0, 3.0, 'medio') for c in cen], 'piedra', 18)
    for i in range(nb + 1):                                # almohadillado de los machones
        p = u0 + i * bw; z = .1
        while z < Z1 - .5: M.caja(max(u0, p - .85), d - .05, z, min(u1, p + .85), d, z + .52, 'piedra', 'Y'); z += .62
    for i, c in enumerate(cen):
        M.arquivolta(c, 3.1, 0, 3.0, 'medio', d, 'piedra', .3, .1, 18)
        M.prisma([(d - .22, 4.45), (d - .22, 5.15), (d, 5.15), (d, 4.45)], c - .22, c + .22, 'piedra')          # clave
        puerta(M, c, d + .3, 3.1, 3.0, 'marco_oscuro', 2.4, 1.3); M.rect(c - 1.55, c + 1.55, 3.0, 4.6, d + .5, 'vidrio')
        for k in range(1, 5): a = math.pi * k / 5; M.cara([(c - .02, d + .5, 3.05), (c + .02, d + .5, 3.05), (c + 1.5 * math.cos(a) + .02, d + .5, 3.05 + 1.5 * math.sin(a)), (c + 1.5 * math.cos(a) - .02, d + .5, 3.05 + 1.5 * math.sin(a))], 'marco_oscuro', (0, -1, 0))
        tienda(M, c - 2.4, c + 2.4, d + .56, d + 6., 4.8, rnd)
        luces.append(((T @ Matrix.Translation((c, d + 2.6, 4.2))).translation, kelvin(3200), 220., .5))
        if cafe or i % 2 == 0: toldo(M, c, 3.15, 3.7, d - .1, 'toldo_rojo' if cafe else rnd.choice(('toldo_verde', 'toldo_rojo', 'toldo_azul')))
    cornisa(M, u0, u1, Z1, d, .4, .42, 'piedra')
    # piso noble
    M.panel_arco(u0, u1, Z1 + .42, Z2, d, .32, 'piedra', [(c, 1.9, 7.5, 3.5, 'recto') for c in cen], 'piedra')
    for i, c in enumerate(cen):
        M.arquivolta(c, 1.9, 7.5, 3.5, 'recto', d, 'piedra', .2, .07); fronton(M, c, 11.35, 2.7, d, 'piedra', i % 2 == 1); ventana(M, c, 7.5, 1.9, 3.5, d, rnd)
        M.caja(c - 1.3, d - .5, 7.3, c + 1.3, d, 7.5, 'piedra'); barandal(M, c - 1.25, c + 1.25, d - .45, 7.5, .95)
        for s in (-1.05, .85): M.prisma([(d, 6.95), (d - .4, 7.3), (d, 7.3)], c + s, c + s + .2, 'piedra')
    for i in range(nb + 1): pilastra(M, min(u1 - .3, max(u0 + .3, u0 + i * bw)), d, Z1 + .42, Z2)
    cornisa(M, u0, u1, Z2, d, .8, .75, 'piedra')
    for i in range(int((u1 - u0) / .7)): M.caja(u0 + i * .7 + .2, d - .62, Z2 - .22, u0 + i * .7 + .5, d, Z2, 'piedra', 'Y')        # modillones
    # balaustrada
    zb = Z2 + .75; M.caja(u0, d - .35, zb, u1, d - .05, zb + .18, 'piedra'); M.caja(u0, d - .38, zb + .85, u1, d - .02, zb + 1.0, 'piedra')
    for i in range(nb + 1): p = u0 + i * bw; M.caja(max(u0, p - .3), d - .4, zb + .18, min(u1, p + .3), d, zb + .85, 'piedra')
    for i in range(int((u1 - u0) / .42)):
        x = u0 + i * .42 + .21
        if abs((x - u0) % bw) < .4 or abs((x - u0) % bw - bw) < .4: continue
        M.torno([(.06, 0), (.1, .14), (.06, .34), (.1, .5), (.06, .67)], x, d - .2, 'piedra', 6, z0=zb + .18)
    # mansarda de pizarra con lucarnas y remate de zinc
    zm = zb; d0, d1 = d + .5, d + 3.4; zt = zm + 5.2
    M.cara([(u0, d0, zm), (u1, d0, zm), (u1, d1, zt), (u0, d1, zt)], 'pizarra', (0, -1, .5))
    M.caja(u0, d1 - .15, zt - .1, u1, d1 + .25, zt + .25, 'zinc'); M.caja(u0, d1, zm, u1, d + 30, zt, 'zinc', 'yz')
    for s, u in ((-1, u0), (1, u1)): M.cara([(u, d0, zm), (u, d1, zt), (u, d + 30, zt), (u, d + 30, zm)], 'pizarra', (s, 0, 0))
    for i, c in enumerate(cen):
        M.caja(c - .85, d + .55, zm + .3, c + .85, d + 2.4, zm + 2.7, 'piedra', 'Y'); M.rect(c - .55, c + .55, zm + .7, zm + 2.3, d + .54, 'ventana' if rnd.random() < .5 else 'vidrio_oscuro')
        M.caja(c - .03, d + .5, zm + .7, c + .03, d + .56, zm + 2.3, 'marco'); fronton(M, c, zm + 2.7, 1.9, d + .55, 'zinc', True)
    for i in range(0, nb + 1, 2):
        p = min(u1 - .7, max(u0 + .7, u0 + i * bw)); M.caja(p - .6, d + 4.5, zt, p + .6, d + 5.5, zt + 2.4, 'ladrillo'); M.caja(p - .7, d + 4.4, zt + 2.4, p + .7, d + 5.6, zt + 2.6, 'piedra')
    # cuerpo
    M.caja(u0, d + .32, Z1, u1, d + 30, zm, 'piedra', 'yz'); M.caja(u0, d + 6., 0, u1, d + 30, Z1, 'piedra', 'yzZ')
    M.cara([(u0, d + .55, 4.85), (u1, d + .55, 4.85), (u1, d + 6., 4.85), (u0, d + 6., 4.85)], 'estuco_claro', (0, 0, -1))
    if cafe:                                               # terraza: barandal, mesas y farolitos
        barandal(M, u0 + .5, u1 - .5, d - 5.2, 0., .95, 'hierro_verde')
        for i in range(nb * 2):
            for j in range(2): mesa_cafe(M, u0 + 1.4 + i * bw / 2 + rnd.uniform(-.3, .3), d - 1.4 - j * 2.2 + rnd.uniform(-.2, .2), rnd)
    return u1


def opera(M, u0, w, luces, T, rnd, sale=3.5):
    """Pabellón central: arcada de siete arcos, columnata pareada en el piso alto, entablamento con el nombre, ático y cúpula de cobre."""
    u1 = u0 + w; d = -sale; nb = 7; bw = w / nb; cen = [u0 + (i + .5) * bw for i in range(nb)]; Z1, Z2, Z3 = 7.2, 16., 18.6
    M.panel_arco(u0, u1, 0, Z1, d, 1., 'piedra', [(c, bw - 2., 0, 3.6, 'medio') for c in cen], 'piedra', 20)
    for i in range(nb + 1):
        p = u0 + i * bw; z = .1
        while z < Z1 - .6: M.caja(max(u0, p - .95), d - .06, z, min(u1, p + .95), d, z + .56, 'piedra', 'Y'); z += .66
    for c in cen:
        M.arquivolta(c, bw - 2., 0, 3.6, 'medio', d, 'piedra', .34, .12, 20); M.prisma([(d - .28, 5.2), (d - .28, 6.0), (d, 6.0), (d, 5.2)], c - .26, c + .26, 'oro_viejo')
        M.rect(c - bw / 2 + .9, c + bw / 2 - .9, 0, 5.6, d + 3.2, 'vidrio'); M.rect(c - bw / 2 + .5, c + bw / 2 - .5, 0, 6.4, d + 5.2, 'interior')
        for x in (-1., 0, 1.): M.caja(c + x - .04, d + 3.14, 0, c + x + .04, d + 3.26, 5.6, 'oro_viejo')
        M.caja(c - bw / 2 + .9, d + 3.14, 2.9, c + bw / 2 - .9, d + 3.26, 3.0, 'oro_viejo')
        M.torno([(.0, .5), (.14, .45), (.26, .2), (.26, -.3), (.1, -.5), (.0, -.52)], c, d + 1.6, 'farol', 8, z0=5.3, suave=False); M.caja(c - .012, d + 1.588, 5.8, c + .012, d + 1.612, Z1, 'hierro')
        luces.append(((T @ Matrix.Translation((c, d + 1.6, 4.5))).translation, kelvin(2600), 300., .25))
    M.cara([(u0, d + 1., Z1 - .05), (u1, d + 1., Z1 - .05), (u1, d + 3.2, Z1 - .05), (u0, d + 3.2, Z1 - .05)], 'estuco_claro', (0, 0, -1))
    M.panel_arco(u0, u1, 0, Z1, d + 3.2, .3, 'piedra', [(c, bw - 1.8, 0, 5.6, 'recto') for c in cen], 'piedra')
    cornisa(M, u0 - .1, u1 + .1, Z1, d, .5, .5, 'piedra')
    # piso alto: logia con columnas pareadas y ventanales en arco al fondo
    zl = Z1 + .5; M.caja(u0, d - .1, zl, u1, d + 2.6, zl + .3, 'piedra')
    for i in range(nb + 1):
        p = u0 + i * bw
        for s in ((-.5, .5) if 0 < i < nb else ((.45,) if i == 0 else (-.45,))): columna(M, p + s, d + .5, zl + .3, Z2 - zl - .3, .33, 'marmol', 'oro_viejo', 16)
        M.caja(max(u0, p - 1.), d + .1, zl + .3, min(u1, p + 1.), d + .9, zl + 1.2, 'piedra')
    for c in cen:
        for k in range(-3, 4): M.torno([(.07, 0), (.12, .16), (.07, .4), (.12, .6), (.07, .78)], c + k * .42, d + .45, 'piedra', 6, z0=zl + .3)
        M.caja(c - bw / 2 + 1., d + .25, zl + 1.08, c + bw / 2 - 1., d + .65, zl + 1.22, 'piedra')
    M.panel_arco(u0, u1, zl + .3, Z2, d + 2.6, .4, 'estuco_rosa', [(c, 2.6, zl + .3, 4.6, 'medio') for c in cen], 'piedra', 16)
    for c in cen:
        M.arquivolta(c, 2.6, zl + .3, 4.6, 'medio', d + 2.6, 'piedra', .22, .08, 16); M.rect(c - 1.3, c + 1.3, zl + .3, Z2 - .5, d + 3.05, 'ventana_fuerte'); M.rect(c - 1.3, c + 1.3, zl + .3, Z2 - .5, d + 2.9, 'vidrio')
        for x in (-.45, .45): M.caja(c + x - .03, d + 2.86, zl + .3, c + x + .03, d + 2.94, zl + 6.2, 'oro_viejo')
        for z in (2., 4.6): M.caja(c - 1.3, d + 2.86, zl + .3 + z, c + 1.3, d + 2.94, zl + .37 + z, 'oro_viejo')
        luces.append(((T @ Matrix.Translation((c, d + 1.7, Z2 - 1.2))).translation, kelvin(2800), 380., .3))
    M.cara([(u0, d, Z2 - .02), (u1, d, Z2 - .02), (u1, d + 2.6, Z2 - .02), (u0, d + 2.6, Z2 - .02)], 'estuco_claro', (0, 0, -1))
    # entablamento, ático y remates
    M.caja(u0, d - .15, Z2, u1, d + 3., Z3 - .6, 'piedra', 'z'); cornisa(M, u0 - .2, u1 + .2, Z3 - .6, d - .15, .9, .8, 'piedra')
    for i in range(int(w / .8)): M.caja(u0 + i * .8 + .25, d - .85, Z3 - .85, u0 + i * .8 + .6, d - .15, Z3 - .6, 'piedra', 'Y')
    za = Z3 + .2; M.caja(u0 + 1., d + .3, za, u1 - 1., d + 3., za + 2.6, 'piedra', 'z'); cornisa(M, u0 + .9, u1 - .9, za + 2.6, d + .3, .4, .4, 'piedra')
    for i, c in enumerate(cen):
        M.torno([(.0, 0), (.75, 0), (.75, .06), (.6, .1), (.0, .1)], c, d + .3, 'oro', 16, z0=za + 1.3, ey=.12, suave=False)
        M.caja(c - bw / 2 + .5, d + .26, za + .35, c - bw / 2 + .7, d + .3, za + 2.3, 'oro_viejo', 'Y')
    for u in (u0 + 1.8, u1 - 1.8):                         # grupos dorados de las esquinas (simplificados: pedestal, figura y alas)
        M.caja(u - 1., d + .5, za + 3., u + 1., d + 2.5, za + 3.9, 'piedra'); M.torno([(.5, 0), (.55, .5), (.3, 1.4), (.42, 2.), (.25, 2.6), (.3, 3.), (.0, 3.3)], u, d + 1.5, 'oro', 12, z0=za + 3.9)
        for s in (-1, 1): M.cara([(u, d + 1.5, za + 6.), (u + s * 1.7, d + 1.7, za + 7.6), (u + s * .9, d + 1.6, za + 5.8)], 'oro', (0, -1, 0))
    for u, n in ((u0, -1), (u1, 1)): M.cara([(u, d, 0), (u, 3.5, 0), (u, 3.5, Z3 - .6), (u, d, Z3 - .6)], 'piedra', (n, 0, 0))
    M.caja(u0, d + 3., Z1, u1, 36, Z3 + 2., 'piedra', 'yz'); M.caja(u0, d + 5.2, 0, u1, 36, Z1, 'piedra', 'yzZ')
    # cúpula de cobre verde con linterna dorada
    c = (u0 + u1) / 2; cd = d + 15.; rc = 9.5; z = Z3 + 2.
    M.torno([(rc + .8, 0), (rc + .8, 1.), (rc + .2, 1.), (rc + .2, 3.4), (rc + .6, 3.5), (rc + .6, 4.), (rc, 4.)], c, cd, 'piedra', 24, z0=z, suave=False)
    for k in range(12):
        a = (k + .5) * math.pi / 6; rr = (rc + .22) * math.cos(math.pi / 24); x, y = c + rr * math.cos(a), cd + rr * math.sin(a); tx, ty = -math.sin(a), math.cos(a)
        M.cara([(x - tx * .8, y - ty * .8, z + 1.4), (x + tx * .8, y + ty * .8, z + 1.4), (x + tx * .8, y + ty * .8, z + 3.1), (x - tx * .8, y - ty * .8, z + 3.1)], 'ventana_fuerte', (math.cos(a), math.sin(a), 0))
    cupula(M, c, cd, z + 4., rc, 'cobre', 'media', 40); zc = z + 4. + rc
    M.torno([(1.6, -.3), (1.6, .3), (1.2, .3), (1.2, 2.4), (1.5, 2.5), (.9, 3.3), (.2, 3.9), (.12, 5.2), (.0, 5.6)], c, cd, 'oro', 12, z0=zc)
    luces.append(((T @ Matrix.Translation((c, d - 10., .4))).translation, kelvin(3000), 14000., .2, (T @ Matrix.Translation((c, d, 13.))).translation, 85.))
    return u1


def arco_triunfo(M, cu, cd, luces, T, w=30., prof=14.5, h=33.):
    """Arco de triunfo a dos tercios, retirado de la banqueta."""
    u0, u1 = cu - w / 2, cu + w / 2; d0, d1 = cd - prof / 2, cd + prof / 2
    for d, n in ((d0, (0, -1, 0)), (d1, (0, 1, 0))):
        M.panel_arco(u0, u1, 0, h, d, prof / 2 * (1 if d == d0 else -1), 'piedra', [(cu, 9.8, 0, 14.5, 'medio')], 'piedra', 24, frente=n)
    for u, n in ((u0, (-1, 0, 0)), (u1, (1, 0, 0))): M.cara([(u, d0, 0), (u, d1, 0), (u, d1, h), (u, d0, h)], 'piedra', n)
    M.cara([(u0, d0, h), (u1, d0, h), (u1, d1, h), (u0, d1, h)], 'piedra', (0, 0, 1))
    M.arquivolta(cu, 9.8, 0, 14.5, 'medio', d0, 'piedra', .6, .2, 24)
    for z, s, a in ((21.5, .7, .8), (24.5, .5, .5), (h - 1., 1.1, 1.)): cornisa(M, u0 - .1, u1 + .1, z, d0, s, a, 'piedra')
    for s in (-1, 1):                                       # grupos escultóricos de los machones y relieves altos
        M.caja(cu + s * 10. - 2.6, d0 - 1.1, 0, cu + s * 10. + 2.6, d0, 3.2, 'piedra'); M.torno([(1.9, 0), (1.6, 2.5), (1.0, 5.), (1.3, 6.5), (.5, 8.), (.0, 8.6)], cu + s * 10., d0 - .3, 'piedra', 10, z0=3.2, ey=.45)
        M.caja(cu + s * 10. - 2.8, d0 - .12, 14.5, cu + s * 10. + 2.8, d0, 20.5, 'piedra', 'Y')
    for i in range(20): M.caja(u0 + .8 + i * 1.47, d0 - .1, 25.6, u0 + 1.7 + i * 1.47, d0, 31., 'piedra', 'Y')
    for s in (-1, 1): luces.append(((T @ Matrix.Translation((cu + s * 10., d0 - 6., .5))).translation, kelvin(3100), 22000., .25, (T @ Matrix.Translation((cu + s * 6., d0, 20.))).translation, 70.))
    luces.append(((T @ Matrix.Translation((cu, cd, .5))).translation, kelvin(2700), 6000., .4, (T @ Matrix.Translation((cu, cd, 14.))).translation, 110.))


def fuente(M, cu, cd, luces, T, r=4.6):
    """Fuente de la plaza (como la Fontaine des Mers): pila blanca, dos platos de bronce verde con figuras y caídas de agua."""
    M.torno([(r, 0), (r, .85), (r + .12, .9), (r + .12, 1.02), (r - .42, 1.02), (r - .42, .15)], cu, cd, 'marmol', 40, suave=False)
    for i in range(8):                                                              # pilastras de la pila
        a = i * math.pi / 4 + math.pi / 8; M.caja(cu + r * math.cos(a) - .32, cd + r * math.sin(a) - .32, 0, cu + r * math.cos(a) + .32, cd + r * math.sin(a) + .32, 1.12, 'marmol')
    M.torno([(0.0, .72), (r - .42, .72)], cu, cd, 'agua_fuente', 40)
    M.torno([(1.9, .3), (1.9, .95), (1.5, 1.05), (1.25, 1.5), (.95, 2.5), (.8, 3.3)], cu, cd, 'cobre', 20)
    for i in range(6):                                                              # figuras sentadas alrededor del pedestal
        a = i * math.pi / 3; x, y = cu + 1.7 * math.cos(a), cd + 1.7 * math.sin(a)
        M.torno([(0.0, 0), (.42, .05), (.5, .5), (.36, .95), (.3, 1.3), (.16, 1.42), (.2, 1.6), (.12, 1.78), (0.0, 1.82)], x, y, 'cobre', 10, z0=1.0)
    M.torno([(.8, 3.3), (1.4, 3.42), (2.9, 3.85), (3.25, 4.12), (3.3, 4.3), (3.12, 4.3), (2.7, 4.05), (.6, 3.75)], cu, cd, 'cobre', 32)       # plato grande
    M.torno([(.6, 3.75), (.55, 4.4), (.75, 4.6), (.5, 5.2), (.42, 5.9)], cu, cd, 'cobre', 14)
    for i in range(4):
        a = i * math.pi / 2 + .5; M.torno([(0.0, 0), (.26, .05), (.3, .4), (.2, .8), (.1, .95), (.13, 1.1), (0.0, 1.2)], cu + .85 * math.cos(a), cd + .85 * math.sin(a), 'cobre', 8, z0=4.25)
    M.torno([(.42, 5.9), (.8, 6.), (1.65, 6.28), (1.85, 6.5), (1.75, 6.52), (1.4, 6.34), (.3, 6.2)], cu, cd, 'cobre', 26)                         # plato chico
    M.torno([(.3, 6.2), (.22, 6.8), (.36, 7.), (.14, 7.3), (0.0, 7.7)], cu, cd, 'cobre', 10)
    M.torno([(3.28, 4.28), (3.36, 3.2), (3.5, .74)], cu, cd, 'chorro', 40); M.torno([(1.82, 6.5), (1.9, 5.6), (2.05, 4.32)], cu, cd, 'chorro', 28)  # caídas de agua
    M.torno([(.12, 7.6), (.3, 7.0), (.6, 6.5)], cu, cd, 'chorro', 12)
    for i in range(4):
        a = i * math.pi / 2 + math.pi / 4; p = T @ Matrix.Translation((cu + 3.6 * math.cos(a), cd + 3.6 * math.sin(a), .9))
        luces.append((p.translation, (.8, 1., .95), 900., .1, (T @ Matrix.Translation((cu, cd, 4.5))).translation, 70.))


def paris(T, semilla=11):
    """Arma el frente del Paris. T = marco de fachada, ya retirado de la banqueta para dejar la plaza."""
    rnd = random.Random(semilla); M = Malla(); luces = []
    arco_triunfo(M, 16., 12., luces, T)
    u = ala_francesa(M, 34., 8, luces, T, rnd, cafe=True)
    uo = u; u = opera(M, u, 38., luces, T, rnd)
    u = ala_francesa(M, u, 8, luces, T, rnd)
    # farolas de la plaza y reflectores de piso
    for i in range(18):
        if abs(30. + i * 7.2 - (uo + 19.)) > 6.5: farola(M, 30. + i * 7.2, -7.2 if 74 < 30. + i * 7.2 < 112 else -6.2, luces, T)
    fuente(M, uo + 19., -9.2, luces, T)
    est = []
    for i, letra in enumerate('PARIS'):                                             # estandartes azules entre las columnas del piso alto
        c = uo + (i + 1.5) * 38. / 7; M.caja(c - .62, -3.86, 8.6, c + .62, -3.82, 14.2, 'estandarte'); M.caja(c - .7, -3.9, 14.2, c + .7, -3.78, 14.3, 'oro_viejo'); est.append((letra, c))
    for i in range(16):
        x = 36.5 + i * 5. + (38. if i >= 8 else 0.)
        luces.append(((T @ Matrix.Translation((x, -1.8, .25))).translation, kelvin(3000), 1300., .12, (T @ Matrix.Translation((x, .2, 11.))).translation, 60.))
    objs = [M.obj('paris_fachada', T)]
    objs.append(texto('PARIS', 'playfair.ttf', 1.7, 'letra_oro', T @ Matrix.Translation((uo + 19., -3.72, 16.45)), .1, 'paris_letrero'))
    for letra, c in est: objs.append(texto(letra, 'playfair.ttf', .95, 'letra_rosa', T @ Matrix.Translation((c, -3.87, 11.)), .02, 'paris_estandarte_' + letra))
    objs.append(texto('CAFÉ · BRASSERIE', 'playfair.ttf', .5, 'letra', T @ Matrix.Translation((54., -.12, 5.35)), .04, 'paris_cafe'))
    for i, l in enumerate(luces):
        if len(l) == 4: foco(f'paris_luz{i}', l[0], l[1], l[2], l[3])
        else: foco(f'paris_reflector{i}', l[0], l[1], l[2], l[3], 'SPOT', l[4], l[5])
    return objs
