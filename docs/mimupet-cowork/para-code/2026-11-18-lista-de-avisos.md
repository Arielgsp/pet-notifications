# Lista de avisos: línea del día

Fecha: 18/11/2026. Estado: **para hacer**. Ariel la aprobó.

Maqueta interactiva en el lienzo (https://claude.ai/artifact/6AadjKE3sDNdirdK4QVHo7), tablero «Avisos · línea del día (propuesta)», al final. Cambia la sección **Hoy** de la pestaña Avisos (ver `PantallaAvisos` en el sistema de diseño). La escena de arriba, la tira de la semana, el botón «+ Recordatorio» y la barra de abajo quedan como están.

## Coordinar con lo de las semanas siguientes

Ariel te pidió poder ver las semanas siguientes. Las dos cosas van juntas:
- La tira de la semana pasa de semana con un deslizamiento o con flechitas. Un botón «Hoy» vuelve a la semana actual.
- **Al tocar un día que no es hoy**, se ve la lista de ese día con el mismo diseño de línea, pero sin la marca «Ahora», sin «Se te pasó» y sin cuenta regresiva.
- Las secciones «Mañana» y «Más adelante» (abajo de Hoy) muestran lo que viene: mañana completo y, en «Más adelante», los próximos 3 avisos después de mañana con fecha corta («Sáb 21») y «En 3 días». Si ya resolviste las semanas de otra forma, mantené la tuya y adaptá solo esto.

## Sección Hoy, de arriba hacia abajo en orden de hora

A la izquierda la hora (13/18 800) y una línea vertical de 2 dp (`line`). En la línea, un punto por aviso:

| Estado | Punto | Contenido |
| --- | --- | --- |
| **Hecho** | Relleno `sage` con un tilde blanco | Ícono en un círculo `sage-soft` de 32 dp, título 15/20 700 en `ink-muted` tachado y «Listo» a la derecha. Hora en `ink-muted` |
| **Se pasó** (ya pasó la hora y no se tocó «Listo») | Hueco, borde `honey` | Tarjeta `paper` con borde punteado `honey`, radio 18. Ícono en `honey-soft`, título y «Se te pasó. ¿Qué hacemos?» en `ink-muted`. Botones: «Listo» (principal), «Hoy, HH:00» (la próxima hora en punto, al menos 30 min después de ahora) y «Mañana» (misma hora, mañana) |
| **Ahora** | Va entre lo pasado y lo que viene | Cabecita de la mascota (36 dp, círculo `blush-soft` con borde `blush`) sobre la línea y la pastilla «Ahora · 14:52» en `blush` con texto `ink`. Se actualiza cada minuto |
| **Próximo** (el primero sin hacer después de ahora) | Relleno `blush` con aro | Tarjeta `surface-raised`, borde de 1,5 dp en `blush`, `shadow-soft`. Ícono de 40 dp, título 16/21 800 y la pastilla de cuenta regresiva «En 1 h 8 min» (`blush-soft`, texto `cocoa`), más la repetición si tiene. A la derecha, un botón redondo de 44 dp con borde `cocoa` y tilde, que marca «Listo» |
| **Más tarde** | Hueco, borde gris claro | Ícono de 32 dp, título 15/20 800 en `ink` y la repetición debajo si tiene («Todos los días» con el ícono de repetir) |

- **Lo que viene va en texto oscuro** (`ink`). El gris queda solo para lo hecho.
- **Cuenta regresiva:** «En 25 min», «En 1 h 8 min», «En 3 h». Solo en el próximo aviso, nunca en todos.
- **Al marcar «Listo»** (desde el botón o desde «Se te pasó»): el aviso pasa a hecho, sobre la mascota de la escena sale la pastilla «+1» con corazón y algunos corazones (los mismos del camino, ≈1,5 s, sin pastilla si se llegó al tope del día), y el próximo aviso pasa a ser el destacado. Cuenta para los corazones igual que el «Listo» del papelito.
- **El texto de la escena** se actualiza: «Quedan 3 cosas para hoy», «Queda 1 cosa para hoy» o «Nada pendiente por hoy».
- **«Ya avisados hoy (N)», plegado,** deja de existir: lo hecho queda en su lugar en la línea.
- **Sin rojo** en nada: lo que se pasó se ve en miel, sin culpa.

## Ícono por aviso

- Cada aviso lleva un ícono de línea (stroke 2, 24 dp de dibujo) en un círculo de color suave. Se elige solo por palabras del título, sin conexión a internet. Arrancá con una tabla chica, en español e inglés:
  - teléfono: llamar, llamada, call;
  - basura: basura, residuos, trash;
  - pastilla: pastilla, remedio, medicamento, pill;
  - agua: agua, tomar agua, water;
  - plantas: regar, planta, plant;
  - torta: cumple, cumpleaños, birthday;
  - lamparita: luz, pagar, factura, bill;
  - balanza: mediación, audiencia, juzgado, abogado;
  - huevo: huevo;
  - carrito: comprar, súper, supermercado, shop;
  - reunión: reunión, meeting;
  - **sin coincidencia:** la huellita de la mascota.
- **Color del círculo** según el ícono: `blush-soft` (personas y afecto), `sage-soft` (casa y rutina), `honey-soft` (pagos y cosas puntuales).
- Los avisos que vienen del calendario de Google usan el ícono de calendario.
- Que se pueda cambiar a mano queda para más adelante; ahora no hace falta.

## Accesibilidad

- Cada fila se lee completa: «16:00, Llamar a mamá, próximo, en 1 hora 8 minutos» y «13:00, Mediación Ferretti, se pasó».
- El botón redondo se anuncia como «Marcar Llamar a mamá como listo».
- Área táctil de 48 dp en todos los botones.

Cuando esté, dejá las pruebas en `PRUEBAS.md` y avisá en `para-cowork/`, como siempre.
