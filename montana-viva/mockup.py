"""Mockup de la montana viva: un dia completo en 20 s, en loop.

Los cuatro paisajes de ../fondo-vivo/app/res/drawable-nodpi/ se generaron con Higgsfield con el mismo encuadre; todo lo que se mueve se dibuja aqui
en la misma reticula (439x780, se recorta a 360x780 y se agranda x4 a 1440x3120).

  python3 mockup.py foto SEGUNDO salida.png
  python3 mockup.py video salida.mp4
"""
import math
import os
import re
import subprocess
import sys
from multiprocessing import Pool

import numpy as np
from PIL import Image

AQUI = os.path.dirname(os.path.abspath(__file__))
W, H, T, FPS, CORTE = 439, 780, 20.0, 30, 40
BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16 + 1 / 32
B = np.tile(BAYER, (H // 4 + 1, W // 4 + 1))[:H, :W]
YY, XX = np.mgrid[0:H, 0:W].astype(float)
ARTE = {k: np.asarray(Image.open(f"{AQUI}/../fondo-vivo/app/res/drawable-nodpi/montana_{k}.png").convert("RGB")).astype(float) for k in ("alba", "dia", "tarde", "noche")}


def rgb(h):
    return np.array([h >> 16 & 255, h >> 8 & 255, h & 255], float)


def azar(*n):
    v = 0
    for k in n:
        v = (v * 1664525 + int(k) * 374761393 + 1013904223) & 0xFFFFFFFF
        v ^= v >> 13
        v = v * 1274126177 & 0xFFFFFFFF
        v ^= v >> 16
    return v / 4294967296


def suave(a, b, x):
    x = min(1, max(0, (x - a) / (b - a)))
    return x * x * (3 - 2 * x)


# ---------------------------------------------------------------- momentos del dia

# segundo -> (paisaje, hora)
CLAVES = [(0, "alba", 6.5), (1.6, "alba", 7.2), (3.6, "dia", 9), (8.2, "dia", 16.5), (10.2, "tarde", 18.4), (11.6, "tarde", 19),
          (13.6, "noche", 20.5), (18.4, "noche", 29), (20, "alba", 30.5)]
AMB = {"alba": rgb(0xB8B4DC), "dia": rgb(0xFFFFFF), "tarde": rgb(0xFFC0B4), "noche": rgb(0x6E7CC0)}
FILO = {"alba": rgb(0xFFD0C8), "dia": rgb(0xFFFBEA), "tarde": rgb(0xFF9A5A), "noche": rgb(0x9CC0FF)}


def momento(t):
    for (a, k0, h0), (b, k1, h1) in zip(CLAVES, CLAVES[1:]):
        if t <= b:
            f = suave(a, b, t)
            return {k: (1 - f) * (k == k0) + f * (k == k1) for k in ARTE}, (h0 + (h1 - h0) * (t - a) / (b - a)) % 24
    return {k: float(k == "alba") for k in ARTE}, 6.5


# ---------------------------------------------------------------- mascaras

def mascara_cielo():
    """Cielo = lo conectado al borde de arriba sin cruzar un borde fuerte, segun los cuatro paisajes."""
    m = np.zeros((H, W), bool)
    n, a = ARTE["noche"], ARTE["alba"]
    for x in range(W):
        for y in range(205, 330):
            cn = np.abs(n[y:y + 4, x].mean(0) - n[y - 8:y - 1, x].mean(0)).sum()
            ca = a[y - 8:y - 1, x].sum(1).mean() - a[y:y + 4, x].sum(1).mean()
            if cn > 34 and (ca > 45 or 262 < x < 300):
                break
        m[:y, x] = True
    # quita picos sueltos
    f = m.sum(0)
    g = np.array([np.median(f[max(0, i - 2):i + 3]) for i in range(W)])
    return YY < np.where(np.abs(f - g) > 9, g, f)[None, :]


CIELO = mascara_cielo()
_n = ARTE["noche"]
CALIDO = np.clip((_n[..., 0] - _n[..., 2] - 30) / 60, 0, 1) * ((YY > 500) & (YY < 654))
# orden en que se prenden las casas: (x0, x1, y0, y1, segundo)
CASAS = [(0, 75, 515, 566, 10.9), (64, 150, 540, 583, 10.1), (20, 200, 566, 660, 9.5), (200, 372, 510, 580, 9.9), (200, 439, 560, 660, 10.6)]
# lo que tapa a los esquiadores: barandal, postes, tablero y pinos de los lados
ENFRENTE = ((YY >= 654) & (YY < 681)) | ((YY >= 709) & (YY < 723)) | (YY >= 737)
for p0, p1 in ((72, 91), (213, 228), (348, 367)):
    ENFRENTE |= (YY >= 654) & (XX >= p0) & (XX < p1)
ENFRENTE |= (YY > 540) & ((XX > 439 - (YY - 540) * .42) | (XX < (YY - 560) * .3))


# ---------------------------------------------------------------- lienzo

class Cuadro:
    def __init__(self, t):
        self.t = t
        self.p, self.hora = momento(t)
        self.a = sum(ARTE[k] * v for k, v in self.p.items() if v > 0)
        self.amb = sum(AMB[k] * v for k, v in self.p.items()) / 255
        self.filo = sum(FILO[k] * v for k, v in self.p.items())
        self.noche = self.p["noche"]

    def pon(self, x, y, c, a=1.0, mask=None):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < W and 0 <= y < H and not (mask is not None and mask[y, x]):
            self.a[y, x] += (c - self.a[y, x]) * a

    def suma(self, x, y, c, a):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < W and 0 <= y < H:
            self.a[y, x] += c * a

    def brillo(self, cx, cy, r, c, f, mask=None):
        x0, x1, y0, y1 = max(0, int(cx - r)), min(W, int(cx + r) + 1), max(0, int(cy - r)), min(H, int(cy + r) + 1)
        if x0 >= x1 or y0 >= y1 or f <= 0.01:
            return
        s = np.s_[y0:y1, x0:x1]
        d = np.clip(1 - np.hypot(XX[s] - cx, YY[s] - cy) / r, 0, 1) ** 2
        d = np.floor(d * 6 + B[s]) / 6 * f
        if mask is not None:
            d = d * ~mask[s]
        self.a[s] += d[..., None] * c

    def tinte(self, cx, cy, r, c, f, mask=None):
        """Luz calida: lleva el color hacia c en vez de sumarse, asi no se va a blanco."""
        x0, x1, y0, y1 = max(0, int(cx - r)), min(W, int(cx + r) + 1), max(0, int(cy - r)), min(H, int(cy + r) + 1)
        if x0 >= x1 or y0 >= y1:
            return
        s = np.s_[y0:y1, x0:x1]
        d = np.clip(1 - np.hypot(XX[s] - cx, (YY[s] - cy) * 1.25) / r, 0, 1) ** 1.5
        d = np.floor(d * 7 + B[s]) / 7 * f
        if mask is not None:
            d = d * ~mask[s]
        self.a[s] += (np.maximum(c, self.a[s] * .8) - self.a[s]) * np.clip(d, 0, 1)[..., None]

    def onda(self, n, fase=0.0):
        """Seno con n vueltas exactas por loop."""
        return math.sin(2 * math.pi * (n * self.t / T + fase))

    def paso(self, n, fase=0.0):
        return (n * self.t / T + fase) % 1


# ---------------------------------------------------------------- cielo

def aurora(c):
    f = c.noche * suave(13.2, 14.8, c.t) * (1 - suave(18, 19.6, c.t))
    if f <= 0:
        return
    alto = 330
    y, x = YY[:alto], XX[:alto]
    luz = np.zeros((alto, W, 3))
    for k, (base, amp, lar, br) in enumerate(((232, 24, 150, 1.0), (176, 20, 120, .7), (262, 14, 90, .55))):
        s = k * 2.1
        ola = base + amp * np.sin(x / 47 + s + 2 * math.pi * c.t / T) + amp * .5 * np.sin(x / 19 - s + 4 * math.pi * c.t / T) - x * .12 + 26
        d = (ola - y) / lar
        cort = .55 + .45 * np.sin(x / 5.5 + 3 * np.sin(x / 31 + s) + 6 * math.pi * c.t / T + s)
        cort *= .6 + .4 * np.sin(x / 13 - 4 * math.pi * c.t / T + s * 2)
        i = np.where(d > 0, np.exp(-d * 2.6), np.exp(d * 26)) * (.35 + .65 * cort) * np.clip(1 - d, 0, 1)
        i = np.floor(np.clip(i, 0, 1) * 9 + B[:alto]) / 9 * br
        m = np.clip(d * 1.5, 0, 1)[..., None]
        luz += i[..., None] * (rgb(0x3CFFA8) * (1 - m) + rgb(0x8A5CFF) * m)
    c.a[:alto] += luz * (CIELO[:alto, :, None] * f * .62)
    # la nieve recoge un poco de verde
    s = np.s_[330:654]
    c.a[s] += (np.clip((c.a[s].sum(2) - 190) / 200, 0, 1) * (1 - np.clip(CALIDO[s] * 3, 0, 1)))[..., None] * rgb(0x0A5C48) * (f * .30 * np.clip((YY[s] - 330) / 130, 0, 1)[..., None])


def estrellas(c):
    if c.noche < .05:
        return
    for i in range(70):
        x, y = azar(i, 1) * W, 8 + azar(i, 2) ** 1.3 * 250
        b = .5 + .5 * c.onda(4 + int(azar(i, 3) * 14), azar(i, 4))
        if CIELO[int(y), int(x)]:
            col = rgb(0xFFE8C8 if azar(i, 5) > .7 else 0xDCE8FF)
            c.pon(x, y, col, b * c.noche)
            if azar(i, 6) > .86:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    c.pon(x + dx, y + dy, col, b * .4 * c.noche)
    k = (c.t - 15.2) / .9
    if 0 < k < 1:
        for i in range(34):
            s = k * 110 - i
            if s > 0:
                c.pon(300 - s, 62 + s * .42, rgb(0xFFFFFF), (1 - i / 34) * math.sin(k * math.pi))


def luna(c):
    k = (c.t - 12.3) / 7.2
    if not 0 < k < 1:
        return
    cx, cy, r = 62 + k * 110, 300 - math.sin(k * math.pi * .62) * 206, 13
    f = min(1, k * 8, (1 - k) * 6)
    c.brillo(cx, cy, 58, rgb(0x6A7CE0), .32 * f, ~CIELO)
    c.brillo(cx, cy, 27, rgb(0xD8DCFF), .28 * f, ~CIELO)
    for y in range(-r, r + 1):
        for x in range(-r, r + 1):
            d = math.hypot(x, y)
            if d > r - .3:
                continue
            l = (x * .5 - y * .6) / r + .62
            q = rgb(0xFFFBEA if l > .85 else 0xF2E8D4 if l > .35 else 0xD0C6CC if l > 0 else 0xA8A0BC)
            for px, py, pr in ((-4, -4, 3.3), (3, 3, 2.6), (-2, 6, 2), (5, -6, 1.8), (-8, 2, 1.7)):
                if math.hypot(x - px, y - py) < pr:
                    q = q * .84
            X, Y = int(round(cx)) + x, int(round(cy)) + y
            if 0 <= X < W and CIELO[Y, X]:
                c.pon(X, Y, q, f)


def aguila(c):
    f = c.p["dia"] * suave(3.2, 4.4, c.t) * (1 - suave(8, 9.4, c.t))
    if f <= 0:
        return
    a = 2 * math.pi * c.t / 5
    x, y = 170 + 62 * math.cos(a), 236 + 15 * math.sin(a) - 8
    ala = -1 if (c.t * 2.2) % 3 < .5 else 0
    q = rgb(0x3A3A58)
    for dx, dy in ((0, 0), (1, 0), (-1, 0), (-2, -1), (2, -1), (-3, -1), (3, -1), (-4, ala), (4, ala)):
        c.pon(x + dx, y + dy, q, f)


# ---------------------------------------------------------------- teleferico

def teleferico(c):
    p0, p1 = (-14, 508), (196, 281)
    cable = rgb(0x2A2C4C) * (1 - .25 * c.noche)

    def punto(u):
        v = u / (1.9 - .9 * u)          # mas lento al alejarse
        v = 1 - (1 - u) ** 1.0 if False else u
        return p0[0] + (p1[0] - p0[0]) * v, p0[1] + (p1[1] - p0[1]) * v + 9 * math.sin(v * 3 * math.pi % math.pi)

    for i in range(420):
        x, y = punto(i / 419)
        c.pon(x, y, cable, .6)
        c.pon(x + 4 * (1 - i / 419) + 1, y + 1, cable, .4)
    for u, l in ((1 / 3, 15), (2 / 3, 9)):
        x, y = punto(u)
        for k in range(l):
            c.pon(x + 1, y + k, cable)
            if u < .5:
                c.pon(x + 2, y + k, cable * 1.3)
        for k in range(-2, 5):
            c.pon(x + k, y, cable)
    # estacion de arriba
    for y in range(6):
        for x in range(-5, 6):
            q = rgb(0xF4F6FF) if y < 2 and abs(x) < 6 - (1 - y) * 2 else rgb(0x6A4A48) if y >= 2 and abs(x) < 5 else None
            if q is not None:
                if y == 3 and x % 3 == 0:
                    q = q * (1 - c.noche) + rgb(0xFFC860) / np.maximum(c.amb, .2) * c.noche
                c.pon(198 + x, 277 + y, np.minimum(255, q * c.amb))
    for i in range(6):
        for sube in (0, 1):
            u = c.paso(1, i / 6 + sube * .08)
            u = u if sube else 1 - u
            x, y = punto(u)
            x += 0 if sube else 4 * (1 - u) + 1
            e = 1 - u * .72
            w, h = max(1, round(5 * e)), max(2, round(8 * e))
            y0 = y + max(1, round(4 * e))
            for k in range(int(y), int(y0)):
                c.pon(x, k, cable)
            col = rgb((0xE8483C, 0xF0B030, 0x3C7CE0)[i % 3]) * c.amb
            for b in range(h):
                for a in range(-w, w + 1):
                    if b in (0, h - 1) and abs(a) == w and w > 1:
                        continue
                    vid = h * .25 <= b < h * .62 and abs(a) < w
                    q = rgb(0x9CD0F0) * c.amb * (1 - c.noche) + rgb(0xFFD888) * c.noche if vid else col * (.72 if a > w * .4 else 1.12 if b == 0 else 1)
                    c.pon(x + a, y0 + b, np.minimum(255, q))
            if c.noche > .2:
                c.brillo(x, y0 + h / 2, 9 * e + 3, rgb(0xFFB850), .34 * c.noche)


# ---------------------------------------------------------------- esquiadores

RUTA = np.array([(450, 351), (425, 357), (385, 370), (356, 385), (337, 400), (318, 420), (299, 440), (268, 460), (230, 480), (200, 500),
                 (184, 520), (182, 540), (190, 560), (206, 580), (227, 600), (250, 620), (273, 640), (293, 660), (310, 680), (326, 705), (338, 740)], float)
ANCHO = np.array([2, 5, 12, 19, 25, 28, 30, 33, 42, 48, 40, 36, 34, 36, 40, 44, 48, 46, 40, 34, 30], float)

ESQUI = {
    4: ["..h", ".j.", ".p.", "kkk"],
    7: ["...h..", "..jjj.", ".ljjl.", "..pp..", "..pp..", "kkkkk."],
    11: ["....hhh...", "....hgg...", "...jjjj...", "..jjjjjjl.", ".ljjjj..l.", ".l.jjj..l.", ".l.ppp..l.", "....ppp...", "....p.pp..", "....b..b..",
         ".kkkkkkkk."],
    16: [".....hhhh.....", ".....hHggg....", ".....hhsss....", "....Jjjjj.....", "...JJjjjjj....", "..Jjjjjjjjj...", "..jj.jjjj.jsl.", "..sl.jjjj..l..",
         "..l..pppp..l..", "..l..ppppp.l..", ".l...pp.ppp.l.", ".l....pp.pp.l.", "......pp.pp...", "......bb.bb...", "...kkkkkkkkkk.", "..kkkkkkkkk..."]}
TABLA = {
    11: ["...hhh....", "...hgg....", "..jjjj....", "sjjjjjjjs.", "..jjjj....", "..jjj.....", "..pppp....", "..pp.pp...", "..p...p...", "..b...b...", ".ttttttt.."],
    16: ["....hhhh......", "....hHggg.....", "....hhsss.....", "...JJjjjj.....", "..JJjjjjjjj...", "sJJjjjjjjjjjs.", "...Jjjjj......", "...jjjjj......",
         "...ppppp......", "...pppppp.....", "..ppp..ppp....", "..pp....pp....", "..pp....pp....", "..bb....bb....", ".tttttttttttt.", "tttttttttttt.."]}
ROPA = [(0xE8483C, 0x2C3458), (0x2C8CF0, 0x3A3A4C), (0xFFB020, 0x404870), (0x9A4CE0, 0x2A2A44), (0x20B88A, 0x54403C), (0xFF5A9A, 0x303860), (0xF07028, 0x1E3A5C)]


def donde(u, s):
    """Lugar del esquiador al avance u: acelera con la perspectiva y va haciendo eses."""
    y = 351 + (3 / .045) * (math.exp(1.93 * u) - 1)
    y = min(y, 742)
    cx, an = np.interp(y, RUTA[:, 1], RUTA[:, 0]), np.interp(y, RUTA[:, 1], ANCHO)
    f = 2 * math.pi * (u * (4.2 + azar(s, 9) * 1.4) + azar(s, 8))
    return cx + math.sin(f) * an * (.55 + .35 * azar(s, 7)), y, math.cos(f)


def esquiador(c, u, s, antorcha=False):
    x, y, giro = donde(u, s)
    x1, _, _ = donde(min(1, u + .006), s)
    der = x1 > x
    h = 3 + (y - 351) * .045
    # huella que se va borrando
    visto = set()
    for j in range(1, 260):
        uu, k = u - j * .0008, j * .0008 / .0045
        if uu < 0:
            break
        hx, hy, _ = donde(uu, s)
        if (int(hx), int(hy)) in visto:
            continue
        visto.add((int(hx), int(hy)))
        q = c.a[min(H - 1, int(hy)), int(min(W - 1, max(0, hx)))] * .84
        c.pon(hx, hy, q, .7 * max(0, 1 - k / 46), ENFRENTE)
        if hy > 560:
            c.pon(hx + 3, hy, q, .5 * max(0, 1 - k / 46), ENFRENTE)
    tam = 4 if h < 5.2 else 7 if h < 8.6 else 11 if h < 13 else 16
    d = TABLA[tam] if azar(s, 5) > .66 and tam in TABLA else ESQUI[tam]
    ja, pa = ROPA[s % len(ROPA)]
    col = {"h": 0x28283C, "H": 0x8080A0, "g": 0xFFB030, "s": 0xE8B090, "j": ja, "J": ja, "p": pa, "k": 0x303048, "b": 0x1C1C2C, "l": 0x585870, "t": 0xF04870}
    an = len(d[0])
    if tam > 4:
        for k in range(an):       # sombra
            c.pon(x - an / 2 + k + 2, y + 1, c.a[min(H - 1, int(y) + 1), min(W - 1, max(0, int(x)))] * .68, .6, ENFRENTE)
    for b, fila in enumerate(d):
        for a, q in enumerate(fila):
            if q == ".":
                continue
            v = rgb(col[q]) * (1.35 if q == "J" else 1)
            v = np.minimum(255, v * np.maximum(c.amb, .5))
            if antorcha:
                v = np.minimum(255, v * .8 + rgb(0xFF9040) * .28)
            c.pon(x + (a if der else an - 1 - a) - an / 2, y - len(d) + 1 + b, v, 1, ENFRENTE)
    # nieve que levanta al dar la vuelta
    if tam > 4:
        for k in range(int(4 + h * abs(giro))):
            r1, r2 = azar(s, k, int(c.t * 15)), azar(s, k, int(c.t * 15), 2)
            c.pon(x + (-1 if der else 1) * (an * .3 + r1 * h * .9), y - r2 * h * .42, np.minimum(255, rgb(0xFFFFFF) * (c.amb * .5 + .5)), .8 - .5 * r1, ENFRENTE)
    if antorcha:
        tx, ty = x + (h * .45 if der else -h * .45), y - h * .9
        fl = .85 + .15 * math.sin(c.t * 23 + s * 2)
        c.tinte(tx, y, h * 2.1 + 5, rgb(0xFF9A48), .85 * fl, ENFRENTE)
        c.tinte(tx, ty, h * .7 + 2.5, rgb(0xFFC860), 1.1 * fl, ENFRENTE)
        for k in range(max(1, int(h * .28))):
            c.pon(tx, ty - k, rgb(0xFFF0B0 if k == 0 else 0xFFA030), 1, ENFRENTE)
            if h > 9:
                c.pon(tx + 1, ty - k * .6, rgb(0xFFC050), 1, ENFRENTE)


def gente(c):
    lista = []
    for i, ini in enumerate((.9, 1.5, 2.0, 2.3, 2.9, 3.3, 3.8, 4.2, 4.6, 5.0, 5.3, 5.9, 6.2, 6.7, 7.3, 7.7, 8.3)):
        lista.append((ini, 6.2 + azar(i, 40) * 1.6, i, False))
    for i in range(13):
        lista.append((11.5 + i * .17, 6.3, 50, True))      # misma linea: bajada de antorchas
    vivos = []
    for ini, dur, s, ant in lista:
        for v in (0, -T):
            u = (c.t - ini - v) / dur
            if 0 < u < 1:
                vivos.append((u, s, ant))
    for u, s, ant in sorted(vivos, key=lambda q: donde(q[0], q[1])[1]):
        esquiador(c, u, s, ant)


NINO = [["..hh..", ".hhhh.", "..ss..", ".jjjj.", "jjjjjj", "s.jj.s", ".pppp.", ".p..p.", ".b..b."],
        [".shh..", ".hhhh.", "j.ss..", "jjjjj.", "..jjjj", "..jj.s", ".pppp.", ".p..p.", ".b..b."]]
MUNECO = ["....kkkk....", "....kkkk....", "..kkkkkkkk..", "....wwww....", "...wkwwkw...", "...wwwoow...", "...rrrrrr...", "..wwwwwwrw..", "b.wwwkwwrwb.",
          ".bwwwwwwwb..", "..wwwkwwww..", ".wwwwwwwwww.", "wwwwwwwwwwww", "wwwwwwwwwwww", ".wwwwwwwwww."]


def ninos(c):
    mc = {"k": 0x2C2C44, "w": 0xFFFFFF, "o": 0xFF8030, "r": 0xE04050, "b": 0x6A4838}
    x0, y0 = 322, 634
    for b, fila in enumerate(MUNECO):
        for a, q in enumerate(fila):
            if q != ".":
                v = rgb(mc[q]) * (.86 if a > 8 else 1)
                c.pon(x0 + a, y0 - 14 + b, np.minimum(255, v * np.maximum(c.amb, .42)))
    for a in range(13):
        c.pon(x0 + 2 + a, y0 + 1, c.a[y0 + 1, x0 + 2 + a] * .74)
    f = suave(1.8, 2.6, c.t) * (1 - suave(10.4, 11.2, c.t))      # a cenar cuando oscurece
    if f <= 0:
        return
    for i, (x, ja) in enumerate(((304, 0x38B060), (352, 0xF06098))):
        p = c.paso(13, i * .5)
        tira = p < .22
        y = y0 + 2 - (1 if .5 < p < .62 else 0)
        nc = {"h": (0xFFD040, 0x5060E0)[i], "s": 0xF0B898, "j": ja, "p": 0x303858, "b": 0x1C1C2C}
        d = NINO[1 if tira else 0]
        for b, fila in enumerate(d):
            for a, q in enumerate(fila):
                if q != ".":
                    c.pon(x + (a if i else 5 - a), y - 8 + b, rgb(nc[q]) * np.maximum(c.amb, .45), f)
        for a in range(6):
            c.pon(x + a, y0 + 3, c.a[y0 + 3, x + a] * .78, f)
        v = (p - .2) / .5
        if 0 < v < 1:
            bx = x + 3 + (1 if i == 0 else -1) * v * 46
            by = y0 - 7 - 22 * v * (1 - v) * 4 * .7
            for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
                c.pon(bx + dx, by + dy, rgb(0xFFFFFF if dy == 0 else 0xC8D8F0), f)
        elif 1 <= v < 1.25:
            for k in range(7):
                c.pon(x + 3 + (1 if i == 0 else -1) * 46 + (azar(k, i) - .5) * 24 * (v - .9), y0 - 7 - azar(k, i, 2) * 20 * (v - .9), rgb(0xFFFFFF), f)


def pisanieve(c):
    """La maquina que empareja la pista antes de abrir."""
    u = ((c.t + 2.4) % T) / 5.2
    if u >= 1:
        return
    y = 560 - u * 196
    x = np.interp(y, RUTA[:, 1], RUTA[:, 0]) + 10
    e = (3 + (y - 351) * .045) / 12
    f = min(1, u * 8, (1 - u) * 8)
    w, h = max(3, round(17 * e)), max(2, round(10 * e))
    for b in range(h):
        for a in range(w):
            k, j = a / w, b / h
            if j < .5 and not .3 < k < .8:
                continue
            q = rgb(0x28283C) if j > .72 else rgb(0xA8D8F0) if j < .42 and .38 < k < .72 else rgb(0xE04030)
            c.pon(x - w / 2 + a, y - h + b, np.minimum(255, q * np.maximum(c.amb, .45)), f)
    for k in range(int(26 * e)):
        c.suma(x + w / 2 + k, y - h * .35 - k * .25, rgb(0xFFF0C0), .5 * f * (1 - k / (26 * e)))
    if (c.t * 3) % 1 < .4:
        c.brillo(x, y - h - 1, 9 * e + 3, rgb(0xFFA020), .9 * f)


# ---------------------------------------------------------------- pueblo y clima

def ventanas(c):
    for x0, x1, y0, y1, ini in CASAS:
        on = suave(ini, ini + .35, c.t) * (1 - suave(18.9 + azar(x0, y0) * .9, 19.9, c.t))
        if on <= 0:
            continue
        s = np.s_[y0:y1, x0:x1]
        m = (CALIDO[s] * on * (.96 + .04 * math.sin(c.t * 9 + x0)))[..., None]
        c.a[s] = np.maximum(c.a[s], _n[s] * m + c.a[s] * (1 - m))


def humo(c):
    gris = rgb(0xF2F2FA) * (c.amb * .75 + .25)
    for i, (x, y, e) in enumerate(((36, 524, .7), (103, 538, .85), (61, 568, 1.15), (336, 516, .8), (404, 538, 1.0))):
        for k in range(15):
            p = c.paso(4, k / 15 + i * .13)
            r = (1.1 + p * 4.6) * e
            cx = x + p * 20 * e + math.sin(p * 6 + k + i) * 2.4 * e
            cy = y - p * 42 * e
            for dy in range(-int(r), int(r) + 1):
                for dx in range(-int(r), int(r) + 1):
                    if dx * dx + dy * dy <= r * r and BAYER[int(cy + dy) % 4, int(cx + dx) % 4] < 1.05 - p:
                        c.pon(cx + dx, cy + dy, gris * (1 if dy < 0 else .9), .34 * (1 - p))


def nieve(c, capa):
    f = .22 + .78 * suave(11, 13.5, c.t) * (1 - suave(18.6, 19.9, c.t))
    n, vel, tam = ((170, 2, 1), (70, 4, 1), (26, 7, 2))[capa]
    for i in range(int(n * f)):
        p = (c.paso(vel, azar(i, capa, 1)))
        x = (azar(i, capa, 2) * W + 11 * c.onda(3 + capa, azar(i, capa, 3)) + p * 30) % W
        y = p * (H + 10) - 5
        q = np.minimum(255, rgb(0xFFFFFF) * (c.amb * .45 + .55))
        for b in range(tam):
            for a in range(tam):
                c.pon(x + a, y + b, q, (.5, .75, .85)[capa])


# ---------------------------------------------------------------- personaje y gato

def sprites_azotea():
    s = open(f"{AQUI}/../fondo-vivo/app/java/com/pixelsociety/fondovivo/Sprites.java", encoding="utf-8").read()
    return {n: re.findall(r'"([^"]*)"', re.search(rf"String\[\] {n} = \{{(.*?)\}};", s, re.S)[1]) for n in ("CUERPO", "CORAZON", "GATO", "GATO_CARA", "GATO_PARPADEO")}


SP = sprites_azotea()
CABEZA = [
    "...........ww.............", "..........wWww............", "..........wwww............", "........bbBBbbbbbb........", ".......bBBBbbbbbbbb.......",
    "......bBBBbbbbbbbbbb......", "......bBBbbbbbbbbbbb......", ".....cbBbbbbbbbbbbbbc.....", "....cCrRrRrRrRrRrRrRCc....", "....cCRrRrRrRrRrRrRrCc....",
    "....cChHHhhhhhhhhhhhCc....", "....cChHhhhhhhhhhhhDCc....", ".....chhhhhhhhhhhhDDc.....", "......hhhhhDhhhhDhDD......", ".......DhDhDDhhDDhD......."]
BUFANDA = ["......ffffffffffffff......", ".....fFFffffffffffFff.....", "......gggfffffffffgg......"]
PCOL = {"w": 0xFFF4E0, "W": 0xFFFFFF, "b": 0xE8A030, "B": 0xFFD070, "r": 0xC07820, "R": 0xFFC860, "h": 0x94584A, "H": 0xD08A64, "D": 0x5E3440,
        "c": 0x3C4470, "C": 0x6A78B0, "f": 0x38A0C8, "F": 0x80D8F0, "g": 0x24708C, "j": 0xC83C44, "J": 0xF06C60, "k": 0x8A2438, "s": 0xF4E4D0, "t": 0x2C3458,
        "x": 0xFFF0E0, "X": 0xFFFFFF}
GCOL = {"o": 0xF09048, "O": 0xFFB870, "d": 0xB85A34, "i": 0xFF98A8, "w": 0xFFF0E0, "e": 0x9DFF70, "x": 0x1A1020, "n": 0xFF7A90, "f": 0xE04848, "F": 0xFF8878}


def doble(filas):
    """Agranda x2 con EPX: suaviza las diagonales y queda en la misma reticula fina del paisaje."""
    h, w = len(filas), len(filas[0])
    g = lambda y, x: filas[y][x] if 0 <= y < h and 0 <= x < w else "."
    o = [["."] * (w * 2) for _ in range(h * 2)]
    for y in range(h):
        for x in range(w):
            p, a, b, i, d = g(y, x), g(y - 1, x), g(y, x + 1), g(y, x - 1), g(y + 1, x)
            o[y * 2][x * 2] = a if i == a and i != d and a != b else p
            o[y * 2][x * 2 + 1] = b if a == b and a != i and b != d else p
            o[y * 2 + 1][x * 2] = i if d == i and d != b and i != a else p
            o[y * 2 + 1][x * 2 + 1] = d if b == d and b != a and d != i else p
    return ["".join(f) for f in o]


def pega(c, filas, x0, y0, col):
    h, w = len(filas), len(filas[0])
    tibio = np.maximum(c.amb, 0) * .84 + rgb(0xFFD8B0) / 255 * .16
    for y in range(h):
        for x in range(w):
            q = filas[y][x]
            if q == ".":
                continue
            v = np.minimum(255, rgb(col[q]) * tibio)
            if x + 1 >= w or filas[y][x + 1] == ".":
                v = v + (c.filo - v) * .55
            elif y == 0 or filas[y - 1][x] == ".":
                v = v + (c.filo - v) * .38
            elif x == 0 or filas[y][x - 1] == ".":
                v = v * .78
            c.pon(x0 + x, y0 + y, v)


CAB2, BUF2, CUE2, COR2 = doble(CABEZA), doble(BUFANDA), doble(SP["CUERPO"][2:]), doble(SP["CORAZON"])


def personajes(c):
    bx, base = 154, 663
    for x in range(bx - 2, bx + 56):
        for y in (base - 1, base):
            c.pon(x, y, c.a[y, x] * .62)
    yc = base - len(CUE2)
    pega(c, CUE2, bx, yc, PCOL)
    pega(c, COR2, bx + 18, yc + 15, PCOL)
    cab = 1 if c.paso(16) < .3 else 0
    lad = round(1.3 * c.onda(3, .1))
    pega(c, CAB2, bx + lad, yc - len(CAB2) - 1 + cab, PCOL)
    pega(c, BUF2, bx, yc - 4, PCOL)
    # punta de la bufanda con el viento
    for k in range(25):
        u = k / 24
        x = bx + 12 - u * 5 + math.sin(u * 4 - 2 * math.pi * c.paso(9)) * 2.4 * u
        for w in range(6):
            q = rgb(0x80D8F0 if k % 8 > 5 else 0x24708C if w > 4 else 0x38A0C8) * np.maximum(c.amb, .4)
            c.pon(x + w, yc + 2 + k, np.minimum(255, q), 1 if k < 23 or w % 2 == 0 else 0)
    # vaho al respirar
    for k in range(9):
        p = c.paso(6, k * .018)
        if p < .45 and c.p["dia"] < .9:
            c.pon(bx + 46 + p * 22 + azar(k, 1) * 5, yc - 12 - p * 12 - azar(k, 2) * 4, rgb(0xFFFFFF), .34 * (1 - p / .45))

    gx = 211
    gato = doble(SP["GATO"])
    yg = base - len(gato)
    for x in range(gx - 1, gx + 34):
        c.pon(x, base, c.a[base, x] * .62)
    for k in range(44):
        u = k / 43
        x = gx + 23 + u * 6 + math.sin(u * 2.6 + 2 * math.pi * c.paso(5)) * 8 * u + max(0, u - .75) * 24
        y = 656 + k - max(0, u - .82) * 30
        for w in range(-2, 4):
            q = 0xFFF0E0 if k > 38 else 0xB85A34 if k % 11 > 6 else 0xFFB870 if w < 0 else 0xF09048
            c.pon(x + w, y, np.minimum(255, rgb(q) * (c.amb * .84 + .16) * (1 if w < 3 else .75)))
    ve = 5.2 < c.t < 7.4 or 16 < c.t < 18.2
    cierra = 6.2 < c.t < 6.34 or 17 < c.t < 17.14
    filas = list(SP["GATO"])
    if ve:
        filas[3:9] = SP["GATO_PARPADEO" if cierra else "GATO_CARA"]
    filas[9] = "....ffffffff...."
    filas[10] = "...fFfffffffff.."[:16]
    pega(c, doble(filas), gx, yg, GCOL)
    if ve and not cierra and c.noche > .3:
        for x, y in ((4, 5), (5, 5), (4, 6), (10, 5), (11, 5), (10, 6)):
            for a in range(4):
                c.pon(gx + x * 2 + a % 2, yg + y * 2 + a // 2, rgb(0xC0FF88), .85 * c.noche)
    # chocolate caliente
    for y in range(13):
        for x in range(13):
            q = 0x6A3A30 if y < 2 and 1 < x < 11 else 0xE04848 if 5 < y < 9 else 0xFFF4E8
            c.pon(258 + x, 650 + y, np.minimum(255, rgb(q) * c.amb * (.78 if x > 9 else 1)))
    for a, b in ((13, 3), (14, 4), (15, 5), (15, 6), (15, 7), (14, 8), (13, 9), (13, 4), (14, 7)):
        c.pon(258 + a, 650 + b, rgb(0xE0D4D0) * c.amb)
    for k in range(28):
        p = c.paso(7, k / 28)
        c.pon(264 + math.sin(p * 7 + k * .1) * (1.4 + p * 4), 648 - p * 30, rgb(0xFFFFFF), .5 * (1 - p))


# ---------------------------------------------------------------- salida

def cuadro(t):
    c = Cuadro(t % T)
    estrellas(c)
    aurora(c)
    luna(c)
    aguila(c)
    teleferico(c)
    ventanas(c)
    nieve(c, 0)
    pisanieve(c)
    ninos(c)
    gente(c)
    humo(c)
    nieve(c, 1)
    personajes(c)
    nieve(c, 2)
    return np.rint(np.clip(c.a, 0, 255)).astype(np.uint8)[:, CORTE:CORTE + 360], c.hora


def _cuadro(i):
    return cuadro(i / FPS)[0].tobytes()


if __name__ == "__main__":
    if sys.argv[1] == "foto":
        im, h = cuadro(float(sys.argv[2]))
        Image.fromarray(im).save(sys.argv[3])
        print(f"{int(h):02d}:{int(h % 1 * 60):02d}")
    else:
        ff = subprocess.Popen(["ffmpeg", "-v", "error", "-y", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", "360x780", "-r", str(FPS), "-i", "-", "-vf",
                               "scale=1440:3120:flags=neighbor:out_color_matrix=bt709:out_range=tv,format=yuv420p", "-c:v", "libx264", "-profile:v", "high",
                               "-level", "5.1", "-preset", "medium", "-crf", "18", "-maxrate", "40M", "-bufsize", "40M", "-color_primaries", "bt709", "-color_trc",
                               "bt709", "-colorspace", "bt709", "-movflags", "+faststart", sys.argv[2]], stdin=subprocess.PIPE)
        with Pool() as p:
            for b in p.imap(_cuadro, range(int(T * FPS)), chunksize=8):
                ff.stdin.write(b)
        ff.stdin.close()
        sys.exit(ff.wait())
