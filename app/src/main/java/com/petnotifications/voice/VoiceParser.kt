package com.petnotifications.voice

import java.text.Normalizer
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters

/** Lo que se entendió de una frase dictada: el título y, si dijo cuándo, el día y la hora. */
data class VoiceParsed(val title: String, val at: LocalDateTime?)

/**
 * Saca el "cuándo" de un recordatorio dictado, en español o en inglés (pedido de Cowork, 02/12). Sin nada
 * de Android, para probarlo con pruebas unitarias. Si no entiende el cuándo, queda todo como título.
 */
object VoiceParser {

    fun parse(text: String, now: LocalDateTime, spanish: Boolean): VoiceParsed {
        val clean = text.trim().replace(Regex("\\s+"), " ")
        val p = Phrase(clean)
        val at = if (spanish) Es.find(p, now) else En.find(p, now)
        val title = if (at == null) clean else p.rest()
        return VoiceParsed(tidy(title, if (spanish) Es.LEAD else En.LEAD, if (spanish) Es.TAIL else En.TAIL, at != null), at)
    }

    /** La frase en minúsculas y sin tildes (mismo largo que la original); lo ya entendido se tapa. */
    private class Phrase(private val original: String) {
        private val plain = StringBuilder(flat(original))
        private val used = BooleanArray(original.length)

        fun find(re: Regex): MatchResult? = re.find(plain.toString())

        fun take(re: Regex): MatchResult? = find(re)?.also { use(it.range) }

        fun use(range: IntRange) = range.forEach {
            used[it] = true
            plain.setCharAt(it, '|')
        }

        fun rest() = buildString { original.forEachIndexed { i, ch -> append(if (used[i]) ' ' else ch) } }
            .replace(Regex("\\s+"), " ").trim()
    }

    private fun flat(s: String) = buildString {
        s.forEach { ch -> append(Normalizer.normalize(ch.toString(), Normalizer.Form.NFD).first().lowercaseChar()) }
    }

    private fun String.trimEdges() = trim(' ', ',', '.', ';', ':')

    private fun tidy(title: String, lead: Regex, tail: Regex, dated: Boolean): String {
        var t = title.trimEdges()
        while (true) {
            val m = lead.find(flat(t)) ?: break
            if (m.range.last + 1 >= t.length) break
            t = t.substring(m.range.last + 1).trimEdges()
        }
        if (dated) while (true) {
            val m = tail.find(flat(t)) ?: break
            t = t.substring(0, m.range.first).trimEdges()
        }
        return t.replaceFirstChar { it.uppercase() }
    }

    /** Franja del día: aclara si "a las 9" es de la mañana o de la noche; dicha sola, vale su [hour]. */
    private enum class Part(val hour: Int) { MORNING(9), AFTERNOON(16), NIGHT(21), DAWN(5) }

    /** Una hora dicha: [exact] si no hay duda entre la mañana y la tarde. */
    private class Clock(val h: Int, val m: Int, val exact: Boolean)

    private fun clock(h: Int, m: Int, part: Part?, zeroLed: Boolean): Clock? {
        if (h !in 0..24 || m !in 0..59) return null
        if (h == 24) return Clock(0, m, true)
        if (h > 12 || h == 0 || zeroLed) return Clock(h, m, true)
        return when (part) {
            null -> Clock(h, m, false)
            Part.MORNING, Part.DAWN -> Clock(h % 12, m, true)
            Part.AFTERNOON -> Clock(h % 12 + 12, m, true)
            // "Las 12 de la noche" es la medianoche; "la 1 de la noche", la madrugada.
            Part.NIGHT -> Clock(if (h == 12) 0 else if (h < 5) h else h + 12, m, true)
        }
    }

