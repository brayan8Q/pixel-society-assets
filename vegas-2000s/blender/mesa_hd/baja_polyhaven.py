"""Baja de Poly Haven (CC0, polyhaven.com) las texturas de madera, cuero y terciopelo que usa mesa_hd.py.
Uso: python baja_polyhaven.py CARPETA lacquered_cherry_wood american_walnut_veneer brown_leather velour_velvet
"""
import json, sys, urllib.request, os
UA = {'User-Agent': 'blender-scene-builder/1.0'}
def get(u):
    return urllib.request.urlopen(urllib.request.Request(u, headers=UA), timeout=40).read()
out = sys.argv[1]; os.makedirs(out, exist_ok=True)
for slug in sys.argv[2:]:
    d = json.loads(get('https://api.polyhaven.com/files/' + slug))
    for k, corto in (('Diffuse', 'col'), ('nor_gl', 'nor'), ('Rough', 'rough')):
        if k not in d: print(slug, 'sin', k, list(d.keys())[:12]); continue
        u = d[k]['2k']['jpg']['url']; p = os.path.join(out, f'{slug}_{corto}.jpg')
        if not os.path.exists(p): open(p, 'wb').write(get(u))
        print(slug, corto, os.path.getsize(p) // 1024, 'KB')
