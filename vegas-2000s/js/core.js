'use strict';
/* Motor base: materiales compartidos, "Kit" para fusionar geometría por lote, letreros, luces y agua. */
{
const LV = window.LV = {
  u: { time: { value: 0 }, lit: { value: 1 }, glow: { value: 1 }, h: { value: 800 }, fogC: { value: new THREE.Color() }, fogD: { value: 0.0011 } },
  mobile: matchMedia('(pointer:coarse)').matches,
  mats: {}
};
let seed = 7;
LV.seed = s => { seed = s; };
LV.rnd = (a = 1, b) => { seed = (seed * 16807) % 2147483647; const r = (seed - 1) / 2147483646; return b === undefined ? r * a : a + r * (b - a); };
LV.pick = a => a[Math.floor(LV.rnd() * a.length)];
LV.clamp = (v, a, b) => v < a ? a : v > b ? b : v;
LV.lerp = (a, b, t) => a + (b - a) * t;
LV.smooth = (a, b, v) => { const t = LV.clamp((v - a) / (b - a), 0, 1); return t * t * (3 - 2 * t); };

const C = new THREE.Color();
const lin = hex => { C.set(hex); return [C.r, C.g, C.b]; };
LV.lin = lin;

LV.canvas = (w, h, draw) => {
  const c = document.createElement('canvas'); c.width = w; c.height = h;
  draw(c.getContext('2d'), w, h); return c;
};
LV.tex = (w, h, draw, rep = true) => {
  const t = new THREE.CanvasTexture(LV.canvas(w, h, draw));
  t.colorSpace = THREE.SRGBColorSpace; t.anisotropy = 4;
  if (rep) t.wrapS = t.wrapT = THREE.RepeatWrapping;
  return t;
};

/* Texturas físicas hechas en blender/texturas.py */
const loadT = (k, n) => { const t = new THREE.Texture(), im = new Image(); t.wrapS = t.wrapT = THREE.RepeatWrapping; t.anisotropy = LV.mobile ? 4 : 16; im.onload = () => { t.image = im; t.needsUpdate = true; LV.texReady = (LV.texReady || 0) + 1; }; im.src = window.TEXTURAS[k]; return t; };
const T = LV.T = {}; for (const k in window.TEXTURAS) T[k] = loadT(k);
const D = LV.u; D.lm = { value: null }; D.lmK = { value: new THREE.Vector4(3.52, 0, 60, 78) };      /* luz horneada del piso de la sala: textura, (máx x .88, encendida, ancho, fondo) */ D.dt = { value: T.estuco || T.concreto }; D.dn = { value: T.estuco_n || T.concreto_n };
/* cielos reales (HDRI de Poly Haven comprimido); el shader deshace la compresión */
LV.sky = {}; for (const k in window.CIELOS || {}) { const c = window.CIELOS[k], t = new THREE.Texture(), im = new Image(); t.colorSpace = THREE.SRGBColorSpace; t.wrapS = THREE.RepeatWrapping; t.minFilter = t.magFilter = THREE.LinearFilter; t.generateMipmaps = false; im.onload = () => { t.image = im; t.needsUpdate = true; c.ready = true; }; im.src = c.img; LV.sky[k] = { t, c }; }
LV.skyGL = 'uniform sampler2D uSky;uniform vec3 uSkyP;vec3 cieloFoto(vec3 n){float u=fract(atan(n.x,n.z)*.15915494+uSkyP.y),v=clamp(.5+asin(clamp(n.y,-1.,1.))*.31830989,.003,.997);vec3 s=texture2D(uSky,vec2(u,v)).rgb;return min(s/(1.004-s),vec3(24.))*uSkyP.x;}\n'; D.at = { value: T.asfalto }; D.an = { value: T.asfalto_n };
D.rTex = { value: null }; D.rMat = { value: new THREE.Matrix4() }; D.rOn = { value: 0 }; D.wet = { value: 1 };

/* Luz de toda la sala horneada en Cycles (blender/mesa_hd/sala_luz.py --vol): una retícula de sondas con 6 caras, en una textura 3D.
   Todo lo que recibe luz (paredes, techo, columnas, muebles, gente) lee la sonda de donde está y de la cara hacia la que mira.
   volK = (ganancia; 0 = apagada, ancho, fondo, -), volY = (altura de la primera capa, de la última, capas, cuánto refleja lo que mira hacia abajo: los techos de casino van pintados oscuros) */
D.vol = { value: null }; D.volK = { value: new THREE.Vector4(0, 60, 78, 0) }; D.volY = { value: new THREE.Vector4(.3, 5.5, 8, 0) };
const volPatch = LV.volPatch = s => {
  if (s.uniforms.uVol || !s.fragmentShader.includes('#include <lights_fragment_begin>') || (LV.renderer && !LV.renderer.capabilities.isWebGL2)) return;
  s.uniforms.uVol = D.vol; s.uniforms.uVolK = D.volK; s.uniforms.uVolY = D.volY;
  s.fragmentShader = 'uniform highp sampler3D uVol;uniform vec4 uVolK,uVolY;\n' + s.fragmentShader.replace('#include <lights_fragment_begin>', `#include <lights_fragment_begin>
#if defined( RE_IndirectDiffuse )
if(uVolK.x>0.){vec3 vp=(vec4(-vViewPosition-viewMatrix[3].xyz,0.)*viewMatrix).xyz,vn=normalize((vec4(normal,0.)*viewMatrix).xyz),v2=vn*vn;
vec2 vu=vec2(vp.x/uVolK.y+.5,vp.z/uVolK.z+.5);float vt=clamp(((vp.y-uVolY.x)/(uVolY.y-uVolY.x)*(uVolY.z-1.)+.5)/uVolY.z,.5/uVolY.z,1.-.5/uVolY.z);
vec3 vc=texture(uVol,vec3(vu,(step(vn.x,0.)+vt)/6.)).rgb*v2.x+texture(uVol,vec3(vu,(2.+step(vn.y,0.)+vt)/6.)).rgb*v2.y*mix(1.,uVolY.w,step(vn.y,0.))+texture(uVol,vec3(vu,(4.+step(vn.z,0.)+vt)/6.)).rgb*v2.z;
irradiance+=vc*vc*uVolK.x*step(abs(vp.x),uVolK.y*.5+1.)*step(abs(vp.z),uVolK.z*.5+1.);}
#endif`);
};
THREE.Material.prototype.onBeforeCompile = function (s) { volPatch(s); };      /* los materiales sin parche propio también la leen */

/* PBR + aLit (reflectores que bañan la fachada) + grano de concreto en coordenadas de mundo u objeto */
const litPatch = (m, o = {}) => {
  m.userData.det = o.det ?? .8; m.userData.local = !!o.local;
  const sc = (o.sc || .31).toFixed(3), bp = (o.bump ?? .4).toFixed(2), ak = (o.alb ?? 1).toFixed(2);
  m.customProgramCacheKey = () => 'lit' + m.userData.local + sc + bp + ak; m.onBeforeCompile = s => {
    s.uniforms.uLit = D.lit; s.uniforms.uDt = o.tex ? { value: T[o.tex] } : D.dt; s.uniforms.uDn = o.tex ? { value: T[o.tex + '_n'] } : D.dn; s.uniforms.uDk = { value: m.userData.det };
    s.vertexShader = 'attribute float aLit;varying float vLit;varying vec3 vWp,vWn;\n' + s.vertexShader.replace('#include <begin_vertex>', `#include <begin_vertex>
vLit=aLit;vWp=transformed;vWn=normal;${m.userData.local ? '' : `
#ifdef USE_INSTANCING
vWp=(instanceMatrix*vec4(vWp,1.)).xyz;
#endif
vWp=(modelMatrix*vec4(vWp,1.)).xyz;vWn=mat3(modelMatrix)*vWn;`}`);
    s.fragmentShader = 'uniform float uLit,uDk;uniform sampler2D uDt,uDn;varying float vLit;varying vec3 vWp,vWn;\n' + s.fragmentShader
      .replace('#include <color_fragment>', `#include <color_fragment>
vec3 dA=abs(vWn);bool dY=dA.y>max(dA.x,dA.z),dX=dA.x>dA.z;vec2 dU=dY?vWp.xz:dX?vWp.zy:vWp.xy;vec3 dT=texture2D(uDt,dU*${sc}).rgb;float dS=texture2D(uDt,dU*.037+.3).b;
diffuseColor.rgb*=mix(1.,(1.+(dT.r-.5)*1.1*${ak})*(.8+.4*dS),uDk);`)
      .replace('#include <roughnessmap_fragment>', '#include <roughnessmap_fragment>\nroughnessFactor=clamp(roughnessFactor+(dT.g-.6)*.5*uDk,.06,1.);')
      .replace('#include <normal_fragment_maps>', LV.mobile ? '#include <normal_fragment_maps>' : `#include <normal_fragment_maps>
{vec3 q=texture2D(uDn,dU*${sc}).rgb*2.-1.;vec3 w=dY?vec3(q.x,0.,-q.y):dX?vec3(0.,q.y,q.x):vec3(q.x,q.y,0.);normal=normalize(normal+(viewMatrix*vec4(w*${bp}*uDk,0.)).xyz);}`)
      .replace('#include <emissivemap_fragment>', '#include <emissivemap_fragment>\ntotalEmissiveRadiance*=uLit;totalEmissiveRadiance+=diffuseColor.rgb*vLit*uLit*(.5+.4*dT.r*uDk);'); volPatch(s);
  };
  return m;
};
LV.litPatch = litPatch;
const M = LV.mats, Std = o => new THREE.MeshStandardMaterial(o);
M.solid = litPatch(Std({ vertexColors: true, side: THREE.DoubleSide, roughness: .78, metalness: 0 }));
/* materiales con foto propia: se eligen por pieza o por casino (LV.CASAMAT) */
M.piedra = litPatch(Std({ vertexColors: true, side: THREE.DoubleSide, roughness: .82, metalness: 0 }), { tex: 'piedra', sc: .26, bump: .7, det: 1 });
M.ladrillo = litPatch(Std({ vertexColors: true, side: THREE.DoubleSide, roughness: .86, metalness: 0 }), { tex: 'ladrillo', sc: .8, bump: .8, det: 1 });
M.teja = litPatch(Std({ vertexColors: true, side: THREE.DoubleSide, roughness: .8, metalness: 0 }), { tex: 'teja', sc: .5, bump: .9, det: 1 });
M.madera = litPatch(Std({ vertexColors: true, side: THREE.DoubleSide, roughness: .7, metalness: 0 }), { tex: 'madera', sc: .42, bump: .6, det: 1 });
M.pasto = litPatch(Std({ vertexColors: true, side: THREE.DoubleSide, roughness: 1, metalness: 0 }), { tex: 'pasto', sc: .36, bump: 1., det: 1, alb: 1.2 });
M.prop = litPatch(Std({ vertexColors: true, roughness: .5, metalness: .05 }), { det: .28, local: true });
M.paint = litPatch(Std({ vertexColors: true, roughness: .2, metalness: .35, envMapIntensity: 1.5 }), { det: .04, local: true });
M.metal = litPatch(Std({ vertexColors: true, side: THREE.DoubleSide, roughness: .24, metalness: .9, envMapIntensity: 1.4 }), { det: .15 });
/* Piso con reflejo plano: asfalto mojado, banqueta, mármol, alfombra */
const floorMat = (kind, o = {}) => {
  const m = Std({ vertexColors: true, roughness: o.rough ?? .8, metalness: 0, map: o.map || null }), a = kind === 'asfalto';
  m.customProgramCacheKey = () => 'piso' + kind + JSON.stringify([o.scale, o.bump, o.blur, o.wob, o.wet, o.refl, o.base, o.flat, o.wetRough, o.lm]); m.onBeforeCompile = s => {
    Object.assign(s.uniforms, { uLit: D.lit, uDt: { value: T[kind] || T.concreto }, uDn: { value: T[(o.nor || kind) + '_n'] || T.concreto_n }, uRT: D.rTex, uRM: D.rMat, uRO: D.rOn, uWet: o.wetU || D.wet, uLm: D.lm, uLmK: D.lmK });
    s.vertexShader = 'attribute float aLit;varying float vLit;varying vec3 vWp;varying vec4 vR;uniform mat4 uRM;\n' + s.vertexShader.replace('#include <begin_vertex>', '#include <begin_vertex>\nvLit=aLit;vWp=(modelMatrix*vec4(transformed,1.)).xyz;vR=uRM*vec4(vWp,1.);');
    s.fragmentShader = `uniform float uLit,uRO,uWet;uniform sampler2D uDt,uDn,uRT,uLm;uniform vec4 uLmK;varying float vLit;varying vec3 vWp;varying vec4 vR;\n` + s.fragmentShader
      .replace('#include <color_fragment>', `#include <color_fragment>
vec3 dT=texture2D(uDt,vWp.xz*${(o.scale || .22).toFixed(3)}).rgb;float dS=texture2D(uDt,vWp.xz*.0213+.17).b,dV=texture2D(uDt,vWp.zx*.0067).b;float wet=uWet*${a ? 'smoothstep(.36,.66,dS*.6+dV*.5)' : (o.wet ?? .5).toFixed(2)};
diffuseColor.rgb*=${o.flat ? '1.' : '(1.+(dT.r-.5)*1.15)*(.82+.36*dS)'}*(1.-.42*wet*${a ? '1.' : '.3'});`)
      .replace('#include <roughnessmap_fragment>', `#include <roughnessmap_fragment>\nroughnessFactor=mix(roughnessFactor,${a ? '.08' : roughNum(o.wetRough ?? .3)},wet);`)
      .replace('#include <normal_fragment_maps>', `#include <normal_fragment_maps>\nvec3 qN=texture2D(uDn,vWp.xz*${(o.scale || .22).toFixed(3)}).rgb*2.-1.;normal=normalize(normal+(viewMatrix*vec4(vec3(qN.x,0.,-qN.y)*${(o.bump ?? .5).toFixed(2)}*(1.-.75*wet),0.)).xyz);`)
      .replace('#include <opaque_fragment>', `${o.lm ? '{float lo=uLmK.y*step(abs(vWp.x),uLmK.z*.5)*step(abs(vWp.z),uLmK.w*.5)*step(abs(vWp.y),.3);vec3 lm=texture2D(uLm,vec2(vWp.x/uLmK.z+.5,.5-vWp.z/uLmK.w)).rgb;outgoingLight=mix(outgoingLight,diffuseColor.rgb*lm*lm*uLmK.x+totalSpecular*.5,lo);}' : ''}if(uRO>.5){vec2 ru=vR.xy/vR.w+qN.xy*${(o.wob ?? .02).toFixed(3)}*(1.-.6*wet);vec3 V=normalize(cameraPosition-vWp);float F=.04+.96*pow(1.-max(V.y,0.),4.);float bl=${(o.blur ?? .05).toFixed(3)}*(1.25-wet);vec3 r=vec3(0.);float ws=0.;for(int i=0;i<9;i++){float f=(float(i)-3.)/5.;float w=1.-abs(f)*.6;r+=min(texture2D(uRT,ru+vec2(fract(f*7.3)*.12-.06,f)*bl).rgb,vec3(7.))*w;ws+=w;}outgoingLight+=r/ws*(F*${(o.refl ?? 1).toFixed(2)}+${(o.base ?? .03).toFixed(3)})*(.12+.88*wet);}
#include <opaque_fragment>`)
      .replace('#include <emissivemap_fragment>', '#include <emissivemap_fragment>\ntotalEmissiveRadiance+=diffuseColor.rgb*vLit*uLit;');
  };
  m.userData.floor = true; return m;
};
const roughNum = v => v.toFixed(2);
LV.floorMat = floorMat;
M.road = floorMat('asfalto', { bump: .7, blur: .11, wob: .03, refl: 1.15, base: .035 });
M.walk = floorMat('concreto', { bump: .5, blur: .1, wob: .02, wet: .42, refl: .75, base: .02, scale: .31 });
M.glow = new THREE.MeshBasicMaterial({ vertexColors: true, side: THREE.DoubleSide });
M.beam = new THREE.MeshBasicMaterial({ vertexColors: true, transparent: true, opacity: .16, blending: THREE.AdditiveBlending, depthWrite: false, side: THREE.DoubleSide, fog: false });
M.glass = litPatch(Std({ vertexColors: true, transparent: true, opacity: .42, side: THREE.DoubleSide, depthWrite: false, roughness: .08, metalness: .3 }), { det: 0 });
M.pool = new THREE.MeshBasicMaterial({
  vertexColors: true, transparent: true, blending: THREE.AdditiveBlending, depthWrite: false, polygonOffset: true, polygonOffsetFactor: -2, polygonOffsetUnits: -2,
  map: LV.tex(128, 128, (g, w) => { const r = g.createRadialGradient(64, 64, 0, 64, 64, 64); r.addColorStop(0, '#fff'); r.addColorStop(.35, '#777'); r.addColorStop(1, '#000'); g.fillStyle = r; g.fillRect(0, 0, w, w); }, false)
});

/* Fachadas de hotel: 8x8 ventanas por mosaico, con mapa de ventanas encendidas */
const facades = {};
LV.facade = (key, o = {}) => {
  if (facades[key]) return facades[key];
  const { wall = '#ffffff', glass = '#2b3440', type = 'win', on = .3, warm = ['#ffd79a', '#ffc070', '#ffe9c8', '#bcd8ff'], line } = o;
  const S = LV.mobile ? 256 : 1024, n = 8, c = S / n, q0 = c / 32;
  LV.seed(key.length * 971 + key.charCodeAt(0) * 31 + 5);
  const cells = []; for (let i = 0; i < n * n; i++) cells.push([LV.rnd() < on, LV.pick(warm), LV.rnd(.3, 1), LV.rnd(), LV.rnd()]);
  const rect = o.r ? (x, y) => [(x + o.r[0]) * c, (y + o.r[1]) * c, o.r[2] * c, o.r[3] * c] : (x, y) => type === 'pod' ? (y % 2 ? [x * c + c * .3, y * c + c * .02, c * .4, c * .86] : [x * c + c * .32, y * c + c * .42, c * .36, c * .4]) : type === 'band' ? [x * c, y * c + c * .3, c, c * .62] : type === 'glass' ? [x * c + q0, y * c + q0, c - 2 * q0, c - 2 * q0] : [x * c + c * .16, y * c + c * .2, c * .68, c * .58];
  const each = f => { for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) f(rect(x, y), cells[y * n + x], x, y); };
  const map = LV.tex(S, S, g => {
    g.fillStyle = wall; g.fillRect(0, 0, S, S);
    for (let y = 0; y < n; y++) { g.fillStyle = 'rgba(0,0,0,.10)'; g.fillRect(0, y * c, S, q0 * 1.5); g.fillStyle = 'rgba(255,255,255,.18)'; g.fillRect(0, y * c + q0 * 1.5, S, q0); }
    if (o.pre) o.pre(g, S, c);
    each((r, q, x, y) => {
      const gr = g.createLinearGradient(0, r[1], 0, r[1] + r[3]); gr.addColorStop(0, glass); gr.addColorStop(1, o.glass2 || glass); g.fillStyle = gr; g.fillRect(...r);
      g.fillStyle = 'rgba(0,0,0,.35)'; g.fillRect(r[0], r[1], r[2], q0 * 2); if (type === 'win' && !o.r) { g.fillStyle = 'rgba(255,255,255,.45)'; g.fillRect(r[0] - q0, r[1] + r[3], r[2] + 2 * q0, q0 * 1.6); g.fillStyle = 'rgba(0,0,0,.18)'; g.fillRect(r[0] - q0, r[1] + r[3] + q0 * 1.6, r[2] + 2 * q0, q0 * 2); }
      if (q[3] > .5) { g.fillStyle = `rgba(235,225,205,${.12 + q[4] * .25})`; g.fillRect(r[0], r[1], r[2] * (.15 + q[4] * .3), r[3]); g.fillRect(r[0] + r[2] * .82, r[1], r[2] * .18, r[3]); }
      g.fillStyle = 'rgba(20,20,26,.55)'; g.fillRect(r[0] + r[2] / 2 - q0 / 2, r[1], q0, r[3]); if (line) { g.fillStyle = line; g.fillRect(x * c, y * c, q0 * 1.4, c); }
    });
    if (o.post) o.post(g, S, c);
  });
  const em = type !== 'pod' ? null : LV.tex(S, S, g => {
    g.fillStyle = '#000'; g.fillRect(0, 0, S, S);
    each((r, q) => {
      if (!q[0]) { if (q[4] > .86) { g.globalAlpha = .12; g.fillStyle = '#7090ff'; g.fillRect(r[0] + q0, r[1] + q0, r[2] - 2 * q0, r[3] - 2 * q0); g.globalAlpha = 1; } return; }
      const l = g.createRadialGradient(r[0] + r[2] * q[3], r[1] + r[3] * .3, q0, r[0] + r[2] * .5, r[1] + r[3] * .5, r[2]); l.addColorStop(0, '#fff'); l.addColorStop(.25, q[1]); l.addColorStop(1, '#5a3010'); g.globalAlpha = q[2]; g.fillStyle = l; g.fillRect(r[0] + q0, r[1] + q0, r[2] - 2 * q0, r[3] - 2 * q0);
      g.globalAlpha = .75; g.fillStyle = '#000'; if (q[4] > .55) { g.fillRect(r[0], r[1], r[2] * .2, r[3]); g.fillRect(r[0] + r[2] * .8, r[1], r[2] * .2, r[3]); } g.fillRect(r[0] + r[2] / 2 - q0 / 2, r[1], q0, r[3]); if (q[4] < .1) { g.beginPath(); g.arc(r[0] + r[2] * .4, r[1] + r[3] * .5, r[2] * .09, 0, 7); g.fill(); g.fillRect(r[0] + r[2] * .28, r[1] + r[3] * .6, r[2] * .24, r[3] * .4); } g.globalAlpha = 1;
    });
  });
  const rm = LV.tex(256, 256, g => { const k = 256 / S; g.fillStyle = 'rgb(255,205,0)'; g.fillRect(0, 0, 256, 256); each(r => { g.fillStyle = type === 'win' ? 'rgb(0,28,90)' : 'rgb(0,34,170)'; g.fillRect(r[0] * k, r[1] * k, r[2] * k, r[3] * k); }); }); rm.colorSpace = THREE.NoColorSpace;
  const pod = type === 'pod';
  const m = litPatch(Std({ vertexColors: true, map, ...(pod ? { emissiveMap: em, emissive: 0xffffff } : { emissive: 0x000000 }), emissiveIntensity: o.power || 1.15, roughness: 1, metalness: 1, roughnessMap: rm, metalnessMap: rm, envMapIntensity: 1.6, ...(LV.mobile ? {} : { bumpMap: rm, bumpScale: o.rel ?? .35 }) }), { det: .5 });
  m.userData.tile = o.tile || 26;
  if (!pod) LV.ventanas(m, key, { ...o, type, wall, glass, on });
  return facades[key] = m;
};

