'use strict';
/* Gente: una sola malla instanciada con huesos sencillos en el shader (hombro, codo, cadera, rodilla). */
{
const LV = window.LV;
// malla modelada en Blender: aB = hueso, color, accesorio, oclusión horneada
const body = name => { const g = LV.model(name).solid, e = g.userData.e, n = g.attributes.position.count, A = new Float32Array(n * 4); for (let i = 0; i < n; i++) { A[i * 4] = e[i * 4] - 1; A[i * 4 + 1] = e[i * 4 + 1] - 1; A[i * 4 + 2] = e[i * 4 + 2] - 1; A[i * 4 + 3] = e[i * 4 + 3] / 255; } return { P: g.attributes.position.array, N: g.attributes.normal.array, A, I: g.index }; };

const mat = new THREE.MeshStandardMaterial({ side: THREE.DoubleSide, roughness: .72, metalness: 0 });
const HEAD = `attribute vec4 aB;varying float vSk;attribute vec4 iArm,iLeg,iBend,iAcc;attribute vec3 iC1,iC2,iC3,iC4;varying vec3 vPC;
vec3 rX(vec3 p,float a){float s=sin(a),c=cos(a);return vec3(p.x,p.y*c+p.z*s,-p.y*s+p.z*c);}
vec3 rZ(vec3 p,float a){float s=sin(a),c=cos(a);return vec3(p.x*c-p.y*s,p.x*s+p.y*c,p.z);}
vec3 pose(vec3 p,float w){float b=aB.x;
if(b>.5&&b<4.5){bool L=b<2.5;float s=L?1.:-1.;vec3 e=vec3(.215*s,1.14,0.)*w,h=vec3(.205*s,1.4,0.)*w;
if(b==2.||b==4.)p=rX(p-e,L?iBend.x:iBend.y)+e;p=rX(p-h,L?iArm.x:iArm.y);p=rZ(p,s*(L?iArm.z:iArm.w))+h;}
else if(b>4.5){bool L=b<6.5;float s=L?1.:-1.;vec3 e=vec3(.092*s,.49,0.)*w,h=vec3(.092*s,.9,0.)*w;
if(b==6.||b==8.)p=rX(p-e,-(L?iBend.z:iBend.w))+e;p=rX(p-h,L?iLeg.x:iLeg.y);p=rZ(p,s*(L?iLeg.z:iLeg.w))+h;}
return p;}
`;
mat.onBeforeCompile = s => {
  s.vertexShader = HEAD + s.vertexShader
    .replace('#include <beginnormal_vertex>', 'vec3 objectNormal=pose(normal,0.);')
    .replace('#include <begin_vertex>', `vec3 q=position;float k=1.;if(aB.z>-.5){int i=int(aB.z+.5);k=i==0?iAcc.x:i==1?iAcc.y:i==2?iAcc.z:iAcc.w;vec3 o=i==0?vec3(0.,.97,0.):i==1?vec3(0.,1.73,0.):i==2?vec3(0.,1.4,-.12):vec3(0.,1.62,0.);q=o+(q-o)*k;}
    vec3 transformed=pose(q,1.);int c=int(aB.y+.5);vPC=c==0?iC1:c==1?(iAcc.x>.05?mix(iC3,iC2,.15):iC2):c==2?iC3:c==3?iC4:c==4?vec3(.02):c==5?iC2:c==8?iC3*vec3(.72,.36,.36):iC1;vPC*=mix(.35,1.,aB.w);vSk=c==2||c==8?1.:c==3?.5:0.;`);
  s.fragmentShader = 'varying vec3 vPC;varying float vSk;\n' + s.fragmentShader.replace('#include <color_fragment>', 'diffuseColor.rgb*=vPC;').replace('#include <roughnessmap_fragment>', '#include <roughnessmap_fragment>\nroughnessFactor=vSk>.75?.48:vSk>.25?.38:.82;').replace('#include <emissivemap_fragment>', 'totalEmissiveRadiance+=diffuseColor.rgb*emissive;'); LV.volPatch(s);
};
mat.emissive.setRGB(0, 0, 0);
const depth = new THREE.MeshDepthMaterial({ depthPacking: THREE.RGBADepthPacking, side: THREE.DoubleSide });
depth.onBeforeCompile = s => { s.vertexShader = HEAD + s.vertexShader.replace('#include <begin_vertex>', `vec3 q=position;float k=1.;if(aB.z>-.5){int i=int(aB.z+.5);k=i==0?iAcc.x:i==1?iAcc.y:i==2?iAcc.z:iAcc.w;vec3 o=i==0?vec3(0.,.97,0.):i==1?vec3(0.,1.73,0.):i==2?vec3(0.,1.4,-.12):vec3(0.,1.62,0.);q=o+(q-o)*k;}vec3 transformed=pose(q,1.);`); };
LV.peopleMat = self => { const m = mat.clone(); m.onBeforeCompile = mat.onBeforeCompile; m.emissive.setScalar(0); m.userData.self = self; m.defines = { SELF: self.toFixed(2) };
  const f = m.onBeforeCompile; m.onBeforeCompile = s => { f(s); s.fragmentShader = s.fragmentShader.replace('totalEmissiveRadiance+=diffuseColor.rgb*emissive;', 'totalEmissiveRadiance+=diffuseColor.rgb*SELF;'); }; return m; };

const skins = [0xf1c9a5, 0xe0a878, 0xc68642, 0x8d5524, 0x5c3a21, 0xffdbc4], hairs = [0x0e0a08, 0x241408, 0x4a2a12, 0xd8b860, 0xb4b4b8, 0x6a2210];
const shirts = [0xe8462f, 0xf2f2f2, 0x2f6fd0, 0x111318, 0xf5b82e, 0x2f9e63, 0xd94f9b, 0x7a4fd0, 0x9fd6e8, 0xd9c7a0, 0x8b1e2d, 0x5a6b7a], pants = [0x2b3a55, 0x1a1a1f, 0xb9a57c, 0x4a5a78, 0x6b6250, 0xe8e2d2];
LV.person = (o = {}) => {
  const fem = LV.rnd() < .5, sk = Math.floor(LV.rnd() * skins.length), hr = LV.pick(sk > 2 && sk < 5 ? [0, 0, 1, 4] : sk === 2 ? [0, 1, 1, 2, 4] : [0, 1, 2, 2, 3, 3, 4, 5]);
  return { x: 0, y: 0, z: 0, ry: 0, rx: 0, rz: 0, s: LV.rnd(.93, 1.06), aL: 0, aR: 0, sL: .08, sR: .08, lL: 0, lR: 0, oL: 0, oR: 0, eL: .15, eR: .15, kL: 0, kR: 0,
    skirt: fem && LV.rnd() < .35 ? .75 : 0, hat: LV.rnd() < .08 ? 1 : 0, feather: 0, long: fem ? 1 : 0, ph: LV.rnd(6.28),
    c1: LV.pick(shirts), c2: LV.pick(pants), c3: skins[sk], c4: hairs[hr], ...o };
};
const mx = new THREE.Matrix4(), e = new THREE.Euler(), qq = new THREE.Quaternion(), sc = new THREE.Vector3(), po = new THREE.Vector3();
const ATTR = [['iArm', 4], ['iLeg', 4], ['iBend', 4], ['iAcc', 4], ['iC1', 3], ['iC2', 3], ['iC3', 3], ['iC4', 3]];
const B = {}; LV.camPos = new THREE.Vector3();
LV.Crowd = class {
  constructor(max, self = .12, shadow = true, near = LV.mobile ? 5 : 16) {
    this.max = max; this.list = []; this.near = Math.min(max, near); this.group = new THREE.Group(); const m = LV.peopleMat(self);
    this.sets = [['persona', this.near], ['persona_lejos', max]].map(([name, n]) => { const b = B[name] = B[name] || body(name), g = new THREE.InstancedBufferGeometry(); g.setAttribute('position', new THREE.BufferAttribute(b.P, 3)); g.setAttribute('normal', new THREE.BufferAttribute(b.N, 3)); g.setAttribute('aB', new THREE.BufferAttribute(b.A, 4)); g.setIndex(b.I);
      const at = {}; for (const [k, q] of ATTR) { const a = new THREE.InstancedBufferAttribute(new Float32Array(n * q), q); a.setUsage(THREE.DynamicDrawUsage); g.setAttribute(k, a); at[k] = a; } const mesh = new THREE.InstancedMesh(g, m, n); mesh.frustumCulled = false; mesh.count = 0; mesh.castShadow = true; mesh.customDepthMaterial = depth; this.group.add(mesh); return { mesh, at, n: 0 }; });
    this.mesh = this.sets[0].mesh;
    if (shadow) { const c = new THREE.PlaneGeometry(1.15, 1.15); c.rotateX(-Math.PI / 2); this.blob = new THREE.InstancedMesh(c, LV.blobMat = LV.blobMat || new THREE.MeshBasicMaterial({ color: 0, transparent: true, opacity: .5, depthWrite: false, alphaMap: LV.mats.pool.map, polygonOffset: true, polygonOffsetFactor: -1 }), max); this.blob.frustumCulled = false; this.blob.count = 0; this.blob.renderOrder = 2; this.group.add(this.blob); }
  }
  add(o) { const p = LV.person(o); p.dirty = true; if (this.list.length < this.max) this.list.push(p); return p; }
  update() {
    const L = this.list, cp = LV.camPos; let nb = 0; this.group.updateWorldMatrix(true, false); const W = this.group.matrixWorld.elements;
    for (const p of L) { if (p.dirty) { p.dirty = false; p.k = [LV.lin(p.c1), LV.lin(p.c2), LV.lin(p.c3), LV.lin(p.c4)]; } const x = W[0] * p.x + W[8] * p.z + W[12] - cp.x, z = W[2] * p.x + W[10] * p.z + W[14] - cp.z; p.d2 = p.hide ? 1e9 : x * x + z * z; }
    const lim = L.length > this.near ? [...L].sort((a, b) => a.d2 - b.d2)[this.near - 1].d2 : 1e8; const R = Math.min(lim, this.lodR || 320); this.sets[0].n = this.sets[1].n = 0;
    for (const p of L) {
      if (p.hide) continue; const s = this.sets[p.d2 <= R && this.sets[0].n < this.near ? 0 : 1], i = s.n++, a = s.at; e.set(p.rx, p.ry, p.rz, 'YXZ'); qq.setFromEuler(e); sc.setScalar(p.s); po.set(p.x, p.y, p.z); mx.compose(po, qq, sc); s.mesh.setMatrixAt(i, mx);
      if (this.blob && !p.noShadow) { po.y = (p.gy ?? p.y) + .03; qq.identity(); mx.compose(po, qq, sc); this.blob.setMatrixAt(nb++, mx); }
      a.iArm.setXYZW(i, p.aL, p.aR, p.sL, p.sR); a.iLeg.setXYZW(i, p.lL, p.lR, p.oL, p.oR); a.iBend.setXYZW(i, p.eL, p.eR, p.kL, p.kR); a.iAcc.setXYZW(i, p.skirt, p.hat, p.feather, p.long); const k = p.k; a.iC1.setXYZ(i, ...k[0]); a.iC2.setXYZ(i, ...k[1]); a.iC3.setXYZ(i, ...k[2]); a.iC4.setXYZ(i, ...k[3]);
    }
    for (const s of this.sets) { s.mesh.count = s.n; s.mesh.visible = s.n > 0; s.mesh.instanceMatrix.needsUpdate = true; for (const k in s.at) s.at[k].needsUpdate = true; } if (this.blob) { this.blob.count = nb; this.blob.instanceMatrix.needsUpdate = true; }
  }
};
/* poses reutilizables */
LV.pose = {
  walk(p, t, sp = 1) { const s = Math.sin(t * 6.2 * sp + p.ph), a = .55 * sp; p.lL = s * a; p.lR = -s * a; p.aL = -s * a * .8; p.aR = s * a * .8; p.kL = Math.max(0, -Math.cos(t * 6.2 * sp + p.ph)) * .8 * sp; p.kR = Math.max(0, Math.cos(t * 6.2 * sp + p.ph)) * .8 * sp; p.eL = p.eR = .3; p.sL = p.sR = .08; },
  idle(p, t) { const s = Math.sin(t * 1.1 + p.ph); p.lL = p.lR = 0; p.kL = p.kR = 0; p.aL = s * .06; p.aR = -s * .06; p.eL = p.eR = .25; p.sL = p.sR = .1; p.rz = s * .012; },
  sit(p, t) { p.lL = p.lR = 1.5; p.kL = p.kR = 1.5; p.oL = p.oR = .1; const s = Math.sin(t * .8 + p.ph); p.aL = .6 + s * .08; p.aR = .6 - s * .08; p.eL = p.eR = 1; },
  cheer(p, t) { const s = Math.sin(t * 9 + p.ph); p.aL = 2.6 + s * .3; p.aR = 2.6 - s * .3; p.eL = p.eR = .3; p.sL = p.sR = .15; },
  clap(p, t) { const s = Math.sin(t * 14 + p.ph); p.aL = p.aR = 1.15; p.eL = p.eR = .9; p.sL = p.sR = -.18 + s * .14; },
  dance(p, t, k = 0) { const b = t * 4.2, s = Math.sin(b), c = Math.sin(b * .5 + k); p.lL = s * .35; p.lR = -s * .35; p.kL = Math.max(0, s) * .7; p.kR = Math.max(0, -s) * .7; p.aL = 1.4 + c * 1.2; p.aR = 1.4 - c * 1.2; p.sL = p.sR = .5 + .3 * s; p.eL = p.eR = .6; p.rz = s * .07; }
};
}
