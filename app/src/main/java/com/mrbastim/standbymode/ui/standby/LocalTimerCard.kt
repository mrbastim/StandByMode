package com.mrbastim.standbymode.ui.standby

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrbastim.standbymode.R
import com.mrbastim.standbymode.data.settings.StandByThemeId
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LocalTimerCard(
    mode: TimerMode,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    hideControls: Boolean = false,
    clockScale: Float? = null,
) {
    val context = LocalContext.current
    val store = remember(context.applicationContext) { LocalTimerStore.get(context) }
    val sessions by store.state.collectAsState()
    val session = sessions.getValue(mode)
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(mode, session) {
        now = SystemClock.elapsedRealtime()
        while (session.running(mode, now)) {
            delay(1_000L - now % 1_000L)
            now = SystemClock.elapsedRealtime()
        }
    }
    val theme = LocalStandByTheme.current
    val finished = session.finished(mode, now)
    val running = session.running(mode, now)
    val title = stringResource(when (mode) {
        TimerMode.TIMER -> R.string.widget_timer
        TimerMode.POMODORO -> if (session.breakPhase) R.string.pomodoro_break else R.string.pomodoro_focus
        TimerMode.STOPWATCH -> R.string.widget_stopwatch
    })
    val toolTitle = if (mode == TimerMode.POMODORO) {
        stringResource(R.string.widget_pomodoro) + " · " + title
    } else title
    val value = timerText(session.displayedMillis(mode, now), mode != TimerMode.STOPWATCH)
    val primaryLabel = stringResource(when {
        finished && mode == TimerMode.POMODORO -> R.string.timer_next_phase
        running -> R.string.timer_pause
        else -> R.string.timer_start
    })
    val canAdjust = mode == TimerMode.TIMER && session.startedAtMillis < 0L && session.accumulatedMillis == 0L

    val originalButtonSize = clockScale?.let { (24f * it).coerceAtLeast(24f) } ?: 36f
    val buttonSize = if (clockScale != null) 1.2f * originalButtonSize else originalButtonSize
    val minimumTouchSize = if (clockScale != null) 56f else 48f
    val touchSize = maxOf(minimumTouchSize, buttonSize).dp
    val spacing = if (clockScale != null) 8.dp else 2.dp
    val controls: @Composable (Int) -> Unit = { buttonsPerRow ->
        FlowRow(
            modifier = if (clockScale != null) Modifier.fillMaxWidth() else Modifier,
            horizontalArrangement = Arrangement.spacedBy(spacing, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(spacing),
            maxItemsInEachRow = buttonsPerRow,
        ) {
            if (mode == TimerMode.TIMER) {
                TimerControl(TimerIcon.MINUS, stringResource(R.string.timer_minus_minute),
                    enabled = canAdjust && session.durationMillis > 60_000L,
                    visualSize = buttonSize, minimumTouchSize = minimumTouchSize) {
                    store.update(mode) { current, _ -> current.adjustTimer(-1) }
                }
                TimerControl(TimerIcon.PLUS, stringResource(R.string.timer_plus_minute),
                    enabled = canAdjust && session.durationMillis < 10_800_000L,
                    visualSize = buttonSize, minimumTouchSize = minimumTouchSize) {
                    store.update(mode) { current, _ -> current.adjustTimer(1) }
                }
            }
            TimerControl(
                icon = when {
                    finished && mode == TimerMode.POMODORO -> TimerIcon.NEXT
                    running -> TimerIcon.PAUSE
                    else -> TimerIcon.PLAY
                },
                label = primaryLabel,
                primary = true,
                visualSize = buttonSize,
                minimumTouchSize = minimumTouchSize,
            ) { store.update(mode) { current, tick -> current.primaryAction(mode, tick) } }
            TimerControl(TimerIcon.RESET, stringResource(R.string.timer_reset),
                enabled = session.startedAtMillis >= 0L || session.accumulatedMillis > 0L || session.breakPhase,
                visualSize = buttonSize, minimumTouchSize = minimumTouchSize) {
                store.update(mode) { current, _ -> current.reset(mode) }
            }
        }
    }
    val label = if (finished) stringResource(R.string.timer_finished) else toolTitle
    if (clockScale != null) {
        val extraRingSpacing = if (mode == TimerMode.STOPWATCH) 0.dp else 10.dp
        BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
            val buttonCount = if (mode == TimerMode.TIMER) 4 else 2
            val columns = when {
                maxWidth >= touchSize * buttonCount + spacing * (buttonCount - 1) -> buttonCount
                maxWidth >= touchSize * 2 + spacing -> 2
                else -> 1
            }
            val rows = (buttonCount + columns - 1) / columns
            val controlsHeight = touchSize * rows + spacing * (rows - 1)
            val oldCenterOffset = maxOf(61f * clockScale, 54f).dp + extraRingSpacing
            val controlsTop = oldCenterOffset - (originalButtonSize.dp + touchSize - buttonSize.dp) / 2
            val shiftUp = if (hideControls) 0.dp else {
                (controlsTop + controlsHeight + 8.dp - maxHeight / 2).coerceAtLeast(0.dp)
            }
            Text(
                label.uppercase(Locale.getDefault()),
                modifier = Modifier.offset(y = (-60f * clockScale).dp - extraRingSpacing - shiftUp),
                color = theme.secondary,
                fontSize = (10f * clockScale).sp,
                letterSpacing = (1.5f * clockScale).sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            if (mode != TimerMode.STOPWATCH) {
                TimerProgressRing(
                    session.displayedMillis(mode, now).toFloat() / session.durationMillis,
                    Modifier.offset(y = (-2f * clockScale).dp - shiftUp).size((86f * clockScale).dp),
                    (3f * clockScale).dp,
                )
            }
            Text(
                value,
                modifier = Modifier.offset(y = (-2f * clockScale).dp - shiftUp),
                color = if (finished) theme.accent else theme.clockPrimary,
                fontSize = (when {
                    mode == TimerMode.STOPWATCH -> if (value.length > 5) 18f else 27f
                    value.length > 5 -> 16f
                    else -> 19f
                } * clockScale).sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
            )
            if (!hideControls) {
                val controlsOffset = controlsTop + controlsHeight / 2 - shiftUp
                Box(Modifier.offset(y = controlsOffset)) { controls(columns) }
            }
        }
    } else {
        BoxWithConstraints(
            modifier = modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            val scale = minOf(maxWidth.value / 160f, maxHeight.value / 148f)
            val visualSize = (20f * scale).coerceIn(20f, 48f)
            val target = maxOf(48f, visualSize).dp
            val gap = 4.dp
            // Equal widget slots keep titles/rings aligned even when only the timer needs two rows.
            val buttonCount = 4
            val columns = when {
                maxWidth >= target * buttonCount + gap * (buttonCount - 1) -> buttonCount
                maxWidth >= target * 2 + gap -> 2
                else -> 1
            }
            val rows = (buttonCount + columns - 1) / columns
            val controlsHeight = target * rows + gap * (rows - 1)
            val labelSize = (8f * scale).coerceAtLeast(8f)
            val labelHeight = with(LocalDensity.current) { (labelSize * 1.5f).sp.toDp() }
            val contentGap = (8f * scale).dp
            val ringSize = minOf(
                (68f * scale).dp, maxWidth,
                (maxHeight - controlsHeight - labelHeight - contentGap * 2).coerceAtLeast(0.dp),
            )
            val widgetControls: @Composable () -> Unit = {
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(gap),
                    maxItemsInEachRow = columns,
                ) {
                    if (mode == TimerMode.TIMER) {
                        TimerControl(TimerIcon.MINUS, stringResource(R.string.timer_minus_minute),
                            enabled = canAdjust && session.durationMillis > 60_000L,
                            visualSize = visualSize) {
                            store.update(mode) { current, _ -> current.adjustTimer(-1) }
                        }
                        TimerControl(TimerIcon.PLUS, stringResource(R.string.timer_plus_minute),
                            enabled = canAdjust && session.durationMillis < 10_800_000L,
                            visualSize = visualSize) {
                            store.update(mode) { current, _ -> current.adjustTimer(1) }
                        }
                    }
                    TimerControl(
                        icon = when {
                            finished && mode == TimerMode.POMODORO -> TimerIcon.NEXT
                            running -> TimerIcon.PAUSE
                            else -> TimerIcon.PLAY
                        }, label = primaryLabel, primary = true, visualSize = visualSize,
                    ) { store.update(mode) { current, tick -> current.primaryAction(mode, tick) } }
                    TimerControl(TimerIcon.RESET, stringResource(R.string.timer_reset),
                        enabled = session.startedAtMillis >= 0L || session.accumulatedMillis > 0L || session.breakPhase,
                        visualSize = visualSize) {
                        store.update(mode) { current, _ -> current.reset(mode) }
                    }
                }
            }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.height(labelHeight).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    FittedWorldText(label.uppercase(Locale.getDefault()), labelSize, theme.secondary,
                        TextStyle(letterSpacing = (1.1f * scale).sp))
                }
                Spacer(Modifier.height(contentGap))
                Box(Modifier.size(ringSize), contentAlignment = Alignment.Center) {
                    if (mode != TimerMode.STOPWATCH) {
                        TimerProgressRing(
                            session.displayedMillis(mode, now).toFloat() / session.durationMillis,
                            Modifier.size(ringSize), (2f * scale).dp,
                        )
                    }
                    val desired = if (mode == TimerMode.STOPWATCH) 27f else 20f
                    // Ring diameter bounds both width and height, including large system fonts.
                    val textSize = minOf(desired * scale, ringSize.value * 0.3f / LocalDensity.current.fontScale)
                    FittedWorldText(value, textSize, if (finished) theme.accent else theme.clockPrimary,
                        TextStyle(fontFeatureSettings = "tnum", fontWeight = FontWeight.Light))
                }
                Spacer(Modifier.height(contentGap))
                Box(Modifier.height(controlsHeight).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    if (!hideControls) widgetControls()
                }
            }
        }
    }
}

