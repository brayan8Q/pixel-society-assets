package com.pixelsociety.fondovivo;

/**
 * El personaje y el gato, armados por partes sobre un lienzo chico transparente.
 *
 * Las medidas estan en "unidades" (un pixel de la azotea); en la montana cada unidad son dos pixeles.
 * El origen es el punto donde se apoya: los pies, o donde esta sentado. Y crece hacia abajo.
 */
final class Muneco {
    /** Como reacciona cada escenario con la luz en las orillas. */
    interface Luz {
        int aplica(int color, boolean izq, boolean der, boolean arriba);
    }

    static final int LADO = 0, FRENTE = 1, ESPALDA = 2;
    static final int NADA = 0, TAZA = 1, REGADERA = 2, BOLA = 3, AVION = 4;
    private static final int OX = 40, OY = 70, AN = 80, AL = 104;

    private final int k;
    private final Lienzo b;
    private final String[][] cabezas = {Sprites.PERFIL, Sprites.CARA, Sprites.NUCA};
    private final String[] corazon, gato, gatoCara, gatoParpadeo;
    Aspecto aspecto = new Aspecto();
    /** Chamarra y calzado propios del escenario. */
    int chamarra = 0x6a62c0, pantalon = 0x3a4470, calzado = 0xe8e4f0;
    boolean bufanda;

    // pose del cuadro actual
    int vista, objeto;
    boolean izquierda, ojosCerrados, bocaAbierta, sonrie, enIzquierda, abreMano;
    /** Pies y manos: {x cerca, y cerca, x lejos, y lejos}. */
    final double[] pies = new double[4], manos = new double[4];
    double baja, ladea, cabezaX, cabezaY, viento;

    private int ja, jaLuz, jaSombra, pa, paLuz, paSombra;

    Muneco(int k) {
        this.k = k;
        b = new Lienzo(AN * k, AL * k);
        for (int i = 0; i < 3; i++) cabezas[i] = fino(cabezas[i]);
        corazon = fino(Sprites.CORAZON);
        gato = fino(Sprites.GATO);
        gatoCara = fino(Sprites.GATO_CARA);
        gatoParpadeo = fino(Sprites.GATO_PARPADEO);
    }

    private String[] fino(String[] s) {
        return k == 2 ? doble(s) : s;
    }

    /** Agranda x2 con EPX: suaviza las diagonales sin meter colores nuevos. */
    static String[] doble(String[] f) {
        int h = f.length, w = f[0].length();
        String[] o = new String[h * 2];
        for (int y = 0; y < h; y++) {
            StringBuilder u = new StringBuilder(), v = new StringBuilder();
            for (int x = 0; x < w; x++) {
                char p = f[y].charAt(x), a = y > 0 ? f[y - 1].charAt(x) : '.', d = y < h - 1 ? f[y + 1].charAt(x) : '.';
                char i = x > 0 ? f[y].charAt(x - 1) : '.', r = x < w - 1 ? f[y].charAt(x + 1) : '.';
                u.append(i == a && i != d && a != r ? a : p).append(a == r && a != i && r != d ? r : p);
                v.append(d == i && d != r && i != a ? i : p).append(r == d && r != a && d != i ? d : p);
            }
            o[y * 2] = u.toString();
            o[y * 2 + 1] = v.toString();
        }
        return o;
    }

    void limpia() {
        b.limpia();
        ja = aspecto.base(chamarra);
        jaLuz = Lienzo.mix(ja, 0xffffff, .24);
        jaSombra = Lienzo.mix(ja, 0x140c30, .36);
        pa = pantalon;
        paLuz = Lienzo.mix(pa, 0xffffff, .16);
        paSombra = Lienzo.mix(pa, 0x0c0820, .36);
    }

    void reposo() {
        vista = FRENTE;
        objeto = NADA;
        izquierda = ojosCerrados = bocaAbierta = false;
        baja = ladea = cabezaX = cabezaY = 0;
        pies[0] = 4;
        pies[1] = 0;
        pies[2] = -4;
        pies[3] = 0;
        manos[0] = 10.6;
        manos[1] = -17.6;
        manos[2] = -10.6;
        manos[3] = -17.6;
        sonrie = false;
        enIzquierda = abreMano = false;
    }

