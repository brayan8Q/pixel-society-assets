# Corte fino: el dibujo se parte en manchas de un solo color y cada mancha toma la pieza que dicen los mapas. uso: corta2.py B
import sys, numpy as np
from PIL import Image
from scipy import ndimage as nd
from skimage.segmentation import felzenszwalb
from multiprocessing import Pool
sys.argv=[sys.argv[0]]+sys.argv[1:]; H=sys.argv[1]
src=open('/tmp/claude-0/s/127968592675/scratchpad/mono/corta.py').read().split("if __name__")[0]; exec(src)
MAPAS={'frente':['mapa2','mapa4'],'atras':['atras-mapa'],'sentado':['sentado-mapa']}
def zapatos(lab):
    q=(lab==TI)|(lab==TD); z=q.copy()
    for e in range(26):
        z=nd.binary_erosion(z); L,k=nd.label(z)
        if k<2: continue
        t=nd.sum(z,L,range(1,k+1)); g=sorted(range(k),key=lambda i:-t[i])[:2]
        if t[g[1]]<350: continue
        cm=[nd.center_of_mass(L==i+1)[1] for i in g]
        if abs(cm[0]-cm[1])<30: continue
        a,b=(g if cm[0]<cm[1] else g[::-1]); M=np.zeros_like(L); M[L==a+1]=1; M[L==b+1]=2
        ii=nd.distance_transform_edt(M==0,return_distances=False,return_indices=True); lab[q]=np.where(M[ii[0],ii[1]][q]==1,TI,TD); return lab
    return lab
PIELC=[(165,95,60),(120,66,44),(95,50,35),(190,115,80),(60,38,32),(34,28,30)]
ARR={0:[(35,35,40),(22,22,26),(50,50,56)],1:[(75,120,165),(110,150,190),(55,85,125),(245,245,250),(215,215,228)],2:[(245,180,40),(200,130,25),(140,140,150),(225,225,230),(170,105,20)],3:[(150,90,200),(110,60,160),(180,120,225)],
 5:[(225,95,35),(180,65,20),(240,120,60)],6:[(30,90,50),(18,62,36),(240,228,200),(240,240,246),(205,205,218)],7:[(205,175,125),(165,130,90),(225,195,150),(130,98,66)]}
ABA={0:[(145,140,150),(112,108,120),(170,166,176)],1:[(38,36,44),(95,62,50),(24,22,28)],2:[(88,92,48),(62,66,36),(44,48,28),(110,112,62)],3:[(42,40,48),(26,24,30),(150,88,58),(244,244,246),(115,68,48)],
 5:[(70,110,150),(45,75,110),(140,175,205),(100,140,175)],6:[(200,165,110),(165,130,85),(215,182,130),(130,100,64)],7:[(34,32,38),(22,20,26)],8:[(80,120,155),(50,80,115),(170,200,220),(110,70,55)]}
ZAP={1:[(235,110,160),(250,170,200),(250,240,245),(200,70,120),(150,50,90),(255,200,220)],2:[(238,238,242),(205,205,215),(175,172,186)],5:[(95,180,70),(70,150,50),(240,240,240),(150,210,120),(205,205,215),(35,112,28),(22,80,18),(60,160,40)],6:[(32,30,38),(245,245,246),(200,200,210),(178,176,190),(150,148,160)],7:[(82,50,40),(56,34,28),(105,70,52)],8:[(245,120,30),(205,85,20),(255,250,246),(250,160,80),(220,215,225)]}
def porcolor(vista,j,rgb,sp,lab,Y):
    n=sp.max()+1; t=np.maximum(np.bincount(sp.ravel(),minlength=n),1); col=np.stack([np.bincount(sp.ravel(),rgb[...,k].ravel(),n)/t for k in range(3)],1); cy=np.bincount(sp.ravel(),Y.ravel(),n)/t; luz=col@np.array([.3,.59,.11])
    def parte(A,B,la,lb,y0,y1):
        nonlocal lab
        dis=lambda Q:np.min([np.abs(col-np.array(q)).sum(1) for q in Q],0)
        a,b=dis(A),dis(B); m=np.where(a<b,la,lb); ok=(cy>y0)&(cy<y1)&(np.minimum(a,b)<110); ok&=(luz>46)|(la==PIE and lb==TI and j==6)|(la==TOR and j in(1,3,7)); z=ok[sp]&((lab==la)|(lab==lb)); lab=np.where(z,m[sp],lab)
    s=vista=='sentado'
    if j in ARR and j in ABA: parte(ARR[j],ABA[j],TOR,PIE,.38 if j in(1,2,6) else .5 if not s else .52,(.9 if j==7 else .72) if not s else (.9 if j==7 else .8))
    if j in ABA and j in ZAP:
        z=(lab==TI)|(lab==TD); lab=np.where(z,TI,lab); parte(ABA[j],ZAP[j],PIE,TI,.76,1.01)
    if j==4: az=(col[:,2]>col[:,0]+55)&(col[:,2]>105)&(cy>.78); lab=np.where(az[sp]&(lab==PIE),TI,lab)
    if j in(1,2,3,6): parte(PIELC,ARR[j],CAB,TOR,.3,.46)
    return lab
