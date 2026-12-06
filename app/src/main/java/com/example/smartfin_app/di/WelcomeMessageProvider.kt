package com.example.smartfin_app.di

import com.example.smartfin_app.core.constants.AppConstants
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Simple injectable dependency used to demonstrate Hilt constructor injection.
 * No empty Hilt modules are required for this binding.
 */
@Singleton
class WelcomeMessageProvider @Inject constructor() {
    fun welcomeMessage(): String =
        "Welcome to ${AppConstants.APP_NAME}"

    fun currencyLabel(): String =
        "${AppConstants.CURRENCY_DISPLAY_NAME} (${AppConstants.CURRENCY_CODE})"
}
