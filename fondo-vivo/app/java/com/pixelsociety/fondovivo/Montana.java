package com.pixelsociety.fondovivo;

/**
 * Pueblo nevado con pista de esqui, en 360x780 pixeles.
 *
 * El paisaje son cuatro pinturas del mismo lugar (amanecer, dia, atardecer y noche) que se mezclan segun la hora; todo
 * lo que se mueve se dibuja encima. Las pinturas miden 439 de ancho: lo que sobra se usa al inclinar el celular.
 */
final class Montana extends Mundo {
    static final int W = 439, H = 780;
    private static final int ANCHO = 360;
    private static final int ALBA = 0, DIA = 1, TARDE = 2, NOCHE = 3;
    /** Renglon donde empieza el barandal: de ahi para abajo todo esta cerca. */
    private static final int BARANDAL = 655;

    // hora -> pintura
    private static final double[] HORAS = {0, 5.2, 6.4, 7.2, 9, 16.6, 18.4, 19.1, 20.5, 24};
    private static final int[] CUAL = {NOCHE, NOCHE, ALBA, ALBA, DIA, DIA, TARDE, TARDE, NOCHE, NOCHE};
    private static final int[] AMB = {0xb8b4dc, 0xffffff, 0xffc0b4, 0x6e7cc0};
    private static final int[] FILO = {0xffd0c8, 0xfffbea, 0xff9a5a, 0x9cc0ff};

    private final int[][] arte;
    /** La noche con todas las luces apagadas. */
    private final int[] nocheApagada = new int[W * H];
    private final boolean[] cielo = new boolean[W * H];
    /** Que tan iluminado por una ventana esta cada pixel de noche, 0..255. */
    private final int[] calido = new int[W * H];
    /** Lo que tapa a los esquiadores. */
    private final boolean[] enfrente = new boolean[W * H];
    private final int[] base = new int[W * H];

    private double horaBase = -1, pilaBase = -1;
    private final double[] peso = new double[4];
    private int amb, ambTibio, filo;
    private double ambLuz;
    private double noche, tormenta;

    /** @param arte las pinturas de amanecer, dia, atardecer y noche, de 439x780 en ARGB */
    Montana(int[][] arte) {
        super(W, ANCHO, H);
        this.arte = arte;
        mascaras();
        vida = new Vida(this, 2, 180, 663, 772, 227, 134);
        vida.muneco.bufanda = true;
        vida.muneco.chamarra = 0xc83c44;
        vida.muneco.pantalon = 0x2c3458;
        vida.muneco.calzado = 0x8a5a40;
    }

    private static int suma3(int c) {
        return (c >> 16 & 255) + (c >> 8 & 255) + (c & 255);
    }

