package com.pixelsociety.fondovivo;

/** Como se ve el personaje. Se cambia desde la pantalla de la app. */
final class Aspecto {
    /** Cada tono: base, luz, sombra. */
    static final int[][] PIELES = {
            {0xf6cfae, 0xffe8d0, 0xd09a7c}, {0xe8b48c, 0xfcd6b0, 0xbc8060}, {0xd29a6c, 0xedbf92, 0xa06a48},
            {0xb87c52, 0xd8a074, 0x885438}, {0x8f5a3a, 0xb47c56, 0x643a26}, {0x643c28, 0x885a40, 0x42261a}};
    static final int[] CHAMARRAS = {0x6a62c0, 0xc83c44, 0x2f8f6a, 0xe0902c, 0x2f78c8, 0xd0508c, 0x3c4150, 0xd8d4dc};

    int piel = 2;
    boolean pelo = false;
    /** 0 = sin barba, 1 = de tres dias, 2 = completa. */
    int barba = 1;
    boolean lentes = false;
    boolean audifonos = true;
    /** Indice en CHAMARRAS, o -1 para usar la del escenario. */
    int chamarra = -1;

    int base(int delEscenario) {
        return chamarra < 0 ? delEscenario : CHAMARRAS[chamarra % CHAMARRAS.length];
    }
}
