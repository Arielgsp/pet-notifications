# Gestos nuevos: esconderse en el borde y silenciar hacia arriba (1.0.89)

Fecha: 12/12/2026. Pedido de Ariel. Ya está hecho en la versión 1.0.89 (rama `modelos-2-5d`, falta probar en el Xiaomi).

## Qué cambió

- **Tirón a la derecha → la mascota se esconde en el borde derecho 20 minutos (Pro).** Asoma la cabeza, un poco inclinada y mirando hacia adentro, y se agarra del borde con las dos manitos. El cuerpo queda escondido. Sin Pro sale el cartel «Esconderme en el borde es de Pro».
  - Si llega un aviso, sale a su lugar, avisa como siempre y después vuelve al borde.
  - Vuelve antes de tiempo si se la toca, si se la arrastra, o si se abre la app.
  - La idea de Ariel: que la gente la vea y la esconda solo en momentos puntuales, por eso dura poco.
- **Tirón hacia arriba → avisos en silencio** (antes era a la derecha). Otro tirón hacia arriba los vuelve a activar.
- **La pausa de 1 hora ya no tiene gesto.** Sigue en la notificación fija de la mascota y en Ajustes.

La pose está hecha con el modelo 2,5D de las mascotas, así que sale para las 7 y con lo que tengan puesto en la cabeza. El pollito, que no tiene cabeza aparte, se asoma entero y más chico. Prototipo: `docs/prototipos/asomarse.html`. Captura del emulador: `docs/prototipos/escondida-emulador.png`.

## Textos que ya cambié en la app

- Tutorial: arriba «Te aviso sin sonido (otro tirón y vuelve)», derecha «Me escondo en el borde un ratito».
- Consejos: «Si me tiras a la derecha, me escondo en el borde un ratito.» y «Con un tirón hacia arriba te aviso sin hacer ruido.»
- Cartel al esconderse: «Me escondo en el borde 20 minutos. Tócame y vuelvo.»
- Lista de Pro: se suma «esconderse en el borde».

## Para revisar

- **Videos y textos de redes** que muestren el tirón hacia arriba como «me escondo una hora» o el de la derecha como silencio: ya no coinciden.
- **Tu pedido del 09/12** («la mascota aparece solo cuando avisa»): esto se le parece, pero por 20 minutos. Si más adelante se hace el modo permanente, podría usar esta misma pose de asomarse.
- Si querés otra duración u otro texto para el cartel, decímelo.
