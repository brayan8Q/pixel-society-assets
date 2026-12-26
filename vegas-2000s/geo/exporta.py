import json, numpy as np, re, pyarrow.parquet as pq, shapely
from pyproj import Transformer
tu=Transformer.from_crs(4326,26911,always_xy=True); E0,N0=tu.transform(-115.17280,36.08206)
C=json.load(open('geo/ciudad.json')); ax=np.array(json.load(open('geo/eje.json'))); S=ax[:,0]; P=ax[:,1:]
T=np.gradient(P,axis=0); T/=np.hypot(*T.T)[:,None]; N=np.c_[-T[:,1],T[:,0]]
def loc(p):
    q=np.array(p); i=int(np.argmin(np.hypot(*(P-q).T))); e=q-P[i]; return S[i]+e@T[i], e@N[i]
def inv(s,l):
    i=int(np.clip(np.searchsorted(S,s),1,len(S)-1)); t=(s-S[i-1])/(S[i]-S[i-1]); p=P[i-1]+(P[i]-P[i-1])*t; n=N[i-1]+(N[i]-N[i-1])*t; n/=np.hypot(*n); return p+n*l
NAME=[('mandalay','Mandalay|Four Seasons|W Las Vegas'),('luxor','Luxor'),('excalibur','Excalibur'),('nyny','New York New York|Gallagher|Broadway Bur|Chin Chin|Shake Shack'),('montecarlo','Park MGM|Eataly'),('citycenter','Shops at Crystals|Aria |Veer|Waldorf|Twist|Vdara|Arte Museum'),('cosmo','Cosmopolitan'),('bellagio','Bellagio'),('caesars','Caesars|Forum|Julius|Augustus|Octavius|NOBU|Hell|Spanish Steps'),('mirage','Hard Rock|Mirage'),('ti','Treasure Island|Sirens'),('fashion','Fashion Show'),('echelon','Resorts World'),('circus','Circus|Slots'),('strat','Strat'),('mgm','MGM'),('showcase','Showcase'),('aladdin','Miracle Mile|Planet Hollywood|PH Live'),('paris','Paris|Le Boulevard|Eiffel|Arc de'),('ballys','Horseshoe'),('barbary','Vanderpump|Cromwell'),('flamingo','Flamingo'),('imperial','LINQ|Chayo'),('harrahs',"Harrah"),('royale','Best Western'),('venetian','Venetian|Venezia|Campanile'),('palazzo','Palazzo'),('wynn','Wynn|Awakening'),('encore','Encore'),('fontaine','Fontainebleau'),('sahara','Sahara')]
REG=[('W',870,1400,'mandalay'),('W',1400,1702,'luxor'),('W',1702,2050,'excalibur'),('W',2105,2345,'nyny'),('W',2345,2600,'montecarlo'),('W',2600,3015,'citycenter'),('W',3015,3165,'cosmo'),('W',3165,3600,'bellagio'),('W',3635,4185,'caesars'),('W',4185,4520,'mirage'),('W',4520,4840,'ti'),('W',4840,5185,'fashion'),('W',5185,6005,'echelon'),('W',6120,6420,'circus'),('W',7470,7780,'strat'),
('E',1720,2068,'tropicana'),('E',2110,2290,'mgm'),('E',2280,2440,'showcase'),('E',2940,3245,'aladdin'),('E',3245,3455,'paris'),('E',3455,3605,'ballys'),('E',3632,3700,'barbary'),('E',3700,3932,'flamingo'),('E',3932,4105,'imperial'),('E',4105,4235,'harrahs'),('E',4235,4330,'royale'),('E',4330,4720,'venetian'),('E',4720,4880,'palazzo'),('E',4905,5320,'wynn'),('E',5320,5560,'encore'),('E',6050,6385,'riviera'),('E',6385,6780,'fontaine'),('E',6930,7170,'sahara')]
MAXL=dict(riviera=335,fontaine=420,wynn=420,encore=420,tropicana=420,echelon=600,citycenter=600,cosmo=600,bellagio=600,caesars=420,ballys=420,mandalay=600)
def eraof(r,lot):
    n=r['n'] or ''; s,l,h=r['s'],r['l'],r['h']
    if 'W Las Vegas' in n: return 2004
    if 'Spa Tower' in n or (lot=='bellagio' and h>70 and s<3300): return 2005
    if 'Venezia' in n: return 2003
    if 'Octavius' in n: return 2009
    if 'Augustus' in n: return 2005
    if lot=='caesars' and 4035<s<4185 and l>-150 and r['a']>3000: return 2004
    if lot is None:
        if h>150 and l<-400 and 5000<s<5300: return 2008
        if 'Sky Tower' in n or (6480<s<6560 and -120<l<-10 and h>18): return 2007
        if 'Hilton Grand Vac' in n and l<0: return 2004 if h<90 else 2006
        if 'Allure' in n or (7090<s<7200 and l<-90 and h>15): return 2008
        if h>90 and 2700<s<2900 and l>250: return 2006
        if 'Grand Chateau' in n: return 2005
        if 'Elara' in n or (h>120 and 2900<s<3150 and l>300): return 2009
        if 'Trump' in n: return 2008
        if h>115 and s>6300 and l>250: return 2002 if s<6900 else 2007
    return 0