/* Ventanas de hotel: cada una con su cuarto al fondo, cortinas a distinta abertura, marco de aluminio,
   vidrio que refleja el cielo y, de noche, su lámpara o su tele. Todo sale de la celda (piso, cuarto) en que cae el punto. */
LV.ventanas = (m, key, o) => {
  const cell = (o.tile || 26) / 8, R = o.r || (o.type === 'band' ? [0, .3, 1, .62] : o.type === 'glass' ? [1 / 32, 1 / 32, 30 / 32, 30 / 32] : [.16, .2, .68, .58]);
  const coat = o.type === 'glass' || o.type === 'band', g2 = lin(new THREE.Color(o.glass2 || o.glass).getHex()), mx = Math.max(g2[0], g2[1], g2[2], .02), tn = g2.map(v => v / mx);
  const wl = lin(new THREE.Color(o.wall).getHex()), lum = wl[0] * .3 + wl[1] * .6 + wl[2] * .1, fr = lin(new THREE.Color(o.frame || (coat ? '#2a2622' : lum > .3 ? '#8e949a' : '#3a342e')).getHex());
  const U = {
    uWr: { value: new THREE.Vector4(R[0], R[1], R[2], R[3]) }, uWc: { value: cell }, uWs: { value: (key.length * 7.13 + key.charCodeAt(0) * 1.7 + key.charCodeAt(key.length - 1) * .37) % 50 },
    uWp: { value: new THREE.Vector3(o.panes || Math.max(1, Math.min(4, Math.round(R[2] * cell / 1.15))), 4.6, coat ? 1 : 0) },
    uWm: { value: new THREE.Vector4(R[0] * cell, (1 - R[1] - R[3]) * cell, (1 - R[0] - R[2]) * cell, R[1] * cell) },
    uWt: { value: new THREE.Vector3(...(coat ? tn : tn.map(v => .55 + .45 * v))) }, uWf: { value: new THREE.Vector3(...fr) },
    uWf0: { value: new THREE.Vector3(...(coat ? tn.map((v, i) => Math.max(g2[i] * 1.5, v * .16)) : [.15, .165, .18])) },
    uWv: { value: new THREE.Vector2(coat ? .04 : .075, coat ? .11 : .27) }, uWo: { value: new THREE.Vector2(o.on, (o.power || 1.15) * 1.25) }, uWtm: LV.u.time
  };
  const base = m.onBeforeCompile, k0 = m.customProgramCacheKey;
  m.customProgramCacheKey = () => k0() + 'ven';
  m.onBeforeCompile = s => {
    base(s); Object.assign(s.uniforms, U);
    s.fragmentShader = 'uniform vec4 uWr,uWm;uniform vec3 uWp,uWt,uWf,uWf0;uniform vec2 uWv,uWo;uniform float uWc,uWs,uWtm;\n' + s.fragmentShader
      .replace('#include <roughnessmap_fragment>', `float wG=0.,wIn=0.,wFr=0.;vec3 wEm=vec3(0.),wT=vec3(1.,0.,0.),wB=vec3(0.,1.,0.);vec2 wH=vec2(.5);
{vec2 cu=vMapUv*8.,ci=floor(cu),cf=fract(cu);vec2 wl=vec2((cf.x-uWr.x)/uWr.z,1.-((1.-cf.y)-uWr.y)/uWr.w);vec2 fw=fwidth(cu)/uWr.zw+1e-4;
wIn=smoothstep(-fw.x,fw.x,wl.x)*smoothstep(-fw.x,fw.x,1.-wl.x)*smoothstep(-fw.y,fw.y,wl.y)*smoothstep(-fw.y,fw.y,1.-wl.y);
if(wIn>.001){float lod=smoothstep(.12,.7,max(fw.x,fw.y));
vec3 h=fract(sin(vec3(dot(ci,vec2(127.1,311.7)),dot(ci,vec2(269.5,183.3)),dot(ci,vec2(419.2,371.9)))+uWs)*43758.5453);wH=h.xy;
vec2 sz=uWr.zw*uWc,ed=min(wl,1.-wl)*sz;float px=max(fw.x*sz.x,fw.y*sz.y);
wFr=1.-smoothstep(.055-px,.055+px,min(ed.x,ed.y));wFr=max(wFr,1.-smoothstep(.028-px,.028+px,abs(fract(wl.x*uWp.x+.5)-.5)/uWp.x*sz.x));wFr*=1.-lod;
vec3 dp1=dFdx(vWp),dp2=dFdy(vWp);vec2 du1=dFdx(vMapUv),du2=dFdy(vMapUv);float sg=du1.x*du2.y-du2.x*du1.y<0.?-1.:1.;
wT=normalize(dp1*du2.y-dp2*du1.y+1e-9)*sg;wB=normalize(dp2*du1.x-dp1*du2.x+1e-9)*sg;
vec3 Vw=normalize(cameraPosition-vWp),Nw=normalize(cross(wT,wB));if(dot(Nw,Vw)<0.)Nw=-Nw;
vec3 rd=vec3(dot(-Vw,wT)+1e-4,dot(-Vw,wB)+1e-4,max(dot(Vw,Nw),.1)),ro=vec3(wl*sz,0.),lo=vec3(-uWm.x,-uWm.y,0.),hi=vec3(sz.x+uWm.z,sz.y+uWm.w,uWp.y);
vec3 t3=(mix(lo,hi,step(0.,rd))-ro)/rd;float tt=min(t3.x,min(t3.y,t3.z));vec3 hp=ro+rd*tt;float isB=step(t3.z,tt+1e-4),isX=step(t3.x,tt+1e-4)*(1.-isB),isY=(1.-isB)*(1.-isX);
vec3 rc=mix(vec3(.74,.66,.54),vec3(.62,.63,.66),h.z);float sh=(isB*.8+isX*.6+isY*(rd.y>0.?.95:.28))*(1.-.4*hp.z/uWp.y);
vec2 bw=(hp.xy-lo.xy)/(hi.xy-lo.xy),lq=(bw-vec2(.2+.6*h.x,.4))*vec2(2.4,3.2);float lamp=exp(-dot(lq,lq)*5.)*(isB+.5*isX+.4*isY);
sh*=1.-.5*isB*step(abs(bw.x-(.8-.6*h.x)),.16)*step(abs(bw.y-.3),.16);
float cl=h.x*.5,cr=h.y*.5;if(h.z>.6){cl=.52;cr=.52;}float cur=1.-smoothstep(cl-fw.x,cl+fw.x,wl.x)*smoothstep(cr-fw.x,cr+fw.x,1.-wl.x);
float fold=mix(.84+.16*sin(wl.x*sz.x*36.+h.z*20.),.92,lod);vec3 cc=mix(vec3(.93,.91,.86),vec3(.82,.76,.64),step(.78,fract(h.x*5.3+h.y)))*fold;
float lin_=.6+.4*smoothstep(0.,.3,(1.-wl.y)*sz.y);
vec3 inC=mix(rc*sh*uWv.x,cc*uWv.y,cur);inC=mix(inC,mix(rc*.6*uWv.x,vec3(.88,.85,.78)*uWv.y,.72),lod)*lin_*uWt;
diffuseColor.rgb=mix(diffuseColor.rgb,mix(inC,uWf,wFr),wIn);wG=wIn*(1.-wFr);
float on=step(1.-uWo.x,fract(h.x*7.31+h.y*3.17+h.z));vec3 wc=mix(vec3(1.,.7,.4),vec3(1.,.86,.68),h.y);float tv=step(.9,fract(h.z*9.7+h.x));
wc=mix(wc,vec3(.5,.68,1.)*(.65+.35*sin(uWtm*(3.+h.x*9.)+h.y*40.)*sin(uWtm*1.7+h.x*20.)),tv);
vec3 e=mix(rc*sh*(.3+2.4*lamp)*wc,cc*wc*(.5+.5*lamp)*mix(1.,.55,uWp.z),cur);e=mix(e,wc*.5,lod);wEm=e*on*uWo.y*wG;}}
#include <roughnessmap_fragment>`)
      .replace('#include <metalnessmap_fragment>', '#include <metalnessmap_fragment>\nroughnessFactor=mix(roughnessFactor,mix(.05,.4,wFr),wIn);metalnessFactor*=1.-wIn;')
      .replace('#include <emissivemap_fragment>', '#include <emissivemap_fragment>\ntotalEmissiveRadiance+=wEm;normal=normalize(mix(normal,nonPerturbedNormal+(viewMatrix*vec4(wT*(wH.x-.5)+wB*(wH.y-.5),0.)).xyz*.03,wG));')
      .replace('#include <lights_physical_fragment>', '#include <lights_physical_fragment>\nmaterial.specularColor=mix(material.specularColor,uWf0,wG);');
  };
};

