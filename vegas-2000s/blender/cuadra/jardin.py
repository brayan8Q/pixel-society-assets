"""Lo que había entre la banqueta y el frente del Aladdin (2000–2006), según las fotos de la época:
un jardín tupido de palmeras y setos, y en medio un macizo de roca arenisca del que sale una torre de anuncio
con dos caras en ángulo: arriba "ALADDIN" en mayúsculas rojas, abajo una pantalla, y encima una cúpula rosada.
No era un pilón suelto sobre la banqueta.
"""
import bpy, math, os, random
from mathutils import Matrix, Vector
from base import Malla, MAT, TEX, FUENTES, texto, foco, cupula, kelvin, imagen
from aladdin import cornisa, almenas
from palmas import copia


def marco(o, dn):
    """Marco de fachada con origen `o` (x, y, z) cuyo frente mira hacia `-dn` (dn = hacia adentro del edificio, unitario)."""
    d = Vector((dn[0], dn[1], 0)).normalized(); u = Vector((d.y, -d.x, 0))
    return Matrix(((u.x, d.x, 0, o[0]), (u.y, d.y, 0, o[1]), (0, 0, 1, o[2]), (0, 0, 0, 1)))


def roca(M, cx, cy, w, d, h, rnd, mat='roca', n=40, paso=1.05):
    """Peñasco de arenisca en estratos: planta ovalada de w (norte-sur) por d (oriente-poniente) y altura h."""
    F = [(rnd.uniform(.6, 2.6), rnd.uniform(.6, 2.6), rnd.uniform(0, 6.28), rnd.uniform(.3, 1.)) for _ in range(7)]; tot = sum(f[3] for f in F)
    def alto(a, b):
        r = (abs(a) ** 2.2 + abs(b) ** 2.2) ** (1 / 2.2)
        if r >= 1.: return 0.
        ruido = sum(math.sin(f[0] * a * 3.1 + f[1] * b * 3.1 + f[2]) * f[3] for f in F) / tot
        z = h * (1. - r ** 2.6) ** .6 * (.72 + .28 * ruido); k = z / paso; e = k - math.floor(k)
        return (math.floor(k) + min(1., e * 3.2)) * paso                     # escalones: paredes casi verticales y repisas
    P = [[(cx + (i / n * 2 - 1) * d / 2, cy + (j / n * 2 - 1) * w / 2, alto(i / n * 2 - 1, j / n * 2 - 1)) for j in range(n + 1)] for i in range(n + 1)]
    for i in range(n):
        for j in range(n):
            q = [P[i][j], P[i + 1][j], P[i + 1][j + 1], P[i][j + 1]]
            if max(p[2] for p in q) > 0.: M.cara(q, mat, (0, 0, 1))
    return M


