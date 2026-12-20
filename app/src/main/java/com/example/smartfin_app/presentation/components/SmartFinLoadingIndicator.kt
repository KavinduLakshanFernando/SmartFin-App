package com.example.smartfin_app.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

@Composable
fun SmartFinLoadingIndicator(
    modifier: Modifier = Modifier,
    message: String? = null,
    fullScreen: Boolean = false
) {
    val extendedColors = SmartFinTheme.extendedColors

    Box(
        modifier = if (fullScreen) {
            modifier.fillMaxSize()
        } else {
            modifier
        },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(SmartFinDimens.iconSizeLg),
                color = extendedColors.accent,
                trackColor = extendedColors.surfaceAlt
            )
            if (message != null) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.secondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = SmartFinDimens.spacingMd)
                )
            }
        }
    }
}
