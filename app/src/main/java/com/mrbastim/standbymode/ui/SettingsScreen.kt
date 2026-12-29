package com.mrbastim.standbymode.ui

import androidx.compose.runtime.collectAsState
import com.mrbastim.standbymode.ui.standby.LocalTimerStore
import com.mrbastim.standbymode.ui.standby.TimerMode
import com.mrbastim.standbymode.data.settings.StandByPage
import androidx.activity.compose.BackHandler
import com.mrbastim.standbymode.data.settings.HomePalette
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import com.mrbastim.standbymode.ui.standby.CalendarPage
import com.mrbastim.standbymode.ui.standby.DualWidgetPage
import com.mrbastim.standbymode.ui.standby.FullClockPage
import com.mrbastim.standbymode.ui.standby.StandByThemeProvider
import com.mrbastim.standbymode.ui.standby.ThemedBackground
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.runtime.saveable.rememberSaveable
import com.mrbastim.standbymode.data.settings.DisplayProtectionSettings
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import com.mrbastim.standbymode.ui.theme.StandByTheme
import com.mrbastim.standbymode.data.settings.StandBySettings
import com.mrbastim.standbymode.system.ChargingState
import com.mrbastim.standbymode.R
import com.mrbastim.standbymode.data.settings.ClockColor
import com.mrbastim.standbymode.data.settings.ClockAccessory
import com.mrbastim.standbymode.data.settings.ClockAccessorySide
import com.mrbastim.standbymode.data.settings.ClockFace
import com.mrbastim.standbymode.data.settings.BackgroundStyle
import com.mrbastim.standbymode.data.settings.ClockWidgetStyle
import com.mrbastim.standbymode.data.settings.DateWidgetStyle
import com.mrbastim.standbymode.data.settings.ScreenTimeout
import com.mrbastim.standbymode.data.settings.StandByThemeId
import com.mrbastim.standbymode.data.settings.TypographyStyle
import com.mrbastim.standbymode.data.settings.WorldClockZone
import com.mrbastim.standbymode.system.ChargingSource

