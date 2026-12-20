package com.example.smartfin_app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartfin_app.core.utils.CurrencyUtils
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.domain.model.TransactionWithCategory
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import com.example.smartfin_app.presentation.theme.tabularNumbers
import java.time.format.DateTimeFormatter
import java.util.Locale

private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)

@Composable
fun TransactionListItem(
    item: TransactionWithCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors
    val tx = item.transaction
    val isIncome = tx.type == TransactionType.INCOME
    val visual = CategoryIconMapper.styleFor(item.category)
    val amountColor = if (isIncome) extendedColors.incomeText else extendedColors.expenseText
    val formattedAmount = CurrencyUtils.formatSignedMinorLkr(
        amountMinor = tx.amountMinor,
        isIncome = isIncome
    )
    val dateLabel = tx.transactionDate.format(shortDateFormatter)
    val metaText = "${item.category.name} · $dateLabel"
    val paymentLabel = tx.paymentMethod?.takeIf { it.isNotBlank() } ?: if (isIncome) "Income" else "Expense"

    SmartFinCard(
        modifier = modifier
            .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget)
            .clip(SmartFinShapeTokens.Card)
            .clickable(role = Role.Button, onClick = onClick),
        contentPadding = SmartFinDimens.spacingMd
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(SmartFinShapeTokens.CategoryTile)
                    .background(visual.containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = visual.icon,
                    contentDescription = item.category.name,
                    tint = visual.tint,
                    modifier = Modifier.size(SmartFinDimens.iconSizeMd)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = tx.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.bodySmall,
                    color = extendedColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ).tabularNumbers(),
                    color = amountColor,
                    maxLines = 1
                )
                Text(
                    text = paymentLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp
                    ),
                    color = extendedColors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
