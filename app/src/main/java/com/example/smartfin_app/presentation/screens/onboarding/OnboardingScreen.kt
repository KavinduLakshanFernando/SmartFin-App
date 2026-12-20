package com.example.smartfin_app.presentation.screens.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartfin_app.presentation.components.SmartFinAiInsightCard
import com.example.smartfin_app.presentation.components.SmartFinButton
import com.example.smartfin_app.presentation.components.SmartFinCard
import com.example.smartfin_app.presentation.components.SmartFinPageIndicator
import com.example.smartfin_app.presentation.components.SmartFinSavingsGoalCard
import com.example.smartfin_app.presentation.components.SmartFinTransactionCard
import com.example.smartfin_app.presentation.theme.OnPrimaryWhite
import com.example.smartfin_app.presentation.theme.SmartFinDimens
import com.example.smartfin_app.presentation.theme.SmartFinShapeTokens
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import com.example.smartfin_app.presentation.theme.tabularNumbers
import kotlinx.coroutines.launch

private data class OnboardingPageContent(
    val eyebrow: String,
    val title: String,
    val body: String,
    val features: List<String>
)

private val onboardingPages = listOf(
    OnboardingPageContent(
        eyebrow = "TRACK",
        title = "Know where every rupee goes.",
        body = "Every income and expense lands in SmartFin as it happens — sorted into categories, totalled in LKR and ready to review.",
        features = listOf(
            "Auto-categorised income and expenses",
            "Live balance, daily and monthly totals"
        )
    ),
    OnboardingPageContent(
        eyebrow = "PLAN",
        title = "Budgets that keep you on track.",
        body = "Set a monthly limit for each category and watch it fill as you spend. Then put money aside for the goals that matter most.",
        features = listOf(
            "Adaptive monthly budgets",
            "Savings goals with target dates"
        )
    ),
    OnboardingPageContent(
        eyebrow = "DECIDE",
        title = "Smarter decisions, powered by AI.",
        body = "SmartFin studies your spending, forecasts next month in LKR and reads receipts with OCR, so no expense is ever missed.",
        features = listOf(
            "AI insights and expense forecasting",
            "Receipt scanning with OCR"
        )
    )
)

@Composable
fun OnboardingScreen(
    onContinueToLogin: () -> Unit,
    onSkipToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    initialPage: Int = 0
) {
    val pagerState = rememberPagerState(
        initialPage = initialPage.coerceIn(0, onboardingPages.lastIndex),
        pageCount = { onboardingPages.size }
    )
    val coroutineScope = rememberCoroutineScope()
    val extendedColors = SmartFinTheme.extendedColors
    val isLastPage = pagerState.currentPage == onboardingPages.lastIndex

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = SmartFinDimens.spacingLg, vertical = SmartFinDimens.spacingXs)
                    .height(SmartFinDimens.minTouchTarget),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isLastPage) {
                    TextButton(
                        onClick = onSkipToLogin,
                        modifier = Modifier.defaultMinSize(
                            minWidth = SmartFinDimens.minTouchTarget,
                            minHeight = SmartFinDimens.minTouchTarget
                        )
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelLarge,
                            color = extendedColors.accent
                        )
                    }
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        start = SmartFinDimens.spacingLg,
                        end = SmartFinDimens.spacingLg,
                        top = SmartFinDimens.spacingXs,
                        bottom = 28.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                SmartFinPageIndicator(
                    pageCount = onboardingPages.size,
                    currentPage = pagerState.currentPage
                )
                SmartFinButton(
                    text = if (isLastPage) "Get Started" else "Next",
                    leadingIcon = Icons.AutoMirrored.Rounded.ArrowForward,
                    onClick = {
                        if (isLastPage) {
                            onContinueToLogin()
                        } else {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) { page ->
            OnboardingPageBody(
                pageIndex = page,
                content = onboardingPages[page]
            )
        }
    }
}