@Composable
private fun TimerProgressRing(progress: Float, modifier: Modifier, strokeWidth: androidx.compose.ui.unit.Dp) {
    val theme = LocalStandByTheme.current
    val accent = theme.accentOverride ?: if (theme.id == StandByThemeId.CLASSIC) Color(0xFFDCB17C) else theme.accent
    val track = if (theme.id == StandByThemeId.CLASSIC) Color(0xFF202020) else theme.separator
    Canvas(modifier) {
        val stroke = Stroke(strokeWidth.toPx(), cap = StrokeCap.Round)
        // Inset half the stroke so the ring stays inside its allocated bounds.
        val inset = stroke.width / 2
        val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke.width, size.height - stroke.width)
        drawArc(track, -90f, 360f, false, topLeft = Offset(inset, inset), size = arcSize, style = stroke)
        if (progress > 0f) {
            drawArc(accent, -90f, 360f * progress.coerceIn(0f, 1f), false,
                topLeft = Offset(inset, inset), size = arcSize, style = stroke)
        }
    }
}

private enum class TimerIcon { MINUS, PLUS, PLAY, PAUSE, RESET, NEXT }

@Composable
private fun TimerControl(
    icon: TimerIcon,
    label: String,
    enabled: Boolean = true,
    primary: Boolean = false,
    visualSize: Float = 36f,
    minimumTouchSize: Float = 48f,
    onClick: () -> Unit,
) {
    val theme = LocalStandByTheme.current
    val foreground = (if (primary) theme.background else theme.primary).copy(alpha = if (enabled) 1f else 0.32f)
    Box(
        modifier = Modifier.size(maxOf(minimumTouchSize, visualSize).dp)
            .clip(CircleShape)
            .semantics { contentDescription = label }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(visualSize.dp).background(
                if (primary) (theme.accentOverride ?: theme.primary) else theme.separator.copy(alpha = if (enabled) 0.9f else 0.45f),
                CircleShape,
            ),
            contentAlignment = Alignment.Center,
        ) {
            if (icon == TimerIcon.RESET) {
                Icon(
                    painter = painterResource(R.drawable.ic_timer_reset),
                    contentDescription = null,
                    modifier = Modifier.size((visualSize * 0.67f).dp),
                    tint = foreground,
                )
            } else Canvas(Modifier.size((visualSize / 2f).dp)) {
                val w = size.width
                val h = size.height
                val stroke = 1.7.dp.toPx()
                fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
                    drawLine(foreground, Offset(x1*w,y1*h), Offset(x2*w,y2*h), stroke, StrokeCap.Round)
                when (icon) {
                    TimerIcon.MINUS -> line(.2f,.5f,.8f,.5f)
                    TimerIcon.PLUS -> { line(.2f,.5f,.8f,.5f); line(.5f,.2f,.5f,.8f) }
                    TimerIcon.PAUSE -> { line(.35f,.22f,.35f,.78f); line(.65f,.22f,.65f,.78f) }
                    TimerIcon.PLAY, TimerIcon.NEXT -> {
                        val triangle = Path().apply {
                            moveTo(w*.28f,h*.18f); lineTo(w*.76f,h*.5f); lineTo(w*.28f,h*.82f); close()
                        }
                        drawPath(triangle, foreground)
                        if (icon == TimerIcon.NEXT) line(.82f,.22f,.82f,.78f)
                    }
                    TimerIcon.RESET -> Unit
                }
            }
        }
    }
}

internal fun timerText(millis: Long, countdown: Boolean): String {
    val seconds = if (countdown) (millis.coerceAtLeast(0L) + 999L) / 1_000L else millis.coerceAtLeast(0L) / 1_000L
    val hours = seconds / 3600L
    return if (hours > 0L) String.format(Locale.ROOT, "%02d:%02d:%02d", hours, seconds / 60L % 60L, seconds % 60L)
    else String.format(Locale.ROOT, "%02d:%02d", seconds / 60L, seconds % 60L)
}
