package com.mrbastim.standbymode.data.settings

import com.mrbastim.standbymode.system.NextAlarmState
import com.mrbastim.standbymode.ui.standby.calendarAlarmTrigger
import com.mrbastim.standbymode.ui.standby.standByPresentationSettings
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
class CalendarAlarmSettingsAndroidTest {
    @Test fun persistedCalendarVisibilityIsIndependentOfClockAccessoryAndAmbient() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val repo = SettingsRepository(context)
        val before = repo.settings.first()
        val alarm = NextAlarmState(triggerAtMillis = 2_000L)
        try {
            repo.setClockAccessory(ClockAccessory.NEXT_ALARM)
            repo.setShowNextAlarm(false)
            val restored = SettingsRepository(context).settings.first()
            assertFalse(restored.showNextAlarm)
            assertEquals(ClockAccessory.NEXT_ALARM, restored.clockAccessory)
            for (ambient in listOf(false, true)) {
                val presentation = standByPresentationSettings(restored, ambient, automaticNightMode = false)
                assertNull(calendarAlarmTrigger(presentation.showNextAlarm, alarm, 1_000L))
            }
            repo.setShowNextAlarm(true)
            repo.setClockAccessory(ClockAccessory.NONE)
            val enabled = SettingsRepository(context).settings.first()
            assertEquals(ClockAccessory.NONE, enabled.clockAccessory)
            assertEquals(2_000L, calendarAlarmTrigger(enabled.showNextAlarm, alarm, 1_000L))
        } finally {
            repo.setShowNextAlarm(before.showNextAlarm)
            repo.setClockAccessory(before.clockAccessory)
        }
    }
}
