package com.example.smartfin_app.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/**
 * Typed Navigation 3 destination keys for SmartFin.
 * Full feature screens will replace temporary destinations in later phases.
 */
@Serializable
sealed interface SmartFinRoute : NavKey {

    @Serializable
    data object Splash : SmartFinRoute

    @Serializable
    data object Onboarding : SmartFinRoute

    @Serializable
    data object Login : SmartFinRoute

    @Serializable
    data object Registration : SmartFinRoute

    @Serializable
    data object ForgotPassword : SmartFinRoute

    @Serializable
    data object EmailVerification : SmartFinRoute

    @Serializable
    data object Dashboard : SmartFinRoute

    @Serializable
    data object Transactions : SmartFinRoute

    @Serializable
    data class TransactionDetails(val transactionId: String) : SmartFinRoute

    @Serializable
    data class EditTransaction(val transactionId: String) : SmartFinRoute

    @Serializable
    data object AddIncome : SmartFinRoute

    @Serializable
    data object AddExpense : SmartFinRoute

    @Serializable
    data object ReceiptScanner : SmartFinRoute

    @Serializable
    data object ReceiptPreview : SmartFinRoute

    @Serializable
    data object ReceiptProcessing : SmartFinRoute

    @Serializable
    data object ReceiptConfirmation : SmartFinRoute

    @Serializable
    data class ReceiptViewer(
        val relativePath: String,
        val isStaged: Boolean = false
    ) : SmartFinRoute

    @Serializable
    data object Budgets : SmartFinRoute

    @Serializable
    data object SavingsGoals : SmartFinRoute

    @Serializable
    data object Analytics : SmartFinRoute

    @Serializable
    data object AiInsights : SmartFinRoute

    @Serializable
    data object ExpensePrediction : SmartFinRoute

    @Serializable
    data object Notifications : SmartFinRoute

    @Serializable
    data object Profile : SmartFinRoute

    @Serializable
    data object Settings : SmartFinRoute
}

fun SmartFinRoute.title(): String = when (this) {
    SmartFinRoute.Splash -> "Splash"
    SmartFinRoute.Onboarding -> "Onboarding"
    SmartFinRoute.Login -> "Login"
    SmartFinRoute.Registration -> "Registration"
    SmartFinRoute.ForgotPassword -> "Forgot Password"
    SmartFinRoute.EmailVerification -> "Verify Email"
    SmartFinRoute.Dashboard -> "Dashboard"
    SmartFinRoute.Transactions -> "Transactions"
    is SmartFinRoute.TransactionDetails -> "Transaction details"
    is SmartFinRoute.EditTransaction -> "Edit Transaction"
    SmartFinRoute.AddIncome -> "Add Income"
    SmartFinRoute.AddExpense -> "Add Expense"
    SmartFinRoute.ReceiptScanner -> "Receipt Scanner"
    SmartFinRoute.ReceiptPreview -> "Receipt Preview"
    SmartFinRoute.ReceiptProcessing -> "Scanning Receipt"
    SmartFinRoute.ReceiptConfirmation -> "Receipt Confirmation"
    is SmartFinRoute.ReceiptViewer -> "Receipt Image"
    SmartFinRoute.Budgets -> "Budgets"
    SmartFinRoute.SavingsGoals -> "Savings Goals"
    SmartFinRoute.Analytics -> "Analytics"
    SmartFinRoute.AiInsights -> "AI Insights"
    SmartFinRoute.ExpensePrediction -> "Expense Prediction"
    SmartFinRoute.Notifications -> "Notifications"
    SmartFinRoute.Profile -> "Profile"
    SmartFinRoute.Settings -> "Settings"
}
