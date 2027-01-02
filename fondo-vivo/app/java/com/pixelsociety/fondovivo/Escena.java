package com.pixelsociety.fondovivo;

import java.util.ArrayList;
import java.util.List;

/**
 * La escena completa: azotea frente a una ciudad de neon, dibujada en 240x520 pixeles.
 *
 * Todo el movimiento depende solo de t y de la duracion del ciclo, con frecuencias ajustadas a vueltas
 * completas, asi que el cuadro en t=0 y el cuadro en t=ciclo son identicos (loop sin corte).
 */
final class Escena {
    static final int W = 240, H = 520;
    /** Linea donde la ciudad toca el agua. */
    private static final int ORILLA = 372;
    /** Borde de arriba del barandal de la azotea. */
    private static final int BARDA = 436;
    private static final int PISO = 470;

    private static final int ROSA = 0xff4fa3, CIAN = 0x38e8ff, AMBAR = 0xffc45a, MORADO = 0xa066ff, VERDE = 0x5dffa0;

    final Lienzo out = new Lienzo(W, H);
    private final Paleta pal = new Paleta();
    private final Lienzo fondo = new Lienzo(W, H);
    private final Lienzo ciudad = new Lienzo(W, H);
    private final Lienzo frente = new Lienzo(W, H);
    private final List<int[]> ventanas = new ArrayList<int[]>();
    private final List<int[]> faros = new ArrayList<int[]>();
    private final Nube[] nubes = new Nube[11];

    private double t, ciclo;
    /** Segundos sin dar la vuelta, para medir cuanto hace de un toque. */
    private double corrido;
    /** Texto HH:MM para la pantalla del edificio; null = solo tragamonedas. */
    String reloj;
    /** Toques recientes: {x, y, segundo en que paso}. Los cohetes salen de aqui. */
    private final double[][] toques = new double[6][];
    /** Segundo del ultimo toque: el gato voltea a ver. */
    private double ultimoToque = -99;

    Escena() {
        for (int i = 0; i < nubes.length; i++) nubes[i] = new Nube(i);
    }

    /** Registra un toque en coordenadas de la escena: sale un cohete y el gato voltea. */
    void toca(double x, double y, double segundo) {
        System.arraycopy(toques, 0, toques, 1, toques.length - 1);
        toques[0] = new double[]{x, y, segundo};
        ultimoToque = segundo;
    }

    // ---------------------------------------------------------------- tiempo

    /** Vueltas completas por ciclo mas cercanas a una frecuencia en Hz. */
    private double vueltas(double hz) {
        return Math.max(1, Math.round(hz * ciclo));
    }

    private double onda(double hz, double fase) {
        return Math.sin(2 * Math.PI * (vueltas(hz) * t / ciclo + fase));
    }

    /** Avance 0..1 que se repite a la frecuencia dada. */
    private double paso(double hz, double fase) {
        double v = vueltas(hz) * t / ciclo + fase;
        return v - Math.floor(v);
    }

    /** Numero de repeticion, estable al dar la vuelta el ciclo. */
    private int cuenta(double hz, double fase) {
        int n = (int) vueltas(hz);
        return (((int) Math.floor(n * t / ciclo + fase)) % n + n) % n;
    }

    // ---------------------------------------------------------------- cuadro

    /**
     * @param t     segundos
     * @param ciclo duracion del loop en segundos
     * @param hora  hora del dia 0..24
     */
    void dibuja(double t, double ciclo, double hora) {
        this.corrido = t;
        this.t = t % ciclo;
        this.ciclo = ciclo;
        if (Math.abs(hora - pal.hora) > 0.01) {
            pal.pon(hora);
            preparaFondo();
            preparaCiudad();
            preparaFrente();
        }
        System.arraycopy(fondo.px, 0, out.px, 0, out.px.length);
        estrellas();
        astros();
        estrellaFugaz();
        for (int i = 0; i < nubes.length; i++) pintaNube(nubes[i]);
        avion();
        reflectores();
        out.pega(ciudad);
        vidaDeCiudad();
        cohetes();
        agua();
        fuentes();
        out.pega(frente);
        vidaDeAzotea();
    }

    // ---------------------------------------------------------------- cielo

