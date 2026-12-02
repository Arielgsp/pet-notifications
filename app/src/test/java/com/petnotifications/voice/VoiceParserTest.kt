package com.petnotifications.voice

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class VoiceParserTest {
    /** Miércoles 2 de diciembre de 2026, 10:20. */
    private val now = LocalDateTime.of(2026, 12, 2, 10, 20)

    private fun check(said: String, title: String, at: String?, spanish: Boolean = true, from: LocalDateTime = now) {
        val p = VoiceParser.parse(said, from, spanish)
        assertEquals(said, "$title | ${at?.let { LocalDateTime.parse(it) }}", "${p.title} | ${p.at}")
    }

    @Test fun days() {
        check("mañana a las 9 llamar al médico", "Llamar al médico", "2026-12-03T09:00")
        check("llamar al médico mañana", "Llamar al médico", "2026-12-03T09:00")
        check("pasado mañana a las 15 reunión", "Reunión", "2026-12-04T15:00")
        check("hoy a las 8 de la noche cenar con Ana", "Cenar con Ana", "2026-12-02T20:00")
        check("el viernes a las 18 gimnasio", "Gimnasio", "2026-12-04T18:00")
        check("el miércoles a las 18 gimnasio", "Gimnasio", "2026-12-09T18:00")
        check("turno con el dentista el próximo lunes a las 11 y media", "Turno con el dentista", "2026-12-07T11:30")
        check("pagar la luz el 15", "Pagar la luz", "2026-12-15T09:00")
        check("el 1 pagar el alquiler", "Pagar el alquiler", "2027-01-01T09:00")
        check("el 15 de diciembre a las 10 acto de la escuela", "Acto de la escuela", "2026-12-15T10:00")
        check("cumpleaños de Juan el 3 de marzo", "Cumpleaños de Juan", "2027-03-03T09:00")
        check("el martes 15 de diciembre a las 10 acto", "Acto", "2026-12-15T10:00")
        check("comprar pan para mañana", "Comprar pan", "2026-12-03T09:00")
        check("en 3 días regar las plantas", "Regar las plantas", "2026-12-05T09:00")
    }

    @Test fun times() {
        check("a las 9 y media sacar la basura", "Sacar la basura", "2026-12-02T21:30")
        check("a las 9 y cuarto llamar", "Llamar", "2026-12-02T21:15")
        check("a las 21 ver la película", "Ver la película", "2026-12-02T21:00")
        check("a las 9 de la mañana llamar", "Llamar", "2026-12-03T09:00")
        check("a las 5 de la tarde buscar a los chicos", "Buscar a los chicos", "2026-12-02T17:00")
        check("mañana a las 9 de la noche llamar", "Llamar", "2026-12-03T21:00")
        check("mañana a la mañana a las 8 correr", "Correr", "2026-12-03T08:00")
        check("mañana a la noche sacar la basura", "Sacar la basura", "2026-12-03T21:00")
        check("a las 9 de la mañana de mañana llamar", "Llamar", "2026-12-03T09:00")
        check("al mediodía almorzar con Pedro", "Almorzar con Pedro", "2026-12-02T12:00")
        check("a la medianoche brindar", "Brindar", "2026-12-03T00:00")
        check("hoy a la medianoche brindar", "Brindar", "2026-12-03T00:00")
        check("a las nueve y veinte llamar", "Llamar", "2026-12-02T21:20")
        check("a las diez menos cuarto salir", "Salir", "2026-12-02T21:45")
        check("a la una comer", "Comer", "2026-12-02T13:00")
        check("a las 9:30 p. m. llamar", "Llamar", "2026-12-02T21:30")
        check("mañana 9 de la noche llamar", "Llamar", "2026-12-03T21:00")
        check("mañana a las 3 dentista", "Dentista", "2026-12-03T15:00")
    }

    @Test fun ambiguousHour() {
        check("a las 3 tomar la pastilla", "Tomar la pastilla", "2026-12-02T15:00")
        check("a las 3 tomar la pastilla", "Tomar la pastilla", "2026-12-03T03:00", from = now.withHour(16))
        check("a las 11 tomar la pastilla", "Tomar la pastilla", "2026-12-02T11:00")
    }

    @Test fun fromNow() {
        check("en 20 minutos apagar el horno", "Apagar el horno", "2026-12-02T10:40")
        check("apagar el horno en media hora", "Apagar el horno", "2026-12-02T10:50")
        check("en una hora llamar a mamá", "Llamar a mamá", "2026-12-02T11:20")
        check("recordame en 2 horas sacar la ropa", "Sacar la ropa", "2026-12-02T12:20")
        check("en una hora y media salir", "Salir", "2026-12-02T11:50")
        check("en veinticinco minutos salir", "Salir", "2026-12-02T10:45")
    }

    @Test fun titleWords() {
        check("recordame que tengo que llamar al banco mañana a las 10", "Llamar al banco", "2026-12-03T10:00")
        check("Recuérdame mañana a las 9 que tengo que pagar", "Pagar", "2026-12-03T09:00")
        check("haceme acordar de comprar leche a las 18", "Comprar leche", "2026-12-02T18:00")
    }

    @Test fun notUnderstood() {
        check("comprar leche y pan", "Comprar leche y pan", null)
        check("recordame comprar leche", "Comprar leche", null)
        check("comprar 2 kilos de papas en el súper", "Comprar 2 kilos de papas en el súper", null)
        check("hoy comprar pan", "Hoy comprar pan", null)
        check("todos los lunes gimnasia", "Todos los lunes gimnasia", null)
        check("todos los lunes a las 18 gimnasia", "Todos los lunes gimnasia", "2026-12-02T18:00")
        check("todos los días tomar la pastilla", "Todos los días tomar la pastilla", null)
        check("ver las 2 películas", "Ver las 2 películas", null)
        check("bajar el 20 por ciento", "Bajar el 20 por ciento", null)
    }

    @Test fun english() {
        fun en(said: String, title: String, at: String?) = check(said, title, at, spanish = false)
        en("tomorrow at 9 call the doctor", "Call the doctor", "2026-12-03T09:00")
        en("remind me to call mom tomorrow at 5 pm", "Call mom", "2026-12-03T17:00")
        en("call mom at half past 9", "Call mom", "2026-12-02T21:30")
        en("at quarter to 10 leave", "Leave", "2026-12-02T21:45")
        en("on friday at 6:30 p.m. gym", "Gym", "2026-12-04T18:30")
        en("the day after tomorrow dentist", "Dentist", "2026-12-04T09:00")
        en("pay rent on the 15th", "Pay rent", "2026-12-15T09:00")
        en("party on december 15th at 8 in the evening", "Party", "2026-12-15T20:00")
        en("in 20 minutes turn off the oven", "Turn off the oven", "2026-12-02T10:40")
        en("in half an hour leave", "Leave", "2026-12-02T10:50")
        en("in an hour leave", "Leave", "2026-12-02T11:20")
        en("in two hours leave", "Leave", "2026-12-02T12:20")
        en("lunch with Peter at noon", "Lunch with Peter", "2026-12-02T12:00")
        en("at midnight toast", "Toast", "2026-12-03T00:00")
        en("today at 8 at night dinner", "Dinner", "2026-12-02T20:00")
        en("buy milk", "Buy milk", null)
        en("meet Ana at a party", "Meet Ana at a party", null)
        en("every monday gym", "Every monday gym", null)
        en("at 3 take the pill", "Take the pill", "2026-12-02T15:00")
        en("tomorrow morning at 8 run", "Run", "2026-12-03T08:00")
    }
}