    // ---------------------------------------------------------------- piezas

    private void px(int x, int y, int c) {
        b.punto(izquierda ? AN * k - 1 - x : x, y, c);
    }

    /** Extremidad redonda con tres tonos; r0 y r1 son los radios en cada punta. */
    private void tubo(double x0, double y0, double x1, double y1, double r0, double r1, int luz, int base, int sombra) {
        double rm = Math.max(r0, r1) + 1, dx = x1 - x0, dy = y1 - y0, l2 = dx * dx + dy * dy + 1e-9;
        int ix0 = (int) ((Math.min(x0, x1) - rm + OX) * k), ix1 = (int) ((Math.max(x0, x1) + rm + OX) * k);
        int iy0 = (int) ((Math.min(y0, y1) - rm + OY) * k), iy1 = (int) ((Math.max(y0, y1) + rm + OY) * k);
        for (int iy = iy0; iy <= iy1; iy++) for (int ix = ix0; ix <= ix1; ix++) {
            double x = (ix + .5) / k - OX, y = (iy + .5) / k - OY;
            double t = Math.max(0, Math.min(1, ((x - x0) * dx + (y - y0) * dy) / l2));
            double r = r0 + (r1 - r0) * t, nx = (x - x0 - dx * t) / r, ny = (y - y0 - dy * t) / r;
            if (nx * nx + ny * ny > 1) continue;
            double v = -nx * .62 - ny * .55;
            px(ix, iy, v > .48 ? luz : v < -.42 ? sombra : base);
        }
    }

    private void caja(double x0, double y0, double x1, double y1, int c) {
        for (int y = (int) Math.round((y0 + OY) * k); y < Math.round((y1 + OY) * k); y++) {
            for (int x = (int) Math.round((x0 + OX) * k); x < Math.round((x1 + OX) * k); x++) px(x, y, c);
        }
    }

    private double cx, cy;

    /** Codo o rodilla: dobla hacia donde diga lado. */
    private void dobla(double x0, double y0, double x1, double y1, double l, double lado) {
        double dx = x1 - x0, dy = y1 - y0, d = Math.sqrt(dx * dx + dy * dy) + 1e-9;
        double h = Math.sqrt(Math.max(0, l * l - d * d / 4));
        cx = (x0 + x1) / 2 - lado * dy / d * h;
        cy = (y0 + y1) / 2 + lado * dx / d * h;
    }

    private void pierna(double cadera, double caderaY, double fx, double fy, double lado, boolean lejos) {
        dobla(cadera, caderaY, fx, fy - 2.5, 9.4, lado);
        int l = lejos ? pa : paLuz, m = lejos ? paSombra : pa, s = paSombra;
        tubo(cadera, caderaY, cx, cy, 3.9, 3.3, l, m, s);
        tubo(cx, cy, fx, fy - 3, 3.3, 2.7, l, m, s);
        int z = lejos ? Lienzo.escala(calzado, .68) : calzado, zs = Lienzo.escala(calzado, .5);
        double punta = vista == LADO ? 4.6 : 1.2;
        tubo(fx - .6, fy - 1.9, fx + punta, fy - 1.7, 1.85, 1.5, z, z, z);
        caja(fx - 2.9, fy - .9, fx + punta + 1.7, fy, zs);
    }

