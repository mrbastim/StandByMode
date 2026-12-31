package com.mrbastim.standbymode.ui.standby

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.annotation.StringRes
import com.mrbastim.standbymode.data.settings.ClockFace
import com.mrbastim.standbymode.data.settings.ClockWidgetStyle
import com.mrbastim.standbymode.data.settings.DateWidgetStyle
import com.mrbastim.standbymode.data.settings.StandBySettings
import com.mrbastim.standbymode.data.settings.StandByWidgetType
import com.mrbastim.standbymode.data.settings.WidgetColumn
import com.mrbastim.standbymode.data.settings.visibleWidgets
import com.mrbastim.standbymode.data.settings.resolveActiveWidget
import com.mrbastim.standbymode.data.weather.WeatherKind
import com.mrbastim.standbymode.data.weather.WeatherState
import com.mrbastim.standbymode.R
import com.mrbastim.standbymode.system.NextAlarmState
import com.mrbastim.standbymode.ui.localizedLabel
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun DualWidgetPage(
    settings: StandBySettings,
    nextAlarm: NextAlarmState,
    weather: WeatherState,
    onActiveWidgetChanged: ((WidgetColumn, StandByWidgetType) -> Unit)? = null,
    musicRequests: Flow<WidgetColumn>? = null,
    onEditRequest: (WidgetColumn) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        WidgetStack(
            column = WidgetColumn.LEFT,
            widgets = visibleWidgets(settings.leftWidgets, settings.showNextAlarm),
            musicRequests = musicRequests,
            selectedWidget = settings.leftActiveWidget,
            onActiveWidgetChanged = onActiveWidgetChanged,
            settings = settings,
            nextAlarm = nextAlarm,
            weather = weather,
            onEditRequest = onEditRequest,
            modifier = Modifier.weight(1f),
        )
        WidgetStack(
            column = WidgetColumn.RIGHT,
            widgets = visibleWidgets(settings.rightWidgets, settings.showNextAlarm),
            musicRequests = musicRequests,
            selectedWidget = settings.rightActiveWidget,
            onActiveWidgetChanged = onActiveWidgetChanged,
            settings = settings,
            nextAlarm = nextAlarm,
            weather = weather,
            onEditRequest = onEditRequest,
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WidgetStack(
    column: WidgetColumn,
    widgets: List<StandByWidgetType>,
    selectedWidget: StandByWidgetType?,
    musicRequests: Flow<WidgetColumn>?,
    onActiveWidgetChanged: ((WidgetColumn, StandByWidgetType) -> Unit)?,
    settings: StandBySettings,
    nextAlarm: NextAlarmState,
    weather: WeatherState,
    onEditRequest: (WidgetColumn) -> Unit,
    modifier: Modifier,
) {
    val activeWidget = resolveActiveWidget(widgets, selectedWidget)
    val activeIndex = widgets.indexOf(activeWidget).coerceAtLeast(0)
    val pagerState = rememberPagerState(initialPage = activeIndex, pageCount = { widgets.size })
    val onSelected by rememberUpdatedState(onActiveWidgetChanged)
    val duration = motionMs(settings)

    // Let the settled-page observer persist the selection after the animation.
    LaunchedEffect(musicRequests, column, widgets, duration) {
        musicRequests?.collectLatest { target ->
            if (target == column) {
                val index = widgets.indexOf(StandByWidgetType.MUSIC)
                if (index >= 0) pagerState.openMusic(index, duration)
            }
        }
    }

    // Restoring settings and reordering are not new user selections. In particular, do
    // not overwrite DataStore with the default page while its initial load is pending.
    LaunchedEffect(pagerState, widgets, activeWidget) {
        if (pagerState.currentPage != activeIndex) pagerState.scrollToPage(activeIndex)
        snapshotFlow { pagerState.settledPage }.drop(1).collect { page ->
            widgets.getOrNull(page)?.let { widget -> onSelected?.invoke(column, widget) }
        }
    }
    val haptics = LocalHapticFeedback.current
    val theme = LocalStandByTheme.current
    val stackName = stringResource(if (column == WidgetColumn.LEFT) R.string.left else R.string.right)
    val editLabel = stringResource(R.string.widget_stack_edit_hint, stackName)
    Box(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = editLabel }
            .combinedClickable(
                onClick = {},
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onEditRequest(column)
                },
            ),
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            key = { page -> widgets[page].name },
        ) { page ->
            widgets.getOrNull(page)?.let { WidgetContent(it, settings, nextAlarm, weather) }
        }
        if (widgets.size > 1 && pagerState.isScrollInProgress) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                widgets.indices.forEach { index ->
                    Box(
                        Modifier
                            .size(if (index == pagerState.currentPage) 5.dp else 3.dp)
                            .alpha(if (index == pagerState.currentPage) 0.72f else 0.22f)
                            .then(Modifier)
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            drawCircle(theme.accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WidgetContent(
    widget: StandByWidgetType,
    settings: StandBySettings,
    nextAlarm: NextAlarmState,
    weather: WeatherState,
) {
    when (widget) {
        StandByWidgetType.CLOCK -> CompactClockWidget(settings)
        StandByWidgetType.DATE -> CompactDateWidget(settings)
        StandByWidgetType.BATTERY, StandByWidgetType.CHARGING -> Unit
        StandByWidgetType.WORLD_CLOCK -> CompactWorldClockWidget(settings)
        StandByWidgetType.NEXT_ALARM -> if (settings.showNextAlarm) CompactNextAlarmWidget(settings, nextAlarm) else CompactClockWidget(settings)
        StandByWidgetType.WEATHER -> CompactWeatherWidget(settings, weather)
        StandByWidgetType.MUSIC -> CompactMusicWidget()
        StandByWidgetType.TIMER -> LocalTimerCard(TimerMode.TIMER, Modifier.fillMaxSize(), hideControls = LocalAmbientMode.current)
        StandByWidgetType.POMODORO -> LocalTimerCard(TimerMode.POMODORO, Modifier.fillMaxSize(), hideControls = LocalAmbientMode.current)
        StandByWidgetType.STOPWATCH -> LocalTimerCard(TimerMode.STOPWATCH, Modifier.fillMaxSize(), hideControls = LocalAmbientMode.current)
    }
}

@Composable
private fun CompactClockWidget(settings: StandBySettings) {
    val now = rememberStandByTime(settings.showSeconds)
    val theme = LocalStandByTheme.current
    val typography = resolveTypography(settings, ClockFace.DIGITAL)
    val pattern = when {
        settings.use24HourClock && settings.showSeconds -> "HH:mm:ss"
        settings.use24HourClock -> "HH:mm"
        settings.showSeconds -> "h:mm:ss"
        else -> "h:mm"
    }
    val time = now.format(DateTimeFormatter.ofPattern(pattern))
    val style = TextStyle(
        fontFeatureSettings = "tnum",
        fontWeight = if (settings.clockWidgetStyle == ClockWidgetStyle.BOLD) FontWeight.Bold
            else typography.weight,
        fontFamily = when (settings.clockWidgetStyle) {
            ClockWidgetStyle.EDITORIAL -> FontFamily.Serif
            ClockWidgetStyle.COMPACT -> FontFamily.Monospace
            else -> typography.family
        },
        textAlign = TextAlign.Center,
    )
    val textMeasurer = rememberTextMeasurer()
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        val preferredSize = min(maxHeight.value * 0.36f, maxWidth.value * 0.25f)
        val width = constraints.maxWidth
        val fontSize = remember(time, style, preferredSize, width, textMeasurer) {
            fun fits(size: Float): Boolean = textMeasurer.measure(
                text = time,
                style = style.copy(fontSize = size.sp),
                maxLines = 1,
                softWrap = false,
            ).size.width <= width

            if (fits(preferredSize)) {
                preferredSize.sp
            } else {
                var low = 0f
                var high = preferredSize
                repeat(8) {
                    val candidate = (low + high) / 2
                    if (fits(candidate)) low = candidate else high = candidate
                }
                low.sp
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = time,
                modifier = Modifier.fillMaxWidth(),
                color = theme.clockPrimary,
                style = style,
                fontSize = fontSize,
                lineHeight = fontSize,
                maxLines = 1,
                softWrap = false,
            )
            if (!settings.use24HourClock) {
                Text(
                    text = now.format(DateTimeFormatter.ofPattern("a")),
                    color = theme.clockSecondary,
                    fontSize = 12.sp,
                    letterSpacing = 2.sp,
                )
            }
        }
    }
}

@Composable
private fun CompactDateWidget(settings: StandBySettings) {
    val now = rememberStandByTime(showSeconds = false)
    val theme = LocalStandByTheme.current
    when (settings.dateWidgetStyle) {
        DateWidgetStyle.NUMERIC -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = now.format(DateTimeFormatter.ofPattern("dd.MM")),
                color = theme.primary,
                fontSize = 66.sp,
                fontWeight = FontWeight.Medium,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
        }
        DateWidgetStyle.CALENDAR -> Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = now.format(DateTimeFormatter.ofPattern("EEE", Locale.getDefault())).uppercase(),
                color = theme.accent,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 3.sp,
            )
            Text(
                text = now.dayOfMonth.toString(),
                color = theme.primary,
                fontSize = 94.sp,
                lineHeight = 92.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        DateWidgetStyle.MINIMAL -> Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = now.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())),
                color = theme.primary,
                fontSize = 32.sp,
                fontWeight = FontWeight.Light,
            )
            Text(
                text = now.format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault())),
                color = theme.secondary,
                fontSize = 17.sp,
                letterSpacing = 1.sp,
            )
        }
        DateWidgetStyle.EDITORIAL -> Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = now.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault())).uppercase(),
                color = theme.secondary,
                fontSize = 13.sp,
                letterSpacing = 2.5.sp,
            )
            Text(
                text = now.dayOfMonth.toString(),
                color = theme.primary,
                fontSize = 88.sp,
                lineHeight = 88.sp,
                fontWeight = FontWeight.Thin,
                fontFamily = FontFamily.Serif,
            )
            Text(
                text = now.format(DateTimeFormatter.ofPattern("MMMM", Locale.getDefault())).uppercase(),
                color = theme.secondary,
                fontSize = 15.sp,
                letterSpacing = 2.sp,
            )
        }
    }
}

