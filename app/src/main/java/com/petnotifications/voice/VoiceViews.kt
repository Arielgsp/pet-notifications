package com.petnotifications.voice

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petnotifications.R
import com.petnotifications.ui.Nunito
import com.petnotifications.ui.Pet
import com.petnotifications.ui.ProTag

/** Botón del micrófono: late suave mientras escucha; sin Pro, con un PRO chiquito. */
@Composable
fun MicButton(state: VoiceState, isPro: Boolean, onTap: () -> Unit) {
    val c = Pet.colors
    val label = stringResource(if (state.active) R.string.voice_stop else R.string.voice_start)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onTap)
            .semantics { contentDescription = label },
    ) {
        if (state.active) Pulse(c.blush)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(34.dp).background(if (state.active) c.blush else c.blushSoft, CircleShape),
        ) {
            Icon(Icons.Outlined.Mic, contentDescription = null, tint = if (state.active) c.surfaceRaised else c.cocoa, modifier = Modifier.size(19.dp))
        }
        if (!isPro) {
            ProTag(
                Modifier.align(Alignment.TopEnd).offset(x = 2.dp).graphicsLayer {
                    scaleX = 0.8f
                    scaleY = 0.8f
                },
            )
        }
    }
}

/** El latido: un círculo que crece y se afina (solo se anima mientras escucha). */
@Composable
private fun Pulse(color: Color) {
    val beat by rememberInfiniteTransition(label = "mic")
        .animateFloat(1f, 1.35f, infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "beat")
    Box(
        Modifier
            .size(34.dp)
            .graphicsLayer {
                scaleX = beat
                scaleY = beat
                alpha = 0.45f
            }
            .background(color, CircleShape),
    )
}

/** La línea debajo del campo: un aviso con su botón, o «Te escucho…» mientras dura. */
@Composable
fun VoiceLine(state: VoiceState, onAction: (VoiceNotice) -> Unit) {
    val c = Pet.colors
    val notice = state.notice
    if (notice == null && !state.active) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(notice?.text ?: if (state.phase == VoiceState.Phase.LISTENING) R.string.voice_listening else R.string.voice_starting),
            fontFamily = Nunito, fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold, color = c.inkMuted,
            modifier = Modifier.weight(1f, fill = false),
        )
        val action = notice?.action
        if (action != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(start = 10.dp)
                    .sizeIn(minHeight = 40.dp)
                    .clickable(role = Role.Button) { onAction(notice) },
            ) {
                Text(stringResource(action), fontFamily = Nunito, fontSize = 13.sp, fontWeight = FontWeight.Black, color = c.cocoa)
            }
        }
    }
}