@Composable
fun SettingsScreen(
    state: StandByUiState,
    onDisplayProtectionChanged: (DisplayProtectionSettings) -> Unit = {},
    onAutomaticModeChanged: (Boolean) -> Unit,
    on24HourChanged: (Boolean) -> Unit,
    onShowSecondsChanged: (Boolean) -> Unit,
    onScreenTimeoutChanged: (ScreenTimeout) -> Unit,
    onKeepAwakeChanged: (Boolean) -> Unit,
    onClockFaceChanged: (ClockFace) -> Unit,
    onClockColorChanged: (ClockColor) -> Unit,
    onShowDateChanged: (Boolean) -> Unit,
    onShowNextAlarmChanged: (Boolean) -> Unit = {},
    onClockAccessoryChanged: (ClockAccessory) -> Unit = {},
    onClockAccessorySideChanged: (ClockAccessorySide) -> Unit = {},
    onNightModeChanged: (Boolean) -> Unit,
    onBurnInProtectionChanged: (Boolean) -> Unit,
    onDayThemeChanged: (StandByThemeId) -> Unit,
    onNightThemeChanged: (StandByThemeId) -> Unit,
    onBackgroundStyleChanged: (BackgroundStyle) -> Unit,
    onTypographyStyleChanged: (TypographyStyle) -> Unit,
    onClockWidgetStyleChanged: (ClockWidgetStyle) -> Unit,
    onDateWidgetStyleChanged: (DateWidgetStyle) -> Unit,
    onWorldClockZoneChanged: (WorldClockZone) -> Unit,
    onStrip: (com.mrbastim.standbymode.data.settings.StripOptions) -> Unit = {},
    onHomePaletteChanged: (HomePalette) -> Unit = {},
    onStandbyAccentChanged: (ClockColor) -> Unit = {},
    onPreview: () -> Unit,
    onOpenScreenSaverSettings: () -> Unit,
) {

    var page by rememberSaveable { mutableStateOf(SettingsPage.Home) }
    val context = LocalContext.current
    val protection = state.settings.displayProtection
    val goBack = {
        page = if (page == SettingsPage.Format) SettingsPage.Appearance else SettingsPage.Home
    }
    val palette = state.settings.homePalette
    val scheme = homeColorScheme(palette)
    if (page == SettingsPage.About) {
        MaterialTheme(colorScheme = scheme) { AboutScreen(onBack = goBack) }
        return
    }
    BackHandler(enabled = page != SettingsPage.Home, onBack = goBack)
    val homeScroll = rememberScrollState()
    MaterialTheme(colorScheme = scheme) {
        key(page) {
            val scroll = if (page == SettingsPage.Home) homeScroll else rememberScrollState()
            Surface(color = scheme.background, contentColor = MaterialTheme.colorScheme.onSurface) {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                        .verticalScroll(scroll).padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    if (page == SettingsPage.Home) {
                        Text(stringResource(R.string.app_name), Modifier.fillMaxWidth(), fontSize = 28.sp, fontWeight = FontWeight.Medium)
                    } else {
                        SettingsBackButton(goBack)
                        Text(stringResource(page.title), Modifier.fillMaxWidth(), fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium)
                    }
                    if (page in listOf(SettingsPage.Home, SettingsPage.Appearance, SettingsPage.Format)) {
                        ClockPreview(state, page = if (page == SettingsPage.Home) state.settings.activePage else StandByPage.CLOCK)
                    }
                    when (page) {
                        SettingsPage.Home -> {
                            Button(
                                onClick = onPreview,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scheme.primary, contentColor = scheme.onPrimary,
                                ),
                            ) {
                                Text(stringResource(R.string.preview_standby), fontSize = 17.sp)
                            }
                            SettingsCard {
                                SettingSwitch(
                                    stringResource(R.string.automatic_activation),
                                    stringResource(R.string.automatic_activation_description),
                                    state.settings.automaticModeEnabled,
                                    onAutomaticModeChanged,
                                )
                            }
                            Text(statusText(state), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                            Text(stringResource(R.string.section_appearance), Modifier.fillMaxWidth(), color = scheme.primary, fontSize = 13.sp)
                            SettingsCard {
                                PageLink(SettingsPage.Appearance, context.localizedLabel(state.settings.clockFace)) {
                                    page = SettingsPage.Appearance
                                }
                                PageLink(SettingsPage.Widgets) { page = SettingsPage.Widgets }
                            }
                            Text(stringResource(R.string.settings_colors), Modifier.fillMaxWidth(), color = scheme.primary, fontSize = 13.sp)
                            SettingsCard {
                                PageLink(SettingsPage.HomeColors, homeThemeName(palette.theme)) { page = SettingsPage.HomeColors }
                                PageLink(SettingsPage.StandbyColors, context.localizedLabel(state.settings.standbyAccent)) {
                                    page = SettingsPage.StandbyColors
                                }
                            }
                            Text(stringResource(R.string.settings_display), Modifier.fillMaxWidth(), color = scheme.primary, fontSize = 13.sp)
                            SettingsCard {
                                PageLink(SettingsPage.Protection) { page = SettingsPage.Protection }
                                PageLink(SettingsPage.Behavior) { page = SettingsPage.Behavior }
                            }
                            SettingsCard {
                                PageLink(SettingsPage.About, com.mrbastim.standbymode.BuildConfig.VERSION_NAME) {
                                    page = SettingsPage.About
                                }
                            }
                        }
                        SettingsPage.HomeColors -> {
                            HomeColorPicker(palette, onHomePaletteChanged)
                        }
                        SettingsPage.StandbyColors -> {
                            ClockPreview(state)
                            SettingsCard {
                                StandbyColorPicker(R.string.accent_color, state.settings.standbyAccent, onStandbyAccentChanged)
                                StandbyColorPicker(R.string.clock_color, state.settings.clockColor, onClockColorChanged)
                            }
                        }
                        SettingsPage.Appearance -> {
                            SettingsCard {
                                ChoiceSetting(stringResource(R.string.clock_face), context.localizedLabel(state.settings.clockFace),
                                    choices = ClockFace.entries, label = context::localizedLabel, onSelected = onClockFaceChanged)
                                ChoiceSetting(stringResource(R.string.typography), context.localizedLabel(state.settings.typographyStyle),
                                    choices = TypographyStyle.entries, label = context::localizedLabel, onSelected = onTypographyStyleChanged)
                            }
                            SettingsCard {
                                ChoiceSetting(stringResource(R.string.day_theme), context.localizedLabel(state.settings.dayTheme),
                                    choices = StandByThemeId.entries, label = context::localizedLabel, onSelected = onDayThemeChanged)
                                ChoiceSetting(stringResource(R.string.night_theme), context.localizedLabel(state.settings.nightTheme),
                                    choices = StandByThemeId.entries.filterNot { it == StandByThemeId.MONO_LIGHT },
                                    label = context::localizedLabel, onSelected = onNightThemeChanged)
                                ChoiceSetting(stringResource(R.string.background), context.localizedLabel(state.settings.backgroundStyle),
                                    choices = BackgroundStyle.entries, label = context::localizedLabel, onSelected = onBackgroundStyleChanged)
                                SettingSwitch(
                                    stringResource(R.string.night_mode),
                                    stringResource(R.string.night_mode_description),
                                    state.settings.nightMode,
                                    onNightModeChanged,
                                )
                            }
                            SettingsCard { PageLink(SettingsPage.Format) { page = SettingsPage.Format } }
                        }
                        SettingsPage.Format -> SettingsCard {
                            SettingSwitch(stringResource(R.string.time_24_hour), null, state.settings.use24HourClock, on24HourChanged)
                            SettingSwitch(stringResource(R.string.show_seconds), null, state.settings.showSeconds, onShowSecondsChanged)
                            SettingSwitch(stringResource(R.string.show_date), null, state.settings.showDate, onShowDateChanged)
                            ClockAccessorySetting(state.settings.clockAccessory, onClockAccessoryChanged)
                            if (state.settings.clockAccessory != ClockAccessory.NONE) {
                                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.clock_accessory_position), Modifier.weight(1f), fontSize = 16.sp)
                                    ClockAccessorySide.entries.forEach { side ->
                                        val active = state.settings.clockAccessorySide == side
                                        TextButton(
                                            onClick = { onClockAccessorySideChanged(side) },
                                            colors = ButtonDefaults.textButtonColors(
                                                containerColor = if (active) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent,
                                                contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            ),
                                            modifier = Modifier.semantics { stateDescription = if (active) context.getString(R.string.clock_accessory_selected) else "" },
                                        ) {
                                            Text(stringResource(if (side == ClockAccessorySide.LEFT) R.string.left else R.string.right))
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                            }

                        }
                        SettingsPage.Widgets -> {
                            SettingsCard {
                                SettingSwitch(
                                    stringResource(R.string.show_next_alarm),
                                    stringResource(R.string.show_next_alarm_description),
                                    state.settings.showNextAlarm,
                                    onShowNextAlarmChanged,
                                )
                                InfoRow(stringResource(R.string.left_stack), state.settings.leftWidgets.joinToString { context.localizedLabel(it) })
                                InfoRow(stringResource(R.string.right_stack), state.settings.rightWidgets.joinToString { context.localizedLabel(it) })
                            }
                            SettingsCard {
                                ChoiceSetting(stringResource(R.string.clock_widget_style), context.localizedLabel(state.settings.clockWidgetStyle),
                                    choices = ClockWidgetStyle.entries, label = context::localizedLabel, onSelected = onClockWidgetStyleChanged)
                                ChoiceSetting(stringResource(R.string.date_widget_style), context.localizedLabel(state.settings.dateWidgetStyle),
                                    choices = DateWidgetStyle.entries, label = context::localizedLabel, onSelected = onDateWidgetStyleChanged)
                            }
                            SettingsSection(stringResource(R.string.widget_pomodoro))
                            SettingsCard {
                                val timers = remember(context) { LocalTimerStore.get(context) }
                                val sessions by timers.state.collectAsState()
                                val mode = TimerMode.POMODORO
                                val session = sessions.getValue(mode)
                                val minutes = { n: Int -> context.getString(R.string.protection_minutes, n) }
                                ChoiceSetting(stringResource(R.string.pomodoro_focus), minutes(session.focusMinutes),
                                    choices = (1..120).toList(), label = minutes,
                                    onSelected = { n -> timers.update(mode) { old, _ -> old.configurePomodoro(focus = n) } })
                                ChoiceSetting(stringResource(R.string.pomodoro_break), minutes(session.breakMinutes),
                                    choices = (1..60).toList(), label = minutes,
                                    onSelected = { n -> timers.update(mode) { old, _ -> old.configurePomodoro(rest = n) } })
                            }
                            SettingsCard {
                                CityPickerSetting(
                                    selected = state.settings.worldClockZone,
                                    onSelected = onWorldClockZoneChanged,
                                )
                            }
                            SettingsSection(stringResource(R.string.studio_strip))
                            SettingsCard {
                                com.mrbastim.standbymode.ui.standby.StripControls(
                                    state.settings.strip, onStrip,
                                )
                            }
                            Text(
                                stringResource(R.string.widget_edit_hint),
                                modifier = Modifier.padding(top = 10.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                            )

                        }
                        SettingsPage.Protection -> {
                            val lightAvailable = remember(context) {
                                context.getSystemService(SensorManager::class.java)?.getDefaultSensor(Sensor.TYPE_LIGHT) != null
                            }

                            SettingsCard {
                                SettingSwitch(
                                    stringResource(R.string.protection_enabled),
                                    stringResource(R.string.protection_description),
                                    protection.enabled,
                                    { onDisplayProtectionChanged(protection.copy(enabled = it)) },
                                )
                            }
                            if (protection.enabled) {
                                SettingsCard {
                                    DisplaySettingsGroup(stringResource(R.string.display_group_brightness))
                                    BrightnessControls(protection, onDisplayProtectionChanged)
                                    SettingSwitch(
                                        stringResource(R.string.protection_light),
                                        stringResource(
                                            if (lightAvailable) R.string.protection_light_description
                                            else R.string.protection_no_sensor
                                        ),
                                        protection.ambientLight && lightAvailable,
                                        { onDisplayProtectionChanged(protection.copy(ambientLight = it)) },
                                        enabled = lightAvailable,
                                    )
                                }
                                SettingsCard { DimmingControls(protection, onDisplayProtectionChanged) }
                            }
                            SettingsCard {
                                DisplaySettingsGroup(stringResource(R.string.display_group_anti_burn_in))
                                SettingSwitch(
                                    stringResource(R.string.burn_in_protection),
                                    stringResource(R.string.burn_in_protection_description),
                                    protection.enabled || state.settings.burnInProtection,
                                    onBurnInProtectionChanged,
                                    enabled = !protection.enabled,
                                )
                            }
                        }
                        SettingsPage.Behavior -> {
                            SettingsCard {
                                SettingSwitch(
                                    stringResource(R.string.keep_screen_awake),
                                    stringResource(R.string.keep_screen_awake_description),
                                    state.settings.keepScreenAwake,
                                    onKeepAwakeChanged,
                                )
                                ChoiceSetting(
                                    title = stringResource(R.string.screen_timeout),
                                    value = context.localizedLabel(state.settings.screenTimeout),
                                    enabled = !state.settings.keepScreenAwake,
                                    choices = ScreenTimeout.entries,
                                    label = context::localizedLabel,
                                    onSelected = onScreenTimeoutChanged,
                                )
                                if (protection.enabled) {
                                    ChoiceSetting(
                                        title = stringResource(R.string.protection_release),
                                        value = if (protection.releaseAfterMinutes == 0)
                                            stringResource(R.string.protection_disabled)
                                        else stringResource(R.string.protection_minutes, protection.releaseAfterMinutes),
                                        choices = listOf(0, 15, 30, 60, 120, 240, 480, 720),
                                        label = {
                                            if (it == 0) context.getString(R.string.protection_disabled)
                                            else context.getString(R.string.protection_minutes, it)
                                        },
                                        onSelected = {
                                            onDisplayProtectionChanged(protection.copy(releaseAfterMinutes = it))
                                        },
                                        description = stringResource(R.string.protection_release_description),
                                    )
                                }
                            }
                            SettingsSection(stringResource(R.string.section_system))
                            SettingsOutlineButton(onClick = onOpenScreenSaverSettings) {
                                Text(stringResource(R.string.open_screen_saver_settings))
                            }

                            Text(
                                stringResource(R.string.background_launch_explanation),
                                modifier = Modifier.padding(top = 12.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                            )

                        }
                        SettingsPage.About -> Unit
                    }
                }
            }
        }
    }
}

private enum class SettingsPage(val title: Int) {
    Home(R.string.app_name),
    HomeColors(R.string.home_colors),
    StandbyColors(R.string.standby_colors),
    Appearance(R.string.settings_clock),
    Format(R.string.settings_format),
    Widgets(R.string.widgets),
    Protection(R.string.protection_section),
    Behavior(R.string.display_group_behavior),
    About(R.string.about_title),
}

@Composable
internal fun SettingsBackButton(onBack: () -> Unit) {
    TextButton(
        onClick = onBack,
        modifier = Modifier.heightIn(min = 48.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
    ) {
        val tint = MaterialTheme.colorScheme.primary
        androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
            val stroke = 2.dp.toPx()
            val tip = androidx.compose.ui.geometry.Offset(3.dp.toPx(), center.y)
            val end = 9.dp.toPx()
            drawLine(tint, tip, androidx.compose.ui.geometry.Offset(end, 2.dp.toPx()), stroke)
            drawLine(tint, tip, androidx.compose.ui.geometry.Offset(end, 14.dp.toPx()), stroke)
        }
        Text(stringResource(R.string.about_back), color = tint)
    }
}

@Composable
internal fun SettingsCard(content: @Composable () -> Unit) {
    val outlined = MaterialTheme.colorScheme.background == Color.Black &&
        MaterialTheme.colorScheme.primary == Color.White
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (outlined) Color.Transparent else MaterialTheme.colorScheme.surface,
        border = if (outlined) BorderStroke(1.dp, Color.White.copy(alpha = 0.36f)) else null,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(18.dp),
    ) {
        Column(Modifier.padding(horizontal = 16.dp), content = { content() })
    }
}