/* Focos, bulbos y halos: un solo sistema de puntos por edificio */
LV.bulbMat = new THREE.ShaderMaterial({
  transparent: true, depthWrite: false, blending: THREE.AdditiveBlending,
  uniforms: { uTime: LV.u.time, uH: LV.u.h, uGlow: LV.u.glow, uFog: LV.u.fogD },
  vertexShader: `attribute vec3 color;attribute vec4 aP;uniform float uTime,uH,uGlow,uFog;varying vec3 vC;
  void main(){float s=1.,p=uTime*aP.z+aP.y;
  if(aP.w>2.5)s=step(.94,fract(p));else if(aP.w>1.5)s=.25+.75*pow(.5+.5*sin(6.2832*p),3.);else if(aP.w>.5)s=step(.5,fract(p));
  vec4 m=modelViewMatrix*vec4(position,1.);gl_Position=projectionMatrix*m;float d=-m.z,z=aP.x*uH/max(d,.1);
  gl_PointSize=clamp(z,1.5,240.);vC=color*(.12+.88*s)*uGlow*clamp(z/1.5,.12,1.)*exp(-d*uFog*.6);}`,
  fragmentShader: `varying vec3 vC;void main(){float d=length(gl_PointCoord-.5)*2.;float a=max(0.,1.-d);gl_FragColor=vec4(vC*(a*a+.8*smoothstep(.45,.2,d)),1.);}`
});
/* Halos muy suaves (sin núcleo) */
LV.haloMat = LV.bulbMat.clone();
LV.haloMat.uniforms = LV.bulbMat.uniforms;
LV.haloMat.fragmentShader = `varying vec3 vC;void main(){float d=length(gl_PointCoord-.5)*2.;float a=max(0.,1.-d);gl_FragColor=vec4(vC*a*a*.5,1.);}`;

