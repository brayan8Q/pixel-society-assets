package com.pixelsociety.fondovivo;

import java.util.ArrayList;
import java.util.List;

/**
 * La casa de alguien: del tamano, piso y pared que escoja, con los muebles del mercado donde los ponga. El monito y sus visitas usan solos lo que haya.
 *
 * Cada mueble se dibuja viendo hacia +x, centrado en su lugar; asi se puede girar y poner contra cualquier pared.
 */
final class Hogar extends Interior {
    /** Donde va cada cosa. */
    static final int SUELO = 0, PARED = 1, TAPETE = 2, CHICO = 3, TECHO = 4;
    static final String[] COLECCIONES = {"Nube", "Gamer", "México lindo", "Jardín", "Esenciales", "Temporada", "Raros"};

    /** Algo que se vende: ancho, fondo y alto en unidades, y a que altura le caben cosas encima (0 si no). */
    static final class Articulo {
        final String clave, nombre, texto;
        final int coleccion, tipo, precio;
        final double ancho, fondo, alto, tapa, z;

        Articulo(String clave, int coleccion, int tipo, int precio, double ancho, double fondo, double alto, double tapa, double z, String nombre, String texto) {
            this.clave = clave;
            this.coleccion = coleccion;
            this.tipo = tipo;
            this.precio = precio;
            this.ancho = ancho;
            this.fondo = fondo;
            this.alto = alto;
            this.tapa = tapa;
            this.z = z;
            this.nombre = nombre;
            this.texto = texto;
        }
    }

    private static Articulo a(String clave, int col, int tipo, int precio, double ancho, double fondo, double alto, String nombre, String texto) {
        return new Articulo(clave, col, tipo, precio, ancho, fondo, alto, 0, 0, nombre, texto);
    }

    private static Articulo a(String clave, int col, int tipo, int precio, double ancho, double fondo, double alto, double tapa, double z, String nombre, String texto) {
        return new Articulo(clave, col, tipo, precio, ancho, fondo, alto, tapa, z, nombre, texto);
    }

    /** El mercado. El lugar en la lista es el numero del articulo: los nuevos van al final. */
    static final Articulo[] MERCADO = {
            a("nubeSofa", 0, SUELO, 1200, 116, 54, 48, "Sofá Nube", "Caben dos y nadie se quiere parar"),
            a("nubeSillon", 0, SUELO, 700, 60, 54, 48, "Sillón Nube", "Como sentarse en un algodón"),
            a("nubeCama", 0, SUELO, 1800, 86, 122, 54, "Cama Nube", "Cobija con estrellas y dos almohadas"),
            a("luna", 0, SUELO, 650, 34, 34, 76, "Lámpara Luna", "De noche alumbra toda la sala"),
            a("guijarro", 0, SUELO, 500, 58, 42, 18, 17.5, 0, "Mesa Guijarro", "Mármol; le puedes poner cosas encima"),
            a("ajoloteTapete", 0, TAPETE, 900, 128, 84, 14, "Alfombra Ajolote", "Suavecita y siempre está sonriendo"),
            a("puff", 0, SUELO, 300, 40, 40, 24, "Puff", "Para echarse donde sea"),
            a("tocador", 0, SUELO, 950, 66, 30, 78, "Tocador de estrella", "Con focos de camerino"),
            a("setup", 1, SUELO, 2400, 106, 86, 66, "Setup Gamer", "Dos pantallas, torre con luces y silla pro"),
            a("maquinita", 1, SUELO, 1600, 40, 46, 92, "Maquinita", "Arcade de los de antes, prendida siempre"),
            a("telesota", 1, SUELO, 2000, 122, 28, 82, "Telesota", "Si tienes sillón, aquí se juntan todos"),
            a("teles", 1, SUELO, 3200, 132, 34, 100, "Muro de Teles", "Doce teles viejitas, cada una en su canal"),
            a("rockola", 1, SUELO, 2600, 54, 38, 94, "Rockola", "Nomás la ven y se ponen a bailar"),
            a("neon", 1, PARED, 800, 140, 4, 20, 0, 96, "Letrero de neón", "Con el nombre de tu casa"),
            a("dj", 1, SUELO, 2800, 158, 66, 78, "Cabina de DJ", "Tornamesas, luces y dos bocinotas"),
            a("disco", 1, TECHO, 1500, 40, 40, 30, 0, 104, "Bola Disco", "Convierte la sala en antro"),
            a("equipal", 2, SUELO, 450, 44, 44, 42, "Equipal", "Cuero y madera, hecho a mano"),
            a("talavera", 2, SUELO, 1900, 116, 116, 42, "Comedor Talavera", "Mesa de azulejo pintado y cuatro sillas"),
            a("hamaca", 2, SUELO, 1100, 158, 46, 52, "Hamaca", "La siesta oficial de los domingos"),
            a("pinata", 2, TECHO, 600, 44, 44, 52, 0, 72, "Piñata", "Dale, dale, dale, no pierdas el tino"),
            a("horno", 2, SUELO, 1500, 70, 66, 84, "Horno de Barro", "Con leña de verdad: pizza y pan"),
            a("sarape", 2, TAPETE, 350, 128, 72, 2, "Sarape", "De Saltillo, con sus flecos"),
            a("nopal", 2, SUELO, 280, 34, 34, 56, "Nopalera", "Ya trae tunas"),
            a("mascara", 2, PARED, 400, 42, 4, 50, 0, 62, "Máscara de Luchador", "Autografiada por El Ajolote Enmascarado"),
            a("alberca", 3, SUELO, 4500, 156, 116, 30, "Alberca", "El agua se mueve y sí se meten"),
            a("fuente", 3, SUELO, 2200, 78, 78, 74, "Fuente de Cantera", "De plaza, pero en tu casa"),
            a("jacaranda", 3, SUELO, 900, 64, 64, 130, "Jacaranda", "Tira florecitas moradas todo el día"),
            a("asador", 3, SUELO, 700, 52, 66, 44, "Asador", "Carnita asada con los amigos"),
            a("camastro", 3, SUELO, 950, 84, 108, 108, "Camastro con Sombrilla", "Lentes de sol no incluidos"),
            a("columpio", 3, SUELO, 800, 76, 84, 100, "Columpio", "Para grandes y chicos"),
            a("perro", 3, SUELO, 1300, 58, 72, 58, "Casita con Perro", "El perro viene incluido"),
            a("farol", 3, SUELO, 300, 20, 20, 100, "Farol", "Se prende solo en la noche"),
            a("refri", 4, SUELO, 900, 44, 42, 104, "Refri Retro", "Con imanes y siempre lleno"),
            a("cocineta", 4, SUELO, 1700, 132, 36, 118, "Cocineta", "Estufa, tarja y alacena"),
            a("barra", 4, SUELO, 900, 100, 94, 44, "Barra con Bancos", "Uno cocina y dos platican"),
            a("sofa", 4, SUELO, 450, 98, 48, 42, "Sofá de tres", "El de toda la vida"),
            a("cama", 4, SUELO, 500, 70, 110, 54, "Cama Individual", "Sencilla y calientita"),
            a("tele", 4, SUELO, 300, 46, 30, 62, "Tele Viejita", "Agarra cuatro canales"),
            a("comedor", 4, SUELO, 650, 112, 112, 42, "Comedor", "Mesa redonda y cuatro sillas"),
            a("librero", 4, SUELO, 600, 74, 22, 102, "Librero", "Con libros, plantita y un trofeo"),
            a("palma", 4, SUELO, 150, 32, 32, 78, "Palma", "Le da vida a cualquier esquina"),
            a("monstera", 4, CHICO, 120, 22, 22, 44, "Monstera", "Cabe en la mesa o en el piso"),
            a("ventana", 4, PARED, 250, 62, 4, 60, 0, 52, "Ventana", "Entra el sol y se ve la ciudad"),
            a("ventanal", 4, PARED, 600, 120, 4, 78, 0, 40, "Ventanal", "Vista completa, de día y de noche"),
            a("tina", 4, SUELO, 1200, 54, 102, 50, "Tina de Burbujas", "Con espuma y patito"),
            a("piano", 4, SUELO, 2800, 74, 74, 62, "Piano", "Tu monito toca y salen notas"),
            a("gato", 4, SUELO, 700, 46, 46, 92, "Torre con Gato", "El gato duerme hasta arriba"),
            a("arco", 4, SUELO, 400, 152, 10, 118, "Muro con Arco", "Divide la casa en cuartos"),
            a("navidad", 5, SUELO, 1100, 70, 70, 136, "Árbol de Navidad", "Las luces parpadean solas"),
            a("chimenea", 5, SUELO, 1900, 94, 34, 150, "Chimenea", "Fuego de verdad y botas colgadas"),
            a("rosca", 5, CHICO, 200, 34, 34, 8, "Rosca de Reyes", "A ver a quién le sale el muñeco"),
            a("regalos", 5, SUELO, 350, 56, 48, 40, "Montaña de Regalos", "Para que tus visitas se lleven algo"),
            a("ofrenda", 5, SUELO, 1400, 100, 58, 104, "Ofrenda", "Veladoras, pan y cempasúchil"),
            a("ajolotera", 6, SUELO, 9500, 116, 50, 88, "Ajolotera Gigante", "Tres ajolotes nadando en tu sala"),
            a("trono", 6, SUELO, 12000, 70, 62, 112, "Trono Jaguar", "Oro, jade y ojos que brillan"),
            a("portal", 6, SUELO, 15000, 98, 40, 108, "Portal", "Nadie sabe a dónde lleva"),
            a("huevo", 6, SUELO, 7500, 52, 52, 62, "Huevo de Dragón", "Se mueve. Un día va a nacer"),
            a("rex", 6, SUELO, 11000, 166, 56, 122, "T-Rex de Museo", "Esqueleto completo, con dientes"),
    };

    /** Un mueble puesto. En la pared, x o y es donde va su centro y z su altura. */
    static final class Pieza {
        final int que;
        double x, y, z;
        int rot;
        private int desde, hasta, vDesde, vHasta;

        Pieza(int que, double x, double y, double z, int rot) {
            this.que = que;
            this.x = x;
            this.y = y;
            this.z = z;
            this.rot = rot;
        }

        Articulo de() { return MERCADO[que]; }
        double medioX() { return (rot % 2 == 0 ? de().fondo : de().ancho) / 2; }
        double medioY() { return (rot % 2 == 0 ? de().ancho : de().fondo) / 2; }
    }

    /** Casas de muestra: nombre, tamano, piso, pared y muebles como clave:x,y,giro; en la pared, clave:a,altura,pared. */
    static final String[][] VECINOS = {
            {"MI CASA", "0", "0", "1", "cama:56,37,0 tele:17,104,0 puff:72,102,2 sarape:110,112,0 ventana:146,52,1 palma:188,24,0 mascara:104,70,0 comedor:152,152,0"},
            {"LA CUEVA", "1", "9", "10", "setup:44,54,0 telesota:192,16,1 nubeSofa:192,112,3 maquinita:25,134,0 rockola:278,170,2 disco:150,200,0 neon:200,126,1 luna:112,22,0 puff:110,218,0 refri:277,22,1 monstera:20,170,0"},
            {"LUPITA", "2", "4", "2", "horno:35,37,0 cocineta:150,20,1 talavera:180,150,0 hamaca:305,28,1 pinata:310,190,0 equipal:24,110,0 nopal:20,205,0 equipal:24,160,0 ofrenda:358,290,2 sarape:120,290,1 nopal:370,76,0 ventanal:150,52,0 mascara:244,70,0 mascara:330,84,1 perro:230,318,3"},
            {"SOFI", "2", "7", "11", "alberca:190,62,1 jacaranda:36,36,0 jacaranda:350,36,0 fuente:170,205,0 asador:56,110,0 camastro:332,116,2 camastro:332,204,2 columpio:240,305,1 perro:350,300,1 farol:96,20,0 farol:110,262,0 farol:282,262,0 puff:110,310,0 farol:280,16,0"},
            {"CASA MAR", "3", "5", "7", "ajolotera:27,70,0 trono:33,180,0 piano:39,270,0 rex:170,30,1 librero:300,13,1 portal:480,22,1 arco:390,80,0 nubeCama:476,120,2 tocador:523,205,2 tina:500,310,1 telesota:330,200,2 nubeSofa:170,200,0 ajoloteTapete:240,200,0 guijarro:232,200,0 monstera:232,206,0 fuente:130,99,0 navidad:440,430,0 talavera:310,400,0 gato:200,330,0 huevo:130,380,0 luna:180,285,0 disco:270,300,0 ventanal:336,44,0 neon:400,122,1"},
    };

    static Hogar vecino(int i, int amigos, long semilla) {
        String[] d = VECINOS[i];
        Hogar c = new Hogar(Integer.parseInt(d[1]), Integer.parseInt(d[2]), Integer.parseInt(d[3]), amigos, semilla);
        c.nombre = d[0];
        for (String m : d[4].split(" ")) {
            int k = m.indexOf(':');
            String[] n = m.substring(k + 1).split(",");
            double a = Double.parseDouble(n[0]), b = Double.parseDouble(n[1]);
            int que = busca(m.substring(0, k)), rot = Integer.parseInt(n[2]);
            Articulo ar = MERCADO[que];
            Pieza q = ar.tipo == PARED ? new Pieza(que, rot == 0 ? 0 : a, rot == 0 ? a : 0, b, rot) : new Pieza(que, a, b, ar.z, rot);
            if (ar.tipo == CHICO) q.z = c.apoyo(q, -1);
            c.cosas.add(q);
        }
        return c;
    }

    static int busca(String clave) {
        for (int i = 0; i < MERCADO.length; i++) if (MERCADO[i].clave.equals(clave)) return i;
        return -1;
    }

    static final double[][] TAMANOS = {{210, 210}, {300, 270}, {390, 360}, {540, 480}};

    final List<Pieza> cosas = new ArrayList<Pieza>();
    /** El que se trae en la mano y el que esta escogido, o -1. */
    int enMano = -1, escogido = -1;
    boolean cabe = true;
    String nombre = "MI CASA";
    private final int suelo, muro;
    private final boolean muestra;
    private boolean hayTele;

    private static int ancho(double[] l) { return Math.max(372, (int) Math.round((l[0] + l[1]) * .70711) + 34); }
    private static int largo(double[] l) { return (int) Math.round((l[0] + l[1]) * .35355) + 200; }

    Hogar(int tam, int suelo, int muro, int amigos, long semilla) {
        super(ancho(TAMANOS[tam]), largo(TAMANOS[tam]), (int) Math.round((ancho(TAMANOS[tam]) + (TAMANOS[tam][1] - TAMANOS[tam][0]) * .70711) / 2), 158, TAMANOS[tam][0], TAMANOS[tam][1], alto(muro), semilla);
        this.suelo = suelo;
        this.muro = muro;
        muestra = false;
        cupo = amigos;
        cielo = muro == CERCA ? new int[]{0x7cc6f2, 0xd6f0f4, 0x101a40, 0x30486c} : new int[]{0xb4d4f4, 0xf8e4dc, 0x181a44, 0x5a4078};
        tierra = suelo == PASTO || muro == CERCA ? 0x8a5a38 : 0x7a5240;
        deDia = muro == CERCA ? new double[]{1.06, 1.03, .98} : new double[]{.95, .93, .96};
        deNoche = new double[]{.5, .45, .6};
        encendido = .35;
    }

    /** Un articulo solo, sin cuarto, para la vitrina del mercado. */
    private Hogar(int w, int h, int oy, double lupa) {
        super(w, h, w / 2, oy, 8, 8, 0, 5);
        suelo = muro = 0;
        muestra = true;
        this.lupa = lupa;
        cerrado = false;
        deDia = new double[]{1, 1, 1};
    }

    private static double alto(int muro) { return muro == CERCA ? 0 : 158; }

    /** El articulo que, girado rot veces, en un cuadro de w por h; 0 es transparente. */
    static int[] vitrina(int que, int rot, int w, int h, double segundo) {
        Articulo a = MERCADO[que];
        double f = a.tipo == PARED ? 0 : a.fondo, ancho = (a.ancho + f) * .70711, pisoY = (a.ancho + f) * .35355, alto = a.alto * .866;
        double l = Math.min(w / 72., Math.min((w - 8) / ancho, (h - 10) / (pisoY + alto)));
        Hogar c = new Hogar(w, h, (int) Math.round((h + alto * l) / 2 + (a.tipo == PARED || a.tipo == TECHO ? a.z * .866 * l : 0)), l);
        c.cosas.add(new Pieza(que, 0, 0, a.z, rot));
        int[] px = c.vacio(segundo, 0);
        for (int i = 0; i < px.length; i++) px[i] = c.q.id[i] == 0 && c.vivo.id[i] == 0 ? 0 : 0xff000000 | px[i];
        return px;
    }

    // ---------------------------------------------------------------- piso y pared

    static final int PASTO = 7, CERCA = 11;
    static final String[] SUELOS = {"Duela clara", "Duela oscura", "Ajedrez", "Terrazo", "Talavera", "Mármol", "Alfombra rosa", "Pasto con flores", "Petatillo", "Pista neón", "Playa", "Galaxia"};
    static final int[] CUESTA_SUELO = {0, 200, 300, 400, 600, 900, 450, 700, 350, 1500, 800, 2500};
    static final String[] MUROS = {"Crema", "Menta", "Rosa mexicano", "Azul noche", "Ladrillo", "Selva", "Rayas", "Lavanda con nubes", "Madera", "Corazones", "Espacial", "Al aire libre"};
    static final int[] CUESTA_MURO = {0, 150, 250, 250, 400, 600, 300, 500, 400, 350, 1200, 1800};

