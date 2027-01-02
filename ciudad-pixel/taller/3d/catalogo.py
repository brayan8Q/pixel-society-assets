# Catalogo: de cada cuerpo saca arriba, abajo y calzado; de cada hilera de cabezas, las cabezas. Cada punto de la textura queda con numero de color y material (piel, pelo, tela, fijo).
from partes2 import *; from limpia import por_texel; import pickle,sys,json
from scipy.spatial import cKDTree
from scipy.cluster.vq import kmeans2
from scipy.sparse.csgraph import connected_components
TAM=2048; L_=lambda c:rgb2lab(np.array(c,float)[None,None]/255.)[0,0]; R_=lambda l:(lab2rgb(np.asarray(l,float).reshape(1,-1,3))[0]*255).clip(0,255); PL=np.array([.75,1,1]); u=lambda v:v/np.linalg.norm(v)
def grupos(lab,k,semilla=3,junta=5.):
    """k colores representativos; los que casi son iguales se juntan"""
    r=np.random.default_rng(semilla); x=lab[r.choice(len(lab),min(len(lab),30000),replace=False)]*PL; c=[x[0]]
    for _ in range(k-1): d=np.min([((x-q)**2).sum(1) for q in c],0); c.append(x[r.choice(len(x),p=d/d.sum())])
    c,g=kmeans2(x,np.array(c),iter=12,minit='matrix'); n=np.bincount(g,minlength=k).astype(float); c=c[n>0]; n=n[n>0]
    while len(c)>1:
        d=np.linalg.norm(c[:,None]-c[None],axis=-1)+np.eye(len(c))*1e9; i,j=np.unravel_index(d.argmin(),d.shape)
        if d[i,j]>junta: break
        c[i]=(c[i]*n[i]+c[j]*n[j])/(n[i]+n[j]); n[i]+=n[j]; c=np.delete(c,j,0); n=np.delete(n,j)
    o=np.argsort(-n); return c[o]/PL,n[o]/n.sum()
def cerca(lab,c): return cKDTree(c*PL).query(lab*PL)
def telas(c,n):
    """cuales colores son la tela principal (los que cambian al teñirla)"""
    a=c[0]; ca=np.hypot(*a[1:]); m=[]
    for q in c:
        cq=np.hypot(*q[1:]); ang=np.degrees(np.arccos(np.clip((a[1:]@q[1:])/(ca*cq+1e-6),-1,1))); m.append('tela' if (ca>14 and cq>7 and ang<28 and abs(q[0]-a[0])<40) or (ca<=14 and cq<=16 and abs(q[0]-a[0])<24) else 'fijo')
    return m