    private fun resolve(day: LocalDate?, c: Clock?, part: Part?, now: LocalDateTime, midnight: Boolean): LocalDateTime? {
        val today = now.toLocalDate()
        if (c == null) {
            if (part != null) {
                val at = (day ?: today).atTime(part.hour, 0)
                return if (at > now) at else if (day == null) at.plusDays(1) else null
            }
            // Un día sin hora: a las 9:00. "Hoy" cuando ya pasaron las 9 no dice cuándo.
            return day?.atTime(9, 0)?.takeIf { it > now }
        }
        val time = LocalTime.of(c.h, c.m)
        if (c.exact) {
            if (day == null) return today.atTime(time).let { if (it > now) it else it.plusDays(1) }
            // "Hoy a la medianoche" es la que viene.
            return day.atTime(time).let { if (midnight && day == today) it.plusDays(1) else it }
        }
        val am = LocalTime.of(c.h % 12, c.m)
        val pm = am.plusHours(12)
        // Otro día: de 12 a 6 se entiende de la tarde (nadie pide las 3 de la madrugada); de 7 a 11, de la mañana.
        if (day != null && day != today) return day.atTime(if (c.h in 7..11) am else pm)
        // Hoy o sin día: la próxima de las dos que todavía no pasó.
        return listOf(today.atTime(am), today.atTime(pm)).firstOrNull { it > now }
            ?: if (day == null) today.plusDays(1).atTime(am) else today.atTime(pm)
    }

    private fun weekday(target: DayOfWeek, now: LocalDateTime) = now.toLocalDate().with(TemporalAdjusters.next(target))

    /** El próximo día [d] del mes (o del [month] dicho), de hoy en adelante. */
    private fun date(d: Int, month: Int?, now: LocalDateTime, year: Int? = null): LocalDate? {
        val today = now.toLocalDate()
        if (d !in 1..31) return null
        if (month != null) {
            return (if (year != null) listOf(year) else (today.year..today.year + 8).toList())
                .firstNotNullOfOrNull { y -> runCatching { LocalDate.of(y, month, d) }.getOrNull()?.takeIf { it >= today } }
        }
        var first = today.withDayOfMonth(1)
        repeat(13) {
            if (d <= first.lengthOfMonth()) first.withDayOfMonth(d).let { if (it > today) return it }
            first = first.plusMonths(1)
        }
        return null
    }

    private fun after(now: LocalDateTime, minutes: Long) = now.plusMinutes(minutes).plusSeconds(30).withSecond(0).withNano(0)

    // ---------------------------------------------------------------- español

