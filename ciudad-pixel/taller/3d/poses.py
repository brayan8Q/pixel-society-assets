# Posturas de los monitos. Las manos van en unidades del cuerpo (adelante, a su izquierda, arriba).
from ficha import *
def quieto(J,f=0,**k): o=paso(J,0,0); o['baja']=.3+.35*(1-np.cos(f*2*np.pi))/2; o.update(k); return o
def manos(J,i,d): k=J['mano'][0]/10.6; return dict(manoi=(i[0],i[1]*k,i[2]),manod=(d[0],d[1]*k,d[2]))
def sentado(J,i=(7.5,5.,16.2),d=(7.5,-5.,16.2),echa=-.04,**k):
    L=(J['caderai'][2]-J['tobilloi'][2])/2; o=quieto(J); o.update(piei=(L+.9,.5,0),pied=(L+.9,-.5,0),baja=J['caderai'][2]-J['rodillai'][2]-.6,echa=echa); m=manos(J,i,d); b=o['baja']; o.update({n:(v[0],v[1],v[2]+b) for n,v in m.items()}); o.update(k); return o
def corre(J,F):
    o=paso(J,F,1.25); q=np.array; 
    for k,s,c in(('i',1,'d'),('d',-1,'i')): x=o['pie'+c][0]; o['mano'+k]=(4.5+x*.75,s*J['mano'][0]*.8,24.5+x*.35); o['codo'+k]=(-1,s*.5,-.5); p=o['pie'+k]; o['pie'+k]=(p[0],p[1],p[2]*1.9)
    o['baja']=.2+1.2*abs(np.sin(F*2*np.pi)); o['echa']=.13; return o
def baila(J,F,tipo=0):
    a=2*np.pi*F; s=np.sin(a); c=np.cos(a); o=quieto(J,tuerce=.28*s,voltea=-.2*s,baja=.6+1.3*abs(c),echa=.05); 
    o['piei']=(1.2*max(0,s),.6,1.5*max(0,s)); o['pied']=(1.2*max(0,-s),-.6,1.5*max(0,-s)); o['gi']=.3*max(0,s); o['gd']=.3*max(0,-s)
    o.update(manos(J,(6+1.5*s,8.5,31+6*s),(6-1.5*s,-8.5,31-6*s)) if tipo==0 else manos(J,(3+2*s,9,42+2*c),(3-2*s,-9,42+2*c)) if tipo==1 else manos(J,(8+2*s,5,26+2*c),(8-2*s,-5,26+2*c))); return o
def lista(J):
    """nombre: (postura, vista)"""
    FR,AT=.2,-np.pi/2; L={}
    for n in range(12): L['cf%d'%n]=(paso(J,n/12,1,.2),FR); L['ca%d'%n]=(paso(J,n/12),AT)
    L['qf']=(quieto(J),FR); L['qa']=(quieto(J),AT)
    for n in range(4): w=np.sin(n/4*2*np.pi); L['hola%d'%n]=(quieto(J,**{**manos(J,(1.2,10.6,19.5),(3.,-13.5-2.4*w,41.5-.6*abs(w))),'asiente':-.12}),FR)
    for n in range(4): w=np.sin(n/4*2*np.pi); L['habla%d'%n]=(quieto(J,**{**manos(J,(6.5+w,8.,23+1.5*w),(6.5-w,-8.,24.5-1.5*w)),'asiente':-.06+.05*w}),FR); L['hablaa%d'%n]=(quieto(J,**{**manos(J,(6.5+w,8.,23+1.5*w),(6.5-w,-8.,24.5-1.5*w)),'asiente':-.06+.05*w}),AT)
    for n in range(2): L['cel%d'%n]=(quieto(J,**{**manos(J,(8.4,2.6,26.+.3*n),(8.6,-2.2,27.)),'asiente':.1}),FR)
    for n in range(4): w=np.sin(n/4*2*np.pi); L['trab%d'%n]=(quieto(J,**{**manos(J,(8.8+.8*w,5.,22.5+w),(8.8-.8*w,-5.,22.5-w)),'asiente':.06}),FR); L['traba%d'%n]=(quieto(J,**{**manos(J,(8.8+.8*w,5.,22.5+w),(8.8-.8*w,-5.,22.5-w)),'asiente':.06}),AT)
    L['sf']=(sentado(J),FR); L['sa']=(sentado(J),AT)
    L['bebe0']=(sentado(J,d=(8.5,-4.5,23)),FR); L['bebe1']=(sentado(J,d=(8.6,-2.4,31.5),asiente=-.16),FR); L['bebea0']=(sentado(J,d=(8.5,-4.5,23)),AT); L['bebea1']=(sentado(J,d=(8.6,-2.4,31.5),asiente=-.16),AT)
    for n in range(2): L['tecla%d'%n]=(sentado(J,i=(9.4,3.6,22.4+.8*n),d=(9.4,-3.6,23.2-.8*n),asiente=.05),FR); L['teclaa%d'%n]=(sentado(J,i=(9.4,3.6,22.4+.8*n),d=(9.4,-3.6,23.2-.8*n),asiente=.05),AT)
    for n in range(8): L['baila%d'%n]=(baila(J,n/8),FR); L['brazos%d'%n]=(baila(J,n/8,1),FR); L['bailaa%d'%n]=(baila(J,n/8,2),AT)
    for n in range(8): L['corre%d'%n]=(corre(J,n/8),FR); L['correa%d'%n]=(corre(J,n/8),AT)
    for n in range(4): w=(1-np.cos(n/4*2*np.pi))/2; L['pesa%d'%n]=(quieto(J,**{**manos(J,(6.+2*w,8.5,20+11*w),(6.+2*w,-8.5,20+11*w)),'baja':.4}),FR)
    return L
