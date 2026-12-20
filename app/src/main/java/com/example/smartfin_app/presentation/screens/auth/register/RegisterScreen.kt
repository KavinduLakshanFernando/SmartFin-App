package com.example.smartfin_app.presentation.screens.auth.register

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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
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
import com.example.smartfin_app.core.utils.AuthValidator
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
fun RegisterRoute(
    onNavigateToEmailVerification: (noticeMessage: String?) -> Unit,
    onNavigateToLogin: () -> Unit,
    onBack: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is RegisterNavigationEvent.NavigateToEmailVerification -> {
                    onNavigateToEmailVerification(event.outcome.noticeMessage)
                }
            }
        }
    }

    RegisterScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onNavigateToLogin = onNavigateToLogin,
        onBack = onBack
    )
}

@Composable
fun RegisterScreen(
    uiState: RegisterUiState,
    onAction: (RegisterAction) -> Unit,
    onNavigateToLogin: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val extendedColors = SmartFinTheme.extendedColors
    @Suppress("UNUSED_PARAMETER")
    val ignoredBack = onBack

    val hasMinLength = uiState.password.length >= AuthValidator.MIN_PASSWORD_LENGTH
    val passwordsMatch = uiState.confirmPassword.isNotEmpty() &&
        uiState.password == uiState.confirmPassword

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
                    text = "We never store your banking credentials",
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
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))

            SmartFinLogo(style = SmartFinLogoStyle.Compact)

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))

            Text(
                text = "Create your account",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Free to start. Your data stays yours.",
                style = MaterialTheme.typography.bodyMedium,
                color = extendedColors.secondaryText
            )

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingLg))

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
                value = uiState.fullName,
                onValueChange = { onAction(RegisterAction.FullNameChanged(it)) },
                label = "Full name",
                placeholder = "Enter your full name",
                enabled = !uiState.isLoading,
                isError = uiState.fullNameError != null,
                supportingText = uiState.fullNameError,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next,
                leadingIcon = Icons.Outlined.Person,
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))

            SmartFinTextField(
                value = uiState.email,
                onValueChange = { onAction(RegisterAction.EmailChanged(it)) },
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
                onValueChange = { onAction(RegisterAction.PasswordChanged(it)) },
                label = "Password",
                placeholder = "Minimum 8 characters",
                enabled = !uiState.isLoading,
                isError = uiState.passwordError != null,
                supportingText = uiState.passwordError,
                imeAction = ImeAction.Next,
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                )
            )

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))

            SmartFinPasswordField(
                value = uiState.confirmPassword,
                onValueChange = { onAction(RegisterAction.ConfirmPasswordChanged(it)) },
                label = "Confirm password",
                placeholder = "Re-enter your password",
                enabled = !uiState.isLoading,
                isError = uiState.confirmPasswordError != null,
                supportingText = uiState.confirmPasswordError,
                imeAction = ImeAction.Done,
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        onAction(RegisterAction.Submit)
                    }
                )
            )

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PasswordRequirementRow(
                    label = "At least ${AuthValidator.MIN_PASSWORD_LENGTH} characters",
                    met = hasMinLength
                )
                PasswordRequirementRow(
                    label = "Passwords match",
                    met = passwordsMatch
                )
            }

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))

            SmartFinButton(
                text = if (uiState.isLoading) "Creating Account…" else "Create Account",
                leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                onClick = {
                    focusManager.clearFocus()
                    onAction(RegisterAction.Submit)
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
                    text = "Already have an account?",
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
                            onClick = onNavigateToLogin
                        )
                        .padding(horizontal = SmartFinDimens.spacingXs),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sign in",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = extendedColors.accent
                    )
                }
            }

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))
        }
    }
}

@Composable
private fun PasswordRequirementRow(
    label: String,
    met: Boolean
) {
    val extendedColors = SmartFinTheme.extendedColors
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (met) {
                Icons.Outlined.CheckCircle
            } else {
                Icons.Outlined.RadioButtonUnchecked
            },
            contentDescription = null,
            tint = if (met) extendedColors.income else extendedColors.secondaryText,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (met) extendedColors.incomeText else extendedColors.secondaryText
        )
    }
}

@Preview(name = "Register Light", showBackground = true)
@Composable
private fun RegisterScreenLightPreview() {
    SmartFinTheme(darkTheme = false) {
        RegisterScreen(
            uiState = RegisterUiState(),
            onAction = {},
            onNavigateToLogin = {},
            onBack = {}
        )
    }
}

@Preview(name = "Register Dark Validation", showBackground = true)
@Composable
private fun RegisterScreenDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        RegisterScreen(
            uiState = RegisterUiState(
                fullName = "Kavindu Fernando",
                email = "kavindu@smartfin",
                emailError = "Enter a valid email address.",
                password = "Password123",
                confirmPassword = "Password123"
            ),
            onAction = {},
            onNavigateToLogin = {},
            onBack = {}
        )
    }
}
