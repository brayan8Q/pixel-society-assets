// Viste y dibuja a los personajes. Cada prenda viene en una hoja donde rojo = color*4+sombra y verde = que tan cerca esta;
// aqui se juntan por cercania, se les pone su color y el contorno. Asi cualquier cabeza usa cualquier prenda y cualquier color.
(function(G){
const LUZ=[1.1,1,.86,.7],ESC=4.4,MUJER=new Set(['afro','ondas','hongo','coleta','trenzas','chongo']);
const li=c=>(c/=255)<=.04045?c/12.92:((c+.055)/1.055)**2.4,si=c=>255*(c<=.0031308?c*12.92:1.055*c**(1/2.4)-.055),f=t=>t>.008856?Math.cbrt(t):7.787*t+16/116,g=t=>t>.206893?t**3:(t-16/116)/7.787;
const lab=([r,v,b])=>{r=li(r);v=li(v);b=li(b);const x=f((.4124*r+.3576*v+.1805*b)/.95047),y=f(.2126*r+.7152*v+.0722*b),z=f((.0193*r+.1192*v+.9505*b)/1.08883);return[116*y-16,500*(x-y),200*(y-z)]};
const rgb=([L,a,b])=>{const y=(L+16)/116,X=g(a/500+y)*.95047,Y=g(y),Z=g(y-b/200)*1.08883;return[3.2406*X-1.5372*Y-.4986*Z,-.9689*X+1.8758*Y+.0415*Z,.0557*X-.204*Y+1.057*Z].map(c=>Math.min(255,Math.max(0,si(Math.max(0,c)))))};
const hex=h=>Array.isArray(h)?h:[1,3,5].map(i=>parseInt(h.slice(i,i+2),16));
const PARTES=['cabeza','arriba','abajo','tenis'],LLEVA={cel:'celular',scel:'celular',bebe:'taza',toma:'refresco',come:'palomitas',pesa:'pesas',guit:'guitarra',copa:'copa',scopa:'copa',pizza:'rebanada',taco:'taco',cela:'celular',bebea:'taza',tomaa:'refresco',comea:'palomitas',copaa:'copa',scopaa:'copa',bncopa:'copa',bncopaa:'copa',bncel:'celular',bncela:'celular',tab:'tablet',taba:'tablet',stab:'tablet'},SUPLE={tarro:'copa'},MUE=new Map(),Gente={base:'',datos:null,hojas:new Map(),cosas:{},MUJER,ESC,PARTES,LLEVA,lab,rgb};
const nom=(p,n,s)=>p+'-'+n+'-'+s;
const tabla=pal=>{const l=new Uint8Array((pal.length+1)*12);pal.forEach(([c],i)=>{for(let s=0;s<4;s++)for(let k=0;k<3;k++)l[(i+1)*12+s*3+k]=Math.min(255,c[k]*LUZ[s])});return l};
// abre el catalogo y trae de una vez las cosas que se llevan en la mano, que son chicas
Gente.abre=async base=>{Gente.base=base;Gente.datos=await fetch(base+'catalogo.json').then(r=>r.json());await Promise.all(Object.keys(Gente.datos).filter(k=>k.startsWith('cosa-')).map(async k=>{const d=Gente.datos[k];Gente.cosas[k.slice(5)]={...d,h:await Gente.hoja(k),p:'cosa',lut:tabla(d.pal)}}));return Gente};
// trae una hoja y guarda solo sus dos canales
Gente.hoja=n=>{if(!Gente.hojas.has(n))Gente.hojas.set(n,new Promise((ok,no)=>{const i=new Image();i.onerror=()=>{Gente.hojas.delete(n);no(new Error(n))};i.onload=()=>{const c=document.createElement('canvas');c.width=i.width;c.height=i.height;const x=c.getContext('2d',{willReadFrequently:true});x.drawImage(i,0,0);const d=x.getImageData(0,0,c.width,c.height).data,o=new Uint16Array(c.width*c.height);for(let k=0,j=0;k<o.length;k++,j+=4)o[k]=d[j]|d[j+1]<<8;c.width=0;ok({w:i.width,d:o})};i.src=Gente.base+n+'.webp'}));return Gente.hojas.get(n)};
// arma un cuadro con varias piezas, punto por punto segun su hondo: {c, x, y} con x,y desde el punto del piso
function arma(P,pose,parpadea){
    const R=P.map(z=>z.poses[pose]);let x0=1e9,y0=1e9,x1=-1e9,y1=-1e9;for(const r of R){x0=Math.min(x0,r[4]);y0=Math.min(y0,r[5]);x1=Math.max(x1,r[4]+r[2]);y1=Math.max(y1,r[5]+r[3])}
    x0-=3;y0-=3;x1+=3;y1+=3;const W=x1-x0,H=y1-y0,N=W*H,z=new Uint8Array(N),img=new ImageData(W,H),d=img.data;
    P.forEach((q,n)=>{const[sx,sy,w,h,ox,oy]=R[n],lut=parpadea&&q.luP||q.lut,D=q.h.d,SW=q.h.w;for(let j=0;j<h;j++){let a=(sy+j)*SW+sx,b=(oy-y0+j)*W+ox-x0;for(let i=0;i<w;i++,a++,b++){const v=D[a],c=v&255,e=v>>8;if(c&&e>z[b]){z[b]=e;const t=(c>>2)*12+(c&3)*3,u=b*4;d[u]=lut[t];d[u+1]=lut[t+1];d[u+2]=lut[t+2]}}}});
    // lineas donde una parte tapa a otra, y contorno oscuro
    const osc=[];for(let j=1;j<H-1;j++)for(let b=j*W+1,i=1;i<W-1;i++,b++){const e=z[b];if(!e)continue;const l=e+10;if(z[b-1]>l||z[b+1]>l||z[b-W]>l||z[b+W]>l||z[b-W-1]>l||z[b-W+1]>l||z[b+W-1]>l||z[b+W+1]>l)osc.push(b)}
    for(const b of osc)for(let k=0;k<3;k++)d[b*4+k]*=.42;for(let b=0;b<N;b++)if(z[b])d[b*4+3]=255;
    const B=[38*.8,16*.8,18*.8],or=new Int32Array(N);for(let p=0;p<2;p++){const nu=[];for(let j=1;j<H-1;j++)for(let b=j*W+1,i=1;i<W-1;i++,b++)if(!d[b*4+3]){const v=d[(b-1)*4+3]?b-1:d[(b+1)*4+3]?b+1:d[(b-W)*4+3]?b-W:d[(b+W)*4+3]?b+W:-1;if(v>=0){or[b]=p?or[v]:v;if(p&&!or[b])or[b]=v;nu.push(b)}}for(const b of nu){const o=or[b];for(let k=0;k<3;k++)d[b*4+k]=(z[o]?d[o*4+k]*.16:0)+B[k];d[b*4+3]=255}}
    const c=document.createElement('canvas');c.width=W;c.height=H;c.getContext('2d').putImageData(img,0,0);return{c,x:x0,y:y0}}
// un mueble solo (un banco vacio), visto de frente o de espaldas
Gente.mueble=(n,pose)=>{const k=n+'|'+pose;let o=MUE.get(k);if(!o){const z=Gente.cosas[n+'-h'];if(!z||!z.poses[pose])return null;MUE.set(k,o=arma([z],pose,false))}return o};
class Persona{
  constructor(r){this.r={...r};this.cua=new Map()}
  get sexo(){return MUJER.has(this.r.cabeza)?'m':'h'}
  // espera a que lleguen las hojas nuevas y hasta entonces se cambia: nunca se ve a medias
  async viste(r={}){const n={...this.r,...r},s=MUJER.has(n.cabeza)?'m':'h',v=this.v=(this.v||0)+1,P=await Promise.all(PARTES.map(async p=>{const k=nom(p,n[p],s);return{...Gente.datos[k],h:await Gente.hoja(k),p}}));if(v!==this.v)return false;this.r=n;this.P=P;this.tinta();return true}
  tinta(){
    const{piel,pelo,tintes={}}=this.r,cab=this.P[0],a=lab(cab.piel),t=piel?lab(hex(piel)):a;this.cua.clear();
    this.P.forEach(z=>{const de=lab(z.piel),pr={};z.pal.forEach(([c,m])=>{if(!(m in pr))pr[m]=lab(c)});const ti=tintes[z.p]&&lab(hex(tintes[z.p])),pe=pelo&&lab(hex(pelo));
      z.lut=new Uint8Array((z.pal.length+1)*12);z.luP=null;
      z.pal.forEach(([c,m],i)=>{let l=lab(c);if(m===0)l=[t[0]+(l[0]-de[0])*.9,t[1]+(l[1]-de[1])*.8,t[2]+(l[2]-de[2])*.8];else if(m===1&&pe)l=[pe[0]+(l[0]-pr[1][0])*.9,pe[1]+(l[1]-pr[1][1])*.5,pe[2]+(l[2]-pr[1][2])*.5];else if(m===2&&ti)l=[ti[0]+(l[0]-pr[2][0])*.85,ti[1]+(l[1]-pr[2][1])*.4,ti[2]+(l[2]-pr[2][2])*.4];
        const q=rgb(l);for(let s=0;s<4;s++)for(let k=0;k<3;k++)z.lut[(i+1)*12+s*3+k]=Math.min(255,q[k]*LUZ[s])});
      if(z.p==='cabeza'){z.luP=z.lut.slice();const q=rgb([t[0]*.72,t[1],t[2]]);z.pal.forEach(([,m],i)=>{if(m===3)for(let s=0;s<4;s++)for(let k=0;k<3;k++)z.luP[(i+1)*12+s*3+k]=q[k]})}})}
  // un cuadro ya armado: {c, x, y} con x,y desde el punto entre los pies
  // m: {lleva: lo que trae en la mano en vez de lo de siempre, mueble: el banco en que esta sentado}
  cuadro(pose,parpadea,solo,m){
    const pre=pose.replace(/\d+$/,''),ll=LLEVA[pre],tr=pre==='lf'||pre==='la'?(m&&m.lleva)||'':m&&m.lleva&&SUPLE[m.lleva]===ll?m.lleva:ll,   // lf, la: camina con lo que trae
    mu=m&&m.mueble&&pose.startsWith('bn')?m.mueble:'',k=pose+(parpadea?'*':'')+(solo||'')+'|'+(tr||'')+'|'+mu;let o=this.cua.get(k);if(o)return o;
    const ex=solo?[]:[tr&&Gente.cosas[tr+'-'+this.sexo],mu&&Gente.cosas[mu+'-'+this.sexo]].filter(z=>z&&z.poses[pose]),P=solo?this.P.filter(z=>z.p===solo):[...this.P,...ex];this.cua.set(k,o=arma(P,pose,parpadea));return o}

}
Gente.Persona=Persona;G.Gente=Gente;
})(window);