    private void brazo(double hx, double hy, double mx, double my, double lado, boolean lejos) {
        dobla(hx, hy, mx, my, 8.4, lado);
        int l = lejos ? ja : jaLuz, m = lejos ? jaSombra : ja;
        double dx = mx - cx, dy = my - cy, d = Math.sqrt(dx * dx + dy * dy) + 1e-9;
        dx /= d;
        dy /= d;
        // la manga termina antes de la muneca
        double px = mx - dx * 2.3, py = my - dy * 2.3;
        if (!lejos) {          // orilla oscura que lo separa del torso
            tubo(hx, hy, cx, cy, 3.8, 3.5, jaSombra, jaSombra, jaSombra);
            tubo(cx, cy, px, py, 3.5, 3.1, jaSombra, jaSombra, jaSombra);
        }
        mano(mx, my, dx, dy, lado, my < hy - 4 && objeto == NADA || abreMano, lejos);
        tubo(hx, hy, cx, cy, 3.2, 2.9, l, m, jaSombra);
        tubo(cx, cy, px, py, 2.9, 2.5, l, m, jaSombra);
        // puno de la manga
        tubo(px + dy * 1.7, py - dx * 1.7, px - dy * 1.7, py + dx * 1.7, .8, .8, jaSombra, jaSombra, jaSombra);
    }

    /** Mano en (x, y) apuntando hacia (dx, dy): cerrada con pulgar, o abierta con sus cuatro dedos. */
    private void mano(double x, double y, double dx, double dy, double lado, boolean abierta, boolean lejos) {
        int[] p = Aspecto.PIELES[aspecto.piel];
        int base = lejos ? p[2] : p[0], luz = lejos ? p[0] : p[1], som = p[2];
        // hacia que lado queda el pulgar
        double g = lado < 0 ? 1 : -1, tx = -dy * g, ty = dx * g;
        tubo(x - dx * 1.6, y - dy * 1.6, x, y, 1.9, 2.1, luz, base, som);
        if (!abierta) {
            tubo(x, y, x + dx * 1.1, y + dy * 1.1, 2.4, 2.1, luz, base, som);
            tubo(x + tx * 2, y + ty * 2, x + tx * 1.9 + dx * 1.6, y + ty * 1.9 + dy * 1.6, .9, .7, luz, luz, base);
            return;
        }
        tubo(x, y, x + dx * 1.2, y + dy * 1.2, 2.5, 2.5, luz, base, som);
        for (int i = 0; i < 4; i++) {
            double a = (i - 1.5) * .3, c = Math.cos(a), q = Math.sin(a), largo = i == 0 || i == 3 ? 4.6 : 5.6;
            double ux = dx * c - dy * q, uy = dy * c + dx * q;
            tubo(x + ux * 2, y + uy * 2, x + ux * largo, y + uy * largo, .75, .7, luz, i % 2 == 0 ? luz : base, base);
        }
        tubo(x + tx * 1.8, y + ty * 1.8, x + tx * 3.9 + dx * 1.5, y + ty * 3.9 + dy * 1.5, .9, .8, luz, base, som);
    }

    private void dibujo(String[] s, double x, double y, int filas) {
        int ox = (int) Math.round((x + OX) * k), oy = (int) Math.round((y + OY) * k);
        for (int j = 0; j < Math.min(filas, s.length); j++) for (int i = 0; i < s[j].length(); i++) {
            char q = s[j].charAt(i);
            if (q == '.') continue;
            int c = aspecto.pelo && s == cabezas[vista] && hayPelo(q, i / k, j / k) ? cabello(q, i, j) : tinta(q, i < k || i >= s[j].length() - k);
            if (c >= 0) px(ox + i, oy + j, c);
        }
    }

    /** Zonas de la cabeza que cubre el pelo corto, para cada vista. */
    private boolean hayPelo(char q, int x, int y) {
        if (q != 's' && q != 'S' && q != 'd' && (aspecto.audifonos || q != 'p' && q != 'P')) return false;
        if (vista == ESPALDA) return y < 13 && (y < 12 || (x + y) % 2 == 0);
        if (vista == FRENTE) return y < 4 || y == 4 && (x < 5 || x > 10 || x % 3 == 0) || y < 8 && (x < 3 || x > 12);
        return y < 3 || y == 3 && x < 12 || y < 11 && x < 5 || y < 6 && x < 8;
    }

    private int cabello(char q, int x, int y) {
        int c = q == 'S' || q == 'P' ? 0x8a5444 : q == 'd' ? 0x3a2028 : 0x5e3638;
        return (x / k * 2 + y / k) % 5 == 0 ? Lienzo.mix(c, 0x2a1420, .35) : c;
    }