    private void mascaras() {
        int[] n = arte[NOCHE], a = arte[ALBA];
        // cielo: de arriba hasta el primer borde fuerte de la sierra
        int[] f = new int[W];
        for (int x = 0; x < W; x++) {
            int y = 205;
            for (; y < 330; y++) {
                double r1 = 0, g1 = 0, b1 = 0, r0 = 0, g0 = 0, b0 = 0, s1 = 0, s0 = 0;
                for (int j = 0; j < 4; j++) {
                    int c = n[(y + j) * W + x];
                    r1 += (c >> 16 & 255) / 4.0;
                    g1 += (c >> 8 & 255) / 4.0;
                    b1 += (c & 255) / 4.0;
                    s1 += suma3(a[(y + j) * W + x]) / 4.0;
                }
                for (int j = -8; j < -1; j++) {
                    int c = n[(y + j) * W + x];
                    r0 += (c >> 16 & 255) / 7.0;
                    g0 += (c >> 8 & 255) / 7.0;
                    b0 += (c & 255) / 7.0;
                    s0 += suma3(a[(y + j) * W + x]) / 7.0;
                }
                double cn = Math.abs(r1 - r0) + Math.abs(g1 - g0) + Math.abs(b1 - b0);
                if (cn > 34 && (s0 - s1 > 45 || x > 262 && x < 345)) {
                    // el promedio avisa unos renglones antes: baja hasta el primer pixel que ya es piedra
                    for (int j = 0; j < 4; j++, y++) {
                        int c = n[y * W + x];
                        if (Math.abs((c >> 16 & 255) - r0) + Math.abs((c >> 8 & 255) - g0) + Math.abs((c & 255) - b0) > 30) break;
                    }
                    break;
                }
            }
            f[x] = y;
        }
        // columnas donde no se distinguio la silueta: linea recta entre las vecinas buenas
        boolean[] bien = new boolean[W];
        for (int x = 0; x < W; x++) {
            int cerca = 0, otros = 0;
            for (int q = Math.max(0, x - 14); q < Math.min(W, x + 15); q++) {
                if (f[q] >= 330 || q == x) continue;
                otros++;
                if (Math.abs(f[q] - f[x]) <= 5 + Math.abs(q - x) * 1.7) cerca++;
            }
            bien[x] = f[x] < 330 && cerca * 2 > otros;
        }
        int[] alturas = new int[W];
        for (int x = 0; x < W; x++) {
            int i = x, d = x;
            while (i >= 0 && !bien[i]) i--;
            while (d < W && !bien[d]) d++;
            int alto = i < 0 ? f[d] : d >= W ? f[i] : i == d ? f[x] : f[i] + (f[d] - f[i]) * (x - i) / (d - i);
            // ladera izquierda del pico: se pierde con el cielo de noche, se traza a mano
            alturas[x] = x >= 226 && x < 272 ? Math.min(alto, (int) (277 - (x - 232) * 1.18)) : alto;
        }
        for (int x = 0; x < W; x++) {
            int[] v = new int[5];
            for (int i = 0; i < 5; i++) v[i] = alturas[Math.max(0, Math.min(W - 1, x + i - 2))];
            java.util.Arrays.sort(v);
            for (int y = 0; y < v[2]; y++) cielo[y * W + x] = true;
        }
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int i = y * W + x, c = n[i];
            if (y > 500 && y < 654) calido[i] = (int) (255 * Math.max(0, Math.min(1, ((c >> 16 & 255) - (c & 255) - 30) / 60.0)));
            nocheApagada[i] = Lienzo.mix(c, Lienzo.mul(arte[DIA][i], 0x3c4880), calido[i] / 255.0);
            boolean poste = x >= 72 && x < 91 || x >= 213 && x < 228 || x >= 348 && x < 367;
            enfrente[i] = y >= 654 && (y < 681 || y >= 709 && y < 723 || y >= 737 || poste)
                    || y > 540 && (x > W - (y - 540) * .42 || x < (y - 560) * .3);
        }
    }

    @Override
    double lejania(int y) {
        return y < 300 ? 3 : y >= BARANDAL ? 14 : 3 + 8.0 * (y - 300) / (BARANDAL - 300);
    }

    @Override
    double cercania() {
        return 14;
    }

    @Override
    double noche() {
        return noche;
    }

    @Override
    void toca(double x, double y, double segundo) {
        if (vida.reacciona(x, y, segundo) || vida.avienta(x, y, segundo)) {
            toques[0] = new double[]{-99, -99, segundo};       // solo para que el gato voltee
            return;
        }
        super.toca(x, y, segundo);
    }

    // ---------------------------------------------------------------- luz del momento

    /** x0, x1, y0, y1, hora en que se prende, hora en que se apaga, pila minima. */
    private static final double[][] CASAS = {
            {0, 75, 515, 566, 18.5, 24.6, .40}, {75, 200, 540, 583, 18.1, 23.6, .32}, {0, 200, 566, 660, 17.8, 30, .08},
            {200, 372, 510, 580, 18.0, 25.3, .24}, {200, 439, 580, 660, 18.3, 30, .16}, {372, 439, 510, 580, 18.3, 30, .16}};

    private void prepara(double hora) {
        horaBase = hora;
        pilaBase = pila;
        int i = 0;
        while (i < HORAS.length - 2 && hora >= HORAS[i + 1]) i++;
        double f = suave(HORAS[i], HORAS[i + 1], hora);
        java.util.Arrays.fill(peso, 0);
        peso[CUAL[i]] += 1 - f;
        peso[CUAL[i + 1]] += f;
        int p = CUAL[i], q = CUAL[i + 1];
        amb = Lienzo.mix(AMB[p], AMB[q], f);
        ambTibio = Lienzo.mix(amb, 0xffd8b0, .16);
        filo = Lienzo.mix(FILO[p], FILO[q], f);
        ambLuz = ((amb >> 16 & 255) + (amb >> 8 & 255) + (amb & 255)) / 765.0;
        noche = peso[NOCHE];
        int[] a = p == NOCHE ? nocheApagada : arte[p], b = q == NOCHE ? nocheApagada : arte[q];
        for (int k = 0; k < base.length; k++) base[k] = 0xff000000 | (p == q ? a[k] : Lienzo.mix(a[k], b[k], f));
        for (int c = 0; c < CASAS.length; c++) {
            double[] v = CASAS[c];
            double h = hora < 12 ? hora + 24 : hora;
            double on = suave(v[4], v[4] + .12, h) * (1 - suave(v[5], v[5] + .1, h)) * (1 - suave(30.3, 31.3, h));
            if (pila < v[6]) on = 0;
            if (on <= 0) continue;
            for (int y = (int) v[2]; y < v[3]; y++) for (int x = (int) v[0]; x < v[1]; x++) {
                int k = y * W + x;
                if (calido[k] == 0) continue;
                int l = arte[NOCHE][k], o = base[k];
                int m = Math.max(l >> 16 & 255, o >> 16 & 255) << 16 | Math.max(l >> 8 & 255, o >> 8 & 255) << 8 | Math.max(l & 255, o & 255);
                base[k] = 0xff000000 | Lienzo.mix(o, m, on * calido[k] / 255.0);
            }
        }
        // la nieve recoge un poco del verde de la aurora
        double verde = aurora(hora) * .3;
        if (verde > 0) for (int y = 330; y < 654; y++) for (int x = 0; x < W; x++) {
            int k = y * W + x, c = base[k];
            double g = Math.max(0, Math.min(1, (suma3(c) - 190) / 200.0)) * Math.max(0, 1 - calido[k] / 85.0) * Math.min(1, (y - 330) / 130.0) * verde;
            if (g > 0) base[k] = 0xff000000 | (c >> 16 & 255) + (int) (10 * g) << 16 | Math.min(255, (c >> 8 & 255) + (int) (92 * g)) << 8 | Math.min(255, (c & 255) + (int) (72 * g));
        }
    }

    private double aurora(double hora) {
        double h = hora < 12 ? hora + 24 : hora;
        return suave(20.3, 21.2, h) * (1 - suave(28.6, 29.4, h));
    }

    private int luz(int c, double minimo) {
        return ambLuz >= minimo ? Lienzo.mul(c, amb) : Lienzo.mul(c, Lienzo.mix(amb, 0xffffff, minimo - ambLuz));
    }

    @Override
    public int aplica(int c, boolean izq, boolean der, boolean arriba) {
        c = Lienzo.mul(c, ambTibio);
        return der ? Lienzo.mix(c, filo, .5) : arriba ? Lienzo.mix(c, filo, .36) : izq ? Lienzo.escala(c, .78) : c;
    }

    // ---------------------------------------------------------------- cuadro

    @Override
    void fondo(double hora) {
        if (Math.abs(hora - horaBase) > .004 || Math.abs(pila - pilaBase) > .009) prepara(hora);
        System.arraycopy(base, 0, out.px, 0, base.length);
        // una tormenta de hora y media cada tantas horas; en los videos no
        double tramo = corrido / 600;
        int n = (int) tramo;
        tormenta = ciclo < 120 || Lienzo.azar(n, 3, 90) > .16 || n == 0 ? 0 : suave(.1, .2, tramo - n) * (1 - suave(.4, .5, tramo - n));
        estrellas();
        pintaAurora(hora);
        luna(hora);
        aguila();
        teleferico();
        nieve(0);
        pisanieve(hora);
        ninos(hora);
        gente(hora);
        bolas();
        humo();
        nieve(1);
        if (tormenta > 0) neblina();
    }

    @Override
    void frente(double hora) {
        if (!vida.tazaOcupada()) taza();
        vida.pinta(out);
        if (vida.sentado() && peso[DIA] < .9) for (int k = 0; k < 9; k++) {      // vaho
            double p = paso(.3, k * .018);
            if (p < .45) out.mezcla((int) (200 + p * 22 + Lienzo.azar(k, 1, 91) * 5), (int) (600 - p * 12 - Lienzo.azar(k, 2, 91) * 4), 0xffffff, .34 * (1 - p / .45));
        }
        nieve(2);
    }

    // ---------------------------------------------------------------- cielo

    private void estrellas() {
        if (noche < .05) return;
        for (int i = 0; i < 80; i++) {
            int x = (int) (Lienzo.azar(i, 1, 92) * W), y = 8 + (int) (Math.pow(Lienzo.azar(i, 2, 92), 1.3) * 250);
            if (!cielo[y * W + x]) continue;
            double b = (.5 + .5 * onda(.2 + Lienzo.azar(i, 3, 92) * .7, Lienzo.azar(i, 4, 92))) * noche;
            int c = Lienzo.azar(i, 5, 92) > .7 ? 0xffe8c8 : 0xdce8ff;
            out.mezcla(x, y, c, b);
            if (Lienzo.azar(i, 6, 92) > .86) {
                out.mezcla(x - 1, y, c, b * .4);
                out.mezcla(x + 1, y, c, b * .4);
                out.mezcla(x, y - 1, c, b * .4);
                out.mezcla(x, y + 1, c, b * .4);
            }
        }
        double p = paso(1 / 14.0, .55) / .07;
        if (p < 1) {
            int n = cuenta(1 / 14.0, .55);
            double x0 = 210 + Lienzo.azar(n, 7, 92) * 150, y0 = 40 + Lienzo.azar(n, 8, 92) * 70;
            for (int i = 0; i < 34; i++) {
                double s = p * 110 - i;
                if (s > 0) out.mezcla((int) (x0 - s), (int) (y0 + s * .42), 0xffffff, (1 - i / 34.0) * Math.sin(p * Math.PI) * noche);
            }
        }
    }

    private final double[] borde = new double[W], cortina = new double[W];
    private static final double[] CAIDA = new double[512];

    static {
        for (int i = 0; i < 512; i++) CAIDA[i] = Math.exp(-i / 512.0 * 2.6) * (1 - i / 512.0);
    }

    /** Tres cortinas de luz; cada una es un borde que ondea y una caida hacia arriba. */
    private void pintaAurora(double hora) {
        double f = aurora(hora) * .62;
        if (f <= 0) return;
        double[][] v = {{232, 24, 150, 1}, {176, 20, 120, .7}, {262, 14, 90, .55}};
        double g1 = 2 * Math.PI * paso(.05, 0), g2 = 2 * Math.PI * paso(.1, 0), g3 = 2 * Math.PI * paso(.15, 0);
        for (int k = 0; k < 3; k++) {
            double s = k * 2.1, largo = v[k][2];
            for (int x = 0; x < W; x++) {
                borde[x] = v[k][0] + v[k][1] * Math.sin(x / 47.0 + s + g1) + v[k][1] * .5 * Math.sin(x / 19.0 - s + g2) - x * .12 + 26;
                double c = .55 + .45 * Math.sin(x / 5.5 + 3 * Math.sin(x / 31.0 + s) + g3 + s);
                cortina[x] = (.35 + .65 * c * (.6 + .4 * Math.sin(x / 13.0 - g2 + s * 2))) * 9;
            }
            for (int y = 0; y < 330; y++) for (int x = 0; x < W; x++) {
                double d = (borde[x] - y) / largo;
                if (d >= 1 || d < -.08 || !cielo[y * W + x]) continue;
                double i = (d > 0 ? CAIDA[(int) (d * 512)] : 1 + d * 12.5) * cortina[x];
                int esc = (int) (i + Lienzo.bayer(x, y));
                if (esc <= 0) continue;
                double a = esc / 9.0 * v[k][3] * f;
                out.suma(x, y, Lienzo.mix(0x3cffa8, 0x8a5cff, Math.max(0, Math.min(1, d * 1.5))), a);
            }
        }
    }

    private static final double[][] CRATER = {{-4, -4, 3.3}, {3, 3, 2.6}, {-2, 6, 2}, {5, -6, 1.8}, {-8, 2, 1.7}};

    private void luna(double hora) {
        double k = ((hora < 12 ? hora + 24 : hora) - 19.3) / 10.4;
        if (k <= 0 || k >= 1) return;
        double cx = 46 + k * 250, cy = 300 - Math.sin(k * Math.PI) * 215, f = Math.min(1, Math.min(k * 8, (1 - k) * 8));
        for (int y = (int) cy - 58; y <= cy + 58; y++) for (int x = (int) cx - 58; x <= cx + 58; x++) {
            if (x < 0 || y < 0 || x >= W || !cielo[y * W + x]) continue;
            double dx = x - cx, dy = y - cy, d = Math.sqrt(dx * dx + dy * dy);
            if (d < 12.7) {
                double l = (dx * .5 - dy * .6) / 13 + .62;
                int c = l > .85 ? 0xfffbea : l > .35 ? 0xf2e8d4 : l > 0 ? 0xd0c6cc : 0xa8a0bc;
                for (int i = 0; i < CRATER.length; i++) {
                    double a = dx - CRATER[i][0], b = dy - CRATER[i][1];
                    if (a * a + b * b < CRATER[i][2] * CRATER[i][2]) c = Lienzo.escala(c, .84);
                }
                out.mezcla(x, y, c, f);
            } else if (d < 58) {
                double h = 1 - d / 58, g = Math.max(0, 1 - d / 27);
                out.suma(x, y, 0x6a7ce0, Math.floor(h * h * 6 + Lienzo.bayer(x, y)) / 6 * .32 * f);
                if (g > 0) out.suma(x, y, 0xd8dcff, Math.floor(g * g * 6 + Lienzo.bayer(x, y)) / 6 * .28 * f);
            }
        }
    }

    private void aguila() {
        double f = peso[DIA];
        if (f <= .1) return;
        double a = 2 * Math.PI * paso(.13, 0);
        int x = (int) (170 + 62 * Math.cos(a)), y = (int) (228 + 15 * Math.sin(a)), ala = paso(.4, 0) < .25 && paso(2.2, 0) < .5 ? -1 : 0;
        int[][] p = {{0, 0}, {1, 0}, {-1, 0}, {-2, -1}, {2, -1}, {-3, -1}, {3, -1}, {-4, ala}, {4, ala}};
        for (int i = 0; i < p.length; i++) out.mezcla(x + p[i][0], y + p[i][1], 0x3a3a58, f);
    }

    // ---------------------------------------------------------------- teleferico

    private double cableX(double u) {
        return -14 + 210 * u;
    }

    private double cableY(double u) {
        return 508 - 227 * u + 9 * Math.sin(u * 3 * Math.PI % Math.PI);
    }

    private void teleferico() {
        int cable = Lienzo.escala(0x2a2c4c, 1 - .25 * noche);
        for (int i = 0; i < 420; i++) {
            double u = i / 419.0;
            int x = (int) Math.round(cableX(u)), y = (int) Math.round(cableY(u));
            out.mezcla(x, y, cable, .6);
            out.mezcla((int) Math.round(x + 4 * (1 - u) + 1), y + 1, cable, .4);
        }
        for (int i = 1; i < 3; i++) {
            int x = (int) Math.round(cableX(i / 3.0)), y = (int) Math.round(cableY(i / 3.0));
            for (int k = 0; k < (i == 1 ? 15 : 9); k++) {
                out.punto(x + 1, y + k, cable);
                if (i == 1) out.punto(x + 2, y + k, Lienzo.escala(cable, 1.3));
            }
            for (int k = -2; k < 5; k++) out.punto(x + k, y, cable);
        }
        for (int y = 0; y < 6; y++) for (int x = -5; x < 6; x++) {
            if (y < 2 ? Math.abs(x) >= 6 - (1 - y) * 2 : Math.abs(x) >= 5) continue;
            int c = luz(y < 2 ? 0xf4f6ff : 0x6a4a48, 0);
            if (y == 3 && x % 3 == 0) c = Lienzo.mix(c, 0xffc860, noche);
            out.punto(198 + x, 277 + y, c);
        }
        // media vuelta por ciclo como minimo: con seis cabinas de tres colores cierra exacto
        double v = Math.max(1, Math.round(ciclo / 40 * 2)) / 2.0 * t / ciclo;
        int[] cs = {0xe8483c, 0xf0b030, 0x3c7ce0};
        for (int i = 0; i < 12; i++) {
            boolean sube = i % 2 == 0;
            double u = v + i / 2 / 6.0 + (sube ? .08 : 0);
            u -= Math.floor(u);
            if (!sube) u = 1 - u;
            double x = cableX(u) + (sube ? 0 : 4 * (1 - u) + 1), y = cableY(u), e = 1 - u * .72;
            int w = (int) Math.max(1, Math.round(5 * e)), h = (int) Math.max(2, Math.round(8 * e));
            int ix = (int) Math.round(x), y0 = (int) Math.round(y + Math.max(1, Math.round(4 * e)));
            for (int k = (int) y; k < y0; k++) out.punto(ix, k, cable);
            int c = luz(cs[i / 2 % 3], 0), vidrio = Lienzo.mix(luz(0x9cd0f0, 0), 0xffd888, noche);
            for (int b = 0; b < h; b++) for (int a = -w; a <= w; a++) {
                if ((b == 0 || b == h - 1) && Math.abs(a) == w && w > 1) continue;
                boolean ven = b >= h * .25 && b < h * .62 && Math.abs(a) < w;
                out.punto(ix + a, y0 + b, ven ? vidrio : a > w * .4 ? Lienzo.escala(c, .72) : b == 0 ? Lienzo.escala(c, 1.15) : c);
            }
            if (noche > .2) out.brillo(ix, y0 + h / 2.0, 9 * e + 3, 0xffb850, .34 * noche);
        }
    }

    // ---------------------------------------------------------------- esquiadores

    private static final double[][] RUTA = {
            {351, 450, 2}, {357, 425, 5}, {370, 385, 12}, {385, 356, 19}, {400, 337, 25}, {420, 318, 28}, {440, 299, 30}, {460, 268, 33}, {480, 230, 42},
            {500, 200, 48}, {520, 184, 40}, {540, 182, 36}, {560, 190, 34}, {580, 206, 36}, {600, 227, 40}, {620, 250, 44}, {640, 273, 48}, {660, 293, 46},
            {680, 310, 40}, {705, 326, 34}, {740, 338, 30}};
    private static final String[][] ESQUI = {
            {"..h", ".j.", ".p.", "kkk"},
            {"...h..", "..jjj.", ".ljjl.", "..pp..", "..pp..", "kkkkk."},
            {"....hhh...", "....hgg...", "...jjjj...", "..jjjjjjl.", ".ljjjj..l.", ".l.jjj..l.", ".l.ppp..l.", "....ppp...", "....p.pp..", "....b..b..", ".kkkkkkkk."},
            {".....hhhh.....", ".....hHggg....", ".....hhsss....", "....Jjjjj.....", "...JJjjjjj....", "..Jjjjjjjjj...", "..jj.jjjj.jsl.", "..sl.jjjj..l..",
                    "..l..pppp..l..", "..l..ppppp.l..", ".l...pp.ppp.l.", ".l....pp.pp.l.", "......pp.pp...", "......bb.bb...", "...kkkkkkkkkk.", "..kkkkkkkkk..."}};
    private static final String[][] TABLA = {
            {"...hhh....", "...hgg....", "..jjjj....", "sjjjjjjjs.", "..jjjj....", "..jjj.....", "..pppp....", "..pp.pp...", "..p...p...", "..b...b...", ".ttttttt.."},
            {"....hhhh......", "....hHggg.....", "....hhsss.....", "...JJjjjj.....", "..JJjjjjjjj...", "sJJjjjjjjjjjs.", "...Jjjjj......", "...jjjjj......",
                    "...ppppp......", "...pppppp.....", "..ppp..ppp....", "..pp....pp....", "..pp....pp....", "..bb....bb....", ".tttttttttttt.", "tttttttttttt.."}};
    private static final int[][] ROPA = {{0xe8483c, 0x2c3458}, {0x2c8cf0, 0x3a3a4c}, {0xffb020, 0x404870}, {0x9a4ce0, 0x2a2a44}, {0x20b88a, 0x54403c}, {0xff5a9a, 0x303860}, {0xf07028, 0x1e3a5c}};
    private static final int YO = 9999;

    private double lx, ly, lg;

    /** Lugar del esquiador al avance u: acelera con la perspectiva y va haciendo eses. */
    private void donde(double u, int s) {
        ly = Math.min(742, 351 + 3 / .045 * (Math.exp(1.93 * u) - 1));
        int i = 0;
        while (i < RUTA.length - 2 && ly > RUTA[i + 1][0]) i++;
        double f = (ly - RUTA[i][0]) / (RUTA[i + 1][0] - RUTA[i][0]);
        double cx = RUTA[i][1] + (RUTA[i + 1][1] - RUTA[i][1]) * f, an = RUTA[i][2] + (RUTA[i + 1][2] - RUTA[i][2]) * f;
        double g = 2 * Math.PI * (u * (4.2 + Lienzo.azar(s, 9, 93) * 1.4) + Lienzo.azar(s, 8, 93));
        lx = cx + Math.sin(g) * an * (.55 + .35 * Lienzo.azar(s, 7, 93));
        lg = Math.cos(g);
    }

    private void nieveEn(double x, double y, int c, double a) {
        int ix = (int) Math.round(x), iy = (int) Math.round(y);
        if (ix >= 0 && iy >= 0 && ix < W && iy < H && !enfrente[iy * W + ix]) out.mezcla(ix, iy, c, a);
    }

    private void esquiador(double u, int s, boolean antorcha) {
        // uno de cada ocho se cae a media bajada, se sacude y sigue
        boolean cae = s != YO && !antorcha && Lienzo.azar(s, 11, 93) < .13;
        double caido = -1;
        if (cae) {
            double c0 = .52, c1 = .70;
            if (u > c0 && u < c1) caido = (u - c0) / (c1 - c0);
            u = u < c0 ? u : u < c1 ? c0 : c0 + (u - c1) / (1 - c1) * (1 - c0);
        }
        donde(Math.min(1, u + .006), s);
        double x1 = lx;
        donde(u, s);
        boolean yo = s == YO;
        double x = lx, y = ly, giro = lg, h = (3 + (y - 351) * .045) * (yo ? 1.4 : 1);
        boolean der = x1 > x;
        // huella que se va borrando
        int ux = -1, uy = -1;
        for (int j = 1; j < 200; j++) {
            double k = j * .001 / .0045;
            if (u - j * .001 < 0) break;
            donde(u - j * .001, s);
            int hx = (int) Math.round(lx), hy = (int) Math.round(ly);
            if (hx == ux && hy == uy) continue;
            ux = hx;
            uy = hy;
            int q = Lienzo.escala(out.lee(hx, hy), .84);
            nieveEn(hx, hy, q, .7 * (1 - k / 46));
            if (hy > 560) nieveEn(hx + 3, hy, q, .5 * (1 - k / 46));
        }
        int tam = h < 5.2 && !yo ? 0 : h < 8.6 ? 1 : h < 13 ? 2 : 3;
        boolean tabla = tam >= 2 && !yo && Lienzo.azar(s, 5, 93) > .66;
        String[] d = tabla ? TABLA[tam - 2] : ESQUI[tam];
        Aspecto as = vida.muneco.aspecto;
        int[] piel = Aspecto.PIELES[as.piel];
        int ja = yo ? as.base(vida.muneco.chamarra) : ROPA[s % ROPA.length][0], pa = yo ? vida.muneco.pantalon : ROPA[s % ROPA.length][1];
        int an = d[0].length(), ix = (int) Math.round(x - an / 2.0), iy = (int) Math.round(y) - d.length + 1;
        if (caido >= 0) {
            // tirado en la nieve, pataleando
            int r = (int) Math.max(2, h * .5);
            for (int a = -r; a <= r; a++) for (int b = 0; b < Math.max(1, r / 2); b++) nieveEn(x + a, y - b, luz(a > r / 2 ? 0x28283c : a < 0 ? pa : ja, .5), 1);
            double pata = Math.sin(caido * 40) * r * .4;
            for (int k = 0; k < r; k++) nieveEn(x - r - k * .5, y - k * .8 - pata * .4, luz(0x303048, .5), 1);
            if (caido < .45) Vida.salpica(out, x, y - h * .4, caido * 1.6);
            return;
        }
        if (tam > 0) for (int k = 0; k < an; k++) nieveEn(ix + k + 2, y + 1, Lienzo.escala(out.lee((int) x, (int) y + 1), .68), .6);
        for (int b = 0; b < d.length; b++) for (int a = 0; a < an; a++) {
            char q = d[b].charAt(a);
            if (q == '.') continue;
            int c;
            switch (q) {
                case 'h': c = yo ? piel[0] : 0x28283c; break;
                case 'H': c = yo ? piel[1] : 0x8080a0; break;
                case 'g': c = yo ? 0x38c8f0 : 0xffb030; break;
                case 's': c = yo ? piel[0] : 0xe8b090; break;
                case 'j': c = ja; break;
                case 'J': c = Lienzo.mix(ja, 0xffffff, .3); break;
                case 'p': c = pa; break;
                case 'k': c = 0x303048; break;
                case 'b': c = 0x1c1c2c; break;
                case 't': c = 0xf04870; break;
                default: c = 0x585870;
            }
            c = luz(c, yo ? .62 : .5);
            if (antorcha) c = Lienzo.mix(c, 0xff9040, .3);
            nieveEn(ix + (der ? a : an - 1 - a), iy + b, c, 1);
        }
        if (yo) for (int k = 0; k < h * .9; k++) {        // la bufanda al viento
            double w = Math.sin(k * .7 - t * 14) * (1 + k * .12);
            for (int j = 0; j < (h > 9 ? 2 : 1); j++) nieveEn(x + (der ? -1 : 1) * (1 + k), y - h * .72 + w * .6 + j, luz(k % 4 == 3 ? 0x80d8f0 : 0x38a0c8, .6), 1);
        }
        // nieve que levanta al dar la vuelta
        if (tam > 0) for (int k = 0; k < 4 + h * Math.abs(giro) * (yo ? 2 : 1); k++) {
            int c = (int) (t * 15);
            double r1 = Lienzo.azar(s + k * 31, c, 94), r2 = Lienzo.azar(s + k * 31, c, 95);
            nieveEn(x + (der ? -1 : 1) * (an * .3 + r1 * h * .9), y - r2 * h * .42, Lienzo.mix(amb, 0xffffff, .5), .8 - .5 * r1);
        }
        if (antorcha) {
            double tx = x + (der ? .45 : -.45) * h, ty = y - h * .9, fl = .85 + .15 * Math.sin(t * 23 + s * 2);
            tinte(tx, y, h * 2.1 + 5, 0xff9a48, .85 * fl);
            tinte(tx, ty, h * .7 + 2.5, 0xffc860, 1.1 * fl);
            for (int k = 0; k < Math.max(1, h * .28); k++) {
                nieveEn(tx, ty - k, k == 0 ? 0xfff0b0 : 0xffa030, 1);
                if (h > 9) nieveEn(tx + 1, ty - k * .6, 0xffc050, 1);
            }
        }
    }

    /** Luz calida: lleva el color hacia c en vez de sumarse, asi no se va a blanco. */
    private void tinte(double cx, double cy, double r, int c, double f) {
        for (int y = (int) (cy - r); y <= cy + r; y++) for (int x = (int) (cx - r); x <= cx + r; x++) {
            if (x < 0 || y < 0 || x >= W || y >= H || enfrente[y * W + x]) continue;
            double dx = x - cx, dy = (y - cy) * 1.25, d = 1 - Math.sqrt(dx * dx + dy * dy) / r;
            if (d <= 0) continue;
            d = Math.floor(Math.pow(d, 1.5) * 7 + Lienzo.bayer(x, y)) / 7 * f;
            if (d <= 0) continue;
            int o = out.px[y * W + x];
            int m = Math.max(c >> 16 & 255, (o >> 16 & 255) * 4 / 5) << 16 | Math.max(c >> 8 & 255, (o >> 8 & 255) * 4 / 5) << 8 | Math.max(c & 255, (o & 255) * 4 / 5);
            out.mezcla(x, y, m, d);
        }
    }

    private final double[][] vivos = new double[40][3];

    private void gente(double hora) {
        int n = 0;
        // los turnos de la pista: 16 lugares que se repiten con gente distinta
        double periodo = ciclo / vueltas(1 / 15.0), dura = Math.min(10.5, periodo * .72);
        for (int i = 0; i < 16; i++) {
            double fase = Lienzo.azar(i, 40, 96), p = paso(1 / 15.0, fase) * periodo, u = p / (dura * (.9 + .2 * Lienzo.azar(i, 41, 96)));
            if (u >= 1) continue;
            double h = hora - p * prisa;
            if (Lienzo.azar(i, 42, 96) > suave(7.8, 10, h) * (1 - suave(17.6, 19.4, h)) * (1 - .8 * tormenta)) continue;
            vivos[n][0] = u;
            vivos[n][1] = i + 16 * cuenta(1 / 15.0, fase);
            vivos[n++][2] = 0;
        }
        // bajada de antorchas: todos sobre la misma linea
        double per = ciclo / vueltas(1 / 34.0), sale = Math.min(.42, per * .02), baja = Math.min(13, per * .72);
        for (int i = 0; i < 13; i++) {
            double p = paso(1 / 34.0, .1) * per - i * sale, u = p / baja, h = hora - p * prisa;
            h = h < 12 ? h + 24 : h;
            if (u <= 0 || u >= 1 || h < 20.1 || h > 26.5) continue;
            vivos[n][0] = u;
            vivos[n][1] = 50;
            vivos[n++][2] = 1;
        }
        double yo = vida.bajada();
        if (yo >= 0) {
            vivos[n][0] = yo;
            vivos[n][1] = YO;
            vivos[n++][2] = 0;
        }
        // del mas lejano al mas cercano
        for (int k = 1; k < n; k++) for (int j = k; j > 0 && vivos[j][0] < vivos[j - 1][0]; j--) {
            double[] q = vivos[j];
            vivos[j] = vivos[j - 1];
            vivos[j - 1] = q;
        }
        for (int k = 0; k < n; k++) esquiador(vivos[k][0], (int) vivos[k][1], vivos[k][2] > 0);
    }

    /** La maquina que empareja la pista antes de abrir. */
    private void pisanieve(double hora) {
        if (hora < 4.6 || hora > 8.2) return;
        double per = ciclo / vueltas(1 / 30.0), u = paso(1 / 30.0, .3) * per / Math.min(20, per);
        if (u >= 1) return;
        double y = 560 - u * 196, x = 0, f = Math.min(1, Math.min(u * 8, (1 - u) * 8)) * suave(4.6, 5, hora) * (1 - suave(7.8, 8.2, hora));
        for (int i = 0; i < RUTA.length - 1; i++) {
            if (y >= RUTA[i][0] && y <= RUTA[i + 1][0]) x = 10 + RUTA[i][1] + (RUTA[i + 1][1] - RUTA[i][1]) * (y - RUTA[i][0]) / (RUTA[i + 1][0] - RUTA[i][0]);
        }
        double e = (3 + (y - 351) * .045) / 12;
        int w = (int) Math.max(3, Math.round(17 * e)), h = (int) Math.max(2, Math.round(10 * e));
        for (int b = 0; b < h; b++) for (int a = 0; a < w; a++) {
            double k = a / (double) w, j = b / (double) h;
            if (j < .5 && (k <= .3 || k >= .8)) continue;
            int c = j > .72 ? 0x28283c : j < .42 && k > .38 && k < .72 ? 0xa8d8f0 : 0xe04030;
            out.mezcla((int) (x - w / 2.0 + a), (int) (y - h + b), luz(c, .45), f);
        }
        for (int k = 0; k < 26 * e; k++) out.suma((int) (x + w / 2.0 + k), (int) (y - h * .35 - k * .25), 0xfff0c0, .5 * f * (1 - k / (26 * e)));
        if (paso(3, 0) < .4) out.brillo(x, y - h - 1, 9 * e + 3, 0xffa020, .9 * f);
    }

    private static final String[][] NINO = {
            {"..hh..", ".hhhh.", "..ss..", ".jjjj.", "jjjjjj", "s.jj.s", ".pppp.", ".p..p.", ".b..b."},
            {".shh..", ".hhhh.", "j.ss..", "jjjjj.", "..jjjj", "..jj.s", ".pppp.", ".p..p.", ".b..b."}};
    private static final String[] MUNECO = {"....kkkk....", "....kkkk....", "..kkkkkkkk..", "....wwww....", "...wkwwkw...", "...wwwoow...", "...rrrrrr...",
            "..wwwwwwrw..", "b.wwwkwwrwb.", ".bwwwwwwwb..", "..wwwkwwww..", ".wwwwwwwwww.", "wwwwwwwwwwww", "wwwwwwwwwwww", ".wwwwwwwwww."};

    private void ninos(double hora) {
        int x0 = 322, y0 = 634;
        for (int b = 0; b < MUNECO.length; b++) for (int a = 0; a < 12; a++) {
            char q = MUNECO[b].charAt(a);
            if (q == '.') continue;
            int c = q == 'k' ? 0x2c2c44 : q == 'w' ? 0xffffff : q == 'o' ? 0xff8030 : q == 'r' ? 0xe04050 : 0x6a4838;
            out.punto(x0 + a, y0 - 14 + b, luz(a > 8 ? Lienzo.escala(c, .86) : c, .42));
        }
        for (int a = 0; a < 13; a++) out.mezcla(x0 + 2 + a, y0 + 1, 0x102040, .26);
        double f = suave(9, 9.4, hora) * (1 - suave(18.6, 18.9, hora)) * (1 - tormenta);        // a cenar cuando oscurece
        if (f <= 0) return;
        int[] xs = {304, 352}, cj = {0x38b060, 0xf06098}, ch = {0xffd040, 0x5060e0};
        for (int i = 0; i < 2; i++) {
            double p = paso(.5, i * .5);
            int x = xs[i], y = y0 + 2 - (p > .5 && p < .62 ? 1 : 0);
            String[] d = NINO[p < .22 ? 1 : 0];
            for (int b = 0; b < 9; b++) for (int a = 0; a < 6; a++) {
                char q = d[b].charAt(a);
                if (q == '.') continue;
                int c = q == 'h' ? ch[i] : q == 's' ? 0xf0b898 : q == 'j' ? cj[i] : q == 'p' ? 0x303858 : 0x1c1c2c;
                out.mezcla(x + (i == 1 ? a : 5 - a), y - 8 + b, luz(c, .45), f);
            }
            for (int a = 0; a < 6; a++) out.mezcla(x + a, y0 + 3, 0x102040, .22 * f);
            double v = (p - .2) / .5;
            int s = i == 0 ? 1 : -1;
            if (v > 0 && v < 1) {
                int bx = (int) (x + 3 + s * v * 46), by = (int) (y0 - 7 - 62 * v * (1 - v));
                for (int k = 0; k < 4; k++) out.mezcla(bx + k % 2, by + k / 2, k < 2 ? 0xffffff : 0xc8d8f0, f);
            } else if (v >= 1 && v < 1.25) {
                for (int k = 0; k < 7; k++) {
                    out.mezcla((int) (x + 3 + s * 46 + (Lienzo.azar(k, i, 97) - .5) * 24 * (v - .9)), (int) (y0 - 7 - Lienzo.azar(k, i, 98) * 20 * (v - .9)), 0xffffff, f);
                }
            }
        }
    }

    /** Bolas de nieve que salen de tu lado de la pantalla cuando el personaje anda ocupado. */
    private void bolas() {
        for (int i = 0; i < toques.length; i++) {
            if (toques[i] == null || toques[i][0] < 0) continue;
            double s = corrido - toques[i][2], p = s / .55, x = toques[i][0], y = toques[i][1];
            if (s < 0 || s > 1.7) continue;
            if (p < 1) Vida.disco(out, W / 2.0 + (x - W / 2.0) * p, H + 10 + (y - H - 10) * p - 60 * Math.sin(Math.PI * p), 9 - 6 * p, 0xffffff, 0xc8d8f4);
            else Vida.salpica(out, x, y, s - .55);
        }
    }

    // ---------------------------------------------------------------- pueblo y clima

    private static final double[][] CHIMENEAS = {{36, 524, .7}, {103, 538, .85}, {61, 568, 1.15}, {336, 516, .8}, {404, 538, 1}};

    private void humo() {
        int gris = Lienzo.mix(Lienzo.mul(0xf2f2fa, amb), 0xf2f2fa, .25), bajo = Lienzo.escala(gris, .9);
        for (int i = 0; i < CHIMENEAS.length; i++) {
            double[] v = CHIMENEAS[i];
            for (int k = 0; k < 15; k++) {
                double p = paso(.2, k / 15.0 + i * .13), r = (1.1 + p * 4.6) * v[2];
                int cx = (int) (v[0] + p * (20 + 50 * tormenta) * v[2] + Math.sin(p * 6 + k + i) * 2.4 * v[2]), cy = (int) (v[1] - p * 42 * v[2]);
                for (int dy = (int) -r; dy <= r; dy++) for (int dx = (int) -r; dx <= r; dx++) {
                    if (dx * dx + dy * dy <= r * r && Lienzo.bayer(cx + dx, cy + dy) < 1.05 - p) out.mezcla(cx + dx, cy + dy, dy < 0 ? gris : bajo, .34 * (1 - p));
                }
            }
        }
    }

    private void nieve(int capa) {
        double f = .22 + .78 * noche + 3 * tormenta;
        int n = (int) (new int[]{170, 70, 26}[capa] * f), c = Lienzo.mix(amb, 0xffffff, .55), tam = capa == 2 ? 2 : 1;
        double vel = new double[]{.1, .2, .35}[capa], a = new double[]{.5, .75, .85}[capa], viento = 30 + 260 * tormenta;
        for (int i = 0; i < n; i++) {
            double p = paso(vel, Lienzo.azar(i, capa, 99));
            double x = Lienzo.azar(i, capa, 100) * W + 11 * onda(.15 + capa * .05, Lienzo.azar(i, capa, 101)) + p * viento;
            x = x % W;
            if (x < 0) x += W;
            int y = (int) (p * (H + 10)) - 5;
            for (int k = 0; k < tam * tam; k++) out.mezcla((int) x + k % tam, y + k / tam, c, a);
        }
    }

    private void neblina() {
        int c = Lienzo.mix(Lienzo.mul(0xe8eef8, amb), 0xe8eef8, .15);
        for (int y = 0; y < BARANDAL; y++) {
            double a = tormenta * (.34 + .10 * Math.sin(y / 60.0 + corrido * .3));
            for (int x = 0; x < W; x++) out.mezcla(x, y, c, a);
        }
    }

    private void taza() {
        for (int y = 0; y < 13; y++) for (int x = 0; x < 13; x++) {
            int c = y < 2 && x > 1 && x < 11 ? 0x6a3a30 : y > 5 && y < 9 ? 0xe04848 : 0xfff4e8;
            out.punto(128 + x, 650 + y, Lienzo.mul(x > 9 ? Lienzo.escala(c, .78) : c, ambTibio));
        }
        int[][] asa = {{-1, 3}, {-2, 4}, {-3, 5}, {-3, 6}, {-3, 7}, {-2, 8}, {-1, 9}, {-1, 4}, {-2, 7}};
        for (int i = 0; i < asa.length; i++) out.punto(128 + asa[i][0], 650 + asa[i][1], Lienzo.mul(0xe0d4d0, ambTibio));
        for (int k = 0; k < 28; k++) {
            double p = paso(.35, k / 28.0);
            out.mezcla((int) Math.round(134 + Math.sin(p * 7 + k * .1) * (1.4 + p * 4)), (int) (648 - p * 30), 0xffffff, .5 * (1 - p));
        }
    }
}
