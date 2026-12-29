"""El letrero del Paris: el globo Montgolfier (neón y focos) con sus tableros. El anuncio del Aladdin está en jardin.py.

Los textos son descriptivos de la época; no se copian logotipos.
"""
import math, random
import bpy
from mathutils import Matrix, Vector
from base import Malla, MAT, texto, foco, focos_malla, kelvin, fachada_este
from torre import viga


def mira_sur(x, y, z=0.): return Matrix.Translation((x, y, z))
def mira_norte(x, y, z=0.): return Matrix.Translation((x, y, z)) @ Matrix.Rotation(math.pi, 4, 'Z')


def texto_curvo(txt, fuente, alto, mat, T, R, grosor=.12, nombre='rotulo'):
    """Texto envuelto en un cilindro vertical de radio R (para rotular el globo). T pone el eje del cilindro; el texto mira a -d."""
    o = texto(txt, fuente, alto, mat, Matrix.Identity(4), grosor, nombre + '_c'); dg = bpy.context.evaluated_depsgraph_get()
    me = bpy.data.meshes.new_from_object(o.evaluated_get(dg)); bpy.data.objects.remove(o)
    for v in me.vertices:
        a = v.co.x / R; r = R + v.co.z; v.co.x = r * math.sin(a); v.co.z = r * math.cos(a)
    n = bpy.data.objects.new(nombre, me); bpy.context.scene.collection.objects.link(n); me.materials.clear(); me.materials.append(MAT[mat][0])
    n.matrix_world = T @ Matrix.Rotation(math.pi / 2, 4, 'X'); return n


def marco_focos(pts, u0, u1, z0, z1, d, paso=.22):
    n = int((u1 - u0) / paso); m = int((z1 - z0) / paso)
    for i in range(n + 1): u = u0 + (u1 - u0) * i / n; pts += [(u, d, z0), (u, d, z1)]
    for j in range(1, m): z = z0 + (z1 - z0) * j / m; pts += [(u0, d, z), (u1, d, z)]


def tablero(M, T, objs, pts, u0, u1, z0, z1, fondo, renglones, fuente='barlow-700.ttf', letra='negro', marco='oro_viejo', nombre='tablero'):
    """Tablero de marquesina: caja con frente luminoso, marco de focos y renglones de texto."""
    M.caja(u0, -.25, z0, u1, .0, z1, marco, 'y'); M.rect(u0 + .15, u1 - .15, z0 + .15, z1 - .15, -.26, fondo); M.caja(u0, -.3, z0, u1, -.25, z0 + .15, marco); M.caja(u0, -.3, z1 - .15, u1, -.25, z1, marco)
    M.caja(u0, -.3, z0, u0 + .15, -.25, z1, marco); M.caja(u1 - .15, -.3, z0, u1, -.25, z1, marco)
    marco_focos(pts, u0 + .07, u1 - .07, z0 + .07, z1 - .07, -.34)
    h = (z1 - z0 - .5) / len(renglones)
    for i, t in enumerate(renglones):
        objs.append(texto(t, fuente, min(h * .7, (u1 - u0 - .6) / max(1, len(t)) * 1.9), letra, T @ Matrix.Translation(((u0 + u1) / 2, -.3, z1 - .25 - (i + .82) * h)), .03, f'{nombre}_{i}'))


