# Lista las piezas que brillan en una sala exportada (exporta_sala.js): cuántas, dónde y qué tan grandes.
# Sirve para decidir qué cuenta como lámpara en sala_luz.py. Uso: python piezas_que_brillan.py TRABAJO/<casino>
import json, sys, numpy as np
SALA = sys.argv[1]; meta = json.load(open(SALA + '.json')); raw = open(SALA + '.bin', 'rb').read(); H = meta['H']
def f32(off, n): return np.frombuffer(raw, dtype='<f4', count=n, offset=off)
def piezas(V, I):
    """componentes conexas (por vértices compartidos o en el mismo sitio) -> lista de (centro, tamaño, área)"""
    q = np.round(V, 3); _, inv = np.unique(q, axis=0, return_inverse=True); T = inv[I].reshape(-1, 3); n = inv.max() + 1; p = np.arange(n)
    def raiz(a):
        while p[a] != a: p[a] = p[p[a]]; a = p[a]
        return a
    for a, b, c in T:
        ra, rb, rc = raiz(a), raiz(b), raiz(c); m = min(ra, rb, rc); p[ra] = p[rb] = p[rc] = m
    r = np.array([raiz(i) for i in range(n)]); tr = r[T[:, 0]]; P = V[I].reshape(-1, 3, 3); ar = .5 * np.linalg.norm(np.cross(P[:, 1] - P[:, 0], P[:, 2] - P[:, 0]), axis=1)
    out = []
    for u in np.unique(tr):
        s = tr == u; pp = P[s].reshape(-1, 3); out.append((pp.mean(0), pp.max(0) - pp.min(0), ar[s].sum(), pp[:, 1].min()))
    return out
tot = {}
for i, o in enumerate(meta['objs']):
    if o['t'] != 1: continue
    g = meta['geos'][o['g']]; n = g['n']; P = np.c_[f32(g['pos'], n * 3).reshape(n, 3), np.ones(n)]
    I = np.frombuffer(raw, dtype='<u4', count=g['ni'], offset=g['idx']).astype(np.int64) if 'idx' in g else np.arange(n, dtype=np.int64); I = I[:len(I) // 3 * 3]
    Wm = np.array(o['w']).reshape(4, 4).T; k = o.get('ni', 1) if 'inst' in o else 1
    print('obj', i, o['nm'], 'verts', n, 'inst', k, 'color', o['c'])
    if k > 1: continue
    V = (P @ Wm.T)[:, :3]; pz = piezas(V, I); print('  piezas:', len(pz))
    for c, e, a, y0 in pz:
        cl = ('techo' if c[1] > H - .15 else 'alta' if c[1] > 3 else 'baja') + (' compacta' if max(e) <= .8 else ' larga' if max(e) > 3 else ' media')
        key = (cl, round(float(c[1]), 1), tuple(np.round(np.sort(e)[::-1], 1)), round(float(a), 2)); tot[key] = tot.get(key, 0) + 1
print('H', H, 'techo', meta['th'].get('ceil'))
for k in sorted(tot, key=lambda k: (k[0], -tot[k]))[:70]: print(tot[k], k)
