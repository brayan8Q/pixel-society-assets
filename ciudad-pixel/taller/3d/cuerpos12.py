# los dos primeros cuerpos (sudadera negra y chamarra amarilla) y las cabezas pelona y de chongo
from cabezas import *; import time
t=time.time(); r=sys.argv[1]; out={}
if r=='rW':
    P,F,U,T,Q,k,h,b=cuerpo('crema'); q=np.load('rW-crema.npy').astype(int); T2=np.asarray(Image.fromarray(T).resize((TAM,TAM),1)); m=(q==1)[F].all(1); us,G=np.unique(F[m],return_inverse=True); G=G.reshape(-1,3); V=P[us]-Q['cuello']; col,pal,sk,pe=cabeza(V,G,U[us],T2,'chongo',(3.2,8.8,6.5,2)); es=np.array([w=='piel' for _,w in pal])[col-1]; f=V[G].mean(1); fuera=es&(f[:,2]<1.9)&(f[:,0]<2.6)&(np.abs(f[:,1])<3); G,col=G[~fuera],col[~fuera]; us2,G=np.unique(G,return_inverse=True); G=G.reshape(-1,3); V=(V[us2]-[0,0,.9])*1.2+[.4,0,1.3]; V,G,col,W=arma_cabeza(V,G,col,pal,MED['rCW']['r'],sk)
    out['chongo','cabeza']=dict(V=V,F=G,c=col,W=W,Q=dict(ELL,cuello=np.zeros(3)),pal=pal,piel=sk,pelo=pe); print('chongo',pal)
else:
    n,g,hem,bo,leng=dict(m1=('negra',0,17.6,8.4,8.6),m2=('puffer',90,16.8,6.2,0))[r]; P,F,U,_=lee(r+'/m.glb',g); T=np.asarray(Image.open(r+'/tex.png')); J=esqueleto(P); q,_,_=separa(P,F,U,_,J,leng=leng); q[q==5]=2; idx,pals=pone_color(P,F,U,T,q,J,hem,bo,n,0)
    for p,nom in((2,'arriba'),(3,'abajo'),(4,'tenis')):
        V,G,col=saca(P,F,U,q,J,p,idx,pals[nom]['pal'],hem,bo,24.); out[n,nom]=dict(V=V,F=G,c=col,W=pesos(V,J,np.full(len(V),p)),Q=J,**pals[nom])
    print(n,round(time.time()-t,1),pals)
    if r=='m1':
        m=(q==1)[F].all(1); us,G=np.unique(F[m],return_inverse=True); G=G.reshape(-1,3); V=P[us]-[0,0,33]; col,pal,sk,pe=cabeza(V,G,U[us],np.asarray(Image.fromarray(T).resize((TAM,TAM),1)),'pelon',(5.5,11.5,8,5),pelon=True); print('pelon',pal,sk,pe)
        b_=V[:,2]<2.5; W={h:np.zeros(len(V)) for h in HUESOS}; W['cabeza'][:]=1; x=(V[:,2]<2.5)&(np.hypot(V[:,0]+.5,V[:,1])<6.2)&(V[:,0]<5); V[x,2]-=2.5; out['pelon','cabeza']=dict(V=V,F=G.astype(np.int64),c=col,W=W,Q=dict(ELL,cuello=np.array([-.3,0,1.5])),pal=pal,piel=sk,pelo=pe)
pickle.dump(out,open('cat-%s.pkl'%('rW2' if r=='rW' else r),'wb'))
