# Dealer nueva (cuerpo completo con dedos)

- Cuerpo, esqueleto y pesos: **MakeHuman**, generado con la extensión de Blender **MPFB2**
  (https://github.com/makehumancommunity/mpfb2). Los modelos que produce son **CC0**.
- Piel, ojos, cejas, pestañas, cabello, camisa, pantalón y zapatos: assets que vienen con MakeHuman
  (`young_caucasian_female`, `ponytail01`, `male_casualsuit01`, `shoes03`...). La camisa se pintó de blanco
  y el pantalón de negro; el chaleco y el moño se construyen en `dealer2.py`. No lleva logotipos.
- Esqueleto `game_engine` (nombres tipo Unreal: `upperarm_l`, `hand_r`, `index_01_l`...), 53 huesos más
  4 de giro (brazo y antebrazo) que añade `empaca2.py`.

Para regenerar:

    python dealer2.py -- <assets de MakeHuman>/base <eyes/low-poly/low-poly.mhclo> dealer.blend
    python empaca2.py -- dealer.blend ../../js/dealer2.js
