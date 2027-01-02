package com.pixelsociety.fondovivo;

/** Los vehiculos de la ciudad: cada uno con su carroceria, faros, rines, interior y detalles propios. */
final class Autos {
    static final int GT = 0, TERRENO = 1, MINI = 2, SEDAN = 3, SCOOTER = 4;
    private static final int LLANTA = 0x23212b, NEGRO = 0x1a1822, CARBON = 0x2c2a36, CROMO = 0xd4d8e4, VIDRIO = 0x26344e;

    private final Interior m;
    private final Volumen v;
    private final int c;
    /** Cuanto han girado las ruedas. */
    private final double rueda;

    private Autos(Interior m, int c, double rueda) {
        this.m = m;
        v = m.v;
        this.c = c;
        this.rueda = rueda;
    }

    /** Dibuja el auto en el objeto que ya se empezo: mira hacia x, centrado, con las llantas en z = 0. */
    static void dibuja(Interior m, int cual, int color, double rueda) {
        Autos a = new Autos(m, color, rueda);
        double l = a.v.lustre;
        a.v.lustre = .6;
        if (cual == GT) a.gt();
        else if (cual == TERRENO) a.terreno();
        else if (cual == MINI) a.mini();
        else if (cual == SEDAN) a.sedan();
        else a.scooter();
        a.v.lustre = l;
        a.v.brilla = false;
    }

    private static double[] d(double x, double y, double z) { return new double[]{x, y, z}; }

    /** Plano que pasa por dos puntos del perfil (x, z), con el frente hacia la izquierda de a a b; cae de lado lo que diga k. */
    private static double[] perfil(double xa, double za, double xb, double zb) {
        double nx = za - zb, nz = xb - xa, l = Math.hypot(nx, nz);
        return new double[]{nx / l, 0, nz / l, (nx * xa + nz * za) / l};
    }

    private static double[] plano(double a, double b, double c, double x, double y, double z) {
        double l = Math.sqrt(a * a + b * b + c * c);
        return new double[]{a / l, b / l, c / l, (a * x + b * y + c * z) / l};
    }

    /** Perfil de puntos x,z de atras hacia adelante por arriba, cerrado por abajo en z0, con costados en y = w que se meten tg por unidad de alto desde zc, y cantos boleados. */
    private static double[][] casco(double z0, double w, double zc, double tg, double canto, double techo, double... p) {
        int n = p.length / 2 - 1;
        double[][] k = new double[n + (canto > 0 ? 7 : 5)][];
        for (int i = 0; i < n; i++) k[i] = perfil(p[i * 2], p[i * 2 + 1], p[i * 2 + 2], p[i * 2 + 3]);
        k[n] = plano(0, 1, tg, 0, w, zc);
        k[n + 1] = plano(0, -1, tg, 0, -w, zc);
        k[n + 2] = new double[]{0, 0, -1, -z0};
        k[n + 3] = plano(0, 1, -.35, 0, w, zc - 8);
        k[n + 4] = plano(0, -1, -.35, 0, -w, zc - 8);
        if (canto > 0) {
            k[n + 5] = plano(0, 1, 1, 0, w - tg * (techo - zc) - canto, techo);
            k[n + 6] = plano(0, -1, 1, 0, -(w - tg * (techo - zc) - canto), techo);
        }
        return k;
    }

    private static int oscuro(int c, double f) { return Interior.oscuro(c, f); }
    private static int claro(int c, double f) { return Interior.claro(c, f); }

