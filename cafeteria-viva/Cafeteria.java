package com.pixelsociety.fondovivo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * La cafeteria en 2.5D: un dia completo atendiendo.
 *
 * El local esta pintado de dia y de noche con el mismo encuadre y aqui se mezclan segun la hora. La gente, las mesas, el
 * gato y el perro son volumenes: cada pixel sabe a que profundidad esta, asi que la barra tapa al barista, la mesa tapa las
 * piernas y las jardineras tapan a quien pasa por atras. Todo da la vuelta al ciclo sin brincos.
 */
final class Cafeteria {
    static final int W = 480, H = 1040;
    static final double T = 86, CIERRA = 76, ABRE = 83.5;
    /** Lo que pasa en el dia: el gato se roba un pan, llueve, sale el arcoiris y hay musica en vivo. */
    static final double ROBO = 15, LLUEVE = 25, ESCAMPA = 38.5, MUSICA = 47.5, FIN_MUSICA = 66.4;
    private static final int OX = 240, OY = 600, CORRE = 187;
    private static final double D = Math.sqrt(.5), E = 1.4, V = 78, PI = Math.PI;

    final int[] px = new int[W * H];
    double t, h, w, luz, nub, lluvia, mojado, musica, fiesta = -99;

    private final int[] dia = new int[W * H], noche = new int[W * H], apagado = new int[W * H], gris = new int[W * H];
    private final byte[] zona = new byte[W * H];
    private final float[] fondoZ = new float[W * H], farol = new float[W * H];
    private final boolean[] vidrio = new boolean[W * H];
    private final Volumen v = new Volumen(W, H, .5), muebles = new Volumen(W, H, .5);
    private final int[] ambiente = new int[256];
    private final boolean[] muebleAfuera = new boolean[256];
    private int grupo, gruposMuebles, ambDentro, ambFuera;

