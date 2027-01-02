package com.pixelsociety.fondovivo;

/** El centro de la ciudad: banco, cantina, bar, discoteca, plaza comercial y agencia de autos. */
final class Comercios {
    private Comercios() {
    }

    private static double[] d(double x, double y, double z) { return new double[]{x, y, z}; }

    // ================================================================ banco

    /** PIGGY BANK: marmol, azul marino y oro; una boveda redonda y un cochinito gigante al que le caen monedas. */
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
            placa(DER, 78, 124, 3.3, "PIGGY BANK", 0x1c2c5c, ORO, 0xffd878);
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
            planta(324, 24, 0, PALMA, 1.5, ORO);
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

    // ================================================================ billar

    /** BOLA 8: ladrillo negro y neon; billar al centro, banda de rock en vivo, pinball y barra con luz azul. */
    static final class Billar extends Interior {
        private static final int[] BOLAS = {0xfffaf0, 0xffc830, 0x2c5cd8, 0xe83848, 0x7c3cb8, 0xff7c30, 0x2c9c5c, 0x9c2c3c, 0x1c1a24, 0xffc830};
        private static final int AZUL = 0x38b8ff, ROJO = 0xff4050, MADERA = 0x6a4030;

        Billar(long s) {
            super(340, 330, 160, s);
            cupo = 7;
            cielo = new int[]{0x7c8cb4, 0xd8b0a8, 0x0c0e24, 0x2c2048};
            tierra = 0x3a3040;
            deDia = new double[]{.72, .68, .72};
            deNoche = new double[]{.5, .44, .54};
            bebida = comida = Persona.VASO;
            electrica = true;
        }

        void viste(Persona p) {
            alguien(p);
            if (r.nextInt(2) == 0) {
                p.prenda = Persona.SACO;
                p.ropa = uno(0x26262e, 0x4a2c30, 0x2c3550);
                p.ropa2 = uno(0xf6f0ee, 0xc83c44, 0x8a8c98);
            }
        }

        void uniforma(Persona p, Puesto u) {
            if (u.que == COCTEL) {
                p.prenda = Persona.SENCILLA;
                p.ropa = p.playera = 0x26262e;
                p.delantal = 0x8a5a3a;
                p.sombrero = 0;
                return;
            }
            p.mujer = u.que == CANTA;
            p.barba = p.mujer ? 0 : 2;
            p.pelo = p.mujer ? Persona.LARGO : u.que == BATERIA ? Persona.AFRO : Persona.MOHICANO;
            p.tinte = p.mujer ? 0xf06ea8 : 0x2a1e20;
            p.prenda = u.que == BATERIA ? Persona.TIRANTES : Persona.SACO;
            p.ropa = 0x26262e;
            p.ropa2 = p.mujer ? 0xffc840 : 0xf6f0ee;
            p.pantalon = 0x2c3550;
            p.abajo = 0;
            p.negros = u.que == TOCA;
            p.sombrero = 0;
        }

        private int pared(double a, double z) {
            if (z < 6) return 0x1c1a24;
            if (z < 46) return z > 43 ? 0xa8683c : ((a % 16 + 16) % 16) < 1 ? 0x2c1c20 : ((a % 16 + 16) % 16) < 2 ? 0x7c4c38 : MADERA;
            return Lugares.ladrillo(a, z, 0x4c4858, 0x423e4e, 0x2a2834);
        }