def pantalla_png(ruta):
    """Imagen de la pantalla: telón azul con reflectores y un cartel de espectáculo genérico, en inglés y sin marcas."""
    from PIL import Image, ImageDraw, ImageFont, ImageFilter
    W, H = 1024, 576; im = Image.new('RGB', (W, H)); px = im.load()
    for y in range(H):
        for x in range(W): t = y / H; px[x, y] = (int(8 + 30 * t), int(10 + 22 * t), int(60 + 70 * (1 - t)))
    luz = Image.new('RGB', (W, H)); d = ImageDraw.Draw(luz)
    for cx, col in ((180, (255, 200, 120)), (512, (255, 255, 255)), (840, (255, 140, 200))): d.polygon([(cx, -20), (cx - 190, H), (cx + 190, H)], fill=tuple(c // 5 for c in col))
    im = Image.blend(im, Image.composite(luz, im, luz.convert('L').point(lambda v: 255 if v else 0)).filter(ImageFilter.GaussianBlur(18)), .7); d = ImageDraw.Draw(im)
    f = lambda n, t: ImageFont.truetype(os.path.join(FUENTES, n), t)
    for txt, fn, t, y, col in (('LIVE ON STAGE', 'barlow-700.ttf', 66, 60, (255, 225, 150)), ('MAGIC & MUSIC', 'limelight.ttf', 128, 170, (255, 255, 255)), ('NIGHTLY 7:30 & 10:00', 'barlow-700.ttf', 62, 360, (255, 190, 210)), ('THEATRE FOR THE PERFORMING ARTS', 'barlow-500.ttf', 42, 470, (200, 215, 255))):
        ft = f(fn, t); w = d.textlength(txt, font=ft); d.text(((W - w) / 2, y), txt, font=ft, fill=col)
    os.makedirs(os.path.dirname(ruta), exist_ok=True); im.save(ruta); return ruta


def anuncio_aladdin(xn, y, z0, semilla=11):
    """Macizo de roca con la torre de anuncio. `xn` = x de la nariz (lo más cercano a la banqueta), `y` = centro."""
    rnd = random.Random(semilla); objs = []; L = 10.; H = 24.; k = math.sqrt(.5)
    imagen('pantalla', pantalla_png(os.path.join(TEX, '..', 'gen', 'pantalla_aladdin.png')), 2.)
    R = Malla()
    roca(R, xn + 6.5, y, 36., 13.5, 13., rnd); roca(R, xn + 3.5, y - 11., 14., 9., 8.5, rnd, n=24); roca(R, xn + 4., y + 10.5, 13., 9.5, 9.5, rnd, n=24); roca(R, xn + 1.2, y, 8., 5., 4.6, rnd, n=18)
    objs.append(R.obj('aladdin_roca', Matrix.Translation((0, 0, z0))))
    C = Malla(); cx = xn + L * k                                                    # núcleo de la torre y remate, en coordenadas del mundo
    C.caja(cx - 2., y - L * k, 0, cx + 4.5, y + L * k, H, 'estuco', 'z')
    C.torno([(5., 0), (5., .7), (4.5, .7), (4.5, 3.2), (4.9, 3.3), (4.9, 3.8), (4.2, 3.8)], cx + .5, y, 'estuco_claro', 12, z0=H + 1.2, suave=False)
    cupula(C, cx + .5, y, H + 5., 4.1, 'estuco_rosa', 'bulbo', 32, 'oro')
    for s in (-1, 1):                                                                # torrecillas con cupulín turquesa
        C.torno([(1.5, 0), (1.5, 4.2), (1.8, 4.3), (1.8, 4.7), (1.4, 4.7)], cx + 2.6, y + s * (L * k - 1.4), 'estuco_claro', 10, z0=H, suave=False)
        cupula(C, cx + 2.6, y + s * (L * k - 1.4), H + 4.7, 1.45, 'azulejo', 'bulbo', 16, 'oro')
    objs.append(C.obj('aladdin_anuncio_nucleo', Matrix.Translation((0, 0, z0))))
    luces = []
    for s, nm in ((-1, 'sur'), (1, 'norte')):                                        # dos caras en ángulo: una mira al suroeste y otra al noroeste
        dn = (k, -s * k); o = (xn, y, z0) if s < 0 else (xn + L * k, y + L * k, z0); T = marco(o, dn); B = Malla()
        B.caja(0, 0, 0, L, 6., H, 'estuco', 'z')
        B.caja(.9, -.25, 8.6, L - .9, 0, 16.2, 'negro'); B.rect(1.2, L - 1.2, 8.9, 15.9, -.26, 'pantalla', uv=True)          # pantalla
        B.caja(.6, -.3, 16.9, L - .6, 0, 20.6, 'estuco_rosa')                                                                # tablero del nombre
        for z in (16.9, 20.4): B.caja(.6, -.36, z, L - .6, -.3, z + .2, 'oro_viejo')
        cornisa(B, 0, L, H, 0, .5, .6); almenas(B, 0, L, H + .6, -.2, paso=1.5, alto=1.1)
        B.caja(0, -.12, 21.4, L, 0, 21.9, 'azulejo'); B.caja(0, -.12, 7.4, L, 0, 7.9, 'azulejo')                           # cenefas de azulejo turquesa
        objs.append(B.obj('aladdin_anuncio_' + nm, T))
        objs.append(texto('ALADDIN', 'cinzel.ttf', 1.7, 'rojo_letrero', T @ Matrix.Translation((L / 2, -.36, 17.95)), .16, 'aladdin_nombre_' + nm))
        luces.append(foco('aladdin_anuncio_luz_' + nm, (T @ Matrix.Translation((L / 2, -9., 1.5))).translation, kelvin(4300), 7000., .2, 'SPOT', (T @ Matrix.Translation((L / 2, 0, 15.))).translation, 75.))
    for s in (-1, 1): luces.append(foco(f'aladdin_roca_luz{s}', (xn - 1., y + s * 17., z0 + .6), kelvin(3300), 3800., .25, 'SPOT', (xn + 9., y + s * 6., z0 + 9.), 80.))
    luces.append(foco('aladdin_cupula_luz', (cx - 5., y, z0 + H + 2.), kelvin(3200), 2500., .2, 'SPOT', (cx + .5, y, z0 + H + 9.), 90.))
    return objs + luces


def jardin_aladdin(X0, X1, y0, y1, Z0, D, A, libres, semilla=23):
    """Jardineras con seto, palmeras datileras y palmas bajas entre la banqueta (X0) y la galería (X1).
    `libres` = tramos (ya, yb) que se dejan sin sembrar: andadores hacia las tiendas, la plaza del portal y el macizo."""
    rnd = random.Random(semilla); M = Malla(); n = 0
    cortes = sorted(libres); y = y0; tramos = []
    for a, b in cortes:
        if a - y > 2.: tramos.append((y, a))
        y = max(y, b)
    if y1 - y > 2.: tramos.append((y, y1))
    for a, b in tramos:
        M.caja(X0 + .5, a, 0, X1 - 1., b, .38, 'marmol', 'zZ'); M.caja(X0 + .68, a + .18, .3, X1 - 1.18, b - .18, .36, 'tierra', 'z')
        for xs in (X0 + .75, X1 - 2.15):                                             # seto recortado a los dos lados
            yy = a + .3
            while yy < b - .3: l = min(rnd.uniform(1.6, 2.6), b - .3 - yy); M.caja(xs, yy, .34, xs + .95, yy + l, .34 + rnd.uniform(.85, 1.0), 'seto'); yy += l
        yy = a + 1.6
        while yy < b - 1.2:
            for xs in (X0 + 3.4, X0 + 7., X1 - 4.2):
                if rnd.random() < .82: copia(D[rnd.randrange(len(D))], xs + rnd.uniform(-.8, .8), yy + rnd.uniform(-1.2, 1.2), Z0 + .3, rnd.uniform(0, 6.28), rnd.uniform(.62, 1.05)); n += 1
            for _ in range(3):                                                       # palmas bajas y matas
                if rnd.random() < .7: copia(A[rnd.randrange(len(A))], rnd.uniform(X0 + 2.2, X1 - 3.2), yy + rnd.uniform(-2., 2.), Z0 + .3, rnd.uniform(0, 6.28), rnd.uniform(.14, .26)); n += 1
                cxm, cym, r = rnd.uniform(X0 + 2., X1 - 3.), yy + rnd.uniform(-2., 2.), rnd.uniform(.5, .95)
                M.torno([(0.0, 0), (r * .8, .1), (r, r * .5), (r * .8, r * .95), (r * .35, r * 1.25), (0.0, r * 1.32)], cxm, cym, 'seto', 9, z0=.34)
            yy += rnd.uniform(4.2, 5.6)
    o = M.obj('aladdin_jardin', Matrix.Translation((0, 0, Z0))); print('jardin', len(tramos), 'jardineras', n, 'palmas', flush=True); return o
