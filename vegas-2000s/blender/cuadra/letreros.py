"""El letrero del Paris: el globo Montgolfier de neón sobre su base de cuatro caras. El anuncio del Aladdin está en jardin.py.

Medidas del informe del arquitecto (fotos aéreas y de noche): diámetro ~21 m, tope a ~48 m, base tipo caja de
0.85 D de ancho por 0.5 D de alto con marco granate. Los textos de las caras son genéricos (inglés y francés decorativo
del propio hotel); no se copian logotipos. Lo que las fotos no dejan ver (pie bajo la caja, contenido de las caras en
2000–2005) se resolvió sobrio: es interpretación.
"""
import math
import bpy
from mathutils import Matrix, Vector
from base import Malla, MAT, texto
from torre import viga


def mira_sur(x, y, z=0.): return Matrix.Translation((x, y, z))
def mira_norte(x, y, z=0.): return Matrix.Translation((x, y, z)) @ Matrix.Rotation(math.pi, 4, 'Z')
def mira_oeste(x, y, z=0.): return Matrix.Translation((x, y, z)) @ Matrix.Rotation(-math.pi / 2, 4, 'Z')
def mira_este(x, y, z=0.): return Matrix.Translation((x, y, z)) @ Matrix.Rotation(math.pi / 2, 4, 'Z')


def texto_globo(txt, fuente, alto, mat, T, R, grosor=.14, giro=0., nombre='rotulo'):
    """Texto manuscrito envuelto en un cilindro vertical de radio R y girado `giro` (rad) sobre su plano: la línea de
    base sube hacia la derecha. T pone el eje del cilindro a la altura del centro del texto; el texto mira a -Y de T."""
    o = texto(txt, fuente, alto, mat, Matrix.Identity(4), grosor, nombre + '_c'); dg = bpy.context.evaluated_depsgraph_get()
    me = bpy.data.meshes.new_from_object(o.evaluated_get(dg)); bpy.data.objects.remove(o)
    ys = [v.co.y for v in me.vertices]; xs = [v.co.x for v in me.vertices]; cy = (min(ys) + max(ys)) / 2; cx = (min(xs) + max(xs)) / 2
    c, s = math.cos(giro), math.sin(giro)
    for v in me.vertices:
        x, y = v.co.x - cx, v.co.y - cy; x, y = x * c - y * s, x * s + y * c
        a = x / R; r = R + v.co.z; v.co.x = r * math.sin(a); v.co.y = y; v.co.z = r * math.cos(a)
    n = bpy.data.objects.new(nombre, me); bpy.context.scene.collection.objects.link(n); me.materials.clear(); me.materials.append(MAT[mat][0])
    n.matrix_world = T @ Matrix.Rotation(math.pi / 2, 4, 'X'); return n


