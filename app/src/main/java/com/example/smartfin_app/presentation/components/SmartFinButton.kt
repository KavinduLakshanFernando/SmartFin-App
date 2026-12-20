package com.example.smartfin_app.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

@Composable
fun SmartFinButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    fillMaxWidth: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val extendedColors = SmartFinTheme.extendedColors

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier
            .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = SmartFinDimens.buttonHeight)
            .defaultMinSize(minWidth = SmartFinDimens.minTouchTarget),
        shape = SmartFinShapeTokens.Pill,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = if (isLoading) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
            } else {
                extendedColors.surfaceAlt
            },
            disabledContentColor = if (isLoading) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                extendedColors.secondaryText
            }
        ),
        contentPadding = PaddingValues(
            horizontal = SmartFinDimens.spacingLg,
            vertical = SmartFinDimens.spacingXs
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(SmartFinDimens.iconSizeSm)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun SmartFinSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    fillMaxWidth: Boolean = true,
    leadingIcon: ImageVector? = null
) {
    val extendedColors = SmartFinTheme.extendedColors

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        modifier = modifier
            .then(if (fillMaxWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = SmartFinDimens.buttonHeight)
            .defaultMinSize(minWidth = SmartFinDimens.minTouchTarget),
        shape = SmartFinShapeTokens.Pill,
        colors = ButtonDefaults.buttonColors(
            containerColor = extendedColors.primarySoft,
            contentColor = extendedColors.accent,
            disabledContainerColor = extendedColors.surfaceAlt,
            disabledContentColor = extendedColors.secondaryText
        ),
        contentPadding = PaddingValues(
            horizontal = SmartFinDimens.spacingLg,
            vertical = SmartFinDimens.spacingXs
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = extendedColors.accent
                )
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(SmartFinDimens.iconSizeSm)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center
            )
        }
    }
}
