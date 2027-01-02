# Ultimo repaso a las piezas: piel pareja y del tono de la pintura original, colores en su material, cabeza de ellas mas asentada, pelo por fuera de la ropa. Y las cosas que llevan en la mano.
from gente import *; from PIL import Image; import numpy as np; from scipy.spatial import cKDTree
CAR={'corto':('CM',136),'chinos':('CM',387),'rastas':('CM',652),'guero':('CM',912),'lacio':('CM',1160),'afro':('CW',157),'ondas':('CW',413),'hongo':('CW',660),'coleta':('CW',905),'trenzas':('CW',1155)}
OTRO={'rastas':{(137,120,106):('pelo',(58,50,52))},'ondas':{(174,75,40):('pelo',None),(125,37,13):('pelo',None),(34,33,35):('fijo',None)},'coleta':{(195,140,99):('pelo',None),(171,105,52):('pelo',None),(58,48,48):('otro',None)},'afro':{(212,191,185):('fijo',None)},'pelon':{(89,45,27):('pelo',None)}}
def pinta(n):
    f,x=CAR[n]; a=np.asarray(Image.open('filas/%s.png'%f).convert('RGB')).astype(float); k=2720/1300; q=a[int(395*k):int(425*k),int((x-40)*k):int((x+40)*k)].reshape(-1,3); l=q.sum(1); q=q[(l>np.quantile(l,.35))&(l<np.quantile(l,.95))]; return np.median(q,0)
CENTRA={'ondas':3.6}
def centra(z,dy):
    """la cabeza quedo corrida respecto al cuello: se recorre todo menos el cuello (que es una pieza suelta, la mas chica)"""
    from scipy.sparse import coo_matrix; from scipy.sparse.csgraph import connected_components
    V,F=z['V'],z['F']; n=len(V); g=coo_matrix((np.ones(len(F)*3),(np.r_[F[:,0],F[:,1],F[:,2]],np.r_[F[:,1],F[:,2],F[:,0]])),shape=(n,n)); k,e=connected_components(g,directed=False); t=np.bincount(e,minlength=k)
    cu=[i for i in range(k) if t[i]>20 and np.abs(V[e==i][:,1]).max()<2.6 and V[e==i][:,2].min()<-1.5]; m=~np.isin(e,cu); z['V']=V+np.c_[np.zeros(n),dy*m,np.zeros(n)].astype(V.dtype); print('centra',k,'piezas; cuello',[int(t[i]) for i in cu],'se mueven',int(m.sum()),'de',n)
PEINA={'ondas':dict(cae=4.5),'trenzas':dict(cae=4.),'rastas':dict(cae=3.5)}
def peina(z,w,atras=None,ancho=None,cae=None):
    """acomoda el pelo largo: los mechones de los lados no pasan de la sien (no tapan la cara), no abren de mas, y lo que cuelga sigue al cuerpo"""
    V=z['V']=z['V'].copy(); y=np.abs(V[:,1])
    if atras is not None:
        lim=atras+np.clip((5.6-y)/1.6,0,1)*7; g=np.clip((12.6-V[:,2])/1.6,0,1)*np.clip((V[:,2]+.5)/1.5,0,1)*w; V[:,0]=np.where(V[:,0]>lim,V[:,0]+g*(lim+(V[:,0]-lim)*.2-V[:,0]),V[:,0])
    if ancho is not None: V[:,1]=np.where(w&(y>ancho),np.sign(V[:,1])*(ancho+(y-ancho)*.4),V[:,1])
    if cae is not None:
        t=(w*np.clip((cae-V[:,2])/cae,0,1)).astype(np.float32); z['W']={**{k:v*(1-t) for k,v in z['W'].items()},'melena':t}
