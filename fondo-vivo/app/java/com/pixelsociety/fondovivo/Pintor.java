package com.pixelsociety.fondovivo;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;

/** Pasa el escenario a un Canvas, agrandado a multiplos enteros para que cada pixel quede cuadrado. */
final class Pintor {
    /** Vuelta larga: las nubes alcanzan a cruzar toda la pantalla. */
    private static final double CICLO = 240;
    /** Segundos que tarda en apagarse y prenderse al cambiar de escenario. */
    private static final double CAMBIO = .45;

    private final Resources res;
    private final Paint brocha = new Paint();
    private final Rect destino = new Rect();
    private Mundo mundo;
    private Bitmap mapa;
    private int cual = -1, siguiente = -1;
    private double cambioEn = -99;
    private Aspecto aspecto = new Aspecto();
    private int ancho = 1, alto = 1;

    Pintor(Resources res) {
        this.res = res;
        brocha.setFilterBitmap(false);
        brocha.setDither(false);
        brocha.setAntiAlias(false);
    }

    Mundo mundo() {
        return mundo;
    }

    int escenario() {
        return siguiente >= 0 ? siguiente : cual;
    }

    void viste(Aspecto a) {
        aspecto = a;
        if (mundo != null) mundo.vida.muneco.aspecto = a;
    }

    /** Cambia de escenario; la primera vez de golpe, despues con transicion. */
    void escoge(int nuevo, double segundo) {
        if (nuevo == escenario()) return;
        if (mundo == null) {
            monta(nuevo);
            mundo.vida.pide(Vida.SALUDAR, segundo);
        } else {
            siguiente = nuevo;
            cambioEn = segundo;
        }
    }

    private void monta(int nuevo) {
        Mundo antes = mundo;
        mundo = null;      // que se pueda liberar el anterior antes de cargar el otro
        mundo = nuevo == Ajustes.MONTANA ? new Montana(arte()) : new Azotea();
        mundo.vida.muneco.aspecto = aspecto;
        if (antes != null) {
            mundo.pila = antes.pila;
            mundo.cargando = antes.cargando;
            mundo.inclina = antes.inclina;
        }
        cual = nuevo;
        siguiente = -1;
        mapa = Bitmap.createBitmap(mundo.vista.w, mundo.vista.h, Bitmap.Config.ARGB_8888);
        acomoda(ancho, alto);
    }

    private int[][] arte() {
        int[] ids = {R.drawable.montana_alba, R.drawable.montana_dia, R.drawable.montana_tarde, R.drawable.montana_noche};
        int[][] px = new int[ids.length][Montana.W * Montana.H];
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        for (int i = 0; i < ids.length; i++) {
            Bitmap b = BitmapFactory.decodeResource(res, ids[i], o);
            b.getPixels(px[i], 0, Montana.W, 0, 0, Montana.W, Montana.H);
            b.recycle();
        }
        return px;
    }

    /** Escala entera que cubre la pantalla; lo que sobra se recorta parejo. En 1440x3120 es exacto. */
    void acomoda(int ancho, int alto) {
        this.ancho = ancho;
        this.alto = alto;
        if (mundo == null) return;
        int w = mundo.vista.w, h = mundo.vista.h, k = Math.max((ancho + w - 1) / w, (alto + h - 1) / h);
        int x = (ancho - w * k) / 2, y = (alto - h * k) / 2;
        destino.set(x, y, x + w * k, y + h * k);
    }

    /** Verdadero si le tocaron al gato, que es como se cambia de escenario. */
    boolean toca(float x, float y, double segundo) {
        double k = destino.width() / (double) mundo.vista.w;
        double ex = mundo.adentro((x - destino.left) / k), ey = (y - destino.top) / k;
        if (mundo.vida.tocaGato(ex, ey)) return true;
        mundo.toca(ex, ey, segundo);
        return false;
    }

    void calcula(double segundo, double hora, String reloj) {
        double f = (segundo - cambioEn) / CAMBIO;
        if (siguiente >= 0 && f >= 1) {
            monta(siguiente);
            mundo.vida.teVe(segundo, hora);
            cambioEn = segundo - CAMBIO;
            f = 1;
        }
        mundo.reloj = reloj;
        mundo.dibuja(segundo, CICLO, hora);
        if (f >= 0 && f < 2) mundo.apaga(1 - Math.abs(f - 1));
        mapa.setPixels(mundo.vista.px, 0, mundo.vista.w, 0, 0, mundo.vista.w, mundo.vista.h);
    }

    void pinta(Canvas c) {
        c.drawBitmap(mapa, null, destino, brocha);
    }
}
