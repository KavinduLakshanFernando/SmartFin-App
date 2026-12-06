package com.example.smartfin_app.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.smartfin_app.presentation.screens.auth.LoginScreen
import com.example.smartfin_app.presentation.screens.dashboard.DashboardRoute
import com.example.smartfin_app.presentation.screens.onboarding.OnboardingScreen
import com.example.smartfin_app.presentation.screens.splash.SplashRoute

@Composable
fun SmartFinNavRoot(
    modifier: Modifier = Modifier
) {
    val backStack = rememberNavBackStack(SmartFinRoute.Splash)

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.navigateUp() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            entry<SmartFinRoute.Splash> {
                SplashRoute(
                    onContinue = dropUnlessResumed {
                        backStack.navigateClearingBackStack(SmartFinRoute.Onboarding)
                    }
                )
            }

            entry<SmartFinRoute.Onboarding> {
                OnboardingScreen(
                    onContinueToLogin = dropUnlessResumed {
                        backStack.navigate(SmartFinRoute.Login)
                    },
                    onSkipToLogin = dropUnlessResumed {
                        backStack.navigate(SmartFinRoute.Login)
                    }
                )
            }

            entry<SmartFinRoute.Login> {
                LoginScreen(
                    onContinueToDashboard = dropUnlessResumed {
                        backStack.navigateClearingBackStack(SmartFinRoute.Dashboard)
                    },
                    onOpenRegistration = dropUnlessResumed {
                        backStack.navigate(SmartFinRoute.Registration)
                    },
                    onOpenForgotPassword = dropUnlessResumed {
                        backStack.navigate(SmartFinRoute.ForgotPassword)
                    },
                    onBack = { backStack.navigateUp() }
                )
            }

            entry<SmartFinRoute.Dashboard> {
                DashboardRoute(
                    onOpenTransactions = dropUnlessResumed {
                        backStack.navigate(SmartFinRoute.Transactions)
                    },
                    onOpenSettings = dropUnlessResumed {
                        backStack.navigate(SmartFinRoute.Settings)
                    },
                    onOpenProfile = dropUnlessResumed {
                        backStack.navigate(SmartFinRoute.Profile)
                    }
                )
            }

            entry<SmartFinRoute.Registration> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.Registration,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.ForgotPassword> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.ForgotPassword,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.Transactions> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.Transactions,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.AddIncome> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.AddIncome,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.AddExpense> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.AddExpense,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.ReceiptScanner> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.ReceiptScanner,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.ReceiptConfirmation> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.ReceiptConfirmation,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.Budgets> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.Budgets,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.SavingsGoals> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.SavingsGoals,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.Analytics> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.Analytics,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.AiInsights> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.AiInsights,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.ExpensePrediction> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.ExpensePrediction,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.Notifications> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.Notifications,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.Profile> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.Profile,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.Settings> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.Settings,
                    onBack = { backStack.navigateUp() }
                )
            }
        }
    )
}
