package com.mrbastim.standbymode.ui.standby

import android.text.format.DateFormat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrbastim.standbymode.R
import com.mrbastim.standbymode.data.settings.StandBySettings
import com.mrbastim.standbymode.system.NextAlarmState
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * Third horizontal page. Date is the initial vertical page; dragging down
 * reveals the month above it. Up returns to the date. Horizontal paging is unchanged.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarPage(
    settings: StandBySettings,
    nextAlarm: NextAlarmState = NextAlarmState(),
) {
    val now = rememberStandByTime(showSeconds = false)
    val today = now.toLocalDate()
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val theme = LocalStandByTheme.current
    val ambient = LocalAmbientMode.current
    val pager = rememberPagerState(initialPage = 1, pageCount = { 2 })
    val scope = rememberCoroutineScope()
    var selectedMonthText by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedMonth = selectedMonthText?.let(YearMonth::parse)
    val month = selectedMonth ?: YearMonth.from(today)
    val trigger = calendarAlarmTrigger(settings.showNextAlarm, nextAlarm, System.currentTimeMillis())
    val alarmText = trigger?.let {
        val pattern = DateFormat.getBestDateTimePattern(locale, if (settings.use24HourClock) "EEEHm" else "EEEhm")
        stringResource(R.string.next_alarm) + "  " +
            Instant.ofEpochMilli(it).atZone(nextAlarm.zoneId).format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Keep content away from the footer in both states; hide navigation in
        // Ambient without changing the layout or the saved alarm preference.
        val footerHeight = if (maxHeight >= 180.dp) 48.dp else 36.dp
        VerticalPager(
            state = pager,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            if (page == 1) {
                // Preserve the original centered editorial face; only the month
                // grid needs a dedicated footer reservation.
                EditorialDate(today, locale)
            } else {
                Box(Modifier.fillMaxSize().padding(bottom = footerHeight)) {
                    MonthCalendar(
                    month = month,
                    today = today,
                    locale = locale,
                    ambient = ambient,
                    onBrowse = { delta ->
                        selectedMonthText = browseCalendarMonth(selectedMonth, today, delta)?.toString()
                    },
                        onToday = { selectedMonthText = null },
                    )
                }
            }
        }

        Row(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .heightIn(min = footerHeight).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!ambient) {
                val openMonth = pager.currentPage == 1
                TextButton(
                    onClick = { scope.launch { pager.animateScrollToPage(if (openMonth) 0 else 1) } },
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = theme.secondary),
                ) {
                    Text(stringResource(if (openMonth) R.string.calendar_show_month else R.string.calendar_show_date),
                        fontSize = 12.sp)
                }
            }
            if (alarmText != null) {
                Text(
                    text = alarmText,
                    modifier = Modifier.weight(1f).padding(start = 8.dp),
                    textAlign = TextAlign.End,
                    color = theme.secondary,
                    fontSize = 12.sp,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun EditorialDate(today: LocalDate, locale: Locale) {
    val theme = LocalStandByTheme.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val fontScale = LocalDensity.current.fontScale
        val daySize = (min(maxHeight.value * 0.52f, maxWidth.value * 0.24f) / fontScale).sp
        val monthSize = (daySize.value * 0.30f).coerceIn(18f, 48f).sp
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(today.dayOfMonth.toString(), color = theme.primary, fontSize = daySize,
                lineHeight = daySize, fontWeight = FontWeight.Thin, fontFamily = FontFamily.Serif)
            Column(Modifier.padding(start = 16.dp)) {
                Text(today.format(DateTimeFormatter.ofPattern("EEEE", locale)).uppercase(locale),
                    color = theme.secondary, fontSize = 14.sp, letterSpacing = 1.6.sp)
                Text(today.format(DateTimeFormatter.ofPattern("MMMM", locale)),
                    color = theme.primary, fontSize = monthSize,
                    fontWeight = FontWeight.Light, fontFamily = FontFamily.Serif)
                Text(today.year.toString(), color = theme.secondary, fontSize = 16.sp, letterSpacing = 1.5.sp)
            }
        }
    }
}

@Composable
private fun MonthCalendar(
    month: YearMonth,
    today: LocalDate,
    locale: Locale,
    ambient: Boolean,
    onBrowse: (Long) -> Unit,
    onToday: () -> Unit,
) {
    val theme = LocalStandByTheme.current
    val grid = remember(month, locale) { monthGrid(month, locale) }
    val monthTitle = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    val fullDate = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
    val todayLabel = stringResource(R.string.calendar_today)
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val width = minOf((maxWidth.value - 16f).coerceAtLeast(1f), maxHeight.value * 2.2f, 520f).dp
        val cell = ((maxHeight.value - 48f) / 7f).coerceIn(1f, 42f).dp
        val fontScale = LocalDensity.current.fontScale
        val daySize = minOf(20f, cell.value * 0.58f / fontScale, width.value / 7f * 0.55f / fontScale).sp
        val weekdaySize = minOf(12f, cell.value * 0.55f / fontScale, width.value / 7f * 0.33f / fontScale).sp
        val ring = minOf(cell.value * 0.86f, width.value / 7f * 0.86f).dp
        val titleSize = minOf(22f, ((width.value - 104f).coerceAtLeast(1f) / (monthTitle.length.coerceAtLeast(1) * 0.6f)) / fontScale).sp
        Column(Modifier.width(width), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!ambient) {
                    CalendarNavigationButton("‹", stringResource(R.string.calendar_previous_month)) { onBrowse(-1) }
                } else Box(Modifier.width(48.dp))
                val canReturnToToday = !ambient && month != YearMonth.from(today)
                Box(
                    modifier = Modifier.weight(1f).height(48.dp)
                        .then(if (canReturnToToday) Modifier.clickable(
                            onClickLabel = todayLabel,
                            role = Role.Button,
                            onClick = onToday,
                        ) else Modifier),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = monthTitle,
                            modifier = Modifier.semantics { heading() },
                            color = theme.primary, fontSize = titleSize, fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center, maxLines = 1,
                        )
                        if (canReturnToToday) {
                            Text(todayLabel, color = theme.secondary,
                                fontSize = (10f / fontScale).sp, maxLines = 1)
                        }
                    }
                }
                if (!ambient) {
                    CalendarNavigationButton("›", stringResource(R.string.calendar_next_month)) { onBrowse(1) }
                } else Box(Modifier.width(48.dp))
            }
            Row(Modifier.fillMaxWidth().height(cell)) {
                grid.weekdays.forEach { weekday ->
                    Box(Modifier.weight(1f).height(cell), contentAlignment = Alignment.Center) {
                        Text(weekday.getDisplayName(TextStyle.SHORT_STANDALONE, locale),
                            color = theme.secondary, fontSize = weekdaySize, maxLines = 1,
                            modifier = Modifier.clearAndSetSemantics {
                                contentDescription = weekday.getDisplayName(TextStyle.FULL, locale)
                            })
                    }
                }
            }
            grid.days.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth().height(cell)) {
                    week.forEach { date ->
                        Box(Modifier.weight(1f).height(cell), contentAlignment = Alignment.Center) {
                            if (date != null) {
                                val isToday = date == today
                                val description = date.format(fullDate) + if (isToday) ", " + todayLabel else ""
                                Box(
                                    modifier = Modifier.size(ring)
                                        .then(if (isToday) Modifier.border(1.dp, theme.accent, CircleShape) else Modifier)
                                        .clearAndSetSemantics { contentDescription = description },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(date.dayOfMonth.toString(), color = if (isToday) theme.accent else theme.primary,
                                        fontSize = daySize, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarNavigationButton(symbol: String, description: String, onClick: () -> Unit) {
    val theme = LocalStandByTheme.current
    TextButton(onClick = onClick,
        modifier = Modifier.size(48.dp).semantics { contentDescription = description },
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        colors = ButtonDefaults.textButtonColors(contentColor = theme.secondary)) {
        Text(symbol, fontSize = 26.sp)
    }
}