def globo(x, y, z0=0., D=21., tope=48., solo_base=False):
    """Letrero del Paris: globo aerostático azul cobalto con 32 meridianos de neón blanco, banda roja con festones
    amarillos, banda de celosía en X, medallones dorados y el nombre manuscrito e inclinado, sobre una base de cuatro caras."""
    objs = []; M = Malla(); R = D / 2; HE = 1.19 * D; ZE = z0 + tope - HE; ze = HE - R; rn = .17 * D
    def radio(z):                                             # radio de la envolvente a la altura z sobre la boca
        if z >= ze: return math.sqrt(max(0., R * R - (z - ze) ** 2))
        return rn + (R - rn) * math.sin(math.pi / 2 * max(0., z) / ze) ** .85
    zs = [ze * i / 16 for i in range(16)] + [ze + R * math.sin(math.pi / 2 * i / 18) for i in range(19)]
    P = [(radio(z), z) for z in zs]; P[-1] = (0., HE)
    M.torno(P, x, y, 'pa_globo_azul', 64, z0=ZE)
    def pt(a, z, sale=.1): r = radio(z) + sale; return (x + r * math.cos(a), y + r * math.sin(a), ZE + z)
    def aro(z, mat, g=.12, sale=.1): r = radio(z) + sale; M.torno([(r, z - g / 2), (r + g, z), (r, z + g / 2)], x, y, mat, 64, z0=ZE)
    def banda(za, zb, mat, sale=.05): M.torno([(radio(za + (zb - za) * i / 8) + sale, za + (zb - za) * i / 8) for i in range(9)], x, y, mat, 64, z0=ZE)
    # 32 meridianos de neón blanco, de la boca al aro de la corona
    NM = 32; ztop = .93 * HE
    for k in range(NM):
        a = 2 * math.pi * (k + .5) / NM; ant = None
        for z in [zz for zz in zs if zz < ztop] + [ztop]:
            p = pt(a, z)
            if ant: viga(M, ant, p, .06, 'pa_neon_blanco')
            ant = p
    aro(ztop, 'pa_neon_amarillo', .14); aro(.965 * HE, 'pa_neon_amarillo', .1)
    # banda roja con festones amarillos (0.72–0.80 de la altura)
    za, zb = .72 * HE, .80 * HE
    banda(za, zb, 'pa_banda_roja'); aro(za, 'pa_neon_amarillo', .16); aro(zb, 'pa_neon_amarillo', .16); aro(.835 * HE, 'pa_neon_amarillo', .1)
    NF = 16
    for k in range(NF):
        a0 = 2 * math.pi * k / NF; ant = antr = None
        for i in range(11):
            t = i / 10; a = a0 + t * 2 * math.pi / NF; s = math.sin(math.pi * t)
            p = pt(a, za - .045 * HE * s, .12); q = pt(a, za + (zb - za) * (.2 + .6 * s), .14)
            if ant: viga(M, ant, p, .13, 'pa_neon_amarillo')
            ant, antr = p, q
    # banda de celosía en X amarilla sobre rojo (0.38–0.47)
    za, zb = .38 * HE, .47 * HE
    banda(za, zb, 'pa_banda_roja'); aro(za, 'pa_neon_amarillo', .2); aro(zb, 'pa_neon_amarillo', .2)
    for k in range(NM):
        a0, a1 = 2 * math.pi * k / NM, 2 * math.pi * (k + 1) / NM
        for (aa, ab) in ((a0, a1), (a1, a0)):
            ant = None
            for i in range(5):
                t = i / 4; p = pt(aa + (ab - aa) * t, za + (zb - za) * t, .12)
                if ant: viga(M, ant, p, .12, 'pa_neon_amarillo')
                ant = p
    # medallones dorados de cara de sol (Ø 0.27 D) al poniente y al oriente, sobre el ecuador
    rm = .135 * D; zc = .6 * HE
    for phi in (math.pi, 0.):
        n = Vector((math.cos(phi), math.sin(phi), 0)); t = Vector((-math.sin(phi), math.cos(phi), 0)); C = Vector((x, y, ZE + zc)) + n * (radio(zc) + .12)
        def disco(r0, r1, mat, sale, seg=40, a0=0., a1=2 * math.pi):
            for i in range(seg):
                b0 = a0 + (a1 - a0) * i / seg; b1 = a0 + (a1 - a0) * (i + 1) / seg
                q = [C + n * sale + (t * math.cos(b) + Vector((0, 0, math.sin(b)))) * r for b, r in ((b0, r0), (b1, r0), (b1, r1), (b0, r1))]
                M.cara(q[1:] if r0 < 1e-6 else q, mat, n)
        disco(0., rm, 'pa_medallon_osc', 0.); disco(rm * .52, rm * .9, 'pa_medallon', .04); disco(0., rm * .47, 'pa_medallon', .08)
        for i in range(40):                                   # canto del disco y aro de neón
            b0, b1 = 2 * math.pi * i / 40, 2 * math.pi * (i + 1) / 40; e0 = (t * math.cos(b0) + Vector((0, 0, math.sin(b0)))) * rm; e1 = (t * math.cos(b1) + Vector((0, 0, math.sin(b1)))) * rm
            M.cara([C + e0, C + e1, C + e1 - n * .7, C + e0 - n * .7], 'pa_medallon_osc', e0 + e1); viga(M, C + e0 * 1.03, C + e1 * 1.03, .12, 'pa_neon_amarillo')
        for i in range(24):                                   # rayos
            b = 2 * math.pi * i / 24; e = t * math.cos(b) + Vector((0, 0, math.sin(b))); f = t * -math.sin(b) + Vector((0, 0, math.cos(b)))
            M.cara([C + n * .06 + e * rm * .54 - f * .12, C + n * .06 + e * rm * .54 + f * .12, C + n * .06 + e * rm * .88], 'pa_medallon_osc', n)
        for sx in (-1, 1):                                    # cara: ojos, nariz y boca apenas insinuados
            e = C + n * .1 + t * sx * rm * .17 + Vector((0, 0, rm * .1)); M.cara([e - t * .28, e - Vector((0, 0, .1)), e + t * .28, e + Vector((0, 0, .1))], 'pa_medallon_osc', n)
        e = C + n * .1; M.cara([e + Vector((0, 0, rm * .08)) - t * .06, e + Vector((0, 0, rm * .08)) + t * .06, e - Vector((0, 0, rm * .1)) + t * .16, e - Vector((0, 0, rm * .1)) - t * .16], 'pa_medallon_osc', n)
        e = C + n * .1 - Vector((0, 0, rm * .22)); M.cara([e - t * .4, e - Vector((0, 0, .12)), e + t * .4, e + Vector((0, 0, .05))], 'pa_medallon_osc', n)
    if solo_base: M = Malla()                                 # el globo lo pone la pieza de Meshy: aquí nada más la caja con los letreros
    # boca del globo: aro de neón azul, faldón y barquilla hasta la caja
    ZT = ZE - 1.6                                             # tope de la caja
    aro(0., 'pa_neon_azul', .3, .15); aro(.035 * HE, 'pa_neon_blanco', .12)
    M.torno([(rn + .05, ZE - z0), (rn + .5, ZE - z0 - .35), (rn + .2, ZE - z0 - .7), (rn + 1.1, ZT - z0 + .25), (rn + 1.1, ZT - z0)], x, y, 'pa_globo_azul', 40, z0=z0)
    r = rn + 1.15; M.torno([(r, -.1), (r + .16, 0), (r, .1)], x, y, 'pa_neon_blanco', 40, z0=ZT + .3)
    # base: caja de cuatro caras con marco granate (0.85 D × 0.5 D)
    a = .425 * D; hb = .5 * D; ZB = ZT - hb; g = .9
    M.caja(x - a + .5, y - a + .5, ZB + .3, x + a - .5, y + a - .5, ZT - .3, 'pa_granate')
    for zc0, zc1, sale in ((ZB, ZB + .45, .0), (ZB + .45, ZB + .8, -.25), (ZT - .8, ZT - .45, -.25), (ZT - .45, ZT, .0), (ZT, ZT + .2, -.6)):   # cornisas de abajo y de arriba
        M.caja(x - a - sale, y - a - sale, zc0, x + a + sale, y + a + sale, zc1, 'pa_granate')
    for z in (ZB + .45, ZT - .45): M.caja(x - a - .06, y - a - .06, z - .06, x + a + .06, y + a + .06, z + .06, 'oro_viejo')
    for sx in (-1, 1):
        for sy in (-1, 1):                                    # postes de esquina con remate dorado
            px, py = x + sx * (a - .1), y + sy * (a - .1)
            M.torno([(.62, 0), (.62, hb - .9), (.8, hb - .7), (.8, hb), (.5, hb + .2), (.3, hb + .7), (.5, hb + 1.), (.0, hb + 1.5)], px, py, 'pa_granate', 12, z0=ZB)
            M.torno([(.0, -.36), (.3, -.2), (.36, 0), (.3, .2), (.0, .36)], px, py, 'oro', 10, z0=ZT + 1.75)
    caras = []
    for T, nm in ((mira_sur(x, y - a + .5, 0), 's'), (mira_norte(x, y + a - .5, 0), 'n'), (mira_oeste(x - a + .5, y, 0), 'o'), (mira_este(x + a - .5, y, 0), 'e')):
        B = Malla(); w = a - .62
        B.rect(-w + g, w - g, ZB + .8 + g, ZT - .8 - g, -.12, 'pa_tablero')
        for u0, u1, za, zb in ((-w, w, ZB + .8, ZB + .8 + g), (-w, w, ZT - .8 - g, ZT - .8), (-w, -w + g, ZB + .8, ZT - .8), (w - g, w, ZB + .8, ZT - .8)):   # marco
            B.caja(u0, -.3, za, u1, 0, zb, 'pa_granate', 'Y')
        m = g - .12
        for u0, u1, za, zb in ((-w + m, w - m, ZB + .8 + m, ZB + .8 + g), (-w + m, w - m, ZT - .8 - g, ZT - .8 - m), (-w + m, -w + g, ZB + .8 + m, ZT - .8 - m), (w - g, w - m, ZB + .8 + m, ZT - .8 - m)):
            B.caja(u0, -.36, za, u1, -.1, zb, 'oro_viejo', 'Y')                                                   # filete dorado
        nf = 9
        for i in range(nf):                                   # crestería de medios puntos sobre la cornisa
            c = -w + (i + .5) * 2 * w / nf; rr = w / nf * .8; ant = None
            for j in range(9):
                b = math.pi * j / 8; p = (c - rr * math.cos(b), -.2, ZT + .2 + rr * .8 * math.sin(b))
                if ant: viga(B, ant, p, .14, 'oro_viejo')
                ant = p
        objs.append(B.obj('globo_base_' + nm, T)); zm = (ZB + ZT) / 2
        objs.append(texto('PARIS', 'playfair.ttf', 2.3, 'pa_letra_oro', T @ Matrix.Translation((0, -.14, zm + .5)), .06, 'globo_base_t1' + nm))
        objs.append(texto('CASINO · HOTEL · SPECTACLES', 'playfair.ttf', .78, 'pa_letra_oro', T @ Matrix.Translation((0, -.14, zm - 1.5)), .05, 'globo_base_t2' + nm))
    # pie: machón de piedra con zócalo y cornisa (bajo la caja las fotos no dejan ver; interpretación sobria)
    b = .17 * D
    M.caja(x - b, y - b, z0, x + b, y + b, ZB, 'pa_piedra', 'zZ'); M.caja(x - b - .5, y - b - .5, z0, x + b + .5, y + b + .5, z0 + 1.1, 'pa_piedra', 'z')
    M.caja(x - b - .35, y - b - .35, ZB - .9, x + b + .35, y + b + .35, ZB - .45, 'pa_piedra'); M.caja(x - b - .8, y - b - .8, ZB - .45, x + b + .8, y + b + .8, ZB, 'pa_piedra')
    for sx in (-1, 1):                                        # tornapuntas de la caja al machón
        for sy in (-1, 1): viga(M, (x + sx * b, y + sy * b, ZB - 3.2), (x + sx * (a - 1.5), y + sy * (a - 1.5), ZB + .1), .5, 'pa_granate')
    M.caja(x - b - 2.6, y - b - 2.6, z0, x + b + 2.6, y + b + 2.6, z0 + .55, 'pa_piedra', 'z'); M.caja(x - b - 2.35, y - b - 2.35, z0 + .5, x + b + 2.35, y + b + 2.35, z0 + 1.25, 'seto', 'z')   # jardinera con seto
    objs.append(M.obj('globo_paris'))
    if solo_base: return objs
    # el nombre, manuscrito e inclinado 12°, hacia el sur y hacia el norte (así lo lee quien viene por la avenida)
    for T, nm in ((mira_sur(x, y), 's'), (mira_norte(x, y), 'n')):
        objs.append(texto_globo('Paris', 'kaushan-script.ttf', .4 * D, 'pa_neon_letra', T @ Matrix.Translation((0, 0, ZE + .57 * HE)), R + .5, .16, math.radians(12.), 'globo_nombre_' + nm))
        objs.append(texto_globo('Paris', 'kaushan-script.ttf', .4 * D, 'pa_neon_rojo', T @ Matrix.Translation((.45, 0, ZE + .57 * HE - .4)), R + .25, .1, math.radians(12.), 'globo_sombra_' + nm))   # filo rojo detrás
    return objs
