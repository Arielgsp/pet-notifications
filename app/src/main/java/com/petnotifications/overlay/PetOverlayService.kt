package com.petnotifications.overlay

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.CalendarContract
import android.provider.Settings
import android.util.DisplayMetrics
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.VelocityTracker
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.widget.Toast
import androidx.compose.ui.platform.ComposeView
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.petnotifications.MainActivity
import com.petnotifications.PetType
import com.petnotifications.Prefs
import com.petnotifications.R
import com.petnotifications.Repeat
import kotlinx.coroutines.withContext
import com.petnotifications.Bond
import com.petnotifications.Outfit
import com.petnotifications.calendar.CalendarSource
import com.petnotifications.TapAction
import com.petnotifications.UpcomingStyle
import com.petnotifications.voice.Voice
import com.petnotifications.voice.VoiceActivity
import com.petnotifications.voice.VoiceNotice
import com.petnotifications.voice.VoiceState
import com.petnotifications.alerts.AlertNotifier
import com.petnotifications.alerts.AlertReceiver
import com.petnotifications.alerts.AlertScheduler
import com.petnotifications.alerts.Insist
import com.petnotifications.alerts.toBundle
import com.petnotifications.alerts.toPetAlert
import com.petnotifications.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.hypot
import kotlin.math.abs
import kotlin.random.Random
import kotlin.math.roundToInt

/**
 * Mantiene a la mascota siempre en pantalla (ventanas superpuestas) y muestra los avisos que le
 * pasa el motor de alarmas (`alerts/`). Cada [TICK_MS] solo revisa si le toca dormirse.
 *
 * Secuencia de aviso: onomatopeya saliendo de la boca → globo de cómic con el texto.
 */
class PetOverlayService : Service(), SharedPreferences.OnSharedPreferenceChangeListener {

    private lateinit var prefs: Prefs
    private lateinit var wm: WindowManager
    private val owner = OverlayOwner()
    private val state = OverlayState()
    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val dao by lazy { AppDatabase.get(this).reminders() }

    private var petView: ComposeView? = null
    private var fxView: ComposeView? = null
    private lateinit var petParams: LayoutParams
    private lateinit var fxParams: LayoutParams

    private val queue = ArrayDeque<PetAlert>()
    private var current: PetAlert? = null
    private var showJob: Job? = null

    /** Último aviso o mimo; con eso se decide cuándo se duerme. */
    private var lastActivity = System.currentTimeMillis()

