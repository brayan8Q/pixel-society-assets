# Cabezas: piel, pelo (cejas y barba van con el) y ojos/boca fijos.
from catalogo import *
from ficha import ELLOS as ELL
from scipy.ndimage import label
def cabeza(P,F,U,T,nom,ojos,k=14,pelon=False):
    """P ya con el cuello en 0,0 y la base en z=0. ojos: (z0,z1,yancho,xmin) donde estan los ojos"""
    t=np.asarray(Image.fromarray(T).resize((TAM,TAM),1)).astype(float) if T.shape[0]!=TAM else T.astype(float); f=U[F].mean(1); c=t[np.clip((f[:,1]*TAM).astype(int),0,TAM-1),np.clip((f[:,0]*TAM).astype(int),0,TAM-1)]; lab=rgb2lab(c[None]/255.)[0]; p=P[F].mean(1); X,Y,Z=p.T; H=Z.max(); N=normales(P,F)[F].mean(1); N=N if ((P-P.mean(0))*normales(P,F)).sum()>0 else -N
    z0,z1,ya,x0=ojos; zona=(Z>z0)&(Z<z1)&(np.abs(Y)<ya)&(X>x0); me=(Z>z0-.16*H)&(Z<z0)&(np.abs(Y)<ya*.7)&(X>x0)&(np.abs(Y)>ya*.3); fre=(Z>z1+.1*H)&(Z<z1+.24*H)&(np.abs(Y)<ya*.5)&(X>x0) if nom in('pelon','rastas') else me; rp=np.median(lab[fre],0); tope=(Z>z1+.3*H) if not pelon else (Z<z0-.12*H)&(X>x0)&(np.abs(Y)<ya*.5); rh=np.median(lab[tope],0)
    dp=np.linalg.norm((lab-rp)*[.45,1,1],axis=1); dh=np.linalg.norm((lab-rh)*[.6,1,1],axis=1); esp=(dp<dh*.9); esp|=(Z<z0-.2*H)&(X>-.05*H)&(dp<22)&pelon
    if pelon: esp|=(Z>z1+.13*H)
    ojo=zona&~(dp<13); pelo=~esp&~ojo; piel=~pelo&~ojo; col=np.zeros(len(F),int); pal=[]
    for m,w,kk,j in((piel,'piel',5,5.),(pelo,'pelo',5,5.),(ojo,'fijo',6,7.)):
        if m.sum()<30: continue
        c_,_=grupos(lab[m],kk,junta=j); col[m]=cerca(lab[m],c_)[1]+1+len(pal); pal+=[(R_(x)[0].tolist(),w) for x in c_]
    cara=piel&(X>x0)&(Z>z0-.1*H)&(Z<z1+.15*H)&(np.abs(Y)<ya); rp=np.median(lab[cara],0)
    # el cuello baja un poco mas, del color de la piel, para meterse en la ropa
    return col.astype(np.int16),pal,R_(rp)[0].tolist(),R_(rh)[0].tolist()
def baja_cuello(P,F,zc,cu):
    """alarga la base del cuello"""
    P=P.copy(); b=(P[:,2]<zc)&(np.hypot(P[:,0],P[:,1])<11); k=1-P[b,2]/zc; P[b,2]-=cu*k; P[b,0]=P[b,0]*(1-.5*k)+3.4*k; P[b,1]*=1-.35*k; return P
