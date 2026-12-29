package com.mrbastim.standbymode.ui.standby

import androidx.compose.foundation.clickable
import com.mrbastim.standbymode.data.settings.StandByPage
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mrbastim.standbymode.R
import com.mrbastim.standbymode.data.settings.*
import com.mrbastim.standbymode.data.weather.WeatherState
import com.mrbastim.standbymode.system.ChargingState
import com.mrbastim.standbymode.system.MusicRepository
import com.mrbastim.standbymode.system.MusicState
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
internal fun motionMs(settings: StandBySettings): Int = when {
    LocalAmbientMode.current || settings.strip.motion == Motion.OFF -> 0
    settings.strip.motion == Motion.MINIMAL -> 100
    else -> 260
}

internal fun StandBySettings.showsWidget(page: Int, type: StandByWidgetType): Boolean =
    page == 0 && (
        resolveActiveWidget(visibleWidgets(leftWidgets, showNextAlarm), leftActiveWidget) == type ||
            resolveActiveWidget(visibleWidgets(rightWidgets, showNextAlarm), rightActiveWidget) == type
        )

@Composable
internal fun StatusStrip(
    settings: StandBySettings,
    charging: ChargingState,
    weather: WeatherState,
    page: Int,
    previewTrack: Boolean = false,
    exitWidth: Dp = 0.dp,
    onTrackClick: (() -> Unit)? = null,
) {
    val theme = LocalStandByTheme.current
    val options = settings.strip
    val duration = motionMs(settings)
    BoxWithConstraints(
        Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp + exitWidth).height(36.dp),
    ) {
        val trackMaxWidth = maxWidth * 0.4f
        Row(
            Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (options.battery != BatteryDisplay.HIDDEN) {
                val value = charging.batteryPercent.coerceIn(0, 100)
                val capsule = options.battery == BatteryDisplay.CAPSULE
                val label = stringResource(if (charging.isCharging) R.string.widget_charging else R.string.widget_battery)
                Box(Modifier.clearAndSetSemantics { contentDescription = "$label $value%" }
                    .then(if (capsule) Modifier.clip(CircleShape).background(theme.primary.copy(alpha = .55f))
                        else Modifier), contentAlignment = Alignment.Center) {
                    if (capsule) Box(Modifier.matchParentSize().drawBehind {
                        drawRect(theme.primary, size = size.copy(width = size.width * value / 100f))
                    })
                    Text((if (charging.isCharging) "ϟ " else "") + value,
                        Modifier.padding(horizontal = if (capsule) 5.dp else 0.dp),
                        color = if (capsule) theme.background else theme.primary,
                        fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 14.sp,
                        letterSpacing = if (capsule) (-0.5).sp else 0.sp, maxLines = 1)
                }
            }
            val showTime = page == StandByPage.MUSIC.ordinal || page == 2 || page == 0 && !settings.showsWidget(page, StandByWidgetType.CLOCK)
            val report = if (options.weather.inStrip(page) && !settings.showsWidget(page, StandByWidgetType.WEATHER)) {
                weather.temperatureCelsius?.let { weatherGlyph(weather.kind, weather.isDay) + " " + it.roundToInt() + "°" }
            } else null
            if (options.weather == WeatherDisplay.STRIP) {
                // The forecast stays visible across pages. Grow only the clock slot.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AnimatedVisibility(
                        visible = showTime,
                        enter = expandHorizontally(tween(duration), expandFrom = Alignment.Start) + fadeIn(tween(duration)),
                        exit = shrinkHorizontally(tween(duration), shrinkTowards = Alignment.Start) + fadeOut(tween(duration)),
                    ) {
                        Box(Modifier.padding(end = if (report != null) 12.dp else 0.dp)) {
                            StripClock(settings.use24HourClock)
                        }
                    }
                    StripText(report.orEmpty(), duration, Alignment.CenterStart, "Weather")
                }
            } else {
                TimeAndWeather(showTime, report, settings.use24HourClock, duration)
            }
            Spacer(Modifier.weight(1f))
            val track = if (options.music && page != StandByPage.MUSIC.ordinal && !settings.showsWidget(page, StandByWidgetType.MUSIC) && !LocalInspectionMode.current) {
                val context = LocalContext.current
                val repository = remember(context) { MusicRepository(context) }
                val music by repository.state.collectAsStateWithLifecycle(initialValue = MusicState())
                music.stripTrack(if (previewTrack) stringResource(R.string.strip_sample) else "")
            } else ""
            StripText(track, duration, Alignment.CenterEnd, "Track",
                Modifier.widthIn(max = trackMaxWidth).then(
                    if (track.isNotBlank() && onTrackClick != null) Modifier.clickable(onClick = onTrackClick)
                    else Modifier
                ))
        }
    }
}

@Composable
private fun StripClock(use24Hour: Boolean) {
    val pattern = if (use24Hour) "HH:mm" else "h:mm a"
    Text(rememberStandByTime(false).format(DateTimeFormatter.ofPattern(pattern)),
        color = LocalStandByTheme.current.secondary, fontSize = 15.sp, lineHeight = 19.sp, maxLines = 1)
}

