# Montaña viva (mockup)

Segundo escenario para el fondo de pantalla vivo: pueblo nevado con esquiadores que va conforme a la hora.

- `montana-viva-mockup.mp4`: un día completo en 20 s, en loop, a 1440x3120.
- `montana-viva-mockup.png`: cómo se ve en el celular a cuatro horas.
- `arte/`: el mismo paisaje al amanecer, de día, al atardecer y de noche. Se generaron con Higgsfield con el mismo
  encuadre y se bajaron a 439x780. Sobran 79 px de ancho para la profundidad al inclinar el celular.
- `mockup.py`: dibuja encima todo lo que se mueve. Usa los sprites de `../fondo-vivo`. Necesita numpy, Pillow y ffmpeg.

Falta pasarlo a la app (`../fondo-vivo/app`) para que siga la hora real.
