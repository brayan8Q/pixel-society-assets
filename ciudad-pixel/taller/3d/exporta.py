# Hojas de sprites: una por pieza y esqueleto. Rojo = color*4+sombra, verde = hondo, azul = 0. Sin perdida.
from gente import *; from poses import *; from multiprocessing import Pool; import json,os,sys,time
SAL='sal'; CAT=None
def ini():
    global CAT
    import numba; numba.set_num_threads(1); CAT=catalogo()
def hace(a):
    n,p,g=a; z=CAT[n,p]; J=dict(h=ELLOS,m=ELLAS)[g]; L=lista(J); S=[]; vis={}
    for k,(o,v) in L.items():
        i,s,h=ficha(z,o,J,v); m=i>0; y=np.nonzero(m.any(1))[0]; x=np.nonzero(m.any(0))[0]; y0,y1,x0,x1=y[0],y[-1]+1,x[0],x[-1]+1; r=np.where(m,i*4+s,0).astype(np.uint8)[y0:y1,x0:x1]; f=np.where(m,np.clip(np.rint((h+20)*4),1,255),0).astype(np.uint8)[y0:y1,x0:x1]; S.append((k,r,f,int(x0)-OX,int(y0)-OY))
    W=1024; o=sorted(range(len(S)),key=lambda q:-S[q][1].shape[0]); x=y=fila_=0; pos={}
    for q in o:
        h,w=S[q][1].shape
        if x+w>W: x=0; y+=fila_; fila_=0
        pos[q]=(x,y); x+=w; fila_=max(fila_,h)
    im=np.zeros((y+fila_,W,3),np.uint8); R={}
    for q,(k,r,f,ox,oy) in enumerate(S): x,y=pos[q]; h,w=r.shape; im[y:y+h,x:x+w,0]=r; im[y:y+h,x:x+w,1]=f; R[k]=[int(x),int(y),int(w),int(h),ox,oy]
    nom='%s-%s-%s'%(p,n,g); Image.fromarray(im).save('%s/%s.webp'%(SAL,nom),lossless=True,quality=90,method=4,exact=True); return nom,dict(p=R,pal=[[[int(round(c)) for c in cc],dict(piel=0,pelo=1,tela=2,fijo=3)[m]] for cc,m in z['pal']],piel=[int(round(c)) for c in z['piel']]),os.path.getsize('%s/%s.webp'%(SAL,nom))
if __name__=='__main__':
    os.makedirs(SAL,exist_ok=True); ini(); t=time.time(); T=[(n,p,g) for n,p in CAT for g in(('m' if n in MUJER else 'h') if p=='cabeza' else 'hm')]; k,de=int(sys.argv[1]),int(sys.argv[2]); T=T[k::de]
    with Pool(4,ini) as p: R=p.map(hace,T,1)
    json.dump({a:b for a,b,_ in R},open('%s/parte%d.json'%(SAL,k),'w'),separators=(',',':')); print(len(R),'hojas',sum(c for *_,c in R)//1024,'KB',round(time.time()-t,1),'s',[(a,c//1024) for a,_,c in R][:12])