def pone_color(P,F,U,T,q,J,hem,bota,nom,malo=0,piel=None,corta=False,k=11):
    """numero de color por punto de textura, y la paleta de cada parte"""
    t=np.asarray(Image.fromarray(T).resize((TAM,TAM),1)).astype(float); t=np.stack([nd.median_filter(t[...,i],3) for i in range(3)],-1); N=normales(P,F); N=N if ((P-P.mean(0))*N).sum()>0 else -N
    pos,cu=por_texel(P,F,U,P,TAM); nx,_=por_texel(P,F,U,np.c_[N[:,0],q.astype(float),N[:,2]],TAM); parte=np.rint(nx[...,1]).astype(int); ii=np.nonzero(cu.ravel())[0]; p=pos.reshape(-1,3)[ii]; pa=parte.ravel()[ii]; nx=nx[...,0].ravel()[ii]; lab=rgb2lab(t.reshape(-1,3)[ii][None]/255.)[0]
    X,Y,Z=p.T; s=np.sign(Y); M,C=J['munecai'],J['codoi']; a=(np.c_[X,np.abs(Y),Z]-M)@u(M-C); mano=(pa==2)&(np.abs(Y)>J['axila'][0]+1)
    if malo:
        b=(s==malo)&(nx<.35)&(pa>1); g=np.nonzero((s==-malo)&(pa>1))[0][::3]; e=np.array([1,-1,1]); lab[b]=lab[g[cKDTree(p[g]*e).query(p[b])[1]]]
    rp=np.median(lab[mano&(a>np.quantile(a[mano&(a>.8)],.5))],0) if piel is None else L_(piel); idx=np.zeros(TAM*TAM,np.uint8); pals={}; dp=np.linalg.norm((lab-rp)*[.28,1,1],axis=1)
    for nombre,k_ in(('arriba',2),('abajo',3),('tenis',4)):
        m=pa==k_
        if k_==2: zona=(mano&(a>-1.))|((Z>J['hombroi'][2]-3.5)&(X>-1)&(np.abs(Y)<3.6)); fuerza=mano&(a>1.3)
        elif k_==3: zona=Z<bota+2.3; fuerza=np.zeros(len(Z),bool)
        else: zona=Z>bota-1.8; fuerza=np.zeros(len(Z),bool)
        if corta and k_==2: zona=zona|(mano&(a>-8))
        if corta and k_==3: zona=zona|(Z<J['rodillai'][2]+1.5)
        if k_>2 and nom in PIES_TAPADOS: zona=np.zeros(len(Z),bool)
        pi=m&((zona&(dp<17))|fuerza); te=m&~pi; fr=te&(nx>-.1)&((dp>14)|(k_!=3)); c,n=grupos(lab[fr],k); d,g=cerca(lab[te],c); cp,_=(grupos(lab[pi],3,junta=6.) if pi.sum()>200 else (rp[None],0)); te_=telas(c,n); mz=0 if (nom,k_)==('moto',3) else 1. if (nom,k_)==('varsity',3) else .6; c=np.array([np.r_[x[0],x[1:]*(1-mz)+c[0][1:]*mz] if w=='tela' else x for x,w in zip(c,te_)]); pal=[(R_(x)[0].tolist(),w) for x,w in zip(c,te_)]+[(R_(x)[0].tolist(),'piel') for x in cp]
        v=np.zeros(len(Z),int); v[te]=g+1
        if pi.sum(): v[pi]=cerca(lab[pi],cp)[1]+1+len(c)
        idx[ii[m]]=v[m]; pals[nombre]=dict(pal=pal,piel=R_(rp)[0].tolist())
    idx=idx.reshape(TAM,TAM); ix=nd.distance_transform_edt(~cu,return_distances=False,return_indices=True); return idx[ix[0],ix[1]],pals
