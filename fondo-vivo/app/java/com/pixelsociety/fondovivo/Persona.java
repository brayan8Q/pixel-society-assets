package com.pixelsociety.fondovivo;

/** Una persona 2.5D: como se ve y como se pone. Medidas en pixeles; x al frente, y a su izquierda, z arriba. */
final class Persona {
    static final int PELON = 0, CORTO = 1, LARGO = 2, CHONGO = 3, RIZADO = 4, COLETA = 5, GORRA = 6, GORRO = 7, COPETE = 8,
            RAPADO = 9, MELENA = 10, TRENZAS = 11, RASTAS = 12, AFRO = 13, MOHICANO = 14, CHONGUITOS = 15, FLECO = 16, ONDAS = 17, MULLET = 18;
    /** Lo que trae en la cabeza, encima de cualquier peinado. */
    static final int SIN = 0, CACHUCHA = 1, CACHUCHA_ATRAS = 2, TEJIDO = 3, VAQUERO = 4, BOINA = 5, PESCADOR = 6, CORONA = 7, GATO = 8, MONO = 9;
    /** La prenda de arriba. SENCILLA es la de siempre, abierta si trae playera. */
    static final int SENCILLA = 0, PLAYERA = 1, SUDADERA = 2, CUADROS = 3, TIRANTES = 4, RAYAS = 5, SACO = 6, VARSITY = 7, CHALECO = 8, JERSEY = 9, VESTIDO = 10,
            ACOLCHADA = 11, MEZCLILLA = 12, SUETER = 13, GABARDINA = 14, PANTS = 15, PIEL = 16, ARCOIRIS = 17;
    static final int PANTALON = 0, SHORT = 1, FALDA = 2, FALDA_LARGA = 3, DEPORTIVO = 4, CARGO = 5, JOGGER = 6, ANCHO = 7, ROTOS = 8;
    static final int TENIS = 0, BOTAS = 1, SANDALIAS = 2, ZAPATOS = 3, BOTIN = 4, CORREDOR = 5, PLATAFORMA = 6, NEON = 7;
    static final int NORMAL = 0, DELGADO = 1, FUERTE = 2, LLENITO = 3;
    static final int NADA = 0, TAZA = 1, VASO = 2, CHAROLA = 3, LIBRO = 4, CELULAR = 5, BOLSA = 6, PASTEL = 7, PESA = 8, PALOMITAS = 9,
            TACO = 10, REFRESCO = 11, NIEVE = 12, TIJERAS = 13, CUCHILLO = 14, ESPATULA = 15, TABLA = 16, PIZZA = 17;
    private static final double ZC = 49.5;

    /** Una rebanada de pizza con la punta hacia adelante. */
    static void rebanada(Volumen v, final double x, final double y, final double z) {
        v.solido(x, x + 11, y - 5, y + 5, z, z + 1.8, new double[][]{{-1, 0, 0, -x}, {.4, .9165, 0, .4 * (x + 11) + .9165 * y}, {.4, -.9165, 0, .4 * (x + 11) - .9165 * y}, {0, 0, 1, z + 1.8}, {0, 0, -1, -z}},
                (a, b, c, k) -> k != 3 ? 0xe0984c : Math.hypot(a - x - 3, b - y - 1.4) < 1.5 || Math.hypot(a - x - 6.4, b - y + .8) < 1.4 ? 0xd03c2c : 0xffd060);
        v.tubo(new double[]{x, y - 4.4, z + 1.2}, new double[]{x, y + 4.4, z + 1.2}, 1.5, 1.5, 0xd88c44);
    }

    int piel = 1, pelo = CORTO, tinte = 0x33231f, tela = 0xc8503c, ropa = 0x40485c, pantalon = 0x34508c, zapato = 0xeeeaf2;
    /** -1 = no trae. */
    int delantal = -1, falda = -1, playera = -1;
    /** 0 nada, 1 de tres dias, 2 completa, 3 bigote, 4 candado. */
    int barba;
    int sombrero, prenda, abajo, calzado, cuerpo;
    /** Color de lo que trae en la cabeza y el segundo color de la prenda. */
    int tocado = 0xc83c44, ropa2 = 0xf6f0ee;
    /** El segundo color del calzado, el dibujo de la playera (0 circulo, 1 estrella, 2 corazon, 3 rayo, 4 cara feliz, 5 nada) y el numero del jersey. */
    int zapato2 = 0xc83c44, estampa, numero = 7;
    /** Bolso al hombro: su color, o -1. */
    int bolso = -1;
    boolean aretes;
    /** Color de la bufanda, la cadena y el armazon, o -1. */
    int bufanda = -1, cadena = -1, armazon = -1;
    boolean lentes, negros, audifonos, mochila, mujer, fiesta;
    int colorAudifonos = 0xff7aa8;

    /** Se viste igual que otra persona. */
    void copia(Persona o) {
        piel = o.piel; pelo = o.pelo; tinte = o.tinte; tela = o.tela; ropa = o.ropa; pantalon = o.pantalon; zapato = o.zapato;
        delantal = o.delantal; falda = o.falda; playera = o.playera; barba = o.barba; sombrero = o.sombrero; prenda = o.prenda;
        abajo = o.abajo; calzado = o.calzado; cuerpo = o.cuerpo; tocado = o.tocado; ropa2 = o.ropa2; bufanda = o.bufanda;
        cadena = o.cadena; armazon = o.armazon; lentes = o.lentes; negros = o.negros; audifonos = o.audifonos; mochila = o.mochila;
        mujer = o.mujer; fiesta = o.fiesta; colorAudifonos = o.colorAudifonos;
        zapato2 = o.zapato2; estampa = o.estampa; numero = o.numero; bolso = o.bolso; aretes = o.aretes;
    }

    // pose
    double cadera, avance, inclina, cabezaGiro, cabezaBaja;
    /** Pies y manos: {derecha, izquierda}{x, y, z}. */
    final double[][] pies = new double[2][3], manos = new double[2][3];
    boolean cerrados, habla, sonrie;
    int objeto;

    void reposo() {
        cadera = 19.5;
        avance = inclina = cabezaGiro = cabezaBaja = 0;
        for (int s = 0; s < 2; s++) {
            double l = s == 0 ? -1 : 1;
            pies[s][0] = 0;
            pies[s][1] = l * 4;
            pies[s][2] = 0;
            manos[s][0] = 1.5;
            manos[s][1] = l * 11;
            manos[s][2] = 19;
        }
        cerrados = habla = sonrie = false;
        objeto = NADA;
    }

    /** amp: 0 quieto, 1 a paso normal. */
    void camina(double andado, double amp) {
        for (int s = 0; s < 2; s++) {
            double f = andado / 27 + s * .5;
            f -= Math.floor(f);
            double x = amp * (f < .5 ? 6.7 - 27 * f : -6.7 + 27 * (f - .5)), z = f < .5 ? 0 : 4.6 * amp * Math.sin((f - .5) * 2 * Math.PI);
            pies[s][0] = x;
            pies[s][2] = z;
            manos[1 - s][0] = 1.5 + x * .95;
            manos[1 - s][2] = 19 + Math.abs(x) * .35;
        }
        cadera = 19.5 - .9 * amp * Math.abs(Math.sin(andado / 27 * 2 * Math.PI));
        inclina = amp;
    }

    /** f: 0 parado, 1 sentado. */
    void sentado(double f) {
        cadera = 19.5 - 3.6 * f + 2.5 * Math.sin(Math.PI * f) * (1 - f);
        inclina = 3.2 * Math.sin(Math.PI * f);
        for (int s = 0; s < 2; s++) {
            double l = s == 0 ? -1 : 1;
            pies[s][0] = 12 * f;
            pies[s][1] = l * (4 + .7 * f);
            manos[s][0] = 1.5 + 11.5 * f;
            manos[s][1] = l * (11 - 4.5 * f);
            manos[s][2] = 19 + 9 * f;
        }
    }

