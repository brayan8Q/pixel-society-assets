import numpy as np, sys
from scipy import ndimage as nd
from PIL import Image
def load(f):
    d=np.load(f); return d['top'],d['low'],float(d['x0']),float(d['y0']),float(d['res'])
def fill(a,maxd=6):
    m=~np.isfinite(a); dd,(i,j)=nd.distance_transform_edt(m,return_indices=True); b=a[i,j]; b[dd>maxd]=np.nan; return b
for n in ('d10','d16a'):
    t,l,x0,y0,r=load(f'geo/{n}.npz'); t=fill(t,5); l=fill(l,5)
    # suelo: mínimo por bloques de 60 m, suavizado
    k=60; H,W=l.shape; g=np.full((H//k+1,W//k+1),np.nan)
    for a in range(g.shape[0]):
        for b in range(g.shape[1]):
            q=l[a*k:a*k+k,b*k:b*k+k]; q=q[np.isfinite(q)]
            if len(q)>200: g[a,b]=np.percentile(q,8)
    g=fill(g,99); g=nd.gaussian_filter(nd.median_filter(g,5),1.2); G=nd.zoom(g,(H/g.shape[0],W/g.shape[1]),order=1)[:H,:W]
    h=t-G; np.savez_compressed(f'geo/{n}_h.npz',h=h.astype(np.float32),g=G.astype(np.float32),x0=x0,y0=y0)
    v=np.clip(np.nan_to_num(h,nan=0),0,150); im=(255*(v/150)**.5).astype(np.uint8)
    gy,gx=np.gradient(np.nan_to_num(h,nan=0)); sh=np.clip(128-gx*18+gy*18,0,255).astype(np.uint8)
    rgb=np.dstack([im,(im*.6+sh*.4).astype(np.uint8),sh])[::-1]; Image.fromarray(rgb).save(f'geo/{n}.png'); print(n,rgb.shape,np.nanmax(h),np.isfinite(h).mean())
