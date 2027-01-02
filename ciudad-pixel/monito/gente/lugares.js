// Los lugares del barrio: por donde se camina, donde se queda la gente, quien trabaja ahi y que partes del dibujo tapan.
// Todo en coordenadas del dibujo (900 x 1600). p: el punto del piso. z: cuanto se sube (un banco alto). mira: dr, dl (de frente), ur, ul (de espaldas).
(function(G){
const mueve=(p,dx,dy)=>p.map(([x,y])=>[x+dx,y+dy]);
const L={};
// un asiento: (sx,sy) es el centro de donde se sienta, alto es cuanto hay del asiento al piso; de ahi salen el punto del piso y cuanto se sube.
// SENT pone las sentaderas en ese punto (sofas, bancas, sillones). BANCO centra la figura entera sobre un banco angosto.
const SENT={dr:[-14,-45],dl:[14,-45],ur:[-8,-34],ul:[8,-34]},BANCO={dr:[10,-45],dl:[-10,-45],ur:[21,-42],ul:[-21,-42]};
const sienta=T=>(esc,id,n,sx,sy,mira,alto,o={})=>{const[ox,oy]=T[mira],h=-oy*esc,z=Math.max(0,(alto??h)-h);return{id,n,p:[Math.round(sx-ox*esc),Math.round(sy-oy*esc+z)],z:Math.round(z),mira,as:[sx,sy],...o}};
const asiento=sienta(SENT),banco=sienta(BANCO);
// un mostrador: a-b es la orilla de atras de la cubierta. Se corta en rebanadas para que tape a quien esta detras y no a quien pasa por delante.
const barra=(a,b,alto,corte,n=8)=>Array.from({length:n},(_,i)=>{const x0=a[0]+(b[0]-a[0])*i/n,x1=a[0]+(b[0]-a[0])*(i+1)/n,y0=a[1]+(b[1]-a[1])*i/n,y1=a[1]+(b[1]-a[1])*(i+1)/n;return{y:(y0+y1)/2+corte,p:[[x0-1,y0],[x1+1,y1],[x1+1,y1+alto],[x0-1,y0+alto]]}});
// banco alto: la persona y el banco se dibujan juntos desde el punto del piso
const taburete=tipo=>(id,n,x,y,mira,o={})=>({id,n,p:[x,y],mira,as:[x,y],banco:tipo,hace:['bcopa','bcopa','bplat','bsienta'],...o});
const viste=(cabeza,arriba,abajo,tenis)=>({cabeza,arriba,abajo:abajo||arriba,tenis:tenis||arriba});
const traje=cabeza=>({cabeza,arriba:'traje',abajo:'traje',tenis:'traje'});
{ const E=.62,A=(...a)=>asiento(E,...a),T=taburete('banco-oro');
L.bar={nombre:'Bar',titulo:'Midnight, bar de cocteles',que:'Piano en vivo, copas en la barra y un sofá para platicar. El barman no para de preparar tragos.',esc:E,cuantos:7,
 nodos:{calle:[905,1255],ban:[760,1240],puerta:[690,1180],centro:[500,1060],barra:[560,1000],barra2:[690,1060],sala:[330,930],mesa:[440,880],piano:[290,1040]},
 ligas:['calle-ban','ban-puerta','puerta-centro','puerta-barra2','barra2-barra','centro-barra','centro-sala','centro-mesa','centro-piano','sala-mesa','sala-piano'],entradas:['calle'],
 sitios:[
  // en los bancos se sientan de cara a la barra: se les ve la espalda y el cuerpo queda justo encima del banco
  T('b1','barra',525,907,'ur',{pie:[488,930],con:'b2',w:2}),T('b2','barra',595,942,'ur',{pie:[558,965],con:'b1',w:2}),
  T('b3','barra2',665,974,'ur',{pie:[628,998],con:'b4',w:2}),T('b4','barra2',735,1009,'ur',{pie:[698,1032],con:'b3',w:2}),
  A('s1','sala',243,826,'dr',40,{pie:[285,890],hace:['scopa','splat','scel'],con:'s2'}),
  A('s2','sala',298,802,'dr',40,{pie:[345,868],hace:['splat','scopa','sienta'],con:'s1'}),
  {id:'m1',n:'mesa',p:[400,862],mira:'dr',hace:['copa','habla','copa'],con:'m2'},
  {id:'m2',n:'mesa',p:[462,880],mira:'dl',hace:['copa','habla','cel'],con:'m1'},
  {id:'p1',n:'piano',p:[262,1028],mira:'ul',hace:['copa','quieto'],con:'p2'},
  {id:'p2',n:'piano',p:[322,1062],mira:'ul',hace:['quieto','copa']},
  {id:'c1',n:'centro',p:[470,1075],mira:'dr',hace:['copa','habla','cel'],con:'c2'},
  {id:'c2',n:'centro',p:[535,1092],mira:'dl',hace:['habla','copa'],con:'c1'}],
 personal:[
  {ropa:traje('corto'),puestos:[{p:[678,864],z:8,mira:'dl',hace:['trabaja','trabaja','quieto','habla'],t:[10,22]},{p:[684,860],z:8,mira:'ur',hace:['trabaja'],t:[4,8]}]},
  {ropa:traje('lacio'),puestos:[{p:[172,978],z:12,mira:'ul',hace:['tecla'],t:[60,90]}]}],
 tapas:[{y:884,p:[[520,800],[526,768],[548,742],[562,742],[700,800],[800,842],[880,875],[900,884],[900,1012],[760,1012],[540,902]]}]};
}
{ const E=.62,A=(...a)=>asiento(E,...a),T=taburete('banco-neon'),BA=['baila','baila','brazos'],pista=(id,x,y,mira,o={})=>({id,n:'pista',p:[x,y],mira,hace:mira[0]==='d'?BA:['baila'],t:[18,45],w:2,...o});
L.disco={nombre:'Disco',titulo:'Prisma, discoteca',que:'Pista de luces, DJ en cabina, barra de neón y un sillón para descansar de tanto baile.',esc:E,cuantos:9,
 nodos:{calle:[905,1232],ban:[738,1288],puerta:[690,1200],dentro:[640,1150],pista:[470,1062],barra:[575,948],sala:[735,1030],dj:[340,985]},
 ligas:['calle-ban','ban-puerta','puerta-dentro','dentro-pista','dentro-sala','dentro-barra','barra-sala','pista-barra','pista-dj'],entradas:['calle'],
 sitios:[pista('d1',330,1062,'dr'),pista('d2',405,1012,'dl'),pista('d3',470,1118,'dr'),pista('d4',545,1052,'dl'),pista('d5',612,1092,'ul'),pista('d6',468,985,'dr'),pista('d7',392,1128,'ur'),pista('d8',548,1150,'dl'),
  T('b1','barra',488,851,'ur',{pie:[452,878],con:'b2'}),T('b2','barra',566,890,'ur',{pie:[530,917],con:'b1'}),T('b3','barra',644,929,'ur',{pie:[608,956],con:'b2'}),
  A('s1','sala',764,921,'dl',null,{pie:[742,985],hace:['scopa','splat','scel'],con:'s2'}),A('s2','sala',846,903,'dl',null,{pie:[742,985],hace:['splat','scopa','sienta'],con:'s1'}),
  {id:'j1',n:'dj',p:[352,968],mira:'ul',hace:['baila','quieto'],t:[10,24]},
  {id:'c1',n:'sala',p:[648,1010],mira:'dr',hace:['copa','habla','cel'],con:'c2'},{id:'c2',n:'sala',p:[708,1028],mira:'dl',hace:['habla','copa'],con:'c1'}],
 personal:[
  {ropa:{cabeza:'rastas',arriba:'morada',abajo:'negra',tenis:'morada'},puestos:[{p:[256,832],mira:'dr',hace:['trabaja','trabaja','brazos','baila'],t:[30,60]}]},
  {ropa:{cabeza:'hongo',arriba:'moto',abajo:'moto',tenis:'moto'},puestos:[{p:[616,836],mira:'dl',hace:['trabaja','quieto','trabaja','habla'],t:[10,20]},{p:[622,832],mira:'ur',hace:['trabaja'],t:[4,8]}]}],
 tapas:[{y:840,p:[[462,737],[500,721],[535,737],[740,835],[740,902],[700,916],[468,806]]},
  {y:870,p:[[129,837],[152,831],[160,820],[172,817],[212,797],[215,792],[252,775],[262,781],[280,762],[315,775],[320,770],[325,742],[342,732],[360,742],[360,780],[370,787],[370,865],[187,935],[130,905]]},
  {y:976,p:[[790,942],[835,919],[882,942],[882,952],[835,978],[790,952]]}]};
}
{ const E=.62,cinta=(id,n,x,y)=>({id,n,pie:[x+66,y+30],p:[x,y],z:8,mira:'ul',hace:['corre'],t:[20,42],w:2});   // p: el centro de la banda
L.gym={nombre:'Gimnasio',titulo:'Titan, gimnasio',que:'Caminadoras frente al ventanal, mancuernas junto al espejo y espacio para boxear. El entrenador va de un lado a otro.',esc:E,cuantos:8,
 nodos:{calle:[905,1255],ban:[700,1292],puerta:[660,1215],centro:[520,1060],cintas:[420,935],pesas:[600,955],izq:[290,1040]},
 ligas:['calle-ban','ban-puerta','puerta-centro','centro-cintas','centro-pesas','centro-izq','cintas-izq','cintas-pesas'],entradas:['calle'],
 sitios:[cinta('t1','izq',209,900),cinta('t2','cintas',278,867),cinta('t3','cintas',345,834),cinta('t4','cintas',413,801),
  {id:'w1',n:'pesas',p:[560,930],mira:'dl',hace:['pesa'],t:[14,30],w:2},{id:'w2',n:'pesas',p:[640,972],mira:'dr',hace:['pesa'],t:[14,30],w:2},{id:'w3',n:'pesas',p:[612,1052],mira:'dl',hace:['pesa','brazos'],t:[14,30]},
  {id:'x1',n:'centro',p:[430,1012],mira:'dr',hace:['box'],t:[12,26]},{id:'x2',n:'izq',p:[350,1092],mira:'dl',hace:['brazos','box'],t:[12,26]},
  {id:'l1',n:'izq',p:[228,1032],mira:'dl',hace:['pesa'],t:[14,28]},{id:'a1',n:'izq',p:[122,962],mira:'dr',hace:['toma','cel']},
  {id:'r1',n:'centro',p:[478,1132],mira:'dr',hace:['habla','toma','cel'],con:'r2'},{id:'r2',n:'centro',p:[545,1152],mira:'dl',hace:['habla','toma'],con:'r1'}],
 personal:[{ropa:viste('pelon','negra'),puestos:[{p:[705,988],mira:'dl',hace:['quieto','cel','hola']},{p:[515,968],mira:'dr',hace:['habla','quieto','hola']},{p:[335,985],mira:'ul',hace:['quieto','habla']}]}],
 tapas:[]};
}
{ const E=.62;
L.cine={nombre:'Cine',titulo:'Cine Luna',que:'Vestíbulo con dulcería, palomitas recién hechas, taquilla y una pantalla con avances. La gente compra, come y espera su función.',esc:E,cuantos:8,
 nodos:{calle:[905,1255],ban:[760,1292],puerta:[690,1205],centro:[480,1065],dulces:[590,1000],caja:[700,1050],sala:[300,950],taq:[770,1110]},
 ligas:['calle-ban','ban-puerta','puerta-centro','puerta-taq','puerta-caja','centro-dulces','dulces-caja','centro-sala','centro-caja','taq-caja'],entradas:['calle'],
 sitios:[{id:'k1',n:'dulces',p:[570,950],mira:'ur',hace:['quieto','cel']},{id:'k2',n:'caja',p:[705,1008],mira:'ur',hace:['habla','quieto'],w:2},{id:'k3',n:'caja',p:[655,1052],mira:'ur',hace:['cel','quieto']},
  {id:'tq',n:'taq',p:[782,1062],mira:'ur',hace:['habla','quieto']},
  {id:'p1',n:'sala',p:[255,905],mira:'ul',hace:['come','toma','come'],t:[18,40],w:2},{id:'p2',n:'sala',p:[330,938],mira:'ul',hace:['toma','come'],t:[18,40],w:2},{id:'p3',n:'sala',p:[198,962],mira:'ul',hace:['come','quieto'],t:[18,40]},
  {id:'c1',n:'centro',p:[440,1082],mira:'dr',hace:['come','habla','toma'],con:'c2'},{id:'c2',n:'centro',p:[505,1102],mira:'dl',hace:['habla','toma','come'],con:'c1'},
  {id:'f1',n:'centro',p:[470,840],mira:'ul',hace:['quieto','cel']}],
 personal:[{ropa:viste('coleta','crema','moto','crema'),puestos:[{p:[752,924],z:12,mira:'dl',hace:['trabaja','habla','quieto'],t:[10,22]},{p:[552,846],z:12,mira:'dl',hace:['trabaja','quieto'],t:[6,12]}]}],
 tapas:barra([460,728],[812,868],220,96,9)};
}
{ const E=.62;
L.pizza={nombre:'Pizzería',titulo:'Forno, pizzería',que:'Horno de leña, masa fresca sobre el mostrador y rebanadas para comer de pie. El pizzero amasa y atiende la caja.',esc:E,cuantos:8,
 nodos:{calle:[905,1255],ban:[740,1292],puerta:[690,1205],centro:[480,1060],barra:[600,985],horno:[370,915],izq:[250,1030]},
 ligas:['calle-ban','ban-puerta','puerta-centro','puerta-barra','centro-barra','centro-horno','centro-izq','horno-izq'],entradas:['calle'],
 sitios:[{id:'m1',n:'barra',p:[515,898],mira:'ur',hace:['quieto','habla']},{id:'m2',n:'barra',p:[612,940],mira:'ur',hace:['cel','quieto']},{id:'m3',n:'barra',p:[722,990],mira:'ur',hace:['habla','quieto'],w:2},
  {id:'e1',n:'centro',p:[430,1042],mira:'dr',hace:['pizza','toma','habla'],con:'e2',w:2},{id:'e2',n:'centro',p:[495,1062],mira:'dl',hace:['pizza','habla'],con:'e1',w:2},
  {id:'e3',n:'izq',p:[300,1002],mira:'dr',hace:['pizza','toma']},{id:'e4',n:'izq',p:[365,1122],mira:'dl',hace:['pizza','cel']},
  {id:'e5',n:'centro',p:[600,1092],mira:'dr',hace:['pizza','habla'],con:'e6'},{id:'e6',n:'centro',p:[665,1112],mira:'dl',hace:['toma','habla','pizza'],con:'e5'},
  {id:'h1',n:'horno',p:[395,905],mira:'ul',hace:['quieto','cel']}],
 personal:[{ropa:viste('corto','playera','negra','playera'),puestos:[{p:[562,838],z:12,mira:'dl',hace:['trabaja'],t:[12,24]},{p:[742,916],z:12,mira:'dl',hace:['trabaja','habla','quieto'],t:[8,16]}]},
  {ropa:viste('guero','crema','negra','negra'),puestos:[{p:[335,862],mira:'ul',hace:['trabaja','trabaja','quieto'],t:[14,30]},{p:[250,935],mira:'dl',hace:['quieto','cel'],t:[5,10]}]}],
 tapas:barra([452,698],[850,880],215,108,9)};
}
{ const E=.62,ORO=[26,52,.42,.3],reja=(p,y)=>({y,p,tono:ORO});
L.banco={nombre:'Banco',titulo:'Piggy Bank, banco',que:'Ventanillas con reja dorada, bóveda abierta y un guardia que no pierde detalle. La gente hace fila y espera su turno.',esc:E,cuantos:8,
 nodos:{calle:[905,1255],ban:[760,1292],puerta:[700,1195],dentro:[620,1120],centro:[440,1040],fila:[560,1030],boveda:[300,930]},
 ligas:['calle-ban','ban-puerta','puerta-dentro','dentro-centro','dentro-fila','centro-fila','centro-boveda'],entradas:['calle'],
 sitios:[{id:'v1',n:'fila',p:[535,900],mira:'ur',hace:['habla','quieto'],w:2},{id:'v2',n:'fila',p:[630,942],mira:'ur',hace:['habla','quieto','cel'],w:3},{id:'v3',n:'fila',p:[728,988],mira:'ur',hace:['quieto','habla'],w:2},
  {id:'q1',n:'fila',p:[572,1002],mira:'ur',hace:['cel','quieto']},{id:'q2',n:'fila',p:[512,1038],mira:'ur',hace:['quieto','cel']},
  {id:'o1',n:'boveda',p:[262,905],mira:'ul',hace:['quieto','cel']},{id:'o2',n:'boveda',p:[350,935],mira:'ul',hace:['quieto']},
  {id:'c1',n:'centro',p:[400,1062],mira:'dr',hace:['habla','cel'],con:'c2'},{id:'c2',n:'centro',p:[465,1082],mira:'dl',hace:['habla','quieto'],con:'c1'},
  {id:'e1',n:'dentro',p:[705,1105],mira:'dl',hace:['cel','quieto']}],
 personal:[{ropa:traje('lacio'),puestos:[{p:[642,874],z:10,mira:'dl',hace:['trabaja','habla','quieto'],t:[20,40]}]},{ropa:traje('chongo'),puestos:[{p:[740,918],z:10,mira:'dl',hace:['trabaja','quieto','habla'],t:[20,40]}]},
  {ropa:viste('pelon','negra'),puestos:[{p:[215,985],mira:'dr',hace:['quieto'],t:[14,26]},{p:[585,1150],mira:'dl',hace:['quieto','hola'],t:[10,20]},{p:[360,1110],mira:'dr',hace:['quieto'],t:[8,14]}]}],
 tapas:[...barra([480,719],[860,888],146,105,9),reja([[490,686],[548,686],[597,730],[597,814],[490,772]],855),reja([[587,729],[646,731],[696,778],[696,868],[587,814]],898),reja([[686,777],[743,780],[794,826],[794,915],[686,868]],942)]};
}
{ const E=.62,A=(...a)=>asiento(E,...a);
L.barberia={nombre:'Barbería',titulo:'Barber Club, barbería',que:'Tres tocadores con espejo de luces, lavacabezas y un sillón de piel para esperar turno hojeando revistas.',esc:E,cuantos:7,
 nodos:{calle:[905,1255],ban:[745,1292],puerta:[690,1215],centro:[500,1060],lav:[480,900],toc:[330,930],caja:[620,1040],sala:[650,1110]},
 ligas:['calle-ban','ban-puerta','puerta-centro','puerta-sala','centro-lav','centro-toc','centro-caja','lav-toc','sala-caja','centro-sala'],entradas:['calle'],
 sitios:[A('w1','lav',535,787,'dl',50,{pie:[495,862],hace:['sienta','sienta','scel'],t:[22,40],w:3}),
  A('s1','sala',812,1058,'ul',40,{pie:[640,1090],hace:['sienta','scel','splat'],con:'s2',w:2}),A('s2','sala',862,1034,'ul',40,{pie:[640,1090],hace:['sienta','splat'],con:'s1'}),
  {id:'t1',n:'toc',p:[100,1003],mira:'ul',hace:['quieto','cel']},{id:'t2',n:'toc',p:[238,884],mira:'ul',hace:['quieto','quieto','cel']},
  {id:'k1',n:'caja',p:[655,1012],mira:'ur',hace:['habla','quieto']},
  {id:'c1',n:'centro',p:[440,1040],mira:'dr',hace:['cel','habla'],con:'c2'},{id:'c2',n:'centro',p:[505,1060],mira:'dl',hace:['habla','quieto'],con:'c1'},
  {id:'g1',n:'caja',p:[800,990],mira:'ur',hace:['quieto','cel']}],
 personal:[{ropa:viste('corto','crema','negra','negra'),puestos:[{p:[603,852],mira:'ul',hace:['trabaja'],t:[16,30]},{por:[[690,848]],p:[738,928],z:10,mira:'dl',hace:['quieto','trabaja','habla'],t:[6,12]}]},
  {ropa:viste('rastas','morada','negra','morada'),puestos:[{p:[395,832],mira:'ul',hace:['trabaja','quieto'],t:[10,20]},{p:[300,1000],mira:'dr',hace:['quieto','cel','hola'],t:[6,12]}]}],
 tapas:[{y:975,p:[[632,842],[680,822],[786,874],[786,962],[738,984],[634,927]]},{y:1185,p:[[712,1085],[900,1024],[900,1175],[712,1175]]}]};
}
{ const E=.62,T=taburete('banco-madera');
L.billar={nombre:'Bar de rock',titulo:'Bola 8, bar de rock',que:'Tarima con amplificadores y guitarra en vivo, barra de madera con cerveza de barril y rocola encendida.',esc:E,cuantos:8,
 nodos:{calle:[905,1255],ban:[735,1292],puerta:[685,1200],centro:[500,1080],barra:[560,990],tarima:[400,1010],izq:[280,1120],roc:[770,1060]},
 ligas:['calle-ban','ban-puerta','puerta-centro','puerta-roc','centro-barra','centro-tarima','centro-izq','tarima-izq','barra-roc','tarima-barra'],entradas:['calle'],
 sitios:[T('b1','barra',465,870,'ur',{pie:[428,895],con:'b2',w:2,lleva:'tarro'}),T('b2','barra',536,907,'ur',{pie:[499,932],con:'b1',w:2,lleva:'tarro'}),
  T('b3','barra',606,944,'ur',{pie:[569,968],con:'b4',w:2,lleva:'tarro'}),T('b4','barra',676,980,'ur',{pie:[639,1004],con:'b3',w:2,lleva:'tarro'}),
  {id:'a1',n:'tarima',p:[405,1000],mira:'ul',hace:['toma','baila','quieto'],t:[18,40],w:2},{id:'a2',n:'tarima',p:[335,1062],mira:'ul',hace:['baila','toma'],t:[18,40],w:2},{id:'a3',n:'tarima',p:[470,1042],mira:'ul',hace:['quieto','toma','baila'],t:[18,40]},
  {id:'j1',n:'roc',p:[790,1022],mira:'ur',hace:['quieto','baila']},{id:'k1',n:'roc',p:[800,1118],mira:'ur',hace:['toma','quieto']},
  {id:'d1',n:'tarima',p:[392,838],mira:'ul',hace:['quieto','cel']},
  {id:'c1',n:'centro',p:[480,1132],mira:'dr',hace:['toma','habla','copa'],con:'c2'},{id:'c2',n:'centro',p:[545,1152],mira:'dl',hace:['habla','toma'],con:'c1'},
  {id:'i1',n:'izq',p:[238,1105],mira:'dl',hace:['toma','cel']}],
 personal:[{ropa:viste('lacio','negra'),puestos:[{p:[255,915],mira:'dr',hace:['guit'],t:[60,120]}]},
  {ropa:viste('hongo','moto'),puestos:[{p:[640,872],z:10,mira:'dl',hace:['trabaja','trabaja','quieto','habla'],t:[10,22]},{p:[556,830],z:10,mira:'dl',hace:['trabaja','quieto'],t:[6,12]}]}],
 tapas:barra([442,693],[770,855],142,100,8)};
}
{ const E=.72;
L.tacos={nombre:'Taquería',titulo:'El Trompo, taquería',que:'Trompo al pastor girando, comal con tortillas, salsas y aguas frescas. Se pide en la barra y se come de pie.',esc:E,cuantos:8,
 nodos:{calle:[905,1255],ban:[740,1292],puerta:[690,1200],centro:[480,1060],barra:[560,1000],refri:[380,900],izq:[250,1010]},
 ligas:['calle-ban','ban-puerta','puerta-centro','puerta-barra','centro-barra','centro-refri','centro-izq','refri-izq'],entradas:['calle'],
 sitios:[{id:'m1',n:'barra',p:[505,914],mira:'ur',hace:['habla','quieto'],w:2},{id:'m2',n:'barra',p:[620,974],mira:'ur',hace:['quieto','toma']},{id:'m3',n:'barra',p:[738,1032],mira:'ur',hace:['habla','quieto']},
  {id:'e1',n:'centro',p:[405,1052],mira:'dr',hace:['taco','toma','habla'],con:'e2',w:2},{id:'e2',n:'centro',p:[482,1076],mira:'dl',hace:['taco','habla'],con:'e1',w:2},
  {id:'e3',n:'izq',p:[285,985],mira:'dr',hace:['taco','toma']},{id:'e4',n:'izq',p:[345,1135],mira:'dl',hace:['taco','cel']},
  {id:'e5',n:'centro',p:[590,1118],mira:'dr',hace:['taco','habla'],con:'e6'},{id:'e6',n:'centro',p:[668,1142],mira:'dl',hace:['toma','taco','habla'],con:'e5'},
  {id:'r1',n:'refri',p:[352,848],mira:'ul',hace:['quieto','toma']}],
 personal:[{ropa:viste('chinos','playera','negra','negra'),puestos:[{p:[560,832],z:14,mira:'dl',hace:['trabaja'],t:[14,26]},{p:[690,898],z:14,mira:'dl',hace:['trabaja','habla','quieto'],t:[8,16]}]}],
 tapas:barra([440,670],[900,905],172,130,10)};
}
{ const E=.56,B=(...a)=>banco(E,...a);
L.agencia={nombre:'Agencia de autos',titulo:'Turbo, agencia de autos',que:'Un deportivo, un todoterreno y un clásico en exhibición. El vendedor recorre el piso y en recepción se firman los papeles.',esc:E,cuantos:7,
 nodos:{calle:[905,1255],ban:[720,1292],puerta:[690,1200],dentro:[640,1130],centro:[450,1075],izq:[215,1075],fondo:[480,955],mesa:[770,1075]},
 ligas:['calle-ban','ban-puerta','puerta-dentro','dentro-centro','dentro-mesa','centro-izq','centro-fondo','fondo-mesa'],entradas:['calle'],
 sitios:[{id:'a1',n:'izq',p:[212,1040],mira:'ul',hace:['quieto','cel'],w:2},{id:'o1',n:'fondo',p:[462,948],mira:'ul',hace:['quieto','habla'],w:2},{id:'o2',n:'fondo',p:[372,972],mira:'ul',hace:['cel','quieto']},
  {id:'w1',n:'fondo',p:[585,945],mira:'ul',hace:['quieto','habla'],w:2},{id:'w2',n:'fondo',p:[690,958],mira:'ul',hace:['quieto','cel']},
  {id:'c1',n:'centro',p:[420,1082],mira:'dr',hace:['habla','cel'],con:'c2'},{id:'c2',n:'centro',p:[488,1102],mira:'dl',hace:['habla','quieto'],con:'c1'},
  B('d1','mesa',832,989,'ur',40,{pie:[792,1062],hace:['sienta','splat','sienta'],t:[18,36],w:2})],
 personal:[{ropa:traje('corto'),puestos:[{p:[545,1012],mira:'dr',hace:['habla','quieto','hola']},{p:[640,962],mira:'ul',hace:['habla','quieto']},{p:[285,1052],mira:'ul',hace:['quieto','habla']}]},
  {ropa:traje('coleta'),puestos:[{p:[872,948],z:6,mira:'dl',hace:['trabaja','quieto','habla'],t:[20,40]}]}],
 tapas:[{y:1000,p:[[738,912],[800,880],[806,862],[868,862],[880,905],[900,918],[900,1032],[745,968]]}]};
}
{ const E=.6,A=(...a)=>asiento(E,...a),SB=['sienta','bebe','sienta','splat'];
L.plaza={nombre:'Plaza',titulo:'Órbita, plaza comercial',que:'Juguetería, tenis, dulces, celulares y librería alrededor de un patio con bancas, flores y un carrito de helados.',esc:E,cuantos:9,
 nodos:{calle:[905,1255],ban:[740,1292],puerta:[695,1215],centro:[460,1040],tiendas:[330,915],fondo:[560,890],flores:[640,1020],bancas:[270,1120]},
 ligas:['calle-ban','ban-puerta','puerta-centro','puerta-flores','centro-tiendas','centro-fondo','centro-flores','centro-bancas','tiendas-fondo','tiendas-bancas','fondo-flores'],entradas:['calle'],
 sitios:[{id:'j1',n:'tiendas',p:[152,988],mira:'ul',hace:['quieto','cel']},{id:'z1',n:'tiendas',p:[262,908],mira:'ul',hace:['quieto','quieto','cel'],w:2},{id:'d1',n:'tiendas',p:[395,865],mira:'ul',hace:['quieto','come']},
  {id:'t1',n:'fondo',p:[520,852],mira:'ur',hace:['quieto','cel']},{id:'l1',n:'fondo',p:[625,892],mira:'ur',hace:['quieto']},
  {id:'f1',n:'flores',p:[640,990],mira:'ur',hace:['quieto','habla']},{id:'h1',n:'flores',p:[770,1098],mira:'ur',hace:['quieto','toma']},
  {id:'c1',n:'centro',p:[420,1062],mira:'dr',hace:['habla','toma','cel'],con:'c2'},{id:'c2',n:'centro',p:[490,1082],mira:'dl',hace:['habla','quieto'],con:'c1'},
  A('b1','bancas',150,1114,'ur',28,{pie:[200,1088],hace:SB,t:[20,40]}),A('b3','bancas',290,1193,'ur',28,{pie:[344,1168],hace:SB,con:'b4',t:[20,40]}),A('b4','bancas',350,1222,'ur',28,{pie:[402,1196],hace:SB,con:'b3',t:[20,40]})],
 personal:[{ropa:viste('pelon','negra'),puestos:[{p:[560,1130],mira:'dl',hace:['quieto','hola'],t:[10,18]},{p:[330,990],mira:'dr',hace:['quieto'],t:[8,14]},{p:[600,940],mira:'dl',hace:['quieto','cel'],t:[8,14]}]},
  {ropa:viste('trenzas','turquesa'),puestos:[{p:[652,958],mira:'dl',hace:['quieto','hola','trabaja'],t:[14,28]},{p:[700,1030],mira:'ur',hace:['trabaja'],t:[6,12]}]}],
 tapas:[]};
}
{ const E=.5,A=(...a)=>asiento(E,...a),V=[[690,1040],[640,975],[450,930],[265,975],[210,1040],[265,1110],[450,1155],[640,1110]];
L.parque={nombre:'Parque',titulo:'Parque del lago',que:'Lago con cascada y puente, quiosco, juegos y un carrito de helados. Hay quien corre alrededor de la plazoleta y quien solo escucha al músico.',esc:E,cuantos:9,vista:[0,560,900,1420],
 nodos:{calle:[905,1255],ban:[760,1270],puerta:[690,1195],plaza:[600,1130],centro:[450,1040],norte:[500,890],lago:[380,900],juegos:[700,950],oeste:[235,1010]},
 ligas:['calle-ban','ban-puerta','puerta-plaza','plaza-centro','centro-norte','centro-oeste','norte-lago','norte-juegos','plaza-juegos','oeste-lago'],entradas:['calle'],
 sitios:[{id:'r1',n:'plaza',p:[640,1110],ronda:V,corre:true,vueltas:2,mira:'dr',hace:['corre'],w:3},{id:'r2',n:'centro',p:[450,930],ronda:[...V.slice(3),...V.slice(0,3)],corre:true,vueltas:3,mira:'dl',hace:['corre'],w:3},
  {id:'g1',n:'norte',p:[545,842],mira:'ur',hace:['quieto','cel']},{id:'k1',n:'norte',p:[445,802],mira:'ul',hace:['quieto','toma']},{id:'d1',n:'lago',pie:[396,876],p:[352,853],mira:'ul',hace:['quieto']},
  {id:'p1',n:'oeste',p:[225,985],mira:'ul',hace:['quieto','cel']},{id:'j1',n:'juegos',p:[640,908],mira:'ur',hace:['quieto','habla']},{id:'h1',n:'juegos',p:[738,1040],mira:'ur',hace:['toma','quieto']},
  {id:'n1',n:'norte',p:[500,885],mira:'ur',hace:['quieto','cel','toma']},
  {id:'c1',n:'centro',p:[410,1052],mira:'ul',hace:['quieto','baila','toma'],t:[16,34],w:2},{id:'c2',n:'centro',p:[462,1018],mira:'ul',hace:['quieto','toma'],t:[16,34]}],
 personal:[{ropa:viste('guero','varsity'),puestos:[{p:[335,1005],mira:'dr',hace:['guit'],t:[60,120]}]},{ropa:viste('hongo','bomber'),puestos:[{p:[772,1002],mira:'dl',hace:['quieto','hola','trabaja'],t:[20,40]}]}],
 tapas:[]};
}
{ const E=.64,A=(...a)=>asiento(E,...a),S=['sienta','scel','splat','sienta'],chofer=banco(E,'x','x',787,955,'ur',50);
L.tranvia={nombre:'Tranvía',titulo:'Tranvía del barrio',que:'Bancas de piel verde, agarraderas de latón y el conductor al volante. Los pasajeros suben, se sientan y miran el celular.',esc:E,cuantos:8,
 nodos:{calle:[905,1262],ban:[725,1295],pd:[700,1205],cd:[650,1110],centro:[450,1010],ci:[250,1120],pi:[195,1210],calle2:[90,1318],fondo:[440,905]},
 ligas:['calle-ban','ban-pd','pd-cd','cd-centro','centro-ci','ci-pi','pi-calle2','centro-fondo'],entradas:['calle','calle2'],
 sitios:[A('l1','ci',132,914,'dr',38,{pie:[192,982],hace:S,con:'l2'}),A('l2','centro',202,879,'dr',38,{pie:[258,948],hace:S,con:'l1',w:2}),A('l3','centro',272,844,'dr',38,{pie:[328,914],hace:S,con:'l4',w:2}),A('l4','fondo',340,811,'dr',38,{pie:[392,882],hace:S,con:'l3'}),
  A('f1','fondo',455,757,'dl',38,{pie:[420,838],hace:S,con:'f2'}),A('f2','fondo',515,787,'dl',38,{pie:[482,866],hace:S,con:'f1',w:2}),A('f3','fondo',575,817,'dl',38,{pie:[542,894],hace:S}),
  {id:'p1',n:'centro',p:[335,1005],mira:'dr',hace:['quieto','cel']},{id:'p2',n:'centro',p:[525,965],mira:'dl',hace:['cel','quieto']},{id:'p3',n:'cd',p:[590,1062],mira:'dr',hace:['quieto','cel']}],
 personal:[{ropa:traje('guero'),puestos:[{p:chofer.p,z:chofer.z,mira:'ur',hace:['tecla'],t:[60,90]}]}],
 tapas:[{y:860,p:[[392,430],[402,430],[403,862],[389,862]]},{y:922,p:[[626,470],[636,470],[638,924],[622,924]]},{y:997,p:[[704,852],[716,852],[720,1000],[700,1000]]}]};
}
{ const E=.66;
L.boutique={nombre:'Boutique',titulo:'Velvet, boutique',que:'Percheros con ropa de temporada, espejo de luces, probadores con cortina y un mostrador de mármol rosa.',esc:E,cuantos:7,
 nodos:{calle:[905,1262],ban:[760,1292],puerta:[690,1225],centro:[470,1060],ropa:[560,975],espejo:[280,960],caja:[650,1050]},
 ligas:['calle-ban','ban-puerta','puerta-centro','puerta-caja','centro-ropa','centro-espejo','centro-caja','ropa-caja'],entradas:['calle'],
 sitios:[{id:'e1',n:'espejo',p:[228,908],mira:'ul',hace:['quieto','baila','quieto'],w:2},{id:'m1',n:'espejo',p:[348,862],mira:'ul',hace:['quieto','cel']},{id:'v1',n:'espejo',p:[150,990],mira:'ul',hace:['quieto']},
  {id:'r1',n:'ropa',p:[500,908],mira:'ur',hace:['trabaja','quieto'],w:2},{id:'r2',n:'ropa',p:[612,955],mira:'ur',hace:['trabaja','quieto','cel'],w:2},
  {id:'k1',n:'caja',p:[665,1022],mira:'ur',hace:['habla','quieto']},
  {id:'c1',n:'centro',p:[420,1072],mira:'dr',hace:['habla','cel'],con:'c2'},{id:'c2',n:'centro',p:[490,1092],mira:'dl',hace:['habla','quieto'],con:'c1'}],
 personal:[{ropa:viste('coleta','crema','turquesa','crema'),puestos:[{p:[800,915],z:10,mira:'dl',hace:['trabaja','quieto','habla'],t:[20,40]}]},
  {ropa:viste('trenzas','turquesa'),puestos:[{p:[560,1005],mira:'ur',hace:['trabaja','quieto'],t:[10,20]},{p:[305,935],mira:'ul',hace:['quieto','habla'],t:[8,16]},{p:[440,985],mira:'dr',hace:['quieto','hola'],t:[6,12]}]}],
 tapas:[{y:985,p:[[690,850],[732,824],[826,866],[826,1002],[690,942]]},{y:990,p:[[826,866],[900,835],[900,1002],[826,1002]]},{y:1215,p:[[594,1222],[633,1212],[634,1302],[594,1322]]}]};
}
// El ambiente de cada lugar (lo dibuja ambiente.js): `vidrios` son los cristales por donde se ve la lluvia y `fx` lo propio
// del lugar. Las luces no se apuntan: se buscan solas en la pintura de noche.
{ const R=(x,y,w,h)=>[[x,y],[x+w,y],[x+w,y+h],[x,y+h]],A=(k,o)=>Object.assign(L[k],o);
A('gym',{vidrios:[[[80,575],[400,478],[400,675],[80,795]]],fx:[[209,892],[278,859],[345,826],[413,793]].map(c=>({t:'banda',c}))});
A('pizza',{vidrios:[R(298,470,96,180)],fx:[{t:'fuego',p:[222,772],r:30},{t:'humo',p:[455,668],n:3,alto:36},{t:'humo',p:[520,690],n:3,alto:36}]});
A('tacos',{vidrios:[R(140,615,80,140)],fx:[{t:'fuego',p:[560,640],r:22},{t:'humo',p:[600,748]},{t:'humo',p:[645,766]},{t:'pantalla',pol:R(424,458,62,54),modo:'tv'}]});
A('bar',{vidrios:[R(25,610,75,125),R(278,492,72,198)],fx:[{t:'destellos',r:[411,585,72,115],n:6},{t:'notas',p:[350,655]}]});
A('banco',{vidrios:[R(338,462,56,180),R(0,585,68,123)],fx:[{t:'destellos',r:[135,655,95,140],n:8,c:'255,243,176'}]});
A('barberia',{vidrios:[R(0,615,74,93)],fx:[{t:'poste',r:[617,548,22,76]},{t:'poste',r:[491,1316,22,52],frente:true}]});
A('boutique',{vidrios:[R(238,470,112,198)],fx:[{t:'destellos',r:[774,848,80,48],n:4}]});
A('agencia',{vidrios:[[[0,615],[378,525],[378,690],[0,780]]],fx:[{t:'aro',c:[455,1077],rx:200,ry:99},{t:'destellos',r:[60,830,220,120],n:3},{t:'destellos',r:[220,700,200,150],n:3},{t:'destellos',r:[480,745,240,120],n:3}]});
A('tranvia',{vidrios:[R(98,612,317,120),R(438,566,282,158)],fx:[{t:'pasa'}]});
A('cine',{fx:[{t:'pantalla',pol:[[100,606],[295,549],[295,727],[100,803]],modo:'cine'},{t:'proy',de:[437,640],a:[[295,560],[295,720]]},{t:'brinca',r:[622,640,44,40]}]});
A('disco',{fx:[{t:'pista',rombo:[[463,896],[806,1060],[463,1228],[120,1060]],n:6},{t:'pantalla',pol:[[100,606],[302,549],[302,727],[100,800]]},{t:'destellos',r:[425,470,45,45],n:5},
  {t:'haz',p:[334,533],a:1.2,c:'255,79,216'},{t:'haz',p:[447,500],a:1.6,c:'79,227,255',v:.9},{t:'haz',p:[600,470],a:1.95,c:'180,107,255',v:.55},{t:'haz',p:[250,560],a:.95,c:'107,255,154',v:.8}]});
A('billar',{fx:[{t:'pantalla',pol:R(823,815,69,175),a:.13},{t:'notas',p:[857,818]}]});
A('plaza',{fx:[{t:'escalera',de:[866,851],a:[790,670],ancho:26},{t:'destellos',r:[60,620,250,230],n:5}]});
// donde se pide y que dan (lo usa Vida.pide), y quien saca la tablet
A('pizza',{pide:{en:['m1','m2','m3'],da:{pizza:'rebanada',toma:'refresco'}}});A('tacos',{pide:{en:['m1','m2','m3'],da:{taco:'taco',toma:'refresco'}}});A('cine',{pide:{en:['k1','k2','k3'],da:{come:'palomitas',toma:'refresco'}}});
A('plaza',{pide:{en:['h1'],da:{toma:'refresco',bebe:'taza'}}});A('parque',{pide:{en:['h1'],da:{toma:'refresco'}}});
for(const[k,ids,a]of[['tranvia',['l1','l2','l3','l4','f1','f2','f3'],'stablet'],['plaza',['b1','b3','b4'],'stablet'],['agencia',['d1'],'stablet'],['agencia',['w2','o2'],'tablet'],['parque',['g1'],'tablet'],['banco',['c1'],'tablet']])for(const q of L[k].sitios)if(ids.includes(q.id))q.hace=[...q.hace,a];
A('parque',{intemperie:true,fx:[{t:'agua',pol:[[75,800],[170,770],[300,790],[395,840],[330,900],[240,935],[150,910],[80,860]]},{t:'cascada',r:[148,705,58,85]},{t:'petalos',de:[[250,560],[750,620]]},{t:'luciernagas',r:[60,760,780,420],n:12}]});
}
G.LUGARES=L;
})(window);