    /** Llanta con rin: dibujo 0 de estrella doble, 1 de terreno, 2 de tapon cromado, 3 de turbina. */
    private void llanta(double x, double y, double r, double an, final int rin, final int pinza) {
        final double lado = Math.signum(y);
        double l = v.lustre;
        v.lustre = .25;
        v.elipse(x, y, r, r, an, r, LLANTA, (a, b, h) -> {
            double q = Math.hypot(a, h);
            if (b * lado < .2 || q > .99) return rin == 1 && ((int) ((Volumen.angulo(h, a) + 4) * 7) & 1) == 0 ? 0x36343f : LLANTA;
            if (q > .66) return rin == 2 && q > .72 && q < .82 ? 0xf4f0ec : q < .72 ? 0x3c3a46 : LLANTA;
            double g = Volumen.angulo(h, a) - rueda * lado;
            if (rin == 0) {
                double s = Math.abs(((g * 5 / 6.28318 + 40) % 1) - .5);
                if (q > .63) return CROMO;
                if (q < .16) return q < .09 ? pinza : CROMO;
                if (s > .30 && s < .44) return CROMO;
                return Math.abs(Volumen.angulo(h, a) * lado - 2.5) < .5 && q > .3 ? pinza : q > .3 && q < .58 ? 0x6c7080 : 0x17151d;
            }
            if (rin == 1) {
                double s = ((g * 6 / 6.28318 + 40) % 1);
                return q < .2 ? 0x8a8e9c : q > .58 ? 0x6a6e7c : s < .5 && q < .5 && q > .28 ? 0x1c1a24 : 0x50545f;
            }
            if (rin == 2) return q < .2 ? 0xffffff : q < .28 ? 0x6a6e7c : q < .5 ? CROMO : 0x9ca0b0;
            double s = ((g * 9 / 6.28318 + q * .9 + 40) % 1);
            return q < .2 ? CARBON : s < .5 ? CROMO : 0x4a4e5c;
        });
        v.lustre = l;
    }

    private boolean arco(double x, double z, double[] ejes, double r, double hueco) {
        for (double e : ejes) if (Math.hypot(x - e, z - r) < r + hueco && z < r * 2 + hueco) return true;
        return false;
    }

    /** Reflejo del cielo sobre un vidrio: dos franjas inclinadas. */
    private static int vidrio(double a) {
        double k = (a % 30 + 30) % 30;
        return k < 7 ? 0x86b4dc : k > 9.5 && k < 12 ? 0x5c86b4 : VIDRIO;
    }

    // ================================================================ deportivo

