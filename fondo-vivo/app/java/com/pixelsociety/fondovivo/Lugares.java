package com.pixelsociety.fondovivo;

/** Los interiores de la ciudad. Cada uno con su nombre, sus colores, su luz, sus muebles y lo que se hace ahi. */
final class Lugares {
    static final int CASA = 0, DEPA = 1, CAFE = 2, TACOS = 3, GYM = 4, CINE = 5, BOUTIQUE = 6, BARBERIA = 7, PARQUE = 8, TRANVIA = 9, BANCO = 10, BILLAR = 11, BAR = 12, DISCO = 13, PLAZA = 14, AGENCIA = 15, PIZZA = 16;

    private Lugares() {
    }

    static Interior abre(int cual, long semilla) {
        switch (cual) {
            case CASA: return new Casa(semilla);
            case GYM: return new Gym(semilla);
            case DEPA: return new Azoteita(semilla);
            case TACOS: return new Taqueria(semilla);
            case PIZZA: return new Pizzeria(semilla);
            case CINE: return new Cine(semilla);
            case BOUTIQUE: return new Boutique(semilla);
            case BARBERIA: return new Barberia(semilla);
            case PARQUE: return new Parque(semilla);
            case TRANVIA: return new Tranvia(semilla);
            case BANCO: return new Comercios.Banco(semilla);
            case BILLAR: return new Comercios.Billar(semilla);
            case BAR: return new Comercios.Bar(semilla);
            case DISCO: return new Comercios.Disco(semilla);
            case PLAZA: return new Comercios.Plaza(semilla);
            case AGENCIA: return new Comercios.Agencia(semilla);
            default: return null;
        }
    }

    static int ruido(double x, double y) {
        int n = (int) Math.floor(x) * 374761393 + (int) Math.floor(y) * 668265263;
        n = (n ^ n >>> 13) * 1274126177;
        return (n ^ n >>> 16) & 255;
    }

    /** Duela: tablas a lo largo de X, de ancho w. */
    static int duela(double x, double y, double w, int a, int b, int raya) {
        double f = Math.floor(y / w), l = x + ruido(f, 3) * .9;
        if (y - f * w < 1 || (l % 92 + 92) % 92 < 1) return raya;
        int k = ruido(f, Math.floor(l / 92));
        int c = Lienzo.mix(a, b, k / 255.);
        return ruido(x / 9 + k, y / 1.2) > 236 ? Interior.oscuro(c, .1) : c;
    }

    static int ladrillo(double a, double z, int c1, int c2, int junta) {
        double f = Math.floor(z / 7), l = a + (((int) f & 1) == 0 ? 0 : 8);
        if (z - f * 7 < 1 || (l % 16 + 16) % 16 < 1) return junta;
        return Lienzo.mix(c1, c2, ruido(Math.floor(l / 16), f) / 255.);
    }

    // ================================================================ gimnasio

    /** TITAN: concreto, hule negro y luz verde limon. */
    private static final class Gym extends Interior {
        private static final int LIMA = 0xb8f03c, NEGRO = 0x2a2c36, METAL = 0xb4bac8;

        Gym(long s) {
            super(330, 330, 160, s);
            cupo = 5;
            cielo = new int[]{0xa8d4a0, 0xe4f0c8, 0x14203a, 0x2c4a50};
            tierra = 0x5c5f6a;
            deNoche = new double[]{.56, .6, .68};
            bebida = Persona.REFRESCO;
        }

        void viste(Persona p) {
            alguien(p);
            p.prenda = uno(Persona.TIRANTES, Persona.TIRANTES, Persona.PLAYERA, Persona.JERSEY);
            p.abajo = uno(Persona.SHORT, Persona.SHORT, Persona.DEPORTIVO);
            p.ropa2 = 0xf6f0ee;
            p.pantalon = uno(0x26262e, 0x3c4150, 0xc83c44, 0x2f78c8, 0x6a62c0);
            p.calzado = 0;
            p.zapato = uno(0xf6f0ee, LIMA, 0xff6a5a, 0x3cb4c8);
            p.sombrero = 0;
            p.playera = p.cadena = -1;
            p.lentes = false;
            p.audifonos = r.nextInt(3) == 0;
            p.colorAudifonos = uno(TELA);
            if (r.nextInt(3) == 0) p.cuerpo = Persona.FUERTE;
        }

        void uniforma(Persona p, Puesto u) {
            p.prenda = Persona.PLAYERA;
            p.ropa = NEGRO;
            p.ropa2 = LIMA;
            p.abajo = Persona.DEPORTIVO;
            p.pantalon = NEGRO;
            p.cuerpo = Persona.FUERTE;
            p.audifonos = false;
            p.sombrero = Persona.CACHUCHA;
            p.tocado = LIMA;
        }

        private int suelo(double x, double y) {
            if (x > 128 && x < 300 && y > 34 && y < 100) return (x - 128) % 28.7 < 1 || (y - 34) % 33 < 1 ? 0xa06c40 : duela(x, y, 9, 0xc89058, 0xd49c62, 0xa06c40);
            if (Math.abs(x - 126) < 2.5 && y > 26 || Math.abs(y - 104) < 2.5 && x > 126) return LIMA;
            if (x % 41 < 1 || y % 41 < 1) return 0x353844;
            int k = ruido(x / 1.5, y / 1.5);
            return k > 250 ? 0x8fb83c : k > 236 ? 0x6a6e7c : k < 30 ? 0x3e414e : 0x444856;
        }

        void amuebla() {
            espejo(150, 262, 12, 112);
            cuarto(this::suelo, (a, z) -> {
                if (z > 128 && z < 132) return LIMA;
                if (z < 10) return NEGRO;
                int k = ruido(a / 3, z / 3);
                int c = z > 132 ? 0x4a4e5c : 0xb2b4bc;
                if (z < 128 && (Math.abs(a % 66) < 1 || Math.abs(z - 68) < .7)) return 0x989aa4;
                if (z < 128 && Math.hypot(a % 66 - 6, z % 58 - 18) < 1.6) return 0x80828e;
                return k > 244 ? Interior.oscuro(c, .08) : k < 10 ? Interior.claro(c, .1) : c;
            }, (a, z) -> {
                if (z > 128 && z < 132) return LIMA;
                if (z < 10) return NEGRO;
                return z > 132 ? 0x4a4e5c : ladrillo(a, z, 0x50545f, 0x5b5f6c, 0x454853);
            }, 0x3a3d48);
            marcos(METAL, this::suelo, 0x5b5f6c);
            ventana(IZQ, 52, 48, 84, 68, NEGRO, 3);
            ventana(IZQ, 160, 48, 84, 68, NEGRO, 3);
            neon(DER, 178, 120, 4.3, "TITAN", LIMA, SIEMPRE);
            cuadro(IZQ, 262, 52, 48, 62, NEGRO, (u, w) -> {
                if (w > .7) return letra("NO PARES", u * 35 - 2, (w - .74) * 24) ? LIMA : 0x1c1e28;
                double x = u - .5, y = w - .4;
                boolean pesa = Math.abs(y) < .035 && Math.abs(x) < .36 || Math.abs(Math.abs(x) - .26) < .05 && Math.abs(y) < .2 || Math.abs(Math.abs(x) - .36) < .035 && Math.abs(y) < .13;
                return pesa ? 0xf4f4f8 : x + y * .5 > .05 ? 0xff5a48 : 0xe84838;
            });
            puerta(DER, 298, NEGRO, 0x6a7080);
            // mancuernas frente al espejo
            obj();
            caja(160, 4, 0, 252, 22, 4, NEGRO);
            for (int i = 0; i < 2; i++) caja(160, 6 - i * 2, 15 + i * 15, 252, 20 - i * 6, 18 + i * 15, 0x4a4e5c, 0x6a6e7c);
            caja(160, 4, 0, 163, 20, 34, NEGRO);
            caja(249, 4, 0, 252, 20, 34, NEGRO);
            for (int i = 0; i < 14; i++) {
                if (i % 7 == 0) obj();
                double x = 169 + i % 7 * 12.4, z = i < 7 ? 21.5 : 36.5, y = i < 7 ? 12 : 9, e = 2.6 + i % 7 * .25;
                int c = new int[]{0xff6a5a, 0xffc840, LIMA, 0x3cb4c8, 0x6a62c0, 0xd0508c, 0x8a8c98}[i % 7];
                v.tubo(new double[]{x, y - 5, z}, new double[]{x, y + 5, z}, 1, 1, METAL);
                v.elipse(x, y + 6, z, e, 2.4, e, c);
                v.elipse(x, y - 6, z, e, 2.4, e, c);
            }
            huella(160, 4, 252, 22, 34);
            pon(182, 62, PI / 2, PESAS).dura(13);
            pon(232, 62, PI / 2 - .25, PESAS).dura(12);
            // caminadoras
            for (int i = 0; i < 3; i++) {
                double y = 48 + i * 62;
                obj();
                caja(14, y - 17, 0, 92, y + 17, 6, NEGRO, 0x4a4e5c);
                parte();
                for (int l = -1; l <= 1; l += 2) {
                    v.tubo(new double[]{86, y + l * 15, 5}, new double[]{92, y + l * 15, 44}, 1.8, 1.8, METAL);
                    v.tubo(new double[]{90, y + l * 15, 40}, new double[]{62, y + l * 15, 36}, 1.7, 1.7, NEGRO);
                }
                parte();
                caja(89, y - 15, 42, 94, y + 15, 54, NEGRO, 0x4a4e5c);
                huella(14, y - 17, 94, y + 17, 20);
                pon(52, y, 6, 0, CORRE, 112, y).dura(16);
            }
            // banca para el pecho
            obj();
            caja(150, 168, 0, 156, 192, 3, NEGRO);
            caja(206, 168, 0, 212, 192, 3, NEGRO);
            caja(151, 177, 0, 155, 183, 18, METAL);
            caja(207, 177, 0, 211, 183, 18, METAL);
            parte();
            caja(146, 170, 17, 214, 190, 23, 0xd03c44, 0xe85a58);
            parte();
            for (int l = -1; l <= 1; l += 2) {
                caja(148, 180 + l * 20 - 2, 0, 152, 180 + l * 20 + 2, 52, METAL);
                caja(152, 180 + l * 20 - 2, 48, 156, 180 + l * 20 + 2, 50, METAL);
            }
            huella(144, 158, 214, 202, 24);
            pon(218, 180, 24, 0, PRESS, 232, 180).dura(16);
            // costal
            obj();
            caja(276, 150, 0, 326, 192, 3, NEGRO, 0x4a4e5c);
            caja(318, 168, 0, 324, 174, 112, NEGRO, 0x4a4e5c);
            caja(288, 169, 108, 324, 173, 112, NEGRO, 0x4a4e5c);
            huella(278, 150, 326, 192, 60);
            pon(262, 171, 0, BOXEA).dura(13);
            // tapetes de yoga
            tapete(28, 226, 62, 304, (x, y) -> Math.abs(x - .5) > .44 || Math.abs(y - .5) > .47 ? 0xf0a0c8 : 0xe078b0);
            tapete(78, 238, 112, 316, (x, y) -> Math.abs(x - .5) > .44 || Math.abs(y - .5) > .47 ? 0x88dcd0 : 0x50c0b4);
            pon(45, 264, PI / 4, YOGA).dura(18);
            pon(95, 276, PI / 4, YOGA).dura(18);
            // bici
            obj(196, 262, 0, PI / 4, E);
            caja(-14, -7, 0, -10, 7, 2.5, NEGRO);
            caja(12, -7, 0, 16, 7, 2.5, NEGRO);
            v.tubo(new double[]{-12, 0, 2}, new double[]{13, 0, 2}, 1.6, 1.6, NEGRO);
            parte();
            v.elipse(12, 0, 10, 8, 1.8, 8, LIMA);
            v.elipse(12, 0, 10, 4, 2.4, 4, METAL);
            parte();
            v.tubo(new double[]{-4, 0, 3}, new double[]{-5, 0, 20}, 1.6, 1.4, METAL);
            v.tubo(new double[]{12, 0, 10}, new double[]{14, 0, 27}, 1.5, 1.3, METAL);
            v.tubo(new double[]{15, -7, 27.5}, new double[]{15, 7, 27.5}, 1.4, 1.4, NEGRO);
            v.elipse(-5, 0, 22, 5, 3.4, 1.8, NEGRO);
            huella(178, 244, 214, 280, 24);
            pon(196, 262, 0, PI / 4, BICI, 168, 290).dura(14);
            // entrenador, agua y una planta
            pon(246, 226, PI * .6, ENTRENA).personal();
            obj();
            caja(112, 2, 0, 134, 20, 46, 0xe8ecf4, 0xf8fafc);
            v.cilindro(123, 11, 46, 72, 9, 9, 0x7cc8f0, 0xa8e0fa);
            parte();
            caja(119, 20, 30, 122, 22, 34, 0xd84848);
            caja(125, 20, 30, 128, 22, 34, 0x3c88d8);
            huella(112, 2, 134, 20, 60);
            planta(20, 20, 0, PALMA, 1.3, 0x3a3d48);
            // balones
            obj();
            v.bola(304, 232, 13, 13, 0x3cb4c8);
            obj();
            v.bola(308, 262, 7, 7, 0xff6a5a);
            huella(290, 218, 318, 270, 20);
            for (int i = 0; i < 3; i++) for (int j = 0; j < 2; j++) foco(70 + i * 100, 90 + j * 150, 150, 0xe8f4ff, 190, .36, DE_NOCHE);
        }

        void mueve() {
            for (int i = 0; i < 3; i++) {
                final double y = 48 + i * 62;
                boolean usa = false;
                for (Puesto u : puestos) if (u.que == CORRE && u.y == y && u.quien != null && u.quien.via == null) usa = true;
                final double corre = usa ? t * 27 * TROTE * 1.1 : 0;
                obj();
                caja(20, y - 12, 5, 86, y + 12, 6.8, (a, b, c) -> ((a * 66 + corre) % 11 + 11) % 11 < 1.4 ? 0x50545f : 0x23252e);
                final boolean on = usa;
                v.brilla = true;
                parte();
                caja(88.4, y - 11, 44.5, 88.9, y + 11, 52, (a, b, c) -> -1);
                parte();
                caja(94, y - 11, 44, 94.5, y + 11, 52, (a, b, c) -> !on ? 0x26303c : c > .3 + .3 * Math.abs(Math.sin(b * 9 + t * 4)) ? 0x1c2c34 : LIMA);
                v.brilla = false;
            }
            // el costal se mece con los golpes
            double pega = 0;
            for (Puesto u : puestos) if (u.que == BOXEA && u.quien != null && u.quien.via == null) pega = 1;
            double b = pega * 3 * Math.sin(t * 2 * PI / .55 - .9);
            obj(291, 171, 0, 0, 1);
            v.tubo(new double[]{0, 0, 108}, new double[]{b * .3, 0, 88}, .8, .8, METAL);
            parte();
            v.tubo(new double[]{b * .4, 0, 78}, new double[]{b * 1.4, 0, 36}, 11, 11, 0xc8343c);
            v.cilindro(b * .8, 0, 60, 64, 11.4, 11.4, 0xf0ece8, 0xf0ece8);
            sombras.add(new double[]{291, 171, 16, .3});
        }
    }

    // ================================================================ casa

    /** Su casa: madera, verde salvia, plantas y luz calientita. */
    private static final class Casa extends Interior {
        private static final int VERDE = 0xa8c49c, CREMA = 0xf4e8d4, MADERA = 0xa86c3c;
        private double px0, py0, anda, giroP;

        Casa(long s) {
            super(330, 330, 156, s);
            cupo = 2;
            cielo = new int[]{0xa4d8f0, 0xf4ecd0, 0x1a1c48, 0x5c4470};
            tierra = 0x8a5a3a;
            deNoche = new double[]{.5, .43, .54};
        }

        private int suelo(double x, double y) { return duela(x, y, 11, 0xc88c54, 0xd89c62, 0x9a6238); }

