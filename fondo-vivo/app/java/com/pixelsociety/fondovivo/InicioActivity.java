package com.pixelsociety.fondovivo;

import android.app.Activity;
import android.app.WallpaperManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;

/** La pantalla de la app: armas a tu personaje, eliges escenario y lo pones de fondo. */
public final class InicioActivity extends Activity {
    private static final int FONDO = 0xff14122a, CAJA = 0xff26234a, LILA = 0xff8a7ae0, TEXTO = 0xfff2efff, SUAVE = 0xffb0a8d8;

    private SharedPreferences ajustes;
    private final List<Runnable> marcas = new ArrayList<Runnable>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ajustes = Ajustes.abre(this);
        LinearLayout todo = new LinearLayout(this);
        todo.setOrientation(LinearLayout.VERTICAL);
        todo.setBackgroundColor(FONDO);

        LinearLayout lista = new LinearLayout(this);
        lista.setOrientation(LinearLayout.VERTICAL);
        int m = dp(20);
        lista.setPadding(m, dp(12), m, m);

        lista.addView(texto(R.string.titulo, 26, TEXTO, true));
        Muestra muestra = new Muestra(this);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(12);
        lista.addView(muestra, p);

        opciones(lista, R.string.escenario, "escenario", Ajustes.AZOTEA, new int[]{R.string.cafeteria, R.string.montana, R.string.azotea, R.string.se_turnan},
                new int[]{Ajustes.CAFETERIA, Ajustes.MONTANA, Ajustes.AZOTEA, Ajustes.SE_TURNAN});
        int[] piel = new int[Aspecto.PIELES.length];
        for (int i = 0; i < piel.length; i++) piel[i] = Aspecto.PIELES[i][0];
        colores(lista, R.string.piel, "piel", new Aspecto().piel, piel, 0);
        opciones(lista, R.string.barba, "barba", new Aspecto().barba, new int[]{R.string.sin_barba, R.string.tres_dias, R.string.completa}, new int[]{0, 1, 2});
        interruptor(lista, R.string.cabello, R.string.pelon, R.string.con_pelo, "pelo", new Aspecto().pelo);
        interruptor(lista, R.string.lentes, R.string.no, R.string.si, "lentes", new Aspecto().lentes);
        interruptor(lista, R.string.audifonos, R.string.no, R.string.si, "audifonos", new Aspecto().audifonos);
        colores(lista, R.string.chamarra, "chamarra", -1, Aspecto.CHAMARRAS, -1);
        TextView nota = texto(R.string.nota, 14, SUAVE, false);
        nota.setPadding(0, dp(22), 0, 0);
        lista.addView(nota);

