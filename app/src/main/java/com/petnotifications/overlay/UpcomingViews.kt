package com.petnotifications.overlay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petnotifications.R
import com.petnotifications.UpcomingStyle
import com.petnotifications.ui.Nunito
import com.petnotifications.ui.ProTag
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Ancho del globo (sin el lugar para la sombra) y margen alrededor, donde entran la sombra y los corazoncitos. */
private val CARD_WIDTH = 260.dp
private val EDGE = 12.dp

/** Lugar para la cola entre el globo y la mascota: las dos burbujitas o el pico. */
private fun tailRoom(style: UpcomingStyle) = when (style) {
    UpcomingStyle.PAPER -> 0.dp
    UpcomingStyle.ROSE -> 16.dp
    else -> 38.dp
}

/**
 * Globo «Lo que viene» (tirón a la izquierda), pedido de Cowork del 02/12: 5 estilos con el mismo
 * contenido, hasta 3 avisos. Va arriba de la mascota; si no entra, al costado ([side]) o debajo ([below]),
 * con la cola hacia ella. Con la mascota a la izquierda, la cola y la esquina doblada se espejan.
 * Tocarlo abre la app; en la vista previa de un estilo de Pro, abre Pro.
 */
@Composable
fun UpcomingBubble(
    phase: FxPhase.Upcoming,
    side: Int,
    anchorY: Float,
    anchorX: Float,
    below: Boolean,
    actions: BubbleActions,
    modifier: Modifier = Modifier,
) {
    val appear = remember(phase.id) { Animatable(0f) }
    LaunchedEffect(phase.id) { appear.animateTo(1f, tween(300, easing = FastOutSlowInEasing)) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val edge = with(density) { EDGE.toPx() }
        val tail = tailRoom(phase.style)
        val sideTail = if (side != 0) tail else 0.dp
        val card = minOf(CARD_WIDTH, maxWidth - EDGE * 2 - sideTail)
        val room = constraints.maxWidth
        val total = with(density) { (card + EDGE * 2 + sideTail).toPx() }
        val x = when {
            side > 0 -> 0f
            side < 0 -> room - total
            else -> (anchorX - total / 2f).coerceIn(0f, (room - total).coerceAtLeast(0f))
        }
        // La mascota a la izquierda del globo: se espeja.
        val mirrored = if (side != 0) side > 0 else anchorX < x + total / 2f - 1f
        Box(
            modifier
                .offset { IntOffset(x.roundToInt(), 0) }
                .graphicsLayer {
                    alpha = appear.value
                    translationX = (appear.value - 1f) * side * 12.dp.toPx()
                    if (side == 0) translationY = (1f - appear.value) * (if (below) -12.dp.toPx() else 12.dp.toPx())
                }
                .padding(
                    start = EDGE + if (side > 0) sideTail else 0.dp,
                    end = EDGE + if (side < 0) sideTail else 0.dp,
                    top = EDGE + if (side == 0 && below) tail else 0.dp,
                    bottom = EDGE + if (side == 0 && !below) tail else 0.dp,
                ),
        ) {
            UpcomingCard(
                phase.items, phase.style, mirrored,
                tail = Tail(side, below, if (side != 0) anchorY - edge else anchorX - x - edge),
                preview = phase.preview,
                modifier = Modifier
                    .width(card)
                    .pointerInput(phase.id) {
                        detectTapGestures(onTap = { actions.onTap() }, onLongPress = { actions.onLongPress() })
                    },
            )
        }
    }
}

/** Hacia dónde va la cola: [side] y [below] como en [OverlayState]; [at] es la mascota, en px desde el borde del globo. */
private class Tail(val side: Int, val below: Boolean, val at: Float)