@Composable
private fun CompactWorldClockWidget(settings: StandBySettings) {
    WorldClockContent(settings, Modifier.fillMaxSize(), singleZone = true)
}

@Composable
private fun CompactNextAlarmWidget(settings: StandBySettings, nextAlarm: NextAlarmState) {
    val theme = LocalStandByTheme.current
    val alarmTime = nextAlarm.futureTriggerAtMillis(System.currentTimeMillis())?.let {
        Instant.ofEpochMilli(it).atZone(nextAlarm.zoneId)
    }
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(R.string.next_alarm),
            color = theme.secondary,
            fontSize = 12.sp,
            letterSpacing = 2.sp,
        )
        if (alarmTime == null) {
            Text(
                stringResource(
                    if (nextAlarm.isCalendarReminder) R.string.next_alarm_unavailable else R.string.no_alarm_set,
                ),
                modifier = Modifier.padding(top = 12.dp),
                color = theme.primary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Light,
            )
        } else {
            Text(
                alarmTime.format(
                    DateTimeFormatter.ofPattern(if (settings.use24HourClock) "HH:mm" else "h:mm a")
                ),
                color = theme.clockPrimary,
                fontSize = 64.sp,
                lineHeight = 68.sp,
                fontWeight = FontWeight.Thin,
                style = TextStyle(fontFeatureSettings = "tnum"),
            )
            Text(
                alarmTime.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())),
                color = theme.secondary,
                fontSize = 15.sp,
            )
        }
    }
}

