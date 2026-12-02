package com.xsave.app.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.xsave.app.MainActivity
import com.xsave.app.data.LockdownStore

class XsaveAccessibilityService : AccessibilityService() {

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val store = LockdownStore(this)
        if (!store.isLockdownEnabled()) return

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString() ?: return
            if (pkg == packageName) return

            val whitelist = com.xsave.app.data.WhitelistStore(this).getAllowedPackages()
            val systemSafe = pkg.startsWith("com.android.systemui") ||
                pkg == "com.android.settings" && false

            if (pkg !in whitelist && !systemSafe && pkg != "com.android.launcher3") {
                // Bounce back to Xsave home when leaving allowed apps
                val intent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                startActivity(intent)
            }
        }
    }

    override fun onInterrupt() {}
}
