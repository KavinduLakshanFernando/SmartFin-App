package com.example.smartfin_app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartfin_app.domain.model.Category
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

/**
 * Pen.dev 4-column category grid selector matching Add Income / Add Expense / Edit Transaction.
 */
@Composable
fun CategoryPicker(
    categories: List<Category>,
    selectedCategoryId: String?,
    transactionType: TransactionType,
    onCategorySelected: (Category) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    errorText: String? = null
) {
    val extendedColors = SmartFinTheme.extendedColors
    val isIncome = transactionType == TransactionType.INCOME
    val activeColor = if (isIncome) extendedColors.incomeText else extendedColors.expenseText
    val activeContainer = if (isIncome) extendedColors.incomeContainer else extendedColors.expenseContainer
    val selectedCategory = categories.firstOrNull { it.id == selectedCategoryId }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CATEGORY",
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.sp
                ),
                color = extendedColors.secondaryText
            )
            if (selectedCategory != null) {
                Text(
                    text = selectedCategory.name,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.sp
                    ),
                    color = activeColor
                )
            }
        }

        val rows = categories.chunked(4)
        Column(verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)) {
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
                ) {
                    rowItems.forEach { category ->
                        val isSelected = category.id == selectedCategoryId
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget)
                                .clip(SmartFinShapeTokens.Input)
                                .clickable(
                                    enabled = enabled,
                                    role = Role.RadioButton,
                                    onClick = { onCategorySelected(category) }
                                ),
                            shape = SmartFinShapeTokens.Input,
                            color = if (isSelected) activeContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) activeColor else extendedColors.border
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = CategoryIconMapper.iconFor(category.iconKey),
                                    contentDescription = category.name,
                                    tint = if (isSelected) activeColor else extendedColors.secondaryText,
                                    modifier = Modifier.size(SmartFinDimens.iconSizeSm)
                                )
                                Text(
                                    text = category.name,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        letterSpacing = 0.sp
                                    ),
                                    color = if (isSelected) activeColor else extendedColors.secondaryText,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    repeat(4 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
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
