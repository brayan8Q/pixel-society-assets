import sys, json, io, urllib.request, numpy as np, laspy, time
from concurrent.futures import ThreadPoolExecutor
from pyproj import Transformer
name, out, maxd, res = sys.argv[1], sys.argv[2], int(sys.argv[3]), float(sys.argv[4])
B='https://usgs-lidar-public.s3.amazonaws.com/%s/'%name
def get(u):
    for i in range(4):
        try: return urllib.request.urlopen(B+u,timeout=60).read()
        except Exception as e:
            if i==3: print('fail',u,e); return None
            time.sleep(1.5*(i+1))
ept=json.loads(get('ept.json')); b=ept['bounds']; S=b[3]-b[0]
tm=Transformer.from_crs(4326,3857,always_xy=True); tu=Transformer.from_crs(3857,26911,always_xy=True)
# corredor alrededor del eje del Strip (lon/lat aprox.)
AX=[(-115.1728,36.0745),(-115.1728,36.1150),(-115.1690,36.1262),(-115.1562,36.1440),(-115.1545,36.1500)]
ax=np.array([tm.transform(*p) for p in AX]); half=560/0.807
def dist(px,py):
    d=np.full(np.shape(px),1e9)
    for (x0,y0),(x1,y1) in zip(ax[:-1],ax[1:]):
        vx,vy=x1-x0,y1-y0; t=np.clip(((px-x0)*vx+(py-y0)*vy)/(vx*vx+vy*vy),0,1); d=np.minimum(d,np.hypot(px-x0-vx*t,py-y0-vy*t))
    return d
def hit(k):
    D,x,y,z=map(int,k.split('-')); w=S/2**D; cx,cy=b[0]+(x+.5)*w,b[1]+(y+.5)*w
    return dist(cx,cy) < half+w*.7072
H={}; todo=['0-0-0-0']; seen=set()
ex=ThreadPoolExecutor(24)
while todo:
    rs=list(ex.map(lambda k:get('ept-hierarchy/%s.json'%k),todo)); nxt=[]
    for r in rs:
        if not r: continue
        for k,n in json.loads(r).items():
            if int(k.split('-')[0])>maxd or not hit(k): continue
            if n==-1:
                if k not in seen: seen.add(k); nxt.append(k)
            else: H[k]=n
    todo=nxt
print(name,'nodos',len(H),'puntos',sum(H.values()),flush=True)
x0,y0=tu.transform(*(ax.min(0)-half)); x1,y1=tu.transform(*(ax.max(0)+half))
x0,y0=np.floor(x0),np.floor(y0); W,HH=int((x1-x0)/res)+1,int((y1-y0)/res)+1
top=np.full(W*HH,-1e9,np.float32); low=np.full(W*HH,1e9,np.float32); inten=np.zeros(W*HH,np.float32)
def job(k):
    r=get('ept-data/%s.laz'%k)
    if not r: return None
    l=laspy.read(io.BytesIO(r)); X,Y,Z=np.array(l.x),np.array(l.y),np.array(l.z); c=np.array(l.classification)
    m=(dist(X,Y)<half)&(c!=7)&(c!=18)&(Z<1200)&(Z>560); 
    if not m.any(): return None
    ux,uy=tu.transform(X[m],Y[m]); i=((uy-y0)/res).astype(int)*W+((ux-x0)/res).astype(int); ok=(i>=0)&(i<W*HH); return i[ok],Z[m][ok].astype(np.float32),np.array(l.intensity)[m][ok].astype(np.float32)
n=0;t=time.time()
for r in ex.map(job,list(H)):
    if r is None: continue
    i,z,q=r; np.maximum.at(top,i,z); np.minimum.at(low,i,z); s=z>=top[i]-.3; inten[i[s]]=q[s]; n+=len(i)
top[top<0]=np.nan; low[low>1e8]=np.nan
np.savez_compressed(out,top=top.reshape(HH,W),low=low.reshape(HH,W),inten=inten.reshape(HH,W),x0=x0,y0=y0,res=res)
print(name,'listos',n,'grid',W,HH,'lleno',float(np.isfinite(top).mean()),round(time.time()-t),'s',np.nanpercentile(top,[1,50,99,99.99]))