    Cafeteria(int[] d, int[] n, int[] m) {
        Arrays.fill(fondoZ, -1e9f);
        int[][] faroles = {{51, 808}, {135, 853}, {214, 888}, {266, 888}, {437, 808}};
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int i = y * W + x, j = (y - CORRE) * W + x;
            int z = y < CORRE ? 1 : m[j] & 255;
            zona[i] = (byte) z;
            if (z == 1) continue;
            dia[i] = d[j] & 0xffffff;
            noche[i] = n[j] & 0xffffff;
            int a = dia[i], g = ((a >> 16 & 255) * 30 + (a >> 8 & 255) * 59 + (a & 255) * 11) / 100;
            apagado[i] = Lienzo.mul(Lienzo.mix(a, g * 0x10101, .4), 0x3a4880);
            double f = 0;
            for (int[] q : faroles) f = Math.max(f, 1 - Mundo.suave(.12, 1, Math.hypot(x - q[0], (y - q[1] - 14) * 1.25) / 78));
            farol[i] = (float) f;
            // fuego pintado: se cambia por uno que se mueve
            int c = noche[i];
            if (x > 23 && x < 47 && y > 625 && y < 680 && (c >> 16 & 255) > 120 && (c >> 16 & 255) > (c & 255) * 2.2) {
                noche[i] = Lienzo.mix(Lienzo.mul(dia[i], 0xff9048), 0x8a2c10, .35);
            }
            // profundidad de lo que tapa a la gente
            double s = (x + .5 - OX) / D, X, Y;
            if (z == 2) { Y = 468; X = Y + s; }
            else if (z == 3 || z == 4) { X = 468; Y = X - s; }
            else if (z == 5) { Y = 14; X = Y + s; }
            else continue;
            fondoZ[i] = (float) ((X + Y) * D * v.cos + ((X + Y) * D * v.sen - (y + .5 - OY)) / v.cos * v.sen);
        }
        // el local sin sol ni sombras, para cuando se nubla: la pintura de noche aclarada hasta igualar a la de dia
        double[] sd = new double[3], sn = new double[3];
        for (int i = 0; i < dia.length; i++) if (zona[i] != 1) for (int k = 0; k < 3; k++) {
            sd[k] += dia[i] >> k * 8 & 255;
            sn[k] += noche[i] >> k * 8 & 255;
        }
        for (int i = 0; i < dia.length; i++) if (zona[i] != 1) {
            for (int k = 0; k < 3; k++) gris[i] |= (int) Math.min(255, (noche[i] >> k * 8 & 255) * (.35 + .55 * sd[k] / (sn[k] + 1))) << k * 8;
            int x = i % W, y = i / W;
            boolean ventana = arco(x, y, 91, 25.5, 516, 600.5) || arco(x, y, 162.7, 30.5, 479, 560);
            vidrio[i] = ventana && brilla(dia[i]) > 140 && brilla(noche[i]) < 100;
            int claro = Lienzo.mul(Lienzo.mix(dia[i], brilla(dia[i]) * 0x10101, .55), 0xa8bcd0);      // afuera sigue siendo de dia
            if (ventana && brilla(dia[i]) > brilla(noche[i]) + 25 && brilla(noche[i]) < 105) gris[i] = claro;
        }
        System.arraycopy(fondoZ, 0, muebles.z, 0, fondoZ.length);
        ruta = new Ruta();
        amuebla();
        reparto();
    }

    /** Si el punto cae en una ventana: centro y medio ancho, donde empieza el arco y donde acaba, medidos en el centro. */
    private static boolean arco(int x, int y, double cx, double a, double alto, double bajo) {
        double u = (x + .5 - cx) / a, q = y + .5 + .5 * (x + .5 - cx);
        return Math.abs(u) < 1 && q < bajo && q > alto - 1.25 * a * Math.sqrt(1 - u * u);
    }

    private static int brilla(int c) { return ((c >> 16 & 255) * 30 + (c >> 8 & 255) * 59 + (c & 255) * 11) / 100; }

    static double pantallaX(double x, double y) { return OX + (x - y) * D; }
    static double pantallaY(double x, double y, double z) { return OY + (x + y) * D * .5 - z * .8660254; }

    private double onda(double porSegundo, double fase) { return Math.sin((t / T * Math.round(porSegundo * T) + fase) * 2 * PI); }
    private double paso(double porSegundo, double fase) { double f = t / T * Math.round(porSegundo * T) + fase; return f - Math.floor(f); }
    private static double suave(double a, double b, double x) { return Mundo.suave(a, b, x); }
    private static double entre(double a, double b, double f) { return a + (b - a) * f; }

    // ---------------------------------------------------------------- hora

    private static final double[] SEG = {0, 42, CIERRA, T}, RELOJ = {6.5, 17.5, 22.8, 30.5};

    /** El dia va despacio, la tarde mas; la madrugada, con el local cerrado, se pasa volando. */
    static double hora(double t) {
        double s = 0;
        for (int i = -10; i <= 10; i++) {
            double u = t + i * .14, v = Math.floor(u / T);
            u -= v * T;
            int k = u < SEG[1] ? 0 : u < SEG[2] ? 1 : 2;
            s += 24 * v + entre(RELOJ[k], RELOJ[k + 1], (u - SEG[k]) / (SEG[k + 1] - SEG[k]));
        }
        return s / 21;
    }

    private static final double[] HORAS = {0, 5, 6.1, 7.2, 9.5, 16, 17.8, 18.9, 19.8, 21, 24};
    private static final int[] ARRIBA = {0x080d2a, 0x0a1034, 0x34407c, 0x5c9cd8, 0x4aa2e4, 0x4a9cdc, 0x5c86cc, 0x4c3c88, 0x1e1a50, 0x0a0f32, 0x080d2a},
            ABAJO = {0x1a2350, 0x222a60, 0xe08c86, 0xffdcae, 0xc4e8f6, 0xc8e6f0, 0xffcf92, 0xff8258, 0x8c4474, 0x242858, 0x1a2350},
            MEDIO = {0x101738, 0x141c48, 0x8a6a9c, 0xa6cce8, 0x88c6ee, 0x8cc6ea, 0xc4bcd0, 0xc85c80, 0x502c66, 0x161b42, 0x101738},
            TINTE = {0x8088c0, 0x8088c0, 0xd0a8b8, 0xffe6cc, 0xffffff, 0xffffff, 0xffe2b4, 0xf0a48c, 0xa888b0, 0x8088c0, 0x8088c0},
            NUBE = {0x242b5a, 0x242b5a, 0xe89aa0, 0xfff0dc, 0xffffff, 0xffffff, 0xffe4c0, 0xff9a78, 0x784a80, 0x2b3062, 0x242b5a};

    private static int tabla(int[] c, double h) {
        int i = 0;
        while (i < HORAS.length - 2 && h >= HORAS[i + 1]) i++;
        return Lienzo.mix(c[i], c[i + 1], suave(HORAS[i], HORAS[i + 1], h));
    }

    // ---------------------------------------------------------------- cuadro

    void dibuja(double seg) {
        t = ((seg % T) + T) % T;
        h = ((hora(t) % 24) + 24) % 24;
        w = 1 - suave(5.6, 7.4, h) + suave(17.6, 20, h);
        luz = 1 - suave(CIERRA - .15, CIERRA + .15, t) + suave(ABRE - .15, ABRE + .15, t);      // abren antes de que amanezca
        nub = suave(LLUEVE - 3, LLUEVE + .8, t) - suave(ESCAMPA - .6, ESCAMPA + 3, t);
        lluvia = suave(LLUEVE - .3, LLUEVE + 1.6, t) - suave(ESCAMPA - 2, ESCAMPA + .3, t);
        mojado = suave(LLUEVE, LLUEVE + 3, t) - suave(ESCAMPA + 5, ESCAMPA + 17, t);
        musica = suave(MUSICA, MUSICA + .8, t) - suave(FIN_MUSICA - .8, FIN_MUSICA, t);
        int ti = Lienzo.mix(tabla(TINTE, h), 0xb8c4d6, nub * .75);
        ambDentro = Lienzo.mix(Lienzo.mix(ti, 0xffffff, .35 - .1 * nub), Lienzo.mix(0x4a5690, 0xffe0bc, luz), w);
        ambFuera = Lienzo.mix(ti, Lienzo.mix(0x7a7ab0, 0xd8b8b8, luz), w);
        cielo();
        for (int i = CORRE * W; i < px.length; i++) {
            if (zona[i] == 1) continue;
            int c = Lienzo.mul(nub <= 0 ? dia[i] : nub >= 1 ? gris[i] : Lienzo.mix(dia[i], gris[i], nub), ti);
            if (w > 0) {
                double l = Math.max(luz, farol[i]);
                c = Lienzo.mix(c, l <= 0 ? apagado[i] : l >= 1 ? noche[i] : Lienzo.mix(apagado[i], noche[i], l), w);
            }
            px[i] = c;
        }
        fuego();
        vapor();
        gotasEnVidrio();
        banquetaMojada();
        v.empieza(muebles);
        for (int i = 1; i <= gruposMuebles >> 4; i++) ambiente[i] = muebleAfuera[i] ? ambFuera : ambDentro;
        grupo = gruposMuebles;
        sombras = true;
        gente();
        sombras = false;
        gente();
        v.contorno(fondoZ, 0x140a12);
        for (int i = CORRE * W; i < px.length; i++) {
            int c = v.color[i];
            if (v.id[i] == 0) {
                if (c >> 24 != 0) px[i] = Lienzo.mix(px[i], c & 0xffffff, .88);
                continue;
            }
            c &= 0xffffff;
            px[i] = v.luce[i] ? c : Lienzo.mul(c, ambiente[v.id[i] >> 4 & 255]);
        }
        charcos();
        luces();
        gotas();
        for (Encima e : encima) e.pinta();
        encima.clear();
    }

    private interface Encima { void pinta(); }
    private final List<Encima> encima = new ArrayList<Encima>();

    private void punto(int x, int y, int c, double a) {
        if (x < 0 || y < 0 || x >= W || y >= H) return;
        int i = y * W + x;
        px[i] = a >= 1 ? c : Lienzo.mix(px[i], c, a);
    }

    private void brillo(double cx, double cy, double r, int c, double f) {
        for (int y = Math.max(0, (int) (cy - r)); y <= Math.min(H - 1, cy + r); y++) for (int x = Math.max(0, (int) (cx - r)); x <= Math.min(W - 1, cx + r); x++) {
            double d = Math.hypot(x + .5 - cx, y + .5 - cy) / r;
            if (d >= 1) continue;
            double a = (1 - d) * (1 - d) * f;
            a = Math.floor(a * 24 + Lienzo.bayer(x, y)) / 24;
            int i = y * W + x, p = px[i];
            px[i] = Math.min(255, (int) ((p >> 16 & 255) + (c >> 16 & 255) * a)) << 16 | Math.min(255, (int) ((p >> 8 & 255) + (c >> 8 & 255) * a)) << 8 | Math.min(255, (int) ((p & 255) + (c & 255) * a));
        }
    }

    private void disco(double cx, double cy, double r, int c, int l) { disco(cx, cy, r, c, l, 1); }

    private void disco(double cx, double cy, double r, int c, int l, double a) {
        for (int y = (int) (cy - r); y <= cy + r; y++) for (int x = (int) (cx - r); x <= cx + r; x++) {
            double dx = x + .5 - cx, dy = y + .5 - cy, d = dx * dx + dy * dy;
            if (d < r * r) punto(x, y, -dx - dy > r * .35 ? l : c, a);
        }
    }

    private void cielo() {
        int a = tabla(ARRIBA, h), b = tabla(ABAJO, h), m = tabla(MEDIO, h);
        a = Lienzo.mix(a, 0x4c5a72, nub * .92);
        m = Lienzo.mix(m, 0x76859a, nub * .92);
        b = Lienzo.mix(b, 0xa2aebb, nub * .92);
        for (int y = 0; y < 480; y++) {
            double f0 = Math.pow(Math.min(1, y / 440.0), 1.2) * 18;
            for (int x = 0; x < W; x++) {
                double f = Math.min(1, Math.floor(f0 + Lienzo.bayer(x, y)) / 18);
                px[y * W + x] = f < .55 ? Lienzo.mix(a, m, f / .55) : Lienzo.mix(m, b, (f - .55) / .45);
            }
        }
        double est = suave(.55, 1, w);
        if (est > 0) for (int i = 0; i < 190; i++) {
            int x = (int) (Lienzo.azar(i, 1, 5) * W), y = (int) (Math.pow(Lienzo.azar(i, 2, 5), 1.3) * 430);
            double q = est * (.3 + .7 * Lienzo.azar(i, 3, 5)) * (.7 + .3 * onda(.4 + .6 * Lienzo.azar(i, 4, 5), i * .37));
            punto(x, y, 0xfff6e0, q);
            if (i % 12 == 0) for (int k = -1; k < 2; k += 2) {
                punto(x + k, y, 0xc8d4ff, q * .5);
                punto(x, y + k, 0xc8d4ff, q * .5);
            }
        }
        double s = (h - 6) / 13;
        if (s > 0 && s < 1) {
            double x = 20 + s * 440, y = 400 - Math.sin(PI * s) * 305;
            int c = Lienzo.mix(0xff9a50, 0xfff2b8, suave(0, .35, Math.sin(PI * s)));
            brillo(x, y, 110, c, .4 * (1 - nub));
            disco(x, y, 19, c, Lienzo.mix(c, 0xffffff, .5), 1 - nub);
        }
        double u = ((h < 12 ? h + 24 : h) - 19) / 11.4;
        if (u > 0 && u < 1) {
            double x = 30 + u * 420, y = 330 - Math.sin(PI * u) * 235;
            brillo(x, y, 90, 0x8fa4ff, .3);
            disco(x, y, 18, 0xf4eed4, 0xfffbec);
            disco(x + 6, y + 4, 3.6, 0xd6ceb4, 0xd6ceb4);
            disco(x - 6, y - 5, 2.8, 0xdcd4bc, 0xdcd4bc);
            disco(x - 3, y + 8, 2.3, 0xd6ceb4, 0xd6ceb4);
        }
        arcoiris();
        int n = Lienzo.mix(tabla(NUBE, h), 0x8a97aa, nub * .9), ns = Lienzo.mix(n, a, .34);
        double[][] negras = {{20, 60, 2.2}, {210, 130, 2.6}, {430, 70, 2.3}, {600, 190, 2.5}, {120, 260, 2.1}, {350, 300, 2.4}, {700, 330, 2.2}};
        if (nub > 0) for (int i = 0; i < negras.length; i++) nube((negras[i][0] + paso(1 / T, .4) * 800) % 800 - 240, negras[i][1], negras[i][2], i + 9, Lienzo.mix(n, 0x6a778c, .6), Lienzo.mix(ns, 0x4c5a72, .5), .85 * nub);
        double[][] nubes = {{60, 90, 1.5}, {300, 160, 1.1}, {520, 250, 1.6}, {690, 120, 1}, {180, 330, 1.2}};
        for (int i = 0; i < nubes.length; i++) nube((nubes[i][0] + paso(1 / T, 0) * 800) % 800 - 190, nubes[i][1], nubes[i][2], i, n, ns, entre(.95, .5, w));
        fugaz();
        if (lluvia > 0) for (int i = 0; i < 300; i++) {          // la lluvia que se ve atras del local
            double p = paso(1.5 + .5 * Lienzo.azar(i, 1, 71), Lienzo.azar(i, 2, 71)), x = Lienzo.azar(i, 3, 71) * (W + 90) - p * 90, y = p * 620 - 40;
            for (int k = 0; k < 13; k++) punto((int) (x - k * .18), (int) y + k, 0xd4e0ee, lluvia * (.16 + .24 * Lienzo.azar(i, 4, 71)));
        }
        if (h > 7.5 && h < 18.4 && nub < .5) for (int i = 0; i < 6; i++) {
            double p = paso(3 / T, .2) * 1.2, x = -40 + p * 600 - i * 14 - (i % 2) * 6, y = 240 - p * 90 + Math.abs(i - 2) * 9;
            int al = paso(2.2, i * .23) < .5 ? -2 : 1, c = Lienzo.mix(0x2e3854, a, .2);
            for (int k = -3; k <= 3; k++) punto((int) x + k, (int) y + (Math.abs(k) > 1 ? al : Math.abs(k) == 1 && al < 0 ? -1 : 0), c, 1);
        }
    }

    private void nube(double cx, double cy, double g, int s, int c, int som, double a) {
        int x0 = (int) cx;
        for (int y = (int) (cy - 22 * g); y <= cy; y++) for (int x = x0 - 6; x < x0 + 106 * g; x++) {
            double alto = 0;
            for (int i = 0; i < 6; i++) {
                double bx = (10 + i * 15) * g, br = (8 + 12 * Lienzo.azar(s, i, 44) * (i > 0 && i < 5 ? 1 : .4)) * g, d = (x + .5 - x0 - bx) / (br * 1.25);
                if (d * d < 1) alto = Math.max(alto, Math.sqrt(1 - d * d) * br);
            }
            double k = cy - y;
            if (k > alto || y < 0) continue;
            punto(x, y, k < 3.5 * g && Lienzo.bayer(x, y) < .8 ? som : c, a);
        }
    }

    // ---------------------------------------------------------------- lluvia

    private void arcoiris() {
        double f = suave(ESCAMPA - .5, ESCAMPA + 2.5, t) - suave(ESCAMPA + 9, ESCAMPA + 13, t);
        if (f <= 0) return;
        int[] c = {0xff5a5a, 0xff9c48, 0xffe058, 0x6cd878, 0x58b4f8, 0x9a78f0};
        for (int y = 120; y < 480; y++) for (int x = 0; x < W; x++) {
            double d = Math.hypot(x - 216, (y - 500) * 1.02) - 262;
            if (d < 0 || d >= 48) continue;
            int k = (int) d / 8;
            double borde = Math.min(1, Math.min(d, 48 - d) / 7);
            punto(x, y, c[5 - k], f * .42 * borde * suave(480, 300, y));
        }
    }

    private void fugaz() {
        double e = (t - CIERRA - 3.2) / .75;
        if (e < 0 || e > 1) return;
        double x = 380 - e * 190, y = 70 + e * 80;
        for (int i = 0; i < 46; i++) punto((int) (x + i), (int) (y - i * .42), 0xfff8e0, (1 - i / 46.0) * Math.sin(PI * e));
        disco(x, y, 1.8, 0xffffff, 0xffffff);
    }

    /** Donde topan las jardineras con la banqueta. De ahi para abajo es la calle. */
    private static double orilla(double x) { return 934 - .5 * Math.abs(x - 240); }

    private void gotasEnVidrio() {
        if (mojado <= 0) return;
        for (int i = 0; i < 90; i++) {
            double p = paso(.16 + .3 * Lienzo.azar(i, 1, 81), Lienzo.azar(i, 2, 81));
            int x = 60 + (int) (Lienzo.azar(i, 3, 81) * 136), y = (int) (425 + p * 235 + 2 * Math.sin(p * 40)), n = 3 + i % 5;
            for (int k = 0; k < n; k++) {
                int q = (y + k) * W + x;
                if (vidrio[q]) px[q] = Lienzo.mix(px[q], 0xeaf2fa, mojado * (.2 + .6 * k / n));
            }
        }
    }

    private static final int[][] LAMPARAS = {{51, 850}, {135, 894}, {214, 933}, {266, 933}, {437, 850}};

    /** La orilla de las jardineras trae pegados pedacitos de banqueta. */
    private static boolean piedra(int c) { return brilla(c) > 100 && (c >> 16 & 255) - (c & 255) < 70 && (c >> 8 & 255) > (c & 255) - 26; }

    private void banquetaMojada() {
        if (mojado <= 0) return;
        for (int x = 0; x < W; x++) for (int y = (int) orilla(x) - 24; y < H; y++) {
            int i = y * W + x;
            if (zona[i] == 0 && y > orilla(x) + 1 || piedra(dia[i])) px[i] = Lienzo.mix(px[i], Lienzo.mul(px[i], 0x8c98b0), mojado * .8);
        }
        double f = mojado * Math.max(w, nub);
        for (int[] l : LAMPARAS) for (int k = 0; k < 52; k++) {
            double a = f * (1 - k / 52.0) * (.55 + .45 * Math.sin(k * 1.1 + t / T * 2 * PI * 90));
            int dx = (int) Math.round(1.6 * Math.sin(k * .7 + t / T * 2 * PI * 60));
            for (int x = -4; x <= 4; x++) punto(l[0] + x + dx, l[1] + k, 0xffc468, a * .62 * (1 - Math.abs(x) / 5.0));
        }
    }

    /** x, y y ancho de cada charco. */
    private static final double[][] CHARCOS = {{104, 896, 25}, {312, 932, 27}, {398, 888, 17}, {78, 972, 36}, {214, 1012, 40}, {402, 968, 38}};

    private void charcos() {
        if (mojado <= 0) return;
        int cielo = Lienzo.mix(Lienzo.mix(tabla(ABAJO, h), tabla(MEDIO, h), .5), 0x9cabbc, nub * .9);
        double noct = Math.max(w, nub * .5);
        for (double[] c : CHARCOS) {
            double r = c[2] * (.35 + .65 * mojado);
            for (int y = (int) (c[1] - r * .7); y <= c[1] + r * .7; y++) for (int x = (int) (c[0] - r * 1.4); x <= c[0] + r * 1.4; x++) {
                if (x < 0 || x >= W || y >= H) continue;
                int i = y * W + x;
                if (zona[i] != 0 || y < orilla(x) + 2 || v.id[i] != 0) continue;
                double a = Math.atan2((y - c[1]) * 2, x - c[0]), d = Math.hypot(x - c[0], (y - c[1]) * 2) / (r * (1 + .1 * Math.sin(a * 2 + c[0]) + .05 * Math.sin(a * 3 + c[1])));
                if (d > 1) continue;
                if (d > .93) {
                    px[i] = Lienzo.mix(px[i], 0x141828, .3 * mojado);
                    continue;
                }
                // el cielo de cabeza: claro arriba, y unas rayitas de luz que se mueven
                double f = (y - c[1]) / r, raya = Math.sin(y * 1.9 + x * .05 + t / T * 2 * PI * 40);
                int agua = Lienzo.mix(Lienzo.mix(px[i], 0x26324c, .45), cielo, .62 - .28 * f);
                if (raya > .86 && Math.abs(Math.sin(x * .11 + y)) > .45) agua = Lienzo.mix(agua, 0xffffff, .22);
                for (int[] l : LAMPARAS) {
                    double k = 1 - Math.abs(x - l[0] - 2 * Math.sin(y * .8 + t * 3)) / 7;
                    if (k > 0) agua = Lienzo.mix(agua, 0xffc468, k * .6 * noct * Math.max(0, 1 - (y - l[1]) / 130.0));
                }
                px[i] = Lienzo.mix(px[i], agua, Math.min(1, mojado * 1.5));
            }
        }
    }

    private void onda(double x, double y, double r, double a) {
        for (int i = 0; i < 20; i++) {
            double g = i / 20.0 * 2 * PI;
            punto((int) Math.round(x + Math.cos(g) * r), (int) Math.round(y + Math.sin(g) * r * .5), 0xe4eef8, a);
        }
    }

    /** Si ahi se ve la lluvia: la calle, las jardineras y quien anda afuera; adentro del local no llueve. */
    private boolean moja(int x, int y) {
        if (x < 0 || x >= W || y < CORRE || y >= H) return false;
        int i = y * W + x, z = zona[i];
        if (v.id[i] != 0) return ambiente[v.id[i] >> 4 & 255] == ambFuera;
        return z == 2 || z == 3 || z == 4 || z == 0 && y > orilla(x);
    }

    /** Las gotas de la calle: cada una cae en su lugar y salpica. */
    private void gotas() {
        if (lluvia <= 0) return;
        for (int i = 0; i < 260; i++) {
            double n = Math.round(1.5 * T), u = t / T * n + Lienzo.azar(i, 1, 91);
            int k = (int) (Math.floor(u) % n);
            double p = u - Math.floor(u), x = Lienzo.azar(i, k, 92) * W, y0 = orilla(x) + 4, y = y0 + Lienzo.azar(i, k, 93) * (H - y0);
            if (p < .5) {
                double yy = y - (1 - p / .5) * 260;
                for (int j = 0; j < 15; j++) if (yy + j < y) {
                    int a = (int) (x + (y - yy) * .16 - j * .16), b = (int) yy + j;
                    if (moja(a, b)) punto(a, b, 0xdce8f4, lluvia * .4);
                }
            } else if (p < .85) {
                double q = (p - .5) / .35;
                onda(x, y, 1 + q * 4.5, lluvia * .6 * (1 - q));
                if (q < .5) punto((int) x, (int) (y - 3 * q * 2), 0xffffff, lluvia * .7);
            }
        }
    }

    // ---------------------------------------------------------------- fuego, vapor, luces

    private double lumbre() {
        return luz * Math.max(Math.max(suave(16.5, 17.5, h), nub), 1 - suave(8, 9, h));
    }

    private void fuego() {
        double f = lumbre();
        if (f <= 0) return;
        for (int x = 25; x < 43; x++) {
            double c = (x - 34) / 9.5, base = 668 - (x - 25) * .5;
            double alto = f * (1 - c * c) * (17 + 5 * onda(1.9, x * .11) + 4 * onda(3.1, -x * .19) + 3 * onda(4.7, x * .33));
            for (int k = 0; k < alto; k++) {
                double q = k / alto + Math.abs(c) * .3;
                punto(x, (int) Math.round(base - k), q < .3 ? 0xfff3b0 : q < .58 ? 0xffc23c : q < .85 ? 0xff7a1e : 0xd8401a, 1);
            }
        }
        for (int i = 0; i < 5; i++) {
            double p = paso(.7 + .1 * i, i * .29);
            punto((int) (29 + i * 2.6 + Math.sin(p * 9 + i) * 2), (int) (656 - p * 20), 0xffc860, f * (1 - p));
        }
    }

    private void luces() {
        double f = lumbre();
        if (f > 0) brillo(50, 690, 74 + 3 * onda(2.3, 0) + 2 * onda(3.7, .3), 0xff8a30, f * (.2 + .2 * w));
        if (musica > 0) brillo(pantallaX(BANCO[0], BANCO[1]), pantallaY(BANCO[0], BANCO[1], 30), 60, 0xffc070, .3 * musica * w);
        double k = Math.max(w, nub * .6) * luz;
        if (k > 0) for (double[] m : MESAS) brillo(pantallaX(m[0], m[1]), pantallaY(m[0], m[1], 44), 34 + onda(1.7, m[0]), 0xff9c40, .22 * k);
        if (w > 0) {
            int[][] q = {{51, 804}, {135, 849}, {214, 884}, {266, 884}, {437, 804}};
            for (int[] c : q) brillo(c[0], c[1], 30, 0xffb048, .3 * w);
        }
    }

    private void vapor() {
        for (double[] c : cafes) {
            double e = t - c[0];
            if (e < 0 || e > 2.2) continue;
            for (int i = 0; i < 20; i++) {
                double p = paso(.9, i / 20.0), f = Math.min(1, e * 3) * Math.min(1, (2.2 - e) * 2);
                humo(326 + Math.sin(p * 6 + i) * (2 + p * 7), 552 - p * 42, 1.8 + p * 4, .32 * (1 - p) * f);
            }
        }
    }

    private void humo(double cx, double cy, double r, double a) {
        for (int y = (int) (cy - r); y <= cy + r; y++) for (int x = (int) (cx - r); x <= cx + r; x++)
            if ((x + .5 - cx) * (x + .5 - cx) + (y + .5 - cy) * (y + .5 - cy) < r * r) punto(x, y, 0xffffff, a);
    }

    private void humito(final double X, final double Y, final double z) {
        encima.add(new Encima() { public void pinta() {
            double x = pantallaX(X, Y), y = pantallaY(X, Y, z);
            for (int i = 0; i < 8; i++) {
                double p = paso(.6, i / 8.0);
                humo(x + Math.sin(p * 7 + X) * (1 + p * 2), y - p * 15, 1.1, .5 * (1 - p));
            }
        } });
    }

    // ---------------------------------------------------------------- lugares y rutas

    /** Centro de cada mesa. Las sillas van atras, para que se vean las caras. */
    static final double[][] MESAS = {{62, 205}, {92, 335}, {196, 296}, {300, 366}, {340, 112}};
    private static final int FIESTERA = 2;
    private static final double SILLA = 35;
    private static final double[] CAJA = {226, 62}, RECOGE = {56, 60}, ENTRA = {468, 268}, LLEGA = {511, 262}, SALE = {468, 308}, FUERA = {537, 304}, MESERA = {22, 110}, BANCO = {-16, 128}, BICI = {568, 338}, CHAROLA = {12, 66};
    private static final double FILA = 46, ACERA = 524, LEJOS = 140;

    private static double sx(int m, int s) { return MESAS[m][0] - (s == 0 ? SILLA : 0); }
    private static double sy(int m, int s) { return MESAS[m][1] - (s == 0 ? 0 : SILLA); }

    /** Busca camino esquivando mesas, sillas, barra y jardineras. */
    private static final class Ruta {
        static final int P = 6, NX = 150, NY = 150, X0 = -130, Y0 = -130;
        final boolean[] libre = new boolean[NX * NY];

        Ruta() {
            for (int j = 0; j < NY; j++) for (int i = 0; i < NX; i++) libre[j * NX + i] = pasa(X0 + i * P, Y0 + j * P);
        }

        static boolean pasa(double x, double y) {
            if (x > 548 || y > 548) return false;
            boolean acera = x > 500 || y > 500;
            if (acera) return Math.hypot(x - 492, y - 196) > 22;
            if (x > 440 && y > 244 && y < 332) return true;            // entrada
            if (x > 440 || y > 440) return false;
            if (y < 50 || x < -28 || x < 0 && y > 190 && y < 335) return false;
            if (Math.hypot(x - 14, y - 268) < 26 || Math.hypot(x - BANCO[0], y - BANCO[1]) < 18) return false;        // tapete del gato, banco
            for (int m = 0; m < MESAS.length; m++) {
                if (Math.hypot(x - MESAS[m][0], y - MESAS[m][1]) < 38) return false;
                for (int s = 0; s < 2; s++) if (Math.abs(x - sx(m, s)) < 24 && Math.abs(y - sy(m, s)) < 24) return false;
            }
            return true;
        }

        private static boolean recta(double ax, double ay, double bx, double by) {
            int n = (int) (Math.hypot(bx - ax, by - ay) / 3) + 1;
            for (int i = 0; i <= n; i++) if (!pasa(ax + (bx - ax) * i / n, ay + (by - ay) * i / n)) return false;
            return true;
        }

        private int cerca(double x, double y) {
            int mejor = -1;
            double d = 1e9;
            for (int k = 0; k < libre.length; k++) if (libre[k]) {
                double e = Math.hypot(X0 + k % NX * P - x, Y0 + k / NX * P - y);
                if (e < d) { d = e; mejor = k; }
            }
            return mejor;
        }

        double[][] ve(double ax, double ay, double bx, double by) {
            if (recta(ax, ay, bx, by)) return new double[][]{{ax, ay}, {bx, by}};
            int a = cerca(ax, ay), b = cerca(bx, by);
            double[] g = new double[libre.length];
            int[] de = new int[libre.length];
            Arrays.fill(g, 1e9);
            java.util.PriorityQueue<double[]> q = new java.util.PriorityQueue<double[]>(64, new java.util.Comparator<double[]>() {
                public int compare(double[] x, double[] y) { return Double.compare(x[0], y[0]); }
            });
            g[a] = 0;
            de[a] = -1;
            q.add(new double[]{0, a});
            while (!q.isEmpty()) {
                double[] c = q.poll();
                int k = (int) c[1];
                if (k == b) break;
                int i = k % NX, j = k / NX;
                for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                    int x = i + dx, y = j + dy, n = y * NX + x;
                    if (dx == 0 && dy == 0 || x < 0 || y < 0 || x >= NX || y >= NY || !libre[n]) continue;
                    double f = g[k] + Math.hypot(dx, dy);
                    if (f < g[n] - 1e-9) {
                        g[n] = f;
                        de[n] = k;
                        q.add(new double[]{f + Math.hypot(x - b % NX, y - b / NX), n});
                    }
                }
            }
            if (g[b] > 1e8) throw new IllegalStateException("sin camino a " + bx + "," + by);
            List<double[]> l = new ArrayList<double[]>();
            l.add(new double[]{bx, by});
            for (int k = b; k >= 0; k = de[k]) l.add(0, new double[]{X0 + k % NX * P, Y0 + k / NX * P});
            l.add(0, new double[]{ax, ay});
            List<double[]> r = new ArrayList<double[]>();
            int i = 0;
            r.add(l.get(0));
            while (i < l.size() - 1) {
                int j = l.size() - 1;
                while (j > i + 1 && !recta(l.get(i)[0], l.get(i)[1], l.get(j)[0], l.get(j)[1])) j--;
                r.add(l.get(j));
                i = j;
            }
            return r.toArray(new double[0][]);
        }
    }

    private final Ruta ruta;
    private final java.util.Map<String, double[][]> caminos = new java.util.HashMap<String, double[][]>();

    // ---------------------------------------------------------------- pasos

    private static final int CAMINA = 0, ESPERA = 1, PIDE = 2, RECIBE = 3, SENTADO = 4, SIRVE = 5, COBRA = 6, PREPARA = 7, TOMA = 8, TOCA = 9, APLAUDE = 10, MONTA = 11;
    private static final int LAP = 1, LIBRO = 2, PLATICA = 3, CEL = 4;
    static final int CAFE = 1, PAN = 2, PASTEL = 3, AMOR = 4, SUSTO = 5, NOTA = 6;

    static final class Paso {
        int tipo, cosa, modo, pide, mesa, lado;
        double dura, x0, y0, x1, y1, giro, servido, largo, v = V;
        double[][] via;
    }

    final class Actor {
        final Persona p = new Persona();
        final String nombre;
        final List<Paso> pasos = new ArrayList<Paso>();
        double t0, x, y, total, escala = E, v = V;
        int cosa, perro, paraguas;
        boolean nino, directo, guitarra, bici, periodico, globos;
        float[] giros;

        Actor(String nombre, double t0, double x, double y) {
            this.nombre = nombre;
            this.t0 = t0;
            this.x = x;
            this.y = y;
            actores.add(this);
        }

        double ahora() { return t0 + total; }

        private Paso pon(int tipo, double dura, double giro) {
            Paso q = new Paso();
            q.tipo = tipo;
            q.dura = dura;
            q.giro = giro;
            q.x0 = q.x1 = x;
            q.y0 = q.y1 = y;
            q.cosa = cosa;
            pasos.add(q);
            total += dura;
            return q;
        }

        Actor ve(double nx, double ny) {
            String k = x + "," + y + "," + nx + "," + ny;
            double[][] via = directo ? new double[][]{{x, y}, {nx, ny}} : caminos.get(k);
            if (via == null) caminos.put(k, via = ruta.ve(x, y, nx, ny));
            double l = 0;
            for (int i = 1; i < via.length; i++) l += Math.hypot(via[i][0] - via[i - 1][0], via[i][1] - via[i - 1][1]);
            if (l < 1) return this;
            Paso q = pon(CAMINA, l / v + .25, 0);
            q.v = v;
            q.via = via;
            q.largo = l;
            x = nx;
            y = ny;
            q.x1 = x;
            q.y1 = y;
            return this;
        }

        Actor ve(double[] a) { return ve(a[0], a[1]); }

        /** Lo mismo, pero en la bici y por la calle. */
        Actor rueda(double nx, double ny) {
            double antes = v;
            v = 150;
            directo = true;
            ve(nx, ny);
            directo = false;
            v = antes;
            pasos.get(pasos.size() - 1).tipo = MONTA;
            return this;
        }

        Actor espera(double d, double giro) {
            if (d > .02) pon(ESPERA, d, giro);
            return this;
        }

        Actor hasta(double seg, double giro) { return espera(seg - ahora(), giro); }

        private double tarda(double ax, double ay, double bx, double by) { return Math.hypot(bx - ax, by - ay) / V + .25; }

        /** Entra, hace fila, pide y recoge. */
        Actor pide(int que, boolean llevar) {
            if (x > 480) ve(LLEGA).ve(ENTRA);
            double y2 = CAJA[1] + FILA, y3 = y2 + FILA;
            if (filaLibre > ahora() + 3.2) {
                ve(CAJA[0], y3);
                hasta(filaLibre, -PI / 2);
            }
            ve(CAJA[0], y2);
            hasta(cajaLibre - .5, -PI / 2);
            filaLibre = ahora() + .35;
            ve(CAJA);
            double r = ahora();
            pon(PIDE, 1.5, -PI / 2).pide = que;
            pedidos.add(new double[]{r, r + 1.5});
            cajaLibre = ahora() + .5;
            double m = Math.max(r + 1, baristaLibre);
            if (m > ROBO + 3.4 && m < ROBO + 10.2) m = ROBO + 10.2;       // anda correteando al gato
            cafes.add(new double[]{m});
            baristaLibre = m + 3.1;
            ve(RECOGE);
            hasta(m + 2.35, -PI / 2);
            pon(RECIBE, .6, -PI / 2);
            cosa = llevar ? Persona.VASO : Persona.TAZA;
            return this;
        }

        Actor sienta(int mesa, int lado, double hasta, int modo) {
            double ax = MESAS[mesa][0] + (lado == 0 ? -31 : 34), ay = MESAS[mesa][1] + (lado == 0 ? 34 : -31);
            ve(ax, ay);
            Paso q = pon(SENTADO, Math.max(3, hasta - ahora()), lado == 0 ? 0 : PI / 2);
            q.mesa = mesa;
            q.lado = lado;
            q.modo = modo;
            q.servido = .5;
            cosa = 0;
            usos.add(new double[]{mesa, lado, ahora() - q.dura, ahora()});
            return this;
        }

        /** lado: 1 se va por la derecha, -1 por la izquierda. */
        Actor sal(int lado) {
            if (x < 460) ve(SALE);
            ve(FUERA);
            return lado > 0 ? ve(FUERA[0], LEJOS) : ve(FUERA[0], FUERA[0]).ve(140, FUERA[0]);
        }

        void termina() {
            int n = (int) Math.ceil(total * 30) + 2;
            giros = new float[n];
            double a = 0;
            for (int i = 0; i < n; i++) {
                double e = Math.min(total - 1e-4, i / 30.0);
                Donde d = donde(this, e);
                double g = d.p.giro;
                if (d.p.tipo == CAMINA || d.p.tipo == MONTA) {
                    Donde q = donde(this, Math.max(0, e - .1)), r = donde(this, Math.min(total - 1e-4, e + .1));
                    g = Math.hypot(r.x - q.x, r.y - q.y) > .4 ? Math.atan2(r.y - q.y, r.x - q.x) : a;
                }
                double dif = g - a;
                dif -= Math.round(dif / 2 / PI) * 2 * PI;
                a = i == 0 ? g : a + Math.max(-.3, Math.min(.3, dif * .38));
                giros[i] = (float) a;
            }
        }
    }

    final class Donde {
        Paso p;
        double e, x, y, andado, vel;
    }

    Donde donde(Actor a, double e) {
        Donde d = new Donde();
        int i = 0;
        double antes = 0;
        while (i < a.pasos.size() - 1 && e >= a.pasos.get(i).dura) {
            antes += a.pasos.get(i).largo;
            e -= a.pasos.get(i++).dura;
        }
        Paso p = d.p = a.pasos.get(i);
        d.e = e;
        d.x = p.x0;
        d.y = p.y0;
        d.andado = antes;
        if (p.tipo == CAMINA || p.tipo == MONTA) {
            double k = .25, s = e < k ? p.v * e * e / 2 / k : e > p.dura - k ? p.largo - p.v * (p.dura - e) * (p.dura - e) / 2 / k : p.v * (e - k / 2);
            s = Math.max(0, Math.min(p.largo, s));
            d.andado += s;
            d.vel = Math.min(1, Math.min(e, p.dura - e) / k);
            for (int j = 1; j < p.via.length; j++) {
                double l = Math.hypot(p.via[j][0] - p.via[j - 1][0], p.via[j][1] - p.via[j - 1][1]);
                if (s <= l || j == p.via.length - 1) {
                    double f = l < 1e-6 ? 1 : Math.min(1, s / l);
                    d.x = entre(p.via[j - 1][0], p.via[j][0], f);
                    d.y = entre(p.via[j - 1][1], p.via[j][1], f);
                    break;
                }
                s -= l;
            }
        } else if (p.tipo == SENTADO) {
            double f = suave(.05, .6, e) * (1 - suave(p.dura - .6, p.dura - .05, e));
            d.x = entre(p.x0, sx(p.mesa, p.lado), f);
            d.y = entre(p.y0, sy(p.mesa, p.lado), f);
        } else if (p.tipo == TOCA) {
            double f = suave(.05, .6, e) * (1 - suave(p.dura - .6, p.dura - .05, e));
            d.x = entre(p.x0, BANCO[0], f);
            d.y = entre(p.y0, BANCO[1], f);
        } else if (p.tipo == PREPARA) {
            double susto = suave(ROBO + 6.7, ROBO + 7.5, t) - suave(ROBO + 9, ROBO + 9.9, t);
            if (susto > 0) {
                d.x = entre(p.x0, 34, susto);
                d.andado += (p.x0 - 34) * (t < ROBO + 8.2 ? susto : 2 - susto);
                d.vel = susto > .02 && susto < .98 ? 1 : 0;
            }
            // va de la maquina a la barra con la taza y regresa
            for (double[] c : cafes) {
                double s = t - c[0];
                if (s < 0 || s > 3) continue;
                double f = suave(1.4, 2.1, s) - suave(2.45, 3, s);
                d.x = entre(p.x0, 60, f);
                d.andado += (p.x0 - 60) * (s < 2.3 ? f : 2 - f);
                d.vel = f > .02 && f < .98 ? 1 : 0;
            }
        }
        return d;
    }

    // ---------------------------------------------------------------- reparto

    final List<Actor> actores = new ArrayList<Actor>();
    final List<double[]> pedidos = new ArrayList<double[]>(), cafes = new ArrayList<double[]>(), usos = new ArrayList<double[]>();
    private double cajaLibre, filaLibre, baristaLibre;
    private Actor mesera;

    private static final int[] PARAGUAS = {0xe04858, 0x3c78c8, 0xf0b838, 0x48a07c, 0x8a5cc0, 0xf08a5c, 0x38a8b8};
    private static final int NEGRO = 0x2a1e20, CASTANO = 0x5a3626, RUBIO = 0xd8a858, ROJO = 0xa8482c, CANA = 0xc4c0c8, CHOCO = 0x3e2620;
    private static final int OSCURO = 0x2b2a36, MEZCLILLA = 0x38568e, CREMA = 0xf0eae2, GRIS = 0x8c90a0, ARENA = 0xb89c78;

    private static Persona viste(Actor a, int piel, int pelo, int tinte, int ropa, int pantalon, int zapato, boolean mujer) {
        Persona p = a.p;
        p.piel = piel;
        p.pelo = pelo;
        p.tinte = tinte;
        p.ropa = ropa;
        p.pantalon = pantalon;
        p.zapato = zapato;
        p.mujer = mujer;
        return p;
    }

    private Actor llega(String n, double t0, int lado) {
        return new Actor(n, t0, lado > 0 ? LLEGA[0] : 140, lado > 0 ? LEJOS : LLEGA[0]);
    }

    /** Segundos que se movio cada horario para que nadie se encime; los encontro un buscador. */
    double[] ajustes = {-2.68, -4.29, -0.92, 2.25, 3.37, -2.37, -3.30, -6.00, 0.13, 0.41, 0.40, 2.21, 0.22, 2.36, 0.01, 1.42, 1.85, -4.60, -5.91, -2.09, -0.85, 0.36, 0.71, 1.21, -3.75, -0.31, -5.98, -1.31, -5.28, -0.91, 0.10, -1.07, 3.06};
    int turno;
    boolean giros = true;

    private double ajuste() { return turno++ < ajustes.length ? ajustes[turno - 1] : 0; }

    void reparto() {
        Persona p;
        // quien atiende: el pelon de la barba y los audifonos
        actores.clear();
        pedidos.clear();
        cafes.clear();
        usos.clear();
        cajaLibre = filaLibre = baristaLibre = -9;
        turno = 0;
        Actor a = new Actor("barista pelon", -.6, 350, -28);
        p = viste(a, 2, Persona.PELON, 0, 0x6a62c0, OSCURO, CREMA, false);
        p.barba = 1;
        p.audifonos = true;
        p.delantal = 0x33283a;
        a.directo = true;
        a.ve(232, -28);
        a.pon(COBRA, CIERRA - 4.4 - a.ahora(), PI / 2);
        a.ve(350, -28);

        a = new Actor("barista del cafe", -3.4, 350, -32);
        p = viste(a, 3, Persona.CHONGO, NEGRO, CREMA, OSCURO, CREMA, true);
        p.delantal = 0x2c6a5c;
        p.lentes = true;
        a.directo = true;
        a.ve(94, -32);
        a.pon(PREPARA, CIERRA - 3.9 - a.ahora(), -PI / 2);
        a.ve(350, -32);

        // clientes de barra, en el orden en que piden
        a = llega("oficina", -2 + ajuste(), 1);
        p = viste(a, 1, Persona.COPETE, NEGRO, 0x3a4460, OSCURO, 0x5a3a2a, false);
        p.playera = CREMA;
        p.lentes = true;
        a.pide(CAFE, true).sal(1);

        a = llega("madrugador", 1.5 + ajuste(), 1);
        p = viste(a, 2, Persona.COPETE, CASTANO, 0xd8d0c4, 0x50584a, 0x6a4630, false);
        p.barba = 2;
        p.lentes = true;
        a.pide(PAN, false).sienta(4, 1, 24 + ajuste(), LIBRO).sal(1);

        a = llega("compu", 4 + ajuste(), 1);
        p = viste(a, 4, Persona.RIZADO, NEGRO, 0xe09a30, MEZCLILLA, CREMA, false);
        p.lentes = true;
        a.pide(CAFE, false).sienta(0, 1, 42 + ajuste(), LAP).sal(1);

        a = llega("corredora", 11 + ajuste(), 1);
        p = viste(a, 1, Persona.COLETA, ROJO, 0xf0629a, OSCURO, 0x70e0c0, true);
        p.tela = CREMA;
        a.pide(PAN, true).sal(1);

        a = llega("lectora", 17 + ajuste(), 1);
        p = viste(a, 2, Persona.LARGO, CASTANO, 0x2f8f6a, ARENA, CREMA, true);
        p.falda = 0xd8c8a8;
        a.pide(PASTEL, false).sienta(4, 0, 64 + ajuste(), LIBRO).sal(1);

        a = llega("sin paraguas", 29.5 + ajuste(), 1);
        p = viste(a, 3, Persona.CORTO, NEGRO, 0x4a5a78, OSCURO, 0x5a3a2a, false);
        p.playera = CREMA;
        a.periodico = true;
        a.v = 128;
        a.ve(LLEGA).ve(ENTRA);
        a.v = V;
        a.pide(CAFE, true).sal(1);

        a = llega("gorra azul", 31 + ajuste(), 1);
        p = viste(a, 1, Persona.GORRA, CHOCO, 0x2a2a34, MEZCLILLA, CREMA, false);
        p.tela = 0x2c56b8;
        p.barba = 1;
        a.pide(CAFE, false).sienta(4, 1, 66 + ajuste(), PLATICA).sal(1);

        a = llega("mochila", 34 + ajuste(), 1);
        p = viste(a, 5, Persona.GORRO, NEGRO, 0x4a5068, OSCURO, 0xe04c4c, false);
        p.tela = 0xe8b838;
        p.mochila = true;
        a.pide(PAN, true).sal(1);

        // llega en bici, recoge y se va a repartir
        a = new Actor("repartidor", 38.5 + ajuste(), BICI[0] + 14, 170);
        p = viste(a, 2, Persona.GORRA, NEGRO, 0xe8643c, OSCURO, CREMA, false);
        p.tela = 0xe8643c;
        p.barba = 1;
        a.bici = true;
        a.rueda(BICI[0], BICI[1]).espera(.35, PI);
        a.pide(CAFE, true).ve(SALE).ve(FUERA).ve(BICI[0] - 20, BICI[1]).espera(.2, 0);
        a.directo = true;
        a.ve(BICI);
        a.directo = false;
        a.rueda(590, 575).rueda(560, 596).rueda(190, 596);

        a = llega("chamarra roja", 39 + ajuste(), 1);
        p = viste(a, 3, Persona.CORTO, NEGRO, 0xc43c40, OSCURO, CREMA, false);
        p.barba = 2;
        p.playera = CREMA;
        a.pide(CAFE, false).sienta(0, 0, 67 + ajuste(), PLATICA).sal(1);

        a = llega("rubia", 42 + ajuste(), 1);
        p = viste(a, 0, Persona.LARGO, RUBIO, CREMA, MEZCLILLA, 0xc04a60, true);
        p.falda = 0xc8506c;
        a.pide(AMOR, false).sienta(0, 1, 67.5 + ajuste(), PLATICA).sal(1);

        a = llega("gorra blanca", 53.5 + ajuste(), 1);
        p = viste(a, 2, Persona.GORRA, CHOCO, GRIS, MEZCLILLA, CREMA, false);
        p.tela = CREMA;
        p.audifonos = true;
        a.pide(CAFE, true).sal(1);

        // el de la guitarra
        a = llega("guitarrista", 42.8 + ajuste(), 1);
        p = viste(a, 2, Persona.LARGO, CHOCO, 0x8a3c4c, MEZCLILLA, 0x5a3a2a, false);
        p.barba = 2;
        p.playera = CREMA;
        a.guitarra = true;
        a.ve(LLEGA).ve(ENTRA).ve(2, 146);
        a.pon(TOCA, FIN_MUSICA + .8 - a.ahora(), PI / 4);
        a.sal(1);

        // las parejas que atiende la mesera
        mesera = new Actor("mesera", -3 + ajuste(), LLEGA[0], LEJOS);
        p = viste(mesera, 4, Persona.COLETA, NEGRO, CREMA, OSCURO, CREMA, true);
        p.delantal = 0xb8483c;
        p.tela = 0xffc850;
        mesera.v = 92;
        mesera.ve(LLEGA).ve(ENTRA).ve(MESERA);
        Actor[] d = pareja(3 + ajuste(), 3, 25.5 + ajuste());
        viste(d[0], 1, Persona.COPETE, NEGRO, CREMA, OSCURO, 0x2c2c38, false).negros = true;
        viste(d[1], 1, Persona.LARGO, NEGRO, OSCURO, OSCURO, CREMA, true);
        sirve(d);
        d = pareja(10 + ajuste(), 2, 33 + ajuste());
        viste(d[0], 2, Persona.GORRO, CASTANO, 0x70845c, ARENA, CREMA, false).tela = 0xd8643c;
        viste(d[1], 0, Persona.COLETA, ROJO, 0x5a78b8, OSCURO, CREMA, true).tela = CREMA;
        sirve(d);
        d = pareja(28 + ajuste(), 1, 66 + ajuste());
        viste(d[0], 0, Persona.CORTO, CANA, 0x54705c, ARENA, 0x5a3a2a, false).barba = 2;
        viste(d[1], 1, Persona.CHONGO, CANA, 0xa85a7c, 0x54506c, 0x5a3a2a, true).lentes = true;
        Actor[] g = pareja(32 + ajuste(), 3, 68 + ajuste()), f = pareja(40 + ajuste(), FIESTERA, 69 + ajuste());
        p = viste(g[0], 1, Persona.CORTO, CASTANO, 0x2a2a34, OSCURO, CREMA, false);
        p.barba = 2;
        p.negros = true;
        viste(g[1], 2, Persona.LARGO, RUBIO, 0xe8e0ec, OSCURO, CREMA, true);
        p = viste(f[0], 5, Persona.CORTO, NEGRO, 0x3c8a9c, ARENA, CREMA, false);
        p.fiesta = true;
        p.tela = 0xf05a78;
        p = viste(f[1], 4, Persona.LARGO, NEGRO, 0xe8b04c, MEZCLILLA, CREMA, true);
        p.fiesta = true;
        p.tela = 0x58b4f0;
        f[0].globos = true;
        sirve(d, g);
        sirve(f);

        // el pastel sorpresa
        mesera.ve(CHAROLA);
        mesera.pon(TOMA, .7, -PI / 2);
        mesera.cosa = Persona.PASTEL;
        mesera.ve(MESAS[FIESTERA][0] + 43, MESAS[FIESTERA][1] + 6);
        mesera.pon(SIRVE, 1.1, PI);
        fiesta = mesera.ahora() - .55;
        mesera.cosa = 0;
        mesera.ve(MESAS[FIESTERA][0] + 64, MESAS[FIESTERA][1] - 32);
        mesera.pon(APLAUDE, 3.8, 2.67);
        mesera.sal(1);

        // los que nomas pasan
        a = new Actor("perro claro", 7 + ajuste(), 90, ACERA + 6);
        viste(a, 1, Persona.GORRO, CASTANO, 0x48a07c, MEZCLILLA, CREMA, true).tela = 0xd0508c;
        a.perro = 1;
        a.directo = true;
        a.ve(ACERA + 6, ACERA + 6).ve(ACERA + 6, 60);
        a = new Actor("perro oscuro", 57 + ajuste(), 90, ACERA + 6);
        viste(a, 4, Persona.CORTO, NEGRO, 0x5a6ab8, OSCURO, CREMA, false).barba = 2;
        a.perro = 2;
        a.directo = true;
        a.ve(ACERA + 6, ACERA + 6).ve(ACERA + 6, 60);
        a = new Actor("mama", LLUEVE + 1.6 + ajuste(), 90, ACERA + 6);
        viste(a, 3, Persona.LARGO, NEGRO, 0xe07a5c, MEZCLILLA, CREMA, true);
        a.nino = true;
        a.directo = true;
        a.ve(ACERA + 6, ACERA + 6).ve(ACERA + 6, 60);
        for (int i = 0; i < actores.size(); i++) actores.get(i).paraguas = PARAGUAS[i % PARAGUAS.length];
        if (giros) for (Actor q : actores) q.termina();
    }

    /** Dos que llegan juntos y se sientan a esperar a la mesera. */
    private Actor[] pareja(double t0, int mesa, double hasta) {
        Actor[] par = new Actor[2];
        for (int i = 0; i < 2; i++) {
            par[i] = llega("mesa " + mesa + " (" + i + ") " + (int) t0, t0 + i * .62, 1);
            par[i].ve(LLEGA).ve(ENTRA);
            par[i].sienta(mesa, mesa == 3 ? 1 - i : i, hasta + i * .7, PLATICA);
        }
        return par;
    }

    /** La mesera lleva la charola a una o varias mesas en el mismo viaje. */
    private void sirve(Actor[]... mesas) {
        double listos = 0;
        for (Actor[] par : mesas) for (Actor a : par) listos = Math.max(listos, a.ahora() - a.pasos.get(a.pasos.size() - 1).dura + .8);
        if (mesera.y != MESERA[1]) mesera.ve(MESERA);
        mesera.hasta(listos - 4, PI / 4);
        mesera.ve(CHAROLA);
        mesera.pon(TOMA, .7, -PI / 2);
        mesera.cosa = Persona.CHAROLA;
        for (int i = 0; i < mesas.length; i++) {
            int mesa = mesas[i][0].pasos.get(mesas[i][0].pasos.size() - 1).mesa;
            mesera.ve(MESAS[mesa][0] + 43, MESAS[mesa][1] + 6);
            mesera.pon(SIRVE, 1.1, PI).pide = mesas.length - 1 - i;
            for (Actor a : mesas[i]) {
                Paso q = a.pasos.get(a.pasos.size() - 1);
                q.servido = mesera.ahora() - .55 - (a.ahora() - q.dura);
                a.sal(1);
            }
        }
        mesera.cosa = 0;
        if (mesas.length == 1) mesera.ve(MESERA);
    }

    // ---------------------------------------------------------------- escena

    private boolean sombras;

    private int cuerpo(double x, double y, double z, double giro, double esc) {
        grupo += 16;
        ambiente[grupo >> 4 & 255] = x > 480 || y > 480 ? ambFuera : ambDentro;
        v.cuerpo(OX, OY, x, y, z, giro, esc, grupo);
        return grupo;
    }

    private void sombra(double X, double Y, double r, double a) {
        double cx = pantallaX(X, Y), cy = pantallaY(X, Y, 0), d = (X + Y) * D * v.cos;
        for (int y = (int) (cy - r / 2); y <= cy + r / 2; y++) for (int x = (int) (cx - r); x <= cx + r; x++) {
            if (x < 0 || y < 0 || x >= W || y >= H) continue;
            double q = Math.hypot((x + .5 - cx) / r, (y + .5 - cy) / r * 2);
            int i = y * W + x;
            if (q < 1 && fondoZ[i] < d) px[i] = Lienzo.mix(px[i], 0x1c0c1c, q < .7 ? a : a * .5);
        }
    }

    private void gente() {
        if (sombras) for (int m = 0; m < MESAS.length; m++) {
            sombra(MESAS[m][0], MESAS[m][1], 29, .34);
            for (int s = 0; s < 2; s++) sombra(sx(m, s), sy(m, s), 20, .34);
        } else for (int m = 0; m < MESAS.length; m++) vela(m);
        for (Actor a : actores) {
            double e = ((t - a.t0) % T + T) % T;
            if (e >= a.total) continue;
            Donde d = donde(a, e);
            double g = a.giros[(int) (e * 30)];
            if (sombras) {
                if (d.y > 0 && d.p.tipo != SENTADO && d.p.tipo != TOCA) sombra(d.x, d.y, 15, .36);
                if (a.bici && bici(a, e, d, g, true)) sombra(d.x, d.y, 15, .36);
                if (a.perro > 0) sombra(d.x + Math.cos(g) * 46, d.y + Math.sin(g) * 46, 15, .36);
                if (a.nino) sombra(d.x + Math.cos(g - .9) * 30, d.y + Math.sin(g - .9) * 30, 10, .36);
                continue;
            }
            persona(a, d, g);
            if (a.bici) bici(a, e, d, g, false);
            if (a.globos) globos(d, g);
            if (a.perro > 0) perro(a, d, g);
            if (a.nino) nino(a, d, g);
        }
        gato();
        if (!sombras) detalles();
    }

    private static double atiende(List<double[]> l, double t) {
        for (double[] q : l) if (t > q[0] - .2 && t < q[1]) return q[1] - t;
        return 0;
    }

    private void persona(Actor a, final Donde d, double giro) {
        Persona p = a.p;
        Paso q = d.p;
        double e = d.e, fase = a.t0 * .37 + 3;
        p.reposo();
        p.cerrados = paso(.3, fase) < .03;
        p.cadera -= .35 * (.5 + .5 * onda(.4, fase));
        switch (q.tipo) {
            case CAMINA:
                p.camina(d.andado / a.escala, d.vel);
                lleva(p, q.cosa);
                break;
            case PIDE:
                p.manos[0] = new double[]{11, -5 + Math.sin(e * 6), 31 + Math.sin(e * 7)};
                p.cabezaBaja = e % .5 < .25 ? 0 : .7;
                p.habla = paso(3, 0) < .5;
                if (e > .15 && e < 1.4) globo(d.x, d.y, q.pide, suave(.15, .32, e) * (1 - suave(1.22, 1.4, e)));
                break;
            case RECIBE:
            case TOMA: {
                double f = Math.sin(PI * Math.min(1, e / q.dura));
                p.manos[0] = new double[]{entre(8, 15, f), -5, entre(26, 36, f)};
                if (q.tipo == TOMA) p.manos[1] = new double[]{entre(4, 14, f), 6, entre(26, 36, f)};
                p.inclina = 2 * f;
                break;
            }
            case SIRVE: {
                double f = Math.sin(PI * Math.min(1, e / q.dura));
                lleva(p, e < q.dura / 2 || q.pide > 0 ? q.cosa : Persona.NADA);
                p.inclina = 3.5 * f;
                p.manos[0] = new double[]{9 + 6 * f, -7, 31 - 6 * f};
                p.sonrie = true;
                break;
            }
            case COBRA: {
                double k = atiende(pedidos, t);
                if (k > 0) {
                    p.habla = paso(2.6, 0) < .45;
                    p.sonrie = !p.habla;
                    p.manos[0] = new double[]{11, -7, 32 + Math.sin(t * 9) * 1.5};
                    p.cabezaBaja = paso(1.3, 0) < .3 ? .7 : 0;
                } else if (festeja()) aplaude(p, 1);
                else {       // sin gente: baila con sus audifonos, se echa su cafe o limpia la barra
                    double ult = -1, prox = CIERRA - 4.4, baila = 0, bebe = 0;
                    for (double[] o : pedidos) {
                        if (o[1] <= t) ult = Math.max(ult, o[1]);
                        else prox = Math.min(prox, o[0] - .2);
                    }
                    if (prox - ult > 4.5) {
                        double corte = ult + (prox - ult) * .58;
                        baila = suave(ult + .4, ult + 1, t) * (1 - suave(corte - .6, corte, t));
                        bebe = suave(corte, corte + .6, t) * (1 - suave(prox - .8, prox - .1, t));
                    }
                    double ritmo = onda(1.9, 0), lado = onda(.95, .12), sorbo = bebe * (.5 - .5 * Math.cos(2 * PI * paso(.45, .2)));
                    p.manos[0] = mezcla(mezcla(new double[]{12, -4 + 5 * onda(.8, 0), 30}, new double[]{9, -10 - 2 * lado, 35 + 6 * ritmo}, baila), new double[]{entre(12, 12.5, sorbo), entre(-6, -2.5, sorbo), entre(32, 43, sorbo)}, bebe);
                    p.manos[1] = mezcla(p.manos[1], new double[]{9, 10 - 2 * lado, 35 - 6 * ritmo}, baila);
                    p.cadera += baila * 1.6 * Math.abs(ritmo);
                    p.avance = baila * lado;
                    p.cabezaGiro = entre(.5 * onda(.13, 0) * (1 - bebe), .4 * lado, baila);
                    p.cabezaBaja = baila * (.6 + .6 * ritmo);
                    giro += baila * .34 * lado;
                    p.sonrie = baila > .5;
                    p.cerrados |= sorbo > .8 || baila > .9 && paso(.19, 0) < .45;
                    if (bebe > .3) p.objeto = Persona.TAZA;
                }
                break;
            }
            case TOCA: {
                double f = suave(.05, .6, e) * (1 - suave(q.dura - .6, q.dura - .05, e));
                p.sentado(f);
                p.cadera += 4 * f;
                for (int s = 0; s < 2; s++) p.pies[s][0] = (s == 0 ? 11 : 7) * f;
                p.pies[0][2] = f * musica * 1.6 * Math.max(0, onda(1.9, 0));
                if (f > .5) {
                    p.manos[0] = new double[]{12.5, -4 + .8 * onda(3.8, .2), 27 + 3.2 * onda(3.8, 0) * musica};
                    p.manos[1] = new double[]{11.5, 12 + 1.6 * Math.signum(onda(.95, 0)) * musica, 33.5};
                    p.cabezaGiro = .3 + .3 * onda(.24, 0);
                    p.cabezaBaja = .8 + .7 * onda(1.9, 0) * musica;
                    p.cerrados |= paso(.12, .1) < .4;
                    p.habla = musica > .9 && paso(.12, .1) > .45 && paso(2.4, 0) < .5;
                    p.sonrie = !p.habla;
                }
                break;
            }
            case APLAUDE:
                aplaude(p, 1);
                break;
            case MONTA: {
                double f = suave(0, .25, e) * (1 - suave(q.dura - .25, q.dura, e)), k = d.andado / 34 * 2 * PI;
                p.cadera = entre(19.5, 26, f);
                p.avance = -3 * f;
                p.inclina = 4 * f;
                for (int s = 0; s < 2; s++) p.pies[s] = mezcla(p.pies[s], new double[]{4 + 4 * Math.cos(k + s * PI), s == 0 ? -4.5 : 4.5, 6 + 4 * Math.sin(k + s * PI)}, f);
                for (int s = 0; s < 2; s++) p.manos[s] = mezcla(p.manos[s], new double[]{15, s == 0 ? -7 : 7, 27}, f);
                break;
            }
            case PREPARA: {
                double m = -1;
                for (double[] c : cafes) if (t - c[0] > -.3 && t - c[0] < 3) m = t - c[0];
                double robo = t - ROBO;
                if (robo > 6.5 && robo < 10) {       // le robaron un pan
                    globo(d.x, d.y, SUSTO, suave(6.5, 6.7, robo) * (1 - suave(7.9, 8.1, robo)));
                    if (d.vel > 0) p.camina(d.andado / a.escala, 1);
                    double grita = suave(6.5, 6.8, robo) * (1 - suave(8.9, 9.1, robo));
                    p.manos[0] = mezcla(p.manos[0], new double[]{10, -9, 42 + 3 * Math.sin(t * 17)}, grita);
                    p.manos[1] = mezcla(p.manos[1], new double[]{10, 9, 42 - 3 * Math.sin(t * 17)}, grita);
                    p.habla = grita > .5 && paso(3.2, 0) < .6;
                    giro = d.vel > 0 ? robo < 8.2 ? PI : 0 : PI / 2 + .35;
                } else if (m < 0) {
                    p.manos[0] = new double[]{10, -6, 33};
                    p.manos[1] = new double[]{10, 6, 32 + onda(1, 0)};
                    p.cabezaGiro = .4 * onda(.17, .3);
                } else if (d.vel > 0) {
                    p.camina(d.andado / a.escala, 1);
                    if (m < 2.3) lleva(p, Persona.TAZA);
                    giro = m < 2.3 ? PI : 0;
                } else if (m > 1.5 && m < 2.5) {
                    lleva(p, Persona.TAZA);
                    p.manos[0][0] = 13;
                    p.manos[0][2] = 33;
                    p.sonrie = true;
                    giro = PI / 2;
                } else {
                    p.manos[0] = new double[]{12 + Math.sin(t * 11), -5, 36 + Math.cos(t * 11)};
                    p.manos[1] = new double[]{11, 6, 33};
                }
                break;
            }
            case SENTADO:
                sentado(a, p, q, e);
                break;
            default:
                lleva(p, q.cosa);
                if (a == mesera) {
                    p.manos[0] = new double[]{8, -3, 24};
                    p.manos[1] = new double[]{8, 3, 24};
                    p.cabezaGiro = .4 * onda(.19, 0);
                    p.sonrie = true;
                } else if (q.cosa == 0 && paso(.07, fase) < .6) {     // en la fila, viendo el celular
                    lleva(p, Persona.CELULAR);
                    p.cabezaBaja = 1;
                }
        }
        if (musica > 0 && q.tipo != TOCA && q.tipo != CAMINA && q.tipo != COBRA) p.cabezaBaja += musica * .55 * (1 + onda(1.9, fase * .02));
        double abre = q.tipo == MONTA || a.bici ? 0 : suave(474, 500, Math.max(d.x, d.y)) * suave(.1, .5, lluvia);
        if (abre > 0) {
            p.cabezaBaja += abre * .4;
            if (a.periodico) {
                p.manos[0] = mezcla(p.manos[0], new double[]{4, -12, 47}, abre);
                p.manos[1] = mezcla(p.manos[1], new double[]{4, 12, 47}, abre);
            } else p.manos[1] = mezcla(p.manos[1], new double[]{9, 6, 32}, abre);
        }
        int g = cuerpo(d.x, d.y, 0, giro, a.escala);
        p.dibuja(v, g);
        if (abre > .05) {
            if (a.periodico) periodico(g, abre);
            else paraguas(g, a.paraguas, abre);
        }
        if (a.guitarra) guitarra(g, p, q.tipo == TOCA && e > .35 && e < q.dura - .35);
        if (q.cosa == Persona.TAZA && q.tipo == CAMINA) {
            double c = Math.cos(giro), s = Math.sin(giro), fx = 12 * a.escala, fy = -4 * a.escala;
            humito(d.x + fx * c - fy * s, d.y + fx * s + fy * c, 34 * a.escala);
        }
    }

    private static double[] mezcla(double[] a, double[] b, double f) { return new double[]{entre(a[0], b[0], f), entre(a[1], b[1], f), entre(a[2], b[2], f)}; }

    /** Desde que llega el pastel hasta que se acaba el confeti. */
    private boolean festeja() { return t > fiesta + .25 && t < fiesta + 4.5; }

    private void aplaude(Persona p, double f) {
        double k = Math.abs(Math.sin(t * 12 + p.ropa % 7));
        p.manos[0] = mezcla(p.manos[0], new double[]{13, -1.5 - 5 * k, 35}, f);
        p.manos[1] = mezcla(p.manos[1], new double[]{13, 1.5 + 5 * k, 35}, f);
        p.cabezaGiro = .25 * onda(.5, p.piel * .2);
        p.habla = paso(1.9, p.piel * .2) < .45;
        p.sonrie = !p.habla;
    }

    private static void lleva(Persona p, int cosa) {
        p.objeto = cosa;
        if (cosa == Persona.NADA || cosa == Persona.BOLSA) return;
        if (cosa == Persona.PASTEL) {
            p.manos[0] = new double[]{9, -7, 30};
            p.manos[1] = new double[]{9, 7, 30};
            p.sonrie = true;
            return;
        }
        p.manos[0] = cosa == Persona.CHAROLA ? new double[]{9, -7, 31} : cosa == Persona.CELULAR ? new double[]{10, -3, 31} : new double[]{10, -6, 28};
        if (cosa == Persona.CELULAR) p.manos[1] = new double[]{9, 3, 29};
    }

    private void sentado(Actor a, Persona p, Paso q, double e) {
        double f = suave(.05, .6, e) * (1 - suave(q.dura - .6, q.dura - .05, e));
        p.sentado(f);
        if (e < .5) p.objeto = a.cosa;
        final double c = Math.cos(q.giro), s = Math.sin(q.giro), X = sx(q.mesa, q.lado), Y = sy(q.mesa, q.lado);
        boolean hay = e > q.servido && e < q.dura + 9;
        if (f < .97) {
            if (hay && e > 1) servicio(q, X, Y, c, s, true, e);
            return;
        }
        double fase = a.t0 * .23, ciclo = paso(.17, fase);
        double trago = hay && e > q.servido + .5 ? suave(.05, .13, ciclo) * (1 - suave(.27, .36, ciclo)) : 0;
        if (q.modo == LAP) {
            p.manos[0][2] = 29 + (trago > 0 ? 0 : Math.max(0, Math.sin(t * 19)) * 1.2);
            p.manos[1][2] = 29 + Math.max(0, Math.cos(t * 17)) * 1.2;
            p.cabezaBaja = .6;
        } else if (q.modo == LIBRO && trago <= 0) {
            p.objeto = Persona.LIBRO;
            p.manos[0] = new double[]{12, -5, 31};
            p.manos[1] = new double[]{12, 6, 31};
            p.cabezaBaja = .8;
        } else if (q.modo == PLATICA) {
            double otro = q.lado == 0 ? -1 : 1;            // voltea a ver a quien tiene al lado
            p.cabezaGiro = otro * (.08 + .34 * onda(.11, fase));
            boolean habla = (paso(.2, 0) < .5) == (q.lado == 0);
            p.habla = habla && paso(2.7, fase) < .45;
            p.sonrie = !habla;
            if (habla && trago <= 0) {
                p.manos[1] = new double[]{12 + 1.5 * onda(.9, fase), 7, 32 + 2.5 * onda(1.3, fase)};
                p.cabezaBaja = .5 * (.5 + .5 * onda(1.1, fase));
            }
        }
        if (festeja()) {
            trago = 0;
            p.objeto = Persona.NADA;
            double u = t - fiesta;
            if (q.mesa != FIESTERA || q.lado != 1) aplaude(p, 1);
            else {          // pide su deseo y sopla
                p.cabezaGiro = -.1;
                p.cerrados = u > 1.1 && u < 2.3;
                p.habla = u > 2.3 && u < 2.95;
                p.sonrie = !p.habla;
                p.cabezaBaja = 1.5 * (suave(1, 1.3, u) - suave(3, 3.2, u));
                p.inclina += 3 * (suave(2.2, 2.4, u) - suave(2.95, 3.2, u));
                double alza = suave(3, 3.3, u);
                p.manos[0] = mezcla(p.manos[0], new double[]{8, -13, 43 + 2 * Math.sin(t * 14)}, alza);
                p.manos[1] = mezcla(p.manos[1], new double[]{8, 13, 43 - 2 * Math.sin(t * 14)}, alza);
            }
        }
        if (trago > 0) {
            p.objeto = Persona.TAZA;
            p.manos[0] = new double[]{entre(13, 12.5, trago), entre(-6.5, -2.5, trago), entre(29, 43, trago)};
            p.cabezaGiro *= 1 - trago;
            p.cerrados |= trago > .95;
            p.habla = false;
        }
        servicio(q, X, Y, c, s, hay && trago <= 0, e);
    }

    /** Lo que tiene enfrente en la mesa. */
    private void servicio(final Paso q, double X, double Y, double c, double s, boolean taza, double e) {
        if (taza) {
            cuerpo(X, Y, 33, q.giro, 1);
            v.cilindro(20, -11, 0, 1, 5.6, 6, 0xe0d8dc, 0xf4eef0);
            v.parte(grupo + 1);
            v.cilindro(20, -11, 1, 7.5, 3.4, 4.3, 0xf8f2f0, 0x6a3a26);
            humito(X + 20 * c + 11 * s, Y + 20 * s - 11 * c, 42);
        }
        if (q.modo == LAP && e > 1 && e < q.dura - .6) {
            cuerpo(X, Y, 33, q.giro, 1);
            v.caja(13, -8, 0, 25, 10, 1.4, 0xb8bcc8, 0x70748a, null);
            v.caja(25, -8, 0, 26.6, 10, 13, 0xc8ccd8, 0xc8ccd8, new Volumen.Tela() {
                public int color(double x, double y, double z) { return Math.hypot((y - .5) * 1.3, z - .55) < .14 ? 0xffffff : 0xb4b8c6; }
            });
        }
        if (q.modo == LIBRO && e > 1) {
            cuerpo(X, Y, 33, q.giro, 1);
            v.cilindro(22, 9, 0, 1, 6, 6.6, 0xe0d8dc, 0xf4eef0);
            v.parte(grupo + 1);
            v.caja(18.5, 6, 1, 25, 11.5, 5.5, 0xffe0a0, 0xff9ab0, null);
            v.bola(22, 9, 7, 1.8, 0xe03048);
        }
        if (q.mesa == 0 && q.lado == 1 && q.modo == PLATICA && e > 2 && e < q.dura - 1) amor(MESAS[0][0] - 16, MESAS[0][1] - 16, e);
    }

    // ---------------------------------------------------------------- lo que traen y lo que pasa

    private void paraguas(int g, final int c, double f) {
        final int l = Lienzo.mix(c, 0xffffff, .35);
        v.parte(g + 13);
        v.tubo(new double[]{9, 6, 28}, new double[]{6, 4.5, 80}, .8, .8, 0x4a3a40);
        v.parte(g + 14);
        v.elipse(6, 4.5, 66, 25 * f, 25 * f, 15 * f + 4, c, new Volumen.Tela() {
            public int color(double x, double y, double z) {
                double a = Math.atan2(y, x) / PI * 4 + 8, b = a - Math.floor(a), r = Math.hypot(x, y);
                if (z < .05 + .16 * (1 - 4 * (b - .5) * (b - .5)) * r) return -1;
                return ((int) a & 1) == 0 ? c : l;
            }
        });
        v.bola(6, 4.5, 66 + 15 * f + 5, 1.5, 0xf0e0d0);
    }

    private void periodico(int g, double f) {
        Volumen.Tela letras = new Volumen.Tela() {
            public int color(double x, double y, double z) {
                if (y > .47 && y < .53) return 0xa8a098;
                return x > .12 && x < .88 && y > .08 && y < .92 && ((int) (x * 15)) % 3 == 0 ? 0x8c8880 : 0xf2ece0;
            }
        };
        v.parte(g + 13);
        double z = entre(44, 61.5, f);
        v.caja(-12, -16, z, 13, 16, z + 1.4, 0xd8d0c4, 0xf2ece0, letras);
        v.caja(-12, 15, z - 12, 13, 16.4, z + 1, 0xe4dcd0);
        v.caja(-12, -16.4, z - 12, 13, -15, z + 1, 0xe4dcd0);
    }

    private void guitarra(int g, Persona p, boolean toca) {
        final int m = 0xd08838, o = 0x5a3020;
        Volumen.Tela boca = new Volumen.Tela() { public int color(double x, double y, double z) { return Math.hypot(y * .9 - .25, z) < .3 && x > 0 ? 0x3a1c14 : m; } };
        v.parte(g + 13);
        if (toca) {
            double z = p.cadera + 5;
            v.elipse(9, -5, z - .5, 2.8, 7.4, 6.8, m, boca);
            v.elipse(9, 3, z + 2.4, 2.6, 5.4, 5.2, m);
            v.parte(g + 14);
            v.tubo(new double[]{11, 2, z + 2}, new double[]{10.5, 18, z + 9.5}, 1.3, 1.1, o);
            v.caja(9.5, 17.5, z + 8, 11.8, 22, z + 12.5, o);
        } else {
            v.elipse(-9, -3, 24, 2.6, 7.2, 7, 0x3a3038);
            v.elipse(-9, 1, 31, 2.5, 5.4, 5.4, 0x3a3038);
            v.tubo(new double[]{-9, 3, 34}, new double[]{-10, 10, 50}, 2, 2.4, 0x3a3038);
        }
    }

    /** La bici, con quien la trae o estacionada. Dice si el dueno anda a pie. */
    private boolean bici(Actor a, double e, Donde d, double g, boolean nomasSombra) {
        double x = BICI[0], y = BICI[1], ida = a.pasos.get(0).dura, rueda = 0;
        boolean monta = d.p.tipo == MONTA;
        if (monta) {
            x = d.x;
            y = d.y;
            rueda = d.andado / 15;
        } else g = PI / 2;
        if (nomasSombra) {
            for (int i = -1; i <= 1; i++) sombra(x + Math.cos(g) * i * 20, y + Math.sin(g) * i * 20, 11, .34);
            return false;
        }
        int q = cuerpo(x, y, 0, g, E);
        final int c = 0x38a890;
        final double gira = rueda;
        Volumen.Tela llanta = new Volumen.Tela() {
            public int color(double X, double Y, double Z) {
                double n = Math.hypot(X, Z);
                if (n > .8) return 0x2a262e;
                if (n > .7) return 0xc8c8d0;
                if (n < .14) return 0x8a8a94;
                double k = (Math.atan2(Z, X) + gira) / PI * 4 + 16;
                return k - Math.floor(k) < .14 / Math.max(.3, n) ? 0xb8b8c4 : -1;
            }
        };
        for (int i = -1; i <= 1; i += 2) {
            v.parte(q + 1 + (i + 1) / 2);
            v.elipse(i * 15, 0, 10.5, 10.5, 1.5, 10.5, 0x2a262e, llanta);
        }
        v.parte(q + 4);
        double[] eje = {2, 0, 9}, silla = {-4, 0, 23}, tubo = {11, 0, 24};
        v.tubo(new double[]{-15, 0, 10.5}, eje, 1.1, 1.1, c);
        v.tubo(new double[]{-15, 0, 10.5}, silla, 1, 1, c);
        v.tubo(eje, silla, 1.2, 1.2, c);
        v.tubo(eje, tubo, 1.3, 1.3, c);
        v.tubo(silla, tubo, 1.2, 1.2, c);
        v.tubo(new double[]{15, 0, 10.5}, new double[]{10.5, 0, 28}, 1.1, 1.1, 0xd8d8e0);
        v.parte(q + 5);
        v.tubo(new double[]{12, -8, 28}, new double[]{12, 8, 28}, 1.1, 1.1, 0x2a262e);
        v.elipse(-4, 0, 24.5, 4.5, 2.8, 1.5, 0x3a2a28);
        v.bola(16, 0, 24, 2, 0xfff0b0);
        v.parte(q + 6);
        v.caja(-23, -7.5, 21, -9.5, 7.5, 35, 0xe8643c, 0xf58a5c, new Volumen.Tela() {
            public int color(double X, double Y, double Z) {
                if (Z > .97 || Z < .05) return 0xf58a5c;
                double u = X < .03 || X > .97 ? Y : X;
                boolean taza = Z > .35 && Z < .68 && Math.abs(u - .47) < .1 + Z * .16 || Z > .42 && Z < .6 && u > .68 && u < .78;
                return taza ? 0xfff2e4 : 0xe8643c;
            }
        });
        if (!monta) v.tubo(new double[]{0, -1, 8}, new double[]{-2, -6, 0}, .8, .8, 0x8a8a94);
        return false;
    }

    private static final int[] FESTIVOS = {0xf04860, 0x58b4f0, 0xffd048, 0x78d088, 0xc880f0, 0xff9a50};

    /** Los globos del cumpleanos: en la mano, y ya sentado, amarrados a la silla. */
    private void globos(Donde d, double g) {
        double f = d.p.tipo == SENTADO ? suave(.05, .6, d.e) * (1 - suave(d.p.dura - .6, d.p.dura - .05, d.e)) : 0, c = Math.cos(g), s = Math.sin(g);
        double ax = entre(4, -16, f) * E, ay = entre(11, 10, f) * E, az = entre(20, 30, f) * E, x = d.x + ax * c - ay * s, y = d.y + ax * s + ay * c;
        for (int i = 0; i < 3; i++) {
            double bx = x + (i - 1) * 13 + 3 * onda(.35, i * .3) - 5, by = y - (i - 1) * 11 + 3 * onda(.28, i * .4) - 5, bz = 118 + (i == 1 ? 15 : 0) + 2 * onda(.4, i * .2);
            cuerpo(0, 0, 0, 0, 1);
            ambiente[grupo >> 4 & 255] = d.x > 480 ? ambFuera : ambDentro;
            v.tubo(new double[]{x, y, az}, new double[]{bx, by, bz - 13}, .5, .5, 0xe8e0e8);
            v.parte(grupo + 1);
            v.elipse(bx, by, bz, 11, 11, 13.5, FESTIVOS[i]);
            v.bola(bx + 2, by + 2, bz - 13.5, 1.7, Lienzo.mix(FESTIVOS[i], 0x200818, .3));
        }
    }

    private void cuerno(double x, double y, double z, double e) {
        final int c = 0xf2b64e, o = 0xa85a20;
        for (int i = -4; i <= 4; i++) {
            double a = i * .33, r = (3.3 - Math.abs(i) * .42) * e;
            v.bola(x + (Math.cos(a) * 5 - 4) * e, y + Math.sin(a) * 6.4 * e, z, r, (i & 1) == 0 ? c : o);
        }
    }

    private void detalles() {
        // los panes de la barra: uno se lo lleva el gato y mas tarde lo reponen
        cuerpo(PLATO[0], PLATO[1], ALTO, 0, 1.25);
        v.acerca(CERCA);
        v.cilindro(0, 0, 0, 1.2, 9, 9.6, 0xd8d0d8, 0xf4eef2);
        boolean falta = t > ROBO + 6.45 && t < ROBO + 24;
        v.parte(grupo + 1);
        cuerno(-3, 3.5, 3.6, .9);
        v.parte(grupo + 2);
        if (!falta) cuerno(3.5, -3, 3.6, .9);
        // el sombrero de las propinas
        double f = suave(MUSICA - .4, MUSICA, t) - suave(FIN_MUSICA, FIN_MUSICA + .4, t);
        if (f > 0) {
            cuerpo(4, 126, 0, 0, f);
            v.cilindro(0, 0, 0, 1.4, 11, 11, 0x54382c, 0x6a4838);
            v.parte(grupo + 1);
            v.cilindro(0, 0, 1.4, 8, 5.6, 6.8, 0x6a4838, 0x2c1c1a);
            for (int i = 0; i < 4; i++) v.bola(Math.cos(i * 1.7) * 3, Math.sin(i * 1.7) * 3, 8, 1.5, 0xffd048);
            for (int i = 0; i < 5; i++) nota(i);
        }
        double u = t - fiesta;
        if (u > 0 && t < CIERRA - 2.5) {
            cuerpo(MESAS[FIESTERA][0] + 9, MESAS[FIESTERA][1] + 14, 33, 0, .84);
            Persona.pastel(v, 0, 0, 0, 1, u < 2.85);
            if (u > 2.8 && u < 4) humito(MESAS[FIESTERA][0] + 9, MESAS[FIESTERA][1] + 14, 47);
            if (u > 2.95 && u < 7) confeti(u - 2.95);
        }
    }

    private void confeti(final double u) {
        encima.add(new Encima() { public void pinta() {
            double x0 = pantallaX(MESAS[FIESTERA][0], MESAS[FIESTERA][1]), y0 = pantallaY(MESAS[FIESTERA][0], MESAS[FIESTERA][1], 62);
            for (int i = 0; i < 130; i++) {
                int lado = i % 2 * 2 - 1;
                double a = Lienzo.azar(i, 1, 33), b = Lienzo.azar(i, 2, 33), k = (1 - Math.exp(-2.6 * u)) / 2.6;
                double x = x0 + lado * 34 - lado * (20 + 230 * a) * k + 3 * Math.sin(u * 5 + i), y = y0 - (90 + 330 * b) * k + (16 + 14 * a) * u * Math.min(1, u * 1.4);
                if (y > y0 + 74 + 20 * b) continue;
                double f = Math.sin(u * (7 + 5 * a) + i), al = Math.min(1, (4 - u) * 1.3);
                int c = FESTIVOS[i % FESTIVOS.length];
                if (f < 0) c = Lienzo.mix(c, 0xffffff, .35);
                for (int j = 0; j < (Math.abs(f) > .5 ? 3 : 2); j++) for (int l = 0; l < 2; l++) punto((int) x + l, (int) y + j, c, al);
            }
        } });
    }

    private static final String[][] NOTAS = {{"...##.", "...#.#", "...#.#", "...#..", ".###..", "####..", ".##..."}, {"..######", "..#....#", "..#....#", "..#....#", ".##...##", "###..###", "##...##."}};

    private void nota(final int i) {
        encima.add(new Encima() { public void pinta() {
            double p = paso(.3, i / 5.0), a = musica * Math.min(1, p * 6) * Math.min(1, (1 - p) * 2.5);
            int x = (int) (pantallaX(BANCO[0], BANCO[1]) + 16 + p * 16 + Math.sin(p * 8 + i * 2) * 8), y = (int) (pantallaY(BANCO[0], BANCO[1], 58) - p * 70);
            String[] n = NOTAS[i % 2];
            for (int k = 0; k < 2; k++) for (int j = 0; j < n.length; j++) for (int l = 0; l < n[j].length(); l++) if (n[j].charAt(l) == '#') {
                if (k == 0) for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) punto(x + l + dx, y + j + dy, 0x24142a, a * .35);
                else punto(x + l, y + j, new int[]{0xffe08a, 0xff9ab8, 0x9ad8ff, 0xb8f0a8, 0xffc080}[i], a);
            }
        } });
    }

    private void vela(int m) {
        cuerpo(MESAS[m][0], MESAS[m][1], 33, 0, 1);
        double x = 4, y = 4;
        v.cilindro(x, y, 0, 1.6, 4.6, 4, 0xb8801c, 0xe0b048);
        v.cilindro(x, y, 1.6, 6, 1.9, 2.6, 0xd8a030, 0xe8b848);
        v.cilindro(x, y, 6, 14, 1.9, 1.9, 0xf6e8cc, 0xfff6e0);
        if (Math.max(w, nub * .6) * luz > .15) {
            v.parte(grupo + 1);
            v.brilla = true;
            v.elipse(x, y, 17.5 + .5 * onda(3, m * .3), 1.7, 1.7, 3.4, 0xffd860);
            v.brilla = false;
        }
        if (m == 2 || m == 4) {          // macetita
            v.parte(grupo + 2);
            v.cilindro(13, -6, 0, 5, 3, 4, 0x8a4a34, 0x5a3024);
            for (int i = 0; i < 7; i++) v.bola(13 + Math.cos(i * 2.4) * 3.4, -6 + Math.sin(i * 2.4) * 3.4, 7.5 + i % 3 * 1.4, 2.4, i % 3 == 0 ? 0xf078a8 : 0x4c9a4c);
        }
    }

    // ---------------------------------------------------------------- muebles que no se mueven

    private void amuebla() {
        int g = 0;
        final int cuero = 0x8c4628, madera = 0x4a2a1c;
        for (int m = 0; m < MESAS.length; m++) {
            for (int s = 0; s < 2; s++) {
                g += 16;
                muebles.cuerpo(OX, OY, sx(m, s), sy(m, s), 0, s == 0 ? 0 : PI / 2, 1, g);
                for (int i = 0; i < 4; i++) {
                    double x = i < 2 ? -13 : 10, y = i % 2 == 0 ? -12.5 : 10;
                    muebles.caja(x, y, 0, x + 2.5, y + 2.5, 9, madera);
                }
                muebles.parte(g + 1);
                muebles.caja(-13, -13, 8.5, 13, 13, 16, cuero, Lienzo.mix(cuero, 0xffb080, .18), null);
                muebles.parte(g + 2);
                muebles.caja(-16.5, -13.5, 9, -12, 13.5, 43, cuero, Lienzo.mix(cuero, 0xffb080, .25), new Volumen.Tela() {
                    public int color(double x, double y, double z) {
                        if (x > .98 && z > .35 && z < .93) {
                            double a = (y * 4 + Math.floor(z * 6) * .5) % 1, b = z * 6 % 1;
                            if (Math.hypot(a - .5, b - .5) < .2) return Lienzo.mix(cuero, 0x200c10, .3);
                        }
                        return z > .96 || y < .06 || y > .94 ? Lienzo.mix(cuero, 0xffb080, .2) : cuero;
                    }
                });
            }
            g += 16;
            muebles.cuerpo(OX, OY, MESAS[m][0], MESAS[m][1], 0, 0, 1, g);
            muebles.cilindro(0, 0, 0, 2.5, 13, 12, 0xa8782c, 0xd8a840);
            muebles.cilindro(0, 0, 2.5, 30, 2.8, 2.8, 0xd0a03c, 0xd0a03c);
            muebles.parte(g + 1);
            muebles.cilindro(0, 0, 29.5, 33, 27, 27.5, 0xb0a2ac, 0xe4dade, new Volumen.Tela() {
                public int color(double x, double y, double z) {
                    if (x * x + y * y > .9) return 0xcfc2c8;
                    double a = x - .35 * y + .2 * Math.sin(y * 4) + .07 * Math.sin(y * 11), b = y + .5 * x - .55 + .12 * Math.sin(x * 6);
                    return Math.abs(a) < .035 || Math.abs(a - .5) < .025 && y > -.3 || Math.abs(b) < .03 && x < .1 ? 0xc6b8c0 : 0xe2d8dc;
                }
            });
        }
        // pizarron de la banqueta
        g += 16;
        muebles.cuerpo(OX, OY, 490, 196, 0, .12, 1, g);
        muebles.caja(-7, -13, 0, -5, 13, 36, 0x6a3c20);
        muebles.parte(g + 1);
        muebles.caja(1, -14, 0, 3.4, 14, 42, 0x8a5028, 0xa86434, new Volumen.Tela() {
            public int color(double x, double y, double z) {
                if (x < .9) return 0x8a5028;
                if (z < .12) return y < .12 || y > .88 ? 0x8a5028 : -1;
                if (y < .1 || y > .9 || z > .93 || z < .19) return 0xa86434;
                double a = 1 - y, b = z;
                if (b > .48 && b < .68 && a > .3 + (.68 - b) * .3 && a < .64 - (.68 - b) * .3) return 0xf4e6c8;
                if (b > .53 && b < .64 && a > .62 && a < .72) return 0xf4e6c8;
                if (b > .74 && b < .86 && (Math.abs(a - .4 - .03 * Math.sin(b * 60)) < .03 || Math.abs(a - .55 - .03 * Math.sin(b * 60)) < .03)) return 0xe8c080;
                if (b > .25 && b < .43 && a > .2 && a < .8 && ((int) (b * 42)) % 3 == 0) return 0xb8b0a8;
                return 0x2c2a30;
            }
        });
        // banco del musico
        g += 16;
        muebles.cuerpo(OX, OY, BANCO[0], BANCO[1], 0, PI / 4, 1.2, g);
        for (int i = 0; i < 4; i++) {
            double a = i * PI / 2 + PI / 4;
            muebles.tubo(new double[]{Math.cos(a) * 9, Math.sin(a) * 9, 1}, new double[]{Math.cos(a) * 6, Math.sin(a) * 6, 19}, 1.5, 1.5, 0x5a3424);
        }
        muebles.parte(g + 1);
        muebles.cilindro(0, 0, 18, 21.5, 10, 10.5, 0x8a5028, 0xb06c3c);
        // tapete del gato
        g += 16;
        muebles.cuerpo(OX, OY, 14, 268, 0, 0, 1, g);
        muebles.cilindro(0, 0, 0, 2, 25, 25, 0x28505c, 0x3c6a78);
        muebles.cilindro(0, 0, 2, 2.6, 20, 20, 0xd8c8b0, 0xe0d2bc);
        muebles.cilindro(0, 0, 2.6, 2.8, 17, 17, 0x3c6a78, 0x4a7c8a);
        gruposMuebles = g;
        muebleAfuera[(g >> 4) - 1] = true;
    }

    // ---------------------------------------------------------------- animales y paseantes

    private static final int GATO = 0xe08a3c;

    private static final double[] PLATO = {34, 2};
    private static final double ALTO = 46, CERCA = 34;
    private static final double[][] RONDA = {{14, 268}, {130, 255}, {250, 215}, {262, 170}, {170, 130}, {60, 140}, {14, 268}},
            IDA = {{14, 268}, {118, 262}, {128, 170}, {62, 98}, {18, 62}}, VUELTA = {{18, 62}, {62, 98}, {128, 170}, {118, 262}, {14, 268}};

    /** Donde va quien lleva la fraccion f del camino: x, y, hacia donde ve, y cuanto ha andado. */
    private static double[] camino(double[][] via, double f) {
        double tot = 0;
        for (int i = 1; i < via.length; i++) tot += Math.hypot(via[i][0] - via[i - 1][0], via[i][1] - via[i - 1][1]);
        double[][] q = new double[3][2];
        for (int k = 0; k < 3; k++) {
            double s = Math.max(0, Math.min(tot, f * tot + (k == 0 ? 0 : k == 1 ? -11 : 11)));
            for (int i = 1; i < via.length; i++) {
                double d = Math.hypot(via[i][0] - via[i - 1][0], via[i][1] - via[i - 1][1]);
                if (s <= d || i == via.length - 1) {
                    q[k][0] = entre(via[i - 1][0], via[i][0], Math.min(1, s / d));
                    q[k][1] = entre(via[i - 1][1], via[i][1], Math.min(1, s / d));
                    break;
                }
                s -= d;
            }
        }
        return new double[]{q[0][0], q[0][1], Math.atan2(q[2][1] - q[1][1], q[2][0] - q[1][0]), f * tot};
    }

    /** Duerme casi todo el dia, pero a media manana se roba un pan de la barra, y de noche, ya sin gente, da su ronda. */
    private void gato() {
        double x = 14, y = 268, z = 0, g = PI / 4, andado = 0, salto = 0, agacha = 0, e = t - (CIERRA + .8), r = t - ROBO;
        boolean parado = false, anda = false, pan = false;
        double[] c = null;
        if (e > 0 && e < 6.1) {
            parado = true;
            anda = e < 2.2 || e > 3;
            c = camino(RONDA, e < 2.2 ? e / 5.3 : e < 3 ? 2.2 / 5.3 : Math.min(1, (e - .8) / 5.3));
        } else if (r > 0 && r < 9.7) {
            parado = true;
            pan = r > 6.45;
            if (r < .6) z = 2;
            else if (r < 4.6) {
                anda = true;
                c = camino(IDA, (r - .6) / 4);
            } else if (r < 7.4) {
                double sube = suave(5.1, 5.55, r), baja = suave(6.95, 7.4, r);
                x = entre(18, 15, sube) + 3 * baja + 6 * suave(5.6, 6.2, r) * (1 - baja);
                y = entre(62, 4, sube) + 58 * baja;
                z = ALTO * sube * (1 - baja) + 20 * Math.sin(PI * sube) + 10 * Math.sin(PI * baja);
                g = r < 5.55 ? -PI / 2 : entre(-PI / 2, .1, suave(5.55, 5.8, r)) + 1.6 * suave(6.6, 6.95, r);
                anda = r > 5.6 && r < 6.2;
                andado = 30 * suave(5.6, 6.2, r);
                agacha = suave(4.65, 4.9, r) - suave(5, 5.1, r) + suave(6.2, 6.4, r) - suave(6.5, 6.7, r);
                salto = Math.sin(PI * sube) + Math.sin(PI * baja);
            } else {
                anda = true;
                c = camino(VUELTA, Math.min(1, (r - 7.4) / 2.3));
            }
        }
        if (c != null) {
            x = c[0];
            y = c[1];
            g = c[2];
            andado = c[3];
        }
        if (sombras) {
            if (parado && z < 30) sombra(x, y, 13 - z * .15, .36);
            return;
        }
        int q = cuerpo(x, y, parado ? z : 2, g, 1.2);
        double cerca = y < 50 ? CERCA * suave(50, 25, y) : 0;
        v.acerca(cerca);
        final int o = GATO, l = 0xfff0dc;
        Volumen.Tela rayas = new Volumen.Tela() {
            public int color(double X, double Y, double Z) { return Z < -.45 ? l : Math.sin(X * 9) > .8 && Z > -.1 ? 0xb05c20 : o; }
        };
        if (parado) {
            double corre = r > 7.4 && r < 9.7 ? 1.5 : 1, f = andado / 20 / corre * 2 * PI, b = -2.5 * agacha;
            for (int i = 0; i < 4; i++) {
                v.parte(q + 1 + i);
                double k = f + (i % 3 == 0 ? 0 : PI), a = anda ? Math.sin(k) * 4 * corre : i < 2 ? 7 * salto : -7 * salto, lx = i < 2 ? 9 : -8, ly = i % 2 == 0 ? -3.4 : 3.4;
                v.tubo(new double[]{lx, ly, 11 + b}, new double[]{lx + a, ly, 2 + (anda ? Math.max(0, Math.cos(k)) * 2 * corre : 0)}, 2.5, 2, i < 2 ? l : o);
            }
            v.parte(q + 5);
            v.elipse(0, 0, 13 + b, 13.5, 6, 6, o, rayas);
            v.parte(q + 6);
            double alza = r > 4.6 && r < 5.1 ? 3 : 0, cz = 20 + b + alza - 7 * (r > 6 && r < 7 ? agacha : 0);
            cabezaGato(16, cz, false);
            if (pan) {
                v.parte(q + 9);
                cuerno(25.5, 0, cz - 3, 1.25);
            }
            v.parte(q + 7);
            double m = 2 * onda(r > 0 && r < 9.7 ? 1.4 : .8, 0);
            v.tubo(new double[]{-12, 0, 15 + b}, new double[]{-18, m, 24 + b}, 2.3, 2, o);
            v.tubo(new double[]{-18, m, 24 + b}, new double[]{-17, 2 * m, 32 + b}, 2, 1.7, 0xb05c20);
            return;
        }
        boolean come = r >= 9.7 && r < 15;
        double aire = .5 + .5 * onda(.28, 0);
        v.elipse(-4, 2, 6, 9, 14, 6.5 + aire, o, new Volumen.Tela() {
            public int color(double X, double Y, double Z) { return Z < -.3 ? l : Z > .1 && Math.abs(Math.abs(Y + .1) - .32) < .07 ? 0xb05c20 : o; }
        });
        v.parte(q + 7);
        for (int i = 0; i < 10; i++) {
            double a = 1.5 - i * .2;
            v.bola(-4 + Math.cos(a) * 12, 2 + Math.sin(a) * 14, 2.6, 2.5, i > 7 ? l : i % 4 == 2 ? 0xb05c20 : o);
        }
        v.cuerpo(OX, OY, x + 11, y - 5, 2, g, 1.25, q + 6);
        cabezaGato(0, come ? 9 + Math.max(0, onda(2.4, 0)) : 7, !come);
        if (come) {
            v.parte(q + 9);
            if (r < 14) cuerno(11, 1, 2.5, 1 - .55 * (r - 9.7) / 4.3);
            return;
        }
        for (int i = 0; i < 2; i++) {
            final double p = paso(.3, i * .5);
            encima.add(new Encima() { public void pinta() {
                int zx = (int) (pantallaX(14, 268) + 10 + p * 9), zy = (int) (pantallaY(14, 268, 26) - p * 20);
                for (int j = 0; j < 5; j++) {
                    punto(zx + j, zy, 0xe8ecff, 1 - p);
                    punto(zx + j, zy + 4, 0xe8ecff, 1 - p);
                    punto(zx + 4 - j, zy + j, 0xe8ecff, 1 - p);
                }
            } });
        }
    }

    private void cabezaGato(double x, double z, final boolean duerme) {
        for (int i = -1; i <= 1; i += 2) {
            v.tubo(new double[]{x - 1, i * 4.2, z + 4}, new double[]{x - 1.5, i * 5, z + 9}, 2.6, .8, GATO);
        }
        v.elipse(x, 0, z, 7, 7.6, 6.6, GATO, new Volumen.Tela() {
            public int color(double X, double Y, double Z) {
                double a = Math.abs(Y);
                if (X > .3) {
                    if (a > .28 && a < .56 && (duerme ? Z > -.02 && Z < .1 : Z > -.1 && Z < .32)) return duerme ? 0x5a2c14 : a > .44 ? 0x1a1016 : 0x8ce070;
                    if (a < .12 && Z > -.3 && Z < -.14) return 0xe86878;
                    if (a < .42 && Z < -.14) return 0xfff0dc;
                }
                return X > -.2 && X < .7 && Z > .5 && (a < .1 || a > .26 && a < .36) ? 0xb05c20 : GATO;
            }
        });
    }

    private void perro(Actor a, Donde d, double g) {
        double x = d.x + Math.cos(g) * 46, y = d.y + Math.sin(g) * 46;
        final int c = a.perro == 1 ? 0xe8c48c : 0x5a4038, l = a.perro == 1 ? 0xfff0d8 : 0xc89870, o = Lienzo.mix(c, 0x301418, .35);
        int q = cuerpo(x, y, 0, g, 1.15);
        double f = d.andado / 24 * 2 * PI;
        for (int i = 0; i < 4; i++) {
            v.parte(q + 1 + i);
            double k = Math.sin(f + (i % 3 == 0 ? 0 : PI)) * 4.5, lx = i < 2 ? 9 : -9, ly = i % 2 == 0 ? -4 : 4;
            v.tubo(new double[]{lx, ly, 12}, new double[]{lx + k, ly, 2.2 + Math.max(0, Math.cos(f + (i % 3 == 0 ? 0 : PI))) * 2}, 3, 2.3, c);
        }
        v.parte(q + 5);
        v.elipse(0, 0, 14.5, 14, 7, 6.8, c);
        v.elipse(9, 0, 13.5, 6, 6, 6, l);
        v.parte(q + 6);
        final boolean jadea = paso(1, 0) < .6;
        v.elipse(15, 0, 24, 7.6, 7.6, 7.4, c, new Volumen.Tela() {
            public int color(double X, double Y, double Z) { double b = Math.abs(Y); return X > .3 && b > .28 && b < .5 && Z > -.05 && Z < .3 ? 0x1a1016 : c; }
        });
        v.elipse(21.5, 0, 21.5, 4.6, 4.2, 3.6, l);
        v.bola(25.5, 0, 23, 1.7, 0x1a1016);
        if (jadea) v.elipse(24, 0, 18, 2, 1.8, 2, 0xf07080);
        for (int i = -1; i <= 1; i += 2) v.elipse(13, i * 7.4, 23.5, 3.4, 2, 5.6, o);
        v.parte(q + 7);
        double m = 5 * onda(3, 0);
        v.tubo(new double[]{-12, 0, 18}, new double[]{-19, m, 27}, 2.8, 2, c);
        v.parte(q + 8);
        v.elipse(9.6, 0, 18.5, 3, 5.6, 3.4, 0xe04858);
        // correa: de la mano al collar
        final double hx = d.x + Math.cos(g) * 9 - Math.sin(g) * -14, hy = d.y + Math.sin(g) * 9 + Math.cos(g) * -14, cx = x + Math.cos(g) * 10, cy = y + Math.sin(g) * 10;
        cuerpo(0, 0, 0, 0, 1);
        ambiente[grupo >> 4 & 255] = ambFuera;
        double ax = hx, ay = hy, az = 28;
        for (int i = 1; i <= 10; i++) {
            double u = i / 10.0, bx = entre(hx, cx, u), by = entre(hy, cy, u), bz = entre(28, 22, u) - Math.sin(PI * u) * 5;
            v.tubo(new double[]{ax, ay, az}, new double[]{bx, by, bz}, .7, .7, 0xc03c4c);
            ax = bx; ay = by; az = bz;
        }
    }

    private final Persona chico = new Persona();

    private void nino(Actor a, Donde d, double g) {
        final double x = d.x + Math.cos(g - .9) * 30, y = d.y + Math.sin(g - .9) * 30;
        chico.piel = 3;
        chico.pelo = Persona.GORRA;
        chico.tela = 0xffc840;
        chico.tinte = NEGRO;
        chico.ropa = 0xffc840;
        chico.pantalon = 0x4868b0;
        chico.zapato = 0xe04c4c;       // impermeable y botas
        chico.reposo();
        chico.camina(d.andado / .92, d.vel);
        chico.sonrie = true;
        double k = paso(1.25, 0), alto = k < .6 ? Math.sin(PI * k / .6) : 0;
        chico.manos[0] = new double[]{3, -13, 30 + 12 * alto};
        chico.manos[1] = new double[]{3, 13, 30 + 12 * alto};
        if (alto > 0) for (int i = 0; i < 2; i++) chico.pies[i] = new double[]{3 - 5 * i, i == 0 ? -4 : 4, 3 * alto};
        int q = cuerpo(x, y, 15 * alto, g, .92);
        chico.dibuja(v, q);
        final double cae = (k - .6) / .4;
        if (cae >= 0 && mojado > .2) encima.add(new Encima() { public void pinta() {
            double X = pantallaX(x, y), Y = pantallaY(x, y, 0);
            onda(X, Y, 6 + 13 * cae, .8 * (1 - cae));
            for (int i = 0; i < 9; i++) {
                double a = i * .7, px = X + Math.cos(a) * (5 + 15 * cae), py = Y + Math.sin(a) * (2 + 7 * cae) - 16 * Math.sin(PI * Math.min(1, cae * 1.1));
                punto((int) px, (int) py, 0xe8f4ff, 1 - cae);
                punto((int) px, (int) py + 1, 0xa8c8e8, 1 - cae);
            }
        } });
    }

    // ---------------------------------------------------------------- globos y corazones

    private void amor(final double X, final double Y, final double e) {
        encima.add(new Encima() { public void pinta() {
            double x = pantallaX(X, Y), y = pantallaY(X, Y, 84);
            for (int i = 0; i < 3; i++) {
                double p = paso(.3, i / 3.0);
                icono(AMOR, x - 5 + Math.sin(p * 7 + i * 2) * 6, y - p * 30, Math.min(1, (1 - p) * 2) * Math.min(1, e - 2));
            }
        } });
    }

    private static final String[][] ICONOS = {{}, {
            "...w..w...", "..w..w....", "...w..w...", "..........", "#######...", "#%%%%%###.", "#%%%%%#.#.", "#%%%%%###.", ".#%%%#....", "#######..."}, {
            "..........", "...oOOo...", "..oOdOOo..", ".oOdOOdOo.", "oOdOOdOOdo", "oOO.oo.OOo", "oO......Oo", ".o......o.", "..........", ".........."}, {
            "....r.....", "...rrr....", "..wwwwww..", ".wwwwwwwww", "pppppppppp", "yyyyyyyyyy", "pppppppppp", "yyyyyyyyyy", "dddddddddd", ".........."}, {
            "..........", ".rr...rr..", "rRRr.rrrr.", "rRrrrrrrr.", "rrrrrrrrr.", ".rrrrrrr..", "..rrrrr...", "...rrr....", "....r.....", ".........."}, {
            "...rrrr...", "...rRrr...", "...rRrr...", "...rrrr...", "....rr....", "....rr....", "..........", "....rr....", "...rRrr...", "....rr...."}};

    private void icono(int n, double x, double y, double a) {
        for (int j = 0; j < 10; j++) for (int i = 0; i < 10; i++) {
            int k = "#%woOdrRpy".indexOf(ICONOS[n][j].charAt(i));
            if (k >= 0) punto((int) x + i, (int) y + j, new int[]{0x6a4a50, 0xf0e0d8, 0xd8c8cc, 0xa8602c, 0xe8a04c, 0xc07c38, 0xff5078, 0xffa8bc, 0xff9ab0, 0xffe0a0}[k], a);
        }
    }

    private void globo(final double X, final double Y, final int que, final double f) {
        if (f < .3) return;
        encima.add(new Encima() { public void pinta() {
            int cx = (int) pantallaX(X, Y) - 27, cy = (int) (pantallaY(X, Y, 88) + (1 - f) * 8);
            for (int j = -12; j <= 12; j++) for (int i = -14; i <= 14; i++) {
                double d = Math.pow(Math.abs(i) / 14.5, 3) + Math.pow(Math.abs(j) / 12.5, 3);
                if (d < 1) punto(cx + i, cy + j, d > .74 ? 0x3a2430 : 0xfffaf2, 1);
            }
            for (int j = 0; j < 7; j++) for (int i = 0; i < 7 - j; i++) punto(cx + 5 + i + j, cy + 10 + j, i == 0 || i == 6 - j ? 0x3a2430 : 0xfffaf2, 1);
            icono(que, cx - 5, cy - 5, 1);
        } });
    }
}
