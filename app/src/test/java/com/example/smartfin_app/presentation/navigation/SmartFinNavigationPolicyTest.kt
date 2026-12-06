package com.example.smartfin_app.presentation.navigation

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartFinNavigationPolicyTest {

    @Test
    fun shouldPush_allowsDifferentRoute() {
        assertTrue(
            SmartFinNavigationPolicy.shouldPush(
                currentTop = SmartFinRoute.Dashboard,
                target = SmartFinRoute.Settings
            )
        )
    }

    @Test
    fun shouldPush_blocksDuplicateTopRoute() {
        assertFalse(
            SmartFinNavigationPolicy.shouldPush(
                currentTop = SmartFinRoute.Settings,
                target = SmartFinRoute.Settings
            )
        )
    }

    @Test
    fun canNavigateUp_requiresMoreThanOneEntry() {
        assertFalse(SmartFinNavigationPolicy.canNavigateUp(1))
        assertTrue(SmartFinNavigationPolicy.canNavigateUp(2))
    }
}