        void amuebla() {
            cuarto((x, y) -> Lugares.duela(x, y, 15, 0x6c4838, 0x7c5440, 0x3c2428), this::pared, this::pared, 0x2c2a36);
            puerta(IZQ, 292, 0x2c2a36, 0x5a4a5c);
            neon(DER, 118, 118, 4.2, "BOLA 8", 0xff5060, SIEMPRE);
            // la bola ocho de neon
            obj();
            v.brilla = v.plano = true;
            caja(286, 1, 104, 326, 4, 144, (x, y, z) -> {
                double a = (x - .5) * 2, b = (z - .5) * 2, k = Math.hypot(a, b);
                if (k > 1) return -1;
                if (k > .87) return AZUL;
                if (Math.hypot(a, b) < .46) return Math.abs(Math.hypot(a, b - .17) - .13) < .055 || Math.abs(Math.hypot(a, b + .15) - .16) < .055 ? 0x14121c : 0xffffff;
                return 0x14121c;
            });
            v.brilla = v.plano = false;
            halo(306, 4, 124, AZUL, 46, .35, SIEMPRE);
            // contrabarra con luz
            obj();
            caja(116, 0, 0, 280, 16, 34, 0x2c1c20, 0x4c3038);
            v.brilla = v.plano = true;
            caja(120, 0, 40, 276, 2, 104, (x, y, z) -> Lienzo.mix(0x50c8ff, 0x1c3c8c, Math.floor(z * 8) / 8));
            v.brilla = v.plano = false;
            for (int i = 0; i < 3; i++) {
                obj();
                caja(116, 2, 50 + i * 20, 280, 13, 52 + i * 20, 0x1c1a24, 0x4c4858);
                botes(124, 8, 52 + i * 20, 274, 8.6, 2.7, 12, 0xe8b040, 0xe8f4f8, 0x2c8c5c, 0xc8442c, 0xf0e0b0, 0x6c3c9c);
            }
            foco(198, 40, 80, 0x50b0ff, 130, .7, SIEMPRE);
            obj();
            caja(120, 58, 0, 284, 80, 38, (x, y, z) -> {
                double a = y > .99 ? x * 164 : y * 22, k = a % 27.3;
                return z < .1 ? 0x1c1a24 : k > 3 && k < 24 && z > .2 && z < .86 ? k > 5 && k < 22 && z > .25 && z < .81 ? 0x7c4c38 : 0x4c2c2c : MADERA;
            });
            parte();
            v.lustre = .3;
            caja(116, 54, 38, 288, 85, 42, 0x3a2428, 0xa8683c);
            v.lustre = 0;
            huella(116, 20, 288, 85, 42);
            obj();
            v.tubo(d(122, 86, 9), d(282, 86, 9), 1.6, 1.6, 0xe8b860);
            for (int i = 0; i < 3; i++) {
                v.cilindro(136 + i * 8, 68, 42, 58, 1.8, 1.8, 0xc8ccd8, 0xc8ccd8);
                v.tubo(d(136 + i * 8, 69, 57), d(136 + i * 8, 75, 55), 1.2, 1, 0xc8ccd8);
                v.elipse(136 + i * 8, 69, 63, 1.8, 1.8, 4, new int[]{ROJO, 0xffc840, AZUL}[i]);
            }
            for (int i = 0; i < 2; i++) v.cilindro(190 + i * 52, 70, 42, 50, 3, 3.6, 0xf0b840, 0xfff8e8);
            pon(180, 36, PI / 2, COCTEL).personal();
            for (int i = 0; i < 4; i++) {
                double x = 142 + i * 42;
                banquito(x, 106, 26, 0xc83444);
                pon(x, 106, 10, -PI / 2, COME, x, 132).dura(16);
            }
            // mesa de billar
            obj();
            for (int i = 0; i < 4; i++) {
                double x = i < 2 ? 152 : 268, y = i % 2 == 0 ? 190 : 246;
                v.cilindro(x, y, 0, 18, 4, 7, 0x4a2a24, 0x4a2a24);
                v.bola(x, y, 4, 4.6, 0xe8b860);
            }
            caja(140, 180, 16, 280, 256, 30, (x, y, z) -> {
                double a = (x > .99 ? y * 76 : x * 140), h = z * 14;
                return z > .99 ? 0x5c3428 : h < 2 || h > 12 ? 0xe8b860 : a % 20 < 1 ? 0x4a2a24 : 0x6c3c2c;
            });
            parte();
            caja(147, 187, 30, 273, 249, 31, 0x1c7c58, 0x1f9468);
            parte();
            v.lustre = .3;
            caja(140, 180, 30, 280, 187, 34, 0x5c3428, 0x8c5038);
            caja(140, 249, 30, 280, 256, 34, 0x5c3428, 0x8c5038);
            caja(140, 187, 30, 147, 249, 34, 0x5c3428, 0x8c5038);
            caja(273, 187, 30, 280, 249, 34, 0x5c3428, 0x8c5038);
            v.lustre = 0;
            parte();
            for (int i = 0; i < 6; i++) v.cilindro(148 + i % 3 * 62, i < 3 ? 188 : 248, 31, 34.4, 4.4, 4.4, 0xe8b860, 0x14121a);
            for (int i = 0; i < 6; i++) v.bola(163 + i % 3 * 47, i < 3 ? 183.5 : 252.5, 34.2, .9, 0xfff0c8);
            huella(140, 180, 280, 256, 34);
            pon(118, 218, 0, BILLAR).dura(30);
            pon(304, 218, PI, BILLAR).dura(30);
            pon(184, 160, PI / 2, BILLAR).dura(30);
            pon(236, 280, -PI / 2, BILLAR).dura(30);
            // lampara de la mesa
            obj();
            for (int i = 0; i < 2; i++) v.tubo(d(176 + i * 68, 218, 106), d(176 + i * 68, 218, 150), .6, .6, 0xe8b860);
            v.tubo(d(168, 218, 106), d(252, 218, 106), 1.2, 1.2, 0xe8b860);
            for (int i = 0; i < 3; i++) {
                double x = 176 + i * 34;
                v.cilindro(x, 218, 94, 105, 11, 4, 0x1c7c58, 0x2c9c70);
                v.brilla = true;
                v.cilindro(x, 218, 92, 94, 9, 10.6, 0xffe8b0, 0xffe8b0);
                v.brilla = false;
                halo(x, 218, 92, 0xffd890, 26, .3, SIEMPRE);
            }
            foco(210, 218, 86, 0xffe0a0, 120, 1, SIEMPRE);
            // escenario
            obj();
            caja(4, 14, 0, 86, 176, 12, (x, y, z) -> x > .99 ? y * 20 % 1 < .5 && z > .4 && z < .7 ? 0xffe8a0 : 0x1c1a24 : 0x2c2a36);
            huella(4, 14, 86, 176, 12);
            tapete2(14, 54, 76, 142);
            bateria(30, 98);
            pon(20, 98, 12, 0, BATERIA, 110, 98).personal();
            pon(62, 50, 12, .35, TOCA, 110, 50).personal();
            pon(66, 98, 12, .1, CANTA, 110, 98).personal();
            pon(58, 148, 12, -.1, TOCA, 110, 148).personal();
            for (int i = 0; i < 2; i++) {
                double y = i == 0 ? 20 : 158;
                obj();
                caja(6, y, 12, 30, y + 14, 48, 0x1c1a24, 0x3c3a48);
                parte();
                v.elipse(30, y + 7, 26, 1.6, 6, 8, 0x5c5a68);
                v.elipse(30, y + 7, 41, 1.6, 4, 4, 0x5c5a68);
            }
            foco(50, 98, 120, 0xff5070, 130, .8, PULSO);
            foco(50, 40, 110, 0x6c60ff, 110, .6, SIEMPRE);
            cuadro(IZQ, 30, 78, 46, 56, 0x1c1a24, (u, w) -> {
                double a = u - .5, b = w - .42, k = Math.hypot(a * 1.1, b);
                if (w > .8) return letra("LIVE", u * 21 - 2.6, (w - .83) * 34) ? 0xffffff : ROJO;
                return Math.abs(a + b * .4) < .05 && b < .3 || k < .17 && b > -.1 ? 0x1c1a24 : ((int) ((Math.atan2(b, a) + 4) * 3.2) & 1) == 0 ? 0xffb830 : 0xff7c30;
            });
            cuadro(IZQ, 92, 84, 62, 46, 0xe8b860, (u, w) -> {
                double k = Math.hypot((u - .5) * 1.35, w - .5);
                return k < .05 ? 0x1c1a24 : k < .15 ? ROJO : k < .44 ? (int) (k * 44) % 3 == 0 ? 0x3c3a48 : 0x1c1a24 : 0xd8dce8;
            });
            // diana y pinball
            obj();
            v.elipse(2, 226, 92, 2.4, 17, 17, 0x1c1a24, (x, y, z) -> {
                double k = Math.hypot(y, z);
                int s2 = (int) ((Volumen.angulo(z, y) + 3.3) / .31416) & 1;
                return k > .84 ? 0x1c1a24 : k > .74 || k > .42 && k < .5 ? s2 == 0 ? ROJO : 0x2c9c5c : k < .07 ? ROJO : k < .14 ? 0x2c9c5c : s2 == 0 ? 0x26242e : 0xf4e4c0;
            });
            foco(40, 226, 110, 0xffe0b0, 70, .5, SIEMPRE);
            pon(96, 232, PI, ADMIRA).dura(9);
            pinball(306, 300);
            pon(262, 306, 0, JUEGA).dura(14);
            // mesas altas
            for (int i = 0; i < 2; i++) {
                double x = 80 + i * 74, y = 292;
                mesa(x, y, 15, 36, 0x8c5038, 0x2c2a36);
                obj(x, y, 36, 0, 1);
                for (int k = 0; k < 2; k++) v.cilindro(-5 + k * 9, 3 - k * 7, 0, 8, 2.8, 3.2, 0xf0b840, 0xfff8e8);
                pon(x - 32, y, 0, BRINDA).dura(12);
                pon(x + 30, y + 4, PI, BRINDA).dura(12);
            }
            encendido = .6;
        }

