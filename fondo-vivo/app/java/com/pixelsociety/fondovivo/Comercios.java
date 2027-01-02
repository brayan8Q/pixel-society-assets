package com.pixelsociety.fondovivo;

/** El centro de la ciudad: banco, cantina, bar, discoteca, plaza comercial y agencia de autos. */
final class Comercios {
    private Comercios() {
    }

    private static double[] d(double x, double y, double z) { return new double[]{x, y, z}; }

    // ================================================================ banco

    /** COCHINITO: marmol, azul marino y oro; una boveda redonda y un cochinito gigante al que le caen monedas. */
    static final class Banco extends Interior {
        private static final int ORO = 0xe8b848, AZUL = 0x24386c, ROSA = 0xffa0b8;

        Banco(long s) {
            super(340, 330, 168, s);
            cupo = 6;
            cielo = new int[]{0xb8d0f0, 0xf4ecd8, 0x101838, 0x38446c};
            tierra = 0x6c7088;
            deDia = new double[]{.95, .94, .95};
            deNoche = new double[]{.6, .56, .62};
        }

        void uniforma(Persona p, Puesto u) {
            if (u.que == ESPERA) {
                p.mujer = false;
                p.cuerpo = Persona.FUERTE;
                p.prenda = Persona.SENCILLA;
                p.ropa = p.playera = AZUL;
                p.pantalon = 0x1c2444;
                p.sombrero = Persona.CACHUCHA;
                p.tocado = AZUL;
                p.negros = true;
                return;
            }
            p.prenda = Persona.SACO;
            p.ropa = AZUL;
            p.ropa2 = 0xf6f0ee;
            p.sombrero = 0;
        }

        private int pared(double a, double z) {
            if (z < 9) return ORO;
            double x = (a % 66 + 66) % 66;
            if (x < 15) return z < 18 || z > 146 ? ORO : x < 1 || x > 14 ? 0xc8c0cc : ((int) x / 3 & 1) == 0 ? 0xf8f4f6 : 0xdcd6e0;
            if (z < 52) return z > 49 ? ORO : 0x2c4480;
            return Lugares.ruido(a / 4, z / 4) > 243 ? 0xf8f0e0 : 0xf0e6d2;
        }

        void amuebla() {
            cuarto((x, y) -> {
                double a = x % 44 - 22, b = y % 44 - 22;
                if (Math.abs(a) + Math.abs(b) < 8) return ORO;
                if (Math.abs(a) > 21.4 || Math.abs(b) > 21.4) return 0xb8b0c4;
                double m = Math.sin(x * .09 + 2 * Math.sin(y * .06) + Math.floor(x / 44) * 3);
                return ((int) (x / 44) + (int) (y / 44) & 1) == 0 ? Math.abs(m) < .06 ? 0xd8d0dc : 0xf8f4f6 : Math.abs(m) < .06 ? 0x4a609c : 0x2c4480;
            }, this::pared, this::pared, ORO);
            puerta(IZQ, 286, ORO, 0x4a5478);
            neon(DER, 92, 136, 3.3, "COCHINITO", 0xffc850, SIEMPRE);
            // boveda
            obj();
            caja(0, 44, 0, 5, 142, 122, 0x6a7088, 0x8a90a8);
            parte();
            v.elipse(5, 93, 62, 9, 47, 50, 0x8a90a8, (x, y, z) -> {
                double r = Math.hypot(y, z), a = Volumen.angulo(z, y);
                return r > .9 ? 0x5a6078 : r > .8 ? ((int) ((a + 4) * 5) & 1) == 0 ? ORO : 0xb8bcd0 : r > .74 ? 0x5a6078 : 0xb0b6cc;
            });
            parte();
            for (int i = 0; i < 8; i++) v.bola(13, 93 + 30 * Math.cos(i * .785), 62 + 32 * Math.sin(i * .785), 2.6, ORO);
            huella(0, 44, 12, 142, 60);
            foco(50, 93, 70, 0xffd890, 110, .4, DE_NOCHE);
            // ventanillas
            obj();
            caja(84, 62, 0, 312, 84, 42, (x, y, z) -> {
                double a = x * 228 % 38;
                return y > .99 ? z > .9 || z < .1 ? ORO : a < 2 || a > 36 || z > .8 || z < .2 ? 0x4a2c24 : 0x6a4030 : 0x4a2c24;
            });
            parte();
            caja(80, 58, 42, 316, 88, 46, 0xf8f4f6, 0xffffff);
            huella(80, 24, 316, 88, 46);
            for (int i = 0; i < 4; i++) {
                obj();
                caja(82 + i * 76, 72, 46, 86 + i * 76, 76, 92, ORO, ORO);
            }
            obj();
            caja(82, 72, 90, 314, 76, 96, ORO, 0xffd878);
            for (int i = 0; i < 3; i++) {
                final int n = i + 1;
                double x = 122 + i * 76;
                obj();
                v.brilla = true;
                caja(x - 12, 73, 96, x + 12, 76, 110, (a, b, z) -> b > .99 && letra("" + n, a * 9 - 3, (1 - z) * 7 - 1) ? 0xffffff : 0x2c8c5c);
                v.brilla = false;
                obj();
                caja(x + 14, 64, 46, x + 28, 74, 57, 0x3a4058, 0x50587a);
                for (int k = 0; k < 3; k++) v.cilindro(x - 24 + k * 6, 82, 46, 48 + k * 1.6, 2.6, 2.6, ORO, 0xffe080);
                pon(x, 42, PI / 2, ATIENDE).personal();
                pon(x, 112, -PI / 2, PIDE).dura(9);
            }
            // fila con cordones
            for (int f = 0; f < 2; f++) {
                obj();
                for (int i = 0; i < 4; i++) {
                    double x = 110 + i * 46, y = 148 + f * 34;
                    v.cilindro(x, y, 0, 2, 6, 5.5, ORO, ORO);
                    v.cilindro(x, y, 2, 30, 1.5, 1.5, ORO, ORO);
                    v.bola(x, y, 31, 2.8, 0xffd878);
                    if (i < 3) for (int k = 0; k < 6; k++) {
                        double u = k / 6., w = (k + 1) / 6.;
                        v.tubo(d(x + 46 * u, y, 27 - 36 * u * (1 - u)), d(x + 46 * w, y, 27 - 36 * w * (1 - w)), 1.7, 1.7, 0xc02c48);
                    }
                }
                huella(108, 146 + f * 34, 250, 150 + f * 34, 7);
            }
            pon(128, 165, 0, CELULAR).etapa(0).dura(5);
            pon(168, 165, 0, ESPERA).etapa(0).dura(5);
            pon(208, 165, 0, PLATICA).etapa(0).dura(5);
            // cajeros
            for (int i = 0; i < 2; i++) {
                double y = 176 + i * 40;
                obj();
                caja(0, y, 0, 24, y + 34, 84, 0x2c4480, 0x3c5898);
                caja(24, y + 2, 64, 24.8, y + 32, 82, (a, b, z) -> letra("24 H", (1 - b) * 21 - 3, (1 - z) * 9 - 2) ? 0xffffff : 0xff6a90);
                v.brilla = true;
                caja(24, y + 6, 44, 24.8, y + 28, 60, (a, b, z) -> z > .7 ? 0xd0f4ff : ((int) (b * 6) & 1) == 0 && z > .2 && z < .55 ? 0x58d090 : 0x58a8e0);
                v.brilla = false;
                caja(24, y + 4, 34, 32, y + 30, 38, 0xb8bcd0, 0xd8dcec);
                huella(0, y, 32, y + 34, 70);
                pon(54, y + 17, PI, JUEGA).dura(9);
                halo(26, y + 17, 52, 0x68c0ff, 24, .3, SIEMPRE);
            }
            // el cochinito gigante
            obj(252, 246, 0, 0, 1);
            v.cilindro(0, 0, 0, 7, 46, 46, 0x2c4480, 0xf8f4f6);
            v.cilindro(0, 0, 7, 13, 38, 38, ORO, 0xffd878);
            obj(252, 246, 13, PI / 4 + .35, 1);
            for (int i = 0; i < 4; i++) v.cilindro(i < 2 ? 15 : -15, i % 2 == 0 ? 12 : -12, 0, 14, 6.5, 7, 0xf088a4, 0xf088a4);
            parte();
            v.elipse(0, 0, 32, 32, 25, 24, ROSA, (x, y, z) -> z > .93 && Math.abs(y) < .07 && Math.abs(x) < .34 ? 0x5a2438 : ROSA);
            parte();
            v.elipse(31, 0, 31, 7, 9, 7.5, 0xf088a4);
            for (int l = -1; l <= 1; l += 2) {
                v.elipse(37.4, l * 3.4, 31, 1.2, 1.5, 2.4, 0xa03c5c);
                v.elipse(25, l * 11, 42, 2.4, 2.6, 3.4, 0x2a1420);
                v.bola(27, l * 11.4, 43.4, 1, 0xffffff);
                v.elipse(12, l * 15, 52, 4, 6, 8, 0xf088a4);
                v.elipse(28, l * 17, 33, 3, 4, 3, 0xff7898);
            }
            for (int i = 0; i < 7; i++) v.bola(-32 - 2 * Math.cos(i), 3.4 * Math.sin(i * 1.3), 36 + i, 1.8, 0xf088a4);
            huella(212, 206, 292, 286, 60);
            pon(196, 226, .4, ADMIRA).dura(9);
            pon(240, 306, -PI / 2, ADMIRA).dura(9);
            foco(252, 246, 110, 0xffe0a0, 130, .6, DE_NOCHE);
            // monedas tiradas, sillon y plantas
            obj();
            for (int i = 0; i < 11; i++) v.cilindro(252 + 42 * Math.cos(i * 2.4), 246 + 42 * Math.sin(i * 2.4), 7, 8.6 + i % 3, 3.4, 3.4, ORO, 0xffe080);
            sillon(104, 262, 196, 308, false, 0x2c4480);
            pon(128, 286, 0, PI / 2, CELULAR, 128, 318).dura(8);
            planta(322, 110, 0, PALMA, 1.5, ORO);
            planta(22, 158, 0, PALMA, 1.2, AZUL);
            planta(318, 312, 0, MONSTERA, 1.5, 0xf8f4f6);
            pon(36, 250, .2, ESPERA).personal();
            for (int i = 0; i < 3; i++) foco(100 + i * 80, 100, 150, 0xffe8c0, 170, .55, DE_NOCHE);
        }

