# uso: llave.py entrada.png salida.png : quita el verde del fondo
import sys, numpy as np
from PIL import Image
from scipy import ndimage as nd
a=np.asarray(Image.open(sys.argv[1]).convert('RGB')).astype(float)
bg=np.median(a[:40].reshape(-1,3),0); print('fondo',bg)
n=a/(a.sum(2,keepdims=True)+1); nb=bg/bg.sum()
e=a[...,1]-np.maximum(a[...,0],a[...,2]); eb=bg[1]-max(bg[0],bg[2])
verde=(np.abs(n-nb).sum(2)<.22)&(e>28)
lab,k=nd.label(verde); tam=nd.sum(verde,lab,range(1,k+1)); borde=set(np.unique(np.r_[lab[0],lab[-1],lab[:,0],lab[:,-1]]))
cerca=np.abs(a-bg).sum(2)<48
frac=nd.sum(cerca,lab,range(1,k+1))/tam
ok=np.zeros(k+1,bool)
for i in range(1,k+1): ok[i]= i in borde or (tam[i-1]>30 and frac[i-1]>.5)
cy=nd.center_of_mass(verde,lab,range(1,k+1)) if k else []
for i in range(1,k+1):
    y=cy[i-1][0]
    if i not in borde and (740<y<860 or 1490<y<1620): ok[i]=False     # los zapatos verdes no son fondo
fuera=ok[lab]
# el tenis verde: el fondo no se mete por los huequitos de su contorno
if 1:
    y0,y1,x0,x1=1480,1625,120,520; sub=(slice(y0,y1),slice(x0,x1)); osc=a[sub].sum(2)<172
    v2=verde[sub]&~nd.binary_dilation(osc,iterations=3); g,kk=nd.label(v2); bor=set(np.unique(np.r_[g[-1],g[:,0],g[:,-1]]))-{0}
    nf=np.isin(g,list(bor)); nf=nd.binary_dilation(nf,iterations=5)&verde[sub]&~osc; fuera[sub]&=nf|(~verde[sub])
# puntitos sueltos de sombra
g,kk=nd.label(~fuera); tt=nd.sum(~fuera,g,range(1,kk+1)); fuera|=(np.r_[0,tt]<400)[g]
orilla=nd.binary_dilation(fuera,iterations=4)&~fuera
al=np.ones(a.shape[:2]); al[fuera]=0
m=orilla&(e>8); al[m]=np.clip(1-e[m]/eb,0,1)
al[al<.12]=0
o=a.copy(); o[...,1]=np.where(orilla,np.minimum(a[...,1],np.maximum(a[...,0],a[...,2])),a[...,1])
# quita el verde mezclado
den=np.maximum(al,.2)[...,None]; o=np.where(m[...,None],np.clip((a-(1-al[...,None])*bg)/den,0,255),o); o[...,1]=np.where(orilla,np.minimum(o[...,1],np.maximum(o[...,0],o[...,2])+4),o[...,1])
Image.fromarray(np.dstack([o,al*255]).round().astype('uint8'),'RGBA').save(sys.argv[2])
lab,k=nd.label(al>.5); print('piezas',[ (int((lab==i).sum()),[ (s.start,s.stop) for s in nd.find_objects(lab)[i-1]]) for i in range(1,k+1) if (lab==i).sum()>2000])
