package com.pixelsociety.fondovivo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * La cafeteria en 2.5D, en 480x1040 pixeles: abre de 6:30 a medianoche y la gente llega, pide, se sienta y se va.
 *
 * El local esta pintado de dia y de noche con el mismo encuadre y aqui se mezclan segun la hora. La gente, las mesas y los
 * animales son volumenes: cada pixel sabe a que profundidad esta, asi que la barra tapa a la barista y la mesa las piernas.
 *
 * Para no gastar pila, el cielo y el local con sus muebles se guardan ya iluminados y solo se rehacen cuando cambia la luz;
 * en cada cuadro se vuelven a armar nada mas los cuadritos de la pantalla donde anda alguien.
 */
final class Cafeteria extends Escenario {
    static final int W = 480, H = 1040;
    private static final int OX = 240, OY = 600, CORRE = 187, CIELO = 480;
    private static final double D = Math.sqrt(.5), E = Clientela.E, PI = Math.PI;

    /** Clientela.Donde se dibuja ahora y cuantos renglones tiene. */
    private int[] px = vista.px;
    private int alto = H;
    private double h, w, luz, nub, lluvia, mojado, musica;

    private final int[] dia = new int[W * H], noche = new int[W * H], apagado = new int[W * H], gris = new int[W * H];
    /** El cielo, el local vacio y el local con muebles, con la luz de ahora. */
    private final int[] arriba = new int[W * CIELO], base = new int[W * H], armado = new int[W * H];
    private final byte[] zona = new byte[W * H];
    private final float[] fondoZ = new float[W * H], farol = new float[W * H];
    private final boolean[] vidrio = new boolean[W * H];
    private final Volumen muebles = new Volumen(W, H, .5);
    private Volumen v = new Volumen(W, H, .5);
    private final int[] ambiente = new int[256];
    private final boolean[] muebleAfuera = new boolean[256];
    private int grupo, gruposMuebles, velas, ambDentro, ambFuera;

    final Clientela gente;
    /** De quien es cada figura del cuadro. */
    private final Clientela.Actor[] quien = new Clientela.Actor[256];
    private final int fecha;
    private boolean nueva = true;
    private double gatoX, gatoY, ronda = -99;

    /** @param arte el local de dia, el de noche y el mapa de zonas (1 cielo, 2 a 4 jardineras, 5 barra), de 480x853 en ARGB */
    Cafeteria(int[][] arte, long ahora) {
        super(W, H);
        gente = new Clientela(ahora);
        fecha = (int) (ahora / 86400000);
        int[] d = arte[0], n = arte[1], m = arte[2];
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
            for (int[] q : faroles) f = Math.max(f, 1 - suave(.12, 1, Math.sqrt((x - q[0]) * (x - q[0]) + (y - q[1] - 14) * (y - q[1] - 14) * 1.5625) / 78));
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
        amuebla();
        v.empieza(muebles);
        llenaCharcos();
    }

    /** Si el punto cae en una ventana: centro y medio ancho, donde empieza el arco y donde acaba, medidos en el centro. */
    private static boolean arco(int x, int y, double cx, double a, double alto, double bajo) {
        double u = (x + .5 - cx) / a, q = y + .5 + .5 * (x + .5 - cx);
        return Math.abs(u) < 1 && q < bajo && q > alto - 1.25 * a * Math.sqrt(1 - u * u);
    }

    private static int brilla(int c) { return ((c >> 16 & 255) * 30 + (c >> 8 & 255) * 59 + (c & 255) * 11) / 100; }

    private static double pantallaX(double x, double y) { return OX + (x - y) * D; }
    private static double pantallaY(double x, double y, double z) { return OY + (x + y) * D * .5 - z * .8660254; }
    private static double entre(double a, double b, double f) { return a + (b - a) * f; }

    // ---------------------------------------------------------------- lo que se le pide

    private double saludaEn = 1e18;

    @Override
    void viste(Aspecto a) {
        gente.viste(a);
    }

    @Override
    void saluda(double segundo) {
        saludaEn = segundo + .7;
    }

    @Override
    void teVe(double segundo, double hora) {
        saludaEn = segundo + .5;
    }

    @Override
    boolean tocaGato(double x, double y) {
        return Math.hypot(x - gatoX, y - gatoY) < 22;
    }

    /** Con poca pila se mueve a la mitad. */
    @Override
    int cuadros() {
        return pila < .15 && !cargando ? 12 : 24;
    }

    /** La gente saluda, los panes tientan al gato, el cielo se nubla o se abre y, ya cerrado, se prende la luz un rato. */
    @Override
    void toca(double x, double y, double segundo) {
        if (Math.hypot(x - pantallaX(PLATO[0], PLATO[1]), y - pantallaY(PLATO[0], PLATO[1], ALTO + 4)) < 15 && gente.roba(segundo)) return;
        double d = 64;
        Clientela.Actor a = null;
        for (int j = (int) y - 8; j <= y + 8; j++) for (int i = (int) x - 8; i <= x + 8; i++) {
            if (i < 0 || j < 0 || i >= W || j >= H) continue;
            Clientela.Actor b = quien[v.id[j * W + i] >> 4 & 255];
            double e = (i - x) * (i - x) + (j - y) * (j - y);
            if (b == null || e >= d) continue;
            d = e;
            a = b;
        }
        if (a != null) a.saluda = segundo;
        else if (x >= 0 && y >= 0 && x < W && y < H && zona[(int) y * W + (int) x] == 1) cambiaClima(segundo);
        else if (!gente.prendido()) lampara = segundo + 20;
    }

    // ---------------------------------------------------------------- clima y luces

    private boolean llueve;
    private double lluviaHasta = -99, secoHasta = -99, escampo = -999, lampara = -99;
    private double nubes, agua, charco, focos;

    private void cambiaClima(double segundo) {
        if (llueve) {
            lluviaHasta = -99;
            secoHasta = segundo + 1200;
        } else lluviaHasta = segundo + 100;
    }

    private static double lleva(double x, double meta, double paso) { return x < meta ? Math.min(meta, x + paso) : Math.max(meta, x - paso); }

    /** Cada media hora se decide, segun la fecha, si cae un aguacero de doce minutos. */
    private void clima(double dt) {
        boolean antes = llueve, aguacero = Lienzo.azar(fecha, (int) (h * 2), 7) < .16 && h * 2 % 1 < .4;
        llueve = corrido < lluviaHasta || aguacero && corrido > secoHasta;
        boolean salta = nueva || dt > 90;
        if (antes && !llueve && !salta) escampo = corrido;
        if (salta) nubes = agua = charco = llueve ? 1 : 0;
        nubes = lleva(nubes, llueve || agua > .1 ? 1 : 0, dt / 3.6);
        agua = lleva(agua, llueve && nubes > .8 ? 1 : 0, dt / 2);
        charco = agua > .3 ? lleva(charco, 1, dt / 4) : agua > 0 ? charco : lleva(charco, 0, dt / 40);
        nub = Math.rint(suave(0, 1, nubes) * 20) / 20;
        lluvia = suave(0, 1, agua);
        mojado = Math.rint(suave(0, 1, charco) * 20) / 20;
    }

    // ---------------------------------------------------------------- hora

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

    private double horaHorno = -1, nubHorno, luzHorno, mojadoHorno, horneado, horaCielo = -1, cieloEn;
    private int correCielo;

