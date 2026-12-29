"""Frente del Paris sobre el Strip (abrió en 1999), como se veía en 2000–2005. De norte a sur, igual que en las fotos:
pabellón tipo Louvre con su ala y el café, la torre (sus dos patas del frente bajan a la plaza; entre ellas el edificio es
bajo y deja ver el arco de la base), la Ópera con su cúpula rebajada de piedra y cupulines verdes en los pabellones de
esquina, el acceso de coches con su fuente larga y, remetido al fondo, el arco de triunfo. El globo está en letreros.py
y la torre en torre.py. Detrás va el hotel: losa crema con mansarda azul.

Marco de fachada: u = metros hacia el sur desde el extremo norte, d = fondo (negativo = hacia la avenida), z = altura.
La cuadra del modelo mide 170 m y la real más de 250: las piezas guardan su orden y sus alturas, pero la Ópera y el ala
norte van comprimidas a lo largo (interpretación obligada por el tamaño de la torre, que sí va a escala).
"""
import math, os, random
from mathutils import Matrix
from base import Malla, columna, texto, foco, kelvin
from torre import perfil

P = 'pa_piedra'                 # piedra beige tostado de todo el conjunto
TU, TD = 54., 25.               # centro de la torre en el marco de fachada (arma.py la coloca en PX + TD, 320 - TU)
OU, OW, OD = 84., 46., 7.5      # Ópera: borde norte, ancho y plano del frente


# ---------------------------------------------------------------- piezas chicas
def cornisa(M, u0, u1, z, d, sale=.45, alto=.5, mat=P):
    M.prisma([(d, z), (d - sale * .25, z), (d - sale * .3, z + alto * .25), (d - sale * .7, z + alto * .55), (d - sale, z + alto * .75), (d - sale, z + alto), (d, z + alto)], u0, u1, mat)


def barandal(M, u0, u1, d0, z, alto=1.0, mat='hierro'):
    """Barandal de hierro al frente de un balcón o de la terraza."""
    M.caja(u0, d0, z + alto - .05, u1, d0 + .05, z + alto, mat); M.caja(u0, d0, z + .08, u1, d0 + .04, z + .12, mat)
    n = int((u1 - u0) / .13)
    for i in range(n + 1): x = u0 + i * (u1 - u0) / n; M.caja(x - .01, d0 + .01, z + .1, x + .01, d0 + .03, z + alto - .04, mat, 'zZ')


def puerta(M, c, d, w, h, mat='marco_oscuro', hp=2.4, wp=1.5):
    """Aparador con la puerta de en medio: vidrios a los lados, montante arriba y marco."""
    a = w / 2
    M.rect(c - a, c + a, 0, h, d + .2, 'vidrio')
    for x in (-a, -wp / 2, wp / 2, a - .06): M.caja(c + x, d + .16, 0, c + x + .06, d + .26, h, mat)
    for z in (hp, h - .06): M.caja(c - a, d + .16, z, c + a, d + .26, z + .06, mat)


def interior(M, u0, u1, d0, d1, z1):
    """Local encendido detrás de un vano: fondo luminoso cálido, piso y plafón."""
    M.rect(u0, u1, 0, z1, d1, 'interior'); M.cara([(u0, d0, .02), (u1, d0, .02), (u1, d1, .02), (u0, d1, .02)], 'alfombra', (0, 0, 1))
    M.cara([(u0, d0, z1), (u1, d0, z1), (u1, d1, z1), (u0, d1, z1)], 'estuco_claro', (0, 0, -1))
    for u, n in ((u0, 1), (u1, -1)): M.cara([(u, d0, 0), (u, d1, 0), (u, d1, z1), (u, d0, z1)], 'estuco_claro', (n, 0, 0))


def pilastra(M, u, d, z0, z1, mat=P, w=.55, sale=.14):
    M.caja(u - w / 2, d - sale, z0, u + w / 2, d, z1 - .45, mat, 'Y'); M.caja(u - w / 2 - .06, d - sale - .04, z0, u + w / 2 + .06, d, z0 + .35, mat, 'Y')
    M.caja(u - w / 2 - .1, d - sale - .08, z1 - .45, u + w / 2 + .1, d, z1, mat, 'Y')


def fronton(M, cu, z, w, d, mat=P, curvo=False, alto=.48):
    """Frontón sobre una ventana: triangular o curvo."""
    M.caja(cu - w / 2, d - .22, z, cu + w / 2, d, z + .14, mat, 'Y')
    if curvo:
        n = 8; Q = [(cu - w / 2 + w * i / n, z + .14 + alto * .88 * math.sin(math.pi * i / n)) for i in range(n + 1)]
    else: Q = [(cu - w / 2, z + .14), (cu, z + .14 + alto), (cu + w / 2, z + .14)]
    for i in range(len(Q) - 1):
        (a, za), (b, zb) = Q[i], Q[i + 1]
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


def almohadillado(M, a, b, d, z1, alto=.52, paso=.62):
    z = .1
    while z < z1 - .5: M.caja(a, d - .05, z, b, d, z + alto, P, 'Y'); z += paso


def farol(M, u, d, luces, T, z0=0., watts=380.):
    """Farol de la plaza: un solo farol hexagonal sobre poste verde."""
    M.torno([(.2, 0), (.2, .3), (.11, .45), (.085, 1.0), (.06, 1.1), (.055, 3.3), (.1, 3.4), (.05, 3.5)], u, d, 'hierro_verde', 8, z0=z0)
    M.torno([(.1, 3.5), (.2, 3.62), (.27, 4.2)], u, d, 'farol', 6, z0=z0, suave=False)
    M.torno([(.21, 3.6), (.21, 3.66), (.0, 3.66)], u, d, 'hierro_verde', 6, z0=z0, suave=False)
    M.torno([(.31, 4.2), (.3, 4.28), (.12, 4.5), (.04, 4.72), (.0, 4.8)], u, d, 'hierro_verde', 6, z0=z0, suave=False)
    for k in range(6): a = k * math.pi / 3; M.caja(u + .235 * math.cos(a) - .012, d + .235 * math.sin(a) - .012, z0 + 3.6, u + .235 * math.cos(a) + .012, d + .235 * math.sin(a) + .012, z0 + 4.22, 'hierro_verde', 'zZ')
    if watts: luces.append(((T @ Matrix.Translation((u, d, z0 + 4.95))).translation, kelvin(2900), watts, .25))


def arbolito(M, u, d, rnd, z0=0.):
    """Arbolito de copa redonda en su arriate."""
    h = rnd.uniform(1.9, 2.3); r = rnd.uniform(1.35, 1.7)
    M.caja(u - .7, d - .7, z0, u + .7, d + .7, z0 + .3, P, 'z'); M.torno([(.09, .3), (.07, h + .4)], u, d, 'madera', 6, z0=z0)
    Q = [(r * math.sin(math.pi * i / 8) * (1. + .08 * math.sin(i * 2.7)), -r * math.cos(math.pi * i / 8) * 1.08) for i in range(9)]; Q[0] = (0., Q[0][1]); Q[-1] = (0., Q[-1][1])
    M.torno(Q, u, d, 'pa_follaje', 10, z0=z0 + h + r * .95)
    for k in range(5): a = rnd.uniform(0, 6.28); M.torno([(0., -.6), (.55, -.3), (.7, .1), (.4, .5), (0., .65)], u + r * .62 * math.cos(a), d + r * .62 * math.sin(a), 'pa_follaje', 6, z0=z0 + h + r * rnd.uniform(.6, 1.3))


def mesa_cafe(M, u, d, rnd, z0=0.):
    M.torno([(.24, 0), (.03, .04), (.03, .7), (.38, .72), (.38, .75), (.0, .75)], u, d, 'marmol', 12, z0=z0)
    for k in range(rnd.choice((2, 2, 3))):
        a = rnd.uniform(0, 6.28) + k * 2.2; x, y = u + .62 * math.cos(a), d + .62 * math.sin(a)
        M.torno([(.19, .44), (.2, .47), (.0, .47)], x, y, 'mimbre', 8, z0=z0); M.torno([(.015, 0), (.015, .45)], x + .12, y + .12, 'hierro', 4, z0=z0); M.torno([(.015, 0), (.015, .45)], x - .12, y - .12, 'hierro', 4, z0=z0)
        M.caja(x - .2 + .34 * math.cos(a) * .5, y - .02 + .34 * math.sin(a) * .5, z0 + .47, x + .2 + .34 * math.cos(a) * .5, y + .02 + .34 * math.sin(a) * .5, z0 + .9, 'mimbre')


