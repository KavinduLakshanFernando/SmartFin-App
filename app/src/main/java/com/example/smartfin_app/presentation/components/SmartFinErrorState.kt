package com.example.smartfin_app.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

@Composable
fun SmartFinErrorState(
    title: String = "Something went wrong",
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = "Try again",
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(SmartFinDimens.spacingLg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.error,
            textAlign = TextAlign.Center
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = SmartFinTheme.extendedColors.secondaryText,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onActionClick != null) {
            SmartFinOutlinedButton(
                text = actionLabel,
                onClick = onActionClick,
                fillMaxWidth = false,
                modifier = Modifier.padding(top = SmartFinDimens.spacingSm)
            )
        }
    }
}
