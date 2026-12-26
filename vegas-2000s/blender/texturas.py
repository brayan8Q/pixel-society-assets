"""Texturas físicas repetibles (color, rugosidad y relieve) hechas con ruido de Fourier. Uso: python texturas.py"""
import base64, io, json, os
import numpy as np
from PIL import Image, ImageFilter
HERE = os.path.dirname(os.path.abspath(__file__)); N = 512; rng = np.random.default_rng(7)
fx = np.fft.fftfreq(N) * N; FR = np.hypot(*np.meshgrid(fx, fx)); FR[0, 0] = 1
def noise(beta, lo=1, hi=256, sx=1, sy=1):
    X, Y = np.meshgrid(fx, fx); r = np.hypot(X * sx, Y * sy); r[0, 0] = 1; a = np.where((r >= lo) & (r <= hi), r ** -beta, 0); q = np.fft.ifft2(np.fft.fft2(rng.standard_normal((N, N))) * a).real; q -= q.min(); return q / q.max()
def norm(h, k): 
    dx = (np.roll(h, -1, 1) - np.roll(h, 1, 1)) * k; dy = (np.roll(h, -1, 0) - np.roll(h, 1, 0)) * k; n = np.stack([-dx, dy, np.ones_like(h)], -1); n /= np.linalg.norm(n, axis=-1, keepdims=True); return n * .5 + .5
def ridged(b, lo, hi, p): q = noise(b, lo, hi); q = 1 - np.abs(q - np.median(q)) * 2; return np.clip(q, 0, 1) ** p
def enc(a, q=86):
    im = Image.fromarray((np.clip(a, 0, 1) * 255).astype('u1')); b = io.BytesIO(); im.save(b, 'JPEG', quality=q, subsampling=0); return 'data:image/jpeg;base64,' + base64.b64encode(b.getvalue()).decode()
out = {}
# paquete: R = variación de color, G = rugosidad, B = charcos / vetas
grit = noise(.1, 60, 256); mid = noise(1.1, 4, 80); big = noise(1.9, 1, 12); crack = ridged(1.5, 2, 60, 90)
h = grit * .8 + mid * .35 - crack * .9; out['asfalto'] = enc(np.stack([.42 + (grit - .5) * .75 + (mid - .5) * .35 - crack * .3, .55 + (grit - .5) * .4 + (big - .5) * .3, big], -1)); out['asfalto_n'] = enc(norm(h, 1.6))
sand = noise(.35, 40, 256); stain = noise(1.7, 2, 40, 1, .35); pit = np.clip((noise(.4, 30, 120) - .74) * 9, 0, 1); h = sand * .4 + mid * .3 - pit * .5
out['concreto'] = enc(np.stack([.5 + (sand - .5) * .28 + (stain - .5) * .5 - pit * .2, .62 + (sand - .5) * .3 + (stain - .5) * .25, stain], -1)); out['concreto_n'] = enc(norm(h, 1.3))
warp = noise(1.8, 1, 10); vein = ridged(1.7, 1.5, 30, 26) * .8 + ridged(1.6, 3, 60, 60) * .5; out['marmol'] = enc(np.stack([.78 + (warp - .5) * .3 - vein * .55, .1 + vein * .1 + (mid - .5) * .06, vein], -1))
fib = noise(.2, 70, 256, 1, .4) * .6 + noise(.2, 70, 256, .4, 1) * .6; out['alfombra_n'] = enc(norm(fib, 1.4))
js = '/* Generado por blender/texturas.py */\nwindow.TEXTURAS=' + json.dumps(out) + ';\n'; open(os.path.join(HERE, '..', 'js', 'texturas.js'), 'w').write(js); print({k: len(v) // 1024 for k, v in out.items()}, len(js) // 1024, 'KB')