        void amuebla() {
            cuarto(this::suelo, (a, z) -> pared(a, z), (a, z) -> {
                if (a > 196 && z > 44 && z < 86) {
                    boolean j = (a % 10) < .9 || (z - 44) % 10 < .9;
                    int k = (int) (a / 10) + (int) ((z - 44) / 10);
                    return j ? 0xd8dce0 : k % 4 == 0 ? 0x8cc4c8 : 0xf4f6f6;
                }
                return pared(a, z);
            }, 0xe8d8c0);
            ventana(IZQ, 30, 56, 74, 66, 0xf6f0e6, 2);
            ventana(IZQ, 164, 62, 80, 60, 0xf6f0e6, 2);
            // cortinas
            for (int i = 0; i < 2; i++) for (int l = 0; l < 2; l++) {
                double a = i == 0 ? 20 : 154, b = (i == 0 ? 104 : 244) + 1;
                double y0 = l == 0 ? a : b;
                obj();
                caja(1, y0, 48, 5, y0 + 11, 128, (x, y, z) -> Math.sin(y * 20) > 0 ? 0xf0a890 : 0xe09078);
            }
            obj();
            caja(2, 16, 128, 5, 122, 131, MADERA);
            caja(2, 150, 128, 5, 260, 131, MADERA);
            // cama
            tapete(10, 70, 118, 150, (x, y) -> {
                double d = Math.max(Math.abs(x - .5), Math.abs(y - .5));
                return d > .46 ? 0xf6ecd8 : d > .4 ? 0xd87858 : ((int) (x * 12) + (int) (y * 9)) % 2 == 0 ? 0xe8b080 : 0xe0a474;
            });
            obj();
            caja(18, 2, 0, 84, 7, 54, MADERA, 0xc08450);
            caja(18, 7, 4, 84, 108, 15, MADERA, 0xc08450);
            parte();
            caja(20, 8, 14, 82, 106, 23, 0xf6f0ee, 0xffffff);
            parte();
            v.elipse(51, 22, 26, 22, 10, 5.5, 0xfffaf2);
            huella(18, 2, 84, 108, 26);
            pon(51, 84, 31, PI / 2, DUERME, 104, 84).soloMio().dura(16);
            // buro con lampara
            mueble(92, 4, 0, 116, 26, 26, MADERA, 0xc08450);
            obj(104, 14, 26, 0, 1);
            v.cilindro(0, 0, 0, 2, 5, 5, 0xd0a040, 0xe0b858);
            v.cilindro(0, 0, 2, 12, 1.4, 1.4, 0xd0a040, 0xe0b858);
            parte();
            v.brilla = noche > 0;
            v.cilindro(0, 0, 11, 24, 10, 6.5, v.brilla ? 0xffdc98 : 0xf0dcb8, 0xfff0c8);
            v.brilla = false;
            foco(104, 20, 50, 0xffb868, 150, .85, DE_NOCHE);
            halo(104, 14, 44, 0xffb868, 34, .4, DE_NOCHE);
            cuadro(DER, 34, 74, 34, 42, MADERA, (u, w) -> {
                double x = u - .5, y = w - .55;
                if (x * x + y * y < .045) return 0xff8a5a;
                return w > .72 ? 0x3c6a78 : w > .6 ? 0x5c90a0 : 0xffd8a8;
            });
            puerta(DER, 152, 0x8a5430, 0x5a4a44);
            tapete(134, 6, 172, 26, (x, y) -> letra("HOLA", x * 19 - 2, y * 9 - 2) ? 0xf6ecd8 : 0x6a8a5c);
            // cocina
            mueble(292, 2, 0, 328, 36, 104, 0xf0d0c0, 0xf8e0d4);
            parte();
            caja(292, 36, 62, 328, 37, 64, 0xb88878);
            caja(297, 36.5, 68, 299, 39, 86, METALITO);
            caja(297, 36.5, 40, 299, 39, 58, METALITO);
            caja(308, 36, 80, 318, 36.8, 90, 0xffe070);
            obj();
            caja(196, 2, 0, 291, 28, 38, 0x7a9c84, 0x7a9c84);
            for (int i = 0; i < 4; i++) caja(198 + i * 23.4, 28, 4, 218 + i * 23.4, 29.4, 33, 0x8cb094);
            parte();
            caja(195, 1, 38, 291, 31, 42, 0xe8dcd0, 0xfaf2e8);
            parte();
            caja(206, 8, 41, 232, 24, 42.6, 0x98a0ac, 0x707884);
            v.tubo(new double[]{219, 5, 42}, new double[]{219, 5, 54}, 1.3, 1.3, METALITO);
            v.tubo(new double[]{219, 5, 54}, new double[]{219, 12, 52}, 1.3, 1.3, METALITO);
            huella(195, 1, 291, 31, 42);
            obj();
            caja(196, 0, 92, 291, 17, 124, 0x7a9c84, 0x8cb094);
            for (int i = 0; i < 4; i++) {
                caja(198 + i * 23.4, 17, 95, 218 + i * 23.4, 18.4, 121, 0x8cb094);
                caja(214 + i * 23.4, 18.4, 97, 216 + i * 23.4, 19.6, 103, METALITO);
            }
            botes(244, 12, 42, 284, 10, 3.6, 10, 0xe86a4c, 0xf0c048, 0x6aa85c, 0xf6f0ee);
            // barra con estufa
            obj();
            caja(200, 72, 0, 290, 98, 36, MADERA, MADERA);
            for (int i = 0; i < 3; i++) caja(203 + i * 29, 98, 4, 229 + i * 29, 99.2, 32, 0xb87a46);
            parte();
            caja(197, 69, 36, 293, 102, 40, 0xe8dcd0, 0xfaf2e8);
            parte();
            caja(228, 74, 40, 262, 96, 41.4, 0x2a2a34, 0x33343e);
            huella(197, 69, 293, 102, 40);
            obj(245, 85, 41, 0, 1);
            v.cilindro(0, 0, 0, 10, 10, 10, 0xd84c3c, 0xe8a050);
            v.tubo(new double[]{-10, 0, 7}, new double[]{-14, 0, 7}, 1.5, 1.5, 0x2a2a34);
            v.tubo(new double[]{10, 0, 7}, new double[]{14, 0, 7}, 1.5, 1.5, 0x2a2a34);
            obj();
            v.bola(276, 84, 43, 4, 0xe8543c);
            v.bola(283, 80, 43, 4, 0x8cc04c);
            v.bola(280, 89, 43, 4, 0xf0c040);
            obj();
            caja(205, 78, 40, 219, 92, 42, 0xd8a468, 0xe8b87c);
            pon(245, 52, PI / 2, COCINA).dura(14);
            colgante(222, 86, 98, 0xf0c048, 0xffc070, 130, DE_NOCHE);
            colgante(268, 86, 98, 0xf0c048, 0xffc070, 130, DE_NOCHE);
            // sala
            tapete(52, 150, 196, 246, (x, y) -> {
                double a = Math.abs(x - .5), b = Math.abs(y - .5);
                if (a > .47 || b > .46) return 0xf6ecd8;
                double k = (a * 9 + b * 6) % 1;
                return k < .3 ? 0x3c6a78 : k < .5 ? 0xf0c890 : 0x4a7c8a;
            });
            sillon(6, 152, 52, 240, true, 0xd87858);
            obj();
            v.elipse(24, 170, 23, 4, 8, 7, 0xf0c048);
            v.elipse(24, 222, 23, 4, 8, 7, 0x4a8c8c);
            pon(30, 180, 0, 0, TELE, 72, 180).dura(18);
            pon(30, 214, 0, 0, TELE, 72, 214).dura(18);
            obj();
            caja(100, 176, 12, 130, 218, 15.5, MADERA, 0xc08450);
            caja(103, 179, 0, 106, 182, 12, MADERA);
            caja(103, 212, 0, 106, 215, 12, MADERA);
            caja(124, 179, 0, 127, 182, 12, MADERA);
            caja(124, 212, 0, 127, 215, 12, MADERA);
            huella(100, 176, 130, 218, 15);
            obj();
            v.cilindro(114, 188, 15, 20, 3.4, 4, 0xf6f0ee, 0x6a3a26);
            caja(108, 202, 15, 120, 212, 18, 0xc83c44, 0xe05a58);
            // tele
            mueble(206, 168, 0, 226, 228, 15, 0x7a4a2c, 0x94603c);
            obj();
            caja(212, 192, 15, 218, 204, 18, 0x22222c);
            caja(213, 164, 18, 217, 232, 56, 0x22222c, 0x343442);
            foco(190, 198, 40, 0x88b8ff, 130, .55, PULSO);
            // escritorio
            obj();
            caja(44, 264, 30, 70, 322, 33, 0xd8a468, 0xe8bc80);
            caja(45, 265, 0, 48, 268, 30, 0xf0ece8);
            caja(66, 265, 0, 69, 268, 30, 0xf0ece8);
            caja(45, 318, 0, 48, 321, 30, 0xf0ece8);
            caja(66, 318, 0, 69, 321, 30, 0xf0ece8);
            parte();
            caja(52, 284, 33, 64, 302, 34.2, 0xb8bcc8, 0x70748a);
            caja(63, 284, 34, 64.6, 302, 47, 0xc8ccd8);
            huella(44, 264, 70, 322, 33);
            silla(28, 293, 0, 0x3c4a60, 0x2a2a34);
            pon(29, 293, 0, 0, COMPU, 30, 258).soloMio().dura(14);
            foco(46, 293, 44, 0x88b8ff, 50, .4, DE_NOCHE);
            planta(60, 272, 33, HELECHO, .5, 0xf6f0ee);
            // repisa y plantas
            obj();
            caja(0, 272, 92, 12, 322, 95, MADERA, 0xc08450);
            botes(6, 280, 95, 6, 1, 3, 9, 0xd0508c);
            for (int i = 0; i < 6; i++) {
                if (i == 0) obj();
                else parte();
                caja(2, 288 + i * 5, 95, 10, 292.4 + i * 5, 107 + i * 7 % 5, new int[]{0xc83c44, 0x2f78c8, 0xf0c048, 0x2f8f6a, 0x6a62c0, 0xe0902c}[i]);
            }
            planta(18, 134, 0, MONSTERA, 1.5, 0xe8dcd0);
            planta(312, 120, 0, PALMA, 1.35, 0xd87858);
            // cama del perro
            obj(262, 262, 0, 0, 1);
            v.cilindro(0, 0, 0, 7, 25, 26, 0x6a8aa8, 0x82a4c0);
            parte();
            v.cilindro(0, 0, 6, 7.5, 19, 19, 0xf0e4d0, 0xf8eede);
            huella(240, 240, 284, 284, 8);
            obj();
            v.bola(222, 290, 4, 4, 0xe8543c);
            pon(236, 212, .9, PERRO).soloMio().dura(9);
            pon(160, 262, -PI / 4, PLATICA).soloOtros();
            pon(178, 290, -PI * .6, CELULAR).soloOtros();
            // luces de serie
            for (int i = 0; i < 15; i++) {
                double x = 8 + i * 12.4;
                obj();
                v.brilla = noche > 0;
                v.bola(x, 3, 138 - 9 * Math.sin(((i % 5) + .5) / 5 * PI), 2, v.brilla ? 0xffe0a0 : 0xf0e0c0);
                v.brilla = false;
                if (i % 3 == 1) halo(x, 3, 132, 0xffc878, 20, .3, DE_NOCHE);
            }
            foco(130, 200, 140, 0xffb070, 200, .5, DE_NOCHE);
        }

        private static final int METALITO = 0xc8ccd8;

        private int pared(double a, double z) {
            if (z < 9) return 0xf6f0e6;
            if (z < 10.5) return 0xd8ccb8;
            double x = (a % 22 + 22) % 22 - 11, y = ((z + ((int) Math.floor(a / 22) & 1) * 11) % 22) - 11;
            return Math.abs(x) + Math.abs(y) * .7 < 3.2 ? 0xc0d8b4 : x > 9.6 ? 0xa0bc94 : VERDE;
        }

        private double volumen;

        void mueve() {
            boolean ven = false, juega = false;
            for (Puesto u : puestos) if (u.quien != null && u.quien.via == null) {
                ven |= u.que == TELE;
                juega |= u.que == PERRO;
            }
            volumen += ((ven ? 1 : 0) - volumen) * .1;
            pulso = volumen * (.65 + .35 * Math.sin(Math.floor(t * 2.2) * 2.4)) * (.35 + .65 * noche);
            // la pantalla, vista por el canto
            final boolean on = ven;
            obj();
            v.brilla = on;
            caja(212.2, 166, 20, 213, 230, 54, on ? 0x9cc8ff : 0x14141c);
            v.brilla = false;
            // el perro: duerme, da sus vueltas o juega
            double c = ciclo(40, 0);
            if (juega) mascota(258, 238, 7, -2.3, 0, 0, 0xc88848, false, 1.35);
            else if (c < .6) mascota(262, 262, 8, .9, 0, 2, 0xc88848, false, 1.35);
            else {
                double k = (c - .6) / .4, a = k * 2 * PI, x = 236 + 34 * Math.cos(a), y = 250 + 46 * Math.sin(a) * (k < 1 ? 1 : 0);
                double dx = -34 * Math.sin(a), dy = 46 * Math.cos(a);
                mascota(x, Math.min(312, y + 20), 0, Math.atan2(dy, dx), k * 260, 1, 0xc88848, false, 1.35);
                sombras.add(new double[]{x, Math.min(312, y + 20), 13, .32});
            }
        }

        void encima() {
            for (Puesto u : puestos) if (u.que == COCINA && u.quien != null && u.quien.via == null) humo(245, 85, 54, 4, 34, 0xffffff, .5);
            for (Ser s : gente) if (s.en != null && s.via == null && s.en.que == DUERME && t - s.desde > 1) {
                double k = ciclo(2.4, 0);
                icono(1, s.sx + 14 + 6 * k, s.sy - 20 * k, 0xffffff, Math.min(1, 3 * (1 - k)));
            }
            if (ciclo(40, 0) < .6) {
                double k = ciclo(3.1, .4);
                icono(1, sx(262, 262) + 16 + 5 * k, sy(262, 262, 30) - 14 * k, 0xffffff, .8 * Math.min(1, 3 * (1 - k)));
            }
        }
    }

    // ================================================================ fiesta en la azotea

    /** LA AZOTEA: piso rojo de impermeabilizante, tinaco, luces de serie, pista que prende y los edificios atras. */
    private static final class Azoteita extends Interior {
        private static final int ROSA = 0xff4fa0, CIAN = 0x48d8f0, MORADO = 0x8a5cf0, AMAR = 0xffd050;

        Azoteita(long s) {
            super(330, 330, 32, s);
            cupo = 7;
            cielo = new int[]{0xf8b890, 0xfce0b8, 0x1c1248, 0xa03c80};
            tierra = 0xa8503c;
            deDia = new double[]{1, .93, .9};
            deNoche = new double[]{.6, .46, .76};
            comida = bebida = Persona.VASO;
        }

        void viste(Persona p) {
            alguien(p);
            p.prenda = p.mujer ? uno(10, 10, 4, 0, 7) : uno(0, 0, 3, 7, 6);
            p.ropa = uno(ROSA, CIAN, MORADO, AMAR, 0x26262e, 0xf6f0ee, 0xc83c44);
            p.negros = r.nextInt(4) == 0;
            p.cadena = r.nextInt(3) == 0 ? 0xffc840 : -1;
        }

        void uniforma(Persona p, Puesto u) {
            if (u.que != DJ) {
                p.delantal = 0x26262e;
                p.playera = ROSA;
                p.sombrero = Persona.VAQUERO;
                p.tocado = 0xd8c0a0;
                return;
            }
            p.prenda = Persona.SUDADERA;
            p.ropa = 0x26262e;
            p.ropa2 = CIAN;
            p.negros = true;
            p.sombrero = Persona.CACHUCHA_ATRAS;
            p.tocado = ROSA;
            p.colorAudifonos = CIAN;
        }

        int fondo(int x, int y) {
            int c = super.fondo(x, y);
            for (int k = 0; k < 2; k++) {
                int an = k == 0 ? 38 : 54, b = (x + k * 23) / an, al = (k == 0 ? 90 : 170) + ruido(b, 5 + k * 9) * (k == 0 ? 150 : 120) / 255;
                int lejos = Math.abs(x - 240) / 3;
                if (y < al + lejos) continue;
                int dx = (x + k * 23) % an, dy = y - al - lejos;
                int d = k == 0 ? 0xe8a88c : 0xc88078, n = k == 0 ? 0x4a2464 : 0x2c1848;
                boolean vent = dx % 9 > 3 && dx % 9 < 8 && dy % 11 > 4 && dy % 11 < 10 && dx > 3 && dx < an - 3;
                if (vent) {
                    d = Lienzo.mix(d, 0xfff0d8, .4);
                    if (ruido(b * 40 + dx / 9, dy / 11 + k * 50) > 120) n = ruido(b * 7 + dx / 9, dy / 11) > 200 ? 0xff9ac0 : 0xffd888;
                }
                c = Lienzo.mix(d, n, noche);
                if (y > 430) c = Lienzo.mix(c, super.fondo(x, y), Math.min(1, (y - 430) / 90.));
            }
            return c;
        }

