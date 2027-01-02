// La vida de un lugar: el personal, que siempre esta, y la gente que entra, se acomoda, hace algo un rato y se va.
// Datos de un lugar: nodos y ligas (por donde se camina), entradas, sitios (donde alguien se queda), personal y tapas.
(function(G){
const azar=a=>a[Math.floor(Math.random()*a.length)],entre=(a,b)=>a+Math.random()*(b-a);
// El elenco: una persona por peinado, cada quien con su ropa. Asi se cargan pocas hojas.
const ELENCO=[['pelon','negra','negra','negra'],['corto','playera','morada','varsity'],['chinos','varsity','varsity','varsity'],['rastas','morada','negra','morada'],['guero','crema','playera','crema'],['lacio','negra','crema','playera'],
 ['chongo','turquesa','turquesa','turquesa'],['afro','puffer','bomber','puffer'],['ondas','moto','puffer','bomber'],['hongo','bomber','moto','moto'],['coleta','crema','turquesa','crema'],['trenzas','puffer','moto','turquesa']]
 .map(([cabeza,arriba,abajo,tenis])=>({cabeza,arriba,abajo,tenis}));
const PLATICA=new Set(['habla','splat','bplat']);
class Vida{
  constructor(L,d){this.L=L;this.d=d;this.oc=new Map();this.gente=[];this.vivo=true;this.ad={};
    // con piso: nadie se para donde no caben los pies. El punto de un sitio de pie (o el pie de un asiento) se corre al piso libre mas cercano.
    if(L.piso)this.d=d={...d,sitios:d.sitios.map(s=>s.pie?{...s,pie:L.piso.junto(...s.pie)}:s.as||s.ronda||s.fijo?s:{...s,p:L.piso.junto(...s.p)})};
    for(const l of d.ligas||[]){const[a,b]=l.split('-');(this.ad[a]??=[]).push(b);(this.ad[b]??=[]).push(a)}}
  // de un nodo a otro, por las ligas
  ruta(a,b){if(a===b)return[a];const de={[a]:null},q=[a];while(q.length){const n=q.shift();for(const m of this.ad[n]||[])if(!(m in de)){de[m]=n;if(m===b){const r=[b];let k=n;while(k!=null){r.unshift(k);k=de[k]}return r}q.push(m)}}return[a,b]}
  // camina hasta un sitio (a su pie, si es asiento) o hasta un nodo. Con piso, la ruta se busca al echar a andar.
  anda(g,hasta,p){if(this.L.piso)this.L.haz(g,{va:p||this.d.nodos[hasta]});else{const r=this.ruta(g.nodo,hasta);for(const n of r.slice(1))this.L.haz(g,{ir:this.d.nodos[n]});if(p)this.L.haz(g,{ir:p})}g.nodo=hasta}
  async abre(quieto,llena){
    const L=this.L,d=this.d,usadas=new Set((d.personal||[]).map(s=>s.ropa.cabeza));this.quieto=quieto;
    await Promise.all((d.personal||[]).map(async s=>{const p=new G.Gente.Persona(s.ropa);await p.viste();if(!this.vivo)return;const q=s.puestos[0],g=L.mete(p,...q.p,q.mira,{es:'personal',dato:s,i:0,vive:g=>this.turno(g),hondo:q.hondo||0,z:q.z||0});this.gente.push(g);this.turno(g,true)}));
    const el=ELENCO.filter(e=>!usadas.has(e.cabeza)).sort(()=>Math.random()-.5).slice(0,d.cuantos||6);
    el.forEach(async(r,i)=>{const p=new G.Gente.Persona(r);await p.viste();if(!this.vivo)return;const g=L.mete(p,-999,-999,'dr',{es:'visita',ver:0,meta:0,est:'fuera',visitas:0,vive:g=>this.sigue(g)});this.gente.push(g);
      // al abrir, la mitad ya esta adentro
      if(i<Math.ceil(el.length*.6)||quieto||llena){const s=this.libre(g);if(s){this.toma(g,s);g.nodo=s.n;[g.x,g.y]=s.pie||d.nodos[s.n];g.ver=g.meta=1;g.est='en';this.llega(g,s,true);return}}
      L.haz(g,{s:quieto?1e9:1+i*2.5})});
  }
  cierra(){this.vivo=false;this.L.gente=this.L.gente.filter(g=>!this.gente.includes(g))}
  libre(g){const l=this.d.sitios.filter(s=>!this.oc.has(s)&&s!==g.sitio);if(!l.length)return null;let t=l.reduce((a,s)=>a+(s.w||1),0)*Math.random();for(const s of l){t-=s.w||1;if(t<=0)return s}return l[0]}
  toma(g,s){if(g.sitio)this.oc.delete(g.sitio);g.sitio=s;if(s)this.oc.set(s,g)}
  elige(s){let a=azar(s.hace);if(PLATICA.has(a)&&s.con!=null){const o=this.oc.get(this.d.sitios.find(q=>q.id===s.con));if(!o||o.est!=='en')a=s.hace.find(q=>!PLATICA.has(q))||'quieto'}return a}
  // ya en su sitio: se acomoda y hace lo suyo un rato. Un asiento (s.as) se toma de un salto desde su pie; a lo demas se llega caminando.
  llega(g,s,ya,primero){
    const L=this.L;
    if(s.lleva)L.haz(g,{fn:()=>{g.lleva=s.lleva}});
    if(s.as)L.haz(g,{lugar:s.p,z:s.z||0,hondo:s.hondo||0,mira:s.mira,fn:()=>this.banco(g,s,true)});else{if(!ya)L.haz(g,{ir:s.p});else[g.x,g.y]=s.p;L.haz(g,{mira:s.mira,z:s.z||0,hondo:s.hondo||0})}
    if(s.ronda){L.haz(g,{trote:!!s.corre});for(let v=0;v<(s.vueltas||2);v++)for(const p of s.ronda)L.haz(g,{ir:p});L.haz(g,{trote:false});return}
    let t=entre(...(s.t||[14,34]))*(ya?Math.random()*.8+.2:1);while(t>0){const a=primero||this.elige(s),k=entre(4.5,9);primero=null;L.haz(g,{s:k,acc:a,mira:s.mira});t-=k}
  }
  // se levanta y vuelve al pasillo
  // un banco alto es un mueble: mientras alguien lo ocupa se dibuja junto con esa persona
  banco(g,s,si){if(!s.banco)return;const m=this.L.muebles.find(m=>m.id===s.id);g.mueble=si?s.banco:null;if(m)m.de=si?g:null}
  // Con vida propia: quien llega a un lugar con mostrador primero pide (platica, espera), y ya con lo suyo en la mano se va
  // caminando a donde se lo toma. `pide` del lugar dice en que sitios se pide y que dan segun lo que se hace con ello.
  mostrador(g){const p=this.d.pide;if(!p||Math.random()>.8)return null;const c=this.d.sitios.filter(s=>p.en.includes(s.id)&&!this.oc.has(s));return c.length?azar(c):null}
  pide(g,c){const L=this.L,p=this.d.pide;g.est='en';L.haz(g,{ir:c.p},{mira:c.mira,z:0,hondo:0},{s:entre(2.5,4.5),acc:'habla',mira:c.mira},{s:entre(2,3.5),acc:'quieto',mira:c.mira},{fn:()=>{
    const l=this.d.sitios.filter(s=>!this.oc.has(s)&&!p.en.includes(s.id)&&(s.hace||[]).some(a=>p.da[a])),s=l.length?azar(l):null;if(!s)return;   // no hay donde: se queda un rato y sigue su vida
    const a=azar(s.hace.filter(a=>p.da[a]));g.lleva=p.da[a];g.carga=true;g.est='yendo';g.visitas=1;this.toma(g,s);this.anda(g,s.n,s.pie||s.p);L.haz(g,{fn:()=>{g.carga=false;g.est='en';this.llega(g,s,false,a)}})}},{s:entre(3,6),acc:'quieto',mira:c.mira})}
  sale(g){const s=g.sitio,L=this.L;if(!s)return;L.haz(g,{fn:()=>{g.lleva=null;g.carga=false}});if(s.as)L.haz(g,{lugar:s.pie||this.d.nodos[s.n],z:0,hondo:0,fn:()=>this.banco(g,s,false)});else{L.haz(g,{z:0,hondo:0});if(s.pie)L.haz(g,{ir:s.pie})}}
  sigue(g){
    const L=this.L,d=this.d;if(this.quieto)return L.haz(g,{s:1e9});
    if(g.est==='fuera'){
      const c=this.mostrador(g),s=c||this.libre(g);if(!s)return L.haz(g,{s:3});const e=azar(d.entradas);this.toma(g,s);g.nodo=e;[g.x,g.y]=d.nodos[e];g.z=0;g.hondo=0;g.meta=1;g.est='yendo';g.visitas=0;
      this.anda(g,s.n,s.pie||s.p);L.haz(g,{fn:()=>{if(c)this.pide(g,c);else{g.est='en';this.llega(g,s)}}});return}
    if(g.est==='en'){
      g.visitas++;const s=g.visitas<3&&Math.random()<.55&&this.libre(g);this.sale(g);g.est='yendo';
      if(s){this.toma(g,s);this.anda(g,s.n,s.pie||s.p);L.haz(g,{fn:()=>{g.est='en';this.llega(g,s)}});return}
      this.toma(g,null);this.anda(g,azar(d.entradas));L.haz(g,{fn:()=>{g.meta=0;g.est='saliendo'}},{s:1.2},{fn:()=>{g.est='fuera';g.x=g.y=-999}},{s:entre(3,11)});return}
    L.haz(g,{s:1});
  }
  // el personal va de un puesto a otro
  turno(g,ya){
    const L=this.L,P=g.dato.puestos;if(!ya&&P.length>1){let i;do i=Math.floor(Math.random()*P.length);while(i===g.i);g.i=i;for(const p of P[i].por||[])L.haz(g,{ir:p});L.haz(g,{ir:P[i].p})}
    const q=P[g.i];L.haz(g,{mira:q.mira,hondo:q.hondo||0,z:q.z||0});if(this.quieto)return L.haz(g,{s:1e9,acc:q.hace[0],mira:q.mira});let t=entre(...(q.t||[8,18]));while(t>0){const k=entre(3.5,7);L.haz(g,{s:k,acc:azar(q.hace),mira:q.mira});t-=k}
  }
  avanza(dt){for(const g of this.gente)if(g.es==='visita'&&g.ver!==g.meta)g.ver=Math.max(0,Math.min(1,g.ver+Math.sign(g.meta-g.ver)*dt*2.2))}
}
G.Vida=Vida;G.ELENCO=ELENCO;
})(window);