        void mueve() {
            obj();
            double a = .9 * Math.sin(t * .5);
            for (int i = 0; i < 5; i++) {
                double k = a + i * 1.2566;
                v.tubo(d(15, 93, 62), d(16, 93 + 15 * Math.cos(k), 62 + 15 * Math.sin(k)), 1.7, 1.7, ORO);
                v.bola(16, 93 + 15 * Math.cos(k), 62 + 15 * Math.sin(k), 2.7, 0xffd878);
            }
            v.bola(16, 93, 62, 4, 0xffd878);
            for (int i = 0; i < 2; i++) {        // monedas que caen
                double u = ciclo(2.6, i * .5), z = 150 - 78 * u * u * 1.15;
                if (z < 70) continue;
                obj(252, 246, z, t * 5 + i, 1);
                v.elipse(0, 0, 0, 5.5, 1.5, 5.5, 0xffd050, (x, y, h) -> Math.hypot(x, h) > .75 ? ORO : Math.abs(x) < .2 && Math.abs(h) < .5 ? ORO : 0xffe080);
            }
        }
    }

    // ================================================================ cantina

    /** LA TUZA: puertas de vaiven, mariachi en vivo, domino y una barra de madera con botellas de todos colores. */
    static final class Cantina extends Interior {
        private static final int NARANJA = 0xe88840, VERDE = 0x2c7c5c, MADERA = 0x8a5430;

        Cantina(long s) {
            super(330, 330, 158, s);
            cupo = 6;
            cielo = new int[]{0xf8b878, 0xfce4b0, 0x2a1430, 0x8c4438};
            tierra = 0x8c5034;
            deDia = new double[]{.9, .84, .78};
            deNoche = new double[]{.56, .44, .44};
            comida = bebida = Persona.VASO;
        }

        void viste(Persona p) {
            alguien(p);
            if (r.nextInt(3) == 0) {
                p.sombrero = Persona.VAQUERO;
                p.tocado = uno(0xd8c0a0, 0x8a5a3a, 0xf6f0e0);
                p.prenda = Persona.CUADROS;
            }
        }

        void uniforma(Persona p, Puesto u) {
            if (u.que == TOCA) {
                p.mujer = u.x < 60;
                p.barba = p.mujer ? 0 : 3;
                p.pelo = p.mujer ? Persona.TRENZAS : Persona.CORTO;
                p.tinte = 0x2a1e20;
                p.prenda = Persona.SACO;
                p.ropa = 0x26222e;
                p.ropa2 = 0xf6f0ee;
                p.pantalon = 0x26222e;
                p.abajo = p.mujer ? Persona.FALDA_LARGA : 0;
                p.sombrero = Persona.VAQUERO;
                p.tocado = 0x3a3040;
                p.bufanda = 0xd83c4c;
                return;
            }
            p.mujer = false;
            p.barba = 3;
            p.cuerpo = Persona.LLENITO;
            p.prenda = Persona.SENCILLA;
            p.ropa = p.playera = 0xf6f0ee;
            p.delantal = VERDE;
            p.sombrero = 0;
        }

        private int pared(double a, double z) {
            if (z < 8) return 0x5a3420;
            if (z < 52) return z > 49 ? 0xffc850 : VERDE;
            return Lugares.ruido(a / 5, z / 5) > 236 ? 0xf09c58 : Lugares.ruido(a / 9, z / 7) < 8 ? 0xd07838 : NARANJA;
        }

