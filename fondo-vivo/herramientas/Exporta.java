package com.pixelsociety.fondovivo;

import java.awt.image.BufferedImage;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.OutputStream;
import javax.imageio.ImageIO;

/**
 * Saca la escena a archivos desde la PC, con el mismo motor que usa el celular.
 *   foto  hora segundo escala salida.png
 *   video hora ciclo fps  (escribe cuadros RGB de 240x520 por la salida estandar)
 */
public final class Exporta {
    public static void main(String[] a) throws Exception {
        Escena e = new Escena();
        double hora = Double.parseDouble(a[1]);
        if (a[0].equals("foto")) {
            int k = Integer.parseInt(a[3]);
            e.dibuja(Double.parseDouble(a[2]), 15, hora);
            BufferedImage im = new BufferedImage(Escena.W * k, Escena.H * k, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) {
                im.setRGB(x, y, e.out.px[y / k * Escena.W + x / k]);
            }
            ImageIO.write(im, "png", new File(a[4]));
            return;
        }
        double ciclo = Double.parseDouble(a[2]);
        int fps = Integer.parseInt(a[3]), n = (int) Math.round(ciclo * fps);
        byte[] b = new byte[Escena.W * Escena.H * 3];
        OutputStream s = new BufferedOutputStream(System.out, 1 << 20);
        for (int i = 0; i < n; i++) {
            e.dibuja(i / (double) fps, ciclo, hora);
            for (int p = 0, q = 0; p < e.out.px.length; p++) {
                int c = e.out.px[p];
                b[q++] = (byte) (c >> 16);
                b[q++] = (byte) (c >> 8);
                b[q++] = (byte) c;
            }
            s.write(b);
        }
        s.flush();
    }
}
