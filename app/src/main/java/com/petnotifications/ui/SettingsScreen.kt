package com.petnotifications.ui

import com.petnotifications.BuildConfig
import com.petnotifications.Slot
import com.petnotifications.Outfit
import com.petnotifications.pro.ProBilling
import com.petnotifications.Accessory
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import android.content.ContentUris
import android.provider.CalendarContract
import com.petnotifications.overlay.PetAlert
import android.app.Activity
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.AlertDialog
import com.petnotifications.Repeat
import com.petnotifications.data.nextOccurrence
import com.petnotifications.RepeatRule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.petnotifications.PetType
import com.petnotifications.Bond
import com.petnotifications.Shop
import com.petnotifications.R
import com.petnotifications.UpcomingStyle
import com.petnotifications.overlay.UpcomingThumb
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import com.petnotifications.PetView
import com.petnotifications.petPainter
import com.petnotifications.Prefs
import com.petnotifications.TapAction
import com.petnotifications.alerts.AlertScheduler
import com.petnotifications.alerts.CalendarAlarms
import com.petnotifications.alerts.toAlert
import com.petnotifications.calendar.CalendarSave
import com.petnotifications.calendar.CalendarSource
import com.petnotifications.calendar.DeviceCalendar
import com.petnotifications.data.AppDatabase
import com.petnotifications.data.Reminder
import com.petnotifications.overlay.PetOverlayService
import com.petnotifications.overlay.StickerBubble
import com.petnotifications.overlay.callWord
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    openReminderId: Long?,
    onReminderShown: () -> Unit,
    onShowOnboarding: () -> Unit,
    onShowTutorial: () -> Unit = {},
    openBondPath: Boolean = false,
    onBondPathShown: () -> Unit = {},
    openPro: Boolean = false,
    onProShown: () -> Unit = {},
    showMissed: Boolean = false,
    onMissedShown: () -> Unit = {},
    newReminder: Boolean = false,
    onNewReminderShown: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val dao = remember { AppDatabase.get(ctx).reminders() }
    val scope = rememberCoroutineScope()

    var canOverlay by remember { mutableStateOf(Settings.canDrawOverlays(ctx)) }
    var hasCalendar by remember { mutableStateOf(CalendarSource.hasPermission(ctx)) }
    var hasNotifications by remember { mutableStateOf(notificationsGranted(ctx)) }
    var batteryFree by remember { mutableStateOf(batteryUnrestricted(ctx)) }
    var exactAlarms by remember { mutableStateOf(AlertScheduler.canScheduleExact(ctx)) }
    var calendars by remember { mutableStateOf(emptyList<DeviceCalendar>()) }

    var enabled by remember { mutableStateOf(prefs.petEnabled) }
    var pet by remember { mutableStateOf(prefs.pet) }
    /** Pelaje de cada mascota (Prefs.coat), para mostrarlas como se ven. */
    var coats by remember { mutableStateOf(PetType.entries.associateWith { prefs.coat(it) }) }
    fun coatOf(p: PetType) = coats[p] ?: 0
    /** Cambia al comprar un pack de pelajes. */
    var packsVersion by remember { mutableIntStateOf(0) }
    var size by remember { mutableIntStateOf(prefs.petSizeDp) }
    var tapAction by remember { mutableStateOf(prefs.tapAction) }
    var snooze by remember { mutableIntStateOf(prefs.snoozeMinutes) }
    var insistMinutes by remember { mutableIntStateOf(prefs.insistMinutes) }
    var insistMax by remember { mutableIntStateOf(prefs.insistMax) }
    var insistAll by remember { mutableStateOf(prefs.insistAll) }
    var autoHide by remember { mutableStateOf(prefs.autoHide) }
    var autoSeconds by remember { mutableIntStateOf(prefs.autoHideSeconds) }
    var alertSound by remember { mutableStateOf(prefs.alertSound) }
    var alertSoundUri by remember { mutableStateOf(prefs.alertSoundUri) }
    var voiceIgnoreSilent by remember { mutableStateOf(prefs.voiceIgnoreSilent) }
    var calEnabled by remember { mutableStateOf(prefs.calendarEnabled) }
    var calLead by remember { mutableIntStateOf(prefs.calendarLeadMinutes) }
    var calIds by remember { mutableStateOf(prefs.calendarIds) }
    var calSave by remember { mutableStateOf(prefs.calendarSaveEnabled) }
    var calSaveId by remember { mutableStateOf(prefs.calendarSaveId) }
    var saveCalendars by remember { mutableStateOf(emptyList<DeviceCalendar>()) }
    var muted by remember { mutableStateOf(prefs.muted) }
    /** Mascota a la que se le está poniendo nombre (null = no se muestra el cuadro). */
    var naming by remember { mutableStateOf<PetType?>(null) }
    var namesVersion by remember { mutableIntStateOf(0) }
    var bedtime by remember { mutableStateOf(prefs.sleepAtBedtime) }
    var bedStart by remember { mutableIntStateOf(prefs.bedtimeStartMin) }
    var bedEnd by remember { mutableIntStateOf(prefs.bedtimeEndMin) }
    var unlockRepeat by remember { mutableIntStateOf(prefs.unlockRepeat) }
    var ghost by remember { mutableStateOf(prefs.ghostMode) }
    var liveliness by remember { mutableIntStateOf(prefs.liveliness) }
    var showOwner by remember { mutableStateOf(false) }
    var hideFullscreen by remember { mutableStateOf(prefs.hideInFullscreen) }
    var opacity by remember { mutableIntStateOf(prefs.petOpacity) }
    var pausedUntil by remember { mutableLongStateOf(prefs.petPausedUntil) }

    val petName = remember(pet, namesVersion) { prefs.petName(pet) }
    val petSubject = remember(pet, namesVersion) { pet.subject(ctx) }
    val isPro = prefs.isPro
    var showPro by remember { mutableStateOf(false) }
    var theme by remember { mutableIntStateOf(prefs.theme) }
    var bubbleStyle by remember(isPro) { mutableIntStateOf(prefs.bubbleStyle) }
    var upcomingStyle by remember(isPro) { mutableStateOf(prefs.upcomingStyle) }
    var quietAlerts by remember { mutableStateOf(prefs.quietAlerts) }
    var friendly by remember { mutableIntStateOf(prefs.friendlyLevel) }
    /** Mascota y pelaje Pro que se están probando en la mascota flotante (sin Pro), o null. */
    var trying by remember { mutableStateOf(prefs.trying()) }
    var showFeedback by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    /** Recordatorio que se repite y el usuario quiere borrar: se pregunta si solo el próximo o todos. */
    var deleting by remember { mutableStateOf<Reminder?>(null) }
    val deletedText = stringResource(R.string.toast_deleted)
    val undoText = stringResource(R.string.undo)

    /** Borra de una. Los de una sola vez se pueden recuperar con "Deshacer" durante unos segundos. */
    fun deleteNow(r: Reminder) {
        AlertScheduler.cancel(ctx, r.id)
        scope.launch {
            withContext(Dispatchers.IO) {
                dao.delete(r.id)
                CalendarSave.delete(ctx, r.id)
            }
            if (Repeat.from(r.repeat) != Repeat.NONE) return@launch
            val result = snackbar.showSnackbar(deletedText, actionLabel = undoText, duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) {
                withContext(Dispatchers.IO) {
                    dao.insert(r)
                    if (!r.fired) AlertScheduler.schedule(ctx, r)
                    CalendarSave.save(ctx, r)
                }
            }
        }
    }

    fun requestDelete(r: Reminder) {
        if (Repeat.from(r.repeat) == Repeat.NONE) deleteNow(r) else deleting = r
    }
    var needFreePets by remember { mutableStateOf(prefs.needsFreePetChoice()) }
    var canChangeFreePets by remember { mutableStateOf(prefs.canChangeFreePets()) }
    var changingFreePets by remember { mutableStateOf(false) }
    val lockedPets = if (isPro || needFreePets) emptySet() else PetType.entries.toSet() - prefs.freePets

    val reminders by remember { dao.observeAll() }.collectAsStateWithLifecycle(emptyList())
    var editing by remember { mutableStateOf<Reminder?>(null) }
    /** Recordatorio nuevo armado desde una plantilla de Avisos (id 0, sin hora todavía). */
    var draft by remember { mutableStateOf<Reminder?>(null) }
    var creating by remember { mutableStateOf(false) }

    suspend fun reloadCalendars() {
        calendars = withContext(Dispatchers.IO) { CalendarSource.calendars(ctx) }
        saveCalendars = withContext(Dispatchers.IO) { CalendarSave.writableCalendars(ctx) }
        if (saveCalendars.none { it.id == calSaveId }) calSaveId = saveCalendars.firstOrNull()?.id ?: 0L
    }

    /** Eventos de las semanas que se pueden recorrer en Avisos (solo si el calendario está activo). */
    var events by remember { mutableStateOf(emptyList<PetAlert>()) }
    suspend fun reloadEvents() {
        events = if (prefs.calendarEnabled && CalendarSource.hasPermission(ctx)) withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            // Desde el principio de hoy: la línea del día muestra también lo que ya pasó.
            val from = java.time.LocalDate.now().atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
            runCatching { CalendarSource.alertsBetween(ctx, from, now + (WEEKS_AHEAD + 1) * 7 * Prefs.DAY_MS, 0, prefs.calendarIds, now) }.getOrDefault(emptyList())
        } else emptyList()
    }
    LaunchedEffect(calEnabled, calIds, hasCalendar) { reloadEvents() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        canOverlay = Settings.canDrawOverlays(ctx)
        hasCalendar = CalendarSource.hasPermission(ctx)
        hasNotifications = notificationsGranted(ctx)
        batteryFree = batteryUnrestricted(ctx)
        exactAlarms = AlertScheduler.canScheduleExact(ctx)
        enabled = prefs.petEnabled // pudo cambiar desde la notificación ("Ocultar mascota")
        pausedUntil = prefs.petPausedUntil
        ghost = prefs.ghostMode // pudo cambiar desde la notificación o los ajustes rápidos
        // Por si cambió el permiso de alarmas exactas o hay recordatorios de antes del motor de alarmas.
        scope.launch(Dispatchers.IO) { AlertScheduler.rescheduleAll(ctx) }
        // Si el usuario acaba de volver de dar el permiso, la mascota aparece sola.
        if (prefs.petEnabled && canOverlay && !prefs.petPaused() && !PetOverlayService.running) PetOverlayService.start(ctx)
        scope.launch {
            reloadCalendars()
            reloadEvents()
        }
    }

    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasNotifications = it
    }
    val calendarPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCalendar = granted
        if (granted) {
            calEnabled = true
            prefs.calendarEnabled = true
            prefs.lastCalendarCheck = System.currentTimeMillis()
            CalendarAlarms.syncAsync(ctx)
            scope.launch { reloadCalendars() }
        }
    }

    /** Activa "Guardar mis recordatorios en Google Calendar" y guarda los que todavía tienen que sonar. */
    fun startCalendarSave() {
        calSave = true
        prefs.calendarSaveEnabled = true
        scope.launch {
            reloadCalendars()
            if (prefs.calendarSaveId == 0L) prefs.calendarSaveId = calSaveId
            withContext(Dispatchers.IO) { CalendarSave.saveAllPending(ctx) }
        }
    }
    val calendarWritePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        hasCalendar = CalendarSource.hasPermission(ctx)
        if (result.values.all { it } && CalendarSave.canWrite(ctx)) startCalendarSave()
    }

    fun askOverlay() {
        ctx.startActivity(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")),
        )
    }

    fun resumePet() {
        prefs.petPausedUntil = 0L
        pausedUntil = 0L
        AlertScheduler.cancelPetResume(ctx)
    }

    fun setEnabled(on: Boolean) {
        enabled = on
        prefs.petEnabled = on
        resumePet()
        if (on) {
            if (Build.VERSION.SDK_INT >= 33 && !hasNotifications) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (canOverlay) PetOverlayService.start(ctx) else askOverlay()
        } else {
            PetOverlayService.stop(ctx)
        }
    }

    // ================================================================ navegación (Design: 3 pestañas)
    var tab by rememberSaveable { mutableIntStateOf(TAB_ALERTS) }
    var sub by rememberSaveable { mutableStateOf<String?>(null) }
    var detailId by remember { mutableStateOf<Long?>(null) }
    /** Cada "Listo" tocado en la línea del día: corazones sobre la mascota de la escena. */
    var listoBurst by remember { mutableIntStateOf(0) }
    var listoGained by remember { mutableStateOf(false) }
    var tipDismissedDay by remember { mutableLongStateOf(prefs.tipDismissedDay) }
    BackHandler(enabled = sub != null) { sub = null }
    BackHandler(enabled = sub == null && tab != TAB_ALERTS) { tab = TAB_ALERTS }
    val pager = rememberPagerState(initialPage = tab) { TAB_COUNT }
    // Tocar la barra de abajo (o ir a una pestaña desde el código) mueve las páginas; deslizar cambia la pestaña.
    LaunchedEffect(tab) { if (pager.currentPage != tab) pager.animateScrollToPage(tab) }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { tab = it } }

    // ================================================================ vínculo
    // Se vuelve a leer cuando cambian sus preferencias (un "Listo" desde la notificación o la mascota).
    var bondVersion by remember { mutableIntStateOf(0) }
    DisposableEffect(Unit) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key?.startsWith(Bond.KEY_PREFIX) == true) bondVersion++
            if (key == Prefs.KEY_TRY_UNTIL) trying = prefs.trying()
            if (key == Prefs.KEY_COAT_PACKS || key == Prefs.KEY_COAT_PACKS_OWNER) {
                coats = PetType.entries.associateWith { prefs.coat(it) }
                packsVersion++
            }
        }
        prefs.sp.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.sp.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { bondVersion++ }
    val bondHearts = remember(bondVersion) { Bond.hearts(ctx) }
    /** Lo que tiene puesto (vestidor); su clave empieza como las del vínculo, así que se relee igual. */
    val outfit = remember(bondVersion) { Outfit.current(ctx) }
    /** Hoja Vestir abierta en este lugar; null = cerrada. */
    var dressSlot by remember { mutableStateOf<Slot?>(null) }
    /** Probador: lo que está a la venta se lo pone solo en la hoja Vestir; cerrarla lo saca. */
    var tryOn by remember { mutableStateOf<Accessory?>(null) }
    /** Cómo se gana el accesorio bloqueado que se tocó en la hoja. */
    var lockedNote by remember { mutableStateOf<String?>(null) }
    /** Mascota Pro que se está mirando en el escenario, sin Pro: no cambia la del usuario. */
    var previewPet by remember { mutableStateOf<PetType?>(null) }
    /** Pelaje que se está mirando en la vista previa (también de la propia mascota, sin Pro). */
    var previewCoat by remember { mutableIntStateOf(0) }
    /** Lo que se le prueba a esa mascota en la hoja Vestir: solo se ve en el escenario, no toca lo puesto. */
    var previewOutfit by remember(previewPet) { mutableStateOf<Outfit?>(null) }
    LaunchedEffect(tab, sub) {
        if (tab != TAB_PET || sub != null) {
            tryOn = null
            dressSlot = null
            lockedNote = null
            previewPet = null
        }
    }
    val bought = remember(bondVersion) { Outfit.bought(ctx) }
    val accPrices by ProBilling.accPrices.collectAsStateWithLifecycle()
    val billingStatus by ProBilling.status.collectAsStateWithLifecycle()
    val boughtText = stringResource(R.string.shop_bought)
    // Compra confirmada por Play (ProBilling ya se lo puso): deja de "probarlo".
    LaunchedEffect(bought) {
        if (tryOn != null && tryOn in bought) {
            tryOn = null
            previewOutfit = null
            snackbar.showSnackbar(boughtText)
        }
    }
    /** Lo que muestra el escenario un ratito (la camita: dormida; tocarla: contenta); null = de frente. */
    var stageView by remember { mutableStateOf<PetView?>(null) }
    LaunchedEffect(stageView) {
        if (stageView != null) {
            delay(if (stageView == PetView.SLEEP) 2_500 else 700)
            stageView = null
        }
    }
    val celebration = remember(bondVersion) { Bond.pending(ctx) }
    LaunchedEffect(openPro) {
        if (openPro) {
            showPro = true
            onProShown()
        }
    }
    LaunchedEffect(openBondPath) {
        if (openBondPath) {
            tab = TAB_PET
            sub = SUB_PATH
            onBondPathShown()
        }
    }

    val c = Pet.colors
    val now = System.currentTimeMillis()
    val paused = enabled && pausedUntil > now
    val trialDays = if (!prefs.proPurchased && prefs.trialActive(now)) ((prefs.trialEndsAt - now + Prefs.DAY_MS - 1) / Prefs.DAY_MS).toInt() else null
    val missingPerms = listOf(
        !canOverlay,
        Build.VERSION.SDK_INT >= 33 && !hasNotifications,
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !exactAlarms,
        !batteryFree,
    ).count { it }

    fun testAlert() {
        if (!canOverlay) askOverlay() else {
            if (!enabled) setEnabled(true)
            PetOverlayService.start(ctx, PetOverlayService.ACTION_TEST)
        }
    }

    fun pauseHour() {
        val until = System.currentTimeMillis() + 3_600_000L
        if (PetOverlayService.running) PetOverlayService.start(ctx, PetOverlayService.ACTION_PAUSE)
        else {
            prefs.petPausedUntil = until
            AlertScheduler.schedulePetResume(ctx, until)
        }
        pausedUntil = until
    }

    /**
     * Sin Pro: la mascota flotante pasa a ser [p] con el pelaje [coat] por unos minutos (Prefs.TRY_MS).
     * Se queda en la pantalla en la que está (para probar varias seguidas); la tarjeta de la prueba
     * (TryCard) aparece en Mascota y en Avisos.
     */
    fun startTry(p: PetType, coat: Int) {
        if (!canOverlay) {
            askOverlay()
            return
        }
        prefs.startTry(p, coat)
        trying = prefs.trying()
        if (!enabled) setEnabled(true)
        else if (paused) {
            resumePet()
            PetOverlayService.start(ctx)
        }
    }

    fun endTry() {
        prefs.endTry()
        trying = null
        previewPet = null
    }

    fun selectPet(p: PetType) {
        if (trying != null) endTry()
        pet = p
        prefs.pet = p
        // Primera vez que elige esta mascota: se le pregunta cómo se llama.
        if (!prefs.petNameAsked(p)) naming = p
    }

    fun openEvent(e: PetAlert) {
        val id = e.eventId ?: return
        val intent = Intent(Intent.ACTION_VIEW, ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, id))
        e.eventBegin?.let { intent.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, it) }
        runCatching { ctx.startActivity(intent) }
    }

    // ---------------------------------------------------------------- Avisos
    /**
     * Arriba de Avisos, la escena: la mascota grande (con lo que tenga puesto), la fecha, cuántas cosas
     * hay para hoy y el chip Vestir. [open] va de 1 (escena entera) a 0 (encabezado fijo de 56 dp con
     * la mascota chiquita): al bajar por la lista se achica de a poco y al volver arriba se agranda.
     * Tocar la mascota abre la pestaña Mascota, y Vestir además la hoja Vestir.
     */
    @Composable
    fun PetScene(open: Float, todayCount: Int) {
        val off = !enabled || !canOverlay
        val f = open.coerceIn(0f, 1f)
        fun lerp(a: Float, b: Float) = a + (b - a) * f
        val fade = ((f - 0.5f) / 0.5f).coerceIn(0f, 1f)
        val locale = ctx.resources.configuration.locales[0]
        val date = remember(locale) {
            java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern(ctx.getString(R.string.home_date_pattern), locale))
                .replaceFirstChar { it.titlecase(locale) }
        }
        val toPetTab = { tab = TAB_PET }
        val shape = RoundedCornerShape(lerp(0f, 26f).dp)
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .padding(start = lerp(0f, 16f).dp, end = lerp(0f, 16f).dp, top = lerp(4f, 12f).dp)
                .height(lerp(SCENE_MIN_DP, SCENE_MAX_DP).dp)
                .clip(shape)
                .background(c.blushSoft.copy(alpha = f))
                .drawBehind {
                    // el piso suave, que se va con la escena; abajo, la línea del encabezado fijo
                    val box = this.size // (no el tamaño de la mascota)
                    drawOval(
                        c.surfaceRaised.copy(alpha = 0.7f * f),
                        topLeft = Offset(-box.width * 0.1f, box.height - 40.dp.toPx()),
                        size = Size(box.width * 1.2f, 80.dp.toPx()),
                    )
                    if (f < 1f) drawLine(c.line.copy(alpha = 1f - f), Offset(0f, box.height - 1f), Offset(box.width, box.height - 1f), 1.dp.toPx())
                },
        ) {
            val w = maxWidth.value
            val h = lerp(SCENE_MIN_DP, SCENE_MAX_DP)
            // La grande se achica en su rincón y se va; la chiquita aparece a la izquierda del texto
            // (si una viajara hasta la otra, le pasaría por encima a la fecha).
            val small = 1f - (f / 0.35f).coerceIn(0f, 1f)
            val big = ((f - 0.25f) / 0.35f).coerceIn(0f, 1f)
            val painter = petPainter(pet, if (paused || off) PetView.SLEEP else PetView.FRONT, coatOf(pet), outfit)
            val tap = Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = toPetTab)
            if (big > 0f) {
                val petSize = 130f * (0.55f + 0.45f * f)
                Image(
                    painter, contentDescription = petSubject,
                    modifier = Modifier.offset((w - 18f - petSize).dp, (h - 10f - petSize).dp).size(petSize.dp).alpha(big).then(tap),
                )
            }
            if (small > 0f) {
                Image(
                    painter, contentDescription = if (big > 0f) null else petSubject,
                    modifier = Modifier.offset(16.dp, ((SCENE_MIN_DP - 40f) / 2).dp).size(40.dp).alpha(small).then(tap),
                )
            }
            if (listoBurst > 0) androidx.compose.runtime.key(listoBurst) {
                val rise = remember { Animatable(0f) }
                LaunchedEffect(Unit) { rise.animateTo(1f, tween(1_500)) }
                val a = (if (rise.value < 0.7f) 1f else (1f - rise.value) / 0.3f).coerceIn(0f, 1f)
                if (rise.value < 1f) {
                    // Sobre la mascota grande o, con la escena achicada, dentro del encabezado.
                    val x = w - lerp(70f, 83f)
                    val y = lerp(16f, h - 90f)
                    val climb = lerp(8f, 54f)
                    listOf(-44f to 0.1f, -18f to 0.3f, 16f to 0.05f, 42f to 0.22f).forEach { (dx, delayPart) ->
                        val t = ((rise.value - delayPart) / (1f - delayPart)).coerceIn(0f, 1f)
                        Icon(
                            Icons.Filled.Favorite, contentDescription = null, tint = c.blush,
                            modifier = Modifier.offset((x + dx - 8f).dp, (y - climb * t).dp).size(16.dp).alpha(if (t > 0f) a else 0f),
                        )
                    }
                    if (listoGained) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .offset((x - 24f).dp, (y - lerp(0f, 26f) - lerp(2f, 30f) * rise.value).dp)
                                .alpha(a)
                                .background(c.surfaceRaised, RoundedCornerShape(50))
                                .border(1.dp, c.blush, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text("+1", fontSize = 13.sp, fontWeight = FontWeight(900), color = c.cocoa)
                            Icon(Icons.Filled.Favorite, contentDescription = null, tint = c.blush, modifier = Modifier.padding(start = 3.dp).size(12.dp))
                        }
                    }
                }
            }
            Column(
                Modifier
                    .offset((16f + 50f * small).dp, lerp(10f, 16f).dp)
                    .width(lerp(w - 82f, w - 16f - 130f - 30f).dp),
            ) {
                Text(
                    date, fontSize = lerp(16f, 20f).sp, lineHeight = lerp(20f, 24f).sp, fontWeight = FontWeight(800), color = c.ink,
                    maxLines = if (f < 0.5f) 1 else 2, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when (todayCount) {
                        0 -> stringResource(R.string.home_today_none)
                        1 -> stringResource(R.string.home_today_one)
                        else -> stringResource(R.string.home_today_many, todayCount)
                    },
                    fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight(700), color = c.inkMuted,
                    modifier = Modifier.padding(top = (4f * f).dp),
                )
                // pausa, silencio u oculta: una pastilla que lo arregla de un toque
                val state = when {
                    off -> stringResource(R.string.home_show_pet) to { setEnabled(true) }
                    paused -> stringResource(R.string.home_back_at, hhmm(minuteOfDay(pausedUntil))) + " · " + stringResource(R.string.pet_resume_now) to {
                        resumePet()
                        if (canOverlay) PetOverlayService.start(ctx)
                    }
                    muted -> stringResource(R.string.row_mute) to {
                        muted = false
                        prefs.muted = false
                    }
                    else -> null
                }
                if (state != null && fade > 0f) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .alpha(fade)
                            .background(c.surfaceRaised, RoundedCornerShape(50))
                            .border(1.dp, c.line, RoundedCornerShape(50))
                            .clickable(enabled = fade > 0.5f, onClick = state.second)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Icon(
                            when {
                                off -> Icons.Outlined.Visibility
                                paused -> Icons.Outlined.Bedtime
                                else -> Icons.AutoMirrored.Outlined.VolumeOff
                            },
                            contentDescription = null, tint = c.cocoa, modifier = Modifier.size(12.dp),
                        )
                        Text(state.first, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight(800), color = c.cocoa, modifier = Modifier.padding(start = 5.dp))
                    }
                }
            }
            if (fade > 0f) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 14.dp)
                        .alpha(fade)
                        .shadow(2.dp, RoundedCornerShape(50))
                        .background(c.surfaceRaised, RoundedCornerShape(50))
                        .clickable(enabled = fade > 0.5f) {
                            tab = TAB_PET
                            dressSlot = Slot.HEAD
                        }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                ) {
                    Icon(Icons.Outlined.Checkroom, contentDescription = null, tint = c.cocoa, modifier = Modifier.size(15.dp))
                    Text(stringResource(R.string.home_dress), fontSize = 12.sp, fontWeight = FontWeight(800), color = c.cocoa, modifier = Modifier.padding(start = 5.dp))
                }
            }
        }
    }

    @Composable
    fun AlertCard() {
        // Una sola por vez y solo si hace falta: permiso faltante > prueba que termina. (Si la mascota
        // está apagada lo dice la pastilla de la escena.)
        val (title, body, action, onAction) = when {
            missingPerms > 0 -> Quad(
                if (missingPerms == 1) stringResource(R.string.home_alert_perm_one) else stringResource(R.string.home_alert_perm_many, missingPerms),
                stringResource(R.string.home_alert_perm_body),
                stringResource(R.string.home_fix),
            ) { tab = TAB_SETTINGS; sub = SUB_PERMS }
            trialDays != null && trialDays <= 3 -> Quad(
                if (trialDays <= 1) stringResource(R.string.home_alert_trial_last) else stringResource(R.string.home_alert_trial, trialDays),
                stringResource(R.string.home_alert_trial_body),
                stringResource(R.string.pro_see_plans),
            ) { showPro = true }
            else -> return
        }
        val shape = RoundedCornerShape(18.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().background(c.honeySoft, shape).border(1.dp, c.honey, shape).padding(14.dp),
        ) {
            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = c.honeyDeep, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(title, fontSize = 14.sp, fontWeight = FontWeight(800), color = c.ink)
                Text(body, fontSize = 12.sp, fontWeight = FontWeight(600), color = c.inkMuted)
            }
            SoftChip(action, null, onAction)
        }
    }

    fun relative(at: Long): String? {
        val mins = (at - System.currentTimeMillis()) / 60_000
        return when {
            mins < 0 -> null
            mins < 60 -> ctx.getString(R.string.home_in_min, mins.toInt().coerceAtLeast(1))
            mins < 24 * 60 -> ctx.getString(R.string.home_in_h, (mins / 60).toInt())
            else -> ctx.getString(R.string.home_in_days, (mins / (24 * 60)).toInt())
        }
    }

    @Composable
    fun NextCard(item: HomeItem) {
        PetCard(Modifier.clickable { item.reminder?.let { detailId = it.id } ?: item.event?.let(::openEvent) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                relative(item.at)?.let {
                    Text(
                        it, fontSize = 12.sp, fontWeight = FontWeight(800), color = c.cocoa,
                        modifier = Modifier.background(c.blushSoft, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                Icon(Icons.Filled.Favorite, contentDescription = null, tint = c.blush, modifier = Modifier.size(18.dp))
            }
            Text(item.title, fontSize = 17.sp, fontWeight = FontWeight(800), color = c.ink, modifier = Modifier.padding(top = 8.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(formatWhen(item.at), fontSize = 13.sp, fontWeight = FontWeight(600), color = c.inkMuted)
        }
    }

    @Composable
    fun ItemRow(item: HomeItem, showDay: Boolean, faded: Boolean = false, whenText: String? = null) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (faded) 0.55f else 1f)
                .clickable { item.reminder?.let { detailId = it.id } ?: item.event?.let(::openEvent) }
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Text(hhmmOf(item.at), fontSize = 13.sp, fontWeight = FontWeight(800), color = c.ink, maxLines = 1, softWrap = false, modifier = Modifier.widthIn(min = 52.dp).padding(end = 8.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, fontSize = 14.sp, fontWeight = FontWeight(700), color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val repeat = item.reminder?.let { Repeat.from(it.repeat) } ?: Repeat.NONE
                val meta = listOfNotNull(
                    whenText ?: if (showDay) formatWhen(item.at).substringBefore(" · ") else null,
                    if (item.event != null) stringResource(R.string.home_calendar_meta) else null,
                    if (repeat != Repeat.NONE) item.reminder?.let { RepeatRule.parse(it.repeat).label(ctx) } else null,
                )
                if (meta.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (item.event != null) Icons.Outlined.CalendarMonth else if (repeat != Repeat.NONE) Icons.Outlined.Repeat else Icons.Outlined.Schedule,
                            contentDescription = null, tint = c.inkMuted, modifier = Modifier.size(12.dp),
                        )
                        Text(meta.joinToString(" · "), fontSize = 12.sp, fontWeight = FontWeight(600), color = c.inkMuted, modifier = Modifier.padding(start = 4.dp))
                    }
                }
            }
        }
    }

    @Composable
    fun TipCard() {
        val today = java.time.LocalDate.now().toEpochDay()
        val firstDay = if (prefs.firstOpenAt > 0) java.time.Instant.ofEpochMilli(prefs.firstOpenAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay() else today
        val index = (today - firstDay).toInt()
        val tips = listOf(R.string.tip_1, R.string.tip_2, R.string.tip_3, R.string.tip_4, R.string.tip_5, R.string.tip_6, R.string.tip_7, R.string.tip_8)
        if (index !in tips.indices || tipDismissedDay == today) return
        val shape = RoundedCornerShape(18.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().background(c.sageSoft, shape).padding(start = 14.dp, top = 6.dp, bottom = 6.dp),
        ) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = c.cocoa, modifier = Modifier.size(16.dp))
            Text(
                androidx.compose.ui.text.buildAnnotatedString {
                    pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight(800)))
                    append(stringResource(R.string.tip_prefix))
                    pop()
                    append(stringResource(tips[index]))
                    append(" ")
                    pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight(800), color = c.cocoa))
                    append(stringResource(R.string.tip_more))
                    pop()
                },
                fontSize = 13.sp, fontWeight = FontWeight(600), color = c.ink,
                modifier = Modifier.weight(1f).clickable(onClick = onShowTutorial).padding(start = 8.dp, top = 6.dp, bottom = 6.dp),
            )
            IconButton(onClick = {
                tipDismissedDay = today
                prefs.tipDismissedDay = today
            }) { Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.tip_close), tint = c.inkMuted) }
        }
    }

    /** Prueba de una mascota o pelaje Pro: cuánto falta, un aviso de prueba, volver a la propia o ver Pro. */
    @Composable
    fun TryCard(p: PetType, coat: Int, modifier: Modifier = Modifier, fill: Boolean = false) {
        var left by remember { mutableLongStateOf(prefs.tryUntil - System.currentTimeMillis()) }
        LaunchedEffect(p, coat) {
            while (true) {
                left = prefs.tryUntil - System.currentTimeMillis()
                if (left <= 0) {
                    trying = null
                    break
                }
                delay(1000)
            }
        }
        val secs = (left.coerceAtLeast(0) + 999) / 1000
        PetCard(modifier, padding = 10.dp) {
            Column(if (fill) Modifier.fillMaxHeight() else Modifier, verticalArrangement = Arrangement.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(
                            R.string.try_title,
                            if (coat == 0) stringResource(p.nameRes) else stringResource(R.string.try_coat, stringResource(p.nameRes), coat + 1),
                        ),
                        fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight(800), color = c.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Spacer(Modifier.width(6.dp))
                    ProTag()
                }
                Text(
                    stringResource(R.string.try_body, "%d:%02d".format(secs / 60, secs % 60)),
                    fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight(600), color = c.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val small = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    androidx.compose.material3.Button(
                        onClick = { endTry() }, modifier = Modifier.weight(1f).height(36.dp), contentPadding = small,
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = c.cocoa, contentColor = c.surface),
                    ) { Text(stringResource(R.string.try_back), fontSize = 13.sp, fontWeight = FontWeight(800), maxLines = 1) }
                    OutlinedButton(onClick = { showPro = true }, modifier = Modifier.weight(1f).height(36.dp), contentPadding = small) {
                        Text(stringResource(R.string.pro_see_plans), color = c.cocoa, fontSize = 13.sp, fontWeight = FontWeight(800), maxLines = 1)
                    }
                }
            }
        }
    }

    /** Plantillas de un toque: título y repetición sugerida; el formulario abre pidiendo la hora. */
    val templates = listOf(
        Template(R.string.tpl_water, R.string.tpl_water, Icons.Outlined.WaterDrop, Repeat.DAILY),
        Template(R.string.tpl_pill, R.string.tpl_pill_title, Icons.Outlined.Medication, Repeat.DAILY),
        Template(R.string.tpl_plants, R.string.tpl_plants, Icons.Outlined.LocalFlorist, Repeat.WEEKLY),
        Template(R.string.tpl_trash, R.string.tpl_trash, Icons.Outlined.DeleteOutline, Repeat.DAILY),
        Template(R.string.tpl_bday, R.string.tpl_bday, Icons.Outlined.Cake, Repeat.NONE),
    )

    fun useTemplate(t: Template) {
        draft = Reminder(title = ctx.getString(t.title), timeMillis = 0, repeat = t.repeat.name)
    }

    /** Una semana: hoy en cocoa, un punto en los días con algo, el elegido con borde. */
    @Composable
    fun WeekStrip(days: List<java.time.LocalDate>, busy: Set<java.time.LocalDate>, selected: java.time.LocalDate, current: java.time.LocalDate, onPick: (java.time.LocalDate) -> Unit) {
        val locale = ctx.resources.configuration.locales[0]
        val fmt = remember(locale) { java.time.format.DateTimeFormatter.ofPattern("EEE", locale) }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
            days.forEach { d ->
                val today = d == current
                val shape = RoundedCornerShape(14.dp)
                val fg = if (today) c.surface else c.ink
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (today) c.cocoa else c.surfaceRaised)
                        .border(if (d == selected && !today) 2.dp else 1.dp, if (today || d == selected) c.cocoa else c.line, shape)
                        .clickable { onPick(d) }
                        .padding(top = 6.dp, bottom = 5.dp),
                ) {
                    Text(
                        d.format(fmt).trimEnd('.').take(3).replaceFirstChar { it.titlecase(locale) },
                        fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight(700), color = if (today) c.surface else c.inkMuted,
                    )
                    Text(d.dayOfMonth.toString(), fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight(800), color = fg)
                    Box(
                        Modifier.padding(top = 2.dp).size(5.dp)
                            .background(if (d in busy) (if (today) c.surface else c.cocoa) else Color.Transparent, CircleShape),
                    )
                }
            }
        }
    }

    /** Título de la semana a la vista, con flechas para pasar de semana y "Hoy" para volver. */
    @Composable
    fun WeekHeader(page: Int, days: List<java.time.LocalDate>, onPage: (Int) -> Unit) {
        val locale = ctx.resources.configuration.locales[0]
        val fmt = remember(locale) {
            java.time.format.DateTimeFormatter.ofPattern(android.text.format.DateFormat.getBestDateTimePattern(locale, "dMMM"), locale)
        }
        @Composable
        fun Arrow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, target: Int) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(44.dp).clip(CircleShape).clickable(enabled = enabled) { onPage(target) },
            ) {
                Icon(icon, label, tint = if (enabled) c.cocoa else c.line, modifier = Modifier.size(24.dp))
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Arrow(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(R.string.home_week_prev), page > 0, page - 1)
            Text(
                if (page == 0) stringResource(R.string.home_week_this) else "${days.first().format(fmt)} – ${days.last().format(fmt)}",
                fontSize = 14.sp, fontWeight = FontWeight(800), color = c.ink, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
            )
            if (page > 0) {
                Text(
                    stringResource(R.string.today), fontSize = 13.sp, fontWeight = FontWeight(800), color = c.cocoa,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(c.blushSoft).clickable { onPage(0) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                )
            }
            Arrow(Icons.AutoMirrored.Outlined.KeyboardArrowRight, stringResource(R.string.home_week_next), page < WEEKS_AHEAD, page + 1)
        }
    }

    /** Hoy sin nada: las plantillas en dos columnas y "Otro" (formulario vacío). */
    @Composable
    fun TemplatesCard() {
        PetCard {
            Text(stringResource(R.string.home_today_empty_title), fontSize = 15.sp, fontWeight = FontWeight(800), color = c.ink, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text(
                stringResource(R.string.home_today_empty_body), fontSize = 13.sp, fontWeight = FontWeight(600), color = c.inkMuted,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp),
            )
            val cells: List<Template?> = templates + null
            cells.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    pair.forEach { t ->
                        val shape = RoundedCornerShape(14.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(shape)
                                .then(if (t == null) Modifier.dashedBorder(c.line, 14.dp) else Modifier.background(c.blushSoft))
                                .clickable { if (t == null) creating = true else useTemplate(t) }
                                .heightIn(min = 44.dp)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(t?.icon ?: Icons.Default.Add, contentDescription = null, tint = c.cocoa, modifier = Modifier.size(18.dp))
                            Text(
                                stringResource(t?.label ?: R.string.tpl_other), fontSize = 13.sp, fontWeight = FontWeight(800), color = c.cocoa,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    /** Con 1 o 2 recordatorios que se repiten: las plantillas que faltan, en una fila de chips chicos. */
    @Composable
    fun IdeasRow(have: Set<String>) {
        val left = templates.filter { ctx.getString(it.title) !in have }
        if (left.isEmpty()) return
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 2.dp),
        ) {
            Text(stringResource(R.string.home_ideas), fontSize = 12.sp, fontWeight = FontWeight(800), color = c.inkMuted)
            left.forEach { t ->
                Text(
                    stringResource(t.label), fontSize = 12.sp, fontWeight = FontWeight(800), color = c.cocoa,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(c.blushSoft).clickable { useTemplate(t) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }

    @Composable
    fun AlertsTab(padding: PaddingValues) {
        val zone = java.time.ZoneId.systemDefault()
        val today = java.time.LocalDate.now(zone)
        fun dayOf(at: Long) = java.time.Instant.ofEpochMilli(at).atZone(zone).toLocalDate()
        // Las semanas se recorren deslizando la tira o con las flechas (pedido de Ariel, 18/11).
        val db = remember { AppDatabase.get(ctx) }
        val dayStart = remember(today) { today.atStartOfDay(zone).toInstant().toEpochMilli() }
        val completions by remember(dayStart) { db.completions().observeSince(dayStart) }.collectAsStateWithLifecycle(emptyList())
        val deliveries by remember(dayStart) { db.deliveries().observeSince(dayStart) }.collectAsStateWithLifecycle(emptyList())
        val snoozes by remember { db.snoozes().observeAll() }.collectAsStateWithLifecycle(emptyList())
        // La marca "Ahora" y la cuenta regresiva se actualizan con cada minuto.
        var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
        LaunchedEffect(Unit) {
            while (true) {
                delay(60_000 - System.currentTimeMillis() % 60_000)
                nowMs = System.currentTimeMillis()
            }
        }
        val doneKeys = remember(completions) { completions.map { com.petnotifications.alerts.Insist.baseKey(it.alertKey) }.toSet() }
        // Los aplazados (no las repeticiones de "insistir"): el aviso pasa a la hora nueva.
        val moved = remember(snoozes) { snoozes.filter { it.alertKey == com.petnotifications.alerts.Insist.baseKey(it.alertKey) } }
        val movedKeys = remember(moved) { moved.map { it.alertKey }.toSet() }
        fun weekAt(page: Int) = (0L..6L).map { today.plusDays(page * 7L + it) }
        val days = remember(today) { weekAt(0) }
        val weeks = rememberPagerState { WEEKS_AHEAD + 1 }
        var selected by remember { mutableStateOf(today) }
        if (selected.isBefore(today)) selected = today
        LaunchedEffect(weeks.settledPage, today) {
            val shown = weekAt(weeks.settledPage)
            if (selected !in shown) selected = shown.first()
        }
        /** Lo que le toca a un día: los recordatorios que se repiten aparecen en cada día que les corresponde. */
        fun scheduledOn(day: java.time.LocalDate): List<HomeItem> {
            val mine = reminders.filter { !it.fired }.mapNotNull { r ->
                val first = java.time.Instant.ofEpochMilli(r.timeMillis).atZone(zone)
                val hits = RepeatRule.parse(r.repeat).occursOn(day, first.toLocalDate())
                if (hits) first.with(day).toInstant().toEpochMilli().let { HomeItem(it, r.title, r, null, "local:${r.id}:$it") } else null
            }
            val cal = events.filter { e -> e.eventBegin?.let { dayOf(it) == day } == true }.map { HomeItem(it.eventBegin ?: 0L, it.title, null, it, it.key) }
            return mine + cal
        }
        /** Lo de hoy que ya sonó o se marcó: un recordatorio que se repite ya apunta a su próxima vez. */
        fun pastToday(): List<HomeItem> {
            val once = reminders.filter { it.fired && Repeat.from(it.repeat) == Repeat.NONE && dayOf(it.timeMillis) == today }
                .map { HomeItem(it.timeMillis, it.title, it, null, "local:${it.id}:${it.timeMillis}") }
            val logged = (deliveries.map { it.alertKey } + completions.map { it.alertKey })
                .map(com.petnotifications.alerts.Insist::baseKey).distinct().mapNotNull { key ->
                    val parts = key.split(":")
                    val id = parts.getOrNull(1)?.toLongOrNull()
                    val at = parts.getOrNull(2)?.toLongOrNull()
                    val r = reminders.firstOrNull { it.id == id }
                    if (parts.size != 3 || parts[0] != "local" || r == null || at == null || dayOf(at) != today) null
                    else if (Repeat.from(r.repeat) == Repeat.NONE && r.timeMillis != at) null
                    else HomeItem(at, r.title, r, null, key)
                }
            return once + logged
        }
        /** Lo que se ve un día: los aplazados aparecen en su hora nueva. */
        fun itemsOn(day: java.time.LocalDate): List<HomeItem> {
            val base = scheduledOn(day) + if (day == today) pastToday() else emptyList()
            val movedHere = moved.filter { dayOf(it.atMillis) == day }.map { s ->
                val event = if (s.eventId != null) {
                    PetAlert(s.alertKey, s.title, s.body, PetAlert.Source.CALENDAR, eventId = s.eventId, eventBegin = s.eventBegin, repeating = s.repeating)
                } else null
                HomeItem(s.atMillis, s.title, reminders.firstOrNull { it.id == s.reminderId }, event, s.alertKey)
            }.filter { it.reminder != null || it.event != null }
            return (base.filter { it.key !in movedKeys } + movedHere).distinctBy { it.key }.sortedBy { it.at }
        }
        val byDay = remember(reminders, events, today, completions, deliveries, snoozes) { days.associateWith(::itemsOn) }
        // "Más adelante": los próximos 3 después de mañana (lo que se repite ya está en cada día).
        val later = remember(reminders, events, today) {
            val end = today.plusDays(1)
            (reminders.filter { !it.fired && Repeat.from(it.repeat) == Repeat.NONE }.map { HomeItem(it.timeMillis, it.title, it, null) } +
                events.map { HomeItem(it.eventBegin ?: 0L, it.title, null, it) }).filter { dayOf(it.at).isAfter(end) }.sortedBy { it.at }.take(3)
        }
        val todayCount = byDay[today].orEmpty().count { it.key !in doneKeys }
        // Ofertas de Pro en contexto (plan gratis), nunca más de una a la vez. Cerradas, la del calendario
        // vuelve a los 7 días y la de insistir a la semana.
        var offersVersion by remember { mutableIntStateOf(0) }
        var eventsToday by remember { mutableIntStateOf(0) }
        LaunchedEffect(today, isPro) {
            eventsToday = if (!isPro && CalendarSource.hasPermission(ctx)) withContext(Dispatchers.IO) {
                CalendarSource.countBetween(ctx, dayStart, today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
            } else 0
        }
        val calendarOffer = remember(offersVersion, eventsToday, isPro) { eventsToday > 0 && prefs.offerVisible(Prefs.OFFER_CALENDAR) }
        val insistOffer = remember(offersVersion, isPro, calendarOffer) { !calendarOffer && prefs.offerVisible(Prefs.OFFER_INSIST) }
        fun closeOffer(offer: String) {
            prefs.hideOffer(offer, 7 * Prefs.DAY_MS)
            offersVersion++
        }
        val repeating = reminders.filter { Repeat.from(it.repeat) != Repeat.NONE }

        /** El aviso tal como lo manejan la mascota y las notificaciones. */
        fun alertOf(item: HomeItem): PetAlert? =
            item.event ?: item.reminder?.let { it.toAlert(ctx, System.currentTimeMillis()).copy(key = item.key) }

        suspend fun quietAlert(item: HomeItem, alert: PetAlert) {
            com.petnotifications.alerts.AlertNotifier.cancel(ctx, alert)
            if (PetOverlayService.running) PetOverlayService.dismiss(ctx, alert.key)
            val snoozeDao = db.snoozes()
            snoozeDao.all().filter { it.alertKey == item.key }.forEach {
                AlertScheduler.cancelSnooze(ctx, it.id)
                snoozeDao.delete(it.id)
            }
        }

        /** "Listo" desde la línea: cuenta igual que el del papelito. Si todavía no sonó, ya no suena. */
        fun markDone(item: HomeItem) {
            val alert = alertOf(item) ?: return
            scope.launch {
                val gained = withContext(Dispatchers.IO) {
                    quietAlert(item, alert)
                    val won = com.petnotifications.alerts.Insist.done(ctx, alert)
                    item.reminder?.let { dao.get(it.id) }?.let { r ->
                        val repeat = Repeat.from(r.repeat)
                        val next = when {
                            repeat == Repeat.NONE -> r.copy(fired = true).takeIf { !r.fired }
                            item.key == "local:${r.id}:${r.timeMillis}" -> r.copy(timeMillis = nextOccurrence(r.timeMillis, RepeatRule.parse(r.repeat), r.timeMillis))
                            else -> null
                        }
                        next?.let {
                            dao.update(it)
                            AlertScheduler.schedule(ctx, it)
                        }
                    }
                    won
                }
                listoGained = gained
                listoBurst++
            }
        }

        /** "Hoy, HH:00" o "Mañana": un recordatorio de una vez cambia de hora; lo demás se aplaza. */
        fun moveTo(item: HomeItem, target: Long) {
            val alert = alertOf(item) ?: return
            scope.launch(Dispatchers.IO) {
                quietAlert(item, alert)
                com.petnotifications.alerts.Insist.cancel(ctx, alert.key)
                val r = item.reminder?.let { dao.get(it.id) }
                if (r != null && Repeat.from(r.repeat) == Repeat.NONE) {
                    val moved2 = r.copy(timeMillis = target, fired = false)
                    dao.update(moved2)
                    AlertScheduler.schedule(ctx, moved2)
                    CalendarSave.save(ctx, moved2)
                } else {
                    val minutes = ((target - System.currentTimeMillis() + 59_999) / 60_000).toInt().coerceAtLeast(1)
                    AlertScheduler.snooze(ctx, alert.copy(key = item.key), minutes)
                }
            }
        }

        @Composable
        fun DayTimeline(list: List<HomeItem>, isToday: Boolean) {
            val lines = list.map { item ->
                val rule = item.reminder?.let { RepeatRule.parse(it.repeat) } ?: RepeatRule.of(Repeat.NONE)
                LineItem(
                    item.key, item.at, item.title,
                    repeatLabel = if (rule.repeats) rule.label(ctx) else null,
                    calendar = item.event != null,
                    done = item.key in doneKeys,
                    canMoveToTomorrow = !rule.everyDay,
                )
            }
            val byKey = list.associateBy { it.key }
            DayLine(
                lines, nowMs, isToday,
                petHead = petPainter(pet, PetView.HAPPY, coatOf(pet), outfit),
                timeText = ::hhmmOf,
                onOpen = { l -> byKey[l.key]?.let { it.reminder?.let { r -> detailId = r.id } ?: it.event?.let(::openEvent) } },
                onDone = { l -> byKey[l.key]?.let(::markDone) },
                onMove = { l, at -> byKey[l.key]?.let { moveTo(it, at) } },
                offer = if (isToday && insistOffer) stringResource(R.string.offer_insist) else null,
                onOffer = { showPro = true },
                onCloseOffer = { closeOffer(Prefs.OFFER_INSIST) },
            )
        }
        @Composable
        fun DayList(list: List<HomeItem>) = PetCard(padding = 0.dp) {
            list.forEachIndexed { i, it ->
                if (i > 0) RowDivider()
                ItemRow(it, showDay = false)
            }
        }
        val locale = ctx.resources.configuration.locales[0]
        val dayName = when (selected) {
            today -> stringResource(R.string.today)
            today.plusDays(1) -> stringResource(R.string.tomorrow)
            else -> selected.format(
                java.time.format.DateTimeFormatter.ofPattern(
                    // Más allá de esta semana hace falta el mes.
                    stringResource(if (selected in days) R.string.home_day_pattern else R.string.home_date_pattern), locale,
                ),
            ).replaceFirstChar { it.titlecase(locale) }
        }
        val chosen = remember(selected, reminders, events, today, completions, deliveries, snoozes) { itemsOn(selected) }
        val density = LocalDensity.current
        val range = with(density) { (SCENE_MAX_DP - SCENE_MIN_DP).dp.toPx() }
        // 0 = escena entera; range = encabezado fijo. Se achica antes de que la lista suba y se
        // agranda solo cuando la lista ya volvió arriba.
        var shrunk by remember { mutableFloatStateOf(0f) }
        val connection = remember(range) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (available.y >= 0f) return Offset.Zero
                    val before = shrunk
                    shrunk = (shrunk - available.y).coerceAtMost(range)
                    return Offset(0f, before - shrunk)
                }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                    if (available.y <= 0f) return Offset.Zero
                    val before = shrunk
                    shrunk = (shrunk - available.y).coerceAtLeast(0f)
                    return Offset(0f, before - shrunk)
                }
            }
        }
        Column(
            Modifier
                .padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding())
                .nestedScroll(connection),
        ) {
        PetScene(1f - shrunk / range, todayCount)
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            trying?.let { (p, coat) -> item { TryCard(p, coat) } }
            item { AlertCard() }
            if (calendarOffer) item {
                OfferLine(
                    if (eventsToday == 1) stringResource(R.string.offer_calendar_one) else stringResource(R.string.offer_calendar_many, eventsToday),
                    onOpen = { showPro = true },
                    onClose = { closeOffer(Prefs.OFFER_CALENDAR) },
                )
            }
            item {
                fun goTo(page: Int) {
                    if (page == 0) selected = today
                    scope.launch { weeks.animateScrollToPage(page) }
                }
                Column {
                    WeekHeader(weeks.currentPage, weekAt(weeks.currentPage), ::goTo)
                    HorizontalPager(weeks, pageSpacing = 8.dp, modifier = Modifier.fillMaxWidth()) { page ->
                        val week = remember(page, today) { weekAt(page) }
                        val busy = remember(week, reminders, events) { week.filter { itemsOn(it).isNotEmpty() }.toSet() }
                        WeekStrip(week, busy, selected, today) { selected = it }
                    }
                }
            }

            item { SectionLabel(dayName, Modifier.padding(top = 2.dp)) }
            when {
                chosen.isNotEmpty() -> item { DayTimeline(chosen, selected == today) }
                selected == today -> item { TemplatesCard() }
                else -> item {
                    PetCard {
                        Text(stringResource(R.string.home_day_empty), fontSize = 14.sp, fontWeight = FontWeight(700), color = c.inkMuted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            if (selected == today) {
                if (chosen.isNotEmpty() && repeating.size < 3) item { IdeasRow(reminders.map { it.title }.toSet()) }
                val tomorrow = byDay[today.plusDays(1)].orEmpty()
                if (tomorrow.isNotEmpty()) {
                    item { SectionLabel(stringResource(R.string.tomorrow), Modifier.padding(top = 4.dp)) }
                    item { DayList(tomorrow) }
                }
                if (later.isNotEmpty()) {
                    item { SectionLabel(stringResource(R.string.home_later), Modifier.padding(top = 4.dp)) }
                    item {
                        PetCard(padding = 0.dp) {
                            later.forEachIndexed { i, it ->
                                if (i > 0) RowDivider()
                                val day = dayOf(it.at)
                                val short = day.format(java.time.format.DateTimeFormatter.ofPattern("EEE d", locale)).replace(".", "")
                                    .replaceFirstChar { ch -> ch.titlecase(locale) }
                                val left = stringResource(R.string.later_in_days, java.time.temporal.ChronoUnit.DAYS.between(today, day).toInt())
                                ItemRow(it, showDay = true, whenText = "$short · $left")
                            }
                        }
                    }
                }
            }
            item { TipCard() }
        }
        }
    }

    // ---------------------------------------------------------------- Mascota
    @Composable
    fun PetTab(padding: PaddingValues) {
        val freeMode = !isPro && !needFreePets && prefs.freePets.size >= Prefs.FREE_PET_COUNT
        // Precio de Play en la moneda del usuario; con las herramientas de dueño, uno de prueba si Play no lo da.
        val ownerPrice = stringResource(R.string.owner_price)
        fun priceOf(a: Accessory): String? = a.productId?.let { accPrices[it] } ?: ownerPrice.takeIf { BuildConfig.OWNER_TOOLS && a.forSale }
        /** Mascotas con todos sus pelajes: pack comprado o prueba de Pro. */
        val coatOwned = remember(packsVersion, isPro) { PetType.entries.filter { prefs.hasCoats(it) }.toSet() }
        fun packPrice(p: PetType): String? = accPrices[Prefs.coatPackId(p)] ?: ownerPrice.takeIf { BuildConfig.OWNER_TOOLS }
        fun buyPack(p: PetType) {
            val id = Prefs.coatPackId(p)
            if (accPrices[id] != null) (ctx as? Activity)?.let { ProBilling.buy(it, id) }
            else if (BuildConfig.OWNER_TOOLS) prefs.ownerBuyCoats(p) // sin el producto en Play: compra de mentira
        }
        // Compró el pack de la mascota que estaba mirando: se pone ese pelaje.
        val packBoughtText = stringResource(R.string.coat_pack_bought)
        LaunchedEffect(coatOwned) {
            val p = previewPet
            if (p != null && p == pet && p in coatOwned) {
                prefs.setCoat(p, previewCoat)
                coats = coats + (p to previewCoat)
                previewPet = null
                snackbar.showSnackbar(packBoughtText)
            }
        }
        val tryingAcc = tryOn
        val preview = previewPet
        val triedPet = trying?.first
        val previewing = preview != null && preview != triedPet
        val dressed = (if (previewing) previewOutfit else null) ?: outfit
        val shown = tryingAcc?.let { dressed.with(it) } ?: dressed
        // El próximo premio del camino, si es de la cabeza o del cuello y ese lugar está libre: se ve transparente, "¿para mí?".
        val ghost = Bond.next(bondHearts)?.accessory()
            ?.takeIf { (it.slot == Slot.HEAD || it.slot == Slot.NECK) && shown[it.slot] == null && !previewing && trying == null && tryingAcc == null }
        /**
         * [content] ocupa justo lo que la tarjeta del camino (dibujada invisible debajo, para medir):
         * así las mascotas de abajo no se mueven al mirar o probar una Pro.
         */
        @Composable
        fun SameHeightAsBond(content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit) {
            Box(Modifier.fillMaxWidth()) {
                Column(Modifier.alpha(0f).clearAndSetSemantics { }) {
                    BondPathCard(petName ?: stringResource(pet.nameRes), bondHearts, enabled = false, onHow = { }, onAll = { })
                }
                content()
            }
        }
        val stagePet = preview ?: triedPet ?: pet
        val stageCoat = when {
            previewing -> previewCoat
            stagePet == triedPet -> trying?.second ?: 0
            stagePet == pet -> coatOf(pet)
            else -> 0
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WardrobeStage(
                stagePet, stageCoat, shown, stageView ?: PetView.FRONT, petSubject,
                if (previewing) stringResource(R.string.pet_preview) else null,
                activeSlot = dressSlot,
                onTap = { stageView = PetView.HAPPY },
                onSlot = { dressSlot = it },
                ghost = ghost,
            )
            when {
                previewing -> preview?.let { p ->
                    // Mascota Pro (se ofrece Pro) o solo un pelaje de una que ya tiene (se ofrece su pack).
                    val petLocked = !isPro && p !in prefs.freePets
                    val packPrice = if (petLocked) null else packPrice(p)
                    SameHeightAsBond {
                        PetCard(Modifier.matchParentSize(), padding = 10.dp) {
                            Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.Center) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (previewCoat == 0) stringResource(p.nameRes) else stringResource(R.string.try_coat, stringResource(p.nameRes), previewCoat + 1),
                                        fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight(800), color = c.ink, maxLines = 1,
                                    )
                                    if (petLocked) {
                                        Spacer(Modifier.width(6.dp))
                                        ProTag()
                                    }
                                }
                                Text(
                                    if (petLocked) stringResource(R.string.pet_preview_body)
                                    else stringResource(R.string.coat_pack_body, stringResource(p.nameRes).lowercase()),
                                    fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight(600), color = c.inkMuted,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                val small = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                                    androidx.compose.material3.Button(
                                        onClick = { startTry(p, previewCoat) }, modifier = Modifier.weight(1f).height(36.dp), contentPadding = small,
                                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = c.cocoa, contentColor = c.surface),
                                    ) { Text(stringResource(R.string.pet_preview_try), fontSize = 13.sp, fontWeight = FontWeight(800), maxLines = 1) }
                                    when {
                                        petLocked -> OutlinedButton(onClick = { showPro = true }, modifier = Modifier.weight(1f).height(36.dp), contentPadding = small) {
                                            Text(stringResource(R.string.see_pro), color = c.cocoa, fontSize = 13.sp, fontWeight = FontWeight(800), maxLines = 1)
                                        }
                                        packPrice != null -> OutlinedButton(
                                            onClick = { buyPack(p) }, enabled = billingStatus != ProBilling.Status.WORKING,
                                            modifier = Modifier.weight(1f).height(36.dp), contentPadding = small,
                                        ) {
                                            Text(stringResource(R.string.shop_buy, packPrice), color = c.cocoa, fontSize = 13.sp, fontWeight = FontWeight(800), maxLines = 1)
                                        }
                                        // Sin precio de Play (producto sin cargar o sin Play Store): solo se puede probar.
                                        else -> Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
                trying != null -> trying?.let { (p, coat) ->
                    SameHeightAsBond { TryCard(p, coat, Modifier.matchParentSize(), fill = true) }
                }
                else -> BondPathCard(petName ?: stringResource(pet.nameRes), bondHearts, onHow = { sub = SUB_PATH }, onAll = { sub = SUB_PATH })
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                SectionLabel(stringResource(R.string.dress_pets))
                if (!isPro) {
                    Spacer(Modifier.width(6.dp))
                    ProTag()
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { showPro = true }) { Text(stringResource(R.string.see_pro), color = c.cocoa, fontWeight = FontWeight(800)) }
                }
            }
            PetStrip(
                mine = pet, previewed = preview, isLocked = { p -> freeMode && p !in prefs.freePets }, coatOf = { p -> if (p == pet) coatOf(p) else 0 },
            ) { p ->
                when {
                    p == pet -> {
                        previewPet = null
                        previewCoat = 0
                    }
                    freeMode && p !in prefs.freePets -> {
                        previewPet = p
                        previewCoat = 0
                    }
                    else -> {
                        previewPet = null
                        selectPet(p)
                    }
                }
            }
            // Pelajes, debajo de la tira para que ella no se mueva. Sin su pack se ven con candado: tocarlos los muestra en la vista previa.
            // Mientras no se venden (Shop.COATS_FOR_SALE), no se ven.
            if (Shop.COATS_FOR_SALE) {
            val coatPet = if (previewing) preview ?: pet else triedPet ?: pet
            Text(stringResource(R.string.coat_title), fontSize = 12.sp, fontWeight = FontWeight(800), color = c.inkMuted)
            CoatDots(
                coatPet,
                selected = when {
                    previewing -> previewCoat
                    triedPet != null -> trying?.second ?: 0
                    else -> coatOf(pet)
                },
                locked = coatPet !in coatOwned,
            ) { i ->
                when {
                    triedPet == null && coatPet == pet && pet in coatOwned -> {
                        prefs.setCoat(pet, i)
                        coats = coats + (pet to i)
                        previewPet = null
                    }
                    previewing || triedPet == null -> {
                        previewCoat = i
                        // El original de la propia mascota es lo que ya tiene: no hay nada que previsualizar.
                        previewPet = if (coatPet == pet && i == 0) null else coatPet
                    }
                    else -> startTry(coatPet, i)
                }
            }
            }
            if (freeMode && canChangeFreePets) {
                OutlineChip(stringResource(R.string.free_pets_change), Icons.Outlined.SwapHoriz) { changingFreePets = true }
            }
        }
        dressSlot?.let { slot ->
            val available = Accessory.entries.filter {
                if (it.pack) Outfit.clothesUnlocked(ctx)
                else !it.forSale || it in bought || (Outfit.onSale(ctx, it) && priceOf(it) != null)
            }
            val items = dressItems(slot, available)
            val lockedText = stringResource(R.string.acc_locked)
            val lockedOneText = stringResource(R.string.acc_locked_one)
            fun closeSheet() {
                dressSlot = null
                tryOn = null
                lockedNote = null
            }
            DressSheet(
                slot,
                onSlot = {
                    dressSlot = it
                    tryOn = null
                    lockedNote = null
                },
                onDismiss = ::closeSheet,
                note = lockedNote,
                grid = {
                    AccessoryGrid(
                        slot, items, dressed, bondHearts, bought, items.mapNotNull { a -> priceOf(a)?.let { a to it } }.toMap(), tryingAcc,
                        gifted = remember(bondVersion) { Outfit.gifted(ctx) },
                        onNone = {
                            tryOn = null
                            lockedNote = null
                            if (previewing) previewOutfit = dressed.without(slot) else Outfit.save(ctx, outfit.without(slot))
                        },
                    ) { acc ->
                        lockedNote = null
                        if (!acc.forSale && acc.at > bondHearts) {
                            tryOn = null
                            val missing = acc.at - bondHearts
                            lockedNote = if (missing == 1) lockedOneText.format(acc.at) else lockedText.format(acc.at, missing)
                        } else if (acc.forSale && acc !in bought) {
                            tryOn = if (tryingAcc == acc) null else acc
                        } else {
                            tryOn = null
                            val next = dressed.toggle(acc)
                            if (previewing) previewOutfit = next else Outfit.save(ctx, next)
                            if (acc == Accessory.BED && next.wearing(acc)) stageView = PetView.SLEEP
                        }
                    }
                },
                footer = {
                    if (tryingAcc != null) {
                        val price = priceOf(tryingAcc).orEmpty()
                        val fromPlay = tryingAcc.productId?.let { accPrices[it] } != null
                        // El estado de Play es de toda la app (también la consulta al abrir): solo cuenta después de tocar Comprar.
                        var buyTapped by remember(tryingAcc) { mutableStateOf(false) }
                        val note = if (!buyTapped) null else when (billingStatus) {
                            ProBilling.Status.WORKING -> stringResource(R.string.pro_working)
                            ProBilling.Status.PENDING -> stringResource(R.string.shop_pending)
                            ProBilling.Status.UNAVAILABLE -> stringResource(R.string.pro_unavailable)
                            ProBilling.Status.ERROR -> stringResource(R.string.pro_error)
                            ProBilling.Status.IDLE -> null
                        }
                        TryBar(
                            price, note, busy = billingStatus == ProBilling.Status.WORKING,
                            onRemove = { tryOn = null },
                            onBuy = {
                                buyTapped = true
                                if (fromPlay) {
                                    (ctx as? Activity)?.let { ProBilling.buy(it, tryingAcc.productId!!) }
                                } else {
                                    // Herramientas de dueño sin el producto en Play: compra de mentira.
                                    Outfit.ownerBuy(ctx, tryingAcc)
                                    Outfit.wear(ctx, tryingAcc)
                                }
                            },
                        )
                    }
                },
            )
        }
    }

    // ---------------------------------------------------------------- Ajustes
    @Composable
    fun PermsRow() = SettingRow(
        Icons.Outlined.BatteryChargingFull, stringResource(R.string.row_perms),
        if (missingPerms == 0) stringResource(R.string.perms_ok) else "⚠ " + stringResource(R.string.perms_missing, missingPerms),
        summaryColor = if (missingPerms == 0) null else c.honeyDeep,
        onClick = { sub = SUB_PERMS },
    )

    @Composable
    fun SettingsTab(padding: PaddingValues) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.tab_settings), fontSize = 24.sp, fontWeight = FontWeight(800), color = c.ink, modifier = Modifier.padding(start = 4.dp))
            // Tu plan
            val planShape = RoundedCornerShape(18.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().background(c.sageSoft, planShape).padding(14.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(34.dp).background(c.surfaceRaised, RoundedCornerShape(10.dp))) {
                    Icon(Icons.Outlined.StarOutline, contentDescription = null, tint = c.cocoa, modifier = Modifier.size(18.dp))
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        stringResource(
                            when {
                                prefs.proPurchased -> R.string.plan_pro_title
                                trialDays != null -> R.string.plan_trial_title
                                else -> R.string.plan_free_title
                            },
                        ),
                        fontSize = 14.sp, fontWeight = FontWeight(800), color = c.ink,
                    )
                    Text(
                        when {
                            prefs.proPurchased -> stringResource(R.string.plan_pro_sub)
                            trialDays != null -> stringResource(R.string.plan_trial_sub, trialDays)
                            else -> stringResource(R.string.plan_free_sub)
                        },
                        fontSize = 12.sp, fontWeight = FontWeight(600), color = c.inkMuted,
                    )
                }
                OutlineChip(stringResource(R.string.pro_see_plans)) { showPro = true }
            }
            SectionLabel(stringResource(R.string.tab_alerts), Modifier.padding(top = 4.dp))
            PetCard(padding = 0.dp) {
                // Sin un permiso los avisos pueden llegar tarde: mientras falte, va primero.
                if (missingPerms > 0) {
                    PermsRow()
                    RowDivider()
                }
                SettingRow(
                    Icons.Outlined.NotificationsNone, stringResource(R.string.row_notify),
                    listOfNotNull(
                        stringResource(
                            R.string.notify_sum_style,
                            stringResource(if (bubbleStyle == Prefs.BUBBLE_CLOUD) R.string.bubble_cloud else R.string.bubble_caramel),
                        ),
                        if (quietAlerts) stringResource(R.string.quiet_title).lowercase() else null,
                    ).joinToString(" · "),
                    onClick = { sub = SUB_NOTIFY },
                )
                RowDivider()
                SettingRow(
                    Icons.Outlined.Schedule, stringResource(R.string.row_unanswered),
                    listOf(
                        if (autoHide) stringResource(R.string.notify_sum_auto, autoSeconds) else stringResource(R.string.notify_sum_fixed),
                        if (insistMinutes > 0) stringResource(R.string.notify_sum_insist, insistMinutes) else stringResource(R.string.notify_sum_no_insist),
                    ).joinToString(" · "),
                    onClick = { sub = SUB_UNANSWERED },
                )
                RowDivider()
                SettingRow(
                    Icons.Outlined.TouchApp, stringResource(R.string.section_tap),
                    stringResource(tapAction.labelRes),
                    onClick = { sub = SUB_TAP },
                )
                RowDivider()
                SettingRow(
                    Icons.AutoMirrored.Outlined.VolumeOff, stringResource(R.string.row_mute), stringResource(R.string.row_mute_sub),
                    onClick = null,
                    trailing = {
                        Switch(checked = muted, onCheckedChange = {
                            muted = it
                            prefs.muted = it
                        })
                    },
                )
                RowDivider()
                SettingRow(
                    Icons.Outlined.Bedtime, stringResource(R.string.row_dnd),
                    if (bedtime && isPro) stringResource(R.string.dnd_sum_on, hhmm(bedStart), hhmm(bedEnd)) else stringResource(R.string.dnd_sum_off),
                    onClick = { sub = SUB_DND },
                )
                RowDivider()
                val lead = if (calLead == 0) stringResource(R.string.cal_at_start) else stringResource(R.string.cal_sum_lead, calLead)
                SettingRow(
                    Icons.Outlined.CalendarMonth, stringResource(R.string.row_calendar),
                    when {
                        !(calEnabled && hasCalendar && isPro) -> stringResource(R.string.cal_sum_off)
                        calIds.isEmpty() -> stringResource(R.string.cal_sum_all, lead)
                        else -> stringResource(R.string.cal_sum_some, calIds.size, lead)
                    },
                    onClick = { sub = SUB_CALENDAR },
                    trailing = if (!isPro) ({ ProTag() }) else null,
                )
            }
            SectionLabel(stringResource(R.string.tab_pet), Modifier.padding(top = 4.dp))
            PetCard(padding = 0.dp) {
                SettingRow(
                    Icons.Outlined.Visibility, stringResource(R.string.row_pet_onscreen),
                    stringResource(if (!enabled) R.string.pet_state_off else if (paused) R.string.pet_state_paused else R.string.pet_state_on),
                    onClick = null,
                    trailing = { Switch(checked = enabled, onCheckedChange = ::setEnabled) },
                )
                if (enabled) {
                    RowDivider()
                    SettingRow(
                        Icons.Outlined.Pause, stringResource(R.string.row_pause),
                        if (paused) stringResource(R.string.home_back_at, hhmm(minuteOfDay(pausedUntil))) else stringResource(R.string.row_pause_sub),
                        onClick = null,
                        trailing = {
                            if (paused) OutlineChip(stringResource(R.string.pet_resume_now)) {
                                resumePet()
                                if (canOverlay) PetOverlayService.start(ctx)
                            } else OutlineChip(stringResource(R.string.home_pause_1h)) { pauseHour() }
                        },
                    )
                }
                RowDivider()
                SettingRow(Icons.Outlined.Pets, stringResource(R.string.row_look), stringResource(R.string.row_look_sub), onClick = { sub = SUB_LOOK })
                RowDivider()
                SettingRow(
                    Icons.Outlined.MailOutline, stringResource(R.string.friendly_title),
                    stringResource(friendlyLabel(friendly)),
                    onClick = { sub = SUB_FRIENDLY },
                )
            }
            SectionLabel(stringResource(R.string.settings_group_general), Modifier.padding(top = 4.dp))
            PetCard(padding = 0.dp) {
                SettingRow(Icons.Outlined.Palette, stringResource(R.string.row_theme), null, onClick = null)
                Box(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp)) {
                    ChipRow(
                        listOf(Prefs.THEME_SYSTEM, Prefs.THEME_LIGHT, Prefs.THEME_DARK), theme,
                        label = {
                            when (it) {
                                Prefs.THEME_LIGHT -> ctx.getString(R.string.theme_light)
                                Prefs.THEME_DARK -> ctx.getString(R.string.theme_dark)
                                else -> ctx.getString(R.string.theme_system)
                            }
                        },
                    ) {
                        theme = it
                        prefs.theme = it
                    }
                }
                RowDivider()
                if (missingPerms == 0) {
                    PermsRow()
                    RowDivider()
                }
                SettingRow(
                    Icons.AutoMirrored.Outlined.HelpOutline, stringResource(R.string.row_help), stringResource(R.string.help_sum),
                    onClick = { sub = SUB_HELP },
                )
            }
            val version = remember {
                runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull().orEmpty()
            }
            // Versiones de prueba: 7 toques en la versión abren las herramientas de dueño.
            var versionTaps by remember { mutableIntStateOf(0) }
            Text(
                stringResource(R.string.version_label, version) +
                    if (com.petnotifications.BuildConfig.OWNER_TOOLS && prefs.ownerPlan != Prefs.OWNER_NORMAL) " · " + stringResource(R.string.owner_badge) else "",
                fontSize = 12.sp, color = c.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().then(
                    if (com.petnotifications.BuildConfig.OWNER_TOOLS) Modifier.clickable {
                        if (++versionTaps >= 7) {
                            versionTaps = 0
                            showOwner = true
                        }
                    } else Modifier,
                ),
            )
        }
    }

    @Composable
    fun SubPage(padding: PaddingValues, content: @Composable ColumnScope.() -> Unit) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }

    @Composable
    fun NotifyPage(padding: PaddingValues) = SubPage(padding) {
        SectionLabel(stringResource(R.string.row_bubble))
        PetCard {
            Text(stringResource(R.string.bubble_help), style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            val word = callWord(pet.sound(ctx))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp)) {
                listOf(Prefs.BUBBLE_CARAMEL to R.string.bubble_caramel, Prefs.BUBBLE_CLOUD to R.string.bubble_cloud).forEach { (style, label) ->
                    val selected = bubbleStyle == style
                    // El Caramelo (el rosa) es de Pro: sin Pro se ve apagado y tocarlo abre los planes.
                    val locked = style == Prefs.BUBBLE_CARAMEL && !isPro
                    Box(Modifier.weight(1f)) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .border(if (selected) 2.dp else 1.dp, if (selected) c.cocoa else c.line, RoundedCornerShape(16.dp))
                                .clickable {
                                    if (locked) {
                                        showPro = true
                                    } else {
                                        bubbleStyle = style
                                        prefs.bubbleStyle = style
                                    }
                                }
                                .padding(vertical = 8.dp),
                        ) {
                            Box(Modifier.alpha(if (locked) 0.5f else 1f)) { StickerBubble(word, style, mirrored = false, id = style.toLong()) }
                            Text(
                                stringResource(label), style = MaterialTheme.typography.labelLarge,
                                color = if (selected) c.cocoa else c.inkMuted,
                            )
                        }
                        if (locked) ProCorner(Modifier.align(Alignment.TopEnd))
                    }
                }
            }
        }
        PetCard {
            SwitchRow(stringResource(R.string.quiet_title), stringResource(R.string.quiet_sub), quietAlerts) {
                quietAlerts = it
                prefs.quietAlerts = it
            }
        }
        SectionLabel(stringResource(R.string.sound_title))
        PetCard {
            // Sonido de los avisos que muestra la mascota (su notificación va callada).
            val sounds = remember { com.petnotifications.overlay.PetSounds(ctx) }
            DisposableEffect(Unit) { onDispose { sounds.stop() } }
            fun choose(mode: String) {
                alertSound = mode
                prefs.alertSound = mode
            }
            val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
                @Suppress("DEPRECATION")
                val uri = result.data?.getParcelableExtra<android.net.Uri>(android.media.RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
                    ?: return@rememberLauncherForActivityResult
                alertSoundUri = uri.toString()
                prefs.alertSoundUri = alertSoundUri
                choose(Prefs.SOUND_PHONE)
            }
            val phoneName = remember(alertSoundUri) { com.petnotifications.overlay.PetSounds.phoneTitle(ctx, alertSoundUri) }
            RadioRow(
                stringResource(R.string.sound_phone),
                phoneName?.let { stringResource(R.string.sound_phone_sub, it) } ?: stringResource(R.string.sound_phone_default),
                alertSound == Prefs.SOUND_PHONE,
            ) { choose(Prefs.SOUND_PHONE) }
            ProLock(isPro, onLocked = { showPro = true }) {
                RadioRow(
                    stringResource(R.string.sound_pet, pet.mention(ctx)),
                    stringResource(R.string.sound_pet_sub),
                    alertSound == Prefs.SOUND_PET,
                ) { choose(Prefs.SOUND_PET) }
            }
            RadioRow(stringResource(R.string.sound_none), stringResource(R.string.sound_none_sub), alertSound == Prefs.SOUND_NONE) {
                choose(Prefs.SOUND_NONE)
            }
            if (alertSound != Prefs.SOUND_NONE) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(start = 4.dp)) {
                    TextButton(onClick = {
                        if (alertSound == Prefs.SOUND_PET) sounds.playPet(pet, quiet = false)
                        else sounds.playPhone(alertSoundUri, quiet = false)
                    }) { Text(stringResource(R.string.sound_try)) }
                    if (alertSound == Prefs.SOUND_PHONE) {
                        TextButton(onClick = {
                            sounds.stop()
                            val intent = android.content.Intent(android.media.RingtoneManager.ACTION_RINGTONE_PICKER)
                                .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TYPE, android.media.RingtoneManager.TYPE_NOTIFICATION)
                                .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, com.petnotifications.overlay.PetSounds.phoneUri(alertSoundUri))
                                .putExtra(android.media.RingtoneManager.EXTRA_RINGTONE_TITLE, ctx.getString(R.string.sound_pick_title))
                            runCatching { picker.launch(intent) }
                        }) { Text(stringResource(R.string.sound_pick)) }
                    }
                }
                SwitchRow(stringResource(R.string.voice_ignore_silent), stringResource(R.string.voice_ignore_silent_help), voiceIgnoreSilent) {
                    voiceIgnoreSilent = it
                    prefs.voiceIgnoreSilent = it
                }
            }
        }
    }

    @Composable
    fun UnansweredPage(padding: PaddingValues) = SubPage(padding) {
        SectionLabel(stringResource(R.string.insist_title))
        PetCard {
            Text(stringResource(R.string.insist_help), style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            if (!isPro) {
                Text(stringResource(R.string.insist_free_note), style = MaterialTheme.typography.bodySmall, color = c.ink, modifier = Modifier.padding(vertical = 4.dp))
            }
            ProLock(isPro, onLocked = { showPro = true }) {
                Column {
                    val offLabel = stringResource(R.string.insist_off)
                    val everyLabel = stringResource(R.string.insist_every)
                    ChipRow(listOf(0, 5, 10, 15, 30), insistMinutes, { if (it == 0) offLabel else everyLabel.format(it) }) {
                        insistMinutes = it
                        prefs.insistMinutes = it
                    }
                    if (insistMinutes > 0) {
                        Text(stringResource(R.string.insist_times_label), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp))
                        val onceLabel = stringResource(R.string.insist_once)
                        val timesLabel = stringResource(R.string.insist_times)
                        ChipRow(listOf(1, 3, Prefs.INSIST_MAX), insistMax, { if (it == 1) onceLabel else timesLabel.format(it) }) {
                            insistMax = it
                            prefs.insistMax = it
                        }
                    }
                    Text(stringResource(R.string.insist_scope_label), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp))
                    RadioRow(stringResource(R.string.insist_scope_all), stringResource(R.string.insist_scope_all_sub), insistAll) {
                        insistAll = true
                        prefs.insistAll = true
                    }
                    RadioRow(stringResource(R.string.insist_scope_some), stringResource(R.string.insist_scope_some_sub), !insistAll) {
                        insistAll = false
                        prefs.insistAll = false
                    }
                }
            }
        }
        SectionLabel(stringResource(R.string.section_duration))
        PetCard {
            RadioRow(stringResource(R.string.autohide_title), stringResource(R.string.autohide_sub, autoSeconds), autoHide) {
                autoHide = true
                prefs.autoHide = true
            }
            if (autoHide) {
                Slider(
                    value = autoSeconds.toFloat(), onValueChange = { autoSeconds = it.toInt() },
                    onValueChangeFinished = { prefs.autoHideSeconds = autoSeconds }, valueRange = 3f..60f,
                    modifier = Modifier.padding(start = 48.dp),
                )
            }
            RadioRow(stringResource(R.string.fixed_title), stringResource(R.string.fixed_sub), !autoHide) {
                autoHide = false
                prefs.autoHide = false
            }
            HorizontalDivider(color = c.line, modifier = Modifier.padding(vertical = 8.dp))
            Text(stringResource(R.string.unlock_repeat_title), style = MaterialTheme.typography.labelLarge)
            Text(stringResource(R.string.unlock_repeat_help), style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            val repeatLabels = mapOf(
                0 to stringResource(R.string.unlock_repeat_none),
                1 to stringResource(R.string.unlock_repeat_last),
                3 to stringResource(R.string.unlock_repeat_last3),
                Prefs.UNLOCK_REPEAT_ALL to stringResource(R.string.unlock_repeat_all),
            )
            ChipRow(repeatLabels.keys.toList(), unlockRepeat, { repeatLabels.getValue(it) }) {
                unlockRepeat = it
                prefs.unlockRepeat = it
            }
        }
    }

    @Composable
    fun TapPage(padding: PaddingValues) = SubPage(padding) {
        PetCard {
            TapAction.entries.forEach { action ->
                RadioRow(stringResource(action.labelRes), stringResource(action.descriptionRes), tapAction == action) {
                    tapAction = action
                    prefs.tapAction = action
                }
            }
            Text(stringResource(R.string.action_snooze), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp))
            val minLabel = stringResource(R.string.minutes_n)
            ChipRow(listOf(5, 10, 15, 30, 60), snooze, { minLabel.format(it) }) {
                snooze = it
                prefs.snoozeMinutes = it
            }
        }
    }

    @Composable
    fun FriendlyPage(padding: PaddingValues) = SubPage(padding) {
        PetCard {
            Text(stringResource(R.string.friendly_help), style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            ChipRow(
                listOf(Prefs.FRIENDLY_OFF, Prefs.FRIENDLY_FEW, Prefs.FRIENDLY_NORMAL, Prefs.FRIENDLY_MANY), friendly,
                label = { ctx.getString(friendlyLabel(it)) },
            ) {
                friendly = it
                prefs.friendlyLevel = it
            }
            HorizontalDivider(color = c.line, modifier = Modifier.padding(vertical = 8.dp))
            Text(stringResource(R.string.letters_help_title), style = MaterialTheme.typography.labelLarge)
            Text(stringResource(R.string.letters_help_body), style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
        }
    }

    @Composable
    fun DndPage(padding: PaddingValues) = SubPage(padding) {
        PetCard {
            Text(stringResource(R.string.sleep_help), style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            ProLock(isPro, onLocked = { showPro = true }) {
                Column {
                    SwitchRow(stringResource(R.string.sleep_bedtime_title), stringResource(R.string.sleep_bedtime_sub, hhmm(bedStart), hhmm(bedEnd)), bedtime) {
                        bedtime = it
                        prefs.sleepAtBedtime = it
                    }
                    if (bedtime) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlineChip(stringResource(R.string.time_from, hhmm(bedStart))) {
                                pickTime(ctx, bedStart) {
                                    bedStart = it
                                    prefs.bedtimeStartMin = it
                                }
                            }
                            OutlineChip(stringResource(R.string.time_to, hhmm(bedEnd))) {
                                pickTime(ctx, bedEnd) {
                                    bedEnd = it
                                    prefs.bedtimeEndMin = it
                                }
                            }
                        }
                    }
                }
            }
        }
        PetCard {
            SwitchRow(stringResource(R.string.hide_fullscreen_title), stringResource(R.string.hide_fullscreen_help), hideFullscreen) {
                hideFullscreen = it
                prefs.hideInFullscreen = it
            }
        }
    }

    @Composable
    fun CalendarPage(padding: PaddingValues) = SubPage(padding) {
        PetCard {
            ProLock(isPro, onLocked = { showPro = true }) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.cal_toggle), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Switch(checked = calEnabled && hasCalendar, onCheckedChange = { on ->
                            if (on && !hasCalendar) {
                                calendarPermission.launch(Manifest.permission.READ_CALENDAR)
                            } else {
                                calEnabled = on
                                prefs.calendarEnabled = on
                                prefs.lastCalendarCheck = System.currentTimeMillis()
                                CalendarAlarms.syncAsync(ctx)
                            }
                        })
                    }
                }
            }
            Text(stringResource(R.string.cal_help), style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
        }
        PetCard {
            ProLock(isPro, onLocked = { showPro = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.cal_save_toggle), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(checked = calSave && CalendarSave.canWrite(ctx), onCheckedChange = { on ->
                        when {
                            !on -> {
                                calSave = false
                                prefs.calendarSaveEnabled = false
                            }
                            CalendarSave.canWrite(ctx) -> startCalendarSave()
                            else -> calendarWritePermission.launch(
                                arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR),
                            )
                        }
                    })
                }
            }
            Text(stringResource(R.string.cal_save_help), style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
            if (calSave && isPro && CalendarSave.canWrite(ctx)) {
                if (saveCalendars.isEmpty()) {
                    Text(stringResource(R.string.cal_save_none), style = MaterialTheme.typography.bodySmall, color = c.ink, modifier = Modifier.padding(top = 8.dp))
                } else if (saveCalendars.size > 1) {
                    Text(stringResource(R.string.cal_save_where), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 10.dp))
                    saveCalendars.forEach { cal ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().clickable {
                                calSaveId = cal.id
                                prefs.calendarSaveId = cal.id
                            },
                        ) {
                            RadioButton(selected = cal.id == calSaveId, onClick = null, modifier = Modifier.padding(8.dp))
                            Box(Modifier.size(10.dp).background(Color(cal.color), CircleShape))
                            Column(Modifier.padding(start = 10.dp)) {
                                Text(cal.name, style = MaterialTheme.typography.bodyMedium)
                                Text(cal.account, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                            }
                        }
                    }
                }
            }
        }
        if (calEnabled && hasCalendar && isPro) {
            PetCard {
                Text(stringResource(R.string.cal_lead), style = MaterialTheme.typography.labelLarge)
                val atStart = stringResource(R.string.cal_at_start)
                val minLabel = stringResource(R.string.minutes_n)
                ChipRow(listOf(0, 5, 10, 15, 30, 60), calLead, { if (it == 0) atStart else minLabel.format(it) }) {
                    calLead = it
                    prefs.calendarLeadMinutes = it
                    CalendarAlarms.syncAsync(ctx)
                }
                Text(stringResource(R.string.calendars), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 10.dp))
                if (calendars.isEmpty()) Text(stringResource(R.string.no_calendars), style = MaterialTheme.typography.bodySmall)
                calendars.forEach { cal ->
                    val checked = calIds.isEmpty() || cal.id in calIds
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable {
                            val all = calendars.map { it.id }.toSet()
                            val current = calIds.ifEmpty { all }
                            val next = if (checked) current - cal.id else current + cal.id
                            // Todos marcados se guarda como "vacío" para incluir calendarios nuevos.
                            calIds = if (next == all) emptySet() else next
                            prefs.calendarIds = calIds
                            CalendarAlarms.syncAsync(ctx)
                        },
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null, modifier = Modifier.padding(8.dp))
                        Box(Modifier.size(10.dp).background(Color(cal.color), CircleShape))
                        Column(Modifier.padding(start = 10.dp)) {
                            Text(cal.name, style = MaterialTheme.typography.bodyMedium)
                            Text(cal.account, style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun PermsPage(padding: PaddingValues) = SubPage(padding) {
        if (missingPerms > 0) {
            val shape = RoundedCornerShape(18.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().background(c.honeySoft, shape).border(1.dp, c.honey, shape).padding(14.dp),
            ) {
                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = c.honeyDeep, modifier = Modifier.size(20.dp))
                Text(
                    if (missingPerms == 1) stringResource(R.string.perms_alert_one) else stringResource(R.string.perms_alert_many, missingPerms),
                    fontSize = 13.sp, fontWeight = FontWeight(700), color = c.ink, modifier = Modifier.padding(start = 10.dp),
                )
            }
        }
        PetCard(padding = 0.dp) {
            PermissionRow(stringResource(R.string.permission_overlay), canOverlay) { askOverlay() }
            if (Build.VERSION.SDK_INT >= 33) {
                RowDivider()
                PermissionRow(stringResource(R.string.permission_notifications), hasNotifications) {
                    notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                RowDivider()
                PermissionRow(stringResource(R.string.permission_exact), exactAlarms) {
                    ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}")))
                }
            }
            RowDivider()
            PermissionRow(stringResource(R.string.permission_calendar), hasCalendar, optional = true) {
                calendarPermission.launch(Manifest.permission.READ_CALENDAR)
            }
            RowDivider()
            PermissionRow(stringResource(R.string.permission_battery), batteryFree) { openAppSettings(ctx) }
        }
        // Aunque la optimización esté desactivada, varias marcas cierran apps por su cuenta.
        PetCard { BatteryGuide(Modifier.fillMaxWidth()) }
        // Aviso fijo de Android ("se muestra sobre otras apps"): se puede apagar solo para esta app.
        PetCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.notice_row_title), fontSize = 14.sp, fontWeight = FontWeight(800), color = c.ink)
                    Text(stringResource(R.string.notice_row_help), style = MaterialTheme.typography.bodySmall, color = c.inkMuted)
                }
                Spacer(Modifier.width(8.dp))
                OutlineChip(stringResource(R.string.notice_row_button)) { openOverlayNoticeSettings(ctx) }
            }
        }
    }

    @Composable
    fun PathPage(padding: PaddingValues) = SubPage(padding) {
        BondPathPage(petName ?: stringResource(pet.nameRes), bondHearts)
    }

    /** "Globo de lo que viene": 5 miniaturas; sin Pro, los que no son el de por defecto se ven un rato en la mascota. */
    @Composable
    fun UpcomingStyleCard() = PetCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.upcoming_style_title), fontSize = 14.sp, fontWeight = FontWeight(800), color = c.ink)
            if (!isPro) ProTag(Modifier.padding(start = 8.dp))
        }
        Text(stringResource(R.string.upcoming_style_help), fontSize = 12.sp, fontWeight = FontWeight(600), color = c.inkMuted)
        UpcomingStyle.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 10.dp).height(IntrinsicSize.Min)) {
                pair.forEach { style ->
                    val selected = upcomingStyle == style
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(16.dp))
                            .border(if (selected) 2.dp else 1.dp, if (selected) c.cocoa else c.line, RoundedCornerShape(16.dp))
                            .clickable {
                                if (isPro || style == UpcomingStyle.DEFAULT) {
                                    upcomingStyle = style
                                    if (isPro) prefs.upcomingStyle = style
                                } else if (PetOverlayService.running && !PetOverlayService.hiddenNow) {
                                    PetOverlayService.previewUpcoming(ctx, style)
                                } else showPro = true
                            }
                            .padding(vertical = 8.dp),
                    ) {
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { UpcomingThumb(style) }
                        Text(
                            stringResource(style.labelRes), style = MaterialTheme.typography.labelLarge,
                            color = if (selected) c.cocoa else c.inkMuted,
                        )
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }

    /** "Cómo se ve la mascota": su nombre, tamaño y transparencia (Pro), modo fantasma y qué tan inquieta es. */
    @Composable
    fun LookPage(padding: PaddingValues) = SubPage(padding) {
        PetCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.pet_says, stringResource(pet.nameRes), stringResource(pet.soundRes)),
                    fontSize = 13.sp, fontWeight = FontWeight(600), color = c.inkMuted, modifier = Modifier.weight(1f),
                )
                OutlineChip(stringResource(if (petName == null) R.string.pet_name_give_chip else R.string.pet_name_chip)) { naming = pet }
            }
        }
        PetCard {
            ProLock(isPro, onLocked = { showPro = true }) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.size_title), fontSize = 14.sp, fontWeight = FontWeight(700), color = c.ink, modifier = Modifier.weight(1f))
                    }
                    PetSlider(size.toFloat(), { size = it.toInt() }, { prefs.petSizeDp = size }, 48f..120f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.transparency_title), fontSize = 14.sp, fontWeight = FontWeight(700), color = c.ink, modifier = Modifier.weight(1f))
                    }
                    PetSlider(opacity.toFloat(), { opacity = it.toInt() }, { prefs.petOpacity = opacity }, 40f..100f)
                }
            }
            HorizontalDivider(color = c.line, modifier = Modifier.padding(vertical = 6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(stringResource(R.string.ghost_title), fontSize = 14.sp, fontWeight = FontWeight(800), color = c.ink)
                    Text(stringResource(R.string.ghost_help), fontSize = 12.sp, fontWeight = FontWeight(600), color = c.inkMuted)
                }
                Switch(checked = ghost, onCheckedChange = {
                    ghost = it
                    prefs.ghostMode = it
                })
            }
            HorizontalDivider(color = c.line, modifier = Modifier.padding(vertical = 6.dp))
            // Vida propia: cada cuánto hace algo sola (gratis para todos).
            Text(stringResource(R.string.lively_title), fontSize = 14.sp, fontWeight = FontWeight(800), color = c.ink)
            Text(stringResource(R.string.lively_help), fontSize = 12.sp, fontWeight = FontWeight(600), color = c.inkMuted)
            Spacer(Modifier.height(6.dp))
            ChipRow(
                listOf(Prefs.LIVELY_CALM, Prefs.LIVELY_NORMAL, Prefs.LIVELY_ACTIVE), liveliness,
                label = {
                    when (it) {
                        Prefs.LIVELY_CALM -> ctx.getString(R.string.lively_calm)
                        Prefs.LIVELY_ACTIVE -> ctx.getString(R.string.lively_active)
                        else -> ctx.getString(R.string.lively_normal)
                    }
                },
            ) {
                liveliness = it
                prefs.liveliness = it
            }
        }
        UpcomingStyleCard()
    }

    @Composable
    fun HelpPage(padding: PaddingValues) = SubPage(padding) {
        PetCard(padding = 0.dp) {
            SettingRow(Icons.Outlined.TouchApp, stringResource(R.string.help_how), stringResource(R.string.tut_open_sub), onClick = onShowTutorial)
            RowDivider()
            SettingRow(Icons.Outlined.NotificationsNone, stringResource(R.string.test_alert), null, onClick = ::testAlert)
            RowDivider()
            SettingRow(Icons.Outlined.Pets, stringResource(R.string.onboarding_again), null, onClick = onShowOnboarding)
            RowDivider()
            SettingRow(Icons.Outlined.MailOutline, stringResource(R.string.feedback), null, onClick = { showFeedback = true })
            RowDivider()
            SettingRow(Icons.Outlined.Insights, stringResource(R.string.diag_open), null, onClick = { showDiagnostics = true })
        }
    }

    val subTitle = when (sub) {
        SUB_LOOK -> R.string.row_look
        SUB_NOTIFY -> R.string.row_notify
        SUB_UNANSWERED -> R.string.row_unanswered
        SUB_TAP -> R.string.section_tap
        SUB_FRIENDLY -> R.string.friendly_title
        SUB_DND -> R.string.row_dnd
        SUB_CALENDAR -> R.string.row_calendar
        SUB_PERMS -> R.string.row_perms
        SUB_HELP -> R.string.row_help
        SUB_PATH -> R.string.bond_path_title
        else -> null
    }
    Scaffold(
        containerColor = c.surface,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (subTitle != null) {
                TopAppBar(
                    title = { Text(stringResource(subTitle), fontWeight = FontWeight(800)) },
                    navigationIcon = {
                        IconButton(onClick = { sub = null }) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.back))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = c.surface),
                )
            }
        },
        bottomBar = {
            NavigationBar(containerColor = c.surfaceRaised) {
                listOf(
                    Triple(TAB_ALERTS, R.string.tab_alerts, Icons.Outlined.NotificationsNone),
                    Triple(TAB_PET, R.string.tab_pet, Icons.Outlined.Pets),
                    Triple(TAB_SETTINGS, R.string.tab_settings, Icons.Outlined.Tune),
                ).forEach { (id, label, icon) ->
                    NavigationBarItem(
                        selected = tab == id,
                        onClick = {
                            tab = id
                            sub = null
                        },
                        icon = { Icon(icon, contentDescription = null) },
                        label = { Text(stringResource(label), fontWeight = if (tab == id) FontWeight(900) else FontWeight(700)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = c.cocoa, selectedTextColor = c.cocoa, indicatorColor = c.blushSoft,
                            unselectedIconColor = c.inkMuted, unselectedTextColor = c.inkMuted,
                        ),
                    )
                }
            }
        },
        floatingActionButton = {
            if (tab == TAB_ALERTS && sub == null && (reminders.isNotEmpty() || events.isNotEmpty())) {
                ExtendedFloatingActionButton(
                    onClick = { creating = true },
                    containerColor = c.cocoa,
                    contentColor = c.surface,
                    icon = { Icon(Icons.Default.Add, null) },
                    text = { Text(stringResource(R.string.fab_reminder), fontWeight = FontWeight(800)) },
                )
            }
        },
    ) { padding ->
        when (sub) {
            SUB_LOOK -> LookPage(padding)
            SUB_NOTIFY -> NotifyPage(padding)
            SUB_UNANSWERED -> UnansweredPage(padding)
            SUB_TAP -> TapPage(padding)
            SUB_FRIENDLY -> FriendlyPage(padding)
            SUB_DND -> DndPage(padding)
            SUB_CALENDAR -> CalendarPage(padding)
            SUB_PERMS -> PermsPage(padding)
            SUB_HELP -> HelpPage(padding)
            SUB_PATH -> PathPage(padding)
            // Las 3 pestañas se pasan también deslizando el dedo.
            else -> HorizontalPager(pager, modifier = Modifier.fillMaxSize()) { page ->
                when (page) {
                    TAB_PET -> PetTab(padding)
                    TAB_SETTINGS -> SettingsTab(padding)
                    else -> AlertsTab(padding)
                }
            }
        }
    }

    celebration?.let { cel ->
        fun close() {
            Bond.markCelebrated(ctx, cel)
            bondVersion++
        }
        BondCelebrationDialog(
            cel, petName ?: stringResource(pet.nameRes), pet, coatOf(pet), outfit,
            onWear = { acc ->
                close()
                Outfit.wear(ctx, acc)
                tab = TAB_PET
            },
            // "¡A ver!": la mascota (que está en pantalla, encima de la app) hace el truco.
            onShow = { reward ->
                close()
                if (PetOverlayService.running) PetOverlayService.showReward(ctx, reward)
            },
            onAll = {
                close()
                tab = TAB_PET
                sub = SUB_PATH
            },
            onDismiss = ::close,
        )
    }

    if (showOwner) OwnerToolsDialog { showOwner = false }

    deleting?.let { r ->
        val next = nextOccurrence(r.timeMillis, RepeatRule.parse(r.repeat), r.timeMillis)
        val nextText = formatWhen(next)
        val skippedText = stringResource(R.string.skipped_next, nextText)
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.delete_repeat_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.delete_repeat_body))
                    OutlinedButton(onClick = {
                        deleting = null
                        scope.launch {
                            withContext(Dispatchers.IO) {
                                val skipped = r.copy(timeMillis = next, fired = false)
                                dao.update(skipped)
                                AlertScheduler.schedule(ctx, skipped)
                            }
                            snackbar.showSnackbar(skippedText)
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.delete_skip_next, formatWhen(r.timeMillis))) }
                    OutlinedButton(onClick = {
                        deleting = null
                        deleteNow(r)
                    }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.delete_all)) }
                }
            },
            confirmButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (changingFreePets) {
        FreePetChooser(
            initial = prefs.freePets,
            changing = true,
            onCancel = { changingFreePets = false },
            onSeePlans = {},
            onChosen = {
                prefs.freePets = it
                prefs.freePetChanges = prefs.freePetChanges + 1
                changingFreePets = false
                canChangeFreePets = prefs.canChangeFreePets()
                if (pet !in it) {
                    pet = it.first()
                    prefs.pet = pet
                }
            },
        )
    }

    if (showMissed) {
        val lines = remember { prefs.missedList }
        AlertDialog(
            onDismissRequest = onMissedShown,
            title = { Text(stringResource(R.string.missed_list_title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (lines.isEmpty()) Text(stringResource(R.string.missed_list_empty))
                    lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    prefs.missedList = emptyList()
                    onMissedShown()
                }) { Text(stringResource(R.string.done_button)) }
            },
        )
    }

    naming?.let { p ->
        PetNameDialog(p, prefs.petName(p).orEmpty()) { newName ->
            prefs.setPetName(p, newName)
            naming = null
            namesVersion++
        }
    }

    if (showPro) ProDialog(onDismiss = { showPro = false })
    if (showFeedback) FeedbackDialog(onDismiss = { showFeedback = false })
    if (showDiagnostics) {
        DiagnosticsDialog(
            onDismiss = { showDiagnostics = false },
            onSendByEmail = {
                showDiagnostics = false
                showFeedback = true
            },
        )
    }
    // Terminó la prueba de Pro: una sola vez, lo que se va, con Comprar Pro y Seguir gratis.
    var trialEnd by remember { mutableStateOf(prefs.shouldShowTrialEnd()) }
    if (trialEnd && !showPro && !needFreePets) {
        TrialEndDialog(
            prefs,
            onBuy = {
                trialEnd = false
                prefs.trialEndShown = true
                showPro = true
            },
            onStayFree = {
                trialEnd = false
                prefs.trialEndShown = true
            },
        )
    }
    if (!showPro && needFreePets) {
        FreePetChooser(
            initial = setOf(pet),
            onChosen = {
                prefs.freePets = it
                needFreePets = false
                canChangeFreePets = prefs.canChangeFreePets()
                if (pet !in it) {
                    pet = it.first()
                    prefs.pet = pet
                }
            },
            onSeePlans = { showPro = true },
        )
    }

    LaunchedEffect(newReminder) {
        if (newReminder) {
            creating = true
            onNewReminderShown()
        }
    }

    if (creating || editing != null || draft != null) {
        ReminderEditor(
            initial = editing ?: draft,
            onDismiss = {
                creating = false
                editing = null
                draft = null
            },
            onSave = { r ->
                creating = false
                editing = null
                draft = null
                scope.launch {
                    withContext(Dispatchers.IO) {
                        val saved = if (r.id == 0L) r.copy(id = dao.insert(r)) else r.also { dao.update(it) }
                        AlertScheduler.schedule(ctx, saved)
                        CalendarSave.save(ctx, saved)
                    }
                }
            },
            isPro = isPro,
            insistAll = insistAll,
            insistMinutes = insistMinutes,
            insistMax = insistMax,
            onLocked = { showPro = true },
        )
    }

    val shownDetail = openReminderId ?: detailId
    if (shownDetail != null) {
        ReminderDetail(
            id = shownDetail,
            dao = dao,
            onEdit = {
                onReminderShown()
                detailId = null
                editing = it
            },
            onDelete = {
                onReminderShown()
                detailId = null
                requestDelete(it)
            },
            onDismiss = {
                onReminderShown()
                detailId = null
            },
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.padding(top = 8.dp))
            content()
        }
    }
}

