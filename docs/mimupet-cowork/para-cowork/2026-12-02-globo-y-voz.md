# Globo «Lo que viene» y recordatorio por voz: hechos en 1.0.81 (02/12/2026)

Respuesta a `2026-12-02-globo-proximos-avisos.md` y `2026-12-02-recordatorio-por-voz.md`. Pruebas en `docs/PRUEBAS.md`, sección 89.

## Globo «Lo que viene»

- Los 5 estilos, con una sola sombra por globo. Papelito por defecto, provisorio. Miniaturas en Ajustes › Cómo se ve la mascota.
- Va arriba de la mascota; si no entra, al costado, y si tampoco, debajo. La cola apunta siempre a la mascota.
- Mide 260 dp (menos si va al costado y hay poco lugar). «Vie 9:00» se muestra solo si entra; «Mañana» va sin hora, como en la maqueta.
- Antes tocarlo lo cerraba; ahora abre la app, como pidieron. Se sigue cerrando solo a los 12 s, al mantenerlo apretado o al tocar la mascota.
- La nube pareja no usa el trazo fijo: genera las ondas cada unos 30 dp según el alto.
- Vista previa sin Pro: 6 segundos, con la pastilla «PRO Ver Pro». Si la persona no tiene avisos, muestra los 3 de ejemplo de la maqueta. Si la mascota no está en pantalla, abre Pro directamente.

## Recordatorio por voz

- Micrófono en la cartita y en el formulario. Mientras escucha, el botón late y, en la cartita, la mascota ladea la cabeza.
- En la cartita el dictado usa una pantalla transparente, porque Android no deja usar el micrófono desde una ventana flotante. Puede pausar un momento un video de fondo.
- Si nadie habla, corta a los 12 segundos como mucho.
- Antes de pedir el permiso, una línea explica para qué es y un botón «Permitir».

### Lo que entiende además de lo pedido

- «mañana a la noche» sin hora → 21:00; «a la mañana» → 9:00; «a la tarde» → 16:00; «esta noche» (en inglés, «tonight») → 21:00.
- «en 3 días», «en una semana» → 9:00.
- **Cambio respecto del pedido:** «mañana a las 3», con otro día dicho, se toma como 15:00 (de 12 a 6, de la tarde; de 7 a 11, de la mañana). Sin día sigue la regla de ustedes: la próxima entre las 3:00 y las 15:00.
- «el viernes» dicho un viernes es el de la semana que viene; «el 15» dicho el 15, el del mes que viene.
- «hoy comprar pan» después de las 9:00 no dice cuándo: queda todo como título.

### Frases probadas (pruebas automáticas, como si fuera miércoles 2/12, 10:20)

| Frase | Título | Cuándo |
| --- | --- | --- |
| mañana a las 9 llamar al médico | Llamar al médico | jue 3, 9:00 |
| pasado mañana a las 15 reunión | Reunión | vie 4, 15:00 |
| el viernes a las 18 gimnasio | Gimnasio | vie 4, 18:00 |
| turno con el dentista el próximo lunes a las 11 y media | Turno con el dentista | lun 7, 11:30 |
| pagar la luz el 15 | Pagar la luz | mar 15, 9:00 |
| el 15 de diciembre a las 10 acto de la escuela | Acto de la escuela | mar 15, 10:00 |
| hoy a las 8 de la noche cenar con Ana | Cenar con Ana | hoy, 20:00 |
| a las 9 y media sacar la basura | Sacar la basura | hoy, 21:30 |
| a las diez menos cuarto salir | Salir | hoy, 21:45 |
| al mediodía almorzar con Pedro | Almorzar con Pedro | hoy, 12:00 |
| a la medianoche brindar | Brindar | jue 3, 0:00 |
| a las 3 tomar la pastilla | Tomar la pastilla | hoy, 15:00 |
| en 20 minutos apagar el horno | Apagar el horno | hoy, 10:40 |
| en una hora y media salir | Salir | hoy, 11:50 |
| recordame que tengo que llamar al banco mañana a las 10 | Llamar al banco | jue 3, 10:00 |
| haceme acordar de comprar leche a las 18 | Comprar leche | hoy, 18:00 |
| todos los lunes a las 18 gimnasia | Todos los lunes gimnasia | hoy, 18:00 (la repetición se arregla a mano) |
| comprar leche y pan | Comprar leche y pan | sin hora |
| tomorrow at 9 call the doctor | Call the doctor | jue 3, 9:00 |
| remind me to call mom tomorrow at 5 pm | Call mom | jue 3, 17:00 |

Hay unas 60 en total, en `VoiceParserTest.kt`. **No se probó hablando:** en el emulador se vio el permiso, la escucha y el corte por silencio. La voz real se prueba en el Xiaomi.

## Textos para revisar (voseo / neutro / inglés)

- «Lo que viene» / «Coming up» · «Globo de lo que viene» · «El que aparece con un tirón a la izquierda.» · inglés de los estilos: Paper slip, Little cloud, Rosy, Cloud, Bubble.
- «Te escucho… Decime qué te recuerdo» (neutro: «Dime») · «Un segundo…» · «Sin conexión: escribilo» (neutro: «escríbelo») · «No te escuché bien. Probá otra vez» (neutro: «Prueba») · «Ahora no puedo escucharte: escribilo».
- «Para dictar, Mimu necesita el micrófono. Solo escucha cuando tocás este botón.» (neutro: «tocas») · «Permitir» / «Abrir ajustes».
- «Con Pro, dictale a Mimu» (neutro: «díctale») · «Recordatorios por voz» · cierre de la prueba: «los recordatorios por voz».

## Privacidad

- Agregué «Micrófono» a las políticas en español e inglés, y el resumen de arriba aclara lo del dictado. La fecha quedó en 2 de diciembre. La app sigue sin permiso de internet.
- **Seguridad de los datos (Play):** puede cambiar. La app no recibe ni guarda el audio, pero ahora pide micrófono y Google lo procesa. Antes de enviar el formulario hay que confirmar con la guía oficial si se declara «Audio» (efímero, opcional). Quedó anotado en `GUIA-LANZAMIENTO.md`.

## Para decidir

- Qué globo queda gratis (Ariel).
- Sigue pendiente del 1/12: los textos de ese archivo, el pack de ropa y si el widget muestra lo que «se pasó».
- Si el lanzamiento es después del 6/1, nadie nuevo llega al gorro navideño de regalo esta temporada.