LV.points = (arr, mat) => {
  const n = arr.length, p = new Float32Array(n * 3), c = new Float32Array(n * 3), q = new Float32Array(n * 4);
  arr.forEach((b, i) => { p.set(b.p, i * 3); c.set(b.c, i * 3); q.set(b.q, i * 4); });
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.BufferAttribute(p, 3)); g.setAttribute('color', new THREE.BufferAttribute(c, 3)); g.setAttribute('aP', new THREE.BufferAttribute(q, 4));
  return new THREE.Points(g, mat || LV.bulbMat);
};

const v = new THREE.Vector3(), m4 = new THREE.Matrix4(), m5 = new THREE.Matrix4(), n3 = new THREE.Matrix3(), eu = new THREE.Euler(), qu = new THREE.Quaternion(), one = new THREE.Vector3(1, 1, 1);

/* Kit: se van agregando piezas en coordenadas locales y al final sale una malla por material */
LV.Kit = class {
  constructor(x = 0, z = 0, ry = 0, s = 1) {
    this.M = new THREE.Matrix4().makeRotationY(ry).scale(new THREE.Vector3(s, s, s)).setPosition(x, 0, z); this.M0 = this.M.clone(); this.ry = ry; this.s = s;
    this.parts = new Map(); this.pts = []; this.halos = []; this.extra = [];
    this.segs = []; this.floors = []; this.spots = []; this.anims = []; this.group = new THREE.Group();
  }
  /* marco propio dentro del lote: posición, giro y escala */
  sub(x, z, ry, f, fn, y = 0) { const M = this.M, s = this.s; this.M = M.clone().multiply(new THREE.Matrix4().makeRotationY(ry).scale(new THREE.Vector3(f, f, f)).setPosition(x, y, z)); this.s = s * f; fn(this); this.M = M; this.s = s; return this; }
  /* marco puesto sobre la avenida: s = metros desde el letrero, l = metros al costado (este positivo); +z mira a la calle */
  on(s, l, turn, f, fn, y = 0) { const p = LV.P(s), M = this.M, k = this.s, e = l < 0 ? 1 : -1; this.M = new THREE.Matrix4().makeRotationY(Math.atan2(p.nx * e, p.nz * e) + turn).scale(new THREE.Vector3(f, f, f)).setPosition(p.x + p.nx * l, y, p.z + p.nz * l); this.s = f; fn(this); this.M = M; this.s = k; return this; }
  /* marco en coordenadas de mundo */
  sub0(x, z, ry, f, fn, y = 0) { const M = this.M, k = this.s; this.M = new THREE.Matrix4().makeRotationY(ry).scale(new THREE.Vector3(f, f, f)).setPosition(x, y, z); this.s = f; fn(this); this.M = M; this.s = k; return this; }
  spotAt(s, l, r, o) { const p = LV.at(s, l); this.spots.push({ x: p.x, y: 0, z: p.z, r, ...o }); return this; }
  /* dibuja con otra escala alrededor de un punto (puertas a tamaño humano, letreros) */
  at(x, z, f, fn) { const M = this.M, s = this.s; this.M = M.clone().multiply(new THREE.Matrix4().makeScale(f, f, f).setPosition(x, 0, z)); this.s = s * f; fn(); this.M = M; this.s = s; return this; }
  w(x, y, z) { return v.set(x, y, z).applyMatrix4(this.M).clone(); }
  add(mat, geo, x, y, z, c = 0xffffff, o = {}) {
    let b = this.parts.get(mat);
    if (!b) this.parts.set(mat, b = { p: [], n: [], u: [], c: [], l: [], i: [] });
    if (o.flat) { if (geo.index) geo = geo.toNonIndexed(); geo.computeVertexNormals(); }
    geo.computeBoundingBox();
    const y0 = geo.boundingBox.min.y, hh = (geo.boundingBox.max.y - y0) || 1;
    eu.set(o.rx || 0, o.ry || 0, o.rz || 0, 'YXZ'); qu.setFromEuler(eu);
    m4.compose(v.set(x, y, z), qu, o.s ? new THREE.Vector3(...o.s) : one); m5.multiplyMatrices(this.M, m4); n3.getNormalMatrix(m5);
    const ca = Array.isArray(c) ? lin(c[0]) : lin(c), cb = Array.isArray(c) ? lin(c[1]) : ca, k = o.k || 1;
    const la = Array.isArray(o.lit) ? o.lit[0] : o.lit || 0, lb = Array.isArray(o.lit) ? o.lit[1] : la;
    const P = geo.attributes.position, N = geo.attributes.normal, U = geo.attributes.uv, off = b.p.length / 3;
    const us = o.uv ? o.uv[0] : 1, vs = o.uv ? o.uv[1] : 1, VC = o.vc && geo.attributes.color, VL = o.vc && geo.attributes.aLit, tn = o.tint !== undefined ? lin(o.tint) : [1, 1, 1];
    for (let i = 0; i < P.count; i++) {
      const t = (P.getY(i) - y0) / hh;
      v.fromBufferAttribute(P, i).applyMatrix4(m5); b.p.push(v.x, v.y, v.z);
      v.fromBufferAttribute(N, i).applyMatrix3(n3).normalize(); b.n.push(v.x, v.y, v.z);
      if (U) b.u.push(U.getX(i) * us, U.getY(i) * vs); else b.u.push(0, 0);
      if (VC) { b.c.push(VC.getX(i) * k * tn[0], VC.getY(i) * k * tn[1], VC.getZ(i) * k * tn[2]); b.l.push(VL.getX(i) * o.litK); continue; }
      b.c.push((ca[0] + (cb[0] - ca[0]) * t) * k, (ca[1] + (cb[1] - ca[1]) * t) * k, (ca[2] + (cb[2] - ca[2]) * t) * k);
      b.l.push(la + (lb - la) * t);
    }
    if (geo.index) for (let i = 0; i < geo.index.count; i++) b.i.push(off + geo.index.getX(i));
    else for (let i = 0; i < P.count; i++) b.i.push(off + i);
    return this;
  }
  /* caja apoyada en y; UV en metros para que las ventanas no se estiren */
  box(mat, x, y, z, w, h, d, c, o = {}) {
    const g = new THREE.BoxGeometry(w, h, d); g.translate(0, h / 2, 0);
    if (mat.userData.tile) {
      const T = mat.userData.tile, U = g.attributes.uv, dim = [[d, h], [d, h], [w, d], [w, d], [w, h], [w, h]];
      for (let f = 0; f < 6; f++) for (let i = 0; i < 4; i++) { const j = f * 4 + i; if (f === 2 || f === 3) U.setXY(j, 0, 0); else U.setXY(j, Math.round(U.getX(j) * dim[f][0] * this.s / T * 8) / 8, U.getY(j) * dim[f][1] * this.s / T); }
    }
    this.add(mat, g, x, y, z, c, o);
    if (o.col) this.wall(x, z, w, d, o.colY0, o.colY1);
    return this;
  }
  cyl(mat, x, y, z, r0, r1, h, c, o = {}) {
    const g = new THREE.CylinderGeometry(r1, r0, h, o.seg || 14, 1, !!o.open, o.a0 || 0, o.a1 || Math.PI * 2); g.translate(0, h / 2, 0);
    if (mat.userData.tile) { const T = mat.userData.tile; o = { uv: [Math.max(1, Math.round((o.a1 || 6.283) * Math.max(r0, r1) * this.s / T * 8) / 8), h * this.s / T], ...o }; }
    this.add(mat, g, x, y, z, c, o);
    if (o.col) this.wall(x, z, r0 * 1.7, r0 * 1.7);
    return this;
  }
  sph(mat, x, y, z, r, c, o = {}) {
    return this.add(mat, new THREE.SphereGeometry(r, o.seg || 16, o.seg2 || 10, 0, 6.2832, 0, o.half ? Math.PI / 2 : Math.PI), x, y, z, c, o);
  }
  pyr(mat, x, y, z, w, h, c, o = {}) {
    const g = new THREE.CylinderGeometry((o.top || 0) / Math.SQRT2, w / Math.SQRT2, h, 4, 1).toNonIndexed(); g.rotateY(Math.PI / 4); g.translate(0, h / 2, 0); g.computeVertexNormals();
    return this.add(mat, g, x, y, z, c, o);
  }
  /* perfil 2D extruido (frontones, arcos, barcos...) */
  ext(mat, pts, d, x, y, z, c, o = {}) {
    const s = new THREE.Shape(pts.map(p => new THREE.Vector2(p[0], p[1])));
    (o.holes || []).forEach(h => s.holes.push(new THREE.Path(h.map(p => new THREE.Vector2(p[0], p[1])))));
    const g = new THREE.ExtrudeGeometry(s, { depth: d, bevelEnabled: false }); g.translate(0, 0, -d / 2);
    return this.add(mat, g, x, y, z, c, o);
  }
  /* muro con n arcos */
  arcade(mat, x, y, z, w, h, d, n, c, o = {}) {
    const bw = w / n, ow = bw * (o.open || .68), holes = [], pt = o.pointed;
    for (let i = 0; i < n; i++) {
      const cx = -w / 2 + bw * (i + .5), r = ow / 2, sp = h * (o.rise || .82) - r, H = [[cx - r, .01], [cx - r, sp]];
      for (let a = 1; a < 9; a++) { const t = a / 9 * Math.PI; H.push([cx - Math.cos(t) * r, sp + Math.sin(t) * r * (pt ? 1 + .35 * Math.sin(t) ** 6 : 1)]); }
      H.push([cx + r, sp], [cx + r, .01]); holes.push(H);
    }
    return this.ext(mat, [[-w / 2, 0], [w / 2, 0], [w / 2, h], [-w / 2, h]], d, x, y, z, c, { ...o, holes });
  }
  tube(mat, pts, r, c, o = {}) {
    const cv = new THREE.CatmullRomCurve3(pts.map(p => new THREE.Vector3(...p)), !!o.closed, 'catmullrom', o.ten ?? .5);
    return this.add(mat, new THREE.TubeGeometry(cv, o.n || pts.length * 6, r, o.seg || 6, !!o.closed), 0, 0, 0, c, o);
  }
  beamTo(mat, a, b, t, c, o = {}) {
    const A = new THREE.Vector3(...a), B = new THREE.Vector3(...b), L = A.distanceTo(B), g = new THREE.BoxGeometry(t, t, L);
    g.applyMatrix4(new THREE.Matrix4().lookAt(A, B, new THREE.Vector3(0, 1, .001))); 
    return this.add(mat, g, (a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2, c, o);
  }
  column(x, z, h, r = .5, c = 0xf3ead8, lit = [.7, .25], y = 0) {
    this.box(M.solid, x, y, z, r * 2.6, h * .05, r * 2.6, c, { lit }); this.cyl(M.solid, x, y + h * .05, z, r, r * .85, h * .88, c, { lit, seg: 10 });
    return this.box(M.solid, x, y + h * .93, z, r * 2.7, h * .07, r * 2.7, c, { lit: lit[1] || .3 });
  }
  pediment(x, y, z, w, h, d, c, lit = .4) { return this.ext(M.solid, [[-w / 2, 0], [w / 2, 0], [0, h]], d, x, y, z, c, { lit }); }
  dome(x, y, z, r, c, o = {}) { return this.sph(o.mat || M.solid, x, y, z, r, c, { half: true, lit: .4, s: [1, o.sy || 1, 1], ...o }); }
  tri(mat, x, z, o) { // torre de tres alas, el sello de los megaresorts de los 90
    const { h, len, wid, c = 0xffffff, a0 = Math.PI / 2, cap, y = 0, lit = [.25, .05] } = o;
    for (let i = 0; i < 3; i++) {
      const a = a0 + i * 2.0944, cx = x + Math.cos(a) * len / 2, cz = z + Math.sin(a) * len / 2;
      this.box(mat, cx, y, cz, len, h, wid, c, { ry: -a, lit });
      if (cap) { this.box(M.solid, cx, y + h, cz, len + 1, 2.2, wid + 1, cap, { ry: -a, lit: .9 }); this.cyl(M.solid, x + Math.cos(a) * len, y, z + Math.sin(a) * len, wid * .5, wid * .5, h + 2, cap, { lit: [.5, .5], seg: 12 }); }
    }
    this.cyl(mat, x, y, z, wid * .75, wid * .75, h + 3, c, { lit });
    return this;
  }
  stairs(x, z, w, n, d, c) { for (let i = 0; i < n; i++) this.box(M.solid, x, 0, z - i * d / 2 - d / 2 * (n - i) / 2, w - i * .4, .16 * (i + 1), d * (n - i) / 2, c, { lit: .35 }); return this; }
  /* luces */
  bulb(x, y, z, c, size = .5, o = {}) { const p = this.w(x, y, z), k = o.k || 1; this.pts.push({ p: [p.x, p.y, p.z], c: lin(c).map(q => q * k), q: [size * this.s, o.ph || 0, o.sp || 0, o.mode || 0] }); return this; }
  halo(x, y, z, c, size = 12, k = .5) { const p = this.w(x, y, z); this.halos.push({ p: [p.x, p.y, p.z], c: lin(c).map(q => q * k), q: [size * this.s, 0, 0, 0] }); return this; }
  /* hilera de focos con efecto de persecución */
  run(a, b, n, c, size = .45, o = {}) {
    for (let i = 0; i < n; i++) { const t = n === 1 ? .5 : i / (n - 1); this.bulb(a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t, Array.isArray(c) ? c[i % c.length] : c, size, { mode: 1, sp: -1.2, ph: i / (o.per || 4), ...o }); }
    return this;
  }
  frame(x, y, z, w, h, c, size = .5, step = 1.4, o = {}) {
    const nx = Math.round(w / step), ny = Math.round(h / step);
    this.run([x - w / 2, y, z], [x + w / 2, y, z], nx, c, size, o); this.run([x + w / 2, y, z], [x + w / 2, y + h, z], ny, c, size, o);
    this.run([x + w / 2, y + h, z], [x - w / 2, y + h, z], nx, c, size, o); return this.run([x - w / 2, y + h, z], [x - w / 2, y, z], ny, c, size, o);
  }
  neon(pts, c, r = .12, o = {}) { return this.tube(M.glow, pts, r, c, { k: o.k || 2.2, ten: o.ten ?? .5, ...o }); }
  strip(x, y, z, w, h, d, c, k = 1.8) { return this.box(M.glow, x, y, z, w, h, d, c, { k }); }
  pool(x, z, r, c, k = .5, y = .06) { const g = new THREE.PlaneGeometry(r * 2, r * 2); g.rotateX(-Math.PI / 2); return this.add(M.pool, g, x, y, z, c, { k }); }
  /* colisiones: cuatro muros en metros de mundo; pisos: rectángulo orientado */
  wall(x, z, w, d, y0 = -5, y1 = 62) {
    const q = [[-1, -1], [1, -1], [1, 1], [-1, 1]].map(([a, b]) => this.w(x + a * w / 2, 0, z + b * d / 2)), Y0 = y0 < 0 ? y0 : y0 * this.s, Y1 = y1 * this.s;
    for (let i = 0; i < 4; i++) { const a = q[i], b = q[(i + 1) % 4]; this.segs.push([a.x, a.z, b.x, b.z, Y0, Y1]); } return this;
  }
  floor(x, z, w, d, h0, h1 = h0, axis = 'z') { // h0 en el extremo -axis local, h1 en +axis
    const c = this.w(x, 0, z), a = this.w(x + w / 2, 0, z), b = this.w(x, 0, z + d / 2), hw = Math.hypot(a.x - c.x, a.z - c.z), hd = Math.hypot(b.x - c.x, b.z - c.z);
    this.floors.push({ x: c.x, z: c.z, ux: (a.x - c.x) / hw, uz: (a.z - c.z) / hw, vx: (b.x - c.x) / hd, vz: (b.z - c.z) / hd, hw, hd, h0: h0 * this.s, h1: h1 * this.s, axis }); return this;
  }
  spot(x, z, r, o, y = 0) { const p = this.w(x, y, z); this.spots.push({ x: p.x, y: p.y, z: p.z, r, ry: Math.atan2(this.M.elements[8], this.M.elements[10]), ...o }); return this; }
  /* letrero con lienzo */
  sign(text, x, y, z, w, h, o = {}) {
    const m = new THREE.Mesh(new THREE.PlaneGeometry(w, h), LV.signMat(text, w / h, w * h > 26 ? { ...o, hi: 1 } : o));
    m.position.set(x, y + h / 2, z); m.rotation.set(o.rx || 0, o.ry || 0, o.rz || 0, 'YXZ'); const L = [m];
    if (o.back) { const b = new THREE.Mesh(m.geometry, m.material); b.position.set(x - Math.sin(o.ry || 0) * o.back, y + h / 2, z - Math.cos(o.ry || 0) * o.back); b.rotation.y = (o.ry || 0) + Math.PI; L.push(b); }
    L.forEach(q => { q.updateMatrix(); q.matrixAutoUpdate = false; q.matrix.premultiply(this.M); (this.world = this.world || []).push(q); });
    return this;
  }
  /* cartelera ilustrada a mano (LV.ART), con acabado de foco o impreso */
  art(name, x, y, z, w, h, o = {}) { const key = 'art' + name; let mt = signs.get(key); if (!mt) { const W = 512, H = Math.round(512 * h / w), A = LV.ART[name], map = LV.tex(W, H, g => { if (!A.led) return A.f(g, W, H); const n = A.led, m = Math.round(n * h / w), c = document.createElement('canvas'); c.width = n * 4; c.height = m * 4; const q = c.getContext('2d'); A.f(q, n * 4, m * 4); const d = document.createElement('canvas'); d.width = n; d.height = m; const e = d.getContext('2d'); e.drawImage(c, 0, 0, n, m); const px = e.getImageData(0, 0, n, m).data; g.fillStyle = '#0c0808'; g.fillRect(0, 0, W, H); const p = W / n; for (let j = 0; j < m; j++) for (let i = 0; i < n; i++) { const k = (j * n + i) * 4; g.fillStyle = `rgb(${px[k]},${px[k + 1]},${px[k + 2]})`; g.beginPath(); g.arc((i + .5) * p, (j + .5) * p, p * .42, 0, 7); g.fill(); } }, false); mt = new THREE.MeshBasicMaterial({ map }); mt.userData.k = A.k || 1.1; mt.color.setScalar(mt.userData.k); signs.set(key, mt); } const m = new THREE.Mesh(new THREE.PlaneGeometry(w, h), mt); m.position.set(x, y + h / 2, z); m.rotation.y = o.ry || 0; m.updateMatrix(); m.matrixAutoUpdate = false; m.matrix.premultiply(this.M); (this.world = this.world || []).push(m); return this; }
  mdl(name, x, y, z, s = 1, ry = 0, o = {}) { if (LV.mobile && window.MODELOS[name + '_ch']) name += '_ch'; const m = LV.model(name); for (const k of ['solid', 'glow']) if (m[k]) this.add(k === 'glow' ? M.glow : o.mat || M.solid, m[k], x, y, z, 0xffffff, { s: [s, s, s], ry, vc: 1, k: k === 'glow' ? o.gk || 1.6 : 1, tint: o.c, litK: o.lit ?? 1 }); return this; }
  obj(o3) { let g = this.extra.find(e => e.M === this.M); if (!g) { g = { M: this.M, g: new THREE.Group() }; g.g.matrixAutoUpdate = false; g.g.matrix.copy(this.M); this.extra.push(g); } g.g.add(o3); if (o3.u) o3.u.uSz.value *= this.s; return o3; }
  build() {
    const G = this.group;
    for (const [mat, b] of this.parts) {
      const g = new THREE.BufferGeometry();
      g.setAttribute('position', new THREE.Float32BufferAttribute(b.p, 3)); g.setAttribute('normal', new THREE.Float32BufferAttribute(b.n, 3));
      g.setAttribute('uv', new THREE.Float32BufferAttribute(b.u, 2)); g.setAttribute('color', new THREE.Float32BufferAttribute(b.c, 3)); g.setAttribute('aLit', new THREE.Float32BufferAttribute(b.l, 1));
      g.setIndex(b.p.length / 3 > 65535 ? new THREE.Uint32BufferAttribute(b.i, 1) : new THREE.Uint16BufferAttribute(b.i, 1));
      const mesh = new THREE.Mesh(g, mat); if (mat === M.beam || mat === M.glass) mesh.renderOrder = 3; if (mat === M.pool) mesh.renderOrder = 1; G.add(mesh);
    }
    if (this.pts.length) { const p = LV.points(this.pts); p.renderOrder = 4; G.add(p); }
    if (this.halos.length) { const p = LV.points(this.halos, LV.haloMat); p.renderOrder = 5; G.add(p); }
    this.extra.forEach(e => G.add(e.g));
    (this.world || []).forEach(q => G.add(q)); this.parts = null; return this;
  }
};
/* Decodifica los modelos que exporta blender/modelos.py */
const b64 = (s, A) => { const b = atob(s), u = new Uint8Array(b.length); for (let i = 0; i < b.length; i++) u[i] = b.charCodeAt(i); return new A(u.buffer); };
const S2L = new Float32Array(256); for (let i = 0; i < 256; i++) { const c = i / 255; S2L[i] = c < .04045 ? c / 12.92 : Math.pow((c + .055) / 1.055, 2.4); }
const models = LV.models = {};
LV.model = name => {
  if (models[name]) return models[name]; const R = window.MODELOS[name], out = {};
  for (const k of ['solid', 'glow']) { const q = R[k]; if (!q) continue; const p = b64(q.p, Int16Array), n = b64(q.n, Int8Array), c = b64(q.c, Uint8Array), N = p.length / 3, P = new Float32Array(N * 3), Nn = new Float32Array(N * 3), C2 = new Float32Array(N * 3), L = new Float32Array(N), sc = R.s / 32767;
    for (let i = 0; i < N * 3; i++) { P[i] = p[i] * sc; Nn[i] = n[i] / 127; } for (let i = 0; i < N; i++) { C2[i * 3] = S2L[c[i * 4]]; C2[i * 3 + 1] = S2L[c[i * 4 + 1]]; C2[i * 3 + 2] = S2L[c[i * 4 + 2]]; L[i] = c[i * 4 + 3] / 255 * 2; }
    const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.BufferAttribute(P, 3)); g.setAttribute('normal', new THREE.BufferAttribute(Nn, 3)); g.setAttribute('color', new THREE.BufferAttribute(C2, 3)); g.setAttribute('aLit', new THREE.BufferAttribute(L, 1)); if (q.e) g.userData.e = b64(q.e, Uint8Array); g.setIndex(new THREE.BufferAttribute(b64(q.i, q.w === 2 ? Uint16Array : Uint32Array), 1)); out[k] = g; }
  return models[name] = out;
};
LV.modelMesh = (name, mat = M.prop) => { const m = LV.model(name), g = new THREE.Group(); if (m.solid) g.add(new THREE.Mesh(m.solid, mat)); if (m.glow) g.add(new THREE.Mesh(m.glow, M.glow)); return g; };
LV.dispose = g => g.traverse(o => { if (o.geometry && !o.userData.keep) o.geometry.dispose(); });

