# junta cabeza y ropa; la piel de manos y piernas toma el tono de la cara
from ficha import *
def catalogo():
    import os; from empaca import abre; D=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../arte/monitos3d/'); return {**abre(D+'cabezas.npz'),**abre(D+'ropa.npz')}
L_=lambda c:rgb2lab(np.array(c,float)[None,None]/255.)[0,0]; R_=lambda l:(lab2rgb(np.asarray(l,float)[None,None])[0,0]*255).clip(0,255).tolist()
def tono(pal,de,a): d=L_(a)-L_(de); return [(R_(L_(c)+d) if m=='piel' else c,m) for c,m in pal]
def persona(cat,cab,arr,aba,ten):
    c=cat[cab,'cabeza']; L=[c]+[cat[n,p] for n,p in((arr,'arriba'),(aba,'abajo'),(ten,'tenis'))]; pals=[c['pal']]+[tono(z['pal'],z['piel'],c['piel']) for z in L[1:]]; return L,pals
MUJER={'afro','ondas','hongo','coleta','trenzas','chongo'}
