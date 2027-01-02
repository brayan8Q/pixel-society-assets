package com.pixelsociety.fondovivo;

import android.app.WallpaperColors;
import android.graphics.Canvas;
import android.graphics.Color;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import android.service.wallpaper.WallpaperService;
import android.text.format.DateFormat;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.SurfaceHolder;
import java.util.Calendar;

/** Fondo de pantalla vivo. Solo dibuja mientras el fondo esta a la vista. */
public final class FondoService extends WallpaperService {
    private static final long CUADRO_MS = 1000 / 24;

    @Override
    public Engine onCreateEngine() {
        return new Motor();
    }

    private final class Motor extends Engine implements Runnable {
        private final Object candado = new Object();
        private final HandlerThread hilo = new HandlerThread("fondo-vivo");
        private Handler cola;
        private Pintor pintor;
        private Surface lienzo;
        private volatile boolean visible;
        private final long inicio = SystemClock.elapsedRealtime();
        private float bajoX, bajoY;

        @Override
        public void onCreate(SurfaceHolder holder) {
            super.onCreate(holder);
            setTouchEventsEnabled(true);
            pintor = new Pintor();
            hilo.start();
            cola = new Handler(hilo.getLooper());
        }

        @Override
        public void onDestroy() {
            visible = false;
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
            if (v) arranca();
            else cola.removeCallbacks(this);
        }

        @Override
        public void onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                bajoX = e.getX();
                bajoY = e.getY();
            } else if (e.getActionMasked() == MotionEvent.ACTION_UP && e.getEventTime() - e.getDownTime() < 300
                    && Math.hypot(e.getX() - bajoX, e.getY() - bajoY) < 40) {
                synchronized (candado) {
                    pintor.toca(bajoX, bajoY, segundos());
                }
            }
        }

        /** Colores para que One UI arme su paleta; fondo oscuro = reloj y textos en blanco. */
        @Override
        public WallpaperColors onComputeColors() {
            return new WallpaperColors(Color.valueOf(0xff3a2270), Color.valueOf(0xffff4fa3), Color.valueOf(0xff38e8ff));
        }

        private double segundos() {
            return (SystemClock.elapsedRealtime() - inicio) / 1000.0;
        }

        private void arranca() {
            cola.removeCallbacks(this);
            cola.post(this);
        }

        @Override
        public void run() {
            long antes = SystemClock.uptimeMillis();
            synchronized (candado) {
                if (lienzo == null || !lienzo.isValid()) return;
                Calendar c = Calendar.getInstance();
                int h = c.get(Calendar.HOUR_OF_DAY), m = c.get(Calendar.MINUTE);
                int v = DateFormat.is24HourFormat(FondoService.this) ? h : (h + 11) % 12 + 1;
                String reloj = (v < 10 ? " " : "") + v + (m < 10 ? ":0" : ":") + m;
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
            if (visible) cola.postDelayed(this, Math.max(4, CUADRO_MS - (SystemClock.uptimeMillis() - antes)));
        }
    }
}
