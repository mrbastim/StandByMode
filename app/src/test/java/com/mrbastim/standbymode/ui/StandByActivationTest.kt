package com.mrbastim.standbymode.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StandByActivationTest {
    @Test
    fun manualLaunchInPortraitWaitsForLandscapeBeforeReturningToSettings() {
        var session = ManualStandBySession.WAITING_FOR_LANDSCAPE
        session = session.onOrientation(false)
        assertEquals(ManualStandBySession.WAITING_FOR_LANDSCAPE, session)
        session = session.onOrientation(true)
        assertEquals(ManualStandBySession.LANDSCAPE, session)
        session = session.onOrientation(false)
        assertEquals(ManualStandBySession.INACTIVE, session)
        assertEquals(ManualStandBySession.INACTIVE, session.onOrientation(true))
    }

    @Test
    fun manualLaunchInLandscapeReturnsToSettingsOnPortrait() {
        assertEquals(ManualStandBySession.INACTIVE,
            ManualStandBySession.LANDSCAPE.onOrientation(false))
    }

    @Test
    fun previewAlwaysActivatesStandBy() {
        assertTrue(
            shouldActivateStandBy(
                automaticModeEnabled = false,
                isCharging = false,
                isLandscape = false,
                isPreviewMode = true,
            )
        )
    }

    @Test
    fun dismissedAutomaticModeStaysInSettings() {
        assertFalse(shouldActivateStandBy(true, true, true, false, automaticModeDismissed = true))
    }

    @Test
    fun explicitPreviewWorksAfterDismissingAutomaticMode() {
        assertTrue(shouldActivateStandBy(true, true, true, true, automaticModeDismissed = true))
    }

    @Test
    fun automaticModeRequiresChargingAndLandscape() {
        assertTrue(shouldActivateStandBy(true, true, true, false))
        assertFalse(shouldActivateStandBy(true, false, true, false))
        assertFalse(shouldActivateStandBy(true, true, false, false))
        assertFalse(shouldActivateStandBy(false, true, true, false))
    }
}
