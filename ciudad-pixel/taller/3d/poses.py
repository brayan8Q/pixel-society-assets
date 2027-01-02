# Posturas de los monitos. Las manos van en unidades del cuerpo (adelante, a su izquierda, arriba).
from ficha import *
def quieto(J,f=0,**k): o=paso(J,0,0); o['baja']=.3+.35*(1-np.cos(f*2*np.pi))/2; o.update(k); return o
def manos(J,i,d): k=J['mano'][0]/10.6; return dict(manoi=(i[0],i[1]*k,i[2]),manod=(d[0],d[1]*k,d[2]))
def sentado(J,i=None,d=None,echa=None,**k):
    """sentado: el muslo sale hacia el frente (alargado, para que se lea) y la pierna cae adelante; las manos descansan sobre los muslos"""
    km,sube,ade,ech,punta,abre=1.75,.5,.55,-.1,.35,.7; H,Rd,Tb=[np.array(J[n]) for n in('caderai','rodillai','tobilloi')]; Lm,Lp=H[2]-Rd[2],Rd[2]-Tb[2]; o=quieto(J); baja=Lm-.6; hz=H[2]-baja
    rx=H[0]+km*Lm; rz=hz+sube; px=rx+ade*Lp*1.5; pz=Tb[2] if ade<.9 else rz-Lp*.55
    for s,n in((1,'i'),(-1,'d')): o['rod'+n]=(rx,s*(H[1]+abre),rz); o['pie'+n]=(px-Tb[0],s*(abre+.4),pz-Tb[2]); o['g'+n]=-punta
    o.update(baja=baja,echa=ech if echa is None else echa)
    i=i or (rx-2.6,H[1]+abre+.5,rz+3.1); d=d or (rx-2.6,-(H[1]+abre+.5),rz+3.1)
    m=manos(J,i,d); o.update({n:(v[0],v[1],v[2]+baja) for n,v in m.items()}); o.update(k); return o
def banco(J,i=None,d=None,**k):
    """sentado en banco alto: la cadera sube al asiento, los muslos salen al frente y las piernas cuelgan con los pies en el aro"""
    SB=27.; H,Rd,Tb=[np.array(J[n]) for n in('caderai','rodillai','tobilloi')]; Lm,Lp=H[2]-Rd[2],Rd[2]-Tb[2]; o=quieto(J); hz=SB+1.9; baja=H[2]-hz
    rx=H[0]+1.3*Lm; rz=hz-1.; px=rx-1.5; pz=rz-1.15*Lp
    for s,n in((1,'i'),(-1,'d')): o['rod'+n]=(rx,s*(H[1]+.5),rz); o['pie'+n]=(px-Tb[0],-s*1.1,pz-Tb[2]); o['g'+n]=.22
    o.update(baja=baja,echa=.07)
    i=i or (rx-2.2,H[1]+1.,rz+3.); d=d or (rx-2.2,-(H[1]+1.),rz+3.)
    m=manos(J,i,d); o.update({n:(v[0],v[1],v[2]+baja) for n,v in m.items()}); o.update(k); return o
def corre(J,F):
    o=paso(J,F,1.25); q=np.array; 
    for k,s,c in(('i',1,'d'),('d',-1,'i')): x=o['pie'+c][0]; o['mano'+k]=(4.5+x*.75,s*J['mano'][0]*.8,24.5+x*.35); o['codo'+k]=(-1,s*.5,-.5); p=o['pie'+k]; o['pie'+k]=(p[0],p[1],p[2]*1.9)
    o['baja']=.2+1.2*abs(np.sin(F*2*np.pi)); o['echa']=.13; return o
def baila(J,F,tipo=0):
    a=2*np.pi*F; s=np.sin(a); c=np.cos(a); o=quieto(J,tuerce=.28*s,voltea=-.2*s,baja=.6+1.3*abs(c),echa=.05); 
    o['piei']=(1.2*max(0,s),.6,1.5*max(0,s)); o['pied']=(1.2*max(0,-s),-.6,1.5*max(0,-s)); o['gi']=.3*max(0,s); o['gd']=.3*max(0,-s)
    o.update(manos(J,(6+1.5*s,8.5,31+6*s),(6-1.5*s,-8.5,31-6*s)) if tipo==0 else manos(J,(2+2*s,17,40+2*c),(2-2*s,-17,40+2*c)) if tipo==1 else manos(J,(8+2*s,5,26+2*c),(8-2*s,-5,26+2*c))); return o