    @Override
    void dibuja(double segundo, double ciclo, double hora) {
        double dt = segundo - corrido;
        corrido = segundo;
        t = segundo % ciclo;
        this.ciclo = ciclo;
        h = hora;
        if (nueva || dt < 0) dt = 0;
        clima(dt);
        if (nueva || dt > 90) gente.empieza(segundo, h, llueve);
        else for (double s = segundo - dt + .5; s < segundo; s += .5) gente.avanza(s, h, llueve);
        gente.avanza(segundo, h, llueve);
        if (corrido >= saludaEn) {
            if (gente.duenio != null) gente.duenio.saluda = corrido;
            saludaEn = 1e18;
        }
        focos = lleva(focos, gente.prendido() || corrido < lampara ? 1 : 0, nueva ? 1 : dt / .6);
        luz = Math.rint(focos * 8) / 8;
        w = 1 - suave(5.6, 7.4, h) + suave(17.6, 20, h);
        musica = suave(gente.tocaDesde, gente.tocaDesde + .8, corrido) - suave(gente.tocaHasta - .8, gente.tocaHasta, corrido);
        int ti = Lienzo.mix(tabla(TINTE, h), 0xb8c4d6, nub * .75);
        ambDentro = Lienzo.mix(Lienzo.mix(ti, 0xffffff, .35 - .1 * nub), Lienzo.mix(0x4a5690, 0xffe0bc, luz), w);
        ambFuera = Lienzo.mix(ti, Lienzo.mix(0x7a7ab0, 0xd8b8b8, luz), w);

        boolean otraHora = Math.abs(h - horaHorno) > .016;
        boolean local = nueva || corrido - horneado > .1 && (otraHora || nub != nubHorno || luz != luzHorno || mojado != mojadoHorno);
        int corre = (int) Math.rint(inclina * 12);
        double cada = nubes > 0 && nubes < 1 || corrido - escampo < 7 ? .12 : .32;
        if (nueva || corrido - cieloEn > cada || corre != correCielo && corrido - cieloEn > .06 || Math.abs(h - horaCielo) > .016 && corrido - cieloEn > .1) {
            correCielo = corre;
            cieloEn = corrido;
            horaCielo = h;
            px = arriba;
            alto = CIELO;
            cielo();
            px = vista.px;
            alto = H;
            if (!local) {
                pegaCielo(base);
                pegaCielo(armado);
            }
        }
        if (local) hornea(ti);
        nueva = false;

        System.arraycopy(armado, 0, px, 0, px.length);
        v.limpia(muebles);
        for (int i = 1; i <= gruposMuebles >> 4; i++) ambiente[i] = muebleAfuera[i] ? ambFuera : ambDentro;
        grupo = gruposMuebles;
        sombras = 0;
        todos(dt);
        arma();
        cieloVivo();
        fuego();
        vapor();
        gotasEnVidrio();
        reflejos();
        charcos();
        luces();
        gotas();
        for (int i = 0; i < encima.size(); i++) encima.get(i).pinta();
        encima.clear();
        for (int i = 0; i < px.length; i++) px[i] |= 0xff000000;
    }

    /** Deja listo el local con la luz de ahora, vacio y con muebles. */
    private void hornea(int ti) {
        horaHorno = h;
        nubHorno = nub;
        luzHorno = luz;
        mojadoHorno = mojado;
        horneado = corrido;
        for (int i = CORRE * W; i < base.length; i++) {
            if (zona[i] == 1) continue;
            int c = 0;
            if (w < 1) c = Lienzo.mul(nub <= 0 ? dia[i] : nub >= 1 ? gris[i] : Lienzo.mix(dia[i], gris[i], nub), ti);
            if (w > 0) {
                double l = Math.max(luz, farol[i]);
                c = Lienzo.mix(c, l <= 0 ? apagado[i] : l >= 1 ? noche[i] : Lienzo.mix(apagado[i], noche[i], l), w);
            }
            base[i] = c;
        }
        mojaBanqueta();
        px = base;
        for (int m = 0; m < Clientela.MESAS.length; m++) {
            pintaSombra(Clientela.MESAS[m][0], Clientela.MESAS[m][1], 29, .34);
            for (int s = 0; s < 2; s++) pintaSombra(Clientela.sx(m, s), Clientela.sy(m, s), 20, .34);
        }
        px = vista.px;
        pegaCielo(base);
        System.arraycopy(base, 0, armado, 0, base.length);
        for (int i = 1; i <= gruposMuebles >> 4; i++) ambiente[i] = muebleAfuera[i] ? ambFuera : ambDentro;
        compone(muebles, 0, CORRE, W, H, armado);
        px = base;
        faroles();
        px = armado;
        faroles();
        px = vista.px;
    }

    /** Rehace los cuadritos donde hay alguien o cae su sombra: local vacio, sombras y luego las figuras. */
    private void arma() {
        int L = Volumen.LADO;
        for (int k = 0; k < v.sucio.length; k++) if (v.sucio[k]) {
            int x = k % v.cols * L, n = Math.min(L, W - x);
            for (int y = k / v.cols * L, fin = Math.min(H, y + L); y < fin; y++) System.arraycopy(base, y * W + x, px, y * W + x, n);
        }
        for (int i = 0; i < sombras; i++) pintaSombra(sombra[i][0], sombra[i][1], sombra[i][2], sombra[i][3]);
        for (int k = 0; k < v.sucio.length; k++) if (v.sucio[k]) {
            int x = k % v.cols * L, y = k / v.cols * L;
            compone(v, x, y, Math.min(W, x + L), Math.min(H, y + L), px);
        }
    }

    private static final int ORILLA = 0x140a12;

    /** Pasa las figuras al cuadro con la luz que les toca y su contorno: oscuro por fuera y mas suave entre partes de la misma. */
    private void compone(Volumen q, int x0, int y0, int x1, int y1, int[] a) {
        short[] id = q.id;
        for (int y = y0; y < y1; y++) for (int x = x0, i = y * W + x0; x < x1; x++, i++) {
            int yo = id[i], der = x + 1 < W ? id[i + 1] : yo, izq = x > 0 ? id[i - 1] : yo, aba = y + 1 < H ? id[i + W] : yo, arr = y > 0 ? id[i - W] : yo;
            if (yo == 0 && (der | izq | aba | arr) == 0) continue;
            int b = 0;
            if (der != yo) b = Math.max(b, borde(q, i, i + 1));
            if (izq != yo) b = Math.max(b, borde(q, i, i - 1));
            if (aba != yo) b = Math.max(b, borde(q, i, i + W));
            if (arr != yo) b = Math.max(b, borde(q, i, i - W));
            if (yo == 0) {
                if (b == 2) a[i] = Lienzo.mix(a[i], ORILLA, .88);
                continue;
            }
            int c = b == 2 ? ORILLA : b == 1 ? Lienzo.mix(q.color[i], 0x160a14, .5) : q.color[i];
            a[i] = q.luce[i] ? c : Lienzo.mul(c, ambiente[yo >> 4 & 255]);
        }
    }

    private static int borde(Volumen q, int i, int j) {
        int yo = q.id[i], otro = q.id[j];
        if (otro == 0) return 0;
        if (yo == 0 || yo >> 4 != otro >> 4) return q.z[j] > q.z[i] ? 2 : 0;
        return q.z[j] > q.z[i] + 1.3f ? 1 : 0;
    }

    private interface Encima { void pinta(); }
    private final List<Encima> encima = new ArrayList<Encima>();

    private void punto(int x, int y, int c, double a) {
        if (x < 0 || y < 0 || x >= W || y >= alto) return;
        int i = y * W + x;
        px[i] = a >= 1 ? c : Lienzo.mix(px[i], c, a);
    }

    /** Lo mismo, pero atras de la gente y los muebles. */
    private void atras(int x, int y, int c, double a) {
        if (x >= 0 && y >= 0 && x < W && y < H && v.id[y * W + x] == 0) punto(x, y, c, a);
    }

    /** Lo mismo, pero atras del local. */
    private void lejos(int x, int y, int c, double a) {
        if (x >= 0 && y >= 0 && x < W && y < CIELO && zona[y * W + x] == 1) atras(x, y, c, a);
    }

    /** Como se apaga un resplandor segun la distancia al cuadrado. */
    private static final float[] CAE = new float[1025];
    static {
        for (int i = 0; i < CAE.length; i++) CAE[i] = (float) Math.pow(1 - Math.sqrt(i / 1024.0), 2);
    }

    private static double seno(double a) { return Volumen.seno(a); }

    private static final float[] BAYER = new float[16];
    static {
        for (int i = 0; i < 16; i++) BAYER[i] = (float) Lienzo.bayer(i & 3, i >> 2);
    }

