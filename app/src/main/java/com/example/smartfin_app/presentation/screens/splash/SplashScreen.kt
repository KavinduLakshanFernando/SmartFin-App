package com.example.smartfin_app.presentation.screens.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartfin_app.presentation.components.SmartFinErrorState
import com.example.smartfin_app.presentation.components.SmartFinLogo
import com.example.smartfin_app.presentation.components.SmartFinLogoStyle
import com.example.smartfin_app.presentation.components.SmartFinOutlinedButton
import com.example.smartfin_app.presentation.screens.auth.AuthSessionState
import com.example.smartfin_app.presentation.theme.DarkNavy
import com.example.smartfin_app.presentation.theme.OnPrimaryWhite
import com.example.smartfin_app.presentation.theme.PrimaryBlue
import com.example.smartfin_app.presentation.theme.PrimaryBlueDark
import com.example.smartfin_app.presentation.theme.SecondaryBlue
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

@Composable
fun SplashRoute(
    sessionState: AuthSessionState,
    onRetrySessionCheck: () -> Unit,
    onContinueOffline: () -> Unit = {},
    onSignOut: () -> Unit,
    viewModel: SplashViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SplashScreen(
        uiState = uiState,
        sessionState = sessionState,
        onRetrySessionCheck = onRetrySessionCheck,
        onContinueOffline = onContinueOffline,
        onSignOut = onSignOut
    )
}

@Composable
fun SplashScreen(
    uiState: SplashUiState,
    sessionState: AuthSessionState,
    onRetrySessionCheck: () -> Unit,
    onContinueOffline: () -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to PrimaryBlue,
                        0.55f to PrimaryBlueDark,
                        1.0f to DarkNavy
                    )
                )
            )
    ) {
        // Ambient brand glows from Pen.dev frame eU7Tz
        Box(
            modifier = Modifier
                .size(460.dp)
                .align(Alignment.TopCenter)
                .offset(y = (-140).dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x38FFFFFF), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(420.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-100).dp, y = 120.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(SecondaryBlue.copy(alpha = 0.18f), Color.Transparent)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = SmartFinDimens.spacingXl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(bottom = SmartFinDimens.spacingLg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                SmartFinLogo(style = SmartFinLogoStyle.Splash)

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = uiState.appName,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1.4).sp
                    ),
                    color = OnPrimaryWhite,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))

                Text(
                    text = "Your Money. Your Future.",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp
                    ),
                    color = OnPrimaryWhite.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )

                if (sessionState is AuthSessionState.RecoverableError) {
                    Spacer(modifier = Modifier.height(SmartFinDimens.spacingLg))
                    SmartFinErrorState(
                        title = "Connection issue",
                        message = sessionState.message,
                        actionLabel = "Retry",
                        onActionClick = onRetrySessionCheck
                    )
                    if (sessionState.lastKnownUser != null) {
                        if (sessionState.lastKnownUser.isEmailVerified) {
                            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))
                            SmartFinOutlinedButton(
                                text = "Continue Offline",
                                onClick = onContinueOffline,
                                fillMaxWidth = false
                            )
                        }
                        Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))
                        SmartFinOutlinedButton(
                            text = "Sign Out",
                            onClick = onSignOut,
                            fillMaxWidth = false
                        )
                    }
                }
            }

            if (sessionState !is AuthSessionState.RecoverableError) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingMd)
                ) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .width(140.dp)
                            .height(4.dp)
                            .clip(SmartFinShapeTokens.Pill),
                        color = OnPrimaryWhite,
                        trackColor = OnPrimaryWhite.copy(alpha = 0.2f),
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = "Preparing your overview",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.4.sp
                        ),
                        color = OnPrimaryWhite.copy(alpha = 0.6f),
                        textAlign = TextAlign.Center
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
                currencyLabel = "Sri Lankan Rupees (LKR)"
            ),
            sessionState = AuthSessionState.Loading,
            onRetrySessionCheck = {},
            onSignOut = {}
        )
    }
}

@Preview(name = "Splash Dark Error", showBackground = true)
@Composable
private fun SplashScreenDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        SplashScreen(
            uiState = SplashUiState(
                welcomeMessage = "Welcome to SmartFin",
                currencyLabel = "Sri Lankan Rupees (LKR)"
            ),
            sessionState = AuthSessionState.RecoverableError(
                message = "Unable to verify your session right now. Please try again."
            ),
            onRetrySessionCheck = {},
            onSignOut = {}
        )
    }
}