def estatua(M, u, d, z, alto=3.3, alas=True, mat='cobre'):
    """Figura alada de bronce con pátina verde (simplificada: cuerpo de torno y dos alas)."""
    k = alto / 3.3
    M.torno([(.5 * k, 0), (.55 * k, .5 * k), (.3 * k, 1.4 * k), (.42 * k, 2. * k), (.25 * k, 2.6 * k), (.3 * k, 3. * k), (.0, 3.3 * k)], u, d, mat, 10, z0=z)
    if alas:
        for s in (-1, 1):
            M.cara([(u, d, z + 2.1 * k), (u + s * 1.7 * k, d + .2, z + 3.7 * k), (u + s * .9 * k, d + .1, z + 1.9 * k)], mat, (0, -1, 0))
            M.cara([(u, d + .02, z + 2.1 * k), (u + s * 1.7 * k, d + .22, z + 3.7 * k), (u + s * .9 * k, d + .12, z + 1.9 * k)], mat, (0, 1, 0))


# ---------------------------------------------------------------- cuerpos
def ala_francesa(M, u0, nb, luces, T, rnd, bw=5., cafe=False, d=0., fondo=30.):
    """Ala de palacio: planta baja almohadillada con arcos, piso noble con ventanas y frontones, cornisa con modillones, balaustrada y mansarda."""
    u1 = u0 + nb * bw; Z1, Z2 = 6.2, 12.6; cen = [u0 + (i + .5) * bw for i in range(nb)]
    M.panel_arco(u0, u1, 0, Z1, d, .55, P, [(c, 3.1, 0, 3.0, 'medio') for c in cen], P, 18)
    for i in range(nb + 1): p = u0 + i * bw; almohadillado(M, max(u0, p - .85), min(u1, p + .85), d, Z1)
    for i, c in enumerate(cen):
        M.arquivolta(c, 3.1, 0, 3.0, 'medio', d, P, .3, .1, 18)
        M.prisma([(d - .22, 4.45), (d - .22, 5.15), (d, 5.15), (d, 4.45)], c - .22, c + .22, P)          # clave
        puerta(M, c, d + .3, 3.1, 4.6); interior(M, c - 2.4, c + 2.4, d + .56, d + 6., 4.8)
        luces.append(((T @ Matrix.Translation((c, d + 2.6, 4.2))).translation, kelvin(3200), 220., .5))
        if cafe or i % 2 == 0: toldo(M, c, 3.15, 3.7, d - .1, 'toldo_rojo')
    cornisa(M, u0, u1, Z1, d, .4, .42)
    # piso noble
    M.panel_arco(u0, u1, Z1 + .42, Z2, d, .32, P, [(c, 1.9, 7.5, 3.5, 'recto') for c in cen], P)
    for i, c in enumerate(cen):
        M.arquivolta(c, 1.9, 7.5, 3.5, 'recto', d, P, .2, .07); fronton(M, c, 11.35, 2.7, d, P, i % 2 == 1); ventana(M, c, 7.5, 1.9, 3.5, d, rnd, .35)
        M.caja(c - 1.3, d - .5, 7.3, c + 1.3, d, 7.5, P); barandal(M, c - 1.25, c + 1.25, d - .45, 7.5, .95)
    for i in range(nb + 1): pilastra(M, min(u1 - .3, max(u0 + .3, u0 + i * bw)), d, Z1 + .42, Z2)
    cornisa(M, u0, u1, Z2, d, .8, .75)
    for i in range(int((u1 - u0) / .7)): M.caja(u0 + i * .7 + .2, d - .62, Z2 - .22, u0 + i * .7 + .5, d, Z2, P, 'Y')        # modillones
    # balaustrada
    zb = Z2 + .75; M.caja(u0, d - .35, zb, u1, d - .05, zb + .18, P); M.caja(u0, d - .38, zb + .85, u1, d - .02, zb + 1.0, P)
    for i in range(nb + 1): p = u0 + i * bw; M.caja(max(u0, p - .3), d - .4, zb + .18, min(u1, p + .3), d, zb + .85, P)
    for i in range(int((u1 - u0) / .42)):
        x = u0 + i * .42 + .21
        if abs((x - u0) % bw) < .4 or abs((x - u0) % bw - bw) < .4: continue
        M.torno([(.06, 0), (.1, .14), (.06, .34), (.1, .5), (.06, .67)], x, d - .2, P, 6, z0=zb + .18)
    # mansarda de pizarra con lucarnas y remate de zinc
    zm = zb; d0, d1 = d + .5, d + 3.4; zt = zm + 5.2
    M.cara([(u0, d0, zm), (u1, d0, zm), (u1, d1, zt), (u0, d1, zt)], 'pizarra', (0, -1, .5))
    M.caja(u0, d1 - .15, zt - .1, u1, d1 + .25, zt + .25, 'zinc'); M.caja(u0, d1, zm, u1, d + fondo, zt, 'zinc', 'yz')
    for s, u in ((-1, u0), (1, u1)): M.cara([(u, d0, zm), (u, d1, zt), (u, d + fondo, zt), (u, d + fondo, zm)], 'pizarra', (s, 0, 0))
    for i, c in enumerate(cen):
        M.caja(c - .85, d + .55, zm + .3, c + .85, d + 2.4, zm + 2.7, P, 'Y'); M.rect(c - .55, c + .55, zm + .7, zm + 2.3, d + .54, 'ventana' if rnd.random() < .3 else 'vidrio_oscuro')
        M.caja(c - .03, d + .5, zm + .7, c + .03, d + .56, zm + 2.3, 'marco'); fronton(M, c, zm + 2.7, 1.9, d + .55, 'zinc', True)
    for i in range(0, nb + 1, 2):
        p = min(u1 - .7, max(u0 + .7, u0 + i * bw)); M.caja(p - .6, d + 4.5, zt, p + .6, d + 5.5, zt + 2.4, 'ladrillo'); M.caja(p - .7, d + 4.4, zt + 2.4, p + .7, d + 5.6, zt + 2.6, P)
    # cuerpo y testeros
    M.caja(u0, d + .32, Z1, u1, d + fondo, zm, P, 'yz'); M.caja(u0, d + 6., 0, u1, d + fondo, Z1, P, 'yzZ')
    for u, n in ((u0, -1), (u1, 1)):
        M.cara([(u, d, 0), (u, d + 6., 0), (u, d + 6., Z1 + .42), (u, d, Z1 + .42)], P, (n, 0, 0)); M.cara([(u, d, Z1), (u, d + .32, Z1), (u, d + .32, zm), (u, d, zm)], P, (n, 0, 0))
    if cafe:                                               # terraza: barandal, mesas y sombrillas rojas
        barandal(M, u0 + .5, u1 - .5, d - 5.2, 0., .95, 'hierro_verde')
        for i in range(nb * 2):
            for j in range(2):
                x, y = u0 + 1.4 + i * bw / 2 + rnd.uniform(-.3, .3), d - 1.4 - j * 2.2 + rnd.uniform(-.2, .2); mesa_cafe(M, x, y, rnd)
                if (i + j) % 2 == 0: M.torno([(.02, 0), (.02, 2.3)], x, y, 'hierro', 5); M.torno([(1.25, 2.05), (.0, 2.6)], x, y, 'toldo_rojo', 8, suave=False)
    return u1


