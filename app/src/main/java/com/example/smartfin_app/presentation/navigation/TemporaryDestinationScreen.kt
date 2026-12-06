package com.example.smartfin_app.presentation.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.smartfin_app.presentation.components.SmartFinOutlinedButton
import com.example.smartfin_app.presentation.components.SmartFinScreenContainer
import com.example.smartfin_app.presentation.components.SmartFinTopAppBar
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

/**
 * Placeholder destination used while feature screens are not yet implemented.
 */
@Composable
fun TemporaryDestinationScreen(
    route: SmartFinRoute,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    SmartFinScreenContainer(
        modifier = modifier,
        topBar = {
            SmartFinTopAppBar(
                title = route.title(),
                onNavigationClick = onBack,
                navigationContent = {
                    Text(
                        text = "Back",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            )
        }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = route.title(),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))
            Text(
                text = "Temporary destination for Navigation 3. " +
                    "Feature UI will be implemented in a later phase.",
                style = MaterialTheme.typography.bodyMedium,
                color = SmartFinTheme.extendedColors.secondaryText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingLg))
            SmartFinOutlinedButton(
                text = "Go back",
                onClick = onBack
            )
        }
    }
}
