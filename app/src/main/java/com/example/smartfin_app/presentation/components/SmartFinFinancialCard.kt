package com.example.smartfin_app.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartfin_app.presentation.theme.OnPrimaryWhite
import com.example.smartfin_app.presentation.theme.PrimaryBlueDark
import com.example.smartfin_app.presentation.theme.SecondaryBlue
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import com.example.smartfin_app.presentation.theme.tabularNumbers

/**
 * Reusable Pen.dev Balance Overview gradient card (#1D4ED8 -> #3B82F6).
 */
@Composable
fun SmartFinBalanceCard(
    balanceText: String,
    chipText: String,
    metaText: String,
    isBalanceVisible: Boolean,
    onToggleVisibility: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = SmartFinShapeTokens.BalanceCard

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = Color(0x332563EB),
                spotColor = Color(0x332563EB)
            )
            .clip(shape)
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(PrimaryBlueDark, SecondaryBlue)
                )
            )
            .padding(SmartFinDimens.spacingMd)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TOTAL BALANCE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.2.sp
                    ),
                    color = OnPrimaryWhite.copy(alpha = 0.7f)
                )
                IconButton(
                    onClick = onToggleVisibility,
                    modifier = Modifier
                        .defaultMinSize(
                            minWidth = SmartFinDimens.minTouchTarget,
                            minHeight = SmartFinDimens.minTouchTarget
                        )
                        .clip(SmartFinShapeTokens.Pill)
                        .background(OnPrimaryWhite.copy(alpha = 0.12f))
                ) {
                    Icon(
                        imageVector = if (isBalanceVisible) {
                            Icons.Outlined.Visibility
                        } else {
                            Icons.Outlined.VisibilityOff
                        },
                        contentDescription = if (isBalanceVisible) {
                            "Hide balance"
                        } else {
                            "Show balance"
                        },
                        tint = OnPrimaryWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = if (isBalanceVisible) balanceText else "LKR ••••••",
                style = MaterialTheme.typography.displayMedium.tabularNumbers(),
                color = OnPrimaryWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = SmartFinShapeTokens.Pill,
                    color = OnPrimaryWhite.copy(alpha = 0.15f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                            contentDescription = null,
                            tint = OnPrimaryWhite,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = chipText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.sp
                            ),
                            color = OnPrimaryWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp
                    ),
                    color = OnPrimaryWhite.copy(alpha = 0.6f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Reusable Pen.dev summary metric tile (Monthly Income / Monthly Expenses).
 */
@Composable
fun SmartFinSummaryTile(
    label: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    iconBackground: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    val extendedColors = SmartFinTheme.extendedColors

    SmartFinCard(
        modifier = modifier,
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(SmartFinShapeTokens.SmallBadge)
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp
                ),
                color = extendedColors.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.4).sp
            ).tabularNumbers(),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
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

/**
 * Reusable Pen.dev Transaction Row card (used in Onboarding 1 illustration and Dashboard previews).
 */
@Composable
fun SmartFinTransactionCard(
    merchant: String,
    meta: String,
    amount: String,
    amountMeta: String,
    icon: ImageVector,
    iconTint: Color,
    iconBackground: Color,
    amountColor: Color,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors

    SmartFinCard(
        modifier = modifier,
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
                    .background(iconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(SmartFinDimens.iconSizeMd)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = merchant,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = meta,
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
                    text = amount,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold
                    ).tabularNumbers(),
                    color = amountColor,
                    maxLines = 1
                )
                Text(
                    text = amountMeta,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp
                    ),
                    color = extendedColors.secondaryText,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Reusable Pen.dev Savings Goal Card (used in Onboarding 2 illustration and Dashboard previews).
 */
@Composable
fun SmartFinSavingsGoalCard(
    title: String,
    deadline: String,
    progressFraction: Float,
    savedSummary: String,
    percentageLabel: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val extendedColors = SmartFinTheme.extendedColors

    SmartFinCard(
        modifier = modifier.then(
            if (onClick != null) {
                Modifier
                    .clip(SmartFinShapeTokens.Card)
                    .clickable(onClick = onClick)
            } else {
                Modifier
            }
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(SmartFinShapeTokens.CategoryTile)
                    .background(extendedColors.incomeContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = extendedColors.incomeText,
                    modifier = Modifier.size(SmartFinDimens.iconSizeMd)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = deadline,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp
                    ),
                    color = extendedColors.secondaryText
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = extendedColors.secondaryText,
                modifier = Modifier.size(SmartFinDimens.iconSizeSm)
            )
        }
        Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(SmartFinShapeTokens.Pill)
                .background(extendedColors.surfaceAlt)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(SmartFinShapeTokens.Pill)
                    .background(extendedColors.income)
            )
        }
        Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = savedSummary,
                style = MaterialTheme.typography.bodySmall.tabularNumbers(),
                color = extendedColors.secondaryText
            )
            Text(
                text = percentageLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = extendedColors.incomeText
            )
        }
    }
}

/**
 * Reusable Pen.dev AI Insight Card (used in Onboarding 3 illustration and Dashboard previews/shell).
 */
@Composable
fun SmartFinAiInsightCard(
    eyebrow: String,
    body: String,
    modifier: Modifier = Modifier,
    meta: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    val extendedColors = SmartFinTheme.extendedColors

    SmartFinCard(
        modifier = modifier,
        containerColor = extendedColors.primarySoft,
        showBorder = false
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Bolt,
                contentDescription = null,
                tint = extendedColors.accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = extendedColors.accent,
                modifier = Modifier.weight(1f)
            )
            if (meta != null) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp
                    ),
                    color = extendedColors.secondaryText
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            color = MaterialTheme.colorScheme.onSurface
        )
        if (actionLabel != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget)
                    .clip(SmartFinShapeTokens.Pill)
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = extendedColors.accent
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = extendedColors.accent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