def uno(a):
    vista,j,f,ms,o=a; al=f[...,3]>0; h,w=al.shape; yy,xx=np.mgrid[:h,:w]
    votos=np.zeros((9,h,w))
    for m in ms:
        L=reparte(vista,j,f,m)
        for v in range(1,9): votos[v]+=nd.uniform_filter((L==v).astype(float),5)
    rgb=f[...,:3].astype(float)*(f[...,3:]/255.)+np.array([90,210,40])*(1-f[...,3:]/255.)
    chico=rgb[::2,::2]; sp=felzenszwalb(chico/255.,scale=45,sigma=.6,min_size=30); sp=np.kron(sp,np.ones((2,2),int))[:h,:w]
    sp=np.where(al,sp+1,0); n=sp.max()+1
    V=np.stack([np.bincount(sp.ravel(),votos[v].ravel(),n) for v in range(9)]); t=np.bincount(sp.ravel(),minlength=n); g=V[1:].argmax(0)+1; seg=V[1:].max(0)/np.maximum(V[1:].sum(0),1e-6)
    lab=np.where(al,g[sp],0)
    # en las manchas dudosas manda el mapa
    duda=(seg<.7)[sp]; lab=np.where(al&duda,votos[1:].argmax(0)+1,lab)
    for v in range(1,9):
        L,k=nd.label(lab==v)
        if k<2: continue
        t=nd.sum(L>0,L,range(1,k+1))
        for i in range(k):
            if t[i]<max(260,.04*t.max()): lab[L==i+1]=0
    ix=nd.distance_transform_edt(lab==0,return_distances=False,return_indices=True); lab=np.where(al,lab[ix[0],ix[1]],0)
    lab=porcolor(vista,j,rgb,sp,lab,yy/h); Y=yy/h
    # dobladillo: la playera de adentro es torso; lo que queda abajo del dobladillo es pantalon
    hem={'frente':{0:(.625,.68),1:(.56,.66),2:(.60,.665),3:(.55,.66),6:(.60,.67)},'atras':{0:(.62,.685),1:(.6,.67),2:(.6,.69),3:(.58,.65),5:(.56,.625),6:(.6,.68),8:(.56,.64),9:(.56,.63),4:(.6,.695)},'sentado':{1:(.52,2),2:(.545,2),6:(.52,2)}}.get(vista,{}).get(j)
    if hem: lab=np.where((lab==PIE)&(Y<hem[0]),TOR,np.where((lab==TOR)&(Y>hem[1]),PIE,lab))
    # la linea oscura de afuera va con lo que encierra
    dd=nd.distance_transform_edt(al); n=sp.max()+1; gr=np.zeros(n); np.maximum.at(gr,sp.ravel(),dd.ravel()); fl=gr<=9; fl[0]=False
    filo=al&(((dd<=6)&((rgb@np.array([.3,.59,.11]))<62))|fl[sp])
    ix=nd.distance_transform_edt(filo|~al,return_distances=False,return_indices=True); lab=np.where(filo,lab[ix[0],ix[1]],lab)
    for v in range(1,9):
        L,k=nd.label(lab==v)
        if k<2: continue
        t=nd.sum(L>0,L,range(1,k+1))
        for i in range(k):
            if t[i]<max(300,(.09 if v in(PIE,TOR,CAB) else .2)*t.max()): lab[L==i+1]=0
    ix=nd.distance_transform_edt(lab==0,return_distances=False,return_indices=True); lab=np.where(al,lab[ix[0],ix[1]],0)
    if vista!='sentado':
        a1,a2=(.735,.69) if vista=='frente' else (.69,.735)
        if j==4: a1,a2=.76,.712
        abajo=TOR if j==7 else PIE
        lab=np.where(((lab==BI)&(Y>a1))|((lab==BD)&(Y>a2)),abajo,lab)
    # sin hilos: las tiras delgadas se van con su vecina
    for v in (TOR,BI,BD,PIE,TI,TD):
        m=lab==v; n_=8 if v in(TI,TD) else 5; lab[m&~nd.binary_dilation(nd.binary_opening(m,iterations=n_),iterations=n_+1)]=0
    ix=nd.distance_transform_edt(lab==0,return_distances=False,return_indices=True); lab=np.where(al,lab[ix[0],ix[1]],0)
    # contorno parejo entre piezas
    c=np.stack([nd.gaussian_filter((lab==v).astype(float),2.2) for v in range(9)]); lab=np.where(al,c[1:].argmax(0)+1,0)
    if vista!='sentado': lab=zapatos(lab)
    return vista,j,f,lab,o
if __name__=='__main__':
    T=np.array([(0,0,0),(255,255,255),(40,80,255),(255,40,40),(255,60,220),(0,220,255),(255,140,0),(90,90,90),(0,160,60)])
    tar=[]
    for vista,mm in MAPAS.items():
        hs=[hoja(vista,m) for m in mm]
        for j in range(10): tar.append((vista,j,hs[0][j][0],[q[j][1] for q in hs],hs[0][j][2]))
    fil={v:[] for v in MAPAS}
    with Pool(4) as po:
        for vista,j,f,L,o in po.map(uno,tar,1):
            np.savez_compressed(S+f'pz/{H}-{vista}-{j}.npz',f=f,L=L,o=o)
            v=(f[...,:3]*.45+T[L]*.55)*(f[...,3:]>0)+215*(f[...,3:]==0); q=np.full((700,400,3),215.); q[:min(700,v.shape[0]),:min(400,v.shape[1])]=v[:700,:400]; fil[vista].append(q)
    Image.fromarray(np.vstack([np.hstack(fil[v]) for v in MAPAS]).astype('uint8')).resize((2000,1050),1).save(S+'piezas.png')
