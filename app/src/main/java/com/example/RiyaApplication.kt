package com.example

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Root Application class for Riya (রিয়া).
 * Annotated with [HiltAndroidApp] to bootstrap Hilt dependency injection.
 *
 * NOTE: No heavyweight ASR or Firebase initialization is performed here to keep
 * cold start fast and respect Android 14+ foreground service constraints.
 */
@HiltAndroidApp
class RiyaApplication : Application()
