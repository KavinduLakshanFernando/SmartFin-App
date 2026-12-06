package com.example.smartfin_app.presentation.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.smartfin_app.presentation.components.SmartFinButton
import com.example.smartfin_app.presentation.components.SmartFinOutlinedButton
import com.example.smartfin_app.presentation.components.SmartFinPasswordField
import com.example.smartfin_app.presentation.components.SmartFinScreenContainer
import com.example.smartfin_app.presentation.components.SmartFinTextField
import com.example.smartfin_app.presentation.components.SmartFinTopAppBar
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

/**
 * Temporary login UI for navigation demonstration only.
 * No authentication is performed in this phase.
 */
@Composable
fun LoginScreen(
    onContinueToDashboard: () -> Unit,
    onOpenRegistration: () -> Unit,
    onOpenForgotPassword: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    SmartFinScreenContainer(
        modifier = modifier,
        topBar = {
            SmartFinTopAppBar(
                title = "Login",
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
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Temporary auth screen",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))
            Text(
                text = "Firebase authentication will be added in a later phase. " +
                    "Continue only navigates to the dashboard demo.",
                style = MaterialTheme.typography.bodyMedium,
                color = SmartFinTheme.extendedColors.secondaryText,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingLg))
            SmartFinTextField(
                value = email,
                onValueChange = { email = it },
                label = "Email",
                placeholder = "you@example.com"
            )
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))
            SmartFinPasswordField(
                value = password,
                onValueChange = { password = it }
            )
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingLg))
            SmartFinButton(
                text = "Continue to Dashboard",
                onClick = onContinueToDashboard
            )
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))
            SmartFinOutlinedButton(
                text = "Create account",
                onClick = onOpenRegistration
            )
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))
            SmartFinOutlinedButton(
                text = "Forgot password",
                onClick = onOpenForgotPassword
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {
    SmartFinTheme {
        LoginScreen(
            onContinueToDashboard = {},
            onOpenRegistration = {},
            onOpenForgotPassword = {},
            onBack = {}
        )
    }
}