def cafe_toldo(M, u0, u1, d0, d1, luces, T, rnd):
    """El café al pie del ala: un toldo rojo grande de un agua sobre estructura verde con vidrio, mesas debajo y sombrillas rojas al lado."""
    za, zb = 5.7, 3.5
    M.cara([(u0, d0, za), (u1, d0, za), (u1, d1, zb), (u0, d1, zb)], 'toldo_rojo', (0, -.3, 1)); M.cara([(u0, d0, za - .04), (u1, d0, za - .04), (u1, d1, zb - .04), (u0, d1, zb - .04)], 'toldo_rojo', (0, .3, -1))
    M.caja(u0, d1 - .05, zb - .55, u1, d1, zb, 'toldo_rojo')
    for u, n in ((u0, -1), (u1, 1)): M.cara([(u, d0, za), (u, d1, zb), (u, d1, zb - .55), (u, d0, zb - .55)], 'toldo_rojo', (n, 0, 0))
    n = int((u1 - u0) / 3.1)
    for i in range(n + 1):
        x = u0 + .15 + (u1 - u0 - .3) * i / n; M.caja(x - .08, d1 + .1, 0, x + .08, d1 + .26, zb - .5, 'hierro_verde', 'z')
    M.caja(u0 + .1, d1 + .12, 0, u1 - .1, d1 + .24, .5, 'hierro_verde'); M.rect(u0 + .15, u1 - .15, .5, 1.15, d1 + .18, 'pa_vidrio_verde')
    M.caja(u0 + .1, d1 + .1, zb - .75, u1 - .1, d1 + .26, zb - .5, 'hierro_verde')
    for i in range(int((u1 - u0) / 2.3)):
        for j in range(3): mesa_cafe(M, u0 + 1.3 + i * 2.3 + rnd.uniform(-.2, .2), d1 + 1.4 + j * 2.3 + rnd.uniform(-.2, .2), rnd)
    for i in range(6):                                       # sombrillas rojas frente al pabellón de esquina
        for j in range(2):
            x, y = u0 - 3. - i * 2.9, d1 + 1. + j * 2.9; mesa_cafe(M, x, y, rnd); M.torno([(.02, 0), (.02, 2.4)], x, y, 'hierro', 5); M.torno([(1.4, 2.1), (.0, 2.75)], x, y, 'toldo_rojo', 8, suave=False)
    for i in range(4): luces.append(((T @ Matrix.Translation((u0 + (u1 - u0) * (i + .5) / 4, (d0 + d1) / 2, 3.6))).translation, kelvin(2900), 300., .3))


def pabellon_louvre(M, u0, u1, d, luces, T, rnd, fondo=11.):
    """Pabellón de esquina tipo Louvre: tres pisos de piedra y mansarda alta de pizarra con lucarna de óculo."""
    c = (u0 + u1) / 2; w = u1 - u0; Z1, Z2, Z3 = 6.2, 12.6, 19.; cen = [u0 + w * .27, u1 - w * .27]; cw = [u0 + w * (i + .5) / 3 for i in range(3)]
    M.panel_arco(u0, u1, 0, Z1, d, .55, P, [(x, 3.1, 0, 3.0, 'medio') for x in cen], P, 18)
    for a, b in ((u0, u0 + .9), (c - .9, c + .9), (u1 - .9, u1)): almohadillado(M, a, b, d, Z1)
    for x in cen:
        M.arquivolta(x, 3.1, 0, 3.0, 'medio', d, P, .3, .1, 18); M.rect(x - 1.55, x + 1.55, 0, 4.6, d + .5, 'vidrio_oscuro')
        for k in (-.78, 0., .78): M.caja(x + k - .03, d + .44, 0, x + k + .03, d + .5, 4.5, 'hierro_verde', 'zZ')
        M.caja(x - 1.55, d + .44, 3.0, x + 1.55, d + .5, 3.07, 'hierro_verde')
    cornisa(M, u0 - .1, u1 + .1, Z1, d, .4, .42)
    M.panel_arco(u0, u1, Z1 + .42, Z2, d, .32, P, [(x, 1.8, 7.5, 3.5, 'recto') for x in cw], P)
    M.panel_arco(u0, u1, Z2, Z3, d, .32, P, [(x, 1.7, 14., 3.2, 'medio') for x in cw], P, 12)
    for i, x in enumerate(cw):
        M.arquivolta(x, 1.8, 7.5, 3.5, 'recto', d, P, .2, .07); fronton(M, x, 11.35, 2.6, d, P, i == 1); ventana(M, x, 7.5, 1.8, 3.5, d, rnd, .3)
        M.arquivolta(x, 1.7, 14., 3.2, 'medio', d, P, .2, .07, 12); ventana(M, x, 14., 1.7, 4.1, d, rnd, .3)
    for x in (u0 + .32, u0 + w / 3, u0 + 2 * w / 3, u1 - .32): pilastra(M, x, d, Z1 + .42, Z3)
    cornisa(M, u0 - .3, u1 + .3, Z3, d, .9, .8)
    for i in range(int(w / .7)): M.caja(u0 + i * .7 + .2, d - .7, Z3 - .25, u0 + i * .7 + .5, d, Z3, P, 'Y')
    M.caja(u0, d, 0, u1, d + fondo, Z3 + .8, P, 'yz'); M.caja(u0 - .3, d, Z3, u1 + .3, d + fondo + .3, Z3 + .8, P, 'y')
    # mansarda alta
    zm = Z3 + .8; zt = zm + 8.6; i1 = 3.1; a0, a1, b0, b1 = u0 + .3, u1 - .3, d + .3, d + fondo - .3
    A = [(a0, b0, zm), (a1, b0, zm), (a1, b1, zm), (a0, b1, zm)]; B = [(a0 + i1, b0 + i1, zt), (a1 - i1, b0 + i1, zt), (a1 - i1, b1 - i1, zt), (a0 + i1, b1 - i1, zt)]
    for i, n in enumerate(((0, -1, .4), (1, 0, .4), (0, 1, .4), (-1, 0, .4))): j = (i + 1) % 4; M.cara([A[i], A[j], B[j], B[i]], 'pizarra', n)
    M.caja(a0 + i1 - .25, b0 + i1 - .25, zt - .1, a1 - i1 + .25, b1 - i1 + .25, zt + .35, 'zinc')
    for x in (a0 + i1, a1 - i1): M.torno([(.12, 0), (.05, 1.2), (.0, 1.6)], x, b0 + i1, 'zinc', 6, z0=zt + .35)
    M.caja(c - 1.6, d + .25, zm, c + 1.6, d + 2.8, zm + 4.3, P); fronton(M, c, zm + 4.3, 3.6, d + .25, P, True, 1.1)       # lucarna
    M.cara([(c + .85 * math.cos(k * math.pi / 8), d + .24, zm + 2.5 + .85 * math.sin(k * math.pi / 8)) for k in range(16)], 'vidrio_oscuro', (0, -1, 0))
    for s in (-1, 1): M.caja(c + s * 3.4 - .5, d + 3.6, zt - 1., c + s * 3.4 + .5, d + 4.6, zt + 2., P)                 # chimeneas
    for x in (u0 + 2.5, u1 - 2.5): luces.append(((T @ Matrix.Translation((x, d - 2., .3))).translation, kelvin(3600), 2600., .12, (T @ Matrix.Translation((x, d + .2, 14.))).translation, 70.))


def cuerpo_bajo(M, u0, u1, d, fondo, luces, T, h=10.):
    """El edificio bajo entre las dos patas del frente: arcada de entrada al casino con toldos rojos, cornisa y pretil."""
    nb = 5; bw = (u1 - u0) / nb; cen = [u0 + (i + .5) * bw for i in range(nb)]; Z1 = 7.6; wa = bw - 1.8
    M.panel_arco(u0, u1, 0, Z1, d, .6, P, [(c, wa, 0, 3.4, 'medio') for c in cen], P, 18)
    for i in range(nb + 1): p = u0 + i * bw; almohadillado(M, max(u0, p - .8), min(u1, p + .8), d, Z1)
    for c in cen:
        M.arquivolta(c, wa, 0, 3.4, 'medio', d, P, .3, .1, 18); M.prisma([(d - .22, 4.9), (d - .22, 5.7), (d, 5.7), (d, 4.9)], c - .24, c + .24, P)
        puerta(M, c, d + .4, wa, 5.1); interior(M, c - bw / 2 + .2, c + bw / 2 - .2, d + .66, d + 6.5, 5.6); toldo(M, c, 3.3, wa + .5, d - .1, 'toldo_rojo', 1.5)
        luces.append(((T @ Matrix.Translation((c, d + 2.8, 4.6))).translation, kelvin(3200), 260., .5))
    cornisa(M, u0 - .15, u1 + .15, Z1, d, .6, .6)
    M.caja(u0, d + .05, Z1 + .6, u1, d + .55, h - .25, P); cornisa(M, u0 - .1, u1 + .1, h - .25, d + .05, .3, .25)
    M.caja(u0, d + .6, 0, u1, d + fondo, h - 1., P, 'yzZ'); M.cara([(u0, d + .55, h - 1.), (u1, d + .55, h - 1.), (u1, d + fondo, h - 1.), (u0, d + fondo, h - 1.)], 'pa_techo', (0, 0, 1))
    for u, n in ((u0, -1), (u1, 1)): M.cara([(u, d, 0), (u, d + .6, 0), (u, d + .6, Z1 + .6), (u, d, Z1 + .6)], P, (n, 0, 0))
    for x in (u0 + bw, u1 - bw): luces.append(((T @ Matrix.Translation((x, d - 2.2, .3))).translation, kelvin(3600), 1800., .12, (T @ Matrix.Translation((x, d + .2, 8.))).translation, 75.))