@Composable
private fun OnboardingPageBody(
    pageIndex: Int,
    content: OnboardingPageContent
) {
    val extendedColors = SmartFinTheme.extendedColors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = SmartFinDimens.spacingMd),
        verticalArrangement = Arrangement.Top
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SmartFinDimens.spacingMd)
        ) {
            when (pageIndex) {
                0 -> OnboardingIllustrationTrack()
                1 -> OnboardingIllustrationPlan()
                else -> OnboardingIllustrationDecide()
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
                text = content.eyebrow,
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.4.sp
                ),
                color = extendedColors.accent
            )
            Text(
                text = content.title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = content.body,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                color = extendedColors.secondaryText
            )
            Column(
                modifier = Modifier.padding(top = SmartFinDimens.spacingXxxs),
                verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs)
            ) {
                content.features.forEach { feature ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingXs),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = extendedColors.income,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = feature,
                            style = MaterialTheme.typography.bodyMedium,
                            color = extendedColors.secondaryText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingIllustrationTrack() {
    val extendedColors = SmartFinTheme.extendedColors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SmartFinShapeTokens.Illustration)
            .background(extendedColors.primarySoft)
            .padding(SmartFinDimens.spacingMd),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = SmartFinShapeTokens.Pill,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = extendedColors.accent,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "THIS MONTH",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp
                        ),
                        color = extendedColors.accent
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = SmartFinShapeTokens.Pill,
                        ambientColor = Color(0x4D2563EB),
                        spotColor = Color(0x4D2563EB)
                    )
                    .clip(SmartFinShapeTokens.Pill)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                    contentDescription = null,
                    tint = OnPrimaryWhite,
                    modifier = Modifier.size(SmartFinDimens.iconSizeSm)
                )
            }
        }

        SmartFinTransactionCard(
            merchant = "Salary · WSO2",
            meta = "Income · 25 Feb",
            amount = "+ LKR 92,400.00",
            amountMeta = "Bank transfer",
            icon = Icons.Outlined.ArrowDownward,
            iconTint = extendedColors.incomeText,
            iconBackground = extendedColors.incomeContainer,
            amountColor = extendedColors.incomeText
        )

        SmartFinTransactionCard(
            merchant = "Keells Supermarket",
            meta = "Groceries · Today",
            amount = "− LKR 4,250.00",
            amountMeta = "Card · 8842",
            icon = Icons.Outlined.ShoppingCart,
            iconTint = extendedColors.expenseText,
            iconBackground = extendedColors.expenseContainer,
            amountColor = extendedColors.expenseText
        )
    }
}

@Composable
private fun OnboardingIllustrationPlan() {
    val extendedColors = SmartFinTheme.extendedColors
    val trackColor = MaterialTheme.colorScheme.surface
    val progressColor = extendedColors.income

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SmartFinShapeTokens.Illustration)
            .background(extendedColors.primarySoft)
            .padding(SmartFinDimens.spacingMd),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(120.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                    val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = stroke
                    )
                    drawArc(
                        color = progressColor,
                        startAngle = -90f,
                        sweepAngle = 360f * 0.58f,
                        useCenter = false,
                        style = stroke
                    )
                }
                Text(
                    text = "58%",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.6).sp
                    ).tabularNumbers(),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = SmartFinShapeTokens.QuickActionTile,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "ON TRACK",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            ),
                            color = extendedColors.incomeText
                        )
                        Text(
                            text = "2 months early",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Surface(
                    shape = SmartFinShapeTokens.Pill,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Autorenew,
                            contentDescription = null,
                            tint = extendedColors.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Auto-save monthly",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.sp
                            ),
                            color = extendedColors.secondaryText
                        )
                    }
                }
            }
        }

        SmartFinSavingsGoalCard(
            title = "Emergency Fund",
            deadline = "Target · 31 Aug 2025",
            progressFraction = 0.58f,
            savedSummary = "LKR 145,000 of 250,000",
            percentageLabel = "58% saved",
            icon = Icons.Outlined.Savings
        )
    }
}

@Composable
private fun OnboardingIllustrationDecide() {
    val extendedColors = SmartFinTheme.extendedColors
    val barHeights = listOf(16.dp, 26.dp, 20.dp, 32.dp, 38.dp, 44.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(SmartFinShapeTokens.Illustration)
            .background(extendedColors.primarySoft)
            .padding(SmartFinDimens.spacingMd),
        verticalArrangement = Arrangement.spacedBy(SmartFinDimens.spacingSm)
    ) {
        SmartFinCard(contentPadding = 14.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NEXT MONTH",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        letterSpacing = 0.8.sp
                    ),
                    color = extendedColors.secondaryText
                )
                Text(
                    text = "LKR 68,400",
                    style = MaterialTheme.typography.titleMedium.tabularNumbers(),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(SmartFinDimens.spacingSm))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                barHeights.forEachIndexed { index, height ->
                    val alpha = if (index >= 4) 1f else 0.22f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(height)
                            .clip(SmartFinShapeTokens.SmallBadge)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = alpha))
                    )
                }
            }
        }

        SmartFinAiInsightCard(
            eyebrow = "AI INSIGHT · FEBRUARY",
            body = "Dining spend is 18% lower than January — you'll hit your savings goal 2 months early.",
            actionLabel = "View forecast",
            onActionClick = {}
        )
    }
}

@Preview(name = "Onboarding 1 Light", showBackground = true)
@Composable
private fun OnboardingPage1LightPreview() {
    SmartFinTheme(darkTheme = false) {
        OnboardingScreen(onContinueToLogin = {}, onSkipToLogin = {}, initialPage = 0)
    }
}

@Preview(name = "Onboarding 2 Light", showBackground = true)
@Composable
private fun OnboardingPage2LightPreview() {
    SmartFinTheme(darkTheme = false) {
        OnboardingScreen(onContinueToLogin = {}, onSkipToLogin = {}, initialPage = 1)
    }
}

@Preview(name = "Onboarding 3 Dark", showBackground = true)
@Composable
private fun OnboardingPage3DarkPreview() {
    SmartFinTheme(darkTheme = true) {
        OnboardingScreen(onContinueToLogin = {}, onSkipToLogin = {}, initialPage = 2)
    }
}