    private int tinta(char q, boolean orilla) {
        int[] p = Aspecto.PIELES[aspecto.piel];
        boolean a = aspecto.audifonos;
        switch (q) {
            case 's': return p[0];
            case 'S': return p[1];
            case 'd': return p[2];
            case 'p': return a ? 0xc8c0e8 : p[0];
            case 'P': return a ? 0xffffff : p[1];
            case 'c': return a ? 0xff5f9a : orilla ? -1 : p[0];
            case 'C': return a ? 0xff9ac0 : p[2];
            case 'b': return Lienzo.mix(0x2c1c1c, p[2], .18);
            case 'e': return ojosCerrados ? p[2] : 0x1c1424;
            case 'n': return p[2];
            case 'm': return bocaAbierta ? 0x5c1c2c : aspecto.barba == 2 ? 0xd07a70 : Lienzo.mix(p[2], 0x8a2c34, .5);
            case 'k': return aspecto.barba == 0 ? p[0] : aspecto.barba == 1 ? Lienzo.mix(p[0], 0x2c2228, .42) : 0x33242a;
            case 'J': return jaLuz;
            case 'j': return ja;
            case 'K': return jaSombra;
            case 't': return pa;
            case 'x': return chamarra == 0xc83c44 ? 0xfff0e0 : 0xff4f8a;
            case 'X': return 0xffd0e0;
            default: return 0;
        }
    }

    private void cabeza(double x, double cuello) {
        String[] s = cabezas[vista];
        double w = s[0].length() / (double) k, h = s.length / (double) k;
        double x0 = x - w / 2 + cabezaX, y0 = cuello - h + cabezaY;
        dibujo(s, x0, y0, s.length);
        if (bocaAbierta && vista == FRENTE) caja(x0 + 6, y0 + 12, x0 + 10, y0 + 15, 0x5c1c2c);
        else if (sonrie && vista == FRENTE) {
            caja(x0 + 5, y0 + 12, x0 + 6, y0 + 13, tinta('m', false));
            caja(x0 + 10, y0 + 12, x0 + 11, y0 + 13, tinta('m', false));
            caja(x0 + 6, y0 + 13, x0 + 10, y0 + 14, 0xfff4ec);
            caja(x0 + 6, y0 + 14, x0 + 10, y0 + 14.99, tinta('m', false));
        }
        if (aspecto.lentes && vista != ESPALDA) {
            int g = 0x241c34, v = 0xbfe4ff;
            double[] inicios = vista == FRENTE ? new double[]{3, 9} : new double[]{11};
            for (int i = 0; i < inicios.length; i++) {
                double a = x0 + inicios[i], c = y0 + 7;
                caja(a, c, a + 4, c + .99, g);
                caja(a, c + 3, a + 4, c + 4, g);
                caja(a - .01, c, a + 1, c + 4, g);
                caja(a + 3.01, c, a + 4, c + 4, g);
                caja(a + 1, c + 1, a + 2, c + 2, v);
            }
            if (vista == FRENTE) caja(x0 + 7, y0 + 8, x0 + 9, y0 + 9, g);
            else caja(x0 + 9, y0 + 8, x0 + 11, y0 + 9, g);
        }
    }

    private void bufanda(double x, double y, double an, boolean atras) {
        if (!bufanda) return;
        int a = 0x38a0c8, l = 0x80d8f0, s = 0x24708c;
        tubo(x - an, y, x + an, y, 2.4, 2.4, l, a, s);
        for (int i = 0; i < 12 * k; i++) {
            double u = i / (12.0 * k);
            double px = x + (atras ? -an + 1 : -an * .5) - u * 2.5 + Math.sin(u * 4 - viento) * 1.3 * u;
            caja(px, y + 1 + u * 12, px + 3.2, y + 1 + u * 12 + 1.0 / k, u > .9 ? l : (int) (u * 12) % 4 == 3 ? l : a);
        }
    }

    // ---------------------------------------------------------------- persona