        void amuebla() {
            cuarto((x, y) -> {
                if (x > 104 && x < 268 && y > 88 && y < 244) return Math.min(Math.min(x - 104, 268 - x), Math.min(y - 88, 244 - y)) < 4 ? 0x3a3044 : 0x2a2434;
                if (x % 66 < 1 || y % 82 < 1) return 0xa04c3c;
                int k = ruido(x / 4, y / 4);
                return k > 240 ? 0xc8705a : k < 14 ? 0xa85040 : 0xb85c48;
            }, (a, z) -> z > 26 ? 0xe8dcd0 : ladrillo(a, z, 0xc07858, 0xa86448, 0xd8b8a0), (a, z) -> z > 26 ? 0xe8dcd0 : ladrillo(a, z, 0xc07858, 0xa86448, 0xd8b8a0), 0xe8dcd0);
            // caseta de la escalera con tinaco
            v.plano = true;
            obj();
            caja(0, 0, 0, 86, 64, 122, (x, y, z) -> {
                if (z > .9999) return 0xb85c48;
                double a = x > .9999 ? y * 64 : x * 86, h = z * 122;
                int c = h < 30 ? 0xe06a8c : h < 32 ? 0xf6ecd8 : ruido(a / 3, h / 3) > 246 ? 0xe8d8c8 : 0xf4e6d4;
                return x > .9999 ? oscuro(c, .24) : c;
            });
            obj();
            caja(16, 64, 0, 70, 65.5, 108, (x, y, z) -> x < .09 || x > .91 || z > .95 ? 0x3c8c8c : Lienzo.mix(0x5a4a5c, 0x140c18, .5 * z + .2));
            v.plano = false;
            huella(0, 0, 86, 64, 122);
            entra[0] = sale[0] = 43;
            entra[1] = 84;
            sale[1] = 44;
            obj();
            v.cilindro(40, 30, 122, 128, 23, 23, 0x6a6470, 0x7a7480);
            v.cilindro(40, 30, 128, 158, 21, 21, 0x2c2a34, 0x3c3a46);
            parte();
            v.cilindro(40, 30, 158, 166, 21, 9, 0x2c2a34, 0x4a4856);
            v.cilindro(40, 30, 166, 169, 8, 8, 0x3c3a46, 0x5a5866);
            obj();
            caja(86, 8, 72, 88, 56, 98, (x, y, z) -> x < .9 ? 0x26202e : letra("AZOTEA", (1 - y) * 27 - 2, (1 - z) * 9 - 2) ? AMAR : 0x26202e);
            // cabina del dj
            obj();
            caja(148, 46, 0, 242, 70, 38, 0x26202e, 0x3a3044);
            huella(148, 20, 242, 70, 40);
            parte();
            for (int i = 0; i < 2; i++) {
                double x = 168 + i * 54;
                v.cilindro(x, 57, 38, 40, 10, 10, 0x8a8c98, 0x14121a, (a, b, c) -> Math.hypot(a, b) < .3 ? ROSA : ((int) (Math.hypot(a, b) * 9) & 1) == 0 ? 0x1c1a24 : 0x2c2a36);
            }
            caja(186, 48, 38, 204, 67, 41, 0x50545f, 0x6a6e7c);
            for (int i = 0; i < 6; i++) v.bola(189 + i % 3 * 6, 53 + i / 3 * 8, 42, 1.3, new int[]{ROSA, CIAN, AMAR}[i % 3]);
            pon(195, 30, PI / 2, DJ).personal();
            for (int i = 0; i < 2; i++) {
                double x = i == 0 ? 110 : 250;
                obj();
                caja(x, 36, 0, x + 32, 64, 78, 0x1c1a24, 0x2c2a36);
                huella(x, 36, x + 32, 64, 78);
                for (int k = 0; k < 2; k++) {
                    parte();
                    v.elipse(x + 16, 64, 22 + k * 32, k == 0 ? 12 : 9, 2, k == 0 ? 12 : 9, 0x50545f);
                    v.elipse(x + 16, 65, 22 + k * 32, k == 0 ? 7 : 5, 2, k == 0 ? 7 : 5, 0x8a5cf0);
                }
            }
            double[][] b = {{134, 122, .4}, {184, 116, 1}, {238, 124, 1.5}, {144, 182, .2}, {196, 176, .9}, {240, 196, 1.9}, {180, 224, .5}};
            for (double[] k : b) pon(k[0], k[1], k[2], BAILA).dura(15);
            // barra de bebidas
            mueble(6, 84, 0, 36, 158, 36, 0xf4e6d4, 0xfff8ee);
            parte();
            caja(36, 84, 4, 37, 158, 34, (x, y, z) -> letra("COCTELES", (1 - y) * 37 - 3, (1 - z) * 9 - 2) ? ROSA : (int) (y * 12) % 2 == 0 ? 0xfff2e0 : 0xffe0e8);
            botes(13, 94, 36, 13, 1, 3, 15, 0x5cc060);
            botes(13, 104, 36, 13, 1, 3, 15, 0xe04848);
            botes(13, 114, 36, 13, 1, 3, 15, 0xf0c048);
            botes(13, 124, 36, 13, 1, 3, 15, 0x48b8e0);
            botes(26, 130, 36, 26, 1, 3, 6, 0xf6f0ee);
            botes(26, 140, 36, 26, 1, 3, 6, 0xf6f0ee);
            obj();
            v.cilindro(20, 146, 36, 46, 7, 9, 0xa8b4c8, 0xe0f4fc);
            pon(64, 104, -.3, BRINDA).dura(11);
            pon(70, 140, PI * .55, BRINDA).dura(11);
            // sala de tarimas
            sillon(6, 188, 52, 286, true, 0x4aa8a0);
            pon(30, 218, 0, 0, COME, 70, 218).dura(16);
            pon(30, 254, 0, 0, COME, 70, 254).dura(16);
            obj();
            caja(74, 272, 0, 104, 302, 14, 0xc89058, 0xdca468);
            huella(74, 272, 104, 302, 14);
            obj(89, 287, 14, 0, 1);
            v.cilindro(0, 0, 0, 2, 8, 9, 0xe84c6c, 0xf8d070);
            // asador
            obj();
            for (int i = 0; i < 4; i++) v.tubo(new double[]{236 + i % 2 * 32, 286 + i / 2 * 16, 0}, new double[]{240 + i % 2 * 24, 290 + i / 2 * 9, 24}, 1.5, 1.5, 0x50545f);
            parte();
            caja(230, 282, 22, 274, 306, 34, 0x26262e, 0x26262e);
            v.brilla = true;
            caja(233, 285, 33, 271, 303, 34.4, (x, y, z) -> ruido(x * 13, y * 8) > 120 ? 0xff7a2c : 0xa82c1c);
            v.brilla = false;
            parte();
            for (int i = 0; i < 9; i++) v.tubo(new double[]{234 + i * 4.5, 284, 36}, new double[]{234 + i * 4.5, 304, 36}, .6, .6, 0xa8aab4);
            parte();
            for (int i = 0; i < 5; i++) v.elipse(241 + i * 6, 290 + i % 2 * 8, 37.6, 3, 4, 1.6, i % 2 == 0 ? 0x9c4a2c : 0xe8b84c);
            huella(230, 282, 274, 306, 36);
            foco(252, 292, 50, 0xff8a40, 80, .7, DE_NOCHE);
            pon(252, 264, PI / 2, ASA).personal();
            pon(300, 262, PI * .9, BRINDA).dura(10);
            planta(312, 20, 0, PALMA, 1.5, 0xe06a8c);
            planta(18, 314, 0, CACTUS, 1.5, 0x3c8c8c);
            planta(312, 178, 0, FLORES, 1.2, 0xf0c048);
            planta(312, 210, 0, HELECHO, 1.2, 0x3c8c8c);
            // luces de serie de poste a poste
            double[][] p = {{318, 8}, {8, 320}, {320, 320}};
            for (double[] k : p) {
                obj(k[0], k[1], 0, 0, 1);
                v.cilindro(0, 0, 0, k == p[2] ? 96 : 118, 1.7, 1.4, 0x5a4a5c, 0x5a4a5c);
            }
            int[] col = {AMAR, ROSA, CIAN, AMAR, MORADO};
            for (int l = 0; l < 2; l++) for (int i = 1; i < 12; i++) {
                double u = i / 12., cae = 26 * 4 * u * (1 - u);
                foquito(l == 0 ? 86 + 232 * u : 60 - 52 * u, l == 0 ? 50 - 42 * u : 64 + 256 * u, 118 - cae, col[i % 5], i % 2 == 0);
            }
            foco(186, 160, 50, ROSA, 190, .7, PULSO);
            foco(186, 60, 60, MORADO, 150, .6, DE_NOCHE);
            foco(40, 200, 90, 0xffb068, 170, .6, DE_NOCHE);
        }

        void mueve() {
            final double golpe = Math.abs(Math.cos(t * 7));
            pulso = noche * (.3 + .7 * golpe * golpe);
            final int paso = (int) Math.floor(t * 7 / PI);
            final int[] c = {ROSA, CIAN, MORADO, AMAR};
            obj();
            v.brilla = true;
            v.plano = true;
            caja(108, 92, 0, 264, 240, 1, (x, y, z) -> {
                double a = x * 6, b = y * 6;
                int i = (int) a, j = (int) b;
                if (a - i < .07 || b - j < .07) return 0x1c1828;
                boolean si = ((paso / 8) % 3 == 0 ? (i + j + paso) % 3 == 0 : (paso / 8) % 3 == 1 ? Math.max(Math.abs(i - 2.5), Math.abs(j - 2.5)) == .5 + paso % 3 : ruido(i * 7 + paso, j * 5) > 150);
                int k = c[(i * 3 + j + paso / 4) % 4];
                int dia = si ? Lienzo.mix(k, 0xffffff, .25) : Lienzo.mix(k, 0x5a5068, .72), no = si ? k : Lienzo.mix(k, 0x1c1430, .72);
                return Lienzo.mix(dia, no, noche);
            });
            obj();
            caja(150, 70, 5, 240, 71, 34, (x, y, z) -> {
                int i = (int) (x * 15);
                double h = .25 + .7 * Math.abs(Math.sin(i * 1.9 + paso * 1.3)) * (.5 + .5 * golpe);
                return x * 15 - i < .2 ? 0x14101c : z < h ? z > .7 ? ROSA : z > .4 ? MORADO : CIAN : 0x1c1828;
            });
            v.brilla = false;
            v.plano = false;
        }

        void encima() {
            humo(252, 290, 40, 5, 44, 0xe8e0e8, .4);
            notas(126, 50, 90, CIAN);
            notas(266, 50, 90, ROSA);
            if (noche > 0) for (int i = 0; i < 4; i++) {
                double a = t * .8 + i * 1.6;
                resplandor(px, sx(186 + 62 * Math.cos(a), 164 + 58 * Math.sin(a * 1.3)), sy(186 + 62 * Math.cos(a), 164 + 58 * Math.sin(a * 1.3), 0), 34, new int[]{ROSA, CIAN, AMAR, MORADO}[i], .3 * noche);
            }
        }
    }

    // ================================================================ taqueria

    /** EL TROMPO: rosa, turquesa, papel picado, trompo de pastor y futbol en la tele. */
    private static final class Taqueria extends Interior {
        private static final int ROSA = 0xe8418c, TURQ = 0x2fb0ac, AMAR = 0xffc83c, CREMA = 0xfaf0dc;

        Taqueria(long s) {
            super(330, 330, 158, s);
            cupo = 6;
            cielo = new int[]{0xffd088, 0xfff0c8, 0x2a1440, 0x8c3460};
            tierra = 0xc87048;
            comida = Persona.TACO;
            deDia = new double[]{.96, .9, .86};
            deNoche = new double[]{.56, .46, .52};
        }

        void uniforma(Persona p, Puesto u) {
            p.prenda = Persona.SENCILLA;
            p.mujer = u.que != TAQUEA;
            p.barba = p.mujer ? 0 : 3;
            p.pelo = p.mujer ? Persona.TRENZAS : Persona.CORTO;
            p.ropa = CREMA;
            p.playera = CREMA;
            p.delantal = p.mujer ? ROSA : 0xc83c44;
            p.sombrero = p.mujer ? 0 : Persona.PESCADOR;
            p.tocado = CREMA;
            p.cuerpo = p.mujer ? 0 : Persona.LLENITO;
        }

        void amuebla() {
            cuarto((x, y) -> {
                int i = (int) (x / 22), j = (int) (y / 22);
                double a = x % 22 - 11, b = y % 22 - 11;
                if (Math.abs(a) > 10.4 || Math.abs(b) > 10.4) return 0xb8a080;
                if ((i + j & 1) == 0) return Math.abs(a) + Math.abs(b) < 5 ? TURQ : 0xf4e4c8;
                return Math.abs(Math.abs(a) - Math.abs(b)) < 1.4 ? 0xf4e4c8 : 0xd85a40;
            }, this::pared, this::pared, AMAR);
            puerta(IZQ, 128, 0x1f8884, 0x5a3c50);
            ventana(IZQ, 232, 52, 78, 64, 0x1f8884, 2);
            neon(IZQ, 166, 132, 2.9, "EL TROMPO", 0xff5a9c, SIEMPRE);
            // pizarron con el menu
            cuelga(DER, 104, 90, 156, 54, 3, 0x8a5430, (u, w) -> {
                double x = u * 156, y = w * 54;
                if (x < 3 || x > 153 || y < 3 || y > 51) return 0x8a5430;
                if (letra("TACOS", (x - 46) / 3.2, (y - 6) / 3.2)) return AMAR;
                String[] l = {"PASTOR $18", "SUADERO $18", "TRIPA $20", "GRINGA $45", "AGUA $20", "FLAN $30"};
                for (int i = 0; i < 6; i++) if (letra(l[i], (x - 10 - i % 2 * 74) / 1.5, (y - 25 - i / 2 * 9) / 1.5)) return i % 3 == 0 ? 0xffb0cc : 0xf4f0e4;
                return 0x28403c;
            });
            cuadro(DER, 20, 84, 62, 54, AMAR, cuadritos("rwbkyo.", new int[]{0xd8343c, 0xf8f4ec, 0x2c5ca8, 0x1c1420, AMAR, 0xe88c3c, TURQ},
                    "......rrrr......", "....rrrrrrrr....", "...rrrryyrrrr...", "..rrrryyyyrrrr..", "..rwwwryyrwwwr..", "..rwkkwrrwkkwr..", "..rwwwrrrrwwwr..",
                    "..rrrryyyyrrrr..", "..rrrwwwwwwrrr..", "...rrwkkkkwrr...", "...rrrwwwwrrr...", "....rryyyyrr....", "......oooo......", "...bbbbbbbbbb..."));
            // refri de refrescos
            obj();
            caja(2, 36, 0, 34, 84, 104, 0xd8343c, 0xe85458);
            v.brilla = true;
            caja(34, 40, 14, 35, 80, 84, (x, y, z) -> {
                double a = (1 - y) * 40, h = z * 70;
                if (a < 2 || a > 38 || h < 2 || h > 68) return 0xa82830;
                double f = h % 17, k = a % 6;
                int b = (int) (a / 6) + (int) (h / 17) * 2;
                if (f < 2) return 0xa8c0cc;
                return k > 1 && k < 5 && f < 12 || k > 2 && k < 4 && f < 15 ? new int[]{0xe85040, 0x58b858, 0xf0a030, 0xf4f4f4, 0x8a5cd0}[b % 5] : 0xd0ecf4;
            });
            v.brilla = false;
            caja(34, 40, 87, 35, 80, 101, (x, y, z) -> letra("FRIAS", (1 - y) * 21 - 1, (1 - z) * 7 - 1) ? 0xffffff : 0xd8343c);
            huella(2, 36, 34, 84, 100);
            foco(50, 60, 50, 0xc8ecff, 70, .35, DE_NOCHE);
            // barra
            obj();
            caja(58, 64, 0, 262, 86, 40, (x, y, z) -> {
                double a = y > .999 ? x * 204 : y * 22, h = z * 40;
                double k = (a % 12 + 12) % 12 - 6, m = h % 12 - 6;
                int i = (int) (a / 12) + (int) (h / 12);
                if (Math.abs(k) > 5.4 || Math.abs(m) > 5.4) return 0xf4ecd8;
                return (i & 1) == 0 ? Math.hypot(k, m) < 3.4 ? AMAR : 0x2c5ca8 : Math.abs(k * m) < 2 ? ROSA : 0xfaf4e4;
            });
            parte();
            caja(55, 60, 40, 265, 90, 44, 0xb8c0cc, 0xdce2ea);
            huella(55, 24, 265, 90, 44);
            // trompo de pastor
            obj();
            v.cilindro(84, 74, 44, 47, 13, 13, 0x8a8c98, 0xa8aab4);
            caja(70, 60, 44, 98, 63, 92, 0x6a6e7c, 0x8a8c98);
            v.brilla = true;
            for (int i = 0; i < 4; i++) caja(72, 63, 50 + i * 10, 96, 63.8, 56 + i * 10, (x, y, z) -> ruido(x * 9, z * 4) > 90 ? 0xff8a30 : 0xff5a24);
            v.brilla = false;
            foco(84, 84, 66, 0xff8a40, 90, .7, SIEMPRE);
            halo(84, 66, 68, 0xff7a30, 26, .3, SIEMPRE);
            pon(114, 40, PI / 2, TAQUEA).personal();
            // plancha y todo lo de la barra
            obj();
            caja(160, 64, 44, 222, 86, 48, 0x3a3c48, 0x2a2c36);
            for (int i = 0; i < 16; i++) {
                if (i % 8 == 0) parte();
                v.elipse(168 + i * 37 % 48, 69 + i * 7 % 14, 48.6, 3.6, 2.6, 1.2, i % 3 == 0 ? 0xf0cc80 : i % 3 == 1 ? 0xa84c2c : 0x7c3420);
            }
            pon(192, 40, PI / 2, COCINA).personal();
            obj();
            for (int i = 0; i < 4; i++) {
                v.cilindro(126 + i * 9, 80, 44, 48, 3.4, 4, 0x4a4650, new int[]{0xc82c24, 0x58a040, 0xf4f0e8, 0x7cb858}[i]);
            }
            botes(232, 72, 44, 256, 8, 3, 10, 0xd8343c, AMAR, 0x58a040);
            pon(146, 112, -PI / 2, PIDE).etapa(0).dura(5);
            pon(202, 112, -PI / 2, PIDE).etapa(0).dura(5);
            // mesas
            double[][] m = {{98, 190}, {216, 184}, {158, 272}};
            for (int i = 0; i < 3; i++) {
                int c = new int[]{0xd8343c, 0x2c7cc8, 0xe8a020}[i];
                double x = m[i][0], y = m[i][1];
                mesa(x, y, 24, 33, i == 1 ? 0xfaf0dc : AMAR, 0x8a8c98);
                silla(x - 40, y, 0, c, oscuro(c, .2));
                silla(x, y - 40, PI / 2, c, oscuro(c, .2));
                pon(x - 40, y, 0, 0, COME, x - 40, y + 30).dura(17);
                pon(x, y - 40, 0, PI / 2, COME, x + 30, y - 40).dura(17);
                obj(x, y, 33, 0, 1);
                v.cilindro(6, 6, 0, 4, 3, 4, 0x3c3a46, 0xc82c24);
                v.cilindro(-3, 11, 0, 4, 3, 4, 0x3c3a46, 0x6ab040);
                caja(9, -6, 0, 14, -1, 7, 0xf6f0ee, 0xffffff);
            }
            planta(308, 42, 0, CACTUS, 1.7, ROSA);
            planta(20, 316, 0, CACTUS, 1.2, AMAR);
            // barriles y cajas de refresco
            for (int i = 0; i < 3; i++) {
                final int c = new int[]{0xd8343c, 0x2c7cc8, 0xd8343c}[i];
                mueble(276, 244 + (i == 2 ? 14 : i * 30), i == 2 ? 17 : 0, 304, 270 + (i == 2 ? 14 : i * 30), i == 2 ? 34 : 17, c, oscuro(c, .35));
                parte();
                for (int k = 0; k < 6; k++) v.cilindro(282 + k % 3 * 8, 251 + (i == 2 ? 14 : i * 30) + k / 3 * 11, i == 2 ? 30 : 13, i == 2 ? 39 : 22, 2.6, 1.6, 0x6a4a2c, 0xf0d060);
            }
            colgante(98, 190, 108, ROSA, 0xffc060, 130, DE_NOCHE);
            colgante(216, 184, 108, TURQ, 0xffc060, 130, DE_NOCHE);
            colgante(158, 272, 108, AMAR, 0xffc060, 130, DE_NOCHE);
            for (int i = 0; i < 3; i++) foco(90 + i * 70, 50, 120, 0xffe0a0, 120, .5, DE_NOCHE);
        }

