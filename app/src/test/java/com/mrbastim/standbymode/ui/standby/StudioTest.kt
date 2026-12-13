package com.mrbastim.standbymode.ui.standby

import com.mrbastim.standbymode.data.settings.StandBySettings
import com.mrbastim.standbymode.data.settings.StandByWidgetType.*
import com.mrbastim.standbymode.data.settings.decodeStack
import org.junit.Assert.*
import org.junit.Test
import com.mrbastim.standbymode.data.settings.WeatherDisplay

class StudioTest {
    @Test fun legacyStacksRetainOrderAndNeverBecomeEmpty() {
        assertEquals(listOf(DATE), decodeStack("BATTERY,CHARGING", listOf(DATE)))
        assertEquals(listOf(TIMER, MUSIC), decodeStack("TIMER,BATTERY,MUSIC", listOf(CLOCK)))
    }

    @Test fun suppressTrackOnlyForVisibleMusicWidget() {
        val settings = StandBySettings(leftWidgets = listOf(CLOCK, MUSIC))
        assertFalse(settings.showsWidget(0, MUSIC))
        val active = settings.copy(leftActiveWidget = MUSIC)
        assertTrue(active.showsWidget(0, MUSIC))
        assertFalse(active.showsWidget(1, MUSIC))
        assertFalse(active.showsWidget(2, MUSIC))
        assertTrue(settings.copy(rightWidgets = listOf(MUSIC)).showsWidget(0, MUSIC))
    }

    @Test fun dimmingKeepsStripPreferencesAndMusic() {
        val settings = StandBySettings()
        val dimmed = standByPresentationSettings(settings, ambient = true, automaticNightMode = true)
        assertEquals(settings.strip, dimmed.strip)
        assertTrue(dimmed.strip.music)
    }

    @Test fun independentWeatherPlacementSuppressesOnlyCalendarDuplicate() {
        for (calendar in listOf(false, true)) for (strip in listOf(false, true)) {
            val value = WeatherDisplay.HIDDEN.withPlacement(calendar = calendar).withPlacement(strip = strip)
            assertEquals(calendar, value.calendar)
            assertEquals(strip, value.inStrip(0))
            assertEquals(strip, value.inStrip(1))
            assertEquals(strip && !calendar, value.inStrip(2))
        }
    }
}
