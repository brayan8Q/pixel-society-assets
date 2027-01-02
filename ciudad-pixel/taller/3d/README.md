# Personajes 3D con estilo pixel

Cada cabeza, prenda y par de tenis es una pieza 3D aparte, montada en el mismo esqueleto. Por eso todo combina con todo.

1. Se pinta una hilera de personas de frente, con los brazos un poco abiertos y colores planos (`../../arte/monitos3d/fila-*.webp`).
2. La hilera completa se pasa a 3D de una sola vez (imagen a 3D, con textura, 600 mil caras).
3. `fila.py` separa a cada persona; `partes2.py` separa cabeza, arriba, abajo y calzado; `catalogo.py`, `cabezas.py` y `cuerpos12.py` limpian los colores, cierran los bordes y ponen cuello y huesos.
4. `empaca.py` guarda las piezas terminadas en `../../arte/monitos3d/cabezas.npz` y `ropa.npz`. Con esos dos archivos basta para lo que sigue.
5. `poses.py` tiene los 102 cuadros de movimiento. Para agregar uno se escribe ahi y se vuelve a exportar.
6. `exporta.py 0 3`, `1 3` y `2 3` hacen las hojas (`sal/`): rojo = color x 4 + sombra, verde = que tan cerca esta del frente. Los `parte*.json` se juntan en `catalogo.json` cambiando `p` por `poses`, y al final se corre `../retoca.py catalogo.json`.
7. `../../monito/gente/gente.js` junta las piezas, pone colores y contorno; `lugar.js` los pone a vivir en un lugar.