        private int pared(double a, double z) {
            if (z < 8) return 0x1f8884;
            if (z < 46) return (a % 9 + 9) % 9 < .8 || z % 9 < .8 ? 0x8cd4d0 : ruido(a / 9, z / 9) > 200 ? 0x4cc4be : TURQ;
            if (z < 49) return AMAR;
            return ruido(a / 4, z / 4) > 244 ? 0xf05c9c : ROSA;
        }

        void mueve() {
            // la carne da vueltas
            obj(84, 74, 47, 0, 1);
            v.cilindro(0, 0, 0, 48, 1.2, 1.2, 0xc8ccd8, 0xc8ccd8);
            for (int i = 0; i < 7; i++) {
                if (i % 2 == 0) parte();
                v.elipse(0, 0, 6 + i * 5, 7.5 + i * .9, 7.5 + i * .9, 3.6, 0xc85a2c, (x, y, z) -> {
                    double a = Volumen.angulo(y, x) + t * 1.1;
                    return Math.sin(a * 5) + Math.sin(a * 3 + z) > .9 ? 0x8c3018 : Math.sin(a * 7) > .6 ? 0xe88848 : 0xcc5c2c;
                });
            }
            parte();
            v.elipse(0, 0, 44, 6.5, 6.5, 6, 0xf0b830);
            for (int i = 0; i < 5; i++) v.tubo(new double[]{0, 0, 48}, new double[]{Math.cos(i * 1.256 + t) * 5, Math.sin(i * 1.256 + t) * 5, 56}, 1.6, .5, 0x4c9c40);
            // el partido
            obj();
            caja(1, 174, 84, 4, 222, 118, 0x1c1a24);
            v.brilla = true;
            final double bx = .5 + .42 * Math.sin(t * .9), by = .5 + .3 * Math.sin(t * 1.7);
            v.plano = true;
            caja(4, 176, 86, 4.6, 220, 116, (x, y, z) -> {
                double u = 1 - y, w = 1 - z;
                if (w < .16) return letra("2-1", u * 24 - 1, w * 34 - .2) ? 0xffffff : 0x203c6a;
                if (Math.hypot((u - bx) * 1.45, w - by) < .045) return 0xffffff;
                for (int i = 0; i < 6; i++) {
                    double px = .5 + (i % 3 - 1) * .28 + .12 * Math.sin(t * .8 + i * 2), py = .35 + i / 3 * .35 + .1 * Math.sin(t * 1.1 + i);
                    if (Math.abs(u - px) < .025 && Math.abs(w - py) < .07) return i % 2 == 0 ? 0x2c8c3c : 0xe83c3c;
                }
                return Math.abs(u - .5) < .012 || Math.abs(Math.hypot((u - .5) * 1.45, w - .58) - .16) < .016 ? 0xd8f0d0 : ((int) (u * 8) & 1) == 0 ? 0x48a84c : 0x54b858;
            });
            v.plano = false;
            v.brilla = false;
            // papel picado que se mece
            final int[] c = {ROSA, AMAR, 0x30b8b4, 0x8a5cd0, 0xf07830, 0x58b848};
            for (int l = 0; l < 2; l++) {
                double a = l == 0 ? 150 : 292;
                int n = l == 0 ? 9 : 17;
                for (int i = 0; i < n; i++) {
                    double u = (i + .5) / n, h = 150 - 18 * 4 * u * (1 - u);
                    obj(a * u, a * (1 - u), h, PI / 4, 1);
                    v.acuesta(.22 * onda(.35, i * .17 + l * .4));
                    final int k = c[(i + l * 2) % 6];
                    caja(-.5, -a * .7071 / n, -17, .5, a * .7071 / n, 0, (x, y, z) -> {
                        if (z < .18 && ((int) (y * 6) & 1) == 0) return -1;
                        double p = Math.abs(y - .5), q = Math.abs(z - .58);
                        return p + q < .3 && p + q > .17 || p + q < .07 || Math.abs(p - .36) < .05 && q > .2 && q < .32 ? -1 : k;
                    });
                }
            }
        }

        void encima() {
            humo(178, 74, 52, 4, 40, 0xffffff, .4);
            humo(206, 74, 52, 4, 34, 0xffffff, .35);
        }
    }

    // ================================================================ pizzeria

    /** FORNO: ladrillo blanco, verde botella y cobre; horno de lena prendido, masa que vuela y pizzas recien hechas. */
    private static final class Pizzeria extends Interior {
        private static final int VERDE = 0x1f6650, CREMA = 0xfff4e2, ROJO = 0xe04830, COBRE = 0xe08a50, LATON = 0xe8b860;

        Pizzeria(long s) {
            super(330, 330, 158, s);
            cupo = 6;
            cielo = new int[]{0xbfe2f0, 0xfdf0de, 0x1a1c40, 0x6c3c54};
            tierra = 0x9a5a44;
            deDia = new double[]{.97, .94, .9};
            deNoche = new double[]{.6, .52, .54};
            encendido = .5;
        }

        void uniforma(Persona p, Puesto u) {
            p.prenda = Persona.SENCILLA;
            p.ropa = p.playera = 0xfffaf2;
            p.delantal = VERDE;
            p.sombrero = Persona.BOINA;
            p.tocado = ROJO;
            p.pantalon = 0x2c2a36;
        }

        private static int pizza(double x, double y) {
            double r = Math.hypot(x, y);
            if (r > .84) return ruido(x * 6 + 9, y * 6 + 9) > 150 ? 0xc87838 : 0xdc9248;
            if (r > .76) return 0xe05a34;
            for (int i = 0; i < 7; i++) {
                double a = i * 1.05, q = i == 6 ? 0 : .52;
                if (Math.hypot(x - q * Math.cos(a), y - q * Math.sin(a)) < .15) return 0xcc3828;
            }
            return Math.abs(Math.sin(x * 9 + 1) * Math.sin(y * 9)) > .93 ? 0x58a044 : ruido(x * 7 + 20, y * 7 + 20) > 170 ? 0xffe08c : 0xffcc58;
        }

        void amuebla() {
            cuarto((x, y) -> {
                int i = (int) (x / 20), j = (int) (y / 20);
                double a = x % 20, b = y % 20;
                if (a < .9 || b < .9) return 0xb8aca4;
                return (i + j & 1) == 0 ? Math.abs(Math.sin(x * .07 + 2 * Math.sin(y * .05))) < .05 ? 0xe4dad0 : 0xfaf2e6 : Math.abs(Math.sin(x * .06 - y * .08)) < .05 ? 0x54525e : 0x3c3a46;
            }, this::pared, this::pared, LATON);
            ventana(IZQ, 24, 56, 104, 70, 0x2c2a36, 3);
            puerta(IZQ, 282, VERDE, 0x6c8890);
            neon(IZQ, 146, 118, 3.7, "FORNO", 0xff5038, SIEMPRE);
            // horno de lena forrado de cobre
            obj();
            caja(14, 0, 0, 126, 62, 32, (x, y, z) -> {
                double a = y > .99 ? x * 112 : y * 62, h = z * 32;
                if (y > .99 && Math.hypot((a - 56) / 30, h / 24) < 1) return 0x1c1420;
                return h > 29 ? 0x3c3a46 : ladrillo(a, h, 0x54505e, 0x484452, 0x2c2a34);
            });
            for (int i = 0; i < 9; i++) v.tubo(new double[]{36 + i % 5 * 10, 50, 4 + i / 5 * 7}, new double[]{36 + i % 5 * 10, 63, 4 + i / 5 * 7}, 4, 4, i % 2 == 0 ? 0xa06c40 : 0xc08850);
            parte();
            v.lustre = .5;
            v.elipse(70, 26, 31, 54, 34, 56, COBRE, (x, y, z) -> {
                double a = Math.acos(Math.max(-1, Math.min(1, x))) * 9, b = Volumen.angulo(z, y) * 7;
                if (a - Math.floor(a) < .12 || b - Math.floor(b) < .14) return 0x9c5430;
                int k = ruido(Math.floor(a), Math.floor(b) + 30);
                return k > 200 ? 0xf4b078 : k > 120 ? COBRE : k > 50 ? 0xd07c44 : 0xc06c3c;
            });
            v.lustre = 0;
            parte();
            v.cilindro(70, 18, 82, 158, 9, 9, 0xc06c3c, 0xc06c3c);
            for (int i = 0; i < 3; i++) v.cilindro(70, 18, 92 + i * 24, 95 + i * 24, 10.4, 10.4, LATON, LATON);
            parte();
            v.brilla = true;
            v.elipse(70, 58, 50, 24, 5, 19, 0x3a1410, (x, y, z) -> z < -.5 ? -1 : Math.hypot(x, z + .4) < .5 ? 0xff8a30 : Math.hypot(x, z + .3) < .78 ? 0xb8401c : 0x3a1410);
            v.brilla = false;
            parte();
            for (int i = 0; i <= 10; i++) {
                double a = PI * i / 10;
                v.elipse(70 + 27 * Math.cos(a), 60, 42 + 29 * Math.sin(a), 4.6, 4, 4.6, i % 2 == 0 ? 0xf4ece0 : 0xdcd0c4);
            }
            caja(40, 56, 32, 100, 70, 36, 0xf4ece0, 0xffffff);
            huella(14, 0, 126, 64, 60);
            foco(70, 92, 56, 0xff8a40, 150, .95, PULSO);
            halo(70, 64, 50, 0xff7a30, 46, .45, PULSO);
            pon(70, 96, -PI / 2, COCINA).personal();
            // barra de marmol con vitrina
            obj();
            caja(150, 64, 0, 312, 86, 40, (x, y, z) -> {
                double a = y > .99 ? x * 162 : y * 22;
                return z < .08 ? 0x2c2a36 : z > .93 ? LATON : a % 6 < 1 ? 0x164c3c : a % 6 < 2.2 ? 0x2c8068 : VERDE;
            });
            parte();
            caja(146, 60, 40, 316, 90, 44, (x, y, z) -> Math.abs(Math.sin(x * 14 + 3 * Math.sin(y * 4 + x * 5))) < .09 ? 0xd4ccd4 : 0xfcf8f6);
            huella(146, 24, 316, 90, 44);
            for (int i = 0; i < 2; i++) {
                obj(262 + i * 34, 75, 44, 0, 1);
                v.cilindro(0, 0, 0, i == 0 ? 3 : 11, 4, 2, LATON, LATON);
                v.cilindro(0, 0, i == 0 ? 3 : 11, i == 0 ? 5 : 13, 14, 14, LATON, 0xfff8ee);
                v.cilindro(0, 0, i == 0 ? 5 : 13, i == 0 ? 7.4 : 15.4, 12.6, 12.6, 0xd08840, 0xffcc58, (x, y, z) -> pizza(x, y));
            }
            obj();
            for (int i = 0; i < 4; i++) v.cilindro(154 + i * 9, 82, 44, 49, 3.4, 4, 0xf4ece0, new int[]{0xd83828, 0xfff0b0, 0x58a044, 0x6a4a5c}[i]);
            pon(196, 42, PI / 2, AMASA).personal();
            pon(250, 42, PI / 2, ATIENDE).personal();
            pon(216, 114, -PI / 2, PIDE).etapa(0).dura(5);
            pon(266, 114, -PI / 2, PIDE).etapa(0).dura(5);
            // menu
            cuelga(DER, 152, 82, 160, 62, 3, LATON, (u, w) -> {
                double x = u * 160, y = w * 62;
                if (x < 2 || x > 158 || y < 2 || y > 60) return LATON;
                if (rotulo("PIZZA", (x - 46) / 2.4, (y - 7) / 2.4)) return 0xffc860;
                String[] l = {"MARGARITA", "4 QUESOS", "PEPPERONI", "HONGOS", "VEGGIE", "TRUFA"};
                for (int i = 0; i < 6; i++) if (letra(l[i], (x - 12 - i % 2 * 76) / 1.6, (y - 31 - i / 2 * 9.4) / 1.6)) return i % 3 == 1 ? 0xffb8a0 : 0xfff8ec;
                return 0x17463a;
            });
            // repisa con botellas y plantas
            obj();
            caja(6, 148, 92, 20, 232, 95, 0x8a5430, 0xb87844);
            for (int i = 0; i < 7; i++) {
                double y = 156 + i * 11;
                int c = new int[]{0x2f7a58, 0xa83c34, 0xe8c070, 0x2f7a58, 0xd8e4e8, 0xa83c34, 0xe8c070}[i];
                v.cilindro(13, y, 95, 104, 3, 3, c, c);
                v.cilindro(13, y, 104, 109, 2.6, 1, c, 0xf4ece0);
            }
            // mesas de mantel a cuadros
            double[][] m = {{96, 182}, {222, 184}, {154, 268}};
            for (int i = 0; i < 3; i++) {
                double x = m[i][0], y = m[i][1];
                mesa(x, y, 25, 31, CREMA, 0x3c3a46);
                v.cilindro(0, 0, 26, 33, 26.4, 26, ROJO, CREMA, (a, b, z) -> {
                    int k = (((int) Math.floor(a * 5 + 20) & 1) + ((int) Math.floor(b * 5 + 20) & 1));
                    return Math.hypot(a, b) > .95 ? 0xfffaf2 : k == 0 ? 0xfffaf2 : k == 1 ? 0xf08a78 : ROJO;
                });
                obj(x, y, 33, 0, 1);
                v.cilindro(5, 5, 0, 1.4, 14, 14, LATON, 0xc08850);
                v.cilindro(5, 5, 1.4, 3.4, 12.6, 12.6, 0xd08840, 0xffcc58, (a, b, z) -> pizza(a, b));
                parte();
                v.cilindro(-11, 12, 0, 9, 2.4, 2.4, 0x2f7a58, 0x2f7a58);
                v.cilindro(-11, 12, 9, 14, 2, .9, 0x2f7a58, 0xf4ece0);
                silla(x - 41, y, 0, VERDE, 0x3c3a46);
                silla(x, y - 41, PI / 2, VERDE, 0x3c3a46);
                pon(x - 41, y, 0, 0, COME, x - 41, y + 31).dura(17);
                pon(x, y - 41, 0, PI / 2, COME, x + 31, y - 41).dura(17);
                colgante(x, y, 106, i == 1 ? COBRE : VERDE, 0xffc470, 130, DE_NOCHE);
            }
            // moto de reparto
            obj(286, 262, 0, PI * .62, 1.15);
            Autos.dibuja(this, Autos.SCOOTER, ROJO, 0);
            huella(262, 232, 312, 292, 40);
            planta(312, 118, 0, PALMA, 1.4, COBRE);
            planta(20, 148, 0, MONSTERA, 1.4, COBRE);
            planta(312, 314, 0, MONSTERA, 1.3, VERDE);
            for (int i = 0; i < 2; i++) foco(170 + i * 90, 60, 120, 0xffe0b0, 130, .6, DE_NOCHE);
            // focos colgados
            obj();
            v.brilla = true;
            for (int i = 0; i < 9; i++) {
                double u = (i + .5) / 9, x = 170 * u, y = 170 * (1 - u), z = 150 - 15 * 4 * u * (1 - u);
                v.bola(x, y, z, 2.6, 0xffe8a8);
                halo(x, y, z, 0xffd070, 14, .5, DE_NOCHE);
            }
            v.brilla = false;
            for (int i = 0; i < 18; i++) {
                double u = i / 18., w = (i + 1) / 18.;
                v.tubo(new double[]{170 * u, 170 * (1 - u), 153 - 60 * u * (1 - u)}, new double[]{170 * w, 170 * (1 - w), 153 - 60 * w * (1 - w)}, .5, .5, 0x2c2a36);
            }
        }