const signs = new Map();
LV.ART = {
  ojos: { k: 1, f(g, W, H) { const l = g.createLinearGradient(0, 0, W, H); l.addColorStop(0, '#0b1c4a'); l.addColorStop(.5, '#1f4f9c'); l.addColorStop(1, '#0a1436'); g.fillStyle = l; g.fillRect(0, 0, W, H); g.save(); g.translate(W * .5, H * .66); g.rotate(-.1); const f = g.createRadialGradient(0, -H * .05, 10, 0, 0, W * .5); f.addColorStop(0, '#9fc6ee'); f.addColorStop(.6, '#4a80c8'); f.addColorStop(1, 'rgba(20,50,120,0)'); g.fillStyle = f; g.beginPath(); g.ellipse(0, 0, W * .5, H * .4, 0, 0, 7); g.fill(); for (const s of [-1, 1]) { g.save(); g.translate(s * W * .2, -H * .02); g.fillStyle = '#eef4fb'; g.beginPath(); g.moveTo(-W * .13, 0); g.quadraticCurveTo(0, -H * .16, W * .13, 0); g.quadraticCurveTo(0, H * .12, -W * .13, 0); g.fill(); g.fillStyle = '#1b7fc4'; g.beginPath(); g.arc(0, -H * .02, H * .072, 0, 7); g.fill(); g.fillStyle = '#04070f'; g.beginPath(); g.arc(0, -H * .02, H * .036, 0, 7); g.fill(); g.fillStyle = '#fff'; g.beginPath(); g.arc(H * .02, -H * .045, H * .014, 0, 7); g.fill(); g.strokeStyle = '#08142e'; g.lineWidth = H * .03; g.beginPath(); g.moveTo(-W * .14, 0); g.quadraticCurveTo(0, -H * .17, W * .14, 0); g.stroke(); g.lineWidth = H * .045; g.beginPath(); g.moveTo(-W * .13, -H * .13); g.quadraticCurveTo(s * W * .03, -H * .28, W * .14, -H * .17); g.stroke(); g.restore(); } g.restore(); g.fillStyle = '#fff'; g.textAlign = 'center'; g.font = `${H * .2}px "Playfair Display"`; g.fillText('MYSTÈRE', W / 2, H * .24); g.font = `700 ${H * .065}px "Barlow Condensed"`; g.fillText('EL CIRCO DE AUTOR · DESDE 1993', W / 2, H * .335); } },
  loro: { led: 64, k: 1.5, f(g, W, H) { g.fillStyle = '#5a3a28'; g.fillRect(0, 0, W, H); g.fillStyle = '#d02418'; const e = (x, y, a, b, r, c) => { g.fillStyle = c; g.beginPath(); g.ellipse(W * x, H * y, W * a, H * b, r, 0, 7); g.fill(); }; e(.3, .7, .2, .42, .3, '#c41c14'); e(.36, .33, .17, .24, 0, '#e2281c'); e(.42, .34, .085, .13, 0, '#f6ece0'); e(.42, .31, .024, .036, 0, '#0a0a0a'); g.fillStyle = '#1a1410'; g.beginPath(); g.moveTo(W * .5, H * .22); g.quadraticCurveTo(W * .64, H * .3, W * .55, H * .56); g.quadraticCurveTo(W * .5, H * .44, W * .49, H * .42); g.fill(); e(.2, .78, .1, .3, .35, '#2a5ad0'); e(.24, .72, .09, .22, .35, '#f0b820'); g.strokeStyle = '#6a4a24'; g.lineWidth = W * .03; g.beginPath(); g.moveTo(W * .82, H); g.quadraticCurveTo(W * .8, H * .7, W * .84, H * .42); g.stroke(); g.strokeStyle = '#2fae3c'; g.lineWidth = W * .035; for (const [x, y] of [[.68, .36], [.7, .56], [.84, .2], [.97, .34], [.98, .56]]) { g.beginPath(); g.moveTo(W * .84, H * .42); g.quadraticCurveTo(W * (x + .84) / 2, H * (y - .1), W * x, H * y); g.stroke(); } } },
};
LV.signMat = (text, ratio, o) => {
  const key = text + '|' + ratio.toFixed(2) + JSON.stringify(o);
  if (signs.has(key)) return signs.get(key);
  const hi = o.hi && !LV.mobile ? 2 : 1, H = (ratio > 6 ? 64 : ratio < .5 ? 512 : 128) * hi, W = LV.clamp(Math.round(H * ratio), 48, 1024 * hi), lines = text.split('\n');
  const vert = o.vertical, font = o.font || 'Righteous';
  const map = LV.tex(W, H, g => {
    const { bg, fg = '#fff', edge } = o;
    if (bg) { if (Array.isArray(bg)) { const l = g.createLinearGradient(0, 0, 0, H); bg.forEach((q, i) => l.addColorStop(i / (bg.length - 1), q)); g.fillStyle = l; } else g.fillStyle = bg; g.fillRect(0, 0, W, H); }
    if (edge) { g.strokeStyle = edge; g.lineWidth = Math.max(3, H * .05); g.strokeRect(g.lineWidth / 2, g.lineWidth / 2, W - g.lineWidth, H - g.lineWidth); }
    g.textAlign = 'center'; g.textBaseline = 'middle'; g.lineJoin = 'round';
    const put = (t, cx, cy, size, max) => {
      g.font = `${size}px ${font}, sans-serif`; const tw = g.measureText(t).width; g.save(); g.translate(cx, cy); if (tw > max) g.scale(max / tw, 1);
      if (o.halo) { g.shadowColor = o.halo; g.shadowBlur = size * .35; }
      if (o.stroke) { g.strokeStyle = o.stroke; g.lineWidth = size * .14; g.strokeText(t, 0, 0); }
      g.fillStyle = fg; g.fillText(t, 0, 0); g.restore();
    };
    if (vert) { const L = [...text], s = Math.min(H / L.length * .92, W * .95); L.forEach((ch, i) => put(ch, W / 2, H * (i + .5) / L.length, s, W * .9)); }
    else { const n = lines.length, s = H / n * .74; lines.forEach((t, i) => put(t, W / 2, H * (i + .52) / n, s, W * .92)); }
  }, false);
  const m = new THREE.MeshBasicMaterial({ map, transparent: !o.bg, alphaTest: o.bg ? 0 : .08, side: THREE.FrontSide }); m.color.setScalar(o.k || 1.35); m.userData.k = o.k || 1.35;
  signs.set(key, m); return m;
};
LV.signs = signs;

