"""Empaca lo horneado en Cycles para la página.

Pieza:  python empaca.py DIR_HORNEADO SALIDA.js [lado_px] [calidad_jpg] [nombre]
        malla (<nombre>_hd.bin/.json) + textura (<nombre>_horneada.png) -> window.<NOMBRE>_HD   (mesa, silla, dealer...)
Foto de 360° desde el asiento:
        python empaca.py --pano FOTO.png SALIDA.js [ancho_px] [calidad_jpg]   -> window.PANO_MESA
Luz del piso de una sala (sale de sala_luz.py):
        python empaca.py --luz DIR/<id>_luz.png SALIDA.js [calidad_jpg] [DIR/<id>_vol.npy]   -> window.LUZ_SALA[<id>] (con las sondas si existe el .npy)

Calibración de color: el juego revela cada cuadro (exposición, curva ACES, saturación, gamma 2.2; ver `fin` en js/main.js).
Una imagen de Cycles ya viene revelada, así que aquí se le aplica el revelado AL REVÉS: al pasar por el juego
se ve con los mismos colores que el render. El material del juego la multiplica por CAL_K / exposición de la sala.
"""
import base64, io, json, os, sys
import numpy as np
from PIL import Image
Image.MAX_IMAGE_PIXELS = None

CAL_K = 1.6          # luz máxima que cabe en la textura (lo más claro sale ~0.94 en pantalla); el juego usa color = CAL_K / .86
A = np.array([[.59719, .35458, .04823], [.07600, .90834, .01566], [.02840, .13383, .83777]])
B = np.array([[1.60475, -.53108, -.07367], [-.10208, 1.10813, -.00605], [-.00327, -.07276, 1.07602]])
LUMA = np.array([.2126, .7152, .0722])

def revela(hdr):
    """lo que hace el juego: de luz lineal a pantalla (sin viñeta, resplandor ni grano)"""
    x = (hdr * 1.9 + .0016) @ A.T; c = np.clip(((x * (x + .0245786) - .000090537) / (x * (.983729 * x + .4329510) + .238081)) @ B.T, 0, 1)
    l = (c @ LUMA)[..., None]; return np.maximum(l + (c - l) * 1.06, 0) ** (1 / 2.2)

def al_reves(d):
    """de pantalla (0..1, como sale de Cycles) a la textura sRGB que el juego revelará igual"""
    t = np.clip(d, 0, 1) ** 2.2; l = (t @ LUMA)[..., None]; t = l + (t - l) / 1.06
    f = np.clip(t @ np.linalg.inv(B).T, 1e-5, .985); qa, qb, qc = f * .983729 - 1, f * .4329510 - .0245786, f * .238081 + .000090537
    x = (-qb - np.sqrt(np.maximum(qb * qb - 4 * qa * qc, 0))) / (2 * qa); hdr = np.clip(((x @ np.linalg.inv(A).T) - .0016) / 1.9 / CAL_K, 0, 1)
    return np.where(hdr <= .0031308, hdr * 12.92, 1.055 * hdr ** (1 / 2.4) - .055)

def jpg(a, tam, cal):
    im = Image.fromarray((np.clip(a, 0, 1) * 255 + .5).astype(np.uint8))
    if im.size != tam: im = im.resize(tam, Image.LANCZOS)
    b = io.BytesIO(); im.save(b, 'JPEG', quality=cal, optimize=True, subsampling=0); return b.getvalue()

def lee(f):
    return np.asarray(Image.open(f).convert('RGB')).astype(np.float64) / 255.

