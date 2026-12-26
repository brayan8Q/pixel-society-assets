import numpy as np, json, pyarrow.parquet as pq, shapely, shapely.ops as so, time
from shapely.geometry import Polygon, LineString, Point, box
from scipy import ndimage as nd
from PIL import Image, ImageDraw
from pyproj import Transformer
T0=time.time(); tu=Transformer.from_crs(4326,26911,always_xy=True)
E0,N0=tu.transform(-115.17280,36.08206)            # letrero de bienvenida
A=np.load('geo/d10_h.npz'); B=np.load('geo/d16a_h.npz'); x0,y0=float(A['x0']),float(A['y0']); h10,h16=A['h'],B['h']; HH,WW=h10.shape
h=np.where(np.isfinite(h16)&np.isfinite(h10)&(np.abs(h16-h10)<3),h16,h10)
# rellena huecos chicos con el vecino
m=~np.isfinite(h); dd,(ii,jj)=nd.distance_transform_edt(m,return_indices=True); h=h[ii,jj]; h[dd>8]=0; h=nd.median_filter(h,3); np.save('geo/h.npy',h.astype(np.float32))
def W(p): return (p[0]-E0, -(p[1]-N0))
def geom(b):
    g=shapely.from_wkb(b); return so.transform(lambda x,y:tu.transform(x,y),g)
# eje de la avenida
seg=pq.read_table('geo/seg.parquet').to_pylist(); L=[]
for r in seg:
    if r['names'] and 'Las Vegas Boulevard' in (r['names'].get('primary') or '') and r['class']=='primary' and (r.get('subclass') in (None,'')): L.append(np.array(geom(r['geometry']).coords))
P=np.vstack([np.vstack([a+(b-a)*t for t in np.linspace(0,1,max(2,int(np.hypot(*(b-a))/2)))]) for l in L for a,b in zip(l[:-1],l[1:])]); P=np.c_[P[:,0]-E0,-(P[:,1]-N0)]
ax=[]; c=np.array([np.median(P[np.abs(P[:,1])<20,0]),160.]); d=np.array([0,-1.]); 
while c[1]>-8000 and len(ax)<700:
    n=np.array([-d[1],d[0]]); q=P-c; u=q@d; v=q@n; s=(np.abs(u)<18)&(np.abs(v)<30)
    if s.sum()>4:
        lo,hi=v[s].min(),v[s].max(); 
        if hi-lo>10: c=c+n*np.clip((lo+hi)/2,-1.5,1.5)
    ax.append(c.copy()); 
    if len(ax)>4: d=(c-ax[-5])/np.hypot(*(c-ax[-5]))
    c=c+d*15
ax=np.array(ax); ax=np.c_[nd.gaussian_filter1d(ax[:,0],3,mode='nearest'),nd.gaussian_filter1d(ax[:,1],3,mode='nearest')]
# s=0 en el letrero
ds=np.r_[0,np.cumsum(np.hypot(*np.diff(ax,axis=0).T))]; s0=np.interp(0,-ax[:,1],ds); S=ds-s0
print('eje',len(ax),'s',S[0],S[-1],'fin',ax[-1],round(time.time()-T0),'s')
json.dump([[round(float(s),1),round(float(x),2),round(float(z),2)] for s,(x,z) in zip(S,ax)],open('geo/eje.json','w'))
line=LineString([(x+E0,N0-z) for x,z in ax]); 
def path(p): # (s, lateral +este)
    q=np.array(W(p)); i=np.argmin(np.hypot(*(ax-q).T)); i=min(max(i,1),len(ax)-2); t=ax[i+1]-ax[i-1]; t/=np.hypot(*t); n=np.array([-t[1],t[0]]); e=q-ax[i]; return float(S[i]+e@t), float(e@n)
