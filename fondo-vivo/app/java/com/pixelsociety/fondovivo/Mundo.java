package com.pixelsociety.fondovivo;

/**
 * Lo comun a todos los escenarios.
 *
 * Todo el movimiento depende de t y de la duracion del ciclo, con frecuencias ajustadas a vueltas completas,
 * asi que el cuadro en t=0 y el cuadro en t=ciclo son identicos (loop sin corte).
 *
 * Cada cuadro va en dos pasos: el fondo se dibuja en un lienzo de trabajo que puede ser mas ancho que la pantalla y se
 * recorta renglon por renglon segun la inclinacion del celular; el frente se dibuja encima, corrido parejo.
 */
abstract class Mundo implements Muneco.Luz {
    /** Lo que se ve: listo para pasar a la pantalla. */
    final Lienzo vista;
    private final Lienzo trabajo;
    private final int margen;
    /** Donde se dibuja ahora. */
    Lienzo out;
    Vida vida;

    double t, ciclo;
    /** Segundos sin dar la vuelta, para medir cuanto hace de un toque. */
    double corrido;
    /** Texto HH:MM, o null si no hay reloj. */
    String reloj;
    /** Pila 0..1. */
    double pila = 1;
    boolean cargando;
    /** Inclinacion del celular, -1..1. */
    double inclina;
    /** Cuantas horas del dia pasan por segundo; solo en los videos de un dia completo. */
    double prisa;
    /** Toques recientes: {x, y, segundo en que paso}. */
    final double[][] toques = new double[6][];

    Mundo(int anchoTrabajo, int ancho, int alto) {
        trabajo = new Lienzo(anchoTrabajo, alto);
        vista = new Lienzo(ancho, alto);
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

    void toca(double x, double y, double segundo) {
        System.arraycopy(toques, 0, toques, 1, toques.length - 1);
        toques[0] = new double[]{x, y, segundo};
    }

    /** De coordenadas de la pantalla a las del escenario. */
    double adentro(double x) {
        return x + margen + Math.round(inclina * cercania());
    }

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

    /** Se apaga o se prende por puntitos al cambiar de escenario: 0 = normal, 1 = negro. */
    void apaga(double f) {
        if (f <= 0) return;
        for (int y = 0; y < vista.h; y++) for (int x = 0; x < vista.w; x++) {
            if (Lienzo.bayer(x / 3, y / 3) < f) vista.px[y * vista.w + x] = 0xff0a0818;
        }
    }

    // ---------------------------------------------------------------- tiempo

    /** Vueltas completas por ciclo mas cercanas a una frecuencia en Hz. */
    double vueltas(double hz) {
        return Math.max(1, Math.round(hz * ciclo));
    }

    double onda(double hz, double fase) {
        return Math.sin(2 * Math.PI * (vueltas(hz) * t / ciclo + fase));
    }

    /** Avance 0..1 que se repite a la frecuencia dada. */
    double paso(double hz, double fase) {
        double v = vueltas(hz) * t / ciclo + fase;
        return v - Math.floor(v);
    }

    /** Numero de repeticion, estable al dar la vuelta el ciclo. */
    int cuenta(double hz, double fase) {
        int n = (int) vueltas(hz);
        return (((int) Math.floor(n * t / ciclo + fase)) % n + n) % n;
    }

    static double suave(double a, double b, double x) {
        x = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return x * x * (3 - 2 * x);
    }
}
