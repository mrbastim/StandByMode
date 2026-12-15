package com.mrbastim.standbymode.data.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28, 35])
class WidgetPersistenceAndroidTest {
    @Test fun selectedPageSurvivesReopeningSettings() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val repo = SettingsRepository(context)
        val original = repo.settings.first().activePage
        try {
            for (page in StandByPage.entries) {
                repo.setActivePage(page)
                assertEquals(page, SettingsRepository(context).settings.first().activePage)
            }
        } finally {
            repo.setActivePage(original)
        }
    }

    @Test fun selectedWidgetTypesRoundTripIndependentlyAndSurviveReorder() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val repo = SettingsRepository(context)
        // Exercise reordering even with the new single-widget default.
        if (repo.settings.first().leftWidgets.size == 1) {
            repo.toggleWidget(WidgetColumn.LEFT, StandByWidgetType.STOPWATCH)
        }
        val before = repo.settings.first()
        val left = before.leftWidgets.last()
        val right = before.rightWidgets.last()
        repo.setActiveWidget(WidgetColumn.LEFT, left)
        repo.setActiveWidget(WidgetColumn.RIGHT, right)
        val restored = SettingsRepository(context).settings.first()
        assertEquals(left, restored.leftActiveWidget)
        assertEquals(right, restored.rightActiveWidget)
        if (restored.leftWidgets.size > 1) {
            repo.moveWidget(WidgetColumn.LEFT, restored.leftWidgets.lastIndex, 0)
            val reordered = SettingsRepository(context).settings.first()
            assertEquals(left, reordered.leftWidgets.first())
            assertEquals(left, reordered.leftActiveWidget)
            repo.toggleWidget(WidgetColumn.LEFT, left)
            val removed = SettingsRepository(context).settings.first()
            assertEquals(removed.leftWidgets.first(), removed.leftActiveWidget)
            assertEquals(right, removed.rightActiveWidget)
        }
    }

    @Test fun bothStacksPersistEveryAvailableWidgetAndRejectRetiredTypes() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val repo = SettingsRepository(context)
        for (column in WidgetColumn.entries) {
            for (widget in StandByWidgetType.entries) {
                val settings = repo.settings.first()
                val stack = if (column == WidgetColumn.LEFT) settings.leftWidgets else settings.rightWidgets
                if (widget !in stack) repo.toggleWidget(column, widget)
            }
        }
        val restored = SettingsRepository(context).settings.first()
        val available = StandByWidgetType.entries.toSet() - setOf(
            StandByWidgetType.BATTERY, StandByWidgetType.CHARGING,
        )
        for (stack in listOf(restored.leftWidgets, restored.rightWidgets)) {
            assertEquals(available.size, stack.size)
            assertEquals(available, stack.toSet())
        }
    }

    @Test fun stripPreferencesRoundTripAndControlWeatherRequests() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val repo = SettingsRepository(context)
        val strip = StripOptions(BatteryDisplay.NUMBER, WeatherDisplay.STRIP, false, Motion.MINIMAL)
        repo.setStrip(strip)
        val restored = SettingsRepository(context).settings.first()
        assertEquals(strip, restored.strip)
        assertTrue(restored.weatherEnabled)
        repo.setStrip(strip.copy(weather = WeatherDisplay.HIDDEN))
        assertFalse(repo.settings.first().weatherEnabled)
    }
}
