package com.petnotifications

import com.petnotifications.calendar.CalendarSave
import com.petnotifications.data.firstOccurrence
import com.petnotifications.data.nextOccurrence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class RepeatRuleTest {
    private val zone = ZoneId.of("America/Argentina/Buenos_Aires")
    private fun at(s: String) = LocalDateTime.parse(s).atZone(zone).toInstant().toEpochMilli()
    private val mwf = RepeatRule(Repeat.DAYS, days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY))

    @Test
    fun encodeAndParse() {
        listOf(mwf, RepeatRule(Repeat.EVERY, every = 3), RepeatRule(Repeat.MONTHLY, monthDay = 15), RepeatRule(Repeat.MONTHLY, monthDay = RepeatRule.LAST), RepeatRule.of(Repeat.DAILY))
            .forEach { assertEquals(it, RepeatRule.parse(it.encode())) }
        assertEquals("DAYS:1,3,5", mwf.encode())
        assertEquals(Repeat.DAYS, Repeat.from("DAYS:1,3,5"))
        assertEquals(Repeat.NONE, Repeat.from("???"))
    }

    @Test
    fun weekdaysSkipToNextChosenDay() {
        // 2026-12-02 es miércoles: el siguiente es el viernes 4 y después el lunes 7.
        assertEquals(at("2026-12-04T09:00"), nextOccurrence(at("2026-12-02T09:00"), mwf, at("2026-12-02T09:00"), zone))
        assertEquals(at("2026-12-07T09:00"), nextOccurrence(at("2026-12-04T09:00"), mwf, at("2026-12-04T10:00"), zone))
    }

    @Test
    fun weekdaysStartOnFirstChosenDay() {
        // Creado un martes: arranca el miércoles.
        assertEquals(at("2026-12-02T09:00"), firstOccurrence(at("2026-12-01T09:00"), mwf, zone))
    }

    @Test
    fun everyNDays() {
        val r = RepeatRule(Repeat.EVERY, every = 3)
        assertEquals(at("2026-12-07T08:00"), nextOccurrence(at("2026-12-01T08:00"), r, at("2026-12-05T00:00"), zone))
        assertTrue(r.occursOn(LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 1)))
        assertFalse(r.occursOn(LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 1)))
    }

    @Test
    fun monthlyDay31ClampsWithoutDrifting() {
        val r = RepeatRule(Repeat.MONTHLY, monthDay = 31)
        val feb = nextOccurrence(at("2027-01-31T10:00"), r, at("2027-01-31T10:00"), zone)
        assertEquals(at("2027-02-28T10:00"), feb)
        assertEquals(at("2027-03-31T10:00"), nextOccurrence(feb, r, feb, zone))
    }

    @Test
    fun monthlyLastDay() {
        val r = RepeatRule(Repeat.MONTHLY, monthDay = RepeatRule.LAST)
        assertEquals(at("2026-12-31T10:00"), firstOccurrence(at("2026-12-05T10:00"), r, zone))
        assertEquals(at("2027-01-31T10:00"), nextOccurrence(at("2026-12-31T10:00"), r, at("2026-12-31T10:00"), zone))
        assertTrue(r.occursOn(LocalDate.of(2027, 2, 28), LocalDate.of(2026, 12, 31)))
    }

    @Test
    fun calendarRules() {
        assertEquals("FREQ=WEEKLY;BYDAY=MO,WE,FR", CalendarSave.rrule(mwf))
        assertEquals("FREQ=DAILY;INTERVAL=3", CalendarSave.rrule(RepeatRule(Repeat.EVERY, every = 3)))
        assertEquals("FREQ=MONTHLY;BYMONTHDAY=15", CalendarSave.rrule(RepeatRule(Repeat.MONTHLY, monthDay = 15)))
        assertEquals("FREQ=MONTHLY;BYMONTHDAY=-1", CalendarSave.rrule(RepeatRule(Repeat.MONTHLY, monthDay = RepeatRule.LAST)))
        assertEquals("FREQ=MONTHLY;BYMONTHDAY=28,29,30;BYSETPOS=-1", CalendarSave.rrule(RepeatRule(Repeat.MONTHLY, monthDay = 30)))
    }
}
