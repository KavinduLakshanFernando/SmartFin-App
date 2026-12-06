package com.example.smartfin_app.presentation.screens.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartfin_app.core.common.LoadState
import com.example.smartfin_app.presentation.components.SmartFinButton
import com.example.smartfin_app.presentation.components.SmartFinLoadingIndicator
import com.example.smartfin_app.presentation.components.SmartFinScreenContainer
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

@Composable
fun SplashRoute(
    onContinue: () -> Unit,
    viewModel: SplashViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isReadyToContinue) {
        if (uiState.isReadyToContinue) {
            onContinue()
        }
    }

    SplashScreen(
        uiState = uiState,
        onContinueClick = onContinue
    )
}

@Composable
fun SplashScreen(
    uiState: SplashUiState,
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SmartFinScreenContainer(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(SmartFinDimens.spacingLg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SF",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))

            Text(
                text = uiState.appName,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))

            Text(
                text = uiState.subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = SmartFinTheme.extendedColors.secondaryText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))

            Text(
                text = uiState.welcomeMessage,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Text(
                text = uiState.currencyLabel,
                style = MaterialTheme.typography.labelLarge,
                color = SmartFinTheme.extendedColors.secondaryText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingLg))

            when (uiState.loadState) {
                LoadState.Loading, LoadState.Idle -> {
                    SmartFinLoadingIndicator(message = "Preparing SmartFin…")
                }

                is LoadState.Error -> {
                    Text(
                        text = uiState.loadState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                LoadState.Success -> {
                    SmartFinButton(
                        text = "Continue",
                        onClick = onContinueClick
                    )
                }
            }
        }
    }
}

@Preview(name = "Splash Light", showBackground = true)
@Composable
private fun SplashScreenLightPreview() {
    SmartFinTheme(darkTheme = false) {
        SplashScreen(
            uiState = SplashUiState(
                welcomeMessage = "Welcome to SmartFin",
                currencyLabel = "Sri Lankan Rupees (LKR)",
                loadState = LoadState.Success,
                isReadyToContinue = true
            ),
            onContinueClick = {}
        )
    }
}

@Preview(name = "Splash Dark", showBackground = true)
@Composable
private fun SplashScreenDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        SplashScreen(
            uiState = SplashUiState(
                welcomeMessage = "Welcome to SmartFin",
                currencyLabel = "Sri Lankan Rupees (LKR)",
                loadState = LoadState.Loading
            ),
            onContinueClick = {}
        )
    }
}
