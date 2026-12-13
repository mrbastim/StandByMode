package com.mrbastim.standbymode.ui.standby

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import com.mrbastim.standbymode.ui.StandByUiState
import com.mrbastim.standbymode.data.settings.BackgroundStyle
import com.mrbastim.standbymode.data.settings.TypographyStyle
import com.mrbastim.standbymode.data.settings.retired
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mrbastim.standbymode.data.settings.BatteryDisplay
import com.mrbastim.standbymode.data.settings.Motion
import com.mrbastim.standbymode.data.settings.ClockColor
import com.mrbastim.standbymode.data.settings.ClockAccessory
import com.mrbastim.standbymode.data.settings.ClockAccessorySide
import com.mrbastim.standbymode.data.settings.ClockFace
import com.mrbastim.standbymode.data.settings.ClockWidgetStyle
import com.mrbastim.standbymode.data.settings.DateWidgetStyle
import com.mrbastim.standbymode.data.settings.StandByThemeId
import com.mrbastim.standbymode.data.settings.StandBySettings
import com.mrbastim.standbymode.data.settings.StandByWidgetType
import com.mrbastim.standbymode.data.settings.WidgetColumn
import com.mrbastim.standbymode.R
import com.mrbastim.standbymode.ui.localizedLabel

@Composable
fun StackEditor(
    selectedColumn: WidgetColumn,
    settings: StandBySettings,
    onToggleWidget: (WidgetColumn, StandByWidgetType) -> Unit,
    onMoveWidget: (WidgetColumn, Int, Int) -> Unit,
    onClockStyleChanged: (ClockWidgetStyle) -> Unit,
    onDateStyleChanged: (DateWidgetStyle) -> Unit,
    onSelectColumn: (WidgetColumn) -> Unit,
    onDone: () -> Unit,
) {
    var addingWidget by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val theme = LocalStandByTheme.current
    val selectedWidgets = if (selectedColumn == WidgetColumn.LEFT) {
        settings.leftWidgets
    } else {
        settings.rightWidgets
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.background.copy(alpha = 0.98f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            StackPreview(
                title = stringResource(R.string.left).uppercase(),
                selected = selectedColumn == WidgetColumn.LEFT,
                widgets = settings.leftWidgets,
                onClick = {
                    addingWidget = false
                    onSelectColumn(WidgetColumn.LEFT)
                },
                modifier = Modifier.weight(0.72f),
            )
            StackPreview(
                title = stringResource(R.string.right).uppercase(),
                selected = selectedColumn == WidgetColumn.RIGHT,
                widgets = settings.rightWidgets,
                onClick = {
                    addingWidget = false
                    onSelectColumn(WidgetColumn.RIGHT)
                },
                modifier = Modifier.weight(0.72f),
            )
            Column(
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight()
                    .padding(start = 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            stringResource(
                                R.string.stack_title,
                                stringResource(
                                    if (selectedColumn == WidgetColumn.LEFT) R.string.left else R.string.right
                                ).uppercase(),
                            ),
                            color = theme.secondary,
                            fontSize = 11.sp,
                            letterSpacing = 2.sp,
                        )
                        Text(stringResource(R.string.widgets), color = theme.primary, fontSize = 26.sp)
                    }
                    TextButton(onClick = onDone) { Text(stringResource(R.string.done), color = theme.accent) }
                }

                // Keep Add/Back and Done reachable even with every widget in the stack.
                val availableWidgets = StandByWidgetType.entries.filterNot {
                    it.retired || it in selectedWidgets || (!settings.showNextAlarm && it == StandByWidgetType.NEXT_ALARM)
                }
                TextButton(
                    onClick = { addingWidget = !addingWidget },
                    enabled = addingWidget || availableWidgets.isNotEmpty(),
                ) {
                    Text(
                        stringResource(if (addingWidget) R.string.back_to_stack else R.string.add_widget),
                        color = theme.accent,
                    )
                }
                androidx.compose.runtime.key(selectedColumn, addingWidget) {
                    Column(
                        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    ) {
                        if (addingWidget) {
                            if (availableWidgets.isEmpty()) {
                                Text(stringResource(R.string.all_widgets_added), color = theme.secondary, fontSize = 14.sp)
                            }
                            availableWidgets.forEach { widget ->
                                TextButton(onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onToggleWidget(selectedColumn, widget)
                                }, modifier = Modifier.fillMaxWidth()) {
                                    Text(context.localizedLabel(widget), color = theme.primary, fontSize = 15.sp)
                                }
                            }
                        } else {
                        selectedWidgets.forEachIndexed { index, widget ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    context.localizedLabel(widget),
                                    modifier = Modifier.weight(1f),
                                    color = theme.primary,
                                    fontSize = 15.sp,
                                )
                                when (widget) {
                                    StandByWidgetType.CLOCK -> StyleAction(context.localizedLabel(settings.clockWidgetStyle)) {
                                        onClockStyleChanged(settings.clockWidgetStyle.next())
                                    }
                                    StandByWidgetType.DATE -> StyleAction(context.localizedLabel(settings.dateWidgetStyle)) {
                                        onDateStyleChanged(settings.dateWidgetStyle.next())
                                    }
                                    else -> Unit
                                }
                                EditorAction("↑", context.getString(R.string.move_widget_up, context.localizedLabel(widget)), enabled = index > 0) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onMoveWidget(selectedColumn, index, index - 1)
                                }
                                EditorAction("↓", context.getString(R.string.move_widget_down, context.localizedLabel(widget)), enabled = index < selectedWidgets.lastIndex) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onMoveWidget(selectedColumn, index, index + 1)
                                }
                                EditorAction("−", context.getString(R.string.remove_widget, context.localizedLabel(widget)), enabled = selectedWidgets.size > 1) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onToggleWidget(selectedColumn, widget)
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }
}

