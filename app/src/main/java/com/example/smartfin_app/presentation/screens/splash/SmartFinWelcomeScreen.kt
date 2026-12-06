package com.example.smartfin_app.presentation.screens.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.smartfin_app.core.constants.AppConstants
import com.example.smartfin_app.core.utils.CurrencyUtils
import com.example.smartfin_app.presentation.components.SmartFinButton
import com.example.smartfin_app.presentation.components.SmartFinCard
import com.example.smartfin_app.presentation.components.SmartFinOutlinedButton
import com.example.smartfin_app.presentation.components.SmartFinScreenContainer
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinTheme

/**
 * Temporary welcome screen used to validate the SmartFin design system.
 * Will be replaced by splash / onboarding flow in a later phase.
 */
@Composable
fun SmartFinWelcomeScreen(
    modifier: Modifier = Modifier,
    onGetStartedClick: () -> Unit = {},
    onLearnMoreClick: () -> Unit = {}
) {
    val extendedColors = SmartFinTheme.extendedColors

    SmartFinScreenContainer(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingMd)
        ) {
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))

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

            Text(
                text = AppConstants.APP_NAME,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Text(
                text = AppConstants.APP_FULL_TITLE,
                style = MaterialTheme.typography.bodyLarge,
                color = extendedColors.secondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = SmartFinDimens.spacingXs)
            )

            Text(
                text = "Currency: ${AppConstants.CURRENCY_DISPLAY_NAME} (${AppConstants.CURRENCY_CODE})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
            ) {
                SmartFinCard(
                    modifier = Modifier.weight(1f),
                    containerColor = extendedColors.incomeContainer,
                    contentColor = extendedColors.income,
                    showBorder = false
                ) {
                    Text(
                        text = "Income",
                        style = MaterialTheme.typography.labelLarge,
                        color = extendedColors.secondaryText
                    )
                    Spacer(modifier = Modifier.height(SmartFinDimens.spacingXxxs))
                    Text(
                        text = CurrencyUtils.formatLkr(125_000.00),
                        style = MaterialTheme.typography.titleMedium,
                        color = extendedColors.income
                    )
                }

                SmartFinCard(
                    modifier = Modifier.weight(1f),
                    containerColor = extendedColors.expenseContainer,
                    contentColor = extendedColors.expense,
                    showBorder = false
                ) {
                    Text(
                        text = "Expense",
                        style = MaterialTheme.typography.labelLarge,
                        color = extendedColors.secondaryText
                    )
                    Spacer(modifier = Modifier.height(SmartFinDimens.spacingXxxs))
                    Text(
                        text = CurrencyUtils.formatLkr(48_500.00),
                        style = MaterialTheme.typography.titleMedium,
                        color = extendedColors.expense
                    )
                }
            }

            SmartFinCard {
                Text(
                    text = "Design system preview",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))
                Text(
                    text = "Primary and secondary actions below use the SmartFin Material 3 theme, " +
                        "Roboto typography, and centralized spacing tokens.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = extendedColors.secondaryText
                )
            }

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingXs))

            SmartFinButton(
                text = "Get Started",
                onClick = onGetStartedClick
            )

            SmartFinOutlinedButton(
                text = "Learn More",
                onClick = onLearnMoreClick
            )

            Spacer(modifier = Modifier.height(SmartFinDimens.spacingMd))
        }
    }
}

@Preview(name = "Welcome Light", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun SmartFinWelcomeScreenLightPreview() {
    SmartFinTheme(darkTheme = false, dynamicColor = false) {
        SmartFinWelcomeScreen()
    }
}

@Preview(name = "Welcome Dark", showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun SmartFinWelcomeScreenDarkPreview() {
    SmartFinTheme(darkTheme = true, dynamicColor = false) {
        SmartFinWelcomeScreen()
    }
}
