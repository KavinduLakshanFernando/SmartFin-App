package com.example.smartfin_app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import com.example.smartfin_app.presentation.theme.tabularNumbers

/**
 * Pen.dev hero LKR amount input card for Add Income, Add Expense, and Edit Transaction.
 */
@Composable
fun TransactionAmountField(
    amountText: String,
    onAmountChange: (String) -> Unit,
    type: TransactionType,
    hintText: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    errorText: String? = null,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val extendedColors = SmartFinTheme.extendedColors
    val isIncome = type == TransactionType.INCOME
    val accentColor = if (isIncome) extendedColors.incomeText else extendedColors.expenseText
    val softContainer = if (isIncome) extendedColors.incomeContainer else extendedColors.expenseContainer
    val borderColor = if (errorText != null) extendedColors.expenseText else extendedColors.border

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = SmartFinShapeTokens.Card,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(if (errorText != null) 1.5.dp else 1.dp, borderColor)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SmartFinDimens.spacingMd, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
            ) {
                Surface(
                    shape = SmartFinShapeTokens.Pill,
                    color = softContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isIncome) {
                                Icons.Outlined.ArrowDownward
                            } else {
                                Icons.Outlined.ArrowUpward
                            },
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isIncome) "INCOME" else "EXPENSE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = accentColor
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "LKR",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = extendedColors.secondaryText,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )

                    Box(
                        modifier = Modifier.width(IntrinsicSize.Min),
                        contentAlignment = Alignment.Center
                    ) {
                        if (amountText.isEmpty()) {
                            Text(
                                text = "0.00",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 36.sp,
                                    letterSpacing = (-1.4).sp
                                ).tabularNumbers(),
                                color = accentColor.copy(alpha = 0.35f)
                            )
                        }
                        BasicTextField(
                            value = amountText,
                            onValueChange = { raw ->
                                val sanitized = sanitizeDecimalInput(raw)
                                if (sanitized != null) {
                                    onAmountChange(sanitized)
                                }
                            },
                            enabled = enabled,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 36.sp,
                                letterSpacing = (-1.4).sp,
                                color = accentColor,
                                textAlign = TextAlign.Center
                            ).tabularNumbers(),
                            cursorBrush = SolidColor(accentColor),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = imeAction
                            ),
                            keyboardActions = keyboardActions
                        )
                    }
                }

                Text(
                    text = hintText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp
                    ),
                    color = extendedColors.secondaryText
                )
            }
        }

        if (errorText != null) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = extendedColors.expenseText
            )
        }
    }
}

private fun sanitizeDecimalInput(raw: String): String? {
    if (raw.isEmpty()) return ""
    var seenDot = false
    var decimals = 0
    val builder = StringBuilder()
    for (ch in raw) {
        when {
            ch.isDigit() -> {
                if (seenDot) {
                    if (decimals >= 2) return null
                    decimals++
                }
                builder.append(ch)
            }
            ch == '.' && !seenDot -> {
                seenDot = true
                if (builder.isEmpty()) builder.append('0')
                builder.append('.')
            }
            else -> return null
        }
    }
    return if (builder.length <= 14) builder.toString() else null
}
