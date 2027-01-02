package com.pixelsociety.fondovivo;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Calendar;

/** Lo que se elige en la pantalla de la app. */
final class Ajustes {
    static final int AZOTEA = 0, MONTANA = 1, SE_TURNAN = 2, CAFETERIA = 3;
    private static final int[] TODOS = {AZOTEA, MONTANA, CAFETERIA};

    private Ajustes() {
    }

    static SharedPreferences abre(Context c) {
        return c.getSharedPreferences("ajustes", Context.MODE_PRIVATE);
    }

    static Aspecto aspecto(SharedPreferences p) {
        Aspecto a = new Aspecto();
        a.piel = Math.max(0, Math.min(Aspecto.PIELES.length - 1, p.getInt("piel", a.piel)));
        a.pelo = p.getBoolean("pelo", a.pelo);
        a.barba = Math.max(0, Math.min(2, p.getInt("barba", a.barba)));
        a.lentes = p.getBoolean("lentes", a.lentes);
        a.audifonos = p.getBoolean("audifonos", a.audifonos);
        a.chamarra = Math.max(-1, Math.min(Aspecto.CHAMARRAS.length - 1, p.getInt("chamarra", a.chamarra)));
        return a;
    }

    /** Escenario que toca ahora: el elegido, o uno cada dia si se turnan. De entrada la azotea: la que ya tenia puesta quien actualiza. */
    static int escenario(SharedPreferences p) {
        int e = p.getInt("escenario", AZOTEA);
        return e != SE_TURNAN ? e : TODOS[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % TODOS.length];
    }

    /** El que va despues, para irlos pasando al tocar al gato. */
    static int sigue(int escenario) {
        int i = 0;
        while (i < TODOS.length - 1 && TODOS[i] != escenario) i++;
        return TODOS[(i + 1) % TODOS.length];
    }
}
