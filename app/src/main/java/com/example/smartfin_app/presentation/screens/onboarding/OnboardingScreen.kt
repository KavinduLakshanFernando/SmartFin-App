package com.example.smartfin_app.presentation.screens.onboarding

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
import androidx.compose.ui.tooling.preview.Preview
import com.example.smartfin_app.core.constants.AppConstants
import com.example.smartfin_app.presentation.components.SmartFinButton
import com.example.smartfin_app.presentation.components.SmartFinOutlinedButton
import com.example.smartfin_app.presentation.components.SmartFinScreenContainer
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

@Composable
fun OnboardingScreen(
    onContinueToLogin: () -> Unit,
    onSkipToLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    SmartFinScreenContainer(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Get started with ${AppConstants.APP_NAME}",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))
            Text(
                text = "Track income, expenses and savings in ${AppConstants.CURRENCY_CODE}. " +
                    "This temporary onboarding screen validates Navigation 3.",
                style = MaterialTheme.typography.bodyLarge,
                color = SmartFinTheme.extendedColors.secondaryText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingLg))
            SmartFinButton(
                text = "Continue",
                onClick = onContinueToLogin
            )
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))
            SmartFinOutlinedButton(
                text = "Skip",
                onClick = onSkipToLogin
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingScreenPreview() {
    SmartFinTheme {
        OnboardingScreen(
            onContinueToLogin = {},
            onSkipToLogin = {}
        )
    }
}
