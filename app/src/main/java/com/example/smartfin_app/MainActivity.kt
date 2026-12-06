package com.example.smartfin_app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.smartfin_app.presentation.navigation.SmartFinNavRoot
import com.example.smartfin_app.presentation.screens.onboarding.OnboardingScreen
import com.example.smartfin_app.presentation.theme.SmartFinTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartFinTheme(dynamicColor = false) {
                SmartFinNavRoot()
            }
        }
    }
}

@Preview(name = "App Light", showBackground = true)
@Composable
private fun MainActivityLightPreview() {
    SmartFinTheme(darkTheme = false, dynamicColor = false) {
        OnboardingScreen(
            onContinueToLogin = {},
            onSkipToLogin = {}
        )
    }
}

@Preview(name = "App Dark", showBackground = true)
@Composable
private fun MainActivityDarkPreview() {
    SmartFinTheme(darkTheme = true, dynamicColor = false) {
        OnboardingScreen(
            onContinueToLogin = {},
            onSkipToLogin = {}
        )
    }
}
