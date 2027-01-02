# Taller de monitos

Los personajes de ahora son los 3D: ver `3d/README.md`. Lo de abajo es la primera version, recortada de hojas pintadas.

Cómo se hace un monito pintado que camina y se cambia de ropa.

1. Se pinta **una sola persona con diez conjuntos** (`../arte/monitos/B-frente.webp`), para que toda la ropa le quede a su cuerpo. De ahí salen las otras hojas: de espaldas, sentado, saludando, con ojos cerrados, con short (para ver los tenis completos) y los mapas de colores que dicen qué es cada parte.
2. `llave.py entrada salida` quita el fondo verde.
3. `corta2.py B` separa cabeza, torso, brazos, pantalón y tenis siguiendo el contorno de cada prenda (usa funciones de `corta.py`).
4. `atlas.py .5 salida B` junta todas las piezas en una imagen y un JSON con su lugar. Con escala `1` sale al doble de tamaño.
5. El motor que los movia esta en el historial del repositorio (`monito/mono.js` y `monito/escena.js`).

Los scripts leen las hojas en PNG de la carpeta de trabajo que está en la variable `S` al inicio de cada archivo; hay que cambiarla por la propia. Necesitan Pillow, numpy, scipy y scikit-image.

`../monito/lugares/` tiene los catorce lugares pintados, de día y de noche (1350 × 2400).
