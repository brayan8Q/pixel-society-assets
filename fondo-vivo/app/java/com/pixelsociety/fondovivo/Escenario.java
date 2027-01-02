package com.pixelsociety.fondovivo;

/**
 * Lo que tiene todo escenario: el cuadro que se ve, el reloj de las animaciones y los datos del celular.
 *
 * El movimiento depende de t y de la duracion del ciclo, con frecuencias ajustadas a vueltas completas, asi que lo que va
 * y viene da la vuelta al ciclo sin brincos.
 */
abstract class Escenario {
    /** Lo que se ve: listo para pasar a la pantalla. */
    final Lienzo vista;

    double t, ciclo;
    /** Segundos sin dar la vuelta, para medir cuanto hace de algo. */
    double corrido;
    /** Texto HH:MM, o null si no hay reloj. */
    String reloj;
    /** Pila 0..1. */
    double pila = 1;
    boolean cargando;
    /** Inclinacion del celular, -1..1. */
    double inclina;

    Escenario(int ancho, int alto) {
        vista = new Lienzo(ancho, alto);
    }

    /** @param t segundos corridos, @param ciclo cada cuanto se repite, @param hora 0..24 */
    abstract void dibuja(double t, double ciclo, double hora);

    /** Cambia como se ve el personaje. */
    abstract void viste(Aspecto a);

    /** Acaban de poner el fondo. */
    abstract void saluda(double segundo);

    /** Acaban de desbloquear el celular. */
    abstract void teVe(double segundo, double hora);

    /** Un toque en (x, y) del escenario. */
    abstract void toca(double x, double y, double segundo);

    /** Si ahi esta el gato. */
    abstract boolean tocaGato(double x, double y);

    /** Cuadros por segundo que conviene dibujar. */
    int cuadros() {
        return 24;
    }

    /** De coordenadas de la pantalla a las del escenario. */
    double adentro(double x) {
        return x;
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
