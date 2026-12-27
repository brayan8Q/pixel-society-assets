/* La dealer: un cuerpo humano completo (js/dealer2.js: MakeHuman, esqueleto de 57 huesos con 15 por mano) movido en vivo.
   1. Manos: los dedos son huesos del propio cuerpo (3 falanges por dedo); cada postura es una lista de ángulos.
   2. Cuerpo: se le dice dónde va cada mano y aquí se resuelven cadera, torso, clavículas, codos, muñecas, piernas y cabeza.
      La muñeca tiene límites humanos (flexión y giro); el giro se reparte a lo largo del antebrazo y la mano cede antes que torcerse.
   3. Coreografía: tramos encadenados por mano (ir al zapato, pellizcar la carta, llevarla, soltarla; tomar fichas, pagar, recoger).
   Ejes: ella mira a +Z, su izquierda es +X, arriba +Y. La mesa (grupo G de games.js) queda `adelante` metros al frente. */
(() => { 'use strict';
if (!window.THREE || !window.DEALER2) return;
const V = (x = 0, y = 0, z = 0) => new THREE.Vector3(x, y, z), Qn = () => new THREE.Quaternion(), PI = Math.PI;
const clamp = (v, a, b) => Math.max(a, Math.min(b, v)), lerp = (a, b, k) => a + (b - a) * k, sm = k => k * k * (3 - 2 * k), ss = (a, b, v) => sm(clamp((v - a) / (b - a), 0, 1));
const mj = k => k * k * k * (k * (k * 6 - 15) + 10);                              /* perfil de velocidad de un alcance humano (mínimo tirón) */
const EX = V(1, 0, 0), EY = V(0, 1, 0), EZ = V(0, 0, 1), D = window.DEALER2, H = D.huesos, ix = n => H.findIndex(h => h.n === n), h0 = H.map(h => V(h.h[0], h.h[1], h.h[2])), nB = H.length;
const reloj = () => LV.reloj ? LV.reloj() : performance.now(), M4 = new THREE.Matrix4(), bx = V(), by = V(), bz = V();
const base = (d, hin, out) => { bx.copy(d).normalize(); by.copy(hin).addScaledVector(bx, -hin.dot(bx)).normalize(); bz.crossVectors(bx, by); return out.setFromRotationMatrix(M4.makeBasis(bx, by, bz)); };

/* ---------- 0. malla y materiales ---------- */
let GEO = null, MATS = null;
const geo = () => { if (GEO) return GEO; const b = Uint8Array.from(atob(D.bin), c => c.charCodeAt(0)).buffer, n = D.verts, S = D.secc, q = new Uint16Array(b, S.P, n * 3), N8 = new Int8Array(b, S.N, n * 3), uq = new Uint16Array(b, S.U, n * 2), W8 = new Uint8Array(b, S.SW, n * 4);
  const P = new Float32Array(n * 3), N = new Float32Array(n * 3), U = new Float32Array(n * 2), W = new Float32Array(n * 4), g = new THREE.BufferGeometry();
  for (let i = 0; i < n * 3; i++) { P[i] = D.min[i % 3] + q[i] / 65535 * (D.max[i % 3] - D.min[i % 3]); N[i] = N8[i] / 127; } for (let i = 0; i < n * 2; i++) U[i] = uq[i] / 65535; for (let i = 0; i < n * 4; i++) W[i] = W8[i] / 255;
  g.setAttribute('position', new THREE.BufferAttribute(P, 3)); g.setAttribute('normal', new THREE.BufferAttribute(N, 3)); g.setAttribute('uv', new THREE.BufferAttribute(U, 2)); g.setAttribute('skinIndex', new THREE.BufferAttribute(Uint16Array.from(new Uint8Array(b, S.SI, n * 4)), 4)); g.setAttribute('skinWeight', new THREE.BufferAttribute(W, 4));
  g.setIndex(new THREE.BufferAttribute(new Uint32Array(b.slice(S.I, S.I + D.tris * 12)), 1)); D.partes.forEach((p, k) => g.addGroup(p.i0, p.ni, k)); return GEO = g; };
/* luz de la sala sobre piel y tela: cálida desde el techo, envolvente, con el rebote verde del paño por abajo */
const TIPO = { piel: { t: [1.16, 1.0, .94], sss: 1, br: .05 }, ojo: { t: [1.25, 1.25, 1.25], br: .5, pot: 90 }, cejas: { t: [.5, .42, .38], corte: .28 }, pestanas: { t: [.25, .22, .2], corte: .3 }, pelo: { t: [.52, .40, .34], corte: .4, br: .1, pot: 14 }, camisa: { t: [1.22, 1.22, 1.2] }, negro: { t: [.035, .035, .04], br: .06, pot: 24 } };
const mats = () => MATS || (MATS = D.partes.map(p => { const o = TIPO[p.n] || {}, u = { map: { value: null }, usa: { value: 0 }, tinte: { value: new THREE.Color(...o.t) }, sss: { value: o.sss || 0 }, corte: { value: o.corte || 0 }, br: { value: o.br || 0 }, pot: { value: o.pot || 30 } };
  if (p.tex) { const t = new THREE.Texture(), im = new Image(); t.colorSpace = THREE.SRGBColorSpace; t.flipY = false; t.anisotropy = 8; im.onload = () => { t.image = im; t.needsUpdate = true; u.usa.value = 1; }; im.src = p.tex; u.map.value = t; }
  return new THREE.ShaderMaterial({ uniforms: u, side: o.corte ? THREE.DoubleSide : THREE.FrontSide,
  vertexShader: `#include <common>
#include <skinning_pars_vertex>
varying vec3 vN; varying vec3 vW; varying vec2 vUv;
void main(){
#include <beginnormal_vertex>
#include <skinbase_vertex>
#include <skinnormal_vertex>
#include <begin_vertex>
#include <skinning_vertex>
vec4 w = modelMatrix * vec4(transformed, 1.); vW = w.xyz; vN = normalize(mat3(modelMatrix) * objectNormal); vUv = uv; gl_Position = projectionMatrix * viewMatrix * w; }`,
  fragmentShader: `uniform sampler2D map; uniform vec3 tinte; uniform float usa, sss, corte, br, pot; varying vec3 vN; varying vec3 vW; varying vec2 vUv;
void main(){ vec4 t = usa > .5 ? texture2D(map, vUv) : vec4(1.); if (t.a < corte) discard;
vec3 n = normalize(vN); if (!gl_FrontFacing) n = -n; vec3 v = normalize(cameraPosition - vW), l = normalize(vec3(.12, 1., .22)), b = t.rgb * tinte;
float d = dot(n, l), w = clamp((d + .45) / 1.45, 0., 1.);
vec3 c = b * (.30 + .86 * w * w) + b * mix(vec3(.12), vec3(.34, .10, .06), sss) * (1. - abs(d)) * .30;
c += vec3(.02, .09, .035) * clamp(-n.y, 0., 1.) * .5 * (.2 + b);
vec3 hv = normalize(l + v); c += pow(max(dot(n, hv), 0.), pot) * br * vec3(1., .95, .88);
c *= .80 + .20 * clamp(dot(n, v) * 1.6, 0., 1.);
gl_FragColor = vec4(c, 1.);
#include <colorspace_fragment>
}` }); }));

/* ---------- 1. las manos ---------- */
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
const qa = Qn(), qb = Qn(), DEDOS = ['index', 'middle', 'ring', 'pinky'];
/* todo lo que depende de la forma de la mano en reposo se saca del esqueleto: ejes de la mano, ejes de flexión de cada falange y puntas */
const formaMano = suf => { const f = n => ix(n + suf), iH = f('hand'), w = h0[iH], zr = h0[f('middle_01')].clone().sub(w).normalize(), yr = V().crossVectors(h0[f('index_01')].clone().sub(w), h0[f('pinky_01')].clone().sub(w)).normalize();
  if (yr.y < 0) yr.negate(); yr.addScaledVector(zr, -yr.dot(zr)).normalize(); const xr = V().crossVectors(yr, zr), Qr = Qn().setFromRotationMatrix(new THREE.Matrix4().makeBasis(xr, yr, zr)), QrI = Qr.clone().invert();
  const sub = []; H.forEach((h, i) => { if (i === iH || sub.includes(h.p)) sub.push(i); });
  const ART = [], TIP = {}, centro = h0[f('middle_01')].clone().add(h0[f('ring_01')]).multiplyScalar(.5), palma = h0[f('index_01')].clone().add(h0[f('ring_01')]).multiplyScalar(.5).addScaledVector(yr, -.04).addScaledVector(zr, -.015);
  DEDOS.forEach((d, kd) => { for (let j = 1; j <= 3; j++) { const i = f(d + '_0' + j), dir = j < 3 ? h0[f(d + '_0' + (j + 1))].clone().sub(h0[i]) : h0[i].clone().sub(h0[f(d + '_02')]); const L = dir.length(); dir.normalize(); if (j === 3) TIP[d] = dir.clone().multiplyScalar(L * .82);
      const a = { i, eje: V().crossVectors(yr, dir).normalize(), k: kd * 3 + j - 1, ab: 0 }, ant = j === 1 ? h0[i].clone().sub(w).normalize() : h0[i].clone().sub(h0[f(d + '_0' + (j - 1))]).normalize(); /* la mano del modelo ya viene algo curvada en reposo: se descuenta, para que cada postura diga la flexión real de la falange */ a.r0 = j < 3 ? Math.atan2(V().crossVectors(ant, dir).dot(a.eje), ant.dot(dir)) : ART[ART.length - 1].r0 * .7; if (j === 1) a.ab = Math.abs(1.5 - kd) / 1.5 * (a.eje.dot(h0[i].clone().sub(centro)) > 0 ? 1 : -1); ART.push(a); } });
  for (let j = 1; j <= 3; j++) { const i = f('thumb_0' + j), dir = j < 3 ? h0[f('thumb_0' + (j + 1))].clone().sub(h0[i]) : h0[i].clone().sub(h0[f('thumb_02')]); const L = dir.length(); dir.normalize(); if (j === 3) TIP.thumb = dir.clone().multiplyScalar(L * .85);
    ART.push({ i, eje: V().crossVectors(dir, palma.clone().sub(h0[i])).normalize(), k: 12 + j, op: j === 1 }); }
  const sgOp = V().crossVectors(zr, h0[f('thumb_02')].clone().sub(w)).dot(yr) < 0 ? 1 : -1;
  const giro = (a, P, out) => { if (a.op) { out.setFromAxisAngle(zr, sgOp * P[12]); qa.setFromAxisAngle(a.eje, P[13]); out.multiply(qa); } else { out.setFromAxisAngle(a.eje, P[a.k] - (a.r0 || 0)); if (a.ab) { qa.setFromAxisAngle(yr, a.ab * (P[16] * .32 - .09)); out.premultiply(qa); } } return out; };
  /* dónde quedan las puntas con una postura, en ejes de la mano (x: de lado, y: dorso, z: hacia los dedos) desde la muñeca */
  const puntas = P => { const q = {}, p = {}, L = {}; q[iH] = Qn(); p[iH] = V(); for (const a of ART) L[a.i] = giro(a, P, Qn());
    for (const i of sub) { if (i === iH) continue; const pa = H[i].p; p[i] = h0[i].clone().sub(h0[pa]).applyQuaternion(q[pa]).add(p[pa]); q[i] = q[pa].clone().multiply(L[i] || Qn()); }
    const t = d => TIP[d].clone().applyQuaternion(q[f(d + '_03')]).add(p[f(d + '_03')]).applyQuaternion(QrI); return { pulgar: t('thumb'), indice: t('index'), medio: t('middle'), anular: t('ring') }; };
  const AG = {}; for (const k in POSE) { const t = puntas(POSE[k]); AG[k] = k.startsWith('pinza') ? t.pulgar.clone().lerp(t.indice.clone().lerp(t.medio, .5), .5) : k.startsWith('fichas') ? t.pulgar.clone().lerp(t.medio, .5).add(V(0, .004, 0)) : k === 'empuja' || k === 'sena' ? t.indice.clone().lerp(t.medio, k === 'sena' ? 0 : .5).add(V(0, -.008, 0)) : k === 'barre' ? t.medio.clone().add(V(0, -.008, -.03)) : V(0, -.022, .08); }
  return { iH, Qr, QrI, sub, ART, giro, AG, puntas }; };
const FORMA = { L: formaMano('_l'), R: formaMano('_r') }; LV.dealerForma = FORMA;
const creaMano = k => { const F = FORMA[k], P = Float32Array.from(POSE.relax), loc = {}, x = V(), y = V(), z = V(), gl = V(), q = Qn(), qt = Qn(); for (const a of F.ART) loc[a.i] = Qn();
  return { P, q, loc, AG: F.AG, sub: F.sub, dedos() { for (const a of F.ART) F.giro(a, P, loc[a.i]); },
    /* orienta la mano (F: hacia dónde apuntan los dedos, N: hacia dónde mira la palma) y regresa dónde debe quedar la muñeca para que el punto de agarre caiga en G */
    coloca(G, Fd, N, ag, out) { z.copy(Fd).normalize(); y.copy(N).negate(); y.addScaledVector(z, -y.dot(z)).normalize(); x.crossVectors(y, z); qt.setFromRotationMatrix(M4.makeBasis(x, y, z)); q.copy(qt).multiply(F.QrI); gl.copy(ag).applyQuaternion(qt); return out.copy(G).sub(gl); },
    /* lo mismo con el giro que de verdad alcanzó la muñeca (qh: giro del hueso de la mano) */
    recoloca(G, ag, qh, out) { qt.copy(qh).multiply(F.Qr); gl.copy(ag).applyQuaternion(qt); return out.copy(G).sub(gl); } }; };

/* ---------- 2. el cuerpo ---------- */
const dosHuesos = (S, T, a, b, polo, o) => { const v = o.v.copy(T).sub(S), L = v.length() || 1e-6, d = clamp(L, Math.abs(a - b) + .005, (a + b) * .9985), n = v.multiplyScalar(1 / L), x = (a * a - b * b + d * d) / (2 * d), h = Math.sqrt(Math.max(0, a * a - x * x));
  const p = o.p.copy(polo).addScaledVector(n, -polo.dot(n)); if (p.lengthSq() < 1e-8) p.set(0, 0, 1); p.normalize(); o.E.copy(S).addScaledVector(n, x).addScaledVector(p, h); o.W.copy(S).addScaledVector(n, d); return o; };
const GIRO = 1.7, DOBLA = 1.05;                                                     /* cuánto gira el antebrazo y cuánto dobla la muñeca (rad) */
const creaIK = B => { const Dq = H.map(() => Qn()), pos = H.map(() => V()), AD = D.adelante || .42, I = {};
  for (const n of ['Root', 'pelvis', 'spine_01', 'spine_02', 'spine_03', 'neck_01', 'head']) I[n] = ix(n);
  const lados = {}, tmp = V(), tmp2 = V(), du = V(), df = V(), hin = V(), q1 = Qn(), q2 = Qn(), qT = Qn(), qS = Qn(), sol = { v: V(), p: V(), E: V(), W: V() };
  for (const k of ['L', 'R']) { const n = k === 'L' ? '_l' : '_r', s = k === 'L' ? 1 : -1, o = lados[k] = { k, s, cl: ix('clavicle' + n), u: ix('upperarm' + n), ut: ix('upperarm_twist' + n), f: ix('lowerarm' + n), ft: ix('lowerarm_twist' + n), h: ix('hand' + n), ul: ix('thigh' + n), ll: ix('calf' + n), pi: ix('foot' + n), mano: creaMano(k), W: V(), Wr: V(), clq: Qn(), phi: 0 };
    o.a = h0[o.f].distanceTo(h0[o.u]); o.b = h0[o.h].distanceTo(h0[o.f]); o.ru = h0[o.f].clone().sub(h0[o.u]).normalize(); o.rf = h0[o.h].clone().sub(h0[o.f]).normalize(); o.la = h0[o.ll].distanceTo(h0[o.ul]); o.lb = h0[o.pi].distanceTo(h0[o.ll]); o.rl = h0[o.ll].clone().sub(h0[o.ul]).normalize(); o.rs = h0[o.pi].clone().sub(h0[o.ll]).normalize(); o.pie = h0[o.pi].clone();
    /* eje del codo en reposo: el del propio doblez del brazo; si viene recto, el que deja el codo hacia atrás y afuera */
    const hr = V().crossVectors(o.ru, o.rf); if (hr.length() < .06) { tmp.set(s * .8, -.55, -.3); tmp.addScaledVector(o.ru, -tmp.dot(o.ru)); hr.crossVectors(tmp, o.ru); } hr.normalize(); o.hr = hr; o.QuI = base(o.ru, hr, Qn()).invert(); o.QfI = base(o.rf, hr, Qn()).invert();
    /* pista de movimiento: estado actual y cola de tramos */
    o.c = { G: V(s * .385, .934, AD - .19), F: V(-s * .28, 0, 1).normalize(), N: V(0, -1, 0), P: Float32Array.from(POSE.relax), ag: o.mano.AG.relax.clone() }; o.cola = []; o.act = null; o.ocio = 0; o.px = 0; o.sk = 0; o.Gs = V(); o.Wf = V(); o.miss = V(); o.sigue = false; o.sg = 0; }
  const pivote = h0[lados.L.ul].clone().add(h0[lados.R.ul]).multiplyScalar(.5), eje = V(1, 0, 0), dir = V(0, 0, 1), E = { hx: 0, hz: 0, tw: 0, lean: .03, err: 0, mira: V(0, 1.2, 2), cab: Qn(), ojo: null, enJuego: false, t: 0 };
  const sigue = (i, p) => pos[i].copy(h0[i]).sub(h0[p]).applyQuaternion(Dq[p]).add(pos[p]);
  /* torso para una inclinación dada; deja listos los hombros */
  const torso = lam => { const tw = E.tw; Dq[I.pelvis].setFromAxisAngle(eje, lam * .34); q1.setFromAxisAngle(EY, tw * .3); Dq[I.spine_01].setFromAxisAngle(eje, lam * .66).multiply(q1); q1.setFromAxisAngle(EY, tw * .68); Dq[I.spine_02].setFromAxisAngle(eje, lam * .9).multiply(q1); q1.setFromAxisAngle(EY, tw); Dq[I.spine_03].setFromAxisAngle(eje, lam).multiply(q1);
    pos[I.pelvis].copy(h0[I.pelvis]).sub(pivote).applyQuaternion(Dq[I.pelvis]).add(pivote); pos[I.pelvis].x += E.hx; pos[I.pelvis].z += E.hz; pos[I.pelvis].y -= .035 * lam * lam;
    sigue(I.spine_01, I.pelvis); sigue(I.spine_02, I.spine_01); sigue(I.spine_03, I.spine_02);
    for (const k in lados) { const o = lados[k]; Dq[o.cl].copy(Dq[I.spine_03]).multiply(o.clq); sigue(o.cl, I.spine_03); sigue(o.u, o.cl); } };
  const falta = (lam, ext) => { torso(lam); let f = -1; for (const k in lados) { const o = lados[k]; if (o.pri) f = Math.max(f, pos[o.u].distanceTo(o.W) - (o.a + o.b) * ext); } return f; };
  const busca = (lo, hi, ext) => { if (falta(lo, ext) <= 0) return lo; if (falta(hi, ext) > 0) return -1; for (let i = 0; i < 9; i++) { const m = (lo + hi) / 2; if (falta(m, ext) > 0) lo = m; else hi = m; } return hi; };
  const polo = V();
  const cuerpo = dt => { const k1 = 1 - Math.exp(-dt / .09), L = lados.L, R = lados.R;
    /* 1. dónde va cada muñeca */
    let hayPri = false; for (const k in lados) { const o = lados[k]; o.pri = !!(o.act && !o.act.t.casa); hayPri = hayPri || o.pri; }
    for (const k in lados) { const o = lados[k], c = o.c, P = o.mano.P, viva = o.pri ? .35 : 1; if (!hayPri) o.pri = true; P.set(c.P); for (let i = 0; i < 12; i++) P[i] += (Math.sin(E.t * (.9 + (i % 5) * .23) + i * 1.7 + o.s) + Math.sin(E.t * .31 + i)) * .014 * viva * (i % 3 === 0 ? 1 : .7); P[12] += Math.sin(E.t * .7 + o.s * 2) * .02 * viva; o.mano.dedos(); o.sg = lerp(o.sg, o.sigue ? 1 : 0, 1 - Math.exp(-dt / .18)); o.Gs.copy(c.G); o.Gs.x += E.hx * .9 * o.sg; if (o.act && o.pri) o.mano.coloca(o.act.b.G, o.act.b.F, o.act.b.N, o.act.b.ag, o.Wf); o.mano.coloca(o.Gs, c.F, c.N, c.ag, o.W); if (!(o.act && o.pri)) o.Wf.copy(o.W);
      /* la clavícula acompaña: adelanta y sube el hombro cuando el brazo va lejos o alto */
      const ade = ss(.22, .62, o.W.z - h0[o.u].z - E.hz), sub = ss(1.08, 1.4, o.W.y); q1.setFromAxisAngle(EY, -o.s * .24 * ade); q2.setFromAxisAngle(EZ, o.s * (.14 * sub + .05 * ade)); q1.multiply(q2); o.clq.slerp(q1, k1); }
    /* 2. paso, giro e inclinación: lo mínimo para alcanzar */
    let far = null, fd = -1, sx = 0, sz = 0; for (const k in lados) { const o = lados[k]; if (!o.pri) continue; const d = Math.hypot(o.Wf.x - h0[o.u].x, o.Wf.z - h0[o.u].z); if (d > fd) { fd = d; far = o; } } if (!far) { far = lados.R; fd = 0; }
    const kk = ss(.40, .66, fd); sx = hayPri ? clamp((far.Wf.x - h0[far.u].x) * 1.0, -E.rango, E.rango) * ss(.30, .52, fd) : 0; sz = .015 + .05 * kk;
    /* en mesas largas (ruleta) camina a paso humano y no regresa al centro entre un movimiento y el siguiente */
    if (hayPri) { E.sxU = sx; E.sinP = 0; } else if ((E.sinP = (E.sinP || 0) + dt) < E.aguanta) sx = E.sxU || 0; /* mientras reparte se para un poco cargada hacia el zapato, como una dealer de verdad: así no estira el brazo izquierdo */ E.ses = lerp(E.ses || 0, E.zapato ? E.sesgo : 0, 1 - Math.exp(-dt / .5)); sx = clamp(sx + E.ses, -E.rango, E.rango); E.hx += clamp((sx - E.hx) * k1, -E.vmax * dt, E.vmax * dt); E.hz = lerp(E.hz, sz, k1);
    const fR = R.pri ? R.W.z - h0[R.u].z : .2, fL = L.pri ? L.W.z - h0[L.u].z : .2; E.tw = lerp(E.tw, clamp((fR - fL) * 1.1, -.55, .55), k1);
    tmp.set(0, 0, 0); for (const k in lados) { const o = lados[k]; if (!o.pri) continue; const w = Math.max(0, Math.hypot(o.W.x - E.hx, o.W.z - E.hz) - .25); tmp.x += (o.W.x - E.hx) * w; tmp.z += (o.W.z - E.hz) * w; } if (tmp.lengthSq() < 1e-6) tmp.set(0, 0, 1); tmp.y = 0; tmp.normalize(); if (tmp.z < .85) { tmp.z = .85; tmp.normalize(); }       /* se inclina hacia adelante; hacia los lados camina, no se ladea */ dir.lerp(tmp, k1).normalize(); eje.set(dir.z, 0, -dir.x);
    /* primero estira el brazo y solo después se inclina: una dealer no se dobla sobre la mesa en cada carta */
    let lam = busca(.06, .34, .86); if (lam < 0) lam = busca(.34, .56, .94); if (lam < 0) lam = busca(.56, .8, .985); if (lam < 0) lam = .8; if (!hayPri) lam = Math.min(lam, .16); lam = E.lean = lerp(E.lean, lam, 1 - Math.exp(-dt / .12)); const resp = Math.sin(E.t * 1.5 + E.fase); torso(lam + resp * .007);
    /* 3. brazos: hombro, codo y muñeca con límites de persona */
    for (const k in lados) { const o = lados[k], c = o.c; if (!o.pri) { const Lm = (o.a + o.b) * .93, d = pos[o.u].distanceTo(o.W); if (d > Lm) { o.W.sub(pos[o.u]).multiplyScalar(Lm / d).add(pos[o.u]); o.W.y = Math.max(o.W.y, .97); } }
      for (let v = 0; v < 2; v++) { polo.set(o.s * .62, -.72, -.3).applyQuaternion(q1.copy(Dq[I.spine_03]).slerp(q2.identity(), .5)); dosHuesos(pos[o.u], o.W, o.a, o.b, polo, sol); du.copy(sol.E).sub(pos[o.u]).normalize(); df.copy(sol.W).sub(sol.E).normalize(); hin.crossVectors(sol.p, sol.v).normalize();
        base(du, hin, Dq[o.ut]).multiply(o.QuI); tmp2.copy(o.ru).applyQuaternion(Dq[o.cl]); q1.setFromUnitVectors(tmp2, du); Dq[o.u].copy(q1).multiply(Dq[o.cl]); base(df, hin, Dq[o.f]).multiply(o.QfI);
        /* la mano respecto del antebrazo = giro a lo largo del antebrazo (pronación) + doblez de muñeca; cada uno hasta donde da un brazo humano */
        q1.copy(o.mano.q).multiply(q2.copy(Dq[o.f]).invert()); let phi = 2 * Math.atan2(q1.x * df.x + q1.y * df.y + q1.z * df.z, q1.w); while (phi - o.phi > PI) phi -= 2 * PI; while (phi - o.phi < -PI) phi += 2 * PI; o.phi = clamp(phi, -2.6, 2.6);
        qS.copy(q1).multiply(q2.setFromAxisAngle(df, -phi)); if (qS.w < 0) qS.set(-qS.x, -qS.y, -qS.z, -qS.w); const an = 2 * Math.acos(clamp(qS.w, -1, 1)); if (an > DOBLA) qS.slerp(q2.identity(), 1 - DOBLA / an);
        qT.setFromAxisAngle(df, clamp(phi, -GIRO, GIRO)); Dq[o.ft].copy(qT).multiply(Dq[o.f]); Dq[o.h].copy(qS).multiply(Dq[o.ft]); if (v) break; o.mano.recoloca(o.Gs, c.ag, Dq[o.h], o.W); }
      for (const i of o.mano.sub) if (i !== o.h) { Dq[i].copy(Dq[H[i].p]); const l = o.mano.loc[i]; if (l) Dq[i].multiply(l); }
      o.Wr.copy(sol.W); o.falla = o.pri ? sol.W.distanceTo(o.W) : 0; o.miss.copy(sol.W).sub(o.W); E.err = Math.max(E.err * .98, o.falla); }
    /* 4. piernas: los pies se quedan plantados */
    for (const k in lados) { const o = lados[k], otro = lados[k === 'L' ? 'R' : 'L']; if (!o.sk && !otro.sk && Math.abs(E.hx - o.px) > (Math.sign(E.hx - o.px) === o.s ? .07 : .13)) { o.sk = 1e-4; o.pa = o.px; o.pb = E.hx; } let sube = 0; if (o.sk) { o.sk = Math.min(1, o.sk + dt / .24); o.px = lerp(o.pa, o.pb, sm(o.sk)); sube = Math.sin(o.sk * PI) * .04; if (o.sk >= 1) o.sk = 0; }
      sigue(o.ul, I.pelvis); tmp.copy(o.pie); tmp.x += o.px; tmp.y += sube; const dy = pos[o.ul].y - tmp.y, hm = Math.sqrt(Math.max(0, (o.la + o.lb) ** 2 * .995 - dy * dy)), hx = tmp.x - pos[o.ul].x, hz = tmp.z - pos[o.ul].z, hd = Math.hypot(hx, hz); if (hd > hm) { tmp.x = pos[o.ul].x + hx * hm / hd; tmp.z = pos[o.ul].z + hz * hm / hd; }
      dosHuesos(pos[o.ul], tmp, o.la, o.lb, EZ, sol); tmp.copy(sol.E).sub(pos[o.ul]).normalize(); q1.setFromUnitVectors(o.rl, tmp); Dq[o.ul].copy(q1); tmp.copy(sol.W).sub(sol.E).normalize(); tmp2.copy(o.rs).applyQuaternion(Dq[o.ul]); q1.setFromUnitVectors(tmp2, tmp); Dq[o.ll].copy(q1).multiply(Dq[o.ul]); }
    /* 5. cabeza: sigue lo que hace con las manos, o mira al jugador */
    sigue(I.neck_01, I.spine_03); tmp.copy(E.mira).sub(pos[I.neck_01]); tmp.y -= .1; const yaw = clamp(Math.atan2(tmp.x, tmp.z), -1.05, 1.05), pit = clamp(Math.atan2(-tmp.y, Math.hypot(tmp.x, tmp.z)), -.35, .95);
    q1.setFromAxisAngle(EY, yaw); q2.setFromAxisAngle(EX, pit * .85 + Math.sin(E.t * .37) * .015); q1.multiply(q2); E.cab.slerp(q1, 1 - Math.exp(-dt / .16)); Dq[I.head].copy(E.cab); Dq[I.neck_01].copy(Dq[I.spine_03]).slerp(E.cab, .45);
    /* 6. de giros en el mundo a giros de cada hueso (los pies quedan planos: sus huesos no se tocan) */
    for (let i = 0; i < nB; i++) { const p = H[i].p; if (p < 0) B[i].quaternion.copy(Dq[i]); else B[i].quaternion.copy(q1.copy(Dq[p]).invert()).multiply(Dq[i]); } B[I.pelvis].position.copy(pos[I.pelvis]); };

  /* ---------- 3. coreografía ---------- */
  const copia = c => ({ G: c.G.clone(), F: c.F.clone(), N: c.N.clone(), P: Float32Array.from(c.P), ag: c.ag.clone() });
  const aM = (v, out) => out.set(v.x, v.y, v.z + AD);                                  /* de la mesa al modelo */
  /* tramo: { G, F, N (en ejes de la mesa), pose, d: ms, arco, k: fn(e, G) cada cuadro, ini, fin } */
  const ve = (k, t) => new Promise(ok => { const o = lados[k]; o.cola.push({ ...t, ok }); o.ocio = 0; if (!o.act && o.cola.length === 1 && E.ahora) avanza(o, E.ahora); });
  const libre = k => { const o = lados[k]; return !o.act && !o.cola.length; };
  const avanza = (o, now) => { if (!o.act) { const t = o.cola.shift(); if (!t) return; const a = copia(o.c), b = copia(o.c); if (t.G) aM(t.G, b.G); if (t.F) b.F.copy(t.F).normalize(); if (t.N) b.N.copy(t.N).normalize(); if (t.pose) { b.P.set(POSE[t.pose]); b.ag.copy(o.mano.AG[t.pose]); } o.act = { t, a, b, t0: now, d: Math.max(1, (t.d || 1) * (t.casa ? 1 : E.vel())) }; if (t.ini) t.ini(); }
    const A = o.act, k = clamp((now - A.t0) / A.d, 0, 1), e = mj(k), c = o.c, kd = sm(clamp(k * 1.7, 0, 1)); c.G.lerpVectors(A.a.G, A.b.G, e); c.G.y += Math.sin(e * PI) * (A.t.arco || 0); c.F.lerpVectors(A.a.F, A.b.F, e).normalize(); c.N.lerpVectors(A.a.N, A.b.N, e).normalize(); c.ag.lerpVectors(A.a.ag, A.b.ag, kd); for (let i = 0; i < 17; i++) { const r = i < 12 ? Math.floor(i / 3) * .13 : i < 16 ? -.05 : .1, kf = sm(clamp(k * 1.75 - r, 0, 1)); c.P[i] = lerp(A.a.P[i], A.b.P[i], kf); }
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
  Object.assign(E, { lados, paso, ve, libre, espera1: k => libre(k) ? Promise.resolve() : ve(k, { d: 1, ciega: 1 }), rutina, suelta, fase: 0, POSE, AGARRE: lados.R.mano.AG, REPOSO, ZAP, AD, zapato: false, vmax: 9, aguanta: 0, alcance: 1.0, rango: .52, sesgo: .13, espera: .3, vel: () => 1 });
  /* recorta un punto de la mesa a lo que alcanza con la mano (desde donde está parada) */
  E.hasta = (p, r = E.alcance) => { const dx = p.x, dz = p.z + .36, d = Math.hypot(dx, dz); return d <= r ? p.clone() : V(dx * r / d, p.y, dz * r / d - .36); };
  return E; };

/* una dealer en (x, z) mirando hacia r */
LV.dealer2 = (x, z, r, ph) => { const B = H.map(h => { const b = new THREE.Bone(); b.name = h.n; return b; }); H.forEach((h, i) => { const p = h.p < 0 ? [0, 0, 0] : H[h.p].h; B[i].position.set(h.h[0] - p[0], h.h[1] - p[1], h.h[2] - p[2]); if (h.p >= 0) B[h.p].add(B[i]); });
  const m = new THREE.SkinnedMesh(geo(), mats()), raiz = new THREE.Group(); B.forEach((b, i) => { if (H[i].p < 0) m.add(b); }); m.bind(new THREE.Skeleton(B)); m.frustumCulled = false; m.position.z = -(D.adelante || .42); raiz.add(m); raiz.position.set(x, 0, z); raiz.rotation.y = r;
  const ik = creaIK(B); ik.fase = ph; return { raiz, ik, m, tic(t, k, giro, cam, hay) { raiz.visible = !cam || (cam.x - x) ** 2 + (cam.z - z) ** 2 < 900; if (!raiz.visible) return; if (!ik.enJuego && hay) ik.rutina(t); ik.paso(t); } }; };
})();