/** Miniatura para Ajustes: el mismo globo, achicado, con avisos de ejemplo. */
@Composable
fun UpcomingThumb(style: UpcomingStyle, modifier: Modifier = Modifier, scale: Float = 0.46f) {
    val density = LocalDensity.current
    val items = sampleUpcoming(
        listOf(R.string.upcoming_sample_1, R.string.upcoming_sample_2, R.string.upcoming_sample_3).map { stringResource(it) },
    )
    // Escala fija (sin el tamaño de letra del celular): es un dibujo, no texto para leer.
    CompositionLocalProvider(LocalDensity provides Density(density.density * scale, 1f)) {
        Box(modifier.padding(start = EDGE, end = EDGE, top = EDGE, bottom = EDGE + tailRoom(style))) {
            val at = with(LocalDensity.current) { (CARD_WIDTH * 0.7f).toPx() }
            UpcomingCard(items, style, mirrored = false, tail = Tail(0, false, at), preview = false, modifier = Modifier.width(CARD_WIDTH))
        }
    }
}

/** Avisos de ejemplo, para las miniaturas y para la vista previa de quien no tiene avisos. */
internal fun sampleUpcoming(titles: List<String>): List<UpcomingItem> {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    fun at(day: LocalDate, h: Int) = day.atTime(h, 0).atZone(zone).toInstant().toEpochMilli()
    return listOf(at(today, 11), at(today, 16), at(today.plusDays(1), 9)).zip(titles) { t, title -> UpcomingItem(t, title, false) }
}

/** "11:00" si es hoy; si no, "Mañana" o el día corto, con la hora si entra ("Vie 9:00"). */
@Composable
private fun whenLabel(millis: Long): String {
    val locale = LocalConfiguration.current.locales[0]
    val t = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDateTime()
    val today = LocalDate.now()
    val time = t.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
    if (t.toLocalDate() == today) return time
    val day = if (t.toLocalDate() == today.plusDays(1)) stringResource(R.string.tomorrow)
    else t.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, locale).trimEnd('.').replaceFirstChar { it.titlecase(locale) }
    return "$day $time".takeIf { it.length <= 9 } ?: day
}