        private int pared(double a, double z) {
            if (z < 6) return 0x2c2a36;
            if (z < 50) return z > 47 ? LATON : ((z % 9 + 9) % 9 < 1 || ((a + ((int) (z / 9) & 1) * 9) % 18 + 18) % 18 < 1) ? 0x174c3c : ruido(Math.floor((a + ((int) (z / 9) & 1) * 9) / 18), z / 9) > 190 ? 0x2a7c62 : VERDE;
            return ladrillo(a, z, 0xf8ece0, 0xeedccc, 0xd8c4b4);
        }

        void mueve() {
            pulso = .7 + .18 * Math.sin(t * 5.3) + .12 * Math.sin(t * 11.1);
            obj();
            v.brilla = true;
            for (int i = 0; i < 7; i++) {
                double x = 54 + i * 5.4, a = 9 + 6 * Math.abs(Math.sin(t * (3 + i * .37) + i * 2));
                v.tubo(new double[]{x, 62.5, 40}, new double[]{x + Math.sin(t * 6 + i), 62.5, 40 + a}, 3.4, .5, i % 2 == 0 ? 0xffb030 : 0xff6a20);
                v.tubo(new double[]{x, 63.5, 40}, new double[]{x, 63.5, 40 + a * .5}, 1.8, .4, 0xfff0a0);
            }
            v.brilla = false;
        }

        void encima() {
            humo(70, 64, 74, 4, 46, 0xfff0e0, .35);
            double[][] m = {{96, 182}, {222, 184}, {154, 268}};
            for (double[] k : m) humo(k[0] + 5, k[1] + 5, 38, 3, 22, 0xffffff, .3);
        }
    }

    // ================================================================ cine

    /** CINE LUNA: azul de noche, dorado y terciopelo rojo; la pantalla alumbra la sala. */
    private static final class Cine extends Interior {
        private static final int ORO = 0xe8b448, ROJO = 0xb02840, AZUL = 0x26305c;

        Cine(long s) {
            super(330, 330, 166, s);
            cupo = 8;
            cielo = new int[]{0x3c4c8c, 0x8c6ca0, 0x0c1030, 0x3c2454};
            tierra = 0x3a3458;
            deDia = new double[]{.56, .5, .68};
            deNoche = new double[]{.48, .42, .62};
        }

        void uniforma(Persona p, Puesto u) {
            p.prenda = Persona.CHALECO;
            p.ropa = ROJO;
            p.ropa2 = 0xf6f0ee;
            p.sombrero = Persona.BOINA;
            p.tocado = ROJO;
        }

        void termina(Ser s, Puesto u) { s.cosa = u.que == PIDE ? Persona.PALOMITAS : 0; }

        void amuebla() {
            cuarto((x, y) -> {
                if (x < 46) return duela(x, y, 9, 0x7a4a34, 0x8a5840, 0x5a3424);
                double a = (x % 30) - 15, b = (y % 30) - 15, d = Math.hypot(a, b);
                if (y > 290 && y < 292 || y > 84 && y < 86) return ORO;
                return Math.abs(d - 9) < 1.2 ? 0xa03850 : d < 3 ? ORO : Math.abs(Math.abs(a) - Math.abs(b)) < 1 && d > 15 ? 0xa03850 : 0x7c2440;
            }, (a, z) -> {
                if (z < 34) return z > 31 ? ORO : ((int) (a / 7) & 1) == 0 ? 0x5a3424 : 0x6a4030;
                return pared(a, z);
            }, this::pared, ORO);
            obj();
            caja(0, 40, 0, 30, 320, 12, 0x5a3424, 0x8a5840);
            huella(0, 40, 30, 320, 12);
            // telon
            for (int l = 0; l < 2; l++) {
                obj();
                double y = l == 0 ? 34 : 296;
                caja(1, y, 12, 9, y + 28, 150, (x, b, z) -> z < .03 ? ORO : Math.sin(b * 28) > .2 ? 0xc83450 : Math.sin(b * 28) < -.6 ? 0x801c34 : ROJO);
            }
            obj();
            caja(1, 30, 142, 11, 328, 160, (x, b, z) -> z < .5 + .3 * Math.abs(Math.sin(b * 22)) - .3 ? -1 : z < .6 + .3 * Math.abs(Math.sin(b * 22)) - .3 ? ORO : Math.sin(b * 110) > 0 ? ROJO : 0xc83450);
            foco(50, 180, 86, 0xc4d4ff, 330, .85, PULSO);
            halo(4, 180, 86, 0xa8c0ff, 130, .16, PULSO);
            puerta(DER, 92, ORO, 0x6a4a78);
            obj();
            v.brilla = true;
            cuelga(DER, 74, 118, 36, 11, 3, 0x1c5c34, (u, w) -> letra("SALIDA", u * 25 - 1, w * 7 - 1) ? 0xffffff : 0x28a858);
            v.brilla = false;
            halo(92, 3, 123, 0x40e080, 26, .3, SIEMPRE);
            // carteles
            cuadro(DER, 134, 62, 36, 50, ORO, (u, w) -> {
                if (w > .76) return letra("ALIEN", u * 23 - 2, (w - .78) * 30) ? 0xb8f03c : 0x14182c;
                double x = (u - .5) * 1.3, y = w - .4;
                boolean ojo = Math.hypot((Math.abs(x) - .17) * 1.1, (y - .03 - Math.abs(x) * .25) * 1.9) < .12;
                return ojo ? 0x14182c : Math.hypot(x, y * (y > 0 ? .9 : 1.3)) < .34 ? 0x88d048 : ruido(u * 36, w * 40) > 246 ? 0xffffff : 0x2c2c64;
            });
            cuadro(DER, 288, 62, 36, 50, ORO, (u, w) -> {
                if (w > .76) return letra("AMOR", u * 19 - 2, (w - .78) * 30) ? 0xffffff : 0xa02848;
                double x = Math.abs(u - .5) * 1.5, y = w - .36;
                return Math.pow(x * x * 9 + y * y * 9 - .55, 3) < -x * x * y * y * y * 300 + .002 && x < .42 && y < .3 ? 0xff5a7c : 0xffc0b0;
            });
            // dulceria
            obj();
            caja(186, 32, 0, 282, 54, 40, (x, y, z) -> {
                if (y < .999) return 0x8a1c34;
                double a = x * 96, h = z * 40;
                if (h < 5 || h > 36) return ORO;
                if (h > 12 && h < 32 && a > 42 && a < 92) return ruido(a / 5, h / 7) > 60 && a % 5 > 1 && h % 7 > 2 ? new int[]{0xff6a8c, 0xffd050, 0x60c8f0, 0x88d858, 0xc080f0}[ruido(a / 5, h / 7) % 5] : 0x402038;
                return Math.sin(a * .55) > .1 ? 0xa82840 : 0x901c34;
            });
            parte();
            caja(184, 30, 40, 284, 57, 43, 0xe8dcc8, 0xfaf2e0);
            huella(184, 8, 284, 57, 43);
            obj();
            caja(190, 34, 43, 218, 52, 47, ROJO, ROJO);
            caja(190, 34, 78, 218, 52, 86, (x, y, z) -> letra("POP", x * 15 - 2, (1 - z) * 6) ? 0xffffff : ROJO);
            parte();
            v.brilla = true;
            caja(191, 35, 47, 217, 51, 78, (x, y, z) -> {
                if (x < .05 || x > .95 && y > .999 || x > .999 && (y < .08 || y > .92)) return ORO;
                double h = .55 + .12 * Math.sin(x * 9 + y * 7);
                return z > h ? Lienzo.mix(0xffe8a8, 0xfff8e0, z) : ruido(x * 12 + y * 7, z * 14) > 150 ? 0xfff6d8 : ruido(x * 12 + y * 7, z * 14) > 60 ? 0xffe494 : 0xe8b850;
            });
            v.brilla = false;
            foco(206, 66, 64, 0xffd080, 100, .7, SIEMPRE);
            halo(204, 44, 62, 0xffd080, 30, .3, SIEMPRE);
            obj();
            for (int i = 0; i < 3; i++) {
                v.cilindro(232 + i * 9, 40, 43, 53 + i % 2 * 2, 3.2, 4, i == 1 ? 0xf6f0ee : 0xd83848, 0xffffff);
            }
            caja(262, 36, 43, 278, 50, 54, 0x3a3c48, 0x50545f);
            pon(240, 15, PI / 2, ATIENDE).personal();
            pon(216, 80, -PI / 2, PIDE).etapa(0).dura(5);
            pon(258, 80, -PI / 2, PIDE).etapa(0).dura(5);
            // butacas
            for (int f = 0; f < 3; f++) for (int i = 0; i < 5; i++) {
                double x = 142 + f * 62, y = 118 + i * 34;
                obj(x, y, 0, PI, 1);
                caja(-12, -14, 0, 12, 14, 9, 0x2a2434);
                parte();
                caja(-12, -13, 8, 13, 13, 16, ROJO, 0xc83450);
                parte();
                caja(-17, -14, 8, -11, 14, 42, ROJO, 0xc83450);
                v.elipse(-14, 0, 42, 3.4, 13.5, 6, ROJO);
                parte();
                caja(-13, -17, 18, 9, -14, 22, 0x2a2434, 0x4a3c50);
                caja(-13, 14, 18, 9, 17, 22, 0x2a2434, 0x4a3c50);
                huella(x - 13, y - 17, x + 17, y + 17, 40);
                pon(x, y, 0, PI, PELI, x - 29, y).dura(38);
            }
            for (int i = 0; i < 6; i++) {
                halo(118 + i * 40, 312, 2, ORO, 9, .5, SIEMPRE);
                halo(118 + i * 40, 90, 2, ORO, 9, .4, SIEMPRE);
            }
            for (int i = 0; i < 2; i++) {          // arbotantes
                double x = i == 0 ? 124 : 180;
                obj(x, 2, 104, 0, 1);
                v.brilla = true;
                v.elipse(0, 2, 0, 5, 3, 9, 0xffe0a0);
                v.brilla = false;
                halo(x, 2, 106, 0xffb860, 30, .4, SIEMPRE);
                foco(x, 14, 106, 0xffb060, 80, .5, SIEMPRE);
            }
            planta(308, 84, 0, PALMA, 1.4, ORO);
        }

        private int pared(double a, double z) {
            if (z < 9) return ORO;
            if (z > 146 && z < 149) return ORO;
            double x = Math.abs((a % 40 + 40) % 40 - 20), y = (z % 36 + 36) % 36;
            return Math.abs(Math.hypot(x, y) - 19) < 1 || Math.abs(Math.hypot(x, y) - 13) < .9 || Math.abs(Math.hypot(x, y) - 7) < .8 ? 0x4a5490 : AZUL;
        }

        void mueve() {
            final int esc = (int) (t / 7) % 5;
            final double s = t % 7;
            pulso = (esc == 0 ? .55 : esc == 1 ? .7 : esc == 2 ? 1 : esc == 3 ? .85 : .75) * (.92 + .08 * Math.sin(t * 9)) * Interior.suave(0, .3, s);
            obj();
            v.brilla = true;
            v.plano = true;
            caja(2, 66, 36, 3, 292, 140, (x, y, z) -> {
                int u = (int) ((1 - y) * 113), w = (int) ((1 - z) * 52);
                if (u < 1 || u > 111 || w < 1 || w > 50) return 0x1c1830;
                return Lienzo.mix(0x080810, peli(esc, s, u, w), Interior.suave(0, .3, s) * (1 - Interior.suave(6.7, 7, s)));
            });
            v.plano = false;
            v.brilla = false;
        }

        /** Las peliculas de hoy, en 113 por 52 puntos. */
        private int peli(int esc, double s, int u, int w) {
            if (esc == 0) {        // la nave
                int e = (ruido((u + (int) (s * 14)) / 1., w) > 252) ? 0xffffff : (ruido((u + (int) (s * 5)) / 1., w + 90) > 252) ? 0x8890c0 : 0x0c1030;
                double px = 88 - s * 2, d = Math.hypot(u - px, w - 38);
                if (d < 17) e = ((u - w / 2) % 9 < 3) ? 0xe88c5c : 0xd0684c;
                double x = u - 18 - s * 7, y = w - 20 - 3 * Math.sin(s * 2);
                if (Math.hypot(x * .5, y * 1.6) < 6) e = y < -1 && x > -2 ? 0x90e0ff : 0xd8dce8;
                if (x < -10 && x > -18 - 3 * Math.sin(s * 30) && Math.abs(y) < 2) e = 0xffb040;
                return e;
            }
            if (esc == 1) {        // los enamorados bajo la luna
                int e = w < 38 ? Lienzo.mix(0x3c2c6c, 0xd87898, w / 38.) : 0x2c1c40;
                if (Math.hypot(u - 80, w - 15) < 10) e = 0xfff0c0;
                for (int i = 0; i < 2; i++) {
                    double x = 48 + i * 11 + (i == 0 ? 1 : -1) * Math.min(2, s), c = Math.hypot(u - x, w - 24);
                    if (c < 5 || Math.abs(u - x) < 5 && w > 28 && w < 42) e = 0x180c24;
                }
                double k = s - 3, hx = Math.abs(u - 53.5), hy = w - 14 + k * 2;
                if (k > 0 && hx < 5 && hy > hx * .2 - 3 && hy + hx < 5 && !(hx < 1 && hy < -1)) e = 0xff5070;
                return e;
            }
            if (esc == 2) {        // persecucion
                int e = w < 24 ? Lienzo.mix(0xffb060, 0xffe8a0, w / 24.) : w < 30 ? 0xd89850 : w > 38 && w < 41 && (u + (int) (s * 90)) % 24 < 14 ? 0xfff0c0 : 0x5c5468;
                if (w < 30 && w > 24 - ruido((u + (int) (s * 20)) / 14, 4) / 20 && w < 30) e = 0xb87040;
                for (int i = 0; i < 2; i++) {
                    double x = u - (i == 0 ? 70 + 6 * Math.sin(s * 1.5) : 26 + 9 * Math.sin(s * 1.1)), y = w - 36 - Math.round(Math.abs(Math.sin(s * 9 + i)));
                    if (Math.abs(x) < 12 && y > -4 && y < 2 || Math.abs(x + 1) < 7 && y > -9 && y <= -4) e = y < -4 && Math.abs(x + 1) < 5 ? 0xb8e8ff : i == 0 ? 0xe83c3c : 0x2c5cc8;
                    if (i == 1 && y < -9 && y > -12 && Math.abs(x + 1) < 3) e = (int) (s * 6) % 2 == 0 ? 0xff3040 : 0x40a0ff;
                    if (Math.hypot(Math.abs(x) - 7, y - 2) < 3) e = 0x1c1420;
                }
                return e;
            }
            if (esc == 3) {        // caricatura del gato
                int e = w > 40 ? 0x68c060 : 0x80d0f4;
                if (Math.hypot((u - 20 - s * 3) * .5, w - 9) < 5 || Math.hypot((u - 84 - s * 3) * .5, w - 14) < 4) e = 0xffffff;
                double sal = Math.abs(Math.sin(s * 3)) * 10, x = u - 20 - s * 9, y = w - 32 + sal;
                boolean c = Math.hypot(x, y) < 9 || Math.abs(Math.abs(x) - 6) < 2.6 && y < -6 && y > -13 + Math.abs(Math.abs(x) - 6) || Math.hypot(x * .8, y - 9) < 6;
                if (c) e = Math.abs(Math.abs(x) - 3) < 1.3 && Math.abs(y + 1) < 2 ? 0x201018 : Math.abs(y - 3) < 1 && Math.abs(x) < 2 ? 0xff7a90 : 0xf09840;
                if (Math.hypot(u - 34 - s * 9, w - 40) < 2.6) e = 0xe83c5c;
                return e;
            }
            int e = Lienzo.mix(0x5c2c6c, 0xf08858, w / 52.);      // el monstruo en la ciudad
            double x = u - 62 + 5 * Math.sin(s), y = w - 24 + Math.abs(Math.sin(s * 2));
            if (Math.hypot(x * .9, y * .7) < 15 || Math.abs(x) < 15 - y * .05 && y > 8 || y < -12 && y > -22 && Math.abs(Math.abs(x) - 8) < 2) e = 0x3c9c70;
            if (Math.hypot(Math.abs(x) - 5, y + 6) < 2.6) e = 0xffe840;
            if (Math.abs(x) < 7 && y > 0 && y < 4) e = ((int) x & 1) == 0 ? 0xffffff : 0x701c2c;
            if (w > 34 - ruido(u / 9, 2) / 16) e = u % 9 > 1 && (u % 3 == 0 && w % 4 < 2) ? 0xffe080 : 0x2c1c3c;
            return e;
        }
    }

    // ================================================================ boutique

    /** VELVET: rosa palo, terrazo y latas doradas; se prueban ropa y salen cambiados. */
    private static final class Boutique extends Interior {
        private static final int ROSA = 0xf8c8c8, ORO = 0xd8a848, CREMA = 0xfcf0e4, MENTA = 0xa8dcc8;
        private final double[] cortina = {0, 0};

