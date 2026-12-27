"""La avenida frente a la cuadra: asfalto con rayas, camellón, banquetas, luminarias, el lago de enfrente y el fondo de torres.

Ejes del mundo: X al oriente, Y al norte, Z arriba. El eje de la avenida es x = 0 y corre de y = Y0 a y = Y1.
"""
import math, os, random
import bpy
from mathutils import Matrix, Vector
from base import Malla, foco, kelvin, imagen, MAT, TEX

Y0, Y1 = -80., 460.
MEDIO = 1.6           # medio ancho del camellón
CARRIL = 3.6
ARROYO = MEDIO + 4 * CARRIL + .5      # del eje a la guarnición


def ventanas_png(ruta, cols, filas, prob=.55, semilla=1, calido=(1., .78, .5), fondo=(.012, .012, .016)):
    """Dibuja una fachada lejana de hotel de noche: rejilla de ventanas, unas encendidas y otras no."""
    if os.path.exists(ruta): return ruta
    import numpy as np
    r = np.random.default_rng(semilla); cw, ch = 12, 16; a = np.zeros((filas * ch, cols * cw, 4), np.float32); a[..., :3] = fondo; a[..., 3] = 1
    on = r.random((filas, cols)) < prob; b = r.uniform(.25, 1., (filas, cols)); t = r.uniform(-.12, .12, (filas, cols))
    for j in range(filas):
        for i in range(cols):
            if not on[j, i]: continue
            c = np.array(calido) * b[j, i] + np.array((0, t[j, i] * .3, t[j, i]))
            a[j * ch + 4:j * ch + 13, i * cw + 2:i * cw + 10, :3] = np.clip(c, 0, 1)
    im = bpy.data.images.new(os.path.basename(ruta), cols * cw, filas * ch, alpha=False); im.pixels.foreach_set(a.ravel()); im.filepath_raw = ruta; im.file_format = 'PNG'; im.save()
    return ruta


def torre_lejana(M, x0, y0, x1, y1, h, mat, pisos, cols, techo='concreto'):
    """Caja de hotel con ventanas encendidas en las cuatro caras (va lejos: no lleva más detalle)."""
    for (a, b, n) in (((x0, y0), (x1, y0), (0, -1, 0)), ((x1, y0), (x1, y1), (1, 0, 0)), ((x1, y1), (x0, y1), (0, 1, 0)), ((x0, y1), (x0, y0), (-1, 0, 0))):
        L = math.hypot(b[0] - a[0], b[1] - a[1]); k = max(1, round(cols * L / max(abs(x1 - x0), abs(y1 - y0))))
        M.cara([(a[0], a[1], 0), (b[0], b[1], 0), (b[0], b[1], h), (a[0], a[1], h)], mat, n, uv=[(0, 0), (k / cols, 0), (k / cols, 1), (0, 1)])
    M.cara([(x0, y0, h), (x1, y0, h), (x1, y1, h), (x0, y1, h)], techo, (0, 0, 1))


def luminaria(M, x, y, z0, luces, h=11.5, brazo=3.2):
    """Poste de alumbrado de doble brazo (vapor de sodio) como los del camellón del Strip."""
    M.torno([(.2, 0), (.2, .9), (.13, 1.0), (.09, h)], x, y, 'acero', 8, z0=z0, suave=True)
    for s in (-1, 1):
        for i in range(6):
            t0, t1 = i / 6, (i + 1) / 6; xa, xb = x + s * brazo * t0, x + s * brazo * t1; za, zb = h + z0 - .1 + .7 * math.sin(t0 * 1.5), h + z0 - .1 + .7 * math.sin(t1 * 1.5)
            M.cara([(xa, y - .05, za), (xb, y - .05, zb), (xb, y + .05, zb), (xa, y + .05, za)], 'acero', (0, 0, 1)); M.cara([(xa, y - .05, za - .09), (xb, y - .05, zb - .09), (xb, y + .05, zb - .09), (xa, y + .05, za - .09)], 'acero', (0, 0, -1))
            M.cara([(xa, y - .05, za), (xb, y - .05, zb), (xb, y - .05, zb - .09), (xa, y - .05, za - .09)], 'acero', (0, -1, 0)); M.cara([(xa, y + .05, za), (xb, y + .05, zb), (xb, y + .05, zb - .09), (xa, y + .05, za - .09)], 'acero', (0, 1, 0))
        zc = h + z0 + .58; xc = x + s * (brazo + .35)
        M.caja(xc - .45, y - .2, zc - .12, xc + .45, y + .2, zc + .08, 'acero'); M.caja(xc - .35, y - .15, zc - .17, xc + .35, y + .15, zc - .12, 'sodio', 'Z')
        luces.append(((xc, y, zc - .5), (1., .6, .28), 2400., .25, (xc, y, 0.), 150.))