    private object Es {
        private val UNITS = listOf("cero", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve")
        private val WORDS: Map<String, Int> = buildMap {
            UNITS.forEachIndexed { i, w -> put(w, i) }
            put("un", 1)
            put("una", 1)
            listOf("diez", "once", "doce", "trece", "catorce", "quince", "dieciseis", "diecisiete", "dieciocho", "diecinueve", "veinte")
                .forEachIndexed { i, w -> put(w, 10 + i) }
            listOf("veintiuno", "veintidos", "veintitres", "veinticuatro", "veinticinco", "veintiseis", "veintisiete", "veintiocho", "veintinueve")
                .forEachIndexed { i, w -> put(w, 21 + i) }
            put("veintiun", 21)
            put("veintiuna", 21)
            listOf("treinta" to 30, "cuarenta" to 40, "cincuenta" to 50).forEach { (w, n) ->
                put(w, n)
                UNITS.forEachIndexed { i, unit -> if (i > 0) put("$w y $unit", n + i) }
            }
            put("sesenta", 60)
            put("noventa", 90)
        }
        private fun oneOf(words: Collection<String>) = words.sortedByDescending { it.length }.joinToString("|")
        private val NUM = "(?:\\d{1,3}|" + oneOf(WORDS.keys) + ")"
        private fun n(s: String) = s.toIntOrNull() ?: WORDS.getValue(s)

        private const val IN = "\\b(?:dentro de|en|de aca a|de aqui a)"
        private val IN_FIXED = listOf(
            Regex("$IN media hora\\b") to 30L,
            Regex("$IN (?:tres cuartos|3 cuartos) de hora\\b") to 45L,
            Regex("$IN un cuarto de hora\\b") to 15L,
        )
        private val IN_HOURS = Regex("$IN ($NUM) ?(?:horas?|hs|h)\\b(?: y (media|cuarto|$NUM(?= ?min))(?: ?min(?:utos?)?\\b)?)?")
        private val IN_MIN = Regex("$IN ($NUM) ?min(?:utos?)?\\b")
        private val IN_DAYS = Regex("$IN ($NUM) (dias?|semanas?)\\b")

        private const val PART_WORDS = "manana|tarde|noche|madrugada"
        private const val AMPM = "(?:[ap]\\. ?m\\b\\.?|[ap]m\\b)"
        private const val SUFFIX = "(?: ?(?:hs|horas|h)\\b\\.?)?(?: en punto)?(?:,? ?(?:(?:de|por|en|a) la ($PART_WORDS)\\b|(del mediodia)\\b|($AMPM)))?"
        private val MIN = "(?:[:.](\\d{2})(?!\\d)| y (media|cuarto|$NUM)\\b| menos (cuarto|$NUM)\\b)?"
        private val AT = Regex("\\b(?:(?:para|tipo|desde|sobre) (?:a )?|a )las? ($NUM)\\b$MIN$SUFFIX")
        /** Sin "a las": solo si lo que sigue deja claro que es una hora. */
        private val BARE = Regex("\\b($NUM)(?:[:.](\\d{2}))?(?: ?(?:hs|horas)\\b\\.?)? ?(?:de la ($PART_WORDS)\\b|($AMPM))")
        private val COLON = Regex("\\b(\\d{1,2}):(\\d{2})\\b(?: ?(?:hs|horas)\\b)?")
        private val NOON = Regex("\\b(?:(?:para|a) )?(?:al|el) mediodia\\b")
        private val MIDNIGHT = Regex("\\ba (?:la )?medianoche\\b")
        private val PART = Regex("\\b(?:(?:a|por|en|para) la|esta) ($PART_WORDS)\\b")

        private val DAYS = mapOf(
            "lunes" to DayOfWeek.MONDAY, "martes" to DayOfWeek.TUESDAY, "miercoles" to DayOfWeek.WEDNESDAY, "jueves" to DayOfWeek.THURSDAY,
            "viernes" to DayOfWeek.FRIDAY, "sabado" to DayOfWeek.SATURDAY, "domingo" to DayOfWeek.SUNDAY,
        )
        private val MONTHS = listOf("enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto", "septiembre", "octubre", "noviembre", "diciembre")
        private val MONTH = (MONTHS + "setiembre").joinToString("|")
        private val AFTER_TOMORROW = Regex("\\b(?:para )?pasado manana\\b")
        private val TOMORROW = Regex("(?<!\\bla )(?<!\\besta )(?<!\\bcada )\\b(?:para )?(?<!\\bla )(?<!\\besta )manana\\b")
        private val TODAY = Regex("\\b(?:para )?hoy\\b(?! en dia)")
        /** Sin "todos los", "cada" ni "los": eso es una repetición y queda en el título. */
        private val WEEKDAY = Regex("(?:\\b(?:para )?(?:el|este|del)(?: proximo)? )?(?<!\\blos )(?<!\\bcada )\\b(${DAYS.keys.joinToString("|")})\\b(?: que viene| proximo)?")
        private val DATE_MONTH = Regex("\\b(?:para )?(?:el )?(?:dia )?(primero|$NUM) de ($MONTH)\\b(?: del? (?:ano )?(20\\d\\d))?")
        private val DATE = Regex("\\b(?:para )?el (?:dia )?(primero|\\d{1,2}|${oneOf(WORDS.filterValues { it in 2..31 }.keys)})\\b(?! ?(?:%|por ciento|de la|y |[:.]\\d))")

        val LEAD = Regex("^(?:por favor|mimu|recordame|recuerdame|acordame|haceme acordar|hazme acordar|avisame|anotame|(?:necesito|quiero) que me recuerdes|que tengo que|tengo que|que hay que|que debo|de que|que|de)\\b[ ,]+")
        val TAIL = Regex("(?:^|[ ,])(?:para|el|a|de|y|en|que)$")

        private fun part(s: String?) = when (s) {
            "manana" -> Part.MORNING
            "tarde" -> Part.AFTERNOON
            "noche" -> Part.NIGHT
            "madrugada" -> Part.DAWN
            else -> null
        }

        private fun ampm(s: String) = if (s.startsWith("a")) Part.MORNING else Part.AFTERNOON

        fun find(p: Phrase, now: LocalDateTime): LocalDateTime? {
            IN_FIXED.forEach { (re, min) -> if (p.take(re) != null) return after(now, min) }
            p.take(IN_HOURS)?.let { m ->
                val extra = when (val e = m.groupValues[2]) {
                    "" -> 0
                    "media" -> 30
                    "cuarto" -> 15
                    else -> n(e)
                }
                return after(now, n(m.groupValues[1]) * 60L + extra)
            }
            p.take(IN_MIN)?.let { return after(now, n(it.groupValues[1]).toLong()) }

            var part: Part? = null
            var midnight = false
            var c: Clock? = null
            val at = p.find(AT)
            if (at != null) {
                val (hs, colon, plus, minus, partWord, noon, ap) = at.destructured
                var h = n(hs)
                var m = when {
                    colon.isNotEmpty() -> colon.toInt()
                    plus == "media" -> 30
                    plus == "cuarto" -> 15
                    plus.isNotEmpty() -> n(plus)
                    else -> 0
                }
                if (minus.isNotEmpty()) {
                    m = 60 - if (minus == "cuarto") 15 else n(minus)
                    h = if (h <= 1) 12 else h - 1
                }
                part = when {
                    partWord.isNotEmpty() -> part(partWord)
                    noon.isNotEmpty() -> Part.AFTERNOON
                    ap.isNotEmpty() -> ampm(ap)
                    else -> null
                }
                c = clock(h, m, part, hs.length == 2 && hs[0] == '0')
                if (c != null) {
                    p.use(at.range)
                    // "A la tarde" o "a la mañana", dicho aparte, también aclara la hora.
                    if (part == null && !c.exact) {
                        val w = p.take(PART)
                        if (w != null) {
                            part = part(w.groupValues[1])
                            c = clock(h, m, part, false)
                        }
                    }
                    midnight = h == 12 && part == Part.NIGHT
                }
            }
            if (c == null) {
                val m = p.find(BARE)
                if (m != null) {
                    val (hs, colon, partWord, ap) = m.destructured
                    part = if (partWord.isNotEmpty()) part(partWord) else ampm(ap)
                    c = clock(n(hs), colon.toIntOrNull() ?: 0, part, false)
                    if (c != null) p.use(m.range)
                }
            }
            if (c == null) {
                val m = p.find(COLON)
                if (m != null) {
                    c = clock(m.groupValues[1].toInt(), m.groupValues[2].toInt(), null, m.groupValues[1].startsWith("0"))
                    if (c != null) p.use(m.range)
                }
            }
            if (c == null && p.take(NOON) != null) c = Clock(12, 0, true)
            if (c == null && p.take(MIDNIGHT) != null) {
                c = Clock(0, 0, true)
                midnight = true
            }
            if (c == null) part = part(p.take(PART)?.groupValues?.get(1))
            return resolve(day(p, now), c, part, now, midnight)
        }

        private fun day(p: Phrase, now: LocalDateTime): LocalDate? {
            val today = now.toLocalDate()
            if (p.take(AFTER_TOMORROW) != null) return today.plusDays(2)
            if (p.take(TOMORROW) != null) return today.plusDays(1)
            if (p.take(TODAY) != null) return today
            p.find(DATE_MONTH)?.let { m ->
                val (d, mo, y) = m.destructured
                val month = if (mo == "setiembre") 9 else MONTHS.indexOf(mo) + 1
                date(if (d == "primero") 1 else n(d), month, now, y.toIntOrNull())?.let {
                    // "El martes 15 de diciembre": el día de la semana sobra.
                    p.use(m.range)
                    p.take(WEEKDAY)
                    return it
                }
            }
            p.take(IN_DAYS)?.let { m -> return today.plusDays(n(m.groupValues[1]).toLong() * if (m.groupValues[2].startsWith("s")) 7 else 1) }
            val week = p.take(WEEKDAY)
            p.find(DATE)?.let { m ->
                val d = m.groupValues[1]
                date(if (d == "primero") 1 else n(d), null, now)?.let {
                    p.use(m.range)
                    return it
                }
            }
            return week?.let { weekday(DAYS.getValue(it.groupValues[1]), now) }
        }
    }

