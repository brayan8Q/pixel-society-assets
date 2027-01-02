package com.pixelsociety.fondovivo;

/** Una persona 2.5D: como se ve y como se pone. Medidas en pixeles; x al frente, y a su izquierda, z arriba. */
final class Persona {
    static final int PELON = 0, CORTO = 1, LARGO = 2, CHONGO = 3, RIZADO = 4, COLETA = 5, GORRA = 6, GORRO = 7, COPETE = 8,
            RAPADO = 9, MELENA = 10, TRENZAS = 11, RASTAS = 12, AFRO = 13, MOHICANO = 14, CHONGUITOS = 15, FLECO = 16, ONDAS = 17, MULLET = 18;
    /** Lo que trae en la cabeza, encima de cualquier peinado. */
    static final int SIN = 0, CACHUCHA = 1, CACHUCHA_ATRAS = 2, TEJIDO = 3, VAQUERO = 4, BOINA = 5, PESCADOR = 6, CORONA = 7, GATO = 8, MONO = 9;
    /** La prenda de arriba. SENCILLA es la de siempre, abierta si trae playera. */
    static final int SENCILLA = 0, PLAYERA = 1, SUDADERA = 2, CUADROS = 3, TIRANTES = 4, RAYAS = 5, SACO = 6, VARSITY = 7, CHALECO = 8, JERSEY = 9, VESTIDO = 10;
    static final int PANTALON = 0, SHORT = 1, FALDA = 2, FALDA_LARGA = 3, DEPORTIVO = 4, CARGO = 5;
    static final int TENIS = 0, BOTAS = 1, SANDALIAS = 2, ZAPATOS = 3;
    static final int NORMAL = 0, DELGADO = 1, FUERTE = 2, LLENITO = 3;
    static final int NADA = 0, TAZA = 1, VASO = 2, CHAROLA = 3, LIBRO = 4, CELULAR = 5, BOLSA = 6, PASTEL = 7, PESA = 8, PALOMITAS = 9,
            TACO = 10, REFRESCO = 11, NIEVE = 12, TIJERAS = 13, CUCHILLO = 14, ESPATULA = 15, TABLA = 16;
    private static final double ZC = 49.5;

    int piel = 1, pelo = CORTO, tinte = 0x33231f, tela = 0xc8503c, ropa = 0x40485c, pantalon = 0x34508c, zapato = 0xeeeaf2;
    /** -1 = no trae. */
    int delantal = -1, falda = -1, playera = -1;
    /** 0 nada, 1 de tres dias, 2 completa, 3 bigote, 4 candado. */
    int barba;
    int sombrero, prenda, abajo, calzado, cuerpo;
    /** Color de lo que trae en la cabeza y el segundo color de la prenda. */
    int tocado = 0xc83c44, ropa2 = 0xf6f0ee;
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

