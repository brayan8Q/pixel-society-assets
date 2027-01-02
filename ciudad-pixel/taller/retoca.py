# Retoques a mano del catalogo: tonos de piel de referencia y colores que quedaron en el material equivocado (0 piel, 1 pelo, 2 tela, 3 ojos, 4 no cambia).
import json,sys
p=sys.argv[1]; d=json.load(open(p))
REF={'ondas-m':[219,158,133],'coleta-m':[220,158,131],'guero-h':[218,154,126]}
CAMBIA={'ondas-m':[([174,75,40],1),([125,37,13],1)],'coleta-m':[([195,140,99],1),([58,48,48],4)],'pelon-h':[([89,45,27],1)]}
for k,v in d.items():
    if not k.startswith('cabeza-'): continue
    n=k[7:]
    if n in REF: v['piel']=REF[n]
    for c,m in CAMBIA.get(n,[]):
        for q in v['pal']:
            if q[0]==c: q[1]=m
json.dump(d,open(p,'w'),separators=(',',':'))
