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

    private static void pasa(Volumen v, int[] sale) {
        for (int i = 0; i < sale.length; i++) {
            int c = v.color[i];
            sale[i] = v.id[i] == 0 && c == 0 ? 0 : 0xff000000 | (c & 255) << 16 | c & 0xff00 | c >> 16 & 255;
        }
    }
}
