# Hojas de sprites: una por pieza y esqueleto. Rojo = color*4+sombra, verde = hondo, azul = 0. Sin perdida.
from retoque import *; from poses import *; from multiprocessing import Pool; import json,os,sys,time
SAL='sal5'; CAT=None
def ini():
    global CAT
    import numba; numba.set_num_threads(1); import io,contextlib
    with contextlib.redirect_stdout(io.StringIO()): CAT=repasa(catalogo())
def hace(a):
    n,p,g=a; J=dict(h=ELLOS,m=ELLAS)[g]; L=lista(J); S=[]; z=CAT[n,p] if p!='cosa' else dict(pal=COSAS[n][2],piel=(0,0,0))
    for k,(o,v) in L.items():
        if p=='cosa' and not (k.startswith('bn') if n in MUEBLES else va(k,n)): continue
        o_={q:w for q,w in o.items() if q!='_mano'}; i,s,h=ficha(z if p!='cosa' else cosa(n,J,o),o_,J,v); m=i>0; y=np.nonzero(m.any(1))[0]; x=np.nonzero(m.any(0))[0]; y0,y1,x0,x1=y[0],y[-1]+1,x[0],x[-1]+1; r=np.where(m,i*4+s,0).astype(np.uint8)[y0:y1,x0:x1]; f=np.where(m,np.clip(np.rint((h+20)*4),1,255),0).astype(np.uint8)[y0:y1,x0:x1]; S.append((k,r,f,int(x0)-OX,int(y0)-OY))
    W=1024; o=sorted(range(len(S)),key=lambda q:-S[q][1].shape[0]); x=y=fila_=0; pos={}
    for q in o:
        h,w=S[q][1].shape
        if x+w>W: x=0; y+=fila_; fila_=0
        pos[q]=(x,y); x+=w; fila_=max(fila_,h)
    im=np.zeros((y+fila_,W,3),np.uint8); R={}
    for q,(k,r,f,ox,oy) in enumerate(S): x,y=pos[q]; h,w=r.shape; im[y:y+h,x:x+w,0]=r; im[y:y+h,x:x+w,1]=f; R[k]=[int(x),int(y),int(w),int(h),ox,oy]
    nom='%s-%s-%s'%(p,n,g); D=dict(p=R,pal=[[[int(round(c)) for c in cc],dict(piel=0,pelo=1,tela=2,fijo=3,otro=4)[m]] for cc,m in z['pal']],piel=[int(round(c)) for c in z['piel']]); json.dump(D,open('%s/%s.json'%(SAL,nom),'w'),separators=(',',':')); Image.fromarray(im).save('%s/%s.webp'%(SAL,nom),lossless=True,quality=90,method=4,exact=True); return nom,dict(p=R,pal=[[[int(round(c)) for c in cc],dict(piel=0,pelo=1,tela=2,fijo=3,otro=4)[m]] for cc,m in z['pal']],piel=[int(round(c)) for c in z['piel']]),os.path.getsize('%s/%s.webp'%(SAL,nom))
if __name__=='__main__':
    os.makedirs(SAL,exist_ok=True); ini(); t=time.time(); T=[(n,p,g) for n,p in CAT for g in(('m' if n in MUJER else 'h') if p=='cabeza' else 'hm')]+[(n,'cosa',g) for n in COSAS if n in LLEVA.values() or n in ANDA or n in MUEBLES or n in TAMBIEN for g in 'hm']; k,de=int(sys.argv[1]),int(sys.argv[2]); T=T[k::de]
    T=[t for t in T if not os.path.exists('%s/%s-%s-%s.webp'%(SAL,t[1],t[0],t[2]))]
    print(len(T),'por hacer',flush=True)
    with Pool(int(os.environ.get('N',4)),ini) as p: R=p.map(hace,T,1)
    json.dump({a:b for a,b,_ in R},open('%s/parte%d.json'%(SAL,k),'w'),separators=(',',':')); print(len(R),'hojas',sum(c for *_,c in R)//1024,'KB',round(time.time()-t,1),'s',[(a,c//1024) for a,_,c in R][:12])