/** Permiso: nombre y, a la derecha, "✓ Listo" (cocoa), "Permitir" (chip) u "Opcional". */
@Composable
private fun PermissionRow(label: String, granted: Boolean, optional: Boolean = false, onRequest: () -> Unit) {
    val c = Pet.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight(700), color = c.ink, modifier = Modifier.weight(1f))
        when {
            granted -> Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Check, contentDescription = null, tint = c.cocoa, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.perm_ready), fontSize = 13.sp, fontWeight = FontWeight(800), color = c.cocoa, modifier = Modifier.padding(start = 4.dp))
            }
            optional -> TextButton(onClick = onRequest) {
                Text(stringResource(R.string.perm_optional), fontSize = 13.sp, fontWeight = FontWeight(700), color = c.inkMuted)
            }
            else -> SoftChip(stringResource(R.string.allow), null, onRequest)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PetPicker(selected: PetType, onSelect: (PetType) -> Unit) = PetPicker(setOf(selected), emptySet(), onSelect)

/** Selector de mascotas. Las de [locked] (sin Pro) se ven apagadas con la etiqueta "PRO". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PetPicker(selected: Set<PetType>, locked: Set<PetType>, onSelect: (PetType) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PetType.launch.forEach { p ->
            val isSelected = p in selected
            Box {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        RoundedCornerShape(16.dp),
                    )
                    .border(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(16.dp),
                    )
                    .selectable(isSelected, role = Role.RadioButton) { onSelect(p) }
                    .padding(vertical = 8.dp),
            ) {
                Image(
                    petPainter(p, PetView.FRONT), contentDescription = null,
                    modifier = Modifier.size(52.dp).alpha(if (p in locked) 0.45f else 1f),
                )
                Text(stringResource(p.nameRes), style = MaterialTheme.typography.labelMedium)
            }
            if (p in locked) ProBadge(Modifier.align(Alignment.TopEnd))
            }
        }
    }
}

@Composable
private fun RadioRow(title: String, subtitle: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun hhmm(minutes: Int) = "%02d:%02d".format(minutes / 60, minutes % 60)

private fun minuteOfDay(millis: Long): Int {
    val c = java.util.Calendar.getInstance().apply { timeInMillis = millis }
    return c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE)
}

private fun pickTime(ctx: Context, minutes: Int, onPicked: (Int) -> Unit) {
    TimePickerDialog(ctx, { _, h, m -> onPicked(h * 60 + m) }, minutes / 60, minutes % 60, true).show()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o ->
            FilterChip(selected = o == selected, onClick = { onSelect(o) }, label = { Text(label(o)) })
        }
    }
}

internal fun notificationsGranted(ctx: Context) =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

internal fun batteryUnrestricted(ctx: Context) =
    ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)

private const val TAB_ALERTS = 0
private const val TAB_PET = 1
/** Alto de la escena de Avisos: entera y achicada a encabezado fijo. */
private const val SCENE_MAX_DP = 200f
private const val SCENE_MIN_DP = 56f
private const val TAB_SETTINGS = 2
private const val TAB_COUNT = 3
private const val SUB_LOOK = "look"
private const val SUB_NOTIFY = "notify"
private const val SUB_UNANSWERED = "unanswered"
private const val SUB_TAP = "tap"
private const val SUB_FRIENDLY = "friendly"
private const val SUB_DND = "dnd"
private const val SUB_CALENDAR = "calendar"
private const val SUB_PERMS = "perms"
private const val SUB_HELP = "help"
private const val SUB_PATH = "path"

/** Algo que va a sonar: un recordatorio propio o un evento del calendario. */
/** Semanas que se pueden recorrer en Avisos, además de la actual. */
private const val WEEKS_AHEAD = 52

private data class HomeItem(val at: Long, val title: String, val reminder: Reminder?, val event: PetAlert?, val key: String = "")

/** Plantilla de Avisos: lo que dice el chip, el título que pone y la repetición sugerida. */
private class Template(@androidx.annotation.StringRes val label: Int, @androidx.annotation.StringRes val title: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector, val repeat: Repeat)


private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

private fun hhmmOf(millis: Long): String =
    java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(millis))

private fun friendlyLabel(level: Int) = when (level) {
    Prefs.FRIENDLY_OFF -> R.string.friendly_off
    Prefs.FRIENDLY_NORMAL -> R.string.friendly_normal
    Prefs.FRIENDLY_MANY -> R.string.friendly_many
    else -> R.string.friendly_few
}
