package com.pixelsociety.fondovivo;

import java.awt.image.BufferedImage;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.OutputStream;
import java.util.Arrays;
import javax.imageio.ImageIO;

/** foto seg escala salida.png ... | video fps primero cuantos (cuadros RGB por la salida estandar) | revisa */
public final class Mockup {
    private static int[] lee(String n, boolean gris) throws Exception {
        BufferedImage im = ImageIO.read(new File("arte/" + n + ".png"));
        int w = im.getWidth(), h = im.getHeight();
        int[] p = new int[w * h];
        for (int i = 0; i < p.length; i++) p[i] = gris ? im.getRaster().getSample(i % w, i / w, 0) : im.getRGB(i % w, i / w);
        return p;
    }

    public static void main(String[] a) throws Exception {
        Cafeteria m = new Cafeteria(lee("dia", false), lee("noche", false), lee("mapa", true));
        int W = Cafeteria.W, H = Cafeteria.H;
        if (a[0].equals("foto")) {
            for (int i = 1; i + 2 < a.length; i += 3) {
                double t = Double.parseDouble(a[i]);
                int k = Integer.parseInt(a[i + 1]);
                long z = System.nanoTime();
                m.dibuja(t);
                z = System.nanoTime() - z;
                BufferedImage im = new BufferedImage(W * k, H * k, BufferedImage.TYPE_INT_RGB);
                for (int y = 0; y < H * k; y++) for (int x = 0; x < W * k; x++) im.setRGB(x, y, m.px[y / k * W + x / k]);
                ImageIO.write(im, "png", new File(a[i + 2]));
                System.out.printf("%.1f s = %02d:%02d (%d ms)%n", t, (int) m.h, (int) (m.h % 1 * 60), z / 1000000);
            }
        } else if (a[0].equals("revisa")) {
            revisa(m);
        } else {
            int fps = Integer.parseInt(a[1]), n0 = Integer.parseInt(a[2]), n = Integer.parseInt(a[3]);
            byte[] b = new byte[W * H * 3];
            OutputStream s = new BufferedOutputStream(System.out, 1 << 20);
            for (int i = n0; i < n0 + n; i++) {
                m.dibuja(i / (double) fps);
                for (int p = 0, q = 0; p < m.px.length; p++) {
                    int c = m.px[p];
                    b[q++] = (byte) (c >> 16);
                    b[q++] = (byte) (c >> 8);
                    b[q++] = (byte) c;
                }
                s.write(b);
            }
            s.flush();
        }
    }

    /** Que nadie se encime, nadie brinque, todos hayan salido al cerrar y el video de la vuelta exacto. */
    private static void revisa(Cafeteria m) {
        double T = Cafeteria.T;
        int n = m.actores.size();
        for (Cafeteria.Actor a : m.actores) {
            StringBuilder s = new StringBuilder(String.format("%-18s %5.1f a %5.1f", a.nombre, a.t0, a.ahora()));
            double e = 0, brinco = 0;
            Cafeteria.Donde u = null;
            for (; e < a.total; e += 1 / 30.0) {
                m.t = ((a.t0 + e) % T + T) % T;
                Cafeteria.Donde d = m.donde(a, e);
                if (u != null) brinco = Math.max(brinco, Math.hypot(d.x - u.x, d.y - u.y));
                u = d;
            }
            s.append(String.format("  paso mayor %.1f", brinco)).append(brinco > 6 ? "  <-- BRINCO" : "").append(a.total > T ? "  <-- MUY LARGO" : "");
            System.out.println(s);
        }
        int choques = 0;
        String[] ult = new String[n * n];
        for (int f = 0; f < T * 15; f++) {
            m.t = f / 15.0;
            double[][] p = new double[n][];
            for (int i = 0; i < n; i++) {
                Cafeteria.Actor a = m.actores.get(i);
                double e = ((m.t - a.t0) % T + T) % T;
                if (e >= a.total) continue;
                Cafeteria.Donde d = m.donde(a, e);
                p[i] = new double[]{d.x, d.y};
            }
            for (int i = 0; i < n; i++) for (int j = 0; j < i; j++) {
                if (p[i] == null || p[j] == null) continue;
                double d = Math.hypot(p[i][0] - p[j][0], p[i][1] - p[j][1]);
                if (d < 19) {
                    if (ult[i * n + j] == null) {
                        choques++;
                        System.out.printf("se enciman %s y %s en %.1f s (%.0f) cerca de %.0f,%.0f%n", m.actores.get(i).nombre, m.actores.get(j).nombre, m.t, d, p[i][0], p[i][1]);
                    }
                    ult[i * n + j] = "";
                } else ult[i * n + j] = null;
            }
        }
        for (int i = 0; i < m.usos.size(); i++) for (int j = 0; j < i; j++) {
            double[] u = m.usos.get(i), v = m.usos.get(j);
            if (u[0] == v[0] && u[1] == v[1] && u[2] < v[3] + .3 && v[2] < u[3] + .3) System.out.println("misma silla: mesa " + u[0] + " lado " + u[1] + "  <-- MAL");
        }
        m.dibuja(0);
        int[] x = m.px.clone();
        m.dibuja(T);
        System.out.println("encimados: " + choques + "   vuelta exacta: " + Arrays.equals(x, m.px));
    }
}
