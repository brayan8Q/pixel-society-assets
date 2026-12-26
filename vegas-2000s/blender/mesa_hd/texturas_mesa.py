"""Texturas impresas de la mesa de blackjack detallada: paño, cartas, fichas, alfombra y letrero.
Todo dibujado aquí con Pillow; no se usa ninguna imagen ni logotipo de terceros.
Uso: python texturas_mesa.py CARPETA_DE_SALIDA
"""
import math, os, random, sys
from PIL import Image, ImageDraw, ImageFilter, ImageFont

OUT = sys.argv[1] if len(sys.argv) > 1 else 'tex'
os.makedirs(OUT, exist_ok=True)
F = '/usr/share/fonts/truetype/'
SERIF, SANS, SANSB = F + 'dejavu/DejaVuSerif-Bold.ttf', F + 'dejavu/DejaVuSans.ttf', F + 'dejavu/DejaVuSans-Bold.ttf'
font = lambda p, s: ImageFont.truetype(p, int(s))
random.seed(7)

# ------------------------------------------------------------------ PAÑO
# cubre x de -1.15 a 1.15 y z (hacia el jugador) de -.28 a .95; arriba de la imagen queda el dealer
AX, Z0, Z1 = 1.15, -.28, .95
W = 4096; PPM = W / (2 * AX); H = int(round((Z1 - Z0) * PPM / 8)) * 8
px = lambda x, z: ((x + AX) * PPM, (z - Z0) * PPM)
ORO, CREMA, VERDE = (226, 190, 78, 255), (240, 233, 208, 255), (14, 102, 60)

