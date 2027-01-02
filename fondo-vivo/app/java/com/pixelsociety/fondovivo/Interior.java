package com.pixelsociety.fondovivo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Un lugar por dentro, en 2.5D y de 480x600: la gente entra por la puerta, usa lo que hay, platica y se va.
 *
 * Todo son volumenes, tambien las paredes. Cada lugar (ver Lugares) nada mas dice que muebles tiene, de que color es su luz
 * y que se hace en cada puesto. Lo quieto se ilumina una sola vez; en cada cuadro se rehace nomas donde anda alguien.
 */
abstract class Interior {
    final int W, H;
    static final double E = Clientela.E, PI = Math.PI;
    private static final double D = Math.sqrt(.5), SEN = .5, COS = Math.sqrt(.75);

    /** Lo que se puede hacer en un puesto. */
    static final int ESPERA = 0, PLATICA = 1, CELULAR = 2, TELE = 3, COME = 4, COMPU = 5, COCINA = 6, DUERME = 7, CORRE = 8, PESAS = 9, PRESS = 10, BOXEA = 11,
            BICI = 12, YOGA = 13, PELI = 14, PIDE = 15, ATIENDE = 16, TAQUEA = 17, CORTA = 18, CORTADO = 19, REVISTA = 20, MIRA = 21, ESPEJO = 22, PROBADOR = 23,
            BAILA = 24, DJ = 25, BRINDA = 26, ASA = 27, AGARRADO = 28, NIEVE = 29, PATOS = 30, PERRO = 31, SIENTA = 32, ENTRENA = 33, TROTA = 34, COLUMPIO = 35,
            JUEGA = 36, PIANO = 37, TINA = 38, HAMACA = 39, CANTA = 40, ADMIRA = 41, HOJEA = 42, TOCA = 43, BILLAR = 44, COCTEL = 45, BATERIA = 46, AMASA = 47;

    final double LX, LY, alto;
    final int OX, OY;
    final int[] px;
    final Volumen q;
    final Volumen vivo;
    /** Donde se dibuja ahora: lo quieto o lo que se mueve. */
    Volumen v;
    private final int[] base, sinPulso, conPulso;
    final boolean[] piso;
    /** De que tamano se dibujan las cosas; solo cambia en las muestras del mercado. */
    double lupa = 1;
    /** Si hay cuarto con su luz; las muestras van con luz pareja. */
    boolean cerrado = true;
    final Random r;
    /** Segundos corridos, y cuanto es de noche, de 0 a 1. */
    double t, noche = -1;
    /** Cuanto brilla ahora la luz que cambia (una pantalla, un fuego), de 0 a 1. */
    double pulso;
    private int nivel = -1;
    private int g, n, fijos;

    final List<Ser> gente = new ArrayList<Ser>();
    final List<Puesto> puestos = new ArrayList<Puesto>();
    /** El monito del usuario. */
    final Ser mio = new Ser();
    final Persona ropaMia = new Persona();
    /** Cuantos clientes hay a la vez, sin contar al personal ni al del usuario. */
    int cupo = 4;
    /** Por donde se entra: punto de adentro y punto escondido. */
    final double[] entra = {40, 40}, sale = {-16, 40};

    Interior(double lx, double ly, double alto, long semilla) { this(480, 600, lx, ly, alto, semilla); }

    Interior(int w, int h, double lx, double ly, double alto, long semilla) {
        this(w, h, (int) Math.round((w + (ly - lx) * D) / 2), (int) Math.round((h + alto * COS - (lx + ly) * D * SEN - 18) / 2), lx, ly, alto, semilla);
    }

    Interior(int w, int h, int ox, int oy, double lx, double ly, double alto, long semilla) {
        W = w;
        H = h;
        OX = ox;
        OY = oy;
        LX = lx;
        LY = ly;
        this.alto = alto;
        px = new int[w * h];
        base = new int[w * h];
        sinPulso = new int[w * h];
        conPulso = new int[w * h];
        piso = new boolean[w * h];
        q = new Volumen(w, h, .5);
        vivo = new Volumen(w, h, .5);
        q.fino = vivo.fino = true;
        v = q;
        r = new Random(semilla);
        cols = (int) Math.ceil(lx / 8);
        rens = (int) Math.ceil(ly / 8);
        tapado = new boolean[cols * rens];
    }

    // ---------------------------------------------------------------- lo que dice cada lugar

    /** Pone paredes, muebles, luces y puestos. */
    abstract void amuebla();

    /** Lo que se mueve solo: pantallas, ventiladores, fuego. */
    void mueve() { }

    /** Lo que va encima de todo: humo, notas, brillos. */
    void encima() { }

    /** Como se viste quien llega. */
    void viste(Persona p) { alguien(p); }

    /** A que clase de puesto va: 0 lo primero que se hace al llegar, 1 lo principal, 2 lo ultimo. */
    int etapa(Ser s) { return s.pasos == 0 ? 0 : 1; }

    void termina(Ser s, Puesto u) { }

    /** Cuanto se le antoja ese puesto. */
    double ganas(Ser s, Puesto u) { return 1; }

    /** Si ahora se puede entrar y salir. */
    boolean abierta() { return true; }

    /** El canto del piso, visto desde afuera. */
    int canto(double a, double z, boolean ladoX) {
        int c = ((int) (a * 3 + z * 3) * 31 % 17 == 3 ? claro(tierra, .18) : z < -14 + Math.sin(a * .3) ? oscuro(tierra, .3) : tierra);
        return oscuro(c, ladoX ? .34 : .12);
    }

    /** Color del cielo de arriba y de abajo: de dia y de noche. */
    int[] cielo = {0x8fcdf0, 0xd8eef4, 0x10183c, 0x3c3c74};
    int tierra = 0x8a5a3a;

    // ---------------------------------------------------------------- gente

    static final class Puesto {
        final double x, y, z, giro, ex, ey;
        final int que;
        int etapa = 1;
        double dura = 10;
        boolean personal, soloMio, nadaMas;
        Ser quien;

        Puesto(double x, double y, double z, double giro, int que, double ex, double ey) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.giro = giro;
            this.que = que;
            this.ex = ex;
            this.ey = ey;
        }