        private void tapete2(double x0, double y0, double x1, double y1) {
            obj();
            caja(x0, y0, 12, x1, y1, 12.8, (x, y, z) -> {
                double a = Math.abs(x - .5) * 2, b = Math.abs(y - .5) * 2;
                return a > .93 || b > .95 ? 0xe8b860 : a > .8 || b > .86 ? 0x2c3c6c : (a + b * 1.4) % .5 < .12 ? 0xe8b860 : (a + b * 1.4) % .5 < .3 ? 0x8c2c3c : 0x6c2030;
            });
        }

        private void bateria(double x, double y) {
            obj(x + 12, y, 12, 0, 1);
            v.lustre = .4;
            v.elipse(8, 0, 12, 9, 12, 12, 0xd82c44, (a, b, c) -> a > .55 ? Math.hypot(b, c) < .5 ? 0xffc840 : 0xfff6e8 : a > .42 ? 0xc8ccd8 : 0xd82c44);
            for (int l = -1; l <= 1; l += 2) v.cilindro(4, l * 7, 24, 31, 6, 6, 0xd82c44, 0xfff6e8);
            v.cilindro(-6, 15, 14, 20, 7, 7, 0xc8ccd8, 0xfff6e8);
            v.cilindro(-4, -17, 6, 19, 8, 8, 0xd82c44, 0xfff6e8);
            parte();
            for (int l = -1; l <= 1; l += 2) {
                v.tubo(d(2, l * 21, 0), d(2, l * 21, 36), .8, .8, 0xc8ccd8);
                v.elipse(2, l * 21, 37 + l * 3, 9, 9, 1.4, 0xf0c050);
            }
            v.lustre = 0;
        }

