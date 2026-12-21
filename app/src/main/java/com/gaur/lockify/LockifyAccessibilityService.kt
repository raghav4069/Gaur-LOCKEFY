package com.gaur.lockify

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Optional helper service. It deliberately does not read window text,
 * inspect screen contents, capture PINs, or interact with the system keyguard.
 */
class LockifyAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Observe only that a window-state event occurred. No content is read or stored.
        // This is a safe foundation for future user-controlled accessibility shortcuts.
    }

    override fun onInterrupt() {
        // Nothing to interrupt.
    }
}