    private void brillo(double cx, double cy, double r, int c, double f) {
        if (f <= 0) return;
        double k = 1024 / r / r;
        float q = (float) (f * 24);
        int cr = c >> 16 & 255, cg = c >> 8 & 255, cb = c & 255;
        for (int y = Math.max(0, (int) (cy - r)); y <= Math.min(alto - 1, cy + r); y++) {
            double dy = (y + .5 - cy) * (y + .5 - cy), an = r * r - dy;
            if (an <= 0) continue;
            an = Math.sqrt(an);
            int x1 = (int) Math.min(W - 1, cx + an);
            for (int x = (int) Math.max(0, cx - an), i = y * W + x; x <= x1; x++, i++) {
                int d = (int) (((x + .5 - cx) * (x + .5 - cx) + dy) * k);
                if (d >= 1024) continue;
                int a = (int) (CAE[d] * q + BAYER[(y & 3) << 2 | x & 3]);
                if (a == 0) continue;
                int p = px[i];
                px[i] = Math.min(255, (p >> 16 & 255) + cr * a / 24) << 16 | Math.min(255, (p >> 8 & 255) + cg * a / 24) << 8 | Math.min(255, (p & 255) + cb * a / 24);
            }
        }
    }

    private void disco(double cx, double cy, double r, int c, int l) { disco(cx, cy, r, c, l, 1); }

    private void disco(double cx, double cy, double r, int c, int l, double a) {
        for (int y = (int) (cy - r); y <= cy + r; y++) for (int x = (int) (cx - r); x <= cx + r; x++) {
            double dx = x + .5 - cx, dy = y + .5 - cy, d = dx * dx + dy * dy;
            if (d < r * r) punto(x, y, -dx - dy > r * .35 ? l : c, a);
        }
    }

    // ---------------------------------------------------------------- cielo

    private void pegaCielo(int[] a) {
        System.arraycopy(arriba, 0, a, 0, CORRE * W);
        for (int i = CORRE * W; i < arriba.length; i++) if (zona[i] == 1) a[i] = arriba[i];
    }

    private static final double[][] NEGRAS = {{20, 60, 2.2}, {210, 130, 2.6}, {430, 70, 2.3}, {600, 190, 2.5}, {120, 260, 2.1}, {350, 300, 2.4}, {700, 330, 2.2}},
            BLANCAS = {{60, 90, 1.5}, {300, 160, 1.1}, {520, 250, 1.6}, {690, 120, 1}, {180, 330, 1.2}};

    /** El cielo entero. Se corre tantito al inclinar el celular. */
    private void cielo() {
        int a = tabla(ARRIBA, h), b = tabla(ABAJO, h), m = tabla(MEDIO, h);
        a = Lienzo.mix(a, 0x4c5a72, nub * .92);
        m = Lienzo.mix(m, 0x76859a, nub * .92);
        b = Lienzo.mix(b, 0xa2aebb, nub * .92);
        // de noche las nubes cargadas tambien son oscuras
        if (nub > 0 && w > 0) {
            a = Lienzo.mix(a, 0x0c1024, nub * w * .8);
            m = Lienzo.mix(m, 0x1c2238, nub * w * .8);
            b = Lienzo.mix(b, 0x323a54, nub * w * .8);
        }
        int[] cuatro = new int[4];
        for (int y = 0; y < CIELO; y++) {
            double f0 = Math.pow(Math.min(1, y / 440.0), 1.2) * 18;
            for (int x = 0; x < 4; x++) {
                double f = Math.min(1, Math.floor(f0 + Lienzo.bayer(x, y)) / 18);
                cuatro[x] = f < .55 ? Lienzo.mix(a, m, f / .55) : Lienzo.mix(m, b, (f - .55) / .45);
            }
            for (int x = 0, i = y * W; x < W; x++, i++) px[i] = cuatro[x & 3];
        }
        double lejos = correCielo * .3, est = suave(.55, 1, w) * (1 - nub);
        if (est > 0) for (int i = 0; i < 190; i++) {
            int x = (int) (Lienzo.azar(i, 1, 5) * W + lejos), y = (int) (Math.pow(Lienzo.azar(i, 2, 5), 1.3) * 430);
            double q = est * (.3 + .7 * Lienzo.azar(i, 3, 5)) * (.7 + .3 * onda(.4 + .6 * Lienzo.azar(i, 4, 5), i * .37));
            punto(x, y, 0xfff6e0, q);
            if (i % 12 == 0) for (int k = -1; k < 2; k += 2) {
                punto(x + k, y, 0xc8d4ff, q * .5);
                punto(x, y + k, 0xc8d4ff, q * .5);
            }
        }
        double s = (h - 6) / 13;
        if (s > 0 && s < 1) {
            double x = 20 + s * 440 + lejos, y = 400 - Math.sin(PI * s) * 305;
            int c = Lienzo.mix(0xff9a50, 0xfff2b8, suave(0, .35, Math.sin(PI * s)));
            brillo(x, y, 110, c, .4 * (1 - nub));
            disco(x, y, 19, c, Lienzo.mix(c, 0xffffff, .5), 1 - nub);
        }
        double u = ((h < 12 ? h + 24 : h) - 19) / 11.4;
        if (u > 0 && u < 1 && nub < 1) {
            double x = 30 + u * 420 + lejos, y = 330 - Math.sin(PI * u) * 235, q = 1 - nub;
            brillo(x, y, 90, 0x8fa4ff, .3 * q);
            disco(x, y, 18, 0xf4eed4, 0xfffbec, q);
            disco(x + 6, y + 4, 3.6, 0xd6ceb4, 0xd6ceb4, q);
            disco(x - 6, y - 5, 2.8, 0xdcd4bc, 0xdcd4bc, q);
            disco(x - 3, y + 8, 2.3, 0xd6ceb4, 0xd6ceb4, q);
        }
        arcoiris();
        int n = Lienzo.mix(tabla(NUBE, h), 0x8a97aa, nub * .9), ns = Lienzo.mix(n, a, .34);
        int n2 = Lienzo.mix(Lienzo.mix(n, 0x6a778c, .6), 0x262c44, w * .8), ns2 = Lienzo.mix(Lienzo.mix(ns, 0x4c5a72, .5), 0x181c30, w * .8);
        if (nub > 0) for (int i = 0; i < NEGRAS.length; i++) nube((NEGRAS[i][0] + paso(1 / 240.0, .4) * 800) % 800 - 240 + correCielo, NEGRAS[i][1], NEGRAS[i][2], i + 9, n2, ns2, .85 * nub);
        for (int i = 0; i < BLANCAS.length; i++) nube((BLANCAS[i][0] + paso(1 / 240.0, 0) * 800) % 800 - 190 + correCielo, BLANCAS[i][1], BLANCAS[i][2], i, n, ns, entre(.95, .5, w) * (1 - nub * w));
    }

    /** Lo del cielo que si se mueve en cada cuadro: la lluvia de atras, los pajaros y alguna estrella fugaz. */
    private void cieloVivo() {
        if (lluvia > 0) for (int i = 0; i < 300; i++) {
            double p = paso(1.5 + .5 * Lienzo.azar(i, 1, 71), Lienzo.azar(i, 2, 71)), x = Lienzo.azar(i, 3, 71) * (W + 90) - p * 90, y = p * 620 - 40;
            for (int k = 0; k < 13; k++) lejos((int) (x - k * .18), (int) y + k, 0xd4e0ee, lluvia * (.16 + .24 * Lienzo.azar(i, 4, 71)) * (1 - .4 * w));
        }
        if (h > 7.5 && h < 18.4 && nub < .5) for (int i = 0; i < 6; i++) {
            double p = paso(1 / 40.0, .2) * 1.6, x = -40 + p * 600 - i * 14 - (i % 2) * 6, y = 240 - p * 90 + Math.abs(i - 2) * 9;
            int al = paso(2.2, i * .23) < .5 ? -2 : 1, c = Lienzo.mix(0x2e3854, tabla(ARRIBA, h), .2);
            for (int k = -3; k <= 3; k++) lejos((int) x + k, (int) y + (Math.abs(k) > 1 ? al : Math.abs(k) == 1 && al < 0 ? -1 : 0), c, 1);
        }
        double e = paso(1 / 24.0, .1) * 24 / .75;
        if (e > 1 || w < .9 || nub > .3) return;
        int k = cuenta(1 / 24.0, .1);
        double x = 200 + 230 * Lienzo.azar(k, 1, 13) - e * 190, y = 60 + 110 * Lienzo.azar(k, 2, 13) + e * 80;
        for (int i = 0; i < 46; i++) lejos((int) (x + i), (int) (y - i * .42), 0xfff8e0, (1 - i / 46.0) * Math.sin(PI * e));
        for (int i = 0; i < 4; i++) lejos((int) x + i % 2, (int) y + i / 2, 0xffffff, 1);
    }

