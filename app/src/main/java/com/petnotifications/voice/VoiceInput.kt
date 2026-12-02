package com.petnotifications.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.petnotifications.R
import java.time.LocalDateTime

/** Lo que se muestra en una línea debajo del campo, con un botón si hace falta. */
enum class VoiceNotice(@StringRes val text: Int, @StringRes val action: Int? = null) {
    /** Sin Pro. */
    PRO(R.string.voice_pro_line, R.string.see_pro),
    /** Antes de pedir el permiso, para explicar para qué es. */
    ASK_MIC(R.string.voice_need_mic, R.string.allow),
    /** Lo negó: se activa en los ajustes del celular. */
    MIC_DENIED(R.string.voice_need_mic, R.string.voice_open_settings),
    OFFLINE(R.string.voice_offline),
    NOT_HEARD(R.string.voice_not_heard),
    UNAVAILABLE(R.string.voice_unavailable),
}

/** Estado del dictado para la pantalla (Compose). */
class VoiceState {
    enum class Phase { IDLE, STARTING, LISTENING }

    var phase by mutableStateOf(Phase.IDLE)

    /** Lo que se va reconociendo. */
    var partial by mutableStateOf("")
    var notice by mutableStateOf<VoiceNotice?>(null)

    /** Frase terminada, con un número para distinguir dos iguales seguidas. */
    var result by mutableStateOf<Pair<Int, String>?>(null)
    private var count = 0

    val active get() = phase != Phase.IDLE

    fun begin(p: Phase) {
        notice = null
        partial = ""
        phase = p
    }

    fun finish(text: String?, error: VoiceNotice?) {
        phase = Phase.IDLE
        notice = error
        partial = ""
        if (!text.isNullOrBlank()) result = ++count to text.trim()
    }
}

object Voice {
    /** Hay un servicio de reconocimiento de voz en el teléfono (si no, el botón no aparece). */
    fun available(ctx: Context) = SpeechRecognizer.isRecognitionAvailable(ctx)

    fun hasMic(ctx: Context) =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun openAppSettings(ctx: Context) {
        runCatching {
            ctx.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", ctx.packageName, null))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun parse(ctx: Context, text: String): VoiceParsed =
        VoiceParser.parse(text, LocalDateTime.now(), ctx.resources.configuration.locales[0].language == "es")
}

/**
 * Una escucha con el reconocimiento de voz del teléfono. La app no graba ni guarda el audio: lo procesa ese
 * servicio (Google) y acá llega solo el texto. Termina sola al dejar de hablar.
 */
class VoiceSession(private val ctx: Context, private val state: VoiceState, private val onEnd: () -> Unit = {}) : RecognitionListener {
    private var recognizer: SpeechRecognizer? = null
    private var ended = false
    private val main = Handler(Looper.getMainLooper())

    /** Nadie habló (o el servicio no contesta): no se queda con el micrófono abierto. */
    private val silence = Runnable {
        if (ended) return@Runnable
        runCatching { recognizer?.cancel() }
        val heard = state.partial.takeIf { it.isNotBlank() }
        end(heard, if (heard == null) VoiceNotice.NOT_HEARD else null)
    }

    private fun waitMore(ms: Long) {
        main.removeCallbacks(silence)
        main.postDelayed(silence, ms)
    }

    fun start() {
        state.begin(VoiceState.Phase.LISTENING)
        waitMore(SILENCE_MS)
        runCatching {
            recognizer = SpeechRecognizer.createSpeechRecognizer(ctx).also {
                it.setRecognitionListener(this)
                it.startListening(
                    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, ctx.resources.configuration.locales[0].toLanguageTag())
                        .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                        .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1),
                )
            }
        }.onFailure { end(null, VoiceNotice.UNAVAILABLE) }
    }

    /** Tocó de nuevo el micrófono: termina con lo dicho hasta ahora. */
    fun stop() {
        runCatching { recognizer?.stopListening() }
        waitMore(STOP_MS)
    }

    /** Se cerró la cartita o el formulario: sin resultado. */
    fun cancel() {
        if (ended) return
        runCatching { recognizer?.cancel() }
        end(null, null)
    }

    private fun end(text: String?, error: VoiceNotice?) {
        if (ended) return
        ended = true
        main.removeCallbacks(silence)
        runCatching { recognizer?.destroy() }
        recognizer = null
        state.finish(text, error)
        onEnd()
    }

    private fun text(b: Bundle?) = b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.takeIf { it.isNotBlank() }

    override fun onPartialResults(partialResults: Bundle?) {
        if (!ended) text(partialResults)?.let {
            state.partial = it
            waitMore(SILENCE_MS)
        }
    }

    override fun onResults(results: Bundle?) {
        val t = text(results) ?: state.partial.takeIf { it.isNotBlank() }
        end(t, if (t == null) VoiceNotice.NOT_HEARD else null)
    }

    override fun onError(error: Int) {
        // Se cortó, pero algo había entendido: se queda con eso.
        val heard = state.partial.takeIf { it.isNotBlank() }
        if (heard != null) return end(heard, null)
        end(
            null,
            when (error) {
                SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT, SpeechRecognizer.ERROR_SERVER, ERROR_SERVER_DISCONNECTED -> VoiceNotice.OFFLINE
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> VoiceNotice.MIC_DENIED
                SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> VoiceNotice.NOT_HEARD
                else -> VoiceNotice.UNAVAILABLE
            },
        )
    }

    override fun onReadyForSpeech(params: Bundle?) = Unit
    override fun onBeginningOfSpeech() = Unit
    override fun onRmsChanged(rmsdB: Float) = Unit
    override fun onBufferReceived(buffer: ByteArray?) = Unit
    override fun onEndOfSpeech() = Unit
    override fun onEvent(eventType: Int, params: Bundle?) = Unit

    private companion object {
        const val SILENCE_MS = 12_000L
        /** Después de tocar para terminar, lo que se espera el texto final. */
        const val STOP_MS = 4_000L

        /** SpeechRecognizer.ERROR_SERVER_DISCONNECTED (Android 12). */
        const val ERROR_SERVER_DISCONNECTED = 11
    }
}