        Boutique(long s) {
            super(330, 330, 158, s);
            cupo = 5;
            cielo = new int[]{0xfcd0dc, 0xfff0e8, 0x2c1c4c, 0x8c5080};
            tierra = 0xd8a090;
            deDia = new double[]{.97, .93, .94};
            deNoche = new double[]{.62, .55, .62};
        }

        void uniforma(Persona p, Puesto u) {
            p.mujer = true;
            p.pelo = Persona.CHONGO;
            p.prenda = Persona.VESTIDO;
            p.ropa = 0x26262e;
            p.ropa2 = ORO;
            p.sombrero = 0;
            p.lentes = true;
            p.armazon = 0xc83c44;
        }

        int etapa(Ser s) { return s != mio && s.pasos > 0 && s.pasos >= s.cuantos - 1 ? 2 : 1; }

        void termina(Ser s, Puesto u) { if (u.que == PIDE) s.cosa = Persona.BOLSA; else if (s == mio) s.cosa = 0; }

        private void estrena(Persona p) {
            p.falda = p.delantal = p.playera = -1;
            p.prenda = p.mujer ? uno(10, 10, 7, 3, 8, 5) : uno(1, 2, 3, 5, 6, 7, 8, 9);
            p.ropa = uno(TELA);
            p.ropa2 = uno(0xf6f0ee, 0x26262e, 0xffc840, 0xff9ab8);
            p.abajo = p.mujer ? uno(0, 2, 3) : uno(0, 0, 1, 5);
            p.pantalon = uno(0x34508c, 0x26262e, 0xd8c0a0, 0xc83c44, 0x2f8f6a);
            p.zapato = uno(TELA);
        }

        private int suelo(double x, double y) {
            if (x % 82 < 1 || y % 82 < 1) return 0xe0ccc0;
            int k = ruido(x / 3.2, y / 2.4), m = ruido(x / 2.1 + 90, y / 3);
            return k > 246 ? 0xe89890 : m > 247 ? 0x8cc0b0 : k < 8 ? 0xd0a050 : m < 7 ? 0x9a8c9c : 0xf6ece4;
        }

        void amuebla() {
            espejo(196, 264, 9, 118);
            cuarto(this::suelo, this::pared, this::pared, 0xf0d8c8);
            marcos(ORO, this::suelo, ROSA);
            neon(DER, 104, 126, 3.7, "VELVET", 0xff6a98, SIEMPRE);
            puerta(DER, 300, CREMA, 0xa88c9c);
            ventana(IZQ, 172, 46, 54, 82, CREMA, 1);
            // probadores
            for (int i = 0; i < 3; i++) mueble(0, 18 + i * 66, 0, 52, 22 + i * 66, 118, MENTA, CREMA);
            obj();
            caja(49, 18, 112, 53, 154, 118, ORO, ORO);
            for (int i = 0; i < 2; i++) {
                huella(0, 22 + i * 66, 50, 84 + i * 66, 20);
                pon(25, 53 + i * 66, 0, 0, PROBADOR, 78, 53 + i * 66).dura(6);
            }
            // repisas con bolsas, gorras y zapatos
            for (int f = 0; f < 3; f++) {
                obj();
                caja(92, 0, 30 + f * 30, 184, 18, 32.5 + f * 30, CREMA, 0xffffff);
                for (int i = 0; i < 6; i++) {
                    if (i % 2 == 0) parte();
                    double x = 101 + i * 15, z = 32.5 + f * 30;
                    int c = new int[]{0xe86a7c, 0x58a8c8, 0xf0c048, 0x7c68c8, 0x50b088, 0x3a3444, 0xf09058}[(i * 3 + f * 2) % 7];
                    if (f == 0) {
                        for (int l = 0; l < 2; l++) {
                            v.elipse(x - 2.6 + l * 5.2, 11, z + 2.4, 2.1, 5, 2.4, c);
                            v.elipse(x - 2.6 + l * 5.2, 7.5, z + 4.5, 2, 2.4, 2.6, c);
                        }
                    } else if (f == 1) {
                        caja(x - 5, 5, z, x + 5, 12, z + 10, c, Interior.claro(c, .2));
                        v.tubo(new double[]{x - 3, 8, z + 10}, new double[]{x, 8, z + 15}, .8, .8, ORO);
                        v.tubo(new double[]{x + 3, 8, z + 10}, new double[]{x, 8, z + 15}, .8, .8, ORO);
                    } else {
                        v.cilindro(x, 9, z, z + 1.4, 7, 7, c, Interior.claro(c, .1));
                        v.elipse(x, 9, z + 2, 4.6, 4.6, 5, c);
                    }
                }
            }
            huella(92, 0, 184, 18, 30);
            pon(122, 46, -PI / 2, MIRA).dura(8);
            pon(160, 46, -PI / 2, MIRA).dura(8);
            pon(230, 48, -PI / 2, ESPEJO).dura(11);
            // percheros
            perchero(126, 122, 214, true, 0);
            perchero(206, 190, 284, false, 3);
            pon(96, 146, 0, MIRA).dura(9);
            pon(96, 190, 0, MIRA).dura(9);
            pon(222, 162, PI / 2, MIRA).dura(9);
            pon(262, 162, PI / 2, MIRA).dura(9);
            // caja
            obj();
            caja(46, 236, 0, 72, 312, 40, (x, y, z) -> x < .999 ? CREMA : ((int) (y * 9) & 1) == 0 ? 0xf0a8b0 : ROSA);
            parte();
            caja(43, 233, 40, 75, 315, 43, 0xffffff, 0xffffff);
            huella(8, 233, 75, 315, 43);
            obj();
            caja(52, 246, 43, 66, 262, 53, 0xf0e8e0, ORO);
            caja(54, 290, 43, 64, 304, 45, 0xe86a7c, 0xf08c98);
            caja(55, 291, 45, 63, 303, 47, 0x58a8c8, 0x78c0dc);
            pon(24, 274, 0, ATIENDE).personal();
            pon(100, 274, PI, PIDE).etapa(2).dura(5);
            // taburete
            obj(170, 262, 0, 0, 1);
            v.cilindro(0, 0, 0, 4, 20, 20, ORO, ORO);
            v.cilindro(0, 0, 4, 16, 25, 26, 0xe88c98, 0xf4a8b0);
            huella(148, 240, 192, 284, 16);
            pon(170, 262, 0, PI / 4, SIENTA, 204, 296).dura(12);
            // maniquies
            obj(286, 276, 0, 0, 1);
            v.cilindro(0, 0, 0, 6, 36, 36, ORO, 0xfff6ee);
            huella(252, 242, 320, 310, 30);
            for (int i = 0; i < 2; i++) {
                Persona p = new Persona();
                p.reposo();
                p.piel = 0;
                p.pelo = Persona.PELON;
                p.cerrados = true;
                p.mujer = i == 0;
                p.prenda = i == 0 ? Persona.VESTIDO : Persona.SACO;
                p.ropa = i == 0 ? 0xe8485c : 0x2c5c8c;
                p.ropa2 = i == 0 ? 0xffd0c8 : 0xf6f0ee;
                p.pantalon = 0x26262e;
                p.zapato = i == 0 ? 0xe8485c : 0x5a3424;
                p.calzado = 3;
                p.sombrero = i == 0 ? Persona.PESCADOR : 0;
                p.tocado = CREMA;
                p.manos[1] = new double[]{0, 12, 25};
                obj(i == 0 ? 300 : 276, i == 0 ? 260 : 290, 6, i == 0 ? .4 : 1.2, 1.35);
                p.dibuja(v, 16 * grupo());
            }
            planta(312, 214, 0, MONSTERA, 1.5, ROSA);
            planta(20, 212, 0, PALMA, 1.3, ORO);
            for (int i = 0; i < 3; i++) colgante(80 + i * 80, 100 + (i == 1 ? 130 : 20), 124, ORO, 0xffd8b0, 190, DE_NOCHE);
            for (int i = 0; i < 2; i++) foco(140 + i * 90, 30, 130, 0xffe8d8, 130, .5, DE_NOCHE);
        }

        private void perchero(double a, double b0, double b1, boolean enY, int empieza) {
            obj();
            for (int l = 0; l < 2; l++) {
                double k = l == 0 ? b0 : b1;
                double[] p = enY ? new double[]{a, k, 1} : new double[]{k, a, 1}, q = {p[0], p[1], 64};
                v.tubo(p, q, 1.4, 1.4, ORO);
                caja(p[0] - (enY ? 12 : 1.5), p[1] - (enY ? 1.5 : 12), 0, p[0] + (enY ? 12 : 1.5), p[1] + (enY ? 1.5 : 12), 2, ORO);
            }
            v.tubo(enY ? new double[]{a, b0, 64} : new double[]{b0, a, 64}, enY ? new double[]{a, b1, 64} : new double[]{b1, a, 64}, 1.4, 1.4, ORO);
            int i = empieza;
            for (double k = b0 + 7; k < b1 - 4; k += 6.4, i++) {
                if ((i - empieza) % 8 == 0) obj();
                else parte();
                int c = new int[]{0xe86a7c, 0xf6f0ee, 0x58a8c8, 0xf0c048, 0x7c68c8, 0x50b088, 0x3a3444, 0xf09058, 0x34508c}[(i * 4) % 9];
                double h = 24 + i * 5 % 9;
                if (enY) {
                    caja(a - 9, k, h + 10, a + 9, k + 3.4, 60, c, Interior.claro(c, .2));
                    caja(a + 9, k, 40, a + 13, k + 3.4, 58, Interior.oscuro(c, .08));
                } else {
                    caja(k, a - 9, h + 10, k + 3.4, a + 9, 60, c, Interior.claro(c, .2));
                    caja(k, a + 9, 40, k + 3.4, a + 13, 58, Interior.oscuro(c, .08));
                }
            }
            if (enY) huella(a - 11, b0, a + 11, b1, 40);
            else huella(b0, a - 11, b1, a + 11, 40);
        }

        private int pared(double a, double z) {
            if (z < 9) return CREMA;
            double x = (a % 54 + 54) % 54 - 27;
            boolean arco = z < 92 ? Math.abs(x) < 21 : Math.hypot(x, z - 92) < 21;
            boolean filo = z < 92 ? Math.abs(Math.abs(x) - 21) < .8 : Math.abs(Math.hypot(x, z - 92) - 21) < .8;
            return filo ? 0xe8b0a8 : arco ? 0xfad8d4 : ROSA;
        }

        void mueve() {
            int i = 0;
            for (Puesto u : puestos) if (u.que == PROBADOR) {
                boolean usa = u.quien != null && u.quien.via == null;
                if (usa && u.quien.oculto && !u.quien.cambiado) {
                    u.quien.cambiado = true;
                    estrena(u.quien.p);
                }
                double meta = usa && t - u.quien.desde > .35 && u.quien.hasta - t > .5 ? 1 : 0;
                cortina[i] += Math.max(-.16, Math.min(.16, meta - cortina[i]));
                final double y0 = 22 + i * 66, w = 16 + 46 * cortina[i], mece = usa && u.quien.oculto ? Math.sin(t * 9) * .9 : 0;
                obj();
                caja(50, y0, 6, 52, y0 + w, 112, (x, y, z) -> {
                    double k = Math.sin(y * w * .62 + mece * (1 - z));
                    return k > .35 ? 0xf08ca0 : k < -.55 ? 0xc05c78 : 0xe07890;
                });
                i++;
            }
        }
    }

    // ================================================================ barberia

    /** BARBER CLUB: verde botella, madera, laton y piso de ajedrez. */
    private static final class Barberia extends Interior {
        private static final int VERDE = 0x1f4a40, MADERA = 0x8a5430, LATON = 0xd8a848, CREMA = 0xf0e4cc;

        Barberia(long s) {
            super(330, 330, 158, s);
            cupo = 5;
            cielo = new int[]{0xa8ccc0, 0xf0e8cc, 0x0e2028, 0x3c4c48};
            tierra = 0x5a4030;
            deDia = new double[]{.93, .9, .86};
            deNoche = new double[]{.54, .48, .46};
        }

        void viste(Persona p) {
            alguien(p);
            p.sombrero = 0;
            if (!p.mujer && r.nextInt(3) > 0) p.pelo = uno(Persona.AFRO, Persona.MELENA, Persona.RIZADO, Persona.MULLET, Persona.LARGO);
        }

        void uniforma(Persona p, Puesto u) {
            int i = u.x < 100 ? 0 : u.x < 200 ? 1 : 2;
            p.mujer = i == 1;
            p.pelo = i == 0 ? Persona.PELON : i == 1 ? Persona.MOHICANO : Persona.COPETE;
            p.tinte = i == 1 ? 0xf06ea8 : 0x4a2c20;
            p.barba = i == 0 ? 2 : i == 1 ? 0 : 3;
            p.prenda = Persona.SENCILLA;
            p.ropa = CREMA;
            p.playera = CREMA;
            p.delantal = i == 1 ? 0xc83c44 : VERDE;
            p.sombrero = 0;
            p.cuerpo = i == 0 ? Persona.FUERTE : 0;
        }

        void termina(Ser s, Puesto u) {
            if (u.que != CORTADO || s == mio) return;
            s.p.pelo = s.p.mujer ? uno(16, 10, 15, 3, 17) : uno(1, 8, 9, 14, 0);
            if (r.nextInt(3) == 0) s.p.tinte = uno(TINTE);
            s.cuantos = Math.min(s.cuantos, 2);
        }

        private int suelo(double x, double y) {
            int i = (int) Math.floor(x / 20.6), j = (int) Math.floor(y / 20.6), k = ruido(x / 2, y / 5);
            return (i + j & 1) == 0 ? k > 240 ? 0xe0d4c0 : 0xf0e6d4 : k > 240 ? 0x3c4440 : 0x2c3432;
        }

        void amuebla() {
            for (int i = 0; i < 3; i++) espejo(46 + i * 82, 104 + i * 82, 48, 116);
            cuarto(this::suelo, this::pared, this::pared, MADERA);
            marcos(LATON, this::suelo, 0xd8ccb0);
            neon(DER, 66, 126, 2.9, "BARBER CLUB", 0xffb04c, SIEMPRE);
            puerta(IZQ, 124, MADERA, 0x4a5450);
            ventana(IZQ, 178, 60, 104, 62, MADERA, 3);
            // repisa con frascos
            obj();
            caja(38, 0, 38, 276, 13, 42, MADERA, 0xa86c40);
            for (int i = 0; i < 4; i++) caja(42 + i * 75, 0, 8, 48 + i * 75, 10, 38, oscuro(MADERA, .2));
            for (int i = 0; i < 3; i++) botes(52 + i * 82, 7, 42, 98 + i * 82, 7.5, 2.3, 8, 0x58a8c8, 0x50b088, 0xe86a4c, 0xf6f0ee, LATON);
            huella(38, 0, 276, 13, 40);
            // sillones de barbero
            for (int i = 0; i < 3; i++) {
                double x = 75 + i * 82, y = 84;
                int c = 0xb02c34;
                obj(x, y, 0, PI / 2, 1);
                v.cilindro(0, 0, 0, 3, 15, 14, 0x9a9ca8, 0xc8ccd8);
                v.cilindro(0, 0, 3, 14, 4, 4, 0xc8ccd8, 0xc8ccd8);
                parte();
                caja(-14, -14, 14, 15, 14, 22, c, 0xd04848);
                parte();
                caja(-18, -13, 16, -12, 13, 48, c, 0xd04848);
                caja(-17, -7, 48, -13, 7, 56, c, 0xd04848);
                parte();
                for (int l = -1; l <= 1; l += 2) caja(-10, l * 16 - 2.5, 26, 12, l * 16 + 2.5, 30, 0x2a2430, 0x3c3444);
                for (int l = -1; l <= 1; l += 2) caja(6, l * 16 - 1, 14, 9, l * 16 + 1, 26, 0xc8ccd8);
                caja(18, -10, 4, 26, 10, 7, 0xc8ccd8, 0x9a9ca8);
                huella(x - 17, y - 18, x + 17, y + 26, 30);
                pon(x, y, 7, PI / 2, CORTADO, x, 124).dura(20);
                pon(x, 46, PI / 2, CORTA).personal();
                // pelitos en el piso
                obj();
                for (int k = 0; k < 9; k++) v.elipse(x - 22 + k * 29 % 46, 112 + k * 13 % 17, .6, 2.6, 1.4, .8, new int[]{0x3a2a24, 0x7a4a2a, 0xb8743c}[k % 3]);
            }
            huella(40, 30, 276, 60, 0);
            // sala de espera
            sillon(6, 172, 46, 288, true, 0x7a4a2c);
            for (int i = 0; i < 3; i++) pon(28, 196 + i * 34, 0, 0, i == 1 ? SIENTA : REVISTA, 62, 196 + i * 34).etapa(0).dura(8);
            tapete(54, 176, 130, 290, (x, y) -> {
                double a = Math.abs(x - .5), b = Math.abs(y - .5);
                return a > .46 || b > .47 ? LATON : a > .38 || b > .42 ? 0x7c2430 : Math.abs((a * 7 + b * 9) % 1 - .5) < .14 ? LATON : 0xa03440;
            });
            mesa(98, 232, 17, 19, MADERA, LATON);
            obj(98, 232, 19, .5, 1);
            caja(-9, -4, 0, 2, 9, 1.4, 0x58a8c8, 0x78c0dc);
            caja(-2, -9, 1.4, 9, 2, 2.8, 0xe86a4c, 0xf0886c);
            // mostrador con caja y radio
            obj();
            caja(222, 226, 0, 300, 252, 40, MADERA, 0xa86c40);
            for (int i = 0; i < 4; i++) caja(226 + i * 18.5, 252, 5, 241 + i * 18.5, 253.2, 35, 0x9a6038);
            parte();
            caja(219, 223, 40, 303, 256, 43.5, LATON, 0x3c6a5c);
            huella(219, 223, 303, 256, 43);
            obj();
            caja(230, 232, 43, 250, 246, 56, LATON, 0xe8c070);
            caja(232, 246, 45, 248, 247, 50, 0x3a3444);
            obj();
            caja(268, 232, 43, 292, 244, 57, 0xb02c34, 0xd04848);
            for (int i = 0; i < 2; i++) v.elipse(274 + i * 12, 244, 50, 4.2, 1.2, 4.2, 0xf0e4cc);
            pon(246, 200, PI / 2, CELULAR).dura(7);
            pon(190, 262, -PI / 4, PLATICA).dura(8);
            // perchero con sombreros y bigote colgado
            obj(306, 24, 0, 0, 1);
            v.cilindro(0, 0, 0, 3, 11, 9, MADERA, MADERA);
            v.cilindro(0, 0, 3, 88, 1.8, 1.5, MADERA, MADERA);
            parte();
            for (int i = 0; i < 3; i++) {
                double a = i * 2.1, c = Math.cos(a) * 9, s = Math.sin(a) * 9;
                v.cilindro(c, s, 74 - i * 4, 76 - i * 4, 8, 8, new int[]{0x3a3444, 0xb08858, 0x6a3030}[i], new int[]{0x3a3444, 0xb08858, 0x6a3030}[i]);
                v.elipse(c, s, 77 - i * 4, 5, 5, 6, new int[]{0x3a3444, 0xb08858, 0x6a3030}[i]);
            }
            huella(296, 14, 316, 34, 60);
            cuadro(IZQ, 30, 72, 54, 46, LATON, (u, w) -> {
                double x = Math.abs(u - .5) * 54, y = (w - .5) * 46;
                boolean b = y > -6 + x * .25 - (x > 13 ? (x - 13) * 1.3 : 0) && y < 6 - Math.pow(Math.max(0, x - 5) / 6, 2) * 2 - (x > 12 ? (x - 12) * .5 : 0) && x < 22 && x > .6;
                return b ? 0x3a2418 : 0xf0e4cc;
            });
            planta(22, 312, 0, PALMA, 1.3, LATON);
            planta(304, 300, 0, HELECHO, 1.5, VERDE);
            for (int i = 0; i < 3; i++) colgante(75 + i * 82, 96, 122, LATON, 0xffc878, 130, DE_NOCHE);
            foco(90, 230, 120, 0xffb868, 170, .6, DE_NOCHE);
            foco(250, 250, 120, 0xffb868, 130, .5, DE_NOCHE);
        }