# huellas
bl=pq.read_table('geo/bld.parquet').to_pylist(); pt=pq.read_table('geo/part.parquet').to_pylist(); polys=[]
for src,R in (('b',bl),('p',pt)):
    for r in R:
        if r.get('is_underground') or (r.get('level') or 0)<0: continue
        g=geom(r['geometry'])
        for q in (g.geoms if g.geom_type=='MultiPolygon' else [g]):
            if q.area<35 or q.distance(line)>540: continue
            polys.append(dict(g=q.buffer(0),name=(r['names'] or {}).get('primary') if r['names'] else None,oh=r['height'],mh=r.get('min_height') or 0,src=src,id=r['id']))
polys=[p for p in polys if p['g'].geom_type=='Polygon' and p['mh']<4]; polys.sort(key=lambda p:-p['g'].area); print('huellas',len(polys))
lab=Image.new('I',(WW,HH),0); D=ImageDraw.Draw(lab); px=lambda c:[(x-x0,y-y0) for x,y in c]
for i,p in enumerate(polys): D.polygon(px(p['g'].exterior.coords),fill=i+1)
lab=np.array(lab)
# rugosidad para quitar árboles
rng=nd.maximum_filter(h,3)-nd.minimum_filter(h,3); flat=nd.uniform_filter((rng<1.2).astype(np.float32),5)>.42
out=[]
def rings(mask,ox,oy,tol):
    """contorno de una máscara → polígonos simplificados con esquinas a escuadra"""
    from itertools import product
    M=np.pad(mask,1); H,Wd=M.shape; E={}
    ys,xs=np.nonzero(M)
    for y,x in zip(ys,xs):
        if not M[y-1,x]: E.setdefault((x,y),[]).append((x+1,y))
        if not M[y,x+1]: E.setdefault((x+1,y),[]).append((x+1,y+1))
        if not M[y+1,x]: E.setdefault((x+1,y+1),[]).append((x,y+1))
        if not M[y,x-1]: E.setdefault((x,y+1),[]).append((x,y))
    R=[]
    while E:
        a=next(iter(E)); r=[a]; c=a
        while True:
            n=E[c].pop(); 
            if not E[c]: del E[c]
            if n==a: break
            r.append(n); c=n
        if len(r)>=4: R.append(Polygon([(ox+x-1,oy+y-1) for x,y in r]))
    R=[q for q in R if q.exterior.is_ccw]; O=[]
    for q in R:
        q=q.buffer(.9,join_style=2).buffer(-1.8,join_style=2).buffer(.9,join_style=2)
        for g in (q.geoms if q.geom_type=='MultiPolygon' else [q]):
            if g.area<40: continue
            g=Polygon(g.exterior).simplify(tol); 
            if g.is_valid and g.area>40: O.append(square(g))
    return O
def square(g):
    """endereza muros a la dirección dominante"""
    c=np.array(g.exterior.coords)[:-1]; e=np.roll(c,-1,0)-c; l=np.hypot(*e.T); a=np.arctan2(e[:,1],e[:,0]); th=np.angle((l*np.exp(4j*a)).sum())/4
    if abs((l*np.exp(4j*a)).sum())<.45*l.sum(): return g
    cs,sn=np.cos(-th),np.sin(-th); q=np.c_[c[:,0]*cs-c[:,1]*sn,c[:,0]*sn+c[:,1]*cs]; o=c.mean(0)
    for _ in range(3):
        for i in range(len(q)):
            j=(i+1)%len(q); e=q[j]-q[i]; 
            if abs(e[1])<abs(e[0])*.27: m=(q[i,1]+q[j,1])/2; q[i,1]=q[j,1]=m
            elif abs(e[0])<abs(e[1])*.27: m=(q[i,0]+q[j,0])/2; q[i,0]=q[j,0]=m
    r=Polygon(np.c_[q[:,0]*cs+q[:,1]*sn,-q[:,0]*sn+q[:,1]*cs]); r=r.buffer(0); return r if r.geom_type=='Polygon' and r.area>.7*g.area else g