if __name__ == '__main__':
    if sys.argv[1] == '--pano':
        src, out = sys.argv[2], sys.argv[3]; w = int(sys.argv[4]) if len(sys.argv) > 4 else 6144; cal = int(sys.argv[5]) if len(sys.argv) > 5 else 88
        im = Image.open(src).convert('RGB')
        if im.size[0] != w: im = im.resize((w, w // 2), Image.LANCZOS)          # primero se reduce (promedia el ruido) y luego se calibra
        b = jpg(al_reves(np.asarray(im).astype(np.float64) / 255.), (w, w // 2), cal)
        with open(out, 'w') as f: f.write("/* Generado por blender/mesa_hd/empaca.py: foto de 360° de la sala desde el asiento, render de Cycles. */\nwindow.PANO_MESA='data:image/jpeg;base64," + base64.b64encode(b).decode() + "';window.PANO_K=" + str(CAL_K) + ";\n")
        print('pano', w, 'jpg', len(b), 'js', os.path.getsize(out)); sys.exit()
    if sys.argv[1] == '--luz':
        from PIL import ImageFilter
        src, out = sys.argv[2], sys.argv[3]; cal = int(sys.argv[4]) if len(sys.argv) > 4 else 90; ident = os.path.basename(src).replace('_luz.png', ''); meta = json.load(open(src.replace('.png', '.json')))
        im = Image.open(src).convert('RGB').filter(ImageFilter.MedianFilter(3)).filter(ImageFilter.GaussianBlur(.7))      # quita el grano que deja el trazado de rayos; la luz del piso es suave
        q = io.BytesIO(); im.save(q, 'JPEG', quality=cal, optimize=True, subsampling=0); b = q.getvalue(); os.makedirs(os.path.dirname(os.path.abspath(out)), exist_ok=True)
        # luz de toda la sala (sondas de 6 caras): mosaico, columnas = alturas, filas = caras; guarda raíz(luz / VMAX)
        fv = sys.argv[5] if len(sys.argv) > 5 else src.replace('_luz.png', '_vol.npy'); vol = ''
        if os.path.exists(fv):
            VMAX = 2.; v = np.load(fv).astype(np.float32); mv = json.load(open(fv.replace('.npy', '.json'))); c, ny, nz, nx, _ = v.shape
            PAD = 2      # cada cuadro del mosaico lleva 2 píxeles de orilla repetida: así la compresión no mezcla un cuadro con el de junto
            cod = np.pad(np.sqrt(np.clip(v / VMAX, 0, 1)), ((0, 0), (0, 0), (PAD, PAD), (PAD, PAD), (0, 0)), mode='edge'); at = (cod * 255 + .5).astype(np.uint8).transpose(0, 2, 1, 3, 4).reshape(c * (nz + 2 * PAD), ny * (nx + 2 * PAD), 3)
            bb = io.BytesIO(); Image.fromarray(at).save(bb, 'WEBP', quality=int(os.environ.get('VOL_Q', '92')), method=6); de = np.asarray(Image.open(io.BytesIO(bb.getvalue())).convert('RGB')).astype(int) - at
            vol = ",vol:{nx:%d,nz:%d,ny:%d,pad:%d,y0:%g,y1:%g,max:%g,img:'data:image/webp;base64,%s'}" % (nx, nz, ny, PAD, mv['y0'], mv['y1'], VMAX, base64.b64encode(bb.getvalue()).decode()); print('volumen', ident, at.shape, 'webp', len(bb.getvalue()), 'error medio %.2f máx %d de 255' % (np.abs(de).mean(), np.abs(de).max()))
        with open(out, 'w') as f: f.write("/* Generado por blender/mesa_hd/empaca.py: luz de la sala horneada en Cycles (sala_luz.py): tex = piso, vol = sondas de toda la sala. Guardan raíz(luz / max). */\n(window.LUZ_SALA=window.LUZ_SALA||{})['" + ident + "']={max:" + str(meta['max']) + ",tex:'data:image/jpeg;base64," + base64.b64encode(b).decode() + "'" + vol + "};\n")
        print('luz', ident, im.size, 'jpg', len(b)); sys.exit()
    src, out = sys.argv[1], sys.argv[2]
    lado = int(sys.argv[3]) if len(sys.argv) > 3 else 4096; cal = int(sys.argv[4]) if len(sys.argv) > 4 else 90; nom = sys.argv[5] if len(sys.argv) > 5 else 'mesa'
    meta = json.load(open(os.path.join(src, nom + '_hd.json'))); malla = open(os.path.join(src, nom + '_hd.bin'), 'rb').read()
    im = Image.open(os.path.join(src, nom + '_horneada.png')).convert('RGB')
    if im.size[0] != lado: im = im.resize((lado, lado), Image.LANCZOS)
    b = jpg(al_reves(np.asarray(im).astype(np.float64) / 255.), (lado, lado), cal)
    meta['bin'] = base64.b64encode(malla).decode(); meta['tex'] = 'data:image/jpeg;base64,' + base64.b64encode(b).decode(); meta['k'] = CAL_K
    with open(out, 'w') as f:
        f.write('/* Generado por blender/mesa_hd/empaca.py: pieza horneada en Cycles. No editar a mano. */\nwindow.' + nom.upper() + '_HD=' + json.dumps(meta, separators=(',', ':')) + ';\n')
    print('malla', len(malla), 'jpg', len(b), 'js', os.path.getsize(out))