def pabellon_verde(M, u0, u1, d0, d1, luces, T, h=4.4):
    """Pabellón bajo de techo de cobre verde al pie de la pata suroeste: la pata lo atraviesa y sale por el techo."""
    M.caja(u0 + .2, d0 + .2, 0, u1 - .2, d1 - .2, h, 'vidrio_oscuro', 'zZ'); M.caja(u0, d0, 0, u1, d1, .55, P, 'z'); M.caja(u0 - .15, d0 - .15, h, u1 + .15, d1 + .15, h + .45, P)
    nu = max(1, round((u1 - u0) / 3.2)); nd = max(1, round((d1 - d0) / 3.2))
    for i in range(nu + 1):
        x = u0 + (u1 - u0) * i / nu
        for y in (d0, d1): M.caja(x - .3, y - .3, 0, x + .3, y + .3, h, P, 'zZ')
        if i < nu:
            for k in (1, 2, 3):
                xx = x + (u1 - u0) / nu * k / 4
                for y in (d0, d1): M.caja(xx - .03, y + (.12 if y == d0 else -.24), .55, xx + .03, y + (.24 if y == d0 else -.12), h, 'hierro_verde', 'zZ')
    for j in range(1, nd):
        y = d0 + (d1 - d0) * j / nd
        for x in (u0, u1): M.caja(x - .3, y - .3, 0, x + .3, y + .3, h, P, 'zZ')
    for j in range(nd):
        for k in (1, 2, 3):
            yy = d0 + (d1 - d0) * (j + k / 4) / nd
            for x in (u0, u1): M.caja(x + (.12 if x == u0 else -.24), yy - .03, .55, x + (.24 if x == u0 else -.12), yy + .03, h, 'hierro_verde', 'zZ')
    Q = [(-.5, h + .45), (.25, h + 1.2), (1.3, h + 1.75), (2.8, h + 2.0)]                # techo de cobre: alero, cuarto bocel y azotea
    for (i0, z0), (i1, z1) in zip(Q, Q[1:]):
        A = [(u0 + i0, d0 + i0, z0), (u1 - i0, d0 + i0, z0), (u1 - i0, d1 - i0, z0), (u0 + i0, d1 - i0, z0)]; B = [(u0 + i1, d0 + i1, z1), (u1 - i1, d0 + i1, z1), (u1 - i1, d1 - i1, z1), (u0 + i1, d1 - i1, z1)]
        for i, n in enumerate(((0, -1, 1), (1, 0, 1), (0, 1, 1), (-1, 0, 1))): j = (i + 1) % 4; M.cara([A[i], A[j], B[j], B[i]], 'cobre', n)
    i1, z1 = Q[-1]; M.cara([(u0 + i1, d0 + i1, z1), (u1 - i1, d0 + i1, z1), (u1 - i1, d1 - i1, z1), (u0 + i1, d1 - i1, z1)], 'cobre', (0, 0, 1))
    c, hw = perfil(h + 1.8); pu, pd = TU + c, TD - c; g = hw + .7                       # brocal donde sale la pata
    for a, b, e, f in ((pu - g, pd - g, pu + g, pd - g + .45), (pu - g, pd + g - .45, pu + g, pd + g), (pu - g, pd - g, pu - g + .45, pd + g), (pu + g - .45, pd - g, pu + g, pd + g)):
        M.caja(max(u0 + .3, a), max(d0 + .3, b), h + .8, min(u1 - .3, e), min(d1 - .3, f), h + 2.7, 'cobre')
    for x in (u0 + 3., u1 - 3.): luces.append(((T @ Matrix.Translation((x, d0 - 1.6, .3))).translation, kelvin(3600), 900., .12, (T @ Matrix.Translation((x, d0 + .5, 5.))).translation, 80.))