    // ---------------------------------------------------------------- inglés

    private object En {
        private val UNITS = listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine")
        private val WORDS: Map<String, Int> = buildMap {
            UNITS.forEachIndexed { i, w -> put(w, i) }
            put("a", 1)
            put("an", 1)
            listOf("ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen")
                .forEachIndexed { i, w -> put(w, 10 + i) }
            listOf("twenty" to 20, "thirty" to 30, "forty" to 40, "fifty" to 50).forEach { (w, n) ->
                put(w, n)
                UNITS.forEachIndexed { i, unit ->
                    if (i > 0) {
                        put("$w $unit", n + i)
                        put("$w-$unit", n + i)
                    }
                }
            }
            put("sixty", 60)
            put("ninety", 90)
        }
        private fun oneOf(words: Collection<String>) = words.sortedByDescending { it.length }.joinToString("|")
        private val NUM = "(?:\\d{1,3}|" + oneOf(WORDS.keys) + ")"
        /** Horas: sin "a" ni "an" ("at a party" no es la 1). */
        private val HOUR = "(?:\\d{1,2}|" + oneOf(WORDS.filter { it.value in 1..12 && it.key.length > 2 }.keys) + ")"
        private fun n(s: String) = s.toIntOrNull() ?: WORDS.getValue(s)

