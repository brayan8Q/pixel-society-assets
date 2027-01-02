# Cafetería viva (mockup)

Mockup de una cafetería en 2.5D que atiende todo el día. Todavía no está en la app de `../fondo-vivo`.

- `cafeteria-viva-mockup.mp4`: un día completo en 86 s, en loop, a 1440x3120. En la mañana el gato se roba un pan, al mediodía llueve,
  en la tarde sale el arcoíris, y en la noche hay guitarra en vivo y una fiesta de cumpleaños.
- `cafeteria-viva-mockup.png`: cómo se ve en el celular en cuatro momentos del día.
- `Cafeteria.java`: la escena. Horarios, rutas que esquivan las mesas, fila, pedidos, clima, luz según la hora.
- `Persona.java`: una persona en 2.5D con sus peinados, ropa y poses. `Volumen.java`: el motor que la dibuja con profundidad por pixel.
- `hazlo.sh`: compila, revisa que nadie se encime y hace el video y la imagen. Necesita JDK, ffmpeg, python3 y Pillow.

`arte/` trae el local pintado de día y de noche con el mismo encuadre (se generó con Higgsfield) y `mapa.png`, que marca cielo,
jardineras y barra para que tapen a la gente. `arte.py` los prepara a partir de los originales.
