# Ropa nueva: 9 accesorios para las 11 especies

Fecha: 18/11/2026. Estado: **para el pack de ropa, después del lanzamiento**. No los muestres en la versión 1.0 (sale solo con Pro). Podés cargarlos ya en el código, ocultos, si te resulta más cómodo.

## Qué hay

Los archivos vienen en `ropa-nueva-11-especies.zip` (en esta carpeta): descomprimilo dentro de `docs/accesorios-especies/`. Van con el mismo lienzo y las mismas reglas que los accesorios que ya tenés (ver el `LEEME.md` de esa carpeta, sección «Accesorios nuevos»).

| Lugar | Ítems | Archivos |
| --- | --- | --- |
| Cuello | monito, bufanda, cascabel | `<especie>/frente/` y `<especie>/perfil/` |
| Cabeza | vincha, sombrero, cumple (gorrito de cumpleaños) | `<especie>/frente/` y `<especie>/perfil/` |
| Cama | canasta, nube, caja | `canasta-frente.svg`, `canasta-perfil.svg`, etc. (iguales para todas las especies) |

Vistas previas (ya copiadas en `docs/accesorios-especies/`): `vista-previa-nuevos-frente.png` y `vista-previa-nuevos-perfil.png`.

## Reglas (las mismas que ya usás)

- Cuello y cabeza van encima de la mascota; las camas, debajo de todo y solo echada o dormida.
- Vaca y pato: con un accesorio de cuello puesto, no dibujar la campana ni el moñito.
- Pollito: con un accesorio de cabeza puesto, no dibujar la cáscara.
- Los anclajes por especie son los de `anclajes.json`. En los de cuello, el moño del monito y el cascabel no se deforman: van con escala pareja (la vertical del anclaje), ubicados en el punto que corresponde. Así no quedan aplastados en pollito, búho y león de perfil.
- Ángulos intermedios del modelo que gira: usar la vista más cercana, como con el resto.

## Ojo
- **Dibujos propios por especie (la vincha y el sombrero de la rana).** En estos casos el dibujo no es el del perro adaptado con el anclaje, sino uno hecho para esa especie. Se usan igual que el resto: cada archivo ya viene en su posición final.
  - Vincha en gato, chancho y búho: la banda va solo entre las orejas (o penachos) y el moño al centro, para no taparlas. De perfil, en gato y búho se ve solo el moño entre las orejas; en chancho, la banda pasa por delante de la oreja.
  - Vincha en pato: el moño va del lado izquierdo para no chocar con el copete; de perfil, la banda queda detrás del copete.
  - Vincha en rana: un moño entre los ojos.
  - Sombrero en rana: más grande, apoyado sobre los dos ojos.

- La vincha se rediseñó: ahora es una banda apoyada sobre la coronilla que termina arriba de las orejas, con el moño a un costado (de perfil, el moño queda arriba).
- Precio y armado del pack: a definir con Ariel.
