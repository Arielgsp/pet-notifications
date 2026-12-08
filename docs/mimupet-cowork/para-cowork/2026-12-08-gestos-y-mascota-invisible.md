# Gestos y mascota que desaparecía: 1.0.82 a 1.0.84 (08/12/2026)

Arreglos que pidió Ariel después de probar la 1.0.81 en el Xiaomi. Las tres versiones ya están en `main`. Las pruebas están en `docs/PRUEBAS.md`, secciones 90 y 91.

## 1.0.82: el tirón se decide al soltar

- **Problema:** el tirón hacia abajo (recordatorio rápido) costaba mucho que saliera. Antes de eso, arrastrar a la mascota tenía un salto al empezar.
- **Ahora:** la mascota sigue siempre al dedo, y al soltar se decide qué fue:
  - **Tirón:** movimiento corto y con impulso. Hace la acción y la mascota vuelve sola a su lugar.
  - **Arrastre:** frenar antes de soltar, ir despacio o mantenerla apretada antes de moverla. La mascota queda donde se suelta.
  - **Scroll largo y rápido que empieza sobre ella:** vuelve a su lugar sin hacer nada.

## 1.0.83 y 1.0.84: la mascota desapareció y no volvía

A Ariel se le fue la mascota de la pantalla y no volvió al abrir la app. No estaba en pausa. Encontré dos causas posibles, pero no se sabe cuál fue en el Xiaomi:

- **Dictado interrumpido.** Pasaba al salir de la pantalla mientras se pedía el permiso del micrófono. La cartita quedaba escondida, y la mascota con ella. Estaba en la 1.0.81 y lo reproduje en el emulador. Corregido.
- **Pausa sin querer.** En la 1.0.82, el tirón hacia arriba (pausa de 1 hora) salía demasiado fácil, hasta con un scroll corto. Ahora el tirón hacia arriba y el de la derecha (silenciar) piden la fuerza de antes. El de abajo sigue fácil.
- **Red de seguridad (1.0.84, pedido de Ariel):** abrir la app siempre trae a la mascota prendida. Antes solo la arrancaba si estaba apagada. La pausa por el tirón y «Ocultar mascota» se respetan.

## Texto que cambió en la app

- Con la mascota en pausa, el cartelito de la portada ahora dice «Vuelve a las 01:24 · Mostrar ahora», y tocarlo la trae. No hay textos nuevos: junta dos que ya estaban.

## Decisiones de Ariel

- El tirón hacia arriba sigue pausando por ahora. Mi propuesta era sacarlo, porque la pausa ya está en la notificación y en Ajustes.
- Falta decidir qué globo «Lo que viene» queda gratis.

## Para tener en cuenta

- Si en algún texto o video se muestra el tirón hacia arriba o a la derecha, es un gesto rápido y claro, no un deslizamiento suave.
