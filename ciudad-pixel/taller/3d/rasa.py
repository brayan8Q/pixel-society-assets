import numpy as np, numba as nb
@nb.njit(cache=True,fastmath=True)
def raster(P,F,UV,N,tex,H,W,lab):
    """P: x,y en pixeles y z (mayor = mas cerca). Devuelve color, hondo, cara y normal"""
    col=np.zeros((H,W,3),np.float32); zb=np.full((H,W),-1e9,np.float32); idb=np.zeros((H,W),np.int16); nor=np.zeros((H,W,3),np.float32); th,tw=tex.shape[0],tex.shape[1]
    for t in range(F.shape[0]):
        a,b,c=F[t,0],F[t,1],F[t,2]; x0,y0,x1,y1,x2,y2=P[a,0],P[a,1],P[b,0],P[b,1],P[c,0],P[c,1]
        ar=(x1-x0)*(y2-y0)-(x2-x0)*(y1-y0)
        if abs(ar)<1e-9: continue
        xa=max(0,int(np.floor(min(x0,x1,x2)))); xb=min(W-1,int(np.ceil(max(x0,x1,x2)))); ya=max(0,int(np.floor(min(y0,y1,y2)))); yb=min(H-1,int(np.ceil(max(y0,y1,y2))))
        for y in range(ya,yb+1):
            for x in range(xa,xb+1):
                px,py=x+.5,y+.5; w0=((x1-px)*(y2-py)-(x2-px)*(y1-py))/ar; w1=((x2-px)*(y0-py)-(x0-px)*(y2-py))/ar; w2=1-w0-w1
                if w0<-1e-6 or w1<-1e-6 or w2<-1e-6: continue
                z=w0*P[a,2]+w1*P[b,2]+w2*P[c,2]
                if z<=zb[y,x]: continue
                zb[y,x]=z; idb[y,x]=lab[t]; u=w0*UV[a,0]+w1*UV[b,0]+w2*UV[c,0]; v=w0*UV[a,1]+w1*UV[b,1]+w2*UV[c,1]
                i=min(th-1,max(0,int(v*th))); j=min(tw-1,max(0,int(u*tw)))
                for k in range(3): col[y,x,k]=tex[i,j,k]; nor[y,x,k]=w0*N[a,k]+w1*N[b,k]+w2*N[c,k]
    return col,zb,idb,nor
@nb.njit(cache=True)
def normales(V,F):
    N=np.zeros_like(V)
    for t in range(F.shape[0]):
        a,b,c=F[t,0],F[t,1],F[t,2]; e=V[b]-V[a]; g=V[c]-V[a]; n=np.array([e[1]*g[2]-e[2]*g[1],e[2]*g[0]-e[0]*g[2],e[0]*g[1]-e[1]*g[0]])
        for q in (a,b,c): N[q]+=n
    for i in range(N.shape[0]):
        l=np.sqrt(N[i,0]**2+N[i,1]**2+N[i,2]**2)+1e-12; N[i]/=l
    return N
