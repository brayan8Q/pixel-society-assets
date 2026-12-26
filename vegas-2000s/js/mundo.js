'use strict';
/* El terreno real: eje curvo de la avenida, choques y los edificios medidos (js/ciudad.js). */
{
const LV = window.LV, S = LV.mats.solid, C = window.CIUDAD, PI = Math.PI;
/* --- eje: s = metros desde el letrero de bienvenida hacia el norte --- */
const A = C.axis, st = (A[A.length - 1][0] - A[0][0]) / (A.length - 1), s0 = A[0][0];
const tan = i => { const a = A[Math.max(0, i - 1)], b = A[Math.min(A.length - 1, i + 1)], x = b[1] - a[1], z = b[2] - a[2], q = Math.hypot(x, z); return [x / q, z / q]; }, TT = A.map((_, i) => tan(i));
let idx = 0;
LV.P = s => {
  let i = Math.min(A.length - 2, Math.max(0, Math.floor((s - s0) / st))); while (i > 0 && A[i][0] > s) i--; while (i < A.length - 2 && A[i + 1][0] < s) i++;
  const a = A[i], b = A[i + 1], t = (s - a[0]) / (b[0] - a[0]); let tx = LV.lerp(TT[i][0], TT[i + 1][0], LV.clamp(t, 0, 1)), tz = LV.lerp(TT[i][1], TT[i + 1][1], LV.clamp(t, 0, 1)); const q = Math.hypot(tx, tz); tx /= q; tz /= q;
  return { x: a[1] + (b[1] - a[1]) * t, z: a[2] + (b[2] - a[2]) * t, tx, tz, nx: -tz, nz: tx };
};
LV.at = (s, l) => { const p = LV.P(s); return { x: p.x + p.nx * l, z: p.z + p.nz * l }; };
LV.xy = (s, l) => { const p = LV.at(s, l); return [p.x, p.z]; };
LV.face = (s, side) => { const p = LV.P(s); return Math.atan2(-p.nx * side, -p.nz * side); }; // giro para mirar a la calle
LV.grow = (p, d) => { const n = p.length; return p.map((q, i) => { const a = p[(i + n - 1) % n], b = p[(i + 1) % n], N = (u, v) => { const x = v[0] - u[0], z = v[1] - u[1], L = Math.hypot(x, z) || 1; return [-z / L, x / L]; }, m = N(a, q), o = N(q, b), x = m[0] + o[0], z = m[1] + o[1], L = Math.max(.5, (x * x + z * z) / 2); return [q[0] + x / L * d, q[1] + z / L * d]; }); };
LV.SL = (x, z) => { let best = 1e18, k = 0; for (let i = 0; i < A.length; i += 4) { const d = (A[i][1] - x) ** 2 + (A[i][2] - z) ** 2; if (d < best) { best = d; k = i; } } for (let i = Math.max(0, k - 4); i <= Math.min(A.length - 1, k + 4); i++) { const d = (A[i][1] - x) ** 2 + (A[i][2] - z) ** 2; if (d < best) { best = d; k = i; } }
  let s = A[k][0]; for (let q = 0; q < 3; q++) { const p = LV.P(s); s += (x - p.x) * p.tx + (z - p.z) * p.tz; } const p = LV.P(s); return { s, l: (x - p.x) * p.nx + (z - p.z) * p.nz }; };
/* cinta que sigue la avenida entre dos distancias laterales */
LV.ribbon = (k, mat, a, b, l0, l1, y, c, o = {}) => { const step = o.step || 20, n = Math.max(1, Math.ceil((b - a) / step)), P = [], N = [], U = [], I = []; for (let i = 0; i <= n; i++) { const s = a + (b - a) * i / n, p = LV.P(s); for (const l of [l0, l1]) { P.push(p.x + p.nx * l, 0, p.z + p.nz * l); N.push(0, 1, 0); U.push(l, s); } } for (let i = 0; i < n; i++) { const q = i * 2; I.push(q, q + 1, q + 2, q + 1, q + 3, q + 2); }
  const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(P, 3)); g.setAttribute('normal', new THREE.Float32BufferAttribute(N, 3)); g.setAttribute('uv', new THREE.Float32BufferAttribute(U, 2)); g.setIndex(I); k.add(mat, g, 0, y, 0, c, o); };