    /** g: grupo base (multiplo de 16) para los contornos. */
    void dibuja(final Volumen v, int g) {
        final int[] p = Aspecto.PIELES[piel];
        final int cara = p[0], sombra = Lienzo.mix(p[0], p[2], .65);
        final double dz = cadera - 19.5, x0 = avance;
        double ho = x0 + inclina;
        final double an = cuerpo == DELGADO ? .9 : cuerpo == FUERTE ? 1.14 : cuerpo == LLENITO ? 1.13 : 1, panza = cuerpo == LLENITO ? 2.6 : 0;
        final boolean conFalda = falda >= 0 || abajo == FALDA || abajo == FALDA_LARGA || prenda == VESTIDO;
        final int telaFalda = prenda == VESTIDO ? ropa : falda >= 0 ? falda : pantalon;
        // piernas
        for (int s = 0; s < 2; s++) {
            double l = s == 0 ? -1 : 1;
            v.parte(g + 1 + s);
            double[] a = {x0, l * 3.7, cadera}, b = {x0 + pies[s][0], pies[s][1], pies[s][2] + 4.5};
            double[] r = dobla(a, b, 8.3, 1, l * .12, .25);
            int c = conFalda ? cara : pantalon, c2 = abajo == SHORT && !conFalda ? cara : c;
            double e = conFalda ? .72 : cuerpo == DELGADO ? .92 : 1, e2 = abajo == SHORT || conFalda ? .72 : abajo == CARGO ? 1.14 : abajo == DEPORTIVO ? .94 : e;
            v.tubo(a, r, 4.3, 3.9 * e, c);
            if (abajo == SHORT && !conFalda) v.tubo(a, new double[]{a[0] + (r[0] - a[0]) * .9, a[1] + (r[1] - a[1]) * .9, a[2] + (r[2] - a[2]) * .9}, 4.5, 4.7, c);
            v.tubo(r, b, 3.8 * e2, 3.3 * e2, c2);
            if (abajo == CARGO && !conFalda) v.caja(r[0] - 3, l > 0 ? r[1] + 2.2 : r[1] - 5, r[2] - 2.5, r[0] + 2.5, l > 0 ? r[1] + 5 : r[1] - 2.2, r[2] + 3.5, Lienzo.mix(c, 0x180c20, .2));
            if (abajo == DEPORTIVO && !conFalda) for (int i = 0; i < 2; i++) {
                double[] q = i == 0 ? a : r, t = i == 0 ? r : b;
                v.tubo(new double[]{q[0], q[1] + l * 3.2, q[2]}, new double[]{t[0], t[1] + l * 2.6, t[2]}, 1.2, 1.1, ropa2);
            }
            calza(v, b[0], b[1], pies[s][2], l, cara);
        }
        // cadera y torso
        v.parte(g + 3);
        if (conFalda) {
            double largo = abajo == FALDA_LARGA && prenda != VESTIDO ? 6.5 : prenda == VESTIDO ? 2.5 : 0;
            v.cilindro(x0 + (cadera < 18 ? 4 : 0), 0, cadera < 18 ? cadera - 4 : cadera - 8 - largo, cadera + 5, cadera < 18 ? 10.5 : 9.6 + largo * .12, 6.6 * an, telaFalda, telaFalda);
        } else v.elipse(x0, 0, cadera + .5, 5.5 + panza * .5, 7.3 * (cuerpo == LLENITO ? 1.12 : cuerpo == DELGADO ? .93 : 1), 4.6, pantalon);
        final int ro = ropa, pl = playera, de = delantal, pr = prenda, r2 = ropa2;
        Volumen.Tela torso = new Volumen.Tela() {
            public int color(double x, double y, double z) {
                if (pr != SENCILLA && de < 0) return estampado(pr, ro, r2, cara, x, y, 6.5 + 7.4 * z);
                if (de >= 0 && x > .25 && Math.abs(y) < (z > .35 ? .42 : .68) && z < .72) return z > -.3 && z < -.12 && Math.abs(y) < .34 ? Lienzo.mix(de, 0xffffff, .2) : de;
                if (de >= 0 && z > .2 && Math.abs(Math.abs(y) - .42) < .1) return de;
                if (pl >= 0 && x > .1 && Math.abs(y) < .24 + z * .1) return pl;
                if (mujer && x > 0 && z > .74) return cara;
                if (pl < 0 && x > .2 && Math.abs(y) < .07 && de < 0) return Lienzo.mix(ro, 0x180c20, .3);
                return ro;
            }
        };
        v.elipse(x0 + inclina * .35 + panza * .35, 0, cadera + 6.5, 5.9 + panza, (cuerpo == FUERTE ? 7.8 : 7.6 * an), 7.4, ropa, torso);
        if (cuerpo == LLENITO) v.parte(g + 3);
        Volumen.Tela pecho = pr == SENCILLA || de >= 0 ? torso : new Volumen.Tela() {
            public int color(double x, double y, double z) { return estampado(pr, ro, r2, cara, x, y, 11.6 + 6.6 * z); }
        };
        v.elipse(x0 + inclina * .8, 0, cadera + 11.6, cuerpo == FUERTE ? 6.3 : 5.7, (mujer ? 7.6 : 8.4) * an, 6.6, ropa, pecho);
        if (prenda == SUDADERA && delantal < 0) {
            v.parte(g + 10);
            v.elipse(ho - 4.2, 0, cadera + 16.5, 4.6, 7.4, 4, Lienzo.mix(ropa, 0x180c20, .1));
            v.parte(g + 3);
        }
        if (prenda == CHALECO && delantal < 0) for (int i = 0; i < 3; i++) v.elipse(x0 + inclina * .6, 0, cadera + 4.5 + i * 4.6, 7.1, 8.6 * an, 2.7, ropa, new Volumen.Tela() {
            public int color(double x, double y, double z) { return x > .2 && Math.abs(y) < .13 ? r2 : ro; }
        });
        if (de >= 0) v.elipse(x0 + (cadera < 18 ? 7 : 5), 0, cadera - 2.5, 2.2, 7, 7.5, de);
        if (mochila) {
            v.parte(g + 11);
            v.caja(x0 - 11, -6, cadera + 3, x0 - 5, 6, cadera + 17, tela);
            v.caja(x0 - 12.4, -4, cadera + 4, x0 - 10.9, 4, cadera + 9, Lienzo.mix(tela, 0x180c20, .25));
        }
        v.parte(g + 3);
        v.elipse(ho, 0, cadera + 18, 3.2, 3.4, 3.2, sombra);
        if (cadena >= 0) v.elipse(ho + .6, 0, cadera + 15.4, 6.6, 6.2, 4.2, cadena, new Volumen.Tela() {
            public int color(double x, double y, double z) { return x > .35 && Math.abs(z + .75 - Math.abs(y) * 1.1) < .13 || x > .5 && Math.abs(y) < .12 && z > -.98 && z < -.6 ? cadena : -1; }
        });
        if (bufanda >= 0) {
            v.parte(g + 10);
            v.elipse(ho, 0, cadera + 17.6, 6.2, 6.6, 3.1, bufanda);
            v.tubo(new double[]{ho + 5, 3, cadera + 16.5}, new double[]{ho + 6.4, 4, cadera + 7.5}, 2.3, 2.1, Lienzo.mix(bufanda, 0x180c20, .12));
            v.parte(g + 3);
        }
        brazos(v, g, p);
        cabeza(v, g, p, sombra, x0 + inclina * 1.15, dz);
    }

