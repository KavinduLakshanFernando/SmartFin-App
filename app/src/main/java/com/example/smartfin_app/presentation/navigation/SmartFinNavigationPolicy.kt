package com.example.smartfin_app.presentation.navigation

import com.example.smartfin_app.presentation.screens.auth.AuthSessionState

/**
 * Pure navigation rules that can be unit-tested without Android runtime.
 */
object SmartFinNavigationPolicy {
    fun shouldPush(currentTop: SmartFinRoute?, target: SmartFinRoute): Boolean {
        return currentTop != target
    }

    fun canNavigateUp(backStackSize: Int): Boolean = backStackSize > 1

    fun isProtectedRoute(route: SmartFinRoute): Boolean = when (route) {
        SmartFinRoute.Splash,
        SmartFinRoute.Onboarding,
        SmartFinRoute.Login,
        SmartFinRoute.Registration,
        SmartFinRoute.ForgotPassword,
        SmartFinRoute.EmailVerification -> false

        SmartFinRoute.Dashboard,
        SmartFinRoute.Transactions,
        is SmartFinRoute.TransactionDetails,
        is SmartFinRoute.EditTransaction,
        SmartFinRoute.AddIncome,
        SmartFinRoute.AddExpense,
        SmartFinRoute.ReceiptScanner,
        SmartFinRoute.ReceiptPreview,
        SmartFinRoute.ReceiptProcessing,
        SmartFinRoute.ReceiptConfirmation,
        is SmartFinRoute.ReceiptViewer,
        SmartFinRoute.Budgets,
        SmartFinRoute.SavingsGoals,
        SmartFinRoute.Analytics,
        SmartFinRoute.AiInsights,
        SmartFinRoute.ExpensePrediction,
        SmartFinRoute.Notifications,
        SmartFinRoute.Profile,
        SmartFinRoute.Settings -> true
    }

    fun canAccessRoute(
        route: SmartFinRoute,
        sessionState: AuthSessionState
    ): Boolean {
        return when (sessionState) {
            AuthSessionState.Loading -> !isProtectedRoute(route) && route != SmartFinRoute.EmailVerification
            AuthSessionState.Unauthenticated -> !isProtectedRoute(route) && route != SmartFinRoute.EmailVerification
            is AuthSessionState.AuthenticatedUnverified -> !isProtectedRoute(route)
            is AuthSessionState.AuthenticatedVerified -> true
            is AuthSessionState.RecoverableError -> {
                if (sessionState.lastKnownUser?.isEmailVerified == true) {
                    true
                } else {
                    !isProtectedRoute(route)
                }
            }
        }
    }

    /**
     * Returns a target route when the current top route must redirect for the given [sessionState]
     * and [onboardingCompleted] status, or null when no redirect is required.
     */
    fun resolveRedirect(
        currentRoute: SmartFinRoute?,
        sessionState: AuthSessionState,
        onboardingCompleted: Boolean? = false
    ): SmartFinRoute? {
        if (currentRoute == null) return null

        return when (sessionState) {
            AuthSessionState.Loading -> null

            AuthSessionState.Unauthenticated -> when {
                currentRoute == SmartFinRoute.Splash -> when (onboardingCompleted) {
                    null -> null
                    true -> SmartFinRoute.Login
                    false -> SmartFinRoute.Onboarding
                }
                isProtectedRoute(currentRoute) || currentRoute == SmartFinRoute.EmailVerification ->
                    SmartFinRoute.Login
                else -> null
            }

            is AuthSessionState.AuthenticatedUnverified -> when {
                currentRoute == SmartFinRoute.Splash ||
                    currentRoute == SmartFinRoute.Onboarding ||
                    currentRoute == SmartFinRoute.Login ||
                    currentRoute == SmartFinRoute.Registration ||
                    isProtectedRoute(currentRoute) -> SmartFinRoute.EmailVerification
                else -> null
            }

            is AuthSessionState.AuthenticatedVerified -> when {
                currentRoute == SmartFinRoute.Splash ||
                    currentRoute == SmartFinRoute.Onboarding ||
                    currentRoute == SmartFinRoute.Login ||
                    currentRoute == SmartFinRoute.Registration ||
                    currentRoute == SmartFinRoute.EmailVerification -> SmartFinRoute.Dashboard
                else -> null
            }

            is AuthSessionState.RecoverableError -> {
                if (isProtectedRoute(currentRoute) &&
                    sessionState.lastKnownUser?.isEmailVerified != true
                ) {
                    SmartFinRoute.Login
                } else {
                    null
                }
            }
        }
    }
}
