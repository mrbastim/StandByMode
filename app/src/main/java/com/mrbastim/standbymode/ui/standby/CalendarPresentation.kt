package com.mrbastim.standbymode.ui.standby

import com.mrbastim.standbymode.system.NextAlarmState
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.WeekFields
import java.util.Locale

internal data class MonthGrid(
    val weekdays: List<DayOfWeek>,
    val days: List<LocalDate?>,
)

internal fun monthGrid(month: YearMonth, locale: Locale): MonthGrid {
    val first = WeekFields.of(locale).firstDayOfWeek
    val weekdays = List(7) { first.plus(it.toLong()) }
    val start = (month.atDay(1).dayOfWeek.value - first.value + 7) % 7
    return MonthGrid(weekdays, List(42) { index ->
        val day = index - start + 1
        if (day in 1..month.lengthOfMonth()) month.atDay(day) else null
    })
}

/** Independent of the accessory chosen for the full-screen clock. */
internal fun calendarAlarmTrigger(
    showNextAlarm: Boolean,
    nextAlarm: NextAlarmState,
    nowMillis: Long,
): Long? = if (showNextAlarm && !nextAlarm.isCalendarReminder)
    nextAlarm.futureTriggerAtMillis(nowMillis)
else null

internal fun browseCalendarMonth(
    selectedMonth: YearMonth?,
    today: LocalDate,
    delta: Long,
): YearMonth? {
    val current = YearMonth.from(today)
    val next = (selectedMonth ?: current).plusMonths(delta)
    return next.takeUnless { it == current }
}
