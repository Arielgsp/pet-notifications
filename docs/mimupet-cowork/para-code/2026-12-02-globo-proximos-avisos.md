# Globo «Próximos avisos»: 5 estilos

Fecha: 02/12/2026. Estado: **para hacer**.

El globo que muestra la mascota flotante con lo que viene se ve plano. Ariel quiere 5 estilos para elegir. Uno va a quedar gratis por defecto y los demás van a ser de **Pro**. Cuál queda por defecto lo decide Ariel después de verlos en el celular: mientras tanto, dejá **A** por defecto.

Maquetas en el lienzo (https://claude.ai/artifact/6AadjKE3sDNdirdK4QVHo7), al final:
- tablero «Globo «Próximos avisos» · 4 opciones»: A, B y C (la D no va);
- tablero «Globo · variantes de nube»: B1 y B2 (la B3 no va);
- el tablero «versiones mínimas» tampoco va.

## Contenido (igual en los 5)

- **Título:** «Lo que viene», 15/20 900 en `cocoa`. En A, 12/16 800 con una huellita de 14 dp.
- **Avisos:** los mismos que muestra hoy el globo, hasta 3. Por cada uno, la hora y el título (15/20 800, `ink`, una línea con «…»).
  - Si el aviso es hoy, se muestra solo la hora («11:00»).
  - Si es otro día: «Mañana» o el día corto («Vie»), y la hora si entra.
- **Sin campanita.**
- Ancho de unos 250–280 dp. Va arriba de la mascota, como hoy. Tocarlo abre la app.

## Los 5 estilos

| Estilo | Forma | Cola | Avisos |
| --- | --- | --- | --- |
| **A · Papelito** | El papel de los avisos: `paper` (#fff6e6), radio 18, inclinado −2°, esquina doblada de 22 dp arriba a la izquierda (#e9cfa6), sombra que sigue el recorte | Sin cola: es un papel al costado o encima | Cuándo (12/16 800, `ink-muted`, ancho fijo de 64 dp) + título; una línea punteada `line` debajo de cada uno |
| **B · Nubecita** | Globo `surface-raised` (#fffdf9), radio 40, con 3 bultos redondos arriba en el centro (círculos de 64, 84 y 64 dp que asoman 16–26 dp) | Dos burbujitas que bajan hacia la cabeza (18 y 10 dp) | Pastilla de hora (`blush-soft`, texto `cocoa` 12/24 900) + título. Título centrado |
| **C · Rosita** | `blush-soft` (#fbe7e3) con borde de 2,5 dp en `blush` (#efa9a0), radio 28 | Pico redondeado con el mismo borde | Cada aviso en una pastilla `surface-raised`: título a la izquierda, hora a la derecha (12/16 800, `ink-muted`). Corazón `blush` antes del título. 2 o 3 corazoncitos `blush` alrededor, que aparecen y se desvanecen |
| **B1 · Nube pareja** | `surface-raised` con ondas chiquitas y parejas en todo el contorno (el trazo está abajo) | Dos burbujitas, como B | Como B |
| **B2 · Burbuja** | `surface-raised`, rectángulo redondeado de radio 36, liso, sin borde | Dos burbujitas, como B | Como B |

- Todos con una sola sombra difusa (`shadow-soft`), sin línea de borde, salvo C.
- **Si la mascota está a la izquierda**, la cola y la esquina doblada se espejan.

**Trazo del borde de B1**, en un lienzo de 280 × 196. Si el globo tiene otro alto, escalalo o generá las ondas con la misma separación (unos 30 dp, curvas suaves de poca altura):

```
M34.0 10.0 A35.4 35.4 0 0 1 64.8 10.0 A35.4 35.4 0 0 1 95.5 10.0 A35.4 35.4 0 0 1 126.3 10.0 A35.4 35.4 0 0 1 157.1 10.0 A35.4 35.4 0 0 1 187.8 10.0 A35.4 35.4 0 0 1 218.6 10.0 A35.4 35.4 0 0 1 249.4 10.3 A35.4 35.4 0 0 1 269.7 30.5 A35.4 35.4 0 0 1 270.0 61.2 A35.4 35.4 0 0 1 270.0 92.0 A35.4 35.4 0 0 1 270.0 122.8 A35.4 35.4 0 0 1 270.0 153.5 A35.4 35.4 0 0 1 260.3 181.2 A35.4 35.4 0 0 1 230.6 186.0 A35.4 35.4 0 0 1 199.8 186.0 A35.4 35.4 0 0 1 169.1 186.0 A35.4 35.4 0 0 1 138.3 186.0 A35.4 35.4 0 0 1 107.5 186.0 A35.4 35.4 0 0 1 76.8 186.0 A35.4 35.4 0 0 1 46.0 186.0 A35.4 35.4 0 0 1 17.1 179.0 A35.4 35.4 0 0 1 10.0 150.2 A35.4 35.4 0 0 1 10.0 119.4 A35.4 35.4 0 0 1 10.0 88.6 A35.4 35.4 0 0 1 10.0 57.9 A35.4 35.4 0 0 1 11.0 27.2 A35.4 35.4 0 0 1 34.0 10.0 Z
```

## Dónde se elige

- **Ajustes → Cómo se ve la mascota → «Globo de lo que viene»:** 5 miniaturas con el nombre de cada estilo. La elegida va con un borde `cocoa`.
- **Plan gratis:** el estilo por defecto se puede usar. Los otros 4 llevan la etiqueta `PRO` una sola vez, en el título de la sección. Al tocar uno, el globo de la mascota flotante se muestra con ese estilo unos segundos como vista previa, con *Ver Pro*.
- **Pro y prueba:** se pueden usar los 5.
- **Si termina la prueba** con un estilo Pro elegido, vuelve al estilo por defecto.
- **Pantalla Pro:** suma «Globos de lo que viene» a la línea de «Lo demás».

## Textos

En neutro, con voseo en AR/UY. Nombres para la lista: «Papelito», «Nubecita», «Rosita», «Nube», «Burbuja».

Cuando esté, dejá las pruebas en `PRUEBAS.md` y avisá en `para-cowork/`.
