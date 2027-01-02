// Ambiente: lo que se mueve en un lugar aunque no haya nadie. Tres cosas:
//  1. Las luces. Se buscan solas en la pintura de noche (lo que brilla mas que lo que tiene alrededor y no es piso):
//     cada foco, lampara y letrero de neon respira, titila o parpadea por su cuenta.
//  2. El clima. Cuando llueve se ve en los cristales (gotas que resbalan), en el cielo de atras y en la banqueta, con
//     ondas en el suelo y algun relampago. Adentro no llueve. Los cristales son los poligonos de `vidrios`, recortados a
//     lo que de dia se ve claro, asi los marcos quedan fuera.
//  3. Lo propio de cada lugar, en `fx`: fuego, vapor, la pantalla del cine, la pista y los haces de la disco, el poste
//     de la barberia, el agua del parque...
// Todo va en las medidas del lugar (900 x 1600). abajo() se pinta antes que la gente y arriba() despues.
(function(G){
const W=300,H=534,K=3;   // la reja chica para medir la pintura: celdas de 3
const az=(i,k=0)=>{const x=Math.sin(i*127.1+k*311.7)*43758.5453;return x-Math.floor(x)};   // azar que no cambia
const mini=img=>{const c=document.createElement('canvas');c.width=W;c.height=H;const q=c.getContext('2d',{willReadFrequently:true});q.drawImage(img,0,0,W,H);return q.getImageData(0,0,W,H).data};
const dentro=(P,x,y)=>{let c=false;for(let i=0,j=P.length-1;i<P.length;j=i++){const[a,b]=P[i],[d,e]=P[j];if((b>y)!==(e>y)&&x<(d-a)*(y-b)/(e-b)+a)c=!c}return c};
const camino=m=>{const p=new Path2D();for(let j=0;j<H;j++)for(let i=0;i<W;i++)if(m[j*W+i]){let e=i;while(e+1<W&&m[j*W+e+1])e++;p.rect(i*K,j*K,(e-i+1)*K,K);i=e}return p};
const poli=(c,P)=>{c.beginPath();P.forEach((p,i)=>i?c.lineTo(p[0],p[1]):c.moveTo(p[0],p[1]));c.closePath()};
const caja=P=>[Math.min(...P.map(p=>p[0])),Math.min(...P.map(p=>p[1])),Math.max(...P.map(p=>p[0])),Math.max(...P.map(p=>p[1]))];
const FRENTE=new Set(['haz','petalos','luciernagas']);
const orilla=x=>1402-.5*Math.abs(x-450);   // de aqui para abajo es la calle

class Ambiente{
  constructor(L,d){this.L=L;this.d=d;this.t=0;this.q=0;this.llueve=false;this.cambia=25+Math.random()*25;this.rayo=-9;this.prox=6;this.luces=[];this.gotas=[];this.ondas=[];this.dia=true;this.vidrio=null;this.cielo=null;
    this.fx=(d.fx||[]).map((f,i)=>{f={...f,i};const P=f.pol||(f.r&&[[f.r[0],f.r[1]],[f.r[0]+f.r[2],f.r[1]],[f.r[0]+f.r[2],f.r[1]+f.r[3]],[f.r[0],f.r[1]+f.r[3]]]);
      if(P){f.caja=caja(P);const[x0,y0,x1,y1]=f.caja;f.pts=[];for(let k=0;f.pts.length<(f.n||(f.t==='agua'?34:5))&&k<900;k++){const x=x0+az(k,i+1)*(x1-x0),y=y0+az(k,i+7)*(y1-y0);if(dentro(P,x,y))f.pts.push([x,y,az(k,i+13)])}}return f})}
  // mide las pinturas: luces (de la de noche), cristales y cielo (de la de dia)
  pon(esDia,dia,noche){this.dia=esDia;if(this.listo)return;this.listo=true;
    try{const D=mini(dia),N=mini(noche),piso=this.L.piso,n=W*H;
      // el cielo: lo que se alcanza desde las esquinas de arriba sin cruzar un borde
      if(!this.d.intemperie){const m=new Uint8Array(n),dif=(a,b)=>Math.abs(D[a*4]-D[b*4])+Math.abs(D[a*4+1]-D[b*4+1])+Math.abs(D[a*4+2]-D[b*4+2]),P=[0,W-1];m[0]=m[W-1]=1;
        while(P.length){const i=P.pop(),x=i%W,y=(i-x)/W;for(const[a,b]of[[1,0],[-1,0],[0,1],[0,-1]]){const X=x+a,Y=y+b,j=Y*W+X;if(X<0||Y<0||X>=W||Y>330||m[j]||dif(i,j)>16||dif(j,x<W/2?0:W-1)>110)continue;m[j]=1;P.push(j)}}this.cielo=camino(m);this.mc=m}
      // los cristales
      if(this.d.vidrios){const m=new Uint8Array(n);let x0=900,y0=1600,x1=0,y1=0;for(const P of this.d.vidrios){const[a,b,c,d]=caja(P);for(let j=Math.floor(b/K);j<=d/K&&j<H;j++)for(let i=Math.max(0,Math.floor(a/K));i<=c/K&&i<W;i++){const k=j*W+i,l=D[k*4]*.3+D[k*4+1]*.59+D[k*4+2]*.11;
          if(l>128&&dentro(P,i*K+1.5,j*K+1.5)){m[k]=1;x0=Math.min(x0,i*K);x1=Math.max(x1,i*K+K);y0=Math.min(y0,j*K);y1=Math.max(y1,j*K+K)}}}
        if(x1>x0){this.mv=m;this.vidrio=camino(m);this.cv=[x0,y0,x1,y1];const a=(x1-x0)*(y1-y0);this.rayas=Math.round(Math.min(150,a/260));for(let i=0;i<Math.min(70,a/900);i++)this.gotas.push(this.gota({},true))}}
      // las luces: brillan de noche mas que su alrededor, y no estan en el piso ni en el cielo
      const v=new Float32Array(n),I=new Float64Array((W+1)*(H+1));for(let i=0;i<n;i++)v[i]=Math.max(N[i*4],N[i*4+1],N[i*4+2]);
      for(let j=0;j<H;j++){let f=0;for(let i=0;i<W;i++){f+=v[j*W+i];I[(j+1)*(W+1)+i+1]=I[j*(W+1)+i+1]+f}}
      const med=(i,j,r)=>{const a=Math.max(0,i-r),b=Math.max(0,j-r),c=Math.min(W,i+r+1),d=Math.min(H,j+r+1);return(I[d*(W+1)+c]-I[b*(W+1)+c]-I[d*(W+1)+a]+I[b*(W+1)+a])/((c-a)*(d-b))};
      const m=new Uint8Array(n);for(let j=90;j<500;j++)for(let i=0;i<W;i++){const k=j*W+i;if(v[k]>198&&v[k]>med(i,j,8)*1.32&&!(this.mc&&this.mc[k])&&!(piso&&piso.libre(i*K+1,j*K+1)))m[k]=1}
      const todas=[];for(let s=0;s<n;s++){if(m[s]!==1)continue;const P=[s];m[s]=2;let r=0,g=0,b=0,sx=0,sy=0,c=0;const p=new Path2D();
        while(P.length){const i=P.pop(),x=i%W,y=(i-x)/W;r+=N[i*4];g+=N[i*4+1];b+=N[i*4+2];sx+=x;sy+=y;c++;p.rect(x*K-1,y*K-1,K+2,K+2);for(let a=-1;a<2;a++)for(let e=-1;e<2;e++){const X=x+a,Y=y+e,j=Y*W+X;if(X>=0&&Y>=0&&X<W&&Y<H&&m[j]===1){m[j]=2;P.push(j)}}}
        if(c>=2&&c<1400){r/=c;g/=c;b/=c;const M=Math.max(r,g,b),sat=(M-Math.min(r,g,b))/M;todas.push({x:sx/c*K+1.5,y:sy/c*K+1.5,n:c,c:[r,g,b].map(Math.round).join(','),r:Math.min(78,Math.max(13,Math.sqrt(c)*K*2.3)),tipo:sat>.42?'neon':c<=5?'foco':'lampara',p,f:az(s)})}}
      this.luces=todas.sort((a,b)=>b.n-a.n).slice(0,90);
    }catch(e){console.warn('ambiente',e)}}
  gota(g,ya){const[x0,y0,x1,y1]=this.cv;for(let k=0;k<30;k++){const x=x0+Math.random()*(x1-x0),y=y0+Math.random()*(y1-y0)*(ya?1:.5);if(this.enVidrio(x,y)){g.x=Math.round(x);g.y=y;break}}g.v=0;g.w=1+Math.random()*5;g.k=Math.random();return g}
  enVidrio(x,y){const i=Math.floor(x/K),j=Math.floor(y/K);return i>=0&&j>=0&&i<W&&j<H&&this.mv[j*W+i]===1}
  // que llueva o que escampe (a mano); sola, la lluvia va y viene
  lluvia(si,ya){this.llueve=si;this.cambia=si?45+Math.random()*40:70+Math.random()*60;if(ya)this.q=si?1:0}
  avanza(dt){this.t+=dt;this.cambia-=dt;if(this.cambia<0)this.lluvia(!this.llueve);this.q+=Math.max(-dt/3,Math.min(dt/3,(this.llueve?1:0)-this.q));const q=this.q;
    if(q>.7){this.prox-=dt;if(this.prox<0){this.rayo=this.t;this.prox=10+Math.random()*16}}
    if(q>0){for(const g of this.gotas){if(g.w>0){g.w-=dt*(.4+q);continue}g.v+=dt*(70+g.k*90);g.y+=g.v*dt;if(g.v>230||!this.enVidrio(g.x,g.y))this.gota(g)}
      const todo=this.d.intemperie;for(let i=Math.random()<dt*(todo?90:46)*q?1+(Math.random()<.5):0;i>0;i--){const x=Math.random()*900,y=todo?800+Math.random()*680:orilla(x)+6+Math.random()*(1480-orilla(x));this.ondas.push({x,y,t:0})}}
    for(const o of this.ondas)o.t+=dt*2.1;if(this.ondas.length&&this.ondas[0].t>=1)this.ondas=this.ondas.filter(o=>o.t<1)}
  destello(){const d=this.t-this.rayo;return d<.07||d>.13&&d<.2?.5:d<.42?.13*(1-d/.42):0}
  abajo(c){const t=this.t,q=this.q,no=this.dia?.42:1;
    c.globalCompositeOperation='lighter';
    for(const l of this.luces){const a=l.tipo==='foco'?.45+.55*Math.sin(t*(1.4+l.f*2.2)+l.f*40):l.tipo==='neon'?.82+.18*Math.sin(t*2.3+l.f*30):.76+.24*Math.sin(t*(.6+l.f)+l.f*20),g=c.createRadialGradient(l.x,l.y,0,l.x,l.y,l.r);
      g.addColorStop(0,`rgba(${l.c},${(.36*a*no).toFixed(3)})`);g.addColorStop(1,`rgba(${l.c},0)`);c.fillStyle=g;c.fillRect(l.x-l.r,l.y-l.r,2*l.r,2*l.r)}
    c.globalCompositeOperation='source-over';
    // el neon falla de repente: dos parpadeos seguidos, cada quien a su tiempo
    c.fillStyle='rgba(6,4,18,.6)';for(let i=0;i<this.luces.length&&i<12;i++){const l=this.luces[i];if(l.tipo!=='neon')continue;const u=(t*(.03+l.f*.04)+l.f*9)%1;if(u<.004||u>.007&&u<.011)c.fill(l.p)}
    for(const f of this.fx)if(!(f.frente??FRENTE.has(f.t)))this.efecto(c,f,t);
    const z=this.destello();
    if(this.vidrio&&q>.01){const[x0,y0,x1,y1]=this.cv;c.save();c.clip(this.vidrio);c.fillStyle=this.dia?`rgba(108,126,156,${(.3*q).toFixed(3)})`:`rgba(30,44,84,${(.26*q).toFixed(3)})`;c.fillRect(x0,y0,x1-x0,y1-y0);
      c.strokeStyle=`rgba(226,236,250,${(.34*q).toFixed(3)})`;c.lineWidth=1;c.beginPath();for(let i=0;i<this.rayas;i++){const x=x0+az(i,1)*(x1-x0+20),y=y0+(az(i,2)*(y1-y0)+t*(300+az(i,3)*160))%(y1-y0);c.moveTo(x,y);c.lineTo(x-3,y+11)}c.stroke();
      for(const g of this.gotas){c.fillStyle=`rgba(238,246,255,${(.8*q).toFixed(3)})`;c.fillRect(g.x,g.y,2,3);if(g.v>0){const l=Math.min(16,g.v*.22);c.fillStyle=`rgba(238,246,255,${(.26*q).toFixed(3)})`;c.fillRect(g.x+.5,g.y-l,1,l)}}
      if(z){c.fillStyle=`rgba(255,255,255,${z*.8})`;c.fillRect(x0,y0,x1-x0,y1-y0)}c.restore()}
    if(this.cielo&&q>.01){c.save();c.clip(this.cielo);c.fillStyle=this.dia?`rgba(74,86,112,${(.42*q).toFixed(3)})`:`rgba(4,6,18,${(.3*q).toFixed(3)})`;c.fillRect(0,0,900,1000);this.rayasDe(c,150,0,300,900,1000,q*.4);if(z){c.fillStyle=`rgba(255,255,255,${z})`;c.fillRect(0,0,900,1000)}c.restore()}}
  rayasDe(c,n,x0,y0,x1,y1,a){const t=this.t;c.strokeStyle=this.dia?`rgba(255,255,255,${a.toFixed(3)})`:`rgba(190,210,244,${a.toFixed(3)})`;c.lineWidth=1.2;c.beginPath();for(let i=0;i<n;i++){const x=x0+az(i,4)*(x1-x0),y=y0+(az(i,5)*(y1-y0)+t*(520+az(i,6)*220))%(y1-y0);c.moveTo(x,y);c.lineTo(x-5,y+18)}c.stroke()}
  arriba(c){const t=this.t,q=this.q;for(const f of this.fx)if(f.frente??FRENTE.has(f.t))this.efecto(c,f,t);
    if(q>.01){const todo=this.d.intemperie,z=this.destello();c.save();if(!todo){c.beginPath();c.moveTo(0,orilla(0)-46);c.lineTo(450,orilla(450)-46);c.lineTo(900,orilla(900)-46);c.lineTo(900,1600);c.lineTo(0,1600);c.clip()}
      c.fillStyle=`rgba(18,26,52,${((todo?.2:.16)*q).toFixed(3)})`;c.fillRect(0,todo?300:1100,900,1300);
      c.lineWidth=1;for(const o of this.ondas){c.strokeStyle=`rgba(255,255,255,${(.55*(1-o.t)*q).toFixed(3)})`;c.beginPath();c.ellipse(o.x,o.y,2+o.t*8,1+o.t*4,0,0,7);c.stroke();if(o.t<.3){c.fillStyle=`rgba(255,255,255,${(.7*q).toFixed(3)})`;c.fillRect(o.x-.5,o.y-3-o.t*8,1,2)}}
      if(todo)this.rayasDe(c,260,0,330,900,1480,q*.36);else this.rayasDe(c,120,0,1100,900,1480,q*.42);
      if(z&&todo){c.fillStyle=`rgba(255,255,255,${z*.35})`;c.fillRect(0,300,900,1300)}c.restore()}}
  efecto(c,f,t){switch(f.t){
    case'humo':{const n=f.n||4,al=f.alto||44;for(let i=0;i<n;i++){const u=(t*.4+i/n+az(f.i,i))%1;c.fillStyle=`rgba(${f.c||'255,255,255'},${(.36*(1-u)*Math.min(1,u*6)).toFixed(3)})`;c.beginPath();c.arc(f.p[0]+Math.sin(u*5+i*2.1)*5*u,f.p[1]-u*al,(f.r||4.5)*(.6+u),0,7);c.fill()}break}
    case'fuego':{const r=f.r||26,[x,y]=f.p,a=.55+.25*Math.sin(t*11+f.i)+.2*Math.sin(t*23.7),g=c.createRadialGradient(x,y,0,x,y,r*(1+.08*Math.sin(t*17)));c.globalCompositeOperation='lighter';g.addColorStop(0,`rgba(255,190,80,${(.55*a).toFixed(3)})`);g.addColorStop(.5,`rgba(255,110,30,${(.24*a).toFixed(3)})`);g.addColorStop(1,'rgba(255,80,0,0)');c.fillStyle=g;c.fillRect(x-r*1.2,y-r*1.2,r*2.4,r*2.4);
      for(let i=0;i<5;i++){const u=(t*.7+az(f.i,i))%1;c.fillStyle=`rgba(255,${200-u*90|0},90,${(1-u).toFixed(2)})`;c.fillRect(x+(az(f.i,i+9)-.5)*r*.7+Math.sin(u*6+i)*3,y-u*r*1.2,1.5,1.5)}c.globalCompositeOperation='source-over';break}
    case'haz':{const a=f.a+.34*Math.sin(t*(f.v||.7)+f.i*1.7),l=f.largo||480,w=.085,[x,y]=f.p,g=c.createLinearGradient(x,y,x+Math.cos(a)*l,y+Math.sin(a)*l);c.globalCompositeOperation='lighter';g.addColorStop(0,`rgba(${f.c},.46)`);g.addColorStop(1,`rgba(${f.c},0)`);c.fillStyle=g;c.beginPath();c.moveTo(x,y);c.lineTo(x+Math.cos(a-w)*l,y+Math.sin(a-w)*l);c.lineTo(x+Math.cos(a+w)*l,y+Math.sin(a+w)*l);c.fill();c.globalCompositeOperation='source-over';break}
    case'pista':{const[A,B,,D]=f.rombo,n=f.n||6,P=(u,v)=>[A[0]+(B[0]-A[0])*u+(D[0]-A[0])*v,A[1]+(B[1]-A[1])*u+(D[1]-A[1])*v],C=['255,80,200','80,230,255','170,110,255','255,220,90'],e=Math.floor(t/1.9);c.globalCompositeOperation='lighter';
      for(let i=0;i<n;i++)for(let j=0;j<n;j++){const k=i*n+j,a=Math.sin(t*3.3+az(k)*6.28);if(a<=0)continue;c.fillStyle=`rgba(${C[Math.floor(az(k,e)*4)]},${(.34*a*a).toFixed(3)})`;poli(c,[P(i/n,j/n),P((i+1)/n,j/n),P((i+1)/n,(j+1)/n),P(i/n,(j+1)/n)]);c.fill()}c.globalCompositeOperation='source-over';break}
    case'pantalla':{const[x0,y0,x1,y1]=f.caja,w=x1-x0,h=y1-y0;c.save();poli(c,f.pol);c.clip();
      if(f.modo==='cine'){const e=Math.floor(t/2.8),o=az(e,f.i)*360,g=c.createLinearGradient(x0,y0,x1,y1);g.addColorStop(0,`hsla(${o},55%,${36+6*Math.sin(t*5)}%,.8)`);g.addColorStop(1,`hsla(${(o+50+az(e,3)*110)%360},60%,64%,.8)`);c.fillStyle=g;c.fillRect(x0,y0,w,h);
        const u=(t*.21+az(e,5))%1;c.fillStyle='rgba(22,16,30,.5)';c.beginPath();c.arc(x0+w*u,y0+h*(.6+.04*Math.sin(t*3)),h*.15,0,7);c.fill();c.fillRect(x0+w*u-h*.1,y0+h*.68,h*.2,h*.4);c.fillStyle=`rgba(255,255,255,${(.07+.05*Math.sin(t*31)).toFixed(3)})`;c.fillRect(x0,y0,w,h)}
      else if(f.modo==='tv'){c.fillStyle=`hsla(${(Math.floor(t*1.3)*97+f.i*90)%360},70%,${56+12*Math.sin(t*9)}%,${(.3+.1*Math.sin(t*23)).toFixed(3)})`;c.fillRect(x0,y0,w,h)}
      else{c.globalCompositeOperation='lighter';c.fillStyle=`hsla(${(t*46+f.i*60)%360},90%,55%,${((f.a||.2)*(.7+.3*Math.sin(t*12.6))).toFixed(3)})`;c.fillRect(x0,y0,w,h)}c.restore();break}
    case'proy':{c.globalCompositeOperation='lighter';c.fillStyle=`rgba(255,244,214,${(.08+.03*Math.sin(t*29)+.02*Math.sin(t*7)).toFixed(3)})`;c.beginPath();c.moveTo(...f.de);c.lineTo(...f.a[0]);c.lineTo(...f.a[1]);c.fill();c.globalCompositeOperation='source-over';break}
    case'poste':{const[x,y,w,h]=f.r,o=(t*13)%16,g=c.createLinearGradient(x,0,x+w,0);c.save();c.beginPath();c.rect(x,y,w,h);c.clip();c.fillStyle='#f4f1ea';c.fillRect(x,y,w,h);
      for(let k=-3;k<h/8+3;k++){const yy=y+k*8+o;c.fillStyle=k&1?'#d23a3a':'#3a62c8';c.beginPath();c.moveTo(x,yy);c.lineTo(x+w,yy-w*.8);c.lineTo(x+w,yy-w*.8+3.6);c.lineTo(x,yy+3.6);c.fill()}
      g.addColorStop(0,'rgba(0,0,0,.3)');g.addColorStop(.35,'rgba(255,255,255,.2)');g.addColorStop(1,'rgba(0,0,0,.34)');c.fillStyle=g;c.fillRect(x,y,w,h);c.restore();break}
    case'agua':{for(const[x,y,k]of f.pts){const a=Math.sin(t*(1.1+k)+k*40);if(a>0){c.fillStyle=`rgba(255,255,255,${(.5*a).toFixed(2)})`;c.fillRect(x,y,2+k*5,1)}}
      const e=t*.45+f.i,u=e%1,p=f.pts[Math.floor(e)%f.pts.length];if(p){c.lineWidth=1;c.strokeStyle=`rgba(255,255,255,${(.55*(1-u)).toFixed(2)})`;c.beginPath();c.ellipse(p[0],p[1],2+u*12,1+u*6,0,0,7);c.stroke()}break}
    case'cascada':{const[x,y,w,h]=f.r;for(let i=0;i<12;i++){const u=(t*(.9+az(i,f.i)*.5)+az(i,2))%1;c.fillStyle=`rgba(255,255,255,${(.55*(1-u*.6)).toFixed(2)})`;c.fillRect(x+az(i,5)*w,y+u*h,1.5,7)}
      for(let i=0;i<4;i++){const u=(t*.8+i/4)%1;c.fillStyle=`rgba(255,255,255,${(.42*(1-u)).toFixed(2)})`;c.beginPath();c.arc(x+w*(.15+.22*i),y+h+2-u*4,2+u*4,0,7);c.fill()}break}
    case'petalos':{const n=f.n||14;for(let i=0;i<n;i++){const o=f.de[i%f.de.length],T=6+az(i,f.i)*4,u=((t+az(i,3)*T)/T)%1;c.fillStyle=`rgba(${f.c||'250,190,214'},${(Math.min(1,u*8)*Math.min(1,(1-u)*5)*.9).toFixed(2)})`;c.fillRect(o[0]+(az(i,4)-.5)*90-u*70+Math.sin(u*9+i)*12,o[1]+u*(330+az(i,6)*160),2.5,2)}break}
    case'destellos':{for(const[x,y,k]of f.pts){const a=Math.sin(t*(1.1+k*1.3)+k*50);if(a>.55){const s=(a-.55)/.45*(2+k*3);c.fillStyle=`rgba(${f.c||'255,255,255'},${Math.min(1,(a-.55)*3).toFixed(2)})`;c.fillRect(x-s,y-.5,2*s,1);c.fillRect(x-.5,y-s,1,2*s)}}break}
    case'aro':{c.globalCompositeOperation='lighter';c.lineWidth=3;for(let i=0;i<14;i++){const a=t*.9-i*.09;c.strokeStyle=`rgba(${f.col||'255,90,70'},${(.55*(1-i/14)).toFixed(2)})`;c.beginPath();c.ellipse(f.c[0],f.c[1],f.rx,f.ry,0,a,a+.1);c.stroke()}c.globalCompositeOperation='source-over';break}
    case'escalera':{const[x0,y0]=f.de,[x1,y1]=f.a,n=f.n||9;c.lineWidth=1.5;for(let i=0;i<n;i++){const u=(t*.12+i/n)%1,x=x0+(x1-x0)*u,y=y0+(y1-y0)*u;c.strokeStyle=`rgba(255,255,255,${(.4*Math.min(1,u*6,(1-u)*6)).toFixed(2)})`;c.beginPath();c.moveTo(x-f.ancho/2,y+f.ancho/4);c.lineTo(x+f.ancho/2,y-f.ancho/4);c.stroke()}break}
    case'pasa':{if(!this.vidrio)break;const[x0,y0,x1,y1]=this.cv;c.save();c.clip(this.vidrio);for(let i=0;i<8;i++){const w=26+az(i,1)*70,x=x1+80-((t*240+az(i,2)*1300)%(x1-x0+260));c.fillStyle=this.dia?`rgba(36,66,58,${(.16+az(i,3)*.16).toFixed(2)})`:`rgba(255,214,140,${(.1+az(i,3)*.2).toFixed(2)})`;c.fillRect(x,y0+(this.dia?az(i,4)*.35*(y1-y0):0),w,y1-y0)}c.restore();break}
    case'notas':{for(let i=0;i<3;i++){const u=(t*.28+i/3)%1,x=f.p[0]+Math.sin(u*7+i*2)*8+u*10,y=f.p[1]-u*46;c.fillStyle=`rgba(${f.c||'255,226,150'},${(Math.min(1,u*5)*(1-u)).toFixed(2)})`;c.fillRect(x,y,3,2.5);c.fillRect(x+2.2,y-6,1,7);c.fillRect(x+2.2,y-6,3.5,1.5)}break}
    case'banda':{const[x,y]=f.c;if(!this.L.gente.some(g=>Math.abs(g.x-x)<10&&Math.abs(g.y-8-y)<12&&!(g.cola[0]&&g.cola[0].ir)))break;c.strokeStyle='rgba(255,255,255,.24)';c.lineWidth=1.5;for(let i=0;i<4;i++){const u=((t*1.6+i/4)%1)-.5,a=x+u*84,b=y+u*42;c.beginPath();c.moveTo(a-13,b+6.5);c.lineTo(a+13,b-6.5);c.stroke()}break}
    case'brinca':{const[x,y,w,h]=f.r;for(let i=0;i<(f.n||6);i++){const e=t*(1.3+az(i,f.i))+az(i,2),u=e%1;c.fillStyle=`rgba(${f.c||'255,246,200'},.95)`;c.fillRect(x+az(i,4+Math.floor(e))*w,y+h-Math.sin(u*Math.PI)*h,2,2)}break}
    case'luciernagas':{if(this.dia)break;const[x,y,w,h]=f.r;c.globalCompositeOperation='lighter';for(let i=0;i<(f.n||10);i++){const a=Math.sin(t*(.9+az(i,1))+i*3);if(a<0)continue;const X=x+az(i,2)*w+Math.sin(t*.3+i)*26,Y=y+az(i,3)*h+Math.cos(t*.23+i*2)*14;c.fillStyle=`rgba(210,255,120,${(a*.9).toFixed(2)})`;c.fillRect(X,Y,2,2);c.fillStyle=`rgba(210,255,120,${(a*.18).toFixed(2)})`;c.fillRect(X-2,Y-2,6,6)}c.globalCompositeOperation='source-over';break}
  }}
}
G.Ambiente=Ambiente;
})(window);