def opera(M, u0, w, d, luces, T, rnd, fondo=32.):
    """La Ópera: cuerpo central con arcada, logia de columnas pareadas, entablamento y ático; dos pabellones de esquina
    con su ventanal en arco, frontón curvo y cupulín verde; detrás, la cúpula grande rebajada de piedra."""
    u1 = u0 + w; wp = 8.; a0, a1 = u0 + wp, u1 - wp; dc = d + 1.2; nb = 5; bw = (a1 - a0) / nb; cen = [a0 + (i + .5) * bw for i in range(nb)]; Z1, Z2, Z3 = 7.2, 16., 18.6
    # cuerpo central: arcada
    M.panel_arco(a0, a1, 0, Z1, dc, 1., P, [(c, bw - 2., 0, 3.6, 'medio') for c in cen], P, 20)
    for i in range(nb + 1): p = a0 + i * bw; almohadillado(M, max(a0, p - .95), min(a1, p + .95), dc, Z1, .56, .66)
    for c in cen:
        M.arquivolta(c, bw - 2., 0, 3.6, 'medio', dc, P, .34, .12, 20); M.prisma([(dc - .28, 5.2), (dc - .28, 6.0), (dc, 6.0), (dc, 5.2)], c - .26, c + .26, P)
        M.rect(c - bw / 2 + .9, c + bw / 2 - .9, 0, 5.6, dc + 3.2, 'vidrio'); M.rect(c - bw / 2 + .5, c + bw / 2 - .5, 0, 6.4, dc + 5.2, 'interior')
        for x in (-1., 0, 1.): M.caja(c + x - .04, dc + 3.14, 0, c + x + .04, dc + 3.26, 5.6, 'marco_oscuro')
        M.caja(c - bw / 2 + .9, dc + 3.14, 2.9, c + bw / 2 - .9, dc + 3.26, 3.0, 'marco_oscuro'); toldo(M, c, 3.5, bw - 2.3, dc - .05, 'toldo_rojo', 1.3)
        luces.append(((T @ Matrix.Translation((c, dc + 1.6, 4.5))).translation, kelvin(3000), 260., .25))
    M.cara([(a0, dc + 1., Z1 - .05), (a1, dc + 1., Z1 - .05), (a1, dc + 3.2, Z1 - .05), (a0, dc + 3.2, Z1 - .05)], 'estuco_claro', (0, 0, -1))
    M.panel_arco(a0, a1, 0, Z1, dc + 3.2, .3, P, [(c, bw - 1.8, 0, 5.6, 'recto') for c in cen], P)
    cornisa(M, a0, a1, Z1, dc, .5, .5)
    # logia con columnas pareadas y ventanales en arco al fondo
    zl = Z1 + .5; M.caja(a0, dc - .1, zl, a1, dc + 2.6, zl + .3, P)
    for i in range(nb + 1):
        p = a0 + i * bw
        for s in ((-.5, .5) if 0 < i < nb else ((.45,) if i == 0 else (-.45,))): columna(M, p + s, dc + .5, zl + .3, Z2 - zl - .3, .33, P, P, 16)
        M.caja(max(a0, p - 1.), dc + .1, zl + .3, min(a1, p + 1.), dc + .9, zl + 1.2, P)
    for c in cen:
        for k in range(-3, 4): M.torno([(.07, 0), (.12, .16), (.07, .4), (.12, .6), (.07, .78)], c + k * .42, dc + .45, P, 6, z0=zl + .3)
        M.caja(c - bw / 2 + 1., dc + .25, zl + 1.08, c + bw / 2 - 1., dc + .65, zl + 1.22, P)
    M.panel_arco(a0, a1, zl + .3, Z2, dc + 2.6, .4, P, [(c, 2.6, zl + .3, 4.6, 'medio') for c in cen], P, 16)
    for c in cen:
        M.arquivolta(c, 2.6, zl + .3, 4.6, 'medio', dc + 2.6, P, .22, .08, 16); M.rect(c - 1.3, c + 1.3, zl + .3, Z2 - .5, dc + 3.05, 'ventana'); M.rect(c - 1.3, c + 1.3, zl + .3, Z2 - .5, dc + 2.9, 'vidrio')
        for x in (-.45, .45): M.caja(c + x - .03, dc + 2.86, zl + .3, c + x + .03, dc + 2.94, zl + 6.2, 'marco_oscuro')
        for z in (2., 4.6): M.caja(c - 1.3, dc + 2.86, zl + .3 + z, c + 1.3, dc + 2.94, zl + .37 + z, 'marco_oscuro')
        luces.append(((T @ Matrix.Translation((c, dc + 1.7, Z2 - 1.2))).translation, kelvin(3300), 260., .3))
    M.cara([(a0, dc, Z2 - .02), (a1, dc, Z2 - .02), (a1, dc + 2.6, Z2 - .02), (a0, dc + 2.6, Z2 - .02)], 'estuco_claro', (0, 0, -1))
    # entablamento, ático y figuras de pátina verde
    M.caja(a0, dc - .15, Z2, a1, dc + 3., Z3 - .6, P, 'z'); cornisa(M, a0, a1, Z3 - .6, dc - .15, .9, .8)
    for i in range(int((a1 - a0) / .8)): M.caja(a0 + i * .8 + .25, dc - .85, Z3 - .85, a0 + i * .8 + .6, dc - .15, Z3 - .6, P, 'Y')
    za = Z3 + .2; M.caja(a0, dc + .3, za, a1, dc + 3., za + 2.6, P, 'z'); cornisa(M, a0, a1, za + 2.6, dc + .3, .4, .4)
    for c in cen: M.caja(c - bw / 2 + .7, dc + .22, za + .5, c + bw / 2 - .7, dc + .3, za + 2.1, P, 'Y')
    for u in (a0 + 1.6, a1 - 1.6): M.caja(u - 1., dc + .5, za + 3., u + 1., dc + 2.5, za + 3.9, P); estatua(M, u, dc + 1.5, za + 3.9, 3.6)
    # pabellones de esquina
    for p0, p1 in ((u0, a0), (a1, u1)):
        c = (p0 + p1) / 2
        M.panel_arco(p0, p1, 0, Z1, d, .8, P, [(c, 3.2, 0, 3.3, 'medio')], P, 18); M.arquivolta(c, 3.2, 0, 3.3, 'medio', d, P, .34, .12, 18); M.rect(c - 1.6, c + 1.6, 0, 5., d + .8, 'vidrio_oscuro')
        for k in (-.8, 0., .8): M.caja(c + k - .03, d + .74, 0, c + k + .03, d + .8, 4.9, 'hierro_verde', 'zZ')
        almohadillado(M, p0, c - 2.1, d, Z1, .56, .66); almohadillado(M, c + 2.1, p1, d, Z1, .56, .66); cornisa(M, p0 - .1, p1 + .1, Z1, d, .5, .5)
        zs = Z1 + 1.5; M.panel_arco(p0, p1, Z1 + .5, Z2, d, .5, P, [(c, 2.6, zs, 4.4, 'medio')], P, 16); M.arquivolta(c, 2.6, zs, 4.4, 'medio', d, P, .25, .1, 16)
        M.rect(c - 1.3, c + 1.3, zs, Z2 - .3, d + .5, 'vidrio_oscuro')
        for x in (-.43, .43): M.caja(c + x - .03, d + .42, zs, c + x + .03, d + .5, zs + 5.7, 'marco')
        for z in (1.5, 3., 4.4): M.caja(c - 1.3, d + .42, zs + z, c + 1.3, d + .5, zs + z + .06, 'marco')
        for s in (-1, 1):
            M.caja(c + s * 2.65 - .95, d - .95, Z1 + .5, c + s * 2.65 + .95, d, Z1 + 1.4, P)
            for x in (-.45, .45): columna(M, c + s * 2.65 + x, d - .48, Z1 + 1.4, Z2 - Z1 - 1.4, .3, P, P, 14)
        M.caja(p0, d - .95, Z2, p1, d + .1, Z3 - .6, P); cornisa(M, p0 - .15, p1 + .15, Z3 - .6, d - .95, .6, .8)
        n = 12; wf = p1 - p0 - .4; df = d - .8                                            # frontón curvo
        Q = [(c - wf / 2 + wf * i / n, Z3 + .2 + 2.5 * math.sin(math.pi * i / n)) for i in range(n + 1)]
        for i in range(n):
            (a, za2), (b, zb2) = Q[i], Q[i + 1]
            M.cara([(a, df, Z3 + .2), (b, df, Z3 + .2), (b, df, zb2), (a, df, za2)], P, (0, -1, 0)); M.cara([(a, df - .25, za2 + .22), (b, df - .25, zb2 + .22), (b, d + 2., zb2 + .22), (a, d + 2., za2 + .22)], P, (0, 0, 1))
            M.cara([(a, df - .25, za2), (b, df - .25, zb2), (b, df - .25, zb2 + .22), (a, df - .25, za2 + .22)], P, (0, -1, 0)); M.cara([(a, df - .25, za2), (b, df - .25, zb2), (b, df, zb2), (a, df, za2)], P, (0, 0, -1))
        M.cara([(c + .7 * math.cos(k * math.pi / 8), df - .03, Z3 + 1.25 + .7 * math.sin(k * math.pi / 8)) for k in range(16)], 'marmol', (0, -1, 0))     # medallón del frontón
        M.caja(p0, d, 0, p1, d + 4.2, Z3 + 2.6, P, 'yYz'); M.rect(p0, p1, Z3 + .2, Z3 + 2.6, d, P)
        cd = d + 4.4; zc = Z3 + 2.6                                                        # tambor y cupulín de cobre verde (Ø 8)
        M.torno([(4.3, 0), (4.3, .5), (4.05, .5), (4.05, 1.6), (4.3, 1.7), (4.3, 2.), (4., 2.)], c, cd, P, 24, z0=zc, suave=False)
        M.torno([(4. * math.cos(i * math.pi / 20), 3.1 * math.sin(i * math.pi / 20)) for i in range(10)] + [(.0, 3.1)], c, cd, 'cobre', 28, z0=zc + 2.)
        M.torno([(.5, 0), (.55, .3), (.2, .5), (.3, .9), (.0, 1.5)], c, cd, 'cobre', 8, z0=zc + 5.05)
        luces.append(((T @ Matrix.Translation((c, d - 2.6, .3))).translation, kelvin(3600), 3200., .12, (T @ Matrix.Translation((c, d, 14.))).translation, 75.))
    # cuerpo, y la cúpula grande: casquete rebajado color piedra (Ø 20, flecha 5) sobre tambor bajo
    zt = Z3 + 2.; M.caja(u0, d + 4.2, 0, u1, d + fondo, zt, P, 'yzZ'); M.cara([(u0, d + 4.2, zt), (u1, d + 4.2, zt), (u1, d + fondo, zt), (u0, d + fondo, zt)], 'pa_techo', (0, 0, 1))
    c = (u0 + u1) / 2; cd = d + 16.5; rc = 10.; Rs = (rc * rc + 25.) / 10.; am = math.asin(rc / Rs)
    M.torno([(rc + .9, 0), (rc + .9, .8), (rc + .3, .8), (rc + .3, 3.4), (rc + .7, 3.5), (rc + .7, 4.), (rc, 4.)], c, cd, P, 32, z0=zt, suave=False)
    M.torno([(Rs * math.sin(am * (1 - i / 12)), Rs * math.cos(am * (1 - i / 12)) - (Rs - 5.)) for i in range(12)] + [(.0, 5.)], c, cd, 'pa_cupula', 40, z0=zt + 4.)
    for k in range(16):                                                                    # nervaduras del casquete y lucernario
        a = k * math.pi / 8 + math.pi / 16; M.torno([(Rs * math.sin(am * (1 - i / 12)) + .12, Rs * math.cos(am * (1 - i / 12)) - (Rs - 5.) + .1) for i in range(12)], c, cd, P, 1, a - .035, a + .035, z0=zt + 4.)
    M.torno([(rc + .15, -.2), (rc + .35, .15), (rc + .1, .5)], c, cd, P, 40, z0=zt + 4.)
    e0, e1, ze = d + 22., d + fondo, zt + 6.                                                  # caja de escena detrás de la cúpula, con frontón y techo de cobre
    M.caja(c - 14., e0, zt, c + 14., e1, ze, P, 'zZ'); cornisa(M, c - 14.2, c + 14.2, ze - .6, e0, .5, .6)
    for s2, n2 in ((-1, (-.4, 0, 1)), (1, (.4, 0, 1))): M.cara([(c + s2 * 14.3, e0 - .3, ze), (c, e0 - .3, ze + 4.6), (c, e1, ze + 4.6), (c + s2 * 14.3, e1, ze)], 'cobre', n2)
    for y in (e0, e1): M.cara([(c - 14., y, ze), (c + 14., y, ze), (c, y, ze + 4.4)], P, (0, -1 if y == e0 else 1, 0))
    for u in (u0 + 1.2, u1 - 1.2, c - 14., c + 14.): estatua(M, u, d + 5.5 if abs(u - c) > 14.5 else e0 + .8, zt if abs(u - c) > 14.5 else ze, 3., mat='cobre')
    for k in range(16):                                                                    # óculos del tambor
        a = k * math.pi / 8; ca, sa = math.cos(a), math.sin(a); x, y = c + (rc + .32) * ca, cd + (rc + .32) * sa
        M.cara([(x + sa * .7, y - ca * .7, zt + 1.4), (x - sa * .7, y + ca * .7, zt + 1.4), (x - sa * .7, y + ca * .7, zt + 3.), (x + sa * .7, y - ca * .7, zt + 3.)], 'vidrio_oscuro', (ca, sa, 0))
    M.torno([(1.3, 0), (1.3, .5), (.8, .7), (.9, 1.5), (.3, 2.), (.0, 2.8)], c, cd, P, 12, z0=zt + 8.95)
    for x in (cen[0], cen[2], cen[4]): luces.append(((T @ Matrix.Translation((x, dc - 6.5, .3))).translation, kelvin(3600), 5200., .15, (T @ Matrix.Translation((x, dc, 13.))).translation, 80.))
    return cen, dc