@Composable
private fun SettingLabel(title: String, value: String, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.BoxWithConstraints(modifier.fillMaxWidth()) {
        val scale = LocalDensity.current.fontScale
        val compact = maxWidth.value / scale < 280 || (title.length * 8 + value.length * 7 + 20) * scale > maxWidth.value
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        if (compact || value.isBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, fontSize = 16.sp, lineHeight = 21.sp)
                if (value.isNotBlank()) Text(value, fontSize = 14.sp, lineHeight = 19.sp, color = muted)
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(title, Modifier.weight(1f), fontSize = 16.sp, lineHeight = 21.sp)
                Text(value, fontSize = 14.sp, lineHeight = 19.sp, color = muted)
            }
        }
    }
}

@Composable
private fun PageLink(page: SettingsPage, value: String = "", onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 56.dp).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SettingLabel(stringResource(page.title), value, Modifier.weight(1f))
        Text("›", fontSize = 24.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun ClockPreview(state: StandByUiState, studio: Boolean = false, previewTrack: Boolean = false, page: StandByPage = StandByPage.CLOCK) {
    BoxWithConstraints(
        (if (studio) Modifier.fillMaxSize() else Modifier.widthIn(max = 420.dp).fillMaxWidth().aspectRatio(844f / 390f).clip(RoundedCornerShape(20.dp)))
            .clearAndSetSemantics { },
    ) {
        // Render the same page at landscape dimensions inside the small card.
        val previewDensity = Density(minOf(constraints.maxWidth / 844f, constraints.maxHeight / 390f).coerceAtLeast(.1f), fontScale = 1f)
        CompositionLocalProvider(LocalDensity provides previewDensity) {
            StandByThemeProvider(state.settings) {
                ThemedBackground(state.settings) {
                    Column {
                        com.mrbastim.standbymode.ui.standby.StatusStrip(state.settings, state.charging, state.weather, page.ordinal, previewTrack)
                        when (page) {
                            StandByPage.WIDGETS -> DualWidgetPage(state.settings, state.nextAlarm, state.weather) {}
                            StandByPage.CLOCK -> FullClockPage(state.settings, state.nextAlarm) {}
                            StandByPage.MUSIC -> com.mrbastim.standbymode.ui.standby.CompactMusicWidget(fullScreen = true)
                            StandByPage.CALENDAR -> CalendarPage(state.weather, state.settings, state.nextAlarm)
                        }
                    }
                }
            }
        }
        // Keep timer controls in the thumbnail read-only.
        Box(Modifier.fillMaxSize().clickable(
            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
            indication = null,
        ) {})
    }
}

@Composable
internal fun SettingsOutlineButton(
    onClick: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        content = content,
    )
}

