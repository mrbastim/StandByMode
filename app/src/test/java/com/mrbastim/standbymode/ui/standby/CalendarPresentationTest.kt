package com.mrbastim.standbymode.ui.standby

import com.mrbastim.standbymode.system.NextAlarmState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class CalendarPresentationTest {
    @Test fun december2026StartsOnTuesdayForMondayFirstLocale() {
        val grid = monthGrid(YearMonth.of(2026, 12), Locale.forLanguageTag("ru-RU"))
        assertEquals(DayOfWeek.MONDAY, grid.weekdays.first())
        assertNull(grid.days[0])
        assertEquals(LocalDate.of(2026, 12, 1), grid.days[1])
        assertEquals(31, grid.days.count { it != null })
        assertEquals(42, grid.days.size)
    }

    @Test fun sundayFirstLocaleAndLeapFebruary() {
        val grid = monthGrid(YearMonth.of(2024, 2), Locale.US)
        assertEquals(DayOfWeek.SUNDAY, grid.weekdays.first())
        assertEquals(LocalDate.of(2024, 2, 1), grid.days[4])
        assertEquals(29, grid.days.count { it != null })
        assertEquals(LocalDate.of(2024, 2, 29), grid.days.filterNotNull().last())
    }

    @Test fun sixWeekMonthHasAllDaysInOrder() {
        val month = YearMonth.of(2026, 8)
        val grid = monthGrid(month, Locale.UK)
        assertEquals(31, grid.days.count { it != null })
        assertEquals((1..31).map(month::atDay), grid.days.filterNotNull())
        assertEquals(month.atDay(31), grid.days[35])
    }

    @Test fun browsingAcrossYearAndReturningToCurrentMonth() {
        val today = LocalDate.of(2026, 12, 1)
        val january = browseCalendarMonth(null, today, 1)
        assertEquals(YearMonth.of(2027, 1), january)
        assertNull(browseCalendarMonth(january, today, -1))
        assertEquals(YearMonth.of(2026, 11), browseCalendarMonth(null, today, -1))
    }

    @Test fun calendarNeverShowsAlarmWhenPreferenceIsOff() {
        val alarm = NextAlarmState(triggerAtMillis = 2_000L)
        assertNull(calendarAlarmTrigger(false, alarm, 1_000L))
        assertEquals(2_000L, calendarAlarmTrigger(true, alarm, 1_000L))
        assertNull(calendarAlarmTrigger(true, alarm, 2_000L))
        assertNull(calendarAlarmTrigger(true, alarm.copy(isCalendarReminder = true), 1_000L))
    }
}