private inline fun <reified T : Enum<T>> T.next(): T {
    val values = enumValues<T>()
    return values[(ordinal + 1) % values.size]
}

@Composable
private fun StyleAction(label: String, onClick: () -> Unit) {
    val theme = LocalStandByTheme.current
    Text(
        text = label,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp),
        color = theme.accent,
        fontSize = 10.sp,
        maxLines = 1,
    )
}

@Composable
private fun StackPreview(
    title: String,
    selected: Boolean,
    widgets: List<StandByWidgetType>,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val theme = LocalStandByTheme.current
    val context = LocalContext.current
    Column(
        modifier = modifier
            .fillMaxHeight()
            .alpha(if (selected) 1f else 0.42f)
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) theme.accent.copy(alpha = 0.65f) else Color.Transparent,
                shape = RoundedCornerShape(26.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, color = theme.secondary, fontSize = 10.sp, letterSpacing = 2.sp)
        Spacer(Modifier.size(12.dp))
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                widgets.joinToString("\n") { context.localizedLabel(it) },
                color = theme.primary,
                fontSize = 13.sp,
                lineHeight = 22.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun EditorAction(
    label: String,
    accessibilityLabel: String,
    enabled: Boolean,
    action: () -> Unit,
) {
    val theme = LocalStandByTheme.current
    Text(
        text = label,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .semantics { contentDescription = accessibilityLabel }
            .clickable(enabled = enabled, role = Role.Button, onClick = action)
            .padding(horizontal = 8.dp, vertical = 5.dp)
            .alpha(if (enabled) 0.9f else 0.18f),
        color = theme.icon,
        fontSize = 18.sp,
    )
}

@Composable
fun ClockCustomizer(preview: StandByUiState, settings: StandBySettings, actions: StandByActions, onDone: () -> Unit) {
    var dayTheme by remember { mutableStateOf(settings.dayTheme) }
    var nightTheme by remember { mutableStateOf(settings.nightTheme) }
    var editingNight by remember { mutableStateOf(settings.nightMode) }
    var customBackground by remember { mutableLongStateOf(settings.customBackground) }
    var customPrimary by remember { mutableLongStateOf(settings.customPrimary) }
    var customSecondary by remember { mutableLongStateOf(settings.customSecondary) }
    var customAccent by remember { mutableLongStateOf(settings.customAccent) }
    val previewSettings = settings.copy(
        nightMode = editingNight,
        dayTheme = dayTheme,
        nightTheme = nightTheme,
        customBackground = customBackground,
        customPrimary = customPrimary,
        customSecondary = customSecondary,
        customAccent = customAccent,
    )

    StandByThemeProvider(previewSettings) {
        ClockCustomizerContent(
            preview = preview,
            settings = previewSettings,
            editingNight = editingNight,
            selectedTheme = if (editingNight) nightTheme else dayTheme,
            onEditingNightChanged = { editingNight = it },
            onThemeSelected = { selected ->
                if (editingNight) nightTheme = selected else dayTheme = selected
            },
            onCustomBackground = { customBackground = it },
            onCustomPrimary = { customPrimary = it },
            onCustomSecondary = { customSecondary = it },
            onCustomAccent = { customAccent = it },
            actions = actions,
            onDone = {
                actions.onDayThemeChanged?.invoke(dayTheme)
                actions.onNightThemeChanged?.invoke(nightTheme)
                actions.onCustomColorsChanged?.invoke(
                    customBackground, customPrimary, customSecondary, customAccent,
                )
                onDone()
            },
        )
    }
}

@Composable
private fun ClockCustomizerContent(
    preview: StandByUiState,
    settings: StandBySettings,
    editingNight: Boolean,
    selectedTheme: StandByThemeId,
    onEditingNightChanged: (Boolean) -> Unit,
    onThemeSelected: (StandByThemeId) -> Unit,
    onCustomBackground: (Long) -> Unit,
    onCustomPrimary: (Long) -> Unit,
    onCustomSecondary: (Long) -> Unit,
    onCustomAccent: (Long) -> Unit,
    actions: StandByActions,
    onDone: () -> Unit,
) {
    val theme = LocalStandByTheme.current
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    var tab by remember { mutableStateOf(0) }
    val tabs = listOf(R.string.studio_theme, R.string.clock_face, R.string.studio_format, R.string.studio_strip)
    Column(Modifier.fillMaxSize().background(theme.background)) {
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            com.mrbastim.standbymode.ui.ClockPreview(preview.copy(settings = settings), studio = true, previewTrack = tab == 3)
        }
        var custom by remember { mutableStateOf(false) }
        Column(Modifier.fillMaxWidth().background(theme.primary.copy(alpha = .065f))
            .padding(horizontal = 16.dp, vertical = 4.dp)) {
            androidx.compose.runtime.key(tab) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically) {
                    when (tab) {
                        0 -> {
                            StudioChoice(stringResource(if (editingNight) R.string.night else R.string.day) + " ↔") {
                                onEditingNightChanged(!editingNight)
                            }
                            StandByThemeId.entries.filterNot { editingNight && it == StandByThemeId.MONO_LIGHT }.forEach { id ->
                                StudioChoice(context.localizedLabel(id), id == selectedTheme) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onThemeSelected(id)
                                    custom = id == StandByThemeId.CUSTOM
                                }
                            }
                        }
                        1 -> {
                            StudioMenu(context.localizedLabel(settings.clockFace), ClockFace.entries, settings.clockFace) {
                                actions.onClockFaceChanged?.invoke(it)
                            }
                            StudioMenu(stringResource(R.string.clock_color), ClockColor.entries, settings.clockColor) {
                                actions.onClockColorChanged?.invoke(it)
                            }
                            StudioMenu(stringResource(R.string.background), BackgroundStyle.entries, settings.backgroundStyle) {
                                actions.onBackgroundStyleChanged?.invoke(it)
                            }
                            StudioMenu(stringResource(R.string.typography), TypographyStyle.entries, settings.typographyStyle) {
                                actions.onTypographyStyleChanged?.invoke(it)
                            }
                        }
                        2 -> {
                            StudioChoice(stringResource(R.string.time_24_hour), settings.use24HourClock) {
                                actions.on24HourChanged?.invoke(!settings.use24HourClock)
                            }
                            StudioChoice(stringResource(R.string.seconds), settings.showSeconds) {
                                actions.onShowSecondsChanged?.invoke(!settings.showSeconds)
                            }
                            StudioChoice(stringResource(R.string.date), settings.showDate) {
                                actions.onShowDateChanged?.invoke(!settings.showDate)
                            }
                            StudioMenu(stringResource(R.string.clock_accessory), ClockAccessory.entries, settings.clockAccessory) {
                                actions.onClockAccessoryChanged?.invoke(it)
                            }
                            if (settings.clockAccessory != ClockAccessory.NONE) {
                                val left = settings.clockAccessorySide == ClockAccessorySide.LEFT
                                StudioChoice(stringResource(if (left) R.string.left else R.string.right) + " ↔") {
                                    actions.onClockAccessorySideChanged?.invoke(if (left) ClockAccessorySide.RIGHT else ClockAccessorySide.LEFT)
                                }
                            }
                        }
                        else -> {
                            val options = settings.strip
                            val labels = listOf(R.string.studio_capsule, R.string.studio_number, R.string.studio_hide)
                            StudioMenu(stringResource(R.string.widget_battery), BatteryDisplay.entries, options.battery,
                                label = { context.getString(labels[it.ordinal]) }) {
                                actions.onStrip(options.copy(battery = it))
                            }
                            StudioChoice(stringResource(R.string.studio_forecast), options.weather.calendar) {
                                actions.onStrip(options.copy(weather = options.weather.withPlacement(calendar = !options.weather.calendar)))
                            }
                            StudioChoice(stringResource(R.string.strip_weather), options.weather.strip) {
                                actions.onStrip(options.copy(weather = options.weather.withPlacement(strip = !options.weather.strip)))
                            }
                            StudioChoice(stringResource(R.string.widget_music), options.music) {
                                actions.onStrip(options.copy(music = !options.music))
                            }
                            val motions = listOf(R.string.studio_off, R.string.studio_minimal, R.string.studio_smooth)
                            StudioMenu(stringResource(R.string.studio_motion), Motion.entries, options.motion,
                                label = { context.getString(motions[it.ordinal]) }) {
                                actions.onStrip(options.copy(motion = it))
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState())) {
                    tabs.forEachIndexed { index, label ->
                        TextButton(onClick = { tab = index }, modifier = Modifier.semantics { selected = tab == index }) {
                            Text(stringResource(label), fontSize = 14.sp,
                                color = if (index == tab) theme.accent else theme.secondary)
                        }
                    }
                }
                TextButton(onClick = onDone) { Text(stringResource(R.string.done), color = theme.accent) }
            }
        }
        if (custom) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { custom = false },
                containerColor = theme.background,
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        CustomColorEditor(settings.customBackground, settings.customPrimary, settings.customSecondary,
                            settings.customAccent, onCustomBackground, onCustomPrimary, onCustomSecondary, onCustomAccent)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { custom = false }) { Text(stringResource(R.string.done), color = theme.accent) }
                },
            )
        }
    }
}