        void amuebla() {
            cuarto((x, y) -> Lugares.duela(x, y, 14, 0x9a6844, 0xa87450, 0x6a4028), this::pared, this::pared, 0x8a5430);
            neon(IZQ, 150, 130, 3.1, "LA TUZA", 0x58e878, SIEMPRE);
            puerta(IZQ, 286, MADERA, 0x6a4a50);
            // puertas de vaiven
            obj();
            for (int l = 0; l < 2; l++) caja(2, l == 0 ? 262 : 287, 26, 5, l == 0 ? 285 : 310, 72, (x, y, z) -> x > .99 && y > .12 && y < .88 && z > .1 && z < .9 ? ((int) (z * 11) & 1) == 0 ? 0xa86c40 : 0x7a4a2c : 0x94603a);
            // contrabarra
            obj();
            caja(96, 0, 0, 300, 20, 36, 0x6a4028, MADERA);
            caja(96, 0, 36, 300, 5, 128, 0x5a3420, MADERA);
            for (int i = 0; i < 3; i++) caja(96, 4, 58 + i * 23, 300, 17, 60.5 + i * 23, MADERA, 0xa86c40);
            for (int i = 0; i < 2; i++) caja(i == 0 ? 92 : 300, 0, 0, i == 0 ? 97 : 305, 20, 132, 0x6a4028, MADERA);
            caja(90, 0, 128, 307, 22, 134, MADERA, 0xa86c40);
            for (int i = 0; i < 3; i++) botes(104, 11, 60.5 + i * 23, 296, 8.2, 2.7, 13, 0xd8a030, 0x3c9c5c, 0xe8e0d0, 0xb84830, 0x4890c0, 0xc88030, 0xf0d070);
            botes(106, 10, 36, 290, 9.5, 3.2, 9, 0xf4f8fa, 0xe0eef4);
            foco(198, 30, 90, 0xffb860, 150, .6, SIEMPRE);
            // barra
            obj();
            caja(104, 66, 0, 292, 86, 38, (x, y, z) -> {
                double a = (x * 188) % 31.3;
                return y > .99 && a > 4 && a < 27 && z > .16 && z < .84 ? a > 6 && a < 25 && z > .22 && z < .78 ? 0x94603a : 0x5a3420 : MADERA;
            });
            parte();
            caja(100, 62, 38, 296, 90, 42, 0x5a3420, 0xb87844);
            huella(100, 26, 296, 90, 42);
            obj();
            v.tubo(d(104, 91, 9), d(292, 91, 9), 1.6, 1.6, 0xe0b050);
            for (int i = 0; i < 3; i++) {
                v.cilindro(118 + i * 4, 72, 42, 60, 1.3, 1.3, 0xe0b050, 0xe0b050);
                v.elipse(118 + i * 4, 76, 60, 1.6, 4, 1.6, new int[]{0xd83c4c, 0x2c5ca8, 0x3c9c5c}[i]);
            }
            for (int i = 0; i < 3; i++) v.cilindro(160 + i * 42, 74, 42, 50, 3, 3.6, 0xf0b840, 0xfff8e8);
            pon(170, 44, PI / 2, COCTEL).personal();
            for (int i = 0; i < 4; i++) {
                double x = 130 + i * 44;
                banquito(x, 112, 26, 0xc83c44);
                pon(x, 112, 10, -PI / 2, COME, x, 140).dura(16);
            }
            // domino
            mesa(104, 226, 27, 33, 0x2c7c5c, MADERA);
            for (int i = 0; i < 4; i++) {
                double g = i * PI / 2, x = 104 - 42 * Math.cos(g), y = 226 - 42 * Math.sin(g);
                silla(x, y, g, 0xe8b048, MADERA);
                pon(x, y, 0, g, DOMINO, x + (i % 2 == 0 ? 0 : 32), y + (i % 2 == 0 ? 32 : 0)).dura(26);
            }
            obj(104, 226, 33, .2, 1);
            for (int i = 0; i < 9; i++) caja(-14 + i * 3.4, -2 + i % 3 * 2.6, 0, -11.4 + i * 3.4, 2.4 + i % 3 * 2.6, 1.2, i % 2 == 0 ? 0xfffaf0 : 0xf0e8d8);
            // mesa de barril
            obj(238, 212, 0, 0, 1);
            v.cilindro(0, 0, 0, 18, 15, 19, 0x94603a, 0x94603a);
            v.cilindro(0, 0, 18, 36, 19, 16, 0x94603a, 0xc08450);
            v.cilindro(0, 0, 7, 9.5, 17.4, 18, 0x50545f, 0x50545f);
            v.cilindro(0, 0, 27, 29.5, 18.4, 17.6, 0x50545f, 0x50545f);
            parte();
            for (int i = 0; i < 3; i++) v.cilindro(8 * Math.cos(i * 2.1), 8 * Math.sin(i * 2.1), 36, 44, 2.8, 3.2, 0xf0b840, 0xfff8e8);
            huella(221, 195, 255, 229, 36);
            pon(238, 180, PI / 2, BRINDA).dura(12);
            pon(272, 212, PI, BRINDA).dura(12);
            pon(232, 246, -PI / 2, BRINDA).dura(12);
            // tarima del mariachi
            obj();
            caja(6, 20, 0, 74, 176, 10, MADERA, 0xb87844);
            huella(6, 20, 74, 176, 12);
            for (int i = 0; i < 3; i++) {
                double y = 48 + i * 48;
                pon(i == 1 ? 48 : 40, y, 10, .25, TOCA, 100, y).personal();
            }
            foco(60, 96, 120, 0xffd890, 150, .7, SIEMPRE);
            cuadro(IZQ, 28, 66, 44, 56, 0xffc850, (u, w) -> {
                if (w > .78) return letra("LUCHA", u * 23 - 2, (w - .8) * 32) ? 0xffffff : 0xc83444;
                double x = Math.abs(u - .5), y = w - .4;
                if (Math.hypot(x, y * .8) < .24) return Math.hypot(x - .11, y) < .07 ? 0xffffff : y > .12 && x < .09 ? 0xffffff : x < .03 ? 0xffc840 : 0x2c5cc8;
                return y > .18 && x < .36 ? 0xe0a070 : ((int) ((Math.atan2(y, u - .5) + 4) * 4) & 1) == 0 ? 0xffe080 : 0xffc040;
            });
            cuadro(DER, 20, 74, 56, 44, 0xd8a050, (u, w) -> {
                double x = (u - .5) * 1.3, y = w - .5;
                if (Math.hypot(x, y) < .34 && y > -.2) return Math.hypot(Math.abs(x) - .12, y + .02) < .05 ? 0x201014 : Math.hypot(x, y - .1) < .05 ? 0xff8a90 : Math.abs(x) < .05 && y > .15 && y < .26 ? 0xffffff : 0xa87444;
                return Math.abs(y + .22) < .05 && Math.abs(x) < .46 || y < -.2 && y > -.44 && Math.abs(x) < .2 ? 0xe8c060 : 0x3c9c8c;
            });
            planta(312, 30, 0, CACTUS, 1.6, 0xd83c4c);
            planta(310, 308, 0, CACTUS, 1.3, 0xffc850);
            for (int i = 0; i < 2; i++) colgante(i == 0 ? 104 : 238, i == 0 ? 226 : 212, 106, 0x3c9c5c, 0xffc060, 140, SIEMPRE);
            colgante(200, 78, 112, 0xd83c4c, 0xffc060, 130, DE_NOCHE);
            encendido = .5;
        }

        void mueve() {
            final int[] c = {0xe8418c, 0xffc83c, 0x30b8b4, 0x8a5cd0, 0x58b848};
            for (int i = 0; i < 15; i++) {
                double u = (i + .5) / 15, h = 150 - 16 * 4 * u * (1 - u);
                obj(262 * u, 262 * (1 - u), h, PI / 4, 1);
                v.acuesta(.22 * onda(.35, i * .17));
                final int k = c[i % 5];
                caja(-.5, -12, -17, .5, 12, 0, (x, y, z) -> {
                    if (z < .18 && ((int) (y * 6) & 1) == 0) return -1;
                    double p = Math.abs(y - .5), q = Math.abs(z - .58);
                    return p + q < .3 && p + q > .17 || p + q < .07 ? -1 : k;
                });
            }
        }

        void encima() {
            notas(50, 50, 100, 0xffe080);
            notas(50, 140, 100, 0xff9ab8);
        }
    }

    // ================================================================ bar de noche

    /** MEDIANOCHE: bar art deco esmeralda y oro, piano en vivo, terciopelo y una pared de botellas iluminada. */
    static final class Bar extends Interior {
        private static final int ORO = 0xe0b050, ESMERALDA = 0x14443c, VINO = 0x8c2444;

        Bar(long s) {
            super(330, 330, 164, s);
            cupo = 6;
            cielo = new int[]{0x6c74ac, 0xd8a0a8, 0x0c1030, 0x3c2850};
            tierra = 0x3c2c34;
            deDia = new double[]{.68, .62, .64};
            deNoche = new double[]{.48, .42, .5};
            comida = bebida = Persona.VASO;
        }

        void viste(Persona p) {
            alguien(p);
            p.sombrero = 0;
            p.prenda = p.mujer ? uno(Persona.VESTIDO, Persona.VESTIDO, Persona.SACO) : uno(Persona.SACO, Persona.SACO, Persona.CHALECO);
            p.ropa = uno(0x26262e, 0x2c3550, 0x8c2444, 0x1f6a58, 0x6a4a9c, 0xd8c0a0);
            p.ropa2 = uno(0xf6f0ee, 0x26262e);
            p.pantalon = 0x26262e;
            p.abajo = 0;
        }

        void uniforma(Persona p, Puesto u) {
            p.prenda = u.que == PIANO ? Persona.SACO : Persona.CHALECO;
            p.ropa = u.que == PIANO ? 0xf6f0ee : 0x26262e;
            p.ropa2 = u.que == PIANO ? 0x26262e : 0xf6f0ee;
            p.sombrero = u.que == PIANO ? Persona.BOINA : 0;
            p.tocado = 0x26262e;
        }

        private int pared(double a, double z) {
            if (z < 9) return ORO;
            if (z < 48) return z > 45 ? ORO : (a % 22 + 22) % 22 < 1.2 ? 0x3c2420 : 0x54342c;
            double x = Math.abs((a % 36 + 36) % 36 - 18), y = (z - 48) % 30;
            double k = Math.hypot(x, y);
            return k < 29 && (Math.abs(k - 27) < .8 || Math.abs(k - 19) < .7 || Math.abs(k - 11) < .7) ? 0x9c8444 : k < 27 && y > 1 && Math.abs(x / Math.max(1, y) % .5 - .25) < .03 ? 0x2c6454 : ESMERALDA;
        }

