package com.pixelsociety.fondovivo;

/** Una persona 2.5D: como se ve y como se pone. Medidas en pixeles; x al frente, y a su izquierda, z arriba. */
final class Persona {
    static final int PELON = 0, CORTO = 1, LARGO = 2, CHONGO = 3, RIZADO = 4, COLETA = 5, GORRA = 6, GORRO = 7, COPETE = 8;
    static final int NADA = 0, TAZA = 1, VASO = 2, CHAROLA = 3, LIBRO = 4, CELULAR = 5, BOLSA = 6, PASTEL = 7;
    private static final double ZC = 49.5;

    int piel = 1, pelo = CORTO, tinte = 0x33231f, tela = 0xc8503c, ropa = 0x40485c, pantalon = 0x34508c, zapato = 0xeeeaf2;
    /** -1 = no trae. */
    int delantal = -1, falda = -1, playera = -1;
    int barba;
    boolean lentes, negros, audifonos, mochila, mujer, fiesta;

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
        // piernas
        for (int s = 0; s < 2; s++) {
            double l = s == 0 ? -1 : 1;
            v.parte(g + 1 + s);
            double[] a = {x0, l * 3.7, cadera}, b = {x0 + pies[s][0], pies[s][1], pies[s][2] + 4.5};
            double[] r = dobla(a, b, 8.3, 1, l * .12, .25);
            int c = falda >= 0 ? cara : pantalon;
            double e = falda >= 0 ? .72 : 1;
            v.tubo(a, r, 4.3, 3.9 * e, c);
            v.tubo(r, b, 3.8 * e, 3.3 * e, c);
            v.elipse(b[0] + 1.6, b[1], pies[s][2] + 2.7, 5.1, 3.1, 2.5, zapato);
            v.elipse(b[0] + 1.6, b[1], pies[s][2] + 1, 5.3, 3.3, 1.1, Lienzo.mix(zapato, 0x2a2030, .45));
        }
        // cadera y torso
        v.parte(g + 3);
        if (falda >= 0) {
            v.cilindro(x0 + (cadera < 18 ? 4 : 0), 0, cadera < 18 ? cadera - 4 : cadera - 8, cadera + 5, cadera < 18 ? 10.5 : 9.6, 6.6, falda, falda);
        } else v.elipse(x0, 0, cadera + .5, 5.5, 7.3, 4.6, pantalon);
        final int ro = ropa, pl = playera, de = delantal;
        Volumen.Tela torso = new Volumen.Tela() {
            public int color(double x, double y, double z) {
                if (de >= 0 && x > .25 && Math.abs(y) < (z > .35 ? .42 : .68) && z < .72) return z > -.3 && z < -.12 && Math.abs(y) < .34 ? Lienzo.mix(de, 0xffffff, .2) : de;
                if (de >= 0 && z > .2 && Math.abs(Math.abs(y) - .42) < .1) return de;
                if (pl >= 0 && x > .1 && Math.abs(y) < .24 + z * .1) return pl;
                if (mujer && x > 0 && z > .74) return cara;
                if (pl < 0 && x > .2 && Math.abs(y) < .07 && de < 0) return Lienzo.mix(ro, 0x180c20, .3);
                return ro;
            }
        };
        v.elipse(x0 + inclina * .35, 0, cadera + 6.5, 5.9, 7.6, 7.4, ropa, torso);
        v.elipse(x0 + inclina * .8, 0, cadera + 11.6, 5.7, mujer ? 7.6 : 8.4, 6.6, ropa, torso);
        if (de >= 0) v.elipse(x0 + (cadera < 18 ? 7 : 5), 0, cadera - 2.5, 2.2, 7, 7.5, de);
        if (mochila) {
            v.parte(g + 11);
            v.caja(x0 - 11, -6, cadera + 3, x0 - 5, 6, cadera + 17, tela);
            v.caja(x0 - 12.4, -4, cadera + 4, x0 - 10.9, 4, cadera + 9, Lienzo.mix(tela, 0x180c20, .25));
        }
        v.parte(g + 3);
        v.elipse(ho, 0, cadera + 18, 3.2, 3.4, 3.2, sombra);
        brazos(v, g, p);
        cabeza(v, g, p, sombra, x0 + inclina * 1.15, dz);
    }

    private void brazos(Volumen v, int g, int[] p) {
        int manga = delantal >= 0 && playera >= 0 ? playera : ropa;
        for (int s = 0; s < 2; s++) {
            double l = s == 0 ? -1 : 1;
            v.parte(g + 4 + s);
            double[] h = {avance + inclina * .9, l * (mujer ? 8 : 8.9), cadera + 14.2}, m = {avance + manos[s][0], manos[s][1], manos[s][2] + cadera - 19.5};
            double[] c = dobla(h, m, 8, -.6, l * .8, -.8);
            boolean corta = mujer && falda >= 0;
            v.tubo(h, c, 3.5, corta ? 2.3 : 3, manga);
            double[] k = {m[0] + (c[0] - m[0]) * .22, m[1] + (c[1] - m[1]) * .22, m[2] + (c[2] - m[2]) * .22};
            v.tubo(c, k, corta ? 2.2 : 2.9, corta ? 2 : 2.6, corta ? p[0] : manga);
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
        final int barbaColor = pelo == PELON ? 0x3a2a26 : Lienzo.mix(tinte, 0x120a10, .15);
        v.elipse(hx, 0, z, 10.6, 11, 10.6, p[0], new Volumen.Tela() {
            public int color(double X, double Y, double zz) {
                double x = X * c + Y * s, y = -X * s + Y * c, a = Math.abs(y);
                if (x > .2) {
                    if (lentes || negros) {
                        boolean vidrio = a > .15 && a < .56 && zz > -.3 && zz < .06;
                        if (vidrio && negros) return zz > -.08 && y > 0 == a > .42 ? 0x3c3a4a : 0x16121a;
                        if (vidrio && (a < .21 || a > .5 || zz > .01 || zz < -.24)) return 0x241a22;
                        if (a <= .15 && zz > -.1 && zz < -.01) return 0x241a22;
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
                if (barba > 0 && x > -.05 && zz < (a > .66 ? .05 : a > .5 ? -.25 : -.4) && zz > -.95)
                    return barba == 2 ? barbaColor : Lienzo.mix(p[0], barbaColor, .8);
                return p[0];
            }
        });
        // orejas
        for (int l = -1; l <= 1; l += 2) {
            double ox = -s * l * 10.8, oy = c * l * 10.8;
            if (pelo != LARGO) v.elipse(hx + ox, oy, z - 1.5, 2.1, 2, 3, p[0]);
            if (audifonos) v.elipse(hx + ox * 1.16, oy * 1.16, z - .5, 4, 4, 5, 0xff7aa8);
        }
        v.parte(g + 7);
        final int pe = pelo, t = tinte, te = tela;
        if (audifonos) v.elipse(hx, 0, z, 12.7, 13, 13, 0xffe4ee, new Volumen.Tela() {
            public int color(double X, double Y, double zz) { return Math.abs(X * c + Y * s) < .11 && zz > 0 ? 0xffe4ee : -1; }
        });
        if (fiesta) {
            v.parte(g + 12);
            v.cilindro(hx, 0, z + 10.5, z + 24, 6, .4, tela, tela);
            v.bola(hx, 0, z + 24.5, 2, 0xfff0a0);
            v.parte(g + 7);
        }
        if (pelo == PELON) return;
        final boolean tapa = pe == GORRA || pe == GORRO;
        v.elipse(hx - .4 * c, -.4 * s, z + .5, 11.6, 12, 11.9, t, new Volumen.Tela() {
            public int color(double X, double Y, double zz) {
                double x = X * c + Y * s, y = -X * s + Y * c;
                double f = .08 + .5 * x + (x > .3 ? .07 * Volumen.seno(y * 11) : 0);
                if (pe == LARGO) f = x > .25 ? .34 + Math.abs(y) * -.35 + .2 * (x - .25) : -.9;
                if (x < 0) f = Math.max(f, -.5);
                if (zz < f) return -1;
                double m = Volumen.seno(Volumen.angulo(y, x + .3) * 9 + zz * 3);
                return m > .75 && zz > .3 ? Lienzo.mix(t, 0xffffff, .16) : m < -.7 ? Lienzo.mix(t, 0x100810, .25) : t;
            }
        });
        if (pe == LARGO) {
            v.elipse(hx - 4.5 * c, -4.5 * s, z - 9, 6.5, 10, 13.5, t);
            for (int l = -1; l <= 1; l += 2) {
                double bx = hx + 3 * c - s * l * 10.2, by = 3 * s + c * l * 10.2;
                v.tubo(new double[]{bx, by, z + 1}, new double[]{bx - .5 * c, by * .92, z - 15}, 3, 2, t);
            }
        } else if (pe == CHONGO) {
            v.bola(hx - 6 * c, -6 * s, z + 13.5, 5.4, t);
        } else if (pe == RIZADO) {
            for (int i = 0; i < 22; i++) {
                double a = i * 2.4, e = 1 - i / 22.0 * 1.15, r = Math.sqrt(Math.max(0, 1 - e * e));
                double x = Math.cos(a) * r, y = Math.sin(a) * r;
                if (x > .35 && e < .55) continue;
                v.bola(hx + (x * c - y * s) * 10.5, (x * s + y * c) * 10.5, z + 1.5 + e * 11, 4.4, i % 3 == 0 ? Lienzo.mix(t, 0xffffff, .09) : t);
            }
        } else if (pe == COLETA) {
            v.tubo(new double[]{hx - 10.5 * c, -10.5 * s, z + 6}, new double[]{hx - 16 * c, -16 * s, z - 9}, 4, 1.8, t);
            v.bola(hx - 11 * c, -11 * s, z + 6, 3, te);
        } else if (pe == COPETE) {
            for (int i = -2; i <= 2; i++) {
                double y = i * 3.9;
                v.bola(hx + 5.5 * c - y * s, 5.5 * s + y * c, z + 10.5 - Math.abs(i) * .9 + (i & 1), 4.2, i == -1 ? Lienzo.mix(t, 0xffffff, .12) : t);
                v.bola(hx - 1 * c - y * s, -s + y * c, z + 11.3 - Math.abs(i) * .8, 4, t);
            }
        }
        if (!tapa) return;
        v.parte(g + 8);
        v.elipse(hx - .3 * c, -.3 * s, z + 1, 12.4, 12.7, 12.8, te, new Volumen.Tela() {
            public int color(double X, double Y, double zz) {
                double x = X * c + Y * s, y = -X * s + Y * c;
                if (zz < .16) return -1;
                if (pe == GORRO) return zz < .42 ? ((int) Math.floor(Volumen.angulo(y, x) * 6) & 1) == 0 ? Lienzo.mix(te, 0xffffff, .34) : Lienzo.mix(te, 0xffffff, .18) : te;
                return Math.abs(y) < .04 || zz > .97 ? Lienzo.mix(te, 0x100810, .25) : te;
            }
        });
        if (pe == GORRO) v.bola(hx, 0, z + 15, 3.6, Lienzo.mix(te, 0xffffff, .5));
        else v.elipse(hx + 12.5 * c, 12.5 * s, z + 3.6, 7, 7, 1.5, Lienzo.mix(te, 0x100810, .18));
    }
}