    /** De pie, con la pose que este puesta. */
    void parado() {
        double cadera = -20 + baja, hombro = -36 + baja, x = ladea;
        if (vista == LADO) {
            brazo(x, hombro, manos[2], manos[3], 1, true);
            pierna(x, cadera, pies[2], pies[3], -1, true);
            pierna(x, cadera, pies[0], pies[1], -1, false);
            tubo(x + .3, hombro + 2.5, x, cadera - 1, 6.4, 6.0, jaLuz, ja, jaSombra);
            caja(x - 5.5, cadera + 1.5, x + 5.5, cadera + 3.5, jaSombra);
            tubo(x - 4, hombro - 1, x - 4.6, hombro + 2.4, 2.8, 2.4, jaLuz, ja, jaSombra);
            bufanda(x, hombro - 2.6, 3.6, true);
            cabeza(x + .8, hombro - 1.6);
            if (objeto != NADA) objeto(manos[0], manos[1]);
            brazo(x - .4, hombro + 1.5, manos[0], manos[1], 1, false);
            return;
        }
        boolean atras = vista == ESPALDA;
        pierna(x - 4, cadera, pies[2], pies[3], .25, false);
        pierna(x + 4, cadera, pies[0], pies[1], -.25, false);
        tubo(x - 4.4, hombro + 2.8, x + 4.4, hombro + 2.8, 5, 5, jaLuz, ja, jaSombra);
        tubo(x - 2.6, hombro + 4, x - 2.6, cadera - .5, 6, 5.6, jaLuz, ja, ja);
        tubo(x + 2.6, hombro + 4, x + 2.6, cadera - .5, 6, 5.6, ja, ja, jaSombra);
        caja(x - 7.6, cadera + 2, x + 7.6, cadera + 4, jaSombra);
        if (atras) {
            dibujo(corazon, x - 3.5, hombro + 6, 99);
        } else {
            caja(x - 4.5, cadera - 6, x + 4.5, cadera - 5, jaSombra);
            caja(x - .5, hombro + 1, x + .5, cadera + 2, jaSombra);
        }
        boolean manoArriba = manos[1] < hombro - 2 || manos[3] < hombro - 2;
        if (!manoArriba || atras) brazos(x, hombro);
        if (atras) tubo(x - 3, hombro - .5, x + 3, hombro - .5, 2.8, 2.8, jaLuz, ja, jaSombra);
        bufanda(x, hombro - 1.6, 4.6, atras);
        cabeza(x, hombro - .6);
        if (manoArriba && !atras) brazos(x, hombro);
    }

    private void brazos(double x, double hombro) {
        brazo(x - 7.6, hombro + 2.6, manos[2], manos[3], manos[3] < hombro ? -1 : 1, false);
        if (objeto != NADA) objeto(manos[0], manos[1]);
        brazo(x + 7.6, hombro + 2.6, manos[0], manos[1], manos[1] < hombro ? 1 : -1, false);
    }

    private void objeto(double x, double y) {
        if (objeto == TAZA) {
            double a = enIzquierda ? x - 1.5 : x + 1.5;
            y -= 2;
            caja(a - 3, y - 5, a + 3, y + 2, 0xf0e8f8);
            caja(a + 1.5, y - 5, a + 3, y + 2, 0xb8a8cc);
            caja(a - 3, y - 2, a + 3, y - 1, 0xff5f9a);
            caja(a - 2.5, y - 5, a + 2.5, y - 4, 0x6a3a30);
        } else if (objeto == REGADERA) {
            caja(x - 2, y, x + 7, y + 7, 0x48a0d8);
            caja(x - 2, y, x + 7, y + 1, 0x90d0f4);
            caja(x + 5, y + 1, x + 7, y + 7, 0x2c6c9c);
            tubo(x + 7, y + 5, x + 13, y, 1, 1, 0x90d0f4, 0x48a0d8, 0x2c6c9c);
            caja(x + 12, y - 2, x + 14.5, y + 1, 0x90d0f4);
        } else if (objeto == BOLA) {
            tubo(x, y - 2, x, y - 2, 2.8, 2.8, 0xffffff, 0xf0f6ff, 0xc0d0ec);
        } else if (objeto == AVION) {
            for (int i = 0; i < 9; i++) caja(x - 4 + i, y - 4 - (9 - i) / 2.5, x - 3 + i, y - 3, i % 9 < 3 ? 0xd0d8f4 : 0xffffff);
        }
    }