        Puesto etapa(int e) { etapa = e; return this; }
        Puesto dura(double d) { dura = d; return this; }
        Puesto personal() { personal = true; return this; }
        /** Solo lo usa el monito del usuario. */
        Puesto soloMio() { soloMio = true; return this; }
        /** El monito del usuario no lo usa. */
        Puesto soloOtros() { nadaMas = true; return this; }
    }

    static final class Ser {
        final Persona p = new Persona();
        double x, y, giro, andado, fase, desde, hasta, saluda = -99, atorado;
        double[][] via;
        int k, pasos, cuantos = 3, cosa;
        boolean seVa, personal, oculto, cambiado;
        Puesto en;
        boolean piensaPalomitas() { return cosa == Persona.PALOMITAS || ((int) (fase * 7)) % 3 > 0; }
        /** Donde se dibujo su cabeza. */
        double sx, sy;
    }

    Puesto pon(double x, double y, double z, double giro, int que, double ex, double ey) {
        Puesto u = new Puesto(x, y, z, giro, que, ex, ey);
        puestos.add(u);
        return u;
    }

    Puesto pon(double x, double y, double giro, int que) { return pon(x, y, 0, giro, que, x, y); }

    private static final int[] PELO_EL = {0, 9, 1, 1, 8, 8, 4, 13, 14, 18, 12}, PELO_ELLA = {2, 2, 17, 16, 10, 5, 3, 15, 11, 4, 13};
    static final int[] TINTE = {0x2a1e20, 0x4a2c20, 0x7a4a2a, 0xb8743c, 0xe4b864, 0xb84428, 0x9a98a4, 0xf06ea8, 0x5a6ae0, 0x3ca88c},
            TELA = {0xf6f0ee, 0x26262e, 0x3c4150, 0x8a8c98, 0xc83c44, 0xe0902c, 0xffc840, 0x2f8f6a, 0x3cb4c8, 0x2f78c8, 0x2c3550, 0x6a62c0, 0xd0508c, 0xff9ab8, 0x8a5a3a, 0xd8c0a0};

    int uno(int... l) { return l[r.nextInt(l.length)]; }

    void alguien(Persona p) {
        p.copia(new Persona());
        p.mujer = r.nextBoolean();
        p.piel = r.nextInt(Aspecto.PIELES.length);
        p.cuerpo = r.nextBoolean() ? 0 : r.nextInt(4);
        p.pelo = uno(p.mujer ? PELO_ELLA : PELO_EL);
        p.tinte = r.nextInt(5) > 0 ? TINTE[r.nextInt(p.piel > 2 ? 3 : 6)] : uno(TINTE);
        p.barba = p.mujer ? 0 : uno(0, 0, 0, 1, 2, 3, 4);
        p.lentes = r.nextInt(5) == 0;
        p.prenda = p.mujer ? uno(0, 1, 1, 2, 3, 5, 7, 8, 10, 10) : uno(0, 1, 1, 2, 2, 3, 5, 7, 8, 9);
        p.ropa = uno(TELA);
        p.ropa2 = uno(TELA);
        p.playera = p.prenda == 0 ? p.ropa2 : -1;
        p.abajo = p.mujer ? uno(0, 0, 1, 2, 3, 4) : uno(0, 0, 0, 1, 4, 5);
        p.pantalon = uno(0x34508c, 0x34508c, 0x26262e, 0x3c4150, 0xd8c0a0, 0x5a4a3c);
        p.calzado = uno(0, 0, 0, 1, 3);
        p.zapato = uno(0xf6f0ee, 0x26262e, 0x8a5a3a, 0xc83c44);
        p.tela = uno(TELA);
        p.sombrero = r.nextInt(5) > 0 ? 0 : p.mujer ? uno(3, 5, 6, 9) : uno(1, 2, 3, 5, 6);
        p.tocado = uno(TELA);
        p.cadena = !p.mujer && r.nextInt(6) == 0 ? 0xffc840 : -1;
    }

    private Puesto escoge(Ser s, boolean yaAhi) {
        int et = etapa(s);
        for (int vuelta = 0; vuelta < 2; vuelta++) {
            List<Puesto> l = new ArrayList<Puesto>();
            for (Puesto u : puestos) if (u.quien == null && !u.personal && !(u.soloMio && s != mio) && !(u.nadaMas && s == mio) && u != s.en && (u.etapa == et || vuelta == 1 && u.etapa == 1)) l.add(u);
            if (l.isEmpty()) continue;
            if (s == mio) for (Puesto u : l) if (u.soloMio && r.nextInt(3) == 0) return u;
            double suma = 0;
            for (Puesto u : l) suma += ganas(s, u);
            double a = r.nextDouble() * suma;
            for (Puesto u : l) if ((a -= ganas(s, u)) < 0) return u;
            return l.get(l.size() - 1);
        }
        return null;
    }

    private void llegaA(Ser s, Puesto u, double hace) {
        s.en = u;
        u.quien = s;
        s.desde = t - hace;
        s.hasta = u.personal ? 1e9 : t - hace + Math.max(u.dura * (.75 + .6 * r.nextDouble()), hace + 2);
        s.via = null;
        s.cambiado = false;
        s.x = u.ex;
        s.y = u.ey;
    }

    private void vaA(Ser s, Puesto u) {
        Puesto antes = s.en;
        if (antes != null) antes.quien = null;
        s.en = u;
        if (u != null) u.quien = s;
        s.via = u == null ? sale() : camino(s.x, s.y, u.ex, u.ey, null);
        if (u == null) {
            double[][] a = camino(s.x, s.y, entra[0], entra[1], null);
            s.via = Arrays.copyOf(a, a.length + 1);
            s.via[a.length] = sale.clone();
            s.seVa = true;
        }
        s.k = 0;
    }

    private double[][] sale() { return new double[][]{sale.clone()}; }

    private void nace(boolean adentro) {
        Ser s = new Ser();
        viste(s.p);
        s.fase = r.nextDouble() * 97;
        s.cuantos = 1 + r.nextInt(3);
        gente.add(s);
        if (adentro) {
            s.pasos = 1;
            Puesto u = escoge(s, true);
            if (u != null) {
                llegaA(s, u, 1 + r.nextDouble() * 5);
                return;
            }
        }
        s.x = sale[0];
        s.y = sale[1];
        Puesto u = escoge(s, false);
        if (u == null) {
            gente.remove(s);
            return;
        }
        s.en = u;
        u.quien = s;
        double[][] a = camino(entra[0], entra[1], u.ex, u.ey, null);
        s.via = new double[a.length + 1][];
        s.via[0] = entra.clone();
        System.arraycopy(a, 0, s.via, 1, a.length);
    }

    /** Ya no es el mismo lugar: se vuelve a armar y cada quien busca que hacer. */
    private boolean otro;

    void rehaz() { otro = true; }

    private void reacomoda() {
        for (int i = gente.size() - 1; i >= 0; i--) {
            Ser s = gente.get(i);
            Puesto a = s.en, igual = null;
            if (a != null) for (Puesto u : puestos) if (u.quien == null && u.que == a.que && u.x == a.x && u.y == a.y && u.giro == a.giro && u.ex == a.ex && u.ey == a.ey) igual = u;
            if (igual != null && s.via == null) {
                s.en = igual;
                igual.quien = s;
                continue;
            }
            s.en = null;
            s.cosa = 0;
            Puesto u = igual != null ? igual : escoge(s, false);
            if (u == null && s == mio) continue;
            s.oculto = false;
            if (a != null && s.via == null) s.giro = a.giro;
            if (s.x < 4 || s.y < 4) {        // todavia venia entrando
                s.x = entra[0];
                s.y = entra[1];
            }
            vaA(s, u);
        }
    }

    private double proximo;

    private void avanza(double dt) {
        int c = 0;
        for (Ser s : gente) if (!s.personal && s != mio && !s.seVa) c++;
        if (c < cupo && t > proximo && abierta()) {
            nace(false);
            proximo = t + 2.5 + r.nextDouble() * 4;
        }
        for (int i = gente.size() - 1; i >= 0; i--) {
            Ser s = gente.get(i);
            if (s.via == null) {
                if (t < s.hasta) continue;
                if (s.en != null) termina(s, s.en);
                s.pasos++;
                Puesto u = s != mio && s.pasos >= s.cuantos ? null : escoge(s, false);
                if (u == null && (s == mio || !abierta())) {
                    s.hasta = t + 4;
                    continue;
                }
                if (s.en != null) s.giro = s.en.giro;
                vaA(s, u);
                continue;
            }
            camina(s, dt);
            if (s.via != null && s.k >= s.via.length) {
                if (s.seVa) gente.remove(i);
                else llegaA(s, s.en, 0);
            }
        }
    }

    private void camina(Ser s, double dt) {
        double paso = 52 * dt;
        while (paso > 0 && s.k < s.via.length) {
            if (s.seVa && s.k == s.via.length - 1 && !abierta()) return;
            double dx = s.via[s.k][0] - s.x, dy = s.via[s.k][1] - s.y, d = Math.hypot(dx, dy);
            if (d < 1e-6) {
                s.k++;
                continue;
            }
            double a = Math.min(paso, d), x = s.x + dx / d * a, y = s.y + dy / d * a;
            for (Ser o : gente) {
                if (o == s || o.oculto || o.via == null && o.en != null && o.en.z + Math.abs(o.en.ex - o.en.x) + Math.abs(o.en.ey - o.en.y) > 4) continue;
                double lejos = Math.hypot(x - o.x, y - o.y);
                if (lejos > 24 || lejos >= Math.hypot(s.x - o.x, s.y - o.y)) continue;
                s.atorado += dt;
                if (s.atorado < .5) return;
                if (s.atorado < .5 + dt * 1.5 && !s.seVa && s.en != null) {
                    s.via = camino(s.x, s.y, s.en.ex, s.en.ey, o);
                    s.k = 0;
                    return;
                }
                break;       // mejor se pasa a un ladito que quedarse ahi parado
            }
            if (a == d) s.k++;
            s.x = x;
            s.y = y;
            s.andado += a;
            paso -= a;
            s.giro = gira(s.giro, Math.atan2(dy, dx), dt * 9);
        }
        s.atorado = Math.max(0, s.atorado - dt * .3);
    }

    static double gira(double a, double b, double max) {
        double d = b - a;
        d -= Math.rint(d / 2 / PI) * 2 * PI;
        return a + Math.max(-max, Math.min(max, d));
    }

    // ---------------------------------------------------------------- caminos

    private final int cols, rens;
    private final boolean[] tapado;

    boolean libre(double x, double y, Ser o) {
        int i = (int) Math.floor(x / 8), j = (int) Math.floor(y / 8);
        if (i < 0 || j < 0 || i >= cols || j >= rens || tapado[j * cols + i]) return false;
        return o == null || Math.hypot(x - o.x, y - o.y) > 26;
    }

    int celda(double x, double y) {
        int mejor = 0;
        double d = 1e9;
        for (int k = 0; k < tapado.length; k++) if (!tapado[k]) {
            double e = Math.hypot(k % cols * 8 + 4 - x, k / cols * 8 + 4 - y);
            if (e < d) {
                d = e;
                mejor = k;
            }
        }
        return mejor;
    }

    /** El camino mas corto sin pasar encima de los muebles, rodeando a o si no es nulo. */
    double[][] camino(double ax, double ay, double bx, double by, Ser o) {
        int a = celda(bx, by), b = celda(ax, ay);
        double[] d = new double[tapado.length];
        int[] de = new int[tapado.length];
        boolean[] ya = new boolean[tapado.length];
        Arrays.fill(d, 1e9);
        d[a] = 0;
        de[a] = -1;
        while (true) {
            int k = -1;
            for (int i = 0; i < d.length; i++) if (!ya[i] && d[i] < 1e9 && (k < 0 || d[i] < d[k])) k = i;
            if (k < 0 || k == b) break;
            ya[k] = true;
            int x = k % cols, y = k / cols;
            for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
                int X = x + i, Y = y + j, m = Y * cols + X;
                if (X < 0 || Y < 0 || X >= cols || Y >= rens || tapado[m] || i != 0 && j != 0 && (tapado[y * cols + X] || tapado[Y * cols + x])) continue;
                double e = d[k] + Math.hypot(i, j) + (o != null && Math.hypot(X * 8 + 4 - o.x, Y * 8 + 4 - o.y) < 26 ? 30 : 0);
                if (e < d[m]) {
                    d[m] = e;
                    de[m] = k;
                }
            }
        }
        List<double[]> l = new ArrayList<double[]>();
        for (int k = b; k >= 0 && d[b] < 1e9; k = de[k]) l.add(new double[]{k % cols * 8 + 4, k / cols * 8 + 4});
        l.add(new double[]{bx, by});
        List<double[]> s = new ArrayList<double[]>();
        double x = ax, y = ay;
        for (int i = 0; i < l.size(); ) {
            int j = l.size() - 1;
            while (j > i && !derecho(x, y, l.get(j)[0], l.get(j)[1], o)) j--;
            s.add(l.get(j));
            x = l.get(j)[0];
            y = l.get(j)[1];
            i = j + 1;
        }
        return s.toArray(new double[0][]);
    }

    private boolean derecho(double ax, double ay, double bx, double by, Ser o) {
        int n = (int) (Math.hypot(bx - ax, by - ay) / 3) + 1;
        for (int i = 1; i < n; i++) if (!libre(ax + (bx - ax) * i / n, ay + (by - ay) * i / n, o)) return false;
        return true;
    }

    // ---------------------------------------------------------------- luz

    private final List<double[]> focos = new ArrayList<double[]>(), ventanas = new ArrayList<double[]>(), cajas = new ArrayList<double[]>(), halos = new ArrayList<double[]>();
    /** Luz pareja de dia y de noche, y la del sol que entra por las ventanas. */
    double[] deDia = {.9, .91, .96}, deNoche = {.5, .47, .62}, sol = {.5, .4, .2};
    /** Hacia donde cae el sol: cuanto avanza en X y en Y por cada unidad que baja. */
    double solX = .95, solY = .55;
    private double lr, lg, lb;

    static final int DE_NOCHE = 0, SIEMPRE = 1, PULSO = 2;
    /** Cuanto se nota de dia la luz de lo que siempre esta prendido. */
    double encendido = 1;

    /** Un foco en (x, y, z) que alcanza hasta radio. */
    void foco(double x, double y, double z, int c, double radio, double f, int cuando) {
        focos.add(new double[]{x, y, z, radio, (c >> 16 & 255) / 255. * f, (c >> 8 & 255) / 255. * f, (c & 255) / 255. * f, cuando});
    }

    /** Resplandor pintado encima. */
    void halo(double x, double y, double z, int c, double radio, double f, int cuando) { halos.add(new double[]{x, y, z, c, radio, f, cuando}); }

    private void luz(double X, double Y, double Z, boolean prendido, boolean quieto) {
        double d = 1 - noche, a = 1;
        if (!cerrado) {
            lr = lg = lb = 1;
            return;
        }
        if (quieto) {
            a -= .2 * Math.exp(-Math.max(0, X) / 9) * (Y > 2 ? 1 : 0) + .2 * Math.exp(-Math.max(0, Y) / 9) * (X > 2 ? 1 : 0);
            if (Z > 2) a -= .18 * Math.exp(-Z / 12);
            else a *= 1 - sombraPiso(X, Y);
        }
        lr = (deDia[0] * d + deNoche[0] * noche) * a;
        lg = (deDia[1] * d + deNoche[1] * noche) * a;
        lb = (deDia[2] * d + deNoche[2] * noche) * a;
        for (int i = 0; i < focos.size(); i++) {
            double[] f = focos.get(i);
            double k = f[7] == SIEMPRE ? 1 : f[7] == PULSO ? prendido ? 1 : 0 : noche;
            if (f[7] != DE_NOCHE) k *= encendido + (1 - encendido) * noche;
            if (k <= 0) continue;
            double x = X - f[0], y = Y - f[1], z = Z - f[2], s = 1 - (x * x + y * y + z * z) / (f[3] * f[3]);
            if (s <= 0) continue;
            s *= s * k * (.5 + .5 * a);
            lr += f[4] * s;
            lg += f[5] * s;
            lb += f[6] * s;
        }
        lr = Math.min(lr, 1.3);
        lg = Math.min(lg, 1.3);
        lb = Math.min(lb, 1.3);
        if (d > 0 && asoleado(X, Y, Z, quieto)) {
            lr += sol[0] * d;
            lg += sol[1] * d;
            lb += sol[2] * d;
        }
    }

    private boolean asoleado(double X, double Y, double Z, boolean quieto) {
        for (int i = 0; i < ventanas.size(); i++) {
            double[] w = ventanas.get(i);
            double s = w[0] == 0 ? X / solX : Y / solY, a = w[0] == 0 ? Y - solY * s : X - solX * s, z = Z + s;
            if (s < .5 || a < w[1] || a > w[2] || z < w[3] || z > w[4]) continue;
            double u = (a - w[1]) / (w[2] - w[1]) * w[5], h = (z - w[3]) / (w[4] - w[3]) * 2;
            if (Math.abs(u - Math.rint(u)) < .05 || Math.abs(h - 1) < .05) continue;
            if (quieto) for (int k = 0; k < cajas.size(); k++) {
                double[] c = cajas.get(k);
                double a0 = (X - c[2]) / solX, a1 = (X - c[0]) / solX, b0 = (Y - c[3]) / solY, b1 = (Y - c[1]) / solY;
                if (Math.min(Math.min(a1, b1), c[4] - Z) > Math.max(Math.max(a0, b0), 2)) return false;
            }
            return true;
        }
        return false;
    }

    private double sombraPiso(double X, double Y) {
        double s = 0;
        for (int i = 0; i < cajas.size(); i++) {
            double[] c = cajas.get(i);
            double x = Math.max(0, Math.max(c[0] + 2 - X, X - c[2] - 3)), y = Math.max(0, Math.max(c[1] + 2 - Y, Y - c[3] - 3)), d = x * x + y * y;
            if (d < 81) s = Math.max(s, .36 * (1 - Math.sqrt(d) / 9) * Math.min(1, .4 + c[4] / 40));
        }
        return s;
    }

    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};

    private int ilumina(int c, int x, int y) {
        double b = BAYER[(y & 3) << 2 | x & 3] / 16. * .8 + .1;
        int R = (int) ((c >> 16 & 255) * Math.floor(lr * 13 + b) / 13), G = (int) ((c >> 8 & 255) * Math.floor(lg * 13 + b) / 13), B = (int) ((c & 255) * Math.floor(lb * 13 + b) / 13);
        return Math.min(255, R) << 16 | Math.min(255, G) << 8 | Math.min(255, B);
    }

    double mx, my, mz;

    void mundo(int x, int y, double w) {
        double s = (x + .5 - OX) / D, p = y + .5 - OY, a = (p * SEN + w * COS) / D;
        mz = w * SEN - p * COS;
        mx = (a + s) / 2;
        my = (a - s) / 2;
    }

    private void hornea() {
        Arrays.fill(q.color, 0);
        q.borra();
        focos.clear();
        ventanas.clear();
        cajas.clear();
        halos.clear();
        espejos.clear();
        Arrays.fill(tapado, false);
        v = q;
        g = 0;
        boolean nuevo = puestos.isEmpty();
        List<Puesto> antes = new ArrayList<Puesto>(puestos);
        puestos.clear();
        amuebla();
        fijos = g + 16;
        if (!nuevo) {
            puestos.clear();
            puestos.addAll(antes);
        }
        for (int f = 0; f < 2; f++) {
            int[] a = f == 0 ? sinPulso : conPulso;
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
                int i = y * W + x, yo = q.id[i];
                if (yo == 0) {
                    a[i] = fondo(x, y);
                    continue;
                }
                mundo(x, y, q.z[i]);
                if (f == 0) piso[i] = mz < 1.5 && mx >= 0 && my >= 0;
                int c = q.color[i];
                if (!q.luce[i]) {
                    luz(mx, my, mz, f == 1, true);
                    c = ilumina(c, x, y);
                }
                int b = 0;
                if (x + 1 < W) b = Math.max(b, borde(q, i, i + 1));
                if (x > 0) b = Math.max(b, borde(q, i, i - 1));
                if (y + 1 < H) b = Math.max(b, borde(q, i, i + W));
                if (y > 0) b = Math.max(b, borde(q, i, i - W));
                a[i] = b == 2 ? Lienzo.mix(c, ORILLA, .8) : b == 1 ? Lienzo.mix(c, ORILLA, .38) : c;
            }
            for (double[] h : halos) {
                double k = h[6] == SIEMPRE ? 1 : h[6] == PULSO ? f : noche;
                if (h[6] != DE_NOCHE) k *= encendido + (1 - encendido) * noche;
                if (k > 0) resplandor(a, OX + (h[0] - h[1]) * D, OY + (h[0] + h[1]) * D * SEN - h[2] * COS, h[4], (int) h[3], h[5] * k);
            }
        }
        nivel = -1;
        vivo.empieza(q);
        Arrays.fill(vivo.sucio, false);
    }

    private static final int ORILLA = 0x140a12;

    private static int borde(Volumen q, int i, int j) {
        int yo = q.id[i], otro = q.id[j];
        if (otro == 0 || otro == yo) return 0;
        if (yo >> 4 != otro >> 4) return q.z[j] > q.z[i] + .8f ? 2 : 0;
        return q.z[j] > q.z[i] + 1.3f ? 1 : 0;
    }

    void resplandor(int[] a, double cx, double cy, double rad, int c, double f) {
        int cr = c >> 16 & 255, cg = c >> 8 & 255, cb = c & 255;
        for (int y = Math.max(0, (int) (cy - rad)); y <= Math.min(H - 1, cy + rad); y++) for (int x = Math.max(0, (int) (cx - rad)); x <= Math.min(W - 1, cx + rad); x++) {
            double d = 1 - ((x + .5 - cx) * (x + .5 - cx) + (y + .5 - cy) * (y + .5 - cy)) / rad / rad;
            if (d <= 0) continue;
            int k = (int) (d * d * f * 20 + BAYER[(y & 3) << 2 | x & 3] / 16.), i = y * W + x, p = a[i];
            if (k > 0) a[i] = Math.min(255, (p >> 16 & 255) + cr * k / 20) << 16 | Math.min(255, (p >> 8 & 255) + cg * k / 20) << 8 | Math.min(255, (p & 255) + cb * k / 20);
        }
    }

    /** Lo que se ve alrededor del lugar. */
    int fondo(int x, int y) {
        int c = Lienzo.mix(cielo[0], cielo[1], paso(y / (double) H, x, y)), d = Lienzo.mix(cielo[2], cielo[3], paso(y / (double) H, x, y));
        if (noche > 0) {
            int s = (x * 7919 + y * 104729) % 1499;
            if (s == 7 || s == 400 && y < H / 2) d = Lienzo.mix(d, 0xffffff, s == 7 ? .8 : .4);
        }
        return Lienzo.mix(c, d, noche);
    }

    static double paso(double u, int x, int y) { return Math.floor(u * 14 + BAYER[(y & 3) << 2 | x & 3] / 16.) / 14; }

    // ---------------------------------------------------------------- el cuadro

    final List<double[]> sombras = new ArrayList<double[]>();
    private final double[][] luces = new double[2048][3];
    private final List<double[]> espejos = new ArrayList<double[]>();

    /** Un cuadro del lugar; de es cuanto es de noche, de 0 a 1. */
    final int[] cuadro(double segundo, double de) {
        double dt = Math.max(0, Math.min(.25, segundo - t));
        boolean nuevo = noche < 0;
        t = segundo;
        if (de != noche || otro) {
            noche = de;
            if (otro) puestos.clear();
            hornea();
            if (otro && !nuevo) reacomoda();
            otro = false;
        }
        if (nuevo) {
            for (Puesto u : puestos) if (u.personal) {
                Ser s = new Ser();
                s.personal = true;
                viste(s.p);
                uniforma(s.p, u);
                s.fase = r.nextDouble() * 97;
                gente.add(s);
                llegaA(s, u, 9);
            }
            mio.p.copia(ropaMia);
            mio.pasos = 1;
            gente.add(mio);
            Puesto m = null;
            for (Puesto u : puestos) if (!u.personal && !u.nadaMas && u.etapa == 1 && (m == null || u.soloMio && !m.soloMio)) m = u;
            llegaA(mio, m, 2);
            for (int i = 0; i < cupo; i++) nace(true);
        }
        avanza(dt);
        int k = (int) Math.rint(Math.max(0, Math.min(1, pulso)) * 8);
        if (k != nivel) {
            nivel = k;
            if (k == 0 || k == 8) System.arraycopy(k == 0 ? sinPulso : conPulso, 0, base, 0, base.length);
            else for (int i = 0; i < base.length; i++) base[i] = sinPulso[i] == conPulso[i] ? sinPulso[i] : Lienzo.mix(sinPulso[i], conPulso[i], k / 8.);
        }
        System.arraycopy(base, 0, px, 0, px.length);
        vivo.limpia(q);
        v = vivo;
        g = fijos;
        sombras.clear();
        for (int i = 0; i < gente.size(); i++) dibuja(gente.get(i));
        mueve();
        for (double[] s : sombras) sombrea(s[0], s[1], s[2], s[3]);
        sobrePiso();
        compone();
        encima();
        for (Ser s : gente) if (t - s.saluda < 2.4 && t > s.saluda) globo(s, 0);
        return px;
    }

    void uniforma(Persona p, Puesto u) { }

    /** Lo que se pinta en el piso, debajo de la gente. */
    void sobrePiso() { }

    /** El lugar solo, sin gente, como esta en este momento. */
    final int[] vacio(double segundo, double de) {
        t = segundo;
        noche = de;
        puestos.clear();
        hornea();
        System.arraycopy(pulso > .5 ? conPulso : sinPulso, 0, px, 0, px.length);
        vivo.limpia(q);
        v = vivo;
        g = fijos;
        mueve();
        compone();
        return px;
    }

    private void sombrea(double X, double Y, double rad, double f) {
        double cx = OX + (X - Y) * D, cy = OY + (X + Y) * D * SEN, a = rad, b = rad * .55;
        for (int y = Math.max(0, (int) (cy - b)); y <= Math.min(H - 1, cy + b); y++) for (int x = Math.max(0, (int) (cx - a)); x <= Math.min(W - 1, cx + a); x++) {
            int i = y * W + x;
            double d = (x + .5 - cx) * (x + .5 - cx) / a / a + (y + .5 - cy) * (y + .5 - cy) / b / b;
            if (d < 1 && piso[i]) px[i] = Lienzo.mix(px[i], 0x140a20, d < .55 ? f : f * .55);
        }
    }

    private void compone() {
        int L = Volumen.LADO;
        for (int k = 0; k < vivo.sucio.length; k++) if (vivo.sucio[k]) {
            int x0 = k % vivo.cols * L, y0 = k / vivo.cols * L;
            for (int y = y0; y < Math.min(H, y0 + L); y++) for (int x = x0, i = y * W + x0; x < Math.min(W, x0 + L); x++, i++) {
                int yo = vivo.id[i], b = 0;
                boolean mueve = yo >= fijos;
                if (x + 1 < W && (mueve || vivo.id[i + 1] >= fijos)) b = Math.max(b, borde(vivo, i, i + 1));
                if (x > 0 && (mueve || vivo.id[i - 1] >= fijos)) b = Math.max(b, borde(vivo, i, i - 1));
                if (y + 1 < H && (mueve || vivo.id[i + W] >= fijos)) b = Math.max(b, borde(vivo, i, i + W));
                if (y > 0 && (mueve || vivo.id[i - W] >= fijos)) b = Math.max(b, borde(vivo, i, i - W));
                if (!mueve) {
                    if (b == 2) px[i] = Lienzo.mix(px[i], ORILLA, .85);
                    continue;
                }
                int c = vivo.color[i];
                if (!vivo.luce[i]) {
                    double[] l = luces[yo >> 4];
                    lr = l[0];
                    lg = l[1];
                    lb = l[2];
                    if (noche < 1 && !ventanas.isEmpty()) {
                        mundo(x, y, vivo.z[i]);
                        if (asoleado(mx, my, mz, false)) {
                            lr += sol[0] * (1 - noche);
                            lg += sol[1] * (1 - noche);
                            lb += sol[2] * (1 - noche);
                        }
                    }
                    c = Math.min(255, (int) ((c >> 16 & 255) * lr)) << 16 | Math.min(255, (int) ((c >> 8 & 255) * lg)) << 8 | Math.min(255, (int) ((c & 255) * lb));
                }
                px[i] = b == 2 ? ORILLA : b == 1 ? Lienzo.mix(c, 0x160a14, .5) : c;
            }
        }
    }

    // ---------------------------------------------------------------- armar cosas

    /** Empieza un objeto con las medidas del lugar: sus cajas van en coordenadas del cuarto. */
    void obj() { obj(0, 0, 0, 0, 1); }

    void obj(double x, double y, double z, double giro, double esc) {
        g += 16;
        n = 0;
        v.cuerpo(OX, OY, x * lupa, y * lupa, z * lupa, giro, esc * lupa, g);
        if (v != q) {
            luz(x, y, z + 40, false, false);
            double a = lr, b = lg, c = lb;
            if (pulso > 0) {
                luz(x, y, z + 40, true, false);
                a += (lr - a) * pulso;
                b += (lg - b) * pulso;
                c += (lb - c) * pulso;
            }
            if (noche < 1 && asoleado(x, y, z + 40, false)) {       // el sol se pone pixel por pixel
                a -= sol[0] * (1 - noche);
                b -= sol[1] * (1 - noche);
                c -= sol[2] * (1 - noche);
            }
            double[] l = luces[g >> 4];
            l[0] = a;
            l[1] = b;
            l[2] = c;
        }
    }

    /** El grupo del objeto que se dibuja ahora. */
    int grupo() { return g / 16; }

    /** Otra parte del mismo objeto. */
    void parte() { v.parte(g + ++n % 16); }

    /** Lo que ocupa en el piso: estorba el paso y hace sombra. */
    void huella(double x0, double y0, double x1, double y1, double h) {
        cajas.add(new double[]{x0, y0, x1, y1, h});
        if (h < 6) return;
        for (int j = 0; j < rens; j++) for (int i = 0; i < cols; i++) {
            double x = i * 8 + 4, y = j * 8 + 4;
            if (x > x0 - 9 && x < x1 + 9 && y > y0 - 9 && y < y1 + 9) tapado[j * cols + i] = true;
        }
    }

    static int oscuro(int c, double f) { return Lienzo.mix(c, 0x1c0c20, f); }
    static int claro(int c, double f) { return Lienzo.mix(c, 0xffffff, f); }

    void caja(double x0, double y0, double z0, double x1, double y1, double z1, int c) { v.caja(x0, y0, z0, x1, y1, z1, c, c, null); }
    void caja(double x0, double y0, double z0, double x1, double y1, double z1, int c, int tapa) { v.caja(x0, y0, z0, x1, y1, z1, c, tapa, null); }
    void caja(double x0, double y0, double z0, double x1, double y1, double z1, Volumen.Tela f) { v.caja(x0, y0, z0, x1, y1, z1, 0, 0, f); }

    /** Un mueble de una caja, con su huella. */
    void mueble(double x0, double y0, double z0, double x1, double y1, double z1, int c, int tapa) {
        obj();
        caja(x0, y0, z0, x1, y1, z1, c, tapa);
        if (z0 < 30) huella(x0, y0, x1, y1, z1);
    }

    /** Un dibujo plano: u de izquierda a derecha y v de arriba a abajo, de 0 a 1; -1 es transparente. */
    interface Dibujo { int color(double u, double v); }

    static final int IZQ = 0, DER = 1;

    /** Cuelga un dibujo en la pared: a es donde empieza, medido desde la esquina del fondo. */
    void cuelga(int pared, double a, double z, double ancho, double al, double grueso, int canto, final Dibujo d) {
        obj();
        pega(pared, a, z, ancho, al, 0, grueso, canto, d);
    }

    void pega(final int pared, double a, double z, double ancho, double al, double desde, double grueso, final int canto, final Dibujo d) {
        boolean p = v.plano;
        v.plano = true;
        Volumen.Tela f = (x, y, h) -> {
            double frente = pared == IZQ ? x : y;
            if (frente < .999) return oscuro(canto, h > .999 ? 0 : .3);
            int c = d.color(pared == IZQ ? 1 - y : x, 1 - h);
            return c < 0 ? -1 : pared == IZQ && !v.brilla ? oscuro(c, .14) : c;
        };
        if (pared == IZQ) v.caja(desde, a, z, desde + grueso, a + ancho, z + al, canto, canto, f);
        else v.caja(a, desde, z, a + ancho, desde + grueso, z + al, canto, canto, f);
        v.plano = p;
    }

    /** Piso y dos paredes del fondo. Cada dibujo recibe medidas reales: a desde la esquina y z desde el piso. */
    void cuarto(final Dibujo suelo, final Dibujo izq, final Dibujo der, final int remate) {
        v.plano = true;
        g += 16;
        v.cuerpo(OX, OY, 0, 0, 0, 0, 1, g);
        v.caja(0, 0, -16, LX, LY, 0, 0, 0, (x, y, z) -> {
            if (z > .9999) return suelo.color(x * LX, y * LY);
            double a = x > .9999 ? y * LY : x * LX;
            return z > .8 && alto > 0 ? oscuro(remate, x > .9999 ? .4 : .2) : canto(a, z * 16 - 16, x > .9999);
        });
        if (alto <= 0) {
            v.plano = false;
            return;
        }
        g += 16;
        v.cuerpo(OX, OY, 0, 0, 0, 0, 1, g);
        v.caja(-9, -9, -16, 0, LY, alto, 0, 0, (x, y, z) -> {
            if (x < .9999) return z > .9999 ? claro(remate, .12) : oscuro(remate, .1);
            double a = y * (LY + 9) - 9, h = z * (alto + 16) - 16;
            int c = izq.color(a, h);
            return c < 0 ? -1 : oscuro(c, .14);
        });
        g += 16;
        v.cuerpo(OX, OY, 0, 0, 0, 0, 1, g);
        v.caja(-9, -9, -16, LX, 0, alto, 0, 0, (x, y, z) -> {
            if (y < .9999) return z > .9999 ? claro(remate, .12) : oscuro(remate, .34);
            double a = x * (LX + 9) - 9, h = z * (alto + 16) - 16;
            for (int i = 0; i < espejos.size(); i++) {
                double[] e = espejos.get(i);
                if (a > e[0] && a < e[1] && h > e[2] && h < e[3]) return -1;
            }
            return der.color(a, h);
        });
        v.plano = false;
    }

    /** Un espejo en la pared derecha que de veras refleja a la gente. Se pone antes que el cuarto. */
    void espejo(double x0, double x1, double z0, double z1) { espejos.add(new double[]{x0, x1, z0, z1}); }

    /** El marco y el fondo de los espejos; va despues del cuarto. */
    void marcos(final int marco, final Dibujo suelo, final int pared) {
        for (final double[] e : espejos) {
            v.plano = true;
            obj();
            caja(e[0] - 100, -92, -1, e[1], -9, 0, (x, y, z) -> Lienzo.mix(suelo.color(Math.max(0, e[0] - 100 + x * (e[1] - e[0] + 100)), 92 - y * 83), 0xa8c8dc, .45));
            caja(e[0] - 100, -96, -1, e[1] - 70, -92, 56, (x, y, z) -> Lienzo.mix(Lienzo.mix(pared, 0xa8c8dc, .5), 0xe8f4fa, (((x + z * .55) * 6) % 1 + 1) % 1 < .12 ? .4 : 0));
            v.plano = false;
            obj();
            caja(e[0] - 3, -2, e[2] - 3, e[1] + 3, 2, e[2], marco);
            caja(e[0] - 3, -2, e[3], e[1] + 3, 2, e[3] + 3, marco);
            caja(e[0] - 3, -2, e[2], e[0], 2, e[3], marco);
            caja(e[1], -2, e[2], e[1] + 3, 2, e[3], marco);
        }
    }

    /** Ventana con cielo de verdad; vidrios es cuantas hojas tiene a lo ancho. */
    void ventana(final int pared, final double a, final double z, final double ancho, final double al, final int marco, final int vidrios) {
        ventanas.add(new double[]{pared, a, a + ancho, z, z + al, vidrios});
        cuelga(pared, a, z, ancho, al, 1.2, marco, (u, w) -> {
            double x = u * vidrios % 1, y = w * 2 % 1;
            if (x * ancho / vidrios < 2 || (1 - x) * ancho / vidrios < 2 || y * al / 2 < 1.6 || (1 - y) * al / 2 < 1.6) return marco;
            return -1;
        });
        v.brilla = true;
        pega(pared, a, z, ancho, al, 0, .6, marco, (u, w) -> afuera(u * ancho, w * al, al));
        v.brilla = false;
        parte();
        if (pared == IZQ) caja(0, a - 3, z - 4, 5, a + ancho + 3, z, marco, claro(marco, .2));
        else caja(a - 3, 0, z - 4, a + ancho + 3, 5, z, marco, claro(marco, .2));
    }

    /** Lo que se ve por la ventana. */
    int afuera(double x, double y, double al) {
        double u = y / al;
        int b = (int) Math.floor(x / 15);
        double casas = .58 + .05 * (b * 7 % 5), e = x - b * 15;
        if (u > casas) {
            double f = (y - casas * al) % 9;
            boolean v = f > 3 && f < 7 && (e > 3 && e < 6.5 || e > 9 && e < 12.5);
            int c = b % 3 == 0 ? 0xa8c0cc : b % 3 == 1 ? 0xb8ccd4 : 0x98b4c4;
            return Lienzo.mix(v ? 0xd4e6ec : c, v && (b * 5 + (int) ((y - casas * al) / 9) * 3 + (e > 8 ? 1 : 0)) % 4 == 0 ? 0xffd880 : b % 2 == 0 ? 0x20264e : 0x282e5c, noche);
        }
        double n1 = Math.hypot((x % 62 - 20) / 2.2, y - al * .3), n2 = Math.hypot((x % 62 - 29) / 1.6, y - al * .24);
        int d = Math.min(n1, n2) < 5.5 ? 0xf8fcff : Lienzo.mix(0x7cc0ee, 0xc8e8f6, Math.floor(u * 7) / 7);
        int o = ((int) (x / 2) * 37 + (int) (y / 2) * 91) % 61 == 0 ? 0xe8ecff : Lienzo.mix(0x141c48, 0x38447e, Math.floor(u * 7) / 7);
        return Lienzo.mix(d, o, noche);
    }

    /** Puerta abierta en la pared, por donde entra y sale la gente. */
    void puerta(final int pared, final double a, final int marco, final int adentro) {
        cuelga(pared, a - 27, 0, 54, 112, 1.5, marco, (u, w) -> {
            if (u < .1 || u > .9 || w < .05) return marco;
            return w > .97 ? claro(marco, .25) : Lienzo.mix(adentro, 0x100810, .15 + .5 * Math.abs(u - .4));
        });
        if (pared == IZQ) {
            entra[0] = 22;
            entra[1] = sale[1] = a;
            sale[0] = -22;
        } else {
            entra[1] = 22;
            entra[0] = sale[0] = a;
            sale[1] = -22;
        }
    }

    private static final String LETRAS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789$.:!&-' ";
    private static final String[] TRAZO = {"25755", "65656", "34443", "65556", "74647", "74644", "34553", "55755", "72227", "11152", "55655", "44447", "57755", "65555", "25552", "65644",
            "25531", "65655", "34216", "72222", "55557", "55552", "55775", "55255", "55222", "71247", "25552", "26227", "61247", "61216", "55711", "74616", "34652", "71222", "25252", "25316",
            "36263", "00002", "02020", "22202", "25253", "00700", "22000", "00000"};

    /** Si el texto pinta en la columna x y el renglon y de una rejilla de letras de 3 por 5 con un espacio. */
    static boolean letra(String s, double x, double y) {
        int c = (int) Math.floor(x), f = (int) Math.floor(y);
        if (c < 0 || f < 0 || f > 4 || c % 4 == 3 || c / 4 >= s.length()) return false;
        int k = LETRAS.indexOf(s.charAt(c / 4));
        return k >= 0 && (TRAZO[k].charAt(f) - '0' >> 2 - c % 4 & 1) == 1;
    }

    private static final String GORDAS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789$!*'- ";
    private static final String[] TRAZOS = {"EHHVHHH", "UHHUHHU", "EHGGGHE", "UHHHHHU", "VGGUGGV", "VGGUGGG", "EHGNHHF", "HHHVHHH", "E44444E", "72222IC", "HIKOKIH", "GGGGGGV", "HRLLHHH", "HPLJHHH", "EHHHHHE", "UHHUGGG",
            "EHHHLID", "UHHUKIH", "FGGE11U", "V444444", "HHHHHHE", "HHHHHA4", "HHHLLRH", "HHA4AHH", "HHA4444", "V1248GV", "EHJLPHE", "4C4444E", "EH1248V", "V2421HE", "26AIV22", "VGU11HE", "68GUHHE", "V124888", "EHHEHHE",
            "EHHF12C", "4FKE5U4", "4444004", "AVVVE40", "4480000", "000V000", "0000000"};

    /** Como letra, pero de 5 por 7: se lee bien de lejos. */
    static boolean rotulo(String s, double x, double y) {
        int c = (int) Math.floor(x), f = (int) Math.floor(y);
        if (c < 0 || f < 0 || f > 6 || c % 6 == 5 || c / 6 >= s.length()) return false;
        int k = GORDAS.indexOf(s.charAt(c / 6));
        return k >= 0 && (Character.digit(TRAZOS[k].charAt(f), 32) >> 4 - c % 6 & 1) == 1;
    }

    /** Letrero que brilla: mide de alto 7 puntos de tam y de ancho 6 por letra. */
    void neon(int pared, double a, double z, final double tam, final String s, final int c, int cuando) {
        final double ancho = s.length() * 6 - 1;
        obj();
        v.brilla = true;
        pega(pared, a, z, ancho * tam, 7 * tam, 2, 1.2, oscuro(c, .3), (u, w) -> rotulo(s, u * ancho, w * 7) ? claro(c, .5) : -1);
        v.brilla = false;
        double m = a + ancho * tam / 2, h = z + tam * 3.5;
        for (int i = 0; i < 3; i++) {
            double k = a + ancho * tam * (.2 + .3 * i);
            halo(pared == IZQ ? 2 : k, pared == IZQ ? k : 2, h, c, ancho * tam * .26 + 12, .2, cuando);
        }
        foco(pared == IZQ ? 16 : m, pared == IZQ ? m : 16, h, c, ancho * tam * .7 + 50, .5, cuando);
    }

    /** Letrero de caja de luz, para las paredes claras: letras prendidas sobre una placa oscura. */
    void placa(int pared, double a, double z, final double tam, final String s, final int fondo, final int marco, final int c) {
        final double n = s.length() * 6 - 1, an = n * tam + 14, al = 7 * tam + 12;
        obj();
        v.brilla = true;
        pega(pared, a, z, an, al, 0, 4, oscuro(marco, .3), (u, w) -> {
            double x = u * an, y = w * al;
            return x < 2 || y < 2 || x > an - 2 || y > al - 2 ? marco : rotulo(s, (x - 7) / tam, (y - 6) / tam) ? c : fondo;
        });
        v.brilla = false;
        foco(pared == IZQ ? 22 : a + an / 2, pared == IZQ ? a + an / 2 : 22, z, c, an * .7 + 40, .55, DE_NOCHE);
        for (int i = 0; i < 3; i++) halo(pared == IZQ ? 4 : a + an * (.2 + .3 * i), pared == IZQ ? a + an * (.2 + .3 * i) : 4, z + al / 2, c, an * .26, .16, DE_NOCHE);
    }

    /** Cuadro o cartel con marco. */
    void cuadro(int pared, double a, double z, final double ancho, final double al, final int marco, final Dibujo d) {
        cuelga(pared, a, z, ancho, al, 2.4, marco, (u, w) -> u * ancho < 2 || (1 - u) * ancho < 2 || w * al < 2 || (1 - w) * al < 2 ? marco : d.color(u, w));
    }

    /** Dibujo de letras: cada renglon es una fila de cuadritos y cada letra un color de la paleta. */
    static Dibujo cuadritos(final String paleta, final int[] colores, final String... filas) {
        return (u, w) -> {
            String f = filas[Math.min(filas.length - 1, (int) (w * filas.length))];
            int k = paleta.indexOf(f.charAt(Math.min(f.length() - 1, (int) (u * f.length()))));
            return k < 0 ? -1 : colores[k];
        };
    }

    void tapete(double x0, double y0, double x1, double y1, final Dibujo d) {
        v.plano = true;
        obj();
        caja(x0, y0, 0, x1, y1, .8, (x, y, z) -> d.color(x, y));
        v.plano = false;
    }

    /** Estorba el paso pero no hace sombra. */
    void estorba(double x0, double y0, double x1, double y1) {
        cajas.add(new double[]{x0, y0, x1, y1, 0});
        huella(x0, y0, x1, y1, 7);
        cajas.remove(cajas.size() - 1);
        cajas.remove(cajas.size() - 1);
    }

    /** Un foquito de una serie. */
    void foquito(double x, double y, double z, int c, boolean brilloso) {
        obj(x, y, z, 0, 1);
        v.brilla = noche > 0;
        v.bola(0, 0, 0, 2.1, v.brilla ? claro(c, .35) : claro(c, .2));
        v.brilla = false;
        if (brilloso) halo(x, y, z, c, 20, .32, DE_NOCHE);
    }

    /** Arbol con copa de bolas de hojas. */
    void arbol(double x, double y, double e, int hoja, int fruto) {
        obj(x, y, 0, 0, e);
        v.tubo(new double[]{0, 0, 0}, new double[]{1, 0, 40}, 6, 4.5, 0x7a5634);
        v.tubo(new double[]{0, 0, 26}, new double[]{-10, 8, 44}, 3, 2.4, 0x7a5634);
        v.tubo(new double[]{0, 0, 26}, new double[]{9, -9, 46}, 3, 2.4, 0x7a5634);
        parte();
        for (int i = 0; i < 26; i++) {
            double a = i * 2.4, k = Math.sqrt((i + .5) / 26), h = 62 + 26 * Math.cos(k * 2.9) + i * 7 % 5;
            double l = 27 * Math.sin(Math.min(PI * .8, k * 2.9 + .25));
            int c = i % 4 == 0 ? claro(hoja, .16) : i % 4 == 1 ? oscuro(hoja, .1) : i % 4 == 2 ? Lienzo.mix(hoja, 0xd8e860, .22) : hoja;
            v.bola(Math.cos(a) * l, Math.sin(a) * l, h, 10.5 + i * 5 % 4, c);
            if (fruto >= 0 && i % 3 == 0) v.bola(Math.cos(a) * l * 1.35, Math.sin(a) * l * 1.35, h + 3, 2.4, fruto);
        }
        huella(x - 8 * e, y - 8 * e, x + 8 * e, y + 8 * e, 60);
    }

    void farol(double x, double y, double h, int c) {
        obj(x, y, 0, 0, 1);
        v.cilindro(0, 0, 0, 5, 6, 4, c, claro(c, .15));
        v.cilindro(0, 0, 5, h, 1.8, 1.5, c, c);
        parte();
        v.brilla = noche > 0;
        v.elipse(0, 0, h + 6, 5.5, 5.5, 7, v.brilla ? 0xffe8b0 : 0xf4f0e0);
        v.brilla = false;
        v.cilindro(0, 0, h + 11, h + 15, 6.5, 1, c, c);
        foco(x, y, h, 0xffc070, 150, .8, DE_NOCHE);
        halo(x, y, h + 6, 0xffc878, 36, .5, DE_NOCHE);
        huella(x - 5, y - 5, x + 5, y + 5, 30);
    }

    void silla(double x, double y, double giro, int c, int pata) {
        obj(x, y, 0, giro, 1);
        for (int i = 0; i < 4; i++) {
            double a = i < 2 ? -12 : 9, b = i % 2 == 0 ? -12 : 9;
            caja(a, b, 0, a + 3, b + 3, 14, pata);
        }
        parte();
        caja(-13, -13, 13, 13, 13, 16.5, c, claro(c, .14));
        parte();
        caja(-15, -13, 16, -11.5, 13, 42, c, claro(c, .2));
        huella(x - 15, y - 15, x + 15, y + 15, 26);
    }

    void banquito(double x, double y, double h, int c) {
        obj(x, y, 0, 0, 1);
        v.cilindro(0, 0, 0, 2, 9, 8, 0x8a8c98, 0xa8aab4);
        v.cilindro(0, 0, 2, h - 4, 1.8, 1.8, 0xb8bcc8, 0xb8bcc8);
        parte();
        v.cilindro(0, 0, h - 4, h, 10, 10.5, c, claro(c, .18));
        huella(x - 9, y - 9, x + 9, y + 9, h);
    }

    void mesa(double x, double y, double rad, double h, int c, int pata) {
        obj(x, y, 0, 0, 1);
        v.cilindro(0, 0, 0, 2.5, rad * .5, rad * .45, pata, claro(pata, .15));
        v.cilindro(0, 0, 2.5, h - 3, 2.8, 2.8, pata, pata);
        parte();
        v.cilindro(0, 0, h - 3, h, rad, rad, oscuro(c, .15), c);
        huella(x - rad * .8, y - rad * .8, x + rad * .8, y + rad * .8, h);
    }

    void sillon(double x0, double y0, double x1, double y1, boolean haciaX, int c) {
        int l = claro(c, .12), cojin = claro(c, .2);
        obj();
        caja(x0, y0, 0, x1, y1, 9, oscuro(c, .3));
        parte();
        if (haciaX) {
            caja(x0, y0, 8, x0 + 11, y1, 40, c, l);
            parte();
            caja(x0 + 10, y0, 8, x1, y0 + 9, 25, c, l);
            caja(x0 + 10, y1 - 9, 8, x1, y1, 25, c, l);
            double m = (y0 + y1) / 2;
            parte();
            caja(x0 + 11, y0 + 9, 8, x1 - 1, m - .5, 17, c, cojin);
            parte();
            caja(x0 + 11, m + .5, 8, x1 - 1, y1 - 9, 17, c, cojin);
        } else {
            caja(x0, y0, 8, x1, y0 + 11, 40, c, l);
            parte();
            caja(x0, y0 + 10, 8, x0 + 9, y1, 25, c, l);
            caja(x1 - 9, y0 + 10, 8, x1, y1, 25, c, l);
            double m = (x0 + x1) / 2;
            parte();
            caja(x0 + 9, y0 + 11, 8, m - .5, y1 - 1, 17, c, cojin);
            parte();
            caja(m + .5, y0 + 11, 8, x1 - 9, y1 - 1, 17, c, cojin);
        }
        huella(x0, y0, x1, y1, 30);
    }

    static final int HELECHO = 0, CACTUS = 1, PALMA = 2, FLORES = 3, MONSTERA = 4;

    void planta(double x, double y, double z, int cual, double e, int maceta) {
        obj(x, y, z, 0, e);
        v.cilindro(0, 0, 0, 13, 6.5, 9, maceta, 0x4a3024);
        v.cilindro(0, 0, 11, 14, 9.6, 9.6, claro(maceta, .12), 0x4a3024);
        parte();
        int v1 = 0x3f9a4c, v2 = 0x67bf58, v3 = 0x2c7a44;
        if (cual == CACTUS) {
            v.tubo(new double[]{0, 0, 14}, new double[]{0, 0, 42}, 5.5, 5, v1);
            v.tubo(new double[]{0, 4, 26}, new double[]{0, 12, 28}, 2.8, 2.8, v1);
            v.tubo(new double[]{0, 12, 28}, new double[]{0, 12, 38}, 2.8, 2.6, v2);
            v.bola(0, 0, 47, 2.4, 0xff6a9a);
        } else if (cual == PALMA || cual == HELECHO || cual == MONSTERA) {
            int k = cual == PALMA ? 9 : 13;
            double largo = cual == PALMA ? 24 : 15, sube = cual == PALMA ? 30 : 14;
            if (cual == PALMA) v.tubo(new double[]{0, 0, 12}, new double[]{0, 0, 30}, 2, 1.6, 0x7a5634);
            for (int i = 0; i < k; i++) {
                double a = i * 2.4, l = largo * (.7 + i % 3 * .18), b = sube * (.7 + i % 4 * .14), h = cual == PALMA ? 28 : 14;
                double[] m = {Math.cos(a) * l * .55, Math.sin(a) * l * .55, h + b}, f = {Math.cos(a) * l, Math.sin(a) * l, h + b * (cual == PALMA ? .55 : .7)};
                int c = i % 3 == 0 ? v1 : i % 3 == 1 ? v2 : v3;
                v.tubo(new double[]{0, 0, h}, m, 1, 2, c);
                v.tubo(m, f, cual == MONSTERA ? 4 : 2.3, .7, c);
            }
        } else for (int i = 0; i < 15; i++) {
            double a = i * 2.4, l = 2 + i % 5 * 2;
            v.bola(Math.cos(a) * l, Math.sin(a) * l, 17 + i * 7 % 9, 3, i % 3 == 0 ? 0xff7ab0 : i % 3 == 1 ? 0xffd050 : v1);
        }
        if (z < 20) huella(x - 8 * e, y - 8 * e, x + 8 * e, y + 8 * e, 26);
    }

    /** Lampara que cuelga del techo. */
    void colgante(double x, double y, double z, int pantalla, int luz, double radio, int cuando) {
        obj(x, y, z, 0, 1);
        v.tubo(new double[]{0, 0, 10}, new double[]{0, 0, alto + 24 - z}, .7, .7, 0x2a2430);
        v.cilindro(0, 0, 0, 12, 13, 4, pantalla, pantalla);
        parte();
        v.brilla = cuando == SIEMPRE || noche > 0;
        v.bola(0, 0, 0, 4.5, v.brilla ? claro(luz, .5) : 0xe8e0d0);
        v.brilla = false;
        foco(x, y, z - 6, luz, radio, .75, cuando);
        halo(x, y, z - 2, luz, 30, .45, cuando);
    }

    /** Botellas o botes en fila, de colores. */
    void botes(double x0, double y, double z, double x1, double paso, double rad, double h, int... c) {
        int i = 0;
        for (double x = x0; x <= x1; x += paso, i++) {
            if (i % 14 == 0) obj();
            else parte();
            int k = c[(i * 5 + i / 3) % c.length];
            v.cilindro(x, y, z, z + h * (.8 + i % 3 * .15), rad, rad, k, claro(k, .3));
            v.cilindro(x, y, z + h * (.8 + i % 3 * .15), z + h * (1.05 + i % 3 * .15), rad * .5, rad * .5, oscuro(k, .3), claro(k, .5));
        }
    }

    // ---------------------------------------------------------------- la gente, haciendo algo

    static double suave(double a, double b, double x) { return Mundo.suave(a, b, x); }
    double onda(double hz, double fase) { return Math.sin((t * hz + fase) * 2 * PI); }
    double ciclo(double cada, double fase) { double a = t / cada + fase; return a - Math.floor(a); }

    private static void mano(Persona p, int s, double x, double y, double z, double f) {
        p.manos[s][0] += (x - p.manos[s][0]) * f;
        p.manos[s][1] += (y - p.manos[s][1]) * f;
        p.manos[s][2] += (z - p.manos[s][2]) * f;
    }

    private double tumba;

    /** La velocidad de la caminadora y de la bici. */
    static final double TROTE = 2.6;

    private void dibuja(Ser s) {
        Persona p = s.p;
        p.reposo();
        p.cerrados = ciclo(3.3, s.fase) < .035;
        p.cadera -= .5 * (.5 + .5 * onda(.4, s.fase));
        double x = s.x, y = s.y, z = 0, giro = s.giro, f = 0;
        tumba = 0;
        s.oculto = false;
        Puesto u = s.en;
        if (s.via != null) {
            p.camina(s.andado / E, 1);
            if (s.cosa != 0) {
                p.objeto = s.cosa;
                mano(p, 0, 10, -6, 28, 1);
            }
        } else {
            double e = t - s.desde;
            f = suave(0, .55, e) * (1 - suave(s.hasta - .55, s.hasta, t));
            x += (u.x - x) * f;
            y += (u.y - y) * f;
            z = u.z * f;
            giro = gira(s.giro, u.giro, PI * suave(0, .4, e));
            posa(s, p, u.que, e, f);
        }
        double ve = t - s.saluda;
        if (ve > 0 && ve < 2.4 && tumba < 1) {
            double k = suave(0, .25, ve) * (1 - suave(2.1, 2.4, ve));
            mano(p, 1, 5, 15 + 3 * Math.sin(ve * 12), 49, k);
            p.sonrie = true;
            if (f < .5 || u.que != DUERME) p.cabezaGiro = Math.max(-.9, Math.min(.9, gira(giro, PI / 4, PI) - giro)) * k;
        }
        if (u == null && s.via == null) f = 0;
        if (s.oculto || alto < 60 && Math.min(x, y) < -3) return;
        if (u != null && s.via == null && u.que == COLUMPIO) {
            double b = .5 * onda(.42, s.fase) * f, c = Math.cos(u.giro), h = Math.sin(u.giro);
            x += Math.sin(b) * 70 * c;
            y += Math.sin(b) * 70 * h;
            z += (1 - Math.cos(b)) * 70;
        }
        obj(x, y, z, giro, E);
        if (tumba > 0) v.acuesta(tumba);
        boolean au = p.audifonos;
        int so = p.sombrero, pr = p.prenda, ro = p.ropa, fa = p.falda, de = p.delantal, pl = p.playera, bu = p.bufanda;
        if (u != null && u.que == TINA && f > .5) {          // en traje de bano
            p.audifonos = false;
            p.prenda = Persona.TIRANTES;
            p.ropa = p.mujer ? 0xff5a8c : Aspecto.PIELES[p.piel][0];
            p.falda = p.delantal = p.playera = p.bufanda = -1;
        }
        if (tumba > 1 && u.que == DUERME) {
            p.audifonos = false;
            p.sombrero = 0;
        }
        p.dibuja(v, g);
        p.audifonos = au;
        p.sombrero = so;
        p.prenda = pr;
        p.ropa = ro;
        p.falda = fa;
        p.delantal = de;
        p.playera = pl;
        p.bufanda = bu;
        if (z < 12 && tumba < 1) sombras.add(new double[]{x, y, 17, .34});
        s.sx = OX + (x - y) * D;
        s.sy = OY + (x + y) * D * SEN - (z + (tumba > 1 ? 24 : (p.cadera + 42) * E)) * COS;
        if (s.via == null && f > .6) utileria(s, p, u, x, y, z, giro);
        for (double[] m : espejos) if (y > 0 && y < 80 && x > m[0] - y - 20 && x < m[1] + 20) {
            obj(x, -y, z, -giro, E);
            double[] l = luces[g >> 4];
            l[0] = l[0] * .82 + .03;
            l[1] = l[1] * .86 + .05;
            l[2] = l[2] * .9 + .08;
            p.dibuja(v, g);
        }
    }

    private void posa(Ser s, Persona p, int que, double e, double f) {
        double a = s.fase, seno = .5 + .5 * Math.sin(t * 3 + a), c;
        switch (que) {
            case SIENTA:
            case TELE:
            case REVISTA:
            case COME:
            case COMPU:
            case PELI:
            case CORTADO:
                p.sentado(f);
                if (f < .9) break;
                p.cabezaGiro = .22 * onda(.07, a);
                if (que == TELE) {
                    p.sonrie = ciclo(7, a) > .7;
                    p.habla = p.sonrie && ciclo(.35, a) < .5;
                    if (ciclo(11, a) < .3) {
                        p.objeto = Persona.PALOMITAS;
                        mano(p, 0, 11, -3, 28, 1);
                        mano(p, 1, 12.5, 2, 28 + 13 * seno, 1);
                    }
                } else if (que == REVISTA) {
                    p.objeto = Persona.LIBRO;
                    mano(p, 0, 12, -5, 31, 1);
                    mano(p, 1, 12, 6, 31, 1);
                    p.cabezaBaja = .9;
                } else if (que == COME) {
                    c = ciclo(4.2, a);
                    double m = suave(.1, .25, c) * (1 - suave(.45, .6, c));
                    p.objeto = comida;
                    mano(p, 0, 13, -5 + 2.5 * m, 29 + 14 * m, 1);
                    p.habla = m > .9 || c > .45 && c < .9 && ciclo(.4, a) < .5;
                    p.cabezaBaja = 1.2 * m;
                    p.sonrie = c > .9;
                } else if (que == COMPU) {
                    mano(p, 0, 14, -5, 29 + Math.max(0, Math.sin(t * 19)), 1);
                    mano(p, 1, 14, 5, 29 + Math.max(0, Math.cos(t * 17)), 1);
                    p.cabezaBaja = .6;
                    p.sonrie = ciclo(9, a) > .8;
                } else if (que == PELI) {
                    c = ciclo(4.6, a);
                    double m = suave(.3, .42, c) * (1 - suave(.55, .7, c));
                    p.objeto = s.piensaPalomitas() ? Persona.PALOMITAS : 0;
                    mano(p, 0, 11, -4, 28, 1);
                    mano(p, 1, 12.5, 2, 28 + 13 * m, 1);
                    p.cabezaGiro = ciclo(13, a) > .86 ? .8 : 0;
                    p.cabezaBaja = -.4;
                } else if (que == CORTADO) {
                    p.cabezaGiro = .12 * onda(.2, a);
                    p.sonrie = ciclo(6, a) > .6;
                }
                break;
            case PLATICA:
            case BRINDA: {
                boolean habla = ciclo(5, a) < .5;
                p.habla = habla && ciclo(.38, a) < .5;
                p.sonrie = !habla;
                p.cabezaGiro = .3 * onda(.13, a);
                if (habla) mano(p, 1, 9 + 2 * onda(.9, a), 9, 29 + 4 * onda(1.2, a), f);
                if (que == BRINDA) {
                    c = ciclo(5.5, a + .3);
                    double m = suave(.5, .6, c) * (1 - suave(.75, .85, c));
                    p.objeto = bebida;
                    mano(p, 0, 11, -6 + 4 * m, 28 + 13 * m, f);
                    if (m > .5) p.habla = p.sonrie = false;
                }
                break;
            }
            case CELULAR:
                p.objeto = Persona.CELULAR;
                mano(p, 0, 11, -4, 33, f);
                mano(p, 1, 10, 4 + Math.sin(t * 9), 32, f);
                p.cabezaBaja = 1.1;
                p.sonrie = ciclo(6, a) > .7;
                break;
            case COCINA:
            case ASA:
                c = ciclo(6, a);
                p.objeto = Persona.ESPATULA;
                mano(p, 0, 13 + 2 * Math.cos(t * 5), -4 + 2 * Math.sin(t * 5), 34 + (c > .8 ? 5 * Math.abs(Math.sin(t * 8)) : 0), f);
                mano(p, 1, 10, 7, 30, f);
                p.cabezaBaja = .9;
                p.sonrie = c > .6;
                break;
            case DUERME:
                tumba = PI / 2 * f;
                p.cerrados = f > .5;
                mano(p, 0, 6, -5, 27, f);
                mano(p, 1, 6, 5, 27, f);
                p.cabezaGiro = .25 * (ciclo(23, a) > .5 ? 1 : -1);
                break;
            case CORRE:
                p.camina(t * 27 * TROTE, 1.35);
                p.cadera += 1.6 * Math.abs(Math.sin(t * TROTE * 2 * PI));
                c = Math.sin(t * TROTE * 2 * PI);
                mano(p, 0, 7 + 5 * c, -10, 29, f);
                mano(p, 1, 7 - 5 * c, 10, 29, f);
                p.habla = ciclo(.8, a) < .4;
                break;
            case TROTA:
                p.camina(t * 27 * TROTE, 1.35);
                break;
            case PESAS:
                c = .5 - .5 * Math.cos(t * 3 + a);
                mano(p, 0, 8, -9 + 2 * c, 18 + 18 * c, f);
                mano(p, 1, 8, 9 - 2 * c, 18 + 18 * (1 - c), f);
                p.objeto = Persona.PESA;
                p.cerrados |= c > .9;
                break;
            case PRESS:
                tumba = PI / 2 * f;
                c = .5 - .5 * Math.cos(t * 2.3);
                for (int i = 0; i < 2; i++) {
                    mano(p, i, 9 + 9 * c, i == 0 ? -12 : 12, 33, f);
                    p.pies[i][0] = -9 * f;
                    p.pies[i][1] = i == 0 ? -8 : 8;
                    p.pies[i][2] = 6 * f;
                }
                p.cerrados |= c < .25;
                p.habla = c > .8;
                break;
            case BOXEA: {
                double k = ciclo(.55, a);
                int i = ciclo(1.1, a) < .5 ? 0 : 1;
                double m = suave(0, .18, k) * (1 - suave(.25, .6, k));
                mano(p, 0, 10, -5, 37, f);
                mano(p, 1, 11, 5, 37, f);
                mano(p, i, 17, i == 0 ? -2 : 2, 39, f * m);
                p.inclina = 2 + 1.5 * m;
                p.pies[0][0] = -4 * f;
                p.pies[1][0] = 4 * f;
                p.cadera += .8 * Math.abs(Math.sin(t * 6));
                break;
            }
            case BICI: {
                double k = t * TROTE * 4;
                p.cadera += 8 * f;
                p.avance = -3 * f;
                p.inclina = 4 * f;
                for (int i = 0; i < 2; i++) {
                    p.pies[i][0] = (4 + 4 * Math.cos(k + i * PI)) * f;
                    p.pies[i][1] = i == 0 ? -4.5 : 4.5;
                    p.pies[i][2] = (7 + 4 * Math.sin(k + i * PI)) * f;
                    mano(p, i, 15, i == 0 ? -6 : 6, 27, f);
                }
                p.habla = ciclo(.9, a) < .4;
                break;
            }
            case YOGA:
                c = ciclo(13, a);
                if (c < .5) {
                    double m = suave(0, .08, c) * (1 - suave(.42, .5, c)) * f;
                    p.pies[1][0] = 2 * m;
                    p.pies[1][1] = 4 + 1 * m;
                    p.pies[1][2] = 9 * m;
                    mano(p, 0, 3, -2, 47, m);
                    mano(p, 1, 3, 2, 47, m);
                } else {
                    double m = suave(.5, .58, c) * (1 - suave(.92, 1, c)) * f;
                    p.pies[0][0] = -9 * m;
                    p.pies[1][0] = 9 * m;
                    p.cadera -= 3 * m;
                    mano(p, 0, -10, -8, 33, m);
                    mano(p, 1, 12, 8, 33, m);
                }
                p.cerrados = true;
                p.sonrie = true;
                break;
            case PIDE:
                mano(p, 0, 11, -5 + Math.sin(t * 6), 31 + Math.sin(t * 7), f);
                p.habla = ciclo(.36, a) < .5;
                p.cabezaBaja = ciclo(.5, 0) < .5 ? 0 : .7;
                break;
            case ATIENDE: {
                boolean hay = false;
                for (Puesto u : puestos) if (u.que == PIDE && u.quien != null && u.quien.via == null) hay = true;
                mano(p, 0, 11, -7, 32 + (hay ? 1.5 * Math.sin(t * 9) : 0), 1);
                mano(p, 1, 11, 7, 31, 1);
                p.habla = hay && ciclo(.42, 0) < .45;
                p.sonrie = !p.habla;
                p.cabezaGiro = hay ? 0 : .5 * onda(.11, a);
                break;
            }
            case TAQUEA:
                c = ciclo(7, a);
                p.objeto = Persona.CUCHILLO;
                if (c < .7) {
                    mano(p, 0, 12, 7 + 1.5 * Math.sin(t * 8), 34 + 6 * Math.sin(t * 8), 1);
                    mano(p, 1, 11, 12, 28, 1);
                    p.cabezaGiro = .35;
                } else {
                    mano(p, 0, 12, -6, 31, 1);
                    mano(p, 1, 13, 5, 33 + 7 * Math.sin((c - .7) / .3 * PI), 1);
                    p.sonrie = true;
                }
                break;
            case AMASA:
                c = ciclo(6, a);
                if (c < .4) {
                    double k = Math.sin(t * 7);
                    mano(p, 0, 15 + 2 * k, -5, 33 - k, 1);
                    mano(p, 1, 15 - 2 * k, 5, 33 + k, 1);
                    p.cabezaBaja = .9;
                    p.cadera -= Math.abs(k) * .8;
                } else {
                    double k = (c - .4) / .6 * 2 % 1, m = 4 * k * (1 - k);
                    mano(p, 0, 10, -8, 45 - 6 * m, 1);
                    mano(p, 1, 10, 8, 45 - 6 * m, 1);
                    p.cabezaBaja = -1.2 * m;
                    p.sonrie = true;
                }
                break;
            case CORTA:
                boolean silla = false;
                for (Puesto o : puestos) if (o.que == CORTADO && Math.abs(o.x - s.en.x) < 5 && o.quien != null && o.quien.via == null) silla = true;
                if (!silla) {          // sin nadie en la silla: afila sus tijeras y ve quien llega
                    p.objeto = Persona.TIJERAS;
                    mano(p, 0, 11, -4, 29 + Math.sin(t * 6), 1);
                    mano(p, 1, 11, 5, 29, 1);
                    p.cabezaGiro = .5 * onda(.09, a);
                    p.sonrie = true;
                    break;
                }
                p.objeto = Persona.TIJERAS;
                mano(p, 0, 12, -7 + 3 * onda(.17, a), 43 + 2 * onda(.23, a) + .7 * Math.sin(t * 16), 1);
                mano(p, 1, 12, 7 - 3 * onda(.13, a), 42 + 2 * onda(.19, a), 1);
                p.cabezaBaja = .6;
                p.cabezaGiro = .25 * onda(.1, a);
                p.habla = ciclo(8, a) < .4 && ciclo(.4, a) < .5;
                p.sonrie = !p.habla;
                break;
            case MIRA:
                c = ciclo(4, a);
                mano(p, 0, 14, -5 + 9 * Math.sin(c * 2 * PI), 36 + 3 * Math.sin(c * 4 * PI), f);
                mano(p, 1, 9, 8, 27, f);
                p.cabezaGiro = .35 * Math.sin(c * 2 * PI);
                p.sonrie = c > .6;
                break;
            case ESPEJO:
                c = ciclo(6, a);
                s.giro = s.en.giro + .7 * Math.sin(c * 2 * PI) * f;
                mano(p, 0, 0, -12, 24, f);
                mano(p, 1, c < .5 ? 2 : 6, 12, c < .5 ? 24 : 40, f);
                p.sonrie = true;
                break;
            case PROBADOR:
                s.oculto = f > .97;
                break;
            case BAILA: {
                double k = (t + a) * 7, b = Math.sin(k), m = Math.abs(Math.cos(k));
                int estilo = (int) (a * 3 + Math.floor(t / 6)) % 3;
                p.cadera -= 1.6 * m * f;
                p.cabezaGiro = .25 * b;
                p.sonrie = true;
                p.cabezaBaja = .8 * m;
                if (estilo == 0) {
                    mano(p, 0, 6, -13, 30 + 11 * b, f);
                    mano(p, 1, 6, 13, 30 - 11 * b, f);
                } else if (estilo == 1) {
                    mano(p, 0, 4, -13, 45 + 4 * m, f);
                    mano(p, 1, 4, 13, 45 + 4 * m, f);
                } else {
                    mano(p, 0, 11, -6 + 4 * b, 31 + 3 * m, f);
                    mano(p, 1, 11, 6 + 4 * b, 31 + 3 * m, f);
                    p.avance = 1.5 * b;
                }
                p.pies[b > 0 ? 0 : 1][2] = 2.6 * Math.abs(b) * f;
                break;
            }
            case DJ: {
                double m = Math.abs(Math.cos(t * 7)), k = ciclo(9, a);
                p.audifonos = true;
                mano(p, 0, 13 + 2 * Math.sin(t * 9), -7, 33, 1);
                mano(p, 1, k > .7 ? 4 : 13, k > .7 ? 12 : 7, k > .7 ? 47 + 3 * m : 33, 1);
                p.cabezaBaja = 1.6 * m;
                p.cadera -= m;
                p.sonrie = true;
                break;
            }
            case AGARRADO:
                mano(p, 0, 2, -9, 49, f);
                p.avance = 1.2 * onda(.5, 0);
                p.objeto = 0;
                if (ciclo(12, a) < .6) mano(p, 1, 10, 4, 32, f);
                p.cabezaGiro = .5 * onda(.06, a);
                break;
            case NIEVE:
                c = ciclo(3.4, a);
                p.objeto = Persona.NIEVE;
                mano(p, 0, 11, -5 + 2 * Math.sin(c * PI), 30 + 8 * Math.sin(c * PI), f);
                p.sonrie = c > .6;
                break;
            case PATOS:
                c = ciclo(3.2, a);
                mano(p, 0, 9 + 8 * suave(.5, .6, c) * (1 - suave(.7, .8, c)), -7, 27 + 9 * suave(.35, .5, c) * (1 - suave(.55, .7, c)), f);
                p.sonrie = true;
                p.cabezaBaja = .8;
                break;
            case PERRO:
                p.cadera = 19.5 - 6 * f;
                p.inclina = 3 * f;
                mano(p, 0, 15, -3 + 2 * Math.sin(t * 7), 21, f);
                mano(p, 1, 8, 8, 22, f);
                p.pies[1][0] = -5 * f;
                p.pies[0][0] = 5 * f;
                p.cabezaBaja = 1.2;
                p.sonrie = true;
                break;
            case ENTRENA:
                p.objeto = Persona.TABLA;
                mano(p, 0, 10, -6, 30, 1);
                c = ciclo(4, a);
                mano(p, 1, c < .5 ? 13 : 9, 8, c < .5 ? 38 + 3 * Math.sin(t * 9) : 30, 1);
                p.habla = c < .5 && ciclo(.35, 0) < .5;
                p.cabezaGiro = .4 * onda(.08, a);
                break;
            case COLUMPIO: {
                double b = onda(.42, a);
                p.sentado(f);
                for (int i = 0; i < 2; i++) {
                    mano(p, i, 4, i == 0 ? -9 : 9, 37, f);
                    p.pies[i][0] = (9 + 7 * b) * f;
                    p.pies[i][2] = (5 + 3 * b) * f;
                }
                p.sonrie = true;
                break;
            }
            case TOCA:
                mano(p, 0, 10, -2 + .5 * Math.sin(t * 13 + a), 26 + 2 * Math.sin(t * 13 + a), 1);
                mano(p, 1, 9, 15 + 1.5 * onda(.4, a), 32, 1);
                p.cabezaGiro = .25 * Math.sin(t * 1.7 + a);
                p.cadera -= Math.abs(Math.sin(t * 3.2));
                p.sonrie = true;
                p.habla = ciclo(9, a) < .6 && ciclo(.7, a) < .6;
                break;
            case BILLAR:
                if (tirando(s)) {
                    double u = t % 6, k = u < 3.6 ? 2.4 * Math.sin(u * 5) : u < 3.8 ? 6 : u < 4.6 ? 5 : 2;
                    mano(p, 0, -1 + k, -8, 27, 1);
                    mano(p, 1, 14, 2, 27, 1);
                    p.inclina = 3.4;
                    p.cadera -= 2;
                    p.cabezaBaja = .6;
                    p.sonrie = u > 4.4;
                } else {
                    mano(p, 0, 8, -9, 32, f);
                    mano(p, 1, 3, 10, 19, f);
                    p.cabezaGiro = .4 * onda(.14, a);
                    p.habla = ciclo(5, a) < .3 && ciclo(.4, a) < .5;
                    p.sonrie = ciclo(7, a) > .5;
                }
                break;
            case COCTEL: {
                c = ciclo(8, a);
                double m = c < .55 ? 1 : 0, k = Math.sin(t * 21) * m;
                mano(p, 0, 9, -5 + k, 36 + 4 * k + 3 * m, 1);
                mano(p, 1, 9, 2 + k, 34 + 4 * k + 3 * m, 1);
                if (m == 0) {
                    mano(p, 0, 13, -6, 36 + 2 * Math.sin(c * 20), 1);
                    mano(p, 1, 12, 7, 31, 1);
                }
                p.cabezaGiro = .35 * onda(.13, a);
                p.sonrie = true;
                break;
            }
            case HOJEA:
                p.objeto = Persona.LIBRO;
                mano(p, 0, 11, -5, 33, f);
                mano(p, 1, 11, 6, 33, f);
                p.cabezaBaja = .9;
                p.sonrie = ciclo(8, a) > .7;
                break;
            case JUEGA:
                mano(p, 0, 12, -6 + Math.sin(t * 11), 31, f);
                mano(p, 1, 12, 6, 31 + Math.max(0, Math.sin(t * 17)), f);
                p.cabezaBaja = .4;
                p.avance = .6 * Math.sin(t * 3) * f;
                p.sonrie = ciclo(5, a) > .5;
                break;
            case PIANO:
                p.sentado(f);
                if (f < .9) break;
                mano(p, 0, 14, -7 + 3 * onda(.3, a), 30 + Math.max(0, Math.sin(t * 9)), 1);
                mano(p, 1, 14, 7 + 3 * onda(.23, a), 30 + Math.max(0, Math.cos(t * 7)), 1);
                p.cabezaBaja = .5 + .5 * Math.sin(t * 2);
                p.cabezaGiro = .15 * Math.sin(t);
                p.cerrados |= ciclo(7, a) > .7;
                p.sonrie = true;
                break;
            case TINA:
                p.sentado(f);
                mano(p, 0, 1, -13, 31, f);
                mano(p, 1, 1, 13, 31, f);
                p.cabezaBaja = -.5 * f;
                p.cerrados |= ciclo(14, a) < .5;
                p.sonrie = true;
                break;
            case HAMACA:
                tumba = 1.28 * f;
                p.cerrados = f > .5 && ciclo(40, a) < .7;
                mano(p, 0, -4, -7, 50, f);
                mano(p, 1, 6, 5, 28, f);
                p.pies[0][0] = 3 * f;
                p.sonrie = true;
                break;
            case CANTA: {
                double b = Math.sin(t * 3.5 + a);
                mano(p, 0, 9.5, -3, 42, f);
                mano(p, 1, 6, 15 + 2 * b, 30 + 10 * suave(.5, .7, ciclo(8, a)) + 3 * b, f);
                p.cadera -= 1.2 * Math.abs(b);
                p.cabezaGiro = .3 * onda(.16, a);
                p.cabezaBaja = -.5;
                p.cerrados = ciclo(8, a) > .6;
                p.habla = ciclo(.8, a) < .6;
                break;
            }
            case BATERIA: {
                p.sentado(f);
                if (f < .9) break;
                double b = Math.sin(t * 9), golpe = Math.sin(t * 18);
                mano(p, 0, 12, -9 + 3 * Math.sin(t * 2.2), 33 + 5 * Math.max(0, b), 1);
                mano(p, 1, 12, 7 + 5 * Math.sin(t * 1.3), 33 + 4 * Math.max(0, golpe), 1);
                p.cabezaBaja = .5 * Math.abs(b);
                p.sonrie = true;
                break;
            }
            case ADMIRA:
                c = ciclo(7, a);
                mano(p, 0, c < .5 ? 9 : 2, c < .5 ? -2 : -11, c < .5 ? 33 : 24, f);
                mano(p, 1, c < .5 ? 9 : 2, c < .5 ? 2 : 11, c < .5 ? 33 : 24, f);
                p.cabezaBaja = -.8;
                p.cabezaGiro = .25 * onda(.15, a);
                p.sonrie = true;
                p.habla = c > .6 && c < .75;
                break;
            default:
                p.cabezaGiro = .4 * onda(.09, a);
        }
    }

    /** Lo que se come y se toma en este lugar. */
    int comida = Persona.PIZZA, bebida = Persona.VASO;

    /** Guitarras de rock en vez de acusticas. */
    boolean electrica;

    /** En el billar tira uno a la vez. */
    private boolean tirando(Ser s) {
        int n = 0, yo = 0;
        for (Ser o : gente) if (o.en != null && o.en.que == BILLAR && o.via == null) {
            if (o == s) yo = n;
            n++;
        }
        return n > 0 && (int) (t / 6) % n == yo && t % 6 > 1.2;
    }

    private void utileria(Ser s, Persona p, Puesto u, double x, double y, double z, double giro) {
        if (u.que == PRESS) {
            obj(x, y, z, giro, E);
            v.acuesta(tumba);
            double h = p.manos[0][0], k = 33;
            v.tubo(new double[]{h, -25, k}, new double[]{h, 25, k}, .9, .9, 0xc8ccd8);
            for (int l = -1; l <= 1; l += 2) for (int i = 0; i < 2; i++) v.elipse(h, l * (19 + i * 3.4), k, 8 - i * 2, 1.6, 8 - i * 2, i == 0 ? 0xc83c44 : 0x2a2a34);
        } else if (u.que == TOCA) {
            obj(x, y, z, giro, E);
            int m = s.cosa == 0 ? 0xc87838 : s.cosa;
            if (electrica) {
                m = s.cosa == 0 ? ((int) (s.fase * 9) & 1) == 0 ? 0xe83050 : 0x38b8e8 : s.cosa;
                v.lustre = .5;
                v.elipse(10, -3, 23, 2, 6.4, 5, m);
                v.tubo(new double[]{10, 1, 26}, new double[]{9.6, 6.5, 31}, 2.2, 1.2, m);
                v.tubo(new double[]{10, 2, 22}, new double[]{10, 8, 24}, 2.2, 1.2, m);
                v.lustre = 0;
                caja(11.6, -5, 21.6, 12.4, 1.5, 24.4, 0xf8f4ee);
                v.tubo(new double[]{11.4, 2, 25.4}, new double[]{9.5, 20, 34}, 1, .8, 0xe8b870);
                caja(8.6, 19, 33, 10.4, 25, 36, m);
                return;
            }
            v.elipse(10, -2, 24, 3, 6.6, 5.6, m);
            v.elipse(10, 4.5, 26.5, 2.8, 4.6, 4.2, claro(m, .1));
            v.bola(12.6, 1, 25, 1.7, 0x3a2018);
            v.tubo(new double[]{10.5, 7, 28}, new double[]{9.5, 20, 34}, 1.2, 1, 0x5a3420);
            v.elipse(9.5, 21.5, 34.8, 1.2, 2.4, 2, 0x3a2018);
        } else if (u.que == COCTEL && ciclo(8, s.fase) < .55) {
            obj(x, y, z, giro, E);
            double[] h = p.manos[0], k = p.manos[1];
            v.tubo(new double[]{h[0] + 2, (h[1] + k[1]) / 2, h[2] - 5}, new double[]{h[0] + 2, (h[1] + k[1]) / 2, h[2] + 4}, 2.4, 1.8, 0xd8dce8);
        } else if (u.que == BOXEA) {
            obj(x, y, z, giro, E);
            for (int i = 0; i < 2; i++) v.bola(p.manos[i][0] + .8, p.manos[i][1], p.manos[i][2], 4.2, 0xd83844);
        } else if (u.que == CORTADO) {
            obj(x, y, z, giro, E);
            v.elipse(4, 0, 22, 12.5, 12, 13, 0xf0f2f8, (a, b, c) -> c < -.55 ? -1 : Math.abs(b * 7 - Math.rint(b * 7)) < .16 ? 0xb8c4dc : 0xf0f2f8);
        } else if (u.que == COME && (comida == Persona.PIZZA || comida == Persona.TACO)) {
            obj(x, y, 33, giro, 1);
            v.cilindro(25, 0, 0, 1, 7, 8, 0xe8dcd0, 0xf8f2ea);
            if (comida == Persona.TACO) for (int i = 0; i < 2; i++) v.elipse(25, -3 + i * 5, 2.4, 4.6, 1.8, 2.6, 0xf0c468);
            else
            Persona.rebanada(v, 20, 0, 1);
        } else if (u.que == TINA || u.que == HAMACA) {
            return;
        } else if (u.que == CANTA) {
            obj(x, y, z, giro, E);
            double[] h = p.manos[0];
            v.tubo(new double[]{h[0], h[1], h[2] - 3}, new double[]{h[0] - 1, h[1] + 1, h[2] + 4}, .9, 1.1, 0x23212b);
            v.bola(h[0] - 1.2, h[1] + 1.2, h[2] + 5.6, 2, 0xc8ccd8);
        } else if (u.que == BILLAR) {
            obj(x, y, z, giro, E);
            double[] h = p.manos[0], k = p.manos[1];
            if (tirando(s)) v.tubo(new double[]{h[0] - 7, h[1] - 1, h[2] + 1.5}, new double[]{k[0] + 13, k[1] - 1.5, k[2] + 1.6}, 1, .6, 0xe0b070);
            else {
                v.tubo(new double[]{h[0] + 1, h[1], 0}, new double[]{h[0] + 1, h[1], 24}, 1.2, 1, 0x4a2c34);
                v.tubo(new double[]{h[0] + 1, h[1], 24}, new double[]{h[0] + 1, h[1], 54}, .9, .6, 0xe0b070);
            }
        } else if (u.que == BATERIA) {
            obj(x, y, z, giro, E);
            for (int i = 0; i < 2; i++) v.tubo(p.manos[i], new double[]{p.manos[i][0] + 10, p.manos[i][1] * .7, p.manos[i][2] - 1}, .6, .5, 0xe8c080);
        } else if (u.que == AMASA) {
            obj(x, y, z, giro, E);
            double c = ciclo(6, s.fase), k = (c - .4) / .6 * 2 % 1;
            if (c < .4) v.elipse(19, 0, 30.5, 5 + 8 * c, 7 + 8 * c, 3 - 3 * c, 0xfbe6c0);
            else v.elipse(12, 0, 47 + 110 * k * (1 - k), 10, 10, 1.3, 0xfbe6c0, (a, b, h) -> Math.hypot(a, b) > .82 ? 0xfff4dc : 0xfbe6c0);
        } else if (u.que == DUERME) {
            obj(x, y, z, giro, E);
            v.acuesta(tumba);
            final int c = cobija;
            v.elipse(-1.5, 0, 13, 7.6 + .6 * onda(.25, 0), 15.5, 21, c, (a, b, h) -> h > .86 ? 0xf6f0ee : ((int) Math.floor(b * 4 + 9) + (int) Math.floor(h * 5 + 9)) % 2 == 0 ? c : claro(c, .2));
        }
    }

    int cobija = 0x4a7ac8;

    // ---------------------------------------------------------------- encima

    final double sx(double x, double y) { return OX + (x - y) * D; }
    final double sy(double x, double y, double z) { return OY + (x + y) * D * SEN - z * COS; }

    void punto(double x, double y, int c, double a) {
        int i = (int) y * W + (int) x;
        if (x >= 0 && y >= 0 && x < W && y < H) px[i] = a >= 1 ? c : Lienzo.mix(px[i], c, a);
    }

    void disco(double cx, double cy, double rad, int c, double a) {
        for (int y = (int) (cy - rad); y <= cy + rad; y++) for (int x = (int) (cx - rad); x <= cx + rad; x++)
            if ((x + .5 - cx) * (x + .5 - cx) + (y + .5 - cy) * (y + .5 - cy) < rad * rad) punto(x, y, c, a);
    }

    void humo(double x, double y, double z, int cuantos, double sube, int c, double f) {
        for (int i = 0; i < cuantos; i++) {
            double u = ciclo(2.6, i / (double) cuantos + x * .13);
            disco(sx(x, y) + 3 * Math.sin(u * 7 + i) * u, sy(x, y, z) - u * sube, 1.5 + 4 * u, c, f * (1 - u) * Math.min(1, u * 6));
        }
    }

    private static final String[][] GLOBO = {{".rr.rr.", "rrrrrrr", "rrrrrrr", ".rrrrr.", "..rrr..", "...r..."},
            {"zzzz", "..z.", ".z..", "zzzz"}, {"..nn", "..n.", "..n.", "nnn.", "nnn."}};

    /** Dibujito arriba de alguien: 0 corazon, 1 sueno, 2 nota. */
    void icono(int cual, double x, double y, int c, double a) {
        String[] f = GLOBO[cual];
        for (int j = 0; j < f.length; j++) for (int i = 0; i < f[j].length(); i++) if (f[j].charAt(i) != '.') {
            punto(x + i + 1, y + j + 1, ORILLA, a * .5);
            punto(x + i, y + j, c, a);
        }
    }

    void globo(Ser s, int cual) { icono(cual, s.sx - 3, s.sy - 12 + 2 * Math.sin(t * 5), 0xff5a78, 1); }

    void notas(double x, double y, double z, int c) {
        for (int i = 0; i < 2; i++) {
            double u = ciclo(3, i * .5);
            icono(2, sx(x, y) + 10 * Math.sin(u * 5 + i * 3) + i * 12 - 6, sy(x, y, z) - u * 34, c, Math.min(1, 3 * (1 - u)));
        }
    }

    /** Un haz de luz de (x0, y0) a (x1, y1) en la pantalla, que se abre de a0 a a1 de ancho. */
    void haz(double x0, double y0, double x1, double y1, double a0, double a1, int c, double f) {
        int cr = c >> 16 & 255, cg = c >> 8 & 255, cb = c & 255;
        double l = Math.hypot(x1 - x0, y1 - y0), ux = (x1 - x0) / l, uy = (y1 - y0) / l, m = Math.max(a0, a1);
        for (int y = Math.max(0, (int) (Math.min(y0, y1) - m)); y <= Math.min(H - 1, Math.max(y0, y1) + m); y++) for (int x = Math.max(0, (int) (Math.min(x0, x1) - m)); x <= Math.min(W - 1, Math.max(x0, x1) + m); x++) {
            double dx = x + .5 - x0, dy = y + .5 - y0, u = (dx * ux + dy * uy) / l;
            if (u < 0 || u > 1) continue;
            double w = Math.abs(dy * ux - dx * uy) / (a0 + (a1 - a0) * u);
            if (w > 1) continue;
            int k = (int) ((1 - w) * (1 - .75 * u) * f * 20 + BAYER[(y & 3) << 2 | x & 3] / 16.), i = y * W + x, p = px[i];
            if (k > 0) px[i] = Math.min(255, (p >> 16 & 255) + cr * k / 20) << 16 | Math.min(255, (p >> 8 & 255) + cg * k / 20) << 8 | Math.min(255, (p & 255) + cb * k / 20);
        }
    }

    // ---------------------------------------------------------------- lo que se le pide

    /** Alguien saluda si se le toca. */
    void toca(double x, double y) {
        Ser m = null;
        double d = 40;
        for (Ser s : gente) {
            double e = Math.hypot(s.sx - x, s.sy + 30 - y);
            if (e < d && !s.oculto) {
                d = e;
                m = s;
            }
        }
        if (m != null) m.saluda = t;
    }

    // ---------------------------------------------------------------- animales

    /** Perro o gato parado, caminando, sentado o dormido. */
    void mascota(double x, double y, double z, double giro, double anda, int modo, int c, boolean gato, double e) {
        obj(x, y, z, giro, e);
        int o = oscuro(c, .25), b = claro(c, .45);
        double alza = modo == 2 ? -6.5 : 0, respira = .3 * onda(.35, x);
        if (modo < 2) for (int i = 0; i < 4; i++) {
            double l = i % 2 == 0 ? -1 : 1, fx = i < 2 ? 7 : -7, k = modo == 1 ? 4 * Math.sin(anda * .35 + (i == 0 || i == 3 ? 0 : PI)) : 0;
            v.tubo(new double[]{fx, l * 3.2, 9}, new double[]{fx + k, l * 3.2, 1.6 + Math.max(0, k * .3)}, 2.2, 1.9, i % 3 == 0 ? c : o);
        }
        parte();
        v.elipse(0, 0, 11 + alza + respira, 10.5, 5.6, 5.4, c, (a, d, h) -> h < -.45 ? b : gato && Math.sin(a * 13) > .55 && h > -.1 ? o : c);
        double w = Math.sin(t * (modo == 2 ? 1 : 11)) * (modo == 2 ? .5 : 3);
        v.tubo(new double[]{-9, 0, 12 + alza}, new double[]{gato ? -14 : -13, w, (gato ? 24 : 19) + alza * (gato ? 2.3 : 1.7)}, 1.8, 1.4, o);
        parte();
        double hx = modo == 2 ? 11 : 12, hz = (modo == 2 ? 7 : 19) + .5 * respira;
        v.elipse(hx, 0, hz, 6.6, 6.6, 6.2, c, (a, d, h) -> {
            double m = Math.abs(d);
            if (a > .3 && m > .2 && m < .46 && h > (modo == 2 ? 0 : -.05) && h < (modo == 2 ? .1 : .3)) return 0x1a1016;
            return a > .55 && h < -.05 ? b : c;
        });
        v.elipse(hx + 5.4, 0, hz - 1.6, gato ? 1.8 : 3, 2.6, 2.1, b);
        v.bola(hx + (gato ? 7 : 8), 0, hz - .9, 1.1, gato ? 0xe07a88 : 0x1a1016);
        parte();
        for (int l = -1; l <= 1; l += 2) {
            if (gato) v.tubo(new double[]{hx - 1, l * 3.8, hz + 4}, new double[]{hx - 1, l * 4.6, hz + 8.4}, 2.1, .5, o);
            else v.elipse(hx - 1.5, l * 6, hz + .8, 2.2, 1.7, 4.4, o);
        }
    }
}
