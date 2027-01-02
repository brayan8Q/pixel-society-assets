package com.pixelsociety.fondovivo;

import java.util.Arrays;
import org.teavm.jso.JSByRef;
import org.teavm.jso.JSExport;

/** El puente entre la pagina y el motor de la app: viste a una persona y regresa el cuadro ya pintado, en ABGR. */
public final class Closet {
    private static final int W = 160, H = 216, MW = 100, MH = 142;
    private static final Persona P = new Persona();
    private static final Volumen V = new Volumen(W, H, .5), PISO = new Volumen(W, H, .5), M = new Volumen(MW, MH, .5);
    private static final float[] LEJOS = new float[W * H];
    private static final int[] SALE = new int[W * H], MINI = new int[MW * MH];
    private static int suelo = -1;

    static {
        Arrays.fill(LEJOS, -1e9f);
    }

    private Closet() {
    }

    public static void main(String[] a) {
    }

    /** El orden de los datos es el de DATOS en la pagina. */
    @JSExport
    public static void viste(int[] d) {
        ponle(P, d);
    }

    private static void ponle(Persona p, int[] d) {
        p.piel = d[0];
        p.cuerpo = d[1];
        p.mujer = d[2] == 1;
        p.pelo = d[3];
        p.tinte = d[4];
        p.barba = d[5];
        p.lentes = d[6] == 1;
        p.negros = d[6] == 2;
        p.armazon = d[7];
        p.prenda = d[8];
        p.ropa = d[9];
        p.ropa2 = d[10];
        p.playera = d[8] == Persona.SENCILLA ? d[10] : -1;
        p.abajo = d[11];
        p.pantalon = d[12];
        p.calzado = d[13];
        p.zapato = d[14];
        p.sombrero = d[15];
        p.tocado = d[16];
        p.tela = d[18];
        p.colorAudifonos = d[18];
        p.audifonos = (d[17] & 1) != 0;
        p.mochila = (d[17] & 2) != 0;
        p.bufanda = (d[17] & 4) != 0 ? d[18] : -1;
        p.cadena = (d[17] & 8) != 0 ? 0xffc840 : -1;
        p.delantal = (d[17] & 16) != 0 ? d[18] : -1;
        if (p.delantal >= 0 && p.playera < 0) p.playera = d[9];
    }

    private static double suave(double a, double b, double x) {
        x = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return x * x * (3 - 2 * x);
    }

    private static void mano(Persona p, int s, double x, double y, double z, double f) {
        p.manos[s][0] += (x - p.manos[s][0]) * f;
        p.manos[s][1] += (y - p.manos[s][1]) * f;
        p.manos[s][2] += (z - p.manos[s][2]) * f;
    }

    /** que: 0 quieto, 1 camina, 2 saluda, 3 pesas, 4 cafe, 5 palomitas, 6 celular, 7 baila, 8 brinca. */
    private static void pose(Persona p, int que, double t) {
        p.reposo();
        p.cerrados = t % 3.7 < .13;
        double r = .5 + .5 * Math.sin(t * 2.4);
        p.cadera -= .7 * r;
        if (que == 1) p.camina(t * 46, 1);
        if (que == 2) {
            mano(p, 1, 5, 15 + 3 * Math.sin(t * 12), 49, 1);
            p.sonrie = true;
            p.habla = t * 5 % 2 < 1;
        }
        if (que == 3) {
            double f = .5 - .5 * Math.cos(t * 3);
            mano(p, 0, 8, -9 + 2 * f, 17 + 19 * f, 1);
            mano(p, 1, 2, 11, 19, 1);
            p.cabezaBaja = .8 * f;
            p.objeto = Persona.PESA;
            p.cerrados = f > .75;
        }
        if (que == 4 || que == 5) {
            double f = suave(.3, .45, t / 3.4 % 1) - suave(.7, .85, t / 3.4 % 1);
            mano(p, 0, 11, -4, 28, 1);
            if (que == 4) mano(p, 0, 11.5, -1, 39, f);
            else mano(p, 1, 12.5, 2, 41, f);
            p.objeto = que == 4 ? Persona.TAZA : Persona.PALOMITAS;
            p.cerrados = que == 4 && f > .8;
            p.sonrie = que == 5;
        }
        if (que == 6) {
            mano(p, 0, 11, -4, 33, 1);
            mano(p, 1, 10, 4 + Math.sin(t * 9), 32, 1);
            p.objeto = Persona.CELULAR;
            p.cabezaBaja = 1.2;
            p.sonrie = t % 5 > 3;
        }
        if (que == 7) {
            double b = Math.sin(t * 7), q = Math.abs(Math.cos(t * 7));
            p.cadera -= 1.6 * q;
            p.cabezaGiro = .25 * b;
            mano(p, 0, 6, -13, 30 + 11 * b, 1);
            mano(p, 1, 6, 13, 30 - 11 * b, 1);
            p.pies[b > 0 ? 0 : 1][2] = 2.6 * Math.abs(b);
            p.sonrie = true;
        }
        if (que == 8) {
            double f = Math.abs(Math.sin(t * 5));
            p.cadera += 5 * f;
            for (int s = 0; s < 2; s++) {
                p.pies[s][2] = 6 * f;
                mano(p, s, 3, s == 0 ? -14 : 14, 34 + 14 * f, 1);
            }
            p.sonrie = true;
        }
    }