        private int pared(double a, double z) {
            if (z < 8) return 0x5a3420;
            double k = (a % 27 + 27) % 27;
            if (z < 44) return k < 1 || k > 3 && k < 4 || k > 24 && k < 25 || z > 40 || z < 13 && z > 12 ? 0x6a3e24 : MADERA;
            if (z < 46) return LATON;
            double x = Math.abs((a % 22 + 22) % 22 - 11), y = Math.abs(z % 22 - 11);
            return x + y < 2.2 ? LATON : Math.abs(x + y - 11) < .7 ? 0x2c5c50 : VERDE;
        }

        void mueve() {
            // el poste que da vueltas
            obj();
            v.cilindro(8, 164, 62, 68, 6, 6, LATON, LATON);
            v.cilindro(8, 164, 100, 106, 6, 3, LATON, LATON);
            parte();
            v.brilla = true;
            caja(4, 160, 68, 12, 168, 100, (x, y, z) -> {
                double k = ((z * 2.4 + (x > .999 ? y : 1 + x) * .5 - t * .5) % 1 + 1) % 1;
                int c = k < .28 ? 0xe03c44 : k > .5 && k < .78 ? 0x3c6cd0 : 0xfaf6f0;
                return x > .999 ? oscuro(c, .15) : c;
            });
            v.brilla = false;
            pulso = 0;
        }

        void encima() { notas(280, 238, 60, LATON); }
    }

    // ================================================================ parque

    /** PARQUE LAS RANAS: lago con patos y ranas, columpios, nieves y luciernagas en la noche. */
    private static final class Parque extends Interior {
        private final Ser corre = new Ser();

        Parque(long s) {
            super(330, 330, 0, s);
            cupo = 5;
            cielo = new int[]{0x78c4f0, 0xd8f0f4, 0x101a40, 0x2c4868};
            tierra = 0x8a5a38;
            deDia = new double[]{1.08, 1.04, .98};
            deNoche = new double[]{.42, .46, .7};
            alguien(corre.p);
            corre.p.prenda = Persona.TIRANTES;
            corre.p.abajo = Persona.SHORT;
            corre.p.ropa = 0xffc840;
            corre.p.pantalon = 0x26262e;
            corre.p.sombrero = Persona.CACHUCHA;
        }

        void uniforma(Persona p, Puesto u) {
            p.prenda = Persona.RAYAS;
            p.ropa = 0xff9ab8;
            p.ropa2 = 0xf6f0ee;
            p.sombrero = Persona.BOINA;
            p.tocado = 0xf6f0ee;
        }

        int canto(double a, double z, boolean x) {
            if (z > -4 - 1.6 * Math.sin(a * .7) - Math.sin(a * .31)) return x ? 0x4c8c3c : 0x62a848;
            int c = ruido(a / 5, z / 3) > 225 ? 0xb89878 : ruido(a / 3, z) > 235 ? 0x6a4028 : tierra;
            return oscuro(c, x ? .3 : .08);
        }

        int fondo(int x, int y) {
            int c = super.fondo(x, y);
            double l = 268 + Math.abs(x - 240) * .16 + 5 * Math.sin(x * .05);
            int al = 196 + ruido(x / 26, 3) * 46 / 255;
            if (y > al && y < 420) c = Lienzo.mix((x % 7 < 3 && (y - al) % 9 > 4) ? 0xd0e8f0 : 0xa8cce0, (x % 7 < 3 && (y - al) % 9 > 4 && ruido(x / 7, y / 9) > 110) ? 0xffd888 : 0x1c2c58, noche);
            double copa = l - 9 * Math.abs(Math.sin(x * .085)) - 5 * Math.abs(Math.sin(x * .19));
            if (y > copa) c = Lienzo.mix(y < copa + 7 ? 0x8cc870 : Lienzo.mix(0x6cac5c, 0xa8d88c, paso(Math.min(1, (y - copa) / 260), x, y)), y < copa + 7 ? 0x28505a : Lienzo.mix(0x1c3c44, 0x1e4a48, paso(Math.min(1, (y - copa) / 260), x, y)), noche);
            return c;
        }

        private static double lago(double x, double y) {
            double a = (x - 226) / 76, b = (y - 92) / 52;
            return a * a + b * b + .12 * Math.sin(Volumen.angulo(b, a) * 3 + 1);
        }

        private static double camino(double x, double y) {
            return Math.min(Math.abs(y - 178 - 14 * Math.sin(x * .021)), x > 110 && x < 190 && y > 170 ? Math.abs(x - 150 - 12 * Math.sin(y * .03)) : 99);
        }

        void amuebla() {
            cuarto((x, y) -> {
                double l = lago(x, y), c = camino(x, y);
                if (l < 1) return l > .9 ? 0xbcecf0 : l > .78 ? 0x6cc8e0 : Math.sin(x * .2 + y * .5) > .93 ? 0xa0e0f0 : l < .4 ? 0x3c98c8 : 0x4cb0d8;
                if (l < 1.18) return ruido(x / 3, y / 3) > 120 ? 0xd8c8a0 : 0xc8b488;
                if (c < 15) return c > 13.4 ? 0xb89868 : ruido(x / 3.5, y / 2.5) > 232 ? 0xc8a878 : 0xe0c490;
                int k = ruido(x / 2, y / 2);
                int p = ((int) (x / 20) + (int) (y / 20) & 1) == 0 ? 0x78bc50 : 0x70b44a;
                return k > 250 ? 0xfff0a0 : k > 246 ? 0xffb0d0 : k < 22 ? 0x8ccc60 : k < 40 ? 0x60a040 : p;
            }, (a, z) -> 0, (a, z) -> 0, 0x62a848);
            for (int i = 0; i < 7; i++) {
                double a = i * .9;
                estorba(226 + 54 * Math.cos(a) - 24, 92 + 36 * Math.sin(a) - 18, 226 + 54 * Math.cos(a) + 24, 92 + 36 * Math.sin(a) + 18);
            }
            estorba(190, 60, 262, 124);
            // nenufares
            for (int i = 0; i < 5; i++) {
                double x = 190 + i * 41 % 80, y = 74 + i * 23 % 44;
                obj(x, y, 0, i, 1);
                v.cilindro(0, 0, 0, .8, 7, 7, 0x4c9c50, 0x64b45c, (a, b, c) -> b > 0 && Math.abs(a) < b * .4 ? 0x4cb0d8 : Math.hypot(a, b) > .85 ? 0x4c9c50 : 0x64b45c);
                if (i % 2 == 0) for (int k = 0; k < 5; k++) v.elipse(-2 + 2.2 * Math.cos(k * 1.256), 2.2 * Math.sin(k * 1.256), 2.6, 1.6, 1.6, 2, 0xffa8cc);
            }
            // juncos
            for (int i = 0; i < 8; i++) {
                if (i % 4 == 0) obj();
                double x = 146 + i * 13 % 27, y = 52 + i * 9 % 26;
                v.tubo(new double[]{x, y, 0}, new double[]{x + 1, y, 20 + i * 5 % 11}, .9, .7, 0x5ca048);
                v.elipse(x + 1, y, 22 + i * 5 % 11, 1.5, 1.5, 4, 0x8a5430);
            }
            // arboles y setos
            arbol(28, 30, 1.5, 0x4ca048, -1);
            arbol(92, 24, 1.25, 0x68b048, 0xff6a5a);
            arbol(308, 26, 1.35, 0xf08cb0, 0xffe0ec);
            arbol(24, 110, 1.15, 0x58a850, 0xffb040);
            arbol(312, 300, 1.05, 0x4ca048, -1);
            // entrada de ramas
            obj();
            for (int i = 0; i < 22; i++) {
                double a = PI * (i / 21.);
                if (i % 11 == 0 && i > 0) obj();
                v.bola(6, 178 + 30 * Math.cos(a), 66 + 34 * Math.sin(a), 8.5, i % 3 == 0 ? 0x68b850 : 0x4c9c48);
                if (i % 4 == 0) v.bola(12, 178 + 30 * Math.cos(a), 68 + 34 * Math.sin(a), 2.6, 0xff88b8);
            }
            for (int l = -1; l <= 1; l += 2) {
                obj();
                for (int i = 0; i < 7; i++) v.bola(6, 178 + l * 31, 4 + i * 10, 8.5, i % 2 == 0 ? 0x4c9c48 : 0x58a850);
                huella(0, 178 + l * 31 - 7, 12, 178 + l * 31 + 7, 40);
            }
            entra[0] = 24;
            entra[1] = sale[1] = 178;
            sale[0] = -2;
            // banca junto al lago
            for (int b = 0; b < 2; b++) {
                double x = b == 0 ? 92 : 262, y = b == 0 ? 78 : 214;
                obj();
                for (int i = 0; i < 2; i++) caja(x - 26 + i * 48, y - 10, 0, x - 22 + i * 48, y + 10, 14, 0x3a3c48);
                parte();
                for (int i = 0; i < 3; i++) caja(x - 30, y - 10 + i * 8, 14, x + 30, y - 4 + i * 8, 16.5, 0xb87840, 0xd09050);
                parte();
                for (int i = 0; i < 3; i++) caja(x - 30, y - 13, 20 + i * 8, x + 30, y - 11, 26 + i * 8, 0xb87840, 0xd09050);
                huella(x - 30, y - 13, x + 30, y + 13, 20);
                pon(x - 14, y, 0, PI / 2, b == 0 ? REVISTA : SIENTA, x - 14, y + 30).dura(13);
                pon(x + 14, y, 0, PI / 2, b == 0 ? SIENTA : TELE, x + 14, y + 30).dura(13);
            }
            pon(150, 128, -.6, PATOS).dura(10);
            pon(238, 156, -PI / 2 + .1, PATOS).dura(10);
            // columpios
            obj();
            for (int l = 0; l < 2; l++) for (int k = -1; k <= 1; k += 2) v.tubo(new double[]{46 + k * 18, 212 + l * 92, 0}, new double[]{46, 212 + l * 92, 98}, 2.2, 2.2, k < 0 ? 0xe84c4c : 0xe84c4c);
            v.tubo(new double[]{46, 210, 98}, new double[]{46, 306, 98}, 2.4, 2.4, 0xffc840);
            huella(26, 206, 66, 218, 30);
            huella(26, 298, 66, 310, 30);
            estorba(36, 226, 56, 290);
            pon(46, 238, 4, 0, COLUMPIO, 84, 238).dura(15);
            pon(46, 278, 4, 0, COLUMPIO, 84, 278).dura(15);
            // carrito de nieves
            obj();
            caja(204, 268, 8, 252, 292, 38, (x, y, z) -> {
                if (y > .999 && z > .25 && z < .85) return letra("HELADO", x * 27 - 2, (.82 - z) * 11) ? 0xe84c7c : 0xfff4ec;
                return z > .999 ? 0xf6f0ee : ((int) ((y > .999 ? x * 8 : y * 4)) & 1) == 0 ? 0xffb0cc : 0xfff4ec;
            });
            parte();
            for (int i = 0; i < 2; i++) v.elipse(214 + i * 28, 293, 8, 8, 2, 8, 0x3a3c48, (x, y, z) -> Math.hypot(x, z) > .7 ? 0x3a3c48 : 0xffc840);
            for (int i = 0; i < 3; i++) v.cilindro(214 + i * 14, 280, 38, 41, 5, 5, 0xc8ccd8, new int[]{0xff9ab8, 0xfff0c8, 0xa06848}[i]);
            parte();
            v.cilindro(228, 272, 38, 92, 1.3, 1.3, 0xf6f0ee, 0xf6f0ee);
            v.cilindro(228, 272, 90, 106, 36, 2, 0xe84c7c, 0xffffff);
            huella(204, 240, 252, 294, 40);
            obj(228, 272, 90, 0, 1);
            v.elipse(0, 0, 1, 37, 37, 15, 0xe84c7c, (x, y, z) -> z < .02 ? -1 : ((int) ((Volumen.angulo(y, x) + PI) / PI * 5) & 1) == 0 ? 0xff7aa4 : 0xfff8f4);
            pon(228, 252, PI / 2, ATIENDE).personal();
            pon(276, 282, PI * .9, PIDE).etapa(0).dura(4);
            pon(188, 296, -.5, NIEVE).dura(9);
            pon(290, 250, PI * .7, NIEVE).dura(9);
            pon(124, 236, .8, PERRO).soloMio().dura(9);
            pon(104, 300, -.6, PLATICA).dura(9);
            pon(132, 282, PI * .8, PLATICA).dura(9);
            farol(116, 150, 84, 0x2a3a40);
            farol(196, 214, 84, 0x2a3a40);
            farol(300, 150, 84, 0x2a3a40);
            for (int i = 0; i < 12; i++) {
                double x = i < 6 ? 128 + i * 9 : 290 + i * 7 % 30, y = i < 6 ? 12 + i * 5 % 12 : 88 + i * 17 % 50;
                obj(x, y, 0, 0, 1);
                v.tubo(new double[]{0, 0, 0}, new double[]{0, 0, 8}, .8, .8, 0x4c9c48);
                for (int k = 0; k < 5; k++) v.bola(2.1 * Math.cos(k * 1.256), 2.1 * Math.sin(k * 1.256), 9, 1.7, new int[]{0xff6a8c, 0xffc840, 0xb088f0}[i % 3]);
                v.bola(0, 0, 10, 1.4, 0xfff0a0);
            }
        }

        void termina(Ser s, Puesto u) { s.cosa = u.que == PIDE ? Persona.NIEVE : 0; }

