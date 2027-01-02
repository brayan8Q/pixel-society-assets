# La ciudad pixel

Pagina con la propuesta de la ciudad: mapa de diez zonas, un barrio de dia y de noche con monitos que caminan solos, y el closet para vestirlos.

- `index.html`: la pagina. Abrela con un servidor local (`python3 -m http.server`), porque carga `monito.js` como modulo.
- `monito.js`: los personajes de la app pasados de Java a JavaScript. No se edita a mano: se rehace con `./hazlo.sh`.
- `Closet.java`: el puente entre la pagina y el motor. Los personajes viven en `../fondo-vivo/app/java/com/pixelsociety/fondovivo/Persona.java`.
- `*.webp`: la ciudad y el barrio, hechos con generador de imagenes.
