package com.pixelsociety.fondovivo;

/**
 * Motor 2.5D: dibuja volumenes 3D sencillos (elipsoides, capsulas, cajas, cilindros) en vista isometrica y los convierte
 * a pixel art: pocos tonos, contorno oscuro y profundidad real por pixel, asi que todo se tapa como debe.
 *
 * Mundo: X baja hacia la derecha de la pantalla, Y baja hacia la izquierda, Z sube. Una unidad es un pixel a lo ancho.
 */
final class Volumen {
    /** Color segun el punto de la superficie (direccion local unitaria: x al frente, y a la izquierda, z arriba), o -1 si ahi no hay nada. */
    interface Tela {
        int color(double x, double y, double z);
    }

    final int w, h;
    final int[] color;
    final float[] z;
    final short[] id;
    /** Seno y coseno de la altura de la camara. */
    final double sen, cos;
    private static final double D = Math.sqrt(.5);

    // cuerpo actual
    private double wx, wy, wz, cy, sy, esc = 1, pw;
    private int sx, sY;
    private double rx, ry, nx, ny, nz, kx, ky, kz;
    private short grupo;
    /** Cuanto brilla por si mismo lo que se dibuja ahora: no le afecta la noche. */
    boolean brilla;
    final boolean[] luce;

    Volumen(int w, int h, double pendiente) {
        this.w = w;
        this.h = h;
        sen = pendiente;
        cos = Math.sqrt(1 - sen * sen);
        color = new int[w * h];
        z = new float[w * h];
        id = new short[w * h];
        luce = new boolean[w * h];
    }

    double pantallaX(double x, double y) { return (x - y) * D; }
    double pantallaY(double x, double y, double z) { return (x + y) * D * sen - z * cos; }
    double hondo(double x, double y, double z) { return (x + y) * D * cos + z * sen; }

    /** Empieza un cuerpo parado en (x, y, z) de mundo, viendo hacia el angulo giro, con su escala. ox, oy: origen en pantalla. */
    void cuerpo(double ox, double oy, double x, double y, double zz, double giro, double escala, int grupo) {
        wx = x; wy = y; wz = zz;
        esc = escala;
        cy = Math.cos(giro);
        sy = Math.sin(giro);
        sx = (int) Math.round(ox + pantallaX(x, y));
        sY = (int) Math.round(oy + pantallaY(x, y, zz));
        pw = hondo(x, y, zz);
        // base de la camara en coordenadas locales
        rx = D * cy - D * sy;
        ry = -D * sy - D * cy;
        nx = -sen * D * (cy + sy);
        ny = -sen * D * (cy - sy);
        nz = cos;
        kx = cos * D * (cy + sy);
        ky = cos * D * (cy - sy);
        kz = sen;
        this.grupo = (short) grupo;
    }

    /** Empieza un cuadro encima de un fondo que ya trae figuras. */
    void empieza(Volumen quieto) {
        System.arraycopy(quieto.color, 0, color, 0, color.length);
        System.arraycopy(quieto.z, 0, z, 0, z.length);
        System.arraycopy(quieto.id, 0, id, 0, id.length);
        System.arraycopy(quieto.luce, 0, luce, 0, luce.length);
    }

    void parte(int g) { grupo = (short) g; }

    /** Lo trae un poco hacia la camara, para pararse encima de algo que tapa. */
    void acerca(double d) { pw += d; }

    private double u(double x, double y) { return (rx * x + ry * y) * esc; }
    private double v(double x, double y, double z) { return -(nx * x + ny * y + nz * z) * esc; }

    static int tono(int c, double l) {
        if (l > .78) return Lienzo.mix(c, 0xfff4e0, .26);
        if (l > .3) return c;
        if (l > -.12) return Lienzo.mix(c, 0x1c0c20, .26);
        return Lienzo.mix(c, 0x1c0c20, .46);
    }

    private void pon(int px, int py, double ww, double a, double b, double c, int col) {
        int i = py * w + px;
        float d = (float) (pw + ww * esc);
        if (d <= z[i]) return;
        // luz desde arriba a la izquierda
        double l = -.46 * (rx * a + ry * b) + .72 * (nx * a + ny * b + nz * c) + .52 * (kx * a + ky * b + kz * c);
        z[i] = d;
        color[i] = tono(col, l);
        id[i] = grupo;
        luce[i] = brilla;
    }

    void elipse(double cx, double cY, double cz, double a, double b, double c, int col) {
        elipse(cx, cY, cz, a, b, c, col, null);
    }

