"""Cuatro celulares con la misma cafeteria a distintas horas. uso: python3 -I celulares.py salida.png 1.png 2.png 3.png 4.png"""
import sys
from PIL import Image, ImageDraw, ImageFilter

W, H, M, B = 720, 1560, 90, 14
fondo = Image.new('RGB', (M + 4 * (W + 2 * B + M), H + 2 * B + 2 * M))
for y in range(fondo.height):
    f = y / fondo.height
    c = tuple(int(a + (b - a) * f) for a, b in zip((44, 30, 40), (22, 14, 26)))
    ImageDraw.Draw(fondo).line((0, y, fondo.width, y), fill=c)
for i, ruta in enumerate(sys.argv[2:6]):
    x, y = M + i * (W + 2 * B + M), M
    sombra = Image.new('L', fondo.size)
    ImageDraw.Draw(sombra).rounded_rectangle((x + 8, y + 22, x + W + 2 * B + 8, y + H + 2 * B + 22), 74, fill=150)
    fondo.paste((6, 3, 8), mask=sombra.filter(ImageFilter.GaussianBlur(22)))
    d = ImageDraw.Draw(fondo)
    d.rounded_rectangle((x - 3, y - 3, x + W + 2 * B + 3, y + H + 2 * B + 3), 73, fill=(128, 122, 134))
    d.rounded_rectangle((x, y, x + W + 2 * B, y + H + 2 * B), 70, fill=(14, 12, 16))
    masc = Image.new('L', (W * 2, H * 2))
    ImageDraw.Draw(masc).rounded_rectangle((0, 0, W * 2 - 1, H * 2 - 1), 112, fill=255)
    fondo.paste(Image.open(ruta).convert('RGB').resize((W, H), Image.LANCZOS), (x + B, y + B), masc.resize((W, H), Image.LANCZOS))
    d.ellipse((x + B + W // 2 - 11, y + B + 20, x + B + W // 2 + 11, y + B + 42), fill=(8, 7, 10))
fondo.save(sys.argv[1], optimize=True)
