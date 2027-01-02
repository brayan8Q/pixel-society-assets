package com.pixelsociety.fondovivo;

/**
 * Lo comun a los escenarios de un solo personaje, vistos de lado.
 *
 * Todo depende de t, asi que el cuadro en t=0 y el cuadro en t=ciclo son identicos (loop sin corte).
 *
 * Cada cuadro va en dos pasos: el fondo se dibuja en un lienzo de trabajo que puede ser mas ancho que la pantalla y se
 * recorta renglon por renglon segun la inclinacion del celular; el frente se dibuja encima, corrido parejo.
 */
abstract class Mundo extends Escenario implements Muneco.Luz {
    private final Lienzo trabajo;
    private final int margen;
    /** Donde se dibuja ahora. */
    Lienzo out;
    Vida vida;

    /** Cuantas horas del dia pasan por segundo; solo en los videos de un dia completo. */
    double prisa;
    /** Toques recientes: {x, y, segundo en que paso}. */
    final double[][] toques = new double[6][];

    Mundo(int anchoTrabajo, int ancho, int alto) {
        super(ancho, alto);
        trabajo = new Lienzo(anchoTrabajo, alto);
        margen = (anchoTrabajo - ancho) / 2;
        out = trabajo;
    }

    /** Lo que va detras del personaje. */
    abstract void fondo(double hora);

    /** El personaje y lo que tiene cerca. */
    abstract void frente(double hora);

    /** Pixeles que se corre cada renglon del fondo con el celular totalmente inclinado. */
    abstract double lejania(int y);

    abstract double cercania();

    /** 0 = pleno dia, 1 = noche cerrada. */
    abstract double noche();

    @Override
    void viste(Aspecto a) {
        vida.muneco.aspecto = a;
    }

    @Override
    void saluda(double segundo) {
        vida.pide(Vida.SALUDAR, segundo);
    }

    @Override
    void teVe(double segundo, double hora) {
        vida.teVe(segundo, hora);
    }

    @Override
    boolean tocaGato(double x, double y) {
        return vida.tocaGato(x, y);
    }

    @Override
    void toca(double x, double y, double segundo) {
        System.arraycopy(toques, 0, toques, 1, toques.length - 1);
        toques[0] = new double[]{x, y, segundo};
    }

    @Override
    double adentro(double x) {
        return x + margen + Math.round(inclina * cercania());
    }

    @Override
    void dibuja(double t, double ciclo, double hora) {
        corrido = t;
        this.t = t % ciclo;
        this.ciclo = ciclo;
        vida.avanza(t, hora);
        out = trabajo;
        fondo(hora);
        for (int y = 0; y < vista.h; y++) {
            int d = margen + (int) Math.round(inclina * lejania(y)), r = y * trabajo.w, s = y * vista.w;
            if (d >= 0 && d + vista.w <= trabajo.w) System.arraycopy(trabajo.px, r + d, vista.px, s, vista.w);
            else for (int x = 0; x < vista.w; x++) vista.px[s + x] = trabajo.px[r + Lienzo.refleja(x + d, trabajo.w)];
        }
        out = vista;
        vista.ox = -margen - (int) Math.round(inclina * cercania());
        frente(hora);
        vista.ox = 0;
    }
}