def repasa(c):
    S={}; L=lambda q:L_(q)
    for (n,p),z in c.items():
        z=dict(z); pal=[(list(map(float,a)),m) for a,m in z['pal']]
        if p=='cabeza':
            if n in CENTRA: centra(z,CENTRA[n])
            o=OTRO.get(n,{}); pal=[(list(map(float,o[t][1] or a)),o[t][0]) if (t:=tuple(round(v) for v in a)) in o else (a,m) for a,m in pal]
            # el tono que mas se ve en la cara, de frente
            i,_,_=ficha(dict(z,pal=pal),paso(ELLOS,0,0),ELLOS,.5); k=np.bincount(i[:150][i[:150]>0],minlength=len(pal)+1)[1:]; pi=[j for j,(a,m) in enumerate(pal) if m=='piel']; j=max(pi,key=lambda q:k[q]); de=L(pal[j][0]); a=L(pinta(n)) if n in CAR else de
            if n in CAR: a=a*.75+de*.25
            pal=[(R_(np.r_[max(a[0]-(9 if n=='pelon' else 26),a[0]+(L(q)[0]-de[0])*.8),a[1:]+(L(q)[1:]-de[1:])*.5]),m) if m=='piel' else (q,m) for q,m in pal]; z['piel']=R_(a); print(n,[round(v) for v in pal[j][0]],'era',[round(v) for v in R_(de)])
            hp=np.array([False]+[m=='pelo' for _,m in pal]); w=np.zeros(len(z['V']),bool); w[np.unique(z['F'][hp[z['c']]])]=1; z['fuera']=(4.5*w*np.clip((3.5-z['V'][:,2])/3.5,0,1)).astype(np.float32) if n not in('pelon',) else np.zeros(len(z['V']),np.float32)
            if n in PEINA: peina(z,w,**PEINA[n])
        else:
            pal=[(list(z['piel']),m) if m=='piel' else (a,m) for a,m in pal]
            if n=='puffer' and p=='arriba': pal=[((234.,173.,40.),'tela') if round(a[1])==173 else (a,m) for a,m in [(x,y) for x,y in [(list(map(float,q)),w) for q,w in z['pal']]]]; pal=[(list(z['piel']),m) if m=='piel' else (list(a),m) for a,m in pal]
            if n=='playera': pal=[(list(z['piel']),'piel') if m!='piel' and a[0]>a[2]*1.35 and p=='arriba' else (a,m) for a,m in pal]
        fc=z['c'].copy(); ce=z['V'][z['F']].mean(1); mt=np.array(['']+[m for _,m in pal]); u=lambda w: 1+next(i for i,(_,m) in enumerate(pal) if m==w)
        def cambia(malas,buenas):
            if malas.any() and buenas.any(): fc[malas]=z['c'][np.nonzero(buenas)[0][cKDTree(ce[buenas]).query(ce[malas])[1]]]
        if p=='cabeza':
            es=mt[z['c']]
            if n=='ondas': cara=(ce[:,0]>.5)&(np.abs(ce[:,1])<6.3)&(ce[:,2]<13.5); cambia((es!='pelo')&~cara&(ce[:,2]>1.2),(es=='pelo')&~cara)
            if n=='guero':   # por atras tambien tiene pelo, rapado abajo
                at=(es=='piel')&(ce[:,2]>4.5)&(ce[:,0]<-1.2); pal=pal+[((176.,128.,78.),'pelo'),((196.,140.,98.),'pelo')]; k=len(pal); alto=ce[:,2]>7.5+1.2*np.sin(ce[:,1]*9)*np.sin(ce[:,0]*9); fc[at&alto]=k-1; fc[at&~alto]=k
            if n in MUJER: z['V']=z['V']-[0,0,1.]
        else:
            es=mt[z['c']]; J=z['Q']
            if p=='arriba':
                cambia((es=='piel')&(ce[:,2]>J['hombroi'][2]-7)&(np.abs(ce[:,1])<5),(es!='piel')&(ce[:,2]>J['hombroi'][2]-9)&(np.abs(ce[:,1])<6)); z['fuera']=(2.4*np.clip((J['caderai'][2]+6-z['V'][:,2])/3,0,1)*(np.abs(z['V'][:,1])<J['axila'][0]+.5)).astype(np.float32)
            if p=='abajo' and n=='puffer': cambia(es=='piel',es=='tela')
            if p=='abajo': z['fuera']=(-1.6*np.clip((z['V'][:,2]-J['caderai'][2]-1.5)/3,0,1)).astype(np.float32)
            if p=='tenis' and (es!='piel').any(): cambia(es=='piel',es!='piel')
            if p=='tenis' and n=='puffer': pal=[((236.,238.,242.),m) if a[2]>a[0]+12 or m=='piel' else (a,m) for a,m in pal]
        z['c']=fc
        z['pal']=pal; S[n,p]=z
    return S