@Composable
private fun DisplaySettingsGroup(title: String) {
    Text(
        title,
        modifier = Modifier.padding(start = 0.dp, top = 14.dp, bottom = 6.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp,
    )
}

@Composable
private fun BrightnessControls(
    protection: DisplayProtectionSettings,
    onChanged: (DisplayProtectionSettings) -> Unit,
) {
    ProtectionSlider(
        R.string.protection_initial, R.string.protection_initial_description,
        protection.initialPercent, protection.minimumPercent..100,
        formatValue = { stringResource(R.string.protection_percent, it) },
    ) { onChanged(protection.copy(initialPercent = it)) }

    ProtectionSlider(
        R.string.protection_minimum, R.string.protection_minimum_description,
        protection.minimumPercent, 1..protection.initialPercent,
        formatValue = { stringResource(R.string.protection_percent, it) },
    ) { onChanged(protection.copy(minimumPercent = it)) }
}

@Composable
private fun DimmingControls(
    protection: DisplayProtectionSettings,
    onChanged: (DisplayProtectionSettings) -> Unit,
) {
    ProtectionDelaySetting(protection.dimDelaySeconds) {
        onChanged(protection.copy(dimDelaySeconds = it))
    }

    ProtectionSlider(
        R.string.protection_transition, R.string.protection_transition_description,
        protection.transitionSeconds, 1..60,
        formatValue = { protectionTime(it) },
    ) { onChanged(protection.copy(transitionSeconds = it)) }
}

@Composable
private fun ProtectionSlider(
    title: Int,
    description: Int,
    value: Int,
    range: IntRange,
    formatValue: @Composable (Int) -> String,
    onValue: (Int) -> Unit,
) {
    var draft by remember(value, range) { mutableStateOf(value.toFloat()) }
    val titleText = stringResource(title)
    val descriptionText = stringResource(description)
    val current = draft.roundToInt().coerceIn(range)
    val formattedValue = formatValue(current)
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        ProtectionSettingLabel(titleText, formattedValue, descriptionText)
        Slider(
            modifier = Modifier.semantics {
                contentDescription = listOf(titleText, descriptionText).joinToString(". ")
                stateDescription = formattedValue
            },
            value = current.toFloat(),
            onValueChange = { draft = it },
            onValueChangeFinished = {
                val selected = draft.roundToInt().coerceIn(range)
                if (selected != value) onValue(selected)
            },
            valueRange = range.first.toFloat()..range.last.coerceAtLeast(range.first + 1).toFloat(),
            enabled = range.last > range.first,
        )
        if (range.first != range.last) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatValue(range.first), style = MaterialTheme.typography.bodySmall)
                Text(formatValue(range.last), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ProtectionSettingLabel(title: String, value: String, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(
            value,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.End,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    Text(
        description,
        modifier = Modifier.padding(top = 4.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private val protectionDelayPresets = listOf(15, 30, 60, 120, 300, 600)
private val protectionDelayRange = 10..3600

@Composable
private fun ProtectionDelaySetting(delaySeconds: Int, onValue: (Int) -> Unit) {
    val title = stringResource(R.string.protection_delay)
    val context = LocalContext.current
    var customSeconds by rememberSaveable { mutableStateOf<String?>(null) }
    ChoiceSetting(
        title = title,
        value = protectionTime(delaySeconds),
        description = stringResource(R.string.protection_delay_description),
        choices = protectionDelayPresets + listOf(null),
        label = { seconds ->
            if (seconds == null) context.getString(R.string.protection_custom_delay)
            else protectionTime(context, seconds)
        },
        onSelected = { seconds ->
            if (seconds == null) customSeconds = delaySeconds.toString()
            else onValue(seconds)
        },
    )
    customSeconds?.let { input ->
        val seconds = input.toIntOrNull()?.takeIf { it in protectionDelayRange }
        AlertDialog(
            onDismissRequest = { customSeconds = null },
            title = { Text(stringResource(R.string.protection_custom_delay)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { customSeconds = it.filter(Char::isDigit).take(4) },
                        label = { Text(stringResource(R.string.protection_delay_input)) },
                        supportingText = {
                            Text(stringResource(
                                R.string.protection_delay_range,
                                protectionDelayRange.first,
                                protectionDelayRange.last,
                            ))
                        },
                        isError = input.isNotEmpty() && seconds == null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = seconds != null,
                    onClick = {
                        seconds?.let(onValue)
                        customSeconds = null
                    },
                ) { Text(stringResource(R.string.protection_apply)) }
            },
            dismissButton = {
                TextButton(onClick = { customSeconds = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun protectionTime(seconds: Int): String = protectionTime(LocalContext.current, seconds)

private fun protectionTime(context: Context, seconds: Int): String {
    val minutes = seconds / 60
    val remaining = seconds % 60
    return when {
        minutes == 0 -> context.getString(R.string.protection_seconds, remaining)
        remaining == 0 -> context.getString(R.string.protection_minutes, minutes)
        else -> context.getString(R.string.protection_minutes_seconds, minutes, remaining)
    }
}

@Preview(name = "Protection 2.0", locale = "ru", widthDp = 400, heightDp = 620)
@Preview(name = "Protection 2.0 • Large text", locale = "tr", widthDp = 560, heightDp = 300, fontScale = 2f)
@Composable
private fun ProtectionControlsPreview() {
    StandByTheme {
        Surface {
            var protection by remember { mutableStateOf(DisplayProtectionSettings(dimDelaySeconds = 90)) }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
                DisplaySettingsGroup(stringResource(R.string.display_group_brightness))
                BrightnessControls(protection) { protection = it }
                DisplaySettingsGroup(stringResource(R.string.display_group_behavior))
                DimmingControls(protection) { protection = it }
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String) {
    Text(
        title,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 0.dp),
        color = MaterialTheme.colorScheme.onSurface,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp,
    )
}

@Composable
private fun SettingSwitch(
    title: String,
    description: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(checked, enabled = enabled, role = androidx.compose.ui.semantics.Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 56.dp).padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp)
            description?.let {
                Text(it, modifier = Modifier.padding(top = 3.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp, lineHeight = 18.sp)
            }
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
}

@Composable
private fun <T> ChoiceSetting(
    title: String,
    value: String,
    enabled: Boolean = true,
    choices: List<T>,
    label: (T) -> String,
    onSelected: (T) -> Unit,
    description: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { expanded = true }
            .heightIn(min = 56.dp).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        if (description == null) {
            SettingLabel(title, value)
        } else {
            ProtectionSettingLabel(title, value, description)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            choices.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(label(choice)) },
                    onClick = { expanded = false; onSelected(choice) },
                )
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
}

@Composable
private fun ClockAccessorySetting(
    selected: ClockAccessory,
    onSelected: (ClockAccessory) -> Unit,
) {
    val context = LocalContext.current
    var open by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(R.string.clock_accessory)
    Column(
        Modifier.fillMaxWidth().clickable { open = true }.heightIn(min = 56.dp).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        SettingLabel(title, context.localizedLabel(selected))
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    ClockAccessory.entries.forEach { option ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                onSelected(option)
                                open = false
                            }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(context.localizedLabel(option), Modifier.weight(1f), fontSize = 16.sp)
                            RadioButton(selected = option == selected, onClick = {
                                onSelected(option)
                                open = false
                            })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun CityPickerSetting(
    selected: WorldClockZone,
    onSelected: (WorldClockZone) -> Unit,
) {
    val context = LocalContext.current
    var dialogOpen by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(R.string.world_clock_city)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { dialogOpen = true }
            .heightIn(min = 56.dp).padding(vertical = 12.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(title, fontSize = 16.sp)
        Text(
            context.localizedLabel(selected),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
        )
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

    if (dialogOpen) {
        AlertDialog(
            onDismissRequest = { dialogOpen = false },
            title = { Text(title) },
            text = {
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    items(WorldClockZone.entries, key = { it.name }) { zone ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelected(zone)
                                    dialogOpen = false
                                }
                                .padding(vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                context.localizedLabel(zone),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            RadioButton(
                                selected = zone == selected,
                                onClick = {
                                    onSelected(zone)
                                    dialogOpen = false
                                },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { dialogOpen = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun InfoRow(title: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, fontSize = 15.sp)
        Text(value, modifier = Modifier.weight(1f).padding(start = 24.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
    }
}

@Composable
private fun statusText(state: StandByUiState): String = when {
    !state.settings.automaticModeEnabled -> stringResource(R.string.status_automatic_off)
    !state.charging.isCharging -> stringResource(R.string.status_connect_power)
    !state.isLandscape -> stringResource(R.string.status_rotate_landscape)
    state.charging.source == ChargingSource.WIRELESS -> stringResource(R.string.status_wireless_ready)
    else -> stringResource(R.string.status_charging_ready)
}

@Preview(name = "Настройки", showBackground = true, locale = "ru", widthDp = 412, heightDp = 915,
    showSystemUi = true
)
@Composable
private fun SettingsScreenPreview() {
    StandByTheme {
        SettingsScreen(
            state = StandByUiState(
                settings = StandBySettings(),
                charging = ChargingState(isCharging = true, batteryPercent = 82),
                isLandscape = true,
            ),
            onAutomaticModeChanged = {},
            on24HourChanged = {},
            onShowSecondsChanged = {},
            onScreenTimeoutChanged = {},
            onKeepAwakeChanged = {},
            onClockFaceChanged = {},
            onClockColorChanged = {},
            onShowDateChanged = {},
            onNightModeChanged = {},
            onBurnInProtectionChanged = {},
            onDayThemeChanged = {},
            onNightThemeChanged = {},
            onBackgroundStyleChanged = {},
            onTypographyStyleChanged = {},
            onClockWidgetStyleChanged = {},
            onDateWidgetStyleChanged = {},
            onWorldClockZoneChanged = {},
            onPreview = {},
            onOpenScreenSaverSettings = {},
        )
    }
}