    /** El pedazo de ciudad donde esta parado: 0 adoquin, 1 duela, 2 pasto, 3 arena, 4 nieve, 5 alfombra roja. */
    private static void piso(final int cual) {
        suelo = cual;
        PISO.borra();
        Arrays.fill(PISO.color, 0);
        PISO.cuerpo(W / 2, 156, 0, 0, 0, 0, 2, 16);
        final int[] base = {0xa8a29a, 0xb87848, 0x7cb450, 0xf0d8a0, 0xf0f4fa, 0xc83c44}, otro = {0x8c867f, 0x9a5f36, 0x6aa244, 0xe2c488, 0xd8e4f0, 0xb03038};
        final int tierra = cual == 3 ? 0xd8b478 : cual == 4 ? 0xb8cce0 : 0x8a5a3a;
        PISO.cilindro(0, 0, -11, -3, 31, 34, tierra, tierra);
        for (int i = 0; i < 5; i++) {
            double a = -.3 + i * .55;
            PISO.bola(Math.cos(a) * 31.6, Math.sin(a) * 31.6, -7 - i * 5 % 3, 1.3, Lienzo.mix(tierra, 0xffffff, .22));
        }
        PISO.parte(17);
        PISO.cilindro(0, 0, -3, 0, 34.6, 34.6, otro[cual], base[cual], new Volumen.Tela() {
            public int color(double x, double y, double z) {
                double d = x * x + y * y * 1;
                int a = (int) Math.floor(x * 7 + 20), b = (int) Math.floor(y * 5 + 20 + (a & 1) * .5);
                double u = x * 7 + 20 - a, w = y * 5 + 20 + (a & 1) * .5 - b;
                int c = base[cual];
                if (cual == 0) c = u < .14 || w < .1 ? 0x6e6862 : (a * 7 + b * 3) % 4 == 0 ? 0xb8b2a8 : (a + b * 5) % 5 == 0 ? 0x98928a : c;
                else if (cual == 1) c = u < .1 || w < .03 ? 0x8a5230 : (a + b * 3) % 3 == 0 ? 0xc48654 : c;
                else if (cual == 5) c = d > .78 ? 0xffd060 : c;
                else c = (a * 13 + b * 7) % 5 == 0 && u > .3 && u < .6 && w > .3 && w < .7 ? otro[cual] : c;
                return d < .1 ? Lienzo.mix(c, 0x1c0c20, .42) : d < .13 ? Lienzo.mix(c, 0x1c0c20, .2) : c;
            }
        });
    }

    /** El monito grande, parado en su pedazo de ciudad: 160 por 216. giro: hacia donde ve, en radianes; 0 es de frente. */
    @JSExport
    @JSByRef
    public static int[] cuadro(double t, int que, double giro, int cual) {
        if (cual != suelo) piso(cual);
        V.empieza(PISO);
        V.cuerpo(W / 2, 156, 0, 0, 0, Math.PI / 4 + giro, 2, 32);
        pose(P, que, t);
        P.dibuja(V, 32);
        V.contorno(LEJOS, 0x140a12);
        pasa(V, SALE);
        return SALE;
    }

    /** Alguien vestido con d en un cuadro de 100 por 142, con los pies en (50, 126). */
    @JSExport
    @JSByRef
    public static int[] mini(int[] d, int que, double t, double giro, double escala) {
        Persona p = new Persona();
        ponle(p, d);
        pose(p, que, t);
        M.borra();
        Arrays.fill(M.color, 0);
        M.cuerpo(MW / 2, 126, 0, 0, 0, Math.PI / 4 + giro, escala, 16);
        p.dibuja(M, 16);
        M.contorno(LEJOS, 0x140a12);
        pasa(M, MINI);
        return MINI;
    }

