# Junta las piezas en una sola imagen y anota donde va cada una. uso: atlas.py escala salida hoja...
import sys, json, numpy as np
from PIL import Image
from scipy import ndimage as nd
S='/tmp/claude-0/s/127968592675/scratchpad/mono/'
E=float(sys.argv[1]); SAL=sys.argv[2]
CAB,TOR,BI,BD,PIE,TI,TD,ACC=range(1,9)
# que tanto del brazo es piel, de abajo para arriba, por personaje
PIELBRAZO={'B':[.25,.25,.25,.25,1,.25,.25,.25,.72,.25],'A':[.27,.2,.2,.25,.72,.27,.2,.25,.72,.2]}
lum=lambda p:(p[...,:3]*np.array([.3,.59,.11])).sum(-1)
def relleno(f,m,hacia,px,dentro=7):
    """extiende la pieza m hacia la zona 'hacia' hasta px pixeles, con el color de adentro"""
    d,ix=nd.distance_transform_edt(~m,return_indices=True)
    base=nd.binary_erosion(m,iterations=dentro)
    if base.sum()>2000:     # cordones, botones y rayas no se embarran
        q=f[...,:3].astype(float)[ix[0],ix[1]][::4,::4]; q=np.stack([nd.median_filter(q[...,k],13) for k in range(3)],-1); q=np.kron(q,np.ones((4,4,1)))[:m.shape[0],:m.shape[1]]
        b2=base&(np.abs(f[...,:3]-q).sum(-1)<60); base=b2 if b2.sum()>800 else base
    base=base if base.sum()>200 else m
    _,ib=nd.distance_transform_edt(~base,return_indices=True)
    z=hacia&~m&(d<=px); o=f.copy(); c=f[...,:3].astype(float)
    if z.any():
        ext=c[ib[0],ib[1]][::4,::4]; med=np.stack([nd.median_filter(ext[...,k],11) for k in range(3)],-1); med=np.kron(med,np.ones((4,4,1)))[:m.shape[0],:m.shape[1]]
        # se queda la textura si se parece a su zona; si no, el color de la zona
        cer=c[ib[0][z],ib[1][z]]; mz=med[z]; raro=np.abs(cer-mz).sum(-1)>70; cer[raro]=mz[raro]
        o[z]=np.concatenate([cer,np.full((z.sum(),1),255.)],1)
    return o,m|z
def orilla(f,m,original,px=4,f0=.38):
    """los bordes que nacieron del corte (no los del dibujo) llevan su linea oscura"""
    d=nd.distance_transform_edt(m); z=m&(d<=px); e=nd.binary_dilation(~m&original,iterations=px+1)
    o=f.copy(); q=z&e; o[q,:3]=o[q,:3]*f0; return o
from skimage.morphology import convex_hull_image
def vertical(m,px):
    """la misma pieza estirada px hacia abajo (px>0) o hacia arriba"""
    o=m.copy(); p=1; n=abs(px); s=1 if px>0 else -1
    while p<=n:
        q=min(p,n-p+1); r=np.zeros_like(o)
        if s>0: r[q:]=o[:-q]
        else: r[:-q]=o[q:]
        o|=r; p+=q
    return o
def costura(f,pie,zap,y0,y1,xi,xd):
    """por donde se separan las piernas: el camino mas oscuro (o vacio) de la cadera al piso"""
    a,b=int(xi-10),int(xd+10); l=lum(f)[y0:y1,a:b].copy(); l[~(pie|zap)[y0:y1,a:b]]=-60; l[zap[y0:y1,a:b]]+=150; l=l+60; n=l.shape[1]
    cx=(np.nonzero(pie[y0+30])[0].mean()-a); ini=np.abs(np.arange(n)-cx); D=np.zeros_like(l); B=np.zeros(l.shape,int); D[0]=l[0]+np.where(ini>22,1e6,ini*4)
    for y in range(1,l.shape[0]):
        op=np.stack([np.r_[1e9,D[y-1][:-1]]+9,D[y-1],np.r_[D[y-1][1:],1e9]+9]); k=op.argmin(0); B[y]=k-1; D[y]=op[k,np.arange(n)]+l[y]
    x=int(D[-1].argmin()); r=np.zeros(l.shape[0],int)
    for y in range(l.shape[0]-1,-1,-1): r[y]=x; x+=B[y][x] if y else 0
    r=nd.uniform_filter1d(r.astype(float),9)+a; o=np.full(f.shape[0],r[-1]); o[y0:y1]=r; o[:y0]=r[0]; return o
