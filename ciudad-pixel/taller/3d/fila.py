# Parte una hilera en 3D en sus personajes y deja a cada uno centrado y a la medida.
from parte import *
def fila(r,giro=90,alto=55.):
    """lista de (P,F,U,T) de izquierda a derecha segun la hoja"""
    P,F,U,T=lee(r,giro); y=P[:,1]; h,_=np.histogram(y,bins=800,range=(y.min()-1,y.max()+1)); e=np.linspace(y.min()-1,y.max()+1,801); L,n=nd.label(nd.binary_dilation(h>0,iterations=1)); out=[]
    b=np.clip(np.searchsorted(e,y)-1,0,799); g=L[b]
    for k in range(1,n+1):
        m=g==k
        if m.sum()<5000: continue
        mapa=-np.ones(len(P),int); mapa[m]=np.arange(m.sum()); f=F[m[F].all(1)]; Q=P[m].copy(); out.append((Q,mapa[f],U[m],T))
    out.sort(key=lambda q:-q[0][:,1].mean()); return out     # izquierda de la hoja = Y mayor