@Composable
private fun UpcomingCard(
    items: List<UpcomingItem>,
    style: UpcomingStyle,
    mirrored: Boolean,
    tail: Tail,
    preview: Boolean,
    modifier: Modifier,
) {
    val hearts = if (style == UpcomingStyle.ROSE) {
        rememberInfiniteTransition(label = "hearts")
            .animateFloat(0f, 1f, infiniteRepeatable(tween(3_600, easing = LinearEasing), RepeatMode.Restart), label = "h")
    } else null
    val pad = when (style) {
        UpcomingStyle.PAPER -> PaddingValues(start = if (mirrored) 16.dp else 26.dp, end = if (mirrored) 26.dp else 16.dp, top = 14.dp, bottom = 12.dp)
        // Arriba, lugar para los bultos de la nube (asoman 26 dp).
        UpcomingStyle.CLOUD -> PaddingValues(start = 20.dp, end = 20.dp, top = (26 + 16).dp, bottom = 18.dp)
        UpcomingStyle.ROSE -> PaddingValues(14.dp)
        UpcomingStyle.EVEN_CLOUD, UpcomingStyle.BUBBLE -> PaddingValues(horizontal = 26.dp, vertical = 22.dp)
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .graphicsLayer { if (style == UpcomingStyle.PAPER) rotationZ = if (mirrored) 2f else -2f }
            .drawWithContent {
                drawBody(style, tail, mirrored)
                drawContent()
                if (style == UpcomingStyle.PAPER) drawFold(22.dp.toPx(), mirrored)
                hearts?.let { drawHearts(it.value) }
            }
            .padding(pad),
    ) {
        Title(style)
        if (items.isEmpty()) {
            Text(
                stringResource(R.string.upcoming_empty), fontFamily = Nunito, fontSize = 13.sp, lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold, color = InkMuted,
                textAlign = if (style == UpcomingStyle.PAPER || style == UpcomingStyle.ROSE) TextAlign.Start else TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        items.forEach { ItemRow(it, style) }
        if (preview) {
            // Vista previa de un estilo de Pro: todo el globo abre Pro; la pastilla lo dice.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .background(Cocoa, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 5.dp),
            ) {
                ProTag(Modifier.padding(end = 8.dp))
                Text(stringResource(R.string.see_pro), fontFamily = Nunito, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold, color = SurfaceRaised)
            }
        }
    }
}

@Composable
private fun Title(style: UpcomingStyle) {
    val text = TextStyle(fontFamily = Nunito, color = Cocoa)
    when (style) {
        UpcomingStyle.PAPER -> Row(verticalAlignment = Alignment.CenterVertically) {
            Canvas(Modifier.size(14.dp)) { drawIcon(PawPath, Cocoa) }
            Text(
                stringResource(R.string.upcoming_title), style = text, fontSize = 12.sp, lineHeight = 16.sp,
                fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 6.dp),
            )
        }
        UpcomingStyle.ROSE -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
            Canvas(Modifier.size(16.dp)) { drawIcon(HeartPath, Blush) }
            Text(
                stringResource(R.string.upcoming_title), style = text, fontSize = 15.sp, lineHeight = 20.sp,
                fontWeight = FontWeight.Black, modifier = Modifier.padding(start = 6.dp),
            )
        }
        else -> Text(
            stringResource(R.string.upcoming_title), style = text, fontSize = 15.sp, lineHeight = 20.sp,
            fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ItemRow(item: UpcomingItem, style: UpcomingStyle) {
    val whenText = whenLabel(item.at)
    val text = TextStyle(fontFamily = Nunito)

    @Composable
    fun Name(modifier: Modifier) = Text(
        item.title, style = text, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.ExtraBold, color = Ink,
        maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier,
    )

    @Composable
    fun When(modifier: Modifier) = Text(
        whenText, style = text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, color = InkMuted,
        maxLines = 1, modifier = modifier,
    )
    when (style) {
        UpcomingStyle.PAPER -> Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val y = size.height - 0.5.dp.toPx()
                    drawLine(
                        Line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                    )
                }
                .padding(bottom = 6.dp),
        ) {
            When(Modifier.widthIn(min = 64.dp))
            Name(Modifier.padding(start = 10.dp).weight(1f))
        }
        UpcomingStyle.ROSE -> Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceRaised, RoundedCornerShape(50))
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Name(Modifier.weight(1f))
            When(Modifier.padding(start = 10.dp))
        }
        else -> Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                whenText, style = text, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Black, color = Cocoa, maxLines = 1,
                modifier = Modifier.background(BlushSoft, RoundedCornerShape(50)).padding(horizontal = 9.dp, vertical = 4.dp),
            )
            Name(Modifier.padding(start = 10.dp).weight(1f))
        }
    }
}

// ---------------------------------------------------------------- formas

/** El cuerpo del globo con su cola, en una sola forma, con una sola sombra difusa. */
private fun DrawScope.drawBody(style: UpcomingStyle, tail: Tail, mirrored: Boolean) {
    val u = 1.dp.toPx()
    val fill = when (style) {
        UpcomingStyle.PAPER -> Paper
        UpcomingStyle.ROSE -> BlushSoft
        else -> SurfaceRaised
    }
    val body = when (style) {
        UpcomingStyle.PAPER -> foldedPaper(22 * u, 18 * u, mirrored)
        UpcomingStyle.CLOUD -> cloud(u)
        UpcomingStyle.ROSE -> round(Rect(0f, 0f, size.width, size.height), 28 * u)
        UpcomingStyle.EVEN_CLOUD -> evenCloud(u)
        UpcomingStyle.BUBBLE -> round(Rect(0f, 0f, size.width, size.height), 36 * u)
    }
    val whole = when (style) {
        UpcomingStyle.PAPER -> body
        UpcomingStyle.ROSE -> union(body, beak(tail, u))
        else -> union(body, dots(tail, mirrored, u))
    }
    drawIntoCanvas {
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = fill.toArgb()
            setShadowLayer(7 * u, 0f, 3 * u, Ink.copy(alpha = 0.28f).toArgb())
        }
        it.nativeCanvas.drawPath(whole.asAndroidPath(), paint)
    }
    if (style == UpcomingStyle.ROSE) drawPath(whole, Blush, style = Stroke(2.5f * u, join = StrokeJoin.Round))
}

