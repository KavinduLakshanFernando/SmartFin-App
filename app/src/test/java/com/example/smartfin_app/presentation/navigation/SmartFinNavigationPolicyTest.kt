package com.example.smartfin_app.presentation.navigation

import com.example.smartfin_app.domain.model.AuthUser
import com.example.smartfin_app.presentation.screens.auth.AuthSessionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartFinNavigationPolicyTest {

    private val verifiedUser = AuthUser(
        uid = "1",
        email = "verified@smartfin.lk",
        displayName = "Verified User",
        isEmailVerified = true
    )

    private val unverifiedUser = AuthUser(
        uid = "2",
        email = "unverified@smartfin.lk",
        displayName = "Unverified User",
        isEmailVerified = false
    )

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

    @Test
    fun unverifiedAndUnauthenticatedUsers_cannotAccessProtectedRoutes() {
        assertFalse(
            SmartFinNavigationPolicy.canAccessRoute(
                SmartFinRoute.Dashboard,
                AuthSessionState.Unauthenticated
            )
        )
        assertFalse(
            SmartFinNavigationPolicy.canAccessRoute(
                SmartFinRoute.Dashboard,
                AuthSessionState.AuthenticatedUnverified(unverifiedUser)
            )
        )
        assertTrue(
            SmartFinNavigationPolicy.canAccessRoute(
                SmartFinRoute.EmailVerification,
                AuthSessionState.AuthenticatedUnverified(unverifiedUser)
            )
        )
        assertTrue(
            SmartFinNavigationPolicy.canAccessRoute(
                SmartFinRoute.Dashboard,
                AuthSessionState.AuthenticatedVerified(verifiedUser)
            )
        )
    }

    @Test
    fun resolveRedirect_routesSplashAndProtectedScreensCorrectly() {
        assertEquals(
            SmartFinRoute.Onboarding,
            SmartFinNavigationPolicy.resolveRedirect(
                SmartFinRoute.Splash,
                AuthSessionState.Unauthenticated
            )
        )
        assertEquals(
            SmartFinRoute.EmailVerification,
            SmartFinNavigationPolicy.resolveRedirect(
                SmartFinRoute.Dashboard,
                AuthSessionState.AuthenticatedUnverified(unverifiedUser)
            )
        )
        assertEquals(
            SmartFinRoute.Dashboard,
            SmartFinNavigationPolicy.resolveRedirect(
                SmartFinRoute.EmailVerification,
                AuthSessionState.AuthenticatedVerified(verifiedUser)
            )
        )
        assertEquals(
            SmartFinRoute.Login,
            SmartFinNavigationPolicy.resolveRedirect(
                SmartFinRoute.Dashboard,
                AuthSessionState.Unauthenticated
            )
        )
        assertNull(
            SmartFinNavigationPolicy.resolveRedirect(
                SmartFinRoute.Dashboard,
                AuthSessionState.AuthenticatedVerified(verifiedUser)
            )
        )
    }

    @Test
    fun resolveRedirect_respectsOnboardingCompletionOnSplash() {
        assertNull(
            SmartFinNavigationPolicy.resolveRedirect(
                currentRoute = SmartFinRoute.Splash,
                sessionState = AuthSessionState.Unauthenticated,
                onboardingCompleted = null
            )
        )
        assertEquals(
            SmartFinRoute.Onboarding,
            SmartFinNavigationPolicy.resolveRedirect(
                currentRoute = SmartFinRoute.Splash,
                sessionState = AuthSessionState.Unauthenticated,
                onboardingCompleted = false
            )
        )
        assertEquals(
            SmartFinRoute.Login,
            SmartFinNavigationPolicy.resolveRedirect(
                currentRoute = SmartFinRoute.Splash,
                sessionState = AuthSessionState.Unauthenticated,
                onboardingCompleted = true
            )
        )
    }

    @Test
    fun transactionRoutes_requireVerifiedAuthentication() {
        val protectedTransactionRoutes = listOf(
            SmartFinRoute.Transactions,
            SmartFinRoute.AddIncome,
            SmartFinRoute.AddExpense,
            SmartFinRoute.TransactionDetails("tx-1"),
            SmartFinRoute.EditTransaction("tx-1"),
            SmartFinRoute.ReceiptScanner,
            SmartFinRoute.ReceiptPreview,
            SmartFinRoute.ReceiptProcessing,
            SmartFinRoute.ReceiptConfirmation,
            SmartFinRoute.ReceiptViewer("receipts/u1/a.jpg", isStaged = false)
        )
        protectedTransactionRoutes.forEach { route ->
            assertTrue(SmartFinNavigationPolicy.isProtectedRoute(route))
            assertFalse(
                SmartFinNavigationPolicy.canAccessRoute(
                    route,
                    AuthSessionState.Unauthenticated
                )
            )
            assertFalse(
                SmartFinNavigationPolicy.canAccessRoute(
                    route,
                    AuthSessionState.AuthenticatedUnverified(unverifiedUser)
                )
            )
            assertTrue(
                SmartFinNavigationPolicy.canAccessRoute(
                    route,
                    AuthSessionState.AuthenticatedVerified(verifiedUser)
                )
            )
            assertEquals(
                SmartFinRoute.Login,
                SmartFinNavigationPolicy.resolveRedirect(
                    route,
                    AuthSessionState.Unauthenticated
                )
            )
        }
    }
}
