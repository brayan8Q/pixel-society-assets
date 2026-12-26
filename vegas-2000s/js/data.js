'use strict';
/* Datos históricos. Cada año es una foto del 1 de julio. Los shows del escenario son montajes originales; "real" cuenta lo que había. */
{
const LV = window.LV;
const between = (a, b) => y => y >= a && y <= b;
LV.YEARS = {
  2000: 'El Desert Inn vive sus últimas semanas: cierra el 28 de agosto. El nuevo Aladdin está por abrir y las tragamonedas todavía escupen monedas.',
  2001: 'El Desert Inn ya cerró, pero sus torres siguen en pie hasta octubre. Los tigres del Mirage llenan función tras función.',
  2002: 'Donde estaba el Desert Inn empieza la obra de Steve Wynn. Es el último año del show EFX en el MGM Grand.',
  2003: 'Año bisagra: abrió el Colosseum en marzo, la batalla de piratas da su última función el 6 de julio y los tigres se despiden el 3 de octubre.',
  2004: 'El monorriel abre en dos semanas, el 15 de julio. Las sirenas ya tomaron el barco de los piratas.',
  2005: 'Abrió el Wynn, el primer megaresort nuevo desde el Aladdin. El boom del póker está en todas las teles.',
  2006: 'Cayó el Boardwalk y ahí nace CityCenter. Al Stardust le quedan cuatro meses de vida.',
  2007: 'El Stardust ya es polvo y el New Frontier cierra el 16 de julio. El Aladdin ahora se llama Planet Hollywood.',
  2008: 'Abrió el Palazzo, el volcán está apagado por remodelación y la crisis está por frenar las grúas.',
  2009: 'Abrió el Encore, volvió el volcán, y Echelon y Fontainebleau quedaron a medias. CityCenter abre en diciembre.'
};
/* tipos de show: agua plumas ilusion vertical diva piano torneo pulso carpa swing disco seda rodeo */
LV.SHOWS = {
  agua: { t: 'Marea', d: 'Acróbatas que se clavan y nadan en un escenario que se vuelve alberca.' },
  plumas: { t: 'Plumas de medianoche', d: 'Escalinata, lentejuelas y abanicos: la revista clásica de vedettes.' },
  ilusion: { t: 'El gran espejismo', d: 'Levitación, cajas imposibles y un tigre blanco que aparece de la nada.' },
  vertical: { t: 'Acantilado', d: 'Una batalla sobre un escenario que se inclina hasta quedar vertical.' },
  diva: { t: 'Una voz, mil luces', d: 'La residencia de una gran cantante con ballet y pantalla gigante.' },
  piano: { t: 'Teclas de fuego', d: 'Un piano rojo, un cantante de lentes brillantes y globos gigantes.' },
  torneo: { t: 'Justa de la corona', d: 'Cena medieval: caballeros a caballo se rompen lanzas frente a tu mesa.' },
  pulso: { t: 'Pulso neón', d: 'Percusión con tubos y tambores que escupen pintura luminosa.' },
  carpa: { t: 'Bajo la carpa', d: 'Trapecio, equilibrio y malabares gratis arriba del casino.' },
  swing: { t: 'Swing de las dos', d: 'Crooner de esmoquin, big band y coristas, como en los viejos tiempos.' },
  disco: { t: 'Isla disco', d: 'Musical de playa griega, plataformas y bola de espejos.' },
  seda: { t: 'Seda', d: 'Cabaret aéreo: telas, aros y luz de velas.' },
  rodeo: { t: 'Noche de toro', d: 'Bar vaquero con toro mecánico, paja y concurso de aguante.' }
};
const s = (type, real, note) => ({ type, real, note });
LV.CASINOS = {
  mandalay: { n: 'Mandalay Bay', o: 1999, d: 'Oro tropical en la punta sur del Strip.', f: ['Su primer show grande, Storm, duró poco más de un año. El musical que lo siguió aguantó casi seis.'],
    show: y => y <= 2000 ? s('disco', 'House of Blues y conciertos', 'El teatro grande estrenó Storm en abril de 2001.') : y <= 2002 ? s('disco', 'Storm (abr 2001 – jul 2002)') : y <= 2008 ? s('disco', 'Mamma Mia! (feb 2003 – ene 2009)') : s('disco', 'Sala en transición', 'Mamma Mia! bajó el telón el 4 de enero de 2009.'),
    th: { wall: 0xc79a55, trim: 0x6d3d18, carpet: ['#5a2414', '#c98b2e', '#1f4a3c'], pat: 'hoja', ceil: 'palma', col: 'palma', center: 'selva', glow: 0xffb45a } },
  luxor: { n: 'Luxor', o: 1993, d: 'Pirámide negra con el rayo de luz más potente del mundo.', f: ['El rayo sale de 39 lámparas de xenón: 42.3 mil millones de candelas.', 'Los elevadores suben inclinados a 39 grados, pegados al filo de la pirámide.'],
    show: y => y <= 2005 ? s('pulso', 'Blue Man Group (mar 2000 – sep 2005)') : y <= 2008 ? s('pulso', 'Carrot Top, comedia (desde nov 2005)') : s('ilusion', 'Criss Angel Believe (desde oct 2008)'),
    th: { wall: 0xb98d4f, trim: 0x2a1c10, carpet: ['#2d1a3a', '#c79332', '#1c5a68'], pat: 'egipto', ceil: 'oscuro', col: 'egipto', center: 'obelisco', glow: 0xffc870 } },
  excalibur: { n: 'Excalibur', o: 1990, d: 'Castillo con foso, torres de colores y buffet para media Inglaterra.', f: ['Cuando abrió, el 19 de junio de 1990, tenía más de cuatro mil cuartos.'],
    show: () => s('torneo', 'Tournament of Kings (desde feb 1999)'),
    th: { wall: 0x8d8a92, trim: 0x7a1420, carpet: ['#6a1020', '#d9a628', '#1c2f73'], pat: 'escudo', ceil: 'vigas', col: 'piedra', center: 'armadura', glow: 0xff9a4a } },
  nyny: { n: 'New York-New York', o: 1997, d: 'Medio Manhattan encogido, con montaña rusa entre los rascacielos.', f: ['La montaña rusa sube a 203 pies y llega a 67 millas por hora.', 'La Estatua de la Libertad mide 150 pies, la mitad que la original.'],
    show: y => y <= 2001 ? s('seda', 'Lord of the Dance (1998 – 2002)') : y <= 2003 ? s('seda', 'Teatro en obra', 'Zumanity arrancó funciones previas el 14 de agosto de 2003.') : s('seda', 'Zumanity (desde sep 2003)'),
    th: { wall: 0x8a4b3a, trim: 0x23323a, carpet: ['#1d2430', '#8a3b2e', '#c9b27a'], pat: 'cuadra', ceil: 'noche', col: 'deco', center: 'calle', glow: 0xffd08a } },
  montecarlo: { n: 'Monte Carlo', o: 1996, d: 'Elegancia de la Costa Azul: arcos, estatuas y fuentes.', f: ['El 25 de enero de 2008 unas chispas de soldadura incendiaron la azotea; cerró unas tres semanas.'],
    show: () => s('ilusion', 'Lance Burton, maestro mago (jun 1996 – sep 2010)'),
    th: { wall: 0xe8d9b8, trim: 0x5b3a1e, carpet: ['#4a1626', '#c9a14a', '#23402f'], pat: 'medalla', ceil: 'coffer', col: 'romano', center: 'fuente', glow: 0xffdca0 } },
  boardwalk: { n: 'Boardwalk', o: 1966, end: 2005, d: 'Hotelito con fachada de feria, rueda de la fortuna falsa y buffet 24 horas.', f: ['Nació como Holiday Inn en 1966. Lo implotaron el 9 de mayo de 2006 y mucho de su escombro se recicló en CityCenter.'],
    show: () => s('swing', 'Tributos y lounge'),
    th: { wall: 0xe9c25a, trim: 0xc0392b, carpet: ['#17386b', '#d9402f', '#f0c63c'], pat: 'raya', ceil: 'foco', col: 'ninguno', center: 'feria', glow: 0xffc850 } },
  bellagio: { n: 'Bellagio', o: 1998, d: 'Lujo italiano frente a un lago de 8.5 acres que baila.', f: ['En 1998 las fuentes arrancaron con 1,198 boquillas. Los chorros más altos llegan a 460 pies.'],
    show: () => s('agua', '"O" (desde oct 1998)'),
    th: { wall: 0xead9b5, trim: 0x7d5a2c, carpet: ['#6d2b1c', '#d3a652', '#3c5a3c'], pat: 'flor', ceil: 'vitral', col: 'romano', center: 'jardin', glow: 0xffe0a8 } },
  caesars: { n: 'Caesars Palace', o: 1966, d: 'Roma con aire acondicionado: columnas, cipreses y fuentes desde 1966.', f: ['El Colosseum costó unos 95 millones de dólares y se construyó para una sola cantante.'],
    show: y => y <= 2002 ? s('swing', 'Sala en obra: se construía el Colosseum', 'Abrió el 25 de marzo de 2003.') : y === 2003 ? s('diva', 'A New Day… con Celine Dion (mar 2003 – dic 2007)') : y <= 2007 ? s(y % 2 ? 'piano' : 'diva', 'A New Day… (2003 – 2007) y The Red Piano (2004 – 2009)', 'Se turnaban la misma sala; aquí cambia según el año.') : s('diva', 'Bette Midler y Cher (desde 2008)'),
    th: { wall: 0xf0e6d2, trim: 0x8d2a2a, carpet: ['#5c1220', '#d6b25a', '#20305a'], pat: 'medalla', ceil: 'coffer', col: 'romano', center: 'festival', glow: 0xfff0d0 } },
  mirage: { n: 'The Mirage', o: 1989, d: 'El que inventó el megaresort moderno, con volcán en la banqueta.', f: ['El show de tigres dio 5,750 funciones en 13 años.', 'El volcán original de 1989 literalmente paraba el tráfico.'],
    show: y => y <= 2003 ? s('ilusion', 'Siegfried & Roy (feb 1990 – 3 oct 2003)') : y <= 2005 ? s('swing', 'Danny Gans, imitador (2000 – 2009)') : s('disco', 'Love (desde el 30 jun 2006)'),
    th: { wall: 0xd8c08a, trim: 0x3f5a32, carpet: ['#1e4a3a', '#c9883a', '#6a2430'], pat: 'hoja', ceil: 'palma', col: 'palma', center: 'selva', glow: 0xffd890 } },
  ti: { n: 'Treasure Island', o: 1993, d: 'Bahía pirata con barcos de verdad que se cañonean gratis.', f: ['La batalla pirata se presentó 16,334 veces.', 'En octubre de 2003 los piratas les dejaron el barco a las sirenas y el hotel empezó a llamarse TI.'],
    show: () => s('carpa', 'Mystère (desde dic 1993)'),
    th: { wall: 0x9c5a3c, trim: 0x2a1a14, carpet: ['#3a1424', '#c98a2a', '#143c46'], pat: 'raya', ceil: 'vigas', col: 'madera', center: 'cofre', glow: 0xffa860 } },
  frontier: { n: 'New Frontier', o: 1942, end: 2007, d: 'Vaquero, barato y sin pretensiones.', f: ['El terreno se vendió en 2007 por cerca de 1,200 millones de dólares, récord en la ciudad.', 'En 1998 recuperó el "New", pero el letrero de la calle seguía diciendo solo Frontier.'],
    show: () => s('rodeo', "Gilley's Saloon (dic 1999 – jul 2007)"),
    th: { wall: 0x9a6a3e, trim: 0x4a2a16, carpet: ['#4a2010', '#c98f3c', '#7a2a1a'], pat: 'raya', ceil: 'vigas', col: 'madera', center: 'carreta', glow: 0xffb060 } },
  stardust: { n: 'Stardust', o: 1958, end: 2006, d: 'El letrero más galáctico del Strip.', f: ['Lo implotaron en la madrugada del 13 de marzo de 2007. Tenía 32 pisos.'],
    show: y => y <= 2004 ? s('swing', 'Wayne Newton (2000 – abr 2005)') : s('swing', 'Artistas invitados', 'La residencia titular terminó el 20 de abril de 2005.'),
    th: { wall: 0x3a2060, trim: 0xd0408a, carpet: ['#1d0f45', '#d0408a', '#30a8d0'], pat: 'estrella', ceil: 'estrellas', col: 'neon', center: 'estrella', glow: 0xe070ff } },
  circus: { n: 'Circus Circus', o: 1968, d: 'Carpa rosa, circo gratis sobre las mesas y parque techado.', f: ['El Adventuredome, el parque bajo el domo rosa, abrió en 1993.'],
    show: () => s('carpa', 'Actos de circo gratis en el midway'),
    th: { wall: 0xf08aa8, trim: 0xd42a3a, carpet: ['#c22a4a', '#f2b63a', '#3a6ac2'], pat: 'raya', ceil: 'carpa', col: 'poste', center: 'carrusel', glow: 0xff9ac0 } },
  strat: { n: 'Stratosphere', o: 1996, d: '1,149 pies de torre con juegos mecánicos en la punta.', f: ['La montaña rusa de la azotea cerró el 30 de diciembre de 2005; el sube y baja X-Scream llegó en octubre de 2003.'],
    show: () => s('swing', 'Tributos y revista'),
    th: { wall: 0x4a5a8a, trim: 0xc03a5a, carpet: ['#1a2458', '#c04a7a', '#d9a83a'], pat: 'estrella', ceil: 'estrellas', col: 'neon', center: 'globo', glow: 0x90b0ff } },
  tropicana: { n: 'Tropicana', o: 1957, d: 'La "Tiffany del Strip", con cabezas tiki en la entrada.', f: ['Su revista de vedettes duró casi 50 años: del 24 de diciembre de 1959 al 28 de marzo de 2009.'],
    show: y => y <= 2008 ? s('plumas', 'Folies Bergere (dic 1959 – mar 2009)') : s('plumas', 'Sala vacía', 'La revista cerró el 28 de marzo de 2009. Aquí la revives.'),
    th: { wall: 0xd9b48a, trim: 0x1f6a6a, carpet: ['#0f4a52', '#e07a3a', '#e8c24a'], pat: 'hoja', ceil: 'vitral', col: 'palma', center: 'tiki', glow: 0xffc890 } },
  mgm: { n: 'MGM Grand', o: 1993, d: 'La mole verde esmeralda: de los hoteles más grandes del mundo.', f: ['El hábitat de leones dentro del casino abrió el 1 de julio de 1999, era gratis y costó 9 millones.'],
    show: y => y <= 2002 ? s('vertical', 'EFX (mar 1995 – dic 2002)') : y <= 2004 ? s('seda', 'La Femme (desde jun 2001)', 'Kà estaba en construcción.') : s('vertical', 'Kà (desde feb 2005)'),
    th: { wall: 0xcfae6a, trim: 0x0f5a40, carpet: ['#0f3f30', '#c99a34', '#6a1f2a'], pat: 'deco', ceil: 'coffer', col: 'deco', center: 'leones', glow: 0xffd890 } },
  aladdin: { n: y => y >= 2007 ? 'Planet Hollywood' : 'Aladdin', o: 2000, d: y => y >= 2007 ? 'El Aladdin, rebautizado y forrado de pantallas LED.' : 'Mil y una noches con centro comercial de bazar.', f: ['Abrió el 18 de agosto de 2000, un día tarde por pruebas contra incendio, y en 2001 ya estaba en bancarrota.', 'Cambió de nombre el 17 de abril de 2007.'], open: y => y >= 2001,
    show: y => y <= 2006 ? s('seda', 'Conciertos y teatro invitado') : y <= 2008 ? s('pulso', 'Stomp Out Loud (abr 2007 – ene 2009)') : s('plumas', 'Peepshow (desde abr 2009)'),
    th: { wall: 0xd0a060, trim: 0x20507a, carpet: ['#5a1a3a', '#d09a3a', '#1a5a6a'], pat: 'arabe', ceil: 'noche', col: 'arabe', center: 'lampara', glow: 0xffc070 } },
  paris: { n: 'Paris', o: 1999, d: 'Torre Eiffel a media escala con tres patas dentro del casino.', f: ['La torre mide 540 pies, la mitad de la original.', 'El musical The Producers se recortó de 150 a 90 minutos para esta sala.'],
    show: y => y <= 2003 ? s('diva', 'Notre Dame de Paris (estreno ene 2000)') : y <= 2005 ? s('diva', 'We Will Rock You (sep 2004 – nov 2005)') : y <= 2008 ? s('plumas', 'The Producers (2007 – 2008)') : s('diva', 'Conciertos y comedia'),
    th: { wall: 0xd8c8a0, trim: 0x2f4a6a, carpet: ['#23305a', '#c9a24a', '#8a2a3a'], pat: 'flor', ceil: 'cielo', col: 'deco', center: 'torre', glow: 0xffe0b0 } },
  ballys: { n: "Bally's", o: 1973, d: 'Neones que cambian de color y la revista de vedettes más grande.', f: ['Abrió en 1973 como el MGM Grand original; cambió de nombre en 1986.'],
    show: () => s('plumas', 'Jubilee! (1981 – feb 2016)'),
    th: { wall: 0xc9a0b0, trim: 0x5a2a6a, carpet: ['#4a1a4a', '#c95a8a', '#2a4a8a'], pat: 'deco', ceil: 'espejo', col: 'deco', center: 'escalera', glow: 0xffb0d8 } },
  barbary: { n: y => y >= 2007 ? "Bill's" : 'Barbary Coast', o: 1979, d: 'Vitrales, madera y tiros de dados baratos en la mejor esquina.', f: ["Desde el 1 de marzo de 2007 se llamó Bill's Gamblin' Hall."],
    show: () => s('swing', 'Lounge con imitadores'),
    th: { wall: 0x6a2a20, trim: 0x3a1c10, carpet: ['#4a0f18', '#b98a3a', '#1f3f2f'], pat: 'flor', ceil: 'vitral', col: 'madera', center: 'vitral', glow: 0xffb878 } },
  flamingo: { n: 'Flamingo', o: 1946, d: 'El rosa original: plumas de neón desde los tiempos de Bugsy.', f: ['Abrió en diciembre de 1946. Es el veterano de los que siguen en pie.'],
    show: y => y <= 2001 ? s('plumas', 'Revista y comedia') : y <= 2005 ? s('diva', 'Gladys Knight (2002 – 2005)') : y <= 2007 ? s('diva', 'Toni Braxton: Revealed (ago 2006 – abr 2008)') : s('diva', 'Donny & Marie (desde sep 2008)'),
    th: { wall: 0xf0a0b0, trim: 0xd0406a, carpet: ['#a01f50', '#f08a5a', '#f2c2d0'], pat: 'pluma', ceil: 'espejo', col: 'neon', center: 'flamencos', glow: 0xff90b8 } },
  imperial: { n: 'Imperial Palace', o: 1979, d: 'Pagoda azul con repartidores de cartas que imitan famosos.', f: ['Desde julio de 2003 los imitadores repartían blackjack en plena mesa.'],
    show: y => y <= 2008 ? s('swing', 'Legends in Concert (may 1983 – feb 2009)') : s('swing', 'Sala en transición', 'Los imitadores se mudaron a Harrah\'s en febrero de 2009.'),
    th: { wall: 0xb0402a, trim: 0x1a2a5a, carpet: ['#6a1018', '#d0a030', '#1a2a5a'], pat: 'asia', ceil: 'vigas', col: 'rojo', center: 'autos', glow: 0xffa070 } },
  harrahs: { n: "Harrah's", o: 1973, d: 'Carnaval permanente: máscaras, bufones y bar al aire libre.', f: ['Fue el Holiday Casino, con forma de barco de río, y tomó este nombre en 1992.'],
    show: y => y <= 2006 ? s('swing', 'Clint Holmes (ene 2000 – sep 2006) y Mac King') : s('ilusion', 'Mac King, comedia y magia (desde ene 2000)'),
    th: { wall: 0x7a4a9a, trim: 0xd0a030, carpet: ['#3f1a5a', '#d9a62a', '#1f7a4a'], pat: 'rombo', ceil: 'foco', col: 'neon', center: 'mascara', glow: 0xe0b0ff } },
  venetian: { n: 'The Venetian', o: 1999, d: 'Venecia con canales limpios y gondoleros que cantan.', f: ['En octubre de 2001 abrieron aquí dos museos Guggenheim. El grande solo tuvo una exposición: motocicletas.', 'El Palazzo, la torre de junto, abrió su casino el 30 de diciembre de 2007.'],
    show: y => y <= 2005 ? s('seda', 'Museos Guggenheim y conciertos') : s('diva', 'Phantom: The Las Vegas Spectacular (desde jun 2006)', 'También llegó Blue Man Group en octubre de 2005.'),
    th: { wall: 0xe0c090, trim: 0x7a3a2a, carpet: ['#5a1a1a', '#cfa04a', '#24476a'], pat: 'medalla', ceil: 'cielo', col: 'romano', center: 'canal', glow: 0xffe0b0 } },
  wynn: { n: y => y <= 2001 ? 'Desert Inn' : 'Wynn Las Vegas', o: y => y <= 2001 ? 1950 : 2005, open: y => y === 2000 || y >= 2005, d: y => y <= 2001 ? 'La casa de Sinatra y Howard Hughes, en su despedida.' : 'Torre curva color bronce, escondida tras una montaña con cascadas.',
    f: ['El Desert Inn cerró el 28 de agosto de 2000. Sus torres cayeron en octubre de 2001 y noviembre de 2004.', 'El Wynn abrió a las 12:01 de la madrugada del 28 de abril de 2005.'],
    show: y => y <= 2001 ? s('swing', 'Crystal Room: crooners y big band') : s('agua', 'Le Rêve (desde 2005)'),
    th: { wall: 0xf0dcc0, trim: 0x8a2a1a, carpet: ['#a02a1a', '#e8b05a', '#3a6a4a'], pat: 'flor', ceil: 'vitral', col: 'deco', center: 'jardin', glow: 0xffd8a8 } },
  encore: { n: 'Encore', o: 2008, open: y => y >= 2009, d: 'El hermano menor del Wynn: mariposas, rojo y luz de día.', f: ['Abrió el 22 de diciembre de 2008, en plena crisis.'],
    show: () => s('swing', 'Danny Gans (feb – may 2009)'),
    th: { wall: 0xf4e2c8, trim: 0xb01a1a, carpet: ['#8a1212', '#e0a040', '#f0d8b0'], pat: 'mariposa', ceil: 'vitral', col: 'deco', center: 'jardin', glow: 0xffd0a0 } },
  riviera: { n: 'Riviera', o: 1955, d: 'Fachada de espejos y neón que parpadea como tragamonedas gigante.', f: ['Splash estuvo de junio de 1985 a septiembre de 2006.'],
    show: y => y <= 2006 ? s('plumas', 'Splash (1985 – 2006) y An Evening at La Cage') : s('plumas', 'Crazy Girls y La Cage (hasta feb 2009)'),
    th: { wall: 0x8a3a6a, trim: 0xe0c040, carpet: ['#4a0f3a', '#d0a02a', '#c02a5a'], pat: 'estrella', ceil: 'espejo', col: 'neon', center: 'estrella', glow: 0xffa0e0 } },
  sahara: { n: 'Sahara', o: 1952, d: 'Camellos, domo marroquí y montaña rusa atravesando el letrero.', f: ['La montaña rusa Speed abrió el 28 de abril de 2000.', 'Era la terminal norte del monorriel.'],
    show: () => s('swing', 'Tributos a los cincuenta'),
    th: { wall: 0xe0b878, trim: 0x8a3a1a, carpet: ['#6a2a10', '#e0a83a', '#1a5a5a'], pat: 'arabe', ceil: 'vitral', col: 'arabe', center: 'camello', glow: 0xffc880 } }
};
/* oeste x<0, este x>0. z más negativo = más al norte */
/* id, lado, z real en metros desde el letrero de bienvenida, ancho del módulo, escala (altura real / altura del módulo) */
LV.LOTS = [
  ['mandalay', -1, -1055, 100, 1.95], ['luxor', -1, -1498, 112, 1.75], ['excalibur', -1, -1865, 92, 1.5], ['nyny', -1, -2246, 88, 1.6], ['montecarlo', -1, -2508, 66, 1.9], ['boardwalk', -1, -2686, 44, 1.5, y => y <= 2005 ? 'a' : 'o' + y],
  ['bellagio', -1, -3400, 150, 1.7, y => y >= 2005 ? 'b' : 'a'], ['caesars', -1, -3830, 116, 1.45, y => y >= 2003 ? 'c' : 'a'], ['mirage', -1, -4350, 92, 1.7, y => y === 2008 ? 'x' : y > 2008 ? 'b' : 'a'], ['ti', -1, -4740, 80, 1.8, y => y >= 2004 ? 's' : y === 2003 ? 'q' : 'p'],
  ['fashion', -1, -5050, 62, 2.2, y => y >= 2003 ? 'n' : 'a'], ['frontier', -1, -5330, 58, 1.35, y => y <= 2007 ? 'a' : 'v'], ['stardust', -1, -5716, 84, 1.6, y => y <= 2006 ? 'a' : 'o' + y], ['circus', -1, -6050, 84, 1.7], ['strat', -1, -7260, 84, 1.577, y => y <= 2003 ? 'a' : 'b'],
  ['tropicana', 1, -1942, 76, 1.5], ['mgm', 1, -2253, 104, 1.43], ['aladdin', 1, -3075, 74, 1.9, y => y >= 2007 ? 'ph' : 'al'], ['paris', 1, -3386, 66, 1.875], ['ballys', 1, -3552, 58, 1.6],
  ['barbary', 1, -3690, 34, 1.35, y => y >= 2007 ? 'b' : 'a'], ['flamingo', 1, -3800, 58, 1.7], ['imperial', 1, -3970, 38, 1.4], ['harrahs', 1, -4129, 58, 1.9], ['venetian', 1, -4373, 98, 1.6, y => y >= 2008 ? 'p' : y >= 2005 ? 'o' : 'a'],
  ['wynn', 1, -5100, 96, 1.7, y => y <= 2000 ? 'di' : y <= 2001 ? 'dc' : y <= 2004 ? 'o' + y : 'w'], ['encore', 1, -5292, 56, 1.7, y => y >= 2009 ? 'e' : y >= 2006 ? 'o' + y : 'v'], ['riviera', 1, -5828, 72, 1.5], ['fontaine', 1, -6160, 46, 1.6, y => y >= 2007 ? 'o' + y : 'v'], ['sahara', 1, -6716, 76, 1.6]
].map(([id, side, z, w, s, variant]) => ({ id, side, z, w, s, variant: variant || (() => 'a') }));
LV.CROSS = [[-2065, 'Tropicana Ave'], [-3000, 'Harmon Ave'], [-3652, 'Flamingo Rd'], [-4906, 'Spring Mountain Rd'], [-6904, 'Sahara Ave']];
LV.CROSS.splice(1, 1); LV.END = -7420;
/* rellenos entre hoteles: jardines, estacionamientos, plazas y moteles de verdad había por todos lados */
LV.FILL = (() => { const out = []; for (const side of [-1, 1]) { const busy = LV.LOTS.filter(l => l.side === side).map(l => [l.z - l.w * l.s / 2, l.z + l.w * l.s / 2]).concat(LV.CROSS.map(c => [c[0] - 12, c[0] + 12])).sort((a, b) => b[1] - a[1]); let z = 10, i = 0; for (const [lo, hi] of [...busy, [LV.END - 50, LV.END]]) { let gap = z - hi; if (gap > 14) { const n = Math.max(1, Math.round(gap / 92)), w = gap / n; for (let q = 0; q < n; q++) { const zc = z - w * (q + .5); out.push({ id: 'f' + side + '_' + i++, side, z: zc, w, s: 1, fill: true }); } } z = Math.min(z, lo); } } return out; })();
LV.val = (v, y) => typeof v === 'function' ? v(y) : v;
LV.isOpen = (id, y) => { const c = LV.CASINOS[id]; if (!c) return false; if (c.open) return c.open(y); return LV.val(c.o, y) <= y && !(c.end && y > c.end); };
/* datos sueltos que salen al caminar */
LV.FACTS = [
  ['2003 en adelante', 'El lema "Lo que pasa aquí, se queda aquí" salió en 2003. Una alternativa rechazada era "Vegas: que quede entre nosotros".'],
  ['Letrero de bienvenida', 'Entró al Registro Nacional de Lugares Históricos el 1 de mayo de 2009, a los 50 años.'],
  ['Tragamonedas', 'Nevada aprobó el sistema de boletos en 2000. Adiós a las cubetas de monedas y a los dedos negros.'],
  ['Fashion Show', 'La "Nube" del centro comercial mide 479 pies de largo.'],
  ['Monorriel', 'Son 3.9 millas y siete estaciones, del MGM Grand al Sahara. Abrió el 15 de julio de 2004.']
];
}