/* --- choques: malla de celdas con segmentos --- */
LV.Phys = class {
  constructor(c = 14) { this.c = c; this.g = new Map(); this.floors = []; this.x0 = this.z0 = 1e9; this.x1 = this.z1 = -1e9; this.n = 0; }
  add(segs, floors = []) { const c = this.c; for (const q of segs) { this.n++; const x0 = Math.min(q[0], q[2]), x1 = Math.max(q[0], q[2]), z0 = Math.min(q[1], q[3]), z1 = Math.max(q[1], q[3]); this.x0 = Math.min(this.x0, x0); this.x1 = Math.max(this.x1, x1); this.z0 = Math.min(this.z0, z0); this.z1 = Math.max(this.z1, z1); const n = Math.max(1, Math.ceil(Math.hypot(q[2] - q[0], q[3] - q[1]) / (c * .5))), seen = new Set(); for (let i = 0; i <= n; i++) { const x = q[0] + (q[2] - q[0]) * i / n, z = q[1] + (q[3] - q[1]) * i / n; for (const [a, b] of [[0, 0], [1, 0], [-1, 0], [0, 1], [0, -1]]) { const h = (Math.floor(x / c) + a) * 73856 + Math.floor(z / c) + b; if (!seen.has(h)) { seen.add(h); let l = this.g.get(h); if (!l) this.g.set(h, l = []); l.push(q); } } } } this.floors.push(...floors); return this; }
  near(x, z, m = 3) { return x > this.x0 - m && x < this.x1 + m && z > this.z0 - m && z < this.z1 + m; }
  push(p, r, y) { // saca al círculo de los muros
    const l = this.g.get(Math.floor(p.x / this.c) * 73856 + Math.floor(p.z / this.c)); if (!l) return; for (const q of l) { if (y + 1.7 < q[4] || y > q[5] - .05) continue; const dx = q[2] - q[0], dz = q[3] - q[1], L = dx * dx + dz * dz || 1e-6, t = LV.clamp(((p.x - q[0]) * dx + (p.z - q[1]) * dz) / L, 0, 1), ex = p.x - q[0] - dx * t, ez = p.z - q[1] - dz * t, d = Math.hypot(ex, ez); if (d < r && d > 1e-6) { p.x += ex / d * (r - d); p.z += ez / d * (r - d); } } }
  height(x, z, y) { let h = -1e9; for (const f of this.floors) { const dx = x - f.x, dz = z - f.z, u = dx * f.ux + dz * f.uz, v = dx * f.vx + dz * f.vz; if (Math.abs(u) > f.hw || Math.abs(v) > f.hd) continue; const t = f.axis === 'x' ? u / f.hw : v / f.hd, H = LV.lerp(f.h0, f.h1, (t + 1) / 2); if (H <= y + .75 && H > h) h = H; } return h; }
};
/* --- edificios medidos --- */
const blds = LV.BLD = C.b.map(b => { const p = []; for (let i = 4; i < b.length; i += 2) p.push([b[i] / 10, b[i + 1] / 10]); let ar = 0, cx = 0, cz = 0; p.forEach((q, i) => { const r = p[(i + 1) % p.length]; ar += q[0] * r[1] - r[0] * q[1]; cx += q[0]; cz += q[1]; }); if (ar > 0) p.reverse(); cx /= p.length; cz /= p.length; const q = LV.SL(cx, cz); return { lot: C.lots[b[0]], y0: b[1], b: b[2] / 10, h: b[3] / 10, p, cx, cz, a: Math.abs(ar) / 2, s: q.s, l: q.l }; });
LV.byLot = {}; blds.forEach(b => (LV.byLot[b.lot] = LV.byLot[b.lot] || []).push(b));
const n3 = new THREE.Vector3();
/* levanta un volumen: muros con uv en metros y azotea */
LV.raise = (k, b, o) => {
  const mat = o.mat, T = mat.userData.tile || 1, h = o.h ?? b.h, y0 = b.b < 3 ? -.4 : b.b - .5, P = [], N = [], U = [], I = [], col = [], lit = [], c = LV.lin(o.c ?? 0xffffff), l0 = Array.isArray(o.lit) ? o.lit[0] : o.lit || 0, l1 = Array.isArray(o.lit) ? o.lit[1] : l0; let u = 0;
  if (h - y0 < .5) return; const v = (x, y, z, nx, ny, nz, uu, vv, cc, ll) => { P.push(x, y, z); N.push(nx, ny, nz); U.push(uu, vv); col.push(...cc); lit.push(ll); };
  b.p.forEach((q, i) => { const r = b.p[(i + 1) % b.p.length], dx = r[0] - q[0], dz = r[1] - q[1], L = Math.hypot(dx, dz); if (L < .05) return; const nx = dz / L * -1, nz = dx / L, j = P.length / 3, w = Math.max(1, Math.round(L / T * 8)) / 8, u0 = Math.round(u * 8) / 8; for (const [x, z, uu] of [[q[0], q[1], u0], [r[0], r[1], u0 + w]]) { v(x, y0, z, nx, 0, nz, uu, y0 / T, c, l0); v(x, h, z, nx, 0, nz, uu, h / T, c, l1); } I.push(j, j + 2, j + 1, j + 1, j + 2, j + 3); u += w; });
  const g = new THREE.BufferGeometry(); const put = (m, P, N, U, col, lit, I) => { let q = k.parts.get(m); if (!q) k.parts.set(m, q = { p: [], n: [], u: [], c: [], l: [], i: [] }); const off = q.p.length / 3; for (const [d, s] of [[q.p, P], [q.n, N], [q.u, U], [q.c, col], [q.l, lit]]) for (let i = 0; i < s.length; i++) d.push(s[i]); for (let i = 0; i < I.length; i++) q.i.push(off + I[i]); };
  // normales hacia afuera
  put(mat, P, N, U, col, lit, I); const sh = b.p.map(q => new THREE.Vector2(q[0], q[1])), tri = THREE.ShapeUtils.triangulateShape(sh, []), rc = LV.lin(o.roof ?? 0x6a645e), RP = [], RN = [], RU = [], RC = [], RL = [], RI = []; b.p.forEach(q => { RP.push(q[0], h, q[1]); RN.push(0, 1, 0); RU.push(q[0], q[1]); RC.push(...rc); RL.push(o.rl ?? .03); }); tri.forEach(t => RI.push(t[0], t[2], t[1])); put(S, RP, RN, RU, RC, RL, RI);
  // pretil
  if (o.cap) { const cc = LV.lin(o.cap), t = o.ct || 1.2, CP = [], CN = [], CU = [], CC = [], CL = [], CI = []; b.p.forEach((q, i) => { const r = b.p[(i + 1) % b.p.length], dx = r[0] - q[0], dz = r[1] - q[1], L = Math.hypot(dx, dz); if (L < .05) return; const nx = -dz / L, nz = dx / L, j = CP.length / 3, e = .35, ex = dx / L * e, ez = dz / L * e; for (const [x, z] of [[q[0] - ex + nx * e, q[1] - ez + nz * e], [r[0] + ex + nx * e, r[1] + ez + nz * e]]) for (const y of [h - t * .5, h + t * .5]) { CP.push(x, y, z); CN.push(nx, 0, nz); CU.push(0, 0); CC.push(...cc); CL.push(o.cl ?? .9); } CI.push(j, j + 2, j + 1, j + 1, j + 2, j + 3); }); put(S, CP, CN, CU, CC, CL, CI); }
  if (o.col !== false && b.b < 3) b.p.forEach((q, i) => { const r = b.p[(i + 1) % b.p.length]; k.segs.push([q[0], q[1], r[0], r[1], -5, h]); });
};
/* arista de un lote que mejor mira a la calle: para colgar letreros y puertas */
LV.edges = (id, y, hmin, hmax = 1e9) => { const E = []; for (const b of LV.byLot[id] || []) { if (b.h < hmin || b.h > hmax || b.y0 > y) continue; b.p.forEach((q, i) => { const r = b.p[(i + 1) % b.p.length], dx = r[0] - q[0], dz = r[1] - q[1], L = Math.hypot(dx, dz); if (L < 3) return; const nx = -dz / L, nz = dx / L, x = (q[0] + r[0]) / 2, z = (q[1] + r[1]) / 2, sl = LV.SL(x, z), p = LV.P(sl.s), e = sl.l < 0 ? 1 : -1; E.push({ b, x, z, nx, nz, L, s: sl.s, l: sl.l, face: (nx * p.nx + nz * p.nz) * e, ry: Math.atan2(nx, nz) }); }); } return E; };
}
