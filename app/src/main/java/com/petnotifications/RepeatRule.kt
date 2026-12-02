package com.petnotifications

import android.content.Context
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit

/**
 * Cómo se repite un recordatorio. Se guarda en la columna de texto `repeat` (sin cambiar la base):
 * "NONE", "DAILY", "WEEKLY" como siempre, y las repeticiones avanzadas de Pro (pedido de Cowork,
 * 20/11) con su dato después de los dos puntos:
 * - "DAYS:1,3,5": días sueltos de la semana (1 = lunes … 7 = domingo);
 * - "EVERY:3": cada 3 días;
 * - "MONTHLY:15": todos los meses el día 15 (si el mes es más corto, el último día);
 * - "MONTHLY:L": todos los meses el último día.
 */
data class RepeatRule(
    val kind: Repeat,
    val days: Set<DayOfWeek> = emptySet(),
    val every: Int = 2,
    /** Día del mes (1–31) o [LAST]. */
    val monthDay: Int = 1,
) {
    fun encode(): String = when (kind) {
        Repeat.DAYS -> "DAYS:" + days.sorted().joinToString(",") { it.value.toString() }
        Repeat.EVERY -> "EVERY:$every"
        Repeat.MONTHLY -> "MONTHLY:" + if (monthDay == LAST) "L" else monthDay.toString()
        else -> kind.name
    }

    val repeats get() = kind != Repeat.NONE

    private fun dayFor(ym: YearMonth) = if (monthDay == LAST) ym.lengthOfMonth() else minOf(monthDay, ym.lengthOfMonth())

    /** Si el día [d] es uno de los que le tocan (sin mirar desde cuándo). */
    fun matches(d: LocalDate): Boolean = when (kind) {
        Repeat.DAYS -> days.isEmpty() || d.dayOfWeek in days
        Repeat.MONTHLY -> d.dayOfMonth == dayFor(YearMonth.from(d))
        else -> true
    }

    /** La vez siguiente a [t] (misma hora). */
    fun next(t: ZonedDateTime): ZonedDateTime = when (kind) {
        Repeat.NONE -> t
        Repeat.DAILY -> t.plusDays(1)
        Repeat.WEEKLY -> t.plusWeeks(1)
        Repeat.EVERY -> t.plusDays(every.coerceAtLeast(1).toLong())
        Repeat.DAYS -> {
            var n = t.plusDays(1)
            while (!matches(n.toLocalDate())) n = n.plusDays(1)
            n
        }
        Repeat.MONTHLY -> {
            val m = t.plusMonths(1)
            m.withDayOfMonth(dayFor(YearMonth.from(m)))
        }
    }

    /** La primera vez desde [t] inclusive: un recordatorio de "lun, mié y vie" creado un martes arranca el miércoles. */
    fun first(t: ZonedDateTime): ZonedDateTime = when (kind) {
        Repeat.MONTHLY -> {
            val here = t.withDayOfMonth(dayFor(YearMonth.from(t)))
            if (here.isBefore(t)) next(here) else here
        }
        else -> if (matches(t.toLocalDate())) t else next(t)
    }

    /** Si le toca sonar el día [day], contando desde su próxima vez [from]. */
    fun occursOn(day: LocalDate, from: LocalDate): Boolean = when (kind) {
        Repeat.NONE -> day == from
        Repeat.WEEKLY -> !day.isBefore(from) && day.dayOfWeek == from.dayOfWeek
        Repeat.EVERY -> !day.isBefore(from) && ChronoUnit.DAYS.between(from, day) % every.coerceAtLeast(1) == 0L
        else -> !day.isBefore(from) && matches(day)
    }

    /** Un diario o algo que suena todos los días: no tiene sentido ofrecer "Mañana". */
    val everyDay get() = kind == Repeat.DAILY || (kind == Repeat.DAYS && days.size == 7)

    /** "Todos los días", "Lun, mié, vie", "Cada 3 días", "Todos los meses, el día 15"… */
    fun label(ctx: Context): String = when (kind) {
        Repeat.DAYS -> {
            val locale = ctx.resources.configuration.locales[0]
            if (days.size == 7) ctx.getString(R.string.repeat_daily)
            else days.sorted().joinToString(", ") { it.getDisplayName(TextStyle.SHORT, locale).trimEnd('.') }
                .replaceFirstChar { it.titlecase(locale) }
        }
        Repeat.EVERY -> ctx.getString(R.string.repeat_every_n, every)
        Repeat.MONTHLY -> if (monthDay == LAST) ctx.getString(R.string.repeat_monthly_last) else ctx.getString(R.string.repeat_monthly_day, monthDay)
        else -> ctx.getString(kind.labelRes)
    }

    companion object {
        const val LAST = 0
        const val EVERY_MAX = 60

        fun of(kind: Repeat) = RepeatRule(kind)

        fun parse(s: String?): RepeatRule {
            val kind = Repeat.from(s)
            val arg = s?.substringAfter(':', "").orEmpty()
            return when (kind) {
                Repeat.DAYS -> RepeatRule(kind, days = arg.split(',').mapNotNull { it.trim().toIntOrNull()?.takeIf { n -> n in 1..7 }?.let(DayOfWeek::of) }.toSet())
                Repeat.EVERY -> RepeatRule(kind, every = arg.toIntOrNull()?.coerceIn(1, EVERY_MAX) ?: 2)
                Repeat.MONTHLY -> RepeatRule(kind, monthDay = if (arg == "L") LAST else arg.toIntOrNull()?.coerceIn(1, 31) ?: 1)
                else -> RepeatRule(kind)
            }
        }
    }
}