        void amuebla() {
            cuarto((x, y) -> {
                double b = Math.floor(x / 14), c = ((int) b & 1) == 0 ? y + (x % 14) : y - (x % 14);
                if (x % 14 < .9 || (c % 8 + 8) % 8 < .9) return 0x3c2420;
                return Lienzo.mix(0x5c3828, 0x744a34, Lugares.ruido(b, Math.floor(c / 8)) / 255.);
            }, this::pared, this::pared, ORO);
            puerta(IZQ, 290, ORO, 0x3c3040);
            ventana(IZQ, 34, 54, 92, 82, ORO, 3);
            neon(IZQ, 140, 132, 2.1, "MEDIANOCHE", 0xffd060, SIEMPRE);
            // pared de botellas
            obj();
            caja(60, 0, 0, 300, 16, 38, 0x2c1c1c, 0x54342c);
            caja(60, 0, 38, 300, 3, 140, ORO, ORO);
            v.brilla = true;
            v.plano = true;
            caja(64, 3, 42, 296, 3.6, 137, (x, y, z) -> {
                double a = Math.abs(x - .5) * 2, h = z;
                return Lienzo.mix(0xffe8a8, 0xe88c38, Math.floor(Math.min(1, Math.hypot(a * .9, (h - .4) * 1.1)) * 9) / 9);
            });
            v.brilla = v.plano = false;
            for (int i = 0; i < 4; i++) {
                obj();
                caja(62, 3, 58 + i * 22, 298, 14, 60 + i * 22, ORO, 0xf4cc78);
                if (i < 3) botes(70, 9, 60 + i * 22, 290, 9, 2.8, 13, 0x2c6c4c, 0xa84428, 0xe8f0f0, 0x3c4c8c, 0xd89030, 0x6c2c5c, 0xf0e0a8);
            }
            foco(180, 30, 90, 0xffb050, 190, .9, SIEMPRE);
            halo(180, 4, 90, 0xffb050, 110, .16, SIEMPRE);
            obj();
            caja(84, 62, 0, 280, 84, 39, (x, y, z) -> {
                double a = (x * 196) % 28 - 14;
                return y > .99 ? Math.abs(Math.hypot(a, z * 39 - 2) - 13) < 1 || Math.abs(Math.hypot(a, z * 39 - 2) - 8) < .9 || z > .93 ? ORO : 0x1c5c50 : 0x14443c;
            });
            parte();
            caja(80, 58, 39, 284, 89, 43, ORO, 0xf0ecf0);
            huella(80, 24, 284, 89, 43);
            obj();
            for (int i = 0; i < 3; i++) {
                double x = 130 + i * 52;
                v.cilindro(x, 76, 43, 44, 3, 3, 0xe8f4f8, 0xe8f4f8);
                v.cilindro(x, 76, 44, 49, .7, .7, 0xe8f4f8, 0xe8f4f8);
                v.cilindro(x, 76, 49, 54, .8, 4.6, 0xe8f4f8, new int[]{0xff7090, 0x80e0a0, 0xffc050}[i]);
            }
            pon(150, 42, PI / 2, COCTEL).personal();
            pon(226, 42, PI / 2, COCTEL).personal();
            for (int i = 0; i < 4; i++) {
                double x = 108 + i * 49;
                banquito(x, 110, 26, VINO);
                pon(x, 110, 10, -PI / 2, COME, x, 138).dura(18);
            }
            // piano de cola
            obj(238, 208, 0, 0, 1);
            for (int i = 0; i < 3; i++) v.cilindro(new int[]{-24, -24, 26}[i], new int[]{-26, 24, 0}[i], 0, 20, 2.4, 3, 0x1c1620, 0x1c1620);
            parte();
            caja(-30, -32, 20, 0, 32, 33, 0x1c1620, 0x342c40);
            v.elipse(4, -8, 26.5, 34, 23, 7.4, 0x1c1620);
            v.cilindro(4, -8, 24, 33, 24, 24, 0x1c1620, 0x342c40);
            caja(-38, -31, 20, -29, 31, 28, 0x1c1620, 0x342c40);
            caja(-37, -28, 28, -30, 28, 29.4, (x, y, z) -> {
                double a = y * 28;
                int i = (int) a % 7;
                return x > .45 && a - Math.floor(a) < .55 && i != 2 && i != 6 ? 0x1c1620 : a - Math.floor(a) < .12 ? 0xc8c0cc : 0xfffaf4;
            });
            parte();
            v.cilindro(12, -14, 33, 43, 4, 4.6, 0xe8f4f8, 0xffd880);
            obj(182, 208, 0, 0, 1);
            caja(-9, -15, 11, 9, 15, 16, VINO, 0xa83458);
            for (int i = 0; i < 4; i++) caja(i < 2 ? -8 : 5, i % 2 == 0 ? -14 : 11, 0, i < 2 ? -5 : 8, i % 2 == 0 ? -11 : 14, 11, ORO);
            huella(168, 176, 276, 240, 33);
            pon(184, 208, 0, 0, PIANO, 156, 208).personal();
            foco(216, 208, 120, 0xffe0b0, 130, .8, SIEMPRE);
            // gabinetes de terciopelo
            for (int i = 0; i < 2; i++) {
                double y = 142 + i * 64;
                sillon(4, y, 46, y + 58, true, VINO);
                mesa(74, y + 29, 14, 30, 0xf0ecf0, ORO);
                obj(74, y + 29, 30, 0, 1);
                v.cilindro(0, 0, 0, 5, 1.6, 1.6, ORO, ORO);
                v.brilla = true;
                v.cilindro(0, 0, 5, 12, 5, 3, 0xffd890, 0xffe8b8);
                v.brilla = false;
                foco(74, y + 29, 50, 0xffb868, 80, .7, SIEMPRE);
                halo(74, y + 29, 38, 0xffb868, 24, .4, SIEMPRE);
                pon(28, y + 18, 0, 0, COME, 56, y + 2).dura(18);
                pon(28, y + 42, 0, 0, TELE, 56, y + 58).dura(18);
            }
            tapete(150, 166, 290, 262, (x, y) -> {
                double a = Math.abs(x - .5), b = Math.abs(y - .5), k = Math.hypot(a * 1.4, b) * 12 % 1;
                return a > .48 || b > .47 ? ORO : k < .2 ? ORO : k < .6 ? 0x1c5c50 : 0x14443c;
            });
            pon(206, 290, -PI / 2, BRINDA).dura(12);
            pon(244, 292, -PI * .62, BRINDA).dura(12);
            pon(168, 284, -PI * .3, ADMIRA).dura(10);
            planta(312, 24, 0, PALMA, 1.6, ORO);
            planta(20, 20, 0, MONSTERA, 1.4, ORO);
            planta(312, 306, 0, PALMA, 1.3, ORO);
            for (int i = 0; i < 3; i++) {      // lamparas de globo
                double x = 110 + i * 70;
                obj(x, 76, 118, 0, 1);
                v.tubo(d(0, 0, 8), d(0, 0, 70), .7, .7, ORO);
                v.brilla = true;
                v.bola(0, 0, 0, 8, 0xffe8b8);
                v.brilla = false;
                v.cilindro(0, 0, 6, 10, 4, 2, ORO, ORO);
                halo(x, 76, 118, 0xffc878, 30, .4, SIEMPRE);
                foco(x, 76, 108, 0xffc070, 110, .4, SIEMPRE);
            }
        }

        void encima() { notas(240, 196, 60, 0xffe080); }
    }

    // ================================================================ discoteca

    /** PRISMA: todo negro y neon; pista de luz, pantallota con visuales, rayos y un chorro de gente. */
    static final class Disco extends Interior {
        private static final int[] C = {0xff3c9c, 0x38e0ff, 0x9c5cff, 0xffd040, 0x58ff90, 0xff6a38};

        Disco(long s) {
            super(340, 340, 168, s);
            cupo = 13;
            cielo = new int[]{0x3c2c6c, 0x8c4c8c, 0x0a0820, 0x2c1048};
            tierra = 0x2c2444;
            deDia = new double[]{.42, .36, .54};
            deNoche = new double[]{.36, .3, .48};
            comida = bebida = Persona.VASO;
        }

        void viste(Persona p) {
            alguien(p);
            p.ropa = uno(0xff3c9c, 0x38e0ff, 0x9c5cff, 0xffd040, 0xf6f0ee, 0x26262e, 0xd8dce8);
            p.negros = r.nextInt(3) == 0;
            p.cadena = r.nextInt(3) == 0 ? 0xffc840 : -1;
            p.tinte = r.nextInt(3) == 0 ? uno(0xf06ea8, 0x5a6ae0, 0x3ca88c, 0xe4b864) : p.tinte;
        }

        void uniforma(Persona p, Puesto u) {
            p.prenda = u.que == DJ ? Persona.SUDADERA : Persona.TIRANTES;
            p.ropa = u.que == DJ ? 0xf6f0ee : 0x26262e;
            p.ropa2 = 0xff3c9c;
            p.negros = true;
            p.colorAudifonos = 0x38e0ff;
            if (u.que == BAILA) {
                p.ropa = 0xd8dce8;
                p.pantalon = 0xd8dce8;
                p.zapato = 0xff3c9c;
            }
        }

        private int pared(double a, double z) {
            if (z < 5) return 0xff3c9c;
            if (z > 158 && z < 161) return 0x38e0ff;
            double x = (a % 40 + 40) % 40, y = z % 40;
            boolean arriba = x + y < 40;
            int k = Lugares.ruido(Math.floor(a / 40) * 2 + (arriba ? 0 : 1), Math.floor(z / 40));
            return Math.abs(x + y - 40) < .8 || x < .7 || y < .7 ? 0x4c3c7c : Lienzo.mix(0x1c1638, 0x342a5c, k / 255.);
        }

