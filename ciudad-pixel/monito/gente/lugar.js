// Un lugar pintado con gente viviendo adentro. Coordenadas del dibujo: 900 x 1600. En el piso, los pasillos van sobre los ejes a=x+2y y b=2y-x.
(function(G){
const PASO=18.6*.7071*4.4,CICLO=.62;                 // lo que avanza un ciclo del paso, para que los pies no patinen
const LADO={dr:['',1],dl:['',-1],ur:['a',1],ul:['a',-1]};
// por accion: cuadro de frente, cuadro de espaldas (o nada si solo hay de frente), cuantos cuadros y cuantos por segundo
const ACC={camina:['cf','ca',12,0],corre:['corre','correa',8,16],quieto:['qf','qa',1,0],sienta:['sf','sa',1,0],tecla:['tecla','teclaa',2,5],habla:['habla','hablaa',4,3.4],trabaja:['trab','traba',4,4.5],hola:['hola',,4,7],cel:['cel','cela',2,1.6],baila:['baila','bailaa',8,8/.95],brazos:['brazos',,8,8/.95],pesa:['pesa',,4,2.6],box:['box','boxa',4,5.5],guit:['guit',,4,6],
 // con velocidad negativa: casi siempre el cuadro 0 y cada tantos segundos el 1 (un trago, un bocado)
 bebe:['bebe','bebea',2,-3.4],toma:['toma','tomaa',2,-4.2],copa:['copa','copaa',2,-4.6],scopa:['scopa','scopaa',2,-4.],come:['come','comea',2,-2.2],pizza:['pizza',,2,-2.6],taco:['taco',,2,-2.4],scel:['scel',,2,1.6],splat:['splat','splata',4,3.4]};
const UNO=new Set(['quieto','sienta']),SENTADO=new Set(['sienta','tecla','bebe','scel','splat','scopa']);
const ejes=(x,y)=>[x+2*y,2*y-x],punto=(a,b)=>[(a-b)/2,(a+b)/4];
class Lugar{
  constructor(fondo,datos={}){this.fondo=fondo;this.esc=datos.esc||.68;this.tapas=(datos.tapas||[]).map(t=>({...t}));this.gente=[];this.t=0;this.chispas=[];this.cam={x:450,y:800,w:900}}
  // tapas: partes del dibujo que quedan enfrente de quien esta atras de ellas
  recorta(){for(const t of this.tapas){const xs=t.p.map(p=>p[0]),ys=t.p.map(p=>p[1]),x=Math.floor(Math.min(...xs)),y=Math.floor(Math.min(...ys)),w=Math.ceil(Math.max(...xs))-x,h=Math.ceil(Math.max(...ys))-y,k=this.fondo.naturalWidth/900,c=document.createElement('canvas');c.width=w*k;c.height=h*k;const q=c.getContext('2d');q.scale(k,k);q.translate(-x,-y);q.beginPath();t.p.forEach((p,i)=>i?q.lineTo(...p):q.moveTo(...p));q.clip();q.drawImage(this.fondo,0,0,900,1600);t.c=c;t.r=[x,y,w,h]}}
  pon(fondo){this.fondo=fondo;this.recorta()}
  mete(persona,x,y,d='dr',o={}){const g={per:persona,x,y,d,acc:'quieto',fase:Math.random(),n:Math.random()*9,cola:[],parp:1+Math.random()*4,brinco:0,ver:1,z:0,...o};this.gente.push(g);return g}
  haz(g,...a){g.cola.push(...a)}
  // camina siguiendo los ejes del piso hasta el punto
  ve(g,x,y){const[a,b]=ejes(g.cx??g.x,g.cy??g.y),[c,e]=ejes(x,y);if(Math.random()<.5)g.cola.push({ir:punto(c,b)},{ir:[x,y]});else g.cola.push({ir:punto(a,e)},{ir:[x,y]});g.cx=x;g.cy=y}
  avanza(dt){
    this.t+=dt;const V=PASO*this.esc/CICLO;
    for(const g of this.gente){
      g.n+=dt;g.parp-=dt;if(g.parp<-.13)g.parp=1.8+Math.random()*3.4;g.brinco=Math.max(0,g.brinco-dt*2.4);
      let a=g.cola[0];while(a&&!('ir'in a)&&!('s'in a)){if(a.mira)g.d=a.mira;if(a.acc)g.base=a.acc;if(a.lugar){[g.x,g.y]=a.lugar;g.cx=g.cy=null}if('z'in a)g.z=a.z;if(a.fn)a.fn(g);g.cola.shift();a=g.cola[0]}
      if(!a){g.acc=g.base||'quieto';g.cx=g.cy=null;if(g.vive)g.vive(g,this);continue}
      if(a.ir){const dx=a.ir[0]-g.x,dy=a.ir[1]-g.y,l=Math.abs(dx),p=V*dt*(g.prisa||1);if(l>.5)g.d=(dy>=0?'d':'u')+(dx>0?'r':'l');if(l<=p){g.x=a.ir[0];g.y=a.ir[1];g.cola.shift();if(!(g.cola[0]&&g.cola[0].ir))g.acc=g.base||'quieto'}else{g.x+=dx/l*p;g.y+=dy/l*p;g.acc='camina';g.fase=(g.fase+p/(PASO*this.esc))%1}}
      else{if(a.mira)g.d=a.mira;g.acc=a.acc||g.base||'quieto';a.s-=dt;if(a.s<=0)g.cola.shift()}
    }
    for(const c of this.chispas){c.t+=dt;c.x+=c.vx*dt;c.y+=c.vy*dt}this.chispas=this.chispas.filter(c=>c.t<c.v);
  }
  brilla(g){g.brinco=1;for(let i=0;i<20;i++){const a=i*2.4,q=26+((i*37)%30);this.chispas.push({x:g.x+Math.cos(a)*(q+14),y:g.y-20-((i*53)%135),vx:Math.cos(a)*16,vy:-14-((i*17)%24),v:.55+((i*29)%40)/100,t:0,c:['#fff6d6','#ffd86b','#ffffff','#ff9fc4'][i%4],s:1.8+(i%3)*.9})}}
  cuadro(g){const[fr,at,n,v]=ACC[g.acc],[lado,e]=LADO[g.d],atras=lado&&at,i=g.acc==='camina'?Math.floor(g.fase*12)%12:v<0?((g.n/-v)%1<.28?1:0):Math.floor(g.n*v)%n;return[g.per.cuadro((atras?at:fr)+(UNO.has(g.acc)?'':i),g.parp<0&&!atras),e]}
  dibuja(c,W,H){
    const k=this.cam,z=W/k.w,ox=Math.min(900-k.w/2,Math.max(k.w/2,k.x)),oy=k.y,E=this.esc;this.vista=[z,W/2-ox*z,H/2-oy*z];c.imageSmoothingEnabled=true;c.imageSmoothingQuality='high';c.setTransform(z,0,0,z,W/2-ox*z,H/2-oy*z);c.drawImage(this.fondo,0,0,900,1600);
    const L=[...this.tapas.filter(t=>t.c).map(t=>({y:t.y,t})),...this.gente.filter(g=>g.per.P&&g.ver>0).map(g=>({y:g.y+(g.hondo||0),g}))].sort((a,b)=>a.y-b.y);
    for(const{g}of L)if(g&&!g.sinsombra){const b=Math.sin(g.brinco*Math.PI);c.save();c.globalAlpha=g.ver;c.translate(g.x,g.y-3);c.scale(E/.475*.62,.3*E/.475);const q=c.createRadialGradient(0,0,6,0,0,44-b*8);q.addColorStop(0,'rgba(50,26,40,.46)');q.addColorStop(.6,'rgba(50,26,40,.3)');q.addColorStop(1,'rgba(50,26,40,0)');c.fillStyle=q;c.beginPath();c.arc(0,0,46,0,7);c.fill();c.restore()}
    for(const{t,g}of L){if(t){c.drawImage(t.c,...t.r);continue}const b=Math.sin(g.brinco*Math.PI),[q,e]=this.cuadro(g);c.save();c.globalAlpha=g.ver;c.translate(g.x,g.y-b*16-g.z);c.scale(e*E*(1-b*.03),E*(1+b*.04));c.drawImage(q.c,q.x,q.y);c.restore();if(g.encima)g.encima(c,g,this)}
    for(const q of this.chispas){const r=1-q.t/q.v,s=q.s*(.4+r*.6);c.globalAlpha=Math.min(1,r*1.8);c.fillStyle=q.c;c.fillRect(q.x-s/2,q.y-s*1.5,s,s*3);c.fillRect(q.x-s*1.5,q.y-s/2,s*3,s)}c.globalAlpha=1;
  }
}
Object.assign(G,{Lugar,LUGAR:{ejes,punto,PASO,CICLO,ACC,SENTADO}});
})(window);
