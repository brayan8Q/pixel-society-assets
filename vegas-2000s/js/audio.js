'use strict';
/* Sonido. Todo se sintetiza aquí mismo: no hay archivos ni grabaciones de nadie.
   El contexto de audio solo se crea desde un clic (LV.play), como piden los navegadores. */
(() => {
const R = Math.random, r2 = (a, b) => a + R() * (b - a), DO = [523.25, 659.25, 783.99, 1046.5, 1318.5, 1568];

/* kit(ctx, salida) devuelve los efectos; cada uno recibe la hora en que suena.
   Va aparte para poder probarlo con un contexto sin bocinas. */
const kit = (ctx, out) => {
  const sr = ctx.sampleRate, nb = ctx.createBuffer(1, sr, sr), d = nb.getChannelData(0); for (let i = 0; i < sr; i++) d[i] = R() * 2 - 1;
  const env = (g, t, a, pico, dur) => { g.gain.setValueAtTime(.0001, t); g.gain.linearRampToValueAtTime(pico, t + a); g.gain.exponentialRampToValueAtTime(.0001, t + dur); };
  const ruido = (t, f0, f1, q, pico, dur, a = .004, tipo = 'bandpass') => { const s = ctx.createBufferSource(), f = ctx.createBiquadFilter(), g = ctx.createGain(); s.buffer = nb; f.type = tipo; f.Q.value = q; f.frequency.setValueAtTime(f0, t); f.frequency.exponentialRampToValueAtTime(f1, t + dur); env(g, t, a, pico, dur); s.connect(f); f.connect(g); g.connect(out); s.start(t, R() * .6); s.stop(t + dur + .03); };
  const tono = (t, f, pico, dur, tipo = 'sine', a = .002, f1 = 0, dest = out) => { const o = ctx.createOscillator(), g = ctx.createGain(); o.type = tipo; o.frequency.setValueAtTime(f, t); if (f1) o.frequency.exponentialRampToValueAtTime(f1, t + dur); env(g, t, a, pico, dur); o.connect(g); g.connect(dest); o.start(t); o.stop(t + dur + .03); };
  const fx = {
    carta: t => { ruido(t, 3400, 1500, .8, .5, .11, .014); ruido(t + .095, 900, 480, 1.3, .3, .045, .002); },
    voltea: t => { ruido(t, 2200, 3800, 1, .4, .07, .012); ruido(t + .075, 1000, 560, 1.4, .34, .045, .002); },
    ficha: t => { const f = r2(2300, 2750); tono(t, f, .16, .05, 'triangle', .001); tono(t, f * 1.63, .07, .032, 'sine', .001); ruido(t, 5200, 3000, 1, .22, .02, .001); },
    fichas: t => { const n = 4 + (R() * 3 | 0); for (let i = 0; i < n; i++) fx.ficha(t + i * .052 + r2(0, .014)); },
    gana: t => { tono(t, 1046.5, .11, .5); tono(t + .09, 1568, .1, .62); },
    bj: t => { [1046.5, 1318.5, 1568, 2093].forEach((f, i) => tono(t + i * .085, f, .1, .5 + i * .06)); },
    pierde: t => { tono(t, 196, .14, .32, 'sine', .012, 128); },
    silla: t => { ruido(t, 320, 120, .7, .5, .17, .02); },
    bola: t => { const f = r2(3300, 4100); tono(t, f, .045, .05, 'triangle', .001); ruido(t, 6200, 3600, 1, .16, .014, .001); },
    /* de fondo: la tragamonedas que canta en do mayor y, a veces, monedas cayendo en la charola */
    slot: (t, v = 1) => { const f = ctx.createBiquadFilter(), n = 3 + (R() * 4 | 0), paso = r2(.065, .11); f.type = 'lowpass'; f.frequency.value = 2600; f.connect(out); let k = R() * 3 | 0; for (let i = 0; i < n; i++) { tono(t + i * paso, DO[k % DO.length], .02 * v, paso * 1.8, 'square', .004, 0, f); k += R() < .7 ? 1 : 2; } },
    monedas: (t, v = 1) => { const n = 6 + (R() * 9 | 0); for (let i = 0; i < n; i++) { const u = t + i * r2(.07, .1); tono(u, r2(4300, 6400), .022 * v, .09, 'sine', .001); ruido(u, 7000, 4000, 2, .03 * v, .03, .001); } } };
  return fx;
};

let ctx = null, master = null, fx = null, mudo = false, sala = null, calle = null, lugar = null, reloj = 0;
const cama = (tipo, f, q) => { const s = ctx.createBufferSource(), b = ctx.createBuffer(1, ctx.sampleRate * 3, ctx.sampleRate), d = b.getChannelData(0), fl = ctx.createBiquadFilter(), g = ctx.createGain(); for (let i = 0; i < d.length; i++) d[i] = R() * 2 - 1; s.buffer = b; s.loop = true; fl.type = tipo; fl.frequency.value = f; fl.Q.value = q; g.gain.value = 0; s.connect(fl); fl.connect(g); g.connect(master); s.start(); return g; };
const dentro = () => lugar === null ? !!(LV.world && LV.world.casino) : lugar;
const tic = () => { if (!ctx || ctx.state !== 'running' || mudo) return; const t = ctx.currentTime, en = dentro(), y = LV.ui && LV.ui.year || 2003;
  sala.gain.setTargetAtTime(en ? .045 + R() * .012 : 0, t, .8); calle.gain.setTargetAtTime(en ? 0 : .09, t, .8); if (!en) return;
  if (R() < .55) fx.slot(t + r2(0, .4), r2(.4, 1)); if (R() < (y <= 2001 ? .08 : y <= 2004 ? .045 : .012)) fx.monedas(t + r2(0, .4), r2(.5, 1)); };

LV.audio = {
  kit,
  start() { if (!ctx) { const AC = window.AudioContext || window.webkitAudioContext; if (!AC) return; try { ctx = new AC(); } catch (e) { ctx = null; return; } master = ctx.createGain(); mudo = !!(LV.ui && LV.ui.store && LV.ui.store.mute); master.gain.value = mudo ? 0 : .9; master.connect(ctx.destination); fx = kit(ctx, master); sala = cama('bandpass', 420, .5); calle = cama('lowpass', 210, .4); document.addEventListener('visibilitychange', () => { if (ctx) document.hidden ? ctx.suspend() : ctx.resume(); }); } if (ctx.state === 'suspended') ctx.resume(); },
  /* el motor avisa dónde estás y llama a update en cada cuadro */
  room() { lugar = true; }, street() { lugar = false; },
  update(dt) { reloj += dt; if (reloj > .45) { reloj = 0; tic(); } },
  mute(m) { mudo = !!m; if (master) master.gain.setTargetAtTime(mudo ? 0 : .9, ctx.currentTime, .05); },
  fx(n, v) { if (!ctx || mudo || ctx.state !== 'running' || !fx[n]) return; fx[n](ctx.currentTime + .005, v); } };
})();
