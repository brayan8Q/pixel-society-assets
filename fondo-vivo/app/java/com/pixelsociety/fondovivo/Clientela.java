package com.pixelsociety.fondovivo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * La gente de la cafeteria: quien llega, por donde camina, que pide y donde se sienta.
 *
 * Nada esta ensayado. Cada quien se planea completo justo antes de asomarse por la esquina: se prueban varias maneras de
 * hacer lo suyo (ritmo, silla, cuanto se queda) y gana la que menos se encima con los planes de los demas. Ya con plan, donde
 * anda en cualquier segundo sale de una cuenta.
 */
final class Clientela {
    static final double E = 1.4, V = 78, PI = Math.PI;
    /** Horas en que abren y cierran. */
    static final double ABRE = 6.5, CIERRA = 24;

    // ---------------------------------------------------------------- lugares y rutas

    /** Centro de cada mesa. Las sillas van atras, para que se vean las caras. */
    static final double[][] MESAS = {{62, 205}, {92, 335}, {196, 296}, {300, 366}, {340, 112}};
    /** La mesa de los cumpleanos: la de hasta adelante, para que nadie tape el pastel. */
    static final int FIESTERA = 3;
    static final double[] BANCO = {-16, 128}, BICI = {568, 338};
    private static final double[] CAJA = {226, 62}, RECOGE = {56, 60}, ENTRA = {468, 268}, LLEGA = {511, 262}, SALE = {468, 308},
            FUERA = {537, 304}, MESERA = {22, 110}, CHAROLA = {12, 66};
    private static final double SILLA = 35, FILA = 46, ACERA = 524, LEJOS = 140;

    static double sx(int m, int s) { return MESAS[m][0] - (s == 0 ? SILLA : 0); }
    static double sy(int m, int s) { return MESAS[m][1] - (s == 0 ? 0 : SILLA); }

    private static double entre(double a, double b, double f) { return a + (b - a) * f; }
    private static double suave(double a, double b, double x) { return Mundo.suave(a, b, x); }

    /** Busca camino esquivando mesas, sillas, barra y jardineras. */
    private static final class Ruta {
        static final int P = 6, NX = 150, NY = 150, X0 = -130, Y0 = -130;
        final boolean[] libre = new boolean[NX * NY];

        Ruta() {
            for (int j = 0; j < NY; j++) for (int i = 0; i < NX; i++) libre[j * NX + i] = pasa(X0 + i * P, Y0 + j * P);
        }

