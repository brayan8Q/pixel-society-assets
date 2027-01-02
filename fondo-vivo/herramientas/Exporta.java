package com.pixelsociety.fondovivo;

import java.awt.image.BufferedImage;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.OutputStream;
import javax.imageio.ImageIO;

/**
 * Saca los escenarios a archivos desde la PC, con el mismo motor que usa el celular. Se corre desde fondo-vivo/.
 *   foto  escenario hora segundo ciclo escala salida.png [actividades separadas por coma] [inclina] [pila]
 *   video escenario hora ciclo fps actividades [horas que pasan en el ciclo]   (cuadros RGB por la salida estandar)
 * escenario: azotea, montana o cafeteria (esta no lleva actividades: la gente se organiza sola). Los numeros de las actividades estan al inicio de Vida.java.
 */
public final class Exporta {
    static Escenario mundo(String cual) throws Exception {
        if (cual.equals("azotea")) return new Azotea();
        boolean cafe = cual.equals("cafeteria");
        String[] n = cafe ? new String[]{"dia", "noche", "mapa"} : new String[]{"alba", "dia", "tarde", "noche"};
        int[][] arte = new int[n.length][];
        for (int i = 0; i < n.length; i++) {
            BufferedImage im = ImageIO.read(new File("app/res/drawable-nodpi/" + cual + "_" + n[i] + ".png"));
            arte[i] = im.getRGB(0, 0, im.getWidth(), im.getHeight(), null, 0, im.getWidth());
        }
        return cafe ? new Cafeteria(arte, 5) : new Montana(arte);
    }

    private static void guion(Escenario e, String lista, double ciclo) {
        if (!(e instanceof Mundo)) return;
        Mundo m = (Mundo) e;
        String[] s = lista.split(",");
        int[] g = new int[s.length];
        for (int i = 0; i < g.length; i++) g[i] = Integer.parseInt(s[i]);
        m.vida.guion(g, ciclo);
    }

    static void guarda(Lienzo l, int k, String ruta) throws Exception {
        BufferedImage im = new BufferedImage(l.w * k, l.h * k, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) im.setRGB(x, y, l.px[y / k * l.w + x / k]);
        ImageIO.write(im, "png", new File(ruta));
    }

    public static void main(String[] a) throws Exception {
        Escenario m = mundo(a[1]);
        double hora = Double.parseDouble(a[2]);
        if (a[0].equals("foto")) {
            double ciclo = Double.parseDouble(a[4]);
            if (a.length > 7) guion(m, a[7], ciclo);
            if (a.length > 8) m.inclina = Double.parseDouble(a[8]);
            if (a.length > 9) m.pila = Double.parseDouble(a[9]);
            m.dibuja(Double.parseDouble(a[3]), ciclo, hora);
            guarda(m.vista, Integer.parseInt(a[5]), a[6]);
            return;
        }
        double ciclo = Double.parseDouble(a[3]), horas = a.length > 6 ? Double.parseDouble(a[6]) : 0;
        int fps = Integer.parseInt(a[4]), n = (int) Math.round(ciclo * fps);
        guion(m, a[5], ciclo);
        if (m instanceof Mundo) ((Mundo) m).prisa = horas / ciclo;
        byte[] b = new byte[m.vista.px.length * 3];
        OutputStream s = new BufferedOutputStream(System.out, 1 << 20);
        for (int i = 0; i < n; i++) {
            m.dibuja(i / (double) fps, ciclo, (hora + horas * i / n) % 24);
            for (int p = 0, q = 0; p < m.vista.px.length; p++) {
                int c = m.vista.px[p];
                b[q++] = (byte) (c >> 16);
                b[q++] = (byte) (c >> 8);
                b[q++] = (byte) c;
            }
            s.write(b);
        }
        s.flush();
    }
}