@Composable
private fun StudioChoice(label: String, active: Boolean = false, onClick: () -> Unit) {
    val theme = LocalStandByTheme.current
    androidx.compose.material3.OutlinedButton(
        onClick = onClick, modifier = Modifier.semantics { selected = active },
        border = androidx.compose.foundation.BorderStroke(1.dp, if (active) theme.accent else theme.primary.copy(alpha = .27f)),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 6.dp),
    ) {
        Text(label, color = if (active) theme.primary else theme.secondary, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun <T : Any> StudioMenu(title: String, items: List<T>, current: T,
    label: ((T) -> String)? = null, select: (T) -> Unit) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    Box {
        StudioChoice("$title  ▾") { open = true }
        androidx.compose.material3.DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            items.forEach { item ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text((if (current == item) "✓  " else "") + (label?.invoke(item) ?: context.localizedLabel(item))) },
                    onClick = { select(item); open = false },
                )
            }
        }
    }
}

@Composable
private fun CustomColorEditor(
    background: Long,
    primary: Long,
    secondary: Long,
    accent: Long,
    onBackground: (Long) -> Unit,
    onPrimary: (Long) -> Unit,
    onSecondary: (Long) -> Unit,
    onAccent: (Long) -> Unit,
) {
    Column {
        ColorSwatches(stringResource(R.string.background), background, darkSwatches, onBackground)
        ColorSwatches(stringResource(R.string.primary_color), primary, lightSwatches, onPrimary)
        ColorSwatches(stringResource(R.string.secondary_color), secondary, mutedSwatches, onSecondary)
        ColorSwatches(stringResource(R.string.accent_color), accent, accentSwatches, onAccent)
    }
}