    /** Sentado de espaldas en la barda. gestoDer y gestoIzq: {x, y} de cada mano, o null si la tiene recargada. */
    void sentado(double[] gestoDer, double[] gestoIzq) {
        vista = ESPALDA;
        caja(-8.4, -2.5, 8.4, 0, pa);
        caja(-8.4, -1, 8.4, 0, paSombra);
        tubo(-5, -17, 5, -17, 5, 5, jaLuz, ja, jaSombra);
        tubo(-2.8, -16, -3.2, -6, 6, 5.6, jaLuz, ja, ja);
        tubo(2.8, -16, 3.2, -6, 6, 5.6, ja, ja, jaSombra);
        caja(-8, -3.6, 8, -1.8, jaSombra);
        dibujo(corazon, -3.5, -14, 99);
        tubo(-3.4, -20.4, 3.4, -20.4, 2.9, 2.9, jaLuz, ja, jaSombra);      // capucha
        bufanda(0, -21.6, 5.2, true);
        cabeza(0, -21.6);
        manoSentado(gestoIzq, -1);
        manoSentado(gestoDer, 1);
    }

    private void manoSentado(double[] g, int s) {
        double x = s * 11.6, y = -1.7;
        if (g != null) {
            x = g[0];
            y = g[1];
            if (objeto != NADA && enIzquierda == s < 0) objeto(x, y);
        }
        brazo(s * 8.2, -17, x, y, y < -17 ? s : -s, false);
    }

    // ---------------------------------------------------------------- gato

    private static final int GO = 0xf09048, GL = 0xffb870, GS = 0xb85a34, GB = 0xfff0e0;

    private int pelo(char q) {
        switch (q) {
            case 'o': return GO;
            case 'O': return GL;
            case 'd': return GS;
            case 'i': return 0xff98a8;
            case 'w': return GB;
            case 'e': return 0x9dff70;
            case 'x': return 0x1a1020;
            default: return 0xff7a90;
        }
    }

    /** Sentado de espaldas con la cola colgando. voltea: 0 no, 1 te mira, 2 parpadea. cola = vuelta 0..1. */
    void gatoSentado(int voltea, double cola, boolean oreja) {
        b.limpia();
        izquierda = false;
        for (int i = 0; i < 24 * k; i++) {
            double u = i / (24.0 * k - 1), l = u * 24;
            double x = 3 + u * 3 + Math.sin(u * 2.6 + 2 * Math.PI * cola) * 4.2 * u + (u > .75 ? (u - .75) * 12 : 0);
            double y = -3 + l - (u > .82 ? (u - .82) * 16 : 0);
            int c = l > 20 ? GB : (int) l % 6 > 3 ? GS : GO;
            caja(x - 1, y, x + 2, y + 1.6 / k, c);
            if (l <= 20 && (int) l % 6 <= 3) caja(x - 1, y, x, y + 1.6 / k, GL);
        }
        int ox = (OX - 8) * k, oy = OY * k - gato.length;
        for (int j = 0; j < gato.length; j++) {
            String[] s = gato;
            int f = j;
            if (voltea > 0 && j >= 3 * k && j < 9 * k) {
                s = voltea == 2 ? gatoParpadeo : gatoCara;
                f = j - 3 * k;
            }
            for (int i = 0; i < s[f].length(); i++) {
                char q = s[f].charAt(i);
                if (q == '.') continue;
                if (oreja && j < k && i > 8 * k) continue;
                b.punto(ox + i, oy + j, bufanda && (j / k == 9 || j / k == 10 && q != 'O') ? 0xe04848 : pelo(q));
            }
        }
    }