        void amuebla() {
            cuarto((x, y) -> x > 84 && x < 296 && y > 104 && y < 306 ? 0x14101c : ((int) (x / 12) + (int) (y / 12) & 1) == 0 ? 0x221c34 : 0x2a2340, this::pared, this::pared, 0x3c3060);
            puerta(IZQ, 296, 0x38e0ff, 0x3c2c5c);
            neon(IZQ, 110, 112, 4.2, "PRISMA", 0xff4cb0, SIEMPRE);
            // tarima del dj
            obj();
            caja(96, 2, 0, 262, 74, 14, (x, y, z) -> y > .99 && z > .3 && z < .7 ? 0xff3c9c : 0x1c1830);
            obj();
            caja(134, 46, 14, 224, 66, 50, 0x1c1830, 0x342c50);
            for (int i = 0; i < 2; i++) v.cilindro(154 + i * 50, 56, 50, 52, 9, 9, 0x8a8c98, 0x14121a, (x, y, z) -> Math.hypot(x, y) < .3 ? 0x38e0ff : ((int) (Math.hypot(x, y) * 9) & 1) == 0 ? 0x1c1a24 : 0x2c2a36);
            caja(170, 48, 50, 188, 64, 53, 0x50545f, 0x6a6e7c);
            huella(96, 2, 262, 74, 50);
            pon(179, 30, 14, PI / 2, DJ, 179, 90).personal();
            for (int i = 0; i < 2; i++) {
                double x = i == 0 ? 52 : 268;
                for (int k = 0; k < 2; k++) {
                    obj();
                    caja(x, 22, k * 46, x + 38, 58, k * 46 + 45, 0x14121c, 0x2c2838);
                    parte();
                    v.elipse(x + 19, 58, k * 46 + 22, 15, 2, 15, 0x50545f);
                    v.elipse(x + 19, 59, k * 46 + 22, 9, 2, 9, C[i + k * 2]);
                }
                huella(x, 22, x + 38, 58, 90);
            }
            // podios
            for (int i = 0; i < 2; i++) {
                double x = i == 0 ? 62 : 300, y = i == 0 ? 176 : 172;
                obj(x, y, 0, 0, 1);
                v.cilindro(0, 0, 0, 20, 19, 19, 0x342c50, 0x4c4070);
                v.brilla = true;
                v.cilindro(0, 0, 17, 19, 19.6, 19.6, C[i * 2], C[i * 2]);
                v.brilla = false;
                huella(x - 18, y - 18, x + 18, y + 18, 20);
                halo(x, y, 18, C[i * 2], 34, .3, SIEMPRE);
                pon(x, y, 20, i == 0 ? .5 : 1.1, BAILA, x, y + 34).personal();
            }
            for (int i = 0; i < 16; i++) pon(104 + i % 4 * 52 + i / 4 % 2 * 16, 124 + i / 4 * 46 + i % 3 * 6, Lugares.ruido(i, 4) / 40., BAILA).dura(18);
            // barra de luz
            obj();
            caja(4, 196, 0, 28, 262, 38, 0x1c1830, 0x1c1830);
            v.brilla = true;
            caja(28, 198, 4, 28.8, 260, 34, (x, y, z) -> ((int) ((y + z * .4) * 9) & 1) == 0 ? 0x38e0ff : 0x2c6cd8);
            v.brilla = false;
            caja(2, 194, 38, 32, 264, 41, 0xe8f0ff, 0xffffff);
            huella(2, 194, 32, 264, 40);
            botes(10, 204, 41, 10, 1, 2.6, 12, 0xff3c9c);
            botes(10, 212, 41, 10, 1, 2.6, 12, 0x58ff90);
            botes(10, 220, 41, 10, 1, 2.6, 12, 0xffd040);
            botes(20, 236, 41, 20, 1, 2.6, 6, 0xf6f0ee);
            halo(30, 230, 20, 0x38c0ff, 50, .35, SIEMPRE);
            pon(58, 218, PI, BRINDA).dura(9);
            pon(58, 250, -.4, BRINDA).dura(9);
            // zona vip
            sillon(212, 312, 306, 338, false, 0x6c2c9c);
            foco(190, 200, 60, 0xff50c0, 230, 1.05, PULSO);
            foco(190, 60, 70, 0x40c0ff, 190, .8, SIEMPRE);
            foco(40, 150, 90, 0xff50b0, 170, .5, SIEMPRE);
            foco(320, 260, 80, 0x8c5cff, 190, .6, SIEMPRE);
        }

        void mueve() {
            final double golpe = Math.abs(Math.cos(t * 7));
            pulso = .25 + .75 * golpe * golpe;
            final int paso = (int) Math.floor(t * 7 / PI), modo = paso / 12 % 4;
            obj();
            v.brilla = v.plano = true;
            caja(88, 108, 0, 292, 302, 1, (x, y, z) -> {
                double a = x * 10, b = y * 9.5;
                int i = (int) a, j = (int) b;
                if (a - i < .07 || b - j < .07) return 0x14101c;
                double k = modo == 0 ? Math.hypot(i - 4.5, j - 4.5) - paso : modo == 1 ? i + j - paso : modo == 2 ? Math.max(Math.abs(i - 4.5), Math.abs(j - 4.5)) + paso : Lugares.ruido(i + paso * 3, j) / 20.;
                int n = ((int) Math.floor(k) % 6 + 6) % 6;
                return n < 3 ? Lienzo.mix(C[(n + paso / 12) % 6], 0xffffff, .12 * golpe) : Lienzo.mix(C[(n + paso / 12) % 6], 0x1c1430, .74);
            });
            // la pantallota
            obj();
            caja(66, 1, 72, 292, 3, 154, (x, y, z) -> {
                if (x < .012 || x > .988 || z < .03 || z > .97) return 0xd8dce8;
                double a = (Math.floor(x * 76) / 76 - .5) * 2.7, b = (Math.floor(z * 28) / 28 - .5), r = Math.hypot(a, b), g = Math.atan2(b, a);
                int w;
                if (modo == 0) w = (int) Math.floor(r * 9 - t * 5 + Math.sin(g * 6) * .8);
                else if (modo == 1) w = (int) Math.floor((g / PI * 6) + r * 5 + t * 2.4);
                else if (modo == 2) return b < -.5 + .9 * Math.abs(Math.sin(Math.floor(x * 24) * 1.7 + paso * 1.3)) * (.45 + .55 * golpe) ? C[(int) (x * 24) * 6 / 24 % 6] : 0x1c1438;
                else {
                    double c = Math.abs(a) * 1.25, e = (b + .04) * 1.9;
                    boolean cara = Math.hypot(c, e) < .6 + .05 * golpe;
                    if (cara && (Math.hypot(c - .25, e - .12) < .1 || Math.hypot(c, e + .1) < .33 && Math.hypot(c, e + .02) > .33)) return 0x1c1438;
                    if (cara) return 0xffd040;
                    w = (int) Math.floor(r * 7 - t * 4);
                }
                w = (w % 6 + 6) % 6;
                return w % 2 == 0 ? C[w] : 0x1c1438;
            });
            caja(136, 66, 18, 222, 66.8, 47, (x, y, z) -> {
                int i = (int) (x * 16);
                double h = .2 + .75 * Math.abs(Math.sin(i * 1.9 + paso * 1.3)) * (.5 + .5 * golpe);
                return x * 16 - i < .2 ? 0x14101c : z < h ? z > .7 ? 0xff3c9c : z > .4 ? 0x9c5cff : 0x38e0ff : 0x1c1828;
            });
            v.plano = false;
            obj(190, 205, 150, 0, 1);
            v.elipse(0, 0, 0, 17, 17, 17, 0xd8e0f0, (x, y, z) -> {
                double a = Volumen.angulo(y, x) + t * .7, la = z * 6, lo = a * 4;
                int i = (int) Math.floor(la + 20), j = (int) Math.floor(lo + 40);
                if (la + 20 - i < .16 || lo + 40 - j < .14) return 0x6a7088;
                int h = Lugares.ruido(i * 3 + Math.floor(t * 3), j * 5);
                return h > 205 ? 0xffffff : h > 165 ? C[h % 6] : h > 90 ? 0xc0cce4 : 0x98a4c4;
            });
            v.brilla = false;
        }

