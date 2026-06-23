package com.feng.randomreminder.permission

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirstLaunchPermissionGuidanceTest {
    @Test
    fun guidanceShowsOnlyBeforeItHasBeenSeen() {
        assertTrue(shouldShowFirstLaunchPermissionGuidance(alreadyShown = false))
        assertFalse(shouldShowFirstLaunchPermissionGuidance(alreadyShown = true))
    }

    @Test
    fun openActionMarksShownAndNavigatesToPermissionInfo() {
        var marked = 0
        var navigated = 0

        handleFirstLaunchPermissionGuidanceAction(
            action = FirstLaunchPermissionGuidanceAction.OpenPermissionInfo,
            markShown = { marked += 1 },
            openPermissionInfo = { navigated += 1 }
        )

        assertEquals(1, marked)
        assertEquals(1, navigated)
    }

    @Test
    fun dismissActionMarksShownWithoutNavigating() {
        var marked = 0
        var navigated = 0

        handleFirstLaunchPermissionGuidanceAction(
            action = FirstLaunchPermissionGuidanceAction.Dismiss,
            markShown = { marked += 1 },
            openPermissionInfo = { navigated += 1 }
        )

        assertEquals(1, marked)
        assertEquals(0, navigated)
    }
}
