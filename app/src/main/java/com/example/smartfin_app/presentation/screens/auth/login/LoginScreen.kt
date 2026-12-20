package com.example.smartfin_app.presentation.screens.auth.login

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartfin_app.presentation.components.SmartFinButton
import com.example.smartfin_app.presentation.components.SmartFinCard
import com.example.smartfin_app.presentation.components.SmartFinLogo
import com.example.smartfin_app.presentation.components.SmartFinLogoStyle
import com.example.smartfin_app.presentation.components.SmartFinPasswordField
import com.example.smartfin_app.presentation.components.SmartFinTextField
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

@Composable
fun LoginRoute(
    onNavigateToDashboard: () -> Unit,
    onNavigateToEmailVerification: () -> Unit,
    onOpenRegistration: () -> Unit,
    onOpenForgotPassword: () -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is LoginNavigationEvent.NavigateToDashboard -> onNavigateToDashboard()
                is LoginNavigationEvent.NavigateToEmailVerification -> onNavigateToEmailVerification()
            }
        }
    }

    LoginScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onOpenRegistration = onOpenRegistration,
        onOpenForgotPassword = onOpenForgotPassword,
        onBack = onBack
    )
}

@Composable
fun LoginScreen(
    uiState: LoginUiState,
    onAction: (LoginAction) -> Unit,
    onOpenRegistration: () -> Unit,
    onOpenForgotPassword: () -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val extendedColors = SmartFinTheme.extendedColors
    @Suppress("UNUSED_PARAMETER")
    val ignoredBack = onBack

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = SmartFinDimens.spacingLg, vertical = SmartFinDimens.spacingLg),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = extendedColors.secondaryText,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Email and password sign-in secured by Firebase",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp
                    ),
                    color = extendedColors.secondaryText
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SmartFinDimens.spacingLg),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))

            SmartFinLogo(style = SmartFinLogoStyle.Auth)

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Welcome back",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))
            Text(
                text = "Sign in to keep tracking every rupee.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                color = extendedColors.secondaryText
            )

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXl))

            if (uiState.generalError != null) {
                SmartFinCard(
                    containerColor = extendedColors.expenseContainer,
                    contentColor = extendedColors.expenseText,
                    showBorder = false
                ) {
                    Text(
                        text = uiState.generalError,
                        style = MaterialTheme.typography.bodyMedium,
                        color = extendedColors.expenseText
                    )
                }
                Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))
            }

            SmartFinTextField(
                value = uiState.email,
                onValueChange = { onAction(LoginAction.EmailChanged(it)) },
                label = "Email address",
                placeholder = "you@example.com",
                enabled = !uiState.isLoading,
                isError = uiState.emailError != null,
                supportingText = uiState.emailError,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next,
                leadingIcon = Icons.Outlined.Mail,
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))

            SmartFinPasswordField(
                value = uiState.password,
                onValueChange = { onAction(LoginAction.PasswordChanged(it)) },
                label = "Password",
                placeholder = "Enter your password",
                enabled = !uiState.isLoading,
                isError = uiState.passwordError != null,
                supportingText = uiState.passwordError,
                imeAction = ImeAction.Done,
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        onAction(LoginAction.Submit)
                    }
                )
            )

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = "Forgot password?",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = extendedColors.accent,
                    modifier = Modifier
                        .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget)
                        .clip(SmartFinShapeTokens.Pill)
                        .clickable(
                            enabled = !uiState.isLoading,
                            role = Role.Button,
                            onClick = onOpenForgotPassword
                        )
                        .padding(horizontal = SmartFinDimens.spacingXs, vertical = SmartFinDimens.spacingSm)
                )
            }

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))

            SmartFinButton(
                text = if (uiState.isLoading) "Signing In…" else "Sign In",
                leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                onClick = {
                    focusManager.clearFocus()
                    onAction(LoginAction.Submit)
                },
                isLoading = uiState.isLoading
            )

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "New to SmartFin?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.secondaryText
                )
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget)
                        .clip(SmartFinShapeTokens.Pill)
                        .clickable(
                            enabled = !uiState.isLoading,
                            role = Role.Button,
                            onClick = onOpenRegistration
                        )
                        .padding(horizontal = SmartFinDimens.spacingXs),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Create account",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = extendedColors.accent
                    )
                }
            }

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))
        }
    }
}

@Preview(name = "Login Light", showBackground = true)
@Composable
private fun LoginScreenLightPreview() {
    SmartFinTheme(darkTheme = false) {
        LoginScreen(
            uiState = LoginUiState(),
            onAction = {},
            onOpenRegistration = {},
            onOpenForgotPassword = {},
            onBack = {}
        )
    }
}

@Preview(name = "Login Dark Error", showBackground = true)
@Composable
private fun LoginScreenDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        LoginScreen(
            uiState = LoginUiState(
                email = "alex@smartfin.lk",
                generalError = "Invalid email or password. Please check your credentials and try again."
            ),
            onAction = {},
            onOpenRegistration = {},
            onOpenForgotPassword = {},
            onBack = {}
        )
    }
}
