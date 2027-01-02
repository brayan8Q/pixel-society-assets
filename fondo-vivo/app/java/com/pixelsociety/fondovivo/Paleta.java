package com.pixelsociety.fondovivo;

/** Colores de la escena segun la hora del dia (0..24), interpolados entre momentos clave. */
final class Paleta {
    /** Alturas (en pixeles) de los seis colores del cielo. */
    static final int[] ALTURAS = {0, 90, 165, 225, 275, 320};

    final int[] cielo = new int[6];
    /** Nubes: borde de arriba, cuerpo, parte baja, borde de abajo. */
    final int[] nube = new int[4];
    /** Luz ambiente que multiplica los colores propios de cada cosa. */
    int ambiente;
    /** La misma luz ambiente, entibiada por los foquitos, para lo que esta en la azotea. */
    int ambienteAzotea;
    int agua;
    /** 0 = pleno dia, 1 = noche cerrada (enciende ventanas, neones y estrellas). */
    double noche;
    double hora = -1;

    private static final double[] H = {0, 5, 6.2, 7.2, 9, 16, 18, 19.2, 20.2, 21.5, 24};
    private static final int NOC = 0, ALB = 1, AMA = 2, DIA = 3, DOR = 4, ATA = 5, CRE = 6;
    private static final int[] M = {NOC, NOC, ALB, AMA, DIA, DIA, DOR, ATA, CRE, NOC, NOC};

    private static final int[][] CIELO = {
            {0x060920, 0x0c1038, 0x1b1858, 0x382175, 0x702c88, 0xc24690},
            {0x0e1538, 0x1b2358, 0x36357e, 0x6b4a96, 0xb8658f, 0xf0957f},
            {0x2b4a8c, 0x4f74b5, 0x8fa0cf, 0xe0a8b8, 0xffb98a, 0xffd98a},
            {0x1f6fd0, 0x3a8ee0, 0x5eaaeb, 0x8cc8f2, 0xb5e0f5, 0xd8f0f0},
            {0x3463a8, 0x5f86b8, 0xa5a3b0, 0xe8b088, 0xffb560, 0xffd27a},
            {0x1e1b58, 0x432a7c, 0x8a3a8c, 0xd9507a, 0xff7d55, 0xffc05a},
            {0x0d1038, 0x1d1a58, 0x3e2478, 0x7a2f86, 0xc24a80, 0xf08060}};
    private static final int[][] NUBE = {
            {0x4a4690, 0x2a2663, 0x46297a, 0x8a3c90},
            {0x8a7ab8, 0x5a4c90, 0x8a5a98, 0xe08890},
            {0xfff0dc, 0xf0c8c8, 0xd0a0b8, 0xa888b0},
            {0xffffff, 0xeef6ff, 0xcfe3f5, 0xa8c8e8},
            {0xfff0c8, 0xffd2a0, 0xe0a090, 0xb08098},
            {0x9a4a98, 0x6a3488, 0xc04a80, 0xff9060},
            {0x5a4a98, 0x3a2a74, 0x6a3484, 0xc85088}};
    private static final int[] AMB = {0x6460a8, 0x8078b0, 0xe8c0c0, 0xffffff, 0xffd8a8, 0xd88c9c, 0x8c6cac};
    private static final int[] AGUA = {0x0b0d33, 0x1c2250, 0x4a70a0, 0x2a78b8, 0x4a7898, 0x4a2a6c, 0x1c1a50};
    private static final double[] NOCHE = {1, .75, .2, 0, .1, .6, .9};

    void pon(double h) {
        h = ((h % 24) + 24) % 24;
        hora = h;
        int i = 0;
        while (i < H.length - 2 && h >= H[i + 1]) i++;
        double f = (h - H[i]) / (H[i + 1] - H[i]);
        int a = M[i], b = M[i + 1];
        for (int k = 0; k < 6; k++) cielo[k] = Lienzo.mix(CIELO[a][k], CIELO[b][k], f);
        for (int k = 0; k < 4; k++) nube[k] = Lienzo.mix(NUBE[a][k], NUBE[b][k], f);
        ambiente = Lienzo.mix(AMB[a], AMB[b], f);
        ambienteAzotea = Lienzo.mix(ambiente, 0xffdcc0, .36);
        agua = Lienzo.mix(AGUA[a], AGUA[b], f);
        noche = NOCHE[a] + (NOCHE[b] - NOCHE[a]) * f;
    }

    /** Color del cielo a la altura y, en bandas tramadas. */
    int cieloEn(int x, int y) {
        double v = y + (Lienzo.bayer(x, y) - 0.5) * 13;
        v = Math.floor(v / 9.0) * 9.0;
        if (v <= 0) return cielo[0];
        for (int k = 0; k < 5; k++) {
            if (v < ALTURAS[k + 1]) {
                return Lienzo.mix(cielo[k], cielo[k + 1], (v - ALTURAS[k]) / (ALTURAS[k + 1] - ALTURAS[k]));
            }
        }
        return cielo[5];
    }

    /** Ilumina un color propio y lo aleja con bruma (0 = cerca, 1 = puro cielo). */
    int luz(int c, double lejos) {
        int l = Lienzo.mul(c, ambiente);
        return lejos <= 0 ? l : Lienzo.mix(l, Lienzo.mix(cielo[4], cielo[3], .45), lejos);
    }
}