    /** Caminando de lado por la barda. */
    void gatoCamina(double fase, boolean izq, double cola) {
        b.limpia();
        izquierda = izq;
        for (int i = 0; i < 18 * k; i++) {
            double u = i / (18.0 * k);
            double x = -9 - u * 7 + Math.sin(u * 3 + cola * 2 * Math.PI) * 2.2 * u, y = -9 - u * 12;
            tubo(x, y, x, y, 1.5, 1.5, GL, u > .85 ? GB : (int) (u * 14) % 4 == 3 ? GS : GO, GO);
        }
        for (int p = 0; p < 4; p++) {
            double f = fase + (p == 0 || p == 3 ? 0 : Math.PI), x = p < 2 ? 5 : -7, v = Math.sin(f);
            double fx = x + (p % 2 == 0 ? .6 : -.4) + Math.cos(f) * 2.6, fy = -Math.max(0, v) * 1.8;
            boolean lejos = p % 2 == 1;
            tubo(x, -6, fx, fy - 1, 1.9, 1.3, lejos ? GO : GL, lejos ? GS : GO, GS);
            tubo(fx + .5, fy - .8, fx + .5, fy - .8, 1.2, 1.2, GB, GB, GB);
        }
        tubo(-7, -8.6, 5, -9, 4, 3.9, GL, GO, GS);
        for (int i = 0; i < 4; i++) caja(-7 + i * 3.2, -12.5, -5.8 + i * 3.2, -8.5, GS);
        tubo(6, -10, 9.5, -12.5, 3, 3.4, GL, GO, GO);
        tubo(10, -13, 10, -13, 4.1, 4.1, GL, GO, GO);
        tubo(7.6, -16.5, 7.2, -18.6, 1.3, .6, GL, GO, GS);
        tubo(11.6, -16.5, 12.4, -18.6, 1.3, .6, GL, GO, 0xff98a8);
        caja(11.5, -12.4, 14, -10.2, GB);
        caja(13.6, -12.8, 14.6, -11.9, 0xff7a90);
        caja(11, -14.6, 12.4, -13, 0x1a1020);
        if (bufanda) tubo(6.6, -10.6, 8.6, -8.4, 1.7, 1.7, 0xff8878, 0xe04848, 0xa83040);
    }

    /** Hecho bolita. */
    void gatoDormido(double respira) {
        b.limpia();
        izquierda = false;
        tubo(-4, -4.6 - respira, 4, -4.3, 5 + respira * .5, 4.6, GL, GO, GS);
        for (int i = 0; i < 3; i++) caja(-6 + i * 3, -9 - respira, -4.8 + i * 3, -5.5, GS);
        tubo(6.5, -4, 6.5, -4, 3.9, 3.9, GL, GO, GS);
        tubo(4.4, -7, 3.8, -9, 1.3, .6, GL, GO, GS);
        tubo(8.4, -7, 9, -9, 1.3, .6, GL, GO, GS);
        caja(4.5, -3.8, 6, -3, 0x6a3020);
        caja(7.5, -3.8, 9, -3, 0x6a3020);
        caja(6.2, -2.9, 7.2, -2.1, 0xff7a90);
        tubo(-7, -1.6, 4, -1.4, 1.5, 1.3, GL, GO, GS);
        tubo(3.6, -1.4, 4.6, -1.5, 1.4, 1.4, GB, GB, GB);
    }

    // ---------------------------------------------------------------- salida

    /** Pega el muneco apoyado en (x, y) con la luz del escenario. De tope para abajo no se ve: queda detras de algo. */
    void pega(Lienzo d, double x, double y, int tope, Luz luz) {
        int ox = (int) Math.round(x) - OX * k, oy = (int) Math.round(y) - OY * k, w = b.w, h = b.h;
        for (int j = 0; j < h && oy + j < tope; j++) for (int i = 0; i < w; i++) {
            int c = b.px[j * w + i];
            if (c == 0) continue;
            boolean izq = i == 0 || b.px[j * w + i - 1] == 0, der = i == w - 1 || b.px[j * w + i + 1] == 0;
            boolean arr = j == 0 || b.px[(j - 1) * w + i] == 0;
            d.punto(ox + i, oy + j, luz.aplica(c & 0xffffff, izq, der, arr));
        }
    }
}
