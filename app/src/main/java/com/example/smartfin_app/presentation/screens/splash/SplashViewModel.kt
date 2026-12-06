package com.example.smartfin_app.presentation.screens.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartfin_app.core.common.LoadState
import com.example.smartfin_app.core.constants.AppConstants
import com.example.smartfin_app.di.WelcomeMessageProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SplashUiState(
    val appName: String = AppConstants.APP_NAME,
    val subtitle: String = AppConstants.APP_FULL_TITLE,
    val welcomeMessage: String = "",
    val currencyLabel: String = "",
    val loadState: LoadState = LoadState.Loading,
    val isReadyToContinue: Boolean = false
)

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val welcomeMessageProvider: WelcomeMessageProvider
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SplashUiState(
            welcomeMessage = welcomeMessageProvider.welcomeMessage(),
            currencyLabel = welcomeMessageProvider.currencyLabel()
        )
    )
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            delay(SPLASH_DELAY_MS)
            _uiState.update {
                it.copy(
                    loadState = LoadState.Success,
                    isReadyToContinue = true
                )
            }
        }
    }

    companion object {
        const val SPLASH_DELAY_MS = 900L
    }
}