    private void nube(double cx, double cy, double g, int s, int c, int som, double a) {
        if (a <= 0) return;
        int x0 = (int) cx;
        double[] r = new double[6];
        for (int i = 0; i < 6; i++) r[i] = (8 + 12 * Lienzo.azar(s, i, 44) * (i > 0 && i < 5 ? 1 : .4)) * g;
        for (int x = Math.max(0, x0 - 6); x < Math.min(W, x0 + 106 * g); x++) {
            double alza = 0;
            for (int i = 0; i < 6; i++) {
                double d = (x + .5 - x0 - (10 + i * 15) * g) / (r[i] * 1.25);
                if (d * d < 1) alza = Math.max(alza, Math.sqrt(1 - d * d) * r[i]);
            }
            if (alza >= 1) for (int y = (int) cy; y >= 0 && cy - y <= alza; y--) punto(x, y, cy - y < 3.5 * g && Lienzo.bayer(x, y) < .8 ? som : c, a);
        }
    }

    private static final int[] ARCO = {0x9a78f0, 0x58b4f8, 0x6cd878, 0xffe058, 0xff9c48, 0xff5a5a};

    /** Sale al escampar, si todavia hay sol. */
    private void arcoiris() {
        double f = (suave(escampo + 1, escampo + 5, corrido) - suave(escampo + 32, escampo + 42, corrido)) * (1 - w);
        if (f <= 0) return;
        for (int y = 120; y < CIELO; y++) for (int x = 0; x < W; x++) {
            double dx = x - 216 - correCielo * .5, dy = (y - 500) * 1.02, d = dx * dx + dy * dy;
            if (d < 262 * 262 || d >= 310 * 310) continue;
            d = Math.sqrt(d) - 262;
            punto(x, y, ARCO[Math.min(5, (int) d / 8)], f * .42 * Math.min(1, Math.min(d, 48 - d) / 7) * suave(CIELO, 300, y));
        }
    }


    // ---------------------------------------------------------------- lluvia

    /** Clientela.Donde topan las jardineras con la banqueta. De ahi para abajo es la calle. */
    private static double orilla(double x) { return 934 - .5 * Math.abs(x - 240); }

    private void gotasEnVidrio() {
        if (mojado <= 0) return;
        for (int i = 0; i < 90; i++) {
            double p = paso(.16 + .3 * Lienzo.azar(i, 1, 81), Lienzo.azar(i, 2, 81));
            int x = 60 + (int) (Lienzo.azar(i, 3, 81) * 136), y = (int) (425 + p * 235 + 2 * Math.sin(p * 40)), n = 3 + i % 5;
            for (int k = 0; k < n; k++) {
                int q = (y + k) * W + x;
                if (vidrio[q] && v.id[q] == 0) px[q] = Lienzo.mix(px[q], 0xeaf2fa, mojado * (.2 + .6 * k / n));
            }
        }
    }

    private static final int[][] LAMPARAS = {{51, 850}, {135, 894}, {214, 933}, {266, 933}, {437, 850}};

    /** La orilla de las jardineras trae pegados pedacitos de banqueta. */
    private static boolean piedra(int c) { return brilla(c) > 100 && (c >> 16 & 255) - (c & 255) < 70 && (c >> 8 & 255) > (c & 255) - 26; }

    private void mojaBanqueta() {
        if (mojado > 0) for (int x = 0; x < W; x++) for (int y = (int) orilla(x) - 24; y < H; y++) {
            int i = y * W + x;
            if (zona[i] == 0 && y > orilla(x) + 1 || piedra(dia[i])) base[i] = Lienzo.mix(base[i], Lienzo.mul(base[i], 0x8c98b0), mojado * .8);
        }
    }

    /** La luz de los faroles en el piso mojado. */
    private void reflejos() {
        double f = mojado * Math.max(w, nub), r = 2 * PI * paso(1, 0), s = 2 * PI * paso(.7, 0);
        if (f > 0) for (int[] l : LAMPARAS) for (int k = 0; k < 52; k++) {
            double a = f * (1 - k / 52.0) * (.55 + .45 * Math.sin(k * 1.1 + r));
            int dx = (int) Math.round(1.6 * Math.sin(k * .7 + s));
            for (int x = -4; x <= 4; x++) atras(l[0] + x + dx, l[1] + k, 0xffc468, a * .62 * (1 - Math.abs(x) / 5.0));
        }
    }

    /** x, y y ancho de cada charco. */
    private static final double[][] CHARCOS = {{104, 896, 25}, {312, 932, 27}, {398, 888, 17}, {78, 972, 36}, {214, 1012, 40}, {402, 968, 38}};
    /** Los pixeles de cada charco lleno, y que tan lejos del centro estan. */
    private final int[][] charcoI = new int[CHARCOS.length][];
    private final float[][] charcoD = new float[CHARCOS.length][];

    private void llenaCharcos() {
        for (int k = 0; k < CHARCOS.length; k++) {
            double[] c = CHARCOS[k];
            double r = c[2];
            int[] l = new int[W * 80];
            float[] q = new float[l.length];
            int n = 0;
            for (int y = (int) (c[1] - r * .7); y <= c[1] + r * .7; y++) for (int x = (int) (c[0] - r * 1.4); x <= c[0] + r * 1.4; x++) {
                if (x < 0 || x >= W || y >= H || zona[y * W + x] != 0 || y < orilla(x) + 2) continue;
                double a = Math.atan2((y - c[1]) * 2, x - c[0]), d = Math.hypot(x - c[0], (y - c[1]) * 2) / (r * (1 + .1 * Math.sin(a * 2 + c[0]) + .05 * Math.sin(a * 3 + c[1])));
                if (d > 1) continue;
                l[n] = y * W + x;
                q[n++] = (float) d;
            }
            charcoI[k] = Arrays.copyOf(l, n);
            charcoD[k] = Arrays.copyOf(q, n);
        }
    }

