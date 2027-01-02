import json,struct,io,numpy as np
from PIL import Image
CT={5120:np.int8,5121:np.uint8,5122:np.int16,5123:np.uint16,5125:np.uint32,5126:np.float32}; NC={'SCALAR':1,'VEC2':2,'VEC3':3,'VEC4':4,'MAT4':16}
def carga(r):
    b=open(r,'rb').read(); assert b[:4]==b'glTF'; p=12; J=B=None
    while p<len(b):
        n,t=struct.unpack('<II',b[p:p+8]); d=b[p+8:p+8+n]; p+=8+n
        if t==0x4E4F534A: J=json.loads(d)
        elif t==0x004E4942: B=d
    def acc(i):
        a=J['accessors'][i]; v=J['bufferViews'][a['bufferView']]; dt=np.dtype(CT[a['componentType']]); n=NC[a['type']]; o=v.get('byteOffset',0)+a.get('byteOffset',0); s=v.get('byteStride',0) or dt.itemsize*n
        if s==dt.itemsize*n: return np.frombuffer(B,dt,a['count']*n,o).reshape(-1,n)
        return np.stack([np.frombuffer(B,dt,n,o+k*s) for k in range(a['count'])])
    V=[];U=[];F=[];M=[];base=0
    def mat(n):
        if 'matrix' in n: return np.array(n['matrix']).reshape(4,4).T
        m=np.eye(4)
        if 'scale' in n: m=np.diag(list(n['scale'])+[1])
        if 'rotation' in n:
            x,y,z,w=n['rotation']; R=np.eye(4); R[:3,:3]=[[1-2*(y*y+z*z),2*(x*y-z*w),2*(x*z+y*w)],[2*(x*y+z*w),1-2*(x*x+z*z),2*(y*z-x*w)],[2*(x*z-y*w),2*(y*z+x*w),1-2*(x*x+y*y)]]; m=R@m
        if 'translation' in n: T=np.eye(4); T[:3,3]=n['translation']; m=T@m
        return m
    def baja(i,m):
        nonlocal base
        n=J['nodes'][i]; m=m@mat(n)
        if 'mesh' in n:
            for q in J['meshes'][n['mesh']]['primitives']:
                v=acc(q['attributes']['POSITION']).astype(float); v=(m[:3,:3]@v.T).T+m[:3,3]; V.append(v)
                U.append(acc(q['attributes']['TEXCOORD_0']).astype(float) if 'TEXCOORD_0' in q['attributes'] else np.zeros((len(v),2)))
                f=acc(q['indices']).reshape(-1,3).astype(np.int64)+base; F.append(f); M.append(np.full(len(f),q.get('material',0))); base+=len(v)
        for c in n.get('children',[]): baja(c,m)
    for i in J['scenes'][J.get('scene',0)]['nodes']: baja(i,np.eye(4))
    ims=[]
    for m in J.get('materials',[]):
        p=m.get('pbrMetallicRoughness',{}); t=p.get('baseColorTexture')
        if t: im=J['images'][J['textures'][t['index']]['source']]; v=J['bufferViews'][im['bufferView']]; ims.append(np.asarray(Image.open(io.BytesIO(B[v.get('byteOffset',0):v.get('byteOffset',0)+v['byteLength']])).convert('RGB')))
        else: ims.append(None)
    return np.vstack(V),np.vstack(U),np.vstack(F),np.concatenate(M),ims,J
