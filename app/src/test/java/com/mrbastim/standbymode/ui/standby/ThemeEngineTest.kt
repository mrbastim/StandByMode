package com.mrbastim.standbymode.ui.standby

import androidx.compose.ui.graphics.Color
import com.mrbastim.standbymode.data.settings.ClockColor
import com.mrbastim.standbymode.data.settings.ClockFace
import com.mrbastim.standbymode.data.settings.TypographyStyle
import com.mrbastim.standbymode.data.settings.StandBySettings
import com.mrbastim.standbymode.data.settings.StandByThemeId
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeEngineTest {
    @Test
    fun nightPalettePreservesDayTypographyForEveryClockFace() {
        for (dayTheme in StandByThemeId.entries) {
            for (nightTheme in StandByThemeId.entries) {
                for (face in ClockFace.entries) {
                    val day = StandBySettings(dayTheme = dayTheme, nightTheme = nightTheme)
                    assertEquals(
                        "$face: $dayTheme day / $nightTheme night",
                        resolveTypography(day, face),
                        resolveTypography(day.copy(nightMode = true), face),
                    )
                }
            }
        }
    }

    @Test
    fun explicitTypographyRemainsSelectedAcrossNightMode() {
        for (style in TypographyStyle.entries.filter { it != TypographyStyle.AUTO }) {
            for (face in ClockFace.entries) {
                val day = StandBySettings(typographyStyle = style)
                assertEquals(style, resolveTypography(day.copy(nightMode = true), face).style)
                assertEquals(resolveTypography(day, face), resolveTypography(day.copy(nightMode = true), face))
            }
        }
    }

    @Test
    fun monoLightFallsBackToCrimsonAtNight() {
        val settings = StandBySettings(
            nightMode = true,
            nightTheme = StandByThemeId.MONO_LIGHT,
        )

        assertEquals(StandByThemeId.CRIMSON_NIGHT, resolveStandByTheme(settings).id)
    }

    @Test
    fun explicitClockColorOverridesThemeClockColor() {
        val settings = StandBySettings(clockColor = ClockColor.ORANGE)

        assertEquals(Color(ClockColor.ORANGE.argb), resolveStandByTheme(settings).clockPrimary)
    }
}