    private void gt() {
        final double r = 12.5;
        final double[] ejes = {-35, 36};
        final int som = oscuro(c, .22), luz = claro(c, .28);
        for (int l = -1; l <= 1; l += 2) for (double e : ejes) llanta(e, l * 23.5, r, 5.2, 0, 0xffd028);
        m.parte();
        // piso, labio y difusor de fibra
        v.solido(-58, 61, -27, 27, 3, 9, casco(3.4, 26, 9, 0, 0, 9, -56, 3, -58, 8.5, 57, 8.5, 61, 4.5, 60, 3), (x, y, z, k) -> ((int) (x + z * 2) + (int) y & 3) == 0 ? 0x3c3a48 : CARBON);
        m.parte();
        // carroceria
        v.solido(-60, 60, -28, 28, 7, 34, casco(7, 27, 17, .16, 4, 29, -56, 7, -59, 18, -56, 28.5, -34, 30.5, 10, 28.6, 42, 23, 56, 17, 59, 11, 57, 7), (x, y, z, k) -> {
            boolean lado = Math.abs(y) > 21 && k > 7;
            if (lado && arco(x, z, ejes, r, 2.2)) return 0x121018;
            if (lado && k < 10) {
                double cu = 21 + (x + 50) * .012;
                if (x < -12 && x > -25 && z > 11 && z < 23 && x < -12 - (23 - z) * .5) return ((int) z & 1) == 0 ? 0x121018 : 0x2c2a36;      // toma de aire
                if (Math.abs(x - 15 - (z - 20) * .12) < .7 && z > 11 || Math.abs(x + 10 - (z - 20) * .25) < .7 && z > 11) return som;
                if (x > -7 && x < 0 && z > 22.4 && z < 23.8) return luz;
                if (z < 10.5) return som;
                return Math.abs(z - cu) < .8 ? luz : z < cu && z > cu - 3 ? som : c;
            }
            if (k == 7 || k == 6) {            // trompa
                double a = Math.abs(y);
                if (z < 15.6 && a < 11) return ((int) y + (int) z & 1) == 0 ? 0x121018 : 0x343240;
                if (z < 15 && a > 14 && a < 23) return 0x121018;
                return c;
            }
            if (k == 0) {                      // cola
                double a = Math.abs(y);
                if (z > 17.6 && a < 24) return 0x121018;
                if (z < 14 && a < 9) return 0xf0f0f4;
                return z < 12 ? CARBON : c;
            }
            if (k == 1 && z < 24) return 0x121018;
            if (k >= 3 && k <= 5) {
                double a = Math.abs(y);
                if (k == 4 && x > 19 && x < 30 && a > 7 && a < 14 && ((int) (x / 1.8) & 1) == 0) return 0x121018;   // salidas del cofre
                if (k >= 4 && Math.abs(a - 16 - (30 - x) * .1) < .6) return luz;
                if (k == 3 && x < -38 && a < 15) return ((int) (x / 2.2) & 1) == 0 ? 0x121018 : 0x3a3846;
            }
            return c;
        });
        m.parte();
        for (int l = -1; l <= 1; l += 2) {       // salpicaderas
            v.elipse(-35, l * 22, 22, 19, 6.4, 11.5, c, (x, y, z) -> Math.hypot(x * 19, z * 11.5 + 9.5) < r + 2 ? -1 : z < -.45 ? -1 : c);
            v.elipse(36, l * 22.4, 18.5, 17, 5.6, 10.5, c, (x, y, z) -> Math.hypot(x * 17, z * 10.5 + 6) < r + 1.8 ? -1 : z < -.4 ? -1 : c);
        }
        m.parte();
        // cabina
        v.solido(-44, 34, -23, 23, 26, 46, casco(26, 21.5, 29, .42, 2.5, 43.6, -42, 27, -40, 29, -18, 41.5, -4, 43.6, 6, 42.6, 33, 26.5), (x, y, z, k) -> {
            if (k == 2 || k == 3 || k >= 9) return z > 41 ? NEGRO : c;
            if (k == 4) return Math.abs(Math.abs(y) - 20.5 + (z - 29) * .42) < 1.3 ? c : vidrio(y * 1.3 + z * 1.6);
            if (k == 1) return Math.abs(y) > 17 - (z - 29) * .42 ? c : ((int) (x / 2.6) & 1) == 0 ? 0x121018 : VIDRIO;
            if (z < 30 || z > 41.6) return z > 41.6 ? NEGRO : c;
            if (x < -30 + (z - 30) * .9 || Math.abs(x + 9 - (z - 30) * .2) < 1) return c;
            return x > 27 - (z - 30) * 1.5 ? c : vidrio(x * 1.1 + z * 1.4);
        });
        m.parte();
        for (int l = -1; l <= 1; l += 2) {       // espejos
            v.tubo(d(17, l * 20, 30), d(16, l * 26, 32), 1, 1, NEGRO);
            v.elipse(16, l * 28, 33, 3, 3.6, 2.5, c);
        }
        m.parte();
        // aleron
        for (int l = -1; l <= 1; l += 2) v.tubo(d(-50, l * 13, 28), d(-55, l * 13, 39), 1.3, 1.3, CARBON);
        m.caja(-62, -26, 38.5, -49, 26, 41, CARBON, 0x3c3a48);
        for (int l = -1; l <= 1; l += 2) m.caja(-63, l * 26 - 1, 35, -48, l * 26 + 1, 44, c, luz);
        m.parte();
        for (int l = -1; l <= 1; l += 2) v.tubo(d(-56, l * 5, 9), d(-61, l * 5, 9), 2.6, 2.6, CROMO);
        v.brilla = true;
        for (int l = -1; l <= 1; l += 2) {
            v.tubo(d(53, l * 13, 19.5), d(44, l * 23, 22.5), 1.5, .9, 0xf4fbff);
            v.tubo(d(54.5, l * 16, 17.4), d(50, l * 22.5, 18), .8, .8, 0x9ce4ff);
        }
        v.tubo(d(-58.6, -21, 22), d(-58.6, 21, 22), 1.3, 1.3, 0xff2c44);
        v.brilla = false;
    }

    // ================================================================ todo terreno

