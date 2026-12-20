package com.example.smartfin_app.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.smartfin_app.domain.model.TransactionType
import com.example.smartfin_app.presentation.components.SmartFinBottomNavTab
import com.example.smartfin_app.presentation.screens.auth.AuthSessionViewModel
import com.example.smartfin_app.presentation.screens.auth.emailverification.EmailVerificationRoute
import com.example.smartfin_app.presentation.screens.auth.forgotpassword.ForgotPasswordRoute
import com.example.smartfin_app.presentation.screens.auth.login.LoginRoute
import com.example.smartfin_app.presentation.screens.auth.register.RegisterRoute
import com.example.smartfin_app.presentation.screens.dashboard.DashboardRoute
import com.example.smartfin_app.presentation.screens.onboarding.OnboardingScreen
import com.example.smartfin_app.presentation.screens.receipt.ReceiptFlowViewModel
import com.example.smartfin_app.presentation.screens.receipt.confirmation.ReceiptConfirmationRoute
import com.example.smartfin_app.presentation.screens.receipt.preview.ReceiptPreviewRoute
import com.example.smartfin_app.presentation.screens.receipt.processing.ReceiptProcessingRoute
import com.example.smartfin_app.presentation.screens.receipt.scanner.ReceiptScannerRoute
import com.example.smartfin_app.presentation.screens.receipt.viewer.ReceiptViewerRoute
import com.example.smartfin_app.presentation.screens.splash.SplashRoute
import com.example.smartfin_app.presentation.screens.transactions.details.TransactionDetailsScreen
import com.example.smartfin_app.presentation.screens.transactions.form.AddTransactionScreen
import com.example.smartfin_app.presentation.screens.transactions.form.EditTransactionScreen
import com.example.smartfin_app.presentation.screens.transactions.history.TransactionHistoryScreen

