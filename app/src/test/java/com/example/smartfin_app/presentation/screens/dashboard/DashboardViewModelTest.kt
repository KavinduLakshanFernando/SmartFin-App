package com.example.smartfin_app.presentation.screens.dashboard

import com.example.smartfin_app.di.WelcomeMessageProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardViewModelTest {

    private val viewModel = DashboardViewModel(WelcomeMessageProvider())

    @Test
    fun initialState_includesWelcomeMessageAndZeroCounter() {
        val state = viewModel.uiState.value
        assertTrue(state.welcomeMessage.contains("SmartFin"))
        assertEquals(0, state.demoTapCount)
        assertTrue(state.currencyLabel.contains("LKR"))
    }

    @Test
    fun incrementDemoCounter_updatesStateFlow() {
        viewModel.onAction(DashboardAction.IncrementDemoCounter)
        viewModel.onAction(DashboardAction.IncrementDemoCounter)

        assertEquals(2, viewModel.uiState.value.demoTapCount)
    }

    @Test
    fun resetDemoCounter_clearsCount() {
        viewModel.onAction(DashboardAction.IncrementDemoCounter)
        viewModel.onAction(DashboardAction.ResetDemoCounter)

        assertEquals(0, viewModel.uiState.value.demoTapCount)
    }
}