    private void terreno() {
        final double r = 14.5;
        final double[] ejes = {-34, 34};
        final int som = oscuro(c, .22), luz = claro(c, .25), plast = 0x34333e, crema = 0xf6f0e4;
        for (int l = -1; l <= 1; l += 2) for (double e : ejes) llanta(e, l * 23, r, 7, 1, 0xff8a30);
        m.parte();
        m.caja(-48, -20, 11, 48, 20, 17, 0x23212b);
        m.parte();
        v.solido(-54, 56, -27, 27, 13, 41, casco(13, 25, 22, .03, 2, 38, -50, 13, -51.5, 20, -51.5, 36, -49, 38, 46, 38, 50, 35.5, 51.5, 20, 50, 13), (x, y, z, k) -> {
            boolean lado = k >= 7;
            if (lado && arco(x, z, ejes, r, 3.4)) return 0x121018;
            if (lado && k < 9) {
                if (z < 19) return plast;
                if (Math.abs(x - 15) < .7 || Math.abs(x + 9) < .7 || Math.abs(x + 26) < .7 && z > 31) return som;
                if ((x > 1.5 && x < 7 || x > -22.5 && x < -17) && z > 31 && z < 32.8) return plast;
                return Math.abs(z - 34.6) < .7 ? luz : z > 24 && z < 26 ? crema : c;
            }
            if (k == 5 || k == 6) {              // parrilla
                double a = Math.abs(y);
                if (z > 23 && z < 34 && a < 22) return a < 11.5 ? ((int) (y + 40) % 4 < 2 ? 0x121018 : c) : 0x121018;
                return z < 19 ? plast : c;
            }
            if (k == 1) return z < 19 ? plast : c;
            return k == 3 && x > 18 && Math.abs(Math.abs(y) - 12) < .7 ? luz : c;
        });
        m.parte();
        for (int l = -1; l <= 1; l += 2) for (double e : ejes) {      // salpicaderas de plastico
            final double ee = e;
            v.solido(e - 21, e + 21, l < 0 ? -28.5 : 22, l < 0 ? -22 : 28.5, 13, 34, new double[][]{plano(1, 0, .0, e + 20, 0, 0), plano(-1, 0, 0, e - 20, 0, 0), plano(1, 0, 1, e + 12, 0, 33), plano(-1, 0, 1, e - 12, 0, 33), plano(0, 0, 1, 0, 0, 33), plano(0, 1, 0, 0, l < 0 ? -22 : 28.5, 0), plano(0, -1, 0, 0, l < 0 ? -28.5 : 22, 0), plano(0, 0, -1, 0, 0, 16)},
                    (x, y, z, k) -> Math.hypot(x - ee, z - r) < r + 2 ? -1 : plast);
        }
        m.parte();
        // cabina alta de techo crema
        v.solido(-52, 22, -26, 26, 36, 62, casco(37, 23.6, 38, .06, 2.5, 60.5, -50, 37, -49, 58.5, -46, 60.5, 8, 60.5, 11, 58.5, 20, 37), (x, y, z, k) -> {
            if (z > 56.5 || k == 1 || k == 2 || k >= 10) return crema;
            if (k == 4) return Math.abs(y) > 20 || z < 39 ? c : vidrio(y * 1.2 + z * 1.5);
            if (k == 0) return Math.abs(y) > 18 || z < 41 || z > 55 ? c : vidrio(y + z);
            if (z < 40 || Math.abs(x + 9) < 1.6 || Math.abs(x + 27) < 1.6 || x < -45 || x > 17.5 - (z - 40) * .42) return c;
            return vidrio(x * 1.1 + z * 1.3);
        });
        m.parte();
        for (int l = -1; l <= 1; l += 2) {
            v.tubo(d(17, l * 24, 41), d(18, l * 28, 43), 1, 1, plast);
            m.caja(16, l < 0 ? -31 : 27, 40, 20, l < 0 ? -27 : 31, 48, plast, 0x4c4a58);
            m.caja(-22, l < 0 ? -28 : 24, 13, 22, l < 0 ? -24 : 28, 16, 0x50545f, 0x8a8e9c);      // estribo
        }
        m.parte();
        // canastilla con equipaje
        for (int l = -1; l <= 1; l += 2) {
            v.tubo(d(-44, l * 20, 65), d(6, l * 20, 65), 1.1, 1.1, plast);
            for (int i = 0; i < 4; i++) v.tubo(d(-42 + i * 15, l * 20, 60), d(-42 + i * 15, l * 20, 65), 1, 1, plast);
        }
        for (int i = 0; i < 2; i++) v.tubo(d(-44 + i * 50, -20, 65), d(-44 + i * 50, 20, 65), 1.1, 1.1, plast);
        m.parte();
        m.caja(-40, -15, 61, -18, 3, 71, 0xd8883c, 0xe8a050);
        m.caja(-40, -11, 61, -18, -9, 71.6, 0x6a4028);
        m.parte();
        v.tubo(d(-38, 11, 65.5), d(-10, 11, 65.5), 5, 5, 0x3c9c8c);
        m.parte();
        // refaccion y defensas
        llantaAtras(-54, 0, 34);
        m.parte();
        m.caja(50, -23, 15, 57, 23, 21.5, plast, 0x4c4a58);
        m.caja(-56, -23, 15, -50, 23, 21, plast, 0x4c4a58);
        for (int l = -1; l <= 1; l += 2) v.tubo(d(57, l * 10, 16), d(60, l * 10, 18), 1.4, 1.4, 0xff8a30);
        v.brilla = true;
        for (int l = -1; l <= 1; l += 2) {
            v.elipse(51.6, l * 17, 28.6, 2, 4.4, 4.4, 0xfff4d0, (x, y, z) -> Math.hypot(y, z) > .78 ? 0xffc860 : 0xfffbe8);
            m.caja(-53, l * 21 - 2.5, 24, -51, l * 21 + 2.5, 33, 0xff3c48, 0xff3c48);
        }
        for (int i = 0; i < 4; i++) v.elipse(9, -12 + i * 8, 63.5, 2, 2.8, 2.4, 0xfff4d0);
        v.brilla = false;
    }

