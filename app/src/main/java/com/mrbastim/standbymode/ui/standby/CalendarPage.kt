package com.mrbastim.standbymode.ui.standby

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import com.mrbastim.standbymode.data.weather.WeatherState
import kotlin.math.roundToInt
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.Crossfade
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import kotlin.math.min

/**
 * Third horizontal page. Date is the initial vertical page; dragging down
 * reveals the month above it. Up returns to the date. Horizontal paging is unchanged.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarPage(
    weather: WeatherState = WeatherState(),
    settings: StandBySettings,
    nextAlarm: NextAlarmState = NextAlarmState(),
) {
    val now = rememberStandByTime(showSeconds = false)
    val today = now.toLocalDate()
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val theme = LocalStandByTheme.current
    val ambient = LocalAmbientMode.current
    var selectedMonthText by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedMonth = selectedMonthText?.let(YearMonth::parse)
    val month = selectedMonth ?: YearMonth.from(today)
    val trigger = calendarAlarmTrigger(settings.showNextAlarm, nextAlarm, System.currentTimeMillis())
    val alarmText = trigger?.let {
        val pattern = DateFormat.getBestDateTimePattern(locale, if (settings.use24HourClock) "EEEHm" else "EEEhm")
        stringResource(R.string.next_alarm) + "  " +
            Instant.ofEpochMilli(it).atZone(nextAlarm.zoneId).format(DateTimeFormatter.ofPattern(pattern, locale))
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val date: @Composable () -> Unit = { EditorialDate(today, locale, settings, weather) }
            val grid: @Composable () -> Unit = {
                MonthCalendar(month, today, locale, ambient,
                    onBrowse = { selectedMonthText = browseCalendarMonth(selectedMonth, today, it)?.toString() },
                    onToday = { selectedMonthText = null })
            }
            if (maxWidth > maxHeight) {
                Row(Modifier.fillMaxSize().padding(horizontal = maxWidth * .055f, vertical = maxHeight * .05f)) {
                    Box(Modifier.weight(.48f)) { date() }
                    Box(Modifier.weight(.52f)) { grid() }
                }
            } else {
                Column {
                    Box(Modifier.weight(.38f)) { date() }
                    Box(Modifier.weight(.62f)) { grid() }
                }
            }
        }
        if (alarmText != null) Text(alarmText, Modifier.fillMaxWidth().padding(bottom = 6.dp),
            color = theme.secondary, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
private fun EditorialDate(today: LocalDate, locale: Locale, settings: StandBySettings, weather: WeatherState) {
    val theme = LocalStandByTheme.current
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val scale = LocalDensity.current.fontScale
        val daySize = (min(maxHeight.value * .38f, maxWidth.value * .36f) / scale).sp
        val caption = (min(maxWidth.value / 17, maxHeight.value * .072f) / scale).sp
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(today.dayOfMonth.toString(), color = theme.primary, fontSize = daySize,
                lineHeight = daySize, fontWeight = FontWeight.Light)
            Text(today.format(DateTimeFormatter.ofPattern("EEEE, LLLL", locale))
                .replaceFirstChar { it.titlecase(locale) }, color = theme.secondary, fontSize = caption,
                textAlign = TextAlign.Center, maxLines = 2)
            val duration = motionMs(settings)
            AnimatedVisibility(
                visible = settings.strip.weather.calendar,
                enter = fadeIn(tween(duration)) +
                    expandVertically(tween(duration)),
                exit = fadeOut(tween(duration)) +
                    shrinkVertically(tween(duration)),
            ) {
                Crossfade(weather, animationSpec = tween(duration),
                    label = "Calendar forecast") { report ->
                    val temp = report.temperatureCelsius
                    if (temp != null) {
                        Column(Modifier.padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(weatherGlyph(report.kind, report.isDay) + " " + temp.roundToInt() + "°",
                                color = theme.accent, fontSize = caption)
                            Text(listOfNotNull(report.kind?.let { stringResource(weatherKindLabelRes(it)) },
                                report.apparentTemperatureCelsius?.let { stringResource(R.string.weather_feels_like, it.roundToInt()) }
                            ).joinToString(" · "), fontSize = 12.sp, color = theme.secondary, maxLines = 1)
                        }
                    } else Text(stringResource(if (report.isLoading) R.string.weather_loading else R.string.weather_unavailable),
                        color = theme.secondary, fontSize = 12.sp)
                }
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
    val weeks = remember(grid) {
        grid.days.chunked(7).dropLastWhile { week -> week.all { it == null } }
    }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val width = minOf((maxWidth.value - 16f).coerceAtLeast(1f), maxHeight.value * 1.36f, 440f).dp
        val cell = ((maxHeight.value - if (month == YearMonth.from(today)) 48f else 104f) / (weeks.size + 1)).coerceIn(1f, minOf(36f, width.value * .10f).coerceAtLeast(1f)).dp
        val fontScale = LocalDensity.current.fontScale
        val daySize = minOf(17f / fontScale, cell.value * 0.52f / fontScale, width.value / 7f * 0.55f / fontScale).sp
        val weekdaySize = minOf(12f / fontScale, cell.value * 0.55f / fontScale, width.value / 7f * 0.33f / fontScale).sp
        val ring = minOf(cell.value * 0.8f, width.value / 7f * 0.86f).dp
        val titleSize = minOf(17f / fontScale, ((width.value - 104f).coerceAtLeast(1f) / (monthTitle.length.coerceAtLeast(1) * 0.6f)) / fontScale).sp
        Column(Modifier.width(width), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!ambient) {
                    CalendarNavigationButton("‹", stringResource(R.string.calendar_previous_month)) { onBrowse(-1) }
                } else Box(Modifier.width(48.dp))
                Text(
                    text = monthTitle,
                    modifier = Modifier.weight(1f).semantics { heading() },
                    color = theme.primary, fontSize = titleSize, fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center, maxLines = 1,
                )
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
            weeks.forEach { week ->
                Row(Modifier.fillMaxWidth().height(cell)) {
                    week.forEach { date ->
                        Box(Modifier.weight(1f).height(cell), contentAlignment = Alignment.Center) {
                            if (date != null) {
                                val isToday = date == today
                                val description = date.format(fullDate) + if (isToday) ", " + todayLabel else ""
                                Box(
                                    modifier = Modifier.size(ring)
                                        .then(if (isToday) Modifier.background(theme.accent, CircleShape) else Modifier)
                                        .clearAndSetSemantics { contentDescription = description },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(date.dayOfMonth.toString(), color = if (isToday) theme.background else if (date.dayOfWeek.value >= 6) theme.secondary else theme.primary,
                                        fontSize = daySize, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
            if (month != YearMonth.from(today)) Box(
                modifier = Modifier.fillMaxWidth().height(56.dp).padding(top = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (!ambient) {
                    OutlinedButton(
                        onClick = onToday,
                        enabled = month != YearMonth.from(today),
                        modifier = Modifier.height(40.dp),
                        border = BorderStroke(1.dp, theme.secondary.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = theme.primary,
                            disabledContentColor = theme.secondary.copy(alpha = 0.5f),
                        ),
                    ) {
                        Text(todayLabel, fontSize = 14.sp)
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