    private val voice by lazy { PetVoice(this) }
    private val sounds by lazy { PetSounds(this) }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        wm = getSystemService(WindowManager::class.java)
        startInForeground()
        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Sin permiso para dibujar sobre otras apps")
            stopSelf()
            return
        }
        running = true
        // Si la vez anterior no pasó por onDestroy, el sistema la cerró a la fuerza: se anota al
        // recibir el primer comando (ahí se sabe quién la volvió a mostrar).
        killedAt = if (!prefs.petCleanStop && prefs.petAliveAt > 0) prefs.petAliveAt else 0L
        prefs.petCleanStop = false
        prefs.petAliveAt = System.currentTimeMillis()
        AlertScheduler.schedulePetWatchdog(this)
        lastPro = prefs.isPro
        applyShownPet()
        state.bubbleStyle = prefs.bubbleStyle
        state.letters.addAll(LetterStore.load(prefs))
        owner.start()
        addWindows()
        prefs.sp.registerOnSharedPreferenceChangeListener(this)
        ContextCompat.registerReceiver(
            // Exportado a propósito: USER_PRESENT es una señal protegida (solo la puede mandar el sistema)
            // y con RECEIVER_NOT_EXPORTED no llegaba.
            this, unlockReceiver, IntentFilter(Intent.ACTION_USER_PRESENT), ContextCompat.RECEIVER_EXPORTED,
        )
        ContextCompat.registerReceiver(
            this, screenOnReceiver, IntentFilter(Intent.ACTION_SCREEN_ON), ContextCompat.RECEIVER_EXPORTED,
        )
        unlockRegistered = true
        watchCalls()
        state.bounceTick++
        if (prefs.voice && PetSounds.clip(prefs.pet) == null) voice.warmUp()
        scope.launch {
            withContext(Dispatchers.IO) { Bond.seedIfNeeded(this@PetOverlayService) }
            scheduleCelebrate(3_000)
        }
        startLife()
        if (peekActive()) main.post { peekIn() }

        scope.launch {
            while (isActive) {
                // Los avisos llegan por alarmas (alerts/); acá solo se decide si se duerme.
                evaluateSleep()
                ensureVisible()
                prefs.petAliveAt = System.currentTimeMillis()
                // Terminó la prueba de Pro: se vuelve a las opciones del plan gratis.
                if (prefs.isPro != lastPro) onProChanged()
                // Antes de Android 12 no hay aviso de cambio de modo de audio: se revisa acá.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) onAudioMode(audio.mode)
                maybeCelebrate()
                maybeRandomDance()
                maybeFriendly()
                delay(TICK_MS)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (killedAt > 0) {
            val by = intent?.getStringExtra(EXTRA_STARTED_BY) ?: if (intent == null) STARTED_BY_SYSTEM else STARTED_BY_APP
            prefs.petKills = prefs.petKills + "$killedAt|${System.currentTimeMillis()}|$by"
            killedAt = 0L
        }
        when (intent?.action) {
            ACTION_STOP -> {
                prefs.petEnabled = false
                stopSelf()
            }
            ACTION_TOGGLE_GHOST -> prefs.ghostMode = !prefs.ghostMode // aplica onSharedPreferenceChanged
            ACTION_PAUSE -> pausePet()
            ACTION_TEST -> if (running) enqueue(
                PetAlert(
                    key = "test:${System.currentTimeMillis()}",
                    title = getString(R.string.ob_welcome_title, state.pet.mention(this)),
                    body = getString(R.string.test_alert_body),
                    source = PetAlert.Source.TEST,
                ),
            )
            ACTION_SHOW -> if (running) intent.extras?.toPetAlert()?.let { alert ->
                // Sin interrumpir: no aparece; queda una carta sin interrumpir a sus pies.
                if (intent.getBooleanExtra(EXTRA_QUIET, false)) addLetter(LetterKind.QUIET, alert) else enqueue(alert)
            }
            ACTION_ENSURE -> if (running) onAppOpened()
            ACTION_PREVIEW_UPCOMING -> if (running) showUpcoming(UpcomingStyle.from(intent.getStringExtra(EXTRA_STYLE)))
            ACTION_PLUS_ONE -> if (running) plusOne()
            ACTION_TRICK -> if (running) intent.getStringExtra(EXTRA_REWARD)
                ?.let { name -> Bond.Reward.entries.firstOrNull { it.name == name } }
                ?.let(::showReward)
            ACTION_DISMISS -> intent.getStringExtra(EXTRA_KEY)?.let { key ->
                queue.removeAll { it.key == key }
                if (current?.key == key) finishCurrent()
                removeLettersFor(key)
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        peekMove?.cancel()
        main.removeCallbacks(peekEnd)
        main.removeCallbacks(peekAgain)
        running = false
        // Cierre normal (ocultar, pausar, apagar): no cuenta como cierre inesperado.
        if (::prefs.isInitialized) prefs.petCleanStop = true
        if (::prefs.isInitialized) prefs.sp.unregisterOnSharedPreferenceChangeListener(this)
        if (unlockRegistered) {
            unregisterReceiver(unlockReceiver)
            runCatching { unregisterReceiver(screenOnReceiver) }
            unwatchCalls()
        }
        probeView?.let { runCatching { wm.removeView(it) } }
        probeView = null
        hiddenNow = false
        main.removeCallbacksAndMessages(null)
        scope.cancel()
        oldViews.forEach { runCatching { wm.removeView(it) } }
        oldViews.clear()
        petView?.let { runCatching { wm.removeView(it) } }
        fxView?.let { runCatching { wm.removeView(it) } }
        lettersView?.let { runCatching { wm.removeView(it) } }
        lettersView = null
        quickJob?.cancel()
        quickView?.let { runCatching { wm.removeView(it) } }
        quickView = null
        closeQuickNote()
        closeCard()
        petView = null
        fxView = null
        owner.stop()
        voice.release()
        sounds.stop()
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (petView == null) return
        // Al girar la pantalla (por ejemplo, un juego horizontal) se parte siempre de la posición que
        // eligió el usuario: si se acomodara la posición actual, al volver a vertical quedaría corrida.
        restorePosition()
        if (state.peeking) toEdge()
        wm.updateViewLayout(petView, petParams)
        layoutFx()
    }

    override fun onSharedPreferenceChanged(sp: SharedPreferences?, key: String?) {
        when (key) {
            Prefs.KEY_PET, Prefs.KEY_TRY_UNTIL -> {
                applyShownPet()
                state.bounceTick++
                layoutFx()
                updateNotification()
            }
            Prefs.KEY_ALERT_SOUND -> if (prefs.voice && PetSounds.clip(prefs.pet) == null) voice.warmUp()
            Prefs.KEY_HIDE_FULLSCREEN -> updateHidden()
            Prefs.KEY_OPACITY,
            Prefs.KEY_GHOST -> {
                applyGhost()
                petView?.let { wm.updateViewLayout(it, petParams) }
                layoutLetters()
                updateNotification()
            }
            Prefs.KEY_BUBBLE_STYLE -> state.bubbleStyle = prefs.bubbleStyle
            Prefs.KEY_SIZE -> {
                val size = dp(prefs.petSizeDp)
                petParams.width = size
                petParams.height = petHeight(size)
                clampPet()
                petView?.let { wm.updateViewLayout(it, petParams) }
                layoutFx()
            }
            in Prefs.SLEEP_KEYS -> evaluateSleep()
            Prefs.KEY_PRO, Prefs.KEY_FREE_PETS, Prefs.KEY_OWNER_PLAN -> onProChanged()
            // Cambió el nombre de la mascota: se actualiza la notificación fija.
            else -> when {
                key?.startsWith(Prefs.KEY_PET_NAME) == true -> updateNotification()
                key?.startsWith(Prefs.KEY_COAT) == true -> applyShownPet()
                key == Outfit.KEY -> state.outfit = Outfit.current(this)
                // Sumó corazones (por un "Listo" desde la notificación o la app): quizás hay que festejar.
                key?.startsWith(Bond.KEY_PREFIX) == true -> {
                    state.outfit = Outfit.current(this)
                    scheduleCelebrate()
                }
            }
        }
    }

    private var lastPro = false

    private var tryJob: Job? = null

    /**
     * Pone la mascota y el pelaje que se ven: los de una prueba de una mascota Pro (Prefs.trying), o
     * los del usuario. Si hay una prueba, cuando termina se vuelve sola a la del usuario.
     */
    private fun applyShownPet() {
        val (pet, coat) = prefs.shownPet()
        state.pet = pet
        state.coat = coat
        state.outfit = Outfit.current(this)
        tryJob?.cancel()
        val left = prefs.tryUntil - System.currentTimeMillis()
        if (prefs.trying() != null) tryJob = scope.launch {
            delay(left)
            prefs.endTry()
        }
    }

    /** Momento aproximado en que el sistema cerró la mascota la vez anterior (0 = no pasó). */
    private var killedAt = 0L

    /** Compró Pro, terminó la prueba o eligió sus mascotas gratis: se reaplica todo lo que depende de Pro. */
    private fun onProChanged() {
        lastPro = prefs.isPro
        listOf(Prefs.KEY_PET, Prefs.KEY_GHOST, Prefs.KEY_SIZE, Prefs.KEY_BEDTIME, Prefs.KEY_BUBBLE_STYLE).forEach { onSharedPreferenceChanged(null, it) }
    }

    // ---------------------------------------------------------------- ventanas

    private fun addWindows() {
        val size = dp(prefs.petSizeDp)
        val (sw, _) = screenSize()
        val type = LayoutParams.TYPE_APPLICATION_OVERLAY
        petParams = LayoutParams(size, petHeight(size), type, BASE_FLAGS, PixelFormat.TRANSLUCENT).apply {
            // Coordenadas desde abajo-izquierda: así el globo (WRAP_CONTENT) crece hacia arriba.
            gravity = Gravity.BOTTOM or Gravity.START
            windowAnimations = R.style.PetWindowNoAnimation
        }
        applyGhost()
        restorePosition()
        fxParams = LayoutParams(
            // Alto fijo (no WRAP_CONTENT): ver FxContent.
            minOf(dp(FX_WIDTH_DP), sw - dp(16)), dp(FX_HEIGHT_DP), type,
            FX_FLAGS or LayoutParams.FLAG_NOT_TOUCHABLE, PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.START
            windowAnimations = R.style.PetWindowNoAnimation
        }

        petView = ComposeView(this).apply {
            owner.attach(this)
            setContent { if (state.peeking) PeekContent(state) else PetContent(state) }
            setOnTouchListener(PetTouchListener())
        }
        fxView = ComposeView(this).apply {
            owner.attach(this)
            setContent {
                FxContent(
                    state,
                    bubble = BubbleActions(
                        onTap = ::onBubbleTap,
                        onLongPress = { closeCurrent() },
                        onDone = ::onBubbleDone,
                        onSnooze = ::onBubbleSnooze,
                    ),
                    onHeartDone = {
                        state.hearts.remove(it)
                        layoutFx()
                    },
                    onBubbleHeight = { h ->
                        if (h != bubbleHeightPx) {
                            bubbleHeightPx = h
                            layoutFx()
                        }
                    },
                    onSlipWidth = { w ->
                        // Más el margen del papelito (10 dp por lado).
                        val px = w + dp(SLIP_MARGIN_DP * 2)
                        if (px != slipWidthPx) {
                            slipWidthPx = px
                            layoutFx()
                        }
                    },
                    onPlusOneDone = {
                        state.plusOnes.remove(it)
                        layoutFx()
                    },
                )
            }
        }
        lettersParams = LayoutParams(
            dp(LettersWidth.value.toInt()), dp(LettersHeight.value.toInt()), type, BASE_FLAGS, PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.START
            windowAnimations = R.style.PetWindowNoAnimation
        }
        lettersView = ComposeView(this).apply {
            owner.attach(this)
            setContent { LettersContent(state, onOpen = ::openLetter) }
        }
        addFullscreenProbe()
        wm.addView(petView, petParams)
        wm.addView(lettersView, lettersParams)
        wm.addView(fxView, fxParams) // después, para quedar por encima de la mascota
        layoutFx()
    }

    /** Alto medido del globo que se está mostrando (0 = todavía no se midió). */
    private var bubbleHeightPx = 0

    /** Ancho medido del papelito (0 = todavía no se midió): su ventana no ocupa más que eso. */
    private var slipWidthPx = 0

    /** Ventana chiquita con las cartas a los pies de la mascota. */
    private var lettersView: ComposeView? = null
    private lateinit var lettersParams: LayoutParams

    /**
     * Ubica la ventana de efectos pegada a la boca (sonido/corazones) o a la cabeza (globo). Si lo
     * que se muestra no entra arriba de la mascota, va debajo de ella (con la colita hacia arriba).
     */
    private fun layoutFx() {
        val fx = fxView ?: return
        val size = petParams.width
        val height = petParams.height
        val (sw, sh) = screenSize()
        val pet = state.pet
        // El panel de próximos avisos se ubica y recibe toques igual que la tarjeta del aviso.
        val bubble = state.phase is FxPhase.Bubble || state.phase is FxPhase.Upcoming
        // La onomatopeya de un aviso que llega: sale de la boca (como el sonido) pero se puede tocar.
        val call = state.phase as? FxPhase.Call
        val card = state.phase is FxPhase.Bubble
        // El globito con el mensaje: la ventana mide lo que él (ya medido), para no tapar los toques a la app de abajo.
        val peek = state.phase as? FxPhase.Peek
        // El papelito puede ocupar dos renglones: su ventana arranca con lugar para eso y después se ajusta a lo que mide.
        val peekRoom = dp(PEEK_WINDOW_DP + PEEK_GREETING_EXTRA_DP)
        fxParams.height = if (peek != null) bubbleHeightPx.takeIf { it > 0 } ?: peekRoom else dp(FX_HEIGHT_DP)
        // Arriba: el globo apunta a la coronilla (el dibujo de cuerpo entero deja ~15 % arriba de la
        // cabeza) y el sonido sale de la boca. Abajo: todo sale de los pies. Medido desde abajo.
        val anchorAbove = if (bubble || peek != null) petParams.y + (height * 0.85f).roundToInt()
        else petParams.y + ((1f - pet.mouthY) * height).roundToInt()
        val anchorBelow = petParams.y + (height * 0.05f).roundToInt()
        val needed = when {
            peek != null -> peekRoom
            bubble -> bubbleHeightPx.takeIf { it > 0 } ?: dp(BUBBLE_GUESS_DP)
            call != null || state.phase is FxPhase.Sound -> dp(StickerHeight.value.toInt())
            else -> dp(HEARTS_HEIGHT_DP)
        }
        val spaceAbove = sh - statusBarHeight() - anchorAbove
        val spaceBelow = anchorBelow - dp(NAV_MARGIN_DP)
        val fullWidth = minOf(dp(FX_WIDTH_DP), sw - dp(16))
        // Si arriba no entra, va al costado de la mascota (del lado con más lugar); abajo solo si
        // tampoco hay lugar a los costados.
        val roomLeft = petParams.x
        val roomRight = sw - (petParams.x + size)
        // El aviso (la onomatopeya y después la tarjeta) sale por el costado si hay lugar.
        val sideMin = when {
            call != null -> dp(CALL_SIDE_MIN_DP)
            peek != null -> dp(PEEK_SIDE_MIN_DP)
            card -> dp(CARD_SIDE_MIN_DP)
            else -> null
        }
        // La tarjeta va debajo de la mascota (ella la sostiene con las patitas) si entra; si no, al costado.
        // Borde de arriba de la tarjeta, medido desde abajo; la ventana empieza un poco más arriba (lugar para las patitas).
        val holdTop = petParams.y + (height * HOLD_OVERLAP).roundToInt()
        // También el aviso abierto desde el papelito: la mascota se asoma por arriba de la cartita (pedido de Ariel, 08/11).
        val holdFits = card && needed + dp(HOLD_PAW_ROOM_DP) <= holdTop - dp(NAV_MARGIN_DP)
        state.held = null
        if (holdFits) {
            state.fxSide = 0
            state.fxBelow = true
            fxParams.width = fullWidth
            fxParams.x = (petParams.x + size / 2 - fxParams.width / 2).coerceIn(0, (sw - fxParams.width).coerceAtLeast(0))
            fxParams.y = holdTop + dp(HOLD_PAW_ROOM_DP) - fxParams.height
            state.anchorX = petParams.x + pet.mouthX * size - fxParams.x
            state.held = state.anchorX to size.toFloat()
            fxParams.flags = FX_FLAGS
            fx.visibility = if (hiddenNow) View.INVISIBLE else View.VISIBLE
            wm.updateViewLayout(fx, fxParams)
            layoutLetters()
            return
        }
        val side = when {
            sideMin != null && maxOf(roomLeft, roomRight) >= sideMin -> if (roomRight >= roomLeft) 1 else -1
            needed <= spaceAbove -> 0
            maxOf(roomLeft, roomRight) >= dp(if (state.phase is FxPhase.Upcoming) UPCOMING_SIDE_MIN_DP else SIDE_MIN_DP) -> if (roomRight >= roomLeft) 1 else -1
            else -> 0
        }
        state.fxSide = side
        if (side != 0) {
            val room = if (side > 0) roomRight else roomLeft
            fxParams.width = minOf(fullWidth, room - dp(2))
            // La onomatopeya ocupa solo lo que mide el globo: no tapa la app de al lado más de lo necesario.
            if (call != null) fxParams.width = minOf(fxParams.width, dp(stickerWidth(call.text).value.toInt() + 4))
            fxParams.x = if (side > 0) petParams.x + size else petParams.x - fxParams.width
            // El papelito y la cartita (si no entra debajo) arrancan pegados al costado de la cara.
            if (peek != null || card) {
                val overlap = ((1f - pet.mouthX - PEEK_FACE) * size).roundToInt()
                fxParams.width = minOf(fullWidth, room + overlap - dp(2))
                if (peek != null) fxParams.width = minOf(fxParams.width, dp(PEEK_MAX_DP), slipWidthPx.takeIf { it > 0 } ?: Int.MAX_VALUE)
                fxParams.x = if (side > 0) petParams.x + ((pet.mouthX + PEEK_FACE) * size).roundToInt()
                else petParams.x + ((pet.mouthX - PEEK_FACE) * size).roundToInt() - fxParams.width
            }
            // La punta del pico, en la mejilla (el dibujo tiene aire a los costados): se mete sobre la mascota.
            if (call != null) {
                val inset = dp(StickerTipInset.value.toInt())
                fxParams.x = if (side > 0) petParams.x + ((pet.mouthX + FACE_HALF) * size).roundToInt() - inset
                else petParams.x + ((pet.mouthX - FACE_HALF) * size).roundToInt() - fxParams.width + inset
            }
            val petTop = petParams.y + height // medido desde abajo
            val text = bubble || state.phase is FxPhase.Sound || call != null || peek != null
            state.fxBelow = text // el texto se apoya arriba de la ventana, a la altura de la cabeza
            val top = when {
                // La punta del pico (cerca del borde de abajo del globo) a la altura de la boca.
                call != null -> minOf(
                    petTop + dp(StickerTipY.value.toInt()) - (pet.mouthY * height).roundToInt(),
                    sh - statusBarHeight(),
                )
                peek != null -> minOf(
                    petTop + dp(PEEK_CENTER_DP) - (pet.mouthY * height).roundToInt(),
                    sh - statusBarHeight(),
                )
                // La tarjeta arranca a la altura de la cabeza, pero siempre entera arriba de la barra de abajo.
                card -> maxOf(petTop, (bubbleHeightPx.takeIf { it > 0 } ?: dp(BUBBLE_GUESS_DP)) + dp(NAV_MARGIN_DP))
                else -> petTop
            }
            fxParams.y = if (text) top - fxParams.height else anchorAbove
            // Cabeza de la mascota medida desde arriba de la ventana (para la colita del globo).
            state.anchorY = (height * 0.32f).coerceAtMost(fxParams.height.toFloat())
            // Corazones y sonido salen del borde que da a la mascota.
            state.anchorX = if (side > 0) dp(22).toFloat() else fxParams.width - dp(22).toFloat()
        } else {
            fxParams.width = if (peek != null) minOf(fullWidth, slipWidthPx.takeIf { it > 0 } ?: Int.MAX_VALUE) else fullWidth
            fxParams.x = (petParams.x + size / 2 - fxParams.width / 2).coerceIn(0, (sw - fxParams.width).coerceAtLeast(0))
            val below = needed > spaceAbove && spaceBelow > spaceAbove
            state.fxBelow = below
            fxParams.y = if (below) anchorBelow - fxParams.height else anchorAbove
            val anchor = if (bubble || peek != null) petParams.x + size / 2f else petParams.x + pet.mouthX * size
            state.anchorX = anchor - fxParams.x
        }
        // Solo el globo y la onomatopeya reciben toques; el resto deja pasar los toques a la app de abajo.
        // (La onomatopeya tiene que ser tocable: Android deja al 80 % las ventanas flotantes que no lo son.)
        fxParams.flags = (if (bubble || call != null || peek != null) FX_FLAGS else FX_FLAGS or LayoutParams.FLAG_NOT_TOUCHABLE)
        // Sin nada que mostrar, la ventana queda oculta: Android 12+ bloquea los toques que pasan
        // a través de una ventana flotante visible aunque esté vacía y sea transparente.
        val empty = state.phase is FxPhase.None && state.hearts.isEmpty() && state.plusOnes.isEmpty()
        fx.visibility = if (empty || hiddenNow) View.INVISIBLE else View.VISIBLE
        wm.updateViewLayout(fx, fxParams)
        layoutLetters()
    }

    /**
     * Las cartas van pegadas a los pies de la mascota, del lado que haya lugar (montadas un poquito
     * sobre el dibujo, así parecen apoyadas en el piso a su lado).
     */
    private fun layoutLetters() {
        val v = lettersView ?: return
        val (sw, _) = screenSize()
        val w = lettersParams.width
        // El aire del dibujo crece con la mascota; la carta se apoya siempre lo mismo sobre el cuerpo, de los dos lados.
        val overlap = (petParams.width * LETTERS_AIR).roundToInt() + dp(LETTERS_ON_BODY_DP)
        val right = petParams.x + petParams.width - overlap
        state.lettersLeft = right + w > sw
        lettersParams.x = if (state.lettersLeft) (petParams.x - w + overlap).coerceAtLeast(0) else right
        lettersParams.y = petParams.y
        // En modo fantasma los toques atraviesan también las cartas.
        lettersParams.flags = if (prefs.ghostMode) BASE_FLAGS or LayoutParams.FLAG_NOT_TOUCHABLE else BASE_FLAGS
        lettersParams.alpha = petParams.alpha
        v.visibility = if (state.letters.isEmpty() || hiddenNow || state.peeking) View.INVISIBLE else View.VISIBLE
        wm.updateViewLayout(v, lettersParams)
    }

    /**
     * Modo fantasma: los toques atraviesan a la mascota. Desde Android 12 el sistema bloquea los
     * toques que pasan a través de una ventana flotante de otra app salvo que sea bastante
     * transparente (opacidad ≤ 0,8), así que además se la deja al 50 %.
     */
    private fun applyGhost() {
        val ghost = prefs.ghostMode
        // FLAG_WATCH_OUTSIDE_TOUCH: avisa (sin datos ni posición) que se tocó la pantalla fuera de la
        // mascota; sirve para saber si el usuario está usando el celular. No bloquea esos toques.
        petParams.flags = if (ghost) BASE_FLAGS or LayoutParams.FLAG_NOT_TOUCHABLE
        else BASE_FLAGS or LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        val opacity = prefs.petOpacity.coerceIn(40, 100) / 100f
        petParams.alpha = if (ghost) minOf(GHOST_ALPHA, opacity) else opacity
    }

    /**
     * Pone la mascota donde la dejó el usuario (o en el lugar inicial). Si la pantalla está girada
     * respecto de cuando la dejó, va al lugar equivalente: arriba a la derecha sigue arriba a la
     * derecha. Solo cambia la ventana: la posición guardada solo cambia al arrastrarla, así que al
     * volver a la orientación original queda exactamente donde estaba.
     */
    private fun restorePosition() {
        val (sw, sh) = screenSize()
        val px = prefs.petX
        val py = prefs.petY
        if (px < 0 || py < 0) {
            petParams.x = sw - petParams.width - dp(12)
            petParams.y = sh / 4
        } else {
            var ow = prefs.petScreenW
            var oh = prefs.petScreenH
            if (ow <= 0 || oh <= 0) { // guardada antes de esta versión: se asume en vertical
                ow = minOf(sw, sh)
                oh = maxOf(sw, sh)
            }
            if (ow == sw && oh == sh) {
                petParams.x = px
                petParams.y = py
            } else {
                petParams.x = (px.toFloat() / maxPetX(ow) * maxPetX(sw)).roundToInt()
                petParams.y = (py.toFloat() / maxPetY(oh) * maxPetY(sh)).roundToInt()
            }
        }
        clampPet()
    }

    private fun savePosition() {
        val (sw, sh) = screenSize()
        // Escondida en el borde: se guarda dónde estaba antes, que es adonde vuelve.
        val (x, y) = peekBack?.takeIf { state.peeking } ?: (petParams.x to petParams.y)
        prefs.petX = x
        prefs.petY = y
        prefs.petScreenW = sw
        prefs.petScreenH = sh
    }

    private fun maxPetX(screenW: Int) = (screenW - petParams.width).coerceAtLeast(1)
    private fun maxPetY(screenH: Int) = (screenH - petParams.height - dp(32)).coerceAtLeast(1)

    private fun clampPet() {
        val (sw, sh) = screenSize()
        petParams.x = petParams.x.coerceIn(0, maxPetX(sw))
        petParams.y = petParams.y.coerceIn(0, maxPetY(sh))
    }

    private fun statusBarHeight(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            wm.currentWindowMetrics.windowInsets.getInsets(android.view.WindowInsets.Type.statusBars()).top
        } else dp(24)

    private fun screenSize(): Pair<Int, Int> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            wm.currentWindowMetrics.bounds.let { it.width() to it.height() }
        } else {
            val m = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(m)
            m.widthPixels to m.heightPixels
        }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).roundToInt()

    /** Alto de la ventana para un ancho dado: los dibujos son un poco más anchos que altos. */
    private fun petHeight(width: Int) = (width / PET_ASPECT).roundToInt()

    // ---------------------------------------------------------------- interacción con la mascota

    private var taps = 0
    /** Cuántas veces se la tocó 2 veces: alterna la vuelta y la patita. */
    private var doubleTaps = 0
    private val resolveTaps = Runnable {
        val n = taps
        taps = 0
        if (n <= 2) practice?.invoke(if (n == 2) Gesture.TAP2 else Gesture.TAP1)
        // El primer mimo del día suma un corazón al vínculo.
        scope.launch(Dispatchers.IO) {
            Bond.seedIfNeeded(this@PetOverlayService)
            Bond.addPetting(this@PetOverlayService)
        }
        when {
            // Tres toques: libre por ahora.
            n >= 3 -> Unit
            // Dos toques: vuelta 360°; desde que aprendió a dar la patita, una vez cada cosa.
            n == 2 -> if (Bond.knows(this, Bond.Reward.PAW) && doubleTaps++ % 2 == 1) state.play(Trick.PAW) else state.spinTick++
            else -> { // un toque: salta y tira corazones
                state.bounceTick++
                state.hearts.add(SystemClock.uptimeMillis())
                layoutFx()
            }
        }
    }

    private fun registerTap() {
        taps++
        main.removeCallbacks(resolveTaps)
        if (taps >= 3) resolveTaps.run() else main.postDelayed(resolveTaps, MULTI_TAP_WINDOW_MS)
    }

    /**
     * Tirón rápido sobre la mascota (no es un arrastre: la mascota vuelve a su lugar). Izquierda:
     * próximos avisos; abajo: recordatorio nuevo. Arriba y derecha quedan libres por ahora.
     */
    private fun onFlick(dx: Float, dy: Float) {
        wake()
        state.bounceTick++
        practice?.let { report ->
            // Práctica del tutorial: solo se cuenta el gesto, sin esconderse, silenciar ni abrir nada.
            report(
                if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) (if (dx < 0) Gesture.LEFT else Gesture.RIGHT)
                else if (dy > 0) Gesture.DOWN else Gesture.UP,
            )
            return
        }
        if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
            // Al borde después de que vuelva a su lugar (se inclinó con el tirón): así recuerda dónde estaba.
            if (dx < 0) showUpcoming() else main.postDelayed(::hideAtEdge, SETTLE_MS + 40)
        } else if (dy > 0) {
            // Después de que vuelva a su lugar (se inclinó con el tirón): la cartita se ubica midiéndola.
            main.postDelayed(::showQuickNote, SETTLE_MS + 40)
        } else {
            // Pedido de Ariel, 12/12: arriba silencia (antes pausaba 1 hora; la pausa sigue en la notificación).
            toggleMute()
        }
    }

    /** Tirón hacia arriba: avisos de la app sin sonido ni voz, hasta otro tirón hacia arriba. */
    private fun toggleMute() {
        prefs.muted = !prefs.muted
        toast(getString(if (prefs.muted) R.string.muted_on else R.string.muted_off))
        updateNotification()
    }

    // ---------------------------------------------------------------- escondida en el borde (Pro)

    /** Dónde estaba antes de esconderse: adonde vuelve. */
    private var peekBack: Pair<Int, Int>? = null
    private var peekMove: android.animation.ValueAnimator? = null
    private val peekEnd = Runnable { unpeek() }
    /** Después de un aviso, si todavía le quedan minutos escondida y no hay nada más, vuelve al borde. */
    private val peekAgain = Runnable {
        if (peekActive() && current == null && queue.isEmpty() && quickView == null && !touching &&
            state.phase is FxPhase.None
        ) peekIn()
    }

    private fun peekActive() = prefs.isPro && prefs.peekUntil > System.currentTimeMillis()

    /**
     * Tirón a la derecha (pedido de Ariel, 12/12; Pro): se esconde en el borde derecho, asomando la
     * cabeza, por [PEEK_MS]. Si llega un aviso sale a darlo y después vuelve al borde. Tocarla la trae.
     */
    private fun hideAtEdge() {
        if (!prefs.isPro) {
            toast(getString(R.string.peek_pro))
            return
        }
        prefs.peekUntil = System.currentTimeMillis() + PEEK_MS
        toast(getString(R.string.peek_on))
        peekIn()
    }

    /** Va al borde y se asoma (si todavía le toca estar escondida). */
    private fun peekIn() {
        if (state.peeking || petView == null || hiddenNow || !peekActive()) return
        main.removeCallbacks(peekEnd)
        main.postDelayed(peekEnd, (prefs.peekUntil - System.currentTimeMillis()).coerceAtLeast(0L))
        peekBack = petParams.x to petParams.y
        state.sleeping = false
        state.peeking = true
        layoutLetters()
        moveTo(maxPetX(screenSize().first), petParams.y)
    }

    /** Escondida al girar la pantalla: vuelve a pegarse al borde (sin animación). */
    private fun toEdge() {
        peekBack = petParams.x to petParams.y
        petParams.x = maxPetX(screenSize().first)
    }

    /** Sale del borde y vuelve a su lugar (para dar un aviso o porque terminó). */
    private fun peekOut() {
        if (!state.peeking) return
        state.peeking = false
        val back = peekBack
        peekBack = null
        layoutLetters()
        if (back != null) moveTo(back.first, back.second)
    }

    /** Deja de estar escondida: la tocaron o pasaron los minutos. */
    private fun unpeek() {
        prefs.peekUntil = 0L
        main.removeCallbacks(peekEnd)
        main.removeCallbacks(peekAgain)
        lastActivity = System.currentTimeMillis()
        peekOut()
    }

    /** La lleva suave a ([x], [y]). */
    private fun moveTo(x: Int, y: Int) {
        peekMove?.cancel()
        val fromX = petParams.x
        val fromY = petParams.y
        peekMove = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
            duration = PEEK_MOVE_MS
            interpolator = android.view.animation.DecelerateInterpolator()
            addUpdateListener {
                val t = it.animatedValue as Float
                petParams.x = (fromX + (x - fromX) * t).roundToInt()
                petParams.y = (fromY + (y - fromY) * t).roundToInt()
                val v = petView?.takeIf { v -> v.isAttachedToWindow } ?: return@addUpdateListener
                runCatching { wm.updateViewLayout(v, petParams) }
                layoutFx()
            }
            start()
        }
    }

    /** "Pausar 1 hora" (notificación): se esconde y vuelve sola. */
    private fun pausePet() {
        val until = System.currentTimeMillis() + PAUSE_MS
        prefs.petPausedUntil = until
        AlertScheduler.schedulePetResume(this, until)
        toast(getString(R.string.pet_paused_toast))
        stopSelf()
    }

    /** Se levanta (o sigue despierta) y vuelve a contar el tiempo sin uso. */
    private fun wake() {
        lastActivity = System.currentTimeMillis()
        if (state.sleeping) state.sleeping = false
    }

    private var quickView: View? = null

    /** Recordatorio rápido: alto del teclado (px) y dónde va la mascota (px desde arriba de la pantalla). */
    private val quickIme = androidx.compose.runtime.mutableIntStateOf(0)
    private val quickPetTop = androidx.compose.runtime.mutableIntStateOf(0)
    /** Se está cerrando: ya sin cartita, solo la mascota volviendo a su lugar. */
    private val quickClosing = androidx.compose.runtime.mutableStateOf(false)
    /** Dónde estaba la mascota al abrirlo (borde de arriba, en la pantalla). */
    private var quickTop0 = 0
    /** Teclado según la ventana de la cartita (márgenes del sistema o lo que se achicó). */
    private var quickInset = 0
    private var quickJob: Job? = null

    /**
     * Recordatorio rápido flotante (tirón hacia abajo): una ventana propia que sí recibe el teclado,
     * con un texto y cuándo avisar. No abre la app.
     *
     * Mientras está abierto, la mascota se dibuja dentro de esta misma ventana y la de verdad queda
     * invisible (pedido de Ariel, 17/11). En algunos celulares (Xiaomi) el sistema sube la ventana de la
     * mascota cuando aparece el teclado: corregirla después se veía como un salto de ida y vuelta. Así
     * la mascota y la cartita se ubican juntas, en una ventana que el teclado no mueve:
     * - mitad de arriba de la pantalla: la mascota no se mueve;
     * - mitad de abajo: sube con la cartita lo que mide el teclado.
     */
    private fun showQuickNote() {
        if (quickView != null) return
        val petWindow = petView ?: return
        closeCurrent()
        val params = LayoutParams(
            LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT, LayoutParams.TYPE_APPLICATION_OVERLAY,
            // Sin FLAG_NOT_FOCUSABLE: tiene que poder escribir.
            LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT,
        ).apply {
            softInputMode = LayoutParams.SOFT_INPUT_STATE_VISIBLE or LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            // La cartita aparece sola (crece desde la mascota); sin la animación de diálogo.
            windowAnimations = R.style.PetWindowNoAnimation
        }
        // Dónde está la mascota de verdad en la pantalla (medido, no calculado): la cartita va a su lado.
        val at = IntArray(2).also(petWindow::getLocationOnScreen)
        quickTop0 = at[1]
        quickInset = 0
        quickIme.intValue = 0
        quickPetTop.intValue = at[1]
        quickClosing.value = false
        quickVoice.finish(null, null)
        quickVoice.result = null
        val mic = Voice.available(this)
        val spot = PetSpot(at[0], at[1], petParams.width, petParams.height, state.pet.mouthX)
        val look = PetLook(state.pet, state.coat, state.outfit.without(com.petnotifications.Slot.TOY), petParams.alpha)
        val who = state.pet.subject(this)
        val compose = ComposeView(this).apply {
            owner.attach(this)
            setContent {
                QuickNoteCard(
                    who = who,
                    pet = spot,
                    look = look,
                    petTop = quickPetTop,
                    ime = quickIme,
                    closing = quickClosing,
                    onShown = { if (quickView != null) hideRealPet(true) },
                    onResize = { quickInset = maxOf(quickInset, it) },
                    voice = quickVoice.takeIf { mic },
                    isPro = prefs.isPro,
                    onMic = ::onQuickMic,
                    onVoiceAction = ::onQuickVoiceAction,
                    onSave = { title, time -> saveQuickNote(title, time) },
                    onCancel = ::closeQuickNote,
                )
            }
        }
        val view = android.widget.FrameLayout(this).apply {
            // Compose busca al dueño del ciclo de vida en la raíz de la ventana.
            owner.attach(this)
            addView(compose, android.widget.FrameLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
            androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
                quickInset = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.ime()).bottom
                insets
            }
        }
        quickView = view
        runCatching { wm.addView(view, params) }.onFailure {
            quickView = null
            return
        }
        quickJob?.cancel()
        quickJob = scope.launch {
            while (quickView != null && !quickClosing.value) {
                delay(QUICK_SETTLE_MS)
                // El alto del teclado sale de la ventana de la cartita o de cuánto empujó el sistema a la mascota de verdad.
                val real = petView ?: break
                val pushed = quickTop0 - IntArray(2).also(real::getLocationOnScreen)[1]
                val ime = maxOf(quickInset, pushed).takeIf { it >= dp(QUICK_IME_MIN_DP) } ?: 0
                quickIme.intValue = ime
                val (_, sh) = screenSize()
                val lowerHalf = quickTop0 + petParams.height / 2 > sh / 2
                quickPetTop.intValue =
                    if (lowerHalf && ime > 0) (quickTop0 - ime).coerceAtLeast(statusBarHeight() + dp(8)) else quickTop0
            }
        }
    }

    // ---------------------------------------------------------------- dictado (Pro)

    private val quickVoice = VoiceState()

    private fun onQuickMic() {
        when {
            quickVoice.active -> VoiceActivity.stop()
            !prefs.isPro -> quickVoice.notice = VoiceNotice.PRO
            Voice.hasMic(this) -> startQuickVoice()
            else -> quickVoice.notice = if (prefs.micDenied) VoiceNotice.MIC_DENIED else VoiceNotice.ASK_MIC
        }
    }

    private fun onQuickVoiceAction(notice: VoiceNotice) {
        when (notice) {
            VoiceNotice.PRO -> {
                closeQuickNote()
                openPro()
            }
            VoiceNotice.ASK_MIC -> startQuickVoice()
            VoiceNotice.MIC_DENIED -> {
                closeQuickNote()
                Voice.openAppSettings(this)
            }
            else -> Unit
        }
    }

    private fun startQuickVoice() {
        VoiceActivity.start(
            this,
            VoiceActivity.Host(quickVoice) { asking ->
                // La cartita no puede tapar el cartel del permiso.
                quickView?.visibility = if (asking) View.INVISIBLE else View.VISIBLE
            },
        )
        scope.launch {
            delay(VOICE_START_MS)
            // La pantalla que escucha no llegó a abrirse (o el celular no la deja).
            if (quickVoice.phase == VoiceState.Phase.STARTING && quickView?.visibility == View.VISIBLE) {
                VoiceActivity.cancel()
                quickVoice.finish(null, VoiceNotice.UNAVAILABLE)
            }
        }
    }

    /**
     * Red de seguridad (al abrir la app y cada tanto): la mascota nunca queda invisible por el recordatorio
     * rápido. Si la cartita está escondida y ya no se pregunta el permiso, vuelve a verse; si no hay cartita,
     * se ve la mascota.
     */
    private fun ensureVisible() {
        val card = quickView
        when {
            card == null -> if (petView?.alpha != 1f) hideRealPet(false)
            card.visibility != View.VISIBLE && !VoiceActivity.isAsking -> card.visibility = View.VISIBLE
        }
    }

    /**
     * Abrir la app siempre trae a la mascota prendida (pedido de Ariel, 03/12): se sueltan los motivos para
     * estar escondida que pudieron quedar trabados y se arman de nuevo sus ventanas. No se toca lo que está
     * en uso (un aviso, la cartita, un arrastre) salvo que la mascota no se vea.
     */
    private fun onAppOpened() {
        // Con la app adelante no hay otra app a pantalla completa ni pantalla de llamada que tapar; si la
        // llamada sigue, se vuelve a esconder con el próximo cambio de modo de audio.
        fullscreen = false
        inCall = false
        updateHidden()
        // Escondida en el borde: abrir la app también la trae (como con la pausa).
        if (state.peeking || prefs.peekUntil > 0L) unpeek()
        ensureVisible()
        if (!petOnScreen() || (quickView == null && cardView == null && current == null && state.phase is FxPhase.None && !touching)) rebuildWindows()
        main.removeCallbacks(recheck)
        main.postDelayed(recheck, RECHECK_MS)
    }

    private val recheck = Runnable { if (!hiddenNow && !petOnScreen()) rebuildWindows() }

    /** La mascota (o la dibujada en la cartita) está puesta, visible y dentro de la pantalla. */
    private fun petOnScreen(): Boolean {
        val card = quickView
        if (card != null && !quickClosing.value) return card.isAttachedToWindow && (card.isShown || VoiceActivity.isAsking)
        val v = petView ?: return false
        if (!v.isAttachedToWindow || !v.isShown || v.alpha < 1f || v.width == 0) return false
        val at = IntArray(2).also(v::getLocationOnScreen)
        val (sw, sh) = screenSize()
        return at[0] > -v.width / 2 && at[0] < sw - v.width / 2 && at[1] > -v.height / 2 && at[1] < sh - v.height / 2
    }

    /** Ventanas reemplazadas: se sacan un instante después de poner las nuevas, para que no parpadee. */
    private val oldViews = mutableListOf<View>()

    private fun rebuildWindows() {
        Log.i(TAG, "Se arman de nuevo las ventanas de la mascota")
        quickJob?.cancel()
        VoiceActivity.cancel()
        oldViews += listOfNotNull(petView, fxView, lettersView, probeView, quickView)
        quickView?.let { runCatching { wm.removeView(it) } }
        quickView = null
        quickClosing.value = false
        touching = false
        addWindows()
        if (state.peeking) toEdge()
        petView?.visibility = if (hiddenNow) View.INVISIBLE else View.VISIBLE
        main.postDelayed({
            oldViews.forEach { runCatching { wm.removeView(it) } }
            oldViews.clear()
        }, REBUILD_OVERLAP_MS)
    }

    /** Esconde (o vuelve a mostrar) la mascota de verdad, con sus cartas y efectos, sin sacar sus ventanas. */
    private fun hideRealPet(hide: Boolean) {
        val alpha = if (hide) 0f else 1f
        petView?.alpha = alpha
        fxView?.alpha = alpha
        lettersView?.alpha = alpha
    }

    /**
     * Cierra el recordatorio rápido: saca la cartita y esconde el teclado, y la mascota dibujada vuelve a
     * su lugar. La ventana se saca recién cuando la mascota de verdad ya está otra vez ahí (el sistema la
     * suelta cuando el teclado se va), así no se ve ningún salto.
     */
    private fun closeQuickNote() {
        val open = quickView ?: return
        if (quickClosing.value) return
        quickClosing.value = true
        VoiceActivity.cancel()
        quickPetTop.intValue = quickTop0
        quickJob?.cancel()
        runCatching {
            getSystemService(android.view.inputmethod.InputMethodManager::class.java)?.hideSoftInputFromWindow(open.windowToken, 0)
            val lp = open.layoutParams as LayoutParams
            // Ya no escribe: el teclado se va. (Sin FLAG_NOT_TOUCHABLE: Android la volvería medio transparente.)
            lp.flags = lp.flags or LayoutParams.FLAG_NOT_FOCUSABLE
            wm.updateViewLayout(open, lp)
        }
        quickJob = scope.launch {
            var calm = 0
            var steps = 0
            delay(QUICK_BACK_MS) // lo que tarda la mascota dibujada en volver
            while (steps++ < QUICK_CLOSE_STEPS && calm < 2) {
                delay(QUICK_SETTLE_MS)
                val real = petView ?: break
                val off = IntArray(2).also(real::getLocationOnScreen)[1] - quickTop0
                calm = if (kotlin.math.abs(off) <= 2) calm + 1 else 0
            }
            hideRealPet(false)
            delay(QUICK_SETTLE_MS) // un cuadro con las dos, para que no parpadee
            runCatching { wm.removeView(open) }
            quickView = null
            quickClosing.value = false
        }
    }

    private fun saveQuickNote(title: String, at: Long) {
        closeQuickNote()
        wake()
        state.bounceTick++
        scope.launch {
            withContext(Dispatchers.IO) {
                val r = com.petnotifications.data.Reminder(title = title, note = "", timeMillis = at, repeat = Repeat.NONE.name, fired = false)
                val saved = r.copy(id = dao.insert(r))
                AlertScheduler.schedule(this@PetOverlayService, saved)
                com.petnotifications.calendar.CalendarSave.save(this@PetOverlayService, saved)
            }
            val time = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(at))
            toast(getString(R.string.quick_saved, time))
        }
    }

    private var upcomingJob: Job? = null

    /** Muestra el panel de próximos avisos (si no hay un aviso en el globo). Se cierra solo a los 12 s. */
    private fun showUpcoming(preview: UpcomingStyle? = null) {
        if (current != null || hiddenNow) return
        upcomingJob?.cancel()
        upcomingJob = scope.launch {
            var items = withContext(Dispatchers.IO) { upcomingItems() }
            if (current != null) return@launch
            if (preview != null && items.isEmpty()) {
                items = sampleUpcoming(listOf(R.string.upcoming_sample_1, R.string.upcoming_sample_2, R.string.upcoming_sample_3).map(::getString))
            }
            state.phase = FxPhase.Upcoming(items, SystemClock.uptimeMillis(), preview ?: prefs.upcomingStyle, preview != null)
            layoutFx()
            delay(if (preview != null) UPCOMING_PREVIEW_MS else UPCOMING_MS)
            closeUpcoming()
        }
    }

    private fun closeUpcoming() {
        if (state.phase !is FxPhase.Upcoming) return
        state.phase = FxPhase.None
        layoutFx()
    }

    /** Recordatorios y eventos de los próximos 7 días, los 3 primeros. */
    private suspend fun upcomingItems(limit: Int = UPCOMING_MAX): List<UpcomingItem> {
        val now = System.currentTimeMillis()
        val until = now + 7 * Prefs.DAY_MS
        val reminders = dao.pending().filter { it.timeMillis in now..until }
            .map { UpcomingItem(it.timeMillis, it.title, calendar = false) }
        val events = if (prefs.calendarEnabled && CalendarSource.hasPermission(this)) {
            runCatching {
                CalendarSource.alertsBetween(this, now, until, 0, prefs.calendarIds, now)
                    .map { UpcomingItem(it.eventBegin ?: now, it.title, calendar = true) }
            }.getOrDefault(emptyList())
        } else emptyList()
        return (reminders + events).sortedBy { it.at }.take(limit)
    }

    /**
     * Arrastrar = mover; tirón rápido = gesto; toques = gestos; mantener apretado = abrir la app.
     *
     * La mascota sigue siempre al dedo; si fue un tirón o un arrastre se decide al soltar (pedido de Ariel,
     * 02/12). Decidirlo al empezar obligaba a elegir: o el arrastre salía a los tirones o se perdía el gesto.
     * - tirón: movimiento corto ([FLICK_MAX_MS], [FLICK_MAX_DP]) que se suelta con impulso: hace la acción y
     *   la mascota vuelve sola a su lugar;
     * - rápido y soltado con impulso pero más largo que un tirón (hasta [SCROLL_MAX_MS]): era un scroll que
     *   empezó sobre ella; vuelve a su lugar, sin acción;
     * - lo demás (despacio, frenando antes de soltar, o después de una pausa apretada): arrastre, queda ahí.
     */
    private inner class PetTouchListener : View.OnTouchListener {
        private var downX = 0f
        private var downY = 0f
        private var startX = 0
        private var startY = 0
        private var dragging = false
        /** El dedo se movió más que un toque. */
        private var moved = false
        private var longFired = false
        private var velocity: VelocityTracker? = null
        /** Desplazamiento que se le está aplicando a la mascota (px), respecto de donde empezó el toque. */
        private var curX = 0f
        private var curY = 0f
        /** Al empezar el arrastre: distancia (px) entre la mascota y el dedo, que se cierra de a poco. */
        private var gapX = 0f
        private var gapY = 0f
        /** Parte de esa distancia que todavía falta cerrar (1 → 0). */
        private var gapLeft = 0f
        private var lastDx = 0f
        private var lastDy = 0f
        private var catchUp: android.animation.ValueAnimator? = null
        /** El dedo arrancó después de una pausa con la mascota apretada: es un arrastre, a cualquier velocidad. */
        private var movedLate = false
        /** Cuándo empezó a moverse el dedo: el rato que estuvo apoyado quieto no cuenta para el tirón. */
        private var moveStart = 0L
        private var lastMoveAt = 0L
        /** Velocidad en el último movimiento (dp/s). */
        private var lastSpeed = 0f
        private var settle: android.animation.ValueAnimator? = null
        private var view: View? = null

        /** La velocidad se mide con las coordenadas de la pantalla (la ventana de la mascota se mueve). */
        private fun track(e: MotionEvent) {
            val copy = MotionEvent.obtain(e).apply { setLocation(e.rawX, e.rawY) }
            (velocity ?: VelocityTracker.obtain().also { velocity = it }).addMovement(copy)
            copy.recycle()
        }

        private fun speedDp(): Float {
            val vt = velocity ?: return 0f
            vt.computeCurrentVelocity(1000)
            return hypot(vt.xVelocity, vt.yVelocity) / resources.displayMetrics.density
        }

        private fun place(x: Float, y: Float) {
            curX = x
            curY = y
            petParams.x = startX + x.roundToInt()
            petParams.y = startY - y.roundToInt()
            clampPet()
            // Si se fue en pleno movimiento (pausa), la ventana ya no está.
            val v = view?.takeIf { it === petView && it.isAttachedToWindow } ?: return
            runCatching { wm.updateViewLayout(v, petParams) }
            layoutFx()
        }

        /** Vuelve suave a donde estaba (después de inclinarse en un tirón). */
        private fun settleBack() {
            val fromX = curX
            val fromY = curY
            if (fromX == 0f && fromY == 0f) return
            settle = android.animation.ValueAnimator.ofFloat(1f, 0f).apply {
                duration = SETTLE_MS
                interpolator = android.view.animation.DecelerateInterpolator()
                addUpdateListener { place(fromX * (it.animatedValue as Float), fromY * (it.animatedValue as Float)) }
                start()
            }
        }

        private fun follow() = place(lastDx - gapX * gapLeft, lastDy - gapY * gapLeft)

        /** Empieza el arrastre: la mascota acompaña al dedo y alcanza la distancia que le falta en [CATCH_UP_MS]. */
        private fun startDrag(dx: Float, dy: Float) {
            // Escondida: arrastrarla la saca del borde y queda donde la suelten.
            if (state.peeking) {
                prefs.peekUntil = 0L
                main.removeCallbacks(peekEnd)
                main.removeCallbacks(peekAgain)
                peekMove?.cancel()
                peekBack = null
                state.peeking = false
                layoutLetters()
            }
            dragging = true
            lastDx = dx
            lastDy = dy
            gapX = dx - curX
            gapY = dy - curY
            if (hypot(gapX, gapY) < 1f) {
                gapLeft = 0f
                follow()
                return
            }
            gapLeft = 1f
            catchUp = android.animation.ValueAnimator.ofFloat(1f, 0f).apply {
                duration = CATCH_UP_MS
                interpolator = android.view.animation.DecelerateInterpolator()
                addUpdateListener {
                    gapLeft = it.animatedValue as Float
                    if (dragging) follow()
                }
                start()
            }
        }

        private val slop = ViewConfiguration.get(this@PetOverlayService).scaledTouchSlop
        private val longPress = Runnable {
            longFired = true
            state.bounceTick++
            openApp(null)
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouch(v: View, e: MotionEvent): Boolean {
            view = v
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    settle?.cancel()
                    catchUp?.cancel()
                    touching = true
                    lastActivity = System.currentTimeMillis()
                    moveStart = e.eventTime
                    lastMoveAt = e.eventTime
                    downX = e.rawX
                    downY = e.rawY
                    startX = petParams.x
                    startY = petParams.y
                    curX = 0f
                    curY = 0f
                    dragging = false
                    moved = false
                    gapLeft = 0f
                    movedLate = false
                    lastSpeed = 0f
                    longFired = false
                    velocity?.clear()
                    track(e)
                    main.postDelayed(longPress, LONG_PRESS_MS)
                }
                MotionEvent.ACTION_MOVE -> {
                    track(e)
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    // Con el dedo quieto no llegan eventos: si hubo una pausa, el movimiento empieza recién acá.
                    if (!moved && e.eventTime - lastMoveAt > STILL_MS) {
                        moveStart = if (e.historySize > 0) e.getHistoricalEventTime(0) else e.eventTime
                    }
                    lastSpeed = speedDp()
                    lastMoveAt = e.eventTime
                    if (!moved) {
                        if (hypot(dx, dy) > slop) {
                            moved = true
                            movedLate = e.eventTime - e.downTime >= HOLD_DRAG_MS
                            main.removeCallbacks(longPress)
                            startDrag(dx, dy)
                        } else if (hypot(dx, dy) <= slop / 2f) {
                            // Todavía quieto (o temblando): el tirón se cuenta desde que arranca.
                            moveStart = e.eventTime
                        }
                    } else {
                        lastDx = dx
                        lastDy = dy
                        follow()
                    }
                }
                MotionEvent.ACTION_UP -> {
                    main.removeCallbacks(longPress)
                    track(e)
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (dragging) {
                        val took = e.eventTime - moveStart
                        // Al levantar el dedo la velocidad medida puede caer: vale la del último movimiento, si fue recién.
                        val recent = if (e.eventTime - lastMoveAt <= RELEASE_GAP_MS) lastSpeed else 0f
                        val thrown = !movedLate && maxOf(speedDp(), recent) >= FLICK_MIN_SPEED_DP
                        val far = hypot(dx, dy)
                        catchUp?.cancel()
                        if (thrown && took <= SCROLL_MAX_MS) {
                            // Con la mascota pegada al borde el dedo tiene poco lugar: alcanza con un recorrido corto.
                            // Arriba la esconde y a la derecha la silencia: piden un tirón más claro, para que no salga sin querer.
                            val strict = if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) dx > 0 else dy < 0
                            val clear = !strict || took <= STRICT_MAX_MS && maxOf(speedDp(), recent) >= STRICT_MIN_SPEED_DP
                            // Abajo e izquierda no esconden ni silencian nada: aceptan un tirón más largo y
                            // menos rápido (en el Xiaomi rebotaba sin abrir la nota rápida, 09/12).
                            val maxMs = if (strict) FLICK_MAX_MS else LOOSE_FLICK_MAX_MS
                            val maxDp = if (strict) FLICK_MAX_DP else LOOSE_FLICK_MAX_DP
                            val flick = clear && took <= maxMs && far >= dp(FLICK_MIN_DP) && far <= dp(maxDp)
                            dragging = false
                            settleBack()
                            val farDp = (far / resources.displayMetrics.density).roundToInt()
                            Log.i(TAG, "Tirón: ${took} ms, ${farDp} dp, ${maxOf(speedDp(), recent).roundToInt()} dp/s, estricto=$strict, vale=$flick")
                            if (flick) onFlick(dx, dy)
                            // En las versiones de prueba: por qué un tirón no hizo nada.
                            else if (com.petnotifications.BuildConfig.OWNER_TOOLS) {
                                toast("Tirón sin acción: $took ms, $farDp dp" + if (strict && !clear) " (arriba/derecha piden más rápido)" else "")
                            }
                            touching = false
                            return true
                        }
                        if (gapLeft > 0f) {
                            gapLeft = 0f
                            place(dx, dy)
                        }
                        wake()
                        savePosition()
                    } else if (!longFired) {
                        // Dormida, el primer toque solo la despierta.
                        // Con un aviso o el panel en pantalla, tocar la mascota los cierra.
                        if (state.peeking) unpeek()
                        else if (closeCurrent()) Unit
                        else if (state.sleeping) wake() else registerTap()
                    }
                    touching = false
                }
                MotionEvent.ACTION_CANCEL -> {
                    main.removeCallbacks(longPress)
                    velocity?.clear()
                    // Si el sistema corta un arrastre, la mascota se queda donde iba: se guarda para que no salte después.
                    catchUp?.cancel()
                    if (dragging) savePosition() else settleBack()
                    dragging = false
                    touching = false
                }
                // Toque en cualquier otro lado de la pantalla: el usuario está usando el celular, así
                // que no se acuesta (no la levanta si ya duerme; para eso hay que tocarla).
                MotionEvent.ACTION_OUTSIDE -> if (!state.sleeping) lastActivity = System.currentTimeMillis()
            }
            return true
        }
    }

    // ---------------------------------------------------------------- avisos

    /** Avisos que la mascota ya dijo en esta sesión: al desbloquear no se repiten dos veces. */
    private val shownKeys = mutableSetOf<String>()
    private var unlockRegistered = false

    /**
     * Al desbloquear, la mascota repite los avisos que sonaron con la pantalla apagada y siguen sin
     * atender (su notificación sigue ahí). Tocar "Hecho" o el globo los saca.
     */
    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!inDnd()) wake()
            repeatUnattended()
            scope.launch {
                delay(UNLOCK_GREET_DELAY_MS)
                greetOnUnlock()
            }
            // Lo que se ganó con el celular bloqueado (por ejemplo, "Listo" en la notificación) se festeja ahora.
            scheduleCelebrate(UNLOCK_CELEBRATE_DELAY_MS)
        }
    }

    /** Repite (según la opción "Al desbloquear") los avisos que sonaron sin que la mascota los dijera. */
    private fun repeatUnattended() {
        if (hiddenNow) return
        getSystemService(NotificationManager::class.java).activeNotifications
                .filter { AlertNotifier.isLoudChannel(it.notification.channelId) }
                .sortedBy { it.postTime }
                .mapNotNull { it.notification.extras.toPetAlert() }
                .filter { it.key !in shownKeys }
                .let { pending ->
                    val limit = prefs.unlockRepeat
                    if (limit == Prefs.UNLOCK_REPEAT_ALL) pending else pending.takeLast(limit.coerceAtLeast(0))
                }
                .forEach {
                    // Ya sonó con la notificación: la mascota lo repite callada.
                    silentKeys += it.key
                    enqueue(it)
                }
    }

    /** Avisos que ya sonaron por notificación: al mostrarlos, la mascota no vuelve a sonar. */
    private val silentKeys = HashSet<String>()

    // ---------------------------------------------------------------- vida propia

    /**
     * Para que no parezca un dibujo quieto, cada tanto hace algo sola: mira a los costados, se da
     * vuelta, se estira, bosteza, gira la cabeza, tira un corazón, mueve la cola o da una vuelta,
     * siempre en su lugar. Cada cuánto lo elige el usuario ("Qué tan inquieta es"). Solo con la pantalla
     * prendida y desbloqueada, despierta y sin nada abierto; no cuenta como uso (igual se duerme).
     */
    private fun startLife() {
        scope.launch {
            while (isActive) {
                val (from, to) = when (prefs.liveliness) {
                    Prefs.LIVELY_CALM -> 60_000L to 120_000L
                    Prefs.LIVELY_ACTIVE -> 15_000L to 30_000L
                    else -> 30_000L to 60_000L
                }
                delay(Random.nextLong(from, to))
                if (canLive()) live()
            }
        }
    }

    private var touching = false
    private var lastLife: Trick? = null

    private fun canLive(): Boolean =
        petView?.visibility == View.VISIBLE && !hiddenNow && !state.sleeping && !touching && !state.peeking &&
            current == null && queue.isEmpty() && state.phase is FxPhase.None && state.card == null &&
            quickView == null && canShowAlert(this)

    /**
     * Algo corto en su lugar (sin moverse de donde la dejó el usuario): mirar a los costados girando el
     * cuerpo, girar solo la cabeza, darse vuelta, la vuelta de 360°, tirar un corazón, mover la cola,
     * bostezar, estirarse, sacudirse...
     */
    private fun live() {
        val pet = state.pet
        val options = buildList {
            addAll(listOf(Trick.LOOK, Trick.LOOK, Trick.PEEK, Trick.STRETCH, Trick.YAWN, Trick.SIT, Trick.HOP, Trick.SHAKE, Trick.WAG, Trick.WAG))
            // Girar solo la cabeza (sentada): las de cuatro patas (ver PetModel.hasHead).
            if (PetModel.hasHead(pet)) addAll(listOf(Trick.HEAD, Trick.HEAD, Trick.HEAD))
            if (Bond.knows(this@PetOverlayService, Bond.Reward.PAW)) add(Trick.PAW)
        }.filter { it != lastLife }
        // Con la pelotita, de vez en cuando juega con ella.
        if (state.outfit.toy != null && Random.nextInt(5) == 0) {
            lastLife = null
            playBall()
            return
        }
        when (Random.nextInt(8)) {
            // La vuelta de 360° (la de los 2 toques).
            0 -> {
                lastLife = null
                state.spinTick++
            }
            // Tira un corazón (como cuando la mimás) y mueve la cola.
            1 -> {
                lastLife = null
                state.hearts.add(SystemClock.uptimeMillis())
                layoutFx()
                state.play(Trick.WAG)
            }
            else -> {
                val t = options.random()
                lastLife = t
                state.play(t)
            }
        }
    }

    // ---------------------------------------------------------------- vínculo

    /** "+1" que sube desde la mascota al sumar un corazón con "Listo". */
    private fun plusOne() {
        if (hiddenNow) return
        state.plusOnes.add(SystemClock.uptimeMillis())
        layoutFx()
    }

    private var celebrateJob: Job? = null
    private var cardJob: Job? = null
    private var cardView: ComposeView? = null
    private var lastWagAt = 0L

    /** Revisa en un ratito si hay algo para festejar (así primero se ve el "+1"). */
    private fun scheduleCelebrate(delayMs: Long = CELEBRATE_DELAY_MS) {
        celebrateJob?.cancel()
        celebrateJob = scope.launch {
            delay(delayMs)
            maybeCelebrate()
        }
    }

    /**
     * Festeja un truco recién aprendido, en el momento: un papelito sobre la mascota ("¡Aprendí a dar la
     * patita!") con "¡A ver!" y "Después". Nunca encima de un aviso, ni con la pantalla bloqueada, en No
     * molestar o con los avisos en silencio (espera al siguiente desbloqueo). Con la app abierta lo
     * muestra la app. Los accesorios, el juguete y los resúmenes los festeja la app cuando se abre.
     * El regalo de temporada sí lo entrega ella (por si no abre la app en esos días) y lo anuncia con
     * otro papelito: "¡Me trajeron un regalo!" y "¡A ver!" abre la app, que lo festeja.
     */
    private fun maybeCelebrate() {
        if (state.card != null || current != null || queue.isNotEmpty() || state.phase !is FxPhase.None) return
        if (!canShowAlert(this) || inDnd() || prefs.muted || appVisible) return
        val trick = Bond.pendingTrick(this) ?: return maybeTellGift()
        Bond.markCelebrated(this, Bond.Celebration.Earned(trick))
        wake()
        val card = BondCard.Trick(
            SystemClock.uptimeMillis(), getString(trick.won), getString(Bond.trickHow(trick)),
            getString(R.string.bond_see_it), getString(R.string.bond_later),
        )
        // Se pone contenta y le salen corazoncitos en abanico.
        state.play(Trick.CHEER)
        heartFan(5)
        showCard(card, CARD_MS) { primary -> if (primary) showReward(trick) }
    }

    private fun maybeTellGift() {
        Outfit.giveSeasonGifts(this)
        val gift = Outfit.giftToTell(this) ?: return
        Outfit.markGiftTold(this, gift)
        wake()
        val card = BondCard.Trick(
            SystemClock.uptimeMillis(), getString(R.string.gift_tell_title), getString(R.string.gift_tell_body),
            getString(R.string.bond_see_it), getString(R.string.bond_later),
        )
        state.play(Trick.CHEER)
        heartFan(5)
        showCard(card, CARD_MS, onTap = { openApp(null) }) { primary -> if (primary) openApp(null) }
    }

    /**
     * Juega con la pelotita, que solo se ve mientras tanto (pedido de Ariel, 10/11): llega rebotando y la
     * mira; cuando le llega a los pies la empuja con un saltito, la pelotita se va rebotando y ella mueve
     * la cola. Los tiempos van con la animación de PetViews (llega en ~1,65 s, sale a los ~1,9 s).
     */
    private fun playBall() {
        if (state.outfit.toy == null) return
        state.ballTick++
        state.play(Trick.LOOK)
        main.postDelayed({ if (!state.sleeping) state.play(Trick.HOP) }, 1_550)
        main.postDelayed({ if (!state.sleeping) state.play(Trick.WAG) }, 3_000)
    }

    private fun heartFan(n: Int) {
        val now = SystemClock.uptimeMillis()
        repeat(n) { i ->
            main.postDelayed({
                state.hearts.add(now + i)
                layoutFx()
            }, i * 120L)
        }
    }

    /** "¡A ver!": hace el truco, juega con la pelotita o festeja el premio si es un accesorio. */
    private fun showReward(reward: Bond.Reward) {
        if (hiddenNow) return
        wake()
        when (reward) {
            Bond.Reward.PAW -> state.play(Trick.PAW)
            Bond.Reward.DANCE -> state.play(Trick.DANCE)
            Bond.Reward.BALL -> playBall()
            else -> {
                state.play(Trick.CHEER)
                heartFan(3)
            }
        }
    }

    /** Al desbloquear: saludo de buenos días (una vez por día) o, si no, mueve la cola (como mucho cada 1 h). */
    private suspend fun greetOnUnlock() {
        if (hiddenNow || inDnd() || current != null || queue.isNotEmpty() || !canShowAlert(this)) return
        if (morningDue()) {
            morning(force = false)
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastWagAt >= WAG_EVERY_MS) {
            lastWagAt = now
            state.play(Trick.WAG)
        }
    }

    /** Primer desbloqueo del día después del horario de No molestar (o de las 6:00), antes del mediodía. */
    private fun morningDue(): Boolean {
        if (Bond.greetedToday(this)) return false
        val cal = Calendar.getInstance()
        val minute = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val start = if (prefs.sleepAtBedtime) prefs.bedtimeEndMin else MORNING_START_MIN
        val end = if (start < NOON_MIN) NOON_MIN else start + 3 * 60
        return minute in start until end
    }

    /**
     * "¡Buen día!": la onomatopeya (sin voz si los avisos están en silencio) y el papelito de los avisos,
     * al costado de la mascota, con lo que hay hoy. Tocarlo abre la app; se va solo a los 6 s.
     */
    private suspend fun morning(force: Boolean) {
        if (!force) Bond.markGreeted(this)
        val now = System.currentTimeMillis()
        val endOfDay = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
        }.timeInMillis
        val today = withContext(Dispatchers.IO) { upcomingItems(limit = Int.MAX_VALUE) }.count { it.at in now..endOfDay }
        state.talking = true
        state.phase = FxPhase.Sound(state.pet.sound(this), SystemClock.uptimeMillis())
        layoutFx()
        chirp(state.pet, alert = false)
        delay(SOUND_MS)
        state.talking = false
        if (state.phase is FxPhase.Sound) {
            state.phase = FxPhase.None
            layoutFx()
        }
        val text = when (today) {
            0 -> getString(R.string.bond_morning_none)
            1 -> getString(R.string.bond_morning_one)
            else -> getString(R.string.bond_morning_some, today)
        }
        // Mismo papelito que el segundo paso de un aviso, al costado de la mascota (pedido de Ariel,
        // 16/11: el saludo tiene que usar una de las formas de los avisos). "¡Buen día!" va donde va la hora.
        if (state.phase !is FxPhase.None || current != null || quickView != null) return
        val cut = text.indexOf("! ").takeIf { it > 0 }
        val id = SystemClock.uptimeMillis()
        state.phase = FxPhase.Peek(
            null, id, head = if (cut != null) text.substring(0, cut + 1) else null,
            text = if (cut != null) text.substring(cut + 2) else text,
        )
        bubbleHeightPx = 0
        slipWidthPx = 0
        layoutFx()
        scope.launch {
            delay(MORNING_CARD_MS)
            if ((state.phase as? FxPhase.Peek)?.id == id) closeGreeting()
        }
    }

    /** Saca el papelito del saludo de buenos días, si está. */
    private fun closeGreeting(): Boolean {
        val peek = state.phase as? FxPhase.Peek ?: return false
        if (peek.alert != null) return false
        state.phase = FxPhase.None
        layoutFx()
        return true
    }

    /** Baile suelto de vez en cuando (máximo 2 por día), nunca con un aviso abierto. */
    private fun maybeRandomDance() {
        if (!Bond.knows(this, Bond.Reward.DANCE) || state.sleeping || state.peeking || current != null || queue.isNotEmpty()) return
        if (state.phase !is FxPhase.None || state.card != null || !canShowAlert(this) || inDnd()) return
        if (Bond.dancesToday(this) >= 2 || Random.nextInt(RANDOM_DANCE_ODDS) != 0) return
        Bond.markDance(this)
        state.play(Trick.DANCE)
    }

    /** Tarjeta flotante centrada arriba (ventana propia que solo recibe toques sobre la tarjeta). */
    private fun showCard(card: BondCard, autoCloseMs: Long, onTap: () -> Unit = {}, onButton: (primary: Boolean) -> Unit) {
        closeCard()
        state.card = card
        val view = ComposeView(this).apply {
            owner.attach(this)
            setContent {
                state.card?.let {
                    BondCardContent(
                        it,
                        // Se cierra después de terminar de procesar el toque (sacar la ventana en
                        // medio de su propio clic puede perder la acción).
                        CardActions(
                            onPrimary = { main.post { closeCard(); onButton(true) } },
                            onSecondary = { main.post { closeCard(); onButton(false) } },
                            onTap = { main.post { closeCard(); onTap() } },
                        ),
                    )
                }
            }
        }
        val lp = LayoutParams(
            LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, LayoutParams.TYPE_APPLICATION_OVERLAY,
            LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCH_MODAL, PixelFormat.TRANSLUCENT,
        ).apply {
            if (card is BondCard.Trick) {
                // El papelito del truco, encima de la mascota (o debajo, si no entra arriba).
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                val above = petParams.y + petParams.height + dp(4)
                val roomAbove = resources.displayMetrics.heightPixels - statusBarHeight() - above
                y = if (roomAbove >= dp(TRICK_PAPER_DP)) above else (petParams.y - dp(TRICK_PAPER_DP)).coerceAtLeast(dp(8))
            } else {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = statusBarHeight() + dp(8)
            }
        }
        runCatching { wm.addView(view, lp) }.onSuccess { cardView = view }
        cardJob = scope.launch {
            delay(autoCloseMs)
            closeCard()
        }
    }

    private fun closeCard() {
        cardJob?.cancel()
        cardJob = null
        state.card = null
        cardView?.let { runCatching { wm.removeView(it) } }
        cardView = null
    }

    // ---------------------------------------------------------------- llamadas

    /**
     * Durante una llamada (o mientras suena una entrante) la mascota se esconde para no tapar la
     * pantalla de atender ni la de la llamada, y no habla. Se detecta con el modo de audio del
     * sistema, que no requiere el permiso del teléfono (READ_PHONE_STATE).
     */
    private var inCall = false
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private val modeListener: Any? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AudioManager.OnModeChangedListener { mode -> main.post { onAudioMode(mode) } }
        } else null
    }

    private fun watchCalls() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            audio.addOnModeChangedListener(mainExecutor, modeListener as AudioManager.OnModeChangedListener)
        }
        onAudioMode(audio.mode)
    }

    private fun unwatchCalls() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { audio.removeOnModeChangedListener(modeListener as AudioManager.OnModeChangedListener) }
        }
    }

    private fun onAudioMode(mode: Int) {
        val call = mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_IN_COMMUNICATION ||
            mode == AudioManager.MODE_RINGTONE
        if (call == inCall) return
        inCall = call
        updateHidden()
    }

    // ---------------------------------------------------------------- pantalla completa

    /**
     * Otra app a pantalla completa (video, juego, cámara): la mascota se esconde. Se detecta con una
     * ventana "sonda" invisible de 1 px de ancho y todo el alto, que recibe del sistema si la barra
     * de estado está visible. Es totalmente transparente y no recibe toques, así que no molesta.
     * (El teclado abierto de otra app no se puede detectar así: Android solo se lo avisa a esa app.)
     */
    private var fullscreen = false
    private var probeView: View? = null

    private fun addFullscreenProbe() {
        val probe = View(this)
        probe.setOnApplyWindowInsetsListener { _, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                onFullscreen(!insets.isVisible(android.view.WindowInsets.Type.statusBars()))
            }
            insets
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            @Suppress("DEPRECATION")
            probe.setOnSystemUiVisibilityChangeListener { vis ->
                onFullscreen(vis and View.SYSTEM_UI_FLAG_FULLSCREEN != 0)
            }
        }
        val lp = LayoutParams(
            1, LayoutParams.MATCH_PARENT, LayoutParams.TYPE_APPLICATION_OVERLAY,
            BASE_FLAGS or LayoutParams.FLAG_NOT_TOUCHABLE or LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.START or Gravity.TOP
            alpha = 0f
            windowAnimations = R.style.PetWindowNoAnimation
        }
        runCatching { wm.addView(probe, lp) }.onSuccess { probeView = probe }
    }

    private fun onFullscreen(value: Boolean) {
        if (value == fullscreen) return
        fullscreen = value
        updateHidden()
    }

    /** Escondida por una llamada o por otra app a pantalla completa (si el usuario lo dejó activado). */
    private fun updateHidden() {
        val hide = inCall || (fullscreen && prefs.hideInFullscreen)
        if (hide == hiddenNow) return
        hiddenNow = hide
        petView?.visibility = if (hide) View.INVISIBLE else View.VISIBLE
        layoutFx()
        // Al volver, repite lo que sonó mientras estaba escondida y nadie atendió.
        if (!hide) repeatUnattended()
    }

    private fun enqueue(alert: PetAlert) {
        if (current?.key == alert.key || queue.any { it.key == alert.key }) return
        // Vuelve a avisar (pospuesto o repetición): la carta de ese aviso ya no hace falta.
        removeLettersFor(alert.key)
        lastActivity = System.currentTimeMillis()
        queue.addLast(alert)
        if (current == null) showNext()
    }

    private fun showNext() {
        val alert = queue.removeFirstOrNull() ?: return
        current = alert
        shownKeys += alert.key
        showJob = scope.launch {
            // 0) Si estaba escondida en el borde, sale (y vuelve a esconderse al terminar).
            if (state.peeking) {
                peekOut()
                delay(PEEK_MOVE_MS + 120)
            }
            // Si estaba dormida, primero se despierta y se para
            if (state.sleeping) {
                state.sleeping = false
                delay(WAKE_MS)
            }
            // 1) Onomatopeya en su globo, al costado de la boca; la mascota se queda quieta.
            state.who = state.pet.subject(this@PetOverlayService)
            state.phase = FxPhase.Call(alert, callWord(state.pet.sound(this@PetOverlayService)), SystemClock.uptimeMillis(), CALL_MS)
            layoutFx()
            if (!silentKeys.remove(alert.key)) chirp(state.pet)
            delay(CALL_MS)
            // 2) Solo el mensaje, en un globito al costado; la tarjeta completa se abre al tocarlo.
            state.phase = FxPhase.Peek(alert, SystemClock.uptimeMillis())
            slipWidthPx = 0
            bubbleHeightPx = 0 // Se mide de nuevo en la ventana alta: este texto puede ocupar más líneas.
            layoutFx()
            autoHideMs()?.let {
                delay(it)
                leaveUnattended(alert)
            }
        }
    }

    private fun autoHideMs(): Long? = if (prefs.autoHide) prefs.autoHideSeconds * 1000L else null

    /** Se abre la tarjeta con el aviso: se tocó el globito con el mensaje o la onomatopeya. */
    private fun openCard(alert: PetAlert) {
        showJob?.cancel()
        state.talking = false
        val autoHideMs = autoHideMs()
        state.phase = FxPhase.Bubble(alert, autoHideMs, hint())
        layoutFx()
        if (autoHideMs != null) showJob = scope.launch {
            delay(autoHideMs)
            leaveUnattended(alert)
        }
    }

    /**
     * Se fue sin respuesta (se escondió sola): queda una carta pendiente a sus pies. La notificación y las
     * repeticiones siguen como estaban; si vuelve a avisar, la carta se saca.
     */
    private fun leaveUnattended(alert: PetAlert) {
        if (current?.key != alert.key) return
        if (alert.source != PetAlert.Source.APP) addLetter(LetterKind.PENDING, alert)
        finishCurrent()
    }

    // ---------------------------------------------------------------- cartas

    private fun addLetter(kind: LetterKind, alert: PetAlert) {
        state.letters.removeAll { LetterStore.sameAlert(it.alert, alert) || (kind == LetterKind.PHRASE && it.kind == LetterKind.PHRASE) }
        val id = maxOf(System.currentTimeMillis(), (state.letters.maxOfOrNull { it.id } ?: 0L) + 1)
        state.letters.add(Letter(id, kind, alert, System.currentTimeMillis()))
        LetterStore.save(prefs, state.letters)
        layoutFx()
    }

    private fun removeLetter(letter: Letter) {
        if (state.letters.removeAll { it.id == letter.id }) {
            LetterStore.save(prefs, state.letters)
            layoutFx()
        }
    }

    private fun removeLettersFor(key: String) {
        val probe = PetAlert(key, "", "", PetAlert.Source.LOCAL)
        if (state.letters.removeAll { LetterStore.sameAlert(it.alert, probe) }) {
            LetterStore.save(prefs, state.letters)
            layoutFx()
        }
    }

    /** Tocó las cartas: se abre la de arriba (si ya había una abierta, se cierra). */
    private fun openLetter() {
        val phase = state.phase
        if (phase is FxPhase.Bubble && phase.letter != null) {
            finishCurrent()
            return
        }
        if (current != null) return
        if (phase is FxPhase.Upcoming) closeUpcoming()
        val letter = state.letters.lastOrNull() ?: return
        lastActivity = System.currentTimeMillis()
        state.sleeping = false
        state.who = state.pet.subject(this)
        current = letter.alert
        state.phase = FxPhase.Bubble(letter.alert, null, hint(), letter)
        layoutFx()
    }

    /**
     * Frase amigable (carta de frase): la deja a sus pies sin sonido y mueve la cola. Nunca en el horario
     * de No molestar ni con el celular bloqueado.
     */
    private fun maybeFriendly() {
        val now = System.currentTimeMillis()
        if (hiddenNow || inDnd(now) || !canShowAlert(this)) return
        if (!FriendlyPhrases.due(prefs, now)) return
        FriendlyPhrases.markShown(prefs, now)
        val text = FriendlyPhrases.pick(this, prefs)
        addLetter(LetterKind.PHRASE, PetAlert(key = "friendly:$now", title = "", body = text, source = PetAlert.Source.APP))
        if (!state.sleeping && current == null) state.play(Trick.WAG)
    }

    // ---------------------------------------------------------------- hora de dormir

    /**
     * Se duerme tras [Prefs.sleepIdleHours] sin avisos ni mimos, o en el horario de sueño del
     * usuario (ahí basta un ratito quieta, así un toque la despierta sin que se vuelva a dormir enseguida).
     */
    /**
     * Fuera del horario de No molestar se acuesta a dormir tras [IDLE_SLEEP_MS] sin uso (sin tocarla,
     * sin tocar la pantalla, sin avisos). En el horario de No molestar duerme siempre: un aviso o un
     * toque la despiertan y al ratito ([DND_GRACE_MS]) se vuelve a dormir.
     */
    private fun evaluateSleep() {
        if (current != null || queue.isNotEmpty() || state.peeking) return
        val now = System.currentTimeMillis()
        val idle = now - lastActivity
        val sleepy = if (inDnd(now)) idle >= DND_GRACE_MS else idle >= IDLE_SLEEP_MS
        if (sleepy != state.sleeping) state.sleeping = sleepy
    }

    private fun inDnd(now: Long = System.currentTimeMillis()) = prefs.sleepAtBedtime && isBedtime(now)

    /** Prender la pantalla la levanta, salvo en el horario de No molestar. */
    private val screenOnReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (!inDnd()) wake()
        }
    }

    private fun isBedtime(now: Long): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = now }
        val minute = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val start = prefs.bedtimeStartMin
        val end = prefs.bedtimeEndMin
        return when {
            start == end -> false
            start < end -> minute in start until end
            else -> minute >= start || minute < end // cruza la medianoche (ej. 22:00 a 07:00)
        }
    }

    private fun hint(): String {
        val action = prefs.tapAction
        return if (action == TapAction.DISMISS) getString(R.string.hint_close)
        else getString(R.string.hint_action, getString(action.labelRes).lowercase())
    }

    private fun finishCurrent() {
        val job = showJob
        showJob = null
        current = null
        state.talking = false
        state.phase = FxPhase.None
        layoutFx()
        scope.launch {
            delay(700)
            if (current == null) showNext()
            if (current == null) scheduleCelebrate()
            if (current == null) main.postDelayed(peekAgain, PEEK_AGAIN_MS)
        }
        job?.cancel()
    }

    /** "Hecho": festeja (salto, ojitos felices y corazón) y deja de insistir. */
    private fun onBubbleDone() {
        val alert = current ?: return
        (state.phase as? FxPhase.Bubble)?.letter?.let(::removeLetter)
        AlertNotifier.cancel(this, alert)
        finishCurrent()
        state.hearts.add(SystemClock.uptimeMillis())
        layoutFx()
        state.bounceTick++
        // Las frases amigables y los avisos de prueba no suman al vínculo.
        if (alert.source == PetAlert.Source.LOCAL || alert.source == PetAlert.Source.CALENDAR) scope.launch {
            val gained = withContext(Dispatchers.IO) { Insist.done(this@PetOverlayService, alert) }
            if (gained) plusOne()
            // Recompensa variable: 1 de cada 5 "Listo" baila (si ya aprendió).
            if (Bond.knows(this@PetOverlayService, Bond.Reward.DANCE) && Random.nextInt(5) == 0) {
                delay(700)
                state.play(Trick.DANCE)
            }
        }
    }

    private fun onBubbleSnooze() {
        val alert = current ?: return
        (state.phase as? FxPhase.Bubble)?.letter?.let(::removeLetter)
        AlertNotifier.cancel(this, alert)
        finishCurrent()
        stopInsisting(alert)
        snooze(alert)
    }

    private fun stopInsisting(alert: PetAlert) {
        scope.launch(Dispatchers.IO) { Insist.cancel(this@PetOverlayService, alert.key) }
    }

    /**
     * Cierra lo que esté mostrando la mascota: el aviso (onomatopeya o globo, como mantener apretado
     * el globo: deja de insistir) o el panel de próximos avisos. Devuelve false si no había nada.
     */
    private fun closeCurrent(): Boolean {
        if (state.phase is FxPhase.Upcoming) {
            upcomingJob?.cancel()
            closeUpcoming()
            return true
        }
        if (closeGreeting()) return true
        val alert = current ?: return false
        // Una carta abierta se vuelve a guardar a sus pies.
        if ((state.phase as? FxPhase.Bubble)?.letter != null) {
            finishCurrent()
            return true
        }
        AlertNotifier.cancel(this, alert)
        stopInsisting(alert)
        // Cerrado sin "Listo" ni "Aplazar": queda una carta pendiente a sus pies, quieta (no vuelve a llamar).
        if (alert.source != PetAlert.Source.APP) addLetter(LetterKind.PENDING, alert)
        finishCurrent()
        return true
    }

    private fun onBubbleTap() {
        val phase = state.phase
        if (phase is FxPhase.Upcoming) {
            upcomingJob?.cancel()
            closeUpcoming()
            return if (phase.preview) openPro() else openApp(null)
        }
        if (phase is FxPhase.Call) return openCard(phase.alert)
        if (phase is FxPhase.Peek) {
            // El saludo de buenos días no tiene aviso: tocarlo abre la app.
            val alert = phase.alert ?: run {
                closeGreeting()
                return openApp(null)
            }
            return openCard(alert)
        }
        val alert = current ?: return
        val letter = (phase as? FxPhase.Bubble)?.letter
        // Carta de una frase amigable o de un aviso de prueba: tocarla es darla por leída.
        if (letter != null && (alert.source == PetAlert.Source.APP || alert.source == PetAlert.Source.TEST)) return onBubbleDone()
        letter?.let(::removeLetter)
        AlertNotifier.cancel(this, alert)
        stopInsisting(alert)
        val action = prefs.tapAction
        finishCurrent()
        // Los mensajes de la app (fin de la prueba, resumen de lo atrasado) siempre se abren.
        if (alert.source == PetAlert.Source.APP) {
            open(alert)
            return
        }
        when (action) {
            TapAction.OPEN -> open(alert)
            TapAction.DELETE -> delete(alert)
            TapAction.SNOOZE -> snooze(alert)
            TapAction.DISMISS -> Unit
        }
    }

    private fun open(alert: PetAlert) {
        if (alert.source == PetAlert.Source.CALENDAR && alert.eventId != null) {
            val intent = Intent(
                Intent.ACTION_VIEW,
                ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, alert.eventId),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            alert.eventBegin?.let { intent.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, it) }
            if (runCatching { startActivity(intent) }.isSuccess) return
        }
        openApp(alert.reminderId, showMissed = com.petnotifications.alerts.MissedSummary.isSummary(alert))
    }

    private fun openPro() {
        runCatching {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    .putExtra(com.petnotifications.widget.PetWidget.EXTRA_SHOW_PRO, true),
            )
        }
    }

    private fun openApp(reminderId: Long?, showMissed: Boolean = false, bondPath: Boolean = false) {
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        reminderId?.let { intent.putExtra(EXTRA_REMINDER_ID, it) }
        if (showMissed) intent.putExtra(EXTRA_SHOW_MISSED, true)
        if (bondPath) intent.putExtra(EXTRA_BOND_PATH, true)
        startActivity(intent)
    }

    private fun delete(alert: PetAlert) {
        when (alert.source) {
            // Uno que se repite no se borra desde el globo (sería borrar toda la serie sin preguntar):
            // se cierra este aviso y se explica cómo borrarlo desde la app.
            PetAlert.Source.LOCAL -> if (alert.repeating) toast(getString(R.string.toast_series_kept)) else {
                val id = alert.reminderId ?: return
                AlertScheduler.cancel(this, id)
                scope.launch(Dispatchers.IO) {
                    dao.delete(id)
                    com.petnotifications.widget.PetWidget.refresh(this@PetOverlayService)
                    com.petnotifications.calendar.CalendarSave.delete(this@PetOverlayService, id)
                }
                toast(getString(R.string.toast_deleted))
            }
            PetAlert.Source.CALENDAR -> toast(getString(R.string.toast_event_dismissed))
            PetAlert.Source.TEST, PetAlert.Source.APP -> Unit
        }
    }

    private fun snooze(alert: PetAlert) {
        val minutes = prefs.snoozeMinutes
        // Con alarma y guardado: sobrevive aunque se cierre el servicio, la app o se reinicie el teléfono.
        scope.launch(Dispatchers.IO) { AlertReceiver.snoozeAlert(this@PetOverlayService, alert, minutes) }
        toast(getString(R.string.toast_snoozed, minutes))
    }

    /**
     * Sonido de un aviso que muestra la mascota (Ajustes › Cómo te aviso › Sonido del aviso). La
     * notificación de ese aviso va callada, así que este es el único sonido. El saludo de la mañana
     * ([alert] = false) solo suena con el de la mascota: un sonido de notificación ahí confundiría.
     */
    private fun chirp(pet: PetType, alert: Boolean = true) {
        if (hiddenNow || prefs.muted) return
        val mode = prefs.alertSound
        if (mode == Prefs.SOUND_NONE || (mode == Prefs.SOUND_PHONE && !alert)) return
        val quiet = phoneIsQuiet()
        if (quiet && !prefs.voiceIgnoreSilent) return
        if (mode == Prefs.SOUND_PHONE) {
            sounds.playPhone(prefs.alertSoundUri, quiet)
        } else if (!sounds.playPet(pet, quiet)) {
            voice.say(pet.sound(this).filter { it.isLetter() || it == ' ' }, pet.voicePitch, quiet)
        }
    }

    /** Silencio, vibración o No Molestar: la mascota no habla (salvo que el usuario lo permita). */
    private fun phoneIsQuiet(): Boolean {
        val audio = getSystemService(AudioManager::class.java)
        val nm = getSystemService(NotificationManager::class.java)
        return audio.ringerMode != AudioManager.RINGER_MODE_NORMAL ||
            nm.currentInterruptionFilter > NotificationManager.INTERRUPTION_FILTER_ALL
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    // ---------------------------------------------------------------- notificación del servicio

    private fun buildNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_stat_paw)
        .setContentTitle(getString(R.string.notif_pet_title, prefs.pet.emoji, prefs.pet.subject(this)))
        .setContentText(getString(R.string.notif_pet_text))
        .setOngoing(true)
        .setPriority(NotificationCompat.PRIORITY_MIN)
        .setContentIntent(
            PendingIntent.getActivity(
                this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
            ),
        )
        .addAction(
            0, getString(if (prefs.ghostMode) R.string.action_ghost_off else R.string.action_ghost_on),
            PendingIntent.getService(
                this, 3, Intent(this, PetOverlayService::class.java).setAction(ACTION_TOGGLE_GHOST),
                PendingIntent.FLAG_IMMUTABLE,
            ),
        )
        .addAction(
            0, getString(R.string.action_pause_pet),
            PendingIntent.getService(
                this, 2, Intent(this, PetOverlayService::class.java).setAction(ACTION_PAUSE),
                PendingIntent.FLAG_IMMUTABLE,
            ),
        )
        .addAction(
            0, getString(R.string.action_hide_pet),
            PendingIntent.getService(
                this, 1, Intent(this, PetOverlayService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE,
            ),
        )
        .build()

    private fun startInForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.channel_pet), NotificationManager.IMPORTANCE_MIN),
        )
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(), type)
    }

    private fun updateNotification() {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification())
    }

    /** Gestos sobre la mascota que el tutorial reconoce en la práctica. */
    enum class Gesture { TAP1, TAP2, LEFT, RIGHT, UP, DOWN }

    companion object {
        /**
         * Mientras el tutorial está en "Probalo vos", recibe cada gesto (en el hilo principal) y los
         * tirones no hacen su acción real. Mismo proceso que la app, así que alcanza con una variable.
         */
        @Volatile
        var practice: ((Gesture) -> Unit)? = null

        private const val TAG = "PetOverlay"
        private const val CHANNEL_ID = "pet"
        private const val NOTIFICATION_ID = 1
        private const val TICK_MS = 60_000L
        private const val SOUND_MS = 1_600L
        private const val WAKE_MS = 700L
        /** Sin uso con la pantalla prendida: se acuesta a dormir. */
        private const val IDLE_SLEEP_MS = 10 * 60_000L
        /** En el horario de No molestar, cuánto queda despierta después de un aviso o un toque. */
        private const val DND_GRACE_MS = 60_000L
        private const val MULTI_TAP_WINDOW_MS = 320L
        private const val LONG_PRESS_MS = 650L
        private const val FX_WIDTH_DP = 284
        /** Lugar mínimo al costado de la mascota para poner ahí el globo, el sonido o los corazones. */
        private const val SIDE_MIN_DP = 150
        private const val FX_HEIGHT_DP = 300
        /** Alto aproximado de lo que se muestra, para decidir si entra arriba de la mascota. */
        private const val BUBBLE_GUESS_DP = 170
        private const val HEARTS_HEIGHT_DP = 150
        /** Margen para la barra de gestos de abajo. */
        private const val NAV_MARGIN_DP = 24
        /** Lugar mínimo al costado de la mascota para la onomatopeya y para la tarjeta del aviso. */
        private const val CALL_SIDE_MIN_DP = 90
        private const val CARD_SIDE_MIN_DP = 200
        /** Cuánto dura la onomatopeya antes de que aparezca la tarjeta. */
        private const val CALL_MS = 2_100L
        /** Papelito con el mensaje: lugar mínimo al costado, ancho máximo (176 dp + márgenes) y alto de su ventana. */
        private const val PEEK_SIDE_MIN_DP = 150
        /** Lo más ancho que puede ser el papelito (con su margen); un mensaje más largo termina en «…». */
        private const val PEEK_MAX_DP = 280
        private const val SLIP_MARGIN_DP = 10
        private const val PEEK_WINDOW_DP = 84
        private const val PEEK_GREETING_EXTRA_DP = 24
        /** Del borde de arriba de su ventana al centro del papelito (va a la altura de la boca). */
        private const val PEEK_CENTER_DP = 36
        /** Dónde empieza el globito, en fracción del ancho de la ventana de la mascota desde la boca. */
        private const val PEEK_FACE = 0.3f
        /** Media cara de la mascota, en fracción del ancho de su ventana (la punta del pico va ahí). */
        private const val FACE_HALF = 0.2f
        /** La tarjeta sostenida tapa las patas: su borde de arriba sube esta fracción del alto de la mascota. */
        private const val HOLD_OVERLAP = 0.32f
        /** Lugar arriba de la tarjeta sostenida para las patitas (el relleno de arriba de NoteCard). */
        private const val HOLD_PAW_ROOM_DP = 16
        /** Cuánto se meten las cartas sobre el dibujo de la mascota (que tiene aire a los costados). */
        private const val LETTERS_AIR = 0.2f
        private const val LETTERS_ON_BODY_DP = 16
        private const val BASE_FLAGS = LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCH_MODAL
        /**
         * Ventana de efectos: puede salirse de la pantalla. Si Android la "empujara" para que entre,
         * el globo taparía a la mascota o quedaría debajo de ella con la colita al revés.
         */
        private const val FX_FLAGS = BASE_FLAGS or LayoutParams.FLAG_LAYOUT_NO_LIMITS

        const val ACTION_STOP = "com.petnotifications.STOP"
        const val ACTION_TEST = "com.petnotifications.TEST"
        const val ACTION_PAUSE = "com.petnotifications.PAUSE"
        private const val ACTION_TOGGLE_GHOST = "com.petnotifications.TOGGLE_GHOST"
        private const val GHOST_ALPHA = 0.5f
        private const val PAUSE_MS = 60 * 60_000L
        const val EXTRA_REMINDER_ID = "reminder_id"
        const val EXTRA_STARTED_BY = "started_by"
        const val STARTED_BY_APP = "app"
        const val STARTED_BY_WATCHDOG = "watchdog"
        const val STARTED_BY_BOOT = "boot"
        /** Android la reinició solo (START_STICKY). */
        const val STARTED_BY_SYSTEM = "system"
        const val EXTRA_SHOW_MISSED = "show_missed"
        const val EXTRA_NEW_REMINDER = "new_reminder"
        /**
         * Un tirón: dura hasta [FLICK_MAX_MS] desde que el dedo empieza a moverse, recorre entre [FLICK_MIN_DP]
         * y [FLICK_MAX_DP] y se suelta a [FLICK_MIN_SPEED_DP] dp/s o más.
         */
        private const val FLICK_MAX_MS = 280L
        private const val FLICK_MIN_SPEED_DP = 350f
        private const val FLICK_MIN_DP = 16
        private const val FLICK_MAX_DP = 170
        /** Tirón hacia abajo o a la izquierda: más margen (no esconden ni silencian). */
        private const val LOOSE_FLICK_MAX_MS = 360L
        private const val LOOSE_FLICK_MAX_DP = 280
        /** Los tirones que la esconden o la silencian. */
        private const val STRICT_MAX_MS = 200L
        private const val STRICT_MIN_SPEED_DP = 500f
        /** Hasta acá, soltado con impulso, no es un arrastre (un scroll que empezó sobre la mascota). */
        private const val SCROLL_MAX_MS = 360L
        /** Apretada este tiempo antes de mover el dedo: es un arrastre. */
        private const val HOLD_DRAG_MS = 400L
        private const val RELEASE_GAP_MS = 40L
        private const val STILL_MS = 50L
        /** Lo que tarda la mascota en alcanzar al dedo al empezar un arrastre. */
        private const val CATCH_UP_MS = 140L
        private const val SETTLE_MS = 220L
        /** Escondida en el borde: cuánto dura, cuánto tarda en ir o volver y cuánto espera después de un aviso. */
        private const val PEEK_MS = 20 * 60_000L
        private const val PEEK_MOVE_MS = 320L
        private const val PEEK_AGAIN_MS = 1_500L
        private const val UPCOMING_MS = 12_000L
        /** Vínculo: espera antes de festejar (para que primero se vea el "+1"), duración de las tarjetas. */
        private const val CELEBRATE_DELAY_MS = 1_800L
        private const val CARD_MS = 10_000L
        /** Alto aproximado del papelito del truco, para ver si entra arriba de la mascota. */
        private const val TRICK_PAPER_DP = 150
        private const val QUICK_SETTLE_MS = 50L
        /** Al cerrar: lo que tarda la mascota dibujada en volver y cuánto esperar, como mucho, a la de verdad. */
        private const val QUICK_BACK_MS = 220L
        private const val QUICK_CLOSE_STEPS = 30
        /** Menos que esto no es el teclado (diferencias de barras del sistema). */
        private const val QUICK_IME_MIN_DP = 80
        private const val MORNING_CARD_MS = 6_000L
        private const val UNLOCK_GREET_DELAY_MS = 900L
        private const val UNLOCK_CELEBRATE_DELAY_MS = 3_000L
        private const val WAG_EVERY_MS = 3_600_000L
        private const val MORNING_START_MIN = 6 * 60
        private const val NOON_MIN = 12 * 60
        /** Probabilidad por minuto de un baile suelto: con ~16 h despierta salen unos 3 por día (tope 2). */
        private const val RANDOM_DANCE_ODDS = 300
        private const val ACTION_PLUS_ONE = "com.petnotifications.PLUS_ONE"
        private const val ACTION_TRICK = "com.petnotifications.TRICK"
        private const val EXTRA_REWARD = "reward"
        const val EXTRA_BOND_PATH = "bond_path"
        private const val UPCOMING_MAX = 3
        /** Lugar mínimo al costado de la mascota para el globo «Lo que viene» (si no, va debajo). */
        private const val UPCOMING_SIDE_MIN_DP = 230
        private const val UPCOMING_PREVIEW_MS = 6_000L
        private const val RECHECK_MS = 1_500L
        private const val REBUILD_OVERLAP_MS = 150L
        private const val ACTION_ENSURE = "com.petnotifications.ENSURE"
        private const val ACTION_PREVIEW_UPCOMING = "com.petnotifications.PREVIEW_UPCOMING"
        private const val EXTRA_STYLE = "style"
        /** Cuánto esperar a que arranque el dictado. */
        private const val VOICE_START_MS = 4_000L
        private const val ACTION_SHOW = "com.petnotifications.SHOW"
        private const val ACTION_DISMISS = "com.petnotifications.DISMISS"
        private const val EXTRA_KEY = "key"
        private const val EXTRA_QUIET = "quiet"

        @Volatile
        var running = false
            private set

        /** La app está en primer plano: los festejos del vínculo los muestra ella, como diálogo. */
        @Volatile
        var appVisible = false

        /**
         * La mascota está escondida (llamada o pantalla completa): los avisos van por notificación
         * con sonido.
         */
        @Volatile
        var hiddenNow = false
            private set

        /**
         * La mascota puede dar un aviso ahora: está en pantalla, la pantalla prendida y el celular
         * **desbloqueado**. Sobre la pantalla de bloqueo no se dibuja, así que ahí el aviso tiene que
         * ir por la notificación con sonido (y la mascota lo repite al desbloquear).
         */
        fun canShowAlert(ctx: Context): Boolean =
            running && !hiddenNow &&
                ctx.getSystemService(android.os.PowerManager::class.java).isInteractive &&
                !ctx.getSystemService(android.app.KeyguardManager::class.java).isKeyguardLocked

        /**
         * Arranca la mascota. Android 12+ puede negarse a arrancar un servicio en primer plano desde
         * segundo plano (y Android 15 es más estricto con las ventanas flotantes): en ese caso no se
         * cae la app; los avisos siguen llegando por notificación y la mascota vuelve al abrir la app.
         */
        fun start(ctx: Context, action: String? = null, startedBy: String = STARTED_BY_APP): Boolean = try {
            ContextCompat.startForegroundService(
                ctx, Intent(ctx, PetOverlayService::class.java).setAction(action).putExtra(EXTRA_STARTED_BY, startedBy),
            )
            true
        } catch (e: IllegalStateException) {
            // ForegroundServiceStartNotAllowedException (API 31+) extiende IllegalStateException.
            Log.w(TAG, "No se pudo mostrar la mascota desde segundo plano", e)
            false
        }

        /**
         * Le pasa un aviso a la mascota que ya está en pantalla. Con el servicio en primer plano
         * la app cuenta como activa, así que alcanza con startService.
         */
        fun show(ctx: Context, alert: PetAlert, quiet: Boolean = false) {
            val intent = Intent(ctx, PetOverlayService::class.java).setAction(ACTION_SHOW).putExtras(alert.toBundle())
                .putExtra(EXTRA_QUIET, quiet)
            runCatching { ctx.startService(intent) }
        }

        /** Saca el aviso del globo o de la cola (por ejemplo, tras tocar "Hecho" en la notificación). */
        fun dismiss(ctx: Context, key: String) {
            runCatching { ctx.startService(Intent(ctx, PetOverlayService::class.java).setAction(ACTION_DISMISS).putExtra(EXTRA_KEY, key)) }
        }

        /** Al abrir la app: si la mascota está prendida, que se vea. */
        fun ensureVisible(ctx: Context) {
            val prefs = Prefs(ctx)
            if (!prefs.petEnabled || prefs.petPaused() || !Settings.canDrawOverlays(ctx)) return
            if (running) runCatching { ctx.startService(Intent(ctx, PetOverlayService::class.java).setAction(ACTION_ENSURE)) }
            else start(ctx)
        }

        /** Vista previa de un globo «Lo que viene» en la mascota que ya está en pantalla. */
        fun previewUpcoming(ctx: Context, style: UpcomingStyle) {
            runCatching {
                ctx.startService(Intent(ctx, PetOverlayService::class.java).setAction(ACTION_PREVIEW_UPCOMING).putExtra(EXTRA_STYLE, style.name))
            }
        }

        /** "+1" del vínculo sobre la mascota que ya está en pantalla. */
        fun plusOne(ctx: Context) {
            runCatching { ctx.startService(Intent(ctx, PetOverlayService::class.java).setAction(ACTION_PLUS_ONE)) }
        }

        /** "Mostrame": la mascota que ya está en pantalla hace el truco o festeja el premio. */
        fun showReward(ctx: Context, reward: Bond.Reward) {
            runCatching {
                ctx.startService(Intent(ctx, PetOverlayService::class.java).setAction(ACTION_TRICK).putExtra(EXTRA_REWARD, reward.name))
            }
        }

        fun stop(ctx: Context) {
            ctx.stopService(Intent(ctx, PetOverlayService::class.java))
        }
    }
}