def arco_triunfo(M, cu, cd, luces, T, w=30., prof=14.5, h=33.):
    """Arco de triunfo a dos tercios, remetido al fondo del acceso de coches."""
    u0, u1 = cu - w / 2, cu + w / 2; d0, d1 = cd - prof / 2, cd + prof / 2
    for d, n in ((d0, (0, -1, 0)), (d1, (0, 1, 0))):
        M.panel_arco(u0, u1, 0, h, d, prof / 2 * (1 if d == d0 else -1), P, [(cu, 9.8, 0, 14.5, 'medio')], P, 24, frente=n)
    for u, n in ((u0, (-1, 0, 0)), (u1, (1, 0, 0))): M.cara([(u, d0, 0), (u, d1, 0), (u, d1, h), (u, d0, h)], P, n)
    M.cara([(u0, d0, h), (u1, d0, h), (u1, d1, h), (u0, d1, h)], P, (0, 0, 1))
    M.arquivolta(cu, 9.8, 0, 14.5, 'medio', d0, P, .6, .2, 24)
    for z, s, a in ((21.5, .7, .8), (24.5, .5, .5), (h - 1., 1.1, 1.)): cornisa(M, u0 - .1, u1 + .1, z, d0, s, a)
    for s in (-1, 1):                                       # grupos escultóricos de los machones y relieves altos
        M.caja(cu + s * 10. - 2.6, d0 - 1.1, 0, cu + s * 10. + 2.6, d0, 3.2, P); M.torno([(1.9, 0), (1.6, 2.5), (1.0, 5.), (1.3, 6.5), (.5, 8.), (.0, 8.6)], cu + s * 10., d0 - .3, P, 10, z0=3.2, ey=.45)
        M.caja(cu + s * 10. - 2.8, d0 - .12, 14.5, cu + s * 10. + 2.8, d0, 20.5, P, 'Y')
    for i in range(20): M.caja(u0 + .8 + i * 1.47, d0 - .1, 25.6, u0 + 1.7 + i * 1.47, d0, 31., P, 'Y')
    for s in (-1, 1):                                       # relieves sugeridos: tableros rehundidos con figuras en bulto, enjutas y friso
        M.caja(cu + s * 10. - 2.5, d0 - .3, 15., cu + s * 10. + 2.5, d0 - .1, 20., 'pa_cupula', 'Y')
        for k in range(4): M.torno([(.55, 0), (.4, 1.6), (.5, 2.6), (.25, 3.3), (.0, 3.8)], cu + s * 10. - 1.6 + k * 1.07, d0 - .3, P, 6, z0=15.4 + .4 * (k % 2), ey=.5)
        M.cara([(cu + s * 5.2, d0 - .08, 15.5), (cu + s * 8.6, d0 - .08, 20.6), (cu + s * 5.4, d0 - .08, 20.6)], 'pa_cupula', (0, -1, 0))
    for i in range(34): M.torno([(.3, 0), (.22, .9), (.12, 1.3), (.0, 1.5)], u0 + 1. + i * .85, d0 - .25, P, 5, z0=22.4, ey=.5)
    M.caja(u0 - .3, d0 - .5, h, u1 + .3, d1 + .5, h + .5, P); M.caja(u0 + 1.2, d0 + 1.2, h + .5, u1 - 1.2, d1 - 1.2, h + 1.6, P)
    for d2 in (d0 + prof * .5,):                            # arco menor de los costados
        for u, nn in ((u0 - .02, -1), (u1 + .02, 1)): M.cara([(u, d2 - 2.2, 0), (u, d2 + 2.2, 0), (u, d2 + 2.2, 9.), (u, d2, 10.6), (u, d2 - 2.2, 9.)], 'negro', (nn, 0, 0))
    for s in (-1, 1): luces.append(((T @ Matrix.Translation((cu + s * 10., d0 - 7., .5))).translation, kelvin(3500), 20000., .25, (T @ Matrix.Translation((cu + s * 6., d0, 20.))).translation, 70.))
    luces.append(((T @ Matrix.Translation((cu, cd, .5))).translation, kelvin(2900), 5000., .4, (T @ Matrix.Translation((cu, cd, 14.))).translation, 110.))


def fuente(M, cu, cd, luces, T, r=5.8):
    """Fuente de la plaza (como las de la plaza de la Concordia): vaso blanco de 11–12 m con figuras verdes sobre los
    pedestales del brocal, y dos platos de bronce verde con figuras y caídas de agua. Se modela con vaso de 4.6 m de radio y se escala."""
    F = Malla(); r0 = 4.6
    F.torno([(r0, 0), (r0, .85), (r0 + .12, .9), (r0 + .12, 1.02), (r0 - .42, 1.02), (r0 - .42, .15)], 0, 0, 'marmol', 40, suave=False)
    for i in range(8):                                                              # pedestales del brocal, con su figura
        a = i * math.pi / 4 + math.pi / 8; x, y = r0 * math.cos(a), r0 * math.sin(a); F.caja(x - .36, y - .36, 0, x + .36, y + .36, 1.12, 'marmol')
        F.torno([(.3, 0), (.34, .12), (.2, .3), (.3, .55), (.24, .85), (.12, 1.), (.16, 1.15), (.0, 1.3)], x, y, 'cobre', 8, z0=1.12)
    F.torno([(0.0, .72), (r0 - .42, .72)], 0, 0, 'agua_fuente', 40)
    F.torno([(1.9, .3), (1.9, .95), (1.5, 1.05), (1.25, 1.5), (.95, 2.5), (.8, 3.3)], 0, 0, 'cobre', 20)
    for i in range(6):                                                              # figuras sentadas alrededor del pedestal
        a = i * math.pi / 3; x, y = 1.7 * math.cos(a), 1.7 * math.sin(a)
        F.torno([(0.0, 0), (.42, .05), (.5, .5), (.36, .95), (.3, 1.3), (.16, 1.42), (.2, 1.6), (.12, 1.78), (0.0, 1.82)], x, y, 'cobre', 10, z0=1.0)
    F.torno([(.8, 3.3), (1.4, 3.42), (2.9, 3.85), (3.25, 4.12), (3.3, 4.3), (3.12, 4.3), (2.7, 4.05), (.6, 3.75)], 0, 0, 'cobre', 32)       # plato grande
    F.torno([(.6, 3.75), (.55, 4.4), (.75, 4.6), (.5, 5.2), (.42, 5.9)], 0, 0, 'cobre', 14)
    for i in range(4):
        a = i * math.pi / 2 + .5; F.torno([(0.0, 0), (.26, .05), (.3, .4), (.2, .8), (.1, .95), (.13, 1.1), (0.0, 1.2)], .85 * math.cos(a), .85 * math.sin(a), 'cobre', 8, z0=4.25)
    F.torno([(.42, 5.9), (.8, 6.), (1.65, 6.28), (1.85, 6.5), (1.75, 6.52), (1.4, 6.34), (.3, 6.2)], 0, 0, 'cobre', 26)                         # plato chico
    F.torno([(.3, 6.2), (.22, 6.8), (.36, 7.), (.14, 7.3), (0.0, 7.7)], 0, 0, 'cobre', 10)
    F.torno([(3.28, 4.28), (3.36, 3.2), (3.5, .74)], 0, 0, 'chorro', 40); F.torno([(1.82, 6.5), (1.9, 5.6), (2.05, 4.32)], 0, 0, 'chorro', 28)  # caídas de agua
    F.torno([(.12, 7.6), (.3, 7.0), (.6, 6.5)], 0, 0, 'chorro', 12)
    k = r / r0; M.une(F, Matrix.Translation((cu, cd, 0)) @ Matrix.Scale(k, 4))
    for i in range(4):
        a = i * math.pi / 2 + math.pi / 4; p = T @ Matrix.Translation((cu + 3.6 * k * math.cos(a), cd + 3.6 * k * math.sin(a), .9 * k))
        luces.append((p.translation, (.8, 1., .95), 1100., .1, (T @ Matrix.Translation((cu, cd, 4.5 * k))).translation, 70.))


