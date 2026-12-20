package com.example.smartfin_app.presentation.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Semantic SmartFin colours from the Pen.dev design variables that extend Material 3
 * [androidx.compose.material3.ColorScheme].
 */
@Immutable
data class SmartFinExtendedColors(
    val surfaceAlt: Color,
    val primarySoft: Color,
    val accent: Color,
    val income: Color,
    val onIncome: Color,
    val incomeText: Color,
    val incomeContainer: Color,
    val expense: Color,
    val onExpense: Color,
    val expenseText: Color,
    val expenseContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningText: Color,
    val warningContainer: Color,
    val border: Color,
    val secondaryText: Color
)

val LightSmartFinExtendedColors = SmartFinExtendedColors(
    surfaceAlt = LightSurfaceAlt,
    primarySoft = LightPrimarySoft,
    accent = LightAccent,
    income = IncomeGreen,
    onIncome = OnIncomeGreen,
    incomeText = IncomeTextLight,
    incomeContainer = IncomeSoftLight,
    expense = ExpenseRed,
    onExpense = OnExpenseRed,
    expenseText = ExpenseTextLight,
    expenseContainer = ExpenseSoftLight,
    warning = WarningAmber,
    onWarning = OnWarningAmber,
    warningText = WarningTextLight,
    warningContainer = WarningSoftLight,
    border = LightBorder,
    secondaryText = LightSecondaryText
)

val DarkSmartFinExtendedColors = SmartFinExtendedColors(
    surfaceAlt = DarkSurfaceAlt,
    primarySoft = DarkPrimarySoft,
    accent = DarkAccent,
    income = IncomeGreen,
    onIncome = OnIncomeGreen,
    incomeText = IncomeTextDark,
    incomeContainer = IncomeSoftDark,
    expense = ExpenseRed,
    onExpense = OnExpenseRed,
    expenseText = ExpenseTextDark,
    expenseContainer = ExpenseSoftDark,
    warning = WarningAmber,
    onWarning = OnWarningAmber,
    warningText = WarningTextDark,
    warningContainer = WarningSoftDark,
    border = DarkBorder,
    secondaryText = DarkSecondaryText
)

val LocalSmartFinExtendedColors = staticCompositionLocalOf { LightSmartFinExtendedColors }
