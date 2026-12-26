'use strict';
/* Juegos de mesa con fichas de mentira: aquí no se compra ni se cobra nada.
   El dealer es un bot sin modelo de lenguaje y sin costo por uso: las reglas van en código y su plática sale de lo que
   pasa en la mesa y de lo que recuerda de ti (visitas, racha, apuesta, si juegas «por el libro»). */
{
const LV = window.LV, el = (t, c, h) => { const e = document.createElement(t); if (c) e.className = c; if (h !== undefined) e.textContent = h; return e; };
const J = () => { const s = LV.ui.store || (LV.ui.store = {}); return s.j || (s.j = { f: 1000, manos: 0, gan: 0, vis: 0, racha: 0, ult: 0 }); }, guarda = () => { try { LV.ui.save && LV.ui.save(); } catch (e) { /* sin almacenamiento */ } };
const css = document.createElement('style'); css.textContent = `.juego .g h2{margin-bottom:0}.bot{display:flex;gap:12px;align-items:flex-start}.bot i{flex:none;width:46px;height:46px;border-radius:50%;background:var(--tinta);color:var(--foco);font:400 24px Righteous,sans-serif;display:grid;place-items:center;font-style:normal}.bot p{margin:0;background:#fff;border:2px solid var(--linea);border-radius:4px 14px 14px 14px;padding:8px 12px;min-height:46px;font-size:18px;flex:1}.bot b{display:block;font-size:14px;letter-spacing:.6px;text-transform:uppercase;color:var(--agua)}
.fieltro{background:#0f5a40;border:3px solid #6d3d18;border-radius:14px;padding:12px 14px;color:#fff6e6;display:grid;gap:10px}.fieltro small{font-size:14px;letter-spacing:.8px;text-transform:uppercase;opacity:.85}.mano{display:flex;gap:6px;min-height:66px;flex-wrap:wrap;align-items:center}.mano em{font-style:normal;font:400 22px Righteous,sans-serif;margin-left:8px}
.carta{width:46px;height:64px;border-radius:6px;background:#fff;color:#1c1218;display:grid;place-items:center;font:700 22px/1 "Barlow Condensed",sans-serif;box-shadow:0 2px 0 #0006}.carta.r{color:#c8102e}.carta.t{background:repeating-linear-gradient(45deg,#c8102e 0 6px,#8d0a20 6px 12px);color:transparent}.carta span{font-size:18px}
.juego .fast{margin:0;align-items:center}.juego .fast button:disabled{opacity:.4;cursor:default}.juego .go{margin-top:0}.cuenta{display:flex;justify-content:space-between;gap:12px;flex-wrap:wrap;font-size:18px}.cuenta b{font:400 22px Righteous,sans-serif;color:var(--rojo)}.nota{font-size:14px;color:#6a4a50;margin:0}
@media (prefers-reduced-motion:no-preference){.carta{animation:cae .22s ease-out}@keyframes cae{from{transform:translateY(-10px);opacity:0}}}`; document.head.append(css);

/* --- blackjack: seis barajas, la casa se planta en 17, el blackjack paga 3 a 2, se dobla con dos cartas --- */
const PAL = ['♠', '♥', '♦', '♣'], NOM = ['A', '2', '3', '4', '5', '6', '7', '8', '9', '10', 'J', 'Q', 'K'];
const baraja = () => { const m = []; for (let d = 0; d < 6; d++) for (let p = 0; p < 4; p++) for (let n = 0; n < 13; n++) m.push({ n, p }); for (let i = m.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [m[i], m[j]] = [m[j], m[i]]; } return m; };
const pts = c => c.n === 0 ? 11 : Math.min(10, c.n + 1), val = m => { let t = 0, a = 0; for (const c of m) { t += pts(c); if (c.n === 0) a++; } while (t > 21 && a) { t -= 10; a--; } return { t, suave: a > 0 }; };
/* estrategia básica sin separar pares: lo que «dice el libro» */
const libro = (m, c) => { const { t, suave } = val(m), d = pts(c), dos = m.length === 2, D = (ok, si) => ok && dos ? 'doblar' : si;
  if (suave) return t >= 19 ? 'plantar' : t === 18 ? (d >= 3 && d <= 6 ? D(true, 'plantar') : d <= 8 ? 'plantar' : 'pedir') : t === 17 ? D(d >= 3 && d <= 6, 'pedir') : t >= 15 ? D(d >= 4 && d <= 6, 'pedir') : D(d >= 5 && d <= 6, 'pedir');
  return t >= 17 ? 'plantar' : t >= 13 ? (d <= 6 ? 'plantar' : 'pedir') : t === 12 ? (d >= 4 && d <= 6 ? 'plantar' : 'pedir') : t === 11 ? D(d <= 10, 'pedir') : t === 10 ? D(d <= 9, 'pedir') : t === 9 ? D(d >= 3 && d <= 6, 'pedir') : 'pedir'; };
const VERBO = { pedir: 'pedir', plantar: 'plantarse', doblar: 'doblar' };

/* --- el dealer: quién es y qué dice --- */
const GENTE = ['Rosa', 'Marvin', 'Lupita', 'Earl', 'Denise', 'Chuy', 'Wanda', 'Héctor'];
const CHISME = { 2000: 'Dicen que el Aladdin nuevo abre el 18 de agosto.', 2001: 'El Desert Inn ya cerró; ahí va a ir algo grande.', 2002: 'Enfrente del Caesars están levantando un teatro redondo.', 2003: 'El Colosseum abrió en marzo. ¿Ya fuiste?', 2004: 'El monorriel abre el 15 de julio; a ver si ahora sí.', 2005: 'El Wynn abrió el 28 de abril. Todo mundo fue a verlo.', 2006: 'Dicen que el Aladdin va a cambiar de nombre.', 2007: 'El Aladdin ya es Planet Hollywood desde abril.', 2008: 'El Palazzo abrió en enero, pegado al Venetian.', 2009: 'El Encore abrió en diciembre. La calle no para.' };
const uno = (a, k, M) => { let i = Math.floor(Math.random() * a.length); if (a.length > 1 && M[k] === i) i = (i + 1) % a.length; M[k] = i; return a[i]; };
const Dealer = (id, year) => { const s = [...(id || 'x')].reduce((a, c) => a + c.charCodeAt(0), 0) + year, n = GENTE[s % GENTE.length], M = {}, T = (k, a) => uno(a, k, M);
  return { n, saluda(j) { const h = { dia: 'Buenos días', atardecer: 'Buenas tardes', noche: 'Buenas noches' }[LV.ui.hour] || 'Bienvenido', extra = id === 'imperial' && year >= 2003 ? ' Aquí repartimos disfrazados de famosos desde julio de 2003.' : ' ' + (CHISME[year] || '');
      return j.vis > 1 && j.ult ? `¡Mira quién volvió! La última vez te levantaste con ${j.ult} fichas.${extra}` : `${h}. Soy ${n}. La mínima es de 5 y el blackjack paga tres a dos.${extra}`; },
    dice(ev, x) { const j = J(); let s = ({
        apuesta: () => x.ap >= 100 ? T('ap1', ['Cien por mano. Vienes fuerte.', 'Fichas negras a la mesa. Suerte.']) : T('ap0', ['Cartas van.', 'Repartiendo.', 'Suerte en esta.']),
        corto: () => `No te alcanza para esa apuesta: te quedan ${j.f}. En la caja del fondo te dan más fichas, la casa invita.`,
        bj: () => T('bj', ['¡Blackjack! Tres a dos, como debe ser.', '¡Blackjack! Así da gusto pagar.']), bjd: () => T('bjd', ['Blackjack de la casa. Así es esto.', 'As y figura para mí. Lo siento.']), bjx: () => 'Blackjack los dos: empate, tu apuesta regresa.',
        pasa: () => T('pasa', [`Te pasaste con ${x.t}.`, `${x.t}. Se fue esa mano.`]), dpasa: () => T('dpasa', [`Me pasé con ${x.td}. Pagando.`, `${x.td}, me pasé. Esta es tuya.`]),
        gana: () => T('gana', [`Ganas con ${x.t} contra mi ${x.td}.`, `${x.t} le gana a ${x.td}. Pagando.`]), pierde: () => T('pierde', [`Mi ${x.td} contra tu ${x.t}. Gana la casa.`, `${x.td} para la casa. Ni modo.`]), empate: () => `Empate en ${x.t}: tu apuesta regresa.`,
        turno: () => x.t === 21 ? 'Veintiuno. Te planto yo.' : T('turno', [`Tienes ${x.t}${x.suave ? ' suave' : ''}. ¿Pides o te plantas?`, `${x.t}${x.suave ? ' suave' : ''} contra mi ${x.c}. Tú dices.`]),
        consejo: () => `Con ${x.t}${x.suave ? ' suave' : ''} contra mi ${x.c} el libro dice ${VERBO[x.libro]}. Tú mandas.`, valiente: () => 'Pedir con eso duele, pero es lo que dice el libro.'
      }[ev] || (() => ''))();
      if (x && x.fin) { if (j.racha >= 3) s += ' ' + T('r1', [`Llevas ${j.racha} seguidas; la mesa está caliente.`, `${j.racha} al hilo. No te me vayas.`]); else if (j.racha <= -3) s += ' ' + T('r0', [`Van ${-j.racha} en contra. Si quieres baja la apuesta, aquí nadie te corre.`, 'Mala racha. Respira; las cartas cambian.']); if (j.f < 5) s += ' Te quedaste sin fichas: pasa a la caja del fondo, la casa invita.'; }
      return s; } }; };

/* --- una mesa: estado y jugadas. No toca la pantalla, para poder probarla sola --- */
const Mesa = (id, year) => { const D = Dealer(id, year), E = { d: [], p: [], ap: 25, fase: 'apuesta', txt: '', oculta: true, desv: 0 }; let mazo = baraja(), puesto = 0;
  const saca = () => { if (mazo.length < 60) mazo = baraja(); return mazo.pop(); }, j = J();
  const cierra = (ev, pago) => { j.f += pago; j.manos++; const g = pago > puesto ? 1 : pago < puesto ? -1 : 0; if (g > 0) j.gan++; j.racha = g === 0 ? j.racha : g > 0 ? Math.max(1, j.racha + 1) : Math.min(-1, j.racha - 1); j.ult = j.f; E.fase = 'fin'; E.oculta = false; E.res = g; E.txt = D.dice(ev, { t: val(E.p).t, td: val(E.d).t, fin: 1 }); guarda(); };
  const casa = () => { E.oculta = false; while (val(E.d).t < 17) E.d.push(saca()); const a = val(E.p).t, b = val(E.d).t; if (b > 21) cierra('dpasa', puesto * 2); else if (a > b) cierra('gana', puesto * 2); else if (a < b) cierra('pierde', 0); else cierra('empate', puesto); };
  const nota = hizo => { const L = libro(E.p, E.d[0]), v = val(E.p); E.aviso = ''; if (hizo !== L && !(L === 'doblar' && hizo === 'pedir')) { E.desv++; if (E.desv === 1 || E.desv % 3 === 0) E.aviso = D.dice('consejo', { ...v, c: NOM[E.d[0].n], libro: L }); } else if (hizo === 'pedir' && !v.suave && v.t >= 15) E.aviso = D.dice('valiente'); };
  E.dealer = D; E.txt = D.saluda(j);
  E.repartir = ap => { if (E.fase === 'jugador') return E; E.ap = ap || E.ap; if (j.f < E.ap) { E.txt = D.dice('corto'); return E; } j.f -= E.ap; puesto = E.ap; E.p = [saca(), saca()]; E.d = [saca(), saca()]; E.oculta = true; E.res = null; E.aviso = ''; const a = val(E.p).t === 21, b = val(E.d).t === 21;
    if (a && b) cierra('bjx', puesto); else if (a) cierra('bj', puesto * 2.5); else if (b) cierra('bjd', 0); else { E.fase = 'jugador'; E.txt = D.dice('apuesta', { ap: E.ap }) + ' ' + D.dice('turno', { ...val(E.p), c: NOM[E.d[0].n] }); } return E; };
  E.pedir = () => { if (E.fase !== 'jugador') return E; nota('pedir'); E.p.push(saca()); const v = val(E.p); if (v.t > 21) cierra('pasa', 0); else if (v.t === 21) casa(); else E.txt = (E.aviso ? E.aviso + ' ' : '') + D.dice('turno', { ...v, c: NOM[E.d[0].n] }); if (E.fase === 'fin' && E.aviso) E.txt = E.aviso + ' ' + E.txt; return E; };
  E.plantar = () => { if (E.fase !== 'jugador') return E; nota('plantar'); casa(); if (E.aviso) E.txt = E.aviso + ' ' + E.txt; return E; };
  E.puedeDoblar = () => E.fase === 'jugador' && E.p.length === 2 && j.f >= E.ap;
  E.doblar = () => { if (!E.puedeDoblar()) return E; nota('doblar'); j.f -= E.ap; puesto += E.ap; E.p.push(saca()); if (val(E.p).t > 21) cierra('pasa', 0); else casa(); if (E.aviso) E.txt = E.aviso + ' ' + E.txt; return E; };
  E.libro = () => E.fase === 'jugador' ? libro(E.p, E.d[0]) : null; E.puesto = () => puesto; return E; };
LV.bj = { Mesa, val, libro, J };

/* --- la mesa en pantalla --- */
const carta = (c, tapada) => { const e = el('div', 'carta' + (tapada ? ' t' : c.p === 1 || c.p === 2 ? ' r' : '')); if (!tapada) { e.append(NOM[c.n], el('span', '', PAL[c.p])); e.setAttribute('aria-label', NOM[c.n] + ' de ' + ['picas', 'corazones', 'diamantes', 'tréboles'][c.p]); } else e.setAttribute('aria-label', 'carta tapada'); return e; };
const blackjack = () => { const w = LV.world || {}, year = LV.ui.year || 2003, j = J(); j.vis++; const M = Mesa(w.id, year), n = el('div', 'card g'), bot = el('div', 'bot'), cara = el('i', '', M.dealer.n[0]), dice = el('p'), fie = el('div', 'fieltro'), md = el('div', 'mano'), mp = el('div', 'mano'), ctl = el('div', 'fast'), aps = el('div', 'fast'), cta = el('div', 'cuenta');
  dice.setAttribute('aria-live', 'polite'); bot.append(cara, dice); fie.append(el('small', '', 'La casa'), md, el('small', '', 'Tú'), mp);
  const B = (t, c, f) => { const b = el('button', c, t); b.onclick = () => { f(); pinta(); }; return b; }, bR = B('Repartir', 'go', () => M.repartir()), bP = B('Pedir carta', 'chip', () => M.pedir()), bS = B('Plantarme', 'chip', () => M.plantar()), bD = B('Doblar', 'chip', () => M.doblar());
  const bA = [5, 25, 100].map(v => { const b = el('button', 'chip', 'Apostar ' + v); b.onclick = () => { if (M.fase !== 'jugador') { M.ap = v; pinta(); } }; b.dataset.v = v; return b; });
  const pinta = () => { const jug = M.fase === 'jugador', vp = val(M.p), vd = val(M.d); dice.replaceChildren(el('b', '', M.dealer.n + ', dealer'), M.txt);
    md.replaceChildren(...M.d.map((c, i) => carta(c, M.oculta && i === 1)), ...(M.d.length ? [el('em', '', M.oculta ? String(pts(M.d[0])) : String(vd.t))] : [el('em', '', '—')])); mp.replaceChildren(...M.p.map(c => carta(c)), ...(M.p.length ? [el('em', '', vp.t + (vp.suave && vp.t < 21 ? ' suave' : ''))] : [el('em', '', '—')]));
    bR.disabled = jug; bR.textContent = M.fase === 'fin' ? 'Otra mano' : 'Repartir'; bP.disabled = bS.disabled = !jug; bD.disabled = !M.puedeDoblar(); bA.forEach(b => { b.setAttribute('aria-pressed', +b.dataset.v === M.ap); b.disabled = jug; });
    const tf = el('span', '', 'Tus fichas: '); tf.append(el('b', '', String(j.f))); cta.replaceChildren(tf, el('span', '', jug ? 'En juego: ' + M.puesto() : M.fase === 'fin' ? (M.res > 0 ? 'Ganaste esta mano' : M.res < 0 ? 'Perdiste esta mano' : 'Empate') : 'Apuesta: ' + M.ap)); };
  aps.append(...bA); ctl.append(bR, bP, bS, bD); n.append(el('h2', '', 'Blackjack'), bot, fie, aps, ctl, cta, el('p', 'nota', 'Fichas de mentira: no se compran ni se cobran. La casa se planta en 17; el blackjack paga 3 a 2.')); pinta(); LV.ui.open(n, 'juego'); guarda(); };

const caja = () => { const j = J(), n = el('div', 'card'), p = el('p'); n.append(el('h2', '', 'La caja'), p); if (j.f < 500) { j.f = 1000; guarda(); p.textContent = 'La casa invita: aquí tienes para completar 1,000 fichas. Son de mentira; no se compran ni se cobran.'; } else p.textContent = `Traes ${j.f} fichas. Cuando te queden menos de 500, aquí te completamos 1,000 sin costo.`; LV.ui.open(n); };
LV.game = k => k === 'blackjack' ? blackjack() : k === 'caja' ? caja() : LV.ui.card({ tragamonedas: 'Tragamonedas', poquer: 'Videopóquer', ruleta: 'Ruleta' }[k] || 'Juego', 'Este juego abre pronto. Por ahora la mesa que ya reparte es la de blackjack; tus fichas las pides en la caja del fondo.');
}