    static int suelo(int cual, double x, double y) {
        int k;
        switch (cual) {
            case 0: return Lugares.duela(x, y, 11, 0xd8a468, 0xe4b47c, 0xa87444);
            case 1: return Lugares.duela(x, y, 11, 0x6e4430, 0x7e5038, 0x4a2c20);
            case 2: {
                int i = (int) Math.floor(x / 22), j = (int) Math.floor(y / 22);
                k = Lugares.ruido(x / 2, y / 5);
                return (i + j & 1) == 0 ? k > 240 ? 0xe4dcd0 : 0xf4eee2 : k > 240 ? 0x3c3848 : 0x2c2a38;
            }
            case 3:
                if (x % 82 < 1 || y % 82 < 1) return 0xdccfc8;
                k = Lugares.ruido(x / 3.2, y / 2.4);
                return k > 246 ? 0xe89890 : k > 236 ? 0x8cc0b0 : k < 8 ? 0xd0a050 : k < 15 ? 0x8a7c94 : 0xf4ece6;
            case 4: {
                double a = x % 24 - 12, b = y % 24 - 12;
                if (Math.abs(a) > 11.3 || Math.abs(b) > 11.3) return 0xd8d0c0;
                int i = (int) (x / 24), j = (int) (y / 24);
                double d = Math.hypot(a, b), e = Math.hypot(Math.abs(a) - 12, Math.abs(b) - 12);
                if (e < 4.5) return 0xffc83c;
                if (e < 6) return 0x2c5ca8;
                if ((i + j & 1) == 0) return Math.abs(a * b) < 5 && d < 8 ? 0x2c5ca8 : d < 2.5 ? 0xe86a3c : d > 8.5 && d < 9.6 ? 0x48a0c8 : 0xfaf6ea;
                return Math.abs(a) + Math.abs(b) < 4 ? 0xffc83c : Math.abs(Math.abs(a) - Math.abs(b)) < 1.3 && d < 9 ? 0x3c9c6c : 0xfaf6ea;
            }
            case 5: {
                if (x % 60 < 1 || y % 60 < 1) return 0xd0ccd8;
                double m = Math.sin(x * .07 + 2.6 * Math.sin(y * .05) + Math.floor(x / 60) * 3 + Math.floor(y / 60) * 5);
                return Math.abs(m) < .05 ? 0xc0b8cc : Math.abs(m - .5) < .04 ? 0xe0c890 : ((int) (x / 60) + (int) (y / 60) & 1) == 0 ? 0xf8f6fa : 0xeeeaf4;
            }
            case 6:
                k = Lugares.ruido(x / 2, y / 2);
                return k > 200 ? 0xf8a8c4 : k < 50 ? 0xe88cb0 : 0xf29cba;
            case PASTO:
                k = Lugares.ruido(x / 2, y / 2);
                return k > 251 ? 0xfff0a0 : k > 247 ? 0xffb0d0 : k > 244 ? 0xffffff : k < 22 ? 0x8ccc60 : k < 40 ? 0x60a040 : ((int) (x / 20) + (int) (y / 20) & 1) == 0 ? 0x78bc50 : 0x70b44a;
            case 8: {
                boolean g = ((int) Math.floor(x / 20) + (int) Math.floor(y / 20) & 1) == 0;
                double a = g ? x : y, b = g ? y : x;
                if (b % 10 < 1 || a % 20 < 1) return 0x9c5438;
                return Lienzo.mix(0xc8704c, 0xd88860, Lugares.ruido(Math.floor(a / 20) * 3 + (g ? 1 : 0), Math.floor(b / 10)) / 255.);
            }
            case 9: {
                double a = x % 30, b = y % 30;
                if (a < 1.4 || b < 1.4) return ((int) (x / 30) + (int) (y / 30)) % 2 == 0 ? 0xff4fa0 : 0x48d8f0;
                return a < 3 || b < 3 ? 0x3c2464 : 0x1e1838;
            }
            case 10:
                k = Lugares.ruido(x / 2, y / 2);
                if (k > 252) return 0xff9a8c;
                if (k > 249) return 0xfff8e8;
                return Math.sin(y * .22 + 2 * Math.sin(x * .05)) > .8 ? 0xe4c48c : k < 30 ? 0xe8cc98 : 0xf2dcac;
            default: {
                k = Lugares.ruido(x, y);
                if (k > 253) return 0xffffff;
                if (k > 250) return 0xa8c8ff;
                double m = Math.sin(x * .021 + 1.7 * Math.sin(y * .017)) + Math.sin(y * .026 + x * .011);
                return m > 1.2 ? 0x6a3c94 : m > .7 ? 0x4a2c7c : m < -1.1 ? 0x1c3c6c : 0x241c50;
            }
        }
    }

    static int muro(int cual, double a, double z) {
        boolean zoclo = z < 8;
        double u, w;
        int k;
        switch (cual) {
            case 0: return zoclo ? 0xffffff : Lugares.ruido(a / 4, z / 4) > 244 ? 0xfcf2e0 : 0xf4e6cc;
            case 1:
                if (z < 46) return zoclo ? 0xe8f4ec : z > 43 || (a % 24 + 24) % 24 < 1 ? 0xd0e8dc : 0xf0f8f2;
                return Lugares.ruido(a / 4, z / 4) > 244 ? 0xa8dcc8 : 0x98d0bc;
            case 2:
                if (z < 44) return zoclo ? 0x1f8884 : z > 41 ? 0xffc83c : (a % 10 + 10) % 10 < .9 || z % 10 < .9 ? 0x8cd4d0 : 0x2fb0ac;
                return 0xe8418c;
            case 3:
                u = (a % 34 + 34) % 34 - 17;
                w = z % 34 - 17;
                return zoclo ? 0xe8b448 : Math.abs(u) < .8 && Math.abs(w) < 4 || Math.abs(w) < .8 && Math.abs(u) < 4 || Math.hypot(u, w) < 1.8 ? 0xffe08c : Lugares.ruido(a / 2, z / 2) > 251 ? 0x8ca0e0 : 0x28346c;
            case 4: return zoclo ? 0x4a3430 : Lugares.ladrillo(a, z, 0xc06848, 0xa85438, 0xe0c0a8);
            case 5: {
                if (zoclo) return 0x2a5a44;
                u = (a % 40 + 40) % 40 - 20;
                w = z % 46 - 23;
                if (((int) Math.floor(z / 46) & 1) == 1) u = ((a + 20) % 40 + 40) % 40 - 20;
                double l = 15 * (1 - Math.pow(Math.abs(w) / 20, 2));
                if (Math.abs(w) < 20 && Math.abs(u) < l) return Math.abs(u) < 1 || Math.abs((Math.abs(u) * .8 - w) % 7) < 1 && Math.abs(u) > 3 ? 0x246a4c : ((int) Math.floor(a / 40) + (int) (z / 46)) % 2 == 0 ? 0x3f9a64 : 0x58b070;
                return 0x1c4c3c;
            }
            case 6: return zoclo ? 0xffffff : ((int) Math.floor(a / 13) & 1) == 0 ? 0xf8d0c0 : 0xfcf0e4;
            case 7: {
                if (zoclo) return 0xffffff;
                u = (a % 76 + 76) % 76;
                w = z % 62;
                boolean n = Math.hypot(u - 26, w - 26) < 8 || Math.hypot(u - 36, w - 30) < 9.5 || Math.hypot(u - 47, w - 26) < 7.5;
                return n && w > 21 ? 0xffffff : Math.hypot(u - 66, w - 50) < 1.6 ? 0xfff0a0 : 0xc8b4ec;
            }
            case 8:
                u = (a % 16 + 16) % 16;
                return zoclo ? 0x5a3424 : u < 1 ? 0x7a4a2c : Lienzo.mix(0xb07844, 0xc08854, Lugares.ruido(Math.floor(a / 16), Math.floor(z / 50 + Lugares.ruido(Math.floor(a / 16), 3) * .02)) / 255.);
            case 9:
                u = (a % 30 + 30) % 30 - 15 + (((int) (z / 26) & 1) == 0 ? 0 : a % 30 > 15 || a < 0 ? -15 : 15);
                w = (z % 26 - 13) * -1;
                u = Math.abs(u);
                return zoclo ? 0xffffff : u < 5.5 && w < 4 - Math.max(0, 1.6 - u) && w > u * 1.25 - 5.5 && Math.hypot(u - 2.6, w - 1.6) < 5.6 && (w < 1.6 || Math.hypot(u - 2.7, w - 1.6) < 2.9) ? 0xe85c7c : 0xffd8e0;
            case 10: {
                if (zoclo) return 0x48d8f0;
                if (Math.hypot(a - 120, z - 104) < 22) return Math.hypot(a - 113, z - 110) < 22 ? 0xf09858 : 0xc0683c;
                if (Math.abs(Math.hypot((a - 120) * .55, (z - 104) * 1.9 + (a - 120) * .5) - 19) < 1.6) return 0xffe0a8;
                if (Math.hypot(a - 250, z - 70) < 11) return a < 247 ? 0x8cb8f0 : 0x5c80c8;
                k = Lugares.ruido(a / 1.5, z / 1.5);
                return k > 252 ? 0xffffff : k > 249 ? 0x8c8cd8 : Math.sin(a * .03 + z * .02) > .6 ? 0x2c2058 : 0x1c1844;
            }
            default: return 0xf6f0ee;
        }
    }

    // ---------------------------------------------------------------- armar

    private Pieza p;

    void amuebla() {
        if (muestra) {
            pieza(cosas.get(0));
            return;
        }
        final int s = suelo, m = muro;
        cuarto((x, y) -> suelo(s, x, y), (a, z) -> muro(m, a, z), (a, z) -> muro(m, a, z), m == 4 ? 0x8a5040 : m == 3 || m == 10 ? 0x3c4480 : m == 5 ? 0x2a5a44 : m == 8 ? 0x8a5a34 : 0xf0e8e0);
        entra[1] = sale[1] = LY - 46;
        if (m == CERCA) cerca();
        else {
            puerta(IZQ, LY - 46, m == 3 || m == 10 ? 0xe8b448 : 0x9a6038, 0x5a4a5c);
            huella(0, LY - 80, 2, LY - 73, 0);
        }
        hayTele = false;
        for (Pieza c : cosas) hayTele |= c.de().clave.startsWith("tele");
        for (int i = 0; i < cosas.size(); i++) if (i != enMano) pieza(cosas.get(i));
        // siempre hay donde pararse
        for (int i = 0, k = 0; i < 60 && k < 4; i++) {
            double x = 30 + Lugares.ruido(i, 17) / 255. * (LX - 60), y = 30 + Lugares.ruido(i, 91) / 255. * (LY - 60);
            if (!libre(x, y, null) || !libre(x + 14, y + 14, null) || !libre(x - 14, y - 14, null)) continue;
            pon(x, y, PI / 4 + (k % 2 == 0 ? .5 : -.5), k % 2 == 0 ? CELULAR : PLATICA).dura(6);
            k++;
        }
        alcanza();
    }

    /** Quita los puestos a los que no se puede llegar desde la puerta. */
    private void alcanza() {
        int w = (int) Math.ceil(LX / 8), h = (int) Math.ceil(LY / 8);
        boolean[] ya = new boolean[w * h];
        int[] cola = new int[w * h];
        int a = 0, b = 0, c0 = celda(entra[0], entra[1]);
        ya[c0] = true;
        cola[b++] = c0;
        while (a < b) {
            int k = cola[a++], x = k % w, y = k / w;
            for (int i = 0; i < 4; i++) {
                int X = x + (i == 0 ? 1 : i == 1 ? -1 : 0), Y = y + (i == 2 ? 1 : i == 3 ? -1 : 0), n = Y * w + X;
                if (X < 0 || Y < 0 || X >= w || Y >= h || ya[n] || !libre(X * 8 + 4, Y * 8 + 4, null)) continue;
                ya[n] = true;
                cola[b++] = n;
            }
        }
        for (int i = puestos.size() - 1; i >= 0; i--) {
            Puesto u = puestos.get(i);
            int x = (int) Math.floor(u.ex / 8), y = (int) Math.floor(u.ey / 8);
            boolean llega = false;
            for (int k = -1; k <= 1; k++) for (int l = -1; l <= 1; l++) {
                int X = x + k, Y = y + l;
                llega |= u.ex > 3 && u.ey > 3 && u.ex < LX - 3 && u.ey < LY - 3 && X >= 0 && Y >= 0 && X < w && Y < h && ya[Y * w + X];
            }
            if (!llega) puestos.remove(i);
        }
    }

    private void cerca() {
        int b = 0xfff8f0;
        for (int l = 0; l < 2; l++) {
            double largo = l == 0 ? LY : LX;
            for (double a = 4; a < largo - 6; a += 13) {
                if (l == 0 && Math.abs(a + 4 - (LY - 46)) < 28) continue;
                if ((int) (a / 13) % 14 == 0) obj();
                else parte();
                if (l == 0) {
                    caja(1, a, 0, 4, a + 8, 30, b, 0xffffff);
                    caja(1, a + 2, 30, 4, a + 6, 34, b, 0xffffff);
                } else {
                    caja(a, 1, 0, a + 8, 4, 30, b, 0xffffff);
                    caja(a + 2, 1, 30, a + 6, 4, 34, b, 0xffffff);
                }
            }
            obj();
            for (int i = 0; i < 2; i++) {
                if (l == 0) {
                    caja(0, 0, 10 + i * 12, 1.2, LY - 76, 14 + i * 12, 0xe4dcd8);
                    caja(0, LY - 16, 10 + i * 12, 1.2, LY, 14 + i * 12, 0xe4dcd8);
                } else caja(0, 0, 10 + i * 12, LX, 1.2, 14 + i * 12, 0xe4dcd8);
            }
        }
        for (int l = -1; l <= 1; l += 2) {          // arco de bugambilia
            obj();
            for (int i = 0; i < 9; i++) v.bola(5, LY - 46 + l * 29, 4 + i * 9, 7.5, i % 3 == 0 ? 0xf05ca8 : i % 2 == 0 ? 0x4c9c48 : 0x58a850);
        }
        for (int i = 0; i < 17; i++) {
            if (i % 8 == 0) obj();
            double a = PI * i / 16;
            v.bola(5, LY - 46 + 28 * Math.cos(a), 78 + 32 * Math.sin(a), 8, i % 2 == 0 ? 0xf05ca8 : i % 3 == 0 ? 0xff8cc4 : 0x58a850);
        }
        entra[0] = 24;
        sale[0] = -2;
    }

    int canto(double a, double z, boolean x) {
        if (suelo != PASTO) return super.canto(a, z, x);
        if (z > -4 - 1.6 * Math.sin(a * .7) - Math.sin(a * .31)) return x ? 0x4c8c3c : 0x62a848;
        return oscuro(Lugares.ruido(a / 5, z / 3) > 225 ? 0xb89878 : tierra, x ? .3 : .08);
    }

    private void pieza(Pieza c) {
        p = c;
        c.desde = grupo() + 1;
        v.plano = v.brilla = false;
        arma(c.de().clave);
        v.plano = v.brilla = false;
        c.hasta = grupo();
    }

    void mueve() {
        pulso = .78 + .14 * Math.sin(t * 3.1) + .08 * Math.sin(t * 7.7);
        for (int i = 0; i < cosas.size(); i++) {
            p = cosas.get(i);
            p.vDesde = grupo() + 1;
            if (i == enMano) {
                arma(p.de().clave);
                v.plano = v.brilla = false;
            }
            vive(p.de().clave);
            v.plano = v.brilla = false;
            p.vHasta = grupo();
        }
    }

    // ---------------------------------------------------------------- acomodar

    /** El mueble que se ve en ese pixel, o -1. */
    int cual(int x, int y) {
        if (x < 0 || y < 0 || x >= W || y >= H) return -1;
        int k = vivo.id[y * W + x] >> 4, f = q.id[y * W + x] >> 4;
        for (int i = cosas.size() - 1; i >= 0; i--) {
            Pieza c = cosas.get(i);
            if (k >= c.vDesde && k <= c.vHasta || i != enMano && k == f && k >= c.desde && k <= c.hasta) return i;
        }
        return -1;
    }

    private double afX, afY;
    private double[] antes;

    /** El punto del piso que se ve en ese pixel. */
    private double[] enPiso(double x, double y) {
        double s = (x - OX) / .70711, p = (y - OY) / .35355;
        return new double[]{(p + s) / 2, (p - s) / 2};
    }

    /** Empieza a mover el mueble i desde ese pixel. */
    void agarra(int i, double x, double y) {
        escogido = enMano = i;
        Pieza c = cosas.get(i);
        antes = new double[]{c.x, c.y, c.z, c.rot};
        cabe = true;
        if (c.de().tipo == PARED) {
            afX = x - sx(c.x, c.y);
            afY = y - sy(c.x, c.y, c.z);
        } else {
            double[] q = enPiso(x, y);
            afX = q[0] - c.x;
            afY = q[1] - c.y;
        }
        rehaz();
    }

    void lleva(double x, double y) {
        if (enMano < 0) return;
        Pieza c = cosas.get(enMano);
        Articulo a = c.de();
        if (a.tipo == PARED) {
            double X = x - afX, Y = y - afY, m = largo(c) / 2;
            c.rot = X < OX ? 0 : 1;
            double l = c.rot == 0 ? LY : LX, k = redondo(Math.abs(X - OX) / .70711, 5);
            k = Math.max(m + 2, Math.min(l - m - 2, k));
            c.x = c.rot == 0 ? 0 : k;
            c.y = c.rot == 0 ? k : 0;
            c.z = Math.max(12, Math.min(alto - a.alto - 6, redondo((OY + Math.abs(X - OX) * .5 - Y) / .86603, 4)));
        } else {
            double[] q = enPiso(x, y);
            c.x = redondo(q[0] - afX - c.medioX(), 10) + c.medioX();
            c.y = redondo(q[1] - afY - c.medioY(), 10) + c.medioY();
            c.x = Math.max(c.medioX(), Math.min(LX - c.medioX(), c.x));
            c.y = Math.max(c.medioY(), Math.min(LY - c.medioY(), c.y));
            c.z = a.tipo == TECHO ? a.z : apoyo(c, enMano);
        }
        cabe = cabe(c, enMano);
    }

    /** Lo deja ahi; si no cabe, lo regresa a donde estaba. Lo que traia encima se va con el. */
    boolean suelta() {
        if (enMano < 0) return false;
        Pieza c = cosas.get(enMano);
        boolean queda = cabe;
        double dx = c.x - antes[0], dy = c.y - antes[1];
        if (!queda) {
            c.x = antes[0];
            c.y = antes[1];
            c.z = antes[2];
            c.rot = (int) antes[3];
        } else if (c.de().tapa > 0) for (Pieza o : cosas) if (o != c && o.de().tipo == CHICO && o.z == c.de().tapa && Math.abs(o.x - antes[0]) <= c.medioX() && Math.abs(o.y - antes[1]) <= c.medioY()) {
            o.x += dx;
            o.y += dy;
        }
        enMano = -1;
        cabe = true;
        asienta();
        rehaz();
        return queda;
    }

    /** Baja al piso lo que se quedo volando. */
    private void asienta() {
        for (int i = 0; i < cosas.size(); i++) if (cosas.get(i).de().tipo == CHICO) cosas.get(i).z = apoyo(cosas.get(i), i);
    }

    void quita(int i) {
        cosas.remove(i);
        enMano = escogido = estrena = -1;
        asienta();
        rehaz();
    }

    /** Tras cambiar de casa: deja lo que cabe, busca lugar a lo demas y regresa lo que no cupo. */
    int[] acomoda() {
        List<Pieza> todo = new ArrayList<Pieza>(cosas), sobra = new ArrayList<Pieza>();
        cosas.clear();
        for (int vuelta = 0; vuelta < 2; vuelta++) for (Pieza c : todo) if ((c.de().tipo == CHICO) == (vuelta == 1)) {
            if (c.de().tipo == CHICO) c.z = apoyo(c, -1);
            if (c.de().tipo != PARED || alto <= 0 || c.z + c.de().alto < alto) if (cabe(c, -1)) {
                cosas.add(c);
                continue;
            }
            sobra.add(c);
        }
        int n = 0;
        int[] fuera = new int[sobra.size()];
        for (Pieza c : sobra) if (compra(c.que) < 0) fuera[n++] = c.que;
        int[] l = new int[n];
        System.arraycopy(fuera, 0, l, 0, n);
        rehaz();
        return l;
    }

    private static double redondo(double a, double b) { return Math.rint(a / b) * b; }

    /** Lo que mide de largo en la pared. */
    private double largo(Pieza c) { return c.de().clave.equals("neon") ? (nombre.length() * 6 - 1) * NEON : c.de().ancho; }

    private static final double NEON = 2.9;

    private static boolean enciman(Pieza a, Pieza b, double deja) {
        return Math.abs(a.x - b.x) < a.medioX() + b.medioX() - deja && Math.abs(a.y - b.y) < a.medioY() + b.medioY() - deja;
    }

    /** A que altura queda: encima de una mesa o en el piso. */
    private double apoyo(Pieza c, int yo) {
        if (c.de().tipo != CHICO) return 0;
        for (int i = 0; i < cosas.size(); i++) {
            Pieza o = cosas.get(i);
            if (i != yo && o.de().tapa > 0 && Math.abs(o.x - c.x) <= o.medioX() - 6 && Math.abs(o.y - c.y) <= o.medioY() - 6) return o.de().tapa;
        }
        return 0;
    }

