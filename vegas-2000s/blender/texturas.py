"""Texturas físicas a partir de fotos reales (Poly Haven, licencia CC0) y cielos reales.
Empaqueta cada material en R = variación de color, G = rugosidad, B = manchas grandes, más su mapa de relieve.
Uso: FOTOS=<carpeta de trabajo> python texturas.py   (baja de dl.polyhaven.org lo que falte)"""
import base64, io, json, os, urllib.request
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); FOTOS = os.environ.get('FOTOS', os.path.join(HERE, 'fuentes', 'polyhaven')); N = 512; rng = np.random.default_rng(7)
UA = {'User-Agent': 'Mozilla/5.0 (compatible; TextureFetcher/1.0)'}
def baja(rel, url):
    f = os.path.join(FOTOS, rel); os.makedirs(os.path.dirname(f), exist_ok=True)
    if not os.path.exists(f) or os.path.getsize(f) < 5000: open(f, 'wb').write(urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=120).read())
    return f
def foto(t, m, n): return np.asarray(Image.open(baja(f'd/{t}_{m}.jpg', f'https://dl.polyhaven.org/file/ph-assets/Textures/jpg/1k/{t}/{t}_{m}_1k.jpg')).convert('RGB').resize((n, n), Image.LANCZOS), 'f4') / 255
def noise(beta, lo=1, hi=256, sx=1, sy=1, n=N):
    fx = np.fft.fftfreq(n) * n; X, Y = np.meshgrid(fx, fx); r = np.hypot(X * sx, Y * sy); r[0, 0] = 1; a = np.where((r >= lo) & (r <= hi), r ** -beta, 0); q = np.fft.ifft2(np.fft.fft2(rng.standard_normal((n, n))) * a).real; q -= q.min(); return q / q.max()
def norm(h, k):
    dx = (np.roll(h, -1, 1) - np.roll(h, 1, 1)) * k; dy = (np.roll(h, -1, 0) - np.roll(h, 1, 0)) * k; n = np.stack([-dx, dy, np.ones_like(h)], -1); n /= np.linalg.norm(n, axis=-1, keepdims=True); return n * .5 + .5
def enc(a, q=78, sub=0):
    im = Image.fromarray((np.clip(a, 0, 1) * 255).astype('u1')); b = io.BytesIO(); im.save(b, 'JPEG', quality=q, subsampling=sub); return 'data:image/jpeg;base64,' + base64.b64encode(b.getvalue()).decode()
lin = lambda c: np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)
srgb = lambda c: np.where(c <= .0031308, c * 12.92, 1.055 * np.clip(c, 0, None) ** (1 / 2.4) - .055)
out = {}
def paquete(nombre, t, n=512, gan=1., lo=1.9, rel=1.):
    """foto -> paquete: la luminancia relativa modula el color del vértice, así cada casino conserva su tono"""
    d = lin(foto(t, 'diff', n)); L = d @ np.array([.2126, .7152, .0722], 'f4'); r = .5 + (L / L.mean() - 1) / 1.1 * gan
    ro = foto(t, 'rough', n)[..., 0]; g = .6 + (ro - ro.mean()); b = np.asarray(Image.fromarray((noise(lo, 1, 14) * 255).astype('u1')).resize((n, n), Image.BICUBIC), 'f4') / 255
    out[nombre] = enc(np.stack([r, g, b], -1)); nr = foto(t, 'nor_gl', n)
    if rel != 1: v = nr * 2 - 1; v[..., :2] *= rel; v /= np.linalg.norm(v, axis=-1, keepdims=True); nr = v * .5 + .5
    out[nombre + '_n'] = enc(nr, 88)
paquete('asfalto', 'asphalt_02', 1024, 1.1, 1.9)
paquete('concreto', 'concrete_pavement', 1024, 1., 1.7)
paquete('estuco', 'plastered_wall', 1024, 1.6, 1.7, 1.3)
paquete('marmol', 'marble_01', 512, 1., 1.8)
paquete('piedra', 'white_sandstone_blocks_02', 512, 1., 1.7, 1.2)
paquete('ladrillo', 'red_brick_03', 512, 1., 1.7, 1.2)
paquete('teja', 'clay_roof_tiles_02', 512, 1., 1.7, 1.3)
paquete('madera', 'wood_floor_deck', 512, 1., 1.7)
paquete('pasto', 'leafy_grass', 512, 1.15, 1.6, 1.4)
fib = noise(.2, 70, 256, 1, .4) * .6 + noise(.2, 70, 256, .4, 1) * .6; out['alfombra_n'] = enc(norm(fib, 1.4))

# ---- cielos reales: mitad de arriba del HDRI comprimida (x/(1+x)); el shader la deshace ----
def hdr(path):
    d = open(path, 'rb').read(); i = d.index(b'\n\n') + 2; j = d.index(b'\n', i); p = d[i:j].split(); H, W = int(p[1]), int(p[3]); i = j + 1; a = np.frombuffer(d, 'u1'); o = np.zeros((H, W, 4), 'u1')
    for y in range(H):
        i += 4
        for c in range(4):
            x = 0; row = o[y, :, c]
            while x < W:
                n = int(a[i]); i += 1
                if n > 128: n -= 128; row[x:x + n] = a[i]; i += 1
                else: row[x:x + n] = a[i:i + n]; i += n
                x += n
    e = o[..., 3].astype('i4'); return o[..., :3].astype('f4') * np.ldexp(1., e - 136)[..., None] * (e > 0)[..., None]
cielos = {}
def cielo(nombre, t, mediana):
    a = hdr(baja(f'h/{t}_2k.hdr', f'https://dl.polyhaven.org/file/ph-assets/HDRIs/hdr/2k/{t}_2k.hdr')); H, W, _ = a.shape; L = a.mean(-1); iy, ix = np.unravel_index(L.argmax(), L.shape)
    up = a[:H // 2]; m = float(np.median(up.mean(-1))); x = a / (2 * m); hor = x[H // 2 - 14:H // 2 - 2].mean((0, 1)); f = np.linspace(1, .55, H - H // 2)[:, None, None]; x[H // 2:] = hor[None, None, :] * f
    s = x / (1 + x); k = mediana * 2; zen = x[:H // 6].mean((0, 1)) * k; hx = lambda c: '0x' + ''.join('%02x' % int(round(float(q) * 255)) for q in np.clip(srgb(c), 0, 1))
    cielos[nombre] = {'img': enc(srgb(s), 90, 1), 'u': round((ix + .5) / W, 4), 'el': round(90 - (iy + .5) / H * 180, 1), 'k': k}
    print(nombre, 'sol u', cielos[nombre]['u'], 'elev', cielos[nombre]['el'], 'horizonte', hx(hor * k), 'cenit', hx(zen), len(cielos[nombre]['img']) // 1024, 'KB')
cielo('dia', 'kloofendal_43d_clear_puresky', .42)
cielo('atardecer', 'qwantani_sunset_puresky', .17)
js = '/* Generado por blender/texturas.py con fotos CC0 de Poly Haven */\nwindow.TEXTURAS=' + json.dumps(out) + ';\nwindow.CIELOS=' + json.dumps(cielos) + ';\n'; open(os.path.join(HERE, '..', 'js', 'texturas.js'), 'w').write(js); print({k: len(v) // 1024 for k, v in out.items()}, len(js) // 1024, 'KB')
