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
    private double esc = 1;
    /** Profundidad del origen del cuerpo actual. */
    double pw;
    int sx, sY;
    private double rx, ry, rz, nx, ny, nz, kx, ky, kz;
    private short grupo;
    /** Cuanto brilla por si mismo lo que se dibuja ahora: no le afecta la noche. */
    boolean brilla;
    /** El color se queda tal cual, sin sombrear segun hacia donde ve la cara. */
    boolean plano;
    /** Acabado de los interiores: sombras con color, filos con luz y brillo de barniz. */
    boolean fino;
    /** Que tanto brilla lo pulido, de 0 a 1; solo con el acabado fino. */
    double lustre;
    /** Luz de relleno: con mas de 0 se ve menos sombra, como en las caras. */
    double relleno;
    final boolean[] luce;
    /** La pantalla va en cuadritos de 16x16: aqui se apunta en cuales se dibujo algo. */
    static final int LADO = 16;
    final int cols, rens;
    final boolean[] sucio;
    private final int[] tonos = new int[4];
    private int tonoDe = -1;

    Volumen(int w, int h, double pendiente) {
        this.w = w;
        this.h = h;
        sen = pendiente;
        cos = Math.sqrt(1 - sen * sen);
        color = new int[w * h];
        z = new float[w * h];
        id = new short[w * h];
        luce = new boolean[w * h];
        cols = (w + LADO - 1) / LADO;
        rens = (h + LADO - 1) / LADO;
        sucio = new boolean[cols * rens];
        der = w - 1;
        baja = h - 1;
        borra();
    }

    /** Lo que ocupa todo lo dibujado desde la ultima vez que se borro. */
    private int izq, der, sube, baja;

    /** Deja vacio lo dibujado. */
    void borra() {
        for (int y = sube; y <= baja; y++) {
            java.util.Arrays.fill(z, y * w + izq, y * w + der + 1, -1e9f);
            java.util.Arrays.fill(id, y * w + izq, y * w + der + 1, (short) 0);
        }
        izq = w;
        sube = h;
        der = baja = -1;
    }

    /** Una figura ya dibujada, para pegarla varias veces sin volver a calcularla. */
    static final class Calca {
        double cuando;
        private int x0, y0, w, h;
        private int[] color = new int[0];
        private float[] z;
        private byte[] parte;

        /** Toma lo que hay en v, medido desde el punto (ox, oy). */
        void guarda(Volumen v, int ox, int oy) {
            x0 = v.izq - ox;
            y0 = v.sube - oy;
            w = Math.max(0, v.der - v.izq + 1);
            h = Math.max(0, v.baja - v.sube + 1);
            if (color.length < w * h) {
                color = new int[w * h * 5 / 4];
                z = new float[color.length];
                parte = new byte[color.length];
            }
            for (int y = 0; y < h; y++) for (int x = 0, i = (v.sube + y) * v.w + v.izq, j = y * w; x < w; x++, i++, j++) {
                parte[j] = (byte) (v.id[i] == 0 ? 0 : v.id[i] & 15 | (v.luce[i] ? 48 : 16));
                color[j] = v.color[i];
                z[j] = v.z[i];
            }
        }

        /** La pone con su origen en (ox, oy), a esa profundidad. */
        void pega(Volumen v, int ox, int oy, double hondo, int grupo) {
            int a = Math.max(0, -ox - x0), b = Math.min(w, v.w - ox - x0), c = Math.max(0, -oy - y0), d = Math.min(h, v.h - oy - y0);
            if (a >= b || c >= d) return;
            v.ensucia(ox + x0 + a, oy + y0 + c, ox + x0 + b - 1, oy + y0 + d - 1);
            float q = (float) hondo;
            for (int y = c; y < d; y++) for (int x = a, j = y * w + a, i = (oy + y0 + y) * v.w + ox + x0 + a; x < b; x++, i++, j++) {
                int k = parte[j];
                if (k == 0 || z[j] + q <= v.z[i]) continue;
                v.z[i] = z[j] + q;
                v.color[i] = color[j];
                v.id[i] = (short) (grupo + (k & 15));
                v.luce[i] = k > 47;
            }
        }
    }

    /** Apunta que aqui cambio algo, con un pixel de mas para el contorno. */
    void ensucia(int x0, int y0, int x1, int y1) {
        izq = Math.min(izq, x0);
        der = Math.max(der, x1);
        sube = Math.min(sube, y0);
        baja = Math.max(baja, y1);
        x0 = Math.max(0, x0 - 1) / LADO;
        y0 = Math.max(0, y0 - 1) / LADO;
        x1 = Math.min(w - 1, x1 + 1) / LADO;
        y1 = Math.min(h - 1, y1 + 1) / LADO;
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) sucio[y * cols + x] = true;
    }

    /** Deja los cuadritos que se usaron como estaban en el fondo, listos para otro cuadro. */
    void limpia(Volumen quieto) {
        for (int k = 0; k < sucio.length; k++) if (sucio[k]) {
            sucio[k] = false;
            int x = k % cols * LADO, n = Math.min(LADO, w - x);
            for (int y = k / cols * LADO, fin = Math.min(h, y + LADO); y < fin; y++) {
                int i = y * w + x;
                System.arraycopy(quieto.color, i, color, i, n);
                System.arraycopy(quieto.z, i, z, i, n);
                System.arraycopy(quieto.id, i, id, i, n);
                System.arraycopy(quieto.luce, i, luce, i, n);
            }
        }
    }

    double pantallaX(double x, double y) { return (x - y) * D; }
    double pantallaY(double x, double y, double z) { return (x + y) * D * sen - z * cos; }
    double hondo(double x, double y, double z) { return (x + y) * D * cos + z * sen; }

    /** Empieza un cuerpo parado en (x, y, z) de mundo, viendo hacia el angulo giro, con su escala. ox, oy: origen en pantalla. */
    void cuerpo(double ox, double oy, double x, double y, double zz, double giro, double escala, int grupo) {
        esc = escala;
        double cy = Math.cos(giro), sy = Math.sin(giro);
        sx = (int) Math.round(ox + pantallaX(x, y));
        sY = (int) Math.round(oy + pantallaY(x, y, zz));
        pw = hondo(x, y, zz);
        // base de la camara en coordenadas locales
        rx = D * cy - D * sy;
        ry = -D * sy - D * cy;
        nx = -sen * D * (cy + sy);
        ny = -sen * D * (cy - sy);
        rz = 0;
        nz = cos;
        kx = cos * D * (cy + sy);
        ky = cos * D * (cy - sy);
        kz = sen;
        this.grupo = (short) grupo;
    }

    /** Acuesta al cuerpo hacia atras: con a = PI / 2 queda boca arriba, con los pies en su lugar. */
    void acuesta(double a) {
        double c = Math.cos(a), s = Math.sin(a), x = rx;
        rx = x * c + rz * s;
        rz = rz * c - x * s;
        x = nx;
        nx = x * c + nz * s;
        nz = nz * c - x * s;
        x = kx;
        kx = x * c + kz * s;
        kz = kz * c - x * s;
    }

    /** Empieza un cuadro encima de un fondo que ya trae figuras. */
    void empieza(Volumen quieto) {
        System.arraycopy(quieto.color, 0, color, 0, color.length);
        System.arraycopy(quieto.z, 0, z, 0, z.length);
        System.arraycopy(quieto.id, 0, id, 0, id.length);
        System.arraycopy(quieto.luce, 0, luce, 0, luce.length);
    }

    void parte(int g) { grupo = (short) g; }

    /** Hacia donde queda la camara, vista desde el cuerpo. */
    double camara() { return Math.atan2(ky, kx); }

    /** Lo trae un poco hacia la camara, para pararse encima de algo que tapa. */
    void acerca(double d) { pw += d; }

    private double u(double x, double y, double z) { return (rx * x + ry * y + rz * z) * esc; }
    private double v(double x, double y, double z) { return -(nx * x + ny * y + nz * z) * esc; }

    static int tono(int c, double l) {
        if (l > .78) return Lienzo.mix(c, 0xfff4e0, .26);
        if (l > .3) return c;
        if (l > -.12) return Lienzo.mix(c, 0x1c0c20, .26);
        return Lienzo.mix(c, 0x1c0c20, .46);
    }

    private void tinte(int c) {
        if (c == tonoDe) return;
        tonoDe = c;
        if (fino) {
            int b = ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10;
            tonos[0] = Lienzo.mix(c, 0xfff8e0, .1 + b * .0009);
            tonos[1] = c;
            tonos[2] = tine(c, 203, 188, 228);
            tonos[3] = tine(c, 150, 132, 188);
            return;
        }
        tonos[0] = tono(c, 1);
        tonos[1] = c;
        tonos[2] = tono(c, 0);
        tonos[3] = tono(c, -1);
    }

    private static int tine(int c, int r, int g, int b) {
        return (c >> 16 & 255) * r >> 8 << 16 | (c >> 8 & 255) * g >> 8 << 8 | (c & 255) * b >> 8;
    }

    /** Color de un punto de una caja, con luz en los filos que dan al frente. */
    private int filo(int k, int cara, double a, double b, double c, double alto) {
        double g = 1.05 / esc;
        if (cara == 3) return a < g || b < g ? Lienzo.mix(k, 0xfffaf0, .32) : k;
        double canto = cara == 1 ? b : a;
        if (c < g) return Lienzo.mix(k, 0xfffaf0, .2);
        if (canto < g) return Lienzo.mix(k, 0xfffaf0, .14);
        return alto > 9 && alto - c < g ? Lienzo.mix(k, 0x140a20, .18) : k;
    }

    /** Si lo que esta a ww de la camara queda al frente de lo que ya hay. */
    private boolean tapa(int i, double ww) { return (float) (pw + ww * esc) > z[i]; }

    private void pon(int i, double ww, double a, double b, double c, int col) {
        // luz desde arriba a la izquierda
        if (plano) {
            z[i] = (float) (pw + ww * esc);
            color[i] = col;
            id[i] = grupo;
            luce[i] = brilla;
            return;
        }
        double l = -.46 * (rx * a + ry * b + rz * c) + .72 * (nx * a + ny * b + nz * c) + .52 * (kx * a + ky * b + kz * c);
        z[i] = (float) (pw + ww * esc);
        l += relleno;
        tinte(col);
        color[i] = tonos[l > .78 ? 0 : l > .3 ? 1 : l > -.12 ? 2 : 3];
        if (lustre > 0) {
            double e = -.264 * (rx * a + ry * b + rz * c) + .413 * (nx * a + ny * b + nz * c) + .872 * (kx * a + ky * b + kz * c);
            if (e > .9) color[i] = Lienzo.mix(color[i], 0xffffff, e > .965 ? lustre : lustre * .35);
        }
        id[i] = grupo;
        luce[i] = brilla;
    }

    void elipse(double cx, double cY, double cz, double a, double b, double c, int col) {
        elipse(cx, cY, cz, a, b, c, col, null);
    }

    void elipse(double cx, double cY, double cz, double a, double b, double c, int col, Tela tela) {
        double mu = sx + u(cx, cY, cz), mv = sY + v(cx, cY, cz);
        double eu = Math.sqrt(rx * rx * a * a + ry * ry * b * b + rz * rz * c * c) * esc, ev = Math.sqrt(nx * nx * a * a + ny * ny * b * b + nz * nz * c * c) * esc;
        int x0 = Math.max(0, (int) Math.floor(mu - eu)), x1 = Math.min(w - 1, (int) Math.ceil(mu + eu));
        int y0 = Math.max(0, (int) Math.floor(mv - ev)), y1 = Math.min(h - 1, (int) Math.ceil(mv + ev));
        if (x0 > x1 || y0 > y1) return;
        ensucia(x0, y0, x1, y1);
        double dx = kx / a, dy = ky / b, dz = kz / c, A = dx * dx + dy * dy + dz * dz, pasoX = rx / a / esc, pasoY = ry / b / esc, pasoZ = rz / c / esc;
        for (int y = y0; y <= y1; y++) {
            double p = (x0 + .5 - sx) / esc, q = -(y + .5 - sY) / esc;
            double ox = (rx * p + nx * q - cx) / a, oy = (ry * p + ny * q - cY) / b, oz = (rz * p + nz * q - cz) / c;
            for (int x = x0, i = y * w + x0; x <= x1; x++, i++, ox += pasoX, oy += pasoY, oz += pasoZ) {
                double B = ox * dx + oy * dy + oz * dz, dis = B * B - A * (ox * ox + oy * oy + oz * oz - 1);
                if (dis < 0) continue;
                double t = (-B + Math.sqrt(dis)) / A;
                if (!tapa(i, t)) continue;
                double lx = ox + dx * t, ly = oy + dy * t, lz = oz + dz * t;
                int k = tela == null ? col : tela.color(lx, ly, lz);
                if (k < 0) continue;
                double gx = lx / a, gy = ly / b, gz = lz / c, g = 1 / Math.sqrt(gx * gx + gy * gy + gz * gz);
                pon(i, t, gx * g, gy * g, gz * g, k);
            }
        }
    }

    /** atan2 rapido (error menor a medio grado), para lo que se calcula pixel por pixel. */
    static double angulo(double y, double x) {
        double a = Math.abs(x), b = Math.abs(y), m = Math.min(a, b) / (Math.max(a, b) + 1e-9), s = m * m;
        double r = ((-.0464964749 * s + .15931422) * s - .327622764) * s * m + m;
        if (b > a) r = Math.PI / 2 - r;
        if (x < 0) r = Math.PI - r;
        return y < 0 ? -r : r;
    }

    private static final float[] SENO = new float[1024];
    static {
        for (int i = 0; i < SENO.length; i++) SENO[i] = (float) Math.sin(i * Math.PI / 512);
    }

    /** Seno de tabla. */
    static double seno(double a) { return SENO[(int) (a * 162.97466) & 1023]; }

    void bola(double x, double y, double z, double r, int c) { elipse(x, y, z, r, r, r, c, null); }

    /** Color de un punto de un tubo: que tan adelante va, de 0 a 1, y hacia donde mira; -1 si ahi no hay nada. */
    interface Manga {
        int color(double f, double x, double y, double z);
    }

    /** Capsula de a hasta b, con las puntas redondas de radio r0 y r1. */
    void tubo(double[] a, double[] b, double r0, double r1, int c) { tubo(a, b, r0, r1, c, null); }

    void tubo(double[] a, double[] b, double r0, double r1, int c, Manga tela) {
        double ax = b[0] - a[0], ay = b[1] - a[1], az = b[2] - a[2], m0 = ax * ax + ay * ay + az * az, rr = r0 - r1, d2 = m0 - rr * rr;
        if (d2 < 1e-3) {
            if (r0 > r1) bola(a[0], a[1], a[2], r0, c);
            else bola(b[0], b[1], b[2], r1, c);
            return;
        }
        double ua = sx + u(a[0], a[1], a[2]), va = sY + v(a[0], a[1], a[2]), ub = sx + u(b[0], b[1], b[2]), vb = sY + v(b[0], b[1], b[2]), e0 = r0 * esc, e1 = r1 * esc;
        int x0 = Math.max(0, (int) Math.floor(Math.min(ua - e0, ub - e1))), x1 = Math.min(w - 1, (int) Math.ceil(Math.max(ua + e0, ub + e1)));
        int y0 = Math.max(0, (int) Math.floor(Math.min(va - e0, vb - e1))), y1 = Math.min(h - 1, (int) Math.ceil(Math.max(va + e0, vb + e1)));
        if (x0 > x1 || y0 > y1) return;
        ensucia(x0, y0, x1, y1);
        // t crece hacia la camara
        double m2 = ax * kx + ay * ky + az * kz, k2 = d2 - m2 * m2;
        for (int y = y0; y <= y1; y++) for (int x = x0, i = y * w + x0; x <= x1; x++, i++) {
            double p = (x + .5 - sx) / esc, q = -(y + .5 - sY) / esc;
            double ox = rx * p + nx * q - a[0], oy = ry * p + ny * q - a[1], oz = rz * p + nz * q - a[2];
            double m1 = ax * ox + ay * oy + az * oz, m3 = kx * ox + ky * oy + kz * oz, m5 = ox * ox + oy * oy + oz * oz;
            if (k2 > 1e-4) {
                double k1 = d2 * m3 - m1 * m2 + m2 * rr * r0, k0 = d2 * m5 - m1 * m1 + 2 * m1 * rr * r0 - m0 * r0 * r0, dis = k1 * k1 - k0 * k2;
                if (dis < 0) continue;
                double t = (Math.sqrt(dis) - k1) / k2, f = m1 - r0 * rr + t * m2;
                if (f > 0 && f < d2) {
                    if (!tapa(i, t)) continue;
                    f /= d2;
                    double lx = ox + kx * t - ax * f, ly = oy + ky * t - ay * f, lz = oz + kz * t - az * f, g = 1 / Math.sqrt(lx * lx + ly * ly + lz * lz);
                    int k = tela == null ? c : tela.color(f, lx * g, ly * g, lz * g);
                    if (k >= 0) pon(i, t, lx * g, ly * g, lz * g, k);
                    continue;
                }
            }
            double n3 = m3 - m2, h0 = m3 * m3 - m5 + r0 * r0, h1 = n3 * n3 - (m5 - 2 * m1 + m0) + r1 * r1;
            double t0 = h0 < 0 ? -1e9 : Math.sqrt(h0) - m3, t1 = h1 < 0 ? -1e9 : Math.sqrt(h1) - n3, t = Math.max(t0, t1);
            if (t < -1e8 || !tapa(i, t)) continue;
            double f = t1 > t0 ? 1 : 0, g = 1 / (t1 > t0 ? r1 : r0);
            double lx = (ox + kx * t - ax * f) * g, ly = (oy + ky * t - ay * f) * g, lz = (oz + kz * t - az * f) * g;
            int k = tela == null ? c : tela.color(f, lx, ly, lz);
            if (k >= 0) pon(i, t, lx, ly, lz, k);
        }
    }

    /** Caja alineada al cuerpo: de (x0,y0,z0) a (x1,y1,z1). tela recibe la posicion 0..1 en la caja; col2 es el color de la tapa. */
    void caja(double x0, double y0, double z0, double x1, double y1, double z1, int col, int col2, Tela tela) {
        double a = 1e9, b = -1e9, c = 1e9, d = -1e9;
        for (int i = 0; i < 8; i++) {
            double px = (i & 1) == 0 ? x0 : x1, py = (i & 2) == 0 ? y0 : y1, pz = (i & 4) == 0 ? z0 : z1;
            double uu = u(px, py, pz), vv = v(px, py, pz);
            a = Math.min(a, uu); b = Math.max(b, uu); c = Math.min(c, vv); d = Math.max(d, vv);
        }
        int X0 = Math.max(0, (int) Math.floor(sx + a)), X1 = Math.min(w - 1, (int) Math.ceil(sx + b));
        int Y0 = Math.max(0, (int) Math.floor(sY + c)), Y1 = Math.min(h - 1, (int) Math.ceil(sY + d));
        if (X0 > X1 || Y0 > Y1) return;
        ensucia(X0, Y0, X1, Y1);
        for (int y = Y0; y <= Y1; y++) for (int x = X0; x <= X1; x++) {
            double p = (x + .5 - sx) / esc, q = -(y + .5 - sY) / esc;
            double ox = rx * p + nx * q, oy = ry * p + ny * q, oz = rz * p + nz * q;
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
            if (t0 > t1) { double s = t0; t0 = t1; t1 = s; }
            if (t1 < hi) { hi = t1; cara = 3; }
            lo = Math.max(lo, t0);
            if (lo > hi || !tapa(y * w + x, hi)) continue;
            double lx = ox + kx * hi, ly = oy + ky * hi, lz = oz + kz * hi;
            int k = cara == 3 ? col2 : col;
            if (tela != null) {
                k = tela.color((lx - x0) / (x1 - x0), (ly - y0) / (y1 - y0), (lz - z0) / (z1 - z0));
                if (k < 0) continue;
            }
            if (fino && !plano && !brilla) k = filo(k, cara, kx > 0 ? x1 - lx : lx - x0, ky > 0 ? y1 - ly : ly - y0, z1 - lz, z1 - z0);
            pon(y * w + x, hi, cara == 1 ? Math.signum(kx) : 0, cara == 2 ? Math.signum(ky) : 0, cara == 3 ? Math.signum(kz) : 0, k);
        }
    }

    void caja(double x0, double y0, double z0, double x1, double y1, double z1, int col) { caja(x0, y0, z0, x1, y1, z1, col, col, null); }

    /** Color de un punto de un solido: su lugar en las medidas de la pieza y cual cara es. */
    interface Cara {
        int color(double x, double y, double z, int cara);
    }

    /** Pieza de caras planas: cada plano es {nx, ny, nz, d} y adentro es n.p menor que d. La caja dice hasta donde llega. */
    void solido(double x0, double x1, double y0, double y1, double z0, double z1, double[][] k, Cara f) {
        double a = 1e9, b = -1e9, c = 1e9, d = -1e9;
        for (int i = 0; i < 8; i++) {
            double px = (i & 1) == 0 ? x0 : x1, py = (i & 2) == 0 ? y0 : y1, pz = (i & 4) == 0 ? z0 : z1, uu = u(px, py, pz), vv = v(px, py, pz);
            a = Math.min(a, uu); b = Math.max(b, uu); c = Math.min(c, vv); d = Math.max(d, vv);
        }
        int X0 = Math.max(0, (int) Math.floor(sx + a)), X1 = Math.min(w - 1, (int) Math.ceil(sx + b));
        int Y0 = Math.max(0, (int) Math.floor(sY + c)), Y1 = Math.min(h - 1, (int) Math.ceil(sY + d)), m = k.length;
        if (X0 > X1 || Y0 > Y1) return;
        ensucia(X0, Y0, X1, Y1);
        double[] den = new double[m];
        double antes = lustre;
        lustre *= .3;
        for (int i = 0; i < m; i++) den[i] = k[i][0] * kx + k[i][1] * ky + k[i][2] * kz;
        for (int y = Y0; y <= Y1; y++) for (int x = X0; x <= X1; x++) {
            double p = (x + .5 - sx) / esc, q = -(y + .5 - sY) / esc;
            double ox = rx * p + nx * q, oy = ry * p + ny * q, oz = rz * p + nz * q, lo = -1e9, hi = 1e9;
            int cara = -1;
            for (int i = 0; i < m; i++) {
                double[] n = k[i];
                double r = n[3] - n[0] * ox - n[1] * oy - n[2] * oz;
                if (den[i] > 1e-9) {
                    if (r < hi * den[i]) { hi = r / den[i]; cara = i; }
                } else if (den[i] < -1e-9) lo = Math.max(lo, r / den[i]);
                else if (r < 0) lo = 2e9;
                if (lo > hi) break;
            }
            if (cara < 0 || lo > hi || !tapa(y * w + x, hi)) continue;
            int col = f.color(ox + kx * hi, oy + ky * hi, oz + kz * hi, cara);
            if (col < 0) continue;
            double[] n = k[cara];
            pon(y * w + x, hi, n[0], n[1], n[2], col);
        }
        lustre = antes;
    }

    /** Cono o cilindro parado: radio r0 abajo y r1 arriba. */
    void cilindro(double cx, double cY, double z0, double z1, double r0, double r1, int col, int tapa) { cilindro(cx, cY, z0, z1, r0, r1, col, tapa, null); }

    void cilindro(double cx, double cY, double z0, double z1, double r0, double r1, int col, int tapa, Tela arriba) {
        double r = Math.max(r0, r1), ua = sx + u(cx, cY, z0), ub = sx + u(cx, cY, z1), va = sY + v(cx, cY, z0), vb = sY + v(cx, cY, z1);
        double eu = r * Math.sqrt(rx * rx + ry * ry) * esc, ev = r * Math.sqrt(nx * nx + ny * ny) * esc, zt = kz > 0 ? z1 : z0, rt = kz > 0 ? r1 : r0;
        int X0 = Math.max(0, (int) Math.floor(Math.min(ua, ub) - eu)), X1 = Math.min(w - 1, (int) Math.ceil(Math.max(ua, ub) + eu));
        int Y0 = Math.max(0, (int) Math.floor(Math.min(va, vb) - ev)), Y1 = Math.min(h - 1, (int) Math.ceil(Math.max(va, vb) + ev));
        if (X0 > X1 || Y0 > Y1) return;
        ensucia(X0, Y0, X1, Y1);
        double m = (r1 - r0) / (z1 - z0);
        for (int y = Y0; y <= Y1; y++) for (int x = X0; x <= X1; x++) {
            double p = (x + .5 - sx) / esc, q = -(y + .5 - sY) / esc;
            double ox = rx * p + nx * q - cx, oy = ry * p + ny * q - cY, oz = rz * p + nz * q;
            double tt = (zt - oz) / kz, hx = ox + kx * tt, hy = oy + ky * tt;
            if (hx * hx + hy * hy <= rt * rt) {
                if (tapa(y * w + x, tt)) pon(y * w + x, tt, 0, 0, Math.signum(kz), arriba == null ? tapa : arriba.color(hx / rt, hy / rt, 1));
                continue;
            }
            double ra = r0 + m * (oz - z0), A = kx * kx + ky * ky - m * m * kz * kz, B = ox * kx + oy * ky - ra * m * kz, C = ox * ox + oy * oy - ra * ra;
            double dis = B * B - A * C;
            if (dis < 0) continue;
            double t = (-B + Math.sqrt(dis)) / A, lz = oz + kz * t;
            if (lz < z0 || lz > z1 || !tapa(y * w + x, t)) continue;
            double a = ox + kx * t, b = oy + ky * t, g = Math.sqrt(a * a + b * b);
            pon(y * w + x, t, a / g, b / g, -m * .7, col);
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