    private void charcos() {
        if (mojado <= 0) return;
        int cielo = Lienzo.mix(Lienzo.mix(tabla(ABAJO, h), tabla(MEDIO, h), .5), Lienzo.mix(0x9cabbc, 0x3a4464, w), nub * .9);
        double noct = Math.max(w, nub * .5), lleno = .35 + .65 * mojado, mueve = 2 * PI * paso(.46, 0);
        for (int k = 0; k < CHARCOS.length; k++) {
            double cy = CHARCOS[k][1], r = CHARCOS[k][2] * lleno;
            for (int j = 0; j < charcoI[k].length; j++) {
                int i = charcoI[k][j];
                double d = charcoD[k][j] / lleno;
                if (d > 1 || v.id[i] != 0) continue;
                if (d > .93) {
                    px[i] = Lienzo.mix(px[i], 0x141828, .3 * mojado);
                    continue;
                }
                // el cielo de cabeza: claro arriba, y unas rayitas de luz que se mueven
                int x = i % W, y = i / W;
                int agua = Lienzo.mix(Lienzo.mix(px[i], 0x26324c, .45), cielo, Math.max(0, .62 - .28 * (y - cy) / r));
                if (seno(y * 1.9 + x * .05 + mueve) > .86 && Math.abs(seno(x * .11 + y)) > .45) agua = Lienzo.mix(agua, 0xffffff, .22);
                for (int[] l : LAMPARAS) {
                    if (Math.abs(x - l[0]) > 9) continue;
                    double b = 1 - Math.abs(x - l[0] - 2 * seno(y * .8 + corrido * 3)) / 7;
                    if (b > 0) agua = Lienzo.mix(agua, 0xffc468, b * .6 * noct * Math.max(0, 1 - (y - l[1]) / 130.0));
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
            double n = vueltas(1.5), u = t / ciclo * n + Lienzo.azar(i, 1, 91);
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
                atras(x, (int) Math.round(base - k), q < .3 ? 0xfff3b0 : q < .58 ? 0xffc23c : q < .85 ? 0xff7a1e : 0xd8401a, 1);
            }
        }
        for (int i = 0; i < 5; i++) {
            double p = paso(.7 + .1 * i, i * .29);
            atras((int) (29 + i * 2.6 + Math.sin(p * 9 + i) * 2), (int) (656 - p * 20), 0xffc860, f * (1 - p));
        }
    }

    private void luces() {
        double f = lumbre();
        if (f > 0) brillo(50, 690, 74 + 3 * onda(2.3, 0) + 2 * onda(3.7, .3), 0xff8a30, f * (.2 + .2 * w));
        if (musica > 0) brillo(pantallaX(Clientela.BANCO[0], Clientela.BANCO[1]), pantallaY(Clientela.BANCO[0], Clientela.BANCO[1], 30), 60, 0xffc070, .3 * musica * w);
        double k = Math.max(w, nub * .6) * luz;
        if (k > 0) for (int m = 0; m < Clientela.MESAS.length; m++) if (prendida(m)) {
            double x = Clientela.MESAS[m][0], y = Clientela.MESAS[m][1];
            brillo(pantallaX(x, y), pantallaY(x, y, 44), 34 + onda(1.7, x), 0xff9c40, .22 * k);
        }
    }

    private void faroles() {
        int[][] q = {{51, 804}, {135, 849}, {214, 884}, {266, 884}, {437, 804}};
        for (int[] c : q) brillo(c[0], c[1], 30, 0xffb048, .3 * w);
    }

    /** La maquina echa vapor con cada cafe, y todo el tiempo si el celular se esta cargando. */
    private void vapor() {
        double f = cargando && luz > .5 ? .6 : 0;
        for (double[] c : gente.cafes) {
            double e = corrido - c[0];
            if (e > 0 && e < 2.2) f = Math.max(f, Math.min(1, e * 3) * Math.min(1, (2.2 - e) * 2));
        }
        if (f > 0) for (int i = 0; i < 20; i++) {
            double p = paso(.9, i / 20.0);
            humo(326 + Math.sin(p * 6 + i) * (2 + p * 7), 552 - p * 42, 1.8 + p * 4, .32 * (1 - p) * f);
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

    // ---------------------------------------------------------------- escena

    /** Las sombras de este cuadro: x, y, radio, fuerza. */
    private final double[][] sombra = new double[160][4];
    private int sombras;

    private int cuerpo(double x, double y, double z, double giro, double esc) {
        grupo += 16;
        ambiente[grupo >> 4 & 255] = x > 480 || y > 480 ? ambFuera : ambDentro;
        v.cuerpo(OX, OY, x, y, z, giro, esc, grupo);
        return grupo;
    }

    private void sombra(double X, double Y, double r, double a) {
        if (sombras == sombra.length) return;
        double[] s = sombra[sombras++];
        s[0] = X;
        s[1] = Y;
        s[2] = r;
        s[3] = a;
        int x = (int) pantallaX(X, Y), y = (int) pantallaY(X, Y, 0), q = (int) r + 1;
        if (x + q >= 0 && x - q < W && y + q >= 0 && y - q < H) v.ensucia(x - q, y - q / 2 - 1, x + q, y + q / 2 + 1);
    }

    private void pintaSombra(double X, double Y, double r, double a) {
        double cx = pantallaX(X, Y), cy = pantallaY(X, Y, 0), d = (X + Y) * D * v.cos;
        for (int y = (int) (cy - r / 2); y <= cy + r / 2; y++) for (int x = (int) (cx - r); x <= cx + r; x++) {
            if (x < 0 || y < 0 || x >= W || y >= H) continue;
            double p = (x + .5 - cx) / r, q = (y + .5 - cy) / r * 2;
            int i = y * W + x;
            q = p * p + q * q;
            if (q < 1 && fondoZ[i] < d) px[i] = Lienzo.mix(px[i], 0x1c0c1c, q < .49 ? a : a * .5);
        }
    }

    private void todos(double dt) {
        Arrays.fill(quien, null);
        for (int m = 0; m < Clientela.MESAS.length; m++) llama(m);
        for (int i = 0; i < gente.actores.size(); i++) {
            Clientela.Actor a = gente.actores.get(i);
            double e = corrido - a.t0;
            if (e < 0 || e >= a.total) continue;
            Clientela.Donde d = gente.donde(a, e);
            double g = a.mira(d, corrido, dt);
            int antes = grupo;
            if (d.y > 0 && d.p.tipo != Clientela.SENTADO && d.p.tipo != Clientela.TOCA) sombra(d.x, d.y, 15, .36);
            persona(a, d, g);
            if (a.bici) {
                bici(d, g, true);
                bici(d, g, false);
            }
            if (a.globos) globos(d, g);
            if (a.perro > 0) {
                sombra(d.x + Math.cos(g) * 46, d.y + Math.sin(g) * 46, 15, .36);
                perro(a, d, g);
            }
            if (a.nino) {
                sombra(d.x + Math.cos(g - .9) * 30, d.y + Math.sin(g - .9) * 30, 10, .36);
                nino(a, d, g);
            }
            for (int k = antes + 16; k <= grupo; k += 16) quien[k >> 4 & 255] = a;
        }
        if (!gente.prendido() && corrido > ronda + 45) ronda = corrido + (ronda < 0 ? 8 : 0);
        gato();
        detalles();
    }

    private static double atiende(List<double[]> l, double t) {
        for (double[] q : l) if (t > q[0] - .2 && t < q[1]) return q[1] - t;
        return 0;
    }

    /** Aqui se dibuja cada quien por separado, parado en (64, 140). */
    private final Volumen calco = new Volumen(128, 184, .5);

    /** La pose se vuelve a dibujar unas diez veces por segundo; en los demas cuadros solo se pega en su lugar. */
    private void figura(Clientela.Actor a, double giro, double cada, double abre, boolean toca, int g) {
        Volumen.Calca s = a.calca;
        if (s == null || Math.abs(corrido - s.cuando) >= cada) {
            if (s == null) s = a.calca = new Volumen.Calca();
            Volumen todo = v;
            v = calco;
            v.borra();
            v.cuerpo(64, 140, 0, 0, 0, giro, E, 16);
            a.p.dibuja(v, 16);
            if (abre > .05) {
                if (a.periodico) periodico(16, abre);
                else paraguas(16, a.paraguas, abre);
            }
            if (a.guitarra) guitarra(16, a.p, toca);
            v = todo;
            s.guarda(calco, 64, 140);
            s.cuando = corrido;
        }
        s.pega(v, v.sx, v.sY, v.pw, g);
    }

    /** Alza la mano y voltea a verte; el de la casa ademas te manda un corazon. Regresa hacia donde queda viendo. */
    private double saludando(Clientela.Actor a, Persona p, Clientela.Donde d, double giro, double f) {
        double dif = PI / 4 - giro;
        dif -= Math.round(dif / 2 / PI) * 2 * PI;
        int q = d.p.tipo;
        if (q == Clientela.SENTADO || q == Clientela.TOCA || q == Clientela.MONTA || q == Clientela.CAMINA || d.vel > 0) p.cabezaGiro = entre(p.cabezaGiro, Math.max(-.9, Math.min(.9, dif)), f);
        else giro += dif * f;
        p.manos[1] = mezcla(p.manos[1], new double[]{5, 15 + 3 * Math.sin(corrido * 12), 48}, f);
        p.cabezaBaja *= 1 - f;
        p.sonrie = true;
        p.habla = p.cerrados = false;
        if (a == gente.duenio) globo(d.x, d.y, Clientela.AMOR, f);
        return giro;
    }

    /** Con poca pila le gana el sueno. */
    private void bosteza(Persona p, double ocupado) {
        double y = paso(1 / 9.0, 0) * 9, f = (suave(0, .5, y) - suave(2, 2.6, y)) * (1 - ocupado);
        if (f < .05) return;
        p.manos[0] = mezcla(p.manos[0], new double[]{13, -3, 43}, f);
        p.cabezaBaja -= f;
        p.cabezaGiro *= 1 - f;
        p.cerrados = f > .3;
        p.habla = f > .5;
        p.sonrie = false;
    }

    private void persona(Clientela.Actor a, final Clientela.Donde d, double giro) {
        Persona p = a.p;
        Clientela.Paso q = d.p;
        double e = d.e, fase = a.fase;
        p.reposo();
        p.cerrados = paso(.3, fase) < .03;
        p.cadera -= .35 * (.5 + .5 * onda(.4, fase));
        switch (q.tipo) {
            case Clientela.CAMINA:
                p.camina(d.andado / E, d.vel);
                lleva(p, q.cosa);
                break;
            case Clientela.PIDE:
                p.manos[0] = new double[]{11, -5 + Math.sin(e * 6), 31 + Math.sin(e * 7)};
                p.cabezaBaja = e % .5 < .25 ? 0 : .7;
                p.habla = paso(3, 0) < .5;
                if (e > .15 && e < 1.4) globo(d.x, d.y, q.pide, suave(.15, .32, e) * (1 - suave(1.22, 1.4, e)));
                break;
            case Clientela.RECIBE:
            case Clientela.TOMA: {
                double f = Math.sin(PI * Math.min(1, e / q.dura));
                p.manos[0] = new double[]{entre(8, 15, f), -5, entre(26, 36, f)};
                if (q.tipo == Clientela.TOMA) p.manos[1] = new double[]{entre(4, 14, f), 6, entre(26, 36, f)};
                p.inclina = 2 * f;
                break;
            }
            case Clientela.SIRVE: {
                double f = Math.sin(PI * Math.min(1, e / q.dura));
                lleva(p, e < q.dura / 2 || q.pide > 0 ? q.cosa : Persona.NADA);
                p.inclina = 3.5 * f;
                p.manos[0] = new double[]{9 + 6 * f, -7, 31 - 6 * f};
                p.sonrie = true;
                break;
            }
            case Clientela.COBRA: {
                double k = atiende(gente.pedidos, corrido);
                if (k > 0) {
                    p.habla = paso(2.6, 0) < .45;
                    p.sonrie = !p.habla;
                    p.manos[0] = new double[]{11, -7, 32 + Math.sin(corrido * 9) * 1.5};
                    p.cabezaBaja = paso(1.3, 0) < .3 ? .7 : 0;
                } else if (festeja()) aplaude(p, 1);
                else {       // sin gente: baila con sus audifonos, se echa su cafe o limpia la barra
                    double ult = corrido - e, prox = corrido + 60, baila = 0, bebe = 0;
                    for (double[] o : gente.pedidos) {
                        if (o[1] <= corrido) ult = Math.max(ult, o[1]);
                        else prox = Math.min(prox, o[0] - .2);
                    }
                    // ratos de 11 s: baila seis, le toma a su cafe y vuelve a empezar
                    double u = corrido - ult, hueco = prox - ult;
                    if (hueco > 4.5) {
                        double k0 = Math.floor(u / 11) * 11, largo = Math.min(11, hueco - k0), corte = largo * .58;
                        u -= k0;
                        if (largo > 3) {
                            baila = suave(.4, 1, u) * (1 - suave(corte - .6, corte, u));
                            bebe = suave(corte, corte + .6, u) * (1 - suave(largo - .8, largo - .1, u));
                        }
                    }
                    if (pila < .2 && !cargando) baila = 0;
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
                    if (pila < .2 && !cargando) bosteza(p, bebe);
                }
                break;
            }
            case Clientela.TOCA: {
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
            case Clientela.APLAUDE:
                aplaude(p, 1);
                break;
            case Clientela.MONTA: {
                double f = suave(0, .25, e) * (1 - suave(q.dura - .25, q.dura, e)), k = d.andado / 34 * 2 * PI;
                p.cadera = entre(19.5, 26, f);
                p.avance = -3 * f;
                p.inclina = 4 * f;
                for (int s = 0; s < 2; s++) p.pies[s] = mezcla(p.pies[s], new double[]{4 + 4 * Math.cos(k + s * PI), s == 0 ? -4.5 : 4.5, 6 + 4 * Math.sin(k + s * PI)}, f);
                for (int s = 0; s < 2; s++) p.manos[s] = mezcla(p.manos[s], new double[]{15, s == 0 ? -7 : 7, 27}, f);
                break;
            }
            case Clientela.PREPARA: {
                double m = -1;
                for (double[] c : gente.cafes) if (corrido - c[0] > -.3 && corrido - c[0] < 3) m = corrido - c[0];
                double robo = gente.robo(corrido);
                if (robo > 6.5 && robo < 10) {       // le robaron un pan
                    globo(d.x, d.y, Clientela.SUSTO, suave(6.5, 6.7, robo) * (1 - suave(7.9, 8.1, robo)));
                    if (d.vel > 0) p.camina(d.andado / E, 1);
                    double grita = suave(6.5, 6.8, robo) * (1 - suave(8.9, 9.1, robo));
                    p.manos[0] = mezcla(p.manos[0], new double[]{10, -9, 42 + 3 * Math.sin(corrido * 17)}, grita);
                    p.manos[1] = mezcla(p.manos[1], new double[]{10, 9, 42 - 3 * Math.sin(corrido * 17)}, grita);
                    p.habla = grita > .5 && paso(3.2, 0) < .6;
                    giro = d.vel > 0 ? robo < 8.2 ? PI : 0 : PI / 2 + .35;
                } else if (m < 0) {
                    p.manos[0] = new double[]{10, -6, 33};
                    p.manos[1] = new double[]{10, 6, 32 + onda(1, 0)};
                    p.cabezaGiro = .4 * onda(.17, .3);
                } else if (d.vel > 0) {
                    p.camina(d.andado / E, 1);
                    if (m < 2.3) lleva(p, Persona.TAZA);
                    giro = m < 2.3 ? PI : 0;
                } else if (m > 1.5 && m < 2.5) {
                    lleva(p, Persona.TAZA);
                    p.manos[0][0] = 13;
                    p.manos[0][2] = 33;
                    p.sonrie = true;
                    giro = PI / 2;
                } else {
                    p.manos[0] = new double[]{12 + Math.sin(corrido * 11), -5, 36 + Math.cos(corrido * 11)};
                    p.manos[1] = new double[]{11, 6, 33};
                }
                break;
            }
            case Clientela.SENTADO:
                sentado(a, p, q, e);
                break;
            default:
                lleva(p, q.cosa);
                if (a == gente.mesera) {
                    p.manos[0] = new double[]{8, -3, 24};
                    p.manos[1] = new double[]{8, 3, 24};
                    p.cabezaGiro = .4 * onda(.19, 0);
                    p.sonrie = true;
                } else if (q.cosa == 0 && paso(.07, fase) < .6) {     // en la fila, viendo el celular
                    lleva(p, Persona.CELULAR);
                    p.cabezaBaja = 1;
                }
        }
        if (musica > 0 && q.tipo != Clientela.TOCA && q.tipo != Clientela.CAMINA && q.tipo != Clientela.COBRA) p.cabezaBaja += musica * .55 * (1 + onda(1.9, fase * .02));
        double ve = corrido - a.saluda;
        if (ve > 0 && ve < 2.6) giro = saludando(a, p, d, giro, suave(0, .25, ve) * (1 - suave(2.2, 2.6, ve)));
        double abre = q.tipo == Clientela.MONTA || a.bici ? 0 : suave(474, 500, Math.max(d.x, d.y)) * suave(.1, .5, lluvia);
        if (abre > 0) {
            p.cabezaBaja += abre * .4;
            if (a.periodico) {
                p.manos[0] = mezcla(p.manos[0], new double[]{4, -12, 47}, abre);
                p.manos[1] = mezcla(p.manos[1], new double[]{4, 12, 47}, abre);
            } else p.manos[1] = mezcla(p.manos[1], new double[]{9, 6, 32}, abre);
        }
        figura(a, giro, d.vel > 0 || ve > 0 && ve < 2.6 ? .075 : .115, abre, q.tipo == Clientela.TOCA && e > .35 && e < q.dura - .35, cuerpo(d.x, d.y, 0, giro, E));
        if (q.cosa == Persona.TAZA && q.tipo == Clientela.CAMINA) {
            double c = Math.cos(giro), s = Math.sin(giro), fx = 12 * E, fy = -4 * E;
            humito(d.x + fx * c - fy * s, d.y + fx * s + fy * c, 34 * E);
        }
    }

    private static double[] mezcla(double[] a, double[] b, double f) { return new double[]{entre(a[0], b[0], f), entre(a[1], b[1], f), entre(a[2], b[2], f)}; }

    /** Desde que llega el pastel hasta que se acaba el confeti. */
    private boolean festeja() { return corrido > gente.fiesta + .25 && corrido < gente.fiesta + 4.5; }

    private void aplaude(Persona p, double f) {
        double k = Math.abs(Math.sin(corrido * 12 + p.ropa % 7));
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

    private void sentado(Clientela.Actor a, Persona p, Clientela.Paso q, double e) {
        double f = suave(.05, .6, e) * (1 - suave(q.dura - .6, q.dura - .05, e));
        p.sentado(f);
        if (e < .5) p.objeto = a.cosa;
        final double c = Math.cos(q.giro), s = Math.sin(q.giro), X = Clientela.sx(q.mesa, q.lado), Y = Clientela.sy(q.mesa, q.lado);
        boolean hay = e > q.servido && e < q.dura + 9;
        if (f < .97) {
            if (hay && e > 1) servicio(q, X, Y, c, s, true, e);
            return;
        }
        double fase = a.fase, va = paso(.17, fase);
        double trago = hay && e > q.servido + .5 ? suave(.05, .13, va) * (1 - suave(.27, .36, va)) : 0;
        if (q.modo == Clientela.LAP) {
            p.manos[0][2] = 29 + (trago > 0 ? 0 : Math.max(0, Math.sin(corrido * 19)) * 1.2);
            p.manos[1][2] = 29 + Math.max(0, Math.cos(corrido * 17)) * 1.2;
            p.cabezaBaja = .6;
        } else if (q.modo == Clientela.LIBRO && trago <= 0) {
            p.objeto = Persona.LIBRO;
            p.manos[0] = new double[]{12, -5, 31};
            p.manos[1] = new double[]{12, 6, 31};
            p.cabezaBaja = .8;
        } else if (q.modo == Clientela.PLATICA) {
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
            double u = corrido - gente.fiesta;
            if (!a.p.fiesta || q.lado != 1) aplaude(p, 1);
            else {          // pide su deseo y sopla
                p.cabezaGiro = -.1;
                p.cerrados = u > 1.1 && u < 2.3;
                p.habla = u > 2.3 && u < 2.95;
                p.sonrie = !p.habla;
                p.cabezaBaja = 1.5 * (suave(1, 1.3, u) - suave(3, 3.2, u));
                p.inclina += 3 * (suave(2.2, 2.4, u) - suave(2.95, 3.2, u));
                double alza = suave(3, 3.3, u);
                p.manos[0] = mezcla(p.manos[0], new double[]{8, -13, 43 + 2 * Math.sin(corrido * 14)}, alza);
                p.manos[1] = mezcla(p.manos[1], new double[]{8, 13, 43 - 2 * Math.sin(corrido * 14)}, alza);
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
    private void servicio(final Clientela.Paso q, double X, double Y, double c, double s, boolean taza, double e) {
        if (taza) {
            cuerpo(X, Y, 33, q.giro, 1);
            v.cilindro(20, -11, 0, 1, 5.6, 6, 0xe0d8dc, 0xf4eef0);
            v.parte(grupo + 1);
            v.cilindro(20, -11, 1, 7.5, 3.4, 4.3, 0xf8f2f0, 0x6a3a26);
            humito(X + 20 * c + 11 * s, Y + 20 * s - 11 * c, 42);
        }
        if (q.modo == Clientela.LAP && e > 1 && e < q.dura - .6) {
            cuerpo(X, Y, 33, q.giro, 1);
            v.caja(13, -8, 0, 25, 10, 1.4, 0xb8bcc8, 0x70748a, null);
            v.caja(25, -8, 0, 26.6, 10, 13, 0xc8ccd8, 0xc8ccd8, new Volumen.Tela() {
                public int color(double x, double y, double z) { return Math.hypot((y - .5) * 1.3, z - .55) < .14 ? 0xffffff : 0xb4b8c6; }
            });
        }
        if (q.modo == Clientela.LIBRO && e > 1) {
            cuerpo(X, Y, 33, q.giro, 1);
            v.cilindro(22, 9, 0, 1, 6, 6.6, 0xe0d8dc, 0xf4eef0);
            v.parte(grupo + 1);
            v.caja(18.5, 6, 1, 25, 11.5, 5.5, 0xffe0a0, 0xff9ab0, null);
            v.bola(22, 9, 7, 1.8, 0xe03048);
        }
        if (q.mesa == 0 && q.lado == 1 && q.modo == Clientela.PLATICA && e > 2 && e < q.dura - 1) amor(Clientela.MESAS[0][0] - 16, Clientela.MESAS[0][1] - 16, e);
    }

    // ---------------------------------------------------------------- lo que traen y lo que pasa

    private void paraguas(int g, final int c, double f) {
        final int l = Lienzo.mix(c, 0xffffff, .35);
        v.parte(g + 13);
        v.tubo(new double[]{9, 6, 28}, new double[]{6, 4.5, 80}, .8, .8, 0x4a3a40);
        v.parte(g + 14);
        v.elipse(6, 4.5, 66, 25 * f, 25 * f, 15 * f + 4, c, new Volumen.Tela() {
            public int color(double x, double y, double z) {
                double a = Volumen.angulo(y, x) / PI * 4 + 8, b = a - Math.floor(a), r = Math.hypot(x, y);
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

    /** La bici, con quien la trae o estacionada. */
    private void bici(Clientela.Donde d, double g, boolean nomasSombra) {
        double x = Clientela.BICI[0], y = Clientela.BICI[1], rueda = 0;
        boolean monta = d.p.tipo == Clientela.MONTA;
        if (monta) {
            x = d.x;
            y = d.y;
            rueda = d.andado / 15;
        } else g = PI / 2;
        if (nomasSombra) {
            for (int i = -1; i <= 1; i++) sombra(x + Math.cos(g) * i * 20, y + Math.sin(g) * i * 20, 11, .34);
            return;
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
                double k = (Volumen.angulo(Z, X) + gira) / PI * 4 + 16;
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
    }

    private static final int[] FESTIVOS = {0xf04860, 0x58b4f0, 0xffd048, 0x78d088, 0xc880f0, 0xff9a50};

    /** Los globos del cumpleanos: en la mano, y ya sentado, amarrados a la silla. */
    private void globos(Clientela.Donde d, double g) {
        double f = d.p.tipo == Clientela.SENTADO ? suave(.05, .6, d.e) * (1 - suave(d.p.dura - .6, d.p.dura - .05, d.e)) : 0, c = Math.cos(g), s = Math.sin(g);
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

    private static void cuerno(Volumen v, double x, double y, double z, double e) {
        final int c = 0xf2b64e, o = 0xa85a20;
        for (int i = -4; i <= 4; i++) {
            double a = i * .33, r = (3.3 - Math.abs(i) * .42) * e;
            v.bola(x + (Math.cos(a) * 5 - 4) * e, y + Math.sin(a) * 6.4 * e, z, r, (i & 1) == 0 ? c : o);
        }
    }

    private void detalles() {
        // el pan que se lleva el gato; mas tarde lo reponen
        double r = gente.robo(corrido);
        if (r < 6.45 || r > 45) {
            cuerpo(PLATO[0], PLATO[1], ALTO, 0, 1.25);
            v.acerca(CERCA);
            cuerno(v, 3.5, -3, 3.6, .9);
        }
        // el sombrero de las propinas
        double f = suave(gente.tocaDesde - .4, gente.tocaDesde, corrido) - suave(gente.tocaHasta, gente.tocaHasta + .4, corrido);
        if (f > 0) {
            cuerpo(4, 126, 0, 0, f);
            v.cilindro(0, 0, 0, 1.4, 11, 11, 0x54382c, 0x6a4838);
            v.parte(grupo + 1);
            v.cilindro(0, 0, 1.4, 8, 5.6, 6.8, 0x6a4838, 0x2c1c1a);
            for (int i = 0; i < 4; i++) v.bola(Math.cos(i * 1.7) * 3, Math.sin(i * 1.7) * 3, 8, 1.5, 0xffd048);
            for (int i = 0; i < 5; i++) nota(i);
        }
        double u = corrido - gente.fiesta;
        if (u > 0 && corrido < gente.finFiesta) {
            double x = Clientela.MESAS[Clientela.FIESTERA][0] + 9, y = Clientela.MESAS[Clientela.FIESTERA][1] + 14;
            cuerpo(x, y, 33, 0, .84);
            Persona.pastel(v, 0, 0, 0, 1, u < 2.85);
            if (u > 2.8 && u < 4) humito(x, y, 47);
            if (u > 2.95 && u < 7) confeti(u - 2.95);
        }
    }

    private void confeti(final double u) {
        encima.add(new Encima() { public void pinta() {
            double x0 = pantallaX(Clientela.MESAS[Clientela.FIESTERA][0], Clientela.MESAS[Clientela.FIESTERA][1]), y0 = pantallaY(Clientela.MESAS[Clientela.FIESTERA][0], Clientela.MESAS[Clientela.FIESTERA][1], 62);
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
            int x = (int) (pantallaX(Clientela.BANCO[0], Clientela.BANCO[1]) + 16 + p * 16 + Math.sin(p * 8 + i * 2) * 8), y = (int) (pantallaY(Clientela.BANCO[0], Clientela.BANCO[1], 58) - p * 70);
            String[] n = NOTAS[i % 2];
            for (int k = 0; k < 2; k++) for (int j = 0; j < n.length; j++) for (int l = 0; l < n[j].length(); l++) if (n[j].charAt(l) == '#') {
                if (k == 0) for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) punto(x + l + dx, y + j + dy, 0x24142a, a * .35);
                else punto(x + l, y + j, new int[]{0xffe08a, 0xff9ab8, 0x9ad8ff, 0xb8f0a8, 0xffc080}[i], a);
            }
        } });
    }

    /** La llama; la vela se queda con los muebles. */
    private void llama(int m) {
        if (!prendida(m) || Math.max(w, nub * .6) * luz <= .15) return;
        v.cuerpo(OX, OY, Clientela.MESAS[m][0], Clientela.MESAS[m][1], 33, 0, 1, velas + m * 16 + 1);
        v.brilla = true;
        v.elipse(4, 4, 17.5 + .5 * onda(3, m * .3), 1.7, 1.7, 3.4, 0xffd860);
        v.brilla = false;
    }

    /** Con poca pila se van apagando las velas. */
    private boolean prendida(int m) { return cargando || pila > .05 + .07 * m; }

    // ---------------------------------------------------------------- muebles que no se mueven

    private void amuebla() {
        int g = 0;
        final int cuero = 0x8c4628, madera = 0x4a2a1c;
        for (int m = 0; m < Clientela.MESAS.length; m++) {
            for (int s = 0; s < 2; s++) {
                g += 16;
                muebles.cuerpo(OX, OY, Clientela.sx(m, s), Clientela.sy(m, s), 0, s == 0 ? 0 : PI / 2, 1, g);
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
            muebles.cuerpo(OX, OY, Clientela.MESAS[m][0], Clientela.MESAS[m][1], 0, 0, 1, g);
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
        muebleAfuera[g >> 4] = true;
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
        muebles.cuerpo(OX, OY, Clientela.BANCO[0], Clientela.BANCO[1], 0, PI / 4, 1.2, g);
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
        // velas y macetitas
        velas = g + 16;
        for (int m = 0; m < Clientela.MESAS.length; m++) {
            g += 16;
            muebles.cuerpo(OX, OY, Clientela.MESAS[m][0], Clientela.MESAS[m][1], 33, 0, 1, g);
            muebles.cilindro(4, 4, 0, 1.6, 4.6, 4, 0xb8801c, 0xe0b048);
            muebles.cilindro(4, 4, 1.6, 6, 1.9, 2.6, 0xd8a030, 0xe8b848);
            muebles.cilindro(4, 4, 6, 14, 1.9, 1.9, 0xf6e8cc, 0xfff6e0);
            if (m != 2 && m != 4) continue;
            muebles.parte(g + 2);
            muebles.cilindro(13, -6, 0, 5, 3, 4, 0x8a4a34, 0x5a3024);
            for (int i = 0; i < 7; i++) muebles.bola(13 + Math.cos(i * 2.4) * 3.4, -6 + Math.sin(i * 2.4) * 3.4, 7.5 + i % 3 * 1.4, 2.4, i % 3 == 0 ? 0xf078a8 : 0x4c9a4c);
        }
        // el plato de los panes
        g += 16;
        muebles.cuerpo(OX, OY, PLATO[0], PLATO[1], ALTO, 0, 1.25, g);
        muebles.acerca(CERCA);
        muebles.cilindro(0, 0, 0, 1.2, 9, 9.6, 0xd8d0d8, 0xf4eef2);
        muebles.parte(g + 1);
        cuerno(muebles, -3, 3.5, 3.6, .9);
        gruposMuebles = g;
    }

    // ---------------------------------------------------------------- animales y paseantes

    private static final int GATO = 0xe08a3c;

    private static final double[] PLATO = {34, 2};
    private static final double ALTO = 46, CERCA = 34;
    private static final double[][] RONDA = {{14, 268}, {130, 255}, {250, 215}, {262, 170}, {170, 130}, {60, 140}, {14, 268}},
            IDA = {{14, 268}, {118, 262}, {128, 170}, {62, 98}, {18, 62}}, VUELTA = {{18, 62}, {62, 98}, {128, 170}, {118, 262}, {14, 268}};

    /** Clientela.Donde va quien lleva la fraccion f del camino: x, y, hacia donde ve, y cuanto ha andado. */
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

    /** Duerme casi todo el dia, pero de repente se roba un pan de la barra, y ya sin gente da su ronda. */
    private void gato() {
        double x = 14, y = 268, z = 0, g = PI / 4, andado = 0, salto = 0, agacha = 0, e = corrido - ronda, r = gente.robo(corrido);
        boolean parado = false, anda = false, pan = false;
        double[] c = null;
        if (e >= 0 && e < 6.1 && r < 0) {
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
        if (parado && z < 30) sombra(x, y, 13 - z * .15, .36);
        gatoX = pantallaX(x, y);
        gatoY = pantallaY(x, y, parado ? z + 14 : 8);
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
                cuerno(v, 25.5, 0, cz - 3, 1.25);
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
            if (r < 14) cuerno(v, 11, 1, 2.5, 1 - .55 * (r - 9.7) / 4.3);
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

    private void perro(Clientela.Actor a, Clientela.Donde d, double g) {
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

    private void nino(Clientela.Actor a, Clientela.Donde d, double g) {
        final double x = d.x + Math.cos(g - .9) * 30, y = d.y + Math.sin(g - .9) * 30;
        boolean capa = mojado > .1;
        chico.piel = a.p.piel;
        chico.pelo = capa ? Persona.GORRA : Persona.CORTO;
        chico.tela = 0xffc840;
        chico.tinte = Clientela.NEGRO;
        chico.ropa = capa ? 0xffc840 : 0x48a0d8;       // impermeable y botas si esta mojado
        chico.pantalon = 0x4868b0;
        chico.zapato = capa ? 0xe04c4c : 0xf0eae2;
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
                icono(Clientela.AMOR, x - 5 + Math.sin(p * 7 + i * 2) * 6, y - p * 30, Math.min(1, (1 - p) * 2) * Math.min(1, e - 2));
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
