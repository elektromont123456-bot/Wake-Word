package com.example.trash26assistant

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class PhoneControlService : AccessibilityService() {

    companion object {
        var instance: PhoneControlService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun executeCommand(command: String) {
        val cmd = command.lowercase().trim()
        when {
            cmd.contains("домой") -> performGlobalAction(GLOBAL_ACTION_HOME)
            cmd.contains("назад") -> performGlobalAction(GLOBAL_ACTION_BACK)
            cmd.contains("уведомления") -> performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            cmd.contains("скриншот") -> performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
            cmd.contains("открой телеграм") || cmd.contains("телеграм") -> openApp("org.telegram.messenger")
            cmd.contains("открой ютуб") || cmd.contains("ютуб") -> openApp("com.google.android.youtube")
            cmd.contains("открой настройки") -> openApp("com.android.settings")
        }
    }

    private fun openApp(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (intent != null) startActivity(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }
}
