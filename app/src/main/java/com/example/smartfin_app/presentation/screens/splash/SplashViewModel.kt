package com.example.smartfin_app.presentation.screens.splash

import androidx.lifecycle.ViewModel
import com.example.smartfin_app.core.constants.AppConstants
import com.example.smartfin_app.di.WelcomeMessageProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SplashUiState(
    val appName: String = AppConstants.APP_NAME,
    val subtitle: String = AppConstants.APP_FULL_TITLE,
    val welcomeMessage: String = "",
    val currencyLabel: String = ""
)

@HiltViewModel
class SplashViewModel @Inject constructor(
    welcomeMessageProvider: WelcomeMessageProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SplashUiState(
            welcomeMessage = welcomeMessageProvider.welcomeMessage(),
            currencyLabel = welcomeMessageProvider.currencyLabel()
        )
    )
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()
}