        private void pinball(double x, double y) {
            obj(x, y, 0, PI, 1);
            for (int i = 0; i < 4; i++) v.tubo(d(i < 2 ? -24 : 20, i % 2 == 0 ? -12 : 12, 0), d(i < 2 ? -24 : 20, i % 2 == 0 ? -12 : 12, 26), 1.6, 1.6, 0xc8ccd8);
            parte();
            final double[][] k = {{1, 0, 0, 26}, {-1, 0, 0, 27}, {0, 1, 0, 15}, {0, -1, 0, 15}, {0, 0, -1, -24}, {.147, 0, .989, 37.5}};
            v.solido(-27, 26, -15, 15, 24, 42, k, (a, b, c, f) -> {
                if (f == 5) {
                    double u = a / 26, w = b / 15;
                    if (Math.abs(w) > .86 || Math.abs(u) > .93) return 0xc8ccd8;
                    for (int i = 0; i < 4; i++) if (Math.hypot(a + 10 - i % 2 * 8, b - (i / 2 * 12 - 6)) < 3.4) return Math.hypot(a + 10 - i % 2 * 8, b - (i / 2 * 12 - 6)) < 2 ? 0xffffff : new int[]{0xff4f9c, 0x38e0ff, 0xffd040, 0x58ff90}[i];
                    return a > 12 && Math.abs(Math.abs(b) - (20 - a) * .7) < 1.2 ? 0xffffff : ((int) (a * .5 + b * .3 + 40) & 3) == 0 ? 0x4c2c9c : 0x2c1c6c;
                }
                double q = (a + c * .8 + 60) % 14;
                return q < 4 ? 0xffc830 : q < 7 ? 0xff5060 : 0x3c2c9c;
            });
            parte();
            caja(-32, -15, 24, -24, 15, 70, 0x3c2c9c, 0x5c4cc0);
            v.brilla = true;
            caja(-24, -13, 46, -23.4, 13, 68, (a, b, c) -> letra("WOW", b * 15 - 2, (1 - c) * 11 - 3) ? 0xffffff : Math.abs(b - .5) + Math.abs(c - .5) < .5 ? 0xff4f9c : 0xffd040);
            v.brilla = false;
            huella(x - 26, y - 15, x + 32, y + 15, 60);
            halo(x + 20, y, 58, 0xff70b0, 26, .4, SIEMPRE);
        }

