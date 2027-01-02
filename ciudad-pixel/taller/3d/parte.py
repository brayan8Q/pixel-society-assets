# Separa el cuerpo en cabeza, arriba, pantalon, tenis y manos: se siembra cada parte donde seguro es, y crece por la malla hasta donde cambia el color o hay un doblez.
from lee import *; from arma import *
from scipy import sparse as sp, ndimage as nd
from scipy.sparse.linalg import splu
from skimage.color import rgb2lab,lab2rgb
def esqueleto(P,**k):
    """las articulaciones del cuerpo base, en reposo (A)"""
    j=dict(cuello=np.array([-.3,0,34.5]),axila=(8.6,24.5),tapa=(6.0,33.5),mano=(10.6,)); m=(np.abs(P[:,1])>11)&(P[:,2]>20)&(P[:,2]<28); xb=float(np.median(P[m,0]))
    for q,s in(('i',1),('d',-1)):
        for n,v in dict(hombro=(-.9,6.6,30.8),codo=(xb-.3,11.0,26.2),muneca=(xb,14.9,20.9),cadera=(-.5,4.0,16.2),rodilla=(-.3,4.3,10.6),tobillo=(-.8,4.6,4.9)).items(): j[n+q]=np.array([v[0],v[1]*s,v[2]],float)
    j.update(k); return j
def separa(P,F,U,T,J,hem=(13,20.5),pan=8.8,leng=0):
    w=suelda(P,F,.28 if len(P)>1e5 else None); n=w.max()+1; f=w[F]; f=f[(f[:,0]!=f[:,1])&(f[:,1]!=f[:,2])&(f[:,0]!=f[:,2])]; p=np.zeros((n,3)); p[w]=P
    t=np.stack([nd.median_filter(T[::4,::4,k],5) for k in range(3)],-1); h,l=t.shape[:2]; c=t[np.clip((U[:,1]*h).astype(int),0,h-1),np.clip((U[:,0]*l).astype(int),0,l-1)]; lab=np.zeros((n,3)); lab[w]=rgb2lab(c[None]/255.)[0]
    N=-normales(p,f.astype(np.int64)); ctr=p.mean(0); N=N if ((p-ctr)*N).sum()>0 else -N
    e=np.vstack([f[:,[0,1]],f[:,[1,2]],f[:,[2,0]]]); e=np.unique(np.sort(e,1),axis=0); i,j=e.T; d=p[j]-p[i]; L=np.linalg.norm(d,axis=1)+1e-6; conc=np.clip(-((N[j]-N[i])*d).sum(1)/L,0,2); dc=np.linalg.norm((lab[j]-lab[i])*[.5,1,1],axis=1)
    g=np.exp(-(dc/7)**2)*np.exp(-conc*5)/np.maximum(L,.05)+2e-4; A=sp.coo_matrix((np.r_[g,g],(np.r_[i,j],np.r_[j,i])),(n,n)).tocsr(); D=sp.diags(np.asarray(A.sum(1)).ravel()); Lp=(D-A).tocsc()
    X,Y,Z=p.T; s=np.zeros(n,int); u=lambda a:a/np.linalg.norm(a)
    for q,sg in(('i',1),('d',-1)):
        M,C=J['muneca'+q],J['codo'+q]; a=(p-M)@u(M-C); lado=(Y*sg>10)&(Z<29); s[lado&(a>1.9)]=5; s[lado&(a<-1.3)]=2
        # en la muneca manda el color: lo que no parece piel es manga
        pm=np.median(lab[lado&(a>2.6)],0); zm=lado&(a>-3.2)&(a<2.6); dp=np.linalg.norm((lab-pm)*[.45,1,1],axis=1); s[zm&(a<.9)&(dp>20)]=2; s[zm&(a>.3)&(dp<9)]=5
    s[(Z>22)&(Z<30)&(np.abs(Y)<10)]=2; s[(Z>hem[1])&(Z<30)&(np.abs(Y)<9)]=2; s[(Z>40)|((Z>36.5)&(X>5.5)&(np.abs(Y)<4))]=1; s[(Z>pan)&(Z<hem[0])&(np.abs(Y)<10)]=3; s[(Z<2.6)|((X>1.2)&(Z<leng)&(np.abs(Y)<10.5))|((X>3.4)&(Z<7.5)&(np.abs(Y)<10.5))]=4
    li=s==0; K=Lp[li][:,li]; B=-Lp[li][:,~li]; lu=splu(K+sp.eye(K.shape[0])*1e-9); R=np.stack([lu.solve(B@(s[~li]==k).astype(float)) for k in range(1,6)],1); o=s.copy(); o[li]=R.argmax(1)+1
    return o[w],lab[w],(p,f,w,N,A)
