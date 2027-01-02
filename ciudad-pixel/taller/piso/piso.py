"""El piso de cada lugar: donde se puede pisar.

  python3 piso.py [lugar ...]     hace monito/lugares/<lugar>-piso.png y una imagen de revision en rev/

Sale de tres cosas: ia/<lugar>.png (blanco = piso libre, lo saca un modelo de imagen a partir de la pintura),
parches.json (poligonos que se agregan o se quitan a mano) y el camino de la calle a la puerta.
Al final se encoge lo que ocupa una persona parada, asi que un punto blanco quiere decir: aqui caben los dos pies.
El dibujo mide 225 x 400: un punto son 4 del lugar (900 x 1600).
"""
import sys,os,json,subprocess,numpy as np
from collections import deque
from PIL import Image,ImageDraw,ImageFilter
A=os.path.dirname(os.path.abspath(__file__)); M=os.path.join(A,'../../monito/lugares/')
L=json.loads(subprocess.run(['node',os.path.join(A,'vuelca.js')],capture_output=True,text=True,check=True).stdout)
P=json.load(open(os.path.join(A,'parches.json')))
def elipse(rx,ry):
    y,x=np.mgrid[-int(ry)-1:int(ry)+2,-int(rx)-1:int(rx)+2]; return (x/rx)**2+(y/ry)**2<=1
def encoge(m,rx,ry):
    k=elipse(rx,ry); h,w=k.shape; o=np.ones_like(m); p=np.pad(m,((h//2,h//2),(w//2,w//2)))
    for j in range(h):
        for i in range(w):
            if k[j,i]: o&=p[j:j+m.shape[0],i:i+m.shape[1]]
    return o
def llena(m,x,y):
    """lo que se alcanza caminando desde (x,y)"""
    o=np.zeros_like(m); q=deque([(int(y),int(x))])
    if not m[int(y),int(x)]: return o
    o[int(y),int(x)]=True
    while q:
        j,i=q.popleft()
        for a,b in((j+1,i),(j-1,i),(j,i+1),(j,i-1)):
            if 0<=a<m.shape[0] and 0<=b<m.shape[1] and m[a,b] and not o[a,b]: o[a,b]=True; q.append((a,b))
    return o
def hace(n):
    d=L[n]; p=P.get(n,{}); E=d.get('esc',.62)/.62
    m=Image.open(os.path.join(A,'ia',n+'.png')).convert('L').resize((900,1600),Image.BILINEAR).point(lambda v:255 if v>128 else 0)
    q=ImageDraw.Draw(m)
    for g in p.get('mas',[]): q.polygon([tuple(v) for v in g],fill=255)
    for g in p.get('menos',[]): q.polygon([tuple(v) for v in g],fill=0)
    m=np.asarray(m)>0
    # solo el piso de adentro: lo que toca las semillas (por omision, los sitios donde la gente se para)
    sem=p.get('semillas') or [s.get('pie') or s['p'] for s in d['sitios']]; dentro=np.zeros_like(m)
    for x,y in sem:
        if 0<=x<900 and 0<=y<1600 and m[int(y),int(x)] and not dentro[int(y),int(x)]: dentro|=llena(m,x,y)
    m=encoge(dentro,12*E,6*E)
    # el camino de la calle hacia adentro: por los nodos, hasta el primero que ya cae en piso libre
    c=Image.fromarray((m*255).astype('uint8')); q=ImageDraw.Draw(c); ad={}
    for l in d.get('ligas',[]):
        a,b=l.split('-'); ad.setdefault(a,[]).append(b); ad.setdefault(b,[]).append(a)
    for e in d.get('entradas',[]):
        de={e:None}; co=deque([e]); fin=None
        while co and fin is None:
            k=co.popleft(); x,y=d['nodos'][k]
            if not k.startswith(('calle','ban','puerta','pd','pi')) and 0<=x<900 and m[int(y),int(x)]: fin=k; break
            for o in ad.get(k,[]):
                if o not in de: de[o]=k; co.append(o)
        if fin is None: print('  !! %s: la entrada %s no llega a piso libre'%(n,e)); continue
        r=[]; k=fin
        while k is not None: r.append(tuple(d['nodos'][k])); k=de[k]
        for a,b in zip(r,r[1:]):
            for t in np.linspace(0,1,80):
                x,y=a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t; q.ellipse([x-13,y-7,x+13,y+7],fill=255)
    m=np.asarray(c)>0
    for g in p.get('fuera',[]):     # quita a mano, ya encogido
        c=Image.fromarray((m*255).astype('uint8')); ImageDraw.Draw(c).polygon([tuple(v) for v in g],fill=0); m=np.asarray(c)>0
    ch=Image.fromarray((m*255).astype('uint8')).resize((225,400),Image.BOX).point(lambda v:255 if v>=128 else 0).convert('1')
    ch.save(os.path.join(M,n+'-piso.png'),optimize=True)
    # revision: el piso en rosa, cada sitio con su punto (verde si cae en piso libre, rojo si no) y que tan lejos le queda
    g=np.asarray(ch.convert('L').resize((900,1600),Image.NEAREST))>0; e0=d['nodos'][d['entradas'][0]]; al=llena(g,min(899,e0[0]),e0[1])
    f=Image.open(os.path.join(M,n+'-dia.webp')).convert('RGB').resize((900,1600),Image.LANCZOS); a=np.asarray(f).astype(float); a[g]=a[g]*.5+np.array([255,0,255])*.5; a[g&~al]=a[g&~al]*.5+np.array([255,140,0])*.5
    f=Image.fromarray(a.astype('uint8')); q=ImageDraw.Draw(f); ys,xs=np.nonzero(al); mal=[]
    for s in d['sitios']+[dict(id='*%d'%i,p=t['p'],per=1) for i,u in enumerate(d.get('personal',[])) for t in u['puestos']]:
        x,y=s.get('pie') or s['p']; ok=0<=x<900 and al[int(y),int(x)]; dist=0 if ok else float(np.sqrt(((xs-x)**2+((ys-y)*2)**2).min())) if len(xs) else 999
        col=(0,255,0) if ok else (120,160,255) if s.get('per') else (255,40,40); q.ellipse([x-5,y-3,x+5,y+3],fill=col,outline=(0,0,0)); q.text((x+6,y-12),s['id'],fill=(255,255,255),stroke_width=2,stroke_fill=(0,0,0))
        if not ok and not s.get('per') and not s.get('ronda'):
            k=int(np.argmin((xs-x)**2+((ys-y)*2)**2)) if len(xs) else 0; mal.append('%s %s(%d,%d)->(%d,%d) %.0f'%(s['id'],'pie' if s.get('pie') else 'p',x,y,xs[k] if len(xs) else -1,ys[k] if len(xs) else -1,dist))
    os.makedirs(os.path.join(A,'rev'),exist_ok=True); v=d.get('vista') or [0,330,900,1470]; f.crop((0,max(0,v[1]-40),900,min(1600,v[3]+40))).save(os.path.join(A,'rev',n+'.png'))
    print('%-9s piso %5.1f%%  %d KB  %s'%(n,g.mean()*100,os.path.getsize(os.path.join(M,n+'-piso.png'))//1024 if os.path.getsize(os.path.join(M,n+'-piso.png'))>1023 else 0,('fuera de piso: '+'; '.join(mal)) if mal else 'todos los sitios en piso libre'))
for n in sys.argv[1:] or sorted(L):
    if os.path.exists(os.path.join(A,'ia',n+'.png')): hace(n)
