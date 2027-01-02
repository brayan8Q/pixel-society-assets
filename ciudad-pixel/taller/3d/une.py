# junta lo exportado en el catalogo de la pagina y cambia las hojas
import json,os,glob,shutil,sys
SAL,DES='sal5','/home/user/pixel-society-assets/ciudad-pixel/monito/gente/'
C={}
for f in sorted(glob.glob(SAL+'/*.json')):
    n=os.path.basename(f)[:-5]
    if n.startswith('parte'): continue
    d=json.load(open(f)); assert os.path.exists('%s/%s.webp'%(SAL,n)),n
    C[n]=dict(pal=d['pal'],piel=d['piel'],poses=d['p'])
print(len(C),'hojas',sorted(set(len(v['poses']) for v in C.values())))
if len(sys.argv)>1:
    for f in glob.glob(DES+'*.webp'): os.remove(f)
    for n in C: shutil.copy('%s/%s.webp'%(SAL,n),DES+n+'.webp')
    json.dump(C,open(DES+'catalogo.json','w'),separators=(',',':'))
    print(sum(os.path.getsize(f) for f in glob.glob(DES+'*'))//1024,'KB')