    private static double parte(double a) { return a - Math.floor(a); }

    /** El dibujo de la prenda en el pecho: x al frente, y a la izquierda (-1 a 1) y h lo que sube desde la cadera (0 a 18). */
    private static int estampado(int pr, int c1, int c2, int piel, double x, double y, double h) {
        double a = Math.abs(y);
        boolean frente = x > .2;
        switch (pr) {
            case PLAYERA:
                if (frente && h > 16) return piel;
                return frente && y * y * 62 + (h - 10) * (h - 10) < 7 ? c2 : c1;
            case SUDADERA:
                if (frente && Math.abs(a - .17) < .055 && h > 10 && h < 16) return c2;
                return frente && a < .1 + (8 - h) * .09 && h > 2.5 && h < 7.6 || h < 1.4 ? Lienzo.mix(c1, 0x180c20, .16) : c1;
            case CUADROS: {
                if (frente && a < .05) return Lienzo.mix(c1, 0x180c20, .45);
                boolean v = parte(Volumen.angulo(y, x) * 1.7 + .2) < .4, w = parte(h / 4.6) < .4;
                return v && w ? Lienzo.mix(c2, 0x180c20, .35) : v || w ? Lienzo.mix(c1, c2, .5) : c1;
            }
            case TIRANTES:
                return a > .6 && h > 11 || a < .3 && h > (frente ? 12.6 : 14.5) ? piel : c1;
            case RAYAS:
                return parte(h / 4.4) < .42 ? c2 : c1;
            case SACO: {
                double b = (h - 6) * .047;
                if (!frente || a > b + .1) return frente && a < .06 && h > 3 && h < 4.6 ? Lienzo.mix(c1, 0xffffff, .4) : c1;
                return a > b ? Lienzo.mix(c1, 0xffffff, .14) : a < .085 ? 0xb83448 : c2;
            }
            case VARSITY:
                if (h < 1.6) return c2;
                if (frente && a < .045) return Lienzo.mix(c1, 0x180c20, .4);
                return frente && y > .2 && y < .52 && h > 9.5 && h < 13.5 && !(y > .3 && h > 10.8 && h < 12.2) ? c2 : c1;
            case CHALECO:
                return h > 15 ? c2 : c1;
            case JERSEY:
                if (frente && h > 16.2) return piel;
                return parte(Volumen.angulo(y, x) * 1.6) < .5 ? c1 : c2;
            case VESTIDO:
                if (x > 0 && h > 15.2) return piel;
                return h < 2.4 ? c2 : c1;
            default:
                return c1;
        }
    }

