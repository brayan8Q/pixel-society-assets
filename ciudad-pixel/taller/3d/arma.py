# Le pone el esqueleto a un cuerpo recien convertido: mide donde estan hombros, codos, cadera, rodillas y tobillos, y reparte cada punto entre los huesos.
import numpy as np
from cuerpo import *
HUESOS=['torso','cabeza','bi','ai','mi','bd','ad','md','ti','ci','pi','td','cd','pd']   # brazo, antebrazo, mano, muslo, pantorrilla, pie (i: Y>0, d: Y<0)
def huecos(V,z,dz=.35,paso=.25):
    """tramos ocupados en Y a la altura z"""
    y=V[np.abs(V[:,2]-z)<dz,1]
    if len(y)<5: return []
    b=np.zeros(200,bool); b[np.clip(((y+25)/paso).astype(int),0,199)]=1
    from scipy.ndimage import binary_closing,label
    b=binary_closing(np.pad(b,3),iterations=2)[3:-3]; L,k=label(b); return [((np.nonzero(L==i+1)[0].min())*paso-25,(np.nonzero(L==i+1)[0].max()+1)*paso-25) for i in range(k)]
def mide(V):
    """articulaciones a partir de la silueta"""
    zs=np.arange(1,40,.25); T={z:huecos(V,z) for z in zs}
    # entrepierna: lo mas alto donde hay dos piernas separadas cerca del centro
    cr=max(z for z in zs if z<26 and len([t for t in T[z] if abs((t[0]+t[1])/2)<8 and t[1]-t[0]>1.5])>=2 and not any(t[0]<0<t[1] for t in T[z]))
    # axila: lo mas alto donde el torso y los dos brazos estan separados
    ax=max(z for z in zs if z>cr and len(T[z])>=3 and any(t[0]<0<t[1] for t in T[z]))
    t=[t for t in T[ax-.5] if t[0]<0<t[1]] or [t for t in T[ax] if t[0]<0<t[1]]; ancho=(t[0][1]-t[0][0])/2
    return dict(entrepierna=cr,axila=ax,ancho=ancho,T=T)
def pesos(V,J,parte,rh=2.2,rc=2.0,rm=.9,rp=2.0,rr=2.0,rt=1.1):
    """reparte cada punto entre los huesos. parte: 1 cabeza, 2 arriba, 3 pantalon, 4 tenis, 5 manos"""
    n=len(V); W={k:np.zeros(n) for k in HUESOS}; X,Y,Z=V.T; l=np.sign(Y); lado={1:'i',-1:'d'}; u=lambda a:a/np.linalg.norm(a); arriba=(parte==2)|(parte==5)
    libre=np.ones(n)
    for s in(1,-1):
        k=lado[s]; H,C,M=J['hombro'+k],J['codo'+k],J['muneca'+k]; d1,d2=u(C-H),u(M-C); m=arriba&(Y*s>0)
        # plano de la axila al hombro: lo de afuera es brazo; abajo de la axila hay hueco entre brazo y torso
        A=np.array([0,s*J['axila'][0],J['axila'][1]]); T=np.array([0,s*J['tapa'][0],J['tapa'][1]]); t=u(T-A); nn=np.array([0,-t[2]*-s,0]); nn=u(np.array([0,t[2],-t[1]])); nn=nn*np.sign(nn[1]*s)
        d=(V-A)@nn; d=np.where(Z<A[2],Y*s-A[1]*s,d); w=sua((d+rh)/(2*rh)); w=np.where((Z<A[2]-1),(Y*s>A[1]*s).astype(float),w)*m
        w[(parte==5)&m]=1; e=sua(((V-C)@u(d1+d2)+rc)/(2*rc)); g=sua(((V-M)@d2+rm)/(2*rm)); g=np.where(parte==5,np.maximum(g,0),g)
        W['b'+k]=w*(1-e); W['a'+k]=w*e*(1-g); W['m'+k]=w*e*g; libre-=w
    for s in(1,-1):
        k=lado[s]; H,R,T=J['cadera'+k],J['rodilla'+k],J['tobillo'+k]; m=(parte==3)|(parte==4)
        w=sua((H[2]+rp*.6-Z)/(2*rp))*sua((Y*s+.5)/1.0)*m; e=sua((R[2]-Z+rr)/(2*rr)); g=sua((T[2]-Z+rt)/(2*rt)); g=np.where(parte==4,np.maximum(g,sua((T[2]+2.5-Z)/1.6)),g*0)
        W['t'+k]=w*(1-e); W['c'+k]=w*e*(1-g); W['p'+k]=w*e*g; libre-=w
    W['cabeza']=(parte==1).astype(float); libre=np.where(parte==1,0,libre); W['torso']=np.maximum(libre,0); return W
