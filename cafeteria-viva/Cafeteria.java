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
    static final double T = 60, CIERRA = 52, ABRE = 57.5;
    private static final int OX = 240, OY = 600, CORRE = 187;
    private static final double D = Math.sqrt(.5), E = 1.4, V = 78, PI = Math.PI;

    final int[] px = new int[W * H];
    double t, h, w, luz;

    private final int[] dia = new int[W * H], noche = new int[W * H], apagado = new int[W * H];
    private final byte[] zona = new byte[W * H];
    private final float[] fondoZ = new float[W * H], farol = new float[W * H];
    private final boolean[] brasa = new boolean[W * H];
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
                brasa[i] = true;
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
        System.arraycopy(fondoZ, 0, muebles.z, 0, fondoZ.length);
        ruta = new Ruta();
        amuebla();
        reparto();
    }

    static double pantallaX(double x, double y) { return OX + (x - y) * D; }
    static double pantallaY(double x, double y, double z) { return OY + (x + y) * D * .5 - z * .8660254; }

    private double onda(double porSegundo, double fase) { return Math.sin((t / T * Math.round(porSegundo * T) + fase) * 2 * PI); }
    private double paso(double porSegundo, double fase) { double f = t / T * Math.round(porSegundo * T) + fase; return f - Math.floor(f); }
    private static double suave(double a, double b, double x) { return Mundo.suave(a, b, x); }
    private static double entre(double a, double b, double f) { return a + (b - a) * f; }

    // ---------------------------------------------------------------- hora

    private static final double[] SEG = {0, 31, CIERRA, T}, RELOJ = {6.5, 17.6, 22.7, 30.5};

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
        int ti = tabla(TINTE, h);
        ambDentro = Lienzo.mix(Lienzo.mix(ti, 0xffffff, .35), Lienzo.mix(0x4a5690, 0xffe0bc, luz), w);
        ambFuera = Lienzo.mix(ti, Lienzo.mix(0x7a7ab0, 0xd8b8b8, luz), w);
        cielo();
        for (int i = CORRE * W; i < px.length; i++) {
            if (zona[i] == 1) continue;
            int c = Lienzo.mul(dia[i], ti);
            if (w > 0) {
                double l = Math.max(luz, farol[i]);
                c = Lienzo.mix(c, l <= 0 ? apagado[i] : l >= 1 ? noche[i] : Lienzo.mix(apagado[i], noche[i], l), w);
            }
            px[i] = c;
        }
        fuego();
        vapor();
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
        luces();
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

    private void disco(double cx, double cy, double r, int c, int l) {
        for (int y = (int) (cy - r); y <= cy + r; y++) for (int x = (int) (cx - r); x <= cx + r; x++) {
            double dx = x + .5 - cx, dy = y + .5 - cy, d = dx * dx + dy * dy;
            if (d < r * r) punto(x, y, -dx - dy > r * .35 ? l : c, 1);
        }
    }

    private void cielo() {
        int a = tabla(ARRIBA, h), b = tabla(ABAJO, h), m = tabla(MEDIO, h);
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
            brillo(x, y, 110, c, .4);
            disco(x, y, 19, c, Lienzo.mix(c, 0xffffff, .5));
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
        int n = tabla(NUBE, h), ns = Lienzo.mix(n, a, .34);
        double[][] nubes = {{60, 90, 1.5}, {300, 160, 1.1}, {520, 250, 1.6}, {690, 120, 1}, {180, 330, 1.2}};
        for (int i = 0; i < nubes.length; i++) nube((nubes[i][0] + paso(1 / T, 0) * 800) % 800 - 190, nubes[i][1], nubes[i][2], i, n, ns, entre(.95, .5, w));
        if (h > 7.5 && h < 18.4) for (int i = 0; i < 6; i++) {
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

    // ---------------------------------------------------------------- fuego, vapor, luces

    private double lumbre() {
        return luz * Math.max(suave(16.5, 17.5, h), 1 - suave(8, 9, h));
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
        double k = w * luz;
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
    private static final double SILLA = 35;
    private static final double[] CAJA = {226, 62}, RECOGE = {56, 60}, ENTRA = {468, 268}, LLEGA = {511, 262}, SALE = {468, 308}, FUERA = {537, 304}, MESERA = {-8, 112}, CHAROLA = {12, 66};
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
            if (Math.hypot(x - 14, y - 268) < 26) return false;        // tapete del gato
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

    private static final int CAMINA = 0, ESPERA = 1, PIDE = 2, RECIBE = 3, SENTADO = 4, SIRVE = 5, COBRA = 6, PREPARA = 7, TOMA = 8;
    private static final int LAP = 1, LIBRO = 2, PLATICA = 3, CEL = 4;
    static final int CAFE = 1, PAN = 2, PASTEL = 3, AMOR = 4;

    private static final class Paso {
        int tipo, cosa, modo, pide, mesa, lado;
        double dura, x0, y0, x1, y1, giro, servido, largo;
        double[][] via;
    }

    final class Actor {
        final Persona p = new Persona();
        final String nombre;
        final List<Paso> pasos = new ArrayList<Paso>();
        double t0, x, y, total, escala = E;
        int cosa, perro;
        boolean nino, directo;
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
            Paso q = pon(CAMINA, l / V + .25, 0);
            q.via = via;
            q.largo = l;
            x = nx;
            y = ny;
            q.x1 = x;
            q.y1 = y;
            return this;
        }

        Actor ve(double[] a) { return ve(a[0], a[1]); }

        Actor espera(double d, double giro) {
            if (d > .02) pon(ESPERA, d, giro);
            return this;
        }

        Actor hasta(double seg, double giro) { return espera(seg - ahora(), giro); }

        private double tarda(double ax, double ay, double bx, double by) { return Math.hypot(bx - ax, by - ay) / V + .25; }

        /** Entra, hace fila, pide y recoge. */
        Actor pide(int que, boolean llevar) {
            ve(LLEGA).ve(ENTRA);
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
                if (d.p.tipo == CAMINA) {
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
        if (p.tipo == CAMINA) {
            double k = .25, s = e < k ? V * e * e / 2 / k : e > p.dura - k ? p.largo - V * (p.dura - e) * (p.dura - e) / 2 / k : V * (e - k / 2);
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
        } else if (p.tipo == PREPARA) {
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
    double[] ajustes = {-4.00, -3.47, 1.44, 1.67, -0.44, -0.87, -2.04, -2.66, -3.05, -2.97, -1.13, -3.19, -0.45, -2.90, 0.20, -3.24, -1.29, -4.00, 0.18, -3.93, -4.00, -0.05, -1.19, -3.02, 3.38, -4.00};
    private int turno;
    boolean giros = true;

    private double ajuste() { return turno < ajustes.length ? ajustes[turno++] : 0; }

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

        // clientes de barra
        a = llega("oficina", -1 + ajuste(), 1);
        p = viste(a, 1, Persona.COPETE, NEGRO, 0x3a4460, OSCURO, 0x5a3a2a, false);
        p.playera = CREMA;
        p.lentes = true;
        a.pide(CAFE, true).sal(1);

        a = llega("madrugador", 1.6 + ajuste(), 1);
        p = viste(a, 2, Persona.COPETE, CASTANO, 0xd8d0c4, 0x50584a, 0x6a4630, false);
        p.barba = 2;
        p.lentes = true;
        a.pide(PAN, false).sienta(4, 1, 18 + ajuste(), LIBRO).sal(1);

        a = llega("compu", 4 + ajuste(), 1);
        p = viste(a, 4, Persona.RIZADO, NEGRO, 0xe09a30, MEZCLILLA, CREMA, false);
        p.lentes = true;
        a.pide(CAFE, false).sienta(0, 1, 34 + ajuste(), LAP).sal(1);

        a = llega("corredora", 9.5 + ajuste(), 1);
        p = viste(a, 1, Persona.COLETA, ROJO, 0xf0629a, OSCURO, 0x70e0c0, true);
        p.tela = CREMA;
        a.pide(PAN, true).sal(1);

        a = llega("lectora", 14 + ajuste(), 1);
        p = viste(a, 2, Persona.LARGO, CASTANO, 0x2f8f6a, ARENA, CREMA, true);
        p.falda = 0xd8c8a8;
        a.pide(PASTEL, false).sienta(4, 0, 42.5 + ajuste(), LIBRO).sal(1);

        a = llega("gorra azul", 18.5 + ajuste(), 1);
        p = viste(a, 1, Persona.GORRA, CHOCO, 0x2a2a34, MEZCLILLA, CREMA, false);
        p.tela = 0x2c56b8;
        p.barba = 1;
        a.pide(CAFE, false).sienta(4, 1, 44 + ajuste(), PLATICA).sal(1);

        a = llega("mochila", 24 + ajuste(), 1);
        p = viste(a, 5, Persona.GORRO, NEGRO, 0x4a5068, OSCURO, 0xe04c4c, false);
        p.tela = 0xe8b838;
        p.mochila = true;
        a.pide(PAN, true).sal(1);

        a = llega("chamarra roja", 28.5 + ajuste(), 1);
        p = viste(a, 3, Persona.CORTO, NEGRO, 0xc43c40, OSCURO, CREMA, false);
        p.barba = 2;
        p.playera = CREMA;
        a.pide(CAFE, false).sienta(0, 0, 42.5 + ajuste(), PLATICA).sal(1);

        a = llega("rubia", 31.5 + ajuste(), 1);
        p = viste(a, 0, Persona.LARGO, RUBIO, CREMA, MEZCLILLA, 0xc04a60, true);
        p.falda = 0xc8506c;
        a.pide(AMOR, false).sienta(0, 1, 43 + ajuste(), PLATICA).sal(1);

        a = llega("gorra blanca", 33.5 + ajuste(), 1);
        p = viste(a, 2, Persona.GORRA, CHOCO, GRIS, MEZCLILLA, CREMA, false);
        p.tela = CREMA;
        p.audifonos = true;
        a.pide(CAFE, true).sal(1);

        // las parejas que atiende la mesera
        mesera = new Actor("mesera", -2.6, LLEGA[0], LEJOS);
        p = viste(mesera, 4, Persona.COLETA, NEGRO, CREMA, OSCURO, CREMA, true);
        p.delantal = 0xb8483c;
        p.tela = 0xffc850;
        mesera.ve(LLEGA).ve(ENTRA).ve(MESERA);
        Actor[] d = pareja(1.5 + ajuste(), 3, 19.5 + ajuste());
        viste(d[0], 1, Persona.COPETE, NEGRO, CREMA, OSCURO, 0x2c2c38, false).negros = true;
        viste(d[1], 1, Persona.LARGO, NEGRO, OSCURO, OSCURO, CREMA, true);
        sirve(d);
        d = pareja(12.5 + ajuste(), 2, 45 + ajuste());
        viste(d[0], 5, Persona.CORTO, NEGRO, 0x3c8a9c, ARENA, CREMA, false);
        viste(d[1], 4, Persona.CHONGO, NEGRO, 0xe8b04c, MEZCLILLA, CREMA, true);
        sirve(d);
        d = pareja(25 + ajuste(), 1, 43 + ajuste());
        viste(d[0], 0, Persona.CORTO, CANA, 0x54705c, ARENA, 0x5a3a2a, false).barba = 2;
        viste(d[1], 1, Persona.CHONGO, CANA, 0xa85a7c, 0x54506c, 0x5a3a2a, true).lentes = true;
        Actor[] f = pareja(27.5 + ajuste(), 3, 47 + ajuste());
        p = viste(f[0], 1, Persona.CORTO, CASTANO, 0x2a2a34, OSCURO, CREMA, false);
        p.barba = 2;
        p.negros = true;
        viste(f[1], 2, Persona.LARGO, RUBIO, 0xe8e0ec, OSCURO, CREMA, true);
        sirve(d, f);
        mesera.sal(1);

        // los que nomas pasan
        a = new Actor("perro claro", 5 + ajuste(), 90, ACERA + 6);
        viste(a, 1, Persona.GORRO, CASTANO, 0x48a07c, MEZCLILLA, CREMA, true).tela = 0xd0508c;
        a.perro = 1;
        a.directo = true;
        a.ve(ACERA + 6, ACERA + 6).ve(ACERA + 6, 60);
        a = new Actor("perro oscuro", 40 + ajuste(), 90, ACERA + 6);
        viste(a, 4, Persona.CORTO, NEGRO, 0x5a6ab8, OSCURO, CREMA, false).barba = 2;
        a.perro = 2;
        a.directo = true;
        a.ve(ACERA + 6, ACERA + 6).ve(ACERA + 6, 60);
        a = new Actor("mama", 23 + ajuste(), 90, ACERA + 6);
        viste(a, 3, Persona.LARGO, NEGRO, 0xe07a5c, MEZCLILLA, CREMA, true);
        a.nino = true;
        a.directo = true;
        a.ve(ACERA + 6, ACERA + 6).ve(ACERA + 6, 60);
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
        mesera.hasta(listos - 1.5, PI / 4);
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
                if (d.y > 0 && d.p.tipo != SENTADO) sombra(d.x, d.y, 15, .36);
                if (a.perro > 0) sombra(d.x + Math.cos(g) * 46, d.y + Math.sin(g) * 46, 15, .36);
                if (a.nino) sombra(d.x + Math.cos(g - .9) * 30, d.y + Math.sin(g - .9) * 30, 10, .36);
                continue;
            }
            persona(a, d, g);
            if (a.perro > 0) perro(a, d, g);
            if (a.nino) nino(a, d, g);
        }
        gato();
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
                lleva(p, e < q.dura / 2 || q.pide > 0 ? Persona.CHAROLA : Persona.NADA);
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
                } else {       // limpia la barra
                    p.manos[0] = new double[]{12, -4 + 5 * onda(.8, 0), 30};
                    p.cabezaGiro = .5 * onda(.13, 0);
                }
                break;
            }
            case PREPARA: {
                double m = -1;
                for (double[] c : cafes) if (t - c[0] > -.3 && t - c[0] < 3) m = t - c[0];
                if (m < 0) {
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
        int g = cuerpo(d.x, d.y, 0, giro, a.escala);
        p.dibuja(v, g);
        if (q.cosa == Persona.TAZA && q.tipo == CAMINA) {
            double c = Math.cos(giro), s = Math.sin(giro), fx = 12 * a.escala, fy = -4 * a.escala;
            humito(d.x + fx * c - fy * s, d.y + fx * s + fy * c, 34 * a.escala);
        }
    }

    private static void lleva(Persona p, int cosa) {
        p.objeto = cosa;
        if (cosa == Persona.NADA || cosa == Persona.BOLSA) return;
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

    private void vela(int m) {
        cuerpo(MESAS[m][0], MESAS[m][1], 33, 0, 1);
        double x = 4, y = 4;
        v.cilindro(x, y, 0, 1.6, 4.6, 4, 0xb8801c, 0xe0b048);
        v.cilindro(x, y, 1.6, 6, 1.9, 2.6, 0xd8a030, 0xe8b848);
        v.cilindro(x, y, 6, 14, 1.9, 1.9, 0xf6e8cc, 0xfff6e0);
        if (w * luz > .15) {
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

    private void gato() {
        double x = 14, y = 268, g = PI / 4;
        boolean anda = false;
        double andado = 0, e = t - (CIERRA + .8);
        // de noche, ya sin gente, da su ronda
        double[][] via = {{14, 268}, {130, 255}, {250, 215}, {262, 170}, {170, 130}, {60, 140}, {14, 268}};
        if (e > 0 && e < 6.1) {
            double l = 0, tot = 0;
            for (int i = 1; i < via.length; i++) tot += Math.hypot(via[i][0] - via[i - 1][0], via[i][1] - via[i - 1][1]);
            double s = tot * (e < 2.2 ? e / 5.2 : e < 3 ? 2.2 / 5.2 : Math.min(1, (e - .8) / 5.2));
            anda = e < 2.2 || e > 3;
            andado = s;
            for (int i = 1; i < via.length; i++) {
                double d = Math.hypot(via[i][0] - via[i - 1][0], via[i][1] - via[i - 1][1]);
                if (s <= l + d || i == via.length - 1) {
                    double f = Math.min(1, (s - l) / d);
                    x = entre(via[i - 1][0], via[i][0], f);
                    y = entre(via[i - 1][1], via[i][1], f);
                    g = Math.atan2(via[i][1] - via[i - 1][1], via[i][0] - via[i - 1][0]);
                    break;
                }
                l += d;
            }
        }
        if (sombras) {
            if (e > 0 && e < 6.1) sombra(x, y, 13, .36);
            return;
        }
        int q = cuerpo(x, y, e > 0 && e < 6.1 ? 0 : 2, g, 1.2);
        final int c = GATO, l = 0xfff0dc;
        Volumen.Tela rayas = new Volumen.Tela() {
            public int color(double X, double Y, double Z) { return Z < -.45 ? l : Math.sin(X * 9) > .8 && Z > -.1 ? 0xb05c20 : c; }
        };
        if (e > 0 && e < 6.1) {
            double f = andado / 20 * 2 * PI;
            for (int i = 0; i < 4; i++) {
                v.parte(q + 1 + i);
                double a = anda ? Math.sin(f + (i % 3 == 0 ? 0 : PI)) * 4 : 0, lx = i < 2 ? 9 : -8, ly = i % 2 == 0 ? -3.4 : 3.4;
                v.tubo(new double[]{lx, ly, 11}, new double[]{lx + a, ly, 2 + (anda ? Math.max(0, Math.cos(f + (i % 3 == 0 ? 0 : PI))) * 2 : 0)}, 2.5, 2, i < 2 ? l : c);
            }
            v.parte(q + 5);
            v.elipse(0, 0, 13, 13.5, 6, 6, c, rayas);
            v.parte(q + 6);
            cabezaGato(16, 20, false);
            v.parte(q + 7);
            v.tubo(new double[]{-12, 0, 15}, new double[]{-18, 2 * onda(.8, 0), 24}, 2.3, 2, c);
            v.tubo(new double[]{-18, 2 * onda(.8, 0), 24}, new double[]{-17, 4 * onda(.8, 0), 32}, 2, 1.7, 0xb05c20);
            return;
        }
        double r = .5 + .5 * onda(.28, 0);
        v.elipse(-4, 2, 6, 9, 14, 6.5 + r, c, new Volumen.Tela() {
            public int color(double X, double Y, double Z) { return Z < -.3 ? l : Z > .1 && Math.abs(Math.abs(Y + .1) - .32) < .07 ? 0xb05c20 : c; }
        });
        v.parte(q + 7);
        for (int i = 0; i < 10; i++) {
            double a = 1.5 - i * .2;
            v.bola(-4 + Math.cos(a) * 12, 2 + Math.sin(a) * 14, 2.6, 2.5, i > 7 ? l : i % 4 == 2 ? 0xb05c20 : c);
        }
        v.cuerpo(OX, OY, x + 11, y - 5, 2, g, 1.25, q + 6);
        cabezaGato(0, 7, true);
        if (w < .95 || luz > .5 || t > CIERRA) for (int i = 0; i < 2; i++) {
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
        chico.pelo = Persona.CORTO;
        chico.tinte = NEGRO;
        chico.ropa = 0xffc840;
        chico.pantalon = 0x4868b0;
        chico.zapato = 0xe04c4c;
        chico.reposo();
        chico.camina(d.andado / .92, d.vel);
        chico.sonrie = true;
        chico.manos[0] = new double[]{5, -10, 36};
        int q = cuerpo(x, y, 0, g, .92);
        chico.dibuja(v, q);
        double gx = x + 5 * onda(.5, 0), gy = y + 5 * onda(.4, .3), gz = 104;
        cuerpo(0, 0, 0, 0, 1);
        ambiente[grupo >> 4 & 255] = ambFuera;
        v.tubo(new double[]{x + 8 * Math.cos(g) + 9 * Math.sin(g), y + 8 * Math.sin(g) - 9 * Math.cos(g), 33}, new double[]{gx, gy, gz - 14}, .6, .6, 0xe8e0e8);
        v.parte(grupo + 1);
        v.elipse(gx, gy, gz, 13, 13, 16, 0xf04860);
        v.bola(gx + 3, gy + 3, gz - 16, 2, 0xb82c48);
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
            "..........", ".rr...rr..", "rRRr.rrrr.", "rRrrrrrrr.", "rrrrrrrrr.", ".rrrrrrr..", "..rrrrr...", "...rrr....", "....r.....", ".........."}};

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
