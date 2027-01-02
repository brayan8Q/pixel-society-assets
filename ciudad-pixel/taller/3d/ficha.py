# Dibuja una pieza del catalogo en una postura: color (numero), sombra (0 brillo,1 luz,2 media,3 oscura) y hondo, recortada. Y junta varias piezas en un monito.
from partes2 import *; import cuerpo as C
from rasa import raster
from estilo import LUZ
ESC=4.4; W0,H0,OX,OY=244,364,86,304; SS=2
def quita_motas(idx,fijo=None,tope=7):
    """las manchitas de pocos puntos toman el color que las rodea; los ojos no se tocan"""
    idx=idx.copy(); cerca=np.zeros(idx.shape,bool) if fijo is None else nd.binary_dilation(np.r_[False,fijo][idx],iterations=1)
    for v in range(2):
        for c in np.unique(idx[idx>0]):
            L,n=nd.label(idx==c,np.ones((3,3))); t=np.bincount(L.ravel())
            for k in np.nonzero(t[1:]<=(3 if v==0 else tope))[0]+1:
                y,x=np.nonzero(L==k)
                if cerca[y,x].any(): continue
                y0,y1,x0,x1=max(y.min()-1,0),y.max()+2,max(x.min()-1,0),x.max()+2; s=L[y0:y1,x0:x1]==k; an=nd.binary_dilation(s,np.ones((3,3)))&~s; q=idx[y0:y1,x0:x1][an]; q=q[q>0]
                if len(q): idx[y,x]=np.bincount(q).argmax()
    return idx
def ficha(z,pose,Jb,vista,esc=ESC,W=W0,H=H0,ox=OX,oy=OY,limpiar=True):
    v=(z['v'] if 'v' in z else C.Cuerpo(z['V'],z['F'],None,None,z['c'],None,z['W']).pose(arma(Jb,pose,z['Q']))).copy(); a=vista; e=esc*SS; X=v[:,0]*np.cos(a)-v[:,1]*np.sin(a); Y=v[:,0]*np.sin(a)+v[:,1]*np.cos(a); Z=v[:,2]; sen,cos=C.CAM; D=C.D
    P=np.c_[ox*SS+(X-Y)*D*e,oy*SS+((X+Y)*D*sen-Z*cos)*e,((X+Y)*D*cos+Z*sen)*e]; N=-normales(P,z['F']); P=P*[1,1,1/e]; nada=np.zeros((1,1,3),np.uint8); P[:,2]+=z['fuera'] if 'fuera' in z else 0; col,zb,idb,nor=raster(P,z['F'],np.zeros((len(v),2)),N,nada,H*SS,W*SS,z['c'])
    B=lambda q:q.reshape(H,SS,W,SS,-1).swapaxes(1,2).reshape(H,W,SS*SS,-1); ids=B(idb)[...,0]; cu=ids>0; m=cu.sum(-1)>=2; zz=np.where(cu,B(zb)[...,0],-1e9); i=zz.argmax(-1); hondo=zz.max(-1); idx=np.take_along_axis(ids,i[...,None],2)[...,0]*m
    n=(B(nor)*cu[...,None]).sum(2); n/=np.linalg.norm(n,axis=-1,keepdims=True)+1e-9; n=np.stack([nd.gaussian_filter(n[...,k]*m,1.1) for k in range(3)],-1); n/=np.linalg.norm(n,axis=-1,keepdims=True)+1e-9; s=n@LUZ; som=np.select([s>.972,s>.12,s>-.38],[0,1,2],3)
    if limpiar: idx=quita_motas(idx,np.array([w in('fijo','otro') for _,w in z['pal']]) if 'pal' in z else None)
    return idx.astype(np.uint8),som.astype(np.uint8),np.where(m,hondo,-1e9).astype(np.float32)
LUCES=[1.1,1.,.86,.7]; CONTORNO=np.array([38,16,18])
def monito(piezas,pose,Jb,vista,paletas=None,**k):
    """piezas: lista de piezas del catalogo. regresa RGBA"""
    W,H=k.get('W',W0),k.get('H',H0); z=np.full((H,W),-1e9,np.float32); o=np.zeros((H,W,3)); pz=np.zeros((H,W),int)
    for n,p in enumerate(piezas):
        i,s,h=ficha(p,pose,Jb,vista,**k); g=h>z; pal=np.array([[0,0,0]]+[c for c,_ in (paletas[n] if paletas else p['pal'])]); o[g]=(pal[i]*np.array(LUCES)[s][...,None])[g]; z[g]=h[g]; pz[g]=n+1
    return remata(o,z)
def remata(o,z,grosor=2,salto=2.4):
    m=z>-1e8; zz=np.where(m,z,-1e9); borde=m&(nd.maximum_filter(zz,3)-zz>salto); o=o.copy(); o[borde]*=.42; f=nd.binary_dilation(m,iterations=grosor)&~m; ix=nd.distance_transform_edt(~m,return_distances=False,return_indices=True); r=np.zeros(m.shape+(4,)); r[m,:3]=o[m]; r[f,:3]=o[ix[0][f],ix[1][f]]*.16+CONTORNO*.8; r[...,3]=(m|f)*255; return r.clip(0,255).astype(np.uint8)
def base(k=1.,cad=1.):
    """esqueleto comun: todos miden lo mismo; k angosta los hombros y cad la cadera"""
    j=esq((-.3,0,34.5),(8.6,24.5),(6.,33.5),(-.9,6.6*k,30.8),(-.4,11.*k,26.2),(-.1,14.9*k,20.9),(-.5,4.*cad,16.2),(-.3,4.3*cad,10.6),(-.8,4.6*cad,4.9),10.6*k); return j
ELLOS=base(); ELLAS=esq((-.3,0,35.),(6.9,25.),(5.,33.2),(-.6,5.4,30.9),(-.3,9.1,26.5),(-.1,12.1,22.2),(-.4,3.2,18.),(-.2,3.4,11.3),(-.6,3.6,4.9),8.9)
