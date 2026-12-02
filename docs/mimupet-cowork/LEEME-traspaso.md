# MimuPet — estado del proyecto (al 02/12/2026)

Este archivo reemplaza al traspaso del 05/11. Lo vigente está acá. Si algo de otro documento lo contradice, manda este archivo o el pedido más nuevo de `para-code/`.

## Decisiones vigentes

- **Nombre:** MimuPet. App Android: una mascota flota sobre el celular y entrega recordatorios y eventos.
- **Modelo:** gratis + **Pro de pago único** (no suscripción), con prueba de 7 días. USD 2,49 de lanzamiento y USD 3,99 de base, con precios por región.
- **Lanzamiento** (pasado a enero de 2027, sin fecha fija): **un solo producto a la venta, Pro.**
  - Pro: «Mimu no te deja olvidar» (insistencia), Google Calendar, widget, repeticiones avanzadas, las 7 mascotas (perro, gato, conejo, pato, cerdito, pollito y vaca), globo Caramelo, estilos del globo de lo que viene (4 de 5), tamaño y transparencia, voz y No molestar. No se le saca nada a lo gratis (pedido del 20/11). La ropa nueva sigue como pack aparte para más adelante: se decide después de ver cómo funciona la app.
  - Fechas: no se decide nada atado a una fecha hasta saber cuándo sale.
  - Gratis: 1 mascota, avisos completos, recordatorio rápido, camino, Nubecita, frases, modo fantasma.
  - Escondidos para actualizaciones: packs de pelajes, accesorios de temporada (calabacita, casco de calabaza), pack de animales nuevos.
  - Sacado: «Adelantar todo el camino».
  - Navidad: gorro navideño de regalo para todos del 1/12 al 6/1.
- **Pack de animales nuevos** (león, mono, rana y búho): **sorpresa**. Se vende aparte de Pro, sin regalo para quien ya tiene Pro; la prueba de Pro lo incluye cuando salga. Hasta entonces no se muestra, no se nombra y no hay siluetas en la app, la web, la tienda, la prensa ni los videos.
- **Aviso:** globo con la onomatopeya (Nubecita gratis o Caramelo Pro) → papelito al costado de la mascota, sin manito, con la esquina doblada → al tocarlo, cartita debajo de la mascota, que se asoma por arriba, con «Listo» y «Más tarde» (1.0.69).
- **Saludo de buenos días:** el mismo papelito, al costado de la cara de la mascota: «¡Buen día!» y lo de hoy (1.0.72).
- **Recordatorio rápido** (tirón hacia abajo): cartita de papel con «¿Qué te recuerdo?», 10 min · 30 min · 1 hora · Mañana 9:00 · calendario y «Anotado». Va pegada a la mascota; si la mascota está en la mitad de abajo, suben juntas arriba del teclado (1.0.72–1.0.73). En «Elegir día y hora», la hora y los minutos se eligen con flechitas (1.0.74).
- **Camino:** 8 premios a 3, 10, 22, 40, 65, 95, 135 y 180 corazones (pañuelo, dar la patita, camita, pelotita, bailar, gorrito, chapita, corona). Sin niveles a la vista. Corazones por «Listo» (tope 10), primer «Listo» del día, mimo y saludo diario. La pelotita, en la mascota flotante, aparece solo cuando juega (1.0.70).
- **Gestos:** 1 toque salta con corazones; 2 toques, vuelta de 360° (intercalada con la patita cuando la aprendió); 3 toques libre; mantener apretada abre la app; tirón hacia abajo, recordatorio rápido.
- **Idioma:** español neutro con tuteo por defecto; voseo solo en Argentina y Uruguay. «Cerdito» en neutro, «chancho» en Argentina y Uruguay. Tienda, prensa y videos en neutro.
- **Ícono:** el perrito contento con borde blanco sobre fondo rosa, con corazones (1.0.75). Es también la foto de perfil de las redes. Falta ver en el Xiaomi si aparece un aro claro alrededor, como en el emulador.
- **Mail de contacto propuesto:** hola@mimupet.com (falta comprar el dominio).

## Dónde está cada cosa

- **Design System:** https://claude.ai/artifact/E13qkSQK22UezSXtJgWZ6o (puesto al día el 07/11).
- **Lienzo con las maquetas** (recordatorio rápido, aviso, saludo, camino, vestimenta y la propuesta de lista de avisos): https://claude.ai/artifact/6AadjKE3sDNdirdK4QVHo7
- **Textos de tienda y frases:** https://claude.ai/artifact/XhKHMSp3EqBsNwnSRy3GdB
- **Prensa y creadores:** https://claude.ai/artifact/8wQJouXX67tVRJBbiJnfMG
- **Plan de videos cortos:** https://claude.ai/artifact/A5ZHnUtxiV83JfepmqT8RN
- **Informe de Code 1.0.33** (histórico, no se actualiza): https://claude.ai/artifact/MYz4g22hYn33Aj9Z2AdMmc
- **Pedidos a Code:** `para-code/` (ver su LEEME). **Respuestas de Code:** `para-cowork/`.

## Pendientes

- [ ] **Cowork:** rehacer `redes/mimupet-video2-ronda-7.mp4` sin las siluetas de las mascotas que vienen. `redes/mimupet-teaser-leon.mp4` queda guardado hasta que salga el pack.
- [ ] **Cowork:** pasarle a Code las escenas del video del emulador para las capturas de la tienda.
- [x] **Code:** globo de próximos avisos con 5 estilos y recordatorio por voz: hechos en 1.0.81 (ver `para-cowork/2026-12-02-globo-y-voz.md`, con dudas y textos para revisar).
- [x] **Code:** Pro con más motivos para pagar: hecho en 1.0.80 (ver `para-cowork/2026-12-01-pro-con-mas-motivos.md`, con textos para revisar).
- [x] **Code:** lista de avisos como línea del día y semanas siguientes: hecho en 1.0.77 y 1.0.78.
- [ ] **Ariel:**
  - comprar mimupet.com y configurar hola@mimupet.com;
  - clave de subida y política de privacidad publicada;
  - prueba cerrada con 12 testers;
  - capturas reales de la app;
  - registrar MimuPet en el INPI (clase 9); ojo, hay una tienda «Mimupet» en Mercado Libre Chile;
  - revisión del inglés por un nativo;
  - cargar en Play Console el producto Pro con sus precios por región.
