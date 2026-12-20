package com.example.smartfin_app.presentation.screens.auth.emailverification

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Mail
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.smartfin_app.presentation.components.SmartFinButton
import com.example.smartfin_app.presentation.components.SmartFinCard
import com.example.smartfin_app.presentation.components.SmartFinSecondaryButton
import com.example.smartfin_app.presentation.theme.OnPrimaryWhite
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

@Composable
fun EmailVerificationRoute(
    initialNotice: String? = null,
    onVerified: () -> Unit,
    onSignedOut: () -> Unit,
    viewModel: EmailVerificationViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialNotice) {
        viewModel.setInitialNotice(initialNotice)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is EmailVerificationNavigationEvent.NavigateToDashboard -> onVerified()
                EmailVerificationNavigationEvent.NavigateToLogin -> onSignedOut()
            }
        }
    }

    EmailVerificationScreen(
        uiState = uiState,
        onAction = viewModel::onAction
    )
}

@Composable
fun EmailVerificationScreen(
    uiState: EmailVerificationUiState,
    onAction: (EmailVerificationAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = SmartFinTheme.extendedColors
    val isBusy = uiState.isCheckingVerification || uiState.isResendingEmail || uiState.isSigningOut
    val resendLabel = when {
        uiState.isResendingEmail -> "Sending Verification Email…"
        uiState.cooldownSecondsRemaining > 0 ->
            "Resend Verification Email (${uiState.cooldownSecondsRemaining}s)"
        else -> "Resend Verification Email"
    }
    val displayEmail = uiState.email.ifBlank { "your registered email" }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = SmartFinDimens.spacingLg, vertical = SmartFinDimens.spacingLg),
                horizontalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = SmartFinDimens.minTouchTarget)
                        .clip(SmartFinShapeTokens.Pill)
                        .clickable(
                            enabled = !isBusy,
                            role = Role.Button,
                            onClick = { onAction(EmailVerificationAction.SignOut) }
                        )
                        .padding(horizontal = SmartFinDimens.spacingSm, vertical = SmartFinDimens.spacingSm),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = extendedColors.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (uiState.isSigningOut) "Signing out…" else "Sign out of SmartFin",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = extendedColors.secondaryText
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Top
        ) {
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SmartFinDimens.spacingMd)
                    .height(SmartFinDimens.verifyIllustrationHeight)
                    .clip(SmartFinShapeTokens.Illustration)
                    .background(extendedColors.primarySoft),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Box(
                            modifier = Modifier
                                .size(104.dp)
                                .clip(SmartFinShapeTokens.Pill)
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MarkEmailUnread,
                                contentDescription = null,
                                tint = extendedColors.accent,
                                modifier = Modifier.size(46.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .offset(x = 4.dp, y = 4.dp)
                                .size(36.dp)
                                .clip(SmartFinShapeTokens.Pill)
                                .background(extendedColors.income)
                                .border(2.dp, extendedColors.primarySoft, SmartFinShapeTokens.Pill),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = OnPrimaryWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Surface(
                        shape = SmartFinShapeTokens.Pill,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Mail,
                                contentDescription = null,
                                tint = extendedColors.secondaryText,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = displayEmail,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.sp
                                ),
                                color = extendedColors.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = SmartFinDimens.spacingLg,
                        end = SmartFinDimens.spacingLg,
                        top = SmartFinDimens.spacingLg
                    ),
                verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
            ) {
                Text(
                    text = "Verify your email",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "We sent a verification link to $displayEmail. Open it, then come back here and confirm.",
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                    color = extendedColors.secondaryText
                )

                SmartFinCard(contentPadding = 14.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        VerificationStepRow(
                            number = "1",
                            text = "Open the link in your email app."
                        )
                        VerificationStepRow(
                            number = "2",
                            text = "Return to SmartFin and tap confirm."
                        )
                    }
                }

                if (uiState.errorMessage != null) {
                    SmartFinCard(
                        containerColor = extendedColors.expenseContainer,
                        contentColor = extendedColors.expenseText,
                        showBorder = false
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = extendedColors.expenseText
                        )
                    }
                }

                if (uiState.statusMessage != null) {
                    SmartFinCard(
                        containerColor = extendedColors.warningContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        showBorder = false
                    ) {
                        Text(
                            text = uiState.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(SmartFinDimens.spacingXxxs))

                SmartFinButton(
                    text = if (uiState.isCheckingVerification) {
                        "Checking Verification…"
                    } else {
                        "I Have Verified My Email"
                    },
                    leadingIcon = Icons.Rounded.Check,
                    onClick = { onAction(EmailVerificationAction.CheckVerification) },
                    enabled = !isBusy,
                    isLoading = uiState.isCheckingVerification
                )

                SmartFinSecondaryButton(
                    text = resendLabel,
                    leadingIcon = Icons.Outlined.Autorenew,
                    onClick = { onAction(EmailVerificationAction.ResendVerificationEmail) },
                    enabled = !isBusy && uiState.cooldownSecondsRemaining == 0,
                    isLoading = uiState.isResendingEmail
                )

                if (uiState.isResendingEmail) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.8.dp,
                            color = extendedColors.accent
                        )
                        Text(
                            text = "Sending a new link to $displayEmail",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.sp
                            ),
                            color = extendedColors.secondaryText
                        )
                    }
                } else if (uiState.cooldownSecondsRemaining > 0) {
                    Text(
                        text = "You can request another link in ${uiState.cooldownSecondsRemaining} seconds.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp
                        ),
                        color = extendedColors.secondaryText,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }

                Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))
            }
        }
    }
}

@Composable
private fun VerificationStepRow(
    number: String,
    text: String
) {
    val extendedColors = SmartFinTheme.extendedColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(SmartFinShapeTokens.Pill)
                .background(extendedColors.primarySoft),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                color = extendedColors.accent
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = extendedColors.secondaryText
        )
    }
}

@Preview(name = "Email Verification Light", showBackground = true)
@Composable
private fun EmailVerificationScreenLightPreview() {
    SmartFinTheme(darkTheme = false) {
        EmailVerificationScreen(
            uiState = EmailVerificationUiState(
                email = "kavindu@smartfin.lk",
                cooldownSecondsRemaining = 42
            ),
            onAction = {}
        )
    }
}

@Preview(name = "Email Verification Dark", showBackground = true)
@Composable
private fun EmailVerificationScreenDarkPreview() {
    SmartFinTheme(darkTheme = true) {
        EmailVerificationScreen(
            uiState = EmailVerificationUiState(
                email = "kavindu@smartfin.lk",
                statusMessage = "Verification email sent. Please check your inbox."
            ),
            onAction = {}
        )
    }
}
