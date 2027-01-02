# Cada cuerpo se vuelve piezas sueltas (cabeza, arriba, abajo, tenis, manos) con el borde del corte metido hacia adentro para que no se vean huecos.
from parte import *; import pickle
from scipy.spatial import cKDTree
from scipy.sparse.csgraph import connected_components
PIEL=np.array([184,104,64.])
PARTES=['','cabeza','arriba','abajo','tenis','manos']
def piezas(P,F,U,T,q,J,tam=2048):
    w=suelda(P,F); t=np.asarray(Image.fromarray(T).resize((tam,tam),1)); f3=q[F]; fl=np.where(f3[:,1]==f3[:,2],f3[:,1],f3[:,0]); out={}
    # aristas del corte: las que comparten caras de dos partes distintas
    e=np.vstack([F[:,[0,1]],F[:,[1,2]],F[:,[2,0]]]); ef=np.tile(np.arange(len(F)),3); k=np.sort(w[e],1); cod=k[:,0].astype(np.int64)*(w.max()+1)+k[:,1]; o=np.argsort(cod,kind='stable'); c=cod[o]; ig=np.nonzero(c[1:]==c[:-1])[0]; a,b=o[ig],o[ig+1]; cor=fl[ef[a]]!=fl[ef[b]]; a,b=a[cor],b[cor]
    pares=[(a,b),(b,a)]; u=lambda v:v/np.linalg.norm(v)
    for p in range(1,6):
        FF=F[fl==p]; us,inv=np.unique(FF,return_inverse=True); V=P[us]; UV=U[us]; G=inv.reshape(-1,3); pv=np.full(len(V),p); nV=[V];nU=[UV];nG=[G];n=len(V); mapa=-np.ones(len(P),int); mapa[us]=np.arange(len(us))
        for x,y in pares:
            s=fl[ef[x]]==p; x_,y_=x[s],y[s]; otra=fl[ef[y_]]
            for ot in np.unique(otra):
                E_=e[x_[otra==ot]]; A=P[E_]; lado=np.where(A.mean(1)[:,1]>0,1,-1); B=A.copy()
                if p==1: c0=np.array([J['cuello'][0],0,0]); B[...,:2]=c0[:2]+(A[...,:2]-c0[:2])*.86; B[...,2]-=4.5
                elif p==5:
                    for s_,k_ in((1,'i'),(-1,'d')): m=lado==s_; d=u(J['muneca'+k_]-J['codo'+k_]); c0=J['muneca'+k_]; r=A[m]-c0; ax=(r@d)[...,None]*d; B[m]=c0+ax+(r-ax)*.55-d*2.6
                elif p==2:
                    if ot==3: B[...,:2]=A[...,:2]*.84; B[...,2]+=1.2
                    elif ot==1: B[...,:2]=A[...,:2]*.84; B[...,2]-=2.5
                    else:
                        for s_,k_ in((1,'i'),(-1,'d')): m=lado==s_; d=u(J['muneca'+k_]-J['codo'+k_]); c0=J['muneca'+k_]; r=A[m]-c0; ax=(r@d)[...,None]*d; B[m]=c0+ax+(r-ax)*.72-d*1.2
                elif p==3:
                    if ot==2: B[...,:2]=A[...,:2]*.8; B[...,2]+=3.2
                    else:
                        for s_,k_ in((1,'i'),(-1,'d')): m=lado==s_; c0=J['tobillo'+k_]; B[m,:,:2]=c0[:2]+(A[m][...,:2]-c0[:2])*.72; B[m,:,2]-=2.6
                else:
                    for s_,k_ in((1,'i'),(-1,'d')): m=lado==s_; c0=J['tobillo'+k_]; B[m,:,:2]=c0[:2]+(A[m][...,:2]-c0[:2])*.72; B[m,:,2]-=2
                m=len(E_); nV.append(B.reshape(-1,3)); nU.append(U[E_].reshape(-1,2)); i0=mapa[E_[:,0]]; i1=mapa[E_[:,1]]; j0=n+np.arange(m)*2; j1=j0+1; ok=(i0>=0)&(i1>=0); nG+= [np.c_[i1,i0,j0][ok],np.c_[i1,j0,j1][ok]]; n+=2*m
        V=np.vstack(nV);UV=np.vstack(nU);G=np.vstack(nG); nb=len(FF)
        # el borde toma el color de adentro de su propia prenda, no el de la vecina
        crt=np.unique(np.concatenate([mapa[e[x[fl[ef[x]]==p]]].ravel() for x,_ in pares])); crt=crt[crt>=0]
        if len(crt):
            K=cKDTree(V[crt]); ds=K.query(V[:len(us)],distance_upper_bound=4)[0]; ad=np.nonzero((ds>.9)&(ds<(8 if p==1 else 3)))[0]; c_=t[np.clip((UV[ad,1]*tam).astype(int),0,tam-1),np.clip((UV[ad,0]*tam).astype(int),0,tam-1)].astype(float); ad=ad[np.linalg.norm(c_-PIEL,axis=1)<40] if p==1 else ad; ce=V[G].mean(1); cerca=K.query(ce,distance_upper_bound=.55)[0]<.55; cerca[nb:]=True; fi=np.nonzero(cerca)[0]
            ref=cKDTree(V[ad]).query(V[G[fi]].mean(1) if False else np.r_[ce[fi[fi<nb]],V[G[fi[fi>=nb]][:,1]]])[1]; nv=V[G[fi]].reshape(-1,3); nu=np.repeat(UV[ad[ref]],3,0); i0=len(V); V=np.vstack([V,nv]); UV=np.vstack([UV,nu]); G=G.copy(); G[fi]=i0+np.arange(len(fi)*3).reshape(-1,3)
        # sin pedacitos sueltos
        ww=np.unique(np.round(V,3),axis=0,return_inverse=True)[1].ravel(); _,comp=connected_components(sp.coo_matrix((np.ones(len(G)*2),(ww[G[:,[0,1]]].ravel(),ww[G[:,[1,2]]].ravel())),(ww.max()+1,)*2),directed=False); cf=comp[ww[G[:,0]]]; nc=np.bincount(cf); G=G[nc[cf]>.012*len(G)]
        us2,G=np.unique(G,return_inverse=True); G=G.reshape(-1,3); V=V[us2]; UV=UV[us2]; pa=np.full(len(V),p); out[PARTES[p]]=dict(V=V,F=G.astype(np.int64),U=UV,W=pesos(V,J,pa),p=p)
    return dict(piezas=out,J=J,tex=t)
def junta(lista,pose,Jb,vista,esc,W,H,ox,oy,ss=2,tex=None):
    """dibuja varias piezas juntas en la misma profundidad"""
    import cuerpo as C; acc=None
    for m,n in lista:
        z=m['piezas'][n]; c=C.Cuerpo(z['V'],z['F'],z['U'],m['tex'],np.full(len(z['F']),z['p'],np.int16),m['J'],z['W']); v=c.pose(arma(Jb,pose,m['J'])); r=C.pinta(c,v,vista,esc*ss,W*ss,H*ss,ox*ss,oy*ss)
        if acc is None: acc=[a.copy() for a in r]
        else:
            g=r[1]>acc[1]
            for a,b in zip(acc,r): a[g]=b[g]
    return acc
