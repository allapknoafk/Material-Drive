package app.materialdrive.core.places

import app.materialdrive.core.places.OpenState.CLOSED
import app.materialdrive.core.places.OpenState.OPEN
import app.materialdrive.core.places.OpenState.UNKNOWN
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class OpeningHoursTest {

    // 2026-11-30 is a Monday
    private fun t(day: Int, h: Int, m: Int = 0) =
        LocalDateTime.of(2026, 11, 30, h, m).plusDays(day.toLong())

    @Test
    fun always_open() {
        assertEquals(OPEN, openState("24/7", t(0, 3)))
    }

    @Test
    fun weekday_and_saturday_rules() {
        val week = "Mo-Fr 08:00-18:00; Sa 09:00-14:00"
        assertEquals(OPEN, openState(week, t(0, 10)))
        assertEquals(CLOSED, openState(week, t(0, 19)))
        assertEquals(OPEN, openState(week, t(5, 13, 59)))
        assertEquals(CLOSED, openState(week, t(5, 14)))
        assertEquals(CLOSED, openState(week, t(6, 10)))
    }

    @Test
    fun split_times_on_listed_days() {
        val split = "Mo,We 11:00-14:00,17:00-22:00"
        assertEquals(CLOSED, openState(split, t(2, 15)))
        assertEquals(OPEN, openState(split, t(2, 18)))
        assertEquals(CLOSED, openState(split, t(1, 12)))
    }

    @Test
    fun past_midnight_runs_into_next_day() {
        val late = "Fr-Sa 18:00-02:00"
        assertEquals(OPEN, openState(late, t(4, 23)))
        assertEquals(OPEN, openState(late, t(5, 1, 30)))
        assertEquals(CLOSED, openState(late, t(5, 3)))
    }

    @Test
    fun past_midnight_spill_from_sunday_reaches_monday() {
        val late = "Su 20:00-01:00"
        assertEquals(OPEN, openState(late, t(0, 0, 30)))
        assertEquals(CLOSED, openState(late, t(0, 1)))
    }

    @Test
    fun wrapping_day_range() {
        val wrapping = "Sa-Mo 10:00-12:00"
        assertEquals(OPEN, openState(wrapping, t(0, 11)))
        assertEquals(OPEN, openState(wrapping, t(5, 11)))
        assertEquals(CLOSED, openState(wrapping, t(2, 11)))
    }

    @Test
    fun later_rule_replaces_earlier_for_its_day() {
        assertEquals(CLOSED, openState("Mo-Su 10:00-22:00; Tu off", t(1, 12)))
        assertEquals(OPEN, openState("Mo-Su 10:00-22:00; Tu off", t(0, 12)))
    }

    @Test
    fun spill_belongs_to_its_start_day() {
        assertEquals(OPEN, openState("Fr-Sa 18:00-02:00; Su off", t(6, 1)))
    }

    @Test
    fun spaces_after_commas_are_accepted() {
        assertEquals(OPEN, openState("Mo, We 11:00-14:00", t(2, 12)))
        assertEquals(CLOSED, openState("Mo, We 11:00-14:00", t(1, 12)))
        assertEquals(OPEN, openState("Mo-Fr 08:00-12:00, 13:00-18:00", t(0, 15)))
        assertEquals(CLOSED, openState("Mo-Fr 08:00-12:00, 13:00-18:00", t(0, 12, 30)))
    }

    @Test
    fun no_days_means_every_day() {
        assertEquals(OPEN, openState("10:00-20:00", t(3, 12)))
    }

    @Test
    fun unsupported_grammar_is_unknown() {
        assertEquals(UNKNOWN, openState("Mo-Fr 08:00-18:00; PH off", t(0, 10)))
        assertEquals(UNKNOWN, openState("sunrise-sunset", t(0, 10)))
        assertEquals(UNKNOWN, openState("Mo-Fr 08:00-18:00+", t(0, 10)))
        assertEquals(UNKNOWN, openState("Mo-Fr 08:00-18:00 \"by appointment\"", t(0, 10)))
        assertEquals(UNKNOWN, openState("Mo-Fr 25:00-26:00", t(0, 10)))
    }

    @Test
    fun missing_or_blank_is_unknown() {
        assertEquals(UNKNOWN, openState(null, t(0, 10)))
        assertEquals(UNKNOWN, openState(" ", t(0, 10)))
    }
}