@Composable
fun SmartFinNavRoot(
    modifier: Modifier = Modifier,
    sessionViewModel: AuthSessionViewModel = hiltViewModel(),
    receiptFlowViewModel: ReceiptFlowViewModel = hiltViewModel()
) {
    val backStack = rememberNavBackStack(SmartFinRoute.Splash)
    val sessionState by sessionViewModel.sessionState.collectAsStateWithLifecycle()
    val onboardingCompleted by sessionViewModel.onboardingCompleted.collectAsStateWithLifecycle()
    val receiptFlowState by receiptFlowViewModel.flowState.collectAsStateWithLifecycle()
    var verificationNotice by rememberSaveable { mutableStateOf<String?>(null) }

    val currentTopRoute = backStack.lastOrNull() as? SmartFinRoute
    val openProtected: (SmartFinRoute) -> Unit = { destination ->
        if (SmartFinNavigationPolicy.canAccessRoute(destination, sessionState)) {
            backStack.navigate(destination)
        }
    }

    LaunchedEffect(currentTopRoute, sessionState, onboardingCompleted) {
        val redirect = SmartFinNavigationPolicy.resolveRedirect(
            currentRoute = currentTopRoute,
            sessionState = sessionState,
            onboardingCompleted = onboardingCompleted
        )
        if (redirect != null && redirect != currentTopRoute) {
            if (redirect != SmartFinRoute.EmailVerification) {
                verificationNotice = null
            }
            backStack.navigateClearingBackStack(redirect)
        }
    }

    NavDisplay(
        backStack = backStack,
        modifier = modifier,
        onBack = { backStack.navigateUp() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            entry<SmartFinRoute.Splash> {
                SplashRoute(
                    sessionState = sessionState,
                    onRetrySessionCheck = sessionViewModel::retrySessionRestore,
                    onContinueOffline = sessionViewModel::continueOfflineWithRestoredSession,
                    onSignOut = sessionViewModel::signOut
                )
            }

            entry<SmartFinRoute.Onboarding> {
                OnboardingScreen(
                    onContinueToLogin = dropUnlessResumed {
                        sessionViewModel.completeOnboarding()
                        backStack.navigateClearingBackStack(SmartFinRoute.Login)
                    },
                    onSkipToLogin = dropUnlessResumed {
                        sessionViewModel.completeOnboarding()
                        backStack.navigateClearingBackStack(SmartFinRoute.Login)
                    }
                )
            }

            entry<SmartFinRoute.Login> {
                LoginRoute(
                    onNavigateToDashboard = {
                        backStack.navigateClearingBackStack(SmartFinRoute.Dashboard)
                    },
                    onNavigateToEmailVerification = {
                        verificationNotice = null
                        backStack.navigateClearingBackStack(SmartFinRoute.EmailVerification)
                    },
                    onOpenRegistration = dropUnlessResumed {
                        backStack.navigate(SmartFinRoute.Registration)
                    },
                    onOpenForgotPassword = dropUnlessResumed {
                        backStack.navigate(SmartFinRoute.ForgotPassword)
                    },
                    onBack = if (SmartFinNavigationPolicy.canNavigateUp(backStack.size)) {
                        { backStack.navigateUp() }
                    } else {
                        null
                    }
                )
            }

            entry<SmartFinRoute.Registration> {
                RegisterRoute(
                    onNavigateToEmailVerification = { notice ->
                        verificationNotice = notice
                        backStack.navigateClearingBackStack(SmartFinRoute.EmailVerification)
                    },
                    onNavigateToLogin = dropUnlessResumed {
                        if (!backStack.navigateUp()) {
                            backStack.navigateReplaceTop(SmartFinRoute.Login)
                        }
                    },
                    onBack = { backStack.navigateUp() }
                )
            }

            entry<SmartFinRoute.ForgotPassword> {
                ForgotPasswordRoute(
                    onBackToLogin = {
                        if (!backStack.navigateUp()) {
                            backStack.navigateReplaceTop(SmartFinRoute.Login)
                        }
                    }
                )
            }

            entry<SmartFinRoute.EmailVerification> {
                EmailVerificationRoute(
                    initialNotice = verificationNotice,
                    onVerified = {
                        verificationNotice = null
                        backStack.navigateClearingBackStack(SmartFinRoute.Dashboard)
                    },
                    onSignedOut = {
                        verificationNotice = null
                        backStack.navigateClearingBackStack(SmartFinRoute.Login)
                    }
                )
            }

            entry<SmartFinRoute.Dashboard> {
                DashboardRoute(
                    onOpenTransactions = dropUnlessResumed {
                        openProtected(SmartFinRoute.Transactions)
                    },
                    onOpenTransactionDetails = { transactionId ->
                        openProtected(SmartFinRoute.TransactionDetails(transactionId))
                    },
                    onOpenAddIncome = dropUnlessResumed {
                        openProtected(SmartFinRoute.AddIncome)
                    },
                    onOpenAddExpense = dropUnlessResumed {
                        openProtected(SmartFinRoute.AddExpense)
                    },
                    onOpenScanReceipt = dropUnlessResumed {
                        receiptFlowViewModel.startNewScan(returnToForm = false)
                        openProtected(SmartFinRoute.ReceiptScanner)
                    },
                    onOpenBudgets = dropUnlessResumed {
                        openProtected(SmartFinRoute.Budgets)
                    },
                    onOpenSavingsGoals = dropUnlessResumed {
                        openProtected(SmartFinRoute.SavingsGoals)
                    },
                    onOpenAnalytics = dropUnlessResumed {
                        openProtected(SmartFinRoute.Analytics)
                    },
                    onOpenAiInsights = dropUnlessResumed {
                        openProtected(SmartFinRoute.AiInsights)
                    },
                    onOpenNotifications = dropUnlessResumed {
                        openProtected(SmartFinRoute.Notifications)
                    },
                    onOpenProfile = dropUnlessResumed {
                        openProtected(SmartFinRoute.Profile)
                    },
                    onSignedOut = {
                        backStack.navigateClearingBackStack(SmartFinRoute.Login)
                    }
                )
            }

            entry<SmartFinRoute.Transactions> {
                TransactionHistoryScreen(
                    onOpenTransactionDetails = { transactionId ->
                        openProtected(SmartFinRoute.TransactionDetails(transactionId))
                    },
                    onOpenAddIncome = dropUnlessResumed {
                        openProtected(SmartFinRoute.AddIncome)
                    },
                    onOpenAddExpense = dropUnlessResumed {
                        openProtected(SmartFinRoute.AddExpense)
                    },
                    onOpenScanReceipt = dropUnlessResumed {
                        receiptFlowViewModel.startNewScan(returnToForm = false)
                        openProtected(SmartFinRoute.ReceiptScanner)
                    },
                    onSelectBottomNavTab = { tab ->
                        when (tab) {
                            SmartFinBottomNavTab.Home ->
                                backStack.navigateClearingBackStack(SmartFinRoute.Dashboard)

                            SmartFinBottomNavTab.Transactions -> Unit
                            SmartFinBottomNavTab.Scan -> {
                                receiptFlowViewModel.startNewScan(returnToForm = false)
                                openProtected(SmartFinRoute.ReceiptScanner)
                            }
                            SmartFinBottomNavTab.Analytics -> openProtected(SmartFinRoute.Analytics)
                            SmartFinBottomNavTab.Profile -> openProtected(SmartFinRoute.Profile)
                        }
                    }
                )
            }
            entry<SmartFinRoute.AddIncome> {
                AddTransactionScreen(
                    type = TransactionType.INCOME,
                    onBack = { backStack.navigateUp() },
                    onSaved = { backStack.navigateUp() },
                    onOpenScanReceipt = dropUnlessResumed {
                        openProtected(SmartFinRoute.ReceiptScanner)
                    }
                )
            }
            entry<SmartFinRoute.AddExpense> {
                AddTransactionScreen(
                    type = TransactionType.EXPENSE,
                    onBack = { backStack.navigateUp() },
                    onSaved = {
                        receiptFlowViewModel.clearFlow(discardFiles = false)
                        backStack.navigateUp()
                    },
                    onOpenScanReceipt = dropUnlessResumed {
                        receiptFlowViewModel.startNewScan(returnToForm = true)
                        openProtected(SmartFinRoute.ReceiptScanner)
                    },
                    pendingReceiptDraft = receiptFlowState.pendingFormDraft,
                    onConsumeReceiptDraft = {
                        receiptFlowViewModel.consumePendingFormDraft()
                    }
                )
            }
            entry<SmartFinRoute.TransactionDetails> { key ->
                TransactionDetailsScreen(
                    transactionId = key.transactionId,
                    onBack = { backStack.navigateUp() },
                    onEditTransaction = { transactionId ->
                        openProtected(SmartFinRoute.EditTransaction(transactionId))
                    },
                    onViewReceipt = { relativeFilePath ->
                        openProtected(
                            SmartFinRoute.ReceiptViewer(
                                relativePath = relativeFilePath,
                                isStaged = false
                            )
                        )
                    }
                )
            }
            entry<SmartFinRoute.EditTransaction> { key ->
                EditTransactionScreen(
                    transactionId = key.transactionId,
                    onBack = { backStack.navigateUp() },
                    onSaved = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.ReceiptScanner> {
                ReceiptScannerRoute(
                    onBack = {
                        receiptFlowViewModel.clearFlow(discardFiles = true)
                        backStack.navigateUp()
                    },
                    onImageStaged = { staged ->
                        receiptFlowViewModel.setStagedImage(staged)
                        openProtected(SmartFinRoute.ReceiptPreview)
                    }
                )
            }
            entry<SmartFinRoute.ReceiptPreview> {
                ReceiptPreviewRoute(
                    stagedImage = receiptFlowState.stagedImage,
                    loadBitmap = receiptFlowViewModel::loadBitmapSafely,
                    onImageUpdated = receiptFlowViewModel::setStagedImage,
                    onRetake = {
                        val returnToForm = receiptFlowState.returnToFormMode
                        receiptFlowViewModel.startNewScan(returnToForm = returnToForm)
                        if (!backStack.navigateUp()) {
                            openProtected(SmartFinRoute.ReceiptScanner)
                        }
                    },
                    onProceedToOcr = {
                        openProtected(SmartFinRoute.ReceiptProcessing)
                    }
                )
            }
            entry<SmartFinRoute.ReceiptProcessing> {
                ReceiptProcessingRoute(
                    stagedImage = receiptFlowState.stagedImage,
                    onCancel = { backStack.navigateUp() },
                    onCompleted = { scanResult ->
                        receiptFlowViewModel.setScanResult(scanResult)
                        if (SmartFinNavigationPolicy.canAccessRoute(
                                SmartFinRoute.ReceiptConfirmation,
                                sessionState
                            )
                        ) {
                            backStack.navigateReplaceTop(SmartFinRoute.ReceiptConfirmation)
                        }
                    }
                )
            }
            entry<SmartFinRoute.ReceiptConfirmation> {
                ReceiptConfirmationRoute(
                    scanResult = receiptFlowState.scanResult,
                    returnToFormMode = receiptFlowState.returnToFormMode,
                    resolveStagedFile = receiptFlowViewModel::resolveStagedFile,
                    loadBitmap = receiptFlowViewModel::loadBitmapSafely,
                    onBack = {
                        receiptFlowViewModel.clearFlow(discardFiles = true)
                        backStack.navigateUp()
                    },
                    onRescan = {
                        val returnToForm = receiptFlowState.returnToFormMode
                        receiptFlowViewModel.startNewScan(returnToForm = returnToForm)
                        backStack.navigateUp()
                    },
                    onViewReceiptImage = { relativePath ->
                        openProtected(
                            SmartFinRoute.ReceiptViewer(
                                relativePath = relativePath,
                                isStaged = true
                            )
                        )
                    },
                    onSavedTransaction = { transactionId ->
                        receiptFlowViewModel.clearFlow(discardFiles = false)
                        backStack.navigateClearingBackStack(SmartFinRoute.Dashboard)
                        openProtected(SmartFinRoute.TransactionDetails(transactionId))
                    },
                    onApplyDraftToForm = { draft ->
                        receiptFlowViewModel.setPendingFormDraft(draft)
                        while (backStack.lastOrNull() != SmartFinRoute.AddExpense && backStack.size > 1) {
                            backStack.navigateUp()
                        }
                    }
                )
            }
            entry<SmartFinRoute.ReceiptViewer> { key ->
                ReceiptViewerRoute(
                    relativePath = key.relativePath,
                    isStaged = key.isStaged,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.Budgets> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.Budgets,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.SavingsGoals> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.SavingsGoals,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.Analytics> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.Analytics,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.AiInsights> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.AiInsights,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.ExpensePrediction> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.ExpensePrediction,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.Notifications> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.Notifications,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.Profile> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.Profile,
                    onBack = { backStack.navigateUp() }
                )
            }
            entry<SmartFinRoute.Settings> {
                TemporaryDestinationScreen(
                    route = SmartFinRoute.Settings,
                    onBack = { backStack.navigateUp() }
                )
            }
        }
    )
}
