// Un lugar pintado con gente viviendo adentro. Coordenadas del dibujo: 900 x 1600. En el piso, los pasillos van sobre los ejes a=x+2y y b=2y-x.
(function(G){
const PASO=18.6*.7071*4.4,CICLO=.62;                 // lo que avanza un ciclo del paso, para que los pies no patinen
const LADO={dr:['',1],dl:['',-1],ur:['a',1],ul:['a',-1]};
// por accion: cuadro de frente, cuadro de espaldas (o nada si solo hay de frente), cuantos cuadros y cuantos por segundo
const ACC={camina:['cf','ca',12,0],corre:['corre','correa',8,16],quieto:['qf','qa',1,0],sienta:['sf','sa',1,0],tecla:['tecla','teclaa',2,5],habla:['habla','hablaa',4,3.4],trabaja:['trab','traba',4,4.5],hola:['hola',,4,7],cel:['cel','cela',2,1.6],baila:['baila','bailaa',8,8/.95],brazos:['brazos',,8,8/.95],pesa:['pesa',,4,2.6],box:['box','boxa',4,5.5],guit:['guit',,4,6],
 // con velocidad negativa: casi siempre el cuadro 0 y cada tantos segundos el 1 (un trago, un bocado)
 bebe:['bebe','bebea',2,-3.4],toma:['toma','tomaa',2,-4.2],copa:['copa','copaa',2,-4.6],scopa:['scopa','scopaa',2,-4.],come:['come','comea',2,-2.2],pizza:['pizza',,2,-2.6],taco:['taco',,2,-2.4],scel:['scel',,2,1.6],splat:['splat','splata',4,3.4],
 // en banco alto
 bsienta:['bnf','bna',1,0],bcopa:['bncopa','bncopaa',2,-4.],bplat:['bnplat','bnplata',4,3.4],bcel:['bncel','bncela',2,1.6],
 // con la tablet, de pie y sentado
 tablet:['tab','taba',2,2.2],stablet:['stab',,2,2.2]};
const UNO=new Set(['quieto','sienta','bsienta']),SENTADO=new Set(['sienta','tecla','bebe','scel','splat','scopa','bsienta','bcopa','bplat','bcel','stablet']);
const ejes=(x,y)=>[x+2*y,2*y-x],punto=(a,b)=>[(a-b)/2,(a+b)/4];
// deja solo lo que es de cierto color (una reja dorada): tono de, a; que tan vivo y que tan claro como minimo
function tono(q,c,[h0,h1,sm,vm]){const d=q.getImageData(0,0,c.width,c.height),a=d.data;for(let i=0;i<a.length;i+=4){const r=a[i],g=a[i+1],b=a[i+2],M=Math.max(r,g,b),dl=M-Math.min(r,g,b);let h=0;if(dl)h=60*(M===r?((g-b)/dl+6)%6:M===g?(b-r)/dl+2:(r-g)/dl+4);if(!(h>=h0&&h<=h1&&dl>=sm*M&&M>=vm*255))a[i+3]=0}q.putImageData(d,0,0)}
// El piso: un dibujo chico (1 punto = 4 del lugar) donde lo blanco es donde caben los dos pies. Las rutas van por una red
// sobre los ejes del piso (pasos de 6 en x y 3 en y), esquivan lo que estorba y prefieren tramos rectos.
const S=3;
class Piso{
  constructor(img){const w=img.naturalWidth||img.width,h=img.naturalHeight||img.height,c=document.createElement('canvas');c.width=w;c.height=h;const q=c.getContext('2d');q.drawImage(img,0,0);const d=q.getImageData(0,0,w,h).data;this.w=w;this.h=h;this.k=900/w;this.m=new Uint8Array(w*h);for(let i=0;i<w*h;i++)this.m[i]=d[i*4]>127?1:0}
  libre(x,y){const i=Math.floor(x/this.k),j=Math.floor(y/this.k);return i>=0&&j>=0&&i<this.w&&j<this.h&&this.m[j*this.w+i]===1}
  xy(a,b){return[2*S*(a-b),S*(a+b)]}
  nodo(x,y){const u=x/(2*S),v=y/S;return[Math.round((u+v)/2),Math.round((v-u)/2)]}
  // B: lo que estorba ahora mismo (gente parada, muebles): [x, y, radio]
  pasa(a,b,B){const x=2*S*(a-b),y=S*(a+b);if(!this.libre(x,y))return false;if(B)for(const o of B){const dx=(x-o[0])/o[2],dy=(y-o[1])*2/o[2];if(dx*dx+dy*dy<1)return false}return true}
  cerca(x,y,B){const[a0,b0]=this.nodo(x,y);for(let r=0;r<90;r++)for(let i=-r;i<=r;i++){const j=r-Math.abs(i);if(this.pasa(a0+i,b0+j,B))return[a0+i,b0+j];if(j&&this.pasa(a0+i,b0-j,B))return[a0+i,b0-j]}return null}
  // el punto de piso libre mas cercano
  junto(x,y){if(this.libre(x,y))return[x,y];const n=this.cerca(x,y);return n?this.xy(...n):[x,y]}
  ruta(x0,y0,x1,y1,B){
    const s=this.cerca(x0,y0,null),e=this.cerca(x1,y1,B);if(!s||!e)return null;
    const D=[[1,0],[-1,0],[0,1],[0,-1]],O=1024,K=(a,b,d)=>((a+O)*4096+b+O)*5+d,g=new Map(),de=new Map(),H=[];
    const mete=n=>{H.push(n);let i=H.length-1;while(i>0){const p=(i-1)>>1;if(H[p][0]<=n[0])break;H[i]=H[p];i=p}H[i]=n},
     saca=()=>{const t=H[0],n=H.pop();if(H.length){let i=0;for(;;){let c=2*i+1;if(c>=H.length)break;if(c+1<H.length&&H[c+1][0]<H[c][0])c++;if(H[c][0]>=n[0])break;H[i]=H[c];i=c}H[i]=n}return t},
     h=(a,b)=>Math.abs(a-e[0])+Math.abs(b-e[1]);
    g.set(K(s[0],s[1],4),0);mete([h(s[0],s[1]),0,s[0],s[1],4]);let fin=null,n=0;
    while(H.length&&n++<60000){const[,c,a,b,d]=saca(),k=K(a,b,d);if(c>g.get(k))continue;if(a===e[0]&&b===e[1]){fin=k;break}
      for(let i=0;i<4;i++){const na=a+D[i][0],nb=b+D[i][1];if(!this.pasa(na,nb,B))continue;const nc=c+1+(d!==4&&d!==i?4:0),nk=K(na,nb,i);if(nc<(g.get(nk)??1e9)){g.set(nk,nc);de.set(nk,k);mete([nc+h(na,nb),nc,na,nb,i])}}}
    if(fin==null)return null;
    const P=[];for(let k=fin;k!=null;k=de.get(k)){const q=Math.floor(k/5);P.unshift([Math.floor(q/4096)-O,q%4096-O,k%5])}
    const R=[];for(let i=0;i<P.length;i++)if(!i||i===P.length-1||P[i+1][2]!==P[i][2])R.push(this.xy(P[i][0],P[i][1]));
    return R}
}
class Lugar{
  constructor(fondo,datos={}){this.fondo=fondo;this.esc=datos.esc||.68;this.tapas=(datos.tapas||[]).map(t=>({...t}));this.muebles=(datos.sitios||[]).filter(s=>s.banco).map(s=>({id:s.id,tipo:s.banco,p:s.p,mira:s.mira,de:null}));this.gente=[];this.t=0;this.chispas=[];this.cam={x:450,y:800,w:900};this.piso=datos.piso?new Piso(datos.piso):null}
  // tapas: partes del dibujo que quedan enfrente de quien esta atras de ellas
  recorta(){for(const t of this.tapas){const xs=t.p.map(p=>p[0]),ys=t.p.map(p=>p[1]),x=Math.floor(Math.min(...xs)),y=Math.floor(Math.min(...ys)),w=Math.ceil(Math.max(...xs))-x,h=Math.ceil(Math.max(...ys))-y,k=this.fondo.naturalWidth/900,c=document.createElement('canvas');c.width=w*k;c.height=h*k;const q=c.getContext('2d');q.scale(k,k);q.translate(-x,-y);q.beginPath();t.p.forEach((p,i)=>i?q.lineTo(...p):q.moveTo(...p));q.clip();q.drawImage(this.fondo,0,0,900,1600);if(t.tono)tono(q,c,t.tono);t.c=c;t.r=[x,y,w,h]}}
  pon(fondo){this.fondo=fondo;this.recorta()}
  mete(persona,x,y,d='dr',o={}){const g={per:persona,x,y,d,acc:'quieto',fase:Math.random(),n:Math.random()*9,cola:[],parp:1+Math.random()*4,brinco:0,ver:1,z:0,...o};this.gente.push(g);return g}
  haz(g,...a){g.cola.push(...a)}
  // camina siguiendo los ejes del piso hasta el punto
  ve(g,x,y){const[a,b]=ejes(g.cx??g.x,g.cy??g.y),[c,e]=ejes(x,y);if(Math.random()<.5)g.cola.push({ir:punto(c,b)},{ir:[x,y]});else g.cola.push({ir:punto(a,e)},{ir:[x,y]});g.cx=x;g.cy=y}
  // lo que estorba a quien camina: la gente que esta parada y los muebles
  estorbos(g){const r=15*this.esc/.62,B=[];for(const o of this.gente)if(o!==g&&o.ver>.5&&o.x>-900&&!(o.cola[0]&&o.cola[0].ir))B.push([o.x,o.y,r]);for(const m of this.muebles)B.push([m.p[0],m.p[1],r*.9]);return B}
  // por donde se va de donde esta hasta un punto: por el piso libre si el lugar lo trae, y si no, en escuadra
  camino(g,p){const P=this.piso;if(P){const r=P.ruta(g.x,g.y,p[0],p[1],this.estorbos(g))||P.ruta(g.x,g.y,p[0],p[1],null);if(r){const u=r[r.length-1];if(!u||Math.hypot(u[0]-p[0],u[1]-p[1])>.5)r.push(p);return r}}
    const[a,b]=ejes(g.x,g.y),[c,e]=ejes(p[0],p[1]);return[Math.random()<.5?punto(c,b):punto(a,e),p]}
  avanza(dt){if(this.amb)this.amb.avanza(dt);
    this.t+=dt;const V=PASO*this.esc/CICLO;
    for(const g of this.gente){
      g.n+=dt;g.parp-=dt;if(g.parp<-.13)g.parp=1.8+Math.random()*3.4;g.brinco=Math.max(0,g.brinco-dt*2.4);
      let a=g.cola[0];while(a&&!('ir'in a)&&!('s'in a)){if(a.va){g.cola.shift();g.cola.unshift(...this.camino(g,a.va).map(p=>({ir:p})));a=g.cola[0];continue}if(a.mira)g.d=a.mira;if(a.acc)g.base=a.acc;if(a.lugar){[g.x,g.y]=a.lugar;g.cx=g.cy=null}if('z'in a)g.z=a.z;if('hondo'in a)g.hondo=a.hondo;if('trote'in a)g.trote=a.trote;if(a.fn)a.fn(g);g.cola.shift();a=g.cola[0]}
      if(!a){g.acc=g.base||'quieto';g.cx=g.cy=null;if(g.vive)g.vive(g,this);continue}
      if(a.ir){const dx=a.ir[0]-g.x,dy=a.ir[1]-g.y,l=Math.hypot(dx,dy*2)/1.4142,p=V*dt*(g.prisa||1)*(g.trote?2.1:1);if(l>.5)g.d=(dy>=0?'d':'u')+(dx>0?'r':'l');if(l<=p){g.x=a.ir[0];g.y=a.ir[1];g.cola.shift();if(!(g.cola[0]&&g.cola[0].ir))g.acc=g.base||'quieto'}else{g.x+=dx/l*p;g.y+=dy/l*p;g.acc=g.trote?'corre':'camina';g.fase=(g.fase+p/(PASO*this.esc))%1}}
      else{if(a.mira)g.d=a.mira;g.acc=a.acc||g.base||'quieto';a.s-=dt;if(a.s<=0)g.cola.shift()}
    }
    for(const c of this.chispas){c.t+=dt;c.x+=c.vx*dt;c.y+=c.vy*dt}this.chispas=this.chispas.filter(c=>c.t<c.v);
  }
  brilla(g){g.brinco=1;for(let i=0;i<20;i++){const a=i*2.4,q=26+((i*37)%30);this.chispas.push({x:g.x+Math.cos(a)*(q+14),y:g.y-20-((i*53)%135),vx:Math.cos(a)*16,vy:-14-((i*17)%24),v:.55+((i*29)%40)/100,t:0,c:['#fff6d6','#ffd86b','#ffffff','#ff9fc4'][i%4],s:1.8+(i%3)*.9})}}
  cuadro(g){const carga=g.acc==='camina'&&g.carga&&g.lleva&&(G.Gente.cosas[g.lleva+'-'+g.per.sexo]||{poses:{}}).poses.lf0,[fr,at,n,v]=carga?['lf','la',12,0]:ACC[g.acc],[lado,e]=LADO[g.d],atras=lado&&at,i=g.acc==='camina'?Math.floor(g.fase*12)%12:v<0?((g.n/-v)%1<.28?1:0):Math.floor(g.n*v)%n;return[g.per.cuadro((atras?at:fr)+(UNO.has(g.acc)?'':i),g.parp<0&&!atras,null,g),e]}
  dibuja(c,W,H){
    const k=this.cam,z=W/k.w,ox=Math.min(900-k.w/2,Math.max(k.w/2,k.x)),oy=k.y,E=this.esc;this.vista=[z,W/2-ox*z,H/2-oy*z];c.imageSmoothingEnabled=true;c.imageSmoothingQuality='high';c.setTransform(z,0,0,z,W/2-ox*z,H/2-oy*z);c.drawImage(this.fondo,0,0,900,1600);if(this.amb)this.amb.abajo(c);
    const L=[...this.tapas.filter(t=>t.c).map(t=>({y:t.y,t})),...this.gente.filter(g=>g.per.P&&g.ver>0).map(g=>({y:g.y+(g.hondo||0),g})),...this.muebles.filter(m=>!m.de).map(m=>({y:m.p[1],m}))].sort((a,b)=>a.y-b.y);
    const som=(x,y,a,r)=>{c.save();c.globalAlpha=a;c.translate(x,y-3);c.scale(E/.475*.62,.3*E/.475);const q=c.createRadialGradient(0,0,6,0,0,r-2);q.addColorStop(0,'rgba(50,26,40,.46)');q.addColorStop(.6,'rgba(50,26,40,.3)');q.addColorStop(1,'rgba(50,26,40,0)');c.fillStyle=q;c.beginPath();c.arc(0,0,r,0,7);c.fill();c.restore()};
    for(const{m}of L)if(m)som(m.p[0],m.p[1],1,30);
    for(const{g}of L)if(g&&!g.sinsombra){const b=Math.sin(g.brinco*Math.PI);c.save();c.globalAlpha=g.ver;c.translate(g.x,g.y-3);c.scale(E/.475*.62,.3*E/.475);const q=c.createRadialGradient(0,0,6,0,0,44-b*8);q.addColorStop(0,'rgba(50,26,40,.46)');q.addColorStop(.6,'rgba(50,26,40,.3)');q.addColorStop(1,'rgba(50,26,40,0)');c.fillStyle=q;c.beginPath();c.arc(0,0,46,0,7);c.fill();c.restore()}
    for(const{t,g,m}of L){if(t){c.drawImage(t.c,...t.r);continue}if(m){const q=G.Gente.mueble(m.tipo,LADO[m.mira][0]?'bna':'bnf');if(q){c.save();c.translate(m.p[0],m.p[1]);c.scale(LADO[m.mira][1]*E,E);c.drawImage(q.c,q.x,q.y);c.restore()}continue}const b=Math.sin(g.brinco*Math.PI),[q,e]=this.cuadro(g);c.save();c.globalAlpha=g.ver;c.translate(g.x,g.y-b*16-g.z);c.scale(e*E*(1-b*.03),E*(1+b*.04));c.drawImage(q.c,q.x,q.y);c.restore();if(g.encima)g.encima(c,g,this)}
    if(this.amb)this.amb.arriba(c);
    for(const q of this.chispas){const r=1-q.t/q.v,s=q.s*(.4+r*.6);c.globalAlpha=Math.min(1,r*1.8);c.fillStyle=q.c;c.fillRect(q.x-s/2,q.y-s*1.5,s,s*3);c.fillRect(q.x-s*1.5,q.y-s/2,s*3,s)}c.globalAlpha=1;
  }
}
Object.assign(G,{Lugar,Piso,LUGAR:{ejes,punto,PASO,CICLO,ACC,SENTADO}});
})(window);