def acceso(M, u0, u1, d0, d1, luces, T):
    """Acceso de coches entre la Ópera y el globo: arroyo de asfalto y, en el camellón, la fuente larga con surtidores."""
    M.caja(u0, d0, 0, u1, d1, .03, 'asfalto', 'z')
    for u in (u0, u1): M.caja(u - .15, d0 + 1., 0, u + .15, d1, .16, 'concreto', 'z')
    c = (u0 + u1) / 2; a, b = c - 2.2, c + 2.2; e, f = d0 + 6., d1 - 8.
    M.caja(a - 1., e - 1., 0, b + 1., f + 1., .18, 'concreto', 'z'); M.caja(a, e, 0, b, f, .6, 'marmol', 'zZ'); M.caja(a - .12, e - .12, .5, b + .12, f + .12, .62, 'marmol')
    M.cara([(a + .3, e + .3, .64), (b - .3, e + .3, .64), (b - .3, f - .3, .64), (a + .3, f - .3, .64)], 'marmol', (0, 0, 1)); M.cara([(a + .3, e + .3, .66), (b - .3, e + .3, .66), (b - .3, f - .3, .66), (a + .3, f - .3, .66)], 'agua_fuente', (0, 0, 1))
    n = int((f - e) / 3.2)
    for i in range(n):
        y = e + (f - e) * (i + .5) / n; M.torno([(.12, .66), (.2, 1.6), (.5, 2.3), (.75, 1.4), (.9, .68)], c, y, 'chorro', 10)
        if i % 2 == 0: luces.append(((T @ Matrix.Translation((c, y + 1.6, .9))).translation, (.8, 1., .95), 260., .1))
    if not os.environ.get('CUADRA_MESHY'):
        for u in (u0 - 1.3, u1 + .5): M.caja(u, d0 + 3., 0, u + .8, d1 - 4., .85, 'seto', 'z')


def hotel(M, u0, u1, d0, d1, rnd, pisos=33, hp=3., zb=10.):
    """El hotel al fondo: losa crema de ~33 pisos con mansarda azul. De noche es un muro bañado de luz dorada con las ventanas oscuras."""
    h = zb + pisos * hp; n = int((u1 - u0) / 3.7); p = (u1 - u0) / n; m = int((d1 - d0) / 3.7); q = (d1 - d0) / m
    M.caja(u0, d0, 0, u1, d1, h, 'pa_hotel', 'z')
    for j in range(pisos):
        z = zb + j * hp + .8
        for i in range(n):
            c = u0 + (i + .5) * p; M.rect(c - .7, c + .7, z, z + 1.65, d0 - .04, 'ventana' if rnd.random() < .08 else 'pa_hotel_vid')
        for i in range(m):
            c = d0 + (i + .5) * q
            for u, s in ((u0 - .04, -1), (u1 + .04, 1)): M.cara([(u, c - .7, z), (u, c + .7, z), (u, c + .7, z + 1.65), (u, c - .7, z + 1.65)], 'pa_hotel_vid', (s, 0, 0))
    for z, a in ((zb - .6, .5), (zb + 3 * hp - .3, .35), (zb + (pisos - 6) * hp - .3, .5), (h - .5, .7)): M.caja(u0 - a, d0 - a, z, u1 + a, d1 + a, z + .6, 'pa_hotel')
    for i in range(0, n + 1, 2): x = u0 + i * p; M.caja(max(u0, x - .45), d0 - .5, zb, min(u1, x + .45), d0, h, 'pa_hotel', 'Y')            # pilastras
    zm = h + .1; zt = zm + 9.; i1 = 4.2; A = [(u0, d0, zm), (u1, d0, zm), (u1, d1, zm), (u0, d1, zm)]; B = [(u0 + i1, d0 + i1, zt), (u1 - i1, d0 + i1, zt), (u1 - i1, d1 - i1, zt), (u0 + i1, d1 - i1, zt)]
    for i, nn in enumerate(((0, -1, .4), (1, 0, .4), (0, 1, .4), (-1, 0, .4))): j = (i + 1) % 4; M.cara([A[i], A[j], B[j], B[i]], 'pa_mansarda', nn)
    M.cara(B, 'pa_mansarda', (0, 0, 1))
    for i in range(0, n, 2): c = u0 + (i + 1) * p; M.caja(c - 1., d0 + .15, zm, c + 1., d0 + 2.2, zm + 3.6, 'pa_hotel')                         # lucarnas
    c = (u0 + u1) / 2; M.caja(c - 13., d0 - 3., 0, c + 13., d0 + 1., h + 5., 'pa_hotel', 'z')                                                   # cuerpo central saliente, más alto
    for j in range(pisos + 1):
        z = zb + j * hp + .8
        for i in range(7): x = c - 13. + (i + .5) * 26. / 7; M.rect(x - .7, x + .7, z, z + 1.65, d0 - 3.04, 'pa_hotel_vid')
    M.caja(c - 13.4, d0 - 3.4, h + 4.4, c + 13.4, d0 + 1.4, h + 5., 'pa_hotel')
    A = [(c - 13., d0 - 3., h + 5.), (c + 13., d0 - 3., h + 5.), (c + 13., d0 + 6., h + 5.), (c - 13., d0 + 6., h + 5.)]; B = [(c - 9., d0 + .5, h + 15.), (c + 9., d0 + .5, h + 15.), (c + 9., d0 + 3., h + 15.), (c - 9., d0 + 3., h + 15.)]
    for i, nn in enumerate(((0, -1, .4), (1, 0, .4), (0, 1, .4), (-1, 0, .4))): j = (i + 1) % 4; M.cara([A[i], A[j], B[j], B[i]], 'pa_mansarda', nn)
    M.cara(B, 'pa_mansarda', (0, 0, 1))
    for a, b in ((u0 - .8, u0 + 15.), (u1 - 15., u1 + .8)):                                                                                       # pabellones de los extremos: salen del paño y suben más, con su propia mansarda
        M.caja(a, d0 - 2.6, 0, b, d0 + 6., h + 3.5, 'pa_hotel', 'z'); M.caja(a - .4, d0 - 3., h + 2.9, b + .4, d0 + 6.4, h + 3.5, 'pa_hotel')
        for k in range(5): x = a + (b - a) * k / 4; M.caja(max(a, x - .5), d0 - 3.05, zb, min(b, x + .5), d0 - 2.6, h + 2.9, 'pa_hotel', 'Y')
        for j in range(pisos + 1):
            z = zb + j * hp + .8
            for k in range(4): x = a + (b - a) * (k + .5) / 4; M.rect(x - .8, x + .8, z, z + 1.65, d0 - 2.64, 'pa_hotel_vid')
        A = [(a, d0 - 2.6, h + 3.5), (b, d0 - 2.6, h + 3.5), (b, d0 + 6., h + 3.5), (a, d0 + 6., h + 3.5)]; B = [(a + 2.6, d0, h + 14.5), (b - 2.6, d0, h + 14.5), (b - 2.6, d0 + 3.5, h + 14.5), (a + 2.6, d0 + 3.5, h + 14.5)]
        for i, nn in enumerate(((0, -1, .4), (1, 0, .4), (0, 1, .4), (-1, 0, .4))): j = (i + 1) % 4; M.cara([A[i], A[j], B[j], B[i]], 'pa_mansarda', nn)
        M.cara(B, 'pa_mansarda', (0, 0, 1)); cc = (a + b) / 2; M.caja(cc - 2.2, d0 - 2.8, h + 3.5, cc + 2.2, d0 - .6, h + 9., 'pa_hotel'); M.rect(cc - 1.1, cc + 1.1, h + 4.6, h + 7.6, d0 - 2.84, 'pa_hotel_vid')
    for i in range(0, n, 2): c2 = u0 + (i + 1) * p; M.cara([(c2 - 1.3, d0 + .1, zm + 3.6), (c2 + 1.3, d0 + .1, zm + 3.6), (c2, d0 + .1, zm + 5.)], 'pa_hotel', (0, -1, 0))     # frontón de cada buhardilla


