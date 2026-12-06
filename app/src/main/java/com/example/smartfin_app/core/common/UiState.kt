package com.example.smartfin_app.core.common

/**
 * Lightweight reusable UI state helpers for presentation-layer ViewModels.
 */
sealed interface LoadState {
    data object Idle : LoadState
    data object Loading : LoadState
    data object Success : LoadState
    data class Error(val message: String) : LoadState
}

data class UiMessage(
    val message: String,
    val isError: Boolean = false
)