private fun union(a: Path, b: Path) = Path().apply { op(a, b, PathOperation.Union) }

private fun round(r: Rect, radius: Float) = Path().apply {
    addRoundRect(RoundRect(r, CornerRadius(minOf(radius, r.height / 2, r.width / 2))))
}

private fun circle(cx: Float, cy: Float, r: Float) = Path().apply { addOval(Rect(Offset(cx, cy), r)) }

private fun DrawScope.foldedPaper(fold: Float, r: Float, mirrored: Boolean): Path {
    val w = size.width
    val h = size.height
    fun x(v: Float) = if (mirrored) w - v else v
    return Path().apply {
        moveTo(x(fold), 0f)
        lineTo(x(w - r), 0f)
        quadraticTo(x(w), 0f, x(w), r)
        lineTo(x(w), h - r)
        quadraticTo(x(w), h, x(w - r), h)
        lineTo(x(r), h)
        quadraticTo(x(0f), h, x(0f), h - r)
        lineTo(x(0f), fold)
        close()
    }
}

/** B · Nubecita: el globo y 3 bultos arriba en el centro (círculos de 64, 84 y 64 dp). */
private fun DrawScope.cloud(u: Float): Path {
    val top = 26 * u
    val shift = (size.width - 258 * u) / 2 // los bultos van de 34 a 224: centro en 129
    var p = round(Rect(0f, top, size.width, size.height), 40 * u)
    listOf(Triple(34f, -16f, 64f), Triple(88f, -26f, 84f), Triple(160f, -12f, 64f)).forEach { (l, t, d) ->
        p = union(p, circle(shift + (l + d / 2) * u, top + (t + d / 2) * u, d / 2 * u))
    }
    return p
}

/** B1 · Nube pareja: ondas de unos 30 dp, curvas suaves de poca altura, iguales en todo el contorno. */
private fun DrawScope.evenCloud(u: Float): Path {
    val inset = 4 * u
    val base = round(Rect(inset, inset, size.width - inset, size.height - inset), 34 * u)
    val m = PathMeasure().apply { setPath(base, true) }
    val n = (m.length / (30 * u)).roundToInt().coerceAtLeast(8)
    val pts = List(n) { m.getPosition(m.length * it / n) }
    // El sentido del contorno dice cuál es el lado de afuera.
    var area = 0f
    pts.forEachIndexed { i, a ->
        val b = pts[(i + 1) % n]
        area += a.x * b.y - b.x * a.y
    }
    val bulge = 7 * u * if (area > 0) 1f else -1f
    return Path().apply {
        moveTo(pts[0].x, pts[0].y)
        pts.forEachIndexed { i, a ->
            val b = pts[(i + 1) % n]
            val dx = b.x - a.x
            val dy = b.y - a.y
            val len = hypot(dx, dy).coerceAtLeast(1f)
            quadraticTo((a.x + b.x) / 2 + dy / len * bulge, (a.y + b.y) / 2 - dx / len * bulge, b.x, b.y)
        }
        close()
    }
}

/** Dos burbujitas que bajan hacia la cabeza (18 y 10 dp). */
private fun DrawScope.dots(tail: Tail, mirrored: Boolean, u: Float): Path {
    val lean = if (mirrored) -1f else 1f
    return if (tail.side != 0) {
        val edge = if (tail.side > 0) 0f else size.width
        val y = tail.at.coerceIn(30 * u, (size.height - 30 * u).coerceAtLeast(30 * u))
        union(circle(edge - tail.side * 14 * u, y, 9 * u), circle(edge - tail.side * 32 * u, y + 4 * u, 5 * u))
    } else {
        val x = tail.at.coerceIn(40 * u, (size.width - 40 * u).coerceAtLeast(40 * u))
        val edge = if (tail.below) 0f else size.height
        val dir = if (tail.below) -1f else 1f
        union(circle(x - lean * 5 * u, edge + dir * 14 * u, 9 * u), circle(x + lean * 6 * u, edge + dir * 32 * u, 5 * u))
    }
}

