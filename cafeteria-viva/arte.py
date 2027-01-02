"""Prepara las dos pinturas: las baja a 480 de ancho y marca que pixeles son cielo, jardineras y barra.
uso: python3 -I arte.py noche-original.png dia-original.png carpeta-salida"""
import sys
from collections import deque
import numpy as np
from PIL import Image, ImageDraw

W, H = 480, 853
CORRE = 187          # la pintura va pegada abajo de un lienzo de 1040
out = sys.argv[3]


def baja(ruta, nombre):
    a = Image.open(ruta).convert('RGB').resize((W, H), Image.BOX)
    a.save(f'{out}/{nombre}.png')
    return np.asarray(a).astype(int)


n, d = baja(sys.argv[1], 'noche'), baja(sys.argv[2], 'dia')
mapa = np.zeros((H, W), np.uint8)


def inunda(semillas, pasa):
    visto = np.zeros((H, W), bool)
    q = deque(s for s in semillas if pasa[s])
    for s in q:
        visto[s] = True
    while q:
        y, x = q.popleft()
        for a, b in ((y + 1, x), (y - 1, x), (y, x + 1), (y, x - 1)):
            if 0 <= a < H and 0 <= b < W and pasa[a, b] and not visto[a, b]:
                visto[a, b] = True
                q.append((a, b))
    return visto


# cielo: lo que se conecta con la orilla de arriba y es plano en las dos pinturas
ref_n, ref_d = n[40, 240], d[40, 240]
plano = (np.abs(n - ref_n).sum(2) < 26) & (np.abs(d - ref_d).sum(2) < 90)
cielo = inunda([(0, x) for x in range(W)], plano)
mapa[cielo] = 1

# piso: terracota conectada al centro; lo demas de la orilla de enfrente son las jardineras
r, g, b = n[..., 0], n[..., 1], n[..., 2]
terra = (r > 88) & (r > g * 1.32) & (g > b * 1.02) & (r < g * 2.5) & (g < 125)
piso = inunda([(560, 240)], terra)


def poligono(pts):
    m = Image.new('L', (W, H))
    ImageDraw.Draw(m).polygon([(x, y - CORRE) for x, y in pts], fill=1)
    return np.asarray(m).astype(bool)


izq = poligono([(0, 730), (30, 730), (110, 790), (170, 806), (205, 834), (240, 842), (240, 935), (205, 932), (204, 920), (145, 891), (120, 893), (117, 880), (60, 849), (38, 850), (38, 836), (0, 817)])
der = poligono([(240, 842), (262, 838), (290, 816), (322, 812), (338, 830), (338, 890), (322, 897), (276, 922), (276, 933), (240, 935)])
der2 = poligono([(396, 788), (394, 772), (402, 758), (424, 756), (440, 750), (480, 724), (480, 817), (448, 835), (448, 850), (412, 850), (396, 842)])
for k, m in ((2, izq), (3, der), (4, der2)):
    mapa[m & ~piso] = k
barra = poligono([(213, 566), (222, 564), (222, 548), (232, 540), (240, 543), (252, 548), (252, 555), (264, 553), (276, 557), (277, 568), (284, 566), (294, 570), (295, 578), (304, 579), (309, 578),
                  (372, 608), (377, 610), (378, 620), (381, 620), (383, 615), (405, 624), (406, 634), (414, 636), (424, 640), (434, 644), (452, 644), (463, 640), (474, 633), (480, 631),
                  (480, 702), (462, 709), (440, 711), (400, 701), (356, 680), (348, 684), (280, 652), (280, 643), (216, 612)])
mapa[barra] = 5
Image.fromarray(mapa).save(f'{out}/mapa.png')
if len(sys.argv) > 4:
    v = n.copy()
    for k, c in ((1, (255, 0, 255)), (2, (255, 0, 0)), (3, (0, 255, 0)), (4, (0, 120, 255)), (5, (255, 255, 0))):
        v[mapa == k] = (v[mapa == k] + np.array(c)) // 2
    Image.fromarray(v[150:].astype(np.uint8)).resize((1440, 2109), 0).save(sys.argv[4])