        void encima() {
            double golpe = Math.abs(Math.cos(t * 7));
            for (int i = 0; i < 6; i++) {
                double x0 = sx(70 + i * 44, 4), y0 = sy(70 + i * 44, 4, 160), a = .55 * Math.sin(t * (.7 + i * .13) + i * 1.3) + .2;
                haz(x0, y0, x0 - 40 + 260 * Math.sin(a) - i * 14, y0 + 250, 2, 22, C[i], .3 + .22 * golpe);
            }
            for (int i = 0; i < 12; i++) {
                double a = i * 2.4 + t * .5, r = 70 + 40 * Math.sin(i * 1.7), x = 190 + r * Math.cos(a), y = 205 + r * Math.sin(a);
                resplandor(px, sx(x, y), sy(x, y, 0), 9, 0xffffff, .5);
            }
        }
    }

    // ================================================================ plaza comercial

    /** PLAZA AJOLOTE: terrazo claro, locales con toldo, fuente con un ajolote gigante y todos con su bolsa. */
    static final class Plaza extends Interior {
        private static final int CREMA = 0xfcf4e8, CORAL = 0xff7c68, AGUA = 0x48c0c0;

        Plaza(long s) {
            super(360, 340, 170, s);
            cupo = 9;
            cielo = new int[]{0xa0dcf0, 0xfcf0dc, 0x1c2050, 0x6c4c80};
            tierra = 0xc89c84;
            deDia = new double[]{1, .98, .97};
            deNoche = new double[]{.66, .6, .68};
        }

        void uniforma(Persona p, Puesto u) {
            p.prenda = Persona.RAYAS;
            p.ropa = CORAL;
            p.ropa2 = 0xf6f0ee;
            p.sombrero = Persona.CACHUCHA;
            p.tocado = CORAL;
            p.delantal = 0xf6f0ee;
        }

        void termina(Ser s, Puesto u) {
            if (u.que == MIRA && r.nextInt(2) == 0) s.cosa = Persona.BOLSA;
            else if (u.que == PIDE) s.cosa = Persona.NIEVE;
            else if (s.cosa == Persona.NIEVE) s.cosa = 0;
        }

        /** Un local: letrero, toldo y aparador. */
        private void local(final int pared, final double a, final String nombre, final int c, final int c2, final int fondo) {
            final double w = 96;
            cuelga(pared, a, 0, w, 106, 1, c, (u, h) -> {
                double x = u * w, z = (1 - h) * 106;
                if (x < 4 || x > w - 4 || z > 102 || z < 5) return c;
                if (x > 62) return x > 65 && x < 91 && z < 84 ? z > 40 && z < 46 && x < 69 ? 0xffffff : Lienzo.mix(0xe0f4f8, 0xb8dce8, z / 84) : c2;
                return z < 22 ? c2 : x < 7 || x > 59 || z < 25 ? claro(c, .3) : fondo;
            });
            obj();
            v.brilla = true;
            if (pared == IZQ) caja(1, a + 3, 124, 5, a + w - 3, 148, (x, y, z) -> x > .99 && rotulo(nombre, ((1 - y) * 90 - 45) / 2.1 + nombre.length() * 3, (1 - z) * 24 / 2.1 - 2) ? 0xffffff : c);
            else caja(a + 3, 1, 124, a + w - 3, 5, 148, (x, y, z) -> y > .99 && rotulo(nombre, (x * 90 - 45) / 2.1 + nombre.length() * 3, (1 - z) * 24 / 2.1 - 2) ? 0xffffff : c);
            v.brilla = false;
            for (int i = 0; i < 5; i++) {       // toldo
                obj();
                Volumen.Tela f = (x, y, z) -> ((int) ((pared == IZQ ? y : x) * 12) & 1) == 0 ? c : 0xffffff;
                if (pared == IZQ) caja(0, a, 117 - i * 4, 5 + i * 4, a + w, 121 - i * 4, f);
                else caja(a, 0, 117 - i * 4, a + w, 5 + i * 4, 121 - i * 4, f);
            }
            foco(pared == IZQ ? 30 : a + w / 2, pared == IZQ ? a + w / 2 : 30, 90, claro(c2, .5), 110, .55, DE_NOCHE);
        }

        private void sitioMira(int pared, double a) {
            if (pared == IZQ) pon(44, a, PI, MIRA).dura(8);
            else pon(a, 44, -PI / 2, MIRA).dura(8);
        }

        void amuebla() {
            cuarto((x, y) -> {
                double r = Math.hypot(x - 196, y - 190);
                if (Math.abs(r - 82) < 3) return AGUA;
                if (Math.abs(r - 90) < 1.4) return CORAL;
                if (x % 60 < 1 || y % 60 < 1) return 0xe4d4c8;
                int k = Lugares.ruido(x / 3, y / 2.4);
                return k > 247 ? 0xffb8a8 : k > 240 ? 0xa0dcd8 : k < 8 ? 0xe8c070 : r < 80 ? 0xfff4e4 : 0xfcf0e4;
            }, (a, z) -> z < 6 ? 0xffffff : z > 152 ? AGUA : CREMA, (a, z) -> z < 6 ? 0xffffff : z > 152 ? AGUA : CREMA, 0xffffff);
            local(DER, 14, "TENIS", 0x3c6ce0, 0x2c4ca8, 0xd8e8ff);
            local(DER, 126, "DULCES", 0xf05c9c, 0xb83878, 0xffe0ec);
            local(DER, 238, "CELUS", 0x3a3c50, 0x58e0c0, 0x242638);
            local(IZQ, 24, "JUGUETES", 0xf0a028, 0xe05040, 0xfff0c0);
            puerta(IZQ, 290, 0xffffff, 0x90c8d8);
            // aparadores con cosas de bulto
            for (int i = 0; i < 6; i++) {
                double x = 24 + i % 3 * 17, z = 27 + i / 3 * 26;
                int c = new int[]{0xff5050, 0xffffff, 0x58d870, 0xffc840, 0x3a3444, 0xff8ac0}[i];
                obj();
                caja(x - 7, 1, z - 2, x + 7, 12, z, 0xffffff);
                v.elipse(x, 7, z + 3, 7, 3.4, 3, c);
                v.elipse(x - 3, 7, z + 6.4, 3.4, 3, 3.6, c);
                caja(x - 7, 4, z, x + 7, 10.4, z + 1.6, 0xffffff);
            }
            for (int i = 0; i < 8; i++) {
                double x = 137 + i % 4 * 13, z = 26 + i / 4 * 27;
                int c = new int[]{0xff4878, 0xffd040, 0x58d890, 0x58a8f0, 0xff8a38, 0xc070f0, 0xffffff, 0xff88b8}[i];
                obj();
                v.cilindro(x, 7, z, z + 12, 5, 5, 0xe8f8ff, c);
                for (int k = 0; k < 4; k++) v.bola(x + k % 2 * 4 - 2, 9 + k / 2 * 2, z + 3 + k * 2.4, 2.7, k % 2 == 0 ? c : claro(c, .35));
                v.cilindro(x, 7, z + 12, z + 15, 3.6, 3, 0xf05c9c, 0xff88bc);
            }
            for (int i = 0; i < 6; i++) {
                double x = 248 + i % 3 * 17, z = 28 + i / 3 * 27;
                final int c = new int[]{0x58a8ff, 0xff70b0, 0x70e0a0, 0xffc050, 0xa880ff, 0xff7060}[i];
                obj();
                caja(x - 4.5, 4, z, x + 4.5, 6, z + 18, 0x14141c);
                v.brilla = true;
                caja(x - 3.6, 6, z + 1.4, x + 3.6, 6.5, z + 16.4, (a, b, h) -> ((int) (a * 3) + (int) (h * 5) & 1) == 0 && h > .2 ? claro(c, .4) : c);
                v.brilla = false;
            }
            obj();           // oso, robot y pelota
            v.elipse(8, 74, 33, 6, 8, 9, 0xb87844);
            v.bola(9, 74, 47, 7, 0xc88854);
            v.bola(9, 69, 53, 2.8, 0xb87844);
            v.bola(9, 79, 53, 2.8, 0xb87844);
            v.elipse(15, 74, 45, 2, 3, 2.4, 0xf0d0a8);
            obj();
            caja(4, 92, 25, 13, 106, 42, 0x58a8d8, 0x80c4e8);
            caja(5, 94, 42, 12, 104, 52, 0xd8dce8, 0xffffff);
            v.brilla = true;
            caja(12, 96, 46, 12.6, 102, 49, 0xff4848);
            v.brilla = false;
            obj();
            v.elipse(9, 62 + 0, 70, 7, 7, 7, 0xffffff, (x, y, z) -> ((int) ((Volumen.angulo(z, y) + PI) * 1.2) & 1) == 0 ? 0xe84848 : 0xffffff);
            for (int i = 0; i < 3; i++) {
                sitioMira(DER, 42 + i * 112);
                sitioMira(DER, 74 + i * 108);
            }
            sitioMira(IZQ, 66);
            sitioMira(IZQ, 98);
            // fuente del ajolote
            obj(196, 190, 0, 0, 1);
            v.cilindro(0, 0, 0, 12, 52, 54, 0xf8e4d4, 0xffffff);
            huella(150, 144, 242, 236, 24);
            obj(196, 190, 0, 0, 1);
            v.cilindro(0, 0, 12, 24, 17, 15, 0xf8e4d4, 0xffffff);
            ajolote(196, 190, 24, .85, 1.75);
            for (int i = 0; i < 4; i++) {
                double a = i * PI / 2 + .6;
                pon(196 + 78 * Math.cos(a), 190 + 78 * Math.sin(a), a + PI, i % 2 == 0 ? ADMIRA : CELULAR).dura(8);
            }
            // bancas
            for (int i = 0; i < 2; i++) {
                double x = i == 0 ? 92 : 296, y = i == 0 ? 250 : 268;
                obj();
                caja(x - 15, y - 34, 11, x + 15, y + 34, 16.5, 0xd8a468, 0xe8bc80);
                caja(x - 12, y - 30, 0, x + 12, y - 24, 11, 0xffffff);
                caja(x - 12, y + 24, 0, x + 12, y + 30, 11, 0xffffff);
                huella(x - 15, y - 34, x + 15, y + 34, 16);
                pon(x + 2, y - 16, 0, i == 0 ? 0 : PI, i == 0 ? REVISTA : SIENTA, x + (i == 0 ? 36 : -36), y - 16).dura(11);
                pon(x + 2, y + 16, 0, i == 0 ? 0 : PI, SIENTA, x + (i == 0 ? 36 : -36), y + 16).dura(11);
            }
            // carrito de helados
            obj();
            caja(168, 296, 6, 222, 318, 38, (x, y, z) -> y > .99 && letra("HELADOS", x * 31 - 2, (1 - z) * 10 - 2) ? CORAL : y > .99 && z < .35 ? CORAL : 0xffffff);
            caja(165, 293, 38, 225, 321, 41, CORAL, 0xffffff);
            for (int i = 0; i < 4; i++) v.elipse(177 + i * 12, 306, 42, 5, 5, 3.6, new int[]{0xff9ab8, 0xfff0c8, 0xa06848, 0x98e0b8}[i]);
            for (int i = 0; i < 2; i++) v.tubo(d(168 + i * 54, 296, 38), d(168 + i * 54, 296, 92), 1.4, 1.4, 0xffffff);
            obj();
            for (int i = 0; i < 4; i++) caja(163, 290 + i * 8, 92 + (i < 2 ? i * 3 : 9 - i * 3), 227, 298 + i * 8, 96 + (i < 2 ? i * 3 : 9 - i * 3), (x, y, z) -> ((int) (x * 8) & 1) == 0 ? CORAL : 0xffffff);
            huella(165, 270, 225, 321, 41);
            pon(196, 276, PI / 2, ATIENDE).personal();
            pon(250, 312, PI, PIDE).dura(5);
            for (int i = 0; i < 4; i++) planta(new int[]{22, 340, 340, 126}[i], new int[]{228, 110, 322, 322}[i], 0, i % 2 == 0 ? PALMA : MONSTERA, 1.5, i % 2 == 0 ? AGUA : CORAL);
            // banderines
            for (int i = 0; i < 13; i++) {
                double u = (i + .5) / 13, h = 166 - 60 * u * (1 - u);
                final int c = new int[]{CORAL, AGUA, 0xffc840, 0xa880f0}[i % 4];
                obj(320 * u, 320 * (1 - u), h, PI / 4, 1);
                caja(-.5, -14, -15, .5, 14, 0, (x, y, z) -> Math.abs(y - .5) * 2 < z ? c : -1);
            }
            for (int i = 0; i < 3; i++) foco(90 + i * 90, 230 - i * 50, 150, 0xffe8d0, 190, .5, DE_NOCHE);
        }

