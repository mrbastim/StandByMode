package com.mrbastim.standbymode.ui.standby

import android.text.format.DateFormat
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrbastim.standbymode.R
import com.mrbastim.standbymode.data.settings.ClockFace
import com.mrbastim.standbymode.data.settings.StandByThemeId
import com.mrbastim.standbymode.data.settings.StandBySettings
import com.mrbastim.standbymode.ui.localizedLabel
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay
import kotlin.math.min

@Composable
internal fun WorldClockContent(settings: StandBySettings, modifier: Modifier, singleZone: Boolean = false) {
    val ambient = LocalAmbientMode.current
    val seconds = settings.showSeconds && !ambient
    var instant by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(seconds) {
        while (true) {
            instant = Instant.now()
            val interval = if (seconds) 1_000L else 60_000L
            delay(interval - System.currentTimeMillis() % interval)
        }
    }
    val times = worldClockTimes(instant, ZoneId.systemDefault(), ZoneId.of(settings.worldClockZone.zoneId))
    val locale = LocalConfiguration.current.locales[0]
    val city = LocalContext.current.localizedLabel(settings.worldClockZone).uppercase(locale)
    val remoteTitle = "$city · ${times.offsetHours} ${stringResource(R.string.world_clock_hour_short).uppercase(locale)}"
    val theme = LocalStandByTheme.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val scale = min(maxWidth.value / (if (singleZone) 160f else 320f), maxHeight.value / 148f)
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            if (!singleZone) {
                WorldTimeColumn(stringResource(R.string.local_time).uppercase(locale), times.local,
                    settings, seconds, scale, Modifier.weight(1f))
                Box(Modifier.width(0.5.dp).height((88f * scale).dp).background(if (theme.id == StandByThemeId.CLASSIC) Color(0xFF262626) else theme.separator))
            }
            WorldTimeColumn(remoteTitle, times.remote, settings, seconds, scale, Modifier.weight(1f))
        }
    }
}

@Composable
private fun WorldTimeColumn(
    title: String,
    time: ZonedDateTime,
    settings: StandBySettings,
    seconds: Boolean,
    scale: Float,
    modifier: Modifier,
) {
    val theme = LocalStandByTheme.current
    val locale = LocalConfiguration.current.locales[0]
    val typography = resolveTypography(settings, ClockFace.WORLD)
    val pattern = buildString {
        append(if (settings.use24HourClock) "HH:mm" else "h:mm")
        if (seconds) append(":ss")
    }
    val datePattern = if (locale.language == "ru") "d MMMM, EEE"
        else DateFormat.getBestDateTimePattern(locale, "dMMMMEEE")
    Column(modifier.padding(horizontal = (6f * scale).dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        FittedWorldText(title, 8f * scale, theme.secondary,
            TextStyle(letterSpacing = (1.4f * scale).sp))
        Spacer(Modifier.height((8f * scale).dp))
        FittedWorldText(time.format(DateTimeFormatter.ofPattern(pattern, locale)), 35f * scale,
            theme.clockPrimary, TextStyle(fontFamily = typography.family, fontWeight = FontWeight.Light,
                letterSpacing = typography.letterSpacing, fontFeatureSettings = "tnum"))
        if (settings.showDate) {
            Spacer(Modifier.height((3f * scale).dp))
            FittedWorldText(formatWorldDate(time, datePattern, locale), 9f * scale, theme.secondary)
        }
    }
}

/** Measure rather than truncate long city names, seconds or larger system fonts. */
@Composable
internal fun FittedWorldText(text: String, size: Float, color: Color, style: TextStyle = TextStyle.Default) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val proposed = style.copy(fontSize = size.sp)
        val width = measurer.measure(text, proposed, softWrap = false, maxLines = 1).size.width
        val available = with(density) { maxWidth.toPx() }
        val factor = min(1f, (available - 1f).coerceAtLeast(0f) / width.coerceAtLeast(1))
        val fittedStyle = style.copy(letterSpacing = if (style.letterSpacing.isSp) {
            (style.letterSpacing.value * factor).sp
        } else style.letterSpacing)
        Text(text, color = color, style = fittedStyle, fontSize = (size * factor).sp,
            textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
    }
}
