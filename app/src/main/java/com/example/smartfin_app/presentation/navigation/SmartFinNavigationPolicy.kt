package com.example.smartfin_app.presentation.navigation

/**
 * Pure navigation rules that can be unit-tested without Android runtime.
 */
object SmartFinNavigationPolicy {
    fun shouldPush(currentTop: SmartFinRoute?, target: SmartFinRoute): Boolean {
        return currentTop != target
    }

    fun canNavigateUp(backStackSize: Int): Boolean = backStackSize > 1
}