    private void calza(Volumen v, double x, double y, double z, double l, int cara) {
        if (calzado == SANDALIAS) {
            v.elipse(x + 1.4, y, z + 2.4, 4.6, 2.7, 2.1, cara);
            v.elipse(x + 1.6, y, z + .9, 5.3, 3.2, 1.1, Lienzo.mix(zapato, 0x2a2030, .3));
            v.elipse(x + 2.4, y, z + 2.7, 1.5, 3.1, 2.1, zapato);
            return;
        }
        if (calzado == BOTAS) v.tubo(new double[]{x, y, z + 3}, new double[]{x, y, z + 7.6}, 3.7, 4, zapato);
        v.elipse(x + 1.6, y, z + 2.7, calzado == ZAPATOS ? 5.4 : 5.1, calzado == ZAPATOS ? 2.7 : 3.1, calzado == ZAPATOS ? 2.1 : 2.5, zapato);
        v.elipse(x + 1.6, y, z + 1, 5.3, 3.3, 1.1, calzado == TENIS ? Lienzo.mix(zapato, 0x2a2030, .45) : Lienzo.mix(zapato, 0x100810, .6));
    }

    private void brazos(Volumen v, int g, int[] p) {
        int manga = delantal >= 0 && playera >= 0 ? playera : ropa;
        boolean nueva = prenda != SENCILLA && delantal < 0;
        if (nueva) manga = prenda == VARSITY || prenda == CHALECO ? ropa2 : prenda == TIRANTES ? p[0] : ropa;
        double gordo = cuerpo == FUERTE ? 1.2 : cuerpo == DELGADO ? .88 : 1, ancho = cuerpo == FUERTE ? 1.3 : cuerpo == LLENITO ? 1 : cuerpo == DELGADO ? -.7 : 0;
        for (int s = 0; s < 2; s++) {
            double l = s == 0 ? -1 : 1;
            v.parte(g + 4 + s);
            double[] h = {avance + inclina * .9, l * ((mujer ? 8 : 8.9) + ancho), cadera + 14.2}, m = {avance + manos[s][0], manos[s][1], manos[s][2] + cadera - 19.5};
            double[] c = dobla(h, m, 8, -.6, l * .8, -.8);
            boolean corta = nueva ? prenda == PLAYERA || prenda == JERSEY || prenda == VESTIDO || prenda == TIRANTES : mujer && falda >= 0;
            if (corta && nueva) {
                v.tubo(h, c, 3 * gordo, 2.5 * gordo, p[0]);
                if (prenda != TIRANTES) v.tubo(h, new double[]{h[0] + (c[0] - h[0]) * .62, h[1] + (c[1] - h[1]) * .62, h[2] + (c[2] - h[2]) * .62}, 3.6 * gordo, 3.5 * gordo, manga);
            } else v.tubo(h, c, 3.5 * gordo, corta ? 2.3 : 3 * gordo, manga);
            double[] k = {m[0] + (c[0] - m[0]) * .22, m[1] + (c[1] - m[1]) * .22, m[2] + (c[2] - m[2]) * .22};
            v.tubo(c, k, corta ? 2.2 : 2.9, corta ? 2 : 2.6, corta ? p[0] : manga);
            if (nueva && (prenda == SUDADERA || prenda == VARSITY || prenda == RAYAS)) v.bola(k[0], k[1], k[2], 2.9, prenda == RAYAS ? ropa2 : Lienzo.mix(prenda == VARSITY ? ropa : manga, 0x180c20, .2));
            v.bola(m[0], m[1], m[2], 2.7, p[0]);
        }
        if (objeto == NADA) return;
        v.parte(g + 9);
        cosa(v, objeto, avance + manos[0][0], manos[0][1], manos[0][2] + cadera - 19.5);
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
        double giro = cabezaGiro, z = ZC + dz - cabezaBaja;
        final double c = Math.cos(giro), s = Math.sin(giro);
        final int linea = 0x1a1016, ceja = Lienzo.mix(pelo == PELON ? 0x3a2a24 : tinte, 0x120a10, .35), boca = Lienzo.mix(p[2], 0x8a2430, .55);
        final int marco = armazon >= 0 ? armazon : 0x241a22;
        final int barbaColor = pelo == PELON ? 0x3a2a26 : Lienzo.mix(tinte, 0x120a10, .15);
        v.elipse(hx, 0, z, 10.6, 11, 10.6, p[0], new Volumen.Tela() {
            public int color(double X, double Y, double zz) {
                double x = X * c + Y * s, y = -X * s + Y * c, a = Math.abs(y);
                if (x > .2) {
                    if (lentes || negros) {
                        boolean vidrio = a > .15 && a < .56 && zz > -.3 && zz < .06;
                        if (vidrio && negros) return zz > -.08 && y > 0 == a > .42 ? 0x3c3a4a : 0x16121a;
                        if (vidrio && (a < .21 || a > .5 || zz > .01 || zz < -.24)) return marco;
                        if (a <= .15 && zz > -.1 && zz < -.01) return marco;
                    }
                    if (a > .22 && a < .48 && zz > -.3 && zz < .05) {
                        if (cerrados) return zz < -.16 ? linea : p[0];
                        return a > .4 ? 0xf8f2f0 : linea;
                    }
                    double en = .3 - a * .25;
                    if (a > .2 && a < .52 && zz > en && zz < en + (mujer ? .06 : .1)) return ceja;
                    if (habla && a < .13 && zz > -.66 && zz < -.46) return 0x6a1c28;
                    if (a < (sonrie ? .2 : .13) && zz > -.58 && zz < -.48) return sonrie ? 0xfff2ea : boca;
                    if (a < .09 && zz > -.34 && zz < -.22) return sombra;
                    if (mujer && a > .46 && a < .68 && zz > -.5 && zz < -.34) return Lienzo.mix(p[0], 0xff5a68, .35);
                }
                if (barba > 2) {
                    if (x > .2 && a < .42 && zz > -.5 - a * .3 && zz < -.32 - a * .2) return barbaColor;
                    return barba == 4 && x > .1 && a < .3 && zz < -.42 && zz > -.92 ? barbaColor : p[0];
                }
                if (barba > 0 && x > -.05 && zz < (a > .66 ? .05 : a > .5 ? -.25 : -.4) && zz > -.95)
                    return barba == 2 ? barbaColor : Lienzo.mix(p[0], barbaColor, .8);
                return p[0];
            }
        });
        // orejas
        for (int l = -1; l <= 1; l += 2) {
            double ox = -s * l * 10.8, oy = c * l * 10.8;
            if (!tapaOrejas()) v.elipse(hx + ox, oy, z - 1.5, 2.1, 2, 3, p[0]);
            if (audifonos) v.elipse(hx + ox * 1.16, oy * 1.16, z - .5, 4, 4, 5, colorAudifonos);
        }
        v.parte(g + 7);
        if (audifonos) v.elipse(hx, 0, z, 12.7, 13, 13, 0xffe4ee, new Volumen.Tela() {
            public int color(double X, double Y, double zz) { return Math.abs(X * c + Y * s) < .11 && zz > 0 ? 0xffe4ee : -1; }
        });
        if (fiesta) {
            v.parte(g + 12);
            v.cilindro(hx, 0, z + 10.5, z + 24, 6, .4, tela, tela);
            v.bola(hx, 0, z + 24.5, 2, 0xfff0a0);
            v.parte(g + 7);
        }
        int so = pelo == GORRA ? CACHUCHA : pelo == GORRO ? TEJIDO : sombrero;
        if (pelo != PELON) peinado(v, p[0], so != SIN && so < CORONA, hx, z, c, s);
        if (so == SIN) return;
        v.parte(g + 8);
        sombrero(v, so, pelo == GORRA || pelo == GORRO ? tela : tocado, hx, z, c, s);
    }

