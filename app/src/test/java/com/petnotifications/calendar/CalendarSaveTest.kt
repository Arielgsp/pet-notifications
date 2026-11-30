package com.petnotifications.calendar

import com.petnotifications.Repeat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Cómo se repite en Google Calendar un recordatorio guardado ahí. */
class CalendarSaveTest {
    @Test
    fun repeatBecomesRule() {
        assertNull(CalendarSave.rrule(Repeat.NONE))
        assertEquals("FREQ=DAILY", CalendarSave.rrule(Repeat.DAILY))
        assertEquals("FREQ=WEEKLY", CalendarSave.rrule(Repeat.WEEKLY))
    }
}
