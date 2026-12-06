package com.example.smartfin_app.presentation.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

/**
 * Safe navigation helpers for Navigation 3 back stacks.
 * Prevents duplicate destinations caused by repeated clicks on the same route.
 */
fun NavBackStack<NavKey>.navigate(route: SmartFinRoute) {
    val current = lastOrNull() as? SmartFinRoute
    if (SmartFinNavigationPolicy.shouldPush(current, route)) {
        add(route)
    }
}

fun NavBackStack<NavKey>.navigateReplaceTop(route: SmartFinRoute) {
    if (isNotEmpty()) {
        removeAt(lastIndex)
    }
    val current = lastOrNull() as? SmartFinRoute
    if (SmartFinNavigationPolicy.shouldPush(current, route)) {
        add(route)
    }
}

fun NavBackStack<NavKey>.navigateClearingBackStack(route: SmartFinRoute) {
    clear()
    add(route)
}

fun NavBackStack<NavKey>.navigateUp(): Boolean {
    if (!SmartFinNavigationPolicy.canNavigateUp(size)) return false
    removeLastOrNull()
    return true
}