@Composable
private fun CompactWeatherWidget(settings: StandBySettings, weather: WeatherState) {
    val theme = LocalStandByTheme.current
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            context.localizedLabel(settings.worldClockZone).uppercase(Locale.getDefault()),
            color = theme.secondary,
            fontSize = 12.sp,
            letterSpacing = 2.sp,
        )
        when {
            !weather.enabled -> Text(
                stringResource(R.string.weather_disabled),
                modifier = Modifier.padding(top = 12.dp),
                color = theme.primary,
                fontSize = 18.sp,
            )
            weather.temperatureCelsius == null -> Text(
                stringResource(if (weather.isLoading) R.string.weather_loading else R.string.weather_unavailable),
                modifier = Modifier.padding(top = 12.dp),
                color = theme.primary,
                fontSize = 20.sp,
            )
            else -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = weatherGlyph(weather.kind, weather.isDay),
                        color = theme.accent,
                        fontSize = 38.sp,
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "${weather.temperatureCelsius.roundToInt()}°",
                        color = theme.clockPrimary,
                        fontSize = 58.sp,
                        lineHeight = 62.sp,
                        fontWeight = FontWeight.Thin,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                    )
                }
                weather.kind?.let {
                    Text(stringResource(weatherKindLabelRes(it)), color = theme.primary, fontSize = 16.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    weather.apparentTemperatureCelsius?.let {
                        Text(
                            stringResource(R.string.weather_feels_like, it.roundToInt()),
                            color = theme.secondary,
                            fontSize = 12.sp,
                        )
                    }
                    weather.windSpeedKmh?.let {
                        Text(
                            stringResource(R.string.weather_wind, it.roundToInt()),
                            color = theme.secondary,
                            fontSize = 12.sp,
                        )
                    }
                }
                Text(
                    stringResource(R.string.weather_source),
                    modifier = Modifier.padding(top = 6.dp),
                    color = theme.secondary.copy(alpha = 0.65f),
                    fontSize = 9.sp,
                    letterSpacing = 1.2.sp,
                )
            }
        }
    }
}

