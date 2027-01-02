package com.pixelsociety.fondovivo;

import android.app.WallpaperColors;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.text.format.DateFormat;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.SurfaceHolder;
import java.util.Calendar;

/** Fondo de pantalla vivo. Solo dibuja, y solo lee la inclinacion, mientras el fondo esta a la vista. */
public final class FondoService extends WallpaperService {
    @Override
    public Engine onCreateEngine() {
        return new Motor();
    }

    private final class Motor extends Engine implements Runnable, SensorEventListener, SharedPreferences.OnSharedPreferenceChangeListener {
        private final Object candado = new Object();
        private final HandlerThread hilo = new HandlerThread("fondo-vivo");
        private Handler cola;
        private Pintor pintor;
        private SharedPreferences ajustes;
        private Surface lienzo;
        private volatile boolean visible;
        private final long inicio = SystemClock.elapsedRealtime();
        private double escondidoEn = -99, pilaEn = -99;
        private float bajoX, bajoY;
        /** Inclinacion leida y la que el celular lleva un rato teniendo, que se toma como centro. */
        private volatile double gravedad;
        private double centro, pila = 1;
        private boolean primera = true, cargando;

        @Override
        public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            setTouchEventsEnabled(true);
            ajustes = Ajustes.abre(FondoService.this);
            pintor = new Pintor(getResources());
            pintor.viste(Ajustes.aspecto(ajustes));
            ajustes.registerOnSharedPreferenceChangeListener(this);
            hilo.start();
            cola = new Handler(hilo.getLooper());
        }

        @Override
        public void onDestroy() {
            visible = false;
            sensor(false);
            ajustes.unregisterOnSharedPreferenceChangeListener(this);
            cola.removeCallbacks(this);
            hilo.quitSafely();
            super.onDestroy();
        }

        @Override
        public void onSurfaceChanged(SurfaceHolder holder, int formato, int ancho, int alto) {
            super.onSurfaceChanged(holder, formato, ancho, alto);
            synchronized (candado) {
                lienzo = holder.getSurface();
                pintor.acomoda(ancho, alto);
            }
            arranca();
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            // El candado espera a que termine el cuadro en curso antes de soltar la superficie
            synchronized (candado) {
                lienzo = null;
            }
            super.onSurfaceDestroyed(holder);
        }

        @Override
        public void onVisibilityChanged(boolean v) {
            visible = v;
            sensor(v);
            if (v) {
                synchronized (candado) {
                    if (pintor.mundo() != null && escondidoEn > 0 && segundos() - escondidoEn > 20) pintor.mundo().teVe(segundos(), hora());
                }
                arranca();
            } else {
                escondidoEn = segundos();
                cola.removeCallbacks(this);
            }
        }

        @Override
        public void onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                bajoX = e.getX();
                bajoY = e.getY();
            } else if (e.getActionMasked() == MotionEvent.ACTION_UP && e.getEventTime() - e.getDownTime() < 300
                    && Math.hypot(e.getX() - bajoX, e.getY() - bajoY) < 40) {
                int cambia = -1;
                synchronized (candado) {
                    if (pintor.mundo() != null && pintor.toca(bajoX, bajoY, segundos())) cambia = Ajustes.sigue(pintor.escenario());
                }
                if (cambia >= 0) ajustes.edit().putInt("escenario", cambia).apply();
            }
        }

        @Override
        public void onSharedPreferenceChanged(SharedPreferences p, String cual) {
            synchronized (candado) {
                pintor.viste(Ajustes.aspecto(p));
                if (pintor.mundo() != null) pintor.escoge(Ajustes.escenario(p), segundos());
            }
            notifyColorsChanged();
        }

        // ---- inclinacion ----

        private void sensor(boolean prende) {
            SensorManager s = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
            if (s == null) return;
            s.unregisterListener(this);
            Sensor g = prende ? s.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) : null;
            if (g != null) s.registerListener(this, g, SensorManager.SENSOR_DELAY_UI);
        }

        @Override
        public void onSensorChanged(SensorEvent e) {
            gravedad = Math.max(-1, Math.min(1, e.values[0] / 9.81));
        }

        @Override
        public void onAccuracyChanged(Sensor s, int precision) {
        }

        private void inclina(Escenario m) {
            double g = gravedad;
            if (primera) centro = g;
            primera = false;
            centro += (g - centro) * .006;
            double meta = Math.max(-1, Math.min(1, (centro - g) * 2.4));
            m.inclina += (meta - m.inclina) * .16;
        }

        // ---- pila ----

        private void pila(Escenario m) {
            if (segundos() - pilaEn > 30) {
                pilaEn = segundos();
                Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                if (i != null) {
                    int nivel = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), tope = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                    if (nivel >= 0 && tope > 0) pila = nivel / (double) tope;
                    cargando = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
                }
            }
            m.pila = pila;
            m.cargando = cargando;
        }

        /** Colores para que One UI arme su paleta; fondo oscuro = reloj y textos en blanco. */
        @Override
        public WallpaperColors onComputeColors() {
            int cual = Ajustes.escenario(Ajustes.abre(FondoService.this));
            return cual == Ajustes.CAFETERIA ? new WallpaperColors(Color.valueOf(0xff5a3226), Color.valueOf(0xffffb04a), Color.valueOf(0xff4aa2e4))
                    : cual == Ajustes.MONTANA ? new WallpaperColors(Color.valueOf(0xff2c4a86), Color.valueOf(0xffff9a5a), Color.valueOf(0xff38a0c8))
                    : new WallpaperColors(Color.valueOf(0xff3a2270), Color.valueOf(0xffff4fa3), Color.valueOf(0xff38e8ff));
        }

        private double segundos() {
            return (SystemClock.elapsedRealtime() - inicio) / 1000.0;
        }

        private double hora() {
            Calendar c = Calendar.getInstance();
            return c.get(Calendar.HOUR_OF_DAY) + c.get(Calendar.MINUTE) / 60.0;
        }

        private void arranca() {
            cola.removeCallbacks(this);
            cola.post(this);
        }

        @Override
        public void run() {
            long antes = SystemClock.uptimeMillis(), cuadro;
            synchronized (candado) {
                if (lienzo == null || !lienzo.isValid()) return;
                pintor.escoge(Ajustes.escenario(ajustes), segundos());
                Calendar c = Calendar.getInstance();
                int h = c.get(Calendar.HOUR_OF_DAY), m = c.get(Calendar.MINUTE);
                int v = DateFormat.is24HourFormat(FondoService.this) ? h : (h + 11) % 12 + 1;
                String reloj = (v < 10 ? " " : "") + v + (m < 10 ? ":0" : ":") + m;
                inclina(pintor.mundo());
                pila(pintor.mundo());
                cuadro = 1000 / pintor.mundo().cuadros();
                pintor.calcula(segundos(), h + m / 60.0, reloj);
                Canvas q = null;
                try {
                    q = lienzo.lockHardwareCanvas();
                    pintor.pinta(q);
                } catch (RuntimeException e) {
                    // La superficie se fue a medio cuadro; el siguiente onSurfaceChanged vuelve a arrancar
                    lienzo = null;
                } finally {
                    if (q != null && lienzo != null) lienzo.unlockCanvasAndPost(q);
                }
            }
            if (visible) cola.postDelayed(this, Math.max(4, cuadro - (SystemClock.uptimeMillis() - antes)));
        }
    }
}
