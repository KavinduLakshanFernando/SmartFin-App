package com.example.smartfin_app

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point for SmartFin.
 * Hilt generates the application-level dependency container from this class.
 */
@HiltAndroidApp
class SmartFinApplication : Application()
