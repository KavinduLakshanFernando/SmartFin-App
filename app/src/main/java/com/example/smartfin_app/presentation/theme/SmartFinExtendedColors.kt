package com.example.smartfin_app.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Semantic SmartFin colours that extend Material 3 [androidx.compose.material3.ColorScheme].
 */
@Immutable
data class SmartFinExtendedColors(
    val income: Color,
    val onIncome: Color,
    val incomeContainer: Color,
    val expense: Color,
    val onExpense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val border: Color,
    val secondaryText: Color
)

val LightSmartFinExtendedColors = SmartFinExtendedColors(
    income = IncomeGreen,
    onIncome = OnIncomeGreen,
    incomeContainer = IncomeGreenContainerLight,
    expense = ExpenseRed,
    onExpense = OnExpenseRed,
    expenseContainer = ExpenseRedContainerLight,
    warning = WarningAmber,
    onWarning = OnWarningAmber,
    warningContainer = WarningAmberContainerLight,
    border = BorderColor,
    secondaryText = SecondaryText
)

val DarkSmartFinExtendedColors = SmartFinExtendedColors(
    income = IncomeGreen,
    onIncome = OnIncomeGreen,
    incomeContainer = IncomeGreenContainerDark,
    expense = ExpenseRed,
    onExpense = OnExpenseRed,
    expenseContainer = ExpenseRedContainerDark,
    warning = WarningAmber,
    onWarning = OnWarningAmber,
    warningContainer = WarningAmberContainerDark,
    border = DarkBorder,
    secondaryText = SecondaryText
)

val LocalSmartFinExtendedColors = staticCompositionLocalOf { LightSmartFinExtendedColors }