    private boolean tapaOrejas() {
        return pelo == LARGO || pelo == MELENA || pelo == RASTAS || pelo == AFRO || pelo == FLECO || pelo == ONDAS;
    }

    /** tapa: trae algo encima, asi que no se dibuja lo que se levanta. c y s: coseno y seno de hacia donde voltea la cabeza. */
    private void peinado(Volumen v, int cuero, boolean tapa, double hx, double z, final double c, final double s) {
        final int pe = pelo, t = tinte, te = tela;
        final boolean largo = pe == LARGO || pe == ONDAS || pe == MELENA, ras = pe == RAPADO || pe == MOHICANO;
        final int base = ras ? Lienzo.mix(cuero, tinte, .6) : tinte;
        double r = ras ? -.7 : 0;
        v.elipse(hx - .4 * c, -.4 * s, z + .5, 11.6 + r, 12 + r, 11.9 + r, base, new Volumen.Tela() {
            public int color(double X, double Y, double zz) {
                double x = X * c + Y * s, y = -X * s + Y * c;
                double f = .08 + .5 * x + (x > .3 ? .07 * Volumen.seno(y * 11) : 0);
                if (largo) f = x > .25 ? .34 + Math.abs(y) * -.35 + .2 * (x - .25) : -.9;
                if (pe == FLECO) f = x > .25 ? Math.abs(y) < .6 ? .2 + .03 * Volumen.seno(y * 16) : -.3 : -.9;
                if (pe == RASTAS || pe == TRENZAS) f = x > .3 ? .42 - Math.abs(y) * .2 : pe == RASTAS ? -.5 : f;
                if (x < 0) f = Math.max(f, -.5);
                if (zz < f) return -1;
                if (ras) return base;
                if (pe == TRENZAS && Math.abs(y) < .035) return Lienzo.mix(cuero(), t, .4);
                double m = Volumen.seno(Volumen.angulo(y, x + .3) * 9 + zz * 3);
                return m > .75 && zz > .3 ? Lienzo.mix(t, 0xffffff, .16) : m < -.7 ? Lienzo.mix(t, 0x100810, .25) : t;
            }

            private int cuero() { return Aspecto.PIELES[piel][0]; }
        });
        int claro = Lienzo.mix(t, 0xffffff, .12);
        if (pe == LARGO || pe == ONDAS || pe == FLECO) {
            v.elipse(hx - 4.5 * c, -4.5 * s, z - 9, 6.5, 10, 13.5, t);
            for (int l = -1; l <= 1; l += 2) {
                double bx = hx + 3 * c - s * l * 10.2, by = 3 * s + c * l * 10.2;
                v.tubo(new double[]{bx, by, z + 1}, new double[]{bx - .5 * c, by * .92, z - 15}, 3, 2, t);
            }
            if (pe == ONDAS) for (int i = 0; i < 16; i++) {
                double a = Math.PI * (.36 + 1.28 * (i % 8) / 7.0), q = 9.6 + (i & 1), zz = z - (i < 8 ? 6 : 15) - (i & 1) * 2;
                v.bola(hx - 1.5 * c + Math.cos(a) * q * .9 * c - Math.sin(a) * q * s, -1.5 * s + Math.cos(a) * q * .9 * s + Math.sin(a) * q * c, zz, 3.6, i % 3 == 0 ? claro : t);
            }
        } else if (pe == MELENA) {
            v.elipse(hx - 2.5 * c, -2.5 * s, z - 3.5, 9, 11.6, 9.5, t);
            for (int l = -1; l <= 1; l += 2) {
                double bx = hx + 4 * c - s * l * 10.4, by = 4 * s + c * l * 10.4;
                v.tubo(new double[]{bx, by, z + 2}, new double[]{bx + .8 * c, by + .8 * s, z - 8}, 3.2, 2.8, t);
            }
        } else if (pe == CHONGO) {
            if (tapa) v.bola(hx - 11.5 * c, -11.5 * s, z - 3, 4.6, t);
            else v.bola(hx - 6 * c, -6 * s, z + 13.5, 5.4, t);
        } else if (pe == CHONGUITOS) {
            for (int l = -1; l <= 1; l += 2) v.bola(hx - 2 * c - s * l * 8.6, -2 * s + c * l * 8.6, tapa ? z - 7 : z + 10.5, tapa ? 3.6 : 5, l > 0 ? claro : t);
        } else if (pe == RIZADO || pe == AFRO) {
            int n = pe == AFRO ? 46 : 22;
            double R = pe == AFRO ? 13.2 : 10.5, b = pe == AFRO ? 5.4 : 4.4;
            for (int i = 0; i < n; i++) {
                double a = i * 2.4, e = 1 - i / (double) n * (pe == AFRO ? 1.5 : 1.15), q = Math.sqrt(Math.max(0, 1 - e * e));
                double x = Math.cos(a) * q, y = Math.sin(a) * q;
                if (x > .35 && e < (pe == AFRO ? .62 : .55) || tapa && e > .1) continue;
                v.bola(hx + (x * c - y * s) * R, (x * s + y * c) * R, z + 1.5 + e * (R + .5), b, i % 3 == 0 ? Lienzo.mix(t, 0xffffff, .09) : t);
            }
        } else if (pe == COLETA) {
            double alto = tapa ? -3 : 6;
            v.tubo(new double[]{hx - 10.5 * c, -10.5 * s, z + alto}, new double[]{hx - 16 * c, -16 * s, z + alto - 15}, 4, 1.8, t);
            v.bola(hx - 11 * c, -11 * s, z + alto, 3, te);
        } else if (pe == COPETE) {
            if (!tapa) for (int i = -2; i <= 2; i++) {
                double y = i * 3.9;
                v.bola(hx + 5.5 * c - y * s, 5.5 * s + y * c, z + 10.5 - Math.abs(i) * .9 + (i & 1), 4.2, i == -1 ? claro : t);
                v.bola(hx - 1 * c - y * s, -s + y * c, z + 11.3 - Math.abs(i) * .8, 4, t);
            }
        } else if (pe == MOHICANO) {
            if (!tapa) for (int i = 0; i < 8; i++) {
                double a = -.45 + i * .36, x = Math.cos(a + .2) * 10.6, zz = Math.sin(a + .2) * 10.6;
                if (i == 0) continue;
                v.tubo(new double[]{hx + x * c, x * s, z + zz}, new double[]{hx + x * 1.42 * c, x * 1.42 * s, z + zz * 1.42 + 1}, 3.2, 1.9, (i & 1) == 0 ? claro : t);
            }
        } else if (pe == RASTAS) {
            for (int i = 0; i < 17; i++) {
                double a = Math.PI * (.37 + 1.26 * i / 16.0), x = Math.cos(a), y = Math.sin(a), q = 10.4, w = 12 + (i & 1) * .9;
                v.tubo(new double[]{hx + (x * c - y * s) * q, (x * s + y * c) * q, z + 4.5}, new double[]{hx + (x * c - y * s) * w, (x * s + y * c) * w, z - 12 - i * 7 % 4}, 2.2, 1.7, i % 3 == 0 ? claro : t);
            }
        } else if (pe == TRENZAS) {
            for (int l = -1; l <= 1; l += 2) for (int i = 0; i < 6; i++) {
                double x = -2 + i * 1.1, y = l * (10.8 - i * .45);
                v.elipse(hx + x * c - y * s, x * s + y * c, z - 4 - i * 3.3, 2.9 - i * .14, 2.9 - i * .14, 2.3, i == 5 ? te : (i & 1) == 0 ? claro : t);
            }
        } else if (pe == MULLET) {
            v.elipse(hx - 7.5 * c, -7.5 * s, z - 6.5, 4.6, 8.6, 10, t);
            for (int l = -1; l <= 1; l += 2) v.tubo(new double[]{hx - 6 * c - s * l * 8.6, -6 * s + c * l * 8.6, z}, new double[]{hx - 8 * c - s * l * 8, -8 * s + c * l * 8, z - 15}, 3, 1.8, t);
        }
    }