@Composable
private fun ColorSwatches(label: String, selected: Long, colors: List<Long>, onSelect: (Long) -> Unit) {
    val theme = LocalStandByTheme.current
    val colorLabel = stringResource(R.string.color_accessibility_label, label)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.width(88.dp), color = theme.secondary, fontSize = 11.sp)
        colors.forEach { argb ->
            Box(Modifier.padding(horizontal = 2.dp)
                .minimumInteractiveComponentSize()
                .semantics {
                    contentDescription = colorLabel
                    this.selected = argb == selected
                }
                .size(if (argb == selected) 24.dp else 20.dp)
                .background(Color(argb), CircleShape)
                .border(1.dp, if (argb == selected) theme.primary else Color.Transparent, CircleShape)
                .clickable(role = Role.RadioButton) { onSelect(argb) })
        }
    }
}

private val darkSwatches = listOf(0xFF000000, 0xFF02050B, 0xFF100906, 0xFF000503, 0xFF171717)
private val lightSwatches = listOf(0xFFF1EDE3, 0xFFEAF5FF, 0xFFFFD7A3, 0xFFE8E4D8, 0xFFF7F7F4)
private val mutedSwatches = listOf(0xFF9D9990, 0xFF7894AE, 0xFFAA7050, 0xFF819C88, 0xFF8C78AF)
private val accentSwatches = listOf(0xFFFF9F0A, 0xFF5AC8FA, 0xFFC43C42, 0xFF3BA66B, 0xFFB06CFF)