    private static double[] dobla(double[] a, double[] b, double largo, double px, double py, double pz) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], d = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-9;
        double q = (px * dx + py * dy + pz * dz) / (d * d);
        px -= dx * q; py -= dy * q; pz -= dz * q;
        double p = Math.sqrt(px * px + py * py + pz * pz) + 1e-9, h = Math.sqrt(Math.max(0, largo * largo - d * d / 4));
        return new double[]{(a[0] + b[0]) / 2 + px / p * h, (a[1] + b[1]) / 2 + py / p * h, (a[2] + b[2]) / 2 + pz / p * h};
    }

    private static int osc(int c, double f) { return Lienzo.mix(c, 0x180c20, f); }
    private static int cla(int c, double f) { return Lienzo.mix(c, 0xffffff, f); }
    private static double[] d(double x, double y, double z) { return new double[]{x, y, z}; }
    private static double frac(double a) { return a - Math.floor(a); }
    private static int brillo(int c) { return ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10; }

    /** Color de una costura: clara en tela oscura y oscura en tela clara. */
    private static int hilo(int c, double f) { return brillo(c) < 70 ? cla(c, f) : osc(c, f); }

    /** g: grupo base (multiplo de 16) para los contornos. */
    void dibuja(final Volumen v, int g) {
        final int[] p = Aspecto.PIELES[piel];
        final int cara = p[0], sombra = Lienzo.mix(p[0], p[2], .65);
        final double dz = cadera - 19.5, x0 = avance;
        final double ho = x0 + inclina;
        final double an = cuerpo == DELGADO ? .9 : cuerpo == FUERTE ? 1.12 : cuerpo == LLENITO ? 1.13 : 1, panza = cuerpo == LLENITO ? 2.6 : 0;
        final boolean conFalda = falda >= 0 || abajo == FALDA || abajo == FALDA_LARGA || prenda == VESTIDO;
        piernas(v, g, cara, conFalda);
        // cadera
        v.parte(g + 3);
        boolean sentada = cadera < 18;
        if (conFalda) {
            double largo = abajo == FALDA_LARGA && prenda != VESTIDO ? 6.5 : prenda == VESTIDO ? 1.5 : -1.5;
            final int tf = prenda == VESTIDO ? ropa : falda >= 0 ? falda : pantalon;
            final double z0 = sentada ? cadera - 4 : cadera - 8 - largo, z1 = cadera + 5, r0 = sentada ? 10.5 : 10.8 + largo * .12;
            final int pliegue = osc(tf, .2), vuelta = prenda == VESTIDO ? ropa2 : cla(tf, .25);
            v.solido(x0 - 11 + (sentada ? 4 : 0), x0 + 11 + (sentada ? 4 : 0), -11, 11, z0, z1, tronco(x0 + (sentada ? 4 : 0), 0, z0, z1, r0, 7.6 * an), (x, y, z, k) -> {
                double h = (z - z0) / (z1 - z0);
                if (k > 15) return osc(tf, .4);
                return h < .13 ? vuelta : h > .9 ? osc(tf, .25) : (k & 1) == 0 ? pliegue : tf;
            });
        } else {
            final int pa = prenda == GABARDINA && delantal < 0 ? ropa : pantalon, cinto = abajo == JOGGER || abajo == DEPORTIVO ? cla(pantalon, .3) : osc(pa, .45);
            v.elipse(x0, 0, cadera + .2, 5.7 + panza * .5, 7.4 * (cuerpo == LLENITO ? 1.12 : cuerpo == DELGADO ? .93 : 1), 4.9, pa, (x, y, z) -> z > .42 ? cinto : x > .5 && Math.abs(y) < .06 ? hilo(pa, .25) : pa);
        }
        v.relleno = .1;
        torso(v, g, p, an, panza, ho);
        // cuello
        v.parte(g + 3);
        v.elipse(ho, 0, cadera + 18, 3.3, 3.5, 3.2, sombra);
        if (cadena >= 0) {
            v.lustre = .8;
            final int cd = cadena;
            v.elipse(ho + .8, 0, cadera + 15, 7, 6.6, 4.6, cd, (x, y, z) -> {
                if (x > .55 && Math.abs(y) < .15 && z > -.86 && z < -.38) return cla(cd, .3);
                double b = z + .3 - Math.abs(y) * 1.1;
                return x > .2 && Math.abs(b) < .1 ? frac(y * 7) < .35 ? osc(cd, .35) : cd : -1;
            });
            v.lustre = 0;
        }
        if (bufanda >= 0) {
            final int bu = bufanda;
            v.parte(g + 10);
            v.elipse(ho, 0, cadera + 17.4, 6.5, 6.9, 3.2, bu, (x, y, z) -> frac(Volumen.angulo(y, x) * 3.2) < .18 ? osc(bu, .2) : bu);
            v.tubo(d(ho + 5, 3, cadera + 16.5), d(ho + 6.6, 4, cadera + 6.5), 2.4, 2.2, bu, (f, x, y, z) -> f > .9 ? cla(bu, .4) : frac(f * 4) < .25 ? cla(bu, .25) : bu);
            v.parte(g + 3);
        }
        brazos(v, g, p);
        cabeza(v, g, p, sombra, x0 + inclina * 1.15, dz);
        v.relleno = 0;
    }

    /** Planos de un cono recto de 16 lados, mas el fondo y la tapa. */
    private static double[][] tronco(double cx, double cy, double z0, double z1, double r0, double r1) {
        double[][] k = new double[18][];
        double m = (r0 - r1) / (z1 - z0), l = Math.sqrt(1 + m * m);
        for (int i = 0; i < 16; i++) {
            double a = Math.PI * (i + .5) / 8, x = Math.cos(a), y = Math.sin(a), ra = i % 2 == 0 ? 1 : .94;
            k[i] = new double[]{x / l, y / l, m / l, (x * cx + y * cy + (r0 + m * z0) * ra) / l};
        }
        k[16] = new double[]{0, 0, -1, -z0};
        k[17] = new double[]{0, 0, 1, z1};
        return k;
    }

    // ---------------------------------------------------------------- piernas y calzado

    private void piernas(Volumen v, int g, final int cara, boolean conFalda) {
        final int ab = conFalda ? -1 : abajo, c = conFalda ? cara : pantalon, r2 = ropa2;
        for (int s = 0; s < 2; s++) {
            final double l = s == 0 ? -1 : 1;
            v.parte(g + 1 + s);
            double[] a = {avance, l * 3.7, cadera}, b = {avance + pies[s][0], pies[s][1], pies[s][2] + 4.8};
            double[] r = dobla(a, b, 8.3, 1, l * .12, .25);
            if (conFalda) {
                final boolean calceta = calzado != SANDALIAS && calzado != ZAPATOS;
                v.tubo(a, r, 3.1, 2.9, cara);
                v.tubo(r, b, 2.8, 2.6, cara, (f, x, y, z) -> calceta && f > .45 ? f < .56 ? 0xff9ab8 : 0xf8f4f6 : cara);
            } else if (ab == SHORT) {
                v.tubo(r, b, 2.9, 2.5, cara, (f, x, y, z) -> f > .66 ? f < .76 ? r2 : 0xf8f4f6 : cara);
                v.tubo(a, d(a[0] + (r[0] - a[0]) * .96, a[1] + (r[1] - a[1]) * .96, a[2] + (r[2] - a[2]) * .96), 4.5, 4.9, c, (f, x, y, z) -> f > .97 ? cla(c, .3) : y * l > .8 ? r2 : c);
            } else {
                final double gordo = ab == ANCHO ? 1.16 : ab == CARGO ? 1.12 : ab == JOGGER || ab == DEPORTIVO ? 1.02 : cuerpo == DELGADO ? .9 : .98;
                final int hilo = hilo(c, .3);
                v.tubo(a, r, 4.3 * Math.min(1.06, gordo), 3.9 * gordo, c, (f, x, y, z) -> {
                    if (ab == DEPORTIVO && y * l > .72) return Math.abs(y * l - .86) < .05 ? c : r2;
                    if (ab != JOGGER && ab != DEPORTIVO && Math.abs(x) < .09 && y * l > 0) return hilo;
                    if (ab == ROTOS && x > .5 && f > .62 && Math.abs(y) < .55) return frac(f * 11) < .4 ? 0xe8e4ec : cara;
                    return f > .8 && x > .6 && frac(f * 13) < .3 ? osc(c, .14) : c;
                });
                double e = ab == ANCHO ? 4.9 : ab == JOGGER ? 2.9 : ab == DEPORTIVO ? 3.1 : ab == CARGO ? 3.6 : 3.3;
                v.tubo(r, b, 3.8 * gordo, e, c, (f, x, y, z) -> {
                    if (ab == DEPORTIVO && y * l > .72) return Math.abs(y * l - .86) < .05 ? c : r2;
                    if (ab == JOGGER && f > .74) return frac(Volumen.angulo(y, x) * 3) < .4 ? osc(c, .26) : osc(c, .12);
                    if (ab == ROTOS && x > .55 && f < .2 && Math.abs(y) < .5) return frac(f * 14) < .4 ? 0xe8e4ec : cara;
                    if ((ab == PANTALON || ab == ANCHO || ab == ROTOS) && f > .8) return f < .86 ? osc(c, .25) : cla(c, .28);
                    if (ab != JOGGER && ab != DEPORTIVO && Math.abs(x) < .09 && y * l > 0) return hilo;
                    return x > .5 && frac(f * 4.2 + .1) < .16 ? osc(c, .14) : c;
                });
                if (ab == CARGO) {
                    double yy = r[1] + l * 3.4, px = r[0] - .4, pz = r[2] - .8;
                    v.caja(px - 2.8, Math.min(yy, yy + l * 1.8), pz - 3, px + 2.8, Math.max(yy, yy + l * 1.8), pz + 2.6, osc(c, .08));
                    v.caja(px - 3, Math.min(yy, yy + l * 2.2), pz + 1.2, px + 3, Math.max(yy, yy + l * 2.2), pz + 3, osc(c, .22));
                }
            }
            calza(v, b[0], b[1], pies[s][2], l, cara);
        }
    }

    private void calza(Volumen v, double x, double y, double z, final double l, int cara) {
        final int a = zapato, b = zapato2, tipo = calzado, blanco = brillo(a) > 200 ? 0xe4e0ec : 0xfaf6f4;
        if (tipo == SANDALIAS) {
            v.elipse(x + 1.4, y, z + 2.6, 4.8, 2.8, 2.1, cara);
            v.elipse(x + 1.6, y, z + 1, 5.7, 3.4, 1.2, osc(a, .35));
            v.elipse(x + 2.4, y, z + 2.9, 1.7, 3.3, 2.2, a);
            return;
        }
        x += .3;
        final boolean alta = tipo == BOTAS || tipo == BOTIN || tipo == PLATAFORMA;
        final double alza = tipo == PLATAFORMA ? 1.9 : tipo == CORREDOR || tipo == NEON ? .7 : 0;
        int suela = tipo == TENIS ? 0xfaf6f4 : tipo == BOTIN ? 0xfaf6f4 : tipo == CORREDOR || tipo == NEON ? 0xfaf6f4 : tipo == PLATAFORMA ? b : osc(a, .6);
        final int su = suela, raya = tipo == BOTAS ? osc(a, .7) : tipo == ZAPATOS ? osc(a, .7) : b;
        // suela
        v.elipse(x + 1.7, y, z + 1.4 + alza * .5, 6.9, 4.2, 1.7 + alza * .7, su, (X, Y, Z) -> {
            if (tipo == NEON) return frac(X * 2.2 + .2) < .5 ? b : su;
            if (tipo == CORREDOR) return X < -.1 && Z < .3 ? b : X > .6 ? b : su;
            return Z < -.1 ? osc(su, tipo == BOTIN ? .06 : .14) : Math.abs(Z - .08) < .14 && tipo == TENIS ? raya : su;
        });
        // cuerpo
        if (tipo == NEON) v.lustre = .5;
        v.elipse(x + 1.5, y, z + 3.4 + alza, 6.2, 3.7, tipo == ZAPATOS ? 2.4 : 3.3, a, (X, Y, Z) -> {
            double Ya = Math.abs(Y);
            if (tipo == ZAPATOS) return X > .2 && X < .32 && Z > 0 ? osc(a, .4) : a;
            if (X > .02 && X < .58 && Ya < .5 && Z > .25) return frac(X * 6.4) < .5 ? tipo == BOTAS ? 0xe8b860 : blanco : Ya < .34 ? osc(a, .22) : a;       // agujetas
            if (X > .56) return tipo == BOTAS ? a : tipo == BOTIN ? blanco : tipo == TENIS ? brillo(a) > 200 ? 0xf0ecf4 : 0xfaf6f4 : tipo == CORREDOR ? cla(a, .35) : a;   // puntera
            if (X < -.5) return tipo == BOTAS ? osc(a, .2) : b;                                     // talon
            if (tipo == BOTAS) return Z > .3 && X < -.1 ? osc(a, .15) : a;
            if (Ya > .35) {
                double u = X + .05, w = Z;
                if (tipo == TENIS) return Math.abs(w - .1 - u * .5) < .13 && u > -.5 && u < .4 ? b : a;
                if (tipo == BOTIN) return w < .5 && u > -.42 && u < .2 && w > -.2 ? blanco : a;
                if (tipo == CORREDOR || tipo == NEON) return frac((u + w * .8) * 2.6) < .4 ? b : a;
                if (tipo == PLATAFORMA) return Math.hypot(u, w - .15) < .3 ? b : a;
            }
            return a;
        });
        if (alta) v.tubo(d(x - 1, y, z + 4 + alza), d(x - .8, y, z + (tipo == BOTAS ? 9.4 : 7.8) + alza), 3.3, 3.5, a, (f, X, Y, Z) -> {
            if (f > .86) return tipo == BOTAS ? cla(a, .25) : b;
            if (X > .55 && Math.abs(Y) < .6) return frac(f * 3.4) < .45 ? tipo == BOTAS ? 0xe8b860 : blanco : osc(a, .22);
            return tipo == BOTIN && X < -.3 ? b : a;
        });
        else if (tipo != ZAPATOS) v.elipse(x - 1.6, y, z + 5 + alza, 2.9, 2.9, 1.5, osc(a, .3));
        v.lustre = 0;
    }

    // ---------------------------------------------------------------- ropa

    private boolean abierta() { return prenda == ACOLCHADA || prenda == MEZCLILLA || prenda == VARSITY || prenda == PIEL || prenda == CUADROS; }

    private void torso(final Volumen v, int g, final int[] p, final double an, final double panza, final double ho) {
        final int ro = ropa, r2 = ropa2, de = delantal, pr = de >= 0 ? SENCILLA : prenda, cara = p[0];
        final int pl = playera;
        final double x0 = avance, zc = cadera;
        final double bajo = 7.7 * an, alto = (mujer ? 7.8 : 8.5) * an;
        v.parte(g + 3);
        if (pr == PIEL) v.lustre = .45;
        final int lazo = osc(ro, .2);
        // de la cadera para arriba: se pinta con medidas de verdad
        v.elipse(x0 + inclina * .35 + panza * .35, 0, zc + 6.5, 6.1 + panza, cuerpo == FUERTE ? 7.9 : bajo, 7.4, ro, (x, y, z) -> pinta(pr, ro, r2, pl, de, cara, x, y * bajo, 6.5 + 7.4 * z));
        if (pr == ACOLCHADA || pr == CHALECO) for (int i = 0; i < 4; i++) {
            final double hh = 2.6 + i * 3.9;
            v.elipse(x0 + inclina * (.3 + i * .17), 0, zc + hh, 7.6 + panza * .6, 8.9 * an + (i == 3 ? .3 : 0), 2.9, ro, (x, y, z) -> pinta(pr, ro, r2, pl, de, cara, x, y * 8.9 * an, hh + 2.6 * z));
        }
        else v.elipse(x0 + inclina * .8, 0, zc + 11.6, cuerpo == FUERTE ? 6.3 : 5.9, alto, 6.6, ro, (x, y, z) -> pinta(pr, ro, r2, pl, de, cara, x, y * alto, 11.6 + 6.6 * z));
        // pretina
        if (pr == SUDADERA || pr == VARSITY || pr == SUETER || pr == MEZCLILLA || pr == PANTS || pr == PIEL) {
            final int banda = pr == VARSITY ? r2 : pr == MEZCLILLA ? osc(ro, .1) : lazo;
            final boolean canale = pr != MEZCLILLA && pr != PIEL;
            v.elipse(x0 + panza * .3, 0, zc + 1.5, 6.2 + panza, bajo * 1.01, 2.3, banda, (x, y, z) -> {
                if (pr == VARSITY && Math.abs(z) < .2) return ro;
                if (abierta() && x > 0 && Math.abs(y) < (pr == PIEL ? .12 : .17)) return Math.abs(y) > .12 ? 0xd8dce8 : r2 == banda ? 0xf6f0ee : pl >= 0 ? pl : 0xf6f0ee;
                return canale && frac(Volumen.angulo(y, x) * 3.4) < .35 ? osc(banda, .2) : banda;
            });
        }
        v.lustre = 0;
        if (pr == GABARDINA && cadera >= 18) {
            final double a = zc - 9.5, b = zc + 3;
            v.solido(x0 - 11, x0 + 11, -11, 11, a, b, tronco(x0, 0, a, b, 11, 8.8 * an), (x, y, z, k) -> k > 15 ? osc(ro, .45) : x > x0 && Math.abs(y) < .5 ? osc(ro, .35) : z < a + 1 ? osc(ro, .18) : (k & 3) == 0 ? osc(ro, .1) : ro);
            v.elipse(x0, 0, zc + 3.6, 6.9, 7.9 * an, 1.5, osc(ro, .3), (x, y, z) -> x > .5 && Math.abs(y) < .2 ? Math.abs(y) < .11 && Math.abs(z) < .5 ? osc(ro, .5) : 0xe8c070 : osc(ro, .3));
        }
        // cuellos y gorros
        v.parte(g + 10);
        if (pr == SUDADERA) {
            v.elipse(ho - 4.4, 0, zc + 16.2, 4.8, 7.6, 4.4, osc(ro, .06));
            v.elipse(ho + .6, 0, zc + 15.4, 6.2, 7, 2.4, ro, (x, y, z) -> x > .3 && Math.abs(y) < .5 - x * .1 && z > .1 ? osc(ro, .4) : ro);
            for (int l = -1; l <= 1; l += 2) {
                double zz = zc + 9 + (l > 0 ? 1 : 0);
                v.tubo(d(ho + 6, l * 2, zc + 15), d(ho + 6.5, l * 2.4, zz), .55, .55, r2);
                v.bola(ho + 6.5, l * 2.4, zz, .9, r2);
            }
        } else if (pr == ACOLCHADA || pr == CHALECO || pr == PANTS) {
            final int cu = pr == PANTS ? ro : osc(ro, .06);
            v.elipse(ho - .2, 0, zc + 16.8, 5.6, 6.2, 2.9, cu, (x, y, z) -> x > .55 && Math.abs(y) < .2 ? pr == PANTS && Math.abs(y) < .07 ? 0xd8dce8 : osc(ro, .35) : pr == PANTS && Math.abs(z + .1) < .18 ? r2 : cu);
        } else if (pr == MEZCLILLA || pr == CUADROS || pr == GABARDINA || pr == PIEL || pr == SACO) {
            for (int l = -1; l <= 1; l += 2) {
                final int cu = pr == SACO ? osc(ro, .15) : pr == CUADROS ? ro : cla(ro, pr == PIEL ? .08 : .14);
                v.tubo(d(ho + 1.5, l * 5, zc + 17), d(ho + 5.6, l * 2.7, zc + (pr == SACO || pr == GABARDINA || pr == PIEL ? 11.6 : 13.8)), 1.7, pr == SACO ? 1 : 1.3, cu);
            }
            v.elipse(ho - 1.6, 0, zc + 16.6, 4.4, 5.8, 1.9, pr == SACO ? osc(ro, .15) : pr == CUADROS ? ro : cla(ro, .14));
        } else if (pr == SUETER || pr == PLAYERA || pr == RAYAS || pr == VARSITY || pr == ARCOIRIS || pr == JERSEY) {
            final int cu = pr == JERSEY || pr == VARSITY ? r2 : pr == PLAYERA ? osc(ro, .14) : osc(ro, .18);
            v.elipse(ho + .2, 0, zc + 16.9, 4.6, 5.1, 1.5, cu, (x, y, z) -> pr == VARSITY && Math.abs(z) < .25 ? ro : frac(Volumen.angulo(y, x) * 3) < .3 ? osc(cu, .15) : cu);
        }
        v.parte(g + 3);
        if (de >= 0) {
            v.elipse(x0 + (cadera < 18 ? 7 : 4.6), 0, zc - 2.5, 2.6, 7.3, 8, de, (x, y, z) -> z < -.72 ? osc(de, .2) : Math.abs(y) > .9 ? osc(de, .2) : de);
        }
        if (mochila) {
            final int te = tela;
            v.parte(g + 11);
            v.elipse(x0 - 8.8, 0, zc + 9.5, 4.6, 7, 8.4, te, (x, y, z) -> Math.abs(z - .42) < .05 && x < 0 ? 0xd8dce8 : Math.abs(y) > .86 ? osc(te, .3) : te);
            v.elipse(x0 - 12, 0, zc + 6, 2.4, 5.2, 4, osc(te, .18), (x, y, z) -> Math.abs(z - .35) < .11 ? 0xffc840 : osc(te, .18));
            v.parte(g + 12);
            for (int l = -1; l <= 1; l += 2) v.tubo(d(ho - 3, l * 5, zc + 17), d(ho + 5.4, l * 5, zc + 11), 1.1, 1.1, osc(te, .25));
            v.parte(g + 3);
        }
        if (bolso >= 0) {
            final int bo = bolso;
            v.parte(g + 12);
            v.tubo(d(ho + 3.6, 5, zc + 16.4), d(ho + 5.6, -5.4, zc + 4), .7, .7, osc(bo, .3));
            v.caja(x0 - 1, -11.6, zc - 3, x0 + 7, -8, zc + 4, bo, cla(bo, .15), (x, y, z) -> z > .5 ? Math.abs(x - .5) < .1 && z < .66 ? 0xffc840 : osc(bo, .16) : bo);
            v.parte(g + 3);
        }
    }

    /** El dibujo de la prenda: x al frente (-1 a 1), y a la izquierda en unidades y h lo que sube desde la cadera (0 a 18). */
    private int pinta(int pr, int c1, int c2, int pl, int de, int piel, double x, double y, double h) {
        double a = Math.abs(y);
        boolean f = x > .15;
        switch (pr) {
            case SENCILLA:
                if (de >= 0) {
                    if (f && a < (h > 9.5 ? 3.9 : 6) && h < 14.5) {
                        if (h > 3.4 && h < 7.6 && a < 3.2) return h > 7 || a > 2.7 ? osc(de, .25) : cla(de, .08);
                        return h > 13.9 || a > (h > 9.5 ? 3.4 : 5.5) ? osc(de, .2) : de;
                    }
                    if (h > 12 && Math.abs(a - 3.6) < .7) return osc(de, .15);
                }
                if (pl >= 0 && f && a < 1.9 + (h - 6) * .1) return a > 1.4 + (h - 6) * .1 ? hilo(c1, .3) : pl;
                if (pl >= 0) return c1;
                if (f && h > 15.6) return piel;
                return f && a < .45 ? frac(h / 3) < .25 ? 0xfaf6f4 : osc(c1, .22) : c1;
            case PLAYERA:
                if (f && h > 16.6) return piel;
                return f ? estampa(c1, c2, y, h - 10) : c1;
            case SUDADERA:
                if (f && h > 2.4 && h < 7.8 && a < 5.4 - Math.max(0, h - 4.6) * .8) return a > 4.7 - Math.max(0, h - 4.6) * .8 || h > 7.2 ? osc(c1, .32) : cla(c1, .05);
                return f ? estampa == 5 ? c1 : estampa(c1, c2, y, h - 11) : c1;
            case CUADROS: {
                if (f && a < 1.5) return a > 1 ? osc(c1, .3) : pl >= 0 ? pl : 0xf6f0ee;
                boolean v = frac((f ? y : y + 1.4) / 4.4) < .42, w = frac(h / 4.4) < .42;
                if (f && y > 2.4 && y < 5.4 && Math.abs(h - 12.4) < .3) return osc(c1, .4);
                return v && w ? osc(c2, .25) : v || w ? Lienzo.mix(c1, c2, .5) : c1;
            }
            case TIRANTES:
                return a > 5 && h > 11 || a < 2.5 && h > (f ? 12.6 : 14.5) ? piel : a > 4.4 && h > 11 || a < 3 && h > (f ? 12.1 : 14) ? c2 : c1;
            case RAYAS:
                return frac(h / 4) < .42 ? c2 : c1;
            case SACO: {
                double b = (h - 5) * .4;
                if (f && a < 1 && h > 3 && h < 4.4) return 0xe8c070;
                if (!f || a > b + .8) return f && y > 3 && y < 5.4 && h > 11.6 && h < 12.8 ? 0xf6f0ee : f && a > 3 && a < 6 && Math.abs(h - 4) < .3 ? osc(c1, .35) : c1;
                return a > b ? osc(c1, .35) : a < .9 ? frac((h + y) / 2.2) < .4 ? cla(0xb83448, .2) : 0xb83448 : c2;
            }
            case VARSITY:
                if (f && a < 1.3) return a > .85 ? osc(c1, .35) : pl >= 0 ? pl : 0xf6f0ee;
                if (f && a < 2.2 && frac(h / 3.4) < .28) return 0xfff0d0;
                if (f && y > 2.9 && y < 6 && h > 9.4 && h < 13.2) return y > 3.9 && h > 10.5 && h < 12.1 ? c1 : c2;
                return f && y < -2.6 && y > -5.4 && Math.abs(h - 5 + y * .5 + 2) < .45 ? c2 : c1;
            case ACOLCHADA:
            case CHALECO: {
                if (f && a < 1.5) return a > 1 ? frac(h * 1.1) < .5 ? 0xf0f2fa : 0xa8acbc : pl >= 0 ? pl : 0x6a6c78;
                return f && Math.abs(a - 5) < .5 && h > 3.5 && h < 6.6 ? osc(c1, .3) : c1;
            }
            case MEZCLILLA: {
                int cl = cla(c1, .34);
                if (f && a < 1.6) return a > 1.1 ? osc(c1, .25) : pl >= 0 ? pl : 0xf6f0ee;
                if (f && a < 2.5 && frac(h / 3.2) < .26) return 0xe8b070;
                if (Math.abs(h - 13) < .28) return cl;
                if (f && a > 2.9 && a < 6) {
                    if (h > 8.8 && h < 12.7) return h > 11.1 ? h < 11.6 ? osc(c1, .35) : cla(c1, .1) : a < 3.3 || a > 5.6 || h < 9.2 ? cl : c1;
                }
                return f && Math.abs(a - 2.7 - h * .05) < .24 && h < 8.6 ? cl : c1;
            }
            case SUETER: {
                if (h > 9.2 && h < 13.4) {
                    double u = frac(y / 3.2 + .5) - .5, w = (h - 11.3) / 2.1;
                    if (Math.abs(Math.abs(w) - .92) < .14) return c2;
                    if (Math.abs(u) * 2.2 + Math.abs(w) < .68) return Math.abs(u) * 2.2 + Math.abs(w) < .28 ? c1 : c2;
                }
                return frac(y / 1.8 + .5) < .24 ? osc(c1, .16) : frac(h / 1.5 + (frac(y / 1.8 + .5) < .6 ? .5 : 0)) < .3 ? osc(c1, .07) : c1;
            }
            case GABARDINA:
                if (f && h > 11.5 && a < (h - 11.5) * .5) return 0x2c2a34;
                if (f && Math.abs(a - 2.2) < .6 && frac((h - 1.2) / 4) < .28) return osc(c1, .6);
                return f && Math.abs(y - .1) < .25 ? osc(c1, .3) : Math.abs(h - 13) < .26 && !f ? osc(c1, .25) : c1;
            case PANTS:
                if (f && a < .4) return 0xe4e8f0;
                return f && Math.abs(h - 11.5 + a * .5) < .5 ? c2 : f && Math.abs(a - 5) < .35 && h > 3 && h < 6 ? osc(c1, .3) : c1;
            case PIEL: {
                double b = y + (h - 8) * .28;
                if (f && h > 9 && Math.abs(b) < 1.3) return pl >= 0 ? pl : 0xf6f0ee;
                if (f && Math.abs(b - 1.5) < .34) return frac(h * 1.1) < .5 ? 0xf0f2fa : 0xa0a4b4;
                if (f && y < -2.6 && y > -5.6 && Math.abs(h - 10 - y * .3) < .32) return 0xd8dce8;
                return f && a > 3 && a < 5.8 && Math.abs(h - 4.6 - a * .2) < .32 ? 0xd8dce8 : c1;
            }
            case ARCOIRIS: {
                if (f && h > 16.6) return piel;
                double w = h - 9, an = Volumen.angulo(w, y) + Math.hypot(y, w) * .42 + (f ? 0 : 1.7);
                int k = (int) Math.floor(frac(an * .4775) * 6);
                return new int[]{0xff5c8c, 0xffa040, 0xffe058, 0x5cd890, 0x48b8f0, 0xa070f0}[k];
            }
            case JERSEY:
                if (f && h > 16.2 || a > 6.6 && h > 12) return f && h > 16.2 ? piel : c2;
                if (a > 6.2) return c2;
                if (f && h > 15.4) return c2;
                if (h < 1.4) return c2;
                return h > 5.4 && h < 12.6 && numero(f ? y : -y, h) ? c2 : c1;
            case VESTIDO:
                if (f && h > 15.2) return piel;
                if (h < 2.8) return c2;
                return h > 14.6 ? osc(c1, .2) : frac(y / 3.4) < .2 && frac(h / 3.4 + (frac(y / 6.8) < .5 ? .5 : 0)) < .22 ? c2 : c1;
            default:
                return c1;
        }
    }

    private static final int[] CIFRAS = {075557, 026227, 071747, 071317, 055711, 074717, 074757, 071111, 075757, 075717};

    /** Si el numero del jersey pinta ahi. */
    private boolean numero(double y, double h) {
        int n = Math.abs(numero) % 100, k = n > 9 ? 2 : 1;
        double tam = 1.25, u = (y / -tam) * -1 + (k * 4 - 1) / 2.;
        u = (k * 4 - 1) - u;
        int col = (int) Math.floor(u), ren = (int) Math.floor((12.4 - h) / tam);
        if (col < 0 || ren < 0 || ren > 4 || col >= k * 4 - 1 || col % 4 == 3) return false;
        int cifra = k == 2 && col < 4 ? n / 10 : n % 10;
        return (CIFRAS[cifra] >> (4 - ren) * 3 >> 2 - col % 4 & 1) == 1;
    }

    private int estampa(int c1, int c2, double y, double h) {
        double q = Math.hypot(y, h);
        switch (estampa) {
            case 0: return q < 2.9 ? q > 2.2 || Math.abs(h) < .4 ? c2 : Lienzo.mix(c1, c2, .55) : c1;
            case 1: {
                double b = Volumen.angulo(y, h), w = Math.abs(frac(b / 1.2566 + .5) - .5) * 2;
                return q < 3.5 - 1.9 * w ? c2 : c1;
            }
            case 2: {
                double u = Math.abs(y), w = h + .4;
                return Math.hypot(u - 1.3, w - .8) < 1.5 || u < 2.8 && w < .9 && w > -2.9 + u * 1.25 ? c2 : c1;
            }
            case 3: return h > -3.4 && h < 3.4 && (h > -.5 ? y > -.9 - h * .1 - .2 && y < 1.5 - (h - .2) * .1 && y + h * .45 > -.6 && y + h * .45 < 1.9 : y + h * .5 < .6 && y + h * .5 > -1.5) ? c2 : c1;
            case 4: return q < 3.2 ? Math.abs(Math.abs(y) - 1.1) < .5 && h > .2 && h < 1.7 || Math.abs(q - 2) < .4 && h < -.5 ? 0x2a1e20 : c2 : c1;
            default: return c1;
        }
    }

    private void brazos(Volumen v, int g, final int[] p) {
        final int pr = delantal >= 0 ? SENCILLA : prenda, r2 = ropa2, ro = ropa;
        final int manga = delantal >= 0 && playera >= 0 ? playera : pr == VARSITY || pr == CHALECO ? r2 : pr == TIRANTES ? p[0] : ro;
        double gordo = cuerpo == FUERTE ? 1.2 : cuerpo == DELGADO ? .88 : 1, ancho = cuerpo == FUERTE ? 1.3 : cuerpo == LLENITO ? 1 : cuerpo == DELGADO ? -.7 : 0;
        final boolean corta = pr == PLAYERA || pr == JERSEY || pr == VESTIDO || pr == TIRANTES || pr == ARCOIRIS || pr == SENCILLA && mujer && falda >= 0;
        if (pr == ACOLCHADA) gordo *= 1.18;
        if (pr == SUDADERA || pr == SUETER) gordo *= 1.07;
        for (int s = 0; s < 2; s++) {
            final double l = s == 0 ? -1 : 1;
            v.parte(g + 4 + s);
            double[] h = {avance + inclina * .9, l * ((mujer ? 7.9 : 8.8) + ancho), cadera + 14}, m = {avance + manos[s][0], manos[s][1], manos[s][2] + cadera - 19.5};
            double[] c = dobla(h, m, 7.75, -.5, l * .9, -.6);
            if (pr == PIEL) v.lustre = .45;
            final double ge = gordo;
            if (corta) {
                v.tubo(h, c, 3 * gordo, 2.6 * gordo, p[0]);
                if (pr != TIRANTES) v.tubo(h, d(h[0] + (c[0] - h[0]) * .72, h[1] + (c[1] - h[1]) * .72, h[2] + (c[2] - h[2]) * .72), 3.7 * gordo, 3.8 * gordo, manga, (f, x, y, z) -> pr == JERSEY ? f > .98 ? 0xd8d4e0 : 0xfaf6f4 : pr == ARCOIRIS ? new int[]{0xff5c8c, 0xffe058, 0x48b8f0, 0xa070f0}[(int) (frac(f * 1.3 + .1) * 4)] : f > .98 ? osc(manga, .2) : manga);
            } else v.tubo(h, c, 3.6 * gordo, 3.3 * gordo, manga, (f, x, y, z) -> manga(pr, manga, ro, r2, f * .5, x, y * l, z));
            double[] k = {m[0] + (c[0] - m[0]) * .26, m[1] + (c[1] - m[1]) * .26, m[2] + (c[2] - m[2]) * .26};
            if (corta) v.tubo(c, k, 2.4 * Math.min(1.1, ge), 2.1, p[0]);
            else {
                v.tubo(c, k, 3.2 * Math.min(1.16, gordo), 2.9 * Math.min(1.12, gordo), manga, (f, x, y, z) -> manga(pr, manga, ro, r2, .5 + f * .5, x, y * l, z));
                final int pu = pr == RAYAS || pr == VARSITY ? pr == VARSITY ? ro : r2 : pr == MEZCLILLA ? cla(manga, .2) : pr == SACO ? 0xf6f0ee : osc(manga, .2);
                v.tubo(k, d(k[0] + (m[0] - k[0]) * .3, k[1] + (m[1] - k[1]) * .3, k[2] + (m[2] - k[2]) * .3), 2.9, 2.7, pu, (f, x, y, z) -> pr == VARSITY && f > .3 && f < .7 ? r2 : pu);
            }
            v.lustre = 0;
            // mano con pulgar
            v.bola(m[0], m[1], m[2], 2.7, p[0]);
            v.bola(m[0] + 1.3, m[1] - l * 1.9, m[2] + .9, 1.25, p[0]);
        }
        if (objeto == NADA) return;
        v.parte(g + 9);
        cosa(v, objeto, avance + manos[0][0], manos[0][1], manos[0][2] + cadera - 19.5);
    }

    private static int manga(int pr, int c, int ro, int r2, double f, double x, double y, double z) {
        switch (pr) {
            case ACOLCHADA: return frac(f * 5) < .16 ? osc(c, .32) : c;
            case RAYAS: return frac(f * 4) < .42 ? r2 : c;
            case PANTS: return y > .55 && Math.abs(y - .8) > .07 ? r2 : c;
            case CUADROS: {
                boolean a = frac(f * 4.2) < .42, b = Math.abs(x) < .35;
                return a && b ? osc(r2, .25) : a || b ? Lienzo.mix(c, r2, .5) : c;
            }
            case SUETER: return frac(Volumen.angulo(z, x) * 1.9) < .22 ? osc(c, .14) : c;
            case MEZCLILLA: return Math.abs(f - .06) < .02 ? cla(c, .34) : y > .9 ? osc(c, .2) : c;
            case GABARDINA: return Math.abs(f - .86) < .03 ? osc(c, .35) : c;
            default: return Math.abs(f - .5) < .025 && x > 0 || Math.abs(f - .42) < .02 && x > .3 ? osc(c, .18) : c;
        }
    }

    static void cosa(Volumen v, int o, double x, double y, double z) {
        if (o == TAZA) {
            v.cilindro(x + 2, y + 2, z - 1, z + 4.5, 2.6, 3.3, 0xf6f0ee, 0x6a3a26);
        } else if (o == VASO) {
            v.cilindro(x + 2, y + 1.5, z - 2.5, z + 5.5, 2.3, 3, 0xf4ece4, 0xf4ece4);
            v.cilindro(x + 2, y + 1.5, z - .6, z + 2.8, 2.7, 3.05, 0xa06c44, 0xa06c44);
            v.cilindro(x + 2, y + 1.5, z + 5.5, z + 6.8, 3.3, 3, 0x2c2426, 0x3c3236);
        } else if (o == CHAROLA) {
            v.cilindro(x + 5, y + 5, z + 2, z + 3.4, 9, 9.6, 0xa06a3c, 0xd09a60);
            v.cilindro(x + 2, y + 2, z + 3.4, z + 8, 2.3, 3, 0xf6f0ee, 0x6a3a26);
            v.cilindro(x + 8, y + 8, z + 3.4, z + 8, 2.3, 3, 0xf6f0ee, 0x6a3a26);
        } else if (o == LIBRO) {
            v.caja(x + 1, y - 1, z - 2, x + 2.6, y + 13, z + 8, 0xb03a48);
            v.caja(x - .4, y - .2, z - 1.4, x + 1, y + 12, z + 7.4, 0xf4ecd8);
        } else if (o == CELULAR) {
            v.caja(x + 1, y - 1.5, z, x + 2, y + 2.5, z + 7, 0x26222e);
        } else if (o == PASTEL) {
            pastel(v, x + 5, y + 6, z + 1, 1, true);
        } else if (o == PESA) {
            v.tubo(new double[]{x, y - 6, z}, new double[]{x, y + 6, z}, 1.2, 1.2, 0x8a8c98);
            for (int l = -1; l <= 1; l += 2) for (int i = 0; i < 2; i++) v.elipse(x, y + l * (5 + i * 2.2), z, 3.9 - i * .9, 1.3, 3.9 - i * .9, 0x3a3a46);
        } else if (o == PALOMITAS) {
            v.caja(x + 1, y - 2, z - 3, x + 7, y + 5, z + 5, 0xf6f0ee, 0xf6f0ee, new Volumen.Tela() {
                public int color(double X, double Y, double Z) { return ((int) ((X < .999 ? X : Y) * 5) & 1) == 0 ? 0xd83848 : 0xf6f0ee; }
            });
            for (int i = 0; i < 9; i++) v.bola(x + 2 + i % 3 * 2, y - .6 + i / 3 * 2.2, z + 5.4 + i % 2 * .9, 1.6, i % 4 == 1 ? 0xffe08a : 0xfff6da);
        } else if (o == TACO) {
            for (int i = 0; i < 4; i++) v.bola(x + 2.4, y - 2.4 + i * 1.9, z + 2.6, 1.7, i % 2 == 0 ? 0xb8502c : 0x5cae48);
            v.elipse(x + 1.2, y + .4, z + 1, 1.3, 4.8, 3.2, 0xf0c468);
            v.elipse(x + 3.6, y + .4, z + 1, 1.3, 4.8, 3.2, 0xf0c468);
        } else if (o == PIZZA) {
            rebanada(v, x + 1, y + .6, z + 1.6);
        } else if (o == REFRESCO) {
            v.cilindro(x + 1.5, y + 1, z - 3.5, z + 4, 2.2, 2.2, 0xe04848, 0xe04848);
            v.cilindro(x + 1.5, y + 1, z + 4, z + 8, 1.9, .9, 0xe04848, 0xfff0d0);
        } else if (o == NIEVE) {
            v.cilindro(x + 1.5, y + 1, z - 3, z + 3.5, .6, 2.8, 0xd89a50, 0xd89a50);
            v.bola(x + 1.5, y + 1, z + 5, 3.1, 0xff9ab8);
            v.bola(x + 1.5, y + 1, z + 8.6, 2.5, 0xfff2da);
        } else if (o == TIJERAS) {
            v.tubo(new double[]{x, y, z}, new double[]{x + 7, y + 2.4, z + 1}, .7, .5, 0xd8dce8);
            v.tubo(new double[]{x, y + 2, z}, new double[]{x + 7, y - .4, z + 1}, .7, .5, 0xd8dce8);
        } else if (o == CUCHILLO) {
            v.caja(x, y - .6, z + 1, x + 3, y + .8, z + 15, 0xd8dce8);
        } else if (o == ESPATULA) {
            v.tubo(new double[]{x, y, z}, new double[]{x + 9, y + 1, z - 6}, .8, .8, 0x8a8c98);
            v.caja(x + 8, y - 1.6, z - 8, x + 12, y + 3.6, z - 6.4, 0xb8bcc8);
        } else if (o == TABLA) {
            v.caja(x + 1, y - 2, z - 3, x + 2.4, y + 9, z + 10, 0xa8703c);
            v.caja(x - .2, y - 1, z - 2, x + 1, y + 8, z + 8.4, 0xf6f0ee);
        } else if (o == BOLSA) {
            v.caja(x - 3, y - 2.5, z - 12, x + 4, y + 2.5, z - 2, 0xd8a468);
        }
    }

    static void pastel(Volumen v, double x, double y, double z, double e, boolean prendidas) {
        v.cilindro(x, y, z, z + 1, 9.5 * e, 10 * e, 0xd8d0d8, 0xf4eef2);
        v.cilindro(x, y, z + 1, z + 7 * e, 7.6 * e, 7.6 * e, 0xff9ab8, 0xfff2f4);
        v.cilindro(x, y, z + 3.2 * e, z + 4.6 * e, 7.8 * e, 7.8 * e, 0xfff2f4, 0xfff2f4);
        for (int i = 0; i < 6; i++) v.bola(x + Math.cos(i * 1.047) * 5.8 * e, y + Math.sin(i * 1.047) * 5.8 * e, z + 7.4 * e, 1.3 * e, 0xe83c58);
        int[] c = {0x58b4f0, 0xffd048, 0x78d088};
        for (int i = 0; i < 3; i++) {
            double a = i * 2.094 + .5, cx = x + Math.cos(a) * 2.8 * e, cy = y + Math.sin(a) * 2.8 * e;
            v.cilindro(cx, cy, z + 7 * e, z + 12.5 * e, .9 * e, .9 * e, c[i], c[i]);
            if (!prendidas) continue;
            v.brilla = true;
            v.elipse(cx, cy, z + 14.4 * e, 1.1 * e, 1.1 * e, 2 * e, 0xffe070);
            v.brilla = false;
        }
    }

    private void cabeza(final Volumen v, int g, final int[] p, final int sombra, double hx, double dz) {
        v.parte(g + 6);
        // la cara se asoma un poco hacia quien la ve
        double ve = v.camara() - cabezaGiro;
        ve = Math.abs(ve) < 1.9 ? ve * .42 * Math.min(1, (1.9 - Math.abs(ve)) * 1.6) : 0;
        final double c = Math.cos(cabezaGiro + ve), s = Math.sin(cabezaGiro + ve), z = ZC + dz - cabezaBaja;
        v.relleno = .34;
        final int linea = 0x1c1016, ceja = pelo == PELON ? 0x2e1f1c : Lienzo.mix(tinte, 0x120a10, .5), labio = Lienzo.mix(p[2], 0x8a2430, mujer ? .7 : .45);
        final int marco = armazon >= 0 ? armazon : 0x241a22, barbaColor = pelo == PELON ? 0x2e211e : Lienzo.mix(tinte, 0x120a10, .25);
        final int rubor = Lienzo.mix(p[0], 0xff4c5c, .26), iris = brillo(p[0]) > 190 ? 0x6a3c28 : 0x50301f;
        v.elipse(hx, 0, z, 10.8, 11, 10.6, p[0], (X, Y, zz) -> {
            double x = X * c + Y * s, y = -X * s + Y * c, a = Math.abs(y);
            if (x > .15) {
                if (lentes || negros) {
                    double lu = (a - .35) / .2, lv = (zz - .12) / .24, q = Math.pow(Math.abs(lu), 3) + Math.pow(Math.abs(lv), 3);
                    if (q < 1) {
                        if (q > .5) return marco;
                        if (negros) return lv - (y > 0 ? lu : -lu) > .75 ? 0x6a6880 : 0x1c1822;
                    } else if (a < .2 && Math.abs(zz - .2) < .045 || a > .5 && Math.abs(zz - .2) < .045) return marco;
                }
                double ey = (y - (y > 0 ? .36 : -.36)) / .165, ev = (zz - .1) / .25, q = ey * ey * ey * ey + ev * ev;
                if (q < 1) {
                    if (cerrados) return Math.abs(ev + .3 - ey * ey * .35) < .24 ? linea : p[0];
                    if (Math.hypot(ey + .3, (ev - .4) * 1.2) < .42) return 0xffffff;
                    if (ev > .62) return linea;
                    double fuera = y > 0 ? ey : -ey;
                    if (fuera > .5 && ev < .5) return 0xfbf6f4;
                    return ev < -.3 ? iris : 0x24141a;
                }
                if (mujer && !cerrados && ev > .2 && ev < .95 && (y > 0 ? ey : -ey) > .8 && (y > 0 ? ey : -ey) < 1.5) return linea;
                double en = (sonrie ? .47 : .43) - (a - .35) * (a - .35) * 1.6 + (sonrie ? 0 : (a - .35) * -.12);
                if (a > .17 && a < .53 && zz > en && zz < en + (mujer ? .07 : .115)) return ceja;
                double my = zz + .31;
                if (habla) {
                    if (a * a / .0225 + my * my / .009 < 1) return my < -.03 ? 0xe8606c : 0x6a1c28;
                } else if (sonrie) {
                    double b = a * a * 2.2;
                    if (a < .2 && my > b - .11 && my < .05) return my > .0 ? 0xfffaf4 : my > b - .06 ? 0xfffaf4 : labio;
                } else if (a < .13 && Math.abs(my - a * a * 2) < .034) return labio;
                if (mujer && !habla && a < .07 && my < -.05 && my > -.1) return Lienzo.mix(p[0], labio, .5);
                if (a < .06 && zz > -.13 && zz < -.05) return sombra;
                if (a > .5 && a < .74 && Math.hypot((a - .61) * 1.1, zz + .17) < .1) return rubor;
            }
            if (barba > 2) {
                if (x > .2 && a < .3 && zz > -.25 - a * .35 && zz < -.13 - a * .25) return barbaColor;
                return barba == 4 && x > .1 && a < .25 && zz < -.4 && zz > -.85 ? barbaColor : p[0];
            }
            if (barba > 0 && x > -.15) {
                double b = a > .8 ? .22 : a > .5 ? -.3 + (a - .5) * 1.5 : a > .3 ? -.3 : -.44;
                boolean bigote = a < .31 && zz < -.15 - a * .25 && zz > -.25 - a * .6;
                if (zz < b || bigote) return barba == 2 ? barbaColor : Lienzo.mix(p[0], barbaColor, .42);
            }
            return p[0];
        });
        for (int l = -1; l <= 1; l += 2) {
            double ox = -s * l * 10.8, oy = c * l * 10.8;
            if (!tapaOrejas()) {
                v.elipse(hx + ox, oy, z + .6, 2.2, 2.1, 3.1, p[0]);
                v.elipse(hx + ox * 1.07 + .9 * c, oy * 1.07 + .9 * s, z + .5, 1.2, 1.3, 1.9, sombra);
            }
            if (aretes) v.bola(hx + ox * 1.06, oy * 1.06, z - 3.4, 1.1, 0xffc840);
        }
        int so = pelo == GORRA ? CACHUCHA : pelo == GORRO ? TEJIDO : sombrero;
        v.relleno = .1;
        v.parte(g + 7);
        if (pelo != PELON) peinado(v, p[0], so != SIN && so < CORONA, hx, z, c, s);
        if (fiesta) {
            final int te = tela;
            v.parte(g + 12);
            v.cilindro(hx, 0, z + 10.5, z + 24, 6, .4, te, te);
            v.bola(hx, 0, z + 24.5, 2, 0xfff0a0);
        }
        if (so != SIN) {
            v.parte(g + 8);
            sombrero(v, so, pelo == GORRA || pelo == GORRO ? tela : tocado, hx, z, c, s);
        }
        if (audifonos) {
            final int au = colorAudifonos;
            v.parte(g + 13);
            double alto = so == SIN || so >= CORONA ? 0 : 1;
            v.elipse(hx, 0, z + 1, 13.4 + alto, 13.8 + alto, 14 + alto, osc(au, .2), (X, Y, zz) -> Math.abs(X * c + Y * s) < .1 && zz > 0 ? zz > .8 ? osc(au, .45) : au : -1);
            for (int l = -1; l <= 1; l += 2) {
                double ox = -s * l, oy = c * l;
                v.elipse(hx + ox * 12, oy * 12, z + .5, 3.9 + Math.abs(ox), 2.4 + Math.abs(ox) * 1.5, 4.9, 0x2a2630);
                v.elipse(hx + ox * 13.6, oy * 13.6, z + .5, 3.4, 1.8 + Math.abs(ox) * 1.6, 4.2, au, (x, y, zz) -> Math.hypot(x, zz) < .36 ? cla(au, .45) : au);
            }
        }
    }

    private boolean tapaOrejas() {
        return pelo == LARGO || pelo == MELENA || pelo == RASTAS || pelo == AFRO || pelo == FLECO || pelo == ONDAS;
    }

    /** Un mechon que pasa por esos puntos, medidos desde el centro de la cabeza, y se adelgaza. */
    private static void mechon(Volumen v, double hx, double z, double c, double s, double r0, double r1, int color, double... q) {
        int n = q.length / 3;
        for (int i = 0; i + 1 < n; i++) {
            double a = r0 + (r1 - r0) * i / (n - 1), b = r0 + (r1 - r0) * (i + 1) / (n - 1);
            v.tubo(d(hx + q[i * 3] * c - q[i * 3 + 1] * s, q[i * 3] * s + q[i * 3 + 1] * c, z + q[i * 3 + 2]), d(hx + q[i * 3 + 3] * c - q[i * 3 + 4] * s, q[i * 3 + 3] * s + q[i * 3 + 4] * c, z + q[i * 3 + 5]), a, b, color);
        }
    }

    /** tapa: trae algo encima, asi que no se dibuja lo que se levanta. c y s: coseno y seno de hacia donde voltea la cabeza. */
    private void peinado(Volumen v, final int cuero, boolean tapa, double hx, double z, final double c, final double s) {
        final int pe = pelo, t = tinte, te = tela, claro = cla(t, brillo(t) < 60 ? .17 : .22), oscuro = osc(t, .3);
        final boolean largo = pe == LARGO || pe == ONDAS || pe == MELENA, ras = pe == RAPADO || pe == MOHICANO, chino = pe == RIZADO || pe == AFRO;
        final boolean corto = pe == CORTO || pe == COPETE || pe == RIZADO || pe == GORRA || pe == GORRO;
        final int base = ras ? Lienzo.mix(cuero, t, .6) : t;
        double r = ras ? -.5 : pe == AFRO ? 2.6 : 0;
        v.elipse(hx - .5 * c, -.5 * s, z + .6, 11.5 + r, 11.8 + r, 11.7 + r, base, (X, Y, zz) -> {
            double x = X * c + Y * s, y = -X * s + Y * c, a = Math.abs(y);
            double f = .16 + .5 * x + (x > .3 ? .06 * Volumen.seno(y * 11) : 0);
            if (largo) f = x > .2 ? .68 - a * .75 + .1 * (x - .2) : -.9;
            if (pe == FLECO) f = x > .2 ? a < .62 ? .44 + .035 * Volumen.seno(y * 17) : -.3 : -.9;
            if (pe == RASTAS || pe == TRENZAS) f = x > .3 ? .56 - a * .24 : pe == RASTAS ? -.5 : f;
            if (pe == CHONGUITOS || pe == COLETA || pe == CHONGO) f = x > .2 ? .6 - a * .42 : -.42;
            if (pe == AFRO) f = x > .25 ? .55 - a * .6 : -.55;
            if (x < 0) f = Math.max(f, corto || ras ? -.34 : -.55);
            if (zz < f) return -1;
            if (ras) return base;
            double an = Volumen.angulo(y, x + .25);
            if (corto && zz < .24 && x < .5) return Lienzo.mix(cuero, t, zz < -.05 ? .55 : .8);          // degradado
            if (pe == TRENZAS && a < .035) return Lienzo.mix(cuero, t, .4);
            if (chino) {
                double m = Volumen.seno(an * 11 + 2.2 * Volumen.seno(zz * 13)) + Volumen.seno(zz * 15 + 2 * Volumen.seno(an * 9));
                return m > 1.05 ? claro : m < -.8 ? oscuro : t;
            }
            double m = Volumen.seno(an * 13 + 1.4 * Volumen.seno(zz * 5 + an * 3)), luz = zz - .66 - .07 * Volumen.seno(an * 10);
            if (Math.abs(luz) < .075 && x > -.5 && m > -.55) return claro;
            return m < -.78 ? oscuro : t;
        });
        if (pe == CORTO) {
            if (!tapa) for (int i = -3; i <= 3; i++) mechon(v, hx, z, c, s, 3, .5, (i & 1) == 0 ? t : claro, 3, i * 2.9, 10.2, 8, i * 3 + .8, 9.6, 10.9, i * 3 + 1.8, 7 - Math.abs(i) * .5);
        } else if (pe == LARGO || pe == ONDAS || pe == FLECO) {
            v.elipse(hx - 4.4 * c, -4.4 * s, z - 8.5, 6.8, 10.4, 14, t, (X, Y, zz) -> Volumen.seno(Volumen.angulo(Y, X) * 12 + zz * (pe == ONDAS ? 5 : 1)) < -.7 ? oscuro : Volumen.seno(Volumen.angulo(Y, X) * 9 + zz * 3 + 1) > .88 ? claro : t);
            for (int l = -1; l <= 1; l += 2) {
                double w = pe == ONDAS ? 1.7 : .3;
                mechon(v, hx, z, c, s, 3.1, 1, t, 4.6, l * 7.4, 7.4, 4.2, l * 10, 2.6, 4 + w, l * 10.6, -3, 3.4 - w, l * 9.6, -9, 4 + w, l * 9.2, -15, 2.6, l * 7.8, -19);
                mechon(v, hx, z, c, s, 2.9, .8, claro, .4, l * 9.6, 6, .4, l * 11.4, 0, .8 - w * .6, l * 12, -6, .6 + w, l * 11.2, -12, -.4, l * 10, -18);
                mechon(v, hx, z, c, s, 3, 1, t, -3, l * 10.6, 0, -3.4, l * 11.6, -8, -4, l * 10.2, -17);
            }
        } else if (pe == MELENA) {
            v.elipse(hx - 2.5 * c, -2.5 * s, z - 2.6, 9.6, 12, 9.6, t, (X, Y, zz) -> Volumen.seno(Volumen.angulo(Y, X) * 13) < -.72 ? oscuro : t);
            for (int l = -1; l <= 1; l += 2) {
                mechon(v, hx, z, c, s, 3.4, 2.4, t, 4, l * 8, 8, 4.6, l * 10.6, 3, 5, l * 11.4, -3, 5.6, l * 10.2, -9);
                mechon(v, hx, z, c, s, 3, 2.2, claro, 1, l * 9.8, 6, 1, l * 11.6, 1, 1.6, l * 12.4, -5, 2, l * 11.4, -10);
            }
        } else if (pe == CHONGO) {
            if (tapa) v.bola(hx - 11.5 * c, -11.5 * s, z - 3, 4.6, t);
            else {
                v.elipse(hx - 5 * c, -5 * s, z + 13.6, 5.6, 5.6, 5, t, (X, Y, zz) -> Volumen.seno(Volumen.angulo(Y, X) * 5 + zz * 6) < -.6 ? oscuro : t);
                v.elipse(hx - 4.4 * c, -4.4 * s, z + 10.4, 4.4, 4.4, 1.3, te);
            }
            for (int l = -1; l <= 1; l += 2) mechon(v, hx, z, c, s, 1.3, .4, t, 7.6, l * 7.2, 6, 8.2, l * 8.4, -1, 7.4, l * 8.4, -6);
        } else if (pe == CHONGUITOS) {
            for (int l = -1; l <= 1; l += 2) {
                double bx = tapa ? -3 : -1.5, by = l * (tapa ? 9.5 : 9), bz = tapa ? -6 : 11.6;
                v.elipse(hx + bx * c - by * s, bx * s + by * c, z + bz, tapa ? 3.8 : 5.4, tapa ? 3.8 : 5.4, tapa ? 3.6 : 5, t, (X, Y, zz) -> {
                    double m = Volumen.seno(Volumen.angulo(zz, Y) * 3 + Math.hypot(Y, zz) * 9);
                    return m < -.62 ? oscuro : m > .86 ? claro : t;
                });
                mechon(v, hx, z, c, s, 2.2, .5, claro, 7.4, l * 7.6, 6.6, 8.4, l * 8.6, -1, 7.6, l * 8.4, -8);
            }
            if (!tapa) for (int i = -2; i <= 2; i++) mechon(v, hx, z, c, s, 2.5, .6, (i & 1) == 0 ? t : claro, 5, i * 2.6, 9.8, 9.2, i * 3.1, 7.8, 10.6, i * 3.3, 5.2 - Math.abs(i) * .5);
        } else if (chino) {
            int n = pe == AFRO ? 44 : 26;
            double R = pe == AFRO ? 14.2 : 11.2, b = pe == AFRO ? 3.7 : 3.2;
            for (int i = 0; i < n; i++) {
                double a = i * 2.4, e = 1 - i / (double) n * (pe == AFRO ? 1.5 : .95), q = Math.sqrt(Math.max(0, 1 - e * e)), x = Math.cos(a) * q, y = Math.sin(a) * q;
                if (x > .3 && e < (pe == AFRO ? .58 : .5) || tapa && e > .1 || pe == RIZADO && e < .22 && x < .1) continue;
                v.bola(hx + (x * c - y * s) * R, (x * s + y * c) * R, z + 1.6 + e * (R + .2), b, i % 4 == 0 ? claro : i % 4 == 2 ? osc(t, .12) : t);
            }
        } else if (pe == COLETA) {
            double alto = tapa ? -3 : 8;
            mechon(v, hx, z, c, s, 3.4, 1, t, -9.5, 0, alto, -15, 0, alto + 1, -18, 1.4, alto - 7, -16.6, -1.2, alto - 15, -18, .6, alto - 21);
            mechon(v, hx, z, c, s, 2.4, .8, claro, -11, 1.6, alto, -15, 2, alto, -17, 3, alto - 8, -15.6, 1, alto - 16);
            v.bola(hx - 10.4 * c, -10.4 * s, z + alto, 2.9, te);
            for (int l = -1; l <= 1; l += 2) mechon(v, hx, z, c, s, 1.5, .4, t, 7.4, l * 7.6, 6.4, 8.2, l * 8.8, 0, 7, l * 8.8, -6);
        } else if (pe == COPETE) {
            if (!tapa) for (int i = -2; i <= 2; i++) {
                mechon(v, hx, z, c, s, 3.6, .9, (i & 1) == 0 ? t : claro, 1, i * 3.2, 11, 7, i * 3.3 + .6, 13.4 - Math.abs(i) * .6, 11.4, i * 3.4 + 2, 12.4 - Math.abs(i), 12, i * 3.4 + 3.4, 9.6 - Math.abs(i));
                mechon(v, hx, z, c, s, 3.4, 1.4, t, 2, i * 3.3, 11.4, -5, i * 3.4, 10.8, -9.6, i * 3, 6.4);
            }
        } else if (pe == MOHICANO) {
            if (!tapa) for (int i = 1; i < 9; i++) {
                double a = .1 + i * .31, x = Math.cos(a) * 10.4, zz = Math.sin(a) * 10.4;
                mechon(v, hx, z, c, s, 3, .5, (i & 1) == 0 ? claro : t, x, 0, zz, x * 1.3, .5, zz * 1.34, x * 1.52 - 1.6, 0, zz * 1.62 + 1);
            }
        } else if (pe == RASTAS) {
            for (int i = 0; i < 19; i++) {
                double a = Math.PI * (.3 + 1.4 * i / 18.0), x = Math.cos(a), y = Math.sin(a), l = 8 + i * 7 % 5;
                mechon(v, hx, z, c, s, 2, 1.5, i % 3 == 0 ? claro : i % 3 == 1 ? t : osc(t, .14), x * 7, y * 7, 9.6, x * 11.6, y * 11.6, 5, x * 13.2, y * 13, -2, x * 12.6, y * 12.4, -l);
            }
            if (!tapa) for (int i = -2; i <= 2; i++) mechon(v, hx, z, c, s, 2, 1.4, (i & 1) == 0 ? claro : t, 1, i * 3, 11.8, 7.6, i * 3.6, 11, 11.4, i * 4.1, 6.4);
        } else if (pe == TRENZAS) {
            for (int l = -1; l <= 1; l += 2) for (int i = 0; i < 7; i++) {
                double x = 1 + i * .7, y = l * (11 - i * .45);
                v.elipse(hx + x * c - y * s, x * s + y * c, z - 2 - i * 3.1, 2.9 - i * .14, 2.9 - i * .14, 2.2, i == 6 ? te : (i & 1) == 0 ? claro : t);
            }
        } else if (pe == MULLET) {
            v.elipse(hx - 7.5 * c, -7.5 * s, z - 6.5, 4.6, 8.6, 10, t, (X, Y, zz) -> Volumen.seno(Y * 15) < -.6 ? oscuro : t);
            for (int l = -2; l <= 2; l++) mechon(v, hx, z, c, s, 2.6, .6, (l & 1) == 0 ? t : claro, -8, l * 4, -4, -11, l * 4, -11, -10.4, l * 4.2, -18);
            if (!tapa) for (int i = -2; i <= 2; i++) mechon(v, hx, z, c, s, 2.8, .6, (i & 1) == 0 ? claro : t, 3, i * 3.2, 10.6, 8.2, i * 3.3, 9, 10.8, i * 3.4 - .8, 5.8);
        }
    }

    private static void sombrero(Volumen v, final int so, final int te, double hx, double z, final double c, final double s) {
        final int oscuro = Lienzo.mix(te, 0x100810, .28);
        if (so == CACHUCHA || so == CACHUCHA_ATRAS || so == TEJIDO) {
            v.elipse(hx - .3 * c, -.3 * s, z + 1, 12.4, 12.7, 12.8, te, new Volumen.Tela() {
                public int color(double X, double Y, double zz) {
                    double x = X * c + Y * s, y = -X * s + Y * c;
                    if (zz < .16) return -1;
                    double an = Volumen.angulo(y, x);
                    if (so == TEJIDO) return zz < .44 ? ((int) Math.floor(an * 6) & 1) == 0 ? Lienzo.mix(te, 0xffffff, .34) : Lienzo.mix(te, 0xffffff, .16) : ((int) Math.floor(an * 6) & 1) == 0 ? te : Lienzo.mix(te, 0x100810, .14);
                    if (so == CACHUCHA_ATRAS && x > .4 && zz < .42 - Math.abs(y) * .5) return zz > .36 - Math.abs(y) * .5 || zz < .24 ? oscuro : -1;
                    if (so == CACHUCHA && x > .6 && Math.hypot(y, zz - .46) < .2) return Math.hypot(y, zz - .46) < .12 ? te : 0xfaf6f4;
                    if (zz > .965) return 0xfaf6f4;
                    return frac(an / 1.0472 + .5) < .05 || zz < .2 ? oscuro : Math.abs(zz - .74) < .02 && frac(an * 1.91) < .1 ? oscuro : te;
                }
            });
            double d = so == CACHUCHA ? 12.5 : -12.5;
            if (so == TEJIDO) v.bola(hx, 0, z + 15, 3.6, Lienzo.mix(te, 0xffffff, .5));
            else {
                v.elipse(hx + d * .9 * c, d * .9 * s, z + 3.5, 8, 8.4, 1.7, Lienzo.mix(te, 0x100810, .16), (X, Y, zz) -> zz < -.1 ? Lienzo.mix(te, 0x100810, .5) : Math.hypot(X, Y) > .9 ? Lienzo.mix(te, 0x100810, .34) : Lienzo.mix(te, 0x100810, .1));
            }
        } else if (so == VAQUERO) {
            v.cilindro(hx, 0, z + 5.6, z + 7, 15.5, 16.6, oscuro, te);
            v.cilindro(hx, 0, z + 7, z + 9, 11.4, 11.1, 0x4a2c20, 0x4a2c20);
            v.cilindro(hx, 0, z + 9, z + 16, 11, 8.6, te, oscuro);
            for (int l = -1; l <= 1; l += 2) v.elipse(hx - s * l * 4.6, c * l * 4.6, z + 16, 7, 4.2, 3, te);
        } else if (so == BOINA) {
            v.elipse(hx - 1.5 * c, -1.5 * s, z + 8.6, 13.4, 14, 5.4, te);
            v.cilindro(hx, 0, z + 4, z + 6.5, 12.2, 12.2, oscuro, oscuro);
            v.bola(hx - 1.5 * c, -1.5 * s, z + 14.3, 1.5, oscuro);
        } else if (so == PESCADOR) {
            v.cilindro(hx, 0, z + 3.4, z + 7, 16, 12.4, oscuro, te);
            v.cilindro(hx, 0, z + 7, z + 14, 12.2, 10.4, te, te);
        } else if (so == CORONA) {
            v.cilindro(hx, 0, z + 8, z + 11.5, 9.6, 10, te, oscuro);
            for (int i = 0; i < 8; i++) {
                double x = Math.cos(i * Math.PI / 4) * 9.2, y = Math.sin(i * Math.PI / 4) * 9.2, X = hx + x * c - y * s, Y = x * s + y * c;
                v.tubo(new double[]{X, Y, z + 11}, new double[]{X, Y, z + 15.5}, 2.1, .7, te);
                v.bola(X, Y, z + 16.4, 1.3, (i & 1) == 0 ? 0xe83c58 : 0x58b4f0);
            }
        } else if (so == GATO) {
            for (int l = -1; l <= 1; l += 2) {
                double y = l * 7;
                v.cilindro(hx - y * s, y * c, z + 8, z + 18, 4.4, .5, te, te);
                v.cilindro(hx + 1.9 * c - y * s, 1.9 * s + y * c, z + 8.5, z + 15, 2.7, .3, 0xff9ab8, 0xff9ab8);
            }
        } else if (so == MONO) {
            double y = 5.5, X = hx + 3 * c - y * s, Y = 3 * s + y * c;
            for (int l = -1; l <= 1; l += 2) v.elipse(X - s * l * 4.2, Y + c * l * 4.2, z + 13, 2.6, 4, 3.6, te);
            v.bola(X + c, Y + s, z + 13, 2.2, oscuro);
        }
    }
}