        ScrollView rollo = new ScrollView(this);
        rollo.addView(lista);
        todo.addView(rollo, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        TextView poner = texto(R.string.poner, 18, 0xff14122a, true);
        poner.setGravity(Gravity.CENTER);
        poner.setBackground(fondo(0xffffc45a, 28, 0));
        poner.setPadding(0, dp(16), 0, dp(16));
        poner.setClickable(true);
        poner.setFocusable(true);
        poner.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pon();
            }
        });
        LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        q.setMargins(m, dp(10), m, dp(16));
        todo.addView(poner, q);

        // desde Android 15 la app se dibuja debajo de las barras del sistema
        todo.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets i) {
                v.setPadding(i.getSystemWindowInsetLeft(), i.getSystemWindowInsetTop(), i.getSystemWindowInsetRight(), i.getSystemWindowInsetBottom());
                return i;
            }
        });
        setContentView(todo);
        marca();
    }

    private void pon() {
        try {
            startActivity(new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, new ComponentName(this, FondoService.class)));
        } catch (ActivityNotFoundException e) {
            try {
                startActivity(new Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER));
            } catch (ActivityNotFoundException e2) {
                Toast.makeText(this, R.string.sin_selector, Toast.LENGTH_LONG).show();
            }
        }
    }

    // ---------------------------------------------------------------- piezas

    private int dp(double v) {
        return (int) Math.round(v * getResources().getDisplayMetrics().density);
    }

    private TextView texto(int id, int sp, int color, boolean fuerte) {
        TextView t = new TextView(this);
        t.setText(id);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        if (fuerte) t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        return t;
    }

    private GradientDrawable fondo(int color, int radio, int borde) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radio));
        if (borde != 0) g.setStroke(dp(3), borde);
        return g;
    }

    private LinearLayout renglon(LinearLayout lista, int titulo) {
        TextView t = texto(titulo, 15, SUAVE, true);
        t.setPadding(0, dp(20), 0, dp(8));
        lista.addView(t);
        LinearLayout r = new LinearLayout(this);
        lista.addView(r, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return r;
    }

    private void marca() {
        for (int i = 0; i < marcas.size(); i++) marcas.get(i).run();
    }

    private void opciones(LinearLayout lista, int titulo, final String clave, final int inicial, int[] nombres, int[] valores) {
        LinearLayout r = renglon(lista, titulo);
        for (int i = 0; i < nombres.length; i++) {
            if (nombres.length == 4 && i == 2) {        // cuatro no caben en un renglon
                r = new LinearLayout(this);
                LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                q.topMargin = dp(8);
                lista.addView(r, q);
            }
            final int valor = valores[i];
            final TextView t = texto(nombres[i], 15, TEXTO, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(4), dp(13), dp(4), dp(13));
            t.setFocusable(true);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ajustes.edit().putInt(clave, valor).apply();
                    marca();
                }
            });
            marcas.add(new Runnable() {
                @Override
                public void run() {
                    boolean si = ajustes.getInt(clave, inicial) == valor;
                    t.setBackground(fondo(si ? LILA : CAJA, 14, 0));
                    t.setSelected(si);
                }
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            if (r.getChildCount() > 0) p.leftMargin = dp(8);
            r.addView(t, p);
        }
    }

    /** Circulos de color. Con primero = -1 agrega al inicio uno que dice "la del escenario". */
    private void colores(LinearLayout lista, int titulo, final String clave, final int inicial, int[] cs, int primero) {
        LinearLayout r = renglon(lista, titulo);
        for (int i = primero; i < cs.length; i++) {
            final int valor = i, color = i < 0 ? CAJA : 0xff000000 | cs[i];
            final TextView t = new TextView(this);
            t.setGravity(Gravity.CENTER);
            t.setTextColor(TEXTO);
            t.setText(i < 0 ? "A" : "");
            t.setContentDescription(i < 0 ? getString(R.string.la_del_escenario) : getString(titulo) + " " + (i + 1));
            t.setFocusable(true);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ajustes.edit().putInt(clave, valor).apply();
                    marca();
                }
            });
            marcas.add(new Runnable() {
                @Override
                public void run() {
                    boolean si = ajustes.getInt(clave, inicial) == valor;
                    t.setBackground(fondo(color, 12, si ? 0xffffffff : 0));
                    t.setSelected(si);
                }
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(44), 1);
            if (i > primero) p.leftMargin = dp(6);
            r.addView(t, p);
        }
    }

    private void interruptor(LinearLayout lista, int titulo, int no, int si, final String clave, final boolean inicial) {
        LinearLayout r = renglon(lista, titulo);
        for (int i = 0; i < 2; i++) {
            final boolean valor = i == 1;
            final TextView t = texto(valor ? si : no, 15, TEXTO, false);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(13), 0, dp(13));
            t.setFocusable(true);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ajustes.edit().putBoolean(clave, valor).apply();
                    marca();
                }
            });
            marcas.add(new Runnable() {
                @Override
                public void run() {
                    boolean si = ajustes.getBoolean(clave, inicial) == valor;
                    t.setBackground(fondo(si ? LILA : CAJA, 14, 0));
                    t.setSelected(si);
                }
            });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            if (i > 0) p.leftMargin = dp(8);
            r.addView(t, p);
        }
    }

    // ---------------------------------------------------------------- muestra

    /** Tu personaje en grande, saludando y bailando. */
    private final class Muestra extends View {
        private final Muneco muneco = new Muneco(2);
        private final Persona persona = new Persona();
        private Volumen volumen;
        private float[] lejos;
        private final Lienzo lienzo = new Lienzo(150, 124);
        private final Bitmap mapa = Bitmap.createBitmap(lienzo.w, lienzo.h, Bitmap.Config.ARGB_8888);
        private final Paint brocha = new Paint();
        private final Rect donde = new Rect();
        private final long inicio = SystemClock.uptimeMillis();
        private final Muneco.Luz luz = new Muneco.Luz() {
            @Override
            public int aplica(int c, boolean izq, boolean der, boolean arriba) {
                return der ? Lienzo.mix(c, 0xffe0c0, .4) : arriba ? Lienzo.mix(c, 0xffffff, .25) : izq ? Lienzo.escala(c, .8) : c;
            }
        };

        Muestra(Context c) {
            super(c);
            brocha.setFilterBitmap(false);
            setContentDescription(getString(R.string.titulo));
            setClipToOutline(true);
            setOutlineProvider(new ViewOutlineProvider() {
                @Override
                public void getOutline(View v, Outline o) {
                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(20));
                }
            });
        }

        @Override
        protected void onMeasure(int w, int h) {
            int an = MeasureSpec.getSize(w);
            setMeasuredDimension(an, an * lienzo.h / lienzo.w);
        }

        @Override
        protected void onDraw(Canvas c) {
            double s = (SystemClock.uptimeMillis() - inicio) / 1000.0;
            if (Ajustes.escenario(ajustes) == Ajustes.CAFETERIA) cafe(s);
            else deLado(s, Ajustes.escenario(ajustes) == Ajustes.MONTANA);
            mapa.setPixels(lienzo.px, 0, lienzo.w, 0, 0, lienzo.w, lienzo.h);
            donde.set(0, 0, getWidth(), getHeight());
            c.drawBitmap(mapa, null, donde, brocha);
            postInvalidateDelayed(50);
        }

        /** Atendiendo en la cafeteria, en 2.5D. */
        private void cafe(double s) {
            if (volumen == null) {
                volumen = new Volumen(lienzo.w, lienzo.h, .5);
                lejos = new float[lienzo.w * lienzo.h];
                Arrays.fill(lejos, -1e9f);
            }
            for (int y = 0; y < lienzo.h; y++) for (int x = 0; x < lienzo.w; x++) {
                boolean piso = y > 92 - Math.abs(x - 75) / 8;
                int b = (x + y / 8 % 2 * 9) % 18 == 0 || y % 8 == 0 ? 0x7a4030 : 0x96523a;
                lienzo.punto(x, y, piso ? Math.abs(x - 75 + 2 * (y - 60)) % 40 < 2 || Math.abs(x - 75 - 2 * (y - 60)) % 40 < 2 ? 0xa85c38 : 0xc4744a : b);
            }
            for (int i = 0; i < 2; i++) lienzo.brillo(20 + i * 110, 14, 46, 0xffb050, .7);
            Persona p = persona;
            Clientela.vistete(p, Ajustes.aspecto(ajustes));
            volumen.borra();
            for (int i = 0; i < 2; i++) {
                for (int y = -7; y <= 7; y++) for (int x = -15; x <= 15; x++) if (x * x + y * y * 4 < 225) lienzo.mezcla(46 + i * 60 + x, 108 + y, 0x200c10, .35);
                p.reposo();
                double f = i == 1 ? 0 : Mundo.suave(0, .1, s / 7 % 1) - Mundo.suave(.4, .5, s / 7 % 1);
                p.manos[1][0] += (5 - p.manos[1][0]) * f;
                p.manos[1][1] += (15 + 3 * Math.sin(s * 12) - p.manos[1][1]) * f;
                p.manos[1][2] += (48 - p.manos[1][2]) * f;
                p.sonrie = f > .1;
                p.cerrados = s % 3.7 < .13;
                p.cadera -= .35 + .35 * Math.sin(s * 2.4);
                if (i == 1) {
                    p.objeto = Persona.TAZA;
                    p.manos[0][0] = 10;
                    p.manos[0][1] = -6;
                    p.manos[0][2] = 28;
                }
                volumen.cuerpo(46 + i * 60, 108, 0, 0, 0, i == 0 ? Math.PI / 4 : s * .7, 1.62, 16 + i * 16);
                p.dibuja(volumen, 16 + i * 16);
            }
            volumen.contorno(lejos, 0x140a12);
            for (int i = 0; i < lienzo.px.length; i++) if (volumen.id[i] != 0 || volumen.color[i] >> 24 != 0) {
                lienzo.px[i] = 0xff000000 | volumen.color[i];
                volumen.color[i] = 0;
            }
        }

        /** En la azotea o en la montana. */
        private void deLado(double s, boolean montana) {
            Calendar k = Calendar.getInstance();
            boolean noche = k.get(Calendar.HOUR_OF_DAY) < 7 || k.get(Calendar.HOUR_OF_DAY) > 18;
            int a = montana ? noche ? 0x24406e : 0x8ab8e0 : noche ? 0x2a1c5c : 0xe08a90, b = montana ? noche ? 0x5a86b8 : 0xe8f2fa : noche ? 0xa04890 : 0xffc890;
            for (int y = 0; y < lienzo.h; y++) for (int x = 0; x < lienzo.w; x++) {
                double f = Math.floor(y / 112.0 * 8 + Lienzo.bayer(x, y)) / 8;
                lienzo.punto(x, y, y > 112 ? montana ? 0xd8e6f4 : 0x7a5a70 : Lienzo.mix(a, b, Math.min(1, f)));
            }
            muneco.aspecto = Ajustes.aspecto(ajustes);
            muneco.bufanda = montana;
            muneco.chamarra = montana ? 0xc83c44 : 0x6a62c0;
            muneco.calzado = montana ? 0x8a5a40 : 0xe8e4f0;
            muneco.viento = s * 3;
            muneco.limpia();
            muneco.reposo();
            double f = Mundo.suave(0, .1, s / 7 % 1) - Mundo.suave(.4, .5, s / 7 % 1);
            muneco.manos[0] += (15 + 3.4 * Math.sin(s * 12) - muneco.manos[0]) * f;
            muneco.manos[1] += (-46 - muneco.manos[1]) * f;
            muneco.sonrie = f > .1;
            muneco.ojosCerrados = s % 3.7 < .13;
            muneco.cabezaY = Math.sin(s * 2.4) > .6 ? .5 : 0;
            muneco.parado();
            muneco.pega(lienzo, 52, 116, lienzo.h, luz);
            muneco.limpia();
            muneco.reposo();
            muneco.vista = (int) (s / 3.5) % 2 == 0 ? Muneco.LADO : Muneco.ESPALDA;
            if (muneco.vista == Muneco.LADO) {
                muneco.pies[0] = 3;
                muneco.pies[2] = -3;
                muneco.manos[0] = 2;
                muneco.manos[2] = -3;
            }
            muneco.parado();
            muneco.pega(lienzo, 108, 116, lienzo.h, luz);
        }
    }
}
