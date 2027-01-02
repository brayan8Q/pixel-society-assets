# Cuerpo 3D con el esqueleto de los personajes de la app. Ejes: X adelante, Y a su derecha, Z arriba; mide 55 de alto como ellos.
import numpy as np
from rasa import raster,normales
D=.5**.5
CAM=(np.sin(np.radians(21)),np.cos(np.radians(21)))   # los monitos se dibujan vistos un poco mas de frente que el cuarto (30 grados), como en la hoja pintada
def dobla(a,b,l,p):
    a,b,p=[np.array(q,float) for q in(a,b,p)]; d=b-a; n=d@d+1e-9; r=p-d*(p@d)/n; r/=np.linalg.norm(r)+1e-9; return (a+b)/2+r*np.sqrt(max(0,l*l-n/4))
def gira(u,v):
    """giro mas corto que lleva la direccion u a la v"""
    u=u/np.linalg.norm(u); v=v/np.linalg.norm(v); c=u@v; w=np.cross(u,v); s=w@w
    if s<1e-12: return np.eye(3)
    K=np.array([[0,-w[2],w[1]],[w[2],0,-w[0]],[-w[1],w[0],0]]); return np.eye(3)+K+K@K*(1-c)/s
def eje(k,a):
    k=np.array(k,float); k/=np.linalg.norm(k); K=np.array([[0,-k[2],k[1]],[k[2],0,-k[0]],[-k[1],k[0],0]]); return np.eye(3)+np.sin(a)*K+(1-np.cos(a))*K@K
sua=lambda t:np.clip(t,0,1)**2*(3-2*np.clip(t,0,1))
class Cuerpo:
    """J: articulaciones en reposo {hombro,codo,muneca,cadera,rodilla,tobillo: por lado 0 (Y<0) y 1 (Y>0); cuello, cintura}"""
    def __init__(s,V,F,UV,tex,lab,J,W): s.V,s.F,s.UV,s.tex,s.lab,s.J,s.W=V,F,UV,tex,lab,J,W
    def pose(s,p):
        """p: matriz 4x4 por hueso"""
        o=np.zeros_like(s.V); h=np.c_[s.V,np.ones(len(s.V))]
        for k,M in p.items():
            if k not in s.W: continue
            w=s.W[k]; i=np.nonzero(w>1e-4)[0]; o[i]+=w[i,None]*(h[i]@M[:3].T)
        return o
def mat(R,a,b):
    """gira R alrededor de a y lo lleva a b"""
    M=np.eye(4); M[:3,:3]=R; M[:3,3]=np.array(b)-R@np.array(a); return M
def pinta(c,V,vista,esc,W,H,ox,oy,lim=None):
    """vista: angulo hacia donde mira. regresa color, hondo, parte, normal de camara"""
    a=vista; X=V[:,0]*np.cos(a)-V[:,1]*np.sin(a); Y=V[:,0]*np.sin(a)+V[:,1]*np.cos(a); Z=V[:,2]; sen,cos=CAM
    P=np.c_[ox+(X-Y)*D*esc,oy+((X+Y)*D*sen-Z*cos)*esc,((X+Y)*D*cos+Z*sen)*esc]; N=-normales(P,c.F)
    return raster(P.astype(np.float64),c.F,c.UV,N,c.tex,H,W,c.lab)
