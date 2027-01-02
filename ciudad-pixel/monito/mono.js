// Un monito armado con piezas pintadas: cada pieza se mueve por su cuenta.
// Las piezas salen de piezas.webp y piezas.json (las hace taller/atlas.py).
(function(G){
let IM,P,I,D=1,piel={};
const TONOS=[[246,196,160],[228,164,122],[206,136,92],[186,95,58],[150,82,54],[110,58,42]];
function entinta(t){               // las manos salen en gris: aqui toman el tono de piel
  if(piel[t])return piel[t];
  const c=document.createElement('canvas');let w=0,h=0,mh=0;const at={};
  for(const n in P)if(n.endsWith('*')){const q=P[n];if(w+q[2]>2048){w=0;h+=mh+1;mh=0}at[n]=[w,h];w+=q[2]+1;mh=Math.max(mh,q[3])}
  c.width=2048;c.height=h+mh+1;const x=c.getContext('2d',{willReadFrequently:true});
  for(const n in at){const q=P[n];x.drawImage(IM,q[0],q[1],q[2],q[3],at[n][0],at[n][1],q[2],q[3])}
  const d=x.getImageData(0,0,c.width,c.height),b=d.data,T=typeof t==='number'?TONOS[t]:t;
  for(let i=0;i<b.length;i+=4)if(b[i+3]){const l=b[i]/128;for(let k=0;k<3;k++)b[i+k]=l<1?T[k]*Math.pow(l,k?1.12:1):T[k]+(255-T[k])*(l-1)*.5}
  x.putImageData(d,0,0);return piel[t]={c,at};
}
const PASO=17,JUNTA=7;       // largo del paso y cuanto junta los pies al caminar
const GIRO=[[0,-.2],[.07,0],[.34,0],[.5,.34],[.6,.5],[.8,.12],[1,-.2]];   // inclinacion del tenis en el ciclo
const curva=(K,f)=>{for(let i=1;i<K.length;i++)if(f<=K[i][0]){const u=(f-K[i-1][0])/(K[i][0]-K[i-1][0]);return K[i-1][1]+(K[i][1]-K[i-1][1])*u*u*(3-2*u)}return 0};
const ANCHO=new Set(['B2','B5','B6','B8']);
function pon(c,n,tono){            // dibuja una pieza en su lugar
  let q=P[n];if(q)c.drawImage(IM,q[0],q[1],q[2],q[3],q[4]/D,q[5]/D,q[2]/D,q[3]/D);
  q=P[n+'*'];if(q){const e=entinta(tono),a=e.at[n+'*'];c.drawImage(e.c,a[0],a[1],q[2],q[3],q[4]/D,q[5]/D,q[2]/D,q[3]/D)}
}
// ropa: {cabeza,torso,abajo,tenis,gorra,tono}; pose: {v:'f'|'b'|'s', paso:0..1|null, amp, t, feliz, saluda}
function dibuja(c,o,s){
  const v=s.v,T=o.torso,B=o.abajo==='B7'&&T!=='B7'?'B1':o.abajo,Z=o.tenis,H=o.cabeza||o.torso,it=I[T][v],ib=I[B][v],iz=I[Z][v],ih=I[H][v],t=s.t||0;
  const alza=(it.h[1]-ih.h[1]),hx=it.h[0]-ih.h[0],am=s.paso==null?0:(s.amp==null?1:s.amp),res=Math.sin(t*2.3);
  if(v==='s'){
    const r=res*.8;
    pon(c,Z+'sz',o.tono);pon(c,B+'sp',o.tono);
    c.save();c.translate(0,r*.5);pon(c,T+'sa');pon(c,T+'st');pon(c,T+'si',o.tono);pon(c,T+'sd',o.tono);c.translate(hx,alza+r*.6);pon(c,H+'sh');c.restore();return;
  }
  const fy=v==='f'?.5:-.5,A0=PASO,F=s.paso||0,lados=v==='f'?['d','i']:['i','d'];      // primero el de atras
  const frac=x=>x-Math.floor(x),suave=u=>u*u*(3-2*u);
  // un pie en su ciclo: medio tiempo pisa (se va para atras parejo con el piso) y medio tiempo vuela
  const pie=f=>{f=frac(f);const u=f<.5?0:(f-.5)*2;return{s:f<.5?A0*(1-4*f):A0*(-1+2*suave(u)),l:f<.5?0:12*Math.sin(u*Math.PI)*(1.15-.5*u),g:curva(GIRO,f)}};
  const bota=am*(2.2-4.6*Math.pow(Math.sin(F*2*Math.PI),2))+(am?0:res*.5),vaiven=am*1.8*Math.sin(F*2*Math.PI);   // sube al pasar, baja al pisar; el peso va al pie que pisa
  const vx=-vaiven,y=ib.y,yT=y[0]-6;
  const pierna=l=>{
    const q=pie(F+(l==='i'?0:.5)),lado=l==='i'?1:-1,junta=JUNTA*am,px=q.s*am+lado*junta,py=q.s*fy*am-q.l*am-lado*junta*fy;
    const zx=iz['z'+l],dx=ib['z'+l][0]-zx[0],r=P[Z+v+'z'+l],g=q.g*am;
    // el tenis gira sobre la punta al despegar y sobre el talon al pisar; el tobillo se mueve con el
    let tx=0,ty=0,ex=0,ey=0;
    if(r){const x=r[4]/D,w=r[2]/D,yy=r[5]/D,h=r[3]/D;[ex,ey]=g>0?[x+w*.86,yy+h*(v==='f'?.86:.62)]:[x+w*.2,yy+h*(v==='f'?.72:.95)];const ax=zx[0]-ex,ay=zx[1]+6-ey,cg=Math.cos(g),sg=Math.sin(g);tx=ax*cg-ay*sg-ax;ty=ax*sg+ay*cg-ay}
    const zapato=()=>{c.save();c.translate(px+dx,py);c.translate(ex,ey);c.rotate(g);c.translate(-ex,-ey);pon(c,Z+v+'z'+l,o.tono);c.restore()};
    const ancho=ANCHO.has(B),j=l==='i'?2:3,k=ancho?1:Math.min(1.12,Math.max(.94,(iz.y[j]-yT)/(ib.y[j]-yT)));
    const n=B+v+'p'+l,p=P[n];if(!p)return zapato();
    // la pierna se dobla: cadera, rodilla y tobillo en una curva, dibujada por tramos
    const L=ib.y[j]+4-yT,Lk=L*k,hx=vx,hy=bota,fx=px+tx,fyy=py+ty,DX=fx-hx,DY=Lk+fyy-hy,d=Math.hypot(DX,DY),a=Lk*.505,bend=Math.sqrt(Math.max(0,a*a-d*d/4))*.62;
    const mx=(hx+fx)/2+bend,my=yT+(hy+Lk+fyy)/2+bend*fy*.5,cx=2*mx-(hx+fx)/2,cy=2*my-(yT+hy+yT+Lk+fyy)/2;
    const en=t=>t<=0?[hx,yT+hy+t*L]:t>=1?[fx,yT+Lk+fyy+(t-1)*L]:[(1-t)*(1-t)*hx+2*t*(1-t)*cx+t*t*fx,(1-t)*(1-t)*(yT+hy)+2*t*(1-t)*cy+t*t*(yT+Lk+fyy)];
    const tela=()=>{const y0=p[5]/D,y1=y0+p[3]/D,N=am?10:1,ts=[y0];for(let i=0;i<=N;i++){const y=yT+L*i/N;if(y>y0&&y<y1)ts.push(y)}ts.push(y1);
      for(let i=0;i<ts.length-1;i++){const a=ts[i],b=ts[i+1];if(b-a<.2)continue;const A=en((a-yT)/L),Q=en((b-yT)/L),sk=(Q[0]-A[0])/(b-a),sy=(Q[1]-A[1])/(b-a),b2=Math.min(y1,b+.8);
        c.save();c.transform(1,0,sk,sy,A[0]-sk*a,A[1]-sy*a);c.drawImage(IM,p[0],p[1]+(a-y0)*D,p[2],(b2-a)*D,p[4]/D,a,p[2]/D,b2-a);c.restore()}};
    if(ancho){zapato();tela()}else{tela();zapato()}
  };
  const brazo=(l,cerca)=>{
    const p=it[l];if(!p)return;const q=pie(F+(l==='i'?.5:0)),a=-q.s/A0*.24*am+(am?0:res*.012*(l==='i'?1:-1));
    c.save();c.translate(p[0],p[1]);c.rotate(a);c.translate(-p[0],-p[1]);pon(c,T+v+l,o.tono);c.restore();
  };
  const arriba=s.saluda&&v==='f'&&P[T+'fu'];
  c.save();c.translate(vx,bota);if(am)pon(c,T+v+'e');brazo(lados[0]);c.restore();
  if(am){c.save();c.translate(vx,bota);pon(c,B+v+'c',o.tono);c.restore();pierna(lados[0]);pierna(lados[1])}
  else{
    const zs=()=>{for(const l of lados){c.save();c.translate(ib['z'+l][0]-iz['z'+l][0],0);pon(c,Z+v+'z'+l,o.tono);c.restore()}};
    const k=B===Z||ANCHO.has(B)?1:Math.min(1.12,Math.max(.94,((iz.y[2]+iz.y[3])/2-yT)/((ib.y[2]+ib.y[3])/2-yT)));
    const pan=()=>{c.save();c.transform(1,0,0,k,0,yT-k*yT);pon(c,B+v+(B===T?'w':'W'),o.tono);c.restore()};
    if(ANCHO.has(B)||B===Z){zs();pan()}else{pan();zs()}
  }
  c.save();c.translate(vx,bota);
  if(v==='f')pon(c,T+v+'a');
  if(am){c.save();c.beginPath();c.rect(v==='f'?-300:0,-400,300,400);c.clip();pon(c,T+v+'e');c.restore()}
  pon(c,T+v+'t');
  if(s.espejo&&it.num){const[a,b,w,h]=it.num;c.save();c.beginPath();c.rect(a,b,w,h);c.clip();c.translate(2*a+w,0);c.scale(-1,1);pon(c,T+v+'t');c.restore()}
  if(!arriba)brazo(lados[1]);
  if(v==='b')pon(c,T+v+'a');
  c.save();c.translate(hx,alza+bota*.25+(am?0:res*.5));pon(c,H+v+'h');if(v==='f'&&s.feliz)pon(c,H+'fH');else if(v==='f'&&s.parpadea){const q=P[H+'fH'];c.beginPath();c.rect(q[4]/D,(q[5]+q[3]*.44)/D,q[2]/D,q[3]*.24/D);c.clip();pon(c,H+'fH')}
  if(o.gorra&&P[o.gorra+v+'g'])pon(c,o.gorra+v+'g');
  c.restore();
  if(arriba){const p=it.u;c.save();c.translate(p[0],p[1]);c.rotate(.16*Math.sin(t*10)-.03);c.translate(-p[0],-p[1]);pon(c,T+'fu');c.restore();pon(c,T+'fU')}
  c.restore();
}
// una prenda sola, para el aparador: tipo torso | abajo | tenis
function prenda(c,tipo,id,tono,lado){
  const n={torso:['fd','fi','ft'],abajo:['fw'],tenis:['fzd','fzi']}[tipo].flatMap(s=>[id+s,id+s+'*']).filter(k=>P[k]&&!(tipo==='torso'&&k.endsWith('*')));
  let x0=1e9,y0=1e9,x1=-1e9,y1=-1e9;for(const k of n){const q=P[k];x0=Math.min(x0,q[4]);y0=Math.min(y0,q[5]);x1=Math.max(x1,q[4]+q[2]);y1=Math.max(y1,q[5]+q[3])}
  const k=Math.min(lado*.86/(x1-x0),lado*.86/(y1-y0))*D;c.save();c.imageSmoothingQuality='high';c.translate(lado/2,lado/2);c.scale(k,k);c.translate(-(x0+x1)/2/D,-(y0+y1)/2/D);
  for(const q of{torso:['fd','ft','fi'],abajo:['fw'],tenis:['fzd','fzi']}[tipo]){const p=P[id+q];if(p)c.drawImage(IM,p[0],p[1],p[2],p[3],p[4]/D,p[5]/D,p[2]/D,p[3]/D)}c.restore();
}
G.Mono={PASO,prenda,carga(im,j){IM=im;P=j.p;I=j.i;D=j.d||1;piel={};if(D!==1){const f=o=>{for(const k in o){if(typeof o[k]==='number')o[k]/=D;else f(o[k])}};for(const k in I)for(const v of 'fbs')f(I[k][v])}},dibuja,TONOS,get P(){return P},get I(){return I}};
})(window);