    boolean cabe(Pieza c, int yo) {
        int ti = c.de().tipo;
        if (ti == PARED) {
            if (alto <= 0) return false;
            double l = c.rot == 0 ? LY : LX, k = c.rot == 0 ? c.y : c.x, m = largo(c) / 2;
            if (k - m < 0 || k + m > l) return false;
            if (c.rot == 0 && k + m > LY - 78 && k - m < LY - 14 && c.z < 114) return false;
            for (int i = 0; i < cosas.size(); i++) {
                Pieza o = cosas.get(i);
                if (i == yo || o.de().tipo != PARED || o.rot != c.rot) continue;
                if (Math.abs((c.rot == 0 ? o.y : o.x) - k) < m + largo(o) / 2 && c.z < o.z + o.de().alto && o.z < c.z + c.de().alto) return false;
            }
            return true;
        }
        if (c.x - c.medioX() < -.1 || c.y - c.medioY() < -.1 || c.x + c.medioX() > LX + .1 || c.y + c.medioY() > LY + .1) return false;
        if (ti == TECHO) return alto > 0;
        if (ti != TAPETE && c.x - c.medioX() < 44 && c.y + c.medioY() > LY - 74 && c.y - c.medioY() < LY - 18) return false;
        for (int i = 0; i < cosas.size(); i++) {
            Pieza o = cosas.get(i);
            int k = o.de().tipo;
            if (i == yo || k == PARED || k == TECHO || (k == TAPETE) != (ti == TAPETE)) continue;
            if (ti == CHICO && c.z > 0 && o.de().tapa == c.z && k != CHICO) continue;
            if (k == CHICO && ti != CHICO && o.z > 0) continue;
            if (k == CHICO && ti == CHICO && o.z != c.z) continue;
            if (enciman(c, o, 1)) return false;
        }
        return true;
    }

    /** Le busca lugar a algo nuevo; regresa su numero, o -1 si ya no cabe. */
    int compra(int que) {
        Articulo a = MERCADO[que];
        Pieza mejor = null;
        double premio = -1e9;
        for (int rot = 0; rot < (a.tipo == TAPETE ? 2 : a.tipo == TECHO || a.tipo == CHICO ? 1 : 2); rot++) {
            Pieza c = new Pieza(que, 0, 0, a.z, rot);
            if (a.tipo == PARED) {
                double l = rot == 0 ? LY : LX, m = largo(c) / 2;
                for (double k = m + 8; k < l - m - 4; k += 6) {
                    c.x = rot == 0 ? 0 : k;
                    c.y = rot == 0 ? k : 0;
                    double f = -Math.abs(k - l / 2) + (rot == 1 ? 4 : 0);
                    if (f > premio && cabe(c, -1)) {
                        premio = f;
                        mejor = new Pieza(que, c.x, c.y, c.z, rot);
                    }
                }
                continue;
            }
            for (double x = c.medioX(); x <= LX - c.medioX() + .1; x += 10) for (double y = c.medioY(); y <= LY - c.medioY() + .1; y += 10) {
                c.x = x;
                c.y = y;
                c.z = a.tipo == TECHO ? a.z : apoyo(c, -1);
                boolean pared = a.tipo == SUELO && a.fondo < 60;
                double f = pared ? -(rot == 0 ? x - c.medioX() : y - c.medioY()) * 2 - Math.abs(rot == 0 ? y - LY * .4 : x - LX / 2) * .3 : -Math.hypot(x - LX * .55, y - LY * .5);
                if (c.z > 0 && a.tipo == CHICO) f += 300;
                if (f > premio && cabe(c, -1)) {
                    premio = f;
                    mejor = new Pieza(que, x, y, c.z, rot);
                }
            }
        }
        if (mejor == null) return -1;
        cosas.add(mejor);
        rehaz();
        return cosas.size() - 1;
    }

    /** Lo gira un cuarto de vuelta, moviendolo tantito si hace falta. */
    boolean voltea(int i) {
        Pieza c = cosas.get(i);
        double x = c.x, y = c.y, z = c.z;
        int rot = c.rot;
        if (c.de().tipo == PARED) {
            c.rot = 1 - rot;
            double l = c.rot == 0 ? LY : LX, m = largo(c) / 2;
            for (double k = m + 4; k < l - m; k += 5) {
                c.x = c.rot == 0 ? 0 : k;
                c.y = c.rot == 0 ? k : 0;
                if (cabe(c, i)) {
                    rehaz();
                    return true;
                }
            }
        } else for (int g = 1; g < 4; g++) {
            c.rot = (rot + g) % 4;
            for (int d = 0; d <= 60; d += 10) for (int k = 0; k < (d == 0 ? 1 : 8); k++) {
                c.x = x + new int[]{1, 0, -1, 0, 1, -1, -1, 1}[k] * d;
                c.y = y + new int[]{0, 1, 0, -1, 1, 1, -1, -1}[k] * d;
                if (cabe(c, i)) {
                    rehaz();
                    return true;
                }
            }
        }
        c.x = x;
        c.y = y;
        c.z = z;
        c.rot = rot;
        return false;
    }

    /** Su monito va a estrenar el mueble i. */
    int estrena = -1;

    double ganas(Ser s, Puesto u) {
        if (s == mio && estrena >= 0 && estrena < cosas.size()) {
            Pieza c = cosas.get(estrena);
            if (Math.abs(u.x - c.x) < c.medioX() + 46 && Math.abs(u.y - c.y) < c.medioY() + 46 && u.que != CELULAR && u.que != PLATICA) return 1e6;
        }
        if (u.que == CELULAR || u.que == PLATICA) return .4;
        return u.que == DUERME ? s != mio ? 0 : noche > .6 ? 5 : .25 : 1;
    }

    /** Manda a su monito a lo que acaba de comprar. */
    void antoja(int i) {
        estrena = i;
        if (mio.via == null) mio.hasta = Math.min(mio.hasta, t + .7);
    }

    void termina(Ser s, Puesto u) { }