    private void preparaFondo() {
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) fondo.punto(x, y, pal.cieloEn(x, y));
        // Via lactea: ruido en diagonal, solo de noche
        if (pal.noche > .5) {
            double f = (pal.noche - .5) * 2;
            for (int y = 0; y < 270; y++) for (int x = 0; x < W; x++) {
                double eje = (x - 20) * .55 + (y - 210) * .83;
                double banda = Math.exp(-eje * eje / 1500);
                double n = ruido(x / 26.0, y / 17.0, 3) * .6 + ruido(x / 10.0, y / 8.0, 9) * .4;
                double v = banda * n * 1.5 * (1 - y / 300.0);
                int pasos = (int) Math.floor(v * 4 + Lienzo.bayer(x, y) - .35);
                if (pasos > 0) fondo.suma(x, y, pasos > 1 ? 0x8a62c8 : 0x5a46b0, .17 * pasos * f);
                if (v > .35 && Lienzo.azar(x, y, 71) > .985) fondo.suma(x, y, 0xb8b0ff, .5 * f);
            }
        }
    }

    private static double ruido(double x, double y, int s) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        double fx = x - ix, fy = y - iy;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double a = Lienzo.azar(ix, iy, s), b = Lienzo.azar(ix + 1, iy, s);
        double c = Lienzo.azar(ix, iy + 1, s), d = Lienzo.azar(ix + 1, iy + 1, s);
        return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy;
    }

    private void montana(int base, double alto, double ancho, int s, double lejos, int color) {
        int luz = pal.luz(color, lejos), sombra = Lienzo.mix(pal.luz(color, lejos), 0x120c30, .22);
        int prev = 0;
        for (int x = 0; x < W; x++) {
            double n = ruido(x / ancho, 0, s) * 2 - 1 + (ruido(x / (ancho / 3), 4, s) - .5) * .7
                    + (ruido(x / 4.0, 8, s) - .5) * .25;
            int cima = (int) (base - n * alto);
            boolean sube = x > 0 && cima < prev;
            prev = cima;
            for (int y = cima; y < ORILLA; y++) {
                double grieta = ruido((x + (y - cima) * (sube ? -.6 : .6)) / 5.0, y / 15.0, s + 40);
                int c = grieta + (Lienzo.bayer(x, y) - .5) * .25 > .5 ? luz : sombra;
                // bruma que sube desde la ciudad
                double b = (y - cima) / 60.0 + (Lienzo.bayer(x, y) - .5) * .2;
                c = Lienzo.mix(c, pal.cielo[5], Math.max(0, Math.min(.55, Math.floor(b * 6) / 6.0)));
                ciudad.punto(x, y, c);
            }
        }
    }

    private void estrellas() {
        if (pal.noche < .35) return;
        double f = (pal.noche - .35) / .65;
        for (int i = 0; i < 130; i++) {
            int x = (int) (Lienzo.azar(i, 1, 5) * W);
            double r = Lienzo.azar(i, 2, 5);
            int y = (int) (r * r * 62 + r * 190);
            double tam = Lienzo.azar(i, 3, 5);
            double b = .55 + .45 * onda(.12 + Lienzo.azar(i, 4, 5) * .7, Lienzo.azar(i, 5, 5));
            b = Math.ceil(b * 4) / 4 * f * (1 - y / 330.0);
            int c = Lienzo.azar(i, 6, 5) > .75 ? 0xffd9b0 : Lienzo.azar(i, 6, 5) > .4 ? 0xffffff : 0xb9d4ff;
            out.mezcla(x, y, c, b * (tam > .6 ? 1 : .55));
            if (tam > .93) {
                out.mezcla(x - 1, y, c, b * .45);
                out.mezcla(x + 1, y, c, b * .45);
                out.mezcla(x, y - 1, c, b * .45);
                out.mezcla(x, y + 1, c, b * .45);
                if (b > .6) {
                    out.mezcla(x - 2, y, c, b * .2);
                    out.mezcla(x + 2, y, c, b * .2);
                    out.mezcla(x, y - 2, c, b * .2);
                    out.mezcla(x, y + 2, c, b * .2);
                }
            }
        }
    }

    private void astros() {
        double h = pal.hora;
        if (h > 5.6 && h < 19.9) {
            double k = (h - 5.6) / 14.3;
            int cx = (int) (24 + k * 192), cy = (int) (318 - Math.sin(k * Math.PI) * 232);
            double bajo = Math.min(1, Math.max(0, (cy - 110) / 180.0));
            int c = Lienzo.mix(0xfff6c8, 0xff9a5a, bajo);
            out.brillo(cx, cy, 62, c, .3);
            out.brillo(cx, cy, 30, c, .35);
            disco(cx, cy, 13, c, Lienzo.mix(0xffffff, 0xffe08a, bajo));
        }
        if (pal.noche > .72) {
            int cx = 180, cy = 126;
            double f = Math.min(1, (pal.noche - .72) / .22);
            out.brillo(cx, cy, 66, 0x6a62d0, .30 * f * (1 + .06 * onda(.1, 0)));
            out.brillo(cx, cy, 33, 0xc8b8ff, .28 * f);
            for (int y = -17; y <= 17; y++) for (int x = -17; x <= 17; x++) {
                double d = Math.sqrt(x * x + y * y);
                if (d > 16.6) continue;
                double l = (x * .55 - y * .6) / 16.6 + .62 + (Lienzo.bayer(x + 32, y + 32) - .5) * .22;
                int c = l > .95 ? 0xfffbe8 : l > .5 ? 0xf3e8d0 : l > .12 ? 0xd2c3c4 : 0xa294b8;
                for (int q = 0; q < CRATER.length; q++) {
                    double dx = x - CRATER[q][0], dy = y - CRATER[q][1], r = CRATER[q][2];
                    double dd = Math.sqrt(dx * dx + dy * dy);
                    if (dd < r) c = dx - dy > r * .5 ? Lienzo.mix(c, 0xffffff, .25) : Lienzo.mix(c, 0x8a7ca8, .42);
                }
                out.mezcla(cx + x, cy + y, c, f);
            }
        }
    }

    private static final double[][] CRATER = {{-5, -5, 4.2}, {4, 3, 3.2}, {-3, 7, 2.6}, {7, -7, 2.3}, {-10, 2, 2.2}, {1, -11, 1.8}, {9, 7, 1.6}};

    private void disco(int cx, int cy, int r, int borde, int centro) {
        for (int y = -r; y <= r; y++) for (int x = -r; x <= r; x++) {
            double d = Math.sqrt(x * x + y * y);
            if (d <= r + .3) out.punto(cx + x, cy + y, d > r - 2 ? borde : centro);
        }
    }

    private void estrellaFugaz() {
        if (pal.noche < .8) return;
        double p = paso(1 / 7.5, .62);
        int n = cuenta(1 / 7.5, .62);
        if (p > .11) return;
        double k = p / .11;
        double x0 = 30 + Lienzo.azar(n, 7, 7) * 110, y0 = 60 + Lienzo.azar(n, 8, 7) * 90;
        for (int i = 0; i < 26; i++) {
            double s = k * 78 - i;
            if (s < 0) break;
            double a = (1 - i / 26.0) * Math.sin(k * Math.PI);
            out.mezcla((int) (x0 + s), (int) (y0 + s * .46), i < 3 ? 0xffffff : 0xbfd0ff, Math.ceil(a * 5) / 5);
        }
    }

    // ---------------------------------------------------------------- nubes

    private static final class Nube {
        final int w, h;
        final byte[] tono;
        final double x, y, vel;
        final boolean lejos;

        Nube(int id) {
            lejos = id < 4;
            int bolas = lejos ? 16 : 7 + id % 4;
            double ancho = lejos ? 100 + 26 * (id % 2) : 34 + Lienzo.azar(id, 1, 60) * 46;
            w = (int) ancho + 26;
            h = lejos ? 46 : 26;
            tono = new byte[w * h];
            double[] z = new double[w * h];
            for (int i = 0; i < bolas; i++) {
                double u = (i + .5) / bolas;
                double joroba = Math.sin(u * Math.PI);
                double r = (lejos ? 6 : 3.2) + joroba * (lejos ? 8 : 5) * (.55 + .75 * Lienzo.azar(id, i, 61));
                double cx = 13 + u * ancho + (Lienzo.azar(id, i, 62) - .5) * 7;
                double cy = h - 3 - r * .55 - joroba * (lejos ? 17 : 6) * Lienzo.azar(id, i, 63);
                for (int y = 0; y < h - 2; y++) for (int x = 0; x < w; x++) {
                    double dx = x - cx, dy = y - cy, q = r * r - dx * dx - dy * dy;
                    if (q <= 0) continue;
                    double alto = Math.sqrt(q) + r * .25;
                    if (alto <= z[y * w + x]) continue;
                    z[y * w + x] = alto;
                    double ny = dy / r, nx = dx / r;
                    double v = -ny * .75 + nx * .3 + (Lienzo.bayer(x, y) - .5) * .32 - (y - h * .5) / h * .7;
                    tono[y * w + x] = (byte) (v > .5 ? 1 : v > -.12 ? 2 : v > -.62 ? 3 : 4);
                }
            }
            x = lejos ? new double[]{-34, 62, 128, 190}[id] : Lienzo.azar(id, 4, 60) * W;
            y = lejos ? 236 + 8 * (id * 7 % 3) : new double[]{188, 92, 214, 42, 158, 226, 122}[(id - 4) % 7];
            vel = lejos ? .35 : .8 + Lienzo.azar(id, 6, 60) * .9;
        }
    }

    /** En un loop corto la nube se disuelve y renace; en uno largo cruza toda la pantalla. */
    private void pintaNube(Nube n) {
        if (ciclo >= 120) {
            double tramo = W + n.w;
            double v = Math.max(1, Math.round(n.vel * ciclo / tramo)) * tramo;
            double x = (n.x + v * t / ciclo) % tramo;
            pintaNube(n, (int) Math.floor(x - n.w + .001), 1);
            return;
        }
        // dos copias que se relevan a media deriva: el cambio es de 3 px y casi no se nota
        double deriva = n.lejos ? 3 : 7;
        for (int k = 0; k < 2; k++) {
            double p = paso(1e-6, k * .5 + (n.x * .013 % 1));
            double a = Math.max(0, Math.min(1, (.5 - Math.abs(2 * p - 1)) * 3 + .5));
            pintaNube(n, (int) Math.floor(n.x - n.w * .4 + deriva * (p - .5)), a);
        }
    }

    private void pintaNube(Nube n, int ox, double a) {
        double op = (n.lejos ? .8 : .62 + .2 * (1 - pal.noche)) * a;
        for (int y = 0; y < n.h; y++) for (int x = 0; x < n.w; x++) {
            int q = n.tono[y * n.w + x];
            if (q == 0) continue;
            int c = pal.nube[q - 1];
            if (n.lejos) c = Lienzo.mix(c, pal.cielo[4], .35);
            out.mezcla(ox + x, (int) n.y + y, c, op);
        }
    }

    private void avion() {
        int x = (int) (paso(1 / 30.0, .1) * (W + 60)) - 30;
        int y = 176 - x / 9;
        if (pal.noche > .5) {
            out.mezcla(x, y, 0x1a1840, .8);
            out.mezcla(x - 1, y, 0x1a1840, .8);
            double b = paso(1.0, 0);
            if (b < .12 || b > .2 && b < .3) {
                out.punto(x, y, 0xffffff);
                out.brillo(x, y, 4, 0xffffff, .5);
            }
            out.mezcla(x - 3, y, 0xff4040, paso(.8, .5) < .5 ? .9 : .2);
            out.mezcla(x + 2, y, 0x40ff80, .6);
        } else {
            for (int i = 0; i < 3; i++) {
                int px = x + i * 9 - 8, py = y + (i == 1 ? 0 : 5) + (int) Math.round(onda(.4, i * .3));
                int ala = onda(1.6, i * .27) > 0 ? -1 : 1, c = pal.luz(0x3a3550, .15);
                out.punto(px, py, c);
                out.punto(px - 1, py + (ala < 0 ? -1 : 0), c);
                out.punto(px + 1, py + (ala < 0 ? -1 : 0), c);
                out.punto(px - 2, py + ala, c);
                out.punto(px + 2, py + ala, c);
            }
        }
    }

    private void reflectores() {
        double f = Math.max(0, (pal.noche - .5) * 2);
        if (f <= 0) return;
        haz(112, 322, 0.02 * onda(.07, 0), 1.2, .05, 320, 0xd8d4ff, .44 * f);
        haz(14, 352, .36 + .25 * onda(.07, .1), .8, .05, 190, 0x66ccff, .20 * f);
        haz(226, 352, -.42 + .22 * onda(.07, .45), .8, .05, 190, 0xff7ac8, .20 * f);
    }

    private void haz(double x0, double y0, double ang, double w0, double abre, double largo, int c, double f) {
        double s = Math.sin(ang), co = Math.cos(ang);
        for (int y = (int) (y0 - largo); y < y0; y++) {
            if (y < 0) continue;
            double d = (y0 - y) / co, cx = x0 + d * s, r = w0 + d * abre;
            double a = (1 - (y0 - y) / largo);
            a *= a;
            for (int x = (int) (cx - r); x <= cx + r; x++) {
                double b = a * (1 - .75 * Math.abs(x - cx) / (r + .01));
                b = Math.floor(b * 7 + Lienzo.bayer(x, y)) / 7;
                out.suma(x, y, c, b * f);
            }
        }
    }

    // ---------------------------------------------------------------- ciudad

    private void preparaCiudad() {
        ciudad.limpia();
        ventanas.clear();
        faros.clear();
        montana(286, 15, 40, 5, .62, 0x6a4a78);
        montana(308, 11, 27, 17, .42, 0x4c3468);
        int x = -3, i = 0;
        while (x < W) {
            int w = 8 + (int) (Lienzo.azar(i, 1, 20) * 11);
            int alto = 22 + (int) (Lienzo.azar(i, 2, 20) * 46);
            edificio(x, w, ORILLA - 6 - alto, 0x5a4a86, .58, 100 + i, 3);
            x += w - (int) (Lienzo.azar(i, 3, 20) * 3);
            i++;
        }

        edificio(-4, 25, 262, 0x4a4488, .2, 1, 0);
        edificio(25, 15, 300, 0x5c4590, .28, 2, 1);
        aguja(51);
        edificio(63, 23, 246, 0x473a80, .16, 3, 2);
        edificio(136, 27, 282, 0x443a7c, .16, 4, 1);
        edificio(213, 30, 236, 0x403676, .14, 5, 0);
        edificio(203, 12, 306, 0x5a4890, .26, 6, 1);
        piramide(112, 322, 36);
        baseRueda();

        // Fila de casinos bajitos pegados al agua
        edificio(-2, 34, 344, 0x6a4a8c, .04, 7, 4);
        edificio(33, 40, 350, 0x54407e, .04, 8, 4);
        edificio(72, 26, 341, 0x63447f, .04, 9, 4);
        edificio(134, 34, 345, 0x5a4488, .04, 10, 4);
        edificio(169, 36, 351, 0x6a4886, .04, 11, 4);
        edificio(206, 38, 340, 0x54407e, .04, 12, 4);

        // Malecon
        for (x = 0; x < W; x++) {
            for (int y = ORILLA - 7; y < ORILLA; y++) {
                int c = y == ORILLA - 7 ? 0x8a80b8 : y == ORILLA - 1 ? 0x2a2450 : y == ORILLA - 4 && x % 8 < 4 ? 0xc8b070 : 0x3a3560;
                ciudad.punto(x, y, pal.luz(c, 0));
            }
        }
        int[] palmas = {6, 30, 68, 99, 126, 166, 204, 233};
        for (i = 0; i < palmas.length; i++) palmera(palmas[i], ORILLA - 6, i);
    }

    private void edificio(int x, int w, int top, int col, double lejos, int s, int estilo) {
        int base = ORILLA - 6;
        int cara = pal.luz(col, lejos), lado = pal.luz(Lienzo.escala(col, .68), lejos);
        int orilla = pal.luz(Lienzo.escala(col, 1.45), lejos);
        int corte = x + w - Math.max(2, w / 4);
        for (int y = top; y < base; y++) for (int i = x; i < x + w; i++) {
            int c = i >= corte ? lado : cara;
            if (y == top || i == x && estilo != 3) c = orilla;
            // la neblina de neon ilumina la parte baja
            double b = (y - (base - 46)) / 46.0 + (Lienzo.bayer(i, y) - .5) * .25;
            if (b > 0) c = Lienzo.mix(c, pal.cielo[5], Math.floor(b * 5) / 5 * (lejos > .4 ? .32 : .2));
            ciudad.punto(i, y, c);
        }
        int[] tibio = {0xffd682, 0xffb85a, 0xffe9b0, 0xff9a5c, 0x8fe6ff, 0xff8fd0};
        int px = estilo == 0 ? 4 : estilo == 1 ? 3 : estilo == 2 ? 3 : estilo == 3 ? 3 : 4;
        int py = estilo == 0 ? 5 : estilo == 1 ? 4 : estilo == 2 ? 6 : estilo == 3 ? 4 : 5;
        int vw = estilo == 3 || estilo == 2 ? 1 : 2, vh = estilo == 2 ? 4 : estilo == 3 ? 1 : estilo == 1 ? 2 : 3;
        int apagada = Lienzo.mix(Lienzo.escala(lado, .72), pal.cielo[1], .28 * (1 - pal.noche));
        int n = 0;
        for (int y = top + 4; y + vh < base - (estilo == 4 ? 7 : 1); y += py) {
            int tonoPiso = (int) (Lienzo.azar(s, y, 31) * 4);
            for (int i = x + 2; i + vw < x + w; i += px) {
                double r = Lienzo.azar(i, y, s);
                boolean on = r < .5 * pal.noche;
                int c = tibio[r < .05 ? 4 : r < .08 ? 5 : tonoPiso];
                c = Lienzo.mix(c, cara, Math.min(.55, lejos * .8) + (r * 7 % 1) * .32);
                if (i >= corte) c = Lienzo.mix(c, lado, .35);
                int oscuro = estilo == 3 ? lado : apagada;
                for (int b = 0; b < vh; b++) for (int a = 0; a < vw; a++) ciudad.punto(i + a, y + b, on ? c : oscuro);
                if (Lienzo.azar(i, y, s + 500) < .1 && pal.noche > .25) {
                    ventanas.add(new int[]{i, y, vw, vh, c, oscuro, (int) (Lienzo.azar(y, i, s) * 1000),
                            200 + (int) (Lienzo.azar(y, i, s + 1) * 600)});
                }
                n++;
            }
        }
        // Cosas de la azotea de cada edificio
        if (estilo == 0) {
            ciudad.rect(x + 5, top - 4, w - 12, 4, cara);
            ciudad.linea(x + 5, top - 4, x + w - 8, top - 4, orilla);
            int ax = x + w / 2;
            ciudad.linea(ax, top - 20, ax, top - 5, lado);
            ciudad.linea(ax - 1, top - 11, ax + 1, top - 11, lado);
            faros.add(new int[]{ax, top - 21, s});
        } else if (estilo == 1 || estilo == 2) {
            ciudad.rect(x + 3, top - 3, 5, 3, lado);
            ciudad.rect(x + w - 8, top - 5, 4, 5, lado);
            ciudad.linea(x + w - 6, top - 12, x + w - 6, top - 5, lado);
            faros.add(new int[]{x + w - 6, top - 13, s});
        }
    }

    private void aguja(int cx) {
        int luz = pal.luz(0xe8dcff, .1), med = pal.luz(0x8a7cc0, .1), som = pal.luz(0x382e6c, .06);
        int top = 202;
        for (int y = top + 24; y < ORILLA - 6; y++) {
            double k = (y - top - 24) / 140.0;
            int r = 1 + (int) Math.round(1 + k * k * 5);
            for (int x = cx - r; x <= cx + r; x++) {
                boolean hueco = k > .3 && Math.abs(x - cx) < r - 1 && (y / 3 + Math.abs(x - cx)) % 4 != 0;
                if (!hueco) ciudad.punto(x, y, x < cx ? luz : x == cx ? med : som);
            }
        }
        // mirador
        int[] anchos = {3, 5, 7, 8, 9, 9, 8, 6, 4, 3};
        for (int j = 0; j < anchos.length; j++) for (int x = cx - anchos[j]; x <= cx + anchos[j]; x++) {
            int c = j == 0 || x < cx - anchos[j] + 2 ? luz : x > cx + anchos[j] / 2 ? som : med;
            if (j == 3 || j == 4) c = Lienzo.mix(pal.luz(0x2a2458, .1), 0xffe0a0, pal.noche * (x % 2 == 0 ? .95 : .6));
            ciudad.punto(x, top + 14 + j, c);
        }
        ciudad.rect(cx - 1, top + 6, 3, 8, med);
        ciudad.linea(cx, top - 8, cx, top + 6, luz);
        faros.add(new int[]{cx, top - 9, 77});
    }

    private void piramide(int cx, int top, int semi) {
        int base = ORILLA - 6;
        for (int y = top; y < base; y++) {
            double k = (y - top) / (double) (base - top);
            int r = (int) Math.round(k * semi), filo = cx + (int) Math.round(k * semi * .38);
            for (int x = cx - r; x <= cx + r; x++) {
                boolean der = x > filo;
                int c = der ? 0x231d50 : 0x463a86;
                int q = pal.luz(c, .08);
                // hileras de vidrio que reflejan el cielo
                if ((y - top) % 4 == 0) q = Lienzo.mix(q, pal.cielo[der ? 2 : 5], der ? .3 : .34);
                else if (!der && (x + y) % 6 == 0) q = Lienzo.mix(q, pal.cielo[4], .25);
                if (x == cx - r || x == cx + r) q = Lienzo.mix(q, 0xffe7b0, .25 + .6 * pal.noche);
                if (x == filo) q = Lienzo.mix(q, 0xffe7b0, .15 + .35 * pal.noche);
                ciudad.punto(x, y, q);
            }
        }
    }

    private static final int RX = 186, RY = 318, RR = 29;

    private void baseRueda() {
        int c = pal.luz(0x8878b8, .1), s = pal.luz(0x4a3f7c, .1);
        for (int k = -1; k <= 1; k++) {
            ciudad.linea(RX + k, RY, RX - 15 + k, ORILLA - 7, k == 1 ? s : c);
            ciudad.linea(RX + k, RY, RX + 15 + k, ORILLA - 7, k == 1 ? s : c);
        }
    }

    private void palmera(int cx, int base, int s) {
        String[] p = Sprites.PALMERA;
        int oy = base - p.length + 1 + s * 5 % 4;
        int g = pal.luz(0x4fae72, 0), g2 = pal.luz(0x2b6b5c, 0), tr = pal.luz(0x8a6a5c, 0), tr2 = pal.luz(0xb0887a, 0);
        for (int y = 0; y < p.length && oy + y <= base; y++) for (int x = 0; x < p[y].length(); x++) {
            char q = p[y].charAt(x);
            if (q == '.') continue;
            ciudad.punto(cx - 6 + (s % 2 == 0 ? x : 12 - x), oy + y, q == 'G' ? g : q == 'g' ? g2 : q == 't' ? tr : tr2);
        }
    }

    private int neon(int c, double f) {
        return Lienzo.mix(Lienzo.mul(c, pal.ambiente), Lienzo.mix(c, 0xffffff, .2), Math.max(.18, pal.noche) * f);
    }

    private void vidaDeCiudad() {
        double f = pal.noche;
        // ventanas que se prenden y se apagan
        for (int i = 0; i < ventanas.size(); i++) {
            int[] v = ventanas.get(i);
            boolean on = paso(1 / 15.0, v[6] / 1000.0) * 1000 < v[7];
            out.rect(v[0], v[1], v[2], v[3], on ? v[4] : v[5]);
        }
        // luces rojas de las antenas
        for (int i = 0; i < faros.size(); i++) {
            int[] v = faros.get(i);
            boolean on = paso(.5, Lienzo.azar(v[2], 3, 3)) < .5;
            out.punto(v[0], v[1], on ? 0xff5a5a : 0x7a2040);
            if (on) out.brillo(v[0], v[1], 6, 0xff3040, .55 * f);
        }
        filoNeon(-4, 25, 262, CIAN, 0);
        filoNeon(213, 30, 236, ROSA, 1);
        anilloAguja();
        letrero(82, 256);
        pantalla(137, 288);
        rueda();
        marquesinas();
        coches();
        // punta de la piramide
        out.brillo(112, 322, 15, 0xfff2d0, (.62 + .08 * onda(.6, 0)) * f);
        out.punto(112, 322, neon(0xffffff, 1));
    }

    private void filoNeon(int x, int w, int top, int c, int s) {
        double v = .82 + .18 * onda(.23, s * .4);
        int q = neon(c, v);
        for (int i = Math.max(0, x); i < Math.min(W, x + w); i++) {
            out.punto(i, top, q);
            if (i % 2 == 0) out.suma(i, top - 1, c, .28 * pal.noche * v);
            out.suma(i, top + 1, c, .35 * pal.noche * v);
        }
        // linea vertical con pulso que baja
        int vx = x < 0 ? x + w - 1 : x;
        double p = paso(.27, s * .5);
        for (int y = top; y < ORILLA - 32; y++) {
            double d = (y - top) / (double) (ORILLA - 32 - top) - p;
            d -= Math.floor(d);
            out.punto(vx, y, neon(c, .55 + .45 * Math.pow(d, 3)));
            out.suma(vx + (x < 0 ? -1 : 1), y, c, .22 * pal.noche * v);
        }
        out.brillo(x < 0 ? 8 : 228, top, 24, c, .16 * pal.noche * v);
    }

    private void anilloAguja() {
        int giro = (int) (paso(.5, 0) * 8);
        for (int x = -9; x <= 9; x++) {
            boolean on = ((x + 16 - giro) % 8 + 8) % 8 < 4;
            out.punto(51 + x, 221, neon(on ? CIAN : MORADO, on ? 1 : .6));
        }
        out.brillo(51, 220, 19, CIAN, .24 * pal.noche);
        out.brillo(51, 208, 9, ROSA, .2 * pal.noche * (1 + onda(.5, 0)) / 2);
    }

    /** Letrero vertical PIXEL; la X parpadea como neon viejo. */
    private void letrero(int x, int y) {
        out.rect(x - 2, y - 3, 9, 5 * 10 + 4, pal.luz(0x1c1640, 0));
        int marco = neon(AMBAR, .8);
        out.linea(x - 2, y - 3, x + 6, y - 3, marco);
        out.linea(x - 2, y + 50, x + 6, y + 50, marco);
        for (int j = y - 3; j <= y + 50; j++) {
            boolean on = ((j - (int) (paso(1, 0) * 4)) % 4 + 4) % 4 < 2;
            int c = neon(AMBAR, on ? 1 : .3);
            out.punto(x - 2, j, c);
            out.punto(x + 6, j, c);
        }
        for (int l = 0; l < 5; l++) {
            double f = .9 + .1 * onda(.4, l * .13);
            if (l == 2) {
                double p = paso(1 / 5.0, .2);
                if (p > .5 && p < .53 || p > .56 && p < .58 || p > .6 && p < .67) f = .12;
            }
            int c = l % 2 == 0 ? ROSA : CIAN;
            String[] g = Sprites.LETRAS[l];
            for (int b = 0; b < 7; b++) for (int a = 0; a < 5; a++) {
                if (g[b].charAt(a) == 'x') out.punto(x + a, y + l * 10 + b, neon(c, f));
            }
            if (pal.noche > .1) out.brillo(x + 2, y + l * 10 + 3, 11, c, .2 * f * pal.noche);
        }
    }

    /** Pantalla LED: tragamonedas que siempre termina en 777, y en el celular tambien la hora. */
    private void pantalla(int x, int y) {
        int w = 25, h = 13;
        double p = paso(1 / 7.5, 0);
        boolean hora = reloj != null && cuenta(1 / 7.5, 0) % 2 == 1;
        out.rect(x - 1, y - 1, w + 2, h + 2, pal.luz(0x8a7ac0, 0));
        out.rect(x, y, w, h, 0x0c0824);
        if (hora) {
            for (int i = 0; i < 5; i++) {
                int d = reloj.charAt(i) == ':' ? 10 : reloj.charAt(i) - '0';
                if (d == 10 && paso(1, 0) > .5) continue;
                if (d < 0 || d > 10) continue;
                int ox = x + 2 + i * 4 + (i > 1 ? 1 : 0);
                for (int q = 0; q < 15; q++) {
                    if (Sprites.DIGITOS[d].charAt(q) == 'x') out.punto(ox + q % 3, y + 4 + q / 3, 0x7dffce);
                }
            }
        } else {
            boolean gano = p > .62;
            for (int r = 0; r < 3; r++) {
                double alto = .32 + r * .14;
                // frena suave y cae exacto en el siete
                double k = Math.min(1, p / alto);
                double giro = (1 - (1 - k) * (1 - k)) * 8 * 4 * 3;
                int ox = x + 1 + r * 8;
                for (int b = 0; b < h; b++) {
                    int f = (int) Math.floor(giro) + b - 2;
                    int celda = Math.floorDiv(f, 8), dentro = Math.floorMod(f, 8);
                    if (dentro == 7) continue;
                    String g = Sprites.SIMBOLOS[Math.floorMod(celda, 4)][dentro];
                    for (int a = 0; a < 7; a++) {
                        char q = g.charAt(a);
                        if (q == '.') continue;
                        int c = q == 'x' ? 0xff4568 : q == 'g' ? 0x52e07a : q == 'c' ? 0x6fe8ff : 0xffcf4a;
                        if (gano && paso(4, 0) < .5) c = 0xffe98a;
                        boolean centro = b >= 2 && b < 10;
                        out.punto(ox + a, y + b, centro ? c : Lienzo.escala(c, .35));
                    }
                }
            }
            if (gano && paso(4, 0) < .5) {
                for (int i = -1; i <= w; i++) {
                    out.punto(x + i, y - 1, 0xffe98a);
                    out.punto(x + i, y + h, 0xffe98a);
                }
            }
        }
        out.brillo(x + 12, y + 6, 26, hora ? 0x40e0b0 : 0xff5f9a, .17 * (.35 + .65 * pal.noche));
    }

    private void rueda() {
        double g = paso(1 / 60.0, 0);
        // un cuarto de vuelta cada 15 s: con 12 cabinas de 3 colores el loop cierra exacto
        double ang = 2 * Math.PI * (ciclo >= 60 ? g : .25 * t / ciclo);
        int radio = Lienzo.mix(pal.luz(0x6a5ca0, .1), MORADO, .25 * pal.noche);
        for (int i = 0; i < 12; i++) {
            double a = ang + i * Math.PI / 6;
            double cs = Math.cos(a), sn = Math.sin(a);
            for (int r = 4; r < RR; r++) {
                int x = (int) Math.round(RX + cs * r), y = (int) Math.round(RY + sn * r);
                if ((r + i) % 2 == 0) out.punto(x, y, radio);
            }
        }
        for (int i = 0; i < 190; i++) {
            double a = i * 2 * Math.PI / 190;
            int x = (int) Math.round(RX + Math.cos(a) * RR), y = (int) Math.round(RY + Math.sin(a) * RR);
            double v = i / 190.0 * 3 - paso(.2, 0);
            v -= Math.floor(v);
            int c = v < .333 ? Lienzo.mix(ROSA, MORADO, v * 3) : v < .666 ? Lienzo.mix(MORADO, CIAN, v * 3 - 1) : Lienzo.mix(CIAN, ROSA, v * 3 - 2);
            out.punto(x, y, neon(c, .95));
            if ((x + y) % 2 == 0) {
                out.suma((int) Math.round(RX + Math.cos(a) * (RR - 1)), (int) Math.round(RY + Math.sin(a) * (RR - 1)), c, .4 * pal.noche);
            }
        }
        int[] col = {AMBAR, CIAN, ROSA};
        for (int i = 0; i < 12; i++) {
            double a = ang + i * Math.PI / 6;
            int x = (int) Math.round(RX + Math.cos(a) * (RR + 2)), y = (int) Math.round(RY + Math.sin(a) * (RR + 2));
            int c = neon(col[i % 3], .9);
            out.rect(x - 1, y - 1, 3, 3, c);
            out.punto(x, y, Lienzo.mix(c, 0xffffff, .7));
            out.punto(x - 1, y + 1, Lienzo.escala(c, .6));
            out.punto(x + 1, y + 1, Lienzo.escala(c, .6));
        }
        disco(RX, RY, 3, neon(AMBAR, .9), neon(0xffffff, .9));
        out.brillo(RX, RY, 44, MORADO, .2 * pal.noche);
    }

    private void marquesinas() {
        int[][] m = {{0, 32, 352, ROSA}, {34, 38, 357, AMBAR}, {73, 24, 352, CIAN}, {135, 32, 353, ROSA}, {170, 34, 357, VERDE}, {207, 33, 351, AMBAR}};
        int corre = (int) (paso(1.5, 0) * 4);
        for (int i = 0; i < m.length; i++) {
            int x = m[i][0], w = m[i][1], y = m[i][2], c = m[i][3];
            for (int a = x; a < x + w; a++) {
                boolean on = ((a + (i % 2 == 0 ? -corre : corre)) % 4 + 4) % 4 < 2;
                out.punto(a, y, neon(c, .9));
                out.punto(a, y + 1, neon(0xfff0c0, on ? 1 : .25));
                out.punto(a, y + 2, neon(c, .55));
                // luz que cae sobre la entrada
                for (int k = 3; k < 12; k++) {
                    double l = Math.floor((1 - k / 12.0) * 4 + Lienzo.bayer(a, y + k)) / 4;
                    if (y + k < ORILLA) out.suma(a, y + k, c, l * .30 * pal.noche);
                }
            }
            out.brillo(x + w / 2.0, y, w * .62, c, .2 * pal.noche);
        }
    }

    private void coches() {
        int[] cs = {0xe8486a, 0x4ac8e8, 0xf0c050, 0xe8e4f4, 0x8a6af0, 0x58d08a};
        for (int i = 0; i < 6; i++) {
            boolean der = i % 2 == 0;
            double hz = (i % 3 == 1 ? 2 : 1) / 15.0;
            double p = paso(hz, Lienzo.azar(i, 2, 90));
            int x = (int) (p * (W + 50)) - 25;
            if (!der) x = W - x;
            int y = der ? ORILLA - 6 : ORILLA - 9;
            String[] s = Sprites.COCHE;
            for (int b = 0; b < s.length; b++) for (int a = 0; a < 12; a++) {
                char q = s[b].charAt(a);
                if (q == '.') continue;
                int c = q == 'c' ? pal.luz(b == 0 ? Lienzo.mix(cs[i], 0xffffff, .35) : cs[i], 0) : q == 'v' ? pal.luz(0x2a2a50, 0)
                        : q == 'o' ? 0x0c0a20 : q == 'r' ? 0xff3048 : Lienzo.mix(0xd8d0c0, 0xfff6c8, pal.noche);
                out.punto(der ? x - 6 + a : x + 5 - a, y + b, c);
            }
            if (pal.noche > .3) {
                for (int k = 0; k < 13; k++) {
                    int lx = der ? x + 6 + k : x - 7 - k;
                    double a = (1 - k / 13.0) * .6 * pal.noche;
                    out.suma(lx, y + 3, 0xffe8a0, a);
                    if (k > 3) out.suma(lx, y + 4, 0xffe8a0, a * .7);
                }
                out.brillo(der ? x - 7 : x + 6, y + 3, 5, 0xff2040, .5 * pal.noche);
            }
        }
    }

    // ---------------------------------------------------------------- agua

    private void agua() {
        int[] p = out.px;
        for (int y = ORILLA; y < BARDA + 2; y++) {
            int d = y - ORILLA;
            double amp = .6 + d * .045;
            int o = (int) Math.round(onda(.33, y * .137) * amp + onda(.55, y * .071 + .3) * amp * .6);
            int sy = Math.max(0, ORILLA - 2 - (int) (d * 1.75));
            double prof = d / 66.0;
            double claro = onda(.27, y * .19);
            for (int x = 0; x < W; x++) {
                int sx = x + o;
                sx = sx < 0 ? -sx : sx >= W ? 2 * W - 2 - sx : sx;
                // promedio de varios renglones: las ventanas se vuelven columnas de luz
                int sr = 0, sg = 0, sb = 0;
                for (int k = 0; k < 6; k++) {
                    int q = p[Math.max(0, sy - k) * W + sx];
                    sr += q >> 16 & 255;
                    sg += q >> 8 & 255;
                    sb += q & 255;
                }
                int espejo = Lienzo.escala(sr / 6 << 16 | sg / 6 << 8 | sb / 6, 1.22);
                int c = Lienzo.mix(espejo, pal.agua, .2 + .38 * prof);
                // crestas: rayitas horizontales que se prenden por ratos
                double cresta = Lienzo.azar((x + o * 2) / (5 + d / 9), y, 44);
                if (cresta > .9 && onda(.35, cresta * 31) > .2) {
                    c = Lienzo.mix(c, Lienzo.mix(espejo, pal.cielo[4], .5), .42);
                } else if (claro > .55 && y % 3 == 0) {
                    c = Lienzo.mix(c, 0x05061c, .16);
                }
                if (d == 0) c = Lienzo.mix(c, 0x05061c, .5);
                p[y * W + x] = 0xff000000 | c;
            }
        }
        // camino de luz de la luna
        if (pal.noche > .6) {
            for (int y = ORILLA + 4; y < BARDA; y += 2) {
                int an = 2 + (y - ORILLA) / 9;
                for (int k = -an; k <= an; k++) {
                    double r = Lienzo.azar(k, y, 12);
                    if (onda(.4 + r * .5, r) > .45) out.suma(180 + k * 2 + (y % 4) / 2, y, 0xcfc4ff, .34 * pal.noche * (1 - Math.abs(k) / (an + 1.0)));
                }
            }
        }
    }

    private void fuentes() {
        int base = 398, n = 13;
        double show = .5 + .5 * onda(1 / 15.0, .0);
        int luzA = Lienzo.mix(0xffffff, 0x9fd8ff, .5), tinte = Lienzo.mix(ROSA, CIAN, show);
        double f = .3 + .7 * pal.noche;
        for (int i = 0; i < n; i++) {
            int x = 42 + i * 13;
            double cen = Math.abs(i - 6) / 6.0;
            int c = Lienzo.mix(luzA, tinte, .2 + .5 * cen);
            out.brillo(x, base, 9, tinte, .34 * f);
            // chorro central
            double ahora = chorro(t, cen, i);
            for (int k = 0; k < ahora * .9; k++) {
                double u = k / ahora;
                int tiembla = u > .45 && onda(2.1, k * .21 + i * .3) > .55 ? (k & 2) - 1 : 0;
                out.mezcla(x + tiembla, base - k, Lienzo.mix(0xffffff, c, .25 + u * .6), .9 - u * .5);
                if (u < .5) {
                    out.mezcla(x - 1, base - k, c, .45 * (1 - u * 2));
                    out.mezcla(x + 1, base - k, c, .45 * (1 - u * 2));
                }
            }
            // gotas: suben y caen en parabola; la altura la decide el momento en que salieron
            for (int k = 0; k < 34; k++) {
                double hz = .8;
                double p = paso(hz, k / 34.0 + i * .07);
                double alto = chorro(t - p * ciclo / vueltas(hz), cen, i);
                double yy = base - alto * 4 * p * (1 - p);
                double ab = (Lienzo.azar(k, i, 15) - .5) * (7 + alto * .32) * p;
                double br = (p < .5 ? .9 : .9 - (p - .5) * 1.1) * (alto < 10 ? .55 : 1);
                int gx = (int) Math.round(x + ab), gy = (int) Math.round(yy);
                out.mezcla(gx, gy, k % 3 == 0 ? 0xffffff : c, br);
                out.mezcla(gx, gy + 1, c, br * .5);
            }
            // espuma y reflejo
            for (int k = -4; k <= 4; k++) {
                if (onda(1.4, k * .31 + i * .2) > -.1) out.mezcla(x + k, base + (k & 1), 0xe8f4ff, .55 - Math.abs(k) * .09);
            }
            for (int k = 3; k < 17; k += 2) {
                int o = (int) Math.round(onda(.6, k * .13 + i * .1) * 1.6);
                out.mezcla(x + o, base + k, c, .42 * (1 - k / 17.0));
                out.mezcla(x + o + 1, base + k, c, .28 * (1 - k / 17.0));
            }
        }
    }

    /** Altura del chorro i en el segundo s; cen = que tan lejos esta del centro (0..1). */
    private double chorro(double s, double cen, int i) {
        double a = Math.sin(2 * Math.PI * (s / ciclo * vueltas(2 / 15.0) - cen * .35));
        double b = Math.sin(2 * Math.PI * (s / ciclo * vueltas(5 / 15.0) + i * .17));
        return Math.max(4, 18 + 15 * a * (1 - cen * .3) + 7 * b);
    }

    /** Cohetes donde tocas la pantalla. */
    private void cohetes() {
        for (int q = 0; q < toques.length; q++) {
            double[] v = toques[q];
            if (v == null) continue;
            double e = corrido - v[2];
            if (e < 0 || e > 2.4) continue;
            int c = new int[]{ROSA, CIAN, AMBAR, VERDE, MORADO}[(int) (Lienzo.azar((int) v[0], (int) v[1], 3) * 5)];
            double vida = 1 - e / 2.4;
            if (e < .9) out.brillo(v[0], v[1], 50, c, .8 * (1 - e / .9));
            for (int i = 0; i < 90; i++) {
                double a = i * 2.399963, r = (10 + 30 * Math.sqrt(Lienzo.azar(i, q, 8))) * (1 - Math.exp(-e * 2.6));
                for (int k = 0; k < 4; k++) {
                    double rr = r * (1 - k * .07);
                    int x = (int) Math.round(v[0] + Math.cos(a) * rr);
                    int y = (int) Math.round(v[1] + Math.sin(a) * rr + e * e * 7 - k * e);
                    double br = vida * (1 - k * .25) * (e > 1.2 && Lienzo.azar(i, (int) (e * 14), 6) < .45 ? .2 : 1);
                    int q2 = k == 0 && e < .5 ? 0xffffff : i % 4 == 0 ? AMBAR : c;
                    out.mezcla(x, y, q2, br);
                    if (k == 0) {
                        out.suma(x + 1, y, c, br * .55);
                        out.suma(x, y + 1, c, br * .55);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- azotea

    private static final int GX = 142, PX = 96;

    private void preparaFrente() {
        frente.limpia();
        // barda: tapa, filo y ladrillo
        for (int x = 0; x < W; x++) {
            for (int y = BARDA; y < PISO; y++) {
                int c;
                if (y < BARDA + 5) c = y == BARDA ? 0xd8cce8 : y == BARDA + 4 ? 0x7a6a98 : (x + 7) % 40 == 0 ? 0x8a7aa8 : 0xb0a0c8;
                else if (y < BARDA + 7) c = 0x3c3058;
                else {
                    int f = (y - BARDA - 7) / 5, b = (y - BARDA - 7) % 5, cx = (x + (f % 2) * 6) % 12;
                    double r = Lienzo.azar((x + (f % 2) * 6) / 12, f, 50);
                    c = b == 4 || cx == 11 ? 0x4a3550 : r < .3 ? 0x8c5468 : r < .7 ? 0x7c4a62 : 0x6c4260;
                    if (b == 0 && cx != 11) c = Lienzo.mix(c, 0xffffff, .09);
                    if (y > PISO - 4) c = Lienzo.escala(c, .72);
                }
                frente.punto(x, y, pal.luz(c, 0));
            }
        }
        // piso de madera
        int[] filas = {470, 475, 481, 488, 497, 508, 521};
        for (int k = 0; k < 6; k++) for (int y = filas[k]; y < Math.min(H, filas[k + 1]); y++) for (int x = 0; x < W; x++) {
            int largo = 46 + k * 9, cx = (x + k * 37) % largo;
            double r = Lienzo.azar((x + k * 37) / largo, k, 51);
            int c = r < .33 ? 0x8a5f58 : r < .66 ? 0x9a6a5c : 0x7c5454;
            double veta = ruido(x / 15.0, y * 1.3, 52 + k);
            if (veta > .62) c = Lienzo.escala(c, .88);
            if (y == filas[k]) c = Lienzo.escala(c, 1.22);
            if (y == filas[k + 1] - 1 || cx == 0) c = 0x3c2a3c;
            if (y < PISO + 3) c = Lienzo.escala(c, .62);
            frente.punto(x, y, pal.luz(c, 0));
        }
        rocola(62, BARDA + 2);
        maceta(28, 503);
        cactus(54, 496);
        maquinita(192, 455);
        // luz rosada de la ciudad en la tapa de la barda
        if (pal.noche > .2) {
            for (int x = 0; x < W; x++) {
                frente.suma(x, BARDA, 0xff70b8, .28 * pal.noche);
                if (x % 2 == 0) frente.suma(x, BARDA + 1, 0xff70b8, .14 * pal.noche);
            }
        }
    }

    private int pl(int c) {
        return Lienzo.mul(c, pal.ambienteAzotea);
    }

    /** Grabadora: cx centro, abajo = renglon donde se apoya. */
    private void rocola(int cx, int abajo) {
        int x = cx - 13, y = abajo - 13;
        frente.linea(x + 4, y - 4, x + 21, y - 4, pl(0xc8c0d8));
        frente.linea(x + 4, y - 4, x + 4, y, pl(0x8a80a0));
        frente.linea(x + 21, y - 4, x + 21, y, pl(0x8a80a0));
        frente.rect(x, y, 26, 14, pl(0xd84a6c));
        frente.linea(x, y, x + 25, y, pl(0xff8a9c));
        frente.linea(x, y + 13, x + 25, y + 13, pl(0x7a2448));
        frente.rect(x + 9, y + 2, 8, 4, pl(0x1a1430));
        frente.rect(x + 9, y + 8, 8, 4, pl(0x9a3458));
        frente.linea(x + 10, y + 10, x + 15, y + 10, pl(0xffd0d8));
    }

    private void maceta(int cx, int abajo) {
        for (int y = 0; y < 15; y++) {
            int r = 11 - y / 4;
            for (int x = -r; x <= r; x++) {
                int c = y < 3 ? 0xe89868 : 0xc87048;
                if (x > r / 2) c = Lienzo.escala(c, .72);
                if (x < -r + 2) c = Lienzo.escala(c, 1.15);
                if (y == 3) c = 0x8a4438;
                if (y > 6 && y < 10 && (x + y & 3) == 0) c = 0xf0d0a0;
                frente.punto(cx + x, abajo - 14 + y, pl(c));
            }
        }
    }

    private void cactus(int cx, int abajo) {
        for (int y = 0; y < 8; y++) for (int x = -5 + y / 4; x <= 5 - y / 4; x++) {
            frente.punto(cx + x, abajo - 7 + y, pl(y < 2 ? 0x78b8d0 : x > 2 ? 0x3a6a90 : 0x5090b0));
        }
        int[][] partes = {{-2, -25, 5, 18}, {-7, -20, 3, 7}, {-6, -15, 5, 3}, {5, -23, 3, 9}, {2, -16, 5, 3}};
        for (int q = 0; q < partes.length; q++) for (int y = 0; y < partes[q][3]; y++) for (int x = 0; x < partes[q][2]; x++) {
            int an = partes[q][2];
            if (y == 0 && (x == 0 || x == an - 1)) continue;
            int c = x == 0 ? 0x88d890 : x == an - 1 ? 0x2c7058 : 0x4ea870;
            if ((x + y * 2) % 5 == 1) c = 0xd8f0c0;
            frente.punto(cx + partes[q][0] + x, abajo + partes[q][1] + y, pl(c));
        }
        frente.rect(cx - 1, abajo - 27, 3, 2, pl(0xff78a8));
        frente.punto(cx, abajo - 28, pl(0xffd060));
    }

    /** Mueble de la maquinita; la pantalla se anima aparte. */
    private void maquinita(int x, int y) {
        int w = 34, h = 57;
        for (int j = 0; j < h; j++) {
            int ini = j < 11 ? 0 : j < 31 ? 2 : j < 38 ? 0 : 2, fin = j < 11 ? w : j < 31 ? w - 2 : j < 38 ? w : w - 2;
            for (int i = ini; i < fin; i++) {
                int c = 0x5848a8;
                if (i == ini) c = 0x8a7ae0;
                else if (i > fin - 5) c = 0x382c78;
                if (j == 0) c = 0xa898f0;
                if (j >= 38 && j < 40) c = 0x2c2260;
                if (j > 42 && i > 5 && i < 24) c = (i + j) % 9 < 3 ? 0xff5f9a : (i + j) % 9 < 5 ? 0x38c8e8 : 0x5848a8;
                if (j > h - 4) c = 0x241c48;
                frente.punto(x + i, y + j, pl(c));
            }
        }
        frente.rect(x + 2, y + 2, w - 6, 8, pl(0x2a1e5c));
        frente.rect(x + 4, y + 12, w - 9, 18, 0x08061a);
        // tablero
        frente.rect(x + 1, y + 32, w - 5, 5, pl(0x322868));
        frente.linea(x + 8, y + 29, x + 8, y + 33, pl(0xd0c8e8));
        frente.rect(x + 7, y + 28, 3, 3, pl(0xff4060));
        for (int j = y + h; j < Math.min(H, y + h + 3); j++) for (int i = x - 2; i < x + w + 3; i++) {
            if (i < W) frente.mezcla(i, j, 0x0a0618, .55);
        }
    }

    private void sprite(String[] s, int x, int y, String llaves, int[] col, int r0, int r1) {
        for (int b = r0; b < r1; b++) for (int a = 0; a < s[b].length(); a++) {
            char q = s[b].charAt(a);
            if (q == '.') continue;
            int c = pl(col[llaves.indexOf(q)]);
            // contraluz: la ciudad prende las orillas
            boolean arriba = b == r0 || b > 0 && a < s[b - 1].length() && s[b - 1].charAt(a) == '.';
            boolean izq = a == 0 || s[b].charAt(a - 1) == '.', der = a == s[b].length() - 1 || s[b].charAt(a + 1) == '.';
            if (pal.noche > .1) {
                if (izq) c = Lienzo.mix(c, CIAN, .36 * pal.noche);
                else if (der) c = Lienzo.mix(c, ROSA, .44 * pal.noche);
                else if (arriba && b != r0) c = Lienzo.mix(c, 0xff9ad0, .35 * pal.noche);
            }
            out.punto(x + a, y + b, c);
        }
    }

    private void vidaDeAzotea() {
        double calido = .25 + .75 * pal.noche;
        guirnalda(calido);
        plantaViva(28, 489);
        boceto();
        persona();
        gato();
        notas();
        taza();
        pantallaMaquinita(196, 467);
        luciernagas();
    }

    /** Foquitos colgados en la cara de la barda. */
    private void guirnalda(double f) {
        int cable = pl(0x2a2040);
        int[] cs = {0xffd27a, 0xffb25a, 0xffe6a8, 0xff9a6a};
        for (int s = 0; s < 6; s++) {
            int x0 = s * 40;
            for (int x = 0; x <= 40; x++) {
                double u = x / 20.0 - 1;
                int y = (int) Math.round(BARDA + 8 + (1 - u * u) * 9 + .5 * onda(.25, s * .2) * (1 - u * u));
                out.punto(x0 + x, y, cable);
            }
            for (int k = 0; k < 5; k++) {
                int x = 4 + k * 8;
                double u = x / 20.0 - 1;
                int y = (int) Math.round(BARDA + 8 + (1 - u * u) * 9 + .5 * onda(.25, s * .2) * (1 - u * u)) + 1;
                int c = cs[(s * 5 + k) % 4];
                double b = .8 + .2 * onda(.3 + Lienzo.azar(s, k, 30) * .5, Lienzo.azar(s, k, 31));
                out.brillo(x0 + x, y + 1, 10, c, .42 * f * b);
                out.punto(x0 + x, y, Lienzo.mix(c, 0xffffff, .5));
                out.punto(x0 + x, y + 1, Lienzo.mix(c, 0xffffff, .8 * b));
                out.punto(x0 + x - 1, y + 1, Lienzo.mix(pl(c), c, f * b));
                out.punto(x0 + x + 1, y + 1, Lienzo.mix(pl(c), c, f * b));
                out.punto(x0 + x, y + 2, Lienzo.mix(pl(c), c, f * b));
            }
        }
    }

    private void plantaViva(int cx, int cy) {
        double[][] hojas = {{-1.25, 25}, {-.8, 33}, {-.4, 38}, {.02, 41}, {.42, 37}, {.85, 31}, {1.25, 23}};
        int claro = pl(0x6ad08a), medio = pl(0x3a9a70), osc = pl(0x24645c);
        for (int i = 0; i < hojas.length; i++) {
            double a0 = hojas[i][0] + .045 * onda(.2, i * .11), largo = hojas[i][1];
            for (int k = 0; k <= largo; k++) {
                double u = k / largo;
                double a = a0 * (1 + u * .65);
                double x = cx + Math.sin(a) * k * .92, y = cy - Math.cos(a) * k;
                double r = u < .3 ? .2 : Math.sin((u - .3) / .7 * Math.PI) * 3.6;
                for (int w = (int) -r; w <= r; w++) {
                    int c = w == 0 ? claro : (w < 0) == (a0 < 0) ? medio : osc;
                    if (Math.abs(w) >= 2 && k % 4 == 0) continue;
                    out.punto((int) Math.round(x + Math.cos(a) * w), (int) Math.round(y + Math.sin(a) * w), c);
                }
            }
        }
    }

    /** Bocinas y luces de la grabadora. */
    private void boceto() {
        int x = 49, y = BARDA - 11;
        double golpe = Math.pow(1 - paso(1.6, 0), 2);
        for (int k = 0; k < 2; k++) {
            int cx = x + 4 + k * 17;
            int r = golpe > .5 ? 3 : 2;
            for (int j = -3; j <= 3; j++) for (int i = -3; i <= 3; i++) {
                double d = Math.sqrt(i * i + j * j);
                if (d <= 3.4) out.punto(cx + i, y + 7 + j, d > 2.6 ? pl(0xc8c0d8) : d < r - 1 ? pl(0x8a80a8) : pl(0x1c1634));
            }
        }
        for (int i = 0; i < 8; i++) {
            int alto = 1 + (int) ((.5 + .5 * onda(1.6 + i % 3 * .8, i * .23)) * 3.4);
            for (int j = 0; j < alto; j++) out.punto(x + 9 + i, y + 5 - j, j > 2 ? 0xff5070 : j > 1 ? 0xffd050 : 0x50ffa0);
        }
    }

    private void persona() {
        String ll = "pPhHDcCsjJktxX";
        int[] col = {0xd8d0f0, 0xffffff, 0x94584a, 0xd08a64, 0x5e3440, 0xff5f9a, 0xff9ac0, 0xe8b090, 0x6a62c0, 0x8f88e8, 0x443c88, 0x3a4470, 0xff4f8a, 0xffb0d0};
        int y = BARDA + 3 - Sprites.CUERPO.length;
        // sombra sobre la barda
        for (int x = PX - 2; x < PX + 30; x++) out.mezcla(x, BARDA + 3, 0x0a0618, .4);
        double g = paso(.8, 0);
        int cabeceo = g < .28 ? 1 : 0;
        int ladea = (int) Math.round(.75 * onda(.2, .1));
        sprite(Sprites.CUERPO, PX, y, ll, col, 0, Sprites.CUERPO.length);
        sprite(Sprites.CORAZON, PX + 9, y + 9, ll, col, 0, 6);
        sprite(Sprites.CABEZA, PX + ladea, y - 15 + cabeceo, ll, col, 0, 16 - cabeceo);
    }

    private void gato() {
        String ll = "oOdiwexn";
        int[] col = {0xf09048, 0xffb870, 0xb85a34, 0xff98a8, 0xfff0e0, 0x9dff70, 0x1a1020, 0xff7a90};
        int y = BARDA + 3 - Sprites.GATO.length;
        for (int x = GX - 1; x < GX + 17; x++) out.mezcla(x, BARDA + 3, 0x0a0618, .4);
        // cola colgando de la barda
        for (int k = 0; k < 24; k++) {
            double u = k / 23.0;
            double cx = GX + 11 + u * 3 + Math.sin(u * 2.6 + 2 * Math.PI * paso(.27, 0)) * 4.2 * u + (u > .75 ? (u - .75) * 12 : 0);
            int cy = BARDA + k - (u > .82 ? (int) ((u - .82) * 16) : 0);
            for (int w = -1; w <= 1; w++) {
                int c = k % 6 > 3 ? 0xb85a34 : w < 0 ? 0xffb870 : 0xf09048;
                if (k > 20) c = 0xfff0e0;
                int q = pl(c);
                if (w == -1) q = Lienzo.mix(q, AMBAR, .3 * pal.noche);
                out.punto((int) Math.round(cx) + w, cy, q);
            }
        }
        double p = paso(1 / 15.0, .45);
        boolean ve = p < .22 || corrido - ultimoToque >= 0 && corrido - ultimoToque < 3.5;
        boolean cierra = ve && (p > .07 && p < .083 || p > .15 && p < .163);
        sprite(Sprites.GATO, GX, y, ll, col, 0, ve ? 3 : 9);
        if (ve) sprite(cierra ? Sprites.GATO_PARPADEO : Sprites.GATO_CARA, GX, y + 3, ll, col, 0, 6);
        sprite(Sprites.GATO, GX, y, ll, col, 9, Sprites.GATO.length);
        if (ve && !cierra && pal.noche > .3) {
            // ojos que brillan en lo oscuro
            int[][] ojos = {{4, 5}, {5, 5}, {4, 6}, {10, 5}, {11, 5}, {10, 6}};
            for (int i = 0; i < ojos.length; i++) out.mezcla(GX + ojos[i][0], y + ojos[i][1], 0xb8ff80, .8 * pal.noche);
        }
        // orejita que se mueve
        double o = paso(1 / 5.0, .3);
        if (o < .03 || o > .06 && o < .09) {
            out.punto(GX + 12, y, lugar(GX + 15, y));
            out.punto(GX + 13, y + 1, pl(0xf09048));
        }
    }

    private int lugar(int x, int y) {
        return out.lee(x, y);
    }

    private void notas() {
        int[] cs = {CIAN, ROSA, AMBAR, VERDE};
        for (int i = 0; i < 3; i++) {
            double p = paso(.2, i / 3.0);
            int x = (int) Math.round(56 - 20 * p + 4 * Math.sin(p * 9 + i * 2)), y = (int) Math.round(BARDA - 18 - p * 44);
            double a = Math.min(1, Math.min(p * 6, (1 - p) * 2.2));
            int c = cs[i];
            out.mezcla(x, y, c, a);
            out.mezcla(x + 1, y, c, a);
            out.mezcla(x, y + 1, c, a);
            out.mezcla(x + 1, y + 1, c, a);
            for (int k = 1; k < 6; k++) out.mezcla(x + 2, y + 1 - k, c, a);
            if (i == 1) {
                for (int k = 0; k < 4; k++) out.mezcla(x + 2 + k, y - 4, c, a);
                for (int k = 1; k < 6; k++) out.mezcla(x + 6, y + 1 - k, c, a);
                out.mezcla(x + 4, y, c, a);
                out.mezcla(x + 5, y, c, a);
                out.mezcla(x + 4, y + 1, c, a);
                out.mezcla(x + 5, y + 1, c, a);
            } else {
                out.mezcla(x + 3, y - 3, c, a);
                out.mezcla(x + 4, y - 2, c, a);
            }
        }
    }

    private void taza() {
        int x = 173, y = BARDA - 5;
        int a = pl(0xf0e8f8), b = pl(0xb0a0c8);
        out.rect(x, y, 7, 7, a);
        out.rect(x + 5, y, 2, 7, b);
        out.linea(x, y + 3, x + 6, y + 3, pl(0xff5f9a));
        out.linea(x + 1, y, x + 5, y, pl(0x6a3a30));
        out.punto(x + 7, y + 2, b);
        out.punto(x + 8, y + 3, b);
        out.punto(x + 7, y + 5, b);
        out.punto(x + 8, y + 4, b);
        for (int k = 0; k < 15; k++) {
            double p = paso(.33, k / 15.0);
            int sx = (int) Math.round(x + 3 + Math.sin(p * 7 + k * .1) * (1 + p * 2.2));
            out.mezcla(sx, (int) (y - 1 - p * 17), 0xf0e8ff, .5 * (1 - p));
        }
    }

    /** Mini juego que se juega solo: nave, balas y marcianitos. */
    private void pantallaMaquinita(int x, int y) {
        int w = 25, h = 18;
        int lado = onda(1 / 7.5, 0) > 0 ? 0 : 1;
        int ox = (int) Math.round(2.5 * onda(1 / 5.0, 0));
        int brinco = paso(1, 0) < .5 ? 0 : 1;
        for (int f = 0; f < 2; f++) for (int i = 0; i < 4; i++) {
            int ex = x + 4 + i * 5 + ox, ey = y + 2 + f * 5;
            int c = f == 0 ? 0xff5fa8 : 0x5dffa0;
            out.punto(ex, ey, c);
            out.punto(ex + 2, ey, c);
            for (int k = 0; k < 3; k++) out.punto(ex + k, ey + 1, c);
            out.punto(ex + (brinco == 0 ? 0 : 1), ey + 2, c);
            if (brinco == 0) out.punto(ex + 2, ey + 2, c);
        }
        int nx = x + 12 + (int) Math.round(7 * onda(2 / 15.0, .2));
        out.linea(nx - 1, y + h - 2, nx + 1, y + h - 2, 0x7ae8ff);
        out.punto(nx, y + h - 3, 0xffffff);
        double b = paso(1.2, 0);
        int by = (int) (y + h - 4 - b * 8);
        out.punto(nx, by, 0xfff080);
        for (int j = 0; j < h; j += 2) for (int i = 0; i < w; i++) out.mezcla(x + i, y + j, 0x000010, .22);
        out.brillo(x + 12, y + 9, 30, lado == 0 ? 0x6a70ff : 0xa060ff, .2 * (.3 + .7 * pal.noche));
        // marquesina del mueble
        int c = neon(ROSA, .8 + .2 * onda(.5, 0));
        for (int i = 0; i < 24; i++) {
            boolean on = (i - (int) (paso(.8, 0) * 6) + 60) % 6 < 3;
            out.punto(x + i, y - 9, neon(AMBAR, on ? 1 : .3));
            out.punto(x + i, y - 4, neon(AMBAR, on ? .3 : 1));
        }
        String[] s = {"x...xxx..xxx", "x...x.x..x..", "x...x.x..x..", "xxx.xxx..xxx"};
        for (int i = 0; i < 5; i++) out.rect(x + 2 + i * 4 + (i > 1 ? 1 : 0), y - 7, 2, 2, c);
    }

    private void luciernagas() {
        if (pal.noche < .4) return;
        for (int i = 0; i < 9; i++) {
            double a = Lienzo.azar(i, 1, 70), b = Lienzo.azar(i, 2, 70);
            double x = 8 + a * 224 + 9 * onda(.08 + b * .1, a), y = 446 + b * 62 + 6 * onda(.11 + a * .1, b);
            double f = Math.max(0, onda(.2 + a * .25, b + .2)) * pal.noche;
            if (f < .15) continue;
            out.mezcla((int) x, (int) y, 0xe8ff90, f);
            out.brillo(x, y, 4, 0xa8e860, .4 * f);
        }
    }
}
