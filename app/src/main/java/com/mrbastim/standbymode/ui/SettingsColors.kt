package com.mrbastim.standbymode.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mrbastim.standbymode.R
import com.mrbastim.standbymode.data.settings.ClockColor
import com.mrbastim.standbymode.data.settings.HomePalette
import com.mrbastim.standbymode.data.settings.StandBySettings
import com.mrbastim.standbymode.data.settings.StandByThemeId
import com.mrbastim.standbymode.ui.standby.resolveStandByTheme

@Composable
internal fun homeThemeName(theme: StandByThemeId): String =
    if (theme == StandByThemeId.CLASSIC) stringResource(R.string.home_monochrome)
    else LocalContext.current.localizedLabel(theme)

internal fun homeColorScheme(palette: HomePalette): ColorScheme {
    val tokens = resolveStandByTheme(StandBySettings(
        dayTheme = palette.theme,
        customBackground = palette.background,
        customPrimary = palette.primary,
        customSecondary = palette.secondary,
        customAccent = palette.accent,
    ))
    val mono = palette.theme == StandByThemeId.CLASSIC
    val background = if (mono) Color.Black else tokens.background
    val crimson = palette.theme == StandByThemeId.CRIMSON_NIGHT
    val foreground = when {
        mono -> Color.White
        crimson -> Color(0xFFFFCFD1)
        else -> tokens.primary
    }
    val accent = when {
        mono -> Color.White
        crimson -> Color(0xFFFF747C)
        else -> tokens.accent
    }
    val surface = if (mono) Color.Black else lerp(background, foreground, 0.09f)
    val scheme = if (tokens.isLight) lightColorScheme() else darkColorScheme()
    return scheme.copy(
        primary = accent,
        onPrimary = if (accent.luminance() > 0.179f) Color.Black else Color.White,
        background = background,
        onBackground = foreground,
        surface = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surface,
        surfaceTint = accent,
        onSurface = foreground,
        surfaceVariant = lerp(background, foreground, 0.22f),
        onSurfaceVariant = when {
            mono -> Color(0xFFBDBDBD)
            crimson -> Color(0xFFE6A5A9)
            else -> tokens.secondary
        },
        outline = lerp(background, foreground, 0.55f),
        outlineVariant = lerp(background, foreground, 0.25f),
        secondaryContainer = lerp(background, accent, 0.28f),
        onSecondaryContainer = foreground,
    )
}

@Composable
internal fun HomeColorPicker(palette: HomePalette, change: (HomePalette) -> Unit) {
    SettingsCard {
        StandByThemeId.entries.forEach { theme ->
            val selected = theme == palette.theme
            val colors = homeColorScheme(palette.copy(theme = theme))
            Row(
                Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton) {
                    change(palette.copy(theme = theme))
                }.heightIn(min = 56.dp).padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RadioButton(selected, onClick = null)
                Text(homeThemeName(theme), Modifier.weight(1f))
                listOf(colors.background, colors.onSurface, colors.primary).forEach { color ->
                    Box(Modifier.size(20.dp).background(color, CircleShape)
                        .border(1.dp, Color.Gray, CircleShape))
                }
            }
        }
    }
    if (palette.theme == StandByThemeId.CUSTOM) {
        SettingsCard {
            Swatches(stringResource(R.string.background), palette.background,
                listOf(0xFF000000, 0xFF020B18, 0xFF160C07, 0xFF00120A, 0xFF171717)) {
                change(palette.copy(background = it))
            }
            Swatches(stringResource(R.string.primary_color), palette.primary,
                listOf(0xFFFFFFFF, 0xFFEAF5FF, 0xFFFFD7A3, 0xFFE8E4D8, 0xFFEAD8FF)) {
                change(palette.copy(primary = it))
            }
            Swatches(stringResource(R.string.secondary_color), palette.secondary,
                listOf(0xFFBDBDBD, 0xFF92B6DA, 0xFFD59C77, 0xFF95BA9C, 0xFFB9A1D4)) {
                change(palette.copy(secondary = it))
            }
            Swatches(stringResource(R.string.accent_color), palette.accent,
                listOf(0xFFFFFFFF) + ClockColor.entries.drop(1).map { it.argb }) {
                change(palette.copy(accent = it))
            }
        }
    }
}

@Composable
internal fun StandbyColorPicker(title: Int, value: ClockColor, change: (ClockColor) -> Unit) {
    val context = LocalContext.current
    Swatches(stringResource(title) + " · " + context.localizedLabel(value), value.argb,
        ClockColor.entries.map { it.argb },
        name = { argb -> context.localizedLabel(ClockColor.entries.first { it.argb == argb }) },
    ) { argb -> change(ClockColor.entries.first { it.argb == argb }) }
}

@Composable
private fun Swatches(
    label: String,
    selected: Long,
    colors: List<Long>,
    name: (Long) -> String = { "#" + it.toString(16).takeLast(6) },
    select: (Long) -> Unit,
) {
    Text(label, Modifier.padding(top = 14.dp))
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
        colors.forEach { argb ->
            Box(
                Modifier.size(48.dp).semantics { contentDescription = name(argb) }
                    .selectable(argb == selected, role = Role.RadioButton) { select(argb) },
                contentAlignment = Alignment.Center,
            ) {
                if (argb == selected) {
                    Box(Modifier.size(40.dp).border(2.dp, MaterialTheme.colorScheme.onSurface, CircleShape))
                }
                Box(Modifier.size(30.dp).background(Color(argb), CircleShape)
                    .border(1.dp, Color.Gray, CircleShape), contentAlignment = Alignment.Center) {
                    if (argb == 0L) ThemeResetIcon()
                }
            }
        }
    }
}

@Composable
private fun ThemeResetIcon() {
    val tint = MaterialTheme.colorScheme.onSurface
    Canvas(Modifier.size(20.dp)) {
        val radius = size.minDimension * 0.33f
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 300f,
            useCenter = false,
            topLeft = center - Offset(radius, radius),
            size = Size(radius * 2, radius * 2),
            style = stroke,
        )
        val tip = center - Offset(radius, 0f)
        val arm = radius * 0.38f
        drawLine(tint, tip, tip + Offset(-arm, -arm), stroke.width, StrokeCap.Round)
        drawLine(tint, tip, tip + Offset(arm, -arm), stroke.width, StrokeCap.Round)
    }
}
