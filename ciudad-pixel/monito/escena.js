// La boutique con el monito viviendo adentro. Todo en coordenadas del dibujo (900 x 1600).
(function(G){
const ESC=.475,CICLO=.8,VX=4*G.Mono.PASO*ESC/CICLO;           // los pies no patinan: el paso mide lo que avanza
const DIR={dr:['f',1],dl:['f',-1],ur:['b',1],ul:['b',-1]};
const PILAR=[[594,1222],[633,1212],[634,1302],[594,1322]];
class Escena{
  constructor(fondo,ropa){this.fondo=fondo;this.ropa={tono:3,...ropa};this.m={x:470,y:1150,d:'dr',paso:null,amp:0,saluda:0,feliz:0};this.t=0;this.cola=[];this.chispas=[];this.brinco=0;this.parp=2.5;this.cam={x:470,y:1060,w:900}}
  haz(...a){this.cola.push(...a)}
  viste(r){Object.assign(this.ropa,r);this.brinco=1;const m=this.m;for(let i=0;i<20;i++){const a=i*2.4,q=26+((i*37)%30);this.chispas.push({x:m.x+Math.cos(a)*(q+14),y:m.y-20-((i*53)%135),vx:Math.cos(a)*16,vy:-14-((i*17)%24),v:.55+((i*29)%40)/100,t:0,c:['#fff6d6','#ffd86b','#ffffff','#ff9fc4'][i%4],s:1.8+(i%3)*.9})}}
  avanza(dt){
    this.t+=dt;const m=this.m;let a=this.cola[0];m.saluda=m.feliz=0;let anda=false;
    if(a&&a.viste){this.viste(a.viste);this.cola.shift();a=this.cola[0]}
    if(a&&a.mira){m.d=a.mira;this.cola.shift();a=this.cola[0]}
    if(a&&a.ir){
      const dx=a.ir[0]-m.x,dy=a.ir[1]-m.y,l=Math.abs(dx);m.d=(dy>0?'d':'u')+(dx>0?'r':'l');
      const p=VX*dt*Math.max(.35,m.amp);if(l<=p||l<.5){m.x=a.ir[0];m.y=a.ir[1];this.cola.shift();anda=!!(this.cola[0]&&this.cola[0].ir)}else{m.x+=dx/l*p;m.y+=dy/l*p;anda=true}
    }else if(a){m.saluda=!!a.saluda;m.feliz=!!a.feliz;a.s-=dt;if(a.s<=0)this.cola.shift()}
    if(anda){if(m.paso==null)m.paso=.12;m.paso+=dt/CICLO;m.amp=Math.min(1,m.amp+dt*6)}
    else if(m.amp>0){m.amp=Math.max(0,m.amp-dt*6);m.paso+=dt/CICLO*.5;if(!m.amp)m.paso=null}
    this.brinco=Math.max(0,this.brinco-dt*2.4);this.parp-=dt;if(this.parp<-.13)this.parp=2.2+((this.t*7919)%1)*3;
    for(const c of this.chispas){c.t+=dt;c.x+=c.vx*dt;c.y+=c.vy*dt}this.chispas=this.chispas.filter(c=>c.t<c.v);
  }
  dibuja(c,W,H){
    const k=this.cam,z=W/k.w,ox=Math.min(900-k.w/2,Math.max(k.w/2,k.x)),hh=H/z,oy=k.y;c.imageSmoothingEnabled=true;c.imageSmoothingQuality='high';
    c.setTransform(z,0,0,z,W/2-ox*z,H/2-oy*z);c.drawImage(this.fondo,0,0,900,1600);
    const m=this.m,[v,e]=DIR[m.d],b=Math.sin(this.brinco*Math.PI),al=b*16;
    c.save();c.translate(m.x,m.y-3);c.scale(1,.46);const g=c.createRadialGradient(0,0,6,0,0,44-b*8);g.addColorStop(0,'rgba(74,32,48,.46)');g.addColorStop(.6,'rgba(74,32,48,.3)');g.addColorStop(1,'rgba(74,32,48,0)');c.fillStyle=g;c.beginPath();c.arc(0,0,46,0,7);c.fill();c.restore();
    c.save();c.translate(m.x,m.y-al);c.scale(e*ESC*(1-b*.03),ESC*(1+b*.04));
    G.Mono.dibuja(c,this.ropa,{v,paso:m.amp?m.paso:null,amp:m.amp,t:this.t,feliz:m.feliz||this.brinco>.1,saluda:m.saluda,parpadea:this.parp<0,espejo:e<0});c.restore();
    if(m.y-.5*m.x<1005&&m.x<700&&m.x>560){c.save();c.beginPath();PILAR.forEach((p,i)=>i?c.lineTo(...p):c.moveTo(...p));c.clip();c.drawImage(this.fondo,0,0,900,1600);c.restore()}
    for(const q of this.chispas){const r=1-q.t/q.v,s=q.s*(.4+r*.6);c.globalAlpha=Math.min(1,r*1.8);c.fillStyle=q.c;c.fillRect(q.x-s/2,q.y-s*1.5,s,s*3);c.fillRect(q.x-s*1.5,q.y-s/2,s*3,s)}c.globalAlpha=1;
  }
}
G.Escena=Escena;
})(window);