/* Agua: reflejo plano de la escena con ondas; sin reflejo cae a color del cielo */
LV.water = (w, d, o = {}) => { if (Array.isArray(w)) o = d || {};
  const mat = new THREE.ShaderMaterial({
    uniforms: { uT: D.time, uA: { value: new THREE.Color(o.deep || 0x06202c) }, uB: { value: new THREE.Color(o.light || 0x3fb6c8) }, uL: D.lit, uG: { value: new THREE.Color(o.glint || 0xffd9a0) }, uRT: D.rTex, uRM: D.rMat, uRO: D.rOn, uN: D.dn, uF: D.fogC, uFd: D.fogD },
    vertexShader: `uniform mat4 uRM;varying vec4 vR;varying vec3 vW;void main(){vec4 p=modelMatrix*vec4(position,1.);vW=p.xyz;vR=uRM*p;gl_Position=projectionMatrix*viewMatrix*p;}`,
    fragmentShader: `uniform float uT,uL,uRO,uFd;uniform vec3 uA,uB,uG,uF;uniform sampler2D uRT,uN;varying vec3 vW;varying vec4 vR;
    void main(){vec3 V=cameraPosition-vW;float D=length(V);V/=D;vec2 n=texture2D(uN,vW.xz*.021+uT*vec2(.006,.004)).xy+texture2D(uN,vW.zx*.047-uT*vec2(.007,.009)).xy+texture2D(uN,vW.xz*.006+uT*.003).xy-1.5;vec3 N=normalize(vec3(n.x*1.6,1.,n.y*1.6));
    float F=.03+.97*pow(1.-max(dot(N,V),0.),4.);vec3 body=mix(uA,uB,.10+.25*uL*(1.-F))*mix(1.5,1.,uL);vec3 r=mix(uB*.35,uF,.6);
    if(uRO>.5){vec2 u=vR.xy/vR.w+n*vec2(.05,.13);r=(texture2D(uRT,u).rgb+texture2D(uRT,u+vec2(0.,.012)).rgb+texture2D(uRT,u-vec2(0.,.016)).rgb)/3.;r=min(r,vec3(6.));}
    float s=pow(max(0.,1.-abs(n.x*3.+n.y*2.-.35)*2.2),18.);vec3 c=mix(body,r,clamp(F*1.1+.05,0.,1.))+uG*s*.35*uL*(1.-uRO*.6);float f=1.-exp(-uFd*uFd*D*D);gl_FragColor=vec4(mix(c,uF,f),1.);
    #include <tonemapping_fragment>
    #include <colorspace_fragment>
    }`
  });
  let g; if (Array.isArray(w)) { g = new THREE.ShapeGeometry(new THREE.Shape(w.map(p => new THREE.Vector2(p[0], -p[1])))); g.rotateX(-Math.PI / 2); } else { g = new THREE.PlaneGeometry(w, d); g.rotateX(-Math.PI / 2); }
  return new THREE.Mesh(g, mat);
};