def caja(a,b,c=1):
    a,b=np.array(a,float),np.array(b,float); V=np.array([[(a,b)[i][0],(a,b)[j][1],(a,b)[k][2]] for i in(0,1) for j in(0,1) for k in(0,1)]); F=[(0,1,3),(0,3,2),(4,6,7),(4,7,5),(0,4,5),(0,5,1),(2,3,7),(2,7,6),(0,2,6),(0,6,4),(1,5,7),(1,7,3)]; return V,np.array(F),np.full(12,c)
def torno(perfil,eje_=2,n=20,c=1,centro=(0,0,0)):
    """gira un perfil (radio, altura)"""
    a=np.arange(n)/n*2*np.pi; V=[np.c_[np.cos(a)*r,np.sin(a)*r,np.full(n,h)] for r,h in perfil]; V=np.vstack(V+[[[0,0,perfil[0][1]]],[[0,0,perfil[-1][1]]]]); F=[]; cc=[]; cs=c if isinstance(c,(list,tuple)) else [c]*(len(perfil)+1)
    for j in range(len(perfil)-1):
        for i in range(n): p,q=j*n+i,j*n+(i+1)%n; F+=[(p,q,p+n),(q,q+n,p+n)]; cc+=[cs[j+1]]*2
    m=len(perfil)*n
    for i in range(n): F+=[(m,(i+1)%n,i),(m+1,m-n+i,m-n+(i+1)%n)]; cc+=[cs[0],cs[-1]]
    V=V if eje_==2 else V[:,[2,0,1]] if eje_==0 else V[:,[1,2,0]]; return V+np.array(centro,float),np.array(F),np.array(cc)
def junta(*P):
    V,F,C=[],[],[]; n=0
    for v,f,c in P: V.append(v); F.append(f+n); C.append(c); n+=len(v)
    return np.vstack(V),np.vstack(F).astype(np.int64),np.concatenate(C).astype(np.int16)
# cada cosa se dibuja parada en el mundo, pegada al puño: (mano, geometria, paleta)
COSAS={
 'celular':('md',lambda:junta(caja((1.2,-.2,-.6),(1.9,3.4,5.),1),caja((1.05,.05,-.2),(1.25,3.15,4.6),2)),[((38,40,52),'otro'),((126,214,246),'otro')]),
 'taza':('md',lambda:junta(torno([(1.5,0),(1.75,3.4)],c=[1,1,2],centro=(2.2,0,-1.2)),torno([(1.95,0),(1.95,.7)],c=3,centro=(2.2,0,.2))),[((250,246,238),'otro'),((96,54,34),'otro'),((214,90,60),'otro')]),
 'copa':('md',lambda:junta(torno([(1.2,0),(.25,.3),(.25,2.),(1.5,3.4),(1.5,4.8)],c=[1,1,1,2,2,2],centro=(2.,0,-.8)),),[((228,240,246),'otro'),((240,180,70),'otro')]),
 'refresco':('md',lambda:junta(torno([(1.2,0),(1.6,4.)],c=[1,1,2],centro=(2.1,0,-1.4)),torno([(1.75,0),(1.75,.5)],c=2,centro=(2.1,0,2.6)),torno([(.22,0),(.22,2.4)],c=3,centro=(2.3,0,3.)),),[((222,52,52),'otro'),((250,248,242),'otro'),((60,140,220),'otro')]),
 'palomitas':('mi',lambda:junta(*[x for i in range(8) for x in [torno([(1.7,0),(2.3,4.2)],n=8,c=[1,1+i%2,1],centro=(2.4,0,-1.4))][:1 if i==0 else 0]],*[torno([(.1,-.9),(.9,0),(.1,.9)],n=6,c=3,centro=(2.4+1.3*np.cos(a),1.3*np.sin(a),3.1+.3*np.cos(3*a))) for a in np.arange(7)/7*2*np.pi],torno([(.1,-1),(1.1,0),(.1,1)],n=6,c=3,centro=(2.4,0,3.9))),[((214,48,48),'otro'),((250,244,236),'otro'),((252,232,160),'otro')]),
 'pesas':('mm',lambda:junta(torno([(.45,-3.6),(.45,3.6)],eje_=1,c=1),torno([(1.9,-4.2),(2.2,-3.8),(2.2,-2.6),(1.9,-2.2)],eje_=1,c=2),torno([(1.9,2.2),(2.2,2.6),(2.2,3.8),(1.9,4.2)],eje_=1,c=2)),[((170,174,184),'otro'),((52,54,66),'otro')]),
}

