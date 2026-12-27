# Las Vegas en Unreal Engine 5

La misma escena del render de Blender (`blender/mesa_hd/mesa_hd.py`: mesa de blackjack, sillas, dealer, mano y la sala) pasada a Unreal Engine 5.9 para verla en tiempo real con luz Lumen.

Estado: el motor abre y la escena se importa en una computadora rentada con tarjeta NVIDIA (escritorio Linux). **Todavía no hay captura de la escena iluminada dentro de Unreal.**

## Qué hay aquí

| Archivo | Para qué |
|---|---|
| `exporta_mesa.py` | Con Blender: arma la escena y saca `mesa/mesa.glb` (geometría y materiales) y `mesa/mesa.json` (luces y cámaras). |
| `mesa/` | Lo exportado, listo para importar. |
| `importa_mesa.py` | Dentro del editor: crea el nivel `/Game/Vegas/Mesa`, importa el GLB y guarda. |
| `monta_mesa.py` | Dentro del editor: pone las 49 luces y 6 cámaras con las mismas proporciones que en Blender y fija exposición y calidad de Lumen. |
| `foto.py` | Dentro del editor: foto desde una de las cámaras. |
| `caja/` | Lo que se necesita en la computadora rentada (ver abajo). |

## Exportar desde Blender

```
python exporta_mesa.py -- --out mesa --dealer ../blender/mesa_hd/dealer.glb
```

Cada grupo que se repite (conjunto de mesa y sillas, máquina, luces de máquina) sale como una sola malla y se coloca muchas veces: 223 piezas, 9 mallas, 52 materiales.

## Unidades de luz

Medido con Cycles (plano blanco a 2 m): un foco de P watts de Blender alumbra como una fuente de intensidad P / (4π), y una luz de área como un rectángulo de flujo P. Lo que brilla con fuerza 1 vale 1. `monta_mesa.py` usa esas mismas cifras como candelas, lúmenes y nits, y fija la exposición para que 1 nit dé 1.

## La computadora rentada (`caja/`)

El motor (82 GB) y el proyecto viven en `/project/ue`, que se conserva al apagar. Lo demás se repone con `prepara.sh`.

1. `arregla_primus.sh` — una sola vez: compila la copia corregida de la capa de video `primus_vk`. La original cierra el editor con ventanas cuyo alto no es múltiplo de 4.
2. `prepara.sh` — en cada computadora nueva: paquetes del sistema, usuario `ue4` y accesos.
3. `ue_inicia.sh` — abre el editor: `deskctl run --vulkan runuser -u ue4 -- /usr/local/bin/ue_inicia.sh`. Arranca aparte la caché del editor (Zen) y lo conecta por 127.0.0.1, porque la máquina no tiene IPv6.
4. `init_unreal.py` — va en `Content/Python/` del proyecto: buzón de órdenes para mandar scripts al editor abierto.
5. `ue_py NOMBRE < script.py` — manda un script a ese buzón y muestra lo que imprimió.
6. `DefaultEngine_extra.ini` — ajustes de render del proyecto.

## Pendiente

- Captura de la escena dentro de Unreal y ajuste de materiales (paño, vidrio, laca) contra el render de Blender.
- Trazado de rayos por hardware: apagado. La única vez que se prendió, la tarjeta rentada se desconectó reportando un error de memoria propio; no quedó claro si tuvo relación.
- Una sala completa de casino y la calle.
