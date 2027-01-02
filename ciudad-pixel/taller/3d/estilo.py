# De 3D a dibujo de pixeles: colores planos, sombra en escalones y contorno oscuro, como la hoja pintada.
import numpy as np
from scipy import ndimage as nd
from PIL import Image
LUZ=np.array([-.42,-.62,.66]); LUZ=LUZ/np.linalg.norm(LUZ)
def plana(tex,n=40,tam=1024,suave=5):
    """textura con pocos colores y sin ruido"""
    im=Image.fromarray(tex).resize((tam,tam),1); a=np.asarray(im).astype(float); a=np.stack([nd.median_filter(a[...,k],suave) for k in range(3)],-1)
    q=Image.fromarray(a.astype('uint8')).quantize(n,method=0,kmeans=3,dither=0).convert('RGB'); return np.asarray(q)
def dibuja(r,ss=2,esc=6.,contorno=(38,16,18),grosor=2):
    col,zb,idb,nor=r; H,W=idb.shape[0]//ss,idb.shape[1]//ss; B=lambda a:a[:H*ss,:W*ss].reshape(H,ss,W,ss,-1).swapaxes(1,2).reshape(H,W,ss*ss,-1)
    cu=(B(idb)[...,0]>0); cob=cu.mean(-1); m=cob>=.5
    w=cu[...,None].astype(float); n=np.maximum(w.sum(2),1); z=(np.where(cu,B(zb)[...,0],-1e9)).max(-1)
    # color del punto mas cercano al centro: no mezcla, para que quede nitido
    i=np.where(cu,B(zb)[...,0],-1e9).argmax(-1); c=np.take_along_axis(B(col),i[...,None,None],2)[:,:,0]; N=(B(nor)*w).sum(2)/n; N/=np.linalg.norm(N,axis=-1,keepdims=True)+1e-9
    N=np.stack([nd.gaussian_filter(N[...,k]*m,1.2) for k in range(3)],-1); N/=np.linalg.norm(N,axis=-1,keepdims=True)+1e-9
    ids=np.take_along_axis(B(idb)[...,0],i[...,None],2)[...,0]*m
    s=N@LUZ; k=np.select([s>.972,s>.12,s>-.38],[1.1,1.0,.86],.7)[...,None]; frio=np.array([1.,.97,1.0])
    c=np.where(k<1,c*k*frio,c*k)
    # lineas de adentro: donde una parte tapa a otra
    zz=np.where(m,z,-1e9); cerca=nd.maximum_filter(zz,3); borde=m&(cerca-zz>2.6*esc*ss/2); c[borde]*=.42
    o=np.zeros((H,W,4)); o[...,:3]=c.clip(0,255); o[...,3]=m*255
    f=nd.binary_dilation(m,structure=nd.generate_binary_structure(2,1),iterations=grosor)&~m; ix=nd.distance_transform_edt(~m,return_distances=False,return_indices=True)
    o[f,:3]=c[ix[0][f],ix[1][f]]*.16+np.array(contorno)*.8; o[f,3]=255; z=np.where(f,z[ix[0],ix[1]]-1,z); return o.clip(0,255).astype('uint8'),z,np.where(f,ids[ix[0],ix[1]],ids)