    // ---------------------------------------------------------------- lugares y casa

    /** Lo que esta abierto: 0 un lugar de la ciudad, 1 una casa. */
    private static final Interior[] ABIERTO = new Interior[2];
    private static final int[][] CUADRO = new int[2][];
    private static final int CAFE_Y = 400, CAFE_H = 520;
    private static Cafeteria cafe;
    private static int[] ropaCafe;

    private static int[] abre(int i, Interior m, int[] ropa) {
        ponle(m.ropaMia, ropa);
        ABIERTO[i] = m;
        CUADRO[i] = new int[m.W * m.H];
        return new int[]{m.W, m.H};
    }

    /** Entra a un lugar de la ciudad; regresa ancho y alto del cuadro. */
    @JSExport
    public static int[] entra(int cual, int[] ropa, int semilla) {
        cafe = null;
        return abre(0, Lugares.abre(cual, semilla), ropa);
    }

    /** La cafeteria de la app, con sus tres laminas en ARGB. */
    @JSExport
    public static int[] entraCafe(@JSByRef int[] dia, @JSByRef int[] noche, @JSByRef int[] mapa, int[] ropa, int semilla) {
        cafe = new Cafeteria(new int[][]{dia, noche, mapa}, semilla);
        ropaCafe = ropa;
        ABIERTO[0] = null;
        CUADRO[0] = new int[Cafeteria.W * CAFE_H];
        return new int[]{Cafeteria.W, CAFE_H};
    }

    /** El cuadro del segundo t, en ABGR; noche va de 0 a 1. */
    @JSExport
    @JSByRef
    public static int[] vive(int i, double t, double noche) {
        int[] de, sale = CUADRO[i];
        int desde = 0;
        if (i == 0 && cafe != null) {
            cafe.dibuja(t, 600, noche > .5 ? 20.6 : 11);
            if (cafe.gente.duenio != null && ropaCafe != null) {
                int mandil = cafe.gente.duenio.p.delantal;
                ponle(cafe.gente.duenio.p, ropaCafe);
                cafe.gente.duenio.p.delantal = mandil;
                ropaCafe = null;
            }
            de = cafe.vista.px;
            desde = CAFE_Y * Cafeteria.W;
        } else de = ABIERTO[i].cuadro(t, noche);
        for (int k = 0; k < sale.length; k++) {
            int c = de[desde + k];
            sale[k] = 0xff000000 | (c & 255) << 16 | c & 0xff00 | c >> 16 & 255;
        }
        return sale;
    }

    /** Donde quedo la cabeza de tu monito, que hace (-1 si va caminando), si esta escondido y cuanta gente hay. */
    @JSExport
    public static double[] estado(int i) {
        if (i == 0 && cafe != null) return new double[]{0, 0, 16, 1, 0};
        Interior m = ABIERTO[i];
        Interior.Ser s = m.mio;
        return new double[]{s.sx, s.sy, s.via != null || s.en == null ? -1 : s.en.que, s.oculto ? 1 : 0, m.gente.size()};
    }

    @JSExport
    public static void toca(int i, double x, double y, double t) {
        if (i == 0 && cafe != null) cafe.toca(x, y + CAFE_Y, t);
        else ABIERTO[i].toca(x, y);
    }

    @JSExport
    public static void cambia(int i, int[] ropa) {
        if (i == 0 && cafe != null) ropaCafe = ropa;
        else if (ABIERTO[i] != null) {
            ponle(ABIERTO[i].ropaMia, ropa);
            ABIERTO[i].mio.p.copia(ABIERTO[i].ropaMia);
        }
    }

    private static Hogar casa() { return (Hogar) ABIERTO[1]; }

    /** Abre una casa. Cada mueble son cinco numeros: que, x, y, altura y giro. */
    @JSExport
    public static int[] casa(int tam, int suelo, int muro, int amigos, int[] ropa, int semilla, String nombre, double[] d) {
        Hogar c = new Hogar(tam, suelo, muro, amigos, semilla);
        c.nombre = nombre;
        for (int i = 0; i + 4 < d.length; i += 5) c.cosas.add(new Hogar.Pieza((int) d[i], d[i + 1], d[i + 2], d[i + 3], (int) d[i + 4]));
        return abre(1, c, ropa);
    }

