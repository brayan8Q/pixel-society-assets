# Separacion general: 1 cabeza, 2 arriba con brazos y manos, 3 abajo con piernas, 4 calzado. Las alturas salen del esqueleto de cada cuerpo.
from fila import *
def esq(cuello,axila,tapa,hombro,codo,muneca,cadera,rodilla,tobillo,mano=10.6):
    j=dict(cuello=np.array(cuello,float),axila=axila,tapa=tapa,mano=(mano,)); L=dict(hombro=hombro,codo=codo,muneca=muneca,cadera=cadera,rodilla=rodilla,tobillo=tobillo)
    for q,s in(('i',1),('d',-1)):
        for n,v in L.items(): j[n+q]=np.array([v[0],v[1]*s,v[2]],float)
    return j
def escala(J,k): return {n:(tuple(np.array(v)*k) if isinstance(v,tuple) else v*k) for n,v in J.items()}
QB=esq((-.3,0,35.5),(8.,25.),(5.6,34.),(-.5,6.3,31.5),(-.3,10.6,26.4),(-.3,14.,21.8),(-.3,3.6,16.2),(-.2,3.9,10.4),(-.6,4.3,4.8))
QW=esq((0,0,36.6),(6.4,25.4),(4.8,33.8),(-.2,5.2,31.6),(0,8.6,27.5),(0,11.2,24.),(0,2.9,20.),(0,3.1,11.8),(-.2,3.3,4.6))
def parte4(P,F,U,T,J,hem,bota,bufanda=1.5):
    w=suelda(P,F,.22 if len(P)>1e5 else None); n=w.max()+1; f=w[F]; f=f[(f[:,0]!=f[:,1])&(f[:,1]!=f[:,2])&(f[:,0]!=f[:,2])]; p=np.zeros((n,3)); p[w]=P
    t=T[::2,::2]; h,l=t.shape[:2]; c=t[np.clip((U[:,1]*h).astype(int),0,h-1),np.clip((U[:,0]*l).astype(int),0,l-1)]; lab=np.zeros((n,3)); lab[w]=rgb2lab(c[None]/255.)[0]
    N=normales(p,f.astype(np.int64)); N=N if ((p-p.mean(0))*N).sum()>0 else -N
    e=np.vstack([f[:,[0,1]],f[:,[1,2]],f[:,[2,0]]]); e=np.unique(np.sort(e,1),axis=0); i,j=e.T; d=p[j]-p[i]; L=np.linalg.norm(d,axis=1)+1e-6; conc=np.clip(-((N[j]-N[i])*d).sum(1)/L,0,2); dc=np.linalg.norm((lab[j]-lab[i])*[.5,1,1],axis=1)
    g=np.exp(-(dc/7)**2)*np.exp(-conc*5)/np.maximum(L,.05)+2e-4; A=sp.coo_matrix((np.r_[g,g],(np.r_[i,j],np.r_[j,i])),(n,n)).tocsr(); D=sp.diags(np.asarray(A.sum(1)).ravel()); Lp=(D-A).tocsc()
    X,Y,Z=p.T; s=np.zeros(n,int); ax,az=J['axila']; cu=J['cuello'][2]; aY=np.abs(Y)
    s[(aY>ax+1)&(Z>J['munecai'][2]-9)&(Z<cu-3)]=2; s[(Z>hem+1.4)&(Z<cu-bufanda-3.5)&(aY<ax+1)]=2
    s[(Z>bota+.9)&(Z<hem-1.3)&(aY<ax+.5)]=3; s[(Z<bota-1.6)|((Z<bota-.3)&(X>2.6))]=4; s[(Z>cu+5)|((Z>cu+1.6)&(X>5.)&(aY<4))]=1
    li=s==0; K=Lp[li][:,li]; B=-Lp[li][:,~li]; lu=splu(K+sp.eye(K.shape[0])*1e-9); R=np.stack([lu.solve(B@(s[~li]==k).astype(float)) for k in range(1,5)],1); o=s.copy(); o[li]=R.argmax(1)+1
    return o[w]
CUERPOS={}   # nombre: (archivo, lugar en la hilera, esqueleto, escala, hem, bota)
for i,(n,h,b) in enumerate((('playera',20.,6.2),('traje',18.2,4.4),('varsity',20.,5.2),('morada',19.6,6.1))): CUERPOS[n]=('rB',i,QB,1.,h,b)
for i,(n,h,b) in enumerate((('crema',20.9,6.5),('bomber',25.,6.5),('moto',24.4,8.8),('turquesa',25.6,6.4))): CUERPOS[n]=('rW',i,QW,.95,h,b)
def cuerpo(n):
    r,i,Q,k,h,b=CUERPOS[n]
    if (r,i) not in _c:
        for j,x in enumerate(fila(r+'/m.glb')): _c[r,j]=x
    P,F,U,T=_c[r,i]; P=P-[0,(P[:,1].min()+P[:,1].max())/2,P[:,2].min()]; P=P*55/P[:,2].max(); return P,F,U,T,Q,k,h,b
_c={}
