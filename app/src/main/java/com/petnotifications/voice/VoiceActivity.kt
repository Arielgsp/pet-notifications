package com.petnotifications.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

/**
 * Pantalla transparente que escucha para el recordatorio rápido. Android no deja usar el micrófono desde
 * una ventana flotante (la app cuenta como en segundo plano): con esta pantalla detrás de la cartita, la app
 * está a la vista mientras dura el dictado. No se ve ni recibe toques, y se cierra sola al terminar.
 */
class VoiceActivity : ComponentActivity() {
    private var session: VoiceSession? = null
    private var asking = false

    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // Se fue sin contestar: no cuenta como que lo negó.
        if (!asking) return@registerForActivityResult
        asking = false
        com.petnotifications.Prefs(this).micDenied = !granted
        host?.onAsking?.invoke(false)
        if (granted) listen() else {
            host?.state?.finish(null, VoiceNotice.MIC_DENIED)
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        val h = host
        if (h == null || !h.state.active) {
            finish()
            return
        }
        current = this
        if (Voice.hasMic(this)) listen() else {
            asking = true
            // La cartita tapa el cartel del permiso: se esconde mientras se pregunta.
            h.onAsking(true)
            permission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun listen() {
        val h = host ?: return finish()
        session = VoiceSession(this, h.state, onEnd = { finish() }).also { it.start() }
    }

    override fun onStop() {
        super.onStop()
        // Se fue a otra app (o apagó la pantalla): deja de escuchar o de preguntar. Si no, la cartita quedaba
        // escondida detrás del cartel del permiso, y la mascota con ella.
        if (asking) stopAsking() else session?.cancel()
        finish()
    }

    override fun onDestroy() {
        session?.cancel()
        if (current === this) {
            current = null
            stopAsking()
        }
        super.onDestroy()
    }

    /** Se fue sin contestar el permiso: la cartita vuelve a verse. */
    private fun stopAsking() {
        if (!asking) return
        asking = false
        host?.let {
            it.onAsking(false)
            it.state.finish(null, null)
        }
    }

    /** Quien pidió el dictado: su estado y qué hacer mientras se pregunta el permiso. */
    class Host(val state: VoiceState, val onAsking: (Boolean) -> Unit)

    companion object {
        private var host: Host? = null

        @Suppress("StaticFieldLeak") // se limpia en onDestroy
        private var current: VoiceActivity? = null

        fun start(ctx: Context, h: Host) {
            host = h
            h.state.begin(VoiceState.Phase.STARTING)
            runCatching {
                ctx.startActivity(Intent(ctx, VoiceActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION))
            }.onFailure { h.state.finish(null, VoiceNotice.UNAVAILABLE) }
        }

        /** El cartel del permiso del micrófono está en pantalla. */
        val isAsking get() = current?.asking == true

        /** Tocó de nuevo el micrófono: termina con lo dicho. */
        fun stop() {
            current?.session?.stop() ?: cancel()
        }

        fun cancel() {
            host?.state?.takeIf { it.active }?.finish(null, null)
            current?.stopAsking()
            host = null
            current?.let {
                it.session?.cancel()
                it.finish()
            }
        }
    }
}
