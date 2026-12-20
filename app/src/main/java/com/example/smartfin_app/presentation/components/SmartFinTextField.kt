package com.example.smartfin_app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

/**
 * Pen.dev input field implementation: external label above field, 56dp minimum height,
 * 12dp rounded corners, leading icon, inline helper/error message, and 48dp+ touch target.
 */
@Composable
fun SmartFinTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    enabled: Boolean = true,
    isError: Boolean = false,
    supportingText: String? = null,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    leadingIcon: ImageVector? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val extendedColors = SmartFinTheme.extendedColors
    var isFocused by remember { mutableStateOf(false) }

    val labelColor = when {
        isError -> extendedColors.expenseText
        isFocused -> extendedColors.accent
        else -> extendedColors.secondaryText
    }

    val borderColor = when {
        !enabled -> extendedColors.surfaceAlt
        isError -> extendedColors.expenseText
        isFocused -> extendedColors.accent
        else -> extendedColors.border
    }

    val containerColor = if (enabled) {
        MaterialTheme.colorScheme.surface
    } else {
        extendedColors.surfaceAlt
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = false) {},
        verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
    ) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = labelColor
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SmartFinDimens.textFieldMinHeight)
                .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget),
            shape = SmartFinShapeTokens.Input,
            color = containerColor,
            border = BorderStroke(if (isFocused || isError) 1.5.dp else 1.dp, borderColor)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SmartFinDimens.spacingMd),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = if (isError) extendedColors.expenseText else extendedColors.secondaryText,
                        modifier = Modifier.size(SmartFinDimens.iconSizeSm)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = SmartFinDimens.spacingSm),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isEmpty() && placeholder != null) {
                        Text(
                            text = placeholder,
                            style = MaterialTheme.typography.bodyLarge,
                            color = extendedColors.secondaryText
                        )
                    }

                    BasicTextField(
                        value = value,
                        onValueChange = onValueChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused },
                        enabled = enabled,
                        singleLine = singleLine,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = if (enabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                extendedColors.secondaryText
                            }
                        ),
                        cursorBrush = SolidColor(extendedColors.accent),
                        visualTransformation = visualTransformation,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = keyboardType,
                            imeAction = imeAction
                        ),
                        keyboardActions = keyboardActions
                    )
                }

                when {
                    trailingIcon != null -> {
                        Spacer(modifier = Modifier.width(SmartFinDimens.spacingXxxs))
                        trailingIcon()
                    }
                    isError -> {
                        Spacer(modifier = Modifier.width(SmartFinDimens.spacingXs))
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = "Validation error",
                            tint = extendedColors.expenseText,
                            modifier = Modifier.size(SmartFinDimens.iconSizeSm)
                        )
                    }
                }
            }
        }

        if (supportingText != null) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) extendedColors.expenseText else extendedColors.secondaryText
            )
        }
    }
}