        private void ajolote(double x, double y, double z, double g, double e) {
            int c = 0xffa8c8, b = 0xff6a98;
            obj(x, y, z, g, e);
            v.elipse(-3, 0, 8, 10, 8, 8.4, c);
            v.elipse(1, 0, 7, 8, 6, 6.6, 0xffd4e0);
            for (int l = -1; l <= 1; l += 2) {
                v.elipse(4, l * 6, 2, 4.4, 2.8, 2.4, c);
                v.tubo(d(2, l * 7, 11), d(8, l * 10, 15), 2.2, 1.9, c);
            }
            v.tubo(d(-10, 0, 5), d(-19, 0, 9), 4, 1, b);
            parte();
            v.elipse(2, 0, 23, 11.5, 13.5, 10, c, (u, w, q) -> u > .2 && Math.hypot(Math.abs(w) - .5, q - .05) < .13 ? 0x2a1420 : u > .2 && Math.hypot(Math.abs(w) - .68, q + .24) < .13 ? b : u > .4 && Math.abs(q + .3 - w * w * 1.4) < .05 && Math.abs(w) < .3 ? 0x8c3450 : c);
            parte();
            for (int l = -1; l <= 1; l += 2) for (int i = 0; i < 3; i++) v.tubo(d(-1, l * 11, 23 + i * 3), d(-3, l * (22 - i * 2), 19 + i * 8), 2.3, 1, b);
        }

        void mueve() {
            obj(196, 190, 0, 0, 1);
            v.brilla = noche > .5;
            v.cilindro(0, 0, 10, 12.6, 47, 47, 0x58c4e0, 0x58c4e0, (x, y, z) -> {
                double r = Math.hypot(x, y), a = Math.sin(r * 24 - t * 5) + .5 * Math.sin(Volumen.angulo(y, x) * 5 + t);
                return a > 1.05 ? 0xe0fafc : a > .8 ? 0x98e4f0 : 0x58c4e0;
            });
            for (int i = 0; i < 10; i++) for (int j = 0; j < 3; j++) {
                double a = i * PI / 5, u = (j / 3. + t * .8 + i * .17) % 1, r = 44 - 24 * u;
                v.bola(r * Math.cos(a), r * Math.sin(a), 12 + 70 * u - 72 * u * u, 1.7, 0xd8f6fc);
            }
            v.brilla = false;
        }
    }

    // ================================================================ agencia de autos

    /** TURBO: blanco, rojo y piso espejo; un deportivo que da vueltas, una troca y un cochecito redondo. */
    static final class Agencia extends Interior {
        private static final int ROJO = 0xe83040, NEGRO = 0x24242e, CROMO = 0xc8ccd8;

        Agencia(long s) {
            super(370, 350, 160, s);
            cupo = 6;
            cielo = new int[]{0xb0d4f0, 0xf4f0ec, 0x14182c, 0x4c3044};
            tierra = 0x6c7080;
            deDia = new double[]{1, .99, 1};
            deNoche = new double[]{.58, .56, .64};
            solX = .8;
        }

        void uniforma(Persona p, Puesto u) {
            p.prenda = Persona.SACO;
            p.ropa = NEGRO;
            p.ropa2 = 0xf6f0ee;
            p.pantalon = NEGRO;
            p.sombrero = 0;
        }

        private int pared(double a, double z) {
            if (z < 6) return 0x8a8e9c;
            if (z > 104 && z < 112) return ROJO;
            if (z > 114 && z < 117) return NEGRO;
            return Lugares.ruido(a / 5, z / 5) > 246 ? 0xffffff : 0xf0f0f4;
        }