/* Chorros en GPU: fuentes, fuego, chispas. aN = altura, dispersión, fase, grupo */
LV.jets = (noz, per, o = {}) => {
  const n = noz.length * per, P = new Float32Array(n * 3), N = new Float32Array(n * 4), D = new Float32Array(n * 3); let i = 0;
  noz.forEach((q, qi) => { for (let j = 0; j < per; j++, i++) { P.set([q.x, q.y || 0, q.z], i * 3); N.set([q.h, q.r ?? .4, (j + LV.rnd()) / per, q.g ?? qi / noz.length], i * 4); D.set([LV.rnd(-1, 1), LV.rnd(-1, 1), LV.rnd(.7, 1)], i * 3); } });
  const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.BufferAttribute(P, 3)); g.setAttribute('aN', new THREE.BufferAttribute(N, 4)); g.setAttribute('aD', new THREE.BufferAttribute(D, 3));
  const u = { uT: LV.u.time, uH: LV.u.h, uAmp: { value: 1 }, uPat: { value: new THREE.Vector4(1, 0, 0, 0) }, uSz: { value: o.size || 1 }, uSp: { value: o.speed || .5 }, uC: { value: new THREE.Color(o.c || 0xffffff) }, uC2: { value: new THREE.Color(o.c2 || o.c || 0xffffff) }, uK: { value: o.k || .5 }, uSway: { value: 0 } };
  const fire = o.kind === 'fire';
  const m = new THREE.ShaderMaterial({
    uniforms: u, transparent: true, depthWrite: false, blending: THREE.AdditiveBlending,
    vertexShader: `attribute vec4 aN;attribute vec3 aD;uniform float uT,uH,uAmp,uSz,uSp,uSway;uniform vec4 uPat;varying float vA,vT;
    void main(){float t=fract(uT*uSp+aN.z);float g=aN.w;
    float a=uPat.x*(.55+.45*sin(uT*1.6))+uPat.y*pow(.5+.5*sin(uT*2.2-g*25.),2.)+uPat.z*step(.5,fract(uT*.55+floor(g*12.)*.5))+uPat.w;
    float H=aN.x*uAmp*a;vec3 p=position;
    ${fire ? 'p.y+=H*t*aD.z;p.xz+=aD.xy*aN.y*(.35+t*1.2)*(.6+.4*sin(uT*3.+aN.z*40.));vA=(1.-t)*min(1.,H*.4);'
        : 'float y=1.-(2.*t-1.)*(2.*t-1.);p.y+=H*y*aD.z;p.xz+=aD.xy*aN.y*t*(1.+H*.03);p.x+=uSway*sin(uT*1.3+g*9.)*H*.3*t;vA=(1.-t*.75)*smoothstep(.0,.6,H);'}
    vT=t;vec4 q=modelViewMatrix*vec4(p,1.);gl_Position=projectionMatrix*q;gl_PointSize=clamp(uSz*(${fire ? '.5+t*1.4' : '1.7+t*1.1'})*uH/-q.z,1.,180.);if(vA<.01)gl_Position=vec4(2.,2.,2.,1.);}`,
    fragmentShader: `uniform vec3 uC,uC2;uniform float uK;varying float vA,vT;void main(){vec2 q=gl_PointCoord-.5;${fire ? '' : 'q.x*=2.6;'}float d=length(q)*2.;float a=max(0.,1.-d);gl_FragColor=vec4(mix(uC,uC2,vT)*a*a*vA*uK,1.);}`
  });
  const p = new THREE.Points(g, m); p.frustumCulled = false; p.renderOrder = 6; p.u = u; return p;
};
}