    void elipse(double cx, double cY, double cz, double a, double b, double c, int col, Tela tela) {
        double mu = sx + u(cx, cY), mv = sY + v(cx, cY, cz);
        double eu = Math.sqrt(rx * rx * a * a + ry * ry * b * b) * esc, ev = Math.sqrt(nx * nx * a * a + ny * ny * b * b + nz * nz * c * c) * esc;
        int x0 = Math.max(0, (int) Math.floor(mu - eu)), x1 = Math.min(w - 1, (int) Math.ceil(mu + eu));
        int y0 = Math.max(0, (int) Math.floor(mv - ev)), y1 = Math.min(h - 1, (int) Math.ceil(mv + ev));
        double dx = kx / a, dy = ky / b, dz = kz / c, A = dx * dx + dy * dy + dz * dz;
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
            double p = (x + .5 - sx) / esc, q = -(y + .5 - sY) / esc;
            double ox = (rx * p + nx * q - cx) / a, oy = (ry * p + ny * q - cY) / b, oz = (nz * q - cz) / c;
            double B = ox * dx + oy * dy + oz * dz, C = ox * ox + oy * oy + oz * oz - 1, dis = B * B - A * C;
            if (dis < 0) continue;
            double t = (-B + Math.sqrt(dis)) / A;
            double lx = ox + dx * t, ly = oy + dy * t, lz = oz + dz * t;
            int k = tela == null ? col : tela.color(lx, ly, lz);
            if (k < 0) continue;
            double gx = lx / a, gy = ly / b, gz = lz / c, g = Math.sqrt(gx * gx + gy * gy + gz * gz);
            pon(x, y, t, gx / g, gy / g, gz / g, k);
        }
    }

    void bola(double x, double y, double z, double r, int c) { elipse(x, y, z, r, r, r, c, null); }

    /** Capsula de a hasta b: bolas encimadas, con la luz calculada sobre el eje para que salga lisa. */
    void tubo(double[] a, double[] b, double r0, double r1, int c) {
        double ax = b[0] - a[0], ay = b[1] - a[1], az = b[2] - a[2], l = Math.sqrt(ax * ax + ay * ay + az * az);
        int n = Math.max(1, (int) Math.ceil(l / Math.max(.8, Math.min(r0, r1) * .36)));
        for (int i = 0; i <= n; i++) {
            double f = i / (double) n, cx = a[0] + ax * f, cY = a[1] + ay * f, cz = a[2] + az * f, r = r0 + (r1 - r0) * f;
            double mu = sx + u(cx, cY), mv = sY + v(cx, cY, cz), e = r * esc;
            int x0 = Math.max(0, (int) Math.floor(mu - e)), x1 = Math.min(w - 1, (int) Math.ceil(mu + e));
            int y0 = Math.max(0, (int) Math.floor(mv - e)), y1 = Math.min(h - 1, (int) Math.ceil(mv + e));
            for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
                double p = (x + .5 - sx) / esc, q = -(y + .5 - sY) / esc;
                double ox = rx * p + nx * q - cx, oy = ry * p + ny * q - cY, oz = nz * q - cz;
                double B = ox * kx + oy * ky + oz * kz, dis = B * B - (ox * ox + oy * oy + oz * oz - r * r);
                if (dis < 0) continue;
                double t = -B + Math.sqrt(dis), lx = ox + kx * t + cx - a[0], ly = oy + ky * t + cY - a[1], lz = oz + kz * t + cz - a[2];
                double g = l < 1e-6 ? 0 : Math.max(0, Math.min(1, (lx * ax + ly * ay + lz * az) / (l * l)));
                lx -= ax * g; ly -= ay * g; lz -= az * g;
                double m = Math.sqrt(lx * lx + ly * ly + lz * lz) + 1e-9;
                pon(x, y, t, lx / m, ly / m, lz / m, c);
            }
        }
    }

    /** Caja alineada al cuerpo: de (x0,y0,z0) a (x1,y1,z1). tela recibe la posicion 0..1 en la caja; col2 es el color de la tapa. */
    void caja(double x0, double y0, double z0, double x1, double y1, double z1, int col, int col2, Tela tela) {
        double a = 1e9, b = -1e9, c = 1e9, d = -1e9;
        for (int i = 0; i < 8; i++) {
            double px = (i & 1) == 0 ? x0 : x1, py = (i & 2) == 0 ? y0 : y1, pz = (i & 4) == 0 ? z0 : z1;
            double uu = u(px, py), vv = v(px, py, pz);
            a = Math.min(a, uu); b = Math.max(b, uu); c = Math.min(c, vv); d = Math.max(d, vv);
        }
        int X0 = Math.max(0, (int) Math.floor(sx + a)), X1 = Math.min(w - 1, (int) Math.ceil(sx + b));
        int Y0 = Math.max(0, (int) Math.floor(sY + c)), Y1 = Math.min(h - 1, (int) Math.ceil(sY + d));
        for (int y = Y0; y <= Y1; y++) for (int x = X0; x <= X1; x++) {
            double p = (x + .5 - sx) / esc, q = -(y + .5 - sY) / esc;
            double ox = rx * p + nx * q, oy = ry * p + ny * q, oz = nz * q;
            double lo = -1e9, hi = 1e9;
            int cara = 0;
            double t0, t1;
            if (Math.abs(kx) > 1e-9) {
                t0 = (x0 - ox) / kx; t1 = (x1 - ox) / kx;
                if (t0 > t1) { double s = t0; t0 = t1; t1 = s; }
                if (t1 < hi) { hi = t1; cara = 1; }
                lo = Math.max(lo, t0);
            } else if (ox < x0 || ox > x1) continue;
            if (Math.abs(ky) > 1e-9) {
                t0 = (y0 - oy) / ky; t1 = (y1 - oy) / ky;
                if (t0 > t1) { double s = t0; t0 = t1; t1 = s; }
                if (t1 < hi) { hi = t1; cara = 2; }
                lo = Math.max(lo, t0);
            } else if (oy < y0 || oy > y1) continue;
            t0 = (z0 - oz) / kz; t1 = (z1 - oz) / kz;
            if (t1 < hi) { hi = t1; cara = 3; }
            lo = Math.max(lo, t0);
            if (lo > hi) continue;
            double lx = ox + kx * hi, ly = oy + ky * hi, lz = oz + kz * hi;
            int k = cara == 3 ? col2 : col;
            if (tela != null) {
                k = tela.color((lx - x0) / (x1 - x0), (ly - y0) / (y1 - y0), (lz - z0) / (z1 - z0));
                if (k < 0) continue;
            }
            pon(x, y, hi, cara == 1 ? Math.signum(kx) : 0, cara == 2 ? Math.signum(ky) : 0, cara == 3 ? 1 : 0, k);
        }
    }

    void caja(double x0, double y0, double z0, double x1, double y1, double z1, int col) { caja(x0, y0, z0, x1, y1, z1, col, col, null); }

    /** Cono o cilindro parado: radio r0 abajo y r1 arriba. */
    void cilindro(double cx, double cY, double z0, double z1, double r0, double r1, int col, int tapa) { cilindro(cx, cY, z0, z1, r0, r1, col, tapa, null); }

    void cilindro(double cx, double cY, double z0, double z1, double r0, double r1, int col, int tapa, Tela arriba) {
        double r = Math.max(r0, r1), mu = sx + u(cx, cY), eu = r * esc;
        int X0 = Math.max(0, (int) Math.floor(mu - eu)), X1 = Math.min(w - 1, (int) Math.ceil(mu + eu));
        int Y0 = Math.max(0, (int) Math.floor(sY + v(cx, cY, z1) - r * sen * esc)), Y1 = Math.min(h - 1, (int) Math.ceil(sY + v(cx, cY, z0) + r * sen * esc));
        double m = (r1 - r0) / (z1 - z0);
        for (int y = Y0; y <= Y1; y++) for (int x = X0; x <= X1; x++) {
            double p = (x + .5 - sx) / esc, q = -(y + .5 - sY) / esc;
            double ox = rx * p + nx * q - cx, oy = ry * p + ny * q - cY, oz = nz * q;
            double tt = (z1 - oz) / kz, hx = ox + kx * tt, hy = oy + ky * tt;
            if (hx * hx + hy * hy <= r1 * r1) {
                pon(x, y, tt, 0, 0, 1, arriba == null ? tapa : arriba.color(hx / r1, hy / r1, 1));
                continue;
            }
            double ra = r0 + m * (oz - z0), A = kx * kx + ky * ky - m * m * kz * kz, B = ox * kx + oy * ky - ra * m * kz, C = ox * ox + oy * oy - ra * ra;
            double dis = B * B - A * C;
            if (dis < 0) continue;
            double t = (-B + Math.sqrt(dis)) / A, lz = oz + kz * t;
            if (lz < z0 || lz > z1) continue;
            double a = ox + kx * t, b = oy + ky * t, g = Math.sqrt(a * a + b * b);
            pon(x, y, t, a / g, b / g, -m * .7, col);
        }
    }

    /** Contorno: por fuera de cada figura, y mas suave entre partes de la misma. Las figuras usan grupos de 16 en 16. */
    void contorno(float[] fondoZ, int orilla) {
        int[] c = color.clone();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int i = y * w + x, mejor = 0;
            for (int v = 0; v < 4; v++) {
                int X = x + (v == 0 ? 1 : v == 1 ? -1 : 0), Y = y + (v == 2 ? 1 : v == 3 ? -1 : 0);
                if (X < 0 || Y < 0 || X >= w || Y >= h) continue;
                int j = Y * w + X;
                if (id[j] == 0 || id[j] == id[i]) continue;
                float dj = z[j], di = id[i] == 0 ? fondoZ[i] : z[i];
                if (id[i] == 0 || id[i] >> 4 != id[j] >> 4) {
                    if (dj > di) mejor = 2;
                } else if (dj > di + 1.3f) mejor = Math.max(mejor, 1);
            }
            if (mejor == 2) c[i] = orilla | 0x1000000;
            else if (mejor == 1) c[i] = Lienzo.mix(color[i], 0x160a14, .5);
        }
        System.arraycopy(c, 0, color, 0, c.length);
    }
}