def glifo(ch, f, color):
    """una letra centrada en un lienzo cuadrado, lista para girarla"""
    s = int(f.size * 2.4); im = Image.new('RGBA', (s, s), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.text((s / 2, s / 2), ch, font=f, fill=color, anchor='mm'); return im

def arco(im, txt, a, b, zc, alto, color, fuente=SERIF, aire=.12):
    """texto sobre un arco de elipse x = a·sen(α), z = zc + b·cos(α); se lee desde el lado del jugador"""
    f = font(fuente, alto * PPM / .73); anchos = [f.getlength(c) + aire * f.size for c in txt]; total = sum(anchos)
    N = 4000; al = [-1.45 + 2.9 * i / N for i in range(N + 1)]; pts = [(a * math.sin(t) * PPM, (zc + b * math.cos(t)) * PPM) for t in al]
    s = [0]
    for i in range(N): s.append(s[-1] + math.hypot(pts[i + 1][0] - pts[i][0], pts[i + 1][1] - pts[i][1]))
    mid = s[N // 2]; pos = mid - total / 2; j = 0
    for c, w in zip(txt, anchos):
        obj = pos + w / 2; pos += w
        while j < N and s[j + 1] < obj: j += 1
        t = al[j] + (al[j + 1] - al[j]) * ((obj - s[j]) / max(1e-9, s[j + 1] - s[j]))
        if c == ' ': continue
        x, z = a * math.sin(t), zc + b * math.cos(t); g = glifo(c, f, color).rotate(math.degrees(math.atan2(b * math.sin(t), a * math.cos(t))), resample=Image.BICUBIC)
        X, Y = px(x, z); im.alpha_composite(g, (int(X - g.width / 2), int(Y - g.height / 2)))

def linea_arco(d, a, b, zc, amax, ancho, color):
    pts = [px(a * math.sin(t), zc + b * math.cos(t)) for t in [-amax + 2 * amax * i / 400 for i in range(401)]]
    d.line(pts, fill=color, width=max(1, int(ancho * PPM)), joint='curve')
    return pts[0], pts[-1]

def pano():
    im = Image.new('RGBA', (W, H), VERDE + (255,)); d = ImageDraw.Draw(im)
    # círculos de apuesta: los mismos cinco lugares que usa el juego
    for k in range(5):
        t = math.pi * (.12 + k * .19); cx, cz = math.cos(t) * .74, math.sin(t) * .62; X, Y = px(cx, cz); r = .095 * PPM
        d.ellipse((X - r, Y - r, X + r, Y + r), outline=ORO, width=int(.0075 * PPM))
        r2 = .083 * PPM; d.ellipse((X - r2, Y - r2, X + r2, Y + r2), outline=(226, 190, 78, 120), width=max(1, int(.0015 * PPM)))
    arco(im, 'BLACKJACK PAYS 3 TO 2', .60, .245, 0, .046, CREMA)
    arco(im, "DEALER MUST DRAW TO 16 AND STAND ON ALL 17's", .66, .297, 0, .0185, ORO, fuente=SANSB, aire=.1)
    p0, p1 = linea_arco(d, .80, .327, 0, .74, .0042, ORO); q0, q1 = linea_arco(d, .80, .371, 0, .74, .0042, ORO)
    d.line([p0, q0], fill=ORO, width=int(.0042 * PPM)); d.line([p1, q1], fill=ORO, width=int(.0042 * PPM))
    arco(im, 'INSURANCE PAYS 2 TO 1', .80, .349, 0, .0225, CREMA, aire=.2)
    im.convert('RGB').save(os.path.join(OUT, 'fieltro.png'))

# ------------------------------------------------------------------ CARTAS
CWp, CHp = 640, 900
ROJO, NEGRO = (196, 22, 34), (22, 22, 26)
PALO = {'p': '♠', 'c': '♥', 'd': '♦', 't': '♣'}
PIPS = {1: [(.5, .5)], 2: [(.5, .2), (.5, .8)], 3: [(.5, .2), (.5, .5), (.5, .8)], 4: [(.3, .2), (.7, .2), (.3, .8), (.7, .8)],
        5: [(.3, .2), (.7, .2), (.5, .5), (.3, .8), (.7, .8)], 6: [(.3, .2), (.7, .2), (.3, .5), (.7, .5), (.3, .8), (.7, .8)],
        7: [(.3, .2), (.7, .2), (.5, .35), (.3, .5), (.7, .5), (.3, .8), (.7, .8)], 8: [(.3, .2), (.7, .2), (.5, .35), (.3, .5), (.7, .5), (.5, .65), (.3, .8), (.7, .8)],
        9: [(.3, .2), (.7, .2), (.3, .4), (.7, .4), (.5, .5), (.3, .6), (.7, .6), (.3, .8), (.7, .8)],
        10: [(.3, .2), (.7, .2), (.5, .3), (.3, .4), (.7, .4), (.3, .6), (.7, .6), (.5, .7), (.3, .8), (.7, .8)]}

def base_carta(color=(250, 248, 241)):
    im = Image.new('RGBA', (CWp, CHp), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    d.rounded_rectangle((0, 0, CWp - 1, CHp - 1), radius=44, fill=color + (255,), outline=(200, 198, 190, 255), width=3); return im, d

def sello(im, txt, f, color, x, y, giro=0):
    s = int(f.size * 2.2); g = Image.new('RGBA', (s, s), (0, 0, 0, 0)); ImageDraw.Draw(g).text((s / 2, s / 2), txt, font=f, fill=color + (255,), anchor='mm')
    if giro: g = g.rotate(giro, resample=Image.BICUBIC)
    im.alpha_composite(g, (int(x - s / 2), int(y - s / 2)))

def carta(rango, palo):
    im, d = base_carta(); col = ROJO if palo in 'cd' else NEGRO; g = PALO[palo]
    fr, fs = font(SERIF, 104 if rango != '10' else 88), font(SANS, 84)
    for giro, (x, y) in ((0, (70, 86)), (180, (CWp - 70, CHp - 86))):
        sello(im, rango, fr, col, x, y, giro); sello(im, g, fs, col, x, y + (96 if not giro else -96), giro)
    if rango in 'JQK':
        m = 118; d.rounded_rectangle((m, m - 10, CWp - m, CHp - m + 10), radius=18, outline=col + (255,), width=6)
        d.rounded_rectangle((m + 16, m + 6, CWp - m - 16, CHp - m - 6), radius=12, outline=(190, 150, 60, 255), width=3)
        d.rounded_rectangle((m + 16, m + 6, CWp - m - 16, CHp - m - 6), radius=12, fill=(250, 240, 214, 255), outline=(190, 150, 60, 255), width=3)
        sello(im, rango, font(SERIF, 380), col, CWp / 2, CHp / 2 - 8)
        fp = font(SANS, 110); sello(im, g, fp, col, m + 76, m + 84); sello(im, g, fp, col, CWp - m - 76, CHp - m - 84, 180)
    else:
        n = 1 if rango == 'A' else int(rango); fp = font(SANS, 330 if n == 1 else 150)
        for u, v in PIPS[n]: sello(im, g, fp, col, CWp * (.5 + (u - .5) * 1.12), CHp * (.5 + (v - .5) * 1.04), 180 if v > .5 else 0)
    im.save(os.path.join(OUT, f'carta_{rango}{palo}.png'))

def reverso():
    im, d = base_carta(); m = 34; d.rounded_rectangle((m, m, CWp - m, CHp - m), radius=22, fill=(168, 22, 36, 255))
    capa = Image.new('RGBA', (CWp, CHp), (0, 0, 0, 0)); c = ImageDraw.Draw(capa); paso = 46
    for i in range(-CHp, CWp + CHp, paso): c.line((i, 0, i + CHp, CHp), fill=(255, 240, 235, 150), width=3); c.line((i, CHp, i + CHp, 0), fill=(255, 240, 235, 150), width=3)
    masc = Image.new('L', (CWp, CHp), 0); ImageDraw.Draw(masc).rounded_rectangle((m + 22, m + 22, CWp - m - 22, CHp - m - 22), radius=12, fill=255)
    im.paste(capa, (0, 0), Image.composite(capa.split()[3], Image.new('L', (CWp, CHp), 0), masc))
    d = ImageDraw.Draw(im); d.rounded_rectangle((m + 20, m + 20, CWp - m - 20, CHp - m - 20), radius=14, outline=(255, 240, 235, 255), width=5)
    r = 92; d.ellipse((CWp / 2 - r, CHp / 2 - r, CWp / 2 + r, CHp / 2 + r), fill=(168, 22, 36, 255), outline=(255, 240, 235, 255), width=6)
    sello(im, '♠', font(SANS, 110), (255, 240, 235), CWp / 2, CHp / 2 - 4)
    im.save(os.path.join(OUT, 'carta_reverso.png'))

# ------------------------------------------------------------------ FICHAS
# cara en el círculo de centro (.25,.25) y radio .25 del UV; canto en la mitad de arriba (v de .5 a 1)
FICHAS = {'1': ((236, 234, 226), (38, 70, 150), (40, 60, 130)), '2': ((232, 150, 170), (30, 30, 34), (120, 40, 70)), '5': ((190, 26, 34), (240, 236, 226), (150, 20, 28)),
          '25': ((22, 120, 66), (240, 236, 226), (16, 90, 50)), '100': ((24, 24, 28), (236, 232, 220), (24, 24, 28)), '500': ((98, 44, 140), (240, 236, 226), (80, 34, 118)), '1000': ((232, 190, 40), (40, 38, 34), (150, 110, 10))}
def ficha(den, base, inserto, tinta):
    S = 1024; im = Image.new('RGB', (S, S), base); d = ImageDraw.Draw(im); cx, cy, R = S * .25, S * .75, S * .25
    d.ellipse((cx - R, cy - R, cx + R, cy + R), fill=base)
    for j in range(6):
        a0 = j * 60 - 11; d.pieslice((cx - R, cy - R, cx + R, cy + R), a0, a0 + 22, fill=inserto)
        d.rectangle((int((j / 6 - 11 / 360) % 1 * S), 0, int((j / 6 - 11 / 360) % 1 * S + 22 / 360 * S), S // 2), fill=inserto)
    d.rectangle((0, 0, int(11 / 360 * S), S // 2), fill=inserto); d.rectangle((S - int(11 / 360 * S), 0, S, S // 2), fill=inserto)
    r = R * .80; d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=base)
    for j in range(36):
        a = math.radians(j * 10 + 5); rr = R * .735; d.ellipse((cx + math.cos(a) * rr - 5, cy + math.sin(a) * rr - 5, cx + math.cos(a) * rr + 5, cy + math.sin(a) * rr + 5), fill=inserto)
    r = R * .64; d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(244, 240, 228), outline=tinta, width=5)
    r = R * .56; d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=tinta, width=2)
    txt = '$' + {'2': '2.50'}.get(den, den); f = font(SERIF, {1: 150, 2: 150, 3: 118, 4: 96, 5: 84}[len(txt) - 1])
    d.text((cx, cy - 4), txt, font=f, fill=tinta, anchor='mm')
    # el canto: sombra fina arriba y abajo para que se lea cada ficha en la pila
    for y, k in ((0, .55), (1, .8), (S // 2 - 2, .8), (S // 2 - 1, .55)):
        for x in range(S): p = im.getpixel((x, y)); im.putpixel((x, y), tuple(int(c * k) for c in p))
    im.save(os.path.join(OUT, f'ficha_{den}.png'))
    im.crop((0, 0, S, S // 2)).resize((S, 32), Image.LANCZOS).save(os.path.join(OUT, f'ficha_{den}_canto.png'))

# ------------------------------------------------------------------ ALFOMBRA (mosaico de 2.4 m)
def alfombra():
    S = 2048; im = Image.new('RGB', (S, S), (86, 16, 30)); d = ImageDraw.Draw(im)
    def medallon(cx, cy, R):
        for r, c in ((1, (30, 34, 78)), (.9, (196, 120, 30)), (.8, (110, 20, 34)), (.62, (214, 150, 44)), (.5, (86, 16, 30)), (.36, (30, 34, 78)), (.24, (206, 132, 36)), (.1, (110, 20, 34))):
            d.ellipse((cx - R * r, cy - R * r, cx + R * r, cy + R * r), fill=c)
        for j in range(24):
            a = j * math.pi / 12; rr = R * .71; q = R * .035; d.ellipse((cx + math.cos(a) * rr - q, cy + math.sin(a) * rr - q, cx + math.cos(a) * rr + q, cy + math.sin(a) * rr + q), fill=(240, 196, 90))
        for j in range(12):
            a = j * math.pi / 6 + .26; rr = R * .43; q = R * .03; d.ellipse((cx + math.cos(a) * rr - q, cy + math.sin(a) * rr - q, cx + math.cos(a) * rr + q, cy + math.sin(a) * rr + q), fill=(240, 196, 90))
    for ox in (-S, 0, S):
        for oy in (-S, 0, S):
            for cx, cy, R in ((S / 2, S / 2, S * .34), (0, 0, S * .22), (S / 2, 0, S * .1), (0, S / 2, S * .1)):
                medallon(cx + ox, cy + oy, R)
            for j in range(40):
                a = j * math.pi / 20; rr = S * .42; q = S * .014; x, y = S / 2 + ox + math.cos(a) * rr, S / 2 + oy + math.sin(a) * rr
                d.ellipse((x - q, y - q, x + q, y + q), outline=(214, 150, 44), width=5)
    im = im.filter(ImageFilter.GaussianBlur(1.2)); im.save(os.path.join(OUT, 'alfombra.jpg'), quality=92)

# ------------------------------------------------------------------ LETRERO DE LÍMITES Y PANTALLA DE TRAGAMONEDAS
def letrero():
    im = Image.new('RGB', (512, 720), (96, 14, 26)); d = ImageDraw.Draw(im); oro = (232, 200, 110)
    d.rounded_rectangle((14, 14, 497, 705), radius=18, outline=oro, width=6)
    d.text((256, 110), 'BLACKJACK', font=font(SERIF, 62), fill=oro, anchor='mm'); d.line((70, 160, 442, 160), fill=oro, width=4)
    d.text((256, 250), 'MINIMUM', font=font(SANSB, 40), fill=(244, 238, 220), anchor='mm'); d.text((256, 330), '$5', font=font(SERIF, 100), fill=(244, 238, 220), anchor='mm')
    d.text((256, 450), 'MAXIMUM', font=font(SANSB, 40), fill=(244, 238, 220), anchor='mm'); d.text((256, 530), '$500', font=font(SERIF, 100), fill=(244, 238, 220), anchor='mm')
    d.text((256, 640), 'BLACKJACK PAYS 3 TO 2', font=font(SANSB, 28), fill=oro, anchor='mm'); im.save(os.path.join(OUT, 'letrero.png'))

def pantalla():
    S = 256; im = Image.new('RGB', (S, S * 2), (8, 8, 20)); d = ImageDraw.Draw(im)
    d.rectangle((0, 0, S, 150), fill=(190, 30, 40)); d.text((S / 2, 75), '777', font=font(SERIF, 96), fill=(255, 220, 90), anchor='mm')
    for i in range(3):
        d.rectangle((14 + i * 80, 190, 82 + i * 80, 360), fill=(245, 240, 225))
        for j, c in enumerate(((200, 30, 40), (30, 90, 200), (240, 180, 30))): d.ellipse((26 + i * 80, 200 + j * 52, 70 + i * 80, 244 + j * 52), fill=c if (i + j) % 3 else (30, 150, 70))
    d.rectangle((0, 400, S, S * 2), fill=(20, 30, 90)); d.text((S / 2, 455), 'WIN', font=font(SANSB, 60), fill=(120, 230, 255), anchor='mm')
    im.save(os.path.join(OUT, 'pantalla.png'))

pano(); reverso(); alfombra(); letrero(); pantalla()
for r, p in (('Q', 'c'), ('8', 'd'), ('10', 't'), ('J', 'p'), ('6', 'c'), ('A', 'p'), ('K', 'd'), ('9', 't')): carta(r, p)
for den, (b, i, t) in FICHAS.items(): ficha(den, b, i, t)
print('texturas listas en', OUT, sorted(os.listdir(OUT)))