def dentro(m,lados):
    """pixeles que tienen cuerpo a los dos lados en su renglon"""
    c=m|lados; i=np.maximum.accumulate(c,1); d=np.maximum.accumulate(c[:,::-1],1)[:,::-1]; return i&d
def base_piel(f,L):
    h,w=L.shape; q=(L==CAB); ys,xs=np.nonzero(q); y0,y1=ys.min(),ys.max(); x0,x1=xs.min(),xs.max()
    z=np.zeros_like(q); z[int(y0+(y1-y0)*.45):int(y0+(y1-y0)*.8),int(x0+(x1-x0)*.35):int(x0+(x1-x0)*.85)]=1
    p=f[q&z][:,:3]; l=lum(p); p=p[l>np.percentile(l,45)]; return np.median(p,0)
piezas={}; info={}; ANCHO={'B2','B5','B6','B8'}
def guarda(nombre,f,m,ancla):
    m=m&(f[...,3]>0)
    if m.sum()<30: return
    ys,xs=np.nonzero(m); y0,y1,x0,x1=ys.min(),ys.max()+1,xs.min(),xs.max()+1
    # al multiplo de 1/E para que todas caigan en la misma rejilla
    k=int(round(1/E)) if E<1 else 1
    ax,ay=ancla; x0-= (x0-ax)%k; y0-=(y0-ay)%k; x1+=-(x1-x0)%k; y1+=-(y1-y0)%k
    c=np.zeros((y1-y0,x1-x0,4)); yy0,xx0=max(0,y0),max(0,x0); yy1,xx1=min(m.shape[0],y1),min(m.shape[1],x1)
    sub=f[yy0:yy1,xx0:xx1].astype(float).copy(); sub[~m[yy0:yy1,xx0:xx1]]=0; c[yy0-y0:yy1-y0,xx0-x0:xx1-x0]=sub
    a=c[...,3:]/255; pre=np.dstack([c[...,:3]*a,c[...,3:]])
    H,W=pre.shape[0]//k,pre.shape[1]//k
    r=pre[:H*k,:W*k].reshape(H,k,W,k,4).mean((1,3)); al=r[...,3:]/255
    rgb=np.where(al>0,r[...,:3]/np.maximum(al,1e-3),0); al=np.clip((al-.22)/.5,0,1)
    im=Image.fromarray(np.dstack([rgb.clip(0,255),al*255]).round().astype('uint8'),'RGBA')
    piezas[nombre]=(im,(x0-ax)//k,(y0-ay)//k)
# los tenis que el pantalon tapaba salen de la hoja donde todos traen short
def completo(vista,j,n,m,f,ox,oy):
    if j in(0,7,9) or (vista=='atras' and j==4): return None
    h,w=m.shape; G=np.asarray(Image.open(S+f'B-{vista}-zap.png')).astype(float); g=np.pad(G,((60,60),(60,60),(0,0)))[oy+60:oy+60+h,ox+60:ox+60+w]; al=g[...,3]>0; yy,xx=np.mgrid[:h,:w]
    ys,xs=np.nonzero(m); cx=(xs.min()+xs.max())/2; rgb=g[...,:3]; cr=rgb/(rgb.sum(-1,keepdims=True)+1)
    piel=(np.abs(cr-np.array([.54,.28,.18])).sum(-1)<.16)&(lum(rgb)>45)&(rgb[...,0]>75) if j!=8 else (rgb[...,0]<178)&(rgb[...,0]>75)&(np.abs(cr-np.array([.55,.28,.17])).sum(-1)<.12)
    piel=nd.binary_opening(nd.binary_closing(piel&al,iterations=3),iterations=5)
    K,k=nd.label(piel); t=nd.sum(piel,K,range(1,k+1)); piel=np.isin(K,1+np.nonzero(t>900)[0]); piel=nd.binary_dilation(piel,iterations=5)&al&((lum(rgb)<95)|piel)
    c=al&~piel&(yy>ys.max()-(150 if j in(0,4,6) else 128))&(yy<=ys.max()+6)&(xx>xs.min()-(4 if j==5 else 14))&(xx<xs.max()+(4 if j==5 else 14))
    c=nd.binary_opening(c,iterations=5); K,k=nd.label(c)
    if not k: return None
    t=nd.sum(c&m,K,range(1,k+1)); c=K==1+int(np.argmax(t)); c=nd.binary_dilation(c,iterations=3)&al&~nd.binary_erosion(piel,iterations=2); c=nd.binary_fill_holes(c)
    print('tenis',vista,j,n,int(m.sum()),int(c.sum())); return g.copy(),c
def uno(q):
    H,j=q; piezas.clear(); info.clear()
    pid=f'{H}{j}'; I=info[pid]={}
    for vista,V in (('frente','f'),('atras','b'),('sentado','s')):
        d=np.load(S+f'pz/{H}-{vista}-{j}.npz'); f=d['f'].astype(float); L=d['L']; ox,oy=d['o']; al=f[...,3]>0
        pad=40; f=np.pad(f,((pad,pad),(pad,pad),(0,0))); L=np.pad(L,pad); al=np.pad(al,pad); h,w=L.shape
        yy,xx=np.mgrid[:h,:w]; fuera=~al
        if vista=='frente': piel=base_piel(f,L); I['piel']=[int(v) for v in piel]
        def mayor(m):
            K,k=nd.label(nd.binary_erosion(m,iterations=2))
            if k<2: return m
            return m&nd.binary_dilation(K==1+int(np.argmax(nd.sum(K>0,K,range(1,k+1)))),iterations=4)
        zi,zd=L==TI,L==TD
        if vista!='sentado': zi,zd=mayor(zi),mayor(zd)
        zap=zi|zd
        ys,xs=np.nonzero(zap)
        if vista!='sentado':
            def centro(m): y,x=np.nonzero(m); return x.mean(),y.max()
            a,b=centro(zi),centro(zd); ancla=(int(round((a[0]+b[0])/2)),int(round((a[1]+b[1])/2)))
        else: 
            yt,xt=np.nonzero(L==TOR); ancla=(int(round(xt.mean())),int(ys.max()-38))
        I[V]=dict()
        if j in(0,1,2,5,8):     # gotitas verdes del fondo que se colaron en el pantalon
            p=f[...,:3]; v_=(L==PIE)&(p[...,1]>p[...,0]+30)&(p[...,1]>p[...,2]+30) if j!=2 else (L==PIE)&(p[...,1]>p[...,0]+55); b_=(L==PIE)&~nd.binary_dilation(v_,iterations=2)
            if v_.any(): ix=nd.distance_transform_edt(~b_,return_distances=False,return_indices=True); z_=nd.binary_dilation(v_,iterations=2)&(L==PIE); f=f.copy(); f[z_]=f[ix[0][z_],ix[1][z_]]
        F0=f; torso=L==TOR; cab=L==CAB; pie=L==PIE; bi=L==BI; bd=L==BD; acc=L==ACC
        # piel de los brazos aparte
        def brazo(m,n,bajo=None):
            if m.sum()<50: return
            f=F0
            if bajo is not None: f,m=relleno(f,m,bajo&convex_hull_image(m),30)
            y,x=np.nonzero(m); y0,y1=y.min(),y.max(); lim=y1-(y1-y0)*PIELBRAZO[H][j]
            G_,_k=nd.label(nd.binary_opening(m,iterations=3)); m=m&nd.binary_dilation(G_==1+int(np.argmax(nd.sum(m,G_,range(1,_k+1)))),iterations=4)
            p=f[...,:3]; cr=p/(p.sum(-1,keepdims=True)+1); cs=piel/piel.sum(); k=m&(yy>=lim)&(np.abs(cr-cs).sum(-1)<.13)&(lum(p)>.28*lum(piel))
            k=nd.binary_closing(k,iterations=3)&m; k=nd.binary_opening(k,iterations=2)
            k=m&nd.binary_dilation(k,iterations=3)&(yy>=lim-6) if k.sum()>80 else k
            if k.sum()>200: k|=m&(yy>np.median(np.nonzero(k)[0])); k=nd.binary_closing(np.pad(k,8),iterations=6)[8:-8,8:-8]&m
            guarda(f'{pid}{V}{n}',f,m&~k,ancla)
            if k.sum()>30:
                g=f.copy(); q=np.clip(lum(f)/lum(piel)*128,0,255); g[...,:3]=q[...,None]; guarda(f'{pid}{V}{n}*',g,k,ancla)
            I[V][n]=[round(float(v-c)*E,1) for v,c in zip(((x[y<y0+30]).mean(),y0+22),ancla)]
        cerca=lambda m,n:nd.binary_dilation(m,iterations=n)
        if vista!='sentado':
            cerq,lejos=(bi,bd) if V=='f' else (bd,bi)
            brazo(bi,'i',torso if V=='b' else None); brazo(bd,'d',torso if V=='f' else None)
            # lo pintado va tal cual; aparte va lo que se asoma cuando el brazo se mueve
            guarda(f'{pid}{V}t',f,torso,ancla); hull=convex_hull_image(torso)
            t,mt=relleno(f,torso,(bi|bd|cab)&hull,30); mt=nd.binary_opening(mt,iterations=5); t=orilla(t,mt,cerq); guarda(f'{pid}{V}e',t,mt&~nd.binary_erosion(torso,iterations=4),ancla)
            # piernas: donde se separan
            ys,xs=np.nonzero(pie); y0,y1=ys.min(),ys.max(); corte=None
            tope_i=np.nonzero(zi)[0].min() if zi.any() else y1; tope_d=np.nonzero(zd)[0].min() if zd.any() else y1
            xi,xd=np.nonzero(zi)[1].mean(),np.nonzero(zd)[1].mean()
            co=costura(f,pie,zap,y0,max(tope_i,tope_d)+6,xi,xd); izq=xx<co[:,None]; yc=int(y0+(y1-y0)*.5); corte=co[yc]
            guarda(f'{pid}{V}w',f,(pie|(zap&False)),ancla); hp=convex_hull_image(pie)
            pieM=pie&~vertical(torso,12); g,mw=relleno(f,pieM,vertical(pieM,-46)&(torso|pie)|((bi|bd)&hp),52); guarda(f'{pid}{V}W',g,mw,ancla)
            lim=y0+(y1-y0)*.2; cad=pie&(yy<=lim)&(np.abs(xx-co[:,None])<30); g,mc=relleno(f,cad,vertical(cad,-34)&torso,40); g[...,:3]*=.82; guarda(f'{pid}{V}c',g,mc,ancla)
            for m,n,z,ot in ((pieM&izq,'pi',zi,pie&~izq),(pieM&~izq,'pd',zd,pie&izq)):
                lejana=(n=='pd')==(V=='f'); g,mm=relleno(f,m,vertical(m,-46)&(torso|(pie&~ot))|((bi if n=='pi' else bd)&hp),52)
                if lejana: g,mm=relleno(g,mm,ot&(yy<y0+(y1-y0)*.34),8)
                if f'{H}{j}' not in ANCHO: g,mm=relleno(g,mm,z&vertical(m,26),30)
                g=np.where((yy<y1-6)[...,None]&(np.abs(xx-co[:,None])<16)[...,None],orilla(g,mm,pie&~m,4,.6),g); guarda(f'{pid}{V}{n}',g,mm,ancla)
            for m,n,z in ((zi,'zi',zap&False),(zd,'zd',zap&False)):
                zc=completo(vista,j,n,m,f,ox-pad,oy-pad) if H=='B' else None; g,mm=zc if zc else (f,m); guarda(f'{pid}{V}{n}',g,mm,ancla); y,x=np.nonzero(m); I[V][n]=[round(float(x.mean()-ancla[0])*E,1),round(float(y.min()-ancla[1])*E,1)]
            I[V]['y']=[round(float(v-ancla[1])*E,1) for v in (y0,y0+(y1-y0)*.5,tope_i,tope_d)]
        else:
            brazo(bi,'i'); brazo(bd,'d')
            t,mt=relleno(f,torso,bi|bd|cab|pie,20); guarda(f'{pid}{V}t',t,mt,ancla)
            g,mm=relleno(f,pie,torso|bi|bd|zap,16); guarda(f'{pid}{V}p',g,mm,ancla); guarda(f'{pid}{V}z',f,zap,ancla)
        guarda(f'{pid}{V}h',f,cab,ancla); guarda(f'{pid}{V}a',f,acc,ancla)
        y,x=np.nonzero(cab); I[V]['h']=[round(float(v-c)*E,1) for v,c in zip(((x.min()+x.max())/2,y.max()),ancla)]
        if vista=='frente':
            F=np.asarray(Image.open(S+f'{H}-feliz.png')).astype(float); U=np.asarray(Image.open(S+f'{H}-saluda.png')).astype(float)
            def otra(G):
                o=np.zeros_like(f); a=np.pad(G,((120,120),(120,120),(0,0)))[oy+120-pad:oy+120-pad+h,ox+120-pad:ox+120-pad+w]; o[:a.shape[0],:a.shape[1]]=a; return o
            g=otra(F); guarda(f'{pid}fH',g,cab&(g[...,3]>0),ancla)
            g=otra(U); dif=(np.abs(g[...,:3]*(g[...,3:]/255)-f[...,:3]*(f[...,3:]/255)).sum(-1)>70)
            y,x=np.nonzero(bi); ysh=y.min(); xb=x.max()
            zona=(xx<ancla[0]+10)&(yy<y.max()+14)&~nd.binary_erosion(cab,iterations=3); q=(nd.binary_closing(dif,iterations=3)&zona); K,k=nd.label(q); t=nd.sum(q,K,range(1,k+1)); q=np.isin(K,1+np.nonzero(t>250)[0])
            todo=(q|nd.binary_dilation(bi,iterations=3)&~cab)&(g[...,3]>0); K,k=nd.label(todo); t=nd.sum(todo,K,range(1,k+1)); todo=K==1+int(np.argmax(t))
            ym=np.nonzero(todo&(xx<x.min()+70))[0].min(); mano=todo&(yy<ym+150)&(xx<np.nonzero(cab)[1].min()+62)
            fijo=todo&~mano; guarda(f'{pid}fU',g,fijo,ancla); mm=todo&(yy<ym+168)&(xx<np.nonzero(cab)[1].min()+62); guarda(f'{pid}fu',g,mm,ancla)
            yy2,xx2=np.nonzero(mano&(yy>ym+125)); I['f']['u']=[round(float(v-c)*E,1) for v,c in zip((xx2.mean(),ym+150),ancla)]
    if pid=='B4':       # el numero no se lee al reves cuando voltea
        for V in 'fb':
            im,dx,dy=piezas[pid+V+'t']; a=np.asarray(im).astype(int); k=(a[...,0]>215)&(a[...,1]>75)&(a[...,1]<150)&(a[...,2]<90)&(a[...,3]>0); K,n=nd.label(nd.binary_dilation(k,iterations=max(1,int(4*E)))); best=None
            for i in range(1,n+1):
                y,x=np.nonzero((K==i)&k); w_,h_=np.ptp(x),np.ptp(y)
                if len(x)>200*E*E and 18*E<w_<110*E and 30*E<h_<110*E and x.min()>im.width*.15 and y.min()>im.height*.25: best=(x.min(),y.min(),x.max(),y.max()) if best is None else (min(best[0],x.min()),min(best[1],y.min()),max(best[2],x.max()),max(best[3],y.max()))
            m_=int(5*E); I[V]['num']=[best[0]+dx-m_,best[1]+dy-m_,best[2]-best[0]+2*m_,best[3]-best[1]+2*m_]; print('num',V,I[V]['num'])
    return dict(piezas),dict(info)
from multiprocessing import Pool
with Pool(4) as po: rs=po.map(uno,[(H,j) for H in sys.argv[3:] for j in range(10)],1)
piezas.clear(); info.clear()
for p,i in rs: piezas.update(p); info.update(i)
# acomodo por renglones
W=1024 if E<.3 else 2048 if E<.8 else 4096; x=y=alto=0; lug={}
for n,(im,dx,dy) in sorted(piezas.items(),key=lambda q:-q[1][0].height):
    if x+im.width+1>W: x=0; y+=alto+1; alto=0
    lug[n]=[x,y,im.width,im.height,dx,dy]; x+=im.width+1; alto=max(alto,im.height)
A=Image.new('RGBA',(W,y+alto)); 
for n,(im,dx,dy) in piezas.items(): A.paste(im,tuple(lug[n][:2]))
A.save(SAL+'.png'); A.save(SAL+'.webp',quality=92,method=6); json.dump(dict(d=E/.5,p=lug,i=info),open(SAL+'.json','w'),separators=(',',':'),default=float); 
import os; print(A.size,len(lug),os.path.getsize(SAL+'.webp')//1024,'KB'); print(json.dumps(info[sys.argv[3]+'0'],default=float))