    /** Una casa de muestra. */
    @JSExport
    public static int[] vecino(int i, int amigos, int[] ropa, int semilla) { return abre(1, Hogar.vecino(i, amigos, semilla), ropa); }

    /** Si la casa cambio, reacomoda lo que estorbe; regresa lo que de plano ya no cupo. */
    @JSExport
    public static int[] acomoda() { return casa().acomoda(); }

    @JSExport
    public static double[] piezas() {
        Hogar c = casa();
        double[] d = new double[c.cosas.size() * 5];
        for (int i = 0; i < c.cosas.size(); i++) {
            Hogar.Pieza p = c.cosas.get(i);
            d[i * 5] = p.que;
            d[i * 5 + 1] = p.x;
            d[i * 5 + 2] = p.y;
            d[i * 5 + 3] = p.z;
            d[i * 5 + 4] = p.rot;
        }
        return d;
    }

    @JSExport
    public static int cual(int x, int y) { return casa().cual(x, y); }

    @JSExport
    public static void escoge(int i) { casa().escogido = i; }

    @JSExport
    public static void agarra(int i, double x, double y) { casa().agarra(i, x, y); }

    @JSExport
    public static boolean lleva(double x, double y) {
        casa().lleva(x, y);
        return casa().cabe;
    }

    /** Lo deja donde esta; si ahi no cabe, regresa a donde estaba. */
    @JSExport
    public static boolean suelta() { return casa().suelta(); }

    @JSExport
    public static boolean voltea(int i) { return casa().voltea(i); }

    @JSExport
    public static int compra(int que) { return casa().compra(que); }

    @JSExport
    public static void quita(int i) { casa().quita(i); }

    @JSExport
    public static void antoja(int i) { casa().antoja(i); }

    @JSExport
    public static void nombra(String s) {
        casa().nombre = s;
        casa().rehaz();
    }

    private static void lista(StringBuilder b, String k, String[] n, int[] cuesta) {
        b.append('"').append(k).append("\":[");
        for (int i = 0; i < n.length; i++) b.append(i == 0 ? "" : ",").append("[\"").append(n[i]).append("\",").append(cuesta == null ? 0 : cuesta[i]).append(']');
        b.append("],");
    }

    /** Todo lo que se vende, en JSON. */
    @JSExport
    public static String catalogo() {
        StringBuilder b = new StringBuilder("{");
        lista(b, "colecciones", Hogar.COLECCIONES, null);
        lista(b, "suelos", Hogar.SUELOS, Hogar.CUESTA_SUELO);
        lista(b, "muros", Hogar.MUROS, Hogar.CUESTA_MURO);
        b.append("\"cosas\":[");
        for (int i = 0; i < Hogar.MERCADO.length; i++) {
            Hogar.Articulo a = Hogar.MERCADO[i];
            b.append(i == 0 ? "" : ",").append("{\"k\":\"").append(a.clave).append("\",\"n\":\"").append(a.nombre).append("\",\"t\":\"").append(a.texto)
                    .append("\",\"c\":").append(a.coleccion).append(",\"tipo\":").append(a.tipo).append(",\"p\":").append(a.precio).append('}');
        }
        return b.append("]}").toString();
    }

    private static int[] voltea(int[] px) {
        for (int i = 0; i < px.length; i++) px[i] = px[i] == 0 ? 0 : 0xff000000 | (px[i] & 255) << 16 | px[i] & 0xff00 | px[i] >> 16 & 255;
        return px;
    }

    @JSExport
    @JSByRef
    public static int[] vitrina(int que, int rot, int w, int h, double t) { return voltea(Hogar.vitrina(que, rot, w, h, t)); }

    /** Un pedazo de piso (0) o de pared (1). */
    @JSExport
    @JSByRef
    public static int[] muestra(int de, int cual, int w, int h) {
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            double a = x - w / 2., b = (y - h / 2.) * 2;
            px[y * w + x] = 0xff000000 | (de == 0 ? Hogar.suelo(cual, 150 + (a + b) * .70711, 150 + (b - a) * .70711) : Hogar.muro(cual, x * 1.5, (h - y) * 158. / h));
        }
        return voltea(px);
    }

    private static void pasa(Volumen v, int[] sale) {
        for (int i = 0; i < sale.length; i++) {
            int c = v.color[i];
            sale[i] = v.id[i] == 0 && c == 0 ? 0 : 0xff000000 | (c & 255) << 16 | c & 0xff00 | c >> 16 & 255;
        }
    }
}
