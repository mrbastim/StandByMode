package com.mrbastim.standbymode.ui.standby

import com.mrbastim.standbymode.data.settings.StandByPage
import com.mrbastim.standbymode.data.settings.StandBySettings
import com.mrbastim.standbymode.data.settings.StandByWidgetType
import com.mrbastim.standbymode.data.settings.WidgetColumn
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MusicNavigationTest {
    private val music = listOf(StandByWidgetType.CLOCK, StandByWidgetType.MUSIC)
    private val clock = listOf(StandByWidgetType.CLOCK)
    private val both = StandBySettings(leftWidgets = music, rightWidgets = music)

    @Test fun widgetPagePrefersRightAndFallsBackToLeft() {
        assertEquals(WidgetColumn.RIGHT, both.musicColumn(StandByPage.WIDGETS))
        assertEquals(WidgetColumn.RIGHT, both.copy(leftWidgets = clock).musicColumn(StandByPage.WIDGETS))
        assertEquals(WidgetColumn.LEFT, both.copy(rightWidgets = clock).musicColumn(StandByPage.WIDGETS))
    }

    @Test fun otherPagesAndMissingWidgetUseFullPlayer() {
        assertNull(both.copy(leftWidgets = clock, rightWidgets = clock).musicColumn(StandByPage.WIDGETS))
        assertNull(both.musicColumn(StandByPage.CLOCK))
        assertNull(both.musicColumn(StandByPage.CALENDAR))
    }
}
