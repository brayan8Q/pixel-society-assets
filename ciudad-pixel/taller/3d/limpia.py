# Quita las luces pintadas: cada material queda con su color parejo y solo conserva el detalle fino (costuras, pliegues, cara).
from parte import *
def por_texel(P,F,U,val,tam):
    """lleva un valor por vertice a la textura"""
    from rasa import raster
    uv=np.c_[U[:,0]*tam,U[:,1]*tam,np.zeros(len(U))]; N=np.zeros_like(P); r=raster(uv,F,U,val.astype(float) if val.shape[1]==3 else N,np.zeros((2,2,3),np.uint8),tam,tam,np.ones(len(F),np.int16)); return r[3],r[2]>0
def borrosa(a,m,s):
    w=nd.gaussian_filter(m.astype(float),s)+1e-6; return np.stack([nd.gaussian_filter(a[...,k]*m,s)/w for k in range(a.shape[-1])],-1)
def limpia(P,F,U,T,q,mats,tam=2048,s=26):
    """mats: {parte: [(nombre, color de referencia en la textura, color final)]}. regresa textura y mapa de material"""
    t=np.asarray(Image.fromarray(T).resize((tam,tam),1)).astype(float); pos,cu=por_texel(P,F,U,P,tam); lp=np.stack([(q==1)+(q==2)*2.,(q==3)+(q==4)*2.,(q==5)*1.],1); z,_=por_texel(P,F,U,lp,tam); z=np.rint(z); parte=np.where(z[...,0]>0,z[...,0],np.where(z[...,1]>0,z[...,1]+2,np.where(z[...,2]>0,5,0))).astype(int)
    ix=nd.distance_transform_edt(~cu,return_distances=False,return_indices=True); t=np.stack([nd.median_filter(t[...,k],3) for k in range(3)],-1); lab=rgb2lab(t/255.); sal=lab.copy(); mat=np.zeros((tam,tam),np.uint8); nombres=['']
    for p,ms in mats.items():
        zona=cu&(parte==p); d=np.stack([np.linalg.norm((lab-rgb2lab(np.array(r,float)[None,None]/255.)[0,0])*[pl,1,1],axis=-1) for _,r,_,pl in ms],-1); g=d.argmin(-1)
        if p==1:   # la cara de enfrente se respeta: ojos y su blanco, cejas y boca
            pl=rgb2lab(np.array(ms[0][1],float)[None,None]/255.)[0,0]; cara=zona&(pos[...,0]>4.5)&(np.abs(pos[...,1])<7.2)&(np.linalg.norm((lab-pl)*[.7,1,1],axis=-1)>17); mat[cara]=99; zona=zona&~cara
        for i,(nom,ref,fin,_) in enumerate(ms):
            if nom not in nombres: nombres.append(nom)
            m=zona&(g==i); 
            if m.sum()<20: continue
            mat[m]=nombres.index(nom)
            if fin is None: continue
            L=lab[...,:1]; lo=borrosa(L,m,s); det=np.clip(L-lo,-16,9); fl=rgb2lab(np.array(fin,float)[None,None]/255.)[0,0]; c=np.zeros((tam,tam,3)); c[...,0]=fl[0]+det[...,0]*(.85 if fl[0]>25 else .6); c[...,1:]=fl[1:]*(1+.004*det); sal[m]=c[m]
    o=(lab2rgb(sal)*255).clip(0,255); o=o[ix[0],ix[1]]; mat=mat[ix[0],ix[1]]; return o.astype('uint8'),mat,nombres,pos,parte