        private val IN_HALF = Regex("\\bin (?:half an hour|a half hour)\\b")
        private val IN_HOURS = Regex("\\bin ($NUM) ?(?:hours?|hrs?)\\b(?: and (a half|$NUM(?= ?min))(?: ?min(?:utes?)?\\b)?)?")
        private val IN_MIN = Regex("\\bin ($NUM) ?min(?:ute)?s?\\b")
        private val IN_DAYS = Regex("\\bin ($NUM) (days?|weeks?)\\b")
        private const val PART_WORDS = "morning|afternoon|evening|night"
        private const val AMPM = "(?:[ap]\\. ?m\\b\\.?|[ap]m\\b)"
        private const val SUFFIX = "(?: ?o[’' ]?clock\\b)?(?:,? ?(?:(?:in the|at|this) ($PART_WORDS)\\b|($AMPM)))?"
        private val HALF = Regex("\\b(?:at )?(half past|(?:a )?quarter past|(?:a )?quarter to) ($HOUR)\\b$SUFFIX")
        private val AT = Regex("\\b(?:at|by|around) ($HOUR)(?:(?=[ap]m)|\\b)(?:[:.](\\d{2})| (thirty|fifteen|forty[- ]five)\\b)?$SUFFIX")
        private val BARE = Regex("\\b(\\d{1,2})(?:[:.](\\d{2}))? ?($AMPM)")
        private val COLON = Regex("\\b(\\d{1,2}):(\\d{2})\\b")
        private val NOON = Regex("\\b(?:at )?(?:noon|midday)\\b")
        private val MIDNIGHT = Regex("\\b(?:at )?midnight\\b")
        private val PART = Regex("\\b(?:in the|at|this) ($PART_WORDS)\\b|\\b(tonight)\\b|(?<=\\btomorrow )($PART_WORDS)\\b")
        private val DAYS = DayOfWeek.entries.associateBy { it.name.lowercase() }
        private val MONTHS = java.time.Month.entries.map { it.name.lowercase() }
        private val MONTH = MONTHS.joinToString("|")
        private const val ORD = "(?:\\d{1,2}(?:st|nd|rd|th)?|first)"
        private val AFTER_TOMORROW = Regex("\\b(?:the )?day after tomorrow\\b")
        private val TOMORROW = Regex("\\b(?:for )?tomorrow\\b")
        private val TODAY = Regex("\\b(?:for )?today\\b")
        private val WEEKDAY = Regex("(?:\\b(?:on|next|this|for) )*(?<!\\bevery )\\b(${DAYS.keys.joinToString("|")})\\b")
        private val MONTH_DAY = Regex("\\b(?:on |for )?($MONTH) (?:the )?($ORD)\\b(?:,? (20\\d\\d))?")
        private val DAY_MONTH = Regex("\\b(?:on |for )?(?:the )?($ORD) of ($MONTH)\\b(?:,? (20\\d\\d))?")
        private val DATE = Regex("\\b(?:on |for )?the (\\d{1,2}(?:st|nd|rd|th)|first)\\b")

        val LEAD = Regex("^(?:please|hey|mimu|remind me|that i have to|that i need to|i have to|i need to|to|that|about)\\b[ ,]+")
        val TAIL = Regex("(?:^|[ ,])(?:for|on|at|to|and|in|by)$")

        private fun ord(s: String) = if (s == "first") 1 else s.filter { it.isDigit() }.toInt()

