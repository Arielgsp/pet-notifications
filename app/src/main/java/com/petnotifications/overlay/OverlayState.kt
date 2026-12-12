package com.petnotifications.overlay

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.petnotifications.PetType

/** Un aviso que la mascota tiene que dar. */
data class PetAlert(
    val key: String,
    val title: String,
    val body: String,
    val source: Source,
    val reminderId: Long? = null,
    val eventId: Long? = null,
    val eventBegin: Long? = null,
    val repeating: Boolean = false,
    /** Fin del evento (solo calendario, no se guarda): para saber si un aviso atrasado ya terminó. */
    val eventEnd: Long? = null,
) {
    /** APP: mensajes de la propia app dichos por la mascota (por ejemplo, que termina la prueba de Pro). */
    enum class Source { LOCAL, CALENDAR, TEST, APP }
}

sealed interface FxPhase {
    data object None : FxPhase
    /** La onomatopeya saliendo de la boca. */
    data class Sound(val text: String, val id: Long) : FxPhase
    /**
     * Llega un aviso: la onomatopeya ("guau") en un globo al costado de la mascota, durante [lifeMs].
     * Tocarla abre la tarjeta; tocar la mascota deja una carta pendiente a sus pies.
     */
    data class Call(val alert: PetAlert, val text: String, val id: Long, val lifeMs: Long) : FxPhase
    /** Después de la onomatopeya: solo el mensaje, en un globito al costado. Tocarlo abre la tarjeta. */
    data class Peek(val alert: PetAlert?, val id: Long, val head: String? = null, val text: String? = null) : FxPhase
    /** La tarjeta con el aviso; [letter]: se abrió desde una carta (cerrarla no la saca de sus pies). */
    data class Bubble(val alert: PetAlert, val autoHideMs: Long?, val hint: String, val letter: Letter? = null) : FxPhase
    /** Panel con los próximos avisos (tirón hacia la izquierda sobre la mascota). */
    data class Upcoming(
        val items: List<UpcomingItem>,
        val id: Long,
        val style: com.petnotifications.UpcomingStyle,
        /** Vista previa de un estilo de Pro sin Pro (desde Ajustes): tocarlo abre Pro. */
        val preview: Boolean = false,
    ) : FxPhase
}

/** Un aviso futuro para el panel: recordatorio propio o evento del calendario. */
data class UpcomingItem(val at: Long, val title: String, val calendar: Boolean)

/** Estado observable por las vistas Compose de la mascota; solo se modifica desde el hilo principal. */
class OverlayState {
    var pet by mutableStateOf(PetType.DOG)
    /** Pelaje de la mascota (Prefs.coat; 0 = el original). */
    var coat by mutableIntStateOf(0)
    /** Lo que tiene puesto (vestidor). */
    var outfit by mutableStateOf(com.petnotifications.Outfit.NONE)
    /** Cada incremento: se da una vuelta despacito (frente → perfil → espalda → perfil → frente). */
    var spinTick by mutableIntStateOf(0)
    /** Cada incremento: juega con la pelotita (rueda un poco hacia ella y vuelve). */
    var ballTick by mutableIntStateOf(0)
    var bounceTick by mutableIntStateOf(0)
    var talking by mutableStateOf(false)
    /** Echada durmiendo (hora de dormir o mucho rato sin avisos). */
    var sleeping by mutableStateOf(false)
    /** Escondida en el borde derecho, asomando la cabeza (tirón a la derecha, Pro). */
    var peeking by mutableStateOf(false)
    var phase by mutableStateOf<FxPhase>(FxPhase.None)
    /** Posición x (px) dentro de la ventana de efectos adonde apunta el globo / sale el sonido. */
    var anchorX by mutableFloatStateOf(0f)
    /**
     * true: no hay lugar arriba de la mascota (está cerca del borde superior), así que el sonido,
     * el globo y los corazones van debajo y la colita del globo apunta hacia arriba.
     */
    var fxBelow by mutableStateOf(false)
    /**
     * Si arriba no entra, lo que dice la mascota va al costado: 1 = la ventana de efectos está a la
     * derecha de la mascota, -1 = a la izquierda, 0 = arriba o abajo (ver [fxBelow]).
     */
    var fxSide by mutableIntStateOf(0)

    /** Las cartas van del lado izquierdo de la mascota (la pila se dibuja en espejo). */
    var lettersLeft by mutableStateOf(false)

    /**
     * La tarjeta del aviso va debajo de la mascota y ella la sostiene con las patitas: centro de las
     * patitas (x en la ventana del globo) y ancho de la mascota, en px. null = la tarjeta va suelta.
     */
    var held by mutableStateOf<Pair<Float, Float>?>(null)
    /** Al costado: altura (px, desde arriba de la ventana de efectos) de la cabeza de la mascota. */
    var anchorY by mutableFloatStateOf(0f)
    val hearts = mutableStateListOf<Long>()
    /** "+1" del vínculo que sube desde la mascota al marcar "Listo". */
    val plusOnes = mutableStateListOf<Long>()
    /** Truco a hacer; cada incremento de [trickTick] lo dispara (aunque sea el mismo). */
    var trick by mutableStateOf(Trick.WAG)
    var trickTick by mutableIntStateOf(0)
    /** Cartas a sus pies (la última es la de arriba de la pila). */
    val letters = mutableStateListOf<Letter>()
    /** Globo del aviso (Prefs.bubbleStyle). */
    var bubbleStyle by mutableIntStateOf(0)
    /** Cómo se nombra en las tarjetas ("Luna", "Tu perro"). */
    var who by mutableStateOf("")
    /** Tarjeta flotante arriba de la pantalla (festejo del vínculo o saludo de buenos días). */
    var card by mutableStateOf<BondCard?>(null)

    fun play(t: Trick) {
        trick = t
        trickTick++
    }
}

/**
 * Trucos que aprende con el vínculo (WAG, PAW, DANCE; CHEER: contenta con un rebote, para mostrar un
 * premio) y cosas que hace sola cada tanto para parecer viva (LOOK a HEAD; HEAD: gira solo la cabeza).
 */
enum class Trick { WAG, PAW, DANCE, CHEER, LOOK, PEEK, STRETCH, YAWN, SIT, HOP, SHAKE, HEAD }

/** Tarjetas de [OverlayState.card]. */
sealed interface BondCard {
    val id: Long

    /** Festejo: chip "Nivel 3 · Amigos", título, cómo se usa y dos botones. */
    data class Celebrate(
        override val id: Long,
        val chip: String,
        val title: String,
        val body: String,
        val primary: String,
        val secondary: String,
    ) : BondCard

    /** Truco nuevo: un papelito sobre la mascota, con cómo se usa, "¡A ver!" y "Después". */
    data class Trick(
        override val id: Long,
        val title: String,
        val body: String,
        val primary: String,
        val secondary: String,
    ) : BondCard

}

/**
 * Las ventanas de un Service no tienen Lifecycle; Compose lo necesita para recomponer,
 * así que se lo damos a mano.
 */
class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry
    override val viewModelStore = ViewModelStore()

    fun start() {
        savedState.performRestore(null)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun stop() {
        registry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        viewModelStore.clear()
    }

    fun attach(view: View) {
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
        view.setViewTreeViewModelStoreOwner(this)
    }
}
