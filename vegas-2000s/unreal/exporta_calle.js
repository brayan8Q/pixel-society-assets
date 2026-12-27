// Saca la calle completa del juego web a un GLB para Unreal (o Blender).
//   node exporta_calle.js SALIDA.glb [año] [hora] [three.min.js] [GLTFExporter.js]
// Abre el juego sin ventana, construye los 36 lotes del año pedido y convierte cada pieza a material PBR normal de glTF:
//   - el color por vértice pasa a una textura paleta (una columna por color); el baño de reflectores (aLit) va en la misma
//     paleta como rampa vertical de la textura de brillo, así no hace falta ningún material especial al importar
//   - lo que en el juego brilla solo (letreros, focos, ventanas) sale negro con textura de brillo
//   - las piezas repetidas (palmeras, autos, faroles) salen como una malla colocada muchas veces
//   - los focos de marquesina salen como rombos que brillan (material foco_luz): uv1 = (velocidad, modo/3), uv2 = (fase, radio)
//   - palmeras y arbustos llevan materiales planta_*; SALIDA.json trae los focos grandes fijos (faroles) para ponerlos como luces
// No salen: cielo, cerros, puntos de luz lejanos, gente, chorros de agua ni destellos (son sombreadores propios del juego).
const { chromium } = require('playwright'), fs = require('fs'), http = require('http'), path = require('path');
const ROOT = path.resolve(__dirname, '..'), [, , OUT = 'calle.glb', ANIO = '2002', HORA = 'noche', TRES, EXPO] = process.argv;
(async () => {
  const mt = { '.js': 'text/javascript', '.html': 'text/html' };
  const srv = http.createServer((q, r) => { const f = path.join(ROOT, decodeURIComponent(q.url.split('?')[0]).replace(/\/$/, '/index.html')); fs.readFile(f, (e, d) => { r.writeHead(e ? 404 : 200, { 'content-type': mt[path.extname(f)] || 'application/octet-stream' }); r.end(d); }); }).listen(0);
  const b = await chromium.launch({ args: ['--use-angle=swiftshader', '--enable-unsafe-swiftshader', '--ignore-gpu-blocklist'] }), p = await b.newPage({ viewport: { width: 640, height: 400 } });
  p.on('pageerror', e => console.log('ERR', e.stack.slice(0, 600))); p.on('console', m => { const t = m.text(); if (/^\[calle\]/.test(t)) console.log(t); });
  if (TRES) await p.route('**/three.min.js', r => r.fulfill({ path: TRES, contentType: 'text/javascript' })); await p.route('**/fonts.g*/**', r => r.abort());
  await p.goto(`http://localhost:${srv.address().port}/?q=alta&y=${ANIO}&h=${HORA}`); await p.waitForSelector('body.ready', { timeout: 240000 });
  /* el exportador oficial de three, vuelto guion normal: toma three de la página */
  const ex = fs.readFileSync(EXPO || path.join(ROOT, 'node_modules/three/examples/jsm/exporters/GLTFExporter.js'), 'utf8')
    .replace(/import\s*\{([\s\S]*?)\}\s*from\s*'three';/, 'const {$1} = window.THREE;').replace(/import\s*\{[^}]*\}\s*from\s*'[^']*TextureUtils\.js';/, 'const decompress = t => t;').replace(/export\s*\{\s*GLTFExporter\s*\};?/, 'window.GLTFExporter = GLTFExporter;');
  await p.addScriptTag({ content: '(()=>{' + ex + '})()' });
  const fd = fs.openSync(OUT, 'w'); await p.exposeFunction('__guarda', s => { fs.writeSync(fd, Buffer.from(s, 'base64')); });
  const st = await p.evaluate(async () => {
    document.querySelector('#start').style.display = 'none'; LV.manual = true; LV.noLock = true; LV.play(); const w = LV.world; let n = 0; while (w.queue && w.queue.length && n++ < 300) w.buildNext(); LV.step(.033); if (w.setPalms) w.setPalms(0, -3700);
    const S = w.scene; S.updateMatrixWorld(true); const T = THREE, out = new T.Scene(), st = { mallas: 0, inst: 0, tris: 0, salta: {}, colores: 0, mats: 0 };
    const salta = k => { st.salta[k] = (st.salta[k] || 0) + 1; };
    /* --- paleta: una columna por color; fila de abajo sin reflector, fila de arriba con reflector --- */
    const PW = 2048, pal = new Map(), cols = []; const idc = (r, g, b) => { const q = v => Math.round(Math.min(1, Math.max(0, v)) ** (1 / 2.2) * 255), k = (q(r) << 16) | (q(g) << 8) | q(b); let i = pal.get(k); if (i === undefined) { i = cols.length; pal.set(k, i); cols.push(k); } return i; };
    const luces = [], pend = [];                                                        /* uv de paleta por resolver cuando se sepa el alto */
    const gente = new Set(); if (w.crowd) w.crowd.group.traverse(o => gente.add(o));
    const verde = new Set(); for (const t in (w.plants || {})) { verde.add(w.plants[t].near); verde.add(w.plants[t].far); }      /* palmeras y arbustos: material aparte, para moverlos con viento en Unreal */
    const mcache = new Map(), mat = (k, f) => { let m = mcache.get(k); if (!m) { m = f(); m.name = k; mcache.set(k, m); st.mats++; } return m; };
    const palB = new T.Texture(), palE = new T.Texture(); palB.name = 'paleta'; palE.name = 'paleta_brillo';
    const gcache = new Map();
    /* texturas que no son imagen ni lienzo (datos crudos): se pasan a lienzo para que el exportador las acepte */
    const tcache = new Map(), dib = t => { if (!t || !t.image) return null; const im = t.image; if (im instanceof HTMLCanvasElement || im instanceof HTMLImageElement || (window.ImageBitmap && im instanceof ImageBitmap) || (window.OffscreenCanvas && im instanceof OffscreenCanvas)) return t; if (tcache.has(t.uuid)) return tcache.get(t.uuid);
      let r = null; if (im.data && im.width && im.height) { const n = im.width * im.height, ch = Math.round(im.data.length / n), c = document.createElement('canvas'); c.width = im.width; c.height = im.height; const x = c.getContext('2d'), d = x.createImageData(im.width, im.height), f = im.data instanceof Float32Array || im.data instanceof Uint16Array ? 255 : 1;
        for (let i = 0; i < n; i++) for (let k = 0; k < 4; k++) d.data[4 * i + k] = k === 3 ? (ch === 4 ? im.data[4 * i + 3] * f : 255) : im.data[ch * i + Math.min(k, ch === 4 ? 2 : ch - 1)] * f; x.putImageData(d, 0, 0); r = new T.CanvasTexture(c); r.colorSpace = t.colorSpace; r.wrapS = t.wrapS; r.wrapT = t.wrapT; r.repeat.copy(t.repeat); r.offset.copy(t.offset); r.flipY = false; r.name = t.name; }
      console.log('[calle] textura cruda ' + [im.constructor.name, im.width, im.height, im.data && im.data.constructor.name, im.data && im.data.length, t.format, t.type, r ? 'ok' : 'sin datos'].join(' ')); tcache.set(t.uuid, r); return r; };
    const pieza = (o, pre = '') => {
      const m0 = Array.isArray(o.material) ? o.material[0] : o.material, g0 = o.geometry; if (!g0.attributes.position || !g0.attributes.position.count) return null;
      const unlit = m0.isMeshBasicMaterial, vc = m0.vertexColors && g0.attributes.color, mapa = dib(m0.map), eMap = dib(m0.emissiveMap), rMap = dib(m0.roughnessMap), tr = m0.transparent || m0.alphaTest > 0, key = g0.uuid + '|' + m0.uuid + pre;
      if (gcache.has(key)) return gcache.get(key);
      const g = new T.BufferGeometry(); g.setAttribute('position', g0.attributes.position); if (g0.attributes.normal) g.setAttribute('normal', g0.attributes.normal); if (g0.index) g.setIndex(g0.index); let m;
      const mc = m0.color || new T.Color(1, 1, 1), lado = m0.side === T.DoubleSide ? T.DoubleSide : T.FrontSide, ro = m0.roughness ?? 1, me = m0.metalness ?? 0;
      if (mapa) { if (g0.attributes.uv) g.setAttribute('uv', g0.attributes.uv); const c = mc.clone(); if (vc) { const a = g0.attributes.color; let r = 0, gg = 0, bb = 0; for (let i = 0; i < a.count; i++) { r += a.getX(i); gg += a.getY(i); bb += a.getZ(i); } c.multiply(new T.Color(r / a.count, gg / a.count, bb / a.count)); }
        const k = ['t', mapa.uuid, c.getHexString(), unlit, tr, lado, ro.toFixed(2), me.toFixed(2), eMap ? eMap.uuid : '', (m0.emissiveIntensity || 0).toFixed(2)].join('_');
        m = mat(k, () => { const q = new T.MeshStandardMaterial({ side: lado, roughness: unlit ? 1 : ro, metalness: unlit ? 0 : me }); if (unlit) { q.color.set(0); q.emissive.copy(c); q.emissiveMap = mapa; q.emissiveIntensity = 1; if (tr) { q.map = mapa; q.color.set(0); } } else { q.color.copy(c); q.map = mapa; if (eMap) { q.emissive.copy(m0.emissive); q.emissiveMap = eMap; q.emissiveIntensity = m0.emissiveIntensity; } else if (m0.emissive && (m0.emissive.r + m0.emissive.g + m0.emissive.b) > 0) { q.emissive.copy(m0.emissive); q.emissiveIntensity = m0.emissiveIntensity; } if (rMap) q.roughnessMap = rMap; }
          if (tr) { q.transparent = false; q.alphaTest = .5; } return q; });
      } else { const n = g0.attributes.position.count, uv = new Float32Array(n * 2), a = vc ? g0.attributes.color : null, L = g0.attributes.aLit; let lit = false; const ii = new Uint32Array(n), ll = new Float32Array(n);
        for (let i = 0; i < n; i++) { ii[i] = a ? idc(a.getX(i) * mc.r, a.getY(i) * mc.g, a.getZ(i) * mc.b) : idc(mc.r, mc.g, mc.b); ll[i] = L ? Math.min(1, Math.max(0, L.getX(i))) : 0; if (ll[i] > .01) lit = true; }
        g.setAttribute('uv', new T.BufferAttribute(uv, 2)); pend.push([uv, ii, ll]);
        const em = !unlit && m0.emissive ? m0.emissive.r + m0.emissive.g + m0.emissive.b : 0, k = [pre + 'p', unlit ? 'luz' : lit ? 'banado' : 'mate', lado, ro.toFixed(2), me.toFixed(2), tr ? (m0.opacity ?? 1).toFixed(2) : '', em > 0 ? m0.emissive.getHexString() + (m0.emissiveIntensity || 1).toFixed(1) : ''].join('_');
        m = mat(k, () => { const q = new T.MeshStandardMaterial({ side: lado, roughness: unlit ? 1 : ro, metalness: unlit ? 0 : me }); if (unlit) { q.color.set(0); q.emissive.set(1, 1, 1); q.emissiveMap = palB; } else { q.map = palB; if (lit) { q.emissive.set(1, 1, 1); q.emissiveMap = palE; } else if (em > 0) { q.emissive.copy(m0.emissive); q.emissiveIntensity = m0.emissiveIntensity || 1; } } if (tr && (m0.opacity ?? 1) < .99) { q.transparent = true; q.opacity = m0.opacity; } return q; }); }
      const r = [g, m]; gcache.set(key, r); return r;
    };
    const M4 = new T.Matrix4(), pon = (gm, mw, nombre) => { const x = new T.Mesh(gm[0], gm[1]); x.name = nombre; mw.decompose(x.position, x.quaternion, x.scale); out.add(x); };
    S.traverse(o => {
      if (o.isPoints && o.material === LV.bulbMat && o.geometry.attributes.aP) { let v = true; for (let q = o; q; q = q.parent) if (!q.visible) v = false; if (!v) return salta('oculto');
        const P = o.geometry.attributes.position, C = o.geometry.attributes.color, Q = o.geometry.attributes.aP, n = P.count, pos = new Float32Array(n * 18), nor = new Float32Array(n * 18), uv = new Float32Array(n * 12), u1 = new Float32Array(n * 12), u2 = new Float32Array(n * 12), ix = new Uint32Array(n * 24), ii = new Uint32Array(n * 6), ll = new Float32Array(n * 6), D = [[1, 0, 0], [-1, 0, 0], [0, 1, 0], [0, -1, 0], [0, 0, 1], [0, 0, -1]], F = [0, 2, 4, 2, 1, 4, 1, 3, 4, 3, 0, 4, 2, 0, 5, 1, 2, 5, 3, 1, 5, 0, 3, 5];
        for (let i = 0; i < n; i++) { if (Q.getX(i) >= 1 && Q.getW(i) < .5) { const v = new T.Vector3(P.getX(i), P.getY(i), P.getZ(i)).applyMatrix4(o.matrixWorld); luces.push([+v.x.toFixed(2), +v.y.toFixed(2), +v.z.toFixed(2), +C.getX(i).toFixed(3), +C.getY(i).toFixed(3), +C.getZ(i).toFixed(3), +Q.getX(i).toFixed(2)]); }
          const r = Math.min(.45, Math.max(.035, Q.getX(i) * .22)), c = idc(Math.min(1, C.getX(i)), Math.min(1, C.getY(i)), Math.min(1, C.getZ(i)));
          for (let k = 0; k < 6; k++) { const j = i * 6 + k; pos[3 * j] = P.getX(i) + D[k][0] * r; pos[3 * j + 1] = P.getY(i) + D[k][1] * r; pos[3 * j + 2] = P.getZ(i) + D[k][2] * r; nor.set(D[k], 3 * j); ii[j] = c; u1[2 * j] = Q.getZ(i); u1[2 * j + 1] = Q.getW(i) / 3; u2[2 * j] = Q.getY(i) - Math.floor(Q.getY(i)); u2[2 * j + 1] = r; }
          for (let k = 0; k < 24; k++) ix[i * 24 + k] = i * 6 + F[k]; }
        const g = new T.BufferGeometry(); g.setAttribute('position', new T.BufferAttribute(pos, 3)); g.setAttribute('normal', new T.BufferAttribute(nor, 3)); g.setAttribute('uv', new T.BufferAttribute(uv, 2)); g.setAttribute('uv1', new T.BufferAttribute(u1, 2)); g.setAttribute('uv2', new T.BufferAttribute(u2, 2)); g.setIndex(new T.BufferAttribute(ix, 1)); pend.push([uv, ii, ll]);
        pon([g, mat('foco_luz', () => { const q = new T.MeshStandardMaterial({ roughness: 1, metalness: 0 }); q.color.set(0); q.emissive.set(1, 1, 1); q.emissiveMap = palB; q.emissiveIntensity = 4; return q; })], o.matrixWorld, 'foco_' + st.mallas); st.mallas++; st.focos = (st.focos || 0) + n; st.tris += n * 8; return; }
      if (!o.isMesh) { if (o.isPoints || o.isLine) salta('puntos'); return; } let v = true; for (let q = o; q; q = q.parent) if (!q.visible) v = false; if (!v) return salta('oculto'); if (gente.has(o)) return salta('gente'); if (o === w.dome) return salta('cielo');
      const m = Array.isArray(o.material) ? o.material[0] : o.material; if (!m) return; if (m.isShaderMaterial) { if (!(m.uniforms && m.uniforms.uA && m.uniforms.uB && m.uniforms.uA.value && m.uniforms.uA.value.isColor)) return salta('sombreador');
        /* agua (lago, laguna, estanques): sale como espejo oscuro del color hondo */
        const g = new T.BufferGeometry(); g.setAttribute('position', o.geometry.attributes.position); if (o.geometry.attributes.normal) g.setAttribute('normal', o.geometry.attributes.normal); if (o.geometry.index) g.setIndex(o.geometry.index);
        const c = m.uniforms.uA.value.clone().lerp(m.uniforms.uB.value, .12); pon([g, mat('agua_' + c.getHexString(), () => new T.MeshStandardMaterial({ color: c, roughness: .06, metalness: 0, side: T.DoubleSide }))], o.matrixWorld, 'agua_' + st.mallas); st.mallas++; st.agua = (st.agua || 0) + 1; return; } if (m.blending === T.AdditiveBlending) return salta('destello'); if (m.transparent && (m.opacity ?? 1) < .35 && !m.map) return salta('velo');
      if (m.map && !dib(m.map)) return salta('relleno lejano'); const pl = verde.has(o), gm = pieza(o, pl ? 'planta_' : ''); if (!gm) return salta('vacía'); const t = (gm[0].index ? gm[0].index.count : gm[0].attributes.position.count) / 3, nom = (pl ? 'planta' : o.name || m.name || 'p') + '_' + st.mallas;
      if (o.isInstancedMesh) { for (let i = 0; i < o.count; i++) { o.getMatrixAt(i, M4); M4.premultiply(o.matrixWorld); pon(gm, M4, nom + '_' + i); st.inst++; st.tris += t; } } else { pon(gm, o.matrixWorld, nom); st.tris += t; } st.mallas++;
    });
    /* --- pinta la paleta --- */
    const PH = 2 * Math.max(1, Math.ceil(cols.length / PW)), cb = document.createElement('canvas'), ce = document.createElement('canvas'); cb.width = ce.width = PW; cb.height = ce.height = PH; const xb = cb.getContext('2d'), xe = ce.getContext('2d'); xb.fillStyle = xe.fillStyle = '#000'; xb.fillRect(0, 0, PW, PH); xe.fillRect(0, 0, PW, PH);
    cols.forEach((k, i) => { const x = i % PW, y = 2 * Math.floor(i / PW), c = '#' + k.toString(16).padStart(6, '0'); xb.fillStyle = c; xb.fillRect(x, y, 1, 2); xe.fillStyle = c; xe.fillRect(x, y, 1, 1); });   /* canvas: y=0 arriba; con flipY la fila de arriba queda en v alto */
    for (const [uv, ii, ll] of pend) for (let i = 0; i < ii.length; i++) { const x = ii[i] % PW, par = Math.floor(ii[i] / PW); uv[2 * i] = (x + .5) / PW; const vAbajo = 1 - (2 * par + 1.5) / PH, vArriba = 1 - (2 * par + .5) / PH; uv[2 * i + 1] = vAbajo + (vArriba - vAbajo) * ll[i]; }
    for (const [t, c] of [[palB, cb], [palE, ce]]) { t.image = c; t.colorSpace = T.SRGBColorSpace; t.magFilter = t.minFilter = T.NearestFilter; t.generateMipmaps = false; t.needsUpdate = true; }
    st.colores = cols.length; st.paleta = [PW, PH]; st.nodos = out.children.length;
    console.log('[calle] convertido ' + JSON.stringify(st));
    const buf = await new Promise((ok, mal) => new GLTFExporter().parse(out, ok, mal, { binary: true, maxTextureSize: 2048 }));
    const u = new Uint8Array(buf), N = 3 * 1024 * 1024; for (let i = 0; i < u.length; i += N) { let s = ''; const q = u.subarray(i, i + N); for (let j = 0; j < q.length; j += 8192) s += String.fromCharCode.apply(null, q.subarray(j, j + 8192)); await window.__guarda(btoa(s)); }
    st.bytes = u.length; st.luces = luces; return st;
  });
  fs.closeSync(fd); fs.writeFileSync(OUT.replace(/\.glb$/, '') + '.json', JSON.stringify({ anio: +ANIO, hora: HORA, luces: st.luces })); st.luces = st.luces.length; console.log(JSON.stringify(st)); await b.close(); srv.close();
})();