    private static void sombrero(Volumen v, final int so, final int te, double hx, double z, final double c, final double s) {
        final int oscuro = Lienzo.mix(te, 0x100810, .28);
        if (so == CACHUCHA || so == CACHUCHA_ATRAS || so == TEJIDO) {
            v.elipse(hx - .3 * c, -.3 * s, z + 1, 12.4, 12.7, 12.8, te, new Volumen.Tela() {
                public int color(double X, double Y, double zz) {
                    double x = X * c + Y * s, y = -X * s + Y * c;
                    if (zz < .16) return -1;
                    if (so == TEJIDO) return zz < .42 ? ((int) Math.floor(Volumen.angulo(y, x) * 6) & 1) == 0 ? Lienzo.mix(te, 0xffffff, .34) : Lienzo.mix(te, 0xffffff, .18) : te;
                    return Math.abs(y) < .04 || zz > .97 ? Lienzo.mix(te, 0x100810, .25) : te;
                }
            });
            double d = so == CACHUCHA ? 12.5 : -12.5;
            if (so == TEJIDO) v.bola(hx, 0, z + 15, 3.6, Lienzo.mix(te, 0xffffff, .5));
            else v.elipse(hx + d * c, d * s, z + 3.6, 7, 7, 1.5, Lienzo.mix(te, 0x100810, .18));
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