        static boolean pasa(double x, double y) {
            if (x > 548 || y > 548) return false;
            if (x > 500 || y > 500) return Math.hypot(x - 492, y - 196) > 22;       // banqueta
            if (x > 440 && y > 244 && y < 332) return true;                         // entrada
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
                @Override
                public int compare(double[] x, double[] y) { return Double.compare(x[0], y[0]); }
            });
            g[a] = 0;
            de[a] = -1;
            q.add(new double[]{0, a});
            while (!q.isEmpty()) {
                int k = (int) q.poll()[1];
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
            List<double[]> l = new ArrayList<double[]>();
            l.add(new double[]{bx, by});
            if (g[b] < 1e8) for (int k = b; k >= 0; k = de[k]) l.add(0, new double[]{X0 + k % NX * P, Y0 + k / NX * P});
            l.add(0, new double[]{ax, ay});
            // estira el camino: quita las vueltas que no hacen falta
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

    private final Ruta ruta = new Ruta();
    private final Map<String, double[][]> caminos = new HashMap<String, double[][]>();

    private double[][] camino(double ax, double ay, double bx, double by) {
        String k = (int) ax + "," + (int) ay + "," + (int) bx + "," + (int) by;
        double[][] via = caminos.get(k);
        if (via == null) caminos.put(k, via = ruta.ve(ax, ay, bx, by));
        return via;
    }

    private static double mide(double[][] via) {
        double l = 0;
        for (int i = 1; i < via.length; i++) l += Math.hypot(via[i][0] - via[i - 1][0], via[i][1] - via[i - 1][1]);
        return l;
    }

    // ---------------------------------------------------------------- pasos

    static final int CAMINA = 0, ESPERA = 1, PIDE = 2, RECIBE = 3, SENTADO = 4, SIRVE = 5, COBRA = 6, PREPARA = 7, TOMA = 8, TOCA = 9, APLAUDE = 10, MONTA = 11;
    static final int LAP = 1, LIBRO = 2, PLATICA = 3;
    static final int CAFE = 1, PAN = 2, PASTEL = 3, AMOR = 4, SUSTO = 5;

    static final class Paso {
        int tipo, cosa, modo, pide, mesa, lado;
        double dura, x0, y0, x1, y1, giro, servido, largo, v = V;
        double[][] via;
    }

    static final class Donde {
        Paso p;
        double e, x, y, andado, vel;
    }

    final class Actor {
        final Persona p = new Persona();
        final List<Paso> pasos = new ArrayList<Paso>();
        double t0, x, y, total, v = V, andadoAntes;
        /** Numero propio de cada quien, para que no parpadeen ni platiquen al mismo tiempo. */
        final double fase = azar.nextDouble() * 20;
        int cosa, perro, paraguas, grupo;
        boolean nino, directo, guitarra, bici, periodico, globos;
        /** Cuando le tocaron. */
        double saluda = -99;
        /** Su figura ya dibujada. */
        Volumen.Calca calca;
        private double giro;
        private boolean conGiro;
        /** Por donde va a andar, cada 1/5 de segundo desde el numero mk. */
        private float[] mx, my;
        private int mk;

        Actor(double t0, double x, double y) {
            this.t0 = t0;
            this.x = x;
            this.y = y;
            grupo = ++grupos;
            actores.add(this);
        }

        /** Segundo en que termina lo que lleva planeado. */
        double fin() { return t0 + total; }

        Paso ultimo() { return pasos.get(pasos.size() - 1); }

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

        private Actor ve(double nx, double ny) {
            double[][] via = directo ? new double[][]{{x, y}, {nx, ny}} : camino(x, y, nx, ny);
            double l = mide(via);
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

        private Actor ve(double[] a) { return ve(a[0], a[1]); }

        /** Lo mismo, pero en la bici y por la calle. */
        private Actor rueda(double nx, double ny) {
            double antes = v;
            v = 150;
            directo = true;
            ve(nx, ny);
            directo = false;
            v = antes;
            ultimo().tipo = MONTA;
            return this;
        }

        private Actor espera(double d, double giro) {
            if (d > .02) pon(ESPERA, d, giro);
            return this;
        }

        private Actor hasta(double seg, double giro) { return espera(seg - fin(), giro); }

        /** Lo que esta haciendo al final de su plan lo deja de hacer en ese segundo. */
        private void corta(double seg) {
            Paso q = ultimo();
            double d = Math.max(.02, seg - (fin() - q.dura));
            total += d - q.dura;
            q.dura = d;
        }

        /** Entra, hace fila, pide y recoge. */
        private Actor pide(int que, boolean llevar) {
            if (x > 480) ve(LLEGA).ve(ENTRA);
            double y2 = CAJA[1] + FILA, y3 = y2 + FILA;
            if (filaLibre > fin() + 3.2) {
                ve(CAJA[0], y3);
                hasta(filaLibre, -PI / 2);
            }
            ve(CAJA[0], y2);
            hasta(Math.max(cajaLibre, baristaLibre - 2.4) - .5, -PI / 2);
            filaLibre = fin() + .35;
            ve(CAJA);
            double r = fin();
            pon(PIDE, 1.5, -PI / 2).pide = que;
            pedidos.add(new double[]{r, r + 1.5});
            cajaLibre = fin() + .5;
            double m = Math.max(r + 1, baristaLibre);
            if (m > brinco - 1.7 && m < brinco + 5.1) m = brinco + 5.1;       // anda correteando al gato
            cafes.add(new double[]{m});
            baristaLibre = m + 3.1;
            ve(RECOGE);
            hasta(m + 2.35, -PI / 2);
            pon(RECIBE, .6, -PI / 2);
            cosa = llevar ? Persona.VASO : Persona.TAZA;
            return this;
        }

        private Actor sienta(int mesa, int lado, double dura, int modo) {
            ve(MESAS[mesa][0] + (lado == 0 ? -31 : 34), MESAS[mesa][1] + (lado == 0 ? 34 : -31));
            Paso q = pon(SENTADO, dura, lado == 0 ? 0 : PI / 2);
            q.mesa = mesa;
            q.lado = lado;
            q.modo = modo;
            q.servido = .5;
            cosa = 0;
            usos.add(new double[]{mesa, lado, fin() - dura, fin()});
            return this;
        }

        /** Se queda sentado hasta ese segundo. */
        private void alarga(double seg) {
            corta(seg);
            Paso q = ultimo();
            for (double[] u : usos) if (u[0] == q.mesa && u[1] == q.lado && Math.abs(u[2] - fin() + q.dura) < .01) u[3] = fin();
        }

        /** lado: 1 se va por la derecha, -1 por la izquierda. */
        private Actor sal(int lado) {
            if (x < 460) ve(SALE);
            ve(FUERA);
            return lado > 0 ? ve(FUERA[0], LEJOS) : ve(FUERA[0], FUERA[0]).ve(140, FUERA[0]);
        }

        /** Hacia donde mira. Al caminar voltea poco a poco. */
        double mira(Donde d, double t, double dt) {
            double g = d.p.giro, e = t - t0;
            if (d.p.tipo == CAMINA || d.p.tipo == MONTA) {
                Donde q = donde(this, Math.max(0, e - .1)), r = donde(this, Math.min(total - 1e-4, e + .1));
                g = Math.hypot(r.x - q.x, r.y - q.y) > .4 ? Math.atan2(r.y - q.y, r.x - q.x) : giro;
            }
            if (!conGiro) giro = g;
            conGiro = true;
            double dif = g - giro;
            dif -= Math.round(dif / 2 / PI) * 2 * PI;
            giro += Math.max(-9 * dt, Math.min(9 * dt, dif * (1 - Math.exp(-14 * dt))));
            return giro;
        }

        private void muestrea(double desde) {
            int a = (int) Math.ceil(Math.max(t0, desde) * 5), b = (int) Math.floor(Math.min(fin(), Math.max(t0, desde) + 240) * 5);
            mk = a;
            mx = new float[Math.max(0, b - a + 1)];
            my = new float[mx.length];
            for (int k = 0; k < mx.length; k++) {
                Donde d = donde(this, Math.min(total - 1e-4, (a + k) / 5.0 - t0));
                mx[k] = (float) d.x;
                my[k] = (float) d.y;
            }
        }
    }

    /** Donde anda y que hace alguien a los e segundos de haber llegado. */
    Donde donde(Actor a, double e) {
        Donde d = new Donde();
        double t = a.t0 + e, antes = a.andadoAntes;
        int i = 0;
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
            d.vel = Math.max(0, Math.min(1, Math.min(e, p.dura - e) / k));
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
        } else if (p.tipo == SENTADO || p.tipo == TOCA) {
            double f = suave(.05, .6, e) * (1 - suave(p.dura - .6, p.dura - .05, e));
            d.x = entre(p.x0, p.tipo == TOCA ? BANCO[0] : sx(p.mesa, p.lado), f);
            d.y = entre(p.y0, p.tipo == TOCA ? BANCO[1] : sy(p.mesa, p.lado), f);
        } else if (p.tipo == PREPARA) {
            double r = robo(t), susto = suave(6.7, 7.5, r) - suave(9, 9.9, r);
            if (susto > 0) {
                d.x = entre(p.x0, 34, susto);
                d.andado += (p.x0 - 34) * (r < 8.2 ? susto : 2 - susto);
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

    // ---------------------------------------------------------------- el gato

    /** Cuando se levanta por el pan y cuando brinca a la barra: espera a que la barista se desocupe. */
    private double levanta = -999, brinco = -999;

    /** En que va el robo: 0 se levanta, 5.1 brinca a la barra, 6.5 agarra el pan, 9.7 llega a su tapete. Negativo si no hay. */
    double robo(double t) {
        double e = t - levanta;
        return e < 0 || e > 60 ? -1 : e < 4.8 ? e : t < brinco ? 4.8 : 5.1 + t - brinco;
    }

    /** Manda al gato por un pan, si no anda ya en eso. */
    boolean roba(double t) {
        if (!atendiendo() || t < brinco + 14) return false;
        levanta = t;
        brinco = Math.max(t + 5.1, baristaLibre + 1.7);
        baristaLibre = Math.max(baristaLibre, brinco - 1.7);
        return true;
    }

    // ---------------------------------------------------------------- quien esta

    final List<Actor> actores = new ArrayList<Actor>();
    /** Ordenes en la caja {empieza, acaba}, cafes {segundo en que los empieza la barista} y sillas ocupadas {mesa, lado, desde, hasta}. */
    final List<double[]> pedidos = new ArrayList<double[]>(), cafes = new ArrayList<double[]>();
    private final List<double[]> usos = new ArrayList<double[]>();
    private double cajaLibre, filaLibre, baristaLibre;
    Actor duenio, barista, mesera;
    private final Aspecto[] aspecto = {new Aspecto()};
    private int grupos;
    private final Random azar;

    private double ahora = -1e9, hora;
    private boolean llueve;
    private double proximo, proximoPaseo, proximaBici, proximoRobo;
    /** Cuando ponen el pastel en la mesa y cuando se van los festejados. */
    double fiesta = -999, finFiesta = -999;
    /** De cuando a cuando toca el guitarrista. */
    double tocaDesde = -999, tocaHasta = -999;

    Clientela(long semilla) {
        azar = new Random(semilla);
    }

    private boolean abierto() { return hora >= ABRE && hora < CIERRA; }

    /** Si ya esta alguien atendiendo la barra. */
    boolean atendiendo() { return duenio != null && ahora < duenio.fin(); }

    /** Las luces: se apagan cuando se va el ultimo. */
    boolean prendido() { return duenio != null; }

    void viste(Aspecto a) {
        aspecto[0] = a;
        if (duenio != null) vistete(duenio.p, a);
    }

    /** El de la caja es el personaje de la app. */
    static void vistete(Persona p, Aspecto a) {
        p.piel = a.piel;
        p.pelo = a.pelo ? Persona.COPETE : Persona.PELON;
        p.tinte = 0x2a1e20;
        p.barba = a.barba;
        p.lentes = a.lentes;
        p.audifonos = a.audifonos;
        p.ropa = a.base(0x6a62c0);
        p.pantalon = OSCURO;
        p.zapato = CREMA;
        p.delantal = 0x33283a;
    }

    /** Empieza de cero con el local ya en movimiento, como si llevara rato abierto. */
    void empieza(double t, double hora, boolean llueve) {
        actores.clear();
        pedidos.clear();
        cafes.clear();
        usos.clear();
        duenio = barista = mesera = null;
        levanta = brinco = fiesta = finFiesta = tocaDesde = tocaHasta = -999;
        ahora = t - 110;
        cajaLibre = filaLibre = baristaLibre = ahora;
        proximo = ahora;
        proximoPaseo = ahora + 80 + 20 * azar.nextDouble();
        proximaBici = ahora + 60 + 60 * azar.nextDouble();
        proximoRobo = t + 12 + 30 * azar.nextDouble();
        this.hora = hora;
        if (abierto()) personal(ahora - 20);
        pensando = -1;
        tanda = 6;
        for (double s = ahora; s < t; s += .5) avanza(s, hora, llueve);
        tanda = 1;
    }

    private void personal(double t) {
        duenio = new Actor(t, 350, -28);
        vistete(duenio.p, aspecto[0]);
        duenio.directo = true;
        duenio.ve(232, -28).pon(COBRA, 1e7, PI / 2);
        barista = new Actor(t, 350, -32);
        Persona p = ropa(barista, 3, Persona.CHONGO, NEGRO, CREMA, OSCURO, CREMA, true);
        p.delantal = 0x2c6a5c;
        p.lentes = true;
        barista.directo = true;
        barista.ve(94, -32).pon(PREPARA, 1e7, -PI / 2);
        mesera = new Actor(t, LLEGA[0], LEJOS);
        p = ropa(mesera, 4, Persona.COLETA, NEGRO, CREMA, OSCURO, CREMA, true);
        p.delantal = 0xb8483c;
        p.tela = 0xffc850;
        mesera.v = 92;
        mesera.ve(LLEGA).ve(ENTRA).ve(MESERA).pon(ESPERA, 1e7, PI / 4);
        mesera.muestrea(t);
        baristaLibre = Math.max(baristaLibre, barista.fin() - 1e7 + .5);
        cajaLibre = Math.max(cajaLibre, duenio.fin() - 1e7 + .5);
        proximo = Math.max(proximo, t + 1);
    }

    /** Planea lo que sigue. Se llama en cada cuadro. */
    void avanza(double t, double hora, boolean llueve) {
        ahora = t;
        this.hora = hora;
        this.llueve = llueve;
        for (int i = actores.size() - 1; i >= 0; i--) if (actores.get(i).fin() < t) {
            Actor a = actores.remove(i);
            if (a == duenio) duenio = null;
            if (a == barista) barista = null;
            if (a == mesera) mesera = null;
        }
        poda(usos, 3, 6);
        poda(cafes, 0, 6);
        while (pedidos.size() > 1 && pedidos.get(1)[1] < t) pedidos.remove(0);
        if (mesera != null) while (mesera.pasos.size() > 1 && mesera.t0 + mesera.pasos.get(0).dura < t - 1) {
            Paso q = mesera.pasos.remove(0);
            mesera.t0 += q.dura;
            mesera.total -= q.dura;
            mesera.andadoAntes += q.largo;
        }
        if (!abierto()) {
            cierra();
            return;
        }
        if (duenio == null && barista == null && mesera == null) personal(t);
        if (!atendiendo() || mesera == null || mesera.fin() < t + 1e6) return;
        double falta = (CIERRA - hora) * 3600;
        if (pensando < 0) {
            if (t >= proximo && falta > 90) piensa(escoge());
            else if (t >= proximoPaseo) piensa(hora > 7 && hora < 20.5 && azar.nextDouble() < (llueve ? .75 : .4) ? NINO : PERRO);
            else if (t >= proximaBici && hora > 8 && falta > 90) piensa(REPARTIDOR);
        }
        if (pensando >= 0) {
            int que = prueba();
            if (que != SIGUE) {
                boolean si = que == SALIO;
                if (pensando == PERRO || pensando == NINO) proximoPaseo = t + (si ? 16 + 26 * azar.nextDouble() : 2);
                else if (pensando == REPARTIDOR) proximaBici = t + (si ? 80 + 70 * azar.nextDouble() : 2);
                else proximo = t + (si ? cada() : .7 + azar.nextDouble());
                pensando = -1;
            }
        }
        if (t >= proximoRobo) {
            if (hora < 23) roba(t);
            proximoRobo = t + 90 + 90 * azar.nextDouble();
        }
    }

    private void poda(List<double[]> l, int cual, double rato) {
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i)[cual] < ahora - rato) l.remove(i);
    }

    /** Ya no entra nadie; cuando sale el ultimo cliente se van los de la casa. */
    private void cierra() {
        if (duenio == null || duenio.fin() < ahora + 1e6) return;        // ya se van
        for (Actor a : actores) {
            if (a == duenio || a == barista || a == mesera || a.perro > 0 || a.nino) continue;
            return;
        }
        if (mesera != null && mesera.fin() > ahora + 1e6) {
            mesera.corta(ahora + .1);
            mesera.sal(1);
        }
        barista.corta(Math.max(ahora + 1.5, baristaLibre));
        barista.ve(350, -32);
        duenio.corta(barista.fin() + 1);
        duenio.ve(350, -28);
    }

    // ---------------------------------------------------------------- planes

    private static final int LLEVAR = 0, SOLO = 1, PAREJA = 2, CITA = 3, FESTEJO = 4, REPARTIDOR = 5, PERRO = 6, NINO = 7, MUSICO = 8;

    /** Cada cuantos segundos llega alguien. */
    private double cada() {
        double lleno = hora < 7.3 ? .5 : hora < 10.5 ? 1 : hora < 13 ? .75 : hora < 16 ? .85 : hora < 21.5 ? 1 : hora < 23 ? .7 : .4;
        return (3.4 + 3.6 * azar.nextDouble()) / lleno;
    }

    private boolean vacia(int mesa, int lado) {
        for (double[] u : usos) if (u[0] == mesa && u[1] == lado && u[3] > ahora + 9) return false;
        return true;
    }

    private int escoge() {
        boolean tarde = hora > 17.5;
        if (hora > 18.7 && hora < 23 && ahora > tocaHasta + 50) return MUSICO;
        double x = azar.nextDouble();
        boolean hayMesa = vacia(1, 0) && vacia(1, 1) || vacia(2, 0) && vacia(2, 1) || vacia(3, 0) && vacia(3, 1);
        boolean haySilla = vacia(0, 0) || vacia(0, 1) || vacia(4, 0) || vacia(4, 1);
        if (hayMesa && x < .5) return hora > 16.5 && hora < 23 && vacia(FIESTERA, 0) && vacia(FIESTERA, 1) && ahora > finFiesta + 60 ? FESTEJO : PAREJA;
        if (tarde && vacia(0, 0) && vacia(0, 1) && x < .75) return CITA;
        return haySilla && x < .85 ? SOLO : LLEVAR;
    }

    /** Lo que se deshace si un plan no convence. */
    private final class Antes {
        final int a = actores.size(), p = pedidos.size(), c = cafes.size(), u = usos.size(), m = mesera.pasos.size(), cosa = mesera.cosa;
        final double caja = cajaLibre, fila = filaLibre, bar = baristaLibre, mt = mesera.total, mx = mesera.x, my = mesera.y, md = mesera.ultimo().dura,
                f = fiesta, ff = finFiesta, td = tocaDesde, th = tocaHasta;

        void vuelve() {
            recorta(actores, a);
            recorta(pedidos, p);
            recorta(cafes, c);
            recorta(usos, u);
            recorta(mesera.pasos, m);
            mesera.ultimo().dura = md;
            mesera.total = mt;
            mesera.x = mx;
            mesera.y = my;
            mesera.cosa = cosa;
            cajaLibre = caja;
            filaLibre = fila;
            baristaLibre = bar;
            fiesta = f;
            finFiesta = ff;
            tocaDesde = td;
            tocaHasta = th;
        }

        private void recorta(List<?> l, int n) { while (l.size() > n) l.remove(l.size() - 1); }
    }

    private static final int SIGUE = 0, SALIO = 1, NO_SALIO = 2;
    /** El plan que se esta pensando: quien, para cuando, cuantas pruebas le quedan, y la mejor hasta ahora. */
    private int pensando = -1, faltan;
    private double para, mejor;
    private long cual;
    /** Cuantas pruebas se hacen de una vez: una por cuadro, para que no se trabe. */
    private int tanda = 1;

    private void piensa(int tipo) {
        pensando = tipo;
        faltan = tipo == FESTEJO ? 50 : tipo == PAREJA || tipo == CITA ? 24 : 12;
        para = ahora + .3 + faltan * .05;
        mejor = 1e9;
    }

    /** Prueba otras maneras de hacer el plan; al final se queda con la que menos se encima, si alguna sale bien. */
    private int prueba() {
        Antes antes = new Antes();
        for (int i = 0; i < tanda && faltan > 0; i++) {
            long s = azar.nextLong();
            double c = arma(pensando, para, new Random(s)) ? costo(antes) : 1e9;
            antes.vuelve();
            faltan = c < .5 ? 0 : faltan - 1;
            if (c < mejor) {
                mejor = c;
                cual = s;
            }
        }
        if (faltan > 0) return SIGUE;
        if (mejor > (pensando == FESTEJO ? 9 : 5) || ahora > para) return NO_SALIO;
        arma(pensando, para, new Random(cual));
        for (int i = antes.a; i < actores.size(); i++) actores.get(i).muestrea(ahora);
        if (mesera.pasos.size() > antes.m) mesera.muestrea(ahora);
        return SALIO;
    }

    private double costo(Antes antes) {
        for (int i = antes.a; i < actores.size(); i++) actores.get(i).muestrea(ahora);
        float[] vx = mesera.mx, vy = mesera.my;
        int vk = mesera.mk;
        boolean sirve = mesera.pasos.size() > antes.m;
        double c = 0;
        for (int i = antes.u; i < usos.size(); i++) for (int j = 0; j < i; j++) {
            double[] u = usos.get(i), v = usos.get(j);
            if (u[0] == v[0] && u[1] == v[1] && u[2] < v[3] + 1 && v[2] < u[3] + 1) c += 1e6;
        }
        if (sirve) mesera.muestrea(ahora);
        for (int i = antes.a; i < actores.size() && c < 1e5; i++) {
            Actor a = actores.get(i);
            for (int j = 0; j < i; j++) c += roce(a, actores.get(j));
            for (Paso q : a.pasos) if (q.tipo == ESPERA && q.dura > 9) c += q.dura - 9;
        }
        if (sirve) {
            for (int j = 0; j < antes.a; j++) if (actores.get(j) != mesera) c += roce(mesera, actores.get(j));
            mesera.mx = vx;
            mesera.my = vy;
            mesera.mk = vk;
        }
        return c;
    }

    private static double roce(Actor a, Actor b) {
        if (a.mx == null || b.mx == null) return 0;
        int d = Math.max(a.mk, b.mk), h = Math.min(a.mk + a.mx.length, b.mk + b.mx.length);
        double c = 0, cerca = a.grupo == b.grupo ? 21 : 27;
        for (int k = d; k < h; k++) {
            double x = a.mx[k - a.mk] - b.mx[k - b.mk], y = a.my[k - a.mk] - b.my[k - b.mk], q = x * x + y * y;
            if (q >= cerca * cerca) continue;
            q = cerca - Math.sqrt(q);
            c += q * q * .03;
        }
        return c;
    }

    private Actor llega(double t0, Random r) {
        boolean der = r.nextDouble() < .7;
        Actor a = new Actor(t0, der ? LLEGA[0] : 140, der ? LEJOS : LLEGA[0]);
        a.v = 72 + 14 * r.nextDouble();
        a.paraguas = PARAGUAS[r.nextInt(PARAGUAS.length)];
        a.periodico = llueve && r.nextDouble() < .16;
        return a;
    }

    private static int lado(Random r) { return r.nextDouble() < .65 ? 1 : -1; }

    private boolean arma(int tipo, double t0, Random r) {
        t0 += (tipo == PAREJA || tipo == CITA || tipo == FESTEJO ? 6 : 1.6) * r.nextDouble();
        double tope = ahora + (CIERRA - hora) * 3600 - 15;
        Actor a;
        switch (tipo) {
            case LLEVAR:
                a = llega(t0, r);
                azarosa(a, r, r.nextBoolean());
                a.p.mochila = r.nextDouble() < .2;
                a.pide(r.nextDouble() < .6 ? CAFE : PAN, true).sal(lado(r));
                break;
            case SOLO: {
                int mesa = r.nextBoolean() ? 0 : 4, s = r.nextInt(2);
                a = llega(t0, r);
                azarosa(a, r, r.nextBoolean());
                a.pide(1 + r.nextInt(3), false);
                boolean acompana = !vacia(mesa, 1 - s);
                a.sienta(mesa, s, 35 + 60 * r.nextDouble(), mesa == 0 && s == 1 && r.nextDouble() < .6 ? LAP : acompana && r.nextDouble() < .3 ? PLATICA : LIBRO);
                a.sal(lado(r));
                break;
            }
            case CITA: {
                Actor[] par = {llega(t0, r), null};
                par[1] = llega(t0 + 1.5, r);
                boolean volteados = r.nextBoolean();
                for (int i = 0; i < 2; i++) {
                    par[i].grupo = grupos;
                    azarosa(par[i], r, i == 0 == volteados || r.nextDouble() < .15);
                    par[i].pide(i == 0 ? CAFE : AMOR, false).sienta(0, i, 30, PLATICA);
                }
                double fin = par[1].fin() + 25 * r.nextDouble();
                seVan(par, Math.max(fin, par[0].fin()), lado(r));
                break;
            }
            case PAREJA:
            case FESTEJO: {
                int mesa = tipo == FESTEJO ? FIESTERA : 1 + r.nextInt(3);
                Actor[] par = {llega(t0, r), null};
                par[1] = new Actor(t0 + .62, par[0].x, par[0].y);
                par[1].v = par[0].v;
                par[1].paraguas = PARAGUAS[r.nextInt(PARAGUAS.length)];
                double listos = 0;
                boolean grandes = tipo == PAREJA && r.nextDouble() < .1, parejo = r.nextDouble() < .25;
                for (int i = 0; i < 2; i++) {
                    Actor b = par[i];
                    b.grupo = grupos;
                    b.periodico = false;
                    azarosa(b, r, i == 1 != parejo);
                    if (grandes) {
                        b.p.tinte = CANA;
                        b.p.pelo = b.p.mujer ? Persona.CHONGO : Persona.CORTO;
                        b.p.lentes = true;
                    }
                    if (tipo == FESTEJO) {
                        b.p.fiesta = true;
                        b.p.tela = i == 0 ? 0xf05a78 : 0x58b4f0;
                        if (b.p.pelo == Persona.GORRA || b.p.pelo == Persona.GORRO || b.p.pelo == Persona.RIZADO) b.p.pelo = b.p.mujer ? Persona.LARGO : Persona.CORTO;
                    }
                    b.ve(LLEGA).ve(ENTRA).sienta(mesa, mesa == 3 ? 1 - i : i, 1, PLATICA);
                    listos = Math.max(listos, b.fin() - .2);
                }
                par[0].globos = tipo == FESTEJO;
                // la mesera les lleva la charola
                double servido = atiende(mesa, listos, Persona.CHAROLA), fin = servido + 18 + 45 * r.nextDouble();
                if (tipo == FESTEJO) {
                    fiesta = atiende(mesa, servido + 5 + 9 * r.nextDouble(), Persona.PASTEL);
                    if (r.nextBoolean()) mesera.ve(MESAS[mesa][0] + 64, MESAS[mesa][1] - 32);
                    mesera.pon(APLAUDE, 3.8, mesera.x > MESAS[mesa][0] + 50 ? 2.67 : PI);
                    fin = fiesta + 14 + 14 * r.nextDouble();
                    finFiesta = fin;
                }
                mesera.ve(MESERA).pon(ESPERA, 1e7, PI / 4);
                for (int i = 0; i < 2; i++) {
                    Paso q = par[i].ultimo();
                    q.servido = servido - (par[i].fin() - q.dura);
                }
                seVan(par, fin, lado(r));
                break;
            }
            case REPARTIDOR:
                for (Actor b : actores) if (b.bici) return false;
                a = new Actor(t0, BICI[0] + 14, 170);
                ropa(a, r.nextInt(6), Persona.GORRA, NEGRO, 0xe8643c, OSCURO, CREMA, false);
                a.p.tela = 0xe8643c;
                a.p.barba = r.nextInt(3);
                a.bici = true;
                a.rueda(BICI[0], BICI[1]).espera(.35, PI);
                a.pide(CAFE, true).ve(SALE).ve(FUERA).ve(BICI[0] - 20, BICI[1]).espera(.2, 0);
                a.directo = true;
                a.ve(BICI);
                a.directo = false;
                a.rueda(590, 575).rueda(560, 596).rueda(190, 596);
                break;
            case MUSICO:
                a = llega(t0, r);
                ropa(a, 2, Persona.LARGO, CHOCO, 0x8a3c4c, MEZCLILLA, 0x5a3a2a, false);
                a.p.barba = 2;
                a.p.playera = CREMA;
                a.guitarra = true;
                a.ve(LLEGA).ve(ENTRA).ve(2, 146);
                tocaDesde = a.fin() + 1.2;
                tocaHasta = Math.min(tope - 20, tocaDesde + 200 + 100 * r.nextDouble());
                if (tocaHasta < tocaDesde + 10) return false;
                a.pon(TOCA, tocaHasta + .8 - a.fin(), PI / 4);
                a.sal(1);
                break;
            default: {        // pasan por la banqueta
                boolean ida = r.nextBoolean();
                double c = ACERA + 6;
                a = new Actor(t0, ida ? 90 : c, ida ? c : 60);
                a.v = 70 + 14 * r.nextDouble();
                a.paraguas = PARAGUAS[r.nextInt(PARAGUAS.length)];
                azarosa(a, r, tipo == NINO || r.nextBoolean());
                a.p.mochila = false;
                if (tipo == NINO) a.nino = true;
                else a.perro = 1 + r.nextInt(2);
                a.directo = true;
                a.ve(c, c).ve(ida ? c : 90, ida ? 60 : c);
            }
        }
        for (int i = actores.size() - 1; i >= 0 && i > actores.size() - 3; i--) {
            a = actores.get(i);
            if (a != mesera && a.total < 1e6 && a.t0 >= t0 - .01 && a.fin() > tope) return false;
        }
        return true;
    }

    /** Se paran juntos, pero cada quien a su tiempo para llegar a la puerta uno atras del otro. */
    private void seVan(Actor[] par, double fin, int lado) {
        double d = mide(camino(par[0].x, par[0].y, SALE[0], SALE[1])) - mide(camino(par[1].x, par[1].y, SALE[0], SALE[1]));
        par[1].v = par[0].v;
        d = d / par[0].v + .72;
        par[0].alarga(fin + Math.max(0, -d));
        par[1].alarga(fin + Math.max(0, d));
        for (int i = 0; i < 2; i++) par[i].sal(lado);
    }

    /** La mesera lleva algo a una mesa; regresa el segundo en que lo deja. */
    private double atiende(int mesa, double listos, int que) {
        if (mesera.ultimo().dura > 1e6) mesera.corta(Math.max(ahora + .1, listos - 4.2));
        else mesera.hasta(listos - 4.2, PI);
        mesera.ve(CHAROLA);
        mesera.pon(TOMA, .7, -PI / 2);
        mesera.cosa = que;
        mesera.ve(MESAS[mesa][0] + 43, MESAS[mesa][1] + 6);
        mesera.hasta(listos, PI);
        mesera.pon(SIRVE, 1.1, PI);
        mesera.cosa = 0;
        return mesera.fin() - .55;
    }

    // ---------------------------------------------------------------- ropa

    static final int NEGRO = 0x2a1e20, CASTANO = 0x5a3626, RUBIO = 0xd8a858, ROJO = 0xa8482c, CANA = 0xc4c0c8, CHOCO = 0x3e2620;
    static final int OSCURO = 0x2b2a36, MEZCLILLA = 0x38568e, CREMA = 0xf0eae2, GRIS = 0x8c90a0, ARENA = 0xb89c78;
    private static final int[] PARAGUAS = {0xe04858, 0x3c78c8, 0xf0b838, 0x48a07c, 0x8a5cc0, 0xf08a5c, 0x38a8b8};
    private static final int[] TINTES = {NEGRO, CHOCO, NEGRO, CHOCO, CASTANO, CASTANO, RUBIO, ROJO, CANA},
            ROPAS = {0xe09a30, 0xf0629a, 0x2f8f6a, 0x4a5a78, 0x2a2a34, 0xc43c40, CREMA, GRIS, 0x70845c, 0x5a78b8, 0x54705c, 0xa85a7c, 0x3c8a9c, 0xe8b04c, 0xd8643c, 0x7a5aa8, 0xd8d0c4, 0x3a4460},
            TELAS = {0x2c56b8, 0xe8b838, 0xd8643c, 0xc43c40, 0x48a07c, CREMA, 0x7a5aa8, 0xf078a8},
            ABAJO = {OSCURO, OSCURO, MEZCLILLA, MEZCLILLA, MEZCLILLA, ARENA, 0x50584a}, ZAPATOS = {CREMA, CREMA, CREMA, 0x5a3a2a, 0x6a4630, 0xe04c4c, 0x70e0c0},
            FALDAS = {0xd8c8a8, 0xc8506c, 0x54506c, 0x3c6a78, 0xe0a0b8};
    private static final int[] DE_EL = {Persona.CORTO, Persona.CORTO, Persona.COPETE, Persona.COPETE, Persona.RIZADO, Persona.GORRA, Persona.GORRO},
            DE_ELLA = {Persona.LARGO, Persona.LARGO, Persona.LARGO, Persona.COLETA, Persona.COLETA, Persona.CHONGO, Persona.RIZADO, Persona.GORRO};

    private static Persona ropa(Actor a, int piel, int pelo, int tinte, int ropa, int pantalon, int zapato, boolean mujer) {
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

    private static int uno(int[] l, Random r) { return l[r.nextInt(l.length)]; }

    /** Alguien que no habia venido. El pelon nada mas es el de la casa. */
    private void azarosa(Actor a, Random r, boolean mujer) {
        int piel = r.nextInt(6);
        Persona p = ropa(a, piel, uno(mujer ? DE_ELLA : DE_EL, r), TINTES[r.nextInt(piel > 2 ? 4 : TINTES.length)], uno(ROPAS, r), uno(ABAJO, r), uno(ZAPATOS, r), mujer);
        p.tela = uno(TELAS, r);
        p.lentes = r.nextDouble() < .22;
        p.negros = !p.lentes && hora > 9 && hora < 18 && !llueve && r.nextDouble() < .12;
        p.audifonos = p.pelo != Persona.RIZADO && p.pelo != Persona.GORRO && r.nextDouble() < .08;
        if (mujer) p.falda = r.nextDouble() < .3 ? uno(FALDAS, r) : -1;
        else {
            p.barba = r.nextDouble() < .5 ? 0 : 1 + r.nextInt(2);
            p.playera = r.nextDouble() < .35 && p.ropa != CREMA ? CREMA : -1;
        }
    }
}