def prisma(C,x0,x1,lado,cara):
    """un contorno (a lo ancho, a lo alto) con grosor de x0 a x1"""
    C=np.array(C,float); n=len(C); V=np.vstack([np.c_[np.full(n,x0),C],np.c_[np.full(n,x1),C],[[x0,*C.mean(0)],[x1,*C.mean(0)]]]); F=[];c=[]
    for i in range(n): q=(i+1)%n; F+=[(i,q,i+n),(q,q+n,i+n),(2*n,q,i),(2*n+1,i+n,q+n)]; c+=[lado,lado,cara,cara]
    return V,np.array(F),np.array(c)
def guitarra():
    # contorno de guitarra electrica visto de frente, cuerpo con dos cuernos
    C=[(-4.6,0),(-4.3,-2.4),(-2.8,-3.5),(-.6,-3.1),(.6,-2.5),(2.,-3.),(3.6,-3.3),(4.,-2.3),(2.6,-1.3),(2.4,0),(2.6,1.2),(4.6,2.1),(4.9,3.1),(3.4,3.4),(1.2,2.6),(-.4,3.),(-2.6,3.6),(-4.2,2.5)]
    g=junta(prisma(C,0,1.1,2,1),caja((1.05,-2.6,-1.5),(1.3,1.4,1.1),3),caja((1.1,2.4,-.5),(1.6,13.5,.5),4),caja((1.05,13.5,-.9),(1.55,16.2,.9),5),caja((1.3,-3.2,-.75),(1.6,-2.2,.75),5)); R=eje((1,0,0),.42); return (g[0]*1.3@R.T+[6.6,-4.6,20.4],g[1],g[2])
COSAS['rebanada']=('md',lambda:junta(prisma([(-2.,0),(2.,0),(0,4.8)],1.2,1.75,2,1),caja((1.1,-2.2,-.5),(1.9,2.2,.25),2),*[caja((1.75,y-.42,z-.42),(1.95,y+.42,z+.42),3) for y,z in((-.7,.9),(.6,1.5),(0,2.8))]),[((250,200,88),'otro'),((216,150,84),'otro'),((196,48,42),'otro')])
COSAS['taco']=('md',lambda:junta(prisma([(2.5*np.cos(a),2.5*np.sin(a)) for a in np.linspace(np.pi,2*np.pi,9)],1.,2.5,1,1),caja((1.15,-2.,-.2),(2.35,2.,.75),2),*[caja((1.3+.5*(i%2),y-.4,.6),(1.8+.5*(i%2),y+.4,1.15),3+i%2) for i,y in enumerate((-1.3,-.4,.5,1.4))]),[((240,196,104),'otro'),((128,72,48),'otro'),((104,172,76),'otro'),((206,62,52),'otro')])
COSAS['guitarra']=('torso',guitarra,[((214,44,40),'otro'),((130,22,26),'otro'),((246,240,228),'otro'),((196,140,84),'otro'),((92,54,36),'otro')])
SB=27.   # alto del asiento de los bancos
def palo(a,b,r,c,n=6):
    """un palo redondo de a a b"""
    a,b=np.array(a,float),np.array(b,float); d=b-a; L=np.linalg.norm(d); V,F,cc=torno([(r,0),(r,L)],n=n,c=c); z=np.array([0,0,1.]); u=d/L; k=np.cross(z,u); q=np.linalg.norm(k)
    R=np.eye(3) if q<1e-9 else eje(k/q,np.arctan2(q,z@u)); return V@R.T+a,F,cc
