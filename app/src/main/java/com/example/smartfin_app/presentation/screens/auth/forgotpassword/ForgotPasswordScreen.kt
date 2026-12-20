package com.example.smartfin_app.presentation.screens.auth.forgotpassword

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.smartfin_app.presentation.components.SmartFinScreenContainer
import com.example.smartfin_app.presentation.components.SmartFinTextField
import com.example.smartfin_app.presentation.components.SmartFinTopAppBar
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

@Composable
fun ForgotPasswordRoute(
    onBackToLogin: () -> Unit,
    viewModel: ForgotPasswordViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ForgotPasswordScreen(
        uiState = uiState,
        onAction = viewModel::onAction,
        onBackToLogin = onBackToLogin
    )
}

@Composable
fun ForgotPasswordScreen(
    uiState: ForgotPasswordUiState,
    onAction: (ForgotPasswordAction) -> Unit,
    onBackToLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val extendedColors = SmartFinTheme.extendedColors

    SmartFinScreenContainer(
        modifier = modifier,
        topBar = {
            SmartFinTopAppBar(
                title = "Reset password",
                onNavigationClick = onBackToLogin
            )
        },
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
                    text = "Password reset links are single use and handled by Firebase",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp
                    ),
                    color = extendedColors.secondaryText
                )
            }
        },
        contentPadding = PaddingValues(horizontal = SmartFinDimens.spacingLg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingLg))

            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(SmartFinShapeTokens.Pill)
                    .background(extendedColors.primarySoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.LockReset,
                    contentDescription = null,
                    tint = extendedColors.accent,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Forgot your password?",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))
            Text(
                text = "Enter the email address linked to your SmartFin account and we'll send a secure reset link from Firebase.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                color = extendedColors.secondaryText
            )

            Spacer(modifier = Modifier.height(20.dp))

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

            if (uiState.confirmationMessage != null) {
                SmartFinCard(
                    containerColor = extendedColors.incomeContainer,
                    contentColor = extendedColors.incomeText,
                    showBorder = false
                ) {
                    Text(
                        text = "Check your inbox",
                        style = MaterialTheme.typography.titleMedium,
                        color = extendedColors.incomeText
                    )
                    Spacer(modifier = Modifier.height(SmartFinDimens.spacingXxxs))
                    Text(
                        text = uiState.confirmationMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))
            }

            SmartFinTextField(
                value = uiState.email,
                onValueChange = { onAction(ForgotPasswordAction.EmailChanged(it)) },
                label = "Email address",
                placeholder = "you@example.com",
                enabled = !uiState.isLoading,
                isError = uiState.emailError != null,
                supportingText = uiState.emailError,
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Done,
                leadingIcon = Icons.Outlined.Mail,
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        onAction(ForgotPasswordAction.Submit)
                    }
                )
            )

            Spacer(modifier = Modifier.height(20.dp))

            SmartFinCard(
                containerColor = extendedColors.primarySoft,
                showBorder = false,
                contentPadding = SmartFinDimens.spacingSm
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = extendedColors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Nothing in your inbox? Check the spam folder, or confirm you signed up with this exact address.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extendedColors.secondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            SmartFinButton(
                text = if (uiState.isLoading) "Sending…" else "Send Reset Link",
                leadingIcon = Icons.Outlined.Mail,
                onClick = {
                    focusManager.clearFocus()
                    onAction(ForgotPasswordAction.Submit)
                },
                isLoading = uiState.isLoading
            )

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = SmartFinDimens.spacingXxxs),
                horizontalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget)
                        .clip(SmartFinShapeTokens.Pill)
                        .clickable(
                            enabled = !uiState.isLoading,
                            role = Role.Button,
                            onClick = onBackToLogin
                        )
                        .padding(horizontal = SmartFinDimens.spacingSm, vertical = SmartFinDimens.spacingSm),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = null,
                        tint = extendedColors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Back to Login",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = extendedColors.accent
                    )
                }
            }

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingLg))
        }
    }
}

@Preview(name = "Forgot Password Light", showBackground = true)
@Composable
private fun ForgotPasswordScreenLightPreview() {
    SmartFinTheme(darkTheme = false) {
        ForgotPasswordScreen(
            uiState = ForgotPasswordUiState(),
            onAction = {},
            onBackToLogin = {}
        )
    }
}

@Preview(name = "Forgot Password Dark Sent", showBackground = true)
@Composable
private fun ForgotPasswordScreenDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        ForgotPasswordScreen(
            uiState = ForgotPasswordUiState(
                email = "alex@smartfin.lk",
                confirmationMessage = ForgotPasswordViewModel.GENERIC_CONFIRMATION_MESSAGE
            ),
            onAction = {},
            onBackToLogin = {}
        )
    }
}