def calle(XF, Z0, semilla=3):
    rnd = random.Random(semilla); M = Malla(); luces = []
    # asfalto y rayas
    M.cara([(-ARROYO, Y0, 0), (ARROYO, Y0, 0), (ARROYO, Y1, 0), (-ARROYO, Y1, 0)], 'asfalto', (0, 0, 1))
    for s in (-1, 1):
        for k in range(1, 4):
            x = s * (MEDIO + k * CARRIL); y = Y0
            while y < Y1: M.caja(x - .06, y, 0, x + .06, y + 3., .006, 'pintura_blanca', 'z'); y += 12.
        M.caja(s * (MEDIO + .35) - .06, Y0, 0, s * (MEDIO + .35) + .06, Y1, .006, 'pintura_amarilla', 'z')
        M.caja(s * (ARROYO - .45) - .05, Y0, 0, s * (ARROYO - .45) + .05, Y1, .006, 'pintura_blanca', 'z')
        # guarnición y banqueta
        a, b = (ARROYO, ARROYO + .25) if s > 0 else (-ARROYO - .25, -ARROYO)
        M.caja(a, Y0, 0, b, Y1, Z0, 'concreto', 'z')
    M.caja(ARROYO + .25, Y0, 0, XF + 70, Y1, Z0, 'banqueta', 'z'); M.caja(XF - 2.2, Y0, Z0, XF + 20., Y1, Z0 + .012, 'adoquin', 'z')
    M.caja(-ARROYO - 9., Y0, 0, -ARROYO - .25, Y1, Z0, 'banqueta', 'z')
    # camellón con guarnición y tierra
    M.caja(-MEDIO, Y0, 0, MEDIO, Y1, .18, 'concreto', 'z'); M.caja(-MEDIO + .25, Y0, .18, MEDIO - .25, Y1, .2, 'tierra', 'z')
    y = Y0 + 20.
    while y < Y1: luminaria(M, 0, y, .18, luces); y += 42.
    # registros y parches en el asfalto
    for i in range(14):
        x = rnd.uniform(-ARROYO + 1.5, ARROYO - 1.5); y = rnd.uniform(Y0, Y1)
        if abs(x) < MEDIO + .5: continue
        M.torno([(.0, 0), (.3, 0)], x, y, 'hierro', 14, z0=.004, suave=False)
    # lado poniente: balaustrada, seto y lago (enfrente del Paris está el lago del Bellagio)
    xb = -ARROYO - 9.
    M.caja(xb - .5, Y0, Z0, xb, Y1, Z0 + .35, 'piedra'); M.caja(xb - .55, Y0, Z0 + 1.0, xb + .05, Y1, Z0 + 1.15, 'piedra')
    y = Y0
    while y < Y1:
        M.caja(xb - .5, y, Z0 + .35, xb, y + .5, Z0 + 1.0, 'piedra')
        for k in range(1, 8): M.torno([(.06, 0), (.11, .15), (.07, .33), (.11, .5), (.06, .65)], xb - .25, y + .5 + k * .56, 'piedra', 6, z0=Z0 + .35)
        M.torno([(.09, 0), (.07, 2.6), (.16, 2.7), (.2, 3.0), (.0, 3.25)], xb - .25, y + .25, 'hierro', 8, z0=Z0 + 1.15)
        M.torno([(.0, 0), (.17, .05), (.2, .25), (.1, .42), (.0, .44)], xb - .25, y + .25, 'farol', 8, z0=Z0 + 3.75)
        luces.append(((xb - .25, y + .25, Z0 + 4.4), kelvin(2500), 420., .2))
        y += 5.
    M.cara([(-420, Y0 - 200, -.6), (xb - .5, Y0 - 200, -.6), (xb - .5, Y1 + 200, -.6), (-420, Y1 + 200, -.6)], 'agua', (0, 0, 1))
    M.cara([(xb - .5, Y0, -.6), (xb - .5, Y1, -.6), (xb - .5, Y1, Z0), (xb - .5, Y0, Z0)], 'concreto', (-1, 0, 0))
    o = [M.obj('calle')]
    # fondo: torres lejanas con ventanas encendidas
    F = Malla(); d = os.path.join(TEX, '..', 'gen'); os.makedirs(d, exist_ok=True)
    for i, (pr, cal) in enumerate(((.5, (1., .78, .5)), (.35, (1., .85, .62)), (.62, (1., .7, .42)))):
        imagen(f'torre{i}', ventanas_png(os.path.join(d, f'torre{i}.png'), 64, 40, pr, i + 1, cal), emis=.45, rug=.4)
    torre_lejana(F, XF + 120, -30, XF + 150, 110, 118, 'torre0', 38, 64)            # torre del Aladdin, detrás del pasaje
    torre_lejana(F, XF + 60, 80, XF + 130, 104, 118, 'torre0', 38, 64)
    torre_lejana(F, XF + 55, 500, XF + 85, 640, 96, 'torre1', 26, 64)               # hacia el norte: Bally's y Flamingo
    torre_lejana(F, XF + 30, 760, XF + 120, 790, 90, 'torre2', 28, 64)
    torre_lejana(F, -230, 560, -200, 760, 110, 'torre1', 26, 64)                    # Caesars
    torre_lejana(F, -140, 900, -60, 930, 100, 'torre2', 30, 64)                     # Mirage
    torre_lejana(F, -520, 180, -490, 330, 150, 'torre0', 36, 64)                    # Bellagio, al fondo del lago
    torre_lejana(F, -500, 60, -380, 90, 150, 'torre0', 36, 64); torre_lejana(F, -500, 420, -380, 450, 150, 'torre0', 36, 64)
    torre_lejana(F, XF + 40, -420, XF + 150, -390, 105, 'torre1', 30, 64)           # MGM hacia el sur
    o.append(F.obj('fondo_torres'))
    for i, l in enumerate(luces):
        if len(l) == 4: foco(f'calle_luz{i}', l[0], l[1], l[2], l[3])
        else: foco(f'calle_farola{i}', l[0], l[1], l[2], l[3], 'SPOT', l[4], l[5])
    return o
