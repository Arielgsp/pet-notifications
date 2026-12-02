package com.petnotifications.calendar

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.petnotifications.Prefs
import com.petnotifications.R
import com.petnotifications.Repeat
import com.petnotifications.RepeatRule
import com.petnotifications.data.AppDatabase
import com.petnotifications.data.Reminder
import java.util.TimeZone

/**
 * Guarda los recordatorios de la app como eventos en un calendario del teléfono (Pro, opcional).
 * La app no usa internet: escribe en el calendario de Android y la app de Google Calendar lo
 * sincroniza con la cuenta. Los eventos se crean sin avisos propios (MimuPet ya avisa) y la app
 * no los vuelve a avisar como eventos del calendario (ver [Prefs.ownCalendarEventIds]).
 */
object CalendarSave {

    const val EVENT_MINUTES = 15

    fun canWrite(ctx: Context) = listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR).all {
        ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED
    }

    /** Calendarios donde se puede escribir. Primero los de Google y el principal de cada cuenta. */
    fun writableCalendars(ctx: Context): List<DeviceCalendar> {
        if (!canWrite(ctx)) return emptyList()
        val out = mutableListOf<Pair<DeviceCalendar, Int>>()
        runCatching {
            ctx.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                arrayOf(
                    CalendarContract.Calendars._ID,
                    CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
                    CalendarContract.Calendars.ACCOUNT_NAME,
                    CalendarContract.Calendars.CALENDAR_COLOR,
                    CalendarContract.Calendars.ACCOUNT_TYPE,
                    CalendarContract.Calendars.IS_PRIMARY,
                ),
                "${CalendarContract.Calendars.VISIBLE} = 1 AND ${CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL} >= ?",
                arrayOf(CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR.toString()),
                null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val google = c.getString(4) == "com.google"
                    val primary = c.getInt(5) == 1
                    val rank = (if (google) 0 else 2) + (if (primary) 0 else 1)
                    out += DeviceCalendar(c.getLong(0), c.getString(1) ?: ctx.getString(R.string.cal_no_name), c.getString(2) ?: "", c.getInt(3)) to rank
                }
            }
        }
        return out.sortedWith(compareBy({ it.second }, { it.first.account }, { it.first.name })).map { it.first }
    }

    /** El calendario elegido, si sigue disponible; si no, el primero de la lista. */
    fun target(ctx: Context, prefs: Prefs = Prefs(ctx)): Long? {
        val all = writableCalendars(ctx)
        return all.firstOrNull { it.id == prefs.calendarSaveId }?.id ?: all.firstOrNull()?.id
    }

    /**
     * Crea o actualiza el evento de [r]. Sin la función activa o sin permiso no hace nada.
     * Si el evento ya no existe (lo borraron desde Google Calendar), se vuelve a crear.
     */
    fun save(ctx: Context, r: Reminder) {
        val prefs = Prefs(ctx)
        if (r.id == 0L || r.timeMillis <= 0 || !prefs.calendarSaveEnabled || !canWrite(ctx)) return
        runCatching {
            val existing = prefs.savedEventFor(r.id)
            if (existing != null) {
                val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, existing)
                if (ctx.contentResolver.update(uri, values(r, null), null, null) > 0) return
                prefs.forgetSavedEvent(r.id)
            }
            val calendarId = target(ctx, prefs) ?: return
            val uri = ctx.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values(r, calendarId)) ?: return
            prefs.rememberSavedEvent(r.id, ContentUris.parseId(uri))
        }
    }

    /** Borra el evento de un recordatorio borrado. Funciona aunque después se haya apagado la opción. */
    fun delete(ctx: Context, reminderId: Long) {
        val prefs = Prefs(ctx)
        val eventId = prefs.savedEventFor(reminderId) ?: return
        prefs.forgetSavedEvent(reminderId)
        if (!canWrite(ctx)) return
        runCatching {
            ctx.contentResolver.delete(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId), null, null)
        }
    }

    /** Al activar la opción: los recordatorios que todavía tienen que sonar también se guardan. */
    suspend fun saveAllPending(ctx: Context) {
        val prefs = Prefs(ctx)
        AppDatabase.get(ctx).reminders().pending()
            .filter { prefs.savedEventFor(it.id) == null }
            .forEach { save(ctx, it) }
    }

    internal fun values(r: Reminder, calendarId: Long?) = ContentValues().apply {
        calendarId?.let { put(CalendarContract.Events.CALENDAR_ID, it) }
        put(CalendarContract.Events.TITLE, r.title)
        put(CalendarContract.Events.DESCRIPTION, r.note)
        put(CalendarContract.Events.DTSTART, r.timeMillis)
        put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
        put(CalendarContract.Events.HAS_ALARM, 0)
        when (val rule = rrule(RepeatRule.parse(r.repeat))) {
            null -> {
                put(CalendarContract.Events.DTEND, r.timeMillis + EVENT_MINUTES * 60_000L)
                putNull(CalendarContract.Events.RRULE)
                putNull(CalendarContract.Events.DURATION)
            }
            else -> {
                putNull(CalendarContract.Events.DTEND)
                put(CalendarContract.Events.RRULE, rule)
                put(CalendarContract.Events.DURATION, "PT${EVENT_MINUTES}M")
            }
        }
    }

    fun rrule(repeat: Repeat): String? = rrule(RepeatRule.of(repeat))

    fun rrule(rule: RepeatRule): String? = when (rule.kind) {
        Repeat.NONE -> null
        Repeat.DAILY -> "FREQ=DAILY"
        Repeat.WEEKLY -> "FREQ=WEEKLY"
        Repeat.EVERY -> "FREQ=DAILY;INTERVAL=${rule.every}"
        Repeat.DAYS -> if (rule.days.isEmpty()) "FREQ=DAILY"
        else "FREQ=WEEKLY;BYDAY=" + rule.days.sorted().joinToString(",") { it.name.take(2) }
        Repeat.MONTHLY -> when {
            rule.monthDay == RepeatRule.LAST -> "FREQ=MONTHLY;BYMONTHDAY=-1"
            // Día 29, 30 o 31: en los meses más cortos, el último día (como en la app).
            rule.monthDay > 28 -> "FREQ=MONTHLY;BYMONTHDAY=" + (28..rule.monthDay).joinToString(",") + ";BYSETPOS=-1"
            else -> "FREQ=MONTHLY;BYMONTHDAY=${rule.monthDay}"
        }
    }
}
