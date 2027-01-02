# Guarda las prendas 3D terminadas en un .npz chico y las vuelve a abrir igual (error menor a .001 de las 55 unidades del cuerpo).
import numpy as np, json, sys
def guarda(c,f):
    o={}; J=[]
    for i,((n,p),z) in enumerate(c.items()):
        V,F=z['V'],z['F']; u=np.argsort(F.min(1),kind='stable'); F=F[u]; q=np.round(V*500).astype(np.int32); assert abs(q).max()<32767
        o['V%d'%i]=np.diff(q,axis=0,prepend=0).astype(np.int32).T; d=F.astype(np.int32).copy(); d[:,1:]-=d[:,:1]; d[:,0]=np.diff(d[:,0],prepend=0); o['F%d'%i]=d.T; o['c%d'%i]=z['c'][u].astype(np.int16)
        W=z['W']; J.append(dict(n=n,p=p,huesos=list(W),pal=[[[float(x) for x in a],m] for a,m in z['pal']],piel=[float(x) for x in z['piel']],Q={k:np.asarray(v,float).tolist() for k,v in z['Q'].items()},tup=[k for k,v in z['Q'].items() if isinstance(v,tuple)],otros={k:v for k,v in z.items() if k not in('V','F','c','W','Q','pal','piel')}))
        o['W%d'%i]=np.round(np.stack(list(W.values()))*250).astype(np.uint8)
    o['meta']=np.array(json.dumps(J)); np.savez_compressed(f,**o)
def abre(f):
    z=np.load(f); c={}
    for i,m in enumerate(json.loads(str(z['meta']))):
        V=np.cumsum(z['V%d'%i].T,0)/500.; F=z['F%d'%i].T.astype(np.int64).copy(); F[:,0]=np.cumsum(F[:,0]); F[:,1:]+=F[:,:1]; W=z['W%d'%i]/250.; W=dict(zip(m['huesos'],W/np.maximum(W.sum(0),1e-9)))
        Q=m['Q']; c[m['n'],m['p']]=dict(V=V,F=F,c=z['c%d'%i],W=W,Q={k:tuple(v) if k in m['tup'] else np.array(v) for k,v in Q.items()},pal=[(a,b) for a,b in m['pal']],piel=m['piel'],**m['otros'])
    return c
if __name__=='__main__':
    from gente import catalogo
    c=catalogo(); K=list(c)
    guarda({k:c[k] for k in K if k[1]=='cabeza'},'cabezas.npz'); guarda({k:c[k] for k in K if k[1]!='cabeza'},'ropa.npz'); d={**abre('cabezas.npz'),**abre('ropa.npz')}
    print(len(d),max(abs(d[k]['V']-c[k]['V']).max() for k in K),max(abs(d[k]['W'][h]-c[k]['W'][h]).max() for k in K for h in c[k]['W']),all(len(d[k]['F'])==len(c[k]['F']) for k in K))
    # la prueba de verdad: la misma foto con los dos
    from ficha import ficha; from gente import ELLOS; from poses import lista
    L=lista(ELLOS)
    for k in(('pelon','cabeza'),('varsity','arriba'),('puffer','tenis')):
        for q in('cf3','hola1'): o,v=L[q]; a=ficha(c[k],o,ELLOS,v)[0]; b=ficha(d[k],o,ELLOS,v)[0]; print(k,q,'pixeles distintos %.2f%%'%(100*(a!=b).sum()/(a>0).sum()))
