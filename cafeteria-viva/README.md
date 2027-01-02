# Cafetería viva (mockup)

Mockup de una cafetería en 2.5D que atiende todo el día. La versión del celular, con clientes que no se repiten y
la hora real, está en la app de `../fondo-vivo`.

- `cafeteria-viva-mockup.mp4`: un día completo en 86 s, en loop, a 1440x3120. En la mañana el gato se roba un pan, al mediodía llueve,
  en la tarde sale el arcoíris, y en la noche hay guitarra en vivo y una fiesta de cumpleaños.
- `cafeteria-viva-mockup.png`: cómo se ve en el celular en cuatro momentos del día.
- `Cafeteria.java`: la escena. Horarios, rutas que esquivan las mesas, fila, pedidos, clima, luz según la hora.
- Las personas (`Persona.java`) y el motor que las dibuja con profundidad por pixel (`Volumen.java`) se comparten con la app.
- `hazlo.sh`: compila, revisa que nadie se encime y hace el video y la imagen. Necesita JDK, ffmpeg, python3 y Pillow.

`arte/` trae el local pintado de día y de noche con el mismo encuadre (se generó con Higgsfield) y `mapa.png`, que marca cielo,
jardineras y barra para que tapen a la gente. `arte.py` los prepara a partir de los originales.