        private fun part(word: String, ap: String): Part? = when {
            word == "morning" || ap.startsWith("a") -> Part.MORNING
            word == "afternoon" || ap.startsWith("p") -> Part.AFTERNOON
            word.isNotEmpty() -> Part.NIGHT
            else -> null
        }

        private fun partOf(w: MatchResult) = part(w.groupValues[1].ifEmpty { w.groupValues[3] }.ifEmpty { "night" }, "")

        fun find(p: Phrase, now: LocalDateTime): LocalDateTime? {
            if (p.take(IN_HALF) != null) return after(now, 30)
            p.take(IN_HOURS)?.let { m ->
                val extra = when (val e = m.groupValues[2]) {
                    "" -> 0
                    "a half" -> 30
                    else -> n(e)
                }
                return after(now, n(m.groupValues[1]) * 60L + extra)
            }
            p.take(IN_MIN)?.let { return after(now, n(it.groupValues[1]).toLong()) }

            var part: Part? = null
            var midnight = false
            var c: Clock? = null
            fun said(h: Int, m: Int, said: Part?, zero: Boolean, range: IntRange) {
                part = said
                var k = clock(h, m, said, zero) ?: return
                p.use(range)
                if (said == null && !k.exact) p.take(PART)?.let { w ->
                    part = partOf(w)
                    k = clock(h, m, part, false) ?: k
                }
                c = k
                midnight = h == 12 && part == Part.NIGHT
            }
            p.find(HALF)?.let { m ->
                val (kind, hs, word, ap) = m.destructured
                val h = n(hs)
                if (kind.endsWith("to")) said(if (h <= 1) 12 else h - 1, 45, part(word, ap), false, m.range)
                else said(h, if (kind.startsWith("half")) 30 else 15, part(word, ap), false, m.range)
            }
            if (c == null) p.find(AT)?.let { m ->
                val (hs, colon, words, word, ap) = m.destructured
                val min = colon.ifEmpty { words }.let { if (it.isEmpty()) 0 else n(it) }
                said(n(hs), min, part(word, ap), hs.length == 2 && hs[0] == '0', m.range)
            }
            if (c == null) p.find(BARE)?.let { m ->
                said(m.groupValues[1].toInt(), m.groupValues[2].toIntOrNull() ?: 0, part("", m.groupValues[3]), false, m.range)
            }
            if (c == null) p.find(COLON)?.let { m ->
                said(m.groupValues[1].toInt(), m.groupValues[2].toInt(), null, m.groupValues[1].startsWith("0"), m.range)
            }
            if (c == null && p.take(NOON) != null) c = Clock(12, 0, true)
            if (c == null && p.take(MIDNIGHT) != null) {
                c = Clock(0, 0, true)
                midnight = true
            }
            if (c == null) part = p.take(PART)?.let(::partOf)
            return resolve(day(p, now), c, part, now, midnight)
        }

        private fun day(p: Phrase, now: LocalDateTime): LocalDate? {
            val today = now.toLocalDate()
            if (p.take(AFTER_TOMORROW) != null) return today.plusDays(2)
            if (p.take(TOMORROW) != null) return today.plusDays(1)
            if (p.take(TODAY) != null) return today
            p.find(MONTH_DAY)?.let { m ->
                val (mo, d, y) = m.destructured
                date(ord(d), MONTHS.indexOf(mo) + 1, now, y.toIntOrNull())?.let {
                    p.use(m.range)
                    p.take(WEEKDAY)
                    return it
                }
            }
            p.find(DAY_MONTH)?.let { m ->
                val (d, mo, y) = m.destructured
                date(ord(d), MONTHS.indexOf(mo) + 1, now, y.toIntOrNull())?.let {
                    p.use(m.range)
                    p.take(WEEKDAY)
                    return it
                }
            }
            p.take(IN_DAYS)?.let { m -> return today.plusDays(n(m.groupValues[1]).toLong() * if (m.groupValues[2].startsWith("w")) 7 else 1) }
            val week = p.take(WEEKDAY)
            p.find(DATE)?.let { m ->
                date(ord(m.groupValues[1]), null, now)?.let {
                    p.use(m.range)
                    return it
                }
            }
            return week?.let { weekday(DAYS.getValue(it.groupValues[1]), now) }
        }
    }
}
