package com.petnotifications.overlay

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import com.petnotifications.PetType
import com.petnotifications.R

/**
 * Sonido de un aviso que muestra la mascota: el grabado de la mascota (Pro) o uno de notificación
 * del teléfono, que elige el usuario. Los grabados son de Freesound con licencia CC0 (sin atribución
 * obligatoria), elegidos por Ariel el 09/12 (ver docs/sonidos-candidatos/).
 */
class PetSounds(context: Context) {
    private val app = context.applicationContext
    private var player: MediaPlayer? = null
    private var ringtone: Ringtone? = null

    /** Suena el grabado de [pet]. false si esa mascota no tiene (las del pack: usan la voz del teléfono). */
    fun playPet(pet: PetType, quiet: Boolean): Boolean {
        val res = clip(pet) ?: return false
        stop()
        val session = app.getSystemService(AudioManager::class.java).generateAudioSessionId()
        val mp = runCatching { MediaPlayer.create(app, res, attributes(quiet), session) }.getOrNull() ?: return false
        mp.setOnCompletionListener {
            it.release()
            if (player === it) player = null
        }
        player = mp
        runCatching { mp.start() }
        return true
    }

    /** Suena el sonido de notificación elegido ([uri]; null = el predeterminado del teléfono). */
    fun playPhone(uri: String?, quiet: Boolean) {
        stop()
        val r = runCatching { RingtoneManager.getRingtone(app, phoneUri(uri)) }.getOrNull() ?: return
        r.audioAttributes = attributes(quiet)
        ringtone = r
        runCatching { r.play() }
    }

    fun stop() {
        player?.let { runCatching { it.stop() }; it.release() }
        player = null
        ringtone?.let { runCatching { it.stop() } }
        ringtone = null
    }

    /**
     * Normalmente usa el volumen de notificaciones: si el usuario lo baja, la mascota también. Si pidió
     * que suene aunque el teléfono esté en silencio, ese volumen está en cero, así que se usa el multimedia.
     */
    private fun attributes(quiet: Boolean): AudioAttributes = AudioAttributes.Builder()
        .setUsage(if (quiet) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    companion object {
        fun clip(pet: PetType): Int? = when (pet) {
            PetType.DOG -> R.raw.pet_dog
            PetType.CAT -> R.raw.pet_cat
            PetType.DUCK -> R.raw.pet_duck
            PetType.PIG -> R.raw.pet_pig
            PetType.CHICK -> R.raw.pet_chick
            PetType.COW -> R.raw.pet_cow
            PetType.RABBIT -> R.raw.pet_rabbit
            else -> null
        }

        fun phoneUri(uri: String?): Uri = uri?.let(Uri::parse) ?: Settings.System.DEFAULT_NOTIFICATION_URI

        /** Nombre del sonido elegido, para mostrarlo en Ajustes. */
        fun phoneTitle(ctx: Context, uri: String?): String? =
            runCatching { RingtoneManager.getRingtone(ctx, phoneUri(uri))?.getTitle(ctx) }.getOrNull()
    }
}