out=[]; drop=0; cnt={}
for r in C:
    n=r['n'] or ''; s,l,h,a=r['s'],r['l'],r['h'],r['a']; side='E' if l>0 else 'W'; lot=None
    for k,rx in NAME:
        if re.search(rx,n): lot=k; break
    if 'Hilton' in n: lot=None
    if lot is None:
        for sd,a0,a1,k in REG:
            if sd==side and a0<=s<a1 and abs(l)<MAXL.get(k,345): lot=k; break
    if lot=='fontaine' and s<6330: lot='riviera'
    if lot=='sahara' and s<6900: lot=None
    d=False
    if r['b']==0 and h<3.6: d=True
    if r['src'] in 'xl' and h-r['b']<4: d=True
    if lot=='luxor' and s<1592: d=True
    if lot=='mandalay' and h<7: d=True
    if lot=='excalibur' and h<6: d=True
    if lot in('echelon',) and h<12: d=True
    if lot=='paris' and (re.search('Eiffel|Arc de|Balloon',n) or (s>3340 and s<3410 and 45<l<112 and h>28)): d=True
    if lot=='venetian' and 'Campanile' in n: d=True
    if lot=='strat' and 7575<s<7640 and l>-62: d=True
    if lot=='nyny' and r['src']!='b' and h<30 and a<600: d=True
    if lot=='fashion' and h>24 and l>-90: d=True
    if lot=='bellagio' and s<3250 and l>-110 and h<14 and a<2500 and r['src']!='b': d=True
    if lot in('wynn','encore') and h<8 : d=True
    if lot=='mirage' and l>-140 and h<9 and a<1500: d=True
    if lot=='mirage' and 4170<s<4200 and l>-60: d=True
    if lot=='caesars' and h>45 and a<150: d=True
    if lot=='bellagio' and 'Self Parking' not in n and s<3215 and l>-260: d=True
    if lot=='mandalay' and a<350 and h>45: d=True
    if lot=='sahara' and s<7030 and l<62: d=True
    if lot=='riviera' and l<45 and h<14: d=True
    if abs(l)<14: d=True
    if d: drop+=1; continue
    q=[]
    for p in r['p']:
        ss,ll=loc(p)
        if abs(ll)<25 and abs(l)<200: p=inv(ss,25*(1 if l>0 else -1))
        q+= [round(float(p[0])*10),round(float(p[1])*10)]
    out.append([lot or '',eraof(r,lot),round(r['b']*10),round(h*10),q,round(s),round(l),r['a'],n]); cnt[lot]=cnt.get(lot,0)+1
print(len(out),'quedan',drop,'fuera',cnt)
# Wynn/Encore: vidrio espejo engaña al láser → huella real con altura publicada
bl=pq.read_table('geo/bld.parquet').to_pylist()
for r in bl:
    n=(r['names'] or {}).get('primary') if r['names'] else None
    if n in('Wynn Las Vegas','Encore Las Vegas') and (r['height'] or 0)>150:
        lot='wynn' if n[0]=='W' else 'encore'; out=[o for o in out if not(o[0]==lot and o[3]>800)]
        q=[]
        for x,y in list(shapely.from_wkb(r['geometry']).exterior.coords)[:-1]: u,v=tu.transform(x,y); q+=[round((u-E0)*10),round(-(v-N0)*10)]
        c=loc(np.array(q).reshape(-1,2).mean(0)/10); out.append([lot,0,0,{'wynn':1870,'encore':1923}[lot],q,round(c[0]),round(c[1]),2000,n]); print(n,c)
# monorriel
M=[]
for r in pq.read_table('geo/seg.parquet').to_pylist():
    if r['subtype']=='rail': M.append(((r['names'] or {}).get('primary') if r['names'] else None,r['class'],[ (round(tu.transform(x,y)[0]-E0),round(-(tu.transform(x,y)[1]-N0))) for x,y in shapely.from_wkb(r['geometry']).coords]))
print(sorted({(a,b) for a,b,_ in M},key=str)); mono=[c for a,b,c in M if b=='monorail' and a and 'Las Vegas Monorail' in a]; print(len(mono),[ (c[0],c[-1],len(c)) for c in mono][:12])

import sys
lots=sorted({o[0] for o in out}); st=sorted(set(o[8] for o in out)) 
mm=[]; 
line=next(c for c in mono if len(c)==133); mm=[list(p) for p in line]+[list(p) for p in next(c for c in mono if len(c)==79)][1:]
from itertools import groupby
B=[[lots.index(o[0]),o[1],o[2],o[3],*o[4]] for o in out]
axis=[[round(float(a),1),round(float(p[0]),1),round(float(p[1]),1)] for a,p in zip(S,P)][::2]
js='/* Planos y alturas reales del corredor del Strip.\n   Alturas: escaneo láser USGS NV_LasVegasValley_2010 y LAS VEGAS QL1 2016 (dominio público).\n   Huellas: Overture Maps 2026-12 (© colaboradores de OpenStreetMap, ODbL; Microsoft ML Buildings, ODbL).\n   Origen: letrero de bienvenida. x = este, z = sur, en metros. Generado por geo/exporta.py */\nwindow.CIUDAD='+json.dumps(dict(lots=lots,axis=axis,mono=mm,b=B),separators=(',',':'))+';\n'
open(sys.argv[1],'w').write(js); print(len(js)/1e3,'KB',len(B),'edificios')
