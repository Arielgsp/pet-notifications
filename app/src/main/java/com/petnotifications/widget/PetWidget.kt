package com.petnotifications.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.petnotifications.MainActivity
import com.petnotifications.Outfit
import com.petnotifications.PetView
import com.petnotifications.Prefs
import com.petnotifications.R
import com.petnotifications.RepeatRule
import com.petnotifications.alerts.AlertNotifier
import com.petnotifications.alerts.AlertScheduler
import com.petnotifications.alerts.Insist
import com.petnotifications.alerts.toAlert
import com.petnotifications.calendar.CalendarSource
import com.petnotifications.data.AppDatabase
import com.petnotifications.data.nextOccurrence
import com.petnotifications.overlay.PET_ASPECT
import com.petnotifications.overlay.PetAlert
import com.petnotifications.overlay.PetModel
import com.petnotifications.overlay.PetOverlayService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt

/**
 * Widget de la pantalla de inicio (Pro, pedido de Cowork 20/11). En 2×2: la mascota y el próximo aviso;
 * estirado a 4×2 (o más ancho) suma "Listo" para el próximo y los dos siguientes. "Listo" cuenta igual
 * que el del papelito (corazones incluidos). Sin Pro muestra la mascota y la invitación; tocarlo abre Pro.
 */
class PetWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = async(context) { updateAll(it) }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle) =
        async(context) { updateAll(it) }

    override fun onEnabled(context: Context) {
        Prefs(context).sp.edit().putBoolean(KEY_USED, true).apply()
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_DONE) {
            val key = intent.getStringExtra(EXTRA_KEY) ?: return
            async(context) { done(it, key) }
            return
        }
        super.onReceive(context, intent)
    }

    private fun async(context: Context, work: suspend (Context) -> Unit) {
        val ctx = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                work(ctx)
            } finally {
                pending.finish()
            }
        }
    }

    /** Un aviso que se ve en el widget. */
    private data class Item(val key: String, val at: Long, val title: String, val alert: PetAlert)

    companion object {
        const val ACTION_DONE = "com.petnotifications.widget.DONE"
        private const val EXTRA_KEY = "key"
        /** Agregó el widget alguna vez (para el cierre de la prueba de Pro). */
        const val KEY_USED = "widget_used"
        const val EXTRA_SHOW_PRO = "show_pro"
        private const val WIDE_DP = 220
        private const val PET_PX = 260
        private const val DAYS_AHEAD = 7L

        private val main = Handler(Looper.getMainLooper())

        /** Vuelve a dibujar los widgets un instante después (varios cambios seguidos se juntan en uno). */
        fun refresh(ctx: Context) {
            val app = ctx.applicationContext
            if (ids(app).isEmpty()) return
            main.removeCallbacksAndMessages(TOKEN)
            main.postAtTime({ CoroutineScope(Dispatchers.IO).launch { updateAll(app) } }, TOKEN, android.os.SystemClock.uptimeMillis() + 400)
        }

        private val TOKEN = Any()

        private fun ids(ctx: Context): IntArray =
            AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, PetWidget::class.java))

        suspend fun updateAll(ctx: Context) {
            val ids = ids(ctx)
            if (ids.isEmpty()) return
            val prefs = Prefs(ctx)
            val manager = AppWidgetManager.getInstance(ctx)
            val pro = prefs.isPro
            val items = if (pro) runCatching { upcoming(ctx, prefs) }.getOrDefault(emptyList()) else emptyList()
            val pet = runCatching { petBitmap(ctx, prefs) }.getOrNull()
            ids.forEach { id ->
                val width = manager.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
                val wide = width >= WIDE_DP
                manager.updateAppWidget(id, views(ctx, pro, items, pet, wide))
            }
        }

        private fun views(ctx: Context, pro: Boolean, items: List<Item>, pet: Bitmap?, wide: Boolean): RemoteViews {
            val v = RemoteViews(ctx.packageName, if (wide) R.layout.widget_pet_wide else R.layout.widget_pet)
            if (pet != null) v.setImageViewBitmap(R.id.widget_pet, pet)
            val open = Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            if (!pro) open.putExtra(EXTRA_SHOW_PRO, true)
            v.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(ctx, if (pro) 0 else 1, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            val next = items.firstOrNull()
            when {
                !pro -> {
                    v.setViewVisibility(R.id.widget_when, View.GONE)
                    v.setTextViewText(R.id.widget_title, ctx.getString(R.string.widget_locked))
                }
                next == null -> {
                    v.setViewVisibility(R.id.widget_when, View.GONE)
                    v.setTextViewText(R.id.widget_title, ctx.getString(R.string.widget_empty))
                }
                else -> {
                    v.setViewVisibility(R.id.widget_when, View.VISIBLE)
                    v.setTextViewText(R.id.widget_when, whenText(ctx, next.at))
                    v.setTextViewText(R.id.widget_title, next.title)
                }
            }
            if (wide) {
                v.setViewVisibility(R.id.widget_done, if (pro && next != null) View.VISIBLE else View.GONE)
                // Desde la app: el inicio del teléfono resolvería el texto en su idioma, no en el de la app.
                v.setTextViewText(R.id.widget_done, ctx.getString(R.string.done_button))
                if (next != null) {
                    val done = Intent(ctx, PetWidget::class.java).setAction(ACTION_DONE).putExtra(EXTRA_KEY, next.key)
                    v.setOnClickPendingIntent(
                        R.id.widget_done,
                        PendingIntent.getBroadcast(ctx, 2, done, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
                    )
                    v.setContentDescription(R.id.widget_done, ctx.getString(R.string.day_mark_done, next.title))
                }
                listOf(R.id.widget_more1, R.id.widget_more2).forEachIndexed { i, res ->
                    val it = items.getOrNull(i + 1)
                    v.setViewVisibility(res, if (pro && it != null) View.VISIBLE else View.GONE)
                    if (it != null) v.setTextViewText(res, "${whenText(ctx, it.at)}  ${it.title}")
                }
            }
            return v
        }

        private fun whenText(ctx: Context, at: Long): String {
            val zone = ZoneId.systemDefault()
            val t = Instant.ofEpochMilli(at).atZone(zone)
            val hour = t.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
            val today = LocalDate.now(zone)
            val locale = ctx.resources.configuration.locales[0]
            return when (t.toLocalDate()) {
                today -> hour
                today.plusDays(1) -> ctx.getString(R.string.tomorrow) + " · " + hour
                else -> t.format(DateTimeFormatter.ofPattern("EEE d", locale)).replace(".", "")
                    .replaceFirstChar { it.titlecase(locale) } + " · " + hour
            }
        }

        /** Los próximos avisos: recordatorios y, si están activados, eventos del calendario. Sin los ya marcados "Listo". */
        private suspend fun upcoming(ctx: Context, prefs: Prefs): List<Item> {
            val now = System.currentTimeMillis()
            val db = AppDatabase.get(ctx)
            val done = db.completions().all().map { Insist.baseKey(it.alertKey) }.toSet()
            val mine = db.reminders().pending().filter { it.timeMillis >= now - 60_000 }.map { r ->
                val alert = r.toAlert(ctx, now)
                Item(alert.key, r.timeMillis, r.title, alert)
            }
            val events = if (prefs.calendarEnabled && CalendarSource.hasPermission(ctx)) {
                CalendarSource.alertsBetween(ctx, now - 60_000, now + DAYS_AHEAD * Prefs.DAY_MS, 0, prefs.calendarIds, now)
                    .map { Item(it.key, it.eventBegin ?: now, it.title, it) }
            } else emptyList()
            return (mine + events).filter { it.key !in done }.sortedBy { it.at }.take(3)
        }

        /** "Listo" en el widget: igual que en la línea del día. Si todavía no sonó, ya no suena. */
        private suspend fun done(ctx: Context, key: String) {
            val prefs = Prefs(ctx)
            if (!prefs.isPro) return
            val item = upcoming(ctx, prefs).firstOrNull { it.key == key } ?: return updateAll(ctx)
            val alert = item.alert
            AlertNotifier.cancel(ctx, alert)
            if (PetOverlayService.running) PetOverlayService.dismiss(ctx, alert.key)
            val gained = Insist.done(ctx, alert)
            alert.reminderId?.let { AppDatabase.get(ctx).reminders().get(it) }?.let { r ->
                val rule = RepeatRule.parse(r.repeat)
                val next = if (!rule.repeats) r.copy(fired = true) else r.copy(timeMillis = nextOccurrence(r.timeMillis, rule, r.timeMillis))
                AppDatabase.get(ctx).reminders().update(next)
                AlertScheduler.schedule(ctx, next)
            }
            if (gained && PetOverlayService.canShowAlert(ctx)) PetOverlayService.plusOne(ctx)
            updateAll(ctx)
        }

        /** La mascota elegida con su pelaje y lo que tiene puesto, contenta. */
        private fun petBitmap(ctx: Context, prefs: Prefs): Bitmap {
            val pet = prefs.pet
            val outfit = Outfit.current(ctx)
            val w = PET_PX
            val h = (w / PET_ASPECT).roundToInt()
            val img = ImageBitmap(w, h)
            CanvasDrawScope().draw(Density(ctx.resources.displayMetrics.density), LayoutDirection.Ltr, Canvas(img), Size(w.toFloat(), h.toFloat())) {
                PetModel.drawOutfitBehind(this, pet, PetView.HAPPY, outfit)
                PetModel.drawView(this, pet, PetView.HAPPY, prefs.coat(pet), outfit)
                PetModel.drawOutfitFront(this, pet, PetView.HAPPY, outfit, false)
            }
            return img.asAndroidBitmap()
        }
    }
}