/** Pico redondeado, con su base metida en el globo. */
private fun DrawScope.beak(tail: Tail, u: Float): Path {
    val inside = 4 * u
    return if (tail.side != 0) {
        val edge = if (tail.side > 0) 0f else size.width
        val dir = -tail.side.toFloat()
        val y = tail.at.coerceIn(44 * u, (size.height - 44 * u).coerceAtLeast(44 * u))
        Path().apply {
            moveTo(edge - dir * inside, y - 16 * u)
            lineTo(edge, y - 16 * u)
            quadraticTo(edge + dir * 4 * u, y - 2 * u, edge + dir * 15 * u, y)
            quadraticTo(edge + dir * 4 * u, y + 2 * u, edge, y + 16 * u)
            lineTo(edge - dir * inside, y + 16 * u)
            close()
        }
    } else {
        val edge = if (tail.below) 0f else size.height
        val dir = if (tail.below) -1f else 1f
        val x = tail.at.coerceIn(44 * u, (size.width - 44 * u).coerceAtLeast(44 * u))
        Path().apply {
            moveTo(x - 16 * u, edge - dir * inside)
            lineTo(x - 16 * u, edge)
            quadraticTo(x - 2 * u, edge + dir * 4 * u, x, edge + dir * 15 * u)
            quadraticTo(x + 2 * u, edge + dir * 4 * u, x + 16 * u, edge)
            lineTo(x + 16 * u, edge - dir * inside)
            close()
        }
    }
}

// Íconos en un lienzo de 24 × 24.
private val HeartPath by lazy { PathParser().parsePathString("M12 20s-7-4.4-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.6-7 10-7 10z").toPath() }
private val PawPath by lazy {
    PathParser().parsePathString(
        "M9.2 9a2.2 2.2 0 1 1-4.4 0a2.2 2.2 0 1 1 4.4 0zM14.2 6.5a2.2 2.2 0 1 1-4.4 0a2.2 2.2 0 1 1 4.4 0zM19.2 9a2.2 2.2 0 1 1-4.4 0a2.2 2.2 0 1 1 4.4 0z" +
            "M12 11.5c3 0 5.5 2.6 5.5 5 0 1.8-1.6 2.5-3 2.5-1 0-1.6-.5-2.5-.5s-1.5.5-2.5.5c-1.4 0-3-.7-3-2.5 0-2.4 2.5-5 5.5-5z",
    ).toPath()
}

private fun DrawScope.drawIcon(p: Path, color: Color) {
    val k = size.width / 24f
    scale(k, k, pivot = Offset.Zero) { drawPath(p, color) }
}

/** 3 corazoncitos alrededor del globo rosita, que aparecen y se desvanecen (cada uno a su tiempo). */
private fun DrawScope.drawHearts(t: Float) {
    val u = 1.dp.toPx()
    listOf(
        Triple(Offset(-3 * u, 2 * u), 15f, 0f),
        Triple(Offset(size.width + 2 * u, 20 * u), 13f, 0.33f),
        Triple(Offset(size.width - 8 * u, size.height - 2 * u), 11f, 0.66f),
    ).forEach { (c, s, phase) ->
        val p = (t + phase) % 1f
        val shown = kotlin.math.sin(p * Math.PI).toFloat()
        val k = s * u / 24f
        translate(c.x - 12 * k, c.y - 12 * k - p * 4 * u) {
            scale(k, k, pivot = Offset.Zero) { drawPath(HeartPath, Blush, alpha = shown) }
        }
    }
}
