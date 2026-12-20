package com.example.smartfin_app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

/**
 * Pen.dev Material 3 confirmation dialog (28dp corner radius, 24dp padding, right-aligned
 * actions, destructive confirmation label in semantic expense-text).
 */
@Composable
fun SmartFinConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    cancelLabel: String = "Cancel",
    isDestructive: Boolean = true,
    confirmEnabled: Boolean = true
) {
    val extendedColors = SmartFinTheme.extendedColors

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 10.dp,
                    shape = SmartFinShapeTokens.Dialog,
                    ambientColor = Color(0x260F172A),
                    spotColor = Color(0x260F172A)
                ),
            shape = SmartFinShapeTokens.Dialog,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extendedColors.border)
        ) {
            Column(
                modifier = Modifier.padding(SmartFinDimens.spacingLg),
                verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.2).sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.secondaryText
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(
                        SmartFinDimens.spacingXxxs,
                        Alignment.End
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.defaultMinSize(
                            minWidth = SmartFinDimens.minTouchTarget,
                            minHeight = SmartFinDimens.minTouchTarget
                        )
                    ) {
                        Text(
                            text = cancelLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = extendedColors.accent
                        )
                    }
                    TextButton(
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        modifier = Modifier.defaultMinSize(
                            minWidth = SmartFinDimens.minTouchTarget,
                            minHeight = SmartFinDimens.minTouchTarget
                        )
                    ) {
                        Text(
                            text = confirmLabel,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isDestructive) extendedColors.expenseText else extendedColors.accent
                        )
                    }
                }
            }
        }
    }
}
