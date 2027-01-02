# necesita numpy, scipy, scikit-image, Pillow y numba
import numpy as np; from PIL import Image
from glb import carga
def lee(r,giro):
    V,U,F,M,ims,J=carga(r); P=np.c_[V[:,2],-V[:,0],V[:,1]]; a=np.radians(giro); P=np.c_[P[:,0]*np.cos(a)-P[:,1]*np.sin(a),P[:,0]*np.sin(a)+P[:,1]*np.cos(a),P[:,2]]; P-=[0,0,P[:,2].min()]; P*=55/P[:,2].max()
    return P,F.copy(),U,ims[0]
def suelda(P,F,paso=None):
    """vertices repetidos por las costuras de la textura: mismo punto, mismo numero"""
    if paso: return np.unique(np.round(P/paso).astype(int),axis=0,return_inverse=True)[1].ravel()
    _,i,inv=np.unique(np.round(P,3),axis=0,return_index=True,return_inverse=True); return inv.ravel()
