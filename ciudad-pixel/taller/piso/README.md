# El piso de cada lugar

Para que nadie camine ni se pare encima de los muebles, cada lugar trae un mapa chico de su piso libre:
`monito/lugares/<lugar>-piso.png` (225 x 400, blanco = ahí caben los dos pies). El motor (`Piso` en
`monito/gente/lugar.js`) busca con él la ruta de cada persona esquivando muebles y a la gente que está parada.

Cómo se hace un mapa:

1. `ia/<lugar>.png`: la pintura de día pasada por un modelo de imagen que la deja en blanco (piso libre) y negro.
2. `parches.json`: lo que se corrige a mano, por lugar. `mas` y `menos` son polígonos que se agregan o se quitan
   antes de encoger; `fuera`, los que se quitan ya encogido.
3. `python3 piso.py`: se queda con el piso que alcanza la gente, lo encoge lo que mide una persona parada, le une el
   camino de la calle a la puerta y escribe los mapas. En `rev/` deja una vista para revisar y avisa qué sitios
   quedaron fuera del piso (el motor los corre solo al punto libre más cercano).

`vuelca.js` saca los lugares de `lugares.js` para que `piso.py` los lea.
