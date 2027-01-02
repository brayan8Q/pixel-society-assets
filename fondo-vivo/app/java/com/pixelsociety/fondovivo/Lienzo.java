package com.pixelsociety.fondovivo;

/** Lienzo de pixeles ARGB con las operaciones basicas de dibujo. Java puro: corre igual en el celular y en la PC. */
final class Lienzo {
    final int w, h;
    final int[] px;
    /** Corrimiento horizontal de todo lo que se dibuja: da profundidad al inclinar el celular. */
    int ox;

    /** Matriz de Bayer 4x4: el tramado clasico del pixel art. */
    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};

    Lienzo(int w, int h) {
        this.w = w;
        this.h = h;
        px = new int[w * h];
    }

    static double bayer(int x, int y) {
        return (BAYER[(y & 3) * 4 + (x & 3)] + 0.5) / 16.0;
    }

    void limpia() {
        java.util.Arrays.fill(px, 0);
    }

    void punto(int x, int y, int c) {
        x += ox;
        if (x >= 0 && y >= 0 && x < w && y < h) px[y * w + x] = 0xff000000 | c;
    }

    int lee(int x, int y) {
        x += ox;
        return (x >= 0 && y >= 0 && x < w && y < h) ? px[y * w + x] : 0;
    }

    /** Mezcla normal con opacidad a (0..1). */
    void mezcla(int x, int y, int c, double a) {
        x += ox;
        if (a <= 0 || x < 0 || y < 0 || x >= w || y >= h) return;
        int i = y * w + x;
        px[i] = 0xff000000 | mix(px[i], c, a > 1 ? 1 : a);
    }

    /** Mezcla aditiva: luz que se suma. */
    void suma(int x, int y, int c, double a) {
        x += ox;
        if (a <= 0 || x < 0 || y < 0 || x >= w || y >= h) return;
        int i = y * w + x, p = px[i];
        int r = Math.min(255, (p >> 16 & 255) + (int) ((c >> 16 & 255) * a));
        int g = Math.min(255, (p >> 8 & 255) + (int) ((c >> 8 & 255) * a));
        int b = Math.min(255, (p & 255) + (int) ((c & 255) * a));
        px[i] = 0xff000000 | r << 16 | g << 8 | b;
    }

    void rect(int x, int y, int rw, int rh, int c) {
        for (int j = y; j < y + rh; j++) for (int i = x; i < x + rw; i++) punto(i, j, c);
    }

    void linea(int x0, int y0, int x1, int y1, int c) {
        int dx = Math.abs(x1 - x0), sx = x0 < x1 ? 1 : -1;
        int dy = -Math.abs(y1 - y0), sy = y0 < y1 ? 1 : -1, e = dx + dy;
        while (true) {
            punto(x0, y0, c);
            if (x0 == x1 && y0 == y1) return;
            int e2 = 2 * e;
            if (e2 >= dy) { e += dy; x0 += sx; }
            if (e2 <= dx) { e += dx; y0 += sy; }
        }
    }

    /** Resplandor redondo en escalones tramados (nada de degradado liso). */
    void brillo(double cx, double cy, double r, int c, double fuerza) {
        if (fuerza <= 0.01) return;
        int x0 = (int) Math.floor(cx - r), x1 = (int) Math.ceil(cx + r);
        int y0 = (int) Math.floor(cy - r), y1 = (int) Math.ceil(cy + r);
        for (int y = Math.max(0, y0); y <= Math.min(h - 1, y1); y++) {
            for (int x = Math.max(-ox, x0); x <= Math.min(w - 1 - ox, x1); x++) {
                double d = Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy)) / r;
                if (d >= 1) continue;
                double f = (1 - d) * (1 - d);
                f = Math.floor(f * 6 + bayer(x, y)) / 6.0;
                if (f > 0) suma(x, y, c, f * fuerza);
            }
        }
    }

    /** Copia encima lo que no sea transparente, con el corrimiento; en las orillas se refleja para no dejar huecos. */
    void pega(Lienzo o) {
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int c = o.px[y * w + refleja(x - ox, w)];
            if (c != 0) px[y * w + x] = c;
        }
    }

    static int refleja(int x, int w) {
        return x < 0 ? -x : x >= w ? 2 * w - 2 - x : x;
    }

    // ---- color ----

    static int mix(int a, int b, double f) {
        int k = (int) (f * 256);
        int r = (a >> 16 & 255) + (((b >> 16 & 255) - (a >> 16 & 255)) * k >> 8);
        int g = (a >> 8 & 255) + (((b >> 8 & 255) - (a >> 8 & 255)) * k >> 8);
        int l = (a & 255) + (((b & 255) - (a & 255)) * k >> 8);
        return r << 16 | g << 8 | l;
    }

    static int mul(int a, int b) {
        return (a >> 16 & 255) * (b >> 16 & 255) / 255 << 16
                | (a >> 8 & 255) * (b >> 8 & 255) / 255 << 8
                | (a & 255) * (b & 255) / 255;
    }

    static int escala(int c, double f) {
        int r = Math.min(255, (int) ((c >> 16 & 255) * f));
        int g = Math.min(255, (int) ((c >> 8 & 255) * f));
        int b = Math.min(255, (int) ((c & 255) * f));
        return r << 16 | g << 8 | b;
    }

    /** Numero pseudoaleatorio fijo 0..1 a partir de tres enteros. */
    static double azar(int a, int b, int c) {
        int n = a * 374761393 + b * 668265263 + c * 1274126177;
        n = (n ^ n >>> 13) * 1274126177;
        n ^= n >>> 16;
        return (n & 0x7fffffff) / 2147483648.0;
    }
}