        void mueve() {
            // patos
            for (int i = 0; i < 4; i++) {
                double f = i < 2 ? 0 : .22 * (i - 1), a = t * .16 + (i == 1 ? 2.6 : f == 0 ? 0 : -f), x = 226 + 44 * Math.cos(a), y = 92 + 27 * Math.sin(a), e = i < 2 ? 1.1 : .62;
                obj(x, y, 0, Math.atan2(27 * Math.cos(a), -44 * Math.sin(a)), e);
                int c = i == 0 ? 0xf6f2ea : i == 1 ? 0xa87c50 : 0xffdc5c;
                v.elipse(0, 0, 4, 9, 6, 5, c);
                v.tubo(new double[]{-7, 0, 6}, new double[]{-11, 0, 9}, 2.6, 1, c);
                parte();
                double baja = i < 2 && ciclo(9, i * .4) < .12 ? 9 : 0;
                v.tubo(new double[]{6, 0, 6}, new double[]{8 + baja * .3, 0, 14 - baja}, 2.6, 2.4, i == 1 ? 0x2c7c50 : c);
                v.bola(9 + baja * .3, 0, 16 - baja, 3.8, i == 1 ? 0x2c7c50 : c);
                v.elipse(13 + baja * .3, 0, 15 - baja, 2.6, 1.7, 1, 0xf09030);
                v.bola(11 + baja * .3, 2.6, 17.4 - baja, .9, 0x1a1016);
            }
            // la rana brinca de hoja en hoja
            double k = ciclo(6, 0), b = Interior.suave(0, .1, k) - Interior.suave(.5, .6, k), h = 14 * (Math.sin(PI * Interior.suave(0, .1, k)) + Math.sin(PI * Interior.suave(.5, .6, k)));
            obj(190 + 41 * b, 74 + 23 * b, 1 + h, .9, .9);
            v.elipse(0, 0, 4, 5.5, 5, 3.8, 0x58c048);
            for (int l = -1; l <= 1; l += 2) {
                v.bola(3, l * 2.6, 8, 2, 0xf4f8e0);
                v.bola(4.4, l * 2.8, 8.2, 1, 0x1a1016);
                v.elipse(-2, l * 5, 2, 4, 1.8, 2, 0x48a83c);
            }
            // cadenas de los columpios
            for (Puesto u : puestos) if (u.que == COLUMPIO) {
                double a = u.quien != null && u.quien.via == null ? .5 * onda(.42, u.quien.fase) * Interior.suave(0, .55, t - u.quien.desde) * (1 - Interior.suave(u.quien.hasta - .55, u.quien.hasta, t)) : .03 * onda(.3, u.y);
                double x = u.x + Math.sin(a) * 70, z = 24 + (1 - Math.cos(a)) * 70;
                obj();
                for (int l = -1; l <= 1; l += 2) v.tubo(new double[]{46, u.y + l * 13, 97}, new double[]{x, u.y + l * 13, z}, .7, .7, 0x6a6e7c);
                caja(x - 6, u.y - 14, z - 3, x + 6, u.y + 14, z - 1, 0x3c7cc8, 0x5c9cdc);
                sombras.add(new double[]{x, u.y, 15, .3});
            }
            // quien corre dando vueltas
            double v0 = t * 62, s = v0 % 620;
            double x, y, g;
            if (s < 310) { x = 12 + s; y = 192 + 14 * Math.sin(x * .021); g = 0; }
            else { x = 322 - (s - 310); y = 168 + 14 * Math.sin(x * .021); g = PI; }
            corre.giro = gira(corre.giro, g, .25);
            Persona p = corre.p;
            p.reposo();
            p.camina(v0 / E * .8, 1.35);
            p.cadera += 1.4 * Math.abs(Math.sin(v0 * .07));
            p.manos[0][2] = p.manos[1][2] = 29;
            obj(x, y, 0, corre.giro, E);
            p.dibuja(v, 16 * grupo());
            sombras.add(new double[]{x, y, 17, .34});
            boolean juega = false;
            for (Puesto u : puestos) juega |= u.que == PERRO && u.quien != null && u.quien.via == null;
            if (juega) mascota(146, 256, 0, -2.3, 0, 0, 0xf0e0c8, false, 1.35);
            else {
                double a = t * .5;
                mascota(118 + 26 * Math.cos(a), 250 + 20 * Math.sin(a), 0, Math.atan2(20 * Math.cos(a), -26 * Math.sin(a)), t * 24, 1, 0xf0e0c8, false, 1.35);
                sombras.add(new double[]{118 + 26 * Math.cos(a), 250 + 20 * Math.sin(a), 13, .32});
            }
        }

        void encima() {
            if (noche > 0) for (int i = 0; i < 16; i++) {
                double x = 30 + i * 67 % 280 + 14 * Math.sin(t * .6 + i), y = 30 + i * 91 % 270 + 14 * Math.cos(t * .5 + i * 2), a = Math.max(0, onda(.3, i * .37));
                resplandor(px, sx(x, y), sy(x, y, 20 + i * 7 % 40), 7, 0xd8f060, a * noche);
                if (a > .3) punto(sx(x, y), sy(x, y, 20 + i * 7 % 40), 0xf8ffb0, noche);
            } else for (int i = 0; i < 3; i++) {      // mariposas
                double x = sx(120 + 80 * Math.sin(t * .31 + i * 2), 120 + 80 * Math.cos(t * .23 + i)), y = sy(150, 150, 60 + 20 * Math.sin(t * .9 + i * 3)) + 40 * Math.sin(t * .2 + i);
                int a = Math.sin(t * 16 + i) > 0 ? 3 : 1, c = new int[]{0xff9a3c, 0xffffff, 0xb088f0}[i];
                for (int k = 1; k <= a; k++) for (int l = -1; l <= 1; l += 2) {
                    punto(x + l * k, y, c, 1);
                    punto(x + l * k, y - 1, c, 1);
                }
                punto(x, y, 0x2a1a20, 1);
            }
        }
    }

    // ================================================================ tranvia

    /** RUTA 8: tranvia rojo y crema; la ciudad pasa por las ventanas y se para a subir gente. */
    private static final class Tranvia extends Interior {
        private static final int ROJO = 0xd0403c, CREMA = 0xf8ecd0, MADERA = 0xa86c3c, LATON = 0xe0b050;
        private double va, recorre, antes = -1;

        Tranvia(long s) {
            super(338, 128, 122, s);
            cupo = 7;
            cielo = new int[]{0x98d4f0, 0xfcecd0, 0x14183c, 0x50407c};
            tierra = ROJO;
            deDia = new double[]{.95, .94, .95};
            deNoche = new double[]{.6, .54, .58};
            solY = .8;
            solX = .3;
        }

        void uniforma(Persona p, Puesto u) {
            p.prenda = Persona.SACO;
            p.ropa = 0x2c3c70;
            p.ropa2 = 0xf6f0ee;
            p.sombrero = Persona.BOINA;
            p.tocado = 0x2c3c70;
        }

        /** Anda 20 segundos y se para 9. */
        private double etapaViaje() { return t % 29; }

        boolean abierta() { return etapaViaje() > 21 && etapaViaje() < 27.5; }

        int canto(double a, double z, boolean x) {
            int c = z > -5 ? CREMA : z > -7 ? LATON : ROJO;
            return oscuro(c, x ? .28 : .04);
        }

        void amuebla() {
            cuarto((x, y) -> y > 40 && y < 42 || y > 96 && y < 98 ? 0xe0b050 : duela(x, y, 8, 0x8a5838, 0x9a6844, 0x6a4028), (a, z) -> {
                if (z > 46 && z < 100 && a > 20 && a < 108) return Math.abs(a - 64) < 2 ? MADERA : -1;
                return pared(a, z);
            }, (a, z) -> {
                if (z > 48 && z < 98 && a > 12 && a < 330) {
                    if (a > 140 && a < 200) return pared(a, z);
                    double k = a < 140 ? (a - 12) % 64 : (a - 202) % 64;
                    if (k > 3 && k < 61 && z > 51 && z < 95 && !(a > 138)) return -1;
                    if (a > 200 && k > 3 && k < 61 && z > 51 && z < 95) return -1;
                    return MADERA;
                }
                return pared(a, z);
            }, CREMA);
            ventana2(15, 73);
            ventana2(79, 137);
            ventana2(205, 263);
            ventana2(269, 327);
            entra[0] = sale[0] = 170;
            entra[1] = 30;
            sale[1] = -20;
            cuelga(DER, 140, 0, 60, 106, 1, CREMA, (u, w) -> u < .05 || u > .95 || w < .04 ? LATON : 0x2a2030);
            // asientos
            for (int l = 0; l < 2; l++) {
                double x0 = l == 0 ? 8 : 208, x1 = l == 0 ? 132 : 300;
                obj();
                caja(x0, 6, 0, x1, 26, 10, oscuro(MADERA, .3));
                parte();
                caja(x0, 4, 10, x1, 32, 16, 0x2f8f7c, 0x48a894);
                parte();
                caja(x0, 1, 16, x1, 7, 42, 0x2f8f7c, 0x48a894);
                huella(x0, 2, x1, 32, 24);
                int n = l == 0 ? 4 : 3;
                for (int i = 0; i < n; i++) pon(x0 + (x1 - x0) * (i + .5) / n, 20, 0, PI / 2, new int[]{SIENTA, REVISTA, SIENTA, TELE}[(i + l) % 4], x0 + (x1 - x0) * (i + .5) / n, 54).dura(34);
            }
            // tubos
            for (int i = 0; i < 3; i++) {
                double x = i == 0 ? 66 : i == 1 ? 196 : 290;
                obj();
                v.tubo(new double[]{x, 78, 0}, new double[]{x, 78, 112}, 1.6, 1.6, LATON);
                huella(x - 2, 76, x + 2, 80, 7);
            }
            obj();
            v.tubo(new double[]{6, 78, 112}, new double[]{332, 78, 112}, 1.6, 1.6, LATON);
            pon(110, 88, PI / 2 - .2, AGARRADO).dura(30);
            pon(232, 90, PI / 2 + .3, AGARRADO).dura(30);
            pon(262, 92, .9, AGARRADO).dura(26);
            pon(36, 92, .2, AGARRADO).dura(26);
            // el conductor
            obj();
            caja(308, 40, 0, 311, 122, 40, MADERA, 0xc08450);
            caja(328, 44, 0, 336, 120, 38, ROJO, CREMA);
            parte();
            v.cilindro(326, 74, 38, 46, 2, 2, LATON, LATON);
            v.elipse(324, 74, 48, 2, 8, 8, LATON);
            for (int i = 0; i < 4; i++) v.bola(331, 90 + i * 7, 40, 2, new int[]{0xe84c4c, 0xffc840, 0x58c060, 0x58a8e0}[i]);
            banquito(318, 78, 16, 0x2a2434);
            huella(306, 40, 338, 124, 40);
            pon(317, 78, 2, 0, SIENTA, 317, 78).personal();
            for (int i = 0; i < 3; i++) {
                double x = 50 + i * 115;
                obj();
                v.brilla = noche > 0;
                caja(x - 30, 0, 119, x + 30, 3, 121.5, v.brilla ? 0xfff0c0 : 0xffffff);
                v.brilla = false;
                foco(x, 60, 108, 0xffd898, 150, .7, DE_NOCHE);
                halo(x, 2, 118, 0xffd080, 34, .3, DE_NOCHE);
            }
            // carteles
            cuadro(DER, 24, 101, 36, 17, LATON, (u, w) -> letra("RUTA 8", u * 27 - 2, w * 9 - 2) ? 0xffffff : 0x2c5ca8);
            cuadro(DER, 88, 101, 36, 17, LATON, (u, w) -> Math.abs(w - .5) < .08 ? 0xe84c4c : Math.hypot((u * 5 + .5) % 1 - .5, (w - .5) * 2.1) < .3 ? 0xffffff : 0x3a3444);
            cuadro(DER, 214, 101, 36, 17, LATON, (u, w) -> letra("EL TROMPO", u * 39 - 2, w * 9 - 2) ? 0xffc83c : 0xe8418c);
            cuadro(DER, 278, 101, 36, 17, LATON, (u, w) -> letra("TITAN", u * 23 - 2, w * 9 - 2) ? 0xb8f03c : 0x2a2c36);
            // ruedas
            obj();
            for (int i = 0; i < 4; i++) v.elipse(new double[]{44, 84, 250, 290}[i], 127, -22, 13, 3, 13, 0x3a3c48, (x, y, z) -> Math.hypot(x, z) < .3 ? LATON : Math.hypot(x, z) > .78 ? 0x6a6e7c : 0x3a3c48);
            caja(28, 122, -22, 306, 126, -14, 0x3a3c48);
        }

        /** Por aqui entra el sol; el vidrio es un hueco. */
        private void ventana2(double a, double b) { sol2.add(new double[]{1, a, b, 51, 95, 2}); }
        private final java.util.List<double[]> sol2 = new java.util.ArrayList<double[]>();

        private int pared(double a, double z) {
            if (z < 6) return 0x6a4028;
            double k = (a % 12 + 12) % 12;
            if (z < 42) return k < 1 ? 0x8a5430 : ruido(a / 12, z / 9) > 200 ? 0xb07440 : MADERA;
            if (z < 45) return LATON;
            return CREMA;
        }

        void mueve() {
            double e = etapaViaje();
            va = e < 3 ? e / 3 : e < 17 ? 1 : e < 20.5 ? (20.5 - e) / 3.5 : 0;
            if (antes >= 0) recorre += va * 120 * Math.min(.25, Math.max(0, t - antes));
            antes = t;
            // la ciudad que pasa
            v.plano = true;
            obj();
            v.brilla = true;
            final double corre = recorre;
            caja(-30, -34, -6, 300, -32, 84, (x, y, z) -> calle(x * 330 + corre, z * 90));
            obj();
            caja(-34, -30, -6, -32, 92, 84, (x, y, z) -> calle(y * 122 - corre * .2 + 900, z * 90));
            v.brilla = false;
            // los durmientes de la via
            obj();
            caja(-4, 104, -38, 342, 158, -36, (x, y, z) -> {
                if (z < .9) return 0x4a4450;
                double a = (x * 346 + corre) % 22, b = y * 54;
                if (a < 0) a += 22;
                if (Math.abs(b - 26) < 2 || Math.abs(b - 46) < 2) return Lienzo.mix(0xc8ccd8, 0x8088a8, noche);
                int c = a < 8 ? 0x7a5a44 : ruido(x * 120 + Math.floor(corre / 3), b / 3) > 200 ? 0xb0a8a0 : 0x989088;
                return Lienzo.mix(c, 0x2c2848, noche * .62);
            });
            v.plano = false;
            // puertas
            double ab = Interior.suave(20.6, 21.2, e) * (1 - Interior.suave(28, 28.6, e));
            for (int l = 0; l < 2; l++) {
                obj();
                double x = l == 0 ? 143 - 25 * ab : 170 + 25 * ab;
                caja(x, 1.2, 1, x + 27, 2.6, 102, (a, b, z) -> a < .1 || a > .9 || z < .36 || z > .94 ? ROJO : Lienzo.mix(0xb8e0f0, 0x38406c, noche));
            }
            // correas
            for (int i = 0; i < 9; i++) {
                double x = 30 + i * 33, m = va * 1.6 * Math.sin(t * 2.2 + i * .6);
                obj();
                v.tubo(new double[]{x, 78, 111}, new double[]{x + m, 78, 98}, .9, .9, 0xf6f0ee);
                v.elipse(x + m, 78, 94, 4.4, 1.2, 4.4, ROJO, (a, b, c) -> Math.hypot(a, c) < .6 ? -1 : ROJO);
            }
        }

        private int calle(double x, double z) {
            double ancho = 84;
            int b = (int) Math.floor(x / ancho), k = ruido(b, 11);
            double u = x - b * ancho, al = 52 + k * 34 / 255.;
            int dia, no;
            if (z < 9) return Lienzo.mix(z > 7 ? 0xd8d0c8 : 0xb0a8a0, 0x3c3860, noche);
            if (k % 5 == 0) {        // un parque entre los edificios
                double copa = 40 + 10 * Math.sin(u * .22);
                if (z < copa) return Lienzo.mix(z < 22 && Math.abs(u % 28 - 14) < 2 ? 0x7a5634 : ruido(u / 4, z / 4) > 170 ? 0x7cc460 : 0x5cac4c, 0x1c3c44, noche);
            } else if (u > 2 && z < al) {
                int c = new int[]{0xe89878, 0xf0c878, 0x98c0b8, 0xd88890, 0xb8a8d0, 0xf0e0c8}[k % 6];
                dia = c;
                no = Lienzo.mix(c, 0x1c1c48, .72);
                if (z > al - 3) dia = claro(c, .3);
                double f = (z - 9) % 19, g = (u - 6) % 19;
                if (z < 28) {
                    if (u > 8 && u < 76 && z > 22) {
                        dia = ((int) (u / 6) & 1) == 0 ? 0xffffff : new int[]{0xe84c5c, 0x3c8cc8, 0x48a868}[k % 3];
                        no = oscuro(dia, .3);
                    } else if (u > 10 && u < 74 && z > 11) {
                        dia = u > 34 && u < 46 ? 0x6a4430 : 0xa8d4e4;
                        no = u > 34 && u < 46 ? 0x3a2430 : 0xffd088;
                    }
                } else if (f > 4 && f < 15 && g > 4 && g < 14) {
                    dia = 0xb8dcea;
                    no = ruido(b * 9 + u / 19, z / 19) > 110 ? 0xffd888 : 0x2c3468;
                }
                return Lienzo.mix(dia, no, noche);
            }
            no = ruido(x * .5, z) > 253 ? 0xffffff : 0x1c2452;
            return Lienzo.mix(Lienzo.mix(0xc8e8f4, 0x90ccf0, z / 90), no, noche);
        }

        void encima() {
            if (abierta()) return;
            for (int i = 0; i < 3; i++) if (va > .5) {       // rayitas de velocidad
                double u = ciclo(.9, i * .33), x = 350 - u * 380;
                for (int k = 0; k < 16; k++) punto(sx(x + k * 1.4, 164 + i * 12), sy(x + k * 1.4, 164 + i * 12, -30), 0xffffff, .35 * (1 - Math.abs(u - .5) * 2));
            }
        }
    }
}