    private void llantaAtras(double x, double y, double z) {
        v.elipse(x - 1, y, z, 5, 13, 13, LLANTA, (a, b, h) -> Math.hypot(b, h) < .66 ? c : ((int) ((Volumen.angulo(h, b) + 4) * 7) & 1) == 0 ? 0x36343f : LLANTA);
    }

    // ================================================================ compacto

    private void mini() {
        final double r = 11;
        final double[] ejes = {-27, 28};
        final int som = oscuro(c, .2), luz = claro(c, .35), crema = 0xfff6e8;
        for (int l = -1; l <= 1; l += 2) for (double e : ejes) llanta(e, l * 20, r, 4.6, 2, c);
        m.parte();
        m.caja(-36, -17, 6, 38, 17, 12, 0x23212b);
        m.parte();
        v.elipse(0, 0, 18, 46, 24, 13.5, c, (x, y, z) -> {
            double X = x * 46, Z = 18 + z * 13.5;
            if (Math.abs(y) > .55 && arco(X, Z, ejes, r, 2)) return 0x121018;
            if (Z < 9) return som;
            if (Math.abs(y) > .5) {
                if ((Math.abs(X - 13) < .7 || Math.abs(X + 14) < .7) && Z > 11) return som;
                if (X > -11 && X < -5 && Z > 23 && Z < 24.6) return CROMO;
                if (Math.abs(Z - 17.5) < .8) return CROMO;
            }
            if (x > .86 && Math.abs(y * 24) < 9 && Z < 20 && Z > 13) return ((int) Z & 1) == 0 ? 0x23212b : CROMO;
            return c;
        });
        m.parte();
        v.elipse(26, 0, 22, 17, 17, 9.5, c, (x, y, z) -> Math.abs(y) < .07 ? luz : z < -.2 ? -1 : c);     // cofre
        v.elipse(-29, 0, 22, 15, 18, 9.5, c, (x, y, z) -> z < -.2 ? -1 : c);
        m.parte();
        for (int l = -1; l <= 1; l += 2) for (double e : ejes) {
            v.elipse(e, l * 19, 15, 15, 7, 11.5, c, (x, y, z) -> Math.hypot(x * 15, z * 11.5 + 4) < r + 1.6 ? -1 : z < -.55 ? -1 : c);
        }
        m.parte();
        // cabina de burbuja con techo claro
        v.elipse(-3, 0, 30, 27, 20, 19, crema, (x, y, z) -> {
            double X = x * 27, Y = y * 20, Z = z * 19;
            if (Z < -2) return -1;
            if (Z > 13.6) return Z < 14.6 ? CROMO : crema;
            if (Z < 1.4) return CROMO;
            double a = Math.abs(Y);
            if (x > .5 && a < 14) return vidrio(Y * 1.5 + Z * 1.5);
            if (x < -.6 && a < 10 && Z < 11) return vidrio(Y + Z);
            if (a > 9 && X < 15 && X > -18 && Math.abs(X + 2) > 1.3) return vidrio(X * 1.1 + Z * 1.3);
            return c;
        });
        m.parte();
        for (int l = -1; l <= 1; l += 2) {
            v.tubo(d(13, l * 18, 30), d(14, l * 23, 32), .8, .8, CROMO);
            v.elipse(14, l * 24.5, 33, 2, 2.8, 2.8, CROMO);
        }
        v.tubo(d(44.5, -17, 11), d(44.5, 17, 11), 2, 2, CROMO);
        v.tubo(d(-45, -17, 11), d(-45, 17, 11), 2, 2, CROMO);
        m.parte();
        // maleta en el techo
        for (int i = 0; i < 2; i++) v.tubo(d(-12 + i * 16, -12, 45), d(-12 + i * 16, 12, 45), 1, 1, CROMO);
        m.caja(-15, -10, 45.5, 7, 9, 54, 0xc87844, 0xe09858);
        m.caja(-11, -10.3, 45.5, -9, 9.3, 54.4, 0x7a4428);
        m.caja(1, -10.3, 45.5, 3, 9.3, 54.4, 0x7a4428);
        m.parte();
        for (int l = -1; l <= 1; l += 2) {
            v.elipse(39.5, l * 14, 22, 4, 5.4, 5.4, CROMO);
            v.brilla = true;
            v.elipse(42, l * 14.4, 22, 2.6, 4, 4, 0xfff4cc, (x, y, z) -> Math.hypot(y + .3, z - .3) < .3 ? 0xffffff : 0xfff0b8);
            v.elipse(-41.5, l * 15, 20, 2.4, 2.8, 3.6, 0xff4454);
            v.brilla = false;
        }
    }

