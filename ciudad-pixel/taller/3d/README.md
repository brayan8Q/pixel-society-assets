# Personajes 3D con estilo pixel

Cada cabeza, prenda y par de tenis es una pieza 3D aparte, montada en el mismo esqueleto. Por eso todo combina con todo.

1. Se pinta una hilera de personas de frente, con los brazos un poco abiertos y colores planos (`../../arte/monitos3d/fila-*.webp`).
2. La hilera completa se pasa a 3D de una sola vez (imagen a 3D, con textura, 600 mil caras).
3. `fila.py` separa a cada persona; `partes2.py` separa cabeza, arriba, abajo y calzado; `catalogo.py`, `cabezas.py` y `cuerpos12.py` limpian los colores, cierran los bordes y ponen cuello y huesos.
4. `empaca.py` guarda las piezas terminadas en `../../arte/monitos3d/cabezas.npz` y `ropa.npz`. Con esos dos archivos basta para lo que sigue.
5. `poses.py` tiene los 164 cuadros de movimiento por esqueleto (caminar, correr, sentarse, platicar, bailar, boxear, comer, tomar, tocar la guitarra, ver el celular; casi todos de frente y de espaldas). Hay dos formas de sentarse: `sentado` (sillon o banca: el muslo sale al frente y los pies llegan al piso) y `banco` (banco alto: la cadera sube al asiento y los pies descansan en el aro). Para agregar uno se escribe donde van manos y pies y se vuelve a exportar.
6. `retoque.py` da el ultimo repaso antes de exportar: la piel de cada cabeza toma el tono de la pintura original, manos y brazos quedan del mismo tono, el pelo queda por fuera de la ropa y la camisa por fuera del pantalon. Ahi mismo estan las cosas que se llevan en la mano (celular, taza, copa, refresco, palomitas, pesas, rebanada, taco, guitarra), cada una en su propia hoja.
7. `exporta.py 0 3`, `1 3` y `2 3` hacen las hojas (`sal/`): rojo = color x 4 + sombra, verde = que tan cerca esta del frente. `une.py si` las junta en `catalogo.json` y las pasa a `../../monito/gente/`.
8. `../../monito/gente/gente.js` junta las piezas, pone colores y contorno, y agrega la cosa que toca segun la postura; `lugar.js` los pone a vivir en un lugar.


## Muebles con profundidad

Un banco alto no se pinta en el fondo: es una pieza 3D mas (`banco-oro`, `banco-neon` y `banco-madera` en `retoque.py`, junto a las cosas de mano) y sale en las mismas hojas, en las posturas que empiezan con `bn`. Asi el motor junta banco y persona punto por punto segun lo cerca que esta cada uno: las piernas pasan por detras de las patas y el cuerpo queda encima del cojin. El mismo banco se dibuja solo cuando nadie lo ocupa (`Gente.mueble`). El `tarro` se lleva en lugar de la copa, con las mismas posturas.

## Caminar con algo en la mano y la tablet

- `lf0..11` y `la0..11` son el paso normal con el brazo derecho doblado: la gente sale del mostrador con su pedido
  (taza, refresco, copa, tarro, rebanada, taco, palomitas). En `poses.py`, `ANDA` dice qué cosas se pueden llevar así.
- `tab`, `taba` y `stab` son de pie y sentado con la tablet (`COSAS['tablet']` en `retoque.py`).
- Las hojas nuevas salen en `sal5` con `PYTHONPATH=nb N=3 python3 exporta.py 0 1` y se instalan con `python3 une.py si`.
