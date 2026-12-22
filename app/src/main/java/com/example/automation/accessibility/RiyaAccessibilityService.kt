package com.example.automation.accessibility

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Tier 2 user-consented AccessibilityService attaching itself safely to
 * [AccessibilityController] without storing static Context leaks.
 */
@AndroidEntryPoint
class RiyaAccessibilityService : AccessibilityService() {

    @Inject lateinit var accessibilityController: AccessibilityController

    override fun onServiceConnected() {
        super.onServiceConnected()
        accessibilityController.attach(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Passive by default: screen nodes are only inspected on explicit user command.
    }

    override fun onInterrupt() {
        // No continuous background automation loop to interrupt.
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        accessibilityController.detach()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        accessibilityController.detach()
        super.onDestroy()
    }
}