def aro(r,z,g,c,n=14): A=np.arange(n+1)/n*2*np.pi; return [palo((r*np.cos(A[i]),r*np.sin(A[i]),z),(r*np.cos(A[i+1]),r*np.sin(A[i+1]),z),g,c,n=5) for i in range(n)]
def cojin(r,c_lado,c_arriba,h=2.6): return torno([(r-.7,SB-h),(r,SB-h+.5),(r,SB-.7),(r-.5,SB-.15),(r-1.6,SB)],n=20,c=[c_lado,c_lado,c_lado,c_arriba,c_arriba,c_arriba])
def banco4(pata=.8):
    """banco alto de cuatro patas abiertas, aro para los pies y cojin: 1 patas, 2 aro, 3 canto del cojin, 4 cojin"""
    P=[palo((7.4*np.cos(a),7.4*np.sin(a),0),(5.*np.cos(a),5.*np.sin(a),SB-2.4),pata,1) for a in np.pi/4+np.arange(4)*np.pi/2]
    return junta(*P,*aro(6.05,15.1,.62,2),torno([(5.6,SB-3.1),(5.6,SB-2.5)],n=16,c=1),cojin(7.,3,4,h=3.))
def banco1():
    """banco de pedestal: base redonda, columna, aro y cojin"""
    return junta(torno([(5.6,0),(5.6,.5),(4.6,1.1),(1.5,1.5)],n=18,c=1),palo((0,0,1.2),(0,0,SB-2.4),1.25,1,n=8),*aro(5.9,15.1,.62,1),*[palo((1.*np.cos(a),1.*np.sin(a),15.1),(5.9*np.cos(a),5.9*np.sin(a),15.1),.38,1,n=4) for a in np.arange(3)/3*2*np.pi+.5],torno([(2.,SB-3.4),(5.4,SB-2.5)],n=16,c=1),cojin(6.9,2,3,h=3.1))
COSAS['banco-oro']=('piso',banco4,[((218,172,84),'otro'),((236,196,110),'otro'),((26,84,66),'otro'),((40,120,94),'otro')])
COSAS['banco-neon']=('piso',banco1,[((150,150,178),'otro'),((250,84,196),'otro'),((74,58,120),'otro')])
COSAS['banco-madera']=('piso',banco4,[((112,68,42),'otro'),((176,132,64),'otro'),((150,30,36),'otro'),((196,52,54),'otro')])
COSAS['tarro']=('md',lambda:junta(torno([(1.55,0),(1.75,4.3)],c=[1,1,1],centro=(2.1,0,-1.3)),torno([(1.85,0),(1.7,1.1)],c=2,centro=(2.1,0,3.)),*[palo((2.1,-1.7,-.4+1.2*i),(2.1,-2.9,.2+.6*i),.32,3,n=4) for i in(0,2)],palo((2.1,-2.9,.2),(2.1,-2.9,1.4),.32,3,n=4)),[((240,170,52),'otro'),((252,246,232),'otro'),((226,230,238),'otro')])
COSAS['tablet']=('mi',lambda:junta(caja((1.2,-5.6,-.8),(1.8,.6,4.4),1),caja((1.05,-5.3,-.5),(1.25,.3,4.1),2)),[((52,56,70),'otro'),((150,222,246),'otro')])
MUEBLES={n for n,v in COSAS.items() if v[0]=='piso'}
def cosa(n,J,o):
    """la cosa ya puesta en la mano, en el mundo"""
    m,f,pal=COSAS[n]; V,F,c=f(); N=normales(V,F); o=dict(o); m=o.pop('_mano',m) if m in('md','mi') else (o.pop('_mano',0),m)[1]; B=arma(J,o,J); L=[]
    for h in(('md','mi') if m=='mm' else (m,)):
        if h=='piso': L.append((V,F,c)); continue
        if h=='torso': T=B['torso'] if 'torso' in B else np.eye(4); L.append((V@T[:3,:3].T+T[:3,3]-T[:3,:3]@[0,0,0],F,c)); continue
        w=J['muneca'+h[1]]; q=w+(w-J['codo'+h[1]])/np.linalg.norm(w-J['codo'+h[1]])*1.9; p=(B[h]@np.r_[q,1])[:3]; X=V if n not in('celular','tablet') else V@eje((0,1,0),.35).T; L.append((X+p,F,c))
    V,F,c=junta(*L); return dict(v=V,F=F,c=c,pal=pal,piel=(0,0,0))