    void sobrePiso() {
        int i = enMano >= 0 ? enMano : escogido;
        if (i < 0 || i >= cosas.size()) return;
        Pieza c = cosas.get(i);
        if (c.de().tipo == PARED) return;
        boolean mano = enMano >= 0;
        int tono = !mano ? 0xfff0a0 : cabe ? 0x58e070 : 0xff4858;
        double x0 = c.x - c.medioX(), x1 = c.x + c.medioX(), y0 = c.y - c.medioY(), y1 = c.y + c.medioY();
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int k = y * W + x;
            if (!piso[k]) continue;
            double s = (x + .5 - OX) / .70711, p = (y + .5 - OY) / .35355, X = (p + s) / 2, Y = (p - s) / 2;
            if (X > LX || Y > LY) continue;
            if (X > x0 && X < x1 && Y > y0 && Y < y1) px[k] = Lienzo.mix(px[k], tono, Math.min(Math.min(X - x0, x1 - X), Math.min(Y - y0, y1 - Y)) < 2.4 ? .95 : mano ? .5 : .2);
            else if (mano && (X % 30 < 1 || Y % 30 < 1)) px[k] = Lienzo.mix(px[k], 0xffffff, .3);
        }
    }

    // ---------------------------------------------------------------- medidas de la pieza

    private double giro() { return p.rot * PI / 2; }

    private double wx(double lx, double ly) { return p.x + (p.rot == 0 ? lx : p.rot == 1 ? -ly : p.rot == 2 ? -lx : ly); }
    private double wy(double lx, double ly) { return p.y + (p.rot == 0 ? ly : p.rot == 1 ? lx : p.rot == 2 ? -ly : -lx); }

    private void en(double lx, double ly, double lz, double g, double e) { obj(wx(lx, ly), wy(lx, ly), p.z + lz, giro() + g, e); }
    private void aqui() { en(0, 0, 0, 0, 1); }

    private void pisa(double x0, double y0, double x1, double y1, double h) {
        if (muestra || p.z > 10) return;
        double a = wx(x0, y0), b = wy(x0, y0), c = wx(x1, y1), d = wy(x1, y1);
        huella(Math.min(a, c), Math.min(b, d), Math.max(a, c), Math.max(b, d), h);
    }

    private Puesto sitio(double lx, double ly, double lz, double g, int que, double ex, double ey) { return pon(wx(lx, ly), wy(lx, ly), lz, giro() + g, que, wx(ex, ey), wy(ex, ey)); }
    private Puesto sitio(double lx, double ly, double g, int que) { return sitio(lx, ly, 0, g, que, lx, ly); }

    private void alumbra(double lx, double ly, double lz, int c, double radio, double f, int cuando) { foco(wx(lx, ly), wy(lx, ly), p.z + lz, c, radio, f, cuando); }
    private void brillo(double lx, double ly, double lz, int c, double radio, double f, int cuando) { if (!muestra) halo(wx(lx, ly), wy(lx, ly), p.z + lz, c, radio, f, cuando); }

    private static double[] d(double x, double y, double z) { return new double[]{x, y, z}; }

    private int sentados() { return hayTele ? TELE : SIENTA; }

    private static final int ORO = 0xe8b448, METALITO = 0xc8ccd8, MADERA = 0xa86c3c, MADERA2 = 0xc08450, ROSA = 0xffc4d8, NUBE = 0xfdf2f6;

    // ---------------------------------------------------------------- los muebles

    private void sienta(double lx, double ly, double fuera, int que) { sitio(lx, ly, 0, 0, que, fuera, ly).dura(16); }

    /** Respaldo, brazos y cojines de nube. */
    private void nube(double m, int cojines) {
        aqui();
        caja(-24, -m + 4, 0, 22, m - 4, 7, oscuro(ROSA, .25));
        parte();
        caja(-22, -m, 5, 23, m, 13, NUBE, NUBE);
        parte();
        int n = (int) Math.round(m / 9);
        for (int i = 0; i <= n; i++) {
            double u = i / (double) n * 2 - 1, r = 12 + 5.5 * (1 - u * u) + (i % 2) * 1.5;
            v.bola(-17, u * (m - 4), 22 + 10 * (1 - u * u), r * .92, i % 2 == 0 ? NUBE : 0xffffff);
        }
        caja(-26, -m + 2, 5, -12, m - 2, 24, NUBE);
        for (int l = -1; l <= 1; l += 2) {
            parte();
            v.bola(-6, l * (m - 1), 15, 10.5, 0xffffff);
            v.bola(8, l * (m - 1), 14, 10, NUBE);
            v.bola(18, l * (m - 1), 12, 8, 0xffffff);
        }
        double a = (2 * m - 20) / cojines;
        for (int i = 0; i < cojines; i++) {
            parte();
            v.elipse(5, -m + 10 + a * (i + .5), 13, 18, a * .53, 4.6, ROSA);
        }
        pisa(-26, -m - 8, 25, m + 8, 30);
    }

    /** Cama con la cabecera atras: m es la mitad del ancho. */
    private void cama(double m, int madera, int sabana, final int cobija, final Dibujo d, double x1) {
        aqui();
        caja(-x1, -m, 5, x1, m, 13, madera, claro(madera, .12));
        for (int i = 0; i < 4; i++) caja(i < 2 ? -x1 : x1 - 5, i % 2 == 0 ? -m : m - 5, 0, i < 2 ? -x1 + 5 : x1, i % 2 == 0 ? -m + 5 : m, 6, oscuro(madera, .2));
        parte();
        caja(-x1 + 3, -m + 2, 12, x1 - 1, m - 2, 21, sabana, sabana);
        parte();
        caja(-x1 * .3, -m + .5, 10, x1, m - .5, 23.5, (x, y, z) -> {
            if (x < .04 && z > .99) return claro(cobija, .5);
            return z > .99 ? d.color(1 - y, x) : x > .99 ? d.color(1 - y, 1 + (1 - z) * .2) : oscuro(d.color(z * .2, x), .06);
        });
        pisa(-x1, -m, x1, m, 24);
    }

    private void telecita(double alto, int mueble) {
        aqui();
        caja(-10, -15, 0, 8, 15, alto, mueble, claro(mueble, .12));
        for (int i = 0; i < 2; i++) caja(8, -14 + i * 14.5, 3, 9, -.5 + i * 14.5, alto - 3, claro(mueble, .1));
        parte();
        caja(-10, -18, alto, 9, 18, alto + 29, 0xc8503c, 0xe07058);
        caja(9, -15.5, alto + 3, 10, 9.5, alto + 26, 0x2a2434);
        parte();
        v.bola(10, 13.5, alto + 21, 2, ORO);
        v.bola(10, 13.5, alto + 14, 2, 0xf6f0ee);
        v.tubo(d(-1, 0, alto + 29), d(-3, 10, alto + 44), .8, .6, METALITO);
        v.tubo(d(-1, 0, alto + 29), d(-3, -10, alto + 44), .8, .6, METALITO);
    }

    /** Lo que pasan en la tele: 48 por 28 puntos; cada canal con lo suyo. */
    private int canal(int cual, double s, double u, double w) {
        int x = (int) (u * 48), y = (int) (w * 28);
        switch ((cual % 7 + 7) % 7) {
            case 0: {        // futbol
                int e = ((x + (int) (s * 3)) / 6 & 1) == 0 ? 0x48a84c : 0x58b85c;
                if (Math.abs(x - 24) < 1 || Math.abs(Math.hypot(x - 24, y - 14) - 6) < .7) e = 0xd8f0d0;
                for (int i = 0; i < 6; i++) if (Math.abs(x - 24 - (i % 3 - 1) * 13 - 6 * Math.sin(s + i * 2)) < 1.2 && Math.abs(y - 8 - i / 3 * 11 - 2 * Math.sin(s * 1.4 + i)) < 2.2) e = i % 2 == 0 ? 0xf8f8f8 : 0xe83c3c;
                return Math.hypot(x - 24 - 19 * Math.sin(s * .9), y - 14 - 9 * Math.sin(s * 1.7)) < 1.3 ? 0xffe040 : e;
            }
            case 1: {        // el gato
                int e = y > 20 ? 0x68c060 : 0x80d0f4;
                double b = x - 24 - 10 * Math.sin(s), c = y - 15 + 5 * Math.abs(Math.sin(s * 3));
                if (Math.hypot(b, c) < 6 || Math.abs(Math.abs(b) - 4) < 1.8 && c < -3 && c > -9 + Math.abs(Math.abs(b) - 4)) e = Math.abs(Math.abs(b) - 2.5) < .8 && Math.abs(c + 1) < 1.5 ? 0x201018 : 0xf09840;
                return e;
            }
            case 2: {        // noticias
                int e = y > 21 ? (y > 24 ? ((x + (int) (s * 8)) % 5 < 3 ? 0xffffff : 0xc83444) : 0xc83444) : x > 28 && x < 45 && y > 3 && y < 15 ? ((x * 3 + y * 5) % 7 < 2 ? 0x60c0f0 : 0x2c5ca8) : 0x283878;
                if (Math.hypot(x - 15, y - 9) < 4.5) e = y < 7 ? 0x4a2c20 : 0xe8b48c;
                if (y > 13 && y < 22 && Math.abs(x - 15) < 7) e = 0xd8dce8;
                return e;
            }
            case 3: {        // espacio
                int e = Lugares.ruido(x + Math.floor(s * 6), y) > 250 ? 0xffffff : 0x10143c;
                if (Math.hypot(x - 36, y - 20) < 9) e = (x + y) % 5 < 2 ? 0xc068d8 : 0xa050c0;
                double b = x - 14 - 3 * Math.sin(s), c = y - 12 - 2 * Math.cos(s * 1.3);
                return Math.abs(c) < 2.4 - Math.abs(b) * .2 && Math.abs(b) < 7 ? 0xf0f0f8 : b < -6 && b > -11 && Math.abs(c) < 1.2 ? 0xffa030 : e;
            }
            case 4: {        // barras
                return new int[]{0xf0f0f0, 0xf0d840, 0x48d8e0, 0x58d058, 0xe050c8, 0xe84848, 0x4858e0}[Math.min(6, x / 7)];
            }
            case 5: {        // nave de videojuego
                int e = 0x181030;
                for (int i = 0; i < 8; i++) if (Math.abs(x - 6 - i % 4 * 10 - 3 * Math.sin(s * 2)) < 2.6 && Math.abs(y - 5 - i / 4 * 6) < 1.8) e = i < 4 ? 0x70f080 : 0xff70b0;
                double n = 24 + 16 * Math.sin(s * 1.1);
                if (Math.abs(x - n) < 3 - (25 - y) * .8 && y > 21) e = 0x50d8ff;
                return Math.abs(x - n) < 1 && y < 21 && (y + (int) (s * 30)) % 9 < 3 ? 0xffe060 : e;
            }
            default: {       // corazon
                double b = Math.abs(x - 24) / 8., c = (13 - y) / 8., k = b * b + c * c - 1, z = 1 + .15 * Math.abs(Math.sin(s * 4));
                return Math.pow(k * z, 3) - b * b * c * c * c < 0 ? 0xff5078 : (x + y + (int) (s * 4)) % 8 < 4 ? 0xffd0dc : 0xffe0e8;
            }
        }
    }

    private void pantalla(double x, double y0, double z0, double y1, double z1, final int canal, final double s) {
        v.brilla = v.plano = true;
        caja(x - .5, y0, z0, x, y1, z1, (a, b, c) -> a < .99 ? 0x1c1830 : canal(canal, s, 1 - b, 1 - c));
        v.brilla = v.plano = false;
    }

    private static final int[] FIESTA = {0xff4fa0, 0x48d8f0, 0xffd050, 0x8a5cf0, 0x70e070, 0xff8040};

    private void arma(String k) {
        switch (k) {
            // ---------------- nube
            case "nubeSofa":
                nube(50, 3);
                sienta(5, -22, 48, sentados());
                sienta(5, 22, 48, sentados());
                break;
            case "nubeSillon":
                nube(22, 1);
                sienta(5, 0, 48, sentados());
                break;
            case "nubeCama": {
                final int c = 0x9c8cdc;
                cama(38, NUBE, 0xffffff, c, (u, w) -> {
                    double x = (u * 5 + Math.floor(w * 6) * .5) % 1 - .5, y = w * 6 % 1 - .5;
                    return Math.abs(x) + Math.abs(y) < .24 || Math.abs(x) < .07 && Math.abs(y) < .36 || Math.abs(y) < .07 && Math.abs(x) < .36 ? 0xfff0a8 : c;
                }, 57);
                parte();
                for (int l = -1; l <= 1; l += 2) v.elipse(-39, l * 17, 24, 11, 15, 5, l < 0 ? ROSA : 0xffffff);
                parte();
                for (int i = 0; i < 7; i++) v.bola(-57, -36 + i * 12, 24 + 13 * Math.sin(PI * (i + .6) / 7.2), 11 + i % 2 * 2, i % 2 == 0 ? NUBE : 0xffffff);
                caja(-60, -38, 8, -52, 38, 28, NUBE);
                sitio(26, 0, 32, 0, DUERME, 20, 60).dura(24);
                cobija = c;
                break;
            }
            case "luna":
                aqui();
                v.cilindro(0, 0, 0, 3, 13, 12, MADERA, MADERA2);
                v.tubo(d(-3, 0, 3), d(-8, 0, 30), 1.4, 1.4, ORO);
                v.tubo(d(-8, 0, 30), d(-4, 0, 42), 1.4, 1.4, ORO);
                parte();
                v.brilla = noche > 0;
                v.elipse(0, 0, 56, 17, 17, 17, 0xfff2c8, (x, y, z) -> Math.hypot(y - .3, z - .35) < .22 || Math.hypot(y + .4, z + .1) < .28 || Math.hypot(y - .15, z + .5) < .17 || Math.hypot(x - .2, z - .75) < .16 || Math.hypot(y + .15, z - .5) < .1 ? 0xe8d4a0 : 0xfff2c8);
                v.brilla = false;
                pisa(-11, -11, 11, 11, 20);
                alumbra(0, 0, 60, 0xffe0a0, 210, .95, DE_NOCHE);
                brillo(0, 0, 56, 0xffe8b0, 52, .5, DE_NOCHE);
                break;
            case "guijarro":
                aqui();
                for (int i = 0; i < 3; i++) v.tubo(d(new int[]{-9, -5, 10}[i], new int[]{-15, 15, -1}[i], 0), d(new int[]{-8, -4, 9}[i], new int[]{-14, 14, -1}[i], 13), 3, 4, 0xe0c0a0);
                parte();
                v.elipse(0, 0, 14.5, 20, 28, 3.2, 0xf4f0f6, (x, y, z) -> Math.abs(Math.sin(y * 4 + 2 * Math.sin(x * 5))) < .09 ? 0xc8c0d4 : 0xf8f4fa);
                pisa(-18, -25, 18, 25, 17);
                break;
            case "ajoloteTapete": {
                final int r1 = 0xffa8c4, r2 = 0xff7ca4;
                aqui();
                v.elipse(0, -12, .5, 27, 36, 3.6, r1);
                v.elipse(0, -12, 1.4, 17, 27, 3.4, 0xffc8d8);
                for (int i = 0; i < 4; i++) v.tubo(d(i % 2 == 0 ? -20 : 20, i < 2 ? -30 : 4, 1.5), d(i % 2 == 0 ? -35 : 35, i < 2 ? -36 : 8, 1.5), 5.5, 4.5, r1);
                parte();
                v.tubo(d(0, -44, 1.5), d(6, -60, 1.5), 7, 2, r2);
                parte();
                for (int l = -1; l <= 1; l += 2) for (int i = 0; i < 3; i++) v.tubo(d(l * 18, 28 + i * 7, 4), d(l * (36 - i * 3), 18 + i * 15, 8 - i), 3.4, 1.6, r2);
                parte();
                v.elipse(0, 36, 4, 25, 21, 7, 0xffb8d0, (x, y, z) -> {
                    if (Math.hypot(Math.abs(x) - .52, y - .1) < .11) return 0x2a1420;
                    if (Math.hypot(Math.abs(x) - .68, y + .2) < .1) return r2;
                    return Math.abs(y + .32 - x * x * 1.4) < .05 && Math.abs(x) < .32 ? 0x8c3450 : 0xffb8d0;
                });
                break;
            }
            case "puff": {
                aqui();
                v.elipse(0, 0, 9, 18, 18.5, 10, 0x58b8b0, (x, y, z) -> Math.abs(Volumen.seno(Volumen.angulo(y, x) * 3)) < .1 ? 0x3c948c : 0x58b8b0);
                v.elipse(-9, 0, 17, 9, 14, 8, 0x68c8c0);
                v.bola(0, 0, 19, 2, 0xffd050);
                pisa(-16, -16, 16, 16, 18);
                sienta(4, 0, 40, sentados());
                break;
            }
            case "tocador":
                aqui();
                for (int i = 0; i < 4; i++) caja(i < 2 ? -13 : 9, i % 2 == 0 ? -31 : 28, 0, i < 2 ? -10 : 12, i % 2 == 0 ? -28 : 31, 22, ORO);
                parte();
                caja(-14, -32, 22, 13, 32, 33, 0xfff0f4, 0xffffff);
                for (int i = 0; i < 2; i++) {
                    caja(13, -30 + i * 31, 24, 13.8, -1 + i * 31, 31, ROSA);
                    v.bola(14.5, -15.5 + i * 31, 27.5, 1.4, ORO);
                }
                parte();
                caja(-14, -28, 33, -10, 28, 78, (x, y, z) -> {
                    if (x < .99) return 0xf0c8d4;
                    if (y < .09 || y > .91 || z < .1 || z > .9) return 0xfff0f4;
                    double f = ((1 - y) * 1.2 + z * .8) % 1;
                    return f > .3 && f < .38 || f > .44 && f < .47 ? 0xf4fcff : Lienzo.mix(0xa8cce0, 0xd4e8f0, z);
                });
                parte();
                v.brilla = noche > 0;
                for (int i = 0; i < 12; i++) {
                    double y = i < 4 ? -25.5 : i < 8 ? 25.5 : -12.75 + (i - 8) * 8.5, z = i < 8 ? 41 + i % 4 * 10.5 : 75.5;
                    v.bola(-9, y, z, 2.1, v.brilla ? 0xfff4c8 : 0xfff8e8);
                }
                v.brilla = false;
                aqui();
                v.cilindro(3, -18, 33, 40, 2.4, 2.4, 0xe86a8c, 0xffc0d0);
                v.cilindro(-2, -24, 33, 43, 2, 1.4, 0x8a5cf0, ORO);
                v.cilindro(5, 20, 33, 36, 4.5, 4.5, 0xf0c0d0, 0xffe8f0);
                v.elipse(5, 20, 38, 3.5, 3.5, 3, 0xffffff);
                pisa(-14, -32, 13, 32, 33);
                sitio(36, 0, PI, ESPEJO).dura(9);
                alumbra(14, 0, 62, 0xffe0b8, 110, .7, DE_NOCHE);
                brillo(-9, 0, 62, 0xffe8c0, 40, .3, DE_NOCHE);
                break;
            // ---------------- gamer
            case "setup":
                aqui();
                for (int l = -1; l <= 1; l += 2) {
                    caja(-40, l * 46 - 2, 0, -36, l * 46 + 2, 30, 0x2a2834);
                    caja(-14, l * 46 - 2, 0, -10, l * 46 + 2, 30, 0x2a2834);
                }
                parte();
                caja(-43, -53, 29.5, -8, 53, 33, 0x2e2c3a, 0x3a3848);
                parte();
                for (int l = 0; l < 2; l++) {
                    caja(-36, -24 + l * 40, 33, -31, -14 + l * 40, 40, 0x1c1a24);
                    caja(-36, -40 + l * 40, 38, -32, -2 + l * 40, 63, 0x1c1a24, 0x2e2c3a);
                }
                parte();
                caja(-41, 41, 33, -14, 52, 62, 0x1c1a24, 0x2e2c3a);
                parte();
                caja(-22, -22, 33, -12, 8, 34.4, (x, y, z) -> z > .9 ? FIESTA[(int) (y * 11 + x * 3) % 6] : 0x1c1a24);
                caja(-20, 14, 33, -13, 19, 35, 0xf6f0ee);
                en(14, -4, 0, PI, 1);
                for (int i = 0; i < 5; i++) v.tubo(d(0, 0, 4), d(13 * Math.cos(i * 1.256), 13 * Math.sin(i * 1.256), 2), 1.8, 1.8, 0x2a2834);
                v.cilindro(0, 0, 4, 12, 2, 2, METALITO, METALITO);
                parte();
                caja(-13, -14, 11, 13, 14, 16.5, 0x24222e, 0x343244);
                parte();
                caja(-18, -13, 16, -13, 13, 50, (x, y, z) -> x < .01 ? Math.abs(Math.abs(y - .5) - .28) < .07 ? 0xff4fa0 : Math.abs(y - .5) < .12 && Math.abs(z - .7) < .07 ? 0xffffff : 0x24222e : 0x343244);
                caja(-17.5, -9, 48, -13, 9, 56, 0x24222e, 0x343244);
                pisa(-43, -53, -8, 53, 33);
                pisa(-2, -20, 30, 12, 26);
                sitio(14, -4, 0, PI, COMPU, 20, -44).dura(22);
                alumbra(-20, 0, 46, 0xb878ff, 130, .7, SIEMPRE);
                brillo(-36, 0, 52, 0xa060ff, 62, .28, SIEMPRE);
                brillo(-20, 46, 46, 0x48d8f0, 26, .3, SIEMPRE);
                break;
            case "maquinita": {
                aqui();
                Volumen.Tela lado = (x, y, z) -> y > .99 || y < .01 ? Math.abs(z - .5 - .35 * Math.sin(x * 5)) < .09 ? 0xffd050 : Math.abs(z - .62 - .35 * Math.sin(x * 5)) < .05 ? 0xff4fa0 : 0x3c2c94 : 0x2c2070;
                caja(-22, -19, 0, 18, 19, 34, lado);
                caja(-22, -19, 34, -2, 19, 78, lado);
                caja(18, -9, 8, 19, 9, 24, 0x1c1638);
                for (int i = 0; i < 2; i++) caja(19, -6 + i * 8, 12, 19.6, -2 + i * 8, 19, 0xffb040);
                parte();
                caja(-4, -19, 33, 21, 19, 39, 0x1c1638, 0x3a3468);
                v.tubo(d(12, 9, 39), d(13, 9, 45), 1, 1, 0xc8ccd8);
                v.bola(13, 9, 46, 2.7, 0xff3c50);
                for (int i = 0; i < 4; i++) v.cilindro(10 + i % 2 * 5, -4 - i / 2 * 6, 39, 40.6, 2.1, 2.1, FIESTA[i], claro(FIESTA[i], .3));
                parte();
                caja(-22, -20.5, 76, 8, 20.5, 92, 0x2c2070, 0x3c2c94);
                v.brilla = true;
                caja(8, -18.5, 78, 8.6, 18.5, 90, (x, y, z) -> letra("PIXEL", (1 - y) * 21 - 1, (1 - z) * 7 - 1) ? 0xffffff : 0xff4fa0);
                v.brilla = false;
                pisa(-22, -20, 20, 20, 90);
                sitio(42, 0, PI, JUEGA).dura(16);
                alumbra(26, 0, 60, 0x80b0ff, 90, .6, SIEMPRE);
                brillo(6, 0, 84, 0xff60b0, 34, .34, SIEMPRE);
                break;
            }
            case "telesota":
                aqui();
                caja(-12, -52, 3, 12, 52, 18, 0x3a2c48, 0x4c3c5c);
                for (int i = 0; i < 4; i++) caja(i < 2 ? -10 : 7, i % 2 == 0 ? -49 : 46, 0, i < 2 ? -7 : 10, i % 2 == 0 ? -46 : 49, 3, ORO);
                for (int i = 0; i < 3; i++) caja(12, -50 + i * 34, 5, 12.8, -18 + i * 34, 16, 0x4c3c5c);
                parte();
                caja(-4, -34, 18, 7, -14, 22, 0xf6f0ee, 0xffffff);
                caja(7, -30, 19.5, 7.6, -27, 20.5, 0x48d8f0);
                v.cilindro(0, 30, 18, 28, 3.4, 2, 0xff7aa8, 0xff7aa8);
                v.bola(0, 30, 31, 4, 0x58c060);
                parte();
                caja(-5, -12, 18, 3, 12, 22, 0x1c1a24);
                caja(-4, -60, 22, 1, 60, 82, 0x1c1a24, 0x343244);
                pisa(-12, -58, 12, 58, 40);
                alumbra(46, 0, 50, 0x90b8ff, 170, .7, PULSO);
                brillo(2, 0, 52, 0x80a8ff, 86, .16, PULSO);
                break;
            case "teles":
                for (int f = 0; f < 3; f++) for (int i = 0; i < 4; i++) {
                    double y = -64 + i * 32.5 + (f == 1 ? 1.5 : 0), z = f * 30;
                    int c = new int[]{0xe04848, 0xf0b838, 0x48a8b8, 0xe87898, 0x8a70c8, 0xf0e0c8, 0x58b070}[(f * 3 + i * 2) % 7];
                    aqui();
                    caja(-14, y, z, 11, y + 30, z + 29, c, claro(c, .12));
                    parte();
                    caja(11, y + 7, z + 4, 12, y + 28, z + 25, 0x2a2434);
                    v.bola(12, y + 3.6, z + 20, 1.6, 0xfff0c0);
                    v.bola(12, y + 3.6, z + 13, 1.6, 0x2a2434);
                    if (f == 2 && i % 2 == 0) for (int l = -1; l <= 1; l += 2) v.tubo(d(0, y + 15, z + 29), d(-2, y + 15 + l * 9, z + 42), .8, .6, METALITO);
                }
                pisa(-14, -64, 12, 66, 90);
                sitio(48, -18, PI, ADMIRA).dura(10);
                sitio(48, 22, PI, ADMIRA).dura(10);
                alumbra(40, 0, 50, 0xa8c8ff, 150, .7, PULSO);
                brillo(12, 0, 48, 0x90a8ff, 80, .14, PULSO);
                break;
            case "rockola":
                aqui();
                caja(-17, -25, 0, 14, 25, 64, 0x8a3c24, 0x8a3c24);
                caja(-18, -27, 0, 16, 27, 7, 0x5c2418, 0x6c3020);
                parte();
                for (int i = 0; i < 9; i++) {
                    double a = PI * i / 8;
                    v.elipse(-2, 17 * Math.cos(a), 64 + 17 * Math.sin(a), 15, 9, 9, 0xa04c2c);
                }
                pisa(-17, -25, 17, 25, 80);
                sitio(48, -20, PI * .9, BAILA).dura(14);
                sitio(50, 22, -PI * .8, BAILA).dura(14);
                alumbra(34, 0, 50, 0xffa0d0, 140, .8, SIEMPRE);
                brillo(15, 0, 56, 0xffb060, 58, .36, SIEMPRE);
                break;
            case "neon":
                if (muestra) {
                    aqui();
                    v.brilla = v.plano = true;
                    caja(0, -58, 0, 2, 58, 22, (x, y, z) -> rotulo("MI CASA", (1 - y) * 45 - 2, (1 - z) * 9 - 1) ? 0xff9cc8 : rotulo("MI CASA", (1 - y) * 45 - 2.8, (1 - z) * 9 - 1.5) ? 0xb8387c : -1);
                    break;
                }
                neon(p.rot, (p.rot == 0 ? p.y : p.x) - largo(p) / 2, p.z, NEON, nombre, 0xff5aa8, SIEMPRE);
                break;
            case "dj":
                aqui();
                caja(2, -46, 0, 28, 46, 38, 0x26202e, 0x3a3044);
                parte();
                for (int l = -1; l <= 1; l += 2) v.cilindro(15, l * 27, 38, 40.5, 11, 11, 0x8a8c98, 0x14121a, (x, y, z) -> Math.hypot(x, y) < .3 ? 0xff4fa0 : ((int) (Math.hypot(x, y) * 9) & 1) == 0 ? 0x1c1a24 : 0x2c2a36);
                caja(6, -9, 38, 25, 9, 41.5, 0x50545f, 0x6a6e7c);
                for (int i = 0; i < 6; i++) v.bola(10 + i / 3 * 9, -6 + i % 3 * 6, 42.4, 1.4, FIESTA[i]);
                for (int l = -1; l <= 1; l += 2) {
                    aqui();
                    double y = l < 0 ? -78 : 49;
                    caja(0, y, 0, 28, y + 29, 78, 0x1c1a24, 0x2c2a36);
                    for (int i = 0; i < 2; i++) {
                        parte();
                        v.elipse(28, y + 14.5, 22 + i * 32, 2, 11 - i * 2, 11 - i * 2, 0x50545f);
                        v.elipse(29, y + 14.5, 22 + i * 32, 2, 6.5 - i, 6.5 - i, 0xff4fa0);
                    }
                }
                pisa(2, -46, 28, 46, 38);
                pisa(0, -78, 28, -49, 78);
                pisa(0, 49, 28, 78, 78);
                sitio(-16, 0, 0, DJ).dura(24);
                sitio(58, -26, PI * .9, BAILA).dura(14);
                sitio(60, 20, -PI * .85, BAILA).dura(14);
                alumbra(40, 0, 50, 0xc070ff, 160, .7, SIEMPRE);
                break;
            case "disco":
                aqui();
                v.tubo(d(0, 0, 18), d(0, 0, muestra ? 32 : alto + 8 - p.z), .7, .7, 0x50545f);
                v.cilindro(0, 0, 15, 20, 5, 3, 0x50545f, 0x6a6e7c);
                if (!muestra) {
                    sitio(-20, -14, .3, BAILA).dura(14);
                    sitio(20, 12, PI, BAILA).dura(14);
                    sitio(-12, 24, -1, BAILA).dura(14);
                    alumbra(0, 0, -50, 0xe080ff, 170, .7, SIEMPRE);
                    brillo(0, 0, 0, 0xffffff, 40, .4, SIEMPRE);
                }
                break;
            // ---------------- mexico lindo
            case "equipal":
                equipal(0, 0, 0, 0xb86a38);
                sienta(3, 0, 42, sentados());
                break;
            case "talavera":
                aqui();
                v.cilindro(0, 0, 0, 28, 12, 9, 0xc8683c, 0xc8683c);
                v.cilindro(0, 0, 12, 16, 15, 15, 0x2c5ca8, 0xffc83c);
                parte();
                v.cilindro(0, 0, 29, 33, 28, 28, 0x2c5ca8, 0xfaf6ea, (x, y, z) -> {
                    double r = Math.hypot(x, y), a = Volumen.angulo(y, x);
                    if (r > .93) return 0x2c5ca8;
                    if (r > .84) return 0xffc83c;
                    if (r > .6) return Math.sin(a * 12) * .09 + .72 > r && Math.sin(a * 12) > 0 ? 0xe86a3c : Math.sin(a * 12) < -.6 ? 0x3c9c6c : 0xfaf6ea;
                    return r < .1 ? 0xffc83c : r < .13 + .3 * Math.abs(Math.cos(a * 4)) ? 0x2c5ca8 : 0xfaf6ea;
                });
                pisa(-22, -22, 22, 22, 33);
                aqui();
                v.cilindro(0, 0, 33, 41, 4, 5, 0xfaf6ea, 0x2c5ca8);
                for (int i = 0; i < 9; i++) v.bola(5 * Math.cos(i * 2.4) * (i % 3) / 2, 5 * Math.sin(i * 2.4) * (i % 3) / 2, 44 + i % 2 * 3, 2.8, new int[]{0xff6a8c, 0xffc840, 0x58a850}[i % 3]);
                for (int i = 0; i < 4; i++) {
                    double g = i * PI / 2;
                    equipal(-43 * Math.cos(g), -43 * Math.sin(g), g, i % 2 == 0 ? 0xb86a38 : 0xd08848);
                    sitio(-41 * Math.cos(g), -41 * Math.sin(g), 0, g, COME, -42 * Math.cos(g) + 34 * Math.sin(g), -42 * Math.sin(g) - 34 * Math.cos(g)).dura(18);
                }
                break;
            case "hamaca": {
                aqui();
                for (int l = -1; l <= 1; l += 2) {
                    v.tubo(d(-18, l * 60, 2), d(18, l * 60, 2), 2.6, 2.6, MADERA);
                    v.tubo(d(0, l * 52, 2), d(0, l * 76, 46), 2.8, 2.4, MADERA2);
                }
                v.tubo(d(0, -60, 2.5), d(0, 60, 2.5), 2.4, 2.4, MADERA);
                for (int i = 0; i < 20; i++) {
                    if (i % 10 == 0) aqui();
                    final int c = new int[]{0xe8418c, 0xffc83c, 0x2fb0ac, 0xf6f0ee, 0xe86a3c, 0x8a5cd0}[i % 6];
                    double a = -56 + i * 5.6, b = a + 2.8, z = 13 + 24 * Math.pow(Math.abs(b) / 56, 2.2);
                    caja(-17, a, z, 17, a + 5.7, z + 1.6, c, c);
                    caja(-18, a, z, -16.4, a + 5.7, z + 3.4, c, claro(c, .2));
                    caja(16.4, a, z, 18, a + 5.7, z + 3.4, c, claro(c, .2));
                }
                aqui();
                for (int l = -1; l <= 1; l += 2) for (int i = -2; i <= 2; i++) v.tubo(d(i * 8, l * 56, 37), d(0, l * 75, 44), .6, .6, 0xf6ecd8);
                pisa(-16, -56, 16, 56, 20);
                sitio(0, 34, 18, PI / 2, HAMACA, 40, 10).dura(26);
                break;
            }
            case "pinata":
                if (!muestra) {
                    sitio(40, 6, PI, CANTA).dura(13);
                    sitio(-4, 46, -PI / 2 + .3, ADMIRA).dura(9);
                }
                break;
            case "horno": {
                aqui();
                caja(-32, -34, 0, 30, 34, 26, (x, y, z) -> {
                    double a = x > .99 ? y * 68 : x * 62, h = z * 26;
                    if (x > .99 && h < 20 && Math.abs(a - 34) < 18) return 0x2c1a1c;
                    return h > 20 ? ((int) (a / 7) & 1) == 0 ? 0x2c5ca8 : 0xffc83c : Lugares.ladrillo(a, h, 0xc87850, 0xb06844, 0xe0c0a0);
                });
                for (int i = 0; i < 6; i++) v.tubo(d(20, -12 + i % 3 * 12, 4 + i / 3 * 7), d(31, -12 + i % 3 * 12, 4 + i / 3 * 7), 3.4, 3.4, i % 2 == 0 ? 0x8a5a34 : 0xa06c40);
                parte();
                v.elipse(-2, 0, 25, 29, 31, 33, 0xd88c5c, (x, y, z) -> Lugares.ruido(y * 9 + 40, z * 9) > 238 ? 0xc07848 : z < .14 ? 0xf4e4c8 : 0xd88c5c);
                v.cilindro(-16, 0, 48, 72, 6, 5, 0xc87850, 0x3a2428);
                v.cilindro(-16, 0, 72, 75, 7, 7, 0xe0a070, 0x3a2428);
                parte();
                for (int i = 0; i < 9; i++) {
                    double a = PI * i / 8;
                    v.elipse(26, 15 * Math.cos(a), 27 + 17 * Math.sin(a), 4, 4, 4, i % 2 == 0 ? 0xa85838 : 0xc87850);
                }
                pisa(-32, -34, 30, 34, 50);
                sitio(54, 0, PI, COCINA).dura(14);
                alumbra(44, 0, 36, 0xff8a40, 120, .8, PULSO);
                brillo(28, 0, 34, 0xff8030, 32, .4, PULSO);
                break;
            }
            case "sarape": {
                v.plano = true;
                aqui();
                final int[] c = {0xd83c4c, 0xf0882c, 0xffd050, 0x50b070, 0x2c8cc0, 0x6048a8, 0xf6f0ee, 0xe8418c};
                caja(-36, -64, 0, 36, 64, 1, (x, y, z) -> {
                    if (y < .05 || y > .95) return ((int) (x * 26) & 1) == 0 ? 0xf6ecd8 : -1;
                    double a = Math.abs(x - .5) * 72, b = Math.abs(y - .5) * 128;
                    if (a + b * .8 < 26) return a + b * .8 > 21 ? 0x2c2440 : a + b * .8 > 14 ? 0xffd050 : a + b * .8 > 7 ? 0xe8418c : 0x2fb0ac;
                    int i = (int) (b / 4.4);
                    return (int) (b * 3) % 13 == 0 ? 0xf6f0ee : c[i % 8];
                });
                break;
            }
            case "nopal": {
                int n = 0x4c9c54, n2 = 0x68b860;
                aqui();
                v.cilindro(0, 0, 0, 14, 9, 13, 0xf6f0ee, 0x4a3024, null);
                v.cilindro(0, 0, 4, 9, 11.2, 12.4, 0x2c5ca8, 0x2c5ca8);
                v.cilindro(0, 0, 12, 15, 14, 14, 0xe86a3c, 0x4a3024);
                parte();
                v.elipse(0, 0, 25, 4.5, 9, 13, n);
                v.elipse(1, 9, 41, 4, 7.5, 10, n2);
                v.elipse(-1, -9, 40, 4, 7, 9.5, n);
                v.elipse(1, 15, 29, 3.5, 6.5, 8, n2);
                v.elipse(0, -1, 47, 3.4, 5.5, 7, n2);
                parte();
                for (int i = 0; i < 6; i++) v.elipse(1, new double[]{6, 12, -13, -7, 0, 19}[i], new double[]{51, 50, 49, 50, 55, 37}[i], 2.1, 2.1, 3, i % 2 == 0 ? 0xe83c6c : 0xff7a4c);
                pisa(-11, -11, 11, 11, 30);
                break;
            }
            case "mascara":
                enPared(42, 50, 3, 0x8a5430, cuadritos("rwbkyo.g", new int[]{0xff7aa8, 0xf8f4ec, 0x2c3c94, 0x1c1420, 0xffc83c, 0xffa8c8, 0x2fb0ac, 0x208c88},
                        "................", "...gg......gg...", "r....bbbbbb....r", ".rr.bbbyybbb.rr.", "r..bbbyyyybbb..r", ".rrbbbbyybbbbrr.", "...bwwwbbwwwb...", "rr.bwkkwwkkwb.rr", "..rbwwwbbwwwbr..",
                        "rr.bbbbyybbbb.rr", "...bbyyyyyybb...", "...bbrrrrrrbb...", "....bwwwwwwb....", ".....bbbbbb.....", "......yyyy......", "................"));
                break;
            default:
                arma2(k);
        }
    }

    /** Un cuadro en la pared de la pieza. */
    private void enPared(double ancho, double al, double grueso, int marco, Dibujo d) {
        if (muestra) {
            aqui();
            v.plano = true;
            caja(0, -ancho / 2, 0, grueso, ancho / 2, al, (x, y, z) -> x < .99 ? oscuro(marco, z > .99 ? 0 : .3) : y * ancho < 2 || (1 - y) * ancho < 2 || z * al < 2 || (1 - z) * al < 2 ? marco : d.color(1 - y, 1 - z));
            v.plano = false;
        } else cuadro(p.rot, (p.rot == 0 ? p.y : p.x) - ancho / 2, p.z, ancho, al, marco, d);
    }

    private void equipal(double x, double y, double g, int cuero) {
        en(x, y, 0, g, 1);
        v.cilindro(0, 0, 0, 3, 16, 16, 0x8a5a34, 0x8a5a34);
        for (int i = 0; i < 14; i++) {
            double a = i * PI / 7, b = a + PI / 7;
            v.tubo(d(15 * Math.cos(a), 15 * Math.sin(a), 2), d(16 * Math.cos(b), 16 * Math.sin(b), 13), 1.3, 1.3, i % 2 == 0 ? 0xe0b070 : 0xc89050);
            v.tubo(d(15 * Math.cos(b), 15 * Math.sin(b), 2), d(16 * Math.cos(a), 16 * Math.sin(a), 13), 1.3, 1.3, 0xc89050);
        }
        v.cilindro(0, 0, 3, 12, 12.5, 12.5, 0x6a4028, 0x6a4028);
        parte();
        v.cilindro(0, 0, 12, 16.5, 18, 18, cuero, claro(cuero, .14));
        parte();
        for (int i = 0; i <= 12; i++) {
            double a = PI * .5 + PI * i / 12, h = 27 + 13 * Math.sin(PI * i / 12);
            v.tubo(d(16 * Math.cos(a), 16 * Math.sin(a), 16), d(18 * Math.cos(a), 18 * Math.sin(a), h), 3, 2.6, cuero);
        }
        parte();
        for (int i = 0; i < 12; i++) {
            double a = PI * .5 + PI * i / 12, b = a + PI / 12, h = 28 + 13 * Math.sin(PI * i / 12), h2 = 28 + 13 * Math.sin(PI * (i + 1) / 12);
            v.tubo(d(18 * Math.cos(a), 18 * Math.sin(a), h), d(18 * Math.cos(b), 18 * Math.sin(b), h2), 2, 2, 0xe0b070);
        }
        pisa(x - 17, y - 17, x + 17, y + 17, 26);
    }

    private void arma2(String k) {
        switch (k) {
            // ---------------- jardin
            case "alberca": {
                aqui();
                Volumen.Tela azulejo = (x, y, z) -> {
                    if (z > .99) return 0xf8f0e4;
                    double a = x > .99 || x < .01 ? y * 156 : x * 116, h = z * 18;
                    return h > 13 ? 0xf8f0e4 : a % 6 < .8 || h % 6 < .8 ? 0xd8f0f4 : Lugares.ruido(a / 6, h / 6) > 128 ? 0x3ca8d0 : 0x58c4e0;
                };
                caja(-58, -78, 0, -48, 78, 18, azulejo);
                caja(48, -78, 0, 58, 78, 18, azulejo);
                caja(-48, -78, 0, 48, -68, 18, azulejo);
                caja(-48, 68, 0, 48, 78, 18, azulejo);
                parte();
                for (int l = -1; l <= 1; l += 2) {
                    v.tubo(d(40, -40 + l * 7, 8), d(50, -40 + l * 7, 32), 1.4, 1.4, METALITO);
                    v.tubo(d(50, -40 + l * 7, 32), d(62, -40 + l * 7, 30), 1.4, 1.4, METALITO);
                    v.tubo(d(62, -40 + l * 7, 30), d(64, -40 + l * 7, 0), 1.4, 1.4, METALITO);
                }
                pisa(-58, -78, 58, 78, 18);
                sitio(6, 30, -9, .2, TINA, 74, 30).dura(20);
                sitio(-14, -14, -9, .4, TINA, 74, -14).dura(20);
                alumbra(0, 0, 20, 0x60d8ff, 150, .6, DE_NOCHE);
                brillo(0, 0, 14, 0x50d0ff, 90, .22, DE_NOCHE);
                break;
            }
            case "fuente": {
                int c = 0xe8c8b0, c2 = 0xd8b098;
                aqui();
                v.cilindro(0, 0, 0, 4, 38, 38, c2, c);
                v.cilindro(0, 0, 4, 15, 34, 36, c, c);
                parte();
                v.cilindro(0, 0, 14, 36, 6, 4.5, c, c);
                v.bola(0, 0, 25, 6.5, c2);
                parte();
                v.cilindro(0, 0, 36, 42, 8, 19, c, c);
                parte();
                v.cilindro(0, 0, 42, 56, 3.5, 3, c, c);
                v.cilindro(0, 0, 56, 60, 4, 9, c, c);
                v.bola(0, 0, 64, 3.6, c2);
                pisa(-35, -35, 35, 35, 20);
                sitio(54, -14, PI, ADMIRA).dura(10);
                sitio(-14, 56, -PI / 2, ADMIRA).dura(10);
                break;
            }
            case "jacaranda":
                aqui();
                v.plano = true;
                caja(-38, -38, 0, 38, 38, .6, (x, y, z) -> Math.hypot(x - .5, y - .5) < .48 && Lugares.ruido(x * 30 + p.x, y * 30) > 214 ? Lugares.ruido(x * 30, y * 30 + 7) > 120 ? 0xb08cf0 : 0xc8a8ff : -1);
                v.plano = false;
                arbolito(1.28, 0xa884ec);
                sitio(44, 24, PI * .8, ADMIRA).dura(8);
                break;
            case "asador":
                aqui();
                for (int i = 0; i < 4; i++) v.tubo(d(4 + i / 2 * 22, -18 + i % 2 * 36, 0), d(7 + i / 2 * 16, -14 + i % 2 * 28, 24), 1.6, 1.6, 0x50545f);
                parte();
                caja(2, -22, 22, 28, 22, 34, 0xc83c3c, 0x2a2834);
                caja(6, 22, 28, 24, 34, 30, MADERA2);
                parte();
                for (int i = 0; i < 9; i++) v.tubo(d(4, -18 + i * 4.5, 36), d(26, -18 + i * 4.5, 36), .6, .6, 0xa8aab4);
                parte();
                for (int i = 0; i < 6; i++) v.elipse(9 + i % 2 * 9, -13 + i * 5, 37.6, 4, 3, 1.6, i % 3 == 0 ? 0xe8b84c : i % 3 == 1 ? 0x9c4a2c : 0xc86a3c);
                pisa(2, -22, 28, 34, 36);
                sitio(-22, 0, 0, ASA).dura(18);
                sitio(50, 24, PI * .95, BRINDA).dura(12);
                alumbra(15, 0, 50, 0xff8a40, 90, .6, DE_NOCHE);
                break;
            case "camastro": {
                aqui();
                for (int i = 0; i < 6; i++) caja(i < 2 ? -44 : i < 4 ? 0 : 42, i % 2 == 0 ? -6 : 32, 0, i < 2 ? -41 : i < 4 ? 3 : 45, i % 2 == 0 ? -3 : 35, 9, MADERA);
                caja(-46, -6, 9, 47, 35, 11.5, MADERA, MADERA2);
                parte();
                caja(-20, -4, 11.5, 46, 33, 16, (x, y, z) -> ((int) (y * 7) & 1) == 0 ? 0xffffff : 0x3cb0d8);
                parte();
                for (int i = 0; i < 7; i++) caja(-24 - i * 3.4, -4, 11.5 + i * 2.2, -17 - i * 3.4, 33, 17 + i * 3, (x, y, z) -> ((int) (y * 7) & 1) == 0 ? 0xffffff : 0x3cb0d8);
                aqui();
                v.cilindro(-26, -24, 0, 5, 12, 10, 0xe8e0d8, 0xf8f4ee);
                v.tubo(d(-26, -24, 4), d(-22, -18, 100), 1.6, 1.6, 0xf6f0ee);
                aqui();
                v.elipse(-20, -14, 88, 44, 44, 17, 0xff6a5c, (x, y, z) -> z < .1 ? -1 : ((int) ((Volumen.angulo(y, x) + PI) / PI * 5) & 1) == 0 ? 0xff6a5c : 0xfff8f0);
                pisa(-46, -6, 47, 35, 16);
                pisa(-36, -34, -16, -14, 20);
                sitio(26, 14, 20, 0, HAMACA, 20, 58).dura(24);
                break;
            }
            case "columpio":
                aqui();
                for (int l = -1; l <= 1; l += 2) for (int i = -1; i <= 1; i += 2) v.tubo(d(i * 20, l * 34, 0), d(0, l * 30, 96), 2.3, 2.3, 0xe84c4c);
                v.tubo(d(0, -32, 97), d(0, 32, 97), 2.5, 2.5, 0xffc840);
                pisa(-22, -38, 22, -28, 30);
                pisa(-22, 28, 22, 38, 30);
                sitio(0, 0, 4, 0, COLUMPIO, 46, 0).dura(16);
                break;
            case "perro": {
                aqui();
                caja(-32, -26, 0, 2, 26, 28, (x, y, z) -> {
                    if (x > .99) {
                        double a = (y - .5) * 52, h = z * 28;
                        if (Math.abs(a) < 11 && h < 15 || Math.hypot(a, h - 15) < 11) return Math.abs(a) < 9 && h < 15 || Math.hypot(a, h - 15) < 9 ? 0x2c1c24 : 0xfff4e4;
                    }
                    return z * 28 % 7 < 1 ? 0xb83c44 : 0xe05058;
                });
                parte();
                for (int i = 0; i < 8; i++) {
                    double h = 28 + i * 3, m = 31 - i * 4;
                    caja(-35, -m, h, 6, m, h + 3.4, 0x3c5c8c, 0x5078ac);
                }
                caja(2, -9, 29, 3, 9, 36, (x, y, z) -> letra("FIRU", (1 - y) * 17 - 1, (1 - z) * 7 - 1) ? 0x5a3424 : 0xfff4e4);
                parte();
                v.cilindro(18, -27, 0, 5, 7, 6, 0x48a8d0, 0x9c5a34);
                pisa(-32, -28, 4, 28, 40);
                sitio(50, 6, PI + .1, PERRO).dura(12);
                break;
            }
            case "farol":
                farolito();
                break;
            // ---------------- esenciales
            case "refri": {
                int c = 0x88d0c0, c2 = 0xa0e0d0;
                aqui();
                for (int i = 0; i < 2; i++) caja(-18, -18 + i * 30, 0, 14, -12 + i * 30, 4, 0x50545f);
                caja(-20, -21, 4, 15, 21, 98, c, c2);
                caja(-18, -18, 98, 13, 18, 102, c, c2);
                parte();
                caja(15, -20, 6, 18, 20, 62, c2, c2);
                parte();
                caja(15, -20, 65, 18, 20, 97, c2, c2);
                parte();
                caja(18, 14, 42, 20.5, 16.5, 58, METALITO);
                caja(18, 14, 69, 20.5, 16.5, 82, METALITO);
                caja(18, -12, 86, 18.8, 4, 91, 0xf6f0ee);
                for (int i = 0; i < 5; i++) caja(18, -15 + i * 37 % 24, 24 + i * 29 % 30, 18.8, -10 + i * 37 % 24, 30 + i * 29 % 30, new int[]{0xff6a8c, 0xffd050, 0x5078e0, 0xffffff, 0xf08030}[i]);
                pisa(-20, -21, 18, 21, 95);
                sitio(44, 0, PI, MIRA).dura(7);
                break;
            }
            case "cocineta": {
                aqui();
                caja(-18, -66, 0, 14, 66, 36, 0xf0e4d4, 0xf0e4d4);
                for (int i = 0; i < 4; i++) if (i != 1) {
                    caja(14, -64 + i * 32.6, 4, 15.2, -34 + i * 32.6, 33, 0xfaf2e6);
                    caja(15.2, -40 + i * 32.6, 22, 17, -38 + i * 32.6, 30, ORO);
                }
                caja(14, -31.4, 3, 16, -1.4, 34, (x, y, z) -> Math.abs(y - .5) < .36 && z > .2 && z < .7 ? 0x3c2c34 : z > .8 ? (int) (y * 9) % 2 == 0 && z > .86 && z < .94 ? 0xe84c4c : 0xd8dce4 : 0xc8ccd8);
                parte();
                caja(-19, -67, 36, 17, 67, 40, 0x5a8c84, 0x74aca0);
                parte();
                caja(-14, -31, 40, 12, -2, 41.4, 0x2a2a34, 0x33343e);
                for (int i = 0; i < 4; i++) v.cilindro(-7 + i % 2 * 13, -24 + i / 2 * 14, 41, 42, 4.6, 4.6, 0x50545f, i == 1 ? 0xff6a3c : 0x50545f);
                v.cilindro(-7, -10, 42, 52, 6.5, 6.5, 0xe8a030, 0xf8d8a0);
                v.tubo(d(-7, -3, 48), d(-7, 5, 48), 1.3, 1.3, 0x2a2a34);
                parte();
                caja(-10, 26, 39, 10, 54, 40.6, 0xa8b0bc, 0x808894);
                v.tubo(d(-14, 40, 40), d(-14, 40, 53), 1.3, 1.3, METALITO);
                v.tubo(d(-14, 40, 53), d(-6, 40, 51), 1.3, 1.3, METALITO);
                parte();
                for (int i = 0; i < 3; i++) v.cilindro(-11, 8 + i * 6, 40, 49 - i * 2, 2.8, 2.8, new int[]{0xe86a4c, 0xf0c048, 0x6aa85c}[i], 0xfff8ee);
                aqui();
                caja(-18, -66, 84, 2, -34, 112, 0xf0e4d4, 0xfaf2e6);
                caja(-18, 0, 84, 2, 66, 112, 0xf0e4d4, 0xfaf2e6);
                for (int i = 0; i < 2; i++) caja(2, 1.5 + i * 33, 86, 3.2, 31.5 + i * 33, 110, 0xfaf2e6);
                caja(2, -64.5, 86, 3.2, -35.5, 110, 0xfaf2e6);
                parte();
                caja(-18, -33, 78, 6, -1, 88, METALITO, 0xdce0ea);
                caja(-18, -24, 88, -4, -10, 116, METALITO, 0xdce0ea);
                pisa(-19, -67, 17, 67, 42);
                sitio(42, -16, PI, COCINA).dura(18);
                break;
            }
            case "barra":
                aqui();
                caja(-16, -46, 0, 8, 46, 37, MADERA, MADERA);
                for (int i = 0; i < 4; i++) caja(8, -45 + i * 22.8, 4, 9, -24 + i * 22.8, 34, MADERA2);
                parte();
                caja(-20, -50, 37, 13, 50, 41, 0xf4ece4, 0xfffaf2);
                parte();
                caja(-13, 16, 41, 7, 40, 42.5, 0x2a2a34, 0x33343e);
                v.cilindro(-3, 28, 42, 45, 8, 8.5, 0x50545f, 0xf0c060);
                caja(-10, -14, 41, 5, 8, 42.6, 0xd8a468, 0xe8b87c);
                for (int i = 0; i < 4; i++) v.bola(-6 + i * 3, -8 + i * 5 % 9, 44, 2.6, i % 2 == 0 ? 0xe8543c : 0x8cc04c);
                v.cilindro(-6, -36, 41, 54, 3, 2, 0x3c8c5c, 0x3c8c5c);
                pisa(-20, -50, 13, 50, 40);
                sitio(-38, 20, 0, COCINA).dura(18);
                for (int l = -1; l <= 1; l += 2) {
                    en(32, l * 23, 0, 0, 1);
                    v.cilindro(0, 0, 0, 2, 10, 9, METALITO, METALITO);
                    v.cilindro(0, 0, 2, 22, 1.8, 1.8, METALITO, METALITO);
                    parte();
                    v.cilindro(0, 0, 22, 27, 11, 11.5, 0xe8a030, 0xf4b850);
                    pisa(22, l * 23 - 10, 42, l * 23 + 10, 24);
                    sitio(32, l * 23, 10, PI, SIENTA, 62, l * 23).dura(16);
                }
                break;
            case "sofa": {
                int c = 0x3c9c94, l = claro(c, .12), co = claro(c, .22);
                aqui();
                caja(-22, -46, 0, 22, 46, 8, oscuro(c, .35));
                parte();
                caja(-23, -48, 7, -11, 48, 40, c, l);
                parte();
                caja(-12, -48, 7, 23, -38, 26, c, l);
                caja(-12, 38, 7, 23, 48, 26, c, l);
                for (int i = 0; i < 3; i++) {
                    parte();
                    caja(-11, -37.5 + i * 25, 7, 22, -13 + i * 25, 17, c, co);
                }
                parte();
                v.elipse(-6, -28, 23, 4, 8, 7, 0xffd050);
                v.elipse(-6, 29, 23, 4, 8, 7, 0xf08060);
                pisa(-23, -48, 23, 48, 30);
                sienta(3, -14, 45, sentados());
                sienta(3, 18, 45, sentados());
                break;
            }
            case "cama": {
                final int c = 0xe0705c;
                aqui();
                caja(-54, -34, 0, -49, 34, 46, MADERA, MADERA2);
                caja(-54, -36, 44, -48, 36, 49, MADERA2, claro(MADERA2, .15));
                cama(33, MADERA, 0xfaf4ea, c, (u, w) -> ((int) (u * 7) + (int) (w * 8) & 1) == 0 ? c : (int) (u * 7) % 2 == 0 ? 0xf4a080 : 0xf8d0a8, 52);
                parte();
                v.elipse(-36, 0, 24, 11, 22, 5.5, 0xffffff);
                sitio(24, 0, 31, 0, DUERME, 20, 54).dura(22);
                cobija = c;
                break;
            }
            case "tele":
                telecita(28, MADERA);
                pisa(-10, -18, 9, 18, 28);
                alumbra(36, 0, 42, 0x98b8ff, 110, .6, PULSO);
                brillo(10, 0, 42, 0x88a8ff, 40, .2, PULSO);
                break;
            case "comedor":
                aqui();
                v.cilindro(0, 0, 0, 3, 15, 13, MADERA, MADERA2);
                v.cilindro(0, 0, 3, 29, 3.4, 3.4, MADERA, MADERA);
                parte();
                v.cilindro(0, 0, 29, 33, 27, 27, MADERA, 0xd8a468);
                pisa(-21, -21, 21, 21, 33);
                aqui();
                v.cilindro(0, 0, 33, 36, 7, 9, 0xfaf4ea, 0xfaf4ea);
                for (int i = 0; i < 4; i++) v.bola(4 * Math.cos(i * 1.57), 4 * Math.sin(i * 1.57), 38, 3.4, new int[]{0xe8543c, 0xf0a030, 0x8cc04c, 0xf0d050}[i]);
                for (int i = 0; i < 4; i++) {
                    double g = i * PI / 2;
                    sillita(-41 * Math.cos(g), -41 * Math.sin(g), g, 0xf6f0e6, MADERA);
                    sitio(-41 * Math.cos(g), -41 * Math.sin(g), 0, g, COME, -42 * Math.cos(g) + 32 * Math.sin(g), -42 * Math.sin(g) - 32 * Math.cos(g)).dura(18);
                }
                break;
            case "librero":
                aqui();
                caja(-10, -36, 0, -7, 36, 98, oscuro(MADERA, .2), MADERA2);
                caja(-10, -37, 0, 10, -33, 98, MADERA, MADERA2);
                caja(-10, 33, 0, 10, 37, 98, MADERA, MADERA2);
                for (int i = 0; i < 5; i++) caja(-10, -34, i * 23.5, 10, 34, i * 23.5 + 3.4, MADERA, MADERA2);
                for (int f = 0; f < 4; f++) {
                    parte();
                    double y = -32, z = f * 23.5 + 3.4;
                    for (int i = 0; y < 27 && i < 14; i++) {
                        double w = 3 + Lugares.ruido(i, f * 7) % 4, h = 12 + Lugares.ruido(i * 3, f + 5) % 7;
                        if (!(f == 2 && y > -4 && y < 16) && !(f == 1 && y > 8)) caja(-6, y, z, 5, y + w - .4, z + h, new int[]{0xe06050, 0x4c8cc8, 0xf0c048, 0x58a868, 0x8a68c0, 0xf0e4d0, 0xe88aa8, 0x2c5060}[Lugares.ruido(i * 5, f * 3) % 8]);
                        y += w;
                    }
                }
                parte();
                v.cilindro(0, 8, 50.4, 56, 4, 3, ORO, ORO);
                v.elipse(0, 8, 61, 4.5, 4.5, 5.5, ORO);
                v.cilindro(0, 20, 26.9, 33, 4.5, 5.5, 0xe86a4c, 0x4a3024);
                for (int i = 0; i < 6; i++) v.bola(3 * Math.cos(i), 20 + 4.5 * Math.sin(i * 2.4), 36 + i % 3 * 2, 2.8, 0x58a850);
                pisa(-10, -37, 10, 37, 95);
                sitio(36, 0, PI, HOJEA).dura(9);
                break;
            case "palma":
                plantita(PALMA, 1.35, 0xf6f0ee);
                break;
            case "monstera":
                plantita(MONSTERA, 1, 0xe86a4c);
                break;
            case "ventana":
            case "ventanal": {
                double w = p.de().ancho - 6, h = p.de().alto - 6;
                int marco = k.equals("ventana") ? 0xfffaf2 : 0x3a3848, n = k.equals("ventana") ? 2 : 3;
                if (muestra) {
                    enPared(w, h, 2, marco, (u, z) -> {
                        double x = u * n % 1, y = z * 2 % 1;
                        return Math.min(x, 1 - x) * w / n < 1.8 || Math.min(y, 1 - y) * h / 2 < 1.5 ? marco : afuera(u * w, z * h, h);
                    });
                } else ventana(p.rot, (p.rot == 0 ? p.y : p.x) - w / 2, p.z, w, h, marco, n);
                break;
            }
            case "tina": {
                aqui();
                for (int i = 0; i < 4; i++) v.tubo(d(i < 2 ? -30 : 30, i % 2 == 0 ? -14 : 14, 8), d(i < 2 ? -33 : 33, i % 2 == 0 ? -18 : 18, 1), 3, 2.2, ORO);
                v.elipse(0, 0, 22, 47, 24, 20, 0xfdf6f4, (x, y, z) -> z > .3 ? -1 : z > .16 ? ORO : 0xfdf6f4);
                parte();
                v.elipse(0, 0, 27, 48, 25, 3, 0xffffff);
                parte();
                v.elipse(0, 0, 28.4, 42, 20, 2.6, 0xc8f0f8);
                parte();
                for (int i = 0; i < 20; i++) {
                    double a = i * 2.4, r = .35 + .6 * (i * 7 % 10) / 10.;
                    v.bola(8 + 30 * r * Math.cos(a), 16 * r * Math.sin(a), 29.5 + i % 3, 3.4 + i % 4, i % 3 == 0 ? 0xe4f8fc : 0xffffff);
                }
                v.tubo(d(-50, 0, 0), d(-50, 0, 44), 1.8, 1.8, ORO);
                v.tubo(d(-50, 0, 44), d(-40, 0, 42), 1.8, 1.8, ORO);
                parte();
                v.elipse(30, 8, 34, 5, 4, 3.4, 0xffd840);
                v.bola(33, 8, 38.5, 3, 0xffd840);
                v.elipse(36.4, 8, 38, 1.6, 1.4, .8, 0xf08030);
                pisa(-50, -24, 48, 24, 28);
                sitio(-16, 0, 4, 0, TINA, -6, 46).dura(24);
                break;
            }
            case "piano": {
                int c = 0x2a2434;
                aqui();
                caja(-34, -34, 0, -16, 34, 54, c, 0x40384c);
                caja(-36, -36, 52, -14, 36, 56, c, 0x40384c);
                caja(-16, -34, 0, -4, -30, 28, c);
                caja(-16, 30, 0, -4, 34, 28, c);
                parte();
                caja(-16, -34, 27, -2, 34, 32, c, 0x40384c);
                caja(-12, -30, 32, -2.5, 30, 33.4, (x, y, z) -> {
                    double a = y * 28;
                    int i = (int) a % 7;
                    return x < .55 && a - Math.floor(a) < .55 && i != 2 && i != 6 ? 0x1c1620 : a - Math.floor(a) < .12 ? 0xc8c0cc : 0xfffaf4;
                });
                parte();
                caja(-16, -14, 36, -14.6, 14, 50, (x, y, z) -> x > .9 && ((int) (z * 8) & 1) == 1 && y > .1 && y < .9 ? 0x5a4a60 : 0xfff8ee);
                for (int l = -1; l <= 1; l += 2) v.cilindro(-25, l * 26, 56, 62, 2.4, 2, 0xfff0d0, 0xffd050);
                en(16, 0, 0, 0, 1);
                caja(-10, -15, 11, 10, 15, 16.5, 0xb03048, 0xd04860);
                for (int i = 0; i < 4; i++) caja(i < 2 ? -9 : 6, i % 2 == 0 ? -14 : 11, 0, i < 2 ? -6 : 9, i % 2 == 0 ? -11 : 14, 11, c);
                pisa(-36, -36, -2, 36, 50);
                pisa(6, -15, 26, 15, 16);
                sitio(15, 0, 0, PI, PIANO, 20, 40).dura(22);
                break;
            }
            case "gato":
                aqui();
                caja(-20, -20, 0, 20, 20, 5, 0xd8c0a0, 0xe8d8c0);
                v.cilindro(-6, -6, 5, 40, 4.5, 4.5, 0xc8a070, 0xc8a070);
                v.cilindro(8, 8, 5, 62, 4.5, 4.5, 0xc8a070, 0xc8a070);
                parte();
                caja(-20, -20, 38, 8, 8, 43, 0xd8c0a0, 0xe8d8c0);
                caja(-18, -18, 43, 2, 4, 58, (x, y, z) -> x > .99 && Math.hypot(y - .5, z - .5) < .36 ? 0x4a3428 : 0xd8c0a0);
                parte();
                v.cilindro(6, 6, 62, 67, 16, 17, 0xd8c0a0, 0xf4ece0);
                v.tubo(d(18, -12, 40), d(18, -12, 26), .5, .5, 0x8a5a34);
                v.bola(18, -12, 24, 3, 0xff6a8c);
                pisa(-20, -20, 20, 20, 60);
                sitio(42, 0, PI, ADMIRA).dura(8);
                break;
            case "arco": {
                final int m = muestra ? 0 : muro;
                aqui();
                v.plano = false;
                final Dibujo f = (a, z) -> muro(m == CERCA ? 0 : m, a, z);
                for (int l = 0; l < 2; l++) {
                    final double y0 = l == 0 ? -76 : 26;
                    caja(-5, y0, 0, 5, y0 + 50, 92, (x, y, z) -> f.color(y0 + y * 50 + 200, z * 92));
                }
                caja(-5, -76, 92, 5, 76, 114, (x, y, z) -> {
                    double a = y * 152 - 76, h = z * 22;
                    return Math.abs(a) < 26 && h < 14 * Math.sqrt(1 - a * a / 676) ? -1 : f.color(a + 200, 92 + h);
                });
                parte();
                caja(-7, -78, 114, 7, 78, 118, 0xffffff, 0xffffff);
                pisa(-5, -76, 5, -26, 90);
                pisa(-5, 26, 5, 76, 90);
                break;
            }
            // ---------------- temporada
            case "navidad":
                aqui();
                v.cilindro(0, 0, 0, 10, 12, 14, 0xc83c44, 0x5a3424);
                v.cilindro(0, 0, 9, 20, 4, 4, 0x7a5030, 0x7a5030);
                for (int i = 0; i < 5; i++) {
                    parte();
                    double z = 18 + i * 20, r = 33 - i * 5.6;
                    v.cilindro(0, 0, z, z + 28, r, r * .2, i % 2 == 0 ? 0x2c8c50 : 0x349c5c, 0x3cac68);
                    for (int j = 0; j < 12 - i; j++) {
                        double a = j * 2 * PI / (12 - i) + i;
                        v.elipse(r * .93 * Math.cos(a), r * .93 * Math.sin(a), z + 1, r * .2, r * .2, 3, j % 2 == 0 ? 0x2c8c50 : 0x3cac68);
                    }
                }
                parte();
                for (int i = 0; i < 22; i++) {
                    double u = i / 22., a = i * 2.4, r = 33 * (1 - u) + 3;
                    if (i % 3 != 0) v.bola(r * .96 * Math.cos(a), r * .96 * Math.sin(a), 24 + u * 84, 3.3, new int[]{0xe83c50, 0xffc840, 0xf6f0ee, 0x48a0e0}[i % 4]);
                }
                pisa(-26, -26, 26, 26, 60);
                sitio(52, 10, PI, ADMIRA).dura(9);
                alumbra(0, 0, 70, 0xffd080, 150, .6, DE_NOCHE);
                brillo(0, 0, 124, 0xfff0a0, 36, .5, SIEMPRE);
                break;
            case "chimenea": {
                aqui();
                Volumen.Tela lad = (x, y, z) -> {
                    boolean fr = x > .99;
                    double a = fr ? y * 92 : x * 28, h = z * 60;
                    if (fr && Math.abs(a - 46) < 21 && h < 28 || fr && Math.hypot(a - 46, (h - 28) * 1.5) < 21 && h >= 28) return 0x241418;
                    return Lugares.ladrillo(a, h, 0xb85c44, 0xa04c38, 0xe0c0a8);
                };
                caja(-16, -46, 0, 12, 46, 60, lad);
                caja(-16, -46, 0, 17, 46, 5, 0x6a5a5c, 0x8a787a);
                parte();
                caja(-16, -48, 60, 17, 48, 66, MADERA, MADERA2);
                parte();
                caja(-16, -28, 66, 4, 28, 150, (x, y, z) -> Lugares.ladrillo(x > .99 ? y * 56 : x * 20, z * 84, 0xb85c44, 0xa04c38, 0xe0c0a8));
                parte();
                for (int i = 0; i < 2; i++) v.tubo(d(12, -14, 8 + i * 5), d(12, 14, 8 + i * 5), 3.4, 3.4, i == 0 ? 0x6a4028 : 0x7a4a30);
                for (int i = 0; i < 4; i++) {
                    double y = -38 + i * 25 + (i > 1 ? 1 : 0);
                    int c = i % 2 == 0 ? 0xe03c48 : 0x2f9a5c;
                    parte();
                    caja(17, y - 4, 44, 21, y + 4, 60, c);
                    caja(17, y - 4, 55, 21.5, y + 4, 60, 0xfffaf4);
                    v.elipse(19, y - 3, 44, 3, 7, 4, c);
                }
                aqui();
                for (int i = 0; i < 14; i++) {
                    double a = i * 2 * PI / 14;
                    v.bola(5, 15 * Math.cos(a), 100 + 15 * Math.sin(a), 4.6, i % 2 == 0 ? 0x2c8c50 : 0x3cac68);
                    if (i % 3 == 0) v.bola(9, 15 * Math.cos(a), 100 + 15 * Math.sin(a), 2, 0xe83c50);
                }
                v.elipse(9, 0, 85, 2, 6, 4, 0xe83c50);
                pisa(-16, -48, 17, 48, 70);
                sitio(50, -16, PI, ADMIRA).dura(9);
                alumbra(40, 0, 24, 0xff9040, 190, 1, PULSO);
                brillo(14, 0, 18, 0xff8030, 46, .45, PULSO);
                break;
            }
            case "rosca":
                aqui();
                v.cilindro(0, 0, 0, 1.6, 15, 16, METALITO, 0xe8ecf4);
                parte();
                for (int i = 0; i < 16; i++) {
                    double a = i * PI / 8;
                    v.elipse(9.5 * Math.cos(a), 9.5 * Math.sin(a), 4, 4.6, 4.6, 3.8, 0xd8944c);
                }
                parte();
                for (int i = 0; i < 8; i++) {
                    double a = i * PI / 4 + .2;
                    v.elipse(10 * Math.cos(a), 10 * Math.sin(a), 6.8, 2.4, 2.4, 1.6, new int[]{0xe83c50, 0xfff4e0, 0x50b050, 0xfff4e0}[i % 4]);
                }
                break;
            case "regalos":
                regalo(-10, -12, 0, 26, 26, 20, 0xe83c50, 0xffe080);
                regalo(8, 14, 0, 22, 20, 16, 0x3c9ce0, 0xffffff);
                regalo(13, -12, 0, 17, 18, 11, 0x8a5cf0, 0xff9ab8);
                regalo(-12, 12, 0, 18, 18, 24, 0x38a868, 0xe83c50);
                regalo(-9, -10, 20, 17, 17, 13, 0xffc840, 0xe8418c);
                pisa(-24, -26, 24, 26, 20);
                break;
            case "ofrenda": {
                final int[] c = {0xe8418c, 0xf07830, 0x8a5cd0};
                for (int i = 0; i < 3; i++) {
                    final int n = i;
                    aqui();
                    caja(-26, -48 + i * 2, i * 16, 26 - i * 17, 48 - i * 2, 16 + i * 16, (x, y, z) -> {
                        if (z > .99) return claro(c[n], .1);
                        double a = (x > .99 ? y : x) * 10 % 1, h = z;
                        return h < .36 && h < .36 * Math.abs(a - .5) * 2 + .1 ? c[n] : h < .5 ? n == 0 ? 0xffd050 : n == 1 ? 0x2fb0ac : 0xff9ab8 : c[n];
                    });
                }
                aqui();
                for (int i = 0; i < 21; i++) {
                    if (i == 11) parte();
                    double a = PI * i / 20;
                    v.bola(-20, 44 * Math.cos(a), 46 + 52 * Math.sin(a), 5.2, i % 2 == 0 ? 0xff9a20 : 0xffc030);
                }
                for (int i = 0; i < 9; i++) v.bola(22, -40 + i * 10, 18, 3.4, i % 2 == 0 ? 0xff9a20 : 0xffc030);
                aqui();
                caja(-21, -10, 48, -18, 10, 72, (x, y, z) -> {
                    double a = y - .5, h = z - .55;
                    return Math.abs(a) > .4 || z < .09 || z > .91 ? ORO : Math.hypot(a, h) < .17 ? 0xd8a080 : Math.hypot(a, h + .5) < .32 ? 0x50506c : Math.hypot(a, h - .07) < .2 ? 0x3a2c30 : 0xf0e0c0;
                });
                parte();
                for (int l = -1; l <= 1; l += 2) {        // calaveritas de azucar
                    v.elipse(1, l * 24, 38, 5, 5.5, 5.5, 0xfffaf4, (x, y, z) -> Math.hypot(Math.abs(y) - .42, z - .05) < .26 ? 0x3c2c50 : Math.abs(y) < .1 && z < -.15 && z > -.35 ? 0x3c2c50 : z < -.5 && ((int) (y * 9) & 1) == 0 ? 0x8a7c90 : z > .6 ? 0xe8418c : 0xfffaf4);
                    v.cilindro(-8, l * 34, 48, 58, 3, 3, 0xf6f0ee, 0xffe8b0);
                }
                v.elipse(1, 0, 35, 7, 8, 4.5, 0xd8944c);
                v.elipse(1, 0, 38, 7.4, 1.8, 2.4, 0xe8b070);
                v.bola(1, 0, 40.5, 2.4, 0xe8b070);
                pisa(-26, -48, 26, 48, 40);
                sitio(52, 0, PI, ADMIRA).dura(11);
                alumbra(34, 0, 50, 0xffa040, 150, .8, PULSO);
                brillo(0, 0, 50, 0xffa840, 62, .24, PULSO);
                break;
            }
            default:
                arma3(k);
        }
    }

    private void regalo(double x, double y, double z, double f, double a, double h, int c, int liston) {
        aqui();
        caja(x - f / 2, y - a / 2, z, x + f / 2, y + a / 2, z + h, (u, w, q) -> u > .01 && w > .01 && (Math.abs(w - .5) < .1 && (u > .99 || q > .99) || Math.abs(u - .5) < .1 && (w > .99 || q > .99)) ? liston : q > .99 ? claro(c, .15) : c);
        parte();
        v.elipse(x, y - 4, z + h + 2, 2.6, 4, 2.6, liston);
        v.elipse(x, y + 4, z + h + 2, 2.6, 4, 2.6, liston);
        v.bola(x, y, z + h + 2, 2, claro(liston, .2));
    }

    private void sillita(double x, double y, double g, int c, int pata) {
        en(x, y, 0, g, 1);
        for (int i = 0; i < 4; i++) caja(i < 2 ? -12 : 9, i % 2 == 0 ? -12 : 9, 0, i < 2 ? -9 : 12, i % 2 == 0 ? -9 : 12, 14, pata);
        parte();
        caja(-13, -13, 13, 13, 13, 16.5, c, claro(c, .14));
        parte();
        for (int i = 0; i < 3; i++) caja(-15, -11 + i * 9, 16, -12.5, -7 + i * 9, 40, pata);
        caja(-15.5, -13, 36, -12, 13, 43, pata, claro(pata, .2));
        pisa(x - 14, y - 14, x + 14, y + 14, 26);
    }

    private void arbolito(double e, int hoja) {
        en(0, 0, 0, 0, e);
        v.tubo(d(0, 0, 0), d(1, 0, 40), 6, 4.5, 0x6a5048);
        v.tubo(d(0, 0, 26), d(-10, 8, 44), 3, 2.4, 0x6a5048);
        v.tubo(d(0, 0, 26), d(9, -9, 46), 3, 2.4, 0x6a5048);
        parte();
        for (int i = 0; i < 26; i++) {
            double a = i * 2.4, u = Math.sqrt((i + .5) / 26), h = 62 + 26 * Math.cos(u * 2.9) + i * 7 % 5, l = 27 * Math.sin(Math.min(PI * .8, u * 2.9 + .25));
            v.bola(Math.cos(a) * l, Math.sin(a) * l, h, 10.5 + i * 5 % 4, i % 4 == 0 ? claro(hoja, .2) : i % 4 == 1 ? oscuro(hoja, .12) : i % 4 == 2 ? Lienzo.mix(hoja, 0xff9ad8, .25) : hoja);
        }
        pisa(-9, -9, 9, 9, 60);
    }

    private void farolito() {
        int c = 0x2a3a40;
        aqui();
        v.cilindro(0, 0, 0, 5, 7, 5, c, claro(c, .15));
        v.cilindro(0, 0, 5, 82, 1.9, 1.6, c, c);
        parte();
        v.brilla = noche > 0;
        v.elipse(0, 0, 88, 6, 6, 7.5, v.brilla ? 0xffe8b0 : 0xf4f0e0);
        v.brilla = false;
        v.cilindro(0, 0, 93, 98, 7, 1, c, c);
        pisa(-6, -6, 6, 6, 30);
        alumbra(0, 0, 82, 0xffc070, 170, .85, DE_NOCHE);
        brillo(0, 0, 88, 0xffc878, 38, .5, DE_NOCHE);
    }

    private void plantita(int cual, double e, int maceta) {
        if (muestra) {
            planta(0, 0, 0, cual, e, maceta);
            return;
        }
        planta(p.x, p.y, p.z, cual, e, maceta);
    }

    // ---------------- raros

    private void arma3(String k) {
        switch (k) {
            case "ajolotera": {
                aqui();
                caja(-24, -57, 0, 24, 57, 20, 0x2c2454, 0x3c3070);
                for (int i = 0; i < 3; i++) caja(24, -54 + i * 37, 4, 25, -20 + i * 37, 16, 0x3c3070);
                parte();
                caja(-25, -58, 20, 25, 58, 24, ORO, 0xffd878);
                aqui();
                caja(-25, -58, 78, -21, 58, 83, ORO, 0xffd878);
                caja(21, -58, 78, 25, 58, 83, ORO, 0xffd878);
                caja(-21, -58, 78, 21, -54, 83, ORO, 0xffd878);
                caja(-21, 54, 78, 21, 58, 83, ORO, 0xffd878);
                // el fondo, del lado que queda atras
                double hx = p.medioX() - 1, hy = p.medioY() - 1;
                obj(p.x, p.y, 0, 0, 1);
                v.brilla = v.plano = true;
                Volumen.Tela agua = (x, y, z) -> {
                    double a = x > .99 ? y * hy * 2 : x * hx * 2;
                    if (z < .07) return Lugares.ruido(a / 2, z * 30) > 150 ? 0xf0d8a8 : 0xd8b888;
                    double alga = .2 + Lugares.ruido(a / 9, 3) / 480.;
                    if (z < alga && Math.abs((a + 1.5 * Math.sin(z * 24)) % 9 - 4) < 1.3) return 0x38a878;
                    return Lienzo.mix(0x2468a8, 0x58c8e8, Math.floor(z * 7) / 7);
                };
                caja(-hx, -hy, 24, -hx + 1, hy, 78, agua);
                caja(-hx, -hy, 24, hx, -hy + 1, 78, agua);
                caja(-hx, -hy, 23, hx, hy, 24.4, (x, y, z) -> Lugares.ruido(x * hx, y * hy) > 160 ? 0xf4e0b4 : 0xdcc090);
                v.plano = false;
                parte();
                for (int i = 0; i < 4; i++) v.bola(-hx * .5 + i * 17 % (hx * 1.2), -hy * .6 + i * 29 % (hy * 1.3), 26, 4 + i % 2 * 2, 0x6a7ca8);
                v.brilla = false;
                pisa(-25, -58, 25, 58, 80);
                sitio(52, -20, PI, ADMIRA).dura(13);
                sitio(52, 22, PI, ADMIRA).dura(13);
                alumbra(30, 0, 54, 0x60d0ff, 190, .9, SIEMPRE);
                brillo(0, 0, 52, 0x50c8ff, 84, .24, SIEMPRE);
                break;
            }
            case "trono": {
                int jade = 0x2fa080;
                aqui();
                caja(-31, -35, 0, 31, 35, 6, 0xb88830, 0xe8c060);
                caja(-28, -31, 6, 22, 31, 11, 0xb88830, 0xe8c060);
                parte();
                caja(-22, -24, 11, 14, 24, 18, ORO, ORO);
                caja(-10, -17, 17, 14, 17, 21, 0xc02c48, 0xe04860);
                for (int l = -1; l <= 1; l += 2) {
                    parte();
                    caja(-20, l * 21 - 4.5, 18, 12, l * 21 + 4.5, 32, ORO, 0xffd878);
                    v.elipse(14, l * 21, 31, 7, 6, 6.5, ORO, (x, y, z) -> Lugares.ruido(x * 4 + 20, y * 4 + z * 3 + 20) > 200 ? 0x8a5a20 : 0xf0c058);
                    v.elipse(20, l * 21, 29, 3, 3.4, 2.6, 0xffe8b0);
                }
                parte();
                caja(-28, -24, 11, -18, 24, 74, ORO, 0xffd878);
                caja(-18, -17, 24, -17, 17, 66, 0xc02c48, 0xc02c48);
                for (int i = 0; i < 6; i++) caja(-18, -21 + i / 3 * 38, 28 + i % 3 * 14, -16.4, -17 + i / 3 * 38, 34 + i % 3 * 14, jade, jade);
                parte();
                for (int i = 0; i < 9; i++) {        // rayos
                    double a = PI * i / 8;
                    v.tubo(d(-24, 14 * Math.cos(a), 78 + 10 * Math.sin(a)), d(-24, 33 * Math.cos(a), 78 + 32 * Math.sin(a)), 3.6, 1, i % 2 == 0 ? 0xffd878 : ORO);
                }
                parte();
                v.elipse(-18, 0, 82, 11, 15, 13, ORO, (x, y, z) -> Lugares.ruido(y * 5 + 30, z * 5 + 30) > 196 && x < .8 ? 0x7a4a18 : 0xf0c058);
                v.elipse(-9, 0, 77, 7, 8, 5.5, 0xffe8b0);
                v.elipse(-3, 0, 79.5, 2, 3, 1.8, 0x5a2c20);
                for (int l = -1; l <= 1; l += 2) {
                    v.elipse(-19, l * 12, 94, 4, 4.5, 5.5, ORO);
                    v.tubo(d(-4, l * 3.6, 75), d(-3.4, l * 3.6, 70), 1.3, .5, 0xffffff);
                    v.brilla = true;
                    v.elipse(-9.4, l * 6, 85, 2.4, 2.6, 2, 0x58ffc0);
                    v.brilla = false;
                }
                pisa(-31, -35, 31, 35, 50);
                sitio(3, 0, 5, 0, SIENTA, 52, 0).dura(20);
                alumbra(20, 0, 60, 0xffd070, 130, .6, SIEMPRE);
                for (int l = -1; l <= 1; l += 2) brillo(-8, l * 6, 85, 0x50ffb8, 13, .6, SIEMPRE);
                break;
            }
            case "portal": {
                aqui();
                caja(-18, -47, 0, 18, 47, 7, 0x6a6484, 0x8a84a8);
                parte();
                caja(-14, -40, 7, 14, 40, 12, 0x6a6484, 0x9a94b8);
                for (int i = 0; i < 20; i++) {
                    if (i % 7 == 0) parte();
                    double a = i * 2 * PI / 20 + .1;
                    en(0, 0, 0, 0, 1);
                    v.elipse(0, 38 * Math.cos(a), 58 + 42 * Math.sin(a), 9, 8.5, 8.5, i % 3 == 0 ? 0x6a6484 : i % 3 == 1 ? 0x7c7698 : 0x5a5474);
                    if (i % 4 == 0) {
                        v.brilla = true;
                        v.elipse(7, 38 * Math.cos(a), 58 + 42 * Math.sin(a), 3.4, 3, 3, 0x70f0ff);
                        v.brilla = false;
                    }
                }
                pisa(-18, -47, 18, 47, 60);
                sitio(48, 0, PI, ADMIRA).dura(12);
                alumbra(34, 0, 56, 0xb070ff, 200, 1, PULSO);
                alumbra(-34, 0, 56, 0xb070ff, 150, .6, PULSO);
                brillo(0, 0, 58, 0xa060ff, 88, .34, PULSO);
                break;
            }
            case "huevo":
                aqui();
                for (int i = 0; i < 26; i++) {
                    if (i == 13) parte();
                    double a = i * 2.4, b = a + 1, r = 18 + i % 3 * 3;
                    v.tubo(d(r * Math.cos(a), r * Math.sin(a), 3 + i % 4 * 3), d(r * Math.cos(b), r * Math.sin(b), 4 + (i + 1) % 4 * 3), 2, 1.6, i % 3 == 0 ? 0xa87848 : i % 3 == 1 ? 0x8a5c34 : 0xc09458);
                }
                for (int i = 0; i < 5; i++) v.bola(20 * Math.cos(i * 1.3), 20 * Math.sin(i * 1.3), 12, 2.4, 0xffd050);
                pisa(-20, -20, 20, 20, 30);
                sitio(44, 0, PI, ADMIRA).dura(12);
                alumbra(10, 0, 40, 0xff7048, 130, .9, PULSO);
                brillo(0, 0, 34, 0xff6040, 48, .34, PULSO);
                break;
            case "rex": {
                int h = 0xf4e8d0, h2 = 0xe0d0b0;
                aqui();
                caja(-27, -82, 0, 27, 82, 7, 0x3c2c3c, 0x5a4458);
                caja(27, -24, 1.4, 27.8, 24, 6, (x, y, z) -> letra("T-REX", (1 - y) * 30 - 5, (1 - z) * 6.4 - .7) ? 0x3c2c3c : ORO);
                // espinazo, de la cola a la nuca
                double[][] e = {{-80, 42}, {-66, 46}, {-52, 50}, {-38, 54}, {-24, 58}, {-10, 62}, {4, 66}, {16, 71}, {26, 79}, {33, 88}};
                parte();
                for (int i = 0; i + 1 < e.length; i++) {
                    v.tubo(d(0, e[i][0], e[i][1]), d(0, e[i + 1][0], e[i + 1][1]), 1.4 + i * .32, 1.7 + i * .32, h2);
                    for (int j = 0; j < 2; j++) {
                        double y = e[i][0] + (e[i + 1][0] - e[i][0]) * j / 2, z = e[i][1] + (e[i + 1][1] - e[i][1]) * j / 2, r = 2 + i * .45;
                        v.bola(0, y, z, r, h);
                        v.tubo(d(0, y, z), d(0, y - 2, z + 4 + i * .6), 1.2, .6, h);
                    }
                }
                for (int i = 0; i < 6; i++) {        // costillas
                    parte();
                    double y = -6 + i * 5.4, z = 63 + i * 2, w = 11 + 3 * Math.sin(i * .6), b = 21 + 3 * Math.sin(i * .6);
                    for (int l = -1; l <= 1; l += 2) {
                        v.tubo(d(0, y, z), d(l * w, y + 1, z - 7), 1.5, 1.5, h);
                        v.tubo(d(l * w, y + 1, z - 7), d(l * w * .7, y + 3, z - b), 1.5, 1.1, h);
                    }
                }
                for (int l = -1; l <= 1; l += 2) {      // patas y bracitos
                    parte();
                    double k2 = l * 6;
                    v.elipse(l * 4, -14, 60, 4, 9, 6, h);
                    v.tubo(d(l * 8, -14, 58), d(l * 12, 0 + k2, 38), 4.2, 3.2, h);
                    v.bola(l * 12, k2, 38, 4, h);
                    v.tubo(d(l * 12, k2, 38), d(l * 12, -12 + k2, 20), 3, 2.2, h2);
                    v.tubo(d(l * 12, -12 + k2, 20), d(l * 12, -5 + k2, 9), 2.4, 2, h);
                    for (int i = -1; i <= 1; i++) v.tubo(d(l * 12, -5 + k2, 9), d(l * 12 + i * 5, 8 + k2, 8.4), 1.8, 1, h);
                    v.tubo(d(l * 7, 22, 66), d(l * 8, 31, 58), 1.5, 1.2, h);
                    v.tubo(d(l * 8, 31, 58), d(l * 8, 36, 64), 1.2, .6, h);
                }
                // calavera
                parte();
                caja(-7, 30, 88, 7, 50, 104, h, claro(h, .2));
                caja(-6, 49, 88, 6, 68, 99, h, claro(h, .2));
                v.elipse(0, 32, 97, 8, 7, 8, h);
                parte();
                for (int l = -1; l <= 1; l += 2) {
                    v.elipse(l * 7, 41, 98, 1.6, 4, 4, 0x3c2430);
                    v.elipse(l * 6.2, 62, 95, 1.2, 2, 1.8, 0x3c2430);
                }
                parte();
                caja(-5.5, 34, 76, 5.5, 64, 80.5, h2, h2);
                caja(-5, 30, 78, 5, 38, 90, h2, h2);
                parte();
                for (int i = 0; i < 6; i++) for (int l = -1; l <= 1; l += 2) {
                    v.tubo(d(l * 5.5, 46 + i * 4, 88), d(l * 5.5, 46 + i * 4, 84), 1.3, .4, 0xffffff);
                    v.tubo(d(l * 5, 44 + i * 4, 80.5), d(l * 5, 44 + i * 4, 84), 1.1, .4, 0xffffff);
                }
                pisa(-27, -82, 27, 82, 30);
                sitio(54, 30, PI, ADMIRA).dura(12);
                sitio(54, -30, PI, ADMIRA).dura(12);
                alumbra(40, 20, 70, 0xffe0b0, 150, .6, DE_NOCHE);
                break;
            }
            default: break;
        }
    }

    // ---------------------------------------------------------------- lo que se mueve

    private void vive(String k) {
        final double s = t;
        switch (k) {
            case "setup":
                aqui();
                pantalla(-31.4, -38.5, 39.5, -3.5, 61.5, 5, s);
                pantalla(-31.4, 1.5, 39.5, 36.5, 61.5, 3, s);
                v.brilla = true;
                caja(-8, -53, 30.4, -7.4, 53, 32, (x, y, z) -> FIESTA[(int) Math.floor(((y * 2 + s * .4) % 1) * 6) % 6]);
                caja(-14, 42.5, 35, -13.4, 50.5, 60, (x, y, z) -> Math.hypot((y - .5) * 1, (z * 3 % 1 - .5) * 1) < .4 ? FIESTA[(int) Math.floor(z * 3 + s * 2) % 6] : 0x1c1a24);
                v.brilla = false;
                break;
            case "maquinita":
                aqui();
                caja(-2, -16.5, 41, -1.4, 16.5, 75, 0x14101c);
                pantalla(-.8, -14.5, 43, 14.5, 73, 5, s);
                break;
            case "telesota":
                aqui();
                pantalla(1.8, -57.5, 24.5, 57.5, 79.5, (int) (s / 9) % 4, s);
                break;
            case "tele":
                aqui();
                pantalla(10.8, -14, 32.5, 8, 52.5, (int) (s / 11) + 1, s);
                break;
            case "teles":
                aqui();
                for (int f = 0; f < 3; f++) for (int i = 0; i < 4; i++) {
                    double y = -64 + i * 32.5 + (f == 1 ? 1.5 : 0), z = f * 30;
                    pantalla(12.8, y + 8.5, z + 5.5, y + 26.5, z + 23.5, f * 4 + i + (int) ((s + f * 3 + i * 5) / 8), s + i);
                }
                break;
            case "rockola": {
                aqui();
                v.brilla = v.plano = true;
                final double golpe = Math.abs(Math.cos(s * 7));
                caja(14, -23, 7, 16.6, 23, 84, (x, y, z) -> {
                    double a = (y - .5) * 46, h = z * 77, r = h > 54 ? Math.hypot(a, h - 54) : Math.abs(a);
                    if (r > 23) return -1;
                    if (x < .9) return 0x5c2418;
                    if (r > 20.6) return 0xd89a48;
                    if (r > 12.5) {
                        int c = (int) ((r - 12.5) / 2.1);
                        int l = FIESTA[(c + 4) % 6];
                        return ((int) Math.floor((h > 54 ? 54 + 20 * Math.atan2(h - 54, Math.abs(a)) : h) / 7 - s * 3 + c) & 1) == 0 ? claro(l, .3) : l;
                    }
                    if (h > 42) return Math.hypot(a, h - 53) < 9 ? Math.hypot(a, h - 53) < 2.5 ? 0xff5078 : ((int) (Math.hypot(a, h - 53)) & 1) == 0 ? 0x1c1620 : 0x342c3c : 0xffe8b0;
                    if (h > 32) return ((int) (a / 4 + 20) & 1) == 0 && h < 39 && h > 34 ? 0xf6f0ee : 0xb83c44;
                    return (int) (a + 30) % 5 < 1 || (int) h % 5 < 1 ? 0xd89a48 : h < 28 * (.4 + .6 * golpe) * (.6 + .4 * Math.abs(Math.sin(a * .6))) ? 0xff9040 : 0x6a2c1c;
                });
                break;
            }
            case "dj": {
                aqui();
                v.brilla = v.plano = true;
                final int paso = (int) Math.floor(s * 7 / PI);
                final double golpe = Math.abs(Math.cos(s * 7));
                caja(28, -43, 5, 28.8, 43, 34, (x, y, z) -> {
                    int i = (int) (y * 15);
                    double h = .25 + .7 * Math.abs(Math.sin(i * 1.9 + paso * 1.3)) * (.5 + .5 * golpe);
                    return y * 15 - i < .2 ? 0x14101c : z < h ? z > .7 ? 0xff4fa0 : z > .4 ? 0x8a5cf0 : 0x48d8f0 : 0x1c1828;
                });
                break;
            }
            case "disco":
                aqui();
                v.brilla = true;
                v.elipse(0, 0, 0, 14, 14, 14, 0xd8e0f0, (x, y, z) -> {
                    double a = Volumen.angulo(y, x) + s * .7, la = z * 6, lo = a * 4;
                    int i = (int) Math.floor(la + 20), j = (int) Math.floor(lo + 40);
                    if (la + 20 - i < .16 || lo + 40 - j < .14) return 0x6a7088;
                    int h = Lugares.ruido(i * 3 + Math.floor(s * 2), j * 5);
                    return h > 215 ? 0xffffff : h > 185 ? FIESTA[h % 6] : h > 90 ? 0xc0cce4 : 0x98a4c4;
                });
                break;
            case "pinata": {
                double a = .5 * Math.sin(s * 2.6) * (.35 + .65 * (usan(CANTA) ? 1 : 0)), b = .3 * Math.cos(s * 1.9) * (usan(CANTA) ? 1 : .3), x = 46 * Math.sin(a) * .5, y = 46 * Math.sin(b) * .5;
                en(x, y, 22, s * .4, 1);
                v.tubo(d(0, 0, 10), d(-x, -y, muestra ? 32 : alto + 4 - p.z - 22), .7, .7, 0xf6ecd8);
                int[] c = {0xff4f8c, 0xffc83c, 0x2fb0ac, 0x8a5cd0, 0x58c060, 0xf07830, 0x48a0f0};
                v.elipse(0, 0, 0, 11, 11, 11, 0xff4f8c, (u, w, z) -> c[(int) Math.floor((z + 1) * 3.4) % 7]);
                for (int i = 0; i < 7; i++) {
                    parte();
                    double g = i * 2 * PI / 5, u = i < 5 ? 0 : i == 5 ? 1 : -1, r = Math.sqrt(1 - u * u) + (i < 5 ? 0 : .01), px = Math.cos(g) * r, py = Math.sin(g) * r;
                    v.tubo(d(px * 8, py * 8, u * 8), d(px * 22, py * 22, u * 21), 6, 1, c[i]);
                    for (int j = 0; j < 3; j++) v.tubo(d(px * 22, py * 22, u * 21), d(px * 23 + 2 * Math.cos(j * 2.1), py * 23 + 2 * Math.sin(j * 2.1), u * 21 - 9), .9, .9, j % 2 == 0 ? 0xffffff : c[(i + 2) % 7]);
                }
                if (!muestra) sombras.add(new double[]{wx(x, y), wy(x, y), 15, .28});
                break;
            }
            case "horno":
                aqui();
                fuego(28.6, 11, 26, 40);
                break;
            case "chimenea":
                aqui();
                fuego(13.2, 17, 8, 40);
                break;
            case "alberca":
                aqui();
                v.brilla = noche > .5;
                v.plano = true;
                caja(-48, -68, 12, 48, 68, 14.5, (x, y, z) -> {
                    if (z < .99) return -1;
                    double a = x * 96, b = y * 136, m = Math.sin(a * .17 + 1.6 * Math.sin(b * .09 + s * .9) + s) + Math.sin(b * .15 + 1.4 * Math.sin(a * .11 - s * .7));
                    return m > 1.5 ? 0xe0fafc : m > 1.15 ? 0x98e4f0 : m < -1.2 ? 0x38a4d4 : 0x50bce4;
                });
                v.brilla = v.plano = false;
                en(-18 + 4 * Math.sin(s * .4), 40 + 5 * Math.cos(s * .3), 16 + .6 * Math.sin(s * 1.7), s * .15, 1);
                for (int i = 0; i < 14; i++) {
                    double a = i * PI / 7;
                    v.elipse(12 * Math.cos(a), 12 * Math.sin(a), 0, 6, 6, 4.6, 0xff88b8);
                }
                parte();
                for (int i = 0; i < 9; i++) v.elipse(12 * Math.cos(i * .7), 12 * Math.sin(i * .7), 4.4, 1.8, 1.8, 1, FIESTA[(i * 2 + 1) % 6]);
                break;
            case "fuente": {
                aqui();
                v.brilla = noche > .5;
                v.cilindro(0, 0, 12, 13.4, 31, 31, 0x58c4e0, 0x58c4e0, (x, y, z) -> {
                    double r = Math.hypot(x, y);
                    return Math.sin(r * 26 - s * 6) > .75 ? 0xd0f4f8 : r > .96 ? 0xa8e4f0 : 0x58c4e0;
                });
                v.cilindro(0, 0, 40, 42.4, 17, 17, 0x58c4e0, 0x58c4e0, (x, y, z) -> Math.sin(Math.hypot(x, y) * 15 - s * 7) > .6 ? 0xd0f4f8 : 0x68cce4);
                parte();
                for (int i = 0; i < 8; i++) for (int j = 0; j < 4; j++) {
                    double a = i * PI / 4, u = (j / 4. + s * .9 + i * .13) % 1, r = 18 + 8 * u;
                    v.elipse(r * Math.cos(a), r * Math.sin(a), 42 - 28 * u * u, 1.6, 1.6, 2.6, j % 2 == 0 ? 0xd8f6fc : 0x90dcf0);
                }
                parte();
                for (int i = 0; i < 9; i++) {
                    double u = (i / 9. + s * .8) % 1, a = i * 2.4;
                    v.bola(9 * u * Math.cos(a), 9 * u * Math.sin(a), 66 + 20 * u - 38 * u * u, 1.7, 0xe0f8fc);
                }
                v.brilla = false;
                break;
            }
            case "columpio": {
                double a = .04 * onda(.3, p.x);
                for (Puesto u : puestos) if (u.que == COLUMPIO && Math.abs(u.x - p.x) < 2 && Math.abs(u.y - p.y) < 2 && u.quien != null && u.quien.via == null)
                    a = .5 * onda(.42, u.quien.fase) * suave(0, .55, t - u.quien.desde) * (1 - suave(u.quien.hasta - .55, u.quien.hasta, t));
                double x = Math.sin(a) * 70, z = 24 + (1 - Math.cos(a)) * 70;
                aqui();
                for (int l = -1; l <= 1; l += 2) v.tubo(d(0, l * 13, 97), d(x, l * 13, z), .7, .7, 0x6a6e7c);
                caja(x - 6, -14, z - 3, x + 6, 14, z - 1, 0x3c7cc8, 0x5c9cdc);
                break;
            }
            case "perro": {
                boolean juega = usan(PERRO);
                if (juega) mascota(wx(21, 4), wy(21, 4), 0, giro() + .2, 0, 0, 0xd8a060, false, 1.3);
                else mascota(wx(20, 4), wy(20, 4), 0, giro() + 1.1, 0, 2, 0xd8a060, false, 1.3);
                if (!muestra) sombras.add(new double[]{wx(20, 4), wy(20, 4), 15, .32});
                break;
            }
            case "gato":
                mascota(wx(6, 6), wy(6, 6), 67, giro() + 1.1, 0, 2, 0xf0a050, true, 1);
                break;
            case "navidad":
                aqui();
                v.brilla = true;
                for (int i = 0; i < 26; i++) {
                    double u = i / 26., a = i * .95 + 1, r = 32 * (1 - u) + 3;
                    boolean on = ((int) Math.floor(s * 1.6) + i) % 3 != 0;
                    v.bola(r * Math.cos(a), r * Math.sin(a), 22 + u * 88, on ? 1.9 : 1.3, on ? claro(FIESTA[i % 6], .3) : oscuro(FIESTA[i % 6], .4));
                }
                parte();
                for (int i = 0; i < 5; i++) v.tubo(d(0, 0, 124), d(0, 9 * Math.cos(i * 1.2566 + 1.57), 124 + 9 * Math.sin(i * 1.2566 + 1.57)), 4, .8, 0xffe060);
                v.brilla = false;
                break;
            case "ofrenda":
                aqui();
                v.brilla = true;
                for (int i = 0; i < 6; i++) {
                    double y = i < 2 ? (i * 2 - 1) * 34 : (i - 3.5) * 22, x = i < 2 ? -8 : 16, z = i < 2 ? 58 : 26, m = .7 * Math.sin(s * 9 + i * 2);
                    if (i > 1) v.cilindro(x, y, 16, 25, 2.6, 2.6, i % 2 == 0 ? 0xd83c50 : 0xf6f0ee, 0xffe8b0);
                    v.elipse(x, y + m * .4, z + 2.6, 1.5, 1.5, 3.4 + m * .5, 0xffc040);
                    v.elipse(x, y, z + 1.6, .8, .8, 1.6, 0xffffff);
                }
                v.brilla = false;
                break;
            case "ajolotera": {
                double hx = p.medioX() - 1, hy = p.medioY() - 1, mx = hx - 13, my = hy - 13;
                v.brilla = true;
                for (int i = 0; i < 3; i++) {
                    double w = .23 + i * .05, a = s * w + i * 2.1, x = mx * Math.sin(a), y = my * Math.sin(a * 1.31 + i), z = 40 + i * 12 + 4 * Math.sin(s * .7 + i);
                    double gx = mx * w * Math.cos(a), gy = my * w * 1.31 * Math.cos(a * 1.31 + i);
                    ajolote(p.x + x, p.y + y, z, Math.atan2(gy, gx), i == 0 ? 0xffb0cc : i == 1 ? 0xf8ecd8 : 0x9c8cb8, i == 0 ? 0xff5c90 : i == 1 ? 0xff8ca0 : 0x6a4c98, s * 7 + i);
                }
                obj(p.x, p.y, 0, 0, 1);
                for (int i = 0; i < 8; i++) {
                    double u = (s * .22 + i * .125) % 1;
                    v.bola(-hx * .6 + 2 * Math.sin(u * 9 + i), -hy * .6 + i % 2 * hy, 26 + 50 * u, 1 + u, 0xe0f8ff);
                }
                obj(p.x, p.y, 0, 0, 1);
                v.plano = true;
                Volumen.Tela vid = (x, y, z) -> {
                    double a = x > .99 ? y * hy * 2 : x * hx * 2, h = z * 54;
                    if (z > .96) return 0xc8f4fc;
                    double f = (a + h * .7 + 400) % 90;
                    return x < .99 && y < .99 ? -1 : f < 4 || f > 7 && f < 8.6 ? 0xb0ecfa : -1;
                };
                caja(hx - .6, -hy, 24, hx, hy, 78, vid);
                caja(-hx, hy - .6, 24, hx, hy, 78, vid);
                v.brilla = v.plano = false;
                break;
            }
            case "portal":
                aqui();
                v.brilla = v.plano = true;
                caja(-1, -36, 20, 1, 36, 98, (x, y, z) -> {
                    double a = (y - .5) * 72, h = (z - .5) * 78, r = Math.hypot(a / 33, h / 37);
                    if (r > 1) return -1;
                    double g = Volumen.angulo(h, a) * 2 + r * 9 - s * 2.6, m = Math.sin(g), n = Math.sin(g * 2.1 + s + r * 4);
                    if (r < .13 + .03 * Math.sin(s * 5)) return 0xffffff;
                    int c = m > .55 ? 0xe8b8ff : m > 0 ? 0xa45cf4 : m > -.6 ? 0x6a34d0 : 0x34187c;
                    return n > .93 ? 0x90f8ff : r < .3 ? claro(c, .35) : c;
                });
                v.brilla = v.plano = false;
                aqui();
                v.brilla = true;
                for (int i = 0; i < 7; i++) {
                    double u = (s * .35 + i / 7.) % 1, a = i * 2.4;
                    v.bola(6 + 26 * u, (30 - 10 * u) * Math.cos(a + s * .4), 58 + (34 - 10 * u) * Math.sin(a + s * .4), 1.8 * (1 - u) + .4, i % 2 == 0 ? 0xd8a0ff : 0x90f8ff);
                }
                v.brilla = false;
                break;
            case "huevo": {
                double c = s % 5.5, m = c < .8 ? .07 * Math.sin(c * 40) * (1 - c / .8) : 0;
                en(0, 0, 6, PI / 2, 1);
                if (m != 0) v.acuesta(m);
                final double luz = .5 + .5 * Math.sin(s * 2.4) + (c < .8 ? .5 : 0);
                v.elipse(0, 0, 26, 17, 17, 26, 0xb8344c, (x, y, z) -> {
                    double f = (z + 1) * 7, a = Volumen.angulo(y, x) * 3.2 + (((int) f & 1) == 0 ? 0 : .5) + 40, u = a - Math.floor(a) - .5, w = f - Math.floor(f);
                    double q = Math.abs(Math.sin(a * .9 + z * 6) * .6 + Math.sin(z * 11 - a) * .5);
                    if (q < .07 + .03 * luz) return Lienzo.mix(0xff9040, 0xfff0a0, Math.min(1, luz));
                    return w < .16 + Math.abs(u) * .5 ? 0x7c1c3c : w > .8 ? 0xe86070 : 0xc03c54;
                });
                break;
            }
            default: break;
        }
    }

    private boolean usan(int que) {
        for (Puesto u : puestos) if (u.que == que && Math.hypot(u.x - p.x, u.y - p.y) < 90 && u.quien != null && u.quien.via == null) return true;
        return false;
    }

    private void fuego(double x, double m, double z0, double z1) {
        final double s = t;
        v.brilla = v.plano = true;
        caja(x, -m, z0, x + .8, m, z1, (a, b, c) -> {
            if (a < .99) return -1;
            double u = Math.abs(b - .5) * 2, f = Math.sin(b * 17 + s * 7) * .11 + Math.sin(b * 31 - s * 11) * .08 + Math.sin(s * 5 + b * 5) * .07, h = (1 - u * u) * (.82 + f) + f * .5;
            return c > h ? -1 : c > h * .72 ? 0xe8482c : c > h * .42 ? 0xff8a30 : c > h * .18 ? 0xffc440 : 0xfff0a0;
        });
        v.brilla = v.plano = false;
    }

    private void ajolote(double x, double y, double z, double g, int c, int b, double s) {
        obj(x, y, z, g, .92);
        v.elipse(-2, 0, 0, 9, 4.6, 4.4, c);
        double m = 3 * Math.sin(s);
        v.tubo(d(-9, 0, 0), d(-17, m, 1), 3.4, 1, c);
        v.elipse(-15, m * .7, 2, 5, .8, 3.4, claro(c, .3));
        for (int l = -1; l <= 1; l += 2) for (int i = 0; i < 2; i++) v.tubo(d(i * 9 - 6, l * 4, -2), d(i * 9 - 7 + 2 * Math.sin(s + i * 3), l * 7, -5), 1.4, 1, c);
        parte();
        v.elipse(9, 0, 1.4, 6.6, 7.4, 5.6, c, (u, w, q) -> Math.hypot(Math.abs(w) - .55, q - .2) < .17 && u > .2 ? 0x20101c : Math.abs(q + .25) < .07 && Math.abs(w) < .34 && u > .5 ? oscuro(b, .3) : Math.hypot(Math.abs(w) - .68, q + .12) < .15 && u > .2 ? b : c);
        for (int l = -1; l <= 1; l += 2) for (int i = 0; i < 3; i++) v.tubo(d(6, l * 5.6, 2 + i * 1.6), d(3 - i, l * (12 - i), i * 4 - 1 + Math.sin(s * .6 + i)), 1.5, .7, b);
    }

    void encima() {
        if (muestra) return;
        for (Pieza c : cosas) {
            p = c;
            switch (c.de().clave) {
                case "horno": humo(wx(-16, 0), wy(-16, 0), 78, 4, 34, 0xf0e8e8, .4); break;
                case "asador": humo(wx(15, 0), wy(15, 0), 40, 5, 44, 0xf0e8e8, .4); break;
                case "cocineta": humo(wx(-7, -10), wy(-7, -10), 54, 3, 26, 0xffffff, .4); break;
                case "tina": humo(wx(10, 0), wy(10, 0), 34, 4, 30, 0xffffff, .3); break;
                case "rockola": if (usan(BAILA)) notas(c.x, c.y, 96, 0xff70b0); break;
                case "dj": if (usan(DJ)) notas(c.x, c.y, 84, 0x48d8f0); break;
                case "piano": if (usan(PIANO)) notas(wx(-25, 0), wy(-25, 0), 66, 0x8a5cf0); break;
                case "disco":
                    for (int i = 0; i < 9; i++) {
                        double a = s0(i) + t * .5, r = 46 + 30 * Math.sin(i * 1.7), x = c.x + r * Math.cos(a), y = c.y + r * Math.sin(a);
                        if (x > 4 && y > 4 && x < LX - 4 && y < LY - 4) resplandor(px, sx(x, y), sy(x, y, 0), 10, FIESTA[i % 6], .8);
                    }
                    break;
                case "jacaranda":
                    for (int i = 0; i < 9; i++) {
                        double u = (t * .11 + i / 9.) % 1, a = i * 2.4, x = sx(c.x + 34 * Math.cos(a), c.y + 34 * Math.sin(a)) + 7 * Math.sin(u * 14 + i), y = sy(c.x + 34 * Math.cos(a), c.y + 34 * Math.sin(a), 92 * (1 - u));
                        punto(x, y, 0xc8a8ff, 1);
                        punto(x + 1, y, 0xa884ec, 1);
                    }
                    break;
                default: break;
            }
        }
        for (Ser s : gente) if (s.via == null && s.en != null && s.en.que == ADMIRA && ciclo(4, s.fase) < .3) icono(0, s.sx - 3, s.sy - 14 - 20 * ciclo(4, s.fase), 0xff5a78, 1);
        else if (s.via == null && s.en != null && (s.en.que == DUERME || s.en.que == HAMACA) && s.p.cerrados) icono(1, s.sx + 8 + 6 * ciclo(3, 0), s.sy - 8 - 22 * ciclo(3, 0), 0xffffff, 1 - ciclo(3, 0));
    }

    private static double s0(int i) { return i * 2.4; }
}