        private double[] bola(int i, int ronda) {
            return new double[]{154 + Lugares.ruido(i * 3 + ronda * 7, 5 + ronda) / 255. * 112, 194 + Lugares.ruido(i * 5 + 2, ronda * 11 + 3) / 255. * 48};
        }

        void mueve() {
            pulso = .35 + .65 * Math.pow(Math.abs(Math.cos(t * 4.5)), 2);
            obj();
            v.lustre = .8;
            int ronda = (int) (t / 6);
            double u = t % 6, f = u < 3.75 ? 0 : 1 - Math.pow(1 - Math.min(1, (u - 3.75) / 1.5), 3);
            for (int i = 0; i < BOLAS.length; i++) {
                double[] a = bola(i, ronda), b = bola(i, ronda + 1);
                double k = i == 0 ? f : Math.max(0, f - .12 - i % 3 * .05) / (.88 - i % 3 * .05);
                v.bola(a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, 33.4, 2.5, BOLAS[i]);
            }
            v.lustre = 0;
        }

        void encima() {
            notas(66, 60, 100, 0xff80b0);
            notas(66, 140, 100, 0x80d8ff);
            for (int i = 0; i < 3; i++) haz(sx(20 + i * 30, 6), sy(20 + i * 30, 6, 158), sx(50, 50 + i * 48), sy(50, 50 + i * 48, 12), 2, 16, new int[]{0xff5070, 0xffc040, 0x6c80ff}[i], .28 + .12 * pulso);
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
            deNoche = new double[]{.58, .5, .58};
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
                double a = 190 + 76 * Math.sin(t * (.6 + i * .11) + i * 1.9), b = 205 + 70 * Math.cos(t * (.5 + i * .13) + i * 2.3);
                haz(sx(64 + i * 46, 4), sy(64 + i * 46, 4, 158), sx(a, b), sy(a, b, 0), 2, 20, C[i], .3 + .22 * golpe);
                resplandor(px, sx(a, b), sy(a, b, 0), 24, C[i], .35);
            }
            for (int i = 0; i < 12; i++) {
                double a = i * 2.4 + t * .5, r = 70 + 40 * Math.sin(i * 1.7), x = 190 + r * Math.cos(a), y = 205 + r * Math.sin(a);
                resplandor(px, sx(x, y), sy(x, y, 0), 9, 0xffffff, .5);
            }
        }
    }

    // ================================================================ plaza comercial

    /** PLAZA ORBITA: terrazo claro, locales con toldo y una fuente con un planeta que flota. */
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
            final double w = 96, tam = Math.min(2.1, 84. / (nombre.length() * 6 - 1));
            cuelga(pared, a, 0, w, 106, 1, c, (u, h) -> {
                double x = u * w, z = (1 - h) * 106;
                if (x < 4 || x > w - 4 || z > 102 || z < 5) return c;
                if (x > 62) return x > 65 && x < 91 && z < 84 ? z > 40 && z < 46 && x < 69 ? 0xffffff : Lienzo.mix(0xe0f4f8, 0xb8dce8, z / 84) : c2;
                return z < 22 ? c2 : x < 7 || x > 59 || z < 25 ? claro(c, .3) : fondo;
            });
            obj();
            v.brilla = true;
            if (pared == IZQ) caja(1, a + 3, 124, 5, a + w - 3, 148, (x, y, z) -> x > .99 && rotulo(nombre, ((1 - y) * 90 - 45) / tam + nombre.length() * 3 - .5, ((1 - z) * 24 - 12) / tam + 3.5) ? 0xffffff : c);
            else caja(a + 3, 1, 124, a + w - 3, 5, 148, (x, y, z) -> y > .99 && rotulo(nombre, (x * 90 - 45) / tam + nombre.length() * 3 - .5, ((1 - z) * 24 - 12) / tam + 3.5) ? 0xffffff : c);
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
            local(DER, 14, "SPORT", 0x3c6ce0, 0x2c4ca8, 0xd8e8ff);
            local(DER, 126, "DULCES", 0xf05c9c, 0xb83878, 0xffe0ec);
            local(DER, 238, "TECH", 0x3a3c50, 0x58e0c0, 0x242638);
            local(IZQ, 24, "JUGUETES", 0xd8701c, 0xb83c34, 0xfff0c0);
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
            // fuente del planeta
            obj(196, 190, 0, 0, 1);
            v.cilindro(0, 0, 0, 12, 52, 54, 0xf8e4d4, 0xffffff);
            huella(150, 144, 242, 236, 24);
            obj(196, 190, 0, 0, 1);
            v.lustre = .5;
            v.cilindro(0, 0, 10, 16, 18, 13, 0xc8ccdc, 0xe8ecf8);
            v.cilindro(0, 0, 16, 34, 9, 3, 0xc8ccdc, 0xe8ecf8);
            v.lustre = 0;
            foco(196, 190, 70, 0xffb0a0, 120, .6, DE_NOCHE);
            halo(196, 190, 74, 0xff9c90, 50, .3, DE_NOCHE);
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
            caja(168, 296, 6, 222, 318, 38, (x, y, z) -> y > .99 && letra("HELADOS", x * 31 - 2, (1 - z) * 10 - 1) ? CORAL : y > .99 && z < .35 ? CORAL : 0xffffff);
            caja(165, 293, 38, 225, 321, 41, CORAL, 0xffffff);
            for (int i = 0; i < 4; i++) v.elipse(177 + i * 12, 306, 42, 5, 5, 3.6, new int[]{0xff9ab8, 0xfff0c8, 0xa06848, 0x98e0b8}[i]);
            for (int i = 0; i < 2; i++) v.tubo(d(168 + i * 54, 296, 38), d(168 + i * 54, 296, 92), 1.4, 1.4, 0xffffff);
            obj();
            for (int i = 0; i < 4; i++) caja(163, 290 + i * 8, 92 + (i < 2 ? i * 3 : 9 - i * 3), 227, 298 + i * 8, 96 + (i < 2 ? i * 3 : 9 - i * 3), (x, y, z) -> ((int) (x * 8) & 1) == 0 ? CORAL : 0xffffff);
            huella(165, 270, 225, 321, 41);
            pon(196, 276, PI / 2, ATIENDE).personal();
            pon(250, 312, PI, PIDE).dura(5);
            for (int i = 0; i < 4; i++) planta(new int[]{22, 340, 340, 126}[i], new int[]{228, 110, 322, 322}[i], 0, i % 2 == 0 ? PALMA : MONSTERA, 1.5, i % 2 == 0 ? AGUA : CORAL);
            for (int i = 0; i < 3; i++) foco(90 + i * 90, 230 - i * 50, 150, 0xffe8d0, 190, .5, DE_NOCHE);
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
            // el planeta y su anillo
            double z = 76 + 3 * Math.sin(t * 1.1);
            obj(196, 190, z, 0, 1);
            v.lustre = .7;
            v.bola(0, 0, 0, 1, 0xff9c88);
            v.elipse(0, 0, 0, 25, 25, 25, 0xff9c88, (x, y, h) -> {
                double a = Volumen.angulo(y, x) + t * .5, q = h * 5 + .5 * Math.sin(a * 2);
                if (Math.hypot(Math.sin(a * .5) * .8, h + .25) < .2) return 0xfff0d8;
                int k = (int) Math.floor(q + 20) % 4;
                return k == 0 ? 0xffc8a8 : k == 1 ? 0xff9c88 : k == 2 ? 0xf47c84 : 0xffb098;
            });
            obj(196, 190, z, t * .25, 1);
            v.acuesta(.36);
            v.elipse(0, 0, 0, 46, 46, 1.3, 0x7ce0dc, (x, y, h) -> {
                double r = Math.hypot(x, y);
                return r < .7 ? -1 : r < .76 ? 0xffe0a0 : r < .88 ? 0x7ce0dc : r < .91 ? 0x48b4b8 : 0xd8fbf6;
            });
            for (int i = 0; i < 2; i++) v.bola((i == 0 ? 56 : 62) * Math.cos(t * .8 + i * 2.6), (i == 0 ? 56 : 62) * Math.sin(t * .8 + i * 2.6), 0, i == 0 ? 5 : 3.6, i == 0 ? 0xffd060 : 0xc0a8ff);
            v.lustre = 0;
        }
    }

    // ================================================================ agencia de autos

    /** TURBO: blanco, rojo y piso espejo; un deportivo que da vueltas, un todoterreno, un electrico, un compacto y una moto. */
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
            placa(DER, 54, 118, 3.4, "AUTOS TURBO", NEGRO, ROJO, 0xff5060);
            // tarima que gira
            obj(214, 190, 0, 0, 1);
            v.cilindro(0, 0, 0, 7, 84, 84, NEGRO, 0x8a8e9c);
            huella(150, 126, 278, 254, 40);
            for (int i = 0; i < 12; i++) halo(214 + 84 * Math.cos(i * .5236), 190 + 84 * Math.sin(i * .5236), 4, 0xff5060, 12, .5, SIEMPRE);
            foco(214, 190, 130, 0xfff4e8, 170, .8, DE_NOCHE);
            exhibe(66, 84, PI / 2 - .1, Autos.TERRENO, 0x3c78c0, 1.1);
            huella(36, 20, 96, 150, 60);
            exhibe(286, 50, PI + .06, Autos.SEDAN, 0xf4f6fc, 1.08);
            huella(222, 20, 352, 82, 44);
            exhibe(120, 312, .05, Autos.MINI, 0x6cc8b4, 1.1);
            huella(70, 286, 172, 340, 46);
            exhibe(342, 190, PI * .55, Autos.SCOOTER, 0xf09a50, 1.15);
            huella(324, 158, 362, 222, 40);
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
            pon(112, 168, .1, ENTRENA).personal();
            pon(146, 108, 1, ADMIRA).dura(10);
            pon(110, 212, 0, ADMIRA).dura(10);
            pon(200, 282, -PI / 2, ADMIRA).dura(10);
            pon(246, 282, -PI / 2, PLATICA).dura(10);
            pon(122, 56, PI, MIRA).dura(9);
            pon(206, 284, PI * .8, ADMIRA).dura(9);
            pon(200, 72, .2, ADMIRA).dura(9);
            pon(68, 236, .5, CELULAR).dura(7);
            // letrero de oferta, globos y trofeos
            obj();
            caja(30, 176, 0, 33, 216, 62, (x, y, z) -> {
                if (x < .99) return NEGRO;
                double u = (1 - y) * 40, w = (1 - z) * 62;
                return letra("LLEVATE", u / 1.4 - .7, w / 1.4 - 4) ? 0xffffff : letra("UNO", u / 2.4 - 2.8, w / 2.4 - 6) ? 0xffe060 : letra("YA!", u / 2.4 - 2.8, w / 2.4 - 13) ? 0xffe060 : ROJO;
            });
            huella(26, 176, 38, 216, 40);
            for (int i = 0; i < 2; i++) planta(i == 0 ? 20 : 352, i == 0 ? 160 : 116, 0, PALMA, 1.5, i == 0 ? NEGRO : ROJO);
            for (int i = 0; i < 3; i++) foco(90 + i * 110, 90 + (i == 1 ? 180 : 0), 140, 0xfff0e0, 170, .6, DE_NOCHE);
        }

        private void exhibe(double x, double y, double g, int cual, int c, double e) {
            obj(x, y, 0, g, e);
            Autos.dibuja(this, cual, c, 0);
        }

        void mueve() {
            obj(214, 190, 7, t * .35, 1.16);
            Autos.dibuja(this, Autos.GT, 0xe02c40, 0);
            sombras.add(new double[]{214, 190, 62, .3});
            for (int i = 0; i < 5; i++) {      // globos
                double x = 24 + i % 2 * 8, y = 222 + i * 8, m = 2 * Math.sin(t * 1.1 + i);
                obj(x, y, 0, 0, 1);
                v.tubo(d(0, 0, 4), d(m, m, 72 + i % 3 * 12), .8, .8, 0xf6f0ee);
                v.elipse(m, m, 84 + i % 3 * 12, 9, 9, 11.5, i % 2 == 0 ? ROJO : i == 1 ? 0xffffff : 0xffc830);
            }
        }

        void encima() {
            double a = t * .35, b = ciclo(3.4, 0);
            if (b < .25) {
                double x = sx(214 + 30 * Math.cos(a), 190 + 30 * Math.sin(a)) + 26 * (b * 8 - 1), y = sy(214, 190, 44) + 12;
                for (int i = -4; i <= 4; i++) {
                    punto(x + i, y, 0xffffff, 1 - Math.abs(i) * .2);
                    punto(x, y + i, 0xffffff, 1 - Math.abs(i) * .2);
                }
            }
        }
    }
}