def saca(P,F,U,q,J,p,idx,pal,hem,bota,sube=None):
    """la pieza p con su borde metido hacia adentro"""
    w=suelda(P,F); f3=q[F]; fl=np.where(f3[:,1]==f3[:,2],f3[:,1],f3[:,0]); e=np.vstack([F[:,[0,1]],F[:,[1,2]],F[:,[2,0]]]); ef=np.tile(np.arange(len(F)),3); k=np.sort(w[e],1); cod=k[:,0].astype(np.int64)*(w.max()+1)+k[:,1]; o=np.argsort(cod,kind='stable'); c=cod[o]; ig=np.nonzero(c[1:]==c[:-1])[0]; a,b=o[ig],o[ig+1]; cor=fl[ef[a]]!=fl[ef[b]]; a,b=a[cor],b[cor]
    FF=F[fl==p]; us,inv=np.unique(FF,return_inverse=True); V=P[us]; G=inv.reshape(-1,3); UV=U[us]; mapa=-np.ones(len(P),int); mapa[us]=np.arange(len(us)); nV,nU,nG,n=[V],[UV],[G],len(V); cu=J['cuello']
    for x,y in((a,b),(b,a)):
        s=fl[ef[x]]==p; x_,otra=x[s],fl[ef[y[s]]]
        for ot in np.unique(otra):
            E_=e[x_[otra==ot]]; A=P[E_]; lado=np.where(A.mean(1)[:,1]>0,1,-1); B=A.copy(); c0=np.array([cu[0],0]); tob=np.stack([J['tobillo'+('i' if l>0 else 'd')][:2] for l in lado])[:,None]
            if p==1: B[...,:2]=c0+(A[...,:2]-c0)*.86; B[...,2]-=4.5
            elif p==2 and ot==3: B[...,:2]=A[...,:2]*.84; B[...,2]+=1.2
            elif p==2: B[...,:2]=c0+(A[...,:2]-c0)*.84; B[...,2]-=2.5
            elif p==3 and ot==2: B[...,:2]=A[...,:2]*.84; B[...,2]=np.maximum(A[...,2]+1.5,sube)
            elif p==3: B[...,:2]=tob+(A[...,:2]-tob)*.72; B[...,2]-=2.6
            else: B[...,:2]=tob+(A[...,:2]-tob)*.74; B[...,2]-=2.
            m=len(E_); nV.append(B.reshape(-1,3)); nU.append(U[E_].reshape(-1,2)); i0,i1=mapa[E_[:,0]],mapa[E_[:,1]]; j0=n+np.arange(m)*2; j1=j0+1; ok=(i0>=0)&(i1>=0); nG+=[np.c_[i1,i0,j0][ok],np.c_[i1,j0,j1][ok]]; n+=2*m
    V=np.vstack(nV); UV=np.vstack(nU); G=np.vstack(nG); nb=len(FF); ce=V[G].mean(1); x=np.clip((UV[G].mean(1)*TAM).astype(int),0,TAM-1); col=idx[x[:,1],x[:,0]].astype(int)
    crt=np.unique(np.concatenate([mapa[e[x_[fl[ef[x_]]==p]]].ravel() for x_ in(a,b)])); crt=crt[crt>=0]; nt=sum(m!='piel' for _,m in pal)
    if len(crt):
        K=cKDTree(V[crt]); dc=K.query(ce,distance_upper_bound=9)[0]; borde=dc<.5; borde[nb:]=True; piel=col>nt
        ref=np.nonzero((dc>.8)&(dc<(9 if p==1 else 3.5))&(np.arange(len(G))<nb)&(piel if p==1 else (~piel if p in(2,3) else col>0)))[0]
        if len(ref): col[borde]=col[ref[cKDTree(ce[ref]).query(ce[borde])[1]]]
    ww=np.unique(np.round(V,2),axis=0,return_inverse=True)[1].ravel(); _,comp=connected_components(sp.coo_matrix((np.ones(len(G)*2),(ww[G[:,[0,1]]].ravel(),ww[G[:,[1,2]]].ravel())),(ww.max()+1,)*2),directed=False); cf=comp[ww[G[:,0]]]; nc=np.bincount(cf); bien=nc[cf]>.01*len(G); G,col=G[bien],col[bien]
    us,G=np.unique(G,return_inverse=True); G=G.reshape(-1,3); return V[us],G.astype(np.int64),col.astype(np.int16)
PIES_TAPADOS=('traje','varsity','moto')
MALO=dict(moto=1,bomber=-1,varsity=1)
if __name__=='__main__':
    import time; t=time.time(); r=sys.argv[1]; out={}
    for n,(r_,i,Q,k,h,b) in CUERPOS.items():
        if r_!=r: continue
        P,F,U,T,Q,k,h,b=cuerpo(n); q=np.load('%s-%s.npy'%(r,n)).astype(int); idx,pals=pone_color(P,F,U,T,q,Q,h,b,n,MALO.get(n,0),corta=n=='playera'); QK=escala(Q,k); sube=Q['caderai'][2]+.45*(Q['cuello'][2]-Q['caderai'][2])
        for p,nom in((2,'arriba'),(3,'abajo'),(4,'tenis')):
            V,G,col=saca(P,F,U,q,Q,p,idx,pals[nom]['pal'],h,b,sube); W=pesos(V,Q,np.full(len(V),p)); out[n,nom]=dict(V=V*k,F=G,c=col,W=W,Q=QK,**pals[nom])
        print(n,round(time.time()-t,1),{a:[(tuple(int(x) for x in c),m) for c,m in z['pal']] for a,z in pals.items()},flush=True)
    pickle.dump(out,open('cat-%s.pkl'%r,'wb'))
