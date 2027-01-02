package com.pixelsociety.fondovivo;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;

/** Pasa la escena a un Canvas, agrandada a multiplos enteros para que cada pixel quede cuadrado. */
final class Pintor {
    /** Vuelta larga: las nubes alcanzan a cruzar toda la pantalla. */
    private static final double CICLO = 240;

    final Escena escena = new Escena();
    private final Bitmap mapa = Bitmap.createBitmap(Escena.W, Escena.H, Bitmap.Config.ARGB_8888);
    private final Paint brocha = new Paint();
    private final Rect destino = new Rect();

    Pintor() {
        brocha.setFilterBitmap(false);
        brocha.setDither(false);
        brocha.setAntiAlias(false);
    }

    /** Escala entera que cubre la pantalla; lo que sobra se recorta parejo. En 1440x3120 es 6 exacto. */
    void acomoda(int ancho, int alto) {
        int k = Math.max((ancho + Escena.W - 1) / Escena.W, (alto + Escena.H - 1) / Escena.H);
        int x = (ancho - Escena.W * k) / 2, y = (alto - Escena.H * k) / 2;
        destino.set(x, y, x + Escena.W * k, y + Escena.H * k);
    }

    void toca(float x, float y, double segundo) {
        double k = destino.width() / (double) Escena.W;
        escena.toca((x - destino.left) / k, (y - destino.top) / k, segundo);
    }

    void calcula(double segundo, double hora, String reloj) {
        escena.reloj = reloj;
        escena.dibuja(segundo, CICLO, hora);
        mapa.setPixels(escena.out.px, 0, Escena.W, 0, 0, Escena.W, Escena.H);
    }

    void pinta(Canvas c) {
        c.drawBitmap(mapa, null, destino, brocha);
    }
}