def globo(x, y, z0=0.):
    """Letrero del Paris: globo aerostático azul con gajos de neón, guirnaldas, aros de focos y el nombre en letra manuscrita."""
    objs = []; M = Malla(); R = 7.4; ZB = 13.5
    P = [(1.7, 0), (2.6, 1.6), (4.2, 4.), (5.9, 6.4), (6.9, 8.4), (7.3, 10.)] + [(R * math.cos(a), 10.6 + R * 1.02 * math.sin(a)) for a in [i * math.pi / 2 / 9 for i in range(10)]]
    P[-1] = (0.0, P[-1][1])
    M.torno(P, x, y, 'globo_azul', 48, z0=z0 + ZB)
    def radio(z):
        for (r0, a), (r1, b) in zip(P, P[1:]):
            if a <= z <= b: return r0 + (r1 - r0) * (z - a) / max(1e-6, b - a)
        return 0.
    # gajos de neón (meridianos) y aros
    for k in range(24):
        a = 2 * math.pi * k / 24; mat = 'neon_amarillo'; ant = None                      # la red del globo es de neón amarillo (fotos y video de 2002)
        for r, z in P[:-1]:
            p = (x + (r + .08) * math.cos(a), y + (r + .08) * math.sin(a), z0 + ZB + z)
            if ant: viga(M, ant, p, .045, mat)
            ant = p
    for z in (7.4, 12.6, 14.4, 17.2):                                                # paralelos de la red y los dos filos de la banda roja y dorada
        r = radio(z) + .1; M.torno([(r, z - .06), (r + .1, z), (r, z + .06)], x, y, 'neon_amarillo', 48, z0=z0 + ZB)
    rb = [(radio(12.7 + i * .17) + .03, 12.7 + i * .17) for i in range(11)]; M.torno(rb, x, y, 'banda_roja', 48, z0=z0 + ZB)
    pts = []
    for z, mat, paso in ((0., 'oro', .2), (5.2, 'oro', .25), (10.3, 'oro', .28), (15.2, 'oro', .3)):
        r = radio(z) + .12; M.torno([(r, z - .22), (r + .16, z - .12), (r + .16, z + .12), (r, z + .22)], x, y, 'oro', 48, z0=z0 + ZB)
        n = int(2 * math.pi * r / paso)
        for i in range(n): a = 2 * math.pi * i / n; pts.append((x + (r + .24) * math.cos(a), y + (r + .24) * math.sin(a), z0 + ZB + z))
    # guirnaldas rojas entre dos aros
    for k in range(12):
        a0 = 2 * math.pi * k / 12; ant = None
        for i in range(13):
            t = i / 12; a = a0 + t * 2 * math.pi / 12; z = 13.6 - 1.5 * math.sin(math.pi * t); r = radio(z) + .1
            p = (x + r * math.cos(a), y + r * math.sin(a), z0 + ZB + z)
            if ant: viga(M, ant, p, .09, 'neon_rojo')
            ant = p
    # barquilla y mástil de celosía
    M.torno([(1.7, 0), (2.1, -.3), (2.1, -1.7), (1.5, -2.1), (.0, -2.1)], x, y, 'oro_viejo', 16, z0=z0 + ZB)
    zt = z0 + ZB - 2.1
    for sx in (-1, 1):
        for sy in (-1, 1):
            for i in range(6):
                za, zb = z0 + i * zt / 6, z0 + (i + 1) * zt / 6
                viga(M, (x + sx * 1.3, y + sy * 1.3, za), (x + sx * 1.3, y + sy * 1.3, zb), .22, 'oro_viejo')
                viga(M, (x + sx * 1.3, y + sy * 1.3, za), (x - sx * 1.3, y + sy * 1.3, zb), .09, 'oro_viejo'); viga(M, (x + sx * 1.3, y + sy * 1.3, za), (x + sx * 1.3, y - sy * 1.3, zb), .09, 'oro_viejo')
    M.caja(x - 2.2, y - 2.2, z0, x + 2.2, y + 2.2, z0 + .9, 'piedra')
    objs.append(M.obj('globo_paris'))
    # tableros hacia el sur y hacia el norte
    for T, nm in ((mira_sur(x, y - 1.6, z0), 's'), (mira_norte(x, y + 1.6, z0), 'n')):
        B = Malla(); bp = []
        tablero(B, T, objs, bp, -4.6, 4.6, 8.2, 10.9, 'tablero_blanco', ['NOTRE-DAME DE PARIS', 'THE MUSICAL · NIGHTLY'], nombre='globo_t1' + nm)
        tablero(B, T, objs, bp, -4.6, 4.6, 5.4, 8.0, 'tablero_blanco', ['LE VILLAGE BUFFET', 'FIVE PROVINCES OF FRANCE'], letra='letra_azul', nombre='globo_t2' + nm)
        tablero(B, T, objs, bp, -4.6, 4.6, 3.2, 5.2, 'tablero_blanco', ['SIDEWALK CAFE · CREPES'], letra='letra_roja', nombre='globo_t3' + nm)
        objs.append(B.obj('globo_tableros_' + nm, T)); objs.append(focos_malla(bp, .05, 'foco', 'globo_focos_tablero_' + nm, T))
    objs.append(focos_malla(pts, .07, 'foco', 'globo_focos'))
    for T, nm in ((fachada_este(x, y), 'o'), (mira_sur(x, y), 's'), (mira_norte(x, y), 'n')):
        objs.append(texto_curvo('Paris', 'kaushan-script.ttf', 4.4, 'neon_blanco', T @ Matrix.Translation((0, 0, z0 + ZB + 9.2)), R + .25, .14, 'globo_nombre_' + nm))
    foco('globo_luz', (x, y, z0 + ZB + 9.), (.25, .4, 1.), 9000., 6.)
    return objs