def hueso(a0,b0,a1,b1,q=None):
    """lleva el hueso a0-b0 a a1-b1; q: giro extra"""
    a0,b0,a1,b1=[np.array(v,float) for v in(a0,b0,a1,b1)]; d=b0-a0; L=np.linalg.norm(d); u=d/L; k=np.linalg.norm(b1-a1)/L; R=gira(d,b1-a1)
    return mat(R@(np.eye(3)+(k-1)*np.outer(u,u)),a0,a1)
I4=np.eye(4)
def arma(J,o,Q=None):
    """de la postura (donde van pies, manos, cuanto baja la cadera, cuanto se inclina) a los huesos"""
    Q=Q or J; dif=lambda n:Q[n]
    baja,echa=o.get('baja',0),o.get('echa',0); cad=np.array([o.get('avance',0),0,J['caderai'][2]-baja]); c0=np.array([0,0,J['caderai'][2]]); T=mat(eje((0,1,0),echa)@eje((0,0,1),o.get('tuerce',0)),c0,cad); ap=lambda M,p:(M@np.r_[p,1])[:3]; B={}; ez=(J['cuello'][2]-J['caderai'][2])/(Q['cuello'][2]-Q['caderai'][2]); ey=J['hombroi'][1]/Q['hombroi'][1]; A_=np.diag([1.,ey,ez,1.]); A_[:3,3]=[0,0,J['caderai'][2]-ez*Q['caderai'][2]]; B['torso']=T@A_
    cu=J['cuello']; B['cabeza']=T@mat(eje((0,1,0),-echa*.6+o.get('asiente',-.06))@eje((0,0,1),o.get('voltea',0)),Q['cuello'],cu)
    B['melena']=T@mat(eje((0,1,0),-echa*.6+o.get('asiente',-.06)*.35)@eje((0,0,1),o.get('voltea',0)*.25),Q['cuello'],cu)   # el pelo que cuelga sigue al cuerpo mas que a la cabeza
    for k,s in(('i',1),('d',-1)):
        H0,R0,T0=J['cadera'+k],J['rodilla'+k],J['tobillo'+k]; H=H0+cad-c0; P=T0+np.array(o['pie'+k]); l=(np.linalg.norm(R0-H0)+np.linalg.norm(T0-R0))/2
        R=np.array(o['rod'+k],float) if 'rod'+k in o else dobla(H,P,max(l,np.linalg.norm(P-H)/2),(1,s*.12,.25)); B['t'+k]=hueso(Q['cadera'+k],Q['rodilla'+k],H,R); B['c'+k]=hueso(Q['rodilla'+k],Q['tobillo'+k],R,P); B['p'+k]=mat(eje((0,1,0),o.get('g'+k,0)),Q['tobillo'+k],P)
        S0,C0,M0=J['hombro'+k],J['codo'+k],J['muneca'+k]; S=ap(T,S0); M=np.array(o['mano'+k])+[cad[0],0,-baja]; l=(np.linalg.norm(C0-S0)+np.linalg.norm(M0-C0))/2; d=M-S; n=np.linalg.norm(d)
        if n>2*l*1.02: M=S+d/n*2*l*1.02
        C=dobla(S,M,l,o.get('codo'+k,(-.6,s*.8,-.8))); B['b'+k]=hueso(Q['hombro'+k],Q['codo'+k],S,C); A=hueso(Q['codo'+k],Q['muneca'+k],C,M); B['a'+k]=A; B['m'+k]=A@I4
    return B
def paso(J,F,amp=1,yaw=0):
    """el paso de los personajes de la app, a la medida de estas piernas"""
    L=J['caderai'][2]-J['tobilloi'][2]; q=L/15*.92; o={}; fr=lambda x:x-np.floor(x); xs={}
    for k,d in(('d',0),('i',.5)):
        f=fr(F+d); x=6.7*q*(1-4*f) if f<.5 else 6.7*q*(4*f-3); z=0 if f<.5 else 4.6*q*.85*np.sin((f-.5)*2*np.pi); xs[k]=x*amp
        g=-.14*(1-f/.06) if f<.06 else 0 if f<.34 else .34*(f-.34)/.2 if f<.54 else .34*(1-(f-.54)/.26) if f<.8 else -.14*(f-.8)/.2; o['pie'+k]=(x*amp*np.cos(yaw),-x*amp*np.sin(yaw),z*amp); o['g'+k]=g*amp
    br=sum(np.linalg.norm(J[a+'i']-J[b+'i']) for a,b in(('hombro','codo'),('codo','muneca'))); H=J['hombroi']
    for k,c,s in(('i','d',1),('d','i',-1)):
        x=xs[c]/(6.7*q)*br*.33; o['mano'+k]=(1.2+x,s*J['mano'][0],H[2]-br*.93+abs(x)*.3)
    o['baja']=.3+.75*amp*abs(np.sin(F*2*np.pi)); o['echa']=.05*amp; o['tuerce']=.06*amp*np.cos(F*2*np.pi); return o