    // ================================================================ electrico

    private void sedan() {
        final double r = 12.5;
        final double[] ejes = {-36, 37};
        final int som = oscuro(c, .16), luz = claro(c, .35);
        for (int l = -1; l <= 1; l += 2) for (double e : ejes) llanta(e, l * 22.6, r, 5, 3, c);
        m.parte();
        v.solido(-57, 59, -26, 26, 4, 10, casco(4.5, 25, 10, 0, 0, 10, -54, 4, -57, 10, 57, 10, 59, 7, 57, 4), (x, y, z, k) -> CARBON);
        m.parte();
        v.solido(-60, 60, -27, 27, 8, 36, casco(8, 26, 18, .14, 4, 32, -55, 8, -58.5, 20, -55, 31, -38, 33, 8, 32, 40, 28.5, 54, 23, 58.5, 15, 57, 8), (x, y, z, k) -> {
            boolean lado = k >= 8;
            if (lado && Math.abs(y) > 20 && arco(x, z, ejes, r, 2)) return 0x121018;
            if (lado && k < 10) {
                if ((Math.abs(x - 17) < .6 || Math.abs(x + 4) < .6 || Math.abs(x + 25) < .6) && z > 11) return som;
                if ((x > 1 && x < 8 || x > -20 && x < -13) && Math.abs(z - 26) < .9) return luz;
                return z < 12 ? CARBON : Math.abs(z - 15 - (x + 50) * .02) < .7 ? luz : c;
            }
            if (k == 7 || k == 6) return k == 7 && z < 13.5 && Math.abs(y) < 20 ? 0x121018 : c;
            if (k == 0 && z < 13) return CARBON;
            return k == 5 && Math.abs(Math.abs(y) - 15) < .6 ? luz : c;
        });
        m.parte();
        // techo de cristal corrido
        v.solido(-50, 38, -24, 24, 29, 50, casco(29, 22, 32, .36, 3, 48, -49, 30, -47, 32, -22, 45, -8, 48, 4, 47.4, 36, 29), (x, y, z, k) -> {
            if (k <= 1 || k == 4) return Math.abs(y) > 19.6 - (z - 32) * .36 ? c : vidrio(y * 1.3 + z * 1.6);
            if (k == 2 || k == 3) return vidrio(y * 1.3 + x * .7);
            if (k >= 8) return CROMO;
            if (z < 33) return CROMO;
            if (x < -40 + (z - 33) * 1.6 || x > 29 - (z - 33) * 1.9) return c;
            return Math.abs(x + 4) < 1 ? CARBON : vidrio(x * 1.1 + z * 1.4);
        });
        m.parte();
        for (int l = -1; l <= 1; l += 2) {
            v.tubo(d(19, l * 21, 33), d(19, l * 26, 35), .9, .9, CARBON);
            v.elipse(18, l * 27.6, 36, 2.6, 3.4, 2.3, c);
        }
        m.parte();
        v.brilla = true;
        v.tubo(d(56, -18, 21.4), d(56, 18, 21.4), 1, 1, 0xdff8ff);
        for (int l = -1; l <= 1; l += 2) v.tubo(d(55.5, l * 18, 21.4), d(45, l * 24, 24.6), 1.5, .9, 0xf4fdff);
        v.tubo(d(-58, -22, 23), d(-58, 22, 23), 1.2, 1.2, 0xff3c54);
        v.brilla = false;
    }