def split(mask,ox,oy,base,depth,name):
    """dentro de una máscara busca volúmenes más altos"""
    if depth>3: return
    hh=h[oy:oy+mask.shape[0],ox:ox+mask.shape[1]]; up=mask&(hh>base+(5 if base<20 else 8)); up=nd.binary_opening(up,iterations=2); L,n=nd.label(up)
    for i,sl in enumerate(nd.find_objects(L)):
        q=L[sl]==i+1; A=q.sum()
        if A<110: continue
        v=hh[sl][q]; lo=np.percentile(v,18); 
        # altura del volumen: moda baja
        hist,ed=np.histogram(v,bins=np.arange(base,v.max()+3,2.)); k=int(np.argmax(hist)); hm=float(np.median(v[(v>=ed[k]-1)&(v<ed[k]+3)])); 
        if (v<hm-4).mean()>.35: hm=float(lo)
        for g in rings(q,ox+sl[1].start+x0,oy+sl[0].start+y0,1.6): out.append((g,base,hm,name,'l'))
        split(q,ox+sl[1].start,oy+sl[0].start,hm,depth+1,name)
used=np.zeros_like(lab,bool); objs=nd.find_objects(lab); bad=0
for i,p in enumerate(polys):
    sl=objs[i] if i<len(objs) else None
    if sl is None: continue
    q=lab[sl]==i+1
    if q.sum()<20: continue
    qi=nd.binary_erosion(q,iterations=1); qi=qi if qi.sum()>15 else q; v=h[sl][qi]; low=(v<2.6).mean()
    if low>.45: bad+=1; continue
    v2=v[v>=2.6]; hist,ed=np.histogram(v2,bins=np.arange(2,v2.max()+3,2.)); k=int(np.argmax(hist)); hb=float(np.median(v2[(v2>=ed[k]-1)&(v2<ed[k]+3)]))
    below=(v<hb-4).mean()
    if below>.4: hb=float(np.percentile(v2,30))
    if low>.25: bad+=1; continue
    used|=False; used[sl]|=q; out.append((p['g'].simplify(.35),0.,hb,p['name'],p['src'])); split(q,sl[1].start,sl[0].start,hb,1,p['name'])
print('huellas válidas',len(out),'no existían',bad,round(time.time()-T0),'s')
# lo que el escáner ve y el plano ya no tiene
yy,xx=np.mgrid[0:HH,0:WW]; rest=(h>3.2)&~nd.binary_dilation(used,iterations=2)&flat; rest=nd.binary_opening(rest,iterations=2); Lb,n=nd.label(rest); k0=len(out)
for i,sl in enumerate(nd.find_objects(Lb)):
    q=Lb[sl]==i+1
    if q.sum()<150: continue
    cx,cy=x0+(sl[1].start+sl[1].stop)/2,y0+(sl[0].start+sl[0].stop)/2
    if Point(cx,cy).distance(line)>530: continue
    v=h[sl][q]; hist,ed=np.histogram(v,bins=np.arange(2,v.max()+3,2.)); k=int(np.argmax(hist)); hb=float(np.median(v[(v>=ed[k]-1)&(v<ed[k]+3)])); 
    if (v<hb-4).mean()>.35: hb=float(np.percentile(v,25))
    for g in rings(q,sl[1].start+x0,sl[0].start+y0,1.6): out.append((g,0.,hb,None,'x'))
    split(q,sl[1].start,sl[0].start,hb,1,None)
print('solo escáner',len(out)-k0,'total',len(out),round(time.time()-T0),'s')
R=[]
for g,b,t,nm,src in out:
    c=[W(p) for p in list(g.exterior.coords)[:-1]]; s,l=path((g.centroid.x,g.centroid.y)); R.append(dict(p=[[round(a,1),round(z,1)] for a,z in c],b=round(b,1),h=round(t,1),n=nm,src=src,s=round(s),l=round(l),a=round(g.area)))
json.dump(R,open('geo/ciudad.json','w')); print(sum(len(r['p']) for r in R),'vértices',round(time.time()-T0),'s')