# ---------------------------------------------------------------- conjunto
def paris(T, semilla=11):
    """Arma el frente del Paris. T = marco de fachada (d = 0 es la línea de la plaza, 14 m detrás de la banqueta)."""
    solo = bool(os.environ.get('CUADRA_MESHY'))          # con las piezas de Meshy no se arman aquí la ópera, su fuente, el arco ni el hotel
    rnd = random.Random(semilla); M = Malla(); luces = []
    # 1. extremo norte: pabellón tipo Louvre y ala con el café
    # (en la foto el pabellón llega a ~34 m y el ala a ~24: se arman a su medida de antes y se escalan 1.25 desde u=18, d=2;
    #  quedan pabellón u -20…-2 (18 m) y ala u -2…18, 5 m libres antes de la pata noroeste)
    if not solo:
        S = Matrix.Translation((18., 2., 0.)) @ Matrix.Scale(1.25, 4) @ Matrix.Translation((-18., -2., 0.)); T2 = T @ S; L = Malla()
        pabellon_louvre(L, -12.4, 2., 0., luces, T2, rnd, fondo=14.)
        ala_francesa(L, 2., 4, luces, T2, rnd, bw=4., cafe=False, d=2.)
        L.f = [(i, 'pa_vidrio_verde' if m in ('vidrio', 'vidrio_oscuro') else m, sv) for i, m, sv in L.f]      # vidrio verde-azulado
        M.une(L, S)
        for x in (1., 6., 11., 16.): luces.append(((T @ Matrix.Translation((x, -8., .25))).translation, kelvin(3600), 1300., .12, (T @ Matrix.Translation((x, 2.2, 14.))).translation, 60.))
        cafe_toldo(M, -1., 17.5, 1.9, -6.6, luces, T, rnd)
    # 2. bajo la torre: cuerpo bajo entre las patas del frente y, detrás de ellas, el casino (las patas de atrás salen por su techo)
    if not solo:
        cuerpo_bajo(M, 41., 67., 5., 9., luces, T)
        for a, b in ((17., 41.), (67., OU)):
            n = 4 if a < 20. else 3; cs = [a + (b - a) * (i + .5) / n for i in range(n)]
            M.panel_arco(a, b, 0, 10., 14., .4, P, [(c, 3., 0, 4.2, 'medio') for c in cs], P, 16); cornisa(M, a, b, 9.4, 14., .5, .6)
            for c in cs: M.arquivolta(c, 3., 0, 4.2, 'medio', 14., P, .28, .1, 16); M.rect(c - 1.5, c + 1.5, 0, 5.8, 14.4, 'vidrio_oscuro')
    # dv                                                       # con las piezas de Meshy la caja del casino empieza detrás del ala que va bajo la torre
    if solo:                                                                        # cuerpo del casino: su techo recibe tres patas de la torre
        M.caja(-13., 16., 0, 29., 106., 13., P, 'z'); M.caja(29., 38., 0, 73., 106., 13., P, 'z'); M.caja(73., 42., 0, 123., 106., 13., P, 'z')
        for a, b, c in ((-13., 29., 16.), (29., 73., 38.), (73., 123., 42.)): M.cara([(a, c, 13.), (b, c, 13.), (b, 106., 13.), (a, 106., 13.)], 'pa_techo', (0, 0, 1))
    else: M.caja(17., 14., 0, OU, 84., 10., P, 'yzZ'); M.cara([(17., 14., 10.), (OU, 14., 10.), (OU, 84., 10.), (17., 84., 10.)], 'pa_techo', (0, 0, 1))
    if not solo: pabellon_verde(M, 70.5, 86., -7.5, 9.5, luces, T)
    # 3. la Ópera, con la fuente corrida al norte de su eje, faroles y arbolitos
    cen, dc = ([], 0.) if solo else opera(M, OU, OW, OD, luces, T, rnd); u1 = OU + OW; co = OU + OW / 2
    if not solo: fuente(M, co - 7., -3.5, luces, T)
    est = []
    for letra, c in zip('PARIS', cen):                                              # estandartes azules entre las columnas de la logia
        M.caja(c - .62, dc - .36, 8.6, c + .62, dc - .32, 14.2, 'estandarte'); M.caja(c - .7, dc - .4, 14.2, c + .7, dc - .28, 14.3, 'oro_viejo'); est.append((letra, c))
    for c in () if solo else (co + 1.5, co + 7., co + 12.5, co + 18.): arbolito(M, c, OD - 3.2, rnd)
    for c in () if solo else (OU - 16., 91.5): arbolito(M, c, -9.5, rnd)
    u = 6.
    while u < u1 + 1.:                                                              # faroles al borde de la plaza
        farol(M, u, -12.6, luces, T); u += 10.
    for u in (-16., -6.): farol(M, u, -12.6, luces, T)
    for c in (co + 4.2, co + 9.8, co + 15.4, OU + 3.): farol(M, c, OD - 5.2, luces, T, watts=300.)
    for c in (19.5, 38., 70.): farol(M, c, -8.6, luces, T, watts=300.)
    # 4. acceso de coches con la fuente larga y, remetido, el arco de triunfo; detrás, el cuerpo del casino
    acceso(M, 133., 153., -14., 24., luces, T)
    M.caja(131., 14., 0, 169.5, 46., .03, 'asfalto', 'z')                           # rotonda de coches: arroyo alrededor de la isleta del arco
    M.torno([(0., .2), (1., .2), (1., 0.)], 146., 38., 'concreto', 40, ex=19., ey=10.5); M.torno([(0., .22), (.96, .22)], 146., 38., 'pa_cupula', 40, ex=19., ey=10.5)
    if not solo: arco_triunfo(M, 146., 38., luces, T)
    if not solo: M.caja(OU, 46., 0, 170., 84., 12., P, 'zZ'); M.cara([(OU, 46., 12.), (170., 46., 12.), (170., 84., 12.), (OU, 84., 12.)], 'pa_techo', (0, 0, 1)); cornisa(M, u1, 170., 11.4, 46., .5, .6)
    for c in (157., 166.): farol(M, c, -12.6, luces, T)
    # 5. el hotel, al noreste de la torre
    if not solo: hotel(M, -27., 90., 86., 108., rnd)
    objs = [M.obj('paris_fachada', T)]
    if not solo: objs.append(texto('ACADÉMIE NATIONALE DE MUSIQUE', 'playfair.ttf', .8, 'oro_viejo', T @ Matrix.Translation((co, dc - .2, 16.6)), .05, 'paris_letrero'))
    for letra, c in est: objs.append(texto(letra, 'playfair.ttf', .95, 'letra_rosa', T @ Matrix.Translation((c, dc - .37, 11.)), .02, 'paris_estandarte_' + letra))
    if not solo: objs.append(texto('CAFÉ · BRASSERIE', 'playfair.ttf', .5, 'letra', T @ Matrix.Translation((8.25, -6.67, 3.03)), .04, 'paris_cafe'))
    if not solo: objs.append(texto('CASINO', 'playfair.ttf', 1.15, 'letra_oro', T @ Matrix.Translation((54., 4.95, 8.45)), .08, 'paris_casino'))
    for i, l in enumerate(luces):
        if len(l) == 4: foco(f'paris_luz{i}', l[0], l[1], l[2], l[3])
        else: foco(f'paris_reflector{i}', l[0], l[1], l[2], l[3], 'SPOT', l[4], l[5])
    return objs