    // ================================================================ scooter

    private void scooter() {
        final int crema = 0xfff6e8, piel = 0xa8643c;
        for (int i = 0; i < 2; i++) v.elipse(i == 0 ? -21 : 22, 0, 8.5, 8.5, 3.6, 8.5, LLANTA, (a, b, h) -> {
            double q = Math.hypot(a, h);
            return Math.abs(b) < .2 || q > .7 ? LLANTA : q > .56 ? crema : q < .2 ? 0x8a8e9c : CROMO;
        });
        m.parte();
        v.elipse(-18, 0, 18, 15, 9, 10, c, (x, y, z) -> Math.abs(y) > .5 && Math.hypot(x + .1, z + .1) < .34 ? crema : z < -.75 ? -1 : c);       // cofres
        m.caja(-8, -6.5, 8.5, 12, 6.5, 12, c, 0x50545f);
        m.parte();
        v.tubo(d(11, 0, 11), d(17, 0, 36), 6.2, 5, c);
        v.tubo(d(12.8, 0, 13), d(18.6, 0, 35), 4.6, 3.6, crema);
        v.elipse(22, 0, 15, 9.5, 5, 5.4, c);
        m.parte();
        v.tubo(d(17, 0, 36), d(16, 0, 46), 1.8, 1.8, CROMO);
        v.elipse(18, 0, 45, 5, 5.2, 4.6, c);
        v.tubo(d(14, -12, 47), d(14, 12, 47), 1.1, 1.1, CROMO);
        for (int l = -1; l <= 1; l += 2) {
            v.tubo(d(14, l * 9, 47), d(14, l * 14, 47), 1.8, 1.8, 0x3a2c30);
            v.tubo(d(15, l * 9, 48), d(13, l * 15, 55), .6, .6, CROMO);
            v.elipse(13, l * 15.5, 56, 1.4, 3, 2.6, CROMO);
        }
        m.parte();
        v.elipse(-15, 0, 29, 16, 7, 4, piel, (x, y, z) -> Math.abs(x - .12) < .04 ? 0x7a4428 : piel);
        v.tubo(d(-32, 0, 24), d(-36, 0, 27), 1.4, 1.4, CROMO);
        m.caja(-39, -8, 27, -27, 8, 29, CROMO, CROMO);
        m.caja(-38, -7, 29, -28, 7, 38, 0xd89858, 0xe8b070);
        m.parte();
        v.tubo(d(-4, 7, 7), d(-28, 8, 7), 2, 2.4, CROMO);
        v.brilla = true;
        v.elipse(22, 0, 45, 2.4, 3.6, 3.6, 0xfff4cc);
        v.elipse(-32.5, 0, 20, 1.8, 2.8, 2, 0xff4454);
        v.brilla = false;
    }
}