// Animate the entire group. The outgoing forecast keeps its original position
// while the calendar clock takes over. Minute ticks do not change the target.
@Composable
private fun TimeAndWeather(showTime: Boolean, report: String?, use24Hour: Boolean, duration: Int) {
    val color = LocalStandByTheme.current.secondary
    AnimatedContent(
        targetState = showTime to report,
        contentAlignment = Alignment.CenterStart,
        transitionSpec = {
            val replacing = (initialState.first || initialState.second != null) &&
                (targetState.first || targetState.second != null)
            val fade = if (replacing) duration / 2 else duration
            val slide = duration > 100 && !replacing
            val enter = fadeIn(tween(fade, delayMillis = duration - fade)) +
                slideInVertically(tween(duration)) { if (slide) it / 5 else 0 }
            val leave = fadeOut(tween(fade)) + slideOutVertically(tween(duration)) { if (slide) -it / 5 else 0 }
            (enter togetherWith leave).using(null)
        },
        label = "Time and weather",
    ) { (clock, forecast) ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (clock) StripClock(use24Hour)
            if (forecast != null) {
                Text(forecast, color = color, fontSize = 15.sp, lineHeight = 19.sp, maxLines = 1)
            }
        }
    }
}

// Keep the transition mounted when a duplicate widget takes over or playback stops.
// The exit button alone controls horizontal motion, including during a track change.
@Composable
private fun StripText(
    value: String, duration: Int, alignment: Alignment, label: String, modifier: Modifier = Modifier,
) {
    val color = LocalStandByTheme.current.secondary
    AnimatedContent(
        modifier = modifier,
        targetState = value,
        contentAlignment = alignment,
        label = label,
        transitionSpec = {
            val slide = duration > 100 && (initialState.isEmpty() || targetState.isEmpty())
            val enter = fadeIn(tween(duration)) + slideInVertically(tween(duration)) { if (slide) it / 5 else 0 }
            val leave = fadeOut(tween(duration)) + slideOutVertically(tween(duration)) { if (slide) -it / 5 else 0 }
            (enter togetherWith leave).using(null)
        },
    ) { text ->
        if (text.isNotEmpty()) {
            Text(text, color = color, fontSize = 15.sp, lineHeight = 19.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

internal fun MusicState.stripTrack(sample: String = ""): String {
    val name = if (isPlaying) listOf(title, artist).filter { it.isNotBlank() }.joinToString(" · ") else ""
    return (name.ifBlank { sample }).let { if (it.isBlank()) "" else "♫  $it" }
}

@Composable
internal fun StripControls(options: StripOptions, change: (StripOptions) -> Unit) {
    val hide = stringResource(R.string.studio_hide)
    Column(Modifier.padding(vertical = 12.dp)) {
        OptionRow(stringResource(R.string.widget_battery), listOf(stringResource(R.string.studio_capsule),
            stringResource(R.string.studio_number), hide), options.battery.ordinal) {
            change(options.copy(battery = BatteryDisplay.entries[it]))
        }
        StripSwitch(stringResource(R.string.calendar_weather), options.weather.calendar) {
            change(options.copy(weather = options.weather.withPlacement(calendar = it)))
        }
        StripSwitch(stringResource(R.string.strip_weather), options.weather.strip) {
            change(options.copy(weather = options.weather.withPlacement(strip = it)))
        }
        StripSwitch(stringResource(R.string.widget_music), options.music) {
            change(options.copy(music = it))
        }
        val context = LocalContext.current
        if (options.music && !LocalInspectionMode.current) {
            var access by remember(context) {
                mutableStateOf(androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context)
                    .contains(context.packageName))
            }
            androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                access = androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(context)
                    .contains(context.packageName)
            }
            if (!access) {
                Text(stringResource(R.string.strip_access_hint), Modifier.padding(bottom = 10.dp),
                    fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                com.mrbastim.standbymode.ui.SettingsOutlineButton(onClick = {
                    try {
                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: android.content.ActivityNotFoundException) {
                        android.widget.Toast.makeText(context, R.string.music_settings_unavailable, android.widget.Toast.LENGTH_SHORT).show()
                    }
                }) { Text(stringResource(R.string.music_grant_access)) }
            }
        }
        Spacer(Modifier.height(16.dp))
        OptionRow(stringResource(R.string.studio_motion), listOf(stringResource(R.string.studio_off),
            stringResource(R.string.studio_minimal), stringResource(R.string.studio_smooth)), options.motion.ordinal) {
            change(options.copy(motion = Motion.entries[it]))
        }
    }
}

@Composable
internal fun OptionRow(title: String, labels: List<String>, index: Int, select: (Int) -> Unit) {
    Text(title, fontSize = 16.sp, lineHeight = 21.sp)
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(6.dp)) {
        labels.forEachIndexed { i, label ->
            FilterChip(selected = i == index, onClick = { select(i) }, label = { Text(label, fontSize = 13.sp, lineHeight = 18.sp) })
        }
    }
}

@Composable
private fun StripSwitch(title: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = change)
        .padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f).padding(end = 12.dp), fontSize = 16.sp)
        Switch(checked, onCheckedChange = null)
    }
}