@StringRes
internal fun weatherKindLabelRes(kind: WeatherKind): Int = when (kind) {
    WeatherKind.CLEAR -> R.string.weather_clear
    WeatherKind.PARTLY_CLOUDY -> R.string.weather_partly_cloudy
    WeatherKind.CLOUDY -> R.string.weather_cloudy
    WeatherKind.FOG -> R.string.weather_fog
    WeatherKind.RAIN -> R.string.weather_rain
    WeatherKind.SNOW -> R.string.weather_snow
    WeatherKind.THUNDERSTORM -> R.string.weather_thunderstorm
}

internal fun weatherGlyph(kind: WeatherKind?, isDay: Boolean): String = when (kind) {
    WeatherKind.CLEAR -> if (isDay) "☀" else "☾"
    WeatherKind.PARTLY_CLOUDY -> if (isDay) "◐" else "◑"
    WeatherKind.CLOUDY -> "☁"
    WeatherKind.FOG -> "≋"
    WeatherKind.RAIN -> "☂"
    WeatherKind.SNOW -> "❄"
    WeatherKind.THUNDERSTORM -> "ϟ"
    null -> "·"
}

@Composable
private fun WidgetPreviewContent(widget: StandByWidgetType) {
    val settings = StandBySettings(
        weatherEnabled = true,
        leftWidgets = listOf(widget),
        rightWidgets = emptyList(),
    )
    Box(Modifier.size(420.dp, 190.dp)) {
        StandByThemeProvider(settings) {
            ThemedBackground(settings) {
                WidgetContent(
                    widget = widget,
                    settings = settings,
                    nextAlarm = NextAlarmState(
                        triggerAtMillis = System.currentTimeMillis() + 3_600_000L,
                    ),
                    weather = WeatherState(
                        enabled = true,
                        temperatureCelsius = 18.0,
                        apparentTemperatureCelsius = 17.0,
                        windSpeedKmh = 12.0,
                        kind = WeatherKind.PARTLY_CLOUDY,
                    ),
                )
            }
        }
    }
}

@Preview(name = "Два виджета с секундами", locale = "ru", widthDp = 600, heightDp = 280)
@Preview(name = "Два виджета со шрифтом 200%", locale = "ru", widthDp = 600, heightDp = 280, fontScale = 2f)
@Composable
private fun DualWidgetSecondsPreview() {
    val settings = StandBySettings(showSeconds = true)
    StandByThemeProvider(settings) {
        ThemedBackground(settings) {
            DualWidgetPage(settings, NextAlarmState(), WeatherState()) {}
        }
    }
}

@Preview(name = "Виджет часов", locale = "ru", showBackground = true)
@Composable
private fun ClockWidgetPreview() {
    WidgetPreviewContent(StandByWidgetType.CLOCK)
}

@Preview(name = "Виджет даты", locale = "ru", showBackground = true)
@Composable
private fun DateWidgetPreview() {
    WidgetPreviewContent(StandByWidgetType.DATE)
}

@Preview(name = "Виджет мирового времени", locale = "ru", showBackground = true)
@Composable
private fun WorldClockWidgetPreview() {
    WidgetPreviewContent(StandByWidgetType.WORLD_CLOCK)
}

@Preview(name = "Виджет будильника", locale = "ru", showBackground = true)
@Composable
private fun NextAlarmWidgetPreview() {
    WidgetPreviewContent(StandByWidgetType.NEXT_ALARM)
}

@Preview(name = "Виджет погоды", locale = "ru", showBackground = true)
@Composable
private fun WeatherWidgetPreview() {
    WidgetPreviewContent(StandByWidgetType.WEATHER)
}

@Preview(name = "Музыка", locale = "ru", showBackground = true)
@Composable
private fun MusicWidgetPreview() {
    WidgetPreviewContent(StandByWidgetType.MUSIC)
}
