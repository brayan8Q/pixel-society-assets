"""Empaca una pieza horneada para la página: malla (<nombre>_hd.bin) + textura en un solo archivo .js.

Uso: python empaca.py DIR_HORNEADO SALIDA.js [lado_px] [calidad_jpg] [nombre]
nombre: mesa (por omisión) o silla; la variable de la página es MESA_HD, SILLA_HD...
"""
import base64, io, json, os, sys
from PIL import Image

src, out = sys.argv[1], sys.argv[2]
lado = int(sys.argv[3]) if len(sys.argv) > 3 else 4096
cal = int(sys.argv[4]) if len(sys.argv) > 4 else 86
nom = sys.argv[5] if len(sys.argv) > 5 else 'mesa'
meta = json.load(open(os.path.join(src, nom + '_hd.json')))
malla = open(os.path.join(src, nom + '_hd.bin'), 'rb').read()
im = Image.open(os.path.join(src, nom + '_horneada.png')).convert('RGB')
# En la sala del juego hay más luz que en la escena de Cycles: se aclara todo menos el paño,
# que ya sale con su verde. El paño se halla inundando desde su centro la zona de verde dominante
# y sumando lo que queda encerrado dentro (letras, círculos, sombras de la bandeja).
import numpy as np
from PIL import ImageDraw, ImageFilter
a = np.asarray(im).astype(np.float32) / 255.
verde = (a[..., 1] > a[..., 0] * 1.25) & (a[..., 1] > a[..., 2] * 1.25) & (a[..., 1] > .12)
ys, xs = np.nonzero(verde); i = np.argmin((xs - np.median(xs)) ** 2 + (ys - np.median(ys)) ** 2); cx, cy = int(xs[i]), int(ys[i])     # semilla: el verde más cercano al centro
m = Image.fromarray((verde * 255).astype(np.uint8)).copy(); ImageDraw.floodfill(m, (cx, cy), 128)
pano = np.asarray(m) == 128
f = Image.fromarray((~pano * 255).astype(np.uint8)).copy(); ImageDraw.floodfill(f, (0, 0), 128)
pano |= np.asarray(f) == 255                                    # huecos encerrados dentro del paño
if nom != 'mesa': pano[:] = False                                # las demás piezas no llevan paño: se aclaran completas
k = np.asarray(Image.fromarray((pano * 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(9)).filter(ImageFilter.GaussianBlur(3))).astype(np.float32)[..., None] / 255.
GAMA = float(os.environ.get('MESA_GAMA', '.66')); a = a * k + np.power(a, GAMA) * (1 - k)
im = Image.fromarray((np.clip(a, 0, 1) * 255 + .5).astype(np.uint8)); print('paño: %.1f %% del atlas' % (pano.mean() * 100))
if im.size[0] != lado: im = im.resize((lado, lado), Image.LANCZOS)
b = io.BytesIO(); im.save(b, 'JPEG', quality=cal, optimize=True, subsampling=0)
meta['bin'] = base64.b64encode(malla).decode()
meta['tex'] = 'data:image/jpeg;base64,' + base64.b64encode(b.getvalue()).decode()
with open(out, 'w') as f:
    f.write('/* Generado por blender/mesa_hd/empaca.py: pieza horneada en Cycles. No editar a mano. */\nwindow.' + nom.upper() + '_HD=' + json.dumps(meta, separators=(',', ':')) + ';\n')
print('malla', len(malla), 'jpg', len(b.getvalue()), 'js', os.path.getsize(out))
