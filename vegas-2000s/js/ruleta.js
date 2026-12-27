'use strict';
/* Ruleta americana (0 y 00), como en el Strip de los 2000: tapete con los 38 números y las apuestas de fuera, rueda con el
   orden real de los casilleros, bola que rueda por la pista y cae, y la dealer que gira la rueda, lanza la bola, marca el
   número, recoge las apuestas perdidas y paga las ganadoras con la mano (js/dealer_ik.js).
   Fichas de mentira: aquí no se compra ni se cobra nada.
   Ejes de la mesa (grupo G): +Z se aleja de la rueda, los jugadores están del lado -X y la dealer del lado +X. */
{
const LV = window.LV, PI = Math.PI, TAU = PI * 2, lerp = (a, b, k) => a + (b - a) * k, clamp = (v, a, b) => Math.max(a, Math.min(b, v)), sm = k => k * k * (3 - 2 * k), V3 = (x, y, z) => new THREE.Vector3(x, y, z);
const ORDEN = [0, 28, 9, 26, 30, 11, 7, 20, 32, 17, 5, 22, 34, 15, 3, 24, 36, 13, 1, 37, 27, 10, 25, 29, 12, 8, 19, 31, 18, 6, 21, 33, 16, 4, 23, 35, 14, 2];      /* 37 es el 00 */
const ROJOS = new Set([1, 3, 5, 7, 9, 12, 14, 16, 18, 19, 21, 23, 25, 27, 30, 32, 34, 36]), nom = n => n === 37 ? '00' : String(n), color = n => n === 0 || n === 37 ? 'verde' : ROJOS.has(n) ? 'rojo' : 'negro';
const TINTA = { verde: '#0d7a3e', rojo: '#b3121f', negro: '#17151a' }, PASO = TAU / 38;
/* medidas del tapete (m) */
const YF = .908, XN = -.16, CX = .22, CZ = .12, ZT = 1.44, XD = -.33, XE = -.5, ZC0 = -.16, RW = { x: 0, y: .906, z: -.78 };
const nx = n => XN + ((n - 1) % 3 + .5) * CX, nz = n => (Math.floor((n - 1) / 3) + .5) * CZ;

/* ---------- lugares donde se puede apostar ---------- */
const LUG = []; { const add = (x, z, nums, pago, t, caja) => LUG.push({ id: LUG.length, x, z, nums, pago, t, caja });
  for (let n = 1; n <= 36; n++) add(nx(n), nz(n), [n], 35, nom(n));
  add(XN + .75 * CX, ZC0 / 2, [0], 35, '0'); add(XN + 2.25 * CX, ZC0 / 2, [37], 35, '00'); add(XN + 1.5 * CX, ZC0 / 2, [0, 37], 17, '0 y 00');
  for (let r = 0; r < 12; r++) { const a = r * 3 + 1; for (let c = 0; c < 2; c++) add(XN + (c + 1) * CX, (r + .5) * CZ, [a + c, a + c + 1], 17, `${a + c} y ${a + c + 1}`);
    if (r < 11) for (let c = 0; c < 3; c++) add(XN + (c + .5) * CX, (r + 1) * CZ, [a + c, a + c + 3], 17, `${a + c} y ${a + c + 3}`);
    add(XN, (r + .5) * CZ, [a, a + 1, a + 2], 11, `calle ${a}-${a + 2}`);
    if (r < 11) { for (let c = 0; c < 2; c++) add(XN + (c + 1) * CX, (r + 1) * CZ, [a + c, a + c + 1, a + c + 3, a + c + 4], 8, `cuadro ${a + c}-${a + c + 4}`); add(XN, (r + 1) * CZ, [a, a + 1, a + 2, a + 3, a + 4, a + 5], 5, `línea ${a}-${a + 5}`); } }
  add(XN, 0, [0, 37, 1, 2, 3], 6, 'cinco números');
  for (let c = 0; c < 3; c++) add(XN + (c + .5) * CX, ZT + .07, Array.from({ length: 12 }, (_, i) => i * 3 + 1 + c), 2, 'columna ' + (c + 1), [XN + c * CX, ZT, XN + (c + 1) * CX, ZT + .14]);
  for (let d = 0; d < 3; d++) add((XD + XN) / 2, .24 + .48 * d, Array.from({ length: 12 }, (_, i) => d * 12 + 1 + i), 2, ['1ª docena', '2ª docena', '3ª docena'][d], [XD, .48 * d, XN, .48 * (d + 1)]);
  const todos = Array.from({ length: 36 }, (_, i) => i + 1), F = [['1 a 18', n => n <= 18], ['par', n => n % 2 === 0], ['rojo', n => ROJOS.has(n)], ['negro', n => !ROJOS.has(n)], ['impar', n => n % 2 === 1], ['19 a 36', n => n > 18]];
  F.forEach(([t, f], i) => add((XE + XD) / 2, .12 + .24 * i, todos.filter(f), 1, t, [XE, .24 * i, XD, .24 * (i + 1)])); }
/* de un punto del tapete al lugar de apuesta */
const lugar = (x, z) => { if (x < XE - .02 || x > XN + 3 * CX + .02 || z < ZC0 - .02 || z > ZT + .16) return null; const cajas = LUG.filter(l => l.caja); for (const l of cajas) if (x >= l.caja[0] && x < l.caja[2] && z >= l.caja[1] && z < l.caja[3] && (x < XN - .025 || z > ZT + .02)) return { l, x: clamp(x, l.caja[0] + .03, l.caja[2] - .03), z: clamp(z, l.caja[1] + .03, l.caja[3] - .03) };
  let m = null, md = .075; for (const l of LUG) { if (l.caja) continue; const d = Math.hypot(l.x - x, l.z - z) * (l.nums.length === 1 ? .8 : 1); if (d < md) { md = d; m = l; } } return m && { l: m, x: m.x, z: m.z }; };

/* ---------- el tapete ---------- */
let texT = null;
const tapeteTex = () => { if (texT) return texT; const S = 760, W = 1.08, L = 1.84, x0 = -.54, z0 = -.2, px = v => (v - z0) * S, py = v => (x0 + W - v) * S;      /* en el dibujo: a lo ancho va Z, hacia abajo va -X (así se lee derecho desde el lado del jugador) */
  const c = LV.canvas(Math.round(L * S), Math.round(W * S), g => { g.fillStyle = '#0f7a48'; g.fillRect(0, 0, L * S, W * S); const gr = g.createRadialGradient(L * S / 2, W * S / 2, 50, L * S / 2, W * S / 2, L * S * .6); gr.addColorStop(0, '#ffffff12'); gr.addColorStop(1, '#00000030'); g.fillStyle = gr; g.fillRect(0, 0, L * S, W * S);
    for (let i = 0; i < 26000; i++) { g.fillStyle = Math.random() < .5 ? '#ffffff08' : '#00000010'; g.fillRect(Math.random() * L * S, Math.random() * W * S, 2, 1); }
    const caja = (xa, za, xb, zb, f) => { const X = px(za), Y = py(xb), w = px(zb) - X, h = py(xa) - Y; if (f) { g.fillStyle = f; g.fillRect(X, Y, w, h); } g.strokeStyle = '#f2e7c4'; g.lineWidth = 4; g.strokeRect(X, Y, w, h); return [X + w / 2, Y + h / 2, w, h]; };
    const txt = (t, X, Y, s, col = '#f8f1dc', gira = 0) => { g.save(); g.translate(X, Y); g.rotate(gira); g.fillStyle = col; g.font = `700 ${s}px "Barlow Condensed", "Arial Narrow", sans-serif`; g.textAlign = 'center'; g.textBaseline = 'middle'; g.fillText(t, 0, s * .06); g.restore(); };
    for (let n = 1; n <= 36; n++) { const [X, Y, w, h] = caja(nx(n) - CX / 2, nz(n) - CZ / 2, nx(n) + CX / 2, nz(n) + CZ / 2); g.fillStyle = TINTA[color(n)]; g.beginPath(); g.ellipse(X, Y, w * .40, h * .40, 0, 0, TAU); g.fill(); txt(String(n), X, Y, 58); }
    { const [X, Y] = caja(XN, ZC0, XN + 1.5 * CX, 0, '#0d7a3e'); txt('0', X, Y, 64); const [X2, Y2] = caja(XN + 1.5 * CX, ZC0, XN + 3 * CX, 0, '#0d7a3e'); txt('00', X2, Y2, 64); }
    for (let c2 = 0; c2 < 3; c2++) { const [X, Y] = caja(XN + c2 * CX, ZT, XN + (c2 + 1) * CX, ZT + .14); txt('2 to 1', X, Y, 40, '#f8f1dc', -PI / 2); }
    ['1st 12', '2nd 12', '3rd 12'].forEach((t, d) => { const [X, Y] = caja(XD, .48 * d, XN, .48 * (d + 1)); txt(t, X, Y, 62); });
    ['1 to 18', 'EVEN', '', '', 'ODD', '19 to 36'].forEach((t, i) => { const [X, Y, w, h] = caja(XE, .24 * i, XD, .24 * (i + 1)); if (t) txt(t, X, Y, 50); else { g.fillStyle = i === 2 ? TINTA.rojo : TINTA.negro; g.beginPath(); g.moveTo(X - w * .32, Y); g.lineTo(X, Y - h * .34); g.lineTo(X + w * .32, Y); g.lineTo(X, Y + h * .34); g.closePath(); g.fill(); g.strokeStyle = '#f2e7c4'; g.lineWidth = 3; g.stroke(); } }); });
  texT = new THREE.CanvasTexture(c); texT.colorSpace = THREE.SRGBColorSpace; texT.anisotropy = 16; texT.userData = { W, L, x0, z0 }; return texT; };
const tapete = () => { const t = tapeteTex(), { W, L, x0, z0 } = t.userData, g = new THREE.PlaneGeometry(L, W); g.rotateX(-PI / 2); g.rotateY(-PI / 2); const m = new THREE.Mesh(g, new THREE.MeshBasicMaterial({ map: t, polygonOffset: true, polygonOffsetFactor: 0, polygonOffsetUnits: -3 })); m.material.color.setScalar(.8); m.position.set(x0 + W / 2, YF, z0 + L / 2); return m; };

/* ---------- la rueda ---------- */
let texR = null, MR = null;
const mats = () => { if (MR) return MR; const R = 512;
  texR = new THREE.CanvasTexture(LV.canvas(1024, 1024, g => { g.translate(R, R); const rr = v => v / .275 * R;
    const gr = g.createRadialGradient(0, 0, 0, 0, 0, rr(.175)); gr.addColorStop(0, '#7a3d1a'); gr.addColorStop(.6, '#5a2910'); gr.addColorStop(1, '#3a1a0a'); g.fillStyle = gr; g.beginPath(); g.arc(0, 0, rr(.176), 0, TAU); g.fill();
    for (let i = 0; i < 90; i++) { g.strokeStyle = `rgba(${20 + Math.random() * 60},${10 + Math.random() * 25},0,.25)`; g.lineWidth = 1 + Math.random() * 2; g.beginPath(); g.arc(Math.random() * 60 - 30, Math.random() * 60 - 30, rr(.02 + Math.random() * .15), Math.random() * 6, Math.random() * 6 + 2); g.stroke(); }
    for (let i = 0; i < 38; i++) { const a = i * PASO, n = ORDEN[i], c = TINTA[color(n)]; for (const [r0, r1, k] of [[.176, .226, .72], [.226, .275, 1]]) { g.fillStyle = c; g.globalAlpha = k; g.beginPath(); g.arc(0, 0, rr(r1), a - PASO / 2, a + PASO / 2); g.arc(0, 0, rr(r0), a + PASO / 2, a - PASO / 2, true); g.closePath(); g.fill(); g.globalAlpha = 1; if (k < 1) { g.fillStyle = '#0005'; g.fill(); } }
      g.save(); g.rotate(a); g.translate(rr(.2505), 0); g.rotate(PI / 2); g.fillStyle = '#f6f0dc'; g.font = '700 46px "Barlow Condensed", "Arial Narrow", sans-serif'; g.textAlign = 'center'; g.textBaseline = 'middle'; g.fillText(nom(n), 0, 3); g.restore();
      g.strokeStyle = '#d8c690'; g.lineWidth = 3; g.beginPath(); g.moveTo(Math.cos(a + PASO / 2) * rr(.176), Math.sin(a + PASO / 2) * rr(.176)); g.lineTo(Math.cos(a + PASO / 2) * rr(.275), Math.sin(a + PASO / 2) * rr(.275)); g.stroke(); }
    g.strokeStyle = '#d8c690'; g.lineWidth = 5; for (const r of [.176, .226, .2735]) { g.beginPath(); g.arc(0, 0, rr(r), 0, TAU); g.stroke(); } })); texR.colorSpace = THREE.SRGBColorSpace; texR.anisotropy = 16;
  const veta = new THREE.CanvasTexture(LV.canvas(512, 64, g => { g.fillStyle = '#5c2c12'; g.fillRect(0, 0, 512, 64); for (let i = 0; i < 260; i++) { g.strokeStyle = `rgba(${Math.random() < .5 ? '30,12,2' : '150,84,36'},${.1 + Math.random() * .25})`; g.lineWidth = 1 + Math.random() * 2; const y = Math.random() * 64; g.beginPath(); g.moveTo(0, y); g.bezierCurveTo(170, y + Math.random() * 8 - 4, 340, y + Math.random() * 8 - 4, 512, y); g.stroke(); } })); veta.colorSpace = THREE.SRGBColorSpace; veta.wrapS = veta.wrapT = THREE.RepeatWrapping; veta.repeat.set(6, 1);
  /* la sala no tiene mapa de reflejos: cada material trae su propia luz (como el resto del casino) y el brillo lo ponen las lámparas */
  const W = 0xffffff; MR = { rotor: new THREE.MeshStandardMaterial({ map: texR, roughness: .3, metalness: 0, emissiveMap: texR, emissive: W, emissiveIntensity: .5 }), madera: new THREE.MeshStandardMaterial({ map: veta, roughness: .25, metalness: 0, emissiveMap: veta, emissive: W, emissiveIntensity: .42 }), pista: new THREE.MeshStandardMaterial({ color: 0x6a3418, roughness: .2, emissive: 0x2e1408 }), cromo: new THREE.MeshStandardMaterial({ color: 0xe6e2d6, roughness: .22, metalness: .25, emissive: 0x6c6a62 }), laton: new THREE.MeshStandardMaterial({ color: 0xe2b048, roughness: .25, metalness: .3, emissive: 0x6e4e16 }), bola: new THREE.MeshStandardMaterial({ color: 0xf6f1e4, roughness: .15, emissive: 0x8a8680 }), marca: new THREE.MeshStandardMaterial({ color: 0xe8e2d2, roughness: .08, transparent: true, opacity: .82, emissive: 0x55534c }) }; for (const k in MR) MR[k].side = THREE.DoubleSide; return MR; };
const torno = (pts, m, seg = 64) => new THREE.Mesh(new THREE.LatheGeometry(pts.map(([r, y]) => new THREE.Vector2(r, y)), seg), m);
/* forma de la rueda (alturas sobre su base): cono del centro, casilleros, anillo de números (cae hacia los casilleros), cuenco inclinado
   y pista de la bola pegada a la orilla. La física de la bola usa esta misma forma. */
const RB = .0105, RT = .366, R_CONO = .169, R_CAS = .228, R_ROT = .2755, Y_CAS = .02, Y_SEP = .033, R_ROMBO = .325;
const alto = r => r < R_CONO ? .078 - .2485 * r : r < R_CAS ? Y_CAS : r < R_ROT ? .027 + (r - R_CAS) * .1684 : .036 + (r - R_ROT) * .3535;
const cuesta = r => r < R_CONO ? -.2485 : r < R_CAS ? 0 : r < R_ROT ? .1684 : .3535;
const rueda = () => { const M = mats(), g = new THREE.Group(), rot = new THREE.Group(); g.add(rot);
  g.add(torno([[.27, .01], [R_ROT + .001, alto(R_ROT)], [.368, alto(.368)], [.3745, .074], [.379, .083], [.381, .098]], M.pista), torno([[.381, .098], [.386, .102], [.41, .102], [.418, .094], [.42, 0], [.425, -.06]], M.madera));
  const ROMBOS = []; for (let i = 0; i < 8; i++) { const d = new THREE.Mesh(new THREE.OctahedronGeometry(.011), M.cromo), a = i * TAU / 8 + .2; d.scale.set(i % 2 ? 2.2 : 1, .5, i % 2 ? 1 : 2.2); d.position.set(Math.cos(a) * R_ROMBO, alto(R_ROMBO) + .004, Math.sin(a) * R_ROMBO); d.rotation.y = -a; g.add(d); ROMBOS.push([d.position.x, d.position.z]); }       /* los rombos que desvían la bola */
  const cuerpo = torno([[0, .078], [.04, .0745], [.166, .0368], [R_CONO + .003, Y_CAS], [R_CAS - .0005, Y_CAS], [R_CAS + .0005, .027], [.2745, .035], [R_ROT, .012]], M.rotor), p = cuerpo.geometry.attributes.position, u = cuerpo.geometry.attributes.uv; for (let i = 0; i < p.count; i++) u.setXY(i, .5 + p.getX(i) / .55, .5 - p.getZ(i) / .55); rot.add(cuerpo);
  const fr = new THREE.InstancedMesh(new THREE.BoxGeometry(.054, Y_SEP - Y_CAS, .0022), M.cromo, 38), X = new THREE.Matrix4(), q = new THREE.Quaternion(), e = new THREE.Euler(); for (let i = 0; i < 38; i++) { const a = (i + .5) * PASO; X.compose(V3(Math.cos(a) * .2, (Y_SEP + Y_CAS) / 2, -Math.sin(a) * .2), q.setFromEuler(e.set(0, a, 0)), V3(1, 1, 1)); fr.setMatrixAt(i, X); } rot.add(fr);
  rot.add(torno([[0, .205], [.012, .203], [.017, .188], [.009, .17], [.028, .138], [.011, .118], [.034, .092], [.046, .074]], M.laton, 28)); for (let i = 0; i < 4; i++) { const b = new THREE.Mesh(new THREE.CylinderGeometry(.005, .006, .11, 8), M.laton); b.rotation.z = PI / 2; b.rotation.y = i * PI / 2; b.position.set(Math.cos(i * PI / 2) * .06, .135, -Math.sin(i * PI / 2) * .06); rot.add(b); }
  const bola = new THREE.Mesh(new THREE.SphereGeometry(RB, 18, 12), M.bola); g.add(bola);
  /* Estado. th: giro del rotor (un casillero i queda en el ángulo th + i·PASO); w: su velocidad con signo.
     La bola: 'casilla' (viaja dormida en su casillero), 'mano' (la trae la dealer) o 'fisica' (suelta: r, a, y y sus velocidades). */
  const E = { g, rot, bola, th: Math.random() * 6, w: 1.1, wT: 1.1, dir: 1, fase: 'casilla', i: Math.floor(Math.random() * 38), n: null, oye: null, r: .2, a: 0, y: 0, vr: 0, va: 0, vy: 0, aire: false, t: 0, quieta: 0, celda: null, aviso: false, golpes: 0 };
  const pon = (r, a, y) => bola.position.set(Math.cos(a) * r, y, Math.sin(a) * r), G = 9.81, rnd = () => Math.random();
  /* la dealer empuja el rotor (cada tirada al revés que la anterior) y luego lanza la bola en sentido contrario, pegada a la pista */
  E.impulsa = () => { E.dir = -E.dir; E.wT = E.dir * (2.3 + rnd() * .5); };
  E.lanza = (a0, w0 = 13 + rnd() * 2.5) => { E.fase = 'fisica'; bola.visible = true; E.r = RT; E.a = a0 ?? rnd() * TAU; E.y = alto(RT) + RB; E.vr = 0; E.vy = 0; E.va = -Math.sign(E.wT || 1) * w0; E.aire = false; E.t = 0; E.quieta = 0; E.celda = null; E.aviso = false; E.golpes = 0; E.n = null; };
  const queda = () => { const f = (E.a - E.th) / PASO; E.rq = E.r; E.i = ((Math.round(f) % 38) + 38) % 38; E.fase = 'casilla'; E.n = ORDEN[E.i]; if (E.oye) E.oye('fin', E.n); };
  /* paredes del casillero (su orilla de fuera y el pie del cono) para una bola que va baja */
  const pared = r0 => { if (E.y - RB < .0255) { if (r0 < R_CAS && E.r >= R_CAS) { E.r = R_CAS - .0004; E.vr *= -.3; } if (r0 >= R_CONO && E.r < R_CONO) { E.r = R_CONO; E.vr *= -.3; } } if (E.r < .02) { E.r = .02; E.vr = Math.abs(E.vr); } if (E.r > RT) { E.r = RT; if (E.vr > 0) E.vr *= -.12; } };
  const paso = h => { const w = E.w, r0 = E.r; let enRotor = E.r < R_ROT;
    if (E.aire) { E.vy -= G * h; E.y += E.vy * h; E.r += E.vr * h; E.a += E.va * h; pared(r0); const s = alto(E.r) + RB; if (E.y <= s) { E.y = s; if (E.vy < -.3) { E.vy *= -(.34 + rnd() * .12); if (E.r < R_ROT) E.va = w + (E.va - w) * .7; E.vr *= .8; E.golpes++; if (E.oye) E.oye('toc', -E.vy); } else { E.vy = 0; E.aire = false; } } }
    else { const s = cuesta(E.r), v = Math.hypot(E.vr, E.va * E.r); let ar = -G * s / (1 + s * s) + E.r * E.va * E.va;
      if (enRotor) { /* sobre el rotor: el roce lo va llevando a la velocidad de la rueda */ const vt = (E.va - w) * E.r, dv = (E.r < R_CAS ? .22 : .045) * G * h;       /* en el anillo rueda (casi no la frena); en el casillero sí la agarra */ if (Math.abs(vt) <= dv) E.va = w; else E.va -= Math.sign(vt) * dv / E.r; E.vr *= Math.exp(-h * 2.5); }
      else if (v > 1e-4) { /* en la pista y el cuenco: rodadura y aire */ const k = Math.max(0, 1 - (.11 + .024 * v * v) * h / v); E.vr *= k; E.va *= k; }
      E.vr += ar * h; E.r += E.vr * h; E.a += E.va * h; pared(r0); if (!enRotor && E.r > .05) E.va *= (r0 * r0) / (E.r * E.r);
      const sup = alto(E.r) + RB; if (sup < E.y - .003) E.aire = true; else E.y = sup; }
    /* rombos del cuenco: la bola que les pega sale desviada y brincando */
    if (!enRotor && E.r < R_ROMBO + .03 && E.r > R_ROMBO - .03 && E.y - RB < alto(E.r) + .012) { const bx = Math.cos(E.a) * E.r, bz = Math.sin(E.a) * E.r; for (const [dx, dz] of ROMBOS) { const nx0 = bx - dx, nz0 = bz - dz, d = Math.hypot(nx0, nz0); if (d > .0185 || d < 1e-5) continue; const nx1 = nx0 / d, nz1 = nz0 / d, ca = Math.cos(E.a), sa = Math.sin(E.a), vx = E.vr * ca - E.va * E.r * sa, vz = E.vr * sa + E.va * E.r * ca, vn = vx * nx1 + vz * nz1; if (vn >= 0) continue; const k = (1 + .5 + rnd() * .2) * vn, ux = (vx - k * nx1) * .9, uz = (vz - k * nz1) * .9; E.vr = ux * ca + uz * sa; E.va = (-ux * sa + uz * ca) / E.r; E.vy = .25 + rnd() * .45 + Math.abs(vn) * .25; E.aire = true; E.golpes++; if (E.oye) E.oye('toc', Math.abs(vn)); break; } }
    /* separadores de los casilleros: la bola baja no los cruza, rebota (y a veces brinca al casillero de junto) */
    enRotor = E.r < R_ROT; if (E.r > R_CONO - .004 && E.r < R_CAS + .002 && E.y - RB < Y_SEP - .0015) { const c = Math.floor((E.a - E.th) / PASO + .5); if (E.celda !== null && c !== E.celda) { const wr = E.va - w, lado = c > E.celda ? 1 : -1; E.a = E.th + (E.celda + lado * .5) * PASO - lado * .012; E.va = w - wr * (.35 + rnd() * .3); const imp = Math.abs(wr) * E.r; E.vy = Math.min(1.5, imp * (.22 + rnd() * .5)); if (E.vy > .12) E.aire = true; E.vr += (rnd() - .5) * Math.min(.5, imp * .35); E.golpes++; if (E.oye) E.oye('toc', imp); } else E.celda = c; } else E.celda = null;
    /* ¿ya se quedó quieta dentro de un casillero? */
    if (!E.aire && E.r < R_CAS && E.r >= R_CONO && Math.abs(E.va - w) < .3 && Math.abs(E.vr) < .12) { E.quieta += h; if (E.quieta > .35) queda(); } else if (E.aire || E.r >= R_CAS) E.quieta = 0; };
  E.tic = dt => { dt = Math.min(dt, .05); E.w = lerp(E.w, E.wT, 1 - Math.exp(-dt / .5)); E.wT *= Math.exp(-dt / 140); if (Math.abs(E.wT) < .8) E.wT = Math.sign(E.wT || 1) * .8; E.th += E.w * dt; rot.rotation.y = -E.th;
    if (E.fase === 'casilla') { E.rq = lerp(E.rq ?? .2, clamp(.2 + (E.w * E.w - 1.2) * .012, .19, R_CAS - .012), 1 - Math.exp(-dt / .4)); pon(E.rq, E.th + E.i * PASO, Y_CAS + RB); }
    else if (E.fase === 'fisica') { const n = Math.max(1, Math.ceil(dt / (1 / 600))), h = dt / n, th0 = E.th - E.w * dt; for (let k = 0; k < n && E.fase === 'fisica'; k++) { E.th = th0 + E.w * h * (k + 1); paso(h); } E.th = th0 + E.w * dt; E.t += dt;
      if (!E.aviso && E.r > RT - .002 && Math.abs(E.va) < 4.5) { E.aviso = true; if (E.oye) E.oye('cae'); }               /* le quedan un par de vueltas: "no va más" */
      if (E.fase === 'fisica') { if (E.t > 45) queda(); else pon(E.r, E.a, E.y); } } };
  E.tic(0); return E; };

/* ---------- lo que se monta en cada mesa de ruleta de la sala (lo llama casino.js) ---------- */
const XC = .40, ZC = -.12;                      /* dónde queda el "frente" de la dealer en ejes de la mesa: ella está parada medio metro atrás, del lado +X */
const monta = (x, z, r) => { const G = new THREE.Group(); G.position.set(x, 0, z); G.rotation.y = r; const W = rueda(); W.g.position.set(RW.x, RW.y, RW.z); G.add(W.g, tapete());
  /* la banca de la dealer: pilas de fichas junto a la rueda */
  const m = { G, W, x, z, r, hd: null, jugando: false, prox: 6 + Math.random() * 10, dealer: [x + Math.cos(r) * XC + Math.sin(r) * ZC, z - Math.sin(r) * XC + Math.cos(r) * ZC, r - PI / 2] };
  /* sin jugador sentado, la mesa sigue viva: la dealer lanza la bola cada tanto */
  m.tic = (dt, t) => { W.tic(dt); if (m.jugando) return; m.prox -= dt; if (m.prox < 0 && W.fase === 'casilla') { m.prox = 24 + Math.random() * 16; if (m.hd && m.hd.ik) gira(m, m.hd.ik, null); else { W.impulsa(); W.lanza(); } } };
  return m; };
/* de ejes de la mesa a los de la dealer (su izquierda es +Z de la mesa; hacia adelante es -X) */
const aK = (x, y, z) => V3(z - ZC, y, XC - x);
/* cada movimiento de la mano dura según lo lejos que va (así el cuerpo alcanza a caminar con ella) */
const irA = (K, o) => { if (o.G) { const d = K._u ? o.G.distanceTo(K._u) : .5; o.d = Math.max(o.d || 0, 200 + d * 820); K._u = o.G.clone(); } return K.ve('R', o); };
/* la dealer gira la rueda y lanza la bola */
const gira = (m, K, son) => { const W = m.W, c = RW, y = c.y, N = V3(0, -1, 0), d = -W.dir; K.zapato = false;                 /* d: hacia dónde va a girar el rotor en esta tirada */
  /* 1. saca la bola del casillero donde quedó, con la rueda andando */
  const pb = aK(c.x + .2, y + Y_CAS + .012, c.z); irA(K, { G: pb.clone().setY(pb.y + .06), F: V3(-1, -.45, 0), N, pose: 'pinzaA', d: 480, arco: .05 }); irA(K, { G: pb, pose: 'pinza', d: 130, fin: () => { W.fase = 'mano'; W.bola.visible = false; } }); irA(K, { G: pb.clone().setY(pb.y + .09), pose: 'pinza', d: 150 });
  /* 2. con la otra mano toma la cruceta y empuja el rotor: cada tirada al revés que la anterior */
  const p1 = aK(c.x + .1, y + .15, c.z - .1 * d), p2 = aK(c.x + .1, y + .15, c.z + .12 * d), F1 = V3(-.8, -.3, d * .4);
  K.ve('L', { G: p1.clone().setY(p1.y + .05), F: F1, N, pose: 'fichasA', d: 520, arco: .05 }); K.ve('L', { G: p1, pose: 'fichas', d: 110 }); K.ve('L', { G: p2, F: V3(-.8, -.3, -d * .3), pose: 'fichas', d: 230, ini: () => W.impulsa() }); const emp = K.ve('L', { G: p2.clone().add(V3(0, .07, -.08)), pose: 'suelta', d: 170 });
  /* 3. lanza la bola contra el giro, pegada a la pista, con un golpe de dedos */
  const b1 = aK(c.x + .345, y + .095, c.z + .11 * d), b2 = aK(c.x + .362, y + .09, c.z - .07 * d);
  return emp.then(() => irA(K, { G: b1, F: V3(-.9, -.35, -d * .3), N, pose: 'pinza', d: 300, arco: .03 })).then(() => irA(K, { G: b2, F: V3(-.9, -.3, d * .35), pose: 'pinza', d: 150 })).then(() => { W.lanza(Math.atan2(-.07 * d, .362)); if (son) son('carta'); return irA(K, { G: b2.clone().add(V3(.02, .07, -.07)), pose: 'suelta', d: 180 }); }); };

/* ---------- jugar: te sientas, apuestas tocando el tapete y la dealer gira ---------- */
let ACT = null;
const juega = (room, m) => { const kit = LV.kit; if (ACT || LV.ride || !kit) return; const { el, J, guarda, num, pila, cambio, Dealer } = kit, P = LV.player, cam = LV.cam, j = J(), G = m.G, K = m.hd && m.hd.ik, W = m.W, FIN = {};
  const M = ACT = { viva: true, fase: 'apuesta', ap: {}, ms: {}, den: 5, hist: [], txt: '' }, T = ms => new Promise((ok, no) => setTimeout(() => M.viva ? ok() : no(FIN), ms)), son = n => { if (LV.audio) LV.audio.fx(n); };
  const gA = new THREE.Group(), gN = new THREE.Group(); G.add(gA, gN); m.jugando = true; if (K) { K.suelta(); K.enJuego = true; }
  const D = Dealer ? Dealer(room.id, LV.ui.year, { x: m.x, z: m.z }, true) : { n: 'Dealer' };
  /* asiento: el banco de en medio, del lado de los jugadores */
  const loc = (x, z) => { const p = V3(x, 0, z).applyMatrix4(G.matrixWorld); return [p.x, p.z]; }; G.updateMatrixWorld(true);
  const [sx, sz] = loc(-1.22, .85), [ox, oz] = loc(-1.9, .85), y0 = P.y, yawM = Math.atan2(-(loc(0, .85)[0] - sx), -(loc(0, .85)[1] - sz)), wrap = a => Math.atan2(Math.sin(a), Math.cos(a));
  const S = { x: sx, y: y0 + 1.42 - 1.68, z: sz, yaw: yawM, pitch: -.52 }, lock0 = LV.noLock, fov0 = cam.fov, near0 = cam.near, FOV = 62; LV.noLock = true; cam.near = .07; if (document.pointerLockElement && document.exitPointerLock) document.exitPointerLock(); son('silla');
  const cerca = room.crowd ? room.crowd.list.filter(p => !p.hide && p.mode !== 'anda' && Math.hypot(p.x - sx, p.z - sz) < 1.7) : []; for (const p of cerca) p.hide = true;
  /* letreros y botones */
  const hud = el('div'), voz = el('div', 'voz'), res = el('div', 'tot'), barra = el('div', 'barra'), B = (t, c, f, k) => { const b = el('button', c, t); if (k) b.append(el('kbd', '', k)); b.onclick = f; return b; }, cta = t => { const d = el('div', 'cta'), s = el('small', '', t), b = el('b', '', '0'); d.append(s, b); return [d, s, b]; };
  hud.id = 'mesa'; voz.setAttribute('role', 'status'); res.hidden = true; const [c1, , n1] = cta('Tus fichas'), [c2, , n2] = cta('Apostado'), [c3, , n3] = cta('Últimos'), gA2 = el('div', 'gr');
  const habla = t => { M.txt = t; voz.replaceChildren(el('b', '', (D.n || 'Dealer') + ', dealer'), t); }, total = () => Object.values(M.ap).reduce((a, b) => a + b.v, 0);
  const bF = [5, 25, 100].map(v => { const b = B(String(v), 'fi', () => { M.den = v; pinta(); }); b.style.background = kit.FICHAS.find(f => f[0] === v)[1]; b.setAttribute('aria-label', 'Apostar con fichas de ' + v); return b; });
  const bQ = B('Quitar', 'b', () => { if (M.fase !== 'apuesta') return; j.f += total(); M.ap = {}; pinta(); }), bG = B('Girar', 'b go', () => ronda().catch(e => { if (e !== FIN) console.error(e); }), 'Espacio'), bL = B('Levantarme', 'b', () => levanta(), 'Esc');
  gA2.append(...bF, bQ, bG); barra.append(c1, c2, c3, gA2, bL); hud.append(voz, res, barra); document.body.append(hud); document.body.classList.add('sentado');
  const dibuja = () => { for (const o of [...gA.children]) { gA.remove(o); o.traverse(q => q.geometry && q.geometry.dispose()); } M.ms = {}; for (const id in M.ap) { const a = M.ap[id]; let y = YF + .001; M.ms[id] = []; for (const [d, n] of cambio(a.v, [100, 25, 5])) { const s = pila(d, n); s.position.set(a.x, y + s.userData.h / 2, a.z); y += s.userData.h; gA.add(s); M.ms[id].push(s); } } };
  const pinta = () => { const ap = M.fase === 'apuesta', ab = ap || M.fase === 'gira', t = total(); n1.textContent = num(j.f); n2.textContent = num(t); n3.textContent = M.hist.slice(-6).map(nom).join(' · ') || '—'; bF.forEach((b, i) => { b.disabled = !ab || j.f < [5, 25, 100][i]; b.style.outline = [5, 25, 100][i] === M.den ? '3px solid #fff6e6' : ''; }); bQ.disabled = !ap || !t; bG.disabled = !ap || !t; bL.disabled = !ap; dibuja(); };
  /* tocar el tapete: pone fichas del valor elegido */
  const ray = new THREE.Raycaster(), ndc = new THREE.Vector2(), pl = new THREE.Plane(), hit = new THREE.Vector3(), cv = LV.renderer.domElement; let abajo = null;
  const toca = e => { if (!M.viva || M.fase !== 'apuesta' && M.fase !== 'gira' || !abajo || Math.hypot(e.clientX - abajo.x, e.clientY - abajo.y) > 9) return; const r = cv.getBoundingClientRect(); ndc.set((e.clientX - r.left) / r.width * 2 - 1, -(e.clientY - r.top) / r.height * 2 + 1); ray.setFromCamera(ndc, cam); pl.setFromNormalAndCoplanarPoint(V3(0, 1, 0), V3(0, YF, 0).applyMatrix4(G.matrixWorld)); if (!ray.ray.intersectPlane(pl, hit)) return; G.worldToLocal(hit); pone(hit.x, hit.z); };
  const pone = (x, z) => { const q = lugar(x, z); if (!q || M.fase !== 'apuesta' && M.fase !== 'gira') return false; if (j.f < M.den) { habla('No te alcanza para esa ficha.'); return false; } const a = M.ap[q.l.id] || (M.ap[q.l.id] = { l: q.l, v: 0, x: q.x, z: q.z }); if (a.v + M.den > (q.l.pago >= 5 ? 100 : 500)) { habla(`El máximo ahí es ${q.l.pago >= 5 ? 100 : 500}.`); return false; } a.v += M.den; j.f -= M.den; son('ficha'); habla(`${num(a.v)} a ${q.l.t}. Paga ${q.l.pago} a 1.`); pinta(); return true; };
  const pd = e => { abajo = { x: e.clientX, y: e.clientY }; }; cv.addEventListener('pointerdown', pd); cv.addEventListener('pointerup', toca);
  /* los vecinos también apuestan (decoración): fichas de color de mesa */
  const vecinos = () => { for (const o of [...gN.children]) gN.remove(o); const n = 3 + Math.floor(Math.random() * 6); for (let i = 0; i < n; i++) { const l = LUG[Math.floor(Math.random() * LUG.length)], s = pila([5, 25, 2.5][i % 3], 1 + Math.floor(Math.random() * 4)); s.position.set((l.caja ? (l.caja[0] + l.caja[2]) / 2 : l.x) + (Math.random() - .5) * .03, YF + .001 + s.userData.h / 2, (l.caja ? lerp(l.caja[1], l.caja[3], .25 + Math.random() * .5) : l.z) + (Math.random() - .5) * .03); s.userData.l = l; gN.add(s); } };
  /* la ronda */
  const marca = new THREE.Mesh(new THREE.CylinderGeometry(.016, .02, .055, 16), mats().marca); marca.visible = false; G.add(marca);
  const espera = () => new Promise((ok, no) => { W.oye = (q, n) => { if (!M.viva) { no(FIN); return; } if (q === 'toc') { const t = performance.now(); if (t - (M.tToc || 0) > 45) { M.tToc = t; son('bola'); } } else if (q === 'cae') { /* a la bola le quedan un par de vueltas: cierra las apuestas pasando la mano sobre el tapete, y tú te paras a verla caer */ habla('No va más.'); M.fase = 'cerrado'; M.mira = 1; pinta(); if (K) { const a = aK(.12, YF + .13, .15), b = aK(.1, YF + .11, .8); K.ve('R', { G: a, F: V3(0, -.1, 1), N: V3(0, -1, 0), pose: 'plano', d: 420, arco: .05 }); K.ve('R', { G: b, F: V3(.3, -.1, 1), pose: 'plano', d: 620, arco: .02 }); } } else { W.oye = null; ok(n); } }; });
  const alcance = (x, z) => { const k = aK(x, 0, z), lim = .5; return k.z <= lim ? [x, z] : [XC - lim, z]; };
  const ronda = async () => { if (M.fase !== 'apuesta' || !total()) return; M.fase = 'gira'; marca.visible = false; res.hidden = true; vecinos(); pinta(); habla('Hagan sus apuestas.'); M.mira = 0;
    const cae = espera(); if (K) await gira(m, K, son); else { W.impulsa(); W.lanza(); } if (M.fase === 'gira') habla('Bola en juego. Todavía puedes apostar.');
    const n = await cae; M.hist.push(n); res.textContent = nom(n) + ' ' + color(n); res.style.background = TINTA[color(n)]; res.hidden = false; habla(`${nom(n)}, ${color(n)}${n && n !== 37 ? (n % 2 ? ', impar' : ', par') : ''}.`); son('ficha'); await T(1100); M.mira = 0; await T(500);
    /* marca el número */
    const pn = n === 0 ? [XN + .75 * CX, ZC0 / 2] : n === 37 ? [XN + 2.25 * CX, ZC0 / 2] : [nx(n), nz(n)], ym = YF + .028;
    if (K) { const [ax, az] = alcance(pn[0], pn[1]), a = aK(XC + .12, ym + .03, ZC - .25), b = aK(ax, ym + .03, az); marca.position.set(XC + .12, ym, ZC - .25); marca.visible = true; irA(K, { G: a.clone().setY(a.y + .04), F: V3(0, -.4, 1), N: V3(0, -1, 0), pose: 'pinzaA', d: 420, arco: .04 }); irA(K, { G: a, pose: 'pinza', d: 100 });
      await irA(K, { G: b, F: V3(b.x * .5, -.35, b.z + .6), pose: 'pinza', d: 620, arco: .08, k: (e, g) => marca.position.set(XC - g.z, g.y - .03, g.x + ZC) }); marca.position.set(pn[0], ym, pn[1]); irA(K, { G: b.clone().add(V3(0, .05, -.05)), pose: 'suelta', d: 160 }); }
    else { marca.position.set(pn[0], ym, pn[1]); marca.visible = true; } await T(350);
    /* cuentas */
    let gana = 0, vuelve = 0; const pierden = [], ganan = []; for (const id in M.ap) { const a = M.ap[id]; if (a.l.nums.includes(n)) { gana += a.v * a.l.pago; vuelve += a.v; ganan.push(a); } else pierden.push(...M.ms[id]); } for (const s of [...gN.children]) if (!s.userData.l.nums.includes(n)) pierden.push(s);
    /* recoge lo perdido: pasa la mano y lo arrastra a la banca */
    if (pierden.length) { for (const s of pierden) if (s.parent !== G) G.attach(s); son('fichas'); if (K) { const todas = [], sigue = (e, g) => { const gx = XC - g.z, gz = g.x + ZC; for (const s of todas) { s.position.x = lerp(s.position.x, gx - .03, .2); s.position.z = lerp(s.position.z, gz, .2); } };
        const zs = [...new Set(pierden.map(s => Math.round(s.position.z / .36)))].sort((a, b) => b - a); for (const q of zs) { const gr = pierden.filter(s => Math.round(s.position.z / .36) === q), cx = Math.max(...gr.map(s => s.position.x)), [ax, az] = alcance(Math.min(cx, .2), q * .36); await irA(K, { G: aK(ax - .04, YF + .03, az), F: V3(0, -.2, 1), N: V3(0, -1, 0), pose: 'barre', d: 520, arco: .05, k: sigue }); todas.push(...gr); }
        await irA(K, { G: aK(XC + .05, YF + .04, ZC - .32), F: V3(-.4, -.2, 1), pose: 'barre', d: 620, arco: .03, k: sigue }); irA(K, { pose: 'relax', d: 120 }); }
      else await T(500); for (const s of pierden) { if (s.parent) s.parent.remove(s); } for (const id in M.ap) if (!M.ap[id].l.nums.includes(n)) delete M.ap[id]; M.ms = {}; }
    /* paga lo ganado */
    j.manos++; if (gana) { j.gan++; son('gana'); habla(`${nom(n)}. Te pago ${num(gana)}.`); for (const a of ganan) { const ms = []; let y = YF + .001; for (const [d, c] of cambio(Math.min(a.v * a.l.pago, 1500), [500, 100, 25, 5])) { const s = pila(d, c); s.position.set(a.x + .045, y + s.userData.h / 2, a.z); y += s.userData.h; G.add(s); ms.push(s); }
        if (K) { const top = y + .004, b0 = aK(XC + .08, top + .03, ZC - .4), [ax, az] = alcance(a.x + .045, a.z), fin = ms.map(s => s.position.clone()); for (const s of ms) { s.userData.oy = s.position.y - top; s.visible = false; }
          irA(K, { G: b0.clone().setY(b0.y + .04), F: V3(-.3, -.3, 1), N: V3(0, -1, -.1), pose: 'fichasA', d: 420, arco: .04 }); irA(K, { G: b0, pose: 'fichas', d: 110, fin: () => ms.forEach(s => { s.visible = true; }) });
          await irA(K, { G: aK(ax, top, az), F: V3((az - ZC) * .5, -.3, 1), pose: 'fichas', d: 640, arco: .07, k: (e, g) => ms.forEach(s => s.position.set(XC - g.z, g.y + s.userData.oy, g.x + ZC)) }); ms.forEach((s, i) => s.position.copy(fin[i])); son('ficha'); irA(K, { G: aK(ax, top + .04, az).add(V3(0, 0, -.04)), pose: 'suelta', d: 140 }); }
        M.pag = (M.pag || []).concat(ms); } await T(1400); j.f += gana + vuelve; for (const s of M.pag || []) if (s.parent) s.parent.remove(s); M.pag = []; M.ap = {}; }
    else { son('pierde'); habla(`${nom(n)}, ${color(n)}. Esta vez no cayó.`); await T(700); M.ap = {}; }
    j.ult = j.f; guarda(); M.fase = 'apuesta'; pinta(); };
  /* sentarte, mirar y levantarte */
  const v = new THREE.Vector3(), inv = new THREE.Matrix4(), pos = (nd, x, y, z, ax, ay) => { v.set(x, y, z).applyMatrix4(G.matrixWorld).applyMatrix4(inv).applyMatrix4(cam.projectionMatrix); const ok = v.z < 1 && Math.abs(v.x) < 1.3; nd.style.visibility = ok ? '' : 'hidden'; if (!ok) return; let px = (v.x * .5 + .5) * innerWidth, py = (-v.y * .5 + .5) * innerHeight; if (nd === voz) { px = clamp(px, 10, Math.max(10, innerWidth - nd.offsetWidth - 10)); py = clamp(py, nd.offsetHeight * .7 + 66, innerHeight - 190); } nd.style.transform = `translate(${Math.round(px)}px,${Math.round(py)}px) translate(${ax}%,${ay}%)`; };
  const ojo = new THREE.Vector3(), rot = () => { if (!M.viva) return; inv.copy(cam.matrixWorld).invert(); pos(voz, XC + .35, 1.72, ZC, -50, -70); if (!res.hidden) pos(res, RW.x, RW.y + .3, RW.z, -50, -50); if (K) { const o = G.worldToLocal(ojo.copy(cam.position)); K.ojo = aK(o.x, o.y, o.z); } }, anims = room.casino && room.casino.anims; if (anims) anims.push(rot);
  const [wx, wz] = loc(-.74, -.4), [rx, rz] = loc(RW.x, RW.z), Sw = { x: wx, y: y0 + 1.62 - 1.68, z: wz, yaw: Math.atan2(-(rx - wx), -(rz - wz)), pitch: -Math.atan2(1.62 - RW.y - .04, Math.hypot(rx - wx, rz - wz)) };
  const R = { fase: 'sienta', k: 0, a: { x: P.x, y: P.y, z: P.z, yaw: S.yaw + wrap(P.yaw - S.yaw), pitch: P.pitch }, b: S, f: [fov0, FOV], spot: () => null, step(dt, P) { P.vy = 0; P.ground = true; P.mv = 0;
    if (R.fase !== 'mesa') { R.k = Math.min(1, R.k + dt / .65); const e = sm(R.k), a = R.a, b = R.b; P.x = lerp(a.x, b.x, e); P.y = lerp(a.y, b.y, e); P.z = lerp(a.z, b.z, e); P.yaw = lerp(a.yaw, b.yaw, e); P.pitch = lerp(a.pitch, b.pitch, e); cam.fov = lerp(R.f[0], R.f[1], e); cam.updateProjectionMatrix(); if (R.k === 1) { if (R.fase === 'sienta') R.fase = 'mesa'; else { cierra(false); return; } } }
    else { /* mientras la bola rueda te paras a verla junto a la rueda, como hace la gente; al caer regresas a tu banco */
      M.mk = lerp(M.mk || 0, M.mira ? 1 : 0, 1 - Math.exp(-dt / .38)); const e = sm(clamp(M.mk * 1.02, 0, 1)); P.x = lerp(S.x, Sw.x, e); P.y = lerp(S.y, Sw.y, e); P.z = lerp(S.z, Sw.z, e);
      if (e > .003) { P.yaw = S.yaw + wrap(Sw.yaw - S.yaw) * e; P.pitch = lerp(S.pitch, Sw.pitch, e); } else { P.yaw = clamp(S.yaw + wrap(P.yaw - S.yaw), S.yaw - 1.5, S.yaw + 1.5); P.pitch = clamp(P.pitch, -1.25, .5); } } } };
  const levanta = M.levanta = () => { if (!M.viva || R.fase !== 'mesa' || M.fase !== 'apuesta') return; j.f += total(); M.ap = {}; R.a = { x: P.x, y: P.y, z: P.z, yaw: P.yaw, pitch: P.pitch }; R.b = { x: ox, y: y0, z: oz, yaw: P.yaw, pitch: 0 }; R.f = [FOV, fov0]; R.k = 0; R.fase = 'para'; hud.hidden = true; };
  const tecla = e => { if (!M.viva || document.body.classList.contains('modal')) return; if (e.code === 'Escape') levanta(); else if ((e.code === 'Space' || e.code === 'Enter') && !(e.target && e.target.tagName === 'BUTTON')) { e.preventDefault(); bG.click(); } };
  const perro = setInterval(() => { if (LV.ride !== R || LV.world !== room) cierra(true); }, 250);
  const cierra = M.cierra = forz => { if (!M.viva) return; M.viva = false; clearInterval(perro); removeEventListener('keydown', tecla); cv.removeEventListener('pointerdown', pd); cv.removeEventListener('pointerup', toca); hud.remove(); document.body.classList.remove('sentado'); LV.noLock = lock0; cam.fov = fov0; cam.near = near0; cam.updateProjectionMatrix(); if (forz) j.f += total(); guarda(); for (const p of cerca) p.hide = false; if (anims && anims.includes(rot)) anims.splice(anims.indexOf(rot), 1); G.remove(gA, gN, marca); W.oye = null; m.jugando = false; if (K) { K.suelta(); K.enJuego = false; } ACT = null; if (LV.ride === R) LV.ride = null; };
  addEventListener('keydown', tecla); LV.ride = R; habla('Bienvenido a la ruleta. Elige el valor de tu ficha y toca el tapete donde quieras apostar.'); pinta(); Object.assign(M, { pone, ronda, lugar, W }); };
LV.ruleta = { monta, juega, rueda, tapete, LUG, ORDEN, lugar, get mesa() { return ACT; } };
}