        void amuebla() {
            cuarto((x, y) -> {
                if (x % 74 < .8 || y % 70 < .8) return 0xb0b4c0;
                double k = ((x - y) % 92 + 92) % 92;
                return k < 9 || k > 15 && k < 18 ? 0xe4e8f0 : 0xd0d4de;
            }, this::pared, this::pared, 0x8a8e9c);
            ventana(IZQ, 22, 16, 210, 82, NEGRO, 5);
            puerta(IZQ, 300, NEGRO, 0x7c8ca0);
            neon(DER, 40, 126, 3.6, "AUTOS TURBO", 0xff4050, SIEMPRE);
            // tarima que gira
            obj(222, 190, 0, 0, 1);
            v.cilindro(0, 0, 0, 7, 84, 84, NEGRO, 0x8a8e9c);
            huella(158, 126, 286, 254, 40);
            for (int i = 0; i < 12; i++) halo(222 + 84 * Math.cos(i * .5236), 190 + 84 * Math.sin(i * .5236), 4, 0xff5060, 12, .5, SIEMPRE);
            foco(222, 190, 130, 0xfff4e8, 170, .8, DE_NOCHE);
            auto(78, 92, 0, PI / 2 - .12, 1, 0x2c6cc8, 1);
            huella(50, 32, 108, 152, 40);
            auto(300, 56, 0, PI + .05, 2, 0xffc830, 1);
            huella(246, 28, 354, 84, 40);
            auto(150, 318, 0, 0, 2, 0x58c0a8, .9);
            huella(100, 292, 200, 344, 40);
            // escritorio
            obj();
            caja(290, 290, 0, 356, 312, 34, 0xffffff, 0xffffff);
            caja(290, 312, 4, 356, 313, 12, ROJO);
            caja(286, 286, 34, 360, 316, 37, ROJO, 0xf05060);
            parte();
            caja(304, 296, 37, 308, 306, 42, CROMO);
            caja(296, 294, 41, 316, 296, 56, NEGRO, NEGRO);
            caja(334, 298, 37, 346, 308, 38.4, 0xffffff);
            huella(286, 262, 360, 316, 37);
            pon(324, 268, PI / 2, ATIENDE).personal();
            pon(324, 336, -PI / 2, PIDE).dura(8);
            pon(128, 150, .3, ENTRENA).personal();
            pon(150, 128, .8, ADMIRA).dura(10);
            pon(126, 200, 0, ADMIRA).dura(10);
            pon(200, 282, -PI / 2, ADMIRA).dura(10);
            pon(246, 282, -PI / 2, PLATICA).dura(10);
            pon(130, 64, PI, MIRA).dura(9);
            pon(132, 108, PI, ADMIRA).dura(9);
            pon(232, 90, -.6, MIRA).dura(9);
            pon(68, 236, .5, CELULAR).dura(7);
            // letrero de oferta, globos y trofeos
            obj();
            caja(30, 176, 0, 33, 216, 62, (x, y, z) -> {
                if (x < .99) return NEGRO;
                double u = (1 - y) * 40, w = (1 - z) * 62;
                return letra("LLEVATE", u / 1.4 - .7, w / 1.4 - 4) ? 0xffffff : letra("UNO", u / 2.4 - 2.8, w / 2.4 - 6) ? 0xffe060 : letra("YA!", u / 2.4 - 2.8, w / 2.4 - 13) ? 0xffe060 : ROJO;
            });
            huella(26, 176, 38, 216, 40);
            for (int i = 0; i < 2; i++) planta(i == 0 ? 352 : 24, i == 0 ? 112 : 252, 0, PALMA, 1.5, i == 0 ? NEGRO : ROJO);
            for (int i = 0; i < 3; i++) foco(90 + i * 110, 90 + (i == 1 ? 180 : 0), 140, 0xfff0e0, 170, .6, DE_NOCHE);
        }

        /** Un coche: 0 deportivo, 1 troca, 2 redondito. */
        private void auto(double x, double y, double z, double g, int cual, final int c, double e) {
            obj(x, y, z, g, e);
            final int vid = 0x304058, vid2 = 0x80b4d0, osc = oscuro(c, .25);
            double l = cual == 2 ? 45 : 57, rw = cual == 1 ? 12 : 10.5, ex = cual == 2 ? 28 : 35;
            for (int i = 0; i < 4; i++) v.elipse(i < 2 ? ex : -ex, i % 2 == 0 ? 23 : -23, rw, rw, 5, rw, 0x24222c, (a, b, h) -> {
                double r = Math.hypot(a, h);
                return r < .6 ? r < .18 || ((int) ((Volumen.angulo(h, a) + PI) * 2.4) & 1) == 0 ? CROMO : 0x6a6e7c : 0x24222c;
            });
            parte();
            if (cual == 2) {
                v.elipse(0, 0, 18, l, 25, 13, c);
                v.elipse(-2, 0, 30, 29, 21, 17, c, (a, b, h) -> h > .1 && h < .78 && (Math.abs(b) > .6 ? Math.abs(a) < .62 && Math.abs(a + .02) > .05 : Math.abs(b) < .58) ? h > .55 ? vid2 : vid : c);
                v.elipse(ex, 24, 15, 13, 4, 11, osc);
                v.elipse(ex, -24, 15, 13, 4, 11, osc);
                v.elipse(-ex, 24, 15, 13, 4, 11, osc);
                v.elipse(-ex, -24, 15, 13, 4, 11, osc);
            } else {
                double alto = cual == 1 ? 28 : 21;
                caja(-l, -25, 8, l, 25, alto, (a, b, h) -> b > .99 || b < .01 ? h < .2 ? 0x24222c : Math.abs(h - .62) < .05 ? claro(c, .35) : c : h > .99 ? claro(c, .12) : a > .99 ? Math.abs(b - .5) < .3 && h > .15 && h < .55 ? 0x24222c : c : c);
                v.elipse(ex, 0, alto - 1, 22, 24, 5, c);
                if (cual == 0) v.elipse(-ex, 0, alto - 1, 22, 24, 6, c);
                parte();
                double x0 = cual == 1 ? -14 : -34, x1 = cual == 1 ? 24 : 20, sube = cual == 1 ? 24 : 16;
                for (int i = 0; i < 6; i++) {
                    final double k = i / 6.;
                    final boolean techo = i == 5;
                    double a0 = x0 + (cual == 1 ? 1 : 14) * k, a1 = x1 - (cual == 1 ? 12 : 22) * k, w = 23 - 3.4 * k;
                    final double medio = (a1 - a0);
                    caja(a0, -w, alto + sube * k, a1, w, alto + sube * (k + .17), (a, b, h) -> h > .99 || techo ? c : b > .99 || b < .01 ? a < .1 || a > .92 || Math.abs(a - .5) < 2 / medio ? c : k > .5 ? vid2 : vid : b < .07 || b > .93 ? c : k > .5 ? vid2 : vid);
                }
                if (cual == 1) {
                    parte();
                    caja(-l + 2, -21, alto - 8, -16, 21, alto + 1, 0x3a3c48, 0x3a3c48);
                    caja(-l, -25, alto, -14, -21, alto + 7, c, claro(c, .15));
                    caja(-l, 21, alto, -14, 25, alto + 7, c, claro(c, .15));
                    caja(-l, -25, alto, -l + 4, 25, alto + 7, c, claro(c, .15));
                } else {
                    parte();
                    for (int k = -1; k <= 1; k += 2) caja(-l + 2, k * 17 - 1, alto, -l + 6, k * 17 + 1, alto + 9, NEGRO);
                    caja(-l - 2, -24, alto + 8, -l + 9, 24, alto + 11, NEGRO, 0x3a3c48);
                    for (int k = -1; k <= 1; k += 2) caja(-l + 1, k * 5 - 2.4, alto + 3, l - 3, k * 5 + 2.4, alto + 4.6, 0xffffff);
                }
            }
            parte();
            v.brilla = true;
            for (int k = -1; k <= 1; k += 2) {
                v.elipse(l - (cual == 2 ? 7 : 1), k * 17, cual == 1 ? 21 : 17, 3, 5, 3.6, 0xfff8d8);
                v.elipse(-l + (cual == 2 ? 6 : 1), k * 18, cual == 1 ? 21 : 17, 2.4, 4, 2.6, 0xff4050);
            }
            v.brilla = false;
            caja(l - 1, -22, 6, l + 3, 22, 11, CROMO, 0xe8ecf4);
            caja(-l - 3, -22, 6, -l + 1, 22, 11, CROMO, 0xe8ecf4);
        }

        void mueve() {
            auto(222, 190, 7, t * .35, 0, ROJO, 1.12);
            sombras.add(new double[]{222, 190, 60, .3});
            for (int i = 0; i < 5; i++) {      // globos
                double x = 344 + i % 2 * 8, y = 148 + i * 9, m = 2 * Math.sin(t * 1.1 + i);
                obj(x, y, 0, 0, 1);
                v.tubo(d(0, 0, 4), d(m, m, 72 + i % 3 * 12), .5, .5, 0xf6f0ee);
                v.elipse(m, m, 84 + i % 3 * 12, 9, 9, 11.5, i % 2 == 0 ? ROJO : i == 1 ? 0xffffff : 0xffc830);
            }
        }

        void encima() {
            double a = t * .35, b = ciclo(3.4, 0);
            if (b < .25) {
                double x = sx(222 + 30 * Math.cos(a), 190 + 30 * Math.sin(a)) + 26 * (b * 8 - 1), y = sy(222, 190, 44) + 12;
                for (int i = -4; i <= 4; i++) {
                    punto(x + i, y, 0xffffff, 1 - Math.abs(i) * .2);
                    punto(x, y + i, 0xffffff, 1 - Math.abs(i) * .2);
                }
            }
        }
    }
}
