package com.mrbastim.standbymode.ui.standby

import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.mrbastim.standbymode.data.settings.StandByWidgetType
import com.mrbastim.standbymode.data.settings.StandByPage
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import kotlinx.coroutines.flow.MutableSharedFlow
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import android.os.SystemClock
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import com.mrbastim.standbymode.R
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import com.mrbastim.standbymode.data.settings.StandBySettings
import com.mrbastim.standbymode.data.weather.WeatherKind
import com.mrbastim.standbymode.data.settings.WidgetColumn
import com.mrbastim.standbymode.system.ChargingState
import com.mrbastim.standbymode.system.NextAlarmState
import com.mrbastim.standbymode.data.weather.WeatherState
import com.mrbastim.standbymode.ui.StandByUiState
import kotlinx.coroutines.delay
import java.time.LocalDateTime

@Composable
fun StandByRoot(
    state: StandByUiState,
    actions: StandByActions,
    ambient: Boolean = false,
    automaticNightMode: Boolean = false,
    settingsContent: @Composable () -> Unit,
) {
    AnimatedContent(
        targetState = state.isStandByActive,
        transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(260)) },
        label = "standby-mode",
    ) { active ->
        if (active) {
            if (androidx.compose.ui.platform.LocalConfiguration.current.orientation ==
                android.content.res.Configuration.ORIENTATION_LANDSCAPE
            ) {
                StandByDisplay(state.settings, state.charging, state.nextAlarm, state.weather, actions, ambient, automaticNightMode)
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.rotate_to_landscape))
                    (actions.onExitPreview ?: actions.onExitStandBy)?.let {
                        StandByExitButton(it, Modifier.align(Alignment.TopEnd))
                    }
                }
            }
        } else {
            settingsContent()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StandByDisplay(
    settings: StandBySettings,
    charging: ChargingState,
    nextAlarm: NextAlarmState = NextAlarmState(),
    weather: WeatherState = WeatherState(),
    actions: StandByActions = StandByActions(),
    ambient: Boolean = false,
    automaticNightMode: Boolean = false,
) {
    val displaySettings = standByPresentationSettings(settings, ambient, automaticNightMode)
    androidx.compose.runtime.CompositionLocalProvider(LocalAmbientMode provides ambient) {
        StandByThemeProvider(displaySettings) {
            ThemedBackground(
                settings = displaySettings,
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                StandByDisplayContent(displaySettings, charging, nextAlarm, weather, actions)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StandByDisplayContent(
    settings: StandBySettings,
    charging: ChargingState,
    nextAlarm: NextAlarmState,
    weather: WeatherState,
    actions: StandByActions,
) {
    val scope = rememberCoroutineScope()
    val musicRequests = remember { MutableSharedFlow<WidgetColumn>(extraBufferCapacity = 1) }
    val pagerState = rememberPagerState(
        initialPage = settings.activePage.ordinal,
        pageCount = { StandByPage.entries.size },
    )
    LaunchedEffect(pagerState.settledPage) {
        val page = StandByPage.entries[pagerState.settledPage]
        if (page != settings.activePage) actions.onPageChanged?.invoke(page)
    }
    var editingStack by remember { mutableStateOf<WidgetColumn?>(null) }
    var editingClock by remember { mutableStateOf(false) }
    var indicatorVisible by remember { mutableStateOf(false) }
    val theme = LocalStandByTheme.current
    var lastInteraction by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    var activityExitVisible by remember { mutableStateOf(false) }
    val activityExit = actions.onExitPreview ?: actions.onExitStandBy
    val canExitStandBy = activityExit != null
    val exit = actions.onDismissDream ?: activityExit?.takeIf { activityExitVisible }
    val duration = motionMs(settings)
    var exitWidth by remember { androidx.compose.runtime.mutableIntStateOf(0) }

    LaunchedEffect(lastInteraction, canExitStandBy) {
        if (canExitStandBy && lastInteraction != 0L) {
            activityExitVisible = true
            delay(5_000L)
        }
        activityExitVisible = false
    }

    LaunchedEffect(pagerState.isScrollInProgress, pagerState.currentPage) {
        indicatorVisible = true
        if (!pagerState.isScrollInProgress) {
            delay(1_100L)
            indicatorVisible = false
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().pointerInput(canExitStandBy) {
            if (canExitStandBy) awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    if (event.changes.any { it.pressed || it.previousPressed }) {
                        lastInteraction = SystemClock.uptimeMillis()
                    }
                }
            }
        },
    ) {
        BurnInContainer((settings.displayProtection.enabled || settings.burnInProtection) && editingStack == null && !editingClock) {
            Column {
                StatusStrip(
                    settings, charging, weather, pagerState.currentPage,
                    onTrackClick = {
                        val column = settings.musicColumn(StandByPage.entries[pagerState.currentPage])
                        if (column != null) {
                            musicRequests.tryEmit(column)
                        } else {
                            scope.launch {
                                pagerState.openMusic(StandByPage.MUSIC.ordinal, duration)
                            }
                        }
                    },
                    exitWidth = with(LocalDensity.current) { exitWidth.toDp() },
                )
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = editingStack == null && !editingClock,
                ) { page ->
                    when (StandByPage.entries[page]) {
                        StandByPage.WIDGETS -> DualWidgetPage(
                            settings, nextAlarm, weather, actions.onActiveWidgetChanged, musicRequests,
                        ) {
                            editingStack = it
                        }
                        StandByPage.CLOCK -> FullClockPage(settings, nextAlarm) { editingClock = true }
                        StandByPage.MUSIC -> CompactMusicWidget(fullScreen = true)
                        StandByPage.CALENDAR -> CalendarPage(settings = settings, nextAlarm = nextAlarm, weather = weather)
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = indicatorVisible && editingStack == null && !editingClock,
            enter = fadeIn(tween(motionMs(settings))),
            exit = fadeOut(tween(motionMs(settings))),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                repeat(pagerState.pageCount) { index ->
                    Box(
                        Modifier
                            .size(if (index == pagerState.currentPage) 6.dp else 4.dp)
                            .alpha(if (index == pagerState.currentPage) 0.7f else 0.24f)
                            .background(theme.accent, CircleShape)
                    )
                }
            }
        }

        // Measure the animated bounds, including the end inset, so the track follows the
        // button even when the label, font scale or direction changes mid-transition.
        Box(Modifier.align(Alignment.TopEnd).onSizeChanged { exitWidth = it.width }) {
            androidx.compose.animation.AnimatedVisibility(
                visible = exit != null,
                enter = expandHorizontally(tween(duration), expandFrom = Alignment.Start) + fadeIn(tween(duration)),
                exit = shrinkHorizontally(tween(duration), shrinkTowards = Alignment.Start) + fadeOut(tween(duration)),
            ) {
                StandByExitButton(
                    onClick = { exit?.invoke() },
                    modifier = Modifier.padding(end = 8.dp),
                    background = theme.background,
                    foreground = theme.primary,
                    label = stringResource(
                        if (actions.onDismissDream != null) R.string.exit_dream_label
                        else R.string.exit_standby_label,
                    ),
                )
            }
        }

        AnimatedVisibility(
            visible = editingStack != null,
            enter = fadeIn(tween(motionMs(settings))) + androidx.compose.animation.slideInVertically(tween(motionMs(settings))) { it / 6 },
            exit = fadeOut(tween(motionMs(settings))),
        ) {
            editingStack?.let { column ->
                StackEditor(
                    selectedColumn = column,
                    settings = settings,
                    onToggleWidget = actions.onToggleWidget ?: { _, _ -> },
                    onMoveWidget = actions.onMoveWidget ?: { _, _, _ -> },
                    onClockStyleChanged = actions.onClockWidgetStyleChanged ?: {},
                    onDateStyleChanged = actions.onDateWidgetStyleChanged ?: {},
                    onSelectColumn = { editingStack = it },
                    onDone = { editingStack = null },
                )
            }
        }

        AnimatedVisibility(
            visible = editingClock,
            enter = fadeIn(tween(motionMs(settings))) + androidx.compose.animation.slideInVertically(tween(motionMs(settings))) { it / 6 },
            exit = fadeOut(tween(motionMs(settings))),
        ) {
            ClockCustomizer(
                preview = com.mrbastim.standbymode.ui.StandByUiState(settings, charging, true, nextAlarm, weather),
                settings = settings,
                actions = actions,
                onDone = { editingClock = false },
            )
        }
    }
}

@Composable
internal fun StandByExitButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = androidx.compose.material3.MaterialTheme.colorScheme.surface,
    foreground: Color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
    label: String = stringResource(R.string.exit_dream_label),
) {
    TextButton(
        onClick = onClick,
        modifier = modifier
            .semantics { contentDescription = label },
        colors = ButtonDefaults.textButtonColors(
            containerColor = background.copy(alpha = 0.82f),
            contentColor = foreground,
        ),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Canvas(Modifier.size(12.dp)) {
                val inset = 2.dp.toPx()
                val stroke = 1.5.dp.toPx()
                drawLine(foreground, Offset(inset, inset), Offset(size.width - inset, size.height - inset),
                    stroke, StrokeCap.Round)
                drawLine(foreground, Offset(size.width - inset, inset), Offset(inset, size.height - inset),
                    stroke, StrokeCap.Round)
            }
            Text(stringResource(R.string.exit_dream), modifier = Modifier.clearAndSetSemantics {})
        }
    }
}

@Preview(
    name = "Экран ожидания",
    locale = "ru",
    device = "spec:width=915dp,height=412dp,dpi=240",
)
@Composable
private fun StandByDisplayPreview() {
    StandByDisplay(
        settings = StandBySettings(weatherEnabled = true),
        charging = ChargingState(
            isCharging = true,
            batteryPercent = 82,
            source = com.mrbastim.standbymode.system.ChargingSource.AC,
        ),
        nextAlarm = NextAlarmState(
            triggerAtMillis = System.currentTimeMillis() + 3_600_000L,
        ),
        weather = WeatherState(
            enabled = true,
            temperatureCelsius = 18.0,
            apparentTemperatureCelsius = 17.0,
            windSpeedKmh = 12.0,
            kind = WeatherKind.PARTLY_CLOUDY,
            isDay = true,
        ),
    )
}

@OptIn(ExperimentalFoundationApi::class)
internal suspend fun PagerState.openMusic(index: Int, duration: Int) {
    if (duration == 0) scrollToPage(index)
    else animateScrollToPage(index, animationSpec = tween(duration))
}

internal fun StandBySettings.musicColumn(page: StandByPage): WidgetColumn? = when {
    page != StandByPage.WIDGETS -> null
    StandByWidgetType.MUSIC in rightWidgets -> WidgetColumn.RIGHT
    StandByWidgetType.MUSIC in leftWidgets -> WidgetColumn.LEFT
    else -> null
}
