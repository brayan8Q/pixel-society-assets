/* La dealer en movimiento. Tres piezas:
   1. Manos con dedos articulados (js/manos_hd.js) en lugar de las manos "de guante" del modelo.
   2. Cuerpo calculado en vivo: se le dice dónde va cada mano y aquí se resuelven cadera, torso, hombros, codos,
      piernas y cabeza (se inclina y da un paso solo lo necesario para alcanzar).
   3. Coreografía: tramos encadenados por mano (ir al zapato, pellizcar la carta, llevarla, soltarla; tomar fichas
      de la bandeja y dejarlas junto a la apuesta; recoger cartas al descarte). Lo que lleva en la mano viaja con ella.
   Ejes del modelo: ella mira a +Z, su izquierda es +X, arriba +Y. La mesa (grupo G de games.js) queda `adelante` metros al frente. */
(() => { 'use strict';
if (!window.THREE || !window.MANOS_HD) return;
const V = (x = 0, y = 0, z = 0) => new THREE.Vector3(x, y, z), Qn = () => new THREE.Quaternion(), PI = Math.PI;
const clamp = (v, a, b) => Math.max(a, Math.min(b, v)), lerp = (a, b, k) => a + (b - a) * k, sm = k => k * k * (3 - 2 * k), ss = (a, b, v) => sm(clamp((v - a) / (b - a), 0, 1));
const EX = V(1, 0, 0), EY = V(0, 1, 0), EZ = V(0, 0, 1), MH = window.MANOS_HD, ESC = .9;
const reloj = () => LV.reloj ? LV.reloj() : performance.now();

/* ---------- 1. la mano ---------- */
let geoM = null;
const manoGeo = () => { if (geoM) return geoM; const b = Uint8Array.from(atob(MH.bin), c => c.charCodeAt(0)).buffer, n = MH.verts; let o = n * 12;
  const P = new Float32Array(b, 0, n * 3), N8 = new Int8Array(b, o, n * 3); o += n * 3; const SI = new Uint8Array(b, o, n * 4); o += n * 4; const W8 = new Uint8Array(b, o, n * 4); o += n * 4; const U8 = new Uint8Array(b, o, n * 4); o += n * 4; o += o % 2;
  const g = new THREE.BufferGeometry(), N = new Float32Array(n * 3), W = new Float32Array(n * 4), U = new Float32Array(n * 4);
  for (let i = 0; i < n * 3; i++) N[i] = N8[i] / 127; for (let i = 0; i < n; i++) { let s = 0; for (let k = 0; k < 4; k++) s += W8[i * 4 + k]; for (let k = 0; k < 4; k++) { W[i * 4 + k] = W8[i * 4 + k] / (s || 1); U[i * 4 + k] = U8[i * 4 + k] / 255; } }
  g.setAttribute('position', new THREE.BufferAttribute(P.slice(), 3)); g.setAttribute('normal', new THREE.BufferAttribute(N, 3)); g.setAttribute('skinIndex', new THREE.BufferAttribute(Uint16Array.from(SI), 4)); g.setAttribute('skinWeight', new THREE.BufferAttribute(W, 4)); g.setAttribute('det', new THREE.BufferAttribute(U, 4));
  g.setIndex(new THREE.BufferAttribute(new Uint16Array(b.slice(o, o + MH.tris * 6)), 1)); return geoM = g; };
/* piel: luz cálida del techo, relleno, rebote verde del paño por abajo y uñas con brillo */
/* det = (uña, pliegue de articulación, palma, yema) */
const matMano = (gan, tela) => new THREE.ShaderMaterial({ uniforms: { piel: { value: (tela ? new THREE.Color().setRGB(.80, .79, .765, THREE.SRGBColorSpace) : new THREE.Color().setRGB(.60, .415, .325, THREE.SRGBColorSpace)).multiplyScalar(gan) }, sss: { value: tela ? 0 : 1 } },
  vertexShader: `#include <common>
#include <skinning_pars_vertex>
attribute vec4 det; varying vec3 vN; varying vec3 vW; varying vec4 vD; varying vec3 vL;
void main(){
#include <beginnormal_vertex>
#include <skinbase_vertex>
#include <skinnormal_vertex>
#include <begin_vertex>
vL = position;
#include <skinning_vertex>
vec4 w = modelMatrix * vec4(transformed, 1.); vW = w.xyz; vN = normalize(mat3(modelMatrix) * objectNormal); vD = det; gl_Position = projectionMatrix * viewMatrix * w; }`,
  fragmentShader: `uniform vec3 piel; uniform float sss; varying vec3 vN; varying vec3 vW; varying vec4 vD; varying vec3 vL;
float h(vec3 p){ return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453); }
float ruido(vec3 p){ vec3 i = floor(p), f = fract(p); f = f * f * (3. - 2. * f); return mix(mix(mix(h(i), h(i + vec3(1, 0, 0)), f.x), mix(h(i + vec3(0, 1, 0)), h(i + vec3(1, 1, 0)), f.x), f.y), mix(mix(h(i + vec3(0, 0, 1)), h(i + vec3(1, 0, 1)), f.x), mix(h(i + vec3(0, 1, 1)), h(i + vec3(1, 1, 1)), f.x), f.y), f.z); }
void main(){ vec3 n = normalize(vN), v = normalize(cameraPosition - vW), l = normalize(vec3(.12, 1., .22));
float una = smoothstep(.35, .7, vD.x), pl = vD.y, palma = vD.z, yema = vD.w, m = ruido(vL * 260.) * .5 + ruido(vL * 900.) * .5;
vec3 b = piel * (.94 + .12 * m * sss);                                                    // moteado fino de la piel
b = mix(b, b * vec3(1.10, .90, .86) + vec3(.02, .008, .006), palma * .55);             // la palma es más rosada
b = mix(b, b * vec3(1.06, .80, .74), clamp(pl * (1. - palma) * .55 + yema * .28, 0., 1.));   // nudillos y yemas enrojecidos
b *= 1. - pl * .20 * (.6 + .8 * ruido(vec3(vL.z * 700., vL.x * 90., vL.y * 90.)));   // arrugas en las articulaciones
float d = dot(n, l), w = clamp((d + .45) / 1.45, 0., 1.);
vec3 c = b * (.30 + .86 * w * w) + b * mix(vec3(.12), vec3(.34, .10, .06), sss) * (1. - abs(d)) * .30;   // luz envolvente con el borde enrojecido
c += vec3(.02, .09, .035) * clamp(-n.y, 0., 1.) * .5;                                // rebote del paño
c = mix(c, c * vec3(1.12, .93, .92) + vec3(.04, .022, .022), una * .6);
vec3 hv = normalize(l + v); c += pow(max(dot(n, hv), 0.), mix(16., 80., una)) * mix(.03, .25, una) * vec3(1., .95, .88);
c *= .80 + .20 * clamp(dot(n, v) * 1.6, 0., 1.);
gl_FragColor = vec4(c, 1.);
#include <colorspace_fragment>
}` });
const HM = MH.huesos, hv = i => V(HM[i].h[0], HM[i].h[1], HM[i].h[2]), im = n => HM.findIndex(h => h.n === n);
const DEDOS = ['index-finger', 'middle-finger', 'ring-finger', 'pinky-finger'];
/* ejes de flexión de cada articulación, en ejes de la mano en reposo */
const ART = (() => { const A = [], palma = hv(im('index-finger-phalanx-proximal')).add(hv(im('ring-finger-phalanx-proximal'))).multiplyScalar(.5).add(V(0, -.04, -.015));
  DEDOS.forEach((d, k) => { const c = HM.map((h, i) => i).filter(i => HM[i].n.startsWith(d)); for (let j = 1; j < 4; j++) { const dir = hv(c[j + 1]).sub(hv(c[j])).normalize(); A.push({ i: c[j], eje: V().crossVectors(EY, dir).normalize(), k: k * 3 + j - 1, ab: j === 1 ? (1.5 - k) / 1.5 : 0 }); } });
  const c = HM.map((h, i) => i).filter(i => HM[i].n.startsWith('thumb')); for (let j = 0; j < 3; j++) { const dir = hv(c[j + 1]).sub(hv(c[j])).normalize(), t = palma.clone().sub(hv(c[j])); A.push({ i: c[j], eje: V().crossVectors(dir, t).normalize(), k: 13 + j, op: j === 0 }); }
  return A; })();
/* posturas de los dedos: índice, medio, anular y meñique [nudillo, medio, punta]; pulgar [oposición, base, medio, punta]; separación. En radianes. */
const POSE = {
  relax:    [.30, .45, .25,  .36, .50, .28,  .42, .55, .30,  .50, .60, .32,  .30, .10, .15, .15,  .08],
  plano:    [.16, .24, .14,  .19, .27, .15,  .23, .31, .17,  .30, .37, .19,  .26, .06, .10, .10,  .09],
  suelta:   [.22, .32, .19,  .26, .36, .21,  .32, .42, .23,  .40, .48, .26,  .27, .06, .10, .10,  .08],
  barre:    [.18, .26, .15,  .20, .28, .16,  .25, .33, .18,  .32, .38, .20,  .30, .06, .10, .10,  .10],
  pinzaA:   [.35, .40, .20,  .40, .45, .22,  .50, .55, .28,  .60, .65, .30,  .60, .05, .10, .10,  .06],
  pinza:    [.55, .55, .25,  .60, .60, .28,  .70, .75, .35,  .80, .85, .40,  .92, .26, .25, .20,  .03],
  fichasA:  [.38, .40, .22,  .46, .46, .25,  .50, .50, .27,  .58, .58, .30,  .75, .02, .08, .08,  .22],
  fichas:   [.50, .52, .30,  .66, .62, .33,  .70, .66, .35,  .80, .78, .40,  .95, .22, .22, .18,  .10],
  empuja:   [.30, .35, .20,  .32, .38, .22,  .40, .50, .28,  .50, .60, .30,  .35, .10, .12, .10,  .10],
  sena:     [.02, .04, .03,  .30, .40, .25,  .95, 1.1, .55, 1.05, 1.2, .60,  .60, .30, .30, .25,  .00] };
const qa = Qn(), qb = Qn();
const giroDedo = (a, P, out) => { if (a.op) { out.setFromAxisAngle(EZ, -P[12]); qa.setFromAxisAngle(a.eje, P[13]); out.multiply(qa); } else { out.setFromAxisAngle(a.eje, P[a.k]); if (a.ab) { qa.setFromAxisAngle(EY, a.ab * P[16] * .32); out.premultiply(qa); } } return out; };
/* dónde quedan las puntas con una postura (ejes de la mano, sin escalar) */
const puntas = P => { const q = HM.map(() => Qn()), p = HM.map(() => V()), loc = HM.map(() => Qn()); for (const a of ART) giroDedo(a, P, loc[a.i]);
  HM.forEach((h, i) => { if (h.p < 0) return; p[i].copy(hv(i)).sub(hv(h.p)).applyQuaternion(q[h.p]).add(p[h.p]); q[i].copy(q[h.p]).multiply(loc[i]); }); const t = n => p[im(n)];
  return { pulgar: t('thumb-tip'), indice: t('index-finger-tip'), medio: t('middle-finger-tip'), anular: t('ring-finger-tip'), nudillo: t('middle-finger-phalanx-proximal') }; };
/* punto de agarre de cada postura: lo que la mano "pone" en el lugar que se le pide */
const AGARRE = {}; for (const k in POSE) { const t = puntas(POSE[k]); AGARRE[k] = k.startsWith('pinza') ? t.pulgar.clone().lerp(t.indice.clone().lerp(t.medio, .5), .5) : k.startsWith('fichas') ? t.pulgar.clone().lerp(t.medio, .5).add(V(0, .004, 0)) : k === 'empuja' || k === 'sena' ? t.indice.clone().lerp(t.medio, k === 'sena' ? 0 : .5).add(V(0, -.008, 0)) : k === 'barre' ? t.medio.clone().add(V(0, -.008, -.03)) : V(0, -.027, .085); }
const creaMano = (lado, mat) => { const B = HM.map(h => { const b = new THREE.Bone(); b.name = h.n; return b; }); HM.forEach((h, i) => { const p = h.p < 0 ? [0, 0, 0] : HM[h.p].h; B[i].position.set(h.h[0] - p[0], h.h[1] - p[1], h.h[2] - p[2]); if (h.p >= 0) B[h.p].add(B[i]); });
  const m = new THREE.SkinnedMesh(manoGeo(), mat), g = new THREE.Group(), esp = new THREE.Group(), s = lado === 'L' ? -1 : 1; m.add(B[0]); m.bind(new THREE.Skeleton(B)); m.frustumCulled = false; esp.scale.set(s * ESC, ESC, ESC); esp.add(m); g.add(esp);
  const P = Float32Array.from(POSE.relax), gl = V(), x = V(), y = V(), z = V(), M4 = new THREE.Matrix4();
  return { g, P, s, dedos() { for (const a of ART) giroDedo(a, P, B[a.i].quaternion); },
    /* orienta la mano (F: hacia dónde apuntan los dedos, N: hacia dónde mira la palma) y regresa dónde debe quedar la muñeca para que el punto de agarre caiga en G */
    coloca(G, F, N, ag, out) { z.copy(F).normalize(); y.copy(N).negate(); y.addScaledVector(z, -y.dot(z)).normalize(); x.crossVectors(y, z); M4.makeBasis(x, y, z); g.quaternion.setFromRotationMatrix(M4); gl.set(ag.x * s * ESC, ag.y * ESC, ag.z * ESC).applyQuaternion(g.quaternion); return out.copy(G).sub(gl); } }; };

/* a la malla de la dealer se le quitan las manos de guante: todo lo que pasa del puño de la camisa se recoge en un punto dentro del puño
   (así la manga queda cerrada y con su orilla intacta) y de ahí sale la mano nueva */
const sinManos = (g, D) => { if (g.userData.sinManos) return; g.userData.sinManos = 1; const H = D.huesos, ix = n => H.findIndex(h => h.n === n), P = g.attributes.position, SI = g.attributes.skinIndex, SW = g.attributes.skinWeight, v = V();
  for (const L of ['Left', 'Right']) { const a = ix(L + 'Hand'), e = ix(L + 'Hand_End'), f = ix(L + 'ForeArm'), o = V(...H[a].h), eje = V(...H[e].h).sub(o).normalize(), c = o.clone().addScaledVector(eje, -.012);
    for (let i = 0; i < P.count; i++) { let w = 0; for (let k = 0; k < 4; k++) { const b = SI.getComponent(i, k); if (b === a || b === e) w += SW.getComponent(i, k); } if (w > .3 && v.fromBufferAttribute(P, i).sub(o).dot(eje) > -.004) { P.setXYZ(i, c.x, c.y, c.z); SI.setXYZW(i, f, 0, 0, 0); SW.setXYZW(i, 1, 0, 0, 0); } }
    /* la manga del modelo llega muy ancha a la muñeca: se entalla desde medio antebrazo hasta el ancho del puño */
    const el = V(...H[f].h), ax = o.clone().sub(el), La = ax.length(), rr = [], ids = []; ax.multiplyScalar(1 / La);
    for (let i = 0; i < P.count; i++) { let w = 0; for (let k = 0; k < 4; k++) { const b = SI.getComponent(i, k); if (b === f || b === a || b === e) w += SW.getComponent(i, k); } if (w < .5) continue; v.fromBufferAttribute(P, i).sub(el); const t = v.dot(ax) / La; if (t < .3) continue; v.addScaledVector(ax, -t * La); const r = v.length(); if (r < .004) continue; ids.push([i, t, r]); if (t > .82) rr.push(r); }
    rr.sort((x, y) => x - y); const r9 = rr[Math.floor(rr.length * .9)] || .04, kk = Math.min(1, .036 / r9);
    for (const [i, t, r] of ids) { const q = Math.min(1, (t - .3) / .62), sq = q * q * (3 - 2 * q), fk = 1 + (kk - 1) * sq; v.fromBufferAttribute(P, i).sub(el); const d = v.dot(ax); v.addScaledVector(ax, -d).multiplyScalar(fk).addScaledVector(ax, d).add(el); P.setXYZ(i, v.x, v.y, v.z); } }
  P.needsUpdate = SI.needsUpdate = SW.needsUpdate = true; };

/* ---------- 2. el cuerpo ---------- */
const dosHuesos = (S, T, a, b, polo, o) => { const v = o.v.copy(T).sub(S), L = v.length() || 1e-6, d = clamp(L, Math.abs(a - b) + .005, (a + b) * .9985), n = v.multiplyScalar(1 / L), x = (a * a - b * b + d * d) / (2 * d), h = Math.sqrt(Math.max(0, a * a - x * x));
  const p = o.p.copy(polo).addScaledVector(n, -polo.dot(n)); if (p.lengthSq() < 1e-8) p.set(0, 0, 1); p.normalize(); o.E.copy(S).addScaledVector(n, x).addScaledVector(p, h); o.W.copy(S).addScaledVector(n, d); return o; };
LV.dealerIK = (D, B, m, gan) => { const H = D.huesos, ix = n => H.findIndex(h => h.n === n), h0 = H.map(h => V(h.h[0], h.h[1], h.h[2])), nB = H.length, Dq = H.map(() => Qn()), pos = H.map(() => V()), AD = D.adelante || .5;
  sinManos(m.geometry, D); const mat = matMano(gan), tela = matMano(gan, 1), I = {};
  for (const n of ['Hips', 'Spine02', 'Spine01', 'Spine', 'neck', 'Head']) I[n] = ix(n);
  const LADO = { L: 'Left', R: 'Right' }, lados = {}, tmp = V(), tmp2 = V(), q1 = Qn(), q2 = Qn(), sol = { v: V(), p: V(), E: V(), W: V() };
  for (const k of ['L', 'R']) { const n = LADO[k], s = k === 'L' ? 1 : -1, o = lados[k] = { k, s, sh: ix(n + 'Shoulder'), u: ix(n + 'Arm'), f: ix(n + 'ForeArm'), h: ix(n + 'Hand'), he: ix(n + 'Hand_End'), ul: ix(n + 'UpLeg'), ll: ix(n + 'Leg'), ft: ix(n + 'Foot'), mano: creaMano(k, mat), W: V(), Wr: V(), T: (k === 'L' ? [.55, 1.25] : [-.55, -1.25]) };
    o.a = h0[o.f].distanceTo(h0[o.u]); o.b = h0[o.h].distanceTo(h0[o.f]); o.ru = h0[o.f].clone().sub(h0[o.u]).normalize(); o.rf = h0[o.h].clone().sub(h0[o.f]).normalize(); o.la = h0[o.ll].distanceTo(h0[o.ul]); o.lb = h0[o.ft].distanceTo(h0[o.ll]); o.rl = h0[o.ll].clone().sub(h0[o.ul]).normalize(); o.rs = h0[o.ft].clone().sub(h0[o.ll]).normalize(); o.pie = h0[o.ft].clone(); o.anteQ = Qn().setFromUnitVectors(EY, o.rf); m.add(o.mano.g); o.ante = new THREE.Group(); const cil = new THREE.Mesh(new THREE.CylinderGeometry(.0215, .025, .08, 14, 1, true), mat), bola = new THREE.Mesh(new THREE.SphereGeometry(.0222, 14, 10), mat); cil.position.y = -.04; cil.scale.z = bola.scale.z = .82; const puno = new THREE.Mesh(new THREE.CylinderGeometry(.0315, .039, .062, 24, 1, false), tela), boton = new THREE.Mesh(new THREE.SphereGeometry(.006, 8, 6), tela); puno.position.y = -.03; puno.scale.z = .76; boton.position.set(0, -.02, .0265); boton.scale.z = .5; o.ante.add(cil, bola, puno, boton); m.add(o.ante);
    /* pista de movimiento: estado actual y cola de tramos */
    o.c = { G: V(s * .385, .934, AD - .19), F: V(-s * .28, 0, 1).normalize(), N: V(0, -1, 0), P: Float32Array.from(POSE.relax), ag: AGARRE.relax.clone() }; o.cola = []; o.act = null; o.ocio = 0; o.px = 0; o.sk = 0; o.Gs = V(); o.Wf = V(); o.miss = V(); o.sigue = false; o.sg = 0; }
  const pivote = h0[lados.L.ul].clone().add(h0[lados.R.ul]).multiplyScalar(.5), eje = V(1, 0, 0), dir = V(0, 0, 1), E = { hx: 0, hz: 0, tw: 0, lean: .03, err: 0, mira: V(0, 1.2, 2), cab: Qn(), ojo: null, enJuego: false, t: 0 };
  const cadena = ['Spine02', 'Spine01', 'Spine', 'neck', 'Head'].map(n => I[n]), hijos = H.map((h, i) => i).filter(i => H[i].p >= 0);
  /* torso para una inclinación dada; deja listos los hombros */
  const torso = lam => { const tw = E.tw; Dq[I.Hips].setFromAxisAngle(eje, lam * .34); q1.setFromAxisAngle(EY, tw * .3); Dq[I.Spine02].setFromAxisAngle(eje, lam * .66).multiply(q1); q1.setFromAxisAngle(EY, tw * .68); Dq[I.Spine01].setFromAxisAngle(eje, lam * .9).multiply(q1); q1.setFromAxisAngle(EY, tw); Dq[I.Spine].setFromAxisAngle(eje, lam).multiply(q1);
    pos[I.Hips].copy(h0[I.Hips]).sub(pivote).applyQuaternion(Dq[I.Hips]).add(pivote); pos[I.Hips].x += E.hx; pos[I.Hips].z += E.hz; pos[I.Hips].y -= .035 * lam * lam;
    for (const i of [I.Spine02, I.Spine01, I.Spine]) pos[i].copy(h0[i]).sub(h0[H[i].p]).applyQuaternion(Dq[H[i].p]).add(pos[H[i].p]);
    for (const k in lados) { const o = lados[k]; Dq[o.sh].copy(Dq[I.Spine]); pos[o.sh].copy(h0[o.sh]).sub(h0[I.Spine]).applyQuaternion(Dq[I.Spine]).add(pos[I.Spine]); pos[o.u].copy(h0[o.u]).sub(h0[o.sh]).applyQuaternion(Dq[o.sh]).add(pos[o.sh]); } };
  const falta = (lam, ext) => { torso(lam); let f = -1; for (const k in lados) { const o = lados[k]; if (o.pri) f = Math.max(f, pos[o.u].distanceTo(o.W) - (o.a + o.b) * ext); } return f; };
  const busca = (lo, hi, ext) => { if (falta(lo, ext) <= 0) return lo; if (falta(hi, ext) > 0) return -1; for (let i = 0; i < 9; i++) { const m = (lo + hi) / 2; if (falta(m, ext) > 0) lo = m; else hi = m; } return hi; };
  const polo = V(), HOM = pivote.clone();
  const cuerpo = dt => { const k1 = 1 - Math.exp(-dt / .09), L = lados.L, R = lados.R;
    /* 1. dónde va cada muñeca */
    let hayPri = false; for (const k in lados) { const o = lados[k]; o.pri = !!(o.act && !o.act.t.casa); hayPri = hayPri || o.pri; }
    for (const k in lados) { const o = lados[k], c = o.c, P = o.mano.P, viva = o.pri ? .35 : 1; if (!hayPri) o.pri = true; P.set(c.P); for (let i = 0; i < 12; i++) P[i] += (Math.sin(E.t * (.9 + (i % 5) * .23) + i * 1.7 + o.s) + Math.sin(E.t * .31 + i)) * .014 * viva * (i % 3 === 0 ? 1 : .7); P[12] += Math.sin(E.t * .7 + o.s * 2) * .02 * viva; o.mano.dedos(); o.sg = lerp(o.sg, o.sigue ? 1 : 0, 1 - Math.exp(-dt / .18)); o.Gs.copy(c.G); o.Gs.x += E.hx * .9 * o.sg; o.mano.coloca(o.Gs, c.F, c.N, c.ag, o.W); if (o.act && o.pri) o.mano.coloca(o.act.b.G, o.act.b.F, o.act.b.N, o.act.b.ag, o.Wf); else o.Wf.copy(o.W); }
    /* 2. paso, giro e inclinación: lo mínimo para alcanzar */
    let far = null, fd = -1, sx = 0, sz = 0; for (const k in lados) { const o = lados[k]; if (!o.pri) continue; const d = Math.hypot(o.Wf.x - h0[o.u].x, o.Wf.z - h0[o.u].z); if (d > fd) { fd = d; far = o; } } if (!far) { far = lados.R; fd = 0; }
    const kk = ss(.40, .66, fd); sx = hayPri ? clamp((far.Wf.x - h0[far.u].x) * 1.0, -E.rango, E.rango) * ss(.30, .52, fd) : 0; sz = .07 + .07 * kk;
    /* en mesas largas (ruleta) camina a paso humano y no regresa al centro entre un movimiento y el siguiente */
    if (hayPri) { E.sxU = sx; E.sinP = 0; } else if ((E.sinP = (E.sinP || 0) + dt) < E.aguanta) sx = E.sxU || 0; E.hx += clamp((sx - E.hx) * k1, -E.vmax * dt, E.vmax * dt); E.hz = lerp(E.hz, sz, k1);
    const fR = R.pri ? R.W.z - h0[R.u].z : .2, fL = L.pri ? L.W.z - h0[L.u].z : .2; E.tw = lerp(E.tw, clamp((fR - fL) * 1.1, -.55, .55), k1);
    tmp.set(0, 0, 0); for (const k in lados) { const o = lados[k]; if (!o.pri) continue; const w = Math.max(0, Math.hypot(o.W.x - E.hx, o.W.z - E.hz) - .25); tmp.x += (o.W.x - E.hx) * w; tmp.z += (o.W.z - E.hz) * w; } if (tmp.lengthSq() < 1e-6) tmp.set(0, 0, 1); tmp.y = 0; tmp.normalize(); if (tmp.z < .85) { tmp.z = .85; tmp.normalize(); }       /* se inclina hacia adelante; hacia los lados camina, no se ladea */ dir.lerp(tmp, k1).normalize(); eje.set(dir.z, 0, -dir.x);
    /* primero estira el brazo y solo después se inclina: una dealer no se dobla sobre la mesa en cada carta */
    let lam = busca(.09, .38, .88); if (lam < 0) lam = busca(.38, .6, .955); if (lam < 0) lam = busca(.6, .82, .985); if (lam < 0) lam = .82; if (!hayPri) lam = Math.min(lam, .2); lam = E.lean = lerp(E.lean, lam, 1 - Math.exp(-dt / .1));  torso(lam + Math.sin(E.t * 1.4 + E.fase) * .006);
    /* 3. brazos */
    for (const k in lados) { const o = lados[k], c = o.c; if (!o.pri) { const L = (o.a + o.b) * .93, d = pos[o.u].distanceTo(o.W); if (d > L) { o.W.sub(pos[o.u]).multiplyScalar(L / d).add(pos[o.u]); o.W.y = Math.max(o.W.y, .97); } }
      for (let v = 0; v < 2; v++) { polo.set(o.s * .8, -.55, -.3).applyQuaternion(q1.copy(Dq[I.Spine]).slerp(q2.identity(), .5)); dosHuesos(pos[o.u], o.W, o.a, o.b, polo, sol);
      tmp.copy(sol.E).sub(pos[o.u]).normalize(); tmp2.copy(o.ru).applyQuaternion(Dq[o.sh]); q1.setFromUnitVectors(tmp2, tmp); q2.setFromAxisAngle(tmp, o.T[0]); Dq[o.u].copy(q2).multiply(q1).multiply(Dq[o.sh]);
      tmp.copy(sol.W).sub(sol.E).normalize(); tmp2.copy(o.rf).applyQuaternion(Dq[o.u]); q1.setFromUnitVectors(tmp2, tmp); q2.setFromAxisAngle(tmp, o.T[1]); Dq[o.f].copy(q2).multiply(q1).multiply(Dq[o.u]); if (v || !o.pri) break; const an = tmp.angleTo(c.F); if (an < 1.15) break; tmp2.copy(c.F).lerp(tmp, 1 - 1.15 / an).normalize(); o.mano.coloca(o.Gs, tmp2, c.N, c.ag, o.W); }
      Dq[o.h].copy(Dq[o.f]); Dq[o.he].copy(Dq[o.f]); o.Wr.copy(sol.W); o.mano.g.position.copy(sol.W); o.ante.position.copy(sol.W); o.ante.quaternion.setFromUnitVectors(EY, tmp); q2.setFromUnitVectors(tmp2.copy(o.rf).applyQuaternion(Dq[o.f]), tmp); o.ante.quaternion.copy(Dq[o.f]).multiply(o.anteQ); o.falla = o.pri ? sol.W.distanceTo(o.W) : 0; o.miss.copy(sol.W).sub(o.W); E.err = Math.max(E.err * .98, o.falla); }
    /* 4. piernas: los pies se quedan plantados */
    for (const k in lados) { const o = lados[k], otro = lados[k === 'L' ? 'R' : 'L']; if (!o.sk && !otro.sk && Math.abs(E.hx - o.px) > (Math.sign(E.hx - o.px) === o.s ? .07 : .13)) { o.sk = 1e-4; o.pa = o.px; o.pb = E.hx; } let sube = 0; if (o.sk) { o.sk = Math.min(1, o.sk + dt / .24); o.px = lerp(o.pa, o.pb, sm(o.sk)); sube = Math.sin(o.sk * PI) * .04; if (o.sk >= 1) o.sk = 0; }
      pos[o.ul].copy(h0[o.ul]).sub(h0[I.Hips]).applyQuaternion(Dq[I.Hips]).add(pos[I.Hips]); tmp.copy(o.pie); tmp.x += o.px; tmp.y += sube; const dy = pos[o.ul].y - tmp.y, hm = Math.sqrt(Math.max(0, (o.la + o.lb) ** 2 * .995 - dy * dy)), hx = tmp.x - pos[o.ul].x, hz = tmp.z - pos[o.ul].z, hd = Math.hypot(hx, hz); if (hd > hm) { tmp.x = pos[o.ul].x + hx * hm / hd; tmp.z = pos[o.ul].z + hz * hm / hd; }
      dosHuesos(pos[o.ul], tmp, o.la, o.lb, EZ, sol); tmp.copy(sol.E).sub(pos[o.ul]).normalize(); q1.setFromUnitVectors(o.rl, tmp); Dq[o.ul].copy(q1); tmp.copy(sol.W).sub(sol.E).normalize(); tmp2.copy(o.rs).applyQuaternion(Dq[o.ul]); q1.setFromUnitVectors(tmp2, tmp); Dq[o.ll].copy(q1).multiply(Dq[o.ul]); }
    /* 5. cabeza: sigue lo que hace con las manos, o mira al jugador */
    pos[I.neck].copy(h0[I.neck]).sub(h0[I.Spine]).applyQuaternion(Dq[I.Spine]).add(pos[I.Spine]); tmp.copy(E.mira).sub(pos[I.neck]); tmp.y -= .1; const yaw = clamp(Math.atan2(tmp.x, tmp.z), -1.05, 1.05), pit = clamp(Math.atan2(-tmp.y, Math.hypot(tmp.x, tmp.z)), -.35, .95);
    q1.setFromAxisAngle(EY, yaw); q2.setFromAxisAngle(EX, pit + Math.sin(E.t * .37) * .015); q1.multiply(q2); E.cab.slerp(q1, 1 - Math.exp(-dt / .16)); Dq[I.Head].copy(E.cab); Dq[I.neck].copy(Dq[I.Spine]).slerp(E.cab, .45);
    /* 6. de giros en el mundo a giros de cada hueso */
    for (let i = 0; i < nB; i++) { const p = H[i].p, n = H[i].n; if (n === 'head_end' || n === 'headfront') Dq[i].copy(Dq[I.Head]); else if (/Foot|Toe/.test(n)) Dq[i].identity(); if (p < 0) B[i].quaternion.copy(Dq[i]); else B[i].quaternion.copy(q1.copy(Dq[p]).invert()).multiply(Dq[i]); } B[I.Hips].position.copy(pos[I.Hips]); };

  /* ---------- 3. coreografía ---------- */
  const copia = c => ({ G: c.G.clone(), F: c.F.clone(), N: c.N.clone(), P: Float32Array.from(c.P), ag: c.ag.clone() });
  const aM = (v, out) => out.set(v.x, v.y, v.z + AD);                                  /* de la mesa al modelo */
  /* tramo: { G, F, N (en ejes de la mesa), pose, d: ms, arco, k: fn(e, G) cada cuadro, ini, fin } */
  const ve = (k, t) => new Promise(ok => { const o = lados[k]; o.cola.push({ ...t, ok }); o.ocio = 0; if (!o.act && o.cola.length === 1 && E.ahora) avanza(o, E.ahora); });
  const libre = k => { const o = lados[k]; return !o.act && !o.cola.length; };
  const avanza = (o, now) => { if (!o.act) { const t = o.cola.shift(); if (!t) return; const a = copia(o.c), b = copia(o.c); if (t.G) aM(t.G, b.G); if (t.F) b.F.copy(t.F).normalize(); if (t.N) b.N.copy(t.N).normalize(); if (t.pose) { b.P.set(POSE[t.pose]); b.ag.copy(AGARRE[t.pose]); } o.act = { t, a, b, t0: now, d: Math.max(1, (t.d || 1) * (t.casa ? 1 : E.vel())) }; if (t.ini) t.ini(); }
    const A = o.act, k = clamp((now - A.t0) / A.d, 0, 1), e = sm(k), c = o.c, kd = sm(clamp(k * 1.7, 0, 1)); c.G.lerpVectors(A.a.G, A.b.G, e); c.G.y += Math.sin(e * PI) * (A.t.arco || 0); c.F.lerpVectors(A.a.F, A.b.F, e).normalize(); c.N.lerpVectors(A.a.N, A.b.N, e).normalize(); c.ag.lerpVectors(A.a.ag, A.b.ag, kd); for (let i = 0; i < 17; i++) { const r = i < 12 ? Math.floor(i / 3) * .13 : i < 16 ? -.05 : .1, kf = sm(clamp(k * 1.75 - r, 0, 1)); c.P[i] = lerp(A.a.P[i], A.b.P[i], kf); }
    if (A.t.k) A.t.k(e, tmp.set(c.G.x + o.miss.x, c.G.y + o.miss.y, c.G.z + o.miss.z - AD), c); if (k >= 1) { o.act = null; if (A.t.fin) A.t.fin(); A.t.ok(); if (o.cola.length) avanza(o, now); } };
  /* descanso de cada mano; con la mesa en juego la izquierda se queda en el zapato */
  const REPOSO = { R: { G: V(-.385, .934, -.19), F: V(.28, -.04, 1), N: V(0, -1, 0), pose: 'relax' }, L: { G: V(.385, .934, -.19), F: V(-.28, -.04, 1), N: V(0, -1, 0), pose: 'relax' } }, ZAP = { G: V(.602, 1.008, -.037), F: V(-.45, -.42, .78), N: V(.15, -.9, -.35), pose: 'empuja' };
  const descanso = k => k === 'L' && E.zapato && E.t - (E.tTrab || -9) < 1.3 ? ZAP : REPOSO[k];       /* en el zapato solo mientras reparte; si espera, las dos manos a la orilla de la mesa */
  const paso = t => { const dt = clamp(t - E.t, .001, .05), now = reloj(); E.t = t; E.ahora = now; if (lados.R.act && !lados.R.act.t.casa || lados.L.act && !lados.L.act.t.casa) E.tTrab = t; else if (lados.L.enZap && lados.L.enCasa && !lados.L.act && t - (E.tTrab || -9) > 1.3) lados.L.enCasa = false; for (const k in lados) { const o = lados[k]; avanza(o, now); if (o.act) { o.enCasa = !!o.act.t.casa; o.ocio = 0; if (!o.act.t.casa) o.sigue = false; } else if (!o.cola.length) { o.ocio += dt; if (o.ocio > E.espera && !o.enCasa) { o.enCasa = true; const r = descanso(k), sg = r !== ZAP; o.sigue = sg; o.enZap = !sg; ve(k, { ...r, casa: 1, d: 460 * E.vel(), arco: .03 }); } } }
    /* a qué mira: a lo que está haciendo con las manos; si no, al jugador o a la mesa */
    const oc = ['R', 'L'].map(k => lados[k]).find(o => o.act && !o.act.t.casa && !o.act.t.ciega); if (oc) { tmp.copy(oc.act.b.G); E.mira.lerp(tmp, .22); } else if (E.ojo) { tmp.set(E.ojo.x, E.ojo.y - .05, E.ojo.z + AD); E.mira.lerp(tmp, .05); } else { tmp.set(Math.sin(t * .21 + E.fase) * .5, 1.02 + Math.sin(t * .13 + E.fase) * .12, 1.5); E.mira.lerp(tmp, .03); }
    cuerpo(dt); };
  /* mesas donde no estás sentado: hace el gesto de repartir de vez en cuando */
  let prox = 0; const rutina = t => { if (t < prox || !libre('R') || !libre('L')) return; prox = t + 5 + ((Math.sin(t * 12.9898 + E.fase) * 43758.5453) % 1 + 1) % 1 * 6; E.zapato = true; lados.L.enCasa = false; const n = 2 + Math.floor(((t * 7.3 + E.fase) % 1 + 1) % 1 * 3);
    for (let i = 0; i < n; i++) { const a = PI * (.2 + .6 * ((i * .37 + E.fase * .21 + t * .13) % 1)), p = V(Math.cos(a) * .56, .9318 + .004, Math.sin(a) * .42); ve('R', { G: V(.33, .94, .03), F: V(.5, -.2, .85), N: V(0, -1, 0), pose: 'pinzaA', d: 300, arco: .04 }); ve('R', { pose: 'pinza', d: 80 }); ve('R', { G: p, F: V(p.x, -.25, p.z + .5), pose: 'pinza', d: 340, arco: .05 }); ve('R', { pose: 'plano', d: 90 }); }
    ve('R', { ...REPOSO.R, casa: 1, d: 480, arco: .03 }).then(() => { E.zapato = false; lados.L.enCasa = false; }); };
  /* deja lo que esté haciendo (cuando te levantas de la mesa) */
  const suelta = () => { for (const k in lados) { const o = lados[k]; o.cola.length = 0; o.act = null; o.enCasa = false; } E.zapato = false; E.ojo = null; };
  Object.assign(E, { lados, paso, ve, libre, espera1: k => libre(k) ? Promise.resolve() : ve(k, { d: 1, ciega: 1 }), rutina, suelta, fase: 0, POSE, AGARRE, REPOSO, ZAP, AD, zapato: false, vmax: 9, aguanta: 0, alcance: 1.0, rango: .52, espera: .3, vel: () => 1 });
  /* recorta un punto de la mesa a lo que alcanza con la mano (desde donde está parada) */
  E.hasta = (p, r = E.alcance) => { const dx = p.x, dz = p.z + .36, d = Math.hypot(dx, dz); return d <= r ? p.clone() : V(dx * r / d, p.y, dz * r / d - .36); };
  return E; };
})();