def lista(J):
    """nombre: (postura, vista)"""
    FR,AT=.2,-np.pi/2; L={}
    for n in range(12): L['cf%d'%n]=(paso(J,n/12,1,.2),FR); L['ca%d'%n]=(paso(J,n/12),AT)
    L['qf']=(quieto(J),FR); L['qa']=(quieto(J),AT)
    for n in range(4): w=np.sin(n/4*2*np.pi); L['hola%d'%n]=(quieto(J,**{**manos(J,(1.2,10.6,19.5),(3.,-13.5-2.4*w,41.5-.6*abs(w))),'asiente':-.12}),FR)
    for n in range(4): w=np.sin(n/4*2*np.pi); L['habla%d'%n]=(quieto(J,**{**manos(J,(6.5+w,8.,23+1.5*w),(6.5-w,-8.,24.5-1.5*w)),'asiente':-.06+.05*w}),FR); L['hablaa%d'%n]=(quieto(J,**{**manos(J,(6.5+w,8.,23+1.5*w),(6.5-w,-8.,24.5-1.5*w)),'asiente':-.06+.05*w}),AT)
    def dos(nombre,o): L[nombre[0]+'%d'%nombre[1]]=(o,FR); L[nombre[0]+'a%d'%nombre[1]]=(dict(o),AT)
    for n in range(2): dos(('cel',n),quieto(J,**{**manos(J,(1.2,10.6,19.5),(8.2,-3.4,27.2+.25*n)),'asiente':.1})); L['scel%d'%n]=(sentado(J,d=(8.2,-3.4,26.4+.25*n),asiente=.1),FR)
    for n in range(4): w=np.sin(n/4*2*np.pi); L['trab%d'%n]=(quieto(J,**{**manos(J,(8.8+.8*w,5.,22.5+w),(8.8-.8*w,-5.,22.5-w)),'asiente':.06}),FR); L['traba%d'%n]=(quieto(J,**{**manos(J,(8.8+.8*w,5.,22.5+w),(8.8-.8*w,-5.,22.5-w)),'asiente':.06}),AT)
    L['sf']=(sentado(J),FR); L['sa']=(sentado(J),AT)
    L['bebe0']=(sentado(J,d=(8.5,-4.5,23)),FR); L['bebe1']=(sentado(J,d=(8.6,-2.4,31.5),asiente=-.16),FR); L['bebea0']=(sentado(J,d=(8.5,-4.5,23)),AT); L['bebea1']=(sentado(J,d=(8.6,-2.4,31.5),asiente=-.16),AT)
    for n in range(2): L['tecla%d'%n]=(sentado(J,i=(9.4,3.6,22.4+.8*n),d=(9.4,-3.6,23.2-.8*n),asiente=.05),FR); L['teclaa%d'%n]=(sentado(J,i=(9.4,3.6,22.4+.8*n),d=(9.4,-3.6,23.2-.8*n),asiente=.05),AT)
    for n in range(4): w=np.sin(n/4*2*np.pi); L['splat%d'%n]=(sentado(J,i=(8.,6.+w,19.5+1.5*w),d=(8.5,-6.,21.-1.5*w),asiente=-.06+.05*w),FR); L['splata%d'%n]=(sentado(J,i=(8.,6.+w,19.5+1.5*w),d=(8.5,-6.,21.-1.5*w),asiente=-.06+.05*w),AT)
    for n in range(4): w=np.sin(n/4*2*np.pi); L['guit%d'%n]=(quieto(J,**{**manos(J,(8.4,9.5,27.5+.4*w),(8.8,-4.8,21.4+2.2*w)),'asiente':-.02+.08*abs(w),'baja':.5+.7*abs(w),'echa':-.05}),FR)
    for n in range(2):
        alto=(8.4,-5.,24.5) if n==0 else (10.,-1.5,35.)
        for q in('toma','copa'): dos((q,n),quieto(J,**{**manos(J,(1.2,10.6,19.5),alto),'asiente':-.06-.1*n}))
        dos(('come',n),quieto(J,**{**manos(J,(7.6,5.2,24.2),(8.4,-4.,25.5) if n==0 else (10.,-1.5,35.)),'asiente':-.06}))
        for q in('pizza','taco'): L[q+'%d'%n]=(quieto(J,**{**manos(J,(1.2,10.6,19.5),(8.6,-4.4,26.) if n==0 else (10.2,-1.8,33.4)),'asiente':-.04-.06*n}),FR)
        dos(('scopa',n),sentado(J,d=(8.5,-4.5,23) if n==0 else (10.,-1.5,35.),asiente=-.16*n))
    B=27.+1.9   # cadera ya sentado en el banco
    L['bnf']=(banco(J),FR); L['bna']=(banco(J),AT)
    for n in range(2): dos(('bncopa',n),banco(J,d=(8.8,-4.5,B+11.8) if n==0 else (10.,-1.5,B+23.6),asiente=-.16*n)); dos(('bncel',n),banco(J,d=(8.2,-3.4,B+15.2+.25*n),asiente=.1))
    for n in range(4): w=np.sin(n/4*2*np.pi); dos(('bnplat',n),banco(J,i=(8.,6.+w,B+8.3+1.5*w),d=(8.5,-6.,B+9.8-1.5*w),asiente=-.06+.05*w))
    for n in range(12):   # camina con algo en la mano derecha (un vaso, una rebanada): el brazo doblado y quieto
        for k,a_,v in(('lf',(1,.2),FR),('la',(1,0),AT)): o=paso(J,n/12,*a_); o['manod']=manos(J,(1.2,10.6,19.5),(8.4,-5.,24.5))['manod']; o['_mano']='md'; L['%s%d'%(k,n)]=(o,v)
    for n in range(2):   # con la tablet: la detiene la izquierda y la derecha toca la pantalla
        dos(('tab',n),quieto(J,**{**manos(J,(8.2,3.4,24.6),(8.9,-1.6,25.8+.9*n)),'asiente':.12})); L['stab%d'%n]=(sentado(J,i=(8.2,3.4,24.),d=(8.9,-1.6,25.2+.9*n),asiente=.12),FR)
    for n in range(4):   # boxeo: guardia, recto de izquierda, guardia, recto de derecha
        g=[(7.,3.6,30.),(7.,-3.6,30.)]; g[0]=(15.5,1.6,31.) if n==1 else g[0]; g[1]=(15.5,-1.6,31.) if n==3 else g[1]
        dos(('box',n),quieto(J,**{**manos(J,*g),'tuerce':{1:-.3,3:.3}.get(n,0),'baja':.9,'echa':.1,'piei':(2.2,.8,0),'pied':(-2.2,-.8,0),'codoi':(-.2,1,-.6),'codod':(-.2,-1,-.6)}))
    for n in range(8): L['baila%d'%n]=(baila(J,n/8),FR); L['brazos%d'%n]=(baila(J,n/8,1),FR); L['bailaa%d'%n]=(baila(J,n/8,2),AT)
    for n in range(8): L['corre%d'%n]=(corre(J,n/8),FR); L['correa%d'%n]=(corre(J,n/8),AT)
    for n in range(4): w=(1-np.cos(n/4*2*np.pi))/2; L['pesa%d'%n]=(quieto(J,**{**manos(J,(6.+2*w,8.5,20+11*w),(6.+2*w,-8.5,20+11*w)),'baja':.4}),FR)
    for k,(o,v) in L.items():
        if v==FR: o['voltea']=o.get('voltea',0)+(.3 if k not in('bebe1','toma1','come1','copa1','scopa1','pizza1','taco1','bncopa1') else .05); o['asiente']=o.get('asiente',-.06)-.15
    return L
LLEVA={'cel':'celular','scel':'celular','bebe':'taza','toma':'refresco','come':'palomitas','pesa':'pesas','guit':'guitarra','copa':'copa','scopa':'copa','pizza':'rebanada','taco':'taco'}   # que lleva en la mano cada postura
LLEVA.update(bncopa='copa',bncel='celular'); LLEVA.update({k+'a':v for k,v in LLEVA.items() if k in('cel','bebe','toma','come','copa','scopa','bncopa','bncel')})
LLEVA.update(tab='tablet',taba='tablet',stab='tablet'); ANDA=('taza','refresco','copa','rebanada','taco','palomitas'); LLEVA.update(lf=ANDA,la=ANDA)   # lo que se puede llevar caminando
TAMBIEN={'tarro':'copa'}   # cosas que se pueden llevar en lugar de otra, con las mismas posturas

def va(k,n):
    """si la cosa n sale en la postura k"""
    v=LLEVA.get(k.rstrip('0123456789')); return TAMBIEN.get(n,n) in (v if isinstance(v,tuple) else (v,))