NOM={'rCM':('corto','chinos','rastas','guero','lacio'),'rCW':('afro','ondas','hongo','coleta','trenzas')}
OJ={'rCM':(19.5,29.2,14,6),'rCW':(18.5,29.5,13,5)}
# medidas tomadas de los cuerpos completos: tamano, donde queda la cara y la barbilla respecto al cuello, y grosor del cuello
MED=dict(rCM=dict(k=.435,frente=8.2,barba=(5.5,.3),r=(3.3,3.5),corte=(8.,8.5,11.)),rCW=dict(k=.465,frente=6.9,barba=(6.3,1.2),r=(2.2,2.3),corte=(7.,9.,7.)))
def cuello_nuevo(r,c,x0=-.9,x1=.2,z0=-3.6,z1=4.6,n=24):
    """un cuello liso que sale de adentro de la ropa y entra a la cabeza"""
    a=np.arange(n)/n*2*np.pi; V=[]; 
    for t in np.linspace(0,1,6): V.append(np.c_[x0+(x1-x0)*t+np.cos(a)*r[0],np.sin(a)*r[1],np.full(n,z0+(z1-z0)*t)])
    V=np.vstack(V); F=[]
    for j in range(5):
        for i in range(n): p,q=j*n+i,j*n+(i+1)%n; F+=[(p,q,p+n),(q,q+n,p+n)]
    return V,np.array(F),np.full(len(F),c,np.int16)
def orienta(V,F,ref=None):
    """deja todas las caras con el mismo sentido que el resto de las piezas"""
    N=normales(V,F); return F if ((V-V.mean(0))*N).sum()>0 else F[:,::-1].copy()
def arma_cabeza(V,F,col,pal,r,sk):
    """quita el cuello viejo (ya quitado por quien llama) y pone el nuevo"""
    c=1+min((i for i,(x,w) in enumerate(pal) if w=='piel'),key=lambda i:np.linalg.norm(np.array(pal[i][0])-sk)); v,f,cc=cuello_nuevo(r,c,*((-.9,.2,-3.) if r[0]>3 else (.5,.3,-2.2))); s=((V-V.mean(0))*normales(V,F)).sum()>0; t=((v-v.mean(0))*normales(v,f)).sum()>0; f=f if s==t else f[:,::-1]
    if r[0]<3: V=(V-[0,0,2])@eje((0,1,0),-.09).T+[0,0,2]   # ellas, la cara un poco mas arriba
    V2=np.vstack([V,v]); F2=np.vstack([F,f+len(V)]); W={h:np.zeros(len(V2)) for h in HUESOS}; W['cabeza'][:]=1; return V2,F2.astype(np.int64),np.r_[col,cc].astype(np.int16),W
if __name__=='__main__':
    import time; r=sys.argv[1]; out={}; t0=time.time(); M=MED[r]
    for i,(P,F,U,T) in enumerate(fila(r+'/m.glb')):
        P=P-[0,0,P[:,2].min()]; yc=np.median(P[P[:,0]>P[:,0].max()-2.5][:,1]); P=P-[0,yc,0]; T2=np.asarray(Image.fromarray(T).resize((TAM,TAM),1)) if i==0 else T2; n=NOM[r][i]; col,pal,sk,pe=cabeza(P,F,U,T2,n,OJ[r]); es=np.array([w=='piel' for _,w in pal])[col-1]; f=P[F].mean(1)
        z=(np.abs(f[:,1])<9)&(f[:,2]>19)&(f[:,2]<27)&(f[:,0]>8)&(es|np.array([w=='fijo' for _,w in pal])[col-1]); xf=np.percentile(f[z,0],90); zc,xc,yc2=M['corte']; fuera=es&(f[:,2]<zc)&(f[:,0]<xc)&(np.abs(f[:,1])<yc2); F2,c2=F[~fuera],col[~fuera]; us,G=np.unique(F2,return_inverse=True); G=G.reshape(-1,3)
        k=M['k']; V=(P[us]-[xf,0,M['barba'][0]])*k+[M['frente'],0,M['barba'][1]]; V,G,c2,W=arma_cabeza(V,G,c2,pal,M['r'],sk); out[n,'cabeza']=dict(V=V,F=G,c=c2,W=W,Q=dict(ELL,cuello=np.zeros(3)),pal=pal,piel=sk,pelo=pe); print(n,round(time.time()-t0,1),'cara',xf.round(1),'quitados',fuera.sum(),flush=True)
    pickle.dump(out,open('cat-%s.pkl'%r,'wb'))
