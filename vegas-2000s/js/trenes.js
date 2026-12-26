'use strict';
/* Trenes del Strip en los años 2000, sobre su trazo real:
   - Monorriel de Las Vegas: MGM Grand–Sahara, siete estaciones, abrió el 15 de julio de 2004. De 1995 a enero de 2003
     corrió solo el tramo MGM Grand–Bally's, con dos trenes Mark IV que venían de Walt Disney World.
   - Tranvía de Mandalay Bay (9 de abril de 1999): Mandalay Bay–Luxor–Excalibur, gratis.
   - Tranvía Mirage–Treasure Island (1993) y tranvía Bellagio–Monte Carlo (1998), gratis.
   Te subes al pie de cada estación, eliges parada y viajas sentado junto a la ventana. */
{
const LV = window.LV, G = LV.mats.glow, GL = LV.mats.glass, PT = LV.mats.paint, S = LV.mats.solid, PI = Math.PI, BC = '"Barlow Condensed"';
const ease = u => u * u * (3 - 2 * u), PARA = 12;
// vidrio de los coches: casi transparente, para que el viaje se vea limpio desde adentro
const VID = new THREE.MeshStandardMaterial({ vertexColors: true, transparent: true, opacity: .14, side: THREE.DoubleSide, depthWrite: false, roughness: .05, metalness: .5 });

const DEF = () => [
  { id: 'mono', n: 'Monorriel de Las Vegas', xz: window.CIUDAD.mono, h: 9, vel: 20, gap: 1.9, tipo: 'viga', corte: 1480,
    est: [[45, 'MGM Grand'], [1440, "Bally's y Paris"], [1808, 'Flamingo y Caesars Palace'], [2150, "Harrah's e Imperial Palace"], [4080, 'Centro de Convenciones'], [4985, 'Las Vegas Hilton'], [5945, 'Sahara']],
    fase: y => y >= 2004 ? { n: 7, via: 1 } : y === 2003 ? { n: 0, via: 1, cerrado: 'En 2003 la vía nueva ya está tendida y los trenes andan en pruebas, sin pasajeros. El monorriel abre el 15 de julio de 2004.' } : { n: 2, via: 0, viejo: 1 },
    txt: y => y >= 2004 ? 'Siete estaciones del MGM Grand al Sahara, por detrás de los hoteles del lado este. Abrió el 15 de julio de 2004.' : "Es el monorriel original del MGM Grand a Bally's, de 1995: dos trenes Mark IV que antes corrieron en Walt Disney World. Cerró en enero de 2003 para alargar la línea hasta el Sahara.",
    flotas: { nuevo: { n: 4, lc: 9.6, w: 2.9, c: [[0xf2f2f4, 0x1c1c22], [0xd8262c, 0xffffff], [0x1f6ab8, 0xffffff], [0xf2b21c, 0x1c1c22]] }, viejo: { n: 5, lc: 7.4, w: 2.7, c: [[0xf4f4f0, 0xc8202c], [0xf4f4f0, 0x6a3aa0]] } } },
  { id: 'mand', n: 'Tranvía de Mandalay Bay', sl: [[1240, -58], [1300, -58], [1500, -58], [1700, -56], [1880, -52], [1954, -50]], h: 7.2, vel: 9, gap: 1.8, tipo: 'cercha',
    est: [[1260, -58, 'Mandalay Bay'], [1532, -58, 'Luxor'], [1934, -50, 'Excalibur']], fase: () => ({ n: 3, via: 1 }),
    txt: () => 'Gratis, sin conductor y tirado por cable. Une Mandalay Bay, Luxor y Excalibur desde el 9 de abril de 1999; son 838 metros de vía elevada frente a los tres hoteles.',
    flotas: { nuevo: { n: 5, lc: 5.2, w: 2.5, c: [[0xf4f4f0, 0x2a5aa8]] } } },
  { id: 'mir', n: 'Tranvía Mirage–Treasure Island', sl: [[4438, -163], [4500, -172], [4545, -192], [4600, -172], [4662, -140]], h: 6.6, vel: 7, gap: 0, tipo: 'losa',
    est: [[4452, -165, 'The Mirage'], [4650, -146, 'Treasure Island']], fase: () => ({ n: 2, via: 1 }),
    txt: () => 'Un solo tren de dos coches que va y viene por una vía elevada de unos 300 metros entre el Mirage y Treasure Island. Abrió en 1993 junto con Treasure Island y es gratis.',
    flotas: { nuevo: { n: 2, lc: 6, w: 2.5, c: [[0xf2efe6, 0x0c7c80]] } } },
  { id: 'bel', n: 'Tranvía Bellagio–Monte Carlo', sl: [[2634, -223], [2760, -232], [2900, -238], [3060, -246], [3200, -252]], h: 7, vel: 9, gap: 1.8, tipo: 'losa',
    est: [[2650, -224, 'Monte Carlo'], [3184, -251, 'Bellagio']],
    fase: y => y <= 2003 || y === 2005 || y === 2006 ? { n: 2, via: 1 } : y === 2004 ? { n: 0, via: 1, cerrado: 'En 2004 el tranvía está parado por la obra de la torre Spa del Bellagio. Vuelve a correr en 2005.' } : { n: 0, via: -1 },
    txt: () => 'Gratis, abrió con el Bellagio en 1998 y corre por detrás del Boardwalk. Paró por obras a mediados de la década y en 2009 lo reemplazó el tranvía de CityCenter.',
    flotas: { nuevo: { n: 3, lc: 6, w: 2.5, c: [[0xf0ead8, 0x7a5a2a]] } } }
];

/* un coche: faldón, piso, bancas, ventanas corridas, techo y, si va en la punta, morro redondo */
const coche = (L, w, c1, c2, punta, viga) => { const k = new LV.Kit(), hw = w / 2, f = .35, y0 = viga ? -1 : .1;
  k.box(PT, 0, y0, 0, w, f - y0, L, c1); k.box(PT, 0, f, 0, w - .16, .02, L - .1, 0x34363e);
  for (const e of [-1, 1]) { k.box(PT, e * (hw - .04), f, 0, .08, .85, L, c1); k.box(PT, e * (hw + .006), f + .5, 0, .02, .26, L, c2); k.box(PT, e * (hw + .006), y0 + .05, 0, .02, .18, L, c2);
    k.box(VID, e * (hw - .03), f + .85, 0, .02, 1.1, L - .2, 0x9fb6c4); const n = Math.max(2, Math.round(L / 1.7)); for (let i = 0; i <= n; i++) k.box(PT, e * (hw - .04), f + .85, -L / 2 + .07 + (L - .14) * i / n, .09, 1.1, .12, i === 0 || i === n ? c1 : 0x2c2e34);
    for (const z of [-1, 1]) { k.box(PT, e * (hw - .36), f, z * (L * .27), .5, .42, L * .34, 0x2a4a8a); k.box(PT, e * (hw - .12), f + .42, z * (L * .27), .08, .42, L * .34, 0x2a4a8a); } }
  k.box(PT, 0, f + 1.95, 0, w, .3, L, 0xf4f4f4); k.box(PT, 0, f + 2.25, 0, w * .5, .22, L * .5, 0xd8d8dc); k.box(G, 0, f + 1.91, 0, .22, .03, L * .8, 0xfff0d8, { k: .9 });
  for (const z of [-1, 1]) { if (punta === z) { k.cyl(PT, 0, y0, z * L / 2, hw, hw, f + .85 - y0, c1, { seg: 18 }); k.cyl(VID, 0, f + .85, z * L / 2, hw - .03, hw - .12, 1.1, 0x9fb6c4, { seg: 18 }); k.cyl(PT, 0, f + 1.95, z * L / 2, hw - .1, hw - .3, .3, 0xf4f4f4, { seg: 18 }); k.cyl(G, 0, f + .1, z * (L / 2 + hw - .25), .16, .16, .2, z > 0 ? 0xfff4d0 : 0xff3020, { seg: 8, k: 1.4 }); }
    else { k.box(PT, 0, f, z * (L / 2 + .2), w * .66, 1.9, .42, 0x1c1c20); for (const e of [-1, 1]) k.box(PT, e * (hw - .3), f, z * (L / 2 - .04), .6, 1.95, .08, c1); } }
  k.build(); k.group.traverse(m => { if (m.material === VID) m.renderOrder = 3; }); return k.group; };

LV.trenes = strip => {
  const lines = DEF(), by = {}, T = { lines, spots: [] };
  for (const L of lines) { by[L.id] = L;
    const P = (L.xz || L.sl.map(([s, l]) => { const p = LV.at(s, l); return [p.x, p.z]; })).map(p => new THREE.Vector3(p[0], L.h, p[1])), cv = L.cv = new THREE.CatmullRomCurve3(P, false, 'centripetal'); cv.arcLengthDivisions = Math.max(200, Math.round(cv.getLength() / 3)); cv.updateArcLengths(); const len = L.len = cv.getLength();
    L.pos = (d, off = 0) => { const u = LV.clamp(d / len, 0, 1), p = cv.getPointAt(u), t = cv.getTangentAt(u); return { x: p.x - t.z * off, y: p.y, z: p.z + t.x * off, tx: t.x, tz: t.z, ry: Math.atan2(t.x, t.z) }; };
    // estaciones: metros desde el inicio
    L.E = L.est.map(e => { if (e.length === 2) return { d: e[0], n: e[1] }; const q = LV.at(e[0], e[1]); let bd = 1e9, d = 0; for (let i = 0; i <= 600; i++) { const p = cv.getPointAt(i / 600), r = Math.hypot(p.x - q.x, p.z - q.z); if (r < bd) { bd = r; d = i / 600 * len; } } return { d, n: e[2] }; });
    // vía: en uno o dos tramos, para los años en que solo existía una parte
    const paso = L.tipo === 'viga' ? 30 : 18, cortes = [0, ...(L.corte ? [L.corte] : []), len]; L.vias = [];
    for (let c = 0; c < cortes.length - 1; c++) { const k = new LV.Kit(), n = Math.max(1, Math.round((cortes[c + 1] - cortes[c]) / paso)), W = L.gap * 2 + 3.4;
      for (let i = 0; i <= n; i++) { const d = cortes[c] + (cortes[c + 1] - cortes[c]) * i / n, a = L.pos(d), zb = L.tipo === 'cercha' ? 2 : L.tipo === 'viga' ? .9 : .5;
        k.sub0(a.x, a.z, a.ry, 1, () => { k.box(S, 0, 0, 0, 1.3, L.h - zb - .7, 1.3, 0xb9b3aa, { lit: .12 }); k.box(S, 0, L.h - zb - .7, 0, L.tipo === 'viga' ? L.gap * 2 + 1.4 : W * .8, .7, 1.5, 0xc4beb4, { lit: .12 }); });
        if (i === n) break; const b = L.pos(cortes[c] + (cortes[c + 1] - cortes[c]) * (i + 1) / n), dx = b.x - a.x, dz = b.z - a.z, q = Math.hypot(dx, dz);
        k.sub0((a.x + b.x) / 2, (a.z + b.z) / 2, Math.atan2(dx, dz), 1, () => {
          if (L.tipo === 'viga') { for (const e of [-1, 1]) k.box(S, e * L.gap, L.h - .9, 0, .7, .9, q + .1, 0xd2ccc2, { lit: .14 }); return; }
          k.box(S, 0, L.h - .5, 0, W, .5, q + .1, 0xd6d2c8, { lit: .14 }); for (const e of [-1, 1]) { k.box(S, e * (W / 2 - .1), L.h, 0, .2, .55, q + .1, 0xe2ded4, { lit: .14 }); k.box(S, e * (L.gap || 0), L.h, 0, .5, .12, q + .1, 0x8a8a90, { lit: .1 }); }
          if (L.tipo === 'cercha') for (const e of [-1, 1]) { const x = e * (W / 2 - .2); k.box(S, x, L.h - 2, 0, .26, .26, q + .1, 0xe4e4de, { lit: .14 }); const m = 3; for (let j = 0; j < m; j++) { const z0 = -q / 2 + q * j / m, z1 = z0 + q / m; k.beamTo(S, [x, L.h - 1.9, j % 2 ? z1 : z0], [x, L.h - .5, j % 2 ? z0 : z1], .2, 0xe4e4de, { lit: .14 }); k.beamTo(S, [x, L.h - 1.9, z0], [x, L.h - .5, z0], .2, 0xe4e4de, { lit: .14 }); } }
        }); }
      k.build(); strip.scene.add(k.group); L.vias.push({ k, hasta: cortes[c + 1] }); }
    // estaciones: andenes a los lados, techo, torre de escalera y elevador del lado de la avenida
    const F0 = Object.values(L.flotas)[0], largo = Math.max(26, F0.n * (F0.lc + .45) + 6);
    L.E.forEach((E, i) => { const k = E.k = new LV.Kit(), a = L.pos(E.d), g = L.gap, sl0 = LV.SL(a.x, a.z), sl1 = LV.SL(a.x + Math.cos(a.ry) * 6, a.z - Math.sin(a.ry) * 6), e = Math.abs(sl1.l) < Math.abs(sl0.l) ? 1 : -1, h = L.h, ox = g + 1.55, an = 3.6, col = 0xe8e2d4;
      k.sub0(a.x, a.z, a.ry, 1, () => {
        for (const s of [-1, 1]) { k.box(S, s * (ox + an / 2), h - .5, 0, an, .85, largo, 0xd8d2c6, { lit: .2 }); k.box(S, s * (ox + .12), h + .35, 0, .24, .02, largo, 0xe8c020, { lit: .3 }); k.box(S, s * (ox + an - .1), h + .35, 0, .2, 1.1, largo, col, { lit: .25 }); k.box(GL, s * (ox + an - .1), h + 1.45, 0, .05, 1.9, largo, 0xd8ecf4);
          for (let z = -largo / 2 + 1; z <= largo / 2 - .9; z += 6) { k.box(S, s * (ox + an - .25), h + .35, z, .3, 4.2, .3, 0xf0ece2, { lit: .3 }); k.box(S, s * (ox + an / 2), 0, z, .9, h - .5, .9, 0xb9b3aa, { lit: .12 }); }
          k.sub(s * (ox + an + .08), 0, s * PI / 2, 1, () => k.sign(E.n.toUpperCase(), 0, h + 2.1, 0, Math.min(largo * .6, 16), 1.5, { bg: '#16324e', fg: '#fff6e6', font: BC, k: 1 })); k.box(G, s * (ox + an / 2), h + 4.48, 0, .3, .05, largo - 2, 0xfff0d8, { k: .9 }); }
        k.box(S, 0, h + 4.55, 0, (ox + an) * 2 + 1, .35, largo + 1.5, 0xf4f1ea, { lit: .3 }); k.box(S, 0, h + 4.9, 0, (ox + an) * 2 - 2, .5, largo - 3, 0xdcd8ce, { lit: .2 });
        const tx = e * (ox + an + 2.6); k.box(S, tx, 0, 0, 5, h + 5.2, 7, col, { lit: [.5, .2] }); k.box(GL, tx + e * 2.52, 3.4, 0, .06, h + 1, 3.2, 0xcfe4f0); k.box(G, tx + e * 2.54, .05, 0, .08, 2.8, 3, 0xffe2b0, { k: .6 }); k.box(S, tx + e * 4.4, 3.1, 0, 3.6, .3, 5, 0xf4f1ea, { lit: .5 });
        k.sub(tx + e * 2.6, 0, e * PI / 2, 1, () => k.sign(L.id === 'mono' ? 'MONORRIEL' : 'TRANVÍA GRATIS', 0, 3.5, 0, 4.6, .9, { bg: '#c8102e', fg: '#fff6e6', font: BC, k: 1.1 })); k.wall(tx, 0, 5, 7);
        const sp = k.w(tx + e * 4.6, 0, 0); E.gx = sp.x; E.gz = sp.z; E.yaw = Math.atan2(-Math.cos(a.ry) * e, Math.sin(a.ry) * e);
      });
      k.build(); strip.scene.add(k.group); strip.phys.add(k.segs, k.floors);
      E.spot = { x: E.gx, y: 0, z: E.gz, r: 4.5, kind: 'tren', label: (L.id === 'mono' ? 'Subir al monorriel' : 'Subir al tranvía') + ' · ' + E.n, fn: () => elegir(L, i) }; });
    // trenes: cada coche sigue la vía por su cuenta
    for (const f in L.flotas) { const F = L.flotas[f]; F.tr = (L.gap ? [1, -1] : [0]).map((sd, j) => { const cars = []; for (let c = 0; c < F.n; c++) { const col = F.c[(c + j * (F.c.length > 2 ? 2 : 1)) % F.c.length], g = coche(F.lc, F.w, col[0], col[1], c === 0 ? -1 : c === F.n - 1 ? 1 : 0, L.tipo === 'viga'); strip.scene.add(g); cars.push(g); } return { cars, off: sd * L.gap, F, j }; }); }
    L.pon = (tr, dc) => { const F = tr.F; tr.cars.forEach((g, c) => { const p = L.pos(dc + (c - (F.n - 1) / 2) * (F.lc + .45), tr.off); g.position.set(p.x, p.y, p.z); g.rotation.y = p.ry; }); };
  }
  /* horario: va y viene parando en cada estación abierta */
  const plan = (L, n) => { const seq = []; let t = 0; const leg = (a, b) => { seq.push({ t, T: PARA, a, b: a }); t += PARA; const T = Math.abs(L.E[b].d - L.E[a].d) / L.vel + 7; seq.push({ t, T, a, b }); t += T; }; for (let i = 0; i < n - 1; i++) leg(i, i + 1); for (let i = n - 1; i > 0; i--) leg(i, i - 1); return { seq, T: t }; };
  const donde = (L, t) => { const P = L.plan; t = ((t % P.T) + P.T) % P.T; for (const q of P.seq) if (t < q.t + q.T) return L.E[q.a].d + (L.E[q.b].d - L.E[q.a].d) * ease((t - q.t) / q.T); return L.E[0].d; };

  T.setYear = y => { T.spots = []; for (const L of lines) { const F = L.F = L.fase(y), ver = d => F.via === 1 || (F.via === 0 && d <= (L.corte || 0)); L.vias.forEach(v => { v.k.group.visible = ver(v.hasta); }); L.E.forEach(E => { E.k.group.visible = ver(E.d); if (ver(E.d)) T.spots.push(E.spot); });
      L.act = null; for (const f in L.flotas) { const on = F.n > 1 && (f === 'viejo') === !!F.viejo && (L.flotas.viejo || f === 'nuevo'); L.flotas[f].tr.forEach(tr => tr.cars.forEach(g => { g.visible = on; })); if (on) L.act = L.flotas[f]; }
      if (!L.act && F.n > 1) { L.act = L.flotas.nuevo; L.act.tr.forEach(tr => tr.cars.forEach(g => { g.visible = true; })); }
      L.plan = F.n > 1 ? plan(L, F.n) : null; if (LV.ride && LV.ride.L === L && (!L.plan || LV.ride.to >= F.n)) LV.ride = null; } };
  T.update = (dt, t) => { for (const L of lines) { if (!L.act || !L.plan) continue; L.act.tr.forEach((tr, j) => { if (LV.ride && LV.ride.L === L && j === 0) return; L.pon(tr, donde(L, t + j * L.plan.T / 2)); }); } };

  /* tarjeta de la estación: a dónde quieres ir */
  const elegir = (L, i) => { const y = strip.year, F = L.F, UI = LV.ui, n = document.createElement('div'), h = document.createElement('h2'), p = document.createElement('p'); n.className = 'card'; h.textContent = L.n; const abre = F.n > i && F.n > 1; p.textContent = abre ? L.txt(y) : F.cerrado || 'En ' + y + ' esta línea no da servicio.'; n.append(h, p);
    if (abre) { const q = document.createElement('p'); q.className = 'sub'; q.textContent = 'Estás en ' + L.E[i].n + '. ¿En qué parada te bajas?'; const r = document.createElement('div'); r.className = 'fast'; L.E.slice(0, F.n).forEach((E, j) => { if (j === i) return; const b = document.createElement('button'); b.className = 'chip'; b.textContent = E.n; b.onclick = () => { UI.close(); LV.viaje(L.id, i, j); }; r.append(b); }); n.append(q, r); }
    UI.open(n); };

  /* el viaje: la cámara va sentada en el segundo coche; se puede mirar a todos lados y bajar en cualquier parada */
  LV.viaje = (id, i, j) => { const L = by[id]; if (!L || !L.act || !L.plan || i === j) return; const tr = L.act.tr[0], F = tr.F, dir = Math.sign(j - i);
    const llega = r => { r.fase = 'fin'; const E = L.E[r.i]; LV.swap(() => { LV.ride = null; const P = LV.player; P.x = E.gx; P.z = E.gz; P.y = .1; P.vy = 0; P.yaw = E.yaw; P.pitch = .04; LV.ui.toast(E.n, 'Bajaste del ' + (L.id === 'mono' ? 'monorriel' : 'tranvía') + '.'); }); };
    const r = { L, tr, i, to: j, dir, d: L.E[i].d, fase: 'sale', t: 0, ry: null,
      spot() { const s = r.fase === 'va' ? (r.b === r.to ? { label: 'Próxima parada: ' + L.E[r.b].n } : { label: 'Bajar en la próxima: ' + L.E[r.b].n, fn: () => { r.to = r.b; } }) : r.fase === 'para' ? { label: 'Bajar aquí: ' + L.E[r.i].n, fn: () => llega(r) } : r.fase === 'sale' ? { label: 'Cerrando puertas' } : null; return s; },
      step(dt, P) { r.t += dt;
        if (r.fase === 'sale' && r.t > 2.5) { r.fase = 'va'; r.t = 0; r.a = r.i; r.b = r.i + r.dir; r.T = Math.abs(L.E[r.b].d - L.E[r.a].d) / L.vel + 7; }
        else if (r.fase === 'va') { const u = Math.min(1, r.t / r.T); r.d = L.E[r.a].d + (L.E[r.b].d - L.E[r.a].d) * ease(u); if (u >= 1) { r.i = r.b; if (r.i === r.to) llega(r); else { r.fase = 'para'; r.t = 0; LV.ui.toast(L.E[r.i].n, 'Siguiente: ' + L.E[r.i + r.dir].n + '.'); } } }
        else if (r.fase === 'para' && r.t > 6) { r.fase = 'sale'; r.t = 1.5; }
        L.pon(tr, r.d); const c = r.dir > 0 ? F.n - 2 : 1, cc = Math.max(0, Math.min(F.n - 1, c)), p = L.pos(r.d + (cc - (F.n - 1) / 2) * (F.lc + .45), tr.off), sx = F.w / 2 - .62;
        P.x = p.x + Math.cos(p.ry) * sx; P.z = p.z - Math.sin(p.ry) * sx; P.y = p.y + .35 + 1.18 - 1.68; P.vy = 0; P.mv = 0; P.ground = true;
        if (r.ry !== null) { let q = p.ry - r.ry; if (q > PI) q -= 2 * PI; if (q < -PI) q += 2 * PI; P.yaw += q; } r.ry = p.ry; } };
    LV.swap(() => { LV.ride = r; const p = L.pos(r.d, tr.off), P = LV.player; P.yaw = Math.atan2(-p.tx * dir, -p.tz * dir) + .5; P.pitch = 0; r.step(0, P); LV.ui.toast(L.n, 'Próxima parada: ' + L.E[i + dir].n + '.'); }); };

  const m0 = by.mono.E[0], q = LV.SL(m0.gx, m0.gz); LV.START.tren = ['Estación del monorriel (MGM)', q.s, q.l, q.s, q.l - 30];
  return T;
};
}
