package com.mrbastim.standbymode.ui.standby

import com.mrbastim.standbymode.data.settings.StandBySettings
import com.mrbastim.standbymode.data.settings.StandByWidgetType.*
import com.mrbastim.standbymode.data.settings.decodeStack
import org.junit.Assert.*
import org.junit.Test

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
}
