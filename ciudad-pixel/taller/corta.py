# Reparte cada pixel de una hoja de 10 monitos entre sus piezas. uso: corta.py A
import sys, json, numpy as np
from PIL import Image
from scipy import ndimage as nd
S='/tmp/claude-0/s/127968592675/scratchpad/mono/'; H=sys.argv[1]
COL={'blanco':(245,245,245),'amarillo':(245,215,5),'azul':(5,45,250),'rojo':(250,5,5),'vino':(185,20,10),'rosa':(250,30,220),'morado':(195,10,185),'cian':(5,230,255),'gris':(112,112,112),'naranja':(255,128,0),'negro':(5,5,5),'cafe':(130,55,30),'azul2':(5,80,200),'verdeosc':(5,105,28)}
N=list(COL); P=np.array([COL[n] for n in N],float)
CAB,TOR,BI,BD,PIE,TI,TD,ACC=1,2,3,4,5,6,7,8
def hoja(vista,mapa):
    f=np.asarray(Image.open(S+f'{H}-{vista}.png')); m=np.asarray(Image.open(S+f'crudo/{H}-{mapa}.png').convert('RGB')).astype(float)
    al=f[...,3]>90; lab,k=nd.label(nd.binary_dilation(al,iterations=2)); ob=nd.find_objects(lab); tam=nd.sum(al,lab,range(1,k+1))
    g=[i for i in range(k) if tam[i]>40000]; g.sort(key=lambda i:(ob[i][0].start>880,ob[i][1].start))
    out=[]
    for j,i in enumerate(g):
        y,x=ob[i]; y=slice(y.start-4,y.stop+4); x=slice(x.start-4,x.stop+4)
        out.append((f[y,x].copy()*(nd.binary_dilation(lab[y,x]==i+1)[...,None]),m[y,x],(x.start,y.start)))
    return out
GRIS={'frente':{8:ACC,9:CAB},'atras':{8:ACC,9:CAB,4:CAB},'sentado':{8:ACC,9:CAB}}
def reparte(vista,j,f,m):
    al=f[...,3]>0; h,w=al.shape; d=((m[:,:,None]-P)**2).sum(3); c=d.argmin(2); seguro=d.min(2)<60**2
    lab=np.zeros((h,w),int)
    ys,xs=np.nonzero(f[...,3]>90); 
    cx=w/2
    for q,n in enumerate(N):
        L,k=nd.label((c==q)&seguro&al)
        if not k: continue
        t=nd.sum(L>0,L,range(1,k+1)); cm=nd.center_of_mass(L>0,L,range(1,k+1))
        for i in range(k):
            if t[i]<60: continue
            y,x=cm[i][0]/h,cm[i][1]/w
            if n not in('blanco','amarillo','cafe') and y<.43 and t[i]<3500 and n not in('rojo','vino','rosa','morado'): v=CAB
            elif n in('cian','gris') and vista!='sentado' and (x<.27 or x>.8) and .5<y<.72: v=BI if x<.5 else BD
            elif n in('rosa','rojo','morado') and vista=='frente' and .7<y<.83 and .3<x<.8: v=PIE
            elif n in('rojo','vino','rosa','morado'): v=(TI if x<.5 else TD) if y>.83 else (BI if x<.5 else BD)
            elif n in('amarillo','cafe'):
                if y<.45: v=CAB
                elif vista!='sentado' and (x<.28 or x>.74) and y<.75: v=BI if x<.5 else BD
                elif vista=='sentado': v=BI if y<.72 else PIE
                else: v=TOR if y<.62 else PIE
            elif n in('azul','azul2','verdeosc'): v=TOR
            elif n=='cian': v=PIE if y>.55 else TOR if y>.3 else CAB
            elif n=='blanco': v=CAB if y<.5 else TOR
            elif n=='gris': v=GRIS[vista].get(j,CAB if y<.4 else TOR)
            else: v=(TI if x<.5 else TD) if y>.8 else CAB if y<.45 else ACC
            lab[L==i+1]=v
    # los huecos toman la etiqueta mas cercana
    ix=nd.distance_transform_edt(lab==0,return_distances=False,return_indices=True)
    lab=np.where(al,lab[ix[0],ix[1]],0)
    # limpia manchitas
    for v in range(1,9):
        L,k=nd.label(lab==v)
        if k<2: continue
        t=nd.sum(L>0,L,range(1,k+1))
        for i in range(k):
            if t[i]<260: lab[L==i+1]=0
    ix=nd.distance_transform_edt(lab==0,return_distances=False,return_indices=True)
    lab=np.where(al,lab[ix[0],ix[1]],0)
    if vista!='sentado':      # los dos zapatos, cada uno a su lado
        q=(lab==TI)|(lab==TD); z=q.copy(); ok=False
        for e in range(26):
            z=nd.binary_erosion(z); L,k=nd.label(z)
            if k<2: continue
            t=nd.sum(z,L,range(1,k+1)); g=sorted(range(k),key=lambda i:-t[i])[:2]
            if t[g[1]]<350: continue
            cm=[nd.center_of_mass(L==i+1)[1] for i in g]
            if abs(cm[0]-cm[1])<30: continue
            a,b=(g if cm[0]<cm[1] else g[::-1]); M=np.zeros_like(L); M[L==a+1]=1; M[L==b+1]=2; ok=True; break
        if not ok:
            y,x=np.nonzero(q); c=np.array([[x.min()+40,np.median(y)],[x.max()-40,np.median(y)]],float); p=np.c_[x,y].astype(float)
            for _ in range(20): u=((p[:,None]-c)**2).sum(2).argmin(1); c=np.array([p[u==i].mean(0) for i in (0,1)])
            M=np.zeros_like(lab); M[y,x]=u+1; print('zapatos por cercania',vista,j)
        ii=nd.distance_transform_edt(M==0,return_distances=False,return_indices=True); lab[q]=np.where(M[ii[0],ii[1]][q]==1,TI,TD)
    return lab
if __name__=='__main__':
    T=np.array([(0,0,0),(255,255,255),(40,80,255),(255,40,40),(255,60,220),(0,220,255),(255,140,0),(90,90,90),(0,160,60)])
    fil=[]
    for vista,mapa in (('frente','mapa2'),('atras','atras-mapa'),('sentado','sentado-mapa')):
        r=[]
        for j,(f,m,o) in enumerate(hoja(vista,mapa)):
            L=reparte(vista,j,f,m); np.savez_compressed(S+f'pz/{H}-{vista}-{j}.npz',f=f,L=L,o=o)
            v=(f[...,:3]*.45+T[L]*.55)*(f[...,3:]>0)+215*(f[...,3:]==0); q=np.full((700,400,3),215.); q[:min(700,v.shape[0]),:min(400,v.shape[1])]=v[:700,:400]; r.append(q)
        fil.append(np.hstack(r))
    Image.fromarray(np.vstack(fil).astype('uint8')).resize((2000,1050),1).save(S+'piezas.png')
